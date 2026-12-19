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
        int X = Math.round(x * sf), Y = Math.round(y * sf), W = Math.round(x * sf + w * sf) - X, H = Math.round(y * sf + h * sf) - Y;
        if (W <= 0 || H <= 0 || (color >>> 24) == 0) return;
        int R = Math.max(0, Math.min(Math.round(r * sf), Math.min(W, H) / 2));
        c.getMatrices().pushMatrix();
        c.getMatrices().scale(1f / sf, 1f / sf);
        if (R <= 0 || mask == 0) c.fill(X, Y, X + W, Y + H, color);
        else {
            // Ecken als fertige, geglättete Kreis-Textur (wenige Zeichenbefehle -> schnell)
            net.minecraft.util.Identifier tex = circle(R);
            corner(c, tex, X, Y, R, 0, 0, (mask & 1) != 0, color);
            corner(c, tex, X + W - R, Y, R, R, 0, (mask & 2) != 0, color);
            corner(c, tex, X, Y + H - R, R, 0, R, (mask & 4) != 0, color);
            corner(c, tex, X + W - R, Y + H - R, R, R, R, (mask & 8) != 0, color);
            if (W - 2 * R > 0) c.fill(X + R, Y, X + W - R, Y + H, color);
            if (H - 2 * R > 0) {
                c.fill(X, Y + R, X + R, Y + H - R, color);
                c.fill(X + W - R, Y + R, X + W, Y + H - R, color);
            }
        }
        c.getMatrices().popMatrix();
    }

    private static void corner(DrawContext c, net.minecraft.util.Identifier tex, int x, int y, int R, int u, int v, boolean rounded, int color) {
        if (rounded) c.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, tex, x, y, u, v, R, R, 2 * R, 2 * R, color);
        else c.fill(x, y, x + R, y + R, color);
    }

    private static final java.util.Map<Integer, net.minecraft.util.Identifier> CIRCLES = new java.util.HashMap<>();

    /** Weißer, kantengeglätteter Kreis mit Radius R (in Bildschirm-Pixeln), einmal erzeugt und dann wiederverwendet. */
    private static net.minecraft.util.Identifier circle(int R) {
        net.minecraft.util.Identifier id = CIRCLES.get(R);
        if (id != null) return id;
        int d = 2 * R;
        net.minecraft.client.texture.NativeImage img = new net.minecraft.client.texture.NativeImage(d, d, false);
        for (int py = 0; py < d; py++) for (int px = 0; px < d; px++) {
            int cnt = 0;
            for (int sy = 0; sy < 4; sy++) for (int sx = 0; sx < 4; sx++) {
                double dx = px + (sx + 0.5) / 4 - R, dy = py + (sy + 0.5) / 4 - R;
                if (dx * dx + dy * dy <= (double) R * R) cnt++;
            }
            img.setColorArgb(px, py, (Math.round(255 * cnt / 16f) << 24) | 0xFFFFFF);
        }
        id = net.minecraft.util.Identifier.of("pvputils", "dynamic/circle_" + R);
        net.minecraft.client.texture.NativeImageBackedTexture t = new net.minecraft.client.texture.NativeImageBackedTexture(() -> "pvputils circle", img);
        net.minecraft.client.MinecraftClient.getInstance().getTextureManager().registerTexture(id, t);
        CIRCLES.put(R, id);
        return id;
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
        int steps = 5;
        for (int k = steps; k >= 1; k--) {
            float i = size * k / (float) steps;
            int a = Math.round(alpha * (1f - k / (float) (steps + 1)) / steps * 1.6f);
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
