package dev.pvputils.mixin;

import dev.pvputils.config.ModConfig;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRenderManager;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Größe gedroppter Items. Greift beim allgemeinen Zeichnen aller Objekte, damit es auch klappt,
 * wenn ein Client (z.B. NoRisk mit Item-Physik) einen eigenen Item-Renderer benutzt.
 */
@Mixin(EntityRenderManager.class)
public abstract class EntityRenderManagerMixin {
    @Unique private static final Map<EntityRenderState, Float> PVPUTILS_SCALE = new WeakHashMap<>();

    @Inject(method = "getAndUpdateRenderState", at = @At("RETURN"))
    private <E extends Entity> void pvputils$rememberItem(E entity, float tickDelta, CallbackInfoReturnable<EntityRenderState> cir) {
        EntityRenderState state = cir.getReturnValue();
        if (state == null) return;
        if (entity instanceof ItemEntity item) PVPUTILS_SCALE.put(state, pvputils$scaleFor(item.getStack()) / 100f);
        else PVPUTILS_SCALE.remove(state);
    }

    @Unique
    private static int pvputils$scaleFor(ItemStack stack) {
        ModConfig c = ModConfig.get();
        for (String key : c.droppedItems)
            if (dev.pvputils.util.ItemKeys.matches(key, stack)) return c.droppedSizes.getOrDefault(key, 150);
        return c.droppedScale;
    }

    private static final String RENDERER_RENDER = "Lnet/minecraft/client/render/entity/EntityRenderer;render(Lnet/minecraft/client/render/entity/state/EntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/render/state/CameraRenderState;)V";

    @Inject(method = "render", at = @At(value = "INVOKE", target = RENDERER_RENDER))
    private <S extends EntityRenderState> void pvputils$scaleStart(S state, CameraRenderState camera, double x, double y, double z, MatrixStack matrices, OrderedRenderCommandQueue queue, CallbackInfo ci) {
        matrices.push();
        Float s = PVPUTILS_SCALE.get(state);
        if (s != null && s != 1f) matrices.scale(s, s, s);
    }

    @Inject(method = "render", at = @At(value = "INVOKE", target = RENDERER_RENDER, shift = At.Shift.AFTER))
    private <S extends EntityRenderState> void pvputils$scaleEnd(S state, CameraRenderState camera, double x, double y, double z, MatrixStack matrices, OrderedRenderCommandQueue queue, CallbackInfo ci) {
        matrices.pop();
    }

    /** 2D-Items: gedroppte Items flach zeichnen, immer zur Kamera gedreht, nur ein Stück pro Stapel (schneller). */
    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = RENDERER_RENDER))
    private void pvputils$flatItems(EntityRenderer<?, ?> renderer, EntityRenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState camera, Operation<Void> original) {
        if (ModConfig.get().droppedFlat && state instanceof ItemEntityRenderState item && !item.itemRenderState.isEmpty() && camera.orientation != null) {
            matrices.push();
            matrices.translate(0f, 0.25f, 0f);
            matrices.multiply(camera.orientation);
            item.itemRenderState.render(matrices, queue, state.light, OverlayTexture.DEFAULT_UV, state.outlineColor);
            matrices.pop();
            return;
        }
        original.call(renderer, state, matrices, queue, camera);
    }

    /** Leiche ausblenden, solange der Kill-Effekt die Figur zeigt. */
    @org.spongepowered.asm.mixin.injection.Inject(method = "shouldRender", at = @org.spongepowered.asm.mixin.injection.At("HEAD"), cancellable = true, require = 0)
    private void pvputils$hideVictim(net.minecraft.entity.Entity e, net.minecraft.client.render.Frustum f, double x, double y, double z, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        if (dev.pvputils.fx.PopEffects.hides(e)) cir.setReturnValue(false);
    }
}
