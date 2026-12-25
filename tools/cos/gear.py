from lib import *
from hats import oct_, GOLD, SILVER, hornchain
# =============================================================== Gesicht
m = Model('bandana'); b = m.bone('h'); BC = cloth(0x20222C, .07)
def pais(q):
    BC(q)
    if q.face in ('south', 'east', 'west', 'north'):
        W, G_ = 0xE9E6F2, 0x8B5CF6
        for cx in range(3, q.w, 7):
            for cy, o in ((3, 0), (8, 3)): x = cx + o; q.put((np.abs(q.x - x) + np.abs(q.y - cy) == 2), W); q.put((q.x == x) & (q.y == cy), G_)
        q.put((q.y == 0), 0x343848)
b.box(-4.75, 23.6, -4.75, 9.5, 4.1, 9.5, pais); b.box(-3.2, 22.3, 3.9, 6.4, 1.6, .8, BC).box(-1.8, 21.3, 3.95, 3.6, 1.2, .7, BC); b.box(-1.1, 25.6, -5.5, 2.2, 1.7, 1, BC)
for s, n in ((1, 'l'), (-1, 'r')): t = m.bone(n, (.5 * s, 26, -5.2), 'h', rot=(16, 0, 18 * s)); t.box(.5 * s - .8, 20.6, -5.5, 1.6, 5.4, .35, pais)

m = Model('sonnenbrille'); b = m.bone('h'); FR = lacquer(0x17181E)
def lens(q):
    r = ramp(0x2B3350, 8, .4, 1.5, .08); q.L[:] = .75 - .6 * q.y / max(1, q.h - 1); q.L += .35 * (((q.x + q.y) % 9) < 2) * (q.y < q.h * .7); q.paint(r)
b.both(.5, 26.7, 4.6, 3.5, 2.4, .35, lens).both(.3, 29, 4.55, 3.9, .6, .55, FR).both(.3, 26.4, 4.55, 3.9, .45, .5, FR).both(3.9, 26.5, 4.55, .45, 2.8, .5, FR).both(.25, 26.5, 4.55, .4, 2.7, .5, FR).box(-.4, 28.2, 4.6, .8, .5, .5, FR).both(4.35, 28.6, -1.5, .45, .7, 6.4, FR).both(4.38, 28.4, 3.4, .5, 1, .9, GOLD).both(4.35, 27.2, -2, .45, 1.6, .8, FR)

m = Model('kitsune'); b = m.bone('h'); PW = lacquer(0xF3EDE2)
def foxface(q):
    PW(q)
    if q.face == 'south':
        q.art(['..........R........', '...R......R......R.', '..RR.....RRR.....RR', '..R.......R.......R', '...................', '..KKK.........KKK..', '...KKKK.....KKKK...', '.....KK.....KK.....', '..RR...........RR..', '...RRR.......RRR...', '.....R.......R.....'], {'R': 0xC4202E, 'K': 0x1A1418}, y0=1)
b.box(-4.8, 26, 4.5, 9.6, 6.2, .8, foxface).box(-3.6, 24.4, 4.6, 7.2, 1.8, .9, PW).box(-1.7, 24.9, 5.2, 3.4, 2.4, 1.6, PW).box(-1.1, 25.2, 6.7, 2.2, 1.5, 1.2, PW).box(-.6, 26.2, 7.5, 1.2, .7, .6, lacquer(0x1C1418)).box(-1.2, 24.6, 5.4, 2.4, .4, 2.2, lacquer(0xC4202E))
b.both(2.1, 32, 4.4, 2.6, 1.6, .8, PW, rot=(0, 0, -10), pivot=(3.4, 32, 4.8)).both(2.6, 33.4, 4.4, 1.8, 1.3, .8, PW, rot=(0, 0, -10), pivot=(3.4, 32, 4.8)).both(3, 34.5, 4.4, 1, 1, .8, lacquer(0xC4202E), rot=(0, 0, -10), pivot=(3.4, 32, 4.8)).both(2.8, 32.2, 5.1, 1.2, 2, .2, lacquer(0xC4202E), rot=(0, 0, -10), pivot=(3.4, 32, 4.8))
RP = cloth(0xB81C2C); b.both(4.6, 28.8, -4.6, .3, .7, 9.6, RP).box(-4.9, 28.8, -4.9, 9.8, .7, .3, RP)
for s, n in ((1, 'l'), (-1, 'r')): t = m.bone(n, (4.8 * s, 28.6, 3.4), 'h', rot=(0, 0, 5 * s)); t.box(4.9 * s - .2, 23.4, 3.2, .4, 5.4, .4, RP).box(4.9 * s - .45, 22, 2.95, .9, 1.5, .9, GOLD)

m = Model('oni'); b = m.bone('h'); RL = lacquer(0xB01222); DK = lacquer(0x2A0C14)
def oni(q):
    RL(q)
    if q.face == 'south': q.art(['KK...............KK', '.KKKK..KKKKK..KKKK.', '...KKKK.....KKKK...', '..EEE.........EEE..', '..EEEEE.....EEEEE..', '....EEE.KKK.EEE....', '.......KK.KK.......'], {'K': 0x5A0814, 'E': 0xFFD23C}, y0=1, glow='E')
b.box(-4.8, 26.4, 4.5, 9.6, 5.4, .8, oni).box(-1.5, 26.4, 5.2, 3, 2.2, 1.3, RL).box(-4.3, 23.6, 4.5, 8.6, 3, 1, RL).box(-3.4, 24.2, 5.35, 6.8, 1.9, .4, DK)
for x in (-2.6, -1.3, 0, 1.3, 2.6): b.box(x - .5, 25.2, 5.6, 1, .8, .3, bone()); b.box(x - .45, 24.2, 5.6, .9, .6, .3, bone())
b.both(2.5, 24.4, 5.6, 1, 2.8, .9, GOLD, rot=(0, 0, 8)).both(1.4, 30.5, 5.1, 3.4, 1, .7, DK, rot=(0, 0, 16), pivot=(1.6, 31, 5)).both(4.6, 26.6, 1.2, .5, 3, 3.8, RL)
hornchain(b, (2.6, 31.2, 4.6), [(1.6, 1.5, -18, 20), (1.6, 1.15, 10, -8), (1.4, .7, 14, -14)], horn(0xE9D8A8, 0xE9D8A8), horn(0x8A5A2A, 0x8A5A2A)); b.both(4.55, 27.6, -4.6, .3, .8, 6, cloth(0x2A2A34)).box(-4.8, 27.6, -4.85, 9.6, .8, .3, cloth(0x2A2A34))

m = Model('visier'); b = m.bone('h'); PL, WH = lacquer(0x232838), lacquer(0xDDE2EC)
def scr(q):
    r = ramp(0x0E2A3C, 6, .6, 1.4); q.base(.03, .1, 0); q.paint(r); q.g[:] = .5
    if q.face == 'south': q.put((q.y == q.h // 2) & (q.x % 3 != 2), 0x3CF0FF, 1); q.put((q.y == q.h // 2 - 1) & (np.abs(q.x - q.w / 2 + .5) < 3), 0xC8FFFF, 1); q.put((q.y == 0) | (q.y == q.h - 1), 0x1D7C96, .9)
b.box(-4.9, 26.5, 4.1, 9.8, 3.2, 1.3, scr).box(-5, 29.6, 3.9, 10, .7, 1.8, PL).box(-5, 25.9, 3.9, 10, .7, 1.7, PL).both(4.7, 26, -1.2, .8, 4, 5.4, PL).both(5.4, 26.8, -.6, .5, 2.4, 3, WH).both(5.85, 27.6, 0, .15, .8, 1.8, lamp(0x3CF0FF)).both(4.6, 27.2, -4.7, .4, 1.4, 4, PL).box(-4.8, 27.2, -4.9, 9.6, 1.4, .4, PL).box(5.4, 29, -.8, .5, 3.6, .5, PL).box(5.35, 32.5, -.85, .6, .7, .6, lamp(0xFF4A6A))

# =============================================================== Rücken
def grip(b, x, y, z, L, c1, c2, w=1.1):
    def f(q): cloth(c1)(q); q.face in ('north', 'south', 'east', 'west') and q.put(((q.x + q.y) % 4 == 0) | ((q.x - q.y) % 4 == 0), c2)
    b.box(x - w / 2, y, z - w / 2, w, L, w, f)
def saya(c, trim):
    def f(q): lacquer(c)(q); q.face in ('north', 'south') and q.put((q.y % 14 == 5) & (q.x > 0), trim)
    return f
def katana_back(b, x, y, z, rot, c, wrap):
    P = dict(rot=rot, pivot=(x, y, z)); b.box(x - .65, y - 9, z - .45, 1.3, 15, .9, saya(c, 0xD9A43C), **P).box(x - .8, y - 9.8, z - .55, 1.6, 1, 1.1, GOLD, **P).box(x - 1.3, y + 6, z - 1, 2.6, .5, 2, GOLD, **P); b.box(x - .55, y + 6.5, z - .45, 1.1, 4.8, .9, with_(cloth(0xEDE6D6), lambda q: q.put(((q.x + q.y) % 4 < 2), wrap)), **P).box(x - .65, y + 11.2, z - .55, 1.3, .7, 1.1, GOLD, **P); b.box(x - .85, y + 3.2, z - .65, 1.7, .9, 1.3, cloth(0xB81C2C), **P)
m = Model('katana'); b = m.bone('b'); katana_back(b, .4, 16.5, -3, (0, 0, 52), 0x1C1D26, 0x7A1424); t = m.bone('band', (-3.4, 19.2, -3.4), 'b', rot=(8, 0, -6)); t.box(-3.9, 14.6, -3.7, 1, 4.6, .3, cloth(0xB81C2C)).box(-3.1, 15.4, -3.6, .9, 3.8, .3, cloth(0xA0182A))
m = Model('klingen'); b = m.bone('b'); katana_back(b, 0, 16, -2.9, (0, 0, 38), 0x2A2D3C, 0x2C4A8A); katana_back(b, 0, 16, -3.9, (0, 0, -38), 0x2A2D3C, 0x2C4A8A); b.cbox(0, 17, -4.6, 2.2, 2.2, .5, GOLD).cbox(0, 17, -4.9, 1.1, 1.1, .3, lamp(0x3C9CFF))
m = Model('rucksack'); b = m.bone('b'); LB, LD, ST = leather(0x9A6238, 0xE0B880), leather(0x6E4226, 0xD0A46A), leather(0x4A2C1A)
b.box(-3.9, 13, -6, 7.8, 8.2, 3.9, LB).box(-4.15, 18.8, -6.35, 8.3, 3.2, 4.4, LD).box(-3, 13.4, -7.4, 6, 4, 1.6, LD).box(-3.15, 16.4, -7.6, 6.3, 1.4, 1.9, LB).box(-.6, 15.6, -7.85, 1.2, 1.3, .4, GOLD).both(1.9, 17.6, -6.6, 1, 3, .4, ST).both(1.8, 17.2, -6.75, 1.2, 1, .5, GOLD).both(3.8, 13.4, -5.6, 1.5, 4.6, 3, LD).both(2.2, 12.8, 2.05, 1.3, 11.2, .4, ST).both(2.2, 23.9, -2.4, 1.3, .4, 4.8, ST)
def roll(q):
    cloth(0x5A7A5A, .1)(q)
    if q.face in ('east', 'west'): c = np.maximum(np.abs(q.x - (q.w - 1) / 2), np.abs(q.y - (q.h - 1) / 2)); q.put((c.astype(int) % 2) == 1, 0x3A543C)
b.box(-4.8, 22, -5.6, 9.6, 2.6, 2.6, roll).both(2, 21.9, -5.7, .9, 2.8, 2.8, ST); l = m.bone('laterne', (4.9, 17.6, -5.4), 'b'); l.box(4.7, 17, -5.6, .4, .8, .4, GOLD).box(4, 16.5, -6.3, 1.8, .5, 1.8, GOLD).box(4.2, 14.7, -6.1, 1.4, 1.8, 1.4, lamp(0xFFC24A)).box(4, 14.2, -6.3, 1.8, .5, 1.8, GOLD)
m = Model('jetpack'); b = m.bone('b'); WP, OG = lacquer(0xE4E7EE), lacquer(0xE8702A); GM = metal(0x59606E)
b.box(-1.6, 13.4, -4.4, 3.2, 8.4, 2.2, lacquer(0x2B303C)).box(-1, 15, -4.7, 2, 4.6, .4, GM).box(-.5, 15.6, -4.85, 1, 3.4, .2, lamp(0x3CD8FF))
for s in (1, -1): oct_(b, 3.3 * s, 13, -4.7, 1.9, 7.4, with_(WP, lambda q: q.h > 10 and q.put((q.y >= 4) & (q.y < 7), 0xE8702A))); oct_(b, 3.3 * s, 20.4, -4.7, 1.45, 1.2, OG); oct_(b, 3.3 * s, 21.6, -4.7, .85, .9, OG); oct_(b, 3.3 * s, 12, -4.7, 1.3, 1, GM); oct_(b, 3.3 * s, 10.6, -4.7, 1.7, 1.5, GM); oct_(b, 3.3 * s, 10.5, -4.7, 1.1, .2, lamp(0xFFB03C))
b.both(5, 13.4, -5.3, 2, 3.4, .5, OG, rot=(0, 0, -14)).both(2.2, 12.8, 2.05, 1.2, 11.2, .4, lacquer(0x2B303C)).both(2.2, 23.9, -2.4, 1.2, .4, 4.8, lacquer(0x2B303C))

# =============================================================== Waffen (Griff im Nullpunkt, Klinge nach oben)
def steel(c=0xC9D2DE, edge=0xFFFFFF, side=1):
    r = ramp(c, 9, .45, 1.25, .05)
    def f(q):
        q.base(.03, .04, 0, 4, 9); k = q.x / max(1, q.w - 1)
        if q.face in ('south', 'north'): k = k if q.face == 'south' else 1 - k; q.L += np.where(k * side > .6 * side, .22, -.06)
        q.paint(r)
        if q.face in ('south', 'north') and q.w > 2: q.put(k == (1 if side > 0 else 0), edge)
    return f
m = Model('w_katana'); b = m.bone('b'); b.box(-.6, -5, -.45, 1.2, 6, .9, with_(cloth(0xEDE6D6), lambda q: q.put(((q.x + q.y) % 4 < 2), 0x7A1424))).box(-.7, -5.8, -.55, 1.4, .9, 1.1, GOLD); oct_(b, 0, 1, 0, 1.6, .5, metal(0x3A3640)); b.box(-.55, 1.5, -.4, 1.1, .8, .8, GOLD)
px, a = 0, 0
for i in range(9): p = np.array([0, 2.2, 0.]); 
pt = np.array([0., 2.2, 0.]); an = 0
for i in range(9):
    an += 1.7; w = 1.15; b.box(pt[0] - w / 2, pt[1] - .05, -.18, w, 1.75, .36, steel(side=-1) if i < 8 else with_(steel(side=-1), lambda q: q.cut(((q.x if q.face == 'south' else q.w - 1 - q.x) < q.w - 1 - q.y) if q.face in ('south', 'north') else q.y < 0)), rot=(0, 0, an), pivot=tuple(pt)); pt = pt + rotm((0, 0, an)) @ np.array([0, 1.62, 0])
m = Model('w_energie'); b = m.bone('b'); BM = metal(0xA9B2C2); b.box(-.7, -5, -.7, 1.4, 6.6, 1.4, BM).box(-.85, -4.4, -.85, 1.7, .6, 1.7, lacquer(0x22252E)).box(-.85, -3.2, -.85, 1.7, .6, 1.7, lacquer(0x22252E)).box(-.85, -2, -.85, 1.7, .6, 1.7, lacquer(0x22252E)).box(-1.05, 1.2, -1.05, 2.1, 1.2, 2.1, lacquer(0x22252E)).both(.8, 1, -.4, .8, 2.4, .8, BM, rot=(0, 0, -10)).box(-.35, -.4, .65, .7, .7, .3, lamp(0xFF4A5A))
EN = lambda q: (q.base(.02, 0, 0, 9, 9), q.paint(ramp(0x8CE8FF, 6, .92, 1.1, .02)), q.g.__setitem__(slice(None), 1), q.w > 1 and q.face in ('south', 'north') and q.h > 4 and q.put(q.x == (q.w - 1) // 2, 0xE9FCFF, 1))
b.box(-.5, 2.4, -.5, 1, 14.5, 1, EN).box(-.32, 16.9, -.32, .64, .9, .64, EN)
m = Model('w_runen'); b = m.bone('b'); DS = metal(0x5A6276, .03, .2)
def rune(q):
    metal(0x767F94, .03, .16)(q)
    if q.face in ('south', 'north'):
        q.put((q.x == 0) | (q.x == q.w - 1), 0xD5DCEA); mid = q.w // 2
        for y0 in range(2, q.h - 4, 6): q.art(['.X.', 'XX.', '.XX', '.X.'], {'X': 0xB06BFF}, x0=mid - 1, y0=y0, glow='X')
b.box(-.6, -5, -.55, 1.2, 5.4, 1.1, leather(0x3A2A3A)).box(-1, -6.2, -.8, 2, 1.4, 1.6, DS).box(-.5, -5.9, .7, 1, .9, .3, lamp(0xB06BFF)).box(-3, .4, -.7, 6, 1.3, 1.4, DS).both(2.6, .7, -.6, 1.2, 2, 1.2, DS, rot=(0, 0, -24)).box(-.7, .4, .6, 1.4, 1.4, .4, lamp(0xB06BFF)).box(-1.25, 1.7, -.35, 2.5, 11, .7, rune).box(-.9, 12.7, -.32, 1.8, 1.8, .64, rune).box(-.5, 14.5, -.28, 1, 1.5, .56, metal(0xAEB7C8))
m = Model('w_drache'); b = m.bone('b'); DG = leather(0x274A36); BN = bone(); b.box(-.6, -5, -.55, 1.2, 5.6, 1.1, leather(0x5A3420, 0xC49A60)).box(-.9, -6.2, -.8, 1.8, 1.5, 1.6, DG).both(.5, -6.8, -.3, .6, 1.4, .6, BN, rot=(0, 0, 30))
b.box(-1.5, .4, -1, 3, 2.4, 2, DG).both(1.3, .9, -.6, 2.2, 1.1, 1.2, DG, rot=(0, 0, 18)).both(3, 1.6, -.4, .8, 2, .8, BN, rot=(0, 0, -16)).both(.5, 1.6, .8, .7, .6, .4, lamp(0xFFB02E))
for i, (w, y, h) in enumerate(((2.6, 2.6, 3.4), (2.9, 5.8, 3.2), (2.5, 8.8, 3), (1.9, 11.6, 2.4), (1.1, 13.8, 1.8))): b.box(-w / 2, y, -.32, w, h, .64, with_(steel(0x3FB98C, 0xD8FFE8), lambda q: q.face in ('south', 'north') and q.w > 3 and q.put((q.x == q.w // 2) & (q.y % 3 != 2), 0xFFC84A, 1)))
b.both(1.1, 5, -.25, 1.2, 1.3, .5, BN, rot=(0, 0, 40)).both(1.0, 8.4, -.25, 1.1, 1.2, .5, BN, rot=(0, 0, 40))
m = Model('w_frost'); b = m.bone('b'); IC = blade(0x5AB8F0, 0xF0FCFF, .7, 'y'); SI = metal(0xC8D8EA); b.box(-.55, -5, -.5, 1.1, 5.4, 1, leather(0x2A4468)).cbox(0, -5.8, 0, 1.5, 1.5, 1.5, blade(0x8AD8FF, 0xFFFFFF, .7, 'y'), rot=(0, 0, 45)).box(-2.2, .4, -.6, 4.4, 1.1, 1.2, SI).both(1.8, .8, -.45, 2.4, .9, .9, SI, rot=(0, 0, 32), pivot=(2, 1, 0)).box(-1.15, 1.5, -.35, 2.3, 10.6, .7, IC).box(-.8, 12.1, -.3, 1.6, 2.2, .6, IC).box(-.4, 14.3, -.25, .8, 1.6, .5, IC).both(.8, 3, -.28, .9, 3.6, .56, IC, rot=(0, 0, -26), pivot=(1, 3, 0)).both(.8, 7.4, -.26, .8, 3, .52, IC, rot=(0, 0, -24), pivot=(1, 7.4, 0))

# =============================================================== Totem (16 hoch)
m = Model('t_podest'); b = m.bone('b'); SN = with_(cloth(0x4A4E5E, .1, weave=0), lambda q: q.face in ('south', 'north', 'east', 'west') and q.put(q.y == 0, 0x8890A6))
b.box(-4, 0, -4, 8, 1.1, 8, SN).box(-3.4, 1.1, -3.4, 6.8, .7, 6.8, with_(GOLD, lambda q: None)).box(-1.6, .25, 3.95, 3.2, .7, .2, GOLD)
m = Model('t_herz'); b = m.bone('herz', (0, 8, 0)); HC = with_(lacquer(0xD61A3C), lambda q: q.g.__setitem__(slice(None), .4))
for x, y, w, h, d in ((-4.6, 8, 4, 3.4, 3), (.6, 8, 4, 3.4, 3), (-5, 6.6, 10, 3.2, 3.2), (-3.9, 5, 7.8, 1.8, 3), (-2.7, 3.6, 5.4, 1.6, 2.8), (-1.5, 2.4, 3, 1.4, 2.4), (-.8, 8.4, 1.6, 1.4, 2.8)): b.box(x, y, -d / 2, w, h, d, HC)
b.box(-3.6, 9.2, 1.45, 1.3, 1.1, .2, lamp(0xFFC8D4)); r_ = m.bone('ring', (0, 8, 0), rot=(18, 0, 12))
for i in range(18): r_.box(-1.25, 7.7, 6.4, 2.5, .6, .5, GOLD, rot=(0, i * 20, 0), pivot=(0, 8, 0))
m = Model('t_ei'); b = m.bone('ei', (0, 1.4, 0))
def egg(q):
    r = ramp(0x2A1E48, 9, .5, 1.5); q.base(.1, .16, .02, 3, 3); q.L += .16 * ((q.y % 4 == 0) | ((q.x + (q.y // 4 % 2) * 2) % 4 == 0)) - .1; q.paint(r); n = noise(q.w, q.h, q.seed + 9, 5, 5); q.put(np.abs(n - .5) < .045, 0xC86BFF, 1)
for r0, y, h in ((2.6, 1.4, 1.2), (3.8, 2.4, 1.8), (4.4, 4, 4), (4, 7.8, 2.6), (3.2, 10.2, 2), (2.1, 12, 1.5), (1.1, 13.3, .8)): oct_(b, 0, y, 0, r0, h, egg)
n_ = m.bone('nest'); 
for i in range(10): n_.box(-2.6, 0, 3, 5.2, 1.6 + i % 3 * .4, 1.2, wood(0x6A4A30), rot=(8, i * 36, (i % 3 - 1) * 9), pivot=(0, .8, 0))

# =============================================================== Spinnenbeine (rechte Seite, die linke ist gespiegelt)
def chitin(c, band=None, hair=.10):
    """Panzer mit feinen Härchen, heller Kante oben und dunklen Ringen."""
    r = ramp(c, 9, .38, 1.55, .06)
    def f(q):
        q.base(.07, .20, .16, 1.6, 4); q.L += hair * (noise(q.w, q.h, q.seed + 3, 1, 3) - .5); l = q.x if q.w >= q.h else q.y
        if q.face in ('south', 'north', 'up') and min(q.w, q.h) > 2: q.L += .13 * (q.y == 1)
        q.paint(r)
        if band is not None and max(q.w, q.h) > 8: n = max(q.w, q.h); q.put((l == 2) | (l == n - 3), band)
    return f
CH, CJ, CL_ = chitin(0x3A3048, 0x1A1522), chitin(0x241D30), with_(chitin(0x7A1428), lambda q: q.g.__setitem__(slice(None), .35))
RG = lamp(0xFF2A48)
m = Model('spinne')
for k, (y, up, fwd, L1, L2) in enumerate(((21.6, 58, 14, 8.6, 9.6), (19.6, 30, 24, 8.2, 9.2), (17.6, 2, 24, 7.6, 8.4), (15.6, -24, 14, 6.8, 7.4))):
    a = m.bone(f'a{k}', (1.9, y, -3.4), rot=(0, fwd, up)); x = 1.9
    a.cbox(x, y, -3.4, 2, 2, 1.9, CJ); a.box(x + .6, y - .85, -4.2, L1 * .62, 1.7, 1.6, CH).box(x + .6 + L1 * .6, y - .7, -4.1, L1 * .4, 1.4, 1.4, CH)
    for i in range(3): a.box(x + 1.6 + i * 1.9, y + .7, -3.55, .35, 1.1 - i * .15, .3, CJ, rot=(0, 0, -34))
    a.box(x + 1.4, y - .3, -4.36, L1 * .34, .5, .2, RG)
    X = x + .6 + L1; b = m.bone(f'b{k}', (X, y, -3.4), f'a{k}', rot=(0, 0, -78 + k * 6))
    b.cbox(X, y, -3.4, 1.9, 1.9, 1.8, CJ).cbox(X, y, -4.4, .8, .8, .3, RG); b.box(X + .5, y - .65, -4.05, L2 * .6, 1.3, 1.3, CH).box(X + .5 + L2 * .58, y - .5, -3.9, L2 * .42, 1, 1, CH)
    for i in range(2): b.box(X + 1.6 + i * 2, y + .5, -3.55, .3, .9, .3, CJ, rot=(0, 0, -34))
    Z = X + .5 + L2; c = m.bone(f'c{k}', (Z, y, -3.4), f'b{k}', rot=(0, 0, -30)); c.cbox(Z, y, -3.4, 1.2, 1.2, 1.2, CJ).box(Z + .3, y - .4, -3.8, 1.8, .8, .8, CL_).box(Z + 2, y - .25, -3.65, 1.5, .5, .5, CL_)
m = Model('spinne_kern'); b = m.bone('b')
def hour(q):
    chitin(0x2E2640)(q)
    if q.face == 'north': q.art(['RRRRR', '.RRR.', '..R..', '.RRR.', 'RRRRR'], {'R': 0xFF2A48}, glow='R')
b.box(-2.4, 14.2, -4.3, 4.8, 8.8, 2.2, chitin(0x3A3048)).box(-1.9, 15.6, -5.2, 3.8, 6, 1.1, hour).box(-1.5, 22.8, -4.1, 3, 1, 1.8, CJ).box(-1.3, 13, -4.1, 2.6, 1.4, 1.8, CJ).both(1.7, 16.6, -4.9, .9, .9, .9, CJ).both(1.7, 19.4, -4.9, .9, .9, .9, CJ)
b.both(2, 12.8, 2.05, 1, 11.2, .35, leather(0x1C1824)).both(2, 23.9, -2.4, 1, .35, 4.8, leather(0x1C1824))
