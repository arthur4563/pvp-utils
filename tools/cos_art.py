"""Malt die Bilder für die Cosmetics: Materialien (cos.png), Flügel (cosart.png) und Umhänge (cape/*.png)."""
import math, os, random, colorsys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageChops
OUT = os.path.join(os.path.dirname(__file__), '../src/main/resources/assets/pvputils/textures/cos'); os.makedirs(OUT + '/cape', exist_ok=True)
rnd = random.Random(7); npr = np.random.RandomState(7)
def hx(c): return (c >> 16 & 255, c >> 8 & 255, c & 255)
def mix(a, b, f): return tuple(int(x * (1 - f) + y * f) for x, y in zip(a, b))
def hsv(h, s, v): return tuple(int(255 * x) for x in colorsys.hsv_to_rgb(h % 1, s, v))

# ------------------------------------------------------------ Materialien, 16x16 Pixel, hell-grau (werden im Spiel eingefärbt)
def mat(f):
    a = np.zeros((16, 16)); 
    for y in range(16):
        for x in range(16): a[y, x] = f(x, y)
    return np.clip(a, 0, 1)
N = npr.rand(16, 16)
T = [
 mat(lambda x, y: .93 + .07 * N[y, x]),                                             # 0 glatt
 mat(lambda x, y: .84 + .1 * ((x + y) % 2) + .06 * N[y, x]),                         # 1 Stoff
 mat(lambda x, y: .72 + .28 * max(0, 1 - abs((x + y * .5) % 11 - 3) / 3) + .04 * N[y, x]),  # 2 Metall
 mat(lambda x, y: .74 + .12 * (N[(y // 2) % 16, 3]) + .14 * N[y, x // 5] - (.18 if y % 5 == 4 else 0)),  # 3 Holz
 mat(lambda x, y: .74 + .26 * N[(y + x // 3) % 16, x]),                              # 4 Fell
 mat(lambda x, y: .72 + .28 * (((x // 2 + y // 2) % 2) * .7 + .3 * N[y, x])),        # 5 Stroh
 mat(lambda x, y: .7 + .3 * (1 - (((x + (y // 3 % 2) * 2) % 4) == 0 or y % 3 == 2) * .8)),  # 6 Schuppen
 mat(lambda x, y: .78 + .22 * (((x - y) % 7) < 2) + .05 * N[y, x]),                  # 7 Kristall
 mat(lambda x, y: .8 + .2 * N[y // 2, x // 2]),                                      # 8 Leder
 mat(lambda x, y: .6 + .4 * ((x % 4 > 0) and (y % 4 > 0))),                          # 9 Platten
 mat(lambda x, y: .55 + .45 * (y / 15)),                                             # 10 Verlauf
 mat(lambda x, y: .82 + .18 * ((x // 2) % 2)),                                       # 11 Rippen
]
im = Image.new('RGBA', (128, 32), (0, 0, 0, 0))
for i, a in enumerate(T):
    im.paste(Image.fromarray(np.dstack([(a * 255).astype('uint8')] * 3 + [np.full((16, 16), 255, 'uint8')]), 'RGBA'), (i % 8 * 16, i // 8 * 16))
im.save(OUT + '/cos.png')

# ------------------------------------------------------------ Flügel: 256x256, Ansatz links in der Mitte (0, 150)
S = 4; W = 256 * S
def new(): return Image.new('RGBA', (W, W), (0, 0, 0, 0))
def P(*p): return [(x * S, y * S) for x, y in p]
def blob(im, pts, fill, edge=None, w=1.2):
    l = new(); d = ImageDraw.Draw(l); d.polygon(P(*pts), fill=fill)
    if edge: d.line(P(*pts, pts[0], pts[1]), fill=edge, width=int(w * S), joint='curve')
    im.alpha_composite(l)
def bez(a, b, c, n=16): return [((1-t)**2*a[0]+2*(1-t)*t*b[0]+t*t*c[0], (1-t)**2*a[1]+2*(1-t)*t*b[1]+t*t*c[1]) for t in (i/n for i in range(n+1))]
def glow(im, r, k=1.0, col=None):
    a = im.split()[3].filter(ImageFilter.GaussianBlur(r * S)); a = a.point(lambda v: min(255, int(v * k)))
    b = im.filter(ImageFilter.GaussianBlur(r * S)) if col is None else Image.new('RGBA', im.size, col + (0,))
    b.putalpha(a); b.alpha_composite(im); return b
def feather(im, x, y, ang, L, wd, c0, c1, edge):
    ca, sa = math.cos(ang), math.sin(ang); left, right = [], []
    for i in range(13):
        t = i / 12; w = wd * math.sin(math.pi * min(1, .12 + t * .88)) ** .55 * (1 - .15 * t)
        px, py = x + ca * L * t, y + sa * L * t; left.append((px - sa * w, py + ca * w)); right.append((px + sa * w, py - ca * w))
    pts = left + right[::-1]
    m = Image.new('L', im.size, 0); ImageDraw.Draw(m).polygon(P(*pts), fill=255)
    yy, xx = np.mgrid[0:W:8, 0:W:8] / S; t = np.clip(((xx - x) * ca + (yy - y) * sa) / L, 0, 1)[..., None]
    col = (np.array(c0) * (1 - t) + np.array(c1) * t).astype('uint8'); g = Image.fromarray(col, 'RGB').resize((W, W), Image.BILINEAR).convert('RGBA'); g.putalpha(m); im.alpha_composite(g)
    d = ImageDraw.Draw(im); d.line(P(*pts, pts[0]), fill=edge, width=int(.9 * S)); d.line(P((x, y), (x + ca * L * .9, y + sa * L * .9)), fill=edge, width=int(.7 * S))
def feathered(cols, edge, n=11, bone=None):
    """cols(row, t) -> (Farbe innen, Farbe außen)"""
    im = new(); arm = bez((4, 150), (40, 62), (122, 46), 40)
    for row, (L0, L1, wd, k) in enumerate(((90, 140, 9.5, 1), (58, 92, 9, .92), (32, 48, 8, .8))):
        for i in range(n - row):
            t = i / (n - row - 1); x, y = arm[int(4 + t * 36)]; ang = math.radians(96 - 92 * t ** 1.15 - row * 3)
            c0, c1 = cols(row, t); feather(im, x, y, ang, (L0 + (L1 - L0) * t ** .8), wd, c0, c1, edge)
    d = ImageDraw.Draw(im); c = bone or cols(2, .5)[0]
    for i in range(40): d.ellipse(P((arm[i][0] - 6 + i * .07, arm[i][1] - 6 + i * .07), (arm[i][0] + 6 - i * .07, arm[i][1] + 6 - i * .07)), fill=c + (255,))
    return im
def membrane(skin0, skin1, bone, claw, bones=((238, 40), (246, 118), (196, 176), (120, 206)), wrist=(104, 40)):
    im = new(); root = (6, 150); tips = list(bones); pts = [root] + bez(root, (44, 60), wrist, 14)
    prev = tips[0]; pts.append(prev)
    for t in tips[1:]: 
        c = ((prev[0] + t[0]) / 2 * .72 + wrist[0] * .28, (prev[1] + t[1]) / 2 * .72 + wrist[1] * .28 + 6); pts += bez(prev, c, t, 12); prev = t
    pts += bez(prev, (62, 168), (6, 172), 12)
    m = Image.new('L', im.size, 0); ImageDraw.Draw(m).polygon(P(*pts), fill=255)
    yy, xx = np.mgrid[0:W:8, 0:W:8] / S; t = np.clip(np.hypot(xx - wrist[0], yy - wrist[1]) / 170, 0, 1)[..., None]
    g = Image.fromarray((np.array(skin0) * (1 - t) + np.array(skin1) * t).astype('uint8'), 'RGB').resize((W, W), Image.BILINEAR).convert('RGBA'); g.putalpha(m); im.alpha_composite(g)
    d = ImageDraw.Draw(im); dk = mix(skin0, (0, 0, 0), .35)
    for q in range(26): # Adern
        t = rnd.choice(tips); f = rnd.uniform(.25, .8); x, y = wrist[0] + (t[0] - wrist[0]) * f, wrist[1] + (t[1] - wrist[1]) * f; e = (x + rnd.uniform(-26, 14), y + rnd.uniform(6, 30))
        l = new(); ImageDraw.Draw(l).line(P(*bez((x, y), (x - 4, y + 12), e, 6)), fill=dk + (130,), width=S); l.putalpha(ImageChops.multiply(l.split()[3], m)); im.alpha_composite(l)
    d.line(P(*pts, pts[0]), fill=dk + (255,), width=int(1.6 * S), joint='curve')
    def lim(a, b, w0, w1, bend=0):
        for i in range(60):
            f = i / 59; x = a[0] + (b[0] - a[0]) * f; y = a[1] + (b[1] - a[1]) * f - math.sin(f * math.pi) * bend; w = w0 + (w1 - w0) * f
            d.ellipse(P((x - w, y - w), (x + w, y + w)), fill=mix(bone, (255, 255, 255), .12 * (1 - f)) + (255,))
    for t in tips: lim(wrist, t, 4, 1.2, 8)
    for i, (x, y) in enumerate(bez(root, (44, 60), wrist, 50)): w = 7 - i * .05; d.ellipse(P((x - w, y - w), (x + w, y + w)), fill=bone + (255,))
    d.polygon(P((wrist[0] - 7, wrist[1] + 2), (wrist[0] + 7, wrist[1]), (wrist[0] - 4, wrist[1] - 30)), fill=claw + (255,))
    return im
def lobes(up0, up1, lo0, lo1, border, spots, alpha=255):
    im = new()
    for pts, a, b, c in ((bez((4, 146), (60, 10), (206, 14), 24) + bez((206, 14), (262, 40), (196, 122), 20) + bez((196, 122), (120, 170), (4, 152), 20), up0, up1, (30, 130)),
                         (bez((4, 150), (110, 142), (176, 168), 18) + bez((176, 168), (190, 236), (122, 240), 18) + bez((122, 240), (40, 214), (4, 156), 18), lo0, lo1, (30, 160))):
        m = Image.new('L', im.size, 0); ImageDraw.Draw(m).polygon(P(*pts), fill=alpha)
        yy, xx = np.mgrid[0:W:8, 0:W:8] / S; t = np.clip(np.hypot(xx - c[0], yy - c[1]) / 190, 0, 1)[..., None]
        g = Image.fromarray((np.array(a) * (1 - t) + np.array(b) * t).astype('uint8'), 'RGB').resize((W, W), Image.BILINEAR).convert('RGBA'); g.putalpha(m); im.alpha_composite(g); d = ImageDraw.Draw(im)
        k = len(pts)
        for i in range(k // 6, k - k // 6, max(1, k // 9)): d.line(P((4, 150), pts[i]), fill=border + (170,), width=int(1.3 * S))
        d.line(P(*pts, pts[0]), fill=border + (255,), width=int((5 if alpha == 255 else 2) * S), joint='curve')
        if spots:
            for i in range(k // 6, k - k // 5, max(1, k // 14)): x, y = pts[i]; x += (c[0] - x) * .07; y += (c[1] - y) * .07; d.ellipse(P((x - 3, y - 3), (x + 3, y + 3)), fill=spots + (255,))
    return im
def cyber():
    im = new(); 
    for i in range(6):
        a = math.radians(80 - i * 24); L = 110 + i * 17 - (i == 5) * 20; x0, y0 = 14 + i * 9, 140 - i * 15; ca, sa = math.cos(a), math.sin(a); w = 11
        p = [(x0, y0), (x0 + ca * L * .3 - sa * w, y0 + sa * L * .3 + ca * w), (x0 + ca * L, y0 + sa * L), (x0 + ca * L * .75 + sa * w, y0 + sa * L * .75 - ca * w), (x0 + ca * L * .2 + sa * w, y0 + sa * L * .2 - ca * w)]
        blob(im, p, (18, 26, 44, 240), (40, 220, 255, 255), 2.2); blob(im, [(x0 + ca * L * .35, y0 + sa * L * .35), (x0 + ca * L * .8 + 1, y0 + sa * L * .8 + 1), (x0 + ca * L * .8, y0 + sa * L * .8)], (120, 245, 255, 255), (120, 245, 255, 255), 1.6)
    blob(im, [(2, 160), (10, 128), (70, 58), (78, 66), (22, 150)], (40, 50, 74, 255), (255, 70, 200, 255), 2)
    return glow(im, 3, .8)
def shards(c0, c1, edge):
    im = new(); r = random.Random(3)
    for i in range(15):
        t = i / 14; a = math.radians(66 - 110 * t + r.uniform(-4, 4)); L = 90 + 130 * math.sin(math.pi * min(1, .2 + t * .75)) * r.uniform(.8, 1); x0, y0 = 8 + t * 22, 156 - t * 34; ca, sa = math.cos(a), math.sin(a); w = r.uniform(7, 12); k = .72
        A, B, C, D = (x0, y0), (x0 + ca * L * k - sa * w, y0 + sa * L * k + ca * w), (x0 + ca * L, y0 + sa * L), (x0 + ca * L * k + sa * w, y0 + sa * L * k - ca * w)
        blob(im, [A, B, C], c0 + (225,)); blob(im, [A, C, D], c1 + (225,)); ImageDraw.Draw(im).line(P(A, B, C, D, A, C), fill=edge + (255,), width=S)
    return glow(im, 2.5, .6)
def bones():
    im = new(); d = ImageDraw.Draw(im); c = (238, 232, 214); dk = (120, 108, 90)
    def bone(a, b, w):
        for col, e in ((dk, 1.6), (c, 0)):
            d.line(P(a, b), fill=col + (255,), width=int((w * 2 + e * 2) * S)); n = math.atan2(b[1] - a[1], b[0] - a[0]) + math.pi / 2
            for q in (a, b):
                for s in (-1, 1): x, y = q[0] + math.cos(n) * w * .9 * s, q[1] + math.sin(n) * w * .9 * s; r = w * 1.25 + e; d.ellipse(P((x - r, y - r), (x + r, y + r)), fill=col + (255,))
    J = [(10, 150), (44, 82), (104, 44)]
    for t in ((238, 34), (248, 110), (206, 172), (134, 206)):
        m = (J[2][0] * .5 + t[0] * .5 + 4, J[2][1] * .5 + t[1] * .5 - 6); bone(m, t, 2.6); bone(J[2], m, 3.4)
    for q in range(4): bone((22 + q * 17, 126 - q * 22), (46 + q * 20, 196 - q * 18), 2.4)
    bone(J[0], J[1], 5); bone(J[1], J[2], 4.6); return im
def shell():
    im = new(); d = ImageDraw.Draw(im); d.ellipse(P((8, 8), (248, 248)), fill=(66, 98, 40, 255))
    for r in range(-2, 3):
        for q in range(-2, 3):
            x = 128 + q * 62 + (r % 2) * 31; y = 128 + r * 54; h = [(x + 31 * math.sin(k * math.pi / 3), y + 34 * math.cos(k * math.pi / 3)) for k in range(6)]; blob(im, h, (116, 160, 66, 255), (52, 76, 30, 255), 5)
    m = Image.new('L', im.size, 0); ImageDraw.Draw(m).ellipse(P((8, 8), (248, 248)), fill=255); im.putalpha(ImageChops.multiply(im.split()[3], m)); ImageDraw.Draw(im).ellipse(P((8, 8), (248, 248)), outline=(214, 190, 110, 255), width=12 * S); return im
def cloud():
    im = new(); d = ImageDraw.Draw(im)
    for x, y, r in ((70, 150, 48), (120, 118, 62), (176, 140, 54), (120, 160, 54)): d.ellipse(P((x - r, y - r), (x + r, y + r)), fill=(255, 255, 255, 235))
    return im.filter(ImageFilter.GaussianBlur(6 * S))
def saturn():
    im = new(); d = ImageDraw.Draw(im)
    for i in range(30): r = 124 - i * 1.4; d.ellipse(P((128 - r, 128 - r), (128 + r, 128 + r)), outline=mix((250, 220, 170), (170, 120, 90), (i * 7 % 10) / 10) + (230 if i % 9 else 60,), width=int(1.6 * S))
    return im
def heart():
    im = new(); p = [(128 + 7 * 16 * math.sin(a) ** 3, 118 - 7 * (13 * math.cos(a) - 5 * math.cos(2 * a) - 2 * math.cos(3 * a) - math.cos(4 * a))) for a in (i / 60 * 2 * math.pi for i in range(60))]
    blob(im, p, (255, 255, 255, 255)); return im
AR = [
 feathered(lambda r, t: ((255, 255, 255), (206, 222, 246)) if r < 2 else ((255, 250, 232), (255, 255, 255)), (150, 172, 210, 255)),
 membrane((120, 14, 22), (50, 4, 14), (34, 14, 20), (220, 200, 170)),
 membrane((40, 120, 70), (16, 60, 50), (20, 66, 44), (230, 220, 170)),
 glow(lobes((255, 200, 250), (140, 220, 255), (190, 255, 220), (255, 180, 240), (255, 255, 255), None, 165), 2, .5),
 glow(feathered(lambda r, t: ((255, 236, 120), (255, 74, 10)) if r == 0 else ((255, 246, 170), (255, 150, 20)), (200, 50, 0, 255)), 5, .8),
 lobes((60, 150, 255), (20, 40, 170), (90, 190, 255), (30, 60, 200), (10, 12, 26), (255, 255, 255)),
 cyber(), shards((190, 240, 255), (96, 180, 240), (240, 252, 255)),
 feathered(lambda r, t: ((58, 50, 78), (18, 16, 28)), (96, 74, 150, 255)),
 feathered(lambda r, t: (hsv(t * .85 + r * .06, .55, 1), hsv(t * .85 + r * .06 + .05, .85, .95)), (255, 255, 255, 200)),
 bones(), shards((230, 150, 255), (150, 60, 230), (255, 230, 255)), shell(), cloud(), saturn(), heart()]
at = Image.new('RGBA', (1024, 1024), (0, 0, 0, 0))
for i, a in enumerate(AR): at.paste(a.resize((252, 252), Image.LANCZOS), (i % 4 * 256 + 2, i // 4 * 256 + 2))
at.save(OUT + '/cosart.png', optimize=True); open(OUT + '/cosart.png.mcmeta', 'w').write('{"texture":{"blur":true}}')

# ------------------------------------------------------------ Umhänge: Bild 160x256 (10:16), dann in die Minecraft-Vorlage 64x32 (x8)
CW, CH = 320, 512
def grad(*cs):
    a = np.zeros((CH, CW, 3)); n = len(cs) - 1
    for y in range(CH): f = y / (CH - 1) * n; i = min(n - 1, int(f)); a[y, :] = np.array(cs[i]) * (1 - f + i) + np.array(cs[i + 1]) * (f - i)
    return Image.fromarray(a.astype('uint8'), 'RGB').convert('RGBA')
def noise(o=5, seed=0):
    r = np.random.RandomState(seed); a = np.zeros((CH, CW)); k = 0
    for i in range(o): n = 3 * 2 ** i; m = Image.fromarray((r.rand(int(n * 1.6), n) * 255).astype('uint8')).resize((CW, CH), Image.BICUBIC); a += np.asarray(m) / 255. / 1.8 ** i; k += 1 / 1.8 ** i
    return a / k
def over(im, f): l = Image.new('RGBA', im.size, (0, 0, 0, 0)); f(ImageDraw.Draw(l)); im.alpha_composite(l); return im
def bright(im, f, r=9): l = Image.new('RGBA', im.size, (0, 0, 0, 0)); f(ImageDraw.Draw(l)); im.alpha_composite(l.filter(ImageFilter.GaussianBlur(r))); im.alpha_composite(l); return im
def border(im, c, w=12): return over(im, lambda d: d.rectangle((0, 0, CW - 1, CH - 1), outline=c, width=w))
def pix(im, rows, x0, y0, s, pal): 
    d = ImageDraw.Draw(im)
    for j, r in enumerate(rows):
        for i, ch in enumerate(r):
            if ch in pal: d.rectangle((x0 + i * s, y0 + j * s, x0 + i * s + s - 1, y0 + j * s + s - 1), fill=pal[ch])
    return im
def stars(im, n, seed, c=(255, 255, 255), y1=CH):
    r = random.Random(seed); d = ImageDraw.Draw(im)
    for _ in range(n): x, y, q = r.uniform(0, CW), r.uniform(0, y1), r.choice((1, 1.5, 2, 3)); d.ellipse((x - q, y - q, x + q, y + q), fill=mix(c, (150, 180, 255), r.random() * .6) + (255,))
    return im
def c_galaxie():
    n, m = noise(5, 1), noise(5, 2); a = np.zeros((CH, CW, 3)); a[:] = (10, 6, 30); a += np.clip(n - .45, 0, 1)[..., None] * 3 * np.array((190, 60, 230)); a += np.clip(m - .5, 0, 1)[..., None] * 3 * np.array((40, 130, 255)); return stars(Image.fromarray(np.clip(a, 0, 255).astype('uint8'), 'RGB').convert('RGBA'), 150, 3)
def c_creeper():
    r = random.Random(2); im = Image.new('RGBA', (CW, CH)); d = ImageDraw.Draw(im)
    for y in range(16):
        for x in range(10): v = r.uniform(.75, 1.1); d.rectangle((x * 32, y * 32, x * 32 + 31, y * 32 + 31), fill=(int(70 * v), int(180 * v), int(70 * v), 255))
    return pix(im, [' XX  XX ', ' XX  XX ', '   XX   ', '  XXXX  ', '  XXXX  ', '  X  X  '], 32, 128, 32, {'X': (12, 30, 12, 255)})
def c_drache():
    im = grad((90, 8, 16), (30, 2, 10)); g = (240, 190, 70, 255)
    def f(d):
        for s in (-1, 1): d.polygon([(160 + s * 12, 200), (160 + s * 60, 120), (160 + s * 128, 96), (160 + s * 110, 160), (160 + s * 130, 210), (160 + s * 92, 208), (160 + s * 90, 260), (160 + s * 50, 232)], fill=g)
        d.polygon([(160, 110), (186, 150), (182, 250), (160, 400), (138, 250), (134, 150)], fill=g); d.polygon([(130, 128), (118, 82), (146, 110), (174, 110), (202, 82), (190, 128), (176, 168), (160, 186), (144, 168)], fill=g)
        d.ellipse((143, 128, 153, 138), fill=(120, 0, 0, 255)); d.ellipse((167, 128, 177, 138), fill=(120, 0, 0, 255)); d.polygon([(160, 400), (128, 440), (160, 428), (192, 440)], fill=g)
    return border(bright(im, f, 6), g)
def c_flammen():
    im = grad((14, 6, 12), (40, 8, 8))
    for k, c in enumerate(((180, 24, 0), (255, 96, 0), (255, 180, 30), (255, 244, 170))):
        r = random.Random(k)
        def f(d):
            for i in range(9 - k): x = (i + .5) * CW / (9 - k); h = (330 - k * 78) * r.uniform(.6, 1.05); w = 34 - k * 4; d.polygon([(x - w, CH), (x - w * .9, CH - h * .4), (x - w * .2, CH - h * .62), (x + r.uniform(-14, 14), CH - h), (x + w * .45, CH - h * .55), (x + w, CH - h * .3), (x + w, CH)], fill=c + (255,))
        im = bright(im, f, 8)
    return im
def c_eis():
    im = grad((225, 246, 255), (110, 190, 245), (40, 100, 200))
    def fl(d):
        r = random.Random(4)
        for x, y, q in ((160, 170, 92), (70, 370, 46), (250, 400, 56), (60, 60, 26), (270, 50, 30)):
            for k in range(6):
                a = k * math.pi / 3; e = (x + math.cos(a) * q, y + math.sin(a) * q); d.line((x, y) + e, fill=(255, 255, 255, 255), width=max(3, q // 13))
                for f in (.45, .7):
                    p = (x + math.cos(a) * q * f, y + math.sin(a) * q * f)
                    for s in (-1, 1): d.line(p + (p[0] + math.cos(a + s * .9) * q * .26, p[1] + math.sin(a + s * .9) * q * .26), fill=(255, 255, 255, 255), width=max(2, q // 18))
    return bright(im, fl, 7)
def c_sakura():
    im = grad((255, 214, 232), (246, 150, 192), (190, 80, 150)); r = random.Random(5)
    im = over(im, lambda d: [d.line(p, fill=(84, 44, 50, 255), width=w) for p, w in (((0, 70, 90, 110, 200, 90, 330, 150), 13), ((90, 110, 150, 190, 230, 220), 8), ((200, 90, 250, 40), 7))])
    def f(d):
        for _ in range(38):
            x, y, q = r.uniform(0, CW), r.choice((r.uniform(20, 240), r.uniform(0, CH))), r.uniform(9, 20)
            for k in range(5): a = k * 1.257 + r.random() * .2; X, Y = x + math.cos(a) * q * .6, y + math.sin(a) * q * .6; d.ellipse((X - q * .5, Y - q * .5, X + q * .5, Y + q * .5), fill=(255, 238, 246, 255))
            d.ellipse((x - q * .22, y - q * .22, x + q * .22, y + q * .22), fill=(255, 120, 170, 255))
    return over(im, f)
SKULL = ['  XXXXXX  ', ' XXXXXXXX ', 'XXXXXXXXXX', 'XX..XX..XX', 'XX..XX..XX', 'XXXX..XXXX', ' XXXXXXXX ', '  X.XX.X  ', '  X.XX.X  ']
def c_totenkopf(): im = grad((34, 34, 40), (10, 10, 14)); im = over(im, lambda d: [d.line(p, fill=(235, 235, 235, 255), width=20) for p in ((50, 330, 270, 420), (270, 330, 50, 420))]); return border(pix(im, SKULL, 50, 120, 22, {'X': (240, 240, 240, 255), '.': (16, 16, 20, 255)}), (200, 30, 40, 255))
def hrt(d, x, y, q, c): d.polygon([(x + q / 16 * 16 * math.sin(a) ** 3, y - q / 16 * (13 * math.cos(a) - 5 * math.cos(2 * a) - 2 * math.cos(3 * a) - math.cos(4 * a))) for a in (i / 40 * 2 * math.pi for i in range(40))], fill=c)
def c_herz(): im = grad((60, 6, 30), (150, 14, 60)); return bright(im, lambda d: (hrt(d, 160, 190, 96, (255, 70, 120, 255)), hrt(d, 142, 168, 28, (255, 190, 210, 255)), hrt(d, 80, 390, 34, (255, 120, 160, 255)), hrt(d, 236, 420, 42, (255, 90, 140, 255))), 14)
def c_blitz(): im = grad((12, 16, 46), (30, 20, 90), (8, 8, 24)); return bright(im, lambda d: d.polygon([(196, 40), (84, 270), (152, 270), (112, 470), (246, 208), (172, 208), (232, 40)], fill=(255, 226, 60, 255)), 22)
def c_regenbogen(): 
    a = np.zeros((CH, CW, 3)); yy, xx = np.mgrid[0:CH, 0:CW]; h = ((yy + xx * .5) / 560.) % 1
    i = (h * 6).astype(int); f = h * 6 - i; q = 1 - f; o = np.ones_like(f); z = np.zeros_like(f)
    for k, (r, g, b) in enumerate(((o, f, z), (q, o, z), (z, o, f), (z, q, o), (f, z, o), (o, z, q))): m = i == k; a[m] = np.dstack([r, g, b])[m]
    return border(Image.fromarray((255 * (.12 + .86 * a)).astype('uint8'), 'RGB').convert('RGBA'), (255, 255, 255, 255), 8)
def c_gold():
    im = grad((26, 24, 30), (8, 8, 12)); g = (236, 190, 86, 255)
    def f(d):
        for k in range(4): q = 118 - k * 30; d.polygon([(160, 230 - q * 1.35), (160 + q, 230), (160, 230 + q * 1.35), (160 - q, 230)], outline=g, width=5)
        for s in (-1, 1): d.arc((160 + s * 60 - 60, 380, 160 + s * 60 + 60, 500), 0, 360, fill=g, width=5)
    return border(border(over(im, f), g, 16), (26, 24, 30, 255), 6)
def c_matrix():
    im = grad((0, 18, 6), (0, 6, 2)); r = random.Random(9); d = ImageDraw.Draw(im)
    for x in range(8, CW, 24):
        y, L = r.randint(-100, 300), r.randint(8, 16)
        for k in range(L):
            Y = y + k * 24; f = k / L
            for j in range(5):
                for i in range(3):
                    if r.random() < .55: d.rectangle((x + i * 5, Y + j * 4, x + i * 5 + 3, Y + j * 4 + 2), fill=(200, 255, 210, 255) if k == L - 1 else (int(10 * f), int(60 + 190 * f), int(40 * f), 255))
    return im
def c_sonne():
    im = grad((40, 20, 90), (200, 50, 130), (255, 140, 60), (255, 200, 90)); d = ImageDraw.Draw(im); stars(im, 40, 2, y1=130)
    im = bright(im, lambda d: d.ellipse((80, 170, 240, 330), fill=(255, 236, 150, 255)), 16); d = ImageDraw.Draw(im)
    for k in range(5): d.rectangle((70, 262 + k * 16, 250, 262 + k * 16 + 2 + k * 1.6), fill=mix((230, 90, 100), (255, 150, 60), k / 5) + (255,))
    d.rectangle((0, 336, CW, CH), fill=(24, 12, 60, 255)); 
    for k in range(-9, 10): d.line((160 + k * 14, 336, 160 + k * 70, CH), fill=(255, 60, 190, 255), width=3)
    for k in range(8): y = 336 + (k / 7) ** 1.7 * 174; d.line((0, y, CW, y), fill=(255, 60, 190, 255), width=3)
    return im
CAT = ['X      X  ', 'XX    XX  ', 'XXXXXXXX  ', 'X.XXXX.X  ', 'X.XXXX.X  ', 'XXXooXXX X', ' XXXXXX  X', ' XXXXXXX X', ' XXXXXXXXX', ' X X  X X ']
def c_katze(): im = grad((255, 226, 236), (255, 180, 206)); r = random.Random(1); over(im, lambda d: [hrt(d, r.uniform(20, 300), r.uniform(20, 490), 12, (255, 255, 255, 255)) for _ in range(16)]); return border(pix(im, CAT, 40, 150, 24, {'X': (52, 46, 60, 255), '.': (150, 255, 150, 255), 'o': (255, 120, 150, 255)}), (255, 255, 255, 255))
def c_deutsch():
    im = Image.new('RGBA', (CW, CH)); d = ImageDraw.Draw(im); q = CH // 3 + 1
    for i, c in enumerate(((18, 18, 18), (214, 12, 22), (255, 206, 0))): d.rectangle((0, i * q, CW, i * q + q), fill=c + (255,))
    n = noise(4, 6); a = np.asarray(im).copy(); a[..., :3] = np.clip(a[..., :3] * (.82 + .32 * n[..., None]), 0, 255); return Image.fromarray(a)
def c_weihnacht():
    im = grad((160, 14, 26), (100, 4, 16)); r = random.Random(3); g = (24, 110, 60, 255)
    def f(d):
        for k in range(4): y = 120 + k * 62; w = 46 + k * 26; d.polygon([(160, y - 50), (160 + w, y + 50), (160 - w, y + 50)], fill=g)
        d.rectangle((144, 356, 176, 392), fill=(110, 66, 34, 255))
        for _ in range(26): y = r.uniform(110, 350); w = (y - 90) * .42; x = 160 + r.uniform(-w, w) * .8; q = 6; d.ellipse((x - q, y - q, x + q, y + q), fill=r.choice(((255, 210, 60, 255), (255, 80, 80, 255), (90, 170, 255, 255))))
        d.polygon([(160 + 24 * math.cos(k * math.pi / 5 - math.pi / 2) * (1 if k % 2 == 0 else .42), 66 + 24 * math.sin(k * math.pi / 5 - math.pi / 2) * (1 if k % 2 == 0 else .42)) for k in range(10)], fill=(255, 224, 90, 255))
    im = bright(im, f, 5); d = ImageDraw.Draw(im); d.rectangle((0, 0, CW, 26), fill=(250, 250, 250, 255)); d.rectangle((0, CH - 40, CW, CH), fill=(250, 250, 250, 255))
    for _ in range(60): x, y = r.uniform(0, CW), r.uniform(0, CH); d.ellipse((x - 3, y - 3, x + 3, y + 3), fill=(255, 255, 255, 220))
    return im
def c_neon():
    im = grad((10, 8, 24), (18, 8, 40)); 
    def f(d):
        for k in range(5): y = 90 + k * 74; c = mix((0, 240, 255), (255, 40, 210), k / 4) + (255,); d.line((30, y, 160, y + 74, 290, y), fill=c, width=12, joint='curve')
    return border(bright(im, f, 12), (0, 240, 255, 255), 6)
def c_kumpel(): return border(grad((90, 60, 190), (40, 22, 110)), (255, 214, 90, 255), 14)
CAPES = dict(galaxie=c_galaxie, creeper=c_creeper, drache=c_drache, flammen=c_flammen, eis=c_eis, sakura=c_sakura, totenkopf=c_totenkopf, herz=c_herz, blitz=c_blitz, regenbogen=c_regenbogen, gold=c_gold, matrix=c_matrix, sonne=c_sonne, katze=c_katze, deutschland=c_deutsch, weihnachten=c_weihnacht, neon=c_neon, kumpel=c_kumpel)
prev = Image.new('RGB', (9 * 130, 420), (60, 60, 70))
for i, (k, f) in enumerate(CAPES.items()):
    a = f(); q = 8; t = Image.new('RGBA', (64 * q, 32 * q), (0, 0, 0, 0)); face = a.resize((10 * q, 16 * q), Image.LANCZOS); edge = face.resize((1, 16 * q), Image.BOX)
    t.paste(face, (1 * q, 1 * q)); t.paste(face, (12 * q, 1 * q)); t.paste(edge.resize((q, 16 * q)), (0, q)); t.paste(edge.resize((q, 16 * q)), (11 * q, q))
    t.paste(face.crop((0, 0, 10 * q, 2)).resize((10 * q, q)), (q, 0)); t.paste(face.crop((0, 16 * q - 2, 10 * q, 16 * q)).resize((10 * q, q)), (11 * q, 0))
    # Elytra: gleiches Muster in Flügelform
    big = a.resize((10 * q, 20 * q), Image.LANCZOS); m = Image.new('L', (40 * q, 80 * q), 0); u = 4 * q
    ImageDraw.Draw(m).polygon([(0, 0), (6 * u, 0), (8.4 * u, 1 * u), (10 * u, 4 * u), (10 * u, 13 * u), (8.8 * u, 17 * u), (6 * u, 19.6 * u), (3.6 * u, 20 * u), (2 * u, 16 * u), (.8 * u, 10 * u), (0, 5 * u)], fill=255); m = m.resize((10 * q, 20 * q), Image.LANCZOS).point(lambda v: 255 if v > 110 else 0)
    w = big.copy(); w.putalpha(m); t.paste(w, (24 * q, 2 * q)); w2 = w.transpose(Image.FLIP_LEFT_RIGHT); t.paste(w2, (36 * q, 2 * q)); s = edge.resize((2 * q, 20 * q)); t.paste(s, (34 * q, 2 * q)); t.paste(s, (22 * q, 2 * q)); t.paste(big.crop((0, 0, 10 * q, 2 * q)), (24 * q, 0))
    t.quantize(200, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE).save(f'{OUT}/cape/{k}.png', optimize=True); prev.paste(a.convert('RGB').resize((125, 200)), (i % 9 * 130, i // 9 * 210))
if os.environ.get('PREVIEW'):
    prev.save(os.environ['PREVIEW'] + '/capes.png'); b = Image.new('RGBA', at.size, (70, 76, 90, 255)); b.alpha_composite(at); b.convert('RGB').save(os.environ['PREVIEW'] + '/cosart.png')
