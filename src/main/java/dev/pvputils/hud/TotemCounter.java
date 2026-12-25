package dev.pvputils.hud;

import dev.pvputils.config.ModConfig;
import dev.pvputils.totem.TotemPopTracker;
import dev.pvputils.ui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/**
 * Kleines Totem zwischen Herzen und Hungerleiste mit einer grünen Zahl:
 * so viele Totems hast du im Inventar (Offhand mitgezählt).
 */
public final class TotemCounter {
    private TotemCounter() {}

    public static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ModConfig c = ModConfig.get();
        ClientPlayerEntity p = mc.player;
        if (!c.totemCounter || p == null || mc.options.hudHidden || p.isCreative() || p.isSpectator()) return;
        int count = 0;
        ItemStack icon = ItemStack.EMPTY;
        var inv = p.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            if (TotemPopTracker.isTotem(s)) {
                count += s.getCount();
                if (icon.isEmpty()) icon = s;
            }
        }
        if (count == 0 && c.totemCounterHideZero) return;
        boolean offhand = TotemPopTracker.isTotem(p.getOffHandStack());
        if (offhand) icon = p.getOffHandStack();
        if (icon.isEmpty() || !TotemPopTracker.shown(icon)) icon = new ItemStack(Items.TOTEM_OF_UNDYING);
        draw(ctx, ctx.getScaledWindowWidth() / 2, ctx.getScaledWindowHeight() - 39, icon, count, offhand, c);
    }

    /** cx = Bildschirmmitte, top = Höhe der Herzen-Zeile. Auch für die Vorschau im Menü. */
    public static void draw(DrawContext ctx, int cx, int top, ItemStack icon, int count, boolean offhand, ModConfig c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        float s = c.totemCounterSize / 100f;
        float size = 16 * s;
        // Unterkante knapp über der XP-Level-Zahl von Minecraft (die steht bei top + 4), damit sich nichts überdeckt
        float ix = cx - size / 2f, iy = top + 3f - size;
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(ix, iy);
        ctx.getMatrices().scale(s, s);
        ctx.drawItem(icon, 0, 0);
        ctx.getMatrices().popMatrix();
        String t = count > 99 ? "99+" : String.valueOf(count);
        int color = 0xFF55FF55; // grün
        float ts = Ui.crisp(0.75f);
        float tx = Ui.snap(ix + size - mc.textRenderer.getWidth(t) * ts + 2);
        float ty = Ui.snap(iy + size - 7 * ts);
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(tx, ty);
        ctx.getMatrices().scale(ts, ts);
        ctx.drawText(mc.textRenderer, t, 0, 0, color, true);
        ctx.getMatrices().popMatrix();
    }
}
