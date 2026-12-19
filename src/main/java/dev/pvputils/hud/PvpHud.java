package dev.pvputils.hud;

import dev.pvputils.config.ModConfig;
import dev.pvputils.totem.TotemPopTracker;
import dev.pvputils.ui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

import java.util.ArrayList;
import java.util.List;

public final class PvpHud {
    private PvpHud() {}

    public static void render(DrawContext ctx, RenderTickCounter tick) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options.hudHidden || mc.player == null) return;
        ModConfig c = ModConfig.get();
        // Solange Tab (Spielerliste) gedrückt ist: alles von PvP Utils ausblenden
        if (c.hideOnTab && mc.currentScreen == null && mc.options.playerListKey.isPressed()) return;
        TotemCounter.render(ctx);
        dev.pvputils.warn.TotemWarning.render(ctx);
        dev.pvputils.warn.ArmorWarning.render(ctx);
        dev.pvputils.effects.EnemyEffects.render(ctx);
        dev.pvputils.egap.EGapTracker.render(ctx);
        if (!c.totemEnabled) return;
        if (c.totemHud) {
            List<TotemPopTracker.Entry> list = TotemPopTracker.entries();
            if (!list.isEmpty()) {
                int w = Math.max(popListWidth(mc.textRenderer, list.subList(0, Math.min(list.size(), Math.max(1, c.totemHudMax)))), popStickyW);
                popStickyW = w;
                float sc = Ui.crisp(c.totemHudScale / 100f);
                Ui.scaled(ctx, c.totemHudX, c.totemHudY, sc, () -> drawPopList(ctx, mc.textRenderer, 0, 0, list, c, w));
            } else popStickyW = 0;
        }
        if (c.totemToast && TotemPopTracker.toastText != null && System.currentTimeMillis() < TotemPopTracker.toastUntilMs) {
            drawToast(ctx, mc.textRenderer, ctx.getScaledWindowWidth(), TotemPopTracker.toastText, c);
        }
    }

    public static int popListWidth(TextRenderer tr, List<TotemPopTracker.Entry> list) {
        int w = 90;
        for (TotemPopTracker.Entry e : list) w = Math.max(w, tr.getWidth(e.name) + tr.getWidth(String.valueOf(e.pops)) + 26);
        return w;
    }

    public static int popListHeight(int rows) { return 18 + rows * 11 + 3; }

    /** Breiteste Breite seit die Liste sichtbar ist (springt nicht hin und her). */
    public static int popStickyW;

    public static void drawPopList(DrawContext ctx, TextRenderer tr, int x, int y, List<TotemPopTracker.Entry> all, ModConfig c) { drawPopList(ctx, tr, x, y, all, c, 0); }

    public static void drawPopList(DrawContext ctx, TextRenderer tr, int x, int y, List<TotemPopTracker.Entry> all, ModConfig c, int minW) {
        List<TotemPopTracker.Entry> list = new ArrayList<>(all.subList(0, Math.min(all.size(), Math.max(1, c.totemHudMax))));
        int w = Math.max(popListWidth(tr, list), minW);
        int h = popListHeight(list.size());
        int bg = Ui.withAlpha(0x131418, Math.round(c.hudBackground * 2.55f));
        Ui.box(ctx, x, y, w, h, bg, Ui.withAlpha(0x25272D, Math.max(40, Math.round(c.hudBackground * 2.55f))));
        ctx.drawText(tr, "TOTEM POPS", x + 6, y + 6, Ui.accent(), c.hudTextShadow);
        int yy = y + 19;
        MinecraftClient mc = MinecraftClient.getInstance();
        for (TotemPopTracker.Entry e : list) {
            boolean self = mc.player != null && mc.player.getUuid().equals(e.id);
            ctx.drawText(tr, e.name, x + 6, yy, self ? Ui.MUTED : Ui.TEXT, c.hudTextShadow);
            String n = e.pops + (e.dead ? " †" : "");
            ctx.drawText(tr, n, x + w - tr.getWidth(n) - 6, yy, Ui.GOLD, c.hudTextShadow);
            yy += 11;
        }
    }

    public static void drawToast(DrawContext ctx, TextRenderer tr, int screenW, String text, ModConfig c) {
        int w = tr.getWidth(text) + 16;
        int x = (screenW - w) / 2, y = 6;
        int bg = Ui.withAlpha(0x131418, Math.round(c.hudBackground * 2.55f));
        Ui.box(ctx, x, y, w, 18, bg, Ui.withAlpha(0x25272D, 200));
        ctx.drawText(tr, text, x + 8, y + 5, 0xFFFFFFFF, c.hudTextShadow);
    }
}
