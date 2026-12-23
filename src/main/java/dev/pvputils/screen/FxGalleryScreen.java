package dev.pvputils.screen;

import dev.pvputils.config.ModConfig;
import dev.pvputils.fx.FxLibrary;
import dev.pvputils.fx.PopEffects;
import dev.pvputils.ui.Ui;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Style;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** Galerie: alle Pop- und Kill-Effekte live, Klick wählt aus. */
public class FxGalleryScreen extends Screen {
    private final Screen parent;
    private boolean kill;
    private double scroll;
    private int wx, wy, ww, wh, cols, cw, ch;
    private static final int HEAD = 54, FOOT = 18, GAP = 6, SEARCH_W = 140;
    private String search = "";
    private boolean onlyFav;

    public FxGalleryScreen(Screen parent, boolean kill) { super(Text.literal("Effekt-Galerie")); this.parent = parent; this.kill = kill; }

    @Override
    protected void init() {
        ww = Math.min(width - 12, 760); wh = Math.min(height - 12, 430);
        wx = (width - ww) / 2; wy = (height - wh) / 2;
        cols = Math.max(2, Math.min(5, (ww - 14) / 140));
        cw = (ww - 20 - (cols - 1) * GAP) / cols; ch = Math.min(128, Math.round(cw * .82f));
    }

    private static ModConfig c() { return ModConfig.get(); }
    /** Karten mit Platz (y ohne Scrollen, h = 0 bei Überschriften: dann ist key der Text) */
    private record Card(String key, int x, int y, boolean head) {}
    private List<Card> cards() {
        List<Card> l = new ArrayList<>();
        int y = 0, i = 0; FxLibrary.Kind k = null; boolean first = true;
        List<FxLibrary.Def> defs = FxLibrary.sorted(kill);
        List<String> fav = PopEffects.favorites(kill);
        String q = search.trim().toLowerCase(java.util.Locale.ROOT);
        defs.removeIf(d -> onlyFav && !fav.contains(d.key()) || !q.isEmpty() && !d.name().toLowerCase(java.util.Locale.ROOT).contains(q) && !d.key().contains(q));
        contentH = 0;
        if (defs.isEmpty()) return l;
        for (int n = q.isEmpty() ? -1 : 0; n < defs.size(); n++) {
            FxLibrary.Def d = n < 0 ? null : defs.get(n);
            FxLibrary.Kind kd = d == null ? defs.get(0).kind() : d.kind();
            if (kd != k) { if (!first && i % cols != 0) y += ch + GAP; l.add(new Card(kd == FxLibrary.Kind.SMALL ? "Klein & kurz" : kd == FxLibrary.Kind.KILL ? "Kill-Effekte" : "Groß", wx + 12, y, true)); y += 14; i = 0; k = kd; first = false; }
            l.add(new Card(d == null ? PopEffects.RANDOM : d.key(), wx + 10 + i % cols * (cw + GAP), y, false));
            if (++i % cols == 0) y += ch + GAP;
        }
        contentH = i % cols == 0 ? y : y + ch + GAP;
        return l;
    }
    private int contentH;
    private List<String> keys() { List<String> l = new ArrayList<>(); for (Card c : cards()) if (!c.head) l.add(c.key); return l; }

    private void choose(String key) {
        if (kill) { c().popFxKillStyle = key; c().popFxKillOwn = true; } else c().popFxStyle = key;
        ModConfig.save();
    }

    private void toggleFav(String key) {
        List<String> f = PopEffects.favorites(kill);
        if (!f.remove(key)) f.add(key);
        ModConfig.save();
    }
    private int favX() { return wx + 12 + SEARCH_W + 6; }
    private String favText() { return "Nur Favoriten (" + PopEffects.favorites(kill).size() + ")"; }
    private int favW() { return textRenderer.getWidth(favText()) + 30; }
    private static final int GOLD = 0xFFFBBF24;

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        if (client == null || client.world == null) { super.renderBackground(ctx, mx, my, delta); return; }
        if (Math.floorMod(c().menuStyle, 3) > 0) applyBlur(ctx);
        ctx.fill(0, 0, width, height, 0x40000000);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        int st = Math.floorMod(c().menuStyle, 3);
        boolean light = st == 1;
        Ui.smoothActive = c().smoothFont; Ui.light = light;
        Ui.accentOverride = st == 2 ? c().darkGlassColor & 0xFFFFFF : ModConfig.LILA;
        Ui.TEXT = light ? 0xFF1C1B22 : Ui.TEXT_DEFAULT; Ui.MUTED = light ? 0xFF5F6070 : 0xFFB9B4CC;
        try { draw(ctx, mx, my); } finally { Ui.smoothActive = false; Ui.light = false; Ui.accentOverride = 0; Ui.TEXT = Ui.TEXT_DEFAULT; Ui.MUTED = Ui.MUTED_DEFAULT; }
    }

    private String[] tabs() { return new String[]{"Beim Pop", "Beim Kill"}; }
    private int[] tab(int i) { int x = wx + 124; for (int k = 0; k < i; k++) x += textRenderer.getWidth(tabs()[k]) + 24; return new int[]{x, textRenderer.getWidth(tabs()[i]) + 20}; }
    private int doneX() { return wx + ww - 10 - textRenderer.getWidth("Fertig") - 16; }
    private int testX() { return doneX() - 6 - textRenderer.getWidth("Im Spiel testen") - 16; }

    private void draw(DrawContext ctx, int mx, int my) {
        Ui.shadow(ctx, wx, wy, ww, wh, 12, 10, 0x60);
        Ui.box(ctx, wx, wy, ww, wh, Ui.light ? 0xD0F4F3F9 : 0xD8181622, Ui.light ? 0x99FFFFFF : 0x33A78BFA, 12);
        ctx.drawText(textRenderer, c().smoothFont ? Text.literal("Effekt-Galerie").setStyle(Style.EMPTY.withFont(Ui.bigFont())) : Text.literal("Effekt-Galerie"), wx + 12, wy + 12, Ui.TEXT, false);
        for (int i = 0; i < 2; i++) {
            int[] t = tab(i); boolean on = kill == (i == 1);
            if (on) Ui.roundHi(ctx, t[0], wy + 8, t[1], 17, 8, Ui.accent()); else Ui.box(ctx, t[0], wy + 8, t[1], 17, Ui.fieldBg(Ui.in(mx, my, t[0], wy + 8, t[1], 17)), Ui.fieldBorder(), 8);
            ctx.drawText(textRenderer, tabs()[i], t[0] + 10, wy + 13, on ? Ui.textOn(Ui.accent()) : Ui.TEXT, false);
        }
        if (client != null && client.world != null) Ui.button(ctx, textRenderer, testX(), wy + 8, doneX() - 6 - testX(), 17, "Im Spiel testen", Ui.in(mx, my, testX(), wy + 8, doneX() - 6 - testX(), 17), false);
        Ui.button(ctx, textRenderer, doneX(), wy + 8, wx + ww - 10 - doneX(), 17, "Fertig", Ui.in(mx, my, doneX(), wy + 8, wx + ww - 10 - doneX(), 17), true);

        // zweite Zeile: Suche und Favoriten
        int ry = wy + 31;
        Ui.box(ctx, wx + 12, ry, SEARCH_W, 17, Ui.inputBg(), search.isEmpty() ? Ui.inputBorder() : Ui.accent(), 8);
        String sq = search.isEmpty() ? "Suchen: einfach tippen" : Setting.fit(search, SEARCH_W - 30) + ((System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
        ctx.drawText(textRenderer, sq, wx + 19, ry + 5, search.isEmpty() ? Ui.MUTED : Ui.TEXT, false);
        if (!search.isEmpty()) ctx.drawText(textRenderer, "x", wx + 12 + SEARCH_W - 12, ry + 4, Ui.MUTED, false);
        if (onlyFav) Ui.roundHi(ctx, favX(), ry, favW(), 17, 8, Ui.accent()); else Ui.box(ctx, favX(), ry, favW(), 17, Ui.fieldBg(Ui.in(mx, my, favX(), ry, favW(), 17)), Ui.fieldBorder(), 8);
        PopEffects.star(ctx, favX() + 6, ry + 2, 13, GOLD);
        ctx.drawText(textRenderer, favText(), favX() + 22, ry + 5, onlyFav ? Ui.textOn(Ui.accent()) : Ui.TEXT, false);

        int top = wy + HEAD, bottom = wy + wh - FOOT;
        List<Card> l = cards();
        if (l.isEmpty()) {
            String n = !search.isBlank() ? "Kein Effekt mit „" + search.trim() + "“ gefunden" : "Noch keine Favoriten. Klick bei einem Effekt auf den Stern.";
            ctx.drawText(textRenderer, n, wx + (ww - textRenderer.getWidth(n)) / 2, (top + bottom) / 2 - 4, Ui.MUTED, false);
        }
        scroll = Math.max(0, Math.min(Math.max(0, contentH - GAP - (bottom - top)), scroll));
        String cur = PopEffects.styleFor(kill);
        ctx.enableScissor(wx + 1, top, wx + ww - 1, bottom);
        for (int i = 0; i < l.size(); i++) {
            Card card = l.get(i); int x = card.x, y = top + card.y - (int) scroll;
            if (y + ch <= top || y >= bottom) continue;
            if (card.head) { ctx.drawText(textRenderer, card.key, x, y + 2, Ui.MUTED, false); continue; }
            String k = card.key;
            boolean on = k.equals(cur), hov = my >= top && my < bottom && Ui.in(mx, my, x, y, cw, ch);
            Ui.box(ctx, x, y, cw, ch, 0xFF171522, on ? Ui.accent() : hov ? Ui.withAlpha(Ui.accent(), 0xA0) : Ui.fieldBorder(), 9);
            int floor = y + ch - 26;
            Ui.roundHi(ctx, x + 1, floor - 8, cw - 2, y + ch - 1 - floor + 8, 8, 0xFF1F1C2E, 4 | 8);
            ctx.enableScissor(x + 2, Math.max(top, y + 2), x + cw - 2, Math.min(bottom, y + ch - 2));
            float s = (ch - 34) / 3.5f * (hov ? 1.12f : 1f);
            PopEffects.draw2d(ctx, k, x + cw / 2f, floor, s, hov ? .7f : .3f, i * 430, kill);
            ctx.disableScissor();
            Ui.roundHi(ctx, x + 1, y + ch - 17, cw - 2, 16, 8, on ? Ui.withAlpha(Ui.accent(), 0xE0) : 0xC0100E18, 4 | 8);
            int favs = PopEffects.favorites(kill).size();
            String n = Setting.fit(k.equals(PopEffects.RANDOM) && favs > 0 ? "Zufall (Favoriten)" : PopEffects.name(k), cw - 14);
            if (!k.equals(PopEffects.RANDOM)) {
                boolean fav = PopEffects.favorites(kill).contains(k), sh = hov && Ui.in(mx, my, x + cw - 20, y, 20, 20);
                PopEffects.star(ctx, x + cw - 18, y + 3, 15, fav ? GOLD : sh ? 0xE0FFFFFF : hov ? 0x90FFFFFF : 0x38FFFFFF);
            }
            ctx.drawText(textRenderer, n, x + (cw - textRenderer.getWidth(n)) / 2, y + ch - 12, on ? Ui.textOn(Ui.accent()) : 0xFFEDEBF5, false);
        }
        ctx.disableScissor();
        String f = !PopEffects.on(kill) ? (kill ? "Der Kill-Effekt" : "Der Pop-Effekt") + " ist gerade ausgeschaltet. Einschalten geht im Menü unter Effekte." : kill && !c().popFxKillOwn ? "Kills nehmen gerade denselben Effekt wie Pops. Klick auf einen, um einen eigenen zu wählen." : "Klick wählt aus. Stern = Favorit: Dann nimmt „Zufall“ nur noch deine Favoriten.";
        ctx.drawText(textRenderer, Setting.fit(f, ww - 24), wx + 12, wy + wh - 13, Ui.MUTED, false);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() != 0) return true;
        double mx = click.x(), my = click.y();
        Ui.smoothActive = c().smoothFont;
        try {
            if (Ui.in(mx, my, wx, wy, ww, HEAD)) {
                for (int i = 0; i < 2; i++) { int[] t = tab(i); if (Ui.in(mx, my, t[0], wy + 8, t[1], 17) && kill != (i == 1)) { kill = i == 1; scroll = 0; } }
                if (Ui.in(mx, my, wx + 12 + SEARCH_W - 18, wy + 31, 18, 17)) { search = ""; scroll = 0; }
                else if (Ui.in(mx, my, favX(), wy + 31, favW(), 17)) { onlyFav = !onlyFav; scroll = 0; }
                else if (Ui.in(mx, my, doneX(), wy + 8, 100, 17)) close();
                else if (client.world != null && Ui.in(mx, my, testX(), wy + 8, doneX() - 6 - testX(), 17)) { client.setScreen(null); PopEffects.preview(kill); }
                return true;
            }
            int top = wy + HEAD;
            if (my < top || my >= wy + wh - FOOT) return true;
            for (Card c : cards()) if (!c.head && Ui.in(mx, my, c.x, top + c.y - (int) scroll, cw, ch)) {
                if (!c.key.equals(PopEffects.RANDOM) && Ui.in(mx, my, c.x + cw - 20, top + c.y - (int) scroll, 20, 20)) toggleFav(c.key); else choose(c.key);
                break;
            }
        } finally { Ui.smoothActive = false; }
        return true;
    }

    @Override public boolean mouseScrolled(double mx, double my, double h, double v) { scroll -= v * 32; return true; }

    @Override
    public boolean keyPressed(KeyInput in) {
        int d = in.key() == 262 ? 1 : in.key() == 263 ? -1 : in.key() == 264 ? cols : in.key() == 265 ? -cols : 0;
        if (in.key() == 259) { if (!search.isEmpty()) { search = in.hasCtrlOrCmd() ? "" : search.substring(0, search.offsetByCodePoints(search.length(), -1)); scroll = 0; } return true; }
        if (in.key() == 256 && !search.isEmpty()) { search = ""; scroll = 0; return true; }
        if (d == 0) return super.keyPressed(in);
        List<String> l = keys();
        if (l.isEmpty()) return true;
        int i = Math.max(0, Math.min(l.size() - 1, l.indexOf(PopEffects.styleFor(kill)) + d));
        choose(l.get(i));
        for (Card c : cards()) if (c.key.equals(l.get(i))) scroll = c.y - (wh - HEAD - FOOT - ch) / 2.0;
        return true;
    }

    @Override public boolean charTyped(net.minecraft.client.input.CharInput in) {
        if (search.length() < 24 && !(search.isEmpty() && in.codepoint() == ' ')) { search += Character.toString(in.codepoint()); scroll = 0; }
        return true;
    }

    @Override public void close() { client.setScreen(parent); }
    @Override public boolean shouldPause() { return false; }
    public void testScroll(double v) { scroll = v; }
    public void testKill(boolean k) { kill = k; }
    public void testFilter(String s, boolean fav) { search = s; onlyFav = fav; scroll = 0; }
    public int testCount() { return keys().size(); }
    /** Mitte vom Stern der i-ten Karte */
    public int[] testStar(int i) { int n = 0; for (Card c : cards()) if (!c.head && n++ == i) return new int[]{c.x + cw - 10, wy + HEAD + c.y - (int) scroll + 10}; return null; }
}
