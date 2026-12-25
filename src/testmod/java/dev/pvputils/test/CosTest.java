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
                click.accept(g[0].testCard(2)); ck.accept("Karte anklicken", "heiligenschein".equals(Cosmetics.pick(Cat.HEAD)));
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
                for (Cat k : Cat.values()) for (var d : CosLibrary.of(k)) { var cv = Cosmetics.canvas(k); d.draw().draw(cv); if (k != Cat.SKIN && cv.out.isEmpty()) ck.accept("Leer " + k + " " + d.key(), false); }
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
