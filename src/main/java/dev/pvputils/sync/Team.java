package dev.pvputils.sync;

import dev.pvputils.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.toast.SystemToast;
import net.minecraft.text.Text;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Locale;

/** Team-Modus: zusätzliche Einstellungen, die nur mit dem Code sichtbar werden (Code im Menü in die Suche tippen). */
public final class Team {
    private Team() {}
    private static final String HASH = "d326e3573ddf09c25c82d1ae4c59ed616a9305eb2f8ff56e82c5682f56f7c7c2";
    private static String checked; private static boolean ok;

    private static String norm(String s) { return s == null ? "" : s.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", ""); }
    private static boolean fits(String code) {
        String n = norm(code); if (n.length() != 12) return false;
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(("pvputils-team:" + n).getBytes(StandardCharsets.UTF_8))).equals(System.getProperty("pvputils.teamHash", HASH)); } catch (Exception e) { return false; }
    }

    public static boolean on() {
        String k = ModConfig.get().teamKey;
        if (k == null || k.isEmpty()) return false;
        if (!k.equals(checked)) { ok = fits(k); checked = k; }
        return ok;
    }
    /** Eingabe aus der Suche prüfen; true = war der Code. */
    public static boolean enter(String text) {
        if (!fits(text)) return false;
        ModConfig.get().teamKey = norm(text); ModConfig.save(); toast("Team-Modus an", "Mehr Einstellungen bei Totem-Pops");
        return true;
    }
    public static void off() { ModConfig.get().teamKey = ""; ModConfig.save(); toast("Team-Modus aus", ""); }
    private static void toast(String a, String b) { MinecraftClient mc = MinecraftClient.getInstance(); SystemToast.add(mc.getToastManager(), SystemToast.Type.PERIODIC_NOTIFICATION, Text.literal(a), Text.literal(b)); }
}
