package dev.pvputils.fx;

import dev.pvputils.fx.FxCanvas.Sp;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import static dev.pvputils.fx.FxCanvas.back;
import static dev.pvputils.fx.FxCanvas.cl;
import static dev.pvputils.fx.FxCanvas.cos;
import static dev.pvputils.fx.FxCanvas.in;
import static dev.pvputils.fx.FxCanvas.mix;
import static dev.pvputils.fx.FxCanvas.out;
import static dev.pvputils.fx.FxCanvas.sin;

/** Kill-Effekte aus Pixeln und Würfeln. Was mit der Figur passiert, steht in FxPerson. */
final class FxPixel {
    private FxPixel() {}
    private static final float TAU = 6.2831855f;
    /** Kräftige Farben für alles Bunte */
    static final int[] NEON = {0xFF2D6F, 0xFF8A1F, 0xFFE14D, 0x4BFF7A, 0x35E0FF, 0x5B7BFF, 0xB45CFF, 0xFF7AD9};
    static int neon(int i) { return NEON[Math.floorMod(i, NEON.length)]; }
    static int rainbow(float h) { return java.awt.Color.HSBtoRGB(h - (float) Math.floor(h), .72f, 1) & 0xFFFFFF; }
    private static Quaternionf rot(float x, float y, float z) { return new Quaternionf().rotationXYZ(x, y, z); }
    /** Waagerecht nach rechts (vom Betrachter aus) */
    private static Vector3f rh(FxCanvas g) { return FxLibrary.rh(g); }

    // ------------------------------------------------------------ Pixel-Schrift und Pixel-Bilder

    private static final String ABC = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789%+!";
    /** 3 x 5 Pixel je Zeichen, zeilenweise */
    private static final String[] FONT = {"010101111101101", "110101110101110", "011100100100011", "110101101101110", "111100110100111", "111100110100100", "011100101101011", "101101111101101", "111010010010111", "001001001101010", "101101110101101", "100100100100111", "101111111101101", "110101101101101",
            "010101101101010", "110101110100100", "010101101110011", "110101110101101", "011100010001110", "111010010010010", "101101101101111", "101101101101010", "101101111111101", "101101010101101", "101101010010010", "111001010100111",
            "111101101101111", "010110010010111", "111001111100111", "111001011001111", "101101111001001", "111100111001111", "111100111101111", "111001010010010", "111101111101111", "111101111001111", "101001010100101", "000010111010000", "010010010000010"};
    /** Text aus Pixeln, mittig um (x, y, z), px = Größe von einem Pixel. */
    static void text(FxCanvas g, String s, float x, float y, float z, float px, int rgb, float a) {
        float w = (s.length() * 4 - 1) * px; for (int i = 0; i < s.length(); i++) { int c = ABC.indexOf(s.charAt(i)); if (c >= 0) rows(g, FONT[c], 3, x, y, z, px, i * 4 * px - w / 2, 2.5f * px, rgb, 0, a); }
    }
    /** Zeichnet ein Muster (Breite w), Nachbarn mit gleicher Farbe als ein Streifen. ox, oy = linke obere Ecke. */
    private static void rows(FxCanvas g, String m, int w, float x, float y, float z, float px, float ox, float oy, int c1, int c2, float a) {
        for (int j = 0; j * w < m.length(); j++) for (int i = 0; i < w; ) {
            char c = m.charAt(j * w + i); int k = i; while (k < w && m.charAt(j * w + k) == c) k++;
            if (c != '0') { float mx = ox + (i + k) / 2f * px, my = oy - (j + .5f) * px; g.bill(Sp.SOLID, x + g.right.x * mx + g.up.x * my, y + g.right.y * mx + g.up.y * my, z + g.right.z * mx + g.up.z * my, (k - i) * px / 2 * 1.02f, px / 2 * 1.02f, 0, c == '1' ? c1 : c == '2' ? c2 : c == '3' ? 0xFFFFFF : 0x14121C, a); }
            i = k;
        }
    }
    static final String HEART = "0110110" + "1311111" + "1111111" + "0111110" + "0011100" + "0001000";
    static void art(FxCanvas g, String m, int w, float x, float y, float z, float px, int c1, int c2, float a) { rows(g, m, w, x, y, z, px, -w * px / 2, m.length() / w * px / 2, c1, c2, a); }
    /** Bunte Würfel, die auseinanderfliegen, aufkommen und liegen bleiben. */
    private static void cubes(FxCanvas g, float t0, float y, int count, float pow, float up, float size, float life) {
        float T = g.t - t0; if (T < 0 || T > life) return;
        for (int i = 0, n = g.n(count); i < n; i++) {
            float a = g.r(i, 80) * TAU, d = pow * (.35f + g.r(i, 81)) * out(cl(T / 1.3f)), h = y + up * (.4f + g.r(i, 82)) * T - 5.2f * T * T, s = size * (.5f + g.r(i, 83)) * cl((life - T) / .4f);
            boolean low = h < s; float sp = low ? .7f : T; g.cube(cos(a) * d, Math.max(s, h), sin(a) * d, s, s, s, low ? rot(0, i, 0) : rot(sp * 7 * g.rs(i, 84), sp * 6 * g.rs(i, 85), 0), neon(i), 1, true);
        }
    }

    // ------------------------------------------------------------ Effekte

    static void pixelate(FxCanvas g) {
        float b = 1.2f, f = g.fade(.1f, .4f); int fr = (int) (g.t * 12); Vector3f r = g.right;
        if (g.t < b) for (int i = 0, n = g.n(40); i < n; i++) { float q = g.seg(.2f, b); if (g.r(i + fr * 7, 1) > q * .85f) continue; float x = g.rs(i + fr * 3, 2) * .75f, s = .035f + .05f * g.r(i, 3); g.bill(Sp.SOLID, r.x * x, .1f + (int) (g.r(i + fr * 5, 4) * 16) * .125f, r.z * x, s, s, 0, neon(i + fr), .95f); }
        for (int i = 0; i < 24; i++) { float a = i / 24f * TAU, d = .9f + .15f * sin(g.t * 6 + i); boolean on = (i + fr) % 3 != 0; g.flat(Sp.SOLID, cos(a) * d, .03f, sin(a) * d, .05f, a, neon(i / 3 + fr / 2), f * (on ? .95f : .25f)); }
        g.flat(Sp.GLOW, 0, .02f, 0, 1.7f, 0, rainbow(g.t * .7f), f * .5f); float e = g.seg(b, b + .4f); if (e > 0 && e < 1) { g.bill(Sp.GLOW, 0, 1, 0, 2.4f * out(e), 0xFFFFFF, (1 - e) * .9f); g.flat(Sp.SHOCK, 0, .05f, 0, 3 * out(e), 0, rainbow(g.t), 1 - e); }
        cubes(g, b, 1, 70, 2.6f, 5, .07f, 1.9f);
    }

    static void voxelWave(FxCanvas g) {
        float q = g.seg(.35f, 2.4f), f = g.fade(.2f, .5f), y = q * 2.1f; g.flat(Sp.GLOW, 0, .03f, 0, 1.6f, 0, rainbow(g.t * .5f), f * .5f);
        if (q > 0 && q < 1) for (int k = 0; k < 2; k++) for (int i = 0; i < 28; i++) { float a = i / 28f * TAU + g.t * (k == 0 ? 2.4f : -1.8f), d = .72f + k * .16f, s = .035f; g.cube(cos(a) * d, y + sin(a * 3 + g.t * 5) * .05f, sin(a) * d, s, s, s, rot(0, -a, 0), rainbow(i / 28f + g.t * .3f), 1, true); }
        for (int i = 0, n = g.n(80); i < n; i++) { float t0 = .4f + g.r(i, 1) * 1.8f, k = (g.t - t0) / 1.1f; if (k < 0 || k > 1) continue; float a = g.r(i, 2) * TAU + k * 5, d = .4f + k * .75f, s = (.03f + .045f * g.r(i, 3)) * (1 - k * k); g.cube(cos(a) * d, (t0 - .4f) / 1.8f * 1.8f + k * k * 1.5f + .1f, sin(a) * d, s, s, s, rot(k * 5, k * 4 + i, 0), rainbow((t0 - .4f) / 1.8f * .8f + .1f * k), 1, true); }
        for (int i = 0; i < 3; i++) { float e = g.seg(.3f + i * .65f, 1.1f + i * .65f); if (e > 0 && e < 1) g.flat(Sp.RING, 0, .05f, 0, .5f + 1.5f * out(e), 0, rainbow(i * .33f + g.t * .3f), 1 - e); }
    }

    private static final String GHOSTY = "0011111100" + "0111111110" + "1133113311" + "1134113411" + "1111111111" + "1111111111" + "1111111111" + "1111111111" + "1101111011";
    static void gameOver(FxCanvas g) {
        float t = (int) (g.t * 15) / 15f, f = g.fade(.05f, .3f); Vector3f v = g.front(.5f);
        for (int i = 0; i < 3; i++) { float gone = cl((t - .25f - i * .18f) / .12f); int col = gone > 0 ? 0x4A4658 : 0xFF2D4F; float y = 2.45f + (gone > 0 && gone < 1 ? .08f : 0), x = (i - 1) * .4f; if (t < 1.35f) art(g, HEART, 7, v.x + g.right.x * x, y, v.z + g.right.z * x, .045f, col, 0, cl(t / .1f) * cl((1.35f - t) / .15f)); }
        for (int i = 0; i < 7; i++) { float T = t - .7f - i * .05f; if (T < 0 || T > 1) continue; float a = i / 7f * TAU, d = .3f + T * .9f, y = .9f + 3.2f * T - 4.4f * T * T, w = .13f * Math.abs(cos(T * 14 + i)); g.bill(Sp.SOLID, cos(a) * d, Math.max(.13f, y), sin(a) * d, Math.max(.02f, w), .13f, 0, 0xFFC928, 1); g.bill(Sp.SOLID, cos(a) * d, Math.max(.13f, y), sin(a) * d, Math.max(.01f, w * .4f), .07f, 0, 0xFFF3A8, 1); }
        if (t > .75f && t < 1.7f) text(g, "+1000", v.x, 1.6f + (t - .75f) * .7f, v.z, .045f, 0xFFFFFF, cl((1.7f - t) / .2f));
        if (t > 1.45f) { float k = back(cl((t - 1.45f) / .3f)); boolean bl = (int) (t * 5) % 2 == 0 || t < 2; float p = .062f * k; text(g, "GAME", v.x, 1.62f, v.z, p, 0x14121C, f * .8f); text(g, "GAME", v.x, 1.66f, v.z, p, bl ? 0xFF2D4F : 0xFFE14D, f); text(g, "OVER", v.x, 1.18f, v.z, p, 0x14121C, f * .8f); text(g, "OVER", v.x, 1.22f, v.z, p, bl ? 0x35E0FF : 0xFFFFFF, f); }
        for (int i = 0; i < 26; i++) { float a = i / 26f * TAU, d = 1.05f; g.flat(Sp.SOLID, Math.round(cos(a) * d * 8) / 8f, .03f, Math.round(sin(a) * d * 8) / 8f, .055f, 0, i % 2 == (int) (t * 6) % 2 ? g.c1 : g.c2, f); }
    }

    /** Steine der Mauer 4 x 6 in der Reihenfolge, in der sie fallen: je 4 Felder (Spalte, Zeile) */
    private static final int[][] FALL = {{2, 0, 3, 0, 3, 1, 3, 2}, {0, 0, 1, 0, 1, 1, 2, 1}, {0, 1, 0, 2, 0, 3, 0, 4}, {1, 2, 1, 3, 2, 2, 2, 3}, {0, 5, 1, 4, 1, 5, 2, 4}, {2, 5, 3, 3, 3, 4, 3, 5}};
    private static final int[] FALLC = {0x3D6BFF, 0x4BE36A, 0x35E0FF, 0xFFD83D, 0xFF3D5C, 0xFF9A2A};
    static void blocks(FxCanvas g) {
        Vector3f r = rh(g), n = g.near(.42f); float s = .175f, w = s * 2; Quaternionf q = new Quaternionf().rotateY((float) Math.atan2(-r.z, r.x)); float f = g.fade(.05f, .2f);
        for (int k = 0; k < 6; k++) { float T = g.t - k * .24f; if (T < 0) continue; float land = .3f, dy = T < land ? (1 - in(T / land)) * 2.6f : 0, sq = T > land ? cl(1 - (T - land) * 9) : 0;
            for (int c = 0; c < 4; c++) { int cx = FALL[k][c * 2], cy = FALL[k][c * 2 + 1]; float clear = (g.t - 1.95f - cy * .11f) / .28f; if (clear >= 1) continue; float x = (cx - 1.5f) * w, y = s + cy * w + dy, fl = clear > 0 ? 1 : sq * .7f, z = s * (clear > 0 ? 1 - clear : 1) * .96f;
                float px = r.x * x + n.x, pz = r.z * x + n.z; g.cube(px, y, pz, z, z, z, q, mix(FALLC[k], 0xFFFFFF, fl), 1, true); g.cube(px, y, pz, z * 1.01f, z * 1.01f, z * 1.01f, q, mix(FALLC[k], 0xFFFFFF, .5f + .5f * fl), .9f, false); } }
        for (int cy = 0; cy < 6; cy++) { float e = (g.t - 1.95f - cy * .11f) / .35f; if (e < 0 || e > 1) continue; float y = s + cy * w; g.beam(r.x * -1.6f + n.x, y, r.z * -1.6f + n.z, r.x * 1.6f + n.x, y, r.z * 1.6f + n.z, .22f * (1 - e), 0xFFFFFF, 1 - e); }
        for (int i = 0, m = g.n(70); i < m; i++) { int cy = i % 6; float T = g.t - 1.98f - cy * .11f; if (T < 0 || T > .8f) continue; float x = g.rs(i, 1) * .7f, z = .05f * (1 - T / .8f) * (.6f + g.r(i, 5)); g.cube(r.x * (x + g.rs(i, 2) * T * 1.6f) + n.x + g.rs(i, 6) * T * .6f, Math.max(z, s + cy * w + (1.4f + g.r(i, 3) * 1.6f) * T - 4.6f * T * T), r.z * (x + g.rs(i, 2) * T * 1.6f) + n.z + g.rs(i, 4) * T * .8f, z, z, z, rot(T * 7, T * 6 + i, 0), FALLC[i * 7 % 6], 1, true); }
        if (g.t > 2.05f) { float e = g.seg(2.05f, 2.3f); Vector3f v = g.front(.7f); text(g, "PERFECT!", v.x, 2.35f, v.z, .052f * back(e), rainbow(g.t * .8f), f); }
        g.flat(Sp.GLOW, n.x * .5f, .03f, n.z * .5f, 1.5f, 0, g.c1, f * .4f);
    }

    static void disco(FxCanvas g) {
        float f = g.fade(.25f, .4f), on = out(g.seg(0, .4f)); int beat = (int) (g.t * 4.6f); float hit = 1 - (g.t * 4.6f - beat);
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) { float d = (float) Math.hypot(x, z); if (d > 3.7f || d / 3.7f > on) continue; int id = (x + 4) * 13 + z + 4; boolean lit = g.r(id + beat * 17, 1) > .32f; int c = neon((int) (g.r(id + beat * 31, 2) * 8)); g.flat(Sp.SOLID, x * .42f, .025f, z * .42f, .2f, 0, lit ? mix(c, 0xFFFFFF, .25f * hit) : mix(c, 0x0A0812, .78f), f); if (lit) g.flat(Sp.GLOW, x * .42f, .035f, z * .42f, .34f, 0, c, f * .35f); }
        float by = 3.15f - .5f * on; g.beam(0, by + .2f, 0, 0, by + 1.3f, 0, .015f, 0xB9BFCC, f);
        for (int k = 0; k < 7; k++) { float a0 = (k + .5f) / 7 * 3.1416f, rr = sin(a0) * .27f; int m = Math.max(4, Math.round(sin(a0) * 13)); for (int i = 0; i < m; i++) { float a = i / (float) m * TAU + g.t * 1.6f; boolean sp = g.r(k * 20 + i + beat * 3, 3) > .82f; g.cube(cos(a) * rr, by + cos(a0) * .27f, sin(a) * rr, .043f, .043f, .043f, rot(0, -a, 0), sp ? 0xFFFFFF : mix(0x7C86A0, neon(i + k + beat), .4f), f, true); } }
        g.bill(Sp.GLOW, 0, by, 0, .75f, 0xFFFFFF, f * .4f); for (int i = 0; i < 9; i++) { float a = i / 9f * TAU + g.t * .9f, d = 1.5f + .35f * sin(g.t * 2 + i * 2); g.beam(Sp.BEAM, 0, by, 0, cos(a) * d, .05f, sin(a) * d, .07f, neon(i + beat / 4), f * .55f); g.flat(Sp.GLOW, cos(a) * d, .04f, sin(a) * d, .3f, 0, neon(i + beat / 4), f); }
        for (int i = 0; i < 6; i++) { float q = (g.t * .7f + i / 6f) % 1, a = i * 1.9f + g.t; g.bill(Sp.NOTE, cos(a) * (.8f + q * .5f), .5f + q * 1.6f, sin(a) * (.8f + q * .5f), .13f, .13f, sin(g.t * 5 + i) * .3f, neon(i), f * sin(q * 3.14f)); }
        cubes(g, 2.35f, 1, 60, 2, 4.4f, .065f, 1.1f);
    }

    static void paint(FxCanvas g) {
        float b = 1.15f;
        for (int i = 0; i < 9; i++) { float t0 = i * .1f, q = (g.t - t0) / .28f; float a = i * 2.4f + .4f, y = .35f + (i * 5 % 9) / 9f * 1.4f, d = 2.6f * (1 - q) + .2f; int c = neon(i * 3); if (q > 0 && q < 1) { for (int k = 0; k < 5; k++) { float dd = d + k * .16f; g.bill(Sp.DISC, cos(a) * dd, y + sin(cl(q - k * .06f) * 3.14f) * .35f, sin(a) * dd, .13f - k * .02f, c, 1 - k * .18f); } } else if (q >= 1 && q < 2.6f) { float e = (q - 1) / 1.6f; for (int k = 0; k < 7; k++) { float w = k * .9f + i; float s = .05f * (1 - e); g.cube(cos(a) * .25f + cos(w) * e * .55f, y + sin(w) * e * .4f - e * e * .4f, sin(a) * .25f + sin(w * 1.7f) * e * .5f, s, s, s, rot(w, e * 5, 0), c, 1, true); } } }
        float T = g.t - b; if (T < 0) return; float life = g.dur - b, p = T / life;
        for (int i = 0, n = g.n(46); i < n; i++) { float a = g.r(i, 1) * TAU, k = out(cl(T / .9f)), d = (.4f + 1.5f * g.r(i, 2)) * k, y = .7f + g.rs(i, 3) * .6f + (.5f + g.r(i, 4)) * k * .9f; g.bill(Sp.SMOKE, cos(a) * d, y, sin(a) * d, .3f + .5f * k, .3f + .45f * k, i + T * .5f, neon(i), .85f * cl(T * 8) * (1 - p) * (1 - p)); }
        // Farbkleckse am Boden aus lauter Pixeln
        for (int i = 0; i < 9; i++) { float a = g.r(i, 5) * TAU, d = .35f + g.r(i, 6) * 1.35f, cx = cos(a) * d, cz = sin(a) * d, sz = 2 + g.r(i, 7) * 2; int m = (int) sz + 1; for (int x = -m; x <= m; x++) for (int z = -m; z <= m; z++) { float e = (float) Math.hypot(x, z) + g.rs(i * 100 + (x + 6) * 13 + z, 8) * .9f; if (e > sz * out(cl(T / .35f))) continue; g.flat(Sp.SOLID, Math.round(cx * 9) / 9f + x / 9f, .02f + i * .003f, Math.round(cz * 9) / 9f + z / 9f, .0565f, 0, mix(neon(i), 0, .18f * g.r(x * 7 + z + 90, 9)), cl((life - T) / .5f)); } }
        cubes(g, b, 1, 46, 2.8f, 5.2f, .06f, 1.7f); if (p < .25f) g.bill(Sp.GLOW, 0, 1, 0, 2.6f * out(p * 4), 0xFFFFFF, 1 - p * 4);
    }

    /** Mitte vom Portal hinter der Figur */
    static Vector3f gate(FxCanvas g) { return g.near(-.75f); }
    static void portal(FxCanvas g) {
        float op = back(g.seg(.1f, .6f)) * (1 - in(g.seg(2.45f, 2.75f))), f = cl(g.t / .1f); Vector3f c = gate(g), r = rh(g); if (op <= .01f) return; Quaternionf q = new Quaternionf().rotateY((float) Math.atan2(-r.z, r.x));
        for (int k = 0; k < 7; k++) { int n = 13 - k * 2; float s = .058f * op, turn = (int) ((g.t * (3 + k * 1.6f)) * 4) , b = (n - 1) / 2f; for (int i = 0; i < n * 4 - 4; i++) { int side = i / (n - 1), o = i % (n - 1); float x = side == 0 ? o - b : side == 1 ? b : side == 2 ? b - o : -b, y = side == 0 ? b : side == 1 ? b - o : side == 2 ? -b : o - b;
            if (k == 0 && (Math.abs(x) == b && Math.abs(y) == b)) continue; float glow = .55f + .45f * sin((i + turn) * .9f); int col = mix(mix(g.c1, g.c2, k / 6f), 0xFFFFFF, k == 0 ? .35f * glow : 0); x *= s * 2.05f; y *= s * 2.05f; float dz = -k * .03f; Vector3f v = g.near(1).mul(dz);
            if (k < 2) g.cube(c.x + r.x * x + v.x, 1.1f + y, c.z + r.z * x + v.z, s, s, s, q, mix(0, col, .55f + .45f * glow), f, true); else g.plane(Sp.SOLID, c.x + r.x * x + v.x, 1.1f + y, c.z + r.z * x + v.z, new Vector3f(r).mul(s), new Vector3f(0, -s, 0), mix(0x05030C, col, glow * (1 - k * .06f)), f); } }
        g.bill(Sp.GLOW, c.x, 1.1f, c.z, 1.6f * op, g.c1, .4f * f); g.flat(Sp.GLOW, 0, .03f, 0, 1.5f, 0, g.c2, .45f * f * op);
        for (int i = 0, n = g.n(60); i < n; i++) { float p = (g.r(i, 1) + g.t * .9f) % 1, a = g.r(i, 2) * TAU + p * 4, d = 1.5f * (1 - p), s = (.02f + .03f * g.r(i, 3)) * op * (1 - p * .6f); g.cube(c.x + r.x * cos(a) * d + (1 - p) * -c.x * 1.2f, 1.1f + sin(a) * d * .8f, c.z + r.z * cos(a) * d + (1 - p) * -c.z * 1.2f, s, s, s, rot(p * 6, i, 0), g.col(g.r(i, 4)), cl(p * 5), true); }
        float e = g.seg(2.7f, 3); if (e > 0 && e < 1) { g.bill(Sp.GLOW, c.x, 1.1f, c.z, 1.6f * out(e), 0xFFFFFF, 1 - e); g.bill(Sp.RING, c.x, 1.1f, c.z, 1.5f * out(e), g.c1, 1 - e); }
    }

    static void deleted(FxCanvas g) {
        float q = g.seg(.45f, 2.35f), f = g.fade(.15f, .35f), y = 1.95f * (1 - q); int fr = (int) (g.t * 14); int col = mix(g.c1, g.c2, q); Vector3f v = g.front(.6f), vb = g.front(.72f), r = g.right;
        if (q > 0 && q < 1) { for (int i = 0; i < 4; i++) { float a = i * 1.5708f + .785f, b = a + 1.5708f; g.laser(cos(a) * .85f, y, sin(a) * .85f, cos(b) * .85f, y, sin(b) * .85f, .035f, col, 1); } g.flat(Sp.GLOW, 0, y, 0, .95f, 0, col, .7f); }
        for (int i = 0, n = g.n(90); i < n; i++) { float t0 = .5f + g.r(i, 1) * 1.8f, k = (g.t - t0) / .8f; if (k < 0 || k > 1) continue; float x = ((int) (g.r(i, 2) * 8) - 3.5f) * .125f, z = ((int) (g.r(i, 3) * 4) - 1.5f) * .125f, s = .035f * (1 - k * .5f); g.cube(x, 1.95f * (1 - (t0 - .45f) / 1.9f) + k * k * 3, z, s, s * (1 + k * 2.4f), s, new Quaternionf(), mix(g.c1, g.c2, (t0 - .5f) / 1.8f), 1 - k * k, true); }
        // Fortschrittsbalken
        float bx = 0, by = 2.55f, w = .062f; int full = (int) (q * 14.99f); boolean end = q >= 1; g.bill(Sp.SOLID, v.x, by, v.z, 15.8f * w, .115f, 0, 0x0C0A14, f * .85f);
        for (int i = 0; i < 15; i++) { float x = (i - 7) * w * 2.05f + bx; if (i < full || end) g.bill(Sp.SOLID, vb.x + r.x * x, by, vb.z + r.z * x, w * .82f, .078f, 0, mix(g.c1, g.c2, i / 14f), f * (end && fr % 4 < 2 ? .5f : 1)); }
        text(g, end ? "DELETED" : "DELETE " + Math.round(q * 100) + "%", v.x, by + .32f, v.z, .036f, end ? g.c2 : 0xFFFFFF, f);
        for (int i = 0; i < 20; i++) { float a = i / 20f * TAU; g.flat(Sp.SOLID, cos(a) * 1.05f, .03f, sin(a) * 1.05f, .05f, a, i < q * 20 ? col : 0x2A2838, f); }
        float e = g.seg(2.35f, 2.75f); if (e > 0 && e < 1) g.flat(Sp.SHOCK, 0, .05f, 0, 2.4f * out(e), 0, g.c2, 1 - e);
    }

    private static final int[] CUBE = {0xFF2D3D, 0xFF8A1F, 0xFFFFFF, 0xFFE02D, 0x2BD95A, 0x2F6BFF};
    /** Drehungen vom Würfel: Achse, Ebene, Beginn */
    private static final float[][] TURN = {{1, 1, .75f}, {0, -1, 1.05f}, {2, 1, 1.35f}, {1, -1, 1.65f}, {0, 1, 1.95f}};
    static void magicCube(FxCanvas g) {
        float close = g.seg(0, .6f), shr = in(g.seg(2.3f, 2.65f)), pop = g.t - 2.65f, S = .37f * (1 - shr * .85f), hy = 1.12f + shr * .25f; Quaternionf all = rot(.35f * g.seg(.6f, 1), .55f + g.t * .5f + shr * 6, 0);
        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
            if (x == 0 && y == 0 && z == 0) continue; int id = (x + 1) * 9 + (y + 1) * 3 + z + 1; Vector3f p = new Vector3f(x, y, z); Quaternionf q = new Quaternionf();
            for (float[] m : TURN) { float k = cl((g.t - m[2]) / .26f); if (k <= 0) break; k = k * k * (3 - 2 * k); int ax = (int) m[0]; if (Math.round(p.get(ax)) != (int) m[1]) continue; Quaternionf d = new Quaternionf().rotateAxis(k * 1.5708f, ax == 0 ? 1 : 0, ax == 1 ? 1 : 0, ax == 2 ? 1 : 0); d.transform(p); q = d.mul(q); }
            float in = out(cl(close * 1.6f - g.r(id, 1) * .6f)); Vector3f c = all.transform(new Vector3f(p).mul(S * 2 * (1 + (1 - in) * 2.4f))); Quaternionf o = new Quaternionf(all).mul(q); float s = S * .97f; c.y += hy;
            if (pop > 0) { float k = out(cl(pop / .8f)); c = new Vector3f(x, y * .8f + .3f, z).mul(1.3f * k); c.y += hy - 3.4f * pop * pop; s = .085f * cl((.95f - pop) * 3); if (c.y < s) c.y = s; o.rotateXYZ(pop * 7 * g.rs(id, 2), pop * 6, 0); if (s <= 0) continue; }
            if (c.y < s * .4f && pop <= 0) c.y = Math.max(c.y, 0); float a = cl(in * 3); g.cube(c.x, c.y, c.z, s, s, s, o, 0x16141E, a, true);
            for (int k = 0; k < 6; k++) { int ax = k / 2, sg = k % 2 == 0 ? 1 : -1; if ((ax == 0 ? x : ax == 1 ? y : z) != sg) continue; Vector3f n = o.transform(new Vector3f(ax == 0 ? sg : 0, ax == 1 ? sg : 0, ax == 2 ? sg : 0)); Vector3f look = g.ortho ? new Vector3f(g.right).cross(g.up) : new Vector3f(g.cam).sub(c); if (n.dot(look) < 0) continue;
                Vector3f u = o.transform(new Vector3f(ax == 0 ? 0 : 1, ax == 0 ? 1 : 0, 0)).mul(s * .84f), v = o.transform(new Vector3f(0, ax == 2 ? 1 : 0, ax == 2 ? 0 : 1)).mul(s * .84f); int col = CUBE[(int) (g.r(id * 7 + k, 3) * 5.99f)]; g.plane(Sp.SOLID, c.x + n.x * s * 1.02f, c.y + n.y * s * 1.02f, c.z + n.z * s * 1.02f, u, v, mix(0, col, .72f + .28f * cl(n.y * .6f + .5f)), a); } }
        if (pop > 0) { float e = cl(pop / .45f); g.bill(Sp.GLOW, 0, hy, 0, 2.2f * out(e), 0xFFFFFF, 1 - e); g.flat(Sp.SHOCK, 0, .05f, 0, 2.6f * out(e), 0, g.c1, 1 - e); cubes(g, 2.65f, hy, 40, 2, 3.8f, .05f, .95f); }
        g.flat(Sp.GLOW, 0, .02f, 0, 1.7f, 0, rainbow(g.t * .3f), .4f * g.fade(.2f, .4f));
    }

    /** Vorderkante vom Pixel-Fresser (entlang „rechts“) */
    static float bite(float t) { return -2.6f + 5.4f * cl((t - .15f) / 2.5f); }
    static void eater(FxCanvas g) {
        Vector3f r = rh(g), n = g.near(.12f); float x = bite(g.t), f = g.fade(.1f, .3f), px = .1f, y = 1.02f; int fr = (int) (g.t * 9) % 4; float mouth = fr == 0 ? .05f : fr == 2 ? .95f : .5f;
        StringBuilder m = new StringBuilder(); for (int j = 0; j < 19; j++) for (int i = 0; i < 19; i++) { float dx = i - 9, dy = 9 - j, d = (float) Math.hypot(dx, dy); boolean in = d <= 9.4f && !(dx > -1 && Math.abs(Math.atan2(dy, dx)) < mouth * .85f); boolean eye = Math.abs(dx - 1) <= 1 && Math.abs(dy - 5) <= 1; m.append(!in ? '0' : eye ? '4' : d > 8.4f || dy < -5 ? '2' : '1'); }
        art(g, m.toString(), 19, r.x * x + n.x, y, r.z * x + n.z, px, 0xFFE02D, 0xF2A81A, f); g.bill(Sp.GLOW, r.x * x, y, r.z * x, 1.5f, 0xFFD23D, f * .3f);
        for (int i = 0; i < 9; i++) { float p = -2.1f + i * .55f; if (p < x + .3f) continue; float s = i == 8 ? .13f + .02f * sin(g.t * 9) : .055f; g.bill(Sp.SOLID, r.x * p + n.x, y - .05f, r.z * p + n.z, s, s, 0, 0xFFE9C2, f * cl((2.6f - p) * 3)); }
        int[] c = {0xFF3D4F, 0xFF9AD5, 0x35E0FF, 0xFFA63D}; for (int i = 0; i < 4; i++) { float p = x - 1.75f - i * .85f; art(g, GHOSTY, 10, r.x * p + n.x, .62f + Math.abs(sin(g.t * 8 + i)) * .07f, r.z * p + n.z, .068f, c[i], 0, f * cl((p + 3.4f) * 2)); }
        float hit = (g.t - .95f) / 1; for (int i = 0, k = g.n(50); i < k; i++) { float T = g.t - (1.1f + g.r(i, 1) * .45f); if (T < 0 || T > .8f) continue; float s = .045f * (1 - T / .8f), z = g.rs(i, 2) * .3f - T * (.4f + g.r(i, 3)), h = .3f + g.r(i, 4) * 1.4f + 1.5f * T - 4.4f * T * T; g.cube(r.x * z + n.x + g.rs(i, 5) * T, Math.max(s, h), r.z * z + n.z + g.rs(i, 6) * T, s, s, s, rot(T * 6, i, 0), neon(i), 1, true); }
        if (hit > .35f && hit < 1.5f) text(g, "+200", n.x * 3, 2.35f + hit * .25f, n.z * 3, .05f, 0x35E0FF, f * cl((1.5f - hit) * 4));
    }

    static void prism(FxCanvas g) {
        Vector3f r = rh(g); float q = g.seg(.1f, .35f), s = out(g.seg(.35f, 1.3f)), f = g.fade(.08f, .5f), y = 1.05f;
        if (q > 0) { float x0 = -4, x1 = -4 + 3.95f * q; g.laser(r.x * x0, y, r.z * x0, r.x * x1, y, r.z * x1, .09f, 0xFFFFFF, f); }
        for (int i = 0; i < 7; i++) { float k = cl(s * 1.4f - i * .05f); if (k <= 0) break; float up = (3 - i) * .42f, x = .1f + 3.6f * k; int c = rainbow(i / 7.6f); g.beam(Sp.SOLID, 0, y, 0, r.x * x, y + up * k * 1.15f, r.z * x, .055f, c, f * .85f); g.beam(0, y, 0, r.x * x, y + up * k * 1.15f, r.z * x, .2f, c, f * .55f); g.flat(Sp.GLOW, r.x * (i - 3) * .5f, .03f + i * .002f, r.z * (i - 3) * .5f, .8f * s, 0, c, f * .45f); }
        float w = .72f * back(cl(g.t / .3f)), tw = g.t * .5f; Vector3f[] a = new Vector3f[3]; for (int i = 0; i < 3; i++) { float v = 1.5708f + i * 2.0944f; a[i] = new Vector3f(g.right).mul(cos(v) * w).add(new Vector3f(g.up).mul(sin(v) * w)).add(0, y - .05f, 0).add(g.front(.55f)); }
        for (int i = 0; i < 3; i++) { Vector3f p = a[i], z = a[(i + 1) % 3]; g.laser(p.x, p.y, p.z, z.x, z.y, z.z, .05f, mix(0xBFE8FF, rainbow(tw + i / 3f), .35f), f); g.bill(Sp.SPARK, p.x, p.y, p.z, .22f, .22f, g.t * 2 + i, 0xFFFFFF, f); }
        for (int i = 0, n = g.n(60); i < n; i++) { float t0 = .5f + g.r(i, 1) * 1.6f, k = (g.t - t0) / .9f; if (k < 0 || k > 1) continue; int c = i % 7; float x = (c - 3) * .5f * s + g.rs(i, 2) * .15f, z = .035f * (1 - k); g.cube(r.x * x, .2f + g.r(i, 3) * 1.6f + k * .8f, r.z * x + g.rs(i, 4) * .2f, z, z, z, rot(k * 5, i, 0), rainbow(c / 7.6f), 1, true); }
    }

    static void synth(FxCanvas g) {
        Vector3f r = rh(g), c = g.near(-1.5f), toMe = g.near(1); float f = g.fade(.3f, .5f), up = out(g.seg(.05f, .7f)), rad = 1.35f, cy = .15f + .95f * up; if (toMe.lengthSquared() < .01f) toMe.set(0, 0, 1);
        // Sonne aus Pixel-Zeilen, unten mit Lücken
        for (int j = 0; j < 18; j++) { float v = 1 - (j + .5f) / 9f, h = cy + v * rad; if (h < .02f) continue; int gap = j < 8 ? 0 : (j - 7); if (gap > 0 && (j * 7 + (int) (g.t * 5)) % 7 < Math.min(3, gap / 2)) continue; float w = Math.round((float) Math.sqrt(1 - v * v) * 12) / 12f * rad, hh = rad / 18 * (gap > 0 ? .72f : 1.02f); g.plane(Sp.SOLID, c.x, h, c.z, new Vector3f(r).mul(w), new Vector3f(0, -hh, 0), mix(0xFFE14D, 0xFF2D95, j / 15f), f * up); }
        g.bill(Sp.GLOW, c.x * 1.05f, cy, c.z * 1.05f, 2.1f * up, 0xFF4FA8, f * .45f);
        // Neon-Gitter läuft auf den Betrachter zu
        for (int i = -6; i <= 6; i++) { float x = i * .36f; g.beam(r.x * x - toMe.x * 1.5f, .03f, r.z * x - toMe.z * 1.5f, r.x * x * 1.15f + toMe.x * 1.7f, .03f, r.z * x * 1.15f + toMe.z * 1.7f, .022f, g.c2, f * up * (1 - Math.abs(i) / 8f)); }
        for (int i = 0; i < 9; i++) { float z = ((i + g.t * 2.2f) % 9) / 9f; float d = -1.5f + z * 3.2f; g.beam(-r.x * 2.2f + toMe.x * d, .03f, -r.z * 2.2f + toMe.z * d, r.x * 2.2f + toMe.x * d, .03f, r.z * 2.2f + toMe.z * d, .022f, g.c1, f * up * sin(z * 3.14f)); }
        g.flat(Sp.GLOW, 0, .02f, 0, 2.2f, 0, g.c1, f * .4f);
        for (int i = 0, n = g.n(26); i < n; i++) { float a = g.r(i, 1) * 3.14f, d = 1.7f + g.r(i, 2) * .8f; float tw = .5f + .5f * sin(g.t * 5 + i * 2); g.bill(Sp.SOLID, c.x + r.x * cos(a) * d, .5f + sin(a) * d * .9f, c.z + r.z * cos(a) * d, .018f + .012f * tw, .018f + .012f * tw, 0, i % 3 == 0 ? g.c2 : 0xFFFFFF, f * up * tw); }
        for (int i = 0, n = g.n(60); i < n; i++) { float t0 = 1.3f + g.r(i, 3) * 1.4f, k = (g.t - t0) / .9f; if (k < 0 || k > 1) continue; float s = .04f * (1 - k), h = 1.9f * (g.t - 1.2f) / 1.6f; g.cube(g.rs(i, 4) * .35f + r.x * k * g.rs(i, 5), cl(h / 1.9f) * 1.9f * .9f + k * 1.1f, g.rs(i, 6) * .2f, s, s, s, rot(k * 4, i, 0), mix(g.c1, g.c2, g.r(i, 7)), 1, true); }
    }
}
