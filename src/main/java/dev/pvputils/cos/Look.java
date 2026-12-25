package dev.pvputils.cos;

import dev.pvputils.config.ModConfig;
import dev.pvputils.cos.CosLibrary.Cat;
import dev.pvputils.cos.CosLibrary.Def;
import net.minecraft.entity.player.SkinTextures;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Outfit eines Spielers: das eigene (direkt aus den Einstellungen) oder das von jemand anderem mit der Mod. */
public final class Look {
    public final boolean self;
    private final Map<String, String> pick, friend; private final Map<String, Integer> size, mode, color;
    private final Map<String, int[]> place;
    private final int weaponFor; private final boolean hideElytra;
    /** Echter Skin dieses Spielers (zuletzt gesehen) */
    SkinTextures original;

    Look(ModConfig c) { self = true; pick = c.cosPick; friend = c.cosFriendOf; size = c.cosSize; mode = c.cosMode; color = c.cosColor; place = c.cosPlace; weaponFor = 0; hideElytra = true; }
    public Look(Map<String, String> pick, Map<String, Integer> size, Map<String, Integer> mode, Map<String, Integer> color, Map<String, String> friend, Map<String, int[]> place, int weaponFor, boolean hideElytra) {
        self = false; this.pick = pick; this.size = size; this.mode = mode; this.color = color; this.friend = friend; this.place = place; this.weaponFor = weaponFor; this.hideElytra = hideElytra;
    }

    static String id(Cat k) { return k.name().toLowerCase(Locale.ROOT); }
    public String pick(Cat k) { return pick.get(id(k)); }
    public Def def(Cat k) { return CosLibrary.get(k, pick(k)); }
    public int size(Cat k) { return size.getOrDefault(id(k), 100); }
    public int mode(Cat k) { return Math.floorMod(mode.getOrDefault(id(k), 0), 3); }
    public int color(Cat k) { return color.getOrDefault(id(k), 0x8B5CF6) & 0xFFFFFF; }
    /** Kumpel für diese Kategorie; beim eigenen Outfit ohne Wahl der erste in der Liste. */
    public String friendOf(Cat k) { String n = friend.get(id(k)); if (n != null || !self) return n; List<String> l = Cosmetics.friends(); return l.isEmpty() ? null : l.getFirst(); }
    /** Eigene Lage {Seite, hoch, vor, drehen, neigen, kippen} oder null; bei anderen steht sie unter der Kategorie. */
    public int[] place(Cat k) { return place.isEmpty() ? null : place.get(self ? id(k) + "_" + pick(k) : id(k)); }
    public int weaponFor() { return self ? ModConfig.get().cosWeaponFor : weaponFor; }
    public boolean hideElytra() { return self ? ModConfig.get().cosHideElytra : hideElytra; }
}
