package dev.pvputils.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import net.minecraft.client.font.UploadableGlyph;
import net.minecraft.client.texture.NativeImage;
import org.lwjgl.util.freetype.FT_Bitmap;
import org.lwjgl.util.freetype.FT_Face;
import org.lwjgl.util.freetype.FreeType;

import java.nio.ByteBuffer;

/**
 * Buchstabe der glatten Schrift als weißes Bild mit Deckkraft.
 * Minecraft lädt solche Buchstaben als Graustufen, dabei wird die Kante doppelt abgedunkelt und die Schrift sieht dünn und verwaschen aus.
 */
public record SharpGlyph(UploadableGlyph base, FT_Face face, int index) implements UploadableGlyph {
    /** Kommt in "skip" unserer Schrift-Dateien vor: nur diese Schriften werden so gezeichnet. */
    public static final String MARK = "\uE9F1";
    public interface Own { FT_Face pvputils$face(); boolean pvputils$own(); }

    @Override public int getWidth() { return base.getWidth(); }
    @Override public int getHeight() { return base.getHeight(); }
    @Override public float getOversample() { return base.getOversample(); }
    @Override public float getBearingX() { return base.getBearingX(); }
    @Override public float getAscent() { return base.getAscent(); }
    @Override public boolean hasColor() { return true; }
    @Override public void upload(int x, int y, GpuTexture texture) {
        int w = getWidth(), h = getHeight();
        try (NativeImage img = new NativeImage(w, h, true)) {
            synchronized (face) {
                if (FreeType.FT_Load_Glyph(face, index, FreeType.FT_LOAD_RENDER) != 0) return;
                FT_Bitmap b = face.glyph().bitmap(); int bw = Math.min(w, b.width()), bh = Math.min(h, b.rows()), p = Math.abs(b.pitch()); if (bw <= 0 || bh <= 0) return;
                ByteBuffer d = b.buffer(p * b.rows()); if (d == null) return;
                for (int j = 0; j < bh; j++) for (int i = 0; i < bw; i++) img.setColorArgb(i, j, (d.get(j * p + i) & 255) << 24 | 0xFFFFFF);
            }
            RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, img, 0, 0, x, y, w, h, 0, 0);
        }
    }
}
