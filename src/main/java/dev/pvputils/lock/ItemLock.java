package dev.pvputils.lock;

import dev.pvputils.config.ModConfig;
import dev.pvputils.ui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * Item Lock: gesperrte Item-Typen können nicht gedroppt werden
 * (Q, Strg+Q, aus dem Inventar werfen). Im Inventar verschieben geht weiter.
 */
public final class ItemLock {
    private static long lastBlockMsg;

    private ItemLock() {}

    /** Schlüssel des Items (Tränke mit Sorte). */
    public static String id(ItemStack stack) { return dev.pvputils.util.ItemKeys.key(stack); }

    public static boolean isLocked(ItemStack stack) {
        ModConfig c = ModConfig.get();
        if (!c.lockEnabled || stack == null || stack.isEmpty()) return false;
        for (String e : c.lockedItems) if (dev.pvputils.util.ItemKeys.matches(e, stack)) return true;
        return false;
    }

    /** Sperrt/entsperrt den Typ dieses Items. */
    public static void toggle(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            actionbar(Text.literal("Nimm ein Item in die Hand, um es zu sperren").formatted(Formatting.GRAY));
            return;
        }
        ModConfig c = ModConfig.get();
        String id = id(stack);
        boolean nowLocked;
        if (c.lockedItems.contains(id)) { c.lockedItems.remove(id); nowLocked = false; }
        else { c.lockedItems.add(id); nowLocked = true; }
        ModConfig.save();
        actionbar(Text.empty()
                .append(stack.getItem().getName().copy().formatted(Formatting.WHITE))
                .append(Text.literal(nowLocked ? " gesperrt" : " entsperrt").formatted(nowLocked ? Formatting.GREEN : Formatting.RED)));
    }

    /** Wird aufgerufen, wenn ein Drop verhindert wurde. */
    public static void blocked(ItemStack stack) {
        if (!ModConfig.get().lockMessage) return;
        long now = System.currentTimeMillis();
        if (now - lastBlockMsg < 800) return;
        lastBlockMsg = now;
        actionbar(Text.empty()
                .append(stack.getItem().getName().copy().formatted(Formatting.WHITE))
                .append(Text.literal(" ist gesperrt – Drop verhindert").formatted(Formatting.GOLD)));
    }

    private static void actionbar(Text text) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) mc.player.sendMessage(text, true);
    }

    public static final String[] STYLES = {"Klassisch", "Rund", "Mini", "Breit", "Herz", "Tresor", "Zahlenschloss", "Schmal"};
    public static final String[] MATERIALS = {"Gold", "Silber", "Eisen", "Kupfer", "Diamant", "Netherite", "Smaragd", "Amethyst", "Rubin", "Obsidian"};
    public static final String[] CORNERS = {"Oben links", "Oben rechts", "Unten links", "Unten rechts"};

    /** Pixel-Bilder der Schlösser: o Umriss, h Glanz, b Grundfarbe, s Schatten, k Schlüsselloch, . frei */
    private static final String[][] SPRITES = {
        { "..ooo..", ".obbbo.", "obo.obo", "obo.obo", "ooooooo", "ohhhbbo", "ohbkbso", "obbkbso", "obbbsso", "ooooooo" },
        { "..ooo..", ".obbbo.", ".ob.bo.", ".ob.bo.", ".ooooo.", "ohhbbbo", "ohbkbso", "obbkbso", ".obsso.", "..ooo.." },
        { ".ooo.", "ob.bo", "ooooo", "ohbbo", "obkso", "obsso", "ooooo" },
        { "..ooooo..", ".obbbbbo.", ".ob...bo.", "ooooooooo", "ohhhbbbbo", "ohbbkbbso", "ohbbkbbso", "obbbbssso", "ooooooooo" },
        { "...ooo...", "..obbbo..", "..ob.bo..", ".oo...oo.", "ohhoooboo", "ohhbbbbso", "ohbbkbbso", ".obbkbso.", "..obsso..", "...oso...", "....o...." },
        { "..oooo..", ".obbbbo.", ".ob..bo.", ".ob..bo.", "oooooooo", "ohhhbbbo", "ohbkkbso", "ohbkkbso", "obbbkbso", "obbbbsso", "oooooooo" },
        { "..ooo..", ".obbbo.", "obo.obo", "obo.obo", "ooooooo", "ohkhkho", "ooooooo", "obkbkbo", "obsssso", "ooooooo" },
        { ".ooo.", "ob.bo", "ob.bo", "ob.bo", "ooooo", "ohbso", "ohkso", "obsso", "ooooo" },
    };

    /** Farben pro Material: Glanz, Grund, Schatten, Umriss, Schlüsselloch */
    private static final int[][] PALETTES = {
        {0xFFF3A0, 0xF5C542, 0xC08A1E, 0x3A2A08, 0x3A2A08}, // Gold
        {0xFFFFFF, 0xD4D8DE, 0x9AA1AC, 0x2A2E35, 0x2A2E35}, // Silber
        {0xF0F0F0, 0xBDBDBD, 0x878787, 0x2B2B2B, 0x2B2B2B}, // Eisen
        {0xFFC4A0, 0xD9804F, 0xA0522D, 0x3B1E0E, 0x3B1E0E}, // Kupfer
        {0xD8FFFB, 0x4FE0D6, 0x2A9E9A, 0x0E3533, 0x0E3533}, // Diamant
        {0x8F858C, 0x4D474B, 0x2F2A2D, 0x120F11, 0xB07CFF}, // Netherite
        {0xB8FFC8, 0x2ECC5B, 0x178A3A, 0x06301A, 0x06301A}, // Smaragd
        {0xE6CCFF, 0xA66BFF, 0x7240C9, 0x241040, 0x241040}, // Amethyst
        {0xFFB3B3, 0xE5484D, 0xA82329, 0x3A0A0C, 0x3A0A0C}, // Rubin
        {0x5A4880, 0x2A2040, 0x18122A, 0x050308, 0xA070FF}, // Obsidian
    };

    private static final java.util.Map<Integer, net.minecraft.util.Identifier> TEX = new java.util.HashMap<>();

    /** Fertiges Bild für Stil + Material (einmal erzeugt, dann nur noch gezeichnet -> schnell). */
    private static net.minecraft.util.Identifier texture(int style, int material) {
        int key = style * 64 + material;
        net.minecraft.util.Identifier id = TEX.get(key);
        if (id != null) return id;
        String[] rows = SPRITES[style];
        int[] pal = PALETTES[material];
        int w = rows[0].length(), h = rows.length;
        net.minecraft.client.texture.NativeImage img = new net.minecraft.client.texture.NativeImage(w, h, false);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int col = switch (rows[y].charAt(x)) {
                case 'h' -> pal[0]; case 'b' -> pal[1]; case 's' -> pal[2]; case 'o' -> pal[3]; case 'k' -> pal[4];
                default -> -1;
            };
            img.setColorArgb(x, y, col == -1 ? 0 : 0xFF000000 | col);
        }
        id = net.minecraft.util.Identifier.of("pvputils", "dynamic/lock_" + style + "_" + material);
        net.minecraft.client.MinecraftClient.getInstance().getTextureManager().registerTexture(id,
                new net.minecraft.client.texture.NativeImageBackedTexture(() -> "pvputils lock", img));
        TEX.put(key, id);
        return id;
    }

    /** Schloss auf dem Item, wenn es gesperrt ist. */
    public static void drawIcon(DrawContext ctx, ItemStack stack, int x, int y) {
        if (!ModConfig.get().lockShowIcon || !isLocked(stack)) return;
        draw(ctx, x, y, ModConfig.get().lockStyle, ModConfig.get().lockMaterial);
    }

    public static int width(int style) { return SPRITES[Math.floorMod(style, STYLES.length)][0].length(); }
    public static int height(int style) { return SPRITES[Math.floorMod(style, STYLES.length)].length; }

    /** Zeichnet ein Schloss genau bei (x, y) (ohne Ecke). */
    public static void drawAt(DrawContext ctx, int x, int y, int style, int material) {
        style = Math.floorMod(style, STYLES.length);
        material = Math.floorMod(material, MATERIALS.length);
        int w = width(style), h = height(style);
        ctx.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, texture(style, material), x, y, 0, 0, w, h, w, h, 0xFFFFFFFF);
    }

    /** Zeichnet ein Schloss auf ein Item bei (x, y), in der eingestellten Ecke. */
    public static void draw(DrawContext ctx, int x, int y, int style, int material) {
        style = Math.floorMod(style, STYLES.length);
        material = Math.floorMod(material, MATERIALS.length);
        int w = SPRITES[style][0].length(), h = SPRITES[style].length;
        int corner = ModConfig.get().lockCorner;
        if (corner == 1 || corner == 3) x += 16 - w;
        if (corner >= 2) y += 16 - h;
        ctx.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, texture(style, material), x, y, 0, 0, w, h, w, h, 0xFFFFFFFF);
    }
}
