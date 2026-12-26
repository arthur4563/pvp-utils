package dev.pvputils.totem;

import dev.pvputils.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

import java.util.*;

/**
 * Totem Pop Counter.
 * Ein Pop wird über das Totem-Signal vom Server erkannt (Entity-Status 35). Das kommt bei jedem Item mit
 * Totem-Effekt, also auch bei eigenen Server-Totems. Optional zusätzlich: Totem verschwindet aus der Hand.
 */
public final class TotemPopTracker {
    public static final class Entry {
        public final UUID id;
        public String name;
        public int pops;
        public long lastPopMs;
        public boolean dead;
        public Entry(UUID id, String name) { this.id = id; this.name = name; }
    }

    private static final Map<UUID, Entry> ENTRIES = new LinkedHashMap<>();
    /** Letzter Pop pro Entity-ID (Tick), um doppelte Zählungen zu vermeiden. */
    private static final Map<Integer, Long> LAST_SIGNAL = new HashMap<>();
    /** Hände, in denen beim letzten Tick ein Totem war. */
    private static final Map<Integer, boolean[]> HELD = new HashMap<>();
    private static final Map<Integer, Long> PENDING = new HashMap<>();
    private static long tick;

    public static String toastText = null;
    public static long toastUntilMs = 0;

    private TotemPopTracker() {}

    /**
     * Ist dieses Item ein Totem? Echtes Totem, jedes Item mit Totem-Effekt und das (automatisch erkannte
     * oder eingetragene) Server-Totem zählen alle.
     */
    public static boolean isTotem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (stack.isOf(Items.TOTEM_OF_UNDYING) || stack.contains(DataComponentTypes.DEATH_PROTECTION)) return true;
        String id = ModConfig.get().totemItemId;
        return id != null && !id.isBlank() && Registries.ITEM.getId(stack.getItem()).toString().equals(id.trim());
    }

    /** Darf man diesem Item ansehen, dass es ein Totem ist? Ohne Team-Modus nur beim normalen Totem. */
    public static boolean shown(ItemStack stack) { return dev.pvputils.sync.Team.on() ? isTotem(stack) : stack != null && stack.isOf(Items.TOTEM_OF_UNDYING); }

    /** Status 35 vom Server. */
    public static void onTotemSignal(Entity entity) {
        if (!(entity instanceof PlayerEntity player)) return;
        TotemAutoDetect.onPop(player);
        Long last = LAST_SIGNAL.get(entity.getId());
        if (last != null && tick - last < 5) return;
        LAST_SIGNAL.put(entity.getId(), tick);
        PENDING.remove(entity.getId());
        pop(player);
    }

    /** Status 3 vom Server (Tod). */
    public static void onDeath(Entity entity) {
        if (!(entity instanceof PlayerEntity player)) return;
        ModConfig c = ModConfig.get();
        Entry e = ENTRIES.get(player.getUuid());
        if (e == null || e.pops == 0 || !c.totemEnabled) return;
        if (c.totemDeathChat) chat(format(c.totemDeathFormat, e.name, e.pops));
        if (c.totemResetOnDeath) ENTRIES.remove(player.getUuid());
        else e.dead = true;
    }

    private static void pop(PlayerEntity player) {
        ModConfig c = ModConfig.get();
        if (!c.totemEnabled) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        boolean self = player == mc.player;
        if (self && !c.totemCountSelf) return;
        if (!self && c.totemRange > 0 && mc.player != null && player.distanceTo(mc.player) > c.totemRange) return;
        Entry e = ENTRIES.computeIfAbsent(player.getUuid(), u -> new Entry(u, player.getName().getString()));
        e.name = player.getName().getString();
        e.pops++;
        e.dead = false;
        e.lastPopMs = System.currentTimeMillis();
        // neu gepoppte Spieler nach oben
        ENTRIES.remove(e.id);
        LinkedHashMap<UUID, Entry> copy = new LinkedHashMap<>();
        copy.put(e.id, e);
        copy.putAll(ENTRIES);
        ENTRIES.clear();
        ENTRIES.putAll(copy);

        if (c.totemChat) chat(format(c.totemChatFormat, e.name, e.pops));
        if (c.totemToast) {
            toastText = format("&f{name} &7hat sein &e{pops}. &7Totem gepoppt", e.name, e.pops);
            toastUntilMs = System.currentTimeMillis() + 2500;
        }
        if (c.totemSound && c.totemSoundVolume > 0) {
            mc.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), 1.6f, c.totemSoundVolume / 100f));
        }
    }

    /** Für Tests */
    public static void testPop(String name, int pops) { UUID u = UUID.nameUUIDFromBytes(name.getBytes()); Entry e = new Entry(u, name); e.pops = pops; e.lastPopMs = System.currentTimeMillis(); ENTRIES.put(u, e); }
    public static void tick(MinecraftClient mc) {
        tick++;
        if (mc.world == null) { clear(); return; }
        ModConfig c = ModConfig.get();
        if (c.totemResetSeconds > 0) {
            long cutoff = System.currentTimeMillis() - c.totemResetSeconds * 1000L;
            ENTRIES.values().removeIf(e -> e.lastPopMs < cutoff);
        }
        if (!c.totemEnabled || !c.totemItemFallback) { HELD.clear(); PENDING.clear(); return; }
        Set<Integer> seen = new HashSet<>();
        for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
            int id = p.getId();
            seen.add(id);
            boolean main = isTotem(p.getMainHandStack()), off = isTotem(p.getOffHandStack());
            boolean[] before = HELD.put(id, new boolean[]{main, off});
            if (before != null && p.isAlive() && ((before[0] && !main) || (before[1] && !off)) && p.hurtTime > 0) {
                Long last = LAST_SIGNAL.get(id);
                if (last == null || tick - last > 5) PENDING.put(id, tick);
            }
        }
        HELD.keySet().retainAll(seen);
        Iterator<Map.Entry<Integer, Long>> it = PENDING.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Long> en = it.next();
            if (tick - en.getValue() < 3) continue;
            it.remove();
            Entity ent = mc.world.getEntityById(en.getKey());
            Long last = LAST_SIGNAL.get(en.getKey());
            if (ent instanceof PlayerEntity p && (last == null || tick - last > 5)) {
                LAST_SIGNAL.put(en.getKey(), tick);
                pop(p);
            }
        }
    }

    public static void clear() {
        ENTRIES.clear(); LAST_SIGNAL.clear(); HELD.clear(); PENDING.clear();
    }

    public static List<Entry> entries() { return new ArrayList<>(ENTRIES.values()); }

    public static int popsOf(UUID id) {
        Entry e = ENTRIES.get(id);
        return e == null ? 0 : e.pops;
    }

    public static String format(String fmt, String name, int pops) {
        return fmt.replace("{name}", name).replace("{pops}", String.valueOf(pops)).replace("{s}", pops == 1 ? "" : "s").replace('&', '§');
    }

    private static void chat(String msg) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.inGameHud != null) mc.inGameHud.getChatHud().addMessage(Text.literal(msg));
    }
}
