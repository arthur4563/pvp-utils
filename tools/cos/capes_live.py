"""Umhänge mit laufendem Bild: vier Teile nebeneinander (je 80x128): Hintergrund fest, Ebene 1 und 2 laufen, Vordergrund fest."""
from capes import *
from capes import layer as big
def out(p, bg, l1, l2, top):
    def q(a): a = np.asarray(a, float); a = a if a.shape[2] == 4 else np.dstack([a, np.full((H, W), 255.)]); p = a.copy(); p[..., :3] *= p[..., 3:] / 255; s = np.asarray(Image.fromarray(p.clip(0, 255).astype('uint8'), 'RGBA').resize((80, 128), Image.BOX)).astype(float); s[..., :3] = np.where(s[..., 3:] > 0, s[..., :3] * 255 / np.maximum(s[..., 3:], 1), 0); return s.clip(0, 255).astype('uint8')
    Image.fromarray(np.hstack([q(v) for v in (bg, l1, l2, top)]), 'RGBA').save(p, optimize=True)
E0 = np.zeros((H, W, 4))
def wrapd(f):
    """Zeichnet f dreimal versetzt, damit die Ebene oben und unten nahtlos zusammenpasst."""
    im = Image.new('L', (W * 2, H * 2), 0); d = ImageDraw.Draw(im); [f(d, o) for o in (-H, 0, H)]; return np.asarray(im.resize((W, H), Image.LANCZOS)) / 255.
def rgba(m, c): return np.dstack([np.full((H, W, 3), 1.) * (rgb(c) if isinstance(c, int) else c), np.clip(m, 0, 1) * 255])
def sterne(p):
    bg = nebula()[0] * .8; r = np.random.RandomState(4); tr1, tr2 = [(r.uniform(-60, 300), r.uniform(0, H), r.uniform(50, 95)) for _ in range(5)], [(r.uniform(-60, 300), r.uniform(0, H), r.uniform(26, 44)) for _ in range(9)]
    def streak(tr, w):
        a = np.zeros((H, W))
        for x, y, L in tr:
            for o in (-H, 0, H): t = ((xx - x) * -.42 + (yy - y - o) * .907); s = np.abs((xx - x) * .907 + (yy - y - o) * .42); k = np.clip(1 + t / L, 0, 1) * (t < 0); a = np.maximum(a, k ** 2 * np.exp(-(s / (w * (.3 + .7 * k))) ** 2)); a = np.maximum(a, np.exp(-((xx - x) ** 2 + (yy - y - o) ** 2) / (w * 2.4) ** 2))
        return a
    a, b = streak(tr1, 3.4), streak(tr2, 1.9); out(p, bg, rgba(b, 0xA8C8FF), rgba(a, 0xFFF6D8), over(E0[..., :3], Z, 0)[..., :1].repeat(4, 2) * 0)
def tile(s1, s2, seed, o=4):
    a = np.zeros((H, W))
    for i in range(o): n = noise(W, H // 2 ** 0, seed + i, s1 / 2 ** i, s2 / 2 ** i); f = np.clip(yy / 90, 0, 1); a += (n * f + np.roll(n, 90, 0) * 0 + noise(W, H, seed + i, s1 / 2 ** i, s2 / 2 ** i)[::-1] * (1 - f) * 1.) / 1.8 ** i
    e = 70; w = np.clip((yy - (H - e)) / e, 0, 1); a = a * (1 - w) + np.roll(a, H - e, 0) * 0 * w + np.take(a, (yy[:, 0] - (H - e)).astype(int) % H, 0)[:, :] * 0 * w + (a[0][None] * w); return a / a.max()
def lava(p):
    n = tile(60, 90, 3); m = tile(26, 60, 13); k = np.clip((n * .6 + m * .4 - .3) * 1.9, 0, 1); f = np.stack([np.interp(k, [0, .35, .7, 1], [c[i] for c in ((120, 14, 4), (216, 52, 8), (255, 132, 24), (255, 232, 130))]) for i in range(3)], -1); d, i = voronoi(26, 31); w = fbm(4, 8); d = d + (w - .5) * 20; c = grad(0x2A2028, 0x17121A) * (.7 + .6 * noise(W, H, 6, 6, 6)[..., None]) * (.8 + .4 * ((i * 37 % 11) / 11.))[..., None]; hot = np.clip(1 - (d - 11) / 7, 0, 1); c = over(c, hot * .7, 0xE8481A); al = np.clip((d - 10) / 2, 0, 1); bub = wrapd(lambda q, o: [q.ellipse(P([(x - s, y + o - s), (x + s, y + o + s)]), fill=255) for x, y, s in zip(*np.random.RandomState(6).rand(3, 40) * np.array([[W], [H], [7]]) + np.array([[0], [0], [2]]))]); out(p, f, np.dstack([f, np.full((H, W), 255.)]), rgba(blur(bub, 2) * .8, 0xFFF0A8), np.dstack([c, al * 255]))
GL = ['01110100011001110101110011000101110', '00100011000010000100001000010001110', '11111000100010000010000011000101110', '00010001100101010010111110001000010', '11111100001111000001000011000101110', '01110100011000101110100011000101110', '11111000010001000100010000100001000', '10001100010101000100010101000110001', '10001110011010110011100011000110001', '01110100001000001110000010000111110', '11111001000010000100001000010000100', '10001010100010011111001000010000100']
def matrix(p):
    r = np.random.RandomState(9); bg = grad(0x020A06, 0x04140C, 0x020806); q = 3; cw, ch = 20, 32
    def rain(cols, dim):
        a, wh = np.zeros((H, W)), np.zeros((H, W))
        for c in cols:
            L = r.randint(7, 13); y0 = r.randint(0, 16)
            for k in range(L):
                g = GL[r.randint(len(GL))]; b = (1 - k / L) ** 1.1 * dim; Y = (y0 - k) % 16 * ch
                for i, ch_ in enumerate(g):
                    if ch_ == '1': X = c * cw + 2 + (i % 5) * q; yy_ = Y + 4 + (i // 5) * q; a[yy_:yy_ + q, X:X + q] = np.maximum(a[yy_:yy_ + q, X:X + q], b); k == 0 and wh.__setitem__((slice(yy_, yy_ + q), slice(X, X + q)), 1)
        c = np.full((H, W, 3), 1.) * rgb(0x1EE86A); c = over(c, wh, 0xE8FFF0); return np.dstack([c, np.clip(a + blur(a, 3) * .5, 0, 1) * 255])
    out(p, bg, rain(range(0, 16, 1), .42), rain([0, 2, 3, 5, 7, 8, 10, 12, 13, 15], 1), E0)
def schnee(p):
    a = grad(0x0E1A3C, 0x24407A, 0x5A7EB4); mo = layer(lambda d: d.ellipse(P([(196, 44), (262, 110)]), fill=255)); a = over(a, blur(mo, 16) * .6, 0xDCE8FF); a = over(a, mo, 0xF4F6FF); fg = np.zeros((H, W, 3)); al = np.zeros((H, W)); r = np.random.RandomState(8)
    for k, (c, b, am) in enumerate(((0x3A5488, 340, 60), (0x6A88B8, 402, 40))): ln = b - am * (noise(W, 1, 40 + k, 60, 1)[0] * 1.6 - .5); a = over(a, np.clip(yy - ln[None], 0, 1), c)
    def fir(d, x, y, h): [d.polygon(P([(x, y - h + i * h * .2), (x + h * (.12 + i * .06), y - h * .62 + i * h * .2), (x - h * (.12 + i * .06), y - h * .62 + i * h * .2)]), fill=255) for i in range(4)]
    tr = [(40, 470, 150), (96, 484, 104), (286, 476, 170), (232, 490, 96), (150, 496, 70)]; m = layer(lambda d: [fir(d, *t) for t in tr]); sn = np.clip(m - np.roll(m, 9, 0), 0, 1); fg = over(np.full((H, W, 3), 1.) * rgb(0x12243C), sn, 0xF4F8FF); gr = np.clip(yy - (468 + 8 * np.sin(xx / 40)), 0, 1); fg = over(fg, gr, 0xEAF2FF); al = np.maximum(m, gr)
    dots = lambda n, lo, hi, s: wrapd(lambda d, o: [d.ellipse(P([(x - q, y + o - q), (x + q, y + o + q)]), fill=255) for x, y, q in [(R.uniform(0, W), R.uniform(0, H), R.uniform(lo, hi)) for R in [np.random.RandomState(s + i) for i in range(n)]]]); out(p, a, rgba(dots(70, 1.6, 3, 100) * .75, 0xFFFFFF), rgba(blur(dots(30, 3.6, 6.4, 300), 1), 0xFFFFFF), np.dstack([fg, al * 255]))
def tiefsee(p):
    a = grad(0x1E9AC0, 0x0E5C94, 0x062A58, 0x031430); [None for _ in ()]; ry = np.clip(np.sin(xx / 24 - yy / 90) * np.sin(xx / 41 + 1 - yy / 130), 0, 1) * np.clip(1 - yy / 330, 0, 1); a = over(a, ry * .45, 0xA8F0FF); R = np.random.RandomState(5)
    def ray_(d): pts = [(160, 150), (196, 160), (262, 196), (300, 236), (236, 226), (190, 232), (172, 246), (160, 250)]; d.polygon(P(curve(pts, 10)), fill=255); d.polygon(P(curve([(320 - x, y) for x, y in pts], 10)), fill=255); d.line(P(curve([(160, 246), (156, 300), (170, 350), (160, 392)], 10)), fill=255, width=7)
    m = layer(ray_); a = over(a, blur(m, 6) * .5, 0x021024); a = over(a, m, 0x16385E); a = over(a, layer(lambda d: [d.ellipse(P([(160 + s * u - 5, v - 5), (160 + s * u + 5, v + 5)]), fill=255) for s in (1, -1) for u, v in ((40, 190), (74, 206), (22, 214), (104, 220))]), 0x7CD8F0); a = over(a, layer(lambda d: [d.line(P(curve([(x, 520), (x + 14 * s, 470), (x - 10 * s, 430), (x + 8 * s, 520 - h)], 10)), fill=255, width=16, joint='curve') for x, h, s in ((24, 150, 1), (54, 100, -1), (294, 170, -1), (262, 96, 1), (84, 60, 1))]), 0x0C5A4A)
    ring = lambda n, lo, hi, s: wrapd(lambda d, o: [(d.ellipse(P([(x - q, y + o - q), (x + q, y + o + q)]), outline=255, width=max(3, int(q * .7))), d.ellipse(P([(x - q * .5, y + o - q * .6), (x - q * .1, y + o - q * .2)]), fill=255)) for x, y, q in [(k.uniform(8, W - 8), k.uniform(0, H), k.uniform(lo, hi)) for k in [np.random.RandomState(s + i) for i in range(n)]]]); out(p, a, rgba(ring(26, 2.6, 5, 40) * .7, 0xC8F6FF), rgba(ring(13, 7, 13, 90) * .95, 0xE8FCFF), E0)
LIVE = dict(sterne=sterne, lava=lava, matrix=matrix, schnee=schnee, tiefsee=tiefsee)
def make(outd): [f(f'{outd}/{k}_l.png') for k, f in LIVE.items()]
