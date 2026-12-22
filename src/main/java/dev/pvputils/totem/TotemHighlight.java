package dev.pvputils.totem;

import dev.pvputils.config.ModConfig;
import dev.pvputils.ui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;

/** Totem-Highlighter: hebt Totems (auch das Server-Totem) in Inventar, Kisten, Hotbar und Offhand hervor. */
public final class TotemHighlight {
    public static final String[] SHAPES = {"Rahmen", "Ecken", "Kreis", "Unterstrich", "Keine"};
    public static final String[] ANIMS = {"Aus", "Pulsieren", "Blinken", "Lauflicht"};
    /** Zusätzliche Bild-Arten neben den Formen. */
    private static final int FILL = 10, GLOW = 11;
    private static final int STRIPS = 8;
    private static final Map<Integer, Identifier> TEX = new HashMap<>();
    private static long countedAt;
    private static int ownTotems;

    private TotemHighlight() {}

    // ------------------------------------------------------------ Wo

    private static boolean slotOn(Slot slot) {
        ModConfig c = ModConfig.get();
        return c.totemHl && (slot.inventory instanceof PlayerInventory ? c.totemHlInventory : c.totemHlChests);
    }

    public static void slotBack(DrawContext ctx, Slot slot) {
        if (slotOn(slot) && TotemPopTracker.isTotem(slot.getStack())) back(ctx, slot.x, slot.y);
    }

    public static void slotFront(DrawContext ctx, Slot slot) {
        if (!slotOn(slot) || slot.getStack().isEmpty()) return;
        if (TotemPopTracker.isTotem(slot.getStack())) front(ctx, slot.x, slot.y);
        else dim(ctx, slot.x, slot.y);
    }

    public static boolean hotbarOn(ItemStack stack) {
        ModConfig c = ModConfig.get();
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!c.totemHl || mc.player == null || !TotemPopTracker.isTotem(stack)) return false;
        if (c.hideOnTab && mc.currentScreen == null && mc.options.playerListKey.isPressed()) return false;
        return stack == mc.player.getOffHandStack() ? c.totemHlOffhand : c.totemHlHotbar;
    }

    // ------------------------------------------------------------ Zeichnen

    /** Hinter dem Item: Füllung und Schein. */
    public static void back(DrawContext ctx, int x, int y) {
        ModConfig c = ModConfig.get();
        if (c.totemHlFill > 0) draw(ctx, FILL, x, y, c.totemHlFill / 100f);
        if (c.totemHlGlow > 0) draw(ctx, GLOW, x, y, c.totemHlGlow / 100f);
    }

    /** Über dem Item: die Form. */
    public static void front(DrawContext ctx, int x, int y) {
        ModConfig c = ModConfig.get();
        if (c.totemHlShape < SHAPES.length - 1) draw(ctx, c.totemHlShape, x, y, c.totemHlOpacity / 100f);
    }

    public static void dim(DrawContext ctx, int x, int y) {
        int d = ModConfig.get().totemHlDim;
        if (d > 0) ctx.fill(x, y, x + 16, y + 16, Math.round(d * 2.55f) << 24);
    }

    private static void draw(DrawContext ctx, int kind, int x, int y, float alpha) {
        ModConfig c = ModConfig.get();
        float t = (System.currentTimeMillis() % 3_600_000L) / 1000f * c.totemHlSpeed / 10f;
        if (c.totemHlAnim == 1) alpha *= 0.65f + 0.35f * (float) Math.sin(t * Math.PI * 2);
        else if (c.totemHlAnim == 2 && t % 1f >= 0.5f) return;
        boolean low = c.totemHlLow && ownTotems() <= c.totemHlLowCount;
        boolean strips = c.totemHlAnim == 3 || (!low && (c.totemHlRainbow || c.totemHlGradient));

        int size = c.totemHlSize;
        float sf = Ui.guiScale();
        int n = Math.max(8, Math.round(size * sf));
        Identifier tex = texture(kind, n, c.totemHlThickness, c.totemHlRadius, size);
        int x0 = x + (16 - size) / 2, y0 = y + (16 - size) / 2;
        if (!strips) {
            ctx.drawTexture(RenderPipelines.GUI_TEXTURED, tex, x0, y0, 0, 0, size, size, n, n, n, n, argb(alpha, low ? c.totemHlLowColor : c.totemHlColor));
            return;
        }
        // in waagerechten Streifen, damit Verlauf, Regenbogen und Lauflicht möglich sind
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(x0, y0);
        ctx.getMatrices().scale(size / (float) n, size / (float) n);
        for (int i = 0; i < STRIPS; i++) {
            int a = n * i / STRIPS, b = n * (i + 1) / STRIPS;
            float u = (i + 0.5f) / STRIPS;
            int col = low ? c.totemHlLowColor : color(c, u, t);
            if (c.totemHlAnim == 3) {
                float d = Math.abs(u - (t % 1f)); d = Math.min(d, 1 - d);
                col = Ui.brighten(col, Math.max(0, 1 - d * 4) * 0.75f);
            }
            ctx.drawTexture(RenderPipelines.GUI_TEXTURED, tex, 0, a, 0, a, n, b - a, n, n, argb(alpha, col));
        }
        ctx.getMatrices().popMatrix();
    }

    private static int argb(float a, int rgb) { return (Math.max(0, Math.min(255, Math.round(a * 255))) << 24) | (rgb & 0xFFFFFF); }

    private static int color(ModConfig c, float u, float t) {
        if (c.totemHlRainbow) return java.awt.Color.HSBtoRGB((u * 0.5f + t * 0.4f) % 1f, 0.75f, 1f) & 0xFFFFFF;
        if (!c.totemHlGradient) return c.totemHlColor;
        int a = c.totemHlColor, b = c.totemHlColor2, out = 0;
        for (int sh = 16; sh >= 0; sh -= 8) out |= Math.round(((a >> sh) & 255) * (1 - u) + ((b >> sh) & 255) * u) << sh;
        return out;
    }

    /** Eigene Totems (alle 200 ms neu gezählt). */
    private static int ownTotems() {
        long now = System.currentTimeMillis();
        if (now - countedAt > 200) {
            countedAt = now;
            var p = MinecraftClient.getInstance().player;
            int n = 0;
            if (p != null) for (int i = 0; i < p.getInventory().size(); i++) {
                ItemStack s = p.getInventory().getStack(i);
                if (TotemPopTracker.isTotem(s)) n += s.getCount();
            }
            ownTotems = n;
        }
        return ownTotems;
    }

    // ------------------------------------------------------------ Bilder (einmal erzeugt, dann wiederverwendet)

    private static Identifier texture(int kind, int n, int thick, int radius, int size) {
        int key = ((((kind * 512 + n) * 16 + thick) * 16) + radius) * 32 + size;
        Identifier id = TEX.get(key);
        if (id != null) return id;
        NativeImage img = new NativeImage(n, n, false);
        float px = n / (float) size, half = n / 2f, th = Math.max(1, thick / 2f * px);
        float r = kind == 2 ? half : Math.min(half, radius * px);
        for (int py = 0; py < n; py++) for (int pxl = 0; pxl < n; pxl++) {
            // Abstand zum Rand vom abgerundeten Quadrat (innen positiv)
            float dx = Math.abs(pxl + 0.5f - half), dy = Math.abs(py + 0.5f - half);
            float qx = dx - (half - r), qy = dy - (half - r);
            float out = (float) Math.hypot(Math.max(qx, 0), Math.max(qy, 0)) + Math.min(Math.max(qx, qy), 0) - r;
            float d = -out, in = clamp(d + 0.5f), ring = in * clamp(th - d + 0.5f);
            float a = switch (kind) {
                case 1 -> Math.min(dx, dy) > half - 5 * px ? ring : 0;
                case 3 -> n - py <= th ? in : 0;
                case FILL -> in;
                case GLOW -> in * (float) Math.pow(clamp(1 - d / (half * 0.8f)), 1.6);
                default -> ring;
            };
            img.setColorArgb(pxl, py, (Math.round(a * 255) << 24) | 0xFFFFFF);
        }
        id = Identifier.of("pvputils", "dynamic/totemhl_" + key);
        MinecraftClient.getInstance().getTextureManager().registerTexture(id, new NativeImageBackedTexture(() -> "pvputils totem highlight", img));
        TEX.put(key, id);
        return id;
    }

    private static float clamp(float v) { return Math.max(0, Math.min(1, v)); }
}
