package dev.pvputils.test;

import dev.pvputils.config.ModConfig;
import dev.pvputils.screen.MainMenuScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.input.MouseInput;

import java.util.List;

/** Menü in allen GUI-Größen: Schrift und Kanten müssen scharf sein. */
final class SharpTest {
    private static void ck(String n, boolean ok) { System.out.println("[AUTOTEST] " + n + ": " + (ok ? "OK" : "FEHLER")); }
    private static void click(MainMenuScreen s, double x, double y) { drag(s, x, y, x, y); }
    private static void drag(MainMenuScreen s, double x, double y, double X, double Y) { var in = new MouseInput(0, 0); s.mouseClicked(new Click(x, y, in), false); if (x != X || y != Y) s.mouseDragged(new Click(X, Y, in), X - x, Y - y); s.mouseReleased(new Click(X, Y, in)); }
    static void add(MinecraftClient mc, List<CosTest.Shot> l) {
        for (int st : new int[]{2, 1}) for (int gs = 1; gs <= 4; gs++) for (int tab : new int[]{0, 7}) { int g = gs, t = tab, y = st; if (y == 1 && g != 2) continue;
            l.add(new CosTest.Shot("scharf_" + y + "_gui" + g + "_" + t, 14, () -> { ModConfig.get().menuStyle = y; ModConfig.get().menuScale = 100; mc.options.getGuiScale().setValue(g); mc.onResolutionChanged(); MainMenuScreen m = new MainMenuScreen(null); mc.setScreen(m); m.testSelectTab(t); if (t == 7) m.testSelectSub(3); })); }
        for (int[] z : new int[][]{{2, 75}, {2, 85}, {3, 60}, {4, 50}, {2, 130}}) l.add(new CosTest.Shot("menue_gui" + z[0] + "_" + z[1], 14, () -> { ModConfig.get().menuStyle = 2; ModConfig.get().menuScale = z[1]; mc.options.getGuiScale().setValue(z[0]); mc.onResolutionChanged(); mc.setScreen(new MainMenuScreen(null)); }));
        l.add(new CosTest.Shot(null, 2, () -> ModConfig.get().menuScale = 100));
        // Farbkreis: aufklappen, Farbe und Helligkeit ziehen, daneben klicken = zu
        MainMenuScreen[] s = {null}; int[] alt = {0};
        l.add(new CosTest.Shot("kreis_auf", 12, () -> { ModConfig.get().menuStyle = 2; alt[0] = ModConfig.get().darkGlassColor; mc.options.getGuiScale().setValue(2); mc.onResolutionChanged(); mc.setScreen(s[0] = new MainMenuScreen(null)); s[0].testSelectTab(7); s[0].testSearch("dunkles Milchglas"); }));
        l.add(new CosTest.Shot("kreis_offen", 8, () -> { double[] p = s[0].testControl("Farbe dunkles Milchglas"); click(s[0], p[0], p[1]); ck("Farbkreis geht auf", s[0].testWheel() != null); }));
        l.add(new CosTest.Shot("kreis_rot", 8, () -> { var w = s[0].testWheel(); drag(s[0], w.x + 62, w.y + 62, w.x + 110, w.y + 62); int c = ModConfig.get().darkGlassColor; ck("Rechts im Kreis = Rot (" + Integer.toHexString(c) + ")", (c >> 16) > 240 && (c & 0xFFFF) < 0x4040 && s[0].testWheel() != null); }));
        l.add(new CosTest.Shot("kreis_dunkel", 8, () -> { var w = s[0].testWheel(); drag(s[0], w.x + 131, w.y + 20, w.x + 131, w.y + 62); int c = ModConfig.get().darkGlassColor; ck("Helligkeit halb (" + Integer.toHexString(c) + ")", (c >> 16) > 100 && (c >> 16) < 155); }));
        l.add(new CosTest.Shot("kreis_hell", 8, () -> { var w = s[0].testWheel(); click(s[0], w.x + 10 + 2 * 16 + 6, w.y + 10 + 104 + 8 + 6); ck("Feste Farbe Türkis", ModConfig.get().darkGlassColor == 0x06B6D4); }));
        l.add(new CosTest.Shot("kreis_zu", 8, () -> { var w = s[0].testWheel(); click(s[0], w.x - 30, w.y + 5); ck("Daneben klicken schließt", s[0].testWheel() == null && ModConfig.get().darkGlassColor == 0x06B6D4); }));
        for (int g : new int[]{3, 4}) l.add(new CosTest.Shot("kreis_gui" + g, 12, () -> { ModConfig.get().menuAnimation = false; ModConfig.get().menuStyle = g == 3 ? 1 : 2; ModConfig.get().darkGlassColor = alt[0]; mc.options.getGuiScale().setValue(g); mc.onResolutionChanged(); mc.setScreen(s[0] = new MainMenuScreen(null)); s[0].testSelectTab(7); s[0].testSearch("dunkles Milchglas"); double[] p = s[0].testControl("Farbe dunkles Milchglas"); click(s[0], p[0], p[1]); ck("Farbkreis bei GUI " + g, s[0].testWheel() != null); }));
        l.add(new CosTest.Shot(null, 6, () -> { ModConfig.get().menuStyle = 1; mc.options.getGuiScale().setValue(3); mc.onResolutionChanged(); mc.setScreen(null); }));
    }
}
