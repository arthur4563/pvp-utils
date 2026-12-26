package dev.pvputils.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FireworksComponent;
import net.minecraft.component.type.InstrumentComponent;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.component.type.OminousBottleAmplifierComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.Instrument;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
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
 * Verzauberte Bücher "#ench=minecraft:sharpness@5", Ziegenhörner "#horn=…", unheilvolle Flaschen "#amp=2",
 * Feuerwerksraketen "#flight=3". Ein Eintrag ohne "#" bedeutet: alle Sorten.
 */
public final class ItemKeys {
    private ItemKeys() {}

    public static boolean isPotionItem(Item item) {
        return item == Items.POTION || item == Items.SPLASH_POTION || item == Items.LINGERING_POTION || item == Items.TIPPED_ARROW;
    }

    private static final java.util.Map<Item, String> NAMES = new java.util.concurrent.ConcurrentHashMap<>();
    /** Name vom Item, einmal gebaut und dann gemerkt */
    public static String base(ItemStack s) { Item i = s.getItem(); String n = NAMES.get(i); if (n == null) NAMES.put(i, n = Registries.ITEM.getId(i).toString()); return n; }

    private static Optional<RegistryEntry<Potion>> potion(ItemStack s) {
        PotionContentsComponent pc = s.get(DataComponentTypes.POTION_CONTENTS);
        return pc == null ? Optional.empty() : pc.potion();
    }

    private static DynamicRegistryManager regs() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.world == null ? null : mc.world.getRegistryManager();
    }

    public static String key(ItemStack s) {
        String b = base(s);
        Item item = s.getItem();
        if (isPotionItem(item)) return potion(s).flatMap(RegistryEntry::getKey).map(k -> b + "#" + k.getValue()).orElse(b);
        if (item == Items.ENCHANTED_BOOK) {
            ItemEnchantmentsComponent e = s.get(DataComponentTypes.STORED_ENCHANTMENTS);
            if (e != null && e.getSize() == 1) {
                var en = e.getEnchantmentEntries().iterator().next();
                var k = en.getKey().getKey();
                if (k.isPresent()) return b + "#ench=" + k.get().getValue() + "@" + en.getIntValue();
            }
            return b;
        }
        if (item == Items.GOAT_HORN) {
            InstrumentComponent ic = s.get(DataComponentTypes.INSTRUMENT);
            DynamicRegistryManager r = regs();
            if (ic != null && r != null) {
                var k = ic.getInstrument(r).flatMap(RegistryEntry::getKey);
                if (k.isPresent()) return b + "#horn=" + k.get().getValue();
            }
            return b;
        }
        if (item == Items.OMINOUS_BOTTLE) {
            OminousBottleAmplifierComponent a = s.get(DataComponentTypes.OMINOUS_BOTTLE_AMPLIFIER);
            return a == null ? b : b + "#amp=" + a.value();
        }
        if (item == Items.FIREWORK_ROCKET) {
            FireworksComponent f = s.get(DataComponentTypes.FIREWORKS);
            return f == null ? b : b + "#flight=" + f.flightDuration();
        }
        return b;
    }

    /** Passt dieser Listeneintrag zu diesem Item? */
    public static boolean matches(String entry, ItemStack s) {
        if (s == null || s.isEmpty() || entry == null) return false;
        int i = entry.indexOf('#');
        if (entry.equals("minecraft:totem_of_undying")) return dev.pvputils.totem.TotemPopTracker.looks(s);
        if (i < 0) return base(s).equals(entry);
        if (entry.startsWith("#ench=", i) && s.isOf(Items.ENCHANTED_BOOK)) {
            String[] parts = entry.substring(i + 6).split("@");
            ItemEnchantmentsComponent e = s.get(DataComponentTypes.STORED_ENCHANTMENTS);
            if (e == null || parts.length != 2) return false;
            for (var en : e.getEnchantmentEntries()) {
                var k = en.getKey().getKey();
                if (k.isPresent() && k.get().getValue().toString().equals(parts[0]) && String.valueOf(en.getIntValue()).equals(parts[1])) return true;
            }
            return false;
        }
        return key(s).equals(entry);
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
        if (p == null) return st;
        try {
            if (p.startsWith("ench=")) {
                String[] parts = p.substring(5).split("@");
                DynamicRegistryManager r = regs();
                if (r != null && parts.length == 2) {
                    Registry<Enchantment> reg = r.getOrThrow(RegistryKeys.ENCHANTMENT);
                    Identifier eid = Identifier.tryParse(parts[0]);
                    if (eid != null) reg.getEntry(eid).ifPresent(e -> setBook(st, e, Integer.parseInt(parts[1])));
                }
            } else if (p.startsWith("horn=")) {
                Identifier hid = Identifier.tryParse(p.substring(5));
                if (hid != null) st.set(DataComponentTypes.INSTRUMENT, new InstrumentComponent(RegistryKey.of(RegistryKeys.INSTRUMENT, hid)));
            } else if (p.startsWith("amp=")) {
                st.set(DataComponentTypes.OMINOUS_BOTTLE_AMPLIFIER, new OminousBottleAmplifierComponent(Integer.parseInt(p.substring(4))));
            } else if (p.startsWith("flight=")) {
                st.set(DataComponentTypes.FIREWORKS, new FireworksComponent(Integer.parseInt(p.substring(7)), List.of()));
            } else {
                Identifier pid = Identifier.tryParse(p);
                Optional<RegistryEntry.Reference<Potion>> pe = pid == null ? Optional.empty() : Registries.POTION.getEntry(pid);
                pe.ifPresent(e -> st.set(DataComponentTypes.POTION_CONTENTS, new PotionContentsComponent(e)));
            }
        } catch (Exception ignored) {}
        return st;
    }

    private static void setBook(ItemStack st, RegistryEntry<Enchantment> e, int level) {
        ItemEnchantmentsComponent.Builder b = new ItemEnchantmentsComponent.Builder(ItemEnchantmentsComponent.DEFAULT);
        b.add(e, level);
        st.set(DataComponentTypes.STORED_ENCHANTMENTS, b.build());
    }

    private static final String[] ROMAN = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    /** Anzeigename; ein Trank ohne Sorte heißt "… (alle Sorten)". */
    public static Text name(ItemStack s) {
        if (s.isOf(Items.OMINOUS_BOTTLE) && !s.contains(DataComponentTypes.OMINOUS_BOTTLE_AMPLIFIER)) return Text.literal("Unheilvolle Flasche (alle)");
        if (s.isOf(Items.FIREWORK_ROCKET) && !s.contains(DataComponentTypes.FIREWORKS)) return Text.literal("Feuerwerksrakete (alle)");
        if (isPotionItem(s.getItem()) && potion(s).isEmpty()) {
            Item i = s.getItem();
            String n = i == Items.SPLASH_POTION ? "Wurftrank" : i == Items.LINGERING_POTION ? "Verweiltrank" : i == Items.TIPPED_ARROW ? "Trank-Pfeil" : "Trank";
            return Text.literal(n + " (alle Sorten)");
        }
        Item item = s.getItem();
        if (isPotionItem(item)) {
            var pot = potion(s);
            if (pot.isPresent()) {
                String path = pot.get().getKey().map(k -> k.getValue().getPath()).orElse("");
                var t = s.getName().copy();
                if (path.startsWith("strong_")) t.append(" II");
                if (path.startsWith("long_")) t.append(" (lang)");
                return t;
            }
        }
        if (item == Items.ENCHANTED_BOOK) {
            ItemEnchantmentsComponent e = s.get(DataComponentTypes.STORED_ENCHANTMENTS);
            if (e != null && e.getSize() == 1) {
                var en = e.getEnchantmentEntries().iterator().next();
                return Text.literal("Buch: ").append(Enchantment.getName(en.getKey(), en.getIntValue()));
            }
            return Text.literal("Verzaubertes Buch (alle)");
        }
        if (item == Items.GOAT_HORN) {
            InstrumentComponent ic = s.get(DataComponentTypes.INSTRUMENT);
            DynamicRegistryManager r = regs();
            if (ic != null && r != null) {
                var in = ic.getInstrument(r);
                if (in.isPresent()) return s.getName().copy().append(": ").append(in.get().value().description());
            }
            return Text.literal("Ziegenhorn (alle)");
        }
        if (item == Items.OMINOUS_BOTTLE) {
            OminousBottleAmplifierComponent a = s.get(DataComponentTypes.OMINOUS_BOTTLE_AMPLIFIER);
            if (a != null) return s.getName().copy().append(" " + ROMAN[Math.max(0, Math.min(9, a.value()))]);
        }
        if (item == Items.FIREWORK_ROCKET) {
            FireworksComponent f = s.get(DataComponentTypes.FIREWORKS);
            if (f != null) return s.getName().copy().append(" (Flug " + f.flightDuration() + ")");
        }
        return s.getName();
    }

    /** Alle Items, dazu jede Trank-Sorte als Trank, Wurftrank, Verweiltrank und Pfeil. */
    public static List<ItemStack> allStacks() {
        List<ItemStack> out = new ArrayList<>();
        for (Item item : Registries.ITEM) {
            if (item == Items.AIR) continue;
            ItemStack plain = new ItemStack(item);
            if (item == Items.OMINOUS_BOTTLE) plain.remove(DataComponentTypes.OMINOUS_BOTTLE_AMPLIFIER);
            if (item == Items.FIREWORK_ROCKET) plain.remove(DataComponentTypes.FIREWORKS);
            out.add(plain);
            if (isPotionItem(item)) {
                Registries.POTION.streamEntries().forEach(e -> {
                    ItemStack st = new ItemStack(item);
                    st.set(DataComponentTypes.POTION_CONTENTS, new PotionContentsComponent(e));
                    out.add(st);
                });
            } else if (item == Items.ENCHANTED_BOOK && regs() != null) {
                regs().getOrThrow(RegistryKeys.ENCHANTMENT).streamEntries().forEach(e -> {
                    for (int lvl = 1; lvl <= e.value().getMaxLevel(); lvl++) {
                        ItemStack st = new ItemStack(item);
                        setBook(st, e, lvl);
                        out.add(st);
                    }
                });
            } else if (item == Items.GOAT_HORN && regs() != null) {
                regs().getOrThrow(RegistryKeys.INSTRUMENT).streamEntries().forEach(e -> {
                    ItemStack st = new ItemStack(item);
                    st.set(DataComponentTypes.INSTRUMENT, new InstrumentComponent(e));
                    out.add(st);
                });
            } else if (item == Items.OMINOUS_BOTTLE) {
                for (int a = 0; a <= 4; a++) {
                    ItemStack st = new ItemStack(item);
                    st.set(DataComponentTypes.OMINOUS_BOTTLE_AMPLIFIER, new OminousBottleAmplifierComponent(a));
                    out.add(st);
                }
            } else if (item == Items.FIREWORK_ROCKET) {
                for (int f = 1; f <= 3; f++) {
                    ItemStack st = new ItemStack(item);
                    st.set(DataComponentTypes.FIREWORKS, new FireworksComponent(f, List.of()));
                    out.add(st);
                }
            }
        }
        return out;
    }

    /** Text, in dem die Suche sucht (Name + IDs). */
    public static String searchText(ItemStack s) {
        return (name(s).getString() + " " + key(s).replace('_', ' ')).toLowerCase(Locale.ROOT);
    }
}
