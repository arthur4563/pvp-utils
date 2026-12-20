package dev.pvputils.invsee;

import dev.pvputils.blast.BlastArmor;
import dev.pvputils.config.ModConfig;
import dev.pvputils.mixin.HandledScreenAccessor;
import dev.pvputils.totem.TotemPopTracker;
import dev.pvputils.ui.Ui;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Zeigt beim /invsee eine Übersicht über die gewählten Items an. */
public final class InvseeOverlay {
    private static String pendingTarget;
    private static long pendingUntil;

    private static Screen activeScreen;
    private static String activeName;

    // Ziehen
    private static String dragKey;      // "list" oder Item-ID
    private static double dragOffX, dragOffY;

    private static final int ROW_H = 18;

    public record Line(String id, ItemStack icon, Text name, int count) {}

    private InvseeOverlay() {}

    public static void onCommandSent(String command) {
        String[] parts = command.trim().split("\\s+");
        if (parts.length == 0) return;
        String cmd = parts[0].toLowerCase(Locale.ROOT);
        int colon = cmd.indexOf(':');
        if (colon >= 0) cmd = cmd.substring(colon + 1);
        List<String> cmds = Arrays.stream(ModConfig.get().invseeCommands.split(","))
                .map(s -> s.trim().toLowerCase(Locale.ROOT).replace("/", "")).filter(s -> !s.isEmpty()).toList();
        if (cmds.contains(cmd)) {
            pendingTarget = parts.length > 1 ? parts[1] : "";
            pendingUntil = System.currentTimeMillis() + 5000;
        }
    }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen == activeScreen) return; // nur Größe geändert
            activeScreen = null;
            if (!(screen instanceof HandledScreen<?>) || screen instanceof InventoryScreen
                    || screen instanceof CreativeInventoryScreen) return;
            ModConfig c = ModConfig.get();
            boolean viaCommand = pendingTarget != null && System.currentTimeMillis() < pendingUntil;
            if (!viaCommand && !c.invseeEveryChest) return;
            activeScreen = screen;
            activeName = viaCommand && !pendingTarget.isEmpty() ? pendingTarget : screen.getTitle().getString();
            pendingTarget = null;

            ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) -> render(s, ctx, mx, my));
            ScreenMouseEvents.allowMouseClick(screen).register((s, click) -> !startDrag(s, click.x(), click.y(), click.button()));
            ScreenMouseEvents.allowMouseDrag(screen).register((s, click, dx, dy) -> !drag(s, click.x(), click.y()));
            ScreenMouseEvents.allowMouseRelease(screen).register((s, click) -> !endDrag());
            ScreenEvents.remove(screen).register(s -> { if (activeScreen == s) activeScreen = null; dragKey = null; });
        });
    }

    // ------------------------------------------------------------ Zählen

    /**
     * Ist dieser Eintrag "Totem"? Das echte Totem und das Server-Totem (z.B. Herz des Meeres) aus dem
     * Pop-Counter gelten als dasselbe und werden zusammengezählt.
     */
    public static boolean isTotemEntry(String id) {
        if (id.equals("minecraft:totem_of_undying")) return true;
        String t = ModConfig.get().totemItemId;
        return t != null && !t.isBlank() && id.equals(t.trim());
    }

    /** Echtes Totem, jedes Item mit Totem-Effekt oder das eingestellte Server-Totem. */
    public static boolean isAnyTotem(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.isOf(Items.TOTEM_OF_UNDYING) || stack.contains(net.minecraft.component.DataComponentTypes.DEATH_PROTECTION)) return true;
        String t = ModConfig.get().totemItemId;
        return t != null && !t.isBlank() && Registries.ITEM.getId(stack.getItem()).toString().equals(t.trim());
    }

    /** Raketen-Eintrag (egal welche Flugdauer)? */
    private static boolean isRocketEntry(String id) { return id.startsWith("minecraft:firework_rocket"); }

    public static boolean matches(String id, ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (isTotemEntry(id)) return isAnyTotem(stack);
        // alle Raketen zusammen, egal welche Flugdauer
        if (ModConfig.get().invseeMergeRockets && isRocketEntry(id)) return stack.isOf(Items.FIREWORK_ROCKET);
        return dev.pvputils.util.ItemKeys.matches(id, stack);
    }

    public static ItemStack iconFor(String id) { return dev.pvputils.util.ItemKeys.stackFor(id); }

    public static List<Line> count(HandledScreen<?> screen, ModConfig c) {
        List<ItemStack> stacks = new ArrayList<>();
        for (Slot slot : screen.getScreenHandler().slots) {
            if (slot.inventory instanceof PlayerInventory) continue; // eigenes Inventar nicht mitzählen
            ItemStack s = slot.getStack();
            if (!s.isEmpty()) stacks.add(s);
        }
        List<Line> lines = new ArrayList<>();
        boolean totemDone = false, rocketDone = false;
        for (String id : c.invseeItems) {
            int n = 0;
            if (isTotemEntry(id)) {
                if (totemDone) continue; // Totem und Server-Totem nur einmal (zusammen) anzeigen
                totemDone = true;
            }
            boolean mergedRocket = c.invseeMergeRockets && isRocketEntry(id);
            if (mergedRocket) {
                if (rocketDone) continue; // alle Raketen-Sorten in einer Zeile
                rocketDone = true;
            }
            for (ItemStack s : stacks) if (matches(id, s)) n += s.getCount();
            if (n == 0 && c.invseeHideZero) continue;
            ItemStack icon = isTotemEntry(id) ? new ItemStack(Items.TOTEM_OF_UNDYING) : mergedRocket ? new ItemStack(Items.FIREWORK_ROCKET) : iconFor(id);
            Text name = mergedRocket ? Text.literal("Raketen") : dev.pvputils.util.ItemKeys.name(icon);
            lines.add(new Line(id, icon, name, n));
        }
        return lines;
    }

    private static int blastPieces(HandledScreen<?> screen) {
        int n = 0;
        for (Slot slot : screen.getScreenHandler().slots) {
            if (slot.inventory instanceof PlayerInventory) continue;
            ItemStack s = slot.getStack();
            if (s.contains(DataComponentTypes.EQUIPPABLE) && BlastArmor.blastLevel(s) > 0) n++;
        }
        return n;
    }

    // ------------------------------------------------------------ Zeichnen

    public static final String[] STACK_MODES = {"Nur Anzahl", "Stacks", "Beides", "Kurz"};

    /** Anzahl als Text, je nach Einstellung mit Stacks (z.B. 110 Raketen = "1 Stack + 46"). */
    public static String countText(Line l, ModConfig c) {
        String[] p = countParts(l, c);
        return p[0] + p[1];
    }

    /** {Haupttext, Zusatz in grau} */
    private static String[] countParts(Line l, ModConfig c) {
        int n = l.count(), max = l.icon().getMaxCount();
        if (c.invseeStackMode == 0 || max <= 1 || n < max) return new String[]{"×" + n, ""};
        int st = n / max, rest = n % max;
        String stacks = st + (st == 1 ? " Stack" : " Stacks") + (rest > 0 ? " + " + rest : "");
        // in Stack-Größen aufgeteilt: 110 = "64 + 46", 145 = "2×64 + 17"
        String shortS = (st == 1 ? String.valueOf(max) : st + "×" + max) + (rest > 0 ? " + " + rest : "");
        return switch (c.invseeStackMode) {
            case 1 -> new String[]{stacks, ""};
            case 3 -> new String[]{shortS, ""};
            default -> new String[]{"×" + n, " · " + shortS};
        };
    }

    private static int listWidth(TextRenderer tr, List<Line> lines, ModConfig c) {
        int w = Math.max(90, tr.getWidth(activeName == null ? "" : activeName) + 30);
        for (Line l : lines) {
            int lw = 26 + tr.getWidth(countText(l, c)) + 18;
            if (c.invseeItemNames) lw += tr.getWidth(l.name()) + 10;
            w = Math.max(w, lw);
        }
        return w;
    }

    private static int[] listPos(HandledScreen<?> screen, int w) {
        ModConfig c = ModConfig.get();
        HandledScreenAccessor a = (HandledScreenAccessor) screen;
        int x = c.invseeListX >= 0 ? c.invseeListX : a.pvputils$getX() - w - 8;
        int y = c.invseeListY >= 0 ? c.invseeListY : a.pvputils$getY() + 20;
        x = Math.max(0, Math.min(screen.width - w, x));
        y = Math.max(0, Math.min(screen.height - 20, y));
        return new int[]{x, y};
    }

    private static int sepWidth(TextRenderer tr, Line l, ModConfig c) {
        return 26 + tr.getWidth(countText(l, c)) + 14 + (c.invseeItemNames ? tr.getWidth(l.name()) + 8 : 0);
    }

    private static int[] sepPos(HandledScreen<?> screen, Line l, int index, int w) {
        int[] p = ModConfig.get().invseeSeparatePos.get(l.id());
        HandledScreenAccessor a = (HandledScreenAccessor) screen;
        int x = p != null ? p[0] : a.pvputils$getX() - w - 8;
        int y = p != null ? p[1] : a.pvputils$getY() + 20 + index * 24;
        x = Math.max(0, Math.min(screen.width - w, x));
        y = Math.max(0, Math.min(screen.height - 20, y));
        return new int[]{x, y};
    }

    private static void render(Screen s, DrawContext ctx, int mx, int my) {
        if (s != activeScreen || !(s instanceof HandledScreen<?> screen)) return;
        ModConfig c = ModConfig.get();
        if (!c.invseeSummary) return;
        TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        List<Line> lines = count(screen, c);
        // Nichts von den gewählten Items da (und keine Blast-Rüstung): Übersicht ganz weglassen
        if (lines.isEmpty() && (!c.invseeShowBlast || blastPieces(screen) == 0)) return;
        int bg = Ui.withAlpha(0x131418, Math.round(c.invseeBackground * 2.55f));
        int border = Ui.withAlpha(0x34373E, Math.max(60, Math.round(c.invseeBackground * 2.55f)));

        if (!c.invseeSeparate) {
            int w = listWidth(tr, lines, c);
            int blast = c.invseeShowBlast ? blastPieces(screen) : 0;
            int h = 20 + lines.size() * ROW_H + 4 + (c.invseeShowBlast ? 14 : 0);
            int[] p = listPos(screen, w);
            drawList(ctx, tr, p[0], p[1], w, h, lines, blast, bg, border, c);
        } else {
            for (int i = 0; i < lines.size(); i++) {
                Line l = lines.get(i);
                int w = sepWidth(tr, l, c);
                int[] p = sepPos(screen, l, i, w);
                Ui.box(ctx, p[0], p[1], w, 20, bg, border);
                drawLine(ctx, tr, p[0] + 3, p[1] + 2, w - 6, l, c);
            }
        }
    }

    public static void drawList(DrawContext ctx, TextRenderer tr, int x, int y, int w, int h, List<Line> lines, int blast, int bg, int border, ModConfig c) {
        Ui.box(ctx, x, y, w, h, bg, border);
        ctx.drawText(tr, activeName == null ? "Vorschau" : activeName, x + 6, y + 6, Ui.TEXT, false);
        // Griff zum Ziehen
        for (int i = 0; i < 3; i++) for (int j = 0; j < 2; j++) ctx.fill(x + w - 12 + j * 3, y + 6 + i * 3, x + w - 11 + j * 3, y + 7 + i * 3, Ui.MUTED);
        ctx.fill(x + 1, y + 18, x + w - 1, y + 19, Ui.accent());
        int yy = y + 21;
        for (Line l : lines) {
            drawLine(ctx, tr, x + 4, yy, w - 8, l, c);
            yy += ROW_H;
        }
        if (c.invseeShowBlast) {
            ctx.drawText(tr, "Blast-Rüstung: " + blast, x + 6, yy + 3, blast > 0 ? Ui.RED : Ui.MUTED, false);
        }
    }

    private static void drawLine(DrawContext ctx, TextRenderer tr, int x, int y, int w, Line l, ModConfig c) {
        ctx.drawItem(l.icon(), x, y);
        String[] parts = countParts(l, c);
        String n = parts[0] + parts[1];
        if (c.invseeItemNames) {
            int col = l.count() > 0 ? 0xFF86EFAC : Ui.MUTED;
            int max = w - 22 - tr.getWidth(n) - 12;
            String name = l.name().getString();
            if (tr.getWidth(name) > max) {
                while (name.length() > 1 && tr.getWidth(name + "…") > max) name = name.substring(0, name.length() - 1);
                name += "…";
            }
            ctx.drawText(tr, name, x + 22, y + 5, col, false);
        }
        int nx = x + w - tr.getWidth(n) - 5;
        ctx.drawText(tr, parts[0], nx, y + 5, l.count() > 0 ? Ui.GOLD : Ui.MUTED, false);
        if (!parts[1].isEmpty()) ctx.drawText(tr, parts[1], nx + tr.getWidth(parts[0]), y + 5, 0xFFB8BCC6, false);
    }

    // ------------------------------------------------------------ Ziehen

    private static boolean startDrag(Screen s, double mx, double my, int button) {
        if (s != activeScreen || button != 0 || !(s instanceof HandledScreen<?> screen)) return false;
        ModConfig c = ModConfig.get();
        if (!c.invseeSummary) return false;
        TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        List<Line> lines = count(screen, c);
        if (!c.invseeSeparate) {
            int w = listWidth(tr, lines, c);
            int[] p = listPos(screen, w);
            int h = 20 + lines.size() * ROW_H + 4 + (c.invseeShowBlast ? 14 : 0);
            if (Ui.in(mx, my, p[0], p[1], w, h)) {
                dragKey = "list"; dragOffX = mx - p[0]; dragOffY = my - p[1];
                return true;
            }
        } else {
            for (int i = 0; i < lines.size(); i++) {
                Line l = lines.get(i);
                int w = sepWidth(tr, l, c);
                int[] p = sepPos(screen, l, i, w);
                if (Ui.in(mx, my, p[0], p[1], w, 20)) {
                    dragKey = l.id(); dragOffX = mx - p[0]; dragOffY = my - p[1];
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean drag(Screen s, double mx, double my) {
        if (dragKey == null || s != activeScreen) return false;
        ModConfig c = ModConfig.get();
        int x = (int) Math.round(mx - dragOffX), y = (int) Math.round(my - dragOffY);
        if (dragKey.equals("list")) { c.invseeListX = Math.max(0, x); c.invseeListY = Math.max(0, y); }
        else c.invseeSeparatePos.put(dragKey, new int[]{Math.max(0, x), Math.max(0, y)});
        return true;
    }

    private static boolean endDrag() {
        if (dragKey == null) return false;
        dragKey = null;
        ModConfig.save();
        return true;
    }

    public static void resetPositions() {
        ModConfig c = ModConfig.get();
        c.invseeListX = -1; c.invseeListY = -1;
        c.invseeSeparatePos.clear();
        ModConfig.save();
    }
}
