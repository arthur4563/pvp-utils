package dev.pvputils.ui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.Identifier;

import java.awt.Color;
import java.util.HashMap;
import java.util.Map;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** Farbkreis zum Aufklappen: außen kräftige, innen helle Farben, daneben die Helligkeit. */
public final class ColorWheel {
    public static final int W = 146, H = 172;
    private static final int D = 104, BAR = 10;
    private static final int[] PRESETS = {0x8B5CF6, 0x3B82F6, 0x06B6D4, 0x22C55E, 0xF59E0B, 0xEF4444, 0xEC4899, 0x9CA3AF};
    public final int x, y; private final IntConsumer set;
    private float h, s, v; private int part; // 1 = Kreis, 2 = Helligkeit

    public ColorWheel(int x, int y, IntSupplier get, IntConsumer set) { this.x = x; this.y = y; this.set = set; read(get.getAsInt() & 0xFFFFFF); }
    private void read(int c) { float[] f = Color.RGBtoHSB(c >> 16 & 255, c >> 8 & 255, c & 255, null); if (f[1] > 0) h = f[0]; s = f[1]; v = f[2]; }
    public int color() { return Color.HSBtoRGB(h, s, v) & 0xFFFFFF; }
    private int wx() { return x + 10; }
    private int wy() { return y + 10; }
    private int bx() { return wx() + D + 12; }
    public boolean inside(double mx, double my) { return Ui.in(mx, my, x, y, W, H); }

    public void render(DrawContext c, TextRenderer tr, int mx, int my, int bg) {
        Ui.shadow(c, x, y, W, H, 10, 10, 0x70); Ui.box(c, x, y, W, H, bg, Ui.light ? 0x22000000 : 0x40FFFFFF, 10);
        picture(c, wheel(px(D)), wx(), wy(), D, D);
        double a = h * Math.PI * 2; float r = s * (D / 2f - 1), kx = wx() + D / 2f + (float) Math.cos(a) * r, ky = wy() + D / 2f - (float) Math.sin(a) * r;
        dot(c, kx, ky, 0xFF000000 | Color.HSBtoRGB(h, s, 1));
        picture(c, bar(px(BAR), px(D), Color.HSBtoRGB(h, s, 1) & 0xFFFFFF), bx(), wy(), BAR, D); dot(c, bx() + BAR / 2f, wy() + 5 + (1 - v) * (D - 10), 0xFF000000 | color());
        int py = wy() + D + 8; for (int i = 0; i < PRESETS.length; i++) { int q = wx() + i * 16; if (PRESETS[i] == color()) Ui.roundHi(c, q - 1, py - 1, 14, 14, 7, Ui.light ? 0xFF1C1B22 : 0xFFFFFFFF); Ui.roundHi(c, q, py, 12, 12, 6, 0xFF000000 | PRESETS[i]); }
        int by = y + H - 24; Ui.box(c, wx(), by + 1, 14, 14, 0xFF000000 | color(), Ui.light ? 0x33000000 : 0x55FFFFFF, 4);
        c.drawText(tr, String.format("#%06X", color()), wx() + 19, by + 4, Ui.TEXT, false);
        Ui.button(c, tr, x + W - 60, by, 50, 17, "Fertig", Ui.in(mx, my, x + W - 60, by, 50, 17), true);
    }
    private static void dot(DrawContext c, float x, float y, int color) { Ui.roundHi(c, x - 6, y - 6, 12, 12, 6, 0x66000000); Ui.roundHi(c, x - 5, y - 5, 10, 10, 5, 0xFFFFFFFF); Ui.roundHi(c, x - 3.5f, y - 3.5f, 7, 7, 3.5f, color); }

    /** @return true = schließen */
    public boolean click(double mx, double my) {
        int by = y + H - 24, py = wy() + D + 8; if (Ui.in(mx, my, x + W - 60, by, 50, 17)) return true;
        for (int i = 0; i < PRESETS.length; i++) if (Ui.in(mx, my, wx() + i * 16 - 1, py - 1, 14, 14)) { read(PRESETS[i]); set.accept(PRESETS[i]); return false; }
        if (Ui.in(mx, my, bx() - 4, wy() - 2, BAR + 8, D + 4)) part = 2; else if (Math.hypot(mx - wx() - D / 2., my - wy() - D / 2.) <= D / 2. + 3) part = 1; else part = 0;
        drag(mx, my); return false;
    }
    public void drag(double mx, double my) {
        if (part == 1) {
            double dx = mx - wx() - D / 2., dy = wy() + D / 2. - my; h = (float) (Math.atan2(dy, dx) / (Math.PI * 2)); if (h < 0) h++; s = (float) Math.min(1, Math.hypot(dx, dy) / (D / 2. - 1)); if (v < .05f) v = 1; set.accept(color());
        } else if (part == 2) { v = (float) Math.max(0, Math.min(1, 1 - (my - wy() - 5) / (D - 10))); set.accept(color()); }
    }
    public void release() { part = 0; }

    // ------------------------------------------------------------ Bilder in echter Bildschirm-Auflösung

    private static int px(int gui) { return Math.max(4, Math.round(gui * Ui.guiScale() * Ui.fontScale)); }
    private static final Map<Integer, Identifier> WHEELS = new HashMap<>();
    private static Identifier barId; private static int barKey = -1, barW, barH;
    private record Pic(Identifier id, int w, int h) {}
    private static void picture(DrawContext c, Pic p, int x, int y, int w, int h) {
        var m = c.getMatrices(); m.pushMatrix(); m.translate(x, y); m.scale(w / (float) p.w, h / (float) p.h); c.drawTexture(RenderPipelines.GUI_TEXTURED, p.id, 0, 0, 0, 0, p.w, p.h, p.w, p.h, 0xFFFFFFFF); m.popMatrix();
    }
    private static Pic wheel(int d) {
        return new Pic(WHEELS.computeIfAbsent(d, k -> {
            NativeImage img = new NativeImage(d, d, true); double r = d / 2.;
            for (int j = 0; j < d; j++) for (int i = 0; i < d; i++) { double dx = i + .5 - r, dy = r - j - .5, l = Math.hypot(dx, dy); int a = (int) Math.round(255 * Math.max(0, Math.min(1, r - l))); if (a > 0) img.setColorArgb(i, j, a << 24 | Color.HSBtoRGB((float) (Math.atan2(dy, dx) / (Math.PI * 2)), (float) Math.min(1, l / (r - 1)), 1) & 0xFFFFFF); }
            Identifier id = Identifier.of("pvputils", "dynamic/wheel_" + d); register(id, img); return id;
        }), d, d);
    }
    /** Helligkeit von oben (hell) nach unten (schwarz), Enden rund. */
    private static Pic bar(int w, int h, int color) {
        if (barId == null || barKey != color || barW != w || barH != h) {
            NativeImage img = new NativeImage(w, h, true); double r = w / 2.;
            for (int j = 0; j < h; j++) { double cy = Math.max(r, Math.min(h - r, j + .5)); float f = 1 - Math.max(0, Math.min(1, j / (float) (h - 1))); int c = Math.round((color >> 16 & 255) * f) << 16 | Math.round((color >> 8 & 255) * f) << 8 | Math.round((color & 255) * f); for (int i = 0; i < w; i++) { int a = (int) Math.round(255 * Math.max(0, Math.min(1, r - Math.hypot(i + .5 - r, j + .5 - cy) + .5))); if (a > 0) img.setColorArgb(i, j, a << 24 | c); } }
            barId = Identifier.of("pvputils", "dynamic/wheel_bar" + (barNo = barNo + 1 & 1)); register(barId, img); barKey = color; barW = w; barH = h;
        }
        return new Pic(barId, w, h);
    }
    /** Zwei Bilder im Wechsel: das vorige kann in diesem Bild noch in Gebrauch sein. */
    private static int barNo;
    private static void register(Identifier id, NativeImage img) {
        MinecraftClient.getInstance().getTextureManager().registerTexture(id, new net.minecraft.client.texture.NativeImageBackedTexture(() -> "pvputils wheel", img));
    }
}
