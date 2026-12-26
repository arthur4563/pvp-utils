package dev.pvputils.test;

import dev.pvputils.config.ModConfig;
import dev.pvputils.invsee.InvseeOverlay;
import dev.pvputils.screen.HudEditorScreen;
import dev.pvputils.screen.InvseeItemsScreen;
import dev.pvputils.screen.MainMenuScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.resource.DataConfiguration;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameMode;
import net.minecraft.world.level.LevelInfo;
import net.minecraft.world.gen.GeneratorOptions;
import net.minecraft.world.gen.WorldPresets;
import net.minecraft.world.rule.GameRules;

import java.io.File;

public class AutoTest implements ClientModInitializer {
    /** Item mit Totem-Model */
    private static ItemStack totemLike(net.minecraft.item.Item i, int n) { ItemStack s = new ItemStack(i, n); s.set(net.minecraft.component.DataComponentTypes.ITEM_MODEL, net.minecraft.util.Identifier.ofVanilla("totem_of_undying")); return s; }
    private int step = 0, wait = 0, worldTicks = 0, fxIdx = envInt("PVPU_FX_FROM", 0);
    private static int envInt(String k, int d) { String v = System.getenv(k); return v == null ? d : Integer.parseInt(v); }
    /** Momente, in denen jeder Effekt fotografiert wird (0..1) */
    private static final float[] FX_AT = frames(envInt("PVPU_FX_N", 0));
    private static float[] frames(int n) { if (n < 1) return new float[]{.1f, .25f, .4f, .55f, .7f, .85f}; float[] f = new float[n]; for (int i = 0; i < n; i++) f[i] = (i + .7f) / (n + .4f); return f; }
    private int fxShot, fxFrame;
    private net.minecraft.client.network.OtherClientPlayerEntity victim;
    private boolean started;
    private java.util.List<CosTest.Shot> cos; private int cosAt;

    @Override
    public void onInitializeClient() {
        if (!Boolean.getBoolean("pvputils.autotest")) return;
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void shot(MinecraftClient mc, String name) {
        ScreenshotRecorder.saveScreenshot(new File(mc.runDirectory, ""), name + ".png", mc.getFramebuffer(), 1, t -> System.out.println("[AUTOTEST] " + t.getString()));
        System.out.println("[AUTOTEST] shot " + name);
    }

    private void cmd(MinecraftClient mc, String c) { mc.player.networkHandler.sendChatCommand(c); }

    private void tick(MinecraftClient mc) {
        if (!started) {
            boolean start = mc.currentScreen instanceof TitleScreen
                    || (mc.currentScreen != null && mc.currentScreen.getClass().getSimpleName().contains("Onboarding"));
            if (start && mc.getOverlay() == null) {
                started = true;
                ModConfig.reset(); // jeder Testlauf startet mit Standard-Einstellungen
                try {
                    LevelInfo info = new LevelInfo("pvptest", GameMode.CREATIVE, false, Difficulty.PEACEFUL, true,
                            new GameRules(DataConfiguration.SAFE_MODE.enabledFeatures()), DataConfiguration.SAFE_MODE);
                    mc.createIntegratedServerLoader().createAndStart("pvptest" + System.currentTimeMillis(), info,
                            new GeneratorOptions(1234L, false, false), WorldPresets::createTestOptions, new TitleScreen());
                } catch (Exception e) { e.printStackTrace(); mc.scheduleStop(); }
            }
            return;
        }
        if (mc.player == null || mc.world == null) return;
        worldTicks++;
        if (wait > 0) { wait--; return; }
        try {
            run(mc);
        } catch (Throwable t) {
            System.out.println("[AUTOTEST] FEHLER in Schritt " + step);
            t.printStackTrace();
            step = 999;
        }
    }

    private ItemStack ench(MinecraftClient mc, Item item, RegistryKey<Enchantment> key) {
        ItemStack s = new ItemStack(item);
        s.addEnchantment(mc.world.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT).getOrThrow(key), 4);
        return s;
    }

    private void check(String what, boolean ok) { log(what + ": " + (ok ? "OK" : "FEHLER")); }

    /** Einstellungs-Datei kaputt, leer, gelöscht: nichts darf verloren gehen. */
    private void checkConfig() {
        String before = ModConfig.exportJson();
        var f = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("pvputils.json");
        var bad = f.resolveSibling("pvputils.json.kaputt");
        try {
            var loaded = ModConfig.class.getDeclaredField("loaded"); loaded.setAccessible(true);
            ModConfig.reset(); ModConfig.get().popFxSize = 177; ModConfig.save(); ModConfig.load(); // guter Start: Sicherungskopie entsteht
            for (String broken : new String[]{"", "{ \"popFxSize\": 1", "\0\0\0\0\0\0", "null", "{\"popFxSize\": \"abc\"}"}) {
                java.nio.file.Files.writeString(f, broken); java.nio.file.Files.deleteIfExists(bad);
                ModConfig.reset(); java.nio.file.Files.writeString(f, broken); loaded.set(null, false); // wie ein neuer Spielstart
                ModConfig.load();
                check("Kaputte Datei '" + broken.replace('\0', '0') + "' -> Sicherungskopie", ModConfig.get().popFxSize == 177 && java.nio.file.Files.readString(bad).equals(broken) && java.nio.file.Files.readString(f).contains("177"));
            }
            ModConfig.get().popFxSize = 188; java.nio.file.Files.writeString(f, "kaputt"); ModConfig.load(); // im laufenden Spiel neu laden
            check("Neu laden mit kaputter Datei behält die Einstellungen", ModConfig.get().popFxSize == 188);
            ModConfig.reset(); java.nio.file.Files.delete(f); loaded.set(null, false); ModConfig.load();
            check("Datei gelöscht -> Standard", ModConfig.get().popFxSize == 100 && java.nio.file.Files.exists(f) && !java.nio.file.Files.exists(f.resolveSibling("pvputils.json.tmp")));
            // alte Konfig von 2.8.0: "Bei wem" gilt danach für beide
            java.nio.file.Files.writeString(f, "{\"configVersion\": 7, \"popFxWho\": 3, \"popFxFavKill\": [\"zug\", \"gibtsnicht\", \"zug\"]}"); ModConfig.load();
            check("Umstellung von 2.8.0", ModConfig.get().popFxKillWho == 3 && ModConfig.get().popFxWho == 3 && ModConfig.get().popFxFavKill.equals(java.util.List.of("zug")));
        } catch (Exception e) { e.printStackTrace(); check("Konfig-Test", false); }
        ModConfig.importJson(before); ModConfig.save(); ModConfig.load();
    }

    /** Echte Schadens-Pakete: Kill-Effekt nur bei eigenen Kills, Pop-Effekt bei allen Gegnern. */
    private void checkWho(MinecraftClient mc) throws Exception {
        ModConfig c = ModConfig.get(); String before = ModConfig.exportJson();
        c.popFxPop = c.popFxKill = c.popFxEnabled = true; c.popFxSound = false; c.popFxPopKind = 0; c.popFxWho = 0; c.popFxKillWho = 3;
        var ds = mc.world.getDamageSources(); int id = 990000;
        var other = new net.minecraft.client.network.OtherClientPlayerEntity(mc.world, new com.mojang.authlib.GameProfile(new java.util.UUID(5, 1), "Anderer")); other.setId(id++); mc.world.addEntity(other);
        // Treffer: i = ich, a = anderer, s = er selbst, f = Sturz; danach t = Tod oder p = Pop; + = Effekt erwartet
        for (String x : new String[]{"it+", "at-", "ait+", "iat-", "ift+", "ist+", "aft-", "ft-", "t-", "ip+", "ap+", "p+"}) {
            var v = new net.minecraft.client.network.OtherClientPlayerEntity(mc.world, new com.mojang.authlib.GameProfile(new java.util.UUID(5, id), "Opfer")); v.setId(id++);
            v.setPosition(mc.player.getEntityPos().add(0, 0, 6)); mc.world.addEntity(v); dev.pvputils.fx.PopEffects.clear();
            for (char h : x.toCharArray()) switch (h) {
                case 'i' -> dev.pvputils.fx.PopEvents.onDamage(new net.minecraft.network.packet.s2c.play.EntityDamageS2CPacket(v, ds.playerAttack(mc.player)));
                case 'a' -> dev.pvputils.fx.PopEvents.onDamage(new net.minecraft.network.packet.s2c.play.EntityDamageS2CPacket(v, ds.playerAttack(other)));
                case 's' -> dev.pvputils.fx.PopEvents.onDamage(new net.minecraft.network.packet.s2c.play.EntityDamageS2CPacket(v, ds.playerAttack(v)));
                case 'f' -> dev.pvputils.fx.PopEvents.onDamage(new net.minecraft.network.packet.s2c.play.EntityDamageS2CPacket(v, ds.fall()));
                case 't' -> dev.pvputils.fx.PopEvents.onDeath(v);
                case 'p' -> dev.pvputils.fx.PopEvents.onPop(v);
                default -> {}
            }
            Thread.sleep(45); dev.pvputils.fx.PopEvents.tick(mc);
            check("Bei wem " + x, (dev.pvputils.fx.PopEffects.active() == 1) == x.endsWith("+"));
            mc.world.removeEntity(v.getId(), net.minecraft.entity.Entity.RemovalReason.DISCARDED);
        }
        mc.world.removeEntity(other.getId(), net.minecraft.entity.Entity.RemovalReason.DISCARDED);
        dev.pvputils.fx.PopEffects.clear(); ModConfig.importJson(before);
    }

    /** Pop und Kill einzeln an/aus: zählt, ob wirklich ein Effekt startet. */
    private void checkFxSwitches(MinecraftClient mc) {
        ModConfig c = ModConfig.get();
        boolean p = c.popFxPop, k = c.popFxKill, en = c.popFxEnabled; int kind = c.popFxPopKind; String st = c.popFxStyle;
        c.popFxEnabled = true; c.popFxStyle = "magie"; StringBuilder b = new StringBuilder(); boolean ok = true;
        // {Pop an, Kill an, nur Mace, Ereignis ist Kill, durch Mace, erwartet}
        int[][] t = {{1,1,0,0,0,1},{1,1,0,1,0,1},{0,1,0,0,0,0},{0,1,0,0,1,0},{0,1,0,1,0,1},{1,0,0,0,0,1},{1,0,0,1,0,0},{0,0,0,0,0,0},{0,0,0,1,0,0},{1,1,1,0,0,0},{1,1,1,0,1,1},{1,1,1,1,0,1}};
        for (int[] x : t) {
            c.popFxPop = x[0] == 1; c.popFxKill = x[1] == 1; c.popFxPopKind = x[2];
            int n = dev.pvputils.fx.PopEffects.active();
            if (n >= 11) { ok = false; b.append("voll "); }
            dev.pvputils.fx.PopEffects.fire(mc.player.getEntityPos().add(0, 0, 6), false, true, x[3] == 1, x[4] == 1);
            int d = dev.pvputils.fx.PopEffects.active() - n; ok &= d == x[5]; b.append(d);
        }
        c.popFxPop = p; c.popFxKill = k; c.popFxPopKind = kind; c.popFxEnabled = en; c.popFxStyle = st;
        // Schalter überlebt Neustart, auch nach "alles zurücksetzen"
        String before = ModConfig.exportJson();
        ModConfig.reset(); ModConfig.get().popFxPop = false; ModConfig.save(); ModConfig.load();
        log("Pop aus nach Zurücksetzen + Neustart: " + (!ModConfig.get().popFxPop && ModConfig.get().popFxKill ? "OK" : "FEHLER"));
        ModConfig.importJson(before);
        log("Schalter Pop/Kill: " + (ok ? "OK " : "FEHLER ") + b);
    }

    private void run(MinecraftClient mc) {
        switch (step++) {
            case 0 -> { wait = 60; String from = System.getenv("PVPU_TEST_FROM"); if (from != null) { step = Integer.parseInt(from); mc.options.getGuiScale().setValue(2); mc.onResolutionChanged(); mc.getToastManager().clear(); } }
            // ---- nur mit PVPU_TEST_FROM=900: Galerie und jeden Effekt einzeln fotografieren
            case 900 -> { mc.setScreen(null); cmd(mc, "time set 13500"); cmd(mc, "gamerule advance_time false"); mc.player.setPitch(-6); mc.player.setYaw(0); mc.options.hudHidden = true; mc.options.getEnableVsync().setValue(false); wait = 20; }
            case 901 -> { var d = dev.pvputils.fx.FxLibrary.all().get(fxIdx); dev.pvputils.fx.PopEffects.clear(); fxShot = 0; dev.pvputils.fx.PopEffects.testAt = FX_AT[0]; fxFrame = dev.pvputils.fx.PopEffects.frames;
                if (System.getenv("PVPU_FX_ALONE") != null) ModConfig.get().popFxPerson = false;
                dev.pvputils.fx.PopEffects.preview(d.key(), d.kind() != dev.pvputils.fx.FxLibrary.Kind.SMALL || System.getenv("PVPU_FX_KILL") != null); wait = 2; }
            case 902 -> { if (dev.pvputils.fx.PopEffects.frames - fxFrame < 2) { step = 902; wait = 1; return; } fxFrame = dev.pvputils.fx.PopEffects.frames; shot(mc, "fx_" + dev.pvputils.fx.FxLibrary.all().get(fxIdx).key() + "_" + fxShot); if (++fxShot < FX_AT.length) { dev.pvputils.fx.PopEffects.testAt = FX_AT[fxShot]; step = 902; } wait = 1; }
            case 903 -> { dev.pvputils.fx.PopEffects.testAt = -1; dev.pvputils.fx.PopEffects.clear(); if (++fxIdx < Math.min(envInt("PVPU_FX_TO", 999), dev.pvputils.fx.FxLibrary.all().size())) step = 901; }
            // Fremder Spieler mit anderem Skin stirbt (echtes Todes-Signal): Figur mit SEINEM Skin, Leiche ausgeblendet
            case 904 -> { ModConfig c = ModConfig.get(); c.popFxEnabled = c.popFxKill = c.popFxPerson = c.popFxKillOwn = true; c.popFxKillStyle = "sensenmann"; c.popFxWho = 0; c.popFxHeight = 0;
                java.util.UUID id; int n = 0; do id = new java.util.UUID(77, n++); while (net.minecraft.client.util.DefaultSkinHelper.getSkinTextures(id).body().equals(mc.player.getSkin().body()));
                victim = new net.minecraft.client.network.OtherClientPlayerEntity(mc.world, new com.mojang.authlib.GameProfile(id, "Gegner")); victim.setId(987654);
                var at = mc.player.getEntityPos().add(net.minecraft.util.math.Vec3d.fromPolar(0, mc.player.getYaw()).multiply(5)); victim.refreshPositionAndAngles(at.x, at.y, at.z, mc.player.getYaw() + 160, 0); victim.setBodyYaw(mc.player.getYaw() + 160); mc.world.addEntity(victim); wait = 15; }
            case 905 -> { shot(mc, "120_kill_vorher"); boolean before = dev.pvputils.fx.PopEffects.hides(victim); dev.pvputils.fx.PopEffects.testAt = .5f; victim.setHealth(0);
                mc.getNetworkHandler().onEntityStatus(new net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket(victim, (byte) 3)); log("Vor dem Kill sichtbar: " + (before ? "FEHLER" : "OK")); wait = 14; }
            case 906 -> { shot(mc, "121_kill_figur"); var want = victim.getSkin().body().texturePath(); boolean ok = want.equals(dev.pvputils.fx.PopEffects.lastSkin()) && !want.equals(mc.player.getSkin().body().texturePath());
                boolean hid = dev.pvputils.fx.PopEffects.hides(victim); victim.setHealth(20); victim.setPosition(victim.getEntityPos().add(9, 0, 0)); boolean alive = !dev.pvputils.fx.PopEffects.hides(victim);
                log("Kill mit Skin vom Gegner: " + (ok && hid && alive ? "OK " : "FEHLER ") + ok + hid + alive + " " + dev.pvputils.fx.PopEffects.lastSkin());
                dev.pvputils.fx.PopEffects.testAt = -1; dev.pvputils.fx.PopEffects.clear(); mc.world.removeEntity(victim.getId(), net.minecraft.entity.Entity.RemovalReason.DISCARDED); wait = 5; }
            case 907 -> { if (System.getenv("PVPU_PROBE") != null) FxProbe.run(mc, this::log); checkConfig(); try { checkWho(mc); } catch (Exception e) { e.printStackTrace(); check("Bei wem", false); } checkFxSwitches(mc); mc.options.hudHidden = false; mc.setScreen(new dev.pvputils.screen.FxGalleryScreen(null, false)); wait = 25; }
            case 908 -> { shot(mc, "110_galerie_1"); log("FPS Galerie: " + mc.getCurrentFps()); dev.pvputils.fx.FxCanvas.quads = 0; mc.execute(() -> mc.execute(() -> log("Flächen in etwa 1 Bild: " + dev.pvputils.fx.FxCanvas.quads))); ((dev.pvputils.screen.FxGalleryScreen) mc.currentScreen).testKill(true); ((dev.pvputils.screen.FxGalleryScreen) mc.currentScreen).testScroll(envInt("PVPU_SCROLL", 0)); wait = 25; }
            case 909 -> { shot(mc, "111_galerie_2"); MainMenuScreen m = new MainMenuScreen(null); mc.setScreen(m); m.testSelectTab(5); m.testSelectSub(0); ModConfig.get().popFxPop = false; wait = 30; }
            case 910 -> { shot(mc, "112_menu_effekte"); var g = new dev.pvputils.screen.FxGalleryScreen(null, true); mc.setScreen(g); ModConfig.get().popFxFavKill.clear(); wait = 5; }
            // Favoriten mit echten Klicks auf die Sterne, dann Suche per Tastatur
            case 911 -> { var g = (dev.pvputils.screen.FxGalleryScreen) mc.currentScreen; String style = ModConfig.get().popFxKillStyle;
                for (int i : new int[]{1, 2, 4, 5}) { int[] p = g.testStar(i); g.mouseClicked(new net.minecraft.client.gui.Click(p[0], p[1], new net.minecraft.client.input.MouseInput(0, 0)), false); }
                int[] p = g.testStar(2); g.mouseClicked(new net.minecraft.client.gui.Click(p[0], p[1], new net.minecraft.client.input.MouseInput(0, 0)), false);
                var f = ModConfig.get().popFxFavKill; check("Sterne anklicken " + f, f.size() == 3 && ModConfig.get().popFxKillStyle.equals(style) && ModConfig.get().popFxFavPop.isEmpty());
                java.util.Set<String> got = new java.util.HashSet<>(); String last = ""; boolean twice = false; ModConfig.get().popFxSound = false;
                for (int i = 0; i < 60; i++) { dev.pvputils.fx.PopEffects.play(mc.world, mc.player.getEntityPos(), "zufall", true, null); String k = dev.pvputils.fx.PopEffects.lastKey(); twice |= k.equals(last); got.add(last = k); }
                check("Zufall nur Favoriten, nie doppelt", got.equals(new java.util.HashSet<>(f)) && !twice); dev.pvputils.fx.PopEffects.clear(); wait = 10; }
            case 912 -> { shot(mc, "113_galerie_sterne"); ((dev.pvputils.screen.FxGalleryScreen) mc.currentScreen).testFilter("", true); wait = 10; }
            case 913 -> { shot(mc, "114_galerie_favoriten"); var g = (dev.pvputils.screen.FxGalleryScreen) mc.currentScreen; g.testFilter("", false);
                for (char ch : "höl".toCharArray()) g.charTyped(new net.minecraft.client.input.CharInput(ch, 0)); check("Suche höl", g.testCount() == 1);
                g.keyPressed(new net.minecraft.client.input.KeyInput(259, 0, 0)); g.keyPressed(new net.minecraft.client.input.KeyInput(259, 0, 0)); check("Suche h", g.testCount() > 5); wait = 10; }
            case 914 -> { shot(mc, "115_galerie_suche"); var g = (dev.pvputils.screen.FxGalleryScreen) mc.currentScreen; g.testFilter("xyz", false); wait = 5; }
            case 915 -> { shot(mc, "116_galerie_nichts"); mc.currentScreen.keyPressed(new net.minecraft.client.input.KeyInput(262, 0, 0)); mc.currentScreen.keyPressed(new net.minecraft.client.input.KeyInput(256, 0, 0)); check("Escape leert erst die Suche", mc.currentScreen instanceof dev.pvputils.screen.FxGalleryScreen g && g.testCount() > 60);
                mc.options.getGuiScale().setValue(4); mc.onResolutionChanged(); wait = 10; }
            case 916 -> { shot(mc, "117_galerie_gross"); mc.setScreen(null); log("FERTIG"); mc.scheduleStop(); }
            // ---- nur mit PVPU_TEST_FROM=950: Cosmetics fotografieren
            case 950 -> { cmd(mc, "time set 5000"); cmd(mc, "gamerule advance_time false"); cmd(mc, "effect give @s minecraft:resistance infinite 5 true"); mc.player.setYaw(0); cos = CosTest.shots(mc); cosAt = 0; wait = 20; }
            case 951 -> { if (cosAt >= cos.size()) { step = 960; return; } var q = cos.get(cosAt); q.setup().run(); wait = q.ticks(); }
            case 952 -> { var q = cos.get(cosAt++); if (q.name() != null) shot(mc, q.name()); if (q.name() != null && q.name().startsWith("cos_g_")) log("FPS " + q.name() + ": " + mc.getCurrentFps()); step = 951; wait = 1; }
            case 960 -> { log("FERTIG"); mc.scheduleStop(); }
            case 1 -> {
                cmd(mc, "time set day");
                cmd(mc, "gamerule doDaylightCycle false");
                cmd(mc, "item replace entity @s armor.head with minecraft:netherite_helmet[minecraft:enchantments={\"minecraft:blast_protection\":4}]");
                cmd(mc, "item replace entity @s armor.chest with minecraft:netherite_chestplate[minecraft:enchantments={\"minecraft:blast_protection\":4}]");
                cmd(mc, "item replace entity @s armor.legs with minecraft:netherite_leggings[minecraft:enchantments={\"minecraft:protection\":4}]");
                cmd(mc, "item replace entity @s armor.feet with minecraft:netherite_boots[minecraft:enchantments={\"minecraft:blast_protection\":4}]");
                cmd(mc, "item replace entity @s hotbar.0 with minecraft:netherite_sword");
                cmd(mc, "item replace entity @s hotbar.1 with minecraft:end_crystal 64");
                cmd(mc, "item replace entity @s hotbar.2 with minecraft:netherite_chestplate[minecraft:enchantments={\"minecraft:blast_protection\":4}]");
                cmd(mc, "item replace entity @s hotbar.3 with minecraft:netherite_chestplate[minecraft:enchantments={\"minecraft:protection\":4}]");
                cmd(mc, "item replace entity @s weapon.offhand with minecraft:totem_of_undying");
                cmd(mc, "summon minecraft:armor_stand ^ ^ ^3 {ShowArms:1b,Rotation:[180f,0f],equipment:{head:{id:\"minecraft:diamond_helmet\",components:{\"minecraft:enchantments\":{\"minecraft:blast_protection\":4}}},chest:{id:\"minecraft:diamond_chestplate\",components:{\"minecraft:enchantments\":{\"minecraft:blast_protection\":2}}},legs:{id:\"minecraft:diamond_leggings\"},feet:{id:\"minecraft:diamond_boots\",components:{\"minecraft:enchantments\":{\"minecraft:blast_protection\":4}}}}}");
                mc.player.setPitch(10);
                wait = 40;
            }
            case 2 -> { mc.options.setPerspective(Perspective.THIRD_PERSON_FRONT); wait = 30; }
            case 3 -> { shot(mc, "01_blast_selbst_3rd_person"); mc.options.setPerspective(Perspective.FIRST_PERSON); wait = 20; }
            case 4 -> { shot(mc, "02_blast_armorstand_und_hotbar"); wait = 5; }
            case 5, 6, 7 -> { mc.getNetworkHandler().onEntityStatus(new EntityStatusS2CPacket(mc.player, (byte) 35)); wait = 12; }
            case 8 -> { wait = 10; }
            case 9 -> { shot(mc, "03_totem_pops_hud"); mc.setScreen(new MainMenuScreen(null)); wait = 15; }
            case 10 -> { shot(mc, "04_menu_blast"); click(mc, 1); wait = 10; }
            case 11 -> { shot(mc, "05_menu_totem"); click(mc, 2); wait = 10; }
            case 12 -> { shot(mc, "06_menu_warnungen"); click(mc, 3); wait = 10; }
            case 13 -> { shot(mc, "07_menu_invsee"); click(mc, 4); wait = 10; }
            case 14 -> { shot(mc, "08_menu_itemlock"); mc.setScreen(new InvseeItemsScreen(null)); wait = 15; }
            case 15 -> { shot(mc, "09_invsee_items"); mc.setScreen(new HudEditorScreen(null)); wait = 15; }
            case 16 -> { shot(mc, "10_hud_editor"); mc.setScreen(null); wait = 5; }
            case 17 -> { openInvsee(mc); wait = 20; }
            case 18 -> { shot(mc, "11_invsee_liste"); ModConfig.get().invseeSeparate = true; wait = 5; }
            case 19 -> { shot(mc, "12_invsee_einzeln"); ModConfig.get().invseeSeparate = false; mc.setScreen(null); wait = 10; }
            case 20 -> {
                // Tod nach Pops (Status 3)
                mc.getNetworkHandler().onEntityStatus(new EntityStatusS2CPacket(mc.player, (byte) 3));
                wait = 10;
            }
            case 21 -> { shot(mc, "13_tod_nachricht"); wait = 5; }
            case 22 -> {
                cmd(mc, "clear @s");
                cmd(mc, "gamemode survival");
                cmd(mc, "item replace entity @s hotbar.0 with minecraft:elytra");
                cmd(mc, "item replace entity @s hotbar.1 with minecraft:cobblestone 5");
                select(mc, 0);
                wait = 20;
            }
            case 23 -> {
                ModConfig.get().lockedItems.clear();
                dev.pvputils.lock.ItemLock.toggle(mc.player.getMainHandStack());
                log("gesperrt=" + ModConfig.get().lockedItems);
                // Drop-Taste auf R umlegen und über den echten Tastenweg drücken
                var r = net.minecraft.client.util.InputUtil.Type.KEYSYM.createFromCode(82);
                mc.options.dropKey.setBoundKey(r);
                net.minecraft.client.option.KeyBinding.updateKeysByCode();
                net.minecraft.client.option.KeyBinding.onKeyPressed(r);
                net.minecraft.client.option.KeyBinding.onKeyPressed(r);
                log("Drop-Taste ist jetzt R und wurde 2x gedrückt");
                wait = 20;
            }
            case 24 -> {
                state(mc, "case 24 ");
                log("Drop-Taste R mit Elytra -> Elytra noch in Slot 0? " + mc.player.getInventory().getStack(0).isOf(Items.ELYTRA) + " (erwartet true)");
                log("Elytra noch in Slot 0? " + mc.player.getInventory().getStack(0).isOf(Items.ELYTRA));
                select(mc, 1);
                boolean dropped = mc.player.dropSelectedItem(false);
                log("Q mit Cobblestone (nicht gesperrt) -> gedroppt? " + dropped + " (erwartet true)");
                mc.setScreen(new net.minecraft.client.gui.screen.ingame.InventoryScreen(mc.player));
                wait = 20;
            }
            case 25 -> {
                state(mc, "case 25 ");
                shot(mc, "14_itemlock_inventar");
                slotClick(mc, 36, 1, net.minecraft.screen.slot.SlotActionType.THROW); // Strg+Q über Elytra
                wait = 20;
            }
            case 26 -> {
                state(mc, "case 26 ");
                log("Nach Strg+Q im Inventar: Elytra noch da? " + mc.player.getInventory().getStack(0).isOf(Items.ELYTRA));
                slotClick(mc, 36, 0, net.minecraft.screen.slot.SlotActionType.PICKUP); // aufnehmen
                wait = 5;
            }
            case 27 -> {
                state(mc, "case 27 ");
                slotClick(mc, -999, 0, net.minecraft.screen.slot.SlotActionType.PICKUP); // außerhalb ablegen = droppen
                wait = 10;
            }
            case 28 -> {
                state(mc, "case 28 ");
                log("Nach Klick außerhalb: Elytra am Mauszeiger? " + mc.player.currentScreenHandler.getCursorStack().isOf(Items.ELYTRA));
                slotClick(mc, 9, 0, net.minecraft.screen.slot.SlotActionType.PICKUP); // in Inventar-Slot ablegen
                wait = 20;
            }
            case 29 -> {
                state(mc, "case 29 ");
                log("Verschoben nach Inventar-Slot 9? " + mc.player.getInventory().getStack(9).isOf(Items.ELYTRA) + " (erwartet true)");
                int elytras = 0;
                for (int i = 0; i < mc.player.getInventory().size(); i++) if (mc.player.getInventory().getStack(i).isOf(Items.ELYTRA)) elytras++;
                long onGround = mc.world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class, mc.player.getBoundingBox().expand(8), e -> e.getStack().isOf(Items.ELYTRA)).size();
                log("Elytren im Inventar: " + elytras + ", auf dem Boden: " + onGround + " (erwartet 1 / 0)");
                shot(mc, "15_itemlock_verschoben");
                slotClick(mc, 9, 0, net.minecraft.screen.slot.SlotActionType.PICKUP); // Elytra an die Maus
                wait = 10;
            }
            case 30 -> {
                for (int i = 0; i < 36; i++) cmd(mc, "item replace entity @s container." + i + " with minecraft:stone 64");
                wait = 20;
            }
            case 31 -> {
                state(mc, "case 30 ");
                ((net.minecraft.client.gui.screen.ingame.HandledScreen<?>) mc.currentScreen).close();
                wait = 10;
            }
            case 32 -> {
                state(mc, "case 31 ");
                log("Volles Inventar, Schließen mit Elytra an der Maus -> noch offen? " + (mc.currentScreen != null) + " (erwartet true)");
                cmd(mc, "item replace entity @s container.20 with minecraft:air");
                wait = 10;
            }
            case 33 -> {
                ((net.minecraft.client.gui.screen.ingame.HandledScreen<?>) mc.currentScreen).close();
                wait = 20;
            }
            case 34 -> {
                state(mc, "case 33 ");
                var srv = mc.getServer().getPlayerManager().getPlayer(mc.player.getUuid());
                long onGround = mc.world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class, mc.player.getBoundingBox().expand(8), e -> e.getStack().isOf(Items.ELYTRA)).size();
                log("Mit Platz geschlossen -> Elytra in Slot 20? " + srv.getInventory().getStack(20).isOf(Items.ELYTRA) + ", Boden=" + onGround + " (erwartet true / 0)");
                mc.setScreen(new InvseeItemsScreen(null, true));
                wait = 15;
            }
            case 35 -> { shot(mc, "16_itemlock_liste"); mc.setScreen(null); wait = 5; }
            case 36 -> { cmd(mc, "clear @s"); cmd(mc, "item replace entity @s weapon.offhand with minecraft:totem_of_undying"); wait = 15; }
            case 37 -> {
                log("Totem in Offhand -> Warnung? " + dev.pvputils.warn.TotemWarning.isActive() + " (erwartet false)");
                cmd(mc, "item replace entity @s weapon.offhand with minecraft:air");
                cmd(mc, "give @s minecraft:totem_of_undying 4");
                wait = 15;
            }
            case 38 -> {
                log("Offhand leer -> Warnung? " + dev.pvputils.warn.TotemWarning.isActive() + " (erwartet true)");
                ModConfig.get().warnBlink = false;
                wait = 3;
            }
            case 39 -> { shot(mc, "17_totem_warnung"); wait = 5; }
            case 40 -> {
                cmd(mc, "item replace entity @s weapon.offhand with minecraft:totem_of_undying");
                cmd(mc, "item replace entity @s armor.head with minecraft:diamond_helmet[damage=320]");
                cmd(mc, "item replace entity @s armor.chest with minecraft:elytra[damage=400]");
                cmd(mc, "item replace entity @s armor.legs with minecraft:diamond_leggings");
                ModConfig.get().armorWarnBlink = false;
                wait = 20;
            }
            case 41 -> {
                StringBuilder sb = new StringBuilder();
                for (var pc : dev.pvputils.warn.ArmorWarning.pieces()) sb.append(pc.stack().getItem()).append("=").append(pc.percent()).append("% ");
                log("Rüstungs-Warnung aktiv? " + dev.pvputils.warn.ArmorWarning.isActive() + " (erwartet true) Teile: " + sb);
                log("Totem-Warnung aktiv? " + dev.pvputils.warn.TotemWarning.isActive() + " (erwartet false)");
                shot(mc, "18_ruestung_warnung");
                wait = 5;
            }
            case 42 -> {
                cmd(mc, "item replace entity @s armor.head with minecraft:diamond_helmet");
                cmd(mc, "item replace entity @s armor.chest with minecraft:diamond_chestplate");
                var look = mc.player.getRotationVector().multiply(1, 0, 1).normalize().multiply(3.5);
                fake = new net.minecraft.client.network.OtherClientPlayerEntity(mc.world, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "xyzoom"));
                fake.refreshPositionAndAngles(mc.player.getX() + look.x, mc.player.getY(), mc.player.getZ() + look.z, mc.player.getYaw() + 180, 0);
                fake.setHeadYaw(mc.player.getYaw() + 180);
                fake.setBodyYaw(mc.player.getYaw() + 180);
                mc.world.addEntity(fake);
                mc.player.setPitch(5);
                wait = 20;
            }
            case 43 -> { wait = 1; }
            case 44 -> { wait = 1; }
            case 45 -> { wait = 1; }
            case 46 -> { wait = 1; }
            case 47 -> { wait = 1; }
            case 48 -> { wait = 1; }
            case 49 -> { wait = 1; }
            case 50 -> { wait = 1; }
            case 51 -> { wait = 1; }
            case 52 -> { mc.getNetworkHandler().onEntityStatus(new EntityStatusS2CPacket(fake, (byte) 35)); wait = 10; }
            case 53 -> { wait = 5; }
            case 54 -> {
                ModConfig.get().invseeItems = new java.util.ArrayList<>(java.util.List.of("minecraft:totem_of_undying", "minecraft:end_crystal",
                        "minecraft:heart_of_the_sea", "minecraft:enchanted_golden_apple"));
                openInvsee(mc);
                ((net.minecraft.client.gui.screen.ingame.HandledScreen<?>) mc.currentScreen).getScreenHandler().getSlot(25).setStack(totemLike(Items.HEART_OF_THE_SEA, 5));
                wait = 20;
            }
            case 55 -> {
                var lines = InvseeOverlay.count((net.minecraft.client.gui.screen.ingame.HandledScreen<?>) mc.currentScreen, ModConfig.get());
                StringBuilder sb = new StringBuilder();
                for (var l : lines) sb.append(l.id()).append("=").append(l.count()).append(" ");
                log("InvSee mit 11 Totems + 5 Herz des Meeres: " + sb + "(erwartet totem=16, kein extra heart_of_the_sea)");
                shot(mc, "22_invsee_totem_zusammen");
                mc.setScreen(new InvseeItemsScreen(null));
                wait = 15;
            }
            case 56 -> {
                log("Vorher: " + ModConfig.get().invseeItems);
                ((InvseeItemsScreen) mc.currentScreen).testDrag(3, 0);
                log("E-Gap von Platz 4 nach ganz links gezogen: " + ModConfig.get().invseeItems + " (erwartet enchanted_golden_apple zuerst)");
                ((InvseeItemsScreen) mc.currentScreen).testDrag(1, 3);
                log("Totem nach ganz rechts gezogen: " + ModConfig.get().invseeItems + " (erwartet totem_of_undying zuletzt)");
                wait = 10;
            }
            case 57 -> { shot(mc, "23_invsee_reihenfolge"); wait = 5; }
            case 58 -> {
                mc.setScreen(null);
                cmd(mc, "clear @s");
                cmd(mc, "item replace entity @s weapon.offhand with minecraft:heart_of_the_sea[minecraft:item_model='minecraft:totem_of_undying']");
                wait = 15;
            }
            case 59 -> {
                mc.getNetworkHandler().onEntityStatus(new EntityStatusS2CPacket(mc.player, (byte) 35));
                cmd(mc, "item replace entity @s weapon.offhand with minecraft:air");
                wait = 10;
            }
            case 60 -> {
                check("Herz des Meeres ohne Totem-Model zählt nicht", !dev.pvputils.totem.TotemPopTracker.isTotem(new ItemStack(Items.HEART_OF_THE_SEA)));
                fake.equipStack(net.minecraft.entity.EquipmentSlot.OFFHAND, totemLike(Items.PRISMARINE_SHARD, 1));
                fake.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_SWORD));
                wait = 5;
            }
            case 61 -> {
                mc.getNetworkHandler().onEntityStatus(new EntityStatusS2CPacket(fake, (byte) 35));
                wait = 2;
            }
            case 62 -> { fake.equipStack(net.minecraft.entity.EquipmentSlot.OFFHAND, ItemStack.EMPTY); wait = 5; }
            case 63 -> {
                check("Beliebiges Item mit Totem-Model ist ein Totem", dev.pvputils.totem.TotemPopTracker.isTotem(totemLike(Items.PRISMARINE_SHARD, 1)) && dev.pvputils.totem.TotemPopTracker.shown(totemLike(Items.PRISMARINE_SHARD, 1))); check("Schloss auf Totem gilt auch dafür", dev.pvputils.util.ItemKeys.matches("minecraft:totem_of_undying", totemLike(Items.PRISMARINE_SHARD, 1)) && !dev.pvputils.util.ItemKeys.matches("minecraft:totem_of_undying", new ItemStack(Items.PRISMARINE_SHARD)));
                cmd(mc, "give @s minecraft:stick[minecraft:death_protection={}]");
                wait = 30;
            }
            case 64 -> {
                check("Stock mit Totem-Effekt zählt", mc.player.getInventory().contains(x -> x.isOf(Items.STICK) && dev.pvputils.totem.TotemPopTracker.isTotem(x)));
                log("Echtes Totem zählt trotzdem? " + dev.pvputils.totem.TotemPopTracker.isTotem(new ItemStack(Items.TOTEM_OF_UNDYING)) + " (erwartet true)");
                shot(mc, "24_totem_automatisch");
                wait = 5;
            }
            case 65 -> {
                MainMenuScreen m = new MainMenuScreen(null);
                mc.setScreen(m);
                m.testSearch("totem");
                wait = 10;
            }
            case 66 -> {
                shot(mc, "25_menu_suche");
                mc.options.getGuiScale().setValue(2);
                mc.onResolutionChanged();
                MainMenuScreen m = new MainMenuScreen(null);
                mc.setScreen(m);
                m.testSelectTab(1);
                wait = 10;
            }
            case 67 -> {
                shot(mc, "26_menu_gui2");
                mc.options.getGuiScale().setValue(0);
                mc.onResolutionChanged();
                wait = 5;
            }
            case 68 -> {
                mc.setScreen(null);
                dev.pvputils.totem.TotemPopTracker.clear();
                ModConfig.get().totemRange = 10;
                ModConfig.get().totemEnabled = true;
                // Gegner steht 3,5 Blöcke vor uns -> zählt
                mc.getNetworkHandler().onEntityStatus(new EntityStatusS2CPacket(fake, (byte) 35));
                wait = 10;
            }
            case 69 -> {
                log("Reichweite 10 m, Gegner 3,5 m weg -> Pops: " + dev.pvputils.totem.TotemPopTracker.popsOf(fake.getUuid()) + " (erwartet 1)");
                fake.refreshPositionAndAngles(mc.player.getX() + 30, mc.player.getY(), mc.player.getZ(), 0, 0);
                wait = 5;
            }
            case 70 -> {
                mc.getNetworkHandler().onEntityStatus(new EntityStatusS2CPacket(fake, (byte) 35));
                wait = 10;
            }
            case 71 -> {
                log("Reichweite 10 m, Gegner 30 m weg -> Pops: " + dev.pvputils.totem.TotemPopTracker.popsOf(fake.getUuid()) + " (erwartet weiter 1)");
                ModConfig.get().totemRange = 0;
                wait = 3;
            }
            case 72 -> {
                fake.refreshPositionAndAngles(mc.player.getX() + 3, mc.player.getY(), mc.player.getZ(), 0, 0);
                dev.pvputils.totem.TotemPopTracker.clear();
                mc.getNetworkHandler().onEntityStatus(new EntityStatusS2CPacket(fake, (byte) 35));
                wait = 50;
            }
            case 73 -> {
                log("Vor Teleport: Pops = " + dev.pvputils.totem.TotemPopTracker.popsOf(fake.getUuid()) + " (erwartet 1)");
                cmd(mc, "tp @s ~300 ~ ~");
                wait = 20;
            }
            case 74 -> {
                log("Nach Teleport 300 m: Pops = " + dev.pvputils.totem.TotemPopTracker.popsOf(fake.getUuid()) + " (erwartet 0)");
                shot(mc, "27_runden_reset");
                fake.refreshPositionAndAngles(mc.player.getX() + 3, mc.player.getY(), mc.player.getZ(), 0, 0);
                mc.getNetworkHandler().onEntityStatus(new EntityStatusS2CPacket(fake, (byte) 35));
                ModConfig.get().roundWords = "Duel started, Runde";
                wait = 50;
            }
            case 75 -> {
                log("Vor Chat-Wort: Pops = " + dev.pvputils.totem.TotemPopTracker.popsOf(fake.getUuid()) + " (erwartet 1)");
                mc.inGameHud.getChatHud().addMessage(net.minecraft.text.Text.literal("» Duel started! Viel Glück"));
                wait = 5;
            }
            case 76 -> {
                log("Nach Chat 'Duel started': Pops = " + dev.pvputils.totem.TotemPopTracker.popsOf(fake.getUuid()) + " (erwartet 0)");
                String code = dev.pvputils.share.ShareCode.export();
                log("Code: " + code.substring(0, 20) + "… (" + code.length() + " Zeichen)");
                String before = ModConfig.get().warnText;
                mc.keyboard.setClipboard(code);
                ModConfig.get().warnText = "GEÄNDERT";
                dev.pvputils.share.ShareCode.pasteFromClipboard();
                log("Nach Einfügen: Warntext = " + ModConfig.get().warnText + " (erwartet " + before + ")");
                dev.pvputils.share.ShareCode.undo();
                log("Nach Rückgängig: Warntext = " + ModConfig.get().warnText + " (erwartet GEÄNDERT)");
                ModConfig.get().warnText = before;
                mc.keyboard.setClipboard("Hallo kein Code");
                dev.pvputils.share.ShareCode.pasteFromClipboard();
                log("Ungültiger Code -> Warntext unverändert: " + ModConfig.get().warnText.equals(before));
                MainMenuScreen m = new MainMenuScreen(null);
                mc.setScreen(m);
                m.testSelectTab(7);
                wait = 15;
            }
            case 77 -> { shot(mc, "28_menu_allgemein"); wait = 5; }
            case 78 -> {
                ModConfig.get().totemHudScale = 100;
                mc.options.getGuiScale().setValue(2);
                mc.onResolutionChanged();
                HudEditorScreen ed = new HudEditorScreen(null);
                mc.setScreen(ed);
                wait = 5;
            }
            case 79 -> {
                HudEditorScreen ed = (HudEditorScreen) mc.currentScreen;
                ed.testScroll(0, 5);   // Pop-Liste +50 %
                log("Nach Mausrad: Pop-Liste " + ModConfig.get().totemHudScale + " % (erwartet 150)");
                wait = 10;
            }
            case 80 -> {
                shot(mc, "29_hud_editor_groesse");
                mc.setScreen(null);
                dev.pvputils.totem.TotemPopTracker.clear();
                mc.getNetworkHandler().onEntityStatus(new EntityStatusS2CPacket(fake, (byte) 35));
                wait = 10;
            }
            case 81 -> { shot(mc, "30_hud_groesse_ingame"); mc.options.getGuiScale().setValue(0); mc.onResolutionChanged(); wait = 5; }
            case 82 -> {
                mc.setScreen(null);
                ModConfig.get().warnEnabled = false;
                ModConfig.get().armorWarnEnabled = false;
                mc.options.getGuiScale().setValue(2);
                mc.onResolutionChanged();
                cmd(mc, "clear @s");
                cmd(mc, "gamemode survival");
                cmd(mc, "item replace entity @s weapon.offhand with minecraft:totem_of_undying");
                cmd(mc, "give @s minecraft:totem_of_undying 6");
                cmd(mc, "item replace entity @s hotbar.1 with minecraft:netherite_sword");
                cmd(mc, "item replace entity @s hotbar.2 with minecraft:end_crystal 64");
                wait = 25;
            }
            case 83 -> { shot(mc, "31_totem_hotbar"); cmd(mc, "give @s minecraft:totem_of_undying 5"); wait = 15; }
            case 84 -> { shot(mc, "32_totem_hotbar_12"); cmd(mc, "experience add @s 30 levels"); wait = 15; }
            case 85 -> { shot(mc, "33_totem_hotbar_gross"); mc.options.getGuiScale().setValue(0); mc.onResolutionChanged(); wait = 5; }
            case 86 -> {
                ModConfig.get().totemCounterSize = 100;
                InvseeItemsScreen pick = new InvseeItemsScreen(null);
                mc.setScreen(pick);
                log("Items in der Auswahl: " + pick.testAllCount() + " (vorher 1504, jetzt mit allen Trank-Sorten)");
                pick.testSearch("turtle");
                log("Suche 'turtle': " + pick.testFilteredCount() + " Treffer (Turtle Master: 4 Arten x 3 + Panzer/Ei)");
                pick.testSearch("sharpness");
                log("Suche 'sharpness': " + pick.testFilteredCount() + " Treffer (erwartet 5 Bücher)");
                pick.testSearch("goat horn");
                log("Suche 'goat horn': " + pick.testFilteredCount() + " Treffer (erwartet 1 + 8 Hörner)");
                pick.testSearch("strength");
                log("Suche 'strength': " + pick.testFilteredCount() + " Treffer");
                wait = 15;
            }
            case 87 -> {
                shot(mc, "34_invsee_traenke");
                ModConfig.get().invseeItems = new java.util.ArrayList<>(java.util.List.of(
                        "minecraft:splash_potion#minecraft:strong_strength", "minecraft:splash_potion", "minecraft:potion#minecraft:fire_resistance",
                        "minecraft:enchanted_book#ench=minecraft:sharpness@5"));
                SimpleInventory inv = new SimpleInventory(54);
                inv.setStack(0, potion(Items.SPLASH_POTION, "strong_strength", 3));
                inv.setStack(1, potion(Items.SPLASH_POTION, "strength", 2));
                inv.setStack(2, potion(Items.POTION, "fire_resistance", 1));
                inv.setStack(3, potion(Items.POTION, "long_fire_resistance", 1));
                inv.setStack(4, dev.pvputils.util.ItemKeys.stackFor("minecraft:enchanted_book#ench=minecraft:sharpness@5"));
                inv.setStack(5, dev.pvputils.util.ItemKeys.stackFor("minecraft:enchanted_book#ench=minecraft:sharpness@4"));
                GenericContainerScreenHandler h = GenericContainerScreenHandler.createGeneric9x6(1, mc.player.getInventory(), inv);
                InvseeOverlay.onCommandSent("invsee xyzoom");
                mc.setScreen(new GenericContainerScreen(h, mc.player.getInventory(), net.minecraft.text.Text.literal("Inventar von xyzoom")));
                wait = 20;
            }
            case 88 -> {
                var lines = InvseeOverlay.count((net.minecraft.client.gui.screen.ingame.HandledScreen<?>) mc.currentScreen, ModConfig.get());
                StringBuilder sb = new StringBuilder();
                for (var l : lines) sb.append(l.name().getString()).append("=").append(l.count()).append("; ");
                log("InvSee Tränke: " + sb + "(erwartet Stärke II Wurf=1, alle Wurftränke=2, Feuerschutz=1, Schärfe V=1)");
                shot(mc, "35_invsee_traenke_overlay");
                wait = 5;
            }
            case 89 -> {
                mc.setScreen(null);
                mc.options.getGuiScale().setValue(3);
                mc.onResolutionChanged();
                MainMenuScreen m = new MainMenuScreen(null);
                mc.setScreen(m);
                m.testSelectTab(1);
                wait = 10;
            }
            case 90 -> { shot(mc, "36_glas_totem"); ((MainMenuScreen) mc.currentScreen).testSelectTab(2); wait = 8; }
            case 91 -> { shot(mc, "37_glas_warnungen"); ((MainMenuScreen) mc.currentScreen).testSelectTab(3); wait = 8; }
            case 92 -> { shot(mc, "38_glas_invsee"); ((MainMenuScreen) mc.currentScreen).testSearch("farbe"); ModConfig.get().moduleColors.set(1, 0xFF6BD8); wait = 8; }
            case 93 -> { shot(mc, "39_farben"); mc.currentScreen.close(); wait = 1; }
            case 94 -> { log("Kurz nach Schließen noch offen (Animation)? " + (mc.currentScreen != null) + " (erwartet true)"); wait = 10; }
            case 95 -> { log("Nach Animation geschlossen? " + (mc.currentScreen == null) + " (erwartet true)"); mc.options.getGuiScale().setValue(0); mc.onResolutionChanged(); wait = 5; }
            case 96 -> {
                // Leeres InvSee: nur Items mit Anzahl > 0 sollen erscheinen
                ModConfig.get().invseeHideZero = true;
                ModConfig.get().invseeItems = new java.util.ArrayList<>(java.util.List.of("minecraft:totem_of_undying", "minecraft:end_crystal", "minecraft:ender_pearl"));
                SimpleInventory inv = new SimpleInventory(54);
                inv.setStack(0, new ItemStack(Items.END_CRYSTAL, 20));
                GenericContainerScreenHandler h = GenericContainerScreenHandler.createGeneric9x6(1, mc.player.getInventory(), inv);
                InvseeOverlay.onCommandSent("invsee xyzoom");
                mc.setScreen(new GenericContainerScreen(h, mc.player.getInventory(), net.minecraft.text.Text.literal("Inventar von xyzoom")));
                wait = 15;
            }
            case 97 -> {
                var lines = InvseeOverlay.count((net.minecraft.client.gui.screen.ingame.HandledScreen<?>) mc.currentScreen, ModConfig.get());
                StringBuilder sb = new StringBuilder();
                for (var l : lines) sb.append(l.id()).append("=").append(l.count()).append(" ");
                log("Nur vorhandene Items: " + sb + "(erwartet nur end_crystal=20)");
                mc.setScreen(null);
                mc.options.getGuiScale().setValue(3);
                mc.onResolutionChanged();
                MainMenuScreen m = new MainMenuScreen(null);
                mc.setScreen(m);
                m.testSelectTab(1);
                wait = 10;
            }
            case 98 -> {
                // Standard-Farben fürs Vorzeigen
                mc.options.tutorialStep = net.minecraft.client.tutorial.TutorialStep.NONE; mc.getTutorialManager().setStep(net.minecraft.client.tutorial.TutorialStep.NONE); mc.getToastManager().clear();
                ModConfig.get().moduleColors = new java.util.ArrayList<>(ModConfig.DEFAULT_MODULE_COLORS);
                ModConfig.get().menuOpacity = ModConfig.DEFAULT_MENU_OPACITY; ModConfig.get().menuDim = ModConfig.DEFAULT_MENU_DIM; ModConfig.get().menuTint = ModConfig.DEFAULT_MENU_TINT;
                mc.options.getGuiScale().setValue(2); mc.onResolutionChanged();
                MainMenuScreen m = new MainMenuScreen(null); mc.setScreen(m); m.testSelectTab(0); wait = 10;
            }
            case 99 -> { shot(mc, "50_normal_blast"); ((MainMenuScreen) mc.currentScreen).testSelectTab(1); wait = 6; }
            case 100 -> { shot(mc, "51_normal_totem"); ((MainMenuScreen) mc.currentScreen).testSelectTab(2); wait = 6; }
            case 101 -> { shot(mc, "52_normal_warnungen"); if (!ModConfig.get().invseeItems.contains("minecraft:firework_rocket")) ModConfig.get().invseeItems.add("minecraft:firework_rocket"); ((MainMenuScreen) mc.currentScreen).testSelectTab(3); wait = 6; }
            case 102 -> { shot(mc, "54_normal_invsee"); ((MainMenuScreen) mc.currentScreen).testSelectTab(4); wait = 6; }
            case 103 -> { shot(mc, "55_normal_itemlock"); ((MainMenuScreen) mc.currentScreen).testSelectTab(5); wait = 6; }
            case 104 -> { shot(mc, "56_effekte"); ((MainMenuScreen) mc.currentScreen).testSelectTab(6); wait = 6; }
            case 105 -> { shot(mc, "56_hud"); ((MainMenuScreen) mc.currentScreen).testSelectTab(7); wait = 6; }
            case 106 -> { shot(mc, "57_normal_allgemein"); mc.options.getGuiScale().setValue(0); mc.onResolutionChanged(); wait = 5; }
            case 107 -> { ModConfig.get().menuStyle = 1; mc.options.getGuiScale().setValue(2); mc.onResolutionChanged();
                MainMenuScreen m = new MainMenuScreen(null); mc.setScreen(m); m.testSelectTab(1); wait = 10; }
            case 108 -> { shot(mc, "60_m3_totem"); ((MainMenuScreen) mc.currentScreen).testSelectTab(7); wait = 6; }
            case 109 -> { shot(mc, "61_m3_allgemein"); ((MainMenuScreen) mc.currentScreen).testSelectTab(4); wait = 6; }
            case 110 -> { shot(mc, "62_m3_itemlock"); ModConfig.get().menuStyle = 2; ((MainMenuScreen) mc.currentScreen).testSelectTab(1); wait = 6; }
            case 111 -> { shot(mc, "63_m4_totem"); ((MainMenuScreen) mc.currentScreen).testSelectTab(7); wait = 6; }
            case 112 -> { shot(mc, "64_m4_allgemein"); ((MainMenuScreen) mc.currentScreen).testSelectTab(4); wait = 6; }
            case 113 -> { shot(mc, "65_m4_itemlock"); ModConfig.get().darkGlassColor = 0x22D3EE; ((MainMenuScreen) mc.currentScreen).testSelectTab(1); wait = 6; }
            case 114 -> { shot(mc, "66_m4_tuerkis"); ModConfig.get().darkGlassColor = ModConfig.LILA; wait = 2; }
            case 115 -> { mc.setScreen(null); ModConfig.get().menuStyle = 1; ModConfig.get().popFxStyle = "feuerwerk"; dev.pvputils.fx.PopEffects.preview(false); wait = 8; }
            case 116 -> { shot(mc, "67_fx_feuerwerk"); ModConfig.get().popFxStyle = "blitz"; dev.pvputils.fx.PopEffects.preview(false); wait = 3; }
            case 117 -> { shot(mc, "68_fx_blitz"); ModConfig.get().popFxStyle = "phoenix"; dev.pvputils.fx.PopEffects.preview(false); wait = 6; }
            case 118 -> { shot(mc, "69_fx_flammen"); ModConfig.get().popFxStyle = "juwelen"; dev.pvputils.fx.PopEffects.preview(false); wait = 8; }
            case 119 -> { shot(mc, "70_fx_konfetti"); ModConfig.get().handMainScale = 60; ModConfig.get().handOffScale = 170; wait = 30; }
            case 120 -> { shot(mc, "71_hand_groesse"); ModConfig.get().handMainScale = 100; ModConfig.get().handOffScale = 100; ModConfig.get().droppedScale = 300;
                mc.player.networkHandler.sendChatCommand("summon item ^ ^1 ^3 {Item:{id:\"minecraft:diamond_sword\",count:1},PickupDelay:32767}"); wait = 40; }
            case 121 -> { shot(mc, "72_drop_gross"); ModConfig.get().droppedScale = 100; ModConfig.get().popFxStyle = "magie"; ModConfig.get().ringCount = 3; ModConfig.get().ringGap = 3; dev.pvputils.fx.NeonRings.preview(); wait = 14; }
            case 122 -> { shot(mc, "73_neon_ring"); ModConfig.get().ringRainbow = true; dev.pvputils.fx.NeonRings.preview(); wait = 18; }
            case 123 -> { shot(mc, "74_neon_regenbogen"); ModConfig.get().ringRainbow = false; ModConfig.get().ringCount = 1; ModConfig.get().ringGap = 0;
                ModConfig.get().droppedItems.clear(); ModConfig.get().droppedItems.add("minecraft:diamond_sword"); ModConfig.get().droppedSizes.put("minecraft:diamond_sword", 260);
                MainMenuScreen m = new MainMenuScreen(null); mc.setScreen(m); m.testSelectTab(5); m.testSelectSub(0); wait = 20; }
            case 124 -> { shot(mc, "75_effekte_pop"); ((MainMenuScreen) mc.currentScreen).testSelectSub(1); wait = 12; }
            case 125 -> { shot(mc, "76_effekte_ringe"); ((MainMenuScreen) mc.currentScreen).testSelectSub(4); wait = 6; }
            case 126 -> { shot(mc, "77_effekte_boden"); mc.setScreen(null);
                mc.player.networkHandler.sendChatCommand("kill @e[type=item]");
                mc.player.networkHandler.sendChatCommand("summon item ^1 ^1 ^3 {Item:{id:\"minecraft:diamond_sword\",count:1},PickupDelay:32767}");
                mc.player.networkHandler.sendChatCommand("summon item ^-1 ^1 ^3 {Item:{id:\"minecraft:golden_apple\",count:1},PickupDelay:32767}"); wait = 40; }
            case 127 -> { shot(mc, "78_boden_pro_item"); ModConfig.get().droppedFlat = true; wait = 6; }
            case 128 -> { shot(mc, "81_boden_2d"); ModConfig.get().droppedFlat = false; ModConfig.get().droppedItems.clear();
                ModConfig.get().menuScale = 75; ModConfig.get().menuOffX = -60; ModConfig.get().menuOffY = 10;
                MainMenuScreen m = new MainMenuScreen(null); mc.setScreen(m); m.testSelectTab(7); m.testSelectSub(3); m.testEdit(true); wait = 20; }
            case 129 -> { shot(mc, "82_gui_editor"); ((MainMenuScreen) mc.currentScreen).testEdit(false); wait = 6; }
            case 130 -> { shot(mc, "83_menu_klein"); ModConfig.get().menuScale = 100; ModConfig.get().menuOffX = 0; ModConfig.get().menuOffY = 0; mc.setScreen(null);
                ModConfig.get().ringWho = 1; ModConfig.get().ringMode = 1;
                mc.player.setPitch(35);
                mc.player.networkHandler.sendChatCommand("item replace entity @s weapon.offhand with totem_of_undying");
                mc.player.networkHandler.sendChatCommand("damage @s 1000 minecraft:generic"); wait = 14; }
            case 131 -> { shot(mc, "79_pop_normal_kein_ring");
                mc.player.networkHandler.sendChatCommand("item replace entity @s weapon.offhand with totem_of_undying");
                mc.player.networkHandler.sendChatCommand("damage @s 1000 minecraft:mace_smash"); wait = 14; }
            case 132 -> { shot(mc, "80_pop_mace_ring"); ModConfig.get().ringWho = 0; mc.player.setPitch(0); wait = 30; }
            case 133 -> { mc.player.setYaw(0); mc.player.setPitch(-10);
                mc.player.networkHandler.sendChatCommand("summon ender_pearl ~-4 ~1.5 ~6 {Motion:[0.55,0.45,0.0]}"); wait = 14; }
            case 134 -> { shot(mc, "84_perlen_spur"); mc.player.setPitch(0); mc.options.playerListKey.setPressed(true); wait = 3; }
            case 135 -> { shot(mc, "85_tab_ausgeblendet"); mc.options.playerListKey.setPressed(false); wait = 2; }
            case 136 -> { ModConfig.get().pearlTrailStyle = 2; ModConfig.get().pearlTrailGradient = true; ModConfig.get().pearlTrailLength = 10; mc.player.setPitch(-10);
                mc.player.networkHandler.sendChatCommand("summon ender_pearl ~-4 ~1.5 ~6 {Motion:[0.55,0.45,0.0]}"); wait = 14; }
            case 137 -> { shot(mc, "86_perlen_doppelt_verlauf"); ModConfig.get().pearlTrailStyle = 0; ModConfig.get().pearlTrailGradient = false; ModConfig.get().pearlTrailLength = 10; mc.player.setPitch(0); wait = 2; }
            case 138 -> { mc.setScreen(new net.minecraft.client.gui.screen.ingame.InventoryScreen(mc.player)); wait = 10; }
            case 139 -> { shot(mc, "90_highlight_standard"); ModConfig g = ModConfig.get(); g.totemHlGradient = true; g.totemHlShape = 1; g.totemHlThickness = 3; g.totemHlDim = 60; wait = 5; }
            case 140 -> { shot(mc, "91_highlight_ecken_verlauf"); ModConfig g = ModConfig.get(); g.totemHlRainbow = true; g.totemHlShape = 2; g.totemHlDim = 0; wait = 5; }
            case 141 -> { shot(mc, "92_highlight_kreis_regenbogen"); ModConfig g = ModConfig.get(); g.totemHlRainbow = false; g.totemHlGradient = false; g.totemHlShape = 0; g.totemHlThickness = 2;
                MainMenuScreen m = new MainMenuScreen(null); mc.setScreen(m); m.testSelectTab(1); m.testSelectSub(1); wait = 20; }
            case 142 -> { shot(mc, "93_highlight_menue"); ((MainMenuScreen) mc.currentScreen).testSelectSub(0); wait = 2; }
            case 143 -> { checkFxSwitches(mc); 
                // FPS-Messung: Menü offen vs. zu
                mc.options.getEnableVsync().setValue(false); mc.options.getMaxFps().setValue(260);
                MainMenuScreen m = new MainMenuScreen(null); mc.setScreen(m); m.testSelectTab(7); m.testSearch("Menü-Farbe"); wait = 100;
            }
            case 144 -> { System.out.println("[AUTOTEST] FPS Menü offen: " + mc.getCurrentFps()); shot(mc, "58_farbbalken"); mc.setScreen(null); wait = 100; }
            case 145 -> { System.out.println("[AUTOTEST] FPS Menü zu: " + mc.getCurrentFps()); wait = 2; }
            case 146 -> { System.out.println("[AUTOTEST] FERTIG"); mc.scheduleStop(); }
            default -> { if (step > 900) mc.scheduleStop(); }
        }
    }

    private net.minecraft.client.network.OtherClientPlayerEntity fake;

    private ItemStack potion(Item item, String potionPath, int count) {
        ItemStack st = new ItemStack(item, count);
        net.minecraft.registry.Registries.POTION.getEntry(net.minecraft.util.Identifier.ofVanilla(potionPath))
                .ifPresent(e -> st.set(net.minecraft.component.DataComponentTypes.POTION_CONTENTS, new net.minecraft.component.type.PotionContentsComponent(e)));
        return st;
    }

    private void select(MinecraftClient mc, int slot) {
        mc.player.getInventory().setSelectedSlot(slot);
        mc.getNetworkHandler().sendPacket(new net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket(slot));
    }

    private void log(String m) { System.out.println("[AUTOTEST] " + m); }

    private void state(MinecraftClient mc, String where) {
        long onGround = mc.world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class, mc.player.getBoundingBox().expand(8), e -> e.getStack().isOf(Items.ELYTRA)).size();
        var srv = mc.getServer().getPlayerManager().getPlayer(mc.player.getUuid());
        log(where + ": slot0=" + mc.player.getInventory().getStack(0).getItem() + " cursor=" + mc.player.currentScreenHandler.getCursorStack().getItem()
                + " boden=" + onGround + " server-slot0=" + srv.getInventory().getStack(0).getItem() + " screen=" + (mc.currentScreen == null ? null : mc.currentScreen.getClass().getSimpleName()));
    }

    private void slotClick(MinecraftClient mc, int slotId, int button, net.minecraft.screen.slot.SlotActionType type) {
        try {
            var screen = (net.minecraft.client.gui.screen.ingame.HandledScreen<?>) mc.currentScreen;
            var slot = slotId >= 0 ? screen.getScreenHandler().getSlot(slotId) : null;
            var m = net.minecraft.client.gui.screen.ingame.HandledScreen.class.getDeclaredMethod("onMouseClick",
                    net.minecraft.screen.slot.Slot.class, int.class, int.class, net.minecraft.screen.slot.SlotActionType.class);
            m.setAccessible(true);
            m.invoke(screen, slot, slotId, button, type);
        } catch (Exception e) { throw new RuntimeException(e); }
    }

    /** Klickt im Hauptmenü auf Tab i (über die öffentliche Klick-Logik). */
    private void click(MinecraftClient mc, int i) {
        if (!(mc.currentScreen instanceof MainMenuScreen m)) return;
        m.testSelectTab(i);
    }

    private void openInvsee(MinecraftClient mc) {
        SimpleInventory inv = new SimpleInventory(54);
        int k = 0;
        inv.setStack(k++, ench(mc, Items.NETHERITE_HELMET, Enchantments.BLAST_PROTECTION));
        inv.setStack(k++, ench(mc, Items.NETHERITE_CHESTPLATE, Enchantments.BLAST_PROTECTION));
        inv.setStack(k++, ench(mc, Items.NETHERITE_LEGGINGS, Enchantments.PROTECTION));
        inv.setStack(k++, ench(mc, Items.NETHERITE_BOOTS, Enchantments.BLAST_PROTECTION));
        for (int i = 0; i < 11; i++) inv.setStack(9 + i, new ItemStack(Items.TOTEM_OF_UNDYING));
        inv.setStack(20, new ItemStack(Items.END_CRYSTAL, 12));
        inv.setStack(21, new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 16));
        inv.setStack(22, new ItemStack(Items.OBSIDIAN, 63));
        inv.setStack(23, new ItemStack(Items.COBWEB, 64));
        inv.setStack(24, new ItemStack(Items.EXPERIENCE_BOTTLE, 64));
        int[][] rockets = {{1, 50}, {2, 30}, {3, 64}};
        for (int i = 0; i < 3; i++) {
            ItemStack r = new ItemStack(Items.FIREWORK_ROCKET, rockets[i][1]);
            r.set(net.minecraft.component.DataComponentTypes.FIREWORKS, new net.minecraft.component.type.FireworksComponent(rockets[i][0], java.util.List.of()));
            inv.setStack(27 + i, r);
        }
        if (!ModConfig.get().invseeItems.contains("minecraft:firework_rocket#flight=1")) ModConfig.get().invseeItems.add("minecraft:firework_rocket#flight=1");
        GenericContainerScreenHandler h = GenericContainerScreenHandler.createGeneric9x6(1, mc.player.getInventory(), inv);
        InvseeOverlay.onCommandSent("invsee xyzoom");
        mc.setScreen(new GenericContainerScreen(h, mc.player.getInventory(), Text.literal("Inventar von xyzoom")));
    }
}
