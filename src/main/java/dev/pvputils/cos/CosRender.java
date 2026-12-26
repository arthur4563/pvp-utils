package dev.pvputils.cos;

import dev.pvputils.cos.Cos.Kind;
import dev.pvputils.cos.Cos.Pose;
import dev.pvputils.cos.Cos.Q;
import dev.pvputils.cos.CosLibrary.Cat;
import dev.pvputils.cos.CosLibrary.Def;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix3f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Zeichnet die Flächen aus Cos: am Spieler, in der Welt oder flach im Menü. */
public final class CosRender {
    private CosRender() {}
    /** Wird gerade die Welt gezeichnet (und nicht eine Figur im Inventar)? */
    public static boolean world;
    public static void begin() {
        MinecraftClient mc = MinecraftClient.getInstance(); world = true; Cosmetics.sway(mc);
        pixels = mc.getWindow().getFramebufferHeight() / 2f / (float) Math.tan(Math.toRadians(Math.max(20, mc.options.getFov().getValue()) / 2.)) * Math.max(1, dev.pvputils.play.Play.zoomNow());
    }
    /** Gezeichnete Flächen (nur für Tests) */
    public static int drawn;

    // ------------------------------------------------------------ 3D

    private static RenderLayer layer(Q q) {
        if (q.kind() == Kind.GLOW) return RenderLayers.beaconBeam(q.tex(), true);
        if (q.kind() == Kind.SHINE) return RenderLayers.eyes(q.tex()); // leuchtet im Dunkeln, liegt genau auf der Fläche darunter
        return q.argb() >>> 24 < 255 ? RenderLayers.entityTranslucent(q.tex()) : RenderLayers.entityCutoutNoCull(q.tex());
    }
    private static Map<RenderLayer, List<Q>> split(List<Q> l) { Map<RenderLayer, List<Q>> m = new LinkedHashMap<>(); for (Kind k : Kind.values()) { Identifier tex = null; boolean soft = false; List<Q> cur = null; for (Q q : l) if (q.kind() == k) { boolean f = q.argb() >>> 24 < 255; if (cur == null || q.tex() != tex || f != soft) { tex = q.tex(); soft = f; cur = m.computeIfAbsent(layer(q), x -> new ArrayList<>()); } cur.add(q); } } return m; }

    // ------------------------------------------------------------ Berechnetes wiederverwenden

    /** Ein fertig berechnetes Teil: Flächen nach Zeichenart sortiert. */
    static final class Baked { Def def; long at; int n; Part[] parts; }
    /** So oft pro Sekunde wird neu berechnet: bei dir 120x, bei anderen je nach Entfernung 70x bis 16x. Gezeichnet wird trotzdem in jedem Bild an der richtigen Stelle. */
    static long every(Look l, double dist2) { return l.self ? 8_300_000L : dist2 < 100 ? 14_000_000L : dist2 < 576 ? 30_000_000L : 60_000_000L; }
    static Baked bake(Look l, int slot, Def d, long every, java.util.function.Supplier<Cos> f) {
        Baked b = l.baked[slot]; long n = System.nanoTime(); if (reuse && b != null && b.def == d && n - b.at < every) return b;
        b = new Baked(); b.def = d; b.at = n; List<Q> out = f.get().out; b.n = out.size(); b.parts = parts(out); return l.baked[slot] = b;
    }
    /** Nur für Tests: aus = jedes Bild alles neu rechnen */
    public static boolean reuse = true;
    /** Für Tests: ein Bild für dieses Outfit vorbereiten, ohne zu zeichnen. */
    public static void testFrame(Look l, double dist2) {
        for (Cat k : Cat.values()) { Def d = l.def(k); if (d == null || k == Cat.CAPE || k == Cat.SKIN || k == Cat.TRAIL) continue; int sides = k == Cat.ARMOR || k == Cat.SHOES ? 2 : 1; for (int i = 0; i < sides; i++) { int part = 1 - i * 2; bake(l, k.ordinal() + i * 24, d, every(l, dist2), () -> { Cos g = Cosmetics.state(Cosmetics.canvas(l, k), l, .5f, false); g.part = part; g.far = !l.self && dist2 > 196; g.mid = !l.self && dist2 > 49; d.draw().draw(g); return g; }); } }
    }
    /** Für Tests: welche Teile wie viele Flächen haben */
    public static String testCount(Look l) { StringBuilder s = new StringBuilder(); for (Baked b : l.baked) if (b != null) { s.append(b.def.cat()).append('/').append(b.def.key()).append(' '); for (Part p : b.parts) { int k = 0; for (boolean x : p.closed) if (x) k++; s.append(p.kind).append(' ').append(p.n).append('(').append(k).append(") "); } s.append("| "); } return s.toString(); }
    /** Für Tests: alle fertigen Teile dieses Outfits zeichnen. */
    public static void testDraw(Look l, double dist2, MatrixStack ms, VertexConsumerProvider cons) { for (Baked b : l.baked) if (b != null) draw(b, ms, cons, 0xF000F0); }
    static void submit(Baked b, MatrixStack ms, OrderedRenderCommandQueue queue, int light) { drawn += b.n; submit(b.parts, ms, queue, light); }
    static void draw(Baked b, MatrixStack ms, VertexConsumerProvider cons, int light) { drawn += b.n; for (Part p : b.parts) emit(p, ms.peek(), cons.getBuffer(p.layer), light, world); }

    public static void submit(List<Q> l, MatrixStack ms, OrderedRenderCommandQueue queue, int light) { drawn += l.size(); submit(parts(l), ms, queue, light); }
    private static void submit(Part[] parts, MatrixStack ms, OrderedRenderCommandQueue queue, int light) {
        // erst die Modelle, dann die leuchtende Schicht, dann der Schein
        boolean eye = world; for (Part p : parts) queue.getBatchingQueue(p.kind.ordinal()).submitCustom(ms, p.layer, (e, vc) -> emit(p, e, vc, light, eye));
    }
    static void draw(List<Q> l, MatrixStack ms, VertexConsumerProvider cons, int light) { drawn += l.size(); for (Part p : parts(l)) emit(p, ms.peek(), cons.getBuffer(p.layer), light, false); }

    /** Flächen einer Zeichenart als flache Zahlenreihen: je Fläche 4 Ecken, Richtung nach außen, Bildpunkte (19 Zahlen). */
    static final class Part { RenderLayer layer; Kind kind; int n; float[] f; int[] c; boolean[] closed; float[] thin; }
    private static Part[] parts(List<Q> l) {
        var m = split(l); Part[] r = new Part[m.size()]; int k = 0;
        for (var en : m.entrySet()) {
            List<Q> q = en.getValue(); Part p = r[k++] = new Part(); p.layer = en.getKey(); p.kind = q.getFirst().kind(); int n = p.n = q.size(); float[] f = p.f = new float[n * 19]; p.c = new int[n]; p.closed = new boolean[n]; p.thin = new float[n];
            for (int i = 0, a = 0; i < n; i++, a += 19) {
                Q x = q.get(i); Vector3f o = x.o(), u = x.u(), v = x.v(), b = x.bend(), d = x.n(); p.c[i] = x.argb(); p.closed[i] = x.closed() || p.kind == Kind.GLOW && b.lengthSquared() < 1e-9f; if (p.kind == Kind.GLOW) { d = new Vector3f(v).cross(u); if (d.lengthSquared() > 1e-14f) d.normalize(); else p.closed[i] = false; } p.thin[i] = Math.min(u.length(), v.length());
                f[a] = o.x; f[a + 1] = o.y; f[a + 2] = o.z; f[a + 3] = o.x + v.x; f[a + 4] = o.y + v.y; f[a + 5] = o.z + v.z; f[a + 6] = o.x + u.x + v.x + b.x; f[a + 7] = o.y + u.y + v.y + b.y; f[a + 8] = o.z + u.z + v.z + b.z; f[a + 9] = o.x + u.x; f[a + 10] = o.y + u.y; f[a + 11] = o.z + u.z;
                f[a + 12] = d.x; f[a + 13] = d.y; f[a + 14] = d.z; f[a + 15] = x.u0(); f[a + 16] = x.v0(); f[a + 17] = x.u1(); f[a + 18] = x.v1();
            }
        }
        return r;
    }
    private static final Vector3f EYE = new Vector3f(), N = new Vector3f(); private static final org.joml.Matrix4f INV = new org.joml.Matrix4f();
    /** eye = die Kamera steht im Nullpunkt (Welt): dann bleiben Rückseiten von geschlossenen Kästen weg und Kanten, die dünner als ein halber Bildpunkt wären. */
    private static void emit(Part p, MatrixStack.Entry e, VertexConsumer vc, int light, boolean eye) {
        var m = e.getPositionMatrix(); float[] f = p.f; boolean lit = p.kind == Kind.LIT, glow = p.kind == Kind.GLOW; int li = lit ? light : 0xF000F0, ov = OverlayTexture.DEFAULT_UV; float nx = 0, ny = 1, nz = 0;
        float a0 = m.m00(), a1 = m.m01(), a2 = m.m02(), b0 = m.m10(), b1 = m.m11(), b2 = m.m12(), c0 = m.m20(), c1 = m.m21(), c2 = m.m22(), t0 = m.m30(), t1 = m.m31(), t2 = m.m32();
        boolean cull = eye && cull(), back = m.determinant3x3() < 0; float ex = 0, ey = 0, ez = 0, slack = 0, min = 0;
        if (cull) { m.invertAffine(INV).transformPosition(0, 0, 0, EYE); ex = EYE.x; ey = EYE.y; ez = EYE.z; slack = -.2f / (float) Math.sqrt(b0 * b0 + b1 * b1 + b2 * b2); min = (EYE.length() + slack * 6) * .5f / pixels; cull = Float.isFinite(ex + ey + ez + slack); }
        for (int i = 0, k = 0; i < p.n; i++, k += 19) {
            boolean front = true, rear = glow;
            if (cull && p.closed[i]) {
                float side = f[k + 12] * (ex - f[k]) + f[k + 13] * (ey - f[k + 1]) + f[k + 14] * (ez - f[k + 2]);
                if (!glow) { if (p.thin[i] < min || side < slack) continue; } // leuchtende Flächen: nur die Seite zur Kamera
                else if (side > -slack) { front = !back; rear = back; } else if (side < slack) { front = back; rear = !back; }
            }
            if (lit) { e.transformNormal(f[k + 12], f[k + 13], f[k + 14], N); nx = N.x; ny = N.y; nz = N.z; }
            float x = f[k], y = f[k + 1], z = f[k + 2], ax = a0 * x + b0 * y + c0 * z + t0, ay = a1 * x + b1 * y + c1 * z + t1, az = a2 * x + b2 * y + c2 * z + t2; x = f[k + 3]; y = f[k + 4]; z = f[k + 5]; float bx = a0 * x + b0 * y + c0 * z + t0, by = a1 * x + b1 * y + c1 * z + t1, bz = a2 * x + b2 * y + c2 * z + t2;
            x = f[k + 6]; y = f[k + 7]; z = f[k + 8]; float cx = a0 * x + b0 * y + c0 * z + t0, cy = a1 * x + b1 * y + c1 * z + t1, cz = a2 * x + b2 * y + c2 * z + t2; x = f[k + 9]; y = f[k + 10]; z = f[k + 11]; float dx = a0 * x + b0 * y + c0 * z + t0, dy = a1 * x + b1 * y + c1 * z + t1, dz = a2 * x + b2 * y + c2 * z + t2;
            float u0 = f[k + 15], v0 = f[k + 16], u1 = f[k + 17], v1 = f[k + 18]; int c = p.c[i];
            if (front) { vc.vertex(ax, ay, az, c, u0, v0, ov, li, nx, ny, nz); vc.vertex(bx, by, bz, c, u0, v1, ov, li, nx, ny, nz); vc.vertex(cx, cy, cz, c, u1, v1, ov, li, nx, ny, nz); vc.vertex(dx, dy, dz, c, u1, v0, ov, li, nx, ny, nz); }
            if (!rear) continue;
            // diese Zeichenart zeigt nur die Vorderseite: Rückseite dazu
            vc.vertex(dx, dy, dz, c, u1, v0, ov, li, nx, ny, nz); vc.vertex(cx, cy, cz, c, u1, v1, ov, li, nx, ny, nz); vc.vertex(bx, by, bz, c, u0, v1, ov, li, nx, ny, nz); vc.vertex(ax, ay, az, c, u0, v0, ov, li, nx, ny, nz);
        }
    }
    /** So viele Bildpunkte ist ein Block in einem Block Abstand groß. */
    private static float pixels = 800;
    /** Nur für Tests: aus = alles zeichnen */
    public static boolean cullFaces = true;
    /** Shader-Mods zeichnen die Welt noch einmal aus Sicht der Sonne (Schatten), da müssen alle Seiten dabei sein. */
    private static final java.lang.reflect.Method SHADOW; private static final Object IRIS; private static final boolean SHADERS = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("iris");
    static { java.lang.reflect.Method m = null; Object o = null; if (SHADERS) try { Class<?> k = Class.forName("net.irisshaders.iris.api.v0.IrisApi"); o = k.getMethod("getInstance").invoke(null); m = k.getMethod("isRenderingShadowPass"); } catch (Throwable t) { m = null; } SHADOW = m; IRIS = o; }
    private static boolean cull() { if (!cullFaces) return false; if (!SHADERS) return true; try { return SHADOW != null && !(boolean) SHADOW.invoke(IRIS); } catch (Throwable t) { return false; } }

    /** Richtungen "rechts" und "oben" vom Bildschirm in den Koordinaten von ms, für Bilder, die sich mitdrehen. */
    static void face(Cos g, MatrixStack ms) { face(g, ms, false); }
    /** screen = ms rechnet schon in Bildschirm-Richtungen (Items in der Ego-Sicht und im Inventar). */
    static void face(Cos g, MatrixStack ms, boolean screen) {
        boolean world = CosRender.world && !screen;
        Vector3f r = new Vector3f(1, 0, 0), u = new Vector3f(0, world || screen ? 1 : -1, 0);
        if (world) { var q = MinecraftClient.getInstance().gameRenderer.getCamera().getRotation(); q.transform(r); q.transform(u); }
        Matrix3f m = new Matrix3f(ms.peek().getPositionMatrix()).transpose();
        m.transform(r); m.transform(u); g.right.set(r.normalize()); g.up.set(u.normalize());
    }

    // ------------------------------------------------------------ Am Spieler

    private static boolean armor(ItemStack s) { var e = s.get(DataComponentTypes.EQUIPPABLE); return e != null && e.assetId().isPresent(); }
    private static boolean wearsElytra(PlayerEntityRenderState s) { return s.equippedChestStack.contains(DataComponentTypes.GLIDER); }
    /** Vom Mixin: Elytra weglassen, weil Flügel sie ersetzen, oder den Umhang an ihrer Stelle zeichnen. */
    public static boolean elytra(MatrixStack ms, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState s, PlayerEntityModel model) {
        Look l = Cosmetics.of(s.id); int e = l == null || s.invisible ? 0 : l.elytra(); if (e != 2 || !wearsElytra(s)) return e == 1;
        ms.push(); model.body.applyTransform(ms); ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(180)); ms.scale(1 / 16f, 1 / 16f, 1 / 16f); ms.translate(0, -24, 0);
        submit(bake(l, 60, l.def(Cat.CAPE), every(l, s.squaredDistanceToCamera), () -> {
            Cos g = Cosmetics.state(Cosmetics.canvas(l, Cat.CAPE), l, Math.min(1, s.limbSwingAmplitude), s.isGliding);
            // so weit offen wie die echte Elytra (angelegt 15 Grad, ganz offen 90 Grad)
            glider(g, CosSkins.cape(l.pick(Cat.CAPE), l), Math.max(0, Math.min(1, (Math.abs(s.leftWingRoll) - .3f) / 1.1f)), l.size(Cat.CAPE) / 100f); return g;
        }), ms, queue, light); ms.pop(); return true;
    }
    /** Umhang als Stoff: geschlossen ein ganz normaler Umhang, beim Gleiten spannt er sich zu zwei Flügeln auf, das Bild geht durch. */
    static void glider(Cos g, Identifier tex, float open, float size) {
        float o = open * open * (3 - 2 * open), t = g.t, still = 1 - o;
        g.push().move(0, 24, -2.7 - o * .3).scale(size).rx((7 + g.walk * 34 + g.swing * .4 + Cos.sin(t * 1.7) * 2) * still + 6 * o);
        for (int s = -1; s <= 1; s += 2) g.cloth(tex, s, 1 - o * .8f, (a, b) -> {
            // offen: oben wie über ausgebreitete Arme gespannt, unten Zacken zwischen den Falten
            float arc = (float) Math.pow(a, .85), top = 2.6f * Cos.sin(a * 2.2), len = 19 - 6.5f * a * a + 1.6f * a - 2.6f * Math.abs(Cos.sin(a * Math.PI * 3)) * (.35f + .65f * a);
            float x = arc * 14.5f + b * (2.5f + a * 4.5f) * a, y = top - b * len, fold = Cos.sin(a * Math.PI * 3 + Math.PI / 2) * .35f * b;
            float z = -Cos.sin(b * Math.PI * .8) * 1.5f - a * a * 2.2f + fold + (Cos.sin(t * 5.2 - a * 3.4 - b * 1.6) * .75f + Cos.sin(t * 8.3 - a * 5) * .25f) * (a * .7f + b * .6f) + Cos.sin(t * 1.9 - a) * 1.4f * a;
            return new Vector3f(a * 5 * still + x * o, -b * 16 * still + y * o, z * o);
        });
        g.pop();
    }

    /** Hut, Gesicht und Rücken als Teil der Spieler-Figur (auch im Inventar und in der dritten Person). */
    public static final class Feature extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
        public Feature(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> c) { super(c); }
        @Override public void render(MatrixStack ms, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState s, float yaw, float pitch) {
            if (s.invisible || s.spectator) return;
            Look l = Cosmetics.of(s.id); if (l == null) return;
            PlayerEntityModel m = getContextModel(); boolean chest = armor(s.equippedChestStack); long every = every(l, s.squaredDistanceToCamera); int view = world ? 0 : 16;
            for (Cat k : BODY) {
                Def d = l.def(k);
                if (d == null || k == Cat.BACK && d.wings() && wearsElytra(s) && l.elytra() == 2) continue;
                boolean head = k == Cat.HEAD || k == Cat.FACE; float size = l.size(k) / 100f;
                ms.push();
                (head ? m.head : m.body).applyTransform(ms); pixels(ms, 0, 24); place(ms, k, l, 1);
                if (head) { float h = size * (armor(s.equippedHeadStack) ? 1.17f : 1), y = k == Cat.HEAD ? 31 : 28; ms.translate(0, y, 0); ms.scale(h, h, k == Cat.FACE && size != 1 ? 1 + (h - 1) * .4f : h); ms.translate(0, -y, 0); }
                else if (k == Cat.BACK) { ms.translate(0, 19, chest ? -3 : -2); ms.scale(size, size, size); ms.translate(0, -19, 2); }
                else if (k == Cat.SHOULDER) { ms.translate(5.9f, (chest ? 25 : 24) + perch(l.def(Cat.ARMOR)), 0); ms.scale(size, size, size); ms.translate(-5.9f, -24, 0); }
                else { ms.translate(0, 12.6f, chest || armor(s.equippedLegsStack) ? -2.8f : -2); ms.scale(size, size, size); ms.translate(0, -12.6f, 2); }
                piece(ms, queue, light, s, l, d, view + k.ordinal(), every, 1);
                ms.pop();
            }
            for (int side = -1; side <= 1; side += 2) {
                Def d = l.def(Cat.ARMOR); if (d != null) { float size = l.size(Cat.ARMOR) / 100f * (chest ? 1.14f : 1); ms.push(); (side > 0 ? m.leftArm : m.rightArm).applyTransform(ms); pixels(ms, 5 * side, 22); ms.scale(side, 1, 1); place(ms, Cat.ARMOR, l, 1); ms.translate(6, 22, 0); ms.scale(size, size, size); ms.translate(-6, -22, 0); piece(ms, queue, light, s, l, d, view + (side > 0 ? 40 : 41), every, side); ms.pop(); }
                d = l.def(Cat.SHOES); if (d != null) { float size = l.size(Cat.SHOES) / 100f * (armor(s.equippedFeetStack) ? 1.24f : 1); ms.push(); (side > 0 ? m.leftLeg : m.rightLeg).applyTransform(ms); pixels(ms, 1.9f * side, 12); ms.scale(side, 1, 1); place(ms, Cat.SHOES, l, 1); ms.translate(2, armor(s.equippedFeetStack) ? -.9f : 0, 0); ms.scale(size, size, size); ms.translate(-2, 0, 0); piece(ms, queue, light, s, l, d, view + (side > 0 ? 42 : 43), every, side); ms.pop(); }
            }
        }
        private static final Cat[] BODY = {Cat.HEAD, Cat.FACE, Cat.BACK, Cat.SHOULDER, Cat.TAIL};
        /** Von Minecraft-Einheiten (Gelenk bei x, y) in Skin-Pixel umrechnen. */
        private static void pixels(MatrixStack ms, float x, float y) { ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(180)); ms.scale(1 / 16f, 1 / 16f, 1 / 16f); ms.translate(-x, -y, 0); }
        private static void piece(MatrixStack ms, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState s, Look l, Def d, int slot, long every, int part) {
            submit(bake(l, slot, d, every, () -> { Cos g = Cosmetics.state(Cosmetics.canvas(l, d.cat()), l, Math.min(1, s.limbSwingAmplitude), s.isGliding); g.part = part; g.far = !l.self && s.squaredDistanceToCamera > 14 * 14; g.mid = !l.self && s.squaredDistanceToCamera > 49; face(g, ms); d.draw().draw(g); return g; }), ms, queue, light);
        }
    }

    /** Auf Schulterplatten sitzt der Begleiter höher. */
    private static float perch(Def armor) { return armor == null || armor.key().equals("faust") || armor.key().equals("cyber1") ? 0 : armor.key().equals("cyber") || armor.key().equals("sode") ? 1 : 1.7f; }
    /** Eigene Lage dazu (ms rechnet in Skin-Pixeln). */
    static void place(MatrixStack ms, Cat k, Look l, float size) { var m = Cosmetics.matrix(k, l.place(k), size); if (m != null) ms.multiplyPositionMatrix(m); }
    /** Umhang (zeichnet Minecraft selbst): Lage und Größe davor setzen. false = nichts geändert */
    public static boolean cape(MatrixStack ms, PlayerEntityRenderState s) {
        Look l = Cosmetics.of(s.id); if (l == null || l.def(Cat.CAPE) == null || l.place(Cat.CAPE) == null && l.size(Cat.CAPE) == 100) return false;
        float q = l.size(Cat.CAPE) / 100f; ms.push();
        ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(180)); ms.scale(1 / 16f, 1 / 16f, 1 / 16f); ms.translate(0, -24, 0); place(ms, Cat.CAPE, l, 1);
        ms.translate(0, 24, -2); ms.scale(q, q, q); ms.translate(0, 0, 2); ms.scale(16, 16, 16); ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(180)); return true;
    }

    // ------------------------------------------------------------ Vorschau im Menü

    /** Sammelt mehrere Cosmetics (jedes mit eigener Farbe) in einer gemeinsamen Ansicht. */
    private static class View {
        final List<Q> out = new ArrayList<>(); final float yaw, pitch;
        View(float yaw, float pitch) { this.yaw = yaw; this.pitch = pitch; }
        View add(Cat k, Consumer<Cos> f) { Cos g = Cosmetics.canvas(k); g.rx(pitch).ry(yaw); f.accept(g); out.addAll(g.out); return this; }
    }
    private static void sized(Cos g, Cat k, double y, Def d) { double s = Cosmetics.size(k) / 100., x = k == Cat.SHOULDER ? 5.9 : 0; g.push(); placed(g, k); g.move(x, y, 0).scale(s).move(-x, -y, 0); d.draw().draw(g); g.pop(); }

    /** Teile für beide Arme oder beide Beine an der Vorschau-Figur; own = mit eigener Lage und Größe */
    private static void sides(Cos g, Def d, Pose po, boolean own) {
        boolean arms = d.cat() == Cat.ARMOR; double s = own ? Cosmetics.size(d.cat()) / 100. : 1;
        for (int i = -1; i <= 1; i += 2) {
            g.part = i; g.push(); if (arms) g.move(5 * i, 22, 0).rz(i * po.armOut).rx(-(i > 0 ? po.armL : po.armR)).move(-5 * i, -22, 0); else g.move(2 * i, 12, 0).rz(i * po.legOut).rx(-(i > 0 ? po.legL : po.legR)).move(-2 * i, -12, 0);
            g.scale(i, 1, 1); if (own) placed(g, d.cat()); double x = arms ? 6 : 2, y = arms ? 22 : 0; g.move(x, y, 0).scale(s).move(-x, -y, 0); d.draw().draw(g); g.pop();
        }
    }
    /** Ein paar Schritte einer Fußspur hinter der Figur, laufen langsam mit. */
    private static void steps(Cos g, Def d, int n) {
        float go = g.t * 1.6f; int first = (int) go; float f = go - first;
        for (int i = 0; i < n; i++) { g.step = first - i; g.life = (i + f) / n; g.push().move(g.step % 2 == 0 ? 2.6 : -2.6, .3, -3 - (i + f) * 5.5); d.draw().draw(g); g.pop(); }
    }
    private static void placed(Cos g, Cat k) { var m = Cosmetics.matrix(k, Cosmetics.me().place(k), 1); if (m != null) g.m.mul(m); }
    /** So viele Bildschirm-Pixel ist ein Skin-Pixel in der Vorschau groß. */
    public static float outfitScale(int w, int h) { return Math.min(h / 54f, w / 40f); }

    /** Vorschau zeigt, wie es beim Fliegen aussieht. */
    public static boolean flyView; private static float flySoft; private static long flyAt;

    /** Der eigene Spieler mit allem, was "of" für jede Kategorie liefert, im Feld (x, y, w, h). */
    public static void outfit(DrawContext ctx, int x, int y, int w, int h, float yaw, float pitch, java.util.function.Function<Cat, Def> of) {
        View v = new View(yaw, pitch) { @Override View add(Cat k, Consumer<Cos> f) { return super.add(k, g -> { g.fly = flySoft; f.accept(g); }); } }; Def skin = of.apply(Cat.SKIN); Cos.Who me = CosSkins.self();
        if (skin != null) me = CosSkins.skinned(skin.key(), me, Cosmetics.friendOf(Cat.SKIN));
        Cos.Who who = me; Def wp = of.apply(Cat.WEAPON), to = of.apply(Cat.TOTEM), pet = of.apply(Cat.PET); float t = Cosmetics.canvas(Cat.SKIN).t, i = Cos.sin(t * 1.5) * 1.6f;
        Pose po = new Pose().arms(i, -i).out(4 + Math.abs(i)); if (wp != null) po.armR = 24 + i; if (to != null) po.armL = 38 - i;
        long ft = System.nanoTime(); float fd = Math.min(.1f, (ft - flyAt) / 1e9f); flyAt = ft; flySoft += ((flyView ? 1 : 0) - flySoft) * Math.min(1, fd * 5); float fly = flySoft; int el = Cosmetics.me().elytra(); if (fly > .01f) { po.armR += (14 - po.armR) * fly; po.armL += (14 - po.armL) * fly; po.armOut += 10 * fly; po.legOut = 3 * fly; }
        v.add(Cat.SKIN, g -> g.doll(who, po));
        for (Cat k : new Cat[]{Cat.ARMOR, Cat.SHOES}) { Def d = of.apply(k); if (d != null) v.add(k, g -> sides(g, d, po, true)); }
        Def trail = of.apply(Cat.TRAIL); if (trail != null) v.add(Cat.TRAIL, g -> steps(g, trail, 5));
        for (Cat k : new Cat[]{Cat.HEAD, Cat.FACE, Cat.BACK, Cat.SHOULDER, Cat.TAIL, Cat.CAPE, Cat.AURA}) { Def d = of.apply(k); float up = k == Cat.SHOULDER ? perch(of.apply(Cat.ARMOR)) : 0; if (fly > .01f && d != null) { if (k == Cat.CAPE) { if (el == 2) v.add(k, g -> glider(g, CosSkins.cape(d.key()), fly, Cosmetics.size(k) / 100f)); continue; } if (k == Cat.BACK && d.wings() && el == 2) continue; } if (d != null) v.add(k, g -> sized(g.move(0, up, 0), k, k == Cat.HEAD ? 31 : k == Cat.FACE ? 28 : k == Cat.BACK ? 19 : k == Cat.CAPE || k == Cat.SHOULDER ? 24 : k == Cat.TAIL ? 12.6 : 0, d)); }
        if (wp != null) v.add(Cat.WEAPON, g -> { g.push().move(-6, 22, 0).rx(-24 - i).move(0, -9.5, .5).rx(78); placed(g, Cat.WEAPON); g.scale(Cosmetics.size(Cat.WEAPON) / 100.); CosLibrary.hold(wp, g); g.pop(); });
        if (to != null) v.add(Cat.TOTEM, g -> { g.push().move(6, 22, 0).rx(-38 + i).move(0, -9.5, 0).rx(38 - i).move(0, -1, 1.5).scale(.62); placed(g, Cat.TOTEM); g.scale(Cosmetics.size(Cat.TOTEM) / 100.); to.draw().draw(g); g.pop(); });
        if (pet != null) v.add(Cat.PET, g -> { g.push().move(14, 0, 5); placed(g, Cat.PET); g.ry(-16).scale(Cosmetics.size(Cat.PET) / 100.); pet.draw().draw(g); g.pop(); });
        float s = outfitScale(w, h); CosGui.add(ctx, v.out, x, y, w, h, s, 0, s * 17.5f, null);
    }

    /** Eigene Figur mit einem Umhang-Bild, für den Cape-Manager. */
    public static void caped(DrawContext ctx, Identifier cape, int x, int y, int w, int h, float yaw) {
        Cos g = new Cos(); float t = System.currentTimeMillis() % 3_600_000L / 1000f; g.rx(6).ry(yaw).doll(CosSkins.self(), new Pose().arms(2, -2)).push().move(0, 24, -2.7).rx(9 + Cos.sin(t * 1.7) * 2).cape(cape).pop(); float s = Math.min(h / 38f, w / 26f); CosGui.add(ctx, g.out, x, y, w, h, s, 0, s * 16.5f, null);
    }

    /** Vorschau: eigene Figur mit der Hitbox nach den Einstellungen. */
    public static void hitbox(DrawContext ctx, dev.pvputils.config.ModConfig c, int x, int y, int w, int h, float yaw) {
        Cos g = new Cos(); g.rx(14).ry(yaw).push().scale(.9375).doll(CosSkins.self(), new Pose().arms(0, 0)).pop(); float s = Math.min(h / 46f, w / 34f); boolean hurt = c.hitHurt && System.currentTimeMillis() % 4000 > 3400;
        int col = hurt ? c.hitHurtColor : c.hitRainbow ? java.awt.Color.HSBtoRGB((System.currentTimeMillis() % 4000) / 4000f, .75f, 1) : c.hitColor, a = Math.round(c.hitAlpha * 2.55f) << 24; double lw = Math.max(.12, c.hitWidth / 10. / s / dev.pvputils.ui.Ui.guiScale() / 2), k = 16;
        List<double[]> ls = new java.util.ArrayList<>();
        dev.pvputils.play.Hitbox.shape(c, -.3, 0, -.3, .3, 1.8, .3, 1.62, 0, 0, 1, col, new dev.pvputils.play.Hitbox.Pen() {
            @Override public void line(double x1, double y1, double z1, double x2, double y2, double z2, int rgb) { ls.add(new double[]{x1 * k, y1 * k, z1 * k, x2 * k, y2 * k, z2 * k, a | rgb & 0xFFFFFF}); }
            @Override public void face(double[] p, int argb) { double[] q = p.clone(); for (int i = 0; i < 12; i++) q[i] *= k; g.face(q, argb); }
        });
        for (double[] q : ls) g.line(q[0], q[1], q[2], q[3], q[4], q[5], lw, (int) (long) q[6]);
        CosGui.add(ctx, g.out, x, y, w, h, s, 0, s * 15.5f, null);
    }

    /** Eigene Figur, die ein Emote vormacht, im Feld (x, y, w, h). Ruhende Karten laufen etwas langsamer. */
    public static void figure(DrawContext ctx, dev.pvputils.emote.Emotes.Emote e, int x, int y, int w, int h, float yaw, boolean active, net.minecraft.client.gui.ScreenRect clip) {
        float t = dev.pvputils.emote.Emotes.clock() * (active ? 1 : .75f) + (active ? 0 : e.key().hashCode() % 7), d = e.time() > 0 ? e.time() + .5f : 0; if (d > 0) t = t % d;
        Cos g = new Cos(); g.rx(9).ry(yaw).doll(CosSkins.self(), dev.pvputils.emote.Emotes.frame(e, t)); float s = Math.min(h / 50f, w / 36f); CosGui.add(ctx, g.out, x, y, w, h, s, 0, s * 18, clip);
    }

    /** Passende Größe und Mitte pro Karte, einmal ausgerechnet: {Radius um die Hochachse, unten, oben} */
    private static final Map<String, float[]> FIT = new java.util.HashMap<>();
    private static float[] fit(Def d, List<Q> l) {
        return FIT.computeIfAbsent(d.cat() + d.key(), k -> { float r = 1, a = 99, b = -99; for (Q q : l) if (q.kind() == Kind.LIT) for (int i = 0; i < 4; i++) { Vector3f p = new Vector3f(q.o()); if (i % 2 == 1) p.add(q.u()); if (i > 1) p.add(q.v()); r = Math.max(r, d.wings() ? Math.abs(p.x) * .98f : (float) Math.hypot(p.x, p.z)); a = Math.min(a, p.y); b = Math.max(b, p.y); } return new float[]{r, a, b}; });
    }
    private static final class Card { long at; float turn; List<Q> out; }
    private static final Map<Def, Card> CARDS = new java.util.IdentityHashMap<>();
    private static Consumer<Cos> scene(Def d, boolean hover) {
        Cos.Who me = CosSkins.self();
        return switch (d.cat()) {
            case HEAD, FACE -> g -> { g.doll(me, new Pose().only(1)); d.draw().draw(g); };
            case CAPE -> g -> { g.walk = .1f; d.draw().draw(g); };
            case AURA -> g -> { g.doll(me, new Pose().out(4)); d.draw().draw(g); };
            case ARMOR -> g -> { Pose po = new Pose().out(6).only(2 | 4 | 8); g.doll(me, po); sides(g, d, po, false); };
            case SHOULDER -> g -> { g.move(-5.9, 0, 0); d.draw().draw(g); };
            case TAIL -> g -> { g.move(0, 0, d.key().equals("skorpion") ? 3 : 8); d.draw().draw(g); };
            case SHOES -> g -> sides(g, d, new Pose(), false);
            case TRAIL -> g -> { g.move(0, 0, 14); steps(g, d, 5); };
            case PET -> g -> { g.walk = hover ? .8f : 0; d.draw().draw(g); };
            case WEAPON -> g -> { g.push().rz(-42).move(0, -5.5, 0); d.draw().draw(g); g.pop(); };
            case SKIN -> g -> g.doll(CosSkins.skinned(d.key(), me, Cosmetics.friendOf(Cat.SKIN)), new Pose().arms(14, 14).out(8).only(15));
            default -> g -> { g.card = true; d.draw().draw(g); };
        };
    }

    /** Vorschau einer einzelnen Karte im Feld (x, y, w, h); turn = zusätzliche Drehung. */
    public static void card(DrawContext ctx, Def d, int x, int y, int w, int h, boolean hover, float turn, net.minecraft.client.gui.ScreenRect clip) {
        Consumer<Cos> f = scene(d, hover); float[] b = FIT.get(d.cat() + d.key());
        if (b == null) b = fit(d, new View(0, 0).add(d.cat(), f).out);
        float yaw = switch (d.cat()) { case HEAD -> 28; case FACE -> 20; case BACK -> d.wings() ? 180 : 206; case CAPE -> 200; case WEAPON -> 0; case TAIL -> 142; case TRAIL -> 200; case SHOES -> 36; default -> 30; } + turn, pitch = d.wings() ? 6 : d.cat() == Cat.WEAPON ? 0 : d.cat() == Cat.AURA ? 18 : d.cat() == Cat.TRAIL ? 34 : 12;
        float r = d.cat() == Cat.AURA ? 17 : d.cat() == Cat.TRAIL ? 13 : d.cat() == Cat.PET && d.key().equals("drache") ? 10.5f : b[0], lo = d.cat() == Cat.AURA ? -3 : d.cat() == Cat.TRAIL ? -1 : b[1], hi = d.cat() == Cat.TRAIL ? 7 : b[2], q = Cos.sin(Math.toRadians(pitch)), tall = (hi - lo) * Cos.cos(Math.toRadians(pitch)) + 2 * r * q * .8f;
        if (d.cat() == Cat.PET && d.key().equals("slime")) { r = 6; lo = -1; hi = 8.5f; tall = 11; } // hüpft, braucht Platz
        float s = Math.min(w * .92f / (2 * r), h * .9f / tall);
        // ruhende Karten 25x pro Sekunde rechnen, nicht alle im selben Bild; die unter der Maus jedes Mal
        Card c = CARDS.computeIfAbsent(d, z -> new Card()); long n = System.nanoTime(); if (!reuse || hover || Math.abs(turn - c.turn) > .5f || n - c.at > 40_000_000L + (d.key().hashCode() & 7) * 1_500_000L) { c.at = n; c.turn = turn; c.out = new View(yaw, pitch).add(d.cat(), f).out; }
        CosGui.add(ctx, c.out, x, y, w, h, s, 0, (hi + lo) / 2 * Cos.cos(Math.toRadians(pitch)) * s, clip);
    }
}
