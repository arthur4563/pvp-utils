"""Federn und Flughäute in hoher Auflösung für die HD-Flügel: python3 tools/cos/feathers.py [Vorschau-Ordner]
wings.png / wings_g.png (1024x1024): Reihe 0-383 Federn (je 48x192, drei Formen pro Sorte), 384-639 Flughäute (256x256), 640-895 Knochen (32x256)."""
import sys, os, math
import numpy as np
from PIL import Image
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from lib import rgb, noise
T = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../src/main/resources/assets/pvputils/textures/cos'); Q = 3
def mixc(stops, t):
    p = np.array([s[0] for s in stops]); c = np.array([rgb(s[1]) for s in stops]); return np.stack([np.interp(t, p, c[:, i]) for i in range(3)], -1)
def feather(shape, seed, stops, glow=None, rachis=0xFFFFFF, barb=.16, extra=None, tech=False):
    """shape 0 = Schwungfeder (schmal, Spitze eingeschnitten), 1 = Armschwinge (breit, rund), 2 = Deckfeder (kurz, rund)."""
    W, H = 48 * Q, 192 * Q; y, x = np.mgrid[0:H, 0:W].astype(float); v = (y + .5) / H; r = np.random.RandomState(seed); bow = .10 * np.sin(v * 2.6) * (1 if shape == 0 else .6); u = (x + .5) / W * 2 - 1 - bow + .05
    lead, trail = ((.50, .86), (.72, .88), (.84, .86))[shape]; s = np.clip(v / (.16, .13, .2)[shape], 0, 1) ** .55; tip = (.62, .74, .60)[shape]; e = np.clip((v - tip) / (1 - tip - .012), 0, 1); round_ = np.sqrt(np.clip(1 - e ** (1.7, 2.6, 2.1)[shape], 0, 1))
    side = np.where(u < 0, lead, trail); 
    if shape == 0: side = side * np.where((u > 0) & (v > .55), 1 - .34 * np.clip((v - .55) / .12, 0, 1), 1)
    w = np.maximum(.045 * (v < .985), side * s * round_); w = np.where(v < .035, .05, w); a = np.abs(u) / np.maximum(w, 1e-6)
    d = v * H / Q - np.abs(u) * (30 if not tech else 0); lines = .5 + .5 * np.sin(d * 2.1 + noise(W, H, seed + 1, 30, 60) * 5); fine = noise(W, H, seed + 2, 2.2, 5)
    M = np.abs(u) < w
    for _ in range(0 if tech else (5, 4, 2)[shape]):  # Lücken, wo die Äste auseinandergehen
        v0, sd, dp = r.uniform(.32, .93), r.choice([-1, 1]), r.uniform(.25, .6); k = np.abs(v - np.abs(u) * .19 - v0); M &= ~((np.sign(u) == sd) & (a > 1 - dp) & (k < .009 * (a - 1 + dp) / dp + .001))
    M &= ~((a > .93) & (lines < .28) & (not tech)); t = np.clip(v + (fine - .5) * .06, 0, 1); c = mixc(stops, t)
    L = .90 + barb * (lines - .5) + .10 * (fine - .5) + np.where(u < 0, .10 * (1 - a), -.04 - .13 * a) - .20 * np.clip(.2 - v, 0, .2) / .2 + .10 * np.clip((a - .8) / .2, 0, 1) * (u < 0)
    rl = np.exp(-(u / (.055 * (1.15 - v * .8))) ** 2); sh = np.exp(-((u - .1) / .07) ** 2) * .22; L = L - sh * (1 - rl)
    if tech:
        L = .86 + .10 * (np.abs(u) < w * .55) - .28 * (np.abs(np.abs(u) - w * .56) < .035) + .05 * (fine - .5) - .3 * ((np.abs((v * 7) % 1 - .5) < .022) & (np.abs(u) < w * .55))
    c = c * L[..., None]; c = c * (1 - rl[..., None] * .75) + rgb(rachis) * rl[..., None] * .75; g = np.zeros((H, W))
    if extra: c, g = extra(c, g, u, v, a, w, W, H, seed)
    if glow is not None: g = np.maximum(g, glow(v, a, rl, u))
    rgba = np.dstack([np.clip(c, 0, 255), M * 255.]); gl = np.dstack([np.clip(c * 1.05 + 8, 0, 255), np.clip(g, 0, 1) * M * 255])
    dn = lambda im: np.asarray(Image.fromarray(im.astype('uint8'), 'RGBA').resize((48, 192), Image.BOX)).copy(); A, G = dn(rgba), dn(gl)
    fill = Image.fromarray(np.clip(c, 0, 255).astype('uint8')).resize((48, 192), Image.BOX); A[..., :3] = np.where(A[..., 3:] > 250, A[..., :3], np.asarray(fill)); A[..., 3] = np.where(A[..., 3] > 118, 255, 0); G[..., 3] = np.where(A[..., 3] > 0, G[..., 3], 0); return A, G
def stars(c, g, u, v, a, w, W, H, seed):
    fb = lambda k: sum(noise(W, H, seed + k + i, 70 / 2 ** i, 110 / 2 ** i) / 1.8 ** i for i in range(5)) / 2.1; n, m = np.clip((fb(7) - .5) * 1.9 + .5, 0, 1), np.clip((fb(27) - .5) * 1.9 + .5, 0, 1); c = c * .55 + np.clip(n - .4, 0, 1)[..., None] * 1.6 * rgb(0x9A4CFF) + np.clip(m - .5, 0, 1)[..., None] * 1.7 * rgb(0x2CA0FF); r = np.random.RandomState(seed); s = np.zeros((H, W)); y, x = np.mgrid[0:H, 0:W]
    for _ in range(26): cx, cy, q = r.uniform(0, W), r.uniform(0, H), r.choice([1.4, 2, 3.2], p=[.5, .35, .15]); s = np.maximum(s, np.exp(-((x - cx) ** 2 + (y - cy) ** 2) / (q * q * 1.6)))
    rim = np.clip((a - .82) / .18, 0, 1) ** 2; c = c * (1 - s[..., None]) + 255 * s[..., None]; c = c * (1 - rim[..., None] * .8) + rgb(0xB48CFF) * rim[..., None] * .8; return c, np.clip(s + rim * .8 + np.clip(n - .5, 0, 1) * 1.1, 0, 1)
def bands(c, g, u, v, a, w, W, H, seed):
    k = np.sin(v * 34 + np.abs(u) * 2.2 + noise(W, H, seed, 30, 40) * 1.6); b = np.clip(k * 2.6, 0, 1) * (v > .14) * (v < .9); c = c * (1 - .52 * b[..., None]); return c, g
def iris(c, g, u, v, a, w, W, H, seed):
    p = v * 3.2 + u * .5 + noise(W, H, seed, 40, 60) * .8; col = np.stack([.5 + .5 * np.sin(p * 2.1 + o) for o in (0, 2.1, 4.2)], -1) * 255; return c * .80 + col * np.array([.12, .2, .26]) * (1 - np.clip(a, 0, 1)[..., None] * .4), g
def opal(c, g, u, v, a, w, W, H, seed):
    p = v * 2.6 + u * .35 + noise(W, H, seed, 60, 90) * .7; col = np.stack([.72 + .28 * np.sin(p * 2.4 + o) for o in (.4, 2.9, 4.6)], -1) * 255; k = (.25 + .5 * v)[..., None]; return c * (1 - k) + col * k * (c.mean(-1, keepdims=True) / 235), g
def ice(c, g, u, v, a, w, W, H, seed):
    f = np.abs(((v * 9 + np.abs(u) * 1.6) % 1) - .5); cr = np.clip(1 - f * 14, 0, 1); rim = np.clip((a - .8) / .2, 0, 1) ** 1.5; c = c + cr[..., None] * 40; c = c * (1 - rim[..., None]) + rgb(0xF0FCFF) * rim[..., None]; return c, np.clip(rim * .9 + cr * .35 + v * .3, 0, 1)
def neon(col):
    def f(c, g, u, v, a, w, W, H, seed): e = ((np.abs(u) < .06) & (v > .16) & (v < .86)) | ((a > .86) & (v > .3)); c = np.where(e[..., None], rgb(col), c); return c, e * 1.
    return f
KINDS = [  # Reihenfolge = Nummer im Spiel
    ('seraph', [(0, 0xE8DCC0), (.35, 0xFFF9EA), (.7, 0xFFF2CC), (1, 0xFFD67A)], dict(glow=lambda v, a, r, u: .25 + .6 * np.clip(v - .55, 0, 1), rachis=0xFFE9B0)),
    ('erzengel', [(0, 0xC6CEDC), (.3, 0xF4F7FC), (.8, 0xFFFFFF), (.9, 0xF2D48A), (1, 0xDDA83A)], dict(glow=lambda v, a, r, u: .16 + 0 * v, rachis=0xF6E6BC)),
    ('gefallen', [(0, 0x14121A), (.55, 0x201C28), (.78, 0x4A1220), (1, 0xFF2A3C)], dict(glow=lambda v, a, r, u: np.clip(v - .66, 0, 1) * 2.8, rachis=0x5A4A58)),
    ('prime', [(0, 0x8E1208), (.35, 0xE8360E), (.68, 0xFF8A1A), (1, 0xFFE97A)], dict(glow=lambda v, a, r, u: .35 + .65 * v, rachis=0xFFE08A)),
    ('eis', [(0, 0x2A6AC0), (.45, 0x6AB8F2), (1, 0xD4F4FF)], dict(extra=ice, rachis=0xF4FEFF)),
    ('nova', [(0, 0x120A2E), (.5, 0x2A1460), (1, 0x3A1C8A)], dict(extra=stars, rachis=0x9A7CFF)),
    ('rabe', [(0, 0x1C1E26), (.5, 0x262A36), (1, 0x14161E)], dict(extra=iris, rachis=0x5A6274)),
    ('falke', [(0, 0xE8D4B0), (.3, 0xC08A54), (.8, 0x8A5830), (1, 0x5A3820)], dict(extra=bands, rachis=0xF0DCB4)),
    ('cyber', [(0, 0x2A2F3C), (.6, 0x3A4152), (1, 0x20242E)], dict(extra=neon(0x2CF0FF), rachis=0x3A4152, tech=True)),
    ('opal', [(0, 0xE4DCEC), (.5, 0xFAF4FC), (1, 0xFFFFFF)], dict(extra=opal, glow=lambda v, a, r, u: .3 * v, rachis=0xFFFFFF))]
def membrane(seed, c0, c1, vein, vg, scale):
    N = 512; y, x = np.mgrid[0:N, 0:N].astype(float); t, r = (x + .5) / N, (y + .5) / N; n = sum(noise(N, N, seed + i, 90 / 2 ** i, 90 / 2 ** i) / 1.7 ** i for i in range(5)) / 2.3; c = mixc([(0, c0), (.55, c1), (1, c0 if scale else c1)], np.clip(r + (n - .5) * .25, 0, 1)); L = .72 + .5 * (n - .4) + .22 * np.sin(np.pi * t) - .32 * np.exp(-((r - 1) / .05) ** 2); L += .10 * np.sin(t * 46 + n * 7) * r * .5
    V = np.zeros((N, N)); R = np.random.RandomState(seed)
    def branch(tt, rr, dt, L_, w, d):
        nonlocal V; k = int(L_ * 260)
        for i in range(k):
            f = i / k; qx, qy = tt * N, rr * N; q = max(.8, w * (1 - f * .7)); x0, x1, y0, y1 = int(max(0, qx - 9)), int(min(N, qx + 10)), int(max(0, qy - 9)), int(min(N, qy + 10))
            if x1 > x0 and y1 > y0: yy, xx = np.mgrid[y0:y1, x0:x1]; V[y0:y1, x0:x1] = np.maximum(V[y0:y1, x0:x1], np.exp(-((xx - qx) ** 2 + (yy - qy) ** 2) / (q * q)))
            rr += 1 / 260; tt += dt / 260 + R.uniform(-.0022, .0022)
            if d and R.rand() < .016: branch(tt, rr, dt + R.choice([-1, 1]) * R.uniform(.35, .8), (L_ - i / 260) * .6, q * .7, d - 1)
    for tt in (.22, .5, .78): branch(tt, .06, R.uniform(-.1, .1), .9, 3.6, 2)
    c = c * L[..., None]; hi = np.roll(V, 2, 1); c = c * (1 - V[..., None] * .75) + rgb(vein) * V[..., None] * .75 + np.clip(hi - V, 0, 1)[..., None] * -26; h = np.clip((n - .73) * 30, 0, 1) * (r > .55) if scale == 2 else np.zeros((N, N)); M = 255 * (h < .5)
    g = np.clip(V * vg + (np.clip(np.sin(np.pi * t), 0, 1) * r * .25 * vg), 0, 1); rim = np.clip((h if scale == 2 else 0) * 1. + 0, 0, 1); A = np.dstack([c.clip(0, 255), M * np.ones((N, N))]); G = np.dstack([np.clip(c * .4 + rgb(vein) * .7, 0, 255), g * 255 * (M > 0)]); return [np.asarray(Image.fromarray(k.astype('uint8'), 'RGBA').resize((256, 256), Image.LANCZOS)).copy() for k in (A, G)]
def bonecell(seed, c, tipc, scales=True):
    W, H = 32, 256; y, x = np.mgrid[0:H, 0:W].astype(float); v = y / H; n = noise(W, H, seed, 4, 9); col = mixc([(0, c), (.86, c), (.92, tipc), (1, tipc)], v); L = .78 + .4 * (n - .5); row = np.floor(y / 6); L += (.18 * (((x + (row % 2) * 4) % 8) / 8) - .16 * ((y % 6) < 1.5)) * (v < .88) * scales; L -= .12 * ((y % 11) < 2) * (v > .9); return np.dstack([np.clip(col * L[..., None], 0, 255), np.full((H, W), 255.)]).astype('uint8')
if __name__ == '__main__':
    A, G = np.zeros((1024, 1024, 4), 'uint8'), np.zeros((1024, 1024, 4), 'uint8')
    for i, (nm, st, kw) in enumerate(KINDS):
        for s in range(3): a, g = feather(s, 100 + i * 10 + s, st, **kw); k = i * 3 + s; X, Y = k % 21 * 48, k // 21 * 192; A[Y:Y + 192, X:X + 48] = a; G[Y:Y + 192, X:X + 48] = g
    for i, (c0, c1, vc, vg, sc, bc, tc) in enumerate(((0x5A1A12, 0xB8401E, 0xFFB04A, .35, 1, 0x3A1A16, 0xE8D8B0), (0x2A0610, 0x8E1024, 0xFF3A2A, 1, 2, 0x1C1016, 0xB8A898), (0x0C0818, 0x281046, 0xB44CFF, 1, 2, 0x16121E, 0x9A8CB4), (0x0E3A34, 0x1E8A70, 0x7CFFD0, .6, 1, 0x143A34, 0xE0E8C8))):
        a, g = membrane(300 + i * 17, c0, c1, vc, vg, sc); A[384:640, i * 256:i * 256 + 256] = a; G[384:640, i * 256:i * 256 + 256] = g; A[640:896, i * 32:i * 32 + 32] = bonecell(400 + i, bc, tc)
    I = lambda a, q: Image.fromarray(a, 'RGBA'); I(A, 0).save(T + '/wings.png', optimize=True); G[G[..., 3] < 6] = 0; I(G, 0).resize((512, 512), Image.BOX).save(T + '/wings_g.png', optimize=True)
    if len(sys.argv) > 1: b = Image.new('RGB', (1024, 896), (58, 60, 74)); im = I(A, 0).crop((0, 0, 1024, 896)); b.paste(im, (0, 0), im); gg = I(G, 0).crop((0, 0, 1024, 896)); b.paste(gg, (0, 0), gg); b.save(sys.argv[1] + '/fe.png')
