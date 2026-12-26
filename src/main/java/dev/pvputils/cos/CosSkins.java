package dev.pvputils.cos;

import dev.pvputils.cos.CosLibrary.Cat;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.component.type.ProfileComponent;
import net.minecraft.entity.player.PlayerSkinType;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.util.AssetInfo;
import net.minecraft.util.Identifier;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static dev.pvputils.cos.Cos.cl;
import static dev.pvputils.cos.Cos.mix;
import static dev.pvputils.cos.Cos.r;

/** Skins von Kumpels, Umhänge und umgefärbte Bilder. */
public final class CosSkins {
    private CosSkins() {}
    /** Hier kann man eigene Skin-Bilder (64x64 PNG) hineinlegen: Dateiname = Name vom Kumpel. */
    public static final Path FOLDER = FabricLoader.getInstance().getConfigDir().resolve("pvputils-skins");
    public enum State { LOADING, OK, MISSING }
    private static final class Friend { Cos.Who who; State state = State.LOADING; CompletableFuture<?> job; long tried; }
    private static final Map<String, Friend> FRIENDS = new HashMap<>();
    private static final class Made { Identifier id; long bytes, used; }
    private static final Map<String, Made> MADE = new java.util.LinkedHashMap<>(16, .75f, true);
    private static long bytes;
    private static int next;

    // ------------------------------------------------------------ Kumpels

    public static boolean validName(String n) { return n != null && n.matches("[A-Za-z0-9_]{2,16}"); }

    /** Namen der Skin-Bilder im Ordner. */
    public static List<String> files() {
        List<String> l = new ArrayList<>();
        if (Files.isDirectory(FOLDER)) try (var ds = Files.newDirectoryStream(FOLDER, "*.png")) { for (Path p : ds) { String n = p.getFileName().toString(); l.add(n.substring(0, n.length() - 4)); if (l.size() >= 40) break; } } catch (Exception ignored) {}
        l.sort(String.CASE_INSENSITIVE_ORDER);
        return l;
    }

    /** Eigener Skin, ohne die Änderungen von hier. */
    public static Cos.Who self() {
        MinecraftClient mc = MinecraftClient.getInstance();
        SkinTextures s = Cosmetics.me().original;
        if (s == null) s = mc.player != null ? mc.player.getSkin() : DefaultSkinHelper.getSkinTextures(mc.getGameProfile());
        return new Cos.Who(s.body().texturePath(), s.model() == PlayerSkinType.SLIM);
    }

    public static State state(String name) { find(name); return FRIENDS.get(name.toLowerCase(Locale.ROOT)).state; }
    /** Skin vom Kumpel; solange er lädt oder fehlt, der eigene. */
    public static Cos.Who friend(String name) { return friend(name, Cosmetics.me()); }
    /** Fehlt der Kumpel, dann der Skin von dem, der das Outfit trägt. */
    static Cos.Who friend(String name, Look l) {
        Cos.Who w = name == null || name.isBlank() ? null : find(name); if (w != null) return w;
        if (l.self) return self();
        SkinTextures s = l.original == null ? DefaultSkinHelper.getSteve() : l.original; return new Cos.Who(s.body().texturePath(), s.model() == PlayerSkinType.SLIM);
    }
    private static Cos.Who find(String name) {
        String key = name.toLowerCase(Locale.ROOT);
        Friend f = FRIENDS.computeIfAbsent(key, k -> new Friend());
        long now = System.currentTimeMillis();
        MinecraftClient mc = MinecraftClient.getInstance();
        if (f.who != null || f.job != null && !f.job.isDone() || now - f.tried < (f.tried == 0 ? 0 : 60_000)) return f.who;
        f.tried = now;
        try {
            for (String n : files()) if (n.equalsIgnoreCase(name)) { f.who = fromFile(FOLDER.resolve(n + ".png")); f.state = f.who == null ? State.MISSING : State.OK; return f.who; }
            if (!validName(name)) { f.state = State.MISSING; return null; }
            if (mc.getNetworkHandler() != null) for (PlayerListEntry e : mc.getNetworkHandler().getPlayerList()) if (e.getProfile().name().equalsIgnoreCase(name) && e.getSkinTextures().body() instanceof AssetInfo.SkinAssetInfo) { set(f, e.getSkinTextures()); return f.who; }
            // wie bei einem Spieler-Kopf: Minecraft fragt den Namen bei Mojang ab
            f.job = mc.getPlayerSkinCache().getFuture(ProfileComponent.ofDynamic(name)).handle((o, err) -> { mc.execute(() -> { if (err == null && o.isPresent() && o.get().getTextures().body() instanceof AssetInfo.SkinAssetInfo) set(f, o.get().getTextures()); else f.state = State.MISSING; }); return null; });
        } catch (Throwable t) { f.state = State.MISSING; }
        return f.who;
    }
    private static void set(Friend f, SkinTextures s) { f.who = new Cos.Who(s.body().texturePath(), s.model() == PlayerSkinType.SLIM); f.state = State.OK; }
    public static void reload() { FRIENDS.clear(); }

    private static Cos.Who fromFile(Path p) {
        try (var in = Files.newInputStream(p)) {
            NativeImage a = NativeImage.read(in);
            if (a.getWidth() != 64 || a.getHeight() != 64 && a.getHeight() != 32) { a.close(); return null; }
            if (a.getHeight() == 32) { NativeImage b = new NativeImage(64, 64, true); copy(a, b, 0, 0, 64, 32, 0, 0); copy(a, b, 0, 16, 16, 16, 16, 48); copy(a, b, 40, 16, 16, 16, 32, 48); a.close(); a = b; }
            return new Cos.Who(register(a), a.getColorArgb(54, 20) >>> 24 == 0);
        } catch (Exception e) { return null; }
    }
    private static void copy(NativeImage a, NativeImage b, int x, int y, int w, int h, int tx, int ty) { for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) b.setColorArgb(tx + i, ty + j, a.getColorArgb(x + i, y + j)); }

    // ------------------------------------------------------------ Bilder lesen und anlegen

    private static Identifier register(NativeImage img) {
        Identifier n = Identifier.of("pvputils", "cos/made" + next++);
        MinecraftClient.getInstance().getTextureManager().registerTexture(n, new NativeImageBackedTexture(() -> "pvputils cosmetic", img));
        return n;
    }
    /** Kopie der Pixel; null = nicht lesbar. */
    private static NativeImage read(Identifier id) {
        MinecraftClient mc = MinecraftClient.getInstance();
        try {
            if (mc.getTextureManager().getTexture(id) instanceof NativeImageBackedTexture t && t.getImage() != null) { NativeImage s = t.getImage(), o = new NativeImage(s.getWidth(), s.getHeight(), false); o.copyFrom(s); return o; }
            try (var in = mc.getResourceManager().open(id)) { return NativeImage.read(in); }
        } catch (Throwable t) { return null; }
    }
    /** Selbst gemachtes Bild unter einem Schlüssel; nur einmal gerechnet. Lange nicht benutzte werden wieder gelöscht. */
    private static Identifier made(String key, java.util.function.Supplier<NativeImage> f) {
        long now = System.currentTimeMillis(); Made m = MADE.get(key);
        if (m != null) { m.used = now; return m.id; }
        NativeImage i = f.get();
        if (i == null) return null;
        m = new Made(); m.bytes = i.getWidth() * i.getHeight() * 4L; m.used = now; m.id = register(i); MADE.put(key, m); bytes += m.bytes;
        for (var it = MADE.values().iterator(); bytes > 64_000_000 && it.hasNext(); ) { Made o = it.next(); if (now - o.used < 5000) break; it.remove(); bytes -= o.bytes; MinecraftClient.getInstance().getTextureManager().destroyTexture(o.id); }
        return m.id;
    }

    // ------------------------------------------------------------ Umfärben

    /** Farbe eines Pixels in den Farbton von own bringen; Schwarz und dunkles Grau bleiben. */
    static int recolor(int rgb, int own) {
        float[] c = java.awt.Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, null), o = java.awt.Color.RGBtoHSB(own >> 16 & 255, own >> 8 & 255, own & 255, null);
        if (c[1] < .2f && c[2] < .5f) return rgb & 0xFFFFFF;
        float s = c[1] < .2f ? o[1] * .62f : Math.min(1, o[1] * (.45f + .7f * c[1]));
        return Cos.hsb(o[0], s, c[2] * (.4f + .6f * o[2]));
    }
    /** Atlas in einer eigenen Farbe. */
    static Identifier tinted(Identifier base, int own) {
        Identifier id = made("atlas/" + base.getPath() + "/" + own, () -> { NativeImage a = read(base); if (a != null) for (int y = 0; y < a.getHeight(); y++) for (int x = 0; x < a.getWidth(); x++) { int c = a.getColorArgb(x, y); if (c >>> 24 != 0) a.setColorArgb(x, y, c & 0xFF000000 | recolor(c, own)); } return a; });
        return id == null ? base : id;
    }
    private static int lum(int c) { return ((c >> 16 & 255) * 77 + (c >> 8 & 255) * 150 + (c & 255) * 29) >> 8; }
    /** Skin als goldene Statue. */
    static Identifier gold(Identifier skin) {
        Identifier id = made("gold/" + skin, () -> { NativeImage a = read(skin); if (a != null) for (int y = 0; y < a.getHeight(); y++) for (int x = 0; x < a.getWidth(); x++) { int c = a.getColorArgb(x, y); if (c >>> 24 == 0) continue; float l = (float) Math.sqrt(lum(c) / 255f) * .8f + r(x * 7 + y, 3) * .1f + ((x + y) % 7 == 0 ? .1f : 0); a.setColorArgb(x, y, c & 0xFF000000 | (l < .5 ? mix(0x6E4208, 0xD9972A, l * 2) : mix(0xD9972A, 0xFFEDA8, cl(l * 2 - 1)))); } return a; });
        return id == null ? skin : id;
    }

    // ------------------------------------------------------------ Umhang

    private static final java.util.Set<String> LIVING = java.util.Set.of("drachen", "oni", "torii", "schaedel", "diamant", "kristall", "gewitter", "platine", "wolf", "nebula", "aurora", "magma", "void", "frost", "carbon", "neonstadt", "prisma", "kintsugi");
    /** Umhang-Bild (Minecraft-Vorlage, 8-fach): leuchtende Stellen pulsieren, dazu Farbe oder Regenbogen nach der Einstellung. */
    public static Identifier cape(String key) { return cape(key, Cosmetics.me()); }
    static Identifier cape(String key, Look l) {
        if (key.equals(Capes.KEY)) { Identifier o = Capes.of(l); return o != null ? o : Identifier.of("pvputils", "textures/cos/cape/carbon.png"); }
        if (RUNNING.containsKey(key)) return running(key, l);
        if (key.equals("land")) return flagCape(l.land(Cat.CAPE));
        Identifier base = Identifier.of("pvputils", "textures/cos/cape/" + key + ".png");
        int mode = l.mode(Cat.CAPE), color = mode == 1 ? l.color(Cat.CAPE) : Cos.rainbow(System.currentTimeMillis() / (l.self ? 1 : 3) % 3_600_000L / 1000f);
        boolean lives = LIVING.contains(key); Cos.Who who = key.equals("kumpel") ? friend(l.friendOf(Cat.CAPE), l) : null;
        if (mode == 0 && !lives && who == null) return base;
        // nur der eigene getragene Umhang bewegt sich, alle anderen stehen still (spart Speicher)
        int fr = lives && l.self && key.equals(l.pick(Cat.CAPE)) ? (int) (System.currentTimeMillis() / 125 % 24) : 5;
        Identifier id = made("cape/" + key + "/" + (mode == 0 ? -1 : color) + "/" + (lives ? fr : 0) + "/" + (who == null ? "" : who.skin()), () -> {
            NativeImage a = read(base); if (a == null) return null;
            if (lives) { NativeImage g = read(Identifier.of("pvputils", "textures/cos/cape/" + key + "_g.png")); if (g != null) { int k = a.getWidth() / g.getWidth();
                for (int y = 0; y < a.getHeight(); y++) for (int x = 0; x < a.getWidth(); x++) { int c = g.getColorArgb(x / k, y / k), al = c >>> 24, o = a.getColorArgb(x, y); if (al < 3 || o >>> 24 == 0) continue;
                    double p = .5 + .5 * Math.sin(fr / 24. * Math.PI * 2 + Math.sin(x * .045) * 1.7 + Math.cos(y * .052) * 2.1); a.setColorArgb(x, y, 0xFF000000 | mix(o & 0xFFFFFF, c & 0xFFFFFF, al / 255. * (.35 + .65 * p))); } g.close(); } }
            if (mode != 0) for (int y = 0; y < a.getHeight(); y++) for (int x = 0; x < a.getWidth(); x++) { int c = a.getColorArgb(x, y); if (c >>> 24 != 0) a.setColorArgb(x, y, c & 0xFF000000 | recolor(c, color)); }
            if (who != null) { NativeImage s = read(who.skin()); if (s != null) { face(a, s, 24, 40, 6); face(a, s, 112, 40, 6); face(a, s, 212, 52, 6); face(a, s, 308, 52, 6); s.close(); } }
            return a;
        });
        return id == null ? base : id;
    }
    /** Umhänge mit laufendem Bild: wie oft Ebene 1 und 2 pro Runde durchlaufen (+ = nach unten) */
    private static final Map<String, int[]> RUNNING = Map.of("pixelregen", new int[]{1, 2}, "synth", new int[]{4, 1}, "sterne", new int[]{1, 2}, "lava", new int[]{1, 2}, "matrix", new int[]{1, 2}, "schnee", new int[]{1, 2}, "tiefsee", new int[]{-1, -2});
    private static final Map<String, NativeImage> PARTS = new java.util.HashMap<>();
    private static Identifier running(String key, Look l) {
        int n = 64, mode = l.mode(Cat.CAPE), color = mode == 1 ? l.color(Cat.CAPE) : 0xFFFFFF, fr = (int) (System.currentTimeMillis() / (key.equals("lava") ? 130 : 62) % n);
        Identifier id = made("cape/run/" + key + "/" + fr + "/" + (mode == 1 ? color : -1), () -> {
            NativeImage s = PARTS.computeIfAbsent(key, k -> read(Identifier.of("pvputils", "textures/cos/cape/" + k + "_l.png"))); if (s == null) return null; int[] v = RUNNING.get(key); NativeImage a = new NativeImage(512, 256, true);
            for (int y = 0; y < 128; y++) { int y1 = Math.floorMod(y - fr * 128 * v[0] / n, 128), y2 = Math.floorMod(y - fr * 128 * v[1] / n, 128);
                for (int x = 0; x < 80; x++) { int c = over(over(over(s.getColorArgb(x, y), s.getColorArgb(80 + x, y1)), s.getColorArgb(160 + x, y2)), s.getColorArgb(240 + x, y)) | 0xFF000000; if (mode == 1) c = 0xFF000000 | recolor(c, color); a.setColorArgb(8 + x, 8 + y, c); a.setColorArgb(96 + x, 8 + y, c); if (x == 0) for (int i = 0; i < 8; i++) a.setColorArgb(i, 8 + y, c); if (x == 79) for (int i = 0; i < 8; i++) a.setColorArgb(88 + i, 8 + y, c); if (y == 0) for (int i = 0; i < 8; i++) a.setColorArgb(8 + x, i, c); if (y == 127) for (int i = 0; i < 8; i++) a.setColorArgb(88 + x, i, c); } }
            return a;
        });
        return id == null ? CosFlags.TALL : id;
    }
    private static int over(int a, int b) { int al = b >>> 24; if (al == 0) return a; if (al == 255) return b; int o = 0xFF; for (int s = 16; s >= 0; s -= 8) o = o << 8 | ((a >> s & 255) * (255 - al) + (b >> s & 255) * al) / 255; return o; }
    /** Länder-Flagge hochkant in die Umhang-Vorlage setzen (beide Seiten, Ränder, Kanten). */
    private static Identifier flagCape(String code) {
        Identifier id = made("cape/land/" + code, () -> {
            NativeImage s = read(CosFlags.TALL); if (s == null) return null; int n = CosFlags.of(code), X = n % CosFlags.COLS * 80, Y = n / CosFlags.COLS * 128; NativeImage a = new NativeImage(512, 256, true);
            for (int y = 0; y < 128; y++) { for (int x = 0; x < 80; x++) { int c = 0xFF000000 | s.getColorArgb(X + x, Y + y); a.setColorArgb(8 + x, 8 + y, c); a.setColorArgb(96 + x, 8 + y, c); } for (int x = 0; x < 8; x++) { a.setColorArgb(x, 8 + y, 0xFF000000 | s.getColorArgb(X, Y + y)); a.setColorArgb(88 + x, 8 + y, 0xFF000000 | s.getColorArgb(X + 79, Y + y)); } }
            for (int x = 0; x < 80; x++) for (int y = 0; y < 8; y++) { a.setColorArgb(8 + x, y, 0xFF000000 | s.getColorArgb(X + x, Y)); a.setColorArgb(88 + x, y, 0xFF000000 | s.getColorArgb(X + x, Y + 127)); } s.close(); return a;
        });
        return id == null ? CosFlags.TALL : id;
    }
    /** Gesicht (8x8, mit zweiter Schicht) groß auf ein Bild malen. */
    private static void face(NativeImage a, NativeImage skin, int x0, int y0, int k) {
        if (skin.getWidth() != 64) return;
        for (int y = -2; y < 8 * k + 2; y++) for (int x = -2; x < 8 * k + 2; x++) { if (x < 0 || y < 0 || x >= 8 * k || y >= 8 * k) { a.setColorArgb(x0 + x, y0 + y, 0xFFD9AE52); continue; } int o = skin.getColorArgb(40 + x / k, 8 + y / k), b = skin.getColorArgb(8 + x / k, 8 + y / k); a.setColorArgb(x0 + x, y0 + y, 0xFF000000 | (o >>> 24 > 127 ? o : b)); }
    }

    // ------------------------------------------------------------ Eigener Skin

    /** Ohne eigenes Bild würde Minecraft den Umhang auf die Elytra strecken. */
    private static final AssetInfo.TextureAsset ELYTRA = new AssetInfo.TextureAssetInfo(Identifier.ofVanilla("entity/equipment/wings/elytra"), Identifier.ofVanilla("textures/entity/equipment/wings/elytra.png"));
    /** Vom Mixin: Skin eines Spielers mit Umhang; Kumpel-Skin nur bei dir selbst, damit niemand wie jemand anderes aussieht. */
    public static SkinTextures apply(net.minecraft.entity.Entity e, SkinTextures s) {
        if (e == MinecraftClient.getInstance().player) Cosmetics.me().original = s;
        Look l = Cosmetics.of(e); if (l == null) return s;
        l.original = s;
        String skin = l.self ? l.pick(Cat.SKIN) : null, cape = l.def(Cat.CAPE) == null ? null : l.pick(Cat.CAPE);
        if (skin == null && cape == null) return s;
        AssetInfo.TextureAsset body = s.body(), cp = s.cape(), el = s.elytra(); PlayerSkinType model = s.model();
        if (cape != null) { Identifier id = cape(cape, l); if (el == null) el = cp != null ? cp : ELYTRA; cp = new AssetInfo.TextureAssetInfo(id, id); }
        if (skin != null) { Cos.Who w = skinned(skin, new Cos.Who(body.texturePath(), model == PlayerSkinType.SLIM), l.friendOf(Cat.SKIN)); if (!w.skin().equals(body.texturePath())) body = new AssetInfo.TextureAssetInfo(w.skin(), w.skin()); model = w.slim() ? PlayerSkinType.SLIM : PlayerSkinType.WIDE; }
        return new SkinTextures(body, cp, el, model, s.secure());
    }

    /** Skin "me" nach der Auswahl "style" umgebaut. */
    public static Cos.Who skinned(String style, Cos.Who me, String friend) {
        if (style.startsWith("kumpel")) {
            Cos.Who f = friend(friend);
            if (style.equals("kumpel_skin") || f.skin().equals(me.skin())) return f.skin().equals(me.skin()) ? me : f;
            Identifier id = made("hand/" + me.skin() + "/" + f.skin(), () -> { NativeImage a = read(me.skin()), b = read(f.skin()); if (a == null || b == null || a.getWidth() != 64 || b.getWidth() != 64) return null; arms(b, f.slim(), a, me.slim()); b.close(); return a; });
            return id == null ? me : new Cos.Who(id, me.slim());
        }
        return me;
    }

    /** Arme (beide Schichten) von b nach a kopieren, auch zwischen schmalen und breiten Armen. */
    private static void arms(NativeImage b, boolean slimB, NativeImage a, boolean slimA) {
        int wa = slimA ? 3 : 4, wb = slimB ? 3 : 4;
        for (int[] o : new int[][]{{40, 16}, {40, 32}, {32, 48}, {48, 48}}) {
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) a.setColorArgb(o[0] + x, o[1] + y, 0);
            // {Startspalte und Breite im Ziel, dasselbe in der Quelle, Zeile, Höhe}
            int[][] f = {{4, wa, 4, wb, 0, 4}, {4 + wa, wa, 4 + wb, wb, 0, 4}, {0, 4, 0, 4, 4, 12}, {4, wa, 4, wb, 4, 12}, {4 + wa, 4, 4 + wb, 4, 4, 12}, {8 + wa, wa, 8 + wb, wb, 4, 12}};
            for (int[] q : f) for (int y = 0; y < q[5]; y++) for (int x = 0; x < q[1]; x++) a.setColorArgb(o[0] + q[0] + x, o[1] + q[4] + y, b.getColorArgb(o[0] + q[2] + x * q[3] / q[1], o[1] + q[4] + y));
        }
    }
}
