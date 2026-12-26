package dev.pvputils.mixin;

import dev.pvputils.play.ColorFilter;
import dev.pvputils.play.Play;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.memory.ObjectAllocator;
import net.minecraft.client.util.memory.ObjectPool;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Zoom und Farbfilter */
@Mixin(GameRenderer.class)
public abstract class PlayGameRendererMixin {
    @Shadow @Final private ObjectPool pool;
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true, require = 0)
    private void pvputils$zoom(Camera camera, float delta, boolean world, CallbackInfoReturnable<Float> cir) { if (world) { float f = cir.getReturnValueF(), n = Play.fov(f); if (n != f) cir.setReturnValue(n); } }
    @ModifyArg(method = "renderWorld", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/RawProjectionMatrix;set(Lorg/joml/Matrix4f;)Lcom/mojang/blaze3d/buffers/GpuBufferSlice;"), require = 0)
    private org.joml.Matrix4f pvputils$sight(org.joml.Matrix4f m) { dev.pvputils.play.Waypoints.projection(m); return m; }
    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/WorldRenderer;drawEntityOutlinesFramebuffer()V", shift = At.Shift.AFTER), require = 0)
    private void pvputils$colors(RenderTickCounter t, boolean tick, CallbackInfo ci) { ColorFilter.render(pool); }
}
