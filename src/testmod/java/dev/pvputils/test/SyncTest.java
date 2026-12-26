package dev.pvputils.test;

import dev.pvputils.config.ModConfig;
import dev.pvputils.cos.CosLibrary.Cat;
import dev.pvputils.cos.Cosmetics;
import dev.pvputils.fx.PopEffects;
import dev.pvputils.fx.PopEvents;
import dev.pvputils.screen.MainMenuScreen;
import dev.pvputils.sync.Sync;
import dev.pvputils.sync.Team;
import dev.pvputils.totem.TotemPopTracker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.option.Perspective;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.play.EntityDamageS2CPacket;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.util.List;
import java.util.UUID;

/** Zwei Spieler mit der Mod über einen echten Dienst (PVPU_SYNC = Adresse), dazu einer ohne Mod. */
final class SyncTest {
    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static final UUID MATE = UUID.randomUUID(), NOMOD = UUID.randomUUID();
    private static OtherClientPlayerEntity mate, nomod;
    private static ItemStack protect() { ItemStack h = new ItemStack(Items.HEART_OF_THE_SEA); h.set(net.minecraft.component.DataComponentTypes.DEATH_PROTECTION, new ItemStack(Items.TOTEM_OF_UNDYING).get(net.minecraft.component.DataComponentTypes.DEATH_PROTECTION)); return h; }
    private static void ck(String n, boolean ok) { System.out.println("[AUTOTEST] " + n + ": " + (ok ? "OK" : "FEHLER")); }
    private static String http(String path, String body) { try { var b = HttpRequest.newBuilder(URI.create(System.getenv("PVPU_SYNC") + path)); return HTTP.send(body == null ? b.build() : b.POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString()).body(); } catch (Exception e) { return "FEHLER " + e; } }
    private static OtherClientPlayerEntity player(MinecraftClient mc, UUID id, String name, int eid, double x) {
        var p = new OtherClientPlayerEntity(mc.world, new com.mojang.authlib.GameProfile(id, name)); p.setId(eid); double y = mc.player.getY();
        p.refreshPositionAndAngles(mc.player.getX() + x, y, mc.player.getZ() + 5, 160, 0); p.setBodyYaw(160); p.setHeadYaw(160); p.lastBodyYaw = 160; p.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_SWORD)); p.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING)); mc.world.addEntity(p); return p;
    }
    /** Wer tötet: Effekt, der danach läuft */
    private static String kill(MinecraftClient mc, net.minecraft.entity.player.PlayerEntity by, int n) {
        var v = new OtherClientPlayerEntity(mc.world, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "Opfer")); v.setId(991000 + n); v.setPosition(mc.player.getX(), mc.player.getY(), mc.player.getZ() + 6); mc.world.addEntity(v); PopEffects.clear();
        PopEvents.onDamage(new EntityDamageS2CPacket(v, mc.world.getDamageSources().playerAttack(by))); PopEvents.onDeath(v); try { Thread.sleep(45); } catch (InterruptedException ignored) {} PopEvents.tick(mc);
        mc.world.removeEntity(v.getId(), Entity.RemovalReason.DISCARDED); return PopEffects.lastKey();
    }

    private static int status(String p) { try { return HTTP.send(java.net.http.HttpRequest.newBuilder(URI.create(System.getenv("PVPU_SYNC") + p)).build(), java.net.http.HttpResponse.BodyHandlers.discarding()).statusCode(); } catch (Exception e) { return -1; } }

    static void add(MinecraftClient mc, List<CosTest.Shot> l) {
        String url = System.getenv("PVPU_SYNC"); if (url == null) { ck("PVPU_SYNC fehlt", false); return; }
        var file = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("pvputils.json");
        l.add(new CosTest.Shot(null, 200, () -> {
            try { Files.deleteIfExists(file.resolveSibling("pvputils-sync.key")); } catch (Exception ignored) {}
            http("/v1/me", "{\"id\":\"" + MATE + "\",\"key\":\"" + "c".repeat(32) + "\",\"data\":{\"p\":{\"head\":\"kabuto\",\"face\":\"oni\",\"back\":\"phoenix\",\"pet\":\"drache\",\"aura\":\"runen\",\"weapon\":\"frost\",\"totem\":\"herz\",\"skin\":\"kumpel_skin\"},\"s\":{\"head\":110},\"l\":{\"head\":\"tr\",\"back\":\"quatsch\"},\"t\":{\"head\":[0,12,0,0,0,20],\"back\":[1,2],\"pet\":[9999,0,0,0,0,0]},\"k\":{\"style\":\"zug\",\"size\":120}}}");
            ModConfig c = ModConfig.get(); c.popFxSound = false; c.popFxKill = true; c.popFxKillOwn = true; c.popFxKillStyle = "hai"; c.popFxKillWho = 3; Cosmetics.pick(Cat.HEAD, "krone"); Cosmetics.pick(Cat.CAPE, "nebula"); Cosmetics.size(Cat.HEAD, 120); Cosmetics.place(Cat.CAPE, 1, 4);
            System.setProperty("pvputils.syncUrl", url); mc.setScreen(null); mc.options.hudHidden = true; mc.player.setYaw(0); mc.player.setPitch(6); mc.options.setPerspective(Perspective.FIRST_PERSON);
            mate = player(mc, MATE, "Kollege", 990001, 1.6); nomod = player(mc, NOMOD, "OhneMod", 990002, -1.8);
        }));
        l.add(new CosTest.Shot("sync_kollege", 30, () -> {
            var me = mc.player.getUuid(); String all = http("/v1/list", null);
            ck("Status " + Sync.status, Sync.status.startsWith("Verbunden")); ck("Kollege gefunden", Sync.look(MATE) != null && "kabuto".equals(Sync.look(MATE).pick(Cat.HEAD)) && Sync.look(MATE).size(Cat.HEAD) == 110);
            int[] t = Sync.look(MATE).place(Cat.HEAD); ck("Lage vom Kollegen", t != null && t[1] == 12 && t[5] == 20); ck("Kaputte Lage egal", Sync.look(MATE).place(Cat.BACK) == null && Sync.look(MATE).pick(Cat.BACK) != null); ck("Lage höchstens 1 Block", Sync.look(MATE).place(Cat.PET) == null || Sync.look(MATE).place(Cat.PET)[0] <= 64);
            ck("Land vom Kollegen", "tr".equals(Sync.look(MATE).land(Cat.HEAD)) && "de".equals(Sync.look(MATE).land(Cat.BACK)));
            ck("Eigene Lage beim Dienst", all.contains("\"t\":{\"cape\":[0,4,0,0,0,0]}"));
            ck("Skin-Tausch von anderen wird ignoriert", Sync.look(MATE).pick(Cat.SKIN) == null); ck("Ohne Mod nichts", Sync.look(NOMOD) == null && Sync.kill(NOMOD) == null); ck("Eigenes Outfit nicht in der Liste", Sync.look(me) == null);
            ck("Eigenes Outfit beim Dienst", all.contains("\"" + me + "\":{\"p\":{\"head\":\"krone\",\"cape\":\"nebula\"},\"s\":{\"head\":120}") && all.contains("\"style\":\"hai\"")); ck("Keine Namen beim Dienst", !all.contains(mc.player.getName().getString()));
        }));
        l.add(new CosTest.Shot(null, 4, () -> {
            ck("Kollege tötet -> sein Effekt", "zug".equals(kill(mc, mate, 1))); ck("Ich töte -> meiner", "hai".equals(kill(mc, mc.player, 2))); ck("Jemand ohne Mod tötet -> meine Regel (nur meine Kills)", kill(mc, nomod, 3) == null);
            ModConfig c = ModConfig.get(); c.popFxKillWho = 0; ck("Jemand ohne Mod tötet, Kills von allen -> meiner", "hai".equals(kill(mc, nomod, 4))); c.syncKills = false; ck("Schalter aus -> meiner", "hai".equals(kill(mc, mate, 5))); c.syncKills = true; c.popFxKill = false; ck("Eigene Kill-Effekte aus, Kollege tötet -> sein Effekt", "zug".equals(kill(mc, mate, 6))); c.popFxKill = true;
            kill(mc, mate, 7); PopEffects.testAt = .45f;
        }));
        l.add(new CosTest.Shot("sync_kill_kollege", 12, () -> {}));
        if (System.getenv("PVPU_ALT") == null) l.add(new CosTest.Shot(null, 3, () -> {
            // Kollege klickt sich durch Umhänge; und ich mich auch
            java.util.function.BiFunction<java.util.function.BooleanSupplier, Integer, Long> wait = (f, max) -> { long t = System.nanoTime(); while (!f.getAsBoolean() && System.nanoTime() - t < max * 1_000_000L) try { Thread.sleep(5); } catch (InterruptedException ignored) {} return (System.nanoTime() - t) / 1_000_000; };
            for (String k : new String[]{"koi", "wolf", "karte"}) { http("/v1/me", "{\"id\":\"" + MATE + "\",\"key\":\"" + "c".repeat(32) + "\",\"data\":{\"p\":{\"head\":\"kabuto\",\"face\":\"oni\",\"back\":\"phoenix\",\"cape\":\"" + k + "\",\"pet\":\"drache\",\"aura\":\"runen\",\"weapon\":\"frost\",\"totem\":\"herz\"},\"k\":{\"style\":\"zug\",\"size\":120}}}"); long t = wait.apply(() -> Sync.look(MATE) != null && k.equals(Sync.look(MATE).pick(Cat.CAPE)), 1500); ck("Kollege wechselt auf " + k + ", ich sehe es nach " + t + " ms", t < 400); }
            String me = mc.player.getUuid().toString(); for (String k : new String[]{"koi", "aurora", "nebula"}) { Cosmetics.pick(Cat.CAPE, k); for (int i = 0; i < 6; i++) Sync.tick(mc); long t = wait.apply(() -> http("/v1/list", null).contains("\"" + me + "\":{\"p\":{\"head\":\"krone\",\"cape\":\"" + k), 1500); ck("Ich wechsle auf " + k + ", beim Dienst nach " + t + " ms", t < 700); }
        }));
        if (System.getenv("PVPU_ALT") == null) l.add(new CosTest.Shot("sync_emote", 14, () -> {
            java.net.http.WebSocket[] w = new java.net.http.WebSocket[1]; StringBuffer got = new StringBuffer();
            try { w[0] = HTTP.newWebSocketBuilder().buildAsync(URI.create(System.getenv("PVPU_SYNC").replaceFirst("http", "ws") + "/v1/live?emote=1&since=999999"), new java.net.http.WebSocket.Listener() { @Override public java.util.concurrent.CompletionStage<?> onText(java.net.http.WebSocket x, CharSequence d, boolean last) { got.append(d); x.request(1); return null; } }).join();
                String o = dev.pvputils.emote.Emotes.play(mc, dev.pvputils.emote.Emotes.get("griddy")); long t0 = System.nanoTime(); while (!got.toString().contains("\"k\":\"griddy\"") && System.nanoTime() - t0 < 2_000_000_000L) Thread.sleep(5); ck("Mein Emote beim Kollegen nach " + (System.nanoTime() - t0) / 1_000_000 + " ms " + o, got.toString().contains("\"k\":\"griddy\""));
                w[0].sendText("{\"id\":\"" + MATE + "\",\"key\":\"" + "c".repeat(32) + "\",\"emote\":\"floss\"}", true).join(); t0 = System.nanoTime(); while (dev.pvputils.emote.Emotes.of(990001) == null && System.nanoTime() - t0 < 2_000_000_000L) { dev.pvputils.emote.Emotes.tick(mc); Thread.sleep(5); } ck("Emote vom Kollegen nach " + (System.nanoTime() - t0) / 1_000_000 + " ms", dev.pvputils.emote.Emotes.of(990001) != null); w[0].abort(); } catch (Exception e) { ck("Emote " + e, false); }
            dev.pvputils.emote.Emotes.stop(mc); mc.options.setPerspective(Perspective.FIRST_PERSON);
        }));
        String[] ch = new String[1];
        if (System.getenv("PVPU_ALT") == null) l.add(new CosTest.Shot(null, 90, () -> { try {
            // Kollege lädt einen eigenen Umhang hoch, ich auch
            var b = new java.awt.image.BufferedImage(160, 128, 1); var g = b.createGraphics(); g.setColor(new java.awt.Color(0x20C060)); g.fillRect(0, 0, 160, 128); g.setColor(java.awt.Color.WHITE); g.fillOval(16, 30, 48, 48); g.dispose(); var o = new java.io.ByteArrayOutputStream(); javax.imageio.ImageIO.write(b, "png", o); ch[0] = dev.pvputils.cos.Capes.sum(o.toByteArray());
            ck("Umhang vom Kollegen hochgeladen", http("/v1/cape", "{\"id\":\"" + MATE + "\",\"key\":\"" + "c".repeat(32) + "\",\"img\":\"" + java.util.Base64.getEncoder().encodeToString(o.toByteArray()) + "\"}").contains(ch[0])); http("/v1/me", "{\"id\":\"" + MATE + "\",\"key\":\"" + "c".repeat(32) + "\",\"data\":{\"p\":{\"head\":\"kabuto\",\"cape\":\"eigen\"},\"h\":\"" + ch[0] + "\",\"k\":{\"style\":\"zug\",\"size\":120}}}");
            dev.pvputils.cos.Capes.wear(dev.pvputils.cos.Capes.add(List.of(CapeTest.file("sync.png", 400, 640, false)))); mc.player.setYaw(0);
            mate.setYaw(180); mate.setBodyYaw(180); mate.setHeadYaw(180); } catch (Exception e) { e.printStackTrace(); ck("Umhang-Austausch", false); } }));
        if (System.getenv("PVPU_ALT") == null) l.add(new CosTest.Shot("sync_cape", 30, () -> { mate.setBodyYaw(0); mate.setHeadYaw(0); mate.setYaw(0); }));
        if (System.getenv("PVPU_ALT") == null) l.add(new CosTest.Shot(null, 4, () -> { var k = Sync.look(MATE); ck("Umhang vom Kollegen geladen", k != null && ch[0].equals(k.cape) && k.def(Cat.CAPE) != null); String h = dev.pvputils.cos.Capes.hash(); ck("Mein Umhang beim Dienst (" + h + ")", h != null && http("/v1/list", null).contains("\"h\":\"" + h + "\"") && status("/v1/cape/" + h) == 200); ModConfig.get().syncCapes = false; ck("Schalter aus = kein fremder Umhang", k != null && k.def(Cat.CAPE) == null); ModConfig.get().syncCapes = true; dev.pvputils.cos.Capes.delete("sync.png"); Cosmetics.pick(Cat.CAPE, "nebula"); }));
        l.add(new CosTest.Shot("sync_aus", 12, () -> { PopEffects.testAt = -1; PopEffects.clear(); ModConfig.get().syncShow = false; }));
        // Bank-Symbol am Namen: nur bei Leuten mit der Mod
        String[] wo = {"links", "rechts", "ueber", "aus"};
        for (int i = 0; i < 4; i++) { int q = i; l.add(new CosTest.Shot("bank_" + wo[i], 12, () -> { mc.setScreen(null); mc.options.hudHidden = false; mc.options.setPerspective(net.minecraft.client.option.Perspective.FIRST_PERSON); PopEffects.clear(); ModConfig.get().syncBank = q; mate.setYaw(180); mate.setBodyYaw(180); mate.setHeadYaw(180);
            var n = net.minecraft.text.Text.literal("Kollege"); String t = dev.pvputils.sync.Badge.name(mate, n).getString(), o = dev.pvputils.sync.Badge.name(nomod, n).getString(); ck("Bank-Symbol " + wo[q], o.equals("Kollege") && t.equals(q == 0 ? "\uE9F2 Kollege" : q == 1 ? "Kollege \uE9F2" : "Kollege") && dev.pvputils.sync.Badge.above(mate.getId()) == (q == 2) && !dev.pvputils.sync.Badge.above(nomod.getId())); })); }
        l.add(new CosTest.Shot("bank_tab", 12, () -> { ModConfig.get().syncBank = 0; ModConfig.get().hideOnTab = false; try { var h = mc.getNetworkHandler(); for (String[] u : new String[][]{{MATE.toString(), "Kollege"}, {NOMOD.toString(), "OhneMod"}}) { var e = new net.minecraft.client.network.PlayerListEntry(new com.mojang.authlib.GameProfile(java.util.UUID.fromString(u[0]), u[1]), false); var f = h.getClass().getDeclaredField("playerListEntries"); f.setAccessible(true); ((java.util.Map<java.util.UUID, Object>) f.get(h)).put(java.util.UUID.fromString(u[0]), e); var g = h.getClass().getDeclaredField("listedPlayerListEntries"); g.setAccessible(true); ((java.util.Set<Object>) g.get(h)).add(e); } } catch (Exception e) { e.printStackTrace(); ck("Tab", false); } mc.options.playerListKey.setPressed(true); }));
        l.add(new CosTest.Shot("bank_schleicht", 12, () -> { mc.options.playerListKey.setPressed(false); mate.setSneaking(true); mate.setPose(net.minecraft.entity.EntityPose.CROUCHING); }));
        l.add(new CosTest.Shot("bank_unsichtbar", 12, () -> { mate.setSneaking(false); mate.setPose(net.minecraft.entity.EntityPose.STANDING); mate.setInvisible(true); ModConfig.get().syncBank = 2; }));
        l.add(new CosTest.Shot(null, 4, () -> { mate.setInvisible(false); ModConfig.get().syncBank = 0; mc.options.hudHidden = true; }));
        l.add(new CosTest.Shot("sync_schleicht", 12, () -> { ModConfig.get().syncShow = true; mate.setSneaking(true); mate.setPose(net.minecraft.entity.EntityPose.CROUCHING); }));
        l.add(new CosTest.Shot("sync_unsichtbar", 12, () -> { mate.setSneaking(false); mate.setPose(net.minecraft.entity.EntityPose.STANDING); mate.setInvisible(true); }));
        l.add(new CosTest.Shot(null, 130, () -> { mate.setInvisible(false); ModConfig.get().syncShare = false; }));
        l.add(new CosTest.Shot(null, 2, () -> ck("Teilen aus -> beim Dienst gelöscht", !http("/v1/list", null).contains(mc.player.getUuid().toString()))));
        l.add(new CosTest.Shot("sync_menue", 25, () -> { mc.options.hudHidden = false; ModConfig.get().syncShare = true; MainMenuScreen m = new MainMenuScreen(null); mc.setScreen(m); m.testSelectTab(5); m.testSelectSub(1); }));
        // Team-Modus
        String code = "TESTCODE2345";
        l.add(new CosTest.Shot("team_ohne", 25, () -> {
            try { System.setProperty("pvputils.teamHash", java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(("pvputils-team:" + code).getBytes()))); } catch (Exception e) { ck("Hash", false); }
            ModConfig c = ModConfig.get(); ModConfig.save(); ItemStack h = new ItemStack(Items.HEART_OF_THE_SEA), t = new ItemStack(Items.TOTEM_OF_UNDYING);
            h.set(net.minecraft.component.DataComponentTypes.DEATH_PROTECTION, t.get(net.minecraft.component.DataComponentTypes.DEATH_PROTECTION)); ck("Ohne Team: zählt still mit, zeigt es aber nicht", TotemPopTracker.isTotem(h) && !TotemPopTracker.shown(h) && TotemPopTracker.shown(t));
            try { String j = Files.readString(file); ck("Ohne Team: nichts davon in der Datei", !j.contains("totemItem") && !j.contains("heart_of") && j.contains("\"totemEnabled\"")); } catch (Exception e) { ck("Datei", false); }
            MainMenuScreen m = new MainMenuScreen(null); mc.setScreen(m); m.testSelectTab(1); m.testSelectSub(0);
        }));
        l.add(new CosTest.Shot("team_suche_ohne", 12, () -> ((MainMenuScreen) mc.currentScreen).testSearch("server")));
        l.add(new CosTest.Shot("team_mit", 25, () -> {
            ck("Falscher Code", !Team.enter("AAAA-BBBB-CCCC") && !Team.on()); ck("Code mit Strichen und klein", Team.enter("test-code-2345") && Team.on());
            ck("Mit Team: sichtbar", TotemPopTracker.shown(protect()));
            try { String j = Files.readString(file); ck("Mit Team: bleibt gespeichert", j.contains("teamKey")); } catch (Exception e) { ck("Datei", false); }
            String x = ModConfig.exportJson(); ck("Code und Totem nie im Teilen-Code", !x.contains("teamKey") && !x.contains("totemItem") && !x.contains(code)); ModConfig.importJson(x); ck("Nach Einfügen noch Team", Team.on()); ModConfig.reset(); ck("Nach Zurücksetzen noch Team", Team.on()); ModConfig.load(); ck("Nach Neustart noch Team", Team.on());
            MainMenuScreen m = new MainMenuScreen(null); mc.setScreen(m); m.testSelectTab(1); m.testSelectSub(0);
        }));
        l.add(new CosTest.Shot(null, 2, () -> { Team.off(); ck("Team aus", !Team.on()); mc.world.removeEntity(990001, Entity.RemovalReason.DISCARDED); mc.world.removeEntity(990002, Entity.RemovalReason.DISCARDED); }));
    }
}
