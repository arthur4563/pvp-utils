from lib import *
from hats import oct_, GOLD
from pets import eye
# ---- Axolotl
m = Model('p_axolotl'); P, PL, GI = leather(0xF6A6C4, rough=.06), leather(0xFFD6E2, rough=.04), fur(0xE0507E, rough=.14); b = m.bone('koerper', (0, 5, 0)); b.box(-1.8, 3.6, -3.6, 3.6, 3, 6.4, P).box(-1.4, 3.4, -3.2, 2.8, .4, 5.8, PL).box(-.25, 6.5, -3.6, .5, .9, 5.6, GI)
h = m.bone('kopf', (0, 5.2, 2.8), 'koerper'); h.box(-2.9, 3.6, 2.6, 5.8, 4, 4, P).box(-2.4, 3.4, 2.8, 4.8, .4, 3.6, PL).box(-1.1, 4.3, 6.55, 2.2, .35, .15, lacquer(0x7A2A44)).both(1.7, 4.4, 6.5, .9, .5, .15, lamp(0xFF9AB8)); eye(h, 1.5, 5.2, 6.55, .9, 1, 0x2A1A2A)
for s, n in ((1, 'l'), (-1, 'r')):
    for k, (y, an) in enumerate(((7, 40), (5.8, 8), (4.6, -22))): g = m.bone(f'kieme_{n}{k}', (2.8 * s, y, 3.4), 'kopf', rot=(0, 22 * s, an * s)); g.box(2.8 * s if s > 0 else -5.6, y - .3, 3.2, 2.8, .6, .5, GI); [g.box((3.2 + i * .8) * s - .15, y - .8, 3.3, .3, 1.6, .3, GI) for i in range(3)]
t0 = 'koerper'
for i, (w, hh) in enumerate(((2.2, 2.4), (1.6, 2.8), (1, 2.4))): t = m.bone(f'schwanz{i}', (0, 5, -3.4 - i * 2.1), t0); t.box(-w / 2, 5 - .9 + i * .1, -5.7 - i * 2.1, w, 1.8 - i * .3, 2.4, P).box(-.2, 5 - hh / 2 - .2, -5.7 - i * 2.1, .4, hh + .6, 2.3, GI); t0 = f'schwanz{i}'
for x, z, n in ((1, 1.6, 'vl'), (-1, 1.6, 'vr'), (1, -2, 'hl'), (-1, -2, 'hr')): g = m.bone('bein_' + n, (1.7 * x, 4.2, z), 'koerper', rot=(0, 0, 30 * x)); g.box(1.7 * x - .45, 2.4, z - .45, .9, 2, .9, P).box(1.7 * x - .7, 2, z - .3, 1.4, .5, 1.2, P)
# ---- Pinguin
m = Model('p_pinguin'); BK, WB, OR = fur(0x232A3A, rough=.1), fur(0xF6F4EE, rough=.06), horn(0xF0A030, 0xF0A030, 9); b = m.bone('koerper', (0, 1, 0)); b.box(-2.5, .8, -2.1, 5, 6, 4.2, BK).box(-2, 1, 1.9, 4, 5.4, .5, WB).box(-2, .5, -1.7, 4, .4, 3.6, BK).box(-1, 1, -3, 2, .9, 1.2, BK); h = m.bone('kopf', (0, 6.8, 0), 'koerper'); h.box(-2.2, 6.8, -2, 4.4, 4, 4, BK).both(.2, 7.2, 1.8, 1.7, 2.4, .4, WB).box(-1.6, 6.9, 1.8, 3.2, .8, .4, WB).box(-.6, 7.3, 2.1, 1.2, .7, 1.4, OR); eye(h, .6, 8.2, 2.1, .8, .9, 0x1A1420)
SC = cloth(0xC02438, .07); h.box(-2.35, 6.4, -2.15, 4.7, 1.1, 4.5, with_(SC, lambda q: q.face not in ('up', 'down') and q.put(q.x % 6 == 2, 0xF0E6DA))); sc = m.bone('schal', (1.3, 6.6, 2.3), 'koerper', rot=(-6, 0, 6)); sc.box(.8, 3.2, 2.35, 1.2, 3.6, .35, with_(SC, lambda q: q.put(q.y == q.h - 1, 0xF0E6DA)))
for s, n in ((1, 'l'), (-1, 'r')): f = m.bone('fluegel_' + n, (2.5 * s, 6.2, 0), 'koerper', rot=(0, 0, 10 * s)); f.box(2.5 * s if s > 0 else -3.1, 2.2, -1.2, .6, 4.2, 2.4, BK); g = m.bone('bein_' + n, (1.2 * s, 1, 0)); g.box(1.2 * s - .8, 0, -.6, 1.6, .7, 2.6, OR)
# ---- Phönixküken
m = Model('p_phoenix'); O1, O2, Y1 = fur(0xF07A1E, rough=.14), fur(0xD8401A, rough=.14), fur(0xFFD25A, rough=.1); gl = lambda mt, v: with_(mt, lambda q: q.g.__setitem__(slice(None), v)); b = m.bone('koerper', (0, 4, 0)); b.box(-2, 1.6, -2, 4, 4, 4.2, gl(O1, .3)).box(-1.6, 1.4, 1.9, 3.2, 3.4, .5, gl(Y1, .4)); h = m.bone('kopf', (0, 5.6, .8), 'koerper'); h.box(-1.8, 5.4, -.8, 3.6, 3.2, 3.4, gl(O1, .3)).box(-.45, 6.2, 2.5, .9, .8, 1, horn(0x4A3420, 0x4A3420)).both(1, 5.8, 2.5, .7, .5, .12, lamp(0xFF9A5A)); eye(h, .75, 6.8, 2.5, .8, .9, 0x2A1420)
for i, (x, hh, an) in enumerate(((0, 2.6, 0), (.8, 2, -20), (-.8, 2, 20))): c = m.bone(f'kamm{i}', (x, 8.4, .4), 'kopf', rot=(-20, 0, an)); c.box(x - .4, 8.3, 0, .8, hh, .8, with_(Y1 if i else O2, lambda q: q.g.__setitem__(slice(None), .9)))
FF = feather(0xF0641E, 0xFFE27A, glow=.9)
for s, n in ((1, 'l'), (-1, 'r')): f = m.bone('fluegel_' + n, (2 * s, 5, .4), 'koerper', rot=(0, 0, 14 * s)); [f.box(2 * s if s > 0 else -2.4, 1.6 + i * .4, -1.4 + i * .9, .4, 3.4 - i * .4, 1.1, on('west east', lambda q: (setattr(q, 'face', 'south'), FF(q)), gl(O2, .4))) for i in range(3)]
for i, an in enumerate((-22, 0, 22)): t = m.bone(f'schweif{i}', (0, 2.4, -1.8), 'koerper', rot=(38, 0, an)); t.box(-.7, -3.4 - (i == 1) * 1.2, -2, 1.4, 6 + (i == 1) * 1.2, .3, FF)
b.both(.5, 0, 0, .5, 1.7, .5, horn(0x4A3420, 0x4A3420)).both(.3, 0, 0, .9, .35, 1.2, horn(0x4A3420, 0x4A3420))
