package dev.pvputils.test;

import dev.pvputils.config.ModConfig;
import dev.pvputils.play.Waypoints;
import dev.pvputils.play.Waypoints.Point;
import dev.pvputils.screen.MainMenuScreen;
import dev.pvputils.screen.WaypointScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.input.MouseInput;
import net.minecraft.client.option.Perspective;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/** Wegpunkte: setzen, Lage auf dem Bildschirm, bearbeiten, speichern. */
final class WayTest {
    private static void ck(String n, boolean ok) { System.out.println("[AUTOTEST] " + n + ": " + (ok ? "OK" : "FEHLER")); }
    private static ModConfig c() { return ModConfig.get(); }
    private static void look(MinecraftClient mc, float yaw, float pitch) { mc.player.setYaw(yaw); mc.player.setPitch(pitch); }
    private static void cmd(MinecraftClient mc, String s) { mc.player.networkHandler.sendChatCommand(s); }
    private static void click(WaypointScreen s, int[] p) { drag(s, p[0], p[1], p[0], p[1]); }
    private static void drag(WaypointScreen s, double x, double y, double X, double Y) { var in = new MouseInput(0, 0); s.mouseClicked(new Click(x, y, in), false); if (x != X || y != Y) s.mouseDragged(new Click(X, Y, in), X - x, Y - y); s.mouseReleased(new Click(X, Y, in)); }

    static void add(MinecraftClient mc, List<CosTest.Shot> l) {
        WaypointScreen[] s = {null}; Point[] p = new Point[8]; Vec3d[] at = {null};
        l.add(new CosTest.Shot(null, 30, () -> { mc.setScreen(null); mc.options.hudHidden = false; mc.options.setPerspective(Perspective.FIRST_PERSON); c().wayEnabled = true; Waypoints.all().clear(); Waypoints.fresh().look(new Point()); cmd(mc, "effect clear @s"); cmd(mc, "setblock ~ ~ ~10 gold_block"); cmd(mc, "fill ~6 ~ ~8 ~6 ~4 ~8 stone"); look(mc, 0, 0); at[0] = mc.player.getEntityPos(); }));
        l.add(new CosTest.Shot(null, 6, () -> { p[0] = Waypoints.addHere(); ck("Hier gesetzt: " + p[0].name + " " + p[0].x + " " + p[0].y, p[0].name.equals("Punkt 1") && p[0].x == Math.floor(mc.player.getX()) + .5 && p[0].y == Math.floor(mc.player.getY()) + .5 && p[0].z == Math.floor(mc.player.getZ()) + .5); p[0].z += 25; p[0].name = "Basis"; look(mc, 0, 4); }));
        l.add(new CosTest.Shot("way_blick", 8, () -> { p[1] = Waypoints.addLook(); ck("Blickpunkt am Goldblock", p[1] != null && p[1].z == Math.floor(at[0].z) + 10.5 && p[1].x == Math.floor(at[0].x) + .5); p[1].mini(); p[1].name = "Mini"; }));
        l.add(new CosTest.Shot(null, 2, () -> { float[] q = Waypoints.screen(p[1]); double dx = q[0] - mc.getWindow().getFramebufferWidth() / 2., dy = q[1] - mc.getWindow().getFramebufferHeight() / 2.; ck(String.format(java.util.Locale.ROOT, "Blickpunkt liegt im Fadenkreuz (%.1f, %.1f px daneben)", dx, dy), Math.abs(dx) < 40 && Math.abs(dy) < 40); }));
        // alle Formen, dazu kleine Punkte in Block-Mitten
        l.add(new CosTest.Shot("way_formen", 10, () -> { Point g = p[1]; double bx = Math.floor(at[0].x), by = Math.floor(at[0].y), bz = Math.floor(at[0].z) + 10; for (int i = 0; i < Waypoints.FORMS.length; i++) { Point q = Waypoints.add(new Vec3d(bx - 6 + i * 2 + .5, by + 3, bz)); q.form = i; q.size = 24; q.name = Waypoints.FORMS[i]; q.color = java.awt.Color.HSBtoRGB(i / 7f, .8f, 1) & 0xFFFFFF; } for (int i = 0; i < 4; i++) { Point q = Waypoints.add(new Vec3d(bx + i - 1, by + i % 2, bz)); q.mini(); q.size = 6; q.color = 0xFF0000; } look(mc, 0, -2); }));
        l.add(new CosTest.Shot("way_zoom", 24, () -> { look(mc, -4, 3); net.minecraft.client.option.KeyBinding.setKeyPressed(net.minecraft.client.util.InputUtil.fromTranslationKey("key.keyboard.c"), true); }));
        l.add(new CosTest.Shot("way_schraeg", 24, () -> { net.minecraft.client.option.KeyBinding.setKeyPressed(net.minecraft.client.util.InputUtil.fromTranslationKey("key.keyboard.c"), false); look(mc, 38, 14); }));
        l.add(new CosTest.Shot("way_strahl", 10, () -> { for (Point q : Waypoints.all()) q.on = q == p[0]; p[0].beam = true; look(mc, 12, -8); }));
        l.add(new CosTest.Shot(null, 14, () -> { p[0].beam = false; p[2] = Waypoints.add(new Vec3d(Math.floor(at[0].x) + 6.5, Math.floor(at[0].y) + 1.5, Math.floor(at[0].z) + 14)); p[2].walls = false; p[2].name = "Hinter Wand"; look(mc, -25, 0); }));
        l.add(new CosTest.Shot("way_wand", 14, () -> cmd(mc, "fill ~3 ~ ~8 ~9 ~4 ~8 stone")));
        l.add(new CosTest.Shot(null, 4, () -> { cmd(mc, "fill ~3 ~ ~8 ~9 ~4 ~8 air"); ck("Nähe und Sichtweite", vis(p[0], 0, 0) == 1 && vis(p[0], 10, 0) == 0 && vis(p[0], 0, 40) == 0 && vis(p[0], 100, 10) == 1); }));
        l.add(new CosTest.Shot("way_ohne_wand", 14, () -> {}));
        l.add(new CosTest.Shot(null, 12, () -> { p[4] = Waypoints.add(new Vec3d(Math.floor(at[0].x) + .5, Math.floor(at[0].y) + .5, Math.floor(at[0].z) + 10.5)); p[4].name = "Goldblock"; p[5] = Waypoints.add(new Vec3d(p[4].x, p[4].y, p[4].z + 1)); p[5].name = "Dahinter"; Waypoints.walls(false); look(mc, 0, 4); }));
        l.add(new CosTest.Shot("way_im_block", 6, () -> { ck("Punkt im angeschauten Block bleibt sichtbar", !Waypoints.hidden(p[4])); ck("Punkt hinter dem Block ist verdeckt", Waypoints.hidden(p[5])); ck("Schalter für alle", !Waypoints.walls()); }));
        l.add(new CosTest.Shot(null, 4, () -> { Waypoints.walls(true); ck("Alle wieder durch Blöcke", Waypoints.walls() && p[2].walls); Waypoints.all().remove(p[4]); Waypoints.all().remove(p[5]); }));
        l.add(new CosTest.Shot(null, 4, () -> { Waypoints.save(); int n = Waypoints.all().size(); String nm = p[0].name; Waypoints.reload(); ck("Gespeichert und wieder geladen (" + n + ")", Waypoints.all().size() == n && Waypoints.all().getFirst().name.equals(nm)); Waypoints.all().removeIf(q -> !List.of("Basis", "Mini", "Raute", "Nadel").contains(q.name)); Waypoints.all().forEach(q -> q.on = true); Point o = Waypoints.add(Vec3d.ZERO); o.world = "duelprac.example"; o.name = "Anderer Server"; look(mc, 0, 4); }));
        // Bildschirm
        l.add(new CosTest.Shot("way_liste", 14, () -> { c().menuStyle = 2; mc.options.getGuiScale().setValue(2); mc.onResolutionChanged(); mc.setScreen(s[0] = new WaypointScreen(null, null)); }));
        l.add(new CosTest.Shot(null, 6, () -> { click(s[0], s[0].testButton("hier")); p[3] = s[0].testSel(); ck("+ Hier im Menü", p[3] != null && p[3].name.startsWith("Punkt")); int[] q = s[0].testRow("Größe", 0); drag(s[0], q[0] - 80, q[1], q[0] - 200, q[1]); ck("Größe ziehen bis 1 px", p[3].size == 1); q = s[0].testRow("Name", 20); click(s[0], q); s[0].keyPressed(new KeyInput(259, 0, 2)); for (char ch : "Test".toCharArray()) s[0].charTyped(new net.minecraft.client.input.CharInput(ch, 0)); ck("Name schreiben: " + p[3].name, p[3].name.equals("Test")); }));
        l.add(new CosTest.Shot(null, 6, () -> { int[] q = s[0].testRow("X", 20); click(s[0], q); s[0].keyPressed(new KeyInput(259, 0, 2)); for (char ch : "-12,5x".toCharArray()) s[0].charTyped(new net.minecraft.client.input.CharInput(ch, 0)); ck("Koordinate schreiben: " + p[3].x, p[3].x == -124.5); s[0].mouseScrolled(q[0], q[1], 0, 1); ck("Mausrad +1 Block: " + p[3].x, p[3].x == -123.5); }));
        l.add(new CosTest.Shot("way_farbe", 10, () -> { p[3].size = 30; click(s[0], s[0].testRow("Farbe", 20)); ck("Farbkreis offen", s[0].testWheel() != null); var w = s[0].testWheel(); drag(s[0], w.x + 62, w.y + 62, w.x + 62, w.y + 114); }));
        l.add(new CosTest.Shot("way_mini", 10, () -> { var w = s[0].testWheel(); click(s[0], new int[]{w.x - 20, w.y}); ck("Farbe geändert " + Integer.toHexString(p[3].color), p[3].color != 0xEF4444 && s[0].testWheel() == null); click(s[0], s[0].testRow("Mini-Punkt", 20)); ck("Mini-Punkt", p[3].size == 3 && p[3].form == 0 && !p[3].label && !p[3].dist && p[3].color == 0xFF2020); }));
        l.add(new CosTest.Shot("way_unten", 10, () -> { click(s[0], s[0].testRow("Für neue Wegpunkte", 20)); ck("Neue sehen auch so aus", Waypoints.fresh().size == 3); int n = Waypoints.all().size(); click(s[0], s[0].testButton("weg")); ck("Löschen fragt nach", Waypoints.all().size() == n); click(s[0], s[0].testButton("weg")); ck("Gelöscht", Waypoints.all().size() == n - 1 && !Waypoints.all().contains(p[3])); }));
        for (int g : new int[]{3, 4}) l.add(new CosTest.Shot("way_gui" + g, 12, () -> { c().menuStyle = g == 3 ? 1 : 2; mc.options.getGuiScale().setValue(g); mc.onResolutionChanged(); mc.setScreen(s[0] = new WaypointScreen(null, Waypoints.all().get(2))); }));
        l.add(new CosTest.Shot("way_menue", 14, () -> { mc.options.getGuiScale().setValue(2); mc.onResolutionChanged(); MainMenuScreen m = new MainMenuScreen(null); mc.setScreen(m); m.testSelectTab(12); }));
        l.add(new CosTest.Shot(null, 6, () -> { mc.setScreen(null); Waypoints.fresh().look(new Point()); mc.options.sneakKey.setPressed(false); int n = Waypoints.all().size(); Waypoints.key(mc); ck("Taste setzt hier", Waypoints.all().size() == n + 1); Waypoints.toggle(mc); ck("Ausschalten", !c().wayEnabled); Waypoints.toggle(mc); }));
        // Laufen mit Wackeln: Punkt bleibt am Block
        l.add(new CosTest.Shot("way_laufen", 5, () -> { Waypoints.all().clear(); double bx = Math.floor(at[0].x), by = Math.floor(at[0].y), bz = Math.floor(at[0].z) + 10; for (int i = 0; i < 4; i++) { Point q = Waypoints.add(new Vec3d(bx + i - 1, by + i % 2, bz)); q.mini(); q.size = 7; } mc.options.getBobView().setValue(true); mc.options.forwardKey.setPressed(true); look(mc, 6, 4); }));
        l.add(new CosTest.Shot(null, 4, () -> { mc.options.forwardKey.setPressed(false); long t = System.nanoTime(); for (int i = 0; i < 40; i++) Waypoints.add(at[0].add(i - 20, 1, 12)); cmd(mc, "setblock " + (int) Math.floor(at[0].x) + " " + (int) Math.floor(at[0].y) + " " + ((int) Math.floor(at[0].z) + 10) + " air"); }));
        l.add(new CosTest.Shot("way_viele", 8, () -> { var ctx = new net.minecraft.client.gui.DrawContext(mc, new net.minecraft.client.gui.render.state.GuiRenderState(), 0, 0); long best = Long.MAX_VALUE; for (int i = 0; i < 60; i++) { long t = System.nanoTime(); Waypoints.hud(new net.minecraft.client.gui.DrawContext(mc, new net.minecraft.client.gui.render.state.GuiRenderState(), 0, 0), mc.getRenderTickCounter()); best = Math.min(best, System.nanoTime() - t); } ck("40 Wegpunkte: " + best / 1000 + " µs pro Bild", best < 1_500_000); }));
        l.add(new CosTest.Shot(null, 4, () -> { Waypoints.all().clear(); Waypoints.save(); }));
    }
    private static float vis(Point p, int range, int near) { int a = p.range, b = p.near; p.range = range; p.near = near; float v = Waypoints.visible(p); p.range = a; p.near = b; return v; }
}
