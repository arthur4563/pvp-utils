from lib import *
def sides(b, x, y, z, w, h, d, mat, **k):
    """Vier gleiche Seiten um den Kopf: gegeben ist die Vorderseite."""
    for i in range(4): b.box(x, y, z, w, h, d, mat, rot=(0, i * 90, 0), pivot=(0, y, 0), **k)
GOLD, SILVER = metal(0xE8AE34), metal(0xB9C2D0)
def oct_(b, cx, cy, cz, r, h, mat, axis='y', **k):
    """Achteck aus drei/vier Quadern (rund, ohne Flackern)."""
    for i, (a, c, e) in enumerate(((r, r * .42, 0), (r * .42, r, .02), (r * .76, r * .76, .04))):
        if axis == 'y': b.box(cx - a, cy + e, cz - c, 2 * a, h - 2 * e, 2 * c, mat, **k)
        elif axis == 'x': b.box(cx + e, cy - a, cz - c, h - 2 * e, 2 * a, 2 * c, mat, **k)
        else: b.box(cx - a, cy - c, cz + e, 2 * a, 2 * c, h - 2 * e, mat, **k)

# ---- Krone
m = Model('krone'); b = m.bone('h')
def band(q):
    GOLD(q)
    if q.face in ('south', 'north'):
        q.put((q.y == 0) | (q.y == q.h - 1), 0xF9D777); q.put(q.y == q.h - 2, 0x9C6614)
        for cx, c in ((q.w // 2 - 1, 0xE0203C), (3, 0x2C7CF0), (q.w - 5, 0x2C7CF0)): q.put((q.x >= cx) & (q.x < cx + 2) & (q.y >= 1) & (q.y < 4), c, .55); q.put((q.x == cx) & (q.y == 1), 0xFFFFFF, .8)
sides(b, -4.8, 32, 4, 9.6, 2.4, .8, band)
for i in range(4):
    for x, h, w in ((0, 3.4, 1.8), (-2.6, 1.9, 1.3), (2.6, 1.9, 1.3)):
        r = (0, i * 90, 0); pv = (0, 32, 0); b.box(x - w / 2, 34.4, 4.08, w, h, .62, GOLD, rot=r, pivot=pv); b.box(x - w / 2 - .25, 34.4 + h, 4.0, w + .5, .9, .8, GOLD, rot=r, pivot=pv)
        if w > 1.5: b.box(-.45, 35.3, 4.6, .9, 1.2, .25, lamp(0xE0203C), rot=r, pivot=pv); b.box(-.4, 34.4 + h + .9, 4.1, .8, .8, .6, GOLD, rot=r, pivot=pv)
    b.box(4.0, 34.4, 4.0, .8, 2.6, .8, GOLD, rot=(0, i * 90, 0), pivot=(0, 32, 0)); b.box(3.85, 37, 3.85, 1.1, 1.1, 1.1, cloth(0xF6F0E4, .03, weave=0), rot=(0, i * 90, 0), pivot=(0, 32, 0))
b.box(-4, 32.2, -4, 8, 3, 8, cloth(0x8E1230, .1)); b.box(-3, 35.2, -3, 6, .9, 6, cloth(0x9E1636, .1))

# ---- Heiligenschein
m = Model('heiligenschein'); b = m.bone('ring', (0, 36.6, 0)); b2 = m.bone('ring2', (0, 36.6, 0))
for i in range(20): b.box(-.92, 36.1, 4.6, 1.84, .95, .95, lamp(0xFFD658), rot=(0, i * 18, 0), pivot=(0, 36.6, 0))
for i in range(6): b2.box(-.3, 36.35, 5.9, .6, .45, 1.5, lamp(0xFFF0B0), rot=(0, i * 60, 0), pivot=(0, 36.6, 0))

# ---- Dämonenhörner und Drachenhörner
def hornchain(b, base, segs, mat, tip):
    """Horn aus Gliedern: (Länge, Dicke, Knick z, Knick x)."""
    import numpy as np
    for s in (1, -1):
        M = np.eye(4); M[:3, 3] = (base[0], base[1], base[2]); az = ax = 0; p = np.array(base, float)
        for i, (L, t, kz, kx) in enumerate(segs):
            az += kz; ax += kx; mt = tip if i >= len(segs) - 2 else mat; c = tuple(p); b.box(c[0] * s - t / 2, c[1] - .25, c[2] - t / 2, t, L + .5, t, mt, rot=(ax, 0, az * s), pivot=(c[0] * s, c[1], c[2])); p = p + rotm((ax, 0, az)) @ np.array([0, L, 0])
m = Model('hoerner'); b = m.bone('h'); H = horn(0x2A2028, 0x2A2028, 4); T = with_(horn(0x5A1420, 0x5A1420, 4), lambda q: q.g.__setitem__(slice(None), .55))
hornchain(b, (3, 31.4, 1.4), [(1.8, 2.3, -40, 8), (1.8, 2, -14, 6), (1.8, 1.7, 24, 4), (1.8, 1.3, 28, 2), (1.6, .95, 24, 0), (1.3, .6, 14, 0)], H, T); b.both(1.7, 31.3, .1, 2.8, .9, 2.8, leather(0x1A1218))
m = Model('drachenhoerner'); b = m.bone('h'); H = horn(0xD8CCA8, 0xD8CCA8, 4); T = horn(0x5C4A3A, 0x5C4A3A, 4)
hornchain(b, (2.8, 31.6, .4), [(2.2, 2.2, -14, -58), (2.4, 1.9, -6, -14), (2.4, 1.6, 4, 10), (2.2, 1.2, 8, 20), (1.8, .8, 8, 20)], H, T); hornchain(b, (4.3, 28.6, -2.2), [(1.8, 1.5, -66, -34), (1.9, 1.2, 12, -10), (1.7, .7, 14, 10)], H, T)

# ---- Kopfhörer
m = Model('kopfhoerer'); b = m.bone('h'); K = lacquer(0x23262F); Pd = leather(0x14151A, rough=.06); Gm = metal(0x6A7284)
b.box(-4.7, 33.2, -1.1, 9.4, .9, 2.2, K).box(-3.9, 32.6, -.9, 7.8, .7, 1.8, Pd).both(4.5, 31.8, -1, .9, 2, 2, K, rot=(0, 0, -20), pivot=(4.7, 33.4, 0)).both(4.9, 28.8, -.6, .7, 3.6, 1.2, Gm)
for s in (1, -1):
    x = 4.35 if s > 0 else -5.55; oct_(b, x, 27.6, 0, 2.3, 1.2, Pd, 'x'); oct_(b, 5.4 if s > 0 else -6.6, 27.6, 0, 2.6, 1.2, K, 'x')
    for i in range(8): b.box(6.45 if s > 0 else -6.75, 27.6 + 1.55, -.72, .3, .5, 1.44, lamp(0x8B5CF6), rot=(i * 45, 0, 0), pivot=(6.5 * s, 27.6, 0))
    oct_(b, 6.5 if s > 0 else -6.75, 27.6, 0, .9, .25, Gm, 'x')
b.box(-6.2, 25.6, 1.2, .5, .5, 4.2, K, rot=(-14, -24, 0), pivot=(-6, 25.8, 1.2)); b.box(-5.0, 24.6, 4.6, 1.5, 1, 1, Pd, rot=(0, -30, 0))

# ---- Snapback
m = Model('snapback'); b = m.bone('h'); C1, C2 = cloth(0x1F2430, seam=True), cloth(0x8B5CF6)
def front(q):
    C1(q)
    if q.face == 'south': q.art(['  XX  ', ' XYYX ', 'XY  YX', 'XY  YX', ' XYYX ', '  XX  '], {'X': 0x8B5CF6, 'Y': 0xC9B2FF}, y0=2)
    if q.face != 'up' and q.face != 'down': q.put(((q.x % 7) == 6) & (q.y < q.h - 1) & (q.face != 'south'), 0x151924)
b.box(-4.7, 30.6, -4.7, 9.4, 3.2, 9.4, front); b.box(-4.1, 33.8, -4.1, 8.2, 1, 8.2, C1); b.box(-3, 34.8, -3, 6, .5, 6, C1); b.cbox(0, 35.5, 0, 1.2, .5, 1.2, C2)
b.box(-4.4, 30.5, 4.5, 8.8, .6, 4.6, on('up down', with_(C2, lambda q: q.put(((q.y % 3) == 1) & (q.face == 'up') & (q.x > 0) & (q.x < q.w - 1), 0x7445DE)), C2), rot=(9, 0, 0), pivot=(0, 30.8, 4.6)); b.box(-3.6, 30.45, 9.0, 7.2, .55, .9, C2, rot=(9, 0, 0), pivot=(0, 30.8, 4.6)); b.box(-2, 31, -5, 4, 1.2, .5, C2)

# ---- Beanie
m = Model('beanie'); b = m.bone('h')
def knit(c):
    r = ramp(c, 8, .5, 1.2)
    def f(q): q.base(.05, .1, .05, 3, 3); q.L += np.where((q.x % 4) < 2, .10, -.10) + .05 * (((q.y + (q.x % 4 < 2) * 1) % 3) == 0); q.paint(r)
    return f
b.box(-4.9, 30.2, -4.9, 9.8, 2.6, 9.8, knit(0x3C4254)); b.box(-4.6, 32.8, -4.6, 9.2, 1.9, 9.2, knit(0x596178)); b.box(-3.8, 34.7, -3.8, 7.6, 1.2, 7.6, knit(0x596178)); b.box(-2.4, 35.9, -2.4, 4.8, .7, 4.8, knit(0x596178))
p = m.bone('pom', (0, 36.4, 0)); oct_(p, 0, 36.5, 0, 1.7, 3, fur(0xF2EEE6)); b.box(1.5, 30.8, 4.85, 2.4, 1.5, .25, leather(0xA8683A, 0xF0D8B0))

# ---- Zylinder
m = Model('zylinder'); b = m.bone('h'); S = with_(cloth(0x1E1D26, .05, weave=.015), lambda q: None); R = cloth(0x7A1C34, .04, weave=.02)
oct_(b, 0, 32, 0, 6.9, .7, S); b.both(5.9, 32.3, -3.4, 1.1, .8, 6.8, S, rot=(0, 0, 22), pivot=(5.9, 32.4, 0)); oct_(b, 0, 32.7, 0, 4.5, 6.8, S); oct_(b, 0, 39.4, 0, 4.75, .6, S); oct_(b, 0, 32.7, 0, 4.68, 1.8, R)
b.box(4.4, 32.6, -.9, .9, 2.2, 1.8, GOLD); f = m.bone('feder', (4.6, 33.4, -1.4), rot=(-24, 0, -14)); f.box(4.5, 33.4, -2.4, .3, 6, 2.2, on('west east', lambda q: (q.base(.04, .1, 0), q.paint(ramp(0xD9C7A0)), q.put(q.x == q.w // 2, 0x8A6A3A), q.cut((q.y < 3) & (np.abs(q.x - 1.5) > q.y * .7 + .6))), leather(0xD9C7A0)))

# ---- Samurai-Helm
m = Model('kabuto'); b = m.bone('h'); L = lacquer(0x23242E); RD = cloth(0xA3182A)
def bowl(q): lacquer(0x23242E)(q); q.put((q.x % 5 == 4) & (q.face not in ('up', 'down')), 0x12131A); q.put((q.x % 5 == 2) & (q.y == q.h - 2) & (q.face not in ('up', 'down')), 0xE8B84A)
b.box(-4.8, 30.4, -4.8, 9.6, 3, 9.6, bowl).box(-4, 33.4, -4, 8, 1.6, 8, bowl).box(-2.6, 35, -2.6, 5.2, .9, 5.2, L); oct_(b, 0, 35.9, 0, 1.1, .7, GOLD)
b.box(-5.1, 30, 4.5, 10.2, .9, 2.2, lacquer(0x23242E, 0xE8B84A), rot=(18, 0, 0), pivot=(0, 30.5, 4.6))
def plate(q):
    lacquer(0x2C2E3A)(q)
    if q.face in ('south', 'north', 'east', 'west'): q.put((q.x % 4 == 1) & (q.y > 0), 0xB81E32); q.put(q.y == q.h - 1, 0xD9A43C)
for i, (y, o, an) in enumerate(((29.0, 4.9, 14), (27.3, 5.5, 22), (25.7, 6.2, 30))):
    b.both(o, y, -4.6 - i * .3, .5, 1.9, 7.4 + i * .3, plate, rot=(0, 0, an), pivot=(o, y + 1.9, 0)); b.box(-o - .2, y, -o - .5, 2 * o + .4, 1.9, .5, plate, rot=(an, 0, 0), pivot=(0, y + 1.9, -o))
b.both(5, 29.6, 2.6, .7, 2.8, 2.4, lacquer(0x23242E, 0xE8B84A), rot=(0, 34, 0), pivot=(5, 30, 2.8))
for i, (x, y, an, L_) in enumerate(((.9, 33, -58, 2.6), (3, 34.3, -34, 2.8), (4.6, 36.6, -10, 2.8), (5.1, 39.2, 12, 2.4))): b.both(x - (1.5 - i * .3) / 2, y, 5.0, 1.5 - i * .3, L_ + .4, .5, GOLD, rot=(0, 0, an), pivot=(x, y, 5.2))
b.box(-1.2, 31.6, 4.7, 2.4, 2.4, .9, GOLD).box(-.6, 32.2, 5.5, 1.2, 1.2, .3, lamp(0xE0203C)); b.both(4.3, 24, 1.6, .5, 5.6, .5, RD)

# ---- Fuchsohren
m = Model('fuchsohren'); O, W_ = fur(0xE0742A), fur(0xF8EEDD)
for s, n in ((1, 'l'), (-1, 'r')):
    e = m.bone(n, (2.7 * s, 32, .2), rot=(0, 0, -12 * s)); x = 2.7 * s
    for i, (w, h, y) in enumerate(((3.6, 1.6, 0), (3, 1.4, 1.6), (2.2, 1.3, 3), (1.3, 1.1, 4.3))): e.box(x - w / 2, 32 + y - .2, -.6, w, h + .1, 1.4, O if i < 3 else fur(0x3A2620))
    for w, h, y in ((2.4, 1.6, .2), (1.8, 1.3, 1.8), (1, 1, 3.1)): e.box(x - w / 2, 32 + y - .2, .72, w, h, .22, W_)

# ---- Weihnachtsmütze
m = Model('weihnachten'); b = m.bone('h'); RC, FU = cloth(0xC01C2C, .09), fur(0xF6F2EA, rough=.12)
b.box(-5, 30.6, -5, 10, 2.5, 10, FU).box(-4.4, 33.1, -4.4, 8.8, 1.8, 8.8, RC); b1 = m.bone('z1', (0, 34.6, 0), 'h', rot=(0, 0, -16)); b1.box(-3.6, 34.2, -3.6, 7.2, 2.4, 7.2, RC); b2 = m.bone('z2', (0, 36.4, 0), 'z1', rot=(0, 0, -26)); b2.box(-2.7, 36, -2.7, 5.4, 2.6, 5.4, RC); b3 = m.bone('z3', (0, 38.4, 0), 'z2', rot=(0, 0, -38)); b3.box(-1.8, 38, -1.8, 3.6, 3, 3.6, RC); b4 = m.bone('z4', (0, 40.8, 0), 'z3', rot=(0, 0, -30)); b4.box(-1.1, 40.4, -1.1, 2.2, 2.6, 2.2, RC); oct_(b4, 0, 42.8, 0, 1.6, 2.8, FU)

# ---- Zauberhut
m = Model('zauberhut'); b = m.bone('h'); r = ramp(0x33307A)
def star(q):
    cloth(0x34307C, .08)(q); k = np.random.RandomState(q.seed)
    if q.face != 'down':
        for _ in range(max(1, q.w * q.h // 60)): x, y = k.randint(0, q.w), k.randint(0, q.h); q.put((q.x == x) & (q.y == y), 0xFFE9A0, 1)
oct_(b, 0, 32, 0, 7.4, .8, star); b.both(6.4, 32.2, -3.2, 1.2, .8, 6.4, star, rot=(0, 0, 16), pivot=(6.4, 32.4, 0)); oct_(b, 0, 32.8, 0, 4.7, 2, star); oct_(b, 0, 32.8, 0, 4.86, 1.3, leather(0x7A4A26, 0xE8C48A)); b.box(-1.3, 32.7, 4.75, 2.6, 1.6, .5, GOLD).box(-.6, 33.1, 5.05, 1.2, .8, .3, leather(0x3A2414))
z1 = m.bone('z1', (0, 34.6, 0), 'h', rot=(-8, 0, 0)); oct_(z1, 0, 34.4, 0, 3.7, 2.4, star); z2 = m.bone('z2', (0, 36.6, 0), 'z1', rot=(-14, 0, 8)); oct_(z2, 0, 36.4, 0, 2.7, 2.4, star); z3 = m.bone('z3', (0, 38.6, 0), 'z2', rot=(-24, 0, 12)); z3.box(-1.6, 38.3, -1.6, 3.2, 2.4, 3.2, star); z4 = m.bone('z4', (0, 40.4, 0), 'z3', rot=(-30, 0, 10)); z4.box(-.9, 40.1, -.9, 1.8, 2.4, 1.8, star)
