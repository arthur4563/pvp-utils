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
    public static void begin() { world = true; Cosmetics.sway(MinecraftClient.getInstance()); }
    /** Gezeichnete Flächen (nur für Tests) */
    public static int drawn;

    // ------------------------------------------------------------ 3D

    private static RenderLayer layer(Q q) {
        if (q.kind() == Kind.GLOW) return RenderLayers.beaconBeam(q.tex(), true);
        if (q.kind() == Kind.SHINE) return RenderLayers.eyes(q.tex()); // leuchtet im Dunkeln, liegt genau auf der Fläche darunter
        return q.argb() >>> 24 < 255 ? RenderLayers.entityTranslucent(q.tex()) : RenderLayers.entityCutoutNoCull(q.tex());
    }
    private static Map<RenderLayer, List<Q>> split(List<Q> l) { Map<RenderLayer, List<Q>> m = new LinkedHashMap<>(); for (Kind k : Kind.values()) { Identifier tex = null; boolean soft = false; List<Q> cur = null; for (Q q : l) if (q.kind() == k) { boolean f = q.argb() >>> 24 < 255; if (cur == null || q.tex() != tex || f != soft) { tex = q.tex(); soft = f; cur = m.computeIfAbsent(layer(q), x -> new ArrayList<>()); } cur.add(q); } } return m; }

    public static void submit(List<Q> l, MatrixStack ms, OrderedRenderCommandQueue queue, int light) {
        drawn += l.size();
        // erst die Modelle, dann die leuchtende Schicht, dann der Schein
        split(l).forEach((layer, part) -> queue.getBatchingQueue(part.getFirst().kind().ordinal()).submitCustom(ms, layer, (e, vc) -> { for (Q q : part) quad(vc, e, q, light); }));
    }
    static void draw(List<Q> l, MatrixStack ms, VertexConsumerProvider cons, int light) {
        drawn += l.size();
        MatrixStack.Entry e = ms.peek();
        split(l).forEach((layer, part) -> { VertexConsumer vc = cons.getBuffer(layer); for (Q q : part) quad(vc, e, q, light); });
    }
    private static void quad(VertexConsumer vc, MatrixStack.Entry e, Q q, int light) {
        Vector3f o = q.o(), u = q.u(), v = q.v(); int li = q.kind() == Kind.LIT ? light : 0xF000F0;
        v(vc, e, q, o.x, o.y, o.z, q.u0(), q.v0(), li); v(vc, e, q, o.x + v.x, o.y + v.y, o.z + v.z, q.u0(), q.v1(), li);
        Vector3f b = q.bend(); v(vc, e, q, o.x + u.x + v.x + b.x, o.y + u.y + v.y + b.y, o.z + u.z + v.z + b.z, q.u1(), q.v1(), li); v(vc, e, q, o.x + u.x, o.y + u.y, o.z + u.z, q.u1(), q.v0(), li);
        if (q.kind() != Kind.GLOW) return;
        // diese Zeichenart zeigt nur die Vorderseite: Rückseite dazu
        v(vc, e, q, o.x + u.x, o.y + u.y, o.z + u.z, q.u1(), q.v0(), li); v(vc, e, q, o.x + u.x + v.x, o.y + u.y + v.y, o.z + u.z + v.z, q.u1(), q.v1(), li);
        v(vc, e, q, o.x + v.x, o.y + v.y, o.z + v.z, q.u0(), q.v1(), li); v(vc, e, q, o.x, o.y, o.z, q.u0(), q.v0(), li);
    }
    private static void v(VertexConsumer vc, MatrixStack.Entry e, Q q, float x, float y, float z, float u, float v, int light) {
        VertexConsumer c = vc.vertex(e, x, y, z).color(q.argb()).texture(u, v).overlay(OverlayTexture.DEFAULT_UV).light(light);
        if (q.kind() == Kind.LIT) c.normal(e, q.n().x, q.n().y, q.n().z); else c.normal(0, 1, 0);
    }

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
        Cos g = Cosmetics.state(Cosmetics.canvas(l, Cat.CAPE), l, Math.min(1, s.limbSwingAmplitude), s.isGliding);
        // so weit offen wie die echte Elytra (angelegt 15 Grad, ganz offen 90 Grad)
        glider(g, CosSkins.cape(l.pick(Cat.CAPE), l), Math.max(0, Math.min(1, (Math.abs(s.leftWingRoll) - .3f) / 1.1f)), l.size(Cat.CAPE) / 100f); submit(g.out, ms, queue, light); ms.pop(); return true;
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
            for (Cat k : new Cat[]{Cat.HEAD, Cat.FACE, Cat.BACK}) {
                Def d = l.def(k);
                if (d == null || k == Cat.BACK && d.wings() && wearsElytra(s) && l.elytra() == 2) continue;
                boolean head = k != Cat.BACK; float size = l.size(k) / 100f;
                ms.push();
                (head ? getContextModel().head : getContextModel().body).applyTransform(ms);
                ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(180)); ms.scale(1 / 16f, 1 / 16f, 1 / 16f); ms.translate(0, -24, 0);
                place(ms, k, l, 1);
                if (head) { float h = size * (armor(s.equippedHeadStack) ? 1.17f : 1), y = k == Cat.HEAD ? 31 : 28; ms.translate(0, y, 0); ms.scale(h, h, k == Cat.FACE && size != 1 ? 1 + (h - 1) * .4f : h); ms.translate(0, -y, 0); }
                else { ms.translate(0, 19, armor(s.equippedChestStack) ? -3 : -2); ms.scale(size, size, size); ms.translate(0, -19, 2); }
                Cos g = Cosmetics.state(Cosmetics.canvas(l, k), l, Math.min(1, s.limbSwingAmplitude), s.isGliding);
                g.far = !l.self && s.squaredDistanceToCamera > 14 * 14; face(g, ms); d.draw().draw(g); submit(g.out, ms, queue, light);
                ms.pop();
            }
        }
    }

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
    private static void sized(Cos g, Cat k, double y, Def d) { double s = Cosmetics.size(k) / 100.; g.push(); placed(g, k); g.move(0, y, 0).scale(s).move(0, -y, 0); d.draw().draw(g); g.pop(); }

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
        for (Cat k : new Cat[]{Cat.HEAD, Cat.FACE, Cat.BACK, Cat.CAPE, Cat.AURA}) { Def d = of.apply(k); if (fly > .01f && d != null) { if (k == Cat.CAPE) { if (el == 2) v.add(k, g -> glider(g, CosSkins.cape(d.key()), fly, Cosmetics.size(k) / 100f)); continue; } if (k == Cat.BACK && d.wings() && el == 2) continue; } if (d != null) v.add(k, g -> sized(g, k, k == Cat.HEAD ? 31 : k == Cat.FACE ? 28 : k == Cat.BACK ? 19 : k == Cat.CAPE ? 24 : 0, d)); }
        if (wp != null) v.add(Cat.WEAPON, g -> { g.push().move(-6, 22, 0).rx(-24 - i).move(0, -9.5, .5).rx(78); placed(g, Cat.WEAPON); g.scale(Cosmetics.size(Cat.WEAPON) / 100.); CosLibrary.hold(wp, g); g.pop(); });
        if (to != null) v.add(Cat.TOTEM, g -> { g.push().move(6, 22, 0).rx(-38 + i).move(0, -9.5, 0).rx(38 - i).move(0, -1, 1.5).scale(.62); placed(g, Cat.TOTEM); g.scale(Cosmetics.size(Cat.TOTEM) / 100.); to.draw().draw(g); g.pop(); });
        if (pet != null) v.add(Cat.PET, g -> { g.push().move(14, 0, 5); placed(g, Cat.PET); g.ry(-16).scale(Cosmetics.size(Cat.PET) / 100.); pet.draw().draw(g); g.pop(); });
        float s = outfitScale(w, h); CosGui.add(ctx, v.out, x, y, w, h, s, 0, s * 17.5f, null);
    }

    /** Passende Größe und Mitte pro Karte, einmal ausgerechnet: {Radius um die Hochachse, unten, oben} */
    private static final Map<String, float[]> FIT = new java.util.HashMap<>();
    private static float[] fit(Def d, List<Q> l) {
        return FIT.computeIfAbsent(d.cat() + d.key(), k -> { float r = 1, a = 99, b = -99; for (Q q : l) if (q.kind() == Kind.LIT) for (int i = 0; i < 4; i++) { Vector3f p = new Vector3f(q.o()); if (i % 2 == 1) p.add(q.u()); if (i > 1) p.add(q.v()); r = Math.max(r, d.wings() ? Math.abs(p.x) * .98f : (float) Math.hypot(p.x, p.z)); a = Math.min(a, p.y); b = Math.max(b, p.y); } return new float[]{r, a, b}; });
    }
    private static Consumer<Cos> scene(Def d, boolean hover) {
        Cos.Who me = CosSkins.self();
        return switch (d.cat()) {
            case HEAD, FACE -> g -> { g.doll(me, new Pose().only(1)); d.draw().draw(g); };
            case CAPE -> g -> { g.walk = .1f; d.draw().draw(g); };
            case AURA -> g -> { g.doll(me, new Pose().out(4)); d.draw().draw(g); };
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
        float yaw = switch (d.cat()) { case HEAD -> 28; case FACE -> 20; case BACK -> d.wings() ? 180 : 206; case CAPE -> 200; case WEAPON -> 0; default -> 30; } + turn, pitch = d.wings() ? 6 : d.cat() == Cat.WEAPON ? 0 : d.cat() == Cat.AURA ? 18 : 12;
        float r = d.cat() == Cat.AURA ? 17 : d.cat() == Cat.PET && d.key().equals("drache") ? 10.5f : b[0], lo = d.cat() == Cat.AURA ? -3 : b[1], hi = b[2], q = Cos.sin(Math.toRadians(pitch)), tall = (hi - lo) * Cos.cos(Math.toRadians(pitch)) + 2 * r * q * .8f;
        float s = Math.min(w * .92f / (2 * r), h * .9f / tall);
        CosGui.add(ctx, new View(yaw, pitch).add(d.cat(), f).out, x, y, w, h, s, 0, (hi + lo) / 2 * Cos.cos(Math.toRadians(pitch)) * s, clip);
    }
}
