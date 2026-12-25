package dev.pvputils.mixin;

import dev.pvputils.play.Play;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Eigene Schlag-Animation schneller oder langsamer */
@Mixin(LivingEntity.class)
public abstract class PlaySwingMixin {
    @Inject(method = "getHandSwingDuration", at = @At("RETURN"), cancellable = true, require = 0)
    private void pvputils$swing(CallbackInfoReturnable<Integer> cir) { if ((Object) this == MinecraftClient.getInstance().player) cir.setReturnValue(Play.swing(cir.getReturnValueI())); }
}
