"""Modell-Werkzeug für Cosmetics: Quader mit gemalten Pixel-Texturen, Gelenke, Atlas, Vorschau-Renderer.
Maße in Skin-Pixeln wie im Spiel: y nach oben, z nach vorne, Kopf von y 24 bis 32. 2 Textur-Pixel pro Skin-Pixel."""
import colorsys, json, math, zlib
import numpy as np
from PIL import Image
D = 2

# ------------------------------------------------------------ Farben
def rgb(c): return np.array([c >> 16 & 255, c >> 8 & 255, c & 255], float)
def ramp(c, n=8, lo=.34, hi=1.32, shift=.045):
    """Farbreihe von dunkel nach hell: Schatten kühler und satter, Lichter wärmer und blasser."""
    h, s, v = colorsys.rgb_to_hsv(*(rgb(c) / 255)); out = []
    for i in range(n):
        t = i / (n - 1); k = lo + (hi - lo) * t; q = 1 - t
        dh = (.66 - h) if h < .66 else (.66 - h); dh = max(-1, min(1, dh * 6)) * shift * (q - .45) * (1 if s > .06 else 0)
        vv = min(1, v * k); ss = min(1, max(0, s * (1.18 - .42 * t) + (.10 if q > .6 and s > .06 else 0) - max(0, v * k - 1) * .9))
        out.append(np.array(colorsys.hsv_to_rgb((h + dh) % 1, ss, vv)) * 255)
    return np.array(out)
def noise(w, h, seed, sx=2.5, sy=2.5):
    r = np.random.RandomState(seed % 2**31); gw, gh = int(w / sx) + 3, int(h / sy) + 3; g = r.rand(gh, gw)
    y, x = np.mgrid[0:h, 0:w]; x = x / sx + r.rand(); y = y / sy + r.rand(); i, j = x.astype(int), y.astype(int); f, e = x - i, y - j; f = f * f * (3 - 2 * f); e = e * e * (3 - 2 * e)
    return (g[j, i] * (1 - f) + g[j, i + 1] * f) * (1 - e) + (g[j + 1, i] * (1 - f) + g[j + 1, i + 1] * f) * e

class F:
    """Eine Fläche beim Malen: L = Helligkeit 0..1, danach col/alpha/glow direkt änderbar."""
    def __init__(s, w, h, face, seed): s.w, s.h, s.face, s.seed = w, h, face, seed; s.y, s.x = np.mgrid[0:h, 0:w]; s.L = np.full((h, w), .5); s.a = np.ones((h, w)); s.g = np.zeros((h, w)); s.over = np.zeros((h, w), bool); s.c = np.zeros((h, w, 3))
    def base(s, rough=.10, grad=.14, edge=.13, sx=2.5, sy=2.5):
        b = dict(up=.70, down=.26, north=.52, south=.52, east=.46, west=.46)[s.face]; v = (s.y + .5) / s.h
        s.L[:] = b + (noise(s.w, s.h, s.seed, sx, sy) - .5) * 2 * rough
        if s.face not in ('up', 'down'): s.L += grad * (.5 - v)
        if s.h > 2 and s.w > 2:
            s.L[0, :] += edge; s.L[:, 0] += edge * .45; s.L[-1, :] -= edge * 1.05; s.L[:, -1] -= edge * .55
        return s
    def paint(s, r):
        i = np.clip((s.L * len(r)).astype(int), 0, len(r) - 1); s.c = np.where(s.over[..., None], s.c, r[i]); return s
    def put(s, m, c, glow=0):
        """Maske m mit Farbe c füllen."""
        m = np.asarray(m, bool); s.c[m] = rgb(c) if isinstance(c, int) else c; s.a[m] = 1; s.over |= m; s.g[m] = glow; return s
    def cut(s, m): s.a[np.asarray(m, bool)] = 0; return s
    def art(s, rows, pal, x0=None, y0=None, glow=''):
        """Zeichenmuster: Buchstabe -> Farbe (int) oder None = durchsichtig."""
        H, W = len(rows), max(map(len, rows)); x0 = (s.w - W) // 2 if x0 is None else x0; y0 = (s.h - H) // 2 if y0 is None else y0
        for j, q in enumerate(rows):
            for i, ch in enumerate(q):
                if ch in pal and 0 <= y0 + j < s.h and 0 <= x0 + i < s.w:
                    m = np.zeros((s.h, s.w), bool); m[y0 + j, x0 + i] = 1
                    s.cut(m) if pal[ch] is None else s.put(m, pal[ch], 1 if ch in glow else 0)
        return s
    def rgba(s): return np.dstack([np.clip(s.c, 0, 255), s.a * 255]).astype('uint8')

# ------------------------------------------------------------ Materialien: f(F) malt eine Fläche
def cloth(c, rough=.07, seam=False, weave=.035):
    r = ramp(c)
    def f(q): q.base(rough, .12, .09, 3.5, 3.5); q.L += weave * (((q.x + q.y) % 2) * 2 - 1) * (q.face not in ('up', 'down')); q.paint(r)
    return f
def metal(c, rough=.03, shine=.30, edge=.2):
    r = ramp(c, 9, .28, 1.45, .05)
    def f(q):
        q.base(rough, .24, edge, 5, 5); d = (q.x * .9 + q.y * 1.0 + q.seed % 7) % 17
        q.L += shine * np.clip(1 - np.abs(d - 4) / 2.2, 0, 1) * (q.face != 'down') + shine * .45 * (np.abs(d - 9) < 1); q.paint(r)
    return f
def leather(c, stitch=None, rough=.13):
    r = ramp(c, 8, .36, 1.22)
    def f(q):
        q.base(rough, .13, .12, 2.6, 2.2); q.paint(r)
        if stitch and q.w > 6 and q.h > 6:
            b = (q.x == 1) | (q.x == q.w - 2) | (q.y == 1) | (q.y == q.h - 2); inside = (q.x > 0) & (q.x < q.w - 1) & (q.y > 0) & (q.y < q.h - 1); q.put(b & inside & ((q.x + q.y) % 3 != 0), stitch)
    return f
def fur(c, c2=None, rough=.2):
    r = ramp(c, 8, .42, 1.2)
    def f(q): q.base(rough, .16, .07, 1.3, 4.5); q.L += .06 * (noise(q.w, q.h, q.seed + 5, 1, 2) - .5); q.paint(r)
    return f
def horn(c, tip, rings=3):
    a, b = ramp(c, 8, .4, 1.25), ramp(tip, 8, .4, 1.3)
    def f(q): q.base(.08, .1, .14, 4, 2); q.L -= .13 * (q.y % rings == rings - 1); q.paint(a)
    return f
def crystal(c, glow=.9):
    r = ramp(c, 9, .42, 1.6, .06)
    def f(q):
        q.base(.04, .30, .1, 6, 6); k = (q.x * 1.0 / max(1, q.w - 1) - q.y * .8 / max(1, q.h - 1)); q.L += np.where(k > -.12, .14, -.1); q.L += .28 * (np.abs(k + .12) < .09); q.paint(r)
        e = (q.x == 0) | (q.y == 0) | (np.abs(k + .12) < .07); q.g[:] = np.where(e, glow, glow * .45)
    return f
def lamp(c):
    r = ramp(c, 6, .78, 1.16, .03)
    def f(q): q.base(.04, .22, .16); q.L += .05; q.paint(r); q.g[:] = 1
    return f
def lacquer(c, trim=None):
    r = ramp(c, 9, .32, 1.4, .05)
    def f(q):
        q.base(.03, .2, .16, 6, 6); q.L += .22 * ((q.y == 2) & (q.x > 1) & (q.x < q.w * .55)); q.paint(r)
        if trim is not None and q.w > 4 and q.h > 3: q.put((q.y == q.h - 1) | (q.y == 0), trim)
    return f
def wood(c):
    r = ramp(c, 8, .45, 1.2)
    def f(q): q.base(.12, .08, .1, 6, 1.4); q.paint(r)
    return f
def bone(c=0xE9DFC8):
    r = ramp(c, 8, .45, 1.12, .05)
    def f(q): q.base(.12, .12, .1, 3, 3); q.paint(r)
    return f
def blade(c, edge, glow=.6, axis='x'):
    """Kristall-Klinge: helle und dunkle Hälfte, leuchtende Kante."""
    e0 = (rgb(c) * .4 + rgb(edge) * .6).astype(int); A, B = ramp(c, 9, .5, 1.3, .05), ramp(int(e0[0]) << 16 | int(e0[1]) << 8 | int(e0[2]), 6, .85, 1.12, .02)
    def f(q):
        q.base(.03, 0, 0, 6, 6); n = q.h if axis == 'x' else q.w; i = q.y if axis == 'x' else q.x; l = q.x if axis == 'x' else q.y; big = q.face in ('south', 'north')
        if big: k = i / max(1, n - 1); k = 1 - k if q.face == 'north' and axis == 'y' else k; q.L = np.where(k < .5, .70, .40) + (noise(q.w, q.h, q.seed, 7, 7) - .5) * .14 + .12 * (((l + i) % 13) < 2)
        q.paint(A); q.g[:] = glow * .5
        if big and n > 3: q.c[i == 0] = B[4]; q.g[i == 0] = .9; q.c[i == n - 1] = B[1]
        elif not big: q.c[:] = B[2]; q.g[:] = .7
    return f
def feather(c, tip=None, shaft=.13, glow=0, lit=0):
    """Feder: Kiel in der Mitte, schräge Äste, runde Spitze unten. Die Länge läuft nach unten."""
    a = ramp(c, 8, .5, 1.22, .05); b = ramp(tip if tip is not None else c, 8, .5, 1.22, .05)
    def f(q):
        q.base(.03, .05, .0, 4, 4); m = (q.w - 1) / 2; dx = np.abs(q.x - m); v = q.y / max(1, q.h - 1)
        if q.face in ('north', 'south'):
            q.L += .13 - .10 * (dx / max(1, m)) ** 2 - .26 * (q.x == q.w - 1) + .07 * (q.x == 0) - .045 * (((q.y + dx.astype(int)) % 4) == 1); q.L -= .22 * np.clip(.22 - v, 0, 1) / .22
            q.L += shaft * (dx < .6) * (v < .9); i = np.clip((q.L * 8).astype(int), 0, 7); t = np.clip((v - .45) / .5 + (noise(q.w, q.h, q.seed, 2, 2) - .5) * .3, 0, 1)[..., None]; q.c = a[i] * (1 - t) + b[i] * t
            r = max(0, q.w // 2 - 0); k = q.h - 1 - q.y; q.cut((k < r) & (dx > (k + 1) * .9 + (.5 if q.w % 2 == 0 else 0))); q.g[:] = np.maximum(lit, glow * np.clip((v - .3) * 1.4, 0, 1))
        else: q.L -= .06; i = np.clip((q.L * 8).astype(int), 0, 7); q.c = np.where((v > .6)[..., None], b[i], a[i]); q.cut(q.h - 1 - q.y < (q.w0 // 2 if hasattr(q, 'w0') else 1)); q.g[:] = glow * np.clip((v - .3) * 1.4, 0, 1)
    return f
def with_(m, g):
    """Material m, danach g(q) für Details."""
    def f(q): m(q); g(q)
    return f
def on(faces, m, other):
    fs = faces.split()
    def f(q): (m if q.face in fs else other)(q)
    return f

# ------------------------------------------------------------ Modell
class Bone:
    def __init__(s, model, name, parent, pivot, rot): s.m, s.name, s.parent, s.pivot, s.rot, s.cubes = model, name, parent, pivot, rot, []
    def box(s, x, y, z, w, h, d, mat, rot=None, pivot=None, seed=None, skip='', dens=None):
        """Quader: Ecke (x,y,z), Größe. rot um pivot in Grad (z, dann y, dann x)."""
        s.cubes.append(dict(p=(x, y, z), s=(w, h, d), mat=mat, rot=rot or (0, 0, 0), pivot=pivot or (x + w / 2, y + h / 2, z + d / 2), seed=seed if seed is not None else len(s.cubes) * 131 + zlib.crc32((s.m.name + s.name).encode()) % 9973, skip=skip.split(), D=dens or D)); return s
    def cbox(s, x, y, z, w, h, d, mat, **k): return s.box(x - w / 2, y - h / 2, z - d / 2, w, h, d, mat, **k)
    def both(s, x, y, z, w, h, d, mat, rot=None, pivot=None, **k):
        """Dasselbe gespiegelt auf beiden Seiten."""
        s.box(x, y, z, w, h, d, mat, rot=rot, pivot=pivot, **k); r = rot or (0, 0, 0); pv = pivot or (x + w / 2, y + h / 2, z + d / 2)
        return s.box(-x - w, y, z, w, h, d, mat, rot=(r[0], -r[1], -r[2]), pivot=(-pv[0], pv[1], pv[2]), **k)
class Model:
    ALL = {}
    def __init__(s, name): s.name, s.bones = name, {}; Model.ALL[name] = s
    def bone(s, name, pivot=(0, 0, 0), parent=None, rot=(0, 0, 0)): b = Bone(s, name, parent, pivot, rot); s.bones[name] = b; return b

FACES = ('south', 'north', 'west', 'east', 'up', 'down')   # south = nach vorne (+z)
def faces(c):
    x, y, z = c['p']; w, h, d = c['s']; X, Y, Z = x + w, y + h, z + d
    return {'south': ((x, Y, Z), (w, 0, 0), (0, -h, 0), w, h), 'north': ((X, Y, z), (-w, 0, 0), (0, -h, 0), w, h), 'west': ((x, Y, z), (0, 0, d), (0, -h, 0), d, h), 'east': ((X, Y, Z), (0, 0, -d), (0, -h, 0), d, h),
            'up': ((x, Y, z), (w, 0, 0), (0, 0, d), w, d), 'down': ((x, y, Z), (w, 0, 0), (0, 0, -d), w, d)}
def rotm(r):
    x, y, z = (math.radians(v) for v in r); cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    return np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]) @ np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]) @ np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])

class Atlas:
    def __init__(s, W=1024): s.W = W; s.x = s.y = s.row = 0; s.img = np.zeros((W, W, 4), 'uint8'); s.glow = np.zeros((W, W, 4), 'uint8'); s.cache = {}; s.todo = []
    def put(s, px, gl):
        h, w = px.shape[:2]; key = (px.tobytes(), gl.tobytes(), w, h)
        if key in s.cache: return s.cache[key]
        if s.x + w + 1 > s.W: s.x = 0; s.y += s.row + 1; s.row = 0
        assert s.y + h <= s.W, 'Atlas voll'
        r = (s.x, s.y, w, h, bool(gl.max() > .05)); s.img[s.y:s.y + h, s.x:s.x + w] = px
        if r[4]: g = px.copy(); g[..., 3] = (np.clip(gl, 0, 1) * (px[..., 3] / 255.) * 255).astype('uint8'); s.glow[s.y:s.y + h, s.x:s.x + w] = g
        s.x += w + 1; s.row = max(s.row, h); s.cache[key] = r; return r

def bake(atlas):
    """Malt alle Flächen, packt sie (große zuerst) und liefert die Modell-Daten fürs Spiel."""
    jobs = []
    for m in Model.ALL.values():
        for b in m.bones.values():
            for c in b.cubes:
                c['uv'] = {}
                for k, (o, u, v, fw, fh) in faces(c).items():
                    if k in c['skip'] or min(fw, fh) <= 0: continue
                    w, h = max(1, round(fw * c['D'])), max(1, round(fh * c['D'])); q = F(w, h, k, c['seed'] + FACES.index(k) * 17); q.size = c['s']; q.w0 = max(1, round(c['s'][0] * c['D'])); c['mat'](q)
                    if q.a.max() == 0: continue
                    jobs.append((h, w, c, k, q.rgba(), q.g))
    for h, w, c, k, px, gl in sorted(jobs, key=lambda j: (-j[0], -j[1])): c['uv'][k] = atlas.put(px, gl)
    r2 = lambda t: [round(float(v), 3) for v in t]
    return {m.name: [dict(n=b.name, p=b.parent, o=r2(b.pivot), r=r2(b.rot), c=[dict(p=r2(c['p']), s=r2(c['s']), r=r2(c['rot']), o=r2(c['pivot']), f=[list(map(int, c['uv'][k])) if k in c['uv'] else None for k in FACES]) for c in b.cubes]) for b in m.bones.values()] for m in Model.ALL.values()}

# ------------------------------------------------------------ Vorschau
def quads(m, atlas, pose=None, mirror=False, T=np.eye(4)):
    """Flächen eines Modells: (o, u, v, Bild, Schein). pose: Gelenk -> Zusatz-Drehung."""
    out = []; mats = {}
    for b in m.bones.values():
        A = np.eye(4); r = np.array(b.rot, float) + np.array((pose or {}).get(b.name, (0, 0, 0)), float); R = rotm(r); p = np.array(b.pivot, float); A[:3, :3] = R; A[:3, 3] = p - R @ p; mats[b.name] = (mats[b.parent] if b.parent else T) @ A
        for c in b.cubes:
            R = rotm(c['rot']); p = np.array(c['pivot'], float); B = np.eye(4); B[:3, :3] = R; B[:3, 3] = p - R @ p; M = mats[b.name] @ B
            for k, (o, u, v, _, _) in faces(c).items():
                if k not in c['uv']: continue
                x, y, w, h, g = c['uv'][k]; out.append((M @ np.array([*o, 1.]), M[:3, :3] @ np.array(u, float), M[:3, :3] @ np.array(v, float), atlas.img[y:y + h, x:x + w], atlas.glow[y:y + h, x:x + w] if g else None))
    if mirror:
        S = np.diag([-1., 1, 1, 1]); out += [(S @ o, S[:3, :3] @ u, S[:3, :3] @ v, a, g) for o, u, v, a, g in list(out)]
    return out
SKIN = [(-4, 24, -4, 8, 8, 8, 0, 0, 32, 0), (-4, 12, -2, 8, 12, 4, 16, 16, 16, 32), (-8, 12, -2, 4, 12, 4, 40, 16, 40, 32), (4, 12, -2, 4, 12, 4, 32, 48, 48, 48), (-4, 0, -2, 4, 12, 4, 0, 16, 0, 32), (0, 0, -2, 4, 12, 4, 16, 48, 0, 48)]
def person(path, parts=range(6)):
    s = np.asarray(Image.open(path).convert('RGBA')); out = []
    for i in parts:
        x, y, z, w, h, d, u0, v0, u1, v1 = SKIN[i]
        for e, u, v in ((0, u0, v0), (.5 if i == 0 else .25, u1, v1)):
            c = dict(p=(x - e, y - e, z - e), s=(w + 2 * e, h + 2 * e, d + 2 * e)); uv = {'south': (u + d, v + d, w, h), 'north': (u + 2 * d + w, v + d, w, h), 'west': (u, v + d, d, h), 'east': (u + d + w, v + d, d, h), 'up': (u + d, v, w, d), 'down': (u + d + w, v, w, d)}
            for k, (o, a, b, _, _) in faces(c).items(): X, Y, W, H = uv[k]; out.append((np.array([*o, 1.]), np.array(a, float), np.array(b, float), s[Y:Y + H, X:X + W], None))
    return out
L0, L1 = (np.array(v, float) / np.linalg.norm(v) for v in ((.2, 1, .7), (-.2, 1, -.7)))
def render(qs, yaw, pitch, center, scale, W, H, bg=(42, 40, 56), ss=2):
    W *= ss; H *= ss; scale *= ss; R = rotm((pitch, 0, 0)) @ rotm((0, yaw, 0)); img = np.zeros((H, W, 3)); img[:] = bg; Z = np.full((H, W), -1e9); late = []
    for o, u, v, tx, gl in qs:
        O = R @ (o[:3] - np.array(center, float)); U, V = R @ u, R @ v; a, b, c, d = U[0], -U[1], V[0], -V[1]; det = (a * d - b * c) * scale * scale
        if abs(det) < .5: continue
        ox, oy = W / 2 + O[0] * scale, H / 2 - O[1] * scale; a, b, c, d = a * scale, b * scale, c * scale, d * scale; xs = (ox, ox + a, ox + c, ox + a + c); ys = (oy, oy + b, oy + d, oy + b + d)
        x0, x1, y0, y1 = max(0, int(min(xs))), min(W, int(max(xs)) + 2), max(0, int(min(ys))), min(H, int(max(ys)) + 2)
        if x1 <= x0 or y1 <= y0: continue
        yy, xx = np.mgrid[y0:y1, x0:x1]; px, py = xx + .5 - ox, yy + .5 - oy; s, t = (px * d - py * c) / det, (py * a - px * b) / det; m = (s >= 0) & (s < 1) & (t >= 0) & (t < 1); z = O[2] + s * U[2] + t * V[2]
        h, w = tx.shape[:2]; T = tx[np.clip((t * h).astype(int), 0, h - 1), np.clip((s * w).astype(int), 0, w - 1)]; m &= (T[..., 3] > 25) & (z > Z[y0:y1, x0:x1])
        if not m.any(): continue
        n = np.cross(v, u); n = n / np.linalg.norm(n); n = n if (R @ n)[2] > 0 else -n; l = min(1, .4 + .6 * max(0, n @ L0) + .6 * max(0, n @ L1)); col = T[..., :3] * l
        if gl is not None: G = gl[np.clip((t * h).astype(int), 0, h - 1), np.clip((s * w).astype(int), 0, w - 1)]; k = G[..., 3:] / 255.; col = col * (1 - k) + G[..., :3] * k
        img[y0:y1, x0:x1][m] = col[m]; Z[y0:y1, x0:x1][m] = z[m]
    return Image.fromarray(img.clip(0, 255).astype('uint8')).resize((W // ss, H // ss), Image.LANCZOS)
