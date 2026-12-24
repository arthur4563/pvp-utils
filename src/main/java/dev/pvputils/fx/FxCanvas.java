package dev.pvputils.fx;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.joml.Matrix3x2f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Zeichenfläche für eigene Effekte. Alles besteht aus Parallelogrammen mit Bildern aus einem Atlas.
 * Dieselben Effekte laufen so in der Welt und als Vorschau im Menü. Maße in Blöcken, (0,0,0) = Füße.
 */
public abstract class FxCanvas {
    public static final Identifier ATLAS = Identifier.of("pvputils", "textures/fx/atlas.png");

    /** Höhe vom Atlas (Breite 1024) */
    static final float TH = 2176;

    /** Bild im Atlas (Platz in 128er-Feldern). */
    public enum Sp {
        CIRCLE(0, 0, 2), GALAXY(2, 0, 2), DISC(4, 0, 2), SHOCK(6, 0, 2),
        GLOW(0, 2), SPARK(1, 2), STAR(2, 2), HEART(3, 2), PETAL(4, 2), FEATHER(5, 2), SNOW(6, 2), SHARD(7, 2),
        SKULL(0, 3), SWORD(1, 3), CROWN(2, 3), FLAME(3, 3), SMOKE(4, 3), BUTTERFLY(5, 3), LOTUS(6, 3), WING(7, 3),
        BEAM(0, 4), PILLAR(1, 4), EDGE(2, 4), SOLID(3, 4), RING(4, 4), RUNES(5, 4), GLYPHS(6, 4), BUBBLE(7, 4),
        GHOST(0, 5), RIFT(1, 5), AURORA(2, 5), GEM(3, 5), MOON(4, 5), SLASH(5, 5), BOLT(6, 5), CHAIN(7, 5),
        REAPER(0, 6, 2), KO(2, 6, 2, 1), SCYTHE(4, 6), TOMB(5, 6), HAND(6, 6), HAMMER(7, 6), ROCK(2, 7), CLOCK(3, 7), ROSE(4, 7), BAT(5, 7), DRAGON(6, 7), TARGET(7, 7),
        SHIELD(0, 8), CLOVER(1, 8), NOTE(2, 8), PLUS(3, 8), HEX(4, 8), CLAW(5, 8),
        SHARK(0, 9, 2), JAW(2, 9, 2), KRAKEN(4, 9, 2), MEDUSA(6, 9, 2), GATE(0, 11, 2), CANNON(2, 11, 2, 1), FAIL(4, 11, 2, 1), FIN(6, 11), BLADE(7, 11),
        WHEEL(2, 12), BALL(3, 12), SNAKE(4, 12), DOOR(5, 12), TOTEM_L(6, 12), TOTEM_R(7, 12),
        LOCO(0, 13, 3, 2), WAGON(3, 13, 2, 2), SAND(5, 13, 2), QUEEN(7, 13, 1, 2), KNIGHT(0, 15, 1, 2), BOARD(1, 15, 2), MATE(3, 15, 4, 1), KING_BASE(7, 15), KING_CROWN(3, 16), CROSSING(4, 16);
        public final int x, y, w, h;
        Sp(int cx, int cy) { this(cx, cy, 1); }
        Sp(int cx, int cy, int size) { this(cx, cy, size, size); }
        Sp(int cx, int cy, int cw, int ch) { x = cx * 128 + 1; y = cy * 128 + 1; w = cw * 128 - 2; h = ch * 128 - 2; }
    }

    // ---- wird pro Effekt gesetzt
    /** Zeit in Sekunden, Dauer, Fortschritt 0..1 */
    public float t, dur, p;
    public int c1, c2;
    float amount = 1, alpha = 1;
    int seed;
    /** Blickrichtung: rechts, oben und zur Kamera hin; cam = Kamera-Position im Effekt */
    final Vector3f right = new Vector3f(1, 0, 0), up = new Vector3f(0, 1, 0), cam = new Vector3f(0, 1.5f, 8);
    boolean ortho;
    /** Gezeichnete Flächen (nur zum Messen) */
    public static int quads;
    private float lx, ly, lz; private int stack;
    /** Nur in der Vorschau: 0 = zeichnet gerade alles hinter der Figur, 1 = alles davor, -1 = alles (in der Welt regelt das die Tiefe) */
    int half = -1;
    boolean rear() { return half != 1; }
    boolean fore() { return half != 0; }

    abstract void emit(int px, int py, int pw, int ph, float ox, float oy, float oz, float ux, float uy, float uz, float vx, float vy, float vz, int argb);

    /** Der Besiegte (nur bei Kills), Größe seiner Figur im Effekt. */
    FxPerson.Who who; float personScale = 1;
    /** Feste Ausrichtung zum Betrachter beim Start (dreht sich nicht mit) */
    float yaw0 = .25f;
    /** Fläche der Figur mit Skin-Ausschnitt (Pixel im 64x64-Skin). */
    abstract void emitSkin(Vector3f o, Vector3f u, Vector3f v, Vector3f n, int tx, int ty, int tw, int th, int argb, float white, boolean lit);
    void skinBegin(boolean sink, boolean grey) {}
    void skinEnd(boolean sink) {}
    /** Wird in diesem Durchgang die Figur bzw. der Effekt gezeichnet? (spart doppeltes Rechnen) */
    boolean skins() { return true; }
    boolean sprites() { return true; }
    /** Waagerechtes Stück zum Betrachter hin (auch in der Vorschau). */
    Vector3f near(float d) { if (ortho) return new Vector3f(0, 0, d); Vector3f v = new Vector3f(cam.x, 0, cam.z); float l = v.length(); return l < 1.6f && d > 0 ? new Vector3f() : v.mul(d / Math.max(.01f, l)); }
    /** Drehung, mit der die Figur zum Betrachter schaut. */
    float yawToCam() { return ortho ? .25f : (float) Math.atan2(cam.x, cam.z); }

    // ------------------------------------------------------------ Hilfen

    /** Anzahl nach der Mengen-Einstellung. */
    public int n(int base) { return Math.max(1, Math.round(base * amount)); }
    /** Fester Zufallswert 0..1 für Teilchen i, Kanal k. */
    public float r(int i, int k) {
        int h = seed * 73856093 ^ (i + 1) * 19349663 ^ (k + 1) * 83492791;
        h ^= h >>> 13; h *= 0x5bd1e995; h ^= h >>> 15; h *= 0x27d4eb2d; h ^= h >>> 14;
        return (h & 0xFFFFFF) / 16777216f;
    }
    public float rs(int i, int k) { return r(i, k) * 2 - 1; }
    public static float cl(float v) { return Math.max(0, Math.min(1, v)); }
    /** Abschnitt a..b der Zeit als 0..1 */
    public float seg(float a, float b) { return cl((t - a) / (b - a)); }
    public static float out(float v) { float q = 1 - v; return 1 - q * q * q; }
    public static float in(float v) { return v * v * v; }
    public static float back(float v) { float q = v - 1; return 1 + 2.7f * q * q * q + 1.7f * q * q; }
    /** Ein- und Ausblenden: a Sekunden am Anfang, b am Ende. */
    public float fade(float a, float b) { return cl(t / a) * cl((dur - t) / b); }
    public static float sin(float v) { return (float) Math.sin(v); }
    public static float cos(float v) { return (float) Math.cos(v); }
    public static int mix(int a, int b, float f) {
        f = cl(f); int o = 0;
        for (int s = 16; s >= 0; s -= 8) o |= Math.round((a >> s & 255) * (1 - f) + (b >> s & 255) * f) << s;
        return o;
    }
    public int col(float f) { return mix(c1, c2, f); }
    public int lite(float f) { return mix(c1, 0xFFFFFF, f); }

    private int argb(int rgb, float a) { return Math.round(255 * cl(a * alpha)) << 24 | (rgb & 0xFFFFFF); }

    // ------------------------------------------------------------ Formen

    /** Mitte c, halbe Achsen u (nach rechts) und v (nach unten). */
    public void plane(Sp s, float x, float y, float z, Vector3f u, Vector3f v, int rgb, float a) { part(s, 0, 1, x, y, z, u, v, rgb, a); }

    /** Teilbild: das Bild ist ein Gitter mit g x g Feldern, Feld i. */
    public void part(Sp s, int i, int g, float x, float y, float z, Vector3f u, Vector3f v, int rgb, float a) {
        int c = argb(rgb, a);
        if ((c >>> 24) < 3) return;
        int qw = s.w / g, qh = s.h / g;
        emit(s.x + i % g * qw, s.y + i / g % g * qh, qw, qh, x - u.x - v.x, y - u.y - v.y, z - u.z - v.z, u.x * 2, u.y * 2, u.z * 2, v.x * 2, v.y * 2, v.z * 2, c);
    }

    /** Nur der obere Teil vom Bild (part 0..1), z.B. wenn etwas aus dem Boden kommt. */
    public void partRows(Sp s, float part, float x, float y, float z, Vector3f u, Vector3f v, int rgb, float a) {
        int c = argb(rgb, a), h = Math.round(s.h * part);
        if ((c >>> 24) < 3 || h < 1) return;
        emit(s.x, s.y, s.w, h, x - u.x - v.x, y - u.y - v.y, z - u.z - v.z, u.x * 2, u.y * 2, u.z * 2, v.x * 2, v.y * 2, v.z * 2, c);
    }
    /** Ein waagerechter Streifen (i von n) vom Bild, u = halbe Breite, h = halbe Höhe. */
    public void row(Sp s, int i, int n, float x, float y, float z, Vector3f u, float h, int rgb, float a) {
        int c = argb(rgb, a), q = s.h / n;
        if ((c >>> 24) < 3) return;
        emit(s.x, s.y + i * q, s.w, q, x - u.x, y - u.y + h, z - u.z, u.x * 2, u.y * 2, u.z * 2, 0, -h * 2, 0, c);
    }

    /** Senkrechter Ausschnitt f0..f1 (von links) vom Bild; Mitte und Achsen gelten für das ganze Bild. */
    public void cols(Sp s, float f0, float f1, float x, float y, float z, Vector3f u, Vector3f v, int rgb, float a) {
        int c = argb(rgb, a), p0 = Math.round(s.w * cl(f0)), p1 = Math.round(s.w * cl(f1));
        if ((c >>> 24) < 3 || p1 <= p0) return;
        float o = 2f * p0 / s.w - 1, w = 2f * (p1 - p0) / s.w;
        emit(s.x + p0, s.y, p1 - p0, s.h, x + u.x * o - v.x, y + u.y * o - v.y, z + u.z * o - v.z, u.x * w, u.y * w, u.z * w, v.x * 2, v.y * 2, v.z * 2, c);
    }

    /** Immer zur Kamera gedreht. w, h = halbe Größe. */
    public void bill(Sp s, float x, float y, float z, float w, float h, float rot, int rgb, float a) { billPart(s, 0, 1, x, y, z, w, h, rot, rgb, a); }
    public void bill(Sp s, float x, float y, float z, float r, int rgb, float a) { billPart(s, 0, 1, x, y, z, r, r, 0, rgb, a); }
    public void billPart(Sp s, int i, int g, float x, float y, float z, float w, float h, float rot, int rgb, float a) {
        if (!ortho) { // Übereinander liegende Bilder: jedes weitere ein Stück näher zur Kamera, damit die Reihenfolge stimmt
            float dx = x - lx, dy = y - ly, dz = z - lz;
            if (dx * dx + dy * dy + dz * dz < .012f) stack = Math.min(stack + 1, 14); else { stack = 0; lx = x; ly = y; lz = z; }
            if (stack > 0) { Vector3f d = new Vector3f(cam).sub(x, y, z); if (d.lengthSquared() > .3f) { d.normalize(stack * .006f); x += d.x; y += d.y; z += d.z; } }
        }
        // Große Lichtscheine unten stauchen statt am Boden hart abzuschneiden
        if ((s == Sp.GLOW || s == Sp.SHOCK || s == Sp.SMOKE) && y > .05f && h > y * 1.1f) {
            int c = argb(rgb, a);
            if ((c >>> 24) < 3) return;
            Vector3f u = new Vector3f(right).mul(w), v = new Vector3f(up).mul(-h);
            int half = s.h / 2; float lo = y * 1.1f / h;
            if (!ortho) { // zwei Hälften werden einzeln sortiert: etwas nach hinten, damit sie sicher hinter dem Motiv liegen
                Vector3f d = new Vector3f(cam).sub(x, y, z); if (d.lengthSquared() > .3f) { d.normalize(.05f + .17f * h); x -= d.x; y -= d.y; z -= d.z; }
            }
            emit(s.x, s.y, s.w, half, x - u.x - v.x, y - u.y - v.y, z - u.z - v.z, u.x * 2, u.y * 2, u.z * 2, v.x, v.y, v.z, c);
            emit(s.x, s.y + half, s.w, half, x - u.x, y - u.y, z - u.z, u.x * 2, u.y * 2, u.z * 2, v.x * lo, v.y * lo, v.z * lo, c);
            return;
        }
        float c = cos(rot), n = sin(rot);
        Vector3f u = new Vector3f(right).mul(c * w).add(new Vector3f(up).mul(n * w)), v = new Vector3f(right).mul(n * h).sub(new Vector3f(up).mul(c * h));
        part(s, i, g, x, y, z, u, v, rgb, a);
    }

    /** Heller Punkt: farbiger Schein mit weißem Kern. */
    public void dot(float x, float y, float z, float r, int rgb, float a) { bill(Sp.GLOW, x, y, z, r, rgb, a); bill(Sp.GLOW, x, y, z, r * .45f, 0xFFFFFF, a * .9f); }
    public void spark(float x, float y, float z, float r, float rot, int rgb, float a) { billPart(Sp.SPARK, 0, 1, x, y, z, r, r, rot, rgb, a); bill(Sp.GLOW, x, y, z, r * .22f, 0xFFFFFF, a); }

    /** Flach am Boden. */
    public void flat(Sp s, float x, float y, float z, float r, float rot, int rgb, float a) {
        plane(s, x, y, z, new Vector3f(cos(rot) * r, 0, sin(rot) * r), new Vector3f(-sin(rot) * r, 0, cos(rot) * r), rgb, a);
    }

    /** Stück waagerecht zur Kamera hin (damit etwas sicher davor liegt). In der Vorschau 0, dort zählt die Reihenfolge. */
    public Vector3f front(float d) { Vector3f v = new Vector3f(cam.x, 0, cam.z); return ortho || v.lengthSquared() < .2f ? new Vector3f() : v.normalize(d); }

    /** Leuchtlinie von a nach b (zur Kamera gedreht). */
    public void beam(float ax, float ay, float az, float bx, float by, float bz, float w, int rgb, float a) { beam(Sp.BEAM, ax, ay, az, bx, by, bz, w, rgb, a); }
    public void beam(Sp s, float ax, float ay, float az, float bx, float by, float bz, float w, int rgb, float a) {
        Vector3f d = new Vector3f(bx - ax, by - ay, bz - az), look = ortho ? new Vector3f(right).cross(up) : new Vector3f(cam).sub((ax + bx) / 2, (ay + by) / 2, (az + bz) / 2);
        Vector3f side = new Vector3f(d).cross(look);
        if (side.lengthSquared() < 1e-9f) return;
        side.normalize(w);
        plane(s, (ax + bx) / 2, (ay + by) / 2, (az + bz) / 2, side, d.mul(.5f), rgb, a);
    }
    /** Linie mit weißem Kern. */
    public void laser(float ax, float ay, float az, float bx, float by, float bz, float w, int rgb, float a) { beam(ax, ay, az, bx, by, bz, w, rgb, a); beam(ax, ay, az, bx, by, bz, w * .35f, 0xFFFFFF, a); }

    /** Flügel am Rücken. s = Seite (-1/1), w = Größe, tilt = Neigung nach außen, sweep = Schlag nach hinten. */
    public void wing(int s, float x, float y, float z, float w, float tilt, float sweep, int rgb, float a) {
        Vector3f rx = new Vector3f(right.x, 0, right.z); if (rx.lengthSquared() < 1e-6f) rx.set(1, 0, 0); rx.normalize();
        Vector3f back = new Vector3f(rx).cross(0, 1, 0).negate(), o = new Vector3f(rx).mul(s * cos(sweep)).add(new Vector3f(back).mul(sin(sweep)));
        Vector3f u = new Vector3f(o).mul(cos(tilt) * w).add(0, -sin(tilt) * w, 0), v = new Vector3f(o).mul(-sin(tilt) * w).add(0, -cos(tilt) * w, 0);
        plane(Sp.WING, x + u.x * .88f - v.x * .72f + back.x * .06f, y + u.y * .88f - v.y * .72f, z + u.z * .88f - v.z * .72f + back.z * .06f, u, v, rgb, a);
    }

    /** Senkrechte Lichtsäule ab y0 (unten hell, oben ausblendend). */
    public void pillar(float x, float y0, float z, float w, float h, int rgb, float a) {
        Vector3f u = new Vector3f(right.x, 0, right.z); if (u.lengthSquared() < 1e-6f) u.set(1, 0, 0);
        plane(Sp.PILLAR, x, y0 + h / 2, z, u.normalize(w), new Vector3f(0, -h / 2, 0), rgb, a);
    }

    private static final float[][] SIDES = {{0, 0, 1, 1, 0, 0, 0, -1, 0}, {0, 0, -1, -1, 0, 0, 0, -1, 0}, {1, 0, 0, 0, 0, -1, 0, -1, 0}, {-1, 0, 0, 0, 0, 1, 0, -1, 0}, {0, 1, 0, 1, 0, 0, 0, 0, 1}, {0, -1, 0, 1, 0, 0, 0, 0, -1}};
    /** Würfel mit halber Kantenlänge h. solid = gefüllt mit Licht und Schatten, sonst leuchtende Kanten. */
    public void cube(float x, float y, float z, float hx, float hy, float hz, Quaternionf q, int rgb, float a, boolean solid) {
        Vector3f look = ortho ? new Vector3f(right).cross(up) : new Vector3f(cam).sub(x, y, z).normalize();
        for (float[] f : SIDES) {
            Vector3f nrm = q.transform(new Vector3f(f[0], f[1], f[2]));
            if (solid && nrm.dot(look) < 0) continue;
            Vector3f c = q.transform(new Vector3f(f[0] * hx, f[1] * hy, f[2] * hz)), u = q.transform(new Vector3f(f[3] * hx, f[4] * hy, f[5] * hz)), v = q.transform(new Vector3f(f[6] * hx, f[7] * hy, f[8] * hz));
            float l = .62f + .38f * cl(nrm.y * .6f + nrm.x * .25f + .4f);
            plane(solid ? Sp.SOLID : Sp.EDGE, x + c.x, y + c.y, z + c.z, u, v, solid ? mix(0, rgb, l) : rgb, a);
        }
    }

    // ------------------------------------------------------------ Welt

    static final class World extends FxCanvas {
        VertexConsumer vc; MatrixStack.Entry e; float ox, oy, oz, size;
        /** Erster Durchgang nur die Figur (schreibt Tiefe), zweiter nur der Effekt */
        boolean bodyPass; VertexConsumer body; net.minecraft.client.render.VertexConsumerProvider consumers;
        @Override boolean skins() { return bodyPass; }
        @Override boolean sprites() { return !bodyPass; }
        @Override void skinBegin(boolean sink, boolean grey) { if (bodyPass) body = consumers.getBuffer(net.minecraft.client.render.RenderLayers.entityTranslucent(grey ? GreySkin.of(who.skin()) : who.skin())); }
        @Override void emitSkin(Vector3f o, Vector3f u, Vector3f v, Vector3f n, int tx, int ty, int tw, int th, int c, float white, boolean lit) {
            if (!bodyPass) return;
            float x0 = ox + o.x * size, y0 = oy + o.y * size, z0 = oz + o.z * size, a = tx / 64f, b = ty / 64f, a2 = (tx + tw) / 64f, b2 = (ty + th) / 64f; int ov = OverlayTexture.packUv(Math.round(cl(white) * 15), 10), li = lit ? 0xF000F0 : who.light();
            Vector3f p = new Vector3f(u).mul(size), q = new Vector3f(v).mul(size);
            s(x0, y0, z0, a, b, c, ov, li, n); s(x0 + q.x, y0 + q.y, z0 + q.z, a, b2, c, ov, li, n); s(x0 + p.x + q.x, y0 + p.y + q.y, z0 + p.z + q.z, a2, b2, c, ov, li, n); s(x0 + p.x, y0 + p.y, z0 + p.z, a2, b, c, ov, li, n);
        }
        private void s(float x, float y, float z, float u, float v, int c, int ov, int li, Vector3f n) { body.vertex(e, x, y, z).color(c).texture(u, v).overlay(ov).light(li).normal(e, n.x, n.y, n.z); }
        @Override void emit(int px, int py, int pw, int ph, float x, float y, float z, float ux, float uy, float uz, float vx, float vy, float vz, int c) {
            if (bodyPass) return;
            quads++;
            float x0 = ox + x * size, y0 = oy + y * size, z0 = oz + z * size, a = px / 1024f, b = py / TH, a2 = (px + pw) / 1024f, b2 = (py + ph) / TH;
            ux *= size; uy *= size; uz *= size; vx *= size; vy *= size; vz *= size;
            // nur die Seite, die zur Kamera (0, 0, 0) zeigt; fast von der Kante gesehen sicherheitshalber beide
            float nx = vy * uz - vz * uy, ny = vz * ux - vx * uz, nz = vx * uy - vy * ux, d = -(nx * x0 + ny * y0 + nz * z0), lim = .0009f * (nx * nx + ny * ny + nz * nz) * (x0 * x0 + y0 * y0 + z0 * z0);
            boolean edge = d * d <= lim;
            if (d > 0 || edge) { v(x0, y0, z0, a, b, c); v(x0 + vx, y0 + vy, z0 + vz, a, b2, c); v(x0 + ux + vx, y0 + uy + vy, z0 + uz + vz, a2, b2, c); v(x0 + ux, y0 + uy, z0 + uz, a2, b, c); }
            if (d < 0 || edge) { v(x0 + ux, y0 + uy, z0 + uz, a2, b, c); v(x0 + ux + vx, y0 + uy + vy, z0 + uz + vz, a2, b2, c); v(x0 + vx, y0 + vy, z0 + vz, a, b2, c); v(x0, y0, z0, a, b, c); }
        }
        private void v(float x, float y, float z, float u, float v, int c) { vc.vertex(e, x, y, z).color(c).texture(u, v).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(e, 0, 1, 0); }
    }

    // ------------------------------------------------------------ Vorschau im Menü

    /** Zeichnet schräg von oben gesehen in ein 2D-Feld. (cx, cy) = Füße, s = Pixel pro Block. */
    static final class Gui extends FxCanvas {
        private final DrawContext ctx; private final float cx, cy, s;
        Gui(DrawContext ctx, float cx, float cy, float s) {
            this.ctx = ctx; this.cx = cx; this.cy = cy; this.s = s; ortho = true;
            up.set(0, cos(.32f), -sin(.32f)); cam.set(0, 4, 10);
        }
        private record Face(float x, float y, float a, float b, float d, float e, float depth, int tx, int ty, int tw, int th, int c) {}
        private final java.util.List<Face> faces = new java.util.ArrayList<>();
        private final Vector3f toCam = new Vector3f(0, sin(.32f), cos(.32f));
        @Override void emitSkin(Vector3f o, Vector3f u, Vector3f v, Vector3f n, int tx, int ty, int tw, int th, int c, float white, boolean lit) {
            float a = px(u.x, u.y, u.z), b = py(u.x, u.y, u.z), d = px(v.x, v.y, v.z), e = py(v.x, v.y, v.z);
            if (a * e - b * d < .02f) return; // Rückseite
            float l = lit ? 1 : .6f + .4f * cl(n.y * .5f + n.z * .5f + .25f);
            c = c & 0xFF000000 | mix(0, mix(c & 0xFFFFFF, 0xFFFFFF, white * .5f), l);
            Vector3f m = new Vector3f(o).add((u.x + v.x) / 2, (u.y + v.y) / 2, (u.z + v.z) / 2);
            faces.add(new Face(cx + px(o.x, o.y, o.z), cy + py(o.x, o.y, o.z), a / tw, b / tw, d / th, e / th, m.dot(toCam), tx, ty, tw, th, c));
        }
        private net.minecraft.util.Identifier skinTex;
        @Override void skinBegin(boolean sink, boolean grey) { skinTex = grey ? GreySkin.of(who.skin()) : who.skin(); }
        @Override void skinEnd(boolean sink) {
            faces.sort(java.util.Comparator.comparingDouble(Face::depth));
            if (sink) ctx.enableScissor((int) (cx - 500), (int) (cy - 900), (int) (cx + 500), (int) (cy + s * .22f));
            var m = ctx.getMatrices();
            for (Face f : faces) {
                quads++;
                m.pushMatrix(); m.mul(new Matrix3x2f(f.a, f.b, f.d, f.e, f.x, f.y));
                ctx.drawTexture(RenderPipelines.GUI_TEXTURED, skinTex, 0, 0, f.tx, f.ty, f.tw, f.th, f.tw, f.th, 64, 64, f.c);
                m.popMatrix();
            }
            if (sink) ctx.disableScissor();
            faces.clear();
        }
        private float px(float x, float y, float z) { return (x * right.x + y * right.y + z * right.z) * s; }
        private float py(float x, float y, float z) { return -(x * up.x + y * up.y + z * up.z) * s; }
        @Override void emit(int tx, int ty, int tw, int th, float x, float y, float z, float ux, float uy, float uz, float vx, float vy, float vz, int c) {
            float x0 = cx + px(x, y, z), y0 = cy + py(x, y, z), a = px(ux, uy, uz), b = py(ux, uy, uz), d = px(vx, vy, vz), e = py(vx, vy, vz), det = a * e - b * d;
            if (Math.abs(det) < .05f) return;
            quads++;
            int rw = tw;
            if (det < 0) { x0 += a; y0 += b; a = -a; b = -b; tx += tw; rw = -tw; }
            var m = ctx.getMatrices();
            m.pushMatrix();
            m.mul(new Matrix3x2f(a / tw, b / tw, d / th, e / th, x0, y0));
            ctx.drawTexture(RenderPipelines.GUI_TEXTURED, ATLAS, 0, 0, tx, ty, tw, th, rw, th, 1024, (int) TH, c);
            m.popMatrix();
        }
    }
}
