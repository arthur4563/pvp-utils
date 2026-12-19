package dev.pvputils.fx;

import dev.pvputils.config.ModConfig;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Pop-Effekte: nur bei dir sichtbar (Partikel, Blitz, Töne werden nur im eigenen Spiel erzeugt). */
public final class PopEffects {
    public static final String[] NAMES = {"Blitz", "Explosion", "Feuerwerk", "Herzen", "Flammen-Ring", "Seelenfeuer",
            "Blut", "Konfetti", "Totem-Regen", "Ender", "Noten", "Schnee", "Wolke", "Glitzer", "Wut", "Seelen",
            "Hexen-Spirale", "Funken", "Schockwelle", "Tinte", "Kirschblüten", "Lava", "Sculk", "Leuchten",
            "Verzauberung", "Krit-Regen", "Smaragd", "Diamant", "Zufall"};
    public static final String[] WHO = {"Gegner", "Alle", "Nur ich"};

    private static final Random RND = new Random();
    private static final List<int[]> BOLTS = new ArrayList<>();
    private static int boltId = -100000;

    private PopEffects() {}

    /** Bei jedem Totem-Pop. */
    public static void onPop(PlayerEntity p) { trigger(p, false); }

    /** Beim Tod eines Spielers. */
    public static void onDeath(Entity e) { if (e instanceof PlayerEntity p && ModConfig.get().popFxDeath) trigger(p, true); }

    private static void trigger(PlayerEntity p, boolean death) {
        ModConfig c = ModConfig.get();
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!c.popFxEnabled || mc.player == null || mc.world == null) return;
        boolean self = p == mc.player;
        if (c.popFxWho == 0 && self) return;
        if (c.popFxWho == 2 && !self) return;
        if (!self && p.distanceTo(mc.player) > 64) return;
        // in der Ich-Perspektive nicht direkt vor die eigenen Augen
        play(mc.world, p.getEntityPos(), c.popFxStyle, death);
    }

    /** Zum Testen im Menü: vor dir. */
    public static void preview() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;
        Vec3d look = mc.player.getRotationVec(1f);
        Vec3d pos = mc.player.getEntityPos().add(look.x * 4, 0, look.z * 4);
        play(mc.world, pos, ModConfig.get().popFxStyle, false);
    }

    public static void play(ClientWorld w, Vec3d pos, int style, boolean death) {
        ModConfig c = ModConfig.get();
        int s = Math.floorMod(style, NAMES.length);
        if (s == NAMES.length - 1) s = RND.nextInt(NAMES.length - 1);
        float m = Math.max(0.25f, c.popFxAmount / 100f) * (death ? 1.6f : 1f);
        double x = pos.x, y = pos.y, z = pos.z;
        SoundEvent sound = null;
        switch (s) {
            case 0 -> { bolt(w, x, y, z); }
            case 1 -> { w.addParticleClient(ParticleTypes.EXPLOSION_EMITTER, x, y + 1, z, 0, 0, 0); burst(w, ParticleTypes.EXPLOSION, x, y + 1, z, n(6, m), 0.8); sound = SoundEvents.ENTITY_GENERIC_EXPLODE.value(); }
            case 2 -> { for (int k = 0; k < 3; k++) sphere(w, ParticleTypes.FIREWORK, x, y + 2 + k * 0.4, z, n(40, m), 0.25 + k * 0.08); sound = SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST; }
            case 3 -> { burst(w, ParticleTypes.HEART, x, y + 1.2, z, n(18, m), 0.7); sound = SoundEvents.ENTITY_PLAYER_LEVELUP; }
            case 4 -> { for (int k = 0; k < 3; k++) ring(w, ParticleTypes.FLAME, x, y + 0.2 + k * 0.6, z, n(36, m), 0.8 + k * 0.2, 0.04); sound = SoundEvents.ITEM_FIRECHARGE_USE; }
            case 5 -> { spiral(w, ParticleTypes.SOUL_FIRE_FLAME, x, y, z, n(70, m), 0.8); sound = SoundEvents.PARTICLE_SOUL_ESCAPE.value(); }
            case 6 -> { burst(w, new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.getDefaultState()), x, y + 1, z, n(60, m), 0.5); sound = SoundEvents.BLOCK_STONE_BREAK; }
            case 7 -> { for (int i = 0; i < n(80, m); i++) { int col = java.awt.Color.HSBtoRGB(RND.nextFloat(), 0.8f, 1f) & 0xFFFFFF; w.addParticleClient(new DustParticleEffect(col, 1.2f), x + g(0.6), y + 1.5 + g(0.6), z + g(0.6), 0, 0, 0); } sound = SoundEvents.ENTITY_FIREWORK_ROCKET_TWINKLE; }
            case 8 -> { burst(w, ParticleTypes.TOTEM_OF_UNDYING, x, y + 1, z, n(90, m), 0.9); }
            case 9 -> { burst(w, ParticleTypes.PORTAL, x, y + 1, z, n(90, m), 1.2); burst(w, ParticleTypes.REVERSE_PORTAL, x, y + 1, z, n(40, m), 0.3); sound = SoundEvents.ENTITY_ENDERMAN_TELEPORT; }
            case 10 -> { burst(w, ParticleTypes.NOTE, x, y + 1.5, z, n(16, m), 0.8); sound = SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(); }
            case 11 -> { burst(w, ParticleTypes.SNOWFLAKE, x, y + 1, z, n(70, m), 0.35); sound = SoundEvents.BLOCK_POWDER_SNOW_BREAK; }
            case 12 -> { burst(w, ParticleTypes.CLOUD, x, y + 1, z, n(40, m), 0.25); sound = SoundEvents.ENTITY_BREEZE_WIND_BURST.value(); }
            case 13 -> { sphere(w, ParticleTypes.END_ROD, x, y + 1, z, n(50, m), 0.18); sound = SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME; }
            case 14 -> { burst(w, ParticleTypes.ANGRY_VILLAGER, x, y + 1.5, z, n(12, m), 0.7); sound = SoundEvents.ENTITY_VILLAGER_NO; }
            case 15 -> { for (int i = 0; i < n(25, m); i++) w.addParticleClient(ParticleTypes.SOUL, x + g(0.6), y + RND.nextDouble() * 2, z + g(0.6), 0, 0.05, 0); sound = SoundEvents.PARTICLE_SOUL_ESCAPE.value(); }
            case 16 -> { spiral(w, ParticleTypes.WITCH, x, y, z, n(80, m), 0.9); sound = SoundEvents.ENTITY_WITCH_CELEBRATE; }
            case 17 -> { burst(w, ParticleTypes.ELECTRIC_SPARK, x, y + 1, z, n(80, m), 0.6); sound = SoundEvents.BLOCK_COPPER_BULB_TURN_ON; }
            case 18 -> { w.addParticleClient(ParticleTypes.SONIC_BOOM, x, y + 1, z, 0, 0, 0); ring(w, ParticleTypes.SONIC_BOOM, x, y + 1, z, n(6, m), 1.2, 0); sound = SoundEvents.ENTITY_WARDEN_SONIC_BOOM; }
            case 19 -> { burst(w, ParticleTypes.SQUID_INK, x, y + 1, z, n(40, m), 0.25); sound = SoundEvents.ENTITY_SQUID_SQUIRT; }
            case 20 -> { for (int i = 0; i < n(60, m); i++) w.addParticleClient(ParticleTypes.CHERRY_LEAVES, x + g(1.2), y + 2 + RND.nextDouble(), z + g(1.2), 0, 0, 0); sound = SoundEvents.BLOCK_CHERRY_LEAVES_BREAK; }
            case 21 -> { burst(w, ParticleTypes.LAVA, x, y + 1, z, n(30, m), 0.3); burst(w, ParticleTypes.FLAME, x, y + 1, z, n(30, m), 0.2); sound = SoundEvents.BLOCK_LAVA_POP; }
            case 22 -> { for (int i = 0; i < n(30, m); i++) w.addParticleClient(ParticleTypes.SCULK_SOUL, x + g(0.6), y + RND.nextDouble() * 2, z + g(0.6), 0, 0.05, 0); sound = SoundEvents.BLOCK_SCULK_SHRIEKER_SHRIEK; }
            case 23 -> { sphere(w, ParticleTypes.GLOW, x, y + 1, z, n(60, m), 0.6); sound = SoundEvents.ENTITY_GLOW_SQUID_SQUIRT; }
            case 24 -> { for (int i = 0; i < n(120, m); i++) w.addParticleClient(ParticleTypes.ENCHANT, x + g(1.5), y + 2.5 + g(1), z + g(1.5), g(1), -1, g(1)); sound = SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE; }
            case 25 -> { burst(w, ParticleTypes.CRIT, x, y + 1, z, n(60, m), 0.8); burst(w, ParticleTypes.ENCHANTED_HIT, x, y + 1, z, n(40, m), 0.8); sound = SoundEvents.ENTITY_PLAYER_ATTACK_CRIT; }
            case 26 -> { burst(w, ParticleTypes.HAPPY_VILLAGER, x, y + 1, z, n(50, m), 0.6); sound = SoundEvents.ENTITY_PLAYER_LEVELUP; }
            case 27 -> { burst(w, new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.DIAMOND_BLOCK.getDefaultState()), x, y + 1, z, n(60, m), 0.5); sound = SoundEvents.BLOCK_AMETHYST_CLUSTER_BREAK; }
            default -> {}
        }
        if (sound != null && c.popFxSound && c.popFxVolume > 0)
            w.playSoundClient(x, y, z, sound, SoundCategory.PLAYERS, c.popFxVolume / 100f, 0.9f + RND.nextFloat() * 0.2f, false);
    }

    private static int n(int base, float m) { return Math.max(1, Math.round(base * m)); }
    private static double g(double s) { return (RND.nextDouble() * 2 - 1) * s; }

    private static void burst(ClientWorld w, ParticleEffect p, double x, double y, double z, int n, double speed) {
        for (int i = 0; i < n; i++) w.addParticleClient(p, x + g(0.3), y + g(0.4), z + g(0.3), g(speed), g(speed) + speed * 0.3, g(speed));
    }

    private static void sphere(ClientWorld w, ParticleEffect p, double x, double y, double z, int n, double speed) {
        for (int i = 0; i < n; i++) {
            double u = RND.nextDouble() * 2 - 1, t = RND.nextDouble() * Math.PI * 2, r = Math.sqrt(1 - u * u);
            w.addParticleClient(p, x, y, z, r * Math.cos(t) * speed, u * speed, r * Math.sin(t) * speed);
        }
    }

    private static void ring(ClientWorld w, ParticleEffect p, double x, double y, double z, int n, double radius, double up) {
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            w.addParticleClient(p, x + Math.cos(a) * radius, y, z + Math.sin(a) * radius, Math.cos(a) * 0.05, up, Math.sin(a) * 0.05);
        }
    }

    private static void spiral(ClientWorld w, ParticleEffect p, double x, double y, double z, int n, double radius) {
        for (int i = 0; i < n; i++) {
            double t = i / (double) n, a = t * Math.PI * 6;
            w.addParticleClient(p, x + Math.cos(a) * radius * (1 - t * 0.5), y + t * 2.4, z + Math.sin(a) * radius * (1 - t * 0.5), 0, 0.02, 0);
        }
    }

    /** Blitz nur im eigenen Spiel (macht keinen Schaden, wird nach 1 Sekunde entfernt). */
    private static void bolt(ClientWorld w, double x, double y, double z) {
        LightningEntity e = new LightningEntity(EntityType.LIGHTNING_BOLT, w);
        e.setCosmetic(true);
        e.setId(boltId--);
        e.refreshPositionAfterTeleport(x, y, z);
        w.addEntity(e);
        BOLTS.add(new int[]{e.getId(), 25});
        if (ModConfig.get().popFxSound && ModConfig.get().popFxVolume > 0)
            w.playSoundClient(x, y, z, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.WEATHER, ModConfig.get().popFxVolume / 100f * 0.6f, 1f, false);
    }

    public static void tick(MinecraftClient mc) {
        if (BOLTS.isEmpty()) return;
        for (int i = BOLTS.size() - 1; i >= 0; i--) {
            int[] b = BOLTS.get(i);
            if (--b[1] <= 0) {
                if (mc.world != null && mc.world.getEntityById(b[0]) != null) mc.world.removeEntity(b[0], Entity.RemovalReason.DISCARDED);
                BOLTS.remove(i);
            }
        }
    }
}
