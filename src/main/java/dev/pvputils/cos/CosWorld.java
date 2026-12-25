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


/** Aura und Begleiter des eigenen Spielers in der Welt. */
public final class CosWorld {
    private CosWorld() {}
    private static Vec3d pet;
    private static float petYaw, petWalk;
    private static long petAt;

    static void tick(MinecraftClient mc) { if (mc.player == null || mc.world == null) pet = null; }

    public static void render(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance(); ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || ctx.consumers() == null || !Cosmetics.on() || p.isInvisible() || p.isSpectator()) return;
        boolean first = mc.options.getPerspective().isFirstPerson(); int mode = first ? ModConfig.get().cosFirst : 0;
        if (mode == 2) return;
        float td = mc.getRenderTickCounter().getTickProgress(false); Vec3d cam = mc.gameRenderer.getCamera().getCameraPos(), at = p.getLerpedPos(td);
        Def aura = mode == 0 ? Cosmetics.def(Cat.AURA) : null, pd = Cosmetics.def(Cat.PET);
        if (aura != null) { Cos g = canvas(Cat.AURA); g.scale(Cosmetics.size(Cat.AURA) / 100.); aura.draw().draw(g); draw(ctx, g, at, cam, mc); }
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

    /** Der Begleiter läuft neben dir her; in der Ego-Sicht links vorne, damit man es sieht. */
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
        Cos g = canvas(Cat.PET); g.walk = petWalk; g.ry(petYaw).scale(Cosmetics.size(Cat.PET) / 100.); d.draw().draw(g); draw(ctx, g, pet, cam, mc);
    }
}
