from lib import *
import random

def bird(name, main, tip, covert, arm, glow=0, k=.84, lit=0):
    """Vogelflügel mit drei Gelenken und drei Lagen Federn. Rechte Seite (+x), Ansatz am Schulterblatt."""
    m = Model(name); r = random.Random(5); X = lambda v: 1.4 + (v - 1.4) * k
    a = m.bone('a', (X(1.6), 20, -2.4), rot=(0, 0, 40)); b = m.bone('b', (X(9.2), 20, -2.4), 'a', rot=(0, 0, 12)); c = m.bone('c', (X(18.2), 20, -2.4), 'b', rot=(0, 0, -46))
    for bn, x0, x1, q in ((a, 1.2, 9.4, 1.7), (b, 9, 18.4, 1.5), (c, 18, 24.6, 1.2)): bn.box(X(x0), 20 - q / 2, -2.4 - q * .36, (x1 - x0) * k, q, q * .72, arm)
    def row(bone, x0, x1, n, l0, l1, a0, a1, w, z, mat):
        for i in range(n):
            t = i / max(1, n - 1); x = X(x0 + (x1 - x0) * t); ln = (l0 + (l1 - l0) * t) * k * r.uniform(.97, 1.03); an = a0 + (a1 - a0) * t
            bone.box(x - w / 2, 19.6 - ln, z - i * .05, w, ln, .3, mat, rot=(0, 0, an), pivot=(x, 19.6, z), skip='up')
    F1, F2, F3 = feather(main, tip, glow=glow, lit=lit), feather(covert, main, glow=glow * .5, lit=lit), feather(covert, covert, glow=glow * .3, lit=lit)
    row(c, 18.4, 24.8, 7, 14.5, 18, 14, 74, 2.5, -2.5, F1); row(b, 9.8, 18.2, 6, 11.5, 14.4, -36, -6, 2.5, -2.55, F1); row(a, 3.4, 9, 3, 9, 11, -58, -42, 2.5, -2.6, F1)
    for z, s in ((-3.0, -1), (-2.0, 1)):
        row(c, 18.4, 24.4, 6, 7.6, 8.4, 12, 62, 2.2, z, F2); row(b, 9.8, 18, 6, 6.6, 7.6, -34, -8, 2.2, z, F2); row(a, 3.2, 9, 3, 5.4, 6.4, -56, -42, 2.2, z, F2)
        z += s * .32; row(c, 18.6, 23.6, 4, 3.8, 3.8, 10, 46, 2, z, F3); row(b, 10, 17.8, 5, 3.6, 3.9, -32, -8, 2, z, F3); row(a, 3.2, 8.8, 3, 3.1, 3.4, -50, -40, 2, z, F3)
bird('engel', 0xF6F8FD, 0xDCE6F8, 0xFFFFFF, cloth(0xF4F0E6, .05, weave=0), lit=.45)
bird('phoenix', 0xFF8A1E, 0xFFE27A, 0xE23A12, cloth(0xB81E10, .08, weave=0), glow=.8)
bird('nachtfluegel', 0x2C2944, 0x9A5CFF, 0x211F30, cloth(0x1C1A28, .08, weave=0), glow=.9)

def skinmat(c, c2, ang, L0, L1, glow=0, vein=None):
    """Flughaut zwischen zwei Fingern: Spitze oben links, öffnet sich um ang Grad, unten geschwungen."""
    A, B = ramp(c, 9, .42, 1.25), ramp(c2, 9, .42, 1.25); V = ramp(vein if vein else c, 9, .4, 1.2)
    def f(q):
        if q.face not in ('north', 'south'): q.cut(np.ones_like(q.L)); return
        X = (q.w - 1 - q.x if q.face == 'north' else q.x) / q.D; Y = q.y / q.D; R = np.hypot(X, Y); th = np.degrees(np.arctan2(X, Y + 1e-6)); t = np.clip(th / ang, 0, 1)
        lim = (L0 * (1 - t) + L1 * t) * (1 - .20 * np.sin(t * np.pi)); L = .52 + (noise(q.w, q.h, q.seed, 5, 5) - .5) * .22 - .16 * np.sin(t * np.pi) + .12 * (t < .12) - .1 * (R > lim - 1.2)
        g = np.clip(R / max(L0, L1), 0, 1)[..., None]; i = np.clip((L * 9).astype(int), 0, 8); q.c = A[i] * (1 - g) + B[i] * g
        for tv, bend in ((.36, .07), (.68, -.06)):
            v = np.abs(t - tv - bend * np.sin(R * .45)) * R * math.radians(ang) < .26; v &= R > lim * .3; q.c[v] = V[np.clip((L[v] * 9 - 1).astype(int), 0, 8)]
            if glow: q.g[v] = glow
        q.cut((th > ang + 1.5) | (R > lim) | (R < .2))
    def w(q): q.D = 2; f(q)
    return w
def leathery(name, skin, skin2, bonec, claw, glow=0, vein=None, spikes=True, k=.86):
    m = Model(name); H, C = leather(bonec, rough=.12), horn(claw, claw, 9)
    a = m.bone('a', (1.6, 20, -2.6), rot=(0, 0, 44)); b = m.bone('b', (11.6 * k, 20, -2.6), 'a', rot=(0, 0, 8)); X = 21.5 * k
    a.box(1, 19, -3.5, 11.2 * k, 2, 1.8, H).box(1.4, 18.7, -3.7, 3.4, 2.6, 2.2, H); b.box(11 * k, 19.1, -3.4, 10.6 * k, 1.8, 1.6, H)
    b.cbox(X, 20, -2.6, 2.6, 2.6, 2.2, H)
    fing = [(-20, 17.5), (-50, 17), (-82, 15), (-114, 12.5)]   # Winkel im Gelenk c (0 = in Richtung Unterarm), Länge
    c = m.bone('c', (X, 20, -2.6), 'b', rot=(0, 0, -20))
    c.box(X - .6, 21, -3.2, 1.2, 1.6, 1.2, C, rot=(0, 0, 12), pivot=(X, 21, -2.6)); c.box(X - .4, 22.4, -3, .8, 1.5, .8, C, rot=(0, 0, 26), pivot=(X, 21.5, -2.6))
    for i, (an, L) in enumerate(fing):
        f = m.bone(f'f{i}', (X, 20, -2.6), 'c', rot=(0, 0, an + 90 - 0)); z = -2.6 - i * .02
        # Finger zeigt nach unten (-y), Gelenk dreht ihn
        f.box(X - .55, 20 - L * .55, z - .5, 1.1, L * .55, 1, H); f.box(X - .4, 20 - L, z - .38, .8, L * .46, .76, H); f.box(X - .28, 20 - L - 1.5, z - .25, .56, 1.7, .5, C)
        if i < 3:
            d = fing[i][0] - fing[i + 1][0]; L1 = fing[i + 1][1]; wd = max(L, L1) * math.sin(math.radians(d)) + .6
            f.box(X - wd, 20 - max(L, L1), z - .06, wd, max(L, L1), .12, flip(skinmat(skin, skin2, d, L, L1, glow, vein)), skip='up down west east')
    # letzte Haut bis zum Körper
    f = m.bones['f3']; an = 62; wd = 13; f.box(X - wd, 20 - 12.5, -2.7, wd, 12.5, .12, flip(skinmat(skin, skin2, an, 12.5, 14, glow, vein)), skip='up down west east')
def flip(mt):
    """Haut öffnet sich zur -x Seite."""
    def f(q):
        o = q.face; q.face = 'north' if o == 'south' else 'south' if o == 'north' else o; mt(q); q.face = o
    return f
leathery('drache', 0x4CB87A, 0x1F6E6A, 0x1C4A38, 0xE8DCB0, vein=0x2E8A66)
leathery('daemon', 0xB01A28, 0x4E0818, 0x2A161E, 0xE8DCC8, glow=.8, vein=0xE8401E)

def crystalwing(name, c, core):
    """Schwebende Kristall-Klingen, die von einem Kern ausgehen."""
    m = Model(name); q = m.bone('a', (3, 19, -3)); q.cbox(3.2, 19, -3.2, 2, 3, 1.4, metal(0x3A4058)); q.cbox(3.2, 19, -4, 1, 1.8, .5, lamp(core))
    for i, (an, L, d) in enumerate(((62, 19, 5), (38, 21, 5.4), (14, 18.5, 5.4), (-12, 15, 5), (-38, 11.5, 4.6))):
        b = m.bone(f'f{i}', (3.2, 19, -3.2), 'a', rot=(0, 0, an)); x = 3.2 + d; w = 2.9 - i * .18; C = blade(c, core)
        b.box(x, 19 - w / 2, -3.5, L * .62, w, .7, C); b.box(x + L * .62, 19 - w * .36, -3.42, L * .22, w * .72, .55, C); b.box(x + L * .84, 19 - w * .18, -3.35, L * .16, w * .36, .4, C); b.box(x - 1.4, 19 - w * .3, -3.42, 1.4, w * .6, .55, C)
crystalwing('aether', 0x4FB8FF, 0xD8F6FF)

def mecha(name):
    m = Model(name); P = lacquer(0x2B303C); W = lacquer(0xD9DEE8); O = metal(0x596072); G = lamp(0xFF7A2A)
    a = m.bone('a', (2, 19.5, -3), rot=(0, 0, 44)); a.box(1.2, 18.4, -4.2, 9, 2.4, 2.2, P).box(2.2, 20.4, -4, 6, .8, 1.8, W).cbox(2.4, 19.6, -3.1, 2.8, 3.4, 2.8, O).box(4.2, 18.9, -4.5, 4.4, .6, .4, G)
    b = m.bone('b', (10, 19.5, -3), 'a', rot=(0, 0, -30)); b.cbox(10.2, 19.6, -3.1, 2.6, 2.8, 2.6, O).box(11, 18.6, -4, 8, 2, 1.9, W).box(12.4, 18.2, -4.2, 4.2, .7, 2.3, P).box(12, 19.3, -4.25, 5.6, .5, .4, G)
    for i, (x, L, an) in enumerate(((18.4, 14, 26), (15.6, 13, 8), (12.8, 11.6, -10), (8, 10, -30), (5, 8, -46))):
        bn = 'b' if i < 3 else 'a'; f = m.bone(f'f{i}', (x, 19, -3.1), bn, rot=(0, 0, an)); y = 19
        f.box(x - 1.3, y - L * .62, -3.5, 2.6, L * .62, .9, on('north south', with_(W, lambda q: q.put((q.x == q.w // 2) & (q.y > 3) & (q.y < q.h - 3), 0x8E98AA)), P)); f.box(x - 1.05, y - L, -3.4, 2.1, L * .4, .7, P); f.box(x - .3, y - L * .96, -3.62, .6, L * .3, .2, G); f.box(x - .3, y - L * .96, -2.78, .6, L * .3, .2, G)
mecha('mecha')
