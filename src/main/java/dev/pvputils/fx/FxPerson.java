package dev.pvputils.fx;

import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import static dev.pvputils.fx.FxCanvas.cl;
import static dev.pvputils.fx.FxCanvas.cos;
import static dev.pvputils.fx.FxCanvas.in;
import static dev.pvputils.fx.FxCanvas.mix;
import static dev.pvputils.fx.FxCanvas.out;
import static dev.pvputils.fx.FxCanvas.sin;

/**
 * Die Figur des Besiegten (mit seinem Skin), die beim Kill-Effekt mitspielt.
 * Eigenes Modell aus Quadern: lässt sich bewegen, verformen, zerschneiden und in Stücke zerlegen.
 */
public final class FxPerson {
    /** Wer besiegt wurde: Skin, schmale Arme, Blickrichtung (Bogenmaß), Licht. */
    public record Who(Identifier skin, boolean slim, float yaw, int light) {}

    private static final float PX = .9375f / 16, PI = 3.1415927f, TAU = PI * 2;
    /** x, y, z, Breite, Höhe, Tiefe, Skin-Ecke, Ecke der zweiten Schicht, Gelenk (alles in Pixeln) */
    private static final int[][] PARTS = {{-4, 24, -4, 8, 8, 8, 0, 0, 32, 0, 0, 24}, {-4, 12, -2, 8, 12, 4, 16, 16, 16, 32, 0, 12}, {-8, 12, -2, 4, 12, 4, 40, 16, 40, 32, -5, 22},
            {4, 12, -2, 4, 12, 4, 32, 48, 48, 48, 5, 22}, {-4, 0, -2, 4, 12, 4, 0, 16, 0, 32, -2, 12}, {0, 0, -2, 4, 12, 4, 16, 48, 0, 48, 2, 12}};

    // ------------------------------------------------------------ Figur
    private final FxCanvas g;
    float x, y, z, yaw, pitch, roll, sx = 1, sy = 1, sz = 1, piv = .95f, a = 1, white;
    int tint = 0xFFFFFF;
    /** Arme zur Seite / nach vorne, einzeln vor-zurück; Beine gegengleich, beide nach vorne, gespreizt; Kopf */
    float armS = .06f, armF, armSwing, legSwing, legF, legS, headP, headR;
    boolean lit, sink, grey;
    /** Körperteil weglassen / nur dieses zeichnen (-1 = egal) */
    int skip = -1, only = -1;
    /** Verpixelt: so viele Skin-Pixel werden zu einem Farbblock (0 = normal); Kantenlänge der Würfel, in die er zerfällt */
    int cell = 0, vox = 4;
    /** Eigene Farbe je Block bzw. Würfel */
    interface Paint { int at(int id, Vector3f c); }
    Paint paint; private int cube = -1, count;

    private FxPerson(FxCanvas g) { this.g = g; yaw = g.who.yaw; }

    private FxPerson at(Vector3f v) { x += v.x; z += v.z; y += v.y; return this; }
    private FxPerson flail(float speed, float k) { armSwing = sin(g.t * speed) * k; legSwing = cos(g.t * speed * 1.1f) * k * .7f; armS = .3f * k + .5f * k * Math.abs(sin(g.t * speed * .7f)); return this; }

    private Matrix4f part(int i) {
        int[] p = PARTS[i];
        Matrix4f m = new Matrix4f().translate(x, y, z).rotateY(yaw).scale(g.personScale).translate(0, piv, 0).rotateX(pitch).rotateZ(roll).scale(sx, sy, sz).translate(0, -piv, 0).scale(PX).translate(p[10], p[11], 0);
        switch (i) {
            case 0 -> m.rotateX(headP).rotateZ(headR);
            case 2 -> m.rotateZ(-armS).rotateX(-armF - armSwing);
            case 3 -> m.rotateZ(armS).rotateX(-armF + armSwing);
            case 4 -> m.rotateZ(-legS).rotateX(-legF + legSwing);
            case 5 -> m.rotateZ(legS).rotateX(-legF - legSwing);
            default -> {}
        }
        return m.translate(-p[10], -p[11], 0);
    }

    /** Teil-Quader: Pixelbereiche innerhalb vom Körperteil (y von unten). */
    private void box(Matrix4f m, int i, int a0, int a1, int b0, int b1, int c0, int c1, boolean over) {
        int[] p = PARTS[i]; int w = p[3], h = p[4], d = p[5], ox = p[0], u = over ? p[8] : p[6], v = over ? p[9] : p[7];
        if ((i == 2 || i == 3) && g.who.slim) { w = 3; if (i == 2) ox++; a1 = Math.min(a1, 3); }
        float e = over ? (i == 0 ? .5f : .25f) : 0, x0 = ox + a0 - (a0 == 0 ? e : 0), x1 = ox + a1 + (a1 == w ? e : 0), y0 = p[1] + b0 - (b0 == 0 ? e : 0), y1 = p[1] + b1 + (b1 == h ? e : 0), z0 = p[2] + c0 - (c0 == 0 ? e : 0), z1 = p[2] + c1 + (c1 == d ? e : 0);
        int W = a1 - a0, H = b1 - b0, D = c1 - c0;
        face(m, over, c1 == d, x0, y1, z1, x1 - x0, 0, 0, 0, y0 - y1, 0, 0, 0, 1, u + d + a0, v + d + h - b1, W, H);
        face(m, over, c0 == 0, x1, y1, z0, x0 - x1, 0, 0, 0, y0 - y1, 0, 0, 0, -1, u + 2 * d + w + (w - a1), v + d + h - b1, W, H);
        face(m, over, a0 == 0, x0, y1, z0, 0, 0, z1 - z0, 0, y0 - y1, 0, -1, 0, 0, u + c0, v + d + h - b1, D, H);
        face(m, over, a1 == w, x1, y1, z1, 0, 0, z0 - z1, 0, y0 - y1, 0, 1, 0, 0, u + d + w + (d - c1), v + d + h - b1, D, H);
        face(m, over, b1 == h, x0, y1, z0, x1 - x0, 0, 0, 0, 0, z1 - z0, 0, 1, 0, u + d + a0, v + c0, W, D);
        face(m, over, b0 == 0, x0, y0, z1, x1 - x0, 0, 0, 0, 0, z0 - z1, 0, -1, 0, u + d + w + a0, v + d - c1, W, D);
    }

    private void face(Matrix4f m, boolean over, boolean outer, float x, float y, float z, float ux, float uy, float uz, float vx, float vy, float vz, float nx, float ny, float nz, int tu, int tv, int tw, int th) {
        if (over && !outer) return;
        int c = Math.round(255 * cl(a * g.alpha)) << 24 | (outer ? tint : mix(0, tint, .6f));
        if ((c >>> 24) < 26) return;
        Vector3f n = m.transformDirection(new Vector3f(nx, ny, nz)); if (n.lengthSquared() < 1e-12f) return;
        if (cell > 1 || paint != null) { // in Farbblöcke teilen, jeder zeigt nur einen Pixel vom Skin
            n.normalize(); int k = Math.max(cell, paint != null && cube < 0 ? g.ortho ? 4 : 2 : 1); if (cell <= 1 && cube >= 0) k = 64;
            for (int i = 0; i < tw; i += k) for (int j = 0; j < th; j += k) {
                int w = Math.min(k, tw - i), h = Math.min(k, th - j), id = cube >= 0 ? cube : count++; float a = i / (float) tw, b = j / (float) th; Vector3f o = m.transformPosition(new Vector3f(x + ux * a + vx * b, y + uy * a + vy * b, z + uz * a + vz * b)), u = m.transformDirection(new Vector3f(ux, uy, uz)).mul(w / (float) tw), v = m.transformDirection(new Vector3f(vx, vy, vz)).mul(h / (float) th);
                int col = paint == null ? c : c & 0xFF000000 | paint.at(id, new Vector3f(o).add(u.x / 2 + v.x / 2, u.y / 2 + v.y / 2, u.z / 2 + v.z / 2)); if (paint != null && !outer) col = c & 0xFF000000 | mix(0, col, .7f);
                boolean one = cell > 1; g.emitSkin(o, u, v, n, one ? tu + i + w / 2 : tu + i, one ? tv + j + h / 2 : tv + j, one ? 1 : w, one ? 1 : h, col, white, lit);
            }
            return;
        }
        g.emitSkin(m.transformPosition(new Vector3f(x, y, z)), m.transformDirection(new Vector3f(ux, uy, uz)), m.transformDirection(new Vector3f(vx, vy, vz)), n.normalize(), tu, tv, tw, th, c, white, lit);
    }

    /** Ganze Figur. */
    void draw() { rows(0, 32); }
    /** Nur ein waagerechter Bereich (Pixel 0..32 von unten, in der Grundhaltung), z.B. für Schnitte. */
    void rows(int r0, int r1) {
        if (a <= .02f || sx <= .01f || sy <= .001f || !g.skins()) return;
        g.skinBegin(sink, grey); count = 0; cube = -1;
        for (int i = 0; i < 6; i++) {
            int[] p = PARTS[i]; int b0 = Math.max(0, r0 - p[1]), b1 = Math.min(p[4], r1 - p[1]);
            if (b1 <= b0 || i == skip || only >= 0 && i != only) continue;
            Matrix4f m = part(i);
            box(m, i, 0, p[3], b0, b1, 0, p[5], false);
            if (i < 2 || !g.ortho) box(m, i, 0, p[3], b0, b1, 0, p[5], true);
        }
        g.skinEnd(sink);
    }

    private interface Move { /** Verschiebung in d, Rückgabe = Größe (0 = weg) */ float at(int id, Vector3f center, Vector3f d, Quaternionf spin); }
    /** Figur in 4-Pixel-Würfel zerlegt, jeder bewegt sich nach move. */
    private void bits(Move move) {
        if (!g.skins()) return;
        g.skinBegin(sink, grey);
        int id = 0;
        for (int i = 0; i < 6; i++) {
            int[] p = PARTS[i]; Matrix4f m = part(i); Quaternionf r = m.getUnnormalizedRotation(new Quaternionf());
            int v = g.ortho ? 4 : vox, hv = v / 2;
            for (int cx = 0; cx < p[3]; cx += v) for (int cy = 0; cy < p[4]; cy += v) for (int cz = 0; cz < p[5]; cz += v) {
                if (v < 4 && cx > 0 && cx + v < p[3] && cy > 0 && cy + v < p[4] && cz > 0 && cz + v < p[5]) continue; // innen sieht man nichts
                Vector3f lc = new Vector3f(p[0] + cx + hv, p[1] + cy + hv, p[2] + cz + hv), c = m.transformPosition(new Vector3f(lc)), d = new Vector3f();
                Quaternionf spin = new Quaternionf(); float s = move.at(id++, c, d, spin); cube = id;
                if (s <= .02f) continue;
                Matrix4f q = new Matrix4f().translate(c.x + d.x, c.y + d.y, c.z + d.z).rotate(spin).rotate(r).scale(PX * g.personScale * s).translate(-lc.x, -lc.y, -lc.z);
                box(q, i, cx, cx + v, cy, cy + v, cz, cz + v, false);
                if (!g.ortho) box(q, i, cx, cx + v, cy, cy + v, cz, cz + v, true);
            }
        }
        cube = -1;
        g.skinEnd(sink);
    }

    /** Löst sich nach oben auf (q 0..1). fromTop: Kopf zuerst, sonst zufällig. */
    private void dissolve(float q, boolean fromTop) {
        if (q <= 0) { draw(); return; } if (q >= 1) return;
        bits((i, c, d, r) -> { float o = fromTop ? 1 - cl((c.y - y) / 1.9f) : g.r(i, 60), k = cl(q * 1.7f - o * .7f); d.set(g.rs(i, 61) * .45f * k, k * k * (.9f + g.r(i, 62)), g.rs(i, 63) * .45f * k); r.rotateXYZ(k * 4 * g.rs(i, 64), k * 4 * g.rs(i, 65), 0); return 1 - k; });
    }
    /** Explodiert: T = Sekunden seit dem Knall. */
    private void explode(float T, float pow, float up, float life) {
        if (T <= 0) { draw(); return; } if (T >= life) return;
        bits((i, c, d, r) -> { Vector3f v = new Vector3f(c.x - x, 0, c.z - z).mul(2.2f).add(g.rs(i, 50), 0, g.rs(i, 51)).mul(pow); float k = out(cl(T / 1.4f)) * .95f, fy = (up * (.5f + g.r(i, 52)) + (c.y - y - .9f) * pow * .7f) * T - 5.5f * T * T;
            d.set(v.x * k, Math.max(.1f - c.y, fy), v.z * k); boolean air = c.y + fy > .1f; float s = air ? T : Math.min(T, .8f); r.rotateXYZ(s * 8 * g.rs(i, 53), s * 7 * g.rs(i, 54), 0); return cl((life - T) / (life * .35f)); });
    }
    /** Fällt in sich zusammen. */
    private void crumble(float T, float life) {
        if (T <= 0) { draw(); return; } if (T >= life) return;
        bits((i, c, d, r) -> { float t = Math.max(0, T - (1 - cl((c.y - y) / 1.9f)) * .12f - g.r(i, 55) * .1f), fy = -5 * t * t; boolean gr = c.y + fy < .1f; d.set(g.rs(i, 56) * Math.min(t, .6f) * .7f, Math.max(.1f - c.y, fy), g.rs(i, 57) * Math.min(t, .6f) * .7f); if (!gr) r.rotateX(t * 3 * g.rs(i, 58)); return cl((life - T) / (life * .4f)); });
    }
    /** Wird Stück für Stück zu einem Punkt gezogen. */
    private void suck(float q, float tx, float ty, float tz, float swirl) {
        if (q <= 0) { draw(); return; } if (q >= 1) return;
        bits((i, c, d, r) -> { float k = cl(q * 1.6f - g.r(i, 59) * .6f), e = k * k, w = swirl * e; float dx = c.x - tx, dz = c.z - tz, m = 1 - e; d.set(tx + (dx * cos(w) - dz * sin(w)) * m - c.x, (ty - c.y) * e, tz + (dx * sin(w) + dz * cos(w)) * m - c.z); r.rotateXYZ(k * 5, k * 4, 0); return 1 - e * .9f - (k >= 1 ? 1 : 0); });
    }
    /** Jeder Streifen (rows Pixel hoch) einzeln verschoben. */
    private interface Slice { boolean at(int i, FxPerson p); }
    private void slices(int px, Slice f) { float ox = x, oy = y, oz = z, or = roll, op = pitch, oa = a; for (int i = 0; i * px < 32; i++) { x = ox; y = oy; z = oz; roll = or; pitch = op; a = oa; if (f.at(i, this)) rows(i * px, Math.min(32, i * px + px)); } x = ox; y = oy; z = oz; roll = or; pitch = op; a = oa; }

    // ------------------------------------------------------------ Was passiert mit der Figur?

    /** In der Menü-Vorschau erst nach dem Effekt zeichnen (steht davor). */
    static boolean after(String key) { return switch (key) { case "sensenmann", "zeitstopp", "totenkopf", "vampir", "hologramm", "matrix", "ketten", "blasen", "kroenung", "energie", "galaxie", "lotus", "rosen", "disco", "prisma" -> true; default -> false; }; }

    /** Vorschau: Effekt liegt teils hinter, teils vor der Figur. */
    static boolean split(String key) { return switch (key) { case "hai", "kraken", "guillotine", "kanone", "schatten", "medusa", "hoellentor", "totemfail", "treibsand", "zug", "ballon", "schachmatt", "pixelportal", "synthwave" -> true; default -> false; }; }

    static void draw(FxCanvas g, String key) {
        FxPerson p = new FxPerson(g); float t = g.t, shake = sin(t * 55) * .018f;
        switch (key) {
            // ---- Kill-Effekte
            case "sensenmann" -> { // zittert, wird in der Mitte durchgeschnitten, die Seele steigt zum Sensenmann auf
                p.at(g.near(.95f)); p.headP = -.25f * g.seg(0, .5f); p.armF = .9f * out(g.seg(.5f, .9f)); p.x += t < 1.35f ? shake : 0; float c = t - 1.36f;
                if (c <= 0) { p.draw(); break; }
                float q = cl(c / .75f), al = cl((2.9f - t) / .4f), x0 = p.x, z0 = p.z; Vector3f r = g.right; p.a = al;
                p.pitch = in(cl((c - .35f) / .5f)) * 1.45f; p.piv = .1f; p.rows(0, 14); // Beine kippen später um
                p.piv = .82f; p.pitch = 0; p.x = x0 + r.x * out(q) * .75f; p.z = z0 + r.z * out(q) * .75f; p.y = -Math.min(.72f, q * q * .95f); p.roll = 0; p.pitch = -out(q) * 1.4f; p.rows(14, 32);
                FxPerson s = new FxPerson(g); float u = g.seg(1.6f, 2.9f); s.at(g.near(.95f - u * .7f)); s.y = u * 1.5f; s.tint = g.c2; s.lit = s.grey = true; s.a = .75f * sin(u * PI); s.armS = .5f; s.legSwing = sin(t * 5) * .2f; s.sx = s.sy = s.sz = 1 - u * .5f; s.draw();
            }
            case "ko" -> { // bekommt eine Faust ab, fliegt im Bogen weg, liegt am Boden und hat Sternchen über dem Kopf
                float h = .3f, q = cl((t - h) / .75f); Vector3f v = g.near(-1).mul(out(q) * 1.7f); p.at(v); p.yaw = g.yawToCam();
                if (q <= 0) { p.x += shake; p.draw(); break; }
                p.y = sin(q * PI) * 1.25f - (q >= 1 ? 0 : 0); p.pitch = -(out(q) * (TAU + PI / 2)); p.flail(18, q < 1 ? .9f : 0); if (q >= 1) { p.armS = 1.2f; p.legS = .25f; } p.y += q >= 1 ? -.82f : -.82f * q; p.a = cl((g.dur - t) / .35f); p.draw();
                if (q >= 1) for (int i = 0; i < 5; i++) { float w = i * 1.257f + t * 6; g.bill(FxCanvas.Sp.STAR, v.x * 1.55f + cos(w) * .35f, .55f, v.z * 1.55f + sin(w) * .35f, .1f, .1f, w, 0xFFE14D, p.a); }
            }
            case "meteor" -> { // reißt die Arme hoch, wird getroffen und verkohlt weggesprengt
                float h = .75f; p.headP = -.55f * out(g.seg(0, .2f)); p.armS = 2.6f * out(g.seg(.1f, .35f)); p.x += shake * 1.5f; p.legSwing = sin(t * 30) * .12f; if (t > h) { p.tint = mix(0xFF9040, 0x2A1C18, cl((t - h) * 2.5f)); p.white = cl(1 - (t - h) * 8); } p.explode(t - h, 1.9f, 6, 1.7f);
            }
            case "grabstein" -> { // fällt um, versinkt im Boden, der Geist steigt aus dem Grab
                float q = in(g.seg(.05f, .45f)); p.yaw = g.yawToCam(); p.piv = 0; p.pitch = q * PI / 2; p.y = q * .12f - in(g.seg(.5f, .95f)) * .5f; p.at(g.near(.5f)); p.armS = q * .7f; p.sink = true; if (t < 1) p.draw();
                float u = g.seg(1.1f, 3.5f); if (u > 0 && u < 1) { FxPerson s = new FxPerson(g); s.yaw = g.yawToCam() + sin(t) * .3f; s.at(g.near(.3f)); s.x += sin(t * 2.5f) * .15f; s.y = .5f + u * 2.2f; s.tint = mix(g.c2, 0xFFFFFF, .45f); s.lit = s.grey = true; s.a = .8f * sin(u * PI); s.armF = .5f + .2f * sin(t * 3); s.legF = -.35f; s.roll = sin(t * 2.5f) * .12f; s.draw(); }
            }
            case "drache" -> { // der Drache schnappt ihn und trägt ihn nach oben
                float gr = g.seg(.1f, .5f), head = .5f + t * 1.02f; Vector3f h = FxLibrary.path(head), h2 = FxLibrary.path(head + .06f), d = new Vector3f(h2).sub(h).normalize(); Vector3f to = new Vector3f(h).add(d.x * .55f, d.y * .55f - .95f, d.z * .55f);
                p.x = to.x * gr; p.y = Math.max(0, to.y * gr); p.z = to.z * gr; p.roll = gr * 1.35f; p.flail(20, gr); p.tint = mix(0xFFFFFF, mix(g.c1, 0xFFFFFF, .3f), g.seg(1.2f, 2.6f)); p.dissolve(g.seg(2.5f, 3.5f), false);
            }
            case "hammer" -> { // schaut hoch, dann platt wie ein Pfannkuchen
                float h = .53f; p.headP = -.5f * out(g.seg(0, .2f)); p.armS = 2.5f * out(g.seg(.05f, .3f)); p.piv = 0;
                if (t > h) { float q = (float) Math.exp(-(t - h) * 7) * cos((t - h) * 32) * .05f; p.sy = .045f + Math.abs(q); p.sx = p.sz = 2.1f + q * 4; p.headP = 0; p.armS = .9f; p.legS = .35f; p.y = .03f; p.a = cl((g.dur - t) / .5f); } p.draw();
            }
            case "orbital" -> { // schwebt im Zielkreuz, wird vom Strahl zerlegt
                float q = out(g.seg(.2f, 1)); p.y = q * .55f; p.armS = .1f + q * 1.35f; p.headP = -.6f * q; p.legS = .15f * q; p.x += shake * q; float e = t - 1.05f; if (e > 0) { p.white = 1; p.tint = 0xFFC0B0; p.lit = true; } p.dissolve(cl(e / .8f), true);
            }
            case "atompilz" -> { p.armF = 1.5f * out(g.seg(0, .1f)); if (t > .1f) { p.tint = mix(0xFFB060, 0x1C1614, cl(t * 2)); p.white = cl(1 - t * 2); } p.explode(t - .12f, 2.6f, 7, 1.9f); }
            case "geisterhaende" -> { // wird nach unten gezogen, streckt noch die Hand raus
                float q = in(g.seg(1.1f, 2.65f)); p.x += sin(t * 34) * .03f * g.seg(.4f, .8f); p.y = -q * 2.15f; p.armS = 2.7f * out(g.seg(.8f, 1.4f)); p.headP = -.5f * g.seg(.5f, 1); p.roll = sin(t * 9) * .08f; p.tint = mix(0xFFFFFF, g.c1, .55f * g.seg(.5f, 2)); p.sink = true; if (q < 1) p.draw();
            }
            case "vulkan" -> { // wird aus dem Krater geschossen und verglüht
                float up = out(g.seg(0, .4f)) * .78f, q = cl((t - .75f) / 1.3f); p.y = up + (q > 0 ? 4 * 2.6f * q * (1 - q) : 0); p.x += shake; if (q <= 0) { p.headP = .4f; p.armS = 1 * g.seg(.3f, .7f); p.tint = mix(0xFFFFFF, 0xFF7A40, g.seg(.3f, .75f)); p.draw(); break; }
                p.x += q * .9f; p.pitch = q * 9; p.flail(24, 1); p.tint = mix(0xFF9A50, 0x241A16, q); p.lit = q < .5f; p.dissolve(cl(q * 1.6f - .6f), false);
                for (int i = 0; i < 7; i++) g.bill(FxCanvas.Sp.FLAME, p.x + g.rs(i + (int) (t * 20), 1) * .3f, p.y + .5f + g.r(i + (int) (t * 20), 2) * .9f, p.z + g.rs(i + (int) (t * 20), 3) * .3f, .2f, .34f, 0, g.col(g.r(i, 4)), 1 - q);
            }
            case "zeitstopp" -> { // wird langsamer, friert ein, zerspringt mit der Uhr
                float stop = 1.9f, run = Math.min(t, stop), w = run * (1 - run / stop * .5f); p.at(g.near(.45f)); p.yaw = g.yawToCam(); p.y = .45f * out(g.seg(0, .6f)); p.armSwing = sin(w * 11) * .9f; p.legSwing = -sin(w * 11) * .8f; p.roll = sin(w * 4) * .12f; if (t > stop) { p.tint = mix(0xFFFFFF, g.c2, .75f); p.lit = p.grey = true; p.white = cl(1 - (t - stop) * 5); } p.explode(t - stop - .36f, 1.3f, 2.2f, .95f);
            }
            case "glitch" -> { // Streifen verrutschen, Farb-Doppelbilder, dann weg
                float di = g.seg(1.3f, 2.3f); int fr = (int) (t * 15); Vector3f r = g.right; int[] cs = {g.c1, g.c2, 0xFFFFFF};
                for (int c = 0; c < 3; c++) { FxPerson s = new FxPerson(g); s.tint = cs[c]; s.a = c == 2 ? 1 : .55f; s.lit = s.grey = c < 2; float base = c == 0 ? -.09f : c == 1 ? .09f : 0; int cc = c; s.at(g.near(c == 2 ? 0 : -.06f));
                    s.slices(4, (i, q) -> { if (g.r(i + fr * 9, 20) < di * 1.2f) return false; float j = (g.r(i + fr * 13, 21) > .62f ? g.rs(i + fr * 5, 22 + cc) * (.2f + di * .9f) : 0) + base; q.x += r.x * j; q.z += r.z * j; return true; }); }
            }
            case "rosen" -> { // die Ranken fesseln ihn, er zerfällt zu Blüten
                p.y = .12f * g.seg(.3f, 1.2f); p.armS = .03f; p.headR = .35f * g.seg(.5f, 1.4f); p.x += shake * (1 - g.seg(.4f, 1)); p.tint = mix(0xFFFFFF, mix(g.c1, 0xFFFFFF, .35f), g.seg(.7f, 1.5f)); p.dissolve(g.seg(1.35f, 2.3f), true);
            }
            case "vampir" -> { // schwebt hoch, wird ausgesaugt und blass, löst sich in Fledermäuse auf
                float q = out(g.seg(.1f, 1.1f)); p.at(g.near(.5f)); p.y = q * .75f; p.pitch = -q * .5f; p.headP = -q * .7f; p.armS = .1f + q * .9f; p.armF = -q * .4f; p.legF = -.3f * q; p.x += shake * q; p.tint = mix(mix(0xFFFFFF, 0xB9BFCC, q), 0x401020, g.seg(1.1f, 1.7f)); p.dissolve(g.seg(1.5f, 2.4f), false);
            }
            case "hai" -> { // sieht die Flosse kreisen, wird verschluckt
                float y = FxLibrary.sharkY(t), H = 1.9f * g.personScale; p.yaw = g.yawToCam(); p.headP = .35f * g.seg(.1f, .4f); p.yaw += sin(t * 5.2f) * .5f * g.seg(.1f, .4f) * (1 - g.seg(.9f, 1)); p.x += t < 1 ? shake * g.seg(.2f, .8f) : 0;
                if (t > 1) { p.armS = 2.4f * out(g.seg(1, 1.15f)); p.legSwing = sin(t * 30) * .5f; p.headP = -.3f; p.y = Math.max(0, y - .12f - H * .52f); } if (t > 1.33f) { float q = g.seg(1.33f, 1.42f); p.sx = p.sy = p.sz = 1 - q; } p.draw(); }
            case "kraken" -> { // gepackt, herumgeschleudert, auf den Boden geknallt und runtergezogen
                Vector3f v = FxLibrary.krakenPos(g); float w = (t - 1.25f) * 7.5f, sw = g.seg(1.25f, 1.5f) * (1 - g.seg(2.2f, 2.36f)); p.yaw = g.yawToCam(); p.at(v); p.x += t < .85f ? shake * g.seg(.3f, .7f) : 0; p.headP = t < .85f ? -.4f * g.seg(.2f, .5f) : 0; p.roll = -cos(w) * .9f * sw; if (t > .85f) p.flail(17, g.seg(.85f, 1.1f)); p.sink = true;
                if (t > 2.36f) { float q = (float) Math.exp(-(t - 2.36f) * 7); p.piv = 0; p.sy = 1 - .55f * q; p.sx = p.sz = 1 + .4f * q; p.white = q * .6f; p.armS = 2.6f; p.armSwing = 0; } p.tint = mix(0xFFFFFF, 0x4A7A88, g.seg(2.6f, 3)); if (t < 3.2f) p.draw(); }
            case "guillotine" -> { // wird aufs Brett gelegt, Kopf ab, der Kopf rollt weg
                float q = in(g.seg(.1f, .45f)), T = t - 1.32f, ps = g.personScale; p.yaw = g.yaw0; Vector3f b = FxLibrary.loc(p.yaw, 0, 0, -24 * PX * ps); p.x = b.x; p.z = b.z; p.y = q * (FxLibrary.NECK - .02f); p.piv = 0; p.pitch = q * PI / 2; p.armS = .03f; p.legSwing = t < 1.3f ? sin(t * 26) * .25f * g.seg(.5f, .8f) : 0; p.headP = -1.42f * g.seg(.4f, .6f); p.headR = T < 0 ? sin(t * 20) * .12f * g.seg(.5f, .8f) : 0;
                if (T <= 0) { p.draw(); break; } p.a = 1; float gone = g.seg(2.35f, 3); if (gone > 0) { p.a = 1 - gone; } p.rows(0, 24);
                FxPerson h = new FxPerson(g); float rad = 4 * PX * ps, fall = FxLibrary.NECK - 4.6f * T * T, land = .33f, L = Math.max(0, T - land), roll = 1.35f * out(cl(L / .95f)); h.piv = 28 * PX; Vector3f c = FxLibrary.loc(g.yaw0, roll, 0, 4 * PX * ps + .5f * out(cl(T / .5f))); h.yaw = g.yaw0; h.x = c.x; h.z = c.z; h.y = Math.max(rad + (L > 0 ? .22f * Math.abs(sin(L * 9)) * (float) Math.exp(-L * 5) : 0), fall) - h.piv * ps; h.pitch = .47f * (1 - cl(T / .3f)); h.roll = -roll / rad * .92f; h.a = 1 - gone; h.rows(24, 32); }
            case "kanone" -> { // springt ins Rohr, schaut raus, wird in den Himmel geschossen
                float q = g.seg(.35f, .85f), T = t - FxLibrary.FIRE; p.yaw = g.yawToCam(); p.piv = 0; Vector3f in = FxLibrary.barrel(g, .8f);
                if (T <= 0) { p.x = in.x * q; p.z = in.z * q; p.y = in.y * q + sin(q * PI) * 1.35f; p.roll = -(PI / 2 - FxLibrary.TILT) * q; p.armS = q < 1 ? .06f + 2.4f * q * (1 - q) * 2 : 2.95f; p.legSwing = sin(q * PI) * .6f; if (q >= 1) { p.headR = sin(t * 9) * .3f; p.y += t > 1.2f ? shake : 0; } p.draw(); break; }
                if (T > .9f) break; p.at(FxLibrary.flight(g, T + .95f * g.personScale / 5.6f)); p.y -= .95f * g.personScale; p.piv = .95f; p.roll = -(PI / 2 - FxLibrary.TILT) - T * 7; p.pitch = T * 3; p.flail(26, 1); p.sx = p.sy = p.sz = 1 - .8f * T / .9f; p.tint = mix(0x5A5048, 0xFFFFFF, T * 2); p.draw(); }
            case "schatten" -> { // sein eigener Schatten steht auf und ersticht ihn
                Vector3f r = FxLibrary.rh(g); float hit = g.seg(1.56f, 1.62f), up = g.seg(.65f, 1.15f), ps = g.personScale, out2 = g.seg(2.7f, 3.3f); p.yaw = g.yawToCam() + .5f * g.seg(.8f, 1.2f); p.headP = .3f * g.seg(.1f, .5f) * (1 - g.seg(.7f, 1)); p.x += t > .8f && t < 1.5f ? shake : 0; p.armS = .06f + .5f * hit; p.headP += -.45f * hit; p.legF = -.12f * hit; p.y = .06f * hit;
                p.white = hit * cl(1 - (t - 1.62f) * 4); p.tint = mix(0xFFFFFF, mix(g.c1, 0, .55f), g.seg(1.7f, 2.3f)); p.dissolve(g.seg(2.05f, 3), false);
                FxPerson s = new FxPerson(g); Vector3f v = FxLibrary.shadowPos(g); float gr = out(g.seg(.1f, .65f)); s.tint = 0x0C0714; s.lit = true; s.a = .96f * (1 - out2);
                if (up <= 0) { if (gr <= .02f) break; s.piv = 0; s.yaw = (float) Math.atan2(r.x, r.z); s.pitch = PI / 2; s.sz = .02f; s.sy = gr; s.y = .05f; s.x = r.x * .1f; s.z = r.z * .1f; s.draw(); break; } // liegt als Schatten am Boden
                s.piv = 0; s.yaw = (float) Math.atan2(-r.x, -r.z); s.x = v.x; s.z = v.z; float e = back(up); s.pitch = -(1 - e) * PI / 2; s.sz = Math.max(.05f, cl(up * 1.4f)); float st = out(g.seg(1.46f, 1.6f)); s.armF = 1.5f * g.seg(1, 1.3f) - .75f * g.seg(1.2f, 1.42f) * (1 - st); s.armS = -.12f; s.legSwing = .5f * st; s.draw(); if (up < 1) break;
                Vector3f f = new Vector3f(r).mul(-1), hd = new Vector3f(v).add(0, 28.3f * PX * ps, 0).add(new Vector3f(f).mul(4.4f * PX * ps)), n = g.near(1); for (int k = -1; k <= 1; k += 2) { Vector3f o = new Vector3f(f).cross(0, 1, 0).mul(k * 2 * PX * ps); g.dot(hd.x + o.x, hd.y, hd.z + o.z, .085f, g.c2, 1 - out2); }
                Vector3f o = new Vector3f(n).mul(4.6f * PX * ps); g.dot(hd.x - f.x * 1.6f * PX * ps + o.x * .9f, hd.y, hd.z - f.z * 1.6f * PX * ps + o.z * .9f, .07f, g.c2, 1 - out2);
                float ar = s.armF, len = 10 * PX * ps, hy = 22 * PX * ps - cos(ar) * len; Vector3f a = new Vector3f(v).add(new Vector3f(f).mul(sin(ar) * len)).add(0, hy, 0), d = new Vector3f(f).mul(sin(ar + .12f)).add(0, -cos(ar + .12f), 0); float draw = g.seg(1.05f, 1.3f) * (1 - out2), l = 1.3f * draw; if (draw > .02f) { g.beam(a.x, a.y, a.z, a.x + d.x * l, a.y + d.y * l, a.z + d.z * l, .2f, g.c1, .8f); g.beam(FxCanvas.Sp.SWORD, a.x - d.x * .2f, a.y - d.y * .2f, a.z - d.z * .2f, a.x + d.x * l, a.y + d.y * l, a.z + d.z * l, .34f, mix(g.c1, 0xFFFFFF, .55f), 1 - out2); } }
            case "medusa" -> { // hält die Hände vors Gesicht, wird von unten nach oben zu Stein und zerbröckelt
                float s = g.seg(.95f, 1.7f), sc = out(g.seg(.6f, .95f)); p.yaw = g.yawToCam() - .75f * out(g.seg(.3f, .6f)); p.armF = 2.05f * sc; p.armS = -.2f * sc; p.armSwing = .25f * sc; p.headP = -.25f * sc; p.legSwing = -.35f * sc; p.x += t > .5f && t < 1.3f ? shake * (1 - s) : 0; int k = Math.round(s * 32);
                if (t > 2.3f) { p.grey = true; p.tint = 0x9C9A92; p.crumble(t - 2.3f, 1); break; }
                if (k < 32) p.rows(k, 32); if (k > 0) { p.grey = true; p.tint = 0x9C9A92; p.rows(0, k); } }
            case "hoellentor" -> { // Ketten zerren ihn durch das Tor
                float q = g.seg(1.4f, 2.5f), fear = g.seg(.3f, .7f), pull = out(g.seg(1.2f, 1.5f)); if (t > 2.68f) break; p.yaw = g.yawToCam(); p.at(FxLibrary.gatePos(g)); p.x += shake * fear; p.piv = 0; p.pitch = .32f * pull + sin(t * 16) * .06f * pull; p.armS = .1f + .5f * fear * (1 - pull) + 1.25f * pull; p.armSwing = sin(t * 19) * .25f * pull; p.legSwing = sin(t * 15) * .55f * pull; p.headR = sin(t * 11) * .2f * fear; p.tint = mix(0xFFFFFF, mix(g.c1, 0x40100A, .35f), in(q)); p.draw(); }
            case "totemfail" -> { // freut sich, das Totem zerbricht, er kippt um
                float T = t - 1.2f, joy = out(g.seg(.3f, .5f)) * (1 - out(g.seg(1.22f, 1.4f))), fall = in(g.seg(1.7f, 2.05f)); p.yaw = g.yawToCam(); p.armS = .06f + 2.5f * joy + .9f * fall; p.y = joy * .18f * Math.abs(sin(t * 11)); p.headP = -.35f * joy - .5f * g.seg(1.2f, 1.35f) * (1 - fall); p.white = T > 0 ? cl(1 - T * 4) * .8f : t < .35f ? .5f * sin(t * 9) : 0; p.piv = 0; p.pitch = -fall * PI / 2; p.y += fall * .12f; p.legS = .2f * fall; p.x += T > 0 && fall <= 0 ? shake : 0; p.at(g.near(.5f * fall)); p.dissolve(g.seg(2.35f, 2.95f), false); }
            case "treibsand" -> { // zappelt, versinkt, am Ende winkt nur noch die Hand
                float ps = g.personScale, up = g.seg(1.45f, 1.75f), w = g.seg(.35f, .7f) * (1 - up); p.yaw = g.yawToCam() + .25f * sin(t * 7) * w; p.sink = true; p.y = -FxLibrary.sandDepth(g); p.x += sin(t * 13) * .03f * w; p.roll = sin(t * 9) * .09f * w; p.headP = -.45f * g.seg(1.2f, 1.7f); p.headR = sin(t * 11) * .15f * w;
                p.armS = .1f + 1.25f * w + .15f * up; p.armF = up * PI / 2 + .5f * w; p.armSwing = up * PI / 2 + sin(t * 17) * .8f * w; p.legSwing = sin(t * 14) * .5f * w; p.skip = up >= 1 ? 2 : -1; if (t < 2.5f) p.draw(); if (up < 1) break;
                p.skip = -1; p.only = 2; p.y += .78f * ps * out(g.seg(1.85f, 2.35f)) - .95f * ps * in(g.seg(2.8f, 3.15f)); p.roll = 0; p.armS = .12f + sin(t * 14) * .38f * g.seg(1.9f, 2.2f); p.sx = p.sz = 1 + .3f * g.seg(1.9f, 2.3f); if (t < 3.15f) p.draw(); }
            case "zug" -> { // sieht den Zug kommen, klebt vorne dran und fährt mit durchs Portal
                float X = FxLibrary.trainFront(t), fear = g.seg(.35f, .6f); Vector3f r = FxLibrary.rh(g); if (X < -.15f) { p.yaw = g.yawToCam() - 1.15f * out(g.seg(.3f, .5f)); p.headP = -.1f * fear; p.armS = .06f + .3f * fear; p.armF = 1.25f * out(g.seg(.75f, .95f)); p.x += shake * fear; p.legSwing = sin(t * 24) * .4f * g.seg(.85f, .95f); p.draw(); break; }
                float hit = cl((X + .15f) / .5f), gone = cl((X - FxLibrary.RAIL + .75f) / .7f); if (gone >= 1) break; p.yaw = g.yawToCam() - 1.15f * (1 - hit); p.at(new Vector3f(r).mul(X + .2f).add(g.near(.28f))); p.y = .42f * out(hit); p.white = cl(1 - (t - 1.38f) * 6) * .8f; p.roll = .28f * hit; p.flail(30, 1); p.armS = 1.5f; p.legF = -.2f; p.sx = (1 - .35f * hit) * (1 - gone * .9f); p.sy = p.sz = 1 - gone * .6f; p.draw(); }
            case "ballon" -> { // wird aufgepumpt, saust herum und platzt
                float I = FxLibrary.puff(t), T = t - FxLibrary.POP, fly = g.seg(FxLibrary.LET_GO, 2.3f), fz = fly > 0 && fly < 1 ? 1 : 0, sw = g.seg(2.3f, FxLibrary.POP); p.yaw = g.yawToCam(); p.at(FxLibrary.balloonPos(g, t)); p.sx = p.sz = 1 + .72f * I; p.sy = 1 + .14f * I; p.armS = .06f + 1.35f * Math.min(1, I); p.legS = .5f * Math.min(1, I); p.headP = -.15f * I;
                p.armSwing = sin(t * 22) * .5f * (.35f + fz) * cl(I * 3); p.legSwing = sin(t * 19) * .3f * cl(I * 3); p.roll = fly * TAU * 4 + sin(t * 45) * .06f * sw; p.pitch = sin(fly * TAU * 3) * .5f; p.tint = mix(0xFFFFFF, mix(g.c1, 0xFFFFFF, .25f), .5f * sw); p.white = T > 0 ? cl(1 - T * 6) : 0; p.explode(T, 1.25f, 2.6f, .75f); }
            case "schachmatt" -> { // wird zum König aus Elfenbein, die Dame schmeißt ihn um
                float s = g.seg(.45f, 1), ph = FxLibrary.kingTilt(g), ps = g.personScale; p.yaw = g.yawToCam(); p.piv = 0; Vector3f v = FxLibrary.king(g, 0, FxLibrary.KB * ps * back(g.seg(.4f, .65f)), ph); p.at(v); p.roll = ph; p.armS = .06f + .25f * g.seg(.2f, .4f) * (1 - s); p.headR = sin(t * 14) * .15f * g.seg(.2f, .4f) * (1 - s); int k = Math.round(s * 32);
                if (k < 32) p.rows(k, 32); p.grey = true; p.tint = mix(g.c1, 0xFFFFFF, .15f); p.white = t > 1 ? cl(1 - (t - 1) * 5) * .7f : 0; if (t > 2.75f) p.dissolve(g.seg(2.75f, 3.3f), false); else if (k > 0) p.rows(0, k); }
            // ---- große Effekte
            case "blitz" -> { float q = g.seg(0, .7f); p.armS = q < 1 ? 1.3f : .3f; p.legS = q < 1 ? .3f : 0; p.x += shake * 2 * (1 - q); boolean fl = q < 1 && (int) (t * 22) % 2 == 0; p.white = fl ? 1 : 0; p.lit = fl; p.tint = fl ? 0xFFFFFF : mix(0x8090B0, 0x1D1D22, q); p.crumble(t - .85f, .9f); }
            case "magie" -> { float q = out(g.seg(.2f, 1.5f)); p.y = q * 1.05f; p.yaw += in(g.seg(0, 2.4f)) * 14; p.armS = .1f + q * 1.45f; p.headP = -.35f * q; p.tint = mix(0xFFFFFF, g.c1, .65f * g.seg(1, 2.3f)); p.lit = t > 1.4f; p.white = cl((t - 2) * 2); p.dissolve(g.seg(2.25f, 2.9f), false); }
            case "seele" -> { // Körper fällt um, die Seele mit Flügeln steigt auf
                float q = in(g.seg(0, .5f)); p.piv = 0; p.pitch = -q * PI / 2; p.y = q * .12f; p.armS = .06f + q * .5f; p.a = cl((1.9f - t) / .6f); p.draw();
                FxPerson s = new FxPerson(g); s.yaw = g.yawToCam(); s.at(g.near(.1f)); s.y = in(g.seg(.3f, 3.4f)) * 3.2f + g.seg(0, 1) * .25f; s.tint = mix(g.c1, 0xFFFFFF, .65f); s.lit = true; s.a = .8f * g.fade(.5f, .8f); s.armS = .35f; s.armF = .25f; s.legF = -.15f; s.headP = -.25f; s.draw(); }
            case "schwarzesloch" -> { // kreist um das Loch, wird langgezogen und verschluckt
                float q = g.seg(.15f, 1.9f), rr = 1.75f * out(cl(q * 3.2f)) * (1 - in(q)), w = q * q * 13 + 1; p.x = cos(w) * rr; p.z = sin(w) * rr; p.y = (1.25f - .95f) * out(cl(q * 3)) + (1 - q) * .2f * sin(t * 6); p.flail(16, cl(q * 4)); p.yaw = -w; p.pitch = q * 5; float s = 1 - in(q) * .92f; p.sx = p.sz = s * (1 - .55f * q); p.sy = s * (1 + 1.3f * q * (1 - q) * 2); p.tint = mix(0xFFFFFF, g.c1, q * .8f); if (q < 1) p.draw(); }
            case "supernova" -> { float q = g.seg(0, .35f); p.armS = q * 1.2f; p.white = q; p.lit = true; p.sx = p.sy = p.sz = 1 - .35f * q; p.tint = mix(0xFFFFFF, g.c1, q); if (t > .35f) { p.white = cl(1 - (t - .35f) * 2.5f); p.tint = mix(g.c1, 0x503020, g.seg(.6f, 1.6f)); } p.explode(t - .35f, 2.7f, 4.5f, 1.6f); }
            case "sakura" -> { float q = g.seg(.1f, 1.6f); p.y = out(q) * .7f; p.yaw += t * t * 3.2f; p.armS = .1f + 1.1f * out(q); p.headP = -.3f * q; p.tint = mix(0xFFFFFF, mix(g.c1, 0xFFFFFF, .2f), g.seg(.8f, 1.8f)); p.dissolve(g.seg(1.5f, 3.2f), true); }
            case "eis" -> { // eingefroren, zerspringt
                float fr = g.seg(.05f, .4f); p.armF = .8f * fr; p.armSwing = .4f * fr; p.legSwing = .15f * fr; p.x += t < .35f ? shake : 0; p.tint = mix(0xFFFFFF, mix(g.c1, 0xFFFFFF, .15f), fr); p.grey = fr > .5f; p.white = .5f * sin(fr * PI); p.explode(t - 1.85f, 1.7f, 3, .95f);
                if (t < 1.85f) for (int k = 0; k < 2; k++) g.cube(0, .98f * g.personScale, 0, (.5f + k * .02f) * g.personScale * fr, 1.02f * g.personScale * fr, (.42f + k * .02f) * g.personScale * fr, new Quaternionf().rotateY(p.yaw), g.lite(.4f), .55f * fr, false); }
            case "schwerter" -> { float hit = g.seg(1.3f, 1.36f), kn = out(g.seg(.3f, .8f)); p.legF = -kn * 1.1f; p.y = -kn * .28f; p.pitch = kn * .15f; p.headP = -.5f * kn * (1 - hit) + .6f * hit; p.armS = .1f + .7f * kn; p.x += t < 1.3f ? shake : 0; p.tint = mix(0xFFFFFF, g.c1, .7f * hit); p.white = hit * cl(1 - (t - 1.36f) * 3); p.sink = true; p.dissolve(g.seg(1.7f, 2.7f), true); }
            case "totenkopf" -> { // wird in den Mund gesaugt
                p.at(g.near(.9f)); Vector3f m = g.near(.12f); p.x += shake * g.seg(.2f, .6f); p.y = .1f * g.seg(.4f, .9f); p.pitch = -.3f * g.seg(.4f, 1); p.armS = .1f + 1.1f * g.seg(.4f, .9f); p.tint = mix(0xFFFFFF, g.c1, .7f * g.seg(.4f, 1.1f)); p.suck(g.seg(.95f, 2), m.x, .98f, m.z, 1.5f); }
            case "galaxie" -> { float q = out(g.seg(0, 1)); p.y = q * .4f; p.pitch = -q * 1.1f; p.yaw -= t * 1.1f; p.armS = .1f + 1.2f * q; p.legS = .3f * q; p.tint = mix(0xFFFFFF, mix(g.c1, 0x101040, .3f), g.seg(.4f, 1.4f)); p.lit = t > .8f; p.suck(g.seg(1.5f, 3), 0, 1.3f, 0, 7); }
            case "himmelsstrahl" -> { float q = in(g.seg(.35f, 2.3f)); p.y = q * 9 + .15f * g.seg(.16f, .4f); p.armS = .1f + 1.3f * g.seg(.2f, .7f); p.headP = -.7f * g.seg(.2f, .6f); p.yaw += t * 1.5f; p.white = .35f + .3f * q; p.lit = true; p.a = cl((2.4f - t) / .5f); p.draw(); }
            case "schmetterlinge" -> { p.armS = .1f + .9f * g.seg(0, .6f); p.headP = -.3f * g.seg(0, .5f); p.y = .2f * g.seg(0, 1); p.tint = mix(0xFFFFFF, g.col(.5f + .5f * sin(t * 4)), .6f * g.seg(.2f, 1.2f)); p.dissolve(g.seg(.6f, 2.8f), false); }
            case "matrix" -> { // wird zu Code, Streifen für Streifen von oben gelöscht
                float gr = g.seg(.2f, .8f); int fr = (int) (t * 14); p.tint = mix(0xFFFFFF, g.c1, gr * .85f); p.lit = p.grey = gr > .5f; p.y = .15f * gr; p.armS = .06f + .5f * gr; float del = g.seg(1.1f, 2.5f); Vector3f r = g.right; p.slices(2, (i, q) -> { if (i / 16f > 1 - del) return false; if (i / 16f > .88f - del && g.r(i + fr, 1) > .5f) { float j = g.rs(i + fr, 2) * .25f; q.x += r.x * j; q.z += r.z * j; } return true; }); }
            case "zerbersten" -> { p.white = t < .42f ? (.5f + .5f * sin(t * 40)) * .8f : cl(1 - (t - .42f) * 5); p.x += t < .42f ? shake * 1.6f : 0; p.armS = .06f + .5f * g.seg(0, .42f); p.explode(t - .42f, 2, 5.2f, 1.9f); }
            case "tornado" -> { // wirbelt hoch und wird rausgeschleudert
                float q = g.seg(.2f, 2.1f), w = q * q * 22, rr = .12f + q * q * 1.15f; p.x = cos(w) * rr * cl(q * 4); p.z = sin(w) * rr * cl(q * 4); p.y = q * 2.4f; p.yaw += w * 1.4f; p.pitch = q * 7; p.flail(20, cl(q * 3)); float th = g.seg(2.1f, 2.9f); if (th > 0) { p.at(g.near(-th * 3.2f)); p.y += th * 1.2f - th * th * 3; p.pitch += th * 8; p.a = cl((1 - th) * 3); } p.draw(); }
            case "herzschlag" -> { float bt = Math.max(0, sin(t * 8.4f)); p.at(g.near(.5f)); p.y = .3f * out(g.seg(0, .5f)); p.armS = .1f + .8f * out(g.seg(0, .4f)) + .12f * bt; p.legS = .15f; p.headR = .2f * sin(t * 4); p.sx = p.sz = 1 + .06f * bt; p.tint = mix(0xFFFFFF, g.c1, .5f * g.seg(.2f, 1.2f)); p.explode(t - 1.5f, 1.8f, 3.4f, 1.1f); }
            case "feuerwerk" -> { // fliegt als Rakete hoch und explodiert
                float up = g.seg(0, .45f); p.y = out(up) * 2.2f - .4f * up; p.armS = up > 0 ? 3 : 0; p.yaw += t * 18; p.explode(t - .45f, 2.1f, 2.6f, 1.6f); if (up < 1) for (int i = 0; i < 6; i++) g.bill(FxCanvas.Sp.FLAME, g.rs(i + (int) (t * 30), 1) * .12f, p.y - i * .16f, 0, .17f - i * .02f, .3f, PI, g.col(i / 6f), 1); }
            case "kroenung" -> { // wird gekrönt und zur goldenen Statue
                float q = out(g.seg(.1f, .8f)), go = g.seg(.85f, 1.3f); p.yaw = g.yawToCam(); p.armS = .06f + .55f * q; p.armF = .15f * q; p.headP = .3f * q * (1 - go); p.tint = mix(0xFFFFFF, 0xFFCB35, go); p.lit = p.grey = go > .5f; p.white = Math.max(.15f * go, .7f * cl(1 - Math.abs(t - 1.1f) * 3)); p.dissolve(g.seg(2.4f, 3.1f), true); }
            case "riss" -> { float q = g.seg(.45f, 1.7f), e = in(q); p.at(g.near(.5f * (1 - e))); p.y = (1.4f - .95f) * e; p.roll = e * 5; p.pitch = -.4f * q; p.flail(18, cl(q * 3)); p.sx = p.sy = p.sz = 1 - e * .97f; p.tint = mix(0xFFFFFF, g.c1, e); p.x += shake * (1 - q); if (q < 1) p.draw(); }
            case "hologramm" -> { float q = g.seg(.15f, .6f), off = g.seg(2.1f, 2.6f); int fr = (int) (t * 16); p.tint = mix(0xFFFFFF, g.c1, q * .45f); p.lit = p.grey = q > .5f; p.a = 1 - .1f * q; p.y = .25f * out(q); p.yaw += t * 1.4f * q; p.sx = p.sz = 1 - .25f * q - .7f * off; p.sy = (1 - .25f * q) * (1 - off); Vector3f r = g.right; p.slices(4, (i, s) -> { if (g.r(i + fr, 3) < .06f * q) return false; if (g.r(i + fr, 4) > .9f) { s.x += r.x * .08f; s.z += r.z * .08f; } return true; }); }
            case "dna" -> { p.y = .3f * out(g.seg(0, .8f)); p.yaw += t * 2.6f; p.armS = .04f; p.tint = mix(0xFFFFFF, g.col(.5f + .5f * sin(t * 6)), .75f * g.seg(.2f, 1)); p.lit = t > .7f; p.dissolve(g.seg(1.3f, 2.8f), true); }
            case "lotus" -> { // sitzt im Schneidersitz über der Blüte und wird zu Licht
                float q = out(g.seg(0, .7f)); p.yaw = g.yawToCam(); p.legF = 1.45f * q; p.legS = .35f * q; p.y = -.55f * q + .75f * out(g.seg(.2f, 1.6f)) + sin(t * 2.4f) * .04f; p.armS = .3f * q; p.armF = .45f * q; p.tint = mix(0xFFFFFF, mix(g.c2, 0xFFFFFF, .4f), g.seg(1, 2)); p.lit = t > 1.4f; p.dissolve(g.seg(2, 3.2f), true); }
            case "polarlicht" -> { float q = out(g.seg(0, 2.5f)); p.y = q * 1.6f; p.pitch = -q * .7f; p.yaw += t * .5f; p.armS = .1f + .8f * q; p.legS = .12f * q; p.tint = mix(0xFFFFFF, g.col(.5f + .5f * sin(t * 1.5f)), .7f * g.seg(.4f, 1.6f)); p.lit = t > 1; p.dissolve(g.seg(1.8f, 3.4f), false); }
            case "juwelen" -> { p.tint = mix(0xFFFFFF, g.c1, .6f); p.white = cl(1 - t * 4); p.lit = true; p.explode(t - .08f, 1.3f, 4.6f, 1.5f); }
            case "mondnacht" -> { float q = out(g.seg(0, 1.6f)); p.piv = .2f; p.pitch = -q * PI / 2; p.y = q * 1 + sin(t * 1.8f) * .05f; p.at(g.near(.35f * q)); p.yaw = g.yawToCam() + PI / 2; p.armS = .15f; p.armF = .35f * q; p.tint = mix(0xFFFFFF, mix(g.c2, 0xFFFFFF, .35f), .8f * g.seg(.3f, 1.4f)); p.dissolve(g.seg(2, 3.4f), false); }
            case "klingen" -> { // viele Treffer, dann in Scheiben
                float c = t - .95f; p.x += t < .95f ? sin(t * 70) * .05f : 0; p.armS = .3f + .4f * Math.abs(sin(t * 17)); p.headR = sin(t * 23) * .25f; p.white = t < .95f && (int) (t * 13) % 3 == 0 ? .6f : 0; if (c <= 0) { p.draw(); break; } p.a = cl((1.75f - t) / .3f); p.headR = 0; Vector3f r = g.right; p.piv = .95f;
                p.slices(6, (i, q) -> { float s = i % 2 == 0 ? 1 : -1, k = out(cl(c / .7f)); q.x += r.x * s * k * (.25f + .1f * i); q.z += r.z * s * k * (.25f + .1f * i); q.y -= c * c * (.5f + i * .35f); if (q.y < -i * .35f) q.y = -i * .35f; q.roll = s * k * .35f; return true; }); }
            case "ketten" -> { // hochgezogen, Arme auseinander, wird zerrissen
                float q = out(g.seg(.05f, .5f)); p.at(g.near(.12f)); p.y = .4f * q; p.armS = .06f + 1.5f * q; p.legS = .3f * q; p.headP = .5f * g.seg(.5f, 1) + (t > .5f ? sin(t * 45) * .03f : 0); p.x += t > .5f ? shake : 0; p.tint = mix(0xFFFFFF, mix(g.c2, 0xFFFFFF, .3f), g.seg(1, 2)); p.explode(t - 2, 2.2f, 3.4f, .95f); }
            case "blasen" -> { // schwebt in einer großen Blase davon, die platzt
                float q = g.seg(.2f, 2.3f), pop = g.seg(2.3f, 2.5f), k = back(g.seg(.05f, .4f)), yy = 1 + in(q) * 1.6f; p.y = yy - .95f * k - (1 - k); p.sx = p.sy = p.sz = 1 - .15f * k; p.flail(6, .5f * k); p.roll = sin(t * 2) * .3f * k; p.pitch = sin(t * 1.6f) * .2f * k; p.dissolve(g.seg(2.3f, 3.1f), false);
                if (pop <= 0) { float s = 1.4f * k * g.personScale; g.bill(FxCanvas.Sp.BUBBLE, 0, yy, 0, s * (1 + .04f * sin(t * 7)), s * (1 - .04f * sin(t * 7)), 0, g.c1, .9f); g.bill(FxCanvas.Sp.BUBBLE, 0, yy, 0, s * .97f, s * .97f, .8f, g.lite(.7f), .35f); } else if (pop < 1) g.bill(FxCanvas.Sp.RING, 0, yy, 0, 1.15f * (1 + pop * .6f), g.c1, 1 - pop); }
            case "phoenix" -> { p.armS = .1f + 1.4f * g.seg(0, .5f); p.headP = -.5f * g.seg(0, .5f); p.x += shake; p.tint = mix(mix(0xFFFFFF, 0xFF8030, g.seg(0, .4f)), 0x1E1613, g.seg(.4f, 1)); p.crumble(t - 1.05f, 1.5f); }
            case "energie" -> { // unter Strom in der Kugel, platzt
                float q = out(g.seg(0, .6f)); boolean fl = (int) (t * 18) % 3 == 0; p.at(g.near(.05f)); p.y = .28f * q; p.armS = .1f + 1.1f * q + sin(t * 40) * .1f; p.legS = .35f * q; p.headP = -.4f * q; p.x += shake * 2; p.white = fl ? 1 : .15f; p.lit = p.grey = true; p.tint = fl ? 0xFFFFFF : mix(0xFFFFFF, g.c1, .6f); p.explode(t - 1.7f, 2.6f, 3, .85f); }
            // ---- Pixel-Effekte
            case "verpixeln" -> { // erst grobe Farbblöcke, dann nur noch bunt, dann platzt er in lauter Würfel
                float q = g.seg(.3f, 1), b = 1.2f; int fr = (int) (t * 9); p.cell = t < .22f ? 0 : g.ortho || t > .55f ? 4 : 2; p.x += t < b ? shake * (1 + q * 2) : 0; p.armS = .06f + .7f * q; p.headR = q * .3f * sin(t * 30); p.lit = p.grey = q > .75f; p.white = t < b ? .5f * cl(1 - Math.abs(t - .22f) * 12) : cl(1 - (t - b) * 6);
                if (q > 0) p.paint = (i, c) -> mix(0xFFFFFF, FxPixel.neon((int) (g.r(i, 70) * 8) + (t < b ? fr : 0)), g.r(i, 71) < q * 1.3f ? Math.min(1, q * 1.4f) : 0);
                if (t < b) p.draw(); else { p.cell = p.vox = 2; if (g.ortho) p.cell = 4; p.explode(t - b, 1.9f, 5.4f, 1.8f); }
            }
            case "voxelwelle" -> { // eine Farbwelle steigt hoch, darunter löst er sich in Würfel auf
                float q = g.seg(.35f, 2.4f), y = q * 2.1f; p.armS = .06f + .5f * g.seg(0, .5f); p.headP = -.4f * g.seg(0, .6f); p.lit = true; p.cell = g.ortho ? 4 : 2; p.vox = 2;
                p.paint = (i, c) -> { float k = cl((y - c.y + .35f) * 3.5f); return mix(0xFFFFFF, FxPixel.rainbow(c.y * .42f + t * .35f), k); }; if (q <= 0) { p.draw(); break; }
                // zwei Durchgänge: der Rest mit seinem Skin, was sich löst in reinen Farben
                p.bits((i, c, d, r) -> y - c.y - g.r(i, 72) * .3f <= 0 ? 1 : 0); p.grey = true;
                p.bits((i, c, d, r) -> { float k = cl((y - c.y - g.r(i, 72) * .3f) * 1.1f); if (k <= 0) return 0; float w = k * 4, e = 1 + k * 2.2f, x = c.x * e, z = c.z * e; d.set(x * cos(w) - z * sin(w) - c.x, k * k * 1.7f, x * sin(w) + z * cos(w) - c.z); r.rotateXYZ(k * 5, k * 4, 0); return 1 - k * k; });
            }
            case "gameover" -> { // springt wie in alten Spielen hoch und fällt aus dem Bild, ruckelig wie mit 15 Bildern
                float T = (int) (t * 15) / 15f, j = T - .72f; p.cell = g.ortho ? 4 : 2; p.sink = true; p.yaw = g.yawToCam(); if (T < .72f) { p.x += T > .2f ? ((int) (T * 15) % 2 == 0 ? .05f : -.05f) : 0; p.white = (int) (T * 15) % 3 == 0 && T > .2f ? .7f : 0; p.draw(); break; }
                p.y = 4.6f * j - 6.4f * j * j; p.armS = 2.7f; p.legS = .35f; p.headP = -.2f; if (p.y > -2.6f) p.draw();
            }
            case "blockmauer" -> { // wird eingemauert, die vollen Reihen verschwinden mit ihm
                p.x += shake * g.seg(.2f, .5f) * (t < 1.9f ? 1 : 0); p.armS = .06f + .25f * g.seg(.2f, .6f); p.headP = -.35f * g.seg(0, .3f) * (1 - g.seg(1.2f, 1.6f)); float gone = (t - 2) / .11f * 5.6f; p.cell = t > 1.7f ? g.ortho ? 4 : 2 : 0; p.slices(4, (i, q) -> { if (i * 4 < gone) return false; q.white = cl((gone + 4 - i * 4) / 4) * .9f; return true; });
            }
            case "disco" -> { // tanzt im Takt, jeder Block blinkt in einer anderen Farbe
                float bt = t * 4.6f, w = bt * PI; int fr = (int) bt; float q = g.seg(.2f, .7f); p.yaw = g.yawToCam() + sin(w * .5f) * .5f * q; p.y = Math.abs(sin(w)) * .16f * q; p.armS = .1f + q * (.9f + .8f * sin(w * .5f)); p.armSwing = q * .8f * sin(w); p.legSwing = q * .45f * sin(w * .5f); p.legS = .12f * q; p.headR = .2f * q * sin(w * .5f); p.lit = q > .4f; p.cell = g.ortho ? 4 : q > .3f ? 4 : 2; p.vox = 2;
                p.paint = (i, c) -> mix(0xFFFFFF, FxPixel.neon((int) (g.r(i + (t < 2.35f ? fr * 13 : 0), 73) * 8)), .85f * q); p.grey = q > .8f; if (t < 2.35f) p.draw(); else { p.y = 0; p.explode(t - 2.35f, 1.6f, 4.6f, 1.1f); }
            }
            case "farbbombe" -> { // jeder Treffer färbt einen Teil, dann platzt er in allen Farben
                float b = 1.15f; float n = (t - .28f) / .1f; p.x += t < b ? shake : 0; p.armS = .06f + .3f * g.seg(.2f, b); p.roll = t < b ? sin(t * 31) * .05f * g.seg(.2f, .4f) : 0; p.lit = t > .5f; p.vox = 2; p.cell = t > b ? 2 : 0; p.white = cl(1 - Math.abs(t - b) * 9) * .8f;
                p.paint = (i, c) -> { int k = (int) (g.r((int) (c.y * 3.2f) + (t < b ? (int) Math.floor((c.x + c.z) * 3) * 7 : i), 74) * 9); return k < n ? mix(FxPixel.neon(k * 3), 0xFFFFFF, .08f) : 0xFFFFFF; }; if (t < b) p.draw(); else { p.grey = true; p.explode(t - b, 2.4f, 5, 1.7f); }
            }
            case "pixelportal" -> { // Würfel für Würfel ins Portal gesaugt
                Vector3f c0 = FxPixel.gate(g); float q = g.seg(.6f, 2.4f); p.at(g.near(.35f)); p.x += shake * g.seg(.2f, .6f); p.pitch = -.18f * g.seg(.3f, .8f); p.armS = .1f + .9f * g.seg(.3f, .8f); p.armF = -.5f * g.seg(.3f, .8f); p.vox = 2; p.cell = g.ortho ? 4 : 2; p.lit = true;
                p.paint = (i, c) -> { float d = (float) Math.sqrt((c.x - c0.x) * (c.x - c0.x) + (c.z - c0.z) * (c.z - c0.z)); return mix(0xFFFFFF, mix(g.c1, g.c2, g.r(i, 75)), g.seg(.2f, .7f) * .35f + .65f * cl(1.25f - d)); }; p.grey = q > .12f; p.suck(q, c0.x, 1.1f, c0.z, 3.5f);
            }
            case "geloescht" -> { // von oben nach unten gelöscht, jeder Würfel fliegt als Datenstrom hoch
                float q = g.seg(.45f, 2.35f), y = 1.95f * (1 - q); int fr = (int) (t * 14); p.armS = .05f; p.vox = 2; p.cell = g.ortho ? 4 : 2; p.lit = q > 0; int col = mix(g.c1, g.c2, q);
                p.paint = (i, c) -> mix(0xFFFFFF, col, c.y > y - .3f ? .85f : g.r(i + fr * 7, 76) > .93f ? .8f : .12f * cl(q * 6)); if (q <= 0) { p.draw(); break; }
                p.bits((i, c, d, r) -> c.y <= y ? 1 : 0); p.grey = true; p.paint = (i, c) -> mix(col, 0xFFFFFF, g.r(i, 76) * .35f);
                p.bits((i, c, d, r) -> { float k = (c.y - y) * 1.5f; if (k <= 0) return 0; if (k >= 1) return 0; d.set(-c.x * k * .4f, k * k * 2.6f, -c.z * k * .4f); return 1 - k * .75f; });
            }
            case "zauberwuerfel" -> { p.x += shake * g.seg(.1f, .4f); p.headP = -.4f * g.seg(0, .3f); p.sy = 1 - .1f * g.seg(.3f, .6f); p.armS = .05f; if (t < .75f) p.draw(); }
            case "pixelfresser" -> { // wird von links nach rechts weggefressen
                Vector3f r = FxLibrary.rh(g); float x = FxPixel.bite(t) + .35f; p.vox = 2; p.cell = g.ortho ? 4 : 2; p.yaw = g.yawToCam(); float fear = g.seg(.2f, .7f); p.armS = .1f + 1.3f * fear; p.x += shake * 2 * fear; p.headR = .25f * fear * sin(t * 20);
                p.bits((i, c, d, s) -> { float k = c.x * r.x + c.z * r.z - x + g.rs(i, 77) * .08f; if (k < 0) return 0; if (k < .3f) { d.set(-r.x * (.3f - k), 0, -r.z * (.3f - k)); return .4f + k * 2; } return 1; });
            }
            case "prisma" -> { // zerfällt in seine sieben Farben
                Vector3f r = FxLibrary.rh(g); float s = out(g.seg(.35f, 1.3f)), di = g.seg(1.5f, 2.8f); if (s <= 0) { p.white = g.seg(.1f, .3f) * .8f; p.x += shake; p.draw(); break; }
                for (int i = 0; i < 7; i++) { FxPerson k = new FxPerson(g); float x = (i - 3) * .5f * s; k.x = r.x * x; k.z = r.z * x; k.tint = FxPixel.rainbow(i / 7.6f); k.lit = k.grey = true; k.armS = .1f + .8f * s; k.legS = .1f * s; k.y = .12f * s + .05f * sin(t * 3 + i); k.yaw = g.yawToCam(); k.a = 1 - .25f * s; k.white = .5f * (1 - s); if (di > 0) { k.cell = 4; k.dissolve(cl(di * 1.4f - (3 - Math.abs(i - 3)) * .12f), true); } else k.draw(); }
            }
            case "synthwave" -> { // Pink-Türkis-Verlauf, geht wie die Sonne in Streifen unter
                float q = g.seg(.2f, .8f), e = g.seg(1.2f, 2.8f); int fr = (int) (t * 12); Vector3f r = g.right; p.lit = true; p.grey = q > .6f; p.yaw = g.yawToCam(); p.armS = .06f + .25f * q; p.y = .1f * out(q); p.cell = g.ortho ? 4 : e > 0 ? 2 : 0; p.paint = (i, c) -> mix(0xFFFFFF, mix(g.c2, 0x4A22D8, cl(c.y / 1.5f)), q * .9f);
                p.slices(2, (i, s) -> { float h = i / 16f; if (e > 0 && (h < e * 1.1f - .1f || h < e * 1.5f && i % 3 == 0 || h < e * 1.25f && i % 2 == 0)) return false; if (e > 0 && g.r(i + fr * 5, 78) > .86f) { float j = g.rs(i + fr, 79) * .18f; s.x += r.x * j; s.z += r.z * j; } return true; });
            }
            // ---- kleine Effekte
            default -> { float q = g.seg(0, .35f); p.armS = .06f + .4f * q; p.headP = -.25f * q; p.y = .15f * out(g.p); p.tint = mix(0xFFFFFF, g.c1, .45f * q); p.dissolve(cl((g.p - .25f) / .7f), false); }
        }
    }
    private static float back(float v) { return FxCanvas.back(v); }
}
