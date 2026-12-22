package dev.pvputils.mixin;

import dev.pvputils.lock.LockChecks;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HandledScreen.class)
public abstract class HandledScreenMixin<T extends ScreenHandler> {
    @Shadow @Final protected T handler;

    /** Totem-Highlighter: Füllung/Schein hinter dem Item, Form darüber. */
    @Inject(method = "drawSlot", at = @At("HEAD"))
    private void pvputils$totemBack(net.minecraft.client.gui.DrawContext ctx, Slot slot, int mx, int my, CallbackInfo ci) {
        dev.pvputils.totem.TotemHighlight.slotBack(ctx, slot);
    }

    @Inject(method = "drawSlot", at = @At("RETURN"))
    private void pvputils$totemFront(net.minecraft.client.gui.DrawContext ctx, Slot slot, int mx, int my, CallbackInfo ci) {
        dev.pvputils.totem.TotemHighlight.slotFront(ctx, slot);
    }

    /** Kein Platz im Inventar: Schließen würde gesperrte Items droppen. */
    @Inject(method = "close", at = @At("HEAD"), cancellable = true)
    private void pvputils$blockClose(CallbackInfo ci) {
        var mc = net.minecraft.client.MinecraftClient.getInstance();
        if (mc.player != null && !mc.player.isCreative() && LockChecks.blockClose(handler, mc.player.getInventory())) ci.cancel();
    }

    /** Drop-Taste (egal welche) im Inventar und Item aus dem Fenster werfen verhindern. Verschieben bleibt erlaubt. */
    @Inject(method = "onMouseClick(Lnet/minecraft/screen/slot/Slot;IILnet/minecraft/screen/slot/SlotActionType;)V", at = @At("HEAD"), cancellable = true)
    private void pvputils$blockThrow(Slot slot, int slotId, int button, SlotActionType actionType, CallbackInfo ci) {
        if (LockChecks.shouldBlock(handler, slot, slotId, actionType)) ci.cancel();
    }
}
