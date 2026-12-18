package dev.pvputils.mixin;

import dev.pvputils.ui.Ui;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.text.StyleSpriteSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Während das PvP-Utils-Menü gezeichnet wird, nimmt die normale Schrift die glatte Schrift (Inter). */
@Mixin(TextRenderer.class)
public abstract class TextRendererMixin {
    @ModifyVariable(method = "getGlyphs", at = @At("HEAD"), argsOnly = true)
    private StyleSpriteSource pvputils$smoothFont(StyleSpriteSource source) {
        return Ui.smoothActive && StyleSpriteSource.DEFAULT.equals(source) ? Ui.smoothFont() : source;
    }
}
