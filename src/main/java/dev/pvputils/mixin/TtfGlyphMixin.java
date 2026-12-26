package dev.pvputils.mixin;

import dev.pvputils.ui.SharpGlyph;
import net.minecraft.client.font.TrueTypeFont;
import net.minecraft.client.font.UploadableGlyph;
import org.lwjgl.util.freetype.FT_Face;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.font.TrueTypeFont$TtfGlyph")
public abstract class TtfGlyphMixin {
    @Unique private TrueTypeFont pvputils$font; @Unique private int pvputils$index;
    @Inject(method = "<init>", at = @At("RETURN"), require = 0)
    private void pvputils$remember(TrueTypeFont font, float a, float b, int w, int h, float advance, int index, CallbackInfo ci) { if (((SharpGlyph.Own) font).pvputils$own()) { pvputils$font = font; pvputils$index = index; } }
    @ModifyArg(method = "bake", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/font/Glyph$AbstractGlyphBaker;bake(Lnet/minecraft/client/font/GlyphMetrics;Lnet/minecraft/client/font/UploadableGlyph;)Lnet/minecraft/client/font/BakedGlyph;"), index = 1, require = 0)
    private UploadableGlyph pvputils$sharp(UploadableGlyph g) { FT_Face f = pvputils$font == null ? null : ((SharpGlyph.Own) pvputils$font).pvputils$face(); return f == null ? g : new SharpGlyph(g, f, pvputils$index); }
}
