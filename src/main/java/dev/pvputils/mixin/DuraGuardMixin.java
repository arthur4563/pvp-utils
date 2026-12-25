package dev.pvputils.mixin;

import dev.pvputils.play.DuraGuard;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Durability Guard: Abbauen, Angreifen und Benutzen stoppen */
@Mixin(ClientPlayerInteractionManager.class)
public abstract class DuraGuardMixin {
    private static boolean pvputils$low() { var p = MinecraftClient.getInstance().player; return p != null && !p.isCreative() && DuraGuard.stop(p.getMainHandStack(), DuraGuard.What.MINE); }
    @Inject(method = "attackBlock", at = @At("HEAD"), cancellable = true)
    private void pvputils$start(BlockPos p, Direction d, CallbackInfoReturnable<Boolean> cir) { if (pvputils$low()) cir.setReturnValue(false); }
    @Inject(method = "updateBlockBreakingProgress", at = @At("HEAD"), cancellable = true)
    private void pvputils$mine(BlockPos p, Direction d, CallbackInfoReturnable<Boolean> cir) { if (pvputils$low()) { ((ClientPlayerInteractionManager) (Object) this).cancelBlockBreaking(); cir.setReturnValue(false); } }
    @Inject(method = "attackEntity", at = @At("HEAD"), cancellable = true)
    private void pvputils$attack(PlayerEntity p, Entity e, CallbackInfo ci) { if (!p.isCreative() && DuraGuard.stop(p.getMainHandStack(), DuraGuard.What.ATTACK)) ci.cancel(); }
    @Inject(method = "interactItem", at = @At("HEAD"), cancellable = true)
    private void pvputils$use(PlayerEntity p, Hand h, CallbackInfoReturnable<ActionResult> cir) { if (!p.isCreative() && DuraGuard.stop(p.getStackInHand(h), DuraGuard.What.USE)) cir.setReturnValue(ActionResult.FAIL); }
    @Inject(method = "interactBlock", at = @At("HEAD"), cancellable = true)
    private void pvputils$useOn(ClientPlayerEntity p, Hand h, BlockHitResult r, CallbackInfoReturnable<ActionResult> cir) { if (!p.isCreative() && DuraGuard.stop(p.getStackInHand(h), DuraGuard.What.USE)) cir.setReturnValue(ActionResult.FAIL); }
}
