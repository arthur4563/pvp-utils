package dev.pvputils.mixin;

import dev.pvputils.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Größe und Position der Items in der eigenen Hand (Ich-Perspektive). */
@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
    @Inject(method = "renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemDisplayContext;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;I)V", at = @At("HEAD"))
    private void pvputils$scaleHeld(LivingEntity entity, ItemStack stack, ItemDisplayContext ctx, MatrixStack matrices, OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
        matrices.push();
        if (entity != MinecraftClient.getInstance().player || !ctx.isFirstPerson()) return;
        ModConfig c = ModConfig.get();
        boolean right = ctx == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND;
        boolean main = (entity.getMainArm() == Arm.RIGHT) == right;
        float s = (main ? c.handMainScale : c.handOffScale) / 100f * dev.pvputils.tp.TpStudio.handScale(stack);
        float side = right ? 1 : -1;
        matrices.translate(side * c.handX / 200f, c.handY / 200f, c.handZ / 200f);
        if (s != 1f) matrices.scale(s, s, s);
    }

    @Inject(method = "renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemDisplayContext;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;I)V", at = @At("RETURN"))
    private void pvputils$scaleHeldEnd(LivingEntity entity, ItemStack stack, ItemDisplayContext ctx, MatrixStack matrices, OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
        matrices.pop();
    }
}
