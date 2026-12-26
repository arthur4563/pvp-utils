package dev.pvputils.cos;

import dev.pvputils.cos.Cos.Kind;
import net.minecraft.util.Identifier;
import org.joml.Vector3f;

import static dev.pvputils.cos.Cos.*;

/**
 * Flügel in hoher Auflösung. Federflügel bestehen aus einzelnen gebogenen Federn in drei Lagen, die dem Schlag nacheinander folgen,
 * Hautflügel aus gespanntem Stoff zwischen runden Fingerknochen. Bilder: tools/cos/feathers.py.
 */
final class CosWings {
    private CosWings() {}
    private static final Identifier TEX = Identifier.of("pvputils", "textures/cos/wings.png"), GLOW = Identifier.of("pvputils", "textures/cos/wings_g.png");
    /** Wo das Leucht-Bild überhaupt leuchtet, in Feldern von 8x8 Pixeln: der Rest braucht keine zweite Schicht. */
    private static boolean[] shine;
    private static boolean shines(float u0, float v0, float u1, float v1) {
        if (shine == null) {
            shine = new boolean[128 * 128];
            try (var in = CosWings.class.getResourceAsStream("/assets/pvputils/textures/cos/wings_g.png"); var img = net.minecraft.client.texture.NativeImage.read(in)) { for (int y = 0; y < Math.min(1024, img.getHeight()); y++) for (int x = 0; x < Math.min(1024, img.getWidth()); x++) { int c = img.getColorArgb(x, y); if (c >>> 24 > 8 && (c & 0xFFFFFF) != 0) shine[(y >> 3) * 128 + (x >> 3)] = true; } }
            catch (Exception e) { java.util.Arrays.fill(shine, true); }
        }
        int x0 = (int) (Math.min(u0, u1) * 1024) >> 3, x1 = Math.min(127, (int) (Math.max(u0, u1) * 1024 - .01f) >> 3), y0 = (int) (Math.min(v0, v1) * 1024) >> 3, y1 = Math.min(127, (int) (Math.max(v0, v1) * 1024 - .01f) >> 3);
        for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) if (shine[y * 128 + x]) return true; return false;
    }
    /** Gliedmaßen eines Flügels in der Ebene: Schulter, Ellbogen, Handgelenk, Spitze; Winkel in Grad */
    private static final class Arm { final Vector3f[] p = new Vector3f[4]; final double[] a = new double[3]; }
    private static double mix(double air, double ground, float f) { return ground + (air - ground) * f; }
    private static Vector3f dir(double deg) { return new Vector3f(cos(Math.toRadians(deg)), sin(Math.toRadians(deg)), 0); }

    /** Haltung zum Zeitpunkt: am Boden angelegt und leicht atmend, in der Luft weit offen mit kräftigem Schlag. */
    private static Arm arm(Cos g, float size, double lag, double lift) {
        double t = g.t * 1.25 + g.air * 1.9 + g.run * .5 - lag; float s = sin(t), l = sin(t - .7), e = sin(t - 1.35), f = g.fly, k = 1 + g.walk * .6f; Arm r = new Arm();
        r.a[0] = mix(24 + s * 17, 47 + s * 3.5 * k, f) + lift; r.a[1] = r.a[0] + mix(-6 + l * 13, 12 + l * 3 * k, f); r.a[2] = r.a[1] + mix(-14 + e * 17, -62 + e * 4 * k, f);
        float[] len = {7.6f * size, 9.2f * size, 6.6f * size}; r.p[0] = new Vector3f(1.5f, 0, 0); for (int i = 0; i < 3; i++) r.p[i + 1] = new Vector3f(dir(r.a[i])).mul(len[i]).add(r.p[i]);
        return r;
    }
    private static float yaw(Cos g, double lag) { double t = g.t * 1.25 + g.air * 1.9 + g.run * .5 - lag; return (float) mix(8 + sin(t - .3) * 7, 30 + sin(t) * 6 + g.walk * 6 + g.swing * .12, g.fly); }

    // ------------------------------------------------------------ Federn

    /** Eine Feder: Ansatz o, Richtung in der Flügel-Ebene, Länge, Breite; bend = Biegung in der Ebene, curl = Spitze nach hinten, tilt = Schräge wie Dachziegel. */
    private static void feather(Cos g, Identifier tex, Identifier glow, int cell, Vector3f o, double deg, float len, float w, double bend, float curl, float tilt, int n, boolean lit) {
        if (g.far || g.card) n = n > 3 ? g.card ? 3 : 2 : 1; else if (g.mid) n = n > 3 ? 3 : 1;
        float X = cell % 21 * 48f / 1024, Y = cell / 21 * 192f / 1024, du = 48f / 1024, dv = 192f / 1024; Vector3f c = new Vector3f(o), a0 = null, b0 = null, face = g.m.transformDirection(new Vector3f(0, .25f, curl == 0 ? 1 : -Math.signum(tilt)));
        for (int i = 0; i <= n; i++) {
            float v = i / (float) n; double q = Math.toRadians(deg + bend * v); float dx = cos(q), dy = sin(q);
            Vector3f z = new Vector3f(0, 0, -curl * v * v), a = new Vector3f(c).add(z).add(dy * w / 2, -dx * w / 2, tilt * w / 2), b = new Vector3f(c).add(z).add(-dy * w / 2, dx * w / 2, -tilt * w / 2);
            g.m.transformPosition(a); g.m.transformPosition(b);
            if (i > 0) { float v0 = Y + dv * (i - 1) / n, v1 = Y + dv * i / n; g.quad(tex, Kind.LIT, b0, a0, b, a, X, v0, X + du, v1, face); if (lit && shines(X, v0, X + du, v1)) g.quad(glow, Kind.SHINE, b0, a0, b, a, X, v0, X + du, v1, face); }
            a0 = a; b0 = b; c.add(dx * len / n, dy * len / n, 0);
        }
    }
    private static Vector3f on(Arm r, int bone, double f) { return new Vector3f(r.p[bone]).lerp(r.p[bone + 1], (float) f); }

    /** Ein Flügelpaar. kind = Sorte in feathers.py, lift = Drehung nach oben (für mehrere Paare), lit = leuchtet */
    static void pair(Cos g, int kind, float size, double lag, double lift, double y, boolean lit) {
        Identifier tex = g.dyed(TEX), glow = g.dyed(GLOW); Arm r = arm(g, size, lag, lift); float f = g.fly, t = g.t; int c = kind * 3;
        for (int s = -1; s <= 1; s += 2) {
            g.push().move(0, y, -2.5).scale(s, 1, 1).ry(yaw(g, lag));
            double hand = r.a[2], fore = r.a[1], up = r.a[0];
            // Schwungfedern: von innen nach außen, jede liegt etwas über der nächsten
            for (int i = 0; i < 4; i++) { double q = i / 3.; feather(g, tex, glow, c + 1, on(r, 0, .25 + q * .7).add(0, 0, .02f * i), up - 122 + q * 20 + sin(t * 1.3 - i) * 1.2, (8.5f + (float) q * 2.6f) * size, 3.1f * size, 6, .8f, .16f, 4, lit); }
            for (int i = 0; i < 10; i++) { double q = i / 9.; feather(g, tex, glow, c + 1, on(r, 1, .02 + q * .94).add(0, 0, .1f + .03f * i), fore - 106 + q * 22 + sin(t * 1.3 - 1 - i * .3) * 1.3, (11.6f + (float) q * 2.6f) * size, 2.9f * size, 4, 1.1f + f * .4f, .16f, 4, lit); }
            for (int i = 0; i < 10; i++) { double q = i / 9., fan = mix(74, 58, f); feather(g, tex, glow, c, on(r, 2, .04 + q * .94).add(0, 0, .42f + .035f * i), hand - fan * (1 - q) - 3 + sin(t * 1.3 - 2 - i * .28) * (1.4 + f * 1.6), (14.8f + 4.6f * sin(.5 + q * 2.1)) * size, 2.7f * size, 9 - q * 15, (1.7f + (float) q * 1.3f) * (1 + f * .5f), .17f, 5, lit); }
            // Deckfedern hinten und vorne, dann die kleinen am Knochen
            for (int d = -1; d <= 1; d += g.card ? 4 : 2) for (int row = 0; row < (g.far ? 1 : g.card ? 2 : 3); row++) {
                float z = d * (.32f + row * .24f) + .15f, ln = (6.6f - row * 1.75f) * size, wd = (2.7f - row * .35f) * size; int na = 4 + row, nb = 8 + row, nc = 7 + row; int cell = c + 2;
                for (int i = 0; i < na; i++) { double q = (i + (row % 2) * .5) / na; feather(g, tex, glow, cell, on(r, 0, .06 + q * .92).add(0, 0, z), up - 120 + q * 20 + row * 9, ln * .86f, wd, 5, .3f, d * -.12f, 2, lit); }
                for (int i = 0; i < nb; i++) { double q = (i + (row % 2) * .5) / nb; feather(g, tex, glow, cell, on(r, 1, q).add(0, 0, z), fore - 104 + q * 22 + row * 10, ln, wd, 5, .4f, d * -.12f, 2, lit); }
                for (int i = 0; i < nc; i++) { double q = (i + (row % 2) * .5) / nc; feather(g, tex, glow, cell, on(r, 2, q).add(0, 0, z), hand - 68 * (1 - q) - 4 + row * 7, ln * (1 - .12f * row), wd, 3, .5f, d * -.12f, 2, lit); }
            }
            // Vorderkante: kurze Federn längs über dem Knochen
            for (int b = 0; b < 3; b++) for (int d = -1; d <= 1; d += g.far || g.card ? 4 : 2) for (int i = 0; i < 4; i++) feather(g, tex, glow, c + 2, on(r, b, i / 4. - .06).add(dir(r.a[b] + 90).mul(.25f * size)).add(0, 0, d * .62f + .15f), r.a[b] - 15, 4 * size, 1.9f * size, -8, .1f, d * -.1f, 2, lit);
            g.pop();
        }
    }

    // ------------------------------------------------------------ Flughaut

    private static Vector3f tip(Vector3f o, double deg, float len, double bend, float r, float back) { double q = Math.toRadians(deg + bend * r * .5); return new Vector3f(o).add(cos(q) * len * r, sin(q) * len * r, -back * r * r); }
    /** Runder Knochen entlang von Punkten, wird zur Spitze dünner. */
    private static void bone(Cos g, Identifier tex, int kind, Vector3f[] p, float w0, float w1) {
        Vector3f[][] ring = new Vector3f[p.length][7]; Vector3f[] mid = new Vector3f[p.length];
        for (int i = 0; i < p.length; i++) { Vector3f d = new Vector3f(p[Math.min(p.length - 1, i + 1)]).sub(p[Math.max(0, i - 1)]).normalize(), a = new Vector3f(d).cross(0, 0, 1).normalize(), b = new Vector3f(d).cross(a).normalize(); float w = w0 + (w1 - w0) * i / (p.length - 1); for (int k = 0; k <= 6; k++) { double q = k * Math.PI / 3; ring[i][k] = g.m.transformPosition(new Vector3f(p[i]).add(new Vector3f(a).mul(cos(q) * w)).add(new Vector3f(b).mul(sin(q) * w))); } mid[i] = g.m.transformPosition(new Vector3f(p[i])); }
        float X = kind * 32f / 1024, Y = 640f / 1024;
        for (int i = 0; i + 1 < p.length; i++) for (int k = 0; k < 6; k++) { float v0 = Y + .25f * i / (p.length - 1), v1 = Y + .25f * (i + 1) / (p.length - 1), u0 = X + (k + .1f) / 6 / 32, u1 = X + (k + .9f) / 6 / 32; g.quad(tex, Kind.LIT, ring[i][k], ring[i][k + 1], ring[i + 1][k], ring[i + 1][k + 1], u0, v0, u1, v1, new Vector3f(ring[i][k]).add(ring[i][k + 1]).mul(.5f).sub(mid[i])); }
    }
    interface Skin { Vector3f at(float t, float r); }
    private static void skin(Cos g, Identifier tex, Identifier glow, int kind, int nt, int nr, boolean flip, Skin f) {
        Vector3f[][] p = new Vector3f[nt + 1][nr + 1]; for (int i = 0; i <= nt; i++) for (int j = 0; j <= nr; j++) p[i][j] = g.m.transformPosition(f.at(i / (float) nt, .02f + .98f * j / nr));
        float X = kind * .25f, Y = .375f, e = 1 / 1024f; Vector3f out = g.m.transformDirection(new Vector3f(0, .2f, -1));
        for (int i = 0; i < nt; i++) for (int j = 0; j < nr; j++) { float a = flip ? 1 - i / (float) nt : i / (float) nt, b = flip ? 1 - (i + 1) / (float) nt : (i + 1) / (float) nt, u0 = X + e + a * (.25f - 2 * e), u1 = X + e + b * (.25f - 2 * e), v0 = Y + e + (.25f - 2 * e) * j / nr, v1 = Y + e + (.25f - 2 * e) * (j + 1) / nr; g.quad(tex, Kind.LIT, p[i][j], p[i + 1][j], p[i][j + 1], p[i + 1][j + 1], u0, v0, u1, v1, out); if (shines(u0, v0, u1, v1)) g.quad(glow, Kind.SHINE, p[i][j], p[i + 1][j], p[i][j + 1], p[i + 1][j + 1], u0, v0, u1, v1, out); }
    }
    /** Drachenflügel: kind = Sorte (0 rot, 1 Dämon, 2 Leere, 3 Jade) */
    static void dragon(Cos g, int kind, float size) {
        Identifier tex = g.dyed(TEX), glow = g.dyed(GLOW); Arm r = arm(g, size, 0, 0); float f = g.fly, t = g.t; double fold = mix(1, .84, f), h = r.a[1];
        double[] an = {h - 4 * fold, h - 36 * fold, h - 70 * fold, h - 103 * fold}; float[] len = {20.5f * size, 20 * size, 17.5f * size, 14 * size}; Vector3f w = r.p[2]; float bag = 1.7f + sin(g.t * 1.25 + g.air * 1.9 - .5) * (.5f + f * 1.6f);
        for (int s = -1; s <= 1; s += 2) {
            g.push().move(0, 20, -2.7).scale(s, 1, 1).ry(yaw(g, 0));
            for (int i = 0; i < 4; i++) { an[i] += 0; int k = i; double wob = sin(t * 1.3 - i * .5) * 1.5; Vector3f[] p = new Vector3f[8]; for (int j = 0; j < 8; j++) p[j] = tip(w, an[k] + wob, len[k] * 1.07f, -26, j / 7f, 1.5f); bone(g, tex, kind, p, .62f * size, .16f * size); }
            for (int i = 0; i < 3; i++) { int k = i; double a0 = an[i] + sin(t * 1.3 - i * .5) * 1.5, a1 = an[i + 1] + sin(t * 1.3 - (i + 1) * .5) * 1.5; skin(g, tex, glow, kind, 6, 7, i % 2 == 1, (q, d) -> { float edge = 1 - .24f * sin(q * Math.PI) * d, l = len[k] + (len[k + 1] - len[k]) * q; Vector3f p = tip(w, a0 + (a1 - a0) * q, l, -26, d * edge, 1.5f); p.z -= sin(q * Math.PI) * d * bag; return p; }); }
            // letzte Haut: vom kürzesten Finger zurück zum Körper, oben am Arm entlang
            double al = an[3] + sin(t * 1.3 - 1.5) * 1.5; Vector3f hip = new Vector3f(1.2f, -9.5f * size, .4f); skin(g, tex, glow, kind, 8, 6, true, (q, d) -> { Vector3f top = q < .55f ? new Vector3f(w).lerp(r.p[1], q / .55f) : new Vector3f(r.p[1]).lerp(r.p[0], (q - .55f) / .45f), low = new Vector3f(tip(w, al, len[3], -26, 1, 1.5f)).lerp(hip, q).add(0, sin(q * Math.PI) * 3.6f * size, 0), p = top.lerp(low, d); p.z -= sin(q * Math.PI) * sin(d * 2.2) * bag * .8f; return p; });
            Vector3f[] a = new Vector3f[9]; for (int j = 0; j < 5; j++) a[j] = on(r, 0, j / 4.); for (int j = 1; j < 5; j++) a[4 + j] = on(r, 1, j / 4.); bone(g, tex, kind, a, 1.25f * size, .8f * size);
            // Kralle am Handgelenk, Dornen am Arm
            claw(g, tex, kind, w, h + 74, 3.4f * size, .5f * size); for (int j = 0; j < 4; j++) claw(g, tex, kind, on(r, j / 2, .3 + (j % 2) * .45).add(dir(r.a[j / 2] + 90).mul(.8f * size)), r.a[j / 2] + 118, 1.5f * size, .32f * size);
            g.pop();
        }
    }
    private static void claw(Cos g, Identifier tex, int kind, Vector3f o, double deg, float len, float w) {
        Vector3f[] p = new Vector3f[5]; for (int i = 0; i < 5; i++) p[i] = tip(o, deg, len, 70, i / 4f, .6f); float X = kind * 32f / 1024; Vector3f[] q = new Vector3f[5];
        // nur das helle Ende vom Knochenbild
        for (int i = 0; i + 1 < 5; i++) for (int k = 0; k < 4; k++) { double a0 = k * Math.PI / 2, a1 = a0 + Math.PI / 2; float w0 = w * (1 - i / 4f), w1 = w * (1 - (i + 1) / 4f); Vector3f n = dir(deg + 90), m = g.m.transformPosition(new Vector3f(p[i])); java.util.function.BiFunction<Vector3f, double[], Vector3f> at = (c, z) -> g.m.transformPosition(new Vector3f(c).add(new Vector3f(n).mul((float) (Math.cos(z[0]) * z[1]))).add(0, 0, (float) (Math.sin(z[0]) * z[1]))); Vector3f A = at.apply(p[i], new double[]{a0, w0}), B = at.apply(p[i], new double[]{a1, w0}); g.quad(tex, Kind.LIT, A, B, at.apply(p[i + 1], new double[]{a0, w1}), at.apply(p[i + 1], new double[]{a1, w1}), X + .004f, .863f + i * .002f, X + .025f, .866f + i * .002f, new Vector3f(A).add(B).mul(.5f).sub(m)); }
    }
}
