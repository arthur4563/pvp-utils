package dev.pvputils.screen;

import dev.pvputils.config.ModConfig;
import dev.pvputils.play.Waypoints;
import dev.pvputils.play.Waypoints.Point;
import dev.pvputils.ui.ColorWheel;
import dev.pvputils.ui.Ui;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Style;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;

/** Wegpunkte: links die Liste, rechts alles zum Einstellen. */
public class WaypointScreen extends Screen {
    private static final int HEAD = 34, FOOT = 18, ROW = 25, PREVIEW = 46;
    private final Screen parent; private int wx, wy, ww, wh, lw, ex, ew, top, bottom; private double scroll, listScroll; private Point sel; private boolean sure; private String hint = ""; private long hintUntil;
    private final List<Setting> rows = new ArrayList<>(); private Setting active; private ColorWheel wheel;
    public WaypointScreen(Screen parent, Point select) { super(Text.literal("Wegpunkte")); this.parent = parent; sel = select; if (sel == null) for (Point p : list()) { sel = p; break; } build(); }
    private static ModConfig c() { return ModConfig.get(); }
    private int tw(String s) { return textRenderer.getWidth(s); }
    @Override protected void init() { wheel = null; ww = Math.min(width - 12, 640); wh = Math.min(height - 12, 420); wx = (width - ww) / 2; wy = (height - wh) / 2; lw = Math.max(112, ww * 36 / 100); ex = wx + 10 + lw + 10; ew = wx + ww - 10 - ex; top = wy + HEAD + 4; bottom = wy + wh - FOOT; }

    /** Erst die von hier (nächster zuerst), dann die aus anderen Welten */
    private static List<Point> list() {
        List<Point> l = new ArrayList<>(Waypoints.all()); l.sort((a, b) -> { boolean x = Waypoints.here(a), y = Waypoints.here(b); return x != y ? x ? -1 : 1 : x ? Double.compare(Waypoints.distance(a), Waypoints.distance(b)) : (a.world + a.name).compareTo(b.world + b.name); }); return l;
    }

    // ------------------------------------------------------------ Einstellungen vom gewählten Wegpunkt

    /** Zahlenfeld für eine Koordinate; Mausrad = ±0,1 (mit Shift ±1) */
    private static final class Num extends Setting.TextInput {
        private final String[] buf; final DoubleSupplier get; final DoubleConsumer set;
        private Num(String l, String d, String[] buf, DoubleSupplier get, DoubleConsumer set) {
            super(l, d, "0", () -> buf[0] != null ? buf[0] : text(get.getAsDouble()), s -> { s = s.replace(',', '.'); if (!s.matches("-?\\d{0,8}(\\.\\d{0,2})?")) return; buf[0] = s; try { set.accept(Double.parseDouble(s)); } catch (NumberFormatException ignored) {} }); this.buf = buf; this.get = get; this.set = set;
        }
        static String text(double v) { return String.format(Locale.ROOT, "%.2f", v).replaceAll("\\.?0+$", ""); }
        void step(double v) { buf[0] = null; set.accept(Math.round((get.getAsDouble() + v) * 100) / 100.); }
        @Override protected int fw(int w) { return Math.min(80, w * 2 / 5); } @Override protected int max() { return 12; }
        @Override public void unfocus() { super.unfocus(); buf[0] = null; }
        @Override public boolean key(int key, boolean ctrl) { boolean r = super.key(key, ctrl); if (r && (key == 257 || key == 335)) buf[0] = null; return r; }
    }
    private void build() {
        rows.clear(); active = null; sure = false; scroll = 0; Point p = sel; if (p == null) return;
        rows.add(new Setting.TextInput("Name", "Steht über dem Wegpunkt", "Name", () -> p.name, v -> p.name = v) { @Override protected int max() { return 32; } });
        rows.add(new Setting.Cycle("Form", "Wie der Wegpunkt aussieht", Waypoints.FORMS, () -> p.form, v -> p.form = v));
        rows.add(new Setting.Wheel("Farbe", "Alle Farben im Farbkreis", () -> p.color, (x, y) -> { int h = ColorWheel.H, py = y + Setting.H + h <= wy + wh - 4 ? y + Setting.H - 2 : Math.max(wy + 4, Math.min(y - h, wy + wh - h - 4)); wheel = new ColorWheel(Math.max(wx + 4, x - ColorWheel.W), py, () -> p.color, v -> p.color = v & 0xFFFFFF); }));
        rows.add(new Setting.Slider("Größe", "Ab 1 Pixel, kaum zu sehen", 1, 64, () -> p.size, v -> p.size = v, v -> v + " px"));
        rows.add(new Setting.Button("Mini-Punkt", "Kleiner roter Punkt, den man kaum sieht", "Machen", true, p::mini));
        rows.add(new Setting.Slider("Deckkraft", "Wie kräftig er ist", 5, 100, () -> p.alpha, v -> p.alpha = v, v -> v + " %"));
        rows.add(new Setting.Toggle("Umriss", "Dunkler Rand, damit man ihn überall sieht", () -> p.outline, v -> p.outline = v));
        rows.add(new Setting.Toggle("Name zeigen", "Text über dem Wegpunkt", () -> p.label, v -> p.label = v));
        rows.add(new Setting.Toggle("Entfernung zeigen", "Wie weit er weg ist", () -> p.dist, v -> p.dist = v));
        rows.add(new Setting.Slider("Textgröße", "Größe von Name und Entfernung", 50, 200, () -> p.text, v -> p.text = v / 5 * 5, v -> v + " %"));
        rows.add(new Setting.Toggle("Text-Hintergrund", "Dunkles Feld hinter dem Text", () -> p.back, v -> p.back = v));
        rows.add(new Setting.Toggle("Durch Wände", "Aus = nur wenn kein Block davor ist", () -> p.walls, v -> p.walls = v));
        rows.add(new Setting.Toggle("In der Ferne kleiner", "Sonst immer gleich groß", () -> p.shrink, v -> p.shrink = v));
        rows.add(new Setting.Toggle("Lichtstrahl", "Strahl nach oben wie beim Leuchtfeuer", () -> p.beam, v -> p.beam = v));
        rows.add(new Setting.Slider("Sichtweite", "Nur bis zu dieser Entfernung zeigen", 0, 100, () -> p.range / 10, v -> p.range = v * 10, v -> v == 0 ? "immer" : v * 10 + " m"));
        rows.add(new Setting.Slider("Nah ausblenden", "Weg, wenn du näher dran bist", 0, 50, () -> p.near, v -> p.near = v, v -> v == 0 ? "nie" : v + " m"));
        rows.add(new Num("X", "Mausrad = ±0,1, mit Shift ±1", new String[1], () -> p.x, v -> p.x = v)); rows.add(new Num("Y (Höhe)", "Mausrad = ±0,1, mit Shift ±1", new String[1], () -> p.y, v -> p.y = v)); rows.add(new Num("Z", "Mausrad = ±0,1, mit Shift ±1", new String[1], () -> p.z, v -> p.z = v));
        rows.add(new Setting.Button("Für neue Wegpunkte", "Neue sehen dann auch so aus", "Merken", false, () -> { Waypoints.fresh().look(p); say("Neue Wegpunkte sehen jetzt so aus"); }));
        rows.add(new Setting.Button("Für alle", "Dieses Aussehen bei allen übernehmen", "Übernehmen", false, () -> { for (Point q : Waypoints.all()) q.look(p); say("Alle Wegpunkte sehen jetzt so aus"); }));
        rows.getLast().noLine = true;
    }
    private void select(Point p) { if (p == sel) return; sel = p; build(); }
    private void added(Point p, String no) { if (p == null) { say(no); return; } select(p); listScroll = 0; say(p.name + " gesetzt"); }
    private void say(String s) { hint = s; hintUntil = System.currentTimeMillis() + 4000; }

    // ------------------------------------------------------------ Zeichnen

    @Override public void renderBackground(DrawContext ctx, int mx, int my, float delta) { if (client.world == null) { super.renderBackground(ctx, mx, my, delta); return; } if (Math.floorMod(c().menuStyle, 3) > 0) applyBlur(ctx); ctx.fill(0, 0, width, height, 0x40000000); }
    private void style(Runnable r) {
        int st = Math.floorMod(c().menuStyle, 3); boolean light = st == 1; Ui.smoothActive = c().smoothFont; Ui.light = light; Ui.accentOverride = st == 2 ? c().darkGlassColor & 0xFFFFFF : ModConfig.LILA; Ui.TEXT = light ? 0xFF1C1B22 : Ui.TEXT_DEFAULT; Ui.MUTED = light ? 0xFF5F6070 : 0xFFB9B4CC; Ui.OFF = light ? 0xFFC9C9D2 : Ui.OFF_DEFAULT;
        try { r.run(); } finally { Ui.smoothActive = false; Ui.light = false; Ui.accentOverride = 0; Ui.TEXT = Ui.TEXT_DEFAULT; Ui.MUTED = Ui.MUTED_DEFAULT; Ui.OFF = Ui.OFF_DEFAULT; }
    }
    @Override public void render(DrawContext ctx, int mx, int my, float delta) { super.render(ctx, mx, my, delta); style(() -> { boolean over = wheel != null && wheel.inside(mx, my); draw(ctx, over ? -999 : mx, over ? -999 : my); if (wheel != null) { ctx.createNewRootLayer(); wheel.render(ctx, textRenderer, mx, my, Ui.light ? 0xFFF8F7FC : 0xFF1A1822); } }); }

    private int[] done() { int w = tw("Fertig") + 16; return new int[]{wx + ww - 10 - w, w}; }
    private int[] look() { int w = tw("+ Blickpunkt") + 14, x = done()[0]; return new int[]{x - 6 - w, w}; }
    private int[] here() { int w = tw("+ Hier") + 16, x = look()[0]; return new int[]{x - 6 - w, w}; }
    private int[] delete() { int w = Math.max(tw("Löschen"), tw("Sicher?")) + 14; return new int[]{ex + ew - w, w}; }
    private int rowsTop() { return top + PREVIEW + 6; }
    private int rowsBottom() { return bottom - 22; }

    private void draw(DrawContext ctx, int mx, int my) {
        Ui.shadow(ctx, wx, wy, ww, wh, 12, 10, 0x60); Ui.box(ctx, wx, wy, ww, wh, Ui.light ? 0xD8F4F3F9 : 0xDC181622, Ui.light ? 0x99FFFFFF : 0x33A78BFA, 12);
        int[] d = done(), k = look(), h = here(); String title = "Wegpunkte"; if (h[0] - wx - 18 > 80) ctx.drawText(textRenderer, c().smoothFont ? Text.literal(title).setStyle(Style.EMPTY.withFont(Ui.bigFont())) : Text.literal(title), wx + 12, wy + 12, Ui.TEXT, false);
        Ui.button(ctx, textRenderer, d[0], wy + 8, d[1], 17, "Fertig", Ui.in(mx, my, d[0], wy + 8, d[1], 17), true); Ui.button(ctx, textRenderer, k[0], wy + 8, k[1], 17, "+ Blickpunkt", Ui.in(mx, my, k[0], wy + 8, k[1], 17), false); Ui.button(ctx, textRenderer, h[0], wy + 8, h[1], 17, "+ Hier", Ui.in(mx, my, h[0], wy + 8, h[1], 17), false);
        list(ctx, mx, my); editor(ctx, mx, my); boolean s = System.currentTimeMillis() < hintUntil; String key = dev.pvputils.PvpUtilsClient.wayKey == null || dev.pvputils.PvpUtilsClient.wayKey.isUnbound() ? "" : dev.pvputils.PvpUtilsClient.wayKey.getBoundKeyLocalizedText().getString();
        ctx.drawText(textRenderer, Setting.fit(s ? hint : !c().wayEnabled ? "Wegpunkte sind gerade aus (Menü → Wegpunkte)." : key.isEmpty() ? "Nur du siehst die Wegpunkte." : "Taste " + key + " = hier setzen, beim Schleichen da, wo du hinschaust.", ww - 24), wx + 12, wy + wh - 13, s ? Ui.accent() : Ui.MUTED, false);
    }
    private void list(DrawContext ctx, int mx, int my) {
        int x = wx + 10; List<Point> l = list(); listScroll = Math.max(0, Math.min(Math.max(0, l.size() * ROW - (bottom - top)), listScroll));
        if (l.isEmpty()) { int y = top + 4; for (var part : textRenderer.wrapLines(Text.literal("Noch keine Wegpunkte. „+ Hier“ setzt einen, wo du stehst. „+ Blickpunkt“ setzt ihn genau auf die Stelle, die du anschaust."), lw - 8)) { ctx.drawText(textRenderer, part, x + 2, y, Ui.MUTED, false); y += 11; } return; }
        ctx.enableScissor(x - 1, top, x + lw + 1, bottom); float g = Ui.guiScale();
        for (int i = 0; i < l.size(); i++) {
            Point p = l.get(i); int y = top + i * ROW - (int) listScroll; if (y + ROW <= top || y >= bottom) continue; boolean here = Waypoints.here(p), hov = my >= top && my < bottom && Ui.in(mx, my, x, y, lw, ROW - 3);
            if (p == sel) { Ui.roundHi(ctx, x, y, lw, ROW - 3, 7, Ui.withAlpha(Ui.accent(), Ui.light ? 0x38 : 0x48)); Ui.roundHi(ctx, x + 1, y + 5, 2.5f, ROW - 13, 1.25f, Ui.accent()); } else Ui.box(ctx, x, y, lw, ROW - 3, Ui.fieldBg(hov), Ui.fieldBorder(), 7);
            Point q = new Point(); q.color = p.color; q.form = p.form; q.size = Math.round(Math.max(4, Math.min(12 * g, p.size))); q.label = q.dist = false; q.outline = p.outline; q.alpha = here ? 100 : 45; Waypoints.draw(ctx, q, (x + 11) * g, (y + 11) * g, "", 1, false, 1);
            int tx = x + 22, room = lw - 22 - 28; ctx.drawText(textRenderer, Setting.fit(p.name.isBlank() ? "(ohne Name)" : p.name, room), tx, y + 3, here ? Ui.TEXT : Ui.MUTED, false);
            ctx.drawText(textRenderer, Setting.fit(here ? Waypoints.meters(Waypoints.distance(p)) + " · " + (int) Math.floor(p.x) + " " + (int) Math.floor(p.y) + " " + (int) Math.floor(p.z) : p.world.equals(Waypoints.world()) ? dim(p.dim) : p.world, room), tx, y + 12, Ui.MUTED, false); Ui.toggle(ctx, x + lw - 26, y + 5, p.on);
        }
        ctx.disableScissor();
    }
    private static String dim(String d) { return switch (d) { case "minecraft:overworld" -> "Oberwelt"; case "minecraft:the_nether" -> "Nether"; case "minecraft:the_end" -> "Ende"; default -> d.substring(d.indexOf(':') + 1); }; }
    private void editor(DrawContext ctx, int mx, int my) {
        if (sel != null && !Waypoints.all().contains(sel)) { sel = null; build(); }
        if (sel == null) { Ui.box(ctx, ex, top, ew, bottom - top, Ui.light ? 0xB8FFFFFF : 0x12FFFFFF, Ui.fieldBorder(), 9); String t = Setting.fit("Setz einen Wegpunkt oder wähl links einen aus", ew - 16); ctx.drawText(textRenderer, t, ex + (ew - tw(t)) / 2, (top + bottom) / 2 - 4, Ui.MUTED, false); return; }
        // Vorschau auf dunkel und auf hell
        float g = Ui.guiScale(); int half = ew / 2; Ui.roundHi(ctx, ex, top, half, PREVIEW, 9, 0xFF1C2330, 1 | 4); Ui.roundHi(ctx, ex + half, top, ew - half, PREVIEW, 9, 0xFF8FB8F0, 2 | 8);
        ctx.enableScissor(ex, top, ex + ew, top + PREVIEW); for (int i = 0; i < 2; i++) { boolean text = sel.label || sel.dist; Waypoints.draw(ctx, sel, (ex + half * (i + .5f)) * g, (top + (text ? Math.min(PREVIEW - 12, 32) : PREVIEW / 2f)) * g, Waypoints.here(sel) ? Waypoints.meters(Waypoints.distance(sel)) : "120 m", 1, true, 1); } ctx.disableScissor();
        int y0 = rowsTop(), y1 = rowsBottom(), full = rows.size() * Setting.H; scroll = Math.max(0, Math.min(Math.max(0, full - (y1 - y0)), scroll)); Ui.box(ctx, ex, y0, ew, y1 - y0, Ui.light ? 0xC7FFFFFF : 0x12FFFFFF, Ui.fieldBorder(), 9);
        ctx.enableScissor(ex, y0 + 1, ex + ew, y1 - 1); for (int i = 0; i < rows.size(); i++) { int y = y0 + i * Setting.H - (int) scroll; if (y + Setting.H <= y0 || y >= y1) continue; boolean in = my >= y0 && my < y1; rows.get(i).render(ctx, ex + 9, y, ew - 20, in ? mx : -999, in ? my : -999); } ctx.disableScissor();
        if (full > y1 - y0) { int bh = Math.max(14, (y1 - y0) * (y1 - y0) / full); Ui.roundHi(ctx, ex + ew - 5, y0 + 2 + (y1 - y0 - 4 - bh) * (float) (scroll / (full - (y1 - y0))), 2.5f, bh, 1.25f, 0x60808080); }
        int[] q = delete(); Ui.button(ctx, textRenderer, q[0], bottom - 18, q[1], 17, sure ? "Sicher?" : "Löschen", Ui.in(mx, my, q[0], bottom - 18, q[1], 17), sure);
        ctx.drawText(textRenderer, Setting.fit(Waypoints.here(sel) ? "Hier in dieser Welt" : sel.world + " · " + dim(sel.dim), ew - q[1] - 12), ex + 4, bottom - 13, Ui.MUTED, false);
    }

    // ------------------------------------------------------------ Eingabe

    @Override public boolean mouseClicked(Click k, boolean dbl) { if (k.button() != 0) return true; style(() -> click(k.x(), k.y())); return true; }
    private void click(double mx, double my) {
        if (wheel != null) { if (!wheel.inside(mx, my) || wheel.click(mx, my)) { wheel = null; Waypoints.save(); } return; }
        rows.forEach(Setting::unfocus); active = null; int[] d = done(), k = look(), h = here(); boolean was = sure; sure = false;
        if (Ui.in(mx, my, d[0], wy + 8, d[1], 17)) { close(); return; }
        if (Ui.in(mx, my, h[0], wy + 8, h[1], 17)) { added(Waypoints.addHere(), "Es gibt schon " + Waypoints.MAX + " Wegpunkte"); return; }
        if (Ui.in(mx, my, k[0], wy + 8, k[1], 17)) { added(Waypoints.addLook(), "Kein Block in Sicht"); return; }
        if (Ui.in(mx, my, wx + 10, top, lw, bottom - top)) { List<Point> l = list(); int i = (int) ((my - top + (int) listScroll) / ROW); if (i >= 0 && i < l.size()) { if (mx >= wx + 10 + lw - 28) { l.get(i).on = !l.get(i).on; Waypoints.save(); } else select(l.get(i)); } return; }
        if (sel == null) return; int[] q = delete();
        if (Ui.in(mx, my, q[0], bottom - 18, q[1], 17)) { if (!was) { sure = true; return; } String n = sel.name; Waypoints.all().remove(sel); Waypoints.save(); sel = null; for (Point p : list()) { sel = p; break; } build(); say(n + " gelöscht"); return; }
        if (Ui.in(mx, my, ex, rowsTop(), ew, rowsBottom() - rowsTop())) { int i = (int) ((my - rowsTop() + (int) scroll) / Setting.H); if (i >= 0 && i < rows.size()) { Setting s = rows.get(i); if (s.click(mx, my, ex + 9, rowsTop() + i * Setting.H - (int) scroll, ew - 20)) { if (wheel == null) active = s; Waypoints.save(); } } }
    }
    @Override public boolean mouseDragged(Click k, double dx, double dy) { if (wheel != null) wheel.drag(k.x(), k.y()); else if (active != null) active.drag(k.x(), ex + 9, ew - 20); return true; }
    @Override public boolean mouseReleased(Click k) { if (wheel != null) wheel.release(); if (active != null) active.release(); active = null; Waypoints.save(); return true; }
    @Override public boolean mouseScrolled(double mx, double my, double h, double v) {
        if (wheel != null) return true; if (mx < ex) { listScroll -= v * 20; return true; }
        int i = (int) ((my - rowsTop() + (int) scroll) / Setting.H); if (sel != null && mx > ex + ew - 100 && my >= rowsTop() && my < rowsBottom() && i >= 0 && i < rows.size() && rows.get(i) instanceof Num n) { n.step(Math.signum(v) * (client.isShiftPressed() ? 1 : .1)); return true; }
        scroll -= v * 20; return true;
    }
    @Override public boolean keyPressed(KeyInput in) {
        if (wheel != null) { if (in.key() == 256) { wheel = null; Waypoints.save(); } return true; }
        for (Setting s : rows) if (s.key(in.key(), in.hasCtrlOrCmd())) { Waypoints.save(); return true; } return super.keyPressed(in);
    }
    @Override public boolean charTyped(CharInput in) { for (Setting s : rows) if (s.chr(Character.toString(in.codepoint()))) { Waypoints.save(); return true; } return super.charTyped(in); }
    @Override public void close() { Waypoints.save(); client.setScreen(parent); }
    @Override public boolean shouldPause() { return false; }

    /** Für Tests: gewählter Wegpunkt, Mitte vom Bedienelement einer Zeile (scrollt hin), Knöpfe */
    public Point testSel() { return sel; } public ColorWheel testWheel() { return wheel; }
    public int[] testRow(String label, int fromRight) { for (int i = 0; i < rows.size(); i++) if (rows.get(i).label.equals(label)) { scroll = Math.max(0, Math.min(Math.max(0, rows.size() * Setting.H - (rowsBottom() - rowsTop())), i * Setting.H - 40)); return new int[]{ex + 9 + ew - 20 - fromRight, rowsTop() + i * Setting.H - (int) scroll + 12}; } return null; }
    public int[] testButton(String n) { int[][] o = {null}; style(() -> o[0] = switch (n) { case "hier" -> here(); case "blick" -> look(); case "fertig" -> done(); default -> delete(); }); int[] r = o[0]; return new int[]{r[0] + r[1] / 2, n.equals("weg") ? bottom - 10 : wy + 16}; }
    public int[] testList(int i) { return new int[]{wx + 40, top + i * ROW - (int) listScroll + 10}; }
}
