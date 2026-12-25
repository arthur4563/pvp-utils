package dev.pvputils.cos;

import dev.pvputils.cos.Cos.Pose;
import dev.pvputils.cos.Cos.Who;
import dev.pvputils.cos.CosModel.Anim;
import dev.pvputils.fx.FxCanvas.Sp;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static dev.pvputils.cos.Cos.*;

/** Alle Cosmetics mit ihrer Bewegung. Die Modelle selbst entstehen in tools/cos. */
public final class CosLibrary {
    public interface Draw { void draw(Cos g); }
    /** Bewegung eines Modells: hängt von Zeit und Zustand in g ab */
    private interface Move { void pose(Cos g, String bone, Matrix4f m); }
    public enum Cat {
        HEAD("Kopf"), FACE("Gesicht"), BACK("Rücken"), CAPE("Umhang"), AURA("Aura"), PET("Begleiter"), WEAPON("Waffe"), TOTEM("Totem"), SKIN("Skin");
        public final String name; Cat(String n) { name = n; }
    }
    /** friend = benutzt den Skin vom Kumpel, wings = ersetzt auf Wunsch die Elytra */
    public record Def(Cat cat, String key, String name, boolean friend, boolean wings, Draw draw) {}
    private static final Map<Cat, List<Def>> ALL = new EnumMap<>(Cat.class);
    private static Cat cat;

    private CosLibrary() {}
    private static void add(String key, String name, boolean wings, Draw d) { ALL.computeIfAbsent(cat, c -> new ArrayList<>()).add(new Def(cat, key, name, key.startsWith("kumpel"), wings, d)); }
    private static void add(String key, String name, Draw d) { add(key, name, false, d); }
    /** Cosmetic aus einem Modell */
    private static void model(String key, String name, String model, Move mv) { add(key, name, g -> CosModel.draw(g, model, (b, m) -> mv.pose(g, b, m))); }
    private static void still(String key, String name) { add(key, name, g -> CosModel.draw(g, key, CosModel.REST)); }
    public static List<Def> of(Cat c) { return ALL.get(c); }
    public static Def get(Cat c, String key) { if (key != null) for (Def d : ALL.get(c)) if (d.key.equals(key)) return d; return null; }
    public static int count() { int n = 0; for (List<Def> l : ALL.values()) n += l.size(); return n; }

    private static float d(double deg) { return (float) Math.toRadians(deg); }

    static {
        // ------------------------------------------------ Kopf
        cat = Cat.HEAD;
        still("krone", "Königskrone");
        add("heiligenschein", "Heiligenschein", g -> { g.push().move(0, sin(g.t * 1.6) * .35, 0); CosModel.draw(g, "heiligenschein", (b, m) -> { m.rotateX(d(7 + g.swing * .12)).rotateZ(d(g.side * .12)).rotateY(b.equals("ring2") ? g.t * .5f : 0); }); g.floor(Sp.GLOW, 0, 36.6, 0, 9.5, 0, 0xFFD658, .38); g.pop(); });
        still("hoerner", "Dämonenhörner"); still("drachenhoerner", "Drachenhörner"); still("kopfhoerer", "Gaming-Headset"); still("snapback", "Snapback");
        model("beanie", "Beanie", "beanie", (g, b, m) -> { if (b.equals("pom")) m.rotateX(d(-g.swing * .5)).rotateZ(d(g.side * .5)); });
        model("zylinder", "Zylinder", "zylinder", (g, b, m) -> { if (b.equals("feder")) m.rotateX(d(-g.swing * .35 + sin(g.t * 1.7) * 2)); });
        still("kabuto", "Samurai-Helm");
        model("fuchsohren", "Fuchsohren", "fuchsohren", (g, b, m) -> { int s = b.equals("l") ? 1 : -1; m.rotateX(d(-g.swing * .25)).rotateZ(d(-s * twitch(g.t + (s > 0 ? 0 : 1.7)) * 16)); });
        model("weihnachten", "Weihnachtsmütze", "weihnachten", (g, b, m) -> { if (b.startsWith("z")) m.rotateX(d(-g.swing * .3)).rotateZ(d(g.side * .28 + sin(g.t * 1.5 - b.charAt(1) * .5) * 1.6)); });
        model("zauberhut", "Zauberhut", "zauberhut", (g, b, m) -> { if (b.startsWith("z")) m.rotateX(d(-g.swing * .28 + sin(g.t * 1.3 - b.charAt(1) * .6) * 1.4)).rotateZ(d(g.side * .25)); });

        // ------------------------------------------------ Gesicht
        cat = Cat.FACE;
        model("bandana", "Bandana", "bandana", (g, b, m) -> { if (!b.equals("h")) m.rotateX(d(Math.max(-6, g.swing * .9) + g.walk * 22 + sin(g.t * 2.3 + (b.equals("l") ? 0 : 1)) * (3 + g.walk * 7))).rotateZ(d(g.side * .5)); });
        still("sonnenbrille", "Sonnenbrille");
        model("kitsune", "Kitsune-Maske", "kitsune", (g, b, m) -> { if (!b.equals("h")) m.rotateX(d(g.swing * .8 + sin(g.t * 1.8 + (b.equals("l") ? 0 : .8)) * 3)).rotateZ(d(g.side * .8)); });
        still("oni", "Oni-Maske"); still("visier", "Tech-Visier");

        // ------------------------------------------------ Rücken
        cat = Cat.BACK;
        bird("engel", "Engelsflügel", null); bird("nachtfluegel", "Nachtflügel", null);
        bird("phoenix", "Phönixflügel", g -> { for (int k = 0; k < 9; k++) { float f = (g.t * .45f + r(k, 1)) % 1; g.bill(Sp.GLOW, (r(k, 2) - .5) * 38 + sin(f * 5 + k) * 2, 22 - f * 18, -5 - r(k, 3) * 5, .9 * (1 - f) + .15, mix(0xFFD25A, 0xFF5A14, f), sin(f * 3.14) * .9); } });
        for (String[] w : new String[][]{{"drache", "Drachenflügel"}, {"daemon", "Dämonenflügel"}}) wings(w[0], w[1], (g, b, m) -> { double s = slow(g, 1.25, 0), l = slow(g, 1.25, .7), k = g.flying ? .5 : 1 + g.walk * .7;
            switch (b) { case "a" -> m.rotateY(d(g.flying ? 6 + s * 4 : 34 + s * 7 * k)).rotateZ(d(g.flying ? -14 + s * 5 : s * 4 * k)); case "b" -> m.rotateZ(d(g.flying ? -4 : l * 4 * k)); case "c" -> m.rotateZ(d(g.flying ? 16 : -4 + l * 6 * k)); default -> { int i = b.charAt(1) - '0'; m.rotateZ(d((1.5 - i) * (g.flying ? 1.5 : -5 + slow(g, 1.25, 1.1) * 2.4 * k))); } } });
        wings("aether", "Ätherklingen", (g, b, m) -> { if (b.equals("a")) { m.rotateY(d(g.flying ? 8 : 26 + slow(g, 1, 0) * 5)); return; } int i = b.charAt(1) - '0'; float p = sin(g.t * 1.7 - i * .7); m.rotateZ(d((g.flying ? -i * 3 + 8 : 0) + p * 2.6)).translate(p * .55f + (g.flying ? 1.4f : 0), 0, sin(g.t * 1.1 + i) * .3f); });
        wings("mecha", "Mecha-Flügel", (g, b, m) -> { double s = slow(g, .9, 0); switch (b) { case "a" -> m.rotateY(d(g.flying ? 6 : 30 + s * 4)).rotateZ(d(s * 2)); case "b" -> m.rotateZ(d(g.flying ? 14 : s * 3)); default -> { int i = b.charAt(1) - '0'; double st = Math.max(0, sin(g.t * .7 - i * .35)); m.rotateZ(d(g.flying ? 16 - i * 2 : st * st * 7)).translate(0, (float) (-st * st * .5), 0); } } });
        add("spinne", "Spinnenbeine", g -> { CosModel.draw(g, "spinne_kern", CosModel.REST); spider(g, 0); g.push().scale(-1, 1, 1); spider(g, 2.1); g.pop(); });
        model("katana", "Katana", "katana", (g, b, m) -> { if (b.equals("band")) m.rotateX(d(g.swing * .9 + g.walk * 16 + sin(g.t * 2.1) * 3)).rotateZ(d(g.side * .6)); });
        still("klingen", "Zwillingsklingen");
        add("rucksack", "Rucksack", g -> { CosModel.draw(g, "rucksack", (b, m) -> { if (b.equals("laterne")) m.rotateX(d(g.swing * 1.1 + sin(g.t * 1.6) * 3)).rotateZ(d(g.side * 1.1 + sin(g.t * 1.1) * 2)); }); g.bill(Sp.GLOW, 4.9, 15.6, -5.4, 4.2 + sin(g.t * 9) * .2, 0xFFB43C, .4); });
        add("jetpack", "Jetpack", g -> { CosModel.draw(g, "jetpack", CosModel.REST); float p = g.flying ? 1 : .35f + g.walk * .45f; for (int s = -1; s <= 1; s += 2) { for (int k = 0; k < 7; k++) { float f = (g.t * 3.2f + k / 7f + (s > 0 ? .07f : 0)) % 1; g.bill(Sp.GLOW, 3.3 * s + (r(k, s + 5) - .5) * f, 10.2 - f * 9 * p, -4.7 + (r(k, s + 8) - .5) * f, (1.5 - f * .9) * (.6 + p * .5), mix(0xBFF0FF, 0x2C7CFF, f), (1 - f) * .9); } g.bill(Sp.GLOW, 3.3 * s, 10.2, -4.7, 1.1, 0xFFFFFF, .9); } });

        // ------------------------------------------------ Umhang (hängt Minecraft selbst an den Spieler, hier nur für die Vorschau)
        cat = Cat.CAPE;
        for (String[] c : new String[][]{{"nebula", "Nebula"}, {"aurora", "Polarlicht"}, {"magma", "Magma"}, {"void", "Void"}, {"sakura", "Sakura"}, {"ronin", "Ronin"}, {"deco", "Art déco"}, {"royal", "Royal"}, {"frost", "Frost"}, {"carbon", "Carbon"}, {"dusk", "Abendrot"}, {"kumpel", "Kumpel-Porträt"}})
            add(c[0], c[1], g -> g.push().move(0, 24, -2.7).rx(7 + g.walk * 34 + sin(g.t * 1.7) * 2 + g.swing * .4).cape(CosSkins.cape(c[0])).pop());

        // ------------------------------------------------ Aura (um die Füße, 16 Pixel = 1 Block)
        cat = Cat.AURA;
        add("runen", "Runenkreis", g -> { double p = .8 + .2 * sin(g.t * 1.8); g.floor(Sp.CIRCLE, 0, .4, 0, 19, g.t * 14, 0x9A6BFF, .85 * p).floor(Sp.RUNES, 0, .7, 0, 12.5, -g.t * 22, 0xD9C4FF, .7).floor(Sp.GLOW, 0, .25, 0, 23, 0, 0x6A3CFF, .3 * p); for (int k = 0; k < 8; k++) { float f = (g.t * .22f + r(k, 1)) % 1; double a = k * .785 + g.t * .24; g.bill(Sp.GLOW, sin(a) * 15, 1 + f * 22, cos(a) * 15, .55 * (1 - f) + .15, 0xC9B2FF, sin(f * 3.14) * .9); } });
        add("splitter", "Kristallsplitter", g -> { for (int k = 0; k < 6; k++) { double a = k * 60 + g.t * 26; g.push().ry(a).move(0, 17 + sin(g.t * 1.1 + k * 2.1) * 5, 15.5).ry(g.t * 40 + k * 70).rz(14).scale(k % 2 == 0 ? 1.15 : .75); CosModel.draw(g, "a_splitter", CosModel.REST); g.bill(Sp.GLOW, 0, 0, 0, 3.4, 0x8B5CF6, .35); g.pop(); } g.floor(Sp.GLOW, 0, .25, 0, 17, 0, 0x7A4CF0, .25); });
        add("glut", "Glut", g -> { for (int k = 0; k < 22; k++) { float f = (g.t * (.22f + r(k, 5) * .16f) + r(k, 1)) % 1; double a = r(k, 2) * 6.28 + f * 1.6, q = 6 + r(k, 3) * 10; g.bill(Sp.GLOW, sin(a) * q, f * 34, cos(a) * q, .35 + r(k, 4) * .5, mix(0xFFE08A, 0xFF4A14, f), cl(f * 6) * cl(2.2 - f * 2.2)); } g.floor(Sp.GLOW, 0, .25, 0, 18, 0, 0xFF6A1E, .3 + .06 * sin(g.t * 5)); });
        add("blueten", "Kirschblüten", g -> { for (int k = 0; k < 18; k++) { float f = (g.t * .13f + r(k, 1)) % 1; double a = r(k, 2) * 6.28 + f * 4, q = 9 + r(k, 3) * 9; g.bill(Sp.PETAL, sin(a) * q, 36 - f * 35, cos(a) * q, .9 + r(k, 4) * .5, g.t * .9 + k * 2, mix(0xFFD3E4, 0xFF9CC2, r(k, 5)), cl(f * 7) * cl(7 - f * 7) * .95); } });
        add("frost", "Eiskristalle", g -> { for (int k = 0; k < 16; k++) { float f = (g.t * .12f + r(k, 1)) % 1; double a = r(k, 2) * 6.28 + f * 2, q = 8 + r(k, 3) * 10; g.bill(Sp.SNOW, sin(a) * q, 36 - f * 35, cos(a) * q, .8 + r(k, 4) * .9, g.t * .5 + k, 0xD8F2FF, cl(f * 7) * cl(7 - f * 7) * .9); } g.floor(Sp.SHOCK, 0, .3, 0, 15, g.t * 6, 0x9ADFFF, .35); });

        // ------------------------------------------------ Begleiter (steht im Nullpunkt, schaut nach vorne)
        cat = Cat.PET;
        add("drache", "Kleiner Drache", g -> { float f = sin(g.t * 5.2); g.push().move(0, 6 + f * -.7, 0); CosModel.draw(g, "p_drache", (b, m) -> { if (b.startsWith("fluegel")) { int s = b.endsWith("l") ? 1 : -1; m.rotateZ(d(s * (f * 30 + 8))).rotateY(d(-s * cos(g.t * 5.2) * 12)); } else if (b.startsWith("schwanz")) { int i = b.charAt(7) - '0'; m.rotateY(d(sin(g.t * 2 - i * .7) * 12)).rotateX(d(sin(g.t * 5.2 - i * .6) * 4)); } else if (b.startsWith("bein")) m.rotateX(d(34 + sin(g.t * 5.2) * 5)); else if (b.equals("hals")) m.rotateX(d(-f * 3)); else if (b.equals("kopf")) m.rotateX(d(f * 3)).rotateY(d(look(g.t) * 16)); }); g.pop(); });
        add("fuchs", "Fuchs", g -> CosModel.draw(g, "p_fuchs", (b, m) -> { double w = g.t * 11, k = g.walk * 34; switch (b) { case "bein_vl", "bein_hr" -> m.rotateX(d(sin(w) * k)); case "bein_vr", "bein_hl" -> m.rotateX(d(-sin(w) * k)); case "koerper" -> m.translate(0, Math.abs(sin(w)) * .4f * g.walk, 0); case "kopf" -> m.rotateY(d(look(g.t) * 22 * (1 - g.walk))).rotateX(d(sin(g.t * 1.4) * 2)); case "ohr_l" -> m.rotateZ(d(-twitch(g.t) * 18)); case "ohr_r" -> m.rotateZ(d(twitch(g.t + 2.3f) * 18)); default -> m.rotateY(d(sin(g.t * 2.2 - (b.charAt(b.length() - 1) - '0') * .55) * 13)).rotateX(d(g.walk * -8)); } }));
        add("eule", "Eule", g -> { float f = sin(g.t * 9) * g.walk; g.push().move(0, 5.5 * g.walk + f * -.5, 0); CosModel.draw(g, "p_eule", (b, m) -> { if (b.startsWith("fluegel")) { int s = b.endsWith("l") ? 1 : -1; m.rotateZ(d(s * (g.walk * 58 + f * 40 + Math.max(0, sin(g.t * .8)) * 3))); } else if (b.equals("kopf")) m.rotateY(d(look(g.t) * 52 * (1 - g.walk * .8))).rotateZ(d(look(g.t + 3) * 7)); else if (b.equals("koerper")) m.rotateX(d(g.walk * 16)); }); g.pop(); });
        add("drohne", "Drohne", g -> { g.push().move(sin(g.t * .9) * .5, 5 + sin(g.t * 1.9) * .7, 0).rx(g.walk * 14).rz(sin(g.t * 1.2) * 3); CosModel.draw(g, "p_drohne", (b, m) -> { if (b.startsWith("rotor")) m.rotateY(g.t * 31 * (b.endsWith("l") ? 1 : -1)); else if (b.equals("auge")) { boolean z = g.t % 4.2 < .13; m.translate(look(g.t) * .35f, 0, 0).scale(1, z ? .15f : 1, 1); } }); g.bill(Sp.GLOW, 0, 6, 3.4, 3.4, 0x3CE0FF, .3); g.pop(); });
        add("geist", "Laternengeist", g -> { g.push().move(0, 4.5 + sin(g.t * 1.7) * .9, 0).rx(g.walk * 12); CosModel.draw(g, "p_geist", (b, m) -> { if (b.startsWith("zipfel")) m.rotateX(d(14 * g.walk + sin(g.t * 2.6 + b.charAt(6)) * 10)); else if (b.equals("laterne")) m.rotateX(d(sin(g.t * 1.9) * 9 - g.walk * 10)).rotateZ(d(sin(g.t * 1.4) * 6)); else if (b.startsWith("arm")) m.rotateX(d(sin(g.t * 1.7) * 5)); }); g.bill(Sp.GLOW, 2.6, 3.1, 2.8, 4.4 + sin(g.t * 8) * .2, 0xFFB43C, .45).bill(Sp.GLOW, 0, 7, 0, 7, 0x8CD8FF, .2); g.pop(); });
        add("kumpel", "Mini-Kumpel", g -> { float w = sin(g.t * 9) * 42 * g.walk, i = sin(g.t * 1.6) * 2; g.push().scale(.42).doll(g.who, new Pose().arms(-w + i, w - i).legs(w, -w).out(4 + Math.abs(i))).pop(); });

        // ------------------------------------------------ Waffe (Griff im Nullpunkt, Klinge nach oben)
        cat = Cat.WEAPON;
        for (String[] w : new String[][]{{"katana", "Katana"}, {"runen", "Runenklinge"}, {"drache", "Drachenklinge"}, {"frost", "Frostklinge"}, {"energie", "Energieklinge"}})
            add(w[0], w[1], g -> { CosModel.draw(g, "w_" + w[0], CosModel.REST); if (w[0].equals("energie")) for (int k = 0; k < 5; k++) g.bill(Sp.GLOW, 0, 3.6 + k * 3.1, 0, 2.5 + sin(g.t * 20 + k) * .08, 0x3CC8FF, .42); });

        // ------------------------------------------------ Totem (16 hoch, in der Hand)
        cat = Cat.TOTEM;
        add("kumpel", "Kumpel-Figur", g -> { CosModel.draw(g, "t_podest", CosModel.REST); g.push().move(0, 1.8, 0).scale(.45).doll(g.who, new Pose().arms(sin(g.t * 1.6) * 3, -sin(g.t * 1.6) * 3).out(7)).pop(); });
        add("kumpel_gold", "Kumpel-Statue", g -> { CosModel.draw(g, "t_podest", CosModel.REST); g.push().move(0, 1.8, 0).scale(.45).doll(new Who(CosSkins.gold(g.who.skin()), g.who.slim()), new Pose().arms(-8, 158).out(9)).pop(); for (int k = 0; k < 3; k++) { float f = (g.t * .5f + r(k, 1)) % 1; g.bill(Sp.SPARK, (r(k + (int) (g.t * .5f + r(k, 1)) * 7, 2) - .5) * 8, 3 + r(k + (int) (g.t * .5f + r(k, 1)) * 7, 3) * 12, 2.6, 1.3 * sin(f * 3.14), .4, 0xFFF0B8, .9); } });
        add("herz", "Herz des Lebens", g -> { double q = Math.pow(Math.max(0, sin(g.t * 3.6)), 6) * .09 + Math.pow(Math.max(0, sin(g.t * 3.6 - .9)), 6) * .05; CosModel.draw(g, "t_herz", (b, m) -> { if (b.equals("herz")) m.scale((float) (1 + q)); else m.rotateY(g.t * .8f); }); g.bill(Sp.GLOW, 0, 7.6, -1, 9.5, 0xFF2A4E, .26 + q * 2); });
        add("ei", "Drachenei", g -> { float w = twitch(g.t * .8f) * 5; CosModel.draw(g, "t_ei", (b, m) -> { if (b.equals("ei")) m.rotateZ(d(w * sin(g.t * 26))); }); g.bill(Sp.GLOW, 0, 7, -1, 9, 0xA04CFF, .22 + .08 * sin(g.t * 2)); });

        // ------------------------------------------------ Skin (macht CosSkins)
        cat = Cat.SKIN;
        add("kumpel_hand", "Hand vom Kumpel", g -> {}); add("kumpel_skin", "Skin vom Kumpel", g -> {});
    }

    // ------------------------------------------------------------ Bewegung

    private static void wings(String key, String name, Move mv) { add(key, name, true, g -> pair(g, key, mv)); }
    /** Rechter Flügel und sein Spiegelbild. */
    private static void pair(Cos g, String model, Move mv) { Anim a = (b, m) -> mv.pose(g, b, m); CosModel.draw(g, model, a); g.push().scale(-1, 1, 1); CosModel.draw(g, model, a); g.pop(); }
    /** Ruhiges Atmen, beim Laufen etwas schneller; lag = Verzögerung der äußeren Glieder. */
    private static float slow(Cos g, double speed, double lag) { return sin(g.t * speed * (g.flying ? 2.1 : 1) - lag); }
    /** Feder-Flügel: angelegt im Stehen, weit offen beim Gleiten, die Spitzen kommen immer etwas später. */
    private static void bird(String key, String name, Draw extra) {
        add(key, name, true, g -> { double s = slow(g, 1.35, 0), l = slow(g, 1.35, .75), e = slow(g, 1.35, 1.4), k = 1 + g.walk * .8;
            pair(g, key, (q, b, m) -> { if (g.flying) switch (b) { case "a" -> m.rotateY(d(5 + s * 4)).rotateZ(d(-18 + s * 6)); case "b" -> m.rotateZ(d(-6 + l * 4)); default -> m.rotateZ(d(24 + e * 4)); }
                else switch (b) { case "a" -> m.rotateY(d(33 + s * 6 * k)).rotateZ(d(6 + s * 4 * k)); case "b" -> m.rotateY(d(4 + l * 4 * k)).rotateZ(d(l * 3 * k)); default -> m.rotateY(d(6 + e * 6 * k)).rotateZ(d(-14 + e * 5 * k)); } });
            if (extra != null) extra.draw(g); });
    }
    /** Vier Beine einer Seite: tasten im Stehen einzeln herum, krabbeln beim Laufen, strecken sich beim Gleiten nach hinten. off = Versatz der Seite. */
    private static void spider(Cos g, double off) {
        CosModel.draw(g, "spinne", (b, m) -> {
            int k = b.charAt(1) - '0'; double t = g.t + off, slow = t * 1.5 - k * 1.1, run = g.t * 11 + k * Math.PI * .5 + off * 1.5, w = g.walk, tap = Math.max(0, sin(t * .9 + k * 1.9) - .82) * 5.5;
            switch (b.charAt(0)) {
                case 'a' -> m.rotateY(d(g.flying ? 34 - k * 4 : sin(slow * .8) * 4 + sin(run) * 9 * w + g.swing * .25)).rotateZ(d(g.flying ? 16 - k * 12 + sin(slow) * 2 : sin(slow) * 4.5 + sin(run + 1.2) * 9 * w + tap * 15));
                case 'b' -> m.rotateZ(d(g.flying ? 44 + sin(slow - .6) * 3 : sin(slow - .8) * 6 + sin(run + .4) * 11 * w - tap * 18));
                default -> m.rotateZ(d(g.flying ? 18 : sin(slow - 1.5) * 7 + sin(run - .4) * 9 * w + Math.max(0, tap * sin(g.t * 24)) * 16));
            }
        });
    }
    /** Kurzes Zucken alle paar Sekunden (0..1). */
    private static float twitch(double t) { double p = t % 4.6; return p < .5 ? Math.abs(sin(p * 12.6)) * (float) (1 - p * 2) : 0; }
    /** Schaut sich ruhig um: hält eine Richtung, dreht dann weich weiter (-1..1). */
    private static float look(double t) { double p = t / 2.6; int i = (int) Math.floor(p); float f = cl((p - i) * 3.2); f = f * f * (3 - 2 * f); return (r(i, 3) * 2 - 1) * f + (r(i - 1, 3) * 2 - 1) * (1 - f); }
}
