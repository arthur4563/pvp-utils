package dev.pvputils.tp;

/** Einstellungen für eine Texturen-Kategorie (wird in der Konfig gespeichert). */
public class TpCat {
    /** Gewählter Style, "" = Standard */
    public String style = "";
    public int hue = 0, sat = 100, bright = 100, contrast = 100, warm = 0;
    public int tint = 0x8B5CF6, tintAmt = 0;
    public boolean duo = false;
    public int duoDark = 0x2E1065, duoLight = 0xF0ABFC;
    public int alpha = 100;
    public boolean invert = false, flip = false;
    /** 0 aus, 1–3 = immer gröbere Pixel */
    public int pixel = 0;
    /** Umriss in Pixeln (nur Items) */
    public int outline = 0, outlineColor = 0xFFFFFF;
    public int animSpeed = 100;
    /** Größen in % */
    public int hand = 100, ground = 100, placed = 100;

    public TpCat copy() { com.google.gson.Gson g = new com.google.gson.Gson(); return g.fromJson(g.toJson(this), TpCat.class); }

    /** Werden Bilder verändert? */
    public boolean recolors() {
        return hue != 0 || sat != 100 || bright != 100 || contrast != 100 || warm != 0 || tintAmt > 0 || duo || alpha != 100
                || invert || flip || pixel > 0 || outline > 0;
    }

    /** Muss für diese Kategorie etwas ins Pack? */
    public boolean needsFiles() { return !style.isEmpty() || recolors() || animSpeed != 100; }

    public boolean changed() { return needsFiles() || hand != 100 || ground != 100 || placed != 100; }

    /** Alles, was das Aussehen vom Pack bestimmt (ohne Größen, die wirken sofort). */
    public String signature() {
        return needsFiles() ? String.join(",", style, "" + hue, "" + sat, "" + bright, "" + contrast, "" + warm, "" + tint, "" + tintAmt, "" + duo, "" + duoDark,
                "" + duoLight, "" + alpha, "" + invert, "" + flip, "" + pixel, "" + outline, "" + outlineColor, "" + animSpeed) : "";
    }

    public static void sanitizeAll(TpCat c) { c.sanitize(); }

    void sanitize() {
        if (style == null) style = "";
        hue = c(hue, -180, 180); sat = c(sat, 0, 250); bright = c(bright, 20, 250); contrast = c(contrast, 0, 250); warm = c(warm, -100, 100);
        tintAmt = c(tintAmt, 0, 100); alpha = c(alpha, 10, 100); pixel = c(pixel, 0, 3); outline = c(outline, 0, 3); animSpeed = c(animSpeed, 25, 400);
        hand = c(hand, 30, 200); ground = c(ground, 25, 400); placed = c(placed, 30, 200);
    }
    private static int c(int v, int a, int b) { return Math.max(a, Math.min(b, v)); }
}
