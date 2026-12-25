package dev.pvputils.fx;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.play.EntityDamageS2CPacket;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Sammelt Pops und Tode und merkt sich, wer womit zuletzt Schaden gemacht hat.
 * So weiß man, ob ein Pop durch eine Mace kam und ob du ihn verursacht hast.
 */
public final class PopEvents {
    public static final String[] MODES = {"Bei jedem Pop", "Nur Mace-Pops", "Nur beim Tod", "Pop und Tod", "Mace-Pop und Tod"};
    public static final String[] WHO = {"Gegner", "Alle", "Nur ich", "Von mir verursacht"};
    public static final String[] KILL_WHO = {"Gegner", "Alle", "Nur ich", "Nur meine Kills"};

    /** cause = wer zuletzt getroffen hat (seit causeMs) */
    private record Hit(long ms, int cause, UUID by, long causeMs, boolean mace) {}
    private record Pending(int id, Vec3d pos, boolean self, boolean death, long ms, Entity e) {}
    private static final Map<Integer, Hit> HITS = new HashMap<>();
    private static final List<Pending> PENDING = new ArrayList<>();
    private static final Map<Integer, Long> LAST = new HashMap<>();

    private PopEvents() {}

    public static void onDamage(EntityDamageS2CPacket p) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;
        boolean mace = p.sourceType().matchesKey(DamageTypes.MACE_SMASH);
        if (!mace && mc.world.getEntityById(p.sourceCauseId()) instanceof LivingEntity le && le.getMainHandStack().isOf(Items.MACE)) mace = true;
        if (HITS.size() > 200) HITS.clear();
        long now = System.currentTimeMillis(), since = now; int cause = p.sourceCauseId(); UUID by = mc.world.getEntityById(cause) instanceof PlayerEntity k ? k.getUuid() : null;
        // Sturz, Feuer oder eigener Crystal: zählt wie in Minecraft noch für den, der davor getroffen hat
        Hit old = HITS.get(p.entityId());
        if (old != null && !(cause != p.entityId() && mc.world.getEntityById(cause) instanceof PlayerEntity)) { cause = old.cause; by = old.by; since = old.causeMs; }
        HITS.put(p.entityId(), new Hit(now, cause, by, since, mace));
    }

    public static void onPop(Entity e) { queue(e, false); }
    public static void onDeath(Entity e) { queue(e, true); }

    private static void queue(Entity e, boolean death) {
        if (!(e instanceof PlayerEntity p)) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        long now = System.currentTimeMillis();
        for (Pending q : PENDING) if (q.id == p.getId() && q.death == death) return; // doppeltes Signal
        Long last = LAST.get(p.getId());
        if (!death && last != null && now - last < 250) return;
        if (!death) LAST.put(p.getId(), now);
        if (LAST.size() > 200) LAST.clear();
        PENDING.add(new Pending(p.getId(), p.getEntityPos(), p == mc.player, death, System.currentTimeMillis(), p));
    }

    /** Einen Tick später auswerten, damit die Schadens-Info sicher da ist. */
    public static void tick(MinecraftClient mc) {
        if (PENDING.isEmpty()) return;
        long now = System.currentTimeMillis();
        List<Pending> ready = new ArrayList<>();
        PENDING.removeIf(p -> { if (now - p.ms >= 40) { ready.add(p); return true; } return false; });
        for (Pending p : ready) {
            Hit h = HITS.get(p.id);
            boolean recent = h != null && Math.abs(p.ms - h.ms) < 1500;
            boolean mace = recent && h.mace;
            boolean byMe = h != null && mc.player != null && h.cause == mc.player.getId() && p.ms - h.causeMs < (p.death ? 5000 : 1500);
            if (mc.player != null && !p.self && p.pos.distanceTo(mc.player.getEntityPos()) > 64) continue;
            UUID killer = p.death && h != null && p.ms - h.causeMs < 5000 ? h.by : null;
            try { PopEffects.fire(p.pos, p.self, byMe, p.death, mace, p.e, killer); } catch (Throwable ignored) {}
            try { NeonRings.fire(p.pos, p.self, byMe, p.death, mace); } catch (Throwable ignored) {}
        }
    }

    public static boolean whoOk(int who, boolean self, boolean byMe) {
        return switch (who) { case 1 -> true; case 2 -> self; case 3 -> byMe && !self; default -> !self; };
    }

    public static boolean modeOk(int mode, boolean death, boolean mace) {
        return switch (mode) { case 1 -> !death && mace; case 2 -> death; case 3 -> true; case 4 -> death || mace; default -> !death; };
    }
}
