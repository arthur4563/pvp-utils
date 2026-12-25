package dev.pvputils.screen;

import dev.pvputils.config.ModConfig;
import dev.pvputils.cos.CosLibrary;
import dev.pvputils.cos.CosLibrary.Cat;
import dev.pvputils.cos.CosLibrary.Def;
import dev.pvputils.cos.CosRender;
import dev.pvputils.cos.CosSkins;
import dev.pvputils.cos.Cosmetics;
import dev.pvputils.ui.Ui;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Style;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** Cosmetics aussuchen: links Kategorien, in der Mitte die Karten, rechts dein Spieler zum Drehen. */
public class CosmeticsScreen extends Screen {
    private static Cat cat = Cat.HEAD;
    private final Screen parent;
    private int wx, wy, ww, wh, navW, prevW, gx, gw, gridY, cols, cw, ch;
    private double scroll;
    private float yaw = -28;
    private boolean turning, sliding, hueing, typing;
    private long touched;
    /** Platzieren: Regler statt Karten; slider = welcher Regler gerade gezogen wird, moving = in der Vorschau ziehen */
    private static boolean placing;
    /** Länder-Auswahl statt Karten, mit Suche */
    private static boolean landing; private String search = "";
    private int slider = -1; private boolean moving; private float dragX, dragY;
    private static final int ROW = 28;
    private static final String[] ROWS = {"Links / Rechts", "Runter / Hoch", "Zurück / Vor", "Drehen", "Neigen", "Kippen"};
    private String input = "", hint = "";
    private long hintUntil;
    private static final int HEAD = 34, FOOT = 18, GAP = 6;

    public CosmeticsScreen(Screen parent) { super(Text.literal("Cosmetics")); this.parent = parent; }
    private static ModConfig c() { return ModConfig.get(); }

    @Override
    protected void init() {
        ww = Math.min(width - 12, 780); wh = Math.min(height - 12, 440);
        wx = (width - ww) / 2; wy = (height - wh) / 2;
        layout();
    }
    private void measure() {
        navW = ww < 460 ? 72 : 96; prevW = ww < 400 ? (place() ? 84 : 0) : Math.max(110, Math.min(190, ww / 4));
        gx = wx + navW + 10; gw = ww - navW - 10 - prevW - 10;
        cols = Math.max(2, Math.min(5, gw / 82)); cw = (gw - (cols - 1) * GAP) / cols; ch = Math.min(104, cw + 12);
    }
    /** Wird gerade platziert? Nur, wenn in der Kategorie etwas ausgesucht ist. */
    private static boolean lands() { return landing && CosLibrary.of(cat).stream().anyMatch(CosLibrary::land); }
    private static boolean place() { return !lands() && placing && cat != Cat.SKIN && cat != Cat.TRAIL && Cosmetics.pick(cat) != null; }

    // ------------------------------------------------------------ Leiste mit Einstellungen

    private enum Ctl { SIZE, MODE, HUE, PLACE, RESET, FLY, LAND, SEARCH, FIRST, ELYTRA, TOTEM_GUI, WEAPON_FOR, FRIEND, ADD, FOLDER, CAPES }
    private record Item(Ctl id, int x, int y, int w, String arg) {}
    private final List<Item> bar = new ArrayList<>();
    private static boolean usesFriends(Cat k) { return CosLibrary.of(k).stream().anyMatch(Def::friend); }
    private int fx, fy;
    private void put(Ctl id, int w, String arg) { if (fx + w > gx + gw && fx > gx) { fx = gx; fy += 21; } bar.add(new Item(id, fx, fy, w, arg)); fx += w + 5; }
    private int tw(String s) { return textRenderer.getWidth(s); }

    /** Bedienelemente der Kategorie nebeneinander legen, bei wenig Platz in mehreren Reihen. */
    private void layout() {
        measure(); bar.clear(); fx = gx; fy = wy + HEAD + 2;
        if (!place() && CosLibrary.of(cat).stream().anyMatch(CosLibrary::land)) put(Ctl.LAND, tw(landText()) + 36, null);
        if (lands()) { put(Ctl.SEARCH, 116, null); gridY = fy + 22; return; }
        if (cat == Cat.CAPE && !place()) put(Ctl.CAPES, tw("Cape-Manager") + 16, null);
        if (cat != Cat.SKIN) put(Ctl.SIZE, 118, null);
        if (cat != Cat.SKIN && cat != Cat.TRAIL && Cosmetics.pick(cat) != null) put(Ctl.PLACE, tw(placeText()) + 14, null);
        if (place()) { put(Ctl.RESET, tw("Zurücksetzen") + 14, null); if (!Cosmetics.placed(cat)) bar.removeLast(); /* Platz bleibt frei, sonst rutschen die Regler unter der Maus weg */ gridY = fy + 22; return; }
        if (cat != Cat.SKIN) put(Ctl.MODE, tw("Farbe: Regenbogen") + 14, null);
        if (cat != Cat.SKIN && Cosmetics.mode(cat) == 1) put(Ctl.HUE, 92, null);
        if (cat == Cat.AURA || cat == Cat.PET) put(Ctl.FIRST, tw(firstText()) + 14, null);
        if (cat == Cat.BACK || cat == Cat.CAPE) { put(Ctl.ELYTRA, tw("Elytra: Umhang") + 14, null); if (prevW > 0) put(Ctl.FLY, tw("Flug-Vorschau") + 14, null); }
        if (cat == Cat.TOTEM) put(Ctl.TOTEM_GUI, tw("Auch im Inventar") + 38, null);
        if (cat == Cat.WEAPON) put(Ctl.WEAPON_FOR, tw(weaponText()) + 14, null);
        if (usesFriends(cat)) {
            if (cat != Cat.SKIN) { fx = gx; fy += 21; }
            for (String f : Cosmetics.friends()) put(Ctl.FRIEND, tw(Setting.fit(f, 80)) + 24 + (removable(f) ? 12 : 0), f);
            put(Ctl.ADD, 110, null); put(Ctl.FOLDER, tw("Skin-Ordner") + 14, null);
        }
        gridY = fy + 22;
    }
    private static boolean removable(String f) { return c().cosFriends.contains(f); }
    private static dev.pvputils.cos.CosFlags.Land country() { return dev.pvputils.cos.CosFlags.ALL.get(dev.pvputils.cos.CosFlags.of(Cosmetics.land(cat))); }
    private static String landText() { return lands() ? "Zur Auswahl" : "Land: " + Setting.fit(country().name(), 80); }
    private static String placeText() { return place() ? "Zur Auswahl" : "Platzieren"; }
    private static String firstText() { return "Ego-Sicht: " + Cosmetics.FIRST[c().cosFirst]; }
    private static String weaponText() { return "Für: " + (c().cosWeaponFor == 0 ? "Schwerter" : c().cosWeaponFor == 1 ? "Schwerter, Äxte" : "Schwerter, Äxte, Mace"); }

    private int contentH() { if (lands()) return (found().size() + landCols() - 1) / landCols() * LH; if (place()) return (pair() ? 3 : 6) * ROW; int n = CosLibrary.of(cat).size() + 1; return (n + cols - 1) / cols * (ch + GAP) - GAP; }

    // ------------------------------------------------------------ Zeichnen

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        if (client == null || client.world == null) { super.renderBackground(ctx, mx, my, delta); return; }
        if (Math.floorMod(c().menuStyle, 3) > 0) applyBlur(ctx);
        ctx.fill(0, 0, width, height, 0x40000000);
    }

    private void style(Runnable r) {
        int st = Math.floorMod(c().menuStyle, 3); boolean light = st == 1;
        Ui.smoothActive = c().smoothFont; Ui.light = light;
        Ui.accentOverride = st == 2 ? c().darkGlassColor & 0xFFFFFF : ModConfig.LILA;
        Ui.TEXT = light ? 0xFF1C1B22 : Ui.TEXT_DEFAULT; Ui.MUTED = light ? 0xFF5F6070 : 0xFFB9B4CC;
        try { r.run(); } finally { Ui.smoothActive = false; Ui.light = false; Ui.accentOverride = 0; Ui.TEXT = Ui.TEXT_DEFAULT; Ui.MUTED = Ui.MUTED_DEFAULT; }
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        style(() -> { layout(); draw(ctx, mx, my); });
    }

    private int doneX() { return wx + ww - 10 - tw("Fertig") - 16; }
    private int offX() { return doneX() - 6 - tw("Ausziehen") - 16; }
    private int rndX() { return offX() - 6 - tw("Zufall") - 16; }
    private double navScroll; private int navSpace() { return wh - HEAD - FOOT - 4; }
    private int emoX() { return rndX() - 6 - tw("Emotes") - 16; }
    private int navH() { return Math.max(17, Math.min(26, navSpace() / Cat.values().length)); }
    private int navY(Cat k) { navScroll = Math.max(0, Math.min(Math.max(0, navH() * Cat.values().length - navSpace()), navScroll)); return wy + HEAD + 2 + k.ordinal() * navH() - (int) navScroll; }

    private void draw(DrawContext ctx, int mx, int my) {
        Ui.shadow(ctx, wx, wy, ww, wh, 12, 10, 0x60);
        Ui.box(ctx, wx, wy, ww, wh, Ui.light ? 0xD8F4F3F9 : 0xDC181622, Ui.light ? 0x99FFFFFF : 0x33A78BFA, 12);
        ctx.drawText(textRenderer, c().smoothFont ? Text.literal("Cosmetics").setStyle(Style.EMPTY.withFont(Ui.bigFont())) : Text.literal("Cosmetics"), wx + 12, wy + 12, Ui.TEXT, false);
        Ui.toggle(ctx, wx + 92, wy + 12, c().cosOn);
        if (emoX() > wx + 126) Ui.button(ctx, textRenderer, emoX(), wy + 8, rndX() - 6 - emoX(), 17, "Emotes", Ui.in(mx, my, emoX(), wy + 8, rndX() - 6 - emoX(), 17), false);
        Ui.button(ctx, textRenderer, rndX(), wy + 8, offX() - 6 - rndX(), 17, "Zufall", Ui.in(mx, my, rndX(), wy + 8, offX() - 6 - rndX(), 17), false);
        Ui.button(ctx, textRenderer, offX(), wy + 8, doneX() - 6 - offX(), 17, "Ausziehen", Ui.in(mx, my, offX(), wy + 8, doneX() - 6 - offX(), 17), false);
        Ui.button(ctx, textRenderer, doneX(), wy + 8, wx + ww - 10 - doneX(), 17, "Fertig", Ui.in(mx, my, doneX(), wy + 8, wx + ww - 10 - doneX(), 17), true);
        // Kategorien
        int nh = navH();
        ctx.enableScissor(wx, wy + HEAD, wx + navW + 6, wy + HEAD + 2 + navSpace());
        for (Cat k : Cat.values()) {
            int y = navY(k); boolean sel = k == cat, hov = Ui.in(mx, my, wx + 6, y, navW - 4, nh - 2);
            if (sel) Ui.roundHi(ctx, wx + 6, y, navW - 4, nh - 2, 7, Ui.accent()); else if (hov) Ui.roundHi(ctx, wx + 6, y, navW - 4, nh - 2, 7, Ui.light ? 0x12000000 : 0x18FFFFFF);
            ctx.drawText(textRenderer, Setting.fit(k.name, navW - 24), wx + 14, y + (nh - 2 - 8) / 2 + 1, sel ? Ui.textOn(Ui.accent()) : Ui.TEXT, false);
            if (Cosmetics.pick(k) != null) Ui.roundHi(ctx, wx + navW - 9, y + (nh - 2) / 2f - 2.5f, 5, 5, 2.5f, sel ? 0xFFFFFFFF : 0xFF22C55E);
        }
        ctx.disableScissor();
        // Hinweis, dass es weitergeht
        if (nh * Cat.values().length > navSpace()) { float all = nh * Cat.values().length, sp = navSpace(); Ui.roundHi(ctx, wx + 2, wy + HEAD + 2 + (float) navScroll / all * sp, 2, sp * sp / all, 1, Ui.withAlpha(Ui.accent(), 0x90)); }
        for (Item it : bar) control(ctx, it, mx, my);
        if (lands()) countries(ctx, mx, my); else if (place()) sliders(ctx, mx, my); else grid(ctx, mx, my);
        preview(ctx);
        boolean h = System.currentTimeMillis() < hintUntil;
        String f = h ? hint : !c().cosOn ? "Cosmetics sind ausgeschaltet (Schalter oben)." : CosLibrary.count() + (c().syncShare && dev.pvputils.sync.Sync.connected() ? " Cosmetics. Andere mit der Mod sehen dein Outfit auch." : c().syncShare ? " Cosmetics. Gerade siehst nur du dein Outfit (nicht verbunden)." : " Cosmetics. Nur du siehst dein Outfit (Teilen ist aus).");
        ctx.drawText(textRenderer, Setting.fit(f, ww - 24), wx + 12, wy + wh - 13, h ? Ui.accent() : Ui.MUTED, false);
    }

    private void chip(DrawContext ctx, Item it, boolean on, int mx, int my) {
        if (on) Ui.roundHi(ctx, it.x, it.y, it.w, 17, 8, Ui.accent()); else Ui.box(ctx, it.x, it.y, it.w, 17, Ui.fieldBg(Ui.in(mx, my, it.x, it.y, it.w, 17)), Ui.fieldBorder(), 8);
    }

    private void control(DrawContext ctx, Item it, int mx, int my) {
        int ty = it.y + 5;
        switch (it.id) {
            case SIZE -> { int v = Cosmetics.size(cat); ctx.drawText(textRenderer, "Größe", it.x + 2, ty, Ui.TEXT, false); Ui.slider(ctx, it.x + 36, ty, 50, (v - 50) / 110f); ctx.drawText(textRenderer, v + " %", it.x + 92, ty, Ui.TEXT, false); }
            case MODE -> { chip(ctx, it, false, mx, my); ctx.drawText(textRenderer, "Farbe: " + Cosmetics.MODES[Cosmetics.mode(cat)], it.x + 7, ty, Ui.TEXT, false); }
            case HUE -> {
                for (int i = 0; i < 46; i++) ctx.fill(it.x + i * 2, it.y + 4, it.x + i * 2 + 2, it.y + 13, 0xFF000000 | hue(i / 45f));
                float[] h = java.awt.Color.RGBtoHSB(Cosmetics.color(cat) >> 16 & 255, Cosmetics.color(cat) >> 8 & 255, Cosmetics.color(cat) & 255, null);
                float x = it.x + (h[1] < .1f ? 90 : h[0] * 82); Ui.roundHi(ctx, x - 2, it.y + 2, 5, 13, 2.5f, 0xFFFFFFFF); Ui.roundHi(ctx, x - 1, it.y + 3, 3, 11, 1.5f, 0xFF000000 | Cosmetics.color(cat));
            }
            case FLY -> { chip(ctx, it, CosRender.flyView, mx, my); ctx.drawText(textRenderer, "Flug-Vorschau", it.x + 7, ty, CosRender.flyView ? Ui.textOn(Ui.accent()) : Ui.TEXT, false); }
            case LAND -> { chip(ctx, it, lands(), mx, my); flag(ctx, dev.pvputils.cos.CosFlags.of(Cosmetics.land(cat)), it.x + 7, it.y + 4, 14, 9); ctx.drawText(textRenderer, landText(), it.x + 26, ty, lands() ? Ui.textOn(Ui.accent()) : Ui.TEXT, false); }
            case SEARCH -> { Ui.box(ctx, it.x, it.y, it.w, 17, Ui.inputBg(), Ui.accent(), 8); ctx.drawText(textRenderer, Setting.fit(search.isEmpty() ? "Land suchen …" : search + ((System.currentTimeMillis() / 500) % 2 == 0 ? "_" : ""), it.w - 12), it.x + 7, ty, search.isEmpty() ? Ui.MUTED : Ui.TEXT, false); }
            case PLACE -> { chip(ctx, it, place(), mx, my); ctx.drawText(textRenderer, placeText(), it.x + 7, ty, place() ? Ui.textOn(Ui.accent()) : Ui.TEXT, false); }
            case RESET -> { chip(ctx, it, false, mx, my); ctx.drawText(textRenderer, "Zurücksetzen", it.x + 7, ty, Ui.TEXT, false); }
            case FIRST -> { chip(ctx, it, false, mx, my); ctx.drawText(textRenderer, firstText(), it.x + 7, ty, Ui.TEXT, false); }
            case ELYTRA -> { chip(ctx, it, false, mx, my); ctx.drawText(textRenderer, "Elytra: " + Cosmetics.ELYTRA[c().cosElytra], it.x + 7, ty, Ui.TEXT, false); }
            case TOTEM_GUI -> { ctx.drawText(textRenderer, "Auch im Inventar", it.x + 2, ty, Ui.TEXT, false); Ui.toggle(ctx, it.x + it.w - 28, it.y + 3, c().cosTotemGui); }
            case WEAPON_FOR -> { chip(ctx, it, false, mx, my); ctx.drawText(textRenderer, weaponText(), it.x + 7, ty, Ui.TEXT, false); }
            case FRIEND -> {
                boolean on = it.arg.equals(Cosmetics.friendOf(cat)); CosSkins.State st = CosSkins.state(it.arg); chip(ctx, it, on, mx, my);
                var skin = CosSkins.friend(it.arg).skin(); int col = st == CosSkins.State.OK ? -1 : 0x60FFFFFF;
                ctx.drawTexture(RenderPipelines.GUI_TEXTURED, skin, it.x + 5, it.y + 3, 8, 8, 11, 11, 8, 8, 64, 64, col); ctx.drawTexture(RenderPipelines.GUI_TEXTURED, skin, it.x + 5, it.y + 3, 40, 8, 11, 11, 8, 8, 64, 64, col);
                ctx.drawText(textRenderer, Setting.fit(it.arg, 80), it.x + 19, ty, st == CosSkins.State.MISSING ? (on ? 0xFFFFC4C4 : 0xFFDC2626) : on ? Ui.textOn(Ui.accent()) : Ui.TEXT, false);
                if (removable(it.arg)) ctx.drawText(textRenderer, "x", it.x + it.w - 11, ty - 1, on ? Ui.textOn(Ui.accent()) : Ui.MUTED, false);
            }
            case ADD -> {
                Ui.box(ctx, it.x, it.y, it.w, 17, Ui.inputBg(), typing ? Ui.accent() : Ui.inputBorder(), 8);
                String s = typing ? input + ((System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "") : "+ Name vom Kumpel";
                ctx.drawText(textRenderer, Setting.fit(s, it.w - 12), it.x + 7, ty, typing ? Ui.TEXT : Ui.MUTED, false);
            }
            case CAPES -> { chip(ctx, it, true, mx, my); ctx.drawText(textRenderer, "Cape-Manager", it.x + 8, ty, Ui.textOn(Ui.accent()), false); }
            case FOLDER -> { chip(ctx, it, false, mx, my); ctx.drawText(textRenderer, "Skin-Ordner", it.x + 7, ty, Ui.TEXT, false); }
        }
    }
    /** Farbleiste: alle Farben, ganz rechts Weiß. */
    private static int hue(float f) { return f > .93f ? 0xFFFFFF : java.awt.Color.HSBtoRGB(f / .93f, .72f, 1) & 0xFFFFFF; }

    private void grid(DrawContext ctx, int mx, int my) {
        int bottom = wy + wh - FOOT; List<Def> l = CosLibrary.of(cat); String cur = Cosmetics.pick(cat);
        scroll = Math.max(0, Math.min(Math.max(0, contentH() - (bottom - gridY)), scroll));
        ctx.enableScissor(gx - 1, gridY, gx + gw + 1, bottom);
        var clip = new net.minecraft.client.gui.ScreenRect(gx - 1, gridY, gw + 2, Math.max(0, bottom - gridY));
        long now = System.nanoTime(); float dt = Math.min(.1f, (now - drawnAt) / 1e9f); drawnAt = now;
        for (int i = 0; i <= l.size(); i++) {
            int x = gx + i % cols * (cw + GAP), y = gridY + i / cols * (ch + GAP) - (int) scroll;
            if (y + ch <= gridY || y >= bottom) continue;
            Def d = i == 0 ? null : l.get(i - 1); boolean on = d == null ? cur == null : d.key().equals(cur), hov = my >= gridY && my < bottom && Ui.in(mx, my, x, y, cw, ch);
            stage(ctx, x, y, cw, ch, on ? Ui.accent() : hov ? Ui.withAlpha(Ui.accent(), 0xB0) : Ui.fieldBorder());
            if (d != null) {
                float turn = turns.merge(d.key(), 0f, (o, z) -> hov ? o + dt * 65 : backTo(o, dt));
                CosRender.card(ctx, d, x + 2, y + 3, cw - 4, ch - 21, hov, turn, clip);
            } else { Ui.roundHi(ctx, x + cw / 2f - 9, y + (ch - 16) / 2f - 1, 18, 2, 1, 0x80FFFFFF); }
            Ui.roundHi(ctx, x + 1, y + ch - 16, cw - 2, 15, 8, on ? Ui.withAlpha(Ui.accent(), 0xE0) : 0xC0100E18, 4 | 8);
            String n = Setting.fit(d == null ? "Nichts" : d.name(), cw - 8);
            ctx.drawText(textRenderer, n, x + (cw - tw(n)) / 2, y + ch - 12, on ? Ui.textOn(Ui.accent()) : 0xFFEDEBF5, false);
        }
        ctx.disableScissor();
    }

    // ------------------------------------------------------------ Länder
    private static final int LW = 62, LH = 52;
    private int landCols() { return Math.max(2, gw / LW); }
    private static void flag(DrawContext ctx, int i, int x, int y, int w, int h) {
        int cw = dev.pvputils.cos.CosFlags.W, ch = dev.pvputils.cos.CosFlags.H, n = dev.pvputils.cos.CosFlags.COLS;
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, dev.pvputils.cos.CosFlags.FLAGS, x, y, i % n * cw + .5f, i / n * ch + .5f, w, h, cw - 1, ch - 1, n * cw, dev.pvputils.cos.CosFlags.rows() * ch, -1);
    }
    private static String plain(String s) { return java.text.Normalizer.normalize(s.toLowerCase(java.util.Locale.ROOT).replace("ä", "ae").replace("ö", "oe").replace("ü", "ue").replace("ß", "ss"), java.text.Normalizer.Form.NFD).replaceAll("[^a-z]", ""); }
    /** Nummern der Länder, die zur Suche passen: erst die, die so anfangen. */
    private List<Integer> found() {
        List<Integer> l = new ArrayList<>(); var all = dev.pvputils.cos.CosFlags.ALL; String q = plain(search);
        for (int k = 0; k < 2; k++) for (int i = 0; i < all.size(); i++) { String n = plain(all.get(i).name()); boolean start = n.startsWith(q) || all.get(i).code().equals(q); if (k == 0 ? start : !start && n.contains(q)) l.add(i); }
        return l;
    }
    private void countries(DrawContext ctx, int mx, int my) {
        int bottom = wy + wh - FOOT, cols = landCols(), w = gw / cols; List<Integer> l = found(); String cur = Cosmetics.land(cat); scroll = Math.max(0, Math.min(Math.max(0, contentH() - (bottom - gridY)), scroll));
        ctx.enableScissor(gx - 1, gridY, gx + gw + 1, bottom);
        for (int k = 0; k < l.size(); k++) {
            int x = gx + k % cols * w, y = gridY + k / cols * LH - (int) scroll; if (y + LH <= gridY || y >= bottom) continue;
            var c = dev.pvputils.cos.CosFlags.ALL.get(l.get(k)); boolean on = c.code().equals(cur), hov = my >= gridY && my < bottom && Ui.in(mx, my, x, y, w - 4, LH - 4);
            Ui.box(ctx, x, y, w - 4, LH - 4, on ? Ui.withAlpha(Ui.accent(), 0x60) : Ui.fieldBg(hov), on || hov ? Ui.accent() : Ui.fieldBorder(), 7);
            int fw = Math.min(w - 14, 45), fh = fw * 2 / 3; flag(ctx, l.get(k), x + (w - 4 - fw) / 2, y + 4, fw, fh); String n = Setting.fit(c.name(), w - 8); ctx.drawText(textRenderer, n, x + (w - 4 - tw(n)) / 2, y + LH - 14, Ui.TEXT, false);
        }
        if (l.isEmpty()) ctx.drawText(textRenderer, "Kein Land gefunden.", gx + 4, gridY + 8, Ui.MUTED, false);
        ctx.disableScissor();
    }
    private void clickCountry(double mx, double my) {
        int cols = landCols(), w = gw / cols; List<Integer> l = found();
        for (int k = 0; k < l.size(); k++) if (Ui.in(mx, my, gx + k % cols * w, gridY + k / cols * LH - (int) scroll, w - 4, LH - 4)) {
            Cosmetics.land(cat, dev.pvputils.cos.CosFlags.ALL.get(l.get(k)).code());
            // noch nichts mit Flagge an: gleich das erste anziehen, damit man etwas sieht
            if (!CosLibrary.land(CosLibrary.get(cat, Cosmetics.pick(cat)))) CosLibrary.of(cat).stream().filter(CosLibrary::land).findFirst().ifPresent(d -> Cosmetics.pick(cat, d.key()));
            ModConfig.save(); return;
        }
    }

    // ------------------------------------------------------------ Platzieren
    private boolean pair() { return gw >= 250; }
    private int rowW() { return pair() ? (gw - 8) / 2 : gw; }
    private int rowX(int i) { return pair() && i >= 3 ? gx + rowW() + 8 : gx; }
    private int rowY(int i) { return gridY + (pair() ? i % 3 : i) * ROW - (int) scroll; }
    private static String value(int i, int v) {
        if (i >= 3) return v + "°";
        double d = v / 4.; if (cat == Cat.PET) return String.format(java.util.Locale.GERMAN, "%.2f Blöcke", d / 16 * Cosmetics.reach(cat));
        return String.format(java.util.Locale.GERMAN, v % 4 == 0 ? "%.0f" : v % 2 == 0 ? "%.1f" : "%.2f", d) + " px";
    }
    private void sliders(DrawContext ctx, int mx, int my) {
        int bottom = wy + wh - FOOT, w = rowW(); scroll = Math.max(0, Math.min(Math.max(0, contentH() - (bottom - gridY)), scroll));
        ctx.enableScissor(gx - 1, gridY, gx + gw + 1, bottom);
        for (int i = 0; i < 6; i++) {
            int x = rowX(i), y = rowY(i), v = Cosmetics.place(cat, i), max = i < 3 ? Cosmetics.MOVE : Cosmetics.TURN; if (y + ROW <= gridY || y >= bottom) continue;
            ctx.drawText(textRenderer, ROWS[i], x + 2, y + 2, Ui.TEXT, false); String t = value(i, v); ctx.drawText(textRenderer, t, x + w - tw(t) - 2, y + 2, v == 0 ? Ui.MUTED : Ui.accent(), false);
            for (int s = 0; s < 2; s++) { int bx = s == 0 ? x : x + w - 15; Ui.box(ctx, bx, y + 12, 15, 13, Ui.fieldBg(Ui.in(mx, my, bx, y + 12, 15, 13)), Ui.fieldBorder(), 6); ctx.fill(bx + 5, y + 18, bx + 10, y + 19, Ui.TEXT); if (s == 1) ctx.fill(bx + 7, y + 16, bx + 8, y + 21, Ui.TEXT); }
            Ui.slider(ctx, x + 21, y + 14, w - 42, (v + max) / (2f * max)); ctx.fill(x + w / 2, y + 23, x + w / 2 + 1, y + 26, Ui.MUTED);
        }
        ctx.disableScissor();
        int y = gridY + contentH() + 6; if (y + 34 > bottom) return;
        String[] h = movable() ? new String[]{"Am einfachsten: rechts in der Vorschau", "mit der Maus dorthin ziehen, wo es sitzen soll."} : new String[]{"Gilt in der Hand, auch bei dir in der Ego-Sicht.", "Die Vorschau zeigt es sofort."};
        for (int i = 0; i < 2; i++) ctx.drawText(textRenderer, Setting.fit(h[i], gw), gx + 2, y + i * 12, Ui.MUTED, false);
    }
    private static boolean movable() { return cat != Cat.WEAPON && cat != Cat.TOTEM; }
    /** Klick auf - oder +: ein kleiner Schritt; auf den Regler: ziehen. */
    private void clickRow(double mx, double my) {
        for (int i = 0; i < 6; i++) {
            int x = rowX(i), y = rowY(i), w = rowW(); if (!Ui.in(mx, my, x, y + 9, w, ROW - 9)) continue;
            if (mx < x + 16) Cosmetics.place(cat, i, Cosmetics.place(cat, i) - 1); else if (mx >= x + w - 16) Cosmetics.place(cat, i, Cosmetics.place(cat, i) + 1); else { slider = i; slide(mx); }
            ModConfig.save(); return;
        }
    }
    /** In der Vorschau ziehen: nach der Blickrichtung zur Seite oder nach vorne und hinten. */
    private void drag(double dx, double dy) {
        float s = CosRender.outfitScale(prevW - 2, wh - HEAD - FOOT - 6), k = 4 / s; double a = Math.toRadians(yaw), c = Math.cos(a), n = Math.sin(a);
        dragX += (float) dx * k; dragY -= (float) dy * k; int ix = (int) dragX, iy = (int) dragY; dragX -= ix; dragY -= iy;
        if (ix != 0) { if (Math.abs(c) >= .6) Cosmetics.place(cat, 0, Cosmetics.place(cat, 0) - ix * (c > 0 ? 1 : -1)); else Cosmetics.place(cat, 2, Cosmetics.place(cat, 2) + ix * (n > 0 ? 1 : -1)); }
        if (iy != 0) Cosmetics.place(cat, 1, Cosmetics.place(cat, 1) + iy);
    }

    private final java.util.Map<String, Float> turns = new java.util.HashMap<>(); private long drawnAt;
    /** Karte dreht sich nach dem Überfahren weich in die Ausgangslage zurück. */
    private static float backTo(float v, float dt) { v = (v % 360 + 540) % 360 - 180; return Math.abs(v) < .3f ? 0 : v * (float) Math.exp(-dt * 7); }
    /** Dunkle Bühne mit weichem Licht von oben. */
    private static void stage(DrawContext ctx, int x, int y, int w, int h, int border) {
        Ui.box(ctx, x, y, w, h, 0xFF1C1A27, border, 9);
        ctx.fillGradient(x + 2, y + 3, x + w - 2, y + 16, 0x00FFFFFF, 0x1CFFFFFF); ctx.fillGradient(x + 2, y + 16, x + w - 2, y + h * 2 / 3, 0x1CFFFFFF, 0x00FFFFFF);
    }

    private void preview(DrawContext ctx) {
        if (prevW == 0) return;
        int x = wx + ww - prevW - 8, y = wy + HEAD + 2, w = prevW, h = wh - HEAD - FOOT - 4;
        stage(ctx, x, y, w, h, Ui.fieldBorder());
        long now = System.currentTimeMillis(); boolean back = cat == Cat.BACK || cat == Cat.CAPE || cat == Cat.TAIL || cat == Cat.TRAIL;
        // nach dem Loslassen langsam zu der Seite drehen, auf der man die Kategorie gut sieht
        if (place()) { if (touched == 0) yaw = back ? 152 : -28; }
        else if (!turning && now - touched > 2500) { float want = (back ? 152 : -28) + 10 * (float) Math.sin(now / 2100.), d = ((want - yaw) % 360 + 540) % 360 - 180; yaw += d * .06f; }
        CosRender.outfit(ctx, x + 1, y + 1, w - 2, h - 2, yaw, 9, k -> c().cosOn ? CosLibrary.get(k, Cosmetics.pick(k)) : null);
        if (place()) { Ui.box(ctx, x + 5, y + 5, w - 10, 17, 0xB0100E18, 0x50FFFFFF, 8); String b = Setting.fit("Ansicht drehen", w - 14); ctx.drawText(textRenderer, b, x + (w - tw(b)) / 2, y + 10, 0xFFEDEBF5, false); }
        String t = Setting.fit(place() && movable() ? "Ziehen = verschieben" : "Ziehen = drehen", w - 6); ctx.drawText(textRenderer, t, x + (w - tw(t)) / 2, y + h - 12, 0x90FFFFFF, false);
    }

    // ------------------------------------------------------------ Bedienen

    private void hint(String s) { hint = s; hintUntil = System.currentTimeMillis() + 5000; }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 1 && prevW > 0 && click.x() > wx + ww - prevW - 8) turning = true;
        if (click.button() != 0) return true;
        style(() -> { layout(); clicked(click.x(), click.y()); });
        return true;
    }

    private void clicked(double mx, double my) {
        if (typing && bar.stream().noneMatch(i -> i.id == Ctl.ADD && Ui.in(mx, my, i.x, i.y, i.w, 17))) addFriend();
        if (Ui.in(mx, my, wx, wy, ww, HEAD)) {
            if (Ui.in(mx, my, wx + 86, wy + 6, 40, 22)) c().cosOn = !c().cosOn;
            else if (emoX() > wx + 126 && Ui.in(mx, my, emoX(), wy + 8, rndX() - 6 - emoX(), 17)) { ModConfig.save(); client.setScreen(new EmoteScreen(this)); return; }
            else if (Ui.in(mx, my, rndX(), wy + 8, offX() - 6 - rndX(), 17)) Cosmetics.random();
            else if (Ui.in(mx, my, offX(), wy + 8, doneX() - 6 - offX(), 17)) c().cosPick.clear();
            else if (Ui.in(mx, my, doneX(), wy + 8, 100, 17)) { close(); return; }
            ModConfig.save(); return;
        }
        int nh = navH();
        for (Cat k : Cat.values()) if (my < wy + HEAD + 2 + navSpace() && Ui.in(mx, my, wx + 6, navY(k), navW - 4, nh - 2)) { if (cat != k) { placing = landing = false; search = ""; } cat = k; scroll = 0; layout(); return; }
        for (Item it : bar) if (Ui.in(mx, my, it.x, it.y, it.w, 18)) { use(it, mx); return; }
        if (prevW > 0 && mx > wx + ww - prevW - 8) {
            if (place() && my < wy + HEAD + 26) { yaw = (float) Math.floor((yaw + 1) / 90) * 90 + 90; touched = System.currentTimeMillis(); return; }
            if (place() && movable()) { moving = true; dragX = dragY = 0; touched = System.currentTimeMillis(); } else turning = true;
            return;
        }
        if (my < gridY || my >= wy + wh - FOOT) return;
        if (lands()) { clickCountry(mx, my); return; }
        if (place()) { clickRow(mx, my); return; }
        List<Def> l = CosLibrary.of(cat);
        for (int i = 0; i <= l.size(); i++) if (Ui.in(mx, my, gx + i % cols * (cw + GAP), gridY + i / cols * (ch + GAP) - (int) scroll, cw, ch)) {
            Def d = i == 0 ? null : l.get(i - 1);
            if (d != null && d.key().equals(dev.pvputils.cos.Capes.KEY) && dev.pvputils.cos.Capes.own(c().capeOwn) == null) { ModConfig.save(); client.setScreen(new CapeScreen(this)); return; }
            Cosmetics.pick(cat, d == null || d.key().equals(Cosmetics.pick(cat)) ? null : d.key());
            if (d != null && d.friend() && Cosmetics.friends().isEmpty()) hint("Noch kein Kumpel eingetragen: Bis dahin wird dein eigener Skin benutzt.");
            ModConfig.save(); return;
        }
    }

    private void use(Item it, double mx) {
        switch (it.id) {
            case SIZE -> { sliding = true; slide(mx); return; }
            case HUE -> { hueing = true; slide(mx); return; }
            case MODE -> Cosmetics.mode(cat, (Cosmetics.mode(cat) + 1) % 3);
            case FLY -> CosRender.flyView = !CosRender.flyView;
            case LAND -> { landing = !lands(); scroll = 0; search = ""; }
            case SEARCH -> { return; }
            case PLACE -> { placing = !place(); scroll = 0; touched = 0; }
            case RESET -> Cosmetics.unplace(cat);
            case FIRST -> c().cosFirst = (c().cosFirst + 1) % 3;
            case ELYTRA -> { c().cosElytra = (c().cosElytra + 1) % 3; hint(new String[]{"Elytra bleibt, wie sie ist.", "Mit Elytra siehst du deine Flügel (ohne Flügel den Umhang).", "Mit Elytra breitet sich dein Umhang beim Fliegen aus."}[c().cosElytra]); }
            case TOTEM_GUI -> c().cosTotemGui = !c().cosTotemGui;
            case WEAPON_FOR -> c().cosWeaponFor = (c().cosWeaponFor + 1) % 3;
            case FRIEND -> {
                if (removable(it.arg) && mx > it.x + it.w - 14) { c().cosFriends.remove(it.arg); c().cosFriendOf.values().removeIf(it.arg::equals); }
                else { Cosmetics.friendOf(cat, it.arg); if (CosSkins.state(it.arg) == CosSkins.State.MISSING) hint("Skin von " + it.arg + " nicht gefunden. Stimmt der Name?"); }
            }
            case CAPES -> { ModConfig.save(); client.setScreen(new CapeScreen(this)); return; }
            case ADD -> { typing = true; return; }
            case FOLDER -> { try { java.nio.file.Files.createDirectories(CosSkins.FOLDER); net.minecraft.util.Util.getOperatingSystem().open(CosSkins.FOLDER); CosSkins.reload(); hint("Skin-Bild (64x64 PNG) in den Ordner legen, dann erscheint es hier."); } catch (Exception e) { hint("Ordner: config/pvputils-skins"); } return; }
        }
        ModConfig.save(); layout();
    }

    /** Bild hineingezogen = neuer Umhang. */
    @Override public void onFilesDropped(List<java.nio.file.Path> files) { CapeScreen s = new CapeScreen(this); client.setScreen(s); s.onFilesDropped(files); }

    private void addFriend() {
        typing = false; String n = input.trim(); input = "";
        if (n.isEmpty()) return;
        if (!CosSkins.validName(n)) { hint("Das ist kein gültiger Minecraft-Name."); return; }
        c().cosFriends.removeIf(n::equalsIgnoreCase); c().cosFriends.add(n); Cosmetics.friendOf(cat, n); CosSkins.state(n);
        while (c().cosFriends.size() > 30) c().cosFriends.removeFirst();
        ModConfig.save(); layout();
    }

    private void slide(double mx) {
        if (slider >= 0) { int max = slider < 3 ? Cosmetics.MOVE : Cosmetics.TURN, st = slider < 3 ? 2 : 5; Cosmetics.place(cat, slider, (int) Math.round(((mx - rowX(slider) - 21) / (rowW() - 42) * 2 - 1) * max / st) * st); }
        for (Item it : bar) {
            if (sliding && it.id == Ctl.SIZE) Cosmetics.size(cat, Math.round(50 + 110 * (float) Math.max(0, Math.min(1, (mx - it.x - 36) / 50))));
            if (hueing && it.id == Ctl.HUE) Cosmetics.color(cat, hue((float) Math.max(0, Math.min(1, (mx - it.x) / 90))));
        }
    }

    @Override public boolean mouseDragged(Click click, double dx, double dy) { if (turning) { yaw += (float) dx * 1.1f; touched = System.currentTimeMillis(); } if (moving) drag(dx, dy); slide(click.x()); return true; }
    @Override public boolean mouseReleased(Click click) { if (sliding || hueing || moving || slider >= 0) ModConfig.save(); turning = sliding = hueing = moving = false; slider = -1; return true; }
    @Override public boolean mouseScrolled(double mx, double my, double h, double v) { if (mx < wx + navW + 4) navScroll -= v * 20; else scroll -= v * 32; return true; }

    @Override
    public boolean keyPressed(KeyInput in) {
        if (lands() && !typing) {
            if (in.key() == 259) { if (!search.isEmpty()) search = in.hasCtrlOrCmd() ? "" : search.substring(0, search.length() - 1); scroll = 0; return true; }
            if (in.key() == 256) { if (search.isEmpty()) landing = false; else search = ""; scroll = 0; return true; }
            if (in.key() == 257 || in.key() == 335) { style(() -> { layout(); if (!found().isEmpty()) clickCountry(gx + 5, gridY + 5 - scroll); }); return true; }
            if (in.key() >= 32 && in.key() <= 162) return true;
        }
        if (typing) {
            if (in.key() == 259) { if (!input.isEmpty()) input = in.hasCtrlOrCmd() ? "" : input.substring(0, input.length() - 1); }
            else if (in.key() == 257 || in.key() == 335) style(this::addFriend);
            else if (in.key() == 256) { typing = false; input = ""; }
            else if (in.hasCtrlOrCmd() && in.key() == 86) input = clean(client.keyboard.getClipboard());
            return true;
        }
        return super.keyPressed(in);
    }
    private static String clean(String s) { s = s.replaceAll("[^A-Za-z0-9_]", ""); return s.length() > 16 ? s.substring(0, 16) : s; }
    @Override public boolean charTyped(CharInput in) { if (typing) input = clean(input + Character.toString(in.codepoint())); else if (lands() && search.length() < 24 && (Character.isLetter(in.codepoint()) || in.codepoint() == ' ')) { search += Character.toString(in.codepoint()); scroll = 0; } return true; }

    @Override public void close() { CosRender.flyView = false; ModConfig.save(); client.setScreen(parent); }
    @Override public boolean shouldPause() { return false; }

    // Für den automatischen Test
    public void testCat(Cat k) { cat = k; scroll = 0; layout(); }
    public void testYaw(float y) { yaw = y; touched = System.currentTimeMillis() + 60_000; }
    public void testLand(boolean on) { landing = on; search = ""; layout(); }
    public int[] testCountry(int k) { style(this::layout); int w = gw / landCols(); return new int[]{gx + k % landCols() * w + w / 2, gridY + k / landCols() * LH - (int) scroll + LH / 2}; }
    public void testPlace(boolean on) { placing = on; touched = 0; layout(); }
    /** Mitte von Regler i, Breite, und Mitte der Vorschau */
    public int[] testRow(int i) { style(this::layout); return new int[]{rowX(i) + rowW() / 2, rowY(i) + 18, rowW(), wx + ww - prevW / 2 - 8, wy + wh / 2}; }
    public void testScroll(double v) { scroll = v; }
    /** Mitte vom Bedienelement bzw. von Karte i (0 = Nichts) */
    public int[] testBar(String id, String arg) { style(this::layout); for (Item it : bar) if (it.id.name().equals(id) && (arg == null || arg.equals(it.arg))) return new int[]{it.x + it.w / 2, it.y + 8, it.w}; return null; }
    public int[] testCard(int i) { style(this::layout); return new int[]{gx + i % cols * (cw + GAP) + cw / 2, gridY + i / cols * (ch + GAP) - (int) scroll + ch / 2}; }
}
