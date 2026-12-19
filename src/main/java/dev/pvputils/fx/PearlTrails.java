package dev.pvputils.fx;

import dev.pvputils.config.ModConfig;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** Leuchtende Spur hinter geworfenen Enderperlen (nur bei dir sichtbar). */
public final class PearlTrails {
    public static final String[] WHO = {"Alle", "Gegner", "Eigene"};
    public static final String[] STYLES = {"Band", "Punkte", "Doppelt", "Funken"};
    private record Land(Vec3d pos, long ms) {}
    private static final List<Land> LANDS = new ArrayList<>();
    private record Point(Vec3d pos, long ms) {}
    private static final class Trail { final List<Point> pts = new ArrayList<>(); boolean alive, landed; Vec3d last; }
    private static final Map<Integer, Trail> TRAILS = new HashMap<>();

    private PearlTrails() {}

    public static void tick(MinecraftClient mc) {
        ModConfig c = ModConfig.get();
        if (mc.world == null || mc.player == null || !c.pearlTrail) { TRAILS.clear(); return; }
        long now = System.currentTimeMillis();
        for (Trail t : TRAILS.values()) t.alive = false;
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof EnderPearlEntity pearl)) continue;
            boolean own = pearl.getOwner() == mc.player;
            if (c.pearlTrailWho == 1 && own) continue;
            if (c.pearlTrailWho == 2 && !own) continue;
            Trail t = TRAILS.computeIfAbsent(e.getId(), k -> new Trail());
            t.alive = true;
            t.last = e.getEntityPos();
            t.pts.add(new Point(t.last, now));
            if (c.pearlTrailStyle == 3) sparks(mc, c, t.last, now);
        }
        // Perle verschwunden = gelandet
        for (Trail t : TRAILS.values()) if (!t.alive && !t.landed && t.last != null) {
            t.landed = true;
            if (c.pearlTrailLand) LANDS.add(new Land(t.last, now));
        }
        LANDS.removeIf(l -> now - l.ms > 900);
        long life = c.pearlTrailLength * 100L;
        for (Iterator<Map.Entry<Integer, Trail>> it = TRAILS.entrySet().iterator(); it.hasNext(); ) {
            Trail t = it.next().getValue();
            t.pts.removeIf(p -> now - p.ms > life);
            if (t.pts.isEmpty()) it.remove();
        }
    }

    private static void sparks(MinecraftClient mc, ModConfig c, Vec3d p, long now) {
        java.util.Random r = new java.util.Random();
        for (int i = 0; i < 3; i++) {
            int col = color(c, r.nextFloat(), now);
            mc.world.addParticleClient(new net.minecraft.particle.DustParticleEffect(col, 0.6f + c.pearlTrailWidth / 20f), true, true,
                    p.x + (r.nextDouble() - 0.5) * 0.2, p.y + (r.nextDouble() - 0.5) * 0.2, p.z + (r.nextDouble() - 0.5) * 0.2, 0, 0, 0);
        }
    }

    public static void render(WorldRenderContext ctx) {
        if ((TRAILS.isEmpty() && LANDS.isEmpty()) || ctx.consumers() == null) return;
        ModConfig c = ModConfig.get();
        MinecraftClient mc = MinecraftClient.getInstance();
        Vec3d cam = mc.gameRenderer.getCamera().getCameraPos();
        long now = System.currentTimeMillis();
        float life = c.pearlTrailLength * 100f;
        float td = mc.getRenderTickCounter().getTickProgress(false);
        MatrixStack ms = ctx.matrices();
        VertexConsumer vc = ctx.consumers().getBuffer(RenderLayers.lightning());
        ms.push();
        MatrixStack.Entry e = ms.peek();
        float w = c.pearlTrailWidth / 100f, op = c.pearlTrailOpacity / 100f, glow = c.pearlTrailGlowSize / 10f;
        for (Map.Entry<Integer, Trail> en : TRAILS.entrySet()) {
            if (c.pearlTrailStyle == 3) continue; // Funken sind Partikel
            List<Point> pts = new ArrayList<>(en.getValue().pts);
            // aktuelle, weich zwischen zwei Ticks berechnete Position als letzter Punkt
            if (en.getValue().alive && mc.world != null && mc.world.getEntityById(en.getKey()) instanceof EnderPearlEntity p)
                pts.add(new Point(p.getLerpedPos(td), now));
            if (pts.size() < 2) continue;
            for (int i = 0; i < pts.size() - 1; i++) {
                Point a = pts.get(i), b = pts.get(i + 1);
                float fa = 1f - (now - a.ms) / life, fb = 1f - (now - b.ms) / life;
                if (fa <= 0 && fb <= 0) continue;
                fa = Math.max(0, fa); fb = Math.max(0, fb);
                float aa = (c.pearlTrailFade ? fa : 1f) * op, ab = (c.pearlTrailFade ? fb : 1f) * op;
                float wa = c.pearlTrailTaper ? w * (0.25f + 0.75f * fa) : w, wb = c.pearlTrailTaper ? w * (0.25f + 0.75f * fb) : w;
                int ca = color(c, Math.min(1f, (1f - fa) * 1.8f), now), cb = color(c, Math.min(1f, (1f - fb) * 1.8f), now);
                int ka = (Math.round(255 * aa) << 24) | ca, kb = (Math.round(255 * ab) << 24) | cb;
                switch (c.pearlTrailStyle) {
                    case 1 -> dot(vc, e, cam, a.pos, wa * 1.6f, ka);
                    case 2 -> {
                        Vec3d side = sideOf(cam, a.pos, b.pos);
                        if (side != null) {
                            Vec3d o1 = side.multiply(w * 1.8 + 0.04), o2 = side.multiply(-w * 1.8 - 0.04);
                            ribbon(vc, e, cam, a.pos.add(o1), b.pos.add(o1), wa * 0.45f, wb * 0.45f, ka, kb);
                            ribbon(vc, e, cam, a.pos.add(o2), b.pos.add(o2), wa * 0.45f, wb * 0.45f, ka, kb);
                        }
                    }
                    default -> ribbon(vc, e, cam, a.pos, b.pos, wa, wb, ka, kb);
                }
                if (c.pearlTrailGlow && glow > 1f)
                    ribbon(vc, e, cam, a.pos, b.pos, wa * glow, wb * glow, (Math.round(70 * aa) << 24) | ca, (Math.round(70 * ab) << 24) | cb);
            }
        }
        // Landepunkt: kleiner Ring, der sich ausbreitet
        for (Land l : LANDS) {
            float p = (now - l.ms) / 900f;
            if (p < 0 || p > 1) continue;
            float r = 0.2f + 1.1f * (1f - (1f - p) * (1f - p));
            int a = Math.round(255 * (1f - p) * op);
            ring(vc, e, (float) (l.pos.x - cam.x), (float) (l.pos.y - cam.y) + 0.05f, (float) (l.pos.z - cam.z), r - w * 0.4f, r + w * 0.4f, (a << 24) | color(c, 0, now));
            if (c.pearlTrailGlow) ring(vc, e, (float) (l.pos.x - cam.x), (float) (l.pos.y - cam.y) + 0.05f, (float) (l.pos.z - cam.z), r + w * 0.4f, r + w * 2f, ((a / 4) << 24) | color(c, 0, now));
        }
        ms.pop();
    }

    /** Farbe an Stelle u (0 = Spitze, 1 = Ende der Spur). */
    public static int color(ModConfig c, float u, long now) {
        if (c.pearlTrailRainbow) return java.awt.Color.HSBtoRGB((u + now / 1500f) % 1f, 0.75f, 1f) & 0xFFFFFF;
        if (c.pearlTrailGradient) return mix(c.pearlTrailColor, c.pearlTrailColor2, Math.max(0, Math.min(1, u)));
        return c.pearlTrailColor & 0xFFFFFF;
    }

    private static int mix(int a, int b, float t) {
        int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }

    private static Vec3d sideOf(Vec3d cam, Vec3d a, Vec3d b) {
        Vec3d dir = b.subtract(a);
        Vec3d side = dir.crossProduct(a.add(b).multiply(0.5).subtract(cam));
        return side.lengthSquared() < 1e-9 ? null : side.normalize();
    }

    /** Zur Kamera gedrehtes Quadrat (für den Stil "Punkte"). */
    private static void dot(VertexConsumer vc, MatrixStack.Entry e, Vec3d cam, Vec3d p, float size, int col) {
        Vec3d to = cam.subtract(p);
        if (to.lengthSquared() < 1e-6) return;
        Vec3d right = to.crossProduct(new Vec3d(0, 1, 0));
        if (right.lengthSquared() < 1e-9) right = new Vec3d(1, 0, 0);
        right = right.normalize().multiply(size / 2);
        Vec3d up = right.crossProduct(to).normalize().multiply(size / 2);
        Vec3d c0 = p.subtract(cam);
        Vec3d q1 = c0.add(right).add(up), q2 = c0.subtract(right).add(up), q3 = c0.subtract(right).subtract(up), q4 = c0.add(right).subtract(up);
        v(vc, e, q1, col); v(vc, e, q2, col); v(vc, e, q3, col); v(vc, e, q4, col);
        v(vc, e, q4, col); v(vc, e, q3, col); v(vc, e, q2, col); v(vc, e, q1, col);
    }

    /** Flacher Ring am Boden (Landepunkt). */
    private static void ring(VertexConsumer vc, MatrixStack.Entry e, float cx, float y, float cz, float r1, float r2, int col) {
        r1 = Math.max(0, r1);
        int seg = 48;
        for (int i = 0; i < seg; i++) {
            double t0 = i * Math.PI * 2 / seg, t1 = (i + 1) * Math.PI * 2 / seg;
            float c0 = (float) Math.cos(t0), s0 = (float) Math.sin(t0), c1 = (float) Math.cos(t1), s1 = (float) Math.sin(t1);
            vc.vertex(e, cx + c0 * r1, y, cz + s0 * r1).color(col); vc.vertex(e, cx + c0 * r2, y, cz + s0 * r2).color(col);
            vc.vertex(e, cx + c1 * r2, y, cz + s1 * r2).color(col); vc.vertex(e, cx + c1 * r1, y, cz + s1 * r1).color(col);
            vc.vertex(e, cx + c1 * r1, y, cz + s1 * r1).color(col); vc.vertex(e, cx + c1 * r2, y, cz + s1 * r2).color(col);
            vc.vertex(e, cx + c0 * r2, y, cz + s0 * r2).color(col); vc.vertex(e, cx + c0 * r1, y, cz + s0 * r1).color(col);
        }
    }

    /** Ein zur Kamera gedrehtes Band von a nach b (beide Seiten). */
    private static void ribbon(VertexConsumer vc, MatrixStack.Entry e, Vec3d cam, Vec3d a, Vec3d b, float wa, float wb, int colA, int colB) {
        Vec3d dir = b.subtract(a);
        if (dir.lengthSquared() < 1e-6) return;
        Vec3d mid = a.add(b).multiply(0.5).subtract(cam);
        Vec3d side = dir.crossProduct(mid);
        if (side.lengthSquared() < 1e-9) return;
        side = side.normalize();
        Vec3d a1 = a.subtract(cam).add(side.multiply(wa / 2)), a2 = a.subtract(cam).subtract(side.multiply(wa / 2));
        Vec3d b1 = b.subtract(cam).add(side.multiply(wb / 2)), b2 = b.subtract(cam).subtract(side.multiply(wb / 2));
        v(vc, e, a1, colA); v(vc, e, a2, colA); v(vc, e, b2, colB); v(vc, e, b1, colB);
        v(vc, e, b1, colB); v(vc, e, b2, colB); v(vc, e, a2, colA); v(vc, e, a1, colA);
    }

    private static void v(VertexConsumer vc, MatrixStack.Entry e, Vec3d p, int col) {
        vc.vertex(e, (float) p.x, (float) p.y, (float) p.z).color(col);
    }
}
