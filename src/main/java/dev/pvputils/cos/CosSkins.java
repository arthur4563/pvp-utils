package dev.pvputils.cos;

import dev.pvputils.cos.CosLibrary.Cat;
import dev.pvputils.fx.GreySkin;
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

/** Skins von Kumpels, bemalte Arme und Umhänge. Alles nur im eigenen Spiel. */
public final class CosSkins {
    private CosSkins() {}
    /** Hier kann man eigene Skin-Bilder (64x64 PNG) hineinlegen: Dateiname = Name vom Kumpel. */
    public static final Path FOLDER = FabricLoader.getInstance().getConfigDir().resolve("pvputils-skins");
    public enum State { LOADING, OK, MISSING }
    private static final class Friend { Cos.Who who; State state = State.LOADING; CompletableFuture<?> job; long tried; }
    private static final Map<String, Friend> FRIENDS = new HashMap<>();
    private static final Map<String, Identifier> MADE = new HashMap<>();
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
        SkinTextures s = original;
        if (s == null) s = mc.player != null ? mc.player.getSkin() : DefaultSkinHelper.getSkinTextures(mc.getGameProfile());
        return new Cos.Who(s.body().texturePath(), s.model() == PlayerSkinType.SLIM);
    }

    public static State state(String name) { find(name); return FRIENDS.get(name.toLowerCase(Locale.ROOT)).state; }
    /** Skin vom Kumpel; solange er lädt oder fehlt, der eigene. */
    public static Cos.Who friend(String name) {
        if (name == null || name.isBlank()) return self();
        Cos.Who w = find(name); return w == null ? self() : w;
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

    public static Identifier grey(Identifier skin) { return GreySkin.of(skin); }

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
    /** Selbst gemachtes Bild unter einem Schlüssel; nur einmal gerechnet. */
    private static Identifier made(String key, java.util.function.Supplier<NativeImage> f) {
        Identifier id = MADE.get(key);
        if (id != null) return id;
        if (MADE.size() > 260) { var tm = MinecraftClient.getInstance().getTextureManager(); for (Identifier o : MADE.values()) if (o.getPath().startsWith("cos/made")) tm.destroyTexture(o); MADE.clear(); }
        NativeImage i = f.get();
        if (i == null) return null;
        MADE.put(key, id = register(i));
        return id;
    }

    /** Graue Fassung der Flügel-Bilder, damit man sie einfärben kann (jedes Feld gleich hell). */
    static Identifier greyArt() {
        Identifier id = made("greyArt", () -> {
            NativeImage a = read(Cos.ART); if (a == null) return null;
            int q = a.getWidth() / 4;
            for (int f = 0; f < 16; f++) {
                int max = 1, x0 = f % 4 * q, y0 = f / 4 * q;
                for (int y = y0; y < y0 + q; y += 2) for (int x = x0; x < x0 + q; x += 2) { int c = a.getColorArgb(x, y); if (c >>> 24 > 200) max = Math.max(max, lum(c)); }
                for (int y = y0; y < y0 + q; y++) for (int x = x0; x < x0 + q; x++) { int c = a.getColorArgb(x, y), l = Math.min(255, 60 + lum(c) * 195 / max); a.setColorArgb(x, y, c & 0xFF000000 | l << 16 | l << 8 | l); }
            }
            return a;
        });
        return id == null ? Cos.ART : id;
    }
    private static int lum(int c) { return ((c >> 16 & 255) * 77 + (c >> 8 & 255) * 150 + (c & 255) * 29) >> 8; }

    // ------------------------------------------------------------ Umhang

    /** Umhang-Bild (Minecraft-Vorlage, 8-fach) mit Farbe oder Regenbogen nach der Einstellung. */
    public static Identifier cape(String key) {
        Identifier base = Identifier.of("pvputils", "textures/cos/cape/" + key + ".png");
        int mode = Cosmetics.mode(Cat.CAPE), own = Cosmetics.color(Cat.CAPE);
        boolean spin = mode == 2 || mode == 0 && key.equals("regenbogen");
        Cos.Who who = key.equals("kumpel") ? friend(Cosmetics.friendOf(Cat.CAPE)) : null;
        if (mode == 0 && !spin && who == null) return base;
        int fr = spin ? (int) (System.currentTimeMillis() / 90 % 32) : 0;
        Identifier id = made("cape/" + key + "/" + mode + "/" + (mode == 1 ? own : 0) + "/" + fr + "/" + (who == null ? "" : who.skin()), () -> {
            NativeImage a = read(base); if (a == null) return null;
            float[] o = java.awt.Color.RGBtoHSB(own >> 16 & 255, own >> 8 & 255, own & 255, null);
            if (mode != 0 || spin) for (int y = 0; y < a.getHeight(); y++) for (int x = 0; x < a.getWidth(); x++) {
                int c = a.getColorArgb(x, y); if (c >>> 24 == 0) continue;
                float[] h = java.awt.Color.RGBtoHSB(c >> 16 & 255, c >> 8 & 255, c & 255, null);
                if (mode == 1) { if (h[1] < .16f) continue; c = c & 0xFF000000 | Cos.hsb(o[0], o[1] * (.5 + .5 * h[1]), h[2] * (.4 + .6 * o[2])); }
                else if (key.equals("regenbogen")) c = c & 0xFF000000 | Cos.hsb(h[0] + fr / 32., h[1], h[2]);
                else { if (h[1] < .16f) continue; c = c & 0xFF000000 | Cos.hsb(fr / 32. + y / (float) a.getHeight() * .5, Math.max(.6, h[1]), h[2]); }
                a.setColorArgb(x, y, c);
            }
            if (who != null) { NativeImage s = read(who.skin()); if (s != null) { face(a, s, 16, 32, 8); face(a, s, 104, 32, 8); face(a, s, 204, 44, 7); face(a, s, 300, 44, 7); s.close(); } }
            return a;
        });
        return id == null ? base : id;
    }
    /** Gesicht (8x8, mit zweiter Schicht) groß auf ein Bild malen. */
    private static void face(NativeImage a, NativeImage skin, int x0, int y0, int k) {
        if (skin.getWidth() != 64) return;
        for (int y = 0; y < 8 * k; y++) for (int x = 0; x < 8 * k; x++) { int o = skin.getColorArgb(40 + x / k, 8 + y / k), b = skin.getColorArgb(8 + x / k, 8 + y / k); a.setColorArgb(x0 + x, y0 + y, 0xFF000000 | (o >>> 24 > 127 ? o : b)); }
    }

    // ------------------------------------------------------------ Eigener Skin

    /** Der echte eigene Skin (zuletzt gesehen). */
    static SkinTextures original;

    /** Vom Mixin: Skin des eigenen Spielers mit Umhang, Kumpel-Skin oder bemalten Armen. */
    public static SkinTextures apply(SkinTextures s) {
        original = s;
        if (!Cosmetics.on()) return s;
        String skin = Cosmetics.pick(Cat.SKIN), cape = Cosmetics.pick(Cat.CAPE);
        if (skin == null && cape == null) return s;
        AssetInfo.TextureAsset body = s.body(), cp = s.cape(), el = s.elytra(); PlayerSkinType model = s.model();
        if (cape != null) { Identifier id = cape(cape); cp = el = new AssetInfo.TextureAssetInfo(id, id); }
        if (skin != null) { Cos.Who w = skinned(skin, new Cos.Who(body.texturePath(), model == PlayerSkinType.SLIM), Cosmetics.friendOf(Cat.SKIN)); if (!w.skin().equals(body.texturePath())) body = new AssetInfo.TextureAssetInfo(w.skin(), w.skin()); model = w.slim() ? PlayerSkinType.SLIM : PlayerSkinType.WIDE; }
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
        int n = switch (style) { case "lava", "galaxie", "regenbogen", "neon", "gift", "schleim" -> 24; default -> 1; }, mode = Cosmetics.mode(Cat.SKIN), own = Cosmetics.color(Cat.SKIN);
        if (mode == 2) n = 24;
        int frames = n, fr = (int) (System.currentTimeMillis() / 100 % frames);
        Identifier id = made("arm/" + style + "/" + mode + "/" + (mode == 1 ? own : 0) + "/" + fr + "/" + me.skin(), () -> { NativeImage a = read(me.skin()); if (a == null || a.getWidth() != 64 || a.getHeight() != 64) return null; paint(a, style, fr / (float) frames, mode, own); return a; });
        return id == null ? me : new Cos.Who(id, me.slim());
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

    private static float noise(double x, double y, int s) { int i = (int) Math.floor(x), j = (int) Math.floor(y); double f = x - i, g = y - j; f = f * f * (3 - 2 * f); g = g * g * (3 - 2 * g); return (float) ((n(i, j, s) * (1 - f) + n(i + 1, j, s) * f) * (1 - g) + (n(i, j + 1, s) * (1 - f) + n(i + 1, j + 1, s) * f) * g); }
    private static float n(int i, int j, int s) { return r(i * 71 + j * 13 + s * 997, 7); }
    private static int ramp(float v, int... c) { v = cl(v) * (c.length - 1); int i = Math.min(c.length - 2, (int) v); return mix(c[i], c[i + 1], v - i); }

    /** Arme bemalen; f = Stelle der Animation 0..1. */
    private static void paint(NativeImage a, String style, float f, int mode, int own) {
        Cos t = new Cos(); t.mode = mode; t.own = own; t.t = f / .16f;
        double w = f * Math.PI * 2;
        for (int[] o : new int[][]{{40, 16}, {32, 48}, {40, 32}, {48, 48}}) for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int c = a.getColorArgb(o[0] + x, o[1] + y);
            boolean over = o[0] == 40 && o[1] == 32 || o[0] == 48;
            if (over) { a.setColorArgb(o[0] + x, o[1] + y, 0); continue; }
            if (c >>> 24 == 0) continue;
            float l = lum(c) / 255f, q = noise(x * .6, y * .6, o[0]), z = noise(x * .45 + Math.cos(w) * 1.2, y * .45 + Math.sin(w) * 1.2, 3), k = (x + y) % 4 == 0 ? .16f : 0;
            int v = switch (style) {
                case "gold" -> ramp(l * .25f + q * .55f + k, 0x9A5E0E, 0xF0B02A, 0xFFE27A, 0xFFFBE0);
                case "diamant" -> ramp(l * .2f + q * .6f + k, 0x1C8C96, 0x43DCD0, 0xA6FFF6, 0xFFFFFF);
                case "lava" -> Math.abs(z - .5f) < .09f ? 0xFFE060 : Math.abs(z - .5f) < .2f ? 0xFF6A10 : ramp(q, 0x2A0C08, 0x5E1A0C);
                case "eis" -> ramp(l * .2f + q * .7f + k, 0x3C8CDC, 0x8AD2FF, 0xD8F4FF, 0xFFFFFF);
                case "galaxie" -> r(x * 31 + y * 7 + o[0], 5) > .92f && Math.sin(w + x * 3 + y) > -.2 ? 0xFFFFFF : ramp(z * 1.2f - .1f, 0x0C0626, 0x4A1C96, 0xC44CE0, 0x54A8FF);
                case "regenbogen" -> Cos.hsb(y / 16. + x / 48. - f, .78, .82 + .18 * q);
                case "schatten" -> ramp(q * .8f + l * .2f, 0x08060E, 0x1A1428, 0x3E2A6A);
                case "roboter" -> y % 5 == 4 || x % 4 == 3 && y % 5 < 2 ? 0x3C4454 : (y == 6 || y == 11) && x % 4 == 1 ? 0x3CF0FF : ramp(q, 0x9AA4B4, 0xDCE2EA);
                case "schleim" -> ramp(z * .8f + q * .2f, 0x2E8A34, 0x5CCB50, 0xB4FF90);
                case "zombie" -> q > .72f ? 0x7A2A22 : mix(ramp(l, 0x2C4A24, 0x6FA85A, 0x9CCB82), 0x3C5E2C, noise(x, y, 9) * .4);
                case "neon" -> { float d = Math.abs((y + x % 4 * .5f - f * 12 + 48) % 6 - 3); yield d < .6f ? (y / 6 % 2 == 0 ? 0x2CF4FF : 0xFF38D4) : x % 4 == 0 ? 0x24304E : 0x0C1020; }
                case "gift" -> { float d = noise(x * .8, 2, 4) * 11 + 2 + (float) Math.sin(w + x) * 1.2f; yield 15 - y < d ? ramp(z + .1f, 0x4CB814, 0x9CFF2E, 0xE8FF9A) : ramp(q, 0x141A14, 0x2A3428); }
                default -> c;
            };
            a.setColorArgb(o[0] + x, o[1] + y, 0xFF000000 | t.tint(v & 0xFFFFFF, false));
        }
    }
}
