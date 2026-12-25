package dev.pvputils.update;

import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Path;
import java.util.List;

/** Ersatz für die Fassung ohne Auto-Update (gradlew build -PohneUpdate): sucht, lädt und löscht nichts. */
public final class Updater {
    private Updater() {}
    public static final boolean ENABLED = false;
    public static final String REPO = "arthur4563/pvp-utils";
    public static String currentVersion() { return FabricLoader.getInstance().getModContainer("pvputils").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("0"); }
    public static Path ownJar() { return null; }
    public static void onStart() {}
    public static void onStop() {}
    public static void check(boolean manual) {}
    public static List<String> statusLines() { return List.of(); }
}
