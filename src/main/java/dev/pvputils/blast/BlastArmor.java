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
    /** Marker-Array: wenn ein Item-Layer genau dieses Array als Tints hat, wird es komplett eingefärbt. */
    public static final int[] ITEM_TINTS = new int[16];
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

    public static boolean shouldTintItem(ItemStack stack) {
        ModConfig c = ModConfig.get();
        return c.blastEnabled && c.blastItems && isBlastArmor(stack);
    }
}
