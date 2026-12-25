package dev.pvputils.update;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.pvputils.config.ModConfig;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.toast.SystemToast;
import net.minecraft.text.Text;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.*;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Auto-Update über GitHub-Releases.
 * Beim Start: neuestes Release abfragen. Ist es neuer, wird die Jar in denselben mods-Ordner geladen.
 * Fabric lädt beim nächsten Start die neueste Version; die Mod löscht dann ihre alten Jars.
 */
public final class Updater {
    private Updater() {}

    /** false in der Fassung ohne Auto-Update (src/noupdate) */
    public static final boolean ENABLED = true;
    /** GitHub-Repository (Besitzer/Name), aus dem Updates kommen. */
    public static final String REPO = "arthur4563/pvp-utils";

    private static final Pattern JAR = Pattern.compile("pvp-utils-(\\d+(?:\\.\\d+)*)\\.jar");

    public static volatile String status = "noch nicht geprüft";
    public static volatile String latest = null;
    private static volatile boolean running;

    public static String currentVersion() {
        String fake = System.getProperty("pvputils.fakeVersion");
        if (fake != null) return fake;
        return FabricLoader.getInstance().getModContainer("pvputils").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("0");
    }

    /** Pfad der laufenden Jar, oder null (z.B. in der Entwicklungsumgebung). */
    public static Path ownJar() {
        String override = System.getProperty("pvputils.updateDir");
        if (override != null) return Paths.get(override).resolve("pvp-utils-" + currentVersion() + ".jar");
        ModContainer mc = FabricLoader.getInstance().getModContainer("pvputils").orElse(null);
        if (mc == null) return null;
        for (Path p : mc.getOrigin().getPaths()) {
            if (Files.isRegularFile(p) && p.getFileName().toString().endsWith(".jar")) return p;
        }
        return null;
    }

    /** Beim Spielstart: alte Versionen im mods-Ordner wegräumen und (wenn an) nach Updates suchen. */
    public static void onStart() {
        cleanupOld();
        if (ModConfig.get().updateCheck) check(false);
    }

    /** Löscht pvp-utils-*.jar mit älterer Version als der laufenden (nur Dateien, die gerade nicht laufen). */
    public static void cleanupOld() {
        Path own = ownJar();
        if (own == null || own.getParent() == null) return;
        String cur = currentVersion();
        // Reste von abgebrochenen Downloads
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(own.getParent(), "pvp-utils-*.jar.download")) { for (Path p : ds) Files.deleteIfExists(p); } catch (Exception ignored) {}
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(own.getParent(), "pvp-utils-*.jar")) {
            for (Path p : ds) {
                if (p.equals(own)) continue;
                Matcher m = JAR.matcher(p.getFileName().toString());
                if (m.matches() && compare(m.group(1), cur) < 0) {
                    try { Files.deleteIfExists(p); System.out.println("[PvP Utils] Alte Version gelöscht: " + p.getFileName()); }
                    catch (Exception e) { System.out.println("[PvP Utils] Konnte alte Version nicht löschen: " + p.getFileName()); }
                }
            }
        } catch (Exception ignored) {}
    }

    /** Neueste Version auf GitHub suchen (im Hintergrund). */
    public static void check(boolean manual) { start(manual, false); }

    private static volatile Thread worker;
    /** install = auch laden, wenn "Automatisch installieren" aus ist. */
    private static synchronized void start(boolean manual, boolean install) {
        if (running) return;
        running = true;
        status = "prüfe…";
        Thread t = new Thread(() -> {
            try { run(manual, install); }
            catch (Exception e) { status = "Fehler: " + e.getClass().getSimpleName(); System.out.println("[PvP Utils] Update-Check fehlgeschlagen: " + e); }
            finally { running = false; }
        }, "PvPUtils-Updater");
        t.setDaemon(true);
        worker = t;
        t.start();
    }

    /** Beim Schließen: neueste Version schon jetzt laden, dann ist sie direkt beim nächsten Start aktiv. Wartet höchstens 12 Sekunden. */
    public static void onStop() {
        if (!ModConfig.get().updateOnRestart || ownJar() == null) return;
        long end = System.currentTimeMillis() + 12_000;
        try {
            Thread t = worker; if (running && t != null) t.join(Math.max(1, end - System.currentTimeMillis())); // läuft gerade schon eine Suche?
            start(false, true); t = worker;
            if (t != null) t.join(Math.max(1, end - System.currentTimeMillis()));
            System.out.println("[PvP Utils] Update beim Schließen: " + status);
        } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    private static void run(boolean manual, boolean install) throws Exception {
        HttpClient http = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(10)).build();
        String api = System.getProperty("pvputils.updateApi", "https://api.github.com/repos/" + REPO + "/releases/latest");
        HttpRequest req = HttpRequest.newBuilder(URI.create(api))
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "pvp-utils-updater")
                .timeout(Duration.ofSeconds(15)).GET().build();
        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() == 404) { status = "noch kein Release"; return; }
        if (res.statusCode() != 200) { status = "GitHub antwortet " + res.statusCode(); return; }
        JsonObject rel = JsonParser.parseString(res.body()).getAsJsonObject();
        String tag = rel.get("tag_name").getAsString().replaceFirst("^[vV]", "");
        latest = tag;
        String cur = currentVersion();
        if (compare(tag, cur) <= 0) {
            status = "aktuell (" + cur + ")";
            if (manual) toast("PvP Utils ist aktuell", "Version " + cur);
            return;
        }
        // passende Jar im Release finden
        String url = null, digest = null, name = null;
        JsonArray assets = rel.getAsJsonArray("assets");
        for (JsonElement el : assets) {
            JsonObject a = el.getAsJsonObject();
            String n = a.get("name").getAsString();
            if (JAR.matcher(n).matches()) {
                name = n;
                url = a.get("browser_download_url").getAsString();
                if (a.has("digest") && !a.get("digest").isJsonNull()) digest = a.get("digest").getAsString();
            }
        }
        Path own = ownJar();
        if (!ModConfig.get().updateAuto && !install || own == null || url == null) {
            status = "Update " + tag + " verfügbar";
            toast("PvP Utils " + tag + " verfügbar", own == null ? "Bitte von GitHub laden" : "Im Menü installieren");
            return;
        }
        Path target = own.getParent().resolve(name);
        if (!Files.exists(target)) {
            status = "lade " + tag + "…";
            Path tmp = own.getParent().resolve(name + ".download");
            HttpRequest dl = HttpRequest.newBuilder(URI.create(url)).header("User-Agent", "pvp-utils-updater").timeout(Duration.ofMinutes(2)).GET().build();
            HttpResponse<InputStream> r = http.send(dl, HttpResponse.BodyHandlers.ofInputStream());
            if (r.statusCode() != 200) { status = "Download fehlgeschlagen (" + r.statusCode() + ")"; return; }
            try (InputStream in = r.body()) { Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING); }
            if (digest != null && digest.startsWith("sha256:")) {
                String want = digest.substring(7);
                String got = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(tmp)));
                if (!want.equalsIgnoreCase(got)) { Files.deleteIfExists(tmp); status = "Download beschädigt – verworfen"; return; }
            }
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        }
        status = "Update " + tag + " installiert – Neustart nötig";
        System.out.println("[PvP Utils] Update installiert: " + target.getFileName());
        toast("PvP Utils " + tag + " installiert", "Wird beim nächsten Start geladen");
    }

    private static void toast(String title, String text) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null) return;
        mc.execute(() -> SystemToast.add(mc.getToastManager(), SystemToast.Type.PERIODIC_NOTIFICATION, Text.literal(title), Text.literal(text)));
    }

    /** Vergleicht Versionen wie 1.10.2 und 1.9 Zahl für Zahl. */
    public static int compare(String a, String b) {
        String[] x = a.split("[.+-]"), y = b.split("[.+-]");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int p = i < x.length ? num(x[i]) : 0, q = i < y.length ? num(y[i]) : 0;
            if (p != q) return Integer.compare(p, q);
        }
        return 0;
    }

    private static int num(String s) {
        try { return Integer.parseInt(s.replaceAll("\\D", "")); } catch (Exception e) { return 0; }
    }

    public static List<String> statusLines() {
        return List.of("Installiert: " + currentVersion(), "Neueste: " + (latest == null ? "?" : latest), status);
    }
}
