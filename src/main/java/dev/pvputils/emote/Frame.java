package dev.pvputils.emote;

import org.joml.Matrix3f;
import org.joml.Vector3f;

/**
 * Eine Körperhaltung. Maße in Skin-Pixeln wie bei den Cosmetics: y nach oben, z nach vorne, +x ist die linke Körperseite. Winkel in Grad.
 * Arme und Beine: {nach vorne oben, zur Seite hinaus, nach innen drehen}; Nummer 0 = rechts, 1 = links.
 */
public final class Frame {
    /** Ganzer Körper: Verschiebung, dann Drehung um die Höhe pivot (pitch nach vorne, yaw nach links, roll nach rechts) */
    public float x, y, z, pitch, yaw, roll, pivot = 12;
    /** Oberkörper ab der Hüfte: nach vorne beugen, zur Seite, drehen */
    public float bend, side, twist;
    /** Kopf: nicken (nach unten), drehen (nach links), neigen */
    public float nod, turn, tilt;
    public final float[][] arm = new float[2][3], leg = new float[2][3];
    /** true = Höhe selbst bestimmt; sonst stehen die Füße immer auf dem Boden */
    public boolean air;

    public Frame arms(double f, double o, double t) { return right(f, o, t).left(f, o, t); }
    public Frame right(double f, double o, double t) { set(arm[0], f, o, t); return this; }
    public Frame left(double f, double o, double t) { set(arm[1], f, o, t); return this; }
    public Frame legs(double rf, double ro, double lf, double lo) { set(leg[0], rf, ro, 0); set(leg[1], lf, lo, 0); return this; }
    public Frame head(double nod, double turn, double tilt) { this.nod = (float) nod; this.turn = (float) turn; this.tilt = (float) tilt; return this; }
    public Frame torso(double bend, double side, double twist) { this.bend = (float) bend; this.side = (float) side; this.twist = (float) twist; return this; }
    public Frame root(double pitch, double yaw, double roll) { this.pitch = (float) pitch; this.yaw = (float) yaw; this.roll = (float) roll; return this; }
    public Frame up(double y) { this.y = (float) y; air = true; return this; }
    private static void set(float[] a, double f, double o, double t) { a[0] = (float) f; a[1] = (float) o; a[2] = (float) t; }

    /** Gelenke der sechs Teile in Ruhe: Kopf, Körper, rechter Arm, linker Arm, rechtes Bein, linkes Bein */
    public static final float[][] JOINT = {{0, 24}, {0, 24}, {-5, 22}, {5, 22}, {-1.9f, 12}, {1.9f, 12}};
    private static float r(float d) { return (float) Math.toRadians(d); }
    private static Matrix3f turn(float x, float y, float z) { return new Matrix3f().rotateZ(r(z)).rotateY(r(y)).rotateX(r(x)); }

    /** Wie weit der Körper runter muss, damit der tiefere Fuß den Boden berührt. */
    public float ground() {
        if (air) return 0; float low = 99;
        for (float[] l : leg) low = Math.min(low, 12 - 12 * (float) (Math.cos(r(l[0])) * Math.cos(r(l[1])))); return -low;
    }
    /** Lage der sechs Teile: {Gelenk x, y, z, Drehung x, y, z (Bogenmaß, Reihenfolge z-y-x)} */
    public float[][] parts() {
        float[][] o = new float[6][6]; Matrix3f up = turn(bend, twist, -side);
        for (int i = 0; i < 6; i++) {
            Vector3f p = new Vector3f(JOINT[i][0], JOINT[i][1], 0); Matrix3f m;
            if (i == 0) m = turn(nod, turn, -tilt); else if (i == 1) m = new Matrix3f();
            else { float[] l = i < 4 ? arm[i - 2] : leg[i - 4]; int s = i % 2 == 1 ? 1 : -1; m = turn(-l[0], -l[2] * s, l[1] * s); }
            if (i < 4) { p.sub(0, 12, 0); up.transform(p); p.add(0, 12, 0); m = new Matrix3f(up).mul(m); }
            Vector3f e = m.getEulerAnglesZYX(new Vector3f()); o[i][0] = p.x; o[i][1] = p.y; o[i][2] = p.z; o[i][3] = e.x; o[i][4] = e.y; o[i][5] = e.z;
        }
        return o;
    }
}
