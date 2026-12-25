package dev.pvputils.cos;

import dev.pvputils.config.ModConfig;
import dev.pvputils.cos.CosLibrary.Cat;
import dev.pvputils.cos.CosLibrary.Def;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/** Auswahl und Einstellungen der eigenen Cosmetics; findet auch das Outfit anderer Spieler mit der Mod. */
public final class Cosmetics {
    private Cosmetics() {}
    public static final String[] FIRST = {"Alles", "Nur Begleiter", "Nichts"}, MODES = {"Original", "Eigene", "Regenbogen"}, ELYTRA = {"Normal", "Flügel", "Umhang"}, WEAPONS = {"Schwerter", "+ Äxte", "+ Mace"};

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

    public static String land(Cat k) { return me().land(k); }
    public static void land(Cat k, String code) { c().cosLand.put(id(k), code); c().cosLand.put("", code); }

    // ------------------------------------------------------------ Platzieren
    /** Höchstens 1 Block (64 Viertel-Pixel) und eine halbe Drehung */
    public static final int MOVE = 64, TURN = 180;
    /** Punkt, um den gedreht wird: {Höhe, nach vorne} */
    private static double[] pivot(Cat k) { return switch (k) { case HEAD -> new double[]{31, 0}; case FACE -> new double[]{28, 2}; case BACK -> new double[]{19, -2}; case CAPE -> new double[]{24, -2}; case PET -> new double[]{4, 0}; case TOTEM -> new double[]{8, 0}; case SHOULDER -> new double[]{24, 0, 5.9}; case ARMOR -> new double[]{22, 0, 6}; case TAIL -> new double[]{12.6, -2}; case SHOES -> new double[]{1, 0, 2}; default -> new double[]{0, 0}; }; }
    /** Der Begleiter darf weiter weg: 3 Blöcke. */
    public static int reach(Cat k) { return k == Cat.PET ? 3 : 1; }
    public static int place(Cat k, int i) { int[] p = me().place(k); return p == null ? 0 : p[i]; }
    public static void place(Cat k, int i, int v) {
        if (pick(k) == null) return;
        int[] p = c().cosPlace.computeIfAbsent(id(k) + "_" + pick(k), x -> new int[6]); int max = i < 3 ? MOVE : TURN; p[i] = Math.max(-max, Math.min(max, v));
        if (java.util.Arrays.stream(p).allMatch(x -> x == 0)) unplace(k);
    }
    public static boolean placed(Cat k) { return me().place(k) != null; }
    public static void unplace(Cat k) { c().cosPlace.remove(id(k) + "_" + pick(k)); }
    /** Lage als Matrix (Skin-Pixel, y nach oben, z nach vorne) oder null. size = Größe, die danach noch kommt und das Verschieben nicht ändern soll. */
    static org.joml.Matrix4f matrix(Cat k, int[] p, float size) {
        if (p == null) return null;
        double[] o = pivot(k); float q = .25f / size, x = o.length > 2 ? (float) o[2] : 0;
        return new org.joml.Matrix4f().translate(x - p[0] * q, p[1] * q + (float) o[0], p[2] * q + (float) o[1]).rotateY((float) Math.toRadians(p[3])).rotateX((float) Math.toRadians(p[4])).rotateZ((float) Math.toRadians(p[5])).translate(-x, (float) -o[0], (float) -o[1]);
    }
    /** Für die Konfig: kaputte Einträge raus, Werte in den erlaubten Bereich. */
    public static void cleanPlace(Map<String, int[]> m) {
        m.entrySet().removeIf(e -> { int[] p = e.getValue(); if (p == null || p.length != 6) return true; for (int i = 0; i < 6; i++) { int x = i < 3 ? MOVE : TURN; p[i] = Math.max(-x, Math.min(x, p[i])); }
            for (Cat k : Cat.values()) if (e.getKey().startsWith(id(k) + "_") && CosLibrary.get(k, e.getKey().substring(id(k).length() + 1)) != null) return java.util.Arrays.stream(p).allMatch(v -> v == 0); return true; });
    }

    /** Kumpel für diese Kategorie; ohne eigene Wahl der erste in der Liste. */
    public static String friendOf(Cat k) { return me().friendOf(k); }
    public static void friendOf(Cat k, String n) { if (n == null) c().cosFriendOf.remove(id(k)); else c().cosFriendOf.put(id(k), n); }
    /** Eingetragene Namen und Skin-Bilder aus dem Ordner. */
    public static List<String> friends() { List<String> l = new ArrayList<>(c().cosFriends); for (String f : fileCache()) if (l.stream().noneMatch(f::equalsIgnoreCase)) l.add(f); return l; }
    private static List<String> files = List.of(); private static long filesAt;
    private static List<String> fileCache() { long n = System.currentTimeMillis(); if (n - filesAt > 5000) { filesAt = n; files = CosSkins.files(); } return files; }

    /** Zeichner für eine Kategorie: Zeit, Farbe und Kumpel sind eingestellt. */
    public static Cos canvas(Cat k) { return canvas(me(), k); }
    static Cos canvas(Look l, Cat k) {
        Cos g = new Cos();
        g.t = System.currentTimeMillis() % 3_600_000L / 1000f + k.ordinal() * 1.37f; g.mode = l.mode(k); g.own = l.color(k); g.land = CosFlags.of(l.land(k)); g.who = CosSkins.friend(l.friendOf(k), l);
        return g;
    }

    // ------------------------------------------------------------ Wer trägt was?
    private static Look me; private static ModConfig from;
    /** Eigenes Outfit (auch wenn es ausgeschaltet ist). */
    public static Look me() { ModConfig c = c(); if (me == null || from != c || mine != c.cosPick) { var o = me == null ? null : me.original; me = new Look(c); me.original = o; from = c; mine = c.cosPick; } return me; }
    private static Map<String, String> mine;
    /** Sichtbares Outfit eines Spielers oder null. Andere nur, wenn sie die Mod haben, ihr Outfit teilen und nah genug sind. */
    static Look of(Entity e) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (e == null || mc.player == null) return null;
        if (e == mc.player) return on() ? me() : null;
        if (!c().syncShow || !(e instanceof PlayerEntity) || e.squaredDistanceTo(mc.gameRenderer.getCamera().getCameraPos()) > (double) c().syncRange * c().syncRange) return null;
        return dev.pvputils.sync.Sync.look(e.getUuid());
    }
    static Look of(int entityId) { MinecraftClient mc = MinecraftClient.getInstance(); return mc.world == null ? null : of(mc.world.getEntityById(entityId)); }

    /** Zufälliges Outfit: Hut oder Maske, Rücken oder Umhang, manchmal Aura und Begleiter. */
    public static void random() {
        Random r = new Random(); boolean wings = r.nextInt(3) > 0;
        pick(Cat.HEAD, r, r.nextInt(5) > 0); pick(Cat.FACE, r, r.nextInt(3) == 0); pick(Cat.BACK, r, wings); pick(Cat.CAPE, r, !wings); pick(Cat.AURA, r, r.nextInt(3) == 0); pick(Cat.PET, r, r.nextInt(2) == 0); pick(Cat.SHOULDER, r, r.nextInt(4) == 0); pick(Cat.ARMOR, r, r.nextInt(3) == 0); pick(Cat.TAIL, r, r.nextInt(4) == 0); pick(Cat.SHOES, r, r.nextInt(2) == 0); pick(Cat.TRAIL, r, r.nextInt(3) == 0);
    }
    private static void pick(Cat k, Random r, boolean on) { List<Def> l = CosLibrary.of(k).stream().filter(d -> !d.key().equals(Capes.KEY)).toList(); pick(k, on ? l.get(r.nextInt(l.size())).key() : null); }

    // ------------------------------------------------------------ Nachschwingen (Stoff, Zipfel, Laterne)
    private static float swing, side, vSwing, vSide, lastYaw; private static long at;
    /** Einmal pro Bild: Feder zieht Loses hinter der Bewegung her. */
    static void sway(MinecraftClient mc) {
        var p = mc.player; long now = System.nanoTime(); float dt = Math.min(.05f, (now - at) / 1e9f); at = now;
        if (p == null || dt <= 0) return;
        double vx = p.getX() - p.lastX, vy = p.getY() - p.lastY, vz = p.getZ() - p.lastZ, w = Math.toRadians(p.bodyYaw); float turn = net.minecraft.util.math.MathHelper.wrapDegrees(p.headYaw - lastYaw) / Math.max(dt, .004f); lastYaw = p.headYaw;
        float a = (float) Math.max(-14, Math.min(58, (-Math.sin(w) * vx + Math.cos(w) * vz) * 125 - vy * 30)), b = (float) Math.max(-34, Math.min(34, turn * .11 + (Math.cos(w) * vx + Math.sin(w) * vz) * 70));
        for (int i = 0; i < 2; i++) { float h = dt / 2; vSwing += ((a - swing) * 110 - vSwing * 11) * h; swing += vSwing * h; vSide += ((b - side) * 110 - vSide * 10) * h; side += vSide * h; }
    }
    /** Zustand des eigenen Spielers für die Bewegung eintragen. */
    static Cos state(Cos g, Look l, float walk, boolean flying) { l.move(g, walk, flying); g.swing = l.self ? swing : walk * 24; g.side = l.self ? side : 0; return g; }

    /** Wird dieses Item in der Hand als Waffen-Skin gezeigt? */
    static boolean weapon(Look l, ItemStack s) {
        return s.isIn(ItemTags.SWORDS) || l.weaponFor() >= 1 && s.isIn(ItemTags.AXES) || l.weaponFor() >= 2 && s.isOf(Items.MACE);
    }

    public static void tick(MinecraftClient mc) { CosWorld.tick(mc); }
    /** Für die Konfig: unbekannte Einträge entfernen. */
    public static void clean(Map<String, String> pick) { pick.entrySet().removeIf(e -> { for (Cat k : Cat.values()) if (id(k).equals(e.getKey())) return CosLibrary.get(k, e.getValue()) == null; return true; }); }
}
