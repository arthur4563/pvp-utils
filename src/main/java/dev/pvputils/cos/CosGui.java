package dev.pvputils.cos;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.SpecialGuiElementRenderer;
import net.minecraft.client.gui.render.state.special.SpecialGuiElementRenderState;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;

import java.util.List;

/** Zeichnet Cosmetics als echtes 3D-Bild (mit Tiefe und Licht) in ein Feld im Menü. */
public final class CosGui extends SpecialGuiElementRenderer<CosGui.State> {
    /** (ox, oy) = Nullpunkt der Figur von der Feld-Mitte aus, scale = Bildschirm-Pixel pro Skin-Pixel */
    public record State(List<Cos.Q> quads, int x1, int y1, int x2, int y2, float scale, float ox, float oy, ScreenRect scissorArea, ScreenRect bounds) implements SpecialGuiElementRenderState {}

    public CosGui(VertexConsumerProvider.Immediate v) { super(v); }
    @Override public Class<State> getElementClass() { return State.class; }
    @Override protected String getName() { return "pvputils cosmetic"; }
    @Override protected float getYOffset(int height, int scale) { return height / 2f; }

    @Override protected void render(State s, MatrixStack ms) {
        MinecraftClient.getInstance().gameRenderer.getDiffuseLighting().setShaderLights(DiffuseLighting.Type.ENTITY_IN_UI);
        ms.translate(s.ox / s.scale, s.oy / s.scale, 0); ms.scale(1, -1, -1);
        CosRender.draw(s.quads, ms, vertexConsumers, 0xF000F0);
    }

    /** Feld (x, y, w, h) füllen; clip = sichtbarer Bereich. */
    static void add(DrawContext ctx, List<Cos.Q> quads, int x, int y, int w, int h, float scale, float ox, float oy, ScreenRect clip) {
        if (w < 2 || h < 2) return;
        ScreenRect r = new ScreenRect(x, y, w, h), b = clip == null ? r : clip.intersection(r);
        if (b != null) ctx.state.addSpecialElement(new State(quads, x, y, x + w, y + h, scale, ox, oy, clip, b));
    }
}
