package dev.pvputils.text;

import dev.pvputils.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;

import java.util.HashSet;
import java.util.Set;

/** Auto-Text: eine Taste drücken = eine Nachricht oder einen Befehl senden. */
public final class AutoText {
    private AutoText() {}
    private static final Set<String> DOWN = new HashSet<>();
    private static long last;
    /** Kurze Pause zwischen zwei Texten, damit der Server das nicht für Spam hält */
    private static final long PAUSE = 400;

    /** Vom Mixin: Taste oder Maustaste gedrückt oder losgelassen. Gedrückt halten zählt nur einmal. */
    public static void key(InputUtil.Key k, boolean down) {
        String n = k.getTranslationKey();
        if (!down) { DOWN.remove(n); return; }
        if (!DOWN.add(n)) return;
        MinecraftClient mc = MinecraftClient.getInstance(); ModConfig c = ModConfig.get();
        if (!c.autoTextEnabled || mc.player == null || mc.currentScreen != null) return;
        for (ModConfig.KeyText t : c.autoTexts) if (t.key.equals(n) && !t.text.isBlank()) { fire(mc, t.text.strip(), c.autoTextMode); return; }
    }

    private static void fire(MinecraftClient mc, String text, int mode) {
        long now = System.currentTimeMillis(); if (now - last < PAUSE) return; last = now;
        // erst nach der Tasten-Verarbeitung, sonst landet der Buchstabe der Taste mit im Chat
        if (mode == 1) mc.send(() -> { if (mc.currentScreen == null) mc.setScreen(new ChatScreen(text, false)); });
        else if (text.startsWith("/")) { if (text.length() > 1) mc.player.networkHandler.sendChatCommand(text.substring(1)); }
        else mc.player.networkHandler.sendChatMessage(text);
    }

    /** Name zum Speichern: Tastatur-Nummer oder Maustaste (0 links, 1 rechts, 2 Mitte, 3 und mehr = Seitentasten) */
    public static String keyName(int code) { return InputUtil.Type.KEYSYM.createFromCode(code).getTranslationKey(); }
    public static String mouseName(int button) { return InputUtil.Type.MOUSE.createFromCode(button).getTranslationKey(); }
    /** So heißt die Taste im Menü. */
    public static String show(String key) { try { return InputUtil.fromTranslationKey(key).getLocalizedText().getString(); } catch (Exception e) { return "?"; } }
    /** Ist die Taste schon mit etwas anderem belegt? */
    public static boolean taken(String key) {
        if (key.isEmpty()) return false; int n = 0;
        for (ModConfig.KeyText t : ModConfig.get().autoTexts) if (t.key.equals(key)) n++;
        if (n > 1) return true;
        for (KeyBinding b : MinecraftClient.getInstance().options.allKeys) if (!b.isUnbound() && !b.getId().startsWith("key.debug") && b.getBoundKeyTranslationKey().equals(key)) return true;
        return false;
    }
}
