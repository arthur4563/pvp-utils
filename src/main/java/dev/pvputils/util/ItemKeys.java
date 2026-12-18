package dev.pvputils.util;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.potion.Potion;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Schlüssel für Items in Listen (InvSee, Item Lock).
 * Normale Items: "minecraft:end_crystal". Tränke/Pfeile mit Sorte: "minecraft:splash_potion#minecraft:strong_strength".
 * Ein Eintrag ohne "#" bei einem Trank bedeutet: alle Sorten.
 */
public final class ItemKeys {
    private ItemKeys() {}

    public static boolean isPotionItem(Item item) {
        return item == Items.POTION || item == Items.SPLASH_POTION || item == Items.LINGERING_POTION || item == Items.TIPPED_ARROW;
    }

    public static String base(ItemStack s) { return Registries.ITEM.getId(s.getItem()).toString(); }

    private static Optional<RegistryEntry<Potion>> potion(ItemStack s) {
        PotionContentsComponent pc = s.get(DataComponentTypes.POTION_CONTENTS);
        return pc == null ? Optional.empty() : pc.potion();
    }

    public static String key(ItemStack s) {
        String b = base(s);
        if (!isPotionItem(s.getItem())) return b;
        return potion(s).flatMap(RegistryEntry::getKey).map(k -> b + "#" + k.getValue()).orElse(b);
    }

    /** Passt dieser Listeneintrag zu diesem Item? */
    public static boolean matches(String entry, ItemStack s) {
        if (s == null || s.isEmpty() || entry == null) return false;
        if (entry.indexOf('#') >= 0) return key(s).equals(entry);
        return base(s).equals(entry);
    }

    /** Item zum Anzeigen (Icon/Name) für einen Listeneintrag. */
    public static ItemStack stackFor(String entry) {
        String b = entry, p = null;
        int i = entry.indexOf('#');
        if (i >= 0) { b = entry.substring(0, i); p = entry.substring(i + 1); }
        Identifier id = Identifier.tryParse(b);
        Item item = id == null ? Items.BARRIER : Registries.ITEM.get(id);
        if (item == null || item == Items.AIR) item = Items.BARRIER;
        ItemStack st = new ItemStack(item);
        if (p != null) {
            Identifier pid = Identifier.tryParse(p);
            Optional<RegistryEntry.Reference<Potion>> pe = pid == null ? Optional.empty() : Registries.POTION.getEntry(pid);
            pe.ifPresent(e -> st.set(DataComponentTypes.POTION_CONTENTS, new PotionContentsComponent(e)));
        }
        return st;
    }

    /** Anzeigename; ein Trank ohne Sorte heißt "… (alle Sorten)". */
    public static Text name(ItemStack s) {
        if (isPotionItem(s.getItem()) && potion(s).isEmpty()) {
            Item i = s.getItem();
            String n = i == Items.SPLASH_POTION ? "Wurftrank" : i == Items.LINGERING_POTION ? "Verweiltrank" : i == Items.TIPPED_ARROW ? "Trank-Pfeil" : "Trank";
            return Text.literal(n + " (alle Sorten)");
        }
        return s.getName();
    }

    /** Alle Items, dazu jede Trank-Sorte als Trank, Wurftrank, Verweiltrank und Pfeil. */
    public static List<ItemStack> allStacks() {
        List<ItemStack> out = new ArrayList<>();
        for (Item item : Registries.ITEM) {
            if (item == Items.AIR) continue;
            out.add(new ItemStack(item));
            if (isPotionItem(item)) {
                Registries.POTION.streamEntries().forEach(e -> {
                    ItemStack st = new ItemStack(item);
                    st.set(DataComponentTypes.POTION_CONTENTS, new PotionContentsComponent(e));
                    out.add(st);
                });
            }
        }
        return out;
    }

    /** Text, in dem die Suche sucht (Name + IDs). */
    public static String searchText(ItemStack s) {
        return (name(s).getString() + " " + key(s).replace('_', ' ')).toLowerCase(Locale.ROOT);
    }
}
