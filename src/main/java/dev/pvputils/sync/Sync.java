package dev.pvputils.sync;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.pvputils.config.ModConfig;
import dev.pvputils.cos.Capes;
import dev.pvputils.cos.CosLibrary;
import dev.pvputils.cos.CosLibrary.Cat;
import dev.pvputils.cos.CosSkins;
import dev.pvputils.cos.Cosmetics;
import dev.pvputils.cos.Look;
import dev.pvputils.fx.FxLibrary;
import dev.pvputils.fx.PopEffects;
import dev.pvputils.update.Updater;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.toast.SystemToast;
import net.minecraft.text.Text;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tauscht Cosmetics und Kill-Effekt mit anderen aus, die auch BankPvP Mod haben (Dienst: Ordner server/ im Repository).
 * Verschickt werden nur die eigene Spieler-UUID und das Outfit, und nur, wenn "Mein Outfit teilen" an ist.
 * Geladen wird immer die ganze Liste: Der Dienst erfährt nicht, wer auf welchem Server ist.
 */
public final class Sync {
    private Sync() {}
    private record Peer(Look look, PopEffects.Style kill) {}
    private static final Map<UUID, Peer> PEERS = new ConcurrentHashMap<>();
    private static final Path KEY = FabricLoader.getInstance().getConfigDir().resolve("pvputils-sync.key");
    /** Hier steht die Adresse vom Dienst. So kann sie geändert werden, ohne dass alle die Mod neu laden müssen. */
    private static final String WHERE = "https://raw.githubusercontent.com/" + Updater.REPO + "/main/sync.json";
    private static final int POLL = 30_000, MAX = 8_000_000;
    private static final Gson GSON = new Gson();

    public static volatile String status = "Noch nicht verbunden";
    private static volatile boolean online; private static volatile UUID self; private static volatile String mine; private static volatile long mineAt;
    private static volatile boolean hint;
    private static Thread thread; private static HttpClient http;
    private static String url, key, sent; private static boolean stored, refused; private static long urlAt, sentAt, polledAt, waitUntil; private static int rev, fails;

    private static volatile String emoteOut;
    /** Emote an andere schicken ("" = beendet). Wird nirgends gespeichert. */
    public static void emote(String k) { if (ModConfig.get().syncShare) emoteOut = k; }
    /** Hat dieser Spieler die Mod und teilt sein Outfit? */
    public static boolean known(UUID id) { return id != null && PEERS.containsKey(id); }
    /** Outfit eines anderen Spielers oder null. */
    public static Look look(UUID id) { Peer p = PEERS.get(id); return p == null ? null : p.look; }
    /** Kill-Effekt eines anderen Spielers oder null. */
    public static PopEffects.Style kill(UUID id) { Peer p = id == null ? null : PEERS.get(id); return p == null ? null : p.kill; }
    private static final java.util.concurrent.ExecutorService LOADER = java.util.concurrent.Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "BankPvP-Capes"); t.setDaemon(true); return t; });
    /** Umhang-Bild von jemand anderem laden (im Hintergrund). */
    public static void cape(String hash, java.util.function.Consumer<byte[]> done) {
        String u = url; HttpClient h = http; if (u == null || h == null || !hash.matches("[0-9a-f]{32}")) return;
        LOADER.execute(() -> { try { var r = h.send(HttpRequest.newBuilder(URI.create(u + "/v1/cape/" + hash)).header("User-Agent", "pvp-utils").timeout(Duration.ofSeconds(15)).GET().build(), HttpResponse.BodyHandlers.ofInputStream()); try (InputStream in = r.body()) { byte[] d = in.readNBytes(40_000); if (r.statusCode() == 200) done.accept(d); } } catch (Exception ignored) {} });
    }
    private static String capeUp; private static long capeAt;
    /** Eigenes Umhang-Bild hochladen, bevor das Outfit darauf verweist. true = kann losgehen */
    private static boolean capeReady(UUID id, String m, long now) {
        if (m == null || !m.contains("\"h\":\"")) { capeUp = null; return true; } String h = JsonParser.parseString(m).getAsJsonObject().get("h").getAsString(); if (h.equals(capeUp)) return true; byte[] d = Capes.data(h); if (d == null || now - capeAt < 1500) return d == null; capeAt = now;
        try { var r = http.send(HttpRequest.newBuilder(URI.create(url + "/v1/cape")).header("User-Agent", "pvp-utils").header("Content-Type", "application/json").timeout(Duration.ofSeconds(15)).POST(HttpRequest.BodyPublishers.ofString("{\"id\":\"" + id + "\",\"key\":\"" + key + "\",\"img\":\"" + java.util.Base64.getEncoder().encodeToString(d) + "\"}")).build(), HttpResponse.BodyHandlers.discarding()); if (r.statusCode() == 429) { capeAt = now + 10_000; return false; } capeUp = h; return true; } catch (Exception e) { return true; }
    }
    /** Läuft der Austausch gerade? */
    public static boolean connected() { return status.startsWith("Verbunden"); }
    public static int count() { return PEERS.size(); }

    // ------------------------------------------------------------ Im Spiel (Haupt-Thread)

    private static int ticks;
    public static void tick(MinecraftClient mc) {
        if (ticks++ % 4 != 0) return;
        boolean test = System.getProperty("pvputils.syncUrl") != null;
        online = mc.world != null && mc.player != null && (mc.getCurrentServerEntry() != null || test);
        ModConfig c = ModConfig.get();
        // alles aus: nur noch dabei, wenn das eigene Outfit beim Dienst gelöscht werden muss
        if (!c.syncShare && !c.syncShow && !c.syncKills && c.syncBank == Badge.OFF && !Files.exists(KEY)) online = false;
        if (!online) return;
        UUID id = mc.player.getUuid(); self = id.version() == 4 || test ? id : null; // ohne echtes Konto keine feste UUID
        String now = c.syncShare ? own(c) : null;
        if (!java.util.Objects.equals(now, mine)) { mine = now; mineAt = System.currentTimeMillis(); }
        if (hint && !c.syncHinted) { hint = false; c.syncHinted = true; ModConfig.save(); SystemToast.add(mc.getToastManager(), SystemToast.Type.PERIODIC_NOTIFICATION, Text.literal("Cosmetics werden geteilt"), Text.literal("Ausschalten: Effekte → Andere Spieler")); }
        if (thread == null) { thread = new Thread(Sync::loop, "PvPUtils-Sync"); thread.setDaemon(true); thread.start(); }
    }

    /** Eigenes Outfit als kurzer Text. Skin-Tausch bleibt privat, Kumpel-Namen gehen nur mit, wenn das Outfit sie braucht. */
    static String own(ModConfig c) {
        JsonObject o = new JsonObject(), p = new JsonObject(), s = new JsonObject(), m = new JsonObject(), col = new JsonObject(), f = new JsonObject(), x = new JsonObject(), t0 = new JsonObject(), la = new JsonObject();
        if (Cosmetics.on()) for (Cat k : Cat.values()) {
            var d = k == Cat.SKIN ? null : Cosmetics.def(k); if (d == null) continue;
            String n = k.name().toLowerCase(Locale.ROOT); p.addProperty(n, d.key());
            if (Cosmetics.size(k) != 100) s.addProperty(n, Cosmetics.size(k));
            if (Cosmetics.mode(k) != 0) m.addProperty(n, Cosmetics.mode(k)); if (Cosmetics.mode(k) == 1) col.addProperty(n, Cosmetics.color(k));
            if (CosLibrary.land(d)) la.addProperty(n, Cosmetics.land(k));
            int[] pl = Cosmetics.me().place(k); if (pl != null) { JsonArray a = new JsonArray(); for (int v : pl) a.add(v); t0.add(n, a); }
            String fr = d.friend() ? Cosmetics.friendOf(k) : null; if (fr != null && c.cosFriends.contains(fr)) f.addProperty(n, fr);
        }
        if (c.cosWeaponFor != 0) x.addProperty("w", c.cosWeaponFor); if (c.cosElytra != 1) x.addProperty("e", c.cosElytra);
        if (Capes.KEY.equals(p.has("cape") ? p.get("cape").getAsString() : "")) { String h = Capes.hash(); if (h != null) o.addProperty("h", h); }
        o.add("p", p); o.add("s", s); o.add("m", m); o.add("c", col); o.add("f", f); o.add("t", t0); if (la.size() > 0) o.add("l", la); o.add("o", x);
        if (PopEffects.on(true)) {
            PopEffects.Style t = PopEffects.own(true); JsonObject k = new JsonObject(); JsonArray fav = new JsonArray(); if (t.key().equals(PopEffects.RANDOM)) t.fav().stream().limit(40).forEach(fav::add);
            k.addProperty("style", t.key()); k.add("fav", fav); k.addProperty("mode", t.colorMode()); k.addProperty("c1", t.c1()); k.addProperty("c2", t.c2()); k.addProperty("size", t.size()); k.addProperty("speed", t.speed()); k.addProperty("op", t.opacity()); k.addProperty("amt", t.amount()); k.addProperty("h", t.height()); k.addProperty("fig", t.person() ? 1 : 0); o.add("k", k);
        }
        return GSON.toJson(o);
    }

    // ------------------------------------------------------------ Im Hintergrund

    /** Offene Verbindung zum Dienst: Änderungen gehen sofort raus und kommen sofort an. */
    private static final class Live implements java.net.http.WebSocket.Listener {
        final java.util.concurrent.ConcurrentLinkedQueue<String> in = new java.util.concurrent.ConcurrentLinkedQueue<>(); final StringBuilder part = new StringBuilder(); volatile boolean closed;
        @Override public java.util.concurrent.CompletionStage<?> onText(java.net.http.WebSocket w, CharSequence d, boolean last) { part.append(d); if (part.length() > MAX) { closed = true; w.abort(); return null; } if (last) { in.add(part.toString()); part.setLength(0); } w.request(1); return null; }
        @Override public java.util.concurrent.CompletionStage<?> onClose(java.net.http.WebSocket w, int code, String why) { closed = true; return null; }
        @Override public void onError(java.net.http.WebSocket w, Throwable t) { closed = true; }
    }
    private static java.net.http.WebSocket ws; private static Live live; private static long liveAt, pingAt, heardAt, sendAt; private static boolean waiting, noLive;
    private static void hangUp() { if (ws != null) { try { ws.sendClose(1000, ""); } catch (Exception ignored) {} ws.abort(); } ws = null; live = null; waiting = false; }

    /** true = die offene Verbindung steht; false = es geht nur über das Nachfragen alle 30 Sekunden (alter Dienst). */
    private static boolean live(UUID id, String m, long now) throws Exception {
        if (noLive && now - liveAt < 600_000) return false;
        if (ws != null && (live.closed || now - heardAt > 100_000)) { hangUp(); liveAt = now; return true; }
        if (ws == null) {
            if (now - liveAt < 3000L << Math.min(6, fails)) return true;
            liveAt = now; Live l = new Live();
            try { ws = http.newWebSocketBuilder().connectTimeout(Duration.ofSeconds(10)).header("User-Agent", "pvp-utils").buildAsync(URI.create(url.replaceFirst("^http", "ws") + "/v1/live?emote=1&since=" + rev), l).get(15, java.util.concurrent.TimeUnit.SECONDS); }
            catch (java.util.concurrent.ExecutionException e) { if (e.getCause() instanceof java.net.http.WebSocketHandshakeException h && h.getResponse().statusCode() == 404) { noLive = true; return false; } throw e; }
            noLive = false; live = l; heardAt = pingAt = now; sent = null; sentAt = 0; // nach dem Verbinden immer einmal melden
        }
        for (String t; (t = live.in.poll()) != null; ) {
            heardAt = now; if (t.equals("pong")) continue; JsonObject o = JsonParser.parseString(t).getAsJsonObject();
            if (o.has("emote")) { JsonObject m0 = o.getAsJsonObject("emote"); try { dev.pvputils.emote.Emotes.receive(UUID.fromString(m0.get("id").getAsString()), m0.get("k").getAsString()); } catch (Exception ignored) {} continue; }
            if (o.has("users")) take(o, id);
            else { waiting = false; if (o.has("ok")) saved(now); else if (o.get("error").getAsString().equals("falscher Schlüssel")) { refused = true; status = "Outfit gehört zu einem anderen Computer"; } else sent = null; }
        }
        if (now - pingAt > 40_000) { pingAt = now; ws.sendText("ping", true); }
        // höchstens 4x pro Sekunde und erst, wenn das Letzte angekommen ist: so ist immer der neueste Stand unterwegs
        if (id != null && !refused && now - sendAt > 250 && (!waiting || now - sendAt > 8000)) { loadKey(); if ((sentAt == 0 ? m != null || stored : m == null ? stored : !m.equals(sent)) && capeReady(id, m, now)) { keepKey(); sendAt = sentAt = now; waiting = true; sent = m; ws.sendText(body(id, m), true); } }
        String em = emoteOut; if (em != null) { emoteOut = null; if (id != null && key != null && !refused && stored) ws.sendText("{\"id\":\"" + id + "\",\"key\":\"" + key + "\",\"emote\":\"" + em + "\"}", true); }
        fails = 0; return true;
    }

    private static void loop() {
        http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        while (true) {
            try { Thread.sleep(50); if (online) step(System.currentTimeMillis()); else if (ws != null) hangUp(); }
            catch (InterruptedException e) { return; }
            catch (Exception e) { hangUp(); fails++; waitUntil = System.currentTimeMillis() + Math.min(600_000, 15_000L << Math.min(5, fails)); status = "Dienst nicht erreichbar"; }
        }
    }

    private static void step(long now) throws Exception {
        if (now < waitUntil) return;
        if (url == null) {
            if (now - urlAt < 600_000 && urlAt != 0) return;
            urlAt = now; url = address();
            if (url == null) { status = "Dienst noch nicht eingerichtet"; return; }
        }
        ModConfig c = ModConfig.get(); UUID id = self; String m = mine;
        if (live(id, m, now)) return;
        // Hochladen: 3 Sekunden nach der letzten Änderung, sonst einmal am Tag als Lebenszeichen
        if (id != null && !refused && now - mineAt > 3000) { loadKey(); if (m == null ? stored : !m.equals(sent) || now - sentAt > 86_400_000L) upload(id, m, now); }
        if ((c.syncShow || c.syncKills || c.syncBank != Badge.OFF) && now - polledAt > POLL) { polledAt = now; download(id); }
        fails = 0;
    }

    private static String address() throws Exception {
        String t = System.getProperty("pvputils.syncUrl"); if (t != null) return t;
        String u = JsonParser.parseString(send(HttpRequest.newBuilder(URI.create(WHERE)).GET(), 200)).getAsJsonObject().get("url").getAsString().trim();
        return u.matches("https://[A-Za-z0-9.-]+") ? u : null;
    }

    private static String send(HttpRequest.Builder b, int want) throws Exception {
        HttpResponse<InputStream> r = http.send(b.header("User-Agent", "pvp-utils").timeout(Duration.ofSeconds(15)).build(), HttpResponse.BodyHandlers.ofInputStream());
        try (InputStream in = r.body()) { byte[] d = in.readNBytes(MAX + 1); if (d.length > MAX) throw new IllegalStateException("zu groß"); if (r.statusCode() != want) { if (r.statusCode() == 403) return null; throw new IllegalStateException("Antwort " + r.statusCode()); } return new String(d, StandardCharsets.UTF_8); }
    }

    /** Zufalls-Schlüssel: Nur wer ihn hat, kann das Outfit zu dieser UUID ändern. Liegt nur auf diesem Computer. */
    private static void loadKey() throws Exception {
        if (key != null) return;
        if (Files.exists(KEY)) { String[] l = Files.readString(KEY).trim().split("\\s+"); if (l[0].matches("[0-9a-f]{32,64}")) { key = l[0]; stored = l.length > 1 && l[1].equals("1"); return; } }
        byte[] b = new byte[24]; new SecureRandom().nextBytes(b); key = HexFormat.of().formatHex(b);
    }

    private static void upload(UUID id, String data, long now) throws Exception {
        keepKey();
        String a = send(HttpRequest.newBuilder(URI.create(url + "/v1/me")).header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body(id, data))), 200);
        if (a == null) { refused = true; status = "Outfit gehört zu einem anderen Computer"; return; }
        sent = data; saved(now);
    }
    private static String body(UUID id, String data) { return "{\"id\":\"" + id + "\",\"key\":\"" + key + "\",\"data\":" + (data == null ? "null" : data) + "}"; }
    /** Vor dem Senden sichern, sonst könnte man sein eigenes Outfit nie mehr ändern. */
    private static void keepKey() throws Exception { if (!Files.exists(KEY)) Files.writeString(KEY, key + "\n0\n"); }
    private static void saved(long now) throws Exception { sentAt = now; boolean s = sent != null; if (s != stored || !Files.exists(KEY)) Files.writeString(KEY, key + "\n" + (s ? 1 : 0) + "\n"); stored = s; if (s) hint = true; }

    private static void download(UUID me) throws Exception {
        JsonObject o = JsonParser.parseString(send(HttpRequest.newBuilder(URI.create(url + "/v1/list?since=" + rev)).GET(), 200)).getAsJsonObject(); take(o, me);
    }
    /** Neue Outfits übernehmen. */
    private static void take(JsonObject o, UUID me) {
        if (o.get("full").getAsBoolean()) PEERS.clear();
        for (var e : o.getAsJsonObject("users").entrySet()) try {
            UUID id = UUID.fromString(e.getKey());
            if (e.getValue().isJsonNull() || id.equals(me)) PEERS.remove(id); else { Peer p = peer(e.getValue().getAsJsonObject()), old = PEERS.get(id); if (p.look != null && old != null) p.look.from(old.look); PEERS.put(id, p); }
        } catch (Exception ignored) {} // ein kaputter Eintrag soll nicht alle anderen verhindern
        rev = o.get("rev").getAsInt(); if (!refused) status = "Verbunden, " + PEERS.size() + (PEERS.size() == 1 ? " anderer Spieler" : " andere Spieler");
    }

    // ------------------------------------------------------------ Fremde Daten prüfen

    private static int num(JsonObject o, String k, int def, int lo, int hi) { try { return o.has(k) ? Math.max(lo, Math.min(hi, o.get(k).getAsInt())) : def; } catch (Exception e) { return def; } }
    private static JsonObject sub(JsonObject o, String k) { return o.has(k) && o.get(k).isJsonObject() ? o.getAsJsonObject(k) : new JsonObject(); }
    /** Auf wenige Farbtöne runden: Jede Farbe braucht ein eigenes Bild im Speicher. */
    private static int calm(int rgb) { float[] h = java.awt.Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, null); return h[1] < .15f ? 0xFFFFFF : java.awt.Color.HSBtoRGB(Math.round(h[0] * 24) % 24 / 24f, .7f, 1) & 0xFFFFFF; }

    private static Peer peer(JsonObject o) {
        Map<String, String> pick = new HashMap<>(), friend = new HashMap<>(); Map<String, Integer> size = new HashMap<>(), mode = new HashMap<>(), color = new HashMap<>(); Map<String, int[]> place = new HashMap<>(); Map<String, String> land = new HashMap<>();
        JsonObject p = sub(o, "p"), s = sub(o, "s"), m = sub(o, "m"), c = sub(o, "c"), f = sub(o, "f"), x = sub(o, "o"), t = sub(o, "t"), la = sub(o, "l");
        for (Cat k : Cat.values()) {
            String n = k.name().toLowerCase(Locale.ROOT); if (k == Cat.SKIN || !p.has(n) || CosLibrary.get(k, p.get(n).getAsString()) == null) continue;
            pick.put(n, p.get(n).getAsString()); size.put(n, num(s, n, 100, 50, 160)); mode.put(n, num(m, n, 0, 0, 2)); color.put(n, calm(num(c, n, 0x8B5CF6, 0, 0xFFFFFF)));
            if (f.has(n) && CosSkins.validName(f.get(n).getAsString())) friend.put(n, f.get(n).getAsString());
            if (la.has(n) && dev.pvputils.cos.CosFlags.has(la.get(n).getAsString())) land.put(n, la.get(n).getAsString());
            if (t.has(n) && t.get(n).isJsonArray() && t.getAsJsonArray(n).size() == 6) { int[] v = new int[6]; for (int i = 0; i < 6; i++) { int max = i < 3 ? Cosmetics.MOVE : Cosmetics.TURN; v[i] = Math.max(-max, Math.min(max, t.getAsJsonArray(n).get(i).getAsInt())); } place.put(n, v); }
        }
        Look look = pick.isEmpty() ? null : new Look(pick, size, mode, color, friend, place, land, num(x, "w", 0, 0, 2), num(x, "e", 1, 0, 2));
        if (look != null && o.has("h") && o.get("h").isJsonPrimitive() && o.get("h").getAsString().matches("[0-9a-f]{32}")) look.cape = o.get("h").getAsString();
        PopEffects.Style kill = null; JsonObject k = sub(o, "k");
        if (k.has("style")) {
            String st = k.get("style").getAsString(); List<String> fav = new ArrayList<>();
            if (k.has("fav")) for (JsonElement e : k.getAsJsonArray("fav")) if (FxLibrary.get(e.getAsString()) != null) fav.add(e.getAsString());
            if (st.equals(PopEffects.RANDOM) || FxLibrary.get(st) != null) kill = new PopEffects.Style(st, fav, num(k, "mode", 0, 0, 2), num(k, "c1", 0x8B5CF6, 0, 0xFFFFFF), num(k, "c2", 0x22D3EE, 0, 0xFFFFFF), num(k, "size", 100, 40, 150), num(k, "speed", 100, 40, 250), num(k, "op", 100, 20, 100), num(k, "amt", 100, 25, 150), num(k, "h", 0, -10, 30), num(k, "fig", 1, 0, 1) == 1);
        }
        return new Peer(look, kill);
    }
}
