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
 * Sammelt die Flächen von Cosmetics: Modelle, Leucht-Bilder und Spieler-Figuren. Gezeichnet wird in CosRender.
 * Maße in Skin-Pixeln: (0,0,0) = zwischen den Füßen, y nach oben, z nach vorne, Kopf von y 24 bis 32.
 */
public final class Cos {
    public static final Identifier ATLAS = Identifier.of("pvputils", "textures/cos/atlas.png"), GLOWS = Identifier.of("pvputils", "textures/cos/glow.png"), FX = Identifier.of("pvputils", "textures/fx/atlas.png");
    /** LIT = normal beleuchtet, SHINE = leuchtende Schicht darüber, GLOW = Schein-Bild */
    public enum Kind { LIT, SHINE, GLOW }
    /** Fläche: Ecke o, Achsen u (nach rechts) und v (nach unten), n = Richtung nach außen, bend = Verschiebung der vierten Ecke (für Stoff) */
    public record Q(Identifier tex, Kind kind, Vector3f o, Vector3f u, Vector3f v, Vector3f n, float u0, float v0, float u1, float v1, int argb, Vector3f bend, boolean closed) {
        Q(Identifier tex, Kind kind, Vector3f o, Vector3f u, Vector3f v, Vector3f n, float u0, float v0, float u1, float v1, int argb) { this(tex, kind, o, u, v, n, u0, v0, u1, v1, argb, NONE, false); }
        Q(Identifier tex, Kind kind, Vector3f o, Vector3f u, Vector3f v, Vector3f n, float u0, float v0, float u1, float v1, int argb, Vector3f bend) { this(tex, kind, o, u, v, n, u0, v0, u1, v1, argb, bend, false); }
        private static final Vector3f NONE = new Vector3f();
    }
    /** Skin für Kumpel-Figuren */
    public record Who(Identifier skin, boolean slim) {}

    public final List<Q> out = new ArrayList<>();
    /** Zeit in Sekunden, Lauf-Tempo 0..1 */
    public float t, walk;
    /** Nachschwingen in Grad: nach hinten und zur Seite (Stoff, Zipfel, Laterne) */
    public float swing, side;
    /** Gleitet gerade: 0 = nein, 1 = ganz, dazwischen weicher Übergang */
    public float fly;
    /** Aufsummierte Lauf- und Flugzeit. Für schnellere Bewegung immer diese dazuzählen und nie das Tempo mit t malnehmen, sonst springt sie bei jedem Tempowechsel. */
    public float run, air;
    public Who who;
    /** Richtung zum Betrachter, für Bilder, die sich mitdrehen */
    public final Vector3f right = new Vector3f(1, 0, 0), up = new Vector3f(0, 1, 0);
    /** 0 = Original, 1 = eigene Farbe, 2 = Regenbogen */
    int mode, own;
    private Identifier atlas, glows;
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

    /** Farbton für Regenbogen (in 24 Stufen, damit die Bilder wiederverwendet werden). */
    static int rainbow(float t) { return hsb(Math.floor(t * 4) % 24 / 24., .7, 1); }
    /** Farbe nach der Einstellung "Original / Eigene / Regenbogen". */
    private int tint(int rgb) { return mode == 0 ? rgb : CosSkins.recolor(rgb, mode == 1 ? own : rainbow(t)); }
    private int argb(int rgb) { return Math.round(255 * cl(alpha)) << 24 | rgb & 0xFFFFFF; }

    // ------------------------------------------------------------ Flächen

    private void add(Identifier tex, Kind k, float ox, float oy, float oz, float ux, float uy, float uz, float vx, float vy, float vz, float u0, float v0, float u1, float v1, int argb) {
        if ((argb >>> 24) < 4) return;
        Vector3f o = m.transformPosition(new Vector3f(ox, oy, oz)), u = m.transformDirection(new Vector3f(ux, uy, uz)), v = m.transformDirection(new Vector3f(vx, vy, vz)), n = new Vector3f(v).cross(u);
        if (n.lengthSquared() < 1e-12f) return;
        n.normalize();
        // gespiegelte Teile: Ecken tauschen, damit die Vorderseite vorne bleibt
        if (m.determinant3x3() < 0) { o.add(u); u.negate(); float s = u0; u0 = u1; u1 = s; n = new Vector3f(v).cross(u).normalize(); }
        out.add(new Q(tex, k, o, u, v, n, u0, v0, u1, v1, argb));
    }

    /** Eine Seite aus einem Modell, leuchtende Pixel kommen als zweite Schicht dazu. m = Lage vom Gelenk, inv = 1 / Größe. */
    void model(Matrix4f m, float inv, boolean mirror, float[] p, float u0, float v0, float u1, float v1, boolean glow, boolean closed) {
        if (atlas == null) { int c = mode == 1 ? own : mode == 2 ? rainbow(t) : -1; atlas = c < 0 ? ATLAS : CosSkins.tinted(ATLAS, c); glows = c < 0 ? GLOWS : CosSkins.tinted(GLOWS, c); }
        int c = argb(0xFFFFFF); if (c >>> 24 < 4) return;
        Vector3f o = m.transformPosition(p[0], p[1], p[2], new Vector3f()), u = m.transformDirection(p[3], p[4], p[5], new Vector3f()), v = m.transformDirection(p[6], p[7], p[8], new Vector3f()), n = m.transformDirection(p[9], p[10], p[11], new Vector3f()).mul(inv);
        if (mirror) { o.add(u); u.negate(); float s = u0; u0 = u1; u1 = s; }
        boolean shut = closed && c >>> 24 == 255; out.add(new Q(atlas, Kind.LIT, o, u, v, n, u0, v0, u1, v1, c, Q.NONE, shut));
        if (glow) out.add(new Q(glows, Kind.SHINE, o, u, v, n, u0, v0, u1, v1, c, Q.NONE, shut));
    }

    /** Linie von a nach b, für Vorschauen, bei denen man entlang der Tiefe schaut; w = halbe Dicke. */
    public Cos line(double x1, double y1, double z1, double x2, double y2, double z2, double w, int argb) {
        Vector3f a = m.transformPosition(new Vector3f((float) x1, (float) y1, (float) z1)), b = m.transformPosition(new Vector3f((float) x2, (float) y2, (float) z2)), d = new Vector3f(b).sub(a), s = new Vector3f(d.y, -d.x, 0); float l = s.length(); if (l < 1e-3f) return this; s.mul((float) w / l); Vector3f e = new Vector3f(d).normalize((float) w * .9f); a.sub(e); d.add(e).add(e);
        float u = (Sp.SOLID.x + Sp.SOLID.w / 2f) / 1024f, v = (Sp.SOLID.y + Sp.SOLID.h / 2f) / 2176f; out.add(new Q(FX, Kind.GLOW, new Vector3f(a).sub(s), s.mul(2), d, new Vector3f(0, 0, 1), u, v, u, v, argb)); return this;
    }
    /** Farbige Fläche aus vier Ecken (Parallelogramm). */
    public Cos face(double[] p, int argb) {
        Vector3f a = m.transformPosition(new Vector3f((float) p[0], (float) p[1], (float) p[2])), b = m.transformPosition(new Vector3f((float) p[3], (float) p[4], (float) p[5])), c = m.transformPosition(new Vector3f((float) p[9], (float) p[10], (float) p[11]));
        float u = (Sp.SOLID.x + Sp.SOLID.w / 2f) / 1024f, v = (Sp.SOLID.y + Sp.SOLID.h / 2f) / 2176f; out.add(new Q(FX, Kind.GLOW, a, b.sub(a), c.sub(a), new Vector3f(0, 0, 1), u, v, u, v, argb)); return this;
    }

    /** Leucht-Bild aus dem Effekt-Atlas, dreht sich zum Betrachter. */
    public Cos bill(Sp s, double x, double y, double z, double r, double rot, int rgb, double a) {
        Vector3f c = m.transformPosition(new Vector3f((float) x, (float) y, (float) z)); float k = m.getScale(new Vector3f()).y * (float) r, co = cos(rot), si = sin(rot);
        Vector3f u = new Vector3f(right).mul(co * k).add(new Vector3f(up).mul(si * k)), v = new Vector3f(right).mul(si * k * s.h / s.w).sub(new Vector3f(up).mul(co * k * s.h / s.w)), n = new Vector3f(right).cross(up);
        int al = Math.round(255 * cl(a * alpha)); if (al < 4) return this;
        out.add(new Q(FX, Kind.GLOW, new Vector3f(c).sub(u).sub(v), u.mul(2), v.mul(2), n, s.x / 1024f, s.y / 2176f, (s.x + s.w) / 1024f, (s.y + s.h) / 2176f, al << 24 | tint(rgb)));
        return this;
    }
    public Cos bill(Sp s, double x, double y, double z, double r, int rgb, double a) { return bill(s, x, y, z, r, 0, rgb, a); }
    /** Leucht-Bild flach in der Ebene y. */
    public Cos floor(Sp s, double x, double y, double z, double r, double deg, int rgb, double a) {
        push().move(x, y, z).ry(deg).rx(-90); float o = alpha; alpha *= (float) a; float q = (float) r;
        add(FX, Kind.GLOW, -q, q, 0, q * 2, 0, 0, 0, -q * 2, 0, s.x / 1024f, s.y / 2176f, (s.x + s.w) / 1024f, (s.y + s.h) / 2176f, argb(tint(rgb))); alpha = o; return pop();
    }
    /** Quader mit Umhang-Bild (Minecraft-Vorlage 64x32), 10 x 16 x 1, hängt vom Nullpunkt nach unten. */
    public Cos cape(Identifier id) {
        int c = argb(0xFFFFFF); float x = -5, y = 0, z = -.5f, w = 10, h = 16, X = 5, Z = .5f; float u = 1 / 64f, v = 1 / 32f;
        add(id, Kind.LIT, X, y, z, -w, 0, 0, 0, -h, 0, u, v, 11 * u, 17 * v, c); add(id, Kind.LIT, x, y, Z, w, 0, 0, 0, -h, 0, 12 * u, v, 22 * u, 17 * v, c);
        add(id, Kind.LIT, x, y, z, 0, 0, 1, 0, -h, 0, 0, v, u, 17 * v, c); add(id, Kind.LIT, X, y, Z, 0, 0, -1, 0, -h, 0, 11 * u, v, 12 * u, 17 * v, c);
        add(id, Kind.LIT, x, y, z, w, 0, 0, 0, 0, 1, u, 0, 11 * u, v, c); add(id, Kind.LIT, x, y - h, Z, w, 0, 0, 0, 0, -1, 11 * u, 0, 21 * u, v, c); return this;
    }

    /** Punkt vom Stoff: a = 0..1 von der Mitte nach außen, b = 0..1 von oben nach unten */
    interface Cloth { Vector3f at(float a, float b); }
    /** Eine Hälfte vom Umhang als Stoff-Netz (s = 1: linke Körperseite, -1: rechte), d = Dicke. */
    void cloth(Identifier id, int s, float d, Cloth f) {
        int na = 9, nb = 8, c = argb(0xFFFFFF); Vector3f[][][] p = new Vector3f[2][na + 1][nb + 1]; Vector3f back = m.transformDirection(new Vector3f(0, 0, -d / 2)), fore = new Vector3f(back).negate();
        for (int i = 0; i <= na; i++) for (int j = 0; j <= nb; j++) { Vector3f q = f.at(i / (float) na, j / (float) nb); q.x *= s; m.transformPosition(q); p[0][i][j] = new Vector3f(q).add(back); p[1][i][j] = q.add(fore); }
        for (int i = 0; i < na; i++) for (int j = 0; j < nb; j++) for (int k = 0; k < 2; k++) {
            // von hinten gesehen liegt +x links im Bild; die Vorderseite ist gespiegelt daneben in der Vorlage
            float a0 = 5 - s * 5f * i / na, a1 = 5 - s * 5f * (i + 1) / na, x0 = k == 0 ? 1 + a0 : 22 - a0, x1 = k == 0 ? 1 + a1 : 22 - a1;
            patch(id, p[k][i][j], p[k][i + 1][j], p[k][i][j + 1], p[k][i + 1][j + 1], x0, 1 + 16f * j / nb, x1, 1 + 16f * (j + 1) / nb, k == 0 ? back : fore, c);
        }
        float edge = s > 0 ? 1.1f : 10.9f; Vector3f out = m.transformDirection(new Vector3f(s, 0, 0)), down = m.transformDirection(new Vector3f(0, -1, 0)), up = new Vector3f(down).negate();
        for (int j = 0; j < nb; j++) patch(id, p[0][na][j], p[1][na][j], p[0][na][j + 1], p[1][na][j + 1], edge, 1 + 16f * j / nb, edge + .1f, 1 + 16f * (j + 1) / nb, out, c);
        for (int i = 0; i < na; i++) { float a0 = 6 - s * 5f * i / na, a1 = 6 - s * 5f * (i + 1) / na; patch(id, p[0][i][nb], p[0][i + 1][nb], p[1][i][nb], p[1][i + 1][nb], a0, 16.8f, a1, 16.9f, down, c); patch(id, p[0][i][0], p[0][i + 1][0], p[1][i][0], p[1][i + 1][0], a0, 1.1f, a1, 1.2f, up, c); }
    }
    /** Freies Viereck aus vier Punkten (u nach rechts, v nach unten), Bild-Koordinaten 0..1, side = ungefähre Richtung nach außen. */
    void quad(Identifier id, Kind kind, Vector3f o, Vector3f u, Vector3f v, Vector3f w, float u0, float v0, float u1, float v1, Vector3f side) {
        Vector3f x = new Vector3f(u).sub(o), y = new Vector3f(v).sub(o), n = new Vector3f(x).cross(y); if (n.lengthSquared() < 1e-9f) return; n.normalize(); if (n.dot(side) < 0) n.negate();
        out.add(new Q(id, kind, new Vector3f(o), x, y, n, u0, v0, u1, v1, argb(0xFFFFFF), new Vector3f(w).sub(o).sub(x).sub(y)));
    }
    /** Bild in der eingestellten Farbe (Original, eigene, Regenbogen) */
    Identifier dyed(Identifier id) { return mode == 0 ? id : CosSkins.tinted(id, mode == 1 ? own : rainbow(t)); }
    /** Weit weg: weniger Einzelheiten zeichnen */
    public boolean far;
    /** Mittlerer Abstand (ab 7 Blöcken): gebogene Teile etwas gröber */
    public boolean mid;
    /** Kleine Karte im Menü: man sieht nur die Rückseite, Feinheiten fallen nicht auf */
    public boolean card;
    /** Paarige Teile: 1 = linke Körperseite, -1 = rechte (wird gespiegelt gezeichnet) */
    public int part = 1;
    /** Fußspur: Alter 0..1 und Nummer vom Schritt (gerade = links) */
    public float life; public int step;
    /** Gewähltes Land für Flaggen (Nummer in CosFlags) */
    public int land;
    private void patch(Identifier id, Vector3f o, Vector3f u, Vector3f v, Vector3f w, float u0, float v0, float u1, float v1, Vector3f side, int c) {
        Vector3f x = new Vector3f(u).sub(o), y = new Vector3f(v).sub(o), n = new Vector3f(x).cross(y); if (n.lengthSquared() < 1e-9f) return; n.normalize(); if (n.dot(side) < 0) n.negate();
        out.add(new Q(id, Kind.LIT, new Vector3f(o), x, y, n, u0 / 64f, v0 / 32f, u1 / 64f, v1 / 32f, c, new Vector3f(w).sub(o).sub(x).sub(y)));
    }

    // ------------------------------------------------------------ Spieler-Figur

    /** x, y, z, Breite, Höhe, Tiefe, Skin-Ecke, Ecke der zweiten Schicht, Gelenk */
    private static final int[][] PARTS = {{-4, 24, -4, 8, 8, 8, 0, 0, 32, 0, 0, 24}, {-4, 12, -2, 8, 12, 4, 16, 16, 16, 32, 0, 12}, {-8, 12, -2, 4, 12, 4, 40, 16, 40, 32, -5, 22},
            {4, 12, -2, 4, 12, 4, 32, 48, 48, 48, 5, 22}, {-4, 0, -2, 4, 12, 4, 0, 16, 0, 32, -2, 12}, {0, 0, -2, 4, 12, 4, 16, 48, 0, 48, 2, 12}};
    /** Haltung in Grad: Arme und Beine vor/zurück und zur Seite, Kopf */
    public static final class Pose { public float armR, armL, armOut = 3, legR, legL, legOut, headX, headY; public int parts = 63, tint = 0xFFFFFF;
        public Pose arms(double r, double l) { armR = (float) r; armL = (float) l; return this; }
        public Pose legs(double r, double l) { legR = (float) r; legL = (float) l; return this; }
        public Pose out(double a) { armOut = (float) a; return this; }
        public Pose only(int p) { parts = p; return this; }
        public Pose color(int c) { tint = c; return this; } }

    /** Ganze Figur mit Skin (Füße im Nullpunkt, schaut nach vorne). */
    public Cos doll(Who w, Pose o) {
        for (int k = 0; k < 6; k++) {
            if ((o.parts >> k & 1) == 0) continue;
            int[] q = PARTS[k]; push().move(q[10], q[11], 0);
            switch (k) { case 0 -> ry(o.headY).rx(o.headX); case 2 -> rz(-o.armOut).rx(-o.armR); case 3 -> rz(o.armOut).rx(-o.armL); case 4 -> rz(-o.legOut).rx(-o.legR); case 5 -> rz(o.legOut).rx(-o.legL); default -> {} }
            move(-q[10], -q[11], 0); skinBox(w, k, false, o.tint); skinBox(w, k, true, o.tint); pop();
        }
        return this;
    }
    /** Ganze Figur in einer Emote-Haltung. */
    public Cos doll(Who w, dev.pvputils.emote.Frame f) {
        float[][] q = f.parts(); push().move(f.x, f.y + f.pivot, f.z).rz(-f.roll).ry(f.yaw).rx(f.pitch).move(0, -f.pivot, 0);
        for (int k = 0; k < 6; k++) { float[] a = q[k]; push(); m.translate(a[0], a[1], a[2]).rotateZ(a[5]).rotateY(a[4]).rotateX(a[3]); move(-dev.pvputils.emote.Frame.JOINT[k][0], -dev.pvputils.emote.Frame.JOINT[k][1], 0); skinBox(w, k, false, 0xFFFFFF); skinBox(w, k, true, 0xFFFFFF); pop(); }
        return pop();
    }
    private void skinBox(Who who, int k, boolean over, int tint) {
        int[] q = PARTS[k]; int w = q[3], h = q[4], d = q[5], ox = q[0], tu = over ? q[8] : q[6], tv = over ? q[9] : q[7];
        if ((k == 2 || k == 3) && who.slim) { w = 3; if (k == 2) ox++; }
        float e = over ? (k == 0 ? .5f : .25f) : 0, x = ox - e, y = q[1] - e, z = q[2] - e, W = w + 2 * e, H = h + 2 * e, D = d + 2 * e, X = x + W, Y = y + H, Z = z + D;
        int c = argb(tint); Identifier id = who.skin;
        skin(id, x, Y, Z, W, 0, 0, 0, -H, 0, tu + d, tv + d, w, h, c); skin(id, X, Y, z, -W, 0, 0, 0, -H, 0, tu + 2 * d + w, tv + d, w, h, c);
        skin(id, x, Y, z, 0, 0, D, 0, -H, 0, tu, tv + d, d, h, c); skin(id, X, Y, Z, 0, 0, -D, 0, -H, 0, tu + d + w, tv + d, d, h, c);
        skin(id, x, Y, z, W, 0, 0, 0, 0, D, tu + d, tv, w, d, c); skin(id, x, y, Z, W, 0, 0, 0, 0, -D, tu + d + w, tv, w, d, c);
    }
    private void skin(Identifier id, float x, float y, float z, float ux, float uy, float uz, float vx, float vy, float vz, int tu, int tv, int tw, int th, int c) {
        add(id, Kind.LIT, x, y, z, ux, uy, uz, vx, vy, vz, tu / 64f, tv / 64f, (tu + tw) / 64f, (tv + th) / 64f, c);
    }
}
