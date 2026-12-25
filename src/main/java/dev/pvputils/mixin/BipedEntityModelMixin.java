package dev.pvputils.mixin;

import dev.pvputils.emote.Emotes;
import dev.pvputils.emote.Frame;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Emote-Haltung auf Kopf, Körper, Arme und Beine legen (Spieler und getragene Rüstung). */
@Mixin(BipedEntityModel.class)
public abstract class BipedEntityModelMixin {
    @Inject(method = "setAngles(Lnet/minecraft/client/render/entity/state/BipedEntityRenderState;)V", at = @At("TAIL"), require = 0)
    private void pvputils$emote(BipedEntityRenderState state, CallbackInfo ci) {
        if (!Emotes.busy() || !(state instanceof PlayerEntityRenderState s)) return;
        Emotes.Play p = Emotes.of(s.id); if (p == null) return; float w = Emotes.weight(p); if (w <= 0) return;
        BipedEntityModel<?> m = (BipedEntityModel<?>) (Object) this; Frame f = Emotes.frame(p.emote, Emotes.time(p)); float[][] q = f.parts(); ModelPart[] l = {m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg};
        for (int i = 0; i < 6; i++) { ModelPart a = l[i]; float[] b = q[i]; a.originX += (b[0] - a.originX) * w; a.originY += (24 - b[1] - a.originY) * w; a.originZ += (-b[2] - a.originZ) * w; a.pitch = pvputils$to(a.pitch, b[3], w); a.yaw = pvputils$to(a.yaw, -b[4], w); a.roll = pvputils$to(a.roll, -b[5], w); }
    }
    private static float pvputils$to(float a, float b, float w) { float d = (b - a) % 6.2831855f; if (d > 3.1415927f) d -= 6.2831855f; if (d < -3.1415927f) d += 6.2831855f; return a + d * w; }
}
