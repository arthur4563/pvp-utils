package dev.pvputils.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.pvputils.play.Play;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.WeatherRendering;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.ParticlesMode;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Regen oder Schnee nach eigener Einstellung, auch Tropfen und Geräusch */
@Mixin(WeatherRendering.class)
public abstract class PlayWeatherMixin {
    @Inject(method = "getPrecipitationAt", at = @At("RETURN"), cancellable = true, require = 0)
    private void pvputils$kind(World w, BlockPos p, CallbackInfoReturnable<Biome.Precipitation> cir) { int k = Play.precipitation(); if (k > 0) cir.setReturnValue(k == 2 ? Biome.Precipitation.SNOW : Biome.Precipitation.RAIN); }
    @WrapMethod(method = "addParticlesAndSound", require = 0)
    private void pvputils$drops(ClientWorld w, Camera c, int ticks, ParticlesMode mode, int radius, Operation<Void> original) { boolean t = Play.ticking; Play.ticking = false; try { original.call(w, c, ticks, mode, radius); } finally { Play.ticking = t; } }
}
