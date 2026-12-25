package dev.pvputils.cos;

import dev.pvputils.config.ModConfig;
import dev.pvputils.cos.CosLibrary.Cat;
import dev.pvputils.cos.CosLibrary.Def;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/** Aura und Begleiter in der Welt: bei dir und bei anderen mit der Mod. */
public final class CosWorld {
    private CosWorld() {}
    /** Wo der Begleiter eines Spielers gerade ist */
    private static final class Pet { Vec3d pos; float yaw, walk, run; long at; }
    private static final Map<Integer, Pet> PETS = new HashMap<>();

    static void tick(MinecraftClient mc) { if (mc.player == null || mc.world == null) PETS.clear(); else PETS.keySet().removeIf(id -> mc.world.getEntityById(id) == null); }

    public static void render(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null || ctx.consumers() == null) return;
        for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
            boolean me = p == mc.player;
            // unsichtbare und schleichende Gegner darf nichts verraten
            if (p.isInvisible() || p.isSpectator() || p.isDead() || !me && (p.isSneaking() || !ModConfig.get().syncExtras)) { PETS.remove(p.getId()); continue; }
            Look l = Cosmetics.of(p); if (l != null) player(ctx, mc, p, l, me);
        }
    }

    private static void player(WorldRenderContext ctx, MinecraftClient mc, AbstractClientPlayerEntity p, Look l, boolean me) {
        boolean first = me && mc.options.getPerspective().isFirstPerson(); int mode = first ? ModConfig.get().cosFirst : 0;
        if (mode == 2) return;
        float td = mc.getRenderTickCounter().getTickProgress(false); Vec3d cam = mc.gameRenderer.getCamera().getCameraPos(), at = p.getLerpedPos(td);
        Def aura = mode == 0 ? l.def(Cat.AURA) : null, pd = l.def(Cat.PET);
        if (aura != null) { Cos g = canvas(l, Cat.AURA); var pm = Cosmetics.matrix(Cat.AURA, l.place(Cat.AURA), 1); if (pm != null) g.m.mul(pm); g.scale(l.size(Cat.AURA) / 100.); aura.draw().draw(g); draw(ctx, g, at, cam, mc); }
        if (pd != null) pet(ctx, mc, pd, l, p, at, cam, first, td); else PETS.remove(p.getId());
    }

    private static Cos canvas(Look l, Cat k) {
        Cos g = Cosmetics.canvas(l, k); var q = MinecraftClient.getInstance().gameRenderer.getCamera().getRotation();
        q.transform(new Vector3f(1, 0, 0), g.right); q.transform(new Vector3f(0, 1, 0), g.up); return g;
    }
    private static void draw(WorldRenderContext ctx, Cos g, Vec3d at, Vec3d cam, MinecraftClient mc) {
        MatrixStack ms = ctx.matrices(); ms.push(); ms.translate(at.x - cam.x, at.y - cam.y, at.z - cam.z); ms.scale(1 / 16f, 1 / 16f, 1 / 16f);
        CosRender.draw(g.out, ms, ctx.consumers(), WorldRenderer.getLightmapCoordinates(mc.world, BlockPos.ofFloored(at.x, at.y + .6, at.z))); ms.pop();
    }

    /** Der Begleiter läuft nebenher; in der Ego-Sicht links vorne, damit man es sieht. */
    private static void pet(WorldRenderContext ctx, MinecraftClient mc, Def d, Look l, AbstractClientPlayerEntity p, Vec3d at, Vec3d cam, boolean first, float td) {
        double yaw = Math.toRadians(MathHelper.lerpAngleDegrees(td, p.lastBodyYaw, p.bodyYaw)), fw = first ? 2.9 : .35, side = first ? -2.05 : -1.15;
        if (first) yaw = Math.toRadians(p.getYaw(td));
        int[] pl = l.place(Cat.PET); double px = Cosmetics.reach(Cat.PET) / 64.; if (pl != null) { fw += pl[2] * px; side += pl[0] * px; }
        Vec3d want = at.add(-Math.sin(yaw) * fw - Math.cos(yaw) * side * -1, 0, Math.cos(yaw) * fw - Math.sin(yaw) * side * -1);
        for (int k = 0; k < 2 && !mc.world.getBlockState(BlockPos.ofFloored(want.x, want.y + .05, want.z)).getCollisionShape(mc.world, BlockPos.ofFloored(want.x, want.y + .05, want.z)).isEmpty(); k++) want = want.add(0, 1 - MathHelper.fractionalPart(want.y), 0);
        Pet q = PETS.computeIfAbsent(p.getId(), i -> new Pet());
        long now = System.currentTimeMillis(); float dt = Math.min(.1f, (now - q.at) / 1000f); q.at = now;
        if (q.pos == null || q.pos.distanceTo(want) > 12) q.pos = want;
        Vec3d before = q.pos; q.pos = before.lerp(want, 1 - (float) Math.exp(-dt * 5.5));
        Vec3d mv = q.pos.subtract(before); double sp = dt <= 0 ? 0 : Math.hypot(mv.x, mv.z) / dt;
        q.walk += (Math.min(1, (float) sp / 3) - q.walk) * Math.min(1, dt * 8);
        float to = sp > .7 ? (float) Math.toDegrees(Math.atan2(mv.x, mv.z)) : first ? (float) Math.toDegrees(Math.atan2(cam.x - q.pos.x, cam.z - q.pos.z)) : -(float) Math.toDegrees(yaw);
        q.yaw += MathHelper.wrapDegrees(to - q.yaw) * Math.min(1, dt * 7);
        if (q.pos.add(0, .4, 0).distanceTo(cam) < .7) return;
        Cos g = canvas(l, Cat.PET); g.walk = q.walk; g.run = q.run = (q.run + dt * q.walk) % 3600; if (pl != null) g.move(0, pl[1] * px * 16, 0); g.ry(q.yaw); if (pl != null) g.move(0, 4, 0).ry(pl[3]).rx(pl[4]).rz(pl[5]).move(0, -4, 0); g.scale(l.size(Cat.PET) / 100.); d.draw().draw(g); draw(ctx, g, q.pos, cam, mc);
    }
}
