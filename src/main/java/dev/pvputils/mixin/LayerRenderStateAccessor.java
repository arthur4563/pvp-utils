package dev.pvputils.mixin;

import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.render.model.BakedQuad;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(ItemRenderState.LayerRenderState.class)
public interface LayerRenderStateAccessor {
    @Accessor("tints") int[] pvputils$getTints();
    @Accessor("tints") void pvputils$setTints(int[] tints);
    @Accessor("transform") net.minecraft.client.render.model.json.Transformation pvputils$getTransform();
    @Accessor("particle") net.minecraft.client.texture.Sprite pvputils$getParticle();
    @Accessor("quads") List<BakedQuad> pvputils$getQuads();
    @Mutable @Accessor("quads") void pvputils$setQuads(List<BakedQuad> quads);
}
