"""Mitgelieferte Himmel-Bilder (alles selbst berechnet). python3 tools/sky/make.py"""
import numpy as np, os
from PIL import Image
W, H = 1536, 768; OUT = os.path.join(os.path.dirname(__file__), '../../src/main/resources/assets/pvputils/textures/sky')
yy, xx = np.mgrid[0:H, 0:W]; az = (xx + .5) / W * 2 * np.pi; el = np.pi / 2 - (yy + .5) / H * np.pi
X, Y, Z = np.cos(az) * np.cos(el), np.sin(el), np.sin(az) * np.cos(el)

def noise3(p, seed):
    """weiches Rauschen auf der Kugel, dadurch ohne Naht"""
    r = np.random.RandomState(seed); T = r.rand(32, 32, 32).astype(np.float32); i = np.floor(p).astype(int); f = p - i; f = f * f * (3 - 2 * f); o = 0
    for a in (0, 1):
        for b in (0, 1):
            for c in (0, 1): o = o + T[(i[0] + a) & 31, (i[1] + b) & 31, (i[2] + c) & 31] * (f[0] if a else 1 - f[0]) * (f[1] if b else 1 - f[1]) * (f[2] if c else 1 - f[2])
    return o
def fbm(s, seed, n=6, warp=0, P=None):
    p = np.array(P if P is not None else [X, Y, Z]) * s + 11.3
    if warp: p = p + warp * np.array([noise3(p * .9 + k * 5, seed + 50 + k) - .5 for k in range(3)])
    o = 0; a = .5; t = 0
    for k in range(n): o = o + a * noise3(p, seed + k); t += a; p = p * 2.03 + 3.1; a *= .52
    return o / t
def ss(a, b, v): t = np.clip((v - a) / (b - a), 0, 1); return t * t * (3 - 2 * t)
def mix(a, b, t): return a + (b - a) * t[..., None]
def col(h): return np.array([int(h[i:i + 2], 16) / 255 for i in (0, 2, 4)])
def ramp(t, stops):
    o = np.zeros(t.shape + (3,)); xs = [s[0] for s in stops]; cs = np.array([col(s[1]) for s in stops])
    for j in range(3): o[..., j] = np.interp(t, xs, cs[:, j])
    return o
def stars(img, n, seed, big=.02, dim=1):
    r = np.random.RandomState(seed)
    for _ in range(n):
        y = r.rand() * 2 - 1; e = np.arcsin(y); px, py = r.rand() * W, (np.pi / 2 - e) / np.pi * H; b = r.rand() ** 4; s = .55 + b * (2.2 if r.rand() < big * 8 else .7); c = [np.array([1, 1, 1]), np.array([.78, .87, 1]), np.array([1, .88, .72])][r.randint(3)]
        k = 5; sx = max(.2, np.cos(e)); x0, y0 = int(px), int(py); w = int(min(40, k / sx)) + 1
        ys = np.arange(max(0, y0 - k), min(H, y0 + k + 1)); xs = np.arange(x0 - w, x0 + w + 1); g = np.exp(-(((ys - py)[:, None]) ** 2 + ((xs - px)[None] * sx) ** 2) / (2 * s * s * .5)) * (.35 + .65 * b) * dim
        img[ys[:, None], xs[None] % W] += g[..., None] * c
    return img
def save(n, o, colors=0):
    o = np.clip(o, 0, 1); d = np.random.RandomState(1).rand(H, W, 1) - .5; im = Image.fromarray(np.uint8(np.clip(o * 255 + d, 0, 255)))
    im.save(f'{OUT}/{n}.jpg', quality=91, subsampling=0); print(n, os.path.getsize(f'{OUT}/{n}.jpg') // 1024, 'KB')

def cloudplane(seed, s, cover, sun):
    """Wolkenschicht in fester Höhe: wird zum Horizont hin perspektivisch flacher"""
    e = np.maximum(Y, .015); P = [X / e * s, np.zeros_like(X) + seed, Z / e * s]; far = ss(.0, .16, Y); d = fbm(1, seed, 6, 1.1, P); d2 = fbm(1, seed, 5, 1.1, [P[0] - sun[0] * .16, P[1], P[2] - sun[2] * .16]); a = ss(cover, cover + .20, d) * far; light = np.clip(.62 + (d - d2) * 3.2, 0, 1.1); return a, light

def tag():
    t = ss(-.02, 1, Y) ** .6; o = ramp(t, [(0, 'cfe6f5'), (.25, '9fcdf0'), (.6, '4d95dd'), (1, '1f5fb8')]); s = np.array([.55, .50, .67]); s = s / np.linalg.norm(s); m = X * s[0] + Y * s[1] + Z * s[2]
    o += (np.exp((m - 1) * 26) * .55)[..., None] * col('fff3d0'); o = np.where((m > .9993)[..., None], 1.0, o); a, l = cloudplane(4, .85, .50, s); c = mix(col('a9bdd3')[None, None], col('ffffff')[None, None], np.clip(l, 0, 1)); o = mix(o, c, a * .95); a, l = cloudplane(9, .35, .56, s); o = mix(o, np.ones(3)[None, None] * 1.0, a * .30)
    return o * (1 - .45 * ss(0, -.5, Y))[..., None]
def abend():
    t = ss(-.02, 1, Y) ** .55; o = ramp(t, [(0, 'ffb35c'), (.16, 'ff7a4a'), (.36, 'd6527a'), (.62, '6a3a8e'), (1, '1d1c4c')]); s = np.array([-.985, .06, .16]); s = s / np.linalg.norm(s); m = X * s[0] + Y * s[1] + Z * s[2]
    o = o * (.62 + .38 * ss(-1, 1, m))[..., None] + (np.exp((m - 1) * 9) * .55)[..., None] * col('ffc25a') + (np.exp((m - 1) * 90) * .6)[..., None] * col('fff0b8'); a, l = cloudplane(21, .75, .46, s); warm = ss(-.3, 1, m); c = mix(col('4a2c5e')[None, None], (mix(col('e0607a')[None, None], col('ffc27a')[None, None], warm)), np.clip(l * .95, 0, 1)); o = mix(o, c, a * .92)
    st = stars(np.zeros((H, W, 3)), 900, 3, dim=.7); o += st * (ss(.35, .8, Y) * (1 - a))[..., None]; return o * (1 - .5 * ss(0, -.5, Y))[..., None]
def galaxie():
    n = np.array([.45, .62, -.64]); n = n / np.linalg.norm(n); b = X * n[0] + Y * n[1] + Z * n[2]; w = fbm(2.2, 31, 6, 1.4); band = np.exp(-((b + (w - .5) * .30) / .20) ** 2); u = fbm(3.6, 41, 6, 2.2); q = fbm(1.6, 61, 5, 1.2); dust = ss(.50, .68, fbm(4.6, 71, 6, 1.6)) * np.exp(-(b / .13) ** 2)
    o = np.zeros((H, W, 3)) + col('050714'); o += (ss(.42, .85, q) * .16)[..., None] * col('3a56c8'); o += (band * (.20 + .75 * u))[..., None] * mix(col('6a4bd8')[None, None], col('ff9ad0')[None, None], ss(.40, .66, q)) * .85; o += (np.exp(-(b / .09) ** 2) * u * .55)[..., None] * col('ffe3c4'); o += (ss(.55, .78, u) * np.exp(-(b / .34) ** 2) * .34)[..., None] * col('38b8ff'); o *= (1 - .72 * dust)[..., None]
    return stars(o, 5200, 7)
def nebel():
    w = fbm(1.7, 131, 6, 2.0); u = fbm(3.4, 141, 6, 2.6); q = fbm(1.1, 151, 4, 1); d = ss(.46, .74, w); o = np.zeros((H, W, 3)) + col('07030a'); o += (d * (.35 + .8 * u))[..., None] * mix(col('8a1030')[None, None], col('ff6a3a')[None, None], ss(.45, .72, u)); o += (ss(.60, .80, u) * d * .6)[..., None] * col('ffd9a0'); o += (ss(.52, .74, q) * .28)[..., None] * col('5a2ac0'); o *= (1 - .65 * ss(.55, .72, fbm(5, 161, 6, 1.4)) * d)[..., None]
    return stars(o, 4600, 17)
def vapor():
    t = ss(-.02, .95, Y) ** .6; o = ramp(t, [(0, 'ff8ad0'), (.22, 'e05ad8'), (.5, '7a3ae0'), (1, '1a1050')]); st = stars(np.zeros((H, W, 3)), 2200, 27); o += st * ss(.18, .6, Y)[..., None]
    a0 = 0.0; da = (az - np.pi + np.pi) % (2 * np.pi); da = np.minimum(da, 2 * np.pi - da) * np.cos(el); r = np.hypot(da, el - .30); inside = ss(.262, .256, r); v = np.clip((el - .04) / .52, 0, 1); c = ramp(v, [(0, 'ff3a9a'), (.5, 'ff8a5a'), (1, 'ffe66a')]); stripes = np.where(el < .30, ((el - .04) * 15) % 1 > (.20 + (.30 - el) * 1.5), True); o += (np.exp(-r * 4.2) * .38)[..., None] * col('ff7ab0'); o = mix(o, c, inside * stripes)
    ridge = .055 + .085 * np.interp(az, np.linspace(0, 2 * np.pi, 97), np.append(np.random.RandomState(9).rand(96), np.random.RandomState(9).rand(1))) ** 1.2 * ss(.22, .8, np.minimum(az, 2 * np.pi - az)); m = ss(ridge, ridge - .004, el); o = mix(o, np.broadcast_to(col('2a0f58'), o.shape), m); o += (np.exp(-np.abs(el - ridge) * 260) * .7)[..., None] * col('5af0ff'); return np.where((el < 0)[..., None], col('1c0a40') * (1 + .4 * el)[..., None], o)

for n, f in dict(tag=tag, abend=abend, galaxie=galaxie, nebel=nebel, vapor=vapor).items(): save(n, f())
