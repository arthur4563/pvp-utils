package dev.pvputils.cos;

import dev.pvputils.fx.FxCanvas.Sp;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Baukasten für Cosmetics. Alles besteht aus Quadern und Bildern; heraus kommt eine Liste von Flächen,
 * die am Spieler, in der Hand, in der Welt oder als Vorschau im Menü gezeichnet wird.
 * Maße in Skin-Pixeln: (0,0,0) = zwischen den Füßen, y nach oben, z nach vorne, Kopf von y 24 bis 32.
 */
public final class Cos {
    public static final Identifier MAT = Identifier.of("pvputils", "textures/cos/cos.png"), ART = Identifier.of("pvputils", "textures/cos/cosart.png"), FX = Identifier.of("pvputils", "textures/fx/atlas.png");
    /** Materialien (Felder in cos.png) */
    public static final int FLAT = 0, CLOTH = 1, METAL = 2, WOOD = 3, FUR = 4, STRAW = 5, SCALE = 6, CRYSTAL = 7, LEATHER = 8, PLATE = 9, FADE = 10, RIB = 11;
    /** LIT = normal beleuchtet, BRIGHT = leuchtet immer, GLOW = durchsichtiger Schein */
    public enum Kind { LIT, BRIGHT, GLOW }
    /** Fläche: Ecke o, Achsen u (nach rechts) und v (nach unten), n = Richtung nach außen */
    public record Q(Identifier tex, Kind kind, Vector3f o, Vector3f u, Vector3f v, Vector3f n, float u0, float v0, float u1, float v1, int argb, boolean two) {}
    /** Skin für Kumpel-Figuren */
    public record Who(Identifier skin, boolean slim) {}

    public final List<Q> out = new ArrayList<>();
    /** Zeit in Sekunden; p = Fortschritt 0..1 (Spuren), i = Nummer vom Teilchen, walk = Lauf-Tempo 0..1, len = Länge vom Spur-Stück */
    public float t, p, walk, len;
    public int i;
    public boolean flying;
    public Who who;
    /** Richtung zum Betrachter, für Bilder, die sich mitdrehen */
    public final Vector3f right = new Vector3f(1, 0, 0), up = new Vector3f(0, 1, 0);
    /** 0 = Original, 1 = eigene Farbe, 2 = Regenbogen */
    int mode, own;
    private final Deque<Matrix4f> stack = new ArrayDeque<>();
    public Matrix4f m = new Matrix4f();
    private float alpha = 1;

    // ------------------------------------------------------------ Lage

    public Cos push() { stack.push(new Matrix4f(m)); return this; }
    public Cos pop() { m = stack.pop(); return this; }
    public Cos move(double x, double y, double z) { m.translate((float) x, (float) y, (float) z); return this; }
    public Cos rx(double d) { m.rotateX((float) Math.toRadians(d)); return this; }
    public Cos ry(double d) { m.rotateY((float) Math.toRadians(d)); return this; }
    public Cos rz(double d) { m.rotateZ((float) Math.toRadians(d)); return this; }
    public Cos scale(double s) { m.scale((float) s); return this; }
    public Cos scale(double x, double y, double z) { m.scale((float) x, (float) y, (float) z); return this; }
    public Cos alpha(double a) { alpha = (float) a; return this; }

    // ------------------------------------------------------------ Rechnen

    public static float sin(double v) { return (float) Math.sin(v); }
    public static float cos(double v) { return (float) Math.cos(v); }
    public static float cl(double v) { return (float) Math.max(0, Math.min(1, v)); }
    /** Fester Zufallswert 0..1 */
    public static float r(int i, int k) { int h = (i + 1) * 19349663 ^ (k + 1) * 83492791; h ^= h >>> 13; h *= 0x5bd1e995; h ^= h >>> 15; h *= 0x27d4eb2d; h ^= h >>> 14; return (h & 0xFFFFFF) / 16777216f; }
    public static int mix(int a, int b, double f) { int o = 0; for (int s = 16; s >= 0; s -= 8) o |= (int) Math.round((a >> s & 255) * (1 - f) + (b >> s & 255) * f) << s; return o; }
    public static int hsb(double h, double s, double b) { return java.awt.Color.HSBtoRGB((float) (h - Math.floor(h)), (float) s, (float) b) & 0xFFFFFF; }

    /** Farbe nach der Einstellung "Original / Eigene / Regenbogen". Graue Teile bleiben grau. */
    int tint(int rgb, boolean all) {
        if (mode == 0) return rgb;
        float[] c = java.awt.Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, null);
        if (!all && c[1] < .16f) return rgb;
        if (mode == 2) return hsb(t * .16 + (all ? 0 : c[0] * .25), Math.max(.6, c[1]), Math.max(.55, c[2]));
        float[] o = java.awt.Color.RGBtoHSB(own >> 16 & 255, own >> 8 & 255, own & 255, null);
        return hsb(o[0], all ? o[1] : o[1] * (.55 + .45 * c[1]), o[2] * (.35 + .65 * c[2]));
    }
    private int argb(int rgb) { return Math.round(255 * cl(alpha)) << 24 | rgb & 0xFFFFFF; }

    // ------------------------------------------------------------ Formen

    private void add(Identifier tex, Kind k, float ox, float oy, float oz, float ux, float uy, float uz, float vx, float vy, float vz, float u0, float v0, float u1, float v1, int argb, boolean two) {
        if ((argb >>> 24) < 4) return;
        Vector3f o = m.transformPosition(new Vector3f(ox, oy, oz)), u = m.transformDirection(new Vector3f(ux, uy, uz)), v = m.transformDirection(new Vector3f(vx, vy, vz)), n = new Vector3f(v).cross(u);
        if (n.lengthSquared() < 1e-12f) return;
        n.normalize();
        // gespiegelte Teile: Ecken tauschen, damit die Vorderseite vorne bleibt (sonst ist sie zu dunkel)
        if (m.determinant3x3() < 0) { o.add(u); u.negate(); n.negate(); float s = u0; u0 = u1; u1 = s; n = new Vector3f(v).cross(u).normalize(); }
        out.add(new Q(tex, k, o, u, v, n, u0, v0, u1, v1, argb, two));
    }

    /** Quader aus einem Material: Ecke (x,y,z), Größe w,h,d. */
    public Cos box(int mat, double x, double y, double z, double w, double h, double d, int rgb) { cube(mat, Kind.LIT, (float) x, (float) y, (float) z, (float) w, (float) h, (float) d, argb(tint(rgb, false))); return this; }
    /** Leuchtender Quader. */
    public Cos lamp(double x, double y, double z, double w, double h, double d, int rgb) { cube(FLAT, Kind.BRIGHT, (float) x, (float) y, (float) z, (float) w, (float) h, (float) d, argb(tint(rgb, false))); return this; }
    /** Quader um die Mitte. */
    public Cos cbox(int mat, double x, double y, double z, double w, double h, double d, int rgb) { return box(mat, x - w / 2, y - h / 2, z - d / 2, w, h, d, rgb); }
    public Cos clamp(double x, double y, double z, double w, double h, double d, int rgb) { return lamp(x - w / 2, y - h / 2, z - d / 2, w, h, d, rgb); }

    private void cube(int mat, Kind k, float x, float y, float z, float w, float h, float d, int c) {
        float X = x + w, Y = y + h, Z = z + d;
        side(mat, k, x, Y, Z, w, 0, 0, h, w, h, c); side(mat, k, X, Y, z, -w, 0, 0, h, w, h, c);
        side(mat, k, x, Y, z, 0, 0, d, h, d, h, c); side(mat, k, X, Y, Z, 0, 0, -d, h, d, h, c);
        flat(mat, k, x, Y, z, w, d, c); flat(mat, k, x, y, Z, w, -d, c);
    }
    private void side(int mat, Kind k, float x, float y, float z, float ux, float uy, float uz, float h, float pw, float ph, int c) { float[] q = uv(mat, pw, ph); add(MAT, k, x, y, z, ux, uy, uz, 0, -h, 0, q[0], q[1], q[2], q[3], c, false); }
    private void flat(int mat, Kind k, float x, float y, float z, float w, float d, int c) { float[] q = uv(mat, w, Math.abs(d)); add(MAT, k, x, y, z, w, 0, 0, 0, 0, d, q[0], q[1], q[2], q[3], c, false); }
    /** 1 Textur-Pixel = 1 Skin-Pixel, höchstens das ganze Feld. */
    private static float[] uv(int mat, float w, float h) { float a = Math.max(.5f, Math.min(16, w)), b = Math.max(.5f, Math.min(16, h)), x = mat % 8 * 16, y = mat / 8 * 16; return new float[]{x / 128, y / 32, (x + a) / 128, (y + b) / 32}; }

    /** Runde Scheibe oder Säule im Klötzchen-Stil: Mitte (x,z), Unterkante y, Radius r, Höhe h. */
    public Cos disc(int mat, double x, double y, double z, double r, double h, int rgb) {
        box(mat, x - r, y, z - r * .42, r * 2, h, r * .84, rgb); box(mat, x - r * .42, y + .015, z - r, r * .84, h - .03, r * 2, rgb); return box(mat, x - r * .77, y + .03, z - r * .77, r * 1.54, h - .06, r * 1.54, rgb);
    }
    /** Ring aus n Klötzchen in der Ebene y. */
    public Cos ring(int mat, double x, double y, double z, double r, double w, double h, int n, int rgb, boolean lamp) {
        double l = 2 * Math.PI * r / n * 1.12;
        for (int k = 0; k < n; k++) { push().move(x, y, z).ry(k * 360. / n); if (lamp) lamp(-l / 2, 0, r - w / 2, l, h, w, rgb); else box(mat, -l / 2, 0, r - w / 2, l, h, w, rgb); pop(); }
        return this;
    }
    /** Kegel aus n Stufen nach oben. */
    public Cos cone(int mat, double x, double y, double z, double r, double h, int n, int rgb) { for (int k = 0; k < n; k++) disc(mat, x, y + h * k / n, z, r * (1 - k / (double) n) + .3, h / n + .02, rgb); return this; }

    /** Bild aus cosart.png (Feld a), Mitte (x,y,z), w x h Pixel, in der Ebene nach vorne. */
    public Cos art(int a, double x, double y, double z, double w, double h, int rgb, boolean glow) { return art(a, x, y, z, w, h, 0, 1, rgb, glow); }
    /** Nur der Streifen f0..f1 (von links) vom Bild. */
    public Cos art(int a, double x, double y, double z, double w, double h, double f0, double f1, int rgb, boolean glow) {
        float u = a % 4 * 256 + 2, v = a / 4 * 256 + 2; int c = mode == 0 ? rgb : tint(own, true);
        add(mode == 0 ? ART : CosSkins.greyArt(), glow ? Kind.BRIGHT : Kind.LIT, (float) (x - w / 2 + w * f0), (float) (y + h / 2), (float) z, (float) (w * (f1 - f0)), 0, 0, 0, (float) -h, 0, (u + 252 * (float) f0) / 1024, v / 1024, (u + 252 * (float) f1) / 1024, (v + 252) / 1024, argb(c), true);
        return this;
    }

    /** Flügel-Paar mit Gelenk: a = Bild, w x h = Größe, flap = Schlag in Grad, fold = Knick außen. */
    public Cos wings(int a, double w, double h, double y, double flap, double fold, double tilt, boolean glow) {
        for (int s = -1; s <= 1; s += 2) {
            push().move(s * 1.4, y, -2.3).scale(s, 1, 1).ry(flap).rz(tilt);
            art(a, w / 2, h * .09, 0, w, h, 0, .45, 0xFFFFFF, glow);
            move(w * .45, 0, 0).ry(fold); art(a, w * .05, h * .09, 0, w, h, .45, 1, 0xFFFFFF, glow);
            pop();
        }
        return this;
    }

    /** Leucht-Bild aus dem Effekt-Atlas, dreht sich zum Betrachter. */
    public Cos bill(Sp s, double x, double y, double z, double r, double rot, int rgb, double a) {
        Vector3f c = m.transformPosition(new Vector3f((float) x, (float) y, (float) z)); float k = m.getScale(new Vector3f()).y * (float) r, co = cos(rot), si = sin(rot);
        Vector3f u = new Vector3f(right).mul(co * k).add(new Vector3f(up).mul(si * k)), v = new Vector3f(right).mul(si * k * s.h / s.w).sub(new Vector3f(up).mul(co * k * s.h / s.w)), n = new Vector3f(right).cross(up);
        int al = Math.round(255 * cl(a * alpha)); if (al < 4) return this;
        out.add(new Q(FX, Kind.GLOW, new Vector3f(c).sub(u).sub(v), u.mul(2), v.mul(2), n, s.x / 1024f, s.y / 2176f, (s.x + s.w) / 1024f, (s.y + s.h) / 2176f, al << 24 | tint(rgb, false), true));
        return this;
    }
    public Cos bill(Sp s, double x, double y, double z, double r, int rgb, double a) { return bill(s, x, y, z, r, 0, rgb, a); }
    /** Leucht-Bild flach in der Ebene y. */
    public Cos floor(Sp s, double x, double y, double z, double r, double deg, int rgb, double a) { push().move(x, y, z).ry(deg).rx(-90); plane(s, r, rgb, a); return pop(); }
    /** Leucht-Bild in der Ebene nach vorne, Mitte im Nullpunkt. */
    public Cos plane(Sp s, double r, int rgb, double a) {
        float o = alpha; alpha *= (float) a; float q = (float) r, h = q * s.h / s.w;
        add(FX, Kind.GLOW, -q, h, 0, q * 2, 0, 0, 0, -h * 2, 0, s.x / 1024f, s.y / 2176f, (s.x + s.w) / 1024f, (s.y + s.h) / 2176f, argb(tint(rgb, false)), true); alpha = o; return this;
    }

    /** Zeichen k aus dem Glyphen-Bild (4x4 Felder), in der Ebene nach vorne. */
    public Cos glyph(int k, double r, int rgb, double a) {
        Sp s = Sp.GLYPHS; float q = (float) r, w = s.w / 4f, x = s.x + k % 4 * w, y = s.y + k / 4 % 4 * w, o = alpha; alpha *= (float) a;
        add(FX, Kind.GLOW, -q, q, 0, q * 2, 0, 0, 0, -q * 2, 0, x / 1024f, y / 2176f, (x + w) / 1024f, (y + w) / 2176f, argb(tint(rgb, false)), true); alpha = o; return this;
    }

    /** Bild aus einer eigenen Datei (Umhang), ganzer Ausschnitt u0..u1. */
    public Cos image(Identifier id, double x, double y, double z, double w, double h, double u0, double v0, double u1, double v1) {
        add(id, Kind.LIT, (float) x, (float) (y + h), (float) z, (float) w, 0, 0, 0, (float) -h, 0, (float) u0, (float) v0, (float) u1, (float) v1, argb(0xFFFFFF), true); return this;
    }

    // ------------------------------------------------------------ Spieler-Figur

    /** x, y, z, Breite, Höhe, Tiefe, Skin-Ecke, Ecke der zweiten Schicht, Gelenk */
    private static final int[][] PARTS = {{-4, 24, -4, 8, 8, 8, 0, 0, 32, 0, 0, 24}, {-4, 12, -2, 8, 12, 4, 16, 16, 16, 32, 0, 12}, {-8, 12, -2, 4, 12, 4, 40, 16, 40, 32, -5, 22},
            {4, 12, -2, 4, 12, 4, 32, 48, 48, 48, 5, 22}, {-4, 0, -2, 4, 12, 4, 0, 16, 0, 32, -2, 12}, {0, 0, -2, 4, 12, 4, 16, 48, 0, 48, 2, 12}};
    /** Haltung in Grad: Arme und Beine vor/zurück und zur Seite, Kopf */
    public static final class Pose { public float armR, armL, armOut = 3, legR, legL, legOut, headX, headY; public int parts = 63; public int tint = 0xFFFFFF; public boolean bright;
        public Pose walk(float t, float k) { armR = sin(t * 9) * 45 * k; armL = -armR; legR = -armR; legL = armR; return this; }
        public Pose arms(double r, double l) { armR = (float) r; armL = (float) l; return this; }
        public Pose legs(double r, double l) { legR = (float) r; legL = (float) l; return this; }
        public Pose out(double a) { armOut = (float) a; return this; }
        public Pose only(int p) { parts = p; return this; }
        public Pose color(int c, boolean b) { tint = c; bright = b; return this; } }

    /** Ganze Figur mit Skin (Füße im Nullpunkt, schaut nach vorne). */
    public Cos doll(Who w, Pose o) {
        for (int k = 0; k < 6; k++) {
            if ((o.parts >> k & 1) == 0) continue;
            int[] q = PARTS[k]; push().move(q[10], q[11], 0);
            switch (k) { case 0 -> ry(o.headY).rx(o.headX); case 2 -> rz(-o.armOut).rx(-o.armR); case 3 -> rz(o.armOut).rx(-o.armL); case 4 -> rz(-o.legOut).rx(-o.legR); case 5 -> rz(o.legOut).rx(-o.legL); default -> {} }
            move(-q[10], -q[11], 0); skinBox(w, k, false, o); skinBox(w, k, true, o); pop();
        }
        return this;
    }
    private void skinBox(Who who, int k, boolean over, Pose po) {
        int[] q = PARTS[k]; int w = q[3], h = q[4], d = q[5], ox = q[0], tu = over ? q[8] : q[6], tv = over ? q[9] : q[7];
        if ((k == 2 || k == 3) && who.slim) { w = 3; if (k == 2) ox++; }
        float e = over ? (k == 0 ? .5f : .25f) : 0, x = ox - e, y = q[1] - e, z = q[2] - e, W = w + 2 * e, H = h + 2 * e, D = d + 2 * e, X = x + W, Y = y + H, Z = z + D;
        int c = argb(po.tint); Kind kd = po.bright ? Kind.BRIGHT : Kind.LIT; Identifier id = who.skin;
        skin(id, kd, x, Y, Z, W, 0, 0, 0, -H, 0, tu + d, tv + d, w, h, c, over); skin(id, kd, X, Y, z, -W, 0, 0, 0, -H, 0, tu + 2 * d + w, tv + d, w, h, c, over);
        skin(id, kd, x, Y, z, 0, 0, D, 0, -H, 0, tu, tv + d, d, h, c, over); skin(id, kd, X, Y, Z, 0, 0, -D, 0, -H, 0, tu + d + w, tv + d, d, h, c, over);
        skin(id, kd, x, Y, z, W, 0, 0, 0, 0, D, tu + d, tv, w, d, c, over); skin(id, kd, x, y, Z, W, 0, 0, 0, 0, -D, tu + d + w, tv, w, d, c, over);
    }
    private void skin(Identifier id, Kind k, float x, float y, float z, float ux, float uy, float uz, float vx, float vy, float vz, int tu, int tv, int tw, int th, int c, boolean two) {
        add(id, k, x, y, z, ux, uy, uz, vx, vy, vz, tu / 64f, tv / 64f, (tu + tw) / 64f, (tv + th) / 64f, c, false);
    }
}
