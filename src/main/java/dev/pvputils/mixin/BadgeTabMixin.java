package dev.pvputils.mixin;

import dev.pvputils.sync.Badge;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Bank-Symbol in der Spielerliste */
@Mixin(PlayerListHud.class)
public abstract class BadgeTabMixin {
    @Inject(method = "getPlayerName", at = @At("RETURN"), cancellable = true, require = 0)
    private void pvputils$bank(PlayerListEntry e, CallbackInfoReturnable<Text> cir) { Text t = cir.getReturnValue(), n = Badge.tab(e.getProfile().id(), t); if (n != t) cir.setReturnValue(n); }
}
