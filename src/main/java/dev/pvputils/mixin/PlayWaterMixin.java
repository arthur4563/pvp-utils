package dev.pvputils.mixin;

import dev.pvputils.play.Play;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.fog.FogData;
import net.minecraft.client.render.fog.WaterFogModifier;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Klares Wasser */
@Mixin(WaterFogModifier.class)
public abstract class PlayWaterMixin {
    @Inject(method = "applyStartEndModifier", at = @At("RETURN"), require = 0)
    private void pvputils$clear(FogData d, Camera camera, ClientWorld w, float view, RenderTickCounter t, CallbackInfo ci) { if (Play.clearWater()) { d.environmentalStart = -8; d.environmentalEnd = d.skyEnd = d.cloudEnd = Play.waterDist(); } }
}
