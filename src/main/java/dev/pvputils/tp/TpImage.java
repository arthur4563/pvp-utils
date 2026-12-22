package dev.pvputils.tp;

import net.minecraft.client.texture.NativeImage;

import java.io.IOException;

/** Bild in ARGB mit allen Bearbeitungen (Farbe, Pixel, Umriss, …). */
public final class TpImage {
    public final int w, h;
    public final int[] px;

    public TpImage(int w, int h, int[] px) { this.w = w; this.h = h; this.px = px; }

    public static TpImage read(byte[] png) throws IOException {
        try (NativeImage n = NativeImage.read(png)) {
            int w = n.getWidth(), h = n.getHeight();
            int[] p = new int[w * h];
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) p[y * w + x] = n.getColorArgb(x, y);
            return new TpImage(w, h, p);
        }
    }

    public NativeImage toNative() {
        NativeImage n = new NativeImage(w, h, false);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) n.setColorArgb(x, y, px[y * w + x]);
        return n;
    }

    /** Einzelbilder einer Animation untereinander? */
    public int frames() { return h > w && h % w == 0 ? h / w : 1; }

    /** Wendet erst die Kategorie-, dann die Gesamt-Einstellungen an. */
    public TpImage apply(TpCat c, TpCat all, TpCategories.Kind kind) {
        int[] p = px.clone();
        int fh = h / frames();
        if (c.pixel > 0) pixelate(p, fh, c.pixel);
        if (c.flip && kind == TpCategories.Kind.ITEM) for (int y = 0; y < h; y++) for (int x = 0; x < w / 2; x++) { int a = y * w + x, b = y * w + w - 1 - x, t = p[a]; p[a] = p[b]; p[b] = t; }
        color(p, c, kind != TpCategories.Kind.ENTITY && kind != TpCategories.Kind.BLOCK);
        if (all != null) color(p, all, false);
        if (c.outline > 0 && kind == TpCategories.Kind.ITEM) for (int i = 0; i < c.outline; i++) outline(p, fh, 0xFF000000 | c.outlineColor);
        return new TpImage(w, h, p);
    }

    private void pixelate(int[] p, int fh, int level) {
        int s = Math.max(1, Math.round(w / 16f)) << level;
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int f = y / fh * fh, cy = Math.min(f + (y - f) / s * s + s / 2, Math.min(h, f + fh) - 1), cx = Math.min(x / s * s + s / 2, w - 1);
            p[y * w + x] = px[cy * w + cx];
        }
    }

    private void outline(int[] p, int fh, int col) {
        int t = Math.max(1, Math.round(w / 16f));
        int[] src = p.clone();
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            if ((src[y * w + x] >>> 24) > 40) continue;
            boolean hit = false;
            for (int d = 1; d <= t && !hit; d++) hit = solid(src, x + d, y, y, fh) || solid(src, x - d, y, y, fh) || solid(src, x, y + d, y, fh) || solid(src, x, y - d, y, fh);
            if (hit) p[y * w + x] = col;
        }
    }

    private boolean solid(int[] s, int x, int y, int from, int fh) {
        return x >= 0 && x < w && y >= 0 && y < h && y / fh == from / fh && (s[y * w + x] >>> 24) > 40;
    }

    private static void color(int[] p, TpCat c, boolean useAlpha) {
        int alpha = useAlpha ? c.alpha : 100;
        boolean hs = c.hue != 0 || c.sat != 100, any = hs || c.bright != 100 || c.contrast != 100 || c.warm != 0 || c.tintAmt > 0 || c.duo || c.invert || alpha != 100;
        if (!any) return;
        float con = c.contrast / 100f, br = c.bright / 100f, ta = c.tintAmt / 100f, wm = c.warm / 100f * 0.35f;
        float tr = (c.tint >> 16 & 255) / 255f, tg = (c.tint >> 8 & 255) / 255f, tb = (c.tint & 255) / 255f;
        // Matrix für Farbton + Sättigung (erhält die Helligkeit)
        double a = Math.toRadians(c.hue), cos = Math.cos(a), sin = Math.sin(a), sat = c.sat / 100.0;
        double[] m = {.213 + cos * .787 - sin * .213, .715 - cos * .715 - sin * .715, .072 - cos * .072 + sin * .928,
                .213 - cos * .213 + sin * .143, .715 + cos * .285 + sin * .140, .072 - cos * .072 - sin * .283,
                .213 - cos * .213 - sin * .787, .715 - cos * .715 + sin * .715, .072 + cos * .928 + sin * .072};
        for (int i = 0; i < p.length; i++) {
            int v = p[i], al = v >>> 24;
            if (al == 0) continue;
            float r = (v >> 16 & 255) / 255f, g = (v >> 8 & 255) / 255f, b = (v & 255) / 255f;
            if (c.invert) { r = 1 - r; g = 1 - g; b = 1 - b; }
            if (hs) {
                double nr = r * m[0] + g * m[1] + b * m[2], ng = r * m[3] + g * m[4] + b * m[5], nb = r * m[6] + g * m[7] + b * m[8];
                double l = .213 * nr + .715 * ng + .072 * nb;
                r = (float) (l + (nr - l) * sat); g = (float) (l + (ng - l) * sat); b = (float) (l + (nb - l) * sat);
            }
            r = ((r - .5f) * con + .5f) * br; g = ((g - .5f) * con + .5f) * br; b = ((b - .5f) * con + .5f) * br;
            if (wm != 0) { r += wm * r; b -= wm * b; }
            float l = cl(.299f * r + .587f * g + .114f * b);
            if (c.duo) {
                r = mix(c.duoDark >> 16 & 255, c.duoLight >> 16 & 255, l); g = mix(c.duoDark >> 8 & 255, c.duoLight >> 8 & 255, l); b = mix(c.duoDark & 255, c.duoLight & 255, l);
            }
            if (ta > 0) {
                // Tönen: dunkle Stellen bleiben dunkel, sehr helle bleiben hell
                float hi = Math.max(0, l - .75f) * 2;
                r += (cl(tr * l * 1.5f + hi * (1 - tr)) - r) * ta; g += (cl(tg * l * 1.5f + hi * (1 - tg)) - g) * ta; b += (cl(tb * l * 1.5f + hi * (1 - tb)) - b) * ta;
            }
            p[i] = Math.round(al * alpha / 100f) << 24 | Math.round(cl(r) * 255) << 16 | Math.round(cl(g) * 255) << 8 | Math.round(cl(b) * 255);
        }
    }

    private static float mix(int a, int b, float t) { return (a + (b - a) * t) / 255f; }
    private static float cl(float v) { return Math.max(0, Math.min(1, v)); }
}
