package dev.pvputils.mixin;

import dev.pvputils.play.Play;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.GameOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Wolken ausschalten */
@Mixin(GameOptions.class)
public abstract class PlayCloudMixin {
    @Inject(method = "getCloudRenderModeValue", at = @At("RETURN"), cancellable = true, require = 0)
    private void pvputils$clouds(CallbackInfoReturnable<CloudRenderMode> cir) { if (Play.cloudsOff()) cir.setReturnValue(CloudRenderMode.OFF); }
}
