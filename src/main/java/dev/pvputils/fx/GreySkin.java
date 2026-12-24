package dev.pvputils.fx;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/** Helle Graustufen-Kopie eines Skins, damit sich die Figur sauber einfärben lässt (Gold, Eis, Geist …). */
public final class GreySkin {
    private static final Map<Identifier, Identifier> CACHE = new LinkedHashMap<>();
    private static int next;

    private GreySkin() {}

    public static Identifier of(Identifier skin) {
        Identifier id = CACHE.get(skin);
        if (id != null) return id;
        id = skin; // klappt es nicht, bleibt der normale Skin
        var tm = MinecraftClient.getInstance().getTextureManager();
        NativeImage opened = null;
        try {
            NativeImage src = tm.getTexture(skin) instanceof NativeImageBackedTexture t ? t.getImage() : null;
            if (src == null) try (var in = MinecraftClient.getInstance().getResourceManager().open(skin)) { src = opened = NativeImage.read(in); }
            int w = src.getWidth(), h = src.getHeight();
            NativeImage out = new NativeImage(w, h, false);
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                int c = src.getColorArgb(x, y);
                float l = ((c >> 16 & 255) * .3f + (c >> 8 & 255) * .59f + (c & 255) * .11f) / 255f;
                int v = Math.round(255 * (.42f + .58f * (float) Math.sqrt(l)));
                out.setColorArgb(x, y, c & 0xFF000000 | v << 16 | v << 8 | v);
            }
            Identifier n = Identifier.of("pvputils", "greyskin/" + next++);
            tm.registerTexture(n, new NativeImageBackedTexture(() -> "pvputils grey skin", out));
            id = n;
        } catch (Throwable ignored) {
        } finally { if (opened != null) opened.close(); }
        if (CACHE.size() >= 48) { Iterator<Map.Entry<Identifier, Identifier>> it = CACHE.entrySet().iterator(); var e = it.next(); it.remove(); if (e.getKey() != e.getValue()) tm.destroyTexture(e.getValue()); }
        CACHE.put(skin, id);
        return id;
    }
}
