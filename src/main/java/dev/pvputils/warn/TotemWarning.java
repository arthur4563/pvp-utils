package dev.pvputils.warn;

import dev.pvputils.config.ModConfig;
import dev.pvputils.totem.TotemPopTracker;
import dev.pvputils.ui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

/** Warnt groß auf dem Bildschirm, wenn kein Totem in der Offhand ist. */
public final class TotemWarning {
    private TotemWarning() {}

    public static final String[] SOUNDS = {"Glocke", "Bass", "Amboss", "Pling"};

    private static boolean active;
    private static boolean everHeld;
    private static long lastSoundMs;
    private static int invCount;

    public static boolean isActive() { return active; }

    /** Unterkante der zuletzt gezeichneten Warnung (für die Rüstungs-Warnung darunter). */
    public static int lastBottom = -1;

    public static void reset() { active = false; everHeld = false; lastSoundMs = 0; }

    public static void tick(MinecraftClient mc) {
        ModConfig c = ModConfig.get();
        ClientPlayerEntity p = mc.player;
        if (!c.warnEnabled || p == null || mc.world == null || !p.isAlive() || p.isSpectator() || p.isCreative()) {
            active = false;
            return;
        }
        boolean held = TotemPopTracker.isTotem(p.getOffHandStack()) || (c.warnMainHand && TotemPopTracker.isTotem(p.getMainHandStack()));
        invCount = 0;
        var inv = p.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            if (TotemPopTracker.isTotem(s)) invCount += s.getCount();
        }
        if (held) everHeld = true;
        boolean warn = !held;
        if (warn && c.warnOnlyAfterHeld && !everHeld) warn = false;
        if (warn && c.warnOnlyEnemies && !enemyNear(mc, p, c.warnEnemyRange)) warn = false;

        long now = System.currentTimeMillis();
        if (warn && c.warnSound && c.warnSoundVolume > 0) {
            boolean first = !active;
            boolean repeat = c.warnRepeat > 0 && now - lastSoundMs >= c.warnRepeat * 1000L;
            if (first || repeat) {
                playSound(c);
                lastSoundMs = now;
            }
        }
        active = warn;
    }

    private static boolean enemyNear(MinecraftClient mc, ClientPlayerEntity self, int range) {
        double r2 = (double) range * range;
        for (PlayerEntity o : mc.world.getPlayers()) {
            if (o == self || o.isSpectator() || !o.isAlive()) continue;
            if (o.squaredDistanceTo(self) <= r2) return true;
        }
        return false;
    }

    public static void playSound(ModConfig c) { playSound(c.warnSoundType, c.warnSoundVolume); }

    public static void playSound(int type, int volume) {
        SoundEvent ev;
        float pitch;
        switch (type) {
            case 1 -> { ev = SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(); pitch = 0.7f; }
            case 2 -> { ev = SoundEvents.BLOCK_ANVIL_LAND; pitch = 1.4f; }
            case 3 -> { ev = SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(); pitch = 0.6f; }
            default -> { ev = SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(); pitch = 1.2f; }
        }
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.ui(ev, pitch, volume / 100f));
    }

    public static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        lastBottom = -1;
        if (!active || mc.options.hudHidden) return;
        ModConfig c = ModConfig.get();
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        if (c.warnVignette) drawVignette(ctx, 0, 0, w, h, c.warnColor, pulse(c));
        lastBottom = draw(ctx, mc.textRenderer, w / 2, h * c.warnHeight / 100, c, invCount, pulse(c));
    }

    /** 0.35 … 1.0, pulsiert wenn Blinken an ist. */
    public static float pulse(ModConfig c) { return pulse(c.warnBlink); }

    public static float pulse(boolean blink) {
        if (!blink) return 1f;
        double t = (System.currentTimeMillis() % 800) / 800.0;
        return (float) (0.35 + 0.65 * (0.5 + 0.5 * Math.cos(t * Math.PI * 2)));
    }

    /** Zeichnet Text + Zähler zentriert um (cx, y). Auch für die Menü-Vorschau. */
    public static int draw(DrawContext ctx, TextRenderer tr, int cx, int y, ModConfig c, int count, float alpha) {
        float scale = Ui.crisp(c.warnSize / 100f);
        drawBig(ctx, tr, cx, y, c.warnText.isBlank() ? "KEIN TOTEM!" : c.warnText, c.warnColor, c.warnSize, alpha);
        if (c.warnShowCount) {
            String sub = count > 0 ? "Noch " + count + " im Inventar – Offhand füllen!" : "Keine Totems mehr!";
            int sy = y + Math.round(9 * scale) + 4;
            ctx.drawText(tr, sub, cx - tr.getWidth(sub) / 2, sy, count > 0 ? Ui.GOLD : Ui.RED, true);
            return sy + 9;
        }
        return y + Math.round(9 * scale);
    }

    /** Großer, zentrierter Text. Gibt die Unterkante zurück. */
    public static int drawBig(DrawContext ctx, TextRenderer tr, int cx, int y, String raw, int rgb, int sizePct, float alpha) {
        float scale = Ui.crisp(sizePct / 100f);
        String text = raw.replace('&', '§');
        int a = Math.max(20, Math.round(alpha * 255));
        int color = (a << 24) | (rgb & 0xFFFFFF);
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(Ui.snap(cx - tr.getWidth(text) * scale / 2f), Ui.snap(y));
        ctx.getMatrices().scale(scale, scale);
        ctx.drawText(tr, text, 0, 0, color, true);
        ctx.getMatrices().popMatrix();
        return y + Math.round(9 * scale);
    }

    /** Roter Rand um den Bildschirm. */
    public static void drawVignette(DrawContext ctx, int x, int y, int w, int h, int color, float alpha) {
        int rgb = color & 0xFFFFFF;
        int size = Math.max(8, Math.min(w, h) / 8);
        int steps = 12;
        for (int i = 0; i < steps; i++) {
            float f = 1 - i / (float) steps;
            int a = Math.round(alpha * 150 * f * f);
            int col = (Math.min(255, a) << 24) | rgb;
            int o = i * size / steps, n = (i + 1) * size / steps;
            ctx.fill(x + o, y + o, x + w - o, y + n, col);           // oben
            ctx.fill(x + o, y + h - n, x + w - o, y + h - o, col);   // unten
            ctx.fill(x + o, y + n, x + n, y + h - n, col);           // links
            ctx.fill(x + w - n, y + n, x + w - o, y + h - n, col);   // rechts
        }
    }
}
