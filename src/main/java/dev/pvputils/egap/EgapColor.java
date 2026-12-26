package dev.pvputils.egap;

import dev.pvputils.config.ModConfig;
import dev.pvputils.mixin.ItemRenderStateAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.Vector2f;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Egap-Färber: färbt das echte Bild vom Goldapfel (auch aus dem Texturen-Paket) um, Licht und Schatten bleiben. */
public final class EgapColor {
    private EgapColor() {}
    private record Key(Sprite sprite, int color) {}
    private static final class Made { Identifier tex; String key; final Map<BakedQuad, BakedQuad> quads = new IdentityHashMap<>(); }
    private static final Map<Key, Made> MADE = new LinkedHashMap<>(16, .75f, true);
    private static int next;

    /** Farbe für dieses Item oder -1. */
    public static int color(ItemStack s) {
        ModConfig c = ModConfig.get(); if (!c.egapEnabled) return -1;
        return s.isOf(Items.ENCHANTED_GOLDEN_APPLE) ? c.egapColor & 0xFFFFFF : c.egapNormal && s.isOf(Items.GOLDEN_APPLE) ? c.egapNormalColor & 0xFFFFFF : -1;
    }

    public static void apply(ItemRenderState state, ItemStack stack) {
        int rgb = color(stack); if (rgb < 0) return; String any = null; Made last = null; Sprite of = null;
        for (ItemRenderState.LayerRenderState l : ((ItemRenderStateAccessor) state).pvputils$getLayers()) {
            List<BakedQuad> q = l.getQuads(); if (q.isEmpty()) continue;
            Sprite sp = q.getFirst().sprite(); Made m = sp == of ? last : made(sp, rgb); of = sp; last = m; if (m.tex == null) continue;
            List<BakedQuad> out = new ArrayList<>(q.size()); for (BakedQuad b : q) out.add(m.quads.computeIfAbsent(b, EgapColor::onOwn));
            q.clear(); q.addAll(out); l.setRenderLayer(RenderLayers.itemEntityTranslucentCull(m.tex)); any = m.key;
        }
        if (any != null) state.addModelKey(any);
    }

    /** Gleiche Fläche, aber mit den Bild-Koordinaten vom eigenen kleinen Bild statt vom großen Atlas. */
    private static BakedQuad onOwn(BakedQuad b) {
        Sprite s = b.sprite();
        return new BakedQuad(b.position0(), b.position1(), b.position2(), b.position3(), uv(s, b.packedUV0()), uv(s, b.packedUV1()), uv(s, b.packedUV2()), uv(s, b.packedUV3()), -1, b.face(), s, b.shade(), b.lightEmission());
    }
    private static long uv(Sprite s, long p) {
        float u = Vector2f.getX(p), v = Vector2f.getY(p);
        u = (u - s.getMinU()) / (s.getMaxU() - s.getMinU()); v = (v - s.getMinV()) / (s.getMaxV() - s.getMinV());
        return Vector2f.toLong(u, v);
    }

    private static Made made(Sprite sprite, int rgb) {
        Key k = new Key(sprite, rgb); Made m = MADE.get(k); if (m != null) return m;
        m = new Made(); m.key = "pvputils:egap_" + Integer.toHexString(rgb); MADE.put(k, m); Identifier id = sprite.getContents().getId(); MinecraftClient mc = MinecraftClient.getInstance();
        try (var in = mc.getResourceManager().open(Identifier.of(id.getNamespace(), "textures/" + id.getPath() + ".png")); NativeImage a = NativeImage.read(in)) {
            int w = a.getWidth(), h = Math.min(w, a.getHeight()); NativeImage o = new NativeImage(w, h, false); // bewegte Bilder: erstes Bild
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) o.setColorArgb(x, y, recolor(a.getColorArgb(x, y), rgb));
            Identifier t = Identifier.of("pvputils", "egap/" + next++);
            mc.getTextureManager().registerTexture(t, new NativeImageBackedTexture(() -> "pvputils egap", o)); m.tex = t;
        } catch (Exception e) { System.out.println("[BankPvP] Egap-Bild nicht lesbar: " + e); }
        if (MADE.size() > 32) { var it = MADE.values().iterator(); Made old = it.next(); it.remove(); if (old.tex != null) mc.getTextureManager().destroyTexture(old.tex); }
        return m;
    }
    /** Farbton und Sättigung von rgb, Helligkeit vom Bild. */
    private static int recolor(int argb, int rgb) {
        if (argb >>> 24 == 0) return 0;
        float[] a = java.awt.Color.RGBtoHSB(argb >> 16 & 255, argb >> 8 & 255, argb & 255, null), o = java.awt.Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, null);
        float l = ((argb >> 16 & 255) * .3f + (argb >> 8 & 255) * .59f + (argb & 255) * .11f) / 255f, shine = Math.max(0, l - .72f) / .28f;
        return argb & 0xFF000000 | java.awt.Color.HSBtoRGB(o[0], o[1] * (1 - shine * .75f), Math.min(1, a[2] * (.35f + .65f * l) * o[2] * 1.45f + shine * .2f)) & 0xFFFFFF;
    }
}
