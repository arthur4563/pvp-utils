package dev.pvputils.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.pvputils.cos.CosRender;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.CapeFeatureRenderer;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;

/** Umhang aus den Cosmetics verschieben, drehen und vergrößern. */
@Mixin(CapeFeatureRenderer.class)
public class CapeFeatureRendererMixin {
    @WrapMethod(method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;ILnet/minecraft/client/render/entity/state/PlayerEntityRenderState;FF)V", require = 0)
    private void pvputils$place(MatrixStack ms, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState s, float yaw, float pitch, Operation<Void> original) {
        boolean moved = CosRender.cape(ms, s);
        original.call(ms, queue, light, s, yaw, pitch);
        if (moved) ms.pop();
    }
}
