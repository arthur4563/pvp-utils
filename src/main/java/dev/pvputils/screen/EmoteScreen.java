package dev.pvputils.screen;

import dev.pvputils.config.ModConfig;
import dev.pvputils.cos.CosRender;
import dev.pvputils.emote.Emotes;
import dev.pvputils.ui.Ui;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Style;
import net.minecraft.text.Text;

import java.util.List;
import java.util.Locale;

/** Alle Emotes mit Vorschau: Klick spielt ab, der Stern legt es ins Rad. */
public class EmoteScreen extends Screen {
    private static final int HEAD = 34, FOOT = 18, GAP = 6, MAX = 16;
    private static String group = "Alle";
    private final Screen parent;
    private int wx, wy, ww, wh, cols, cw, ch, gridY;
    private double scroll; private String search = "", hint = ""; private long hintUntil;
    public EmoteScreen(Screen parent) { super(Text.literal("Emotes")); this.parent = parent; }
    private static ModConfig c() { return ModConfig.get(); }
    private int tw(String s) { return textRenderer.getWidth(s); }

    @Override protected void init() { ww = Math.min(width - 12, 700); wh = Math.min(height - 12, 440); wx = (width - ww) / 2; wy = (height - wh) / 2; cols = Math.max(3, (ww - 20) / 82); cw = (ww - 20 - (cols - 1) * GAP) / cols; ch = Math.min(106, cw + 14); gridY = wy + HEAD + 24; }
    private List<Emotes.Emote> list() { String q = search.toLowerCase(Locale.ROOT); return Emotes.ALL.values().stream().filter(e -> (group.equals("Alle") || e.group().equals(group)) && e.name().toLowerCase(Locale.ROOT).contains(q)).toList(); }

    @Override public void renderBackground(DrawContext ctx, int mx, int my, float delta) { if (client.world == null) { super.renderBackground(ctx, mx, my, delta); return; } if (Math.floorMod(c().menuStyle, 3) > 0) applyBlur(ctx); ctx.fill(0, 0, width, height, 0x40000000); }
    private void style(Runnable r) {
        int st = Math.floorMod(c().menuStyle, 3); boolean light = st == 1; Ui.smoothActive = c().smoothFont; Ui.light = light; Ui.accentOverride = st == 2 ? c().darkGlassColor & 0xFFFFFF : ModConfig.LILA; Ui.TEXT = light ? 0xFF1C1B22 : Ui.TEXT_DEFAULT; Ui.MUTED = light ? 0xFF5F6070 : 0xFFB9B4CC;
        try { r.run(); } finally { Ui.smoothActive = false; Ui.light = false; Ui.accentOverride = 0; Ui.TEXT = Ui.TEXT_DEFAULT; Ui.MUTED = Ui.MUTED_DEFAULT; }
    }
    @Override public void render(DrawContext ctx, int mx, int my, float delta) { super.render(ctx, mx, my, delta); style(() -> draw(ctx, mx, my)); }

    private void draw(DrawContext ctx, int mx, int my) {
        Ui.shadow(ctx, wx, wy, ww, wh, 12, 10, 0x60); Ui.box(ctx, wx, wy, ww, wh, Ui.light ? 0xD8F4F3F9 : 0xDC181622, Ui.light ? 0x99FFFFFF : 0x33A78BFA, 12);
        ctx.drawText(textRenderer, c().smoothFont ? Text.literal("Emotes").setStyle(Style.EMPTY.withFont(Ui.bigFont())) : Text.literal("Emotes"), wx + 12, wy + 12, Ui.TEXT, false);
        int dx = doneX(); Ui.button(ctx, textRenderer, dx, wy + 8, wx + ww - 10 - dx, 17, "Fertig", Ui.in(mx, my, dx, wy + 8, 100, 17), true);
        int sx = dx - 122; Ui.box(ctx, sx, wy + 8, 116, 17, Ui.inputBg(), Ui.inputBorder(), 8); ctx.drawText(textRenderer, Setting.fit(search.isEmpty() ? "Suchen …" : search + ((System.currentTimeMillis() / 500) % 2 == 0 ? "_" : ""), 104), sx + 7, wy + 13, search.isEmpty() ? Ui.MUTED : Ui.TEXT, false);
        int x = wx + 10; for (String g : Emotes.GROUPS) { int w = tw(g) + 14; boolean on = g.equals(group); if (on) Ui.roundHi(ctx, x, wy + HEAD + 2, w, 17, 8, Ui.accent()); else Ui.box(ctx, x, wy + HEAD + 2, w, 17, Ui.fieldBg(Ui.in(mx, my, x, wy + HEAD + 2, w, 17)), Ui.fieldBorder(), 8); ctx.drawText(textRenderer, g, x + 7, wy + HEAD + 7, on ? Ui.textOn(Ui.accent()) : Ui.TEXT, false); x += w + 5; }
        List<Emotes.Emote> l = list(); int bottom = wy + wh - FOOT, rows = (l.size() + cols - 1) / cols; scroll = Math.max(0, Math.min(Math.max(0, rows * (ch + GAP) - GAP - (bottom - gridY)), scroll));
        ctx.enableScissor(wx + 9, gridY, wx + ww - 9, bottom); var clip = new ScreenRect(wx + 9, gridY, ww - 18, Math.max(0, bottom - gridY));
        for (int i = 0; i < l.size(); i++) {
            int px = wx + 10 + i % cols * (cw + GAP), py = gridY + i / cols * (ch + GAP) - (int) scroll; if (py + ch <= gridY || py >= bottom) continue;
            Emotes.Emote e = l.get(i); boolean hov = my >= gridY && my < bottom && Ui.in(mx, my, px, py, cw, ch), star = c().emoteWheel.contains(e.key());
            Ui.box(ctx, px, py, cw, ch, 0xFF1C1A27, hov ? Ui.accent() : Ui.fieldBorder(), 9); ctx.fillGradient(px + 2, py + 3, px + cw - 2, py + ch * 2 / 3, 0x1CFFFFFF, 0x00FFFFFF);
            CosRender.figure(ctx, e, px + 2, py + 3, cw - 4, ch - 20, 24, hov, clip);
            Ui.roundHi(ctx, px + 1, py + ch - 16, cw - 2, 15, 8, 0xC0100E18, 4 | 8); String n = Setting.fit(e.name(), cw - 8); ctx.drawText(textRenderer, n, px + (cw - tw(n)) / 2, py + ch - 12, 0xFFEDEBF5, false);
            star(ctx, px + cw - 13, py + 4, star ? 0xFFFFC83C : hov ? 0xB0FFFFFF : 0x40FFFFFF);
        }
        ctx.disableScissor(); boolean h = System.currentTimeMillis() < hintUntil;
        String f = h ? hint : "Klick = abspielen, Stern = ins Rad (" + Emotes.wheel().size() + "/" + MAX + "). Rad öffnen: Taste " + dev.pvputils.PvpUtilsClient.emoteKey.getBoundKeyLocalizedText().getString() + " halten."; ctx.drawText(textRenderer, Setting.fit(f, ww - 24), wx + 12, wy + wh - 13, h ? Ui.accent() : Ui.MUTED, false);
    }
    private static void star(DrawContext ctx, int x, int y, int col) { String[] p = {"....#....", "....#....", "...###...", "#########", ".#######.", "..#####..", "..#####..", ".###.###.", ".#.....#."}; for (int j = 0; j < 9; j++) for (int i = 0; i < 9; i++) if (p[j].charAt(i) == '#') { int k = i; while (k < 9 && p[j].charAt(k) == '#') k++; ctx.fill(x + i, y + j, x + k, y + j + 1, col); i = k; } }
    private int doneX() { return wx + ww - 10 - tw("Fertig") - 16; }

    @Override public boolean mouseClicked(Click k, boolean d) { style(() -> click(k.x(), k.y(), k.button())); return true; }
    private void click(double mx, double my, int b) {
        if (Ui.in(mx, my, doneX(), wy + 8, 100, 17)) { close(); return; }
        int x = wx + 10; for (String g : Emotes.GROUPS) { int w = tw(g) + 14; if (Ui.in(mx, my, x, wy + HEAD + 2, w, 17)) { group = g; scroll = 0; return; } x += w + 5; }
        if (my < gridY || my >= wy + wh - FOOT) return; List<Emotes.Emote> l = list();
        for (int i = 0; i < l.size(); i++) { int px = wx + 10 + i % cols * (cw + GAP), py = gridY + i / cols * (ch + GAP) - (int) scroll; if (!Ui.in(mx, my, px, py, cw, ch)) continue;
            Emotes.Emote e = l.get(i);
            if (b == 1 || Ui.in(mx, my, px + cw - 18, py, 18, 17)) { List<String> w = c().emoteWheel; if (!w.remove(e.key())) { if (w.size() >= MAX) { say("Das Rad ist voll. Erst einen anderen Stern wegnehmen."); return; } w.add(e.key()); } ModConfig.save(); return; }
            if (client.player == null) { say("Abspielen geht nur in einer Welt."); return; }
            String h = Emotes.play(client, e); if (h != null) say(h); else client.setScreen(null); return;
        }
    }
    private void say(String s) { hint = s; hintUntil = System.currentTimeMillis() + 4000; }
    @Override public boolean mouseScrolled(double mx, double my, double h, double v) { scroll -= v * 32; return true; }
    @Override public boolean keyPressed(KeyInput in) { if (in.key() == 259) { if (!search.isEmpty()) search = in.hasCtrlOrCmd() ? "" : search.substring(0, search.length() - 1); scroll = 0; return true; } if (in.key() == 256 && !search.isEmpty()) { search = ""; return true; } return super.keyPressed(in); }
    @Override public boolean charTyped(CharInput in) { if (search.length() < 20 && (Character.isLetterOrDigit(in.codepoint()) || in.codepoint() == ' ' || in.codepoint() == '-')) { search += Character.toString(in.codepoint()); scroll = 0; } return true; }
    @Override public void close() { client.setScreen(parent); }
    @Override public boolean shouldPause() { return false; }
    /** Für Tests: Mitte von Karte i und ihr Stern */
    public int[] testCard(int i) { int px = wx + 10 + i % cols * (cw + GAP), py = gridY + i / cols * (ch + GAP) - (int) scroll; return new int[]{px + cw / 2, py + ch / 2, px + cw - 9, py + 8}; }
    public void testGroup(String g) { group = g; scroll = 0; }
}
