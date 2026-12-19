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
    public static final int OFF = 0xFF3A3D45;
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
     * Abgerundetes Rechteck, gezeichnet in echter Bildschirm-Auflösung (nicht in groben GUI-Pixeln),
     * damit Ecken bei großer GUI-Größe nicht treppig aussehen. Maße in GUI-Einheiten.
     */
    public static void roundHi(DrawContext c, float x, float y, float w, float h, float r, int color) {
        float sf = (float) net.minecraft.client.MinecraftClient.getInstance().getWindow().getScaleFactor();
        if (sf <= 0) sf = 1;
        c.getMatrices().pushMatrix();
        c.getMatrices().scale(1f / sf, 1f / sf);
        int X = Math.round(x * sf), Y = Math.round(y * sf), W = Math.round(w * sf), H = Math.round(h * sf);
        int R = Math.max(0, Math.min(Math.round(r * sf), Math.min(W, H) / 2));
        for (int i = 0; i < R; i++) {
            double dy = R - i - 0.5;
            int inset = (int) Math.round(R - Math.sqrt(Math.max(0, R * (double) R - dy * dy)));
            c.fill(X + inset, Y + i, X + W - inset, Y + i + 1, color);
            c.fill(X + inset, Y + H - 1 - i, X + W - inset, Y + H - i, color);
        }
        if (H - 2 * R > 0) c.fill(X, Y + R, X + W, Y + H - R, color);
        c.getMatrices().popMatrix();
    }

    /** Rechteck mit abgerundeten Ecken. */
    public static void round(DrawContext c, int x, int y, int w, int h, int color) {
        roundHi(c, x, y, w, h, Math.min(3, Math.min(w, h) / 2f), color);
    }

    /** Box mit 1px Rand. */
    public static void box(DrawContext c, int x, int y, int w, int h, int bg, int border) {
        round(c, x, y, w, h, border);
        round(c, x + 1, y + 1, w - 2, h - 2, bg);
    }

    public static void toggle(DrawContext c, int x, int y, boolean on) {
        roundHi(c, x, y, 22, 12, 6, on ? accent() : OFF);
        float kx = on ? x + 12 : x + 2;
        roundHi(c, kx, y + 2, 8, 8, 4, 0xFFFFFFFF);
    }

    public static void slider(DrawContext c, int x, int y, int w, float frac) {
        frac = Math.max(0, Math.min(1, frac));
        roundHi(c, x, y + 3, w, 2, 1, OFF);
        float fx = x + w * frac;
        roundHi(c, x, y + 3, fx - x, 2, 1, accent());
        roundHi(c, fx - 4, y, 8, 8, 4, 0xFFFFFFFF);
    }

    public static void button(DrawContext c, TextRenderer tr, int x, int y, int w, int h, String label, boolean hover, boolean primary) {
        int bg = primary ? accent() : (hover ? 0xFF2A2D34 : 0xFF1D1F24);
        if (primary && hover) bg = brighten(bg);
        if (primary) round(c, x, y, w, h, bg); else box(c, x, y, w, h, bg, FIELD_BORDER);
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
