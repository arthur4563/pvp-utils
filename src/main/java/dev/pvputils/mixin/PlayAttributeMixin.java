package dev.pvputils.mixin;

import dev.pvputils.play.Play;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeInterpolator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Himmel, Wolken und Nebel: eigene Werte */
@Mixin(EnvironmentAttributeInterpolator.class)
public abstract class PlayAttributeMixin {
    @Inject(method = "get", at = @At("RETURN"), cancellable = true, require = 0)
    private void pvputils$own(EnvironmentAttribute<?> a, float delta, CallbackInfoReturnable<Object> cir) { Object v = cir.getReturnValue(), n = Play.attribute(a, v); if (n != v) cir.setReturnValue(n); }
}
