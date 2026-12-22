package dev.pvputils.tp;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Findet alle Styles: Sammlungen aus Mini-Packs ("name_kategorie_imp_style") im TP-Ordner und
 * ganz normale Texture Packs im Ordner "resourcepacks" (die werden in Kategorien zerlegt).
 */
public final class TpLibrary {
    /** Erzeugtes Pack in resourcepacks. */
    public static final String OUT_NAME = "PvP Utils - Meine TPs";
    private static final Pattern MINI = Pattern.compile("^[a-z0-9]+_([a-z0-9]+)_imp_(.+)$");
    /** Nur ungefährliche Pfade (kein "..", nichts außerhalb von assets). */
    private static final Pattern SAFE = Pattern.compile("^assets/[a-z0-9_.-]+/[a-z0-9_./-]+$");
    private static final long MAX_FILE = 24L << 20;

    /** Eine Quelle: Zip oder Ordner. */
    private static final class Src {
        final Path path; final boolean zip; ZipFile zf;
        Src(Path p, boolean zip) { path = p; this.zip = zip; }
        synchronized byte[] read(String e) throws IOException {
            if (!zip) {
                Path f = path.resolve(e);
                if (Files.size(f) > MAX_FILE) throw new IOException("zu groß: " + e);
                return Files.readAllBytes(f);
            }
            if (zf == null) zf = new ZipFile(path.toFile());
            ZipEntry en = zf.getEntry(e);
            if (en == null) throw new IOException("fehlt: " + e);
            try (InputStream in = zf.getInputStream(en)) {
                byte[] b = in.readNBytes((int) MAX_FILE + 1);
                if (b.length > MAX_FILE) throw new IOException("zu groß: " + e);
                return b;
            }
        }
        synchronized void close() { try { if (zf != null) zf.close(); } catch (IOException ignored) {} zf = null; }
        List<String> list() throws IOException {
            List<String> out = new ArrayList<>();
            if (zip) {
                try (ZipFile z = new ZipFile(path.toFile())) {
                    for (Enumeration<? extends ZipEntry> en = z.entries(); en.hasMoreElements(); ) { ZipEntry e = en.nextElement(); if (!e.isDirectory()) out.add(e.getName()); }
                }
            } else try (Stream<Path> s = Files.walk(path, 24)) {
                s.filter(Files::isRegularFile).forEach(f -> out.add(path.relativize(f).toString().replace('\\', '/')));
            }
            return out;
        }
    }

    /** Ein Style in einer Kategorie. files: "assets/…"-Pfad → Eintrag in der Quelle. */
    public static final class Style {
        public final String id, name;
        private final Src src;
        final Map<String, String> files = new TreeMap<>();
        private Style(String id, String name, Src src) { this.id = id; this.name = name; this.src = src; }
        public byte[] read(String asset) throws IOException { return src.read(files.get(asset)); }
        public Collection<String> assets() { return files.keySet(); }
        /** Bild für die Kachel: das Haupt-Bild der Kategorie oder das erste passende. */
        public String mainImage(TpCategories.Cat c) {
            if (c.main() != null && files.containsKey("assets/minecraft/" + c.main())) return "assets/minecraft/" + c.main();
            String best = null;
            for (String f : files.keySet()) if (f.endsWith(".png")) { if (best == null || (f.contains("/textures/item/") && !best.contains("/textures/item/"))) best = f; }
            return best;
        }
    }

    private static volatile Map<String, Map<String, Style>> styles = Map.of();
    private static volatile Map<String, String> sets = Map.of();
    private static List<Src> sources = new ArrayList<>();
    private static volatile boolean scanning, scanned;

    private TpLibrary() {}

    public static Path dir() { return FabricLoader.getInstance().getGameDir().resolve("pvputils-tps"); }
    public static boolean scanning() { return scanning; }
    public static boolean scanned() { return scanned; }

    public static Collection<Style> styles(String cat) { return styles.getOrDefault(cat, Map.of()).values(); }
    public static Style style(String cat, String id) { return styles.getOrDefault(cat, Map.of()).get(id); }
    /** Komplett-Sets: Styles, die es in mehreren Kategorien gibt (id → Name). */
    public static Map<String, String> sets() { return sets; }
    public static int count() { int n = 0; for (var m : styles.values()) n += m.size(); return n; }

    public static void closeAll() { for (Src s : new ArrayList<>(sources)) s.close(); }

    /** Im Hintergrund einlesen, danach done auf dem Haupt-Thread. */
    public static void scanAsync(Runnable done) {
        if (scanning) return;
        scanning = true;
        Thread t = new Thread(() -> {
            try { scan(); } catch (Throwable e) { System.err.println("[PvP Utils] TPs konnten nicht gelesen werden: " + e); }
            scanning = false; scanned = true;
            net.minecraft.client.MinecraftClient.getInstance().execute(done);
        }, "PvP Utils TPs");
        t.setDaemon(true); t.start();
    }

    public static synchronized void scan() throws IOException {
        Files.createDirectories(dir());
        Map<String, Map<String, Style>> found = new HashMap<>();
        List<Src> srcs = new ArrayList<>();
        for (Path base : List.of(dir(), FabricLoader.getInstance().getGameDir().resolve("resourcepacks"))) {
            if (!Files.isDirectory(base)) continue;
            List<Path> entries;
            try (Stream<Path> s = Files.list(base)) { entries = s.sorted().toList(); }
            for (Path p : entries) {
                String n = p.getFileName().toString();
                boolean zip = n.toLowerCase(Locale.ROOT).endsWith(".zip");
                if (n.equals(OUT_NAME) || (!zip && !Files.isDirectory(p))) continue;
                Src src = new Src(p, zip);
                try { if (index(src, zip ? n.substring(0, n.length() - 4) : n, found)) srcs.add(src); }
                catch (Exception e) { System.err.println("[PvP Utils] TP übersprungen: " + n + " (" + e + ")"); }
                src.close();
            }
        }
        Map<String, Integer> count = new HashMap<>();
        Map<String, String> names = new TreeMap<>();
        for (var m : found.values()) for (Style s : m.values()) { count.merge(s.id, 1, Integer::sum); names.put(s.id, s.name); }
        names.keySet().removeIf(id -> count.get(id) < 3);
        closeAll();
        sources = srcs; sets = Collections.unmodifiableMap(new LinkedHashMap<>(names)); styles = found;
    }

    private static boolean index(Src src, String fileName, Map<String, Map<String, Style>> found) throws IOException {
        // Packs finden: alles vor "assets/" ist die Wurzel (eine Zip kann viele Packs enthalten)
        Map<String, Map<String, String>> roots = new TreeMap<>();
        Map<String, String> metas = new HashMap<>();
        for (String e : src.list()) {
            int i = e.startsWith("assets/") ? 0 : e.indexOf("/assets/") + 1;
            if (e.endsWith("pack.mcmeta")) metas.put(e.substring(0, e.length() - 11), e);
            if (i == 0 && !e.startsWith("assets/")) continue;
            String asset = e.substring(i);
            if (!SAFE.matcher(asset).matches() || asset.contains("..")) continue;
            roots.computeIfAbsent(e.substring(0, i), k -> new TreeMap<>()).put(asset, e);
        }
        for (var r : roots.entrySet()) {
            String folder = r.getKey().isEmpty() ? fileName : r.getKey().substring(0, r.getKey().length() - 1);
            folder = folder.substring(folder.lastIndexOf('/') + 1);
            Matcher m = MINI.matcher(folder.toLowerCase(Locale.ROOT));
            if (m.matches()) {
                String cat = m.group(1), id = m.group(2);
                Style st = new Style(id, niceName(src, metas.get(r.getKey()), id), src);
                st.files.putAll(r.getValue());
                if (TpCategories.get(cat) == null) TpCategories.addExtra(cat, null);
                found.computeIfAbsent(cat, k -> new LinkedHashMap<>()).putIfAbsent(id, st);
            } else splitPack(src, folder, r.getValue(), found);
        }
        return !roots.isEmpty();
    }

    /** Normales Texture Pack: Dateien den Kategorien zuordnen, plus alles, worauf Modelle verweisen. */
    private static void splitPack(Src src, String folder, Map<String, String> files, Map<String, Map<String, Style>> found) {
        String name = folder.replaceAll("§.", "").replaceAll("[!_]+", " ").trim();
        String id = "pack:" + name.toLowerCase(Locale.ROOT);
        for (TpCategories.Cat c : TpCategories.all()) {
            Style st = new Style(id, name, src);
            for (var f : files.entrySet()) {
                String a = f.getKey();
                if (a.startsWith("assets/minecraft/") && c.matches(a.substring(17))) st.files.put(a, f.getValue());
            }
            if (st.files.isEmpty()) continue;
            List<String> todo = new ArrayList<>(st.files.keySet());
            for (int i = 0; i < todo.size() && i < 400; i++) {
                if (!todo.get(i).endsWith(".json")) continue;
                try {
                    for (String ref : refs(JsonParser.parseString(new String(st.read(todo.get(i)), StandardCharsets.UTF_8))))
                        for (String x : new String[]{ref, ref + ".mcmeta"})
                            if (files.containsKey(x) && !st.files.containsKey(x)) { st.files.put(x, files.get(x)); todo.add(x); }
                } catch (Exception ignored) {}
            }
            if (st.mainImage(c) != null) found.computeIfAbsent(c.key(), k -> new LinkedHashMap<>()).putIfAbsent(id, st);
        }
    }

    /** Alle Modelle und Bilder, die in einem JSON vorkommen. */
    private static List<String> refs(JsonElement e) {
        List<String> out = new ArrayList<>();
        if (e.isJsonObject()) for (var en : e.getAsJsonObject().entrySet()) out.addAll(refs(en.getValue()));
        else if (e.isJsonArray()) for (JsonElement x : e.getAsJsonArray()) out.addAll(refs(x));
        else if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isString()) {
            String s = e.getAsString();
            int i = s.indexOf(':');
            String ns = i < 0 ? "minecraft" : s.substring(0, i), p = s.substring(i + 1);
            if (p.contains("/")) { out.add("assets/" + ns + "/models/" + p + ".json"); out.add("assets/" + ns + "/textures/" + p + ".png"); }
        }
        return out;
    }

    private static String niceName(Src src, String meta, String id) {
        if (meta != null) try {
            JsonObject o = JsonParser.parseString(new String(src.read(meta), StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("pack");
            String d = o.get("description").getAsString().replaceAll("§.", "").replaceAll("\\s+", " ").trim();
            d = d.substring(d.indexOf(": ") < 0 ? 0 : d.indexOf(": ") + 2);
            if (!d.isBlank()) return Character.toUpperCase(d.charAt(0)) + d.substring(1);
        } catch (Exception ignored) {}
        return id.replace('_', ' ');
    }

    /** Reingezogene Dateien/Ordner in den TP-Ordner kopieren. Gibt die Anzahl zurück. */
    public static int importFiles(List<Path> paths) {
        int n = 0;
        for (Path p : paths) try {
            Files.createDirectories(dir());
            Path to = dir().resolve(p.getFileName().toString());
            if (Files.isDirectory(p)) {
                if (Files.exists(to)) continue;
                try (Stream<Path> s = Files.walk(p, 24)) {
                    for (Path f : (Iterable<Path>) s::iterator) {
                        Path t = to.resolve(p.relativize(f).toString());
                        if (Files.isDirectory(f)) Files.createDirectories(t); else Files.copy(f, t);
                    }
                }
                n++;
            } else if (p.toString().toLowerCase(Locale.ROOT).endsWith(".zip")) {
                closeAll();
                Files.copy(p, to, StandardCopyOption.REPLACE_EXISTING);
                n++;
            }
        } catch (Exception e) { System.err.println("[PvP Utils] Import fehlgeschlagen: " + p + " (" + e + ")"); }
        return n;
    }
}
