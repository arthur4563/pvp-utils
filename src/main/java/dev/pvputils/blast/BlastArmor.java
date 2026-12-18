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
        // Seit 1.4.4 färben wir die Flächen selbst ein; ein Rahmen als Ersatz ist nicht mehr nötig.
        return false;
    }

    /** Ist die Mod "Blast Checker" installiert? Dann färbt standardmäßig nur sie. */
    public static final boolean OTHER_BLAST_CHECKER = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("blastchecker");

    private static final java.util.Map<net.minecraft.client.render.model.BakedQuad, net.minecraft.client.render.model.BakedQuad> TINTED =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** Kopie der Flächen mit Tint-Index 0, damit jeder Renderer sie mit ITEM_TINTS einfärbt. */
    public static java.util.List<net.minecraft.client.render.model.BakedQuad> tintable(java.util.List<net.minecraft.client.render.model.BakedQuad> quads) {
        java.util.List<net.minecraft.client.render.model.BakedQuad> out = new java.util.ArrayList<>(quads.size());
        for (net.minecraft.client.render.model.BakedQuad q : quads) {
            if (q.tintIndex() == 0) { out.add(q); continue; }
            out.add(TINTED.computeIfAbsent(q, x -> new net.minecraft.client.render.model.BakedQuad(
                    x.position0(), x.position1(), x.position2(), x.position3(),
                    x.packedUV0(), x.packedUV1(), x.packedUV2(), x.packedUV3(),
                    0, x.face(), x.sprite(), x.shade(), x.lightEmission())));
        }
        return out;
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
        if (OTHER_BLAST_CHECKER && !c.blastWithOther) return false;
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
        if (OTHER_BLAST_CHECKER && !c.blastWithOther) return false;
        return c.blastEnabled && c.blastItems && isBlastArmor(stack);
    }
}
