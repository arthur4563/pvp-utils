"""Viertes Paket: Schulter-Begleiter, Rüstungsteile, Schwänze, Schuhe. Paarige Teile sind für die linke Körperseite (+x) gebaut und werden gespiegelt."""
from lib import *
from hats import oct_, GOLD, SILVER
from pets import eye
from pro import kb
def chain(b, p, segs, mat, tip=None, ax0=0, az0=0):
    """Glieder hintereinander: (Länge, Dicke, Knick x, Knick z)."""
    p = np.array(p, float); ax, az = ax0, az0
    for i, (L, t, kx, kz) in enumerate(segs): ax += kx; az += kz; b.box(p[0] - t / 2, p[1] - .15, p[2] - t / 2, t, L + .3, t, tip if tip and i >= len(segs) - 2 else mat, rot=(ax, 0, az), pivot=tuple(p)); p = p + rotm((ax, 0, az)) @ np.array([0, L, 0])
    return p
# =============================================================== Schulter: Vögel
def vogel(name, B, W1, W2, belly, beak, iris, crest=None):
    m = Model(name); F_, BE = fur(B, rough=.1), fur(belly, rough=.08); b = m.bone('koerper', (0, 1.4, 0), rot=(-14, 0, 0)); b.box(-1.7, 1, -1.7, 3.4, 5, 3.4, F_).box(-1.4, 1.2, 1.5, 2.8, 4, .5, BE); h = m.bone('kopf', (0, 6, .2), 'koerper', rot=(14, 0, 0)); h.box(-1.6, 5.7, -1.4, 3.2, 3, 3.2, F_).box(-.5, 6.3, 1.7, 1, 1.3, 1.1, horn(beak, beak, 9)).box(-.35, 5.8, 2, .7, .9, .6, horn(beak, beak, 9)); eye(h, .7, 7.1, 1.75, .8, .8, iris)
    if crest: [h.box(-.3, 8.4, -.9 + i * .7, .6, 1.6 - i * .3, .5, fur(crest), rot=(-34 + i * 12, 0, 0)) for i in range(3)]
    for s, n in ((1, 'l'), (-1, 'r')):
        f = m.bone('fluegel_' + n, (1.7 * s, 5.4, 0), 'koerper', rot=(6, 0, 4 * s)); f.box(1.6 * s if s > 0 else -2.1, 3.4, -1.5, .5, 2.4, 2.8, fur(W1, rough=.1)); [f.box((1.65 * s if s > 0 else -2.05), .6 + i * .5, -1.7 - i * .15 + (1 - i) * 1, .4, 3.2 - i * .3, 1, on('west east', feather(W1 if i % 2 else W2, W2), fur(W2))) for i in range(3)]; g = m.bone('bein_' + n, (.8 * s, 1, 0)); g.box(.8 * s - .2, -.2, -.1, .4, 1.4, .4, horn(0x4A4038, 0x4A4038, 3)).box(.8 * s - .5, -.3, -.3, 1, .3, 1.3, horn(0x4A4038, 0x4A4038, 3))
    [m.bone(f'schwanz{i}', (0, 1.6, -1.4), 'koerper', rot=(40, 0, (i - 1) * 11)).box(-.6, -3.6 - (i == 1) * .8, -1.7, 1.2, 5 + (i == 1) * .8, .3, feather((W1, B, W2)[i], W2)) for i in range(3)]
vogel('s_papagei', 0xD8222E, 0xF0B828, 0x2C78D8, 0xE8483A, 0x2A2630, 0x2A2018); vogel('s_rabe', 0x22242E, 0x2C303E, 0x161820, 0x2A2C38, 0x1A1A20, 0xE0342A)
# =============================================================== Rüstung (linker Arm: x 4..8, y 12..24, z -2..2)
m = Model('r_daemon'); b = m.bone('b'); DP = with_(lacquer(0x2A1218), lambda q: q.face not in ('up', 'down') and q.h > 3 and (q.put(q.y == q.h - 1, 0xC01A2E), q.put((q.y == q.h - 2) & (q.x % 4 == 1), 0xFF5A2A, 1))); HD, HT = horn(0x3A2A30, 0x3A2A30, 3), with_(horn(0xC02030, 0xC02030, 3), lambda q: q.g.__setitem__(slice(None), .5))
b.box(3.5, 22.4, -3, 5.6, 2.6, 6, DP, rot=(0, 0, -8)).box(4.4, 20.6, -2.8, 4.9, 2.4, 5.6, DP, rot=(0, 0, -14)).box(5.4, 18.8, -2.5, 4, 2.2, 5, DP, rot=(0, 0, -18)).cbox(8.9, 22.6, 0, .6, 2, 2, lamp(0xFF4A2A), rot=(45, 0, -10))
for z, k in ((-1.9, 1), (0, 1.35), (1.9, 1)): chain(b, (7, 24.4, z), [(1.4 * k, 1.5 * k, 0, -38), (1.4 * k, 1.15 * k, 0, 12), (1.3 * k, .8 * k, 0, 18), (1.1 * k, .45 * k, 0, 14)], HD, HT)
m = Model('r_ritter'); b = m.bone('b'); SV = metal(0xB4BECE, .02, .32); GT = with_(SV, lambda q: q.face not in ('up', 'down') and q.put((q.y >= q.h - 2), 0xE0A834))
b.box(3.7, 23.2, -2.7, 5, 1.9, 5.4, SV, rot=(0, 0, -6)).box(3.6, 21.4, -3, 5.8, 2.4, 6, GT, rot=(0, 0, -9)).box(4.4, 19.7, -2.8, 5.1, 2.3, 5.6, GT, rot=(0, 0, -12)).box(5.2, 18.1, -2.6, 4.2, 2.2, 5.2, GT, rot=(0, 0, -14)).box(3.5, 24.4, -1, 1, 2.6, 2, GT, rot=(0, 0, 10)); oct_(b, 0, 0, 0, .01, .01, GOLD); b.cbox(9.3, 22.6, 0, .5, 2.2, 2.2, GOLD, rot=(45, 0, -9)).cbox(9.6, 22.6, 0, .3, 1.2, 1.2, lamp(0x3C8CFF), rot=(45, 0, -9))
b.box(3.75, 12.9, -2.35, 4.5, 3.2, 4.7, GT)
m = Model('r_drachen'); b = m.bone('b'); SG = with_(leather(0x2E7A4E, rough=.08), lambda q: (q.put((q.x + (q.y // 2 % 2) * 2) % 4 == 0, 0x1C5434), q.put(((q.x + (q.y // 2 % 2) * 2) % 4 == 2) & (q.y % 2 == 0), 0x5CC07C)))
for i in range(4): b.box(3.6 + i * .55, 22.8 - i * 1.75, -3 + i * .15, 5.3 - i * .35, 2.3, 6 - i * .3, SG, rot=(0, 0, -7 - i * 3.5))
for z, L in ((-2.1, 1.7), (-.7, 2.5), (.7, 2.5), (2.1, 1.7)): chain(b, (6.6, 24.6, z), [(L * .5, .9, 0, -24), (L * .4, .6, 0, 8), (L * .3, .3, 0, 8)], bone(0xE8DCB4))
m = Model('r_kristall'); b = m.bone('b'); CB = metal(0x3A4668, .03, .2); IC = blade(0x5AA8FF, 0xE8F8FF, .85, 'y'); b.box(3.6, 22.4, -2.9, 5.2, 2.2, 5.8, CB, rot=(0, 0, -7)).box(4.4, 20.7, -2.7, 4.6, 2.2, 5.4, CB, rot=(0, 0, -12))
for x, z, h, w, rx, rz in ((6.4, 0, 6.6, 1.7, 0, -16), (5, -1.5, 4, 1.2, -18, 6), (5.2, 1.6, 4.4, 1.2, 18, 2), (7.8, -1.6, 4.4, 1.3, -20, -44), (8, 1.4, 5, 1.3, 16, -42), (8.6, 0, 3.4, 1.1, 0, -72)): b.box(x - w / 2, 23.6, z - w / 2, w, h * .7, w, IC, rot=(rx, 0, rz), pivot=(x, 23.6, z)).box(x - w * .28, 23.6 + h * .7, z - w * .28, w * .56, h * .3, w * .56, IC, rot=(rx, 0, rz), pivot=(x, 23.6, z))
m = Model('r_sode'); b = m.bone('b')
def sode(q):
    lacquer(0x9A1424)(q)
    if q.face in ('east', 'west'): q.put(q.y == 0, 0xE0A834); q.put((q.x % 4 == 1) & (q.y > 0), 0xF0E6D0); q.put(q.y == q.h - 1, 0x4A0A14)
for i in range(6): b.box(8.7, 22 - i * 1.75, -3.4, .6, 1.95, 6.8, sode, rot=(0, 0, -2 + i * -2.6), pivot=(8.7, 25, 0))
b.box(8.3, 23.8, -3.6, 1, .9, 7.2, GOLD, rot=(0, 0, -4)).box(4, 23.7, -2.6, 4.8, 1, 5.2, lacquer(0x1C1820)).box(3.8, 13, -2.3, 4.4, 5, 4.6, with_(lacquer(0x1C1820), lambda q: q.put(q.y % 4 == 0, 0x9A1424)))
m = Model('r_cyber'); b = m.bone('b'); PW, PD = lacquer(0xE4E8F0), lacquer(0x22262F); NC = lamp(0x2CF0FF); JT = metal(0x5A6272)
b.box(3.6, 20.6, -2.6, 5.2, 3.8, 5.2, PW).box(4.2, 24.2, -2.1, 4.2, .8, 4.2, PD).box(8.6, 21, -1.9, .7, 2.8, 3.8, PD).box(9.1, 21.6, -.6, .4, 1.6, 1.2, NC).box(3.85, 18.7, -2.3, 4.3, 2.2, 4.6, JT).box(3.6, 14.4, -2.6, 4.9, 4.4, 5.2, PW).box(8.3, 14.8, -1.2, .5, 3.6, 2.4, PD).box(8.65, 15.2, -.3, .3, 2.8, .6, NC).box(4.6, 15.2, 2.45, 2.8, .5, .4, NC).box(4.6, 16.6, 2.45, 2.8, .5, .4, NC).box(3.5, 14, -2.7, 5.1, .6, 5.4, PD).box(3.8, 11.8, -2.35, 4.4, 2.3, 4.7, JT).box(4.2, 11.6, 2, .7, 1.8, .7, PD).box(5.6, 11.6, 2, .7, 1.8, .7, PD).box(7, 11.6, 2, .7, 1.8, .7, PD).box(3.7, 21.2, 2.5, 5, .4, .3, NC)
# =============================================================== Schwänze (Ansatz 0, 12.6, -2, hängt nach hinten unten)
def tail(name, segs, mat, first=(-118, 0, 0), extra=None):
    """segs: (Länge, Dicke, Knick) pro Glied; Gelenke t0, t1 ... in Hex."""
    m = Model(name); pr = None; y, z = 12.8, -1.6
    for i, (L, t, k) in enumerate(segs):
        b = m.bone(f't{i:x}', (0, y, z), pr, rot=first if i == 0 else (k, 0, 0)); mt = mat(i) if callable(mat) and getattr(mat, 'per', 0) else mat; b.box(-t / 2, y - .2, z - t / 2, t, L + .4, t, mt)
        if extra: extra(b, i, y, z, L, t, len(segs))
        pr = f't{i:x}'; y += L
    return m
def per(f): f.per = 1; return f
DS = with_(leather(0x8E1E1A, rough=.08), lambda q: (q.put((q.x + (q.y // 2 % 2) * 2) % 4 == 0, 0x5A0E10), q.put(((q.x + (q.y // 2 % 2) * 2) % 4 == 2) & (q.y % 2 == 0), 0xD8542E))); BL_ = leather(0xE0A85A, rough=.05)
def spikes(b, i, y, z, L, t, n):
    b.box(-t * .32, y, z - t / 2 - .2, t * .64, L, .3, BL_); h = 1.9 - abs(i - 3) * .2
    if i < n - 1: b.box(-.3, y + .3, z + t / 2 - .3, .6, 1.1, h, bone(0xE8D8B0), rot=(24, 0, 0))
    else: b.box(-2, y + L - .4, z - .25, 4, 2.2, .5, with_(DS, lambda q: q.cut(np.abs(q.x + .5 - q.w / 2) > q.w / 2 * np.minimum(1, (q.y + 1) / q.h * 1.5)))).box(-.4, y + L + 1.5, z - .2, .8, 1.6, .4, bone(0xE8D8B0))
tail('q_drache', [(2.6, 3.4, 0), (2.6, 3.1, 4), (2.6, 2.7, 6), (2.6, 2.3, 8), (2.5, 1.9, 9), (2.4, 1.6, 9), (2.3, 1.3, 7), (2.2, 1, 5), (2, .8, 4)], DS, first=(-128, 0, 0), extra=spikes)
RT = with_(leather(0xB01828, rough=.06), lambda q: q.g.__setitem__(slice(None), .15))
def spade(b, i, y, z, L, t, n):
    if i == n - 1: b.box(-2, y + L - .6, z - .35, 4, 3.4, .7, with_(with_(leather(0x7A0E1C, rough=.06), lambda q: q.g.__setitem__(slice(None), .4)), lambda q: q.face in ('south', 'north') and q.cut(np.abs(q.x + .5 - q.w / 2) > np.where(q.y > q.h * .72, q.w / 2 - (q.y - q.h * .72) * 1.4, (q.y + 1) / (q.h * .72) * q.w / 2))), skip='up west east')
tail('q_teufel', [(2.3, 1.25, 0), (2.3, 1.1, 6), (2.3, 1, 12), (2.3, .9, 18), (2.2, .85, 24), (2.1, .8, 22), (2, .75, 10), (2, .7, -14), (1.8, .65, -26)], RT, first=(-142, 0, 0), extra=spade)
KF = fur(0x201E28, rough=.1); tail('q_katze', [(2.3, 1.5, 0), (2.2, 1.45, 8), (2.2, 1.4, 14), (2.2, 1.4, 20), (2.1, 1.4, 22), (2, 1.4, 16), (1.9, 1.35, -8), (1.7, 1.2, -24)], per(lambda i: KF if i < 6 else fur(0xF2EEEA, rough=.06)), first=(-142, 0, 0))
tail('q_fuchs', [(1.8, 1.7, 0), (2, 2.6, 4), (2.2, 3.4, 6), (2.3, 3.9, 9), (2.2, 3.8, 11), (2, 3.1, 11), (1.8, 2.1, 9), (1.4, 1.1, 6)], per(lambda i: fur(0xE07A30, rough=.16) if i < 5 else fur(0xFFF4E4, rough=.08)))
SK = lacquer(0x3A2A4A, 0x7A5AA0)
def sting(b, i, y, z, L, t, n):
    b.box(-t / 2 - .15, y + L - .7, z - t / 2 - .15, t + .3, .5, t + .3, lacquer(0x241A30))
    if i == n - 1: b.cbox(0, y + L + .8, z, 2.1, 2.4, 2.1, SK).box(-.4, y + L + 1.6, z - .4, .8, 1.8, .8, with_(horn(0x2A1C38, 0x2A1C38, 3), lambda q: q.g.__setitem__(slice(None), .2)), rot=(30, 0, 0)).box(-.2, y + L + 2.9, z + .9, .4, 1.4, .4, lamp(0xB45CFF), rot=(56, 0, 0))
tail('q_skorpion', [(2.4, 2.7, 0), (2.6, 2.5, 18), (2.6, 2.3, 24), (2.6, 2.1, 26), (2.5, 1.9, 28), (2.4, 1.7, 28), (2.2, 1.5, 28)], SK, first=(-96, 0, 0), extra=sting)
def mech(b, i, y, z, L, t, n):
    b.box(-t / 2 - .25, y + L - .75, z - t / 2 - .25, t + .5, .6, t + .5, lacquer(0x1C1F28)).box(-.3, y + .3, z - t / 2 - .12, .6, L - 1.2, .2, lamp(0x2CF0FF))
    if i == n - 1: b.box(-.8, y + L, z - .3, 1.6, 3.4, .6, kb(0x9AA8BC, 0x9CF8FF, .8, 'glatt'))
tail('q_mecha', [(2.3, 2.1, 0), (2.3, 2, 6), (2.3, 1.85, 10), (2.3, 1.7, 15), (2.2, 1.55, 18), (2.1, 1.4, 16), (2, 1.25, 12), (1.9, 1.1, 8)], metal(0x8A94A8), first=(-138, 0, 0), extra=mech)
# =============================================================== Schuhe (linkes Bein: x 0..4, y 0..12, z -2..2, Zehen bei +z)
def boot(name, sole, up, shaft, h, toe=1.4):
    m = Model(name); b = m.bone('b'); b.box(-.35, -.15, -2.45, 4.7, .9, 5.3 + toe, sole).box(-.25, .7, -2.35, 4.5, 2, 4.9 + toe, up); shaft and b.box(-.3, 2.6, -2.35, 4.6, h - 2.6, 4.7, shaft); return b
LV = with_(lacquer(0x2A1614), lambda q: (q.L.__iadd__(0), q.put(np.abs(noise(q.w, q.h, q.seed + 3, 2.2, 2.2) - .5) < .07, 0xFF6A1E, 1))); b = boot('b_flammen', with_(lamp(0xFF7A1E), lambda q: q.put(q.y == q.h - 1, 0xFFD25A, 1)), LV, LV, 6.4); b.box(-.45, 5.6, -2.5, 4.9, .9, 5, metal(0x5A2A1A)).cbox(2, 1.9, 4, 1.6, .5, .4, metal(0x5A2A1A))
SW = lacquer(0xF2F4F8); b = boot('b_neon', with_(lamp(0x2CF0FF), lambda q: q.put(q.y == 0, 0xC8FFFF, 1)), SW, None, 0, 1.6); b.box(-.4, .7, 2.9, 4.8, 1, 1.5, lacquer(0x22262F)).box(-.3, 2.5, -2.4, 4.6, 1.3, 3.2, SW).box(.9, 2.5, .4, 2.2, 1.7, 1.2, lacquer(0x22262F), rot=(-18, 0, 0)).box(4.2, 1.2, -1.6, .25, .7, 3.2, lamp(0xFF3CA0), rot=(-14, 0, 0)).box(-.45, 1.2, -1.6, .25, .7, 3.2, lamp(0xFF3CA0), rot=(-14, 0, 0)).box(-.35, 2.9, -2.6, 4.7, .5, .4, lamp(0x2CF0FF)); [b.box(.7, 2.72, 2.4 - i * .8, 2.6, .25, .35, lamp(0x2CF0FF)) for i in range(3)]
b = boot('b_fluegel', GOLD, with_(leather(0xE8D8B4, rough=.05), lambda q: q.face in ('east', 'west', 'south') and q.put((q.x + q.y) % 5 == 0, 0xC89A3A)), None, 0, 1); b.box(-.3, 2.5, -2.4, 4.6, .8, 4.8, GOLD).box(-.3, 4.6, -2.4, 4.6, .8, 4.8, GOLD).box(1.6, 2.6, 1.9, .9, 2.6, .5, GOLD); w = Model.ALL['b_fluegel'].bone('w', (4.4, 3.6, -1), 'b', rot=(0, 24, 0)); FE = feather(0xFFFFFF, 0xE8F0FF, lit=.3)
[w.box(4.5 + i * .07, 3, -5.4 + i * .5, .3, 1.3, 4.6 - i * .5, on('west east', lambda q: (cloth(0xF6F8FF, .05, weave=0)(q), q.put(q.x == (q.w - 1 if q.face == 'east' else 0), 0xDCE6F6)), cloth(0xF6F8FF, weave=0)), rot=(8 + i * 19, 0, 0), pivot=(4.5, 3.6, -1)) for i in range(4)]
PR = with_(leather(0x2E7A4E, rough=.08), lambda q: (q.put((q.x + (q.y // 2 % 2) * 2) % 4 == 0, 0x1C5434), q.put(((q.x + (q.y // 2 % 2) * 2) % 4 == 2) & (q.y % 2 == 0), 0x5CC07C))); m = Model('b_pranke'); b = m.bone('b'); b.box(-.5, -.1, -2.4, 5, 2.4, 5.6, PR).box(-.3, 2.2, -2.3, 4.6, 3.2, 4.6, PR).box(-.55, 5, -2.55, 5.1, .9, 5.1, fur(0x1C5434))
for x in (.2, 2, 3.8): b.box(x - .7, -.1, 2.8, 1.4, 1.7, 2.4, PR).box(x - .4, -.1, 5, .8, .9, 1.4, bone(0xF0E4C0), rot=(10, 0, 0)).box(x - .22, -.15, 6.1, .44, .5, .9, bone(0xF0E4C0), rot=(22, 0, 0))
b.box(1.5, .2, -3.8, 1, .9, 1.6, bone(0xF0E4C0), rot=(-14, 0, 0))
HF = fur(0xF8C8D8, rough=.08); m = Model('b_hase'); b = m.bone('b'); b.box(-.6, -.1, -2.6, 5.2, 2.7, 6, HF).box(-.4, .2, 3.2, 4.8, 2.6, 2.4, HF).box(-.2, 2.4, -2.4, 4.4, .8, 3.6, fur(0xFFFFFF, rough=.06)).cbox(2, 1.4, 5.75, .9, .6, .4, lacquer(0xE85A8A)).cbox(2, 1.4, -2.9, 1.7, 1.7, 1.2, fur(0xFFFFFF, rough=.06)); b.box(.7, 1.9, 5.5, .6, .7, .2, lacquer(0x2A1A24)).box(2.7, 1.9, 5.5, .6, .7, .2, lacquer(0x2A1A24)); [(lambda o: o.box(2 + s * 1.1 - .55, 2.6, 4, 1.1, 3.4, .7, HF).box(2 + s * 1.1 - .28, 2.9, 4.65, .56, 2.6, .15, fur(0xFFE8F0)))(m.bone('ohr' + str(i), (2 + s * 1.1, 2.6, 4.3), 'b', rot=(-32, 0, -14 * s))) for i, s in enumerate((1, -1))]
b = boot('b_cyber', lacquer(0x1C1F28), lacquer(0x2E3340), lacquer(0x2E3340), 7.4, 1.4); b.box(-.45, 3, 2.1, 4.9, 3.4, .5, lacquer(0xE4E8F0)).box(1.7, 1.2, 4, .6, 5, .3, lamp(0xFFB02C)).box(4.2, 3.2, -1.4, .4, 3, 2.8, lacquer(0xE4E8F0)).box(4.5, 3.8, -.4, .2, 1.8, .8, lamp(0xFFB02C)).box(-.45, 7, -2.5, 4.9, .7, 5, lacquer(0xE4E8F0)); oct_(b, 2, 2.2, -3.4, 1.1, 1.2, metal(0x5A6272), 'z'); oct_(b, 2, 2.2, -3.6, .7, .3, lamp(0xFFB02C), 'z')
b = boot('b_gold', metal(0xB07A1E), metal(0xF0B83A, .02, .36), metal(0xF0B83A, .02, .36), 7, 1.4); b.box(-.5, 6.2, -2.55, 5, 1.1, 5.1, with_(metal(0xF0B83A), lambda q: q.face not in ('up', 'down') and q.put(q.x % 4 == 1, 0xE02A3A))).cbox(2, 4.6, 2.5, 1.5, 1.5, .4, lamp(0xE8304A), rot=(0, 0, 45)).box(1.6, .7, 4.1, .8, 1.9, .5, metal(0xFFE08A))
