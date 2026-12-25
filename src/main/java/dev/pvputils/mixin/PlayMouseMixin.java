package dev.pvputils.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.pvputils.play.Play;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Zoom: Mausrad und ruhigere Maus */
@Mixin(Mouse.class)
public abstract class PlayMouseMixin {
    @Inject(method = "onMouseScroll", at = @At("HEAD"), cancellable = true, require = 0)
    private void pvputils$scroll(long window, double h, double v, CallbackInfo ci) { if (MinecraftClient.getInstance().currentScreen == null && Play.scroll(v)) ci.cancel(); }
    @ModifyExpressionValue(method = "updateMouse", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/option/SimpleOption;getValue()Ljava/lang/Object;", ordinal = 0), require = 0)
    private Object pvputils$slow(Object v) { return v instanceof Double d ? (Object) Play.sensitivity(d) : v; }
}
