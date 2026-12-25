package dev.pvputils.cos;

import dev.pvputils.config.ModConfig;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Cape-Manager: eigene Bilder als Umhang. Sie liegen in config/pvputils-capes; andere mit der Mod bekommen nur das verkleinerte Umhang-Bild. */
public final class Capes {
    private Capes() {}
    public static final String KEY = "eigen";
    public static final Path FOLDER = FabricLoader.getInstance().getConfigDir().resolve("pvputils-capes");
    /** Umhang-Bild: Außenseite links, Innenseite rechts, je 80x128 */
    static final int W = 80, H = 128, MAX_BYTES = 24_000;
    /** Einstellungen pro Bild: Zoom in %, Lage waagerecht und senkrecht (-100..100), 1 = Bild auch innen */
    public static final int ZOOM = 0, X = 1, Y = 2, INSIDE = 3; private static final int[] DEF = {100, 0, 0, 1};

    private static ModConfig c() { return ModConfig.get(); }
    public static boolean image(Path p) { String n = p.getFileName().toString().toLowerCase(Locale.ROOT); return n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg"); }
    private static List<String> names; private static long listed;
    /** Dateinamen aller eigenen Umhänge. */
    public static List<String> list() {
        long now = System.currentTimeMillis(); if (names != null && now - listed < 1500) return names; listed = now; List<String> l = new ArrayList<>();
        if (Files.isDirectory(FOLDER)) try (var ds = Files.newDirectoryStream(FOLDER)) { for (Path p : ds) if (image(p)) { l.add(p.getFileName().toString()); if (l.size() >= 100) break; } } catch (Exception ignored) {}
        l.sort(String.CASE_INSENSITIVE_ORDER); return names = l;
    }
    public static void refresh() { names = null; SRC.clear(); for (Made m : OWN.values()) drop(m); OWN.clear(); share = null; shareFor = ""; }
    /** Bilder hinzufügen; gibt den Namen vom letzten zurück oder null. */
    public static String add(List<Path> files) {
        String last = null;
        for (Path p : files) if (Files.isRegularFile(p) && image(p)) try {
            if (Files.size(p) > 30_000_000 || javax.imageio.ImageIO.read(p.toFile()) == null) continue;
            Files.createDirectories(FOLDER); String n = p.getFileName().toString().replaceAll("[^\\p{L}\\p{N} ._()-]", "_"); Path to = FOLDER.resolve(n);
            if (!p.toAbsolutePath().normalize().equals(to.toAbsolutePath().normalize())) { int i = n.lastIndexOf('.'); for (int k = 2; Files.exists(to) && Files.mismatch(p, to) >= 0; k++) to = FOLDER.resolve(n.substring(0, i) + " " + k + n.substring(i)); if (!Files.exists(to)) Files.copy(p, to); }
            last = to.getFileName().toString();
        } catch (Exception e) { System.out.println("[BankPvP] Umhang nicht übernommen: " + e); }
        names = null; return last;
    }
    /** Datei löschen (nur aus dem Cape-Ordner; dein Original bleibt, wo es war). */
    public static void delete(String n) {
        try { Path p = FOLDER.resolve(n).normalize(); if (p.getParent().equals(FOLDER)) Files.deleteIfExists(p); } catch (Exception ignored) {}
        c().capeSet.remove(n); if (n.equals(c().capeOwn)) { c().capeOwn = ""; if (KEY.equals(Cosmetics.pick(CosLibrary.Cat.CAPE))) Cosmetics.pick(CosLibrary.Cat.CAPE, null); } names = null; ModConfig.save();
    }
    public static void wear(String n) { c().capeOwn = n == null ? "" : n; Cosmetics.pick(CosLibrary.Cat.CAPE, n == null ? null : KEY); ModConfig.save(); }
    public static boolean worn(String n) { return n.equals(c().capeOwn) && KEY.equals(Cosmetics.pick(CosLibrary.Cat.CAPE)); }
    public static int[] set(String n) { int[] s = c().capeSet.get(n); if (s == null || s.length != 4) return DEF.clone(); return new int[]{Math.max(100, Math.min(400, s[0])), Math.max(-100, Math.min(100, s[1])), Math.max(-100, Math.min(100, s[2])), s[3] == 0 ? 0 : 1}; }
    public static void set(String n, int i, int v) { int[] s = set(n); s[i] = v; c().capeSet.put(n, s); }

    // ------------------------------------------------------------ Bild zuschneiden

    private static final Map<String, BufferedImage> SRC = new LinkedHashMap<>(8, .75f, true);
    private static BufferedImage source(String n) {
        BufferedImage b = SRC.get(n); if (b != null) return b;
        try { b = javax.imageio.ImageIO.read(FOLDER.resolve(n).toFile()); } catch (Exception e) { return null; } if (b == null) return null;
        int m = Math.max(b.getWidth(), b.getHeight()); if (m > 1024) b = scale(b, 0, 0, b.getWidth(), b.getHeight(), Math.max(1, b.getWidth() * 1024 / m), Math.max(1, b.getHeight() * 1024 / m), BufferedImage.TYPE_INT_ARGB);
        SRC.put(n, b); if (SRC.size() > 12) { var it = SRC.keySet().iterator(); it.next(); it.remove(); } return b;
    }
    private static BufferedImage scale(BufferedImage b, double x, double y, double w, double h, int tw, int th, int type) {
        // in Schritten halbieren, dann wird es beim Verkleinern nicht pixelig
        BufferedImage s = b; while (w / tw > 2 && h / th > 2) { BufferedImage n = new BufferedImage(Math.max(1, s.getWidth() / 2), Math.max(1, s.getHeight() / 2), BufferedImage.TYPE_INT_ARGB); var g = n.createGraphics(); g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR); g.drawImage(s, 0, 0, n.getWidth(), n.getHeight(), null); g.dispose(); double fx = n.getWidth() / (double) s.getWidth(), fy = n.getHeight() / (double) s.getHeight(); x *= fx; w *= fx; y *= fy; h *= fy; s = n; }
        BufferedImage o = new BufferedImage(tw, th, type); var g = o.createGraphics(); boolean up = w <= tw; g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, up && b.getWidth() <= 128 ? RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR : RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(s, new java.awt.geom.AffineTransform(tw / w, 0, 0, th / h, -x * tw / w, -y * th / h), null); g.dispose(); return o;
    }
    /** Ist das schon eine fertige Umhang-Vorlage (64x32, 128x64 ...)? Dann ist unten rechts alles leer. */
    public static boolean template(String n) {
        BufferedImage b = source(n); if (b == null || b.getWidth() != b.getHeight() * 2 || b.getWidth() % 64 != 0) return false; int k = b.getWidth() / 64;
        for (int x = 24; x < 34; x++) for (int y = 23; y < 32; y += 2) if ((b.getRGB(x * k, y * k) >>> 24) > 10) return false;
        for (int x = 2; x < 10; x += 3) for (int y = 2; y < 16; y += 4) if ((b.getRGB(x * k, y * k) >>> 24) > 10) return true; return false;
    }
    /** Beide Seiten nebeneinander, 160x128. */
    static BufferedImage art(String n) {
        BufferedImage b = source(n); if (b == null) return null; BufferedImage o = new BufferedImage(W * 2, H, BufferedImage.TYPE_INT_RGB); var g = o.createGraphics(); g.setColor(new java.awt.Color(0x1A1A1F)); g.fillRect(0, 0, W * 2, H);
        if (template(n)) { double k = b.getWidth() / 64.; g.drawImage(scale(b, k, k, 10 * k, 16 * k, W, H, BufferedImage.TYPE_INT_ARGB), 0, 0, null); g.drawImage(scale(b, 12 * k, k, 10 * k, 16 * k, W, H, BufferedImage.TYPE_INT_ARGB), W, 0, null); g.dispose(); return o; }
        int[] s = set(n); double bw = b.getWidth(), bh = b.getHeight(), z = s[ZOOM] / 100., w = Math.min(bw, bh * W / H) / z, h = w * H / W, x = (bw - w) / 2 * (1 + s[X] / 100.), y = (bh - h) / 2 * (1 + s[Y] / 100.);
        BufferedImage p = scale(b, x, y, w, h, W, H, BufferedImage.TYPE_INT_ARGB); g.drawImage(p, 0, 0, null);
        if (s[INSIDE] == 1) g.drawImage(p, W, 0, null); else { BufferedImage m = scale(b, 0, 0, bw, bh, 1, 1, BufferedImage.TYPE_INT_RGB); g.setColor(new java.awt.Color(m.getRGB(0, 0)).darker()); g.fillRect(W, 0, W, H); }
        g.dispose(); return o;
    }
    /** In Minecrafts Umhang-Vorlage (512x256) setzen, Kanten in der Farbe vom Rand. */
    private static NativeImage sheet(BufferedImage a) {
        NativeImage o = new NativeImage(512, 256, true);
        for (int y = 0; y < H; y++) { for (int x = 0; x < W; x++) { o.setColorArgb(8 + x, 8 + y, 0xFF000000 | a.getRGB(x, y)); o.setColorArgb(96 + x, 8 + y, 0xFF000000 | a.getRGB(W + x, y)); } for (int x = 0; x < 8; x++) { o.setColorArgb(x, 8 + y, 0xFF000000 | a.getRGB(0, y)); o.setColorArgb(88 + x, 8 + y, 0xFF000000 | a.getRGB(W - 1, y)); } }
        for (int x = 0; x < W; x++) for (int y = 0; y < 8; y++) { o.setColorArgb(8 + x, y, 0xFF000000 | a.getRGB(x, 0)); o.setColorArgb(88 + x, y, 0xFF000000 | a.getRGB(x, H - 1)); } return o;
    }

    // ------------------------------------------------------------ Texturen

    private static final class Made { Identifier id; String set; long used; }
    private static final Map<String, Made> OWN = new LinkedHashMap<>(16, .75f, true); private static int next;
    private static Identifier put(NativeImage i) { Identifier id = Identifier.of("pvputils", "cape/" + next++); MinecraftClient.getInstance().getTextureManager().registerTexture(id, new NativeImageBackedTexture(() -> "pvputils cape", i)); return id; }
    private static void drop(Made m) { if (m.id != null) MinecraftClient.getInstance().getTextureManager().destroyTexture(m.id); }
    /** Fertige Textur eines eigenen Umhangs oder null. */
    public static Identifier own(String n) {
        if (n == null || n.isEmpty()) return null; String s = java.util.Arrays.toString(set(n)); Made m = OWN.get(n); if (m != null && m.set.equals(s)) return m.id;
        BufferedImage a = art(n); if (a == null) return null; if (m != null) drop(m); m = new Made(); m.set = s; m.id = put(sheet(a)); OWN.put(n, m);
        if (OWN.size() > 48) { var it = OWN.values().iterator(); drop(it.next()); it.remove(); } return m.id;
    }
    /** Umhang für dieses Outfit: der eigene oder der von jemand anderem (sobald er geladen ist). */
    static Identifier of(Look l) { return l.self ? own(c().capeOwn) : other(l.cape); }

    // ------------------------------------------------------------ Austausch mit anderen

    private static volatile byte[] share; private static volatile String shareFor = "", shareHash; private static boolean working;
    /** Prüfsumme vom getragenen Umhang oder null, solange er noch vorbereitet wird. */
    public static String hash() {
        String n = c().capeOwn, k = n + java.util.Arrays.toString(set(n)); if (n.isEmpty()) return null; if (k.equals(shareFor)) return shareHash;
        if (!working && System.currentTimeMillis() - changed(k) > 1200) { working = true; BufferedImage a = art(n); Thread t = new Thread(() -> { try { byte[] d = a == null ? null : pack(a); share = d; shareHash = d == null ? null : sum(d); shareFor = k; } catch (Throwable e) { shareFor = k; shareHash = null; } finally { working = false; } }, "BankPvP-Cape"); t.setDaemon(true); t.start(); }
        return null;
    }
    private static String lastKey = ""; private static long lastAt; private static long changed(String k) { if (!k.equals(lastKey)) { lastKey = k; lastAt = System.currentTimeMillis(); } return lastAt; }
    /** Bild zum Hochladen, passend zur Prüfsumme. */
    public static byte[] data(String hash) { return hash != null && hash.equals(shareHash) ? share : null; }
    public static String sum(byte[] d) throws Exception { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(d)).substring(0, 32); }
    /** So klein wie nötig: PNG, wenn es klein genug ist (Pixel-Bilder), sonst JPG. */
    static byte[] pack(BufferedImage a) throws Exception {
        ByteArrayOutputStream o = new ByteArrayOutputStream(); javax.imageio.ImageIO.write(a, "png", o); if (o.size() <= 14_000) return o.toByteArray();
        for (float q = .92f; q > .3f; q -= .12f) { o.reset(); var w = javax.imageio.ImageIO.getImageWritersByFormatName("jpg").next(); var p = w.getDefaultWriteParam(); p.setCompressionMode(javax.imageio.ImageWriteParam.MODE_EXPLICIT); p.setCompressionQuality(q); try (var s = javax.imageio.ImageIO.createImageOutputStream(o)) { w.setOutput(s); w.write(null, new javax.imageio.IIOImage(a, null, null), p); } w.dispose(); if (o.size() <= MAX_BYTES) return o.toByteArray(); }
        return null;
    }
    private static final class Got { volatile BufferedImage img; Identifier id; long used, tried; boolean asked; }
    private static final Map<String, Got> OTHERS = new ConcurrentHashMap<>();
    static Identifier other(String hash) {
        if (hash == null || !c().syncCapes) return null; long now = System.currentTimeMillis(); Got g = OTHERS.computeIfAbsent(hash, k -> new Got()); g.used = now; if (g.id != null) return g.id;
        if (g.img != null) {
            g.id = put(sheet(g.img)); g.img = null;
            while (OTHERS.size() > 40) { String old = null; long t = Long.MAX_VALUE; for (var e : OTHERS.entrySet()) if (e.getValue().used < t) { t = e.getValue().used; old = e.getKey(); } if (old == null || now - t < 5000) break; Got o = OTHERS.remove(old); if (o.id != null) MinecraftClient.getInstance().getTextureManager().destroyTexture(o.id); }
            return g.id;
        }
        if (now - g.tried > (g.asked ? 60_000 : 0)) { g.tried = now; g.asked = true; dev.pvputils.sync.Sync.cape(hash, d -> { try { g.img = read(d, hash); } catch (Exception e) { System.out.println("[BankPvP] Umhang von jemand anderem nicht lesbar"); } }); }
        return null;
    }
    /** Fremdes Bild prüfen: richtige Prüfsumme, genau die richtige Größe, erst dann lesen. */
    static BufferedImage read(byte[] d, String hash) throws Exception {
        if (d == null || d.length > MAX_BYTES || !sum(d).equals(hash)) throw new IllegalArgumentException();
        try (var s = javax.imageio.ImageIO.createImageInputStream(new ByteArrayInputStream(d))) { var it = javax.imageio.ImageIO.getImageReaders(s); if (!it.hasNext()) throw new IllegalArgumentException(); var r = it.next(); try { String f = r.getFormatName().toLowerCase(Locale.ROOT); if (!f.equals("png") && !f.startsWith("jp")) throw new IllegalArgumentException(); r.setInput(s); if (r.getWidth(0) != W * 2 || r.getHeight(0) != H) throw new IllegalArgumentException(); return r.read(0); } finally { r.dispose(); } }
    }
}
