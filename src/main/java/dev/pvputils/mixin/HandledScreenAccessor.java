package dev.pvputils.mixin;

import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(HandledScreen.class)
public interface HandledScreenAccessor {
    @Accessor("x") int pvputils$getX();
    @Accessor("y") int pvputils$getY();
    @Accessor("backgroundWidth") int pvputils$getBackgroundWidth();
    @Accessor("backgroundHeight") int pvputils$getBackgroundHeight();
    @Accessor("focusedSlot") Slot pvputils$getFocusedSlot();
}
