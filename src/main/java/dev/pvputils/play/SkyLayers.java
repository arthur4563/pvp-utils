package dev.pvputils.play;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;

/** Zeichenarten für den Himmel: ohne Nebel, hinter allem anderen. */
final class SkyLayers {
    private SkyLayers() {}
    private static final Map<String, RenderLayer> MADE = new HashMap<>();
    private static RenderPipeline.Builder base(String n) {
        return RenderPipeline.builder().withLocation(Identifier.of("pvputils", "pipeline/" + n)).withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER).withUniform("Projection", UniformType.UNIFORM_BUFFER).withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST).withDepthWrite(false).withCull(false);
    }
    /** Nur Farben, deckend */
    static RenderLayer color() { return MADE.computeIfAbsent("color", k -> RenderLayer.of("pvputils_sky", RenderSetup.builder(base("sky").withVertexShader("core/position_color").withFragmentShader("core/position_color").withVertexFormat(VertexFormats.POSITION_COLOR, VertexFormat.DrawMode.QUADS).build()).build())); }
    /** Farben, die Licht dazugeben (Nordlicht) */
    static RenderLayer glow() { return MADE.computeIfAbsent("glow", k -> RenderLayer.of("pvputils_sky_glow", RenderSetup.builder(base("sky_glow").withVertexShader("core/position_color").withFragmentShader("core/position_color").withBlend(BlendFunction.LIGHTNING).withVertexFormat(VertexFormats.POSITION_COLOR, VertexFormat.DrawMode.QUADS).build()).build())); }
    private static RenderPipeline tex, texGlow;
    /** Bild; light = gibt Licht dazu statt zu überdecken */
    static RenderLayer image(Identifier id, boolean light) {
        return MADE.computeIfAbsent(id + "/" + light, k -> {
            if (tex == null) {
                tex = base("sky_tex").withVertexShader("core/position_tex_color").withFragmentShader("core/position_tex_color").withSampler("Sampler0").withBlend(BlendFunction.TRANSLUCENT).withVertexFormat(VertexFormats.POSITION_TEXTURE_COLOR, VertexFormat.DrawMode.QUADS).build();
                texGlow = base("sky_tex_glow").withVertexShader("core/position_tex_color").withFragmentShader("core/position_tex_color").withSampler("Sampler0").withBlend(BlendFunction.LIGHTNING).withVertexFormat(VertexFormats.POSITION_TEXTURE_COLOR, VertexFormat.DrawMode.QUADS).build();
            }
            return RenderLayer.of("pvputils_sky_image", RenderSetup.builder(light ? texGlow : tex).texture("Sampler0", id, () -> RenderSystem.getSamplerCache().get(AddressMode.REPEAT, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR, false)).build());
        });
    }
    static void forget(Identifier id) { MADE.remove(id + "/true"); MADE.remove(id + "/false"); }
}
