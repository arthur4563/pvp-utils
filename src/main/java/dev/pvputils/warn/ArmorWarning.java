package dev.pvputils.warn;

import dev.pvputils.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Warnt, wenn ein getragenes Rüstungsteil unter X % Haltbarkeit fällt. */
public final class ArmorWarning {
    private ArmorWarning() {}

    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    public record Piece(ItemStack stack, int percent) {}

    private static List<Piece> low = List.of();
    private static Set<String> lowKeys = new HashSet<>();
    private static long lastSoundMs;

    public static boolean isActive() { return !low.isEmpty(); }
    public static List<Piece> pieces() { return low; }

    public static int percent(ItemStack s) {
        if (!s.isDamageable() || s.getMaxDamage() <= 0) return 100;
        return (int) Math.floor((s.getMaxDamage() - s.getDamage()) * 100.0 / s.getMaxDamage());
    }

    public static void tick(MinecraftClient mc) {
        ModConfig c = ModConfig.get();
        ClientPlayerEntity p = mc.player;
        if (!c.armorWarnEnabled || p == null || !p.isAlive() || p.isSpectator() || p.isCreative()) {
            low = List.of();
            lowKeys.clear();
            return;
        }
        List<Piece> now = new ArrayList<>();
        Set<String> keys = new HashSet<>();
        for (EquipmentSlot slot : SLOTS) {
            ItemStack s = p.getEquippedStack(slot);
            if (s.isEmpty() || !s.isDamageable()) continue;
            if (!c.armorWarnElytra && s.isOf(Items.ELYTRA)) continue;
            int pct = percent(s);
            if (pct <= c.armorWarnPercent) {
                now.add(new Piece(s, pct));
                keys.add(slot.getName() + ":" + s.getItem());
            }
        }
        long t = System.currentTimeMillis();
        if (!now.isEmpty() && c.armorWarnSound && c.armorWarnVolume > 0) {
            boolean newPiece = !lowKeys.containsAll(keys);
            boolean repeat = c.armorWarnRepeat > 0 && t - lastSoundMs >= c.armorWarnRepeat * 1000L;
            if (newPiece || repeat) {
                TotemWarning.playSound(c.armorWarnSoundType, c.armorWarnVolume);
                lastSoundMs = t;
            }
        }
        low = now;
        lowKeys = keys;
    }

    public static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (low.isEmpty() || mc.options.hudHidden) return;
        ModConfig c = ModConfig.get();
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        float a = TotemWarning.pulse(c.armorWarnBlink);
        if (c.armorWarnVignette && !TotemWarning.isActive()) TotemWarning.drawVignette(ctx, 0, 0, w, h, c.armorWarnColor, a);
        int y = h * c.armorWarnHeight / 100;
        int top = TotemWarning.lastBottom;
        int myH = Math.round(9 * c.armorWarnSize / 100f) + 22;
        // Überlappt mit der Totem-Warnung? Dann darunter setzen.
        if (top >= 0 && y < top + 6 && y + myH > top - 40) y = top + 6;
        draw(ctx, mc.textRenderer, w / 2, y, c, low, a);
    }

    public static void draw(DrawContext ctx, TextRenderer tr, int cx, int y, ModConfig c, List<Piece> pieces, float alpha) {
        String text = c.armorWarnText.isBlank() ? "RÜSTUNG FAST KAPUTT!" : c.armorWarnText;
        int bottom = TotemWarning.drawBig(ctx, tr, cx, y, text, c.armorWarnColor, c.armorWarnSize, alpha);
        int total = 0;
        for (Piece p : pieces) total += 18 + tr.getWidth(p.percent + "%") + 8;
        int x = cx - (total - 8) / 2, iy = bottom + 4;
        for (Piece p : pieces) {
            ctx.drawItem(p.stack, x, iy);
            String s = p.percent + "%";
            int col = p.percent <= 5 ? 0xFFF87171 : p.percent <= 10 ? 0xFFFB923C : 0xFFFBBF24;
            ctx.drawText(tr, s, x + 18, iy + 4, col, true);
            x += 18 + tr.getWidth(s) + 8;
        }
    }
}
