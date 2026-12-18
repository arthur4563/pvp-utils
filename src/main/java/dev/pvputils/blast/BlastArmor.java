package dev.pvputils.blast;

import dev.pvputils.config.ModConfig;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.entry.RegistryEntry;
import it.unimi.dsi.fastutil.objects.Object2IntMap;

/** Blast Checker: erkennt Rüstung mit Explosionsschutz (übernommen aus der Blast-Checker-Mod). */
public final class BlastArmor {
    /**
     * Marker-Array: wenn ein Item-Layer genau dieses Array als Tints hat, wird es komplett eingefärbt.
     * Es enthält die echte Blast-Farbe (deckend). Zeichnet ein anderer Renderer (z.B. Sodium) das Item an
     * unserem Code vorbei, bleibt es so sichtbar statt mit "Farbe 0" unsichtbar zu werden.
     */
    public static final int[] ITEM_TINTS = new int[16];
    /** Wann unser eigener Zeichen-Code zuletzt lief bzw. ein Item eingefärbt werden sollte. */
    public static volatile long lastHookMs, lastSwapMs;

    /** Neue Blast-Farbe in das Marker-Array schreiben. */
    public static void fillTints() { java.util.Arrays.fill(ITEM_TINTS, color()); }

    /**
     * true, wenn Items eingefärbt werden sollten, unser Zeichen-Code aber nicht drankommt
     * (anderer Renderer). Dann zeichnen wir im Inventar einen farbigen Rahmen.
     */
    public static boolean fallbackActive() {
        long now = System.currentTimeMillis();
        return now - lastSwapMs < 3000 && now - lastHookMs > 3000;
    }

    /** Farbiger Rahmen + leichte Färbung über einem Item im Inventar. */
    public static void drawFrame(net.minecraft.client.gui.DrawContext ctx, int x, int y) {
        int c = color() & 0xFFFFFF;
        ctx.fill(x, y, x + 16, y + 16, 0x55000000 | c);
        int b = 0xFF000000 | c;
        ctx.fill(x, y, x + 16, y + 1, b);
        ctx.fill(x, y + 15, x + 16, y + 16, b);
        ctx.fill(x, y + 1, x + 1, y + 15, b);
        ctx.fill(x + 15, y + 1, x + 16, y + 15, b);
    }
    /** Wird während dem Rendern getragener Rüstung gesetzt. */
    public static boolean wornBlast;

    private BlastArmor() {}

    public static int color() { return ModConfig.get().blastColor | 0xFF000000; }

    public static Object modelKey() { return "pvputils:blast_" + Integer.toHexString(color()); }

    public static boolean isBlastArmor(ItemStack stack) {
        if (stack.isEmpty()) return false;
        EquippableComponent eq = stack.get(DataComponentTypes.EQUIPPABLE);
        if (eq == null) return false;
        EquipmentSlot slot = eq.slot();
        if (slot != EquipmentSlot.HEAD && slot != EquipmentSlot.CHEST && slot != EquipmentSlot.LEGS && slot != EquipmentSlot.FEET) return false;
        return blastLevel(stack) >= ModConfig.get().blastMinLevel;
    }

    /** Stufe von Explosionsschutz, 0 wenn keiner. */
    public static int blastLevel(ItemStack stack) {
        ItemEnchantmentsComponent ench = stack.getOrDefault(DataComponentTypes.ENCHANTMENTS, ItemEnchantmentsComponent.DEFAULT);
        if (ench.isEmpty()) return 0;
        for (Object2IntMap.Entry<RegistryEntry<Enchantment>> e : ench.getEnchantmentEntries()) {
            if (e.getKey().matchesKey(Enchantments.BLAST_PROTECTION)) return e.getIntValue();
        }
        return 0;
    }

    public static boolean shouldTintWorn(ItemStack stack) {
        ModConfig c = ModConfig.get();
        return c.blastEnabled && c.blastWorn && isBlastArmor(stack);
    }

    /** Rahmen im Inventar: immer, wenn eingestellt, sonst automatisch als Ersatz. */
    public static boolean shouldFrame(ItemStack stack) {
        ModConfig c = ModConfig.get();
        if (!c.blastEnabled || !c.blastItems) return false;
        if (!c.blastFrame && !fallbackActive()) return false;
        return isBlastArmor(stack);
    }

    public static boolean shouldTintItem(ItemStack stack) {
        ModConfig c = ModConfig.get();
        return c.blastEnabled && c.blastItems && isBlastArmor(stack);
    }
}
