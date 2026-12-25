package dev.pvputils.mixin;

import dev.pvputils.cos.CosSkins;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.player.SkinTextures;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Umhang oder Kumpel-Skin aus den Cosmetics. */
@Mixin(AbstractClientPlayerEntity.class)
public abstract class AbstractClientPlayerEntityMixin {
    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true, require = 0)
    private void pvputils$ownSkin(CallbackInfoReturnable<SkinTextures> cir) {
        if (cir.getReturnValue() == null) return;
        SkinTextures s = CosSkins.apply((AbstractClientPlayerEntity) (Object) this, cir.getReturnValue());
        if (s != cir.getReturnValue()) cir.setReturnValue(s);
    }
}
