package dev.pvputils.cos;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import dev.pvputils.cos.Cos.Kind;
import net.minecraft.util.Identifier;
import org.joml.Vector3f;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Flaggen aller Länder: Bilder aus einem Atlas (tools/cos/flags.py), gezeichnet als wehender Stoff. */
public final class CosFlags {
    private CosFlags() {}
    public record Land(String code, String name) {}
    public static final List<Land> ALL = new ArrayList<>();
    /** 96x64 pro Land, 16 nebeneinander */
    public static final Identifier FLAGS = Identifier.of("pvputils", "textures/cos/flags.png"), TALL = Identifier.of("pvputils", "textures/cos/flags_cape.png");
    public static final int COLS = 16, W = 96, H = 64;
    static {
        try (var in = new InputStreamReader(CosFlags.class.getResourceAsStream("/assets/pvputils/cos_flags.json"), StandardCharsets.UTF_8)) {
            for (JsonElement e : JsonParser.parseReader(in).getAsJsonArray()) { JsonArray a = e.getAsJsonArray(); ALL.add(new Land(a.get(0).getAsString(), a.get(1).getAsString())); }
        } catch (Exception e) { ALL.add(new Land("de", "Deutschland")); }
    }
    public static int rows() { return (ALL.size() + COLS - 1) / COLS; }
    /** Nummer zum Länder-Kürzel, unbekannt = Deutschland */
    public static int of(String code) { int de = 0; for (int i = 0; i < ALL.size(); i++) { String c = ALL.get(i).code; if (c.equals(code)) return i; if (c.equals("de")) de = i; } return de; }
    public static boolean has(String code) { return code != null && ALL.stream().anyMatch(l -> l.code.equals(code)); }

    interface Spot { Vector3f at(float a, float b); }
    /** Flagge als Netz: a = 0..1 von links nach rechts, b = 0..1 von oben nach unten im Bild; tall = hochkant. Beide Seiten zeigen das Bild richtig herum von vorne. */
    static void cloth(Cos g, boolean tall, float a0, float a1, float b0, float b1, int na, int nb, Spot f) {
        int i = g.land, r = rows(); float cw = 1f / COLS, ch = 1f / r, ex = .5f / (COLS * (tall ? 80 : W)), ey = .5f / (r * (tall ? 128 : H)), u = i % COLS * cw, v = i / COLS * ch; Identifier id = tall ? TALL : FLAGS;
        Vector3f[][] p = new Vector3f[na + 1][nb + 1]; for (int x = 0; x <= na; x++) for (int y = 0; y <= nb; y++) p[x][y] = g.m.transformPosition(f.at(x / (float) na, y / (float) nb));
        Vector3f out = g.m.transformDirection(new Vector3f(0, 0, -1));
        for (int x = 0; x < na; x++) for (int y = 0; y < nb; y++) {
            float s0 = a0 + (a1 - a0) * x / na, s1 = a0 + (a1 - a0) * (x + 1) / na, t0 = b0 + (b1 - b0) * y / nb, t1 = b0 + (b1 - b0) * (y + 1) / nb;
            g.quad(id, Kind.LIT, p[x][y], p[x + 1][y], p[x][y + 1], p[x + 1][y + 1], u + ex + s0 * (cw - 2 * ex), v + ey + t0 * (ch - 2 * ey), u + ex + s1 * (cw - 2 * ex), v + ey + t1 * (ch - 2 * ey), out);
        }
    }
    /** Fahne an einer Stange im Nullpunkt (Oberkante): weht nach +x, beim Laufen nach hinten. */
    static void wave(Cos g, float w, float h, double lag) { wave(g, w, h, lag, false); }
    /** flip = Bild umgedreht, damit es von der anderen Seite richtig herum ist */
    static void wave(Cos g, float w, float h, double lag, boolean flip) {
        float t = g.t, s = 1 + g.walk * .5f;
        cloth(g, false, flip ? 1 : 0, flip ? 0 : 1, 0, 1, g.far ? 6 : 12, g.far ? 2 : 5, (a, b) -> { float k = a * a * (3 - 2 * a) * .6f + a * .4f, z = (Cos.sin(t * 4.1 - a * 5.4 + b * .7 + lag) * 1.05f + Cos.sin(t * 6.7 - a * 9 - b * 1.3 + lag) * .34f) * k * w * .085f * s; return new Vector3f(a * w * .97f, -b * h - a * a * h * .10f * (1 - g.walk * .8f) + Cos.sin(t * 3.3 - a * 4 + lag) * k * h * .03f, z); });
    }
    /** Hochkantes Banner, oben fest; bleibt immer vor der Ebene z = 0, damit nichts durchsticht. */
    static void banner(Cos g, float w, float h, double lag) {
        float t = g.t; cloth(g, true, 0, 1, 0, 1, 5, 9, (a, b) -> new Vector3f((a - .5f) * w, -b * h, (Cos.sin(t * 2.6 - b * 3.6 + a * 1.1 + lag) * .7f + Cos.sin(t * 4.4 - b * 6 + lag) * .22f) * b * h * .05f + b * h * (.055f + b * g.walk * .22f)));
    }
    /** Kleine gerade Flagge (z. B. auf Wangen, Hut, Sockel): Mitte im Nullpunkt, schaut nach +z. */
    static void flat(Cos g, float w, float h) { cloth(g, false, 0, 1, 0, 1, 1, 1, (a, b) -> new Vector3f((a - .5f) * w, (.5f - b) * h, 0)); }
}
