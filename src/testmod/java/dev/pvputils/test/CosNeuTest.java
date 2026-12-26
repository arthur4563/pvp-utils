package dev.pvputils.test;

import dev.pvputils.config.ModConfig;
import dev.pvputils.cos.CosLibrary;
import dev.pvputils.cos.CosLibrary.Cat;
import dev.pvputils.cos.CosRender;
import dev.pvputils.cos.Cosmetics;
import dev.pvputils.screen.CosmeticsScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.List;

/** Pixel-, Neon- und Gold-Paket: jedes neue Teil am Spieler und in der Galerie. */
final class CosNeuTest {
    private static void ck(String n, boolean ok) { System.out.println("[AUTOTEST] " + n + ": " + (ok ? "OK" : "FEHLER")); }
    static final String[] OUT = {"HEAD:pixelkrone,FACE:pixelbrille,BACK:pixelfl,AURA:pixel,PET:slime,WEAPON:pixel,ARMOR:pixel,SHOES:pixel,SHOULDER:slime", "HEAD:neonkrone,FACE:neonmaske,BACK:reaktor,AURA:gitter,PET:roboter,WEAPON:kosmos,SHOULDER:roboter,SHOES:rakete", "HEAD:astro,BACK:uhrwerk,AURA:planeten,PET:hai,WEAPON:eis,SHOES:rakete",
            "HEAD:spartaner,BACK:drachenschaedel,WEAPON:hammer,ARMOR:gott,AURA:equalizer", "HEAD:valkyrie,CAPE:kintsugi,FACE:kintsugi,WEAPON:magma,TAIL:kristall", "HEAD:drachenkaiser,CAPE:synth,ARMOR:gott,TAIL:kristall", "CAPE:pixelregen,HEAD:pixelkrone", "CAPE:neonstadt,FACE:pixelbrille", "CAPE:prisma,HEAD:neonkrone"};
    static void add(MinecraftClient mc, List<CosTest.Shot> l) {
        l.add(new CosTest.Shot(null, 20, () -> { mc.setScreen(null); mc.options.hudHidden = true; mc.player.getInventory().setStack(mc.player.getInventory().getSelectedSlot(), new ItemStack(Items.NETHERITE_SWORD)); }));
        for (int i = 0; i < OUT.length; i++) for (int v = 0; v < 2; v++) { int q = i, w = v; l.add(new CosTest.Shot("neu_" + i + (v == 0 ? "_vorne" : "_hinten"), 14, () -> {
            var c = ModConfig.get(); c.cosPick.clear(); for (String s : OUT[q].split(",")) { String[] p = s.split(":"); if (CosLibrary.get(Cat.valueOf(p[0]), p[1]) == null) ck("Fehlt: " + s, false); Cosmetics.pick(Cat.valueOf(p[0]), p[1]); }
            mc.options.setPerspective(w == 0 ? Perspective.THIRD_PERSON_FRONT : Perspective.THIRD_PERSON_BACK); mc.player.setPitch(w == 0 ? -4 : 8); })); }
        l.add(new CosTest.Shot("neu_hand", 14, () -> { mc.options.setPerspective(Perspective.FIRST_PERSON); mc.options.hudHidden = false; Cosmetics.pick(Cat.WEAPON, "pixel"); mc.player.setPitch(4); }));
        l.add(new CosTest.Shot("neu_hand2", 14, () -> Cosmetics.pick(Cat.WEAPON, "hammer")));
        l.add(new CosTest.Shot("neu_hand3", 14, () -> Cosmetics.pick(Cat.WEAPON, "kosmos")));
        l.add(new CosTest.Shot("neu_totem", 14, () -> { Cosmetics.pick(Cat.TOTEM, "wuerfel"); mc.player.getInventory().setStack(mc.player.getInventory().getSelectedSlot(), new ItemStack(Items.TOTEM_OF_UNDYING)); }));
        l.add(new CosTest.Shot("neu_totem2", 14, () -> Cosmetics.pick(Cat.TOTEM, "automat")));
        CosmeticsScreen[] s = {null}; for (Cat k : new Cat[]{Cat.HEAD, Cat.BACK, Cat.AURA, Cat.PET, Cat.WEAPON, Cat.CAPE, Cat.TOTEM, Cat.SHOES, Cat.TRAIL}) l.add(new CosTest.Shot("neu_menue_" + k, 12, () -> { if (s[0] == null) { mc.options.getGuiScale().setValue(2); mc.onResolutionChanged(); mc.setScreen(s[0] = new CosmeticsScreen(null)); } s[0].testCat(k); }));
        l.add(new CosTest.Shot(null, 4, () -> { mc.setScreen(null); ck("Anzahl Cosmetics: " + CosLibrary.count(), CosLibrary.count() >= 250); ModConfig.get().cosPick.clear(); }));
    }
}
