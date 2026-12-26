package dev.pvputils;

import dev.pvputils.config.ModConfig;
import dev.pvputils.lock.ItemLock;
import dev.pvputils.mixin.HandledScreenAccessor;
import net.fabricmc.fabric.api.client.rendering.v1.DrawItemStackOverlayCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import dev.pvputils.hud.PvpHud;
import dev.pvputils.invsee.InvseeOverlay;
import dev.pvputils.screen.MainMenuScreen;
import dev.pvputils.totem.TotemPopTracker;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;

public final class PvpUtilsClient implements ClientModInitializer {
    public static final String MOD_ID = "pvputils";
    public static KeyBinding menuKey;
    public static KeyBinding lockKey;
    public static KeyBinding resetKey;
    public static KeyBinding emoteKey;
    public static KeyBinding zoomKey, hitKey, duraKey, wayKey, wayShowKey;

    @Override
    public void onInitializeClient() {
        ModConfig.load();
        dev.pvputils.update.Updater.onStart();
        if (dev.pvputils.update.Updater.ENABLED) net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(c -> dev.pvputils.update.Updater.onStop());
        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of(MOD_ID, "main"));
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.pvputils.menu", InputUtil.Type.KEYSYM, InputUtil.GLFW_KEY_RIGHT_SHIFT, category));

        resetKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.pvputils.reset", InputUtil.Type.KEYSYM, InputUtil.UNKNOWN_KEY.getCode(), category));
        dev.pvputils.round.RoundReset.register();
        lockKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.pvputils.lock", InputUtil.Type.KEYSYM, InputUtil.GLFW_KEY_K, category));

        emoteKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.pvputils.emote", InputUtil.Type.KEYSYM, InputUtil.GLFW_KEY_B, category));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.pvputils.zoom", InputUtil.Type.KEYSYM, InputUtil.GLFW_KEY_C, category));
        hitKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.pvputils.hitbox", InputUtil.Type.KEYSYM, InputUtil.UNKNOWN_KEY.getCode(), category));
        duraKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.pvputils.dura", InputUtil.Type.KEYSYM, InputUtil.UNKNOWN_KEY.getCode(), category));

        wayKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.pvputils.way", InputUtil.Type.KEYSYM, InputUtil.GLFW_KEY_N, category));
        wayShowKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.pvputils.wayshow", InputUtil.Type.KEYSYM, InputUtil.UNKNOWN_KEY.getCode(), category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            dev.pvputils.emote.Emotes.tick(client);
            while (emoteKey.wasPressed()) if (client.currentScreen == null && client.player != null) client.setScreen(new dev.pvputils.screen.EmoteWheel());
            dev.pvputils.totem.TotemAutoDetect.tick(client);
            TotemPopTracker.tick(client);
            dev.pvputils.fx.PopEffects.tick(client);
            dev.pvputils.fx.PopEvents.tick(client);
            dev.pvputils.fx.PearlTrails.tick(client);
            dev.pvputils.cos.Cosmetics.tick(client);
            dev.pvputils.sync.Sync.tick(client);
            dev.pvputils.warn.TotemWarning.tick(client);
            dev.pvputils.warn.ArmorWarning.tick(client);
            dev.pvputils.round.RoundReset.tick(client);
            while (resetKey.wasPressed()) dev.pvputils.round.RoundReset.reset("Taste");
            while (hitKey.wasPressed()) if (client.currentScreen == null) dev.pvputils.play.Hitbox.toggle(client);
            while (duraKey.wasPressed()) if (client.currentScreen == null) dev.pvputils.play.DuraGuard.toggle(client);
            while (wayKey.wasPressed()) if (client.currentScreen == null) dev.pvputils.play.Waypoints.key(client);
            while (wayShowKey.wasPressed()) if (client.currentScreen == null) dev.pvputils.play.Waypoints.toggle(client);
            dev.pvputils.play.Waypoints.tick(client);
            while (lockKey.wasPressed()) {
                if (client.player != null && client.currentScreen == null) {
                    ItemStack s = client.player.getMainHandStack();
                    ItemLock.toggle(s.isEmpty() ? client.player.getOffHandStack() : s);
                }
            }
            while (menuKey.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new MainMenuScreen(null));
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> { TotemPopTracker.clear(); dev.pvputils.warn.TotemWarning.reset(); });
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            TotemPopTracker.clear();
            dev.pvputils.hud.PvpHud.popStickyW = 0;
        });
        HudElementRegistry.addFirst(Identifier.of(MOD_ID, "waypoints"), dev.pvputils.play.Waypoints::hud); // unter der übrigen Anzeige
        HudElementRegistry.addLast(Identifier.of(MOD_ID, "hud"), PvpHud::render);
        InvseeOverlay.register();

        // Item Lock: Taste im Inventar über einem Slot
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof HandledScreen<?>)) return;
            ScreenKeyboardEvents.allowKeyPress(screen).register((s, key) -> {
                if (!lockKey.matchesKey(key)) return true;
                Slot slot = ((HandledScreenAccessor) s).pvputils$getFocusedSlot();
                if (slot == null || !slot.hasStack()) return true;
                ItemLock.toggle(slot.getStack());
                return false;
            });
        });
        net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.AFTER_ENTITIES.register(dev.pvputils.play.Sky::render);
        net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.AFTER_ENTITIES.register(dev.pvputils.play.Hitbox::render);
        net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.AFTER_ENTITIES.register(dev.pvputils.play.Waypoints::beams);
        net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.AFTER_ENTITIES.register(dev.pvputils.fx.NeonRings::render);
        net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.AFTER_ENTITIES.register(dev.pvputils.fx.PopEffects::render);
        net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.AFTER_ENTITIES.register(dev.pvputils.fx.PearlTrails::render);
        // Cosmetics: Hut, Gesicht und Rücken hängen an der eigenen Spieler-Figur, Aura, Spur und Haustier in der Welt
        net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof net.minecraft.client.render.entity.PlayerEntityRenderer<?> r) helper.register(new dev.pvputils.cos.CosRender.Feature(r));
        });
        net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.START_MAIN.register(c -> dev.pvputils.cos.CosRender.begin());
        net.fabricmc.fabric.api.client.rendering.v1.SpecialGuiElementRegistry.register(c -> new dev.pvputils.cos.CosGui(c.vertexConsumers()));
        net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.END_MAIN.register(c -> dev.pvputils.cos.CosRender.world = false);
        net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.AFTER_ENTITIES.register(dev.pvputils.cos.CosWorld::render);
        if (Boolean.getBoolean("pvputils.prodtest")) ProdTest.register();
        DrawItemStackOverlayCallback.EVENT.register((ctx, tr, stack, x, y) -> {
            if (dev.pvputils.blast.BlastArmor.shouldFrame(stack)) dev.pvputils.blast.BlastArmor.drawFrame(ctx, x, y);
            ItemLock.drawIcon(ctx, stack, x, y);
        });
    }
}
