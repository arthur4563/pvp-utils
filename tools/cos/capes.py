"""Umhänge: Bild in der Minecraft-Vorlage (64x32, 8-fach) und eine Schein-Ebene, die im Spiel pulsiert."""
from lib import *
from PIL import ImageDraw, ImageFilter
W, H = 320, 512
def fbm(o=5, seed=0, sx=1.0, sy=1.0):
    a = np.zeros((H, W)); k = 0
    for i in range(o): n = noise(W, H, seed * 77 + i, 150 / 2 ** i * sx, 150 / 2 ** i * sy); a += n / 1.9 ** i; k += 1 / 1.9 ** i
    return a / k
def grad(*cs):
    y = np.linspace(0, len(cs) - 1, H); i = np.minimum(y.astype(int), len(cs) - 2); f = (y - i)[:, None]; c = np.array([rgb(v) for v in cs]); return np.repeat((c[i] * (1 - f) + c[i + 1] * f)[:, None], W, 1)
def layer(f): l = Image.new('L', (W * 2, H * 2), 0); f(ImageDraw.Draw(l)); return np.asarray(l.resize((W, H), Image.LANCZOS)) / 255.
def blur(a, r): return np.asarray(Image.fromarray((np.clip(a, 0, 1) * 255).astype('uint8')).filter(ImageFilter.GaussianBlur(r))) / 255.
def over(a, m, c): m = m[..., None]; return a * (1 - m) + (rgb(c) if isinstance(c, int) else c) * m
def P(pts): return [(x * 2, y * 2) for x, y in pts]
def fabric(a, s=1): # leichte Falten, dunkler Rand
    x = np.linspace(0, 1, W)[None]; y = np.linspace(0, 1, H)[:, None]; f = 1 + .07 * s * np.sin(x * 19 + np.sin(y * 3) * 1.4) * (.3 + y) - .16 * (np.abs(x - .5) * 2) ** 6; return a * f[..., None]
def frame(a, c, w=9, inset=0): m = layer(lambda d: d.rectangle((inset * 2, inset * 2, (W - inset) * 2 - 1, (H - inset) * 2 - 1), outline=255, width=w * 2)); return over(a, m, c)
yy, xx = np.mgrid[0:H, 0:W].astype(float)
def voronoi(n, seed):
    r = np.random.RandomState(seed); p = np.c_[r.rand(n) * W * 1.2 - W * .1, r.rand(n) * H * 1.2 - H * .1]; d = np.sort(np.stack([np.hypot(xx - a, yy - b) for a, b in p]), 0); return d[1] - d[0], np.argsort(np.stack([np.hypot(xx - a, yy - b) for a, b in p]), 0)[0]
Z = np.zeros((H, W)); C = {}
def nebula():
    n, m, k = fbm(5, 1), fbm(5, 2), fbm(3, 5); a = grad(0x080618, 0x120A2C, 0x070512); a += np.clip(n - .47, 0, 1)[..., None] * 3.6 * rgb(0xB048E8) + np.clip(m - .5, 0, 1)[..., None] * 3.6 * rgb(0x2C7CF0) + np.clip(k - .66, 0, 1)[..., None] * 3 * rgb(0xFF9AD8); r = np.random.RandomState(3); s = np.zeros((H, W))
    for _ in range(170): x, y = r.randint(2, W - 2), r.randint(2, H - 2); s[y, x] = r.uniform(.5, 1); 
    for _ in range(9): x, y = r.randint(12, W - 12), r.randint(12, H - 12); s[y, x - 7:x + 8] = np.maximum(s[y, x - 7:x + 8], np.linspace(-1, 1, 15).__abs__().__rsub__(1)); s[y - 7:y + 8, x] = np.maximum(s[y - 7:y + 8, x], np.linspace(-1, 1, 15).__abs__().__rsub__(1))
    s = np.clip(s + blur(s, 2) * 2.4, 0, 1); return over(a, s * .55, 0xFFFFFF), np.dstack([np.full((H, W, 3), 255.), s * 255])
def magma(c0=0x17131C, c1=0xFF6A1E, c2=0xFFD25A, seed=4):
    d, i = voronoi(34, seed); w = fbm(4, 8); d = d + (w - .5) * 16; core = np.clip(1 - np.abs(d) / 5, 0, 1); halo = blur(np.clip(1 - np.abs(d) / 8, 0, 1), 9); a = grad(c0, 0x0C0A10) * (.75 + .5 * noise(W, H, 6, 7, 7)[..., None]) * (.85 + .3 * ((i * 37 % 11) / 11.))[..., None]; hot = np.clip(yy / H * 1.25, .25, 1)
    a = over(a, core * hot * .55, c1); g = over(np.full((H, W, 3), 1.) * rgb(c1), core ** 3, c2); return a, np.dstack([g, np.clip(core + halo * .6, 0, 1) * hot * 255])
def aurora():
    a = grad(0x050B1E, 0x0A1A36, 0x0B2A3E, 0x07121E); g = np.zeros((H, W, 3)); al = np.zeros((H, W))
    for k, (c, y0, h) in enumerate(((0x3CFFB0, 250, 150), (0x36C8FF, 190, 130), (0xA05CFF, 140, 120))):
        b = y0 + 34 * np.sin(xx / 46 + k * 2) + 16 * np.sin(xx / 19 + k); t = (b - yy) / h; m = np.clip(t, 0, 1) * 0 + np.where(t < 0, np.exp(-(t * 9) ** 2), np.exp(-t * 2.1) * (t < 3)); m *= .55 + .45 * np.sin(xx / 5. + 5 * np.sin(xx / 31 + k)) ** 2; g = g * (1 - m[..., None]) + rgb(c) * m[..., None]; al = np.maximum(al, m)
    s = (np.random.RandomState(2).rand(H, W) > .9985) * (yy < 300); a = over(a, s * 1., 0xFFFFFF); m1 = layer(lambda d: d.polygon(P([(0, 400), (50, 352), (92, 388), (150, 318), (206, 380), (250, 344), (320, 396), (320, 512), (0, 512)]), fill=255)); m2 = layer(lambda d: d.polygon(P([(0, 450), (70, 408), (128, 446), (210, 396), (320, 452), (320, 512), (0, 512)]), fill=255)); a = over(a, al * .35, 0x3CFFB0); al = al * (1 - m1)
    a = over(over(a, m1, 0x081420), m2, 0x040A12); return a, np.dstack([np.where(al[..., None] > .01, g / np.maximum(al, .01)[..., None], 0).clip(0, 255), al * 210])
def sakura():
    a = grad(0x1B1626, 0x2A1A30, 0x18121F); r = np.random.RandomState(5); br = 0x5A3A40
    for p, w in (([(330, 60), (250, 96), (190, 92), (120, 134), (60, 128)], 12), ([(210, 94), (176, 150), (120, 190), (96, 240)], 8), ([(120, 134), (84, 168)], 5), ([(270, 86), (262, 140), (228, 184)], 6)): a = over(a, layer(lambda d: d.line(P(p), fill=255, width=w * 2, joint='curve')), br); a = over(a, layer(lambda d: d.line(P([(x - 1, y - 2) for x, y in p]), fill=150, width=max(2, w // 2), joint='curve')), 0x8A5E60)
    def bl(x, y, q, c, rot):
        nonlocal a
        for k in range(5): t = rot + k * 1.2566; a = over(a, layer(lambda d: d.ellipse(P([(x + math.cos(t) * q * .62 - q * .46, y + math.sin(t) * q * .62 - q * .46), (x + math.cos(t) * q * .62 + q * .46, y + math.sin(t) * q * .62 + q * .46)]), fill=255)), c if k % 2 else (rgb(c) * .93))
        a = over(a, layer(lambda d: d.ellipse(P([(x - q * .2, y - q * .2), (x + q * .2, y + q * .2)]), fill=255)), 0xD8447A)
    for x, y in ((60, 126), (88, 142), (120, 128), (150, 112), (98, 238), (112, 200), (176, 148), (196, 92), (228, 182), (262, 138), (250, 92), (84, 166), (138, 178), (214, 112), (290, 74)): bl(x + r.randint(-6, 7), y + r.randint(-6, 7), r.uniform(13, 21), (0xFFC4DC, 0xFFDCEA, 0xFF9EC4)[r.randint(3)], r.rand() * 6)
    for _ in range(20): x, y, q, t = r.uniform(10, 310), r.uniform(250, 500), r.uniform(5, 9), r.rand() * 6; a = over(a, layer(lambda d: d.polygon(P([(x + math.cos(t) * q, y + math.sin(t) * q), (x + math.cos(t + 1.6) * q * .5, y + math.sin(t + 1.6) * q * .5), (x - math.cos(t) * q * .8, y - math.sin(t) * q * .8), (x + math.cos(t - 1.6) * q * .5, y + math.sin(t - 1.6) * q * .5)]), fill=230)), 0xFFB4D2)
    return a, None
def deco():
    a = grad(0x16151C, 0x0D0C12); g = 0xD9AE52
    def f(d):
        for k in range(9): r = 40 + k * 26; d.arc((320 - r * 2, 1030 - r * 2, 320 + r * 2, 1030 + r * 2), 180, 360, fill=255, width=5 if k % 2 else 9)
        for k in range(-7, 8): d.line((320 + k * 9, 960, 320 + k * 62, 470), fill=255, width=4)
        for k in range(4): q = 88 - k * 20; d.polygon([(320, 270 - q * 2), (320 + q * 1.3, 270), (320, 270 + q * 2), (320 - q * 1.3, 270)], outline=255, width=9 if k == 0 else 5)
        for s in (-1, 1): d.line([(320 + s * 300, 60), (320 + s * 170, 60), (320 + s * 130, 130)], fill=255, width=6); d.line([(320 + s * 300, 90), (320 + s * 190, 90), (320 + s * 150, 160)], fill=255, width=4)
    m = layer(f); a = over(a, m, g); a = over(a, m * (fbm(3, 3) > .55) * .5, 0xFFE9A8); return frame(frame(a, g, 7, 5), g, 2, 18), None
def ronin():
    a = grad(0xEDE3CF, 0xE2D3B8) * (.96 + .07 * noise(W, H, 4, 3, 3)[..., None]); a = over(a, layer(lambda d: d.ellipse((130, 130, 510, 510), fill=255)) * (.93 + .07 * (fbm(4, 9) > .42)), 0xC2202E)
    for j in range(13):
        for i in range(-1, 9):
            cx, cy = i * 80 + (j % 2) * 40, 660 + j * 30; col = 0x1D3A5E
            for q, c in ((40, 0xEDE3CF), (36, col), (26, 0xEDE3CF), (22, col), (12, 0xEDE3CF), (8, col)): a = over(a, layer(lambda d: d.pieslice((cx - q * 1, cy - q * 1, cx + q * 1, cy + q * 1), 180, 360, fill=255)), c) if cy - q < 1024 else a
    m = layer(lambda d: [d.line([(480, 650), (466, 540), (430, 420), (470, 300), (420, 180)], fill=255, width=16, joint='curve'), d.line([(450, 330), (540, 260), (600, 262)], fill=255, width=9, joint='curve'), d.line([(434, 230), (370, 170)], fill=255, width=7)]); a = over(a, m, 0x1A1820)
    for x, y in ((420, 170), (600, 256), (370, 164), (540, 262), (470, 296)): a = over(a, layer(lambda d: d.ellipse((x - 46, y - 18, x + 46, y + 16), fill=255)), 0x24303A)
    return a, None
def frost():
    a = grad(0x0E2348, 0x17407A, 0x0D2A54); d, i = voronoi(60, 12); e = np.minimum(np.minimum(xx, W - xx), np.minimum(yy, H - yy)); k = np.clip(1 - e / 95 + (fbm(4, 2) - .5) * 1.1, 0, 1); a = a * (1 + .25 * ((i * 53 % 17) / 17. - .5))[..., None]; a = over(a, k * .6, 0xBFE6FF); a = over(a, np.clip(1 - d / 2.2, 0, 1) * (.15 + .6 * k), 0xF2FBFF)
    def fl(dr):
        def s(x, y, q, w):
            for n in range(6):
                t = n * math.pi / 3 + .52; ex, ey = x + math.cos(t) * q, y + math.sin(t) * q; dr.line((x, y, ex, ey), fill=255, width=w)
                for f, l in ((.38, .3), (.6, .26), (.8, .16)):
                    px, py = x + math.cos(t) * q * f, y + math.sin(t) * q * f
                    for u in (-1, 1): dr.line((px, py, px + math.cos(t + u * 1.05) * q * l, py + math.sin(t + u * 1.05) * q * l), fill=255, width=max(3, w - 4))
            dr.regular_polygon((x, y, q * .17), 6, fill=255)
        s(320, 420, 210, 12); s(170, 800, 84, 7); s(470, 820, 100, 7)
    m = layer(fl); a = over(a, m, 0xF4FBFF); return a, np.dstack([np.full((H, W, 3), 1.) * rgb(0xA8E4FF), np.clip(blur(m, 8) * 1.2 + m * .5, 0, 1) * 200])
def carbon():
    c = ((xx // 8 + yy // 8) % 4); a = np.full((H, W, 3), 1.) * rgb(0x1B1D25); a *= np.where((c < 2), 1.25, .8)[..., None] * (1 + .12 * (((xx + yy) % 8) < 4))[..., None]; m = layer(lambda d: d.polygon(P([(182, 0), (262, 0), (138, 512), (58, 512)]), fill=255)); n = layer(lambda d: [d.polygon(P([(280, 0), (292, 0), (168, 512), (156, 512)]), fill=255), d.polygon(P([(160, 0), (166, 0), (42, 512), (36, 512)]), fill=255)]); a = over(a, m, grad(0x9A6BFF, 0x5B2FD0)); a = over(a, n, 0xD9CCFF)
    def hx_(d): d.regular_polygon((320, 440, 96), 6, rotation=30, outline=255, width=12); d.regular_polygon((320, 440, 56), 6, rotation=30, fill=255)
    h = layer(hx_); a = over(a, blur(layer(lambda d: d.regular_polygon((320, 440, 112), 6, rotation=30, fill=255)), 1), 0x14151C); a = over(a, h, 0xEDE6FF); return a, np.dstack([np.full((H, W, 3), 1.) * rgb(0xB79CFF), np.clip(h * .8 + n * .8 + blur(h + n, 6), 0, 1) * 220])
def royal():
    a = grad(0x8E1430, 0x5A0A20) * (.92 + .16 * fbm(5, 6)[..., None]); g = 0xE2B552
    def lily(d, x, y, s): d.ellipse((x - 5 * s, y - 20 * s, x + 5 * s, y + 6 * s), fill=255); [d.arc((x + u * 11 * s - 9 * s, y - 12 * s, x + u * 11 * s + 9 * s, y + 8 * s), 160 if u > 0 else 180, 380 if u > 0 else 380, fill=255, width=int(5 * s)) for u in (-1, 1)]; d.rectangle((x - 13 * s, y + 4 * s, x + 13 * s, y + 8 * s), fill=255); d.polygon([(x - 5 * s, y + 9 * s), (x + 5 * s, y + 9 * s), (x, y + 21 * s)], fill=255)
    m = layer(lambda d: [lily(d, 80 + i * 120 + (j % 2) * 60, 250 + j * 110, 1.25) for j in range(7) for i in range(-1, 6)]); a = over(a, m * .9, 0xC8923C); e = layer(lambda d: d.rectangle((0, 0, 640, 150), fill=255)); a = over(a, e, 0xF1ECE2); r = np.random.RandomState(1)
    a = over(a, layer(lambda d: [d.polygon([(x, y), (x + 9, y + 26), (x, y + 20), (x - 9, y + 26)], fill=255) for x, y in ((50 + i * 90 + (j % 2) * 45, 18 + j * 56) for j in range(2) for i in range(7))]), 0x1E1A20); a = over(a, layer(lambda d: d.rectangle((0, 146, 640, 160), fill=255)), g); return frame(a, g, 8), None
def dusk():
    a = grad(0x1C1740, 0x4A2A6E, 0xB8486E, 0xFF9A5A, 0xFFD08A); a = over(a, blur(layer(lambda d: d.ellipse((210, 330, 430, 550), fill=255)), 14) * .7, 0xFFE0A8); a = over(a, layer(lambda d: d.ellipse((235, 355, 405, 525), fill=255)), 0xFFF2CC); r = np.random.RandomState(8); s = (r.rand(H, W) > .9975) * (yy < 120); a = over(a, s * .9, 0xFFFFFF)
    for k, (c, b, amp) in enumerate(((0x8E3A68, 300, 60), (0x5E2A5C, 350, 54), (0x361C48, 402, 46), (0x180E2A, 450, 30))): ln = b - amp * (noise(W, 1, 40 + k, 60 - k * 8, 1)[0] * 1.6 - .5) - 8 * noise(W, 1, 60 + k, 9, 1)[0]; a = over(a, np.clip(yy - ln[None], 0, 1), c)
    t = layer(lambda d: [d.polygon([(x, 960 - h), (x + h * .26, 960), (x - h * .26, 960)], fill=255) for x, h in ((40, 130), (90, 90), (140, 150), (560, 140), (500, 96), (610, 110))] + [d.rectangle((0, 955, 640, 1024), fill=255)]); return over(a, t, 0x0C0818), None
def kumpel(): a = grad(0x2B2350, 0x171130); d, i = voronoi(26, 3); a = a * (1 + .3 * ((i * 53 % 17) / 17. - .5))[..., None]; return frame(frame(a, 0xD9AE52, 8, 4), 0xD9AE52, 2, 16), None
ALL = dict(nebula=nebula, magma=magma, aurora=aurora, sakura=sakura, deco=deco, ronin=ronin, frost=frost, carbon=carbon, royal=royal, dusk=dusk, void=lambda: magma(0x120E1E, 0x9A4CFF, 0xE9CCFF, 21), kumpel=kumpel)
# ------------------------------------------------------------ Zweites Paket
def lines(d, pts, w): d.line(P(pts), fill=255, width=int(w * 2), joint='curve'); [d.ellipse((x * 2 - w, y * 2 - w, x * 2 + w, y * 2 + w), fill=255) for x, y in pts]
def poly_(a, pts, c, al=1.): return over(a, layer(lambda d: d.polygon(P(pts), fill=255)) * al, c)
def curve(pts, n=16):
    """Weiche Linie durch die Punkte (Catmull-Rom)."""
    p = [np.array(v, float) for v in pts]; p = [2 * p[0] - p[1]] + p + [2 * p[-1] - p[-2]]; o = []
    for i in range(1, len(p) - 2):
        for k in range(n): t = k / n; o.append(tuple(.5 * (2 * p[i] + (p[i + 1] - p[i - 1]) * t + (2 * p[i - 1] - 5 * p[i] + 4 * p[i + 1] - p[i + 2]) * t * t + (3 * p[i] - p[i - 1] - 3 * p[i + 1] + p[i + 2]) * t ** 3)))
    return o + [tuple(p[-2])]
def diamant():
    a = grad(0x0C1230, 0x141C46, 0x0A0F28); u, v = xx / 32, yy / 46; i, j = np.floor(u + v), np.floor(u - v); f1, f2 = (u + v) % 1, (u - v) % 1; a *= (1 + .28 * (((i * 7 + j * 13) % 5) / 5 - .4))[..., None]; a = over(a, ((f1 < .035) | (f2 < .035)) * .30, 0x5C78C8); g = np.zeros((H, W, 3)); m = np.zeros((H, W)); X, Y = 160, 214
    T, G, B = [(-46, -72), (0, -72), (46, -72)], [(-104, -26), (-54, -26), (0, -26), (54, -26), (104, -26)], (0, 112)
    F_ = [((T[0], G[0], G[1]), 0x9CEBFA), ((T[0], G[1], T[1]), 0x52C8E8), ((G[1], T[1], G[2]), 0xC8F7FF), ((T[1], G[2], G[3]), 0x7ADCF2), ((T[1], G[3], T[2]), 0xE4FCFF), ((T[2], G[3], G[4]), 0x58C2E4), ((G[0], G[1], B), 0x2E8FC8), ((G[1], G[2], B), 0x8CE6F8), ((G[2], G[3], B), 0x4CB4E0), ((G[3], G[4], B), 0x1F6CAC)]
    halo = layer(lambda d: d.ellipse(P([(X - 130, Y - 120), (X + 130, Y + 130)]), fill=255)); a = over(a, blur(halo, 34) * .38, 0x3CA8F0)
    for t, c in F_: q = [(X + x, Y + y) for x, y in t]; k = layer(lambda d: d.polygon(P(q), fill=255)); a = over(a, k, c); m = np.maximum(m, k)
    e = layer(lambda d: [d.line(P([(X + x, Y + y) for x, y in t] + [(X + t[0][0], Y + t[0][1])]), fill=255, width=4, joint='curve') for t, _ in F_]); a = over(a, e * .85, 0xF4FEFF)
    sp = lambda d: [d.polygon(P([(x, y - q), (x + q * .16, y - q * .16), (x + q, y), (x + q * .16, y + q * .16), (x, y + q), (x - q * .16, y + q * .16), (x - q, y), (x - q * .16, y - q * .16)]), fill=255) for x, y, q in ((118, 150, 26), (236, 196, 16), (90, 300, 12), (246, 116, 11), (190, 350, 15), (70, 96, 9), (262, 380, 10), (54, 420, 13), (170, 450, 9))]
    s = layer(sp); a = over(a, s, 0xFFFFFF); a = frame(a, 0xBFD0F0, 5, 6); return a, np.dstack([np.full((H, W, 3), 1.) * rgb(0xBFF4FF), np.clip(blur(s, 5) * 1.6 + s + e * .35, 0, 1) * 220])
def welle():
    a = grad(0xF2E3C2, 0xEBD3A8, 0xE6C898) * (.97 + .05 * noise(W, H, 4, 3, 3)[..., None]); a = over(a, layer(lambda d: d.ellipse(P([(168, 40), (278, 150)]), fill=255)), 0xD8432E)
    a = poly_(a, [(60, 262), (112, 196), (128, 190), (146, 200), (206, 262)], 0x7C90A8); a = poly_(a, [(94, 219), (112, 196), (128, 190), (146, 200), (164, 218), (148, 212), (138, 224), (126, 211), (112, 224), (106, 214)], 0xF6F1E4)
    N, M, L_, F0 = 0x16345E, 0x24588E, 0x5C9AC4, 0xF8F4E8
    def body(a, crest, base, c, stripes, foam):
        o = curve(crest); a = poly_(a, o + base, c); mk = layer(lambda d: d.polygon(P(o + base), fill=255))
        for k in range(1, stripes + 1): a = over(a, layer(lambda d: d.line(P([(x + k * 5, y + k * 17) for x, y in o]), fill=255, width=11 if k % 2 else 6, joint='curve')) * mk, L_ if k % 2 else F0)
        a = over(a, layer(lambda d: d.line(P(o), fill=255, width=foam, joint='curve')), F0); return a
    a = body(a, [(-10, 330), (60, 316), (140, 342), (220, 318), (330, 336)], [(330, 520), (-10, 520)], M, 4, 10)
    # große Welle: steigt links hoch und bricht nach rechts
    out = curve([(-20, 262), (4, 196), (44, 134), (104, 104), (168, 112), (214, 148), (228, 188)]); inn = curve([(228, 188), (196, 176), (160, 182), (128, 214), (118, 268), (136, 330), (190, 384), (270, 408), (340, 404)]); w = out + inn + [(340, 520), (-20, 520)]; a = poly_(a, w, N); mk = layer(lambda d: d.polygon(P(w), fill=255))
    for k, (q, c) in enumerate(((.18, L_), (.34, F0), (.5, L_), (.68, F0), (.84, L_))): ln = [(ox * (1 - q) + ix * q, oy * (1 - q) + iy * q) for (ox, oy), (ix, iy) in zip([out[int(i * (len(out) - 1) / 60)] for i in range(61)], [inn[::-1][int(len(inn) * .28 + i * (len(inn) * .72 - 1) / 60)] for i in range(61)])]; a = over(a, layer(lambda d: d.line(P(ln), fill=255, width=9 if c == L_ else 5, joint='curve')) * mk, c)
    a = over(a, layer(lambda d: d.line(P(out), fill=255, width=16, joint='curve')), F0); r = np.random.RandomState(4)
    def claws(d, seq, lo, hi):
        for x, y in seq: q = r.uniform(lo, hi); d.ellipse(P([(x - q, y - q), (x + q, y + q)]), fill=255)
    tip = [out[int(i)] for i in np.linspace(len(out) * .42, len(out) - 1, 26)]; a = over(a, layer(lambda d: claws(d, [(x + r.uniform(-3, 10), y + r.uniform(-2, 14)) for x, y in tip], 5, 11)), F0)
    for i in range(11): x, y = tip[8 + i]; a = over(a, layer(lambda d: d.line(P(curve([(x, y + 6), (x + 5, y + 20), (x - 2, y + 31 + (i % 3) * 5)])), fill=255, width=7, joint='curve')), F0)
    a = over(a, layer(lambda d: claws(d, [(r.uniform(196, 300), r.uniform(110, 260)) for _ in range(26)], 1.2, 3.4)), F0)
    a = body(a, [(-10, 430), (50, 398), (120, 424), (200, 448), (270, 420), (330, 438)], [(330, 520), (-10, 520)], M, 4, 12); a = over(a, layer(lambda d: claws(d, [(x, y - 3) for x, y in curve([(20, 408), (50, 398), (84, 408)])[::6]] + [(x, y - 2) for x, y in curve([(240, 428), (270, 420), (300, 428)])[::6]], 4, 8)), F0); return a, None
def wolf():
    a = grad(0x0A1030, 0x1A2658, 0x3A4C8C, 0x22305E); r = np.random.RandomState(6); s = np.zeros((H, W)); 
    for _ in range(120): s[r.randint(2, 330), r.randint(2, W - 2)] = r.uniform(.4, 1)
    a = over(a, np.clip(s + blur(s, 1.2) * 1.8, 0, 1), 0xE8F0FF); hal = blur(layer(lambda d: d.ellipse(P([(58, 60), (262, 264)]), fill=255)), 26); a = over(a, hal * .55, 0x9CB8F0); mo = layer(lambda d: d.ellipse(P([(72, 74), (248, 250)]), fill=255)); a = over(a, mo, 0xF1F0E2); a = over(a, mo * np.clip((fbm(4, 14) - .5) * 5, 0, .32), 0xA8B0C4)
    for k, (c, b, amp) in enumerate(((0x2A3A74, 330, 50), (0x18244E, 372, 40))): ln = b - amp * (noise(W, 1, 70 + k, 52, 1)[0] * 1.6 - .5) - 7 * noise(W, 1, 80 + k, 8, 1)[0]; a = over(a, np.clip(yy - ln[None], 0, 1), c)
    def fir(d, x, y, h): [d.polygon(P([(x, y - h + i * h * .2), (x + h * (.09 + i * .055), y - h * .62 + i * h * .2), (x - h * (.09 + i * .055), y - h * .62 + i * h * .2)]), fill=255) for i in range(4)]
    a = over(a, layer(lambda d: [fir(d, x, y, h) for x, y, h in ((14, 440, 110), (48, 452, 84), (300, 446, 120), (268, 456, 80), (84, 462, 60))]), 0x0E1838)
    rock = [(-5, 512), (-5, 470), (40, 446), (92, 418), (120, 392), (170, 380), (232, 384), (246, 402), (262, 440), (300, 468), (325, 480), (325, 512)]; a = poly_(a, rock, 0x070B1E); a = poly_(a, [(120, 392), (170, 380), (232, 384), (240, 392), (176, 390), (126, 400)], 0x2C3C70)
    # sitzender, heulender Wolf (schaut nach rechts oben)
    b = curve([(128, 392), (118, 372), (122, 340), (140, 304), (162, 276), (172, 252), (176, 236)], 10) + [(172, 214), (184, 226)] + curve([(188, 220), (200, 206), (216, 186), (224, 174)], 8) + [(231, 177), (229, 187)] + [(222, 199), (231, 194), (235, 200)] + curve([(224, 213), (214, 230), (210, 250), (212, 280), (208, 306)], 8) + [(208, 340), (211, 372), (222, 378), (222, 385), (199, 385), (196, 350), (190, 330)] + curve([(184, 352), (182, 372)], 6) + [(192, 378), (192, 386), (150, 386)]
    w = layer(lambda d: d.polygon(P(b), fill=255)); t = layer(lambda d: d.polygon(P(curve([(134, 386), (112, 390), (92, 384), (74, 366), (70, 346), (82, 362), (100, 370), (122, 366)], 10)), fill=255)); al = np.maximum(w, t); a = over(a, np.clip(blur(al, 2.4) * 1.5, 0, 1) * (1 - al) * .5, 0xC8D8FF); a = over(a, al, 0x060919)
    a = over(a, layer(lambda d: [d.line(P([(x, y), (x + 7, y - 10)]), fill=255, width=3) for x, y in ((150, 310), (158, 296), (142, 330), (166, 306), (152, 340), (170, 280), (136, 356), (164, 330), (176, 262))]), 0x33447C); return a, np.dstack([np.full((H, W, 3), 1.) * rgb(0xD8E6FF), np.clip(hal * .35 * (1 - al) + s * .6, 0, 1) * 180])
def koi():
    a = grad(0x0B3A48, 0x0E4C5C, 0x082C3C); c = fbm(5, 31); a *= (.85 + .35 * c)[..., None]; ca = np.abs(np.sin(c * 34 + xx / 60)); a = over(a, np.clip(.1 - ca, 0, .1) * 2.2, 0x9AF0E8); r = np.random.RandomState(2)
    for x, y in ((74, 470), (262, 60), (166, 256)): a = over(a, layer(lambda d: [d.ellipse(P([(x - q, y - q * .92), (x + q, y + q * .92)]), outline=255, width=3) for q in (26, 44, 64, 86)]) * .28, 0xC8FFF6)
    def fish(a, pts, c0, c1, seed):
        o = curve(pts, 24); n = len(o); pr = [27 * (math.sin(min(1, (i / n) * 2.6 + .30) * math.pi / 2) if i / n < .4 else (1 - ((i / n - .4) / .6) ** 1.35) * .92 + .08) for i in range(n)]; di = [np.arctan2(o[min(n - 1, i + 1)][1] - o[max(0, i - 1)][1], o[min(n - 1, i + 1)][0] - o[max(0, i - 1)][0]) for i in range(n)]
        def at(i, along, side): return (o[i][0] + math.cos(di[i]) * along - math.sin(di[i]) * side, o[i][1] + math.sin(di[i]) * along + math.cos(di[i]) * side)
        sh = layer(lambda d: [d.ellipse(P([(x - q + 9, y - q + 13), (x + q + 9, y + q + 13)]), fill=255) for (x, y), q in zip(o, pr)]); a = over(a, blur(sh, 6) * .5, 0x03161E)
        fins = []
        for i, l, w_ in ((int(n * .30), 50, 21), (int(n * .62), 30, 12)):
            for s in (1, -1): fins.append([at(i, -4, s * pr[i] * .7), at(i, 12, s * (pr[i] + l * .7)), at(i, 26, s * (pr[i] + l * .95)), at(i, 40, s * (pr[i] + l * .6)), at(i, w_ + 8, s * pr[i] * .7)])
        e = n - 1; fins += [[at(e, -8, 0), at(e, 24, 20), at(e, 62, 30), at(e, 44, 10), at(e, 34, 2)], [at(e, -8, 0), at(e, 24, -20), at(e, 58, -34), at(e, 42, -12), at(e, 34, -2)]]
        fm = layer(lambda d: [d.polygon(P(curve(f_ + [f_[0]], 8)), fill=255) for f_ in fins]); a = over(a, fm * .8, 0xFFF0E2); a = over(a, fm * (np.sin((xx * .9 + yy * .7)) > .55) * .5, c0)
        bd = layer(lambda d: [d.ellipse(P([(x - q, y - q), (x + q, y + q)]), fill=255) for (x, y), q in zip(o, pr)]); a = over(a, bd, 0xFBF6EC); pat = fbm(3, seed, .7, .7) > .52; a = over(a, bd * pat, c0); a = over(a, bd * (fbm(3, seed + 9, .5, .5) > .66), c1)
        sc = np.zeros((H, W)); a = over(a, bd * ((((xx + (np.floor(yy / 7) % 2) * 4.5) % 9 - 4.5) ** 2 + (yy % 7 - 0) ** 2 * 1.0 < 26) == 0) * .16, 0x3A1A12); a = over(a, (bd - layer(lambda d: [d.ellipse(P([(x - q * .72 - 2, y - q * .72 - 3), (x + q * .72 - 2, y + q * .72 - 3)]), fill=255) for (x, y), q in zip(o, pr)])).clip(0, 1) * .3, 0x3A2030)
        a = over(a, layer(lambda d: d.line(P(o[int(n * .22):int(n * .8)]), fill=255, width=6, joint='curve')) * .4, 0xFFFFFF); i = int(n * .10); a = over(a, layer(lambda d: [d.ellipse(P([(at(i, 0, s * 17)[0] - 4, at(i, 0, s * 17)[1] - 4), (at(i, 0, s * 17)[0] + 4, at(i, 0, s * 17)[1] + 4)]), fill=255) for s in (1, -1)]), 0x14101A); return a
    a = fish(a, [(98, 96), (70, 150), (88, 218), (140, 262), (206, 268)], 0xF05A1E, 0x2A1A20, 3); a = fish(a, [(224, 446), (258, 394), (242, 330), (188, 302), (120, 326)], 0xE8321E, 0xE8321E, 6)
    for x, y, q, t in ((38, 44, 44, .6), (296, 212, 36, 3.6), (30, 372, 34, 5.4), (292, 486, 46, 4)): a = over(a, layer(lambda d: d.pieslice(P([(x - q + 5, y - q + 8), (x + q + 5, y + q + 8)]), math.degrees(t) + 18, math.degrees(t) + 342, fill=255)) * .4, 0x03161E); a = over(a, layer(lambda d: d.pieslice(P([(x - q, y - q), (x + q, y + q)]), math.degrees(t) + 18, math.degrees(t) + 342, fill=255)), 0x3C8A54); a = over(a, layer(lambda d: [d.line(P([(x, y), (x + math.cos(t + .5 + k * .6) * q * .9, y + math.sin(t + .5 + k * .6) * q * .9)]), fill=255, width=3) for k in range(10)]) * .7, 0x74C07A)
    return a, None
def gewitter():
    n = fbm(6, 41, 1.6, .8); a = grad(0x1A1630, 0x2C2650, 0x141026) * (.45 + 1.1 * n)[..., None]; a = over(a, np.clip((fbm(5, 44, 1.4, .7) - .5) * 2.4, 0, .6), 0x7A6AB8); r = np.random.RandomState(12); seg = []
    def bolt(x, y, dx, L, w, d):
        pts = [(x, y)]
        while L > 0: s = r.uniform(9, 20); x += r.uniform(-15, 15) + dx * s; y += s; L -= s; pts.append((x, y)); 
        seg.append((pts, w))
        if d > 0:
            for _ in range(3 if d > 1 else 2): i = r.randint(1, max(2, len(pts) - 2)); bolt(*pts[i], r.choice([-1, 1]) * r.uniform(.5, 1.1), r.uniform(60, 150) * (.6 if d == 1 else 1), w * .5, d - 1)
    bolt(176, -6, -.05, 470, 5.4, 2); bolt(62, -6, .16, 210, 2.6, 1); bolt(282, -6, -.1, 250, 2.6, 1); m = layer(lambda d: [d.line(P(p), fill=255, width=max(2, int(w * 2)), joint='curve') for p, w in seg]); gl = np.clip(blur(m, 4) * 1.6 + blur(m, 16) * 1.7, 0, 1); a = over(a, blur(m, 34) * 1.1, 0x9A7CFF); a = over(a, m * .8, 0xF2ECFF); return a, np.dstack([over(np.full((H, W, 3), 1.) * rgb(0x8C6CFF), m, 0xFFFFFF), np.clip(gl * .75 + m, 0, 1) * 240])
def platine():
    a = grad(0x07201E, 0x0A2C28, 0x061A1A) * (.94 + .1 * noise(W, H, 3, 2, 2)[..., None]); r = np.random.RandomState(9); tr = []; via = []; used = set()
    for k in range(64):
        x, y = r.randint(1, 20) * 16, r.randint(1, 32) * 16; pts = [(x, y)]; dr = [(0, 1), (1, 0), (1, 1), (0, -1), (-1, 0), (-1, 1)][r.randint(6)]
        for _ in range(r.randint(2, 6)):
            n = r.randint(1, 4); q = [(x + dr[0] * 16 * i, y + dr[1] * 16 * i) for i in range(1, n + 1)]
            if any(p in used or not (8 < p[0] < 312 and 8 < p[1] < 504) or (92 < p[0] < 228 and 146 < p[1] < 282) for p in q): break
            used.update(q); x, y = q[-1]; pts.append((x, y)); dr = [(0, 1), (1, 0), (1, 1), (-1, 1), (-1, 0)][r.randint(5)]
        if len(pts) > 1: tr.append(pts); via += [pts[0], pts[-1]]
    for i in range(7): o = 112 + i * 16; tr += [[(o, 146), (o, 126 - (i % 3) * 14), (o + (i - 3) * 10, 84 - (i % 3) * 14)], [(o, 282), (o, 302 + (i % 3) * 14), (o + (i - 3) * 12, 350 + (i % 2) * 20)]]; tr += [[(92, o + 54), (66 - (i % 2) * 14, o + 54), (40, o + 54 + (i - 3) * 8)], [(228, o + 54), (254 + (i % 2) * 14, o + 54), (284, o + 54 + (i - 3) * 8)]]; via += [tr[-4][-1], tr[-3][-1], tr[-2][-1], tr[-1][-1]]
    t = layer(lambda d: [d.line(P(p), fill=255, width=6, joint='curve') for p in tr]); v = layer(lambda d: [d.ellipse(P([(x - 5.5, y - 5.5), (x + 5.5, y + 5.5)]), fill=255) for x, y in via]); h = layer(lambda d: [d.ellipse(P([(x - 2.4, y - 2.4), (x + 2.4, y + 2.4)]), fill=255) for x, y in via]); a = over(a, t * .8, 0x1E8A78); a = over(a, v, 0xD9B25A); a = over(a, h, 0x07201E)
    a = over(a, layer(lambda d: [d.rectangle(P([(108 + i * 16, 138), (116 + i * 16, 290)]), fill=255) for i in range(7)] + [d.rectangle(P([(84, 162 + i * 16), (236, 170 + i * 16)]), fill=255) for i in range(7)]), 0xC8CCD6); a = over(a, layer(lambda d: d.rounded_rectangle(P([(92, 146), (228, 282)]), 12, fill=255)), 0x12141C); a = over(a, layer(lambda d: d.rounded_rectangle(P([(98, 152), (222, 276)]), 10, outline=255, width=3)), 0x3A4050)
    core = layer(lambda d: [d.regular_polygon((320, 428, 74), 6, rotation=30, outline=255, width=9), d.polygon([(332, 378), (292, 436), (316, 436), (304, 480), (350, 418), (324, 418)], fill=255)]); a = over(a, core, 0x7CFFE8); act = layer(lambda d: [d.line(P(p), fill=255, width=6, joint='curve') for i, p in enumerate(tr) if i % 3 == 0]); a = over(a, act, 0x4CFFE0); return a, np.dstack([np.full((H, W, 3), 1.) * rgb(0x5CFFE6), np.clip(core + act * .9 + blur(core, 9) * 1.2 + blur(act, 6) * .9, 0, 1) * 230])
def rosen():
    a = grad(0x14101A, 0x1E1422, 0x0E0A12) * (.9 + .2 * fbm(4, 51)[..., None]); g = 0xC99A4A; r = np.random.RandomState(7)
    a = over(a, layer(lambda d: [d.line(P(curve(p, 14)), fill=255, width=7, joint='curve') for p in ([(20, 520), (70, 430), (60, 340), (120, 270), (200, 210), (250, 110), (240, -5)], [(300, 520), (250, 440), (270, 360), (210, 300)], [(120, 270), (60, 210), (70, 120), (110, -5)])]), 0x2E5A38)
    def leaf(a, x, y, q, t):
        c, s = math.cos(t), math.sin(t); T_ = lambda u, v: (x + (u * c - v * s) * q, y + (u * s + v * c) * q); o = curve([T_(0, 0), T_(.35, .28), T_(.7, .22), T_(1, 0), T_(.7, -.22), T_(.35, -.28), T_(0, 0)], 8); a = poly_(a, o, 0x24583A); a = poly_(a, curve([T_(0, 0), T_(.35, .28), T_(.7, .22), T_(1, 0)], 8), 0x38784A); return over(a, layer(lambda d: [d.line(P([T_(0, 0), T_(.95, 0)]), fill=255, width=3)] + [d.line(P([T_(u, 0), T_(u + .16, v)]), fill=255, width=2) for u in (.25, .45, .65) for v in (.17, -.17)]) * .7, 0x86B87A)
    def rose(a, x, y, q, h0, h1):
        a = over(a, blur(layer(lambda d: d.ellipse(P([(x - q, y - q + 8), (x + q, y + q + 8)]), fill=255)), 7) * .6, 0x050308); A = ramp(h0, 12, .34, 1.35)
        for ring, (n, ra, sz) in enumerate(((6, .62, .52), (6, .50, .47), (5, .36, .40), (5, .24, .31), (4, .13, .22))):
            for k in range(n):
                t = k * 2 * math.pi / n + ring * .7 + x; px, py = x + math.cos(t) * q * ra, y + math.sin(t) * q * ra; z = sz * q; m = layer(lambda d: d.polygon(P([(px + math.cos(t) * math.cos(u) * z * .74 - math.sin(t) * math.sin(u) * z, py + math.sin(t) * math.cos(u) * z * .74 + math.cos(t) * math.sin(u) * z) for u in np.linspace(0, 6.28, 26)]), fill=255)); D_ = ((xx - px) * math.cos(t) + (yy - py) * math.sin(t)) / z; L = np.clip(.44 + D_ * .36 + .10 * math.cos(t + 2.2) + ring * .035, 0, .99); a = over(a, m, A[(L * 12).astype(int)]); a = over(a, m * np.clip(D_ * 1.35 * .74 ** -1 * .74 - .72, 0, .3) * 2.0, h1)
        return over(a, layer(lambda d: d.arc(P([(x - q * .13, y - q * .13), (x + q * .13, y + q * .13)]), 20, 300, fill=255, width=5)), 0x4A0614)
    for x, y, q, t in ((78, 420, 66, .3), (62, 350, 56, 3.6), (250, 440, 60, 2.6), (262, 372, 54, 5.6), (212, 196, 62, .4), (246, 120, 52, 3.5), (66, 196, 54, 2.7), (76, 130, 56, -.5), (150, 250, 60, 1.6), (206, 300, 48, 1.2)): a = leaf(a, x, y, q, t)
    for x, y, q in ((214, 92, 50), (88, 74, 36), (106, 252, 62), (240, 318, 52), (72, 446, 50), (246, 466, 38)): a = rose(a, x, y, q, 0xC4142E, 0xFF8A94)
    return frame(frame(a, g, 5, 5), g, 2, 14), None
def kristall():
    a = grad(0x0E0818, 0x1A0E2C, 0x0A0612) * (.75 + .5 * fbm(5, 61))[..., None]; r = np.random.RandomState(3); s = np.zeros((H, W))
    for _ in range(110): s[r.randint(2, H - 2), r.randint(2, W - 2)] = r.uniform(.3, 1)
    a = over(a, s * .8, 0xC8A8FF)
    # Obsidian-Sockel mit Rissen
    top, lft, rgt = [(160, 372), (262, 416), (160, 462), (58, 416)], [(58, 416), (160, 462), (160, 530), (58, 484)], [(262, 416), (160, 462), (160, 530), (262, 484)]
    d_, i_ = voronoi(60, 8)
    for f, c in ((top, 0x34284E), (lft, 0x1E1730), (rgt, 0x150F24)): m = layer(lambda d: d.polygon(P(f), fill=255)); a = over(a, m, rgb(c) * (.8 + .4 * ((i_ * 37 % 11) / 11.))[..., None]); a = over(a, m * (d_ < 1.6) * .35, 0x7A4CC0)
    fire = layer(lambda d: [d.polygon(P(curve([(x - w, 420), (x - w * .7, 420 - h * .4), (x - w * .1, 420 - h), (x + w * .5, 420 - h * .5), (x + w, 420)], 8)), fill=255) for x, w, h in ((120, 20, 60), (160, 26, 92), (202, 20, 66), (90, 13, 38), (232, 13, 40))]); a = over(a, blur(fire, 10) * .7, 0xB03CFF); a = over(a, fire * .5, 0xD87CFF)
    gm = np.zeros((H, W)); X, Y = 160, 216
    def cube(q, ang, tilt):
        v = np.array([(x, y, z) for x in (-1, 1) for y in (-1, 1) for z in (-1, 1)], float) * q; R = rotm((tilt, 0, 0)) @ rotm((0, ang, 0)) @ rotm((35, 0, 45)); v = v @ R.T; return [(X + p[0], Y - p[1]) for p in v], v
    E_ = [(i, j) for i in range(8) for j in range(i + 1, 8) if bin(i ^ j).count('1') == 1]; FC = [(0, 1, 3, 2), (4, 5, 7, 6), (0, 1, 5, 4), (2, 3, 7, 6), (0, 2, 6, 4), (1, 3, 7, 5)]; halo = blur(layer(lambda d: d.ellipse(P([(X - 110, Y - 110), (X + 110, Y + 110)]), fill=255)), 34); a = over(a, halo * .5, 0xC83CE0)
    for q, an, ti, c, ed, w in ((74, 20, 14, 0xD8B8F0, 0xF4E6FF, 7), (50, 58, 10, 0xE8A0F0, 0xFFE0FF, 6)):
        p, v = cube(q, an, ti)
        for f in FC: n_ = np.cross(v[f[1]] - v[f[0]], v[f[3]] - v[f[0]])[2] / q ** 2; a = over(a, layer(lambda d: d.polygon(P([p[i] for i in f]), fill=255)) * (.10 + .05 * abs(n_)), c)
        e = layer(lambda d: [d.line(P([p[i], p[j]]), fill=255, width=w) for i, j in E_]); a = over(a, e * .9, ed); gm = np.maximum(gm, e)
    p, v = cube(27, 34, 18)
    for f in FC:
        n_ = np.cross(v[f[1]] - v[f[0]], v[f[3]] - v[f[0]]); ce = v[list(f)].mean(0); n_ = n_ * np.sign(n_ @ ce)
        if n_[2] > 0: m = layer(lambda d: d.polygon(P([p[i] for i in f]), fill=255)); a = over(a, m, rgb(0xE83CB8) * (.62 + .6 * max(0, n_ @ np.array([-.4, .75, .5]) / np.linalg.norm(n_)))); gm = np.maximum(gm, m * .7)
    a = over(a, layer(lambda d: [d.line(P([p[i], p[j]]), fill=255, width=4) for i, j in E_ if max(v[i][2], v[j][2]) > 0]) * .8, 0xFFD0F4); a = frame(a, 0x9A5CE0, 5, 5); return a, np.dstack([np.full((H, W, 3), 1.) * rgb(0xF0A8FF), np.clip(gm * .7 + blur(gm, 9) * 1.1 + blur(fire, 6) * .6, 0, 1) * 225])
def karte():
    a = grad(0xF6F1E4, 0xEFE7D4) * (.97 + .05 * noise(W, H, 5, 3, 3)[..., None]); K, G_ = 0x17151C, 0xB8913E
    def spade(d, x, y, q, f=255): d.polygon(P(curve([(x, y - q), (x + q * .34, y - q * .42), (x + q * .84, y + q * .06), (x + q * .8, y + q * .5), (x + q * .42, y + q * .62), (x + q * .08, y + q * .36)], 10) + [(x + q * .10, y + q * .62), (x + q * .34, y + q * .96), (x - q * .34, y + q * .96), (x - q * .10, y + q * .62)] + curve([(x - q * .08, y + q * .36), (x - q * .42, y + q * .62), (x - q * .8, y + q * .5), (x - q * .84, y + q * .06), (x - q * .34, y - q * .42), (x, y - q)], 10)), fill=f)
    a = over(a, layer(lambda d: spade(d, 160, 250, 118)), K); a = over(a, layer(lambda d: spade(d, 160, 246, 100)), G_); a = over(a, layer(lambda d: spade(d, 160, 246, 95)), K)
    def orn(d):
        for s in (1, -1):
            d.line(P(curve([(160, 300), (160 + s * 26, 286), (160 + s * 50, 262), (160 + s * 44, 236), (160 + s * 26, 244), (160 + s * 34, 258)], 12)), fill=255, width=5, joint='curve'); d.line(P(curve([(160, 268), (160 + s * 16, 240), (160 + s * 24, 210), (160 + s * 12, 194), (160 + s * 4, 206), (160 + s * 12, 214)], 12)), fill=255, width=5, joint='curve')
            for u, v in ((56, 270), (30, 226), (18, 184)): d.ellipse(P([(160 + s * u - 3, v - 3), (160 + s * u + 3, v + 3)]), fill=255)
        d.polygon(P([(160, 224), (170, 244), (160, 264), (150, 244)]), fill=255); d.line(P([(160, 168), (160, 220)]), fill=255, width=4)
    a = over(a, layer(orn), 0xE2BC68)
    def corner(f):
        def A_(d): d.line(P([(24, 72), (38, 26), (52, 72)]), fill=255, width=11, joint='curve'); d.line(P([(29, 57), (47, 57)]), fill=255, width=8); d.line(P([(18, 73), (31, 73)]), fill=255, width=7); d.line(P([(45, 73), (58, 73)]), fill=255, width=7); spade(d, 38, 104, 18)
        m = layer(A_); return m[::-1, ::-1] if f else m
    a = over(over(a, corner(0), K), corner(1), K); fl = layer(lambda d: [d.line(P(curve([(160 + s * 14, y), (160 + s * 44, y + k * 12), (160 + s * 82, y + k * 2), (160 + s * 74, y - k * 12), (160 + s * 62, y - k * 2)], 12)), fill=255, width=5, joint='curve') for s in (1, -1) for y, k in ((96, 1), (408, -1))] + [d.polygon(P([(160, y - 13), (168, y), (160, y + 13), (152, y)]), fill=255) for y in (96, 408)]); a = over(a, fl, G_); return frame(frame(a, K, 5, 4), G_, 2, 13), None
ALL = dict(diamant=diamant, welle=welle, wolf=wolf, koi=koi, gewitter=gewitter, platine=platine, rosen=rosen, kristall=kristall, karte=karte, **ALL)
# ------------------------------------------------------------ Drittes Paket
def mir(f):
    """Linke Hälfte malen, rechte gespiegelt dazu."""
    m = layer(f); return np.maximum(m, m[:, ::-1])
def torii():
    a = grad(0x12040A, 0x3A0A14, 0x8E1A1E, 0xD8482A); mo = layer(lambda d: d.ellipse(P([(58, 52), (262, 256)]), fill=255)); a = over(a, blur(mo, 26) * .6, 0xFF5A3A); a = over(a, mo, 0xE8322C); a = over(a, mo * np.clip((fbm(4, 71) - .52) * 5, 0, .4), 0x9A1420); a = over(a, np.clip((fbm(5, 72, 2.4, .5) - .54) * 4, 0, .5) * (yy < 330), 0x1C060C)
    for k, (c, b, amp) in enumerate(((0x5A1018, 356, 40), (0x36090F, 392, 26))): ln = b - amp * (noise(W, 1, 90 + k, 60, 1)[0] * 1.5 - .5) - 6 * noise(W, 1, 94 + k, 9, 1)[0]; a = over(a, np.clip(yy - ln[None], 0, 1), c)
    a = over(a, np.clip(yy - 420, 0, 1), 0x2A070C); w = np.clip(np.sin(yy * .9 + np.sin(xx / 23) * 1.4) - .55, 0, 1) * (yy > 424) * np.exp(-((xx - 160) / 90) ** 2); a = over(a, w * 1.6, 0xFF7A4A)
    def gate(d): d.polygon(P(curve([(34, 214), (90, 226), (160, 230)], 12) + [(160, 246)] + curve([(160, 246), (90, 243), (42, 234)], 12)), fill=255); d.rectangle(P([(50, 246), (160, 254)]), fill=255); d.rectangle(P([(62, 276), (160, 288)]), fill=255); d.polygon(P([(84, 250), (100, 250), (96, 436), (76, 436)]), fill=255); d.rectangle(P([(70, 424), (102, 440)]), fill=255); d.rectangle(P([(152, 252), (160, 280)]), fill=255)
    g = mir(gate); a = over(a, g, 0x0C0306); a = over(a, layer(lambda d: d.line(P(curve([(36, 214), (90, 226), (160, 230), (230, 226), (284, 214)], 12)), fill=255, width=4)) * .8, 0xFF6A4A)
    # Krieger mit Katana unter dem Tor
    a = over(a, layer(lambda d: [d.polygon(P([(146, 440), (150, 392), (142, 372), (152, 352), (168, 352), (178, 372), (170, 392), (176, 440), (162, 440), (160, 410), (156, 440)]), fill=255), d.ellipse(P([(152, 334), (168, 354)]), fill=255), d.polygon(P([(140, 342), (160, 328), (180, 342)]), fill=255), d.line(P([(172, 384), (206, 352)]), fill=255, width=5), d.polygon(P([(150, 366), (128, 404), (138, 410), (152, 388)]), fill=255)]), 0x080204)
    a = over(a, layer(lambda d: [d.line(P([(x - q, y - q * .5), (x, y), (x + q, y - q * .5)]), fill=255, width=4, joint='curve') for x, y, q in ((70, 130, 9), (92, 112, 7), (240, 150, 8), (222, 92, 6), (258, 120, 6))]), 0x0C0306)
    return a, np.dstack([np.full((H, W, 3), 1.) * rgb(0xFF6A4A), np.clip(blur(mo, 14) * .35 * (1 - g), 0, 1) * 160])
def oni():
    a = grad(0x1A0C12, 0x240E16, 0x10060A) * (.85 + .3 * fbm(5, 81))[..., None]; a = over(a, np.clip((fbm(5, 82, 1.4, .8) - .52) * 2.4, 0, .4), 0x8E1626); fl = np.clip(fbm(5, 83, .8, 1.8) + yy / H * .9 - .98, 0, .4) * 2.2; a = over(a, fl, 0xC83A1A); R_, D_, G_, I_ = 0xB81C28, 0x7A0E1A, 0xE0A838, 0xF6ECD6
    def pg(pts, c, al=1.): nonlocal a; a = over(a, mir(lambda d: d.polygon(P(pts), fill=255)) * al, c)
    pg(curve([(112, 170), (84, 140), (70, 96), (78, 46), (96, 86), (118, 118), (140, 150)], 12), G_); pg(curve([(104, 160), (88, 134), (78, 96), (82, 66), (94, 100), (112, 128), (124, 148)], 12), 0xF8DC8A); [pg([(80 + i * 6, 100 + i * 14), (104 + i * 7, 94 + i * 13), (106 + i * 7, 99 + i * 13), (82 + i * 6, 106 + i * 14)], 0x9A6A1C) for i in range(4)]
    pg(curve([(160, 140), (118, 146), (76, 176), (58, 226), (66, 290), (92, 344), (126, 384), (160, 396)], 14), 0x0C0408); pg(curve([(160, 146), (120, 152), (82, 180), (66, 228), (74, 286), (98, 338), (130, 376), (160, 388)], 14), R_); pg([(66, 226), (74, 286), (98, 338), (130, 376), (112, 330), (92, 282), (84, 236)], D_)
    pg(curve([(160, 200), (136, 196), (104, 178), (80, 178), (74, 196), (100, 204), (130, 226), (152, 232)], 10), 0x120508); pg(curve([(150, 176), (142, 160), (146, 150), (160, 148)], 8) + [(160, 186)], D_); pg([(152, 156), (160, 152), (160, 182), (155, 176)], G_)
    pg(curve([(92, 226), (112, 214), (136, 234), (142, 246), (118, 248), (98, 240), (92, 226)], 10), 0x0C0408); pg(curve([(98, 227), (112, 219), (132, 236), (136, 243), (118, 244), (102, 237), (98, 227)], 10), 0xFFD23C); a = over(a, mir(lambda d: d.ellipse(P([(113, 226), (123, 240)]), fill=255)), 0x140608)
    pg(curve([(160, 236), (146, 256), (128, 276), (130, 290), (148, 288), (160, 294)], 10), D_); pg(curve([(160, 240), (150, 260), (138, 276), (148, 282), (160, 286)], 10), 0xD8303A); pg([(136, 282), (146, 280), (146, 287), (138, 288)], 0x120508)
    pg(curve([(160, 304), (124, 300), (94, 288), (90, 304), (102, 336), (130, 362), (160, 368)], 12), 0x0C0408); pg(curve([(160, 326), (132, 324), (112, 318), (120, 336), (140, 350), (160, 354)], 12), 0x8E1422)
    for x in range(5): u = 106 + x * 12; pg([(u, 303 + x), (u + 10, 304 + x), (u + 9, 317 + x), (u + 1, 316 + x)], I_)
    for x in range(4): u = 118 + x * 11; pg([(u, 352 + x * 3), (u + 9, 355 + x * 3), (u + 8, 343 + x * 3), (u + 1, 341 + x * 3)], I_)
    pg(curve([(98, 298), (112, 302), (106, 262), (100, 274), (98, 298)], 8), I_); pg([(98, 252), (76, 262), (82, 272), (104, 262)], D_); a = over(a, mir(lambda d: [d.line(P(curve(q, 10)), fill=255, width=5, joint='curve') for q in ([(100, 190), (128, 206), (150, 220)], [(84, 300), (92, 326), (112, 350)], [(120, 262), (108, 276), (96, 280)])]), G_)
    pg([(138, 384), (160, 394), (160, 430), (150, 412)], I_, .95); a = over(a, layer(lambda d: [d.line(P([(20, y), (300, y)]), fill=255, width=4) for y in (456, 494)] + [d.regular_polygon((60 + i * 56, 950, 17), 4, fill=255) for i in range(10)]), G_); ey = mir(lambda d: d.polygon(P(curve([(98, 227), (112, 219), (132, 236), (136, 243), (118, 244), (102, 237), (98, 227)], 10)), fill=255)); return a, np.dstack([np.full((H, W, 3), 1.) * rgb(0xFFC83C), np.clip(ey + blur(ey, 7) * 1.4, 0, 1) * 220])
def drachen():
    a = grad(0x0C0E16, 0x141826, 0x0A0B12) * (.85 + .3 * fbm(5, 91))[..., None]; r = np.random.RandomState(5); G_ = 0xE0A83A
    def cloud(d, x, y, s): [d.arc(P([(x + u * s - q * s, y - q * s), (x + u * s + q * s, y + q * s)]), 170, 370, fill=255, width=4) for u, q in ((-1.1, .7), (0, 1.1), (1.2, .8))]; d.line(P([(x - 2 * s, y + s * .15), (x + 2.2 * s, y + s * .15)]), fill=255, width=4)
    a = over(a, layer(lambda d: [cloud(d, x, y, s) for x, y, s in ((60, 60, 22), (262, 150, 20), (40, 250, 20), (270, 330, 24), (70, 440, 26), (236, 478, 20), (190, 40, 16))]) * .5, 0x8E6A2A); pe = layer(lambda d: d.ellipse(P([(136, 92), (176, 132)]), fill=255)); a = over(a, blur(pe, 14) * 1.2, 0xFF7A2A); a = over(a, pe, 0xFFC45A); a = over(a, layer(lambda d: d.ellipse(P([(143, 97), (157, 109)]), fill=255)), 0xFFF6DC)
    o = curve([(206, 150), (250, 176), (262, 226), (214, 262), (140, 262), (76, 286), (58, 340), (104, 384), (180, 376), (232, 396), (236, 440), (190, 462), (150, 452)], 30); n = len(o); pr = [22 * min(1, .72 + i / n * 2.2) * (1 - max(0, i / n - .35) / .65 * .86) for i in range(n)]; di = [math.atan2(o[min(n - 1, i + 1)][1] - o[max(0, i - 1)][1], o[min(n - 1, i + 1)][0] - o[max(0, i - 1)][0]) for i in range(n)]
    at = lambda i, al, sd: (o[i][0] + math.cos(di[i]) * al - math.sin(di[i]) * sd, o[i][1] + math.sin(di[i]) * al + math.cos(di[i]) * sd)
    disc = lambda k: layer(lambda d: [d.ellipse(P([(x - q * k, y - q * k), (x + q * k, y + q * k)]), fill=255) for (x, y), q in zip(o, pr)])
    a = over(a, blur(disc(1.1), 7) * .7, 0x000000); a = over(a, layer(lambda d: [d.polygon(P([at(i, -5, -pr[i] * .8), at(i, 11, -pr[i] * 1.75), at(i, 9, -pr[i] * .8)]), fill=255) for i in range(8, n - 4, 9)]), 0xE8482A)
    def leg(i, sd):
        nonlocal a; q = pr[i]; p0, p1, p2 = at(i, 0, sd * q * .6), at(i, 20, sd * (q + 18)), at(i, 2, sd * (q + 34)); a = over(a, layer(lambda d: lines(d, [p0, p1, p2], 11)), 0xB8842A); a = over(a, layer(lambda d: [lines(d, [p2, (p2[0] + math.cos(t) * 15, p2[1] + math.sin(t) * 15)], 4) for t in np.linspace(di[i] + sd * .4, di[i] + sd * 2.7, 4)]), 0xF8E8B8)
    leg(int(n * .2), 1); leg(int(n * .3), -1); leg(int(n * .58), 1); leg(int(n * .66), -1); b = disc(1); a = over(a, b, 0x7A4E14); a = over(a, disc(.86), G_)
    sc = np.zeros((H, W)); 
    def scales(d):
        for i in range(3, n - 2, 4):
            for k in (-.55, -.05, .45): x, y = at(i + (0 if k != -.05 else 2) if i + 2 < n else i, 0, k * pr[i]); q = max(2, pr[i] * .34); t = math.degrees(di[i]); d.arc(P([(x - q, y - q), (x + q, y + q)]), t - 80, t + 80, fill=255, width=3)
    a = over(a, layer(scales) * b, 0x8A5A16); a = over(a, layer(lambda d: [d.line(P([at(i, 0, pr[i] * .5), at(i, 3, pr[i] * .92)]), fill=255, width=4) for i in range(2, n, 4)]) * b, 0xFFF0BC); a = over(a, layer(lambda d: d.line(P([at(i, 0, -pr[i] * .45) for i in range(4, n - 6)]), fill=255, width=5, joint='curve')) * .5, 0xFFF4CC)
    e = n - 1; a = over(a, layer(lambda d: [d.polygon(P(curve([at(e, -6, 0), at(e, 14, s_ * 12), at(e, 38, s_ * 16 + 3), at(e, 20, s_ * 3), at(e, -6, 0)], 8)), fill=255) for s_ in (-1, 0, 1)]), 0xE8482A)
    H_ = lambda pts, c: poly_(a, curve([(x, y) for x, y in pts], 10), c)
    for m_ in ([(214, 150), (240, 128), (262, 132), (246, 146), (270, 160), (246, 164), (258, 184), (232, 176), (214, 168)],): a = H_(m_ + [m_[0]], 0xE8482A)
    for p in ([(204, 138), (222, 112), (246, 96)], [(222, 112), (232, 122)], [(196, 134), (204, 108), (220, 86)]): a = over(a, layer(lambda d: lines(d, p, 6)), 0xF8E8B8)
    hd = [(218, 170), (222, 146), (204, 130), (182, 130), (160, 138), (146, 136), (138, 146), (142, 156), (164, 160), (150, 166), (148, 176), (170, 184), (196, 186), (218, 170)]; a = H_(hd, 0x7A4E14); a = H_([(x + (180 - x) * .08, y + (158 - y) * .1) for x, y in hd], 0xF0BC4A); a = H_([(142, 157), (166, 161), (192, 162), (170, 168), (150, 167), (142, 157)], 0x5A0E12); a = over(a, layer(lambda d: [d.polygon(P([(x, 158), (x + 6, 158.6), (x + 2.6, 167)]), fill=255) for x in (146, 156, 166, 176)]), 0xFFFFFF)
    a = over(a, layer(lambda d: d.ellipse(P([(180, 137), (194, 149)]), fill=255)), 0x14060A); a = over(a, layer(lambda d: d.ellipse(P([(183, 139), (192, 147)]), fill=255)), 0xFF5A2A); a = over(a, layer(lambda d: d.line(P(curve([(176, 136), (188, 130), (202, 136)], 8)), fill=255, width=7)), 0xE8482A); a = over(a, layer(lambda d: d.ellipse(P([(144, 141), (150, 146)]), fill=255)), 0x4A2A08); a = over(a, layer(lambda d: [d.line(P(curve(q, 14)), fill=255, width=5, joint='curve') for q in ([(142, 146), (112, 140), (92, 162), (70, 156)], [(146, 150), (124, 170), (120, 196), (98, 206)])]), 0xF8D88A)
    a = frame(frame(a, G_, 5, 5), G_, 2, 14); return a, np.dstack([np.full((H, W, 3), 1.) * rgb(0xFFB04A), np.clip(blur(pe, 9) * 1.3 + pe * .6, 0, 1) * 220])
def schaedel():
    a = grad(0x101016, 0x191820, 0x0A0A0E) * (.85 + .3 * fbm(5, 101))[..., None]; G_, HI, DK = 0xD8A038, 0xFFE6A0, 0x7A5214
    def pg(pts, c, al=1.): nonlocal a; a = over(a, mir(lambda d: d.polygon(P(pts), fill=255)) * al, c)
    sw = lambda d: [d.polygon(P([(52, 118), (62, 108), (268, 372), (258, 382)]), fill=255)]; a = over(a, mir(sw), 0x8E96A8); a = over(a, mir(lambda d: d.polygon(P([(52, 118), (57, 113), (263, 377), (258, 382)]), fill=255)), 0xD8DEEA); a = over(a, mir(lambda d: [d.polygon(P([(238, 330), (222, 372), (232, 380), (276, 344), (268, 334)]), fill=255), d.polygon(P([(262, 368), (272, 360), (296, 392), (286, 400)]), fill=255)]), G_)
    pg(curve([(160, 122), (118, 128), (88, 160), (80, 208), (92, 250), (112, 268), (116, 300), (138, 314), (160, 316)], 14), 0x08060A); pg(curve([(160, 128), (120, 134), (93, 163), (86, 208), (97, 246), (117, 264), (121, 296), (140, 308), (160, 310)], 14), G_); pg(curve([(160, 134), (126, 140), (102, 164), (94, 200), (112, 176), (134, 160), (160, 156)], 12), HI, .75); pg(curve([(88, 214), (98, 246), (117, 264), (121, 296), (132, 304), (130, 268), (108, 250), (88, 214)], 10), DK, .7)
    pg(curve([(104, 214), (118, 200), (142, 204), (148, 222), (136, 242), (112, 242), (104, 214)], 10), 0x0A080C); eg = mir(lambda d: d.ellipse(P([(122, 216), (134, 228)]), fill=255)); a = over(a, blur(eg, 6), 0xFF2A2A); a = over(a, eg, 0xFFB0A0); pg([(160, 236), (150, 254), (152, 262), (160, 258)], 0x0A080C); a = over(a, mir(lambda d: [d.line(P([(x, 276), (x + 1, 302)]), fill=255, width=5) for x in (124, 134, 144, 154)] + [d.line(P([(118, 288), (160, 291)]), fill=255, width=4)]), 0x2A1A08); a = over(a, layer(lambda d: d.line(P([(176, 134), (168, 152), (178, 164), (170, 184)]), fill=255, width=4, joint='curve')), 0x4A2E0A)
    pg(curve([(160, 344), (140, 336), (120, 340), (96, 330), (72, 336), (48, 326), (52, 346), (78, 356), (104, 352), (130, 360), (160, 366)], 12), 0x8E1422); a = over(a, layer(lambda d: d.line(P([(56, 344), (264, 344)]), fill=255, width=1)) * .3, 0x000000)
    cr = lambda d: d.polygon(P([(112, 122), (104, 80), (126, 100), (136, 66), (150, 98), (160, 58), (160, 118)]), fill=255); a = over(a, mir(cr), G_); a = over(a, mir(lambda d: [d.ellipse(P([(x - 5, y - 5), (x + 5, y + 5)]), fill=255) for x, y in ((104, 80), (136, 66), (160, 58))]), 0xE8303A); pg([(112, 112), (160, 106), (160, 118), (112, 124)], HI)
    a = over(a, mir(lambda d: [d.line(P(curve(q, 12)), fill=255, width=4, joint='curve') for q in ([(160, 420), (130, 412), (104, 424), (92, 446), (108, 456), (118, 444)], [(160, 446), (138, 446), (126, 462), (138, 472)], [(160, 40), (130, 36), (104, 24)])]), G_); return frame(frame(a, G_, 6, 5), G_, 2, 15), np.dstack([np.full((H, W, 3), 1.) * rgb(0xFF4A3A), np.clip(eg + blur(eg, 6) * 1.5, 0, 1) * 230])
def klingen():
    a = grad(0x1E090E, 0x2A0C12, 0x0E0508) * (.6 + .8 * fbm(5, 111, 1.5, .9))[..., None]; a = over(a, np.clip((fbm(6, 112, 1.8, .7) - .5) * 3, 0, .7), 0x8E1220); a *= (1 - .55 * np.clip(np.hypot(xx - 160, (yy - 236) * .8) / 300, 0, 1))[..., None]; su = layer(lambda d: d.ellipse(P([(78, 154), (242, 318)]), fill=255)); a = over(a, blur(su, 16) * .6, 0xFF3A3A); a = over(a, su, 0xC81A28); a = over(a, layer(lambda d: d.ellipse(P([(90, 166), (230, 306)]), fill=255)), 0xE8303A)
    def sword(fl):
        nonlocal a; X = (lambda x: 320 - x) if fl else (lambda x: x); c = curve([(46, 60), (96, 150), (160, 256), (214, 344)], 20); nr = lambda i, q: (c[i][0] - q * (c[min(len(c) - 1, i + 1)][1] - c[max(0, i - 1)][1]) / np.hypot(c[min(len(c) - 1, i + 1)][1] - c[max(0, i - 1)][1], c[min(len(c) - 1, i + 1)][0] - c[max(0, i - 1)][0]), c[i][1] + q * (c[min(len(c) - 1, i + 1)][0] - c[max(0, i - 1)][0]) / np.hypot(c[min(len(c) - 1, i + 1)][1] - c[max(0, i - 1)][1], c[min(len(c) - 1, i + 1)][0] - c[max(0, i - 1)][0])); N = len(c)
        band = lambda q0, q1: [(X(x), y) for x, y in [nr(i, q0 * min(1, i / 9)) for i in range(N)] + [nr(i, q1 * min(1, i / 9)) for i in range(N)][::-1]]
        a = over(a, blur(layer(lambda d: d.polygon(P(band(-12, 12)), fill=255)), 4) * .6, 0x000000); a = poly_(a, band(-9, 8), 0x12141C); a = poly_(a, band(-7, 6.4), 0x9AA4B8); a = poly_(a, band(-7, -1), 0x4A5268); a = poly_(a, band(3.4, 6.4), 0xF4F8FF); a = over(a, layer(lambda d: d.line(P([(X(nr(i, 2.6 + 1.6 * math.sin(i * .9))[0]), nr(i, 2.6 + 1.6 * math.sin(i * .9))[1]) for i in range(6, N)]), fill=255, width=3)), 0xE4EAF6)
        a = over(a, layer(lambda d: d.polygon(P([(X(194), 356), (X(232), 332), (X(238), 341), (X(200), 365)]), fill=255)), 0xD8A038); h0, h1 = np.array([218., 350]), np.array([268., 432]); a = over(a, layer(lambda d: d.line(P([(X(h0[0]), h0[1]), (X(h1[0]), h1[1])]), fill=255, width=33)), 0x14121A); a = over(a, layer(lambda d: [d.regular_polygon((X((h0 + (h1 - h0) * t)[0]) * 2, (h0 + (h1 - h0) * t)[1] * 2, 11), 4, rotation=31 if not fl else -31, fill=255) for t in np.linspace(.12, .92, 6)]), 0xE8E0D0); a = over(a, layer(lambda d: d.line(P([(X(h1[0] - 3), h1[1] - 4), (X(h1[0] + 3), h1[1] + 6)]), fill=255, width=36)), 0xD8A038)
    sword(0); sword(1); r = np.random.RandomState(3)
    for _ in range(26): x, y, q, t = r.uniform(12, 308), r.uniform(20, 500), r.uniform(4, 8), r.rand() * 6; a = poly_(a, [(x + math.cos(t) * q, y + math.sin(t) * q), (x + math.cos(t + 1.6) * q * .5, y + math.sin(t + 1.6) * q * .5), (x - math.cos(t) * q * .8, y - math.sin(t) * q * .8), (x + math.cos(t - 1.6) * q * .5, y + math.sin(t - 1.6) * q * .5)], 0xFFC0D4)
    return frame(a, 0xD8A038, 5, 5), None
def kintsugi():
    """Schwarzer Lack mit goldenen Rissen und goldenem Mond."""
    a = grad(0x191822, 0x101018) * (.94 + .1 * fbm(4, 31)[..., None]); d, i = voronoi(15, 77); d = d + (fbm(4, 12) - .5) * 14; mo = layer(lambda q: q.ellipse(P([(92, 70), (228, 206)]), fill=255)); a = over(a, blur(mo, 20) * .35, 0xE8B44A); a = over(a, mo, 0xE2AE4C); a = a * (1 - (mo * (fbm(4, 9) > .52) * .16)[..., None])
    c = np.clip(1 - np.abs(d) / 3.2, 0, 1) ** .7; h = blur(np.clip(1 - np.abs(d) / 7, 0, 1), 5); a = over(a, h * .35, 0xB87A20); a = over(a, c, 0xF2C25A); g = np.dstack([np.full((H, W, 3), 1.) * rgb(0xFFE6A0), np.clip(c * 200, 0, 255)]); return frame(a, 0xC8923A, 5, 4), g
def prisma():
    """Schillernde Folie in Regenbogenfarben mit Knick-Flächen."""
    d, i = voronoi(26, 5); r = np.random.RandomState(3); an = r.rand(26) * 6.28; q = (xx * np.cos(an[i % 26]) + yy * np.sin(an[i % 26])) / 230 + r.rand(26)[i % 26]; k = q % 1; a = np.stack([.62 + .38 * np.cos(6.283 * (k + o)) for o in (0, .33, .67)], -1) * 255; a = a * .78 + 48; a = over(a, np.clip(1 - np.abs(d) / 2.2, 0, 1) * .8, 0xFFFFFF); a = a * (.86 + .2 * r.rand(26)[i % 26])[..., None]
    return a, np.dstack([np.full((H, W, 3), 255.), np.clip(np.clip(1 - np.abs(d) / 6, 0, 1) * 150 + 70 * (k < .12), 0, 255)])
def neonstadt():
    """Hochhäuser bei Nacht mit Neon-Fenstern und Spiegelung."""
    a = grad(0x0A0720, 0x2A0F4A, 0x7A1F6A, 0xE0487A, 0x140A24, 0x0C0818); r = np.random.RandomState(12); g = np.zeros((H, W, 4)); g[..., :3] = 255
    mo = layer(lambda q: q.ellipse(P([(104, 96), (236, 228)]), fill=255)); a = over(a, blur(mo, 22) * .6, 0xFF5AA8); a = over(a, mo * np.clip(1.25 - (yy - 96) / 180, 0, 1), 0xFFB48A)
    for lay, (c, n, lo, hi) in enumerate(((0x3A1A5C, 9, 170, 260), (0x1E0E38, 8, 120, 215), (0x0C0718, 6, 70, 170))):
        x = -10
        for _ in range(n + 3):
            w = r.randint(30, 58); h = r.randint(lo, hi); y0 = 372 - h; m = np.zeros((H, W), bool); m[y0:372, max(0, x):max(0, x + w)] = 1; a = np.where(m[..., None], rgb(c), a)
            if lay: 
                col = [0x35E0FF, 0xFF3CA0, 0xFFE14D, 0xB45CFF][r.randint(4)]
                for yy_ in range(y0 + 8, 364, 11):
                    for xx_ in range(x + 6, x + w - 7, 9):
                        if r.rand() < .45 and 0 <= xx_ < W - 5: a[yy_:yy_ + 6, xx_:xx_ + 4] = rgb(col); g[yy_:yy_ + 6, xx_:xx_ + 4] = [*rgb(col), 210 * (r.rand() > .5)]
                if lay == 2 and w > 40 and 0 < x < W - 50: a[y0 - 26:y0, x + w // 2 - 1:x + w // 2 + 2] = rgb(c); a[y0 - 30:y0 - 25, x + w // 2 - 2:x + w // 2 + 3] = rgb(0xFF3A3A); g[y0 - 30:y0 - 25, x + w // 2 - 2:x + w // 2 + 3] = [255, 90, 90, 255]
            x += w + r.randint(-6, 8)
    ref = a[372 - 140:372][::-1]; k = np.linspace(.55, .1, 140)[:, None, None]; sh = np.stack([np.roll(ref[j], int(5 * np.sin(j / 3.4) * j / 60), 0) for j in range(140)]); a[372:512] = sh * k + rgb(0x0C0818) * (1 - k); a[370:374] = rgb(0x35E0FF); g[370:374] = [150, 240, 255, 230]; return a, g
ALL = dict(kintsugi=kintsugi, prisma=prisma, neonstadt=neonstadt, drachen=drachen, oni=oni, klingen=klingen, torii=torii, schaedel=schaedel, **ALL)
def template(a):
    """Bild (H x W x 3 oder 4) in die Umhang- und Elytra-Vorlage legen."""
    q = 8; n = a.shape[2]; im = Image.fromarray(a.clip(0, 255).astype('uint8'), 'RGB' if n == 3 else 'RGBA').convert('RGBA'); t = Image.new('RGBA', (64 * q, 32 * q), (0, 0, 0, 0)); f = im.resize((10 * q, 16 * q), Image.LANCZOS); t.paste(f, (q, q)); t.paste(f, (12 * q, q)); e = f.crop((0, 0, 2, 16 * q)).resize((q, 16 * q)); t.paste(e, (0, q)); t.paste(e, (11 * q, q)); t.paste(f.crop((0, 0, 10 * q, 2)).resize((10 * q, q)), (q, 0)); t.paste(f.crop((0, 16 * q - 2, 10 * q, 16 * q)).resize((10 * q, q)), (11 * q, 0))
    big = im.resize((10 * q, 20 * q), Image.LANCZOS); m = Image.new('L', (400, 800), 0); u = 40; ImageDraw.Draw(m).polygon([(0, 0), (6 * u, 0), (8.4 * u, u), (10 * u, 4 * u), (10 * u, 13 * u), (8.8 * u, 17 * u), (6 * u, 19.6 * u), (3.6 * u, 20 * u), (2 * u, 16 * u), (.8 * u, 10 * u), (0, 5 * u)], fill=255); m = np.asarray(m.resize((10 * q, 20 * q))) > 110
    b = np.asarray(big).copy(); b[~m] = 0; b = Image.fromarray(b); t.paste(b, (24 * q, 2 * q)); t.paste(b.transpose(Image.FLIP_LEFT_RIGHT), (36 * q, 2 * q)); s = big.crop((0, 0, 2, 20 * q)).resize((2 * q, 20 * q)); t.paste(s, (34 * q, 2 * q)); t.paste(s, (22 * q, 2 * q)); t.paste(big.crop((0, 0, 10 * q, 2 * q)), (24 * q, 0)); return t
def make(out):
    ims = []
    for k, f in ALL.items():
        a, g = f(); a = fabric(a); template(a).quantize(220, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE).save(f'{out}/{k}.png', optimize=True)
        if g is not None: template(g).resize((256, 128), Image.LANCZOS).save(f'{out}/{k}_g.png', optimize=True); a = a * (1 - g[..., 3:] / 255 * .8) + g[..., :3] * g[..., 3:] / 255 * .8
        ims.append(Image.fromarray(a.clip(0, 255).astype('uint8')))
    return ims
