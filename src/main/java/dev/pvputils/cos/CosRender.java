package dev.pvputils.cos;

import dev.pvputils.cos.Cos.Kind;
import dev.pvputils.cos.Cos.Pose;
import dev.pvputils.cos.Cos.Q;
import dev.pvputils.cos.CosLibrary.Cat;
import dev.pvputils.cos.CosLibrary.Def;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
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
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix3f;
import org.joml.Matrix3x2f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Zeichnet die Flächen aus Cos: am Spieler, in der Welt oder flach im Menü. */
public final class CosRender {
    private CosRender() {}
    /** Wird gerade die Welt gezeichnet (und nicht eine Figur im Inventar)? */
    public static boolean world;
    /** Gezeichnete Flächen (nur für Tests) */
    public static int drawn;

    // ------------------------------------------------------------ 3D

    private static RenderLayer layer(Q q) {
        if (q.kind() == Kind.GLOW) return RenderLayers.beaconBeam(q.tex(), true);
        boolean soft = q.argb() >>> 24 < 255 || q.two();
        if (q.kind() == Kind.BRIGHT) return RenderLayers.beaconBeam(q.tex(), soft); // ganz ohne Licht und Schatten
        return soft ? RenderLayers.entityTranslucent(q.tex()) : RenderLayers.entityCutoutNoCull(q.tex());
    }
    private static Map<RenderLayer, List<Q>> split(List<Q> l) { Map<RenderLayer, List<Q>> m = new LinkedHashMap<>(); for (Q q : l) m.computeIfAbsent(layer(q), k -> new ArrayList<>()).add(q); return m; }

    public static void submit(List<Q> l, MatrixStack ms, OrderedRenderCommandQueue queue, int light) {
        drawn += l.size();
        split(l).forEach((layer, part) -> queue.submitCustom(ms, layer, (e, vc) -> { for (Q q : part) quad(vc, e, q, light); }));
    }
    static void draw(List<Q> l, MatrixStack ms, VertexConsumerProvider cons, int light) {
        drawn += l.size();
        MatrixStack.Entry e = ms.peek();
        split(l).forEach((layer, part) -> { VertexConsumer vc = cons.getBuffer(layer); for (Q q : part) quad(vc, e, q, light); });
    }
    private static void quad(VertexConsumer vc, MatrixStack.Entry e, Q q, int light) {
        Vector3f o = q.o(), u = q.u(), v = q.v(); int li = q.kind() == Kind.LIT ? light : 0xF000F0;
        v(vc, e, q, o.x, o.y, o.z, q.u0(), q.v0(), li); v(vc, e, q, o.x + v.x, o.y + v.y, o.z + v.z, q.u0(), q.v1(), li);
        v(vc, e, q, o.x + u.x + v.x, o.y + u.y + v.y, o.z + u.z + v.z, q.u1(), q.v1(), li); v(vc, e, q, o.x + u.x, o.y + u.y, o.z + u.z, q.u1(), q.v0(), li);
        if (q.kind() == Kind.LIT) return;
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

    // ------------------------------------------------------------ Am eigenen Spieler

    public static boolean isSelf(PlayerEntityRenderState s) { var p = MinecraftClient.getInstance().player; return p != null && s.id == p.getId(); }
    private static boolean armor(ItemStack s) { var e = s.get(DataComponentTypes.EQUIPPABLE); return e != null && e.assetId().isPresent(); }
    /** Flügel ersetzen die Elytra, wenn man das möchte. */
    public static boolean hideElytra(PlayerEntityRenderState s) { Def d = Cosmetics.def(Cat.BACK); return d != null && isSelf(s) && dev.pvputils.config.ModConfig.get().cosHideElytra && WINGS.contains(d.key()); }
    private static final java.util.Set<String> WINGS = java.util.Set.of("engel", "daemon", "drache", "fee", "phoenix", "schmetterling", "cyber", "eis", "rabe", "regenbogen", "knochen", "kristall");

    /** Hut, Gesicht und Rücken als Teil der Spieler-Figur (auch im Inventar und in der dritten Person). */
    public static final class Feature extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
        public Feature(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> c) { super(c); }
        @Override public void render(MatrixStack ms, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState s, float yaw, float pitch) {
            if (!Cosmetics.on() || s.invisible || s.spectator || !isSelf(s)) return;
            for (Cat k : new Cat[]{Cat.HEAD, Cat.FACE, Cat.BACK}) {
                Def d = Cosmetics.def(k);
                if (d == null) continue;
                boolean head = k != Cat.BACK; float size = Cosmetics.size(k) / 100f;
                ms.push();
                (head ? getContextModel().head : getContextModel().body).applyTransform(ms);
                ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(180)); ms.scale(1 / 16f, 1 / 16f, 1 / 16f); ms.translate(0, -24, 0);
                if (head) { float h = size * (armor(s.equippedHeadStack) ? 1.17f : 1), y = k == Cat.HEAD ? 31 : 28; ms.translate(0, y, 0); ms.scale(h, h, k == Cat.FACE && size != 1 ? 1 + (h - 1) * .4f : h); ms.translate(0, -y, 0); }
                else { ms.translate(0, 19, armor(s.equippedChestStack) ? -3 : -2); ms.scale(size, size, size); ms.translate(0, -19, 2); }
                Cos g = Cosmetics.canvas(k); g.walk = Math.min(1, s.limbSwingAmplitude); g.flying = s.isGliding;
                face(g, ms); d.draw().draw(g); submit(g.out, ms, queue, light);
                ms.pop();
            }
        }
    }

    // ------------------------------------------------------------ Vorschau im Menü

    private record Face(Q q, float depth) {}

    /** Flächen flach zeichnen: (cx, cy) = Nullpunkt, s = Bildschirm-Pixel pro Skin-Pixel. */
    public static void gui(DrawContext ctx, List<Q> l, float cx, float cy, float s) { gui(ctx, l, cx, cy, s, 0); }
    /** Reihenfolge von hinten nach vorne, ohne die Neigung der Ansicht (sonst liegen Bänder und Ringe falsch). */
    private static float depth(Q q, float pitch) {
        float y = q.o().y + (q.u().y + q.v().y) / 2, z = q.o().z + (q.u().z + q.v().z) / 2, c = Cos.cos(Math.toRadians(pitch)), n = Cos.sin(Math.toRadians(pitch));
        return z * c - y * n + .03f * (y * c + z * n) + (q.kind() == Kind.GLOW ? .6f : 0);
    }
    public static void gui(DrawContext ctx, List<Q> l, float cx, float cy, float s, float pitch) {
        List<Face> f = new ArrayList<>(l.size());
        for (Q q : l) if (q.two() || q.n().z > .001f) f.add(new Face(q, depth(q, pitch)));
        f.sort(Comparator.comparingDouble(Face::depth));
        var m = ctx.getMatrices();
        for (Face e : f) {
            Q q = e.q; float a = q.u().x * s, b = -q.u().y * s, c = q.v().x * s, d = -q.v().y * s, x = cx + q.o().x * s, y = cy - q.o().y * s, det = a * d - b * c;
            if (Math.abs(det) < .01f) continue;
            float u0 = q.u0() * 4096, v0 = q.v0() * 4096; int rw = Math.round((q.u1() - q.u0()) * 4096); if (rw == 0) rw = 1; int rh = Math.max(1, Math.round((q.v1() - q.v0()) * 4096));
            if (det < 0) { x += a; y += b; a = -a; b = -b; u0 += rw; rw = -rw; }
            int col = q.argb();
            if (q.kind() == Kind.LIT) { float z = Math.abs(q.n().z), li = Math.min(1, .56f + .34f * z + .26f * q.n().y + .1f * q.n().x); col = col & 0xFF000000 | Cos.mix(0, col & 0xFFFFFF, Math.max(.4f, li)); }
            m.pushMatrix(); m.mul(new Matrix3x2f(a / 16, b / 16, c / 16, d / 16, x, y));
            ctx.drawTexture(RenderPipelines.GUI_TEXTURED, q.tex(), 0, 0, u0, v0, 16, 16, rw, rh, 4096, 4096, col);
            m.popMatrix();
        }
        drawn += f.size();
    }

    /** Sammelt mehrere Cosmetics (jedes mit eigener Farbe) in einer gemeinsamen Ansicht. */
    public static final class View {
        final List<Q> out = new ArrayList<>(); final float yaw, pitch;
        public View(float yaw, float pitch) { this.yaw = yaw; this.pitch = pitch; }
        public View add(Cat k, Consumer<Cos> f) { Cos g = Cosmetics.canvas(k); g.rx(pitch).ry(yaw); f.accept(g); out.addAll(g.out); return this; }
        public void draw(DrawContext ctx, float cx, float cy, float s) { gui(ctx, out, cx, cy, s, pitch); }
    }

    private static void sized(Cos g, Cat k, double y, double z, Def d) { double s = Cosmetics.size(k) / 100.; g.push().move(0, y, z).scale(s).move(0, -y, -z); d.draw().draw(g); g.pop(); }
    static final double PET_SCALE = 1;

    /** Der eigene Spieler mit allem, was "of" für jede Kategorie liefert. (cx, floor) = Boden-Mitte. */
    public static void outfit(DrawContext ctx, float cx, float floor, float s, float yaw, float pitch, java.util.function.Function<Cat, Def> of, boolean walk) {
        View v = new View(yaw, pitch); Def skin = of.apply(Cat.SKIN); Cos.Who me = CosSkins.self();
        if (skin != null) me = CosSkins.skinned(skin.key(), me, Cosmetics.friendOf(Cat.SKIN));
        Cos.Who who = me; Def wp = of.apply(Cat.WEAPON), to = of.apply(Cat.TOTEM); float t = Cosmetics.canvas(Cat.SKIN).t, w = walk ? .8f : 0;
        Pose po = walk ? new Pose().walk(t, .7f) : new Pose().out(4 + Cos.sin(t * 1.6) * 1.5); if (wp != null) po.armR = 24; if (to != null) po.armL = 38;
        v.add(Cat.SKIN, g -> g.doll(who, po));
        for (Cat k : new Cat[]{Cat.HEAD, Cat.FACE, Cat.BACK, Cat.CAPE, Cat.AURA}) { Def d = of.apply(k); if (d != null) v.add(k, g -> { g.walk = k == Cat.AURA ? 0 : w; sized(g, k, k == Cat.HEAD ? 31 : k == Cat.FACE ? 28 : k == Cat.BACK ? 19 : 0, 0, d); }); }
        if (wp != null) v.add(Cat.WEAPON, g -> { g.push().move(-6, 22, 0).rx(-24).move(0, -9.5, .5).rx(78).scale(Cosmetics.size(Cat.WEAPON) / 100.); wp.draw().draw(g); g.pop(); });
        if (to != null) v.add(Cat.TOTEM, g -> { g.push().move(6, 22, 0).rx(-38).move(0, -9.5, 0).rx(38).move(0, -1, 1.5).scale(.62 * Cosmetics.size(Cat.TOTEM) / 100.); to.draw().draw(g); g.pop(); });
        Def pet = of.apply(Cat.PET), tr = of.apply(Cat.TRAIL);
        if (pet != null) v.add(Cat.PET, g -> { g.push().move(15, 0, 4).ry(-14).scale(Cosmetics.size(Cat.PET) / 100. * PET_SCALE); g.walk = w; pet.draw().draw(g); g.pop(); });
        if (tr != null) v.add(Cat.TRAIL, g -> trail(g, tr, 12, 3.2));
        v.draw(ctx, cx, floor, s);
    }

    /** Eine Beispiel-Spur nach hinten. */
    private static void trail(Cos g, Def d, int n, double step) {
        double off = g.t * 26 % step; int base = (int) (g.t * 26 / step);
        for (int k = 0; k < n; k++) { g.p = (float) ((k * step + off) / (n * step)); g.i = base - k + 100000; g.len = (float) step; g.push().move(0, 0, -3 - k * step - off); d.draw().draw(g); g.pop(); }
    }

    /** Vorschau einer einzelnen Karte. (cx, cy) = Mitte, h = Höhe des Felds in Bildschirm-Pixeln. */
    public static void card(DrawContext ctx, Def d, float cx, float cy, float h, boolean hover) {
        float t = System.currentTimeMillis() % 3_600_000L / 1000f, sway = hover ? t * 70 : 24 * Cos.sin(t * .8);
        switch (d.cat()) {
            case HEAD, FACE -> { float s = h / (d.key().equals("ufo") || d.key().equals("kumpel_kopf") ? 27 : 21); View v = new View(d.cat() == Cat.FACE ? 22 + sway * .8f : 20 + sway, 10); Cos.Who me = CosSkins.self(); v.add(Cat.SKIN, g -> g.doll(me, new Pose().only(1))).add(d.cat(), g -> d.draw().draw(g)).draw(ctx, cx, cy + s * (d.cat() == Cat.FACE ? 28 : d.key().equals("ufo") || d.key().equals("kumpel_kopf") ? 34 : 31.5f), s); }
            case BACK, CAPE -> { float s = h / (d.key().equals("kumpel_huckepack") ? 38 : 35); View v = new View(180 + 22 + sway * (hover ? 1 : .6f), 8); Cos.Who me = CosSkins.self(); v.add(Cat.SKIN, g -> g.doll(me, new Pose().out(4))).add(d.cat(), g -> d.draw().draw(g)).draw(ctx, cx, cy + s * 17.5f, s); }
            case AURA -> { float s = h / (d.key().equals("regen") || d.key().equals("schnee") ? 60 : 48); View v = new View(20 + (hover ? sway : 0), 20); Cos.Who me = CosSkins.self(); v.add(Cat.SKIN, g -> g.doll(me, new Pose().out(4))).add(Cat.AURA, g -> d.draw().draw(g)).draw(ctx, cx, cy + s * (s < h / 50 ? 25 : 19), s); }
            case TRAIL -> { float s = h / 38; View v = new View(-62 + (hover ? sway : 0), 22); Cos.Who me = CosSkins.self(); v.add(Cat.SKIN, g -> g.push().move(0, 0, 14).doll(me, new Pose().walk(g.t, .8f)).pop()).add(Cat.TRAIL, g -> g.push().move(0, 0, 14)).draw(ctx, cx, cy + s * 13, s); View w = new View(-62 + (hover ? sway : 0), 22); w.add(Cat.TRAIL, g -> { g.move(0, 0, 14); trail(g, d, 14, 2.8); }); w.draw(ctx, cx, cy + s * 13, s); }
            case PET -> { float s = h / 17; new View(28 + sway, 12).add(Cat.PET, g -> { g.walk = hover ? .9f : .25f; d.draw().draw(g); }).draw(ctx, cx, cy + s * 6.4f, s); }
            case TOTEM -> { float s = h / 21; new View(sway, 8).add(Cat.TOTEM, g -> d.draw().draw(g)).draw(ctx, cx, cy + s * 8.2f, s); }
            case WEAPON -> { float s = h / (d.key().equals("lichtschwert_rot") ? 29 : 21); new View(sway, 0).add(Cat.WEAPON, g -> { g.rz(-38).move(0, d.key().equals("lichtschwert_rot") ? 0 : -6, 0); d.draw().draw(g); }).draw(ctx, cx, cy, s); }
            case SKIN -> { float s = h / 23; Cos.Who me = CosSkins.skinned(d.key(), CosSkins.self(), Cosmetics.friendOf(Cat.SKIN)); new View(18 + sway, 6).add(Cat.SKIN, g -> g.doll(me, new Pose().arms(18, 18).out(9))).draw(ctx, cx, cy + s * 22, s); }
        }
    }
}
