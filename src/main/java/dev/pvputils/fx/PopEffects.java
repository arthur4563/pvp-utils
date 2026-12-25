package dev.pvputils.fx;

import dev.pvputils.config.ModConfig;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerSkinType;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/** Pop- und Kill-Effekte: spielt die eigenen Effekte aus FxLibrary in der Welt ab (nur bei dir sichtbar). */
public final class PopEffects {
    public static final String RANDOM = "zufall";
    public static final String[] POP_KINDS = {"Alle Pops", "Nur Mace-Pops"};
    public static final String[] COLORS = {"Original", "Eigene", "Regenbogen"};
    private record Active(Vec3d pos, FxLibrary.Def def, long start, int seed, boolean kill, FxPerson.Who who, float yaw, float amount, Style style) {}
    /** Wie ein Effekt aussieht: Art, Favoriten für "Zufall", Farben, Größe usw. in Prozent, mit Figur */
    public record Style(String key, List<String> fav, int colorMode, int c1, int c2, int size, int speed, int opacity, int amount, int height, boolean person) {}
    /** Eigener Stil aus den Einstellungen. */
    public static Style own(boolean kill) { ModConfig c = ModConfig.get(); return new Style(styleFor(kill), favorites(kill), c.popFxColorMode, c.popFxColor1, c.popFxColor2, kill ? c.popFxKillSize : c.popFxSize, c.popFxSpeed, c.popFxOpacity, c.popFxAmount, c.popFxHeight, c.popFxPerson); }
    /** Fremder Effekt behält seinen Stil, eigene folgen immer den Einstellungen. */
    private static Style of(Active a) { return a.style != null ? a.style : own(a.kill); }
    /** Geräusche, die erst mitten im Effekt kommen */
    private record Later(long when, Vec3d pos, FxLibrary.Snd snd) {}
    private static final List<Later> LATER = new ArrayList<>();
    /** Tote Spieler, deren Körper gerade der Effekt zeigt */
    private record Hidden(Entity e, Vec3d pos, long since) {}
    private static final List<Hidden> HIDDEN = new ArrayList<>();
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
    public static String lastKey() { return ACTIVE.isEmpty() ? null : ACTIVE.getLast().def.key(); }
    /** Effekte, die im letzten Bild zu sehen waren (für Tests) */
    public static int drawn;
    /** Nur für Tests: nichts weglassen */
    public static boolean testAll;
    /** Nur für Tests: Effekte an einer festen Stelle (0..1) anhalten, unter 0 = aus. */
    public static float testAt = -1;
    public static void clear() { ACTIVE.clear(); }
    /** Nur für Tests: gezeichnete Bilder und Skin der letzten Figur. */
    public static int frames;
    public static net.minecraft.util.Identifier lastSkin() { return ACTIVE.isEmpty() || ACTIVE.getLast().who == null ? null : ACTIVE.getLast().who.skin(); }

    /** Von PopEvents: ein Pop oder Tod ist passiert. */
    public static void fire(Vec3d pos, boolean self, boolean byMe, boolean death, boolean mace) { fire(pos, self, byMe, death, mace, null, null); }
    public static void fire(Vec3d pos, boolean self, boolean byMe, boolean death, boolean mace, Entity victim, UUID killer) {
        ModConfig c = ModConfig.get();
        MinecraftClient mc = MinecraftClient.getInstance();
        // hat jemand anderes mit der Mod getötet, läuft sein Kill-Effekt statt deinem
        Style other = death && c.popFxEnabled && c.syncKills && !byMe ? dev.pvputils.sync.Sync.kill(killer) : null;
        if (mc.world == null) return;
        if (other == null && (!on(death) || !PopEvents.whoOk(death ? c.popFxKillWho : c.popFxWho, self, byMe))) return;
        if (!death && c.popFxPopKind == 1 && !mace) return;
        FxPerson.Who who = null;
        if (death && (other != null ? other.person : c.popFxPerson) && victim instanceof AbstractClientPlayerEntity p) { who = who(p.getSkin(), p.getBodyYaw(), light(mc.world, pos)); HIDDEN.add(new Hidden(p, p.getEntityPos(), System.currentTimeMillis())); }
        play(mc.world, pos, other != null ? other.key : styleFor(death), death, who, other);
    }

    private static FxPerson.Who who(SkinTextures s, float yaw, int light) { return new FxPerson.Who(s.body().texturePath(), s.model() == PlayerSkinType.SLIM, (float) Math.toRadians(-yaw), light); }
    private static int light(ClientWorld w, Vec3d pos) { // auch nachts gut zu sehen
        int l = WorldRenderer.getLightmapCoordinates(w, BlockPos.ofFloored(pos.x, pos.y + 1, pos.z));
        return LightmapTextureManager.pack(Math.max(11, LightmapTextureManager.getBlockLightCoordinates(l)), LightmapTextureManager.getSkyLightCoordinates(l));
    }
    /** Die umfallende Original-Leiche ausblenden, solange der Effekt die Figur zeigt. Lebende Spieler nie. */
    public static boolean hides(Entity e) {
        if (HIDDEN.isEmpty() || !(e instanceof LivingEntity l)) return false;
        // Manche Server schicken falsche Leben: dann nur kurz und nur an der Todesstelle ausblenden
        for (Hidden h : HIDDEN) if (h.e == e) { long ms = System.currentTimeMillis() - h.since; return l.isDead() ? ms < 3000 : ms < 1000 && e.getEntityPos().distanceTo(h.pos) < 3; }
        return false;
    }

    /** Zum Testen: vor dir. */
    public static void preview(boolean kill) { preview(styleFor(kill), kill); }
    public static void preview(String style, boolean kill) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;
        Vec3d look = Vec3d.fromPolar(0, mc.player.getYaw());
        Vec3d pos = mc.player.getEntityPos().add(look.multiply(5));
        play(mc.world, pos, style, kill, kill && ModConfig.get().popFxPerson ? who(mc.player.getSkin(), mc.player.getYaw() + 155, light(mc.world, pos)) : null);
    }

    public static void play(ClientWorld w, Vec3d pos, String style, boolean kill, FxPerson.Who who) { play(w, pos, style, kill, who, null); }
    private static void play(ClientWorld w, Vec3d pos, String style, boolean kill, FxPerson.Who who, Style other) {
        Style st = other != null ? other : own(kill);
        FxLibrary.Def d = FxLibrary.get(style);
        if (d == null) { // Zufall: nie zweimal hintereinander derselbe
            List<FxLibrary.Def> l = new ArrayList<>(randomPool(kill, st.fav));
            if (l.size() > 1) l.remove(lastRandom);
            d = lastRandom = l.get(RND.nextInt(l.size()));
        }
        pos = pos.add(0, st.height / 10.0, 0);
        if (d.fx() == null) { bolt(w, pos.x, pos.y, pos.z); if (who == null) return; }
        if (ACTIVE.size() >= 12) ACTIVE.remove(0);
        ACTIVE.add(new Active(pos, d, System.currentTimeMillis(), RND.nextInt(1 << 20), kill, who, yawFrom(pos), detail(pos), other));
        for (FxLibrary.Snd s : d.sounds()) if (s.at() <= 0) sound(w, pos, s); else LATER.add(new Later(System.currentTimeMillis() + (long) (s.at() * 1000 / (st.speed / 100f)), pos, s));
    }

    private static void sound(ClientWorld w, Vec3d pos, FxLibrary.Snd s) {
        ModConfig c = ModConfig.get();
        if (c.popFxSound && c.popFxVolume > 0) w.playSoundClient(pos.x, pos.y, pos.z, s.s(), SoundCategory.MASTER, c.popFxVolume / 100f * s.vol(), s.pitch() * (.96f + RND.nextFloat() * .08f), false);
    }

    private static FxLibrary.Def lastRandom;
    /** Favoriten der Galerie (für Pops und Kills getrennt). */
    public static List<String> favorites(boolean kill) { ModConfig c = ModConfig.get(); return kill ? c.popFxFavKill : c.popFxFavPop; }
    /** Was "Zufall" nehmen darf: die Favoriten, sonst alle passenden. */
    static List<FxLibrary.Def> randomPool(boolean kill, List<String> fav) {
        List<FxLibrary.Def> l = new ArrayList<>();
        for (String k : fav) { FxLibrary.Def d = FxLibrary.get(k); if (d != null) l.add(d); }
        return l.isEmpty() ? FxLibrary.pool(kill) : l;
    }

    /** Weit weg sieht man einzelne Teilchen kaum: dann weniger davon. */
    private static float detail(Vec3d pos) {
        double d = MinecraftClient.getInstance().gameRenderer.getCamera().getCameraPos().distanceTo(pos);
        return d > 40 ? .45f : d > 24 ? .7f : 1;
    }
    /** Wie weit ein Effekt höchstens reicht (Blöcke um die Mitte, bei Größe 1; gemessen mit FxProbe). */
    private static float reach(FxLibrary.Def d) {
        return d.kind() == FxLibrary.Kind.SMALL ? 3 : switch (d.key()) { case "himmelsstrahl", "orbital", "meteor", "schwerter", "hammer", "atompilz" -> 14; default -> 7.5f; };
    }
    /** Ist eine Kugel um (x, y, z) im Bild? Position von der Kamera aus; im Zweifel ja. */
    private static boolean inView(FxCanvas g, org.joml.Vector3fc f, float x, float y, float z, float r, float tanX, float tanY) {
        float d = x * f.x() + y * f.y() + z * f.z(), h = Math.abs(x * g.right.x + y * g.right.y + z * g.right.z), v = Math.abs(x * g.up.x + y * g.up.y + z * g.up.z);
        return h - d * tanX <= r * (float) Math.sqrt(1 + tanX * tanX) && v - d * tanY <= r * (float) Math.sqrt(1 + tanY * tanY);
    }

    /** Richtung vom Effekt zum Spieler. */
    private static float yawFrom(Vec3d pos) { var p = MinecraftClient.getInstance().player; return p == null ? 0 : (float) Math.atan2(p.getX() - pos.x, p.getZ() - pos.z); }

    /** Große Effekte werden bei Pops kleiner gezeigt, kleine bei Kills etwas größer. */
    static float size(FxLibrary.Def d, boolean kill, Style st) {
        boolean small = d.kind() == FxLibrary.Kind.SMALL;
        return st.size / 100f * (kill ? small ? 1.5f : 1.2f : small ? 1f : .6f);
    }

    /** Zeit, Farben und Menge für einen Effekt einstellen und zeichnen. */
    private static void run(FxCanvas g, FxLibrary.Def d, float t, int seed, float amount, Style c) {
        g.t = t; g.dur = d.dur(); g.p = t / d.dur(); g.seed = seed; g.amount = amount; g.alpha = c.opacity / 100f;
        g.c1 = d.c1(); g.c2 = d.c2();
        if (c.colorMode == 1) { g.c1 = c.c1; g.c2 = c.c2; }
        else if (c.colorMode == 2) { float h = t * .35f + seed % 100 / 100f; g.c1 = java.awt.Color.HSBtoRGB(h % 1, .72f, 1) & 0xFFFFFF; g.c2 = java.awt.Color.HSBtoRGB((h + .3f) % 1, .72f, 1) & 0xFFFFFF; }
        if (g.who != null && g.ortho && FxPerson.split(d.key())) { g.half = 0; d.fx().draw(g); g.half = -1; FxPerson.draw(g, d.key()); g.half = 1; d.fx().draw(g); g.half = -1; return; }
        boolean p = g.who != null, after = p && g.ortho && FxPerson.after(d.key());
        if (p && !after) FxPerson.draw(g, d.key());
        if (d.fx() != null && g.sprites()) d.fx().draw(g);
        if (after) FxPerson.draw(g, d.key());
    }

    public static void render(WorldRenderContext ctx) {
        frames++; drawn = 0;
        if (ACTIVE.isEmpty()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        long now = System.currentTimeMillis();
        if (testAt < 0) ACTIVE.removeIf(a -> (now - a.start) / 1000f * of(a).speed / 100f >= a.def.dur());
        if (ACTIVE.isEmpty() || ctx.consumers() == null || mc.world == null) return;
        var cam = mc.gameRenderer.getCamera();
        Vec3d cp = cam.getCameraPos();
        FxCanvas.World g = CANVAS;
        g.consumers = ctx.consumers();
        g.e = ctx.matrices().peek();
        Quaternionf q = cam.getRotation();
        q.transform(new Vector3f(1, 0, 0), g.right); q.transform(new Vector3f(0, 1, 0), g.up);
        // Was hinter dir oder neben dem Bild ist, gar nicht erst berechnen (Sichtfeld großzügig, z.B. beim Sprinten)
        float tanY = (float) Math.tan(Math.toRadians(Math.min(160, mc.options.getFov().getValue() * 1.5f) / 2)), tanX = tanY * mc.getWindow().getFramebufferWidth() / Math.max(1, mc.getWindow().getFramebufferHeight());
        List<Active> seen = new ArrayList<>();
        for (Active a : ACTIVE) {
            float s = size(a.def, a.kill, of(a)), r = reach(a.def) * s;
            if (testAll || inView(g, cam.getHorizontalPlane(), (float) (a.pos.x - cp.x), (float) (a.pos.y - cp.y) + 1.5f * s, (float) (a.pos.z - cp.z), r, tanX, tanY)) seen.add(a);
        }
        drawn = seen.size();
        if (seen.isEmpty()) return;
        // zuerst alle Figuren (schreiben Tiefe), danach alle Effekte
        for (int pass = 0; pass < 2; pass++) {
        g.bodyPass = pass == 0;
        if (pass == 1) g.vc = ctx.consumers().getBuffer(RenderLayers.beaconBeam(FxCanvas.ATLAS, true));
        for (Active a : seen) {
            if (pass == 0 && a.who == null) continue;
            g.who = a.who; Style st = of(a);
            g.size = size(a.def, a.kill, st);
            g.ox = (float) (a.pos.x - cp.x); g.oy = (float) (a.pos.y - cp.y); g.oz = (float) (a.pos.z - cp.z);
            g.personScale = 1 / g.size; g.yaw0 = a.yaw;
            g.cam.set(-g.ox / g.size, -g.oy / g.size, -g.oz / g.size);
            // bei vielen Effekten gleichzeitig etwas sparen
            run(g, a.def, testAt >= 0 ? testAt * a.def.dur() : (now - a.start) / 1000f * st.speed / 100f, a.seed, st.amount / 100f * a.amount * (seen.size() > 5 ? .6f : 1f), st);
        }
        }
    }

    /** Vorschau im Menü: läuft in Schleife. (cx, floor) = Boden-Mitte, scale = Pixel pro Block. */
    public static void draw2d(DrawContext ctx, String style, float cx, float floor, float scale, float amount, int offset, boolean kill) {
        long now = System.currentTimeMillis() + offset;
        FxLibrary.Def d = FxLibrary.get(style);
        if (d == null) { List<FxLibrary.Def> l = randomPool(kill, favorites(kill)); int from = favorites(kill).isEmpty() ? 1 : 0; d = l.get(from + (int) (now / 3200 % (l.size() - from))); } // Zufall: zeigt reihum alle
        float speed = ModConfig.get().popFxSpeed / 100f, loop = d.dur() + .35f, t = now % 3_600_000L / 1000f * speed % loop;
        FxCanvas.Gui g = new FxCanvas.Gui(ctx, cx, floor, d.kind() == FxLibrary.Kind.SMALL ? scale * 1.35f : scale);
        if (kill && ModConfig.get().popFxPerson) { MinecraftClient mc = MinecraftClient.getInstance(); g.who = who(mc.player != null ? mc.player.getSkin() : DefaultSkinHelper.getSkinTextures(mc.getGameProfile()), -22, 0xF000F0); g.personScale = d.kind() == FxLibrary.Kind.SMALL ? .8f : .85f; }
        if (d.fx() == null) { if (g.who != null && t < d.dur()) run(g, d, t, 7 + offset, amount, own(kill)); bolt2d(g, t); return; }
        if (t < d.dur()) run(g, d, t, 7 + offset, amount * Math.min(1.2f, ModConfig.get().popFxAmount / 100f), own(kill));
    }

    /** Stern für Favoriten, (x, y) = links oben. */
    public static void star(DrawContext ctx, float x, float y, float size, int argb) {
        FxCanvas.Sp s = FxCanvas.Sp.STAR; var m = ctx.getMatrices();
        m.pushMatrix(); m.translate(x, y); m.scale(size / s.w, size / s.h);
        ctx.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, FxCanvas.ATLAS, 0, 0, s.x, s.y, s.w, s.h, s.w, s.h, 1024, (int) FxCanvas.TH, argb);
        m.popMatrix();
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
        if (mc.world == null) LATER.clear();
        else if (!LATER.isEmpty()) { long now = System.currentTimeMillis(); LATER.removeIf(l -> { if (now < l.when) return false; sound(mc.world, l.pos, l.snd); return true; }); }
        if (mc.world == null) { ACTIVE.clear(); HIDDEN.clear(); }
        else if (!HIDDEN.isEmpty()) { long now = System.currentTimeMillis(); HIDDEN.removeIf(h -> now - h.since > 3000); }
        for (int i = BOLTS.size() - 1; i >= 0; i--) {
            int[] b = BOLTS.get(i);
            if (--b[1] <= 0) {
                if (mc.world != null && mc.world.getEntityById(b[0]) != null) mc.world.removeEntity(b[0], Entity.RemovalReason.DISCARDED);
                BOLTS.remove(i);
            }
        }
    }
}
