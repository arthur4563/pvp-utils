package dev.pvputils.emote;

import dev.pvputils.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.option.Perspective;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Emotes: Bewegungen für den ganzen Körper, nur Optik. Bewegen, Kämpfen oder Schaden beendet sie sofort. */
public final class Emotes {
    private Emotes() {}
    public interface Anim { void pose(Frame f, float t); }
    /** time = Dauer in Sekunden, 0 = läuft weiter; fx: 0 nichts, 1 Noten, 2 Tränen, 3 Leuchten, 4 Herzen, 5 Funken */
    public record Emote(String key, String name, String group, float time, int fx, Anim anim) {
        /** Tänze laufen bei allen im selben Takt. */
        boolean dance() { return group.equals("Tänze"); }
    }
    public static final String[] GROUPS = {"Alle", "Tänze", "Gesten", "Akrobatik", "Ruhe"};
    public static final Map<String, Emote> ALL = new LinkedHashMap<>();
    public static Emote get(String key) { return key == null ? null : ALL.get(key); }
    private static String group;
    private static void add(String key, String name, double time, int fx, Anim a) { ALL.put(key, new Emote(key, name, group, (float) time, fx, a)); }

    // ------------------------------------------------------------ Rechnen
    private static float s(double v) { return (float) Math.sin(v); }
    private static float c(double v) { return (float) Math.cos(v); }
    private static final double PI = Math.PI;
    /** Weich von 0 nach 1 */
    private static float e(double v) { v = Math.max(0, Math.min(1, v)); return (float) (v * v * (3 - 2 * v)); }
    /** Schnappt zwischen -1 und 1 hin und her, bleibt an den Enden kurz stehen */
    private static float snap(double v, double hard) { return (float) Math.tanh(Math.sin(v) * hard); }
    private static float mix(double a, double b, double k) { return (float) (a + (b - a) * k); }
    /** Haltungen im Takt: p = Zeit in Schlägen, jede Zeile {vorne, Seite, innen}; quick = wie schnell gewechselt wird */
    private static float[] beats(double p, double quick, float[][] l) { int n = l.length, i = Math.floorMod((int) Math.floor(p), n); float k = e((p - Math.floor(p)) * quick); float[] a = l[Math.floorMod(i - 1, n)], b = l[i], o = new float[a.length]; for (int j = 0; j < o.length; j++) o[j] = mix(a[j], b[j], k); return o; }

    static {
        final float[] D = {0, 5, 0}, V = {90, 0, 0}, S = {108, 0, 58}, K = {158, 14, 36}, H = {-18, 26, 0}, U = {172, 12, 0}, O = {0, 92, 0};
        // ------------------------------------------------ Tänze
        group = "Tänze";
        add("floss", "Floss", 0, 1, (f, t) -> { double p = t * 5.6; float a = snap(p, 2.2), b = snap(p / 2 + .8, 3); f.right(20 * b, 34 * a + 4, 0).left(-20 * b, -34 * a + 4, 0).torso(3, 10 * a, 9 * a); f.x = 1.5f * a; f.legs(0, 5 + 5 * a, 0, 5 - 5 * a).head(0, -8 * a, -5 * a); });
        add("griddy", "Griddy", 0, 1, (f, t) -> { double p = t * 7.4; float a = s(p), h = Math.abs(c(p)), g = e((t % 3.4 - 2.3) * 5) * (1 - e((t % 3.4 - 3.1) * 5)); f.legs(34 * Math.max(0, a) - 8, 4 + 7 * Math.max(0, a), 34 * Math.max(0, -a) - 8, 4 + 7 * Math.max(0, -a)).torso(8 - g * 12, 5 * a, 12 * a); float sw = 42 * s(p); f.right(mix(sw + 12, 150, g), mix(8, 8, g), mix(0, 40, g)).left(mix(sw + 12, 150, g), mix(8, 8, g), mix(0, 40, g)).head(-4 + 4 * h, 0, 9 * a); f.up(1.6 * h); });
        add("moonwalk", "Moonwalk", 0, 1, (f, t) -> { double p = t * 4.2; float a = snap(p, 1.4); f.legs(24 * a, 1, -24 * a, 1).torso(9, 0, 6 * a).right(152, 6, 34).left(-14 - 16 * a, 10, 0).head(16, 0, 0); f.z = 5 * s(t * .9); f.root(0, 88, 0); });
        add("macarena", "Macarena", 0, 1, (f, t) -> { double p = t * 2.4; int b = Math.floorMod((int) Math.floor(p), 16); float w = b >= 10 && b < 14 ? s(p * PI * 2) : 0; float[] r = beats(p, 3, new float[][]{V, V, V, V, S, S, K, K, H, H, H, H, H, H, U, D}), l = beats(p, 3, new float[][]{D, V, V, V, V, S, S, K, K, H, H, H, H, H, U, D}); f.right(r[0], r[1], r[2]).left(l[0], l[1], l[2]).torso(2, 12 * w, 10 * w); f.x = 1.3f * w; f.head(0, 0, 4 * s(p * PI)); f.legs(0, 5, 0, 5); if (b == 14) f.up(4 * s((p % 1) * PI)); });
        add("roboter", "Roboter", 0, 1, (f, t) -> { double p = t * 2.2; float[] r = beats(p, 3.6, new float[][]{{90, 0, 0}, {90, 0, 60}, {0, 90, 0}, {150, 0, 0}, {30, 0, 0}, {90, 40, 0}, {0, 20, 0}, {90, 0, 0}}), l = beats(p, 3.6, new float[][]{{0, 0, 0}, {90, 0, 0}, {90, 0, 0}, {30, 0, 0}, {150, 0, 0}, {0, 90, 0}, {90, 0, 0}, {-40, 0, 0}}), h = beats(p, 4, new float[][]{{0, 40, 0}, {0, 0, 0}, {0, -40, 0}, {-15, 0, 0}, {15, 0, 0}, {0, 30, 0}, {0, -30, 0}, {0, 0, 15}}), k = beats(p + .5, 4, new float[][]{{0, 0, 15}, {0, 0, -15}, {15, 0, 0}, {0, 0, 0}}); f.right(r[0], r[1], r[2]).left(l[0], l[1], l[2]).head(h[0], h[1], h[2]).torso(k[0], k[1], k[2]); });
        add("reiter", "Reiter-Tanz", 0, 1, (f, t) -> { double p = t * 6.9; float h = Math.abs(s(p)), a = s(p), g = e((t % 7.2 - 3.6) * 4) * (1 - e((t % 7.2 - 7) * 6)); f.legs(16 + 18 * Math.max(0, a), 12, 16 + 18 * Math.max(0, -a), 12).torso(10, 4 * a, 0); f.right(mix(72 + 14 * h, 166 + 12 * s(p * 1.4), g), mix(0, 16 + 14 * c(p * 1.4), g), mix(28, 0, g)).left(72 + 14 * h, 0, 30).head(-4 + 7 * h, 0, 0); f.up(-1 + 2.2 * h); });
        add("shuffle", "Shuffle", 0, 1, (f, t) -> { double p = t * 6.6; float a = s(p), h = Math.abs(c(p)); f.legs(38 * a, 3, -38 * a, 3).right(-44 * a + 24, 8, 12).left(44 * a + 24, 8, 12).torso(8, 0, 8 * a).head(5 * h, 0, 0); f.up(1.8 * h - .8); });
        add("disco", "Disco", 0, 1, (f, t) -> { double p = t * 4.4; float k = .5f + .5f * snap(p, 2.6); f.right(mix(28, 0, k), mix(-34, 142, k), mix(20, 0, k)).left(-16, 30, 0).torso(2, mix(-9, 9, k), mix(14, -8, k)).head(mix(10, -14, k), mix(14, -26, k), 0); f.x = mix(1.2, -1.2, k); f.legs(0, mix(4, 14, k), 0, mix(14, 4, k)); });
        add("hiphop", "Hip-Hop", 0, 1, (f, t) -> { double p = t * 5.2; float a = s(p), h = Math.abs(s(p)), q = snap(p / 2, 3); f.right(58 + 34 * a, 14, 24).left(58 - 34 * a, 14, 24).torso(12 + 6 * h, 8 * q, 16 * a).head(12 * h, -14 * q, 6 * q).legs(12, 9, 12, 9); f.x = 1.6f * q; f.up(-1.4 * h - .4); });
        add("welle", "Arm-Welle", 0, 1, (f, t) -> { double p = t * 4.4; f.right(0, 90 + 30 * s(p), 0).left(0, 90 + 30 * s(p - 2.3), 0).torso(0, 9 * s(p - 1.1), 0).head(0, 16 * s(p - 1.1), 8 * s(p - 1.1)); f.x = -1.2f * s(p - 1.1); f.legs(0, 6, 0, 6); });
        add("twist", "Twist", 0, 1, (f, t) -> { double p = t * 6.4; float a = s(p), low = .5f + .5f * s(t * 1.5); f.torso(6 + 8 * low, 0, 30 * a).right(56 + 22 * a, 12, 8).left(56 - 22 * a, 12, 8).legs(10 + 12 * low + 8 * a, 8, 10 + 12 * low - 8 * a, 8).head(0, -22 * a, 0); f.yaw = -12 * a; f.up(-2.2 * low); });
        add("kasatschok", "Kasatschok", 0, 1, (f, t) -> { double p = t * 6; float a = snap(p, 1.3); f.right(84, 0, 62).left(78, 0, 62).legs(8 + 76 * a, 6, 8 - 76 * a, 6).torso(-4, 0, 6 * a).head(-6, 0, 0); });
        add("cancan", "Cancan", 0, 1, (f, t) -> { double p = t * 5; float a = s(p); f.legs(100 * Math.max(0, a), 4, 100 * Math.max(0, -a), 4).right(10, 72, 0).left(10, 72, 0).torso(-7 * Math.abs(a), 0, 6 * a).head(-4, -8 * a, 0); f.up(1.6 * Math.abs(a)); });
        add("ente", "Ententanz", 0, 1, (f, t) -> { double p = t * 1.15; int b = Math.floorMod((int) Math.floor(p), 4); float w = s(p * PI * 8), k = e((p % 1) * 4.5); float[][] q = {{96, 4, 10 + 14 * w, 0}, {20, 62 + 26 * w, 0, 0}, {-20, 26, 0, 1}, {78, 0, 22 + 16 * w, 0}}; float[] o = q[(b + 3) % 4], n = q[b]; float h = mix(o[3], n[3], k); f.arms(mix(o[0], n[0], k), mix(o[1], n[1], k), mix(o[2], n[2], k)).torso(8 * h, 14 * w * h, 14 * w * h).legs(14, 9, 14, 9).head(-4, 0, 7 * w); f.x = 1.6f * w * h; f.up(-.4 - 1.2 * h); });
        add("gitarre", "Luftgitarre", 0, 1, (f, t) -> { double p = t * 7; float a = s(p * 2), h = .5f + .5f * s(p); f.left(66 + 7 * s(p / 2), 44 + 6 * s(p / 2), 0).right(34 + 20 * a, 6, 46).torso(-14 + 7 * h, 8, -14).head(10 + 24 * h, 12, 0).legs(14, 14, -12, 14); });
        add("dj", "DJ", 0, 1, (f, t) -> { double p = t * 6.2; float h = Math.abs(s(p)); f.left(150, 16, 14).right(58 + 9 * s(p * 2), 10, 18 + 16 * s(p)).torso(10, 0, 10 * s(p / 2)).head(12 * h, 10, 12).legs(0, 8, 6 * h, 8); });
        add("headbang", "Headbang", 0, 1, (f, t) -> { double p = t * 8.4; float h = .5f + .5f * s(p); f.right(168, 14, 0).left(30, 14, 20).torso(10 + 20 * h, 0, 0).head(-10 + 52 * h, 0, 0).legs(16, 9, -14, 9); });
        add("walzer", "Walzer", 0, 1, (f, t) -> { double p = t * 3.1; f.right(84, 24, 16).left(72, 62, 0).torso(-4, 7 * s(p), 0).head(-6, -14, 6 * s(p)).legs(14 * s(p), 4, -14 * s(p), 4); f.yaw = t * 78 % 360; f.x = 4 * s(p / 2); f.z = 4 * c(p / 2); f.up(.8 + .8 * s(p * 2)); });
        add("breakdance", "Breakdance", 0, 1, (f, t) -> { double p = t * 5; f.root(-80, t * 400 % 360, 0); f.legs(62 + 26 * s(p), 34, 62 + 26 * s(p + 2), 34).arms(30, 74, 0).torso(16, 0, 0).head(20, 0, 0); f.up(-8.4); });
        add("kopfkreisel", "Headspin", 0, 1, (f, t) -> { double p = t * 3; f.pivot = 16; f.root(180, t * 460 % 360, 0); f.legs(18 * s(p), 38 + 14 * s(p * 1.3), -18 * s(p), 38 + 14 * s(p * 1.3)).arms(0, 62, 0); f.up(.4); });

        // ------------------------------------------------ Gesten
        group = "Gesten";
        add("dab", "Dab", 1.9, 0, (f, t) -> { float k = e(t * 7); f.right(8 * k, 128 * k, 0).left(100 * k, 0, 64 * k).head(36 * k, -34 * k, 10 * k).torso(12 * k, 14 * k, -8 * k).legs(0, 9 * k, 0, 5 * k); });
        add("sechssieben", "Six Seven", 0, 0, (f, t) -> { double p = t * 7.6; float a = snap(p, 1.5); f.right(72 + 24 * a, 14, 0).left(72 - 24 * a, 14, 0).torso(-3, 5 * a, 0).head(-4, 0, 9 * a).legs(0, 5, 0, 5); });
        add("winken", "Winken", 2.6, 0, (f, t) -> { float k = e(t * 5); f.right(6, (150 + 20 * s(t * 11)) * k, 0).left(0, 6, 0).head(-4 * k, -8 * k, 7 * k).torso(0, -4 * k, 0); });
        add("klatschen", "Klatschen", 0, 0, (f, t) -> { float a = Math.abs(s(t * 9)); f.arms(80, 0, 6 + 24 * a).head(4 * a, 0, 0).torso(3, 0, 0); });
        add("siuu", "Siuu", 2.9, 5, (f, t) -> { float j = e((t - .18) * 1.45), up = t < .2 || t > .92 ? 0 : s((t - .2) / .72 * PI), l = e((t - .82) * 8), d = e(t * 7) * (1 - e((t - .16) * 9)); f.root(0, 360 * j, 0); f.right(mix(170 * up, -26, l), mix(14, 40, l), 0).left(mix(170 * up, -26, l), mix(14, 40, l), 0).torso(16 * d - 7 * l, 0, 0).head(-16 * l, 0, 0).legs(mix(24 * d, 0, l), 24 * l, mix(24 * d, 0, l), 24 * l); if (up > 0) f.up(17 * up); });
        add("facepalm", "Facepalm", 2.6, 0, (f, t) -> { float k = e(t * 5), n = s(t * 7) * e((t - .6) * 4) * (1 - e((t - 2) * 4)); f.right(136 * k, 6, 42 * k).left(0, 6, 0).head(26 * k, 9 * n, 0).torso(10 * k, 0, 0); });
        add("salutieren", "Salutieren", 2.4, 0, (f, t) -> { float k = e(t * 6); f.right(128 * k, 30 * k, 52 * k).left(0, 2, 0).head(-5 * k, 0, 0).torso(-4 * k, 0, 0); });
        add("verbeugen", "Verbeugen", 2.2, 0, (f, t) -> { float k = e(t * 2.6) * (1 - e((t - 1.4) * 2)); f.right(56 * k, 0, 62 * k).left(-34 * k, 26 * k, 0).torso(58 * k, 0, 0).head(16 * k, 0, 0).legs(0, 2, -10 * k, 2); });
        add("achselzucken", "Keine Ahnung", 2, 0, (f, t) -> { float k = e(t * 6) * (1 - e((t - 1.6) * 5)); f.arms(46 * k, 52 * k, 0).head(4 * k, 0, 17 * k).torso(-3 * k, 0, 0); });
        add("lachen", "Lachen", 3.4, 0, (f, t) -> { float a = Math.abs(s(t * 13)), k = e(t * 4), w = e((t - 1.4) * 2) * (1 - e((t - 2.8) * 3)); f.arms(58 * k, 0, 52 * k).torso((mix(-12, 34, w) + 6 * a) * k, 0, 0).head((mix(-22, 10, w) + 7 * a) * k, 0, 4 * s(t * 5)).legs(10 * w, 4, 0, 4); });
        add("weinen", "Weinen", 0, 2, (f, t) -> { float a = s(t * 15) * .6f + s(t * 4) * .4f; f.arms(140, 6, 40 + 2 * a).torso(20 + 3 * a, 0, 0).head(30 + 3 * a, 4 * s(t * 2), 0).legs(6, 2, -4, 2); });
        add("nachdenken", "Nachdenken", 0, 0, (f, t) -> { f.right(132 + 3 * s(t * 5), 0, 38).left(66, 0, 70).head(6 + 3 * s(t * 1.2), 12 * s(t * .8), 10).torso(3, 4, 0).legs(0, 4, 8, 4); });
        add("ja", "Ja", 1.7, 0, (f, t) -> f.head(20 * s(t * 11) * (1 - e((t - 1.2) * 3)) + 4, 0, 0).arms(0, 5, 0));
        add("nein", "Nein", 1.8, 0, (f, t) -> { float k = 1 - e((t - 1.3) * 3); f.head(2, 34 * s(t * 11) * k, 0).right(76 * k * e(t * 6), 0, 16 * s(t * 11)).left(0, 5, 0); });
        add("zeigen", "Zeigen", 2.2, 0, (f, t) -> { float k = e(t * 8); f.right(90 * k + 5 * s(t * 9) * k, 0, 0).left(-14 * k, 26 * k, 0).torso(5 * k, 0, 10 * k).head(0, 0, 0).legs(10 * k, 3, -10 * k, 3); });
        add("muskeln", "Muskeln", 0, 0, (f, t) -> { float a = snap(t * 3.2, 2); f.right(16, 122 + 20 * a, 0).left(16, 122 - 20 * a, 0).torso(-5, 10 * a, 0).head(-4, -26 * a, 0).legs(0, 11, 0, 11); });
        add("jubeln", "Jubeln", 0, 5, (f, t) -> { float h = Math.abs(s(t * 6.4)); f.arms(168, 16 + 14 * s(t * 12.8), 0).head(-14, 0, 0).legs(0, 4 + 12 * h, 0, 4 + 12 * h); f.up(6.5 * h); });
        add("herz", "Herz", 0, 4, (f, t) -> { float a = s(t * 3.4); f.arms(0, 158 + 3 * a, 0).torso(0, 7 * a, 0).head(-6, 0, 7 * a).legs(0, 4, 0, 4); f.x = -a; });
        add("kuss", "Luftkuss", 2.2, 4, (f, t) -> { float k = e(t * 6), g = e((t - .7) * 5); f.right(mix(134, 88, g) * k, mix(0, 10, g), mix(40, 0, g) * k).left(0, 6, 0).head(mix(8, -8, g) * k, 0, 9 * g).torso(mix(0, 9, g), 0, 8 * g); });
        add("tpose", "T-Pose", 0, 0, (f, t) -> { f.arms(0, 90, 0); f.up(.4 + .4 * s(t * 2)); });
        add("zombie", "Zombie", 0, 0, (f, t) -> { float a = s(t * 3.6); f.right(88 + 7 * a, 0, 4).left(88 - 7 * a, 0, 4).torso(8, 9 * a, 0).head(12, 8 * s(t * 1.7), 18).legs(18 * a, 3, -18 * a, 3); });
        add("arme", "Arme verschränkt", 0, 0, (f, t) -> f.right(64, 0, 64).left(56, 0, 66).torso(-4, 0, 0).head(-4 + 2 * s(t * 1.6), 14 * s(t * .7), 0).legs(0, 7, 0, 7));

        // ------------------------------------------------ Akrobatik
        group = "Akrobatik";
        add("salto", "Rückwärtssalto", 1.35, 0, (f, t) -> { float d = e(t * 6) * (1 - e((t - .2) * 8)), k = Math.max(0, Math.min(1, (t - .24f) / .74f)), u = s(k * PI), l = e((t - .95) * 9) * (1 - e((t - 1.1) * 6)); f.pivot = 14; f.root(-360 * mix(k, e(k), .6), 0, 0); f.arms(mix(-40 * d, 158, u), 10, 0).legs(26 * d + 62 * u + 18 * l, 3, 26 * d + 62 * u + 18 * l, 3).torso(22 * d + 24 * u + 16 * l, 0, 0).head(8 * u, 0, 0); if (k > 0 && k < 1) f.up(23 * u); });
        add("vorsalto", "Vorwärtssalto", 1.35, 0, (f, t) -> { float d = e(t * 6) * (1 - e((t - .2) * 8)), k = Math.max(0, Math.min(1, (t - .24f) / .74f)), u = s(k * PI), l = e((t - .95) * 9) * (1 - e((t - 1.1) * 6)); f.pivot = 14; f.root(360 * mix(k, e(k), .6), 0, 0); f.arms(mix(-30 * d, 70, u), 10, 20 * u).legs(26 * d + 74 * u + 18 * l, 3, 26 * d + 74 * u + 18 * l, 3).torso(22 * d + 40 * u + 16 * l, 0, 0).head(16 * u, 0, 0); if (k > 0 && k < 1) f.up(23 * u); });
        add("rad", "Rad schlagen", 1.5, 0, (f, t) -> { float a = e(t * 6), k = Math.max(0, Math.min(1, (t - .15f) / 1.05f)), z = 1 - e((t - 1.2) * 5), u = s(k * PI); f.pivot = 14; f.root(0, 0, 360 * e(k)); f.arms(0, 168 * a * z, 0).legs(0, 34 * a * z, 0, 34 * a * z); f.x = -14 * s(k * PI * 2) * .6f; f.up(6.5 * u * u - 2 * a * z * (1 - u)); });
        add("handstand", "Handstand", 0, 0, (f, t) -> { f.pivot = 17; f.root(180, 0, 3 * s(t * 1.8)); f.arms(180, 5, 0).legs(7 * s(t * 1.4), 4 + 5 * s(t * 1.1), -7 * s(t * 1.4), 4 + 5 * s(t * 1.1)).head(-28, 0, 0); f.up(.2); });
        add("liegestuetze", "Liegestütze", 0, 0, (f, t) -> { float k = .5f - .5f * c(t * 4.4); f.pivot = 0; f.root(mix(63, 77, k), 0, 0); f.arms(mix(63, 77, k), mix(3, 62, k), 0).head(-34, 0, 0).legs(0, 2, 0, 2); f.up(2.9); f.z = -10; });
        add("situps", "Sit-ups", 0, 0, (f, t) -> { float k = e(.5 - .5 * c(t * 3.4)); f.root(-90, 0, 0); f.legs(26, 5, 26, 5).torso(74 * k, 0, 0).arms(150, 10, 34).head(12 * k, 0, 0); f.up(-10); });
        add("hampelmann", "Hampelmann", 0, 0, (f, t) -> { float k = .5f - .5f * c(t * 9.5); f.arms(0, 8 + 156 * k, 0).legs(0, 2 + 26 * k, 0, 2 + 26 * k).head(-3, 0, 0); float h = Math.abs(s(t * 9.5)); f.up(3 * h - 12 + 12 * c(Math.toRadians(2 + 26 * k))); });
        add("spagat", "Spagat", 0, 0, (f, t) -> { float k = e(t * 2.4); f.legs(86 * k, 2, -86 * k, 2).arms(0, 92 * k + 5 * s(t * 2) * k, 0).head(-6 * k, 0, 0); });
        add("hase", "Hasenhüpfen", 0, 0, (f, t) -> { float h = Math.abs(s(t * 5.4)); f.arms(78 - 12 * h, 0, 8).legs(26 * h + 8, 3, 26 * h + 8, 3).torso(14 - 10 * h, 0, 0).head(-10, 0, 0); f.up(8 * h - .4); });

        // ------------------------------------------------ Ruhe
        group = "Ruhe";
        add("sitzen", "Hinsetzen", 0, 0, (f, t) -> { f.legs(86, 7, 86, 7).arms(-24, 16, 0).torso(-8 + s(t * 1.3), 0, 0).head(2 + 2 * s(t * 1.1), 14 * s(t * .5), 0); f.up(-10); });
        add("meditieren", "Meditieren", 0, 3, (f, t) -> { f.legs(78, 34, 78, 34); f.leg[0][2] = f.leg[1][2] = 62; f.arms(44, 26, 0).head(4, 0, 0); f.up(-1.4 + 1.3 * s(t * 1.5)); });
        add("chillen", "Chillen", 0, 0, (f, t) -> { f.root(-90, 0, 0); f.arms(166, 16, 40).legs(14, -5, 4, 2).torso(6, 0, 0).head(16, 10 * s(t * .6), 0); f.leg[0][0] = 15 + 5 * s(t * 2.4); f.up(-10); });
        add("schlafen", "Schlafen", 0, 0, (f, t) -> { f.root(-90, 0, 0); f.arms(24 + 2 * s(t * 1.2), 5, 22).legs(0, 4, 0, 4).torso(2 + 1.5 * s(t * 1.2), 0, 0).head(6, 10, 0); f.up(-8.6); });
        add("umfallen", "Umfallen", 3.6, 0, (f, t) -> { float k = e(t * 1.9), b = Math.abs(s((t - .55) * 9)) * Math.max(0, 1 - (t - .55f) * 2.2f) * (t > .55 ? 1 : 0); f.root(-90 * k + 7 * b, 0, 0); f.arms(30 * s(t * 12) * (1 - k), 20 + 50 * k, 0).legs(4 * k, 7 * k, -2, 7 * k).head(-10 * (1 - k), 0, 0); f.up(-8.4 * k); });
        add("fliegen", "Superheld", 0, 5, (f, t) -> { float w = s(t * 2.2); f.root(72, 0, 5 * w); f.right(176, 2, 0).left(-6, 8, 0).legs(-4 + 5 * s(t * 5), 1, 4 - 5 * s(t * 5), 1).head(-58, 0, 0); f.up(5 + 2 * w); });
    }

    // ------------------------------------------------------------ Wer macht gerade was?

    public static final class Play { public final Emote emote; final long start = System.currentTimeMillis(); long stop; final float yaw; final Vec3d pos; Play(Emote e, float yaw, Vec3d pos) { emote = e; this.yaw = yaw; this.pos = pos; } }
    private static final Map<Integer, Play> PLAYS = new HashMap<>();
    private static final long BLEND = 190;
    private static Perspective before;
    public static Play of(int entity) { return PLAYS.isEmpty() ? null : PLAYS.get(entity); }
    public static boolean busy() { return !PLAYS.isEmpty(); }
    public static float yaw(Play p) { return p.yaw; }
    /** 0..1: weich hinein und wieder heraus */
    public static float weight(Play p) { long n = System.currentTimeMillis(); float in = (n - p.start) / (float) BLEND, out = p.stop == 0 ? 1 : 1 - (n - p.stop) / (float) BLEND; return e(Math.min(in, out)); }
    public static float time(Play p) { return p.emote.dance() ? clock() : (System.currentTimeMillis() - p.start) / 1000f; }
    /** Gemeinsame Uhr, damit Tänze bei allen gleich laufen */
    public static float clock() { return System.currentTimeMillis() % 600_000 / 1000f; }
    public static Frame frame(Emote m, float t) { Frame f = new Frame(); m.anim.pose(f, t); f.y += f.ground(); return f; }

    /** Eigenes Emote starten (nochmal dasselbe = beenden). Gibt einen Hinweis zurück, wenn es gerade nicht geht. */
    public static String play(MinecraftClient mc, Emote m) {
        var p = mc.player; if (p == null || m == null) return null; Play cur = of(p.getId());
        if (cur != null && cur.stop == 0 && cur.emote == m) { stop(mc); return null; }
        if (p.hurtTime > 0 || !p.isOnGround() || p.isGliding() || p.hasVehicle() || p.isTouchingWater() || p.isSpectator() || moving(mc)) return "Emotes gehen nur im Stehen.";
        PLAYS.put(p.getId(), new Play(m, p.bodyYaw, p.getEntityPos()));
        if (ModConfig.get().emoteCam && mc.options.getPerspective().isFirstPerson()) { before = mc.options.getPerspective(); mc.options.setPerspective(Perspective.THIRD_PERSON_FRONT); }
        dev.pvputils.sync.Sync.emote(m.key); return null;
    }
    public static void stop(MinecraftClient mc) {
        if (mc.player == null) return; Play p = of(mc.player.getId()); if (p == null || p.stop != 0) return;
        p.stop = System.currentTimeMillis(); camera(mc); dev.pvputils.sync.Sync.emote("");
    }
    private static void camera(MinecraftClient mc) { if (before != null) { if (mc.options.getPerspective() == Perspective.THIRD_PERSON_FRONT) mc.options.setPerspective(before); before = null; } }
    private static boolean moving(MinecraftClient mc) { var o = mc.options; return o.forwardKey.isPressed() || o.backKey.isPressed() || o.leftKey.isPressed() || o.rightKey.isPressed() || o.jumpKey.isPressed() || o.sneakKey.isPressed(); }

    private record Mail(UUID id, String key) {}
    private static final java.util.concurrent.ConcurrentLinkedQueue<Mail> MAIL = new java.util.concurrent.ConcurrentLinkedQueue<>();
    /** Vom Dienst: jemand startet ("dab") oder beendet ("") ein Emote. */
    public static void receive(UUID id, String key) { if (MAIL.size() < 200) MAIL.add(new Mail(id, key)); }

    public static void tick(MinecraftClient mc) {
        if (mc.world == null || mc.player == null) { PLAYS.clear(); MAIL.clear(); before = null; return; }
        for (Mail m; (m = MAIL.poll()) != null; ) {
            if (!(mc.world.getPlayerByUuid(m.id) instanceof AbstractClientPlayerEntity p) || p == mc.player) continue;
            Emote e = get(m.key); Play cur = of(p.getId());
            if (e == null) { if (cur != null && cur.stop == 0) cur.stop = System.currentTimeMillis(); }
            else if (ModConfig.get().syncShow && ModConfig.get().syncEmotes && !p.isInvisible()) PLAYS.put(p.getId(), new Play(e, p.bodyYaw, p.getEntityPos()));
        }
        if (PLAYS.isEmpty()) return; long n = System.currentTimeMillis();
        for (var it = PLAYS.entrySet().iterator(); it.hasNext(); ) {
            var en = it.next(); Play q = en.getValue();
            if (!(mc.world.getEntityById(en.getKey()) instanceof AbstractClientPlayerEntity p)) { it.remove(); continue; }
            if (q.stop != 0) { if (n - q.stop > BLEND) it.remove(); continue; }
            boolean me = p == mc.player;
            // Die Figur darf nie anders aussehen, als sie getroffen werden kann, sobald es ernst wird
            boolean serious = p.hurtTime > 0 || p.handSwinging || p.isUsingItem() || p.isSneaking() || p.isGliding() || p.hasVehicle() || p.isDead() || p.isInvisible() || p.getEntityPos().squaredDistanceTo(q.pos) > (me ? .04 : .09) || me && (moving(mc) || mc.options.attackKey.isPressed() || mc.options.useKey.isPressed());
            if (serious || q.emote.time > 0 && n - q.start > q.emote.time * 1000 - BLEND) { if (me) stop(mc); else q.stop = n; }
        }
    }
    /** Fürs Rad: gespeicherte Auswahl ohne unbekannte Namen */
    public static List<Emote> wheel() { List<Emote> l = new ArrayList<>(); for (String k : ModConfig.get().emoteWheel) if (ALL.containsKey(k)) l.add(ALL.get(k)); return l; }
}
