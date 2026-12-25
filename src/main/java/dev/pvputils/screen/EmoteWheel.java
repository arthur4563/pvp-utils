package dev.pvputils.screen;

import dev.pvputils.PvpUtilsClient;
import dev.pvputils.config.ModConfig;
import dev.pvputils.cos.CosRender;
import dev.pvputils.emote.Emotes;
import dev.pvputils.ui.Ui;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;

import java.util.List;

/** Emote-Rad: Taste halten, Maus in eine Richtung, loslassen. Kurz antippen lässt es offen, dann per Klick. */
public class EmoteWheel extends Screen {
    private static final int N = 8;
    private static int page;
    private final long opened = System.currentTimeMillis();
    private boolean held = true;
    private int hover = -1, r, tw, th;
    private String hint = "";
    public EmoteWheel() { super(Text.literal("Emotes")); }

    @Override protected void init() { r = Math.min(112, height / 2 - 34); tw = Math.max(40, Math.min(62, r * 6 / 10)); th = tw + 8; }
    private int pages() { return Math.max(1, (Emotes.wheel().size() + N - 1) / N); }
    private int[] slot(int i) { double a = i * Math.PI / 4 - Math.PI / 2; return new int[]{width / 2 + (int) Math.round(Math.cos(a) * r * 1.12) - tw / 2, height / 2 + (int) Math.round(Math.sin(a) * r) - th / 2}; }

    @Override public void renderBackground(DrawContext ctx, int mx, int my, float delta) { ctx.fill(0, 0, width, height, 0x50000000); }
    @Override public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta); boolean smooth = Ui.smoothActive; Ui.smoothActive = ModConfig.get().smoothFont;
        try {
            List<Emotes.Emote> l = Emotes.wheel(); page = Math.floorMod(page, pages()); double dx = mx - width / 2., dy = my - height / 2.;
            hover = Math.hypot(dx, dy) < r * .34 ? -1 : Math.floorMod((int) Math.round((Math.atan2(dy, dx) + Math.PI / 2) / (Math.PI / 4)), N); if (hover >= 0 && page * N + hover >= l.size()) hover = -1;
            for (int i = 0; i < N; i++) {
                int[] p = slot(i); int k = page * N + i; boolean on = i == hover;
                Ui.box(ctx, p[0], p[1], tw, th, on ? 0xE0322A4E : 0xC81A1826, on ? Ui.accent() : 0x40FFFFFF, 9); if (k >= l.size()) continue;
                Emotes.Emote e = l.get(k); CosRender.figure(ctx, e, p[0] + 2, p[1] + 2, tw - 4, th - 14, 24, on, null);
                String n = Setting.fit(e.name(), tw - 6); ctx.drawText(textRenderer, n, p[0] + (tw - textRenderer.getWidth(n)) / 2, p[1] + th - 11, on ? 0xFFFFFFFF : 0xFFC9C5DA, false);
            }
            String a = hover >= 0 ? l.get(page * N + hover).name() : hint.isEmpty() ? "Emotes" : hint, b = pages() > 1 ? "Mausrad: Seite " + (page + 1) + "/" + pages() : "", c = "Mitte klicken: alle";
            int cw = Math.max(textRenderer.getWidth(a), Math.max(textRenderer.getWidth(b), textRenderer.getWidth(c))) + 14, cx = width / 2, cy = height / 2; if (cw < r * 1.5) Ui.box(ctx, cx - cw / 2, cy - 19, cw, 38, 0xC81A1826, 0x40FFFFFF, 9);
            ctx.drawText(textRenderer, a, cx - textRenderer.getWidth(a) / 2, cy - 14, 0xFFFFFFFF, false); ctx.drawText(textRenderer, b, cx - textRenderer.getWidth(b) / 2, cy - 2, 0xFFA8A3BE, false); ctx.drawText(textRenderer, c, cx - textRenderer.getWidth(c) / 2, cy + 9, 0xFFA8A3BE, false);
        } finally { Ui.smoothActive = smooth; }
        if (held) { var k = KeyBindingHelper.getBoundKeyOf(PvpUtilsClient.emoteKey); boolean down = k.getCategory() == InputUtil.Type.KEYSYM && k.getCode() > 0 && InputUtil.isKeyPressed(client.getWindow(), k.getCode());
            if (!down) { held = false; if (hover >= 0) choose(); else if (System.currentTimeMillis() - opened > 350) close(); } }
    }
    private void choose() { List<Emotes.Emote> l = Emotes.wheel(); int k = page * N + hover; if (hover < 0 || k >= l.size()) return; String h = Emotes.play(client, l.get(k)); if (h != null) { hint = h; if (client.player != null) client.player.sendMessage(Text.literal(h), true); } close(); }
    @Override public boolean mouseClicked(Click c, boolean d) { if (hover >= 0) choose(); else if (Math.hypot(c.x() - width / 2., c.y() - height / 2.) < r * .34) client.setScreen(new EmoteScreen(null)); else close(); return true; }
    @Override public boolean mouseScrolled(double mx, double my, double h, double v) { page = Math.floorMod(page - (int) Math.signum(v), pages()); return true; }
    @Override public boolean keyPressed(KeyInput in) { if (!held && PvpUtilsClient.emoteKey.matchesKey(in)) { close(); return true; } int k = in.key() - 49; if (k >= 0 && k < N) { hover = k; choose(); return true; } return super.keyPressed(in); }
    @Override public boolean shouldPause() { return false; }
    /** Für Tests: Mitte von Feld i */
    public int[] testSlot(int i) { int[] p = slot(i); return new int[]{p[0] + tw / 2, p[1] + th / 2}; }
    public void testOpen() { held = false; }
}
