package dev.pvputils.lock;

import dev.pvputils.config.ModConfig;
import dev.pvputils.ui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * Item Lock: gesperrte Item-Typen können nicht gedroppt werden
 * (Q, Strg+Q, aus dem Inventar werfen). Im Inventar verschieben geht weiter.
 */
public final class ItemLock {
    private static long lastBlockMsg;

    private ItemLock() {}

    /** Schlüssel des Items (Tränke mit Sorte). */
    public static String id(ItemStack stack) { return dev.pvputils.util.ItemKeys.key(stack); }

    public static boolean isLocked(ItemStack stack) {
        ModConfig c = ModConfig.get();
        if (!c.lockEnabled || stack == null || stack.isEmpty()) return false;
        for (String e : c.lockedItems) if (dev.pvputils.util.ItemKeys.matches(e, stack)) return true;
        return false;
    }

    /** Sperrt/entsperrt den Typ dieses Items. */
    public static void toggle(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            actionbar(Text.literal("Nimm ein Item in die Hand, um es zu sperren").formatted(Formatting.GRAY));
            return;
        }
        ModConfig c = ModConfig.get();
        String id = id(stack);
        boolean nowLocked;
        if (c.lockedItems.contains(id)) { c.lockedItems.remove(id); nowLocked = false; }
        else { c.lockedItems.add(id); nowLocked = true; }
        ModConfig.save();
        actionbar(Text.empty()
                .append(stack.getItem().getName().copy().formatted(Formatting.WHITE))
                .append(Text.literal(nowLocked ? " gesperrt" : " entsperrt").formatted(nowLocked ? Formatting.GREEN : Formatting.RED)));
    }

    /** Wird aufgerufen, wenn ein Drop verhindert wurde. */
    public static void blocked(ItemStack stack) {
        if (!ModConfig.get().lockMessage) return;
        long now = System.currentTimeMillis();
        if (now - lastBlockMsg < 800) return;
        lastBlockMsg = now;
        actionbar(Text.empty()
                .append(stack.getItem().getName().copy().formatted(Formatting.WHITE))
                .append(Text.literal(" ist gesperrt – Drop verhindert").formatted(Formatting.GOLD)));
    }

    private static void actionbar(Text text) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) mc.player.sendMessage(text, true);
    }

    /** Kleines Schloss oben links auf dem Item. */
    public static void drawIcon(DrawContext ctx, ItemStack stack, int x, int y) {
        if (!ModConfig.get().lockShowIcon || !isLocked(stack)) return;
        int c = 0xFFFBBF24, d = 0xFF000000;
        // Schatten
        ctx.fill(x, y + 3, x + 7, y + 9, d);
        // Bügel
        ctx.fill(x + 2, y, x + 5, y + 1, c);
        ctx.fill(x + 1, y + 1, x + 2, y + 4, c);
        ctx.fill(x + 5, y + 1, x + 6, y + 4, c);
        // Körper
        ctx.fill(x, y + 4, x + 7, y + 8, c);
        ctx.fill(x + 3, y + 5, x + 4, y + 7, d);
    }
}
