package dev.pvputils.test;

import dev.pvputils.config.ModConfig;
import dev.pvputils.cos.CosLibrary.Cat;
import dev.pvputils.cos.Cosmetics;
import dev.pvputils.emote.Emotes;
import dev.pvputils.screen.EmoteScreen;
import dev.pvputils.screen.EmoteWheel;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.input.MouseInput;
import net.minecraft.client.option.Perspective;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.List;

/** Emotes: Bilder in der Welt und im Menü, Rad, Abbruch beim Kämpfen. */
final class EmoteTest {
    private static void ck(String n, boolean ok) { System.out.println("[AUTOTEST] " + n + ": " + (ok ? "OK" : "FEHLER")); }
    static void add(MinecraftClient mc, List<CosTest.Shot> l) {
        for (String g : Emotes.GROUPS) if (!g.equals("Alle")) for (int k = 0; k < 4; k++) { int n = k; l.add(new CosTest.Shot("em_m_" + g.charAt(0) + "_" + k, k == 0 ? 10 : 7, () -> { if (n == 0) { EmoteScreen s = new EmoteScreen(null); mc.setScreen(s); s.testGroup(g); } })); }
        l.add(new CosTest.Shot("em_rad", 10, () -> { EmoteWheel w = new EmoteWheel(); mc.setScreen(w); w.testOpen(); }));
        l.add(new CosTest.Shot(null, 4, () -> { mc.setScreen(null); ModConfig.get().emoteCam = true; mc.options.setPerspective(Perspective.FIRST_PERSON); mc.player.setPitch(4);
            String h = Emotes.play(mc, Emotes.get("dab")); var p = Emotes.of(mc.player.getId()); ck("Starten " + h, h == null && p != null && p.emote.key().equals("dab")); ck("Kamera nach vorne", mc.options.getPerspective() == Perspective.THIRD_PERSON_FRONT); Emotes.stop(mc); ck("Beenden, Kamera zurück", mc.options.getPerspective().isFirstPerson()); }));
        l.add(new CosTest.Shot(null, 6, () -> { Emotes.play(mc, Emotes.get("floss")); mc.options.attackKey.setPressed(true); Emotes.tick(mc); mc.options.attackKey.setPressed(false); var p = Emotes.of(mc.player.getId()); ck("Angreifen beendet das Emote", mc.options.getPerspective().isFirstPerson()); }));
        l.add(new CosTest.Shot(null, 6, () -> { mc.options.forwardKey.setPressed(true); String h = Emotes.play(mc, Emotes.get("floss")); mc.options.forwardKey.setPressed(false); ck("Beim Laufen geht es nicht", h != null); }));
        l.add(new CosTest.Shot(null, 4, () -> { EmoteScreen s = new EmoteScreen(null); mc.setScreen(s); s.testGroup("Tänze"); int n = ModConfig.get().emoteWheel.size(); int[] q = s.testCard(0); s.mouseClicked(new Click(q[2], q[3], new MouseInput(0, 0)), false); ck("Stern nimmt aus dem Rad", ModConfig.get().emoteWheel.size() == n - 1 && !ModConfig.get().emoteWheel.contains("floss")); s.mouseClicked(new Click(q[2], q[3], new MouseInput(0, 0)), false); ck("Stern legt zurück", ModConfig.get().emoteWheel.contains("floss")); s.mouseClicked(new Click(q[0], q[1], new MouseInput(0, 0)), false); ck("Klick spielt ab", mc.currentScreen == null && Emotes.of(mc.player.getId()) != null); Emotes.stop(mc); }));
        l.add(new CosTest.Shot(null, 8, () -> { mc.player.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET)); mc.player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE)); mc.player.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS)); mc.player.equipStack(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS)); }));
        for (String k : new String[]{"floss", "dab", "kopfkreisel", "liegestuetze"}) { l.add(new CosTest.Shot("em_r_" + k, 12, () -> { Emotes.play(mc, Emotes.get(k)); })); l.add(new CosTest.Shot(null, 6, () -> Emotes.stop(mc))); }
        l.add(new CosTest.Shot(null, 4, () -> { for (EquipmentSlot e : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) mc.player.equipStack(e, ItemStack.EMPTY); Cosmetics.pick(Cat.HEAD, "krone"); Cosmetics.pick(Cat.BACK, "erzengel"); Cosmetics.pick(Cat.TAIL, "drache"); Cosmetics.pick(Cat.SHOES, "neon"); Cosmetics.pick(Cat.ARMOR, "ritter"); }));
        for (String k : new String[]{"griddy", "salto", "meditieren", "herz", "sitzen", "fliegen", "spagat", "rad"}) { l.add(new CosTest.Shot("em_c_" + k, 11, () -> { Emotes.play(mc, Emotes.get(k)); })); l.add(new CosTest.Shot(null, 6, () -> Emotes.stop(mc))); }
    }
}
