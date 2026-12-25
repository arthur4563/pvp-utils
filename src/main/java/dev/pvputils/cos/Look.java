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
    private final Map<String, int[]> place; private final Map<String, String> land;
    private final int weaponFor; private final int elytra;
    private float ramp, fly, run, air; private long at;
    /** Bewegung weiterrechnen und in g eintragen. */
    void move(Cos g, float walk, boolean flying) {
        long n = System.nanoTime(); step(g, walk, flying, Math.min(.1f, (n - at) / 1e9f)); at = n;
    }
    void step(Cos g, float walk, boolean flying, float dt) {
        // gleichmäßig in knapp einer halben Sekunde auf- und zuklappen, am Anfang und Ende weich
        ramp = Math.max(0, Math.min(1, ramp + (flying ? dt : -dt) * 2.2f)); fly = ramp * ramp * (3 - 2 * ramp); run = (run + dt * walk) % 3600; air = (air + dt * fly) % 3600;
        g.walk = walk; g.fly = fly; g.run = run; g.air = air;
    }
    /** Nach einer Änderung vom Dienst: Bewegung läuft ohne Sprung weiter. */
    public Look from(Look o) { if (o != null) { ramp = o.ramp; fly = o.fly; run = o.run; air = o.air; at = o.at; original = o.original; } return this; }
    /** Prüfsumme vom eigenen Umhang-Bild (nur bei anderen) */
    public String cape;
    /** Echter Skin dieses Spielers (zuletzt gesehen) */
    SkinTextures original;

    Look(ModConfig c) { self = true; pick = c.cosPick; friend = c.cosFriendOf; size = c.cosSize; mode = c.cosMode; color = c.cosColor; place = c.cosPlace; land = c.cosLand; weaponFor = 0; elytra = 1; }
    public Look(Map<String, String> pick, Map<String, Integer> size, Map<String, Integer> mode, Map<String, Integer> color, Map<String, String> friend, Map<String, int[]> place, Map<String, String> land, int weaponFor, int elytra) {
        self = false; this.pick = pick; this.size = size; this.mode = mode; this.color = color; this.friend = friend; this.place = place; this.land = land; this.weaponFor = weaponFor; this.elytra = elytra;
    }

    /** Fertig berechnete Teile, siehe CosRender.bake */
    final CosRender.Baked[] baked = new CosRender.Baked[64];

    static String id(Cat k) { return k.name().toLowerCase(Locale.ROOT); }
    public String pick(Cat k) { return pick.get(id(k)); }
    public Def def(Cat k) { Def d = CosLibrary.get(k, pick(k)); return d != null && k == Cat.CAPE && d.key().equals(Capes.KEY) && Capes.of(this) == null ? null : d; }
    public int size(Cat k) { return size.getOrDefault(id(k), 100); }
    public int mode(Cat k) { return Math.floorMod(mode.getOrDefault(id(k), 0), 3); }
    public int color(Cat k) { return color.getOrDefault(id(k), 0x8B5CF6) & 0xFFFFFF; }
    /** Kumpel für diese Kategorie; beim eigenen Outfit ohne Wahl der erste in der Liste. */
    public String friendOf(Cat k) { String n = friend.get(id(k)); if (n != null || !self) return n; List<String> l = Cosmetics.friends(); return l.isEmpty() ? null : l.getFirst(); }
    /** Land für die Flagge dieser Kategorie */
    public String land(Cat k) { String l = land.get(id(k)); return l != null ? l : land.getOrDefault("", "de"); }
    /** Eigene Lage {Seite, hoch, vor, drehen, neigen, kippen} oder null; bei anderen steht sie unter der Kategorie. */
    public int[] place(Cat k) { return place.isEmpty() ? null : place.get(self ? id(k) + "_" + pick(k) : id(k)); }
    public int weaponFor() { return self ? ModConfig.get().cosWeaponFor : weaponFor; }
    /** Was die Elytra ersetzt: 0 = nichts (normale Elytra), 1 = Flügel, 2 = Umhang. Fehlt das eine, nimmt es das andere. */
    int elytra() { int e = self ? ModConfig.get().cosElytra : elytra; if (e == 0) return 0; Def b = def(Cat.BACK); boolean w = b != null && b.wings(), c = def(Cat.CAPE) != null; return e == 1 ? w ? 1 : c ? 2 : 0 : c ? 2 : w ? 1 : 0; }
}
