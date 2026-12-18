package dev.pvputils.mixin;

import dev.pvputils.lock.ItemLock;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin {
    /** Drop-Taste (egal wie belegt) mit gesperrtem Item in der Hand. */
    @Inject(method = "dropSelectedItem", at = @At("HEAD"), cancellable = true)
    private void pvputils$blockDrop(boolean entireStack, CallbackInfoReturnable<Boolean> cir) {
        ItemStack held = ((ClientPlayerEntity) (Object) this).getMainHandStack();
        if (ItemLock.isLocked(held)) {
            ItemLock.blocked(held);
            cir.setReturnValue(false);
        }
    }
}
