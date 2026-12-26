package dev.pvputils.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.pvputils.ui.Ui;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.OrderedText;
import org.joml.Matrix3x2fStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Glatte Schrift genau auf das Pixelraster legen, auch wenn das Menü verkleinert oder verschoben ist. */
@Mixin(DrawContext.class)
public abstract class DrawContextMixin {
    @Shadow public abstract Matrix3x2fStack getMatrices();
    @WrapMethod(method = "drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/OrderedText;IIIZ)V", require = 0)
    private void pvputils$grid(TextRenderer tr, OrderedText t, int x, int y, int color, boolean shadow, Operation<Void> original) {
        Matrix3x2fStack m; if (!Ui.smoothActive || Math.abs((m = getMatrices()).m01) > 1e-4f || m.m00 <= 0 || m.m11 <= 0) { original.call(tr, t, x, y, color, shadow); return; }
        float g = Ui.guiScale(), px = (m.m00 * x + m.m20) * g, py = (m.m11 * y + m.m21) * g, dx = Math.round(px) - px, dy = Math.round(py) - py;
        if (Math.abs(dx) < .01f && Math.abs(dy) < .01f) { original.call(tr, t, x, y, color, shadow); return; }
        m.pushMatrix(); m.translate(dx / g / m.m00, dy / g / m.m11); original.call(tr, t, x, y, color, shadow); m.popMatrix();
    }
}
