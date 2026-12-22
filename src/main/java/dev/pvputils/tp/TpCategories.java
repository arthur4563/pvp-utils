package dev.pvputils.tp;

import net.minecraft.item.Item;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Alle Texturen-Kategorien: welche Dateien dazugehören und welches Bild die Vorschau zeigt. */
public final class TpCategories {
    public enum Kind { ITEM, BLOCK, GUI, ENTITY, PARTICLE }

    /** main: Vorschau-Bild. crop: Ausschnitt {x, y, b, h} als Anteil 0..1 oder null = ganz. */
    public record Cat(String key, String name, String group, Kind kind, Item icon, String main, float[] crop, List<Pattern> paths, List<Item> items) {
        public boolean matches(String path) { for (Pattern p : paths) if (p.matcher(path).matches()) return true; return false; }
    }

    private static final Map<String, Cat> ALL = new LinkedHashMap<>();
    private static final Map<Item, String> BY_ITEM = new IdentityHashMap<>();
    /** Aus Sammlungen dazugekommene Kategorien, die es hier noch nicht gibt. */
    private static final Map<String, Cat> EXTRA = new HashMap<>();
    private static final float[] CHESTPLATE = {20 / 64f, 20 / 32f, 8 / 64f, 12 / 32f}, CONTAINER = {0, 0, 176 / 256f, 166 / 256f};

    static {
        String k = "Kampf";
        cat("crystal", "End-Kristall", k, Kind.ITEM, Items.END_CRYSTAL, "textures/entity/end_crystal/end_crystal.png", null, List.of(Items.END_CRYSTAL),
                "textures/item/end_crystal.png", "models/item/end_crystal.json", "items/end_crystal.json", "textures/entity/end_crystal/*");
        item("totem", "Totem", k, Items.TOTEM_OF_UNDYING, "totem_of_undying");
        item("mace", "Mace", k, Items.MACE, "mace", "textures/item/mace*", "models/item/mace*");
        item("pearl", "Enderperle", k, Items.ENDER_PEARL, "ender_pearl");
        item("windcharge", "Windkugel", k, Items.WIND_CHARGE, "wind_charge", "textures/entity/projectiles/wind_charge.png");
        cat("shield", "Schild", k, Kind.ENTITY, Items.SHIELD, "textures/entity/shield_base_nopattern.png", new float[]{1 / 64f, 1 / 64f, 12 / 64f, 22 / 64f},
                List.of(Items.SHIELD), "textures/entity/shield*", "models/item/shield*", "items/shield.json");
        item("bow", "Bogen", k, Items.BOW, "bow", "textures/item/bow_*", "models/item/bow_*");
        cat("crossbow", "Armbrust", k, Kind.ITEM, Items.CROSSBOW, "textures/item/crossbow_standby.png", null, List.of(Items.CROSSBOW),
                "textures/item/crossbow*", "models/item/crossbow*", "items/crossbow.json");
        cat("arrow", "Pfeile", k, Kind.ITEM, Items.ARROW, "textures/item/arrow.png", null, List.of(Items.ARROW, Items.SPECTRAL_ARROW, Items.TIPPED_ARROW),
                "textures/item/arrow.png", "textures/item/spectral_arrow.png", "textures/item/tipped_arrow*", "models/item/arrow.json", "models/item/spectral_arrow.json",
                "models/item/tipped_arrow*", "items/arrow.json", "items/spectral_arrow.json", "items/tipped_arrow.json", "textures/entity/projectiles/*arrow*");
        item("trident", "Dreizack", k, Items.TRIDENT, "trident", "textures/entity/trident*", "models/item/trident*");
        item("firework", "Rakete", k, Items.FIREWORK_ROCKET, "firework_rocket");
        item("elytra", "Elytra", k, Items.ELYTRA, "elytra", "textures/item/elytra_broken.png", "textures/item/broken_elytra.png", "models/item/elytra*", "models/item/broken_elytra.json",
                "textures/entity/equipment/wings/elytra.png");

        k = "Essen und Tränke";
        item("gapple", "Goldapfel", k, Items.GOLDEN_APPLE, "golden_apple");
        item("egapple", "Verz. Goldapfel", k, Items.ENCHANTED_GOLDEN_APPLE, "enchanted_golden_apple");
        item("xpbottle", "XP-Flasche", k, Items.EXPERIENCE_BOTTLE, "experience_bottle");
        cat("potion", "Tränke", k, Kind.ITEM, Items.POTION, "textures/item/potion.png", null, List.of(Items.POTION, Items.SPLASH_POTION, Items.LINGERING_POTION),
                "textures/item/potion*", "textures/item/splash_potion*", "textures/item/lingering_potion*", "models/item/potion*", "models/item/splash_potion*", "models/item/lingering_potion*");
        item("goldencarrot", "Goldkarotte", k, Items.GOLDEN_CARROT, "golden_carrot");

        k = "Werkzeug und Rüstung";
        for (String[] m : new String[][]{{"netherite", "Netherite"}, {"diamond", "Diamant"}})
            for (String[] t : new String[][]{{"sword", "-Schwert"}, {"axe", "-Axt"}, {"pickaxe", "-Spitzhacke"}, {"shovel", "-Schaufel"}, {"hoe", "-Hacke"}})
                item(m[0] + t[0], m[1] + t[1], k, net.minecraft.registry.Registries.ITEM.get(net.minecraft.util.Identifier.ofVanilla(m[0] + "_" + t[0])), m[0] + "_" + t[0]);
        for (String[] m : new String[][]{{"netherite", "Netherite"}, {"diamond", "Diamant"}}) {
            Item ic = m[0].equals("diamond") ? Items.DIAMOND_CHESTPLATE : Items.NETHERITE_CHESTPLATE;
            cat(m[0] + "armor", m[1] + "-Rüstung", k, Kind.ENTITY, ic, "textures/entity/equipment/humanoid/" + m[0] + ".png", CHESTPLATE, List.of(),
                    "textures/entity/equipment/humanoid*/" + m[0] + ".png", "textures/item/" + m[0] + "_helmet.png", "textures/item/" + m[0] + "_chestplate.png",
                    "textures/item/" + m[0] + "_leggings.png", "textures/item/" + m[0] + "_boots.png");
        }
        cat("glint", "Verzauberungs-Glanz", k, Kind.ENTITY, Items.ENCHANTED_BOOK, "textures/misc/enchanted_glint_item.png", null, List.of(), "textures/misc/enchanted_glint*");

        k = "Blöcke";
        block("obsidian", "Obsidian", k, Items.OBSIDIAN, "obsidian", "crying_obsidian");
        block("anchor", "Seelenanker", k, Items.RESPAWN_ANCHOR, "respawn_anchor_side4", "respawn_anchor*");
        block("glowstone", "Glowstone", k, Items.GLOWSTONE, "glowstone");
        block("cobweb", "Spinnennetz", k, Items.COBWEB, "cobweb");
        block("ore", "Erze", k, Items.DIAMOND_ORE, "diamond_ore", "*_ore", "ancient_debris*");
        block("grass", "Gras", k, Items.GRASS_BLOCK, "grass_block_side", "grass_block*", "short_grass", "tall_grass*");
        block("deepslate", "Tiefenschiefer", k, Items.DEEPSLATE, "deepslate", "deepslate_top");
        block("stone", "Stein", k, Items.STONE, "stone", "cobblestone", "stone_bricks");
        block("netherrack", "Netherrack", k, Items.NETHERRACK, "netherrack");
        block("lever", "Hebel", k, Items.LEVER, "lever");
        block("fire", "Feuer", k, Items.FLINT_AND_STEEL, "fire_0", "fire_1", "soul_fire_*");
        block("liquid", "Wasser und Lava", k, Items.WATER_BUCKET, "water_still", "water_*", "lava_*");
        block("blockbreak", "Abbau-Risse", k, Items.IRON_PICKAXE, "destroy_stage_7", "destroy_stage_*");

        k = "Bildschirm";
        gui("hotbar", "Hotbar", k, Items.CHEST_MINECART, "textures/gui/sprites/hud/hotbar_selection.png", null, "textures/gui/sprites/hud/hotbar*");
        gui("crosshair", "Fadenkreuz", k, Items.TARGET, "textures/gui/sprites/hud/crosshair.png", null, "textures/gui/sprites/hud/crosshair*");
        gui("hearts", "Herzen", k, Items.GLISTERING_MELON_SLICE, "textures/gui/sprites/hud/heart/full.png", null, "textures/gui/sprites/hud/heart/*");
        gui("hunger", "Hunger", k, Items.COOKED_BEEF, "textures/gui/sprites/hud/food_full.png", null, "textures/gui/sprites/hud/food_*");
        gui("armorbar", "Rüstungs-Leiste", k, Items.IRON_CHESTPLATE, "textures/gui/sprites/hud/armor_full.png", null, "textures/gui/sprites/hud/armor_*");
        gui("xpbar", "XP-Leiste", k, Items.EXPERIENCE_BOTTLE, "textures/gui/sprites/hud/experience_bar_progress.png", null, "textures/gui/sprites/hud/experience_bar*");
        gui("inventory", "Inventar und Kisten", k, Items.CHEST, "textures/gui/container/inventory.png", CONTAINER, "textures/gui/container/*", "textures/gui/sprites/container/*");
        gui("gui", "Knöpfe", k, Items.STONE_BUTTON, "textures/gui/sprites/widget/button_highlighted.png", null, "textures/gui/sprites/widget/*");
        gui("effects", "Effekt-Symbole", k, Items.BREWING_STAND, "textures/mob_effect/strength.png", null, "textures/mob_effect/*");
        gui("font", "Schrift", k, Items.WRITABLE_BOOK, "textures/font/ascii.png", new float[]{0, 0.25f, 1, 0.25f}, "textures/font/*", "font/*");

        k = "Welt";
        cat("particle", "Partikel", k, Kind.PARTICLE, Items.BLAZE_POWDER, "textures/particle/explosion_5.png", null, List.of(), "textures/particle/*");
        cat("sky", "Himmel", k, Kind.ENTITY, Items.CLOCK, "textures/environment/sun.png", null, List.of(), "textures/environment/*", "optifine/sky/*", "mcpatcher/sky/*", "fabricskyboxes/*");
        cat("chest", "Kisten-Modell", k, Kind.ENTITY, Items.ENDER_CHEST, "textures/entity/chest/ender.png", new float[]{14 / 64f, 14 / 64f, 14 / 64f, 19 / 64f}, List.of(), "textures/entity/chest/*");
    }

    private TpCategories() {}

    /** Umriss, Spiegeln und Deckkraft nur auf Item-Bilder anwenden, nicht auf Modell-Texturen von Entities. */
    public static Kind kindOf(Cat c, String asset) { return c.kind() == Kind.ITEM && !asset.contains("/textures/item/") ? Kind.ENTITY : c.kind(); }

    public static List<Cat> all() {
        List<Cat> out = new ArrayList<>(ALL.values());
        out.addAll(EXTRA.values());
        return out;
    }

    public static Cat get(String key) { Cat c = ALL.get(key); return c != null ? c : EXTRA.get(key); }

    /** Unbekannte Kategorie aus einer Sammlung: bekommt automatisch einen Platz. */
    static void addExtra(String key, String main) {
        if (get(key) != null) return;
        String n = Character.toUpperCase(key.charAt(0)) + key.substring(1);
        EXTRA.put(key, new Cat(key, n, "Sonstiges", Kind.ENTITY, Items.PAINTING, main, null, List.of(), List.of()));
    }

    public static String keyFor(Item item) { return BY_ITEM.get(item); }

    // ------------------------------------------------------------ Aufbau

    private static void item(String key, String name, String group, Item it, String id, String... more) {
        List<String> p = new ArrayList<>(List.of("textures/item/" + id + ".png", "models/item/" + id + ".json", "items/" + id + ".json"));
        p.addAll(List.of(more));
        cat(key, name, group, Kind.ITEM, it, "textures/item/" + id + ".png", null, List.of(it), p.toArray(new String[0]));
    }

    private static void block(String key, String name, String group, Item it, String main, String... more) {
        List<String> p = new ArrayList<>();
        List<String> ids = new ArrayList<>(List.of(main)); ids.addAll(List.of(more));
        for (String id : ids) for (String s : new String[]{"textures/block/%s.png", "models/block/%s.json", "models/item/%s.json", "blockstates/%s.json", "textures/item/%s.png", "items/%s.json"})
            p.add(s.replace("%s", id));
        cat(key, name, group, Kind.BLOCK, it, "textures/block/" + main + ".png", null, List.of(it), p.toArray(new String[0]));
    }

    private static void gui(String key, String name, String group, Item it, String main, float[] crop, String... p) { cat(key, name, group, Kind.GUI, it, main, crop, List.of(), p); }

    private static void cat(String key, String name, String group, Kind kind, Item icon, String main, float[] crop, List<Item> items, String... paths) {
        List<Pattern> ps = new ArrayList<>();
        // ".mcmeta" gehört immer zum Bild dazu
        for (String p : paths) ps.add(Pattern.compile("\\Q" + p.replace("*", "\\E.*\\Q") + "\\E(\\.mcmeta)?"));
        ALL.put(key, new Cat(key, name, group, kind, icon, main, crop, ps, items));
        for (Item i : items) BY_ITEM.put(i, key);
    }
}
