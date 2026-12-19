package dev.pvputils.egap;

import dev.pvputils.config.ModConfig;
import dev.pvputils.ui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;

import java.util.*;

/**
 * Zählt, wie viele (verzauberte) Goldäpfel andere Spieler gegessen haben.
 * Erkennung: Spieler isst mit dem Apfel in der Hand mindestens ~1,3 s lang und danach ist der Stack kleiner
 * (oder weg). Abgebrochenes Essen und Slot-Wechsel zählen so nicht.
 */
public final class EGapTracker {
    private EGapTracker() {}

    /** Ess-Zeit eines Apfels ist 32 Ticks; etwas Puffer für Lag. */
    private static final int MIN_TICKS = 26;
    /** So lange nach dem Loslassen noch auf das kleinere Stack warten. */
    private static final int GRACE = 4;

    public static final int EGAP = 1, GAP = 2;

    private static final class Use {
        Hand hand; String item; int kind; int count; long start; long stopped = -1;
    }

    public static final class Entry {
        public final UUID id;
        public String name;
        public int egaps, gaps;
        public long lastMs, lastEgapMs;
        /** Zeitpunkt des letzten Totem-Pops nach dem E-Gap (Pop löscht die Absorption). */
        public long poppedMs;
        public Entry(UUID id, String name) { this.id = id; this.name = name; }
    }

    private static final Map<UUID, Use> USING = new HashMap<>();
    private static final LinkedHashMap<UUID, Entry> ENTRIES = new LinkedHashMap<>();
    private static long tick;

    public static String id(ItemStack s) { return Registries.ITEM.getId(s.getItem()).toString(); }

    public static int kind(ItemStack s) {
        if (s == null || s.isEmpty()) return 0;
        ModConfig c = ModConfig.get();
        String id = id(s);
        String eg = c.egapItemId == null || c.egapItemId.isBlank() ? "minecraft:enchanted_golden_apple" : c.egapItemId.trim();
        if (id.equals(eg)) return EGAP;
        if (c.egapCountGapples && s.isOf(Items.GOLDEN_APPLE)) return GAP;
        return 0;
    }

    public static void clear() { USING.clear(); ENTRIES.clear(); stickyW = 0; }

    public static List<Entry> entries() {
        List<Entry> l = new ArrayList<>(ENTRIES.values());
        l.sort((a, b) -> Long.compare(b.lastMs, a.lastMs));
        return l;
    }

    public static Entry get(UUID id) { return ENTRIES.get(id); }

    /** Totem gepoppt: alle Effekte weg, also auch die E-Gap-Absorption. */
    public static void onPop(UUID id) {
        Entry e = ENTRIES.get(id);
        if (e != null && e.lastEgapMs > 0) e.poppedMs = System.currentTimeMillis();
    }

    /** true, solange der Timer ohne Pop noch laufen würde, der Gegner aber seitdem gepoppt ist. */
    public static boolean popped(Entry e) {
        return e.poppedMs > e.lastEgapMs && System.currentTimeMillis() - e.lastEgapMs < 120_000;
    }

    public static void onDeath(Entity e) {
        if (ModConfig.get().egapResetOnDeath) ENTRIES.remove(e.getUuid());
        USING.remove(e.getUuid());
    }

    public static void tick(MinecraftClient mc) {
        tick++;
        ModConfig c = ModConfig.get();
        if (!c.egapEnabled || mc.world == null || mc.player == null) return;
        Set<UUID> seen = new HashSet<>();
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player && !c.egapSelf) continue;
            if (p != mc.player && c.egapRange > 0 && p.distanceTo(mc.player) > c.egapRange) { USING.remove(p.getUuid()); continue; }
            UUID id = p.getUuid();
            seen.add(id);
            Use cur = USING.get(id);
            if (p.isUsingItem()) {
                Hand hand = p.getActiveHand();
                ItemStack s = p.getStackInHand(hand);
                int k = kind(s);
                if (k == 0) { USING.remove(id); continue; }
                String item = id(s);
                if (cur == null || cur.hand != hand || !cur.item.equals(item) || cur.stopped >= 0) {
                    // Apfel gegessen und sofort weitergegessen (Taste gehalten)? Dann ist der Stack kleiner.
                    if (cur != null && cur.stopped >= 0 && cur.hand == hand && cur.item.equals(item)
                            && s.getCount() < cur.count && cur.stopped - cur.start >= MIN_TICKS) {
                        eaten(p, cur.kind);
                    }
                    cur = new Use();
                    cur.hand = hand; cur.item = item; cur.kind = k; cur.count = s.getCount(); cur.start = tick;
                    USING.put(id, cur);
                } else if (s.getCount() < cur.count) {
                    // Stack kleiner, ohne dass das "isst"-Flag kurz aus war
                    if (tick - cur.start >= MIN_TICKS) eaten(p, cur.kind);
                    cur.count = s.getCount();
                    cur.start = tick;
                } else if (s.getCount() > cur.count) {
                    cur.count = s.getCount();
                }
            } else if (cur != null) {
                if (cur.stopped < 0) cur.stopped = tick;
                ItemStack now = p.getStackInHand(cur.hand);
                boolean smaller = now.isEmpty() || !id(now).equals(cur.item) || now.getCount() < cur.count;
                boolean longEnough = cur.stopped - cur.start >= MIN_TICKS;
                if (smaller && longEnough) {
                    // Slot gewechselt statt gegessen? Dann wäre der Apfel noch mit gleicher Anzahl im Inventar sichtbar –
                    // das sehen wir bei Gegnern nicht, deshalb zählt nur, wenn die Zeit gereicht hat.
                    eaten(p, cur.kind);
                    USING.remove(id);
                } else if (!longEnough || tick - cur.stopped > GRACE) {
                    USING.remove(id);
                }
            }
        }
        USING.keySet().retainAll(seen);
        if (c.egapResetSeconds > 0) {
            long limit = System.currentTimeMillis() - c.egapResetSeconds * 1000L;
            ENTRIES.values().removeIf(e -> e.lastMs < limit);
        }
    }

    private static void eaten(PlayerEntity p, int kind) {
        ModConfig c = ModConfig.get();
        Entry e = ENTRIES.computeIfAbsent(p.getUuid(), u -> new Entry(u, p.getName().getString()));
        e.name = p.getName().getString();
        long now = System.currentTimeMillis();
        e.lastMs = now;
        if (kind == EGAP) { e.egaps++; e.lastEgapMs = now; } else e.gaps++;
        // nach vorne holen
        ENTRIES.remove(e.id);
        ENTRIES.put(e.id, e);
        if (c.egapChat) {
            String fmt = kind == EGAP ? c.egapChatFormat : c.gapChatFormat;
            int n = kind == EGAP ? e.egaps : e.gaps;
            String msg = fmt.replace("{name}", e.name).replace("{count}", String.valueOf(n)).replace('&', '§');
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.inGameHud != null) mc.inGameHud.getChatHud().addMessage(Text.literal(msg));
        }
        if (c.egapSound && kind == EGAP && c.egapSoundVolume > 0) {
            MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.ENTITY_PLAYER_BURP, 1.3f, c.egapSoundVolume / 100f));
        }
    }

    /** Für Tests und die Vorschau. */
    public static void testEaten(PlayerEntity p, int kind) { eaten(p, kind); }

    // ------------------------------------------------------------------ Anzeige

    /** Restzeit der E-Gap-Absorption (2 min) in Sekunden, 0 = vorbei. */
    public static int absorptionLeft(Entry e) {
        if (e.lastEgapMs == 0 || e.poppedMs > e.lastEgapMs) return 0;
        long left = 120_000 - (System.currentTimeMillis() - e.lastEgapMs);
        return left > 0 ? (int) Math.ceil(left / 1000.0) : 0;
    }

    public static String mmss(int s) { return s / 60 + ":" + String.format("%02d", s % 60); }

    public static String ago(long ms) {
        long s = Math.max(0, (System.currentTimeMillis() - ms) / 1000);
        if (s < 60) return "vor " + s + "s";
        if (s < 3600) return "vor " + s / 60 + "m";
        return "vor " + s / 3600 + "h";
    }

    public static Text nametagSuffix(PlayerEntity p) {
        ModConfig c = ModConfig.get();
        if (!c.egapEnabled || !c.egapNametag) return null;
        Entry e = ENTRIES.get(p.getUuid());
        if (e == null || e.egaps == 0 && e.gaps == 0) return null;
        MutableText t = Text.literal(" ");
        if (e.egaps > 0) t.append(Text.literal("E" + e.egaps).withColor(0xFF55FF));
        if (e.gaps > 0) t.append(Text.literal((e.egaps > 0 ? " " : "") + "G" + e.gaps).withColor(0xFFAA00));
        int abs = absorptionLeft(e);
        if (c.egapShowTimer) {
            if (popped(e)) t.append(Text.literal(" Pop").withColor(0xFF5555));
            else if (abs > 0) t.append(Text.literal(" " + mmss(abs)).withColor(0xFFDD55));
        }
        return t;
    }

    public static String countText(Entry e) {
        String s = e.egaps + "×";
        if (ModConfig.get().egapCountGapples && e.gaps > 0) s += " +" + e.gaps + "G";
        return s;
    }

    public static int width(TextRenderer tr, List<Entry> list) {
        int w = tr.getWidth("E-GAPS") + 12;
        for (Entry e : list) {
            String right = rightText(e);
            w = Math.max(w, tr.getWidth(e.name) + 10 + tr.getWidth(countText(e)) + 8 + tr.getWidth(right) + 12);
        }
        return w;
    }

    private static String rightText(Entry e) {
        if (popped(e) && ModConfig.get().egapShowTimer) return "Pop";
        int abs = absorptionLeft(e);
        return abs > 0 && ModConfig.get().egapShowTimer ? "Abs " + mmss(abs) : ago(e.lastMs);
    }

    public static int height(int rows) { return 18 + Math.max(1, rows) * 11 + 3; }

    /**
     * Y-Position: stehen Effekt- und E-Gap-Liste beide rechts, bekommt die E-Gap-Liste einen festen Platz
     * unter dem Platz, den die Effekt-Liste maximal braucht. Hängt nur von den Einstellungen ab, nicht vom Inhalt.
     */
    public static int y() {
        ModConfig c = ModConfig.get();
        int y = c.egapHudY;
        if (c.egapHudX < 0 && c.effHudX < 0 && c.effEnabled && c.effHud && c.egapHudY >= c.effHudY) {
            y = Math.max(y, c.effHudY + Math.round(dev.pvputils.effects.EnemyEffects.height(c.effHudMax) * Ui.crisp(c.effHudScale / 100f)) + 6);
        }
        return y;
    }

    public static int x(int screenW, int w) {
        int x = ModConfig.get().egapHudX;
        return x < 0 ? screenW - w - 6 : Math.min(x, screenW - w);
    }

    /** Breiteste Breite dieser Sitzung (Liste springt nicht hin und her). */
    public static int stickyW;

    public static void draw(DrawContext ctx, TextRenderer tr, int x, int y, List<Entry> list, ModConfig c) { draw(ctx, tr, x, y, list, c, 0); }

    public static void draw(DrawContext ctx, TextRenderer tr, int x, int y, List<Entry> list, ModConfig c, int minW) {
        int w = Math.max(width(tr, list), minW), h = height(list.size());
        int bg = Ui.withAlpha(0x131418, Math.round(c.hudBackground * 2.55f));
        Ui.box(ctx, x, y, w, h, bg, Ui.withAlpha(0x25272D, Math.max(40, Math.round(c.hudBackground * 2.55f))));
        ctx.drawItem(new ItemStack(Items.ENCHANTED_GOLDEN_APPLE), x + w - 18, y + 1);
        ctx.drawText(tr, "E-GAPS", x + 6, y + 6, Ui.accent(), c.hudTextShadow);
        int yy = y + 19;
        for (Entry e : list) {
            ctx.drawText(tr, e.name, x + 6, yy, Ui.TEXT, c.hudTextShadow);
            String cnt = countText(e);
            int cx = x + 6 + tr.getWidth(e.name) + 10;
            ctx.drawText(tr, cnt, cx, yy, 0xFFFF77FF, c.hudTextShadow);
            String r = rightText(e);
            int col = r.equals("Pop") ? 0xFFFF5555 : r.startsWith("Abs") ? Ui.GOLD : Ui.MUTED;
            ctx.drawText(tr, r, x + w - tr.getWidth(r) - 6, yy, col, c.hudTextShadow);
            yy += 11;
        }
    }

    public static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ModConfig c = ModConfig.get();
        if (!c.egapEnabled || !c.egapHud || mc.options.hudHidden) return;
        List<Entry> list = entries();
        if (list.isEmpty()) return;
        if (list.size() > c.egapHudMax) list = list.subList(0, c.egapHudMax);
        int w = Math.max(width(mc.textRenderer, list), stickyW);
        stickyW = w;
        float sc = Ui.crisp(c.egapHudScale / 100f);
        List<Entry> shown = list;
        Ui.scaled(ctx, x(ctx.getScaledWindowWidth(), Math.round(w * sc)), y(), sc, () -> draw(ctx, mc.textRenderer, 0, 0, shown, c, w));
    }

    public static List<Entry> demo() {
        Entry a = new Entry(UUID.randomUUID(), "xyzoom"); a.egaps = 3; a.lastMs = a.lastEgapMs = System.currentTimeMillis() - 12_000;
        Entry b = new Entry(UUID.randomUUID(), "Steve123"); b.egaps = 2; b.lastMs = b.lastEgapMs = System.currentTimeMillis() - 40_000;
        b.poppedMs = System.currentTimeMillis() - 5_000;
        Entry d = new Entry(UUID.randomUUID(), "Alex"); d.egaps = 1; d.lastMs = d.lastEgapMs = System.currentTimeMillis() - 200_000;
        return List.of(a, b, d);
    }
}
