from lib import *
from hats import oct_, GOLD
from wings import skinmat, flip
def eye(b, x, y, z, w, h, iris, glow=0):
    def f(q): q.c[:] = rgb(iris); q.g[:] = glow; q.face == 'south' and (q.put((q.x == q.w // 2) & (q.y > 0), 0x120E18), q.put((q.x == 0) & (q.y == 0), 0xFFFFFF, .6))
    b.both(x, y, z, w, h, .25, f)
# ---- Drache
m = Model('p_drache'); S1 = leather(0x5A34B8, rough=.12); BL = with_(leather(0xE0B85A, rough=.05), lambda q: q.put(q.y % 3 == 2, 0xB4863A)); HN = horn(0xEADDBE, 0xEADDBE, 9)
b = m.bone('koerper', (0, 6, 0)); b.box(-2, 4.2, -3.6, 4, 3.8, 6.6, S1).box(-1.5, 4, -3.2, 3, .5, 6, BL)
for i in range(4): b.box(-.3, 7.9, 1.8 - i * 1.5, .6, 1 - i * .12, .9, HN, rot=(-20, 0, 0))
n = m.bone('hals', (0, 7.2, 2.6), 'koerper', rot=(-30, 0, 0)); n.box(-1.2, 6.4, 2, 2.4, 2.4, 3, S1); h = m.bone('kopf', (0, 8, 4.6), 'hals', rot=(30, 0, 0)); h.box(-1.8, 7, 4, 3.6, 3, 3.4, S1).box(-1.3, 7, 7.3, 2.6, 1.6, 2, S1).box(-1.1, 6.5, 5, 2.2, .6, 4, BL).both(.6, 8.2, 8.9, .4, .4, .5, HN).both(1, 9.6, 3, .8, .8, 2.4, HN, rot=(24, 0, 0)).both(1.6, 8, 3.4, .6, 1.6, 1.4, leather(0x8E5CE8), rot=(0, 30, 0)); eye(h, .95, 8.3, 7.25, .9, 1, 0xFFC83C, .7)
for s, nm in ((1, 'l'), (-1, 'r')):
    f = m.bone('fluegel_' + nm, (1.6 * s, 7.6, .6), 'koerper', rot=(0, 0, 18 * s)); f.box(1.6 if s > 0 else -7.2, 7.3, .2, 5.6, .8, .8, S1); X = 7 * s
    for i, (an, L) in enumerate(((62, 6.4), (20, 6), (-22, 5.2))):
        f.box(X - .25, 7.6 - L, .35, .5, L, .5, S1, rot=(0, 0, an * s), pivot=(X, 7.6, .6))
        if i < 3: mt = skinmat(0xB08AF0, 0x7A4AD8, 42, L, (6, 5.2, 5)[i]); wd = 4.6; f.box(X - wd if s > 0 else X, 7.6 - 6.4, .58, wd, 6.4, .06, flip(mt) if s > 0 else mt, rot=(0, 0, an * s), pivot=(X, 7.6, .6), skip='up down west east')
t0 = 'koerper'
for i, w in enumerate((2, 1.6, 1.2, .8)): t = m.bone(f'schwanz{i}', (0, 6.4, -3.4 - i * 2.3), t0, rot=(-12 if i == 0 else 8, 0, 0)); t.box(-w / 2, 6.4 - w / 2, -5.9 - i * 2.3, w, w, 2.6, S1); t0 = f'schwanz{i}'
t.box(-1, 6.2, -13.4, 2, .4, 1.6, leather(0x8E5CE8), rot=(0, 45, 0))
for x, z, nm in ((1, 2, 'vl'), (-1, 2, 'vr'), (1, -2.2, 'hl'), (-1, -2.2, 'hr')): g = m.bone('bein_' + nm, (1.6 * x, 5, z), 'koerper'); g.box(1.6 * x - .7, 2.6, z - .7, 1.4, 2.6, 1.4, S1).box(1.6 * x - .8, 2.2, z - .6, 1.6, .6, 1.9, HN)
# ---- Fuchs
m = Model('p_fuchs'); O, W_, K = fur(0xE07A30, rough=.12), fur(0xF7EFE2, rough=.08), fur(0x33241E, rough=.1)
b = m.bone('koerper', (0, 4.6, 0)); b.box(-1.9, 3, -3.4, 3.8, 3.6, 6.4, O).box(-1.5, 2.8, -.4, 3, 2.6, 3.6, W_); h = m.bone('kopf', (0, 6.2, 2.6), 'koerper'); h.box(-2.5, 5, 2.4, 5, 4, 4, O).both(1.5, 5, 3.4, 1.1, 1.8, 3.1, W_).box(-1.1, 5, 6.3, 2.2, 1.7, 1.9, W_).box(-1.0, 6.3, 6.3, 2, .5, 1.8, O).box(-.5, 6.1, 8.1, 1, .7, .4, K); eye(h, 1.1, 6.8, 6.35, .8, 1.1, 0x5A3A1E)
for s, nm in ((1, 'l'), (-1, 'r')): e = m.bone('ohr_' + nm, (1.7 * s, 8.8, 4), 'kopf', rot=(0, 0, -10 * s)); e.box(1.7 * s - .85, 8.8, 3.6, 1.7, 1.3, .9, O).box(1.7 * s - .55, 10, 3.6, 1.1, 1, .9, K).box(1.7 * s - .45, 8.9, 4.45, .9, 1.1, .15, W_)
t0 = 'koerper'
for i, (w, L, mt) in enumerate(((1.5, 1.8, O), (2.4, 2.2, O), (2.7, 2.2, O), (1.9, 1.8, W_))): t = m.bone(f'schwanz{i}', (0, 5.4, -3.2 - i * 1.9), t0, rot=(26 if i == 0 else 6, 0, 0)); t.box(-w / 2, 5.4 - w / 2, -3.2 - i * 1.9 - L, w, w, L + .3, mt); t0 = f'schwanz{i}'
for x, z, nm in ((1, 2, 'vl'), (-1, 2, 'vr'), (1, -2.4, 'hl'), (-1, -2.4, 'hr')): g = m.bone('bein_' + nm, (1.2 * x, 3.4, z), 'koerper'); g.box(1.2 * x - .55, 1.4, z - .55, 1.1, 2.2, 1.1, O).box(1.2 * x - .6, 0, z - .6, 1.2, 1.5, 1.2, K)
# ---- Eule
m = Model('p_eule'); B1, B2, B3 = feather(0x8A6A4A, 0x6A4C34), fur(0xE8D8BC, rough=.1), fur(0x7A5A3C, rough=.14)
def breast(q): fur(0xE8D8BC, rough=.08)(q); q.put(((q.x + q.y // 3 * 2) % 4 == 1) & (q.y % 3 == 1), 0xA8845A)
b = m.bone('koerper', (0, 4, 0)); b.box(-2.4, 1.2, -2, 4.8, 5.4, 4, B3).box(-2, 1.4, 1.9, 4, 4.8, .4, breast); h = m.bone('kopf', (0, 6.6, 0), 'koerper'); h.box(-2.7, 6.4, -2.2, 5.4, 4, 4.4, B3).both(.2, 6.9, 2.15, 2.2, 2.8, .4, B2).box(-.4, 7, 2.5, .8, 1.3, .9, horn(0xE8A83C, 0xE8A83C)).both(1.4, 10, -.6, 1.1, 1.6, 1.1, B3, rot=(0, 0, -18)); eye(h, .65, 7.7, 2.5, 1.3, 1.3, 0xFFB82E, .5)
for s, nm in ((1, 'l'), (-1, 'r')):
    f = m.bone('fluegel_' + nm, (2.4 * s, 6.2, 0), 'koerper', rot=(0, 0, 6 * s))
    for i in range(4): f.box(2.4 * s if s > 0 else -2.9, 1.2 + i * .35, -1.9 + i * 1, .5, 5 - i * .35, 1.2, on('west east', B1, B3))
    f.box(2.35 if s > 0 else -3, 4.4, -1.9, .65, 2, 3.8, B3)
b.both(.5, .2, .2, 1, 1.1, 1.4, horn(0xE8A83C, 0xE8A83C)); t = m.bone('schwanz', (0, 2, -2), 'koerper', rot=(-24, 0, 0)); t.box(-1.4, -.8, -2.3, 2.8, 3.2, .5, on('north south', B1, B3))
# ---- Drohne
m = Model('p_drohne'); WL, DL, GMm = lacquer(0xE6E9F0), lacquer(0x262B38), metal(0x6A7284)
b = m.bone('koerper', (0, 6, 0)); oct_(b, 0, 4.6, 0, 2.7, 2.8, WL); oct_(b, 0, 7.4, 0, 1.9, .7, DL); oct_(b, 0, 4, 0, 1.9, .7, DL); b.box(-1.9, 5, 2.3, 3.8, 2, .7, DL); au = m.bone('auge', (0, 6, 3), 'koerper')
def lensE(q): q.base(0, 0, 0); q.paint(ramp(0x3CE0FF, 6, .8, 1.2, .02)); q.g[:] = 1; q.face == 'south' and q.put((q.x == 0) & (q.y == 0), 0xFFFFFF, 1)
au.both(.45, 5.4, 2.95, .9, 1.2, .2, lensE); b.box(-.2, 8, -.2, .4, 1.4, .4, GMm).box(-.4, 9.3, -.4, .8, .7, .8, lamp(0xFF5A6A))
for s, nm in ((1, 'l'), (-1, 'r')): r_ = m.bone('rotor_' + nm, (4.2 * s, 7, 0), 'koerper'); b.box(2.4 if s > 0 else -4.4, 5.9, -.4, 2, .7, .8, GMm); oct_(b, 4.2 * s, 5.6, 0, .9, 1.2, DL); r_.box(4.2 * s - 1.9, 7, -.3, 3.8, .2, .6, WL).cbox(4.2 * s, 7.1, 0, .7, .5, .7, lamp(0x3CE0FF))
b.both(1, 2.7, -.5, .6, 1.4, 1, GMm, rot=(0, 0, -14))
# ---- Irrlicht (Laternen-Geist)
m = Model('p_geist'); b = m.bone('koerper', (0, 6, 0)); GH = lambda q: (q.base(.05, .3, .04, 4, 4), q.paint(ramp(0xBFEFFF, 7, .72, 1.2, .05)), q.g.__setitem__(slice(None), .55))
b.box(-2.4, 5, -2.2, 4.8, 4.6, 4.4, GH).box(-1.8, 9.6, -1.6, 3.6, .8, 3.2, GH); eye(b, .7, 6.8, 2.2, .9, 1.4, 0x1E2A44); b.both(1.6, 6.1, 2.2, .7, .4, .1, lamp(0xFFB0C8)).box(-.35, 6.1, 2.2, .7, .45, .15, lacquer(0x1E2A44))
for i, x in enumerate((-1.6, 0, 1.6)): z = m.bone(f'zipfel{i}', (x, 5.2, 0), 'koerper'); z.box(x - .75, 3.2 - (i == 1) * .6, -1.6, 1.5, 2 + (i == 1) * .6, 3.2, GH)
for s, nm in ((1, 'l'), (-1, 'r')): a = m.bone('arm_' + nm, (2.4 * s, 6.6, .4), 'koerper', rot=(-50, 0, 8 * s)); a.box(2.4 * s - .5, 4.8, 0, 1, 2, 1, GH)
l = m.bone('laterne', (2.6, 4.6, 2.6), 'koerper'); l.box(2.45, 4.2, 2.4, .3, .7, .3, GOLD).box(1.8, 3.8, 1.8, 1.6, .4, 1.6, GOLD).box(1.95, 2.4, 1.95, 1.3, 1.4, 1.3, lamp(0xFFC24A)).box(1.8, 2, 1.8, 1.6, .4, 1.6, GOLD)
# ---- Aura-Teile
m = Model('a_splitter'); b = m.bone('b'); C = blade(0x8B5CF6, 0xF0E6FF, .8, 'y'); b.box(-.9, -1.4, -.5, 1.8, 2.8, 1, C).box(-.55, 1.4, -.4, 1.1, 1.3, .8, C).box(-.55, -2.6, -.4, 1.1, 1.3, .8, C)
