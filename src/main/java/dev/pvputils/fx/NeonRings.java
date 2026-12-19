package dev.pvputils.fx;

import dev.pvputils.config.ModConfig;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/** Leuchtende Neon-Ringe, die sich beim Pop um den Spieler ausbreiten (nur bei dir sichtbar). */
public final class NeonRings {
    public static final String[] PATTERNS = {"Durchgehend", "Gestrichelt", "Gepunktet", "Doppelt"};
    private record Ring(Vec3d pos, long startMs) {}
    private static final List<Ring> RINGS = new ArrayList<>();
    private static final int SEG = 96;

    private NeonRings() {}

    /** Von PopEvents: ein Pop oder Tod ist passiert. */
    public static void fire(Vec3d pos, boolean self, boolean byMe, boolean death, boolean mace) {
        ModConfig c = ModConfig.get();
        if (!c.ringEnabled) return;
        if (!PopEvents.whoOk(c.ringWho, self, byMe) || !PopEvents.modeOk(c.ringMode, death, mace)) return;
        add(pos);
    }

    public static void add(Vec3d pos) {
        if (RINGS.size() > 30) RINGS.remove(0);
        RINGS.add(new Ring(pos, System.currentTimeMillis()));
    }

    /** Zum Testen im Menü: vor dir. */
    public static void preview() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        Vec3d look = mc.player.getRotationVec(1f);
        add(mc.player.getEntityPos().add(look.x * 4, 0, look.z * 4));
    }

    /** Gesamtdauer eines Ring-Effekts in Sekunden (alle Kreise). */
    public static float totalSeconds(ModConfig c) {
        return ((c.ringCount - 1) * c.ringSpacing / 100f + c.ringDuration / 10f) / Math.max(0.1f, c.ringSpeed / 10f);
    }

    /** Zustand eines Kreises k zur Zeit t (Sekunden): {Radius, Höhe, Deckkraft 0..1} oder null. */
    public static float[] circle(ModConfig c, int k, float t) {
        float speed = Math.max(0.1f, c.ringSpeed / 10f);
        float tt = t * speed - k * c.ringSpacing / 100f;
        float dur = Math.max(0.1f, c.ringDuration / 10f);
        if (tt < 0 || tt > dur) return null;
        float p = tt / dur;
        float e = 1f - (1f - p) * (1f - p);
        float r = c.ringStart / 10f + (c.ringMax / 10f - c.ringStart / 10f) * e;
        float y = c.ringHeight / 10f + k * c.ringGap / 10f + c.ringRise / 10f * t + 0.05f;
        float a = p < 0.08f ? p / 0.08f : (c.ringFade ? 1f - (p - 0.08f) / 0.92f : (p > 0.9f ? (1f - p) / 0.1f : 1f));
        return new float[]{r, y, a * c.ringOpacity / 100f};
    }

    /** Farbe an Stelle u (0..1 rund um den Ring) zur Zeit t. */
    public static int color(ModConfig c, float u, float t) {
        float spin = t * c.ringSpin / 10f;
        if (c.ringRainbow) return java.awt.Color.HSBtoRGB(((u + spin + t * 0.3f) % 1f + 1f) % 1f, 0.75f, 1f) & 0xFFFFFF;
        if (c.ringGradient) {
            float f = (float) (0.5 + 0.5 * Math.sin((u + spin) * Math.PI * 2));
            return mix(c.ringColor, c.ringColor2, f);
        }
        return c.ringColor & 0xFFFFFF;
    }

    /** Ob das Stück an Stelle u beim gewählten Muster sichtbar ist. */
    public static boolean visible(ModConfig c, float u, float t) {
        float v = ((u + t * c.ringSpin / 10f) % 1f + 1f) % 1f;
        return switch (c.ringPattern) {
            case 1 -> ((int) (v * 24)) % 2 == 0;
            case 2 -> (v * 48) % 1f < 0.4f;
            default -> true;
        };
    }

    private static int mix(int a, int b, float t) {
        int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }

    public static void render(WorldRenderContext ctx) {
        if (RINGS.isEmpty()) return;
        ModConfig c = ModConfig.get();
        long now = System.currentTimeMillis();
        float total = totalSeconds(c);
        RINGS.removeIf(r -> (now - r.startMs) / 1000f > total + 0.1f);
        if (RINGS.isEmpty() || ctx.consumers() == null) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        Vec3d cam = mc.gameRenderer.getCamera().getCameraPos();
        MatrixStack ms = ctx.matrices();
        VertexConsumer vc = ctx.consumers().getBuffer(RenderLayers.lightning());
        ms.push();
        MatrixStack.Entry e = ms.peek();
        float half = c.ringThickness / 200f, glow = c.ringGlowSize / 100f;
        for (Ring ring : RINGS) {
            float t = (now - ring.startMs) / 1000f;
            for (int k = 0; k < c.ringCount; k++) {
                float[] st = circle(c, k, t);
                if (st == null) continue;
                float cx = (float) (ring.pos.x - cam.x), cz = (float) (ring.pos.z - cam.z), y = (float) (ring.pos.y - cam.y) + st[1];
                int alpha = Math.round(255 * st[2]);
                drawRing(vc, e, c, cx, y, cz, st[0], half, glow, alpha, t);
                if (c.ringPattern == 3) drawRing(vc, e, c, cx, y, cz, st[0] * 0.82f, half * 0.7f, glow * 0.6f, alpha * 3 / 4, t);
            }
        }
        ms.pop();
    }

    private static void drawRing(VertexConsumer vc, MatrixStack.Entry e, ModConfig c, float cx, float y, float cz, float r, float half, float glow, int alpha, float t) {
        // heller Kern + weicher Schein nach innen und außen
        band(vc, e, c, cx, y, cz, r - half, r + half, alpha, alpha, t);
        if (c.ringGlow && glow > 0) {
            band(vc, e, c, cx, y, cz, r + half, r + half + glow, alpha * 2 / 3, 0, t);
            band(vc, e, c, cx, y, cz, r - half - glow * 0.8f, r - half, 0, alpha * 2 / 3, t);
        }
    }

    /** Flacher Ring zwischen Radius r1 (Deckkraft a1) und r2 (Deckkraft a2). */
    private static void band(VertexConsumer vc, MatrixStack.Entry e, ModConfig c, float cx, float y, float cz, float r1, float r2, int a1, int a2, float t) {
        r1 = Math.max(0, r1);
        if (r2 <= r1) return;
        for (int i = 0; i < SEG; i++) {
            float u0 = i / (float) SEG, u1 = (i + 1) / (float) SEG;
            if (!visible(c, (u0 + u1) / 2f, t)) continue;
            double t0 = u0 * Math.PI * 2, t1 = u1 * Math.PI * 2;
            float c0 = (float) Math.cos(t0), s0 = (float) Math.sin(t0), c1 = (float) Math.cos(t1), s1 = (float) Math.sin(t1);
            int col0 = color(c, u0, t), col1 = color(c, u1, t);
            int i0 = (a1 << 24) | col0, o0 = (a2 << 24) | col0, i1 = (a1 << 24) | col1, o1 = (a2 << 24) | col1;
            // beide Seiten, damit der Ring von oben und unten sichtbar ist
            vc.vertex(e, cx + c0 * r1, y, cz + s0 * r1).color(i0);
            vc.vertex(e, cx + c0 * r2, y, cz + s0 * r2).color(o0);
            vc.vertex(e, cx + c1 * r2, y, cz + s1 * r2).color(o1);
            vc.vertex(e, cx + c1 * r1, y, cz + s1 * r1).color(i1);
            vc.vertex(e, cx + c1 * r1, y, cz + s1 * r1).color(i1);
            vc.vertex(e, cx + c1 * r2, y, cz + s1 * r2).color(o1);
            vc.vertex(e, cx + c0 * r2, y, cz + s0 * r2).color(o0);
            vc.vertex(e, cx + c0 * r1, y, cz + s0 * r1).color(i0);
        }
    }
}
