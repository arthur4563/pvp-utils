package dev.pvputils.mixin;

import dev.pvputils.emote.Emotes;
import dev.pvputils.emote.Frame;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Emotes: ganzen Körper verschieben und drehen (Salto, Liegen ...), Blickrichtung solange festhalten. */
@Mixin(PlayerEntityRenderer.class)
public abstract class PlayerEntityRendererMixin {
    @Inject(method = "updateRenderState(Lnet/minecraft/entity/PlayerLikeEntity;Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;F)V", at = @At("TAIL"), require = 0)
    private void pvputils$hold(net.minecraft.entity.PlayerLikeEntity e, PlayerEntityRenderState s, float delta, CallbackInfo ci) {
        if (!Emotes.busy()) return; Emotes.Play p = Emotes.of(s.id); if (p == null) return; float w = Emotes.weight(p);
        s.bodyYaw += net.minecraft.util.math.MathHelper.wrapDegrees(Emotes.yaw(p) - s.bodyYaw) * w; s.relativeHeadYaw *= 1 - w; s.pitch *= 1 - w; s.limbSwingAmplitude *= 1 - w;
    }

    @Inject(method = "setupTransforms(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;FF)V", at = @At("RETURN"), require = 0)
    private void pvputils$emote(PlayerEntityRenderState s, MatrixStack ms, float yaw, float scale, CallbackInfo ci) {
        if (!Emotes.busy()) return; Emotes.Play p = Emotes.of(s.id); if (p == null) return; float w = Emotes.weight(p); if (w <= 0) return;
        Frame f = Emotes.frame(p.emote, Emotes.time(p)); float k = .9375f / 16 * w, h = f.pivot * .9375f / 16;
        // hier zeigt -z nach vorne und +x nach rechts: halbe Drehung, damit die Maße der Haltung passen
        ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180)); ms.translate(f.x * k, f.y * k + h, f.z * k);
        ms.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-pvputils$near(f.roll) * w)); ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(pvputils$near(f.yaw) * w)); ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(pvputils$near(f.pitch) * w));
        ms.translate(0, -h, 0); ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180));
    }
    /** Bank-Symbol als eigene Zeile über dem Namen */
    @Inject(method = "renderLabelIfPresent(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/render/state/CameraRenderState;)V", at = @At("RETURN"), require = 0)
    private void pvputils$bank(PlayerEntityRenderState s, MatrixStack ms, net.minecraft.client.render.command.OrderedRenderCommandQueue q, net.minecraft.client.render.state.CameraRenderState cam, CallbackInfo ci) {
        if (s.displayName == null || s.nameLabelPos == null || !dev.pvputils.sync.Badge.above(s.id)) return;
        q.submitLabel(ms, s.nameLabelPos.add(0, s.playerName == null ? .27 : .53, 0), s.extraEars ? -10 : 0, dev.pvputils.sync.Badge.world(), !s.sneaking, s.light, s.squaredDistanceToCamera, cam);
    }
    /** Volle Umdrehungen zählen nicht, damit am Ende nichts zurückdreht. */
    private static float pvputils$near(float d) { d %= 360; return d > 180 ? d - 360 : d < -180 ? d + 360 : d; }
}
