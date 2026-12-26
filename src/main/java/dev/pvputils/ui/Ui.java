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
    /** Textfarbe (im Menü einstellbar, wird beim Zeichnen gesetzt). */
    public static int TEXT = 0xFFF4F4F5;
    public static final int TEXT_DEFAULT = 0xFFF4F4F5;
    public static int MUTED = 0xFFA1A1AA;
    public static int OFF = 0xFF555A64;
    public static final int MUTED_DEFAULT = 0xFFA1A1AA, OFF_DEFAULT = 0xFF555A64;
    /** Helles Menü (dunkle Schrift auf milchig-weißem Glas), nur während das Menü gezeichnet wird. */
    public static boolean light = false;
    /** Farbe der Gruppen-Überschriften (0 = Akzentfarbe). */
    public static int headOverride = 0;
    public static int fieldBg(boolean hover) { return light ? (hover ? 0x1F000000 : 0x12000000) : (hover ? 0x2EFFFFFF : 0x1AFFFFFF); }
    public static int fieldBorder() { return light ? 0x12000000 : 0x14FFFFFF; }
    public static int inputBg() { return light ? 0xD9FFFFFF : 0x59000000; }
    public static int inputBorder() { return light ? 0x1F000000 : 0x1FFFFFFF; }
    public static int line() { return light ? 0x12000000 : 0x14FFFFFF; }
    public static final int GOLD = 0xFFFBBF24;
    public static final int RED = 0xFFF87171;

    private Ui() {}

    /** Glatte Schrift (Inter) statt Pixelschrift, solange true. */
    public static boolean smoothActive = false;
    /** Für diese Schrifthöhen (in Bildschirm-Pixeln) gibt es Schrift-Dateien: 8 bis 32, dann in Vierer-Schritten bis 48 (tools/font/make.py) */
    private static int size(int p) { return p <= 8 ? 8 : p <= 32 ? p : Math.min(48, p / 4 * 4); }
    private static final net.minecraft.text.StyleSpriteSource.Font[] SMOOTH = new net.minecraft.text.StyleSpriteSource.Font[49], SMOOTH_BIG = new net.minecraft.text.StyleSpriteSource.Font[49];
    /** Größter Faktor bis s, bei dem die Schrift genau aufs Pixelraster passt. */
    public static float fontSnap(float s) { float g = guiScale() * 8; int p = (int) Math.floor(g * s + .01f); return p < 8 ? s : size(p) / g; }

    /** Große glatte Schrift für Titel (in Titelgröße erzeugt statt hochskaliert, damit sie scharf bleibt). */
    public static net.minecraft.text.StyleSpriteSource.Font bigFont() { return font(SMOOTH_BIG, "smoothbig"); }
    /** Glatte Schrift in der Auflösung der aktuellen GUI- und Menü-Größe. */
    public static net.minecraft.text.StyleSpriteSource.Font smoothFont() { return font(SMOOTH, "smooth"); }
    private static net.minecraft.text.StyleSpriteSource.Font font(net.minecraft.text.StyleSpriteSource.Font[] a, String name) {
        int n = size(Math.round(8 * guiScale() * fontScale)); if (a[n] == null) a[n] = new net.minecraft.text.StyleSpriteSource.Font(net.minecraft.util.Identifier.of("pvputils", name + n)); return a[n];
    }

    /** Farbe des gerade offenen Moduls im Menü (0 = normale Akzentfarbe). */
    public static int accentOverride = 0;

    public static int accent() { return accentOverride != 0 ? accentOverride | 0xFF000000 : ModConfig.get().accentColor | 0xFF000000; }

    /** Dunkle Schrift auf hellen Farben (z.B. Gold), sonst weiß. */
    public static int textOn(int bg) {
        int r = (bg >> 16) & 255, g = (bg >> 8) & 255, b = bg & 255;
        return (0.299 * r + 0.587 * g + 0.114 * b) > 160 ? 0xFF1A1405 : 0xFFFFFFFF;
    }

    public static int withAlpha(int rgb, int alpha0to255) { return (alpha0to255 << 24) | (rgb & 0xFFFFFF); }

    /**
     * Abgerundetes Rechteck in echter Bildschirm-Auflösung mit weichen (geglätteten) Ecken.
     * Maße in GUI-Einheiten.
     */
    public static void roundHi(DrawContext c, float x, float y, float w, float h, float r, int color) {
        roundHi(c, x, y, w, h, r, color, 15);
    }

    /** Wie roundHi, aber nur die Ecken aus mask sind rund (1 = oben links, 2 = oben rechts, 4 = unten links, 8 = unten rechts). */
    public static void roundHi(DrawContext c, float x, float y, float w, float h, float r, int color, int mask) {
        // echte Bildschirm-Pixel, Verschieben und Verkleinern vom Menü mitgerechnet: so bleiben Kanten und Ecken immer scharf
        var m = c.getMatrices(); boolean flat = Rounds.flat(m); float g = guiScale(), sx = flat ? m.m00 * g : g, sy = flat ? m.m11 * g : g, ox = flat ? m.m20 * g : 0, oy = flat ? m.m21 * g : 0;
        int X = Math.round(x * sx + ox), Y = Math.round(y * sy + oy), W = Math.round((x + w) * sx + ox) - X, H = Math.round((y + h) * sy + oy) - Y;
        if (W <= 0 || H <= 0 || (color >>> 24) == 0) return;
        int R = Math.max(0, Math.min(Math.round(r * sx), Math.min(W, H) / 2));
        Rounds.add(c, X, Y, W, H, R, color, mask);
    }

    /** Rechteck mit abgerundeten Ecken. */
    public static void round(DrawContext c, int x, int y, int w, int h, int color) {
        roundHi(c, x, y, w, h, Math.min(5, Math.min(w, h) / 2f), color);
    }

    /** Box mit 1px Rand. */
    public static void box(DrawContext c, int x, int y, int w, int h, int bg, int border) {
        box(c, x, y, w, h, bg, border, Math.min(5, Math.min(w, h) / 2f));
    }

    /** Box mit 1px Rand und eigenem Eckenradius. */
    public static void box(DrawContext c, float x, float y, float w, float h, int bg, int border, float r) {
        Rounds.begin();
        roundHi(c, x, y, w, h, r, border);
        roundHi(c, x + 1, y + 1, w - 2, h - 2, Math.max(0, r - 1), bg);
        Rounds.end(c);
    }

    /** Weicher Schatten um ein abgerundetes Rechteck. */
    public static void shadow(DrawContext c, float x, float y, float w, float h, float r, int size, int alpha) {
        int steps = 5; Rounds.begin();
        for (int k = steps; k >= 1; k--) {
            float i = size * k / (float) steps;
            int a = Math.round(alpha * (1f - k / (float) (steps + 1)) / steps * 1.6f);
            roundHi(c, x - i, y - i + 2, w + 2 * i, h + 2 * i, r + i, a << 24);
        }
        Rounds.end(c);
    }

    public static void toggle(DrawContext c, int x, int y, boolean on) {
        Rounds.begin(); roundHi(c, x, y, 22, 12, 6, on ? accent() : OFF);
        float kx = on ? x + 12 : x + 2;
        roundHi(c, kx, y + 2, 8, 8, 4, 0xFFFFFFFF); Rounds.end(c);
    }

    public static void slider(DrawContext c, int x, int y, int w, float frac) {
        frac = Math.max(0, Math.min(1, frac));
        Rounds.begin(); roundHi(c, x, y + 2.5f, w, 3, 1.5f, OFF);
        float fx = x + w * frac;
        roundHi(c, x, y + 2.5f, fx - x, 3, 1.5f, accent());
        roundHi(c, fx - 5, y - 1, 10, 10, 5, withAlpha(accent(), 0x55));
        roundHi(c, fx - 4, y, 8, 8, 4, 0xFFFFFFFF); Rounds.end(c);
    }

    public static void button(DrawContext c, TextRenderer tr, int x, int y, int w, int h, String label, boolean hover, boolean primary) {
        int bg = primary ? accent() : fieldBg(hover);
        if (primary && hover) bg = brighten(bg);
        if (primary) roundHi(c, x, y, w, h, 6, bg); else box(c, x, y, w, h, bg, fieldBorder(), 6);
        c.drawText(tr, label, x + (w - tr.getWidth(label)) / 2, y + (h - 8) / 2, primary ? textOn(bg) : TEXT, false);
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

    public static float guiScale() {
        double sf = net.minecraft.client.MinecraftClient.getInstance().getWindow().getScaleFactor();
        return sf <= 0 ? 1f : (float) sf;
    }

    /**
     * Nächster Faktor, bei dem ein Spiel-Pixel genau eine ganze Zahl Bildschirm-Pixel groß ist.
     * So bleiben Pixelschrift und Item-Icons scharf und gleichmäßig (keine "krummen" Pixel).
     */
    public static float crisp(float s) {
        float sf = guiScale() * fontScale;
        return Math.max(1, Math.round(s * sf)) / sf;
    }

    /** Wie crisp, aber nie größer als s (zum Einpassen in den Platz). */
    public static float crispDown(float s) {
        float sf = guiScale() * fontScale;
        return Math.max(1, (int) Math.floor(s * sf + 1e-4f)) / sf;
    }

    /** Position auf das Bildschirm-Pixelraster legen. */
    public static float snap(float v) {
        float sf = guiScale() * fontScale;
        return Math.round(v * sf) / sf;
    }

    /** Zusätzlicher Faktor für die Schrift-Auflösung, wenn etwas skaliert gezeichnet wird. */
    public static float fontScale = 1f;

    /** Zeichnet etwas skaliert (gerundet auf scharfe Größen): (x, y) ist die linke obere Ecke, innen bei (0, 0). */
    public static void scaled(DrawContext c, int x, int y, float s, Runnable draw) {
        s = crisp(s);
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(snap(x), snap(y));
        c.getMatrices().scale(s, s);
        draw.run();
        c.getMatrices().popMatrix();
    }

    public static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }
}
