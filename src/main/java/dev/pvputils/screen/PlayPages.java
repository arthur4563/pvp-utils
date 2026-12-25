package dev.pvputils.screen;

import dev.pvputils.config.ModConfig;
import dev.pvputils.play.DuraGuard;
import dev.pvputils.play.SkyImages;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/** Menü-Seiten für Gameplay, Hitboxen, Durability Guard und Pop-Animation. */
final class PlayPages {
    private PlayPages() {}
    private static ModConfig c() { return ModConfig.get(); }
    private static Setting on(String l, String d, Supplier<Boolean> g, Consumer<Boolean> s) { return new Setting.Toggle(l, d, g::get, s::accept); }
    private static Setting bar(String l, String d, int a, int b, IntSupplier g, IntConsumer s, IntFunction<String> f) { return new Setting.Slider(l, d, a, b, g, s::accept, f::apply); }
    private static String pct(int v) { return v + " %"; }

    /** peek = Menü kurz ausblenden, rebuild = Seite neu aufbauen (neue Bilder) */
    static void gameplay(List<Setting> l, Runnable peek, Runnable rebuild) {
        Supplier<Setting> look = () -> new Setting.Button("Im Spiel ansehen", "Blendet das Menü 5 Sekunden aus", "Ansehen", true, peek);
        l.add(new Setting.Header("Sicht"));
        l.add(on("Fullbright", "Alles hell, auch nachts und in Höhlen", () -> c().playBright, v -> c().playBright = v));
        l.add(bar("Helligkeit", "Wie hell Fullbright ist", 0, 100, () -> c().playBrightLevel, v -> c().playBrightLevel = v / 5 * 5, PlayPages::pct));
        l.add(on("Kein Nebel", "Nebel in der Welt und im Nether weg", () -> c().playNoFog, v -> c().playNoFog = v));
        l.add(on("Auch am Rand", "Kein Nebel am Ende der Sichtweite", () -> c().playFogEdge, v -> c().playFogEdge = v));
        l.add(on("Klares Wasser", "Unter Wasser weit sehen", () -> c().playWater, v -> c().playWater = v));
        l.add(bar("Sicht im Wasser", "Wie weit du unter Wasser siehst", 10, 200, () -> c().playWaterDist, v -> c().playWaterDist = v / 5 * 5, v -> v + " Blöcke"));
        l.add(look.get());

        l.add(new Setting.Header("Zoom"));
        l.add(on("Zoom", "Taste C halten (änderbar unter Steuerung)", () -> c().playZoom, v -> c().playZoom = v));
        l.add(bar("Stärke", "So viel größer wird das Bild", 15, 200, () -> c().playZoomFactor, v -> c().playZoomFactor = v / 5 * 5, v -> String.format("%.1fx", v / 10f)));
        l.add(on("Mausrad", "Beim Zoomen mit dem Mausrad näher oder weiter", () -> c().playZoomScroll, v -> c().playZoomScroll = v));
        l.add(on("Weich", "Weicher Übergang", () -> c().playZoomSmooth, v -> c().playZoomSmooth = v));
        l.add(on("Ruhige Maus", "Maus beim Zoomen langsamer", () -> c().playZoomSlow, v -> c().playZoomSlow = v));

        l.add(new Setting.Header("Wetter & Zeit"));
        l.add(new Setting.Cycle("Zeit", "Nur bei dir, der Server merkt nichts", new String[]{"Vom Server", "Feste Zeit", "Echte Uhrzeit"}, () -> c().playTime, v -> c().playTime = v));
        l.add(bar("Uhrzeit", "Für „Feste Zeit“", 0, 239, () -> c().playTimeOfDay, v -> c().playTimeOfDay = v, v -> { int m = (v * 6 + 360) % 1440; return String.format("%02d:%02d", m / 60, m % 60); }));
        l.add(new Setting.Cycle("Wetter", "Nur bei dir", new String[]{"Vom Server", "Klar", "Regen", "Schnee", "Gewitter"}, () -> c().playWeather, v -> c().playWeather = v));
        l.add(look.get());

        l.add(new Setting.Header("Himmel"));
        l.add(new Setting.Cycle("Himmel", "Berechneter Himmel oder Bilder", new String[]{"Normal", "Ultra-realistisch", "Bilder"}, () -> c().playSky, v -> c().playSky = v));
        List<String> keys = SkyImages.keys(); String[] names = keys.stream().map(SkyImages::name).toArray(String[]::new);
        l.add(new Setting.Cycle("Bild am Tag", "Für „Bilder“", names, () -> Math.max(0, keys.indexOf(c().playSkyDay)), v -> c().playSkyDay = keys.get(v)));
        l.add(new Setting.Cycle("Bild in der Nacht", "Für „Bilder“", names, () -> Math.max(0, keys.indexOf(c().playSkyNight)), v -> c().playSkyNight = keys.get(v)));
        l.add(new Setting.Button("Eigenes Bild", "PNG oder JPG einfach ins Menü ziehen", "Ordner", false, () -> { try { java.nio.file.Files.createDirectories(SkyImages.FOLDER); net.minecraft.util.Util.getOperatingSystem().open(SkyImages.FOLDER); } catch (Exception ignored) {} }));
        l.add(new Setting.Button("Ordner neu lesen", "Nach dem Hineinkopieren", "Neu laden", false, rebuild));
        l.add(bar("Drehung", "Bild um dich herum drehen", 0, 359, () -> c().playSkyTurn, v -> c().playSkyTurn = v, v -> v + "°"));
        l.add(on("Langsam drehen", "Eine Runde in 20 Minuten", () -> c().playSkySpin, v -> c().playSkySpin = v));
        l.add(bar("Helligkeit Himmel", "Heller oder dunkler", 20, 150, () -> c().playSkyLight, v -> c().playSkyLight = v / 5 * 5, PlayPages::pct));
        l.add(bar("Sterne", "Nur beim realistischen Himmel", 0, 200, () -> c().playStars, v -> c().playStars = v / 10 * 10, PlayPages::pct));
        l.add(bar("Sonne und Mond", "Größe, nur beim realistischen Himmel", 30, 300, () -> c().playSunSize, v -> c().playSunSize = v / 10 * 10, PlayPages::pct));
        l.add(on("Milchstraße", "Nur beim realistischen Himmel", () -> c().playMilky, v -> c().playMilky = v));
        l.add(on("Sternschnuppen", "Nur beim realistischen Himmel", () -> c().playShooting, v -> c().playShooting = v));
        l.add(look.get());

        l.add(new Setting.Header("Nordlichter"));
        l.add(on("Nordlichter", "Bewegte Lichter am Nachthimmel", () -> c().playAurora, v -> c().playAurora = v));
        l.add(new Setting.ColorPick("Farbe unten", "Unterer Rand", () -> c().playAuroraColor, v -> c().playAuroraColor = v));
        l.add(new Setting.ColorPick("Farbe oben", "Oberes Ende", () -> c().playAuroraColor2, v -> c().playAuroraColor2 = v));
        l.add(bar("Stärke Nordlicht", "Wie hell sie leuchten", 20, 200, () -> c().playAuroraPower, v -> c().playAuroraPower = v / 5 * 5, PlayPages::pct));
        l.add(bar("Tempo Nordlicht", "Wie schnell sie sich bewegen", 10, 300, () -> c().playAuroraSpeed, v -> c().playAuroraSpeed = v / 10 * 10, PlayPages::pct));
        l.add(on("Auch am Tag", "Dann etwas schwächer", () -> c().playAuroraDay, v -> c().playAuroraDay = v));
        l.add(look.get());

        l.add(new Setting.Header("Wolken"));
        l.add(new Setting.Cycle("Wolken", "Normal, aus oder eigene", new String[]{"Normal", "Aus", "Eigene"}, () -> c().playClouds, v -> c().playClouds = v));
        l.add(bar("Wolken-Höhe", "Für „Eigene“", 60, 400, () -> c().playCloudHeight, v -> c().playCloudHeight = v / 4 * 4, v -> "Y " + v));
        l.add(new Setting.ColorPick("Wolken-Farbe", "Für „Eigene“", () -> c().playCloudColor, v -> c().playCloudColor = v));
        l.add(bar("Wolken-Deckkraft", "Für „Eigene“", 5, 100, () -> c().playCloudAlpha, v -> c().playCloudAlpha = v / 5 * 5, PlayPages::pct));
        l.add(look.get());

        l.add(new Setting.Header("Partikel"));
        l.add(bar("Menge", "Weniger Partikel = mehr FPS", 0, 100, () -> c().playParticles, v -> c().playParticles = v / 5 * 5, PlayPages::pct));
        l.add(bar("Mehr Crits", "So oft kommen Crit-Partikel", 1, 6, () -> c().playCrits, v -> c().playCrits = v, v -> v + "x"));
        l.add(on("Explosionen weg", "Kristalle, Anker und TNT", () -> c().playHideExplosion, v -> c().playHideExplosion = v));
        l.add(on("Totem weg", "Totem-Partikel beim Pop", () -> c().playHideTotem, v -> c().playHideTotem = v));
        l.add(on("Crits weg", "Crit- und Verzauberungs-Partikel", () -> c().playHideCrit, v -> c().playHideCrit = v));
        l.add(on("Tränke weg", "Wirbel bei Effekten und Wurftränken", () -> c().playHidePotion, v -> c().playHidePotion = v));
        l.add(on("Blöcke weg", "Splitter beim Abbauen und Essen", () -> c().playHideBlock, v -> c().playHideBlock = v));
        l.add(on("Raketen weg", "Funken von Raketen", () -> c().playHideFirework, v -> c().playHideFirework = v));

        l.add(new Setting.Header("Feuer"));
        l.add(bar("Feuer-Höhe", "Wie hoch das Feuer im Bild steht, wenn du brennst", 0, 100, () -> c().playFire, v -> c().playFire = v / 5 * 5, PlayPages::pct));
        l.add(bar("Feuer-Deckkraft", "0 = gar kein Feuer im Bild", 0, 100, () -> c().playFireAlpha, v -> c().playFireAlpha = v / 5 * 5, v -> v == 0 ? "aus" : v + " %"));

        l.add(new Setting.Header("Farben"));
        l.add(on("Eigene Farben", "Farbfilter über dem Spiel, nicht über Menüs", () -> c().playColors, v -> c().playColors = v));
        l.add(bar("Sättigung", "0 = schwarz-weiß, mehr = kräftiger", 0, 250, () -> c().playSat, v -> c().playSat = v / 5 * 5, PlayPages::pct));
        l.add(bar("Bild-Helligkeit", "Ganzes Bild heller oder dunkler", 50, 160, () -> c().playLum, v -> c().playLum = v / 5 * 5, PlayPages::pct));
        l.add(bar("Kalt / Warm", "Bläulich oder orange", -50, 50, () -> c().playWarm, v -> c().playWarm = v / 5 * 5, v -> v == 0 ? "neutral" : v < 0 ? "kalt " + -v : "warm " + v));
        l.add(look.get());

        l.add(new Setting.Header("Schlagen"));
        l.add(on("Eigene Schlag-Animation", "Nur Optik, du schlägst nicht schneller", () -> c().playSwing, v -> c().playSwing = v));
        l.add(bar("Dauer", "Kleiner = schneller, normal sind 6", 2, 30, () -> c().playSwingTicks, v -> c().playSwingTicks = v, v -> v + " Ticks"));
        l.add(on("Item bleibt oben", "Sinkt nach einem Schlag nicht ab", () -> c().playSwingStill, v -> c().playSwingStill = v));
    }

    static void hitbox(List<Setting> l, int[] colors) {
        l.add(new Setting.Header("Aussehen"));
        l.add(new Setting.Cycle("Form", "Ganze Box, nur Ecken oder nur der Boden", new String[]{"Box", "Ecken", "Boden"}, () -> c().hitStyle, v -> c().hitStyle = v));
        l.add(bar("Dicke", "Dicke der Linien", 5, 100, () -> c().hitWidth, v -> c().hitWidth = v / 5 * 5, v -> String.format("%.1f px", v / 10f)));
        l.add(bar("Deckkraft", "Wie kräftig die Linien sind", 5, 100, () -> c().hitAlpha, v -> c().hitAlpha = v / 5 * 5, PlayPages::pct));
        l.add(bar("Füllung", "Farbige Flächen in der Box", 0, 80, () -> c().hitFill, v -> c().hitFill = v / 5 * 5, v -> v == 0 ? "aus" : v + " %"));
        l.add(on("Regenbogen", "Farbe wechselt ständig", () -> c().hitRainbow, v -> c().hitRainbow = v));
        l.add(on("Farbe bei Treffer", "Andere Farbe, wenn jemand getroffen wurde", () -> c().hitHurt, v -> c().hitHurt = v));
        l.add(new Setting.ColorPick("Treffer-Farbe", "Farbe bei Treffer", () -> c().hitHurtColor, v -> c().hitHurtColor = v));
        l.add(new Setting.Header("Farben"));
        l.add(new Setting.ColorPick("Spieler", "Farbe für Spieler", () -> c().hitColor, v -> c().hitColor = v));
        l.add(new Setting.ColorPick("Kristalle", "Farbe für End-Kristalle", () -> c().hitCrystalColor, v -> c().hitCrystalColor = v));
        l.add(new Setting.ColorPick("Alles andere", "Tiere, Items, Projektile", () -> c().hitOtherColor, v -> c().hitOtherColor = v));
        l.add(new Setting.Header("Linien"));
        l.add(on("Augen-Linie", "Ring auf Augenhöhe", () -> c().hitEye, v -> c().hitEye = v));
        l.add(new Setting.ColorPick("Farbe Augen-Linie", "Farbe vom Ring", () -> c().hitEyeColor, v -> c().hitEyeColor = v));
        l.add(on("Blickrichtung", "Linie, wohin jemand schaut", () -> c().hitLook, v -> c().hitLook = v));
        l.add(new Setting.ColorPick("Farbe Blickrichtung", "Farbe der Linie", () -> c().hitLookColor, v -> c().hitLookColor = v));
        l.add(bar("Länge Blickrichtung", "Wie lang die Linie ist", 5, 60, () -> c().hitLookLen, v -> c().hitLookLen = v, v -> String.format("%.1f Blöcke", v / 10f)));
        l.add(new Setting.Header("Bei wem"));
        l.add(on("Andere Spieler", "Unsichtbare nie, durch Wände nie", () -> c().hitPlayers, v -> c().hitPlayers = v));
        l.add(on("Du selbst", "In der dritten Person", () -> c().hitSelf, v -> c().hitSelf = v));
        l.add(on("End-Kristalle", "", () -> c().hitCrystals, v -> c().hitCrystals = v));
        l.add(on("Tiere und Monster", "", () -> c().hitMobs, v -> c().hitMobs = v));
        l.add(on("Items", "Items auf dem Boden", () -> c().hitItems, v -> c().hitItems = v));
        l.add(on("Projektile", "Perlen, Pfeile, Tränke", () -> c().hitProjectiles, v -> c().hitProjectiles = v));
        l.add(on("Alles übrige", "Boote, Rahmen, Rüstungsständer", () -> c().hitOther, v -> c().hitOther = v));
        l.add(bar("Reichweite", "Nur bis zu dieser Entfernung", 5, 128, () -> c().hitRange, v -> c().hitRange = v, v -> v + " Blöcke"));
        l.add(on("Auch bei F3+B", "F3+B zeigt dann deinen Stil", () -> c().hitF3, v -> c().hitF3 = v));
    }

    static void dura(List<Setting> l) {
        l.add(new Setting.Cycle("Grenze", "Wann gestoppt wird", new String[]{"Prozent", "Haltbarkeit", "Beides"}, () -> c().duraType, v -> c().duraType = v));
        l.add(bar("Mindest-Prozent", "Für „Prozent“ und „Beides“", 1, 90, () -> c().duraPercent, v -> c().duraPercent = v, PlayPages::pct));
        l.add(bar("Mindest-Haltbarkeit", "Für „Haltbarkeit“ und „Beides“", 1, 500, () -> c().duraPoints, v -> c().duraPoints = v, String::valueOf));
        l.add(on("Auch beim Angreifen", "Schlägt nicht mehr mit fast kaputten Waffen", () -> c().duraAttack, v -> c().duraAttack = v));
        l.add(on("Auch bei Rechtsklick", "Bogen, Hacke, Angel, Feuerzeug", () -> c().duraUse, v -> c().duraUse = v));
        l.add(on("Nur Verzaubertes", "Unverzauberte Werkzeuge dürfen kaputtgehen", () -> c().duraPlain, v -> c().duraPlain = v));
        l.add(new Setting.TextInput("Liste", "Mit Komma, * geht: stone_*, wooden_axe", "leer", () -> c().duraItems, v -> c().duraItems = v));
        l.add(new Setting.Button("Item aus der Hand", "Auf die Liste setzen oder wieder weg", "Eintragen", true, () -> { var p = MinecraftClient.getInstance().player; if (p != null) DuraGuard.flip(p.getMainHandStack()); }));
        l.add(new Setting.Cycle("Liste bedeutet", "Ausnahmen oder nur diese Items", new String[]{"Ausnahmen", "Nur diese"}, () -> c().duraOnly ? 1 : 0, v -> c().duraOnly = v == 1));
        l.add(on("Hinweis", "Text über der Hotbar", () -> c().duraMessage, v -> c().duraMessage = v));
        l.add(on("Ton", "Kurzer Warnton", () -> c().duraSound, v -> c().duraSound = v));
    }

    static void pop(List<Setting> l) {
        l.add(new Setting.Header("Pop-Animation"));
        l.add(on("Totem im Bild", "Das große Totem, das bei deinem Pop aufsteigt", () -> c().totemAnim, v -> c().totemAnim = v));
        l.add(bar("Totem-Größe", "Größe vom Totem im Bild", 10, 250, () -> c().totemAnimSize, v -> c().totemAnimSize = v / 5 * 5, PlayPages::pct));
        l.add(bar("Animations-Dauer", "Wie lange es zu sehen ist (normal 2 s)", 3, 80, () -> c().totemAnimTime, v -> c().totemAnimTime = v, v -> String.format("%.1f s", v / 10f)));
        l.add(bar("Position", "Weiter unten oder oben im Bild", -50, 50, () -> c().totemAnimHeight, v -> c().totemAnimHeight = v / 5 * 5, v -> v == 0 ? "Mitte" : (v > 0 ? "+" : "") + v));
        l.add(bar("Drehung", "Wie oft es sich dreht", 0, 300, () -> c().totemAnimSpin, v -> c().totemAnimSpin = v / 10 * 10, v -> v == 0 ? "aus" : v + " %"));
        l.add(bar("Partikel-Dauer", "Grün-gelbe Partikel um den Spieler (normal 1,5 s)", 0, 60, () -> c().totemAnimParticles, v -> c().totemAnimParticles = v, v -> v == 0 ? "aus" : String.format("%.1f s", v / 10f)));
        l.add(new Setting.Button("Testen", "Zeigt die Animation einmal", "Abspielen", true, () -> { MinecraftClient mc = MinecraftClient.getInstance(); if (mc.world != null) mc.gameRenderer.showFloatingItem(new ItemStack(Items.TOTEM_OF_UNDYING)); }));
    }
}
