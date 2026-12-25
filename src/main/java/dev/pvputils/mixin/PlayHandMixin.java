package dev.pvputils.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.pvputils.play.Play;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.Mixin;

/** Item beim Schlagen nicht absenken */
@Mixin(HeldItemRenderer.class)
public abstract class PlayHandMixin {
    @WrapMethod(method = "applyEquipOffset", require = 0)
    private void pvputils$still(MatrixStack ms, Arm arm, float equip, Operation<Void> original) { original.call(ms, arm, Play.still() ? 0f : equip); }
}
