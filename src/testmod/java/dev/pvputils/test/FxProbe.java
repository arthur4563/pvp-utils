package dev.pvputils.test;

import dev.pvputils.config.ModConfig;
import dev.pvputils.fx.FxLibrary;
import dev.pvputils.fx.FxPerson;
import dev.pvputils.fx.PopEffects;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;

import java.util.List;
import java.util.function.Consumer;

/** Misst Ausdehnung und Rechenzeit der Effekte, ohne etwas auf den Bildschirm zu zeichnen. */
final class FxProbe {
    private static final class Count implements VertexConsumer {
        long n, in; float cx, cy, cz, far, tx, ty; org.joml.Vector3f f = new org.joml.Vector3f(), r = new org.joml.Vector3f(), u = new org.joml.Vector3f();
        @Override public VertexConsumer vertex(float x, float y, float z) { n++; float a = x - cx, b = y - cy, c = z - cz; far = Math.max(far, a * a + b * b + c * c); float d = f.dot(x, y, z); if (d > .05f && Math.abs(r.dot(x, y, z)) < d * tx && Math.abs(u.dot(x, y, z)) < d * ty) in++; return this; }
        @Override public VertexConsumer color(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer color(int c) { return this; }
        @Override public VertexConsumer texture(float u, float v) { return this; }
        @Override public VertexConsumer overlay(int u, int v) { return this; }
        @Override public VertexConsumer light(int u, int v) { return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { return this; }
        @Override public VertexConsumer lineWidth(float w) { return this; }
    }

    static void run(MinecraftClient mc, Consumer<String> log) {
        ModConfig c = ModConfig.get(); boolean snd = c.popFxSound; c.popFxSound = false;
        Count vc = new Count(); MatrixStack ms = new MatrixStack(); VertexConsumerProvider cons = l -> vc;
        WorldRenderContext ctx = (WorldRenderContext) java.lang.reflect.Proxy.newProxyInstance(FxProbe.class.getClassLoader(), new Class[]{WorldRenderContext.class},
                (p, m, a) -> m.getName().equals("consumers") ? cons : m.getName().equals("matrices") ? ms : null);
        Vec3d cam = mc.gameRenderer.getCamera().getCameraPos(), at = new Vec3d(cam.x, mc.player.getY(), cam.z);
        FxPerson.Who who = new FxPerson.Who(mc.player.getSkin().body().texturePath(), false, 0, 0xF000F0);
        // Ausdehnung um (0, 1.5, 0), geteilt durch die Effekt-Größe
        StringBuilder b = new StringBuilder(); float max = 0;
        for (FxLibrary.Def d : FxLibrary.all()) {
            if (d.fx() == null) continue;
            float s = d.kind() == FxLibrary.Kind.SMALL ? 1.5f : 1.2f; vc.far = 0;
            Vec3d pos = at.add(0, 0, 14); vc.cx = (float) (pos.x - cam.x); vc.cy = (float) (pos.y - cam.y) + 1.5f * s; vc.cz = (float) (pos.z - cam.z);
            for (int seed = 0; seed < 3; seed++) { PopEffects.clear(); PopEffects.play(mc.world, pos, d.key(), true, who); for (int i = 0; i < 40; i++) { PopEffects.testAt = i / 40f; PopEffects.render(ctx); } }
            float r = (float) Math.sqrt(vc.far) / s; max = Math.max(max, r); b.append(d.key()).append('=').append(String.format("%.1f", r)).append(' ');
        }
        log.accept("PROBE Radius max " + max + ": " + b);
        // Aus jeder Richtung: Was im Bild wäre, darf nie weggelassen werden
        try {
            var cm = mc.gameRenderer.getCamera(); float yaw = cm.getYaw(), pitch = cm.getPitch(); var set = net.minecraft.client.render.Camera.class.getDeclaredMethod("setRotation", float.class, float.class); set.setAccessible(true);
            java.util.Random rnd = new java.util.Random(4); int wrong = 0, seen = 0, left = 0, total = 0; StringBuilder w = new StringBuilder();
            vc.ty = (float) Math.tan(Math.toRadians(mc.options.getFov().getValue() / 2.0)); vc.tx = vc.ty * mc.getWindow().getFramebufferWidth() / mc.getWindow().getFramebufferHeight();
            for (FxLibrary.Def d : FxLibrary.all()) for (int k = 0; k < 120; k++) {
                if (d.fx() == null) continue;
                set.invoke(cm, rnd.nextFloat() * 360, rnd.nextFloat() * 120 - 60); vc.f.set(cm.getHorizontalPlane()); vc.u.set(cm.getVerticalPlane()); vc.r.set(cm.getDiagonalPlane());
                double an = rnd.nextDouble() * 6.283, dist = 1 + rnd.nextDouble() * 24; PopEffects.clear(); PopEffects.play(mc.world, at.add(Math.cos(an) * dist, rnd.nextDouble() * 8 - 4, Math.sin(an) * dist), d.key(), true, who); PopEffects.testAt = rnd.nextFloat();
                PopEffects.testAll = true; vc.in = 0; PopEffects.render(ctx); boolean in = vc.in > 0; PopEffects.testAll = false; PopEffects.render(ctx);
                total++; if (in) seen++; if (PopEffects.drawn == 0) { left++; if (in) { wrong++; w.append(d.key()).append(' '); } }
            }
            set.invoke(cm, yaw, pitch);
            log.accept("PROBE Sichtfeld " + (wrong == 0 ? "OK" : "FEHLER " + wrong + " " + w) + ": von " + total + " im Bild " + seen + ", weggelassen " + left);
        } catch (Exception e) { log.accept("PROBE Sichtfeld FEHLER " + e); }
        List<FxLibrary.Def> pool = FxLibrary.pool(true); PopEffects.testAt = .5f;
        for (String scene : new String[]{"warm", "vorne", "hinten", "40 Blöcke weg"}) {
            PopEffects.clear(); double dz = scene.equals("hinten") ? -14 : scene.startsWith("40") ? 40 : 8;
            for (int i = 0; i < 10; i++) PopEffects.play(mc.world, at.add(i - 5, 0, dz), pool.get(pool.size() - 1 - i).key(), true, who);
            for (int i = 0; i < 150; i++) PopEffects.render(ctx);
            vc.n = 0; long t = System.nanoTime(); for (int i = 0; i < 300; i++) PopEffects.render(ctx); t = System.nanoTime() - t;
            log.accept("PROBE 10 Kill-Effekte " + scene + ": " + t / 300000 + " µs pro Bild, " + vc.n / 300 + " Ecken");
        }
        PopEffects.testAt = -1; PopEffects.clear(); c.popFxSound = snd;
    }
}
