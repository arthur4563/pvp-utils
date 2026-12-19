package dev.pvputils.screen;

import dev.pvputils.config.ModConfig;
import dev.pvputils.effects.EnemyEffects;
import dev.pvputils.egap.EGapTracker;
import dev.pvputils.hud.PvpHud;
import dev.pvputils.totem.TotemPopTracker;
import dev.pvputils.ui.Ui;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.List;
import java.util.UUID;

/**
 * HUD-Editor: Listen mit der Maus verschieben und größer/kleiner machen.
 * Mausrad über einer Liste = Größe ändern, unten "−" / "+" für die ausgewählte Liste.
 */
public class HudEditorScreen extends Screen {
    private static final String[] NAMES = {"Pop-Liste", "Gegner-Effekte", "E-Gaps"};
    private static final int MIN = 50, MAX = 250, STEP = 10;

    private final Screen parent;
    private boolean dragging;
    /** 0 = Pop-Liste, 1 = Gegner-Effekte, 2 = E-Gaps */
    private int target;
    private int selected;
    private double offX, offY;
    private final List<TotemPopTracker.Entry> demo;
    private final List<EnemyEffects.Row> effDemo = EnemyEffects.demo();
    private final List<EGapTracker.Entry> egDemo = EGapTracker.demo();

    public HudEditorScreen(Screen parent) {
        super(Text.literal("HUD-Editor"));
        this.parent = parent;
        TotemPopTracker.Entry a = new TotemPopTracker.Entry(UUID.randomUUID(), "Steve123"); a.pops = 3;
        TotemPopTracker.Entry b = new TotemPopTracker.Entry(UUID.randomUUID(), "xXAlexXx"); b.pops = 5;
        TotemPopTracker.Entry c = new TotemPopTracker.Entry(UUID.randomUUID(), "Du"); c.pops = 1;
        demo = List.of(a, b, c);
    }

    private ModConfig c() { return ModConfig.get(); }

    // ------------------------------------------------------------ Elemente

    private boolean enabled(int i) {
        ModConfig c = c();
        return switch (i) {
            case 0 -> c.totemEnabled && c.totemHud;
            case 1 -> c.effEnabled && c.effHud;
            default -> c.egapEnabled && c.egapHud;
        };
    }

    private int scalePct(int i) {
        return switch (i) { case 0 -> c().totemHudScale; case 1 -> c().effHudScale; default -> c().egapHudScale; };
    }

    private void setScalePct(int i, int v) {
        v = Math.max(MIN, Math.min(MAX, v));
        switch (i) { case 0 -> c().totemHudScale = v; case 1 -> c().effHudScale = v; default -> c().egapHudScale = v; }
    }

    private float scale(int i) { return Ui.crisp(scalePct(i) / 100f); }

    /** Größe ohne Skalierung. */
    private int rawW(int i) {
        return switch (i) {
            case 0 -> PvpHud.popListWidth(textRenderer, demo);
            case 1 -> EnemyEffects.width(textRenderer, effDemo);
            default -> EGapTracker.width(textRenderer, egDemo);
        };
    }

    private int rawH(int i) {
        return switch (i) {
            case 0 -> PvpHud.popListHeight(Math.min(demo.size(), Math.max(1, c().totemHudMax)));
            case 1 -> EnemyEffects.height(effDemo.size());
            default -> EGapTracker.height(egDemo.size());
        };
    }

    /** Größe auf dem Bildschirm. */
    private int w(int i) { return Math.round(rawW(i) * scale(i)); }
    private int h(int i) { return Math.round(rawH(i) * scale(i)); }

    private int x(int i) {
        return switch (i) {
            case 0 -> c().totemHudX;
            case 1 -> EnemyEffects.x(width, w(1));
            default -> EGapTracker.x(width, w(2));
        };
    }

    private int y(int i) {
        return switch (i) { case 0 -> c().totemHudY; case 1 -> c().effHudY; default -> EGapTracker.y(); };
    }

    private void drawElement(DrawContext ctx, int i) {
        ModConfig c = c();
        Ui.scaled(ctx, x(i), y(i), scale(i), () -> {
            switch (i) {
                case 0 -> PvpHud.drawPopList(ctx, textRenderer, 0, 0, demo, c);
                case 1 -> EnemyEffects.draw(ctx, textRenderer, 0, 0, effDemo, c);
                default -> EGapTracker.draw(ctx, textRenderer, 0, 0, egDemo, c);
            }
        });
    }

    /** Oberstes Element unter der Maus, -1 = keins. */
    private int hit(double mx, double my) {
        for (int i = 2; i >= 0; i--) if (enabled(i) && Ui.in(mx, my, x(i), y(i), w(i), h(i))) return i;
        return -1;
    }

    // ------------------------------------------------------------ Werkzeugleiste

    /** Positionen der Leiste: [x, y, breite, minusX, plusX, resetX, fertigX] */
    private int[] bar() {
        boolean small = width < 440;
        int titleW = small ? -10 : textRenderer.getWidth("HUD-Editor");
        int nameW = small ? 70 : 100, sb = 18, pctW = 36, rw = small ? 50 : 80, bw = small ? 40 : 50;
        int total = 8 + titleW + 10 + nameW + 4 + sb + 2 + pctW + 2 + sb + 10 + rw + 6 + bw + 8;
        int tx = (width - total) / 2, ty = height - 34;
        int nx = tx + 8 + titleW + 10;
        int minus = nx + nameW + 4;
        int plus = minus + sb + 2 + pctW + 2;
        int reset = plus + sb + 10;
        int done = reset + rw + 6;
        return new int[]{tx, ty, total, minus, plus, reset, done, nx, pctW, rw, bw};
    }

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
        int hover = hit(mx, my);
        for (int i = 0; i < 3; i++) {
            if (!enabled(i)) continue;
            drawElement(ctx, i);
            int x = x(i), y = y(i);
            boolean sel = i == selected;
            int col = sel ? Ui.accent() : (i == hover ? Ui.withAlpha(Ui.accent() & 0xFFFFFF, 200) : Ui.withAlpha(Ui.accent() & 0xFFFFFF, 110));
            ctx.drawStrokedRectangle(x - 2, y - 2, w(i) + 4, h(i) + 4, col);
            if (sel) {
                // Ecken als "Griffe"
                ctx.fill(x - 3, y - 3, x + 1, y + 1, 0xFFFFFFFF);
                ctx.fill(x + w(i) - 1, y - 3, x + w(i) + 3, y + 1, 0xFFFFFFFF);
                ctx.fill(x - 3, y + h(i) - 1, x + 1, y + h(i) + 3, 0xFFFFFFFF);
                ctx.fill(x + w(i) - 1, y + h(i) - 1, x + w(i) + 3, y + h(i) + 3, 0xFFFFFFFF);
            }
            String pos = (i > 0 && (i == 1 ? c().effHudX : c().egapHudX) < 0 ? "rechts" : "X " + x) + " · Y " + y + " · " + scalePct(i) + " %";
            int ly = y + h(i) + 5;
            if (ly + 9 > height - 50) ly = y - 13;
            int lx = Math.min(x, width - textRenderer.getWidth(pos) - 3);
            ctx.drawText(textRenderer, pos, Math.max(2, lx), ly, col, true);
        }

        // Werkzeugleiste
        int[] b = bar();
        int ty = b[1];
        Ui.box(ctx, b[0], ty, b[2], 26, 0xF0131418, Ui.BORDER);
        if (width >= 440) ctx.drawText(textRenderer, "HUD-Editor", b[0] + 8, ty + 9, Ui.TEXT, false);
        ctx.drawText(textRenderer, Setting.fit(NAMES[selected], width >= 440 ? 96 : 66), b[7], ty + 9, Ui.accent(), false);
        Ui.button(ctx, textRenderer, b[3], ty + 4, 18, 18, "−", Ui.in(mx, my, b[3], ty + 4, 18, 18), false);
        String pct = scalePct(selected) + " %";
        ctx.drawText(textRenderer, pct, b[3] + 20 + (b[8] - textRenderer.getWidth(pct)) / 2, ty + 9, Ui.TEXT, false);
        Ui.button(ctx, textRenderer, b[4], ty + 4, 18, 18, "+", Ui.in(mx, my, b[4], ty + 4, 18, 18), false);
        Ui.button(ctx, textRenderer, b[5], ty + 4, b[9], 18, width >= 440 ? "Zurücksetzen" : "Reset", Ui.in(mx, my, b[5], ty + 4, b[9], 18), false);
        Ui.button(ctx, textRenderer, b[6], ty + 4, b[10], 18, "Fertig", Ui.in(mx, my, b[6], ty + 4, b[10], 18), true);
        ctx.drawCenteredTextWithShadow(textRenderer, width >= 440 ? "Ziehen = verschieben · Mausrad = größer/kleiner · Klick = auswählen" : "Ziehen · Mausrad = Größe", width / 2, ty - 12, 0xFFD4D4D8);
    }

    // ------------------------------------------------------------ Eingabe

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        ModConfig c = c();
        int[] b = bar();
        int ty = b[1];
        if (Ui.in(mx, my, b[3], ty + 4, 18, 18)) { setScalePct(selected, scalePct(selected) - STEP); ModConfig.save(); return true; }
        if (Ui.in(mx, my, b[4], ty + 4, 18, 18)) { setScalePct(selected, scalePct(selected) + STEP); ModConfig.save(); return true; }
        if (Ui.in(mx, my, b[5], ty + 4, b[9], 18)) {
            c.totemHudX = 6; c.totemHudY = 6; c.effHudX = -1; c.effHudY = 60; c.egapHudX = -1; c.egapHudY = 130;
            c.totemHudScale = 100; c.effHudScale = 100; c.egapHudScale = 100;
            ModConfig.save();
            return true;
        }
        if (Ui.in(mx, my, b[6], ty + 4, b[10], 18)) { close(); return true; }
        int i = hit(mx, my);
        if (i >= 0) {
            selected = i; target = i; dragging = true;
            offX = mx - x(i); offY = my - y(i);
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        int i = hit(mx, my);
        if (i < 0) i = selected;
        if (v == 0) return false;
        selected = i;
        // Größe ändern, die linke obere Ecke bleibt stehen
        setScalePct(i, scalePct(i) + (v > 0 ? STEP : -STEP));
        ModConfig.save();
        return true;
    }

    @Override
    public boolean mouseDragged(Click click, double ddx, double ddy) {
        if (!dragging) return super.mouseDragged(click, ddx, ddy);
        ModConfig c = c();
        int x = (int) Math.round(click.x() - offX), y = (int) Math.round(click.y() - offY);
        // am 4er-Raster und an der Mitte einrasten
        x = Math.round(x / 4f) * 4; y = Math.round(y / 4f) * 4;
        int w = w(target), h = h(target);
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

    /** Für den automatischen Test. */
    public void testScroll(int element, int clicks) {
        double mx = x(element) + 5, my = y(element) + 5;
        for (int k = 0; k < Math.abs(clicks); k++) mouseScrolled(mx, my, 0, Math.signum(clicks));
    }

    @Override
    public void close() { ModConfig.save(); client.setScreen(parent); }

    @Override
    public boolean shouldPause() { return false; }
}
