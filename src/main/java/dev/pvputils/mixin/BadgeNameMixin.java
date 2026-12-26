package dev.pvputils.mixin;

import dev.pvputils.sync.Badge;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Bank-Symbol im Namensschild. Ob ein Namensschild zu sehen ist, entscheidet weiter nur Minecraft. */
@Mixin(EntityRenderer.class)
public abstract class BadgeNameMixin {
    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true, require = 0)
    private void pvputils$bank(Entity e, CallbackInfoReturnable<Text> cir) { if (e instanceof PlayerEntity p) { Text t = cir.getReturnValue(), n = Badge.name(p, t); if (n != t) cir.setReturnValue(n); } }
}
