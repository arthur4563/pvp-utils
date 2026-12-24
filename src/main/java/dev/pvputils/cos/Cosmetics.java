package dev.pvputils.cos;

import dev.pvputils.config.ModConfig;
import dev.pvputils.cos.CosLibrary.Cat;
import dev.pvputils.cos.CosLibrary.Def;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/** Auswahl und Einstellungen der Cosmetics. Gilt immer nur für den eigenen Spieler und nur im eigenen Bild. */
public final class Cosmetics {
    private Cosmetics() {}
    public static final String[] FIRST = {"Alles", "Nur Haustier", "Nichts"}, MODES = {"Original", "Eigene", "Regenbogen"}, WEAPONS = {"Schwerter", "+ Äxte", "+ Mace"};

    private static ModConfig c() { return ModConfig.get(); }
    private static String id(Cat k) { return k.name().toLowerCase(Locale.ROOT); }
    public static boolean on() { return c().cosOn && !c().cosPick.isEmpty(); }
    public static String pick(Cat k) { return c().cosPick.get(id(k)); }
    public static void pick(Cat k, String key) { if (key == null) c().cosPick.remove(id(k)); else { c().cosPick.put(id(k), key); c().cosOn = true; } }
    public static Def def(Cat k) { return on() ? CosLibrary.get(k, pick(k)) : null; }
    public static int size(Cat k) { return c().cosSize.getOrDefault(id(k), 100); }
    public static void size(Cat k, int v) { c().cosSize.put(id(k), v); }
    public static int mode(Cat k) { return Math.floorMod(c().cosMode.getOrDefault(id(k), 0), 3); }
    public static void mode(Cat k, int v) { c().cosMode.put(id(k), v); }
    public static int color(Cat k) { return c().cosColor.getOrDefault(id(k), 0x8B5CF6) & 0xFFFFFF; }
    public static void color(Cat k, int v) { c().cosColor.put(id(k), v & 0xFFFFFF); c().cosMode.put(id(k), 1); }

    /** Kumpel für diese Kategorie; ohne eigene Wahl der erste in der Liste. */
    public static String friendOf(Cat k) { String n = c().cosFriendOf.get(id(k)); if (n != null) return n; List<String> l = friends(); return l.isEmpty() ? null : l.getFirst(); }
    public static void friendOf(Cat k, String n) { if (n == null) c().cosFriendOf.remove(id(k)); else c().cosFriendOf.put(id(k), n); }
    /** Eingetragene Namen und Skin-Bilder aus dem Ordner. */
    public static List<String> friends() { List<String> l = new ArrayList<>(c().cosFriends); for (String f : fileCache()) if (l.stream().noneMatch(f::equalsIgnoreCase)) l.add(f); return l; }
    private static List<String> files = List.of(); private static long filesAt;
    private static List<String> fileCache() { long n = System.currentTimeMillis(); if (n - filesAt > 5000) { filesAt = n; files = CosSkins.files(); } return files; }

    /** Zeichner für eine Kategorie: Zeit, Farbe und Kumpel sind eingestellt. */
    public static Cos canvas(Cat k) {
        Cos g = new Cos();
        g.t = System.currentTimeMillis() % 3_600_000L / 1000f; g.mode = mode(k); g.own = color(k); g.who = CosSkins.friend(friendOf(k));
        return g;
    }

    public static void random() {
        Random r = new Random();
        for (Cat k : Cat.values()) {
            if (k == Cat.SKIN || k == Cat.TOTEM || k == Cat.WEAPON || r.nextInt(5) == 0) { if (k != Cat.SKIN && k != Cat.TOTEM && k != Cat.WEAPON) pick(k, null); continue; }
            List<Def> l = CosLibrary.of(k); pick(k, l.get(r.nextInt(l.size())).key());
        }
        if (pick(Cat.BACK) != null && pick(Cat.CAPE) != null) pick(r.nextBoolean() ? Cat.BACK : Cat.CAPE, null); // Flügel und Umhang stören sich
    }

    /** Wird dieses Item in der eigenen Hand als Waffen-Skin gezeigt? */
    public static boolean weapon(ItemStack s) {
        return s.isIn(ItemTags.SWORDS) || c().cosWeaponFor >= 1 && s.isIn(ItemTags.AXES) || c().cosWeaponFor >= 2 && s.isOf(Items.MACE);
    }

    public static void tick(MinecraftClient mc) { CosWorld.tick(mc); }
    /** Für die Konfig: unbekannte Einträge entfernen. */
    public static void clean(Map<String, String> pick) { pick.entrySet().removeIf(e -> { for (Cat k : Cat.values()) if (id(k).equals(e.getKey())) return CosLibrary.get(k, e.getValue()) == null; return true; }); }
}
