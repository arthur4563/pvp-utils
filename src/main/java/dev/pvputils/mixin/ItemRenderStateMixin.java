package dev.pvputils.mixin;

import dev.pvputils.blast.BlastArmor;
import dev.pvputils.blast.BlastTintable;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemRenderState.class)
public abstract class ItemRenderStateMixin implements BlastTintable {
    @Shadow private int layerCount;
    @Shadow private ItemRenderState.LayerRenderState[] layers;
    @Unique private boolean pvputils$tinted;
    @Unique private int[][] pvputils$savedTints;
    @Unique private java.util.List<net.minecraft.client.render.model.BakedQuad>[] pvputils$savedQuads;

    @Override
    public void pvputils$setTinted(boolean tinted) { this.pvputils$tinted = tinted; }

    @Inject(method = "render", at = @At("HEAD"))
    private void pvputils$swapInTints(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, int overlay, int i, CallbackInfo ci) {
        if (!pvputils$tinted) return;
        BlastArmor.lastSwapMs = System.currentTimeMillis();
        BlastArmor.fillTints();
        int n = this.layerCount;
        int[][] saved = new int[n][];
        @SuppressWarnings("unchecked")
        java.util.List<net.minecraft.client.render.model.BakedQuad>[] savedQ = new java.util.List[n];
        for (int j = 0; j < n; j++) {
            LayerRenderStateAccessor acc = (LayerRenderStateAccessor) this.layers[j];
            saved[j] = acc.pvputils$getTints();
            acc.pvputils$setTints(BlastArmor.ITEM_TINTS);
            // Flächen als "einfärbbar" markieren: dann färbt auch ein fremder Renderer (Sodium & Co.) das Item.
            savedQ[j] = acc.pvputils$getQuads();
            acc.pvputils$setQuads(BlastArmor.tintable(savedQ[j]));
        }
        this.pvputils$savedTints = saved;
        this.pvputils$savedQuads = savedQ;
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void pvputils$restoreTints(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, int overlay, int i, CallbackInfo ci) {
        int[][] saved = this.pvputils$savedTints;
        if (saved == null) return;
        this.pvputils$savedTints = null;
        java.util.List<net.minecraft.client.render.model.BakedQuad>[] savedQ = this.pvputils$savedQuads;
        this.pvputils$savedQuads = null;
        for (int j = 0; j < saved.length; j++) {
            LayerRenderStateAccessor acc = (LayerRenderStateAccessor) this.layers[j];
            acc.pvputils$setTints(saved[j]);
            if (savedQ != null && savedQ[j] != null) acc.pvputils$setQuads(savedQ[j]);
        }
    }
}
