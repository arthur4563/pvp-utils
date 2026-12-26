package dev.pvputils.test;

import dev.pvputils.config.ModConfig;
import dev.pvputils.cos.CosLibrary;
import dev.pvputils.cos.CosLibrary.Cat;
import dev.pvputils.cos.CosSkins;
import dev.pvputils.cos.Cosmetics;
import dev.pvputils.screen.CosmeticsScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.entity.EquipmentSlot;

import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/** Fotografiert alle Cosmetics: Galerie, am Spieler, in der Hand. */
final class CosTest {
    record Shot(String name, int ticks, Runnable setup) {}
    private static void ck0(String t, boolean ok) { System.out.println("[AUTOTEST] " + t + ": " + (ok ? "OK" : "FEHLER")); }
    static List<Shot> shots(MinecraftClient mc) {
        List<Shot> l = new ArrayList<>(); String only = System.getenv("PVPU_COS"); if (only == null) only = "galerie,welt,hand";
        try { Files.createDirectories(CosSkins.FOLDER); try (var in = mc.getResourceManager().open(net.minecraft.util.Identifier.ofVanilla("textures/entity/player/slim/noor.png"))) { Files.write(CosSkins.FOLDER.resolve("Testkumpel.png"), in.readAllBytes()); } } catch (Exception e) { e.printStackTrace(); }
        mc.options.getGuiScale().setValue(2); mc.onResolutionChanged();
        ModConfig c = ModConfig.get(); c.cosPick.clear(); c.totemHud = false; c.warnEnabled = false; c.totemHl = false;
        if (only.contains("galerie")) {
            for (Cat k : Cat.values()) { int n = (CosLibrary.of(k).size() + 4) / 4; for (int p = 0; p * 2 < n; p++) { int q = p; l.add(new Shot("cos_g_" + k.name().toLowerCase() + "_" + p, 6, () -> { if (!(mc.currentScreen instanceof CosmeticsScreen)) mc.setScreen(new CosmeticsScreen(null)); ((CosmeticsScreen) mc.currentScreen).testCat(k); ((CosmeticsScreen) mc.currentScreen).testScroll(q * 200); })); } }
        }
        String[][] o = {{"krone", null, "engel", null, "runen", "drache"}, {"zylinder", "sonnenbrille", "daemon", null, "glut", "kumpel"}, {"weihnachten", "bandana", null, "aurora", "frost", "fuchs"}, {"fuchsohren", "kitsune", "phoenix", null, "blueten", "eule"},
                {"kopfhoerer", "visier", "mecha", null, "splitter", "drohne"}, {"kabuto", "oni", "katana", null, null, "geist"}, {"drachenhoerner", null, "drache", null, null, "drache"}, {"zauberhut", null, "rucksack", null, "runen", "eule"}, {"heiligenschein", null, "aether", null, null, "fuchs"}, {"snapback", "bandana", "jetpack", null, null, "drohne"}, {"hoerner", null, "nachtfluegel", null, "splitter", "geist"}, {"beanie", null, "klingen", null, null, "kumpel"}};
        if (only.contains("welt")) {
            l.add(new Shot(null, 3, () -> { mc.setScreen(null); mc.player.setPitch(8); mc.options.hudHidden = true; }));
            for (int i = 0; i < o.length; i++) { String[] q = o[i]; int n = i;
                for (int v = 0; v < 2; v++) { int w = v; l.add(new Shot("cos_w_" + i + (v == 0 ? "_vorne" : "_hinten"), 14, () -> { mc.setScreen(null); mc.options.hudHidden = true; mc.options.setPerspective(w == 0 ? Perspective.THIRD_PERSON_FRONT : Perspective.THIRD_PERSON_BACK);
                    mc.player.setPitch(w == 0 ? -4 : 14); for (int k = 0; k < 6; k++) Cosmetics.pick(Cat.values()[k], q[k]); mc.options.forwardKey.setPressed(w == 1); if (w == 1) mc.player.setYaw(mc.player.getYaw() + 25); })); }
                if (n == 3) l.add(new Shot(null, 4, () -> { mc.options.forwardKey.setPressed(false); mc.player.networkHandler.sendChatCommand("gamemode survival"); }));
                if (n == 3) l.add(new Shot("cos_w_inventar", 8, () -> { Cosmetics.pick(Cat.BACK, "phoenix"); mc.options.forwardKey.setPressed(false); mc.setScreen(new net.minecraft.client.gui.screen.ingame.InventoryScreen(mc.player)); })); }
            l.add(new Shot("cos_w_ruestung", 14, () -> { mc.options.forwardKey.setPressed(false); mc.options.setPerspective(Perspective.THIRD_PERSON_FRONT); mc.player.setPitch(-4); Cosmetics.pick(Cat.BACK, "drache"); Cosmetics.pick(Cat.CAPE, null); mc.player.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET)); mc.player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE)); Cosmetics.pick(Cat.HEAD, "krone"); Cosmetics.pick(Cat.FACE, "sonnenbrille"); }));
            l.add(new Shot("cos_w_elytra_fluegel", 14, () -> { mc.options.setPerspective(Perspective.THIRD_PERSON_BACK); mc.player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA)); }));
            l.add(new Shot("cos_w_elytra_umhang", 14, () -> { Cosmetics.pick(Cat.BACK, null); Cosmetics.pick(Cat.CAPE, "deco"); }));
            l.add(new Shot("cos_w_farbe", 14, () -> { mc.player.equipStack(EquipmentSlot.CHEST, ItemStack.EMPTY); mc.player.equipStack(EquipmentSlot.HEAD, ItemStack.EMPTY); Cosmetics.pick(Cat.CAPE, null); Cosmetics.pick(Cat.BACK, "engel"); Cosmetics.color(Cat.BACK, 0x33E07A); Cosmetics.color(Cat.HEAD, 0x33E07A); Cosmetics.pick(Cat.HEAD, "zylinder"); }));
            l.add(new Shot(null, 2, () -> { ModConfig.get().cosMode.clear(); ModConfig.get().cosColor.clear(); }));
        }
        if (only.contains("welt")) l.add(new Shot(null, 2, () -> mc.player.networkHandler.sendChatCommand("gamemode creative")));
        if (only.contains("logik")) {
            CosmeticsScreen[] g = new CosmeticsScreen[1];
            java.util.function.BiConsumer<String, Boolean> ck = (n, ok) -> System.out.println("[AUTOTEST] " + n + ": " + (ok ? "OK" : "FEHLER"));
            java.util.function.Consumer<int[]> click = q -> { g[0].mouseClicked(new net.minecraft.client.gui.Click(q[0], q[1], new net.minecraft.client.input.MouseInput(0, 0)), false); g[0].mouseReleased(new net.minecraft.client.gui.Click(q[0], q[1], new net.minecraft.client.input.MouseInput(0, 0))); };
            l.add(new Shot(null, 5, () -> { mc.setScreen(g[0] = new CosmeticsScreen(null)); g[0].testCat(Cat.HEAD); }));
            l.add(new Shot(null, 5, () -> {
                click.accept(g[0].testCard(2)); ck.accept("Karte anklicken", CosLibrary.of(Cat.HEAD).get(1).key().equals(Cosmetics.pick(Cat.HEAD)));
                click.accept(g[0].testCard(2)); ck.accept("Nochmal klicken = aus", Cosmetics.pick(Cat.HEAD) == null);
                click.accept(g[0].testBar("SIZE", null)); ck.accept("Größe " + Cosmetics.size(Cat.HEAD), Cosmetics.size(Cat.HEAD) != 100);
                click.accept(g[0].testBar("MODE", null)); click.accept(g[0].testBar("HUE", null)); ck.accept("Farbe " + Integer.toHexString(Cosmetics.color(Cat.HEAD)), Cosmetics.mode(Cat.HEAD) == 1 && Cosmetics.color(Cat.HEAD) != 0x8B5CF6);
                g[0].testCat(Cat.PET); click.accept(g[0].testBar("ADD", null)); for (char ch : "Kolle-ge_1".toCharArray()) g[0].charTyped(new net.minecraft.client.input.CharInput(ch, 0)); g[0].keyPressed(new net.minecraft.client.input.KeyInput(257, 0, 0));
                ck.accept("Kumpel eintragen " + ModConfig.get().cosFriends, ModConfig.get().cosFriends.equals(List.of("Kollege_1")) && "Kollege_1".equals(Cosmetics.friendOf(Cat.PET)));
                click.accept(g[0].testBar("FRIEND", "Testkumpel")); ck.accept("Skin aus dem Ordner", "Testkumpel".equals(Cosmetics.friendOf(Cat.PET)) && CosSkins.state("Testkumpel") == CosSkins.State.OK && CosSkins.friend("Testkumpel").slim());
                ModConfig.save(); String before = ModConfig.exportJson(); ModConfig.load(); ck.accept("Gespeichert und geladen", ModConfig.exportJson().equals(before));
                int[] q = g[0].testBar("FRIEND", "Kollege_1"); click.accept(new int[]{q[0] + q[2] / 2 - 5, q[1]}); ck.accept("Kumpel löschen", ModConfig.get().cosFriends.isEmpty());
                for (int i = 0; i < 200; i++) { Cosmetics.random(); for (Cat k : Cat.values()) if (Cosmetics.pick(k) != null && Cosmetics.def(k) == null) ck.accept("Zufall " + k, false); } ck.accept("Zufall 200x", true);
                java.util.Set<String> keys = new java.util.HashSet<>(); for (Cat k : Cat.values()) for (var d : CosLibrary.of(k)) if (!keys.add(k + d.key())) ck.accept("Doppelt " + d.key(), false);
                for (Cat k : Cat.values()) for (var d : CosLibrary.of(k)) { var cv = Cosmetics.canvas(k); cv.part = -1; cv.life = .3f; d.draw().draw(cv); if (k != Cat.SKIN && cv.out.isEmpty()) ck.accept("Leer " + k + " " + d.key(), false); }
                // Nur eigene Items werden getauscht, nie die von anderen Spielern
                ModConfig.get().cosPick.clear(); Cosmetics.pick(Cat.WEAPON, "katana"); Cosmetics.pick(Cat.TOTEM, "herz");
                var other = new net.minecraft.client.network.OtherClientPlayerEntity(mc.world, new com.mojang.authlib.GameProfile(new java.util.UUID(5, 1), "Anderer"));
                java.util.function.BiFunction<ItemStack, net.minecraft.entity.LivingEntity, Boolean> sw = (st, e) -> { var a = new net.minecraft.client.render.item.ItemRenderState(); mc.getItemModelManager().clearAndUpdate(a, st, net.minecraft.item.ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, mc.world, e, 0); return a.isAnimated(); };
                ItemStack sword = new ItemStack(Items.DIAMOND_SWORD), tot = new ItemStack(Items.TOTEM_OF_UNDYING), axe = new ItemStack(Items.DIAMOND_AXE);
                ck.accept("Eigene Items getauscht", sw.apply(sword, mc.player) && sw.apply(tot, mc.player) && !sw.apply(axe, mc.player) && !sw.apply(new ItemStack(Items.APPLE), mc.player));
                ck.accept("Andere Spieler unverändert", !sw.apply(sword, other) && !sw.apply(tot, other) && !sw.apply(tot, null));
                ModConfig.get().cosFriendOf.put("skin", "Testkumpel"); Cosmetics.pick(Cat.SKIN, "kumpel_skin"); Cosmetics.pick(Cat.CAPE, "deco"); var s1 = mc.player.getSkin(); ck.accept("Skin und Umhang nur bei dir", s1.cape() != null && s1.body().texturePath().getPath().startsWith("cos/made") && other.getSkin().cape() == null && !other.getSkin().body().texturePath().getPath().startsWith("cos/"));
                ModConfig.get().cosOn = false; ck.accept("Ausgeschaltet = alles normal", mc.player.getSkin().cape() == null && !sw.apply(sword, mc.player)); ModConfig.get().cosOn = true;
                // Rechenzeit am Spieler ohne Zeichnen
                long t0 = System.nanoTime(); int n = 0; for (int i = 0; i < 300; i++) for (String[] p : new String[][]{{"HEAD", "zauberhut"}, {"FACE", "kitsune"}, {"BACK", "engel"}, {"AURA", "splitter"}, {"PET", "drache"}}) { var cv = Cosmetics.canvas(Cat.valueOf(p[0])); CosLibrary.get(Cat.valueOf(p[0]), p[1]).draw().draw(cv); n += cv.out.size(); }
                System.out.println("[AUTOTEST] Volles Outfit: " + (System.nanoTime() - t0) / 300000 + " µs pro Bild, " + n / 300 + " Flächen");
                ModConfig.get().cosPick.clear(); ModConfig.get().cosSize.clear(); ModConfig.get().cosMode.clear(); mc.options.getEnableVsync().setValue(false);
            }));
            for (Cat k : Cat.values()) l.add(new Shot("cos_g_fps_" + k.name().toLowerCase(), 50, () -> { if (!(mc.currentScreen instanceof CosmeticsScreen)) mc.setScreen(new CosmeticsScreen(null)); ((CosmeticsScreen) mc.currentScreen).testCat(k); dev.pvputils.cos.CosRender.drawn = 0; }));
            l.add(new Shot("cos_g_fps_alt", 50, () -> mc.setScreen(new dev.pvputils.screen.FxGalleryScreen(null, true))));
            l.add(new Shot("cos_klein", 10, () -> { mc.options.getGuiScale().setValue(4); mc.onResolutionChanged(); mc.setScreen(new CosmeticsScreen(null)); ((CosmeticsScreen) mc.currentScreen).testCat(Cat.TOTEM); }));
            l.add(new Shot("cos_menue", 20, () -> { mc.options.getGuiScale().setValue(2); mc.onResolutionChanged(); mc.setScreen(new dev.pvputils.screen.MainMenuScreen(null)); }));
        }
        if (only.contains("sync")) SyncTest.add(mc, l);
        if (only.contains("flug")) {
            List<String> w = CosLibrary.of(Cat.BACK).stream().filter(CosLibrary.Def::wings).map(CosLibrary.Def::key).toList(); String part = System.getenv("PVPU_TEIL");
            l.add(new Shot(null, 6, () -> { mc.setScreen(null); mc.options.hudHidden = true; mc.options.setPerspective(Perspective.THIRD_PERSON_BACK); mc.player.setPitch(8); mc.player.networkHandler.sendChatCommand("gamemode survival"); mc.player.networkHandler.sendChatCommand("effect give @s resistance infinite 10"); mc.player.networkHandler.sendChatCommand("item replace entity @s armor.chest with elytra[unbreakable={}]"); }));
            Runnable fly = () -> { mc.player.setPitch(0); mc.player.networkHandler.sendChatCommand("tp @s ~ 260 ~ 0 0"); };
            Runnable go = () -> { mc.player.startGliding(); mc.player.networkHandler.sendPacket(new net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket(mc.player, net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket.Mode.START_FALL_FLYING)); };
            for (String k : w) { l.add(new Shot("flug_a_" + k, 8, () -> { mc.options.sneakKey.setPressed(false); Cosmetics.pick(Cat.BACK, k); })); l.add(new Shot("flug_b_" + k, 14, () -> {})); l.add(new Shot("flug_c_" + k, 6, () -> mc.options.sneakKey.setPressed(true))); l.add(new Shot("flug_d_" + k, 4, () -> { mc.options.sneakKey.setPressed(false); mc.options.setPerspective(Perspective.THIRD_PERSON_FRONT); mc.player.setPitch(-6); })); l.add(new Shot(null, 1, () -> { mc.options.setPerspective(Perspective.THIRD_PERSON_BACK); mc.player.setPitch(8); })); }
            ModConfig.get().cosElytra = 2;
            for (int e = 0; e < 3; e++) { int q = e; l.add(new Shot("flug_u" + e, 10, () -> { Cosmetics.pick(Cat.BACK, null); Cosmetics.pick(Cat.CAPE, "kristall"); ModConfig.get().cosElytra = q; })); }
            l.add(new Shot("flug_v0", 16, () -> { mc.setScreen(new CosmeticsScreen(null)); ((CosmeticsScreen) mc.currentScreen).testCat(Cat.CAPE); ((CosmeticsScreen) mc.currentScreen).testYaw(168); ModConfig.get().cosElytra = 2; dev.pvputils.cos.CosRender.flyView = true; }));
            for (String k : new String[]{"welle", "karte", "diamant"}) l.add(new Shot("flug_v_" + k, 12, () -> Cosmetics.pick(Cat.CAPE, k)));
            l.add(new Shot(null, 3, () -> { dev.pvputils.cos.CosRender.flyView = false; mc.setScreen(null); }));
            // Bewegung darf beim Loslaufen, Stehenbleiben und Abheben nicht springen
            l.add(new Shot(null, 2, () -> { for (String k : w) { try {
                var m = Class.forName("dev.pvputils.cos.Look").getDeclaredMethod("step", dev.pvputils.cos.Cos.class, float.class, boolean.class, float.class); m.setAccessible(true); Object look = Cosmetics.me(); float worst = 0, soft = 0; float[] last = null; var d = CosLibrary.get(Cat.BACK, k); float t0 = 2500;
                for (int i = 0; i < 400; i++) { soft += (((i / 60) % 2 == 0 ? 0 : 1) - soft) * .13f; float walk = soft; var g = Cosmetics.canvas(Cat.BACK); g.t = t0 + i / 60f; m.invoke(look, g, walk, i > 240 && i < 330, 1 / 60f); d.draw().draw(g); float[] p = new float[200]; int cn = 0; for (var q : g.out) if (q.kind() == dev.pvputils.cos.Cos.Kind.LIT && cn < 200) p[cn++] = q.o().x + q.o().z; if (last != null) for (int j = 0; j < cn; j++) worst = Math.max(worst, Math.abs(p[j] - last[j])); last = p; }
                ck0("Keine Sprünge: " + k + " " + Math.round(worst * 10) / 10f, worst < 4.5f); } catch (Exception e) { ck0("Keine Sprünge: " + k + " " + e, false); } } }));
            l.add(new Shot(null, 12, fly)); l.add(new Shot(null, 8, go));
            for (String k : w) { l.add(new Shot("flug_f_" + k, 7, () -> { Cosmetics.pick(Cat.CAPE, null); Cosmetics.pick(Cat.BACK, k); ModConfig.get().cosElytra = 1; if (mc.player.getY() < 120) { fly.run(); } go.run(); })); }
            for (String k : new String[]{"kristall", "welle", "karte"}) l.add(new Shot("flug_uf_" + k, 8, () -> { Cosmetics.pick(Cat.BACK, null); Cosmetics.pick(Cat.CAPE, k); ModConfig.get().cosElytra = 2; go.run(); }));
            l.add(new Shot("flug_uf_oben", 8, () -> { mc.player.setPitch(35); go.run(); })); l.add(new Shot("flug_uf_vorne", 8, () -> { mc.player.setPitch(-20); mc.options.setPerspective(Perspective.THIRD_PERSON_FRONT); go.run(); }));
        }
        if (only.contains("halt")) {
            l.add(new Shot(null, 8, () -> { mc.setScreen(null); mc.options.hudHidden = false; mc.player.setPitch(2); mc.player.networkHandler.sendChatCommand("item replace entity @s hotbar.0 with diamond_sword"); mc.player.networkHandler.sendChatCommand("item replace entity @s weapon.offhand with air"); mc.player.getInventory().setSelectedSlot(0); }));
            for (int v = 1; v < 2; v++) { int w = v; for (String k : new String[]{"blut", "katana", "odachi"}) l.add(new Shot("halt_" + (w == 0 ? "alt_" : "neu_") + k, 8, () -> { mc.options.setPerspective(Perspective.FIRST_PERSON); Cosmetics.pick(Cat.WEAPON, k); }));
                l.add(new Shot("halt_" + (w == 0 ? "alt" : "neu") + "_seite", 8, () -> { Cosmetics.pick(Cat.WEAPON, "blut"); mc.setScreen(new CosmeticsScreen(null)); ((CosmeticsScreen) mc.currentScreen).testCat(Cat.WEAPON); ((CosmeticsScreen) mc.currentScreen).testYaw(90); })); l.add(new Shot(null, 2, () -> mc.setScreen(null))); }
        }
        if (only.contains("land")) {
            CosmeticsScreen[] g = new CosmeticsScreen[1]; java.util.function.Consumer<int[]> tap = q -> { var in = new net.minecraft.client.input.MouseInput(0, 0); g[0].mouseClicked(new net.minecraft.client.gui.Click(q[0], q[1], in), false); g[0].mouseReleased(new net.minecraft.client.gui.Click(q[0], q[1], in)); };
            l.add(new Shot("land_menue", 10, () -> { ModConfig.get().cosLand.clear(); mc.setScreen(g[0] = new CosmeticsScreen(null)); g[0].testCat(Cat.CAPE); ck0("Knopf Land", g[0].testBar("LAND", null) != null); tap.accept(g[0].testBar("LAND", null)); }));
            l.add(new Shot("land_suche", 10, () -> { for (char ch : "tü".toCharArray()) g[0].charTyped(new net.minecraft.client.input.CharInput(ch, 0)); tap.accept(g[0].testCountry(0)); ck0("Suche tü -> " + Cosmetics.land(Cat.CAPE), Cosmetics.land(Cat.CAPE).equals("tr") && "land".equals(Cosmetics.pick(Cat.CAPE)));
                ck0("Zuletzt gewähltes gilt auch woanders", Cosmetics.land(Cat.BACK).equals("tr")); Cosmetics.land(Cat.BACK, "de"); ck0("Pro Teil ein eigenes Land", Cosmetics.land(Cat.CAPE).equals("tr") && Cosmetics.land(Cat.BACK).equals("de")); ModConfig.get().cosLand.put("head", "gibtsnicht"); ModConfig.save(); ModConfig.load(); ck0("Gespeichert, Kaputtes weg", Cosmetics.land(Cat.CAPE).equals("tr") && Cosmetics.land(Cat.HEAD).equals("de")); }));
            String[][] n = {{"land_hut", "land_schal", "land_mast", null, "land_kreis", "de"}, {"land_band", "land_schminke", "land_doppel", null, null, "tr"}, {null, "land_schal", "land_banner", null, null, "jp"}, {null, "land_schminke", "land_fluegel", null, null, "de"}, {null, null, "land_fluegel", null, null, "us"}, {null, null, null, "land", null, "br"}, {null, null, null, "land", null, "it"}, {null, null, "land_mast", null, null, "gb"}};
            for (int i = 0; i < n.length; i++) { String[] q = n[i]; for (int v = 0; v < 2; v++) { int w = v, no = i; if (i > 3 && v == 0) continue; l.add(new Shot("land_" + i + (v == 0 ? "_vorne" : "_hinten"), 14, () -> { g[0].testLand(false); mc.setScreen(null); mc.options.hudHidden = true; mc.options.setPerspective(w == 0 ? Perspective.THIRD_PERSON_FRONT : Perspective.THIRD_PERSON_BACK); mc.player.setPitch(w == 0 ? -4 : 10); for (int k = 0; k < 5; k++) { Cosmetics.pick(Cat.values()[k], q[k]); Cosmetics.land(Cat.values()[k], q[5]); } })); } }
            l.add(new Shot("land_hand", 12, () -> { mc.options.setPerspective(Perspective.FIRST_PERSON); mc.options.hudHidden = false; mc.player.networkHandler.sendChatCommand("item replace entity @s weapon.offhand with totem_of_undying"); mc.player.networkHandler.sendChatCommand("item replace entity @s hotbar.0 with diamond_sword"); mc.player.getInventory().setSelectedSlot(0); Cosmetics.pick(Cat.WEAPON, "land_lanze"); Cosmetics.pick(Cat.TOTEM, "land_pokal"); }));
            l.add(new Shot("land_klein", 10, () -> { mc.options.getGuiScale().setValue(4); mc.onResolutionChanged(); mc.setScreen(g[0] = new CosmeticsScreen(null)); g[0].testCat(Cat.BACK); g[0].testLand(true); }));
            l.add(new Shot(null, 4, () -> { g[0].testLand(false); mc.options.getGuiScale().setValue(2); mc.onResolutionChanged(); }));
        }
        if (only.contains("hd")) {
            String[] w = {"seraph", "erzengel", "gefallen", "prime", "eis", "nova", "rabe", "falke", "cyber", "opal", "drachenlord", "daemonfuerst", "leere", "jadedrache"};
            for (String k : w) { l.add(new Shot("hd_" + k, 12, () -> { mc.setScreen(null); mc.options.hudHidden = true; mc.options.setPerspective(Perspective.THIRD_PERSON_BACK); mc.player.setPitch(10); Cosmetics.pick(Cat.BACK, k); })); l.add(new Shot("hdv_" + k, 10, () -> { mc.options.setPerspective(Perspective.THIRD_PERSON_FRONT); mc.player.setPitch(-4); })); }
            for (String k : w) l.add(new Shot("hdf_" + k, 9, () -> { if (!(mc.currentScreen instanceof CosmeticsScreen)) mc.setScreen(new CosmeticsScreen(null)); ((CosmeticsScreen) mc.currentScreen).testCat(Cat.BACK); ((CosmeticsScreen) mc.currentScreen).testYaw(170); dev.pvputils.cos.CosRender.flyView = true; Cosmetics.pick(Cat.BACK, k); }));
            l.add(new Shot(null, 2, () -> { dev.pvputils.cos.CosRender.flyView = false; long t0 = System.nanoTime(); int q = 0; for (int i = 0; i < 200; i++) { var cv = Cosmetics.canvas(Cat.BACK); CosLibrary.get(Cat.BACK, i % 2 == 0 ? "erzengel" : "drachenlord").draw().draw(cv); q += cv.out.size(); } System.out.println("[AUTOTEST] Rechenzeit HD-Flügel: " + (System.nanoTime() - t0) / 200000 + " µs, " + q / 200 + " Flächen"); var far = Cosmetics.canvas(Cat.BACK); far.far = true; CosLibrary.get(Cat.BACK, "erzengel").draw().draw(far); System.out.println("[AUTOTEST] Weit weg: " + far.out.size() + " Flächen"); }));
        }
        if (only.contains("mehr") || only.contains("spur")) {
            Cat[] kc = {Cat.SHOULDER, Cat.ARMOR, Cat.TAIL, Cat.SHOES, Cat.TRAIL, Cat.CAPE};
            String[][] n = {{"papagei", "daemon", "drache", "flammen", "feuer", null}, {"rabe", "ritter", "teufel", "neon", "blueten", null}, {"drache", "drachen", "katze", "pranke", "blitz", null}, {"geist", "kristall", "fuchs", "fluegel", "eis", null}, {"eule", "sode", "skorpion", "hase", "regenbogen", null}, {"katze", "cyber", "mecha", "cyber", "sterne", null}, {"phoenix", "faust", null, "gold", "herzen", null}, {null, "cyber1", null, null, "pfoten", "sterne"}, {null, null, null, null, "seelen", "lava"}, {null, null, null, null, null, "matrix"}, {null, null, null, null, null, "schnee"}, {null, null, null, null, null, "tiefsee"}};
            l.add(new Shot(null, 4, () -> { mc.setScreen(null); mc.options.hudHidden = true; ModConfig.get().cosPick.clear(); }));
            for (int i = 0; i < n.length; i++) { String[] q = n[i]; int no = i;
                l.add(new Shot(null, i < 9 ? 34 : 8, () -> { mc.options.setPerspective(Perspective.THIRD_PERSON_BACK); mc.player.setPitch(16); for (int k = 0; k < 6; k++) Cosmetics.pick(kc[k], q[k]); mc.options.forwardKey.setPressed(no < 9); }));
                l.add(new Shot("mehr_" + (i < 10 ? "0" : "") + i + "_a", 2, () -> {})); if (i < 8) l.add(new Shot("mehr_0" + i + "_b", 8, () -> { mc.options.forwardKey.setPressed(false); mc.options.setPerspective(Perspective.THIRD_PERSON_FRONT); mc.player.setPitch(-2); })); }
            for (String k : new String[]{"feuer", "blueten", "blitz", "eis", "regenbogen", "sterne", "herzen", "seelen", "pfoten"}) {
                l.add(new Shot(null, 24, () -> { Cosmetics.pick(Cat.CAPE, null); Cosmetics.pick(Cat.TRAIL, k); Cosmetics.pick(Cat.ARMOR, null); mc.options.setPerspective(Perspective.THIRD_PERSON_BACK); mc.player.setPitch(38); mc.options.forwardKey.setPressed(true); }));
                l.add(new Shot("spur_" + k, 13, () -> mc.player.setYaw(mc.player.getYaw() + 100)));
            }
            for (Cat k : new Cat[]{Cat.SHOULDER, Cat.ARMOR, Cat.TAIL, Cat.SHOES, Cat.TRAIL, Cat.CAPE}) l.add(new Shot("mehr_m_" + k.name().toLowerCase(), 10, () -> { mc.options.forwardKey.setPressed(false); if (!(mc.currentScreen instanceof CosmeticsScreen)) mc.setScreen(new CosmeticsScreen(null)); for (int j = 0; j < 5; j++) Cosmetics.pick(kc[j], n[0][j]); Cosmetics.pick(Cat.CAPE, null); ((CosmeticsScreen) mc.currentScreen).testCat(k); }));
            l.add(new Shot("mehr_m_klein", 10, () -> { mc.options.getGuiScale().setValue(4); mc.onResolutionChanged(); var c0 = new CosmeticsScreen(null); mc.setScreen(c0); c0.testCat(Cat.SHOES); c0.mouseScrolled(30, 100, 0, -10); }));
            l.add(new Shot(null, 3, () -> { mc.options.getGuiScale().setValue(2); mc.onResolutionChanged(); mc.setScreen(null); }));
        }
        if (only.contains("perf")) l.add(new Shot(null, 4, () -> {
            java.util.Map<String, String> pk = new java.util.HashMap<>(java.util.Map.of("head", "zylinder", "face", "oni", "back", "erzengel", "aura", "runen", "pet", "drache", "shoulder", "papagei", "armor", "ritter", "tail", "drache", "shoes", "flammen", "weapon", "blut")); List<dev.pvputils.cos.Look> ls = new ArrayList<>();
            for (int i = 0; i < 10; i++) ls.add(new dev.pvputils.cos.Look(pk, java.util.Map.of(), java.util.Map.of(), java.util.Map.of(), java.util.Map.of(), java.util.Map.of(), java.util.Map.of(), 0, 1));
            for (int round = 0; round < 2; round++) for (boolean on : new boolean[]{false, true}) {
                dev.pvputils.cos.CosRender.reuse = on; long work = 0, worst = 0, next = System.nanoTime(); int fr = 480; for (int f = 0; f < fr; f++) { while (System.nanoTime() < next) Thread.onSpinWait(); next += 4_166_667L; long t = System.nanoTime(); for (int i = 0; i < 10; i++) dev.pvputils.cos.CosRender.testFrame(ls.get(i), i < 3 ? 36 : i < 7 ? 260 : 900); t = System.nanoTime() - t; work += t; worst = Math.max(worst, t); }
                if (round == 1) System.out.println("[AUTOTEST] 240 FPS, 10 Spieler, " + (on ? "neu" : "alt") + ": " + work / fr / 1000 + " µs pro Bild, Spitze " + worst / 1000 + " µs");
            }
            dev.pvputils.cos.CosRender.reuse = true;
        }));
        if (only.contains("scharf")) SharpTest.add(mc, l);
        if (only.contains("way")) WayTest.add(mc, l);
        if (only.contains("pixel")) PixelFxTest.add(mc, l);
        if (only.contains("bunt")) CosNeuTest.add(mc, l);
        if (only.contains("mess")) PerfTest.add(mc, l);
        if (only.contains("cape")) CapeTest.add(mc, l);
        if (only.contains("sky")) PlayTest.sky(mc, l);
        if (only.contains("play")) PlayTest.rest(mc, l);
        if (only.contains("text")) TextTest.add(mc, l);
        if (only.contains("emote")) {
            l.add(new Shot(null, 4, () -> { ModConfig.get().cosPick.clear(); mc.setScreen(null); mc.options.hudHidden = true;
                float[][] box = {{-4, 24, -4, 8, 8, 8}, {-4, 12, -2, 8, 12, 4}, {-8, 12, -2, 4, 12, 4}, {4, 12, -2, 4, 12, 4}, {-4, 0, -2, 4, 12, 4}, {0, 0, -2, 4, 12, 4}}, joint = {{0, 24}, {0, 24}, {-5, 22}, {5, 22}, {-2, 12}, {2, 12}}; int bad = 0;
                for (var e : dev.pvputils.emote.Emotes.ALL.values()) { float lo = 99, up = -99; double jump = 0; org.joml.Vector3f[] last = null; float end = e.time() > 0 ? e.time() : 9;
                    for (float t = 0; t < end; t += 1 / 60f) { var f = dev.pvputils.emote.Emotes.frame(e, t); var q = f.parts(); float min = 99; org.joml.Vector3f[] now = new org.joml.Vector3f[48];
                        var root = new org.joml.Matrix4f().translate(f.x, f.y + f.pivot, f.z).rotateZ((float) Math.toRadians(-f.roll)).rotateY((float) Math.toRadians(f.yaw)).rotateX((float) Math.toRadians(f.pitch)).translate(0, -f.pivot, 0);
                        for (int k = 0; k < 6; k++) { var m = new org.joml.Matrix4f(root).translate(q[k][0], q[k][1], q[k][2]).rotateZ(q[k][5]).rotateY(q[k][4]).rotateX(q[k][3]).translate(-joint[k][0], -joint[k][1], 0); for (int c1 = 0; c1 < 8; c1++) { var v = m.transformPosition(new org.joml.Vector3f(box[k][0] + (c1 & 1) * box[k][3], box[k][1] + (c1 >> 1 & 1) * box[k][4], box[k][2] + (c1 >> 2) * box[k][5])); min = Math.min(min, v.y); now[k * 8 + c1] = v; } }
                        if (last != null) for (int i = 0; i < 48; i++) jump = Math.max(jump, now[i].distance(last[i])); last = now; lo = Math.min(lo, min); up = Math.max(up, min); }
                    boolean fly = java.util.Set.of("siuu", "salto", "vorsalto", "jubeln", "hase", "fliegen", "meditieren", "rad", "cancan", "macarena", "hampelmann").contains(e.key()), ok = lo > -2.6 && (fly || up < 3.2) && jump < 9 && Float.isFinite(lo); if (!ok) { bad++; System.out.printf("[AUTOTEST] Emote %s: tief %.1f, hoch %.1f, Ruck %.1f%n", e.key(), lo, up, jump); } }
                ck0("Emotes am Boden, ohne Ruck (" + dev.pvputils.emote.Emotes.ALL.size() + " Stück, " + bad + " auffällig)", bad == 0); }));
            EmoteTest.add(mc, l);
        }
        if (only.contains("pro")) {
            String[][] n = {{"kasa", "mempo", "daisho", null, null, "lung"}, {"kapuze", "augen", "schwebe", null, "drachen", "katze"}, {"schattenkrone", "led", "greifer", null, "hoelle", "wolf"}, {"schwerthalo", null, "ring", null, "ki", null}, {"katzen", null, "weiss", null, null, "katze"}, {"flammen", "hannya", "ender", null, null, null},
                    {null, null, "schweife", null, null, "fuchs"}, {null, null, "titan", null, null, null}, {null, null, "odachi", null, null, null}, {null, null, "trio", null, null, null}, {null, null, "schwarz", null, null, null}, {null, null, "gold", null, null, null}, {null, null, "fledermaus", null, null, null}, {null, null, null, "drachen", null, null}, {null, null, null, "oni", null, null}, {null, null, null, "klingen", null, null}, {null, null, null, "torii", null, null}, {null, null, null, "schaedel", null, null}};
            for (int i = 0; i < n.length; i++) { String[] q = n[i]; for (int v = 0; v < 2; v++) { int w = v; if (i > 6 && v == 0) continue; l.add(new Shot("cos_p_" + (i < 10 ? "0" : "") + i + (v == 0 ? "_vorne" : "_hinten"), 14, () -> { mc.setScreen(null); mc.options.hudHidden = true; mc.options.setPerspective(w == 0 ? Perspective.THIRD_PERSON_FRONT : Perspective.THIRD_PERSON_BACK); mc.player.setPitch(w == 0 ? -4 : 10); for (int k = 0; k < 6; k++) Cosmetics.pick(Cat.values()[k], q[k]); })); } }
        }
        if (only.contains("neu")) {
            String[][] n = {{"ritterhelm", null, "schild", null, "klingen", "pinguin"}, {"eiskrone", null, "eisdrache", null, "blitz", "axolotl"}, {"diadem", null, "schmetterling", null, "falter", "axolotl"}, {"pirat", "schaedel", "seelen", null, "seelen", "phoenix"}, {"pilot", null, "adler", null, null, "phoenix"},
                    {"pharao", null, "pfau", null, "galaxie", null}, {"cowboy", null, "gitarre", null, null, "pinguin"}, {null, "gasmaske", "hologramm", null, null, "drohne"}, {null, "ninja", "schriftrolle", null, null, "fuchs"}, {null, null, "koecher", null, null, null}, {"diadem", null, "rosen", null, null, null},
                    {null, null, null, "diamant", null, null}, {null, null, null, "kristall", null, null}, {null, null, null, "wolf", null, null}, {null, null, null, "koi", null, null}, {null, null, null, "karte", null, null}};
            for (int i = 0; i < n.length; i++) { String[] q = n[i]; for (int v = 0; v < 2; v++) { int w = v; if (i > 10 && v == 0) continue; l.add(new Shot("cos_n_" + (i < 10 ? "0" : "") + i + (v == 0 ? "_vorne" : "_hinten"), 14, () -> { mc.setScreen(null); mc.options.hudHidden = true; mc.options.setPerspective(w == 0 ? Perspective.THIRD_PERSON_FRONT : Perspective.THIRD_PERSON_BACK); mc.player.setPitch(w == 0 ? -4 : 10); for (int k = 0; k < 6; k++) Cosmetics.pick(Cat.values()[k], q[k]); })); } }
        }
        if (only.contains("platz")) {
            java.util.function.BiConsumer<String, Boolean> ck = (t, ok) -> System.out.println("[AUTOTEST] " + t + ": " + (ok ? "OK" : "FEHLER")); CosmeticsScreen[] g = new CosmeticsScreen[1]; ModConfig[] cf = {null};
            java.util.function.BiConsumer<Double, double[]> pull = (b, q) -> { var in = new net.minecraft.client.input.MouseInput(b.intValue(), 0); g[0].mouseClicked(new net.minecraft.client.gui.Click(q[0], q[1], in), false); g[0].mouseDragged(new net.minecraft.client.gui.Click(q[0] + q[2], q[1] + q[3], in), q[2], q[3]); g[0].mouseReleased(new net.minecraft.client.gui.Click(q[0] + q[2], q[1] + q[3], in)); };
            java.util.function.Consumer<int[]> tap = q -> pull.accept(0., new double[]{q[0], q[1], 0, 0});
            l.add(new Shot("platz_kopf", 14, () -> {
                ModConfig.get().cosPlace.clear(); Cosmetics.pick(Cat.HEAD, "krone"); Cosmetics.pick(Cat.BACK, "katana"); g[0] = new CosmeticsScreen(null); mc.setScreen(g[0]); g[0].testCat(Cat.HEAD);
                tap.accept(g[0].testBar("PLACE", null)); int[] r = g[0].testRow(1); tap.accept(new int[]{r[0] + r[2] / 2 - 6, r[1]}); ck.accept("Plus = ein kleiner Schritt", Cosmetics.place(Cat.HEAD, 1) == 1); tap.accept(new int[]{r[0] - r[2] / 2 + 6, r[1]}); ck.accept("Minus, wieder 0 = nichts gespeichert", ModConfig.get().cosPlace.isEmpty());
                pull.accept(0., new double[]{r[3], r[4], 20, -12}); int[] p = Cosmetics.me().place(Cat.HEAD); ck.accept("In der Vorschau ziehen " + java.util.Arrays.toString(p), p != null && p[0] < 0 && p[1] > 0 && p[2] == 0);
                r = g[0].testRow(5); tap.accept(new int[]{r[0] + r[2] / 5, r[1]}); ck.accept("Kippen " + Cosmetics.place(Cat.HEAD, 5), Cosmetics.place(Cat.HEAD, 5) > 20 && Cosmetics.place(Cat.HEAD, 5) % 5 == 0);
                Cosmetics.pick(Cat.HEAD, "zylinder"); ck.accept("Anderer Hut hat eigene Lage", !Cosmetics.placed(Cat.HEAD)); Cosmetics.pick(Cat.HEAD, "krone"); ck.accept("Lage bleibt pro Teil", Cosmetics.placed(Cat.HEAD));
                Cosmetics.place(Cat.HEAD, 0, 9999); ck.accept("Höchstens 1 Block", Cosmetics.place(Cat.HEAD, 0) == 64); Cosmetics.place(Cat.HEAD, 0, 6); Cosmetics.place(Cat.HEAD, 1, 4);
                ModConfig.get().cosPlace.put("head_gibtsnicht", new int[]{1, 0, 0, 0, 0, 0}); ModConfig.get().cosPlace.put("back_engel", new int[]{1}); ModConfig.save(); ModConfig.load(); int[] z = Cosmetics.me().place(Cat.HEAD); ck.accept("Gespeichert und geladen, Kaputtes weg", ModConfig.get().cosPlace.size() == 1 && z != null && z[0] == 6 && z[1] == 4 && z[5] > 20);
            }));
            l.add(new Shot("platz_ruecken", 14, () -> { g[0].testCat(Cat.BACK); g[0].testPlace(true); Cosmetics.place(Cat.BACK, 0, -10); Cosmetics.place(Cat.BACK, 1, -12); Cosmetics.place(Cat.BACK, 5, 60); }));
            l.add(new Shot("platz_zurueck", 14, () -> { ck.accept("Zurücksetzen-Knopf da", g[0].testBar("RESET", null) != null); tap.accept(g[0].testBar("RESET", null)); ck.accept("Zurücksetzen", !Cosmetics.placed(Cat.BACK) && g[0].testBar("RESET", null) == null); }));
            for (int i = 0; i < 8; i++) l.add(new Shot("platz_blitz" + i, 3, () -> { g[0].testPlace(false); g[0].testCat(Cat.AURA); Cosmetics.pick(Cat.AURA, "blitz"); }));
            l.add(new Shot(null, 2, () -> Cosmetics.pick(Cat.AURA, null)));
            l.add(new Shot("platz_waffe", 14, () -> { Cosmetics.pick(Cat.WEAPON, "amethyst"); g[0].testCat(Cat.WEAPON); g[0].testPlace(true); }));
            l.add(new Shot("platz_klein", 14, () -> { mc.options.getGuiScale().setValue(4); mc.onResolutionChanged(); g[0] = new CosmeticsScreen(null); mc.setScreen(g[0]); g[0].testCat(Cat.HEAD); g[0].testPlace(true); }));
            l.add(new Shot("platz_welt_hinten", 20, () -> { mc.options.getGuiScale().setValue(2); mc.onResolutionChanged(); mc.setScreen(null); mc.options.hudHidden = true; Cosmetics.pick(Cat.WEAPON, null); Cosmetics.pick(Cat.CAPE, "diamant"); Cosmetics.place(Cat.BACK, 1, -12); Cosmetics.place(Cat.BACK, 5, 60); Cosmetics.pick(Cat.PET, "pinguin"); Cosmetics.pick(Cat.AURA, "falter"); mc.options.setPerspective(Perspective.THIRD_PERSON_BACK); mc.player.setPitch(10); }));
            l.add(new Shot("platz_welt_umhang", 30, () -> { Cosmetics.pick(Cat.BACK, null); Cosmetics.size(Cat.CAPE, 130); Cosmetics.place(Cat.CAPE, 5, 25); Cosmetics.place(Cat.CAPE, 0, 16); Cosmetics.place(Cat.PET, 0, -32); Cosmetics.place(Cat.PET, 1, 16); Cosmetics.place(Cat.AURA, 1, 40); }));
            l.add(new Shot(null, 4, () -> { mc.player.networkHandler.sendChatCommand("item replace entity @s weapon.offhand with totem_of_undying"); mc.player.getInventory().setStack(0, new ItemStack(Items.DIAMOND_SWORD)); mc.player.networkHandler.sendChatCommand("item replace entity @s hotbar.0 with diamond_sword"); mc.options.hudHidden = false; Cosmetics.size(Cat.CAPE, 100); mc.options.setPerspective(Perspective.FIRST_PERSON); mc.player.setPitch(4); Cosmetics.pick(Cat.WEAPON, "amethyst"); Cosmetics.pick(Cat.TOTEM, "diamant"); Cosmetics.pick(Cat.PET, null); Cosmetics.pick(Cat.AURA, null); }));
            for (String w : new String[]{"sense", "inferno"}) l.add(new Shot("platz_hand_" + w, 12, () -> { Cosmetics.pick(Cat.WEAPON, w); Cosmetics.pick(Cat.TOTEM, w.equals("sense") ? "schaedel" : "diamant"); })); l.add(new Shot(null, 2, () -> Cosmetics.pick(Cat.WEAPON, "amethyst")));
            l.add(new Shot("platz_hand_vorher", 12, () -> {})); l.add(new Shot("platz_hand_nachher", 12, () -> { Cosmetics.place(Cat.WEAPON, 1, -14); Cosmetics.place(Cat.WEAPON, 5, 30); Cosmetics.place(Cat.TOTEM, 1, 12); Cosmetics.place(Cat.TOTEM, 5, 35); }));
        }
        if (only.contains("spinne")) {
            for (int v = 0; v < 4; v++) { int w = v; l.add(new Shot("spinne_" + v, 14, () -> { mc.setScreen(null); mc.options.hudHidden = true; Cosmetics.pick(Cat.BACK, "spinne"); Cosmetics.pick(Cat.HEAD, "zylinder"); mc.options.setPerspective(w == 2 ? Perspective.THIRD_PERSON_FRONT : Perspective.THIRD_PERSON_BACK); mc.player.setPitch(w == 2 ? -4 : 12); mc.options.forwardKey.setPressed(w == 1); if (w == 3) mc.player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE)); })); }
            l.add(new Shot("spinne_karte", 12, () -> { mc.player.equipStack(EquipmentSlot.CHEST, ItemStack.EMPTY); mc.setScreen(new CosmeticsScreen(null)); ((CosmeticsScreen) mc.currentScreen).testCat(Cat.BACK); ((CosmeticsScreen) mc.currentScreen).testScroll(120); }));
            for (int gs = 2; gs <= 4; gs++) { int q = gs; l.add(new Shot("nav_" + gs, 14, () -> { mc.options.getGuiScale().setValue(q); mc.onResolutionChanged(); var m = new dev.pvputils.screen.MainMenuScreen(null); mc.setScreen(m); m.testSelectTab(7); })); }
        }
        if (only.contains("hand")) {
            l.add(new Shot(null, 6, () -> { mc.setScreen(null); mc.options.hudHidden = false; mc.options.forwardKey.setPressed(false); mc.options.setPerspective(Perspective.FIRST_PERSON); mc.player.setPitch(6); ModConfig.get().cosPick.clear(); mc.player.networkHandler.sendChatCommand("item replace entity @s weapon.offhand with totem_of_undying"); mc.player.networkHandler.sendChatCommand("item replace entity @s hotbar.0 with diamond_sword"); mc.player.networkHandler.sendChatCommand("item replace entity @s hotbar.1 with totem_of_undying"); mc.player.networkHandler.sendChatCommand("item replace entity @s hotbar.2 with air"); mc.player.getInventory().setSelectedSlot(0); }));
            List<CosLibrary.Def> w = CosLibrary.of(Cat.WEAPON), t = CosLibrary.of(Cat.TOTEM), s = CosLibrary.of(Cat.SKIN), p = CosLibrary.of(Cat.PET);
            l.add(new Shot("cos_h_ohne", 10, () -> {}));
            for (int i = 0; i < w.size(); i++) { int n = i; l.add(new Shot("cos_h_" + (i < 10 ? "0" : "") + i, 6, () -> { Cosmetics.pick(Cat.WEAPON, w.get(n).key()); Cosmetics.pick(Cat.TOTEM, t.get(n % t.size()).key()); Cosmetics.pick(Cat.PET, p.get(n % p.size()).key()); })); }
            l.add(new Shot("cos_h_dritte", 10, () -> { mc.options.setPerspective(Perspective.THIRD_PERSON_FRONT); mc.player.setPitch(-4); Cosmetics.pick(Cat.PET, null); Cosmetics.pick(Cat.WEAPON, "energie"); Cosmetics.pick(Cat.TOTEM, "kumpel"); }));
            l.add(new Shot("cos_h_dritte2", 10, () -> { Cosmetics.pick(Cat.WEAPON, "drache"); Cosmetics.pick(Cat.TOTEM, "ei"); }));
            l.add(new Shot(null, 6, () -> { mc.options.setPerspective(Perspective.FIRST_PERSON); mc.player.getInventory().setSelectedSlot(2); mc.player.networkHandler.sendPacket(new net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket(2)); }));
            for (int i = 0; i < s.size(); i++) { int n = i; l.add(new Shot("cos_s_" + s.get(i).key(), 3, () -> Cosmetics.pick(Cat.SKIN, s.get(n).key()))); }
            l.add(new Shot("cos_h_pop", 9, () -> { Cosmetics.pick(Cat.TOTEM, "kumpel"); Cosmetics.pick(Cat.SKIN, null); mc.gameRenderer.showFloatingItem(new ItemStack(Items.TOTEM_OF_UNDYING)); }));
        }
        return l;
    }
}
