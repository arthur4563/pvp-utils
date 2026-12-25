package dev.pvputils.screen;

import dev.pvputils.config.ModConfig;
import dev.pvputils.cos.Capes;
import dev.pvputils.cos.CosRender;
import dev.pvputils.ui.Ui;
import dev.pvputils.util.Pick;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.nio.file.Path;
import java.util.List;

/** Cape-Manager: eigene Bilder hinzufügen, zuschneiden, anziehen und löschen. */
public class CapeScreen extends Screen {
    private static final int HEAD = 34, FOOT = 18, GAP = 7;
    private final Screen parent; private int wx, wy, ww, wh, cols, cw, ch, side, gridY; private double scroll; private String hint = "", sel, sure; private long hintUntil; private int slider = -1; private boolean turning; private float yaw = 200; private long touched;
    public CapeScreen(Screen parent) { super(Text.literal("Cape-Manager")); this.parent = parent; sel = ModConfig.get().capeOwn.isEmpty() ? null : ModConfig.get().capeOwn; }
    private static ModConfig c() { return ModConfig.get(); }
    private int tw(String s) { return textRenderer.getWidth(s); }
    @Override protected void init() { ww = Math.min(width - 12, 640); wh = Math.min(height - 12, 400); wx = (width - ww) / 2; wy = (height - wh) / 2; side = Math.max(132, Math.min(190, ww * 3 / 10)); int gw = ww - side - 26; cols = Math.max(2, gw / 72); cw = (gw - (cols - 1) * GAP) / cols; ch = cw * 8 / 5 + 4; gridY = wy + HEAD + 4; }

    @Override public void renderBackground(DrawContext ctx, int mx, int my, float delta) { if (client.world == null) { super.renderBackground(ctx, mx, my, delta); return; } if (Math.floorMod(c().menuStyle, 3) > 0) applyBlur(ctx); ctx.fill(0, 0, width, height, 0x40000000); }
    private void style(Runnable r) {
        int st = Math.floorMod(c().menuStyle, 3); boolean light = st == 1; Ui.smoothActive = c().smoothFont; Ui.light = light; Ui.accentOverride = st == 2 ? c().darkGlassColor & 0xFFFFFF : ModConfig.LILA; Ui.TEXT = light ? 0xFF1C1B22 : Ui.TEXT_DEFAULT; Ui.MUTED = light ? 0xFF5F6070 : 0xFFB9B4CC;
        try { r.run(); } finally { Ui.smoothActive = false; Ui.light = false; Ui.accentOverride = 0; Ui.TEXT = Ui.TEXT_DEFAULT; Ui.MUTED = Ui.MUTED_DEFAULT; }
    }
    @Override public void render(DrawContext ctx, int mx, int my, float delta) { super.render(ctx, mx, my, delta); style(() -> draw(ctx, mx, my)); }

    // Knöpfe im Kopf: {x, Breite}
    private int[] done() { int w = tw("Fertig") + 16; return new int[]{wx + ww - 10 - w, w}; }
    private int[] folder() { int w = tw("Ordner") + 14, x = done()[0]; return new int[]{x - 6 - w, w}; }
    private int[] add() { int w = tw("+ Bild hinzufügen") + 16, x = folder()[0]; return new int[]{x - 6 - w, w}; }
    private int px() { return wx + ww - side - 8; }
    private static String title(String n) { int i = n.lastIndexOf('.'); return i > 0 ? n.substring(0, i) : n; }
    private static final String[] ROWS = {"Zoom", "Seite", "Höhe"};
    private int rowY(int i) { return wy + wh - FOOT - 100 + i * 17; }
    private int barX() { return px() + 38; } private int barW() { return side - 38 - 34; }
    private boolean cut() { return sel != null && !Capes.template(sel); }

    private void draw(DrawContext ctx, int mx, int my) {
        Ui.shadow(ctx, wx, wy, ww, wh, 12, 10, 0x60); Ui.box(ctx, wx, wy, ww, wh, Ui.light ? 0xD8F4F3F9 : 0xDC181622, Ui.light ? 0x99FFFFFF : 0x33A78BFA, 12);
        ctx.drawText(textRenderer, c().smoothFont ? Text.literal("Cape-Manager").setStyle(Style.EMPTY.withFont(Ui.bigFont())) : Text.literal("Cape-Manager"), wx + 12, wy + 12, Ui.TEXT, false);
        int[] d = done(), f = folder(), a = add(); Ui.button(ctx, textRenderer, d[0], wy + 8, d[1], 17, "Fertig", Ui.in(mx, my, d[0], wy + 8, d[1], 17), true); Ui.button(ctx, textRenderer, f[0], wy + 8, f[1], 17, "Ordner", Ui.in(mx, my, f[0], wy + 8, f[1], 17), false); Ui.button(ctx, textRenderer, a[0], wy + 8, a[1], 17, "+ Bild hinzufügen", Ui.in(mx, my, a[0], wy + 8, a[1], 17), true);
        List<String> l = Capes.list(); if (sel != null && !l.contains(sel)) sel = null; int bottom = wy + wh - FOOT, rows = (l.size() + cols - 1) / cols; scroll = Math.max(0, Math.min(Math.max(0, rows * (ch + GAP) - GAP - (bottom - gridY)), scroll)); int gx = wx + 10, gw = ww - side - 26;
        if (l.isEmpty()) {
            int h = Math.min(120, bottom - gridY); Ui.box(ctx, gx, gridY, gw, h, Ui.fieldBg(Ui.in(mx, my, gx, gridY, gw, h)), Ui.fieldBorder(), 10); String[] t = {"Zieh ein Bild hier hinein", "PNG oder JPG, jede Größe", "oder oben auf „+ Bild hinzufügen“"};
            for (int i = 0; i < 3; i++) { String s = Setting.fit(t[i], gw - 12); ctx.drawText(textRenderer, s, gx + (gw - tw(s)) / 2, gridY + h / 2 - 18 + i * 13, i == 0 ? Ui.TEXT : Ui.MUTED, false); }
        }
        ctx.enableScissor(gx - 1, gridY, gx + gw + 1, bottom);
        for (int i = 0; i < l.size(); i++) {
            int x = gx + i % cols * (cw + GAP), y = gridY + i / cols * (ch + GAP) - (int) scroll; if (y + ch <= gridY || y >= bottom) continue; String n = l.get(i); boolean hov = my >= gridY && my < bottom && Ui.in(mx, my, x, y, cw, ch), on = Capes.worn(n);
            Ui.box(ctx, x, y, cw, ch, 0xFF1C1A27, n.equals(sel) || hov ? Ui.accent() : Ui.fieldBorder(), 8); Identifier id = Capes.own(n);
            int ih = ch - 20, iw = ih * 5 / 8; if (iw > cw - 8) { iw = cw - 8; ih = iw * 8 / 5; } if (id != null) ctx.drawTexture(RenderPipelines.GUI_TEXTURED, id, x + (cw - iw) / 2, y + 3 + (ch - 20 - ih) / 2, 8, 8, iw, ih, 80, 128, 512, 256);
            Ui.roundHi(ctx, x + 1, y + ch - 16, cw - 2, 15, 7, on ? Ui.accent() : 0xC0100E18, 4 | 8); String s = Setting.fit(title(n), cw - 8); ctx.drawText(textRenderer, s, x + (cw - tw(s)) / 2, y + ch - 12, on ? Ui.textOn(Ui.accent()) : 0xFFEDEBF5, false);
        }
        ctx.disableScissor(); side(ctx, mx, my); boolean h = System.currentTimeMillis() < hintUntil;
        ctx.drawText(textRenderer, Setting.fit(h ? hint : "Klick = anziehen. " + (c().syncShare ? "Andere mit der Mod sehen deinen Umhang auch, also nur passende Bilder nehmen." : "Teilen ist aus, nur du siehst ihn."), ww - 24), wx + 12, wy + wh - 13, h ? Ui.accent() : Ui.MUTED, false);
    }

    private void side(DrawContext ctx, int mx, int my) {
        int x = px(), y = gridY, bottom = wy + wh - FOOT, hh = (sel == null ? bottom : rowY(0) - 6) - y; Ui.box(ctx, x, y, side, hh, 0xFF1C1A27, Ui.fieldBorder(), 9); Identifier id = sel == null ? null : Capes.own(sel);
        if (id == null) { for (var part : textRenderer.wrapLines(Text.literal("Hier siehst du deinen Umhang, sobald du ein Bild auswählst."), side - 20)) { ctx.drawText(textRenderer, part, x + 10, y += 11, 0xFFB9B4CC, false); } return; }
        if (!turning && System.currentTimeMillis() - touched > 2500) yaw = 200 + (float) Math.sin(System.currentTimeMillis() % 9000 / 9000. * Math.PI * 2) * 24; CosRender.caped(ctx, id, x + 2, y + 2, side - 4, hh - 4, yaw);
        boolean cut = cut(); int[] s = Capes.set(sel);
        for (int i = 0; i < 3; i++) { int ry = rowY(i); ctx.drawText(textRenderer, ROWS[i], x + 2, ry + 4, cut ? Ui.TEXT : Ui.MUTED, false); if (cut) { Ui.slider(ctx, barX(), ry + 4, barW(), i == 0 ? (s[0] - 100) / 300f : (s[i] + 100) / 200f); ctx.drawText(textRenderer, i == 0 ? s[0] + "%" : String.valueOf(s[i]), barX() + barW() + 7, ry + 4, Ui.TEXT, false); } else if (i == 0) ctx.drawText(textRenderer, Setting.fit("fertige Vorlage", side - 42), barX(), ry + 4, Ui.MUTED, false); }
        int ry = rowY(3); ctx.drawText(textRenderer, "Auch innen", x + 2, ry + 4, cut ? Ui.TEXT : Ui.MUTED, false); if (cut) Ui.toggle(ctx, x + side - 28, ry + 2, s[Capes.INSIDE] == 1);
        int by = rowY(4) + 6, w = (side - 6) / 2; Ui.button(ctx, textRenderer, x, by, w, 18, Capes.worn(sel) ? "Ausziehen" : "Anziehen", Ui.in(mx, my, x, by, w, 18), !Capes.worn(sel)); Ui.button(ctx, textRenderer, x + w + 6, by, w, 18, sel.equals(sure) ? "Sicher?" : "Löschen", Ui.in(mx, my, x + w + 6, by, w, 18), false);
    }

    @Override public boolean mouseClicked(Click k, boolean dbl) { style(() -> click(k.x(), k.y())); return true; }
    private void click(double mx, double my) {
        int[] d = done(), f = folder(), a = add(); if (Ui.in(mx, my, d[0], wy + 8, d[1], 17)) { close(); return; } if (Ui.in(mx, my, f[0], wy + 8, f[1], 17)) { Pick.folder(Capes.FOLDER); Capes.refresh(); return; }
        if (Ui.in(mx, my, a[0], wy + 8, a[1], 17)) { Pick.image("Bild für deinen Umhang", Capes.FOLDER, this::added); return; }
        int x = px(); if (mx >= x - 2) {
            if (sel == null) return; int by = rowY(4) + 6, w = (side - 6) / 2;
            if (Ui.in(mx, my, x, by, w, 18)) { Capes.wear(Capes.worn(sel) ? null : sel); return; }
            if (Ui.in(mx, my, x + w + 6, by, w, 18)) { if (!sel.equals(sure)) { sure = sel; return; } Capes.delete(sel); say(title(sel) + " gelöscht"); sel = sure = null; return; } sure = null;
            if (cut()) { for (int i = 0; i < 3; i++) if (Ui.in(mx, my, barX() - 4, rowY(i), barW() + 8, 16)) { slider = i; slide(mx); return; } if (Ui.in(mx, my, x, rowY(3), side, 16)) { Capes.set(sel, Capes.INSIDE, 1 - Capes.set(sel)[Capes.INSIDE]); ModConfig.save(); return; } }
            if (my < rowY(0) - 6) { turning = true; touched = System.currentTimeMillis(); } return;
        }
        sure = null; if (my < gridY || my >= wy + wh - FOOT) return; List<String> l = Capes.list();
        for (int i = 0; i < l.size(); i++) if (Ui.in(mx, my, wx + 10 + i % cols * (cw + GAP), gridY + i / cols * (ch + GAP) - (int) scroll, cw, ch)) { sel = l.get(i); Capes.wear(sel); if (!dev.pvputils.cos.Cosmetics.on()) say("Cosmetics sind gerade ausgeschaltet."); return; }
        if (l.isEmpty()) Pick.image("Bild für deinen Umhang", Capes.FOLDER, this::added);
    }
    private void added(List<Path> files) { String n = Capes.add(files); if (n == null) { say("Das war kein Bild (PNG oder JPG)."); return; } sel = n; Capes.wear(n); scroll = 1e6; say(title(n) + " ist jetzt dein Umhang"); }
    @Override public void onFilesDropped(List<Path> files) { added(files); }
    private void slide(double mx) { if (slider < 0 || sel == null) return; double v = Math.max(0, Math.min(1, (mx - barX()) / barW())); Capes.set(sel, slider, slider == 0 ? (int) Math.round(v * 60) * 5 + 100 : (int) Math.round(v * 40) * 5 - 100); }
    @Override public boolean mouseDragged(Click k, double dx, double dy) { slide(k.x()); if (turning) { yaw += (float) dx * 1.1f; touched = System.currentTimeMillis(); } return true; }
    @Override public boolean mouseReleased(Click k) { if (slider >= 0) ModConfig.save(); slider = -1; turning = false; return true; }
    @Override public boolean mouseScrolled(double mx, double my, double h, double v) { scroll -= v * 32; return true; }
    private void say(String s) { hint = s; hintUntil = System.currentTimeMillis() + 4500; }
    @Override public boolean keyPressed(KeyInput in) { return super.keyPressed(in); }
    @Override public void close() { client.setScreen(parent); }
    @Override public boolean shouldPause() { return false; }
    /** Für Tests: Mitte der Karte i, Mitte vom Regler i, Anziehen, Löschen */
    public int[] testAt(String w, int i) { return switch (w) { case "karte" -> new int[]{wx + 10 + i % cols * (cw + GAP) + cw / 2, gridY + i / cols * (ch + GAP) - (int) scroll + ch / 2}; case "regler" -> new int[]{barX() + barW() * 3 / 4, rowY(i) + 6}; case "innen" -> new int[]{px() + 20, rowY(3) + 6}; case "an" -> new int[]{px() + 20, rowY(4) + 12}; default -> new int[]{px() + side - 20, rowY(4) + 12}; }; }
}
