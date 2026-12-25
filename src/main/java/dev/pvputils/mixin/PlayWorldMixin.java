package dev.pvputils.mixin;

import dev.pvputils.play.Play;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Eigene Uhrzeit und eigenes Wetter, nur im Bild */
@Mixin(World.class)
public abstract class PlayWorldMixin {
    @Inject(method = "getTimeOfDay", at = @At("RETURN"), cancellable = true, require = 0)
    private void pvputils$time(CallbackInfoReturnable<Long> cir) { if ((Object) this instanceof ClientWorld) cir.setReturnValue(Play.time(cir.getReturnValueJ())); }
    @Inject(method = "getRainGradient", at = @At("RETURN"), cancellable = true, require = 0)
    private void pvputils$rain(float d, CallbackInfoReturnable<Float> cir) { if ((Object) this instanceof ClientWorld) cir.setReturnValue(Play.rain(cir.getReturnValueF())); }
    @Inject(method = "getThunderGradient", at = @At("RETURN"), cancellable = true, require = 0)
    private void pvputils$thunder(float d, CallbackInfoReturnable<Float> cir) { if ((Object) this instanceof ClientWorld) cir.setReturnValue(Play.thunder(cir.getReturnValueF())); }
}
