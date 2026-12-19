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

    public static final String[] STYLES = {"Klassisch", "Modern", "Mini", "Punkt", "Rahmen", "Kreuz", "Schild", "Kette"};
    public static final String[] CORNERS = {"Oben links", "Oben rechts", "Unten links", "Unten rechts"};
    /** Breite/Höhe der Symbole (für die Ecken-Position). */
    private static final int[][] SIZE = {{7, 9}, {7, 9}, {5, 7}, {6, 6}, {16, 16}, {7, 7}, {7, 8}, {8, 8}};

    /** Schloss auf dem Item, wenn es gesperrt ist. */
    public static void drawIcon(DrawContext ctx, ItemStack stack, int x, int y) {
        if (!ModConfig.get().lockShowIcon || !isLocked(stack)) return;
        drawStyle(ctx, x, y, ModConfig.get().lockStyle);
    }

    /** Zeichnet das Symbol im Stil style auf ein Item bei (x, y) – Farbe und Ecke aus der Konfig. */
    public static void drawStyle(DrawContext ctx, int x, int y, int style) {
        ModConfig cfg = ModConfig.get();
        style = Math.floorMod(style, STYLES.length);
        int c = 0xFF000000 | cfg.lockColor, d = 0xFF000000;
        int w = SIZE[style][0], h = SIZE[style][1];
        if (style != 4) {
            if (cfg.lockCorner == 1 || cfg.lockCorner == 3) x += 16 - w;
            if (cfg.lockCorner >= 2) y += 16 - h;
        }
        ctx.getMatrices().pushMatrix();
        switch (style) {
            case 1 -> { // Modern: weich, mit glatten Rundungen
                Ui.roundHi(ctx, x - 0.5f, y + 2.5f, 8, 7, 2, 0x90000000);
                Ui.roundHi(ctx, x + 1, y, 5, 5, 2.5f, c);
                Ui.roundHi(ctx, x + 2.2f, y + 1.2f, 2.6f, 4, 1.3f, 0xB0000000);
                Ui.roundHi(ctx, x, y + 3.5f, 7, 5, 1.5f, c);
                Ui.roundHi(ctx, x + 3, y + 5, 1, 2, 0.5f, 0xC0000000);
            }
            case 2 -> { // Mini
                ctx.fill(x, y + 2, x + 5, y + 7, d);
                ctx.fill(x + 1, y, x + 4, y + 1, c);
                ctx.fill(x + 1, y + 1, x + 2, y + 3, c);
                ctx.fill(x + 3, y + 1, x + 4, y + 3, c);
                ctx.fill(x, y + 3, x + 5, y + 6, c);
            }
            case 3 -> { // Punkt
                Ui.roundHi(ctx, x, y, 6, 6, 3, 0xC0000000);
                Ui.roundHi(ctx, x + 1, y + 1, 4, 4, 2, c);
            }
            case 4 -> { // Rahmen um den ganzen Slot
                ctx.fill(x, y, x + 16, y + 1, c);
                ctx.fill(x, y + 15, x + 16, y + 16, c);
                ctx.fill(x, y + 1, x + 1, y + 15, c);
                ctx.fill(x + 15, y + 1, x + 16, y + 15, c);
            }
            case 5 -> { // Kreuz
                for (int i = 0; i < 7; i++) {
                    ctx.fill(x + i - 1, y + i, x + i + 2, y + i + 1, d);
                    ctx.fill(x + 6 - i - 1, y + i, x + 6 - i + 2, y + i + 1, d);
                }
                for (int i = 0; i < 7; i++) {
                    ctx.fill(x + i, y + i, x + i + 1, y + i + 1, c);
                    ctx.fill(x + 6 - i, y + i, x + 7 - i, y + i + 1, c);
                }
            }
            case 6 -> { // Schild
                ctx.fill(x, y, x + 7, y + 5, d);
                ctx.fill(x + 1, y + 5, x + 6, y + 7, d);
                ctx.fill(x + 2, y + 7, x + 5, y + 8, d);
                ctx.fill(x + 1, y + 1, x + 6, y + 5, c);
                ctx.fill(x + 2, y + 5, x + 5, y + 6, c);
                ctx.fill(x + 3, y + 6, x + 4, y + 7, c);
                ctx.fill(x + 3, y + 2, x + 4, y + 5, Ui.brighten(c, 0.6f));
            }
            case 7 -> { // Kette (zwei Glieder)
                Ui.roundHi(ctx, x - 0.5f, y - 0.5f, 6, 5, 2.5f, 0xA0000000);
                Ui.roundHi(ctx, x + 2.5f, y + 3.5f, 6, 5, 2.5f, 0xA0000000);
                Ui.roundHi(ctx, x, y, 5, 4, 2, c);
                Ui.roundHi(ctx, x + 1.2f, y + 1.2f, 2.6f, 1.6f, 0.8f, 0xD0000000);
                Ui.roundHi(ctx, x + 3, y + 4, 5, 4, 2, c);
                Ui.roundHi(ctx, x + 4.2f, y + 5.2f, 2.6f, 1.6f, 0.8f, 0xD0000000);
            }
            default -> { // Klassisch
                ctx.fill(x, y + 3, x + 7, y + 9, d);
                ctx.fill(x + 2, y, x + 5, y + 1, c);
                ctx.fill(x + 1, y + 1, x + 2, y + 4, c);
                ctx.fill(x + 5, y + 1, x + 6, y + 4, c);
                ctx.fill(x, y + 4, x + 7, y + 8, c);
                ctx.fill(x + 3, y + 5, x + 4, y + 7, d);
            }
        }
        ctx.getMatrices().popMatrix();
    }
}
