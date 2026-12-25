package dev.pvputils.totem;

import dev.pvputils.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.*;

/**
 * Erkennt das Server-Totem automatisch, auch wenn der Server es ständig wechselt.
 * 1) Bei jedem Pop (Status 35): Welches Item ist aus der Hand verschwunden? Das ist das Totem.
 * 2) Jede Sekunde: Hat ein Item in deinem Inventar den Totem-Effekt (death_protection)? Dann ist es das Totem.
 */
public final class TotemAutoDetect {
    private TotemAutoDetect() {}

    private record Hands(String main, int mainN, boolean mainDmg, String off, int offN, boolean offDmg) {}

    private static final class Pending {
        final int entityId; final Hands before; final boolean self; int ticks = 12;
        Pending(int entityId, Hands before, boolean self) { this.entityId = entityId; this.before = before; this.self = self; }
    }

    private static final Map<Integer, Hands> LAST = new HashMap<>();
    private static final List<Pending> PENDING = new ArrayList<>();
    private static long tick;

    private static String id(ItemStack s) { return s.isEmpty() ? "" : Registries.ITEM.getId(s.getItem()).toString(); }

    private static Hands of(PlayerEntity p) {
        ItemStack m = p.getMainHandStack(), o = p.getOffHandStack();
        return new Hands(id(m), m.getCount(), m.isDamageable(), id(o), o.getCount(), o.isDamageable());
    }

    /** Wurde aus dieser Hand ein Item verbraucht (weg oder weniger)? */
    private static boolean consumed(String beforeId, int beforeN, boolean dmg, String nowId, int nowN) {
        if (beforeId.isEmpty() || dmg) return false; // Waffen/Rüstung/Werkzeuge sind nie das Totem
        return nowId.isEmpty() || (nowId.equals(beforeId) && nowN < beforeN);
    }

    private static String check(Hands b, Hands now) {
        // Offhand zuerst – da hat man im PvP fast immer das Totem
        if (consumed(b.off, b.offN, b.offDmg, now.off, now.offN)) return b.off;
        if (consumed(b.main, b.mainN, b.mainDmg, now.main, now.mainN)) return b.main;
        return null;
    }

    /** Status 35 kam an. Die Hände vom letzten Tick merken und gleich/in den nächsten Ticks vergleichen. */
    public static void onPop(PlayerEntity p) {
        if (!ModConfig.get().totemAuto) return;
        Hands before = LAST.getOrDefault(p.getId(), of(p));
        boolean self = p == MinecraftClient.getInstance().player;
        String found = check(before, of(p));
        if (found != null) learn(found);
        else PENDING.add(new Pending(p.getId(), before, self));
    }

    public static void tick(MinecraftClient mc) {
        tick++;
        if (mc.world == null || mc.player == null) { LAST.clear(); PENDING.clear(); return; }
        if (!ModConfig.get().totemAuto) { LAST.clear(); PENDING.clear(); return; }

        Iterator<Pending> it = PENDING.iterator();
        while (it.hasNext()) {
            Pending pd = it.next();
            Entity e = mc.world.getEntityById(pd.entityId);
            if (!(e instanceof PlayerEntity p)) { it.remove(); continue; }
            String found = check(pd.before, of(p));
            if (found != null) { learn(found); it.remove(); }
            else if (--pd.ticks <= 0) it.remove();
        }

        LAST.clear();
        for (AbstractClientPlayerEntity p : mc.world.getPlayers()) LAST.put(p.getId(), of(p));

        // Items mit Totem-Effekt im eigenen Inventar
        if (tick % 20 == 0) {
            var inv = mc.player.getInventory();
            for (int i = 0; i < inv.size(); i++) {
                ItemStack s = inv.getStack(i);
                if (!s.isEmpty() && !s.isOf(Items.TOTEM_OF_UNDYING) && s.contains(DataComponentTypes.DEATH_PROTECTION)) {
                    learn(id(s));
                    break;
                }
            }
        }
    }

    public static void clear() { LAST.clear(); PENDING.clear(); }

    /** Neues Server-Totem übernehmen und kurz Bescheid geben. */
    public static void learn(String itemId) {
        ModConfig c = ModConfig.get();
        String value = itemId.equals("minecraft:totem_of_undying") ? "" : itemId;
        String old = c.totemItemId == null ? "" : c.totemItemId.trim();
        if (value.equals(old)) return;
        c.totemItemId = value;
        ModConfig.save();
        MinecraftClient mc = MinecraftClient.getInstance();
        if (c.totemAutoMessage && dev.pvputils.sync.Team.on() && mc.inGameHud != null) {
            ItemStack shown = value.isEmpty() ? new ItemStack(Items.TOTEM_OF_UNDYING)
                    : new ItemStack(Registries.ITEM.get(Identifier.tryParse(value)));
            mc.inGameHud.getChatHud().addMessage(Text.literal("[PvP Utils] ").formatted(Formatting.DARK_AQUA)
                    .append(Text.literal("Neues Server-Totem erkannt: ").formatted(Formatting.GRAY))
                    .append(shown.getName().copy().formatted(Formatting.GOLD)));
        }
    }
}
