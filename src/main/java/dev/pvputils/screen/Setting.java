package dev.pvputils.screen;

import dev.pvputils.ui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/** Eine Zeile im Einstellungsmenü. */
public abstract class Setting {
    public static final int H = 26;
    public final String label;
    public final String desc;

    protected Setting(String label, String desc) { this.label = label; this.desc = desc; }

    protected static TextRenderer tr() { return MinecraftClient.getInstance().textRenderer; }

    /** Breite vom Bedienelement rechts (für das Kürzen der Texte). */
    protected int controlWidth(int w) { return 0; }

    public static String fit(String s, int max) {
        if (tr().getWidth(s) <= max) return s;
        while (s.length() > 1 && tr().getWidth(s + "…") > max) s = s.substring(0, s.length() - 1);
        return s + "…";
    }

    /** Letzte Zeile einer Gruppe: keine Trennlinie darunter. */
    public boolean noLine;

    public void render(DrawContext c, int x, int y, int w, int mx, int my) {
        int avail = w - controlWidth(w) - 8;
        c.drawText(tr(), fit(label, avail), x, y + 4, Ui.TEXT, false);
        c.drawText(tr(), fit(desc, avail), x, y + 14, Ui.MUTED, false);
        if (!noLine) c.fill(x, y + H - 1, x + w, y + H, Ui.line());
        renderControl(c, x, y, w, mx, my);
    }

    protected abstract void renderControl(DrawContext c, int x, int y, int w, int mx, int my);

    /** @return true, wenn der Klick verwendet wurde */
    public boolean click(double mx, double my, int x, int y, int w) { return false; }
    public void drag(double mx, int x, int w) {}
    public void release() {}
    public boolean key(int key, boolean ctrl) { return false; }
    public boolean chr(String s) { return false; }
    public void unfocus() {}

    // ------------------------------------------------------------------ Typen

    /** Zwischenüberschrift ohne Bedienelement. */
    public static class Header extends Setting {
        public Header(String l) { super(l, ""); }
        @Override public void render(DrawContext c, int x, int y, int w, int mx, int my) {
            // Überschrift über der eigenen Karte der Gruppe
            c.drawText(tr(), label, x, y + 3, Ui.headOverride != 0 ? Ui.headOverride : Ui.accent(), false);
        }
        @Override protected void renderControl(DrawContext c, int x, int y, int w, int mx, int my) {}
    }

    public static class Toggle extends Setting {
        private final Supplier<Boolean> get; private final Consumer<Boolean> set;
        public Toggle(String l, String d, Supplier<Boolean> get, Consumer<Boolean> set) { super(l, d); this.get = get; this.set = set; }
        @Override protected int controlWidth(int w) { return 24; }
        @Override protected void renderControl(DrawContext c, int x, int y, int w, int mx, int my) { Ui.toggle(c, x + w - 24, y + 7, get.get()); }
        @Override public boolean click(double mx, double my, int x, int y, int w) { set.accept(!get.get()); return true; }
    }

    public static class Slider extends Setting {
        private final int min, max; private final IntSupplier get; private final Consumer<Integer> set; private final IntFunction<String> fmt;
        private boolean dragging;
        public Slider(String l, String d, int min, int max, IntSupplier get, Consumer<Integer> set, IntFunction<String> fmt) {
            super(l, d); this.min = min; this.max = max; this.get = get; this.set = set; this.fmt = fmt;
        }
        private int sx(int x, int w) { return x + w - 120; }
        @Override protected int controlWidth(int w) { return 124; }
        @Override protected void renderControl(DrawContext c, int x, int y, int w, int mx, int my) {
            int v = get.getAsInt();
            Ui.slider(c, sx(x, w), y + 9, 80, (v - min) / (float) (max - min));
            String s = fmt.apply(v);
            c.drawText(tr(), s, x + w - tr().getWidth(s), y + 9, Ui.TEXT, false);
        }
        @Override public boolean click(double mx, double my, int x, int y, int w) {
            if (mx < sx(x, w) - 4 || mx > sx(x, w) + 84) return false;
            dragging = true; drag(mx, x, w); return true;
        }
        @Override public void drag(double mx, int x, int w) {
            if (!dragging) return;
            float f = (float) ((mx - sx(x, w)) / 80.0);
            f = Math.max(0, Math.min(1, f));
            set.accept(Math.round(min + f * (max - min)));
        }
        @Override public void release() { dragging = false; }
    }

    public static class Cycle extends Setting {
        private final String[] options; private final IntSupplier get; private final Consumer<Integer> set;
        public Cycle(String l, String d, String[] options, IntSupplier get, Consumer<Integer> set) { super(l, d); this.options = options; this.get = get; this.set = set; }
        private int bw() { int m = 0; for (String o : options) m = Math.max(m, tr().getWidth(o)); return m + 24; }
        @Override protected int controlWidth(int w) { return bw(); }
        @Override protected void renderControl(DrawContext c, int x, int y, int w, int mx, int my) {
            int bw = bw(), bx = x + w - bw;
            boolean hover = Ui.in(mx, my, bx, y + 4, bw, 17);
            Ui.box(c, bx, y + 4, bw, 17, Ui.fieldBg(hover), Ui.fieldBorder(), 6);
            int i = Math.floorMod(get.getAsInt(), options.length);
            c.drawText(tr(), options[i], bx + 6, y + 9, Ui.TEXT, false);
            c.drawText(tr(), "›", bx + bw - 10, y + 9, Ui.MUTED, false);
        }
        @Override public boolean click(double mx, double my, int x, int y, int w) {
            set.accept(Math.floorMod(get.getAsInt() + 1, options.length)); return true;
        }
    }

    public static class Colors extends Setting {
        private final int[] presets; private final IntSupplier get; private final Consumer<Integer> set;
        public Colors(String l, String d, int[] presets, IntSupplier get, Consumer<Integer> set) { super(l, d); this.presets = presets; this.get = get; this.set = set; }
        private int startX(int x, int w) { return x + w - presets.length * 14 + 2; }
        @Override protected int controlWidth(int w) { return presets.length * 14; }
        @Override protected void renderControl(DrawContext c, int x, int y, int w, int mx, int my) {
            int sx = startX(x, w), cur = get.getAsInt() | 0xFF000000;
            for (int i = 0; i < presets.length; i++) {
                int px = sx + i * 14;
                if ((presets[i] | 0xFF000000) == cur) Ui.roundHi(c, px - 2, y + 5, 14, 14, 7, Ui.light ? 0xFF1C1B22 : 0xFFFFFFFF);
                Ui.roundHi(c, px - 1, y + 6, 12, 12, 6, presets[i] | 0xFF000000);
            }
        }
        @Override public boolean click(double mx, double my, int x, int y, int w) {
            int sx = startX(x, w);
            for (int i = 0; i < presets.length; i++) {
                if (Ui.in(mx, my, sx + i * 14 - 2, y + 4, 14, 16)) { set.accept(presets[i] | 0xFF000000); return true; }
            }
            return false;
        }
    }

    /** Farbwähler: ein paar feste Farben und ein Regenbogen-Balken für jede beliebige Farbe. */
    public static class ColorPick extends Setting {
        private static final int[] PRESETS = {0xF87171, 0xFBBF24, 0x34D399, 0x22D3EE, 0x60A5FA, 0x8B5CF6, 0xF4F4F5};
        private static final int BAR = 60;
        private final IntSupplier get; private final Consumer<Integer> set;
        private boolean dragging;
        public ColorPick(String l, String d, IntSupplier get, Consumer<Integer> set) { super(l, d); this.get = get; this.set = set; }
        private int barX(int x, int w) { return x + w - BAR; }
        private int sw(int x, int w) { return barX(x, w) - 6 - PRESETS.length * 13; }
        @Override protected int controlWidth(int w) { return PRESETS.length * 13 + 6 + BAR; }
        private static net.minecraft.util.Identifier hueTex;
        /** Farbverlauf einmal als kleine Textur statt 60 einzelner Striche pro Bild. */
        static net.minecraft.util.Identifier hueTex() {
            if (hueTex == null) {
                net.minecraft.client.texture.NativeImage img = new net.minecraft.client.texture.NativeImage(BAR, 1, false);
                for (int i = 0; i < BAR; i++) img.setColorArgb(i, 0, 0xFF000000 | hue(i / (float) BAR));
                hueTex = net.minecraft.util.Identifier.of("pvputils", "dynamic/hue");
                net.minecraft.client.MinecraftClient.getInstance().getTextureManager().registerTexture(hueTex,
                        new net.minecraft.client.texture.NativeImageBackedTexture(() -> "pvputils hue", img));
            }
            return hueTex;
        }
        static int hue(float h) { return java.awt.Color.HSBtoRGB(h, 0.62f, 1f) & 0xFFFFFF; }
        @Override protected void renderControl(DrawContext c, int x, int y, int w, int mx, int my) {
            int cur = get.getAsInt() & 0xFFFFFF, sx = sw(x, w);
            for (int i = 0; i < PRESETS.length; i++) {
                int px = sx + i * 13;
                if (PRESETS[i] == cur) Ui.roundHi(c, px - 1, y + 6, 12, 12, 6, Ui.light ? 0xFF1C1B22 : 0xFFFFFFFF);
                Ui.roundHi(c, px, y + 7, 10, 10, 5, 0xFF000000 | PRESETS[i]);
            }
            int bx = barX(x, w);
            // Farbbalken mit runden Enden
            Ui.roundHi(c, bx, y + 8, 8, 8, 4, 0xFF000000 | hue(0));
            Ui.roundHi(c, bx + BAR - 8, y + 8, 8, 8, 4, 0xFF000000 | hue((BAR - 1) / (float) BAR));
            c.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, hueTex(), bx + 4, y + 8, 4, 0, BAR - 8, 8, BAR - 8, 1, BAR, 1, 0xFFFFFFFF);
            float[] hsb = java.awt.Color.RGBtoHSB((cur >> 16) & 255, (cur >> 8) & 255, cur & 255, null);
            boolean preset = false;
            for (int p : PRESETS) if (p == cur) preset = true;
            if (!preset) {
                int kx = bx + Math.round(hsb[0] * (BAR - 1));
                Ui.roundHi(c, kx - 2.5f, y + 5, 6, 14, 3, 0xFFFFFFFF);
                Ui.roundHi(c, kx - 1.5f, y + 6, 4, 12, 2, 0xFF000000 | cur);
            }
        }
        @Override public boolean click(double mx, double my, int x, int y, int w) {
            int sx = sw(x, w);
            for (int i = 0; i < PRESETS.length; i++) if (Ui.in(mx, my, sx + i * 13 - 1, y + 4, 13, 16)) { set.accept(PRESETS[i]); return true; }
            int bx = barX(x, w);
            if (mx >= bx - 2 && mx <= bx + BAR + 2) { dragging = true; drag(mx, x, w); return true; }
            return false;
        }
        @Override public void drag(double mx, int x, int w) {
            if (!dragging) return;
            float f = (float) ((mx - barX(x, w)) / (BAR - 1));
            set.accept(hue(Math.max(0f, Math.min(0.999f, f))));
        }
        @Override public void release() { dragging = false; }
    }

    /** Farbe auf einem Knopf, der den Farbkreis aufklappt. */
    public static class Wheel extends Setting {
        public interface Open { void at(int x, int y); }
        private final IntSupplier get; private final Open open;
        public Wheel(String l, String d, IntSupplier get, Open open) { super(l, d); this.get = get; this.open = open; }
        private static final String TEXT = "Farbe wählen";
        private int bw() { return tr().getWidth(TEXT) + 32; }
        @Override protected int controlWidth(int w) { return bw(); }
        @Override protected void renderControl(DrawContext c, int x, int y, int w, int mx, int my) {
            int bw = bw(), bx = x + w - bw; boolean hover = Ui.in(mx, my, bx, y + 4, bw, 17);
            Ui.box(c, bx, y + 4, bw, 17, Ui.fieldBg(hover), Ui.fieldBorder(), 6);
            Ui.roundHi(c, bx + 5, y + 7, 11, 11, 5.5f, Ui.light ? 0x33000000 : 0xFFFFFFFF); Ui.roundHi(c, bx + 6, y + 8, 9, 9, 4.5f, 0xFF000000 | get.getAsInt());
            c.drawText(tr(), TEXT, bx + 22, y + 9, Ui.TEXT, false);
        }
        @Override public boolean click(double mx, double my, int x, int y, int w) { if (!Ui.in(mx, my, x + w - bw(), y + 4, bw(), 17)) return false; open.at(x + w, y); return true; }
    }

    public static class Button extends Setting {
        private final String text; private final Runnable action; private final boolean primary;
        public Button(String l, String d, String text, boolean primary, Runnable action) { super(l, d); this.text = text; this.action = action; this.primary = primary; }
        private int bw() { return tr().getWidth(text) + 16; }
        @Override protected int controlWidth(int w) { return bw(); }
        @Override protected void renderControl(DrawContext c, int x, int y, int w, int mx, int my) {
            int bw = bw();
            Ui.button(c, tr(), x + w - bw, y + 4, bw, 17, text, Ui.in(mx, my, x + w - bw, y + 4, bw, 17), primary);
        }
        @Override public boolean click(double mx, double my, int x, int y, int w) {
            if (!Ui.in(mx, my, x + w - bw(), y + 4, bw(), 17)) return false;
            action.run(); return true;
        }
    }

    public static class TextInput extends Setting {
        private final Supplier<String> get; private final Consumer<String> set; private final String placeholder;
        private boolean focused; private int tick;
        public TextInput(String l, String d, String placeholder, Supplier<String> get, Consumer<String> set) { super(l, d); this.placeholder = placeholder; this.get = get; this.set = set; }
        protected int fw(int w) { return Math.min(150, w * 2 / 5); }
        protected int max() { return 120; }
        @Override protected int controlWidth(int w) { return fw(w); }
        @Override protected void renderControl(DrawContext c, int x, int y, int w, int mx, int my) {
            int fw = fw(w), fx = x + w - fw;
            Ui.box(c, fx, y + 4, fw, 17, Ui.inputBg(), focused ? Ui.accent() : Ui.inputBorder(), 6);
            String v = get.get();
            String shown = v.isEmpty() && !focused ? placeholder : v;
            // nur das Ende anzeigen, wenn zu lang
            while (tr().getWidth(shown) > fw - 12 && shown.length() > 1) shown = shown.substring(1);
            c.drawText(tr(), shown, fx + 5, y + 9, v.isEmpty() && !focused ? Ui.MUTED : Ui.TEXT, false);
            if (focused && (tick++ / 20) % 2 == 0) {
                int cx = fx + 5 + tr().getWidth(shown);
                c.fill(cx, y + 8, cx + 1, y + 18, Ui.TEXT);
            }
        }
        @Override public boolean click(double mx, double my, int x, int y, int w) {
            focused = Ui.in(mx, my, x + w - fw(w), y + 4, fw(w), 17);
            return focused;
        }
        @Override public void unfocus() { focused = false; }
        @Override public boolean key(int key, boolean ctrl) {
            if (!focused) return false;
            String v = get.get();
            if (key == 259) { // Backspace
                if (!v.isEmpty()) set.accept(ctrl ? "" : v.substring(0, v.length() - 1));
                return true;
            }
            if (key == 257 || key == 335) { focused = false; return true; } // Enter
            if (ctrl && key == 86) { // Strg+V
                String p = v + MinecraftClient.getInstance().keyboard.getClipboard().replace("\n", "").replace("\r", ""); set.accept(p.length() > max() ? p.substring(0, max()) : p);
                return true;
            }
            return key != 256; // Escape schließt trotzdem
        }
        @Override public boolean chr(String s) {
            if (!focused) return false;
            if (get.get().length() < max()) set.accept(get.get() + s);
            return true;
        }
    }

    /** Auto-Text: Feld für die Nachricht, rechts die Taste. */
    public static class KeyText extends TextInput {
        private static final int KEY = 74;
        private final dev.pvputils.config.ModConfig.KeyText t; private boolean waiting;
        public KeyText(int n, dev.pvputils.config.ModConfig.KeyText t) { super("Text " + n, "Auto-Text: Nachricht oder /Befehl auf eine Taste legen", n == 1 ? "z. B. gg oder /spawn" : "Text oder /Befehl", () -> t.text, v -> t.text = v); this.t = t; }
        @Override protected int fw(int w) { return w; }
        @Override protected int max() { return 240; }
        @Override public void render(DrawContext c, int x, int y, int w, int mx, int my) {
            super.renderControl(c, x, y, w - KEY - 5, mx, my); int kx = x + w - KEY; boolean hov = Ui.in(mx, my, kx, y + 4, KEY, 17), bad = !waiting && dev.pvputils.text.AutoText.taken(t.key);
            Ui.box(c, kx, y + 4, KEY, 17, waiting ? Ui.withAlpha(Ui.accent(), 0x40) : Ui.inputBg(), waiting || hov ? Ui.withAlpha(Ui.accent(), 0xB0) : bad ? 0x90F59E0B : Ui.inputBorder(), 6);
            String s = fit(waiting ? "Taste …" : t.key.isEmpty() ? "Keine Taste" : dev.pvputils.text.AutoText.show(t.key), KEY - 8);
            c.drawText(tr(), s, kx + (KEY - tr().getWidth(s)) / 2, y + 9, !waiting && t.key.isEmpty() ? Ui.MUTED : Ui.TEXT, false);
        }
        @Override public boolean click(double mx, double my, int x, int y, int w) {
            if (Ui.in(mx, my, x + w - KEY, y + 4, KEY, 17)) { waiting = !waiting; return true; }
            return super.click(mx, my, x, y, w - KEY - 5);
        }
        @Override public void unfocus() { super.unfocus(); waiting = false; }
        @Override public boolean key(int key, boolean ctrl) {
            if (!waiting) return super.key(key, ctrl);
            if (key == 256 || key == 259 || key == 261) t.key = ""; else if (key > 0) t.key = dev.pvputils.text.AutoText.keyName(key); // Escape, Rücktaste, Entf = keine Taste
            waiting = false; return true;
        }
        /** Seitentasten der Maus gehen auch. */
        public boolean mouse(int button) { if (!waiting || button < 2) return false; t.key = dev.pvputils.text.AutoText.mouseName(button); waiting = false; return true; }
        @Override public boolean chr(String s) { return waiting || super.chr(s); }
    }
}
