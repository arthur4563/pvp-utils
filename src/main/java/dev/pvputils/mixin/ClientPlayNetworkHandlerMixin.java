package dev.pvputils.mixin;

import dev.pvputils.invsee.InvseeOverlay;
import dev.pvputils.totem.TotemPopTracker;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class ClientPlayNetworkHandlerMixin {
    @Shadow private ClientWorld world;

    @Inject(method = "onEntityStatus", at = @At("TAIL"))
    private void pvputils$onEntityStatus(EntityStatusS2CPacket packet, CallbackInfo ci) {
        if (this.world == null) return;
        Entity entity = packet.getEntity(this.world);
        if (entity == null) return;
        byte status = packet.getStatus();
        if (status == 35) { TotemPopTracker.onTotemSignal(entity); if (entity instanceof net.minecraft.entity.player.PlayerEntity p) { dev.pvputils.fx.PopEffects.onPop(p); dev.pvputils.fx.NeonRings.onPop(p); } }
        else if (status == 3) { TotemPopTracker.onDeath(entity); dev.pvputils.fx.PopEffects.onDeath(entity); dev.pvputils.fx.NeonRings.onDeath(entity); dev.pvputils.egap.EGapTracker.onDeath(entity); }
    }

    @Inject(method = "sendChatCommand", at = @At("HEAD"))
    private void pvputils$onCommand(String command, CallbackInfo ci) {
        InvseeOverlay.onCommandSent(command);
    }
}
