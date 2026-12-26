package dev.pvputils.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Alle Einstellungen der Mod. Wird als config/pvputils.json gespeichert. */
public final class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("pvputils.json");
    /** Muss vor "instance" stehen, sonst ist sie beim Anlegen der Standard-Konfig noch null. */
    /** Standard-Look "A2 Lila": alles in einem Lila. */
    public static final int LILA = 0x8B5CF6;
    public static final List<Integer> DEFAULT_MODULE_COLORS = List.of(LILA, LILA, LILA, LILA, LILA, LILA, LILA, LILA);
    /** Die frühere bunte Variante (eine Farbe pro Modul). */
    public static final List<Integer> COLORFUL_MODULE_COLORS = List.of(0xF87171, 0xFBBF24, 0xFB923C, 0xC084FC, 0x34D399, 0x60A5FA, 0x22D3EE, 0xA1A1AA);
    public static final int DEFAULT_MENU_TINT = 0x0E1016, DEFAULT_MENU_OPACITY = 80, DEFAULT_MENU_DIM = 33, DEFAULT_MENU_TEXT = 0xF4F4F5;
    private static ModConfig instance = new ModConfig();

    /** Version der Konfig, für einmalige Umstellungen. */
    public int configVersion = 0;

    private static int lim(int v, int a, int b) { return Math.max(a, Math.min(b, v)); }
    /** Immer genau KEY_TEXTS Plätze, nichts davon null. */
    public void fillKeyTexts() {
        if (autoTexts == null) autoTexts = new ArrayList<>();
        while (autoTexts.size() > KEY_TEXTS) autoTexts.removeLast();
        while (autoTexts.size() < KEY_TEXTS) autoTexts.add(new KeyText());
        for (int i = 0; i < KEY_TEXTS; i++) { KeyText t = autoTexts.get(i); if (t == null) autoTexts.set(i, t = new KeyText()); if (t.key == null) t.key = ""; if (t.text == null) t.text = ""; if (t.text.length() > 240) t.text = t.text.substring(0, 240); }
        autoTextMode = Math.max(0, Math.min(1, autoTextMode));
    }

    // ---------- Allgemein ----------
    public int accentColor = 0xFF000000 | LILA;

    // ---------- Blast Checker ----------
    public boolean blastEnabled = true;
    /** Getragene Rüstung (bei dir und allen anderen Spielern / Rüstungsständern). */
    public boolean blastWorn = true;
    /** Rüstungs-Items (Inventar, Hand, Boden, Item-Rahmen). */
    public boolean blastItems = true;
    public int blastColor = 0xFFFF0C0C;
    /** Ab welcher Stufe markiert wird (1-4). */
    /** Zusätzlich farbiger Rahmen um Blast-Items im Inventar (kommt automatisch, wenn Einfärben nicht geht). */
    public boolean blastFrame = false;
    /** Auch einfärben, wenn die Mod "Blast Checker" installiert ist (sonst färbt nur sie). */
    public boolean blastWithOther = false;
    public int blastMinLevel = 1;

    // ---------- Egap-Färber ----------
    /** Verzauberte Goldäpfel in eigener Farbe (alles, was ein Item zeigt: Inventar, Hand, Boden) */
    public boolean egapEnabled = true;
    public int egapColor = 0xFFB14CFF;
    /** Auch normale Goldäpfel */
    public boolean egapNormal = false;
    public int egapNormalColor = 0xFFFFC83D;

    // ---------- Auto-Text ----------
    /** Taste drücken = Nachricht oder Befehl */
    public static final class KeyText { public String key = "", text = ""; }
    public static final int KEY_TEXTS = 10;
    public boolean autoTextEnabled = true;
    /** 0 = sofort senden, 1 = Chat öffnen und Text eintragen */
    public int autoTextMode = 0;
    public List<KeyText> autoTexts = new ArrayList<>();

    // ---------- Gameplay ----------
    public boolean playEnabled = true;
    public boolean playBright = false;
    public int playBrightLevel = 100;
    public boolean playNoFog = false, playFogEdge = true, playWater = false;
    public int playWaterDist = 100;
    /** Zoom: Taste halten; Stärke in Zehnteln (40 = 4x) */
    public boolean playZoom = true, playZoomSmooth = true, playZoomScroll = true, playZoomSlow = true;
    public int playZoomFactor = 40;
    /** 0 vom Server, 1 feste Zeit, 2 echte Uhrzeit; Zeit in 100 Ticks */
    public int playTime = 0, playTimeOfDay = 60;
    /** 0 vom Server, 1 klar, 2 Regen, 3 Schnee, 4 Gewitter */
    public int playWeather = 0;
    /** 0 normal, 1 ultra-realistisch, 2 eigene Bilder */
    public int playSky = 0;
    public String playSkyDay = "tag", playSkyNight = "galaxie";
    public int playSkyLight = 100, playSkyTurn = 0, playStars = 100, playSunSize = 100;
    public boolean playSkySpin = false, playMilky = true, playShooting = true;
    public boolean playAurora = false, playAuroraDay = false;
    public int playAuroraColor = 0xFF3DFFA0, playAuroraColor2 = 0xFFA24CFF, playAuroraPower = 100, playAuroraSpeed = 100;
    /** 0 normal, 1 aus, 2 eigene */
    public int playClouds = 0, playCloudHeight = 192, playCloudColor = 0xFFFFFFFF, playCloudAlpha = 80;
    public int playParticles = 100, playCrits = 1;
    public boolean playHideExplosion = false, playHideTotem = false, playHideCrit = false, playHidePotion = false, playHideBlock = false, playHideFirework = false;
    public int playFire = 100, playFireAlpha = 100;
    public boolean playColors = false;
    public int playSat = 120, playLum = 100, playWarm = 0;
    public boolean playSwing = false, playSwingStill = false;
    public int playSwingTicks = 10;

    // ---------- Hitboxen ----------
    public boolean hitEnabled = false, hitF3 = true;
    public boolean hitPlayers = true, hitSelf = true, hitMobs = false, hitCrystals = true, hitItems = false, hitProjectiles = false, hitOther = false;
    public int hitColor = 0xFFFFFFFF, hitCrystalColor = 0xFFFF6BE8, hitOtherColor = 0xFFFFC83D;
    /** Dicke in Zehntel-Pixeln */
    public int hitWidth = 25, hitAlpha = 100, hitFill = 0, hitRange = 64;
    /** 0 ganze Box, 1 nur Ecken, 2 nur Boden */
    public int hitStyle = 0;
    public boolean hitRainbow = false, hitHurt = true, hitEye = true, hitLook = true;
    public int hitHurtColor = 0xFFFF3B3B, hitEyeColor = 0xFFFF0000, hitLookColor = 0xFF3B6BFF, hitLookLen = 20;

    // ---------- Wegpunkte (die Punkte selbst stehen in pvputils-waypoints.json) ----------
    public boolean wayEnabled = true;
    /** Name und Entfernung nur, wenn man ungefähr hinschaut */
    public boolean wayLook = false;

    // ---------- Cape-Manager ----------
    /** Getragener eigener Umhang (Dateiname) und Zuschnitt pro Bild */
    public String capeOwn = "";
    public Map<String, int[]> capeSet = new java.util.LinkedHashMap<>();
    /** Eigene Umhänge von anderen zeigen */
    public boolean syncCapes = true;

    // ---------- Durability Guard ----------
    public boolean duraEnabled = false;
    /** 0 Prozent, 1 Haltbarkeit, 2 beides */
    public int duraType = 0, duraPercent = 10, duraPoints = 30;
    public boolean duraPlain = false, duraOnly = false, duraAttack = false, duraUse = false, duraMessage = true, duraSound = true;
    /** Ausnahmen, mit Komma getrennt, * erlaubt */
    public String duraItems = "";

    // ---------- Pop-Animation ----------
    public boolean totemAnim = true;
    /** Größe in %, Dauer in Zehntelsekunden, Höhe in %, Drehung in % */
    public int totemAnimSize = 100, totemAnimTime = 20, totemAnimHeight = 0, totemAnimSpin = 100;
    /** Wie lange die Partikel um den Spieler sprühen, in Zehntelsekunden */
    public int totemAnimParticles = 15;

    // ---------- Totem Pop Counter ----------
    public boolean totemEnabled = true;
    /** Leer = jedes Item, das einen Totem-Effekt hat. Sonst z.B. "minecraft:totem_of_undying". */
    public String totemItemId = "";
    /** Server-Totem bei jedem Pop automatisch erkennen (für Server, die das Item ständig wechseln). */
    public boolean totemAuto = true;
    public boolean totemAutoMessage = true;
    /** Fallback: Pop erkennen, wenn das Totem-Item aus der Hand eines Spielers verschwindet. */
    public boolean totemItemFallback = true;
    public boolean totemChat = true;
    public String totemChatFormat = "&c{name} &7hat &e{pops} &7Totem{s} gepoppt";
    public boolean totemDeathChat = true;
    public String totemDeathFormat = "&c{name} &7ist nach &e{pops} &7Pop{s} gestorben";
    public boolean totemToast = true;
    public boolean totemHud = true;
    public int totemHudMax = 5;
    public boolean totemSound = false;
    public int totemSoundVolume = 60;
    public boolean totemCountSelf = true;
    public boolean totemResetOnDeath = true;
    /** 0 = aus. */
    public int totemResetSeconds = 0;
    /** Nur Pops von Spielern bis so viele Blöcke zählen, 0 = egal wie weit. */
    public int totemRange = 0;
    public boolean totemNametag = true;
    public int totemHudX = 6;
    public int totemHudY = 6;

    // ---------- InvSee ----------
    public boolean invseeSummary = true;
    public boolean invseeItemNames = true;
    public boolean invseeEveryChest = false;
    public boolean invseeSeparate = false;
    /** Hintergrund-Deckkraft 0-100. */
    public int invseeBackground = 85;
    public boolean invseeHideZero = true;
    /** 0 nur Anzahl, 1 Stacks (1 Stack + 46), 2 beides (×110 · 64 + 46), 3 kurz (64 + 46) */
    public int invseeStackMode = 2;
    /** Alle Raketen (jede Flugdauer) zusammenzählen */
    public boolean invseeMergeRockets = true;
    public boolean invseeShowBlast = true;
    /** Befehle, die als InvSee zählen (ohne /). */
    public String invseeCommands = "invsee,inv,openinv,see";
    public List<String> invseeItems = new ArrayList<>(List.of(
            "minecraft:totem_of_undying", "minecraft:end_crystal", "minecraft:enchanted_golden_apple"));
    /** -1 = automatisch links neben dem Inventar. */
    public int invseeListX = -1;
    public int invseeListY = -1;
    public Map<String, int[]> invseeSeparatePos = new HashMap<>();

    // ---------- Totem-Highlighter ----------
    public boolean totemHl = true;
    public boolean totemHlInventory = true, totemHlChests = true, totemHlHotbar = true, totemHlOffhand = true;
    /** Form (siehe TotemHighlight.SHAPES) */
    public int totemHlShape = 0;
    public int totemHlColor = 0x34D399, totemHlColor2 = 0x8B5CF6;
    public boolean totemHlGradient = false, totemHlRainbow = false;
    /** Deckkraft von Form, Füllung und Schein in % */
    public int totemHlOpacity = 100, totemHlFill = 25, totemHlGlow = 40;
    /** Dicke in halben Pixeln, Rundung und Größe in Pixeln */
    public int totemHlThickness = 2, totemHlRadius = 3, totemHlSize = 16;
    /** Animation (siehe TotemHighlight.ANIMS), Tempo in 1/10 pro Sekunde */
    public int totemHlAnim = 0, totemHlSpeed = 8;
    /** Andere Items abdunkeln in %, 0 = aus */
    public int totemHlDim = 0;
    /** Andere Farbe, wenn man nur noch wenige Totems hat */
    public boolean totemHlLow = false;
    public int totemHlLowCount = 2, totemHlLowColor = 0xF87171;

    // ---------- Effekte ----------
    public boolean popFxEnabled = true;
    /** Schlüssel aus FxLibrary oder "zufall" */
    public String popFxStyle = "puls";
    /** Eigener Effekt beim Kill (sonst derselbe wie beim Pop) */
    public boolean popFxKillOwn = true;
    public String popFxKillStyle = "seele";
    /** 0 Original, 1 eigene Farben, 2 Regenbogen */
    public int popFxColorMode = 0;
    public int popFxColor1 = 0x8B5CF6, popFxColor2 = 0x22D3EE;
    /** Größe, Tempo und Deckkraft in % */
    public int popFxSize = 100, popFxKillSize = 100, popFxSpeed = 100, popFxOpacity = 100;
    /** Die grün-gelben Totem-Partikel von Minecraft ausblenden */
    public boolean popFxHideVanilla = false;
    /** 0 Gegner, 1 Alle, 2 Nur ich, 3 Von mir verursacht (siehe PopEvents.WHO) */
    public int popFxWho = 0;
    /** Bei wem Kill-Effekte kommen (eigene Einstellung, wie popFxWho) */
    public int popFxKillWho = 0;
    /** Favoriten aus der Galerie; "Zufall" nimmt nur diese, wenn welche da sind */
    public List<String> popFxFavPop = new ArrayList<>(), popFxFavKill = new ArrayList<>();
    /** Effekt bei Pops und bei Kills einzeln an/aus */
    public boolean popFxPop = true, popFxKill = true;
    /** Der Besiegte spielt mit seinem Skin im Kill-Effekt mit */
    public boolean popFxPerson = true;
    /** 0 = alle Pops, 1 = nur Mace-Pops */
    public int popFxPopKind = 0;
    /** Alt (bis 2.4.0), wird in popFxPop / popFxKill / popFxPopKind übernommen */
    public int popFxMode = 3;
    /** Höhe vom Effekt in 1/10 Blöcken */
    public int popFxHeight = 0;
    public boolean popFxDeath = true;
    public boolean popFxSound = true;
    public int popFxVolume = 70;
    public int popFxAmount = 100;
    /** Neon-Ringe beim Pop */
    public boolean ringEnabled = true;
    /** Wann (siehe PopEvents.MODES), 1 = nur Mace-Pops */
    public int ringMode = 1;
    /** Bei wem (siehe PopEvents.WHO) */
    public int ringWho = 0;
    /** Dicke vom Ring in 1/100 Blöcken, Größe vom Schein in 1/100 Blöcken */
    public int ringThickness = 7, ringGlowSize = 25;
    /** 0 Durchgehend, 1 Gestrichelt, 2 Gepunktet, 3 Doppelt */
    public int ringPattern = 0;
    /** Drehen in 1/10 Umdrehungen pro Sekunde */
    public int ringSpin = 0;
    public int ringOpacity = 100;
    public boolean ringGradient = false;
    public int ringColor2 = 0xEC4899;
    public boolean ringFade = true;
    public int ringColor = 0xC4B5FD;
    public boolean ringRainbow = false;
    public boolean ringGlow = true;
    /** Anzahl Kreise 1–5 */
    public int ringCount = 1;
    /** Abstand zwischen den Kreisen in 1/100 s */
    public int ringSpacing = 65;
    /** Tempo in 1/10 (15 = 1.5x) */
    public int ringSpeed = 15;
    /** Dauer in 1/10 s */
    public int ringDuration = 20;
    /** Start- und Endgröße in 1/10 Blöcken */
    public int ringStart = 3, ringMax = 22;
    /** Höhe, Höhenabstand pro Kreis, Steigen pro Sekunde in 1/10 Blöcken */
    public int ringHeight = 0, ringGap = 0, ringRise = 0;
    /** Perlen-Spur */
    public boolean pearlTrail = true;
    /** 0 Alle, 1 Gegner, 2 Eigene */
    public int pearlTrailWho = 0;
    public int pearlTrailColor = 0x2DD4BF;
    public boolean pearlTrailRainbow = false;
    public boolean pearlTrailGlow = true;
    /** Länge in 1/10 s, Breite in 1/100 Blöcken */
    public int pearlTrailLength = 10, pearlTrailWidth = 10;
    /** 0 Band, 1 Punkte, 2 Doppelt, 3 Funken */
    public int pearlTrailStyle = 0;
    public boolean pearlTrailGradient = false;
    public int pearlTrailColor2 = 0x8B5CF6;
    public int pearlTrailOpacity = 100;
    /** Schein-Größe in 1/10 (32 = 3.2x so breit wie die Spur) */
    public int pearlTrailGlowSize = 32;
    public boolean pearlTrailTaper = true, pearlTrailFade = true, pearlTrailLand = true;
    /** HUD von BankPvP Mod ausblenden, solange Tab (Spielerliste) gedrückt ist */
    public boolean hideOnTab = true;
    /** Größe der Items in der Hand (Ich-Perspektive), in % */
    public int handMainScale = 100;
    public int handOffScale = 100;
    public int handX = 0, handY = 0, handZ = 0;
    /** Größe gedroppter Items, in % (für alle Items, die nicht in der Liste sind) */
    public int droppedScale = 100;
    /** 2D-Items: flach, zur Kamera gedreht, ein Stück pro Stapel (schneller) */
    public boolean droppedFlat = false;
    /** Ausgewählte Items mit eigener Größe */
    public List<String> droppedItems = new ArrayList<>();
    public java.util.Map<String, Integer> droppedSizes = new java.util.LinkedHashMap<>();

    // ---------- Item Lock ----------
    public boolean lockEnabled = true;
    /** Gesperrte Item-Typen, z.B. "minecraft:elytra". */
    public List<String> lockedItems = new ArrayList<>();
    public boolean lockShowIcon = true;
    /** Form vom Schloss (siehe ItemLock.STYLES) */
    public int lockStyle = 0;
    /** Material vom Schloss: Gold, Silber, Eisen, … (siehe ItemLock.MATERIALS) */
    public int lockMaterial = 0;
    /** 0 oben links, 1 oben rechts, 2 unten links, 3 unten rechts */
    public int lockCorner = 0;
    public boolean lockMessage = true;

    // ---------- Totem-Warnung ----------
    public boolean warnEnabled = true;
    /** Totem in der Haupthand zählt auch als "geschützt". */
    public boolean warnMainHand = false;
    public String warnText = "KEIN TOTEM!";
    public boolean warnShowCount = true;
    public int warnColor = 0xFFFF0C0C;
    public boolean warnBlink = true;
    public boolean warnVignette = true;
    public int warnSize = 200;
    public int warnHeight = 30;
    public boolean warnSound = true;
    /** 0 = Glocke, 1 = Bass, 2 = Amboss, 3 = Pling */
    public int warnSoundType = 0;
    public int warnSoundVolume = 80;
    /** Sekunden zwischen Wiederholungen, 0 = nur einmal. */
    public int warnRepeat = 0;
    public boolean warnOnlyEnemies = false;
    public int warnEnemyRange = 20;
    /** Warnung erst nach dem ersten Totem in der Session (nicht direkt nach dem Joinen). */
    public boolean warnOnlyAfterHeld = true;

    // ---------- Rüstungs-Warnung ----------
    public boolean armorWarnEnabled = true;
    public int armorWarnPercent = 20;
    public String armorWarnText = "RÜSTUNG FAST KAPUTT!";
    public int armorWarnColor = 0xFFF97316;
    public int armorWarnSize = 150;
    public int armorWarnHeight = 42;
    public boolean armorWarnBlink = true;
    public boolean armorWarnVignette = false;
    public boolean armorWarnElytra = true;
    public boolean armorWarnSound = true;
    public int armorWarnSoundType = 1;
    public int armorWarnVolume = 80;
    public int armorWarnRepeat = 0;

    // ---------- Updates ----------
    public boolean updateCheck = true;
    public boolean updateAuto = true;
    /** Beim Schließen nach Updates schauen, damit der nächste Start sofort die neueste Version hat */
    public boolean updateOnRestart = true;

    // ---------- Runden-Reset ----------
    public boolean roundReset = true;
    public boolean roundOnWorld = true;
    public boolean roundOnTeleport = true;
    public int roundTeleportDist = 100;
    public boolean roundOnDeath = false;
    /** Wörter im Chat, die eine neue Runde anzeigen (mit Komma getrennt). */
    public String roundWords = "";
    public boolean roundPops = true;
    public boolean roundMessage = true;

    // ---------- Totem-Anzeige über der Hotbar ----------
    public boolean totemCounter = true;
    /** Größe in Prozent (neuer Name, damit alte 70 % aus 1.4.6 nicht übernommen werden). */
    public int totemCounterSize = 100;
    public boolean totemCounterHideZero = false;
    /** Rote Zahl, wenn kein Totem in der Offhand ist. */
    public boolean totemCounterWarn = true;

    // ---------- HUD-Größen (Prozent) ----------
    public int totemHudScale = 100;

    // ---------- Menü ----------
    public boolean smoothFont = true;
    public boolean menuAnimation = true;
    /** Farbe pro Modul: Blast, Totem, Warnungen, Gegner, InvSee, Item Lock, HUD, Allgemein. */
    public List<Integer> moduleColors = new ArrayList<>(DEFAULT_MODULE_COLORS);
    /** 0 Klassisch, 1 Milchglas hell (Standard), 2 Milchglas dunkel */
    public int menuStyle = 1;
    /** Farbe vom dunklen Milchglas (gilt fürs ganze Menü) */
    public int darkGlassColor = LILA;
    /** Größe vom Menü in % und Verschiebung in GUI-Pixeln (GUI-Editor) */
    public int menuScale = 100, menuOffX = 0, menuOffY = 0;
    public int menuTint = DEFAULT_MENU_TINT;
    public int menuOpacity = DEFAULT_MENU_OPACITY;
    public int menuDim = DEFAULT_MENU_DIM;
    public int menuTextColor = DEFAULT_MENU_TEXT;

    // ---------- Cosmetics (nur im eigenen Bild) ----------
    public boolean cosOn = true;
    /** Kategorie (klein geschrieben, z.B. "head") -> gewähltes Cosmetic, Größe, Farbmodus, Farbe, Kumpel */
    public Map<String, String> cosPick = new java.util.LinkedHashMap<>();
    public Map<String, Integer> cosSize = new java.util.LinkedHashMap<>(), cosMode = new java.util.LinkedHashMap<>(), cosColor = new java.util.LinkedHashMap<>();
    public Map<String, String> cosFriendOf = new java.util.LinkedHashMap<>();
    /** Verschobene Cosmetics: "kategorie_name" -> zur Seite, hoch, nach vorne (Viertel-Pixel), drehen, neigen, kippen (Grad) */
    /** Emotes im Rad (höchstens 16), Kamera beim Emote nach vorne, Emotes von anderen zeigen */
    public List<String> emoteWheel = new ArrayList<>(List.of("floss", "griddy", "dab", "sechssieben", "siuu", "moonwalk", "macarena", "salto", "winken", "klatschen", "facepalm", "reiter", "meditieren", "sitzen", "roboter", "herz"));
    public boolean emoteCam = true, syncEmotes = true;
    /** Land für Flaggen pro Kategorie ("" = zuletzt gewähltes) */
    public Map<String, String> cosLand = new java.util.LinkedHashMap<>();
    public Map<String, int[]> cosPlace = new java.util.LinkedHashMap<>();
    public List<String> cosFriends = new ArrayList<>();
    /** In der Ego-Sicht: 0 alles, 1 nur Begleiter, 2 nichts */
    public int cosFirst = 1;
    /** Waffen-Skin: 0 Schwerter, 1 auch Äxte, 2 auch Mace */
    public int cosWeaponFor = 0;
    public boolean cosHideElytra = true, cosTotemGui = true;
    /** Elytra: 0 = normal, 1 = deine Flügel, 2 = dein Umhang (cosHideElytra ist der alte Schalter davon) */
    public int cosElytra = 1;

    // ---------- Andere Spieler mit der Mod ----------
    public boolean syncShare = true, syncShow = true, syncKills = true, syncExtras = true, syncHinted = false;
    public int syncRange = 48;
    /** Code für den Team-Modus (siehe Team); wird nie geteilt */
    public String teamKey = "";

    // ---------- HUD ----------
    public boolean hudTextShadow = true;
    public int hudBackground = 85;

    public static ModConfig get() { return instance; }

    /** Sicherungskopie vom letzten Start, bei dem alles lesbar war; kaputte Datei zum Nachschauen. */
    private static final Path BACKUP = FILE.resolveSibling("pvputils.json.bak"), BROKEN = FILE.resolveSibling("pvputils.json.kaputt"), TEMP = FILE.resolveSibling("pvputils.json.tmp");
    private static boolean loaded;

    public static void load() {
        ModConfig c = read(FILE);
        if (c != null) {
            instance = c;
            try { Files.copy(FILE, BACKUP, StandardCopyOption.REPLACE_EXISTING); } catch (Exception e) { System.err.println("[BankPvP] Sicherungskopie ging nicht: " + e); }
        } else if (Files.exists(FILE)) {
            // Datei kaputt: nie einfach mit Standard überschreiben, sondern aufheben und die Sicherungskopie nehmen
            try { Files.copy(FILE, BROKEN, StandardCopyOption.REPLACE_EXISTING); } catch (Exception ignored) {}
            if (!loaded && (c = read(BACKUP)) != null) { instance = c; System.out.println("[BankPvP] Einstellungen aus der Sicherungskopie geholt"); }
        }
        loaded = true;
        instance.sanitize();
        save();
    }

    /** null = Datei fehlt, ist leer oder kaputt */
    private static ModConfig read(Path p) {
        if (!Files.exists(p)) return null;
        try (Reader r = Files.newBufferedReader(p)) { return GSON.fromJson(r, ModConfig.class); }
        catch (Exception e) { System.err.println("[BankPvP] " + p.getFileName() + " konnte nicht gelesen werden: " + e); return null; }
    }

    /** Erst in eine zweite Datei schreiben, dann austauschen: bei einem Absturz bleibt immer eine ganze Datei übrig. */
    public static synchronized void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(TEMP, GSON.toJson(tree(!dev.pvputils.sync.Team.on())));
            try { Files.move(TEMP, FILE, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (java.nio.file.AtomicMoveNotSupportedException e) { Files.move(TEMP, FILE, StandardCopyOption.REPLACE_EXISTING); }
        } catch (Exception e) {
            System.err.println("[BankPvP] Konfig konnte nicht gespeichert werden: " + e);
        }
    }

    /** Einstellungen als JSON (kompakt) zum Teilen. */
    public static String exportJson() { return new Gson().toJson(tree(true)); }
    /** Alle Einstellungen; hide = ohne die, die nur das Team etwas angehen. */
    private static com.google.gson.JsonObject tree(boolean hide) {
        com.google.gson.JsonObject o = GSON.toJsonTree(instance).getAsJsonObject();
        if (hide) for (String k : new String[]{"teamKey", "totemItemId", "totemAuto", "totemAutoMessage", "totemItemFallback"}) o.remove(k);
        return o;
    }
    /** Was nur diesen Computer betrifft, in eine neue Konfig mitnehmen. */
    private static void keep(ModConfig c) { c.teamKey = instance.teamKey; c.totemItemId = instance.totemItemId; c.totemAuto = instance.totemAuto; c.totemAutoMessage = instance.totemAutoMessage; c.totemItemFallback = instance.totemItemFallback; c.syncShare = instance.syncShare; c.syncHinted = instance.syncHinted; }

    /** Einstellungen aus geteiltem JSON übernehmen. false = ungültig, nichts geändert. */
    public static boolean importJson(String json) {
        try {
            ModConfig c = GSON.fromJson(json, ModConfig.class);
            if (c == null) return false;
            c.sanitize(); keep(c);
            instance = c;
            save();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static void reset() {
        ModConfig c = new ModConfig(); c.teamKey = instance.teamKey; c.syncHinted = instance.syncHinted; instance = c;
        instance.sanitize(); // setzt auch die Version, sonst liefen die einmaligen Umstellungen beim nächsten Start erneut
        save();
    }

    /** Frühere Minecraft-Effekte (als Nummer gespeichert) → passender eigener Effekt. */
    private static final String[] OLD_FX = {"blitz", "supernova", "feuerwerk", "herzschlag", "phoenix", "seele", "klingen", "juwelen", "kroenung", "schwarzesloch", "herzschlag", "eis", "tornado", "galaxie",
            "totenkopf", "seele", "magie", "energie", "supernova", "riss", "sakura", "phoenix", "schwarzesloch", "himmelsstrahl", "magie", "klingen", "juwelen", "juwelen", "zufall"};
    private static String fxKey(String k, String def) {
        if (k != null && k.matches("\\d+")) k = OLD_FX[Math.min(OLD_FX.length - 1, k.length() > 3 ? 0 : Integer.parseInt(k))];
        return k != null && (k.equals(dev.pvputils.fx.PopEffects.RANDOM) || dev.pvputils.fx.FxLibrary.get(k) != null) ? k : def;
    }

    /** Nur Effekte, die es gibt, jeder einmal. */
    private static List<String> favs(List<String> l) {
        List<String> o = new ArrayList<>();
        if (l != null) for (String k : l) if (k != null && dev.pvputils.fx.FxLibrary.get(k) != null && !o.contains(k)) o.add(k);
        return o;
    }

    private void sanitize() {
        if (invseeItems == null) invseeItems = new ArrayList<>();
        if (lockedItems == null) lockedItems = new ArrayList<>();
        lockStyle = Math.floorMod(lockStyle, dev.pvputils.lock.ItemLock.STYLES.length);
        lockMaterial = Math.floorMod(lockMaterial, dev.pvputils.lock.ItemLock.MATERIALS.length);
        lockCorner = Math.floorMod(lockCorner, 4);
        totemHlShape = Math.floorMod(totemHlShape, dev.pvputils.totem.TotemHighlight.SHAPES.length);
        totemHlAnim = Math.floorMod(totemHlAnim, dev.pvputils.totem.TotemHighlight.ANIMS.length);
        totemHlOpacity = Math.max(10, Math.min(100, totemHlOpacity));
        totemHlFill = Math.max(0, Math.min(100, totemHlFill));
        totemHlGlow = Math.max(0, Math.min(100, totemHlGlow));
        totemHlThickness = Math.max(1, Math.min(8, totemHlThickness));
        totemHlRadius = Math.max(0, Math.min(8, totemHlRadius));
        totemHlSize = Math.max(12, Math.min(18, totemHlSize));
        totemHlSpeed = Math.max(1, Math.min(30, totemHlSpeed));
        totemHlDim = Math.max(0, Math.min(90, totemHlDim));
        totemHlLowCount = Math.max(1, Math.min(10, totemHlLowCount));
        invseeStackMode = Math.floorMod(invseeStackMode, 4);
        popFxStyle = fxKey(popFxStyle, "puls");
        popFxKillStyle = fxKey(popFxKillStyle, "seele");
        popFxColorMode = Math.floorMod(popFxColorMode, 3);
        popFxSize = Math.max(40, Math.min(250, popFxSize));
        popFxKillSize = Math.max(40, Math.min(250, popFxKillSize));
        popFxSpeed = Math.max(40, Math.min(250, popFxSpeed));
        popFxOpacity = Math.max(20, Math.min(100, popFxOpacity));
        popFxVolume = Math.max(0, Math.min(100, popFxVolume));
        popFxAmount = Math.max(25, Math.min(300, popFxAmount));
        handMainScale = Math.max(30, Math.min(200, handMainScale));
        handOffScale = Math.max(30, Math.min(200, handOffScale));
        handX = Math.max(-100, Math.min(100, handX)); handY = Math.max(-100, Math.min(100, handY)); handZ = Math.max(-100, Math.min(100, handZ));
        droppedScale = Math.max(25, Math.min(400, droppedScale));
        pearlTrailWho = Math.floorMod(pearlTrailWho, 3);
        pearlTrailStyle = Math.floorMod(pearlTrailStyle, dev.pvputils.fx.PearlTrails.STYLES.length);
        pearlTrailOpacity = Math.max(10, Math.min(100, pearlTrailOpacity));
        pearlTrailGlowSize = Math.max(10, Math.min(80, pearlTrailGlowSize));
        pearlTrailLength = Math.max(1, Math.min(10, pearlTrailLength));
        pearlTrailWidth = Math.max(2, Math.min(40, pearlTrailWidth));
        ringMode = Math.floorMod(ringMode, dev.pvputils.fx.PopEvents.MODES.length);
        ringWho = Math.floorMod(ringWho, dev.pvputils.fx.PopEvents.WHO.length);
        popFxMode = Math.floorMod(popFxMode, dev.pvputils.fx.PopEvents.MODES.length);
        popFxPopKind = Math.floorMod(popFxPopKind, 2);
        popFxWho = Math.floorMod(popFxWho, dev.pvputils.fx.PopEvents.WHO.length);
        popFxKillWho = Math.floorMod(popFxKillWho, dev.pvputils.fx.PopEvents.WHO.length);
        popFxFavPop = favs(popFxFavPop); popFxFavKill = favs(popFxFavKill);
        popFxHeight = Math.max(-10, Math.min(30, popFxHeight));
        ringThickness = Math.max(2, Math.min(40, ringThickness));
        ringGlowSize = Math.max(0, Math.min(80, ringGlowSize));
        ringPattern = Math.floorMod(ringPattern, dev.pvputils.fx.NeonRings.PATTERNS.length);
        ringSpin = Math.max(-30, Math.min(30, ringSpin));
        ringOpacity = Math.max(10, Math.min(100, ringOpacity));
        if (droppedItems == null) droppedItems = new ArrayList<>();
        if (droppedSizes == null) droppedSizes = new java.util.LinkedHashMap<>();
        ringCount = Math.max(1, Math.min(5, ringCount));
        ringSpacing = Math.max(0, Math.min(200, ringSpacing));
        ringSpeed = Math.max(5, Math.min(50, ringSpeed));
        ringDuration = Math.max(5, Math.min(60, ringDuration));
        ringStart = Math.max(0, Math.min(30, ringStart));
        ringMax = Math.max(5, Math.min(80, ringMax));
        ringHeight = Math.max(-20, Math.min(40, ringHeight));
        ringGap = Math.max(0, Math.min(20, ringGap));
        ringRise = Math.max(0, Math.min(30, ringRise));
        if (invseeSeparatePos == null) invseeSeparatePos = new HashMap<>();
        if (totemItemId == null) totemItemId = "";
        if (warnText == null) warnText = "KEIN TOTEM!";
        if (armorWarnText == null) armorWarnText = "RÜSTUNG FAST KAPUTT!";
        armorWarnSize = Math.max(100, Math.min(400, armorWarnSize));
        armorWarnHeight = Math.max(5, Math.min(90, armorWarnHeight));
        armorWarnPercent = Math.max(1, Math.min(90, armorWarnPercent));
        warnSize = Math.max(100, Math.min(400, warnSize));
        warnHeight = Math.max(5, Math.min(90, warnHeight));
        if (invseeCommands == null) invseeCommands = "invsee";
        if (roundWords == null) roundWords = "";
        if (moduleColors == null || moduleColors.size() != 8) moduleColors = new ArrayList<>(DEFAULT_MODULE_COLORS);
        menuOpacity = Math.max(30, Math.min(100, menuOpacity));
        menuDim = Math.max(0, Math.min(90, menuDim));
        menuScale = Math.max(50, Math.min(150, menuScale));
        menuOffX = Math.max(-2000, Math.min(2000, menuOffX)); menuOffY = Math.max(-2000, Math.min(2000, menuOffY));
        totemHudScale = Math.max(50, Math.min(250, totemHudScale));
        totemCounterSize = Math.max(40, Math.min(120, totemCounterSize));
        roundTeleportDist = Math.max(20, Math.min(1000, roundTeleportDist));
        if (totemChatFormat == null) totemChatFormat = new ModConfig().totemChatFormat;
        if (totemDeathFormat == null) totemDeathFormat = new ModConfig().totemDeathFormat;
        blastMinLevel = Math.max(1, Math.min(4, blastMinLevel));
        fillKeyTexts();
        playBrightLevel = lim(playBrightLevel, 0, 100); playWaterDist = lim(playWaterDist, 10, 200); playZoomFactor = lim(playZoomFactor, 15, 200); playTime = lim(playTime, 0, 2); playTimeOfDay = lim(playTimeOfDay, 0, 239); playWeather = lim(playWeather, 0, 4); playSky = lim(playSky, 0, 2);
        if (capeOwn == null) capeOwn = ""; if (capeSet == null) capeSet = new java.util.LinkedHashMap<>();
        if (playSkyDay == null) playSkyDay = ""; if (playSkyNight == null) playSkyNight = ""; if (duraItems == null) duraItems = "";
        playSkyLight = lim(playSkyLight, 20, 150); playSkyTurn = lim(playSkyTurn, 0, 359); playStars = lim(playStars, 0, 200); playSunSize = lim(playSunSize, 30, 300); playAuroraPower = lim(playAuroraPower, 20, 200); playAuroraSpeed = lim(playAuroraSpeed, 10, 300);
        playClouds = lim(playClouds, 0, 2); playCloudHeight = lim(playCloudHeight, 60, 400); playCloudAlpha = lim(playCloudAlpha, 5, 100); playParticles = lim(playParticles, 0, 100); playCrits = lim(playCrits, 1, 6); playFire = lim(playFire, 0, 100); playFireAlpha = lim(playFireAlpha, 0, 100);
        playSat = lim(playSat, 0, 250); playLum = lim(playLum, 50, 160); playWarm = lim(playWarm, -50, 50); playSwingTicks = lim(playSwingTicks, 2, 30);
        hitWidth = lim(hitWidth, 5, 100); hitAlpha = lim(hitAlpha, 5, 100); hitFill = lim(hitFill, 0, 80); hitRange = lim(hitRange, 5, 128); hitStyle = lim(hitStyle, 0, 2); hitLookLen = lim(hitLookLen, 5, 60);
        duraType = lim(duraType, 0, 2); duraPercent = lim(duraPercent, 1, 90); duraPoints = lim(duraPoints, 1, 500);
        totemAnimSize = lim(totemAnimSize, 10, 250); totemAnimTime = lim(totemAnimTime, 3, 80); totemAnimHeight = lim(totemAnimHeight, -50, 50); totemAnimSpin = lim(totemAnimSpin, 0, 300); totemAnimParticles = lim(totemAnimParticles, 0, 60);
        while (invseeItems.size() > 42) invseeItems.remove(invseeItems.size() - 1);
        if (cosPick == null) cosPick = new java.util.LinkedHashMap<>();
        if (cosSize == null) cosSize = new java.util.LinkedHashMap<>();
        if (cosMode == null) cosMode = new java.util.LinkedHashMap<>();
        if (cosColor == null) cosColor = new java.util.LinkedHashMap<>();
        if (cosFriendOf == null) cosFriendOf = new java.util.LinkedHashMap<>();
        if (cosFriends == null) cosFriends = new ArrayList<>();
        if (emoteWheel == null) emoteWheel = new ArrayList<>();
        emoteWheel.removeIf(k -> dev.pvputils.emote.Emotes.get(k) == null); while (emoteWheel.size() > 16) emoteWheel.removeLast();
        if (cosLand == null) cosLand = new java.util.LinkedHashMap<>();
        cosLand.values().removeIf(v -> !dev.pvputils.cos.CosFlags.has(v));
        if (cosPlace == null) cosPlace = new java.util.LinkedHashMap<>();
        dev.pvputils.cos.Cosmetics.cleanPlace(cosPlace);
        cosSize.replaceAll((k, v) -> v == null ? 100 : Math.max(50, Math.min(160, v)));
        cosMode.values().removeIf(java.util.Objects::isNull); cosColor.values().removeIf(java.util.Objects::isNull);
        cosFriends.removeIf(n -> !dev.pvputils.cos.CosSkins.validName(n));
        while (cosFriends.size() > 30) cosFriends.removeLast();
        syncRange = Math.max(8, Math.min(128, syncRange)); if (teamKey == null) teamKey = "";
        if (!cosHideElytra) { cosHideElytra = true; cosElytra = 2; }
        cosElytra = Math.floorMod(cosElytra, 3); cosFirst = Math.floorMod(cosFirst, 3); cosWeaponFor = Math.floorMod(cosWeaponFor, 3);
        dev.pvputils.cos.Cosmetics.clean(cosPick);
        // Einmalig (Version 2): Items mit Anzahl 0 in der InvSee-Übersicht standardmäßig ausblenden
        if (configVersion < 2) { invseeHideZero = true; configVersion = 2; }
        // Einmalig (Version 3): neuer Standard-Look "A2 Lila" – nur wenn die alten Standard-Farben nie geändert wurden
        if (configVersion < 3) {
            if (moduleColors.equals(COLORFUL_MODULE_COLORS)) moduleColors = new ArrayList<>(DEFAULT_MODULE_COLORS);
            if ((accentColor | 0xFF000000) == 0xFF3B82F6) accentColor = 0xFF000000 | LILA;
            if (menuOpacity == 85 && menuDim == 22) { menuOpacity = DEFAULT_MENU_OPACITY; menuDim = DEFAULT_MENU_DIM; }
            configVersion = 3;
        }
        // Einmalig (Version 4): neuer Standard-Stil Milchglas hell
        if (configVersion < 4) { menuStyle = 1; configVersion = 4; }
        // Einmalig (Version 5): Neon-Ringe nur bei Mace-Pops, "Auch beim Tod" -> Wann
        if (configVersion < 5) { ringMode = 1; popFxMode = popFxDeath ? 3 : 0; configVersion = 5; }
        // Einmalig (Version 6): "Wann" -> eigene Schalter für Pop und Kill
        if (configVersion < 6) { popFxPop = popFxMode != 2; popFxKill = popFxMode >= 2; popFxPopKind = popFxMode == 1 || popFxMode == 4 ? 1 : 0; configVersion = 6; }
        // Einmalig (Version 7): Größe für Pop und Kill getrennt
        if (configVersion < 7) { popFxKillSize = popFxSize; configVersion = 7; }
        // Einmalig (Version 8): "Bei wem" für Pop und Kill getrennt
        if (configVersion < 8) { popFxKillWho = popFxWho; configVersion = 8; }
    }
}
