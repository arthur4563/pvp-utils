package dev.pvputils.mixin;

import dev.pvputils.cos.CosSkins;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.player.SkinTextures;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Umhang, bemalte Arme oder Kumpel-Skin für den eigenen Spieler (nur im eigenen Bild). */
@Mixin(AbstractClientPlayerEntity.class)
public abstract class AbstractClientPlayerEntityMixin {
    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true, require = 0)
    private void pvputils$ownSkin(CallbackInfoReturnable<SkinTextures> cir) {
        if ((Object) this != MinecraftClient.getInstance().player || cir.getReturnValue() == null) return;
        SkinTextures s = CosSkins.apply(cir.getReturnValue());
        if (s != cir.getReturnValue()) cir.setReturnValue(s);
    }
}
