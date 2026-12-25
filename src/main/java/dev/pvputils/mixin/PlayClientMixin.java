package dev.pvputils.mixin;

import dev.pvputils.play.Play;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Merkt sich, ob gerade gerechnet oder gezeichnet wird */
@Mixin(MinecraftClient.class)
public abstract class PlayClientMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void pvputils$tick(CallbackInfo ci) { Play.ticking = true; }
    @Inject(method = "tick", at = @At("RETURN"))
    private void pvputils$tickEnd(CallbackInfo ci) { Play.ticking = false; }
}
