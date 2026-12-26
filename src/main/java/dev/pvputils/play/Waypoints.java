package dev.pvputils.play;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import dev.pvputils.config.ModConfig;
import dev.pvputils.ui.Ui;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Wegpunkte: selbst gesetzte Markierungen, nur für dich zu sehen. */
public final class Waypoints {
    private Waypoints() {}
    public static final String[] FORMS = {"Punkt", "Ring", "Raute", "Quadrat", "Kreuz", "Dreieck", "Nadel"};
    public static final int MAX = 200;

    /** Aussehen und Ort eines Wegpunkts */
    public static final class Point {
        public String name = "", world = "", dim = ""; public double x, y, z; public boolean on = true;
        public int color = 0xEF4444, form = 2, alpha = 100, text = 100;
        /** Größe in Bildschirm-Pixeln, Sichtweite in Blöcken (0 = immer), ausblenden wenn näher als (0 = nie) */
        public int size = 14, range = 0, near = 0;
        public boolean outline = true, shrink = false, label = true, dist = true, back = true, walls = true, beam = false;
        transient boolean blocked; transient float seen = 1;
        /** Aussehen von einem anderen übernehmen, Name und Ort bleiben */
        public void look(Point p) { color = p.color; form = p.form; alpha = p.alpha; text = p.text; size = p.size; range = p.range; near = p.near; outline = p.outline; shrink = p.shrink; label = p.label; dist = p.dist; back = p.back; walls = p.walls; beam = p.beam; }
        /** Kleiner roter Punkt, den man kaum bemerkt */
        public void mini() { color = 0xFF2020; form = 0; size = 3; alpha = 90; outline = shrink = label = dist = back = beam = false; }
        void fix() {
            if (name == null) name = ""; if (world == null) world = ""; if (dim == null) dim = ""; if (name.length() > 32) name = name.substring(0, 32);
            color &= 0xFFFFFF; form = Math.floorMod(form, FORMS.length); alpha = lim(alpha, 5, 100); text = lim(text, 50, 200); size = lim(size, 1, 64); range = lim(range, 0, 1000); near = lim(near, 0, 50);
            x = middle(x); y = middle(y); z = middle(z);
        }
    }
    /** Wegpunkte sitzen immer genau in der Mitte von einem Block. */
    private static double middle(double v) { return Double.isFinite(v) ? Math.floor(Math.max(-3e7, Math.min(3e7, v))) + .5 : .5; }
    private static int lim(int v, int a, int b) { return Math.max(a, Math.min(b, v)); }

    // ------------------------------------------------------------ Speichern

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("pvputils-waypoints.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final class Data { Point fresh = new Point(); List<Point> points = new ArrayList<>(); }
    private static Data data;
    private static Data data() {
        if (data != null) return data; data = new Data();
        if (Files.exists(FILE)) try {
            Data d = GSON.fromJson(Files.readString(FILE), new TypeToken<Data>() {}.getType()); if (d == null) throw new IllegalStateException("leer");
            if (d.fresh != null) data.fresh = d.fresh; if (d.points != null) for (Point p : d.points) if (p != null && data.points.size() < MAX) data.points.add(p);
        } catch (Exception e) { // kaputte Datei aufheben statt überschreiben
            System.err.println("[BankPvP] Wegpunkte nicht lesbar: " + e); try { Files.copy(FILE, FILE.resolveSibling("pvputils-waypoints-kaputt.json"), StandardCopyOption.REPLACE_EXISTING); } catch (Exception ignored) {}
        }
        data.fresh.fix(); data.points.forEach(Point::fix); return data;
    }
    public static void save() {
        data().points.forEach(Point::fix);
        try { Files.createDirectories(FILE.getParent()); Path t = FILE.resolveSibling("pvputils-waypoints.tmp"); Files.writeString(t, GSON.toJson(data())); Files.move(t, FILE, StandardCopyOption.REPLACE_EXISTING); }
        catch (Exception e) { System.err.println("[BankPvP] Wegpunkte nicht gespeichert: " + e); }
    }
    /** Für Tests: neu von der Platte lesen */
    public static void reload() { data = null; data(); }
    public static List<Point> all() { return data().points; }
    /** So sehen neue Wegpunkte aus */
    public static Point fresh() { return data().fresh; }

    // ------------------------------------------------------------ Wo bin ich

    /** Server-Adresse oder Name der Einzelspieler-Welt */
    public static String world() {
        MinecraftClient mc = MinecraftClient.getInstance(); if (mc.world == null) return "";
        if (mc.getServer() != null) return "Welt: " + mc.getServer().getSaveProperties().getLevelName();
        return mc.getCurrentServerEntry() == null ? "Server" : mc.getCurrentServerEntry().address.toLowerCase(Locale.ROOT).replaceAll(":25565$", "");
    }
    public static String dim() { MinecraftClient mc = MinecraftClient.getInstance(); return mc.world == null ? "" : mc.world.getRegistryKey().getValue().toString(); }
    public static boolean here(Point p) { return p.dim.equals(dim()) && p.world.equals(world()); }
    public static double distance(Point p) { var e = MinecraftClient.getInstance().player; return e == null ? 0 : Math.sqrt(e.squaredDistanceTo(p.x, p.y, p.z)); }
    public static String meters(double d) { return d < 1000 ? Math.round(d) + " m" : String.format(Locale.GERMAN, "%.1f km", d / 1000); }

    // ------------------------------------------------------------ Setzen

    public static Point add(Vec3d at) {
        if (all().size() >= MAX) return null; Point p = new Point(); p.look(fresh()); p.world = world(); p.dim = dim(); p.x = middle(at.x); p.y = middle(at.y); p.z = middle(at.z);
        int n = 1; while (taken("Punkt " + n)) n++; p.name = "Punkt " + n; all().add(p); save(); return p;
    }
    private static boolean taken(String n) { for (Point p : all()) if (p.name.equals(n) && here(p)) return true; return false; }
    /** Der Block, in dem deine Füße sind */
    public static Point addHere() { var e = MinecraftClient.getInstance().player; return e == null ? null : add(e.getEntityPos().add(0, .01, 0)); }
    /** Der Block, den du anschaust; null = kein Block in Sicht */
    public static Point addLook() {
        var e = MinecraftClient.getInstance().player; if (e == null) return null; HitResult h = e.raycast(256, 1, false); if (h.getType() != HitResult.Type.BLOCK) return null;
        return add(((BlockHitResult) h).getBlockPos().toCenterPos());
    }
    /** Taste: normal = hier, beim Schleichen = Blickpunkt */
    public static void key(MinecraftClient mc) {
        if (mc.player == null) return; boolean look = mc.player.isSneaking(); Point p = look ? addLook() : addHere();
        say(mc, p != null ? "Wegpunkt gesetzt: " + p.name + (ModConfig.get().wayEnabled ? "" : " (Wegpunkte sind aus)") : look && all().size() < MAX ? "Kein Block in Sicht" : "Es gibt schon " + MAX + " Wegpunkte");
    }
    public static void toggle(MinecraftClient mc) { ModConfig c = ModConfig.get(); c.wayEnabled = !c.wayEnabled; ModConfig.save(); say(mc, "Wegpunkte " + (c.wayEnabled ? "an" : "aus")); }
    private static void say(MinecraftClient mc, String t) { if (mc.player != null) mc.player.sendMessage(Text.literal(t), true); }

    /** Sind alle durch Blöcke zu sehen? */
    public static boolean walls() { if (all().isEmpty()) return fresh().walls; for (Point p : all()) if (!p.walls) return false; return true; }
    public static void walls(boolean on) { fresh().walls = on; for (Point p : all()) p.walls = on; save(); }

    /** Für Tests: gerade von einem Block verdeckt? */
    public static boolean hidden(Point p) { return p.blocked; }
    private static int ticks;
    /** Für „nicht durch Wände“: ab und zu schauen, ob ein Block davor ist. */
    public static void tick(MinecraftClient mc) {
        if (!ModConfig.get().wayEnabled || mc.world == null || mc.player == null || ticks++ % 3 != 0 || all().isEmpty()) return; Vec3d cam = mc.gameRenderer.getCamera().getCameraPos();
        for (Point p : all()) { if (p.walls || !p.on || !here(p)) { p.blocked = false; continue; } Vec3d at = new Vec3d(p.x, p.y, p.z); BlockHitResult h = mc.world.raycast(new RaycastContext(cam, at, RaycastContext.ShapeType.VISUAL, RaycastContext.FluidHandling.NONE, mc.player)); p.blocked = h.getType() == HitResult.Type.BLOCK && !h.getBlockPos().equals(net.minecraft.util.math.BlockPos.ofFloored(at)); /* der eigene Block zählt nicht als Wand */ }
    }

    // ------------------------------------------------------------ Zeichnen

    private static final Matrix4f PROJ = new Matrix4f(); private static long projAt;
    /** Vom Mixin: genau die Sicht, mit der die Welt gerade gezeichnet wird (mit Zoom, Sprint-Sicht und Lauf-Wackeln). */
    public static void projection(Matrix4f m) { PROJ.set(m); projAt = System.nanoTime(); }
    /** Wo der Wegpunkt auf dem Bildschirm liegt (Bildschirm-Pixel), null = hinter dir */
    public static float[] screen(Point p) {
        MinecraftClient mc = MinecraftClient.getInstance(); var cam = mc.gameRenderer.getCamera(); Vec3d c = cam.getCameraPos(); Vector3f v = new Vector3f((float) (p.x - c.x), (float) (p.y - c.y), (float) (p.z - c.z)); new Quaternionf(cam.getRotation()).conjugate().transform(v);
        Vector4f q = PROJ.transform(new Vector4f(v.x, v.y, v.z, 1)); if (q.w <= .02f) return null;
        return new float[]{(q.x / q.w * .5f + .5f) * mc.getWindow().getFramebufferWidth(), (.5f - q.y / q.w * .5f) * mc.getWindow().getFramebufferHeight()};
    }
    /** Wie stark der Wegpunkt gerade zu sehen ist (0 = gar nicht) */
    public static float visible(Point p) {
        if (!p.on || !here(p)) return 0; double d = distance(p); if (p.near > 0 && d < p.near) return 0; if (p.range > 0 && d > p.range) return 0;
        return p.range > 0 ? (float) Math.min(1, (p.range - d) / Math.max(1, p.range * .1)) : 1;
    }
    private static long last;
    public static void hud(DrawContext ctx, RenderTickCounter tick) {
        ModConfig c = ModConfig.get(); MinecraftClient mc = MinecraftClient.getInstance(); long now = System.nanoTime(); float dt = Math.min(.1f, (now - last) / 1e9f); last = now;
        if (!c.wayEnabled || mc.options.hudHidden || mc.world == null || mc.player == null || all().isEmpty() || now - projAt > 1_000_000_000L || c.hideOnTab && mc.currentScreen == null && mc.options.playerListKey.isPressed()) return;
        int w = mc.getWindow().getFramebufferWidth(), h = mc.getWindow().getFramebufferHeight(); List<Point> l = new ArrayList<>(); String world = world(), dim = dim();
        for (Point p : all()) if (p.on && p.dim.equals(dim) && p.world.equals(world)) { p.seen = Math.max(0, Math.min(1, p.seen + (p.blocked ? -dt : dt) * 8)); if (p.seen > .01f && visible(p) > 0) l.add(p); }
        if (l.size() > 1) l.sort((a, b) -> Double.compare(distance(b), distance(a)));
        for (Point p : l) {
            float[] s = screen(p); if (s == null || s[0] < -200 || s[1] < -60 || s[0] > w + 200 || s[1] > h + 100) continue; double d = distance(p);
            boolean text = !c.wayLook || Math.hypot(s[0] - w / 2f, s[1] - h / 2f) < h * .09f;
            draw(ctx, p, s[0], s[1], meters(d), visible(p) * p.seen, text, p.shrink ? (float) Math.max(.3, Math.min(1, 14 / d)) : 1);
        }
    }
    /** Ein Wegpunkt mit der Mitte bei (cx, cy) in Bildschirm-Pixeln, auch für die Vorschau. */
    public static void draw(DrawContext ctx, Point p, float cx, float cy, String dist, float see, boolean text, float zoom) {
        float g = Ui.guiScale(), al = p.alpha / 100f * see; int n = Math.max(1, Math.round(p.size * zoom)); var m = ctx.getMatrices(); int a = Math.round(255 * al); if (a < 3) return;
        m.pushMatrix(); m.scale(1 / g, 1 / g);
        Pic f = pic(p.form, n, false), e = p.outline && n > 2 ? pic(p.form, n, true) : null; int x = Math.round(cx - f.d / 2f), y = Math.round(cy - f.d / 2f);
        if (e != null) ctx.drawTexture(RenderPipelines.GUI_TEXTURED, e.id, Math.round(cx - e.d / 2f), Math.round(cy - e.d / 2f), 0, 0, e.d, e.d, e.d, e.d, Math.round(a * .75f) << 24 | 0x0B0A10);
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, f.id, x, y, 0, 0, f.d, f.d, f.d, f.d, a << 24 | p.color); m.popMatrix();
        String s = (p.label ? p.name : "") + (p.label && p.dist && !p.name.isEmpty() ? "  " : ""), t = p.dist ? dist : ""; if (!text || (s + t).isBlank()) return;
        var tr = MinecraftClient.getInstance().textRenderer; boolean smooth = Ui.smoothActive; float fs = Ui.fontScale; Ui.smoothActive = ModConfig.get().smoothFont; Ui.fontScale = 1; float k = Ui.smoothActive ? Ui.fontSnap(p.text / 100f) : Ui.crisp(p.text / 100f); Ui.fontScale = k;
        try {
            int sw = tr.getWidth(s), tw = tr.getWidth(t); m.pushMatrix(); m.translate(Math.round(cx) / g - (sw + tw) * k / 2, (Math.round(cy) - n / 2f - 3) / g - 14 * k); m.scale(k, k);
            if (p.back) Ui.roundHi(ctx, -5, 0, sw + tw + 10, 13, 5, Math.round(a * .55f) << 24 | 0x100E18);
            if (!s.isBlank()) ctx.drawText(tr, s, 0, 3, a << 24 | 0xFFFFFF, !p.back); if (!t.isEmpty()) ctx.drawText(tr, t, sw, 3, Math.round(a * .85f) << 24 | Ui.brighten(p.color, .55f) & 0xFFFFFF, !p.back); m.popMatrix();
        } finally { Ui.smoothActive = smooth; Ui.fontScale = fs; }
    }

    /** Lichtstrahl in der Welt: verschwindet hinter Blöcken wie ein echter. */
    public static void beams(WorldRenderContext ctx) {
        ModConfig c = ModConfig.get(); MinecraftClient mc = MinecraftClient.getInstance(); if (!c.wayEnabled || mc.world == null || mc.player == null || mc.options.hudHidden || all().isEmpty() || ctx.consumers() == null) return;
        VertexConsumer vc = null; Vec3d cam = mc.gameRenderer.getCamera().getCameraPos(); Matrix4f m = null; float max = mc.options.getClampedViewDistance() * 16 * .9f;
        for (Point p : all()) {
            if (!p.beam) continue; float see = visible(p) * p.alpha / 100f; if (see <= 0) continue; double x = p.x - cam.x, z = p.z - cam.z, d = Math.hypot(x, z); if (d < .6) continue; double w = Math.max(.14, d * .0045); if (d > max) { x *= max / d; z *= max / d; w *= max / d; d = max; }
            if (vc == null) { vc = ctx.consumers().getBuffer(SkyLayers.glow()); m = ctx.matrices().peek().getPositionMatrix(); }
            float sx = (float) (-z / d * w), sz = (float) (x / d * w), X = (float) x, Z = (float) z, lo = (float) (p.y - cam.y), hi = lo + 220; int full = Math.round(150 * see) << 24 | p.color, none = p.color;
            for (int s = -1; s <= 1; s += 2) for (int in = 0; in < 2; in++) { float o = in == 0 ? 1 : .35f; int cc = in == 0 ? Math.round(80 * see) << 24 | p.color : full; vc.vertex(m, X, lo, Z).color(cc); vc.vertex(m, X, hi, Z).color(none); vc.vertex(m, X + sx * s * o, hi, Z + sz * s * o).color(none); vc.vertex(m, X + sx * s * o, lo, Z + sz * s * o).color(none); }
        }
    }

    // ------------------------------------------------------------ Formen als Bilder, genau in der gebrauchten Größe

    private record Pic(Identifier id, int d) {}
    private static final Map<Integer, Pic> PICS = new HashMap<>();
    private static boolean in(int form, double x, double y) {
        double r = Math.hypot(x, y);
        return switch (form) {
            case 0 -> r <= 1; case 1 -> r <= 1 && r >= .58; case 2 -> Math.abs(x) + Math.abs(y) <= 1; case 3 -> Math.max(Math.abs(x), Math.abs(y)) <= .84;
            case 4 -> { double a = Math.abs(x + y) * .7071, b = Math.abs(x - y) * .7071; yield Math.min(a, b) <= .24 && Math.max(a, b) <= 1; }
            case 5 -> y >= -.8 && y <= .9 && Math.abs(x) <= (.9 - y) / 1.7;
            default -> { double q = Math.hypot(x, y + .34); yield q <= .64 && q >= .24 || y > -.1 && y <= 1 && Math.abs(x) <= (1 - y) * .5 && q >= .24; }
        };
    }
    private static Pic pic(int form, int n, boolean edge) {
        return PICS.computeIfAbsent(form << 16 | n << 1 | (edge ? 1 : 0), k -> {
            int o = edge ? Math.max(1, Math.min(3, n / 9)) : 0, d = n + o * 2; NativeImage img = new NativeImage(d, d, true); double half = n / 2.;
            for (int j = 0; j < d; j++) for (int i = 0; i < d; i++) {
                int hit = 0; if (n <= 2) hit = 16;
                else for (int s = 0; s < 16; s++) {
                    double x = (i - o + (s % 4 + .5) / 4 - half) / half, y = (j - o + (s / 4 + .5) / 4 - half) / half; boolean b = in(form, x, y);
                    for (int q = 0; !b && edge && q < 24; q++) { double w = q * Math.PI / 12; b = in(form, x + Math.cos(w) * o / half, y + Math.sin(w) * o / half); }
                    if (b) hit++;
                }
                if (hit > 0) img.setColorArgb(i, j, Math.round(255 * hit / 16f) << 24 | 0xFFFFFF);
            }
            Identifier id = Identifier.of("pvputils", "dynamic/way_" + k); MinecraftClient.getInstance().getTextureManager().registerTexture(id, new net.minecraft.client.texture.NativeImageBackedTexture(() -> "pvputils way", img));
            return new Pic(id, d);
        });
    }
}
