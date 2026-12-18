package dev.pvputils.share;

import dev.pvputils.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.toast.SystemToast;
import net.minecraft.text.Text;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** Einstellungen als kurzen Code kopieren / einfügen ("PVPU1:…"). */
public final class ShareCode {
    private ShareCode() {}

    public static final String PREFIX = "PVPU1:";
    /** Einstellungen vor dem letzten Einfügen (für "Rückgängig"). */
    private static String backup;

    public static String export() {
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            try (GZIPOutputStream gz = new GZIPOutputStream(bos)) { gz.write(ModConfig.exportJson().getBytes(StandardCharsets.UTF_8)); }
            return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(bos.toByteArray());
        } catch (Exception e) {
            return null;
        }
    }

    /** Liest einen Code; null = ungültig. */
    public static String decode(String code) {
        if (code == null) return null;
        String s = code.replaceAll("\\s", "");
        int i = s.indexOf(PREFIX);
        if (i < 0) return null;
        s = s.substring(i + PREFIX.length());
        try (InputStream in = new GZIPInputStream(new ByteArrayInputStream(Base64.getUrlDecoder().decode(s)))) {
            byte[] data = in.readNBytes(512 * 1024);
            return new String(data, StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null;
        }
    }

    public static void copyToClipboard() {
        MinecraftClient mc = MinecraftClient.getInstance();
        String code = export();
        if (code == null) { toast("Kopieren fehlgeschlagen", ""); return; }
        mc.keyboard.setClipboard(code);
        toast("Code kopiert", code.length() + " Zeichen – an Freunde schicken");
    }

    public static void pasteFromClipboard() {
        MinecraftClient mc = MinecraftClient.getInstance();
        String json = decode(mc.keyboard.getClipboard());
        if (json == null) { toast("Kein gültiger Code", "Erst einen PVPU1-Code kopieren"); return; }
        String before = ModConfig.exportJson();
        if (!ModConfig.importJson(json)) { toast("Code beschädigt", "Nichts geändert"); return; }
        backup = before;
        toast("Einstellungen übernommen", "Rückgängig im Menü möglich");
    }

    public static boolean canUndo() { return backup != null; }

    public static void undo() {
        if (backup == null) return;
        ModConfig.importJson(backup);
        backup = null;
        toast("Rückgängig gemacht", "Alte Einstellungen wieder da");
    }

    private static void toast(String title, String text) {
        MinecraftClient mc = MinecraftClient.getInstance();
        SystemToast.add(mc.getToastManager(), SystemToast.Type.PERIODIC_NOTIFICATION, Text.literal(title), Text.literal(text));
    }
}
