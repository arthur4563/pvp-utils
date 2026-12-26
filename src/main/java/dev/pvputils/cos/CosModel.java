package dev.pvputils.cos;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Modelle aus cos_models.json (gebaut mit tools/cos): Gelenke mit Quadern, jede Seite hat ihren Platz im Atlas. */
public final class CosModel {
    /** Bewegt ein Gelenk: m steht schon im Drehpunkt. */
    public interface Anim { void pose(String bone, Matrix4f m); }
    public static final Anim REST = (b, m) -> {};
    /** Fläche: Ecke, Achsen u und v, Richtung nach außen (12 Zahlen), Platz im Atlas, leuchtet? */
    private record Face(float[] p, float u0, float v0, float u1, float v1, boolean glow, boolean closed) {}
    private record Bone(String name, int parent, Vector3f pivot, float rx, float ry, float rz, Face[] faces) {}
    private static final Map<String, Bone[]> ALL = new HashMap<>();

    private CosModel() {}

    private static float[] f(JsonArray a) { float[] r = new float[a.size()]; for (int i = 0; i < r.length; i++) r[i] = a.get(i).getAsFloat(); return r; }

    static {
        try (var in = new InputStreamReader(CosModel.class.getResourceAsStream("/assets/pvputils/cos_models.json"), StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(in).getAsJsonObject(); float W = root.get("w").getAsFloat(), H = root.get("h").getAsFloat();
            for (var e : root.getAsJsonObject("models").entrySet()) {
                List<Bone> l = new ArrayList<>(); Map<String, Integer> idx = new HashMap<>();
                for (JsonElement be : e.getValue().getAsJsonArray()) {
                    JsonObject b = be.getAsJsonObject(); float[] o = f(b.getAsJsonArray("o")), r = f(b.getAsJsonArray("r")); List<Face> fs = new ArrayList<>();
                    for (JsonElement ce : b.getAsJsonArray("c")) cube(ce.getAsJsonObject(), fs, W, H);
                    idx.put(b.get("n").getAsString(), l.size());
                    l.add(new Bone(b.get("n").getAsString(), b.get("p").isJsonNull() ? -1 : idx.get(b.get("p").getAsString()), new Vector3f(o[0], o[1], o[2]), rad(r[0]), rad(r[1]), rad(r[2]), fs.toArray(new Face[0])));
                }
                ALL.put(e.getKey(), l.toArray(new Bone[0]));
            }
        } catch (Exception ex) { System.err.println("[BankPvP] Cosmetic-Modelle nicht lesbar: " + ex); }
    }
    private static float rad(float d) { return (float) Math.toRadians(d); }
    public static boolean has(String name) { return ALL.containsKey(name); }

    private static void cube(JsonObject c, List<Face> out, float W, float H) {
        float[] p = f(c.getAsJsonArray("p")), s = f(c.getAsJsonArray("s")), r = f(c.getAsJsonArray("r")), o = f(c.getAsJsonArray("o")); JsonArray uv = c.getAsJsonArray("f");
        Matrix4f m = new Matrix4f().translate(o[0], o[1], o[2]).rotateZ(rad(r[2])).rotateY(rad(r[1])).rotateX(rad(r[0])).translate(-o[0], -o[1], -o[2]);
        float x = p[0], y = p[1], z = p[2], w = s[0], h = s[1], d = s[2], X = x + w, Y = y + h, Z = z + d;
        // vorne, hinten, links, rechts, oben, unten (wie im Werkzeug)
        float[][] q = {{x, Y, Z, w, 0, 0, 0, -h, 0}, {X, Y, z, -w, 0, 0, 0, -h, 0}, {x, Y, z, 0, 0, d, 0, -h, 0}, {X, Y, Z, 0, 0, -d, 0, -h, 0}, {x, Y, z, w, 0, 0, 0, 0, d}, {x, y, Z, w, 0, 0, 0, 0, -d}};
        // Kasten mit sechs undurchsichtigen Seiten: seine Rückseiten sieht man nie (steht so im Werkzeug-Ergebnis)
        boolean closed = c.has("z");
        for (int i = 0; i < 6; i++) {
            if (uv.get(i).isJsonNull()) continue;
            float[] a = f(uv.get(i).getAsJsonArray()), g = q[i]; Vector3f e = m.transformPosition(new Vector3f(g[0], g[1], g[2])), u = m.transformDirection(new Vector3f(g[3], g[4], g[5])), v = m.transformDirection(new Vector3f(g[6], g[7], g[8]));
            Vector3f n = new Vector3f(v).cross(u); if (n.lengthSquared() < 1e-12f) continue; n.normalize();
            out.add(new Face(new float[]{e.x, e.y, e.z, u.x, u.y, u.z, v.x, v.y, v.z, n.x, n.y, n.z}, a[0] / W, a[1] / H, (a[0] + a[2]) / W, (a[1] + a[3]) / H, a[4] > 0, closed));
        }
    }

    /** Zeichnet ein Modell mit Bewegung. */
    public static void draw(Cos g, String name, Anim anim) {
        Bone[] l = ALL.get(name); if (l == null) return;
        Matrix4f base = g.m; Matrix4f[] ms = new Matrix4f[l.length];
        for (int i = 0; i < l.length; i++) {
            Bone b = l[i]; Matrix4f m = ms[i] = new Matrix4f(b.parent < 0 ? base : ms[b.parent]);
            m.translate(b.pivot).rotateZ(b.rz).rotateY(b.ry).rotateX(b.rx); anim.pose(b.name, m); m.translate(-b.pivot.x, -b.pivot.y, -b.pivot.z);
            boolean mirror = m.determinant3x3() < 0; float inv = 1 / (float) Math.sqrt(m.m00() * m.m00() + m.m01() * m.m01() + m.m02() * m.m02());
            for (Face f : b.faces) g.model(m, inv, mirror, f.p, f.u0, f.v0, f.u1, f.v1, f.glow, f.closed);
        }
    }
}
