package dev.pvputils.cos;

import dev.pvputils.config.ModConfig;
import dev.pvputils.cos.CosLibrary.Cat;
import dev.pvputils.cos.CosLibrary.Def;
import dev.pvputils.mixin.ItemRenderStateAccessor;
import dev.pvputils.mixin.LayerRenderStateAccessor;
import dev.pvputils.totem.TotemPopTracker;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.render.item.model.special.SpecialModelRenderer;
import net.minecraft.client.render.model.json.Transformation;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.HeldItemContext;
import net.minecraft.util.math.RotationAxis;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.function.Consumer;

/** Totem und Waffe in der Hand durch eine Cosmetic ersetzen (nur Optik). */
public final class CosItems {
    private CosItems() {}
    private record Data(Def def, Look look) {}

    /** Nach dem normalen Laden vom Item-Modell: Items austauschen. */
    public static void swap(ItemRenderState state, ItemStack stack, ItemDisplayContext ctx, HeldItemContext held) {
        if (stack.isEmpty()) return;
        // Hand oder Inventar eines Spielers; ohne Besitzer nur die eigene große Totem-Animation nach einem Pop
        boolean pop = held == null && ctx == ItemDisplayContext.FIXED;
        Look look = pop ? Cosmetics.on() ? Cosmetics.me() : null : held != null && held.getEntity() instanceof PlayerEntity p ? Cosmetics.of(p) : null;
        if (look == null) return;
        Def d = null;
        if (look.pick(Cat.TOTEM) != null && (look.self ? TotemPopTracker.shown(stack) : stack.isOf(Items.TOTEM_OF_UNDYING)) && (ctx != ItemDisplayContext.GUI || ModConfig.get().cosTotemGui)) d = look.def(Cat.TOTEM);
        else if (!pop && look.pick(Cat.WEAPON) != null && ctx != ItemDisplayContext.GUI && Cosmetics.weapon(look, stack)) d = look.def(Cat.WEAPON);
        if (d == null) return;
        var layers = ((ItemRenderStateAccessor) state).pvputils$getLayers();
        Transformation tr = state.isEmpty() ? Transformation.IDENTITY : ((LayerRenderStateAccessor) layers[0]).pvputils$getTransform();
        var part = state.isEmpty() ? null : ((LayerRenderStateAccessor) layers[0]).pvputils$getParticle();
        if (d.cat() == Cat.TOTEM && ctx.isFirstPerson()) tr = Transformation.IDENTITY; // Ego-Sicht: selbst ausrichten, damit die Figur dich anschaut
        state.clear(); ((ItemRenderStateAccessor) state).pvputils$setContext(ctx); // clear vergisst, in welcher Hand das Item ist
        ItemRenderState.LayerRenderState l = state.newLayer();
        l.setTransform(tr); if (part != null) l.setParticle(part); l.setUseLight(false);
        l.setSpecialModel(RENDERER, new Data(d, look)); l.setVertices(() -> BOX);
        state.addModelKey(d); state.markAnimated();
    }

    private static final Vector3fc[] BOX = {new Vector3f(0, 0, .3f), new Vector3f(1, 0, .3f), new Vector3f(0, 1, .7f), new Vector3f(1, 1, .7f)};
    private static final SpecialModelRenderer<Data> RENDERER = new SpecialModelRenderer<>() {
        @Override public void render(Data data, ItemDisplayContext ctx, MatrixStack ms, OrderedRenderCommandQueue queue, int light, int overlay, boolean glint, int i) {
            Def d = data.def; float s = data.look.size(d.cat()) / 100f / 16f;
            ms.push();
            if (d.cat() == Cat.WEAPON) { ms.translate(3.6f / 16, 3.6f / 16, .5f); ms.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-45)); if (ctx.isFirstPerson()) s *= .88f; ms.scale(s, s, s); }
            else if (ctx.isFirstPerson()) { s *= .5f; ms.translate(ctx.isLeftHand() ? .56f : .44f, .64f - 8 * s, .5f); ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(ctx.isLeftHand() ? 24 : -24)); ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(6)); ms.scale(s, s, s); }
            else if (ctx == ItemDisplayContext.GUI) { ms.translate(.5f, .02f, .5f); ms.scale(1 / 17f, 1 / 17f, 1 / 17f); }
            else { ms.translate(.5f, .5f - 8 * s, .5f); ms.scale(s, s, s); }
            if (ctx != ItemDisplayContext.GUI) CosRender.place(ms, d.cat(), data.look, data.look.size(d.cat()) / 100f);
            CosRender.submit(CosRender.bake(data.look, 20 + ctx.ordinal() * 2 + (d.cat() == Cat.TOTEM ? 1 : 0), d, data.look.self ? 8_300_000L : 30_000_000L, () -> {
                Cos g = Cosmetics.canvas(data.look, d.cat()); CosRender.face(g, ms, ctx == ItemDisplayContext.GUI || ctx.isFirstPerson());
                if (d.cat() == Cat.WEAPON) CosLibrary.hold(d, g); else d.draw().draw(g); return g; }), ms, queue, light);
            ms.pop();
        }
        @Override public void collectVertices(Consumer<Vector3fc> c) { for (Vector3fc v : BOX) c.accept(v); }
        @Override public Data getData(ItemStack stack) { return null; }
    };
}
