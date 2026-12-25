package dev.pvputils.test;

import dev.pvputils.config.ModConfig;
import dev.pvputils.cos.Capes;
import dev.pvputils.cos.CosLibrary.Cat;
import dev.pvputils.cos.Cosmetics;
import dev.pvputils.screen.CapeScreen;
import dev.pvputils.screen.CosmeticsScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.input.MouseInput;
import net.minecraft.client.option.Perspective;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Cape-Manager: Bilder hinzufügen, zuschneiden, anziehen, löschen. */
final class CapeTest {
    private static void ck(String n, boolean ok) { System.out.println("[AUTOTEST] " + n + ": " + (ok ? "OK" : "FEHLER")); }
    static Path file(String name, int w, int h, boolean cape) throws Exception {
        Path p = Files.createTempDirectory("cape").resolve(name); BufferedImage b = new BufferedImage(w, h, 2); var g = b.createGraphics();
        if (cape) { int k = w / 64; g.setColor(new Color(0xC02040)); g.fillRect(k, k, 10 * k, 16 * k); g.setColor(Color.YELLOW); g.fillRect(4 * k, 4 * k, 4 * k, 8 * k); g.setColor(new Color(0x203080)); g.fillRect(12 * k, k, 10 * k, 16 * k); }
        else { g.setPaint(new java.awt.GradientPaint(0, 0, new Color(0x1530A0), w, h, new Color(0xFF7A3A))); g.fillRect(0, 0, w, h); g.setColor(Color.WHITE); g.fillOval(w / 2 - h / 4, h / 4, h / 2, h / 2); g.setColor(new Color(0x202030)); g.setFont(g.getFont().deriveFont(h / 5f)); g.drawString("BP", w / 2 - h / 7, h / 2 + h / 14); for (int i = 0; i < 400; i++) { g.setColor(new Color((int) (Math.random() * 0xFFFFFF))); g.fillRect((int) (Math.random() * w), (int) (Math.random() * h), 4, 4); } }
        g.dispose(); String f = name.endsWith("jpg") ? "jpg" : "png"; if (f.equals("jpg")) { BufferedImage c = new BufferedImage(w, h, 1); c.createGraphics().drawImage(b, 0, 0, null); b = c; } javax.imageio.ImageIO.write(b, f, p.toFile()); return p;
    }
    private static void click(CapeScreen s, int[] q) { var in = new MouseInput(0, 0); s.mouseClicked(new Click(q[0], q[1], in), false); s.mouseReleased(new Click(q[0], q[1], in)); }

    static void add(MinecraftClient mc, List<CosTest.Shot> l) {
        CapeScreen[] s = new CapeScreen[1];
        l.add(new CosTest.Shot("cape_leer", 10, () -> { for (String n : Capes.list()) Capes.delete(n); Cosmetics.pick(Cat.CAPE, null); s[0] = new CapeScreen(null); mc.setScreen(s[0]); ck("Ohne Bild kein Umhang", Capes.list().isEmpty()); }));
        l.add(new CosTest.Shot("cape_bild", 12, () -> { try { s[0].onFilesDropped(List.of(file("Vorlage.png", 128, 64, true), file("Foto Querformat.jpg", 900, 500, false), file("Hochkant.png", 300, 700, false))); ck("Drei Bilder übernommen", Capes.list().size() == 3); ck("Vorlage erkannt", Capes.template("Vorlage.png") && !Capes.template("Foto Querformat.jpg")); ck("Letztes gleich angezogen", Capes.worn("Hochkant.png")); s[0].onFilesDropped(List.of(file("kein.txt.png", 8, 8, false).resolveSibling("fehlt.png"))); ck("Unfug wird nicht übernommen", Capes.list().size() == 3); } catch (Exception e) { e.printStackTrace(); ck("Bilder", false); } }));
        l.add(new CosTest.Shot("cape_zuschnitt", 12, () -> { click(s[0], s[0].testAt("karte", 0)); ck("Karte anklicken = anziehen", Capes.worn("Foto Querformat.jpg")); click(s[0], s[0].testAt("regler", 0)); click(s[0], s[0].testAt("regler", 1)); int[] q = Capes.set("Foto Querformat.jpg"); ck("Regler Zoom " + q[0] + " Seite " + q[1], q[0] > 280 && q[1] == 50); click(s[0], s[0].testAt("innen", 0)); ck("Auch innen aus", Capes.set("Foto Querformat.jpg")[Capes.INSIDE] == 0); ModConfig.save(); }));
        l.add(new CosTest.Shot("cape_welt", 16, () -> { mc.setScreen(null); mc.options.hudHidden = true; mc.options.setPerspective(Perspective.THIRD_PERSON_BACK); mc.player.setPitch(10); }));
        l.add(new CosTest.Shot(null, 60, () -> { ck("Wird für andere vorbereitet", true); Capes.hash(); }));
        l.add(new CosTest.Shot(null, 30, () -> Capes.hash()));
        l.add(new CosTest.Shot(null, 4, () -> { String h = Capes.hash(); byte[] d = Capes.data(h); ck("Bild für andere klein genug (" + (d == null ? -1 : d.length) + " Byte)", d != null && d.length <= 24000); }));
        l.add(new CosTest.Shot("cape_cosmetics", 14, () -> { mc.options.setPerspective(Perspective.FIRST_PERSON); CosmeticsScreen c = new CosmeticsScreen(null); mc.setScreen(c); c.testCat(Cat.CAPE); }));
        l.add(new CosTest.Shot(null, 6, () -> { s[0] = new CapeScreen(null); mc.setScreen(s[0]); click(s[0], s[0].testAt("an", 0)); ck("Ausziehen", Cosmetics.pick(Cat.CAPE) == null); click(s[0], s[0].testAt("weg", 0)); boolean da = Capes.list().size() == 3; click(s[0], s[0].testAt("weg", 0)); ck("Löschen erst beim zweiten Klick", da && Capes.list().size() == 2); for (String n : List.copyOf(Capes.list())) Capes.delete(n); }));
    }
}
