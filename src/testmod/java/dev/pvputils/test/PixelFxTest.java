package dev.pvputils.test;

import dev.pvputils.config.ModConfig;
import dev.pvputils.fx.FxLibrary;
import dev.pvputils.fx.FxPerson;
import dev.pvputils.fx.PopEffects;
import dev.pvputils.screen.FxGalleryScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/** Pixel-Kill-Effekte: jeder an mehreren Zeitpunkten, dazu Rechenzeit und Galerie. */
final class PixelFxTest {
    static final String[] KEYS = {"verpixeln", "voxelwelle", "gameover", "blockmauer", "disco", "farbbombe", "pixelportal", "geloescht", "zauberwuerfel", "pixelfresser", "prisma", "synthwave"};
    private static void ck(String n, boolean ok) { System.out.println("[AUTOTEST] " + n + ": " + (ok ? "OK" : "FEHLER")); }
    private static final float[] AT = {.1f, .25f, .4f, .55f, .72f, .88f};
    static void add(MinecraftClient mc, List<CosTest.Shot> l) {
        l.add(new CosTest.Shot(null, 30, () -> { mc.setScreen(null); mc.options.hudHidden = true; mc.options.setPerspective(Perspective.FIRST_PERSON); ModConfig.get().popFxSound = false; ModConfig.get().playEnabled = true; ModConfig.get().playTime = 1; ModConfig.get().playTimeOfDay = 126; mc.player.setYaw(0); mc.player.setPitch(6); }));
        String only = System.getenv("PVPU_FX");
        for (String k : KEYS) { if (only != null && !List.of(only.split(",")).contains(k)) continue; for (int i = 0; i < AT.length; i++) { int q = i;
            l.add(new CosTest.Shot("fx_" + k + "_" + i, 3, () -> { PopEffects.testAt = AT[q]; PopEffects.clear(); PopEffects.play(mc.world, new Vec3d(mc.player.getX(), mc.player.getY(), mc.player.getZ() + 4.6), k, true, new FxPerson.Who(mc.player.getSkin().body().texturePath(), false, 2.8f, 0xF000F0)); })); } }
        l.add(new CosTest.Shot("fx_galerie1", 40, () -> { PopEffects.clear(); PopEffects.testAt = -1; ModConfig.get().playTime = 0; mc.options.getGuiScale().setValue(2); mc.onResolutionChanged(); var g = new FxGalleryScreen(null, true); mc.setScreen(g); g.testFilter("pixel", false); }));
        l.add(new CosTest.Shot(null, 4, () -> { mc.setScreen(null); ck("Alle neuen Effekte da", List.of(KEYS).stream().allMatch(k -> FxLibrary.all().stream().anyMatch(d -> d.key().equals(k)))); }));
    }
}
