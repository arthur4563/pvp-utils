"""Zweites Paket Cosmetics: Hüte, Masken, Flügel, Rücken, Begleiter, Waffen, Totem."""
from lib import *
from hats import oct_, sides, GOLD, SILVER, hornchain
from wings import bird, leathery, skinmat, flip
from pets import eye
from PIL import ImageDraw
SHINE = lambda v: (lambda q: q.g.__setitem__(slice(None), v))
def gem(c, glow=.55):
    """Geschliffener Stein: schräge Flächen in vier Helligkeiten."""
    r = ramp(c, 9, .5, 1.5, .05)
    def f(q):
        x, y = q.x / max(1, q.w - 1) - .5, q.y / max(1, q.h - 1) - .5; k = (np.arctan2(y, x) / (np.pi / 4) + 8.5).astype(int) % 8; q.L = np.array([.78, .52, .36, .44, .62, .92, .98, .7])[k]
        if q.face == 'up': q.L = np.maximum(q.L, .75)
        q.L += .1 * ((q.x + q.y) % 9 == 0); q.paint(r); q.g[:] = glow * (.4 + .6 * (q.L > .7))
    return f
DIA = gem(0x5FE3F0)

# =============================================================== Kopf
# ---- Ritterhelm mit Federbusch
m = Model('ritterhelm'); b = m.bone('h'); ST = metal(0xA9B3C2, .03, .22)
def trim(mt, c=0xD9A43C):
    def f(q): mt(q); q.face in ('south', 'north', 'east', 'west') and q.put(q.y == q.h - 1, c)
    return f
def visor(q):
    ST(q)
    if q.face == 'south':
        q.put((q.y == 3) | (q.y == 0), 0xD9A43C); mid = q.w // 2; q.put(((q.y == 1) | (q.y == 2)) & (np.abs(q.x - mid + .5) > 1.4) & (q.x > 1) & (q.x < q.w - 2), 0x0C0D12)
        for yy in (6, 8, 10): q.put((q.y == yy) & (np.abs(q.x - mid + .5) > 1.6) & (np.abs(q.x - mid + .5) < 7) & (q.x % 2 == 0), 0x14161D)
b.box(-4.8, 27.4, -4.8, 9.6, 5.6, 9.6, trim(ST)).box(-4.1, 33, -4.1, 8.2, 1.2, 8.2, ST).box(-3, 34.2, -3.2, 6, .8, 6.4, ST).box(-4.9, 23.7, -5, 9.8, 3.9, 6.4, trim(ST)).box(-4.7, 23.8, 1.4, 9.4, 3.7, 3.2, ST).box(-5, 23.6, 4.4, 10, 6.8, 1, visor).box(-.6, 24, 5.3, 1.2, 6.4, .5, GOLD).both(4.75, 28.4, 1.6, .6, 1.6, 1.6, GOLD).box(-.5, 34.8, -4.2, 1, .8, 8.2, GOLD)
par = 'h'
for i in range(6): p = m.bone(f'p{i}', (0, 35.4 + i * .35, 1.2 - i * 1.5), par, rot=(-10 if i else -4, 0, 0)); w = (2, 2.5, 2.7, 2.5, 2, 1.3)[i]; p.box(-w / 2, 35.2 + i * .35, -.8 - i * 1.5, w, (2.6, 3.1, 3.2, 2.9, 2.4, 1.8)[i], 2, fur(0xB01628 if i % 2 else 0xC41E32, rough=.16)); par = f'p{i}'
# ---- Eiskrone
m = Model('eiskrone'); b = m.bone('h'); IC = blade(0x6AC4F4, 0xF4FDFF, .75, 'y')
for i in range(12):
    r = (0, i * 30, 0); pv = (0, 32, 0); h = (7.4, 3.6, 5.2, 3.6)[i % 4]; w = 1.9 if i % 2 == 0 else 1.5; b.box(-1.36, 31.6, 4.5, 2.72, 1.5, .9, metal(0xB9D2EA), rot=r, pivot=pv); b.box(-w / 2, 33, 4.55, w, h * .62, .8, IC, rot=r, pivot=pv); b.box(-w * .32, 33 + h * .62, 4.65, w * .64, h * .26, .6, IC, rot=r, pivot=pv); b.box(-w * .16, 33 + h * .88, 4.75, w * .32, h * .16, .4, IC, rot=r, pivot=pv)
    if i % 4 == 0: b.box(-.6, 31.9, 5.35, 1.2, 1, .25, lamp(0x3CC8FF), rot=r, pivot=pv)
# ---- Diamant-Diadem
m = Model('diadem'); b = m.bone('h'); sides(b, -4.75, 30.6, 4.55, 9.5, .9, .45, GOLD)
for s, (x, y, h, an) in ((s, v) for s in (1, -1) for v in ((1.5, 31.4, 2.6, -14), (2.9, 31.4, 1.8, -22), (4.1, 31.4, 1.2, -30))): b.box(x * s - .28, y, 4.6, .56, h, .4, GOLD, rot=(0, 0, an * s), pivot=(x * s, y, 4.8)); b.cbox(x * s + (math.sin(math.radians(-an)) * h) * s, y + h + .25, 4.85, .95, .95, .6, DIA, rot=(0, 0, 45))
b.box(-.35, 31.4, 4.6, .7, 1.2, .4, GOLD).both(1.9, 30.7, 4.95, .7, .7, .25, DIA).both(3.5, 30.7, 4.95, .7, .7, .25, DIA); g = m.bone('dia', (0, 33.6, 5), 'h')
g.cbox(0, 33.6, 4.95, 2.1, 2.1, .9, DIA, rot=(0, 0, 45)).cbox(0, 33.6, 4.95, 1.3, 1.3, 1.3, DIA, rot=(0, 0, 45)); [g.cbox(x, y, 4.8, .5, .5, .8, GOLD) for x, y in ((0, 35.3), (0, 31.9), (1.7, 33.6), (-1.7, 33.6))]
# ---- Piratenhut
m = Model('pirat'); b = m.bone('h'); PB = leather(0x26222C, rough=.1)
def rim(q): PB(q); q.face in ('south', 'north', 'east', 'west') and q.put(q.y == 0, 0xD9A43C)
def skull(q):
    rim(q)
    if q.face == 'south': q.art(['..WWWWW..', '.WWWWWWW.', '.W..W..W.', '.W..W..W.', '.WWW.WWW.', '..WWWWW..', 'W..W.W..W', '.WW...WW.', '..WWWWW..', '.WW...WW.'], {'W': 0xEDE6D6}, y0=2)
TR = 0xD9A43C
def bow(q, left):
    """Hochgeklappte Krempe: Höhe fällt nach außen im Bogen ab, Goldborte am Rand."""
    PB(q)
    if q.face not in ('south', 'north'): q.cut(np.ones_like(q.L)) if q.face == 'up' else None; return
    x = q.x if q.face == 'south' else q.w - 1 - q.x; k = (x if left else q.w - 1 - x) / (q.w - 1); top = np.round((k ** 1.7) * q.h * .44); q.put((q.y >= top) & (q.y <= top + 1), TR); q.cut(q.y < top)
b.box(-4.6, 31.4, -4.2, 9.2, 4.6, 8.4, PB).box(-3.6, 36, -3.4, 7.2, .8, 6.8, PB); b.box(-2.6, 31.2, 4.7, 5.2, 6.4, .8, skull).box(-2.6, 31.2, -5.5, 5.2, 6.4, .8, rim)
for z, e in ((5.1, 1), (-5.1, -1)):
    for s in (1, -1): b.box(2.6 if s > 0 else -9, 31.2, z - .4, 6.4, 6.4, .8, (lambda l: lambda q: bow(q, l))(s > 0), rot=(0, 34 * s * e, 0), pivot=(2.6 * s, 31.2, z))
b.both(7.5, 31.2, -1.8, .7, 3.7, 3.6, rim)
f = m.bone('feder', (3.6, 34, 1.6), 'h', rot=(-34, 0, -30)); f.box(3.4, 34, .4, .35, 8.4, 2.6, on('west east', lambda q: (q.base(.05, .12, 0), q.paint(ramp(0xC02030)), q.put(q.x == q.w // 2, 0x7A1420), q.cut(((q.y < 4) & (np.abs(q.x - 2) > q.y * .7 + .5)) | ((q.y % 4 == 3) & (q.x == 0)))), cloth(0xC02030)))
# ---- Pilotenmütze
m = Model('pilot'); b = m.bone('h'); LB, FL = leather(0x7A4C2C, 0xC89A60), fur(0xE8D8B8, rough=.14)
b.box(-4.7, 28.6, -4.8, 9.4, 4.4, 8.6, LB).box(-4.7, 30.8, 3.6, 9.4, 2.2, 1.1, LB).box(-3.9, 33, -4, 7.8, .9, 8, LB).both(4.5, 23.4, -2.4, .7, 5.6, 4, LB).both(4.4, 23, -2.6, .9, .9, 4.4, FL).box(-4.9, 28, -5.1, 9.8, 1.2, .8, FL).box(-4.9, 30.3, 4.3, 9.8, .9, .8, FL)
for s in (1, -1): oct_(b, 2.3 * s, 32.4, 4.5, 1.75, 1.1, metal(0xB08A4A), 'z'); oct_(b, 2.3 * s, 32.4, 5.5, 1.25, .25, with_(lacquer(0x2E5A6A), lambda q: q.put((q.x + q.y) % 7 < 2, 0xBFEFFF)), 'z')
b.box(-.6, 32.1, 4.9, 1.2, .6, .5, metal(0xB08A4A)).both(4, 31.9, 4.2, .9, 1.1, .7, leather(0x3A2418)).both(4.65, 31.9, -4.6, .3, 1.1, 9, leather(0x3A2418)).box(-4.8, 31.9, -5, 9.6, 1.1, .3, leather(0x3A2418))
# ---- Pharao
m = Model('pharao'); b = m.bone('h')
def nemes(q):
    n = q.h if q.face not in ('up', 'down') else q.h; cloth(0xE0A832, .04, weave=.015)(q); q.put((q.y % 4) >= 2, 0x1E4A9A)
    q.c *= (.9 + .2 * noise(q.w, q.h, q.seed, 4, 4))[..., None]
b.box(-4.8, 30.2, -4.8, 9.6, 2.8, 9.6, nemes).box(-3.9, 33, -3.9, 7.8, 1, 7.8, nemes).both(4.6, 22.2, -3.8, 1.1, 9.6, 5.8, nemes, rot=(0, 0, 9), pivot=(4.7, 31.6, 0)).both(3.3, 15.8, 1.6, 2.6, 8, .9, nemes, rot=(0, 0, 5), pivot=(4.6, 23.6, 2)).box(-5, 21, -5.6, 10, 10, 1, nemes, rot=(5, 0, 0), pivot=(0, 31, -5)).box(-1.2, 14.6, -5.9, 2.4, 6.8, .9, with_(GOLD, lambda q: q.put(q.y % 4 == 3, 0x1E4A9A)))
sides(b, -4.95, 29.9, 4.55, 9.9, 1.3, .55, GOLD); b.box(-.7, 30.4, 5, 1.4, 2.6, .8, GOLD).box(-1.2, 32.6, 5, 2.4, 1.7, .7, with_(GOLD, lambda q: q.face == 'south' and q.put((np.abs(q.x - 2) == 1) & (q.y == 1), 0xE0203C, 1))).box(-.6, 33.9, 5.2, 1.2, 1.1, 1.3, GOLD).box(-.45, 30.7, 5.75, .9, .9, .25, lamp(0x2CA8FF))
# ---- Cowboyhut
m = Model('cowboy'); b = m.bone('h'); CW = leather(0x8E5E34, rough=.1); oct_(b, 0, 31.8, 0, 6.6, .7, CW); b.both(5.6, 31.9, -4.4, 2.6, .7, 8.8, CW, rot=(0, 0, 38), pivot=(5.7, 32, 0)).box(-3.4, 31.7, 6, 6.8, .65, 1.6, CW, rot=(12, 0, 0), pivot=(0, 32, 6)).box(-3.4, 31.7, -7.6, 6.8, .65, 1.6, CW, rot=(-10, 0, 0), pivot=(0, 32, -6))
b.box(-4.6, 32.4, -4.8, 9.2, 3, 9.6, CW).box(-4.2, 35.4, -4.4, 8.4, 1.4, 8.6, CW).both(1, 36.8, -4, 2.8, .9, 7.6, CW).box(-4.75, 32.4, -4.95, 9.5, 1.3, 9.9, with_(leather(0x3A2414), lambda q: q.face not in ('up', 'down') and q.put((q.y == 1) & (q.x % 5 == 2), 0xD9DEE8))).box(-1, 32.3, 4.85, 2, 1.5, .5, SILVER).box(-.4, 32.7, 5.25, .8, .7, .2, lamp(0x3CC8C8))

# =============================================================== Gesicht
m = Model('gasmaske'); b = m.bone('h'); RU, DM = leather(0x2C302E, rough=.07), metal(0x5C6468)
def glass(q): r = ramp(0xD98A1E, 8, .5, 1.5); q.L[:] = .7 - .5 * q.y / max(1, q.h - 1); q.L += .4 * (((q.x + q.y) % 8) < 2); q.paint(r); q.g[:] = .35
b.box(-4.6, 24, 4.2, 9.2, 7.2, .9, RU).box(-2.6, 23.4, 4.6, 5.2, 4, 1.6, RU).both(4.4, 25, .6, .5, 5, 4.2, RU).both(4.5, 28.6, -4.7, .35, .9, 5.6, leather(0x17181A)).box(-4.8, 28.6, -4.9, 9.6, .9, .35, leather(0x17181A)).box(-.5, 31, 3.4, 1, 1.8, 1, RU)
for s in (1, -1): oct_(b, 2.2 * s, 28.8, 5, 1.85, .7, DM, 'z'); oct_(b, 2.2 * s, 28.8, 5.6, 1.4, .25, glass, 'z')
oct_(b, 0, 25.4, 6.1, 1.5, .9, DM, 'z'); oct_(b, 0, 25.4, 6.9, 1.2, .3, with_(lacquer(0x1C1E20), lambda q: q.put(q.x % 2 == 0, 0x4A5054)), 'z'); fl = m.bone('filter', (3.2, 25.2, 5.2), 'h', rot=(0, 38, -12)); oct_(fl, 3.2, 25.2, 5.2, 1.5, 2.8, with_(DM, lambda q: q.put(q.y == q.h // 2, 0xC8482A)), 'z'); oct_(fl, 3.2, 25.2, 7.9, 1.1, .3, lacquer(0x17181A), 'z')
m = Model('schaedel'); b = m.bone('h'); BO = bone(0xE6DCC4)
def sk(q):
    BO(q)
    if q.face == 'south': q.art(['...................', '.KKKKKK.....KKKKKK.', '.KKKKKKK...KKKKKKK.', '.KKKGKKK...KKKGKKK.', '.KKKKKK.....KKKKKK.', '..KKKK..KKK..KKKK..', '.......KKKKK.......', '.......KK.KK.......', '...................'], {'K': 0x15121A, 'G': 0x4CF2FF}, y0=1, glow='G')
b.box(-4.8, 26.6, 4.4, 9.6, 5.6, .9, sk).box(-3.8, 25.4, 4.5, 7.6, 1.5, .9, with_(BO, lambda q: q.face == 'south' and q.put((q.x % 3 == 0) & (q.y > 0), 0x2A2430))).both(4.5, 26.8, 1.4, .6, 5, 3.4, BO).both(3.6, 27, 4.9, 1.5, 1.2, .9, BO).box(-4.4, 31.6, 4.7, 8.8, .8, 1, BO); j = m.bone('kiefer', (0, 26, 2), 'h'); j.box(-3.6, 23.4, 4.4, 7.2, 1.7, .9, with_(BO, lambda q: q.face == 'south' and q.put((q.x % 3 == 0) & (q.y < 2), 0x2A2430))).both(3.4, 23.6, 1.6, .8, 2.6, 3.2, BO)
m = Model('ninja'); b = m.bone('h'); NC, NB = cloth(0x23283A, .08), cloth(0x9A1A2C, .07); b.box(-4.7, 23.7, -4.7, 9.4, 2.9, 9.4, with_(NC, lambda q: q.face not in ('up', 'down') and q.put((q.y == 3) & (q.x % 9 != 4), 0x171B29))).box(-4.75, 29.9, -4.75, 9.5, 1.9, 9.5, NB).box(-4.6, 31.8, -4.6, 9.2, 1.1, 9.2, NC)
b.box(-2.8, 29.8, 4.7, 5.6, 2.1, .45, with_(SILVER, lambda q: q.face == 'south' and q.art(['..X....', '.X.XXX.', '.X...X.', '..XXX..'], {'X': 0x3A4254}))).both(2.2, 30.5, 5.1, .5, .6, .2, metal(0x5C6476)).box(-1, 29.8, -5.5, 2, 2, .9, NB)
for s, n in ((1, 'l'), (-1, 'r')): t = m.bone(n, (.4 * s, 30.4, -5.2), 'h', rot=(22, 0, 14 * s)); t.box(.4 * s - .75, 23.4, -5.4, 1.5, 7, .3, with_(NB, lambda q: q.cut((q.y == q.h - 1) & (q.x == 1))))

# =============================================================== Flügel
bird('adler', 0x8A6038, 0x2E2018, 0xC09A64, cloth(0x7A5634, .1, weave=0)); bird('rosen', 0xF49AC0, 0xFFE6F0, 0xE0608E, cloth(0xD8D0D8, .05, weave=0), lit=.25)
leathery('eisdrache', 0x5AA8E0, 0x2A4E9A, 0x2C3E66, 0xE8F6FF, glow=.75, vein=0xA8E8FF)
def torn(mt, seed):
    def f(q): mt(q); n = noise(q.w, q.h, seed, 5, 5); q.cut(n > .66); q.g[(n > .58) & (n <= .66)] = .9; q.c[(n > .58) & (n <= .66)] = rgb(0x4CF2E0)
    return f
def soul():
    m = Model('seelen'); B, k = bone(0xD8CDB4), .86; X = 21.5 * k; a = m.bone('a', (1.6, 20, -2.6), rot=(0, 0, 44)); b = m.bone('b', (11.6 * k, 20, -2.6), 'a', rot=(0, 0, 8))
    a.box(1.4, 19.3, -3.3, 9 * k, 1.4, 1.4, B).cbox(1.8, 20, -2.6, 2.2, 2.2, 2, B).cbox(11.2 * k, 20, -2.6, 2.1, 2.1, 1.9, B); b.box(12 * k, 19.4, -3.2, 9 * k, 1.2, 1.2, B); c = m.bone('c', (X, 20, -2.6), 'b', rot=(0, 0, -20)); c.cbox(X, 20, -2.6, 2, 2, 1.8, B).box(X - .4, 20.8, -3, .8, 2.6, .8, B, rot=(0, 0, 16), pivot=(X, 21, -2.6))
    F = [(-20, 17.5), (-50, 17), (-82, 15), (-114, 12.5)]; SK = skinmat(0x24323E, 0x12262E, 30, 17, 17, .8, 0x2CB8B0)
    for i, (an, L) in enumerate(F):
        f = m.bone(f'f{i}', (X, 20, -2.6), 'c', rot=(0, 0, an + 90)); y = 20
        for q0, q1, w in ((0, .4, .95), (.4, .72, .8), (.72, .95, .62)): f.box(X - w / 2, y - L * q1, -2.6 - w / 2, w, L * (q1 - q0) - .3, w, B); f.cbox(X, y - L * q1, -2.6, w * 1.55, w * 1.5, w * 1.4, B)
        f.box(X - .25, y - L - 1.2, -2.85, .5, 2, .5, lamp(0x4CF2E0))
        if i < 3: d, L1 = F[i][0] - F[i + 1][0], F[i + 1][1]; wd = max(L, L1) * math.sin(math.radians(d)) + .6; f.box(X - wd, y - max(L, L1), -2.66, wd, max(L, L1), .12, flip(torn(skinmat(0x24323E, 0x12262E, d, L, L1, .7, 0x2CB8B0), 11 + i)), skip='up down west east')
soul()
def poly(q, pts):
    """Maske aus einem Umriss (0..1, 0..1), auf der Rückseite gespiegelt."""
    im = Image.new('L', (q.w * 4, q.h * 4), 0); ImageDraw.Draw(im).polygon([((1 - x if q.face == 'north' else x) * q.w * 4, y * q.h * 4) for x, y in pts], fill=255); return np.asarray(im.resize((q.w, q.h), Image.BOX)) > 120
def butter(c0, c1, pts, root, spots, glow=.45):
    A, B = ramp(c0, 9, .5, 1.35), ramp(c1, 9, .5, 1.3)
    def f(q):
        if q.face not in ('north', 'south'): q.cut(np.ones_like(q.L)); return
        M = poly(q, pts); x = (q.w - 1 - q.x if q.face == 'north' else q.x) / q.w; y = q.y / q.h; dx, dy = (x - root[0]) * q.w, (y - root[1]) * q.h; R = np.hypot(dx, dy); th = np.degrees(np.arctan2(dy, dx + 1e-6)); mx = R[M].max()
        L = .55 + (noise(q.w, q.h, q.seed, 5, 5) - .5) * .16 + .14 * (((th + 720) % 24) < 5); t = np.clip(R / mx, 0, 1)[..., None]; i = np.clip((L * 9).astype(int), 0, 8); q.c = A[i] * (1 - t) + B[i] * t; q.g[:] = glow * (1 - t[..., 0])
        e = M & ~(np.roll(M, 1, 0) & np.roll(M, -1, 0) & np.roll(M, 1, 1) & np.roll(M, -1, 1)); e2 = np.zeros_like(M)
        for s in (1, 2): e2 |= M & ~(np.roll(M, s, 0) & np.roll(M, -s, 0) & np.roll(M, s, 1) & np.roll(M, -s, 1))
        vein = (np.abs(((th + 720) % 24) - 12) * R < 24) & (R > 4); q.put(vein & M, 0x17131F); q.put(e2 | (M & (R > mx * .86)), 0x14111C); dots = (R > mx * .89) & (R < mx * .95) & (((th + 720) % 9) < 4.5); q.put(dots & M & ~e, spots, .8); q.cut(~M)
    return f
def schmetter():
    m = Model('schmetterling'); up = [(0, .92), (.05, .6), (.3, .2), (.66, 0), (.95, .06), (1, .3), (.88, .62), (.66, .84), (.36, .96)]; lo = [(0, .04), (.34, 0), (.72, .1), (.92, .34), (.84, .62), (.6, .78), (.5, 1), (.36, .86), (.14, .6)]
    a = m.bone('a', (1, 18.4, -2.9)); a.box(1, 17.2, -3, 19, 16, .14, butter(0x6A5CFF, 0x2C7CF0, up, (0, .92), 0xE6F4FF)); b = m.bone('b', (1, 18, -2.9)); b.box(1, 5.4, -3.15, 14, 13.4, .14, butter(0xB06BFF, 0x4A5CF0, lo, (0, .05), 0xF0E0FF)); k = m.bone('k'); k.box(0, 12.5, -3.8, .8, 8, 1.6, fur(0x1C1826)).box(0, 20.3, -3.9, 1, 1.6, 1.8, fur(0x241E32))
schmetter()
def holo(c):
    def f(q):
        q.c[:] = rgb(c); q.g[:] = 1
        if q.face not in ('north', 'south'): q.cut(np.ones_like(q.L)) if q.face in ('up', 'down') else None; return
        ed = (q.x == 0) | (q.x == q.w - 1) | (q.y == 0) | (q.y == q.h - 1); k = q.h - 1 - q.y; slope = q.x if q.face == 'south' else q.w - 1 - q.x; tip = k < (q.w - 1 - slope) * 1.3; line = np.abs(k - (q.w - 1 - slope) * 1.3) < 1.1
        inner = ((q.y % 4 == 2) & (q.x % 2 == 0)) | (q.x == q.w // 2) & (q.y % 6 < 4); q.c[ed | line] = rgb(0xD8FCFF); q.cut(~(ed | line | inner)); q.cut(tip & ~line)
    return f
def hologramm():
    m = Model('hologramm'); P, W = lacquer(0x20242F), lacquer(0xDDE2EC); a = m.bone('a', (2, 19, -3)); a.box(.4, 16.4, -4.3, 3.4, 5.6, 2, P).box(1.2, 17.4, -4.7, 1.9, 3.6, .5, W).box(1.7, 18, -4.95, .9, 2.4, .3, lamp(0x3CF0FF))
    for i, (an, L, w, d) in enumerate(((66, 17, 4.6, 3), (43, 20, 4.8, 3.4), (20, 18.5, 4.6, 3.4), (-4, 15.5, 4.2, 3.2), (-28, 12, 3.8, 3))): f = m.bone(f'f{i}', (2.4, 19, -3.2), 'a', rot=(0, 0, an + 90)); f.box(2.4 - w / 2, 19 - d - L, -3.2 - i * .12, w, L, .2, holo(0x2CC8F0), skip='up down west east'); f.box(2.4 - w / 2 - .1, 19 - d, -3.5 - i * .12, w + .2, .8, .8, P)
hologramm()
# ---- Pfauenrad
def plume(q):
    if q.face not in ('north', 'south'): q.cut(np.ones_like(q.L)) if q.face != 'up' else q.cut(np.ones_like(q.L)); return
    m = (q.w - 1) / 2; dx = q.x - m; cy = q.w * .62; G, T_ = ramp(0x2E8A5A, 8, .5, 1.4), ramp(0x1E7A8A, 8, .5, 1.4); L = .5 + .16 * (((q.y * 2 + np.abs(dx).astype(int) * 3) % 5) < 2) - .1 * np.abs(dx) / m; v = q.y / q.h; i = np.clip((L * 8).astype(int), 0, 7); t = np.clip(v * 1.6, 0, 1)[..., None]; q.c = T_[i] * (1 - t) + G[i] * t
    wid = np.where(q.y < cy * 2, np.sqrt(np.clip(1 - ((q.y - cy) / (cy + .5)) ** 2, 0, 1)) * (m + .6), np.maximum(1.2, (m + .6) * (1 - v) ** .55 * .95)); wid = np.where((q.y > cy) & (q.y < cy * 2.2), np.maximum(wid, (m + .6) * .62), wid); ragged = ((q.y + (dx > 0)) % 3 == 0) & (np.abs(dx) > wid - 1.1) & (q.y > cy * 1.8)
    R = np.hypot(dx / 1.0, (q.y - cy) / 1.25)
    for r, c, g in ((q.w * .43, 0xC8962C, .3), (q.w * .34, 0x2CB8A0, .5), (q.w * .24, 0x2450D8, .7), (q.w * .13, 0x120E3A, 0)): q.put(R < r, c, g)
    q.put((np.abs(dx) < .6) & (q.y > cy * 1.7), 0xE8DCA8); q.cut((np.abs(dx) > wid) | ragged)
m = Model('pfau')
for i, k in enumerate((-6, 6, -5, 5, -4, 4, -3, 3, -2, 2, -1, 1, 0)): L = 25 - abs(k) * .9; f = m.bone(f'f{abs(k)}' + ('l' if k < 0 else 'r' if k > 0 else ''), (0, 12, -3.4), rot=(0, 0, -k * 14.5)); f.box(-2.3, 14, -3.4 - (6 - abs(k)) * .16, 4.6, L - 2, .12, plume)
for i, k in enumerate((-3, 3, -2, 2, -1, 1, 0)): f = m.bone(f'g{abs(k)}' + ('l' if k < 0 else 'r' if k > 0 else ''), (0, 12, -4.8), rot=(0, 0, -k * 21)); f.box(-1.8, 13.4, -4.7 - (3 - abs(k)) * .14, 3.6, 12, .12, plume)
b = m.bone('kern'); oct_(b, 0, 12, -6, 2, 2.2, metal(0x2C7A8A), 'z'); oct_(b, 0, 12, -6.3, 1.1, .4, lamp(0x3CC8F0), 'z')

# =============================================================== Rücken
m = Model('schild'); b = m.bone('b'); cy, cz = 17.4, -3.6
def plank(k):
    def f(q): wood(0xB02A34 if k % 2 else 0xE0D2B4)(q); q.face in ('north', 'south') and q.put((q.x == 0), 0x3A2418)
    return f
for k in range(8): x = -6 + k * 1.5; h = 2 * math.sqrt(max(1, 6.3 ** 2 - (x + .75) ** 2)); b.box(x, cy - h / 2, cz - .4, 1.5, h, .8, plank(k))
for i in range(20): b.box(-1.05, cy + 5.8, cz - .7, 2.1, 1, 1.3, with_(metal(0x7C8696), lambda q: q.face == 'north' and i % 2 == 0 and q.put((q.x == 2) & (q.y == 1), 0xE8C46A)), rot=(0, 0, i * 18), pivot=(0, cy, cz))
oct_(b, 0, cy, cz - 1.3, 2, 1, metal(0x8E98A8), 'z'); oct_(b, 0, cy, cz - 1.9, 1.2, .7, metal(0xB4BECC), 'z'); [b.box(-.35, cy + 1.6, cz - .75, .7, 4.4, .4, metal(0x7C8696), rot=(0, 0, a), pivot=(0, cy, cz)) for a in (0, 90, 180, 270)]
m = Model('gitarre'); b = m.bone('b'); P = dict(rot=(0, 0, -36), pivot=(0, 16, -3.4)); z = -4.2
def burst(q):
    r = ramp(0xB01E1E, 9, .3, 1.5); x, y = q.x / max(1, q.w - 1) - .5, q.y / max(1, q.h - 1) - .5; q.L = .72 - 1.0 * np.maximum(np.abs(x), np.abs(y)) ** 1.5 + .12 * ((q.x + q.y) % 11 < 2); q.paint(r)
    if q.face == 'north': k = np.clip(1 - np.hypot(x, y) * 2.4, 0, 1)[..., None]; q.c = q.c * (1 - k * .7) + rgb(0xF0A030) * k * .7
for x, y, w, h in ((-3.6, 8, 7.2, 4.8), (-3, 12.8, 6, 1.8), (-3.4, 14.4, 2.6, 2.4), (.8, 14.4, 2.6, 2), (-3, 7.2, 6, 1)): b.box(x, y, z, w, h, 1.4, burst, **P)
b.box(-2.2, 9, z - .15, 4.4, 5, .2, lacquer(0xF0EADC), **P).box(-1.3, 9.4, z - .4, 2.6, .7, .4, SILVER, **P).box(-1.2, 11, z - .35, 2.4, .7, .3, lacquer(0x17181E), **P).box(-1.2, 12.6, z - .35, 2.4, .7, .3, lacquer(0x17181E), **P).box(-.7, 13.8, z - .3, 1.4, 11.4, .9, with_(wood(0x4A2E1C), lambda q: q.face == 'north' and q.put((q.y % 4 == 1), 0xD9DEE8)), **P).box(-1, 25.2, z - .2, 2, 2.8, .8, lacquer(0x17181E), **P).both(1.2, 0, 0, 0, 0, 0, SILVER) if 0 else None
b.box(-.7, 13.8, z - .3, 1.4, 11.4, .9, with_(wood(0x4A2E1C), lambda q: q.face == 'north' and q.put((q.y % 4 == 1), 0xD9DEE8)), **P); b.box(-1, 25.2, z - .2, 2, 2.8, .8, lacquer(0x17181E), **P)
for k in range(3): b.box(1, 25.5 + k * .85, z, .7, .5, .5, SILVER, **P); b.box(-1.7, 25.5 + k * .85, z, .7, .5, .5, SILVER, **P)
for k in range(4): b.box(-.5 + k * .28, 9.6, z - .5, .1, 16, .1, SILVER, dens=1, **P)
b.box(2, 8.6, z - .4, .7, .7, .4, GOLD, **P).box(2, 10, z - .4, .7, .7, .4, GOLD, **P).box(-.6, 12, -2.4, 1.2, 14, .3, leather(0x2A1C14, 0xB08A5A), rot=(0, 0, 36), pivot=(0, 18, -2.4))
m = Model('koecher'); b = m.bone('b'); P = dict(rot=(0, 0, -24), pivot=(1.4, 16, -3.6)); LQ = leather(0x6E4426, 0xD0A46A)
b.box(-.4, 10, -5.4, 3.6, 11, 3.2, LQ, **P).box(-.6, 20, -5.6, 4, 1.4, 3.6, leather(0x3E2616), **P).box(-.6, 9.6, -5.6, 4, 1.2, 3.6, leather(0x3E2616), **P).box(-.55, 14.6, -5.55, 3.9, 1, 3.5, GOLD, **P).box(.7, 14.4, -5.8, 1.4, 1.4, .4, lamp(0x4CC86A), **P)
for i, (x, zz, h, c) in enumerate(((.3, -4.7, 4.6, 0xE8E4DC), (1.5, -5, 5.4, 0xC02030), (2.5, -4.4, 4.2, 0xE8E4DC), (.9, -3.4, 5, 0xC02030), (2.2, -3.2, 5.6, 0xE8E4DC))): b.box(x - .15, 21, zz - .15, .3, h, .3, wood(0xB08A5A), **P); b.box(x - .55, 21 + h - 2.4, zz - .06, 1.1, 2.4, .12, cloth(c, .06), **P); b.box(x - .06, 21 + h - 2.4, zz - .55, .12, 2.4, 1.1, cloth(c, .06), **P)
p = np.array([-5.6, 16.2, -3.4]); ends = []; BW = wood(0x7A4A24)
for s in (1, -1):
    q0 = p + np.array([0, 0, 0.]); an = 0
    for i, (L, k) in enumerate(((2.8, -10), (2.6, -16), (2.4, -18), (1.8, 34))): an += k; b.box(q0[0] - .45, q0[1] if s > 0 else q0[1] - L - .2, -3.9, .9 - i * .1, L + .2, .9 - i * .1, BW, rot=(0, 0, an * s), pivot=tuple(q0)); q0 = q0 + rotm((0, 0, an * s)) @ np.array([0, L * s, 0.])
    ends.append(q0)
b.box(-6.1, 15, -4.1, 1.1, 2.6, 1.2, leather(0x3A2416)).box(ends[0][0] - .2, ends[1][1], -3.55, .16, ends[0][1] - ends[1][1], .16, cloth(0xE8E4DC), dens=1)
m = Model('schriftrolle'); b = m.bone('b'); PA = lambda q: (cloth(0xE8D9B4, .09, weave=.02)(q), q.face == 'north' and q.w > 10 and q.put((q.y == q.h // 2) & (q.x % 5 < 3) & (np.abs(q.x - q.w / 2) > 4), 0xA88A5A)); P = dict(rot=(0, 0, 14), pivot=(0, 17, -5))
for i, (a_, c_, e) in enumerate(((2.5, 1.05, 0), (1.05, 2.5, .02), (1.9, 1.9, .04))): b.box(-6 + e, 17 - a_, -5 - c_, 12 - 2 * e, 2 * a_, 2 * c_, PA, **P)
for s in (1, -1): x = 6 if s > 0 else -7; b.box(x, 15.2, -6.8, 1, 3.6, 3.6, lacquer(0x7A1424), **P); b.box(x + (1 if s > 0 else -1.1), 16.1, -5.9, 1.1, 1.8, 1.8, GOLD, **P)
b.box(-1.4, 14.3, -7.7, 2.8, 5.4, 5.4, with_(cloth(0x9A1A2C), lambda q: q.face == 'north' and q.art(['.XXX.', 'X.X.X', 'XXXXX', 'X.X.X', '.XXX.'], {'X': 0xE8B84A})), **P); t = m.bone('band', (0, 14.6, -7.6), 'b', rot=(6, 0, 4)); t.box(-1.2, 9.8, -7.8, 1, 5, .25, cloth(0x9A1A2C)).box(.3, 10.8, -7.7, 1, 4, .25, cloth(0x7E1424)); b.both(2.2, 12.8, 2.05, 1, 11.2, .35, cloth(0x7E1424)).both(2.2, 23.9, -2.6, 1, .35, 5, cloth(0x7E1424))

# =============================================================== Waffen
m = Model('w_sense'); b = m.bone('b'); b.box(-.5, -7, -.5, 1, 23, 1, with_(wood(0x2E2430), lambda q: q.put((q.y % 12 == 5), 0x8B5CF6))).box(-.75, -1.6, -.75, 1.5, 3.4, 1.5, leather(0x4A3A5A)).box(-.8, -7.8, -.8, 1.6, 1.1, 1.6, metal(0x5A6072)).box(-1, 14.6, -.9, 2, 2.6, 1.8, metal(0x5A6072)).box(-.45, 15.3, .85, .9, .9, .3, lamp(0xB06BFF)).box(.8, 15.2, -.4, 1.8, 1.4, .8, metal(0x767F94), rot=(0, 0, 14))
pt, an = np.array([-.9, 16.2, 0.]), 8
def scy(q): metal(0x8E98AC, .03, .14)(q); q.face in ('south', 'north') and (q.put(q.y >= q.h - 1, 0xC89AFF, 1), q.put(q.y == q.h - 2, 0xDDE4F0))
for i in range(8): L, w = 1.9, 3.4 - i * .38; an += 9.5; b.box(pt[0] - L - .15, pt[1] - w, -.22, L + .3, w, .44, scy, rot=(0, 0, an), pivot=tuple(pt)); pt = pt + rotm((0, 0, an)) @ np.array([-L, 0, 0])
m = Model('w_amethyst'); b = m.bone('b'); AM = blade(0x9A4CF0, 0xF0DCFF, .7, 'y'); b.box(-.6, -5.2, -.55, 1.2, 5.8, 1.1, leather(0x2E2240, 0x9A7AC8)).cbox(0, -6, 0, 1.6, 1.6, 1.6, AM, rot=(0, 0, 45)).box(-2.6, .4, -.7, 5.2, 1.2, 1.4, GOLD).both(2.3, .5, -.6, 2, 1, 1.2, GOLD, rot=(0, 0, 38), pivot=(2.4, .9, 0)).cbox(0, 1.1, .7, 1.2, 1.2, .5, gem(0xC86BFF), rot=(0, 0, 45)).box(-1.4, 1.6, -.4, 2.8, 8.8, .8, AM).box(-1.05, 10.4, -.36, 2.1, 3.4, .72, AM).box(-.65, 13.8, -.3, 1.3, 2, .6, AM).box(-.3, 15.8, -.24, .6, 1.2, .48, AM)
b.both(1, 2.2, -.3, 1, 4.2, .6, AM, rot=(0, 0, -20), pivot=(1.3, 2.4, 0)).both(1.1, 6, -.28, .8, 3, .56, AM, rot=(0, 0, -26), pivot=(1.3, 6.2, 0))
m = Model('w_inferno'); b = m.bone('b')
def ob(q):
    q.base(.12, .1, .2, 2, 2); q.paint(ramp(0x3A2E38, 8, .4, 1.5))
    if q.face in ('south', 'north') and q.w > 2:
        x = q.x if q.face == 'south' else q.w - 1 - q.x; Y = q.h - 1 - q.y; mid = (q.w - 1) / 2; off = np.array([0, 1, 1, 0, -1, -1, 0, 1, 0, -1])[(Y + q.seed) % 10] * min(1, q.w / 5); d = np.abs(x - mid - off); q.put(d < .6, 0xFF7A1E, 1); q.put((d < .6) & (Y % 4 == 1), 0xFFD060, 1)
        if q.w > 4: q.put((Y % 9 == 3) & (x < mid + off) & (x > 0), 0xC83A14, .8); q.put((Y % 9 == 7) & (x > mid + off) & (x < q.w - 1), 0xC83A14, .8)
b.box(-.6, -5.2, -.55, 1.2, 5.8, 1.1, leather(0x4A1A14, 0xC8622A)).box(-.95, -6.4, -.85, 1.9, 1.4, 1.7, metal(0x4A4048)).box(-.45, -6.1, .75, .9, .8, .3, lamp(0xFF7A1E)).box(-1.6, .4, -1, 3.2, 1.8, 2, metal(0x4A4048)).both(1.4, .6, -.6, 2.4, 1.1, 1.2, metal(0x4A4048), rot=(0, 0, -16), pivot=(1.5, 1.1, 0)).both(3.4, -.4, -.45, .9, 2, .9, horn(0x2A2228, 0x2A2228, 4), rot=(0, 0, -24)).box(-.6, .7, .9, 1.2, 1.2, .3, lamp(0xFFB03C)).box(-1.35, 2.2, -.38, 2.7, 4.6, .76, ob).box(-1.6, 6.8, -.36, 3.2, 3.6, .72, ob).box(-1.2, 10.4, -.33, 2.4, 3, .66, ob).box(-.7, 13.4, -.28, 1.4, 1.9, .56, ob).box(-.3, 15.3, -.22, .6, 1.1, .44, ob).both(1.4, 7.6, -.25, 1.3, 1.1, .5, ob, rot=(0, 0, 36))

# =============================================================== Totem
m = Model('t_diamant'); b = m.bone('dia', (0, 9, 0)); T8 = math.tan(math.pi / 8)
def facet(shape, tone, w0, w1):
    """Schliff-Fläche: Trapez oder Dreieck, in zwei Töne geteilt, mit heller Kante."""
    r_ = ramp(0x55D8EE, 10, .42, 1.6, .05)
    def f(q):
        if q.face not in ('south', 'north', 'up', 'down'): q.cut(np.ones_like(q.L)); return
        v = (q.y + .5) / q.h; dx = q.x + .5 - q.w / 2; hw = (w0 + (w1 - w0) * v) * q.w / 2
        if shape == 'table': dy = q.y + .5 - q.h / 2; k = np.maximum(np.maximum(np.abs(dx), np.abs(dy)), (np.abs(dx) + np.abs(dy)) * .7071) / (q.w / 2); q.L = .86 - .22 * (k < .62) * ((dx + dy) < 0) + .1 * (k > .9); q.paint(r_); q.g[:] = .5; q.cut(k > 1.02); return
        q.L = tone + np.where(dx < 0, .11, -.07) + .1 * (np.abs(dx) > hw - 1.2) + .22 * (np.abs(dx + (v - .5) * q.w * .5) < .7) * (shape == 'pav') + (.16 * (v > np.abs(dx) / (hw + .01) * .8 + .18) if shape == 'crown' else 0) + .13 * (v < .28 - np.abs(dx) / (q.w * 1.6)) * (shape == 'pav'); q.paint(r_); q.g[:] = .35 + .3 * (q.L > .8); q.cut(np.abs(dx) > hw)
    return f
R_, R0, YG, YT, YB = 5.2, 3.1, 11, 13.6, 3.2
for i in range(8):
    a = math.radians(i * 45); P_ = (R_ * math.sin(a), YG, R_ * math.cos(a)); hw = R_ * T8; h1, h2 = math.hypot(YT - YG, R_ - R0), math.hypot(YG - YB, R_); t = (.62, .5, .7, .44)[i % 4]
    b.box(P_[0] - hw, YG, P_[2] - .05, 2 * hw, h1, .05, facet('crown', t + .08, R0 / R_, 1), rot=(-math.degrees(math.atan2(R_ - R0, YT - YG)), i * 45, 0), pivot=P_, skip='north up down west east', dens=5); b.box(P_[0] - hw, YG - h2, P_[2] - .05, 2 * hw, h2, .05, facet('pav', t - .06, 1, 0), rot=(math.degrees(math.atan2(R_, YG - YB)), i * 45, 0), pivot=P_, skip='north up down west east', dens=5)
b.box(-R0, YT - .06, -R0, 2 * R0, .05, 2 * R0, facet('table', 0, 1, 1), skip='south north west east down', dens=5)
s_ = m.bone('sockel'); s_.box(-3.4, 0, -3.4, 6.8, .9, 6.8, cloth(0x2E3040, .08, weave=0)).box(-2.8, .9, -2.8, 5.6, .6, 5.6, GOLD); [s_.box(x - .3, 1.4, z_ - .3, .6, 2.6, .6, GOLD, rot=(-z_ * 9, 0, x * 9), pivot=(x, 1.4, z_)) for x in (-1.7, 1.7) for z_ in (-1.7, 1.7)]
m = Model('t_schaedel'); b = m.bone('kopf', (0, 6, 0)); 
def skf(q):
    BO(q)
    if q.face == 'south': q.art(['.KKKK....KKKK.', '.KKKKK..KKKKK.', '.KKGKK..KKGKK.', '.KKKK....KKKK.', '......KK......', '.....KKKK.....', '..............', '.K.K.K..K.K.K.', '.K.K.K..K.K.K.'], {'K': 0x14111A, 'G': 0x4CF2FF}, y0=4, glow='G')
b.box(-3.6, 4.6, -3.4, 7.2, 7.4, 7, skf).box(-3, 12, -2.8, 6, .8, 5.8, BO).box(-2.8, 3.4, -1, 5.6, 1.4, 4.4, with_(BO, lambda q: q.face == 'south' and q.put(q.x % 3 == 0, 0x2A2430))).both(3.2, 6.6, 1.6, .9, 1.6, 2, BO); k_ = m.bone('kerzen'); k_.box(-4.4, 0, -4.2, 8.8, 1.2, 8.8, cloth(0x4A4E5E, .1, weave=0)).box(-3.4, 1.2, -3.2, 6.8, 2.4, 6.4, cloth(0x3A3E4C, .1, weave=0))
for x, z_, h in ((-3.9, 3.6, 1.8), (3.8, 3.4, 2.6), (3.6, -3.6, 1.6)): k_.box(x - .5, 1.2, z_ - .5, 1, h, 1, cloth(0xEDE4D0, .05, weave=0)).box(x - .2, 1.2 + h, z_ - .2, .4, .9, .4, lamp(0x4CF2FF))
# ---- Falter für die Aura
def mini(c0, c1, pts, root):
    def f(q):
        if q.face not in ('north', 'south'): q.cut(np.ones_like(q.L)); return
        M = poly(q, pts); x = (q.w - 1 - q.x if q.face == 'north' else q.x) / q.w; R = np.hypot(x - root[0], q.y / q.h - root[1]); t = np.clip(R, 0, 1)[..., None]; q.c = rgb(c0) * (1 - t) + rgb(c1) * t; q.g[:] = .9; e = M & ~(np.roll(M, 1, 0) & np.roll(M, -1, 0) & np.roll(M, 1, 1) & np.roll(M, -1, 1)); th = np.degrees(np.arctan2(q.y / q.h - root[1], x - root[0] + 1e-6)); q.put((np.abs(((th + 720) % 30) - 15) < 2.4) & M & (R > .3), 0xF0FBFF, 1); q.put(e, 0x2A2A7A, .5); q.cut(~M)
    return f
m = Model('a_falter'); b = m.bone('b'); b.box(-.25, -1.6, -.25, .5, 3.2, .5, fur(0x1C1826))
UP = [(0, .9), (.1, .4), (.5, 0), (1, .1), (.95, .5), (.6, .78), (.3, .95)]; LO = [(0, .05), (.6, 0), (.95, .3), (.8, .8), (.45, 1), (.15, .6)]
for s, n in ((1, 'l'), (-1, 'r')): f = m.bone(n, (0, 0, 0), 'b'); mt = mini; U, V = mt(0x7AD8FF, 0x5A7CFF, UP, (0, .9)), mt(0xB08AFF, 0x6A5CFF, LO, (0, .05)); f.box(.2 if s > 0 else -3.6, -.2, 0, 3.4, 3, .06, U if s > 0 else flip(U), dens=5, skip='up down west east'); f.box(.2 if s > 0 else -2.8, -2.6, .05, 2.6, 2.6, .06, V if s > 0 else flip(V), dens=5, skip='up down west east')
# ---- Blitz für die Aura (zwei Formen, 32 hoch)
for name, sd in (('a_blitz0', 3), ('a_blitz1', 8)):
    m = Model(name); b = m.bone('b'); r_ = np.random.RandomState(sd); BL = lamp(0xDCEBFF); BD = lamp(0x9CC4FF)
    def path(p, n, ln, dr, w, dep):
        for i in range(n):
            an = (1 if (i + dep) % 2 else -1) * r_.uniform(16, 42) + dr; L = ln * r_.uniform(.7, 1.2); d = rotm((0, 0, an)) @ np.array([0, -L, 0.]); b.box(p[0] - w / 2, p[1] - L - w * .3, p[2] - w / 2, w, L + w * .6, w, BL if dep == 0 else BD, rot=(0, 0, an), pivot=tuple(p)); p = p + d
            if dep == 0 and i in (1, 3): path(p.copy(), 3, ln * .55, 38 if i == 1 else -38, w * .6, 1)
    path(np.array([0, 32., 0]), 8, 5.0, 0, .8, 0)
