package dev.pvputils.fx;

import dev.pvputils.config.ModConfig;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Pop- und Kill-Effekte: spielt die eigenen Effekte aus FxLibrary in der Welt ab (nur bei dir sichtbar). */
public final class PopEffects {
    public static final String RANDOM = "zufall";
    public static final String[] POP_KINDS = {"Alle Pops", "Nur Mace-Pops"};
    public static final String[] COLORS = {"Original", "Eigene", "Regenbogen"};
    private record Active(Vec3d pos, FxLibrary.Def def, long start, int seed, boolean kill) {}
    private static final List<Active> ACTIVE = new ArrayList<>();
    private static final Random RND = new Random();
    private static final List<int[]> BOLTS = new ArrayList<>();
    private static final FxCanvas.World CANVAS = new FxCanvas.World();
    private static int boltId = -100000;

    private PopEffects() {}

    public static String name(String key) { FxLibrary.Def d = FxLibrary.get(key); return d == null ? "Zufall" : d.name(); }

    /** Welcher Effekt läuft bei einem Pop bzw. Kill? */
    public static String styleFor(boolean kill) { ModConfig c = ModConfig.get(); return kill && c.popFxKillOwn ? c.popFxKillStyle : c.popFxStyle; }

    /** Ist der Effekt für Pops bzw. Kills eingeschaltet? */
    public static boolean on(boolean kill) { ModConfig c = ModConfig.get(); return c.popFxEnabled && (kill ? c.popFxKill : c.popFxPop); }
    /** Laufende Effekte (für Tests) */
    public static int active() { return ACTIVE.size(); }

    /** Von PopEvents: ein Pop oder Tod ist passiert. */
    public static void fire(Vec3d pos, boolean self, boolean byMe, boolean death, boolean mace) {
        ModConfig c = ModConfig.get();
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!on(death) || mc.world == null || !PopEvents.whoOk(c.popFxWho, self, byMe)) return;
        if (!death && c.popFxPopKind == 1 && !mace) return;
        play(mc.world, pos, styleFor(death), death);
    }

    /** Zum Testen: vor dir. */
    public static void preview(boolean kill) { preview(styleFor(kill), kill); }
    public static void preview(String style, boolean kill) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;
        Vec3d look = Vec3d.fromPolar(0, mc.player.getYaw());
        play(mc.world, mc.player.getEntityPos().add(look.multiply(5)), style, kill);
    }

    public static void play(ClientWorld w, Vec3d pos, String style, boolean kill) {
        ModConfig c = ModConfig.get();
        FxLibrary.Def d = FxLibrary.get(style);
        if (d == null) { List<FxLibrary.Def> l = FxLibrary.pool(kill); d = l.get(RND.nextInt(l.size())); }
        pos = pos.add(0, c.popFxHeight / 10.0, 0);
        if (d.fx() == null) { bolt(w, pos.x, pos.y, pos.z); return; }
        if (ACTIVE.size() >= 12) ACTIVE.remove(0);
        ACTIVE.add(new Active(pos, d, System.currentTimeMillis(), RND.nextInt(1 << 20), kill));
        if (c.popFxSound && c.popFxVolume > 0) for (FxLibrary.Snd s : d.sounds())
            w.playSoundClient(pos.x, pos.y, pos.z, s.s(), SoundCategory.MASTER, c.popFxVolume / 100f * s.vol(), s.pitch() * (.96f + RND.nextFloat() * .08f), false);
    }

    /** Große Effekte werden bei Pops kleiner gezeigt, kleine bei Kills etwas größer. */
    static float size(FxLibrary.Def d, boolean kill) {
        ModConfig c = ModConfig.get(); boolean small = d.kind() == FxLibrary.Kind.SMALL;
        return kill ? c.popFxKillSize / 100f * (small ? 1.5f : 1.2f) : c.popFxSize / 100f * (small ? 1f : .6f);
    }

    /** Zeit, Farben und Menge für einen Effekt einstellen und zeichnen. */
    private static void run(FxCanvas g, FxLibrary.Def d, float t, int seed, float amount) {
        ModConfig c = ModConfig.get();
        g.t = t; g.dur = d.dur(); g.p = t / d.dur(); g.seed = seed; g.amount = amount; g.alpha = c.popFxOpacity / 100f;
        g.c1 = d.c1(); g.c2 = d.c2();
        if (c.popFxColorMode == 1) { g.c1 = c.popFxColor1; g.c2 = c.popFxColor2; }
        else if (c.popFxColorMode == 2) { float h = t * .35f + seed % 100 / 100f; g.c1 = java.awt.Color.HSBtoRGB(h % 1, .72f, 1) & 0xFFFFFF; g.c2 = java.awt.Color.HSBtoRGB((h + .3f) % 1, .72f, 1) & 0xFFFFFF; }
        d.fx().draw(g);
    }

    public static void render(WorldRenderContext ctx) {
        if (ACTIVE.isEmpty()) return;
        ModConfig c = ModConfig.get();
        MinecraftClient mc = MinecraftClient.getInstance();
        long now = System.currentTimeMillis();
        float speed = c.popFxSpeed / 100f;
        ACTIVE.removeIf(a -> (now - a.start) / 1000f * speed >= a.def.dur());
        if (ACTIVE.isEmpty() || ctx.consumers() == null || mc.world == null) return;
        var cam = mc.gameRenderer.getCamera();
        Vec3d cp = cam.getCameraPos();
        FxCanvas.World g = CANVAS;
        g.vc = ctx.consumers().getBuffer(RenderLayers.beaconBeam(FxCanvas.ATLAS, true));
        g.e = ctx.matrices().peek();
        Quaternionf q = cam.getRotation();
        q.transform(new Vector3f(1, 0, 0), g.right); q.transform(new Vector3f(0, 1, 0), g.up);
        for (Active a : ACTIVE) {
            g.size = size(a.def, a.kill);
            g.ox = (float) (a.pos.x - cp.x); g.oy = (float) (a.pos.y - cp.y); g.oz = (float) (a.pos.z - cp.z);
            g.cam.set(-g.ox / g.size, -g.oy / g.size, -g.oz / g.size);
            // bei vielen Effekten gleichzeitig etwas sparen
            run(g, a.def, (now - a.start) / 1000f * speed, a.seed, c.popFxAmount / 100f * (ACTIVE.size() > 5 ? .6f : 1f));
        }
    }

    /** Vorschau im Menü: läuft in Schleife. (cx, floor) = Boden-Mitte, scale = Pixel pro Block. */
    public static void draw2d(DrawContext ctx, String style, float cx, float floor, float scale, float amount, int offset, boolean kill) {
        long now = System.currentTimeMillis() + offset;
        List<FxLibrary.Def> l = FxLibrary.pool(kill);
        FxLibrary.Def d = FxLibrary.get(style);
        if (d == null) d = l.get(1 + (int) (now / 3200 % (l.size() - 1))); // Zufall: zeigt reihum alle
        float speed = ModConfig.get().popFxSpeed / 100f, loop = d.dur() + .35f, t = now % 3_600_000L / 1000f * speed % loop;
        FxCanvas.Gui g = new FxCanvas.Gui(ctx, cx, floor, d.kind() == FxLibrary.Kind.SMALL ? scale * 1.35f : scale);
        if (d.fx() == null) { bolt2d(g, t); return; }
        if (t < d.dur()) run(g, d, t, 7 + offset, amount * Math.min(1.2f, ModConfig.get().popFxAmount / 100f));
    }

    /** Kleiner Blitz nur für die Vorschau. */
    private static void bolt2d(FxCanvas g, float t) {
        float a = Math.max(0, 1 - t * 1.6f), x = 0, y = 3.6f;
        g.seed = (int) (t * 9);
        for (int i = 0; i < 7 && a > 0; i++) { float nx = i == 6 ? 0 : g.rs(i, 1) * .45f, ny = y - .52f; g.laser(x, y, 0, nx, Math.max(0, ny), 0, .16f, 0xBFD9FF, a); x = nx; y = ny; }
    }

    /** Echter Minecraft-Blitz, nur im eigenen Spiel (macht keinen Schaden, wird nach 1 Sekunde entfernt). */
    private static void bolt(ClientWorld w, double x, double y, double z) {
        LightningEntity e = new LightningEntity(EntityType.LIGHTNING_BOLT, w);
        e.setCosmetic(true);
        e.setId(boltId--);
        e.refreshPositionAfterTeleport(x, y, z);
        w.addEntity(e);
        BOLTS.add(new int[]{e.getId(), 25});
        if (ModConfig.get().popFxSound && ModConfig.get().popFxVolume > 0)
            w.playSoundClient(x, y, z, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.PLAYERS, ModConfig.get().popFxVolume / 100f * 0.6f, 1f, false);
    }

    public static void tick(MinecraftClient mc) {
        if (mc.world == null) ACTIVE.clear();
        for (int i = BOLTS.size() - 1; i >= 0; i--) {
            int[] b = BOLTS.get(i);
            if (--b[1] <= 0) {
                if (mc.world != null && mc.world.getEntityById(b[0]) != null) mc.world.removeEntity(b[0], Entity.RemovalReason.DISCARDED);
                BOLTS.remove(i);
            }
        }
    }
}
