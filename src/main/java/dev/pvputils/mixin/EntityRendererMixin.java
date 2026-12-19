package dev.pvputils.mixin;

import dev.pvputils.effects.EnemyEffects;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hängt die Effekt-Symbole an den Namen über dem Kopf von Gegnern. */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin<T extends Entity, S extends EntityRenderState> {
    @Inject(method = "updateRenderState", at = @At("RETURN"))
    private void pvputils$effects(T entity, S state, float tickProgress, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (state.displayName == null || !(entity instanceof PlayerEntity p) || p == mc.player) return;
        // Solange Tab gedrückt ist, auch die Symbole über dem Kopf weglassen
        if (dev.pvputils.config.ModConfig.get().hideOnTab && mc.currentScreen == null && mc.options.playerListKey.isPressed()) return;
        Text suffix = EnemyEffects.nametagSuffix(p);
        if (suffix != null) state.displayName = state.displayName.copy().append(suffix);
        Text egap = dev.pvputils.egap.EGapTracker.nametagSuffix(p);
        if (egap != null) state.displayName = state.displayName.copy().append(egap);
    }
}
