package dev.pvputils.ui;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.state.SimpleGuiElementRenderState;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.TextureSetup;
import net.minecraft.util.Identifier;
import org.joml.Matrix3x2f;

import java.util.HashMap;
import java.util.Map;

/**
 * Mehrere abgerundete Rechtecke übereinander als EIN Zeichen-Element.
 * Minecraft prüft jedes Element gegen alle anderen auf Überlappung, deshalb zählt hier jedes gesparte Teil doppelt.
 * Alle Ecken bis Radius 64 liegen auf einem gemeinsamen Bild, so kann die Grafikkarte viele Flächen in einem Rutsch zeichnen.
 */
final class Rounds implements SimpleGuiElementRenderState {
    private static final int MAX = 64, W = 1024, H = 512;
    private static final Identifier ATLAS = Identifier.of("pvputils", "dynamic/rounds");
    private static final int[] AX = new int[MAX + 1], AY = new int[MAX + 1];
    private static boolean made;
    private static final Map<Integer, Identifier> BIG = new HashMap<>();
    private static Rounds open; private static int depth;

    private final Matrix3x2f pose; private final TextureSetup texture; private final ScreenRect scissor; private ScreenRect bounds;
    /** Je Fläche: x, y, Breite, Höhe, Radius, Farbe, runde Ecken, Platz im Bild (x, y) */
    private int[] s = new int[18]; private int n; private final Identifier id; private final float iw, ih, wu, wv;
    private int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, y1 = Integer.MIN_VALUE;

    private Rounds(DrawContext c, Identifier id, int big) {
        this.id = id; var t = MinecraftClient.getInstance().getTextureManager().getTexture(id); texture = TextureSetup.of(t.getGlTextureView(), t.getSampler());
        pose = flat(c.getMatrices()) ? new Matrix3x2f() : new Matrix3x2f(c.getMatrices()); float sf = 1 / Ui.guiScale(); pose.scale(sf, sf); scissor = c.scissorStack.peekLast();
        iw = big > 0 ? 2f * big : W; ih = big > 0 ? 2f * big : H; wu = big > 0 ? .5f : 1.5f / W; wv = big > 0 ? .5f : 1.5f / H;
    }

    /** Nur verschoben und vergrößert, nicht gedreht: dann wird direkt in Bildschirm-Pixeln gerechnet. */
    static boolean flat(org.joml.Matrix3x2fc m) { return Math.abs(m.m01()) < 1e-5f && Math.abs(m.m10()) < 1e-5f && m.m00() > 0 && m.m11() > 0; }

    /** Alles bis zum passenden end() wird ein Element (Lage und Ausschnitt dürfen sich dazwischen nicht ändern). */
    static void begin() { depth++; }
    static void end(DrawContext c) { if (--depth == 0) flush(c); }
    private static void flush(DrawContext c) {
        Rounds r = open; open = null; if (r == null || r.n == 0) return;
        ScreenRect b = new ScreenRect(r.x0, r.y0, r.x1 - r.x0, r.y1 - r.y0).transformEachVertex(r.pose); r.bounds = r.scissor == null ? b : r.scissor.intersection(b);
        if (r.bounds != null) c.state.addSimpleElement(r);
    }

    /** Maße in Bildschirm-Pixeln. */
    static void add(DrawContext c, int x, int y, int w, int h, int radius, int color, int mask) {
        if (mask == 0) radius = 0;
        atlas(); Identifier id = radius > MAX ? big(radius) : radius == 0 && open != null ? open.id : ATLAS;
        if (open != null && open.id != id) flush(c);
        if (open == null) open = new Rounds(c, id, radius > MAX ? radius : 0);
        Rounds r = open; int i = r.n++ * 9; if (i == r.s.length) r.s = java.util.Arrays.copyOf(r.s, i * 2);
        int[] s = r.s; s[i] = x; s[i + 1] = y; s[i + 2] = w; s[i + 3] = h; s[i + 4] = radius; s[i + 5] = color; s[i + 6] = mask; s[i + 7] = radius > MAX ? 0 : AX[radius]; s[i + 8] = radius > MAX ? 0 : AY[radius];
        r.x0 = Math.min(r.x0, x); r.y0 = Math.min(r.y0, y); r.x1 = Math.max(r.x1, x + w); r.y1 = Math.max(r.y1, y + h);
        if (depth == 0) flush(c);
    }

    @Override public void setupVertices(VertexConsumer vc) {
        for (int k = 0; k < n; k++) {
            int i = k * 9, x = s[i], y = s[i + 1], X = x + s[i + 2], Y = y + s[i + 3], r = s[i + 4], c = s[i + 5], m = s[i + 6], u = s[i + 7], v = s[i + 8];
            if (r == 0) { solid(vc, x, y, X, Y, c); continue; }
            corner(vc, x, y, r, u, v, (m & 1) != 0, c); corner(vc, X - r, y, r, u + r, v, (m & 2) != 0, c); corner(vc, x, Y - r, r, u, v + r, (m & 4) != 0, c); corner(vc, X - r, Y - r, r, u + r, v + r, (m & 8) != 0, c);
            if (X - x > 2 * r) solid(vc, x + r, y, X - r, Y, c);
            if (Y - y > 2 * r) { solid(vc, x, y + r, x + r, Y - r, c); solid(vc, X - r, y + r, X, Y - r, c); }
        }
    }
    private void corner(VertexConsumer vc, int x, int y, int r, int u, int v, boolean rounded, int c) { if (rounded) quad(vc, x, y, x + r, y + r, u / iw, v / ih, (u + r) / iw, (v + r) / ih, c); else solid(vc, x, y, x + r, y + r, c); }
    private void solid(VertexConsumer vc, int x, int y, int X, int Y, int c) { quad(vc, x, y, X, Y, wu, wv, wu, wv, c); }
    private void quad(VertexConsumer vc, int x, int y, int X, int Y, float u, float v, float U, float V, int c) {
        vc.vertex(pose, x, y).texture(u, v).color(c); vc.vertex(pose, x, Y).texture(u, V).color(c); vc.vertex(pose, X, Y).texture(U, V).color(c); vc.vertex(pose, X, y).texture(U, v).color(c);
    }
    @Override public RenderPipeline pipeline() { return RenderPipelines.GUI_TEXTURED; }
    @Override public TextureSetup textureSetup() { return texture; }
    @Override public ScreenRect scissorArea() { return scissor; }
    @Override public ScreenRect bounds() { return bounds; }

    // ------------------------------------------------------------ Bilder

    /** Alle Kreise bis Radius 64 auf einem Bild, einmal beim ersten Gebrauch gemacht. Links oben ein weißes Feld für die geraden Teile. */
    private static void atlas() {
        if (made) return; made = true;
        NativeImage img = new NativeImage(W, H, true); for (int y = 0; y < 4; y++) for (int x = 0; x < 4; x++) img.setColorArgb(x, y, -1);
        // größte zuerst, in Reihen
        int x = 5, y = 0, row = 2 * MAX;
        for (int r = MAX; r > 0; r--) { int d = 2 * r; if (x + d > W) { x = 0; y += row + 1; row = d; } circle(img, x, y, r); AX[r] = x; AY[r] = y; x += d + 1; }
        register(ATLAS, img);
    }
    private static Identifier big(int r) {
        return BIG.computeIfAbsent(r, k -> { NativeImage img = new NativeImage(2 * r, 2 * r, true); circle(img, 0, 0, r); Identifier id = Identifier.of("pvputils", "dynamic/circle_" + r); register(id, img); return id; });
    }
    private static void register(Identifier id, NativeImage img) {
        MinecraftClient.getInstance().getTextureManager().registerTexture(id, new net.minecraft.client.texture.NativeImageBackedTexture(() -> "pvputils round", img));
    }
    /** Weißer Kreis mit weichem Rand (16 Proben je Pixel, aber nur am Rand). */
    private static void circle(NativeImage img, int ox, int oy, int r) {
        int d = 2 * r;
        for (int py = 0; py < d; py++) for (int px = 0; px < d; px++) {
            double cx = px + .5 - r, cy = py + .5 - r, l = Math.sqrt(cx * cx + cy * cy); int cnt = l < r - 1 ? 16 : 0;
            if (cnt == 0 && l < r + 1) for (int sy = 0; sy < 4; sy++) for (int sx = 0; sx < 4; sx++) { double dx = px + (sx + .5) / 4 - r, dy = py + (sy + .5) / 4 - r; if (dx * dx + dy * dy <= (double) r * r) cnt++; }
            if (cnt > 0) img.setColorArgb(ox + px, oy + py, Math.round(255 * cnt / 16f) << 24 | 0xFFFFFF);
        }
    }
}
