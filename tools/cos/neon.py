"""Viertes Paket: Pixel, Neon, Technik und Gold."""
from lib import *
from hats import oct_, sides, GOLD, SILVER, hornchain
from more import gem, trim
from pets import eye
from pro import kb, katana, K
from kit import tail, boot, chain, per
N8 = [0xFF2D6F, 0xFF8A1F, 0xFFE14D, 0x4BFF7A, 0x35E0FF, 0x5B7BFF, 0xB45CFF, 0xFF7AD9]
def mixc(a, b, t): v = rgb(a) * (1 - t) + rgb(b) * t; return int(v[0]) << 16 | int(v[1]) << 8 | int(v[2])
def hue(h, s=.78, v=1.): r = colorsys.hsv_to_rgb(h % 1, s, v); return int(r[0] * 255) << 16 | int(r[1] * 255) << 8 | int(r[2] * 255)
def vox(c, glow=.75):
    """Leuchtender Pixel-Würfel: heller Rand oben, dunkler unten."""
    r = ramp(c, 7, .62, 1.25, .03)
    def f(q): q.base(.02, .16, .2, 6, 6); q.L += .08; q.paint(r); q.g[:] = glow
    return f
def glassy(c, c2=None):
    """Verspiegeltes Visier: Verlauf mit zwei Lichtstreifen."""
    a = ramp(c, 9, .35, 1.5, .05)
    def f(q):
        v = q.y / max(1, q.h - 1); q.L = .82 - .6 * v; d = (q.x + q.y * .8) % 15; q.L += .3 * (d < 2.2) + .14 * ((d > 3.4) & (d < 4.4)); q.paint(a); q.g[:] = .25 * (d < 2.2)
        if c2 is not None: q.c = q.c * (1 - .45 * v[..., None]) + rgb(c2) * .45 * v[..., None]
    return f
def glowy(m, v): return with_(m, lambda q: q.g.__setitem__(slice(None), v))
DARK, MID, JT = lacquer(0x1E212B), lacquer(0x343A48), metal(0x6A7388)
CY, MG = lamp(0x2CF0FF), lamp(0xFF3CA0)

# =============================================================== Kopf
# ---- Astronautenhelm
m = Model('astro'); b = m.bone('h'); W = lacquer(0xEEF1F6); 
b.box(-5, 31.4, -5, 10, 1.7, 10, W).box(-4.1, 32.9, -4.1, 8.2, .7, 8.2, W).both(4.15, 23.7, -5, .95, 7.9, 8.6, W).box(-5, 23.7, -5.15, 10, 7.9, 1, W).box(-5.3, 22.9, -5.3, 10.6, 1.3, 10.6, JT)
b.box(-5.1, 24.1, 3.6, 10.2, 1.3, 1.6, W).box(-5.1, 31, 3.6, 10.2, 1.3, 1.7, W).both(4.1, 25.2, 3.6, 1, 6, 1.7, W).box(-4.3, 25.2, 4.1, 8.6, 6, .8, glassy(0xE8A02C, 0x5A2A7A)).box(-3.6, 25.8, 4.75, 7.2, 4.8, .25, glassy(0xF2B43C, 0x7A3A8A))
b.both(5, 26.2, -1.8, .7, 3.6, 3.6, JT).both(5.6, 27, -1, .35, 2, 2, lamp(0xFF5A2A)).box(4.9, 30.2, -.35, .5, 4.6, .5, JT).cbox(5.15, 35, -.1, 1, 1, 1, lamp(0xFF3A3A)).box(-3.2, 32.35, 3.9, 6.4, .7, 1.25, MID).both(1.4, 32.45, 5.1, 1.3, .45, .25, lamp(0xDFF6FF)).box(-1.4, 23.95, 5.2, 2.8, 1, .3, on('south', lambda q: (q.L.__iadd__(0), lacquer(0x2A5AD8)(q), q.put(q.y == q.h // 2, 0xFFFFFF)), MID))
# ---- Walküre
m = Model('valkyrie'); b = m.bone('h'); SV = metal(0xC4CEDC, .02, .34)
b.box(-4.6, 29.4, -4.6, 9.2, 3.2, 9.2, trim(SV, 0xE0A834)).box(-3.8, 32.4, -3.8, 7.6, .9, 7.6, SV).box(-.55, 25.6, 4.35, 1.1, 5.4, .7, trim(SV, 0xE0A834)).box(-.45, 32, -4.4, .9, 1.9, 9, GOLD).cbox(0, 31, 4.9, 1.7, 1.7, .8, gem(0x3C8CFF), rot=(0, 0, 45)).both(4.35, 25.4, -2.6, .5, 4.4, 4.4, trim(SV, 0xE0A834)).both(3, 29.2, 4.4, 1.5, .9, .5, GOLD)
FW = feather(0xFFFFFF, 0xC8DCF8, lit=.12)
for i in range(6):
    L = 8.4 - i * .85; b.both(4.7, 30.4 - i * .75 - L, -1 - i * .55, .5, L, 2.1, lambda q: (FW(q) if q.face in ('south', 'north') else FW(q)), rot=(136 - i * 12, 0, 13 - i * 1.4), pivot=(4.9, 30.4 - i * .75, -.6 - i * .35))
b.both(4.55, 28.6, -1.9, 1, 3, 3, GOLD).both(5.4, 29.3, -1.2, .3, 1.6, 1.6, gem(0x3C8CFF))
# ---- Spartaner
m = Model('spartaner'); b = m.bone('h'); BR = metal(0xC88A3C, .03, .3)
b.box(-4.7, 28.6, -4.7, 9.4, 3.9, 9.4, trim(BR, 0x7A4A18)).box(-3.9, 32.3, -3.9, 7.8, .8, 7.8, BR).box(-4.7, 23.8, -4.8, 9.4, 5, 1, BR).both(4.1, 23.2, -4, .75, 6, 6.2, BR).both(1.75, 22.6, 3.9, 2.9, 6.2, .8, trim(BR, 0x7A4A18)).box(-.6, 25, 4.3, 1.2, 4.2, .8, BR).box(-4.75, 29, 4.35, 9.5, .7, .6, GOLD)
RP = fur(0xC01828, rough=.16)
for i in range(9):
    t = -1.35 + i * .36; y, z = 31.6 + 1.9 * math.cos(t), 4.9 * math.sin(-t) * 1.02; b.box(-.75, y - .2, z - 1, 1.5, 4.1 - abs(i - 4) * .12, 2.1, RP, rot=(-math.degrees(t) * .9, 0, 0), pivot=(0, y, z)); b.box(-.5, y - .9, z - .8, 1, 1.1, 1.6, GOLD, rot=(-math.degrees(t) * .9, 0, 0), pivot=(0, y, z))
# ---- Neon-Krone: zwei schwebende Ringe aus Segmenten und Zacken
m = Model('neonkrone'); a, c = m.bone('a'), m.bone('b')
for i in range(8):
    an = i * 45; a.box(-1.75, 33.6, 4.9, 3.5, .55, .5, CY, rot=(0, an, 0), pivot=(0, 33.6, 0)); a.box(-.3, 34.1, 4.95, .6, 2.9 if i % 2 == 0 else 1.7, .4, CY, rot=(0, an, 0), pivot=(0, 33.6, 0)); a.cbox(0, 37.4 if i % 2 == 0 else 36.2, 5.15, .8, .8, .5, lamp(0xE8FFFF), rot=(0, an, 0), pivot=(0, 33.6, 0))
    c.box(-1.2, 32.5, 5.5, 2.4, .35, .35, MG, rot=(0, an + 22.5, 0), pivot=(0, 32.5, 0))
# ---- Drachenkaiser
m = Model('drachenkaiser'); b = m.bone('h'); RG = gem(0xE0203A)
sides(b, -4.7, 30, 4.2, 9.4, 2, .6, with_(GOLD, lambda q: q.put((q.y == q.h - 1) | ((q.x % 6 == 2) & (q.y == 1)), 0x8A5A14)))
for i in range(4): b.cbox(0, 31.1, 4.9, 1.5, 1.5, .7, RG, rot=(0, i * 90, 0), pivot=(0, 31, 0)); b.box(-1, 31.8, 4.25, 2, 3.4 if i == 0 else 2.2, .55, GOLD, rot=(0, i * 90, 0), pivot=(0, 31, 0)); b.cbox(0, 35.6 if i == 0 else 34.3, 4.5, 1.1, 1.1, .6, GOLD, rot=(0, i * 90, 0), pivot=(0, 31, 0))
for i in range(4): b.box(-.7, 31.8, 5.2, 1.4, 1.6, .5, GOLD, rot=(0, 45 + i * 90, 0), pivot=(0, 31, 0))
b.cbox(0, 35.6, 4.9, .8, .8, .4, RG); hornchain(b, (3.4, 31.4, -1.6), [(2.2, 1.7, -34, -26), (2.2, 1.45, -6, -16), (2.1, 1.15, 14, -10), (1.9, .85, 18, 6), (1.7, .5, 14, 14)], horn(0x2A1C1C, 0x2A1C1C, 3), glowy(horn(0xFF8A2A, 0xFFD25A, 3), .6))
# ---- Pixel-Krone: Würfel einzeln, schweben
m = Model('pixelkrone')
for i in range(12):
    an = math.radians(i * 30); b = m.bone(f'k{i:x}', (math.sin(an) * 4.9, 32.6, math.cos(an) * 4.9)); hh = (3, 1, 2)[i % 3]
    for j in range(hh): b.cbox(math.sin(an) * 4.9, 32.4 + j * 1.35, math.cos(an) * 4.9, 1.3, 1.3, 1.3, vox(hue(i / 12 + j * .04)), rot=(0, i * 30, 0))

# =============================================================== Gesicht
m = Model('pixelbrille'); b = m.bone('h'); BK = lambda q: (q.L.__setitem__(slice(None), .3), q.paint(ramp(0x14141C, 6, .7, 1.3)))
G0 = ['##################', '##o#o###.##o#o####', '.##o#o#...##o#o##.', '..#####....#####..']
def pg(q):
    BK(q)
    if q.face == 'south':
        rows = ['#' * 18, '#wbw####.#wbw#####', '.#wbw##...#wbw###.', '..####.....####...']; pal = {'.': None, '#': 0x0C0C14, 'w': 0xF4F8FF, 'b': 0x4A5468}; q.art(rows, pal, 0, 0, 'w')
b.box(-4.5, 26.4, 4.15, 9, 2, .55, pg, dens=2, skip='up down north').both(4.05, 27.8, -2.4, .5, .6, 7, BK).box(-4.5, 28.1, 4.05, 9, .4, .3, BK)
m = Model('kintsugi'); b = m.bone('h')
def kin(q):
    r = ramp(0xF2EEE6, 8, .55, 1.06, .04); q.base(.04, .16, .08, 5, 5); q.paint(r)
    if q.face == 'south':
        x, y = q.x / q.w * 2 - 1, q.y / q.h; ey = lambda cx: ((np.abs(x - cx) < .22) & (np.abs(y - .42 - np.abs(x - cx) * .18 * np.sign(cx) * np.sign(x - cx) * -1) < .055)); m1 = ey(-.42) | ey(.42); q.put(m1, 0x0A0A12); q.put((np.abs(x) < .16) & (np.abs(y - .8) < .025), 0xB0202E)
        for pts in ([(-1, .1), (-.55, .22), (-.42, .4), (-.6, .62), (-.3, .8), (-.36, 1)], [(-.55, .22), (-.1, .12), (.1, 0)], [(1, .55), (.6, .6), (.42, .42)], [(.6, .6), (.35, .78), (.5, 1)], [(-.6, .62), (-1, .72)]):
            for (a0, b0), (a1, b1) in zip(pts, pts[1:]): t = np.clip(((x - a0) * (a1 - a0) + (y - b0) * (b1 - b0)) / ((a1 - a0) ** 2 + (b1 - b0) ** 2), 0, 1); dd = np.hypot((x - a0 - t * (a1 - a0)) * q.w / 2, (y - b0 - t * (b1 - b0)) * q.h); q.put(dd < .62, 0xF0B63C, .55)
b.box(-4.35, 24, 4.05, 8.7, 8, .7, kin, dens=4).box(-2.8, 23.4, 4.05, 5.6, .7, .7, lacquer(0xE8E2D6), dens=4).both(4.1, 27.6, -4.4, .35, .8, 8.6, cloth(0x9A1424)).box(-4.4, 27.6, -4.6, 8.8, .8, .35, cloth(0x9A1424))
m = Model('neonmaske'); b = m.bone('h')
def nm(q):
    lacquer(0x14151C)(q)
    if q.face == 'south': q.art(['c...c....c...c', '.c.c......c.c.', '..c........c..', '.c.c......c.c.', 'c...c....c...c', '..............', '..............', 'm............m', '.m.m.m..m.m.m.', '..mmmmmmmmmm..', '...m.m..m.m...'], {'c': 0x2CF0FF, 'm': 0xFF3CA0}, None, 3, 'cm')
b.box(-4.4, 24, 4.05, 8.8, 7.6, .75, nm, dens=2).box(-3.2, 23.2, 4.05, 6.4, .9, .7, lacquer(0x14151C)).both(4.1, 25, 1.4, .5, 5.4, 3.2, lacquer(0x1C1E28)).box(-4.5, 27.4, -4.6, 9, 1, .35, MID).both(4.15, 27.4, -4.4, .35, 1, 6, MID)

# =============================================================== Rücken
# ---- Pixel-Flügel: Spalten von Würfeln, jede bewegt sich für sich
SH = ['.........###', '......######', '...#########', '.###########', '############', '.###########', '..#########.', '...#######..', '....#####...', '.....###....']
m = Model('pixelfl'); a = m.bone('a', (1.6, 19.4, -2.6)); pr = 'a'
for i in range(12):
    b = m.bone(f'c{i:x}', (1.8 + i * 1.62, 20, -3), pr); pr = f'c{i:x}'
    for j, row in enumerate(SH):
        if row[i] == '#': k = i / 12 + j * .035; b.cbox(2.6 + i * 1.62, 27 - j * 1.62, -3.3, 1.48, 1.48, 1.1, vox(hue(.95 - k * .85, .74), .55))
# ---- Uhrwerk
m = Model('uhrwerk'); BZ, BZ2, DB = metal(0xC08A3A, .03, .28), metal(0x9A5A2C, .03, .26), metal(0x3A3038)
def gear(b, x, y, z, r, d, mat, n, hub=DB):
    oct_(b, x, y, z, r, d, mat, 'z')
    for i in range(n): b.box(x - r * .16, y + r * .9, z + .05, r * .32, r * .34, d - .1, mat, rot=(0, 0, i * 360 / n), pivot=(x, y, z))
    oct_(b, x, y, z - .25, r * .5, d + .5, hub, 'z'); oct_(b, x, y, z - .4, r * .2, d + .8, GOLD, 'z')
kn = m.bone('kern'); kn.box(-3.2, 14, -3.2, 6.4, 9, .8, leather(0x4A3024, 0xC89A5A))
gear(m.bone('z0', (0, 19, -4.6)), 0, 19, -4.6, 4.6, .9, BZ, 12); gear(m.bone('z1', (-5.4, 13.6, -4.4)), -5.4, 13.6, -4.4, 3, .8, BZ2, 9); gear(m.bone('z2', (5.6, 23.6, -4.3)), 5.6, 23.6, -4.3, 3.2, .8, BZ2, 10); gear(m.bone('z3', (5.2, 13, -4.2)), 5.2, 13, -4.2, 2.2, .7, BZ, 8)
def dial(q):
    r = ramp(0xF4EAD2, 6, .8, 1.05); q.base(.03, .06, 0, 5, 5); q.paint(r)
    if q.face == 'north':
        x, y = q.x - (q.w - 1) / 2, q.y - (q.h - 1) / 2; d, an = np.hypot(x, y), np.degrees(np.arctan2(x, -y)) % 30; q.put((d > q.w * .36) & (d < q.w * .45) & ((an < 5) | (an > 25)), 0x3A2418)
kn2 = m.bone('blatt'); oct_(kn2, 0, 19, -5.3, 3.1, .5, dial, 'z', dens=4); h = m.bone('st', (0, 19, -5.6)); h.box(-.3, 18.7, -5.75, .6, 2.1, .25, lacquer(0x1C1A22)); h = m.bone('mi', (0, 19, -5.8)); h.box(-.2, 18.6, -5.95, .4, 3, .25, lacquer(0xA01828)); oct_(h, 0, 19, -6.05, .5, .4, GOLD, 'z')
# ---- Reaktor
m = Model('reaktor'); b = m.bone('kern'); b.box(-3.4, 13.2, -4, 6.8, 9.8, 1.8, DARK).both(3, 13.8, -4.4, 1.2, 8.6, 2, MID).box(-2.2, 22.4, -4.4, 4.4, 1.5, 2, MID).box(-2.2, 12.4, -4.4, 4.4, 1.4, 2, MID); oct_(b, 0, 18, -4.8, 3, .9, JT, 'z'); oct_(b, 0, 18, -5.1, 1.9, .5, lamp(0x9CF6FF), 'z'); b.both(3.5, 14.6, -4.7, .5, 7, .4, CY)
for s in (1, -1): chain(b, (2.6 * s, 22.8, -3), [(1.7, .8, 18, -26 * s), (1.6, .8, 26, 10 * s), (1.6, .8, 30, 14 * s)], lacquer(0x2A2E3A)); chain(b, (2.6 * s, 13.4, -3.4), [(1.6, .7, 150, 14 * s), (1.6, .7, 20, 0), (1.4, .7, 24, 0)], lacquer(0x2A2E3A))
for n, r, t in (('r0', 5.1, CY), ('r1', 6.6, lamp(0x3C8CFF))):
    b = m.bone(n, (0, 18, -5))
    for i in range(12):
        if n == 'r1' and i % 3 == 2: continue
        L = 2 * r * math.tan(math.radians(15)) * .8; b.box(-L / 2, 18 + r - .25, -5.2, L, .5, .5, t, rot=(0, 0, i * 30), pivot=(0, 18, -5)); i % 3 == 0 and b.box(-.5, 18 + r - .6, -5.45, 1, 1.2, 1, JT, rot=(0, 0, i * 30), pivot=(0, 18, -5))
# ---- Drachenschädel
m = Model('drachenschaedel'); BO = bone(0xE6DABC); b = m.bone('b', (0, 18, -3)); EY = lamp(0xFF6A1E); HK = horn(0x4A3A34, 0x4A3A34, 3)
b.box(-2.7, 17.6, -7, 5.4, 4.6, 4.6, BO).box(-2.1, 14.2, -7.8, 4.2, 3.9, 4.2, BO).box(-1.7, 11.6, -7.8, 3.4, 3, 3.4, BO).box(-.5, 14.4, -8.2, 1, 6.6, .7, BO).both(1.2, 18.4, -7.25, 1.6, 1.5, .5, lacquer(0x120C10)).both(1.55, 18.75, -7.4, .9, .8, .3, EY).both(.5, 12, -8, .7, 1, .5, lacquer(0x120C10)).both(2.5, 16.4, -6.4, .8, 3, 3, BO)
for i in range(4): b.both(1.5 - i * .02, 10.9 + i * 1.3, -7.5 + i * .12, .5, 1.2, .5, bone(0xF6EFDC), rot=(0, 0, 8)); b.both(1.75 + i * .14, 13.2 + i * 1, -7.7 + i * .8, .45, 1, .45, bone(0xF6EFDC), rot=(0, 0, 14))
for s in (1, -1):
    chain(b, (2 * s, 21.6, -5), [(2.2, 1.7, -20, -48 * s), (2.2, 1.45, -8, 16 * s), (2.1, 1.2, -4, 20 * s), (2, .9, 6, 18 * s), (1.8, .55, 10, 12 * s)], HK); chain(b, (2.6 * s, 18.6, -5), [(1.6, 1, -10, -92 * s), (1.5, .7, 0, 16 * s), (1.3, .4, 0, 18 * s)], HK)
b.box(-4.4, 13.4, -2.9, .9, 11, .4, leather(0x4A2E20), rot=(0, 0, -30)).box(3.5, 13.4, -2.9, .9, 11, .4, leather(0x4A2E20), rot=(0, 0, 30))

# =============================================================== Aura-Teile
for i, c in enumerate(N8): Model(f'a_pix{i}').bone('b').cbox(0, 0, 0, 1, 1, 1, vox(c, .85))
def ball(name, c, c2=None, band=False, ring=None, glow=0):
    m = Model(name); b = m.bone('b'); r = ramp(c, 8, .5, 1.25, .05); R2 = ramp(c2 or c, 8, .5, 1.25, .05)
    def f(q): q.base(.05, .16, .05, 2.5, 2.5); i = np.clip((q.L * 8).astype(int), 0, 7); n = (np.sin(q.y * 1.6 + noise(q.w, q.h, q.seed, 4, 2) * 2) > .1) if band else noise(q.w, q.h, q.seed + 3, 3, 3) > .56; q.c = np.where(n[..., None], R2[i], r[i]); q.g[:] = glow
    for a, h, d in ((1, .62, .62), (.62, 1, .62), (.62, .62, 1), (.84, .84, .5), (.5, .84, .84), (.84, .5, .84)): b.cbox(0, 0, 0, 2 * a, 2 * h, 2 * d, f)
    if ring:
        for i in range(12): b.box(-.45, -.05, 1.45, .9, .1, .75, glowy(metal(ring), .3), rot=(0, i * 30, 0), pivot=(0, 0, 0))
ball('a_pl0', 0xE0743A, 0xB04A20); ball('a_pl1', 0x3C8CF0, 0x4CC86A); ball('a_pl2', 0xE8C88A, 0xC89A5A, True, 0xF0DCA8); ball('a_pl3', 0x9A6CFF, 0x5A3CD0, True); ball('a_sonne', 0xFFC83C, 0xFF8A1E, glow=1)

# =============================================================== Begleiter
m = Model('p_slime'); b = m.bone('b', (0, 0, 0))
def slm(q):
    r = np.stack([ramp(hue(.94 - v * .8, .62), 8, .55, 1.3, .03) for v in np.linspace(0, 1, 12)]); q.base(.06, .1, .14, 3, 3); i = np.clip((q.L * 8).astype(int), 0, 7); k = np.zeros((q.h, q.w), int) + (0 if q.face == 'up' else 11 if q.face == 'down' else 0); k = np.clip((q.y / max(1, q.h - 1) * 11).astype(int), 0, 11) if q.face not in ('up', 'down') else k; q.c = r[k, i]; q.g[:] = .3 + .4 * ((q.x == 0) | (q.y == 0))
    if q.face == 'south': W_ = q.w; q.put((np.abs(np.abs(q.x - (W_ - 1) / 2) - W_ * .24) < W_ * .09) & (np.abs(q.y - q.h * .42) < q.h * .15), 0x16121E); q.put((np.abs(np.abs(q.x - (W_ - 1) / 2 + .8) - W_ * .24) < .6) & (np.abs(q.y - q.h * .34) < .6), 0xFFFFFF, .6); q.put((np.abs(q.x - (W_ - 1) / 2) < W_ * .1) & (np.abs(q.y - q.h * .66) < .6), 0x16121E)
b.box(-3.2, 0, -3.2, 6.4, 5.4, 6.4, slm, dens=2).box(-2.7, 5.2, -2.7, 5.4, .7, 5.4, slm)
m = Model('p_roboter'); RW, RB = lacquer(0xF0F3F8), lacquer(0x2F6BFF); b = m.bone('koerper', (0, 3, 0)); b.box(-2, 2, -1.7, 4, 3.4, 3.4, RW).box(-2.1, 3.4, -1.8, 4.2, .8, 3.6, RB).cbox(0, 3, 1.75, 1.1, 1.1, .3, CY).box(-.6, 5.3, -.6, 1.2, .7, 1.2, JT)
h = m.bone('kopf', (0, 6, 0), 'koerper'); h.box(-2.7, 5.9, -2.2, 5.4, 4, 4.4, RW)
def face(q):
    lacquer(0x10141E)(q)
    if q.face == 'south': q.art(['.cc...cc.', '.cc...cc.', '.........', '..c...c..', '...ccc...'], {'c': 0x2CF0FF}, None, None, 'c')
h.box(-2.3, 6.3, 2.15, 4.6, 3.2, .3, face).both(2.65, 7, -1, .6, 1.9, 2, RB).box(-.2, 9.8, -.2, .4, 1.6, .4, JT).cbox(0, 11.7, 0, .9, .9, .9, lamp(0xFF4A5A))
for s, n in ((1, 'l'), (-1, 'r')): a = m.bone('arm_' + n, (2.3 * s, 4.9, 0), 'koerper'); a.box(2 * s if s > 0 else -2.8, 2.6, -.5, .8, 2.6, 1, JT).box(1.9 * s if s > 0 else -2.9, 1.8, -.6, 1, 1, 1.2, RB)
r = m.bone('rad', (0, 1.1, 0)); oct_(r, -.8, 1.1, 0, 1.1, 1.6, DARK, 'x'); oct_(r, -.95, 1.1, 0, .5, 1.9, CY, 'x')
m = Model('p_hai'); HB, HW = fur(0x5C7FA6, rough=.07), fur(0xEFF4F8, rough=.05); b = m.bone('koerper', (0, 4, 0)); two = lambda q: (HB(q), q.face in ('east', 'west', 'south') and q.put(q.y > q.h * .62, 0xE8EEF4))
b.box(-1.9, 2.4, -2.4, 3.8, 3.6, 5.2, on('down', HW, two)).box(-1.6, 2.7, 2.6, 3.2, 3, 2, on('down', HW, two)).box(-1.2, 3.4, 4.4, 2.4, 2, 1.5, on('down', HW, two)).both(1.5, 4.4, 3.4, .3, .7, .7, lacquer(0x0C0C14)).box(-1.1, 2.75, 3.6, 2.2, .7, 1.5, with_(lacquer(0x5A1820), lambda q: q.put((q.y == 0) & (q.x % 2 == 0), 0xFFFFFF)))
b.box(-.3, 5.8, -1.4, .6, 1, 2.2, HB).box(-.3, 6.6, -1.6, .6, 1, 1.5, HB).box(-.3, 7.4, -1.8, .6, .7, .8, HB); [b.both(1.7, 3.5, .4 + k * .7, .3, 1.2, .25, lacquer(0x34506E)) for k in range(3)]
for s, n in ((1, 'l'), (-1, 'r')): f = m.bone('flosse_' + n, (1.8 * s, 3.2, .4), 'koerper', rot=(0, 0, -24 * s)); f.box(1.7 * s if s > 0 else -4.7, 3, -.9, 3, .5, 1.7, HB, rot=(0, 18 * s, 0), pivot=(1.8 * s, 3.2, .4))
t0 = 'koerper'
for i, w in enumerate((3, 2.2, 1.4)): t = m.bone(f'schwanz{i}', (0, 4.2, -2.3 - i * 1.9), t0); t.box(-w / 2, 4.3 - w / 2, -4.3 - i * 1.9, w, w, 2.2, on('down', HW, HB)); t0 = f'schwanz{i}'
t.box(-.3, 4.4, -9.2, .6, 3, 1.3, HB, rot=(-24, 0, 0)).box(-.3, 1.8, -8.8, .6, 2.6, 1.2, HB, rot=(24, 0, 0))

# =============================================================== Waffen
NEW = {'kosmos': (kb(0x20164E, 0xD8B0FF, .95, 'risse', 0x58D8FF), (0x14102A, 0x7A4AE8), dict(guard=metal(0x4A3AA0))), 'magma': (kb(0x2A1614, 0xFFC04A, 1, 'risse', 0xFF6A1E), (0x1A1012, 0xD8521E), dict(guard=metal(0x6A2A1A))), 'eis': (kb(0x4A94D0, 0xF0FCFF, .8, 'runen', 0xFFFFFF), (0xDCEEFA, 0x3C7CC0), dict(guard=metal(0x9CD0F0)))}
for k, (mt, wr, o) in NEW.items(): katana(Model('w_' + k).bone('b'), (0, .8, 0), mt, wr, L=15, **o)
m = Model('w_pixel'); b = m.bone('b'); u = 1.02; P_ = vox(0x14141E, 0)
def px(x, y, c, d=1., g=.8): b.cbox(x * u, y * u, 0, u, u, u * d, vox(c, g) if g else c)
for y in range(1, 16):
    for x in (-1, 0, 1):
        if y > 14 and x: continue
        c = hue(.0 + y * .058 + x * .03, .7 if x else .35); px(x, y + 1.5, c, .9 if x else 1.05)
    for x in (-2, 2): y < 14 and px(x, y + 1.5, P_, .8, 0)
px(-1, 16.5, P_, .8, 0); px(1, 16.5, P_, .8, 0); px(0, 17.5, P_, .8, 0)
for x in range(-4, 5): px(x, .9 if abs(x) < 4 else 1.7, 0xFFD23C if abs(x) % 2 == 0 else 0xF09A1E, 1.4, .35)
for y in range(4): px(0, -.4 - y, (0x7A3AE0, 0x4A1EA0)[y % 2], 1, .25)
px(0, -4.6, 0x35E0FF, 1.6, .9)
m = Model('w_hammer'); b = m.bone('b'); SH_ = with_(wood(0x4A2E20), lambda q: q.put(q.y % 9 == 0, 0xC89A3C)); oct_(b, 0, -5.5, 0, .55, 17, SH_); oct_(b, 0, -6.6, 0, .9, 1.3, GOLD)
def hm(q):
    metal(0x59647C, .05, .24)(q); q.put((q.y == 0) | (q.y == q.h - 1), 0xE0A834)
    if q.face in ('south', 'north', 'up'): x, y = q.x - (q.w - 1) / 2, q.y - (q.h - 1) / 2; q.put((np.abs(np.abs(x) + np.abs(y) - q.h * .24) < .6), 0x6AE4FF, 1); q.put((np.abs(y) < .6) & (np.abs(x) > q.h * .3) & (np.abs(x) < q.h * .62), 0x6AE4FF, 1)
b.box(-5, 10.4, -2.5, 10, 5, 5, hm, dens=3).both(4.6, 9.9, -3, 1.4, 6, 6, trim(metal(0x7C889E, .03, .3))).box(-1, 15.2, -1, 2, 1.4, 2, GOLD).cbox(0, 17.2, 0, 1.3, 1.6, 1.3, gem(0x6AE4FF, .9))

# =============================================================== Totem
m = Model('t_wuerfel'); CC = {'south': 0x2BD95A, 'north': 0x2F6BFF, 'west': 0xFF8A1F, 'east': 0xFF2D3D, 'up': 0xFFFFFF, 'down': 0xFFE02D}; CL = list(CC.values())
def cubie(top):
    def f(q):
        q.L[:] = .3; q.paint(ramp(0x15151C, 6, .7, 1.3)); n = q.w // 3; R = np.random.RandomState(q.seed % 9999)
        if q.face == 'down' and top != 0 or q.face == 'up' and top != 2: return
        for i in range(3):
            for j in range(3 if q.face in ('up', 'down') else 1): c = CL[R.randint(6)]; x0, y0 = i * n + 1, j * n + 1; mk = (q.x >= x0) & (q.x < x0 + n - 2 + (0 if n > 3 else 1)) & (q.y >= y0) & (q.y < y0 + n - 2 + (0 if n > 3 else 1)); q.put(mk, c, .22); q.put(mk & ((q.y == y0) | (q.x == x0)), mixc(c, 0xFFFFFF, .4), .3)
    return f
for k in range(3): m.bone(f'e{k}', (0, 8, 0)).box(-4.8, 3.2 + k * 3.2, -4.8, 9.6, 3.2, 9.6, cubie(k), dens=2.5, seed=40 + k * 91)
m = Model('t_automat'); b = m.bone('b'); AC, AD = lacquer(0x3A1E8C), lacquer(0x14121E)
def inv(q):
    q.L[:] = .4; q.paint(ramp(0x0A0E22, 5, .8, 1.2)); q.g[:] = .5
    if q.face == 'south': q.art(['..g.....g..', '...g...g...', '..ggggggg..', '.gg.ggg.gg.', 'ggggggggggg', 'g.ggggggg.g', 'g.g.....g.g', '...gg.gg...', '...........', '.....y.....', '....wwww...'][:q.h], {'g': 0x4BFF7A, 'y': 0xFFE14D, 'w': 0x35E0FF}, None, 0, 'gyw')
def titel(q):
    q.L[:] = .5; q.paint(ramp(0xFF2D6F, 6, .8, 1.2)); q.g[:] = .8
    if q.face == 'south': q.art(['wwyyccpp.wwyyccp', 'w.y.c.p..w.y.c.p'], {'w': 0xFFFFFF, 'y': 0xFFE14D, 'c': 0x35E0FF, 'p': 0xFFB0E0}, None, 1, 'wycp')
b.box(-3.8, 0, -3.4, 7.6, 6, 6.6, AC).box(-3.8, 6, -3.4, 7.6, 7.4, 3.6, AC).box(-3.8, 13.2, -3.4, 7.6, 2.4, 5.8, AC).both(3.5, 0, -3.5, .5, 15.8, 6.8, on('east west', with_(lacquer(0x2A1468), lambda q: q.put((q.x + q.y) % 14 < 2, 0xFF3CA0, .9)), AC)).box(-3.4, 13.5, 2.3, 6.8, 1.8, .4, titel).box(-3.3, 7.2, .1, 6.6, 5.8, .5, inv, rot=(-10, 0, 0)).box(-3.6, 5.7, 0, 7.2, .8, 3.8, AD, rot=(14, 0, 0)).cbox(-1.7, 7.1, 2, .3, 1.6, .3, JT).cbox(-1.7, 8, 2, .9, .9, .9, lamp(0xFF3A3A)).cbox(.6, 6.6, 2.2, .8, .4, .8, lamp(0xFFE14D)).cbox(1.8, 6.6, 1.9, .8, .4, .8, lamp(0x4BFF7A)).cbox(1.3, 6.6, 3, .8, .4, .8, lamp(0x35E0FF)).box(-1.4, 1.6, 3.1, 2.8, 2.6, .3, AD).both(.3, 2.8, 3.35, .6, .8, .2, lamp(0xFF8A1F))

# =============================================================== Rüstung, Schwanz, Schuhe
m = Model('r_gott'); b = m.bone('b'); GD = with_(metal(0xE8B23C, .02, .34), lambda q: q.face not in ('up', 'down') and (q.put(q.y == q.h - 1, 0x9A6A18), q.put((q.y == q.h // 2) & (q.x % 5 == 2), 0xFFF0B0)))
b.box(3.5, 22.8, -3, 5.6, 2.4, 6, GD, rot=(0, 0, -7)).box(3.9, 21, -3.2, 5.8, 2.2, 6.4, GD, rot=(0, 0, -12)).box(4.8, 19.3, -2.8, 4.8, 2, 5.6, GD, rot=(0, 0, -16)).box(3.75, 13, -2.35, 4.5, 3.4, 4.7, GD)
for i in range(7): an = -66 + i * 22; b.box(5.7, 25, -.4, .8, 3.4 - abs(i - 3) * .35, .8, GOLD, rot=(an, 0, -14), pivot=(6.1, 24.2, 0))
oct_(b, 9.35, 22.2, 0, 1.7, .5, GOLD, 'x'); oct_(b, 9.75, 22.2, 0, 1.05, .4, gem(0x3CA8FF, .8), 'x')
m = Model('r_pixel')
for i, (x, y, z, s) in enumerate(((5.8, 25.2, 0, 2.2), (7.6, 24, 1.6, 1.7), (7.6, 23.8, -1.7, 1.8), (8.9, 22.2, 0, 1.9), (5, 25.4, 2, 1.3), (5, 25.5, -2, 1.4), (9, 20.4, 1.7, 1.2), (9.1, 20.2, -1.5, 1.4), (7.4, 26.4, .2, 1.2), (9.4, 24, .1, 1.1), (6.4, 27.3, -1.1, .9), (8.7, 18.6, .2, 1))): m.bone(f'k{i:x}', (x, y, z)).cbox(x, y, z, s, s, s, vox(hue(i * .083 + .5), .7), rot=(0, i * 17 % 40 - 20, i * 11 % 24 - 12))
CR = per(lambda i: crystal(hue(.52 + i * .035, .55)))
def shards(b, i, y, z, L, t, n):
    for k, a in ((1, -34), (-1, 34)): b.box(-.3 + k * t * .35, y + L * .2, z - .3, .6, 2 - i * .13, .6, crystal(hue(.52 + i * .035, .45)), rot=(8, 0, a), pivot=(k * t * .35, y + L * .2, z))
    b.box(-.35, y + L * .3, z + t * .3, .7, 2.3 - i * .15, .7, crystal(hue(.52 + i * .035, .4)), rot=(32, 0, 0), pivot=(0, y + L * .3, z + t * .3))
    if i == n - 1: b.box(-.7, y + L - .3, z - .7, 1.4, 3.6, 1.4, crystal(0xF0A8FF), rot=(0, 45, 0)).box(-.4, y + L + 2.8, z - .4, .8, 1.8, .8, crystal(0xFFE0FF), rot=(0, 45, 0))
tail('q_kristall', [(2.4, 2.6, 0), (2.4, 2.4, 8), (2.4, 2.1, 12), (2.3, 1.9, 14), (2.2, 1.6, 14), (2.1, 1.4, 12), (1.9, 1.1, 8)], CR, first=(-128, 0, 0), extra=shards)
def grid(q): q.L[:] = .5; n = 2; i, j = q.x // n, q.y // n; r = np.random.RandomState(q.seed % 9999).randint(0, 8, (64, 64)); q.c = np.array([rgb(c) for c in N8])[r[j % 64, i % 64]] * (.82 + .18 * ((q.x % n == 0) | (q.y % n == 0)))[..., None]; q.g[:] = .3
b = boot('b_pixel', with_(lamp(0xFFFFFF), lambda q: q.put((q.x // 2) % 2 == 0, 0x35E0FF, 1)), grid, None, 0, 1.6); b.box(-.4, .7, 3, 4.8, 1.1, 1.4, DARK).box(-.3, 2.6, -2.4, 4.6, 1.6, 3.1, grid).box(.8, 2.6, .4, 2.4, 1.9, 1.2, DARK, rot=(-18, 0, 0)).box(-.4, 2.6, -2.55, 4.8, 1.9, .5, DARK)
b = boot('b_rakete', JT, W, W, 6.6, .8); b.box(-.45, 5.8, -2.5, 4.9, 1, 5, lacquer(0xE0402A)).box(-.4, .8, 2.6, 4.8, 1.2, 1.2, lacquer(0xE0402A))
for x in (-.9, 3.5): b.box(x, 1.6, -3.7, 1.4, 4, 1.6, DARK).box(x - .1, 1, -3.8, 1.6, .8, 1.8, JT).box(x + .3, 5.4, -3.3, .8, 1, .8, lacquer(0xE0402A)).box(x + .25, .75, -3.45, .9, .35, 1.1, lamp(0xFFB03C))
