package dev.pvputils.play;

import dev.pvputils.config.ModConfig;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.minecraft.world.attribute.EnvironmentAttributes;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
import java.util.Random;

/** Eigener Himmel: berechnete Atmosphäre mit Sonne, Mond, Sternen und Milchstraße, eigene Bilder und Nordlichter. */
public final class Sky {
    private Sky() {}
    /** Farbe am Horizont in Blickrichtung für den Nebel, -1 = Minecraft entscheidet */
    public static int fog = -1;
    private static final int AZ = 44, EL = 20;
    /** Höhe über dem Horizont pro Reihe: unten dicht, oben grob */
    private static final double[] ELEV = new double[EL + 1];
    static { for (int i = 0; i <= EL; i++) ELEV[i] = Math.toRadians(-3 + 93 * Math.pow(i / (double) EL, 1.75)); }
    private static final float[][][] AIR = new float[EL + 1][AZ + 1][3];
    private static double airFor = 99;

    /** Rechenzeit vom letzten Bild in Nanosekunden (nur für Tests) */
    public static long took, tookBake;
    /** Für Tests: Zeichenbefehle und die Zeit bis zum ersten bzw. nach jedem Wechsel */
    public static String testParts() { StringBuilder s = new StringBuilder(); for (Part p : baked) s.append(p.image ? "Bild" : "Farbe").append(p.n / 4).append(' '); return s.toString(); }
    public static void render(WorldRenderContext ctx) { long t = System.nanoTime(); paint(ctx); took = System.nanoTime() - t; }
    private static void paint(WorldRenderContext ctx) {
        ModConfig c = ModConfig.get(); MinecraftClient mc = MinecraftClient.getInstance(); fog = -1;
        if (!c.playEnabled || c.playSky == 0 && !c.playAurora || mc.world == null || mc.player == null || ctx.consumers() == null || mc.world.getRegistryKey() != World.OVERWORLD) return;
        var cam = mc.gameRenderer.getCamera(); if (cam.getSubmersionType() != CameraSubmersionType.NONE) return;
        if (cam.getFocusedEntity() instanceof LivingEntity l && (l.hasStatusEffect(StatusEffects.BLINDNESS) || l.hasStatusEffect(StatusEffects.DARKNESS))) return;
        float td = mc.getRenderTickCounter().getTickProgress(false), R = mc.options.getClampedViewDistance() * 64f * .88f, rain = mc.world.getRainGradient(td); var at = cam.getEnvironmentAttributeInterpolator();
        double sun = Math.toRadians(at.get(EnvironmentAttributes.SUN_ANGLE_VISUAL, td)); Matrix4f m = ctx.matrices().peek().getPositionMatrix();
        Vector3f s = new Vector3f((float) -Math.sin(sun), (float) Math.cos(sun), 0); // so steht die Sonne in Minecraft
        float night = smooth(.08f, -.22f, s.y), day = smooth(-.12f, .16f, s.y);
        Vector3f look = cam.getRotation().transform(new Vector3f(0, 0, -1));
        if (c.playSky == 1) fog = horizon(c, s, night, rain, look);
        long now = System.currentTimeMillis(); String key = c.playSky + c.playSkyDay + "/" + c.playSkyNight + c.playSkyTurn + "/" + c.playSkyLight + "/" + c.playAurora + (int) (sun * 60) + "/" + (int) (rain * 20);
        if (now - bakedAt >= 33 || now < bakedAt || !key.equals(bakedFor)) {
            long t0 = System.nanoTime(); bakedAt = now; bakedFor = key; Pen p = new Pen(); imageFog = -1;
            if (c.playSky == 1) real(c, p, s, night, rain, Math.toRadians(at.get(EnvironmentAttributes.STAR_ANGLE_VISUAL, td)), mc.world.getTimeOfDay());
            else if (c.playSky == 2) images(c, p, day, rain);
            if (c.playAurora && rain < .9f) aurora(c, p, (c.playAuroraDay ? Math.max(night, .55f) : night) * (1 - rain));
            baked = p.parts; tookBake = System.nanoTime() - t0;
        }
        if (c.playSky == 2) fog = imageFog;
        // Nur Flächen, die im Bild liegen können: Kegel um die Blickrichtung bis in die Bildecken, mit Reserve für Sprint-Sicht und große Flächen
        double half = Math.tan(Math.toRadians(Math.min(150, mc.options.getFov().getValue() * 1.3) / 2)), wide = half * Math.max(1, mc.getWindow().getFramebufferWidth() / (double) Math.max(1, mc.getWindow().getFramebufferHeight())); float edge = (float) Math.cos(Math.min(Math.PI, Math.atan(Math.hypot(half, wide)) + .21));
        for (Part p : baked) {
            if (p.n == 0) continue; VertexConsumer vc = ctx.consumers().getBuffer(p.layer); float[] f = p.f;
            for (int q = 0; q + 3 < p.n; q += 4) {
                int g = q * 5; boolean seen = f[g] * f[g + 10] + f[g + 1] * f[g + 11] + f[g + 2] * f[g + 12] < .9f; /* sehr große Fläche */ for (int k = g; k < g + 20 && !seen; k += 5) { float x = f[k], y = f[k + 1], z = f[k + 2], d = x * look.x + y * look.y + z * look.z; seen = d >= edge * (float) Math.sqrt(x * x + y * y + z * z); }
                if (!seen) continue;
                for (int i = q, k = g; i < q + 4; i++, k += 5) if (p.image) vc.vertex(m, f[k] * R, f[k + 1] * R, f[k + 2] * R).texture(f[k + 3], f[k + 4]).color(p.c[i]); else vc.vertex(m, f[k] * R, f[k + 1] * R, f[k + 2] * R).color(p.c[i]);
            }
        }
    }

    /** Fertig berechnete Ecken einer Zeichenart: Richtung (x, y, z), Bildpunkt (u, v) und Farbe */
    private static final class Part { final RenderLayer layer; final boolean image; float[] f = new float[5 * 512]; int[] c = new int[512]; int n; Part(RenderLayer l, boolean i) { layer = l; image = i; } }
    private static List<Part> baked = List.of(); private static long bakedAt; private static String bakedFor = "";
    /** Sammelt Punkte in Himmelsrichtungen. Sie hängen nicht von der Kamera ab, deshalb reicht es, sie 30x pro Sekunde neu zu rechnen. */
    private static final class Pen {
        final List<Part> parts = new java.util.ArrayList<>(); Part p;
        void color() { parts.add(p = new Part(SkyLayers.color(), false)); } void glow() { parts.add(p = new Part(SkyLayers.glow(), false)); }
        void image(Identifier id, boolean light) { RenderLayer l = SkyLayers.image(id, light); if (p != null && p.layer == l) return; parts.add(p = new Part(l, true)); }
        void v(double x, double y, double z, int c) { t(x, y, z, 0, 0, c); }
        void t(double x, double y, double z, double u, double v, int c) {
            Part q = p; if (q.n == q.c.length) { q.f = java.util.Arrays.copyOf(q.f, q.f.length * 2); q.c = java.util.Arrays.copyOf(q.c, q.n * 2); }
            int i = q.n * 5; q.f[i] = (float) x; q.f[i + 1] = (float) y; q.f[i + 2] = (float) z; q.f[i + 3] = (float) u; q.f[i + 4] = (float) v; q.c[q.n++] = c;
        }
        /** Bild auf der Himmelskugel: Mitte d, halbe Größe s, Drehung a */
        void sprite(Vector3f d, float s, float a, int c) {
            Vector3f u = new Vector3f(d).cross(Math.abs(d.y) > .98f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0)).normalize(), w = new Vector3f(u).cross(d).normalize(); float co = (float) Math.cos(a) * s, si = (float) Math.sin(a) * s;
            float n = 1 / (float) Math.sqrt(1 + 2 * s * s); d = new Vector3f(d).mul(n); co *= n; si *= n; // Ecken nicht weiter weg als die Kugel, sonst schneidet Minecraft sie ab
            float ux = u.x * co + w.x * si, uy = u.y * co + w.y * si, uz = u.z * co + w.z * si, wx = w.x * co - u.x * si, wy = w.y * co - u.y * si, wz = w.z * co - u.z * si;
            t(d.x - ux - wx, d.y - uy - wy, d.z - uz - wz, 0, 1, c); t(d.x + ux - wx, d.y + uy - wy, d.z + uz - wz, 1, 1, c); t(d.x + ux + wx, d.y + uy + wy, d.z + uz + wz, 1, 0, c); t(d.x - ux + wx, d.y - uy + wy, d.z - uz + wz, 0, 0, c);
        }
    }

    // ------------------------------------------------------------ Realistischer Himmel

    /** Farbe am Horizont in Blickrichtung */
    private static int horizon(ModConfig c, Vector3f sun, float night, float rain, Vector3f look) {
        double h = Math.asin(Math.max(-1, Math.min(1, sun.y))); if (Math.abs(h - airFor) > .0035) { air(h); airFor = h; }
        double az = Math.atan2(look.z, sun.x < 0 ? -look.x : look.x); return tone(2, (int) Math.floorMod(Math.round(az / (Math.PI * 2) * AZ), (long) AZ), c.playSkyLight / 100f, night, rain) & 0xFFFFFF;
    }
    private static void real(ModConfig c, Pen p, Vector3f sun, float night, float rain, double starAngle, long time) {
        float light = c.playSkyLight / 100f; boolean west = sun.x < 0;
        p.color();
        for (int i = 0; i < EL; i++) for (int k = 0; k < AZ; k++) { corner(p, i, k, west, light, night, rain); corner(p, i, k + 1, west, light, night, rain); corner(p, i + 1, k + 1, west, light, night, rain); corner(p, i + 1, k, west, light, night, rain); }
        // unter dem Horizont geht der Dunst weiter
        for (int k = 0; k < AZ; k++) { int a = tone(0, k, light, night, rain), b = tone(0, k + 1, light, night, rain); double y = Math.sin(ELEV[0]); dir(p, 0, k, west, a); dir(p, 0, k + 1, west, b); p.v(0, -1, 0, mix(b, 0xFF000000, .25)); p.v(0, -1, 0, mix(a, 0xFF000000, .25)); }

        float clear = 1 - rain; float stars = night * clear * c.playStars / 100f;
        if (stars > .02f) { Quaternionf q = new Quaternionf().rotateY((float) -Math.PI / 2).rotateX((float) starAngle); if (c.playMilky) milky(p, q, stars); stars(p, q, stars, time); if (c.playShooting) shooting(p, stars); }
        // Mond gegenüber der Sonne
        if (clear > .02f) {
            Vector3f moon = new Vector3f(sun).negate(); float up = smooth(-.12f, .02f, moon.y), dim = 1 - .55f * (1 - night);
            if (up > .01f) { int phase = (int) Math.floorMod(time / 24000L, 8L); p.image(tex("glow"), true); p.sprite(moon, .30f, 0, a(up * clear * .20f * night * Math.abs(4 - phase) / 4f, 0xBFD4FF)); p.image(moonTex(phase), false); p.sprite(moon, .062f * c.playSunSize / 100f, .5f, a(up * clear * dim, 0xFFFFFF)); }
            float su = smooth(-.10f, .01f, sun.y);
            if (su > .01f) {
                float low = smooth(.38f, -.02f, sun.y); int warm = mix(0xFFFFF6E4, 0xFFFF7A2E, low) & 0xFFFFFF; float z = c.playSunSize / 100f;
                p.image(tex("glow"), true); p.sprite(sun, .95f * z, 0, a(su * clear * (.16f + .26f * low), warm)); p.sprite(sun, .26f * z, 0, a(su * clear * .5f, warm)); p.image(tex("sun"), true); p.sprite(sun, .058f * z, 0, a(su * clear, mix(0xFFFFFFFF, 0xFFFFC98A, low) & 0xFFFFFF));
            }
        }
    }
    private static void corner(Pen p, int i, int k, boolean west, float light, float night, float rain) { dir(p, i, k, west, tone(i, k, light, night, rain)); }
    private static void dir(Pen p, int i, int k, boolean west, int c) { double a = k * Math.PI * 2 / AZ, e = ELEV[i], q = Math.cos(e); p.v(Math.cos(a) * q * (west ? -1 : 1), Math.sin(e), Math.sin(a) * q, c); }

    /** Fertige Farbe eines Punktes: Atmosphäre, Nacht dazu, bei Regen grau. */
    private static int tone(int i, int k, float light, float night, float rain) {
        float[] v = AIR[i][k > AZ / 2 ? AZ - k : k]; double up = Math.max(0, Math.sin(ELEV[i])); double[] o = new double[3]; double[] dark = {.020 + .034 * (1 - up), .030 + .046 * (1 - up), .080 + .062 * (1 - up)};
        for (int j = 0; j < 3; j++) o[j] = Math.pow(1 - Math.exp(-v[j] * light), 1 / 2.2) + dark[j] * night * light;
        // tagsüber kräftigeres Blau und ein heller, bläulicher Horizont; bei tiefer Sonne etwas Purpur wie in echt
        double hi = smooth(.10f, .55f, (float) Math.sin(airFor)), lo = smooth(.22f, -.02f, (float) Math.sin(airFor)), hz = Math.pow(1 - up, 5) * hi; o[0] += (.70 * light - o[0]) * hz * .85; o[1] += (.83 * light - o[1]) * hz * .85; o[2] += (.95 * light - o[2]) * hz * .85;
        double g0 = o[0] * .3 + o[1] * .59 + o[2] * .11, sat = 1.22 + .10 * lo; for (int j = 0; j < 3; j++) o[j] = Math.max(0, g0 + (o[j] - g0) * sat); o[0] *= 1 + .05 * lo; o[1] *= 1 - .11 * lo * up - .05 * lo; o[2] *= 1 + .16 * lo * Math.min(1, up * 3);
        if (rain > 0) { double l = (o[0] * .3 + o[1] * .59 + o[2] * .11) * .62 + .015; o[0] += (l * .97 - o[0]) * rain * .92; o[1] += (l - o[1]) * rain * .92; o[2] += (l * 1.07 - o[2]) * rain * .92; }
        return 0xFF000000 | b(o[0]) << 16 | b(o[1]) << 8 | b(o[2]);
    }

    // Streuung in der Luft (blau) und an Dunst (weiß/orange um die Sonne), einfach gestreutes Sonnenlicht
    private static final double RG = 6360e3, RA = 6420e3, HR = 7994, HM = 1200, BM = 21e-6; private static final double[] BR = {5.8e-6, 13.5e-6, 33.1e-6};
    private static void air(double sunH) {
        double sx = Math.cos(sunH), sy = Math.sin(sunH);
        for (int i = 0; i <= EL; i++) for (int k = 0; k <= AZ / 2; k++) {
            double a = k * Math.PI * 2 / AZ, e = Math.max(ELEV[i], Math.toRadians(1.6)), dx = Math.cos(a) * Math.cos(e), dy = Math.sin(e); // die Sonne steht bei a = 0, die Rückseite ist gespiegelt
            double y0 = RG + 60, t = hit(0, y0, dx, dy, Math.sin(a) * Math.cos(e)), n = 10, st = t / n, or = 0, om = 0, mu = dx * sx + dy * sy; double[] sr = new double[3], sm = new double[3];
            for (int q = 0; q < n; q++) {
                double d = (q + .5) * st, px = dx * d, py = y0 + dy * d, pz = Math.sin(a) * Math.cos(e) * d, h = Math.sqrt(px * px + py * py + pz * pz) - RG, hr = Math.exp(-h / HR) * st, hm = Math.exp(-h / HM) * st; or += hr; om += hm;
                double lt = hit(px, py, sx, sy, 0, pz) / 6, lr = 0, lm = 0; boolean shade = false;
                for (int w = 0; w < 6; w++) { double f = (w + .5) * lt, lx = px + sx * f, ly = py + sy * f, lh = Math.sqrt(lx * lx + ly * ly + pz * pz) - RG; if (lh < 0) { shade = true; break; } lr += Math.exp(-lh / HR) * lt; lm += Math.exp(-lh / HM) * lt; }
                if (shade) continue;
                for (int j = 0; j < 3; j++) { double tau = BR[j] * (or + lr) + BM * 1.1 * (om + lm), at = Math.exp(-tau); sr[j] += at * hr; sm[j] += at * hm; }
            }
            double g = .76, pr = 3 / (16 * Math.PI) * (1 + mu * mu), pm = 3 / (8 * Math.PI) * ((1 - g * g) * (1 + mu * mu)) / ((2 + g * g) * Math.pow(1 + g * g - 2 * g * mu, 1.5));
            for (int j = 0; j < 3; j++) AIR[i][k][j] = (float) (24 * (sr[j] * BR[j] * pr + sm[j] * BM * Math.min(pm, 1.1) * .62));
        }
    }
    private static double hit(double x, double y, double dx, double dy, double dz) { return hit(x, y, dx, dy, dz, 0); }
    private static double hit(double x, double y, double dx, double dy, double dz, double z) { double b = x * dx + y * dy + z * dz, c = x * x + y * y + z * z - RA * RA; return -b + Math.sqrt(Math.max(0, b * b - c)); }

    // ------------------------------------------------------------ Sterne

    private static final int STARS = 1900; private static final float[][] STAR = new float[STARS][6];
    static {
        Random r = new Random(77); int[] tint = {0xFFFFFF, 0xCFE0FF, 0xAFC8FF, 0xFFF1D6, 0xFFD9A8, 0xFFFFFF};
        for (float[] s : STAR) { double y = r.nextDouble() * 2 - 1, a = r.nextDouble() * 6.2832, q = Math.sqrt(1 - y * y); s[0] = (float) (Math.cos(a) * q); s[1] = (float) y; s[2] = (float) (Math.sin(a) * q); double b = Math.pow(r.nextDouble(), 5); s[3] = (float) (.0030 + b * .0100); s[4] = (float) (.45 + b * .55); s[5] = tint[r.nextInt(tint.length)]; }
    }
    private static void stars(Pen p, Quaternionf q, float power, long time) {
        p.image(tex("star"), true); float t = System.currentTimeMillis() % 3_600_000L / 1000f; Vector3f d = new Vector3f();
        for (int i = 0; i < STARS; i++) { float[] s = STAR[i]; q.transform(d.set(s[0], s[1], s[2])); if (d.y < -.03f) continue; float low = smooth(-.02f, .16f, d.y), tw = 1 - .35f * (.5f + .5f * (float) Math.sin(t * (1.5 + i % 7) + i)) * (1.3f - low); p.sprite(d, s[3] * 1.7f, 0, a(Math.min(1, power) * s[4] * tw * low, (int) s[5])); }
    }
    private static void milky(Pen p, Quaternionf q, float power) {
        p.image(tex("milky"), true); Quaternionf k = new Quaternionf(q).rotateZ(1.05f).rotateY(.4f); int n = 40; Vector3f[] e = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
        for (int i = 0; i < n; i++) { for (int j = 0; j < 4; j++) { double a = (i + (j == 1 || j == 2 ? 1 : 0)) * Math.PI * 2 / n, w = j < 2 ? -.34 : .34; k.transform(e[j].set((float) (Math.cos(a) * Math.cos(w)), (float) Math.sin(w), (float) (Math.sin(a) * Math.cos(w)))); }
            for (int j = 0; j < 4; j++) p.t(e[j].x, e[j].y, e[j].z, (i + (j == 1 || j == 2 ? 1 : 0)) / (double) n, j < 2 ? 1 : 0, a(Math.min(1, power) * .62f * smooth(-.05f, .25f, e[j].y), 0xFFFFFF)); }
    }
    /** Ungefähr alle 9 Sekunden eine Sternschnuppe. */
    private static void shooting(Pen p, float power) {
        long now = System.currentTimeMillis(), slot = now / 9000; float t = (now % 9000) / 700f; if (t > 1) return; Random r = new Random(slot * 31); double a = r.nextDouble() * 6.28, e = .5 + r.nextDouble() * .6, w = r.nextDouble() * 6.28;
        Vector3f d = new Vector3f((float) (Math.cos(a) * Math.cos(e)), (float) Math.sin(e), (float) (Math.sin(a) * Math.cos(e))), side = new Vector3f((float) Math.cos(w), -.35f, (float) Math.sin(w)); side.sub(new Vector3f(d).mul(side.dot(d))).normalize(); Vector3f wide = new Vector3f(d).cross(side).normalize(.0016f);
        p.glow(); int n = 8; for (int i = 0; i < n; i++) { float h = t * .45f, l = .14f, f0 = h - l * i / n, f1 = h - l * (i + 1) / n; float a0 = power * (float) Math.sin(t * 3.14) * (1 - i / (float) n), a1 = power * (float) Math.sin(t * 3.14) * (1 - (i + 1) / (float) n); p.v(d.x + side.x * f0 + wide.x, d.y + side.y * f0 + wide.y, d.z + side.z * f0 + wide.z, a(a0, 0xE8F2FF)); p.v(d.x + side.x * f0 - wide.x, d.y + side.y * f0 - wide.y, d.z + side.z * f0 - wide.z, a(a0, 0xE8F2FF)); p.v(d.x + side.x * f1 - wide.x, d.y + side.y * f1 - wide.y, d.z + side.z * f1 - wide.z, a(a1, 0xE8F2FF)); p.v(d.x + side.x * f1 + wide.x, d.y + side.y * f1 + wide.y, d.z + side.z * f1 + wide.z, a(a1, 0xE8F2FF)); }
    }

    // ------------------------------------------------------------ Eigene Bilder

    private static int imageFog = -1;
    private static void images(ModConfig c, Pen p, float day, float rain) {
        SkyImages.Img d = SkyImages.get(c.playSkyDay), n = c.playSkyNight.equals(c.playSkyDay) ? d : SkyImages.get(c.playSkyNight);
        float turn = c.playSkyTurn / 360f + (c.playSkySpin ? System.currentTimeMillis() % 1_200_000L / 1_200_000f : 0); float dim = (1 - rain * .45f) * c.playSkyLight / 100f;
        // fehlt ein Bild (Normal), bleibt dort der Himmel von Minecraft
        if (n != null && day < 1) dome(p, n, turn, d == n ? 1 : 1 - day, dim); if (d != null && d != n && day > 0) dome(p, d, turn, n != null ? day : day, dim);
        int fd = d == null ? -1 : d.horizon, fn = n == null ? -1 : n.horizon; if (d == n && d != null) imageFog = dimmed(fd, dim); else if (fd >= 0 && (day >= .99f || fn < 0 && day > .5f)) imageFog = dimmed(fd, dim); else if (fn >= 0 && (day <= .01f || fd < 0 && day < .5f)) imageFog = dimmed(fn, dim); else if (fd >= 0 && fn >= 0) imageFog = dimmed(mix(0xFF000000 | fn, 0xFF000000 | fd, day), dim);
    }
    private static int dimmed(int c, float d) { d = Math.min(1, d); return (int) ((c >> 16 & 255) * d) << 16 | (int) ((c >> 8 & 255) * d) << 8 | (int) ((c & 255) * d); }
    private static void dome(Pen p, SkyImages.Img i, float turn, float alpha, float dim) {
        p.image(i.id, false); int g = Math.min(255, Math.round(255 * Math.min(1, dim))), col = a(alpha, g << 16 | g << 8 | g), az = 48, el = 24;
        for (int y = 0; y < el; y++) for (int x = 0; x < az; x++) { point(p, i, x, y, az, el, turn, col); point(p, i, x + 1, y, az, el, turn, col); point(p, i, x + 1, y + 1, az, el, turn, col); point(p, i, x, y + 1, az, el, turn, col); }
    }
    private static void point(Pen p, SkyImages.Img i, int x, int y, int az, int el, float turn, int col) {
        double f = x / (double) az, a = (f + turn) * Math.PI * 2, e = Math.PI * (y / (double) el - .5), v = .5 - e / Math.PI, u = f;
        if (!i.pano) { u = f * 2; if (u > 1) u = 2 - u; v = 1 - Math.max(0, (e + .05) / (Math.PI / 2 + .05)); } // normales Foto: zweimal um dich herum (gespiegelt), Unterkante am Horizont
        p.t(Math.cos(a) * Math.cos(e), Math.sin(e), Math.sin(a) * Math.cos(e), u, Math.max(.001, Math.min(.999, v)), col);
    }

    // ------------------------------------------------------------ Nordlichter

    private static void aurora(ModConfig c, Pen p, float power) {
        power *= c.playAuroraPower / 100f; if (power < .02f) return; p.glow(); double t = System.currentTimeMillis() % 86_400_000L / 1000. * c.playAuroraSpeed / 100; int c1 = c.playAuroraColor & 0xFFFFFF, c2 = c.playAuroraColor2 & 0xFFFFFF, n = 76;
        // vier Vorhänge in echter Höhe über dem Boden, dadurch stimmt die Perspektive auch über dir
        for (int k = 0; k < 4; k++) {
            double px = 0, pz = 0, pb = 0, ph = 0;
            for (int i = 0; i <= n; i++) {
                double u = i / (double) n * 2 - 1, x = u * 900, z = -120 - k * 170 + Math.sin(u * 3.1 + t * .05 + k * 2) * 130 + Math.sin(u * 8.3 - t * .09 + k) * 38 + Math.sin(u * 21 + t * .16) * 9;
                double ray = .45 + .55 * Math.pow(.5 + .5 * Math.sin(u * 46 + Math.sin(u * 13 + t * .3 + k) * 3 + t * .5), 1.6), wave = .35 + .65 * (.5 + .5 * Math.sin(u * 4.2 - t * .22 + k * 1.7)), edge = 1 - Math.pow(Math.abs(u), 5), b = ray * wave * edge * (k == 0 ? 1 : .8 - k * .1), h = 95 + 70 * ray + 25 * Math.sin(u * 5 + t * .1);
                if (i > 0) { double[][] lv = {{0, 0}, {.10, .85}, {.34, .52}, {.68, .2}, {1, 0}}; // unten heller Saum, nach oben auslaufend
                    for (int j = 0; j < 4; j++) { double l0 = lv[j][0], l1 = lv[j + 1][0], a0 = lv[j][1], a1 = lv[j + 1][1]; int q0 = mix(0xFF000000 | c1, 0xFF000000 | c2, Math.min(1, l0 * 1.5)) & 0xFFFFFF, q1 = mix(0xFF000000 | c1, 0xFF000000 | c2, Math.min(1, l1 * 1.5)) & 0xFFFFFF; curtain(p, px, 120 + ph * l0, pz, a(power * a0 * pb * .8, q0)); curtain(p, x, 120 + h * l0, z, a(power * a0 * b * .8, q0)); curtain(p, x, 120 + h * l1, z, a(power * a1 * b * .8, q1)); curtain(p, px, 120 + ph * l1, pz, a(power * a1 * pb * .8, q1)); } }
                px = x; pz = z; pb = b; ph = h;
            }
        }
    }
    private static void curtain(Pen p, double x, double y, double z, int c) { double l = 1 / Math.sqrt(x * x + y * y + z * z); p.v(x * l, y * l, z * l, c); }

    // ------------------------------------------------------------ Kleine Bilder, einmal berechnet

    private static final java.util.Map<String, Identifier> TEX = new java.util.HashMap<>();
    private static Identifier tex(String n) { return TEX.computeIfAbsent(n, k -> put("sky_" + k, switch (k) {
        case "sun" -> paint(64, (x, y) -> { double r = Math.hypot(x, y); return gray(smooth(.98f, .82f, (float) r)); });
        case "star" -> paint(32, (x, y) -> { double r = Math.hypot(x, y); return gray(Math.min(1, Math.exp(-r * r * 9) * 1.25)); });
        case "milky" -> galaxy();
        default -> paint(128, (x, y) -> { double r = Math.hypot(x, y); return r >= 1 ? 0xFF000000 : gray(Math.pow(1 - r, 2.6)); }); })); }
    private static Identifier moonTex(int phase) { return TEX.computeIfAbsent("moon" + phase, k -> put("sky_" + k, paint(128, (x, y) -> {
        double r = Math.hypot(x, y); if (r > .99) return 0; double z = Math.sqrt(1 - Math.min(1, r * r)), a = phase * Math.PI / 4; // 0 = Vollmond, 4 = Neumond
        double lit = x * Math.sin(a) + z * Math.cos(a), l = smooth(-.06f, .16f, (float) lit), n = noise(x * 2.1 + 5, y * 2.1 + 9) * .6 + noise(x * 6 + 1, y * 6 + 3) * .28 + noise(x * 17, y * 17) * .12, sea = smooth(.42f, .58f, (float) n), v = (.98 - .34 * sea - .05 * noise(x * 30, y * 30)) * (.80 + .20 * z);
        int g = b(v * (.02 + .98 * l)); return (int) (255 * smooth(.99f, .95f, (float) r) * Math.max(.06, l)) << 24 | g << 16 | Math.min(255, (int) (g * .985)) << 8 | (int) (g * .95); }))); }
    private static NativeImage galaxy() {
        int w = 512, h = 128; NativeImage o = new NativeImage(w, h, false); Random r = new Random(5);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            double v = (y / (double) h - .5) * 2, a = x * Math.PI * 2 / w, cx = Math.cos(a) * 3.2, cy = Math.sin(a) * 3.2; double n = 0, f = 1, s = 0; for (int k = 0; k < 5; k++) { double q = .5 / f; n += q * noise(cx * f + 20 + v * 1.6 * f, cy * f + 40 + k * 7); s += q; f *= 2; } n /= s;
            double band = Math.exp(-Math.pow(v * 2.1 + (n - .5) * .9, 2) * 2.2), dust = smooth(.50f, .72f, (float) (noise(cx * 3 + 90 + v * 5, cy * 3 + v * 3) * .6 + noise(cx * 8 + v * 9, cy * 8 + 33) * .4)) * Math.exp(-v * v * 9), core = Math.exp(-Math.pow(Math.min(a, Math.PI * 2 - a), 2) * 1.2), l = band * (.18 + .75 * n) * (.55 + .85 * core) * (1 - .78 * dust) * smooth(1, .72f, (float) Math.abs(v));
            double st = r.nextInt(90) == 0 ? r.nextDouble() * .5 * band : 0; o.setColorArgb(x, y, 0xFF000000 | b(l * (.80 + .25 * core) + st) << 16 | b(l * .74 + st) << 8 | b(l * (.98 - .22 * core) + st));
        }
        return o;
    }
    private interface Px { int at(double x, double y); }
    private static NativeImage paint(int n, Px f) { NativeImage o = new NativeImage(n, n, false); for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) o.setColorArgb(x, y, f.at((x + .5) / n * 2 - 1, (y + .5) / n * 2 - 1)); return o; }
    private static Identifier put(String n, NativeImage i) { Identifier id = Identifier.of("pvputils", "dynamic/" + n); MinecraftClient.getInstance().getTextureManager().registerTexture(id, new NativeImageBackedTexture(() -> "pvputils sky", i)); return id; }

    private static double noise(double x, double y) { int i = (int) Math.floor(x), j = (int) Math.floor(y); double a = x - i, b = y - j; a = a * a * (3 - 2 * a); b = b * b * (3 - 2 * b); return (rnd(i, j) * (1 - a) + rnd(i + 1, j) * a) * (1 - b) + (rnd(i, j + 1) * (1 - a) + rnd(i + 1, j + 1) * a) * b; }
    private static double rnd(int x, int y) { int h = x * 374761393 + y * 668265263; h = (h ^ h >>> 13) * 1274126177; return ((h ^ h >>> 16) & 0xFFFF) / 65535.; }
    private static float smooth(float a, float b, float v) { float t = Math.max(0, Math.min(1, (v - a) / (b - a))); return t * t * (3 - 2 * t); }
    private static int b(double v) { return Math.max(0, Math.min(255, (int) Math.round(v * 255))); }
    private static int gray(double v) { int g = b(v); return 0xFF000000 | g << 16 | g << 8 | g; }
    private static int a(double a, int rgb) { return b(a) << 24 | rgb & 0xFFFFFF; }
    private static int mix(int x, int y, double t) { t = Math.max(0, Math.min(1, t)); return 0xFF000000 | (int) ((x >> 16 & 255) + ((y >> 16 & 255) - (x >> 16 & 255)) * t) << 16 | (int) ((x >> 8 & 255) + ((y >> 8 & 255) - (x >> 8 & 255)) * t) << 8 | (int) ((x & 255) + ((y & 255) - (x & 255)) * t); }
}
