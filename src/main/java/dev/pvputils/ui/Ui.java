package dev.pvputils.ui;

import dev.pvputils.config.ModConfig;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** Zeichen-Helfer im Stil "F Dunkel". */
public final class Ui {
    public static final int BG = 0xF2131418;
    public static final int BG_DARK = 0xFF0F1013;
    public static final int CARD = 0xFF1B1D22;
    public static final int BORDER = 0xFF25272D;
    public static final int LINE = 0xFF1D1F24;
    public static final int FIELD = 0xFF0D0E11;
    public static final int FIELD_BORDER = 0xFF33363D;
    public static final int TEXT = 0xFFF4F4F5;
    public static final int MUTED = 0xFFA1A1AA;
    public static final int OFF = 0xFF3A3D45;
    public static final int GOLD = 0xFFFBBF24;
    public static final int RED = 0xFFF87171;

    private Ui() {}

    public static int accent() { return ModConfig.get().accentColor | 0xFF000000; }

    public static int withAlpha(int rgb, int alpha0to255) { return (alpha0to255 << 24) | (rgb & 0xFFFFFF); }

    /** Rechteck mit leicht abgerundeten Ecken (Radius 2). */
    public static void round(DrawContext c, int x, int y, int w, int h, int color) {
        if (w <= 4 || h <= 4) { c.fill(x, y, x + w, y + h, color); return; }
        c.fill(x + 2, y, x + w - 2, y + h, color);
        c.fill(x, y + 2, x + 2, y + h - 2, color);
        c.fill(x + w - 2, y + 2, x + w, y + h - 2, color);
        c.fill(x + 1, y + 1, x + 2, y + 2, color);
        c.fill(x + w - 2, y + 1, x + w - 1, y + 2, color);
        c.fill(x + 1, y + h - 2, x + 2, y + h - 1, color);
        c.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, color);
    }

    /** Box mit 1px Rand. */
    public static void box(DrawContext c, int x, int y, int w, int h, int bg, int border) {
        round(c, x, y, w, h, border);
        round(c, x + 1, y + 1, w - 2, h - 2, bg);
    }

    public static void toggle(DrawContext c, int x, int y, boolean on) {
        round(c, x, y, 22, 12, on ? accent() : OFF);
        int kx = on ? x + 12 : x + 2;
        round(c, kx, y + 2, 8, 8, 0xFFFFFFFF);
    }

    public static void slider(DrawContext c, int x, int y, int w, float frac) {
        frac = Math.max(0, Math.min(1, frac));
        c.fill(x, y + 3, x + w, y + 5, OFF);
        int fx = x + Math.round(w * frac);
        c.fill(x, y + 3, fx, y + 5, accent());
        round(c, fx - 3, y, 7, 8, 0xFFFFFFFF);
    }

    public static void button(DrawContext c, TextRenderer tr, int x, int y, int w, int h, String label, boolean hover, boolean primary) {
        int bg = primary ? accent() : (hover ? 0xFF2A2D34 : 0xFF1D1F24);
        if (primary && hover) bg = brighten(bg);
        if (primary) round(c, x, y, w, h, bg); else box(c, x, y, w, h, bg, FIELD_BORDER);
        c.drawText(tr, label, x + (w - tr.getWidth(label)) / 2, y + (h - 8) / 2, primary ? 0xFFFFFFFF : TEXT, false);
    }

    public static int brighten(int argb) {
        int a = argb >>> 24, r = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255;
        r = Math.min(255, r + 25); g = Math.min(255, g + 25); b = Math.min(255, b + 25);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    /** Mischt die Farbe um f (0..1) Richtung Weiß. */
    public static int brighten(int argb, float f) {
        int a = argb >>> 24, r = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255;
        r += Math.round((255 - r) * f); g += Math.round((255 - g) * f); b += Math.round((255 - b) * f);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    /** Zeichnet etwas skaliert: (x, y) ist die linke obere Ecke, innen wird bei (0, 0) gezeichnet. */
    public static void scaled(DrawContext c, int x, int y, float s, Runnable draw) {
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(x, y);
        c.getMatrices().scale(s, s);
        draw.run();
        c.getMatrices().popMatrix();
    }

    public static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }
}
