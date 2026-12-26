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
    /** at = Sekunden nach dem Start */
    public record Snd(SoundEvent s, float pitch, float vol, float at) {}
    /** key bleibt immer gleich (wird gespeichert). fx null = echter Minecraft-Blitz. */
    public record Def(String key, String name, float dur, int c1, int c2, Snd[] sounds, Fx fx, Kind kind) {}
    /** SMALL = klein und kurz (für Pops), BIG = groß, KILL = extra für Kills */
    public enum Kind { SMALL, BIG, KILL }
    private static Kind kind = Kind.BIG;

    private static final List<Def> ALL = new ArrayList<>();
    private static final float TAU = 6.2831855f;

    private static Snd s(SoundEvent e, double pitch, double vol) { return s(e, pitch, vol, 0); }
    private static Snd s(SoundEvent e, double pitch, double vol, double at) { return new Snd(e, (float) pitch, (float) vol, (float) at); }
    private static void add(String key, String name, double dur, int c1, int c2, Fx fx, Snd... snd) { ALL.add(new Def(key, name, (float) dur, c1, c2, snd, fx, kind)); }

    static {
        add("blitz", "Blitz", 1.8, 0xBFD9FF, 0xFFFFFF, null);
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

        kind = Kind.KILL;
        add("sensenmann", "Sensenmann", 3.2, 0xB9A7FF, 0x6BFF9E, FxLibrary::reaper, s(SoundEvents.ENTITY_WITHER_SPAWN, 1.7, .25), s(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, .5, 1), s(SoundEvents.PARTICLE_SOUL_ESCAPE.value(), .5, 1));
        add("ko", "K.O.", 2.4, 0xFFD23D, 0xFF3B30, FxLibrary::ko, s(SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, .6, 1), s(SoundEvents.BLOCK_BELL_USE, 1.6, 1), s(SoundEvents.ENTITY_GENERIC_EXPLODE.value(), 1.7, .4));
        add("meteor", "Meteor", 2.8, 0xFF7A1F, 0xFFD23D, FxLibrary::meteor, s(SoundEvents.ITEM_FIRECHARGE_USE, .5, 1), s(SoundEvents.ENTITY_GENERIC_EXPLODE.value(), .7, .8));
        add("grabstein", "Grabstein", 3.6, 0x9FB4C8, 0x7CFFB2, FxLibrary::tomb, s(SoundEvents.BLOCK_GRAVEL_BREAK, .6, 1), s(SoundEvents.BLOCK_STONE_PLACE, .5, 1), s(SoundEvents.PARTICLE_SOUL_ESCAPE.value(), .8, 1));
        add("drache", "Seelendrache", 3.6, 0x35E0FF, 0xB06BFF, FxLibrary::dragon, s(SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 1.5, .35), s(SoundEvents.ENTITY_PHANTOM_FLAP, .6, 1));
        add("hammer", "Donnerhammer", 2.6, 0x8FD3FF, 0xFFE98A, FxLibrary::hammer, s(SoundEvents.ITEM_MACE_SMASH_GROUND_HEAVY, .8, 1), s(SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, 1.3, .6));
        add("orbital", "Orbital-Laser", 2.8, 0xFF2D3D, 0xFFB057, FxLibrary::orbital, s(SoundEvents.BLOCK_BEACON_POWER_SELECT, 2, .8), s(SoundEvents.ENTITY_WARDEN_SONIC_BOOM, 1.4, .6));
        add("atompilz", "Atompilz", 3.6, 0xFF8A2B, 0xFFE08A, FxLibrary::nuke, s(SoundEvents.ENTITY_GENERIC_EXPLODE.value(), .5, 1), s(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, .5, .3));
        add("geisterhaende", "Geisterhände", 3.2, 0xA24BFF, 0x5CF2FF, FxLibrary::hands, s(SoundEvents.ENTITY_EVOKER_PREPARE_ATTACK, .7, .8), s(SoundEvents.PARTICLE_SOUL_ESCAPE.value(), .4, 1));
        add("vulkan", "Vulkan", 3.2, 0xFF4A12, 0xFFC93D, FxLibrary::volcano, s(SoundEvents.ENTITY_GENERIC_EXPLODE.value(), .6, .6), s(SoundEvents.BLOCK_LAVA_POP, .7, 1), s(SoundEvents.BLOCK_LAVA_EXTINGUISH, .6, .4));
        add("zeitstopp", "Zeitstopp", 3.2, 0xFFD98A, 0x5CC8FF, FxLibrary::time, s(SoundEvents.BLOCK_BELL_RESONATE, 1.4, 1), s(SoundEvents.BLOCK_COMPARATOR_CLICK, 1.2, 1), s(SoundEvents.BLOCK_GLASS_BREAK, .6, .5));
        add("glitch", "Glitch", 2.4, 0x00F0FF, 0xFF2BD6, FxLibrary::glitch, s(SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), .5, 1), s(SoundEvents.BLOCK_BEACON_DEACTIVATE, 2, 1));
        add("rosen", "Rosenranken", 3.4, 0xFF2F55, 0x3FAE5A, FxLibrary::roses, s(SoundEvents.BLOCK_AZALEA_LEAVES_BREAK, .7, 1), s(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, .9, 1));
        add("vampir", "Vampir", 3, 0xE0112B, 0x2A1030, FxLibrary::vampire, s(SoundEvents.ENTITY_BAT_TAKEOFF, .7, .8), s(SoundEvents.ENTITY_WITHER_AMBIENT, 1.8, .3));
        add("hai", "Hai-Angriff", 3, 0x7FA8C9, 0x6FD6FF, FxLibrary::shark, s(SoundEvents.AMBIENT_UNDERWATER_ENTER, .7, .8), s(SoundEvents.ENTITY_GENERIC_SPLASH, .6, 1, .95), s(SoundEvents.ENTITY_EVOKER_FANGS_ATTACK, .6, 1, 1.3), s(SoundEvents.ENTITY_GENERIC_SPLASH, .8, .8, 1.95), s(SoundEvents.ENTITY_PLAYER_BURP, .6, .9, 2.5));
        add("kraken", "Kraken", 3.6, 0xC8486E, 0x2BD4C4, FxLibrary::kraken, s(SoundEvents.ENTITY_ELDER_GUARDIAN_AMBIENT, .5, 1), s(SoundEvents.ENTITY_GENERIC_SPLASH, .5, 1, .3), s(SoundEvents.ENTITY_SLIME_SQUISH, .6, 1, .8), s(SoundEvents.ENTITY_GENERIC_EXPLODE.value(), 1.2, .6, 2.35), s(SoundEvents.ENTITY_GENERIC_SPLASH, .6, 1, 2.8));
        add("guillotine", "Guillotine", 3.2, 0x8A5A33, 0xD6E2F0, FxLibrary::guillotine, s(SoundEvents.BLOCK_WOOD_PLACE, .6, 1), s(SoundEvents.BLOCK_CHAIN_PLACE, .7, 1, .6), s(SoundEvents.ITEM_TRIDENT_THROW.value(), 1.2, 1, 1.12), s(SoundEvents.BLOCK_ANVIL_LAND, 1.5, .4, 1.32), s(SoundEvents.BLOCK_WOOD_HIT, .7, 1, 1.65));
        add("kanone", "Kanone", 3, 0x6B7688, 0xFFB03A, FxLibrary::cannon, s(SoundEvents.BLOCK_IRON_TRAPDOOR_OPEN, .6, 1), s(SoundEvents.ENTITY_CREEPER_PRIMED, 1, .9, .9), s(SoundEvents.ENTITY_GENERIC_EXPLODE.value(), .9, 1, 1.6), s(SoundEvents.ENTITY_FIREWORK_ROCKET_LAUNCH, .7, 1, 1.62), s(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.8, 1, 2.5));
        add("schatten", "Schattenklon", 3.4, 0x7A35FF, 0xFF2038, FxLibrary::shadow, s(SoundEvents.ENTITY_WARDEN_HEARTBEAT, .6, 1), s(SoundEvents.ENTITY_ENDERMAN_STARE, .5, .35, .7), s(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, .7, 1, 1.5), s(SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, .6, 1, 1.6), s(SoundEvents.PARTICLE_SOUL_ESCAPE.value(), .5, 1, 2.1));
        add("medusa", "Medusa", 3.4, 0x62B85A, 0xFFE24A, FxLibrary::medusa, s(SoundEvents.ENTITY_CAT_HISS, .5, 1), s(SoundEvents.ENTITY_ELDER_GUARDIAN_CURSE, 1.4, .3, .85), s(SoundEvents.BLOCK_STONE_PLACE, .5, 1, 1.1), s(SoundEvents.BLOCK_DEEPSLATE_BREAK, .5, 1, 1.6), s(SoundEvents.BLOCK_DECORATED_POT_SHATTER, .6, 1, 2.3));
        add("hoellentor", "Höllentor", 3.6, 0xFF4316, 0xFFB43A, FxLibrary::hellGate, s(SoundEvents.ENTITY_WARDEN_EMERGE, 1.2, .5), s(SoundEvents.BLOCK_IRON_DOOR_OPEN, .5, 1, .55), s(SoundEvents.BLOCK_CHAIN_PLACE, .6, 1, 1), s(SoundEvents.ENTITY_BLAZE_SHOOT, .5, .7, 1.45), s(SoundEvents.BLOCK_IRON_DOOR_CLOSE, .5, 1, 2.68));
        add("totemfail", "Totem-Fail", 3, 0xFFD23D, 0xFF3B30, FxLibrary::totemFail, s(SoundEvents.ITEM_TOTEM_USE, 1, .8), s(SoundEvents.BLOCK_GLASS_BREAK, .8, 1, 1.2), s(SoundEvents.ENTITY_VILLAGER_NO, .8, 1, 1.4), s(SoundEvents.ENTITY_PLAYER_BIG_FALL, .8, 1, 2));
        add("treibsand", "Treibsand", 3.4, 0xE2BE78, 0xFFE9B8, FxLibrary::quicksand, s(SoundEvents.BLOCK_SAND_BREAK, .6, 1), s(SoundEvents.BLOCK_SAND_STEP, .6, 1, .5), s(SoundEvents.BLOCK_SOUL_SAND_BREAK, .7, 1, .95), s(SoundEvents.BLOCK_SAND_BREAK, .5, 1, 1.4), s(SoundEvents.BLOCK_SOUL_SAND_BREAK, .5, 1, 1.9), s(SoundEvents.ENTITY_SLIME_SQUISH_SMALL, .7, 1, 3.05), s(SoundEvents.BLOCK_BUBBLE_COLUMN_BUBBLE_POP, .7, 1, 3.15));
        add("zug", "Zug", 3.2, 0xD84A3E, 0x59C8FF, FxLibrary::train, s(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), 1.2, .8), s(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), 1.2, .8, .3), s(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), 1.2, .8, .6), s(SoundEvents.BLOCK_NOTE_BLOCK_DIDGERIDOO.value(), 1.5, 1, .85), s(SoundEvents.BLOCK_NOTE_BLOCK_DIDGERIDOO.value(), 1.9, 1, .87), s(SoundEvents.ENTITY_IRON_GOLEM_HURT, .7, 1, 1.38),
            s(SoundEvents.BLOCK_PISTON_EXTEND, .8, .7, 1.1), s(SoundEvents.BLOCK_PISTON_CONTRACT, .8, .7, 1.4), s(SoundEvents.BLOCK_PISTON_EXTEND, .8, .7, 1.7), s(SoundEvents.BLOCK_PISTON_CONTRACT, .8, .7, 2), s(SoundEvents.BLOCK_PISTON_EXTEND, .8, .7, 2.3), s(SoundEvents.BLOCK_PORTAL_TRAVEL, 2, .12, 2.6));
        add("ballon", "Ballon", 3.4, 0xFF4F7A, 0x4FD3FF, FxLibrary::balloon, s(SoundEvents.ENTITY_PUFFER_FISH_BLOW_UP, .8, 1, .25), s(SoundEvents.ENTITY_PUFFER_FISH_BLOW_UP, .95, 1, .52), s(SoundEvents.ENTITY_PUFFER_FISH_BLOW_UP, 1.1, 1, .79), s(SoundEvents.ENTITY_PUFFER_FISH_BLOW_UP, 1.3, 1, 1.06), s(SoundEvents.ENTITY_PUFFER_FISH_BLOW_OUT, 1.5, 1, 1.4), s(SoundEvents.ENTITY_PUFFER_FISH_BLOW_OUT, 1.9, 1, 1.8),
            s(SoundEvents.ENTITY_PUFFER_FISH_BLOW_UP, 1.8, 1, 2.32), s(SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST, 1.5, 1, 2.6), s(SoundEvents.ENTITY_GENERIC_EXPLODE.value(), 1.8, .4, 2.6));
        add("schachmatt", "Schachmatt", 3.5, 0xF1E2C2, 0xFFC83D, FxLibrary::checkmate, s(SoundEvents.BLOCK_WOOD_PLACE, .6, 1), s(SoundEvents.BLOCK_STONE_PLACE, .8, 1, .5), s(SoundEvents.BLOCK_WOOD_PLACE, .9, 1, .85), s(SoundEvents.BLOCK_CHAIN_PLACE, 1.3, 1, 1.05), s(SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, .8, 1, 1.52), s(SoundEvents.BLOCK_WOOD_FALL, .5, 1, 2.06), s(SoundEvents.BLOCK_STONE_FALL, .6, 1, 2.08), s(SoundEvents.ENTITY_PLAYER_LEVELUP, .8, .7, 2.2));
        // Pixel-Effekte: Der Gegner wird verpixelt und zerfällt in bunte Würfel
        add("verpixeln", "Verpixelt", 3.1, 0xFF2D6F, 0x35E0FF, FxPixel::pixelate, s(SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), .6, 1), s(SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), .9, 1, .4), s(SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), 1.4, 1, .8), s(SoundEvents.BLOCK_GLASS_BREAK, 1.3, 1, 1.2), s(SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST, 1.4, .7, 1.2));
        add("voxelwelle", "Regenbogen-Voxel", 3.2, 0x35E0FF, 0xFF7AD9, FxPixel::voxelWave, s(SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, .8, 1), s(SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), .8, .9, .4), s(SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), 1.1, .9, .9), s(SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), 1.4, .9, 1.4), s(SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), 1.8, .9, 1.9));
        add("gameover", "Game Over", 3.4, 0xFF2D4F, 0x35E0FF, FxPixel::gameOver, s(SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), 1.4, 1), s(SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), 1.1, 1, .25), s(SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), .8, 1, .45), s(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.6, .8, .75), s(SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), .7, 1, 1.45), s(SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), .5, 1, 1.75));
        add("blockmauer", "Block-Mauer", 3, 0x35E0FF, 0xFFD83D, FxPixel::blocks, s(SoundEvents.BLOCK_STONE_PLACE, 1.2, 1, .3), s(SoundEvents.BLOCK_STONE_PLACE, 1.1, 1, .54), s(SoundEvents.BLOCK_STONE_PLACE, 1.2, 1, .78), s(SoundEvents.BLOCK_STONE_PLACE, 1.1, 1, 1.02), s(SoundEvents.BLOCK_STONE_PLACE, 1.2, 1, 1.26), s(SoundEvents.BLOCK_STONE_PLACE, 1, 1, 1.5), s(SoundEvents.ENTITY_PLAYER_LEVELUP, 1.6, .8, 1.95));
        add("disco", "Disco-Pixel", 3.5, 0xFF2D6F, 0x5B7BFF, FxPixel::disco, s(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), 1, 1), s(SoundEvents.BLOCK_NOTE_BLOCK_SNARE.value(), 1.2, .8, .44), s(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), 1.2, 1, .87), s(SoundEvents.BLOCK_NOTE_BLOCK_SNARE.value(), 1.2, .8, 1.3), s(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), 1.5, 1, 1.74), s(SoundEvents.BLOCK_NOTE_BLOCK_SNARE.value(), 1.2, .8, 2.1), s(SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 1.3, .8, 2.35));
        add("farbbombe", "Farbbombe", 3.4, 0xFF2D6F, 0x4BFF7A, FxPixel::paint, s(SoundEvents.ENTITY_SLIME_SQUISH, 1.4, .8, .28), s(SoundEvents.ENTITY_SLIME_SQUISH, 1.6, .8, .5), s(SoundEvents.ENTITY_SLIME_SQUISH, 1.3, .8, .75), s(SoundEvents.ENTITY_SLIME_SQUISH, 1.7, .8, .98), s(SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, .9, 1, 1.15), s(SoundEvents.ENTITY_SLIME_ATTACK, .7, 1, 1.2));
        add("pixelportal", "Pixel-Portal", 3.1, 0x35E0FF, 0xC04CFF, FxPixel::portal, s(SoundEvents.BLOCK_PORTAL_TRIGGER, 2, .3), s(SoundEvents.BLOCK_BEACON_ACTIVATE, 1.7, .8, .1), s(SoundEvents.ENTITY_ENDERMAN_TELEPORT, .7, .8, 1), s(SoundEvents.BLOCK_BEACON_DEACTIVATE, 1.7, .9, 2.45));
        add("geloescht", "Gelöscht", 3, 0x3DFF9A, 0xFF2D6F, FxPixel::deleted, s(SoundEvents.BLOCK_BEACON_POWER_SELECT, 2, .7), s(SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), .8, .7, .5), s(SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), 1, .7, .95), s(SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), 1.25, .7, 1.4), s(SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), 1.6, .7, 1.85), s(SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), 2, 1, 2.35));
        add("zauberwuerfel", "Zauberwürfel", 3.6, 0xFFE02D, 0x2F6BFF, FxPixel::magicCube, s(SoundEvents.BLOCK_PISTON_CONTRACT, 1.4, .8, .4), s(SoundEvents.BLOCK_WOODEN_BUTTON_CLICK_ON, 1, 1, .8), s(SoundEvents.BLOCK_WOODEN_BUTTON_CLICK_ON, 1.1, 1, 1.1), s(SoundEvents.BLOCK_WOODEN_BUTTON_CLICK_ON, 1.2, 1, 1.4), s(SoundEvents.BLOCK_WOODEN_BUTTON_CLICK_ON, 1.3, 1, 1.7), s(SoundEvents.BLOCK_WOODEN_BUTTON_CLICK_ON, 1.4, 1, 2), s(SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST, 1.5, 1, 2.65));
        add("pixelfresser", "Pixel-Fresser", 3.2, 0xFFE02D, 0x35E0FF, FxPixel::eater, s(SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), .9, .8, .2), s(SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), 1.2, .8, .4), s(SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), .9, .8, .6), s(SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), 1.2, .8, .8), s(SoundEvents.ENTITY_GENERIC_EAT.value(), .8, 1, 1.05), s(SoundEvents.ENTITY_GENERIC_EAT.value(), .9, 1, 1.3), s(SoundEvents.ENTITY_PLAYER_BURP, 1, .6, 1.8));
        add("prisma", "Prisma", 3, 0xFFFFFF, 0xFF7AD9, FxPixel::prism, s(SoundEvents.BLOCK_BEACON_POWER_SELECT, 1.8, .8), s(SoundEvents.BLOCK_AMETHYST_CLUSTER_BREAK, 1.2, 1, .35), s(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1, 1, .5), s(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.5, 1, 1.2));
        add("synthwave", "Synthwave", 3.4, 0xFF2D95, 0x35E0FF, FxPixel::synth, s(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), .7, 1), s(SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), .7, .8, .1), s(SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), 1.05, .8, .5), s(SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), 1.4, .8, .9), s(SoundEvents.BLOCK_BEACON_DEACTIVATE, 1.4, .7, 1.4));

        kind = Kind.SMALL;
        add("puls", "Puls-Ring", .9, 0x8B5CF6, 0x22D3EE, FxLibrary::sPulse, s(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.4, .8));
        add("funken", "Funken", .8, 0xFFD23D, 0xFF8A1F, FxLibrary::sSparks, s(SoundEvents.ENTITY_FIREWORK_ROCKET_TWINKLE, 1.6, .7));
        add("schild", "Schutzschild", 1.2, 0x4BC8FF, 0xFFFFFF, FxLibrary::sShield, s(SoundEvents.ITEM_SHIELD_BLOCK.value(), 1.3, .7));
        add("orbit", "Orbit", 1.3, 0x35E0FF, 0xFF5FA2, FxLibrary::sOrbit, s(SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 1.6, .8));
        add("herzchen", "Herzchen", 1.3, 0xFF3D78, 0xFF9DBE, FxLibrary::sHearts, s(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.5, .4));
        add("sternchen", "Sternchen", 1.4, 0xFFE14D, 0xFFFFFF, FxLibrary::sStars, s(SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), 1.6, .6));
        add("runenring", "Runenring", 1.3, 0xB06BFF, 0xFF7AD9, FxLibrary::sRunes, s(SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, 1.4, .8));
        add("spirale", "Mini-Spirale", 1.2, 0x3DFFB0, 0x35B8FF, FxLibrary::sSpiral, s(SoundEvents.ENTITY_BREEZE_WIND_BURST.value(), 1.9, .3));
        add("hexpanzer", "Hex-Panzer", 1.1, 0x22E5FF, 0x4B7BFF, FxLibrary::sHex, s(SoundEvents.BLOCK_BEACON_ACTIVATE, 2, .5));
        add("kratzer", "Kratzer", .8, 0xFF2D3D, 0xFFFFFF, FxLibrary::sClaw, s(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.6, .8));
        add("konfetti", "Mini-Konfetti", 1.5, 0xFF4FD8, 0x3DE8FF, FxLibrary::sConfetti, s(SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST, 1.6, .5));
        add("heilung", "Heilung", 1.3, 0x4BFF7A, 0xD6FFE0, FxLibrary::sHeal, s(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.8, .8));
        add("klee", "Glücksklee", 1.4, 0x3BD15A, 0xFFE14D, FxLibrary::sClover, s(SoundEvents.ENTITY_PLAYER_LEVELUP, 1.9, .25));
        add("melodie", "Melodie", 1.4, 0x7CFF6B, 0x4BC8FF, FxLibrary::sNotes, s(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), 1.2, .7), s(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), 1.8, .5));
    }

    private FxLibrary() {}

    /** Reihenfolge für die Galerie: bei Pops die kleinen zuerst, bei Kills die Kill-Effekte. */
    public static List<Def> sorted(boolean kill) {
        List<Def> l = new ArrayList<>();
        for (Kind k : kill ? new Kind[]{Kind.KILL, Kind.BIG, Kind.SMALL} : new Kind[]{Kind.SMALL, Kind.BIG, Kind.KILL}) for (Def d : ALL) if (d.kind == k) l.add(d);
        return l;
    }
    /** Für "Zufall": bei Pops nur kleine, bei Kills nur große. */
    public static List<Def> pool(boolean kill) { List<Def> l = new ArrayList<>(ALL); l.removeIf(d -> kill == (d.kind == Kind.SMALL)); return l; }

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
        if (g.who == null) g.bill(Sp.GHOST, 0, y, 0, .95f, g.lite(.85f), f);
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
        if (g.who == null) for (float[] p : BODY) for (float x = p[0] + .06f; x < p[1]; x += .12f) for (float y = p[2] + .06f; y < p[3]; y += .125f) for (float z = p[4] + .06f; z < p[5]; z += .12f) {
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

    // ------------------------------------------------------------ Kill-Effekte

    /** Aufprall: Ringe am Boden, Lichtblitz und Brocken. */
    private static void impact(FxCanvas g, float t0, float life, float r, int c, int c2) {
        float q = (g.t - t0) / life; if (q <= 0 || q >= 1) return;
        g.bill(Sp.GLOW, 0, .5f, 0, r * .8f * (1 - q), c2, 1 - q); g.flat(Sp.SHOCK, 0, .06f, 0, r * 1.25f * out(q), 0, c, 1 - q); g.flat(Sp.SHOCK, 0, .08f, 0, r * .8f * out(q), 2, c2, 1 - q);
        for (int i = 0, n = g.n(26); i < n; i++) { float a = g.r(i, 70) * TAU, v = (.4f + g.r(i, 71)) * r * .8f, h = 1.2f + g.r(i, 72) * 2.2f, s = (.05f + .07f * g.r(i, 73)) * (1 - q * .6f); g.cube(cos(a) * v * out(q), Math.max(s, .1f + h * q * 1.8f - h * 2.2f * q * q), sin(a) * v * out(q), s, s, s, rot(q * 9 * g.rs(i, 74), q * 9, i), mix(0x2A2422, c, .25f + .4f * g.r(i, 75)), cl((1 - q) * 3), true); }
    }

    private static void reaper(FxCanvas g) {
        float f = g.fade(.4f, .7f), y = 1.35f + sin(g.t * 2) * .07f + (1 - out(g.seg(0, .7f))) * -.9f, sw = g.seg(1.25f, 1.6f), wind = g.seg(.7f, 1.25f), ang = wind * .75f - out(sw) * 2.5f; Vector3f r = g.right;
        g.flat(Sp.CIRCLE, 0, .05f, 0, 1.7f * out(g.seg(0, .5f)), g.t * .5f, g.c1, f * .8f);
        for (int i = 0, n = g.n(20); i < n; i++) { float a = g.r(i, 1) * TAU + g.t * .6f, d = .5f + g.r(i, 2) * 1.2f; g.bill(Sp.SMOKE, cos(a) * d, .22f + .25f * g.r(i, 3), sin(a) * d, .55f, .4f, i + g.t * .3f, mix(0x15101F, g.c1, .3f * g.r(i, 4)), f * .55f); }
        g.bill(Sp.GLOW, 0, y, 0, 1.9f, g.c1, f * .4f); g.bill(Sp.REAPER, 0, y, 0, 1.4f, 1.4f, sin(g.t * 1.6f) * .03f, mix(g.c1, 0x55506A, .45f), f);
        for (int s = -1; s <= 1; s += 2) { float x = s * .13f; g.dot(r.x * x + g.up.x * .66f, y + .66f * g.up.y, r.z * x + g.up.z * .66f, .11f + .02f * sin(g.t * 15), g.c2, f); } // Augen
        float hx = .92f, bx = 0; Vector3f v = g.front(.25f); float ox = v.x, oz = v.z;
        g.bill(Sp.SCYTHE, r.x * (hx + bx) + ox, y + .22f, r.z * (hx + bx) + oz, -1.15f, 1.15f, ang * .55f, mix(0xD8DCEB, g.c1, .25f), f);
        if (sw > 0 && g.t < 2.1f) { float q = g.seg(1.25f, 2.1f); g.flat(Sp.SLASH, 0, .95f, 0, 2.2f * out(q), 3.6f - q * 5, g.c2, 1 - q); g.flat(Sp.SLASH, 0, 1, 0, 2.05f * out(q), 3.6f - q * 5, 0xFFFFFF, 1 - q); g.flat(Sp.SHOCK, 0, .98f, 0, 2.5f * out(q), 0, g.c2, (1 - q) * .6f); }
        for (int i = 0, n = g.n(24); i < n; i++) { float t0 = 1.35f + g.r(i, 5) * .5f, q = (g.t - t0) / 1.2f; if (q < 0 || q > 1) continue; float a = g.r(i, 6) * TAU + q * 2, d = .3f + q * .9f; g.bill(Sp.FLAME, cos(a) * d, .6f + q * 2.2f, sin(a) * d, .1f * (1 - q * .5f), .2f * (1 - q * .5f), sin(q * 8 + i) * .4f, g.c2, sin(q * 3.14f)); }
    }

    private static void ko(FxCanvas g) {
        float hit = .3f, in = g.seg(0, hit), f = cl((g.dur - g.t) / .45f), a = g.t - hit, k = in < 1 ? 1 + 1.5f * (1 - in * in) : 1 + .16f * (float) Math.exp(-a * 7) * cos(a * 30), sh = in < 1 ? 0 : (float) Math.exp(-a * 5) * .09f, y = 1.55f + sin(g.t * 55) * sh, x = cos(g.t * 47) * sh; Vector3f r = g.right, u = g.up;
        if (in >= 1) {
            float q = g.seg(hit, hit + .7f);
            for (int i = 0; i < 18; i++) { float w = i / 18f * TAU + .1f, l0 = .75f + out(q) * .5f, l1 = l0 + .55f + .5f * g.r(i, 1); float dx = cos(w) * 1.35f, dy = sin(w) * .85f; g.beam(Sp.PILLAR, r.x * dx * l1 + u.x * dy * l1, y + dy * u.y * l1, r.z * dx * l1 + u.z * dy * l1, r.x * dx * l0, y + dy * l0, r.z * dx * l0, .09f, g.col(i % 2), f * (1 - q * .55f)); }
            if (q < 1) { g.bill(Sp.SHOCK, 0, y, 0, 2.7f * out(q), g.c2, 1 - q); g.flat(Sp.SHOCK, 0, .05f, 0, 2.8f * out(q), 0, g.c1, 1 - q); }
            for (int i = 0; i < 6; i++) { float w = i * 1.05f + .5f, d = 1.35f + .15f * sin(g.t * 4 + i); g.bill(Sp.STAR, r.x * cos(w) * d, y + sin(w) * d * .72f, r.z * cos(w) * d, .17f, .17f, g.t * 2 + i, g.c1, f * out(q)); }
        }
        g.bill(Sp.GLOW, 0, y, 0, 1.7f, 1.1f, 0, g.c2, f * .5f * in);
        for (int i = 4; i >= 0; i--) { Vector3f v = g.front(.12f + (4 - i) * .05f); g.bill(Sp.KO, r.x * (x + i * .022f) + v.x, y - i * .028f, r.z * (x + i * .022f) + v.z, 1.32f * k, .66f * k, .1f, i == 0 ? g.c1 : mix(g.c2, 0, .35f), f * in); } // mit Tiefe
        burst(g, hit, 1.5f, 2.3f, 26, .2f, .8f);
    }

    private static void meteor(FxCanvas g) {
        float h = .75f, q = g.seg(0, h);
        if (q < 1) {
            float e = q * q, x = (1 - e) * 4.2f, y = .3f + (1 - e) * 7.5f;
            g.flat(Sp.TARGET, 0, .05f, 0, 1.3f - q * .4f, g.t * 3, g.c1, .9f); g.flat(Sp.GLOW, 0, .04f, 0, 1.8f * q, 0, g.c1, q);
            for (int i = 16; i > 0; i--) { float b = i * .13f, w = .62f * (1 - i / 20f); g.bill(Sp.FLAME, x + b * .5f * 1.1f + g.rs(i + (int) (g.t * 30), 1) * .1f, y + b * 1.05f, g.rs(i + (int) (g.t * 30), 2) * .1f, w, w * 1.5f, -.45f, g.col(1 - i / 16f), 1 - i / 18f); }
            g.bill(Sp.GLOW, x, y, 0, 1.2f, g.c1, .9f); g.bill(Sp.ROCK, x, y, 0, .62f, .62f, g.t * 7, mix(g.c1, 0xFFFFFF, .35f), 1); return;
        }
        float f = g.fade(.01f, .7f); impact(g, h, 1.3f, 2.9f, g.c1, g.c2);
        for (int i = 0; i < 9; i++) { float a = i / 9f * TAU + g.r(i, 3), l = .9f + g.r(i, 4) * .8f, m = l * .5f, k = out(g.seg(h, h + .3f)), b = a + g.rs(i, 5) * .35f; g.beam(0, .06f, 0, cos(a) * m * k, .06f, sin(a) * m * k, .11f, g.c1, f); g.beam(cos(a) * m * k, .06f, sin(a) * m * k, cos(b) * l * k, .06f, sin(b) * l * k, .07f, g.col(.4f), f); } // glühende Risse
        g.flat(Sp.GLOW, 0, .05f, 0, 1.3f, 0, g.c1, f); g.bill(Sp.ROCK, 0, .22f, 0, .55f, .5f, .6f, mix(g.c1, 0x6A4A3A, .45f), f);
        for (int i = 0, n = g.n(24); i < n; i++) { float w = (g.r(i, 6) + g.t * .75f) % 1, a = g.r(i, 7) * TAU, d = g.r(i, 8) * .9f; if (i % 3 == 0) g.bill(Sp.SMOKE, cos(a) * d, .3f + w * 2.6f, sin(a) * d, .35f + w * .6f, .35f + w * .6f, i + w, 0x3A3330, f * .6f * sin(w * 3.14f)); else g.bill(Sp.FLAME, cos(a) * d, .15f + w * 1.1f, sin(a) * d, .2f * (1 - w), .36f * (1 - w), 0, g.col(1 - w), f * (1 - w)); }
    }

    private static void tomb(FxCanvas g) {
        float up = out(g.seg(.15f, .75f)), f = g.fade(.15f, .7f), y = -1.05f + up * 1.85f, sh = g.t < .8f ? sin(g.t * 70) * .025f : 0, w = 1.05f; Vector3f c = g.cam;
        float yaw = g.ortho ? .35f : (float) Math.atan2(c.x, c.z); Vector3f u = new Vector3f(cos(yaw), 0, -sin(yaw)), n = new Vector3f(sin(yaw), 0, cos(yaw)); int st = mix(g.c1, 0xFFFFFF, .3f);
        g.flat(Sp.GLOW, 0, .03f, 0, 1.9f, 0, g.c2, f * .5f);
        for (int i = 4; i >= 0; i--) if (up > 0) { float z = .2f - i * .07f; // Stein mit Dicke; der Teil unter der Erde wird abgeschnitten
            float vis = cl((y + w) / (2 * w)), cy = y + w - vis * w; g.partRows(Sp.TOMB, vis, sh + n.x * z, cy, n.z * z, new Vector3f(u).mul(w), new Vector3f(0, -w * vis, 0), i == 0 ? st : mix(st, 0, .5f), f); }
        for (int i = 0, m = g.n(20); i < m; i++) { float a = g.r(i, 1) * TAU, q = g.seg(.15f + g.r(i, 2) * .4f, .9f + g.r(i, 2) * .4f); if (q > 0 && q < 1) { float d = .5f + q * .6f; g.cube(cos(a) * d, Math.max(.05f, q * 1.5f * g.r(i, 3) - q * q * 1.3f), sin(a) * d, .05f, .05f, .05f, rot(q * 5, i, 0), 0x5A4632, 1 - q * q, true); } }
        for (int i = 0, m = g.n(18); i < m; i++) { float a = g.r(i, 4) * TAU + g.t * .25f, d = .7f + g.r(i, 5) * 1.1f; g.bill(Sp.SMOKE, cos(a) * d, .2f, sin(a) * d, .6f, .3f, i, mix(g.c1, 0xFFFFFF, .4f), f * .35f); } // Nebel
        for (int s = -1; s <= 1; s += 2) for (int k = 0; k < 2; k++) { float x = s * (.78f + k * .26f), z = .42f + k * .1f, px = u.x * x + n.x * z, pz = u.z * x + n.z * z, h = .3f - k * .1f; g.beam(px, 0, pz, px, h, pz, .09f, 0xEFE6D0, f * up); g.bill(Sp.FLAME, px, h + .1f, pz, .07f, .13f + .02f * sin(g.t * 20 + s + k), 0, 0xFFB03A, f * up); g.bill(Sp.GLOW, px, h + .1f, pz, .3f, 0xFFB03A, f * up * .5f); }
        float q = g.seg(1.1f, 3.5f); if (q > 0) { float gy = 1.5f + q * 2.2f, al = sin(q * 3.14f) * f; g.bill(Sp.GLOW, sin(g.t * 2.5f) * .15f, gy, 0, .95f, g.c2, al * .5f); if (g.who == null) g.bill(Sp.GHOST, sin(g.t * 2.5f) * .15f, gy, 0, .72f, .72f, sin(g.t * 2.5f) * .12f, g.lite(.4f), al); g.flat(Sp.RING, sin(g.t * 2.5f) * .15f, gy + .8f, 0, .26f, 0, 0xFFE28A, al); }
    }

    static Vector3f path(float s) { float a = s * 2.5f, rr = .55f + .75f * sin(cl(s / 3.4f) * 3.14f); return new Vector3f(cos(a) * rr, .15f + s * .95f, sin(a) * rr); }
    private static void dragon(FxCanvas g) {
        float f = g.fade(.2f, .8f), head = .5f + g.t * 1.02f; int n = 34;
        g.flat(Sp.CIRCLE, 0, .05f, 0, 1.6f * out(g.seg(0, .5f)), -g.t, g.c2, f * .8f); g.pillar(0, 0, 0, .8f, 4, g.c2, f * .22f);
        Vector3f prev = null;
        for (int i = n; i >= 0; i--) { // Körper von hinten nach vorne
            float s = head - .1f - i * .085f; if (s < 0) { prev = null; continue; }
            Vector3f p = path(s); float w = .27f * (float) Math.sqrt(cl((n - i) / (float) n * 1.6f)) + .03f; int c = g.col(i / (float) n);
            if (prev != null) { g.beam(prev.x, prev.y, prev.z, p.x, p.y, p.z, w * 1.6f, c, f * .75f); g.beam(prev.x, prev.y, prev.z, p.x, p.y, p.z, w * .8f, mix(c, 0xFFFFFF, .45f), f * .9f); if (i % 2 == 0) g.bill(Sp.SHARD, p.x, p.y + w * .85f, p.z, .1f, .2f, 0, mix(c, 0xFFFFFF, .25f), f); } // Rückenzacken
            if (i % 3 == 0) g.bill(Sp.GLOW, p.x, p.y, p.z, w * 2.2f, c, f * .35f);
            prev = p;
        }
        Vector3f p = path(head), d = path(head + .06f).sub(p).normalize(), cr = new Vector3f(g.right); float dx = d.dot(cr), dy = d.dot(g.up); boolean l = dx < 0; float an = (float) Math.atan2(l ? -dy : dy, Math.abs(dx) + .35f);
        g.bill(Sp.GLOW, p.x, p.y, p.z, .95f, g.c1, f * .6f); g.billPart(Sp.DRAGON, 0, 1, p.x, p.y + .05f, p.z, l ? -.56f : .56f, .56f, an, mix(g.c1, 0xFFFFFF, .4f), f);
        for (int i = 0, m = g.n(18); i < m; i++) { float q = (g.r(i, 1) + g.t * 1.6f) % 1, o = .35f + q * 1.1f; g.bill(Sp.FLAME, p.x + d.x * o + g.rs(i, 2) * q * .28f, p.y + d.y * o + g.rs(i, 3) * q * .28f, p.z + d.z * o + g.rs(i, 4) * q * .28f, .14f * (1 - q * .4f), .2f * (1 - q * .4f), i, g.col(q), f * (1 - q)); } // Feueratem
        for (int i = 0, m = g.n(24); i < m; i++) { float q = (g.r(i, 5) + g.t * .5f) % 1, a = g.r(i, 6) * TAU; g.spark(cos(a) * 1.3f, q * 3.6f, sin(a) * 1.3f, .1f, 0, g.col(q), f * sin(q * 3.14f)); }
    }

    private static void hammer(FxCanvas g) {
        float h = .55f, q = g.seg(.1f, h), f = g.fade(.12f, .55f), y = 1.02f + (1 - in(q)) * 5.2f; int c = mix(0xC9D3E0, g.c1, .3f);
        g.flat(Sp.CIRCLE, 0, .05f, 0, 1.7f * out(g.seg(0, .35f)), g.t, g.c1, f * .7f);
        if (q < 1) g.beam(Sp.PILLAR, 0, y + 3.5f, 0, 0, y, 0, .8f, g.c1, .7f);
        impact(g, h, 1.1f, 2.7f, g.c1, g.c2);
        g.bill(Sp.GLOW, 0, y, 0, 1.6f, g.c1, f * .45f); g.bill(Sp.HAMMER, 0, y, 0, 1.15f, 1.15f, q < 1 ? 0 : sin((g.t - h) * 40) * .05f * (float) Math.exp(-(g.t - h) * 5), c, f);
        if (q >= 1) {
            for (int i = 0, n = 3 + g.n(5); i < n; i++) zap(g, i + (int) (g.t * 14) * 9, g.rs(i, 1) * .5f, .3f, g.rs(i, 2) * .5f, 1.9f * f, g.c1, f * .95f);
            for (int i = 0; i < 3; i++) { float s = g.seg(h + i * .3f, h + .22f + i * .3f); if (s <= 0 || s >= 1) continue; float x = 0, yy = 6, z = 0; for (int k = 0; k < 9; k++) { float nx = k == 8 ? 0 : g.rs(i * 9 + k, 3) * .5f, nz = k == 8 ? 0 : g.rs(i * 9 + k, 4) * .5f; g.laser(x, yy, z, nx, yy - .5f, nz, .16f, g.c2, 1 - s); x = nx; z = nz; yy -= .5f; } } // Blitze in den Stiel
            for (int i = 0; i < 8; i++) { float a = i / 8f * TAU + g.r(i, 5), l = 1.2f + g.r(i, 6), k = out(g.seg(h, h + .25f)); g.beam(0, .06f, 0, cos(a) * l * k, .06f, sin(a) * l * k, .08f, g.c1, f); }
        }
    }

    private static void orbital(FxCanvas g) {
        float fire = 1.05f, q = g.seg(0, fire), e = g.seg(fire, 2.8f), f = cl((g.dur - g.t) / .5f);
        g.flat(Sp.TARGET, 0, .05f, 0, 2.6f - 1.4f * out(q), g.t * 2.2f, g.c1, f); g.flat(Sp.TARGET, 0, .07f, 0, .8f + .25f * sin(g.t * 9), -g.t * 3, g.c2, f * .8f);
        if (e <= 0) { for (int i = 0; i < 6; i++) { float a = i / 6f * TAU + g.t * 1.6f, d = 2.3f * (1 - q * q) + .06f; g.laser(cos(a) * d * .4f, 11, sin(a) * d * .4f, cos(a) * d, .05f, sin(a) * d, .05f + .03f * q, g.c1, .35f + .6f * q); g.dot(cos(a) * d, .08f, sin(a) * d, .2f, g.c1, 1); } if ((int) (g.t * 12) % 2 == 0) g.flat(Sp.RING, 0, .06f, 0, 1.2f, 0, 0xFFFFFF, q); return; }
        float w = (e < .12f ? e / .12f : 1) * cl((1 - e) * 2.2f), b = w * (.85f + .1f * sin(g.t * 40));
        g.beam(0, 14, 0, 0, 0, 0, b * 2, g.c1, .5f); g.beam(0, 14, 0, 0, 0, 0, b * 1.15f, g.c1, 1); g.beam(0, 14, 0, 0, 0, 0, b * .55f, 0xFFFFFF, 1);
        for (int i = 0; i < 9; i++) { float s = (g.t * 1.5f + i / 9f) % 1; g.flat(Sp.RING, 0, 6 * (1 - s), 0, .55f + .5f * s, 0, g.c2, w * sin(s * 3.14f)); }
        g.bill(Sp.GLOW, 0, .4f, 0, 2.6f * w, 1.4f * w, 0, g.c2, .8f); impact(g, fire, 1.3f, 3, g.c1, g.c2);
        for (int i = 0; i < 3; i++) { float s = (g.t * 1.6f + i / 3f) % 1; g.flat(Sp.SHOCK, 0, .06f + i * .01f, 0, .6f + 2.6f * s, i, g.c1, (1 - s) * w); }
        for (int i = 0, n = g.n(16); i < n; i++) { float s = (g.r(i, 8) + g.t) % 1, a = g.r(i, 9) * TAU; g.bill(Sp.SMOKE, cos(a) * (.6f + s * 1.6f), .3f + s * .5f, sin(a) * (.6f + s * 1.6f), .5f, .4f, i, 0x4A3A36, (1 - s) * f * .5f); }
    }

    private static void nuke(FxCanvas g) {
        float fl = g.seg(0, .5f), f = cl((g.dur - g.t) / 1f), k = out(g.seg(.1f, 1.7f)), top = .5f + k * 2.5f, cr = .45f + k * 1.15f;
        g.bill(Sp.GLOW, 0, .7f, 0, 3.2f * (1 - fl), 0xFFFFFF, 1 - fl); impact(g, .05f, 1.4f, 3.2f, g.c1, g.c2);
        for (int i = 0; i < 2; i++) { float q = g.seg(.1f + i * .35f, 1.5f + i * .35f); if (q > 0 && q < 1) g.flat(Sp.SHOCK, 0, .07f + i * .5f * q, 0, 3.6f * out(q), i, g.lite(.5f), (1 - q) * .8f); }
        for (int i = 0, n = g.n(26); i < n; i++) { float s = (g.r(i, 1) + g.t * .45f) % 1, y = s * top, a = i * 2.4f + g.t, d = (.16f + .32f * (1 - s) * (1 - s)), h = cl(1.3f - g.p * 1.7f + (1 - s) * .1f); g.bill(Sp.SMOKE, cos(a) * d, .15f + y, sin(a) * d, .42f, .42f, i + s, mix(0x3B312D, g.col(g.r(i, 2)), h), f * .95f); } // Stiel
        for (int i = 0, n = g.n(24); i < n; i++) { float a = g.r(i, 3) * TAU + g.t * .3f, d = .6f + k * (1 + g.r(i, 4) * .8f); g.bill(Sp.SMOKE, cos(a) * d, .22f, sin(a) * d, .6f, .35f, i, 0x5A4D45, f * .6f); } // Staub am Boden
        for (int i = 0, n = g.n(44); i < n; i++) { // Kappe: rollt nach außen
            float a = i * 2.4f + g.t * .15f, ro = g.r(i, 5) * TAU + g.t * 2.2f, rr = cr * (.62f + .34f * cos(ro)), y = top + .15f + cr * .42f * sin(ro), heat = cl(1.35f - g.p * 1.5f - .45f * sin(ro)); float s = .5f + .35f * k * g.r(i, 6);
            g.bill(Sp.SMOKE, cos(a) * rr, y, sin(a) * rr, s, s, i + ro * .3f, mix(0x453A35, g.col(g.r(i, 7)), heat), f * .95f);
        }
        g.bill(Sp.GLOW, 0, top, 0, cr * 1.6f, g.c1, f * .5f * cl(1.4f - g.p * 1.6f)); g.flat(Sp.SMOKE, 0, top - .55f, 0, cr * .85f, g.t, g.lite(.6f), f * .5f);
    }

    private static void hands(FxCanvas g) {
        float f = g.fade(.2f, .4f), op = out(g.seg(0, .5f)) * (1 - in(g.seg(2.75f, 3.15f))), pull = in(g.seg(1.3f, 2.7f));
        for (int i = 0; i < 2; i++) g.flat(Sp.GLOW, 0, .03f + i * .01f, 0, 1.9f * op, 0, 0x050208, 1); g.flat(Sp.DISC, 0, .06f, 0, 2.1f * op, -g.t * 2, g.c1, 1); g.flat(Sp.RING, 0, .07f, 0, 1.75f * op, 0, g.c1, f);
        g.bill(Sp.GLOW, 0, 1.05f - pull * 1.7f, 0, 1, g.c2, f * .45f * (1 - pull)); if (pull < 1 && g.who == null) { float y = 1 - pull * 1.9f, sh = sin(g.t * 34) * .03f, vis = cl((y + .95f) / 1.9f); Vector3f u = new Vector3f(g.right.x, 0, g.right.z).normalize(.95f); g.partRows(Sp.GHOST, vis, sh, y + .95f - vis * .95f, 0, u, new Vector3f(0, -.95f * vis, 0), g.lite(.6f), f * .95f); }
        for (int i = 0; i < 11; i++) { // Hände greifen aus dem Boden
            float a = i / 11f * TAU + .2f, t0 = .3f + (i % 4) * .12f, up = back(g.seg(t0, t0 + .4f)) * (1 - pull * .95f) * op, d = i % 2 == 0 ? .95f : 1.5f, s = i % 2 == 0 ? .36f : .32f, len = (i % 2 == 0 ? .8f : .4f) * up, grab = .12f + .1f * sin(g.t * 5 + i * 2); if (up <= .02f) continue;
            float bx = cos(a) * d, bz = sin(a) * d, tx = cos(a) * (d - .3f), tz = sin(a) * (d - .3f), sx = bx * g.right.x + bz * g.right.z; int c = i % 3 == 0 ? g.c2 : g.c1;
            g.beam(bx, 0, bz, tx, len, tz, .13f, mix(c, 0xFFFFFF, .3f), f); g.bill(Sp.GLOW, tx, len + s * .5f, tz, s * 1.1f, c, f * .4f); g.bill(Sp.HAND, tx, len + s * .72f, tz, i % 2 == 0 ? s : -s, s, (sx > 0 ? 1 : -1) * (.25f + grab), mix(c, 0xFFFFFF, .4f), f);
        }
        for (int i = 0, n = g.n(30); i < n; i++) { float q = (g.r(i, 1) + g.t * .5f) % 1, a = g.r(i, 2) * TAU + q * 3, d = 1.8f * (1 - q * .6f); g.dot(cos(a) * d, q * 1.8f, sin(a) * d, .07f, g.col(g.r(i, 3)), f * sin(q * 3.14f)); }
        burst(g, 2.7f, .3f, 1.8f, 20, .2f, .5f);
    }

    private static void volcano(FxCanvas g) {
        float f = g.fade(.15f, .7f), up = back(g.seg(0, .4f));
        for (int l = 0; l < 6; l++) { float h = .8f * up, y0 = l / 6f * h, w = 1.15f - l * .155f; for (int k = 0; k < 8; k++) { float a = k / 8f * TAU + l * .4f; g.cube(cos(a) * w * .72f, y0 + h / 12, sin(a) * w * .72f, w * .34f, h / 11f + .02f, w * .34f, rot(0, -a, 0), mix(0x2C2320, 0x57463C, g.r(l * 8 + k, 1)), f, true); } } // Kegel
        for (int i = 0; i < 7; i++) { float a = i / 7f * TAU + .3f, q = g.seg(.35f + i * .05f, 1.2f); for (int k = 0; k < 5; k++) { float s = k / 5f, s2 = (k + 1) / 5f; if (s2 > q) break; float w1 = .3f + s * .95f, w2 = .3f + s2 * .95f, b = a + sin(s * 6 + i) * .15f, b2 = a + sin(s2 * 6 + i) * .15f; g.laser(cos(b) * w1, .85f * (1 - s) + .06f, sin(b) * w1, cos(b2) * w2, .85f * (1 - s2) + .06f, sin(b2) * w2, .1f, g.c1, f); } } // Lavaströme
        g.flat(Sp.GLOW, 0, .04f, 0, 2.1f, 0, g.c1, f * .7f); g.bill(Sp.GLOW, 0, 1, 0, 1.2f, g.c2, f * .8f);
        float er = g.fade(.4f, .8f);
        for (int i = 0, n = g.n(52); i < n; i++) { float q = (g.r(i, 2) + g.t * .85f) % 1, a = g.r(i, 3) * TAU, v = .3f + g.r(i, 4) * 1.5f, h = 1.8f + g.r(i, 5) * 1.6f, x = cos(a) * v * q, z = sin(a) * v * q, y = .85f + h * 4 * q * (1 - q) - .8f * q; float s = .13f + .1f * g.r(i, 6); g.dot(x, Math.max(.05f, y), z, s, g.col(1 - q), er); float q2 = Math.max(0, q - .05f); g.beam(Sp.PILLAR, cos(a) * v * q2, .85f + h * 4 * q2 * (1 - q2) - .8f * q2, sin(a) * v * q2, x, y, z, s * .5f, g.c1, er * .7f); }
        for (int i = 0, n = g.n(16); i < n; i++) { float q = (g.r(i, 7) + g.t * .4f) % 1; g.bill(Sp.SMOKE, sin(i * 3) * .3f + q * .4f, 1.3f + q * 2.4f, cos(i * 3) * .3f, .4f + q * .7f, .4f + q * .7f, i + q, mix(0x2A2320, g.c1, .3f * (1 - q)), f * .65f * sin(q * 3.14f)); }
    }

    private static void time(FxCanvas g) {
        float stop = 1.9f, e = g.seg(stop + .35f, 3.2f), f = g.fade(.25f, .3f), k = back(g.seg(0, .45f)), run = Math.min(g.t, stop), spin = run * run * 3.4f, y = 1.45f, z = 1.2f * k; Vector3f r = g.right, u = g.up; boolean frozen = g.t > stop; int c = frozen ? g.c2 : g.c1;
        g.flat(Sp.CLOCK, 0, .05f, 0, 2 * k, -run * 1.2f, c, f * .85f * (1 - e)); g.bill(Sp.GLOW, 0, y, 0, 1.9f, c, f * .4f * (1 - e));
        if (e <= 0) {
            g.bill(Sp.CLOCK, 0, y, 0, z, c, f); g.bill(Sp.CLOCK, 0, y, 0, z * .985f, 0xFFFFFF, f * .5f);
            for (int h = 0; h < 2; h++) { float a = h == 0 ? spin * 2 : spin / 2, l = z * (h == 0 ? .74f : .5f); g.laser(0, y, 0, (r.x * sin(a) + u.x * cos(a)) * l, y + (u.y * cos(a) + r.y * sin(a)) * l, (r.z * sin(a) + u.z * cos(a)) * l, h == 0 ? .1f : .14f, c, f); } g.dot(0, y, 0, .16f, c, f);
        } else {
            for (int i = 0; i < 25; i++) { float px = (i % 5 - 2) * .4f, py = (2 - i / 5) * .4f, d = 1 + out(e) * 1.1f, fx = px * d * z, fy = py * d * z - e * e * 1.4f, w = e * 5 * g.rs(i, 1); g.billPart(Sp.CLOCK, i, 5, r.x * fx + u.x * fy, y + fy * u.y, r.z * fx + u.z * fy, .2f * z, .2f * z, w, c, 1 - e); } // zerspringt
            g.bill(Sp.SHOCK, 0, y, 0, 2.6f * out(e), g.c2, 1 - e);
        }
        if (frozen) { float q = g.seg(stop, stop + .4f); g.flat(Sp.SHOCK, 0, .07f, 0, 3.2f * out(q), 0, g.c2, 1 - q); }
        for (int i = 0, n = g.n(34); i < n; i++) { float q = (g.r(i, 2) + run * .5f) % 1, a = g.r(i, 3) * TAU + run * 1.5f, d = .8f + g.r(i, 4) * 1.1f; g.spark(cos(a) * d, q * 2.9f, sin(a) * d, .12f, 0, mix(c, 0xFFFFFF, .3f), f * sin(q * 3.14f)); } // Funken bleiben in der Luft stehen
        burst(g, stop + .35f, y, 2.4f, 26, .2f, .9f);
    }

    private static void glitch(FxCanvas g) {
        float f = g.fade(.08f, .15f), di = g.seg(1.3f, 2.3f); int fr = (int) (g.t * 15); Vector3f r = g.right, u = new Vector3f(g.right.x, 0, g.right.z).normalize(.98f);
        int[] cs = {g.c1, g.c2, 0xFFFFFF};
        if (g.who == null) for (int c = 0; c < 3; c++) for (int i = 0; i < 9; i++) { // Figur in Streifen, jeder verrutscht
            if (g.r(i + fr * 9, 20) < di * 1.15f) continue;
            float j = (g.r(i + fr * 13, 21) > .62f ? g.rs(i + fr * 5, 22) * (.18f + di * .8f) : 0) + (c == 0 ? -.07f : c == 1 ? .07f : 0), y = 2 - (i + .5f) * .218f; g.row(Sp.GHOST, i, 9, r.x * j, y, r.z * j, u, .109f, cs[c], f * (c == 2 ? .85f : .7f)); }
        for (int i = 0, n = g.n(30); i < n; i++) { if (g.r(i + fr * 3, 1) < .45f) continue; float x = g.rs(i + fr * 7, 2) * (.7f + di * .9f), y = g.r(i + fr * 11, 3) * 2.2f, w = .04f + .2f * g.r(i + fr, 4), h = .02f + .05f * g.r(i + fr, 5); g.bill(Sp.SOLID, r.x * x, y, r.z * x, w, h, 0, cs[(i + fr) % 3], f * .85f); }
        for (int i = 0, n = g.n(34); i < n; i++) { float q = di * 1.3f - g.r(i, 6) * .3f; if (q <= 0) continue; float a = g.r(i, 7) * TAU, d = .25f + q * (.5f + g.r(i, 8)), s = .06f * cl(1.2f - q); g.cube(cos(a) * d, .2f + g.r(i, 9) * 1.7f + (int) (q * 6) / 6f * .8f, sin(a) * d, s, s, s, new Quaternionf(), cs[i % 3], f, true); } // Pixel lösen sich auf
        float sc = (g.t * 1.4f) % 1; g.flat(Sp.RING, 0, .05f + sc * 2.1f, 0, 1.05f, 0, g.c1, f * .8f); g.flat(Sp.HEX, 0, .05f, 0, 1.25f, 0, g.c2, f * .8f); g.flat(Sp.HEX, 0, .06f, 0, 1.6f * out(g.seg(0, .5f)), .5f, g.c1, f * .5f);
        for (int i = 0; i < 12; i++) g.billPart(Sp.GLYPHS, (int) (g.r(i + fr, 10) * 16), 4, r.x * (i % 2 == 0 ? 1.05f : -1.05f), .2f + i * .17f, r.z * (i % 2 == 0 ? 1.05f : -1.05f), .1f, .1f, 0, cs[i % 2], f * .8f);
    }

    private static void roses(FxCanvas g) {
        float f = g.fade(.2f, .7f), gr = out(g.seg(0, 1.5f)); g.flat(Sp.GLOW, 0, .03f, 0, 1.8f, 0, g.c1, f * .45f);
        for (int v = 0; v < 3; v++) { float px = 0, py = 0, pz = 0;
            for (int i = 0; i <= 26; i++) { float q = i / 26f; if (q > gr) break; float a = q * 7.2f + v * 2.094f, d = 1.05f - q * .5f + .1f * sin(q * 14 + v), x = cos(a) * d, z = sin(a) * d, y = .05f + q * 2.5f;
                if (i > 0) { g.beam(px, py, pz, x, y, z, .10f, mix(g.c2, 0, .35f), f); g.beam(px, py, pz, x, y, z, .055f, g.c2, f); }
                if (i % 3 == 1) { float s = .2f * cl((gr - q) * 8); g.bill(Sp.SHARD, x + cos(a) * .11f, y + .03f, z + sin(a) * .11f, .05f, .09f, i, mix(g.c2, 0xFFFFFF, .3f), f); Quaternionf r = rot(.7f, a, i); g.plane(Sp.LOTUS, x + cos(a + 1) * .14f, y + .05f, z + sin(a + 1) * .14f, r.transform(new Vector3f(s, 0, 0)), r.transform(new Vector3f(0, s, 0)), g.c2, f); }
                if (i % 5 == 3 || i == 26) { float s = (i == 26 ? .34f : .25f) * back(cl((gr - q) * 6 + (i == 26 ? g.seg(1.4f, 1.8f) : 0))); if (s > 0) { g.bill(Sp.GLOW, x, y, z, s * 1.7f, g.c1, f * .4f); g.bill(Sp.ROSE, x, y, z, s, s, i + v, g.c1, f); } }
                px = x; py = y; pz = z; } }
        float b = back(g.seg(1.5f, 2)); if (b > 0) { g.bill(Sp.GLOW, 0, 1.35f, 0, 1.1f * b, g.c1, f * .5f); g.bill(Sp.ROSE, 0, 1.35f, 0, .62f * b, .62f * b, g.t * .4f, g.c1, f); }
        for (int i = 0, n = g.n(40); i < n; i++) { float q = (g.r(i, 1) + g.t * .33f) % 1, a = g.r(i, 2) * TAU + q * 2, d = .3f + g.r(i, 3) * 1.4f; Quaternionf r = rot(g.t * 2 + i, a, g.t + i); g.plane(Sp.PETAL, cos(a) * d, 2.9f * (1 - q), sin(a) * d, r.transform(new Vector3f(.1f, 0, 0)), r.transform(new Vector3f(0, -.1f, 0)), mix(g.c1, 0, .25f * g.r(i, 4)), f * sin(q * 3.14f) * g.seg(.6f, 1.4f)); }
    }

    private static void vampire(FxCanvas g) {
        float f = g.fade(.4f, .7f), y = 2.1f; int blood = g.c1, bat = mix(g.c2, 0, .3f); Vector3f r = g.right;
        g.bill(Sp.GLOW, 0, y, 0, 2.2f, blood, f * .5f); g.bill(Sp.GLOW, 0, y, 0, 1.1f, mix(blood, 0xFF9080, .3f), f); g.bill(Sp.RING, 0, y, 0, .78f, mix(blood, 0xFFFFFF, .25f), f); // Blutmond
        for (int i = 0; i < 5; i++) { float a = i * 1.3f, d = .15f + .3f * g.r(i, 9); g.bill(Sp.GLOW, r.x * cos(a) * d, y + sin(a) * d, r.z * cos(a) * d, .2f, mix(blood, 0, .5f), f * .45f); }
        g.flat(Sp.GLOW, 0, .03f, 0, 2 * out(g.seg(0, .6f)), 0, blood, f * .7f); g.flat(Sp.RING, 0, .05f, 0, 1.6f * out(g.seg(0, .6f)), 0, blood, f);
        for (int i = 0, n = g.n(30); i < n; i++) { float t0 = g.r(i, 1) * .9f, q = (g.t - t0) / 2; if (q < 0 || q > 1) continue; float a = g.r(i, 2) * TAU + q * 4.5f * (i % 2 == 0 ? 1 : -1), d = .25f + out(q) * (.9f + g.r(i, 3) * 1.4f), yy = .5f + out(q) * (.6f + 2.6f * g.r(i, 4)) + sin(g.t * 6 + i) * .1f, s = .22f + .16f * g.r(i, 5), fl = .45f + .55f * Math.abs(sin(g.t * 17 + i * 2)); float x = cos(a) * d, z = sin(a) * d;
            g.bill(Sp.BAT, x, yy, z, s * 1.12f, s * 1.2f * fl, 0, blood, f * .9f * cl(q * 8) * cl((1 - q) * 4)); g.bill(Sp.BAT, x, yy, z, s, s * fl, 0, bat, f * cl(q * 8) * cl((1 - q) * 4)); }
        for (int i = 0, n = g.n(26); i < n; i++) { float q = (g.r(i, 6) + g.t * .7f) % 1, a = g.r(i, 7) * TAU, d = .3f + g.r(i, 8) * .9f; g.beam(Sp.PILLAR, cos(a) * d, 1.9f * (1 - q * q) + .25f, sin(a) * d, cos(a) * d, 1.9f * (1 - q * q) + .03f, sin(a) * d, .045f, blood, f * cl(q * 5)); if (q > .9f) g.flat(Sp.RING, cos(a) * d, .06f, sin(a) * d, (q - .9f) * 2.4f, 0, blood, f * (1 - q) * 10); } // Tropfen
    }

    // ------------------------------------------------------------ Kleine Pop-Effekte (kurz, etwa so groß wie ein Spieler)

    private static void sPulse(FxCanvas g) {
        for (int i = 0; i < 3; i++) { float q = g.seg(i * .12f, .6f + i * .14f); if (q > 0 && q < 1) { g.flat(Sp.SHOCK, 0, .15f + i * .75f, 0, .25f + .8f * out(q), i, g.col(i / 2f), 1 - q * q); g.flat(Sp.RING, 0, .15f + i * .75f, 0, .2f + .7f * out(q), 0, 0xFFFFFF, (1 - q) * .6f); } }
        for (int i = 0, n = g.n(12); i < n; i++) { float a = i / (float) n * TAU, d = .2f + out(g.p) * .85f; g.dot(cos(a) * d, .9f + g.p * .5f, sin(a) * d, .07f, g.col(i % 2), 1 - g.p); }
    }
    private static void sSparks(FxCanvas g) {
        float a = 1 - g.p; g.bill(Sp.GLOW, 0, 1, 0, .8f * a, g.c1, a); g.bill(Sp.SPARK, 0, 1, 0, 1.05f * a, 1.05f * a, .4f, 0xFFFFFF, a);
        for (int i = 0, n = g.n(24); i < n; i++) { Vector3f d = dir(i, n); float o = out(g.p) * (.65f + .4f * g.r(i, 1)), o2 = Math.max(0, o - .22f * a), gy = g.p * g.p * .45f; g.beam(Sp.PILLAR, d.x * o2, 1 + d.y * o2 - gy, d.z * o2, d.x * o, 1 + d.y * o - gy, d.z * o, .05f, g.col(g.r(i, 2)), a); g.dot(d.x * o, 1 + d.y * o - gy, d.z * o, .055f, g.col(g.r(i, 2)), a); }
    }
    private static void sShield(FxCanvas g) {
        float f = g.fade(.08f, .35f), k = back(g.seg(0, .28f)); g.bill(Sp.GLOW, 0, 1, 0, 1.1f * k, g.c1, f * .4f); g.bill(Sp.BUBBLE, 0, 1.03f, 0, 1.05f * k, 1.12f * k, 0, g.c1, f * .9f);
        for (int i = 0; i < 14; i++) { Vector3f d = dir(i, 14); float w = sin(cl(g.t * 2.4f - (1 - d.y) * .5f) * 3.14f); if (w > .02f) { Vector3f u = new Vector3f(d).cross(0, 1, 0); if (u.lengthSquared() < .01f) u.set(1, 0, 0); u.normalize(.33f); Vector3f v = new Vector3f(d).cross(u).normalize(.33f); g.plane(Sp.HEX, d.x * .95f, 1 + d.y * 1.02f, d.z * .95f, u, v, g.lite(.3f), f * w); } }
        g.bill(Sp.SHIELD, 0, 1.05f, 0, .42f * k, g.lite(.35f), f);
        float q = g.seg(.1f, .7f); if (q > 0 && q < 1) g.flat(Sp.RING, 0, .06f, 0, 1.1f * out(q), 0, g.c1, 1 - q);
    }
    private static void sOrbit(FxCanvas g) {
        float f = g.fade(.12f, .3f), rr = .8f * out(g.seg(0, .35f)) * (1 - in(g.seg(1, 1.3f)));
        for (int o = 0; o < 3; o++) { Quaternionf q = rot(o == 0 ? .25f : o == 1 ? 1.05f : -1.05f, 0, o * .5f); int c = g.col(o / 2f); Vector3f u = q.transform(new Vector3f(rr / .84f, 0, 0)), v = q.transform(new Vector3f(0, 0, rr / .84f)); g.plane(Sp.RING, 0, 1, 0, u, v, c, f * .45f);
            for (int i = 0; i < 9; i++) { float a = g.t * 8 + o * 2.1f - i * .13f; Vector3f p = q.transform(new Vector3f(cos(a) * rr, 0, sin(a) * rr)); if (i == 0) g.dot(p.x, 1 + p.y, p.z, .14f, c, f); else g.bill(Sp.GLOW, p.x, 1 + p.y, p.z, .1f * (1 - i / 10f), c, f * (1 - i / 9f)); } }
        g.dot(0, 1, 0, .2f + .04f * sin(g.t * 20), g.lite(.4f), f);
    }
    private static void sHearts(FxCanvas g) {
        float b = g.seg(0, .4f); if (b < 1) g.bill(Sp.HEART, 0, 1.1f, 0, .3f + .55f * out(b), g.c1, (1 - b) * .8f);
        for (int i = 0, n = g.n(11); i < n; i++) { float t0 = g.r(i, 1) * .35f, q = (g.t - t0) / .95f; if (q < 0 || q > 1) continue; float a = i / (float) n * TAU + g.r(i, 2), d = .25f + out(q) * .5f, s = (.10f + .09f * g.r(i, 3)) * back(cl(q * 4)); g.bill(Sp.HEART, cos(a) * d + sin(q * 7 + i) * .06f, .55f + out(q) * (.7f + .8f * g.r(i, 4)), sin(a) * d, s, s, sin(g.t * 6 + i) * .3f, g.col(g.r(i, 5)), 1 - q * q * q); }
    }
    private static void sStars(FxCanvas g) {
        float f = g.fade(.12f, .35f), y = 1.95f, rr = .55f * out(g.seg(0, .3f)); g.flat(Sp.RING, 0, y, 0, rr * 1.18f, 0, g.c1, f * .5f);
        for (int i = 0; i < 6; i++) { float a = i / 6f * TAU + g.t * 5; g.bill(Sp.STAR, cos(a) * rr, y + sin(g.t * 8 + i * 2) * .05f, sin(a) * rr, .16f, .16f, sin(g.t * 6 + i) * .4f, i % 2 == 0 ? g.c1 : g.lite(.5f), f); for (int k = 1; k < 5; k++) g.bill(Sp.GLOW, cos(a - k * .12f) * rr, y, sin(a - k * .12f) * rr, .06f, g.c1, f * (1 - k / 5f)); }
        for (int i = 0, n = g.n(12); i < n; i++) { float q = (g.r(i, 1) + g.t * .8f) % 1, a = g.r(i, 2) * TAU; g.spark(cos(a) * .55f, 1.9f - q * 1.3f, sin(a) * .55f, .09f, 0, g.c1, f * sin(q * 3.14f)); }
    }
    private static void sRunes(FxCanvas g) {
        float f = g.fade(.12f, .3f), rr = 1 - .35f * out(g.seg(.4f, 1.2f)); g.flat(Sp.CIRCLE, 0, .05f, 0, .95f * out(g.seg(0, .3f)), g.t * 2, g.c1, f);
        for (int i = 0; i < 12; i++) { float a = i / 12f * TAU + g.t * 3; g.billPart(Sp.RUNES, i, 4, cos(a) * rr * .8f, .35f + out(g.p) * 1.1f + (i % 2) * .16f, sin(a) * rr * .8f, .13f, .13f, 0, g.col(i % 3 / 2f), f); }
        g.flat(Sp.RING, 0, .3f + out(g.p) * 1.1f, 0, rr * .8f, 0, g.c2, f * .6f);
    }
    private static void sSpiral(FxCanvas g) {
        float f = g.fade(.05f, .4f), h = out(cl(g.t / .8f));
        for (int s = 0; s < 2; s++) { float px = 0, py = 0, pz = 0; for (int i = 0; i <= 22; i++) { float q = i / 22f; if (q > h) break; float a = q * 9 + s * 3.14f + g.t * 3, d = .62f - q * .22f, x = cos(a) * d, y = .05f + q * 2, z = sin(a) * d; if (i > 0) g.laser(px, py, pz, x, y, z, .075f, s == 0 ? g.c1 : g.c2, f * (.25f + .75f * cl(1 - (h - q) * 1.2f))); px = x; py = y; pz = z; } if (h < 1) g.dot(px, py, pz, .15f, s == 0 ? g.c1 : g.c2, f); }
        burst(g, .7f, 2, .6f, 12, .12f, .5f);
    }
    private static void sHex(FxCanvas g) {
        float f = g.fade(.05f, .3f);
        for (int row = 0; row < 4; row++) for (int i = 0; i < 7; i++) { float a = (i + (row % 2) * .5f) / 7f * TAU + .2f, w = cl(g.t * 5 - row * .35f - g.r(row * 7 + i, 1) * .5f), w2 = cl((g.t - .55f) * 4 - g.r(row * 7 + i, 2)), d = .66f + w2 * .35f; if (w <= 0 || w2 >= 1) continue; float s = .3f * back(w); g.plane(Sp.HEX, cos(a) * d, .3f + row * .47f, sin(a) * d, new Vector3f(-sin(a) * s, 0, cos(a) * s), new Vector3f(0, -s, 0), g.col(g.r(row * 7 + i, 3)), f * (1 - w2)); }
        g.flat(Sp.HEX, 0, .05f, 0, 1 * out(g.seg(0, .4f)), g.t, g.c1, f * .7f);
    }
    private static void sClaw(FxCanvas g) {
        for (int i = 0; i < 2; i++) { float q = g.seg(i * .16f, .42f + i * .2f); if (q <= 0 || q >= 1) continue; float s = .85f + .15f * out(q), a = 1 - q * q; g.bill(Sp.GLOW, 0, 1.05f, 0, .9f * (1 - q), g.c1, a * .7f); g.bill(Sp.CLAW, 0, 1.05f, 0, i == 0 ? s : -s, s, i == 0 ? 0 : .15f, g.c1, a); g.bill(Sp.CLAW, 0, 1.05f, 0, (i == 0 ? s : -s) * .97f, s * .97f, i == 0 ? 0 : .15f, 0xFFFFFF, a * (1 - q)); }
        for (int i = 0, n = g.n(14); i < n; i++) { Vector3f d = dir(i, n); float q = g.seg(.05f, .75f), o = out(q) * .95f; g.beam(d.x * o * .75f, 1 + d.y * o * .75f, d.z * o * .75f, d.x * o, 1 + d.y * o - q * q * .3f, d.z * o, .03f, g.col(g.r(i, 1) * .6f), 1 - q); }
    }
    private static void sConfetti(FxCanvas g) {
        int[] cs = {g.c1, g.c2, 0xFFE14D, 0x5CFF8A, 0xFF6B4B};
        for (int i = 0, n = g.n(46); i < n; i++) { Vector3f d = dir(i, n); float o = out(cl(g.t / .7f)) * (.4f + .55f * g.r(i, 1)), y = 1.5f + d.y * o * .7f + .35f * out(cl(g.t * 3)) - g.t * g.t * .75f; if (y < .04f) y = .04f; Quaternionf r = rot(g.t * 9 * g.rs(i, 2) + i, g.t * 7, g.t * 6 * g.rs(i, 3)); float w = .055f; g.plane(Sp.SOLID, d.x * o, y, d.z * o, r.transform(new Vector3f(w, 0, 0)), r.transform(new Vector3f(0, w * .55f, 0)), cs[i % 5], g.fade(.02f, .35f)); }
    }
    private static void sHeal(FxCanvas g) {
        float f = g.fade(.1f, .35f); g.flat(Sp.RING, 0, .05f + out(g.p) * 1.8f, 0, .75f, 0, g.c1, f * .9f); g.flat(Sp.GLOW, 0, .04f, 0, 1, 0, g.c1, f * .6f); g.pillar(0, 0, 0, .55f, 2.1f, g.c1, f * .35f);
        for (int i = 0, n = g.n(11); i < n; i++) { float t0 = g.r(i, 1) * .45f, q = (g.t - t0) / .85f; if (q < 0 || q > 1) continue; float a = i * 2.4f, d = .3f + .4f * g.r(i, 2), s = .08f + .07f * g.r(i, 3); g.bill(Sp.PLUS, cos(a) * d, .25f + out(q) * 1.6f, sin(a) * d, s, i % 3 == 0 ? g.c2 : g.c1, sin(q * 3.14f)); }
    }
    private static void sClover(FxCanvas g) {
        float f = g.fade(.1f, .35f), k = back(g.seg(0, .35f)), y = 1.05f + out(g.p) * .35f; g.bill(Sp.GLOW, 0, y, 0, .85f * k, g.c1, f * .5f);
        for (int i = 0; i < 10; i++) { float a = i / 10f * TAU + g.t, l = .75f * k; Vector3f d = new Vector3f(g.right).mul(cos(a)).add(new Vector3f(g.up).mul(sin(a))); g.beam(Sp.PILLAR, d.x * l, y + d.y * l, d.z * l, d.x * .1f, y + d.y * .1f, d.z * .1f, .09f, g.c2, f * .45f); }
        Vector3f v = g.front(.2f); g.bill(Sp.CLOVER, v.x, y, v.z, .46f * k, .46f * k, sin(g.t * 5) * .25f, g.c1, f);
        for (int i = 0, n = g.n(9); i < n; i++) { float q = cl(g.t / 1.2f), a = i / (float) n * TAU, d = .35f + out(q) * .5f; g.bill(Sp.CLOVER, cos(a) * d, y - .15f + out(q) * .4f - q * q * .7f, sin(a) * d, .1f, .1f, g.t * 4 + i, g.lite(.25f), f); g.spark(cos(a + .35f) * d, y + .1f - q * .4f, sin(a + .35f) * d, .1f, 0, g.c2, f); }
    }
    private static void sNotes(FxCanvas g) {
        float f = g.fade(.1f, .3f);
        for (int l = 0; l < 3; l++) { float px = 0, py = 0, pz = 0; for (int i = 0; i <= 16; i++) { float a = i / 16f * 4.6f + g.t * 2.4f, x = cos(a) * .72f, z = sin(a) * .72f, y = .85f + l * .13f + sin(a * 2 + g.t * 3) * .12f + i * .03f; if (i > 0) g.beam(px, py, pz, x, y, z, .022f, g.col(l / 2f), f * sin(i / 16f * 3.14f)); px = x; py = y; pz = z; } } // Notenlinien
        for (int i = 0, n = g.n(8); i < n; i++) { float q = cl((g.t - i * .05f) / 1.1f), a = i / (float) n * TAU + g.t * 2.4f, d = .72f; g.bill(Sp.NOTE, cos(a) * d, .75f + out(q) * .7f + (i % 3) * .15f, sin(a) * d, .15f, .15f, sin(g.t * 7 + i) * .3f, java.awt.Color.HSBtoRGB(i / (float) n * .5f + .25f, .55f, 1) & 0xFFFFFF, f * cl(q * 6)); }
    }

    // ------------------------------------------------------------ Hai, Kraken, Guillotine, Kanone, Schatten, Medusa, Höllentor, Totem

    /** Waagerecht nach rechts (vom Betrachter aus). */
    static Vector3f rh(FxCanvas g) { Vector3f v = new Vector3f(g.right.x, 0, g.right.z); return v.lengthSquared() < 1e-6f ? v.set(1, 0, 0) : v.normalize(); }
    /** Ersatz-Figur, wenn kein Gegner mitspielt. */
    private static void ghost(FxCanvas g, float x, float y, float z, float a) { if (g.who == null && a > 0) g.bill(Sp.GHOST, x, y, z, .8f, g.lite(.6f), a); }
    /** Aufrechtes Bild, der Teil unter dem Boden wird abgeschnitten. (x, y, z) = Mitte, u = halbe Breite. */
    private static void rise(FxCanvas g, Sp s, float x, float y, float z, Vector3f u, float h, int rgb, float a) {
        float vis = cl((y + h) / (2 * h)); if (vis > 0) g.partRows(s, vis, x, y + h - vis * h, z, u, new Vector3f(0, -h * vis, 0), rgb, a);
    }
    private static Vector3f bez(Vector3f a, Vector3f b, Vector3f c, Vector3f d, float q) { float p = 1 - q; return new Vector3f(a).mul(p * p * p).add(new Vector3f(b).mul(3 * p * p * q)).add(new Vector3f(c).mul(3 * p * q * q)).add(new Vector3f(d).mul(q * q * q)); }
    /** Schlauch aus Kugeln (Tentakel, Schlange): a, d = Enden, b, c = Biegung. */
    private static void tube(FxCanvas g, Vector3f a, Vector3f b, Vector3f c, Vector3f d, int n, float r0, float r1, int col, int spots, float al) {
        for (int i = 0; i < n; i++) { float q = i / (n - 1f), r = r0 + (r1 - r0) * q; Vector3f p = bez(a, b, c, d, q); if (p.y < -r) continue;
            g.bill(Sp.BALL, p.x, p.y, p.z, r, i % 2 == 0 ? col : mix(col, 0, .12f), al); if (spots != 0 && i % 2 == 1) { Vector3f f = g.near(r * .9f); g.bill(Sp.BALL, p.x + f.x, p.y - r * .25f, p.z + f.z, r * .36f, spots, al); } }
    }
    /** Kette von a nach b, q = wie weit sie schon ist. */
    private static void chain(FxCanvas g, Vector3f a, Vector3f b, float q, int n, int col, float al) {
        Vector3f d = new Vector3f(b).sub(a); float l = d.length() / n * .72f; d.normalize(); Vector3f s1 = new Vector3f(d).cross(0, 1, 0).normalize(), s2 = new Vector3f(d).cross(s1).normalize();
        for (int i = 0; i < n * q; i++) { float k = (i + .5f) / n; Vector3f p = new Vector3f(a).lerp(b, k); p.y -= sin(k * 3.14f) * .1f * (1 + .4f * sin(g.t * 40 + i)); g.plane(Sp.CHAIN, p.x, p.y, p.z, new Vector3f(i % 2 == 0 ? s1 : s2).mul(l * 1.05f), new Vector3f(d).mul(-l), mix(col, 0xFFFFFF, i % 2 * .3f), al); }
    }
    /** Wasserspritzer ab t0. */
    private static void splash(FxCanvas g, float t0, float r, float up, int n, int col) {
        float T = g.t - t0; if (T <= 0 || T > 1) return; g.flat(Sp.SHOCK, 0, .07f, 0, r * 1.5f * out(T), 0, col, 1 - T);
        for (int i = 0, m = g.n(n); i < m; i++) { float a = g.r(i, 70) * TAU, d = r * (.35f + (.3f + g.r(i, 71)) * T), y = up * (.4f + g.r(i, 72) * .8f) * T - 5.5f * T * T; if (y < 0) continue; float s = .05f + .07f * g.r(i, 73); g.bill(Sp.BALL, cos(a) * d, y, sin(a) * d, s, s * 1.3f, 0, mix(col, 0xFFFFFF, .35f + .4f * g.r(i, 74)), .85f * (1 - T * .6f)); }
    }
    private static void water(FxCanvas g, float r, int deep, float a) {
        g.flat(Sp.GLOW, 0, .03f, 0, r * 1.25f, 0, deep, a); g.flat(Sp.GLOW, 0, .035f, 0, r, 0, deep, a);
        for (int i = 0; i < 4; i++) { float q = (g.t * .55f + i / 4f) % 1; g.flat(Sp.RING, 0, .045f + i * .004f, 0, r * (.25f + q * .95f), i, g.c2, a * .75f * sin(q * 3.14f)); }
    }

    /** Höhe vom Hai (Mitte). */
    static float sharkY(float t) { float up = out(cl((t - .95f) / .28f)), dn = in(cl((t - 1.7f) / .6f)); return -1.7f + up * 2.85f - cl((t - 1.25f) / .35f) * .2f - dn * 3; }
    private static void shark(FxCanvas g) {
        float f = g.fade(.25f, .4f), y = sharkY(g.t), bite = in(g.seg(1.24f, 1.36f)), sh = g.t > 1.34f && g.t < 1.75f ? sin(g.t * 45) * .05f : 0; Vector3f r = rh(g);
        if (g.rear()) {
            water(g, 1.9f, 0x0B2740, f);
            float w = g.t * 5.2f, fa = Math.min(cl(g.t / .3f), 1 - g.seg(.85f, .97f)), away = g.seg(2.25f, 3); if (away > 0) { fa = sin(away * 3.14f); }
            for (int i = 0; i < 1 && fa > 0; i++) { Vector3f p = away > 0 ? g.near(-1 - away * 2).add(new Vector3f(r).mul(away)) : new Vector3f(cos(w) * 1.45f, 0, sin(w) * 1.45f); float dir = away > 0 ? 1 : -sin(w) * r.x + cos(w) * r.z; // Flosse kreist
                float fw = .34f * (Math.abs(dir) < .35f ? .35f : 1) * (dir > 0 ? 1 : -1); rise(g, Sp.FIN, p.x, .28f + .04f * sin(g.t * 9), p.z, new Vector3f(r).mul(-fw), .36f, g.c1, fa); g.flat(Sp.RING, p.x, .06f, p.z, .5f, 0, g.lite(.6f), fa * .7f); }
            if (y > -1.4f) { Vector3f p = g.near(-.42f); rise(g, Sp.SHARK, p.x + r.x * sh, y - bite * .3f, p.z + r.z * sh, new Vector3f(r).mul(1.3f), 1.45f, g.c1, 1); }
        }
        if (g.fore()) {
            if (y > -1.4f) { Vector3f p = g.near(.48f); float jy = y - .12f + bite * .78f, lo = jy - 1.3f; Vector3f jw = new Vector3f(r).mul(1.3f - .24f * bite); int jc = g.lite(.25f);
                if (lo > 0) g.row(Sp.JAW, 14, 16, p.x + r.x * sh, lo / 2 + .03f, p.z + r.z * sh, jw, lo / 2 + .06f, jc, 1); rise(g, Sp.JAW, p.x + r.x * sh, jy, p.z + r.z * sh, jw, 1.45f, jc, 1); } // unten bis zum Boden verlängert
            if (g.t < 1.34f) ghost(g, 0, Math.max(.9f, y - .1f), 0, f);
            splash(g, .95f, 1.5f, 6, 46, g.c2); splash(g, 1.95f, 1.4f, 4.5f, 34, g.c2);
            float b = g.seg(1.33f, 1.55f); if (b > 0 && b < 1) { Vector3f p = g.near(.7f); for (int i = 0; i < 7; i++) { float a = i / 7f * TAU; g.beam(p.x + r.x * cos(a) * (.9f + b * .4f), y + sin(a) * (.8f + b * .4f), p.z + r.z * cos(a) * (.9f + b * .4f), p.x + r.x * cos(a) * (1.1f + b * .9f), y + sin(a) * (1 + b * .9f), p.z + r.z * cos(a) * (1.1f + b * .9f), .07f, 0xFFFFFF, 1 - b); } }
            for (int i = 0; i < 9; i++) { float q = g.seg(2.3f + i * .06f, 2.9f + i * .03f); if (q > 0 && q < 1) g.bill(Sp.BUBBLE, g.rs(i, 5) * .5f, q * (.5f + g.r(i, 6) * .9f), g.rs(i, 7) * .5f, .07f + .1f * g.r(i, 8), g.lite(.6f), 1 - q); }
        }
    }

    /** Wo der Kraken das Opfer gerade hat (Füße). */
    static Vector3f krakenPos(FxCanvas g) {
        float t = g.t, lift = out(g.seg(.85f, 1.3f)), slam = in(g.seg(2.18f, 2.36f)), w = (t - 1.25f) * 7.5f, sw = g.seg(1.25f, 1.5f) * (1 - slam), dn = in(g.seg(2.65f, 3.2f));
        Vector3f p = rh(g).mul(sin(w) * 1.05f * sw); return p.add(0, lift * (1 - slam) * (1.15f + .35f * cos(w * 2) * sw) - dn * 2.2f, 0);
    }
    private static void kraken(FxCanvas g) {
        float f = g.fade(.25f, .35f), sink = in(g.seg(2.7f, 3.35f)), H = 1.9f * g.personScale; int c = g.c1; Vector3f r = rh(g), p = krakenPos(g);
        if (g.rear()) {
            water(g, 2.1f, 0x12061E, f); g.flat(Sp.DISC, 0, .06f, 0, 2.2f * out(g.seg(0, .5f)), -g.t * 2, mix(g.c2, 0, .35f), f * .8f);
            float up = back(g.seg(.2f, .75f)) * (1 - sink), y = -1.35f + up * 2.5f; Vector3f k = g.near(-1.4f); rise(g, Sp.KRAKEN, k.x, y, k.z, new Vector3f(r).mul(1.35f + .03f * sin(g.t * 5)), 1.35f, c, 1);
            for (int s = -1; s <= 1; s += 2) if (y > .3f) { Vector3f e = g.near(-1.33f).add(new Vector3f(r).mul(s * .41f)); g.bill(Sp.GLOW, e.x, y - .43f, e.z, .34f, 0xFFE24A, .55f + .2f * sin(g.t * 8)); }
        }
        for (int i = 0; i < 7; i++) { // Arme rundherum
            float a = i / 7f * TAU + .45f, up = out(g.seg(.25f + i % 3 * .1f, .85f + i % 3 * .1f)) * (1 - sink), x = cos(a), z = sin(a), s = sin(g.t * 3.2f + i * 1.7f), l = 1.5f + .5f * g.r(i, 1); if (up <= .02f) continue;
            Vector3f n = g.near(1); boolean front = x * n.x + z * n.z > 0; if (front ? !g.fore() : !g.rear()) continue; if (front) l *= .55f; // vorne kürzer, damit man das Opfer sieht
            Vector3f b = new Vector3f(x, 0, z).mul(1.45f); tube(g, b, new Vector3f(b).add(x * .35f, l * .5f * up, z * .35f), new Vector3f(b).add(-x * .3f * s, l * up, -z * .3f * s), new Vector3f(b).add(x * (.45f + .35f * s), l * (.95f + .15f * s) * up, z * (.45f + .35f * s)), 19, .19f, .06f, mix(c, 0, front ? 0 : .2f), mix(c, 0xFFFFFF, .55f), 1);
        }
        if (g.fore()) { // Fangarm und Umwicklung
            float reach = out(g.seg(.5f, .85f)) * (1 - g.seg(3.1f, 3.3f)); Vector3f b = new Vector3f(r).mul(1.15f).add(g.near(.25f)), hip = new Vector3f(p).add(0, H * .48f, 0), e = new Vector3f(b).add(0, .2f, 0).lerp(new Vector3f(hip).add(new Vector3f(r).mul(.4f * g.personScale)), reach);
            if (reach > .02f) tube(g, b, new Vector3f(b).add(r.x * .5f, 1.5f * reach, r.z * .5f), new Vector3f(e).add(r.x * .8f, .3f, r.z * .8f), e, 24, .2f, .11f, c, mix(c, 0xFFFFFF, .55f), 1);
        }
        float coil = g.seg(.8f, 1.05f); Vector3f n = g.near(1); for (int i = 0; i < 40 * coil; i++) { float a = i / 40f * TAU * 2, x = cos(a) * r.x + sin(a) * n.x, z = cos(a) * r.z + sin(a) * n.z; if (sin(a) > 0 ? !g.fore() : !g.rear()) continue; float R = .56f * g.personScale, y = p.y + H * (.40f + i / 40f * .16f); if (y > 0) g.bill(Sp.BALL, p.x + x * R, y, p.z + z * R, .1f, i % 2 == 0 ? c : mix(c, 0, .12f), 1); }
        if (g.fore()) { ghost(g, p.x, p.y + .9f, p.z, f * (1 - sink)); splash(g, .25f, 1.6f, 4, 30, g.c2); splash(g, 2.34f, 1.9f, 5.5f, 44, g.c2); splash(g, 2.95f, 1.3f, 3.5f, 24, g.c2); }
    }

    /** Punkt im gedrehten Gestell: x nach rechts, z zum Betrachter hin (yaw wie die Figur). */
    static Vector3f loc(float yaw, float x, float y, float z) { return new Vector3f(x * cos(yaw) + z * sin(yaw), y, -x * sin(yaw) + z * cos(yaw)); }
    static final float NECK = .74f;
    private static void guillotine(FxCanvas g) {
        float yaw = g.yaw0, f = g.fade(.05f, .45f), up = back(g.seg(0, .35f)), h = 2.9f * up; Quaternionf q = new Quaternionf().rotationY(yaw); int wood = g.c1, dark = mix(wood, 0, .35f);
        float lift = out(g.seg(.45f, .95f)), drop = in(g.seg(1.12f, 1.32f)), by = (1.45f + lift * .95f) * (1 - drop) + 1.0f * drop; if (g.seg(0, .35f) < 1) by = Math.min(by, h - .5f);
        if (g.rear()) {
            Vector3f b = loc(yaw, 0, NECK - .27f, -.8f); g.cube(b.x, b.y * up, b.z, .3f, .05f, .72f, q, dark, f, true); for (int s = -1; s <= 1; s += 2) { Vector3f l = loc(yaw, s * .2f, .2f, -1.4f); g.cube(l.x, l.y * up, l.z, .05f, .22f, .05f, q, dark, f, true); }
            g.flat(Sp.GLOW, 0, .03f, 0, 1.7f, 0, 0x120A08, f * .8f);
        }
        if (g.fore()) {
            Vector3f lo = loc(yaw, 0, .32f, -.03f), hi = loc(yaw, 0, 1.06f, -.03f), top = loc(yaw, 0, h, 0), bl = loc(yaw, 0, by, .06f), u = loc(yaw, 1, 0, 0);
            if (g.t < 1.3f) ghost(g, 0, .9f, 0, f);
            g.cube(lo.x, lo.y * up, lo.z, .62f, .2f, .05f, q, wood, f, true); if (up > .4f) g.cube(hi.x, hi.y * up, hi.z, .62f, .11f, .05f, q, wood, f, true);
            if (g.t < 1.12f) g.beam(bl.x, by + .4f, bl.z, top.x, h, top.z, .05f, 0xE8D8B0, f); // Seil
            if (by > .3f) { g.plane(Sp.BLADE, bl.x, bl.y, bl.z, new Vector3f(u).mul(.6f), new Vector3f(0, -.45f, 0), g.c2, f); float gl = sin(g.seg(.95f, 1.12f) * 3.14f); if (gl > 0) g.spark(bl.x + u.x * .35f, by - .1f, bl.z + u.z * .35f, .5f * gl, 0, 0xFFFFFF, gl); }
            for (int s = -1; s <= 1; s += 2) { Vector3f p = loc(yaw, s * .7f, h / 2, 0), ft = loc(yaw, s * .7f, .06f, 0); g.cube(p.x, p.y, p.z, .08f, h / 2, .08f, q, wood, f, true); g.cube(ft.x, ft.y, ft.z, .12f, .06f, .4f, q, dark, f, true); }
            g.cube(top.x, h, top.z, .86f, .09f, .1f, q, dark, f, true);
            float k = g.seg(1.3f, 1.62f); if (k > 0 && k < 1) { Vector3f c = loc(yaw, 0, NECK + .1f, .15f); g.bill(Sp.GLOW, c.x, c.y, c.z, 1.1f, 0xFFFFFF, (1 - k) * .7f); g.bill(Sp.SLASH, c.x, c.y, c.z, 1.2f * out(k), .5f, .1f, 0xFFFFFF, 1 - k); for (int i = 0; i < 14; i++) { float a = g.r(i, 1) * TAU, d = .3f + k * (.6f + g.r(i, 2)); g.spark(c.x + u.x * cos(a) * d, Math.max(.05f, c.y + sin(a) * d - k * k), c.z + u.z * cos(a) * d, .13f, a, mix(g.c2, 0xFFE9A0, g.r(i, 3)), 1 - k); } }
        }
        burst(g, .02f, .25f, 1.3f, 14, .2f, .5f);
    }

    static final float TILT = 1.01f, FIRE = 1.6f;
    /** Punkt auf der Rohr-Achse der Kanone, d = Abstand vom hinteren Ende. */
    static Vector3f barrel(FxCanvas g, float d) { return rh(g).mul(-.9f + cos(TILT) * d).add(0, .45f + sin(TILT) * d, 0); }
    /** Flugbahn nach dem Schuss (Füße), T = Sekunden seit dem Schuss. */
    static Vector3f flight(FxCanvas g, float T) { return barrel(g, .8f + T * 5.6f).add(0, -1.3f * T * T, 0); }
    private static void cannon(FxCanvas g) {
        float T = g.t - FIRE, f = g.fade(.05f, .45f), pop = back(g.seg(0, .35f)), rec = T > 0 ? .3f * (float) Math.exp(-T * 5) * cos(T * 14) : 0, sw = 1 + g.seg(1.25f, FIRE) * (T < 0 ? .1f + .06f * sin(g.t * 60) : 0); Vector3f r = rh(g), m = barrel(g, 1.95f);
        Vector3f U = new Vector3f(r).mul(cos(TILT)).add(0, sin(TILT), 0), V = new Vector3f(r).mul(sin(TILT)).add(0, -cos(TILT), 0), c = barrel(g, .92f - rec).add(g.near(.42f)); int wood = 0x8A5A33;
        if (g.rear()) { Vector3f w = new Vector3f(r).mul(-.62f - rec * .5f).add(g.near(-.35f)); g.flat(Sp.GLOW, r.x * -.5f, .03f, r.z * -.5f, 1.4f, 0, 0x0A0A10, f * .8f); g.plane(Sp.WHEEL, w.x, .44f * pop, w.z, new Vector3f(r).mul(.44f * pop), new Vector3f(0, -.44f * pop, 0), mix(wood, 0, .45f), f); }
        if (!g.fore()) return;
        if (g.t < FIRE) ghost(g, m.x, m.y + .3f, m.z, f * g.seg(.5f, .9f));
        g.plane(Sp.CANNON, c.x, c.y, c.z, new Vector3f(U).mul(1.17f * pop), new Vector3f(V).mul(.62f * pop * sw), g.c1, f);
        Vector3f w = new Vector3f(r).mul(-.62f - rec * .5f).add(g.near(.56f)), rw = new Vector3f(r).mul(.46f * pop); float wa = -rec * 1.4f; g.plane(Sp.WHEEL, w.x, .46f * pop, w.z, new Vector3f(rw).mul(cos(wa)).add(0, sin(wa) * .46f * pop, 0), new Vector3f(rw).mul(sin(wa)).add(0, -cos(wa) * .46f * pop, 0), wood, f);
        float burn = g.seg(.9f, FIRE); if (T < 0 && g.t > .3f) { Vector3f a = barrel(g, .22f).sub(new Vector3f(V).mul(.36f)).add(g.near(.46f)), e = new Vector3f(a).sub(new Vector3f(V).mul(.42f * (1 - burn))).sub(new Vector3f(r).mul(.12f * (1 - burn))); g.beam(a.x, a.y, a.z, e.x, e.y, e.z, .04f, 0xE8D8B0, 1); // Lunte
            if (g.t > .85f) { g.dot(e.x, e.y, e.z, .16f, g.c2, 1); for (int i = 0; i < 6; i++) g.spark(e.x + g.rs(i + (int) (g.t * 25) * 7, 1) * .22f, e.y + g.r(i + (int) (g.t * 25) * 7, 2) * .3f, e.z, .09f, i, g.c2, 1); } }
        if (T <= 0) return;
        float k = cl(T / .28f); m.add(g.near(.3f)); if (k < 1) { g.bill(Sp.GLOW, m.x, m.y, m.z, 2.1f, g.c2, 1 - k); g.bill(Sp.STAR, m.x, m.y, m.z, .7f + k, .7f + k, g.t, 0xFFF3C0, 1 - k); }
        for (int i = 0, n = g.n(26); i < n; i++) { float q = cl(T / (.7f + g.r(i, 1) * .6f)); if (q >= 1) continue; float d = out(q) * (.5f + g.r(i, 2) * 1.5f), sp = g.rs(i, 3) * (.25f + q * .5f); g.bill(Sp.SMOKE, m.x + U.x * d + V.x * sp, m.y + U.y * d + V.y * sp, m.z + U.z * d + V.z * sp + g.rs(i, 4) * .3f, .3f + q * .5f, .3f + q * .5f, i, q < .2f ? g.c2 : 0xC9CCD4, .75f * (1 - q)); }
        for (int i = 0; i < 16; i++) { float s = i * .055f, age = T - s; if (age < 0 || age > .6f || s > .85f) continue; Vector3f p = flight(g, s); g.bill(Sp.SMOKE, p.x, p.y + .5f, p.z, .16f + age * .4f, .16f + age * .4f, i, 0xE4E7EE, .7f * (1 - age / .6f)); } // Rauchspur
        if (T < .9f) { Vector3f p = flight(g, T); ghost(g, p.x, p.y + .6f, p.z, 1 - T); }
        float tw = g.seg(FIRE + .86f, FIRE + 1.3f); if (tw > 0 && tw < 1) { Vector3f p = flight(g, .9f); float s = sin(tw * 3.14f); g.spark(p.x, p.y + .4f, p.z, 1.1f * s, tw * 1.5f, 0xFFFFFF, s); g.bill(Sp.GLOW, p.x, p.y + .4f, p.z, .7f * s, g.c2, s * .7f); } // Ping!
        burst(g, FIRE, 2.2f, 1.6f, 20, .2f, .6f);
    }

    /** Wo der Schatten steht: rechts neben dem Opfer, sticht dann zu. */
    static Vector3f shadowPos(FxCanvas g) { return rh(g).mul(1.5f - .52f * out(g.seg(1.46f, 1.6f)) + .4f * g.seg(2.05f, 2.4f)); }
    private static void shadow(FxCanvas g) {
        float f = g.fade(.2f, .4f), gr = out(g.seg(0, .7f)), out = g.seg(2.7f, 3.3f); Vector3f r = rh(g), p = shadowPos(g);
        if (g.rear()) {
            g.flat(Sp.GLOW, 0, .03f, 0, .8f + .4f * gr, 0, 0x05020A, f); g.flat(Sp.GLOW, r.x * 1.4f, .035f, r.z * 1.4f, 1.5f * gr, 0, 0x05020A, f); g.flat(Sp.RING, r.x * 1.4f, .05f, r.z * 1.4f, 1 * gr, 0, g.c1, f * .6f * (1 - out)); g.bill(Sp.GLOW, p.x, 1, p.z, 1.25f, g.c1, .5f * g.seg(.8f, 1.3f) * (1 - out));
            for (int i = 0, n = g.n(24); i < n; i++) { float q = (g.r(i, 1) + g.t * .7f) % 1; g.bill(Sp.SMOKE, p.x + g.rs(i, 2) * .45f, q * 2, p.z + g.rs(i, 3) * .45f, .2f + q * .25f, .22f + q * .3f, i, mix(g.c1, 0x08040E, .65f), .55f * sin(q * 3.14f) * g.seg(.6f, 1.2f) * (1 - out)); }
        }
        if (!g.fore()) return;
        ghost(g, 0, .9f, 0, f * (1 - g.seg(2.05f, 2.8f)));
        if (g.who == null && g.t > .7f) { float up = out(g.seg(.7f, 1.15f)), al = 1 - out; Vector3f q = g.near(.1f).add(p), h = g.near(.2f).add(p); g.bill(Sp.GHOST, q.x, .9f * up, q.z, .8f, .8f * up, 0, 0x1A0A2E, al); for (int s = -1; s <= 1; s += 2) g.dot(h.x + r.x * s * .1f, 1.45f * up, h.z + r.z * s * .1f, .1f, g.c2, al); // Schatten auch ohne Gegner-Figur
            float d = g.seg(1.05f, 1.3f) * al; g.beam(Sp.SWORD, h.x - r.x * .1f, 1, h.z - r.z * .1f, h.x - r.x * (.1f + 1.3f * d), 1, h.z - r.z * (.1f + 1.3f * d), .34f, mix(g.c1, 0xFFFFFF, .55f), al * d); }
        float k = g.seg(1.5f, 1.85f), H = 1.9f * g.personScale; Vector3f v = g.near(.5f); if (k > 0 && k < 1) { g.bill(Sp.SLASH, v.x, H * .62f, v.z, 1.5f * out(k), .7f, .05f, mix(g.c1, 0xFFFFFF, .5f), 1 - k); g.beam(-r.x * 1.7f, H * .62f, -r.z * 1.7f, r.x * 1.7f, H * .62f, r.z * 1.7f, .1f * (1 - k), 0xFFFFFF, 1 - k); }
        burst(g, 1.58f, H * .62f, 1.4f, 26, .2f, .5f);
        for (int i = 0, n = g.n(40); i < n; i++) { float q = g.seg(2.05f + g.r(i, 4) * .6f, 2.75f + g.r(i, 4) * .6f); if (q > 0 && q < 1) g.dot(g.rs(i, 5) * .5f + r.x * q * q, g.r(i, 6) * 1.5f + q * .9f, g.rs(i, 7) * .4f + r.z * q * q, .09f * (1 - q * .5f), g.c1, 1 - q); }
    }

    private static void medusa(FxCanvas g) {
        float f = cl(g.t / .3f) * cl((2.85f - g.t) / .5f), k = .95f * back(g.seg(.05f, .5f)), gaze = Math.min(g.seg(.85f, .95f), 1 - g.seg(1.7f, 1.85f)); Vector3f r = rh(g), o = new Vector3f(r).mul(-1.3f).add(0, 1.75f + .07f * sin(g.t * 2.5f), 0); int skin = mix(g.c1, 0xEFE3B4, .5f);
        if (g.rear() && f > 0) {
            g.flat(Sp.CIRCLE, 0, .05f, 0, 1.7f * out(g.seg(0, .5f)), g.t * .5f, g.c1, .8f * g.fade(.2f, .6f)); g.bill(Sp.GLOW, o.x, o.y, o.z, 1.7f, g.c1, f * .5f);
            Vector3f bk = g.near(-.06f);
            for (int i = 0; i < 11; i++) { // Schlangenhaar
                float a = (-22 + i * 22.4f) * .01745f, s = sin(g.t * 5 + i * 1.9f), l = (.92f + (i % 2) * .2f) * k, ca = cos(a), sa = sin(a), cy = o.y + .19f * k; Vector3f b = new Vector3f(r).mul(ca * .38f * k).add(o.x, cy + sa * .36f * k, o.z).add(bk), e = new Vector3f(r).mul((ca * 1.05f - sa * .22f * s) * l).add(o.x, cy + (sa * .95f + ca * .22f * s) * l, o.z).add(bk);
                Vector3f m1 = new Vector3f(b).lerp(e, .35f).add(new Vector3f(r).mul(sa * .2f * s)).add(0, -ca * .2f * s, 0), m2 = new Vector3f(b).lerp(e, .7f).add(new Vector3f(r).mul(-sa * .2f * s)).add(0, ca * .2f * s, 0); int c = i % 2 == 0 ? g.c1 : mix(g.c1, 0x1E4A2A, .4f);
                tube(g, b, m1, m2, e, 13, .11f * k, .08f * k, c, 0, f); Vector3f d = new Vector3f(e).sub(m2); float dx = d.dot(r), an = (float) Math.atan2(d.y, Math.abs(dx)); g.bill(Sp.SNAKE, e.x, e.y, e.z, .26f * k * (dx < 0 ? -1 : 1), .26f * k, dx < 0 ? -an : an, mix(c, 0xFFFFFF, .2f), f); }
            g.plane(Sp.MEDUSA, o.x, o.y, o.z, new Vector3f(r).mul(k), new Vector3f(0, -k, 0), skin, f);
        }
        if (!g.fore()) return;
        float H = 1.9f * g.personScale; ghost(g, 0, .9f, 0, g.fade(.2f, 1.2f));
        for (int s = -1; s <= 1; s += 2) { Vector3f e = new Vector3f(r).mul(s * .21f * k).add(o).add(g.near(.08f)); g.dot(e.x, e.y + .075f, e.z, .1f + .2f * gaze, g.c2, f * (.5f + .5f * gaze)); if (gaze > 0) { g.laser(e.x, e.y + .075f, e.z, 0, H * .86f, 0, .13f + .03f * sin(g.t * 50), g.c2, gaze * .9f); } }
        if (gaze > 0) { Vector3f n = g.near(.35f); g.bill(Sp.GLOW, n.x, H * .85f, n.z, .7f, g.c2, gaze * .6f); }
        float st = g.seg(.95f, 1.7f); if (st > 0 && st < 1) { g.flat(Sp.RING, 0, st * H, 0, .75f, 0, g.c2, .9f); for (int i = 0; i < 10; i++) { float a = i * .63f + g.t * 6; g.spark(cos(a) * .55f, st * H, sin(a) * .55f, .1f, a, g.c2, .9f); } } // Versteinerung wandert hoch
        for (int i = 0, n = g.n(26); i < n; i++) { float q = g.seg(2.3f + g.r(i, 1) * .3f, 3 + g.r(i, 1) * .3f); if (q <= 0 || q >= 1) continue; float a = g.r(i, 2) * TAU, d = .3f + out(q) * (.5f + g.r(i, 3)); g.bill(Sp.SMOKE, cos(a) * d, .2f + q * .5f * g.r(i, 4), sin(a) * d, .25f + q * .35f, .2f + q * .3f, i, 0xA9A79E, .6f * (1 - q)); }
    }

    /** Wo das Opfer beim Höllentor ist. */
    static Vector3f gatePos(FxCanvas g) { float q = g.seg(1.4f, 2.5f); return g.near(-1.62f * (q * q * .8f + .2f * q + (q > 0 && q < 1 ? .03f * sin(g.t * 22) : 0))).add(0, .04f * g.seg(1.4f, 1.6f), 0); }
    private static void hellGate(FxCanvas g) {
        float up = out(g.seg(.05f, .55f)) * (1 - in(g.seg(3, 3.5f))), f = g.fade(.15f, .2f), open = out(g.seg(.5f, 1)) * (1 - in(g.seg(2.5f, 2.7f))), sh = g.t < .55f || g.t > 3 ? sin(g.t * 70) * .025f : 0, dy = (up - 1) * 2.95f, H = 1.9f * g.personScale; Vector3f r = rh(g), G = g.near(-1.35f).add(new Vector3f(r).mul(sh)), n = g.near(1); if (n.lengthSquared() < .1f) n = new Vector3f(r).cross(0, 1, 0).negate();
        int stone = mix(0x8A7B78, g.c1, .18f);
        if (g.rear()) {
            g.flat(Sp.GLOW, 0, .03f, 0, 2.2f, 0, mix(g.c1, 0, .4f), f * .7f * up);
            if (open > .02f) { Vector3f I = g.near(-1.95f); float pw = .5f + .5f * open; // Feuer im Tor
                rise(g, Sp.SOLID, I.x, 1.12f + dy, I.z, new Vector3f(r).mul(.86f), 1.12f, 0x2A0602, 1); Vector3f J = g.near(-1.9f); g.bill(Sp.GLOW, J.x, 1.2f + dy, J.z, 1.0f, g.c1, pw); g.bill(Sp.DISC, J.x, 1.2f + dy, J.z, .95f, .95f, -g.t * 3, g.c1, pw); g.bill(Sp.DISC, J.x, 1.2f + dy, J.z, .6f, .6f, -g.t * 5, g.c2, pw); g.bill(Sp.GLOW, J.x, 1.2f + dy, J.z, .45f, 0xFFF0C0, pw);
                for (int i = 0; i < 9; i++) { float x = (i - 4) * .17f, h = .35f + .12f * sin(g.t * 13 + i * 2); g.bill(Sp.FLAME, J.x + r.x * x, h * .9f + dy, J.z + r.z * x, .17f, h, 0, i % 2 == 0 ? g.c1 : g.c2, pw); } }
            rise(g, Sp.GATE, G.x, 1.45f + dy, G.z, new Vector3f(r).mul(1.45f), 1.45f, stone, 1);
            Vector3f k = g.near(-1.15f); if (2.5f + dy > .3f) { g.bill(Sp.SKULL, k.x, 2.5f + dy, k.z, .36f, 0xE8DCC8, 1); g.bill(Sp.GLOW, k.x, 2.52f + dy, k.z, .4f, g.c1, .5f + .3f * sin(g.t * 9)); }
            for (int s = -1; s <= 1; s += 2) { Vector3f b = new Vector3f(r).mul(s * 1.45f).add(G); float y = 1.62f + dy; if (y > .2f) { g.bill(Sp.FLAME, b.x, y, b.z, .16f, .3f + .04f * sin(g.t * 17 + s), 0, g.c2, f); g.bill(Sp.GLOW, b.x, y, b.z, .5f, g.c1, f * .6f); } }
        }
        if (!g.fore()) return;
        Vector3f p = gatePos(g); if (g.t < 2.5f) ghost(g, p.x, .9f, p.z, f);
        float q = out(g.seg(.95f, 1.25f)); if (q > 0 && g.t < 2.62f) for (int i = 0; i < 4; i++) { float s = i % 2 == 0 ? -1 : 1, hy = i < 2 ? .56f : .12f; Vector3f a = new Vector3f(r).mul(s * 1.12f).add(g.near(-1.15f)).add(0, i < 2 ? 1.95f : .35f, 0), b = new Vector3f(r).mul(s * (i < 2 ? .74f : .2f) * g.personScale).add(p).add(g.near(i < 2 ? .1f : .05f)).add(0, H * hy, 0); /* von den Säulen an Hände und Füße */ if (new Vector3f(a).sub(b).length() > .3f) chain(g, a, b, q, 10, mix(0xB8B4B0, g.c1, .35f), 1); }
        float th = open * 1.95f; for (int s = -1; s <= 1; s += 2) { Vector3f d = new Vector3f(r).mul(-s * cos(th)).add(new Vector3f(n).mul(sin(th))), c = new Vector3f(r).mul(s * .76f).add(G).add(new Vector3f(d).mul(.39f)).add(g.near(.04f)); rise(g, Sp.DOOR, c.x, 1.14f + dy, c.z, new Vector3f(d).mul(.39f), 1.14f, mix(0xA05A4A, 0, .15f), 1); } // Torflügel
        float k = g.seg(2.68f, 3.1f); if (k > 0 && k < 1) { Vector3f c = g.near(-1.1f); g.bill(Sp.RING, c.x, 1.2f, c.z, .4f + out(k) * 1.6f, g.c2, 1 - k); for (int i = 0; i < 14; i++) { float a = g.r(i, 1) * TAU; g.bill(Sp.SMOKE, c.x + r.x * cos(a) * (1 + k), .2f + .3f * g.r(i, 2), c.z + r.z * cos(a) * (1 + k), .35f, .3f, i, 0x6A4A42, .6f * (1 - k)); } }
        for (int i = 0, m = g.n(34); i < m; i++) { float e = (g.r(i, 3) + g.t * .6f) % 1, a = g.r(i, 4) * TAU; Vector3f c = g.near(-1.1f); g.dot(c.x + cos(a) * 1.5f * g.r(i, 5), e * 2.8f, c.z + sin(a) * g.r(i, 5), .06f, g.col(g.r(i, 6)), up * open * sin(e * 3.14f)); } // Funken
    }

    private static void totemFail(FxCanvas g) {
        float brk = 1.2f, T = g.t - brk, k = back(g.seg(.03f, .4f)), H = 1.9f * g.personScale, y = H * .6f + out(g.seg(.05f, .5f)) * (H * .4f + .75f) + .05f * sin(g.t * 5); int gr = 0x4BE37A; Vector3f r = rh(g), n = g.near(.35f);
        if (g.rear()) { g.flat(Sp.RING, 0, .05f, 0, 1.6f * out(g.seg(0, .5f)), 0, g.c1, g.fade(.1f, 1.8f)); ghost(g, 0, .9f, 0, g.fade(.1f, 1.2f)); }
        if (!g.fore()) return;
        for (int i = 0, m = g.n(64); i < m; i++) { float q = cl((g.t - .1f - g.r(i, 1) * .35f) / 1.1f); if (q <= 0 || q >= 1) continue; float a = g.r(i, 2) * TAU, d = out(q) * (.5f + g.r(i, 3) * 1.4f), yy = H * .7f + 2.6f * q * (.4f + g.r(i, 4)) - 3.2f * q * q; if (yy > 0) g.bill(Sp.SOLID, cos(a) * d, yy, sin(a) * d, .04f, .04f, a + q * 5, g.r(i, 5) > .5f ? g.c1 : gr, 1 - q * q); } // wie beim echten Pop
        if (T <= 0) { boolean fl = g.t > .9f && (int) (g.t * 26) % 2 == 0; float jit = g.t > .9f ? g.rs((int) (g.t * 30), 8) * .06f : 0; g.bill(Sp.GLOW, n.x, y, n.z, 1.2f * k, fl ? g.c2 : g.c1, .7f); g.bill(Sp.TOTEM_L, n.x + r.x * jit, y, n.z + r.z * jit, .62f * k, fl ? 0x9A9488 : 0xFFFFFF, 1); g.bill(Sp.TOTEM_R, n.x + r.x * jit, y, n.z + r.z * jit, .62f * k, fl ? 0x9A9488 : 0xFFFFFF, 1); }
        else {
            float a = 1 - g.seg(2.4f, 2.9f); int c = mix(0xFFFFFF, 0x77736A, cl(T * 2.5f));
            for (int s = -1; s <= 1; s += 2) { float q = Math.min(T, .72f), x = s * q * 1.35f, yy = Math.max(.33f, y + 1.1f * T - 6 * T * T); g.bill(s < 0 ? Sp.TOTEM_L : Sp.TOTEM_R, n.x + r.x * x, yy, n.z + r.z * x, .62f, .62f, -s * q * 1.2f, c, a); }
            float b = cl(T / .4f); if (b < 1) { g.bill(Sp.GLOW, n.x, y, n.z, 1.5f, 0xFFFFFF, 1 - b); g.bill(Sp.RING, n.x, y, n.z, out(b) * 1.5f, g.c2, 1 - b); for (int i = 0; i < 16; i++) { float w = g.r(i, 9) * TAU, d = out(b) * (.4f + g.r(i, 10)); g.bill(Sp.SHARD, n.x + r.x * cos(w) * d, y + sin(w) * d - b * b * .6f, n.z + r.z * cos(w) * d, .07f, .13f, w, i % 3 == 0 ? gr : g.c1, 1 - b); } }
            float st = g.seg(1.42f, 1.56f), hit = st >= 1 ? (float) Math.exp(-(g.t - 1.56f) * 9) * sin((g.t - 1.56f) * 60) * .05f : 0; if (st > 0) { float z = 1 + (1 - st) * 1.8f; Vector3f v = g.near(.55f); g.bill(Sp.FAIL, v.x + r.x * hit, y, v.z + r.z * hit, 1.15f * z, .575f * z, .16f, g.c2, st * a); } // Stempel
        }
    }

    // ------------------------------------------------------------ Treibsand, Zug, Ballon, Schachmatt

    /** Wie tief er schon im Sand steckt. */
    static float sandDepth(FxCanvas g) { float H = 1.9f * g.personScale, t = g.t; return H * (.24f * out(g.seg(.35f, .8f)) + .26f * out(g.seg(.95f, 1.35f)) + .28f * out(g.seg(1.4f, 1.85f)) + .27f * g.seg(1.9f, 2.4f)) - .02f * sin(t * 13) * g.seg(.35f, .5f) * (1 - g.seg(1.6f, 1.9f)); }
    private static void quicksand(FxCanvas g) {
        float f = g.fade(.2f, .3f), R = 1.75f * out(g.seg(0, .45f)) * (1 - in(g.seg(3.1f, 3.4f))), dep = sandDepth(g), H = 1.9f * g.personScale; Vector3f r = rh(g);
        if (g.rear()) {
            g.flat(Sp.GLOW, 0, .03f, 0, R * 1.35f, 0, mix(g.c1, 0, .6f), f * .8f); g.flat(Sp.SAND, 0, .05f, 0, R, -g.t * 1.1f, g.c1, f);
            for (int i = 0, n = g.n(46); i < n; i++) { float q = (g.r(i, 1) + g.t * (.45f + .3f * g.r(i, 2))) % 1, a = g.r(i, 3) * TAU - q * 2.6f, d = R * (1 - q) * .95f; g.flat(Sp.BALL, cos(a) * d, .075f, sin(a) * d, .035f + .035f * g.r(i, 4), 0, mix(g.c1, i % 2 == 0 ? 0xFFFFFF : 0x5A4020, .45f), f * sin(q * 3.14f)); } // Körner rutschen zur Mitte
            Vector3f k = new Vector3f(r).mul(1.75f).add(g.near(-.75f)); float up = back(g.seg(.1f, .45f)) * (1 - g.seg(3.1f, 3.4f)); int gr = 0x4E9A4A; Quaternionf q = new Quaternionf().rotationY(g.yaw0); // Kaktus
            if (up > .02f) { g.cube(k.x, .6f * up, k.z, .13f, .6f * up, .13f, q, gr, f, true); Vector3f u = loc(g.yaw0, 1, 0, 0); g.cube(k.x + u.x * .25f, .62f * up, k.z + u.z * .25f, .14f, .08f, .08f, q, gr, f, true); g.cube(k.x + u.x * .33f, .8f * up, k.z + u.z * .33f, .08f, .2f * up, .08f, q, gr, f, true); g.cube(k.x - u.x * .25f, .45f * up, k.z - u.z * .25f, .14f, .08f, .08f, q, gr, f, true); g.cube(k.x - u.x * .33f, .6f * up, k.z - u.z * .33f, .08f, .16f * up, .08f, q, gr, f, true); g.bill(Sp.ROSE, k.x, 1.24f * up, k.z, .13f, 0xFF7FB0, f); }
        }
        if (!g.fore()) return;
        if (g.who == null && dep < H) { float vis = 1 - dep / H; g.partRows(Sp.GHOST, vis, 0, .8f * vis, 0, new Vector3f(r).mul(.8f), new Vector3f(0, -.8f * vis, 0), g.lite(.6f), f); }
        for (int k = 0; k < 4; k++) { float t0 = new float[]{.38f, .97f, 1.42f, 1.9f}[k], q = g.seg(t0, t0 + .7f); if (q > 0 && q < 1) g.flat(Sp.RING, 0, .07f + k * .004f, 0, .35f + 1.1f * out(q), 0, g.c2, .8f * (1 - q)); // Welle bei jedem Ruck
            for (int i = 0; i < 9 && q > 0 && q < 1; i++) { float a = g.r(i + k * 20, 5) * TAU, d = .3f + q * (.3f + .4f * g.r(i, 6)), y = q * 1.6f * (.4f + g.r(i + k * 20, 7)) - 2 * q * q; if (y > 0) g.bill(Sp.BALL, cos(a) * d, y, sin(a) * d, .05f, mix(g.c1, 0xFFFFFF, .25f), 1 - q); } }
        float e = g.seg(3.05f, 3.4f); if (e > 0 && e < 1) { g.flat(Sp.SHOCK, 0, .08f, 0, 1.1f * out(e), 0, g.c2, 1 - e); for (int i = 0; i < 8; i++) { float a = i * .785f; g.bill(Sp.SMOKE, cos(a) * (.2f + e * .6f), .1f + .3f * e, sin(a) * (.2f + e * .6f), .2f + .2f * e, .16f + .2f * e, i, g.c1, .7f * (1 - e)); } }
        for (int i = 0; i < 5; i++) { float q = g.seg(2.45f + i * .13f, 2.62f + i * .13f); if (q > 0 && q < 1) g.bill(Sp.BUBBLE, g.rs(i, 8) * .4f, .08f, g.rs(i, 9) * .3f + g.near(.2f).z, .05f + .1f * q, g.c2, 1 - q * q); }
    }

    static final float RAIL = 2.9f;
    /** Wo die Spitze vom Zug gerade ist (0 = beim Opfer). */
    static float trainFront(float t) { return -RAIL + (t - 1) * 7.6f; }
    /** Seitenbild, nur zwischen den Portalen sichtbar. */
    private static void clip(FxCanvas g, Sp s, float xc, float hw, float hh, Vector3f r, int col, float bright) { float a = (Math.max(xc - hw, -RAIL) - xc + hw) / (2 * hw), b = (Math.min(xc + hw, RAIL) - xc + hw) / (2 * hw); if (b > a) g.cols(s, a, b, r.x * xc, hh, r.z * xc, new Vector3f(r).mul(hw), new Vector3f(0, -hh, 0), mix(0, col, bright), 1); }
    private static void train(FxCanvas g) {
        float f = g.fade(.15f, .35f), X = trainFront(g.t), lay = out(g.seg(.05f, .5f)), pt = back(g.seg(.55f, .95f)) * (1 - in(g.seg(2.75f, 3.05f))), roll = X / .4f, bump = Math.abs(sin(g.t * 34)) * .012f; Vector3f r = rh(g), n = new Vector3f(r).cross(0, 1, 0).negate();
        if (g.rear()) {
            for (int i = -7; i <= 7; i++) { float x = i * .4f; if (Math.abs(x) > RAIL * lay) continue; g.plane(Sp.SOLID, r.x * x, .035f, r.z * x, new Vector3f(r).mul(.1f), new Vector3f(n).mul(.62f), 0x6B4A2E, f); } // Schwellen und Schienen
            for (int s = -1; s <= 1; s += 2) { g.plane(Sp.SOLID, n.x * s * .38f, .06f, n.z * s * .38f, new Vector3f(r).mul(RAIL * lay), new Vector3f(n).mul(.05f), 0x8C94A2, f); g.plane(Sp.SOLID, n.x * s * .38f, .066f, n.z * s * .38f, new Vector3f(r).mul(RAIL * lay), new Vector3f(n).mul(.016f), 0xE6EDF6, f); }
            Vector3f c = new Vector3f(r).mul(-1.35f).add(g.near(-.95f)); float h = .85f, y = h - (1 - back(g.seg(.1f, .4f))) * 2.2f - in(g.seg(2.8f, 3.2f)) * 2; rise(g, Sp.CROSSING, c.x, y, c.z, new Vector3f(r).mul(h), h, 0xFFFFFF, f); // Bahnübergang blinkt
            for (int s = -1; s <= 1; s += 2) if (y > .5f && g.t < 2.6f && ((int) (g.t * 7) % 2 == 0) == (s > 0)) { Vector3f d = g.near(.05f); g.dot(c.x + r.x * s * .29f + d.x, y - .215f, c.z + r.z * s * .29f + d.z, .24f, 0xFF2A20, f); }
            for (int s = -1; s <= 1; s += 2) if (pt > .02f) { float x = s * RAIL, w = .5f * pt, k = 1.65f * pt; Vector3f u = new Vector3f(r).mul(w), v = new Vector3f(0, -k, 0), b = g.near(-.12f); g.plane(Sp.GLOW, r.x * x + b.x * 2, 1.3f, r.z * x + b.z * 2, new Vector3f(u).mul(2.1f), new Vector3f(v).mul(1.2f), g.c2, .8f * f); g.plane(Sp.GLOW, r.x * x + b.x * 1.5f, 1.3f, r.z * x + b.z * 1.5f, u, v, 0x06101E, f); g.plane(Sp.DISC, r.x * x + b.x, 1.3f, r.z * x + b.z, new Vector3f(r).mul(w * cos(g.t * 5)).add(0, sin(g.t * 5) * k, 0), new Vector3f(r).mul(w * sin(g.t * 5)).add(0, -cos(g.t * 5) * k, 0), g.c2, f); g.plane(Sp.RING, r.x * x, 1.3f, r.z * x, new Vector3f(u).mul(1.05f), new Vector3f(v).mul(1.05f), mix(g.c2, 0xFFFFFF, .4f), f); }
            if (X > -RAIL) {
                float lc = X - 1.78f, wc = lc - 1.8f - 1.32f; clip(g, Sp.WAGON, wc, 1.3f, 1.3f + bump, r, mix(g.c1, 0xFFFFFF, .12f), 1); clip(g, Sp.LOCO, lc, 1.8f, 1.2f + bump, r, g.c1, 1);
                float[] ws = {-1.24f, -.4f, .36f, 1.05f}; for (int i = 0; i < 6; i++) { float rad = i < 3 ? .42f : i == 3 ? .3f : .27f, x = i < 4 ? lc + ws[i] : wc + (i == 4 ? -.8f : .8f), a = -roll * .4f / rad; if (Math.abs(x) > RAIL - .1f) continue; Vector3f d = g.near(.1f).add(r.x * x, 0, r.z * x); g.plane(Sp.WHEEL, d.x, rad + .05f, d.z, new Vector3f(r).mul(cos(a) * rad).add(0, sin(a) * rad, 0), new Vector3f(r).mul(sin(a) * rad).add(0, -cos(a) * rad, 0), mix(g.c1, 0x2A2A30, .72f), 1); }
                float a = -roll * .95f, y0 = .47f + sin(a) * .2f, x0 = lc - 1.24f + cos(a) * .2f, x1 = Math.min(x0 + 1.6f, RAIL); x0 = Math.max(x0, -RAIL); if (x1 > x0) { Vector3f d = g.near(.16f); g.beam(Sp.SOLID, r.x * x0 + d.x, y0, r.z * x0 + d.z, r.x * x1 + d.x, y0, r.z * x1 + d.z, .032f, 0x9AA2B0, 1); } // Kuppelstange
                float lx = X - .18f; if (Math.abs(lx) < RAIL) { Vector3f d = g.near(.12f); g.dot(r.x * lx + d.x, 1.37f, r.z * lx + d.z, .4f, 0xFFF0B0, 1); } // Scheinwerfer
                for (int i = 0; i < 7; i++) { float x = i < 2 ? lc + (i == 0 ? -1.39f : -1.01f) : wc + (i - 4) * .457f; if (Math.abs(x) > RAIL - .1f) continue; Vector3f d = g.near(.08f); g.bill(Sp.GLOW, r.x * x + d.x, i < 2 ? 1.51f : 1.61f, r.z * x + d.z, .27f, 0xFFD977, .75f); } // Licht in den Fenstern
            }
        }
        if (!g.fore()) return;
        for (int i = 0; i < 26; i++) { float te = 1.12f + i * .035f, age = g.t - te, x = trainFront(te) - 1.05f; if (age < 0 || age > .9f || Math.abs(x) > RAIL - .1f) continue; float q = age / .9f; g.bill(Sp.SMOKE, r.x * (x + age * .5f), 2.4f + out(q) * .8f, r.z * (x + age * .5f), .24f + q * .5f, .24f + q * .45f, i, mix(0xFFFFFF, 0x8A8F9A, g.r(i, 1) * .6f), .75f * (1 - q)); }
        if (g.who == null && X < RAIL - .4f) { float x = Math.max(0, X + .2f); Vector3f d = g.near(.25f); ghost(g, r.x * x + d.x, .9f + (X > 0 ? .3f : 0), r.z * x + d.z, f); }
        float k = g.seg(1.36f, 1.66f); if (k > 0 && k < 1) { Vector3f d = g.near(.45f); g.bill(Sp.STAR, d.x, 1, d.z, .4f + out(k) * .45f, .4f + out(k) * .45f, .3f, 0xFFF3B0, (1 - k) * (1 - k)); g.bill(Sp.GLOW, d.x, 1, d.z, 1.1f, 0xFFFFFF, .7f * (1 - k) * (1 - k)); for (int i = 0; i < 12; i++) { float a = g.r(i, 2) * TAU, q = .3f + out(k) * (.8f + g.r(i, 3)); g.spark(d.x + r.x * cos(a) * q, Math.max(.05f, 1 + sin(a) * q), d.z + r.z * cos(a) * q, .14f, a, g.col(g.r(i, 4)), 1 - k); } }
        if (X > -RAIL && X < 13) for (int i = 0, m = g.n(20); i < m; i++) { float q = (g.r(i, 5) + g.t * 3) % 1, x = g.rs(i, 6) * 2.6f; if (x > X || x < X - 7) continue; Vector3f d = g.near(.35f); g.spark(r.x * (x - q * .5f) + d.x, .06f + q * .4f * g.r(i, 7), r.z * (x - q * .5f) + d.z, .09f, i, 0xFFB648, 1 - q); } // Funken an den Rädern
        float w = g.seg(FLASH, FLASH + .4f); if (w > 0 && w < 1) { Vector3f d = new Vector3f(r).mul(RAIL).add(g.near(.1f)); g.bill(Sp.STAR, d.x, 1.1f, d.z, .9f * sin(w * 3.14f), .9f * sin(w * 3.14f), w * 2, 0xFFFFFF, 1 - w); }
    }
    private static final float FLASH = 1.72f;

    static final float LET_GO = 1.4f, POP = 2.62f;
    /** Wie weit er aufgeblasen ist (0..1, kurz vor dem Knall mehr). */
    static float puff(float t) {
        float v = 0; for (int i = 0; i < 4; i++) { float q = cl((t - .25f - i * .27f) / .2f); v += back(q) / 4; }
        float fly = cl((t - LET_GO) / .9f), sw = cl((t - 2.3f) / (POP - 2.3f)); return v * (1 - .72f * fly) + 1.15f * sw * sw + .05f * sin(t * 50) * sw;
    }
    /** Flug vom Ballon (Füße). */
    static Vector3f balloonPos(FxCanvas g, float t) {
        float q = cl((t - LET_GO) / .9f), e = sin(q * 3.1416f), lift = .32f * cl(puff(Math.min(t, LET_GO))) + .06f * sin(t * 6) * cl(t - .8f); return rh(g).mul(e * 1.55f * sin(q * TAU * 2.4f)).add(g.near(e * .7f * sin(q * TAU * 1.7f))).add(0, lift + q * .75f + e * .75f * (.4f + sin(q * TAU * 3.2f)), 0);
    }
    private static void balloon(FxCanvas g) {
        float t = g.t, f = g.fade(.15f, .3f), I = puff(t), ps = g.personScale, H = 1.9f * ps; Vector3f r = rh(g), p = balloonPos(g, t);
        if (g.rear()) {
            g.flat(Sp.GLOW, 0, .03f, 0, .9f, 0, 0x08060C, .7f * f * (1 - g.seg(LET_GO, 2)));
            Vector3f o = new Vector3f(r).mul(-1.5f).add(g.near(.1f)); float pop = back(g.seg(0, .22f)) * (1 - in(g.seg(1.9f, 2.3f))), hy = 0; for (int i = 0; i < 4; i++) { float a = .25f + i * .27f; hy += t > a - .12f && t < a ? (t - a + .12f) / .12f : t >= a && t < a + .12f ? 1 - (t - a) / .12f : 0; } Quaternionf q = new Quaternionf().rotationY(g.yaw0); // Luftpumpe
            if (pop > .02f) { float top = .82f * pop, h = top + .14f + .3f * hy; g.cube(o.x, .04f, o.z, .3f * pop, .04f, .16f * pop, q, 0x3A3F4C, 1, true); g.cube(o.x, h / 2 + .2f, o.z, .025f, h / 2 - .1f, .025f, q, 0xD6DCE6, 1, true); g.cube(o.x, .08f + top / 2, o.z, .1f, top / 2 - .04f, .1f, q, g.c1, 1, true); g.cube(o.x, top + .05f, o.z, .12f, .03f, .12f, q, 0x3A3F4C, 1, true); g.cube(o.x, h + .1f, o.z, .27f, .04f, .045f, q, 0x3A3F4C, 1, true); }
            float drop = out(g.seg(LET_GO, LET_GO + .35f)); if (pop > .5f) { Vector3f a = new Vector3f(o).add(r.x * .1f, .16f, r.z * .1f), e = new Vector3f(r).mul(-.32f * ps).add(0, .3f + H * .42f, 0).lerp(new Vector3f(r).mul(-.6f).add(0, .06f, 0), drop); tube(g, a, new Vector3f(a).add(r.x * .45f, .02f - .1f * drop, r.z * .45f), new Vector3f(e).add(-r.x * .4f, -.35f * (1 - drop), -r.z * .4f), e, 26, .045f, .045f, 0x2C303A, 0, pop); } // Schlauch
        }
        if (!g.fore()) return;
        if (t < POP) {
            if (g.who == null) g.bill(Sp.GHOST, p.x, p.y + .9f, p.z, .8f * (1 + .5f * I), .8f, cl((t - LET_GO) / .9f) * TAU * 4, g.lite(.6f), f);
            float R = ps * (.35f + .62f * I), cy = p.y + H * .48f; Vector3f d = g.ortho ? new Vector3f() : new Vector3f(g.cam).sub(p.x, cy, p.z); if (d.lengthSquared() > .5f) d.normalize(Math.min(d.length() * .5f, .5f * ps * (1 + I))); cy += d.y; if (I > .1f) { g.bill(Sp.BALL, p.x + d.x, cy, p.z + d.z, R, R * 1.04f, 0, g.c1, .30f * cl(I * 1.6f)); g.bill(Sp.BUBBLE, p.x + d.x, cy, p.z + d.z, R * 1.06f, R * 1.1f, 0, g.lite(.5f), .55f * cl(I)); g.bill(Sp.GLOW, p.x + d.x - r.x * R * .38f, cy + R * .42f, p.z + d.z - r.z * R * .38f, R * .3f, 0xFFFFFF, .8f * cl(I)); } // Ballonhaut mit Glanz
            for (int i = 0; i < 4; i++) { float q = g.seg(.25f + i * .27f, .5f + i * .27f); if (q > 0 && q < 1) g.bill(Sp.RING, p.x + d.x, cy, p.z + d.z, R * (1 + .5f * out(q)), g.c2, .7f * (1 - q)); }
        }
        for (int i = 0; i < 30; i++) { float te = LET_GO + i * .03f, age = t - te; if (age < 0 || age > .4f) continue; Vector3f b = balloonPos(g, te); float q = age / .4f; g.bill(Sp.SMOKE, b.x, b.y + H * .4f, b.z, .12f + q * .3f, .12f + q * .3f, i, mix(0xFFFFFF, g.c2, .25f), .75f * (1 - q)); } // Pfffff
        float T = t - POP; if (T <= 0) return;
        float k = cl(T / .35f), cy = p.y + H * .5f; if (k < 1) { g.bill(Sp.GLOW, p.x, cy, p.z, 2, 0xFFFFFF, 1 - k); g.bill(Sp.STAR, p.x, cy, p.z, .6f + out(k) * .8f, .6f + out(k) * .8f, .4f, g.c2, .8f * (1 - k) * (1 - k)); g.bill(Sp.RING, p.x, cy, p.z, .5f + out(k) * 1.7f, g.c1, 1 - k); }
        for (int i = 0, m = g.n(60); i < m; i++) { float q = cl(T / (.5f + g.r(i, 1) * .28f)); if (q >= 1) continue; float a = g.r(i, 2) * TAU, e = g.rs(i, 3), d = out(q) * (.6f + g.r(i, 4) * 1.5f), y = cy + e * d * .8f + .5f * q - 1.9f * q * q; if (y < .04f) y = .04f; int c = i % 3 == 0 ? g.c2 : i % 3 == 1 ? g.c1 : 0xFFE14D; if (i % 4 == 0) g.bill(Sp.SHARD, p.x + cos(a) * d, y, p.z + sin(a) * d, .12f, .2f, a + q * 6, g.c1, 1 - q * q); else g.bill(Sp.SOLID, p.x + cos(a) * d, y, p.z + sin(a) * d, .045f, .045f * Math.abs(cos(q * 14 + i)), a + q * 5, c, 1 - q * q); } // Gummifetzen und Konfetti
    }

    static final float KB = .56f;
    /** Wie weit der König schon umgekippt ist (nach links). */
    static float kingTilt(FxCanvas g) { float t = g.t, q = g.seg(1.52f, 2.06f), T = t - 2.06f; if (q < 1) return 1.5708f * q * q * q + (q > 0 ? .05f * q * (1 - q) : 0); return 1.5708f - .22f * Math.abs(sin(T * 11)) * (float) Math.exp(-T * 7); }
    /** Punkt am König (px zur Seite, py nach oben), gekippt um die linke Kante vom Sockel. */
    static Vector3f king(FxCanvas g, float px, float py, float ph) { float w = .43f * g.personScale, c = cos(ph), s = sin(ph), a = px + w; return rh(g).mul(.6f * out(g.seg(.1f, .4f)) - w + a * c - py * s).add(0, .05f + a * s + py * c, 0); }
    private static void checkmate(FxCanvas g) {
        float f = g.fade(.2f, .25f), ps = g.personScale, ph = kingTilt(g), t = g.t; Vector3f r = rh(g); int foe = mix(g.c1, 0x3A3348, .78f);
        if (g.rear()) {
            float R = 1.85f * back(g.seg(0, .35f)), y0 = g.yaw0; g.flat(Sp.GLOW, 0, .02f, 0, R * 1.5f, 0, 0x0A0810, .8f * f); g.plane(Sp.BOARD, 0, .045f, 0, loc(y0, R, 0, 0), loc(y0, 0, 0, R), mix(g.c1, 0xB98A54, .35f), f);
            float a = 1 - g.seg(3, 3.4f), hop = g.seg(.6f, .88f); if (hop > 0) { Vector3f k = new Vector3f(r).mul(-2.2f + 1.35f * hop).add(g.near(-1.15f)); rise(g, Sp.KNIGHT, k.x, .82f + sin(hop * 3.14f) * .7f, k.z, new Vector3f(r).mul(-.41f), .82f, foe, a * cl(hop * 4)); } // Springer hüpft dazu
        }
        if (!g.fore()) return;
        float a = 1 - g.seg(2.95f, 3.35f), in = g.seg(.95f, 1.15f), mv = g.seg(1.2f, 1.52f), rec = out(g.seg(1.55f, 1.8f)); Vector3f q = new Vector3f(r).mul(2.05f - .72f * mv * mv - .28f * rec).add(g.near(-.1f)); // Dame
        if (in > 0) { float y = .98f + (1 - out(in)) * 1.2f + sin(mv * 3.14f) * .45f, le = .3f * sin(g.seg(1.42f, 1.7f) * 3.14f), c = cos(le), s = sin(le); Vector3f u = new Vector3f(r).mul(c * .49f).add(0, s * .49f, 0), v = new Vector3f(r).mul(s * .98f).add(0, -c * .98f, 0); if (le < .01f) rise(g, Sp.QUEEN, q.x, y, q.z, new Vector3f(r).mul(.49f), .98f, foe, a * in); else g.plane(Sp.QUEEN, q.x, y, q.z, u, v, foe, a); }
        float up = back(g.seg(.4f, .65f)), h = KB * ps * up, c = cos(ph), s = sin(ph), ka = 1 - g.seg(2.85f, 3.2f); Vector3f n = g.near(.36f * ps); if (up > .05f) { Vector3f b = king(g, 0, h / 2, ph).add(n), u = new Vector3f(r).mul(c * .44f * ps).add(0, s * .44f * ps, 0), v = new Vector3f(r).mul(s * h * .52f).add(0, -c * h * .52f, 0); g.plane(Sp.KING_BASE, b.x, b.y, b.z, u, v, mix(g.c1, 0x6A5A40, .3f), ka); } // Sockel
        if (g.who == null) { Vector3f b = king(g, 0, h + .95f * ps, ph); g.bill(Sp.GHOST, b.x, b.y, b.z, 1.02f * ps, 1.02f * ps, ph, g.lite(.4f), ka); }
        float cr = in(g.seg(.85f, 1.05f)); if (cr > 0) { float fly = 0, k = .36f * ps; Vector3f b = king(g, 0, h + 1.9f * ps + k * .72f + (1 - cr) * 1.4f, ph).add(g.near(.02f)), u = new Vector3f(r).mul(c * k).add(0, s * k, 0), v = new Vector3f(r).mul(s * k).add(0, -c * k, 0); g.plane(Sp.KING_CROWN, b.x, b.y, b.z, u, v, g.c2, ka * cr); } // Krone
        float fl = g.seg(1.02f, 1.35f); if (fl > 0 && fl < 1) { Vector3f b = king(g, 0, h + 2 * ps, 0).add(n); g.spark(b.x, b.y, b.z, .7f * sin(fl * 3.14f), fl * 2, 0xFFFFFF, 1 - fl); }
        float hit = g.seg(1.5f, 1.78f); if (hit > 0 && hit < 1) { Vector3f b = new Vector3f(r).mul(.98f).add(g.near(.5f)); g.bill(Sp.STAR, b.x, 1.1f, b.z, .25f + .3f * out(hit), .25f + .3f * out(hit), .2f, 0xFFF3C0, 1 - hit); g.bill(Sp.RING, b.x, 1.1f, b.z, .2f + .6f * out(hit), g.c2, 1 - hit); }
        float d = g.seg(2.05f, 2.6f); if (d > 0 && d < 1) for (int i = 0; i < 16; i++) { float x = .4f - i * .19f; Vector3f b = new Vector3f(r).mul(x).add(g.near((i % 2 == 0 ? 1 : -1) * (.3f + d * .5f))); g.bill(Sp.SMOKE, b.x, .1f + d * .25f, b.z, .2f + d * .3f, .15f + d * .2f, i, 0xD8CDB8, .55f * (1 - d)); }
        float st = g.seg(2.12f, 2.28f); if (st > 0) { float z = 1 + (1 - st) * .8f, sh = st >= 1 ? (float) Math.exp(-(t - 2.28f) * 9) * sin((t - 2.28f) * 60) * .05f : 0; Vector3f b = g.near(.6f); g.bill(Sp.GLOW, b.x, 2.35f, b.z, 2.1f, .7f, 0, 0x1A1208, .6f * st * a); g.bill(Sp.MATE, b.x + r.x * sh, 2.35f, b.z + r.z * sh, 1.75f * z, .4375f * z, .05f, g.c2, st * a); g.bill(Sp.MATE, b.x + r.x * sh, 2.35f, b.z + r.z * sh, 1.75f * z, .4375f * z, .05f, 0xFFFFFF, st * a * .35f); } // Schriftzug
    }
}
