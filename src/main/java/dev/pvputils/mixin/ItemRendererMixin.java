package dev.pvputils.mixin;

import dev.pvputils.blast.BlastArmor;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(ItemRenderer.class)
public abstract class ItemRendererMixin {
    private static final boolean TEST_NO_HOOK = Boolean.getBoolean("pvputils.testNoHook");

    @Inject(method = "renderBakedItemQuads", at = @At("HEAD"), cancellable = true)
    private static void pvputils$renderQuadsTinted(MatrixStack matrices, VertexConsumer consumer, List<BakedQuad> quads, int[] tints, int light, int overlay, CallbackInfo ci) {
        if (tints != BlastArmor.ITEM_TINTS) return;
        if (TEST_NO_HOOK) return; // Test: so tun, als würde ein anderer Renderer zeichnen
        BlastArmor.lastHookMs = System.currentTimeMillis();
        int c = BlastArmor.color();
        float r = ((c >> 16) & 0xFF) / 255f, g = ((c >> 8) & 0xFF) / 255f, b = (c & 0xFF) / 255f;
        MatrixStack.Entry entry = matrices.peek();
        for (int i = 0, n = quads.size(); i < n; i++) consumer.quad(entry, quads.get(i), r, g, b, 1.0f, light, overlay);
        ci.cancel();
    }
}
