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
