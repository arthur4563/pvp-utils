package dev.pvputils.screen;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import dev.pvputils.config.ModConfig;
import dev.pvputils.tp.TpCat;
import dev.pvputils.tp.TpCategories;
import dev.pvputils.tp.TpCategories.Cat;
import dev.pvputils.tp.TpCategories.Kind;
import dev.pvputils.tp.TpImage;
import dev.pvputils.tp.TpLibrary;
import dev.pvputils.tp.TpPresets;
import dev.pvputils.tp.TpStudio;
import dev.pvputils.ui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;

/** Texturen-Studio: links Kategorien, Mitte Vorher/Nachher-Bühne, rechts Regler, unten die Styles als Leiste. */
public class TpStudioScreen extends Screen {
    private static String lastCat = "crystal";
    private final Screen parent;
    private String sel = lastCat, search = "", msg = "";
    private long msgUntil;
    private boolean searchFocused, dragSplit, onlyFav;
    /** Filter der Leiste: 0 alle, 1 nur Packs, 2 nur Farben */
    private static int filter;
    private static final String[] FILTERS = {"Alle", "Packs", "Farben"};
    private float split = 0.5f;
    private double catScroll, stripScroll, ctlScroll;
    private Ctl active;
    private final Deque<String> undo = new ArrayDeque<>();

    private int wx, wy, ww, wh, leftW, rightW, midX, midW, topH = 28, stageH, stripY, stripH = 82;

    public TpStudioScreen(Screen parent) { super(Text.literal("Texturen-Studio")); this.parent = parent; }

    @Override
    protected void init() {
        ww = Math.min(width - 12, 760); wh = Math.min(height - 12, 430);
        wx = (width - ww) / 2; wy = (height - wh) / 2;
        leftW = ww < 480 ? 96 : 124; rightW = ww < 480 ? 130 : 172;
        stripH = wh < 260 ? 66 : 82;
        midX = wx + leftW; midW = ww - leftW - rightW;
        stripY = wy + wh - stripH; stageH = wh - topH - stripH;
        if (!TpLibrary.scanned()) TpLibrary.scanAsync(this::clearTextures);
    }

    // ------------------------------------------------------------ Zustand

    private static ModConfig c() { return ModConfig.get(); }
    private boolean isAll() { return sel.equals(TpStudio.ALL); }
    private Cat cat() { return TpCategories.get(sel); }
    private TpCat t() { return TpStudio.cat(sel); }
    private static TpCat peek(String k) { TpCat t = c().tpCats.get(k); return t == null ? new TpCat() : t; }

    private void select(String k) { sel = lastCat = k; stripScroll = 0; ctlScroll = 0; active = null; }
    private void say(String s) { msg = s; msgUntil = System.currentTimeMillis() + 3000; }

    private static String dump() { return new Gson().toJson(c().tpCats); }
    private static void load(String json) {
        Map<String, TpCat> m = new Gson().fromJson(json, new TypeToken<HashMap<String, TpCat>>() {}.getType());
        m.values().removeIf(java.util.Objects::isNull);
        m.values().forEach(TpCat::sanitizeAll);
        c().tpCats = m; ModConfig.save();
    }
    private void remember() { String d = dump(); if (!d.equals(undo.peek())) undo.push(d); while (undo.size() > 40) undo.removeLast(); }
    private void undo() { if (undo.isEmpty()) { say("Nichts zum Rückgängigmachen"); return; } load(undo.pop()); }

    /** Eine Kachel in der Leiste. */
    private record Tile(String id, String name, boolean fav) {}

    private List<Tile> tiles() {
        List<Tile> out = new ArrayList<>();
        if (filter == 2) {} else if (isAll()) { for (var e : TpLibrary.sets().entrySet()) out.add(new Tile(e.getKey(), e.getValue(), fav(e.getKey()))); }
        else for (TpLibrary.Style s : TpLibrary.styles(sel)) out.add(new Tile(s.id, s.name, fav(s.id)));
        if (filter != 1) for (String id : TpPresets.ids()) out.add(new Tile(id, TpPresets.name(id), fav(id)));
        String q = search.toLowerCase(Locale.ROOT).trim();
        if (onlyFav) out.removeIf(x -> !x.fav);
        // passt die Suche zu einem Style-Namen, nur diese zeigen
        if (!q.isEmpty() && out.stream().anyMatch(x -> x.name.toLowerCase(Locale.ROOT).contains(q))) out.removeIf(x -> !x.name.toLowerCase(Locale.ROOT).contains(q));
        out.sort((a, b) -> Boolean.compare(b.fav, a.fav));
        out.add(0, new Tile("", "Standard", false));
        return out;
    }
    private boolean fav(String id) { return c().tpFavs.contains(sel + "/" + id); }

    private static boolean has(Cat k, String id) { return id.isEmpty() || TpPresets.get(id) != null || TpLibrary.style(k.key(), id) != null; }

    private boolean chosen(Tile x) {
        if (!isAll()) return peek(sel).style.equals(x.id);
        for (Cat k : TpCategories.all()) {
            boolean has = has(k, x.id);
            if (has && !peek(k.key()).style.equals(x.id)) return false;
        }
        return true;
    }

    private void choose(Tile x) {
        remember();
        if (!isAll()) t().style = x.id;
        else {
            int n = 0;
            for (Cat k : TpCategories.all()) if (has(k, x.id)) { TpStudio.cat(k.key()).style = x.id; n++; }
            say(x.id.isEmpty() ? "Alle Styles auf Standard" : x.name + ": " + n + " Kategorien gesetzt");
        }
        ModConfig.save();
    }

    private void random() {
        remember();
        Random r = new Random();
        for (Cat k : TpCategories.all()) {
            if (!isAll() && !k.key().equals(sel)) continue;
            List<String> l = new ArrayList<>();
            if (filter != 2) for (TpLibrary.Style s : TpLibrary.styles(k.key())) l.add(s.id);
            if (l.isEmpty() || filter == 2) l = TpPresets.ids();
            TpStudio.cat(k.key()).style = l.get(r.nextInt(l.size()));
        }
        ModConfig.save(); say(isAll() ? "Alles zufällig gemischt" : "Zufälliger Style gewählt");
    }

    // ------------------------------------------------------------ Linke Liste

    /** Zeile: Überschrift (key null) oder Kategorie. */
    private record Row(String key, String text, int h) {}

    private List<Row> rows() {
        List<Row> out = new ArrayList<>();
        String q = search.toLowerCase(Locale.ROOT).trim(), g = "";
        out.add(new Row(TpStudio.ALL, "Alles auf einmal", 20));
        List<Cat> l = new ArrayList<>(TpCategories.all());
        boolean color = TpPresets.anyName(q); // Suche nach einer Farbe: gibt es überall
        for (Cat k : l) {
            boolean hit = q.isEmpty() || color || k.name().toLowerCase(Locale.ROOT).contains(q) || k.group().toLowerCase(Locale.ROOT).contains(q)
                    || TpLibrary.styles(k.key()).stream().anyMatch(s -> s.name.toLowerCase(Locale.ROOT).contains(q));
            if (!hit) continue;
            if (!k.group().equals(g)) { g = k.group(); out.add(new Row(null, g, 16)); }
            out.add(new Row(k.key(), k.name(), 19));
        }
        return out;
    }

    // ------------------------------------------------------------ Regler rechts

    /** Schmale Regler: Name und Wert oben, Bedienung darunter in voller Breite. */
    private abstract class Ctl {
        final String label; final int h;
        Ctl(String l, int h) { label = l; this.h = h; }
        abstract void draw(DrawContext x, int cx, int cy, int w, int mx, int my);
        /** true = wird weiter gezogen */
        boolean click(double mx, double my, int cx, int cy, int w) { return false; }
        void drag(double mx, int cx, int w) {}
    }

    private final class Head extends Ctl {
        Head(String l) { super(l, 17); }
        void draw(DrawContext x, int cx, int cy, int w, int mx, int my) { x.drawText(textRenderer, label, cx, cy + 6, Ui.headOverride != 0 ? Ui.headOverride : Ui.accent(), false); }
    }

    private final class Sl extends Ctl {
        final int min, max, def; final IntSupplier get; final IntConsumer set; final IntFunction<String> fmt;
        Sl(String l, int min, int max, int def, IntSupplier g, IntConsumer s, IntFunction<String> f) { super(l, 23); this.min = min; this.max = max; this.def = def; get = g; set = s; fmt = f; }
        void draw(DrawContext x, int cx, int cy, int w, int mx, int my) {
            int v = get.getAsInt();
            String s = fmt.apply(v);
            x.drawText(textRenderer, label, cx, cy + 1, Ui.TEXT, false);
            x.drawText(textRenderer, s, cx + w - textRenderer.getWidth(s), cy + 1, v == def ? Ui.MUTED : Ui.accent(), false);
            Ui.slider(x, cx + 4, cy + 12, w - 8, (v - min) / (float) (max - min));
            // Strich beim Standardwert
            float d = cx + 4 + (w - 8) * (def - min) / (float) (max - min);
            Ui.roundHi(x, d - 0.5f, cy + 20.5f, 1, 2, 0, Ui.MUTED);
        }
        boolean click(double mx, double my, int cx, int cy, int w) {
            if (my < cy + 9) { set.accept(def); return false; }
            drag(mx, cx, w); return true;
        }
        void drag(double mx, int cx, int w) {
            float f = (float) Math.max(0, Math.min(1, (mx - cx - 4) / (w - 8)));
            int v = Math.round(min + f * (max - min));
            if (Math.abs(v - def) < (max - min) * 0.02f) v = def; // rastet beim Standard ein
            set.accept(v);
        }
    }

    private final class Tg extends Ctl {
        final BooleanSupplier get; final Consumer<Boolean> set;
        Tg(String l, BooleanSupplier g, Consumer<Boolean> s) { super(l, 18); get = g; set = s; }
        void draw(DrawContext x, int cx, int cy, int w, int mx, int my) {
            x.drawText(textRenderer, Setting.fit(label, w - 28), cx, cy + 4, Ui.TEXT, false);
            Ui.toggle(x, cx + w - 24, cy + 2, get.getAsBoolean());
        }
        boolean click(double mx, double my, int cx, int cy, int w) { set.accept(!get.getAsBoolean()); return false; }
    }

    /** Farbfeld: links–rechts = Farbton, zweiter Balken = Helligkeit, damit jede Farbe geht. */
    private final class Co extends Ctl {
        final IntSupplier get; final IntConsumer set; int bar;
        Co(String l, IntSupplier g, IntConsumer s) { super(l, 34); get = g; set = s; }
        void draw(DrawContext x, int cx, int cy, int w, int mx, int my) {
            int v = get.getAsInt() & 0xFFFFFF;
            x.drawText(textRenderer, label, cx, cy + 1, Ui.TEXT, false);
            Ui.box(x, cx + w - 18, cy, 18, 9, 0xFF000000 | v, Ui.fieldBorder(), 3);
            float[] hsv = java.awt.Color.RGBtoHSB(v >> 16 & 255, v >> 8 & 255, v & 255, null);
            int bw = w - 4, n = 48;
            for (int i = 0; i < n; i++) {
                int a = cx + 2 + bw * i / n, b = cx + 2 + bw * (i + 1) / n;
                x.fill(a, cy + 12, b, cy + 19, 0xFF000000 | java.awt.Color.HSBtoRGB(i / (float) n, 0.8f, 1f));
                x.fill(a, cy + 22, b, cy + 29, 0xFF000000 | shade(hsv[0], i / (float) (n - 1)));
            }
            knob(x, cx + 2 + bw * hsv[0], cy + 11);
            knob(x, cx + 2 + bw * unshade(hsv), cy + 21);
        }
        private void knob(DrawContext x, float kx, int y) { Ui.roundHi(x, kx - 2, y, 4, 9, 2, 0xFF1C1B22); Ui.roundHi(x, kx - 1, y + 1, 2, 7, 1, 0xFFFFFFFF); }
        /** 0 = schwarz, 0,5 = satte Farbe, 1 = weiß */
        private int shade(float hue, float f) { return (f <= .5f ? java.awt.Color.HSBtoRGB(hue, 1f, f * 2) : java.awt.Color.HSBtoRGB(hue, 2 - f * 2, 1f)) & 0xFFFFFF; }
        private float unshade(float[] h) { return h[2] < 0.995f ? h[2] / 2 : 1 - h[1] / 2; }
        boolean click(double mx, double my, int cx, int cy, int w) { if (my < cy + 11) return false; bar = my < cy + 20.5 ? 0 : 1; drag(mx, cx, w); return true; }
        void drag(double mx, int cx, int w) {
            float f = (float) Math.max(0, Math.min(1, (mx - cx - 2) / (w - 4)));
            int v = get.getAsInt() & 0xFFFFFF;
            float[] h = java.awt.Color.RGBtoHSB(v >> 16 & 255, v >> 8 & 255, v & 255, null);
            if (bar == 0) { float s = unshade(h); set.accept(shade(Math.min(f, 0.995f), s > 0.97f || s < 0.03f ? 0.5f : s)); }
            else set.accept(shade(h[0], Math.max(0.01f, Math.min(0.99f, f))));
        }
    }

    private final class Bt extends Ctl {
        final Runnable a, b; final String ta, tb;
        Bt(String l, String ta, Runnable a, String tb, Runnable b) { super(l, l.isEmpty() ? 22 : 32); this.ta = ta; this.a = a; this.tb = tb; this.b = b; }
        void draw(DrawContext x, int cx, int cy, int w, int mx, int my) {
            int y = cy + (label.isEmpty() ? 2 : 12), bw = b == null ? w : (w - 4) / 2;
            if (!label.isEmpty()) x.drawText(textRenderer, label, cx, cy + 1, Ui.TEXT, false);
            Ui.button(x, textRenderer, cx, y, bw, 17, ta, Ui.in(mx, my, cx, y, bw, 17), false);
            if (b != null) Ui.button(x, textRenderer, cx + bw + 4, y, bw, 17, tb, Ui.in(mx, my, cx + bw + 4, y, bw, 17), false);
        }
        boolean click(double mx, double my, int cx, int cy, int w) {
            int y = cy + (label.isEmpty() ? 2 : 12), bw = b == null ? w : (w - 4) / 2;
            if (Ui.in(mx, my, cx, y, bw, 17)) a.run(); else if (b != null && Ui.in(mx, my, cx + bw + 4, y, bw, 17)) b.run();
            return false;
        }
    }

    private String ctlFor = "";
    private List<Ctl> ctls = new ArrayList<>();
    private List<Ctl> controls() {
        TpCat now = t();
        String key = sel + now.duo + (now.tintAmt > 0) + (now.outline > 0) + System.identityHashCode(now) + c().tpSlots.keySet();
        if (!key.equals(ctlFor) && active == null) { ctlFor = key; ctls = buildControls(now); }
        return ctls;
    }

    private List<Ctl> buildControls(TpCat t) {
        IntFunction<String> pct = v -> v + " %";
        List<Ctl> l = new ArrayList<>();
        Cat k = cat();
        if (isAll()) {
            l.add(new Head("Speicherplätze"));
            for (int i = 1; i <= 4; i++) {
                String id = "" + i; boolean full = c().tpSlots.containsKey(id);
                l.add(new Bt("Platz " + i + (full ? "" : " (leer)"), "Laden", () -> {
                    if (!c().tpSlots.containsKey(id)) { say("Platz " + id + " ist leer"); return; }
                    load(c().tpSlots.get(id)); say("Platz " + id + " geladen");
                }, "Speichern", () -> { c().tpSlots.put(id, dump()); say("In Platz " + id + " gespeichert"); }));
            }
            l.add(new Head("Farbe für alle"));
        } else l.add(new Head("Farbe"));
        l.add(new Sl("Farbton", -180, 180, 0, () -> t.hue, v -> t.hue = v, v -> v + "°"));
        l.add(new Sl("Sättigung", 0, 250, 100, () -> t.sat, v -> t.sat = v, pct));
        l.add(new Sl("Helligkeit", 20, 250, 100, () -> t.bright, v -> t.bright = v, pct));
        l.add(new Sl("Kontrast", 0, 250, 100, () -> t.contrast, v -> t.contrast = v, pct));
        l.add(new Sl("Wärme", -100, 100, 0, () -> t.warm, v -> t.warm = v, v -> v == 0 ? "neutral" : v < 0 ? "kühl " + -v : "warm " + v));
        l.add(new Sl("Einfärben", 0, 100, 0, () -> t.tintAmt, v -> t.tintAmt = v, v -> v == 0 ? "aus" : v + " %"));
        if (t.tintAmt > 0) l.add(new Co("Farbe", () -> t.tint, v -> t.tint = v));
        l.add(new Tg("Zweifarbig", () -> t.duo, v -> t.duo = v));
        if (t.duo) { l.add(new Co("Dunkle Stellen", () -> t.duoDark, v -> t.duoDark = v)); l.add(new Co("Helle Stellen", () -> t.duoLight, v -> t.duoLight = v)); }
        l.add(new Tg("Farben umkehren", () -> t.invert, v -> t.invert = v));
        if (k != null) {
            l.add(new Head("Form"));
            if (k.kind() != Kind.BLOCK && k.kind() != Kind.ENTITY) l.add(new Sl("Deckkraft", 10, 100, 100, () -> t.alpha, v -> t.alpha = v, pct));
            l.add(new Sl("Verpixeln", 0, 3, 0, () -> t.pixel, v -> t.pixel = v, v -> v == 0 ? "aus" : "Stufe " + v));
            if (k.kind() == Kind.ITEM) {
                l.add(new Sl("Umriss", 0, 3, 0, () -> t.outline, v -> t.outline = v, v -> v == 0 ? "aus" : v + " px"));
                if (t.outline > 0) l.add(new Co("Umriss-Farbe", () -> t.outlineColor, v -> t.outlineColor = v));
                l.add(new Tg("Spiegeln", () -> t.flip, v -> t.flip = v));
            }
            l.add(new Sl("Animations-Tempo", 25, 400, 100, () -> t.animSpeed, v -> t.animSpeed = v, pct));
            if (!k.items().isEmpty()) {
                l.add(new Head("Größe (wirkt sofort)"));
                l.add(new Sl("In der Hand", 30, 200, 100, () -> t.hand, v -> t.hand = v, pct));
                l.add(new Sl("Auf dem Boden", 25, 400, 100, () -> t.ground, v -> t.ground = v, pct));
                if (sel.equals("crystal")) l.add(new Sl("Gesetzter Kristall", 30, 200, 100, () -> t.placed, v -> t.placed = v, pct));
            }
        }
        l.add(new Bt("", "Zurücksetzen", () -> { remember(); if (isAll()) { c().tpCats.clear(); say("Alles auf Standard"); } else c().tpCats.remove(sel); ModConfig.save(); }, null, null));
        return l;
    }

    // ------------------------------------------------------------ Bilder

    private static final class Tex { Identifier id; int w, h, frames; }
    private final Map<String, Tex> texs = new HashMap<>();
    private static int texId;
    private long budgetEnd;

    private Tex upload(TpImage img) {
        Tex x = new Tex();
        x.w = img.w; x.h = img.h; x.frames = img.frames();
        x.id = Identifier.of("pvputils", "dynamic/tp_" + texId++);
        MinecraftClient.getInstance().getTextureManager().registerTexture(x.id, new NativeImageBackedTexture(() -> "pvputils tp", img.toNative()));
        return x;
    }

    /** Bild aus dem Speicher oder neu laden (höchstens ein paar pro Bild, damit nichts ruckelt). */
    private Tex tex(String key, java.util.function.Supplier<byte[]> load, TpCat t, Kind kind, String style, Kind preKind) {
        TpCat all = kind == null ? null : peek(TpStudio.ALL);
        String full = kind == null ? key : key + "|" + t.signature() + "|" + all.signature();
        if (texs.containsKey(full)) return texs.get(full);
        String cur = "last:" + key;
        if (System.nanoTime() > budgetEnd) return kind == null ? null : texs.get(cur);
        Tex x = null;
        try {
            byte[] b = load.get();
            if (b != null) { TpImage im = TpImage.read(b); if (im.w * (long) im.h < 5_000_000) {
                TpCat pre = TpPresets.get(style);
                if (pre != null) im = im.apply(pre, null, preKind);
                x = upload(kind == null ? im : im.apply(t, all, kind));
            } }
        } catch (Exception ignored) {}
        if (kind != null) {
            // nur den neuesten Stand behalten
            texs.keySet().removeIf(k -> k.startsWith(key + "|"));
            Tex old = texs.put(cur, x);
            if (old != null && old != x) MinecraftClient.getInstance().getTextureManager().destroyTexture(old.id);
        }
        texs.put(full, x);
        return x;
    }

    private void clearTextures() {
        for (Tex x : new java.util.HashSet<>(texs.values())) if (x != null) MinecraftClient.getInstance().getTextureManager().destroyTexture(x.id);
        texs.clear();
    }

    private Tex raw(Cat k, String style) { return tex(k.key() + "/" + style, () -> TpStudio.mainImage(k, style.isEmpty() ? null : TpLibrary.style(k.key(), style)), null, null, style, mainKind(k)); }
    private Tex result(Cat k) { TpCat t = peek(k.key()); return tex("r:" + k.key() + "/" + t.style, () -> TpStudio.mainImage(k, t.style.isEmpty() ? null : TpLibrary.style(k.key(), t.style)), t, mainKind(k), t.style, mainKind(k)); }
    private static Kind mainKind(Cat k) { return k.main() == null ? k.kind() : TpCategories.kindOf(k, "/" + k.main()); }

    /** Zeichnet das Bild mittig in ein Quadrat (Seitenverhältnis bleibt, Animationen laufen). */
    private void drawTex(DrawContext ctx, Tex x, Cat k, String style, float cx, float cy, float size, int color, int speed) {
        if (x == null) return;
        if (k.key().equals("crystal")) { drawCrystal(ctx, x, cx, cy, size); return; }
        int fr = k.kind() == Kind.GUI || k.kind() == Kind.ENTITY ? 1 : x.frames, fh = x.h / fr;
        int f = fr == 1 ? 0 : (int) (System.currentTimeMillis() * speed / 100 / 80 % fr);
        float[] cr = k.crop();
        int u = cr == null ? 0 : Math.round(cr[0] * x.w), v = f * fh + (cr == null ? 0 : Math.round(cr[1] * fh));
        int rw = cr == null ? x.w : Math.max(1, Math.round(cr[2] * x.w)), rh = cr == null ? fh : Math.max(1, Math.round(cr[3] * fh));
        float s = size / Math.max(rw, rh);
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(Ui.snap(cx - rw * s / 2), Ui.snap(cy - rh * s / 2));
        ctx.getMatrices().scale(s, s);
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, x.id, 0, 0, u, v, rw, rh, x.w, x.h, color);
        ctx.getMatrices().popMatrix();
    }

    // Seiten eines Würfels: Startecke, Richtung U, Richtung V, Platz in der Textur (in 8er-Feldern)
    private static final float[][] FACES = {{1, 1, -1, -1, 0, 0, 0, -1, 0, 1, 1}, {-1, 1, 1, 1, 0, 0, 0, -1, 0, 3, 1}, {-1, 1, -1, 0, 0, 1, 0, -1, 0, 0, 1},
            {1, 1, 1, 0, 0, -1, 0, -1, 0, 2, 1}, {-1, 1, -1, 1, 0, 0, 0, 0, 1, 1, 0}, {-1, -1, 1, 1, 0, 0, 0, 0, -1, 2, 0}};

    /** Drehender 3D-Kristall aus der echten Kristall-Textur: zwei Glas-Rahmen und der Kern. */
    private void drawCrystal(DrawContext ctx, Tex x, float cx, float cy, float size) {
        float a = (System.currentTimeMillis() % 12000) / 12000f * 6.2831855f, half = size * 0.31f;
        org.joml.Quaternionf tilt = new org.joml.Quaternionf().setAngleAxis(1.0471976f, 0.70710677f, 0, 0.70710677f), spin = new org.joml.Quaternionf().rotateY(a);
        org.joml.Quaternionf q = new org.joml.Quaternionf().rotateX(0.35f).mul(spin).mul(tilt);
        org.joml.Quaternionf[] rot = new org.joml.Quaternionf[3];
        rot[0] = new org.joml.Quaternionf(q);
        rot[1] = new org.joml.Quaternionf(rot[0]).mul(tilt).mul(spin);
        rot[2] = new org.joml.Quaternionf(rot[1]).mul(tilt).mul(spin);
        // von hinten nach vorne: Rückseiten der Rahmen, Kern, Vorderseiten der Rahmen
        cube(ctx, x, rot[0], cx, cy, half, 0, false); cube(ctx, x, rot[1], cx, cy, half * 0.875f, 0, false);
        cube(ctx, x, rot[2], cx, cy, half * 0.7656f, 4, true);
        cube(ctx, x, rot[1], cx, cy, half * 0.875f, 0, true); cube(ctx, x, rot[0], cx, cy, half, 0, true);
    }

    private void cube(DrawContext ctx, Tex x, org.joml.Quaternionf r, float cx, float cy, float half, int cell, boolean front) {
        int px = Math.max(1, x.w / 8);
        for (float[] f : FACES) {
            org.joml.Vector3f o = r.transform(new org.joml.Vector3f(f[0], f[1], f[2])), u = r.transform(new org.joml.Vector3f(f[3], f[4], f[5])), v = r.transform(new org.joml.Vector3f(f[6], f[7], f[8]));
            float nz = new org.joml.Vector3f(v).cross(u).z; // zeigt nach außen
            if (nz > 0 != front) continue;
            float s = half * 2 / px, ox = cx + o.x * half, oy = cy - o.y * half, ux = u.x * s, uy = -u.y * s;
            int tu = Math.round((cell + f[9]) * px), rw = px;
            if (!front) { ox += ux * px; oy += uy * px; ux = -ux; uy = -uy; tu += px; rw = -px; } // von innen gesehen gespiegelt
            int l = 255 - Math.round((1 - Math.abs(nz)) * 60) - (front ? 0 : 50);
            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().mul(new org.joml.Matrix3x2f(ux, uy, v.x * s, -v.y * s, ox, oy));
            ctx.drawTexture(RenderPipelines.GUI_TEXTURED, x.id, 0, 0, tu, f[10] * px, px, px, rw, px, x.w, x.h, 0xFF000000 | l << 16 | l << 8 | l);
            ctx.getMatrices().popMatrix();
        }
    }

    // ------------------------------------------------------------ Zeichnen

    private int style() { return Math.floorMod(c().menuStyle, 3); }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        if (client == null || client.world == null) { super.renderBackground(ctx, mx, my, delta); return; }
        if (style() > 0) applyBlur(ctx);
        ctx.fill(0, 0, width, height, 0x40000000);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        boolean light = style() == 1;
        Ui.smoothActive = c().smoothFont; Ui.light = light;
        Ui.accentOverride = style() == 2 ? c().darkGlassColor & 0xFFFFFF : ModConfig.LILA;
        Ui.TEXT = light ? 0xFF1C1B22 : Ui.TEXT_DEFAULT;
        Ui.MUTED = light ? 0xFF5F6070 : 0xFFB9B4CC;
        Ui.OFF = light ? 0xFFC9C9D2 : Ui.OFF_DEFAULT;
        Ui.headOverride = light ? 0xFF7C3AED : 0xFFC4B5FD;
        budgetEnd = System.nanoTime() + 10_000_000L; // höchstens 10 ms pro Bild fürs Laden
        try { draw(ctx, mx, my); } finally {
            Ui.smoothActive = false; Ui.light = false; Ui.accentOverride = 0; Ui.TEXT = Ui.TEXT_DEFAULT; Ui.MUTED = Ui.MUTED_DEFAULT; Ui.OFF = Ui.OFF_DEFAULT; Ui.headOverride = 0;
        }
    }

    private int panel() { return Ui.light ? 0x52FFFFFF : 0x33000000; }
    private int sep() { return Ui.light ? 0x14000000 : 0x18FFFFFF; }

    private void draw(DrawContext ctx, int mx, int my) {
        Ui.shadow(ctx, wx, wy, ww, wh, 12, 10, 0x60);
        Ui.box(ctx, wx, wy, ww, wh, Ui.light ? 0xD0F4F3F9 : 0xD8181622, Ui.light ? 0x99FFFFFF : 0x33A78BFA, 12);
        // Kopf
        ctx.drawText(textRenderer, c().smoothFont ? Text.literal("Texturen-Studio").setStyle(net.minecraft.text.Style.EMPTY.withFont(Ui.bigFont())) : Text.literal("Texturen-Studio"), wx + 12, wy + 8, Ui.TEXT, false);
        for (Btn b : buttons()) Ui.button(ctx, textRenderer, b.x, wy + 6, b.w, 17, b.text, Ui.in(mx, my, b.x, wy + 6, b.w, 17), b.primary);
        ctx.fill(wx + 1, wy + topH, wx + ww - 1, wy + topH + 1, sep());
        drawCats(ctx, mx, my);
        drawStage(ctx, mx, my);
        drawControls(ctx, mx, my);
        drawStrip(ctx, mx, my);
    }

    private record Btn(String text, int x, int w, boolean primary, Runnable run) {}
    private List<Btn> buttons() {
        List<Btn> out = new ArrayList<>();
        int x = wx + ww - 8;
        Object[][] l = {{"Fertig", false, (Runnable) this::close}, {TpStudio.busy() ? "Baut…" : "Übernehmen", TpStudio.dirty() && !TpStudio.busy(), (Runnable) TpStudio::apply},
                {"Ordner", false, (Runnable) () -> { try { java.nio.file.Files.createDirectories(TpLibrary.dir()); } catch (Exception ignored) {} net.minecraft.util.Util.getOperatingSystem().open(TpLibrary.dir()); }},
                {"Zufall", false, (Runnable) this::random}, {"Rückgängig", false, (Runnable) this::undo}};
        for (Object[] b : l) {
            int w = textRenderer.getWidth((String) b[0]) + 14;
            x -= w;
            if (x < wx + leftW + 4) break;
            out.add(new Btn((String) b[0], x, w, (Boolean) b[1], (Runnable) b[2]));
            x -= 4;
        }
        return out;
    }

    private void drawCats(DrawContext ctx, int mx, int my) {
        Ui.roundHi(ctx, wx + 1, wy + topH + 1, leftW - 1, wh - topH - 2, 11, panel(), 4);
        ctx.fill(wx + leftW, wy + topH, wx + leftW + 1, wy + wh - 1, sep());
        int sy = wy + topH + 6;
        Ui.box(ctx, wx + 7, sy, leftW - 14, 16, Ui.inputBg(), searchFocused ? Ui.accent() : Ui.inputBorder(), 8);
        String s = search.isEmpty() && !searchFocused ? "Suchen…" : search + (searchFocused && System.currentTimeMillis() / 500 % 2 == 0 ? "_" : "");
        ctx.drawText(textRenderer, Setting.fit(s, leftW - 28), wx + 13, sy + 4, search.isEmpty() && !searchFocused ? Ui.MUTED : Ui.TEXT, false);
        int top = sy + 20, bottom = wy + wh - 4;
        List<Row> rs = rows();
        int total = rs.stream().mapToInt(Row::h).sum();
        catScroll = Math.max(0, Math.min(Math.max(0, total - (bottom - top)), catScroll));
        ctx.enableScissor(wx + 1, top, wx + leftW, bottom);
        int y = top - (int) catScroll;
        for (Row r : rs) {
            if (y + r.h > top && y < bottom) {
                if (r.key == null) ctx.drawText(textRenderer, r.text, wx + 10, y + 6, Ui.MUTED, false);
                else {
                    boolean on = r.key.equals(sel), hov = Ui.in(mx, my, wx + 5, y, leftW - 10, r.h) && my >= top;
                    if (on) Ui.roundHi(ctx, wx + 5, y, leftW - 10, r.h - 1, 6, Ui.withAlpha(Ui.accent(), 0x38));
                    else if (hov) Ui.roundHi(ctx, wx + 5, y, leftW - 10, r.h - 1, 6, Ui.fieldBg(false));
                    Cat k = TpCategories.get(r.key);
                    ItemStack ic = k == null ? new ItemStack(Items.NETHER_STAR) : new ItemStack(k.icon());
                    float sc = Ui.crisp(0.85f);
                    int iy = y + Math.round((r.h - 1 - 16 * sc) / 2);
                    Ui.scaled(ctx, wx + 8, iy, sc, () -> ctx.drawItem(ic, 0, 0));
                    ctx.drawText(textRenderer, Setting.fit(r.text, leftW - 48), wx + 29, y + (r.h - 1 - 8) / 2 + 1, on ? Ui.TEXT : (hov ? Ui.TEXT : Ui.MUTED), false);
                    // Punkt = hier ist etwas geändert
                    if (peek(r.key).changed()) Ui.roundHi(ctx, wx + leftW - 15, y + r.h / 2f - 3, 5, 5, 2.5f, Ui.accent());
                }
            }
            y += r.h;
        }
        ctx.disableScissor();
    }

    /** Bühne: links vom Schieber das Original, rechts dein Ergebnis. */
    private void drawStage(DrawContext ctx, int mx, int my) {
        int x = midX + 8, y = wy + topH + 8, w = midW - 16, h = stageH - 14;
        Ui.box(ctx, x, y, w, h, 0xFF23212E, Ui.fieldBorder(), 9);
        for (int gy = 0; gy * 12 < h - 8; gy++) for (int gx = gy % 2; gx * 12 < w - 8; gx += 2)
            ctx.fill(x + 4 + gx * 12, y + 4 + gy * 12, Math.min(x + w - 4, x + 16 + gx * 12), Math.min(y + h - 4, y + 16 + gy * 12), 0x0CFFFFFF);
        if (isAll()) { drawCollage(ctx, x, y, w, h); return; }
        Cat k = cat();
        if (k == null) return;
        TpCat t = peek(sel);
        int sheet = h > 130 ? 30 : 0;
        float cx = x + w / 2f, cy = y + 12 + (h - 12 - sheet) / 2f, size = Math.min(w - 40, h - sheet - 34);
        Tex before = raw(k, ""), after = result(k);
        int sx = Math.round(x + w * split);
        if (before != null) { ctx.enableScissor(x + 1, y + 1, sx, y + h - 1); drawTex(ctx, before, k, "", cx, cy, size, 0xFFFFFFFF, 100); ctx.disableScissor(); }
        ctx.enableScissor(sx, y + 1, x + w - 1, y + h - 1);
        drawTex(ctx, after, k, t.style, cx, cy, size, 0xFFFFFFFF, t.animSpeed);
        ctx.disableScissor();
        // Schieber
        ctx.fill(sx, y + 1, sx + 1, y + h - 1 - sheet, 0xD0FFFFFF);
        Ui.roundHi(ctx, sx - 6.5f, cy - 7, 14, 14, 7, 0xFFFFFFFF);
        ctx.drawText(textRenderer, "‹›", sx + 1 - textRenderer.getWidth("‹›") / 2, Math.round(cy) - 4, 0xFF1C1B22, false);
        tag(ctx, "Vorher", x + 6, y + 6, false);
        tag(ctx, "Nachher", x + w - 6, y + 6, true);
        // Weitere Bilder der Kategorie
        if (sheet > 0) {
            List<String> l = sheetFiles(k, t);
            int n = Math.min(l.size(), (w - 12) / 26), x0 = x + (w - n * 26) / 2 + 13;
            if (l.size() > 1) for (int i = 0; i < n; i++) {
                String a = l.get(i);
                TpLibrary.Style st = t.style.isEmpty() ? null : TpLibrary.style(sel, t.style);
                Tex q = tex("s:" + sel + "/" + t.style + "/" + a, () -> TpStudio.imageOf(st, a), t, TpCategories.kindOf(k, a), t.style, TpCategories.kindOf(k, a));
                Ui.roundHi(ctx, x0 + i * 26 - 12, y + h - 29, 24, 24, 5, 0x24FFFFFF);
                if (q != null) drawTex(ctx, q, new Cat("", "", "", k.kind(), Items.AIR, null, null, List.of(), List.of()), "", x0 + i * 26, y + h - 17, 19, 0xFFFFFFFF, t.animSpeed);
            }
        }
        if (System.currentTimeMillis() < msgUntil || TpStudio.busy()) toast(ctx, TpStudio.busy() ? TpStudio.status() : msg, x + w / 2, y + h - sheet - 18);
        else if (TpLibrary.scanning()) toast(ctx, "Texture Packs werden gelesen…", x + w / 2, y + h - sheet - 18);
    }

    private String sheetKey = "";
    private List<String> sheetCache = List.of();
    private List<String> sheetFiles(Cat k, TpCat t) {
        String key = sel + "/" + t.style + TpLibrary.count();
        if (!key.equals(sheetKey)) {
            sheetKey = key;
            TpLibrary.Style st = t.style.isEmpty() ? null : TpLibrary.style(sel, t.style);
            sheetCache = st == null ? TpStudio.baseImages(k) : st.assets().stream().filter(a -> a.endsWith(".png")).toList();
        }
        return sheetCache;
    }

    private void tag(DrawContext ctx, String s, int x, int y, boolean right) {
        int w = textRenderer.getWidth(s) + 10;
        if (right) x -= w;
        Ui.roundHi(ctx, x, y, w, 13, 6, 0x99000000);
        ctx.drawText(textRenderer, s, x + 5, y + 3, 0xFFFFFFFF, false);
    }

    private void toast(DrawContext ctx, String s, int cx, int y) {
        int w = textRenderer.getWidth(s) + 16;
        Ui.roundHi(ctx, cx - w / 2f, y, w, 15, 7, 0xE6101018);
        ctx.drawText(textRenderer, s, cx - w / 2 + 8, y + 4, 0xFFFFFFFF, false);
    }

    /** "Alles auf einmal": Überblick, wie dein ganzes Pack gerade aussieht. */
    private void drawCollage(DrawContext ctx, int x, int y, int w, int h) {
        int cell = 34, cols = Math.max(1, (w - 12) / cell), rows = Math.max(1, (h - 12) / cell), i = 0;
        int x0 = x + (w - cols * cell) / 2, y0 = y + (h - rows * cell) / 2;
        for (Cat k : TpCategories.all()) {
            if (i >= cols * rows) break;
            if (k.key().equals("font") || k.key().equals("glint")) continue;
            Tex q = result(k);
            int px = x0 + i % cols * cell, py = y0 + i / cols * cell;
            Ui.roundHi(ctx, px + 2, py + 2, cell - 4, cell - 4, 6, peek(k.key()).needsFiles() ? Ui.withAlpha(Ui.accent(), 0x50) : 0x18FFFFFF);
            drawTex(ctx, q, k, "", px + cell / 2f, py + cell / 2f, 23, 0xFFFFFFFF, 100);
            i++;
        }
        if (System.currentTimeMillis() < msgUntil || TpStudio.busy()) toast(ctx, TpStudio.busy() ? TpStudio.status() : msg, x + w / 2, y + h - 20);
    }

    private void drawControls(DrawContext ctx, int mx, int my) {
        int x = wx + ww - rightW, y = wy + topH + 1, h = stageH - 1;
        ctx.fill(x, y, wx + ww - 1, y + h, panel());
        ctx.fill(x, y, x + 1, y + h, sep());
        List<Ctl> l = controls();
        int total = l.stream().mapToInt(k -> k.h).sum() + 8;
        ctlScroll = Math.max(0, Math.min(Math.max(0, total - h), ctlScroll));
        ctx.enableScissor(x + 1, y, wx + ww - 1, y + h);
        int cy = y + 3 - (int) ctlScroll;
        for (Ctl k : l) { if (cy + k.h > y && cy < y + h) k.draw(ctx, x + 10, cy, rightW - 24, mx, my); cy += k.h; }
        ctx.disableScissor();
        if (total > h) {
            int bh = Math.max(16, h * h / total), by = y + (int) ((h - bh) * ctlScroll / (total - h));
            Ui.roundHi(ctx, wx + ww - 6, by + 2, 3, bh - 4, 1.5f, Ui.light ? 0x40000000 : 0x40FFFFFF);
        }
    }

    /** Ersteller-Name vorne weglassen, wenn er bei mehreren Styles gleich ist (der volle Name steht beim Drüberfahren). */
    private static String shortName(String n, List<Tile> all) {
        int i = n.indexOf(' ');
        if (i < 0) return n;
        String first = n.substring(0, i + 1).toLowerCase(Locale.ROOT);
        if (all.stream().filter(t -> t.name.toLowerCase(Locale.ROOT).startsWith(first)).count() < 2 && !first.equals("xyzoom ")) return n;
        String r = n.substring(i + 1).replaceAll("(?i)^(private|updadet) +", "").replaceAll("(?i) +pack$", "");
        return r.isBlank() || r.equalsIgnoreCase("pack") ? n : Character.toUpperCase(r.charAt(0)) + r.substring(1);
    }

    /** {x, Breite} vom Filter-Knopf i. */
    private int[] filterPill(int i) {
        int x = midX + 150;
        for (int k = 0; k < i; k++) x += textRenderer.getWidth(FILTERS[k]) + 18;
        return new int[]{x, textRenderer.getWidth(FILTERS[i]) + 14};
    }

    private int tileW() { return stripH < 80 ? 50 : 60; }

    private void drawStrip(DrawContext ctx, int mx, int my) {
        int x = midX + 1, w = ww - leftW - 2;
        ctx.fill(x, stripY, x + w, stripY + 1, sep());
        List<Tile> l = tiles();
        String head = (isAll() ? "Komplett-Sets" : cat() == null ? "" : cat().name()) + " · " + (l.size() - 1);
        ctx.drawText(textRenderer, head, x + 8, stripY + 5, Ui.TEXT, false);
        for (int i = 0; i < 3; i++) {
            int[] p = filterPill(i);
            if (i == filter) Ui.roundHi(ctx, p[0], stripY + 3, p[1], 12, 6, Ui.accent());
            else Ui.box(ctx, p[0], stripY + 3, p[1], 12, Ui.fieldBg(Ui.in(mx, my, p[0], stripY + 2, p[1], 13)), Ui.fieldBorder(), 6);
            ctx.drawText(textRenderer, FILTERS[i], p[0] + 7, stripY + 5, i == filter ? Ui.textOn(Ui.accent()) : Ui.TEXT, false);
        }
        String f = onlyFav ? "★ Nur Favoriten" : "☆ Favoriten";
        ctx.drawText(textRenderer, f, x + w - 10 - textRenderer.getWidth(f), stripY + 5, onlyFav ? Ui.accent() : Ui.MUTED, false);
        int tw = tileW(), th = stripH - 21, ty = stripY + 16;
        stripScroll = Math.max(0, Math.min(Math.max(0, l.size() * (tw + 4) - (w - 14)), stripScroll));
        ctx.enableScissor(x + 5, ty - 1, x + w - 5, ty + th + 1);
        for (int i = 0; i < l.size(); i++) {
            Tile q = l.get(i);
            int tx = x + 8 + i * (tw + 4) - (int) stripScroll;
            if (tx + tw < x || tx > x + w) continue;
            boolean on = chosen(q), hov = Ui.in(mx, my, tx, ty, tw, th);
            Ui.box(ctx, tx, ty, tw, th, on ? Ui.withAlpha(Ui.accent(), 0x40) : (Ui.light ? 0xFF3A3845 : 0x40000000), on ? Ui.accent() : (hov ? Ui.withAlpha(Ui.accent(), 0x90) : Ui.fieldBorder()), 7);
            if (on && Ui.light) Ui.roundHi(ctx, tx + 1, ty + 1, tw - 2, th - 2, 6, 0xFF4B3F7A);
            float cx = tx + tw / 2f, size = th - 22 + (hov ? 3 : 0);
            if (isAll()) {
                String[] show = {"crystal", "totem", "pearl", "obsidian", "mace", "gapple", "cobweb", "bow", "ore"};
                int n = 0;
                for (String s : show) { Cat k = TpCategories.get(s);
                    if (n >= 4 || !has(k, q.id)) continue;
                    drawTex(ctx, raw(k, q.id), k, q.id, cx - 10 + n % 2 * 20, ty + 13 + n / 2 * 19, 16, 0xFFFFFFFF, 100); n++; }
            } else if (cat() != null) drawTex(ctx, raw(cat(), q.id), cat(), q.id, cx, ty + 4 + (th - 18) / 2f, size, 0xFFFFFFFF, 100);
            String nm = Setting.fit(shortName(q.name, l), tw - 6);
            ctx.drawText(textRenderer, nm, tx + (tw - textRenderer.getWidth(nm)) / 2, ty + th - 11, 0xFFF0EEF6, false);
            if (q.fav) ctx.drawText(textRenderer, "★", tx + tw - 10, ty + 3, 0xFFFBBF24, false);
            if (hov) hovered = q.name;
        }
        ctx.disableScissor();
        if (l.size() == 1) {
            String e = TpLibrary.scanning() ? "Texture Packs werden gelesen…" : onlyFav ? "Noch keine Favoriten hier (Rechtsklick auf einen Style)" : "Hier ist noch kein Pack. Zieh Texture Packs einfach in dieses Fenster.";
            ctx.drawText(textRenderer, Setting.fit(e, w - tw - 30), x + tw + 20, ty + th / 2 - 4, Ui.MUTED, false);
        }
        if (hovered != null) {
            int hw = textRenderer.getWidth(hovered) + 12, hx = Math.max(x + 4, Math.min(x + w - hw - 4, mx - hw / 2));
            Ui.roundHi(ctx, hx, ty - 19, hw, 15, 7, 0xF0101018);
            ctx.drawText(textRenderer, hovered, hx + 6, ty - 15, 0xFFFFFFFF, false);
            hovered = null;
        }
    }
    private String hovered;

    // ------------------------------------------------------------ Eingabe

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        Ui.smoothActive = c().smoothFont;
        try { return clicked(click.x(), click.y(), click.button()); } finally { Ui.smoothActive = false; }
    }

    private boolean clicked(double mx, double my, int button) {
        searchFocused = false;
        int x = midX + 1, w = ww - leftW - 2, tw = tileW(), th = stripH - 21, ty = stripY + 16;
        if (Ui.in(mx, my, x, stripY, w, stripH)) {
            if (my < ty) { if (mx > x + w - 90) { onlyFav = !onlyFav; stripScroll = 0; }
                for (int i = 0; i < 3; i++) { int[] p = filterPill(i); if (mx >= p[0] && mx < p[0] + p[1]) { filter = i; stripScroll = 0; } }
                return true; }
            List<Tile> l = tiles();
            for (int i = 0; i < l.size(); i++) {
                int tx = x + 8 + i * (tw + 4) - (int) stripScroll;
                if (!Ui.in(mx, my, tx, ty, tw, th)) continue;
                Tile q = l.get(i);
                if (button == 0) choose(q);
                else if (!q.id.isEmpty()) { String f = sel + "/" + q.id; if (!c().tpFavs.remove(f)) c().tpFavs.add(f); ModConfig.save(); }
                return true;
            }
            return true;
        }
        if (button != 0) return true;
        for (Btn b : buttons()) if (Ui.in(mx, my, b.x, wy + 6, b.w, 17)) { b.run.run(); return true; }
        if (Ui.in(mx, my, wx, wy + topH, leftW, wh - topH)) {
            int sy = wy + topH + 6;
            if (my < sy + 18) { searchFocused = true; return true; }
            int y = sy + 20 - (int) catScroll;
            for (Row r : rows()) { if (my >= y && my < y + r.h && r.key != null) { select(r.key); return true; } y += r.h; }
            return true;
        }
        int rx = wx + ww - rightW, ry = wy + topH + 1;
        if (Ui.in(mx, my, rx, ry, rightW, stageH - 1)) {
            int cy = ry + 3 - (int) ctlScroll;
            for (Ctl k : new ArrayList<>(controls())) {
                if (my >= cy && my < cy + k.h) {
                    if (!(k instanceof Bt) && !(k instanceof Head)) remember();
                    if (k.click(mx, my, rx + 10, cy, rightW - 24)) active = k; else ModConfig.save();
                    return true;
                }
                cy += k.h;
            }
            return true;
        }
        if (Ui.in(mx, my, midX, ry, midW, stageH)) { dragSplit = !isAll(); moveSplit(mx); return true; }
        return true;
    }

    private void moveSplit(double mx) { if (dragSplit) split = (float) Math.max(0.02, Math.min(0.98, (mx - midX - 8) / (midW - 16))); }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (active != null) active.drag(click.x(), wx + ww - rightW + 10, rightW - 24);
        moveSplit(click.x());
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (active != null) { active = null; ModConfig.save(); }
        dragSplit = false;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        if (my >= stripY && mx > midX) stripScroll -= (v + h) * 40;
        else if (mx < midX) catScroll -= v * 24;
        else if (mx > wx + ww - rightW) ctlScroll -= v * 24;
        else step(v > 0 ? -1 : 1);
        return true;
    }

    /** Nächster/vorheriger Style. */
    private void step(int d) {
        List<Tile> l = tiles();
        int i = 0;
        for (int k = 0; k < l.size(); k++) if (chosen(l.get(k))) i = k;
        int n = Math.floorMod(i + d, l.size());
        if (n != i) { choose(l.get(n)); stripScroll = n * (tileW() + 4) - (ww - leftW) / 2f + tileW() / 2f; }
    }

    @Override
    public boolean keyPressed(KeyInput in) {
        int k = in.key();
        if (in.hasCtrlOrCmd() && k == 90) { undo(); return true; }
        if (in.hasCtrlOrCmd() && k == 70) { searchFocused = true; return true; }
        if (searchFocused) {
            if (k == 259 && !search.isEmpty()) search = search.substring(0, search.length() - 1);
            else if (k == 256) { search = ""; searchFocused = false; }
            else if (k == 257) searchFocused = false;
            return true;
        }
        if (k == 263 || k == 262) { step(k == 263 ? -1 : 1); return true; }
        if (k == 265 || k == 264) {
            List<Row> l = rows().stream().filter(r -> r.key != null).toList();
            int i = 0;
            for (int q = 0; q < l.size(); q++) if (l.get(q).key.equals(sel)) i = q;
            select(l.get(Math.floorMod(i + (k == 265 ? -1 : 1), l.size())).key);
            return true;
        }
        return super.keyPressed(in);
    }

    @Override
    public boolean charTyped(CharInput in) {
        if (!searchFocused) return false;
        if (search.length() < 30) search += Character.toString(in.codepoint());
        return true;
    }

    @Override
    public void onFilesDropped(List<Path> paths) {
        int n = TpLibrary.importFiles(paths);
        say(n == 0 ? "Keine Zip und kein neuer Ordner dabei" : n + (n == 1 ? " Pack importiert" : " Packs importiert"));
        if (n > 0) TpLibrary.scanAsync(this::clearTextures);
    }

    /** Beim Schließen automatisch übernehmen. */
    @Override
    public void close() {
        ModConfig.save();
        if (TpStudio.dirty()) TpStudio.apply();
        client.setScreen(parent);
    }

    @Override
    public void removed() { clearTextures(); if (!TpStudio.busy()) TpLibrary.closeAll(); }

    /** Für den automatischen Test. */
    public void testSelect(String k) { select(k); }
    public void testFilter(int f) { filter = f; stripScroll = 0; }

    @Override
    public boolean shouldPause() { return false; }
}
