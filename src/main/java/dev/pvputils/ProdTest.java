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
                case 1, 2, 3, 4, 5, 6, 7, 8, 9 -> { ((MainMenuScreen) mc.currentScreen).testSelectTab(step - 2); wait = 5; }
                case 10 -> { mc.setScreen(new dev.pvputils.screen.TpStudioScreen(null)); wait = 30; }
                case 11 -> { mc.setScreen(new InvseeItemsScreen(null)); wait = 10; }
                case 12 -> { mc.setScreen(new InvseeItemsScreen(null, true)); wait = 10; }
                case 13 -> { mc.setScreen(new HudEditorScreen(null)); wait = 10; }
                case 14 -> { System.out.println("[PRODTEST] OK – alle Menüs geöffnet"); wait = 100; }
                case 15 -> { System.out.println("[PRODTEST] Update-Status: " + dev.pvputils.update.Updater.statusLines() + " Jar: " + dev.pvputils.update.Updater.ownJar()); mc.scheduleStop(); }
                default -> {}
            }
        } catch (Throwable t) {
            System.out.println("[PRODTEST] FEHLER: " + t);
            t.printStackTrace();
            mc.scheduleStop();
        }
    }
}
