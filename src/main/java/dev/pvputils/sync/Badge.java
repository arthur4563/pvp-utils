package dev.pvputils.sync;

import dev.pvputils.config.ModConfig;
import dev.pvputils.ui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.UUID;

/** Bank-Symbol am Namen von allen, die die Mod haben und ihr Outfit teilen. */
public final class Badge {
    private Badge() {}
    public static final int LEFT = 0, RIGHT = 1, ABOVE = 2, OFF = 3;
    private static final Text[] ICON = new Text[7];
    /** Bild passend zur GUI-Größe; Namen in der Welt nehmen das 4-fache. */
    private static Text icon(int n) {
        if (ICON[n] == null) ICON[n] = Text.literal("\uE9F2").setStyle(Style.EMPTY.withFont(new StyleSpriteSource.Font(Identifier.of("pvputils", "bank" + n))).withColor(0xFFFFFF).withShadowColor(0).withBold(false).withItalic(false).withObfuscated(false).withUnderline(false).withStrikethrough(false));
        return ICON[n];
    }
    public static Text world() { return icon(4); }
    private static int mode() { return ModConfig.get().syncBank; }

    /** Hat dieser Spieler die Mod? Man selbst zählt, wenn man teilt. */
    public static boolean has(UUID id) {
        if (id == null || mode() == OFF) return false; MinecraftClient mc = MinecraftClient.getInstance();
        return mc.player != null && id.equals(mc.player.getUuid()) ? ModConfig.get().syncShare : Sync.known(id);
    }
    private static Text join(Text name, Text icon) {
        MutableText t = Text.empty(); return mode() == RIGHT ? t.append(name).append(" ").append(icon) : t.append(icon).append(" ").append(name);
    }
    /** Namensschild in der Welt; „über dem Namen“ kommt als eigene Zeile. */
    public static Text name(PlayerEntity p, Text name) { return name == null || mode() == ABOVE || !has(p.getUuid()) ? name : join(name, world()); }
    /** Spielerliste (Tab); „über“ geht dort nicht, also links. */
    public static Text tab(UUID id, Text name) { return name == null || !ModConfig.get().syncBankTab || !has(id) ? name : join(name, icon(Math.max(1, Math.min(6, Math.round(Ui.guiScale()))))); }
    /** Braucht der Spieler mit dieser Nummer eine eigene Zeile über dem Namen? */
    public static boolean above(int entity) {
        if (mode() != ABOVE) return false; MinecraftClient mc = MinecraftClient.getInstance();
        return mc.world != null && mc.world.getEntityById(entity) instanceof PlayerEntity p && has(p.getUuid());
    }
}
