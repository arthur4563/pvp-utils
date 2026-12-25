package dev.pvputils.mixin;

import dev.pvputils.blast.BlastArmor;
import dev.pvputils.blast.BlastTintable;
import net.minecraft.client.item.ItemModelManager;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.HeldItemContext;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemModelManager.class)
public abstract class ItemModelManagerMixin {
    @Inject(method = "update", at = @At("RETURN"))
    private void pvputils$markBlastArmor(ItemRenderState state, ItemStack stack, ItemDisplayContext ctx, World world, HeldItemContext held, int seed, CallbackInfo ci) {
        dev.pvputils.cos.CosItems.swap(state, stack, ctx, held);
        dev.pvputils.egap.EgapColor.apply(state, stack);
        boolean blast = BlastArmor.shouldTintItem(stack);
        ((BlastTintable) state).pvputils$setTinted(blast);
        if (blast) state.addModelKey(BlastArmor.modelKey());
    }
}
