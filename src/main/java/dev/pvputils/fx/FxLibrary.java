package dev.pvputils.fx;

import dev.pvputils.fx.FxCanvas.Sp;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

import static dev.pvputils.fx.FxCanvas.*;

/** Alle eigenen Pop- und Kill-Effekte. */
public final class FxLibrary {
    public interface Fx { void draw(FxCanvas g); }
    public record Snd(SoundEvent s, float pitch, float vol) {}
    /** key bleibt immer gleich (wird gespeichert). fx null = echter Minecraft-Blitz. */
    public record Def(String key, String name, float dur, int c1, int c2, Snd[] sounds, Fx fx) {}

    private static final List<Def> ALL = new ArrayList<>();
    private static final float TAU = 6.2831855f;

    private static Snd s(SoundEvent e, double pitch, double vol) { return new Snd(e, (float) pitch, (float) vol); }
    private static void add(String key, String name, double dur, int c1, int c2, Fx fx, Snd... snd) { ALL.add(new Def(key, name, (float) dur, c1, c2, snd, fx)); }

    static {
        add("blitz", "Blitz", 1, 0xBFD9FF, 0xFFFFFF, null);
        add("magie", "Magiekreis", 3.2, 0x8B5CF6, 0x22D3EE, FxLibrary::magic, s(SoundEvents.BLOCK_BEACON_ACTIVATE, 1.5, .8), s(SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, .8, 1));
        add("seele", "Aufsteigende Seele", 3.4, 0x9BE8FF, 0xFFFFFF, FxLibrary::soul, s(SoundEvents.ENTITY_ALLAY_AMBIENT_WITHOUT_ITEM, .6, 1), s(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, .7, 1));
        add("schwarzesloch", "Schwarzes Loch", 3, 0xFF8A1F, 0x8B2BFF, FxLibrary::blackHole, s(SoundEvents.ENTITY_WARDEN_HEARTBEAT, .5, 1), s(SoundEvents.BLOCK_PORTAL_TRIGGER, 1.9, .35));
        add("supernova", "Supernova", 2.2, 0xFFC23D, 0xFF3D6E, FxLibrary::nova, s(SoundEvents.ENTITY_GENERIC_EXPLODE.value(), 1.4, .7), s(SoundEvents.ITEM_TRIDENT_THUNDER.value(), 1.8, .4));
        add("sakura", "Sakura-Sturm", 3.6, 0xFFB3D1, 0xFF6FA8, FxLibrary::sakura, s(SoundEvents.BLOCK_CHERRY_LEAVES_BREAK, .8, 1), s(SoundEvents.ENTITY_BREEZE_WIND_BURST.value(), 1.4, .5));
        add("eis", "Eiszacken", 2.8, 0x8FE3FF, 0xFFFFFF, FxLibrary::ice, s(SoundEvents.BLOCK_AMETHYST_CLUSTER_PLACE, .6, 1), s(SoundEvents.BLOCK_GLASS_BREAK, 1.3, .7));
        add("schwerter", "Schwertregen", 3, 0xFFD166, 0xFF5D5D, FxLibrary::swords, s(SoundEvents.ITEM_TRIDENT_HIT_GROUND, .8, 1), s(SoundEvents.BLOCK_ANVIL_LAND, 1.8, .25));
        add("totenkopf", "Totenkopf", 2.8, 0x6BFF9E, 0x1E9E5A, FxLibrary::skull, s(SoundEvents.ENTITY_WITHER_AMBIENT, 1.4, .5), s(SoundEvents.PARTICLE_SOUL_ESCAPE.value(), .6, 1));
        add("galaxie", "Galaxie", 3.4, 0x7C6BFF, 0xFF7AD9, FxLibrary::galaxy, s(SoundEvents.BLOCK_BEACON_POWER_SELECT, .7, .8), s(SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, .6, 1));
        add("himmelsstrahl", "Himmelsstrahl", 2.8, 0xFFE28A, 0xFFFFFF, FxLibrary::ray, s(SoundEvents.BLOCK_BEACON_POWER_SELECT, 1.4, 1), s(SoundEvents.ENTITY_ILLUSIONER_CAST_SPELL, 1.3, .7));
        add("schmetterlinge", "Schmetterlinge", 3.8, 0x4FC3FF, 0xC77DFF, FxLibrary::butterflies, s(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.5, 1), s(SoundEvents.ENTITY_ALLAY_ITEM_GIVEN, 1.4, .6));
        add("matrix", "Matrix", 3, 0x3DFF7A, 0x0F9E46, FxLibrary::matrix, s(SoundEvents.BLOCK_BEACON_DEACTIVATE, 1.8, .7), s(SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), .6, .8));
        add("zerbersten", "Zerbersten", 2.4, 0xFF4B5C, 0xFFB057, FxLibrary::shatter, s(SoundEvents.BLOCK_GLASS_BREAK, .7, 1), s(SoundEvents.ENTITY_GENERIC_EXPLODE.value(), 1.9, .35));
        add("tornado", "Tornado", 3.2, 0xBFE9E4, 0x5CB8AE, FxLibrary::tornado, s(SoundEvents.ENTITY_BREEZE_WIND_BURST.value(), .7, 1), s(SoundEvents.ITEM_ELYTRA_FLYING, 1.6, .12));
        add("herzschlag", "Herzschlag", 2.8, 0xFF3D78, 0xFF9DBE, FxLibrary::heart, s(SoundEvents.ENTITY_WARDEN_HEARTBEAT, 1.3, 1), s(SoundEvents.ENTITY_PLAYER_LEVELUP, 1.6, .35));
        add("feuerwerk", "Neon-Feuerwerk", 2.9, 0xFF4FD8, 0x3DE8FF, FxLibrary::fireworks, s(SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 1, 1), s(SoundEvents.ENTITY_FIREWORK_ROCKET_TWINKLE, 1, 1));
        add("kroenung", "Krönung", 3.2, 0xFFC93D, 0xFFF0B0, FxLibrary::crown, s(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.3, .5), s(SoundEvents.BLOCK_BELL_USE, 1.4, .6));
        add("riss", "Dimensionsriss", 2.9, 0xC026FF, 0x35E0FF, FxLibrary::rift, s(SoundEvents.ENTITY_ENDERMAN_TELEPORT, .5, .8), s(SoundEvents.BLOCK_END_PORTAL_SPAWN, 1.8, .25));
        add("hologramm", "Hologramm", 2.8, 0x35E0FF, 0x4B7BFF, FxLibrary::hologram, s(SoundEvents.BLOCK_BEACON_ACTIVATE, 1.9, .7), s(SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), 1.4, .6));
        add("dna", "DNA-Helix", 3.2, 0x2DE2C5, 0xFF5FA2, FxLibrary::dna, s(SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 1.4, 1), s(SoundEvents.BLOCK_BREWING_STAND_BREW, 1.4, .8));
        add("lotus", "Lotusblüte", 3.4, 0xFF8FD0, 0xFFE3A8, FxLibrary::lotus, s(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, .8, 1), s(SoundEvents.BLOCK_BIG_DRIPLEAF_TILT_UP, .8, .8));
        add("polarlicht", "Polarlicht", 3.8, 0x4BFFB0, 0x9A6BFF, FxLibrary::aurora, s(SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, .5, 1), s(SoundEvents.ENTITY_ILLUSIONER_PREPARE_MIRROR, 1.5, .5));
        add("juwelen", "Juwelen-Fontäne", 2.8, 0x37E0FF, 0xFF4F7B, FxLibrary::gems, s(SoundEvents.BLOCK_AMETHYST_CLUSTER_BREAK, 1.2, 1), s(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.2, .5));
        add("mondnacht", "Mondnacht", 3.6, 0xFFF2B8, 0x7FA2FF, FxLibrary::moon, s(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, .5, 1), s(SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), .8, .7));
        add("klingen", "Klingen-Sturm", 1.8, 0xFF3B4E, 0xFFFFFF, FxLibrary::slashes, s(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.2, 1), s(SoundEvents.ITEM_TRIDENT_RETURN, 1.6, .7));
        add("ketten", "Seelenketten", 3, 0xB7C4D9, 0xFF3B4E, FxLibrary::chains, s(SoundEvents.BLOCK_CHAIN_PLACE, .6, 1), s(SoundEvents.BLOCK_CHAIN_BREAK, .5, 1));
        add("blasen", "Blasen", 3.4, 0x7FE3FF, 0xE6A8FF, FxLibrary::bubbles, s(SoundEvents.BLOCK_BUBBLE_COLUMN_UPWARDS_INSIDE, 1.2, 1), s(SoundEvents.ENTITY_PLAYER_SPLASH, 1.6, .3));
        add("phoenix", "Phönix", 3, 0xFF7A1F, 0xFFD23D, FxLibrary::phoenix, s(SoundEvents.ITEM_FIRECHARGE_USE, .7, 1), s(SoundEvents.ENTITY_PHANTOM_AMBIENT, 1.3, .7));
        add("energie", "Energiekugel", 2.6, 0x4B9BFF, 0xFFFFFF, FxLibrary::energy, s(SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, 1.7, .5), s(SoundEvents.BLOCK_CONDUIT_ACTIVATE, 1.6, 1));
    }

    private FxLibrary() {}

    public static List<Def> all() { return ALL; }
    public static Def get(String key) { for (Def d : ALL) if (d.key.equals(key)) return d; return null; }

    /** Punkt gleichmäßig auf einer Kugel. */
    private static Vector3f dir(int i, int n) {
        float y = 1 - 2 * (i + .5f) / n, q = (float) Math.sqrt(1 - y * y), a = i * 2.3999632f;
        return new Vector3f(cos(a) * q, y, sin(a) * q);
    }
    private static Quaternionf rot(float x, float y, float z) { return new Quaternionf().rotationXYZ(x, y, z); }
    /** Funken-Explosion, die abbremst und leicht fällt. */
    private static void burst(FxCanvas g, float t0, float y, float r, int count, float size, float life) {
        float q = (g.t - t0) / life;
        if (q < 0 || q > 1) return;
        int n = g.n(count);
        for (int i = 0; i < n; i++) {
            Vector3f d = dir(i, n); float k = out(q) * r * (.6f + .5f * g.r(i, 90));
            g.spark(d.x * k, Math.max(.05f, y + d.y * k - q * q * .7f), d.z * k, size * (1 - q * .6f), i + q * 3, g.col(g.r(i, 91)), 1 - q * q);
        }
    }

    // ------------------------------------------------------------ Effekte

    private static void magic(FxCanvas g) {
        float f = g.fade(.25f, .6f), k = back(g.seg(0, .5f)), up = out(g.seg(.35f, 1.3f));
        g.flat(Sp.GLOW, 0, .03f, 0, 2.1f * k, 0, g.c1, f * .45f);
        g.flat(Sp.CIRCLE, 0, .05f, 0, 1.75f * k, g.t * .7f, g.c1, f);
        g.flat(Sp.CIRCLE, 0, .06f, 0, 1.75f * k, g.t * .7f, 0xFFFFFF, f * .35f);
        for (int i = 0; i < 2; i++) g.flat(Sp.CIRCLE, 0, .1f + up * (1.1f + i * 1.15f), 0, (1.15f - i * .3f) * up, -g.t * (1 + i * .5f), g.col(.5f + i * .5f), f * up);
        g.pillar(0, 0, 0, 1.1f * k, 3.6f, g.c1, f * .35f);
        for (int i = 0, n = g.n(26); i < n; i++) {
            float a = i * 2.4f + g.t * .8f, y = (g.r(i, 1) + g.t * (.35f + .3f * g.r(i, 2))) % 1, q = 1.5f - y * .5f;
            g.billPart(Sp.RUNES, (int) (g.r(i, 3) * 16), 4, cos(a) * q, y * 2.8f, sin(a) * q, .15f, .15f, 0, g.col(y), f * sin(y * 3.14f));
        }
        burst(g, 2.35f, 1.2f, 2.4f, 34, .22f, .85f);
    }

    private static void soul(FxCanvas g) {
        float f = g.fade(.35f, .8f), y = .95f + in(g.seg(.3f, 3.4f)) * 3.2f + g.seg(0, 1) * .25f, open = out(g.seg(.3f, .9f)), flap = sin(g.t * 6.5f) * .45f;
        g.flat(Sp.RING, 0, .04f, 0, 1.3f * out(g.seg(0, .8f)), 0, g.c1, f * .7f);
        g.pillar(0, 0, 0, .55f, 4.4f, g.c1, f * .3f);
        g.bill(Sp.GLOW, 0, y, 0, 1.5f, g.c1, f * .45f);
        for (int k = -1; k <= 1; k += 2) g.wing(k, 0, y + .1f, 0, .95f * open, .62f - flap * .55f, .35f + flap * .4f, mix(g.c1, 0xFFFFFF, .25f), f * .85f);
        g.bill(Sp.GHOST, 0, y, 0, .95f, g.lite(.85f), f);
        g.flat(Sp.RING, 0, y + 1.05f + sin(g.t * 3) * .03f, 0, .34f, 0, 0xFFE28A, f * open);
        for (int i = 0, n = g.n(14); i < n; i++) {
            float t0 = .4f + g.r(i, 1) * 1.8f, q = (g.t - t0) / 1.6f; if (q < 0 || q > 1) continue;
            float a = g.r(i, 2) * TAU, d = .3f + g.r(i, 3) * .9f, sway = sin(q * 9 + i) * .25f;
            g.bill(Sp.FEATHER, cos(a) * d + sway, 2.3f + g.r(i, 4) - q * 2.1f, sin(a) * d, .2f, .2f, sway * 3 + i, g.lite(.7f), sin(q * 3.14f));
        }
        for (int i = 0, n = g.n(20); i < n; i++) { float q = (g.r(i, 5) + g.t * .5f) % 1, a = g.r(i, 6) * TAU; g.dot(cos(a) * .7f * (1 - q * .5f), q * 3.4f, sin(a) * .7f * (1 - q * .5f), .06f, g.c1, f * (1 - q)); }
    }

    private static void blackHole(FxCanvas g) {
        float y = 1.25f, grow = back(g.seg(0, .6f)), end = in(g.seg(2.15f, 2.45f)), k = grow * (1 - end), a = g.t * 2.2f;
        Vector3f u = new Vector3f(cos(a), sin(a) * .0f, sin(a)), v = new Vector3f(-sin(a), 0, cos(a)); Quaternionf tilt = rot(.38f, 0, .16f); tilt.transform(u); tilt.transform(v);
        if (k > .01f) {
            g.bill(Sp.GLOW, 0, y, 0, 2.3f * k, g.c2, .55f);
            for (int i = 0, n = g.n(60); i < n; i++) {   // Teilchen, die hineingezogen werden
                float q = (g.r(i, 1) + g.t * (.45f + .4f * g.r(i, 2))) % 1, rr = 2.7f * (1 - q) * (.7f + .3f * g.r(i, 3)) + .45f, w = g.r(i, 4) * TAU + q * 7;
                Vector3f p = tilt.transform(new Vector3f(cos(w) * rr, g.rs(i, 5) * .25f * (1 - q), sin(w) * rr)), p2 = tilt.transform(new Vector3f(cos(w - .22f) * (rr + .12f), 0, sin(w - .22f) * (rr + .12f)));
                g.beam(p.x * k, y + p.y * k, p.z * k, p2.x * k, y + p2.y * k, p2.z * k, .05f, g.col(q), cl(q * 4) * .9f);
            }
            g.plane(Sp.DISC, 0, y, 0, new Vector3f(u).mul(1.75f * k), new Vector3f(v).mul(1.75f * k), g.c1, 1);
            g.plane(Sp.DISC, 0, y, 0, new Vector3f(v).mul(1.4f * k), new Vector3f(u).mul(-1.4f * k), mix(g.c1, 0xFFFFFF, .5f), .7f);
            for (int i = 0; i < 4; i++) g.bill(Sp.GLOW, 0, y, 0, .82f * k, 0x000000, 1);
            g.bill(Sp.RING, 0, y, 0, .62f * k, g.lite(.6f), 1);
            g.bill(Sp.DISC, 0, y + .05f, 0, 1.15f * k, .42f * k, 0, g.c1, .55f);
        }
        float fl = g.seg(2.42f, 3); // Kollaps
        if (fl > 0) { g.bill(Sp.GLOW, 0, y, 0, 2.6f * (1 - fl), 0xFFFFFF, 1 - fl); g.bill(Sp.SHOCK, 0, y, 0, 3.2f * out(fl), g.c2, 1 - fl); g.flat(Sp.SHOCK, 0, .06f, 0, 3.4f * out(fl), 0, g.c1, 1 - fl); }
        burst(g, 2.42f, y, 2.6f, 36, .22f, .58f);
    }

    private static void nova(FxCanvas g) {
        float y = 1.1f, pre = g.seg(0, .35f), e = g.seg(.35f, 2.2f), a = 1 - e;
        if (e <= 0) {
            g.dot(0, y, 0, .3f + pre * .7f, g.c1, 1);
            for (int i = 0, n = g.n(26); i < n; i++) { Vector3f d = dir(i, n); float q = (1 - pre) * 1.9f; g.beam(d.x * q, y + d.y * q, d.z * q, d.x * (q + .35f), y + d.y * (q + .35f), d.z * (q + .35f), .05f, g.c1, pre); }
            return;
        }
        g.bill(Sp.GLOW, 0, y, 0, 3.4f * (1 - e * .6f), g.c1, a * a); g.bill(Sp.GLOW, 0, y, 0, 1.8f * a, 0xFFFFFF, cl(1.4f - e * 3));
        for (int i = 0, n = g.n(42); i < n; i++) {
            Vector3f d = dir(i, n); float o = out(e) * (2.2f + g.r(i, 1) * 1.1f), len = (1 - e) * 1.5f + .1f, in = Math.max(0, o - len);
            g.beam(Sp.PILLAR, d.x * o, y + d.y * o, d.z * o, d.x * in, y + d.y * in, d.z * in, .10f, g.col(g.r(i, 2)), a);
            g.dot(d.x * o, y + d.y * o, d.z * o, .10f, g.col(g.r(i, 2)), a);
        }
        g.bill(Sp.SHOCK, 0, y, 0, 3.1f * out(e), g.lite(.4f), a * a);
        for (int i = 0; i < 2; i++) { float q = g.seg(.35f + i * .22f, 1.6f + i * .3f); if (q > 0) g.flat(Sp.SHOCK, 0, .06f + i * .02f, 0, 3.9f * out(q), 0, g.col(i), 1 - q); }
        burst(g, .4f, y, 3.2f, 26, .26f, 1.7f);
    }

    private static void sakura(FxCanvas g) {
        float f = g.fade(.3f, .7f);
        g.flat(Sp.GLOW, 0, .03f, 0, 1.9f, 0, g.c1, f * .4f);
        for (int i = 0; i < 9; i++) { // Wind-Schleifen
            float a = i * .7f + g.t * 5, y = i * .3f + .1f, q = .55f + i * .11f;
            for (int k = 0; k < 6; k++) { float b = a + k * .26f, b2 = b + .28f; g.beam(cos(b) * q, y + k * .03f, sin(b) * q, cos(b2) * q, y + k * .03f + .03f, sin(b2) * q, .045f, g.lite(.6f), f * .4f * (k + 1) / 6f); }
        }
        for (int i = 0, n = g.n(90); i < n; i++) {
            float q = (g.r(i, 1) + g.t * (.28f + .2f * g.r(i, 2))) % 1, a = g.r(i, 3) * TAU + g.t * (4.2f - q * 2), rr = .45f + q * 1.5f + g.r(i, 4) * .35f, s = .085f + .06f * g.r(i, 5);
            Quaternionf r = rot(g.t * (2 + 3 * g.r(i, 6)) + i, a, g.t * 2.4f + i * 2);
            g.plane(Sp.PETAL, cos(a) * rr, .1f + q * 3 + sin(g.t * 3 + i) * .08f, sin(a) * rr, r.transform(new Vector3f(s, 0, 0)), r.transform(new Vector3f(0, -s, 0)), g.col(g.r(i, 7)), f * cl(q * 6) * cl((1 - q) * 3));
        }
        for (int i = 0, n = g.n(24); i < n; i++) { float a = g.r(i, 8) * TAU, d = .6f + g.r(i, 9) * 1.5f; g.flat(Sp.PETAL, cos(a) * d, .04f + i * .0006f, sin(a) * d, .1f, i, g.col(g.r(i, 10)), f * g.seg(.8f + g.r(i, 11), 1.6f + g.r(i, 11))); }
    }

    private static void ice(FxCanvas g) {
        float br = 1.85f, sh = g.seg(br, 2.8f), f = 1 - sh;
        g.flat(Sp.GLOW, 0, .03f, 0, 2.2f * out(g.seg(0, .5f)), 0, g.c1, .55f * f);
        g.flat(Sp.SNOW, 0, .05f, 0, 1.9f * out(g.seg(0, .6f)), .3f, g.lite(.5f), .8f * f);
        for (int i = 0; i < 15; i++) {
            boolean mid = i == 0; float a = i * 2.4f, d = mid ? 0 : .35f + (i % 3) * .42f, up = back(g.seg(i * .035f, i * .035f + .3f)), h = (mid ? 1.35f : 1.05f - (i % 3) * .24f + g.r(i, 1) * .2f) * up, lean = mid ? 0 : .22f + (i % 3) * .17f;
            if (up <= 0) continue;
            Vector3f ax = new Vector3f(cos(a) * sin(lean), cos(lean), sin(a) * sin(lean));
            if (sh <= 0) for (int k = 0; k < 2; k++) {
                float b = a + k * 1.5708f; Vector3f u = new Vector3f(cos(b), 0, sin(b)).mul(h * .42f);
                g.plane(Sp.SHARD, cos(a) * d + ax.x * h * .92f, ax.y * h * .92f, sin(a) * d + ax.z * h * .92f, u, new Vector3f(ax).mul(-h), mix(g.c1, 0xFFFFFF, .15f + k * .3f), .92f);
            } else for (int k = 0; k < 4; k++) { // zersplittern
                int id = i * 7 + k; float x = cos(a) * d + ax.x * h * k * .45f + g.rs(id, 2) * sh * 1.7f, y = ax.y * h * (.3f + k * .45f) + sh * 1.3f * g.r(id, 3) - sh * sh * 2.6f, z = sin(a) * d + ax.z * h * k * .45f + g.rs(id, 4) * sh * 1.7f, s = .2f;
                Quaternionf q = rot(sh * 7 * g.rs(id, 5), sh * 6 * g.rs(id, 6), id); g.plane(Sp.SHARD, x, Math.max(.05f, y), z, q.transform(new Vector3f(s, 0, 0)), q.transform(new Vector3f(0, s, 0)), g.lite(.3f), f);
            }
        }
        if (sh > 0) { g.bill(Sp.GLOW, 0, 1, 0, 1.9f * (1 - sh), g.lite(.5f), 1 - sh); g.flat(Sp.SHOCK, 0, .07f, 0, 3 * out(sh), 0, g.c1, f); }
        for (int i = 0, n = g.n(34); i < n; i++) { float q = (g.r(i, 7) + g.t * .35f) % 1, a = g.r(i, 8) * TAU + g.t * .5f, d = .4f + g.r(i, 9) * 1.7f; g.bill(Sp.SNOW, cos(a) * d, 2.8f * (1 - q), sin(a) * d, .1f, .1f, g.t + i, g.lite(.7f), sin(q * 3.14f) * g.fade(.4f, .6f)); }
    }

    private static void swords(FxCanvas g) {
        float gone = g.seg(2.3f, 3);
        g.flat(Sp.CIRCLE, 0, .04f, 0, 2.1f * out(g.seg(0, .4f)), g.t * .3f, g.c1, .55f * g.fade(.2f, .6f));
        for (int i = 0; i < 10; i++) {
            boolean big = i == 9; float t0 = big ? 1.05f : i * .09f, q = in(g.seg(t0, t0 + .28f)); if (g.t < t0) continue;
            float a = i / 9f * TAU, d = big ? 0 : 1.45f, s = big ? 1.25f : .72f, x = cos(a) * d, z = sin(a) * d, y = s * .72f + (1 - q) * 7 + gone * .8f; int c = big ? g.c2 : g.c1; float al = (1 - gone) * cl((g.t - t0) * 8);
            for (int k = 0; k < 2; k++) { float b = a + k * 1.5708f + (big ? g.t * .0f : 0); g.plane(Sp.SWORD, x, y, z, new Vector3f(cos(b), 0, sin(b)).mul(s), new Vector3f(big ? 0 : -cos(a) * .12f * s, -s, big ? 0 : -sin(a) * .12f * s), mix(c, 0xFFFFFF, .35f), al); }
            if (q < 1) g.beam(Sp.PILLAR, x, y + 2.6f, z, x, y, z, s * .28f, c, .9f);
            float im = g.seg(t0 + .28f, t0 + .75f);
            if (im > 0 && im < 1) { g.flat(Sp.SHOCK, x, .06f, z, (big ? 3.2f : .95f) * out(im), 0, c, 1 - im); g.dot(x, .15f, z, s * .8f * (1 - im), c, 1 - im);
                for (int k = 0; k < g.n(6); k++) { float b = k * 1.05f + i, o = out(im) * s * .9f; g.spark(x + cos(b) * o, .1f + sin(im * 3.14f) * .5f * s, z + sin(b) * o, .13f, k, c, 1 - im); } }
            if (gone > 0) for (int k = 0; k < g.n(5); k++) { float h = g.r(i * 9 + k, 1); g.dot(x + g.rs(i * 9 + k, 2) * .2f, h * s * 1.4f + gone * (1 + h), z + g.rs(i * 9 + k, 3) * .2f, .07f, c, sin(gone * 3.14f)); }
        }
    }

    private static void skull(FxCanvas g) {
        float in = back(g.seg(.1f, .55f)), f = g.fade(.15f, .7f), y = 1.45f + sin(g.t * 2.2f) * .06f + in(g.seg(1.9f, 2.8f)) * 1.1f, sh = g.t < .75f ? sin(g.t * 60) * .03f : 0, k = in * (1 + g.seg(2, 2.8f) * .35f);
        g.flat(Sp.CIRCLE, 0, .05f, 0, 1.6f * out(g.seg(0, .4f)), -g.t * .8f, g.c2, f * .9f);
        for (int i = 0, n = g.n(26); i < n; i++) { float q = (g.r(i, 1) + g.t * .42f) % 1, a = g.r(i, 2) * TAU + q * 1.6f, d = .5f + g.r(i, 3) * .8f + q * .3f; g.bill(Sp.SMOKE, cos(a) * d, .1f + q * 2.3f, sin(a) * d, .45f + q * .4f, .45f + q * .4f, i + q, mix(0x10131A, g.c2, .35f * g.r(i, 4)), f * .55f * sin(q * 3.14f)); }
        g.bill(Sp.GLOW, sh, y, 0, 1.7f * k, g.c1, f * .5f);
        g.bill(Sp.SKULL, sh, y, 0, .98f * k, g.lite(.55f), f);
        Vector3f r = g.right, u = g.up; float e = .32f * .98f * k, ey = .12f * .98f * k, pulse = .8f + .2f * sin(g.t * 14);
        for (int s = -1; s <= 1; s += 2) { float x = sh + r.x * s * e + u.x * ey, yy = y + r.y * s * e + u.y * ey, z = r.z * s * e + u.z * ey; g.bill(Sp.FLAME, x, yy + .08f * k, z, .17f * k, .26f * k * pulse, 0, g.c1, f * in); g.dot(x, yy, z, .17f * k, g.c1, f * in); }
        for (int i = 0, n = g.n(18); i < n; i++) { float q = (g.r(i, 5) + g.t * .6f) % 1, a = g.r(i, 6) * TAU; g.bill(Sp.FLAME, cos(a) * 1.35f, .15f + q * 1.1f, sin(a) * 1.35f, .13f * (1 - q), .22f * (1 - q), 0, g.col(q), f * (1 - q)); }
    }

    private static void galaxy(FxCanvas g) {
        float k = out(g.seg(0, 1)), end = in(g.seg(2.7f, 3.15f)), s = 2.5f * k * (1 - end) + .001f, a = -g.t * 1.1f - (1 - k) * 4, y = 1.3f; Quaternionf q = rot(.32f, 0, -.2f);
        for (int l = 0; l < 3; l++) { float b = a * (1 + l * .12f) + l * .5f; Vector3f u = q.transform(new Vector3f(cos(b), 0, sin(b)).mul(s * (1 - l * .16f))), v = q.transform(new Vector3f(-sin(b), 0, cos(b)).mul(s * (1 - l * .16f))); g.plane(Sp.GALAXY, 0, y + l * .05f, 0, u, v, l == 2 ? 0xFFFFFF : g.col(l), .95f - l * .2f); }
        g.bill(Sp.GLOW, 0, y, 0, .95f * k * (1 - end), g.c2, .7f); g.dot(0, y, 0, .42f * (1 - end), g.lite(.4f), 1);
        for (int i = 0, n = g.n(70); i < n; i++) { float rr = (.4f + g.r(i, 1) * 2.4f) * k * (1 - end), b = g.r(i, 2) * TAU + a * (1.6f - rr * .3f); Vector3f p = q.transform(new Vector3f(cos(b) * rr, g.rs(i, 3) * .3f, sin(b) * rr)); g.spark(p.x, y + p.y, p.z, .05f + .10f * g.r(i, 4) * (.6f + .4f * sin(g.t * 8 + i)), 0, g.lite(g.r(i, 5)), .9f); }
        float fl = g.seg(3.1f, 3.4f); if (fl > 0) { g.bill(Sp.SPARK, 0, y, 0, 3.2f * (1 - fl), 0xFFFFFF, 1); g.bill(Sp.SHOCK, 0, y, 0, 2.8f * out(fl), g.c1, 1 - fl); }
    }

    private static void ray(FxCanvas g) {
        float hit = g.seg(0, .16f), f = cl((g.dur - g.t) / .8f), w = .75f * (.9f + .1f * sin(g.t * 20)) * f + .02f;
        g.beam(0, 14, 0, 0, 14 - 14 * hit, 0, w * 1.7f, g.c1, .55f * f); g.beam(0, 14, 0, 0, 14 - 14 * hit, 0, w, g.c1, .9f * f); g.beam(0, 14, 0, 0, 14 - 14 * hit, 0, w * .4f, 0xFFFFFF, f);
        if (hit < 1) return;
        g.bill(Sp.GLOW, 0, .2f, 0, 2.3f * f, 1.2f * f, 0, g.c1, .7f * f);
        for (int i = 0; i < 3; i++) { float q = (g.t * .9f + i / 3f) % 1; g.flat(Sp.SHOCK, 0, .05f + i * .01f, 0, 2.9f * out(q), i, g.c1, (1 - q) * f); }
        for (int i = 0; i < 7; i++) { float q = (g.t * .7f + i / 7f) % 1; g.flat(i % 2 == 0 ? Sp.RING : Sp.CIRCLE, 0, q * 5, 0, .75f + .3f * sin(q * 3.14f), g.t * (i % 2 == 0 ? 2 : -2), g.lite(.4f), sin(q * 3.14f) * f * .8f); }
        for (int i = 0, n = g.n(44); i < n; i++) { float q = (g.r(i, 1) + g.t * (.5f + .5f * g.r(i, 2))) % 1, a = g.r(i, 3) * TAU + q * 2, d = .4f + g.r(i, 4) * 1.1f; g.spark(cos(a) * d, q * 4, sin(a) * d, .13f, 0, g.lite(g.r(i, 5)), sin(q * 3.14f) * f); }
    }

    private static void butterflies(FxCanvas g) {
        float f = g.fade(.2f, .8f);
        g.bill(Sp.GLOW, 0, 1, 0, 1.7f, g.c2, .4f * f * (1 - g.p));
        for (int i = 0, n = g.n(20); i < n; i++) {
            float t0 = g.r(i, 1) * .5f, q = cl((g.t - t0) / (g.dur - t0)); if (q <= 0) continue;
            float sp = 1.2f + g.r(i, 2), a = g.r(i, 3) * TAU + g.t * sp * (i % 2 == 0 ? 1 : -1), rr = .3f + out(cl(q * 1.6f)) * (.7f + 1.5f * g.r(i, 4)), y = .5f + out(cl(q * 1.3f)) * (.2f + 2.4f * g.r(i, 5)) + sin(g.t * 4 + i) * .16f, s = (.17f + .12f * g.r(i, 6)) * cl(q * 8);
            float x = cos(a) * rr, z = sin(a) * rr, h = a + (i % 2 == 0 ? 1.57f : -1.57f), fl = .02f + .95f * Math.abs(sin(g.t * 11 + i * 2)); // Flügelwinkel
            Vector3f fw = new Vector3f(cos(h), .35f, sin(h)).normalize(), sd = new Vector3f(-sin(h), 0, cos(h));
            for (int k = -1; k <= 1; k += 2) { Vector3f u = new Vector3f(sd).mul(k * cos(fl) * s).add(0, sin(fl) * s, 0); g.plane(Sp.BUTTERFLY, x + u.x * .95f, y + u.y * .95f, z + u.z * .95f, u, new Vector3f(fw).mul(-s), g.col(g.r(i, 7)), f); }
            g.bill(Sp.GLOW, x, y, z, s * 1.2f, g.col(g.r(i, 7)), f * .35f);
            for (int k = 1; k < 4; k++) { float b = a - k * .13f * (i % 2 == 0 ? 1 : -1) * sp; g.dot(cos(b) * rr, y - k * .05f, sin(b) * rr, .035f, g.c1, f * (1 - k / 4f)); }
        }
    }

    private static void matrix(FxCanvas g) {
        float f = g.fade(.2f, .5f), y = 1.1f;
        for (int i = 0, n = g.n(22); i < n; i++) {
            float a = i / (float) n * TAU, d = 1.05f + .55f * g.r(i, 1), sp = 1.7f + 1.6f * g.r(i, 2), head = 3.2f - (g.r(i, 3) * 3.2f + g.t * sp) % 4.2f;
            for (int k = 0; k < 9; k++) { float yy = head + k * .23f; if (yy < 0 || yy > 3.2f) continue; int gl = (int) (g.r(i * 13 + k, (int) (g.t * 7 + k)) * 16); g.billPart(Sp.GLYPHS, gl, 4, cos(a) * d, yy, sin(a) * d, .13f, .13f, 0, k == 0 ? 0xE8FFF0 : g.col(k / 9f), f * (1 - k / 9f)); }
        }
        for (int i = 0; i < 3; i++) { float s = (.32f + i * .2f) * back(g.seg(i * .12f, .6f + i * .12f)); boolean gl = g.r((int) (g.t * 14), i) > .86f; g.cube(gl ? .15f : 0, y, 0, s, s, s, rot(g.t * (1.1f - i * .8f), g.t * (1.3f - i * .5f), 0), g.col(i / 2f), f * .85f, false); }
        float sc = Math.abs((g.t * .9f) % 2 - 1); g.flat(Sp.RING, 0, .05f + sc * 2.4f, 0, 1.35f, 0, g.c1, f); g.flat(Sp.GLOW, 0, .05f + sc * 2.4f, 0, 1.35f, 0, g.c1, f * .3f);
    }

    private static final float[][] BODY = {{-.24f, .24f, 1.45f, 1.9f, -.24f, .24f}, {-.24f, .24f, .75f, 1.45f, -.12f, .12f}, {-.48f, -.24f, .75f, 1.45f, -.12f, .12f}, {.24f, .48f, .75f, 1.45f, -.12f, .12f}, {-.24f, 0, 0, .75f, -.12f, .12f}, {0, .24f, 0, .75f, -.12f, .12f}};
    private static void shatter(FxCanvas g) {
        float b = .42f, e = g.seg(b, 2.4f), tt = Math.max(0, g.t - b); int id = 0;
        if (e > 0) { float q = g.seg(b, 1); g.bill(Sp.GLOW, 0, 1, 0, 2.6f * (1 - q), g.c2, 1 - q); g.flat(Sp.SHOCK, 0, .05f, 0, 3 * out(q), 0, g.c1, 1 - q); }
        for (float[] p : BODY) for (float x = p[0] + .06f; x < p[1]; x += .12f) for (float y = p[2] + .06f; y < p[3]; y += .125f) for (float z = p[4] + .06f; z < p[5]; z += .12f) {
            id++;
            boolean hull = x < p[0] + .1f || x > p[1] - .1f || y < p[2] + .1f || y > p[3] - .1f || z < p[4] + .1f || z > p[5] - .1f;
            if (!hull || (g.amount < 1 && g.r(id, 9) > g.amount * .9f + .1f)) continue;
            if (e > 0 && id % 2 == 0 && g.amount <= 1) continue; // beim Fliegen reicht die Hälfte
            float vx = x * 3.4f + g.rs(id, 1) * 2.1f, vz = z * 4 + g.rs(id, 2) * 2.4f, vy = 1.6f + g.r(id, 3) * 3 + (y - .9f), nx = x + vx * out(cl(tt / 1.6f)) * .75f, nz = z + vz * out(cl(tt / 1.6f)) * .75f, ny = y + vy * tt - 5.2f * tt * tt;
            float bounce = ny < .06f ? Math.abs(sin(tt * 6 + id)) * .12f * (1 - e) : 0; ny = Math.max(.06f, ny) + bounce;
            float s = .062f * (1 - in(e)), glow = e > 0 ? 0 : .5f + .5f * sin(g.t * 40);
            g.cube(nx, ny, nz, s, s, s, e > 0 ? rot(tt * 6 * g.rs(id, 4), tt * 6 * g.rs(id, 5), 0) : new Quaternionf(), mix(g.col(y / 1.9f), 0xFFFFFF, e > 0 ? .5f * cl(1 - tt * 3) : glow), 1, true);
        }
        burst(g, b, 1, 2.6f, 30, .22f, 1.1f);
    }

    private static void tornado(FxCanvas g) {
        float f = g.fade(.35f, .7f), h = 3.6f * out(g.seg(0, .7f));
        for (int i = 0, n = g.n(17); i < n; i++) {
            float q = i / (float) n, y = q * h, rr = .22f + q * q * 1.45f, a = g.t * (9 - q * 4) + i * 1.7f, wx = sin(g.t * 3 + q * 3) * .22f * q, wz = cos(g.t * 2.6f + q * 3) * .22f * q;
            for (int k = 0; k < 13; k++) { float b = a + k * .36f, b2 = b + .38f; g.beam(wx + cos(b) * rr, y + k * .012f, wz + sin(b) * rr, wx + cos(b2) * rr, y + k * .012f + .012f, wz + sin(b2) * rr, .09f + q * .07f, g.col(g.r(i, 1)), f * .75f * sin(k / 13f * 3.14f)); }
        }
        for (int i = 0, n = g.n(26); i < n; i++) { float q = (g.r(i, 2) + g.t * .4f) % 1, a = g.r(i, 3) * TAU + g.t * 6, rr = .5f + q * q * 1.6f; g.cube(cos(a) * rr, q * h, sin(a) * rr, .045f, .045f, .045f, rot(g.t * 5 + i, g.t * 4, 0), mix(g.c2, 0x2B3A38, g.r(i, 4)), f * cl((1 - q) * 4), true); }
        for (int i = 0, n = g.n(14); i < n; i++) { float a = g.r(i, 5) * TAU + g.t * 3, q = (g.r(i, 6) + g.t * .8f) % 1; g.bill(Sp.SMOKE, cos(a) * (.4f + q), .15f, sin(a) * (.4f + q), .4f + q * .35f, .3f + q * .2f, i, g.lite(.4f), f * .5f * (1 - q)); }
    }

    private static void heart(FxCanvas g) {
        float bt = g.t < 1.5f ? 1 + .20f * (float) Math.pow(Math.max(0, sin(g.t * 8.4f)), 6) + .12f * (float) Math.pow(Math.max(0, sin(g.t * 8.4f - .9f)), 6) : 1, ex = g.seg(1.5f, 2.8f), k = back(g.seg(0, .4f)) * bt, y = 1.35f;
        if (ex <= 0) {
            g.bill(Sp.GLOW, 0, y, 0, 1.9f * k, g.c1, .55f); g.bill(Sp.HEART, 0, y, 0, 1.15f * k, g.c1, 1); g.bill(Sp.HEART, 0, y + .02f, 0, .8f * k, mix(g.c1, 0xFFFFFF, .25f), .7f);
            for (int i = 0; i < 2; i++) { float q = g.seg(.35f + i * .72f, 1.0f + i * .72f); if (q > 0 && q < 1) { g.bill(Sp.HEART, 0, y, 0, 1.15f + q * 1.3f, g.c2, .5f * (1 - q)); g.flat(Sp.SHOCK, 0, .05f, 0, 2.6f * out(q), 0, g.c1, 1 - q); } }
            return;
        }
        g.bill(Sp.GLOW, 0, y, 0, 2.3f * (1 - ex), g.lite(.45f), cl(1 - ex * 2.5f)); g.bill(Sp.SHOCK, 0, y, 0, 2.9f * out(ex), g.c1, 1 - ex);
        for (int i = 0, n = g.n(46); i < n; i++) { Vector3f d = dir(i, n); float o = out(ex) * (1.5f + g.r(i, 1) * 1.2f), s = (.12f + .14f * g.r(i, 2)) * (1 - ex * .5f); g.bill(Sp.HEART, d.x * o, Math.max(.1f, y + d.y * o + ex * .6f - ex * ex * 1.6f), d.z * o, s, s, sin(g.t * 4 + i) * .5f, g.col(g.r(i, 3)), 1 - ex * ex); }
        burst(g, 1.5f, y, 2.4f, 22, .2f, 1.1f);
    }

    private static void fireworks(FxCanvas g) {
        for (int b = 0; b < 4; b++) {
            float t0 = b * .32f, up = g.seg(t0, t0 + .45f), a = b * 1.9f + .4f, x = b == 0 ? 0 : cos(a) * 1.35f, z = b == 0 ? 0 : sin(a) * .9f, h = 2.5f + (b % 2) * .7f, e = g.seg(t0 + .45f, t0 + 1.9f); int c = b % 2 == 0 ? g.c1 : g.c2;
            if (up > 0 && e <= 0) { float y = out(up) * h; g.beam(Sp.PILLAR, x * up * .3f, Math.max(0, y - 1.3f), z * up * .3f, x * up, y, z * up, .1f, c, .9f); g.dot(x * up, y, z * up, .16f, c, 1); }
            if (e <= 0 || e >= 1) continue;
            g.bill(Sp.GLOW, x, h, z, 1.6f * (1 - e), c, cl(1 - e * 2));
            for (int i = 0, n = g.n(b == 1 ? 40 : b == 2 ? 40 : 46); i < n; i++) {
                Vector3f d; float w = i / (float) n * TAU;
                if (b == 1) { d = new Vector3f(g.right).mul(16 * (float) Math.pow(sin(w), 3) / 15f).add(new Vector3f(g.up).mul((13 * cos(w) - 5 * cos(2 * w) - 2 * cos(3 * w) - cos(4 * w)) / 15f)); }          // Herz
                else if (b == 2) { float st = .62f + .38f * (float) Math.abs(((w / TAU * 5) % 1) * 2 - 1); d = new Vector3f(g.right).mul(sin(w) * st * 1.25f).add(new Vector3f(g.up).mul(cos(w) * st * 1.25f)); } // Stern
                else d = dir(i, n);
                float o = out(e) * 1.35f, o2 = Math.max(0, out(Math.max(0, e - .10f)) * 1.35f), gr = e * e * 1.1f, gr2 = Math.max(0, e - .1f) * Math.max(0, e - .1f) * 1.1f, al = 1 - e * e; int cc = mix(c, 0xFFFFFF, g.r(i, b) * .5f);
                g.beam(Sp.PILLAR, x + d.x * o2, h + d.y * o2 - gr2, z + d.z * o2, x + d.x * o, h + d.y * o - gr, z + d.z * o, .055f, cc, al);
                g.spark(x + d.x * o, h + d.y * o - gr, z + d.z * o, .13f * (.7f + .3f * sin(g.t * 30 + i)), 0, cc, al);
            }
        }
    }

    private static void crown(FxCanvas g) {
        float f = g.fade(.3f, .7f), down = out(g.seg(0, .9f)), y = 4.2f - down * 2 + sin(g.t * 2.4f) * .05f, sp = g.t * 2.4f + (1 - down) * 5;
        g.pillar(0, 0, 0, .95f, 5, g.c1, f * .4f); g.flat(Sp.RING, 0, .05f, 0, 1.3f * down, 0, g.c1, f); g.flat(Sp.CIRCLE, 0, .04f, 0, 1.25f * down, g.t * .5f, g.c1, f * .5f);
        for (int i = 0; i < 14; i++) { float a = i / 14f * TAU + g.t * .5f, l = (i % 2 == 0 ? 1.9f : 1.35f) * down; Vector3f d = new Vector3f(g.right).mul(cos(a)).add(new Vector3f(g.up).mul(sin(a))); g.beam(Sp.PILLAR, d.x * l, y + d.y * l, d.z * l, d.x * .25f, y + d.y * .25f, d.z * .25f, .2f, g.c1, f * .5f); }
        g.bill(Sp.GLOW, 0, y, 0, 1.2f, g.c1, f * .55f);
        // Krone aus 4 Seiten, dreht sich wirklich
        for (int i = 0; i < 4; i++) { float a = i / 4f * TAU + sp; Vector3f u = new Vector3f(-sin(a), 0, cos(a)).mul(.62f), v = new Vector3f(-cos(a) * .06f, -.55f, -sin(a) * .06f); boolean front = new Vector3f(cos(a), 0, sin(a)).dot(new Vector3f(g.right).cross(g.up)) > 0; g.plane(Sp.CROWN, cos(a) * .47f, y, sin(a) * .47f, u, v, mix(front ? g.c1 : mix(g.c1, 0, .45f), 0xFFFFFF, front ? .15f : 0), f); }
        g.flat(Sp.RING, 0, y - .32f, 0, .75f, 0, g.c2, f * .8f);
        for (int i = 0, n = g.n(26); i < n; i++) { float q = (g.r(i, 1) + g.t * .4f) % 1, a = g.r(i, 2) * TAU, d = .3f + g.r(i, 3) * 1.2f; if (i % 4 == 0) g.bill(Sp.GEM, cos(a) * d, 3 * (1 - q), sin(a) * d, .11f, .11f, sin(g.t * 3 + i) * .4f, g.lite(.3f), f * sin(q * 3.14f)); else g.spark(cos(a) * d, 3.2f * (1 - q), sin(a) * d, .15f, i, g.col(g.r(i, 4)), f * sin(q * 3.14f)); }
        burst(g, .85f, 2.2f, 1.9f, 24, .2f, .9f);
    }

    private static void rift(FxCanvas g) {
        float o = back(g.seg(.15f, .6f)) * (1 - in(g.seg(2.25f, 2.5f))), y = 1.4f, w = .72f * o * (1 + .06f * sin(g.t * 17)), h = 1.6f * out(g.seg(0, .3f)) * (1 - in(g.seg(2.35f, 2.55f)));
        Vector3f r = g.right;
        if (h > .02f) {
            g.bill(Sp.GLOW, 0, y, 0, 1.6f * o + .2f, 2.1f * o + .2f, 0, g.c1, .6f);
            g.bill(Sp.RIFT, 0, y, 0, w * 1.75f + .06f, h * 1.12f, 0, g.c1, 1); g.bill(Sp.RIFT, 0, y, 0, w * 1.4f + .05f, h * 1.02f, 0, g.lite(.7f), 1); g.bill(Sp.RIFT, 0, y, 0, w * 1.05f, h * .92f, 0, 0x09030F, 1); g.bill(Sp.RIFT, 0, y, 0, w * 1.05f, h * .92f, 0, 0x09030F, 1);
            for (int i = 0; i < 9; i++) { float yy = (g.r(i, 9) - .5f) * h * 1.2f, xx = g.rs(i, 8) * w * .22f; g.spark(r.x * xx, y + yy, r.z * xx, .09f * o * (.5f + .5f * sin(g.t * 9 + i * 2)), 0, 0xFFFFFF, o); } // Sterne im Riss
            for (int i = 0, n = g.n(44); i < n; i++) { float q = (g.r(i, 1) + g.t * (.6f + .4f * g.r(i, 2))) % 1, a = g.r(i, 3) * TAU, d = (1 - q) * (1.6f + g.r(i, 4)) + .05f, x = cos(a) * d, z = sin(a) * d * .8f, yy = y + g.rs(i, 5) * 1.5f * (1 - q * .6f), d2 = d + .3f; g.beam(x, yy, z, cos(a) * d2, yy + g.rs(i, 5) * .12f, sin(a) * d2 * .8f, .04f, g.col(g.r(i, 6)), o * cl(q * 3)); }
            for (int i = 0; i < 5; i++) zap(g, i + (int) (g.t * 16) * 7, r.x * g.rs(i, 7) * w * .3f, y + g.rs(i + (int) (g.t * 9), 1) * h * .8f, r.z * g.rs(i, 7) * w * .3f, 1.15f * o, g.c2, .9f * o);
        }
        float fl = g.seg(2.5f, 2.9f); if (fl > 0) { g.bill(Sp.SPARK, 0, y, 0, 3 * (1 - fl), 0xFFFFFF, 1); g.bill(Sp.SHOCK, 0, y, 0, 2.6f * out(fl), g.c2, 1 - fl); }
        burst(g, 2.5f, y, 2.1f, 26, .2f, .4f);
    }

    /** Gezackter Energie-Blitz von einem Punkt in zufällige Richtung. */
    private static void zap(FxCanvas g, int id, float x, float y, float z, float len, int col, float a) {
        Vector3f d = new Vector3f(g.rs(id, 40), g.rs(id, 41) * .8f, g.rs(id, 42)).normalize(len / 5);
        for (int k = 0; k < 5; k++) { float nx = x + d.x + g.rs(id * 5 + k, 43) * len * .1f, ny = y + d.y + g.rs(id * 5 + k, 44) * len * .1f, nz = z + d.z + g.rs(id * 5 + k, 45) * len * .1f; g.laser(x, y, z, nx, ny, nz, .075f * (1 - k * .13f), col, a); x = nx; y = ny; z = nz; }
    }

    private static void hologram(FxCanvas g) {
        float f = g.fade(.2f, .4f) * (g.r((int) (g.t * 18), 1) > .1f ? 1 : .55f), y = 1.2f, k = back(g.seg(0, .55f));
        g.flat(Sp.CIRCLE, 0, .05f, 0, 1.15f * k, g.t, g.c1, f * .9f);
        Vector3f r = g.right; for (int i = -2; i <= 2; i++) g.beam(Sp.PILLAR, r.x * i * .5f * k, 2.5f, r.z * i * .5f * k, 0, .05f, 0, .3f, g.c1, f * .22f);
        g.cube(0, y, 0, .85f * k, .85f * k, .85f * k, rot(0, g.t * .9f, 0), g.c1, f * .75f, false);
        g.cube(0, y, 0, .5f * k, .5f * k, .5f * k, rot(g.t * 1.4f, -g.t * 1.6f, .5f), g.c2, f * .95f, false);
        g.cube(0, y, 0, .22f * k, .22f * k, .22f * k, rot(-g.t * 2.4f, g.t * 2, 0), 0xFFFFFF, f, false);
        for (int i = 0; i < 9; i++) { float q = i / 8f * 2 - 1, rr = (float) Math.sqrt(1 - q * q * .98f) * 1.2f * k; g.flat(Sp.RING, 0, y + q * 1.2f * k, 0, rr, 0, g.col(.5f + q / 2), f * .5f); }
        float sc = (g.t * .8f) % 1; g.flat(Sp.GLOW, 0, sc * 2.5f, 0, 1.3f * k, 0, g.lite(.5f), f * .55f);
        for (int i = 0, n = g.n(24); i < n; i++) { float a = g.r(i, 2) * TAU + g.t * (g.r(i, 3) - .5f) * 3, yy = g.r(i, 4) * 2.4f; g.cube(cos(a) * 1.4f * k, yy, sin(a) * 1.4f * k, .035f, .035f, .035f, new Quaternionf(), g.lite(.5f), f, true); }
    }

    private static void dna(FxCanvas g) {
        float f = g.fade(.3f, .6f), h = 3.4f, grow = out(g.seg(0, 1)); int n = 30;
        g.flat(Sp.RING, 0, .05f, 0, 1.1f * grow, 0, g.c1, f); g.pillar(0, 0, 0, .8f, 4, g.col(.5f), f * .2f);
        float px = 0, py = 0, pz = 0;
        for (int i = 0; i <= n; i++) {
            float q = i / (float) n; if (q > grow) break;
            float a = q * 9 + g.t * 2.6f, rr = .62f + .25f * in(g.seg(2.5f, 3.2f)) * 6, x = cos(a) * rr, z = sin(a) * rr, y = .1f + q * h;
            if (i > 0) { g.laser(px, py, pz, x, y, z, .10f, g.c1, f); g.laser(-px, py, -pz, -x, y, -z, .10f, g.c2, f); }
            if (i % 2 == 0) { g.beam(x, y, z, 0, y, 0, .055f, g.c1, f * .85f); g.beam(-x, y, -z, 0, y, 0, .055f, g.c2, f * .85f); g.dot(x, y, z, .15f, g.c1, f); g.dot(-x, y, -z, .15f, g.c2, f); }
            px = x; py = y; pz = z;
        }
        for (int i = 0, m = g.n(24); i < m; i++) { float q = (g.r(i, 1) + g.t * .5f) % 1, a = g.r(i, 2) * TAU - g.t * 1.4f; g.spark(cos(a) * 1.1f, q * 3.5f, sin(a) * 1.1f, .1f, 0, g.col(g.r(i, 3)), f * sin(q * 3.14f)); }
    }

    private static void lotus(FxCanvas g) {
        float f = g.fade(.3f, .7f), y = .12f;
        g.flat(Sp.GLOW, 0, .03f, 0, 2.3f, 0, g.c1, f * .4f);
        for (int i = 0; i < 3; i++) { float q = (g.t * .45f + i / 3f) % 1; g.flat(Sp.RING, 0, .04f, 0, .7f + q * 1.8f, 0, g.lite(.4f), f * (1 - q) * .7f); }
        for (int l = 0; l < 4; l++) {
            int n = 6 + l; float open = out(g.seg(.15f + (3 - l) * .22f, 1.35f + (3 - l) * .22f)), len = .52f + l * .17f, th = .10f + open * (.32f + l * .33f);
            for (int i = 0; i < n; i++) {
                float a = i / (float) n * TAU + l * .5f + g.t * .15f; Vector3f ax = new Vector3f(cos(a) * sin(th), cos(th), sin(a) * sin(th)), u = new Vector3f(-sin(a), 0, cos(a)).mul(len);
                g.plane(Sp.LOTUS, ax.x * len + cos(a) * .06f, y + ax.y * len, ax.z * len + sin(a) * .06f, u, new Vector3f(ax).mul(-len), mix(g.c1, 0xFFFFFF, .5f - l * .14f), f * .96f);
            }
        }
        float c = g.seg(.7f, 1.4f); g.dot(0, y + .45f, 0, .55f * c * (1 + .1f * sin(g.t * 6)), g.c2, f * .9f);
        for (int i = 0, n = g.n(36); i < n; i++) { float q = (g.r(i, 1) + g.t * .38f) % 1, a = g.r(i, 2) * TAU + q * 3, d = .1f + q * .9f; g.spark(cos(a) * d, y + .4f + q * 2.4f, sin(a) * d, .12f, 0, g.col(.6f + g.r(i, 3) * .4f), f * c * sin(q * 3.14f)); }
    }

    private static void aurora(FxCanvas g) {
        float f = g.fade(.7f, .9f);
        for (int l = 0; l < 3; l++) {
            int n = 20; float px = 0, pz = 0, rr = 1 + l * .5f;
            for (int i = 0; i <= n; i++) {
                float a = i / (float) n * TAU * .78f + l * 2 + g.t * .35f * (l % 2 == 0 ? 1 : -1), d = rr + sin(a * 3 + g.t * 2 + l) * .22f, x = cos(a) * d, z = sin(a) * d;
                if (i > 0) { float h = 1.25f + .35f * sin(a * 2 + g.t * 1.6f), y = .5f + l * .25f; g.plane(Sp.AURORA, (x + px) / 2, y + h, (z + pz) / 2, new Vector3f((x - px) / 2, 0, (z - pz) / 2).mul(1.04f), new Vector3f(0, -h, 0), g.col((sin(a * 1.5f + g.t + l) + 1) / 2), f * .9f * sin(i / (float) n * 3.14f)); }
                px = x; pz = z;
            }
        }
        for (int i = 0, n = g.n(40); i < n; i++) { float a = g.r(i, 1) * TAU, d = .3f + g.r(i, 2) * 2; g.spark(cos(a) * d, .3f + g.r(i, 3) * 3.2f, sin(a) * d, .11f * (.5f + .5f * sin(g.t * 5 + i * 3)), 0, 0xFFFFFF, f); }
        g.flat(Sp.GLOW, 0, .03f, 0, 2.4f, 0, g.col(.5f + .5f * sin(g.t)), f * .35f);
    }

    private static void gems(FxCanvas g) {
        int[] cs = {g.c1, g.c2, mix(g.c1, g.c2, .5f), g.lite(.5f)};
        float fl = g.seg(0, .5f); g.bill(Sp.GLOW, 0, .4f, 0, 2 * (1 - fl), g.c1, 1 - fl); g.flat(Sp.SHOCK, 0, .05f, 0, 2.5f * out(fl), 0, g.c2, 1 - fl);
        for (int i = 0, n = g.n(52); i < n; i++) {
            float t0 = g.r(i, 1) * .8f, tt = g.t - t0; if (tt < 0) continue;
            float a = g.r(i, 2) * TAU, v = .5f + g.r(i, 3) * 1.1f, vy = 4.2f + g.r(i, 4) * 2.2f, fall = vy / 4.6f, y = .2f + vy * tt - 4.6f * tt * tt, x = cos(a) * v * Math.min(tt, fall * 1.3f), z = sin(a) * v * Math.min(tt, fall * 1.3f);
            if (tt > fall) { float b = tt - fall; y = .12f + Math.abs(sin(b * 7)) * .5f * (float) Math.exp(-b * 3.4f); } // hüpft am Boden
            float s = .13f + .09f * g.r(i, 5), al = cl((g.dur - g.t) / .5f), w = Math.abs(cos(tt * 5 + i)) * .75f + .25f; int c = cs[i % 4];
            g.bill(Sp.GEM, x, Math.max(.12f, y), z, s * w, s, sin(tt * 3 + i) * .3f, c, al);
            if (sin(tt * 5 + i) > .92f) g.spark(x, y + .05f, z, .3f, 0, 0xFFFFFF, al);
            if (tt < fall) g.beam(Sp.PILLAR, x * .82f, y - .35f, z * .82f, x, y, z, .05f, c, .5f * al);
        }
    }

    private static void moon(FxCanvas g) {
        float f = g.fade(.5f, .8f), up = out(g.seg(0, 1.5f)), y = .5f + up * 2; Vector3f r = g.right;
        g.bill(Sp.GLOW, 0, y, 0, 2.7f, 0x141B45, f * .6f); g.bill(Sp.GLOW, 0, y, 0, 1.7f, g.c1, f * .45f);
        g.bill(Sp.MOON, 0, y, 0, .85f, .85f, .25f + sin(g.t) * .05f, g.c1, f);
        for (int i = 0, n = g.n(22); i < n; i++) { float a = g.rs(i, 1) * 1.9f, yy = y + g.rs(i, 2) * 1.2f, tw = .5f + .5f * sin(g.t * 5 + i * 2.1f); if (i % 5 == 0) g.bill(Sp.STAR, r.x * a, yy, r.z * a, .11f + .04f * tw, .11f + .04f * tw, g.t * .6f + i, g.c1, f * up); else g.spark(r.x * a, yy, r.z * a, .16f * tw, 0, 0xFFFFFF, f * up); }
        for (int i = 0; i < 3; i++) { float q = g.seg(1.1f + i * .55f, 1.6f + i * .55f); if (q <= 0 || q >= 1) continue; float sx = 1.9f - i * .3f, sy = y + 1.3f - i * .4f, x = sx - q * 3, yy = sy - q * 1.5f; g.beam(Sp.PILLAR, r.x * (x + .9f), yy + .45f, r.z * (x + .9f), r.x * x, yy, r.z * x, .06f, g.lite(.5f), sin(q * 3.14f)); g.spark(r.x * x, yy, r.z * x, .25f, 0, 0xFFFFFF, sin(q * 3.14f)); } // Sternschnuppen
        g.flat(Sp.GLOW, 0, .03f, 0, 2, 0, g.c2, f * .45f); g.pillar(0, 0, 0, 1, y, g.c1, f * .22f);
        for (int i = 0, n = g.n(18); i < n; i++) { float q = (g.r(i, 5) + g.t * .3f) % 1, a = g.r(i, 6) * TAU; g.dot(cos(a) * 1.3f, q * 2.4f, sin(a) * 1.3f, .055f, g.c2, f * sin(q * 3.14f)); }
    }

    private static void slashes(FxCanvas g) {
        float y = 1.1f;
        for (int i = 0; i < 11; i++) {
            float t0 = i < 9 ? i * .075f : .92f, q = g.seg(t0, t0 + (i < 9 ? .3f : .55f)); if (q <= 0 || q >= 1) continue;
            float s = (i < 9 ? 1.25f + g.r(i, 1) * .5f : 2.1f) * (.75f + .35f * out(q)), al = 1 - q * q;
            Quaternionf r = i < 9 ? rot(g.r(i, 2) * TAU, g.r(i, 3) * TAU, g.r(i, 4) * TAU) : null;
            if (r != null) { Vector3f u = r.transform(new Vector3f(s, 0, 0)), v = r.transform(new Vector3f(0, -s * (1 - q * .4f), 0)); g.plane(Sp.SLASH, 0, y, 0, u, v, g.c1, al); g.plane(Sp.SLASH, 0, y, 0, new Vector3f(u).mul(.94f), new Vector3f(v).mul(.94f), 0xFFFFFF, al * .9f); }
            else { float k = i == 9 ? 1 : -1; Vector3f d = new Vector3f(g.right).mul(k).add(g.up).normalize(s); g.laser(-d.x, y - d.y, -d.z, d.x, y + d.y, d.z, .22f * (1 - q), g.c1, 1); } // großes X zum Schluss
        }
        float e = g.seg(.95f, 1.8f); if (e > 0) { g.bill(Sp.GLOW, 0, y, 0, 2.4f * (1 - e), g.c1, 1 - e); g.flat(Sp.SHOCK, 0, .05f, 0, 3 * out(e), 0, g.c1, 1 - e); }
        for (int i = 0, n = g.n(40); i < n; i++) { float t0 = g.r(i, 5) * .95f, q = (g.t - t0) / .6f; if (q < 0 || q > 1) continue; Vector3f d = dir(i, n); float o = out(q) * 1.8f, o2 = Math.max(0, o - .3f * (1 - q)); g.beam(d.x * o2, y + d.y * o2, d.z * o2, d.x * o, y + d.y * o - q * q * .4f, d.z * o, .035f, g.col(g.r(i, 6)), 1 - q); }
    }

    private static void chains(FxCanvas g) {
        float pull = out(g.seg(0, .5f)), br = g.seg(2, 3), y = 1.2f;
        g.flat(Sp.CIRCLE, 0, .05f, 0, 2 * pull, -g.t * .4f, g.c2, .85f * g.fade(.2f, .6f));
        for (int c = 0; c < 6; c++) {
            float a = c / 6f * TAU, ex = cos(a) * 1.9f, ez = sin(a) * 1.9f; int n = 15;
            g.dot(ex, .1f, ez, .3f, g.c2, g.fade(.2f, .6f));
            for (int i = 0; i < n; i++) {
                float q = (i + .5f) / n; if (q > pull) continue;
                float sag = sin(q * 3.14f) * .22f * (1 - g.seg(.5f, 1.1f)), sh = g.t > .5f && br <= 0 ? sin(g.t * 45 + i) * .012f : 0, x = ex * (1 - q * .9f), z = ez * (1 - q * .9f), yy = .1f + q * (y - .1f) - sag + sh; Vector3f d = new Vector3f(-ex * .9f, y - .1f, -ez * .9f).normalize();
                Vector3f side = i % 2 == 0 ? new Vector3f(d).cross(0, 1, 0).normalize() : new Vector3f(d).cross(new Vector3f(d).cross(0, 1, 0)).normalize(); float al = 1;
                if (br > 0) { int id = c * 20 + i; x += g.rs(id, 1) * br * 1.7f; z += g.rs(id, 2) * br * 1.7f; yy = Math.max(.06f, yy + br * 1.8f * g.r(id, 3) - br * br * 3.6f); Quaternionf r = rot(br * 8 * g.rs(id, 4), br * 8 * g.rs(id, 5), 0); r.transform(d); r.transform(side); al = 1 - in(br); }
                g.plane(Sp.CHAIN, x, yy, z, side.mul(.16f), d.mul(-.13f), mix(g.c1, 0xFFFFFF, i % 2 * .25f), al);
            }
        }
        if (br <= 0) { float k = .55f * pull * (1 + .08f * sin(g.t * 12)); g.dot(0, y, 0, k, g.c2, .9f); g.bill(Sp.RING, 0, y, 0, .75f * pull, g.c2, .9f); }
        else { float q = cl(br * 1.6f); g.bill(Sp.GLOW, 0, y, 0, 2.2f * (1 - q), g.lite(.3f), 1 - q); g.bill(Sp.GLOW, 0, y, 0, 1.3f * (1 - q), g.c2, 1 - q); g.bill(Sp.SHOCK, 0, y, 0, 2.7f * out(q), g.c2, 1 - q); }
        burst(g, 2, y, 2.4f, 30, .22f, .9f);
    }

    private static void bubbles(FxCanvas g) {
        float f = g.fade(.2f, .5f);
        g.flat(Sp.RING, 0, .04f, 0, 1.5f * out(g.seg(0, .6f)), 0, g.c1, f * .7f); g.flat(Sp.GLOW, 0, .03f, 0, 1.8f, 0, g.c1, f * .4f);
        for (int i = 0, n = g.n(44); i < n; i++) {
            float t0 = g.r(i, 1) * 1.7f, life = 1.1f + g.r(i, 2) * .8f, q = (g.t - t0) / life; if (q < 0 || q > 1.15f) continue;
            float a = g.r(i, 3) * TAU, d = g.r(i, 4) * 1.15f, x = cos(a) * d + sin(g.t * 3 + i) * .13f, z = sin(a) * d + cos(g.t * 2.7f + i) * .13f, y = .15f + out(Math.min(q, 1) * .8f) * 2.9f, s = .11f + .22f * g.r(i, 5); int c = g.col(g.r(i, 6));
            if (q <= 1) { float wb = 1 + .08f * sin(g.t * 9 + i); g.bill(Sp.BUBBLE, x, y, z, s * wb * cl(q * 6), s / wb * cl(q * 6), 0, c, .95f); g.bill(Sp.BUBBLE, x, y, z, s * .96f * cl(q * 6), s * .96f * cl(q * 6), .8f, g.lite(.8f), .4f); }
            else { float b = (q - 1) / .15f; g.bill(Sp.RING, x, y, z, s * (1 + b * .7f), c, 1 - b); for (int k = 0; k < 5; k++) { float w = k * 1.256f + i; g.dot(x + g.right.x * cos(w) * s * (1 + b), y + sin(w) * s * (1 + b), z + g.right.z * cos(w) * s * (1 + b), .045f, c, 1 - b); } } // Platzen
        }
    }

    private static void phoenix(FxCanvas g) {
        float f = g.fade(.3f, .6f), y = .85f + in(g.seg(.5f, 3)) * 2.7f, open = back(g.seg(.15f, .65f)), flap = sin(g.t * 7) * .4f; Vector3f rx = new Vector3f(g.right.x, 0, g.right.z).normalize();
        for (int i = 0, n = g.n(30); i < n; i++) { float a = i / (float) n * TAU + g.t * 1.4f, q = (g.r(i, 1) + g.t * 1.5f) % 1, d = 1.25f + .1f * sin(i * 3); g.bill(Sp.FLAME, cos(a) * d, .12f + q * .75f, sin(a) * d, .22f * (1 - q * .7f), .36f * (1 - q * .7f), 0, g.col(1 - q), f * (1 - q)); }
        g.flat(Sp.GLOW, 0, .03f, 0, 2.1f, 0, g.c1, f * .6f); g.bill(Sp.GLOW, 0, y, 0, 2.2f, g.c1, f * .5f);
        for (int s = -1; s <= 1; s += 2) for (int l = 0; l < 2; l++) {
            float w = (1.3f - l * .45f) * open, fl = flap - l * .1f;
            g.wing(s, 0, y, 0, w, .68f - fl * .6f, .3f + fl * .4f - l * .06f, l == 0 ? g.c1 : mix(g.c2, 0xFFFFFF, .3f), f);
            for (int k = 0; k < 6; k++) { float q = (g.r(k + l * 9, 3) + g.t * 1.6f) % 1, o = .4f + k * .25f; g.bill(Sp.FLAME, rx.x * s * o * open, y + .5f + fl * .3f * o + q * .5f, rx.z * s * o * open, .17f * (1 - q), .28f * (1 - q), 0, g.col(q), f * (1 - q) * .9f); }
        }
        g.bill(Sp.FLAME, 0, y + .12f, 0, .42f, .85f, 0, mix(g.c1, 0xB01000, .45f), f); g.bill(Sp.FLAME, 0, y + .05f, 0, .28f, .62f, 0, g.c2, f); g.dot(0, y + .72f, 0, .34f, g.c2, f); for (int i = -1; i <= 1; i++) g.bill(Sp.FLAME, rx.x * i * .11f, y + .98f, rx.z * i * .11f, .07f, .2f, i * .4f, g.c1, f); // Körper und Kopf
        for (int i = 0; i < 5; i++) { float q = i / 4f, x = (q - .5f) * .7f; g.beam(Sp.PILLAR, rx.x * x + sin(g.t * 6 + i) * .06f, y - 1.6f + Math.abs(q - .5f) * .5f, rx.z * x, 0, y - .3f, 0, .11f, g.col(q), f * .9f); } // Schweif
        for (int i = 0, n = g.n(40); i < n; i++) { float q = (g.r(i, 5) + g.t * .7f) % 1, a = g.r(i, 6) * TAU, d = g.r(i, 7) * 1.4f; g.dot(cos(a) * d + sin(q * 6 + i) * .1f, q * (y + 1.2f), sin(a) * d, .06f, g.col(g.r(i, 8)), f * (1 - q)); }
    }

    private static void energy(FxCanvas g) {
        float y = 1.2f, ch = out(g.seg(0, 1.5f)), ex = g.seg(1.7f, 2.6f), k = (.25f + ch * .5f) * (1 + .06f * sin(g.t * 26));
        if (ex <= 0) {
            g.bill(Sp.GLOW, 0, y, 0, k * 3, g.c1, .6f); g.dot(0, y, 0, k * 1.25f, g.c1, 1); g.bill(Sp.BUBBLE, 0, y, 0, k * 1.15f, g.lite(.4f), .9f);
            for (int i = 0; i < 3; i++) { Quaternionf q = rot(g.t * (1.6f + i), g.t * 1.3f + i * 2, i); g.plane(Sp.RING, 0, y, 0, q.transform(new Vector3f(k * 1.75f, 0, 0)), q.transform(new Vector3f(0, 0, k * 1.75f)), g.lite(i * .3f), .85f); }
            for (int i = 0, n = 4 + g.n(4); i < n; i++) zap(g, i + (int) (g.t * 20) * 11, 0, y, 0, .9f + ch * 1.1f, g.c1, .95f);
            for (int i = 0, n = g.n(26); i < n; i++) { Vector3f d = dir(i, n); float q = (g.r(i, 1) + g.t * 1.1f) % 1, o = (1 - q) * 2.1f + .3f; g.beam(d.x * o, y + d.y * o, d.z * o, d.x * (o + .25f), y + d.y * (o + .25f), d.z * (o + .25f), .035f, g.c1, q); }
            g.flat(Sp.SHOCK, 0, .05f, 0, .9f + ch * .6f, g.t * 3, g.c1, .8f);
        } else {
            float a = 1 - ex; g.bill(Sp.GLOW, 0, y, 0, 2.8f * a, g.c1, a); g.bill(Sp.GLOW, 0, y, 0, 1.4f * a, 0xFFFFFF, a); g.bill(Sp.SHOCK, 0, y, 0, 3.2f * out(ex), g.c1, a); g.flat(Sp.SHOCK, 0, .05f, 0, 3.8f * out(ex), 0, g.c1, a);
            for (int i = 0, n = g.n(12); i < n; i++) zap(g, i + (int) (g.t * 24) * 13, 0, y, 0, 1 + out(ex) * 2.4f, i % 3 == 0 ? 0xFFFFFF : g.c1, a);
            for (int i = 0, n = g.n(14); i < n; i++) { Vector3f d = dir(i, n); float o = out(ex) * 2.2f; g.bill(Sp.BOLT, d.x * o, y + d.y * o * .8f, d.z * o, .24f, .24f, i, g.lite(.3f), a); }
        }
    }
}
