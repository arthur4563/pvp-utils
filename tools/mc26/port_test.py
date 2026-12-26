# Messungen laufen nur in 1.21.11, der Code ist derselbe
wr(T+'PerfTest.java','package dev.pvputils.test;\nfinal class PerfTest { static void add(net.minecraft.client.Minecraft mc, java.util.List<CosTest.Shot> l) {} }\n')
wr(T+'FxProbe.java','package dev.pvputils.test;\nfinal class FxProbe { static void run(net.minecraft.client.Minecraft mc, java.util.function.Consumer<String> log) {} }\n')
wr(T+'H.java','''package dev.pvputils.test;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.*;
final class H {
    static void hide(boolean b) { var h = Minecraft.getInstance().gui.hud; if (h.isHidden() != b) h.toggle(); }
    /** alte Tastennummer -> neue */
    static KeyEvent key(int old, int mods) { for (int k = 1; k < 120; k++) if (dev.pvputils.util.Keys.old(k) == old) return new KeyEvent(k, k, mods == 0 ? 0 : 192, false); throw new IllegalArgumentException("Taste " + old); }
    static MouseButtonInfo mouse(int b) { return new MouseButtonInfo(b == 0 ? 1 : b == 1 ? 3 : 2, 0); }
}
''')
for f in os.listdir(T):
    if f in('H.java','FxProbe.java'): continue
    s=rd(T+f)
    s=re.sub(r'mc\.options\.hideGui = ([^;]+);',r'H.hide(\1);',s).replace('mc.resizeDisplay()','mc.resizeGui()').replace('mc.getMainRenderTarget()','mc.gameRenderer.mainRenderTarget()').replace('mc.getOverlay()','mc.gui.overlay()').replace('mc.currentScreen','mc.gui.screen()').replace('options.forwardKey.setPressed(','options.keyUp.setDown(')
    s=s.replace('mc.gameRenderer.displayItemActivation(','mc.player.displayItemActivation(').replace('CharacterEvent(ch, 0)','CharacterEvent(ch)')
    s=re.sub(r'new net\.minecraft\.client\.input\.KeyEvent\(([^,]+), 0, ([^)]+)\)',r'H.key(\1, \2)',s); s=re.sub(r'new (?:net\.minecraft\.client\.input\.)?MouseButtonInfo\(([^,]+), 0\)',r'H.mouse(\1)',s)
    s=re.sub(r'new LevelSettings\("pvptest", GameType\.CREATIVE, false, Difficulty\.PEACEFUL, true,\s*new GameRules\([^\n]*\), WorldDataConfiguration\.DEFAULT\)','new LevelSettings("pvptest", GameType.CREATIVE, new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT)',s)
    s=s.replace('WorldPresets::createFlatWorldDimensions','p -> p.lookupOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions()')
    s=s.replace('boolean dropped = mc.player.drop(false);','int before = mc.player.getMainHandItem().getCount(); mc.gameMode.dropItem(mc.player, false); boolean dropped = mc.player.getMainHandItem().getCount() < before;')
    s=s.replace('"xyzoom"));','"xyzoom")); fake.setId(765432);')
    s=re.sub(r'"onMouseClick",\s*net\.minecraft\.world\.inventory\.Slot\.class','"slotClicked", net.minecraft.client.gui.components.inventory.SlotWidget.class',s); s=s.replace('m.invoke(screen, slot, slotId, button, type);','net.minecraft.client.gui.components.inventory.SlotWidget w = slot == null ? null : new net.minecraft.client.gui.components.inventory.SlotWidget(slot, mc, 176, 0, 0, net.minecraft.client.gui.components.inventory.SlotWidget.defaultTooltip(mc)); m.invoke(screen, w, slotId, button, type);')
    s=s.replace('onFilesDropped(','onFilesDrop(').replace('g.text("BP"','g.drawString("BP"').replace('g.text("FOTO"','g.drawString("FOTO"').replace('.getDayTime()','.getOverworldClockTime()').replace('mc.level.getLevelData().getOverworldClockTime()','mc.getSingleplayerServer().overworld().getOverworldClockTime()')
    wr(T+f,s)
