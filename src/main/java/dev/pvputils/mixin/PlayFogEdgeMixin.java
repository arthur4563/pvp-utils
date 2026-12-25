package dev.pvputils.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.pvputils.play.Play;
import java.nio.ByteBuffer;
import net.minecraft.client.render.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Nebel am Rand der Sichtweite weglassen */
@Mixin(FogRenderer.class)
public abstract class PlayFogEdgeMixin {
    @WrapMethod(method = "applyFog(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V", require = 0)
    private void pvputils$edge(ByteBuffer b, int at, Vector4f color, float es, float ee, float rs, float re, float sky, float cloud, Operation<Void> original) { boolean n = Play.noEdge() && ee > 1e6f; original.call(b, at, color, es, ee, n ? 1e6f : rs, n ? 1.1e6f : re, sky, cloud); }
}
