package dev.pvputils.play;

import dev.pvputils.config.ModConfig;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/** Eigene Hitboxen. Wie bei F3+B: nie durch Wände und nie bei unsichtbaren Spielern. */
public final class Hitbox {
    private Hitbox() {}
    /** Linie von a nach b mit Farbe (relativ zur Box-Mitte unten) */
    public interface Pen { void line(double x1, double y1, double z1, double x2, double y2, double z2, int argb); void face(double[] p, int argb); }
    private static long f3;
    /** Vom Mixin: Minecraft würde jetzt seine eigenen Hitboxen zeichnen. true = wir übernehmen */
    public static boolean replaces() { ModConfig c = ModConfig.get(); if (c.hitF3) f3 = System.currentTimeMillis(); return c.hitEnabled || c.hitF3; }
    private static boolean active(ModConfig c) { return c.hitEnabled || c.hitF3 && System.currentTimeMillis() - f3 < 250; }

    /** Farbe für dieses Objekt oder 0 = keine Box */
    private static int color(ModConfig c, Entity e, MinecraftClient mc) {
        if (e.isInvisible() || e.isSpectator()) return 0;
        if (e == mc.getCameraEntity() && mc.options.getPerspective().isFirstPerson()) return 0;
        int col;
        if (e == mc.player) col = c.hitSelf ? c.hitColor : 0;
        else if (e instanceof PlayerEntity) col = c.hitPlayers ? c.hitColor : 0;
        else if (e instanceof EndCrystalEntity) col = c.hitCrystals ? c.hitCrystalColor : 0;
        else if (e instanceof ItemEntity) col = c.hitItems ? c.hitOtherColor : 0;
        else if (e instanceof ProjectileEntity) col = c.hitProjectiles ? c.hitOtherColor : 0;
        else if (e instanceof LivingEntity) col = c.hitMobs ? c.hitOtherColor : 0;
        else col = c.hitOther ? c.hitOtherColor : 0;
        if (col == 0) return 0;
        if (c.hitHurt && e instanceof LivingEntity l && l.hurtTime > 0) return 0xFF000000 | c.hitHurtColor;
        return 0xFF000000 | (c.hitRainbow ? java.awt.Color.HSBtoRGB((System.currentTimeMillis() % 4000) / 4000f, .75f, 1) : col);
    }

    public static void render(WorldRenderContext ctx) {
        ModConfig c = ModConfig.get(); MinecraftClient mc = MinecraftClient.getInstance();
        if (!active(c) || mc.world == null || mc.options.hudHidden && !c.hitEnabled || ctx.consumers() == null) return;
        Vec3d cam = mc.gameRenderer.getCamera().getCameraPos(); float td = mc.getRenderTickCounter().getTickProgress(false); double max = (double) c.hitRange * c.hitRange;
        List<Entity> seen = new ArrayList<>(); List<Integer> cols = new ArrayList<>();
        for (Entity e : mc.world.getEntities()) { int k; if (e.squaredDistanceTo(cam) <= max && (k = color(c, e, mc)) != 0) { seen.add(e); cols.add(k); } }
        if (seen.isEmpty()) return;
        MatrixStack ms = ctx.matrices(); MatrixStack.Entry m = ms.peek(); int a = Math.round(c.hitAlpha * 2.55f); float w = c.hitWidth / 10f;
        // erst alle Flächen, dann alle Linien (jede Zeichenart nur einmal öffnen)
        for (int pass = c.hitFill > 0 ? 0 : 1; pass < 2; pass++) {
            VertexConsumer vc = ctx.consumers().getBuffer(pass == 0 ? RenderLayers.debugQuads() : RenderLayers.linesTranslucent());
            for (int i = 0; i < seen.size(); i++) {
                Entity e = seen.get(i); Vec3d p = e.getLerpedPos(td), d = p.subtract(e.getEntityPos()); Box b = e.getBoundingBox().offset(d.subtract(cam)); Vec3d look = e.getRotationVec(td);
                boolean lines = pass == 1;
                shape(c, b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ, e instanceof LivingEntity ? e.getStandingEyeHeight() : -1, look.x, look.y, look.z, cols.get(i), new Pen() {
                    @Override public void line(double x1, double y1, double z1, double x2, double y2, double z2, int rgb) {
                        if (!lines) return; float nx = (float) (x2 - x1), ny = (float) (y2 - y1), nz = (float) (z2 - z1), l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz); if (l < 1e-4f) return; nx /= l; ny /= l; nz /= l; int k = a << 24 | rgb & 0xFFFFFF;
                        vc.vertex(m, (float) x1, (float) y1, (float) z1).color(k).normal(m, nx, ny, nz).lineWidth(w); vc.vertex(m, (float) x2, (float) y2, (float) z2).color(k).normal(m, nx, ny, nz).lineWidth(w);
                    }
                    @Override public void face(double[] q, int argb) { if (!lines) for (int j = 0; j < 12; j += 3) vc.vertex(m, (float) q[j], (float) q[j + 1], (float) q[j + 2]).color(argb); }
                });
            }
        }
    }

    /** Eine Box nach den Einstellungen malen (auch für die Vorschau im Menü). */
    public static void shape(ModConfig c, double x0, double y0, double z0, double x1, double y1, double z1, double eye, double lx, double ly, double lz, int col, Pen p) {
        if (c.hitFill > 0) {
            int f = Math.round(c.hitFill * 2.55f) << 24 | col & 0xFFFFFF;
            p.face(new double[]{x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1}, f);
            if (c.hitStyle != 2) { p.face(new double[]{x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0}, f); p.face(new double[]{x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0}, f); p.face(new double[]{x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1}, f); p.face(new double[]{x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0}, f); p.face(new double[]{x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1}, f); }
        }
        double[][] e = {{x0, y0, z0, x1, y0, z0}, {x1, y0, z0, x1, y0, z1}, {x1, y0, z1, x0, y0, z1}, {x0, y0, z1, x0, y0, z0}, {x0, y1, z0, x1, y1, z0}, {x1, y1, z0, x1, y1, z1}, {x1, y1, z1, x0, y1, z1}, {x0, y1, z1, x0, y1, z0}, {x0, y0, z0, x0, y1, z0}, {x1, y0, z0, x1, y1, z0}, {x1, y0, z1, x1, y1, z1}, {x0, y0, z1, x0, y1, z1}};
        for (int i = 0; i < (c.hitStyle == 2 ? 4 : 12); i++) {
            double[] q = e[i];
            if (c.hitStyle != 1) { p.line(q[0], q[1], q[2], q[3], q[4], q[5], col); continue; }
            double f = .28, dx = (q[3] - q[0]) * f, dy = (q[4] - q[1]) * f, dz = (q[5] - q[2]) * f;
            p.line(q[0], q[1], q[2], q[0] + dx, q[1] + dy, q[2] + dz, col); p.line(q[3], q[4], q[5], q[3] - dx, q[4] - dy, q[5] - dz, col);
        }
        if (eye <= 0) return; double ey = y0 + eye, mx = (x0 + x1) / 2, mz = (z0 + z1) / 2;
        if (c.hitEye) { int k = c.hitEyeColor; p.line(x0, ey, z0, x1, ey, z0, k); p.line(x1, ey, z0, x1, ey, z1, k); p.line(x1, ey, z1, x0, ey, z1, k); p.line(x0, ey, z1, x0, ey, z0, k); }
        if (c.hitLook) { double l = c.hitLookLen / 10.; p.line(mx, ey, mz, mx + lx * l, ey + ly * l, mz + lz * l, c.hitLookColor); }
    }
    public static void toggle(MinecraftClient mc) {
        ModConfig c = ModConfig.get(); c.hitEnabled = !c.hitEnabled; ModConfig.save();
        if (mc.player != null) mc.player.sendMessage(net.minecraft.text.Text.literal("Hitboxen " + (c.hitEnabled ? "an" : "aus")), true);
    }
}
