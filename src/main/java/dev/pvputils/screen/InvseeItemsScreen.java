package dev.pvputils.screen;

import dev.pvputils.config.ModConfig;
import dev.pvputils.invsee.InvseeOverlay;
import dev.pvputils.ui.Ui;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** "InvSee-Übersicht" (Items zum Zählen) oder "Item Lock" (gesperrte Items) auswählen. */
public class InvseeItemsScreen extends Screen {
    private static final int COLS = 16, ROWS = 5, CELL = 20, PER_ROW = 14;
    private final Screen parent;
    /** true = Item-Lock-Liste bearbeiten, false = InvSee-Liste. */
    private final boolean lock;
    private final List<ItemStack> all = new ArrayList<>();
    private List<ItemStack> filtered = new ArrayList<>();
    private String search = "";
    private boolean searchFocused;
    private int page;
    private boolean draggingBg;
    /** Gezähltes Item, das gerade angeklickt/gezogen wird (-1 = keins). */
    private int pressIdx = -1;
    private boolean movingItem;
    private double pressX, pressY, dragX, dragY;
    private int px, py, pw, ph;
    /** Wird kleiner skaliert, wenn das Fenster nicht auf den Bildschirm passt (z.B. GUI-Größe 4). */
    private float scale = 1f;

    public InvseeItemsScreen(Screen parent) { this(parent, false); }

    /** 0 = InvSee, 1 = Item Lock, 2 = gedroppte Items (eigene Größe) */
    private final int mode;

    public InvseeItemsScreen(Screen parent, boolean lock) { this(parent, lock ? 1 : 0); }

    public InvseeItemsScreen(Screen parent, int mode) {
        super(Text.literal(mode == 1 ? "Item Lock" : mode == 2 ? "Gedroppte Items" : "InvSee-Übersicht"));
        this.parent = parent;
        this.mode = mode;
        this.lock = mode != 0;
        all.addAll(dev.pvputils.util.ItemKeys.allStacks());
        filter();
    }

    private ModConfig c() { return ModConfig.get(); }
    private List<String> list() { return mode == 1 ? c().lockedItems : mode == 2 ? c().droppedItems : c().invseeItems; }
    private int max() { return 42; }
    private int countedRows() { return 3; }
    /** Verschiebung nach oben, weil der Anzeige-Bereich im Lock-Modus fehlt. */
    private int off() { return lock ? -80 : 0; }
    private int extra() { return (countedRows() - 1) * (CELL + 2); }

    private void filter() {
        String q = search.toLowerCase(Locale.ROOT).trim();
        filtered = new ArrayList<>();
        for (ItemStack s : all) {
            if (q.isEmpty() || dev.pvputils.util.ItemKeys.searchText(s).contains(q)) filtered.add(s);
        }
        page = Math.min(page, pages() - 1);
        if (page < 0) page = 0;
    }

    private int pages() { return Math.max(1, (filtered.size() + COLS * ROWS - 1) / (COLS * ROWS)); }

    @Override
    protected void init() {
        pw = COLS * CELL + 28;
        ph = 300 + off() + extra();
        scale = Math.min(1f, Math.min((width - 8) / (float) pw, (height - 8) / (float) ph));
        if (scale < 1f) scale = Ui.crispDown(scale); // scharf: ganze Bildschirm-Pixel pro Spiel-Pixel
        int vw = Math.round(width / scale), vh = Math.round(height / scale);
        px = (vw - pw) / 2;
        py = Math.max(4, (vh - ph) / 2);
    }

    // Layout-Positionen
    private int yDisplay() { return py + 38; }
    private int yToggles() { return py + 50; }
    private int yModes() { return py + 72; }
    private int yBg() { return py + 94; }
    private int yCounted() { return py + 118 + off(); }
    private int yAdd() { return py + 156 + off() + extra(); }
    private int ySearch() { return py + 168 + off() + extra(); }
    private int yGrid() { return py + 190 + off() + extra(); }
    private int cx(int x, int i) { return x + (i % PER_ROW) * (CELL + 2); }
    private int cy(int i) { return yCounted() + 12 + (i / PER_ROW) * (CELL + 2); }

    /** Auf welchen Platz ein gezogenes Item fallen würde. */
    private int dropIndex(double mx, double my) {
        int x = px + 12;
        int col = (int) Math.floor((mx - x + 1) / (CELL + 2));
        int row = (int) Math.floor((my - (yCounted() + 12)) / (CELL + 2));
        col = Math.max(0, Math.min(PER_ROW - 1, col));
        row = Math.max(0, Math.min(countedRows() - 1, row));
        return Math.max(0, Math.min(list().size() - 1, row * PER_ROW + col));
    }

    @Override
    public void render(DrawContext ctx, int rmx, int rmy, float delta) {
        Ui.smoothActive = ModConfig.get().smoothFont;
        Ui.fontScale = scale;
        try { renderInner(ctx, rmx, rmy, delta); } finally { Ui.smoothActive = false; Ui.fontScale = 1f; }
    }

    private void renderInner(DrawContext ctx, int rmx, int rmy, float delta) {
        super.render(ctx, rmx, rmy, delta);
        int mx = Math.round(rmx / scale), my = Math.round(rmy / scale);
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().scale(scale, scale);
        ModConfig cfg = c();
        Ui.box(ctx, px, py, pw, ph, 0xF5131418, Ui.BORDER);
        // Kopf
        ItemStack icon = new ItemStack(mode == 1 ? Items.ELYTRA : mode == 2 ? Items.DIAMOND_SWORD : Items.TOTEM_OF_UNDYING);
        ctx.drawItem(icon, px + 8, py + 7);
        ctx.drawText(textRenderer, getTitle().getString(), px + 30, py + 6, Ui.TEXT, false);
        ctx.drawText(textRenderer, mode == 1 ? "Gesperrte Items kann man nicht droppen" : mode == 2 ? "Größe pro Item stellst du danach im Menü ein" : "Was beim /invsee gezählt wird", px + 30, py + 17, Ui.MUTED, false);
        int bx = px + pw - 58;
        Ui.button(ctx, textRenderer, bx, py + 7, 50, 18, "Fertig", Ui.in(mx, my, bx, py + 7, 50, 18), true);
        ctx.fill(px + 1, py + 30, px + pw - 1, py + 31, Ui.accent());

        int x = px + 12, w = pw - 24;
        if (!lock) {
        section(ctx, "Anzeige", x, yDisplay(), w, null);
        int tw = (w - 8) / 3;
        toggleBox(ctx, x, yToggles(), tw, "Übersicht", cfg.invseeSummary);
        toggleBox(ctx, x + tw + 4, yToggles(), tw, "Item-Namen", cfg.invseeItemNames);
        toggleBox(ctx, x + 2 * (tw + 4), yToggles(), tw, "Jede Kiste", cfg.invseeEveryChest);

        int mw = (w - 8) / 4;
        seg(ctx, x, yModes(), mw, "Liste", !cfg.invseeSeparate, mx, my);
        seg(ctx, x + mw + 4, yModes(), mw, "Einzeln", cfg.invseeSeparate, mx, my);
        int rw = w - 2 * (mw + 4);
        Ui.button(ctx, textRenderer, x + 2 * (mw + 4), yModes(), rw, 18, "Positionen zurücksetzen",
                Ui.in(mx, my, x + 2 * (mw + 4), yModes(), rw, 18), false);

        Ui.box(ctx, x, yBg(), w, 18, 0xFF1D1F24, Ui.FIELD_BORDER);
        ctx.drawText(textRenderer, "Hintergrund  " + cfg.invseeBackground + "%", x + 6, yBg() + 5, Ui.TEXT, false);
        Ui.slider(ctx, x + w / 2, yBg() + 5, w / 2 - 10, cfg.invseeBackground / 100f);
        }

        List<String> lst = list();
        section(ctx, (mode == 1 ? "Gesperrte Items" : mode == 2 ? "Ausgewählte Items" : "Gezählte Items") + " (klicken = weg, ziehen = verschieben)", x, yCounted(), w, lst.size() + "/" + max());
        int target = movingItem ? dropIndex(mx, my) : -1;
        for (int i = 0; i < lst.size(); i++) {
            int ix = cx(x, i), iy = cy(i);
            boolean hover = !movingItem && Ui.in(mx, my, ix, iy, CELL, CELL);
            boolean picked = movingItem && i == pressIdx;
            int border = i == target && movingItem ? 0xFFFFFFFF : hover ? Ui.RED : Ui.accent();
            Ui.box(ctx, ix, iy, CELL, CELL, hover ? 0xFF3A1D1D : 0xFF1D1F24, border);
            if (!picked) ctx.drawItem(InvseeOverlay.iconFor(lst.get(i)), ix + 2, iy + 2);
        }
        if (movingItem && pressIdx >= 0 && pressIdx < lst.size()) {
            // Einfüge-Strich und das Item an der Maus
            int tx = target > pressIdx ? cx(x, target) + CELL + 1 : cx(x, target) - 2;
            ctx.fill(tx, cy(target), tx + 1, cy(target) + CELL, 0xFFFFFFFF);
            ctx.drawItem(InvseeOverlay.iconFor(lst.get(pressIdx)), mx - 8, my - 8);
        }
        if (lst.isEmpty()) ctx.drawText(textRenderer, "Noch keine – unten anklicken", x, yCounted() + 18, Ui.MUTED, false);

        section(ctx, "Items hinzufügen", x, yAdd(), w, "Seite " + (page + 1) + "/" + pages() + ", " + filtered.size() + " Items");
        int sw = w - 2 * 22;
        Ui.box(ctx, x, ySearch(), sw - 4, 18, Ui.FIELD, searchFocused ? Ui.accent() : Ui.FIELD_BORDER);
        String shown = search.isEmpty() && !searchFocused ? "Item suchen, z.B. perle oder apfel" : search + (searchFocused && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
        ctx.drawText(textRenderer, shown, x + 6, ySearch() + 5, search.isEmpty() && !searchFocused ? 0xFF6B6F78 : Ui.TEXT, false);
        Ui.button(ctx, textRenderer, x + sw, ySearch(), 18, 18, "<", Ui.in(mx, my, x + sw, ySearch(), 18, 18), false);
        Ui.button(ctx, textRenderer, x + sw + 22, ySearch(), 18, 18, ">", Ui.in(mx, my, x + sw + 22, ySearch(), 18, 18), false);

        ItemStack hovered = null;
        int start = page * COLS * ROWS;
        for (int i = 0; i < COLS * ROWS && start + i < filtered.size(); i++) {
            ItemStack s = filtered.get(start + i);
            int gx = x + (i % COLS) * CELL, gy = yGrid() + (i / COLS) * CELL;
            boolean counted = lst.contains(dev.pvputils.util.ItemKeys.key(s));
            boolean hover = Ui.in(mx, my, gx, gy, CELL - 1, CELL - 1);
            Ui.box(ctx, gx, gy, CELL - 1, CELL - 1, hover ? 0xFF2A2D34 : 0xFF1B1D22, counted ? Ui.accent() : Ui.BORDER);
            ctx.drawItem(s, gx + 1, gy + 1);
            if (hover) hovered = s;
        }
        if (lst.size() >= max()) ctx.drawText(textRenderer, "Maximal " + max() + " Items", x, py + ph - 10, Ui.RED, false);
        ctx.getMatrices().popMatrix();
        if (hovered != null) ctx.drawTooltip(textRenderer, dev.pvputils.util.ItemKeys.name(hovered), rmx, rmy);
    }

    private void section(DrawContext ctx, String title, int x, int y, int w, String right) {
        ctx.drawText(textRenderer, title, x, y, Ui.MUTED, false);
        int lx = x + textRenderer.getWidth(title) + 6;
        int rx = x + w;
        if (right != null) {
            rx = x + w - textRenderer.getWidth(right);
            ctx.drawText(textRenderer, right, rx, y, Ui.MUTED, false);
            rx -= 6;
        }
        if (rx > lx) ctx.fill(lx, y + 4, rx, y + 5, Ui.BORDER);
    }

    private void toggleBox(DrawContext ctx, int x, int y, int w, String label, boolean on) {
        Ui.box(ctx, x, y, w, 18, 0xFF1D1F24, Ui.FIELD_BORDER);
        ctx.drawText(textRenderer, label, x + 6, y + 5, on ? Ui.TEXT : Ui.MUTED, false);
        Ui.toggle(ctx, x + w - 27, y + 3, on);
    }

    private void seg(DrawContext ctx, int x, int y, int w, String label, boolean sel, int mx, int my) {
        if (sel) Ui.box(ctx, x, y, w, 18, Ui.withAlpha(Ui.accent(), 90), Ui.accent());
        else Ui.box(ctx, x, y, w, 18, Ui.in(mx, my, x, y, w, 18) ? 0xFF24262C : 0xFF1D1F24, Ui.FIELD_BORDER);
        ctx.drawText(textRenderer, label, x + (w - textRenderer.getWidth(label)) / 2, y + 5, Ui.TEXT, false);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() != 0) return super.mouseClicked(click, doubled);
        double mx = click.x() / scale, my = click.y() / scale;
        ModConfig cfg = c();
        int x = px + 12, w = pw - 24;
        searchFocused = false;
        if (Ui.in(mx, my, px + pw - 58, py + 7, 50, 18)) { close(); return true; }
        int tw = (w - 8) / 3;
        if (!lock) {
        if (Ui.in(mx, my, x, yToggles(), tw, 18)) { cfg.invseeSummary = !cfg.invseeSummary; return save(); }
        if (Ui.in(mx, my, x + tw + 4, yToggles(), tw, 18)) { cfg.invseeItemNames = !cfg.invseeItemNames; return save(); }
        if (Ui.in(mx, my, x + 2 * (tw + 4), yToggles(), tw, 18)) { cfg.invseeEveryChest = !cfg.invseeEveryChest; return save(); }
        int mw = (w - 8) / 4;
        if (Ui.in(mx, my, x, yModes(), mw, 18)) { cfg.invseeSeparate = false; return save(); }
        if (Ui.in(mx, my, x + mw + 4, yModes(), mw, 18)) { cfg.invseeSeparate = true; return save(); }
        if (Ui.in(mx, my, x + 2 * (mw + 4), yModes(), w - 2 * (mw + 4), 18)) { InvseeOverlay.resetPositions(); return true; }
        if (Ui.in(mx, my, x + w / 2 - 6, yBg(), w / 2, 18)) { draggingBg = true; setBg(mx); return true; }
        }
        List<String> lst = list();
        for (int i = 0; i < lst.size(); i++) {
            if (Ui.in(mx, my, cx(x, i), cy(i), CELL, CELL)) {
                // Erst beim Loslassen entscheiden: nicht bewegt = entfernen, gezogen = verschieben
                pressIdx = i; movingItem = false; pressX = mx; pressY = my;
                return true;
            }
        }
        int sw = w - 2 * 22;
        if (Ui.in(mx, my, x, ySearch(), sw - 4, 18)) { searchFocused = true; return true; }
        if (Ui.in(mx, my, x + sw, ySearch(), 18, 18)) { page = Math.max(0, page - 1); return true; }
        if (Ui.in(mx, my, x + sw + 22, ySearch(), 18, 18)) { page = Math.min(pages() - 1, page + 1); return true; }
        int start = page * COLS * ROWS;
        for (int i = 0; i < COLS * ROWS && start + i < filtered.size(); i++) {
            int gx = x + (i % COLS) * CELL, gy = yGrid() + (i / COLS) * CELL;
            if (Ui.in(mx, my, gx, gy, CELL - 1, CELL - 1)) {
                String id = dev.pvputils.util.ItemKeys.key(filtered.get(start + i));
                if (lst.contains(id)) lst.remove(id);
                else if (lst.size() < max()) lst.add(id);
                return save();
            }
        }
        return super.mouseClicked(click, doubled);
    }

    /** Für den automatischen Test: Suchtext setzen. */
    public void testSearch(String q) { search = q; page = 0; filter(); }

    public int testAllCount() { return all.size(); }
    public int testFilteredCount() { return filtered.size(); }

    /** Für den automatischen Test: Item von Platz "from" auf Platz "to" ziehen (über die echten Maus-Funktionen). */
    public void testDrag(int from, int to) {
        int x = px + 12;
        var b = new net.minecraft.client.input.MouseInput(0, 0);
        double fx = (cx(x, from) + 10) * scale, fy = (cy(from) + 10) * scale;
        double tx = (cx(x, to) + 10) * scale, ty = (cy(to) + 10) * scale;
        mouseClicked(new Click(fx, fy, b), false);
        mouseDragged(new Click((fx + tx) / 2, (fy + ty) / 2, b), 0, 0);
        mouseDragged(new Click(tx, ty, b), 0, 0);
        mouseReleased(new Click(tx, ty, b));
    }

    private void setBg(double mx) {
        int x = px + 12, w = pw - 24;
        float f = (float) ((mx - (x + w / 2)) / (w / 2 - 10));
        c().invseeBackground = Math.round(Math.max(0, Math.min(1, f)) * 100);
    }

    private boolean save() { ModConfig.save(); return true; }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (draggingBg) { setBg(click.x() / scale); return true; }
        if (pressIdx >= 0) {
            double mx = click.x() / scale, my = click.y() / scale;
            if (!movingItem && Math.abs(mx - pressX) + Math.abs(my - pressY) > 4) movingItem = true;
            return true;
        }
        return super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (draggingBg) { draggingBg = false; ModConfig.save(); }
        if (pressIdx >= 0) {
            List<String> lst = list();
            if (pressIdx < lst.size()) {
                if (movingItem) {
                    int to = dropIndex(click.x() / scale, click.y() / scale);
                    String id = lst.remove(pressIdx);
                    lst.add(Math.min(to, lst.size()), id);
                } else {
                    lst.remove(pressIdx);
                }
                ModConfig.save();
            }
            pressIdx = -1;
            movingItem = false;
            return true;
        }
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        if (v < 0) page = Math.min(pages() - 1, page + 1);
        else if (v > 0) page = Math.max(0, page - 1);
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (searchFocused) {
            int k = input.key();
            if (k == 259) { if (!search.isEmpty()) { search = search.substring(0, search.length() - 1); filter(); } return true; }
            if (k == 256 || k == 257 || k == 335) { searchFocused = false; return true; }
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (searchFocused) {
            if (search.length() < 40) { search += Character.toString(input.codepoint()); page = 0; filter(); }
            return true;
        }
        return super.charTyped(input);
    }

    @Override
    public void close() {
        ModConfig.save();
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() { return false; }
}
