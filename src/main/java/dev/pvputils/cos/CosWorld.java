package dev.pvputils.cos;

import dev.pvputils.config.ModConfig;
import dev.pvputils.cos.CosLibrary.Cat;
import dev.pvputils.cos.CosLibrary.Def;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;

/** Aura, Spur und Haustier des eigenen Spielers in der Welt. */
public final class CosWorld {
    private CosWorld() {}
    private record Point(Vec3d pos, long ms, int i, float yaw, float len) {}
    private static final Deque<Point> TRAIL = new ArrayDeque<>();
    private static final long LIFE = 1300;
    private static Vec3d last, pet;
    private static float petYaw, petWalk;
    private static long petAt;
    private static int count;

    public static void clear() { TRAIL.clear(); last = pet = null; }
    /** Für Tests */
    public static int trail() { return TRAIL.size(); }

    static void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null) { clear(); return; }
        long now = System.currentTimeMillis();
        while (!TRAIL.isEmpty() && now - TRAIL.peekLast().ms > LIFE) TRAIL.removeLast();
        Vec3d at = p.getEntityPos();
        if (Cosmetics.def(Cat.TRAIL) == null || p.isInvisible() || last != null && last.distanceTo(at) > 6) { TRAIL.clear(); last = at; return; }
        if (last == null) last = at;
        double d = last.distanceTo(at);
        if (d < .16) return;
        // schnelle Bewegung: Zwischenpunkte, damit die Spur keine Lücken hat
        int n = (int) Math.min(10, Math.ceil(d / .28)); Vec3d dir = at.subtract(last); float yaw = (float) Math.toDegrees(Math.atan2(dir.x, dir.z));
        for (int k = 1; k <= n; k++) TRAIL.addFirst(new Point(last.lerp(at, k / (double) n), now, count++, yaw, (float) (d / n)));
        while (TRAIL.size() > 90) TRAIL.removeLast();
        last = at;
    }

    public static void render(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance(); ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || ctx.consumers() == null || !Cosmetics.on() || p.isInvisible() || p.isSpectator()) return;
        boolean first = mc.options.getPerspective().isFirstPerson(); int mode = first ? ModConfig.get().cosFirst : 0;
        if (mode == 2) return;
        float td = mc.getRenderTickCounter().getTickProgress(false); Vec3d cam = mc.gameRenderer.getCamera().getCameraPos(), at = p.getLerpedPos(td);
        Def aura = Cosmetics.def(Cat.AURA), trail = Cosmetics.def(Cat.TRAIL), pd = Cosmetics.def(Cat.PET);
        if (mode == 0) {
            if (aura != null) { Cos g = canvas(Cat.AURA); g.scale(Cosmetics.size(Cat.AURA) / 100.); aura.draw().draw(g); draw(ctx, g, at, cam, mc); }
            if (trail != null) { long now = System.currentTimeMillis(); double s = Cosmetics.size(Cat.TRAIL) / 100.;
                Cos g = canvas(Cat.TRAIL); // alle Punkte in einem Rutsch, von der aktuellen Stelle aus gerechnet
                for (Iterator<Point> it = TRAIL.descendingIterator(); it.hasNext(); ) { Point q = it.next(); float age = (now - q.ms) / (float) LIFE; if (age >= 1 || first && q.pos.distanceTo(at) < 1.2) continue; g.p = age; g.i = q.i; g.len = (float) (q.len * 16 / s);
                    Vec3d o = q.pos.subtract(at).multiply(16); g.push().move(o.x, o.y, o.z).ry(q.yaw).scale(s); trail.draw().draw(g); g.pop(); }
                draw(ctx, g, at, cam, mc); }
        }
        if (pd != null) pet(ctx, mc, pd, p, at, cam, first, td); else pet = null;
    }

    private static Cos canvas(Cat k) {
        Cos g = Cosmetics.canvas(k); var q = MinecraftClient.getInstance().gameRenderer.getCamera().getRotation();
        q.transform(new Vector3f(1, 0, 0), g.right); q.transform(new Vector3f(0, 1, 0), g.up); return g;
    }
    private static void draw(WorldRenderContext ctx, Cos g, Vec3d at, Vec3d cam, MinecraftClient mc) {
        MatrixStack ms = ctx.matrices(); ms.push(); ms.translate(at.x - cam.x, at.y - cam.y, at.z - cam.z); ms.scale(1 / 16f, 1 / 16f, 1 / 16f);
        CosRender.draw(g.out, ms, ctx.consumers(), WorldRenderer.getLightmapCoordinates(mc.world, BlockPos.ofFloored(at.x, at.y + .6, at.z))); ms.pop();
    }

    /** Das Haustier läuft neben dir her; in der Ego-Sicht links vorne, damit man es sieht. */
    private static void pet(WorldRenderContext ctx, MinecraftClient mc, Def d, ClientPlayerEntity p, Vec3d at, Vec3d cam, boolean first, float td) {
        double yaw = Math.toRadians(MathHelper.lerpAngleDegrees(td, p.lastBodyYaw, p.bodyYaw)), fw = first ? 2.9 : .35, side = first ? -2.05 : -1.15;
        if (first) yaw = Math.toRadians(p.getYaw(td));
        Vec3d want = at.add(-Math.sin(yaw) * fw - Math.cos(yaw) * side * -1, 0, Math.cos(yaw) * fw - Math.sin(yaw) * side * -1);
        for (int k = 0; k < 2 && !mc.world.getBlockState(BlockPos.ofFloored(want.x, want.y + .05, want.z)).getCollisionShape(mc.world, BlockPos.ofFloored(want.x, want.y + .05, want.z)).isEmpty(); k++) want = want.add(0, 1 - MathHelper.fractionalPart(want.y), 0);
        long now = System.currentTimeMillis(); float dt = Math.min(.1f, (now - petAt) / 1000f); petAt = now;
        if (pet == null || pet.distanceTo(want) > 12) pet = want;
        Vec3d before = pet; float k = 1 - (float) Math.exp(-dt * 5.5); pet = pet.lerp(want, k);
        Vec3d mv = pet.subtract(before); double sp = dt <= 0 ? 0 : Math.hypot(mv.x, mv.z) / dt;
        petWalk += (Math.min(1, (float) sp / 3) - petWalk) * Math.min(1, dt * 8);
        float to = sp > .7 ? (float) Math.toDegrees(Math.atan2(mv.x, mv.z)) : first ? (float) Math.toDegrees(Math.atan2(cam.x - pet.x, cam.z - pet.z)) : -(float) Math.toDegrees(yaw);
        petYaw += MathHelper.wrapDegrees(to - petYaw) * Math.min(1, dt * 7);
        if (pet.add(0, .4, 0).distanceTo(cam) < .7) return;
        Cos g = canvas(Cat.PET); g.walk = petWalk; g.ry(petYaw).scale(Cosmetics.size(Cat.PET) / 100. * CosRender.PET_SCALE); d.draw().draw(g); draw(ctx, g, pet, cam, mc);
    }
}
