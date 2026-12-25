package dev.pvputils.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.pvputils.play.Play;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Feuer im Bild, Wasser im Bild und die Totem-Animation nach einem Pop */
@Mixin(InGameOverlayRenderer.class)
public abstract class PlayOverlayMixin {
    @WrapMethod(method = "renderFireOverlay", require = 0)
    private static void pvputils$fire(MatrixStack ms, VertexConsumerProvider v, Sprite s, Operation<Void> original) { if (Play.fireAlpha() <= 0) return; ms.push(); ms.translate(0, -Play.fireDown(), 0); original.call(ms, v, s); ms.pop(); }
    @ModifyConstant(method = "renderFireOverlay", constant = @Constant(floatValue = .9f), require = 0)
    private static float pvputils$fireAlpha(float a) { return a * Play.fireAlpha(); }
    @Inject(method = "renderUnderwaterOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private static void pvputils$water(MinecraftClient mc, MatrixStack ms, VertexConsumerProvider v, CallbackInfo ci) { if (Play.clearWater()) ci.cancel(); }

    @WrapMethod(method = "renderFloatingItem", require = 0)
    private void pvputils$pop(MatrixStack ms, float d, OrderedRenderCommandQueue q, Operation<Void> original) { if (Play.popOff()) return; ms.push(); ms.translate(0, Play.popHeight(), 0); original.call(ms, d, q); ms.pop(); }
    @ModifyConstant(method = "setFloatingItem", constant = @Constant(intValue = 40), require = 0)
    private int pvputils$popStart(int t) { return Play.popStart(); }
    @ModifyConstant(method = "renderFloatingItem", constant = @Constant(intValue = 40), require = 0)
    private int pvputils$popTicks(int t) { return Play.popLength(); }
    @ModifyConstant(method = "renderFloatingItem", constant = @Constant(floatValue = 40), require = 0)
    private float pvputils$popTime(float t) { return Play.popLength(); }
    @ModifyConstant(method = "renderFloatingItem", constant = @Constant(floatValue = .8f), require = 0)
    private float pvputils$popSize(float s) { return s * Play.popSize(); }
    @ModifyConstant(method = "renderFloatingItem", constant = @Constant(floatValue = 900), require = 0)
    private float pvputils$popSpin(float s) { return s * Play.popSpin(); }
}
