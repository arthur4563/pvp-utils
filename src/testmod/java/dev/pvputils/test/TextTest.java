package dev.pvputils.test;

import dev.pvputils.config.ModConfig;
import dev.pvputils.screen.MainMenuScreen;
import dev.pvputils.screen.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.util.InputUtil;

import java.util.List;

/** Auto-Text und Egap-Färber. */
final class TextTest {
    private static void ck(String n, boolean ok) { System.out.println("[AUTOTEST] " + n + ": " + (ok ? "OK" : "FEHLER")); }
    private static void press(String key) { InputUtil.Key k = InputUtil.fromTranslationKey(key); KeyBinding.setKeyPressed(k, true); KeyBinding.setKeyPressed(k, true); }
    private static void up(String key) { KeyBinding.setKeyPressed(InputUtil.fromTranslationKey(key), false); }
    static void add(MinecraftClient mc, List<CosTest.Shot> l) {
        l.add(new CosTest.Shot(null, 4, () -> { mc.setScreen(null); ModConfig.get().fillKeyTexts();
            Setting.KeyText s = new Setting.KeyText(1, ModConfig.get().autoTexts.get(0)); ck("Tasten-Feld anklicken", s.click(390, 10, 0, 0, 400)); s.key(71, false); ck("Taste G gespeichert [" + ModConfig.get().autoTexts.get(0).key + "]", ModConfig.get().autoTexts.get(0).key.equals("key.keyboard.g"));
            s.click(390, 10, 0, 0, 400); s.key(256, false); ck("Escape löscht die Taste", ModConfig.get().autoTexts.get(0).key.isEmpty());
            s.click(390, 10, 0, 0, 400); ck("Seitentaste der Maus", s.mouse(4) && ModConfig.get().autoTexts.get(0).key.equals("key.mouse.5"));
            s.click(50, 10, 0, 0, 400); for (char ch : "gg".toCharArray()) s.chr("" + ch); ck("Text getippt", ModConfig.get().autoTexts.get(0).text.equals("gg") && !s.key(256, false));
            ModConfig.get().autoTexts.get(1).key = "key.keyboard.g"; ModConfig.get().autoTexts.get(1).text = "/xp add @s 7 levels"; ModConfig.get().autoTexts.get(2).key = "key.keyboard.h"; ModConfig.get().autoTexts.get(2).text = "Hallo Test"; ModConfig.get().autoTexts.get(3).key = "key.keyboard.e"; ModConfig.get().autoTexts.get(3).text = "/spawn"; ModConfig.save(); }));
        double[] y = {0};
        l.add(new CosTest.Shot(null, 12, () -> { y[0] = mc.player.experienceLevel; press("key.keyboard.g"); }));
        l.add(new CosTest.Shot(null, 10, () -> { up("key.keyboard.g"); ck("Befehl ausgeführt, nur einmal beim Halten (" + (mc.player.experienceLevel - y[0]) + ")", mc.player.experienceLevel - y[0] == 7); press("key.mouse.5"); up("key.mouse.5"); }));
        l.add(new CosTest.Shot("text_gg", 10, () -> {}));
        l.add(new CosTest.Shot(null, 10, () -> { ModConfig.get().autoTextMode = 1; press("key.keyboard.h"); up("key.keyboard.h"); }));
        l.add(new CosTest.Shot("text_chat", 10, () -> ck("Chat öffnet sich", mc.currentScreen instanceof ChatScreen)));
        l.add(new CosTest.Shot(null, 10, () -> { double h = mc.player.getY(); press("key.keyboard.g"); up("key.keyboard.g"); ck("Im Chat passiert nichts", mc.currentScreen instanceof ChatScreen); mc.setScreen(null); ModConfig.get().autoTextMode = 0; ModConfig.get().autoTextEnabled = false; press("key.keyboard.h"); up("key.keyboard.h"); ModConfig.get().autoTextEnabled = true; }));
        for (int st = 0; st < 3; st++) { int q = st; l.add(new CosTest.Shot("text_menue_" + st, 14, () -> { ModConfig.get().menuStyle = q; MainMenuScreen m = new MainMenuScreen(null); mc.setScreen(m); m.testSelectTab(8); })); }
        l.add(new CosTest.Shot("text_menue_klein", 14, () -> { ModConfig.get().menuStyle = 1; mc.options.getGuiScale().setValue(4); mc.onResolutionChanged(); MainMenuScreen m = new MainMenuScreen(null); mc.setScreen(m); m.testSelectTab(8); }));
        l.add(new CosTest.Shot(null, 6, () -> { mc.options.getGuiScale().setValue(2); mc.onResolutionChanged(); mc.setScreen(null); mc.options.hudHidden = false; mc.options.setPerspective(Perspective.FIRST_PERSON); mc.player.setPitch(20); var n = mc.player.networkHandler;
            n.sendChatCommand("item replace entity @s hotbar.0 with enchanted_golden_apple 32"); n.sendChatCommand("item replace entity @s hotbar.1 with golden_apple 12"); n.sendChatCommand("item replace entity @s weapon.offhand with golden_apple"); n.sendChatCommand("item replace entity @s hotbar.3 with apple"); n.sendChatCommand("summon item ^-1 ^ ^3 {Item:{id:\"enchanted_golden_apple\",count:1},PickupDelay:999}"); n.sendChatCommand("summon item ^1 ^ ^3 {Item:{id:\"golden_apple\",count:1},PickupDelay:999}"); mc.player.getInventory().setSelectedSlot(0); }));
        l.add(new CosTest.Shot("egap_an", 24, () -> { ModConfig.get().egapEnabled = true; ModConfig.get().egapNormal = false; }));
        l.add(new CosTest.Shot("egap_beide", 10, () -> { ModConfig.get().egapNormal = true; ModConfig.get().egapNormalColor = 0xFF22D3EE; }));
        l.add(new CosTest.Shot("egap_inventar", 10, () -> { ModConfig.get().egapColor = 0xFFFF3B4E; mc.setScreen(new InventoryScreen(mc.player)); }));
        l.add(new CosTest.Shot("egap_aus", 10, () -> { ModConfig.get().egapEnabled = false; }));
        l.add(new CosTest.Shot("egap_menue", 14, () -> { ModConfig.get().egapEnabled = true; ModConfig.get().egapColor = 0xFFB14CFF; MainMenuScreen m = new MainMenuScreen(null); mc.setScreen(m); m.testSelectTab(0); m.testSelectSub(1); }));
        l.add(new CosTest.Shot("egap_blast", 10, () -> { ((MainMenuScreen) mc.currentScreen).testSelectSub(0); }));
    }
}
