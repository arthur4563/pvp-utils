package dev.pvputils.play;

import dev.pvputils.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Durability Guard: stoppt ein Werkzeug, bevor es kaputtgeht. */
public final class DuraGuard {
    private DuraGuard() {}
    private static long told;

    public static int left(ItemStack s) { return s.getMaxDamage() - s.getDamage(); }

    /** Ist dieses Item zu weit abgenutzt? */
    public static boolean low(ItemStack s) {
        ModConfig c = ModConfig.get();
        if (!c.duraEnabled || s.isEmpty() || !s.isDamageable()) return false;
        if (c.duraPlain && !s.hasEnchantments()) return false;
        if (listed(s, c.duraItems) != c.duraOnly) return false;
        int left = left(s); boolean pct = left * 100L <= (long) c.duraPercent * s.getMaxDamage(), pts = left <= c.duraPoints;
        return c.duraType == 0 ? pct : c.duraType == 1 ? pts : pct || pts;
    }
    private static boolean listed(ItemStack s, String list) {
        if (list.isBlank()) return false; String id = Registries.ITEM.getId(s.getItem()).toString(), kurz = id.substring(id.indexOf(':') + 1);
        for (String e : list.toLowerCase(java.util.Locale.ROOT).split("[,;\\s]+")) {
            if (e.isEmpty()) continue; String r = java.util.regex.Pattern.quote(e).replace("*", "\\E.*\\Q");
            if (id.matches(r) || kurz.matches(r)) return true;
        }
        return false;
    }

    public enum What { MINE, ATTACK, USE }
    /** true = nicht benutzen (mit Hinweis) */
    public static boolean stop(ItemStack s, What w) {
        ModConfig c = ModConfig.get(); if (w == What.ATTACK && !c.duraAttack || w == What.USE && !c.duraUse || !low(s)) return false;
        long now = System.currentTimeMillis(); MinecraftClient mc = MinecraftClient.getInstance();
        if (now - told > 1200) {
            told = now;
            if (c.duraMessage && mc.player != null) mc.player.sendMessage(Text.literal("Durability Guard: ").formatted(Formatting.GOLD).append(s.getName().copy().formatted(Formatting.WHITE)).append(Text.literal(" hat nur noch " + left(s) + " Haltbarkeit").formatted(Formatting.RED)), true);
            if (c.duraSound) mc.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), .8f, .6f));
        }
        return true;
    }
    public static void toggle(MinecraftClient mc) {
        ModConfig c = ModConfig.get(); c.duraEnabled = !c.duraEnabled; ModConfig.save();
        if (mc.player != null) mc.player.sendMessage(Text.literal("Durability Guard " + (c.duraEnabled ? "an" : "aus")).formatted(c.duraEnabled ? Formatting.GREEN : Formatting.GRAY), true);
    }
    /** Item aus der Hand auf die Liste setzen oder wieder herunternehmen. */
    public static String flip(ItemStack s) {
        if (s.isEmpty()) return "Nimm zuerst ein Item in die Hand"; ModConfig c = ModConfig.get(); String id = Registries.ITEM.getId(s.getItem()).toString(); id = id.startsWith("minecraft:") ? id.substring(10) : id;
        java.util.List<String> l = new java.util.ArrayList<>(java.util.List.of(c.duraItems.isBlank() ? new String[0] : c.duraItems.trim().split("[,;\\s]+"))); boolean gone = l.remove(id); if (!gone) l.add(id);
        c.duraItems = String.join(", ", l); return gone ? id + " entfernt" : id + " eingetragen";
    }
}
