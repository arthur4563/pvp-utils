# Macht aus dem automatisch umbenannten Code (1.21.11) die Fassung für Minecraft 26.4. Aufruf über jar.sh
import re,os,shutil,sys
R,M,N=sys.argv[1:4] # Projekt, umbenannte Fassung, Ziel
# immer frisch aus der automatisch umbenannten Fassung
shutil.rmtree(N+'/src',ignore_errors=True); shutil.copytree(R+'/src/main/resources',N+'/src/main/resources'); shutil.copytree(R+'/src/testmod/resources',N+'/src/testmod/resources'); shutil.copytree(M+'/remappedSrc',N+'/src/main/java')
shutil.copytree(M+'/remTest',N+'/src/testmod/java')
os.makedirs(N+'/src/main/java/dev/pvputils/update',exist_ok=True); shutil.copy(R+'/src/noupdate/java/dev/pvputils/update/Updater.java',N+'/src/main/java/dev/pvputils/update/')
B=N+'/src/main/java/dev/pvputils/'
def rd(p): return open(p).read()
def wr(p,s): os.makedirs(os.path.dirname(p),exist_ok=True); open(p,'w').write(s)
def ed(p,*rs):
    s=rd(B+p)
    for a,b in rs:
        n=s.count(a)
        if n!=1: print('!!',p,n,a[:100]); continue
        s=s.replace(a,b)
    wr(B+p,s)
G='GuiGraphicsExtractor'
REP=[(r'net\.minecraft\.client\.gui\.GuiGraphics\b','net.minecraft.client.gui.GuiGraphicsExtractor'),(r'\bGuiGraphics\b',G),
 (r'net\.minecraft\.client\.renderer\.block\.model\.BakedQuad','net.minecraft.client.resources.model.geometry.BakedQuad'),
 (r'net\.minecraft\.client\.renderer\.block\.model\.ItemTransform','net.minecraft.client.resources.model.cuboid.ItemTransform'),
 (r'net\.minecraft\.client\.renderer\.RenderPipelines','net.minecraft.client.gui.GuiPipeline'),(r'\bRenderPipelines\.GUI_TEXTURED\b','GuiPipeline.TEXTURED'),(r'\bGuiPipeline\.GUI_TEXTURED\b','GuiPipeline.TEXTURED'),
 (r'net\.minecraft\.client\.renderer\.state\.CameraRenderState','net.minecraft.client.renderer.state.level.CameraRenderState'),(r'Lnet/minecraft/client/renderer/state/CameraRenderState;','Lnet/minecraft/client/renderer/state/level/CameraRenderState;'),
 (r'net\.minecraft\.client\.gui\.render\.state\.pip\.','net.minecraft.client.renderer.state.gui.pip.'),
 (r'net\.minecraft\.client\.GuiMessageTag','net.minecraft.client.multiplayer.chat.GuiMessageTag'),
 (r'net\.minecraft\.world\.inventory\.ClickType','net.minecraft.world.inventory.ContainerInput'),(r'\bClickType\b','ContainerInput'),
 (r'\bgameRenderer\.getMainCamera\(\)','gameRenderer.mainCamera()'),(r'\bgetLighting\(\)','lighting()'),
 (r'\b(mc|minecraft|client|m|Minecraft\.getInstance\(\))\.setScreen\(',r'\1.gui.setScreen('),(r'(?<![\w.])(mc|minecraft|client|Minecraft\.getInstance\(\))\.screen\b(?!\()',r'\1.gui.screen()'),
 (r'\bgetToastManager\(\)','gui.toastManager()'),(r'\b(mc|minecraft|client)\.options\.hideGui\b(?!\s*=[^=])',r'\1.gui.hud.isHidden()'),
 (r'\.gui\.getChat\(\)\.addMessage\(','.gui.hud.getChat().addClientSystemMessage('),(r'\.gui\.getChat\(\)','.gui.hud.getChat()'),
 (r'InputConstants\.Type\.KEYSYM','InputConstants.Type.KEYBOARD'),
 (r'net\.fabricmc\.fabric\.api\.client\.keybinding\.v1\.KeyBindingHelper','net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper'),(r'\bKeyBindingHelper\.registerKeyBinding','KeyMappingHelper.registerKeyMapping'),(r'\bKeyBindingHelper\b','KeyMappingHelper'),
 (r'\.drawCenteredString\(','.centeredText('),(r'\b(ctx|c|g|gc|graphics)\.drawString\(',r'\1.text('),(r'\bctx\.renderItemDecorations\(','ctx.itemDecorations('),(r'\b(ctx|c|g)\.renderItem\(',r'\1.item('),(r'\b(ctx|c|g)\.renderFakeItem\(',r'\1.fakeItem('),(r'\b(ctx|c|g)\.renderOutline\(',r'\1.outline('),
 (r'LevelRenderer\.getLightColor\(','net.minecraft.util.LightCoordsUtil.getLightCoords('),(r'import net\.minecraft\.client\.renderer\.LightTexture;','import net.minecraft.util.LightCoordsUtil;'),(r'\bLightTexture\.','LightCoordsUtil.'),
 (r'RenderTypes\.entityCutoutNoCull\(','RenderTypes.entityCutout('),(r'\bEntityType\.LIGHTNING_BOLT','net.minecraft.world.entity.EntityTypes.LIGHTNING_BOLT'),
 (r'\bms\.mulPose\((camera\.orientation|[A-Za-z.]*Axis\.[XYZ][PN]\.rotationDegrees\()',r'ms.rotate(\1'),(r'matrices\.mulPose\(camera\.orientation\)','matrices.rotate(camera.orientation)'),
 (r'import net\.fabricmc\.fabric\.api\.client\.rendering\.v1\.world\.WorldRenderContext;','import dev.pvputils.util.WorldDraw;'),(r'\bWorldRenderContext\b','WorldDraw'),
 (r'SoundEvents\.(?!PLAYER_BIG)([A-Z_]+)_(BREAK|PLACE|HIT|FALL|STEP)\b(?!_)',lambda m:'dev.pvputils.util.Sounds.of("block.%s.%s")'%(m[1].lower(),m[2].lower())),(r'SoundEvents\.CAT_HISS','dev.pvputils.util.Sounds.of("entity.cat.hiss")'),
 (r'net\.minecraft\.util\.Util\.getPlatform\(\)\.openPath\(','com.mojang.blaze3d.Blaze3D.openPath('),
 (r'\bstack\.getItem\(\)\.getName\(\)','stack.getItem().getName(stack)'),
 (r'\b(in|input)\.key\(\)',r'dev.pvputils.util.Keys.old(\1.key())'),(r'\bclick\.button\(\)','dev.pvputils.util.Keys.button(click)'),(r'\bk\.button\(\)','dev.pvputils.util.Keys.button(k)'),
]
for d,_,fs in os.walk(N+'/src/main/java'):
    for f in fs:
        if f=='Updater.java': continue
        p=d+'/'+f; s=rd(p)
        for a,b in REP: s=re.sub(a,b,s)
        # Bildschirme: neue Zeichen-Methoden
        if 'screen/' in p or 'screen' in d.split('/')[-1]:
            s=re.sub(r'public void render\('+G+r' ctx, int (\w+), int (\w+), float delta\) \{',r'public void extractRenderState('+G+r' ctx) { int \1 = ctx.mouseX(), \2 = ctx.mouseY(); float delta = ctx.partialTicks();',s)
            s=re.sub(r'public void renderBackground\('+G+r' ctx, int (\w+), int (\w+), float delta\) \{',r'public void extractBackground('+G+r' ctx) {',s)
            s=re.sub(r'super\.render\(ctx, \w+, \w+, delta\)','super.extractRenderState(ctx)',s); s=re.sub(r'super\.renderBackground\(ctx, \w+, \w+, delta\)','super.extractBackground(ctx)',s)
            s=s.replace('renderBlurredBackground(ctx)','extractBlurredBackground(ctx)')
        # eigene Texturen
        s=re.sub(r'(?:Minecraft\.getInstance\(\)\.|minecraft\.|mc\.)?(?:getTextureManager\(\)|tm)\.register\((\w+), new (?:net\.minecraft\.client\.renderer\.texture\.)?DynamicTexture\(\(\) -> ("[^"]*"), (\w+)\)\)',r'dev.pvputils.util.Tex.put(\1, \3)',s)
        s=s.replace('import net.minecraft.client.renderer.texture.DynamicTexture;\n','').replace('Minecraft.getInstance().getTextureManager().release(','dev.pvputils.util.Tex.release(').replace('tm.release(','dev.pvputils.util.Tex.release(')
        wr(p,s)
U=B+'util/'
wr(U+'Sounds.java','''package dev.pvputils.util;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Block-Geräusche gibt es nicht mehr als feste Namen: hier über ihre Kennung. */
public final class Sounds {
    private Sounds() {}
    public static SoundEvent of(String id) { return SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(id)); }
    public static Holder<SoundEvent> holder(SoundEvent e) { return Holder.direct(e); }
}
''')
wr(U+'Keys.java','''package dev.pvputils.util;

import net.minecraft.client.input.MouseButtonEvent;

/** Neue Minecraft-Versionen zählen Tasten und Maustasten anders. Hier zurück in die alten Nummern, mit denen die Menüs rechnen. */
public final class Keys {
    private Keys() {}
    public static int old(int k) {
        if (k >= 4 && k <= 29) return 65 + k - 4; // A bis Z
        if (k >= 30 && k <= 38) return 49 + k - 30; // 1 bis 9
        return switch (k) {
            case 39 -> 48; case 40 -> 257; case 41 -> 256; case 42 -> 259; case 43 -> 258; case 44 -> 32; case 45 -> 45; case 46 -> 61; case 47 -> 91; case 48 -> 93; case 49 -> 92; case 50 -> 162;
            case 51 -> 59; case 52 -> 39; case 53 -> 96; case 54 -> 44; case 55 -> 46; case 56 -> 47; case 100 -> 161; case 76 -> 261; case 79 -> 262; case 80 -> 263; case 81 -> 264; case 82 -> 265; case 88 -> 335;
            default -> 1000 + k;
        };
    }
    /** alte Nummer -> neue */
    public static int neu(int k) { if (k >= 1000) return k - 1000; for (int i = 4; i < 120; i++) if (old(i) == k) return i; return 0; }
    /** 0 = links, 1 = rechts, 2 = Mitte, 3 und mehr = Seitentasten */
    public static int button(MouseButtonEvent c) { return button(c.button()); }
    public static int button(int b) { return b == 1 ? 0 : b == 3 ? 1 : b > 3 ? b - 1 : b; }
}
''')
wr(U+'Tex.java','''package dev.pvputils.util;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Selbst gemachte Bilder anlegen und ihre Pixel behalten (Minecraft wirft sie nach dem Hochladen weg). */
public final class Tex {
    private Tex() {}
    private record Own(NativeImage img, TextureResources gpu) {}
    private static final Map<Identifier, Own> OWN = new ConcurrentHashMap<>();
    /** Geladene Spieler-Skins (64x64), die letzten 256 */
    private static final Map<Identifier, NativeImage> SKINS = new LinkedHashMap<>();

    public static void put(Identifier id, NativeImage img) {
        TextureResources gpu = TextureResources.from2dImage(id::toString, img);
        Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(gpu));
        close(OWN.put(id, new Own(img, gpu)));
    }
    public static void release(Identifier id) { Minecraft.getInstance().getTextureManager().release(id); close(OWN.remove(id)); }
    private static void close(Own o) { if (o != null) { o.gpu.close(); o.img.close(); } }

    /** Vom Mixin: Skin merken, bevor Minecraft das Bild schließt. */
    public static void skin(Identifier id, NativeImage img) {
        if (img.getWidth() > 128 || img.getHeight() > 128) return;
        NativeImage c = new NativeImage(img.getWidth(), img.getHeight(), false); c.copyFrom(img);
        synchronized (SKINS) {
            NativeImage o = SKINS.put(id, c); if (o != null) o.close();
            if (SKINS.size() > 256) { Iterator<NativeImage> it = SKINS.values().iterator(); it.next().close(); it.remove(); }
        }
    }
    /** Kopie der Pixel, null = keins von unseren Bildern. */
    public static NativeImage copy(Identifier id) {
        synchronized (SKINS) { NativeImage s = SKINS.get(id); if (s == null) { Own o = OWN.get(id); if (o != null) s = o.img; } if (s == null) return null; NativeImage c = new NativeImage(s.getWidth(), s.getHeight(), false); c.copyFrom(s); return c; }
    }
}
''')
wr(U+'WorldDraw.java','''package dev.pvputils.util;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/** Zeichnen in der Welt: sammelt die Ecken je Zeichenart und gibt sie am Ende an Minecraft ab. */
public final class WorldDraw {
    private final PoseStack ms; private final Map<RenderType, Rec> parts = new LinkedHashMap<>();
    public WorldDraw(PoseStack ms) { this.ms = ms; }
    public PoseStack matrices() { return ms; }
    public WorldDraw consumers() { return this; }
    public VertexConsumer getBuffer(RenderType t) { return parts.computeIfAbsent(t, k -> new Rec()); }
    public void flush(SubmitNodeCollector out) {
        int[] i = {1};
        parts.forEach((t, r) -> { if (r.n > 0) out.order(i[0]++).submitCustomGeometry(ms, t, (e, vc) -> r.play(vc)); });
        parts.clear();
    }

    private static final class Rec implements VertexConsumer {
        float[] f = new float[8 * 256]; int[] c = new int[3 * 256]; int n;
        void play(VertexConsumer vc) { for (int i = 0, a = 0, b = 0; i < n; i++, a += 8, b += 3) vc.addVertex(f[a], f[a + 1], f[a + 2], c[b], f[a + 3], f[a + 4], c[b + 1], c[b + 2], f[a + 5], f[a + 6], f[a + 7]); }
        @Override public VertexConsumer addVertex(float x, float y, float z) {
            if ((n + 1) * 8 > f.length) { f = Arrays.copyOf(f, f.length * 2); c = Arrays.copyOf(c, c.length * 2); }
            int a = n * 8, b = n * 3; n++; f[a] = x; f[a + 1] = y; f[a + 2] = z; f[a + 3] = f[a + 4] = 0; f[a + 5] = 0; f[a + 6] = 1; f[a + 7] = 0; c[b] = -1; c[b + 1] = 10 << 16; c[b + 2] = 0xF000F0; return this;
        }
        @Override public void addVertex(float x, float y, float z, int color, float u, float v, int ov, int li, float nx, float ny, float nz) {
            addVertex(x, y, z); int a = (n - 1) * 8, b = (n - 1) * 3; f[a + 3] = u; f[a + 4] = v; f[a + 5] = nx; f[a + 6] = ny; f[a + 7] = nz; c[b] = color; c[b + 1] = ov; c[b + 2] = li;
        }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { return setColor(a << 24 | r << 16 | g << 8 | b); }
        @Override public VertexConsumer setColor(int argb) { c[n * 3 - 3] = argb; return this; }
        @Override public VertexConsumer setUv(float u, float v) { f[n * 8 - 5] = u; f[n * 8 - 4] = v; return this; }
        @Override public VertexConsumer setUv1(int u, int v) { c[n * 3 - 2] = u & 0xFFFF | v << 16; return this; }
        @Override public VertexConsumer setUv2(int u, int v) { c[n * 3 - 1] = u & 0xFFFF | v << 16; return this; }
        @Override public VertexConsumer setOverlay(int o) { c[n * 3 - 2] = o; return this; }
        @Override public VertexConsumer setLight(int l) { c[n * 3 - 1] = l; return this; }
        @Override public VertexConsumer setUv3(float u, float v) { return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { f[n * 8 - 3] = x; f[n * 8 - 2] = y; f[n * 8 - 1] = z; return this; }
        @Override public VertexConsumer setLineWidth(float w) { return this; }
    }
}
''')
# ---- Texturen lesen
ed('fx/GreySkin.java',('NativeImage src = tm.getTexture(skin) instanceof DynamicTexture t ? t.getPixels() : null;','NativeImage src = opened = dev.pvputils.util.Tex.copy(skin);'),("        var tm = Minecraft.getInstance().getTextureManager();\n",""))
ed('cos/CosSkins.java',('if (mc.getTextureManager().getTexture(id) instanceof DynamicTexture t && t.getPixels() != null) { NativeImage s = t.getPixels(), o = new NativeImage(s.getWidth(), s.getHeight(), false); o.copyFrom(s); return o; }','NativeImage o = dev.pvputils.util.Tex.copy(id); if (o != null) return o;'))
# ---- Zeichnen
ed('fx/FxCanvas.java',('net.minecraft.client.renderer.MultiBufferSource consumers','dev.pvputils.util.WorldDraw consumers'))
s=rd(B+'cos/CosRender.java'); s=s.replace('import net.minecraft.client.renderer.MultiBufferSource;','import dev.pvputils.util.WorldDraw;').replace('MultiBufferSource cons','WorldDraw cons').replace('@Override public void render(PoseStack ms, SubmitNodeCollector queue','@Override public void submit(PoseStack ms, SubmitNodeCollector queue').replace('            submit(bake(l, slot, d, every, () -> { Cos g = Cosmetics.state(','            CosRender.submit(bake(l, slot, d, every, () -> { Cos g = Cosmetics.state('); wr(B+'cos/CosRender.java',s)
ed('cos/CosGui.java',('import net.minecraft.client.renderer.MultiBufferSource;','import net.minecraft.client.renderer.SubmitNodeCollector;'),('    public CosGui(MultiBufferSource.BufferSource v) { super(v); }\n',''),('@Override protected void render(State s, PoseStack ms) {','@Override protected void renderToTexture(State s, PoseStack ms, SubmitNodeCollector out) {'),('CosRender.draw(s.quads, ms, bufferSource, 0xF000F0);','CosRender.submit(s.quads, ms, out, 0xF000F0);'),('ctx.guiRenderState.submitPicturesInPictureState','ctx.guiRenderState.addPicturesInPictureState'),
 ('int x1, int y1, int x2, int y2,','int x0, int y0, int x1, int y1,'))
ed('cos/CosItems.java',('private record Data(Def def, Look look) {}','private record Data(Def def, Look look, ItemDisplayContext ctx) {}'),('new Data(d, look)','new Data(d, look, ctx)'),('l.setTransform(tr); if (part != null) l.setParticleIcon(part);','l.setItemTransform(tr); if (part != null) l.setParticleMaterial(part);'),
 ('@Override public void render(Data data, ItemDisplayContext ctx, PoseStack ms, SubmitNodeCollector queue, int light, int overlay, boolean glint, int i) {\n            Def d = data.def;','@Override public void submit(Data data, PoseStack ms, SubmitNodeCollector queue, int light, int overlay, boolean glint, int i) {\n            ItemDisplayContext ctx = data.ctx; Def d = data.def;'))
ed('emote/Emotes.java',('p.swinging','p.isSwinging()'))
s=rd(B+'PvpUtilsClient.java')
W=r'        net\.fabricmc\.fabric\.api\.client\.rendering\.v1\.world\.WorldRenderEvents\.[^\n]*\n'
s=re.sub(W,'',s)
s=s.replace('LivingEntityFeatureRendererRegistrationCallback','LivingEntityRenderLayerRegistrationCallback').replace('net.fabricmc.fabric.api.client.rendering.v1.SpecialGuiElementRegistry.register(c -> new dev.pvputils.cos.CosGui(c.vertexConsumers()));','''net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry.register(c -> new dev.pvputils.cos.CosGui());
        net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents.END_EXTRACTION.register(c -> dev.pvputils.cos.CosRender.begin());
        net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.COLLECT_SUBMITS.register(c -> {
            for (java.util.function.Consumer<dev.pvputils.util.WorldDraw> f : java.util.List.<java.util.function.Consumer<dev.pvputils.util.WorldDraw>>of(dev.pvputils.fx.NeonRings::render, dev.pvputils.fx.PopEffects::render, dev.pvputils.fx.PearlTrails::render, dev.pvputils.cos.CosWorld::render)) {
                dev.pvputils.util.WorldDraw w = new dev.pvputils.util.WorldDraw(c.poseStack()); f.accept(w); w.flush(c.submitNodeCollector());
            }
            dev.pvputils.cos.CosRender.world = false;
        });''').replace('DrawItemStackOverlayCallback','ExtractItemDecorationsCallback').replace('PvpHud::render)','g -> PvpHud.render(g, g.deltaTracker()))')
s=s.replace('import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientWorldEvents;','import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;').replace('Slot slot = ((HandledScreenAccessor) s).pvputils$getFocusedSlot();','var hov = ((HandledScreenAccessor) s).pvputils$getFocusedSlot(); Slot slot = hov == null ? null : hov.slot();')
wr(B+'PvpUtilsClient.java',s)
for p in ['round/RoundReset.java','lock/ItemLock.java','screen/EmoteWheel.java']:
    s=rd(B+p); s=re.sub(r'displayClientMessage\((.*?), true\)',r'sendOverlayMessage(\1)',s,flags=re.S); wr(B+p,s)
ed('screen/EmoteWheel.java',('InputConstants.isKeyDown(minecraft.getWindow(), k.getValue())','InputConstants.isKeyDown(k.getValue())'))
ed('invsee/InvseeOverlay.java',('ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) -> render(s, ctx, mx, my));','ScreenEvents.afterExtract(screen).register((s, ctx) -> render(s, ctx, ctx.mouseX(), ctx.mouseY()));'))
s=rd(B+'util/ItemKeys.java'); s=s.replace('new InstrumentComponent(ResourceKey.create(Registries.INSTRUMENT, hid))','HORN').replace('if (hid != null) st.set(DataComponents.INSTRUMENT, HORN);','RegistryAccess r = regs(); if (hid != null && r != null) r.lookupOrThrow(Registries.INSTRUMENT).get(hid).ifPresent(h -> st.set(DataComponents.INSTRUMENT, new InstrumentComponent(h)));').replace('ic.unwrap(r).flatMap(Holder::unwrapKey)','ic.instrument().unwrapKey()').replace('ic.unwrap(r)','java.util.Optional.of(ic.instrument())'); wr(B+'util/ItemKeys.java',s)
s=rd(B+'fx/FxLibrary.java'); s=s.replace('    private static Snd s(SoundEvent e, double pitch, double vol) {','    private static Snd s(net.minecraft.core.Holder<SoundEvent> e, double pitch, double vol) { return s(e.value(), pitch, vol, 0); }\n    private static Snd s(net.minecraft.core.Holder<SoundEvent> e, double pitch, double vol, double at) { return s(e.value(), pitch, vol, at); }\n    private static Snd s(SoundEvent e, double pitch, double vol) {'); wr(B+'fx/FxLibrary.java',s)
ed('totem/TotemPopTracker.java',('forUI(SoundEvents.NOTE_BLOCK_PLING.value(),','forUI(SoundEvents.NOTE_BLOCK_PLING,'))
ed('warn/TotemWarning.java',('forUI(ev,','forUI(dev.pvputils.util.Sounds.holder(ev),'))
# ---- Blast-Farbe auf Items
s=rd(B+'blast/BlastArmor.java'); a=s.index('    /** Kopie der Flächen mit Tint-Index 0'); b=s.index('    /** Farbiger Rahmen + leichte'); BQ='net.minecraft.client.resources.model.geometry.BakedQuad'
s=s[:a]+'''    /** Kopie der Flächen mit Tint-Index 0, damit jeder Renderer sie mit ITEM_TINTS einfärbt. */
    public static java.util.List<%s> tintable(java.util.List<%s> quads) {
        java.util.List<%s> out = new java.util.ArrayList<>(quads.size());
        for (%s q : quads) out.add(q.materialInfo().tintIndex() == 0 ? q : TINTED.computeIfAbsent(q, x -> { var m = x.materialInfo(); return new %s(x.position0(), x.position1(), x.position2(), x.position3(), x.packedUV0(), x.packedUV1(), x.packedUV2(), x.packedUV3(), x.direction(),
                new %s.MaterialInfo(m.sprite(), m.layer(), m.itemRenderType(), m.itemGlintRenderType(), m.itemGlintSpecialRenderType(), 0, m.shadeDirectionOverride(), m.lightEmission())); }));
        return out;
    }
    public static net.minecraft.client.resources.model.geometry.ItemQuads tintable(net.minecraft.client.resources.model.geometry.ItemQuads q) { return q.isEmpty() ? q : new net.minecraft.client.resources.model.geometry.ItemQuads(tintable(q.all()), tintable(q.solid()), tintable(q.translucent())); }

'''%((BQ,)*6)+s[b:]; wr(B+'blast/BlastArmor.java',s)
X=B+'mixin/'; os.remove(X+'ItemRendererMixin.java')
s=rd(X+'ItemRenderStateMixin.java'); s=re.sub(r'java\.util\.List<net\.minecraft\.client\.resources\.model\.geometry\.BakedQuad>\[\]','net.minecraft.client.resources.model.geometry.ItemQuads[]',s).replace('new java.util.List[n]','new net.minecraft.client.resources.model.geometry.ItemQuads[n]').replace('        @SuppressWarnings("unchecked")\n','').replace('int[][]','it.unimi.dsi.fastutil.ints.IntList[]').replace('new int[n][]','new it.unimi.dsi.fastutil.ints.IntList[n]').replace('pvputils$setTints(BlastArmor.ITEM_TINTS)','pvputils$setTints(it.unimi.dsi.fastutil.ints.IntArrayList.wrap(BlastArmor.ITEM_TINTS))'); wr(X+'ItemRenderStateMixin.java',s)
s=rd(X+'LayerRenderStateAccessor.java'); s=s.replace('int[] pvputils$getTints','it.unimi.dsi.fastutil.ints.IntList pvputils$getTints').replace('int[] tints','it.unimi.dsi.fastutil.ints.IntList tints').replace('@Accessor("transform")','@Accessor("itemTransform")').replace('@Accessor("particleIcon") net.minecraft.client.renderer.texture.TextureAtlasSprite','@Accessor("particleMaterial") net.minecraft.client.resources.model.sprite.Material.Baked').replace('List<BakedQuad>','net.minecraft.client.resources.model.geometry.ItemQuads'); s=re.sub(r'import java\.util\.List;\nimport [^\n]*BakedQuad;\n','',s); wr(X+'LayerRenderStateAccessor.java',s)
s=rd(X+'EquipmentRendererMixin.java'); a=s.index('    @Inject'); b=s.index('    @Inject',s.index('    @Inject',a+5)+5); s=s[:a]+s[b:]
s=s.replace('ILnet/minecraft/resources/Identifier;II)V','ILnet/minecraft/resources/Identifier;II)I').replace('int initialOrder, CallbackInfo ci','int initialOrder, CallbackInfoReturnable<Integer> ci').replace('Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;ILnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V','Lnet/minecraft/client/renderer/texture/UvMapping;I)V'); wr(X+'EquipmentRendererMixin.java',s)
s=rd(X+'EntityRenderManagerMixin.java'); s=re.sub(r'    private static final String RENDERER_RENDER[^\n]*\n','',s).replace('double x, double y, double z, org.spongepowered','double x, double y, double z, float pt, org.spongepowered'); wr(X+'EntityRenderManagerMixin.java',s)
ed('mixin/ChatHudMixin.java',('Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V','Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V'),('MessageSignature sig, GuiMessageTag','MessageSignature sig, net.minecraft.client.multiplayer.chat.GuiMessageSource source, GuiMessageTag'))
wr(X+'ClientPlayerEntityMixin.java','''package dev.pvputils.mixin;

import dev.pvputils.lock.ItemLock;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
public abstract class ClientPlayerEntityMixin {
    /** Drop-Taste (egal wie belegt) mit gesperrtem Item in der Hand. */
    @Inject(method = "dropItem", at = @At("HEAD"), cancellable = true)
    private void pvputils$blockDrop(LocalPlayer player, boolean entireStack, CallbackInfo ci) {
        ItemStack held = player.getMainHandItem();
        if (ItemLock.isLocked(held)) { ItemLock.blocked(held); ci.cancel(); }
    }
}
''')
wr(X+'HeldItemRendererMixin.java','''package dev.pvputils.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.pvputils.config.ModConfig;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Größe und Position der Items in der eigenen Hand (Ich-Perspektive). */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class HeldItemRendererMixin {
    @WrapOperation(method = "submitArmWithItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
    private void pvputils$scaleHeld(ItemStackRenderState item, PoseStack ms, SubmitNodeCollector out, int light, int overlay, int outline, Operation<Void> original,
                                    PlayerRenderState player, FirstPersonHandsAndItemsRenderState state, float pt, float xRot, InteractionHand hand, float attack, ItemStack stack, float height, PoseStack ms2, SubmitNodeCollector out2, int light2) {
        ModConfig c = ModConfig.get(); boolean main = hand == InteractionHand.MAIN_HAND, right = (player.avatarRenderState.mainArm == HumanoidArm.RIGHT) == main;
        float s = (main ? c.handMainScale : c.handOffScale) / 100f;
        ms.pushPose(); ms.translate((right ? 1 : -1) * c.handX / 200f, c.handY / 200f, c.handZ / 200f); if (s != 1f) ms.scale(s, s, s);
        original.call(item, ms, out, light, overlay, outline);
        ms.popPose();
    }
}
''')
s=rd(X+'InGameHudMixin.java'); s=s.replace('import net.minecraft.client.gui.Gui;','import net.minecraft.client.gui.Hud;').replace('@Mixin(Gui.class)','@Mixin(Hud.class)').replace('"renderSlot"','"extractSlot"').replace('DeltaTracker tick, ',''); wr(X+'InGameHudMixin.java',s)
s=rd(X+'HandledScreenMixin.java'); a=s.index('    /** Totem-Highlighter'); b=s.index('    /** Kein Platz im Inventar'); s=s[:a]+s[b:]; s=s.replace('slotClicked(Lnet/minecraft/world/inventory/Slot;IILnet/minecraft/world/inventory/ClickType;)V','slotClicked(Lnet/minecraft/client/gui/components/inventory/SlotWidget;IILnet/minecraft/world/inventory/ContainerInput;)V').replace('(Slot slot, int slotId','(net.minecraft.client.gui.components.inventory.SlotWidget w, int slotId').replace('shouldBlock(menu, slot,','shouldBlock(menu, w == null ? null : w.slot(),')
s=re.sub(r'slotClicked\([^"]*"',"slotClicked(Lnet/minecraft/client/gui/components/inventory/SlotWidget;IILnet/minecraft/world/inventory/ContainerInput;)V\"",s); wr(X+'HandledScreenMixin.java',s)
s=rd(X+'CreativeInventoryScreenMixin.java'); s=s.replace('(Slot slot, int slotId','(net.minecraft.client.gui.components.inventory.SlotWidget w, int slotId').replace('self.getMenu(), slot,','self.getMenu(), w == null ? null : w.slot(),'); wr(X+'CreativeInventoryScreenMixin.java',s)
s=rd(X+'HandledScreenAccessor.java'); s=s.replace('@Accessor("hoveredSlot") Slot','@org.spongepowered.asm.mixin.gen.Invoker("getHoveredSlot") net.minecraft.client.gui.components.inventory.SlotWidget'); wr(X+'HandledScreenAccessor.java',s)
wr(X+'SlotWidgetMixin.java','''package dev.pvputils.mixin;

import dev.pvputils.totem.TotemHighlight;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Totem-Highlighter: Füllung/Schein hinter dem Item, Form darüber. */
@Mixin(SlotWidget.class)
public abstract class SlotWidgetMixin {
    @Inject(method = "extractWidgetRenderState", at = @At("HEAD"))
    private void pvputils$totemBack(GuiGraphicsExtractor ctx, CallbackInfo ci) { pvputils$at(ctx, true); }
    @Inject(method = "extractWidgetRenderState", at = @At("RETURN"))
    private void pvputils$totemFront(GuiGraphicsExtractor ctx, CallbackInfo ci) { pvputils$at(ctx, false); }
    private void pvputils$at(GuiGraphicsExtractor ctx, boolean back) {
        SlotWidget w = (SlotWidget) (Object) this; Slot s = w.slot(); if (!s.isActive()) return; var m = ctx.pose();
        m.pushMatrix(); m.translate(w.getX() + 1 - s.x, w.getY() + 1 - s.y);
        if (back) TotemHighlight.slotBack(ctx, s); else TotemHighlight.slotFront(ctx, s);
        m.popMatrix();
    }
}
''')
wr(X+'SkinTextureDownloaderMixin.java','''package dev.pvputils.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SkinTextureDownloader;
import net.minecraft.core.ClientAsset;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Skin-Pixel merken: für Kill-Effekte und Skin-Cosmetics. */
@Mixin(SkinTextureDownloader.class)
public abstract class SkinTextureDownloaderMixin {
    @Inject(method = "registerTextureInManager", at = @At("HEAD"), require = 0)
    private void pvputils$keep(ClientAsset.Texture id, NativeImage img, CallbackInfoReturnable<?> cir) { try { dev.pvputils.util.Tex.skin(id.texturePath(), img); } catch (Throwable ignored) {} }
}
''')
j=N+'/src/main/resources/pvputils.mixins.json'; s=rd(R+'/src/main/resources/pvputils.mixins.json'); s=s.replace('    "ItemRendererMixin",\n','').replace('    "TextRendererMixin"','    "SkinTextureDownloaderMixin",\n    "SlotWidgetMixin",\n    "TextRendererMixin"').replace('JAVA_21','JAVA_25'); wr(j,s)
j=N+'/src/main/resources/fabric.mod.json'; s=rd(R+'/src/main/resources/fabric.mod.json'); s=s.replace('fabric-key-binding-api-v1','fabric-key-mapping-api-v1').replace('fabric-resource-loader-v0','fabric-resource-loader-v1').replace('"~1.21.11"','">=26.4 <26.5"').replace('">=21"','">=25"'); wr(j,s)
s=rd(B+'round/RoundReset.java').replace('ClientWorldEvents.AFTER_CLIENT_WORLD_CHANGE','ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE').replace('ClientWorldEvents','ClientLevelEvents'); wr(B+'round/RoundReset.java',s)
for p in ['ui/Ui.java','lock/ItemLock.java','screen/Setting.java']:
    s=rd(B+p); s=re.sub(r'net\.minecraft\.client\.Minecraft\.getInstance\(\)\.getTextureManager\(\)\.register\((\w+),\s*new net\.minecraft\.client\.renderer\.texture\.DynamicTexture\(\(\) -> "[^"]*", img\)\);',r'dev.pvputils.util.Tex.put(\1, img);',s)
    s=re.sub(r'        net\.minecraft\.client\.renderer\.texture\.DynamicTexture t = [^\n]*\n[^\n]*\n','        dev.pvputils.util.Tex.put(id, img);\n',s); wr(B+p,s)
T=N+'/src/testmod/java/dev/pvputils/test/'
for f in os.listdir(T):
    s=rd(T+f)
    for a,b in REP: s=re.sub(a,b,s)
    wr(T+f,s)
exec(open(os.path.dirname(os.path.abspath(__file__))+'/port_test.py').read())
# ---- 3.8.0: Egap und Auto-Text
ed('egap/EgapColor.java',('List<BakedQuad> q = l.prepareQuadList(); if (q.isEmpty()) continue;','var acc = (dev.pvputils.mixin.LayerRenderStateAccessor) l; var iq = acc.pvputils$getQuads(); List<BakedQuad> q = iq.all(); if (q.isEmpty()) continue;'),('q.getFirst().sprite()','q.getFirst().materialInfo().sprite()'),
 ('q.addAll(out); l.setRenderType(RenderTypes.itemEntityTranslucentCull(m.tex));','l.setQuads(new net.minecraft.client.resources.model.geometry.ItemQuads(out, out, List.of()));'),('            q.clear(); ','            '),('EgapColor::onOwn)','x -> onOwn(x, m.tex))'),('onOwn(BakedQuad b) {','onOwn(BakedQuad b, Identifier tex) {'),('TextureAtlasSprite s = b.sprite();','var i = b.materialInfo(); TextureAtlasSprite s = i.sprite();'),
 ('-1, b.direction(), s, b.shade(), b.lightEmission());','b.direction(), new BakedQuad.MaterialInfo(s, i.layer(), RenderTypes.itemCutout(tex), RenderTypes.itemCutoutGlint(tex), RenderTypes.itemCutoutGlintSpecial(tex), -1, i.shadeDirectionOverride(), i.lightEmission()));'))
ed('text/AutoText.java',('getOrCreate(code)','getOrCreate(Keys.neu(code))'),('getOrCreate(button)','getOrCreate(button == 0 ? 1 : button == 1 ? 3 : button == 2 ? 2 : button + 1)'),('import dev.pvputils.config.ModConfig;','import dev.pvputils.config.ModConfig;\nimport dev.pvputils.util.Keys;'))
# ---- 4.0.0: Gameplay, Himmel, Hitboxen
for p in ['play/DuraGuard.java','play/Hitbox.java']:
    s=rd(B+p); s=re.sub(r'mc\.player\.displayClientMessage\((.*), true\);',r'mc.player.sendOverlayMessage(\1);',s); s=s.replace('forUI(SoundEvents.NOTE_BLOCK_BASS.value(),','forUI(SoundEvents.NOTE_BLOCK_BASS,'); wr(B+p,s)
ed('play/SkyImages.java',('Minecraft.getInstance().getTextureManager().register(i.id, new DynamicTexture(() -> "pvputils sky", n));','dev.pvputils.util.Tex.put(i.id, n);'))
ed('play/Sky.java',('cam.getFluidInCamera()','cam.getFogType()'),('mc.level.getDayTime()','mc.level.getOverworldClockTime()'))
s=rd(B+'play/Play.java')
s=s.replace('| shade(c.playCloudColor, (Integer) v);','X').replace('return Math.round(c.playCloudAlpha * 2.55f) << 24 X','{ org.joml.Vector4fc r = (org.joml.Vector4fc) v; float m = Math.max(r.x(), Math.max(r.y(), r.z())); int o = c.playCloudColor; return new org.joml.Vector4f((o >> 16 & 255) / 255f * m, (o >> 8 & 255) / 255f * m, (o & 255) / 255f * m, c.playCloudAlpha / 100f); }').replace('return 0xFF000000 | Sky.fog;','return new org.joml.Vector3f((Sky.fog >> 16 & 255) / 255f, (Sky.fog >> 8 & 255) / 255f, (Sky.fog & 255) / 255f);')
wr(B+'play/Play.java',s)
ed('screen/PlayPages.java',('mc.gameRenderer.displayItemActivation(','mc.player.displayItemActivation('))
ed('screen/MainMenuScreen.java',('confirmLinkNow(this, DISCORD, true)','confirmLinkNow(this, java.net.URI.create(DISCORD), true)'))
wr(B+'util/Pick.java','''package dev.pvputils.util;

import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;

/** Diese Minecraft-Version bringt kein Datei-Fenster mit: Der Ordner geht auf, Bilder darin erscheinen von selbst. */
public final class Pick {
    private Pick() {}
    public static void image(String title, Path folder, Consumer<List<Path>> done) { folder(folder); }
    public static void folder(Path p) { try { java.nio.file.Files.createDirectories(p); com.mojang.blaze3d.Blaze3D.openPath(p); } catch (Throwable ignored) {} }
}
''')
s=rd(B+'play/ColorFilter.java')
s=s.replace('import net.minecraft.client.renderer.CachedOrthoProjectionMatrixBuffer;','import net.minecraft.client.renderer.Projection;\nimport net.minecraft.client.renderer.ProjectionMatrixBuffer;').replace('private static CachedOrthoProjectionMatrixBuffer proj;','private static Projection proj; private static ProjectionMatrixBuffer buf;')
s=re.sub(r'if \(proj == null\) proj = new CachedOrtho[^\n]*','if (proj == null) { proj = new Projection(); proj.setupOrtho(.1f, 1000, 1, 1, false); buf = new ProjectionMatrixBuffer("pvputils colors"); }',s).replace('"colors"), proj);','"colors"), proj, buf);').replace('mc.getMainRenderTarget()','mc.gameRenderer.mainRenderTarget()').replace('core/screenquad','core/screentriangle'); wr(B+'play/ColorFilter.java',s)
wr(B+'play/SkyLayers.java','''package dev.pvputils.play;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

/** Zeichenarten für den Himmel: ohne Nebel, hinter allem anderen. */
final class SkyLayers {
    private SkyLayers() {}
    private static final Map<String, RenderType> MADE = new HashMap<>();
    private static RenderPipeline make(String n, boolean image, ColorTargetState blend) {
        var b = RenderPipeline.builder().withLocation(Identifier.fromNamespaceAndPath("pvputils", "pipeline/" + n)).withBindGroupLayout(BindGroupLayouts.GLOBALS).withBindGroupLayout(BindGroupLayouts.PROJECTION).withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS);
        if (image) b.withBindGroupLayout(BindGroupLayouts.SAMPLER0); String s = image ? "core/position_tex_color" : "core/position_color";
        return b.withVertexShader(s).withFragmentShader(s).withVertexBinding(0, image ? DefaultVertexFormat.POSITION_TEX_COLOR : DefaultVertexFormat.POSITION_COLOR).withPrimitiveTopology(PrimitiveTopology.QUADS).withCull(false)
                .withColorTargetState(blend).withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false)).build();
    }
    static RenderType color() { return MADE.computeIfAbsent("color", k -> RenderType.create("pvputils_sky", RenderSetup.nonOitBuilder(make("sky", false, new ColorTargetState(BlendFunction.TRANSLUCENT))).createRenderSetup())); }
    static RenderType glow() { return MADE.computeIfAbsent("glow", k -> RenderType.create("pvputils_sky_glow", RenderSetup.nonOitBuilder(make("sky_glow", false, new ColorTargetState(BlendFunction.LIGHTNING))).createRenderSetup())); }
    private static RenderPipeline tex, texGlow;
    static RenderType image(Identifier id, boolean light) {
        return MADE.computeIfAbsent(id + "/" + light, k -> {
            if (tex == null) { tex = make("sky_tex", true, new ColorTargetState(BlendFunction.TRANSLUCENT)); texGlow = make("sky_tex_glow", true, new ColorTargetState(BlendFunction.LIGHTNING)); }
            return RenderType.create("pvputils_sky_image", RenderSetup.nonOitBuilder(light ? texGlow : tex).withTexture("Sampler0", id, () -> RenderSystem.getSamplerCache().getSampler(AddressMode.REPEAT, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR, false)).createRenderSetup());
        });
    }
    static void forget(Identifier id) { MADE.remove(id + "/true"); MADE.remove(id + "/false"); }
}
''')
# Himmel zuerst, dann der Rest; Linien brauchen ihre Dicke
s=rd(B+'PvpUtilsClient.java'); s=s.replace('of(dev.pvputils.fx.NeonRings::render,','of(dev.pvputils.play.Sky::render, dev.pvputils.play.Hitbox::render, dev.pvputils.fx.NeonRings::render,'); wr(B+'PvpUtilsClient.java',s)
s=rd(U+'WorldDraw.java'); s=s.replace('int[] c = new int[3 * 256]; int n;','int[] c = new int[3 * 256]; int n; float w = -1;').replace('c[b + 2], f[a + 5], f[a + 6], f[a + 7]); }','c[b + 2], f[a + 5], f[a + 6], f[a + 7]); if (w > 0) vc.setLineWidth(w); } }').replace('for (int i = 0, a = 0, b = 0; i < n; i++, a += 8, b += 3) vc.','for (int i = 0, a = 0, b = 0; i < n; i++, a += 8, b += 3) { vc.').replace('setLineWidth(float w) { return this; }','setLineWidth(float w) { this.w = w; return this; }'); wr(U+'WorldDraw.java',s)
def mix(n,target,imps,body,doc=''):
    wr(X+n+'.java','package dev.pvputils.mixin;\n\nimport dev.pvputils.play.Play;\n'+''.join('import '+i+';\n' for i in sorted(set(imps+['org.spongepowered.asm.mixin.Mixin'])))+'\n@Mixin('+target+')\npublic abstract class '+n+' {\n'+body+'}\n')
IJ='org.spongepowered.asm.mixin.injection.'; WR='com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod'; OPR='com.llamalad7.mixinextras.injector.wrapoperation.Operation'; CBI=IJ+'callback.CallbackInfo'; CBR=IJ+'callback.CallbackInfoReturnable'
mix('PlayLightMixin','LightmapRenderStateExtractor.class',['net.minecraft.client.renderer.LightmapRenderStateExtractor','net.minecraft.client.renderer.state.LightmapRenderState',IJ+'At',IJ+'Inject',CBI],'''    @Inject(method = "extract", at = @At("RETURN"), require = 0)
    private void pvputils$bright(LightmapRenderState s, float d, CallbackInfo ci) { s.brightness = (float) Play.gamma(s.brightness); }
''')
mix('PlayWeatherMixin','ClientLevel.class',['net.minecraft.client.multiplayer.ClientLevel','net.minecraft.world.level.biome.Biome',IJ+'At',IJ+'Inject',CBR,WR,OPR],'''    @Inject(method = "getPrecipitationAt", at = @At("RETURN"), cancellable = true, require = 0)
    private void pvputils$kind(CallbackInfoReturnable<Biome.Precipitation> cir) { int k = Play.ticking ? 0 : Play.precipitation(); if (k > 0) cir.setReturnValue(k == 2 ? Biome.Precipitation.SNOW : Biome.Precipitation.RAIN); }
    @WrapMethod(method = "tickWeatherEffects", require = 0)
    private void pvputils$drops(Operation<Void> original) { boolean t = Play.ticking; Play.ticking = false; try { original.call(); } finally { Play.ticking = t; } }
''')
mix('PlayWorldMixin','Level.class',['net.minecraft.client.multiplayer.ClientLevel','net.minecraft.world.level.Level',IJ+'At',IJ+'Inject',CBR],'''    @Inject(method = "getRainLevel", at = @At("RETURN"), cancellable = true, require = 0)
    private void pvputils$rain(float d, CallbackInfoReturnable<Float> cir) { if ((Object) this instanceof ClientLevel) cir.setReturnValue(Play.rain(cir.getReturnValueF())); }
    @Inject(method = "getThunderLevel", at = @At("RETURN"), cancellable = true, require = 0)
    private void pvputils$thunder(float d, CallbackInfoReturnable<Float> cir) { if ((Object) this instanceof ClientLevel) cir.setReturnValue(Play.thunder(cir.getReturnValueF())); }
''')
mix('PlayClockMixin','ClientClockManager.ClientClockInstance.class',['net.minecraft.client.ClientClockManager',IJ+'At',IJ+'Inject',CBR],'''    @Inject(method = "totalTicks", at = @At("RETURN"), cancellable = true, require = 0)
    private void pvputils$time(CallbackInfoReturnable<Long> cir) { cir.setReturnValue(Play.time(cir.getReturnValueJ())); }
''')
mix('PlayFogEdgeMixin','FogRenderer.class',['net.minecraft.client.renderer.fog.FogData','net.minecraft.client.renderer.fog.FogRenderer',IJ+'At',IJ+'Inject',CBI],'''    @Inject(method = "updateBuffer(Lnet/minecraft/client/renderer/fog/FogData;)V", at = @At("HEAD"), require = 0)
    private void pvputils$edge(FogData f, CallbackInfo ci) { if (Play.noEdge() && f.environmentalEnd > 1e6f) { f.renderDistanceStart = 1e6f; f.renderDistanceEnd = 1.1e6f; } }
''')
mix('PlayCameraMixin','Camera.class',['net.minecraft.client.Camera',IJ+'At',IJ+'Inject',CBR],'''    @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true, require = 0)
    private void pvputils$zoom(float d, CallbackInfoReturnable<Float> cir) { float f = cir.getReturnValueF(), n = Play.fov(f); if (n != f) cir.setReturnValue(n); }
''')
mix('PlayGameRendererMixin','GameRenderer.class',['com.mojang.blaze3d.resource.CrossFrameResourcePool','dev.pvputils.play.ColorFilter','net.minecraft.client.renderer.GameRenderer','org.spongepowered.asm.mixin.Final','org.spongepowered.asm.mixin.Shadow',IJ+'At',IJ+'Inject',CBI],'''    @Shadow @Final private CrossFrameResourcePool resourcePool;
    @Inject(method = "applyPostEffects", at = @At("HEAD"), require = 0)
    private void pvputils$colors(CallbackInfo ci) { ColorFilter.render(resourcePool); }
''')
mix('PlaySwingMixin','LivingEntity.class',['net.minecraft.client.Minecraft','net.minecraft.world.entity.LivingEntity',IJ+'At',IJ+'Inject',CBR],'''    @Inject(method = "getModifiedSwingDuration", at = @At("RETURN"), cancellable = true, require = 0)
    private void pvputils$swing(CallbackInfoReturnable<Integer> cir) { if ((Object) this == Minecraft.getInstance().player) cir.setReturnValue(Play.swing(cir.getReturnValueI())); }
''')
mix('PlayHandMixin','FirstPersonHandsAndItemsRenderer.class',['com.mojang.blaze3d.vertex.PoseStack','net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer','net.minecraft.world.entity.HumanoidArm',WR,OPR],'''    @WrapMethod(method = "applyItemArmTransform", require = 0)
    private void pvputils$still(PoseStack ms, HumanoidArm arm, float equip, Operation<Void> original) { original.call(ms, arm, Play.still() ? 0f : equip); }
''')
mix('PlayPopMixin','ItemActivation.class',['net.minecraft.client.player.ItemActivation',IJ+'Constant',IJ+'ModifyConstant'],'''    @ModifyConstant(method = "activate", constant = @Constant(intValue = 40), require = 0)
    private int pvputils$popStart(int t) { return Play.popStart(); }
''')
mix('PlayOverlayMixin','ScreenEffectRenderer.class',['com.mojang.blaze3d.vertex.PoseStack','net.minecraft.client.renderer.ScreenEffectRenderer','net.minecraft.client.renderer.SubmitNodeCollector','net.minecraft.client.renderer.state.level.PlayerRenderState','net.minecraft.client.renderer.texture.TextureAtlasSprite',IJ+'Constant',IJ+'ModifyConstant',WR,OPR],'''    @WrapMethod(method = "submitFire", require = 0)
    private static void pvputils$fire(PoseStack ms, SubmitNodeCollector q, TextureAtlasSprite s, Operation<Void> original) { if (Play.fireAlpha() <= 0) return; ms.pushPose(); ms.translate(0, -Play.fireDown(), 0); original.call(ms, q, s); ms.popPose(); }
    @ModifyConstant(method = "buildFireQuad", constant = @Constant(intValue = -436207617), require = 0)
    private static int pvputils$fireAlpha(int c) { return Math.round((c >>> 24) * Play.fireAlpha()) << 24 | c & 0xFFFFFF; }
    @WrapMethod(method = "submitWater", require = 0)
    private static void pvputils$water(PlayerRenderState.WaterOverlay w, PoseStack ms, SubmitNodeCollector q, Operation<Void> original) { if (!Play.clearWater()) original.call(w, ms, q); }
    @WrapMethod(method = "renderItemActivationAnimation", require = 0)
    private void pvputils$pop(PlayerRenderState p, PoseStack ms, float d, SubmitNodeCollector q, Operation<Void> original) { if (Play.popOff()) return; ms.pushPose(); ms.translate(0, Play.popHeight(), 0); original.call(p, ms, d, q); ms.popPose(); }
    @ModifyConstant(method = "renderItemActivationAnimation", constant = @Constant(intValue = 40), require = 0)
    private int pvputils$popTicks(int t) { return Play.popLength(); }
    @ModifyConstant(method = "renderItemActivationAnimation", constant = @Constant(floatValue = 40), require = 0)
    private float pvputils$popTime(float t) { return Play.popLength(); }
    @ModifyConstant(method = "renderItemActivationAnimation", constant = @Constant(floatValue = .8f), require = 0)
    private float pvputils$popSize(float s) { return s * Play.popSize(); }
    @ModifyConstant(method = "renderItemActivationAnimation", constant = @Constant(floatValue = 900), require = 0)
    private float pvputils$popSpin(float s) { return s * Play.popSpin(); }
''')
j=N+'/src/main/resources/pvputils.mixins.json'; s=rd(j); s=s.replace('    "PlayClientMixin",','    "PlayCameraMixin",\n    "PlayClientMixin",\n    "PlayClockMixin",').replace('    "PlayOverlayMixin",','    "PlayOverlayMixin",\n    "PlayPopMixin",'); wr(j,s)
ed('mixin/PlayCloudMixin.java',('getCloudsType','getCloudStatus'))
if os.environ.get('STRENG'): # Test: jeder Eingriff muss greifen
    for f in os.listdir(X):
        if f.startswith('Play'): wr(X+f,rd(X+f).replace(', require = 0',''))
# ---- 4.0.1: schneller zeichnen
w=N+'/src/main/resources/pvputils.accesswidener'; g='net/minecraft/client/gui/GuiGraphicsExtractor'
wr(w,'accessWidener v2 official\naccessible class '+g+'$ScissorStack\naccessible field '+g+' scissorStack L'+g+'$ScissorStack;\naccessible field '+g+' guiRenderState Lnet/minecraft/client/renderer/state/gui/GuiRenderState;\n')
s=rd(B+'ui/Rounds.java')
s=s.replace('net.minecraft.client.gui.render.state.GuiElementRenderState','net.minecraft.client.renderer.state.gui.GuiElementRenderState').replace('import com.mojang.blaze3d.pipeline.RenderPipeline;\n','').replace('RenderPipeline pipeline()','GuiPipeline pipeline()').replace('t.getTextureView(), t.getSampler()','t.textureView(), t.sampler()').replace('.submitGuiElement(r)','.addGuiElement(r)')
s=re.sub(r'        Minecraft\.getInstance\(\)\.getTextureManager\(\)\.register\(id, new [^\n]*\n','        dev.pvputils.util.Tex.put(id, img);\n',s); wr(B+'ui/Rounds.java',s)
# ---- 4.1.0: scharfe Schrift, Farbkreis
ed('ui/SharpGlyph.java',('com.mojang.blaze3d.textures.GpuTexture','com.mojang.renderpearl.api.textures.GpuTexture'),('RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, img, 0, 0, x, y, w, h, 0, 0);','img.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), texture, 0, 0, x, y);'))
if os.environ.get('STRENG'): wr(X+'TtfGlyphMixin.java',rd(X+'TtfGlyphMixin.java').replace(', require = 0',''))
