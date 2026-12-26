package dev.pvputils.screen;

import dev.pvputils.blast.BlastArmor;
import dev.pvputils.config.ModConfig;
import dev.pvputils.hud.PvpHud;
import dev.pvputils.invsee.InvseeOverlay;
import dev.pvputils.totem.TotemPopTracker;
import dev.pvputils.ui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.KeybindsScreen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Hauptmenü "Seitenleiste": Module links, Einstellungen in der Mitte, Live-Vorschau rechts. */
public class MainMenuScreen extends Screen {
    private static int lastTab = 0;
    private static final String[] TABS = {"Blast", "Totem Pops", "Warnungen", "InvSee", "Item Lock", "Effekte", "HUD", "Allgemein", "Auto-Text", "Gameplay", "Hitboxen", "Durability", "Wegpunkte"};
    /** Reihenfolge in der Seitenleiste */
    private static final int[] ORDER = {0, 1, 2, 3, 4, 5, 9, 10, 11, 12, 6, 8, 7};
    private static final String[] TITLES = {"Blast Checker", "Totem Pops", "Warnungen", "InvSee", "Item Lock", "Effekte", "HUD", "Allgemein", "Auto-Text", "Gameplay", "Hitboxen", "Durability Guard", "Wegpunkte"};
    private static final String[] DESCS = {
            "Färbt Explosionsschutz und Egaps ein", "Zählt, wer wie viele Totems poppt",
            "Kein Totem, Rüstung fast kaputt",
            "Zeigt bei /invsee, was der Gegner hat", "Gesperrte Items kann man nicht droppen",
            "Pop-Effekte und Item-Größen",
            "Listen und Anzeigen verschieben", dev.pvputils.update.Updater.ENABLED ? "Updates, Tasten und Konfig" : "Runden, Menü und Konfig",
            "Taste drücken = Text oder Befehl senden", "Sicht, Zoom, Himmel, Wetter, Partikel, Farben", "Eigene Hitboxen, Farben und Linien", "Stoppt Werkzeuge, bevor sie kaputtgehen", "Eigene Markierungen in der Welt"};
    private static final Item[] ICONS = {Items.NETHERITE_CHESTPLATE, Items.TOTEM_OF_UNDYING, Items.BELL,
            Items.ENDER_EYE, Items.TRIPWIRE_HOOK, Items.FIREWORK_ROCKET, Items.FILLED_MAP, Items.COMPARATOR, Items.WRITABLE_BOOK, Items.GRASS_BLOCK, Items.ARMOR_STAND, Items.DIAMOND_PICKAXE, Items.COMPASS};
    /** Welche Konfig-Felder "Zurücksetzen" pro Modul auf Standard setzt (Feldname beginnt mit …). */
    private static final String[][] RESET_PREFIX = {{"blast", "egap"}, {"totem"}, {"warn", "armorWarn"}, {"invsee"}, {"lock"}, {"popFx", "hand", "dropped", "ring", "pearl", "sync"},
            {"hud", "totemHud", "hideOnTab"}, {"update", "accentColor", "round", "menu", "moduleColors", "smoothFont", "darkGlass"}, {"autoText"}, {"play"}, {"hit"}, {"dura"}, {"way"}};
    /** Höhe einer Zeile in der Seitenleiste (bei wenig Höhe etwas kleiner). */
    private int NAV_H = 18;
    /** Sichtbare Höhe der Liste links; passt nicht alles hin, kann man sie scrollen */
    private int navH, navMax, navScroll;
    private int navRow(int i) { for (int k = 0; k < ORDER.length; k++) if (ORDER[k] == i) return wy + navY + k * NAV_H - navScroll; return wy + navY + TABS.length * NAV_H - navScroll; }
    private boolean inNav(double my) { return my >= wy + navY && my < wy + navY + navH; }
    /** Bis dann ist das Menü ausgeblendet („Im Spiel ansehen“) */
    private long peek;
    private static final String DISCORD = "https://discord.gg/ffnhaKxzAT", DISCORD_TEXT = "discord.gg/ffnhaKxzAT"; // kurz, damit es ohne Verkleinern (und damit scharf) passt
    /** Discord-Link unten links: {x, y, Breite} */
    private int[] link() { return new int[]{wx + 8, wy + wh - 15, side - 14}; }
    /** Größe der Item-Icons in der Seitenleiste (scharf: ganze Bildschirm-Pixel pro Icon-Pixel). */
    private float iconScale = 0.75f;
    /** Vorschau-Spalte rechts; fällt bei wenig Platz weg, die Seitenleiste bleibt dann voll (A2). */
    private boolean showPreview = true;
    /** Eigene Farbe pro Modul (einstellbar unter Allgemein → Farben). */
    /** Farb-Platz pro Tab (Effekte hat keinen eigenen und nimmt Lila). */
    private static final int[] COLOR_SLOT = {0, 1, 2, 4, 5, -1, 6, 7, -1, -1, -1, -1, -1};
    private int moduleColor(int i) { int k = COLOR_SLOT[i]; return k < 0 ? ModConfig.LILA : c().moduleColors.get(k) & 0xFFFFFF; }
    /** Breite der Seitenleiste: 118 normal, 30 kompakt (nur Icons) bei wenig Platz. */
    private int side = 118, navY = 58;
    private boolean compact() { return side < 60; }

    private final List<java.util.function.Supplier<Boolean>> masterGet = new ArrayList<>();
    private final List<java.util.function.Consumer<Boolean>> masterSet = new ArrayList<>();
    private String search = "";
    private boolean searchFocused;
    private boolean confirmTabReset;
    private static final int[] COLORS = {0xFFFF0C0C, 0xFFF97316, 0xFFFACC15, 0xFF22C55E, 0xFF06B6D4, 0xFF3B82F6, 0xFFA855F7, 0xFFEC4899, 0xFFFFFFFF};
    private static final int[] ACCENTS = {0xFF3B82F6, 0xFF8B5CF6, 0xFFEF4444, 0xFF10B981, 0xFFF59E0B, 0xFFEC4899};

    private final Screen parent;
    private final long openMs = System.currentTimeMillis();
    private boolean closing;
    private long closeMs;
    private int tab = lastTab;
    private final List<List<Setting>> tabs = new ArrayList<>();
    private double scroll;
    private Setting active;
    private boolean confirmReset;

    // Fenster
    private int wx, wy, ww, wh, listX, listY, listW, listH, prevX;

    public MainMenuScreen(Screen parent) {
        super(Text.literal("BankPvP Mod"));
        this.parent = parent;
        build();
    }

    private ModConfig c() { return ModConfig.get(); }

    private void build() {
        tabs.clear();
        // ---------------- Blast
        List<Setting> blast = new ArrayList<>();
        blast.add(new Setting.Toggle("Modul aktiv", "Blast Checker ein/aus", () -> c().blastEnabled, v -> c().blastEnabled = v));
        blast.add(new Setting.Colors("Farbe", "Farbe für Explosionsschutz", COLORS, () -> c().blastColor, v -> c().blastColor = v));
        blast.add(new Setting.Toggle("Getragene Rüstung", "Bei dir und allen Gegnern", () -> c().blastWorn, v -> c().blastWorn = v));
        blast.add(new Setting.Toggle("Rüstungs-Items", "Inventar, Hand, Boden, InvSee", () -> c().blastItems, v -> c().blastItems = v));
        blast.add(new Setting.Toggle("Rahmen im Inventar", "Zusätzlich farbiger Rahmen um Blast-Items", () -> c().blastFrame, v -> c().blastFrame = v));
        if (BlastArmor.OTHER_BLAST_CHECKER) {
            blast.add(0, new Setting.Toggle("Zusammen mit Blast Checker", "Blast Checker ist installiert – an = BankPvP färbt auch", () -> c().blastWithOther, v -> c().blastWithOther = v));
        }
        blast.add(new Setting.Cycle("Mindest-Stufe", "Ab welcher Stufe markiert wird", new String[]{"Stufe I", "Stufe II", "Stufe III", "Stufe IV"},
                () -> c().blastMinLevel - 1, v -> c().blastMinLevel = v + 1));
        blast.add(0, new Setting.Header("Blast Checker"));
        blast.add(new Setting.Header("Egap-Färber"));
        blast.add(new Setting.Toggle("Egaps färben", "Verzauberte Goldäpfel: Inventar, Hand, Boden, Gegner", () -> c().egapEnabled, v -> c().egapEnabled = v));
        blast.add(new Setting.ColorPick("Egap-Farbe", "Farbe für verzauberte Goldäpfel", () -> c().egapColor, v -> c().egapColor = v));
        blast.add(new Setting.Toggle("Normale Goldäpfel", "Auch normale Goldäpfel färben", () -> c().egapNormal, v -> c().egapNormal = v));
        blast.add(new Setting.ColorPick("Goldapfel-Farbe", "Farbe für normale Goldäpfel", () -> c().egapNormalColor, v -> c().egapNormalColor = v));
        tabs.add(blast);

        // ---------------- Totem
        List<Setting> totem = new ArrayList<>();
        totem.add(new Setting.Header("Pops"));
        totem.add(new Setting.Toggle("Modul aktiv", "Totem-Pops zählen", () -> c().totemEnabled, v -> c().totemEnabled = v));
        if (dev.pvputils.sync.Team.on()) { // nur für das Team sichtbar
        totem.add(new Setting.Toggle("Totem automatisch", "Erkennt das Server-Totem bei jedem Pop selbst", () -> c().totemAuto, v -> c().totemAuto = v));
        totem.add(new Setting.Toggle("Meldung bei neuem Totem", "Chat-Hinweis, wenn ein neues Item erkannt wurde", () -> c().totemAutoMessage, v -> c().totemAutoMessage = v));
        totem.add(new Setting.TextInput("Totem-Item", "Wird automatisch ausgefüllt", "echtes Totem", () -> c().totemItemId, v -> c().totemItemId = v));
        totem.add(new Setting.Button("Aus Hand übernehmen", "Server-Totem in die Hand nehmen", "Übernehmen", true, () -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null) return;
            ItemStack s = mc.player.getMainHandStack();
            c().totemItemId = s.isEmpty() ? "" : Registries.ITEM.getId(s.getItem()).toString();
        }));
        totem.add(new Setting.Toggle("Hand-Erkennung", "Zählt auch, wenn das Totem aus der Hand verschwindet", () -> c().totemItemFallback, v -> c().totemItemFallback = v));
        }
        totem.add(new Setting.Toggle("Totem über der Hotbar", "Zwischen Herzen und Essen, grüne Zahl = deine Totems", () -> c().totemCounter, v -> c().totemCounter = v));
        totem.add(new Setting.Slider("Größe", "Größe vom Totem über der Hotbar", 40, 120, () -> c().totemCounterSize, v -> c().totemCounterSize = v / 5 * 5, v -> v + " %"));
        totem.add(new Setting.Toggle("Bei 0 ausblenden", "Nicht zeigen, wenn du keine Totems hast", () -> c().totemCounterHideZero, v -> c().totemCounterHideZero = v));
        totem.add(new Setting.Toggle("Chat-Nachricht", "Nachricht bei jedem Pop", () -> c().totemChat, v -> c().totemChat = v));
        totem.add(new Setting.TextInput("Nachricht", "{name} {pops} {s}, Farben mit &", "", () -> c().totemChatFormat, v -> c().totemChatFormat = v));
        totem.add(new Setting.Toggle("Todes-Nachricht", "Wenn jemand nach Pops stirbt", () -> c().totemDeathChat, v -> c().totemDeathChat = v));
        totem.add(new Setting.TextInput("Todes-Text", "{name} {pops} {s}, Farben mit &", "", () -> c().totemDeathFormat, v -> c().totemDeathFormat = v));
        totem.add(new Setting.Toggle("Pop-Meldung oben", "Kurze Meldung oben in der Mitte", () -> c().totemToast, v -> c().totemToast = v));
        totem.add(new Setting.Toggle("HUD-Liste", "Liste mit allen Pops", () -> c().totemHud, v -> c().totemHud = v));
        totem.add(new Setting.Slider("Max. Einträge", "Spieler in der Liste", 1, 15, () -> c().totemHudMax, v -> c().totemHudMax = v, String::valueOf));
        totem.add(new Setting.Toggle("Sound beim Pop", "Kurzer Ton", () -> c().totemSound, v -> c().totemSound = v));
        totem.add(new Setting.Slider("Lautstärke", "Lautstärke vom Pop-Sound", 0, 100, () -> c().totemSoundVolume, v -> c().totemSoundVolume = v, v -> v + " %"));
        totem.add(new Setting.Toggle("Eigene Pops zählen", "Deine Pops auch anzeigen", () -> c().totemCountSelf, v -> c().totemCountSelf = v));
        totem.add(new Setting.Toggle("Reset bei Tod", "Zähler zurücksetzen, wenn jemand stirbt", () -> c().totemResetOnDeath, v -> c().totemResetOnDeath = v));
        totem.add(new Setting.Slider("Reichweite", "Nur Pops von Spielern bis so weit weg", 0, 128, () -> c().totemRange, v -> c().totemRange = v,
                v -> v == 0 ? "egal" : v + " m"));
        totem.add(new Setting.Slider("Reset nach Zeit", "Ohne Pop so lange → löschen", 0, 600, () -> c().totemResetSeconds, v -> c().totemResetSeconds = v / 10 * 10,
                v -> v == 0 ? "aus" : v + " s"));
        totem.add(new Setting.Button("Liste leeren", "Alle Zähler auf 0", "Leeren", false, TotemPopTracker::clear));

        totem.add(new Setting.Header("Highlighter"));
        totem.add(new Setting.Toggle("Totem-Highlighter", "Hebt Totems im Inventar und in der Hotbar hervor", () -> c().totemHl, v -> c().totemHl = v));
        totem.add(new Setting.Cycle("Form", "Rahmen, Ecken, Kreis, Unterstrich oder keine", dev.pvputils.totem.TotemHighlight.SHAPES, () -> c().totemHlShape, v -> c().totemHlShape = v));
        totem.add(new Setting.ColorPick("Farbe", "Farbe der Hervorhebung", () -> c().totemHlColor, v -> c().totemHlColor = v & 0xFFFFFF));
        totem.add(new Setting.Toggle("Farbverlauf", "Nach unten in Farbe 2 übergehen", () -> c().totemHlGradient, v -> c().totemHlGradient = v));
        totem.add(new Setting.ColorPick("Farbe 2", "Zweite Farbe für den Verlauf", () -> c().totemHlColor2, v -> c().totemHlColor2 = v & 0xFFFFFF));
        totem.add(new Setting.Toggle("Regenbogen", "Alle Farben, bewegt sich", () -> c().totemHlRainbow, v -> c().totemHlRainbow = v));
        totem.add(new Setting.Slider("Deckkraft", "Wie kräftig die Form ist", 10, 100, () -> c().totemHlOpacity, v -> c().totemHlOpacity = v, v -> v + " %"));
        totem.add(new Setting.Slider("Füllung", "Farbige Fläche hinter dem Totem", 0, 100, () -> c().totemHlFill, v -> c().totemHlFill = v, v -> v == 0 ? "aus" : v + " %"));
        totem.add(new Setting.Slider("Leuchten", "Schein vom Rand nach innen", 0, 100, () -> c().totemHlGlow, v -> c().totemHlGlow = v, v -> v == 0 ? "aus" : v + " %"));
        totem.add(new Setting.Slider("Dicke", "Dicke der Form", 1, 8, () -> c().totemHlThickness, v -> c().totemHlThickness = v, v -> String.format("%.1f px", v / 2f)));
        totem.add(new Setting.Slider("Rundung", "Wie rund die Ecken sind", 0, 8, () -> c().totemHlRadius, v -> c().totemHlRadius = v, v -> v + " px"));
        totem.add(new Setting.Slider("Größe", "Größe im Slot", 12, 18, () -> c().totemHlSize, v -> c().totemHlSize = v, v -> v + " px"));
        totem.add(new Setting.Cycle("Animation", "Pulsieren, Blinken oder Lauflicht", dev.pvputils.totem.TotemHighlight.ANIMS, () -> c().totemHlAnim, v -> c().totemHlAnim = v));
        totem.add(new Setting.Slider("Tempo", "Tempo von Animation und Regenbogen", 1, 30, () -> c().totemHlSpeed, v -> c().totemHlSpeed = v, v -> String.format("%.1fx", v / 10f)));
        totem.add(new Setting.Slider("Andere abdunkeln", "Macht alle anderen Items im Inventar dunkler", 0, 90, () -> c().totemHlDim, v -> c().totemHlDim = v, v -> v == 0 ? "aus" : v + " %"));
        totem.add(new Setting.Toggle("Warnfarbe", "Andere Farbe, wenn du nur noch wenige Totems hast", () -> c().totemHlLow, v -> c().totemHlLow = v));
        totem.add(new Setting.Slider("Warnen ab", "So viele Totems oder weniger", 1, 10, () -> c().totemHlLowCount, v -> c().totemHlLowCount = v, String::valueOf));
        totem.add(new Setting.ColorPick("Farbe Warnung", "Farbe bei wenigen Totems", () -> c().totemHlLowColor, v -> c().totemHlLowColor = v & 0xFFFFFF));
        totem.add(new Setting.Toggle("Im Inventar", "Dein eigenes Inventar", () -> c().totemHlInventory, v -> c().totemHlInventory = v));
        totem.add(new Setting.Toggle("In Kisten", "Kisten, Shulker und andere Fenster", () -> c().totemHlChests, v -> c().totemHlChests = v));
        totem.add(new Setting.Toggle("In der Hotbar", "Hotbar unten am Bildschirm", () -> c().totemHlHotbar, v -> c().totemHlHotbar = v));
        totem.add(new Setting.Toggle("In der Offhand", "Offhand-Slot neben der Hotbar", () -> c().totemHlOffhand, v -> c().totemHlOffhand = v));
        PlayPages.pop(totem);
        tabs.add(totem);

        // ---------------- Totem-Warnung
        List<Setting> warn = new ArrayList<>();
        warn.add(new Setting.Header("Totem-Warnung"));
        warn.add(new Setting.Toggle("Totem-Warnung", "Warnung, wenn kein Totem in der Offhand", () -> c().warnEnabled, v -> c().warnEnabled = v));
        warn.add(new Setting.TextInput("Text", "Farben mit &, z.B. &lKEIN TOTEM", "KEIN TOTEM!", () -> c().warnText, v -> c().warnText = v));
        warn.add(new Setting.Colors("Farbe", "Farbe von Text und Rand", COLORS, () -> c().warnColor, v -> c().warnColor = v));
        warn.add(new Setting.Slider("Größe", "Textgröße", 100, 400, () -> c().warnSize, v -> c().warnSize = v / 25 * 25, v -> v + " %"));
        warn.add(new Setting.Slider("Höhe", "Position von oben", 5, 90, () -> c().warnHeight, v -> c().warnHeight = v, v -> v + " %"));
        warn.add(new Setting.Toggle("Blinken", "Text und Rand pulsieren", () -> c().warnBlink, v -> c().warnBlink = v));
        warn.add(new Setting.Toggle("Roter Rand", "Bildschirmrand einfärben", () -> c().warnVignette, v -> c().warnVignette = v));
        warn.add(new Setting.Toggle("Totems im Inventar", "Zeigt, wie viele du noch hast", () -> c().warnShowCount, v -> c().warnShowCount = v));
        warn.add(new Setting.Toggle("Haupthand zählt", "Totem in der Hand = keine Warnung", () -> c().warnMainHand, v -> c().warnMainHand = v));
        warn.add(new Setting.Toggle("Ton", "Ton, wenn das Totem weg ist", () -> c().warnSound, v -> c().warnSound = v));
        warn.add(new Setting.Cycle("Ton-Art", "Welcher Ton", dev.pvputils.warn.TotemWarning.SOUNDS, () -> c().warnSoundType, v -> {
            c().warnSoundType = v;
            dev.pvputils.warn.TotemWarning.playSound(c());
        }));
        warn.add(new Setting.Slider("Lautstärke", "Lautstärke vom Warnton", 0, 100, () -> c().warnSoundVolume, v -> c().warnSoundVolume = v, v -> v + " %"));
        warn.add(new Setting.Slider("Ton wiederholen", "Alle X Sekunden, solange es fehlt", 0, 10, () -> c().warnRepeat, v -> c().warnRepeat = v,
                v -> v == 0 ? "nur 1x" : v + " s"));
        warn.add(new Setting.Toggle("Nur bei Gegnern", "Nur wenn Spieler in der Nähe sind", () -> c().warnOnlyEnemies, v -> c().warnOnlyEnemies = v));
        warn.add(new Setting.Slider("Gegner-Reichweite", "Blöcke", 5, 64, () -> c().warnEnemyRange, v -> c().warnEnemyRange = v, v -> v + " m"));
        warn.add(new Setting.Toggle("Erst nach 1. Totem", "Nicht warnen, bevor du je eins hattest", () -> c().warnOnlyAfterHeld, v -> c().warnOnlyAfterHeld = v));
        warn.add(new Setting.Button("Ton testen", "Warnton abspielen", "Abspielen", false, () -> dev.pvputils.warn.TotemWarning.playSound(c())));

        warn.add(new Setting.Header("Rüstungs-Warnung"));
        warn.add(new Setting.Toggle("Rüstungs-Warnung", "Warnung, wenn Rüstung fast kaputt ist", () -> c().armorWarnEnabled, v -> c().armorWarnEnabled = v));
        warn.add(new Setting.Slider("Warnen ab", "Haltbarkeit eines Teils", 1, 50, () -> c().armorWarnPercent, v -> c().armorWarnPercent = v, v -> "≤ " + v + " %"));
        warn.add(new Setting.Toggle("Elytra zählt", "Auch Elytra überwachen", () -> c().armorWarnElytra, v -> c().armorWarnElytra = v));
        warn.add(new Setting.TextInput("Text", "Farben mit &", "RÜSTUNG FAST KAPUTT!", () -> c().armorWarnText, v -> c().armorWarnText = v));
        warn.add(new Setting.Colors("Farbe", "Farbe von Text und Rand", COLORS, () -> c().armorWarnColor, v -> c().armorWarnColor = v));
        warn.add(new Setting.Slider("Größe", "Textgröße", 100, 400, () -> c().armorWarnSize, v -> c().armorWarnSize = v / 25 * 25, v -> v + " %"));
        warn.add(new Setting.Slider("Höhe", "Position von oben", 5, 90, () -> c().armorWarnHeight, v -> c().armorWarnHeight = v, v -> v + " %"));
        warn.add(new Setting.Toggle("Blinken", "Text pulsiert", () -> c().armorWarnBlink, v -> c().armorWarnBlink = v));
        warn.add(new Setting.Toggle("Farbiger Rand", "Bildschirmrand einfärben", () -> c().armorWarnVignette, v -> c().armorWarnVignette = v));
        warn.add(new Setting.Toggle("Ton", "Ton, wenn ein Teil unter die Grenze fällt", () -> c().armorWarnSound, v -> c().armorWarnSound = v));
        warn.add(new Setting.Cycle("Ton-Art", "Welcher Ton", dev.pvputils.warn.TotemWarning.SOUNDS, () -> c().armorWarnSoundType, v -> {
            c().armorWarnSoundType = v;
            dev.pvputils.warn.TotemWarning.playSound(v, c().armorWarnVolume);
        }));
        warn.add(new Setting.Slider("Lautstärke", "Lautstärke vom Warnton", 0, 100, () -> c().armorWarnVolume, v -> c().armorWarnVolume = v, v -> v + " %"));
        warn.add(new Setting.Slider("Ton wiederholen", "Alle X Sekunden, solange es so bleibt", 0, 10, () -> c().armorWarnRepeat, v -> c().armorWarnRepeat = v,
                v -> v == 0 ? "nur 1x" : v + " s"));
        tabs.add(warn);


        // ---------------- InvSee
        List<Setting> inv = new ArrayList<>();
        inv.add(new Setting.Toggle("Übersicht", "Bei /invsee anzeigen", () -> c().invseeSummary, v -> c().invseeSummary = v));
        inv.add(new Setting.Button("Gezählte Items", "Welche Items gezählt werden", "Items wählen…", true,
                () -> client.setScreen(new InvseeItemsScreen(this))));
        inv.add(new Setting.Toggle("Item-Namen", "Namen neben dem Icon", () -> c().invseeItemNames, v -> c().invseeItemNames = v));
        inv.add(new Setting.Toggle("Raketen zusammen", "Alle Raketen zählen, egal welche Flugdauer", () -> c().invseeMergeRockets, v -> c().invseeMergeRockets = v));
        inv.add(new Setting.Cycle("Stacks", "z.B. 110 Raketen = „×110 · 64 + 46“", dev.pvputils.invsee.InvseeOverlay.STACK_MODES, () -> c().invseeStackMode, v -> c().invseeStackMode = v));
        inv.add(new Setting.Cycle("Anzeige", "Eine Liste oder jedes Item einzeln", new String[]{"Liste", "Einzeln"},
                () -> c().invseeSeparate ? 1 : 0, v -> c().invseeSeparate = v == 1));
        inv.add(new Setting.Slider("Hintergrund", "Deckkraft vom Hintergrund", 0, 100, () -> c().invseeBackground, v -> c().invseeBackground = v, v -> v + " %"));
        inv.add(new Setting.Toggle("Items mit 0 ausblenden", "Nicht vorhandene verstecken", () -> c().invseeHideZero, v -> c().invseeHideZero = v));
        inv.add(new Setting.Toggle("Blast-Rüstung zeigen", "Teile mit Explosionsschutz zählen", () -> c().invseeShowBlast, v -> c().invseeShowBlast = v));
        inv.add(new Setting.Toggle("Bei jeder Kiste", "Auch ohne /invsee anzeigen", () -> c().invseeEveryChest, v -> c().invseeEveryChest = v));
        inv.add(new Setting.TextInput("InvSee-Befehle", "Mit Komma getrennt", "invsee", () -> c().invseeCommands, v -> c().invseeCommands = v));
        inv.add(new Setting.Button("Positionen", "Übersicht zurück an den Standardplatz", "Zurücksetzen", false, InvseeOverlay::resetPositions));
        tabs.add(inv);

        // ---------------- Item Lock
        List<Setting> lock = new ArrayList<>();
        lock.add(new Setting.Toggle("Modul aktiv", "Gesperrte Items können nicht gedroppt werden", () -> c().lockEnabled, v -> c().lockEnabled = v));
        lock.add(new Setting.Button("Gesperrte Items", "Liste bearbeiten (Typ, z.B. alle Elytren)", "Items wählen…", true,
                () -> client.setScreen(new InvseeItemsScreen(this, true))));
        lock.add(new Setting.Button("Item in der Hand", "Sperren/entsperren (auch mit Taste K)", "Umschalten", false, () -> {
            if (client.player == null) return;
            ItemStack s = client.player.getMainHandStack();
            dev.pvputils.lock.ItemLock.toggle(s.isEmpty() ? client.player.getOffHandStack() : s);
        }));
        lock.add(new Setting.Toggle("Schloss-Symbol", "Kleines Schloss auf gesperrten Items", () -> c().lockShowIcon, v -> c().lockShowIcon = v));
        lock.add(new Setting.Cycle("Schloss-Form", "Welches Schloss angezeigt wird", dev.pvputils.lock.ItemLock.STYLES, () -> c().lockStyle, v -> c().lockStyle = v));
        lock.add(new Setting.Cycle("Schloss-Material", "Gold, Silber, Diamant, Netherite …", dev.pvputils.lock.ItemLock.MATERIALS, () -> c().lockMaterial, v -> c().lockMaterial = v));
        lock.add(new Setting.Cycle("Schloss-Position", "In welcher Ecke vom Item", dev.pvputils.lock.ItemLock.CORNERS, () -> c().lockCorner, v -> c().lockCorner = v));
        lock.add(new Setting.Toggle("Meldung", "Hinweis, wenn ein Drop verhindert wurde", () -> c().lockMessage, v -> c().lockMessage = v));
        lock.add(new Setting.Button("Sperr-Taste", "Standard: K – im Inventar über ein Item halten", "Steuerung…", false,
                () -> client.setScreen(new KeybindsScreen(this, client.options))));
        lock.add(new Setting.Button("Alle entsperren", "Liste komplett leeren", "Leeren", false, () -> { c().lockedItems.clear(); ModConfig.save(); }));
        tabs.add(lock);

        // ---------------- Effekte (Unterseiten: Pop-Effekte | Neon-Ringe | Hand | Boden-Items)
        String[] modes = dev.pvputils.fx.PopEvents.MODES, who = dev.pvputils.fx.PopEvents.WHO;
        List<Setting> fx = new ArrayList<>();
        fx.add(new Setting.Header("Pop & Kill"));
        fx.add(new Setting.Toggle("Pop-Effekt", "Wenn jemand ein Totem poppt", () -> c().popFxPop, v -> { c().popFxPop = v; if (v) c().popFxEnabled = true; }));
        fx.add(new Setting.Toggle("Kill-Effekt", "Wenn jemand stirbt", () -> c().popFxKill, v -> { c().popFxKill = v; if (v) c().popFxEnabled = true; }));
        fx.add(new Setting.Toggle("Gegner spielt mit", "Seine Figur wird im Kill-Effekt zerschnitten, eingefroren …", () -> c().popFxPerson, v -> c().popFxPerson = v));
        fx.add(new Setting.Button("Effekt beim Pop", dev.pvputils.fx.FxLibrary.all().size() + " Effekte in der Live-Galerie", dev.pvputils.fx.PopEffects.name(c().popFxStyle), true, () -> client.setScreen(new FxGalleryScreen(this, false))));
        fx.add(new Setting.Button("Effekt beim Kill", "Etwas größer als beim Pop", dev.pvputils.fx.PopEffects.name(dev.pvputils.fx.PopEffects.styleFor(true)), true, () -> client.setScreen(new FxGalleryScreen(this, true))));
        fx.add(new Setting.Toggle("Eigener Kill-Effekt", "Aus = Kills sehen aus wie Pops", () -> c().popFxKillOwn, v -> { c().popFxKillOwn = v; clearAndInit(); }));
        fx.add(new Setting.Button("Pop testen", "Zeigt den Pop-Effekt vor dir", "Abspielen", false, () -> { client.setScreen(null); dev.pvputils.fx.PopEffects.preview(false); }));
        fx.add(new Setting.Button("Kill testen", "Zeigt den Kill-Effekt vor dir", "Abspielen", false, () -> { client.setScreen(null); dev.pvputils.fx.PopEffects.preview(true); }));
        fx.add(new Setting.Cycle("Welche Pops", "Alle oder nur Pops durch eine Mace", dev.pvputils.fx.PopEffects.POP_KINDS, () -> c().popFxPopKind, v -> c().popFxPopKind = v));
        fx.add(new Setting.Cycle("Pops bei wem", "Gegner, alle, nur du oder Pops, die du machst", who, () -> c().popFxWho, v -> c().popFxWho = v));
        fx.add(new Setting.Cycle("Kills bei wem", "Gegner, alle, nur du oder nur Kills, die du machst", dev.pvputils.fx.PopEvents.KILL_WHO, () -> c().popFxKillWho, v -> c().popFxKillWho = v));
        fx.add(new Setting.Cycle("Farben", "Original, eigene oder Regenbogen", dev.pvputils.fx.PopEffects.COLORS, () -> c().popFxColorMode, v -> c().popFxColorMode = v));
        fx.add(new Setting.ColorPick("Farbe 1", "Hauptfarbe bei „Eigene“", () -> c().popFxColor1, v -> { c().popFxColor1 = v & 0xFFFFFF; c().popFxColorMode = 1; }));
        fx.add(new Setting.ColorPick("Farbe 2", "Zweite Farbe bei „Eigene“", () -> c().popFxColor2, v -> { c().popFxColor2 = v & 0xFFFFFF; c().popFxColorMode = 1; }));
        fx.add(new Setting.Slider("Größe bei Pops", "Große Effekte werden bei Pops automatisch kleiner", 40, 250, () -> c().popFxSize, v -> c().popFxSize = v, v -> v + " %"));
        fx.add(new Setting.Slider("Größe bei Kills", "Wie groß die Kill-Effekte sind", 40, 250, () -> c().popFxKillSize, v -> c().popFxKillSize = v, v -> v + " %"));
        fx.add(new Setting.Slider("Tempo", "Wie schnell sie ablaufen", 40, 250, () -> c().popFxSpeed, v -> c().popFxSpeed = v, v -> v + " %"));
        fx.add(new Setting.Slider("Menge", "Wie viele Teilchen", 25, 300, () -> c().popFxAmount, v -> c().popFxAmount = v, v -> v + " %"));
        fx.add(new Setting.Slider("Deckkraft", "Wie kräftig sie leuchten", 20, 100, () -> c().popFxOpacity, v -> c().popFxOpacity = v, v -> v + " %"));
        fx.add(new Setting.Slider("Höhe", "Wo der Effekt erscheint", -10, 30, () -> c().popFxHeight, v -> c().popFxHeight = v, v -> String.format("%.1f", v / 10f)));
        fx.add(new Setting.Toggle("Totem-Partikel aus", "Die grün-gelben Partikel von Minecraft weglassen", () -> c().popFxHideVanilla, v -> c().popFxHideVanilla = v));
        fx.add(new Setting.Toggle("Ton", "Passender Ton zum Effekt", () -> c().popFxSound, v -> c().popFxSound = v));
        fx.add(new Setting.Slider("Lautstärke", "Lautstärke vom Effekt-Ton", 0, 100, () -> c().popFxVolume, v -> c().popFxVolume = v, v -> v + " %"));

        fx.add(new Setting.Header("Andere Spieler"));
        fx.add(new Setting.Toggle("Mein Outfit teilen", "Andere mit der Mod sehen deine Cosmetics und deinen Kill-Effekt", () -> c().syncShare, v -> c().syncShare = v));
        fx.add(new Setting.Toggle("Cosmetics von anderen", "Zeigt, was andere mit der Mod tragen", () -> c().syncShow, v -> c().syncShow = v));
        fx.add(new Setting.Toggle("Begleiter & Auren", "Auch bei anderen zeigen. Aus = mehr FPS und Übersicht", () -> c().syncExtras, v -> c().syncExtras = v));
        fx.add(new Setting.Toggle("Eigene Umhänge von anderen", "Zeigt Bilder, die andere im Cape-Manager hochgeladen haben", () -> c().syncCapes, v -> c().syncCapes = v));
        fx.add(new Setting.Toggle("Kill-Effekt von anderen", "Tötet jemand mit der Mod, siehst du seinen Effekt statt deinem", () -> c().syncKills, v -> c().syncKills = v));
        fx.add(new Setting.Toggle("Emotes von anderen", "Zeigt, wenn andere mit der Mod tanzen", () -> c().syncEmotes, v -> c().syncEmotes = v));
        fx.add(new Setting.Slider("Sichtweite", "So nah müssen andere sein", 8, 128, () -> c().syncRange, v -> c().syncRange = v, v -> v + " m"));
        fx.add(new Setting.Button("Verbindung", dev.pvputils.sync.Sync.status, "Neu anzeigen", false, this::clearAndInit));

        fx.add(new Setting.Header("Neon-Ringe"));
        fx.add(new Setting.Toggle("Neon-Ringe", "Leuchtende Kreise breiten sich um den Spieler aus", () -> c().ringEnabled, v -> c().ringEnabled = v));
        fx.add(new Setting.Button("Ring testen", "Zeigt die Ringe vor dir", "Abspielen", true, dev.pvputils.fx.NeonRings::preview));
        fx.add(new Setting.Cycle("Wann", "Nur Mace-Pops, jeder Pop, Tod …", modes, () -> c().ringMode, v -> c().ringMode = v));
        fx.add(new Setting.Cycle("Bei wem", "Gegner, alle, nur du oder Pops, die du machst", who, () -> c().ringWho, v -> c().ringWho = v));
        fx.add(new Setting.ColorPick("Farbe", "Farbe der Ringe", () -> c().ringColor, v -> c().ringColor = v & 0xFFFFFF));
        fx.add(new Setting.Toggle("Farbverlauf", "Von Farbe 1 zu Farbe 2 rund um den Ring", () -> c().ringGradient, v -> c().ringGradient = v));
        fx.add(new Setting.ColorPick("Farbe 2", "Zweite Farbe für den Verlauf", () -> c().ringColor2, v -> c().ringColor2 = v & 0xFFFFFF));
        fx.add(new Setting.Toggle("Regenbogen", "Ringe in allen Farben", () -> c().ringRainbow, v -> c().ringRainbow = v));
        fx.add(new Setting.Cycle("Muster", "Durchgehend, gestrichelt, gepunktet, doppelt", dev.pvputils.fx.NeonRings.PATTERNS, () -> c().ringPattern, v -> c().ringPattern = v));
        fx.add(new Setting.Slider("Drehen", "Muster und Farben drehen sich", -30, 30, () -> c().ringSpin, v -> c().ringSpin = v, v -> String.format("%.1f/s", v / 10f)));
        fx.add(new Setting.Toggle("Leuchten", "Weicher Schein um die Ringe", () -> c().ringGlow, v -> c().ringGlow = v));
        fx.add(new Setting.Slider("Schein-Größe", "Wie weit der Schein reicht", 0, 80, () -> c().ringGlowSize, v -> c().ringGlowSize = v, v -> String.format("%.2f", v / 100f)));
        fx.add(new Setting.Slider("Dicke", "Dicke vom Ring", 2, 40, () -> c().ringThickness, v -> c().ringThickness = v, v -> String.format("%.2f", v / 100f)));
        fx.add(new Setting.Slider("Deckkraft", "Wie kräftig die Ringe sind", 10, 100, () -> c().ringOpacity, v -> c().ringOpacity = v, v -> v + " %"));
        fx.add(new Setting.Toggle("Ausblenden", "Ringe werden beim Wachsen durchsichtiger", () -> c().ringFade, v -> c().ringFade = v));
        fx.add(new Setting.Slider("Kreise", "Wie viele Ringe nacheinander", 1, 5, () -> c().ringCount, v -> c().ringCount = v, String::valueOf));
        fx.add(new Setting.Slider("Abstand", "Zeit zwischen den Ringen", 0, 200, () -> c().ringSpacing, v -> c().ringSpacing = v, v -> String.format("%.2f s", v / 100f)));
        fx.add(new Setting.Slider("Tempo", "Wie schnell die Ringe wachsen", 5, 50, () -> c().ringSpeed, v -> c().ringSpeed = v, v -> String.format("%.1fx", v / 10f)));
        fx.add(new Setting.Slider("Dauer", "Wie lange ein Ring sichtbar ist", 5, 60, () -> c().ringDuration, v -> c().ringDuration = v, v -> String.format("%.1f s", v / 10f)));
        fx.add(new Setting.Slider("Startgröße", "Radius am Anfang", 0, 30, () -> c().ringStart, v -> c().ringStart = v, v -> String.format("%.1f", v / 10f)));
        fx.add(new Setting.Slider("Endgröße", "Radius am Ende", 5, 80, () -> c().ringMax, v -> c().ringMax = v, v -> String.format("%.1f", v / 10f)));
        fx.add(new Setting.Slider("Höhe", "Höhe über dem Boden", -20, 40, () -> c().ringHeight, v -> c().ringHeight = v, v -> String.format("%.1f", v / 10f)));
        fx.add(new Setting.Slider("Höhen-Abstand", "Jeder weitere Ring etwas höher", 0, 20, () -> c().ringGap, v -> c().ringGap = v, v -> String.format("%.1f", v / 10f)));
        fx.add(new Setting.Slider("Steigen", "Ringe steigen nach oben (pro Sekunde)", 0, 30, () -> c().ringRise, v -> c().ringRise = v, v -> String.format("%.1f/s", v / 10f)));

        fx.add(new Setting.Header("Perlen-Spur"));
        fx.add(new Setting.Toggle("Perlen-Spur", "Leuchtende Linie hinter geworfenen Enderperlen", () -> c().pearlTrail, v -> c().pearlTrail = v));
        fx.add(new Setting.Cycle("Bei wem", "Alle Perlen, nur von Gegnern oder nur deine", dev.pvputils.fx.PearlTrails.WHO, () -> c().pearlTrailWho, v -> c().pearlTrailWho = v));
        fx.add(new Setting.Cycle("Stil", "Band, Punkte, Doppel-Linie oder Funken", dev.pvputils.fx.PearlTrails.STYLES, () -> c().pearlTrailStyle, v -> c().pearlTrailStyle = v));
        fx.add(new Setting.ColorPick("Farbe", "Farbe der Spur (an der Perle)", () -> c().pearlTrailColor, v -> c().pearlTrailColor = v & 0xFFFFFF));
        fx.add(new Setting.Toggle("Farbverlauf", "Zum Ende hin in Farbe 2 übergehen", () -> c().pearlTrailGradient, v -> c().pearlTrailGradient = v));
        fx.add(new Setting.ColorPick("Farbe 2", "Farbe am Ende der Spur", () -> c().pearlTrailColor2, v -> c().pearlTrailColor2 = v & 0xFFFFFF));
        fx.add(new Setting.Toggle("Regenbogen", "Spur in allen Farben", () -> c().pearlTrailRainbow, v -> c().pearlTrailRainbow = v));
        fx.add(new Setting.Slider("Länge", "Wie lange die Spur zu sehen ist (max. 1 s)", 1, 10, () -> c().pearlTrailLength, v -> c().pearlTrailLength = v, v -> String.format("%.1f s", v / 10f)));
        fx.add(new Setting.Slider("Breite", "Wie dick die Spur ist", 2, 40, () -> c().pearlTrailWidth, v -> c().pearlTrailWidth = v, v -> String.format("%.2f", v / 100f)));
        fx.add(new Setting.Slider("Deckkraft", "Wie kräftig die Spur ist", 10, 100, () -> c().pearlTrailOpacity, v -> c().pearlTrailOpacity = v, v -> v + " %"));
        fx.add(new Setting.Toggle("Spitz zulaufen", "Spur wird zum Ende hin dünner", () -> c().pearlTrailTaper, v -> c().pearlTrailTaper = v));
        fx.add(new Setting.Toggle("Ausblenden", "Spur wird zum Ende hin durchsichtiger", () -> c().pearlTrailFade, v -> c().pearlTrailFade = v));
        fx.add(new Setting.Toggle("Leuchten", "Weicher Schein um die Spur", () -> c().pearlTrailGlow, v -> c().pearlTrailGlow = v));
        fx.add(new Setting.Slider("Schein-Größe", "Wie breit der Schein ist", 10, 80, () -> c().pearlTrailGlowSize, v -> c().pearlTrailGlowSize = v, v -> String.format("%.1fx", v / 10f)));
        fx.add(new Setting.Toggle("Landepunkt", "Kurzer Ring, wo die Perle landet", () -> c().pearlTrailLand, v -> c().pearlTrailLand = v));

        fx.add(new Setting.Header("Hand-Items"));
        fx.add(new Setting.Button("Emotes", "57 Tänze, Gesten und Akrobatik, Taste " + dev.pvputils.PvpUtilsClient.emoteKey.getBoundKeyLocalizedText().getString() + " öffnet das Rad", "Öffnen", true, () -> client.setScreen(new EmoteScreen(this))));
        fx.add(new Setting.Toggle("Kamera beim Emote", "Zeigt dich von vorne, danach wieder Ego-Sicht", () -> c().emoteCam, v -> c().emoteCam = v));
        fx.add(new Setting.Button("Cosmetics", "Hüte, Flügel, Haustiere, Waffen-Skins, Kumpel als Totem …", "Öffnen", true, () -> client.setScreen(new CosmeticsScreen(this))));
        fx.add(new Setting.Slider("Haupthand-Größe", "Item in der rechten/Haupthand", 30, 200, () -> c().handMainScale, v -> c().handMainScale = v, v -> v + " %"));
        fx.add(new Setting.Slider("Offhand-Größe", "Item in der Offhand (z.B. Totem)", 30, 200, () -> c().handOffScale, v -> c().handOffScale = v, v -> v + " %"));
        fx.add(new Setting.Slider("Seitlich", "Nach außen / innen schieben", -100, 100, () -> c().handX, v -> c().handX = v, v -> String.valueOf(v)));
        fx.add(new Setting.Slider("Höhe", "Nach oben / unten schieben", -100, 100, () -> c().handY, v -> c().handY = v, v -> String.valueOf(v)));
        fx.add(new Setting.Slider("Abstand", "Näher / weiter weg", -100, 100, () -> c().handZ, v -> c().handZ = v, v -> String.valueOf(v)));

        fx.add(new Setting.Header("Boden-Items"));
        fx.add(new Setting.Button("Items wählen", "Welche Items eine eigene Größe bekommen", "Items wählen…", true,
                () -> client.setScreen(new InvseeItemsScreen(this, 2))));
        fx.add(new Setting.Toggle("2D-Items", "Flach und zu dir gedreht, ein Stück pro Stapel – mehr FPS", () -> c().droppedFlat, v -> c().droppedFlat = v));
        fx.add(new Setting.Slider("Alle anderen Items", "Größe für Items, die nicht in der Liste sind", 25, 400, () -> c().droppedScale, v -> c().droppedScale = v, v -> v + " %"));
        for (String key : new ArrayList<>(c().droppedItems)) {
            String nm = dev.pvputils.util.ItemKeys.name(dev.pvputils.util.ItemKeys.stackFor(key)).getString();
            fx.add(new Setting.Slider(nm, "Größe auf dem Boden", 25, 400, () -> c().droppedSizes.getOrDefault(key, 150), v -> c().droppedSizes.put(key, v), v -> v + " %"));
        }
        tabs.add(fx);

        // ---------------- HUD
        List<Setting> hud = new ArrayList<>();
        hud.add(new Setting.Toggle("Bei Tab ausblenden", "Alle Anzeigen weg, solange du Tab (Spielerliste) hältst", () -> c().hideOnTab, v -> c().hideOnTab = v));
        hud.add(new Setting.Button("HUD-Editor", "Listen verschieben und größer/kleiner machen", "Öffnen", true, () -> client.setScreen(new HudEditorScreen(this))));
        hud.add(new Setting.Slider("Größe Pop-Liste", "Auch im HUD-Editor mit dem Mausrad", 50, 250, () -> c().totemHudScale, v -> c().totemHudScale = v / 5 * 5, v -> v + " %"));
        hud.add(new Setting.Toggle("Textschatten", "Schatten hinter dem HUD-Text", () -> c().hudTextShadow, v -> c().hudTextShadow = v));
        hud.add(new Setting.Slider("HUD-Hintergrund", "Deckkraft der HUD-Boxen", 0, 100, () -> c().hudBackground, v -> c().hudBackground = v, v -> v + " %"));
        hud.add(new Setting.Colors("Akzentfarbe", "Farbe für Menü und Titel", ACCENTS, () -> c().accentColor, v -> c().accentColor = v));
        tabs.add(hud);

        // ---------------- Allgemein
        List<Setting> gen = new ArrayList<>();
        if (dev.pvputils.update.Updater.ENABLED) {
            gen.add(new Setting.Header("Updates"));
            gen.add(new Setting.Toggle("Nach Updates suchen", "Beim Start auf GitHub nachschauen", () -> c().updateCheck, v -> c().updateCheck = v));
            gen.add(new Setting.Toggle("Automatisch installieren", "Neue Version laden, aktiv nach Neustart", () -> c().updateAuto, v -> c().updateAuto = v));
            gen.add(new Setting.Toggle("Bei jedem Neustart updaten", "Lädt beim Schließen, nächster Start = neueste Version", () -> c().updateOnRestart, v -> c().updateOnRestart = v));
            gen.add(new Setting.Button("Jetzt prüfen", "Sofort nach einer neuen Version suchen", "Prüfen", true, () -> dev.pvputils.update.Updater.check(true)));
        }
        gen.add(new Setting.Header("Runden-Reset"));
        gen.add(new Setting.Toggle("Runden-Reset", "Zähler leeren, wenn ein neues Duel anfängt", () -> c().roundReset, v -> c().roundReset = v));
        gen.add(new Setting.Toggle("Bei Weltwechsel", "Neue Arena / anderer Server-Teil", () -> c().roundOnWorld, v -> c().roundOnWorld = v));
        gen.add(new Setting.Toggle("Bei Teleport", "Wenn du weit weg teleportiert wirst", () -> c().roundOnTeleport, v -> c().roundOnTeleport = v));
        gen.add(new Setting.Slider("Teleport ab", "Mindest-Entfernung (Perlen zählen nicht)", 20, 500, () -> c().roundTeleportDist, v -> c().roundTeleportDist = v / 10 * 10, v -> v + " m"));
        gen.add(new Setting.Toggle("Bei eigenem Tod", "Auch wenn du stirbst", () -> c().roundOnDeath, v -> c().roundOnDeath = v));
        gen.add(new Setting.TextInput("Chat-Wörter", "z.B. Duel started, Runde – mit Komma", "keine", () -> c().roundWords, v -> c().roundWords = v));
        gen.add(new Setting.Toggle("Pops leeren", "Totem-Pop-Zähler zurücksetzen", () -> c().roundPops, v -> c().roundPops = v));
        gen.add(new Setting.Toggle("Meldung", "Kurzer Hinweis über der Hotbar", () -> c().roundMessage, v -> c().roundMessage = v));
        gen.add(new Setting.Button("Jetzt zurücksetzen", "Auch per Taste (unter Steuerung)", "Leeren", false, () -> dev.pvputils.round.RoundReset.reset("Menü")));

        gen.add(new Setting.Header("Teilen"));
        gen.add(new Setting.Button("Code kopieren", "Alle Einstellungen in die Zwischenablage", "Kopieren", true, dev.pvputils.share.ShareCode::copyToClipboard));
        gen.add(new Setting.Button("Code einfügen", "Code von einem Freund übernehmen", "Einfügen", false, dev.pvputils.share.ShareCode::pasteFromClipboard));
        gen.add(new Setting.Button("Rückgängig", "Einstellungen vor dem Einfügen zurückholen", "Zurück", false, dev.pvputils.share.ShareCode::undo));

        gen.add(new Setting.Header("Menü"));
        gen.add(new Setting.Toggle("Glatte Schrift", "Normale Schrift statt Minecraft-Pixelschrift", () -> c().smoothFont, v -> c().smoothFont = v));
        gen.add(new Setting.Cycle("Menü-Stil", "Klassisch, Milchglas hell oder dunkel", new String[]{"Klassisch", "Milchglas hell", "Milchglas dunkel"}, () -> c().menuStyle, v -> c().menuStyle = v));
        gen.add(new Setting.Wheel("Farbe dunkles Milchglas", "Farbe fürs ganze Menü bei „Milchglas dunkel“", () -> c().darkGlassColor, (x, y) -> openWheel(x, y, () -> c().darkGlassColor, v -> c().darkGlassColor = v & 0xFFFFFF)));
        gen.add(new Setting.Button("GUI-Editor", "Menü verkleinern, vergrößern und verschieben", "Bearbeiten…", true, () -> editMode = true));
        gen.add(new Setting.Slider("Menü-Größe", "Wie groß das ganze Menü ist", 50, 150, () -> c().menuScale, v -> c().menuScale = v, v -> v + " %"));
        gen.add(new Setting.Toggle("Zoom-Animation", "Menü zoomt beim Öffnen auf und beim Schließen zu", () -> c().menuAnimation, v -> c().menuAnimation = v));

        gen.add(new Setting.Header("Farben"));
        String[] names = {"Blast", "Totem Pops", "Warnungen", "Gegner", "InvSee", "Item Lock", "HUD", "Allgemein"};
        for (int i = 0; i < 8; i++) {
            if (i == 3) continue; // früher "Gegner"
            final int idx = i;
            gen.add(new Setting.ColorPick("Farbe " + names[i], "Menü-Farbe für " + names[i], () -> c().moduleColors.get(idx), v -> c().moduleColors.set(idx, v)));
        }
        gen.add(new Setting.Colors("Fenster-Farbe", "Grundfarbe vom Menü-Fenster",
                new int[]{0x0E1016, 0x000000, 0x101828, 0x1A1030, 0x0F1F17, 0x24120F, 0x1F1F23}, () -> c().menuTint, v -> c().menuTint = v & 0xFFFFFF));
        gen.add(new Setting.Slider("Fenster-Deckkraft", "Wie durchsichtig das Menü ist", 30, 100, () -> c().menuOpacity, v -> c().menuOpacity = v, v -> v + " %"));
        gen.add(new Setting.Slider("Spiel abdunkeln", "Wie dunkel das Spiel dahinter wird", 0, 90, () -> c().menuDim, v -> c().menuDim = v, v -> v + " %"));
        gen.add(new Setting.Colors("Textfarbe", "Farbe der Schrift im Menü",
                new int[]{0xF4F4F5, 0xFFFFFF, 0xE5E7EB, 0xFDE68A, 0xBFDBFE, 0xD9F99D}, () -> c().menuTextColor, v -> c().menuTextColor = v & 0xFFFFFF));
        gen.add(new Setting.Button("Farben zurücksetzen", "Alle Menü-Farben auf Standard", "Zurücksetzen", false, () -> {
            c().moduleColors = new java.util.ArrayList<>(ModConfig.DEFAULT_MODULE_COLORS);
            c().accentColor = 0xFF000000 | ModConfig.LILA; c().darkGlassColor = ModConfig.LILA;
            c().menuTint = ModConfig.DEFAULT_MENU_TINT; c().menuOpacity = ModConfig.DEFAULT_MENU_OPACITY;
            c().menuDim = ModConfig.DEFAULT_MENU_DIM; c().menuTextColor = ModConfig.DEFAULT_MENU_TEXT;
            ModConfig.save();
        }));
        gen.add(new Setting.Button("Bunte Modul-Farben", "Jedes Modul bekommt eine eigene Farbe", "Bunt", false, () -> {
            c().moduleColors = new java.util.ArrayList<>(ModConfig.COLORFUL_MODULE_COLORS);
            ModConfig.save();
        }));

        gen.add(new Setting.Header("Sonstiges"));
        if (dev.pvputils.sync.Team.on()) gen.add(new Setting.Button("Team-Modus", "Zeigt die Team-Einstellungen bei Totem-Pops", "Ausschalten", false, () -> { dev.pvputils.sync.Team.off(); clearAndInit(); }));
        gen.add(new Setting.Button("Menü-Taste", "Standard: Rechte Shift-Taste", "Steuerung…", false,
                () -> client.setScreen(new KeybindsScreen(this, client.options))));
        gen.add(new Setting.Button("Konfig neu laden", "config/pvputils.json neu einlesen", "Laden", false, ModConfig::load));
        gen.add(new Setting.Button("Alles zurücksetzen", "Alle Module auf Standard", "Zurücksetzen", false, () -> {
            if (!confirmReset) { confirmReset = true; return; }
            confirmReset = false;
            ModConfig.reset();
        }));
        tabs.add(gen);

        // ---------------- Auto-Text
        List<Setting> txt = new ArrayList<>(); c().fillKeyTexts();
        for (int i = 0; i < ModConfig.KEY_TEXTS; i++) txt.add(new Setting.KeyText(i + 1, c().autoTexts.get(i)));
        txt.add(new Setting.Cycle("Beim Drücken", "Sofort senden oder erst im Chat ansehen", new String[]{"Senden", "Chat öffnen"}, () -> c().autoTextMode, v -> c().autoTextMode = v));
        tabs.add(txt);
        List<Setting> play = new ArrayList<>(), hit = new ArrayList<>(), dura = new ArrayList<>();
        PlayPages.gameplay(play, () -> peek = System.currentTimeMillis() + 5000, this::build); PlayPages.hitbox(hit, COLORS); PlayPages.dura(dura);
        tabs.add(play); tabs.add(hit); tabs.add(dura);
        // ---------------- Wegpunkte
        List<Setting> way = new ArrayList<>();
        way.add(new Setting.Button("Wegpunkte bearbeiten", "Liste, Form, Farbe, Größe, Text und mehr", "Öffnen", true, () -> client.setScreen(new WaypointScreen(this, null))));
        way.add(new Setting.Button("Hier setzen", "Neuer Wegpunkt da, wo du stehst", "Setzen", false, () -> { var p = dev.pvputils.play.Waypoints.addHere(); if (p != null) client.setScreen(new WaypointScreen(this, p)); }));
        way.add(new Setting.Button("Blickpunkt setzen", "Genau auf die Stelle, die du anschaust", "Setzen", false, () -> { var p = dev.pvputils.play.Waypoints.addLook(); if (p != null) client.setScreen(new WaypointScreen(this, p)); }));
        way.add(new Setting.Toggle("Text nur beim Hinschauen", "Name und Entfernung nur in der Bildmitte", () -> c().wayLook, v -> c().wayLook = v));
        way.add(new Setting.Button("Tasten ändern", "Setzen (Schleichen = Blickpunkt) und an/aus", "Steuerung…", false, () -> client.setScreen(new net.minecraft.client.gui.screen.option.KeybindsScreen(this, client.options))));
        tabs.add(way);

        // Hauptschalter im Kopf (statt einer Zeile "Modul aktiv")
        masterGet.clear(); masterSet.clear();
        master(() -> c().blastEnabled, v -> c().blastEnabled = v);
        master(() -> c().totemEnabled, v -> c().totemEnabled = v);
        master(() -> c().warnEnabled || c().armorWarnEnabled, v -> { c().warnEnabled = v; c().armorWarnEnabled = v; });
        master(() -> c().invseeSummary, v -> c().invseeSummary = v);
        master(() -> c().lockEnabled, v -> c().lockEnabled = v);
        master(() -> c().popFxEnabled, v -> c().popFxEnabled = v);
        master(null, null);
        master(null, null);
        master(() -> c().autoTextEnabled, v -> c().autoTextEnabled = v);
        master(() -> c().playEnabled, v -> c().playEnabled = v);
        master(() -> c().hitEnabled, v -> c().hitEnabled = v);
        master(() -> c().duraEnabled, v -> c().duraEnabled = v);
        master(() -> c().wayEnabled, v -> c().wayEnabled = v);
        for (List<Setting> l : tabs) l.removeIf(st -> st.label.equals("Modul aktiv"));
        tabs.get(4).removeIf(st -> st.label.equals("Übersicht"));
    }

    private void master(java.util.function.Supplier<Boolean> g, java.util.function.Consumer<Boolean> st) { masterGet.add(g); masterSet.add(st); }

    private boolean hasMaster(int i) { return masterGet.get(i) != null; }

    /** Setzt die Einstellungen des aktuellen Moduls auf Standard. */
    private void resetTab(int i) {
        ModConfig def = new ModConfig();
        for (java.lang.reflect.Field f : ModConfig.class.getFields()) {
            if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
            for (String pre : RESET_PREFIX[i]) {
                if (f.getName().startsWith(pre)) {
                    try {
                        Object v = f.get(def);
                        if (v instanceof List<?> l) v = new ArrayList<>(l);
                        else if (v instanceof java.util.Map<?, ?> m) v = new java.util.HashMap<>(m);
                        f.set(c(), v);
                    } catch (Exception ignored) {}
                    break;
                }
            }
        }
        ModConfig.save();
    }

    @Override
    protected void init() {
        layoutWindow();
        build(); // neu aufbauen, z.B. nach der Item-Auswahl für Boden-Items
    }

    // ---------- GUI-Editor: Menü verkleinern/vergrößern und verschieben
    /** Aktuelle Menü-Größe (1 = normal). Alles im Menü wird in "Menü-Koordinaten" gerechnet und dann skaliert. */
    private float ms = 1f;
    private int lastScale = -1, lastOffX, lastOffY;
    private boolean editMode;
    /** 0 nichts, 1 verschieben, 2 Ecke ziehen */
    private int editDrag;
    private double edStartX, edStartY, edCenterX, edCenterY;
    private int edStartScale, edStartOffX, edStartOffY;

    private void layoutWindow() { wheel = null;
        int baseW = Math.min(width - 16, 600), baseH = Math.min(height - 16, 340);
        ms = c().menuScale / 100f;
        ms = Ui.fontSnap(Math.min(ms, Math.min((width - 8f) / baseW, (height - 8f) / baseH))); // auf eine Größe, bei der die Schrift scharf ist
        lastScale = c().menuScale; lastOffX = c().menuOffX; lastOffY = c().menuOffY;
        ww = baseW;
        wh = baseH;
        float vw = width / ms, vh = height / ms;
        wx = Math.round((vw - ww) / 2f + c().menuOffX / ms);
        wy = Math.round((vh - wh) / 2f + c().menuOffY / ms);
        int m = Math.round(4 / ms);
        wx = Math.max(m, Math.min(Math.round(vw - ww) - m, wx));
        wy = Math.max(m, Math.min(Math.round(vh - wh) - m, wy));
        side = ww < 360 ? 30 : 118;
        navY = compact() ? 36 : 58;
        showPreview = ww >= 520;
        NAV_H = wh < 260 ? 16 : 18;
        Ui.fontScale = ms; iconScale = Ui.crisp(0.75f);
        int need = (int) Math.ceil(16 * iconScale) + 4;
        if (navY + (TABS.length + 1) * Math.max(NAV_H, need) > wh - 34) { iconScale = Ui.crispDown(0.75f); need = (int) Math.ceil(16 * iconScale) + 4; }
        NAV_H = Math.max(NAV_H, need);
        // bei wenig Höhe Zeilen und Icons kleiner, damit nichts hinter den Knöpfen unten verschwindet
        if (!compact() && wh < 260) navY = 54;
        navH = wh - (showPreview ? 20 : 32) - navY; int room = navH / (TABS.length + 1);
        if (room < NAV_H) { NAV_H = Math.max(14, room); while (16 * iconScale + 3 > NAV_H && iconScale > .45f) iconScale -= 1 / (Ui.guiScale() * ms); iconScale = Math.max(.3f, iconScale); }
        navMax = Math.max(0, (TABS.length + 1) * NAV_H - navH); navScroll = Math.max(0, Math.min(navMax, navScroll));
        int prevW = showPreview ? Math.max(120, Math.min(160, ww / 4)) : 0;
        prevX = wx + ww - prevW;
        listX = wx + side + 18;
        listY = baseListY = wy + 50;
        listW = prevX - listX - 18;
        listH = baseListH = wh - 50 - 10; Ui.fontScale = 1f;
    }

    /** Für den automatischen Test: GUI-Editor an/aus. */
    public void testEdit(boolean on) { editMode = on; }

    private Click scaled(Click c) { return new Click(c.x() / ms, c.y() / ms, c.buttonInfo()); }

    /** Werkzeugleiste oben im GUI-Editor: {x, y, Breite} für −, +, Zurücksetzen, Fertig. */
    private int[][] editButtons() {
        String[] l = {"−", "+", "Zurücksetzen", "Fertig"};
        int[] w = new int[4]; int total = 0;
        for (int i = 0; i < 4; i++) { w[i] = Math.max(18, textRenderer.getWidth(l[i]) + 14); total += w[i] + 4; }
        int label = textRenderer.getWidth("Menü-Größe: 150 %") + 12;
        int x = (width - (label + total)) / 2 + label, y = 8;
        int[][] out = new int[4][];
        for (int i = 0; i < 4; i++) { out[i] = new int[]{x, y, w[i]}; x += w[i] + 4; }
        return out;
    }

    private void renderEditor(DrawContext ctx, int mx, int my) {
        Ui.smoothActive = c().smoothFont;
        try {
            float rx = wx * ms, ry = wy * ms, rw = ww * ms, rh = wh * ms;
            int a = Ui.accent();
            ctx.fill(Math.round(rx) - 2, Math.round(ry) - 2, Math.round(rx + rw) + 2, Math.round(ry) - 1, a);
            ctx.fill(Math.round(rx) - 2, Math.round(ry + rh) + 1, Math.round(rx + rw) + 2, Math.round(ry + rh) + 2, a);
            ctx.fill(Math.round(rx) - 2, Math.round(ry) - 1, Math.round(rx) - 1, Math.round(ry + rh) + 1, a);
            ctx.fill(Math.round(rx + rw) + 1, Math.round(ry) - 1, Math.round(rx + rw) + 2, Math.round(ry + rh) + 1, a);
            float[][] cs = {{rx, ry}, {rx + rw, ry}, {rx, ry + rh}, {rx + rw, ry + rh}};
            for (float[] cc : cs) { Ui.roundHi(ctx, cc[0] - 5, cc[1] - 5, 10, 10, 5, a); Ui.roundHi(ctx, cc[0] - 3, cc[1] - 3, 6, 6, 3, 0xFFFFFFFF); }
            // Werkzeugleiste
            int[][] b = editButtons();
            int label = textRenderer.getWidth("Menü-Größe: 150 %") + 12;
            int bx0 = b[0][0] - label - 6, bx1 = b[3][0] + b[3][2] + 6;
            Ui.shadow(ctx, bx0, 4, bx1 - bx0, 26, 10, 6, 0x60);
            Ui.box(ctx, bx0, 4, bx1 - bx0, 26, 0xF0FFFFFF, 0x22000000, 10);
            int t = Ui.TEXT; Ui.TEXT = 0xFF1C1B22;
            ctx.drawText(textRenderer, "Menü-Größe: " + c().menuScale + " %", bx0 + 10, 13, 0xFF1C1B22, false);
            String[] l = {"−", "+", "Zurücksetzen", "Fertig"};
            boolean light = Ui.light; Ui.light = true;
            for (int i = 0; i < 4; i++) Ui.button(ctx, textRenderer, b[i][0], b[i][1], b[i][2], 18, l[i], Ui.in(mx, my, b[i][0], b[i][1], b[i][2], 18), i == 3);
            Ui.light = light; Ui.TEXT = t;
            String hint = "Menü ziehen = verschieben · Ecken ziehen oder Mausrad = Größe";
            int hw = textRenderer.getWidth(hint);
            Ui.roundHi(ctx, (width - hw) / 2f - 8, height - 22, hw + 16, 16, 8, 0xC0000000);
            ctx.drawText(textRenderer, hint, (width - hw) / 2, height - 18, 0xFFFFFFFF, false);
        } finally { Ui.smoothActive = false; }
    }

    private void setScale(int v) { c().menuScale = Math.max(50, Math.min(150, v)); layoutWindow(); }

    private boolean editorClick(double x, double y) {
        int[][] b = editButtons();
        if (Ui.in(x, y, b[0][0], b[0][1], b[0][2], 18)) { setScale(c().menuScale - 5); ModConfig.save(); return true; }
        if (Ui.in(x, y, b[1][0], b[1][1], b[1][2], 18)) { setScale(c().menuScale + 5); ModConfig.save(); return true; }
        if (Ui.in(x, y, b[2][0], b[2][1], b[2][2], 18)) { c().menuScale = 100; c().menuOffX = 0; c().menuOffY = 0; layoutWindow(); ModConfig.save(); return true; }
        if (Ui.in(x, y, b[3][0], b[3][1], b[3][2], 18)) { editMode = false; ModConfig.save(); return true; }
        float rx = wx * ms, ry = wy * ms, rw = ww * ms, rh = wh * ms;
        edStartX = x; edStartY = y; edStartScale = c().menuScale; edStartOffX = c().menuOffX; edStartOffY = c().menuOffY;
        edCenterX = rx + rw / 2; edCenterY = ry + rh / 2;
        float[][] cs = {{rx, ry}, {rx + rw, ry}, {rx, ry + rh}, {rx + rw, ry + rh}};
        for (float[] cc : cs) if (Math.abs(x - cc[0]) <= 7 && Math.abs(y - cc[1]) <= 7) { editDrag = 2; return true; }
        if (x >= rx && y >= ry && x < rx + rw && y < ry + rh) { editDrag = 1; return true; }
        return true;
    }

    private void editorDrag(double x, double y) {
        if (editDrag == 1) {
            c().menuOffX = edStartOffX + (int) Math.round(x - edStartX);
            c().menuOffY = edStartOffY + (int) Math.round(y - edStartY);
            layoutWindow();
        } else if (editDrag == 2) {
            double d0 = Math.max(10, Math.hypot(edStartX - edCenterX, edStartY - edCenterY));
            double d1 = Math.hypot(x - edCenterX, y - edCenterY);
            setScale((int) Math.round(edStartScale * d1 / d0));
        }
    }

    // ---------- Unterseiten: Module mit mehreren Bereichen bekommen oben Reiter
    private static final int[] SUB = new int[16];
    private int baseListY, baseListH;

    private List<String> groups(int t) {
        List<String> g = new ArrayList<>();
        for (Setting st : tabs.get(t)) if (st instanceof Setting.Header) g.add(st.label);
        return g;
    }

    private boolean subActive() { return search.isBlank() && groups(tab).size() >= 2; }

    private int subIndex() { return Math.max(0, Math.min(SUB[tab], groups(tab).size() - 1)); }

    /** Was in der Liste angezeigt wird: Suche, nur die gewählte Unterseite oder alles. */
    private List<Setting> visible() {
        if (!subActive()) return current();
        int want = subIndex(), g = -1;
        List<Setting> out = new ArrayList<>();
        for (Setting st : tabs.get(tab)) {
            if (st instanceof Setting.Header) { g++; continue; }
            if (g == -1 || g == want) out.add(st);
        }
        return out;
    }

    /** Position der Reiter: {x, y, Breite}, bei wenig Platz in mehreren Reihen. */
    private List<int[]> pills() {
        List<int[]> out = new ArrayList<>();
        int x0 = listX - 8, maxX = listX + listW + 8, x = x0, y = baseListY;
        for (String g : groups(tab)) {
            int w = textRenderer.getWidth(g) + 16;
            if (x + w > maxX && x > x0) { x = x0; y += 20; }
            out.add(new int[]{x, y, w});
            x += w + 4;
        }
        return out;
    }

    private int subBarH() {
        if (!subActive()) return 0;
        List<int[]> p = pills();
        return p.get(p.size() - 1)[1] - baseListY + 16 + 8;
    }

    /** Für den automatischen Test: Unterseite wählen. */
    public void testSelectSub(int i) { SUB[tab] = i; scroll = 0; }

    private List<Setting> current() {
        if (search.isBlank()) return tabs.get(tab);
        String q = search.toLowerCase(java.util.Locale.ROOT).trim();
        List<Setting> out = new ArrayList<>();
        for (List<Setting> l : tabs) for (Setting st : l) {
            if (st instanceof Setting.Header) continue;
            if (st.label.toLowerCase(java.util.Locale.ROOT).contains(q) || st.desc.toLowerCase(java.util.Locale.ROOT).contains(q)) out.add(st);
        }
        return out;
    }

    /** Für den automatischen Test. */
    public void testSelectTab(int i) { tab = i; lastTab = i; scroll = 0; search = ""; }

    /** Für den automatischen Test: Suchtext setzen. */
    public void testSearch(String q) { search = q; scroll = 0; }

    // ---------- Aufteilung: jede Gruppe (Überschrift) bekommt eine eigene Karte
    private record Row(Setting s, int y, int h) {}
    private record Card(int y, int h) {}
    private static final int HEAD_H = 14, HEAD_GAP = 10, CARD_PAD = 2;
    private final List<Row> lay = new ArrayList<>();
    private final List<Card> cards = new ArrayList<>();
    private int layH;

    private void layout() {
        lay.clear(); cards.clear();
        List<Setting> l = visible();
        int y = 0, start = -1;
        for (int i = 0; i < l.size(); i++) {
            Setting st = l.get(i);
            if (st instanceof Setting.Header) {
                if (start >= 0) { y += CARD_PAD; cards.add(new Card(start, y - start)); start = -1; }
                if (i > 0) y += HEAD_GAP;
                lay.add(new Row(st, y, HEAD_H)); y += HEAD_H;
            } else {
                if (start < 0) { start = y; y += CARD_PAD; }
                st.noLine = i == l.size() - 1 || l.get(i + 1) instanceof Setting.Header;
                lay.add(new Row(st, y, Setting.H)); y += Setting.H;
            }
        }
        if (start >= 0) { y += CARD_PAD; cards.add(new Card(start, y - start)); }
        layH = y;
    }

    private int contentHeight() { layout(); return layH; }

    /** Schein im Fenster, aber so klein, dass er die runden Fensterecken nie berührt. */
    private void glowIn(DrawContext ctx, float cx, float cy, float r, int rgb, int alpha) {
        float R = 13, best = r;
        float[][] pts = {{wx + R, wy}, {wx, wy + R}, {wx + ww - R, wy}, {wx + ww, wy + R},
                {wx + R, wy + wh}, {wx, wy + wh - R}, {wx + ww - R, wy + wh}, {wx + ww, wy + wh - R}};
        for (float[] p : pts) best = Math.min(best, (float) Math.hypot(p[0] - cx, p[1] - cy) - 1);
        if (best > 4) glow(ctx, cx, cy, best, rgb, alpha);
    }

    /** Weicher runder Farbschein (mehrere Kreise mit wenig Deckkraft übereinander). */
    private static void glow(DrawContext ctx, float cx, float cy, float r, int rgb, int alpha) {
        int steps = 14;
        for (int k = 0; k < steps; k++) {
            float rr = r * (1f - k / (float) steps);
            Ui.roundHi(ctx, cx - rr, cy - rr, 2 * rr, 2 * rr, rr, Ui.withAlpha(rgb, Math.max(1, Math.round(alpha / (float) steps))));
        }
    }

    /** Spiel bleibt sichtbar: nur leicht abdunkeln, keine Unschärfe (Glas-Stil). */
    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        if (client != null && client.world != null && System.currentTimeMillis() < peek) return;
        if (client != null && client.world != null) {
            if (style() > 0) { applyBlur(ctx); ctx.fill(0, 0, width, height, style() == 1 ? 0x1A000000 : 0x26000000); }
            else ctx.fill(0, 0, width, height, Ui.withAlpha(0, Math.round(c().menuDim * 2.55f)));
        }
        else super.renderBackground(ctx, mx, my, delta);
    }

    /** 0 = zu, 1 = ganz offen (Zoom beim Öffnen/Schließen). */
    private float openAmount() {
        if (!c().menuAnimation) return closing ? 0f : 1f;
        long now = System.currentTimeMillis();
        if (closing) return 1f - Math.min(1f, (now - closeMs) / 140f);
        return Math.min(1f, (now - openMs) / 180f);
    }

    private boolean animating() { return closing || openAmount() < 1f; }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        if (System.currentTimeMillis() < peek) { Ui.smoothActive = c().smoothFont; try { String h = "Noch " + (peek - System.currentTimeMillis() + 999) / 1000 + " s – Klick = zurück zum Menü"; int hw = textRenderer.getWidth(h) + 16; Ui.box(ctx, (width - hw) / 2, 8, hw, 18, 0xC0131418, 0x40FFFFFF, 8); ctx.drawText(textRenderer, h, (width - hw) / 2 + 8, 13, 0xFFFFFFFF, false); } finally { Ui.smoothActive = false; } return; }
        float t = openAmount();
        if (closing && t <= 0f) { client.setScreen(parent); return; }
        if (active == null && (c().menuScale != lastScale || c().menuOffX != lastOffX || c().menuOffY != lastOffY)) layoutWindow();
        super.render(ctx, mx, my, delta);
        int realMx = mx, realMy = my;
        mx = (int) Math.floor(mx / ms); my = (int) Math.floor(my / ms);
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().scale(ms, ms);
        Ui.fontScale = ms;
        float e = 1f - (1f - t) * (1f - t) * (1f - t); // schnell starten, weich enden
        float s = 0.7f + 0.3f * e;
        float cx = wx + ww / 2f, cy = wy + wh / 2f;
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(cx, cy);
        ctx.getMatrices().scale(s, s);
        ctx.getMatrices().translate(-cx, -cy);
        Ui.accentOverride = style() == 2 ? dg() : (search.isBlank() ? moduleColor(tab) : 0);
        Ui.smoothActive = c().smoothFont;
        Ui.TEXT = style() == 1 ? 0xFF1C1B22 : 0xFF000000 | c().menuTextColor;
        Ui.light = style() == 1;
        Ui.headOverride = style() > 0 ? headColor() : 0;
        Ui.MUTED = switch (style()) { case 1 -> 0xFF5F6070; case 2 -> 0xFFB9B4CC; default -> Ui.MUTED_DEFAULT; };
        Ui.OFF = style() == 1 ? 0xFFC9C9D2 : Ui.OFF_DEFAULT;
        boolean over = wheel != null && wheel.inside(mx, my);
        try { renderMenu(ctx, over ? -999 : mx, over ? -999 : my, delta); if (wheel != null) { ctx.createNewRootLayer(); wheel.render(ctx, textRenderer, mx, my, Ui.light ? 0xFFF8F7FC : 0xFF000000 | mix(0x17151E, dg(), style() == 2 ? .12f : 0)); } } finally {
            Ui.accentOverride = 0; Ui.smoothActive = false; Ui.TEXT = Ui.TEXT_DEFAULT;
            Ui.light = false; Ui.headOverride = 0; Ui.MUTED = Ui.MUTED_DEFAULT; Ui.OFF = Ui.OFF_DEFAULT;
            ctx.getMatrices().popMatrix();
            ctx.getMatrices().popMatrix();
            Ui.fontScale = 1f;
        }
        if (editMode) renderEditor(ctx, realMx, realMy);
    }

    private int style() { return Math.floorMod(c().menuStyle, 3); }
    /** Farbe vom dunklen Milchglas */
    private int dg() { return c().darkGlassColor & 0xFFFFFF; }
    private static int mix(int a, int b, float t) {
        int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }
    /** Farben je nach Menü-Stil. */
    private int panelBg() { return switch (style()) { case 1 -> 0x40FFFFFF; case 2 -> 0x1A000000; default -> 0x40000000; }; }
    private int sepLine() { return style() == 1 ? 0x14000000 : 0x18FFFFFF; }
    private int cardBg() { return switch (style()) { case 1 -> 0xC7FFFFFF; case 2 -> 0x12FFFFFF; default -> 0x0DFFFFFF; }; }
    private int cardBorder() { return switch (style()) { case 1 -> 0x0F000000; case 2 -> 0x1CFFFFFF; default -> 0x17FFFFFF; }; }
    private int headColor() { return switch (style()) { case 1 -> 0xFF7C3AED; case 2 -> 0xFF000000 | mix(dg(), 0xFFFFFF, 0.55f); default -> Ui.accent(); }; }
    private int navText(boolean sel, boolean hover) {
        if (style() == 1) return sel ? 0xFF1C1B22 : (hover ? 0xFF33333D : 0xFF5F6070);
        return sel ? 0xFFFFFFFF : (hover ? 0xFFD4D4D8 : 0xFFA1A4AD);
    }

    private void renderMenu(DrawContext ctx, int mx, int my, float delta) {
        Ui.shadow(ctx, wx, wy, ww, wh, 12, 10, style() == 1 ? 0x45 : 0x70);
        switch (style()) {
            case 1 -> Ui.box(ctx, wx, wy, ww, wh, 0xB8F6F5FA, 0x99FFFFFF, 12);
            case 2 -> {
                Ui.box(ctx, wx, wy, ww, wh, Ui.withAlpha(mix(0x14121A, dg(), 0.10f), 0x9A), Ui.withAlpha(mix(dg(), 0xFFFFFF, 0.3f), 0x44), 12);
                // weicher Lila- und Pink-Schein im Fenster
                ctx.enableScissor(wx + 1, wy + 1, wx + ww - 1, wy + wh - 1);
                glowIn(ctx, wx + ww * 0.22f, wy + wh * 0.28f, 170, dg(), 0x60);
                glowIn(ctx, wx + ww * 0.8f, wy + wh * 0.75f, 150, mix(dg(), 0xFFFFFF, 0.35f), 0x38);
                ctx.disableScissor();
            }
            default -> Ui.box(ctx, wx, wy, ww, wh, Ui.withAlpha(c().menuTint, Math.round(c().menuOpacity * 2.55f)), 0x26FFFFFF, 12);
        }

        // ---------- Seitenleiste
        Ui.roundHi(ctx, wx + 1, wy + 1, side - 1, wh - 2, 11, panelBg(), 1 | 4);
        ctx.fill(wx + side, wy + 1, wx + side + 1, wy + wh - 1, sepLine());
        Ui.roundHi(ctx, wx + 6 + (compact() ? 0 : 4), wy + 10, 18, 18, 6, Ui.accent());
        ctx.drawText(textRenderer, "BP", wx + 15 + (compact() ? 0 : 4) - textRenderer.getWidth("BP") / 2, wy + 15, Ui.textOn(Ui.accent()), false);
        if (!compact()) {
        ctx.drawText(textRenderer, "BankPvP Mod", wx + 34, wy + 10, Ui.TEXT, false);
        ctx.drawText(textRenderer, "Version " + dev.pvputils.update.Updater.currentVersion(), wx + 34, wy + 20, Ui.MUTED, false);
        // Suchfeld
        int sx = wx + 8, sy = wy + 36, sw = side - 16;
        Ui.box(ctx, sx, sy, sw, 16, style() == 1 ? 0x0F000000 : 0x40000000, searchFocused ? Ui.accent() : Ui.fieldBorder(), 8);
        String st = search.isEmpty() && !searchFocused ? "Suchen…" : search + (searchFocused && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
        ctx.drawText(textRenderer, Setting.fit(st, sw - 10), sx + 5, sy + 4, search.isEmpty() && !searchFocused ? Ui.MUTED : Ui.TEXT, false);
        }
        // Module
        ctx.enableScissor(wx + 2, wy + navY, wx + side, wy + navY + navH);
        for (int i = 0; i < TABS.length; i++) {
            int ny = navRow(i);
            boolean sel = i == tab && search.isBlank(), hover = inNav(my) && Ui.in(mx, my, wx + 6, ny, side - 12, NAV_H - 2);
            int mc = style() == 2 ? dg() : moduleColor(i);
            if (sel) {
                Ui.roundHi(ctx, wx + 6, ny, side - 12, NAV_H - 2, 7, Ui.withAlpha(mc, 0x2E));
                Ui.roundHi(ctx, wx + 3, ny + 3, 2.5f, NAV_H - 8, 1.25f, 0xFF000000 | mc);
            } else if (hover) Ui.roundHi(ctx, wx + 6, ny, side - 12, NAV_H - 2, 7, style() == 1 ? 0x0D000000 : 0x12FFFFFF);
            // Icon auf einem kleinen Feld in der Modul-Farbe (Icon scharf skaliert)
            float isz = 16 * iconScale, tile = isz + 3;
            float tx0 = wx + (compact() ? 7 : 8), ty0 = ny + (NAV_H - 2 - tile) / 2f;
            Ui.roundHi(ctx, tx0, ty0, tile, tile, 5, Ui.withAlpha(mc, sel ? 0x55 : 0x22));
            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().translate(Ui.snap(tx0 + 1.5f), Ui.snap(ty0 + 1.5f));
            ctx.getMatrices().scale(iconScale, iconScale);
            ctx.drawItem(new ItemStack(ICONS[i]), 0, 0);
            ctx.getMatrices().popMatrix();
            if (!compact()) ctx.drawText(textRenderer, TABS[i], Math.round(tx0 + tile + 6), ny + (NAV_H - 2 - 8) / 2 + 1, navText(sel, hover), false);
            if (hasMaster(i) && !compact()) Ui.roundHi(ctx, wx + side - 15, ny + (NAV_H - 2) / 2f - 2.5f, 5, 5, 2.5f, masterGet.get(i).get() ? 0xFF22C55E : (style() == 1 ? 0xFFC9C9D2 : 0xFF3A3D45));
        }
        { // Cosmetics: eigener Bildschirm
            int ny = navRow(-1); boolean hover = inNav(my) && Ui.in(mx, my, wx + 6, ny, side - 12, NAV_H - 2); float isz = 16 * iconScale, tile = isz + 3, tx0 = wx + (compact() ? 7 : 8), ty0 = ny + (NAV_H - 2 - tile) / 2f;
            if (hover) Ui.roundHi(ctx, wx + 6, ny, side - 12, NAV_H - 2, 7, style() == 1 ? 0x0D000000 : 0x12FFFFFF);
            Ui.roundHi(ctx, tx0, ty0, tile, tile, 5, Ui.withAlpha(0xEC4899, 0x33));
            ctx.getMatrices().pushMatrix(); ctx.getMatrices().translate(Ui.snap(tx0 + 1.5f), Ui.snap(ty0 + 1.5f)); ctx.getMatrices().scale(iconScale, iconScale); ctx.drawItem(new ItemStack(Items.GOLDEN_HELMET), 0, 0); ctx.getMatrices().popMatrix();
            if (!compact()) { ctx.drawText(textRenderer, "Cosmetics", Math.round(tx0 + tile + 6), ny + (NAV_H - 2 - 8) / 2 + 1, navText(false, hover), false); Ui.roundHi(ctx, wx + side - 15, ny + (NAV_H - 2) / 2f - 2.5f, 5, 5, 2.5f, dev.pvputils.cos.Cosmetics.on() ? 0xFF22C55E : (style() == 1 ? 0xFFC9C9D2 : 0xFF3A3D45)); }
        }
        ctx.disableScissor();
        if (navMax > 0) { int bh = Math.max(12, navH * navH / (navH + navMax)); Ui.roundHi(ctx, wx + side - 4, wy + navY + (navH - bh) * navScroll / (float) navMax, 2, bh, 1, 0x50808080); }
        if (!compact() && showPreview) { // Discord statt Tasten-Hinweis, anklickbar
            int[] k = link(); boolean hov = Ui.in(mx, my, k[0], k[1] - 2, k[2], 13); ctx.drawText(textRenderer, Setting.fit(DISCORD_TEXT, side - 10), k[0], k[1], hov ? Ui.accent() : Ui.MUTED, false);
        }

        // ---------- Kopf
        boolean searching = !search.isBlank();
        String title = searching ? "Suche" : TITLES[tab];
        String desc = searching ? current().size() + " Treffer für „" + search.trim() + "“" : DESCS[tab];
        int titleColor = searching || style() > 0 ? Ui.TEXT : (0xFF000000 | moduleColor(tab));
        if (c().smoothFont) {
            // eigene große Schrift statt Hochskalieren -> scharf
            ctx.drawText(textRenderer, Text.literal(title).setStyle(net.minecraft.text.Style.EMPTY.withFont(Ui.bigFont())), listX - 2, wy + 12, titleColor, false);
        } else {
            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().translate(listX - 2, wy + 12);
            float ts15 = Ui.crisp(1.5f);
            ctx.getMatrices().scale(ts15, ts15);
            ctx.drawText(textRenderer, title, 0, 0, titleColor, false);
            ctx.getMatrices().popMatrix();
        }
        ctx.drawText(textRenderer, Setting.fit(desc, listW - 34), listX - 2, wy + 29, Ui.MUTED, false);
        if (!searching && hasMaster(tab)) Ui.toggle(ctx, listX + listW - 18, wy + 16, masterGet.get(tab).get());

        // ---------- Vorschau-Spalte
        if (showPreview) {
        Ui.roundHi(ctx, prevX, wy + 1, wx + ww - 1 - prevX, wh - 2, 11, panelBg(), 2 | 8);
        ctx.fill(prevX, wy + 1, prevX + 1, wy + wh - 1, sepLine());
        ctx.enableScissor(prevX + 1, wy + 1, wx + ww - 1, wy + wh - 1);
        renderPreview(ctx, prevX + 10, wy + 12, wx + ww - prevX - 20, mx, my);
        ctx.disableScissor();
        }
        // Knöpfe (in der Vorschau-Spalte oder unten in der Seitenleiste)
        int[] bb = buttons();
        String rl = confirmTabReset ? "Sicher?" : (textRenderer.getWidth("Zurücksetzen") <= bb[4] - 8 ? "Zurücksetzen" : "Reset");
        Ui.button(ctx, textRenderer, bb[0], bb[2], bb[4], 18, rl, Ui.in(mx, my, bb[0], bb[2], bb[4], 18), false);
        Ui.button(ctx, textRenderer, bb[1], bb[2], bb[4], 18, "Fertig", Ui.in(mx, my, bb[1], bb[2], bb[4], 18), true);

        // ---------- Unterseiten-Reiter
        int sbh = subBarH();
        listY = baseListY + sbh; listH = baseListH - sbh;
        if (sbh > 0) {
            List<String> gs = groups(tab);
            List<int[]> ps = pills();
            for (int i = 0; i < ps.size(); i++) {
                int[] p = ps.get(i);
                boolean sel = i == subIndex(), hov = Ui.in(mx, my, p[0], p[1], p[2], 16);
                if (sel) Ui.roundHi(ctx, p[0], p[1], p[2], 16, 8, Ui.accent());
                else Ui.box(ctx, p[0], p[1], p[2], 16, Ui.fieldBg(hov), Ui.fieldBorder(), 8);
                ctx.drawText(textRenderer, gs.get(i), p[0] + 8, p[1] + 4, sel ? Ui.textOn(Ui.accent()) : Ui.TEXT, false);
            }
        }

        // ---------- Einstellungen (Karte, scrollbar)
        double maxScroll = Math.max(0, contentHeight() - listH);
        scroll = Math.max(0, Math.min(maxScroll, scroll));
        ctx.enableScissor(listX - 8, listY, listX + listW + 8, listY + listH);
        int top = listY - (int) scroll;
        for (Card cd : cards) {
            if (top + cd.y() + cd.h() > listY && top + cd.y() < listY + listH)
                Ui.box(ctx, listX - 8, top + cd.y(), listW + 16, cd.h(), cardBg(), cardBorder(), 9);
        }
        for (Row it : lay) {
            int y = top + it.y();
            if (y + it.h() > listY && y < listY + listH) it.s().render(ctx, listX, y, listW, mx, my);
        }
        ctx.disableScissor();
        if (searching && current().isEmpty()) ctx.drawText(textRenderer, "Nichts gefunden", listX, listY + 10, Ui.MUTED, false);
        if (maxScroll > 0) {
            int barH = Math.max(20, (int) (listH * listH / (double) contentHeight()));
            int barY = listY + (int) ((listH - barH) * (scroll / maxScroll));
            Ui.roundHi(ctx, listX + listW + 10, barY, 3, barH, 1.5f, 0x40FFFFFF);
        }
        if (TABS[tab].equals("Allgemein") && confirmReset) {
            ctx.drawText(textRenderer, "Nochmal klicken zum Bestätigen!", listX, wy + wh - 8, Ui.RED, false);
        }
    }

    // ------------------------------------------------------------ Vorschau

    /** Hintergrund der Vorschau-Kästen (hell im hellen Menü). */
    private int previewBg() { return Ui.light ? 0xB3FFFFFF : 0x40000000; }
    private int okGreen() { return Ui.light ? 0xFF15803D : 0xFF4ADE80; }

    /** HUD-Vorschauen sehen aus wie im Spiel (dunkler Kasten), also mit heller Schrift zeichnen. */
    private static void hudColors(Runnable r) {
        int t = Ui.TEXT, m = Ui.MUTED; boolean l = Ui.light;
        Ui.TEXT = Ui.TEXT_DEFAULT; Ui.MUTED = Ui.MUTED_DEFAULT; Ui.light = false;
        try { r.run(); } finally { Ui.TEXT = t; Ui.MUTED = m; Ui.light = l; }
    }

    private int skyPic(DrawContext ctx, String t, String key, int x, int y, int w) {
        int h = w / 2; Ui.box(ctx, x, y, w, h, previewBg(), Ui.fieldBorder(), 4); net.minecraft.util.Identifier id = dev.pvputils.play.SkyImages.preview(key); int[] s = dev.pvputils.play.SkyImages.size(key);
        if (id != null && s != null) ctx.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, id, x + 1, y + 1, 0, 0, w - 2, h - 2, s[0], s[1], s[0], s[1]);
        ctx.drawText(textRenderer, t + ": " + dev.pvputils.play.SkyImages.name(key), x, y + h + 3, Ui.MUTED, false); return y + h + 16;
    }

    /** Bilder ins Menü gezogen: Himmel. */
    @Override public void onFilesDropped(List<java.nio.file.Path> files) {
        String k = dev.pvputils.play.SkyImages.add(files); if (k == null) return; boolean night = client.world != null && client.world.isNight();
        c().playSky = 2; if (night) c().playSkyNight = k; else c().playSkyDay = k; tab = lastTab = 9; SUB[9] = 3; scroll = 0; search = ""; ModConfig.save(); build();
    }

    private void renderPreview(DrawContext ctx, int x, int y, int w, int mx, int my) {
        ctx.drawText(textRenderer, "Live-Vorschau", x, y, Ui.MUTED, false);
        y += 14;
        ModConfig cfg = c();
        switch (TABS[tab]) {
            case "Gameplay" -> {
                String[] t = {"Fullbright, Nebel und Wasser. Bei Blindheit und Finsternis bleibt es dunkel.", "Taste C halten. Mausrad = näher oder weiter.", "Nur du siehst das. Auf dem Server ändert sich nichts.", "Eigene Bilder: PNG oder JPG ins Menü ziehen. Am besten Rundum-Bilder im Format 2:1.", "Leuchten nachts. Mit „Feste Zeit“ siehst du sie sofort.", "Farbe, Höhe und Deckkraft gelten bei „Eigene“.", "Ausgeblendete Partikel kosten keine FPS.", "Damit du beim Brennen mehr siehst.", "Gilt nur für das Spielbild.", "Andere sehen dich ganz normal schlagen."};
                int g = search.isBlank() ? subIndex() : 0; if (g == 3 && cfg.playSky == 2) { y = skyPic(ctx, "Tag", cfg.playSkyDay, x, y, w); y = skyPic(ctx, "Nacht", cfg.playSkyNight, x, y, w); }
                for (var part : textRenderer.wrapLines(Text.literal(t[Math.min(g, t.length - 1)]), w)) { ctx.drawText(textRenderer, part, x, y + 2, Ui.MUTED, false); y += 11; }
            }
            case "Hitboxen" -> {
                int bh = 150; Ui.box(ctx, x, y, w, bh, previewBg(), Ui.fieldBorder(), 8);
                dev.pvputils.cos.CosRender.hitbox(ctx, cfg, x + 2, y + 2, w - 4, bh - 4, System.currentTimeMillis() % 12_000 / 12_000f * 360);
                for (var part : textRenderer.wrapLines(Text.literal("Durch Wände und bei Unsichtbaren zeigt es nie etwas, genau wie F3+B."), w)) { ctx.drawText(textRenderer, part, x, y + bh + 6, Ui.MUTED, false); y += 11; }
            }
            case "Durability" -> {
                ItemStack h = client.player == null ? ItemStack.EMPTY : client.player.getMainHandStack(); Ui.box(ctx, x, y, w, 46, previewBg(), Ui.fieldBorder(), 8);
                if (h.isDamageable()) { boolean low = dev.pvputils.play.DuraGuard.low(h); int left = dev.pvputils.play.DuraGuard.left(h), pc = left * 100 / h.getMaxDamage(); ctx.drawItem(h, x + 8, y + 15); ctx.drawText(textRenderer, left + " / " + h.getMaxDamage(), x + 30, y + 13, Ui.TEXT, false); ctx.drawText(textRenderer, low ? "gestoppt" : pc + " % übrig", x + 30, y + 25, low ? Ui.RED : Ui.MUTED, false); }
                else for (var part : textRenderer.wrapLines(Text.literal("Nimm ein Werkzeug in die Hand"), w - 16)) { ctx.drawText(textRenderer, part, x + 8, y + 12, Ui.MUTED, false); y += 11; }
                y += 54; for (var part : textRenderer.wrapLines(Text.literal("An/aus auch per Taste (Steuerung → BankPvP Mod). Im Kreativmodus greift es nicht."), w)) { ctx.drawText(textRenderer, part, x, y, Ui.MUTED, false); y += 11; }
            }
            case "Wegpunkte" -> {
                int bh = 70, n = 0; Ui.box(ctx, x, y, w, bh, 0xFF1C2330, Ui.fieldBorder(), 8); float g = Ui.guiScale() * ms; var pts = dev.pvputils.play.Waypoints.all(); var show = dev.pvputils.play.Waypoints.fresh();
                for (var p : pts) if (dev.pvputils.play.Waypoints.here(p)) { n++; show = p; }
                dev.pvputils.play.Waypoints.draw(ctx, show, (x + w / 2f) * Ui.guiScale(), (y + bh * .6f) * Ui.guiScale(), "34 m", 1, true, 1);
                for (var part : textRenderer.wrapLines(Text.literal(n == 0 ? "Hier ist noch kein Wegpunkt." : n == 1 ? "1 Wegpunkt in dieser Welt." : n + " Wegpunkte in dieser Welt."), w)) { ctx.drawText(textRenderer, part, x, y + bh + 6, Ui.TEXT, false); y += 11; }
                for (var part : textRenderer.wrapLines(Text.literal("Nur du siehst sie. Größe ab 1 Pixel, also auch ein ganz kleiner Punkt."), w)) { ctx.drawText(textRenderer, part, x, y + bh + 9, Ui.MUTED, false); y += 11; }
            }
            case "Auto-Text" -> {
                int n = 0; for (ModConfig.KeyText t : cfg.autoTexts) if (!t.key.isEmpty() && !t.text.isBlank() && n < 6) {
                    n++; String k = Setting.fit(dev.pvputils.text.AutoText.show(t.key), 40); int kw = textRenderer.getWidth(k) + 10;
                    Ui.box(ctx, x, y, kw, 15, previewBg(), Ui.fieldBorder(), 4); ctx.drawText(textRenderer, k, x + 5, y + 4, Ui.TEXT, false);
                    ctx.drawText(textRenderer, Setting.fit(t.text, w - kw - 6), x + kw + 6, y + 4, Ui.MUTED, false); y += 19;
                }
                for (var part : textRenderer.wrapLines(Text.literal((n == 0 ? "Links den Text eintragen, rechts auf die Taste klicken und eine drücken. " : "") + "Mit / am Anfang ist es ein Befehl. Escape oder Entf löscht die Taste. Orange = Taste ist schon belegt."), w)) { ctx.drawText(textRenderer, part, x, y + 2, Ui.MUTED, false); y += 11; }
            }
            case "Blast" -> {
                if (search.isBlank() && subIndex() == 1) {
                    float bs = Ui.crisp(2f); int boxH = 60; Item[] it = {Items.ENCHANTED_GOLDEN_APPLE, Items.GOLDEN_APPLE};
                    Ui.box(ctx, x, y, w, boxH, previewBg(), Ui.fieldBorder(), 8);
                    for (int i = 0; i < 2; i++) { var m = ctx.getMatrices(); m.pushMatrix(); m.translate(Ui.snap(x + w * (i * 2 + 1) / 4f - 8 * bs), Ui.snap(y + boxH / 2f - 8 * bs)); m.scale(bs, bs); ctx.drawItem(new ItemStack(it[i]), 0, 0); m.popMatrix(); }
                    ctx.drawText(textRenderer, "Links Egap, rechts normal", x, y + boxH + 6, Ui.MUTED, false);
                    return;
                }
                // Die Item-Bilder haben unterschiedlich viel leeren Rand: so versetzt, dass die Abstände gleich sind
                // (sichtbare Zeilen laut Textur: Helm 3–11, Brust 2–14, Hose 2–13, Schuhe 3–12, 2 Pixel Abstand).
                int[] off = {0, 12, 27, 40};
                float bs = Ui.crisp(1.3f);
                int boxH = 90;
                float contentTop = 3, contentH = 50;
                Ui.box(ctx, x, y, w, boxH, previewBg(), Ui.fieldBorder(), 8);
                ItemStack[] armor = previewArmor();
                ctx.getMatrices().pushMatrix();
                ctx.getMatrices().translate(Ui.snap(x + w / 2f - 8 * bs), Ui.snap(y + (boxH - contentH * bs) / 2f - contentTop * bs));
                ctx.getMatrices().scale(bs, bs);
                for (int i = 0; i < 4; i++) ctx.drawItem(armor[i], 0, off[i]);
                ctx.getMatrices().popMatrix();
                y += boxH + 6;
                ctx.drawText(textRenderer, "Gefärbt = Explosionsschutz", x, y, Ui.TEXT, false);
                ctx.drawText(textRenderer, "Hose hat normalen Schutz", x, y + 11, Ui.MUTED, false);
            }
            case "Totem Pops" -> {
                if (search.isBlank() && subIndex() == 2) {
                    // dieselbe Bewegung wie im Spiel: aufsteigen, drehen, verschwinden
                    int bh = 110; Ui.box(ctx, x, y, w, bh, previewBg(), Ui.fieldBorder(), 8);
                    if (cfg.totemAnim) { float dur = cfg.totemAnimTime / 10f, f = System.currentTimeMillis() % (long) (dur * 1000 + 600) / (dur * 1000); if (f < 1) { float f2 = f * f, f3 = f * f2, j = 10.25f * f3 * f2 - 24.95f * f2 * f2 + 25.5f * f3 - 13.8f * f2 + 4 * f, si = (float) Math.sin(j * Math.PI), z = Math.max(0, si) * 3.2f * cfg.totemAnimSize / 100f, turn = (float) Math.cos(Math.toRadians(900 * Math.abs(si) * cfg.totemAnimSpin / 100f));
                        ctx.enableScissor(x + 1, y + 1, x + w - 1, y + bh - 1); var q = ctx.getMatrices(); q.pushMatrix(); q.translate(x + w / 2f, y + bh / 2f - cfg.totemAnimHeight * .8f); q.scale(z * Math.max(.08f, Math.abs(turn)), z); ctx.drawItem(new ItemStack(Items.TOTEM_OF_UNDYING), -8, -8); q.popMatrix(); ctx.disableScissor(); } }
                    ctx.drawText(textRenderer, String.format("%.1f Sekunden", cfg.totemAnimTime / 10f), x, y + bh + 6, Ui.MUTED, false);
                    return;
                }
                if (search.isBlank() && subIndex() == 1) {
                    // Mini-Inventar mit Totems und anderen Items
                    Item[] demoItems = {Items.TOTEM_OF_UNDYING, Items.END_CRYSTAL, Items.TOTEM_OF_UNDYING, Items.ENDER_PEARL, Items.OBSIDIAN,
                            Items.TOTEM_OF_UNDYING, Items.NETHERITE_SWORD, Items.TOTEM_OF_UNDYING, Items.ENCHANTED_GOLDEN_APPLE, Items.TOTEM_OF_UNDYING};
                    int gx = x + (w - 98) / 2;
                    Ui.box(ctx, gx - 1, y, 100, 46, 0xFFC6C6C6, 0xFF555555, 4);
                    for (int i = 0; i < demoItems.length; i++) {
                        int ix = gx + 5 + (i % 5) * 18, iy = y + 6 + (i / 5) * 18;
                        ctx.fill(ix - 1, iy - 1, ix + 17, iy + 17, 0xFF373737);
                        ctx.fill(ix, iy, ix + 17, iy + 17, 0xFFFFFFFF);
                        ctx.fill(ix, iy, ix + 16, iy + 16, 0xFF8B8B8B);
                        boolean tot = demoItems[i] == Items.TOTEM_OF_UNDYING;
                        if (cfg.totemHl && tot) dev.pvputils.totem.TotemHighlight.back(ctx, ix, iy);
                        ctx.drawItem(new ItemStack(demoItems[i]), ix, iy);
                        if (cfg.totemHl && tot) dev.pvputils.totem.TotemHighlight.front(ctx, ix, iy);
                        else if (cfg.totemHl) dev.pvputils.totem.TotemHighlight.dim(ctx, ix, iy);
                    }
                    ctx.drawText(textRenderer, cfg.totemHl ? "So sieht es im Inventar aus." : "Highlighter ist aus.", x, y + 54, Ui.MUTED, false);
                    return;
                }
                List<TotemPopTracker.Entry> demo = TotemPopTracker.entries();
                if (demo.isEmpty()) demo = demoEntries();
                final List<TotemPopTracker.Entry> popDemo = demo; final int px0 = x, py0 = y;
                hudColors(() -> PvpHud.drawPopList(ctx, textRenderer, px0, py0, popDemo, cfg));
                y += PvpHud.popListHeight(Math.min(demo.size(), cfg.totemHudMax)) + 8;
                String msg = TotemPopTracker.format(cfg.totemChatFormat, "Steve123", 3);
                var wrapped = textRenderer.wrapLines(Text.literal(msg), w - 6);
                ctx.fill(x, y, x + w, y + 4 + wrapped.size() * 10, Ui.light ? 0xD9202028 : 0x99000000);
                for (int i = 0; i < wrapped.size(); i++) ctx.drawText(textRenderer, wrapped.get(i), x + 3, y + 3 + i * 10, 0xFFFFFFFF, true);
            }
            case "Warnungen" -> {
                int ph = 120;
                Ui.box(ctx, x, y, w, ph, 0xFF2A3A24, 0x17FFFFFF, 8);
                float a = dev.pvputils.warn.TotemWarning.pulse(cfg);
                if (cfg.warnEnabled && cfg.warnVignette) dev.pvputils.warn.TotemWarning.drawVignette(ctx, x + 1, y + 1, w - 2, ph - 2, cfg.warnColor, a);
                else if (cfg.armorWarnEnabled && cfg.armorWarnVignette) dev.pvputils.warn.TotemWarning.drawVignette(ctx, x + 1, y + 1, w - 2, ph - 2, cfg.armorWarnColor, a);
                ctx.enableScissor(x, y, x + w, y + ph);
                int tb = -1;
                if (cfg.warnEnabled) {
                    int ty = y + 4 + (ph - 24) * cfg.warnHeight / 100;
                    tb = dev.pvputils.warn.TotemWarning.drawBig(ctx, textRenderer, x + w / 2, ty, cfg.warnText.isBlank() ? "KEIN TOTEM!" : cfg.warnText,
                            cfg.warnColor, Math.max(100, cfg.warnSize / 2), a);
                }
                if (cfg.armorWarnEnabled) {
                    ModConfig small = new ModConfig();
                    small.armorWarnText = cfg.armorWarnText; small.armorWarnColor = cfg.armorWarnColor;
                    small.armorWarnSize = Math.max(100, cfg.armorWarnSize / 2);
                    int ay = y + 4 + (ph - 34) * cfg.armorWarnHeight / 100;
                    if (tb >= 0 && ay < tb + 4) ay = tb + 4;
                    dev.pvputils.warn.ArmorWarning.draw(ctx, textRenderer, x + w / 2, ay, small, previewArmorPieces(),
                            dev.pvputils.warn.TotemWarning.pulse(cfg.armorWarnBlink));
                }
                ctx.disableScissor();
                y += ph + 8;
                boolean tw = dev.pvputils.warn.TotemWarning.isActive(), aw = dev.pvputils.warn.ArmorWarning.isActive();
                ctx.drawText(textRenderer, tw ? "Totem: FEHLT" : "Totem: ok", x, y, tw ? Ui.RED : okGreen(), false);
                ctx.drawText(textRenderer, aw ? "Rüstung: unter " + cfg.armorWarnPercent + " %" : "Rüstung: ok", x, y + 11, aw ? 0xFFFB923C : okGreen(), false);
            }
            case "InvSee" -> {
                List<InvseeOverlay.Line> lines = new ArrayList<>();
                int[] demo = {11, 12, 16, 96, 20, 16, 5, 3, 64, 32, 8, 1};
                for (int i = 0; i < cfg.invseeItems.size(); i++) {
                    String id = cfg.invseeItems.get(i);
                    ItemStack icon = InvseeOverlay.iconFor(id);
                    lines.add(new InvseeOverlay.Line(id, icon, dev.pvputils.util.ItemKeys.name(icon), demo[i % demo.length]));
                }
                int lw = w;
                int h = 20 + lines.size() * 18 + 4 + (cfg.invseeShowBlast ? 14 : 0);
                int bg = Ui.withAlpha(0x131418, Math.round(cfg.invseeBackground * 2.55f));
                ctx.enableScissor(x, y, x + w, wy + wh - 4);
                final int ix0 = x, iy0 = y;
                hudColors(() -> InvseeOverlay.drawList(ctx, textRenderer, ix0, iy0, lw, h, lines, 3, bg, Ui.withAlpha(0x34373E, 200), cfg));
                ctx.disableScissor();
                if (lines.isEmpty()) ctx.drawText(textRenderer, "Keine Items gewählt", x + 6, y + 24, Ui.MUTED, false);
            }
            case "Item Lock" -> {
                List<String> locked = cfg.lockedItems;
                int rows = Math.max(1, (locked.size() + 5) / 6);
                Ui.box(ctx, x, y, w, 8 + Math.min(rows, 6) * 20, previewBg(), Ui.fieldBorder(), 8);
                for (int i = 0; i < Math.min(locked.size(), 36); i++) {
                    int ix = x + 6 + (i % 6) * 20, iy = y + 6 + (i / 6) * 20;
                    ItemStack st = InvseeOverlay.iconFor(locked.get(i));
                    ctx.drawItem(st, ix, iy);
                    dev.pvputils.lock.ItemLock.drawIcon(ctx, st, ix, iy);
                }
                if (locked.isEmpty()) ctx.drawText(textRenderer, "Noch nichts gesperrt", x + 6, y + 8, Ui.MUTED, false);
                int ty = y + 14 + Math.min(rows, 6) * 20;
                // Formen (im gewählten Material) und Materialien (in der gewählten Form) zum Vergleichen
                ItemStack demo = new ItemStack(net.minecraft.item.Items.TOTEM_OF_UNDYING);
                ctx.drawText(textRenderer, "Formen", x, ty, Ui.MUTED, false);
                ty += 12;
                for (int i = 0; i < dev.pvputils.lock.ItemLock.STYLES.length; i++) {
                    int ix = x + (i % 4) * 22, iy = ty + (i / 4) * 22;
                    boolean sel = i == cfg.lockStyle;
                    Ui.box(ctx, ix, iy, 20, 20, sel ? Ui.withAlpha(Ui.accent(), 0x40) : previewBg(), sel ? Ui.accent() : Ui.fieldBorder(), 5);
                    ctx.drawItem(demo, ix + 2, iy + 2);
                    dev.pvputils.lock.ItemLock.draw(ctx, ix + 2, iy + 2, i, cfg.lockMaterial);
                }
                ty += 48;
                ctx.drawText(textRenderer, "Materialien", x, ty, Ui.MUTED, false);
                ty += 12;
                for (int i = 0; i < dev.pvputils.lock.ItemLock.MATERIALS.length; i++) {
                    int ix = x + (i % 5) * 18, iy = ty + (i / 5) * 18;
                    boolean sel = i == cfg.lockMaterial;
                    Ui.box(ctx, ix, iy, 16, 16, sel ? Ui.withAlpha(Ui.accent(), 0x40) : previewBg(), sel ? Ui.accent() : Ui.fieldBorder(), 4);
                    int sw = dev.pvputils.lock.ItemLock.width(cfg.lockStyle), sh = dev.pvputils.lock.ItemLock.height(cfg.lockStyle);
                    dev.pvputils.lock.ItemLock.drawAt(ctx, ix + (16 - sw) / 2, iy + (16 - sh) / 2, cfg.lockStyle, i);
                }
                ty += 40;
                ctx.drawText(textRenderer, "Gesperrt: kein Droppen,", x, ty, Ui.TEXT, false);
                ctx.drawText(textRenderer, "egal welche Taste.", x, ty + 11, Ui.TEXT, false);
                ctx.drawText(textRenderer, "Verschieben geht.", x, ty + 22, Ui.TEXT, false);
            }
            case "Effekte" -> {
                int fsub = subIndex();
                if (fsub == 0) {
                    // beide Effekte live
                    int bh = Math.min(118, (wh - 90) / 2);
                    for (int i = 0; i < 2; i++) {
                        int by = y + i * (bh + 6);
                        Ui.box(ctx, x, by, w, bh, 0xFF171522, Ui.fieldBorder(), 8);
                        String st = dev.pvputils.fx.PopEffects.styleFor(i == 1);
                        ctx.enableScissor(x + 1, by + 1, x + w - 1, by + bh - 1);
                        boolean fxOn = dev.pvputils.fx.PopEffects.on(i == 1);
                        if (fxOn) dev.pvputils.fx.PopEffects.draw2d(ctx, st, x + w / 2f, by + bh - 14, (bh - 26) / 3.6f * Math.min(1.3f, (i == 1 ? cfg.popFxKillSize : cfg.popFxSize) / 100f), .6f, i * 900, i == 1);
                        ctx.disableScissor();
                        ctx.drawText(textRenderer, Setting.fit((i == 0 ? "Pop: " : "Kill: ") + (fxOn ? dev.pvputils.fx.PopEffects.name(st) : "aus"), w - 12), x + 6, by + 5, 0xFFEDEBF5, false);
                    }
                } else if (fsub == 1) {
                // Ring-Vorschau: kleine Szene mit Himmel, Wiese und Totem, Ringe laufen in Schleife
                int sy0 = y, sh0 = 80;
                Ui.roundHi(ctx, x, sy0, w, sh0, 6, 0xFF6F9FE0);
                Ui.roundHi(ctx, x, sy0 + sh0 / 2f, w, sh0 / 2f, 6, 0xFF4E8A34, 4 | 8);
                ctx.drawText(textRenderer, "Vorschau", x + 4, sy0 + 3, 0xCCFFFFFF, false);
                float cx0 = x + w / 2f, cy0 = sy0 + sh0 * 0.62f;
                if (cfg.ringEnabled) {
                    float loop = dev.pvputils.fx.NeonRings.totalSeconds(cfg) + 0.6f;
                    float tt = (System.currentTimeMillis() % (long) (loop * 1000)) / 1000f;
                    float px = (w / 2f - 4) / Math.max(2.4f, cfg.ringMax / 10f);
                    for (int k = 0; k < cfg.ringCount; k++) {
                        float[] st = dev.pvputils.fx.NeonRings.circle(cfg, k, tt);
                        if (st == null) continue;
                        float rx = st[0] * px, ry = rx * 0.32f, yy = cy0 - st[1] * px * 0.8f;
                        int dots = 40;
                        for (int d = 0; d < dots; d++) {
                            if (!dev.pvputils.fx.NeonRings.visible(cfg, d / (float) dots, tt)) continue;
                            double an = d * Math.PI * 2 / dots;
                            int col = dev.pvputils.fx.NeonRings.color(cfg, d / (float) dots, tt);
                            int a = Math.round(255 * st[2]);
                            float ddx = cx0 + (float) Math.cos(an) * rx, ddy = yy + (float) Math.sin(an) * ry;
                            if (cfg.ringGlow) Ui.roundHi(ctx, ddx - 1.5f, ddy - 1.5f, 3, 3, 1.5f, Ui.withAlpha(col, a / 4));
                            Ui.roundHi(ctx, ddx - 0.75f, ddy - 0.75f, 1.5f, 1.5f, 0.75f, Ui.withAlpha(col, a));
                        }
                    }
                }
                Ui.scaled(ctx, Math.round(cx0 - 6), Math.round(cy0 - 16), 0.75f, () -> ctx.drawItem(new ItemStack(Items.TOTEM_OF_UNDYING), 0, 0));
                int ty = sy0 + sh0 + 8;
                ctx.drawText(textRenderer, dev.pvputils.fx.PopEvents.MODES[cfg.ringMode], x, ty, Ui.TEXT, false);
                ctx.drawText(textRenderer, "Bei wem: " + dev.pvputils.fx.PopEvents.WHO[cfg.ringWho], x, ty + 11, Ui.MUTED, false);
                } else if (fsub == 2) {
                    // Perlen-Spur: kleiner Bogen mit Spur
                    int sy0 = y, sh0 = 80;
                    Ui.roundHi(ctx, x, sy0, w, sh0, 6, 0xFF6F9FE0);
                    Ui.roundHi(ctx, x, sy0 + sh0 * 0.7f, w, sh0 * 0.3f, 6, 0xFF4E8A34, 4 | 8);
                    long nowMs = System.currentTimeMillis();
                    float ph = (nowMs % 1600) / 1600f;
                    int n = 40;
                    for (int k = 0; k < n; k++) {
                        float u = ph - k * 0.012f * (cfg.pearlTrailLength / 15f);
                        if (u < 0) break;
                        float fx0 = x + 10 + u * (w - 20), fy0 = sy0 + sh0 * 0.7f - (float) Math.sin(u * Math.PI) * sh0 * 0.55f;
                        float f = 1f - k / (float) n;
                        if (cfg.pearlTrailStyle == 1 && k % 3 != 0) continue;
                        int col = dev.pvputils.fx.PearlTrails.color(cfg, k / (float) n, nowMs);
                        float r = cfg.pearlTrailTaper ? 1f + cfg.pearlTrailWidth / 10f * f : 1f + cfg.pearlTrailWidth / 10f;
                        if (!cfg.pearlTrailFade) f = Math.max(f, 0.9f);
                        f *= cfg.pearlTrailOpacity / 100f;
                        if (cfg.pearlTrailGlow) Ui.roundHi(ctx, fx0 - r * 2, fy0 - r * 2, r * 4, r * 4, r * 2, Ui.withAlpha(col, Math.round(40 * f)));
                        Ui.roundHi(ctx, fx0 - r, fy0 - r, r * 2, r * 2, r, Ui.withAlpha(col, Math.round(255 * f)));
                    }
                    ctx.drawText(textRenderer, "Bei wem: " + dev.pvputils.fx.PearlTrails.WHO[cfg.pearlTrailWho], x, sy0 + sh0 + 8, Ui.MUTED, false);
                } else if (fsub == 3) {
                    ctx.drawText(textRenderer, "Haupthand: " + cfg.handMainScale + " %", x, y, Ui.TEXT, false);
                    ctx.drawText(textRenderer, "Offhand: " + cfg.handOffScale + " %", x, y + 11, Ui.TEXT, false);
                    ctx.drawText(textRenderer, "Schließ das Menü, um", x, y + 30, Ui.MUTED, false);
                    ctx.drawText(textRenderer, "es in der Hand zu sehen.", x, y + 41, Ui.MUTED, false);
                } else {
                    ctx.drawText(textRenderer, "Alle anderen: " + cfg.droppedScale + " %", x, y, Ui.TEXT, false);
                    int iy = y + 16;
                    for (int i = 0; i < Math.min(cfg.droppedItems.size(), 8); i++) {
                        String key = cfg.droppedItems.get(i);
                        ctx.drawItem(dev.pvputils.util.ItemKeys.stackFor(key), x, iy + i * 18);
                        ctx.drawText(textRenderer, cfg.droppedSizes.getOrDefault(key, 150) + " %", x + 20, iy + i * 18 + 5, Ui.TEXT, false);
                    }
                    if (cfg.droppedItems.isEmpty()) ctx.drawText(textRenderer, "Noch keine Items gewählt", x, iy + 4, Ui.MUTED, false);
                }
            }
            case "HUD" -> {
                Ui.box(ctx, x, y, w, 80, 0xFF24331F, 0x17FFFFFF, 8);
                int px = x + 4 + (int) ((w - 50) * Math.min(1, cfg.totemHudX / (double) Math.max(1, width - 60)));
                int py = y + 4 + (int) (50 * Math.min(1, cfg.totemHudY / (double) Math.max(1, height - 40)));
                Ui.round(ctx, px, py, 44, 22, Ui.withAlpha(0x0C0D10, 220));
                ctx.fill(px + 4, py + 4, px + 30, py + 6, Ui.accent());
                ctx.fill(px + 4, py + 10, px + 36, py + 11, Ui.MUTED);
                ctx.fill(px + 4, py + 15, px + 32, py + 16, Ui.MUTED);
                ctx.drawText(textRenderer, "Position der Pop-Liste", x, y + 88, Ui.MUTED, false);
            }
            default -> {
                ctx.drawText(textRenderer, "Gespeichert in:", x, y, Ui.TEXT, false);
                ctx.drawText(textRenderer, "config/pvputils.json", x, y + 12, Ui.TEXT, false);
                ctx.drawText(textRenderer, "Menü: Rechte Shift-Taste", x, y + 32, Ui.MUTED, false);
                int ly = y + 50;
                if (dev.pvputils.update.Updater.ENABLED) ctx.drawText(textRenderer, "UPDATES", x, ly, Ui.MUTED, false);
                for (String line : dev.pvputils.update.Updater.statusLines()) {
                    ly += 12;
                    for (var part : textRenderer.wrapLines(Text.literal(line), w)) { ctx.drawText(textRenderer, part, x, ly, Ui.TEXT, false); ly += 10; }
                    ly -= 10;
                }
            }
        }
    }

    /** x Zurücksetzen, x Fertig, y, (frei), Breite */
    private int[] buttons() {
        if (!showPreview) {
            int bw = (side - 16 - 4) / 2, by = wy + wh - 26;
            return new int[]{wx + 8, wx + 12 + bw, by, 0, bw};
        }
        int pw = wx + ww - prevX - 20, bw = (pw - 6) / 2, by = wy + wh - 28;
        return new int[]{prevX + 10, prevX + 16 + bw, by, 0, bw};
    }

    private ItemStack[] cachedArmor;
    private int cachedLevel = -1;

    private ItemStack[] previewArmor() {
        int lvl = c().blastMinLevel;
        if (cachedArmor != null && cachedLevel == lvl) return cachedArmor;
        Item[] items = {Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS};
        ItemStack[] out = new ItemStack[4];
        for (int i = 0; i < 4; i++) {
            out[i] = new ItemStack(items[i]);
            RegistryKey<Enchantment> key = i == 2 ? Enchantments.PROTECTION : Enchantments.BLAST_PROTECTION;
            if (client != null && client.world != null) {
                RegistryEntry<Enchantment> e = client.world.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT).getOrThrow(key);
                out[i].addEnchantment(e, 4);
            }
        }
        cachedArmor = out;
        cachedLevel = lvl;
        return out;
    }

    private List<dev.pvputils.warn.ArmorWarning.Piece> previewArmorPieces() {
        ItemStack helm = new ItemStack(Items.DIAMOND_HELMET), boots = new ItemStack(Items.NETHERITE_BOOTS);
        helm.setDamage(helm.getMaxDamage() * 88 / 100);
        boots.setDamage(boots.getMaxDamage() * 95 / 100);
        return List.of(new dev.pvputils.warn.ArmorWarning.Piece(helm, 12), new dev.pvputils.warn.ArmorWarning.Piece(boots, 5));
    }

    private static List<TotemPopTracker.Entry> demoEntries() {
        return List.of(demo("Steve123", 3), demo("xXAlexXx", 5), demo("Du", 1));
    }

    private static TotemPopTracker.Entry demo(String name, int pops) {
        TotemPopTracker.Entry e = new TotemPopTracker.Entry(UUID.randomUUID(), name);
        e.pops = pops;
        return e;
    }

    // ------------------------------------------------------------ Eingabe

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (animating()) return true;
        if (editMode) { Ui.smoothActive = c().smoothFont; try { return click.button() != 0 || editorClick(click.x(), click.y()); } finally { Ui.smoothActive = false; } }
        Ui.smoothActive = c().smoothFont;
        Ui.fontScale = ms;
        try { return clicked(scaled(click), doubled); } finally { Ui.smoothActive = false; Ui.fontScale = 1f; }
    }

    private dev.pvputils.ui.ColorWheel wheel;
    /** Farbkreis unter (oder über) dem Knopf aufklappen, rechter Rand bei x. */
    private void openWheel(int x, int y, java.util.function.IntSupplier get, java.util.function.IntConsumer set) {
        int w = dev.pvputils.ui.ColorWheel.W, h = dev.pvputils.ui.ColorWheel.H, py = y + Setting.H + h <= wy + wh - 4 ? y + Setting.H - 2 : Math.max(wy + 4, Math.min(y - h, wy + wh - h - 4));
        wheel = new dev.pvputils.ui.ColorWheel(Math.max(wx + 4, x - w), py, get, set);
    }
    public dev.pvputils.ui.ColorWheel testWheel() { return wheel; }
    /** Für Tests: Mitte vom Bedienelement dieser Einstellung (Bildschirm) */
    public double[] testControl(String label) { layout(); for (Row r : lay) if (r.s().label.equals(label)) return new double[]{(listX + listW - 12) * ms, (listY - (int) scroll + r.y() + 12) * ms}; return null; }
    private void closeWheel() { wheel = null; ModConfig.save(); }

    private boolean clicked(Click click, boolean doubled) {
        if (System.currentTimeMillis() < peek) { peek = 0; return true; }
        double mx = click.x(), my = click.y();
        if (wheel != null) { active = null; if (click.button() == 0 && (!wheel.inside(mx, my) || wheel.click(mx, my))) closeWheel(); return true; }
        if (click.button() > 1) for (Setting st : visible()) if (st instanceof Setting.KeyText k && k.mouse(click.button())) { ModConfig.save(); return true; }
        if (click.button() != 0) return super.mouseClicked(click, doubled);
        // Suchfeld
        boolean wasSearch = searchFocused;
        searchFocused = !compact() && Ui.in(mx, my, wx + 8, wy + 36, side - 16, 16);
        if (searchFocused) { unfocusAll(); return true; }
        // Module in der Seitenleiste
        for (int i = 0; i < TABS.length; i++) {
            if (inNav(my) && Ui.in(mx, my, wx + 6, navRow(i), side - 12, NAV_H - 2)) {
                if (tab != i || !search.isBlank()) { tab = i; lastTab = i; scroll = 0; search = ""; unfocusAll(); confirmReset = false; confirmTabReset = false; }
                return true;
            }
        }
        if (inNav(my) && Ui.in(mx, my, wx + 6, navRow(-1), side - 12, NAV_H - 2)) { client.setScreen(new CosmeticsScreen(this)); return true; }
        if (!compact() && showPreview && Ui.in(mx, my, link()[0], link()[1] - 2, link()[2], 13)) { net.minecraft.client.gui.screen.ConfirmLinkScreen.open(this, DISCORD, true); return true; }
        // Hauptschalter
        if (search.isBlank() && hasMaster(tab) && Ui.in(mx, my, listX + listW - 22, wy + 12, 30, 18)) {
            masterSet.get(tab).accept(!masterGet.get(tab).get());
            ModConfig.save();
            return true;
        }
        // Zurücksetzen / Fertig
        int[] b = buttons();
        if (Ui.in(mx, my, b[0], b[2], b[4], 18)) {
            if (!confirmTabReset) confirmTabReset = true;
            else { resetTab(tab); confirmTabReset = false; }
            return true;
        }
        if (Ui.in(mx, my, b[1], b[2], b[4], 18)) { close(); return true; }
        confirmTabReset = false;
        // Unterseiten-Reiter
        if (subActive()) {
            List<int[]> ps = pills();
            for (int i = 0; i < ps.size(); i++) {
                int[] p = ps.get(i);
                if (Ui.in(mx, my, p[0], p[1], p[2], 16)) { SUB[tab] = i; scroll = 0; return true; }
            }
        }
        // Einstellungen
        unfocusAll();
        if (Ui.in(mx, my, listX - 8, listY, listW + 16, listH)) {
            layout();
            int top = listY - (int) scroll;
            for (Row it : lay) {
                Setting s = it.s(); int y = top + it.y();
                if (my >= y && my < y + it.h()) {
                    if (s instanceof Setting.Header) return true;
                    if (!(s instanceof Setting.Button && s.label.equals("Alles zurücksetzen"))) confirmReset = false;
                    if (s.click(mx, my, listX, y, listW)) { active = s; ModConfig.save(); }
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (editMode) { editorDrag(click.x(), click.y()); return true; }
        if (wheel != null) { wheel.drag(click.x() / ms, click.y() / ms); return true; }
        if (active != null) { active.drag(click.x() / ms, listX, listW); return true; }
        return super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (editMode) { if (editDrag != 0) ModConfig.save(); editDrag = 0; return true; }
        if (wheel != null) { wheel.release(); return true; }
        if (active != null) { active.release(); ModConfig.save(); }
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        if (editMode) { setScale(c().menuScale + (v > 0 ? 5 : -5)); ModConfig.save(); return true; }
        if (wheel != null) return true;
        if (mx / ms >= wx && mx / ms < wx + side && navMax > 0) { navScroll = Math.max(0, Math.min(navMax, navScroll - (int) (v * 14))); return true; }
        scroll -= v * 16;
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (editMode) { if (input.key() == 256) { editMode = false; ModConfig.save(); } return true; }
        if (wheel != null) { if (input.key() == 256) closeWheel(); return true; }
        if (searchFocused) {
            int k = input.key();
            if (k == 259) { if (!search.isEmpty()) { search = search.substring(0, search.length() - 1); scroll = 0; } return true; }
            if (k == 256) { if (search.isEmpty()) searchFocused = false; else { search = ""; scroll = 0; } return true; }
            if (k == 257 || k == 335) { searchFocused = false; return true; }
            return true;
        }
        if (input.hasCtrlOrCmd() && input.key() == 70) { searchFocused = true; return true; } // Strg+F
        for (Setting s : visible()) {
            if (s.key(input.key(), input.hasCtrlOrCmd())) { ModConfig.save(); return true; }
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean charTyped(CharInput input) {
        String s = Character.toString(input.codepoint());
        if (searchFocused) { if (search.length() < 30) { search += s; scroll = 0; if (dev.pvputils.sync.Team.enter(search)) { search = ""; searchFocused = false; clearAndInit(); } } return true; }
        for (Setting st : visible()) if (st.chr(s)) { ModConfig.save(); return true; }
        return super.charTyped(input);
    }

    private void unfocusAll() { for (List<Setting> l : tabs) for (Setting s : l) s.unfocus(); }

    @Override
    public void close() {
        ModConfig.save();
        if (!c().menuAnimation) { client.setScreen(parent); return; }
        if (!closing) { closing = true; closeMs = System.currentTimeMillis(); }
    }

    @Override
    public boolean shouldPause() { return false; }
}
