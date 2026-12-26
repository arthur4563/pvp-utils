package dev.pvputils.test;

import dev.pvputils.config.ModConfig;
import dev.pvputils.play.DuraGuard;
import dev.pvputils.play.Play;
import dev.pvputils.screen.MainMenuScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.List;

/** Gameplay, Hitboxen, Durability Guard und Pop-Animation. */
final class PlayTest {
    private static void ck(String n, boolean ok) { System.out.println("[AUTOTEST] " + n + ": " + (ok ? "OK" : "FEHLER")); }
    private static ModConfig c() { return ModConfig.get(); }
    private static void look(MinecraftClient mc, float yaw, float pitch) { mc.player.setYaw(yaw); mc.player.setPitch(pitch); }
    private static ItemStack used(net.minecraft.item.Item i, int left) { ItemStack s = new ItemStack(i); s.setDamage(s.getMaxDamage() - left); return s; }

    static void sky(MinecraftClient mc, List<CosTest.Shot> l) {
        l.add(new CosTest.Shot(null, 20, () -> { mc.setScreen(null); mc.options.hudHidden = true; mc.options.setPerspective(Perspective.FIRST_PERSON); c().playSky = 1; c().playTime = 1; c().playWeather = 1; look(mc, -90, -14); mc.options.getEnableVsync().setValue(false); mc.options.getMaxFps().setValue(260); }));
        for (int t : new int[]{0, 10, 60}) l.add(new CosTest.Shot("sky_real_" + t, 14, () -> { c().playTimeOfDay = t; look(mc, -70, -16); }));
        l.add(new CosTest.Shot("sky_real_sonne", 12, () -> { c().playTimeOfDay = 60; look(mc, -90, -72); }));
        for (int t : new int[]{118, 126, 132}) l.add(new CosTest.Shot("sky_real_" + t, 14, () -> { c().playTimeOfDay = t; look(mc, 80, -14); }));
        l.add(new CosTest.Shot("sky_real_nacht", 14, () -> { c().playTimeOfDay = 180; look(mc, 20, -40); }));
        l.add(new CosTest.Shot("sky_real_mond", 12, () -> { c().playTimeOfDay = 160; look(mc, -90, -38); }));
        l.add(new CosTest.Shot("sky_real_regen", 14, () -> { c().playTimeOfDay = 60; c().playWeather = 2; look(mc, 20, -10); }));
        l.add(new CosTest.Shot("sky_schnee", 14, () -> { c().playWeather = 3; }));
        l.add(new CosTest.Shot("sky_aurora", 14, () -> { c().playWeather = 1; c().playTimeOfDay = 180; c().playAurora = true; look(mc, 180, -26); }));
        long[] best = {Long.MAX_VALUE, Long.MAX_VALUE}; for (int i = 0; i < 30; i++) l.add(new CosTest.Shot(null, 1, () -> { long t = dev.pvputils.play.Sky.took, b = dev.pvputils.play.Sky.tookBake; best[0] = Math.min(best[0], b); best[1] = Math.min(best[1], t); }));
        l.add(new CosTest.Shot(null, 4, () -> ck("Himmel mit Nordlicht und Sternen: berechnen " + best[0] / 1000 + " µs (höchstens 30x pro Sekunde), zeichnen " + best[1] / 1000 + " µs, Teile: " + dev.pvputils.play.Sky.testParts(), best[0] < 8_000_000 && best[1] < 3_000_000)));
        l.add(new CosTest.Shot("sky_aurora2", 14, () -> { c().playSky = 0; c().playAuroraColor = 0xFFFF4FA0; c().playAuroraColor2 = 0xFF3B9CFF; look(mc, 150, -48); }));
        l.add(new CosTest.Shot(null, 40, () -> { c().playAurora = false; c().playSky = 2; c().playSkyDay = "tag"; c().playSkyNight = "galaxie"; c().playTimeOfDay = 60; }));
        l.add(new CosTest.Shot("sky_bild_tag", 10, () -> look(mc, 20, -18)));
        l.add(new CosTest.Shot(null, 30, () -> { c().playTimeOfDay = 180; }));
        l.add(new CosTest.Shot("sky_bild_nacht", 10, () -> look(mc, 60, -28)));
        l.add(new CosTest.Shot(null, 30, () -> { c().playSkyNight = "vapor"; }));
        l.add(new CosTest.Shot("sky_bild_vapor", 10, () -> look(mc, -90, -14)));
        l.add(new CosTest.Shot(null, 30, () -> { c().playSkyNight = "abend"; }));
        l.add(new CosTest.Shot("sky_bild_abend", 10, () -> look(mc, 90, -14)));
        l.add(new CosTest.Shot(null, 40, () -> { try { var p = java.nio.file.Files.createTempFile("foto", ".png"); var b = new java.awt.image.BufferedImage(800, 450, 1); var g = b.createGraphics(); g.setPaint(new java.awt.GradientPaint(0, 0, new java.awt.Color(0x203080), 0, 450, new java.awt.Color(0xFFB060))); g.fillRect(0, 0, 800, 450); g.setColor(java.awt.Color.WHITE); g.setFont(g.getFont().deriveFont(90f)); g.drawString("FOTO", 260, 330); javax.imageio.ImageIO.write(b, "png", p.toFile());
            MainMenuScreen m = new MainMenuScreen(null); mc.setScreen(m); m.onFilesDropped(List.of(p)); ck("Eigenes Himmel-Bild übernommen " + c().playSkyNight + " " + c().playSkyDay, c().playSky == 2 && (c().playSkyNight.startsWith("datei:") || c().playSkyDay.startsWith("datei:"))); c().playSkyNight = c().playSkyDay = c().playSkyNight.startsWith("datei:") ? c().playSkyNight : c().playSkyDay; } catch (Exception e) { e.printStackTrace(); ck("Eigenes Bild", false); } }));
        l.add(new CosTest.Shot("sky_menue", 20, () -> {}));
        l.add(new CosTest.Shot("sky_foto", 10, () -> { mc.setScreen(null); look(mc, 60, -20); }));
        l.add(new CosTest.Shot("wolken_eigene", 14, () -> { c().playSky = 0; c().playTimeOfDay = 60; c().playClouds = 2; c().playCloudHeight = 90; c().playCloudColor = 0xFFFF9AD0; look(mc, 20, -24); }));
        l.add(new CosTest.Shot("wolken_aus", 10, () -> c().playClouds = 1));
        l.add(new CosTest.Shot(null, 4, () -> { c().playClouds = 0; c().playTime = 0; c().playWeather = 0; long a = mc.world.getTimeOfDay(); c().playTime = 1; c().playTimeOfDay = 100; ck("Zeit nur bei mir (" + a + " -> " + mc.world.getTimeOfDay() + ")", mc.world.getTimeOfDay() % 24000 == 10000 && mc.getServer().getOverworld().getTimeOfDay() == mc.world.getLevelProperties().getTimeOfDay() || Math.abs(mc.getServer().getOverworld().getTimeOfDay() - mc.world.getLevelProperties().getTimeOfDay()) < 40);
            c().playTime = 0; c().playWeather = 2; Play.ticking = true; boolean r = mc.world.isRaining(); Play.ticking = false; ck("Regen nur im Bild, Dreizack merkt nichts", !r && mc.world.getRainGradient(1) == 1); c().playWeather = 0; }));
    }

    static void rest(MinecraftClient mc, List<CosTest.Shot> l) {
        l.add(new CosTest.Shot("licht_nacht", 16, () -> { mc.setScreen(null); mc.options.hudHidden = true; mc.options.setPerspective(Perspective.FIRST_PERSON); c().playTime = 1; c().playTimeOfDay = 180; look(mc, 0, 14); }));
        l.add(new CosTest.Shot("licht_fullbright", 10, () -> c().playBright = true));
        l.add(new CosTest.Shot("farbe_satt", 10, () -> { c().playTimeOfDay = 60; c().playBright = false; c().playColors = true; c().playSat = 200; c().playWarm = 0; }));
        l.add(new CosTest.Shot("farbe_kalt", 10, () -> { c().playSat = 60; c().playWarm = -40; }));
        l.add(new CosTest.Shot("farbe_aus", 10, () -> c().playColors = false));
        l.add(new CosTest.Shot(null, 12, () -> { mc.player.networkHandler.sendChatCommand("summon villager ~2 ~ ~4 {NoAI:1b,Rotation:[200f,0f]}"); mc.player.networkHandler.sendChatCommand("summon end_crystal ~-2 ~ ~5"); mc.player.networkHandler.sendChatCommand("summon item ~0 ~ ~3 {Item:{id:\"diamond\",count:1},PickupDelay:999,NoGravity:1b}"); mc.player.networkHandler.sendChatCommand("effect give @e[type=villager] invisibility 1 0"); c().playTime = 0; }));
        l.add(new CosTest.Shot("hit_box", 34, () -> { look(mc, 0, 8); c().hitEnabled = true; c().hitMobs = c().hitItems = true; }));
        l.add(new CosTest.Shot("hit_ecken", 8, () -> { c().hitStyle = 1; c().hitFill = 25; c().hitWidth = 50; }));
        l.add(new CosTest.Shot("hit_boden", 8, () -> { c().hitStyle = 2; }));
        l.add(new CosTest.Shot("hit_selbst", 8, () -> { c().hitStyle = 0; c().hitFill = 10; mc.options.setPerspective(Perspective.THIRD_PERSON_FRONT); }));
        l.add(new CosTest.Shot("hit_wand", 10, () -> { mc.options.setPerspective(Perspective.FIRST_PERSON); mc.player.networkHandler.sendChatCommand("fill ~-6 ~ ~2 ~6 ~4 ~2 stone"); }));
        l.add(new CosTest.Shot(null, 6, () -> { mc.player.networkHandler.sendChatCommand("fill ~-6 ~ ~2 ~6 ~4 ~2 air"); c().hitEnabled = false; }));
        l.add(new CosTest.Shot("zoom_ohne", 10, () -> {}));
        l.add(new CosTest.Shot("zoom_4x", 14, () -> KeyBinding.setKeyPressed(InputUtil.fromTranslationKey("key.keyboard.c"), true)));
        l.add(new CosTest.Shot(null, 14, () -> { ck("Zoom 4x (" + Play.zoomNow() + ")", Math.abs(Play.zoomNow() - 4) < .05); int s = mc.player.getInventory().getSelectedSlot(); ck("Mausrad zoomt", Play.scroll(1)); ck("Maus ruhiger", Play.sensitivity(.5) < .3); }));
        l.add(new CosTest.Shot(null, 24, () -> { ck("Mausrad = näher (" + Play.zoomNow() + ")", Play.zoomNow() > 4.4); KeyBinding.setKeyPressed(InputUtil.fromTranslationKey("key.keyboard.c"), false); }));
        l.add(new CosTest.Shot(null, 4, () -> ck("Zoom wieder aus, Mausrad frei (" + Play.zoomNow() + ", " + Play.sensitivity(.5) + ", " + Play.zooming() + ")", Play.zoomNow() == 1 && !Play.scroll(1) && Play.sensitivity(.5) == .5)));
        l.add(new CosTest.Shot("wasser_normal", 30, () -> { look(mc, 0, 6); mc.player.networkHandler.sendChatCommand("fill ~-9 ~ ~-3 ~9 ~5 ~40 water"); mc.player.networkHandler.sendChatCommand("fill ~-9 ~ ~41 ~9 ~5 ~41 gold_block"); }));
        l.add(new CosTest.Shot("wasser_klar", 10, () -> { c().playWater = true; c().playWaterDist = 150; }));
        l.add(new CosTest.Shot(null, 10, () -> { c().playWater = false; mc.player.networkHandler.sendChatCommand("fill ~-9 ~ ~-3 ~9 ~6 ~41 air"); mc.options.getViewDistance().setValue(3); }));
        l.add(new CosTest.Shot("nebel_normal", 30, () -> look(mc, 0, 10)));
        l.add(new CosTest.Shot("nebel_aus", 10, () -> { c().playNoFog = true; }));
        l.add(new CosTest.Shot(null, 10, () -> { c().playNoFog = false; mc.options.getViewDistance().setValue(12); }));
        // Durability Guard
        l.add(new CosTest.Shot(null, 4, () -> { ModConfig c = c(); c.duraEnabled = true; c.duraType = 0; c.duraPercent = 10; ItemStack p = used(Items.DIAMOND_PICKAXE, 156), q = used(Items.DIAMOND_PICKAXE, 157); ck("Prozent-Grenze", DuraGuard.low(p) && !DuraGuard.low(q)); c.duraType = 1; c.duraPoints = 30; ck("Punkte-Grenze", !DuraGuard.low(p) && DuraGuard.low(used(Items.DIAMOND_PICKAXE, 30))); c.duraType = 2; ck("Beides", DuraGuard.low(p));
            c.duraItems = "diamond_*"; ck("Ausnahme mit Stern", !DuraGuard.low(p) && DuraGuard.low(used(Items.IRON_PICKAXE, 3))); c.duraOnly = true; ck("Nur diese", DuraGuard.low(p) && !DuraGuard.low(used(Items.IRON_PICKAXE, 3))); c.duraOnly = false; c.duraItems = ""; c.duraPlain = true; ck("Unverzauberte egal", !DuraGuard.low(p)); c.duraPlain = false;
            DuraGuard.flip(p); boolean in = c.duraItems.equals("diamond_pickaxe"); DuraGuard.flip(p); ck("Aus der Hand eintragen", in && c.duraItems.isEmpty()); ck("Angreifen nur auf Wunsch", !DuraGuard.stop(p, DuraGuard.What.ATTACK) && DuraGuard.stop(p, DuraGuard.What.MINE)); c.duraAttack = true; ck("Angreifen gestoppt", DuraGuard.stop(p, DuraGuard.What.ATTACK)); c.duraAttack = false; ck("Kein Werkzeug = egal", !DuraGuard.low(new ItemStack(Items.STONE)) && !DuraGuard.low(ItemStack.EMPTY)); }));
        l.add(new CosTest.Shot(null, 20, () -> { var n = mc.player.networkHandler; n.sendChatCommand("gamemode survival"); n.sendChatCommand("item replace entity @s hotbar.0 with diamond_pickaxe[damage=1500]"); mc.player.getInventory().setSelectedSlot(0); mc.options.hudHidden = false; look(mc, 0, 90); }));
        l.add(new CosTest.Shot("dura_stop", 6, () -> { var b = mc.player.getBlockPos().down(); ck("Abbauen gestoppt", !mc.interactionManager.attackBlock(b, net.minecraft.util.math.Direction.UP) && !mc.interactionManager.isBreakingBlock()); c().duraEnabled = false; ck("Ohne Guard geht es", mc.interactionManager.attackBlock(b, net.minecraft.util.math.Direction.UP)); mc.interactionManager.cancelBlockBreaking(); c().duraEnabled = true; DuraGuard.stop(mc.player.getMainHandStack(), DuraGuard.What.MINE); }));
        // Feuer
        l.add(new CosTest.Shot(null, 10, () -> { look(mc, 0, 6); mc.player.networkHandler.sendChatCommand("effect give @s fire_resistance 60 0 true"); mc.player.networkHandler.sendChatCommand("setblock ~ ~ ~ lava"); }));
        l.add(new CosTest.Shot(null, 10, () -> mc.player.networkHandler.sendChatCommand("setblock ~ ~ ~ air")));
        l.add(new CosTest.Shot("feuer_normal", 6, () -> {}));
        l.add(new CosTest.Shot("feuer_niedrig", 6, () -> { c().playFire = 30; c().playFireAlpha = 60; }));
        // Pop-Animation
        l.add(new CosTest.Shot(null, 4, () -> { mc.player.networkHandler.sendChatCommand("gamemode creative"); mc.player.networkHandler.sendChatCommand("setblock ~ ~ ~ water"); }));
        l.add(new CosTest.Shot(null, 10, () -> { mc.player.networkHandler.sendChatCommand("setblock ~ ~ ~ air"); c().totemAnimSize = 100; c().totemAnimTime = 20; mc.gameRenderer.showFloatingItem(new ItemStack(Items.TOTEM_OF_UNDYING)); ck("Dauer normal", Play.popLength() == 40); }));
        l.add(new CosTest.Shot("pop_normal", 40, () -> {}));
        l.add(new CosTest.Shot(null, 10, () -> { c().totemAnimSize = 40; c().totemAnimTime = 40; c().totemAnimHeight = 25; mc.gameRenderer.showFloatingItem(new ItemStack(Items.TOTEM_OF_UNDYING)); ck("Dauer doppelt", Play.popLength() == 80); }));
        l.add(new CosTest.Shot("pop_klein", 10, () -> {}));
        l.add(new CosTest.Shot(null, 4, () -> { c().playHideCrit = true; ck("Crits ausgeblendet", !Play.particle(net.minecraft.particle.ParticleTypes.CRIT) && Play.particle(net.minecraft.particle.ParticleTypes.TOTEM_OF_UNDYING)); c().playHideCrit = false; c().playParticles = 0; ck("0 % Partikel", mc.particleManager.addParticle(net.minecraft.particle.ParticleTypes.CLOUD, 0, 0, 0, 0, 0, 0) == null); c().playParticles = 100; ck("100 % Partikel", mc.particleManager.addParticle(net.minecraft.particle.ParticleTypes.CLOUD, 0, 0, 0, 0, 0, 0) != null); }));
        for (int[] q : new int[][]{{9, 0}, {9, 3}, {9, 8}, {10, 0}, {11, 0}, {1, 2}}) l.add(new CosTest.Shot("play_m_" + q[0] + "_" + q[1], 16, () -> { mc.options.hudHidden = false; c().hitFill = 15; c().hitWidth = 25; c().totemAnimSize = 100; c().playSky = 2; c().playSkyDay = "tag"; c().playSkyNight = "galaxie"; MainMenuScreen m = new MainMenuScreen(null); mc.setScreen(m); m.testSelectTab(q[0]); m.testSelectSub(q[1]); }));
        l.add(new CosTest.Shot("play_m_klein", 14, () -> { mc.options.getGuiScale().setValue(4); mc.onResolutionChanged(); MainMenuScreen m = new MainMenuScreen(null); mc.setScreen(m); m.testSelectTab(9); }));
        l.add(new CosTest.Shot("play_m_klein2", 14, () -> { mc.currentScreen.mouseScrolled(mc.currentScreen.width / 2. - 120, 100, 0, -20); }));
        l.add(new CosTest.Shot(null, 4, () -> { mc.options.getGuiScale().setValue(2); mc.onResolutionChanged(); mc.setScreen(null); }));
    }
}
