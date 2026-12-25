package dev.pvputils.play;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Himmel-Bilder: mitgelieferte und eigene aus dem Ordner config/pvputils-sky (PNG oder JPG). */
public final class SkyImages {
    private SkyImages() {}
    public static final Path FOLDER = FabricLoader.getInstance().getConfigDir().resolve("pvputils-sky");
    /** Schlüssel -> Name im Menü */
    private static final Map<String, String> BUILTIN = new LinkedHashMap<>();
    static { BUILTIN.put("", "Normal"); BUILTIN.put("tag", "Sommertag"); BUILTIN.put("abend", "Abendrot"); BUILTIN.put("galaxie", "Galaxie"); BUILTIN.put("nebel", "Roter Nebel"); BUILTIN.put("vapor", "Vaporwave"); }
    /** Fertig geladenes Bild. pano = Rundum-Bild (2:1), sonst wird es gespiegelt um dich herum gelegt */
    static final class Img { Identifier id; boolean pano, failed; int horizon = 0x808080, w, h; volatile NativeImage ready; long used; boolean started; }
    private static final Map<String, Img> LOADED = new LinkedHashMap<>();
    private static int next;

    /** Alle Schlüssel zur Auswahl; eigene heißen "datei:name.png". */
    public static List<String> keys() {
        List<String> l = new ArrayList<>(BUILTIN.keySet());
        if (Files.isDirectory(FOLDER)) try (var ds = Files.newDirectoryStream(FOLDER)) { List<String> own = new ArrayList<>(); for (Path p : ds) if (image(p)) own.add("datei:" + p.getFileName()); own.sort(String.CASE_INSENSITIVE_ORDER); l.addAll(own.subList(0, Math.min(60, own.size()))); } catch (Exception ignored) {}
        return l;
    }
    public static String name(String key) { String n = BUILTIN.get(key); if (n != null) return n; String f = key.startsWith("datei:") ? key.substring(6) : key; int i = f.lastIndexOf('.'); return i > 0 ? f.substring(0, i) : f; }
    public static boolean image(Path p) { String n = p.getFileName().toString().toLowerCase(Locale.ROOT); return n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg"); }
    /** Bilder in den Ordner kopieren; gibt den Schlüssel vom letzten zurück oder null. */
    public static String add(List<Path> files) {
        String last = null;
        for (Path p : files) if (Files.isRegularFile(p) && image(p)) try { Files.createDirectories(FOLDER); Path to = FOLDER.resolve(p.getFileName().toString()); if (!Files.exists(to) || !Files.isSameFile(p, to)) Files.copy(p, to, StandardCopyOption.REPLACE_EXISTING); last = "datei:" + to.getFileName(); drop(last); } catch (Exception e) { System.out.println("[BankPvP] Himmel-Bild nicht kopiert: " + e); }
        return last;
    }
    private static void drop(String key) { Img i = LOADED.remove(key); if (i != null && i.id != null) { SkyLayers.forget(i.id); MinecraftClient.getInstance().getTextureManager().destroyTexture(i.id); } }

    /** Fürs Menü */
    public static Identifier preview(String key) { Img i = get(key); return i == null ? null : i.id; }
    public static int[] size(String key) { Img i = LOADED.get(key); return i == null || i.w == 0 ? null : new int[]{i.w, i.h}; }

    /** Bild zum Zeichnen oder null, solange es lädt (das Lesen läuft nebenher, damit nichts ruckelt). */
    static Img get(String key) {
        if (key == null || key.isEmpty()) return null; long now = System.currentTimeMillis();
        Img i = LOADED.computeIfAbsent(key, k -> new Img()); i.used = now; if (i.id != null) return i; if (i.failed) return null;
        if (i.ready != null) {
            i.id = Identifier.of("pvputils", "sky/" + next++); NativeImage n = i.ready; i.ready = null; MinecraftClient.getInstance().getTextureManager().registerTexture(i.id, new NativeImageBackedTexture(() -> "pvputils sky", n));
            // höchstens drei gleichzeitig behalten (große Bilder brauchen viel Speicher)
            while (LOADED.size() > 3) { String old = null; long t = Long.MAX_VALUE; for (var e : LOADED.entrySet()) if (e.getValue() != i && e.getValue().used < t) { t = e.getValue().used; old = e.getKey(); } if (old == null || now - t < 3000) break; drop(old); }
            return i;
        }
        if (!i.started) { i.started = true; Thread t = new Thread(() -> load(key, i), "BankPvP-Himmel"); t.setDaemon(true); t.start(); }
        return null;
    }
    private static void load(String key, Img i) {
        try {
            BufferedImage b; if (key.startsWith("datei:")) { Path p = FOLDER.resolve(key.substring(6)).normalize(); if (!p.startsWith(FOLDER)) throw new IllegalArgumentException(); b = javax.imageio.ImageIO.read(p.toFile()); }
            else try (var in = MinecraftClient.getInstance().getResourceManager().open(Identifier.of("pvputils", "textures/sky/" + key + ".jpg"))) { b = javax.imageio.ImageIO.read(in); }
            if (b == null) throw new IllegalArgumentException("kein Bild");
            int w = b.getWidth(), h = b.getHeight(); i.pano = Math.abs(w / (double) h - 2) < .06;
            int mw = Math.min(4096, w), mh = Math.max(1, (int) Math.round(h * (mw / (double) w))); if (mh > 4096) { mw = Math.max(1, mw * 4096 / mh); mh = 4096; }
            if (mw != w || mh != h) { BufferedImage s = new BufferedImage(mw, mh, BufferedImage.TYPE_INT_RGB); var g = s.createGraphics(); g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR); g.drawImage(b, 0, 0, mw, mh, null); g.dispose(); b = s; w = mw; h = mh; }
            NativeImage n = new NativeImage(w, h, false); int[] row = new int[w]; long r = 0, g = 0, l = 0; int hz = i.pano ? h / 2 - 1 : h - 1, c = 0;
            for (int y = 0; y < h; y++) { b.getRGB(0, y, w, 1, row, 0, w); for (int x = 0; x < w; x++) { n.setColorArgb(x, y, row[x] | 0xFF000000); if (y <= hz && y > hz - Math.max(2, h / 24)) { r += row[x] >> 16 & 255; g += row[x] >> 8 & 255; l += row[x] & 255; c++; } } }
            if (c > 0) i.horizon = (int) (r / c) << 16 | (int) (g / c) << 8 | (int) (l / c);
            i.w = w; i.h = h; i.ready = n;
        } catch (Throwable t) { i.failed = true; System.out.println("[BankPvP] Himmel-Bild " + key + " geht nicht: " + t); }
    }
}
