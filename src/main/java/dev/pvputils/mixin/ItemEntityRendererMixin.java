package dev.pvputils.mixin;

import dev.pvputils.config.ModConfig;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.ItemEntityRenderer;
import net.minecraft.client.render.entity.state.ItemEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import dev.pvputils.util.DroppedScaleHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Größe gedroppter Items auf dem Boden – für ausgewählte Items eigene Größe. */
@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin {
    private static final String RENDER = "render(Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/render/state/CameraRenderState;)V";
    private static final String UPDATE = "updateRenderState(Lnet/minecraft/entity/ItemEntity;Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;F)V";

    @Inject(method = UPDATE, at = @At("TAIL"))
    private void pvputils$pickScale(ItemEntity entity, ItemEntityRenderState state, float tickDelta, CallbackInfo ci) {
        ((DroppedScaleHolder) state).pvputils$setScale(scaleFor(entity.getStack()) / 100f);
    }

    private static int scaleFor(ItemStack stack) {
        ModConfig c = ModConfig.get();
        for (String key : c.droppedItems)
            if (dev.pvputils.util.ItemKeys.matches(key, stack)) return c.droppedSizes.getOrDefault(key, 150);
        return c.droppedScale;
    }

    @Inject(method = RENDER, at = @At("HEAD"))
    private void pvputils$scaleDropped(ItemEntityRenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState camera, CallbackInfo ci) {
        matrices.push();
        float s = ((DroppedScaleHolder) state).pvputils$getScale();
        if (s != 1f) matrices.scale(s, s, s);
    }

    @Inject(method = RENDER, at = @At("RETURN"))
    private void pvputils$scaleDroppedEnd(ItemEntityRenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState camera, CallbackInfo ci) {
        matrices.pop();
    }
}
