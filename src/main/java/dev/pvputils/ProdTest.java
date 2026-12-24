package dev.pvputils;

import dev.pvputils.screen.HudEditorScreen;
import dev.pvputils.screen.InvseeItemsScreen;
import dev.pvputils.screen.MainMenuScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;

/** Nur aktiv mit -Dpvputils.prodtest=true: prüft die fertige Jar im echten Spiel und beendet es dann. */
final class ProdTest {
    private ProdTest() {}
    private static int step = -1, wait, ticks;

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(ProdTest::tick);
    }

    private static void tick(MinecraftClient mc) {
        if (step < 0) {
            ticks++;
            // Beim allerersten Start zeigt Minecraft vorher den Barrierefreiheits-Bildschirm
            boolean ready = mc.currentScreen instanceof TitleScreen
                    || (mc.currentScreen != null && mc.currentScreen.getClass().getSimpleName().contains("Onboarding"))
                    || (mc.currentScreen != null && ticks > 600);
            if (ready) { step = 0; wait = 40; System.out.println("[PRODTEST] Startbildschirm erreicht: " + mc.currentScreen.getClass().getSimpleName()); }
            return;
        }
        if (wait-- > 0) return;
        try {
            switch (step++) {
                case 0 -> { mc.setScreen(new MainMenuScreen(null)); wait = 10; }
                case 1, 2, 3, 4, 5, 6, 7, 8 -> { ((MainMenuScreen) mc.currentScreen).testSelectTab(step - 2); wait = 5; }
                case 9 -> { mc.setScreen(new InvseeItemsScreen(null)); wait = 10; }
                case 10 -> { mc.setScreen(new InvseeItemsScreen(null, true)); wait = 10; }
                case 11 -> { mc.setScreen(new HudEditorScreen(null)); wait = 10; }
                case 12 -> {
                    var pick = new java.util.LinkedHashMap<>(dev.pvputils.config.ModConfig.get().cosPick);
                    dev.pvputils.cos.Cosmetics.pick(dev.pvputils.cos.CosLibrary.Cat.TOTEM, "teddy");
                    var st = new net.minecraft.client.render.item.ItemRenderState();
                    mc.getItemModelManager().clearAndUpdate(st, new net.minecraft.item.ItemStack(net.minecraft.item.Items.TOTEM_OF_UNDYING), net.minecraft.item.ItemDisplayContext.FIXED, null, null, 0);
                    System.out.println("[PRODTEST] Totem getauscht: " + (st.isAnimated() ? "OK" : "FEHLER"));
                    dev.pvputils.config.ModConfig.get().cosPick = pick;
                    mc.setScreen(new dev.pvputils.screen.CosmeticsScreen(null)); wait = 5; }
                case 13, 14, 15, 16, 17, 18, 19, 20, 21, 22 -> { ((dev.pvputils.screen.CosmeticsScreen) mc.currentScreen).testCat(dev.pvputils.cos.CosLibrary.Cat.values()[step - 14]); wait = 4; }
                case 23 -> { System.out.println("[PRODTEST] OK – alle Menüs geöffnet"); wait = 100; }
                case 24 -> { System.out.println("[PRODTEST] Update-Status: " + dev.pvputils.update.Updater.statusLines() + " Jar: " + dev.pvputils.update.Updater.ownJar()); mc.scheduleStop(); }
                default -> {}
            }
        } catch (Throwable t) {
            System.out.println("[PRODTEST] FEHLER: " + t);
            t.printStackTrace();
            mc.scheduleStop();
        }
    }
}
