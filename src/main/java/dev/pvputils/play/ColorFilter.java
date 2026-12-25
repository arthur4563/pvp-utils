package dev.pvputils.play;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.pvputils.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.PostEffectPipeline;
import net.minecraft.client.gl.PostEffectProcessor;
import net.minecraft.client.render.DefaultFramebufferSet;
import net.minecraft.client.render.ProjectionMatrix2;
import net.minecraft.client.util.memory.ObjectAllocator;
import net.minecraft.util.Identifier;

import java.util.Locale;

/** Farben: Sättigung, Helligkeit und warm/kalt über das fertige Spielbild (nicht über Menüs und HUD). */
public final class ColorFilter {
    private ColorFilter() {}
    private static String key = ""; private static PostEffectProcessor fx; private static ProjectionMatrix2 proj; private static boolean broken;

    /** Was mit Rot, Grün und Blau passiert (3x3), schon ohne die feste Sättigung 1,8 aus Minecrafts Shader. */
    static double[][] matrix(double sat, double lum, double warm) {
        double[] g = {.3, .59, .11}, k = {lum * (1 + warm * .28), lum * (1 + warm * .04), lum * (1 - warm * .28)}; double s = sat / 1.8; double[][] m = new double[3][3];
        // Farb-Verstärkung zuerst, dann Sättigung: S(s) * diag(k)
        for (int r = 0; r < 3; r++) for (int c = 0; c < 3; c++) m[r][c] = ((r == c ? s : 0) + (1 - s) * g[c]) * k[c];
        return m;
    }

    public static void render(ObjectAllocator pool) {
        ModConfig c = ModConfig.get();
        if (!c.playEnabled || !c.playColors || broken || c.playSat == 100 && c.playLum == 100 && c.playWarm == 0) return;
        MinecraftClient mc = MinecraftClient.getInstance(); String k = c.playSat + "/" + c.playLum + "/" + c.playWarm;
        try {
            if (fx == null || !k.equals(key)) {
                double[][] m = matrix(c.playSat / 100., c.playLum / 100., c.playWarm / 50.); String[] v = new String[3]; for (int i = 0; i < 3; i++) v[i] = String.format(Locale.ROOT, "[%.5f,%.5f,%.5f]", m[i][0], m[i][1], m[i][2]);
                PostEffectPipeline p = PostEffectPipeline.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("""
                    {"targets":{"swap":{}},"passes":[{"vertex_shader":"minecraft:core/screenquad","fragment_shader":"minecraft:post/color_convolve","inputs":[{"sampler_name":"In","target":"minecraft:main"}],"output":"swap",
                    "uniforms":{"ColorConfig":[{"name":"RedMatrix","type":"vec3","value":%s},{"name":"GreenMatrix","type":"vec3","value":%s},{"name":"BlueMatrix","type":"vec3","value":%s}]}},
                    {"vertex_shader":"minecraft:core/screenquad","fragment_shader":"minecraft:post/blit","inputs":[{"sampler_name":"In","target":"swap"}],"output":"minecraft:main","uniforms":{"BlitConfig":[{"name":"ColorModulate","type":"vec4","value":[1.0,1.0,1.0,1.0]}]}}]}""".formatted(v[0], v[1], v[2]))).getOrThrow();
                if (proj == null) proj = new ProjectionMatrix2("pvputils colors", .1f, 1000, false);
                PostEffectProcessor old = fx; fx = PostEffectProcessor.parseEffect(p, mc.getTextureManager(), DefaultFramebufferSet.MAIN_ONLY, Identifier.of("pvputils", "colors"), proj); key = k; if (old != null) old.close();
            }
            fx.render(mc.getFramebuffer(), pool);
        } catch (Throwable t) { broken = true; System.out.println("[BankPvP] Farbfilter geht hier nicht: " + t); }
    }
}
