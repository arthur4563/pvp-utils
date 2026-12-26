package dev.pvputils.mixin;

import dev.pvputils.ui.SharpGlyph;
import net.minecraft.client.font.TrueTypeFont;
import org.lwjgl.util.freetype.FT_Face;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.ByteBuffer;

@Mixin(TrueTypeFont.class)
public abstract class TrueTypeFontMixin implements SharpGlyph.Own {
    @Shadow private FT_Face face;
    @Unique private boolean pvputils$own;
    @Inject(method = "<init>", at = @At("RETURN"))
    private void pvputils$mark(ByteBuffer data, FT_Face f, float size, float oversample, float x, float y, String skip, CallbackInfo ci) { pvputils$own = skip.contains(SharpGlyph.MARK); }
    @Override public FT_Face pvputils$face() { return face; }
    @Override public boolean pvputils$own() { return pvputils$own; }
}
