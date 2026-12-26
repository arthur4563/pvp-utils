package dev.pvputils.test;

import dev.pvputils.config.ModConfig;
import dev.pvputils.cos.CosRender;
import dev.pvputils.cos.CosWorld;
import dev.pvputils.cos.Cosmetics;
import dev.pvputils.cos.CosLibrary.Cat;
import dev.pvputils.cos.Look;
import dev.pvputils.fx.FxLibrary;
import dev.pvputils.fx.PopEffects;
import dev.pvputils.hud.PvpHud;
import dev.pvputils.play.Hitbox;
import dev.pvputils.play.Sky;
import dev.pvputils.screen.CosmeticsScreen;
import dev.pvputils.screen.EmoteScreen;
import dev.pvputils.screen.FxGalleryScreen;
import dev.pvputils.screen.MainMenuScreen;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Rechenzeit jedes Teils der Mod pro Bild (nur CPU, Median nach dem Warmlaufen). */
final class PerfTest {
    private static long verts;
    private static final class Count implements VertexConsumer {
        @Override public VertexConsumer vertex(float x, float y, float z) { verts++; return this; } @Override public VertexConsumer color(int r, int g, int b, int a) { return this; } @Override public VertexConsumer color(int c) { return this; } @Override public VertexConsumer texture(float u, float v) { return this; } @Override public VertexConsumer overlay(int u, int v) { return this; } @Override public VertexConsumer light(int u, int v) { return this; } @Override public VertexConsumer normal(float x, float y, float z) { return this; } @Override public VertexConsumer lineWidth(float w) { return this; }
        @Override public void vertex(float x, float y, float z, int c, float u, float v, int o, int l, float nx, float ny, float nz) { verts++; }
    }
    private interface Job { void run() throws Exception; }
    private static final StringBuilder OUT = new StringBuilder();
    private static void time(String n, int warm, int rounds, Job j) {
        try { for (int i = 0; i < warm; i++) j.run(); long[] t = new long[rounds]; long v0 = verts, m0 = alloc(); for (int i = 0; i < rounds; i++) { long s = System.nanoTime(); j.run(); t[i] = System.nanoTime() - s; } long mem = (alloc() - m0) / rounds; java.util.Arrays.sort(t); System.out.println("[AUTOTEST] MESS " + n + ": " + String.format(java.util.Locale.ROOT, "%.1f", t[rounds / 2] / 1000.) + " µs, Spitze " + t[rounds * 98 / 100] / 1000 + " µs, " + mem / 1024 + " KB, " + (verts - v0) / rounds + " Ecken"); }
        catch (Throwable e) { e.printStackTrace(); System.out.println("[AUTOTEST] MESS " + n + ": FEHLER " + e); }
    }
    /** Wo geht die Zeit hin? Stichproben vom Zeichen-Faden: eigene Stellen (mit allem, was sie aufrufen) und die obersten Stellen. */
    private static void profile(String n, int ms, Job j) {
        Thread me = Thread.currentThread(); Map<String, Integer> own = new java.util.HashMap<>(), top = new java.util.HashMap<>(); int[] all = {0}; boolean[] stop = {false};
        Thread t = new Thread(() -> { while (!stop[0]) { try { Thread.sleep(0, 700_000); } catch (InterruptedException e) { return; } StackTraceElement[] st = me.getStackTrace(); if (st.length == 0) continue; all[0]++; java.util.Set<String> seen = new java.util.HashSet<>();
            for (var e : st) if (e.getClassName().startsWith("dev.pvputils") && !e.getClassName().contains(".test.") && seen.add(e.getClassName().substring(13) + "." + e.getMethodName() + ":" + e.getLineNumber())) own.merge(e.getClassName().substring(13) + "." + e.getMethodName() + ":" + e.getLineNumber(), 1, Integer::sum);
            top.merge(st[0].getClassName().replaceAll(".*[.]", "") + "." + st[0].getMethodName(), 1, Integer::sum); } }); t.setDaemon(true); t.start();
        long end = System.nanoTime() + ms * 1_000_000L; try { while (System.nanoTime() < end) j.run(); } catch (Exception e) { e.printStackTrace(); } stop[0] = true; try { t.join(); } catch (InterruptedException ignored) {}
        for (var m : List.of(own, top)) { StringBuilder b = new StringBuilder(); m.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue()).limit(m == own ? 16 : 9).forEach(e -> b.append(e.getKey()).append(' ').append(e.getValue() * 100 / Math.max(1, all[0])).append("%  ")); System.out.println("[AUTOTEST] PROFIL " + n + (m == own ? " EIGEN " : " OBEN ") + b); }
    }
    private static long alloc() { return ((com.sun.management.ThreadMXBean) java.lang.management.ManagementFactory.getThreadMXBean()).getThreadAllocatedBytes(Thread.currentThread().threadId()); }
    /** In jedem Durchlauf so tun, als wären 4,2 ms vergangen (240 FPS). */
    private static void pace(long[] next) { while (System.nanoTime() < next[0]) Thread.onSpinWait(); next[0] = Math.max(System.nanoTime(), next[0]) + 1_000_000L; }

    static void add(MinecraftClient mc, List<CosTest.Shot> l) {
        l.add(new CosTest.Shot(null, 30, () -> { mc.setScreen(null); mc.player.setPitch(5); mc.player.networkHandler.sendChatCommand("effect give @s resistance infinite 4 true"); }));
        l.add(new CosTest.Shot(null, 4, () -> {
            ModConfig c = ModConfig.get(); Count cv = new Count(); MatrixStack ms = new MatrixStack(); VertexConsumerProvider cons = x -> cv;
            WorldRenderContext ctx = (WorldRenderContext) java.lang.reflect.Proxy.newProxyInstance(PerfTest.class.getClassLoader(), new Class[]{WorldRenderContext.class}, (p, m, a) -> m.getName().equals("consumers") ? cons : m.getName().equals("matrices") ? ms : null);
            Map<String, String> pk = Map.of("head", "zylinder", "face", "oni", "back", "erzengel", "aura", "runen", "pet", "drache", "shoulder", "papagei", "armor", "ritter", "tail", "drache", "shoes", "flammen", "weapon", "blut"); List<Look> ls = new ArrayList<>(); for (int i = 0; i < 10; i++) ls.add(new Look(new java.util.HashMap<>(pk), Map.of(), Map.of(), Map.of(), Map.of(), Map.of(), Map.of(), 0, 1));
            time("Cosmetics 10 Spieler, alles angezogen: rechnen", 200, 300, () -> { for (int i = 0; i < 10; i++) CosRender.testFrame(ls.get(i), i < 3 ? 36 : i < 7 ? 260 : 900); });
            System.out.println("[AUTOTEST] MESS Teile: " + CosRender.testCount(ls.get(0)));
            CosRender.world = true; MatrixStack cm = new MatrixStack(); for (boolean cull : new boolean[]{false, true}) { CosRender.cullFaces = cull; var mem = new net.minecraft.client.util.BufferAllocator(8 << 20); time("Cosmetics 10 Spieler: zeichnen " + (cull ? "ohne Rückseiten" : "alle Flächen"), 200, 300, () -> { var real = new net.minecraft.client.render.BufferBuilder(mem, com.mojang.blaze3d.vertex.VertexFormat.DrawMode.QUADS, net.minecraft.client.render.VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL); for (int i = 0; i < 10; i++) { double q = i < 3 ? 36 : i < 7 ? 260 : 900; cm.push(); cm.translate(i - 5, -1, -Math.sqrt(q)); cm.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Y.rotationDegrees(i * 47)); cm.scale(1 / 16f, 1 / 16f, 1 / 16f); CosRender.testDraw(ls.get(i), q, cm, x -> real); cm.pop(); } try (var end = real.endNullable()) { verts += end == null ? 0 : end.getDrawParameters().vertexCount(); } }); }
            for (Cat k : new Cat[]{Cat.HEAD, Cat.BACK, Cat.PET, Cat.AURA}) Cosmetics.pick(k, pk.get(k.name().toLowerCase())); mc.options.setPerspective(net.minecraft.client.option.Perspective.THIRD_PERSON_BACK);
            time("Aura, Begleiter, Spur in der Welt (ich)", 300, 300, () -> CosWorld.render(ctx)); c.cosPick.clear(); mc.options.setPerspective(net.minecraft.client.option.Perspective.FIRST_PERSON);
            // Effekte
            Vec3d at = new Vec3d(mc.player.getX(), mc.player.getY(), mc.player.getZ() + 8); c.popFxSound = false; var who = new dev.pvputils.fx.FxPerson.Who(mc.player.getSkin().body().texturePath(), false, 0, 0xF000F0); List<FxLibrary.Def> pool = FxLibrary.pool(true); PopEffects.testAt = .5f; PopEffects.clear(); for (int i = 0; i < 4; i++) PopEffects.play(mc.world, at.add(i - 2, 0, 0), pool.get(i * 7 % pool.size()).key(), true, who);
            time("4 Kill-Effekte gleichzeitig", 300, 300, () -> PopEffects.render(ctx)); for (String k : PixelFxTest.KEYS) for (float q : new float[]{.3f, .6f}) { PopEffects.testAt = q; PopEffects.clear(); PopEffects.play(mc.world, at, k, true, who); time("Kill " + k + " " + q, 60, 80, () -> PopEffects.render(ctx)); }
            PopEffects.testAt = -1; PopEffects.clear();
            // Hitboxen
            c.hitEnabled = c.hitMobs = c.hitItems = c.hitOther = true; c.hitFill = 20; int n = 0; for (var e : mc.world.getEntities()) n++; time("Hitboxen (" + n + " Objekte)", 300, 300, () -> Hitbox.render(ctx)); c.hitEnabled = false; time("Hitboxen aus", 300, 300, () -> Hitbox.render(ctx));
            c.playSky = 1; c.playAurora = true; c.playTime = 1; c.playTimeOfDay = 180; for (int i = 0; i < 40; i++) Sky.render(ctx); time("Himmel + Nordlicht, zeichnen", 100, 200, () -> Sky.render(ctx)); c.playSky = 0; c.playAurora = false; c.playTime = 0; time("Himmel aus", 300, 300, () -> Sky.render(ctx));
            // Anzeigen
            for (int i = 0; i < 36; i++) mc.player.getInventory().setStack(i, new ItemStack(i % 5 == 0 ? Items.TOTEM_OF_UNDYING : i % 5 == 1 ? Items.ENCHANTED_GOLDEN_APPLE : i % 5 == 2 ? Items.END_CRYSTAL : i % 5 == 3 ? Items.NETHERITE_CHESTPLATE : Items.OBSIDIAN)); c.lockedItems.clear(); c.lockedItems.addAll(List.of("minecraft:netherite_sword", "minecraft:mace", "minecraft:elytra", "minecraft:netherite_axe", "minecraft:totem_of_undying")); c.totemHl = true;
            for (int i = 0; i < 6; i++) dev.pvputils.totem.TotemPopTracker.testPop("Spieler" + i, i + 1); DrawContext[] dc = {null}; Runnable fresh = () -> { dc[0] = new DrawContext(mc, new GuiRenderState(), 0, 0); };
            time("HUD (Pop-Liste, Zähler, Warnungen)", 500, 500, () -> { fresh.run(); PvpHud.render(dc[0], mc.getRenderTickCounter()); });
            time("46 Slots: Highlighter und Schlösser", 500, 500, () -> { fresh.run(); for (int i = 0; i < 46; i++) { var s = mc.player.playerScreenHandler.slots.get(i); dev.pvputils.totem.TotemHighlight.slotBack(dc[0], s); dev.pvputils.lock.ItemLock.drawIcon(dc[0], s.getStack(), s.x, s.y); dev.pvputils.totem.TotemHighlight.slotFront(dc[0], s); } });
            ItemRenderState st = new ItemRenderState(); time("46 Item-Modelle mit Mod", 500, 500, () -> { for (int i = 0; i < 46; i++) mc.getItemModelManager().clearAndUpdate(st, mc.player.playerScreenHandler.slots.get(i).getStack(), ItemDisplayContext.GUI, mc.world, mc.player, 0); });
            c.egapEnabled = false; c.blastEnabled = false; time("46 Item-Modelle, Färber aus", 500, 500, () -> { for (int i = 0; i < 46; i++) mc.getItemModelManager().clearAndUpdate(st, mc.player.playerScreenHandler.slots.get(i).getStack(), ItemDisplayContext.GUI, mc.world, mc.player, 0); }); c.egapEnabled = c.blastEnabled = true;
            time("Rechnen pro Tick (alles)", 300, 300, () -> { dev.pvputils.emote.Emotes.tick(mc); dev.pvputils.totem.TotemPopTracker.tick(mc); PopEffects.tick(mc); dev.pvputils.fx.PopEvents.tick(mc); dev.pvputils.fx.PearlTrails.tick(mc); Cosmetics.tick(mc); dev.pvputils.sync.Sync.tick(mc); dev.pvputils.warn.TotemWarning.tick(mc); dev.pvputils.warn.ArmorWarning.tick(mc); dev.pvputils.round.RoundReset.tick(mc); });
            // Menüs
            for (int t = 0; t < 12; t++) { MainMenuScreen m = new MainMenuScreen(null); mc.setScreen(m); m.testSelectTab(t); int q = t; Job j = () -> { fresh.run(); m.render(dc[0], 0, 0, 0); }; time("Menü Seite " + q, 40, 60, j); if (q == 0 || q == 1 || q == 4 || q == 9) profile("Menü " + q, 700, j); }
            for (Cat k : new Cat[]{Cat.HEAD, Cat.BACK, Cat.CAPE, Cat.AURA, Cat.PET}) { CosmeticsScreen s = new CosmeticsScreen(null); mc.setScreen(s); s.testCat(k); Job j = () -> { fresh.run(); s.render(dc[0], 0, 0, 0); }; time("Cosmetics-Menü " + k, 40, 60, j); if (k == Cat.BACK) profile("Cosmetics " + k, 700, j); }
            Screen e = new EmoteScreen(null); mc.setScreen(e); Job ej = () -> { fresh.run(); e.render(dc[0], 0, 0, 0); }; time("Emote-Menü", 40, 60, ej); profile("Emotes", 700, ej); mc.setScreen(null);
        }));
    }
}
