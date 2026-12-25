"""Drittes Paket: Katanas, normale Flügel, Masken, Schweife, Drachen."""
from lib import *
from hats import oct_, sides, GOLD, SILVER, hornchain
from wings import bird, leathery, flip
from pets import eye
from more import facet
STEEL_D = metal(0x3A3640); GW = lambda v: (lambda q: q.g.__setitem__(slice(None), v))

# ---------------------------------------------------------------- Katanas
def kb(c, edge, glow=0, style='welle', vein=None):
    """Klinge (4 Pixel pro Skin-Pixel): Rücken dunkel, Hohlkehle, gewellte Härtelinie, scharfe Kante."""
    r = ramp(c, 10, .42, 1.5, .05); e = ramp(edge, 6, .75, 1.2, .02)
    def f(q):
        q.base(.02, 0, 0, 7, 7); x = q.x if q.face == 'south' else q.w - 1 - q.x
        if q.face not in ('south', 'north'): q.L[:] = .72 if q.face == 'east' else .4; q.paint(r); q.g[:] = glow * (q.face == 'east'); (q.c.__setitem__(slice(None), e[4]) if q.face == 'east' else None); return
        t = x / max(1, q.w - 1); q.L = .34 + .42 * t + .1 * ((x + q.y) % 9 < 2) - .16 * (x == 1); q.paint(r); Y = q.y + q.seed
        h = q.w - 2 - (np.array([0, 0, 1, 1])[Y % 4] if style == 'welle' else 0)
        q.put(x >= h, e[3], glow * .8); q.put(x == q.w - 1, e[5], glow)
        if vein is not None:
            if style == 'blitz': z = np.array([1, 2, 3, 2, 1, 2, 3, 3, 2, 1])[Y % 10]; q.put(x == np.minimum(z, q.w - 2), vein, 1)
            elif style == 'risse': n = noise(q.w, q.h, q.seed + 9, 2, 3); q.put((np.abs(n - .5) < .09) & (x < q.w - 1), vein, 1)
            elif style == 'runen': q.put((x == q.w // 2 - 1) & (Y % 7 < 4), vein, 1); q.put((x == q.w // 2) & (Y % 7 == 1), vein, 1)
            else: q.put((x == 1) & (Y % 3 < 2), vein, 1)
    return f
def tipcut(mt):
    def f(q): mt(q); x = q.x if q.face == 'south' else q.w - 1 - q.x; q.face in ('south', 'north') and q.cut(x * q.h / q.w > q.y + .5)
    return f
def wrap(a, b_):
    def f(q): cloth(a, .05)(q); q.put(((q.x + q.y) % 6 < 2) | ((q.x - q.y) % 6 < 2), b_)
    return f
def katana(b, o, mt, wr, L=14, w=1.3, grip=5.4, guard=GOLD, gr=1.5, bend=1.6, n=9, sheath=None, charm=None):
    """Katana im Gelenk b: Ansatz der Klinge bei o, Spitze nach oben, Schneide nach +x."""
    x, y, z = o; b.box(x - .55, y - grip, z - .42, 1.1, grip, .84, wrap(*wr), dens=3).box(x - .65, y - grip - .7, z - .52, 1.3, .9, 1.04, guard).box(x - .65, y - .8, z - .5, 1.3, .7, 1, guard); oct_(b, x, y, z, gr, .5, guard if guard is not GOLD else STEEL_D); b.box(x - .5, y + .5, z - .34, 1, .7, .68, GOLD)
    p, an, s = np.array([x, y + 1, z]), 0, L / n
    for i in range(n):
        an += bend; ww = w * (1 if i < n - 2 else .94)
        if sheath: b.box(p[0] - w * .62, p[1] - .06, p[2] - .42, w * 1.24, s + .16, .84, sheath, rot=(0, 0, an), pivot=tuple(p))
        else: b.box(p[0] - ww / 2, p[1] - .05, p[2] - .17, ww, s + .12, .34, mt if i < n - 1 else tipcut(mt), rot=(0, 0, an), pivot=tuple(p), dens=4, seed=i * 7, skip='up east' if i == n - 1 else '')
        p = p + rotm((0, 0, an)) @ np.array([0, s, 0])
    if sheath: b.box(p[0] - w * .7, p[1] - .4, p[2] - .5, w * 1.4, .9, 1, GOLD, rot=(0, 0, an), pivot=tuple(p))
def dragonguard(b, y, m1, eyec):
    b.box(-1.9, y, -.7, 3.8, .7, 1.4, m1).both(1.5, y - .3, -.55, 1.4, .9, 1.1, m1, rot=(0, 0, 32), pivot=(1.6, y + .3, 0)).box(-.8, y + .5, -.62, 1.6, 1.1, 1.24, m1).both(.35, y + .9, .5, .35, .35, .2, lamp(eyec)).both(.5, y + 1.4, -.3, .35, 1.1, .35, m1, rot=(0, 0, -28))
K = {'blut': (kb(0x3A1018, 0xFF3A4C, .95, 'welle', 0xFF2A3C), (0x17131A, 0xB01626), dict(guard=metal(0x7A1420))),
     'sakura': (kb(0xE8C4D6, 0xFFF4FA, .35, 'welle', 0xF07AAA), (0xF4E4EC, 0xD8508A), dict(guard=metal(0xE89ABA))),
     'donner': (kb(0x3C4A7A, 0xFFF0A0, .9, 'blitz', 0xFFD83C), (0x1C2240, 0xE8B82C), dict()),
     'schatten': (kb(0x1A1624, 0xA45CFF, 1, 'glatt'), (0x14121A, 0x4A2C7A), dict(guard=metal(0x2A2436))),
     'jade': (kb(0x1F6A4C, 0xA8FFD0, .8, 'runen', 0x5CFFA8), (0x123A2A, 0xD8A83C), dict(guard=metal(0x000000), gr=.1)),
     'gold': (kb(0xE0A02C, 0xFFF4C0, .5, 'welle', 0xFFE890), (0x1A1720, 0xE0A830), dict())}
for k, (mt, wr, o) in K.items():
    m = Model('w_' + k); b = m.bone('b'); o = dict(o); katana(b, (0, .8, 0), mt, wr, L=15, **o)
    if k == 'jade': dragonguard(b, .7, GOLD, 0x5CFFA8)
    if k == 'sakura': [b.cbox(1.5 * math.cos(a), 1.05 + 0 * a, 1.5 * math.sin(a), .9, .35, .9, metal(0xF4A8C8), rot=(0, math.degrees(-a), 0)) for a in (0, 1.2566, 2.513, 3.77, 5.027)]
    if k == 'blut': t = m.bone('band', (0, -5.2, 0), 'b'); t.box(-.45, -9.4, -.1, .9, 4.2, .2, cloth(0xB01626)).box(.1, -8.6, .15, .8, 3.4, .2, cloth(0x7E1020))
m = Model('w_odachi'); b = m.bone('b'); katana(b, (0, 1.6, 0), kb(0x9AA8BC, 0xFFFFFF, .25, 'welle'), (0x1A1C26, 0xC8CCD8), L=18.5, w=1.7, grip=7.2, n=11, bend=1.5, gr=1.9); t = m.bone('band', (0, -6.4, 0), 'b'); t.box(-.4, -10.4, -.1, .8, 4, .2, cloth(0xC8CCD8))
def slab(q):
    metal(0x4C5262, .06, .14)(q)
    if q.face in ('south', 'north'):
        x = q.x if q.face == 'south' else q.w - 1 - q.x; q.put(x >= q.w - 2, 0xC8D0DE); q.put(x == q.w - 3, 0x7C8698); n = noise(q.w, q.h, q.seed, 2, 2); q.put((n > .84) & (x < q.w - 3), 0x2E323E); q.put((x == 1) & (q.y % 8 == 3), 0x9AA2B4)
def slabtip(q): slab(q); x = q.x if q.face == 'south' else q.w - 1 - q.x; q.face in ('south', 'north') and q.cut(x * q.h / q.w > q.y + 1.6)
def titan(b, z=0, S=1):
    b.box(-.6 * S, -6.4 * S, z - .55 * S, 1.2 * S, 7 * S, 1.1 * S, with_(leather(0x5A2A22), lambda q: q.put(q.y % 5 == 0, 0x2E1512))).box(-.95 * S, -7.4 * S, z - .85 * S, 1.9 * S, 1.2 * S, 1.7 * S, metal(0x5A6072)).box(-3.1 * S, .5 * S, z - .75 * S, 6.2 * S, 1.2 * S, 1.5 * S, metal(0x5A6072)).box(-2.5 * S, 1.6 * S, z - .5 * S, 5 * S, 12.8 * S, S, slab).box(-2.5 * S, 14.4 * S, z - .48 * S, 5 * S, 3.4 * S, .96 * S, slabtip, skip='up east').cbox(0, 1.1 * S, z + .8 * S, 1.2 * S, 1.2 * S, .4 * S, lamp(0xFF5A2A), rot=(0, 0, 45)).cbox(0, 1.1 * S, z - .8 * S, 1.2 * S, 1.2 * S, .4 * S, lamp(0xFF5A2A), rot=(0, 0, 45))
m = Model('w_titan'); titan(m.bone('b'))
# ---------------------------------------------------------------- Rücken: Schwerter
LQ = lambda c: with_(lacquer(c), lambda q: q.h > 3 and q.w <= 4 and None)
def strap(b, c=0x1C1824): b.box(-.55, 12.2, 2.05, 1.1, 14.6, .3, leather(c), rot=(0, 0, 38), pivot=(0, 18.4, 2.2))
def back(name, L):
    m = Model(name)
    for i, (z, a, mt, wr, sh, bend, kw) in enumerate(L):
        b = m.bone(f'k{i}', (0, 17.4, z), rot=(0, 0, a)); katana(b, (0, 17.4 - 7.2, z), mt, wr, sheath=sh, bend=bend, **kw)
    return m
RD, BKL, WHL = lacquer(0xA01426), lacquer(0x16141C), lacquer(0xE8E4EC)
back('daisho', [(-3, 146, None, (0x17131A, 0xC01A2E), BKL, 1.3, dict(L=15.5)), (-4.2, -146, None, (0x17131A, 0xC01A2E), RD, -1.3, dict(L=15.5))])
back('trio', [(-2.9, 118, None, (0xEDE6D6, 0x2C4A8A), WHL, 1.3, dict(L=15)), (-3.9, 140, None, (0x17131A, 0xC01A2E), RD, 1.3, dict(L=15)), (-4.9, 162, None, (0x123A2A, 0xD8A83C), lacquer(0x14402E), 1.3, dict(L=15))])
m = back('odachi', [(-3.4, 140, None, (0x1A1C26, 0xC8CCD8), lacquer(0x22263A), 1.2, dict(L=22, w=1.7, grip=7.4, n=11, gr=1.9))]); strap(m.bone('gurt'))
m = Model('titan'); b = m.bone('b', (0, 16, -3.4), rot=(0, 0, 146)); 
class _Off:
    """Zeichnet ein Schwert verschoben in ein Gelenk."""
    def __init__(s, b, dy): s.b, s.dy = b, dy
    def box(s, x, y, z, *a, **k): s.b.box(x, y + s.dy, z, *a, **k); return s
    def cbox(s, x, y, z, *a, **k): s.b.cbox(x, y + s.dy, z, *a, **k); return s
titan(_Off(b, 10.4), -3.4, 1.12); strap(m.bone('gurt'), 0x3A2418)
m = Model('schwebe')   # sechs schwebende Klingen als Fächer
for i in range(6):
    a = (i - 2.5) * 27; b = m.bone(f'k{i}', (0, 17.5, -5.2 - (i % 2) * .5), rot=(0, 0, a)); katana(b, (0, 25.4, -5.2 - (i % 2) * .5), kb(0x1A1624, 0xFF3A5A if i % 2 else 0xA45CFF, 1, 'glatt'), (0x14121A, 0x7A1430 if i % 2 else 0x4A2C7A), L=12.5, w=1.2, grip=4.4, n=7, bend=1.5 if i > 2 else 1.5, guard=metal(0x2A2436), gr=1.2)
# ---------------------------------------------------------------- Rücken: Schweife, Arme, Ring
m = Model('schweife'); FO, FT = fur(0xE0581E, rough=.16), fur(0xFFF0DC, rough=.08)
for k in range(9):
    f = k - 4; pr = None; y = 13; z = -2.2; odd = k % 2
    for i, (w, L) in enumerate(((1.1, 3.4), (1.7, 3.8), (2.3, 4), (2.6, 4), (2.2, 3.4), (1.2, 2.4))):
        b = m.bone(f't{k}{i}', (0, y, z), pr, rot=((-46 - odd * 16, 0, -f * 24) if i == 0 else (13 + odd * 5 if i < 4 else -8, 0, (f * 5 if i < 4 else -f * 7)))); b.box(-w / 2, y - .2, z - w / 2, w, L + .5, w, FT if i > 3 else FO); pr = f't{k}{i}'; y += L
m = Model('greifer'); DM, DK = metal(0x6A7284), lacquer(0x1C1F28); c = m.bone('kern'); c.box(-2.6, 14.6, -4.2, 5.2, 6.8, 2.2, DK); oct_(c, 0, 18, -4.9, 1.7, .9, DM, 'z'); oct_(c, 0, 18, -5.2, 1.1, .5, lamp(0xFF4A2A), 'z'); c.both(2, 12.8, 2.05, 1, 11.2, .3, DK).both(2, 23.9, -2.4, 1, .35, 4.8, DK)
for k, (sx, y0, rz) in enumerate(((1, 20.4, -52), (-1, 20.4, 52), (1, 15.6, -104), (-1, 15.6, 104))):
    pr = None; y = y0; x = 2.2 * sx; z = -3.6
    for i in range(7):
        b = m.bone(f'a{k}{i}', (x, y, z), pr, rot=((-34, 0, rz) if i == 0 else (17 if i < 4 else 9, 0, -sx * (0 if k < 2 else 13)))); w = 1.7 - i * .1; b.box(x - w / 2, y, z - w / 2, w, 1.9, w, DM).box(x - w / 2 - .2, y + 1.7, z - w / 2 - .2, w + .4, .7, w + .4, DK).box(x - .3, y + .5, z - w / 2 - .12, .6, .9, .2, lamp(0xFF4A2A)); pr = f'a{k}{i}'; y += 2.3
    for j in range(3): b = m.bone(f'z{k}{j}', (x, y, z), pr, rot=(0, j * 120, 0)); b.box(x - .4, y, z + .5, .8, 2, .6, DM, rot=(24, 0, 0), pivot=(x, y, z + .8)).box(x - .3, y + 1.6, z + 1.2, .6, 1.8, .5, DK, rot=(-18, 0, 0), pivot=(x, y + 1.6, z + 1.4))
m = Model('ring'); b = m.bone('r', (0, 19, -5)); RM = with_(metal(0xD8A030), lambda q: q.put(q.x % 6 == 2, 0xFFF0B0, .8))
for i in range(24): b.box(-1.22, 19 + 8.6, -5.35, 2.44, .9, .7, RM, rot=(0, 0, i * 15), pivot=(0, 19, -5)); i % 3 == 0 and b.box(-.45, 28.3, -5.3, .9, 2.6 if i % 6 == 0 else 1.7, .6, blade(0xE8A830, 0xFFF4C8, .8, 'y'), rot=(0, 0, i * 15), pivot=(0, 19, -5))
c = m.bone('i', (0, 19, -5)); [c.box(-.9, 19 + 5.9, -5.25, 1.8, .5, .5, lamp(0xFFD86A), rot=(0, 0, i * 20), pivot=(0, 19, -5)) for i in range(18)]
# ---------------------------------------------------------------- Normale Flügel
bird('weiss', 0xF4F6FB, 0xFFFFFF, 0xE4E9F4, cloth(0xF4F2EC, .04, weave=0), lit=.2, k=.66); bird('schwarz', 0x26262E, 0x15151B, 0x33333D, cloth(0x1E1E26, .06, weave=0), k=.66); bird('gold', 0xF0B83C, 0xFFF0B0, 0xD8922A, cloth(0xC8841E, .06, weave=0), lit=.3, k=.76)
leathery('ender', 0x17131E, 0x2A1A3E, 0x14111A, 0xB8B0C8, glow=.95, vein=0xC04CFF, k=.92); leathery('fledermaus', 0x6A3A3E, 0x3A2028, 0x2E2024, 0xD8D0C8, k=.6)
# ---------------------------------------------------------------- Kopf
m = Model('kapuze'); b = m.bone('h'); HC = cloth(0x1E2230, .09); HT = with_(cloth(0x1E2230, .08), lambda q: q.face == 'south' and q.put((q.x <= 1) | (q.x >= q.w - 2) if q.h > q.w else (q.y <= 1), 0xC8963A))
b.box(-4.9, 24.2, -5, 9.8, 8.4, 1.2, HC).box(-4.9, 32.2, -4.6, 9.8, 1.1, 9.4, HC).box(-3.9, 33.1, -4.4, 7.8, .9, 7.8, HC).both(4.2, 23.6, -4.4, .9, 9, 8.6, HC).both(3.9, 24.4, 3.8, 1.3, 7.8, 1.7, HT, rot=(0, 0, -3)).box(-4.4, 31.2, 4, 8.8, 1.9, 1.9, HT).box(-2.4, 32.4, 4.4, 4.8, 1, 1.9, HC, rot=(12, 0, 0)).box(-2.6, 27.6, -6.2, 5.2, 4.4, 1.6, HC).box(-1.5, 28.4, -7.4, 3, 2.6, 1.6, HC).box(-5.2, 22.6, -4.9, 10.4, 1.9, 9.6, HC).box(-1, 23, 4.8, 2, 1.5, .5, GOLD)
m = Model('kasa'); b = m.bone('h')
def straw(q): r = ramp(0xCFA860, 9, .5, 1.25); q.base(.05, .1, .1, 1, 5); q.L += .12 * ((q.x + q.y) % 4 < 2) - .1 * (q.x % 5 == 0); q.paint(r); q.face not in ('up', 'down') and q.put(q.y == q.h - 1, 0x8A6430)
for i, (rr, h) in enumerate(((8.4, .7), (7.4, .8), (6.3, .8), (5.1, .8), (3.8, .8), (2.4, .8), (1.1, .9))): oct_(b, 0, 31.2 + i * .72, 0, rr, h, straw)
b.both(4.3, 24, .6, .3, 7.4, .7, cloth(0xB01626)).box(-4.4, 23.6, .6, 8.8, .5, .7, cloth(0xB01626)); t = m.bone('band', (5.4, 31.2, -5.4), 'h'); t.box(5, 24.6, -5.5, 1.1, 6.6, .2, cloth(0xB01626)).box(6, 26, -5.4, 1, 5.2, .2, cloth(0x7E1020))
m = Model('schattenkrone'); b = m.bone('r', (0, 34, 0)); SK = blade(0x2A1840, 0xB45CFF, .95, 'y'); [b.box(-1.7, 33.4, 4.5, 3.4, .8, .7, with_(metal(0x231A30), lambda q: q.put(q.y == 0, 0xA45CFF, 1)), rot=(0, i * 40, 0), pivot=(0, 33, 0)) for i in range(9)]
for i in range(9): h = (4.6, 2.6, 3.4)[i % 3]; b.box(-.75, 34.4, 4.5, 1.5, h * .6, .7, SK, rot=(-10, i * 40, 0), pivot=(0, 33, 0)); b.box(-.4, 34.4 + h * .6, 4.6, .8, h * .5, .5, SK, rot=(-10, i * 40, 0), pivot=(0, 33, 0))
c = m.bone('s', (0, 34, 0)); [c.cbox(6.8 * math.cos(a), 34 + (i % 2) * 1.6, 6.8 * math.sin(a), .7, 1.5, .7, SK, rot=(20, 0, 30)) for i, a in enumerate(np.linspace(0, 6.283, 7)[:-1])]
m = Model('katzen'); b = m.bone('h'); PK, HB = lamp(0xFF5CB0), lacquer(0x1C1A24); b.box(-5.1, 32.2, -1, 10.2, 1.2, 2, HB).both(4.6, 29.4, -.9, .8, 3.4, 1.8, HB); [oct_(b, 4.5 if s > 0 else -6.1, 27.4, 0, 2.3, 1.6, HB, 'x') for s in (1, -1)]; [oct_(b, 6 if s > 0 else -6.3, 27.4, 0, 1.6, .3, PK, 'x') for s in (1, -1)]
def ear(q): HB(q); w = q.w; d = np.abs(q.x + .5 - w / 2); lim = (q.y + 1) * w / 2 / q.h; q.face in ('south', 'north') and (q.put(d > lim - 1.6, 0xFF5CB0, 1), q.put((d < lim - 3) & (q.y < q.h - 1), 0x3A2436), q.cut(d > lim))
b.both(1.6, 33.2, -.4, 3.4, 3.4, .8, ear, rot=(0, 0, -16), dens=4, skip='up west east'); b.box(4.8, 25, 1.6, .5, .5, 3.6, HB, rot=(12, -24, 0), pivot=(5, 25, 1.6)).cbox(3.4, 24.4, 5.2, 1, .8, .8, HB)
m = Model('schwerthalo'); b = m.bone('r', (0, 31, -5.4)); HA = blade(0xE8C06A, 0xFFFBE0, .9, 'y')
for i in range(20): b.box(-.85, 31 + 5, -5.6, 1.7, .5, .45, lamp(0xFFE08A), rot=(0, 0, i * 18), pivot=(0, 31, -5.4))
for i in range(10): r_ = dict(rot=(0, 0, i * 36), pivot=(0, 31, -5.4)); L = 4.6 if i % 2 == 0 else 3; b.box(-.5, 37.6, -5.6, 1, L, .4, HA, **r_).box(-.25, 37.6 + L, -5.55, .5, .9, .3, HA, **r_).box(-1, 37, -5.7, 2, .6, .6, GOLD, **r_).box(-.25, 36, -5.6, .5, 1, .4, GOLD, **r_)
# ---------------------------------------------------------------- Gesicht
m = Model('augen'); b = m.bone('h'); b.both(1, 27.1, 4.02, 2, .85, .25, with_(lamp(0xFF2A3C), lambda q: q.put(q.x == q.w // 2, 0xFFE8E8, 1))).both(1.4, 27.9, 4.0, 1.9, .3, .22, lamp(0xB0101E), rot=(0, 0, 14))
m = Model('hannya'); b = m.bone('h'); IV = bone(0xF0E8D8)
def han(q):
    IV(q)
    if q.face == 'south': q.art(['...................', '..KKK.........KKK..', '.KKKKKK.....KKKKKK.', '....KKKK...KKKK....', '..GGGKKK...KKKGGG..', '..GKGGKK...KKGGKG..', '...KKKK..I..KKKK...', '.RR.....III.....RR.', '.RRR...IIIII...RRR.', '..RRR..KI.IK..RRR..', '.RRKKKKKKKKKKKKKRR.', '.RKWKWKWKWKWKWKWKR.', '.RKWKRRRRRRRRRKWKR.', '..RKWWKRRRRRKWWKR..', '..RRKKWWWWWWWKKRR..', '...RRRKKKKKKKRRR...'], {'K': 0x1A1218, 'G': 0xFFC83C, 'I': 0xFFF8EC, 'R': 0xB81C2C, 'W': 0xFFF4DC}, y0=0, glow='G')
b.box(-4.9, 24, 4.3, 9.8, 8, .9, han).box(-1, 27, 5.1, 2, 1.8, .7, IV).both(4.6, 25, 1.4, .5, 6.6, 3.2, IV).box(-4.4, 31.8, 4, 8.8, 1.1, 1.1, with_(fur(0x1A1218), lambda q: None)); hornchain(b, (3, 32.3, 4.6), [(1.5, 1.3, -26, 14), (1.5, 1.1, 10, 4), (1.4, .8, 16, 4), (1.2, .5, 16, 0)], horn(0xE0B040, 0xE0B040, 3), horn(0xFFE8A0, 0xFFE8A0, 3))
m = Model('mempo'); b = m.bone('h'); BL_ = lacquer(0x1C1820)
def men(q):
    lacquer(0x2A1218)(q)
    if q.face == 'south': q.art(['RR...............RR', 'RRRR...........RRRR', '.RRRRR..RRR..RRRRR.', '...RRRRRRRRRRRRR...', '..GGGGGKKKKKGGGGG..', '.KKKKKKKKKKKKKKKKK.', '.KWKWWKWWKWWKWWKWK.', '.KKWKKKKKKKKKKKWKK.', '..KKRRRRRRRRRRRKK..', '...RRRGGGGGGGRRR...'], {'R': 0xA81828, 'K': 0x0E0A10, 'W': 0xF4E8D0, 'G': 0xE0A830}, y0=0)
b.box(-4.8, 23.4, 4.3, 9.6, 5, 1, men).box(-1.1, 26.6, 5.2, 2.2, 1.7, .9, lacquer(0x8E1424)).both(4.5, 23.8, .8, .6, 3.8, 4, BL_).both(2.6, 24.4, 5.2, .6, 1.8, .6, bone(0xF4E8D0)).both(1, 26, 5.4, 3.4, .5, .5, fur(0xE8E4DC), rot=(0, -10, -16)).both(4.5, 27, -4.6, .35, .7, 5.6, cloth(0xA81828)).box(-4.7, 27, -4.85, 9.4, .7, .35, cloth(0xA81828)); t = m.bone('band', (0, 27, -4.9), 'h', rot=(16, 0, 0)); t.box(-1.1, 21.6, -5.1, .9, 5.4, .25, cloth(0xA81828)).box(.2, 22.4, -5, .9, 4.6, .25, cloth(0x7E1020))
m = Model('led'); b = m.bone('h')
def led(q):
    lacquer(0x101218)(q)
    if q.face == 'south': q.art(['....................', '..CC............CC..', '...CCC........CCC...', '.....CCC....CCC.....', '...CCC........CCC...', '..CC............CC..', '....................', '....................', '.M................M.', '.MM.M.M.M..M.M.M.MM.', '..MMMMMMMMMMMMMMMM..', '...MMM.M.M..M.MMM...', '.....MMMMMMMMMM.....', '....................'], {'C': 0x3CF0FF, 'M': 0xFF3CA0}, y0=1, glow='CM')
b.box(-5, 24, 4.2, 10, 8, 1, led).both(4.6, 24.4, .4, .6, 7.2, 4, lacquer(0x1C1F2A)).both(5, 27.4, .8, .3, 1.2, 3, lamp(0x3CF0FF)).both(4.6, 28, -4.7, .4, 1, 5.2, leather(0x16161C)).box(-4.8, 28, -4.95, 9.6, 1, .35, leather(0x16161C))
# ---------------------------------------------------------------- Begleiter
def quad(name, F1, F2, FK, iris, ears, tail, snout=1.5, glow=0):
    m = Model(name); b = m.bone('koerper', (0, 4.6, 0)); b.box(-1.8, 3, -3.4, 3.6, 3.4, 6.4, F1).box(-1.4, 2.8, -.4, 2.8, 2.4, 3.6, F2); h = m.bone('kopf', (0, 6.2, 2.6), 'koerper'); h.box(-2.3, 5, 2.4, 4.6, 3.8, 3.8, F1).box(-1, 5, 6.1, 2, 1.5, snout, F2).box(-.4, 6.1, 6.1 + snout, .8, .5, .3, FK); eye(h, .95, 6.7, 6.15, .95, 1.1, iris, glow)
    for s, nm in ((1, 'l'), (-1, 'r')): e = m.bone('ohr_' + nm, (1.6 * s, 8.6, 4), 'kopf', rot=(0, 0, -8 * s)); w, hh = ears; e.box(1.6 * s - w / 2, 8.6, 3.6, w, hh * .6, .8, F1).box(1.6 * s - w * .3, 8.6 + hh * .6, 3.65, w * .6, hh * .5, .7, F1).box(1.6 * s - w * .25, 8.7, 4.35, w * .5, hh * .6, .15, F2)
    t0 = 'koerper'
    for i, (w, L, mt) in enumerate(tail): t = m.bone(f'schwanz{i}', (0, 5.6, -3.2 - i * 1.9), t0, rot=(30 if i == 0 else 9, 0, 0)); t.box(-w / 2, 5.6 - w / 2, -3.2 - i * 1.9 - L, w, w, L + .3, mt); t0 = f'schwanz{i}'
    for x, z, nm in ((1, 2, 'vl'), (-1, 2, 'vr'), (1, -2.4, 'hl'), (-1, -2.4, 'hr')): g = m.bone('bein_' + nm, (1.1 * x, 3.4, z), 'koerper'); g.box(1.1 * x - .5, 1, z - .5, 1, 2.6, 1, F1).box(1.1 * x - .55, 0, z - .55, 1.1, 1.1, 1.2, F2)
BC = fur(0x24222C, rough=.1); quad('p_katze', BC, fur(0x33303E, rough=.08), fur(0xE88AA0), 0xFFD23C, (1.7, 2), ((.9, 2, BC), (.85, 2, BC), (.8, 2, BC), (.9, 1.8, BC)), .9, .8); m = Model.ALL['p_katze']; m.bones['kopf'].box(-2.4, 4.8, 2.2, 4.8, .8, 4, lacquer(0xC01A2E)).cbox(0, 4.6, 6.3, .9, .9, .7, GOLD)
WG = fur(0x7C8AA4, rough=.13); quad('p_wolf', WG, fur(0xF2F4FA, rough=.07), fur(0x1C1A22), 0x5CD0FF, (1.6, 2.2), ((1.7, 2, WG), (2.4, 2.2, WG), (2.2, 2, WG), (1.4, 1.6, fur(0xF2F4FA))), 2.2, .9); Model.ALL['p_wolf'].bones['koerper'].box(-2.1, 3.6, 1, 4.2, 3.4, 2.4, fur(0xE4E8F2, rough=.1))
def lung(name, C1, C2, n=11, S=1.):
    """Langer Drache als Kette, Kopf vorne (+z)."""
    SC = with_(leather(C1, rough=.08), lambda q: (q.put((q.x + (q.y % 2) * 2) % 4 == 0, tuple_(C1, .62)), q.face == 'down' and q.put(q.y >= 0, C2))); BE = leather(C2, rough=.06); HR = horn(0xF0E2B8, 0xF0E2B8, 3); m = Model(name); h = m.bone('kopf', (0, 8, 5)); h.box(-1.5, 6.9, 5, 3, 2.4, 3, SC).box(-1.1, 6.8, 7.9, 2.2, 1.5, 2.4, SC).box(-.95, 6.2, 5.4, 1.9, .8, 4.4, BE).both(.35, 8.2, 9.6, .5, .4, .5, SC).both(.8, 9.2, 5.4, .5, 2.2, .5, HR, rot=(-40, 0, -14), pivot=(1, 9.2, 5.6)).both(1.4, 10.4, 4, .4, 1.4, .4, HR, rot=(-10, 0, -40)).both(1.1, 6.9, 9.4, .25, .25, 4, BE, rot=(-14, 44, 0), pivot=(1.1, 7, 9.6)).box(-1.7, 7.4, 4, 3.4, 2.6, 1.3, fur(C2)); eye(h, .75, 8.3, 7.95, .7, .7, 0xFFF0A0, 1)
    pr = 'kopf'
    for i in range(n):
        w = 2.3 - max(0, i - 4) * .2; b = m.bone(f's{i:x}', (0, 8, 5 - i * 1.9), pr); b.box(-w / 2, 8 - w / 2, 3 - i * 1.9, w, w, 2.2, SC).box(-.3, 8 + w / 2 - .1, 3.3 - i * 1.9, .6, .9, 1.4, fur(C2), rot=(-14, 0, 0)); pr = f's{i:x}'
        if i in (2, 6): b.both(w / 2 - .3, 5.6, 3.6 - i * 1.9, .7, 2.2, .7, SC).both(w / 2 - .45, 5.2, 3.6 - i * 1.9, 1, .5, 1.4, HR)
    b.box(-.9, 7.4, 1.4 - i * 1.9, 1.8, 1.6, 2, fur(C2)).box(-.5, 7.6, -.4 - i * 1.9, 1, 1, 2, fur(C2))
def tuple_(c, k): v = (rgb(c) * k).astype(int); return int(v[0]) << 16 | int(v[1]) << 8 | int(v[2])
lung('p_lung', 0xC42030, 0xF0B83C)
# Teile für die Drachen-Aura
m = Model('a_lkopf'); b = m.bone('b'); SC = with_(leather(0x1E8A6A, rough=.08), lambda q: q.put((q.x + (q.y % 2) * 2) % 4 == 0, 0x8AFFD8, .8)); HR = horn(0xF0E2B8, 0xF0E2B8, 3); b.box(-2, -1.5, -1, 4, 3.2, 4, SC).box(-1.5, -1.7, 2.8, 3, 2, 3.2, SC).box(-1.3, -2.4, 0, 2.6, .9, 5.4, leather(0xD8B050)).both(.9, 1.5, -.4, .7, 3, .7, HR, rot=(-44, 0, -14), pivot=(1.2, 1.5, 0)).both(1.5, -1.2, 5.2, .35, .35, 5, lamp(0x8AFFD8), rot=(-14, 44, 0), pivot=(1.5, -1, 5.4)).box(-2.3, -1, -2.2, 4.6, 3.6, 1.6, fur(0x8AFFD8)); eye(b, 1, .3, 2.85, .9, .9, 0xFFF0A0, 1)
m = Model('a_lleib'); b = m.bone('b'); b.box(-1.5, -1.5, -1.6, 3, 3, 3.2, SC).box(-1.1, -1.65, -1.6, 2.2, .3, 3.2, leather(0xD8B050)).box(-.35, 1.4, -1.2, .7, 1.2, 2, lamp(0x8AFFD8), rot=(-12, 0, 0))
# ---------------------------------------------------------------- Totem
m = Model('t_staender'); b = m.bone('b'); W = lacquer(0x3A1A16); b.box(-6.4, 0, -2.2, 12.8, 1, 4.4, W).both(4, 1, -1, 1.4, 10.6, 1.8, W).box(-4.4, 2, -.5, 8.8, 1, 1, W).both(3.8, 5, .6, 1.8, .8, 2.2, W).both(3.8, 6, 2.2, 1.8, 1.2, .6, W).both(3.8, 9, .6, 1.8, .8, 2.2, W).both(3.8, 10, 2.2, 1.8, 1.2, .6, W)
for n, y, mt, wr in (('o', 10.6, K['blut'][0], K['blut'][1]), ('u', 6.6, K['schatten'][0], K['schatten'][1])): k_ = m.bone(n, (0, y, 1.5), rot=(0, 0, 90)); katana(k_, (0, y - 2.6, 1.5), mt, wr, L=10.6, w=1.2, grip=4, n=7, bend=1.6, gr=1.2, guard=metal(0x7A1420) if n == 'o' else metal(0x2A2436))
m = Model('t_kugel'); b = m.bone('kugel', (0, 8.4, 0)); OB = with_(crystal(0xFF8A1E, .8), lambda q: q.put(((q.x - q.w * .3) ** 2 + (q.y - q.h * .3) ** 2) < 2.5, 0xFFF4D0, 1))
for rr, h in ((4.4, 3), (3.8, 5.6), (2.8, 7.4), (1.6, 8.6)): oct_(b, 0, 8.4 - h / 2, 0, rr, h, OB)
s_ = m.bone('sockel'); s_.box(-3.6, 0, -3.6, 7.2, 1, 7.2, lacquer(0x1C1820)).box(-2.8, 1, -2.8, 5.6, 1, 5.6, GOLD); [s_.box(-.6, 1.6, 2.4, 1.2, 4, 1, GOLD, rot=(22, i * 90 + 45, 0), pivot=(0, 1.6, 0) if 0 else (2.2 * math.sin(math.radians(i * 90 + 45)), 1.6, 2.2 * math.cos(math.radians(i * 90 + 45)))) if 0 else s_.cbox(3 * math.sin(math.radians(i * 90 + 45)), 3.4, 3 * math.cos(math.radians(i * 90 + 45)), 1.1, 3.4, 1.1, GOLD, rot=(24, i * 90 + 45, 0)) for i in range(4)]
# ---------------------------------------------------------------- Halterungen für die Flaggen
PO, FI = wood(0x6A4A2E), metal(0xE8AE34); HO = leather(0x2A221E)
m = Model('f_mast'); b = m.bone('b'); b.box(3.2, 9, -4.7, .8, 30.2, .8, PO); oct_(b, 3.6, 39.2, -4.3, .8, 1.2, FI); b.box(3.35, 40.4, -4.55, .5, 1.4, .5, FI).box(2.6, 12, -5.1, 2, 1.6, 2.8, HO).box(2.6, 19.4, -5.1, 2, 1.6, 2.8, HO).both(2, 12.8, 2.05, 1, 11.2, .3, HO).both(2, 23.9, -2.4, 1, .35, 4.8, HO)
m = Model('f_stab'); b = m.bone('b'); b.box(-.35, -4, -.35, .7, 28, .7, PO); oct_(b, 0, 24, 0, .7, 1, FI); b.box(-.22, 25, -.22, .44, 1.3, .44, FI)
m = Model('f_gurt'); b = m.bone('b'); b.cbox(0, 13.4, -4.7, 3, 3, .6, FI, rot=(0, 0, 45)).both(2, 12.8, 2.05, 1, 11.2, .3, HO).both(2, 23.9, -2.4, 1, .35, 4.8, HO).both(2, 12.8, -2.5, 1, 11.2, .3, HO)
m = Model('f_banner'); b = m.bone('b'); LQB = lacquer(0x1A1820); b.box(-.4, 11, -3.9, .8, 31.6, .8, LQB); oct_(b, 0, 42.6, -3.5, .9, 1.1, FI); b.box(-5.6, 41.2, -4.75, 11.2, .7, .7, LQB).both(5.4, 41.1, -4.85, .6, .9, .9, FI).box(-1.6, 13, -4.3, 3.2, 7, 1.6, HO).both(2, 12.8, 2.05, 1, 11.2, .3, HO).both(2, 23.9, -2.4, 1, .35, 4.8, HO)
m = Model('f_kern'); b = m.bone('b'); b.box(-1.2, 12, -3.4, 2.4, 11.4, 1.2, metal(0x4A5060)).box(-.4, 13, -3.6, .8, 9.4, .3, FI)
m = Model('f_hut'); b = m.bone('h'); FB = cloth(0x1E1C26, .06); oct_(b, 0, 31.6, 0, 7, .8, FB); b.box(-4.6, 32.4, -4.6, 9.2, 8, 9.2, cloth(0xF2F0EA, .04)).box(-4.75, 32.4, -4.75, 9.5, 1.7, 9.5, FB).box(-4.75, 40.2, -4.75, 9.5, .7, 9.5, FB)
m = Model('f_band'); b = m.bone('h'); FW = cloth(0xF4F2EC, .05); sides(b, -4.7, 29.3, 4.45, 9.4, 2.6, .45, FW)
for s, n_ in ((1, 'l'), (-1, 'r')): t = m.bone(n_, (.5 * s, 30.4, -5), 'h', rot=(20, 0, 14 * s)); t.box(.5 * s - .8, 23.6, -5.2, 1.6, 6.8, .25, FW)
b.box(-1, 29.6, -5.4, 2, 2, .7, FW)
m = Model('f_schal'); b = m.bone('h'); b.box(-4.8, 22.6, -4.6, 9.6, 2.4, 9.2, cloth(0xF2F0EA, .07, weave=.06)).box(-4.6, 22.2, 3.4, 9.2, 2.2, 1.5, cloth(0xE4E2DC, .07, weave=.06))
m = Model('w_lanze'); b = m.bone('b'); b.box(-.4, -8, -.4, .8, 25.4, .8, PO).box(-.6, -2.6, -.6, 1.2, 5.2, 1.2, leather(0x4A2C1E)).box(-.55, -8.8, -.55, 1.1, 1, 1.1, FI).box(-.65, 16.6, -.65, 1.3, 1, 1.3, FI).box(-.8, 17.6, -.2, 1.6, 2.2, .4, kb(0xAAB4C6, 0xFFFFFF, .2, 'glatt')).box(-.5, 19.8, -.18, 1, 1.3, .36, metal(0xC8D0DE)).box(-.2, 21.1, -.14, .4, .9, .28, metal(0xE8EEF8))
m = Model('t_pokal'); b = m.bone('b'); GD = metal(0xF0B83A, .03, .36); b.box(-3, 0, -3, 6, 3.8, 6, lacquer(0x1C1820)).box(-3.3, 3.6, -3.3, 6.6, .6, 6.6, GD).box(-3.3, 0, -3.3, 6.6, .5, 6.6, GD); oct_(b, 0, 4.2, 0, 2, .7, GD); oct_(b, 0, 4.9, 0, .9, 2.2, GD); oct_(b, 0, 7.1, 0, 1.9, .8, GD); oct_(b, 0, 7.9, 0, 3, 1.4, GD); oct_(b, 0, 9.3, 0, 3.6, 3.6, GD); oct_(b, 0, 12.9, 0, 3.9, .6, GD); oct_(b, 0, 13.3, 0, 3.2, .25, metal(0x8A5A14))
b.both(3.6, 11.6, -.5, 1.9, .7, 1, GD).both(4.9, 8.8, -.5, .7, 3.4, 1, GD).both(3, 8.4, -.5, 2.4, .7, 1, GD); b.cbox(0, 11.2, 3.7, 1.6, 1.6, .3, metal(0xFFF0B0), rot=(0, 0, 45))
