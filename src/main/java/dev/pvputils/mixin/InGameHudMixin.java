package dev.pvputils.mixin;

import dev.pvputils.totem.TotemHighlight;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Totem-Highlighter in Hotbar und Offhand. */
@Mixin(InGameHud.class)
public abstract class InGameHudMixin {
    @Inject(method = "renderHotbarItem", at = @At("HEAD"))
    private void pvputils$totemBack(DrawContext ctx, int x, int y, RenderTickCounter tick, PlayerEntity player, ItemStack stack, int seed, CallbackInfo ci) {
        if (TotemHighlight.hotbarOn(stack)) TotemHighlight.back(ctx, x, y);
    }

    @Inject(method = "renderHotbarItem", at = @At("RETURN"))
    private void pvputils$totemFront(DrawContext ctx, int x, int y, RenderTickCounter tick, PlayerEntity player, ItemStack stack, int seed, CallbackInfo ci) {
        if (TotemHighlight.hotbarOn(stack)) TotemHighlight.front(ctx, x, y);
    }
}
