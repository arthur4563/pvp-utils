package dev.pvputils.mixin;

import dev.pvputils.play.Hitbox;
import net.minecraft.client.render.debug.EntityHitboxDebugRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** F3+B: eigener Hitbox-Stil statt dem von Minecraft */
@Mixin(EntityHitboxDebugRenderer.class)
public abstract class PlayHitboxMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0)
    private void pvputils$own(CallbackInfo ci) { if (Hitbox.replaces()) ci.cancel(); }
}
