package dev.pvputils.mixin;

import net.minecraft.client.render.entity.state.ItemEntityRenderState;
import dev.pvputils.util.DroppedScaleHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ItemEntityRenderState.class)
public abstract class ItemEntityRenderStateMixin implements DroppedScaleHolder {
    @Unique private float pvputils$scale = 1f;
    @Override public float pvputils$getScale() { return pvputils$scale; }
    @Override public void pvputils$setScale(float s) { pvputils$scale = s; }
}
