package dev.pvputils.mixin;

import dev.pvputils.play.Play;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.fog.AtmosphericFogModifier;
import net.minecraft.client.render.fog.FogData;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Kein Nebel in der Welt. Blindheit und Finsternis bleiben. */
@Mixin(AtmosphericFogModifier.class)
public abstract class PlayFogMixin {
    @Inject(method = "applyStartEndModifier", at = @At("RETURN"), require = 0)
    private void pvputils$noFog(FogData d, Camera camera, ClientWorld w, float view, RenderTickCounter t, CallbackInfo ci) { if (Play.noFog()) { d.environmentalStart = 1e6f; d.environmentalEnd = 1.1e6f; d.skyEnd = Math.max(d.skyEnd, view); d.cloudEnd = Math.max(d.cloudEnd, 2048); } }
}
