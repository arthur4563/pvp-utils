package dev.pvputils.tp;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Eigene Farb-Styles: 24 Farben in 6 Arten, live aus den normalen Texturen berechnet (für jede Kategorie, ohne Dateien). */
public final class TpPresets {
    private static final Object[][] COLORS = {{"Rot", 0xEF2B2D}, {"Rubin", 0xB3123F}, {"Koralle", 0xFF6F61}, {"Orange", 0xFF8A1F}, {"Bernstein", 0xFFB020}, {"Gold", 0xF2C230}, {"Gelb", 0xFFE833},
            {"Limette", 0xA6E22E}, {"Grün", 0x2FBF4A}, {"Smaragd", 0x10B981}, {"Mint", 0x7DF0C0}, {"Türkis", 0x14C8C0}, {"Cyan", 0x22D3EE}, {"Himmelblau", 0x5AB4FF}, {"Blau", 0x2F6BFF}, {"Indigo", 0x4F46E5},
            {"Lila", 0x8B5CF6}, {"Lavendel", 0xB9A2FF}, {"Magenta", 0xD927D9}, {"Pink", 0xFF4FA3}, {"Sakura", 0xFFB3CF}, {"Weiß", 0xF5F5FA}, {"Silber", 0xAEB6C2}, {"Schwarz", 0x34343C}};
    public static final String[] KINDS = {"", " Pastell", " Neon", " Dunkel", " Zweiton", " Hauch"};
    private static final Map<String, TpCat> ALL = new LinkedHashMap<>();
    private static final Map<String, String> NAMES = new LinkedHashMap<>();

    static {
        for (int k = 0; k < KINDS.length; k++) for (Object[] c : COLORS) {
            int rgb = (Integer) c[1];
            float[] h = java.awt.Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, null);
            TpCat t = new TpCat();
            switch (k) {
                case 0 -> { t.tint = rgb; t.tintAmt = 88; }
                case 1 -> { t.tint = mix(rgb, 0xFFFFFF, 0.45f); t.tintAmt = 85; t.contrast = 80; t.bright = 130; }
                case 2 -> { t.duo = true; t.duoDark = hsb(h[0], Math.min(1, h[1] * 1.2f), h[2] * 0.22f); t.duoLight = hsb(h[0], h[1] * 0.75f, 1f); t.contrast = 165; t.bright = 115; }
                case 3 -> { t.duo = true; t.duoDark = 0x050507; t.duoLight = mix(rgb, 0x000000, 0.25f); t.contrast = 120; }
                case 4 -> { t.duo = true; t.duoDark = hsb(h[0] + 0.12f, Math.min(1, h[1] * 1.1f), h[2] * 0.45f); t.duoLight = hsb(h[0] - 0.05f, h[1] * 0.6f, Math.min(1, h[2] * 1.15f)); t.contrast = 125; }
                default -> { t.tint = rgb; t.tintAmt = 40; }
            }
            String id = "farbe:" + k + ":" + ((String) c[0]).toLowerCase(java.util.Locale.ROOT);
            ALL.put(id, t); NAMES.put(id, c[0] + KINDS[k]);
        }
    }

    private TpPresets() {}

    public static TpCat get(String id) { return ALL.get(id); }
    public static String name(String id) { return NAMES.get(id); }
    public static List<String> ids() { return new ArrayList<>(ALL.keySet()); }
    public static boolean anyName(String q) { return NAMES.values().stream().anyMatch(n -> n.toLowerCase(java.util.Locale.ROOT).contains(q)); }

    private static int hsb(float h, float s, float b) { return java.awt.Color.HSBtoRGB(h, s, b) & 0xFFFFFF; }
    private static int mix(int a, int b, float t) {
        int o = 0;
        for (int s = 16; s >= 0; s -= 8) o |= Math.round((a >> s & 255) * (1 - t) + (b >> s & 255) * t) << s;
        return o;
    }
}
