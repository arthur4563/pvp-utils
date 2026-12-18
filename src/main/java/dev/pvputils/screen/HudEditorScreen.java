package dev.pvputils.screen;

import dev.pvputils.config.ModConfig;
import dev.pvputils.hud.PvpHud;
import dev.pvputils.totem.TotemPopTracker;
import dev.pvputils.ui.Ui;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.List;
import java.util.UUID;

/** HUD-Editor: Pop-Liste und Effekt-Liste mit der Maus verschieben. */
public class HudEditorScreen extends Screen {
    private final Screen parent;
    private boolean dragging;
    /** 0 = Pop-Liste, 1 = Gegner-Effekte, 2 = E-Gaps */
    private int target;
    private final List<dev.pvputils.effects.EnemyEffects.Row> effDemo = dev.pvputils.effects.EnemyEffects.demo();
    private double offX, offY;
    private final List<TotemPopTracker.Entry> demo;

    public HudEditorScreen(Screen parent) {
        super(Text.literal("HUD-Editor"));
        this.parent = parent;
        TotemPopTracker.Entry a = new TotemPopTracker.Entry(UUID.randomUUID(), "Steve123"); a.pops = 3;
        TotemPopTracker.Entry b = new TotemPopTracker.Entry(UUID.randomUUID(), "xXAlexXx"); b.pops = 5;
        TotemPopTracker.Entry c = new TotemPopTracker.Entry(UUID.randomUUID(), "Du"); c.pops = 1;
        demo = List.of(a, b, c);
    }

    private int listW() { return PvpHud.popListWidth(textRenderer, demo); }
    private int listH() { return PvpHud.popListHeight(Math.min(demo.size(), Math.max(1, ModConfig.get().totemHudMax))); }
    private int effW() { return dev.pvputils.effects.EnemyEffects.width(textRenderer, effDemo); }
    private int effH() { return dev.pvputils.effects.EnemyEffects.height(effDemo.size()); }
    private int effX() { return dev.pvputils.effects.EnemyEffects.x(width, effW()); }
    private final List<dev.pvputils.egap.EGapTracker.Entry> egDemo = dev.pvputils.egap.EGapTracker.demo();
    private int egW() { return dev.pvputils.egap.EGapTracker.width(textRenderer, egDemo); }
    private int egH() { return dev.pvputils.egap.EGapTracker.height(egDemo.size()); }
    private int egX() { return dev.pvputils.egap.EGapTracker.x(width, egW()); }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        // Spiel bleibt sichtbar, nur leichtes Raster
        for (int x = 0; x < width; x += 20) ctx.fill(x, 0, x + 1, height, 0x22FFFFFF);
        for (int y = 0; y < height; y += 20) ctx.fill(0, y, width, y + 1, 0x22FFFFFF);
        ctx.fill(width / 2, 0, width / 2 + 1, height, 0x663B82F6);
        ctx.fill(0, height / 2, width, height / 2 + 1, 0x663B82F6);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        ModConfig c = ModConfig.get();
        int x = c.totemHudX, y = c.totemHudY;
        PvpHud.drawPopList(ctx, textRenderer, x, y, demo, c);
        ctx.drawStrokedRectangle(x - 2, y - 2, listW() + 4, listH() + 4, Ui.accent());
        String pos = "X " + x + " · Y " + y;
        ctx.drawText(textRenderer, pos, x, y + listH() + 5, Ui.accent(), true);
        if (c.effEnabled && c.effHud) {
            int ex = effX(), ey = c.effHudY;
            dev.pvputils.effects.EnemyEffects.draw(ctx, textRenderer, ex, ey, effDemo, c);
            ctx.drawStrokedRectangle(ex - 2, ey - 2, effW() + 4, effH() + 4, Ui.accent());
            String p2 = c.effHudX < 0 ? "rechts · Y " + ey : "X " + ex + " · Y " + ey;
            ctx.drawText(textRenderer, p2, ex, ey + effH() + 5, Ui.accent(), true);
        }
        if (c.egapEnabled && c.egapHud) {
            int gx = egX(), gy = dev.pvputils.egap.EGapTracker.y();
            dev.pvputils.egap.EGapTracker.draw(ctx, textRenderer, gx, gy, egDemo, c);
            ctx.drawStrokedRectangle(gx - 2, gy - 2, egW() + 4, egH() + 4, Ui.accent());
            String p3 = c.egapHudX < 0 ? "rechts · Y " + gy : "X " + gx + " · Y " + gy;
            ctx.drawText(textRenderer, p3, gx, gy + egH() + 5, Ui.accent(), true);
        }

        // Werkzeugleiste
        String title = "HUD-Editor";
        int bw = 50, rw = 80, total = textRenderer.getWidth(title) + 16 + rw + 6 + bw + 16;
        int tx = (width - total) / 2, ty = height - 34;
        Ui.box(ctx, tx, ty, total, 26, 0xF0131418, Ui.BORDER);
        ctx.drawText(textRenderer, title, tx + 8, ty + 9, Ui.TEXT, false);
        int rx = tx + 8 + textRenderer.getWidth(title) + 8;
        Ui.button(ctx, textRenderer, rx, ty + 4, rw, 18, "Zurücksetzen", Ui.in(mx, my, rx, ty + 4, rw, 18), false);
        int dx = rx + rw + 6;
        Ui.button(ctx, textRenderer, dx, ty + 4, bw, 18, "Fertig", Ui.in(mx, my, dx, ty + 4, bw, 18), true);
        ctx.drawCenteredTextWithShadow(textRenderer, "Listen mit der Maus ziehen", width / 2, ty - 12, 0xFFD4D4D8);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        ModConfig c = ModConfig.get();
        String title = "HUD-Editor";
        int bw = 50, rw = 80, total = textRenderer.getWidth(title) + 16 + rw + 6 + bw + 16;
        int tx = (width - total) / 2, ty = height - 34;
        int rx = tx + 8 + textRenderer.getWidth(title) + 8, dx = rx + rw + 6;
        if (Ui.in(mx, my, rx, ty + 4, rw, 18)) { c.totemHudX = 6; c.totemHudY = 6; c.effHudX = -1; c.effHudY = 60; c.egapHudX = -1; c.egapHudY = 130; ModConfig.save(); return true; }
        if (Ui.in(mx, my, dx, ty + 4, bw, 18)) { close(); return true; }
        if (c.egapEnabled && c.egapHud && Ui.in(mx, my, egX(), dev.pvputils.egap.EGapTracker.y(), egW(), egH())) {
            dragging = true; target = 2; offX = mx - egX(); offY = my - dev.pvputils.egap.EGapTracker.y();
            return true;
        }
        if (c.effEnabled && c.effHud && Ui.in(mx, my, effX(), c.effHudY, effW(), effH())) {
            dragging = true; target = 1; offX = mx - effX(); offY = my - c.effHudY;
            return true;
        }
        if (Ui.in(mx, my, c.totemHudX, c.totemHudY, listW(), listH())) {
            dragging = true; target = 0; offX = mx - c.totemHudX; offY = my - c.totemHudY;
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double ddx, double ddy) {
        if (!dragging) return super.mouseDragged(click, ddx, ddy);
        ModConfig c = ModConfig.get();
        int x = (int) Math.round(click.x() - offX), y = (int) Math.round(click.y() - offY);
        // am 4er-Raster und an der Mitte einrasten
        x = Math.round(x / 4f) * 4; y = Math.round(y / 4f) * 4;
        int w = target == 0 ? listW() : target == 1 ? effW() : egW();
        int h = target == 0 ? listH() : target == 1 ? effH() : egH();
        int cx = width / 2 - w / 2;
        if (Math.abs(x - cx) < 6) x = cx;
        x = Math.max(0, Math.min(width - w, x));
        y = Math.max(0, Math.min(height - h, y));
        if (target == 0) { c.totemHudX = x; c.totemHudY = y; }
        else if (target == 1) { c.effHudX = x >= width - w - 8 ? -1 : x; c.effHudY = y; }
        else { c.egapHudX = x >= width - w - 8 ? -1 : x; c.egapHudY = y; }
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (dragging) { dragging = false; ModConfig.save(); }
        return super.mouseReleased(click);
    }

    @Override
    public void close() { ModConfig.save(); client.setScreen(parent); }

    @Override
    public boolean shouldPause() { return false; }
}
