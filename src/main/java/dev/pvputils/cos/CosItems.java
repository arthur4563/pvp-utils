package dev.pvputils.cos;

import dev.pvputils.config.ModConfig;
import dev.pvputils.cos.CosLibrary.Cat;
import dev.pvputils.cos.CosLibrary.Def;
import dev.pvputils.mixin.ItemRenderStateAccessor;
import dev.pvputils.mixin.LayerRenderStateAccessor;
import dev.pvputils.totem.TotemPopTracker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.render.item.model.special.SpecialModelRenderer;
import net.minecraft.client.render.model.json.Transformation;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.HeldItemContext;
import net.minecraft.util.math.RotationAxis;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.function.Consumer;

/** Totem und Waffe in der eigenen Hand durch eine Cosmetic ersetzen (nur Optik, nur im eigenen Bild). */
public final class CosItems {
    private CosItems() {}
    private record Data(Def def) {}

    /** Nach dem normalen Laden vom Item-Modell: eigene Items austauschen. */
    public static void swap(ItemRenderState state, ItemStack stack, ItemDisplayContext ctx, HeldItemContext held) {
        if (!Cosmetics.on() || stack.isEmpty()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        // eigene Hand oder eigenes Inventar; ohne Besitzer nur die große Totem-Animation nach einem Pop
        boolean mine = held != null && mc.player != null && held.getEntity() == mc.player, pop = held == null && ctx == ItemDisplayContext.FIXED;
        if (!mine && !pop) return;
        Def d = null;
        if (Cosmetics.pick(Cat.TOTEM) != null && TotemPopTracker.isTotem(stack) && (ctx != ItemDisplayContext.GUI || ModConfig.get().cosTotemGui)) d = Cosmetics.def(Cat.TOTEM);
        else if (mine && Cosmetics.pick(Cat.WEAPON) != null && ctx != ItemDisplayContext.GUI && Cosmetics.weapon(stack)) d = Cosmetics.def(Cat.WEAPON);
        if (d == null) return;
        var layers = ((ItemRenderStateAccessor) state).pvputils$getLayers();
        Transformation tr = state.isEmpty() ? Transformation.IDENTITY : ((LayerRenderStateAccessor) layers[0]).pvputils$getTransform();
        var part = state.isEmpty() ? null : ((LayerRenderStateAccessor) layers[0]).pvputils$getParticle();
        if (d.cat() == Cat.TOTEM && ctx.isFirstPerson()) tr = Transformation.IDENTITY; // Ego-Sicht: selbst ausrichten, damit die Figur dich anschaut
        state.clear(); ((ItemRenderStateAccessor) state).pvputils$setContext(ctx); // clear vergisst, in welcher Hand das Item ist
        ItemRenderState.LayerRenderState l = state.newLayer();
        l.setTransform(tr); if (part != null) l.setParticle(part); l.setUseLight(false);
        l.setSpecialModel(RENDERER, new Data(d)); l.setVertices(() -> BOX);
        state.addModelKey(d); state.markAnimated();
    }

    private static final Vector3fc[] BOX = {new Vector3f(0, 0, .3f), new Vector3f(1, 0, .3f), new Vector3f(0, 1, .7f), new Vector3f(1, 1, .7f)};
    private static final SpecialModelRenderer<Data> RENDERER = new SpecialModelRenderer<>() {
        @Override public void render(Data data, ItemDisplayContext ctx, MatrixStack ms, OrderedRenderCommandQueue queue, int light, int overlay, boolean glint, int i) {
            Def d = data.def; Cos g = Cosmetics.canvas(d.cat()); float s = Cosmetics.size(d.cat()) / 100f / 16f;
            ms.push();
            if (d.cat() == Cat.WEAPON) { ms.translate(3.6f / 16, 3.6f / 16, .5f); ms.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-45)); if (ctx.isFirstPerson()) s *= .88f; ms.scale(s, s, s); }
            else if (ctx.isFirstPerson()) { s *= .5f; ms.translate(ctx.isLeftHand() ? .56f : .44f, .64f - 8 * s, .5f); ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(ctx.isLeftHand() ? 24 : -24)); ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(6)); ms.scale(s, s, s); }
            else if (ctx == ItemDisplayContext.GUI) { ms.translate(.5f, .02f, .5f); ms.scale(1 / 17f, 1 / 17f, 1 / 17f); }
            else { ms.translate(.5f, .5f - 8 * s, .5f); ms.scale(s, s, s); }
            CosRender.face(g, ms, ctx == ItemDisplayContext.GUI || ctx.isFirstPerson());
            d.draw().draw(g); CosRender.submit(g.out, ms, queue, light);
            ms.pop();
        }
        @Override public void collectVertices(Consumer<Vector3fc> c) { for (Vector3fc v : BOX) c.accept(v); }
        @Override public Data getData(ItemStack stack) { return null; }
    };
}
