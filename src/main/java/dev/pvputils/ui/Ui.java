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
    public static final int MUTED = 0xFFA1A1AA;
    public static final int OFF = 0xFF555A64;
    public static final int GOLD = 0xFFFBBF24;
    public static final int RED = 0xFFF87171;

    private Ui() {}

    /** Glatte Schrift (Inter) statt Pixelschrift, solange true. */
    public static boolean smoothActive = false;
    private static final net.minecraft.text.StyleSpriteSource.Font[] SMOOTH = new net.minecraft.text.StyleSpriteSource.Font[7];

    private static final net.minecraft.text.StyleSpriteSource.Font[] SMOOTH_BIG = new net.minecraft.text.StyleSpriteSource.Font[7];

    /** Große glatte Schrift für Titel (in Titelgröße erzeugt statt hochskaliert, damit sie scharf bleibt). */
    public static net.minecraft.text.StyleSpriteSource.Font bigFont() {
        int n = Math.round(guiScale() * fontScale);
        n = Math.max(1, Math.min(6, n));
        if (SMOOTH_BIG[n] == null) SMOOTH_BIG[n] = new net.minecraft.text.StyleSpriteSource.Font(net.minecraft.util.Identifier.of("pvputils", "smoothbig" + n));
        return SMOOTH_BIG[n];
    }

    /** Glatte Schrift in der Auflösung der aktuellen GUI-Größe (sonst wirkt sie bei GUI 3/4 pixelig). */
    public static net.minecraft.text.StyleSpriteSource.Font smoothFont() {
        int n = Math.round(guiScale() * fontScale);
        n = Math.max(1, Math.min(6, n));
        if (SMOOTH[n] == null) SMOOTH[n] = new net.minecraft.text.StyleSpriteSource.Font(net.minecraft.util.Identifier.of("pvputils", "smooth" + n));
        return SMOOTH[n];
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
        float sf = guiScale();
        c.getMatrices().pushMatrix();
        c.getMatrices().scale(1f / sf, 1f / sf);
        int X = Math.round(x * sf), Y = Math.round(y * sf), W = Math.round(x * sf + w * sf) - X, H = Math.round(y * sf + h * sf) - Y;
        int R = Math.max(0, Math.min(Math.round(r * sf), Math.min(W, H) / 2));
        if (W > 0 && H > 0) {
            if (R <= 0 || mask == 0) c.fill(X, Y, X + W, Y + H, color);
            else {
                for (int i = 0; i < R; i++) {
                    aaRow(c, X, Y + i, W, R, i, (mask & 1) != 0, (mask & 2) != 0, color);
                    aaRow(c, X, Y + H - 1 - i, W, R, i, (mask & 4) != 0, (mask & 8) != 0, color);
                }
                if (H - 2 * R > 0) c.fill(X, Y + R, X + W, Y + H - R, color);
            }
        }
        c.getMatrices().popMatrix();
    }

    /** Abstand des Kreisbogens vom Rand in Höhe yy (0 = ganz außen). */
    private static double arcInset(int R, double yy) {
        double dy = R - yy;
        return R - Math.sqrt(Math.max(0, (double) R * R - dy * dy));
    }

    /** Eine Pixelreihe einer Ecke: voller Teil + halbdurchsichtige Kantenpixel (Kantenglättung). */
    private static void aaRow(DrawContext c, int X, int Y, int W, int R, int i, boolean left, boolean right, int color) {
        int solid = (int) Math.ceil(arcInset(R, i) - 1e-6);
        int from = (int) Math.floor(arcInset(R, i + 1));
        int l = left ? solid : 0, r = right ? solid : 0;
        if (W - l - r > 0) c.fill(X + l, Y, X + W - r, Y + 1, color);
        int a = color >>> 24, rgb = color & 0xFFFFFF;
        for (int j = from; j < solid; j++) {
            int cnt = 0;
            for (int sy = 0; sy < 4; sy++) {
                double b = arcInset(R, i + (sy + 0.5) / 4);
                for (int sx = 0; sx < 4; sx++) if (j + (sx + 0.5) / 4 >= b) cnt++;
            }
            if (cnt == 0) continue;
            int col = (Math.round(a * cnt / 16f) << 24) | rgb;
            if (left) c.fill(X + j, Y, X + j + 1, Y + 1, col);
            if (right) c.fill(X + W - 1 - j, Y, X + W - j, Y + 1, col);
        }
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
        roundHi(c, x, y, w, h, r, border);
        roundHi(c, x + 1, y + 1, w - 2, h - 2, Math.max(0, r - 1), bg);
    }

    /** Weicher Schatten um ein abgerundetes Rechteck. */
    public static void shadow(DrawContext c, float x, float y, float w, float h, float r, int size, int alpha) {
        for (int i = size; i >= 1; i--) {
            int a = Math.round(alpha * (1f - i / (float) (size + 1)) / size * 1.6f);
            roundHi(c, x - i, y - i + 2, w + 2 * i, h + 2 * i, r + i, a << 24);
        }
    }

    public static void toggle(DrawContext c, int x, int y, boolean on) {
        roundHi(c, x, y, 22, 12, 6, on ? accent() : OFF);
        float kx = on ? x + 12 : x + 2;
        roundHi(c, kx, y + 2, 8, 8, 4, 0xFFFFFFFF);
    }

    public static void slider(DrawContext c, int x, int y, int w, float frac) {
        frac = Math.max(0, Math.min(1, frac));
        roundHi(c, x, y + 2.5f, w, 3, 1.5f, OFF);
        float fx = x + w * frac;
        roundHi(c, x, y + 2.5f, fx - x, 3, 1.5f, accent());
        roundHi(c, fx - 5, y - 1, 10, 10, 5, withAlpha(accent(), 0x55));
        roundHi(c, fx - 4, y, 8, 8, 4, 0xFFFFFFFF);
    }

    public static void button(DrawContext c, TextRenderer tr, int x, int y, int w, int h, String label, boolean hover, boolean primary) {
        int bg = primary ? accent() : (hover ? 0x2EFFFFFF : 0x1AFFFFFF);
        if (primary && hover) bg = brighten(bg);
        if (primary) roundHi(c, x, y, w, h, 6, bg); else box(c, x, y, w, h, bg, 0x14FFFFFF, 6);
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
        float sf = guiScale();
        return Math.max(1, Math.round(s * sf)) / sf;
    }

    /** Wie crisp, aber nie größer als s (zum Einpassen in den Platz). */
    public static float crispDown(float s) {
        float sf = guiScale();
        return Math.max(1, (int) Math.floor(s * sf + 1e-4f)) / sf;
    }

    /** Position auf das Bildschirm-Pixelraster legen. */
    public static float snap(float v) {
        float sf = guiScale();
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
