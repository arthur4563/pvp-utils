package dev.pvputils.mixin;

import dev.pvputils.cos.CosRender;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.ElytraFeatureRenderer;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Eigene Elytra weglassen, solange Cosmetic-Flügel sie ersetzen. */
@Mixin(ElytraFeatureRenderer.class)
public abstract class ElytraFeatureRendererMixin {
    @Inject(method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;ILnet/minecraft/client/render/entity/state/BipedEntityRenderState;FF)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void pvputils$wings(MatrixStack ms, OrderedRenderCommandQueue queue, int light, BipedEntityRenderState state, float yaw, float pitch, CallbackInfo ci) {
        if (state instanceof PlayerEntityRenderState p && CosRender.hideElytra(p)) ci.cancel();
    }
}
