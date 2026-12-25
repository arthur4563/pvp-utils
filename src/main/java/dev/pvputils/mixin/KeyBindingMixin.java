package dev.pvputils.mixin;

import dev.pvputils.text.AutoText;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Auto-Text: hört mit, welche Taste gedrückt wird. */
@Mixin(KeyBinding.class)
public abstract class KeyBindingMixin {
    @Inject(method = "setKeyPressed", at = @At("HEAD"), require = 0)
    private static void pvputils$autoText(InputUtil.Key key, boolean pressed, CallbackInfo ci) { AutoText.key(key, pressed); }
}
