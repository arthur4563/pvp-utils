package dev.pvputils.mixin;

import dev.pvputils.play.Play;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.particle.ParticleEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Partikel: weniger, ausblenden oder mehr Crits */
@Mixin(ParticleManager.class)
public abstract class PlayParticleMixin {
    @Shadow public abstract Particle addParticle(ParticleEffect e, double x, double y, double z, double vx, double vy, double vz);
    private static boolean pvputils$more;
    @Inject(method = "addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)Lnet/minecraft/client/particle/Particle;", at = @At("HEAD"), cancellable = true, require = 0)
    private void pvputils$filter(ParticleEffect e, double x, double y, double z, double vx, double vy, double vz, CallbackInfoReturnable<Particle> cir) {
        if (!Play.particle(e.getType())) { cir.setReturnValue(null); return; }
        int n = pvputils$more ? 0 : Play.extra(e.getType()); if (n == 0) return; pvputils$more = true;
        try { for (int i = 0; i < n; i++) addParticle(e, x + Play.jitter(), y + Play.jitter(), z + Play.jitter(), vx + Play.jitter(), vy + Play.jitter(), vz + Play.jitter()); } finally { pvputils$more = false; }
    }
}
