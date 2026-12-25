package dev.pvputils.play;

import dev.pvputils.PvpUtilsClient;
import dev.pvputils.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleType;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;

import java.time.LocalTime;

/** Gameplay: Licht, Nebel, Zoom, Zeit, Wetter, Wolken, Partikel, Feuer und Schlag-Animation. Alles nur Optik bei dir. */
public final class Play {
    private Play() {}
    private static ModConfig c() { return ModConfig.get(); }
    public static boolean on() { return c().playEnabled; }
    /** true, solange Minecraft rechnet statt zeichnet: dann gilt das echte Wetter (sonst ginge z. B. der Dreizack falsch) */
    public static boolean ticking;

    // ------------------------------------------------------------ Licht und Sicht

    /** Helligkeit für die Licht-Berechnung; Finsternis und Blindheit bleiben, wie sie sind. */
    public static double gamma(double real) {
        ModConfig c = c(); var p = MinecraftClient.getInstance().player;
        if (!c.playEnabled || !c.playBright || p != null && p.hasStatusEffect(StatusEffects.DARKNESS)) return real;
        return Math.max(real, c.playBrightLevel / 100. * 15);
    }
    public static boolean noFog() { return c().playEnabled && c().playNoFog; }
    public static boolean noEdge() { return noFog() && c().playFogEdge; }
    public static boolean clearWater() { return c().playEnabled && c().playWater; }
    public static float waterDist() { return c().playWaterDist; }

    // ------------------------------------------------------------ Zeit, Wetter, Himmel

    public static long time(long real) {
        ModConfig c = c(); if (!c.playEnabled || c.playTime == 0) return real;
        long day = Math.floorDiv(real, 24000L) * 24000L; // der Tag bleibt, damit die Mondphase stimmt
        if (c.playTime == 1) return day + c.playTimeOfDay * 100L;
        return day + Math.floorMod(LocalTime.now().toSecondOfDay() * 24000L / 86400L - 6000L, 24000L);
    }
    public static float rain(float real) { ModConfig c = c(); return ticking || !c.playEnabled || c.playWeather == 0 ? real : c.playWeather == 1 ? 0 : 1; }
    public static float thunder(float real) { ModConfig c = c(); return ticking || !c.playEnabled || c.playWeather == 0 ? real : c.playWeather == 4 ? 1 : 0; }
    /** 0 = nichts ändern, 1 = Regen, 2 = Schnee */
    public static int precipitation() { ModConfig c = c(); return !c.playEnabled ? 0 : c.playWeather == 3 ? 2 : c.playWeather == 2 || c.playWeather == 4 ? 1 : 0; }

    /** Werte, mit denen Minecraft Nebel, Wolken und Himmel zeichnet. */
    public static Object attribute(EnvironmentAttribute<?> a, Object v) {
        ModConfig c = c(); if (!c.playEnabled) return v;
        if (c.playClouds == 2) {
            if (a == EnvironmentAttributes.CLOUD_HEIGHT_VISUAL) return (float) c.playCloudHeight;
            if (a == EnvironmentAttributes.CLOUD_COLOR_VISUAL) return Math.round(c.playCloudAlpha * 2.55f) << 24 | shade(c.playCloudColor, (Integer) v);
        }
        if (Sky.fog >= 0 && a == EnvironmentAttributes.FOG_COLOR_VISUAL) return 0xFF000000 | Sky.fog;
        return v;
    }
    /** Eigene Farbe, aber nachts so dunkel wie die normalen Wolken. */
    private static int shade(int own, int real) { int m = Math.max(real >> 16 & 255, Math.max(real >> 8 & 255, real & 255)); return (own >> 16 & 255) * m / 255 << 16 | (own >> 8 & 255) * m / 255 << 8 | (own & 255) * m / 255; }
    public static boolean cloudsOff() { return c().playEnabled && c().playClouds == 1; }

    // ------------------------------------------------------------ Zoom

    private static float zoom = 1, wheel = 0; private static long zoomAt;
    public static boolean zooming() { ModConfig c = c(); return c.playEnabled && c.playZoom && PvpUtilsClient.zoomKey != null && PvpUtilsClient.zoomKey.isPressed() && MinecraftClient.getInstance().currentScreen == null; }
    private static float want() { return Math.max(1.2f, Math.min(40, c().playZoomFactor / 10f * (float) Math.pow(1.15, wheel))); }
    public static float fov(float fov) {
        boolean z = zooming(); if (!z) wheel = 0;
        long n = System.nanoTime(); float dt = Math.min(.25f, (n - zoomAt) / 1e9f), to = z ? want() : 1; zoomAt = n;
        if (!c().playZoomSmooth) zoom = to; else { zoom += (to - zoom) * (1 - (float) Math.exp(-dt * 16)); if (Math.abs(zoom - to) < .004f) zoom = to; }
        // Vergrößerung über den Bildwinkel, damit "4x" auch wirklich viermal so groß ist
        return zoom == 1 ? fov : (float) Math.toDegrees(2 * Math.atan(Math.tan(Math.toRadians(fov) / 2) / zoom));
    }
    /** Mausrad beim Zoomen: näher oder weiter. true = verbraucht */
    public static boolean scroll(double d) { if (!zooming() || !c().playZoomScroll || d == 0) return false; float w = wheel + (d > 0 ? 1 : -1), f = c().playZoomFactor / 10f * (float) Math.pow(1.15, w); if (f >= 1.2f && f <= 40) wheel = w; return true; }
    /** Maus-Empfindlichkeit beim Zoomen im selben Verhältnis kleiner (Minecraft rechnet mit der dritten Potenz). */
    public static double sensitivity(double v) { if (zoom <= 1.01f || !c().playZoomSlow) return v; double d = v * .6 + .2; return (Math.cbrt(d * d * d / zoom) - .2) / .6; }
    /** Nur für Tests */
    public static float zoomNow() { return zoom; }

    // ------------------------------------------------------------ Partikel

    private static final java.util.Random RND = new java.util.Random();
    /** false = diesen Partikel nicht zeigen */
    public static boolean particle(ParticleType<?> t) {
        ModConfig c = c(); if (!c.playEnabled) return true;
        if (c.playHideExplosion && (t == ParticleTypes.EXPLOSION || t == ParticleTypes.EXPLOSION_EMITTER)) return false;
        if (c.playHideTotem && t == ParticleTypes.TOTEM_OF_UNDYING) return false;
        if (c.playHideCrit && crit(t)) return false;
        if (c.playHidePotion && (t == ParticleTypes.ENTITY_EFFECT || t == ParticleTypes.EFFECT || t == ParticleTypes.INSTANT_EFFECT || t == ParticleTypes.WITCH)) return false;
        if (c.playHideBlock && (t == ParticleTypes.BLOCK || t == ParticleTypes.BLOCK_CRUMBLE || t == ParticleTypes.ITEM)) return false;
        if (c.playHideFirework && (t == ParticleTypes.FIREWORK || t == ParticleTypes.FLASH)) return false;
        return c.playParticles >= 100 || RND.nextInt(100) < c.playParticles;
    }
    public static boolean crit(ParticleType<?> t) { return t == ParticleTypes.CRIT || t == ParticleTypes.ENCHANTED_HIT; }
    /** So viele zusätzliche Partikel bei Crits */
    public static int extra(ParticleType<?> t) { return c().playEnabled && crit(t) ? c().playCrits - 1 : 0; }
    public static float jitter() { return (RND.nextFloat() - .5f) * .5f; }

    // ------------------------------------------------------------ Feuer und Schlag

    /** So weit rutscht das Feuer im Bild nach unten (0 = normal). */
    public static float fireDown() { return c().playEnabled ? (100 - c().playFire) / 100f * .55f : 0; }
    public static float fireAlpha() { return c().playEnabled ? c().playFireAlpha / 100f : 1; }
    public static int swing(int real) { ModConfig c = c(); return c.playEnabled && c.playSwing ? c.playSwingTicks : real; }
    public static boolean still() { ModConfig c = c(); return c.playEnabled && c.playSwing && c.playSwingStill; }

    // ------------------------------------------------------------ Totem-Animation nach einem Pop

    /** Dauer in Ticks; gilt ab dem nächsten Pop. */
    private static int animTicks = 40;
    public static int popTicks() { return c().totemAnim ? c().totemAnimTime * 2 : 40; }
    public static int popStart() { return animTicks = popTicks(); }
    public static int popLength() { return animTicks; }
    public static float popSize() { return c().totemAnimSize / 100f; }
    public static float popSpin() { return c().totemAnimSpin / 100f; }
    public static float popHeight() { return c().totemAnimHeight / 100f; }
    public static boolean popOff() { return !c().totemAnim; }
    public static int popParticles() { return c().totemAnimParticles * 2; }
}
