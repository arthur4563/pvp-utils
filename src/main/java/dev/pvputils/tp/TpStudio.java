package dev.pvputils.tp;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.pvputils.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.item.ItemStack;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

/** Baut aus den Einstellungen das eigene Texture Pack und schaltet es ein. */
public final class TpStudio {
    /** Einstellungen, die für alle Kategorien gelten. */
    public static final String ALL = "*";
    private static final String PACK_ID = "file/" + TpLibrary.OUT_NAME, MARKER = "pvputils-erzeugt.txt";
    private static volatile boolean busy;
    private static volatile String status = "";

    private TpStudio() {}

    public static boolean busy() { return busy; }
    public static String status() { return status; }

    public static TpCat cat(String key) { return ModConfig.get().tpCats.computeIfAbsent(key, k -> new TpCat()); }

    // ------------------------------------------------------------ Größen (wirken sofort)

    private static TpCat forItem(ItemStack s) {
        ModConfig c = ModConfig.get();
        if (!c.tpEnabled || c.tpCats.isEmpty()) return null;
        String k = TpCategories.keyFor(s.getItem());
        return k == null ? null : c.tpCats.get(k);
    }
    public static float handScale(ItemStack s) { TpCat t = forItem(s); return t == null ? 1f : t.hand / 100f; }
    public static float groundScale(ItemStack s) { TpCat t = forItem(s); return t == null ? 1f : t.ground / 100f; }
    public static float crystalScale() { ModConfig c = ModConfig.get(); TpCat t = c.tpEnabled ? c.tpCats.get("crystal") : null; return t == null ? 1f : t.placed / 100f; }

    // ------------------------------------------------------------ Dateien, die gerade ohne unser Pack aktiv sind

    static byte[] base(String asset) {
        String[] p = asset.split("/", 3);
        List<Resource> l = MinecraftClient.getInstance().getResourceManager().getAllResources(Identifier.of(p[1], p[2]));
        for (int i = l.size() - 1; i >= 0; i--) if (!l.get(i).getPackId().equals(PACK_ID)) return bytes(l.get(i));
        return null;
    }

    private static byte[] bytes(Resource r) { try (InputStream in = r.getInputStream()) { return in.readAllBytes(); } catch (IOException e) { return null; } }

    /** Alle Bilder der Kategorie aus den normalen Packs. */
    public static List<String> baseImages(TpCategories.Cat c) {
        List<String> out = new ArrayList<>();
        if (c.key().equals("egapple")) { out.add("assets/minecraft/textures/item/golden_apple.png"); return out; }
        MinecraftClient.getInstance().getResourceManager().findResources("textures", i -> i.getNamespace().equals("minecraft") && i.getPath().endsWith(".png") && c.matches(i.getPath()))
                .keySet().stream().sorted().forEach(i -> out.add("assets/minecraft/" + i.getPath()));
        return out;
    }

    /** Vorschau-Bild: aus dem Style oder, bei Standard, das normale. */
    public static byte[] mainImage(TpCategories.Cat c, TpLibrary.Style st) {
        try {
            if (st != null) { String m = st.mainImage(c); return m == null ? null : st.read(m); }
            if (c.key().equals("egapple")) return base("assets/minecraft/textures/item/golden_apple.png");
            return c.main() == null ? null : base("assets/minecraft/" + c.main());
        } catch (Exception e) { return null; }
    }

    public static byte[] imageOf(TpLibrary.Style st, String asset) { try { return st == null ? base(asset) : st.read(asset); } catch (Exception e) { return null; } }

    // ------------------------------------------------------------ Bauen

    public static String signature() {
        ModConfig c = ModConfig.get();
        if (!c.tpEnabled) return "aus";
        StringBuilder sb = new StringBuilder();
        for (var e : new TreeMap<>(c.tpCats).entrySet()) { String s = e.getValue().signature(); if (!s.isEmpty()) sb.append(e.getKey()).append('=').append(s).append(';'); }
        return sb.toString();
    }
    public static boolean dirty() { return !signature().equals(ModConfig.get().tpApplied); }

    /** Baut das Pack im Hintergrund und lädt danach die Texturen neu. */
    public static void apply() {
        if (busy) return;
        busy = true; status = "Pack wird gebaut…";
        String sig = signature();
        Map<String, TpCat> cats = new TreeMap<>();
        if (ModConfig.get().tpEnabled) for (var e : ModConfig.get().tpCats.entrySet()) cats.put(e.getKey(), e.getValue().copy());
        MinecraftClient mc = MinecraftClient.getInstance();
        Thread t = new Thread(() -> {
            int n = -1;
            try { if (!TpLibrary.scanned()) TpLibrary.scan(); n = build(cats, mc.getResourcePackDir().resolve(TpLibrary.OUT_NAME)); }
            catch (Throwable e) { System.err.println("[PvP Utils] TP konnte nicht gebaut werden: " + e); e.printStackTrace(); }
            int files = n;
            mc.execute(() -> activate(mc, files, sig));
        }, "PvP Utils TP-Bau");
        t.setDaemon(true); t.start();
    }

    private static void activate(MinecraftClient mc, int files, String sig) {
        busy = false;
        if (files < 0) { status = "Fehler beim Bauen, siehe Log"; return; }
        ModConfig.get().tpApplied = sig; ModConfig.save();
        var m = mc.getResourcePackManager();
        m.scanPacks();
        List<String> on = new ArrayList<>(m.getEnabledIds());
        boolean was = on.remove(PACK_ID);
        if (files > 0) on.add(PACK_ID); // ganz oben, damit es über allen anderen liegt
        status = files > 0 ? files + " Dateien aktiv" : "Alles auf Standard";
        if (files == 0 && !was) return;
        m.setEnabledProfiles(on);
        List<String> before = List.copyOf(mc.options.resourcePacks);
        mc.options.refreshResourcePacks(m); // lädt selbst neu, wenn sich die Liste geändert hat
        if (before.equals(mc.options.resourcePacks)) mc.reloadResources();
    }

    static int build(Map<String, TpCat> cats, Path out) throws IOException {
        TpCat all = cats.getOrDefault(ALL, new TpCat());
        Map<String, byte[]> files = new TreeMap<>();
        for (TpCategories.Cat c : TpCategories.all()) {
            TpCat t = cats.getOrDefault(c.key(), new TpCat());
            if (!t.needsFiles() && !all.recolors()) continue;
            TpCat pre = TpPresets.get(t.style);
            boolean look = pre != null || t.recolors() || all.recolors();
            Map<String, byte[]> own = new TreeMap<>();
            TpLibrary.Style st = t.style.isEmpty() ? null : TpLibrary.style(c.key(), t.style);
            if (look || t.animSpeed != 100) for (String a : baseImages(c)) {
                byte[] b = base(a), meta = base(a + ".mcmeta");
                if (b == null) continue;
                if (c.key().equals("egapple")) {
                    // hat in Minecraft kein eigenes Bild: eigenes anlegen und das Modell darauf zeigen lassen
                    if (st != null) break;
                    a = "assets/minecraft/textures/item/pvputils_egapple.png";
                    own.put("assets/minecraft/models/item/enchanted_golden_apple.json",
                            "{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"minecraft:item/pvputils_egapple\"}}".getBytes(StandardCharsets.UTF_8));
                }
                own.put(a, b);
                if (meta != null) own.put(a + ".mcmeta", meta);
            }
            if (st != null) for (String a : st.assets()) { own.put(a, st.read(a)); if (a.endsWith(".png") && !st.files.containsKey(a + ".mcmeta")) own.remove(a + ".mcmeta"); }
            for (var e : own.entrySet()) {
                byte[] b = e.getValue();
                try {
                    if (look && e.getKey().endsWith(".png")) {
                        TpImage im = TpImage.read(b);
                        TpCategories.Kind kind = TpCategories.kindOf(c, e.getKey());
                        if (pre != null) im = im.apply(pre, null, kind);
                        b = png(im.apply(t, all, kind));
                    }
                    else if (t.animSpeed != 100 && e.getKey().endsWith(".png.mcmeta")) b = speed(b, t.animSpeed);
                } catch (Exception ex) { System.err.println("[PvP Utils] Bild unverändert übernommen: " + e.getKey() + " (" + ex + ")"); }
                files.put(e.getKey(), b);
            }
        }
        write(out, files);
        return files.size();
    }

    private static byte[] png(TpImage img) throws IOException {
        Path tmp = Files.createTempFile("pvputils", ".png");
        try (NativeImage n = img.toNative()) { n.writeTo(tmp); return Files.readAllBytes(tmp); } finally { Files.deleteIfExists(tmp); }
    }

    /** Tempo einer Animation ändern (Zeiten in der .mcmeta umrechnen). */
    private static byte[] speed(byte[] b, int pct) {
        JsonObject o = JsonParser.parseString(new String(b, StandardCharsets.UTF_8)).getAsJsonObject();
        JsonObject a = o.getAsJsonObject("animation");
        if (a == null) return b;
        int ft = a.has("frametime") ? a.get("frametime").getAsInt() : 1;
        a.addProperty("frametime", Math.max(1, Math.round(ft * 100f / pct)));
        if (a.has("frames")) { JsonArray fr = a.getAsJsonArray("frames");
            for (JsonElement e : fr) if (e.isJsonObject() && e.getAsJsonObject().has("time")) {
                JsonObject f = e.getAsJsonObject(); f.addProperty("time", Math.max(1, Math.round(f.get("time").getAsInt() * 100f / pct)));
            } }
        return o.toString().getBytes(StandardCharsets.UTF_8);
    }

    /** Schreibt nur geänderte Dateien und räumt alte weg – aber nur in einem Ordner, den die Mod selbst angelegt hat. */
    private static void write(Path out, Map<String, byte[]> files) throws IOException {
        if (Files.exists(out) && !Files.exists(out.resolve(MARKER))) throw new IOException("Ordner gehört nicht zu PvP Utils: " + out);
        if (files.isEmpty() && !Files.exists(out)) return;
        Files.createDirectories(out);
        Map<String, byte[]> todo = new TreeMap<>(files);
        todo.put(MARKER, "Von PvP Utils erzeugt. Wird beim Übernehmen im Texturen-Studio überschrieben.".getBytes(StandardCharsets.UTF_8));
        todo.put("pack.mcmeta", ("{\"pack\":{\"description\":\"§dPvP Utils §7- deine Texturen\",\"pack_format\":75,\"min_format\":[75,0],\"max_format\":[75,0]}}").getBytes(StandardCharsets.UTF_8));
        Set<Path> keep = new HashSet<>();
        for (var e : todo.entrySet()) {
            Path f = out.resolve(e.getKey()).normalize();
            if (!f.startsWith(out)) continue;
            keep.add(f);
            if (Files.exists(f) && Files.size(f) == e.getValue().length && java.util.Arrays.equals(Files.readAllBytes(f), e.getValue())) continue;
            Files.createDirectories(f.getParent());
            Files.write(f, e.getValue());
        }
        List<Path> old;
        try (Stream<Path> s = Files.walk(out)) { old = s.filter(Files::isRegularFile).filter(f -> !keep.contains(f)).toList(); }
        for (Path f : old) Files.delete(f);
    }
}
