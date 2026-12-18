package dev.pvputils.round;

import dev.pvputils.config.ModConfig;
import dev.pvputils.egap.EGapTracker;
import dev.pvputils.effects.EnemyEffects;
import dev.pvputils.hud.PvpHud;
import dev.pvputils.totem.TotemPopTracker;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientWorldEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.Locale;

/**
 * Runden-Reset: leert Pop-Zähler und E-Gaps, wenn ein neues Duel anfängt.
 * Erkennung: Weltwechsel, großer Teleport (Arena), eigener Tod oder ein Wort im Chat.
 */
public final class RoundReset {
    private RoundReset() {}

    private static double lx, ly, lz;
    private static boolean hasPos, wasDead;
    private static long lastResetMs;

    public static void register() {
        ClientWorldEvents.AFTER_CLIENT_WORLD_CHANGE.register((client, world) -> {
            hasPos = false;
            ModConfig c = ModConfig.get();
            if (c.roundReset && c.roundOnWorld) reset("Weltwechsel");
        });
    }

    public static void tick(MinecraftClient mc) {
        ModConfig c = ModConfig.get();
        if (mc.player == null || mc.world == null) { hasPos = false; return; }
        double x = mc.player.getX(), y = mc.player.getY(), z = mc.player.getZ();
        if (hasPos && c.roundReset && c.roundOnTeleport) {
            double dx = x - lx, dy = y - ly, dz = z - lz;
            if (dx * dx + dy * dy + dz * dz > (double) c.roundTeleportDist * c.roundTeleportDist) reset("Teleport");
        }
        lx = x; ly = y; lz = z; hasPos = true;
        boolean dead = mc.player.isDead() || mc.player.getHealth() <= 0;
        if (dead && !wasDead && c.roundReset && c.roundOnDeath) reset("Tod");
        wasDead = dead;
    }

    /** Jede Chat-Zeile: enthält sie ein eingestelltes Wort, startet eine neue Runde. */
    public static void onChat(Text message) {
        ModConfig c = ModConfig.get();
        if (!c.roundReset || c.roundWords == null || c.roundWords.isBlank() || message == null) return;
        String s = message.getString();
        if (s.startsWith("[PvP Utils]")) return; // eigene Meldungen nie
        String low = s.toLowerCase(Locale.ROOT);
        for (String w : c.roundWords.split(",")) {
            String t = w.trim().toLowerCase(Locale.ROOT);
            if (t.length() >= 3 && low.contains(t)) { reset("Chat: " + w.trim()); return; }
        }
    }

    /** Zähler leeren (höchstens alle 2 Sekunden automatisch). */
    public static void reset(String reason) {
        long now = System.currentTimeMillis();
        if (now - lastResetMs < 2000 && !reason.equals("Taste") && !reason.equals("Menü")) return;
        lastResetMs = now;
        ModConfig c = ModConfig.get();
        if (c.roundPops) { TotemPopTracker.clear(); PvpHud.popStickyW = 0; }
        if (c.roundEgaps) EGapTracker.clear();
        EnemyEffects.stickyW = 0;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (c.roundMessage && mc.player != null) {
            mc.player.sendMessage(Text.literal("Neue Runde – Zähler zurückgesetzt").formatted(Formatting.AQUA)
                    .append(Text.literal(" (" + reason + ")").formatted(Formatting.GRAY)), true);
        }
    }

    public static long lastResetMs() { return lastResetMs; }
}
