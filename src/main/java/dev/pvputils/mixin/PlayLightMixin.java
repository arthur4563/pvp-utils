package dev.pvputils.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.pvputils.play.Play;
import net.minecraft.client.render.LightmapTextureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Fullbright */
@Mixin(LightmapTextureManager.class)
public abstract class PlayLightMixin {
    @ModifyExpressionValue(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/option/SimpleOption;getValue()Ljava/lang/Object;", ordinal = 2), require = 0)
    private Object pvputils$bright(Object v) { return v instanceof Double d ? (Object) Play.gamma(d) : v; }
}
