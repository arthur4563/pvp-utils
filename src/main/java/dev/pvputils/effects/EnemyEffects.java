package dev.pvputils.effects;

import dev.pvputils.config.ModConfig;
import dev.pvputils.mixin.LivingEntityAccessor;
import dev.pvputils.ui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.TintedParticleEffect;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;

import java.util.*;

/**
 * Erkennt Effekte anderer Spieler über die Farbe ihrer Trank-Partikel.
 * Der Server schickt die Partikel-Farben an alle Spieler in der Nähe; Stufe und Dauer sieht man so nicht.
 */
public final class EnemyEffects {
    private EnemyEffects() {}

    /** Die "wichtigen" Effekte für PvP, in dieser Reihenfolge. */
    private static final List<RegistryEntry<StatusEffect>> IMPORTANT = List.of(
            StatusEffects.STRENGTH, StatusEffects.SPEED, StatusEffects.RESISTANCE, StatusEffects.FIRE_RESISTANCE,
            StatusEffects.REGENERATION, StatusEffects.ABSORPTION, StatusEffects.INVISIBILITY, StatusEffects.SLOW_FALLING,
            StatusEffects.JUMP_BOOST, StatusEffects.WEAKNESS, StatusEffects.SLOWNESS, StatusEffects.POISON, StatusEffects.WITHER);

    private static Map<Integer, RegistryEntry<StatusEffect>> byColor;

    private static Map<Integer, RegistryEntry<StatusEffect>> colors() {
        if (byColor == null) {
            byColor = new HashMap<>();
            for (RegistryEntry<StatusEffect> e : IMPORTANT) byColor.putIfAbsent(e.value().getColor() & 0xFFFFFF, e);
            for (StatusEffect s : Registries.STATUS_EFFECT) {
                byColor.putIfAbsent(s.getColor() & 0xFFFFFF, Registries.STATUS_EFFECT.getEntry(s));
            }
        }
        return byColor;
    }

    public static List<RegistryEntry<StatusEffect>> of(LivingEntity e) {
        List<ParticleEffect> list;
        try {
            list = e.getDataTracker().get(LivingEntityAccessor.pvputils$swirls());
        } catch (Exception ex) {
            return List.of();
        }
        if (list == null || list.isEmpty()) return List.of();
        boolean all = ModConfig.get().effShowAll;
        Set<RegistryEntry<StatusEffect>> found = new LinkedHashSet<>();
        for (ParticleEffect p : list) {
            if (!(p instanceof TintedParticleEffect t)) continue;
            int rgb = (Math.round(t.getRed() * 255) << 16) | (Math.round(t.getGreen() * 255) << 8) | Math.round(t.getBlue() * 255);
            RegistryEntry<StatusEffect> eff = match(rgb);
            if (eff != null && (all || IMPORTANT.contains(eff))) found.add(eff);
        }
        List<RegistryEntry<StatusEffect>> out = new ArrayList<>(found);
        out.sort(Comparator.comparingInt(x -> { int i = IMPORTANT.indexOf(x); return i < 0 ? 99 : i; }));
        return out;
    }

    private static RegistryEntry<StatusEffect> match(int rgb) {
        RegistryEntry<StatusEffect> exact = colors().get(rgb);
        if (exact != null) return exact;
        // Rundungsfehler abfangen
        RegistryEntry<StatusEffect> best = null;
        int bestD = 10;
        for (var en : colors().entrySet()) {
            int c = en.getKey();
            int d = Math.abs(((c >> 16) & 255) - ((rgb >> 16) & 255)) + Math.abs(((c >> 8) & 255) - ((rgb >> 8) & 255)) + Math.abs((c & 255) - (rgb & 255));
            if (d < bestD) { bestD = d; best = en.getValue(); }
        }
        return best;
    }

    public static String symbol(RegistryEntry<StatusEffect> e) {
        if (e == StatusEffects.STRENGTH) return "⚔";
        if (e == StatusEffects.SPEED) return "⚡";
        if (e == StatusEffects.RESISTANCE) return "⛨";
        if (e == StatusEffects.FIRE_RESISTANCE) return "♨";
        if (e == StatusEffects.REGENERATION) return "✚";
        if (e == StatusEffects.ABSORPTION) return "❤";
        if (e == StatusEffects.INVISIBILITY) return "◌";
        if (e == StatusEffects.SLOW_FALLING) return "☁";
        if (e == StatusEffects.JUMP_BOOST) return "⇑";
        if (e == StatusEffects.WEAKNESS) return "↓";
        if (e == StatusEffects.SLOWNESS) return "⌛";
        if (e == StatusEffects.POISON || e == StatusEffects.WITHER) return "☠";
        return "●";
    }

    public static int displayColor(RegistryEntry<StatusEffect> e) {
        return Ui.brighten(0xFF000000 | e.value().getColor(), 0.25f);
    }

    public static Text nametagSuffix(PlayerEntity p) {
        ModConfig c = ModConfig.get();
        if (!c.effEnabled || !c.effNametag) return null;
        MinecraftClient mcl = MinecraftClient.getInstance();
        if (mcl.player != null && p.distanceTo(mcl.player) > c.effRange) return null;
        List<RegistryEntry<StatusEffect>> list = of(p);
        if (list.isEmpty()) return null;
        MutableText t = Text.literal(" ");
        for (RegistryEntry<StatusEffect> e : list) {
            t.append(Text.literal(symbol(e)).setStyle(Style.EMPTY.withColor(TextColor.fromRgb(displayColor(e) & 0xFFFFFF))));
        }
        return t;
    }

    // ------------------------------------------------------------------ HUD

    public record Row(String name, List<RegistryEntry<StatusEffect>> effects, int distance) {}

    public static List<Row> nearby() {
        MinecraftClient mc = MinecraftClient.getInstance();
        ModConfig c = ModConfig.get();
        List<Row> rows = new ArrayList<>();
        if (mc.world == null || mc.player == null) return rows;
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player || p.isSpectator()) continue;
            double d = p.distanceTo(mc.player);
            if (d > c.effRange) continue;
            List<RegistryEntry<StatusEffect>> e = of(p);
            if (e.isEmpty()) continue;
            rows.add(new Row(p.getName().getString(), e, (int) Math.round(d)));
        }
        rows.sort(Comparator.comparingInt(Row::distance));
        if (rows.size() > c.effHudMax) rows = new ArrayList<>(rows.subList(0, c.effHudMax));
        return rows;
    }

    public static int width(TextRenderer tr, List<Row> rows) {
        int w = tr.getWidth("GEGNER-EFFEKTE") + 12;
        for (Row r : rows) w = Math.max(w, tr.getWidth(r.name) + 18 + r.effects.size() * 11 + tr.getWidth(r.distance + "m") + 4);
        return w;
    }

    public static int height(int rows) { return 18 + Math.max(1, rows) * 12 + 2; }

    public static int x(int screenW, int w) {
        int x = ModConfig.get().effHudX;
        return x < 0 ? screenW - w - 6 : Math.min(x, screenW - w);
    }

    /** Breiteste Breite dieser Sitzung: die Liste wird nie schmaler, damit sie nicht hin und her springt. */
    public static int stickyW;

    public static void draw(DrawContext ctx, TextRenderer tr, int x, int y, List<Row> rows, ModConfig c) { draw(ctx, tr, x, y, rows, c, 0); }

    public static void draw(DrawContext ctx, TextRenderer tr, int x, int y, List<Row> rows, ModConfig c, int minW) {
        int w = Math.max(width(tr, rows), minW), h = height(rows.size());
        int bg = Ui.withAlpha(0x131418, Math.round(c.hudBackground * 2.55f));
        Ui.box(ctx, x, y, w, h, bg, Ui.withAlpha(0x25272D, Math.max(40, Math.round(c.hudBackground * 2.55f))));
        ctx.drawText(tr, "GEGNER-EFFEKTE", x + 6, y + 6, Ui.accent(), c.hudTextShadow);
        int yy = y + 18;
        if (rows.isEmpty()) ctx.drawText(tr, "keine", x + 6, yy + 1, Ui.MUTED, c.hudTextShadow);
        for (Row r : rows) {
            ctx.drawText(tr, r.name, x + 6, yy + 1, Ui.TEXT, c.hudTextShadow);
            int ix = x + 6 + tr.getWidth(r.name) + 6;
            for (RegistryEntry<StatusEffect> e : r.effects) {
                ctx.drawGuiTexture(RenderPipelines.GUI_TEXTURED, InGameHud.getEffectTexture(e), ix, yy, 10, 10);
                ix += 11;
            }
            String d = r.distance + "m";
            ctx.drawText(tr, d, x + w - tr.getWidth(d) - 6, yy + 1, Ui.MUTED, c.hudTextShadow);
            yy += 12;
        }
    }

    public static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ModConfig c = ModConfig.get();
        if (!c.effEnabled || !c.effHud || mc.options.hudHidden) return;
        List<Row> rows = nearby();
        if (rows.isEmpty()) return;
        int w = Math.max(width(mc.textRenderer, rows), stickyW);
        stickyW = w;
        float sc = Ui.crisp(c.effHudScale / 100f);
        int x = x(ctx.getScaledWindowWidth(), Math.round(w * sc));
        Ui.scaled(ctx, x, c.effHudY, sc, () -> draw(ctx, mc.textRenderer, 0, 0, rows, c, w));
    }

    public static List<Row> demo() {
        return List.of(new Row("xyzoom", List.of(StatusEffects.STRENGTH, StatusEffects.SPEED, StatusEffects.FIRE_RESISTANCE), 6),
                new Row("Steve123", List.of(StatusEffects.REGENERATION, StatusEffects.ABSORPTION), 14));
    }
}
