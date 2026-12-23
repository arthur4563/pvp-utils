"""Zeichnet alle Grafiken für die Pop-/Kill-Effekte (komplett selbst erzeugt) in einen Atlas.
Aufruf: python3 tools/fx_atlas.py   ->  assets/pvputils/textures/fx/atlas.png"""
import math, random
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

S = 4                       # vierfach groß zeichnen, dann verkleinern (weiche Kanten)
A = Image.new("RGBA", (1024, 2176), (255, 255, 255, 0))
random.seed(7)


def put(cx, cy, img): A.paste(img, (cx * 128, cy * 128))


def finish(mask, n, glow=6, power=.75, shade=None):
    """Weiße Form mit weichem Schein. shade: Graustufen-Bild für Licht und Schatten."""
    m = np.asarray(mask.resize((n, n), Image.LANCZOS), float) / 255
    g = np.asarray(mask.filter(ImageFilter.GaussianBlur(glow * S)).resize((n, n), Image.LANCZOS), float) / 255
    a = np.maximum(m, np.clip(g * 1.6, 0, 1) * power * (1 - m))
    yy, xx = np.mgrid[0:n, 0:n]                       # zum Rand hin auf 0, damit Kacheln nie abgeschnitten aussehen
    d = np.minimum(np.minimum(xx, n - 1 - xx), np.minimum(yy, n - 1 - yy))
    a *= np.clip(d / 5, 0, 1)
    l = np.full((n, n), 255.) if shade is None else np.where(m > .02, np.asarray(shade.resize((n, n), Image.LANCZOS), float), 255)
    return Image.fromarray(np.dstack([l, l, l, a * 255]).round().astype("uint8"), "RGBA")


def canvas(n): im = Image.new("L", (n * S, n * S), 0); return im, ImageDraw.Draw(im)
def P(pts, n): return [(x * n * S, y * n * S) for x, y in pts]
def field(n): y, x = np.mgrid[0:n, 0:n]; return (x + .5) / n * 2 - 1, (y + .5) / n * 2 - 1
def arr(a, l=None): a = np.clip(a, 0, 1); l = np.ones_like(a) if l is None else np.clip(l, 0, 1); return Image.fromarray((np.dstack([l, l, l, a]) * 255).round().astype("uint8"), "RGBA")


def poly(pts, n=128, **k): im, d = canvas(n); d.polygon(P(pts, n), fill=255); return finish(im, n, **k)


def curve(f, n=160, a=0, b=2 * math.pi): return [f(a + (b - a) * i / n) for i in range(n + 1)]


def glyph(d, x, y, r, seed, w):
    """Erfundene Rune aus ein paar Strichen."""
    q = random.Random(seed); p = [(x + dx * r, y + dy * r) for dx in (-.5, 0, .5) for dy in (-1, -.33, .33, 1)]
    d.line([(x, y - r), (x, y + r)] if q.random() < .6 else [p[0], p[3]], fill=255, width=w)
    for _ in range(3): d.line(q.sample(p, 2), fill=255, width=w)


# ---------------------------------------------------------------- große Bilder (256)
n = 256; im, d = canvas(n); c = n * S / 2                                        # Magiekreis
def circ(r, w): d.ellipse([c - r * c, c - r * c, c + r * c, c + r * c], outline=255, width=int(w * S))
for r, w in ((.93, 2.2), (.88, 1), (.70, 1.6), (.66, 1), (.33, 1.6), (.29, 1)): circ(r, w)
for k in range(2):
    t = [(c + math.cos(math.radians(90 + 60 * k + 120 * i)) * c * .67, c - math.sin(math.radians(90 + 60 * k + 120 * i)) * c * .67) for i in range(3)]
    d.line(t + t[:1], fill=255, width=int(1.7 * S))
for i in range(24):
    a = i / 24 * 2 * math.pi; glyph(d, c + math.cos(a) * c * .79, c + math.sin(a) * c * .79, c * .045, i, int(1.3 * S))
for i in range(6):
    a = i / 6 * 2 * math.pi + math.pi / 6; x, y = c + math.cos(a) * c * .5, c + math.sin(a) * c * .5
    d.ellipse([x - c * .07, y - c * .07, x + c * .07, y + c * .07], outline=255, width=int(1.4 * S)); glyph(d, x, y, c * .035, 50 + i, S)
for i in range(8):
    a = i / 8 * 2 * math.pi; d.line([(c + math.cos(a) * c * .05, c + math.sin(a) * c * .05), (c + math.cos(a) * c * .29, c + math.sin(a) * c * .29)], fill=255, width=S)
put(0, 0, finish(im, n, glow=4, power=.8))

x, y = field(256); r = np.hypot(x, y); th = np.arctan2(y, x)                      # Galaxie
rng = np.random.default_rng(3)
arms = (np.cos(2 * (th - np.log(r + .04) * 2.6)) * .5 + .5) ** 2.2
noise = np.asarray(Image.fromarray((rng.random((40, 40)) * 255).astype("uint8")).resize((256, 256), Image.BICUBIC), float) / 255
g = arms * np.exp(-r * 2.3) * 1.7 * (.55 + noise * .9) + np.exp(-(r / .13) ** 2) * 1.2
st = (rng.random((256, 256)) > .994) * np.exp(-r * 1.4) * 1.3
st = np.maximum(st, np.asarray(Image.fromarray((np.clip(st, 0, 1) * 255).astype("uint8")).filter(ImageFilter.GaussianBlur(1)), float) / 255 * 2)
put(2, 0, arr((g + st) * np.clip((1 - r) * 5, 0, 1)))

sw = np.sin(th * 3 + r * 26) * .5 + .5                                            # Scheibe fürs Schwarze Loch
band = np.exp(-((r - .5) / .2) ** 2) * (.45 + .55 * sw) * (.65 + .35 * noise)
edge = np.exp(-((r - .335) / .022) ** 2) * 1.1
put(4, 0, arr((band + edge) * np.clip((r - .29) * 30, 0, 1) * np.clip((1 - r) * 6, 0, 1)))

w = np.where(r < .86, np.exp(-((r - .86) / .16) ** 2) * .75, np.exp(-((r - .86) / .035) ** 2))   # Druckwelle
put(6, 0, arr(w * (.8 + .2 * np.sin(th * 24 + noise * 6)) + np.exp(-((r - .86) / .018) ** 2) * .5))

# ---------------------------------------------------------------- Reihe 2
x, y = field(128); r = np.hypot(x, y); th = np.arctan2(y, x)
put(0, 2, arr(np.clip(np.exp(-(r / .42) ** 2) - np.exp(-(1 / .42) ** 2), 0, 1)))  # Schein
sp = np.exp(-(np.abs(x) * np.abs(y)) * 160) * np.clip(1 - r, 0, 1) ** 1.6 + np.exp(-(r / .12) ** 2)
put(1, 2, arr(sp))                                                                # Funke
put(2, 2, poly([(.5 + math.sin(i * math.pi / 5) * (.40 if i % 2 == 0 else .17), .52 - math.cos(i * math.pi / 5) * (.40 if i % 2 == 0 else .17)) for i in range(10)]))
heart = lambda t: (.5 + 16 * math.sin(t) ** 3 / 42, .48 - (13 * math.cos(t) - 5 * math.cos(2 * t) - 2 * math.cos(3 * t) - math.cos(4 * t)) / 42)
im, d = canvas(128); d.polygon(P(curve(heart), 128), fill=255)
sh = Image.new("L", im.size, 225); q = ImageDraw.Draw(sh); q.ellipse([v * 128 * S for v in (.24, .22, .40, .36)], fill=255); sh = sh.filter(ImageFilter.GaussianBlur(4 * S))
put(3, 2, finish(im, 128, shade=sh))
def petal(t):                                                                     # Kirschblüten-Blatt mit Kerbe
    rr = .36 * (1 + .12 * math.cos(2 * t)) * (1 - .30 * math.exp(-((t - math.pi / 2 + 0) / .22) ** 2)); s = math.sin(t)
    return .5 + math.cos(t) * rr * (.80 if s > 0 else .80 * (1 + s * .55)), .50 - s * rr * 1.05
im, d = canvas(128); d.polygon(P(curve(petal), 128), fill=255)
sh = Image.new("L", im.size); q = ImageDraw.Draw(sh)
for i in range(128 * S): q.line([(0, i), (128 * S, i)], fill=int(255 - 95 * i / (128 * S)))
for k in (-.10, 0, .10): q.line([(64 * S, 104 * S), ((.5 + k) * 128 * S, 40 * S)], fill=205, width=S)
put(4, 2, finish(im, 128, glow=4, power=.4, shade=sh))
im, d = canvas(128)                                                               # Feder
L = curve(lambda t: (.5 + math.sin(t) * .17 * (1 - .25 * math.cos(t * 9)), .08 + .74 * t / math.pi), 80, 0, math.pi)
R = curve(lambda t: (.5 - math.sin(t) * .15 * (1 - .2 * math.sin(t * 7)), .08 + .74 * t / math.pi), 80, 0, math.pi)
d.polygon(P(L + R[::-1], 128), fill=255); d.line(P([(.5, .3), (.5, .94)], 128), fill=255, width=int(2.2 * S))
sh = Image.new("L", im.size, 245); q = ImageDraw.Draw(sh)
for i in range(16): yy = .16 + i * .042; q.line(P([(.5, yy + .05), (.70, yy - .02)], 128), fill=190, width=S); q.line(P([(.5, yy + .05), (.32, yy - .02)], 128), fill=190, width=S)
q.line(P([(.5, .1), (.5, .94)], 128), fill=170, width=int(1.6 * S)); put(5, 2, finish(im, 128, glow=4, power=.5, shade=sh))
im, d = canvas(128); c = 64 * S                                                   # Schneeflocke
for i in range(6):
    a = i * math.pi / 3; ux, uy = math.sin(a), -math.cos(a); d.line([(c, c), (c + ux * c * .82, c + uy * c * .82)], fill=255, width=int(3 * S))
    for f, l in ((.32, .2), (.52, .26), (.70, .14)):
        for s in (-1, 1): b = a + s * math.pi / 3; px, py = c + ux * c * f, c + uy * c * f; d.line([(px, py), (px + math.sin(b) * c * l, py - math.cos(b) * c * l)], fill=255, width=int(2.4 * S))
put(6, 2, finish(im, 128, glow=4))
im, d = canvas(128); sh = Image.new("L", im.size, 255); q = ImageDraw.Draw(sh)      # Splitter
d.polygon(P([(.5, .05), (.66, .42), (.58, .95), (.40, .90), (.34, .40)], 128), fill=255)
q.polygon(P([(.5, .05), (.52, .45), (.40, .90), (.34, .40)], 128), fill=175); q.polygon(P([(.52, .45), (.58, .95), (.40, .90)], 128), fill=215)
put(7, 2, finish(im, 128, glow=3, power=.5, shade=sh))

# ---------------------------------------------------------------- Reihe 3
im, d = canvas(128); sh = Image.new("L", im.size, 250); q = ImageDraw.Draw(sh)      # Totenkopf
d.ellipse([v * 128 * S for v in (.17, .10, .83, .70)], fill=255); d.rounded_rectangle([v * 128 * S for v in (.30, .55, .70, .90)], radius=9 * S, fill=255)
for bx in (.34, .66): d.ellipse([(bx - .115) * 128 * S, .34 * 128 * S, (bx + .115) * 128 * S, .56 * 128 * S], fill=0)
d.polygon(P([(.5, .54), (.55, .65), (.45, .65)], 128), fill=0)
for i in range(4): xx = .37 + i * .087; d.line(P([(xx, .73), (xx, .90)], 128), fill=0, width=int(2.4 * S))
q.ellipse([v * 128 * S for v in (.10, .30, .90, 1.1)], fill=195); q.ellipse([v * 128 * S for v in (.22, .10, .74, .52)], fill=255); put(0, 3, finish(im, 128, glow=5, shade=sh.filter(ImageFilter.GaussianBlur(5 * S))))
im, d = canvas(128); sh = Image.new("L", im.size, 255); q = ImageDraw.Draw(sh)      # Schwert, Spitze unten
d.polygon(P([(.455, .24), (.545, .24), (.545, .84), (.5, .95), (.455, .84)], 128), fill=255); q.rectangle([v * 128 * S for v in (.5, .2, .6, 1)], fill=185)
d.rounded_rectangle([v * 128 * S for v in (.33, .205, .67, .255)], radius=3 * S, fill=255); d.rectangle([v * 128 * S for v in (.475, .08, .525, .22)], fill=255); d.ellipse([v * 128 * S for v in (.455, .04, .545, .13)], fill=255)
q.rectangle([v * 128 * S for v in (.3, .0, .7, .255)], fill=205); put(1, 3, finish(im, 128, glow=5, power=.9, shade=sh))
im, d = canvas(128); sh = Image.new("L", im.size, 235); q = ImageDraw.Draw(sh)      # Krone
d.polygon(P([(.12, .30), (.30, .52), (.5, .18), (.70, .52), (.88, .30), (.80, .80), (.20, .80)], 128), fill=255)
for px, py in ((.12, .27), (.5, .15), (.88, .27)): d.ellipse([(px - .05) * 128 * S, (py - .05) * 128 * S, (px + .05) * 128 * S, (py + .05) * 128 * S], fill=255)
q.rectangle([v * 128 * S for v in (0, .68, 1, .72)], fill=165)
for i in range(3): q.ellipse([(.31 + i * .16) * 128 * S, .55 * 128 * S, (.37 + i * .16) * 128 * S, .64 * 128 * S], fill=150)
put(2, 3, finish(im, 128, shade=sh))
fl = lambda t: (.5 + math.sin(t) * .27 * (1 - math.cos(t)) / 1.45 + .035 * math.sin(3 * t), .56 + .38 * -math.cos(t))
im, d = canvas(128); d.polygon(P(curve(fl), 128), fill=255); m = im.filter(ImageFilter.GaussianBlur(5 * S)); put(3, 3, finish(m, 128, glow=9, power=.9))   # Flamme
sm = np.zeros((128, 128))                                                          # Rauch
for i in range(16): a, q0 = random.random() * 6.28, random.random() * .36; sm = np.maximum(sm, np.exp(-(((x - math.cos(a) * q0) ** 2 + (y - math.sin(a) * q0) ** 2) / (.26 + random.random() * .12) ** 2)) * (.6 + random.random() * .35))
ns = np.asarray(Image.fromarray((rng.random((14, 14)) * 255).astype("uint8")).resize((128, 128), Image.BICUBIC), float) / 255
put(4, 3, arr(sm * (.6 + .4 * ns) * np.clip((1 - r) * 4, 0, 1), .72 + .28 * ns))
im, d = canvas(128); sh = Image.new("L", im.size, 230); q = ImageDraw.Draw(sh)      # Schmetterlings-Flügel (Gelenk links)
up = [(.04, .52), (.16, .22), (.46, .07), (.84, .08), (.95, .24), (.86, .46), (.50, .56)]; lo = [(.04, .52), (.46, .56), (.74, .66), (.72, .86), (.50, .95), (.26, .84)]
for pts in (up, lo): d.polygon(P(pts, 128), fill=255)
im = im.filter(ImageFilter.GaussianBlur(3 * S)).point(lambda v: 255 if v > 120 else 0)
for e in ((.95, .1), (.9, .3), (.7, .05), (.72, .8), (.5, .93), (.6, .5)): q.line(P([(.05, .52), e], 128), fill=95, width=int(1.6 * S))
q.line(P(up + up[:1], 128), fill=70, width=8 * S); q.line(P(lo + lo[:1], 128), fill=70, width=8 * S); sh = sh.filter(ImageFilter.GaussianBlur(1.2 * S)); q = ImageDraw.Draw(sh)
for px, py, rr in ((.83, .18, .035), (.86, .31, .025), (.62, .80, .035), (.48, .27, .05)): q.ellipse([(px - rr) * 128 * S, (py - rr) * 128 * S, (px + rr) * 128 * S, (py + rr) * 128 * S], fill=255)
put(5, 3, finish(im, 128, glow=3, power=.35, shade=sh))
lp = lambda t: (.5 + math.sin(t) * .22 * (1 + .25 * math.cos(t)), .5 + math.cos(t) * .43)   # Lotusblatt (Spitze oben)
im, d = canvas(128); d.polygon(P([(.5, .04)] + curve(lambda t: (.5 + math.sin(t) * .24, .04 + .9 * (t / math.pi) ** .8), 60, 0, math.pi) + curve(lambda t: (.5 - math.sin(t) * .24, .04 + .9 * (t / math.pi) ** .8), 60, 0, math.pi)[::-1], 128), fill=255)
sh = Image.new("L", im.size); q = ImageDraw.Draw(sh)
for i in range(128 * S): q.line([(0, i), (128 * S, i)], fill=int(150 + 105 * (i / (128 * S)) ** .7) if i > 0 else 150)
for k in (-.13, -.06, 0, .06, .13): q.line(P([(.5 + k * .3, .92), (.5 + k, .5), (.5, .05)], 128), fill=175, width=S)
put(6, 3, finish(im, 128, glow=4, power=.6, shade=sh))
im, d = canvas(128); sh = Image.new("L", im.size, 250); q = ImageDraw.Draw(sh)      # Flügel (Gelenk links unten)
for lay, (cnt, ln, col) in enumerate(((9, .92, 215), (8, .66, 235), (6, .42, 255))):
    for i in range(cnt):
        a = math.radians(84 - i * (88 / cnt)); b = ln * (1 - .035 * i * (1 if lay else 1.3)); bx, by = .06, .86; ex, ey = bx + math.cos(a) * b, by - math.sin(a) * b * .92
        nx, ny = -(ey - by), ex - bx; k = .075 / max(1e-3, math.hypot(nx, ny)) * (1 - lay * .12); mx, my = bx + (ex - bx) * .7, by + (ey - by) * .7
        pts = [(bx, by), (mx + nx * k, my + ny * k), (ex, ey), (mx - nx * k, my - ny * k)]; d.polygon(P(pts, 128), fill=255); q.polygon(P(pts, 128), fill=col); q.line(P(pts + pts[:1], 128), fill=165, width=S)
put(7, 3, finish(im, 128, glow=4, power=.7, shade=sh))

# ---------------------------------------------------------------- Reihe 4
bm = np.exp(-(x / .30) ** 2) - np.exp(-(1 / .30) ** 2); core = np.exp(-(x / .10) ** 2)
put(0, 4, arr(np.clip(bm * .75 + core * .6, 0, 1)))                                # Strahl (oben/unten durchgehend)
v = (y + 1) / 2; put(1, 4, arr(np.clip(bm * .75 + core * .6, 0, 1) * v ** 1.3))    # Säule: nach oben ausblendend
ed_ = 1 - np.maximum(np.abs(x), np.abs(y)); put(2, 4, arr(np.exp(-(ed_ / .05) ** 2) + np.exp(-(ed_ / .22) ** 2) * .4 + .05))   # Würfel-Kante
put(3, 4, Image.new("RGBA", (128, 128), (255, 255, 255, 255)))                     # voll
put(4, 4, arr(np.exp(-((r - .84) / .035) ** 2) + np.exp(-((r - .84) / .10) ** 2) * .45))   # dünner Ring
for col, base in ((5, 100), (6, 200)):                                             # Runen und Matrix-Zeichen (4x4)
    im, d = canvas(128)
    if col == 5: [glyph(d, (i % 4 + .5) * 32 * S, (i // 4 + .5) * 32 * S, 11 * S, base + i, int(2.4 * S)) for i in range(16)]
    else:
        f = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSansMono-Bold.ttf", 24 * S)
        for i, ch in enumerate("0174<>#%PVX$+=?A"): d.text(((i % 4 + .5) * 32 * S, (i // 4 + .5) * 32 * S), ch, 255, font=f, anchor="mm")
    put(col, 4, finish(im, 128, glow=2, power=.6))
rim = np.exp(-((r - .82) / .06) ** 2) * .8 + np.where(r < .82, (r / .82) ** 4 * .35, 0) + np.exp(-(((x + .32) / .17) ** 2 + ((y + .40) / .10) ** 2)) * .8
put(7, 4, arr(rim))                                                               # Blase

# ---------------------------------------------------------------- Reihe 5
im, d = canvas(128); d.rounded_rectangle([v * 128 * S for v in (.37, .06, .63, .30)], radius=8 * S, fill=255); d.rounded_rectangle([v * 128 * S for v in (.33, .32, .67, .64)], radius=6 * S, fill=255)   # Geist
for a, b in ((.20, .31), (.69, .80)): d.rounded_rectangle([a * 128 * S, .32 * 128 * S, b * 128 * S, .62 * 128 * S], radius=6 * S, fill=255)
d.polygon(P([(.33, .6), (.67, .6), (.60, .84), (.52, .97), (.44, .86)], 128), fill=255); m = im.filter(ImageFilter.GaussianBlur(2.2 * S)); put(0, 5, finish(m, 128, glow=8, power=.8))
im, d = canvas(128); q = random.Random(11); lx = [(.5 + (q.random() - .5) * .16 * math.sin(i / 14 * math.pi), .03 + i / 14 * .94) for i in range(15)]   # Riss
wd = lambda i: .11 * math.sin(i / 14 * math.pi) * (.7 + .6 * q.random()); d.polygon(P([(a - wd(i), b) for i, (a, b) in enumerate(lx)] + [(a + wd(i), b) for i, (a, b) in reversed(list(enumerate(lx)))], 128), fill=255); put(1, 5, finish(im, 128, glow=6, power=1))
au = np.clip((1 - v) * 1.0, 0, 1) ** .1 * np.exp(-((v - .86) / .10) ** 2) + np.clip(v / .86, 0, 1) ** 2 * .55 * (v < .9) ; st = np.asarray(Image.fromarray((rng.random((1, 26)) * 255).astype("uint8")).resize((128, 128), Image.BICUBIC), float) / 255
put(2, 5, arr(np.clip(au, 0, 1) * (.35 + .75 * st) * np.clip((1 - v) * 12, 0, 1)))  # Polarlicht
im, d = canvas(128); sh = Image.new("L", im.size, 255); q = ImageDraw.Draw(sh); G = [(.26, .28), (.74, .28), (.92, .46), (.5, .92), (.08, .46)]; d.polygon(P(G, 128), fill=255)   # Edelstein
for pts, c0 in (([(.08, .46), (.34, .46), (.5, .92)], 175), ([(.34, .46), (.66, .46), (.5, .92)], 225), ([(.66, .46), (.92, .46), (.5, .92)], 150), ([(.26, .28), (.5, .28), (.34, .46), (.08, .46)], 235), ([(.74, .28), (.5, .28), (.66, .46), (.92, .46)], 205)): q.polygon(P(pts, 128), fill=c0)
put(3, 5, finish(im, 128, glow=4, shade=sh))
im, d = canvas(128); d.ellipse([v * 128 * S for v in (.12, .12, .88, .88)], fill=255); d.ellipse([v * 128 * S for v in (.32, .02, 1.02, .72)], fill=0); put(4, 5, finish(im, 128))   # Mond
sc = np.exp(-((np.hypot(x * 1.0, y - .55) - .95) / .05) ** 2) * np.clip(-y + .15, 0, 1) * np.clip(1.1 - np.abs(x) * 1.15, 0, 1) * 2.2 + np.exp(-((np.hypot(x, y - .55) - .87) / .14) ** 2) * np.clip(-y + .15, 0, 1) * np.clip(1.1 - np.abs(x) * 1.15, 0, 1) * .9
put(5, 5, arr(sc * np.clip((1 - r) * 8, 0, 1)))                                    # Schnitt (Sichel)
im, d = canvas(128); d.polygon(P([(.60, .03), (.24, .55), (.47, .55), (.36, .97), (.78, .40), (.53, .40)], 128), fill=255); put(6, 5, finish(im, 128, glow=6, power=.9))   # Energie-Blitz
im, d = canvas(128); d.rounded_rectangle([v * 128 * S for v in (.28, .16, .72, .84)], radius=26 * S, outline=255, width=9 * S); put(7, 5, finish(im, 128, glow=2, power=.5))   # Kettenglied

# ---------------------------------------------------------------- Reihe 6/7: Kill-Effekte
def sm(pts, k=8):                                                                 # Ecken abrunden (Catmull-Rom)
    o, m = [], len(pts)
    for i in range(m):
        a, b, c1, d1 = (np.array(pts[(i + j) % m], float) for j in (-1, 0, 1, 2))
        for t in np.linspace(0, 1, k, endpoint=False): o.append(tuple(.5 * (2 * b + (c1 - a) * t + (2 * a - 5 * b + 4 * c1 - d1) * t * t + (3 * b - a - 3 * c1 + d1) * t ** 3)))
    return o
n = 256; im, d = canvas(n); sh = Image.new("L", im.size, 95); q = ImageDraw.Draw(sh)   # Sensenmann (Kutte)
cl = [(.50, .04), (.60, .10), (.655, .22), (.67, .30), (.80, .40), (.90, .60), (.94, .72), (.83, .70), (.76, .62), (.79, .80), (.82, .96), (.74, .90), (.68, .985), (.60, .90), (.52, .98), (.45, .90), (.36, .985), (.30, .90), (.20, .96), (.22, .80), (.25, .62), (.17, .70), (.06, .72), (.10, .60), (.20, .40), (.33, .30), (.345, .22), (.40, .10)]
d.polygon(P(cl, n), fill=255)
for k in range(9): xx = .27 + k * .057; q.line(P([(.5 + (xx - .5) * .5, .42), (xx, .97)], n), fill=60 if k % 2 else 135, width=4 * S)
q.polygon(P(sm([(.50, .045), (.61, .12), (.66, .28), (.60, .40), (.40, .40), (.34, .28), (.39, .12)]), n), fill=150)
q.polygon(P(sm([(.50, .13), (.58, .19), (.60, .29), (.55, .37), (.45, .37), (.40, .29), (.42, .19)]), n), fill=8)
q.line(P(cl + cl[:1], n), fill=190, width=2 * S); sh = sh.filter(ImageFilter.GaussianBlur(1.6 * S)); q = ImageDraw.Draw(sh)
for ex in (-1, 1): q.polygon(P([(.5 + ex * .02, .275), (.5 + ex * .075, .235), (.5 + ex * .065, .285)], n), fill=255)
put(0, 6, finish(im, n, glow=5, power=.7, shade=sh))
W, H = 256, 128; im = Image.new("L", (W * S, H * S), 0); d = ImageDraw.Draw(im)   # K.O.
f = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 92 * S); d.text((W * S // 2, H * S // 2), "K.O.", 255, font=f, anchor="mm", stroke_width=3 * S)
im = im.transform(im.size, Image.AFFINE, (1, .18, -.09 * H * S, 0, 1, 0), Image.BICUBIC)
m = np.asarray(im.resize((W, H), Image.LANCZOS), float) / 255; g = np.asarray(im.filter(ImageFilter.GaussianBlur(5 * S)).resize((W, H), Image.LANCZOS), float) / 255
yy = np.linspace(1, .55, H)[:, None] * np.ones((1, W)); A.paste(Image.fromarray((np.dstack([np.where(m > .02, yy, 1)] * 3 + [np.clip(np.maximum(m, g * 1.3 * (1 - m)), 0, 1)]) * 255).round().astype("uint8"), "RGBA"), (256, 768))
im, d = canvas(128); sh = Image.new("L", im.size, 235); q = ImageDraw.Draw(sh)      # Sense
d.line(P([(.30, .96), (.40, .60), (.62, .10)], 128), fill=255, width=int(4.5 * S), joint="curve"); q.rectangle([0, 34 * S, 128 * S, 128 * S], fill=150)
d.polygon(P(sm([(.66, .07), (.40, .05), (.17, .20), (.05, .46), (.20, .30), (.40, .21), (.62, .20)]), 128), fill=255); put(4, 6, finish(im, 128, glow=4, shade=sh))
im, d = canvas(128); sh = Image.new("L", im.size, 200); q = ImageDraw.Draw(sh)      # Grabstein
d.rounded_rectangle([v * 128 * S for v in (.20, .06, .80, .97)], radius=36 * S, fill=255); d.rectangle([v * 128 * S for v in (.20, .6, .80, .97)], fill=255); q.rounded_rectangle([v * 128 * S for v in (.26, .12, .74, 1.1)], radius=30 * S, fill=165)
f = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 25 * S); q.text((64 * S, 62 * S), "RIP", 60, font=f, anchor="mm")
q.rectangle([v * 128 * S for v in (.475, .19, .525, .38)], fill=70); q.rectangle([v * 128 * S for v in (.42, .24, .58, .285)], fill=70)
q.line(P([(.27, .70), (.38, .76), (.35, .86), (.46, .93)], 128), fill=105, width=S); q.line(P([(.74, .55), (.66, .66), (.70, .74)], 128), fill=105, width=S); put(5, 6, finish(im, 128, glow=3, power=.4, shade=sh))
im, d = canvas(128)                                                               # Geisterhand
d.polygon(P([(.36, .97), (.64, .97), (.60, .72), (.70, .58), (.66, .44), (.32, .44), (.28, .58), (.40, .72)], 128), fill=255)
for pts, w in (([(.35, .50), (.27, .30), (.31, .13)], 8), ([(.45, .47), (.42, .24), (.45, .06)], 8), ([(.56, .47), (.58, .24), (.56, .07)], 8), ([(.64, .50), (.72, .32), (.69, .16)], 7.5), ([(.30, .62), (.16, .52), (.11, .36)], 8)):
    d.line(P(pts, 128), fill=255, width=int(w * S), joint="curve")
    for px, py in (pts[1], pts[2]): d.ellipse([px * 128 * S - w * S / 1.9, py * 128 * S - w * S / 1.9, px * 128 * S + w * S / 1.9, py * 128 * S + w * S / 1.9], fill=255)
sh = Image.new("L", im.size); q = ImageDraw.Draw(sh)
for i in range(128 * S): q.line([(0, i), (128 * S, i)], fill=int(255 - 110 * i / (128 * S)))
put(6, 6, finish(im, 128, glow=5, shade=sh))
im, d = canvas(128); sh = Image.new("L", im.size, 235); q = ImageDraw.Draw(sh)      # Hammer (Kopf unten)
d.rounded_rectangle([v * 128 * S for v in (.46, .05, .54, .62)], radius=4 * S, fill=255); d.polygon(P([(.18, .60), (.82, .60), (.90, .67), (.90, .88), (.82, .95), (.18, .95), (.10, .88), (.10, .67)], 128), fill=255); d.ellipse([v * 128 * S for v in (.45, .02, .55, .12)], fill=255)
q.rectangle([0, 0, 128 * S, 76 * S], fill=150); q.rectangle([v * 128 * S for v in (0, .82, 1, 1)], fill=165); q.rectangle([v * 128 * S for v in (.24, .60, .28, .95)], fill=120); q.rectangle([v * 128 * S for v in (.72, .60, .76, .95)], fill=120); q.polygon(P([(.5, .67), (.60, .775), (.5, .88), (.40, .775)], 128), fill=255); put(7, 6, finish(im, 128, glow=4, shade=sh))
im, d = canvas(128); q0 = random.Random(5); rk = [(.5 + math.cos(i / 11 * 6.283) * (.33 + q0.random() * .09), .5 + math.sin(i / 11 * 6.283) * (.33 + q0.random() * .09)) for i in range(11)]   # Meteor
d.polygon(P(rk, 128), fill=255); sh = Image.new("L", im.size, 120); q = ImageDraw.Draw(sh)
for i in range(11): q.polygon(P([(.46, .44), rk[i], rk[(i + 1) % 11]], 128), fill=int(70 + 70 * q0.random()))
for i in range(6): a = q0.random() * 6.28; q.line(P([(.46, .44), (.46 + math.cos(a) * .17, .44 + math.sin(a + .4) * .17), (.5 + math.cos(a) * .4, .5 + math.sin(a) * .4)], 128), fill=255, width=2 * S)
put(2, 7, finish(im, 128, glow=6, power=1, shade=sh))
im, d = canvas(128); c = 64 * S                                                   # Zifferblatt
for rr, w in ((.90, 3.2), (.80, 1)): d.ellipse([c - rr * c, c - rr * c, c + rr * c, c + rr * c], outline=255, width=int(w * S))
for i in range(60):
    a = i / 60 * 6.2832; r1 = .56 if i % 15 == 0 else .62 if i % 5 == 0 else .74; d.line([(c + math.sin(a) * c * r1, c - math.cos(a) * c * r1), (c + math.sin(a) * c * .78, c - math.cos(a) * c * .78)], fill=255, width=int((3.6 if i % 15 == 0 else 2.2 if i % 5 == 0 else .7) * S))
put(3, 7, finish(im, 128, glow=3))
im, d = canvas(128); d.polygon(P(curve(lambda t: (.5 + math.cos(t) * (.36 + .035 * math.cos(5 * t)), .5 + math.sin(t) * (.36 + .035 * math.cos(5 * t)))), 128), fill=255); sh = Image.new("L", im.size, 215); q = ImageDraw.Draw(sh)   # Rose
for k, (cnt, dist, rr) in enumerate(((5, .20, .185), (5, .125, .15), (4, .07, .115), (3, .032, .075))):
    for i in range(cnt):
        a = i / cnt * 6.2832 + k * .7; px, py = .5 + math.cos(a) * dist, .5 + math.sin(a) * dist
        q.ellipse([(px - rr) * 128 * S, (py - rr) * 128 * S, (px + rr) * 128 * S, (py + rr) * 128 * S], fill=int(245 - k * 30 - (i % 2) * 22), outline=95, width=int(1.6 * S))
put(4, 7, finish(im, 128, glow=3, power=.4, shade=sh.filter(ImageFilter.GaussianBlur(.8 * S))))
im, d = canvas(128); hf = [(.5, .40), (.53, .30), (.56, .38), (.62, .40), (.72, .27), (.86, .25), (.97, .42), (.88, .43), (.82, .54), (.74, .50), (.66, .60), (.59, .56), (.5, .72)]   # Fledermaus
d.polygon(P(hf + [(1 - a, b) for a, b in hf[::-1]], 128), fill=255); put(5, 7, finish(im, 128, glow=3, power=.5))
im, d = canvas(128); sh = Image.new("L", im.size, 215); q = ImageDraw.Draw(sh)      # Drachenkopf (schaut nach rechts)
d.polygon(P([(.03, .62), (.10, .40), (.24, .34), (.06, .10), (.36, .27), (.24, .05), (.50, .28), (.60, .33), (.78, .36), (.93, .42), (.97, .52), (.90, .56), (.80, .55), (.66, .57), (.88, .68), (.80, .74), (.56, .70), (.40, .74), (.30, .90), (.24, .74), (.12, .84)], 128), fill=255)
q.polygon(P([(.03, .62), (.40, .60), (.88, .68), (.80, .74), (.40, .74), (.30, .90), (.12, .84)], 128), fill=150)
for a, b in ((.24, .34), (.36, .27)): q.line(P([(a, b), (a - .16, b - .22)], 128), fill=130, width=2 * S)
for i in range(4): q.polygon(P([(.68 + i * .06, .55), (.71 + i * .06, .55), (.695 + i * .06, .61)], 128), fill=255)
q.ellipse([v * 128 * S for v in (.50, .37, .60, .45)], fill=20); q.ellipse([v * 128 * S for v in (.545, .385, .585, .435)], fill=255); q.ellipse([v * 128 * S for v in (.88, .44, .92, .475)], fill=60); put(6, 7, finish(im, 128, glow=5, shade=sh))
im, d = canvas(128)                                                               # Zielkreuz
for rr, w in ((.72, 2.6), (.40, 1.8)): d.ellipse([c - rr * c, c - rr * c, c + rr * c, c + rr * c], outline=255, width=int(w * S))
for i in range(4):
    a = i * math.pi / 2; d.line([(c + math.cos(a) * c * .22, c + math.sin(a) * c * .22), (c + math.cos(a) * c * .92, c + math.sin(a) * c * .92)], fill=255, width=int(2.4 * S))
    d.arc([c * .06, c * .06, c * 1.94, c * 1.94], 45 + i * 90 - 14, 45 + i * 90 + 14, fill=255, width=int(3.4 * S))
d.ellipse([c - 3 * S, c - 3 * S, c + 3 * S, c + 3 * S], fill=255); put(7, 7, finish(im, 128, glow=3))

# ---------------------------------------------------------------- Reihe 8: kleine Pop-Effekte
im, d = canvas(128); SHD = sm([(.5, .07), (.70, .15), (.86, .17), (.85, .50), (.72, .76), (.5, .94), (.28, .76), (.15, .50), (.14, .17), (.30, .15)]); d.polygon(P(SHD, 128), fill=255)   # Schild
sh = Image.new("L", im.size, 150); q = ImageDraw.Draw(sh); q.polygon(P([(.5 + (a - .5) * .80, .49 + (b - .49) * .80) for a, b in SHD], 128), fill=225); q.polygon(P([(.5, 0), (1, 0), (1, 1), (.5, 1)], 128), fill=None); q.polygon(P([(.5, .16), (.76, .26), (.75, .5), (.65, .7), (.5, .84)], 128), fill=180); put(0, 8, finish(im, 128, shade=sh))
im, d = canvas(128); sh = Image.new("L", im.size, 215); q = ImageDraw.Draw(sh)      # Kleeblatt
for i in range(4):
    a = i * math.pi / 2 + math.pi / 4; lf = curve(heart); pts = [(.5 + ((x - .5) * math.cos(a) + (y - .80) * -math.sin(a)) * .56, .46 + ((x - .5) * math.sin(a) + (y - .80) * math.cos(a)) * .56) for x, y in lf]
    d.polygon(P(pts, 128), fill=255); q.line(P([(.5, .46), (.5 + math.sin(a) * .27, .46 - math.cos(a) * .27)], 128), fill=140, width=2 * S)
d.line(P([(.5, .46), (.53, .75), (.60, .95)], 128), fill=255, width=4 * S, joint="curve"); put(1, 8, finish(im, 128, glow=4, shade=sh))
im, d = canvas(128)                                                               # Noten
for x0 in (.30, .70): d.ellipse([(x0 - .15) * 128 * S, .68 * 128 * S, (x0 + .11) * 128 * S, .88 * 128 * S], fill=255); d.rectangle([(x0 + .055) * 128 * S, .2 * 128 * S, (x0 + .11) * 128 * S, .78 * 128 * S], fill=255)
d.polygon(P([(.355, .20), (.81, .12), (.81, .28), (.355, .36)], 128), fill=255); put(2, 8, finish(im, 128, glow=4))
im, d = canvas(128); d.rounded_rectangle([v * 128 * S for v in (.38, .14, .62, .86)], radius=6 * S, fill=255); d.rounded_rectangle([v * 128 * S for v in (.14, .38, .86, .62)], radius=6 * S, fill=255); put(3, 8, finish(im, 128, glow=6))   # Plus
hx = np.maximum(np.abs(x), np.abs(x) * .5 + np.abs(y) * .866); put(4, 8, arr(np.exp(-((hx - .80) / .035) ** 2) + np.exp(-((hx - .80) / .13) ** 2) * .45 + (hx < .8) * .16))   # Sechseck
im, d = canvas(128)                                                               # Kratzer
for i in range(3): k = (i - 1) * .24; d.polygon(P(sm([(.62 + k, .06), (.55 + k, .36), (.44 + k, .66), (.34 + k, .95), (.38 + k, .62), (.48 + k, .32)]), 128), fill=255)
put(5, 8, finish(im, 128, glow=5, power=1))

# ---------------------------------------------------------------- Reihe 9 bis 12: Hai, Krake, Medusa, Höllentor, Kanone, Fallbeil, Totem
def mir(pts): return pts + [(1 - a, b) for a, b in pts[::-1]]
def shade(im, v): i = Image.new("L", im.size, v); return i, ImageDraw.Draw(i)
def box(n, *v): return [q * n * S for q in v]
def ell(n, x, y, rx, ry): return box(n, x - rx, y - ry, x + rx, y + ry)
def soft(i, r): i = i.filter(ImageFilter.GaussianBlur(r * S)); return i, ImageDraw.Draw(i)
def teeth(q, a0, a1, cnt, rx, ry, ln, v):
    """Zähne entlang einer Ellipse um (.5, .52), Spitze nach innen."""
    for i in range(cnt):
        a, b = (a0 + (a1 - a0) * (i + k) / cnt for k in (0, 1)); m = (a + b) / 2
        e = lambda w, f: (.5 + math.cos(w) * rx * f, .52 + math.sin(w) * ry * f)
        q.polygon(P([e(a, 1), e(b, 1), e(m, 1 - ln)], n), fill=v)

n = 256; bd = mir([(.5, .015), (.57, .035), (.66, .11), (.75, .24), (.82, .42), (.85, .62), (.85, 1)][::-1])   # Hai: Kopf mit Rachen (von vorn, schaut nach oben)
im, d = canvas(n); d.polygon(P(bd, n), fill=255); sh, q = shade(im, 150); q.polygon(P([(.5 + (a - .5) * .62, b) for a, b in bd], n), fill=205); sh, q = soft(sh, 9)
q.ellipse(ell(n, .5, .52, .30, .27), fill=120); q.ellipse(ell(n, .5, .52, .275, .245), fill=70); q.ellipse(ell(n, .5, .55, .20, .17), fill=14)
teeth(q, math.radians(192), math.radians(348), 11, .285, .255, .34, 255); teeth(q, math.radians(200), math.radians(340), 8, .235, .205, .26, 190)
for e in (-1, 1):
    q.ellipse(ell(n, .5 + e * .215, .225, .030, .030), fill=10); q.ellipse(ell(n, .5 + e * .222, .215, .010, .010), fill=255); q.ellipse(ell(n, .5 + e * .06, .10, .014, .008), fill=60)
    for k in range(4): q.line(P([(.5 + e * (.335 - k * .008), .80 + k * .045), (.5 + e * (.24 - k * .008), .82 + k * .045)], n), fill=95, width=3 * S)
put(0, 9, finish(im, n, glow=3, power=.35, shade=sh))
im, d = canvas(n); jaw = [(.5 + math.cos(a / 30 * math.pi) * .27, .52 + math.sin(a / 30 * math.pi) * .245) for a in range(31)]   # Hai: Unterkiefer (kommt vor das Opfer)
d.polygon(P([(.79, .50), (.835, .60), (.86, .74), (.86, 1), (.14, 1), (.14, .74), (.165, .60), (.21, .50)] + jaw[::-1], n), fill=255); sh, q = shade(im, 165); q.polygon(P([(.74, .6), (.72, 1), (.28, 1), (.26, .6)], n), fill=245); sh, q = soft(sh, 10)
q.line(P(jaw, n), fill=105, width=7 * S); teeth(d, math.radians(10), math.radians(170), 11, .275, .25, .34, 255); teeth(q, math.radians(10), math.radians(170), 11, .285, .26, .36, 255)
for e in (-1, 1):
    for k in range(2): q.line(P([(.5 + e * (.335 - k * .008), .80 + k * .045), (.5 + e * (.24 - k * .008), .82 + k * .045)], n), fill=95, width=3 * S)
put(2, 9, finish(im, n, glow=3, power=.35, shade=sh))

kr = sm(mir([(.86, 1.0), (.82, .90), (.74, .76), (.72, .64), (.78, .54), (.84, .38), (.80, .22), (.71, .10), (.60, .035)]))   # Krake (Kopf)
im, d = canvas(n); d.polygon(P(kr, n), fill=255); sh, q = shade(im, 125); q.ellipse(ell(n, .47, .30, .26, .25), fill=215); q.ellipse(ell(n, .5, .72, .20, .14), fill=175); sh, q = soft(sh, 13); q0 = random.Random(4)
for i in range(26): a, rr = q0.random() * 6.28, q0.random() ** .5 * .27; w = .010 + q0.random() * .020; q.ellipse(ell(n, .5 + math.cos(a) * rr, .29 + math.sin(a) * rr * .85, w, w * .8), fill=105)
sh, q = soft(sh, .8)
for e in (-1, 1):
    q.ellipse(ell(n, .5 + e * .15, .655, .098, .085), fill=60); q.ellipse(ell(n, .5 + e * .15, .66, .078, .066), fill=255); q.rounded_rectangle(ell(n, .5 + e * .14, .66, .046, .020), radius=5 * S, fill=8)
    q.polygon(P([(.5 + e * .04, .640), (.5 + e * .27, .545), (.5 + e * .26, .585), (.5 + e * .05, .668)], n), fill=85)
for k in range(5): xx = .30 + k * .10; q.line(P([(.5 + (xx - .5) * .6, .82), (xx, 1)], n), fill=85, width=4 * S)
put(4, 9, finish(im, n, glow=4, power=.5, shade=sh))

im, d = canvas(n); fc = sm([(.5, .20), (.64, .24), (.71, .38), (.70, .55), (.64, .70), (.56, .80), (.5, .825), (.44, .80), (.36, .70), (.30, .55), (.29, .38), (.36, .24)])   # Medusa (Gesicht)
d.ellipse(ell(n, .5, .40, .30, .28), fill=255); d.polygon(P([(.42, .7), (.58, .7), (.60, .97), (.40, .97)], n), fill=255); d.polygon(P(fc, n), fill=255)
sh, q = shade(im, 95); q0 = random.Random(9)
for i in range(120): a, rr = q0.random() * 6.28, .16 + q0.random() * .13; q.arc(ell(n, .5 + math.cos(a) * rr, .40 + math.sin(a) * rr, .022, .022), 180, 360, fill=135, width=2 * S)
q.polygon(P([(.42, .7), (.58, .7), (.60, .97), (.40, .97)], n), fill=140); q.polygon(P(fc, n), fill=225); q.polygon(P([(.70, .40), (.70, .55), (.64, .70), (.56, .80), (.60, .60), (.64, .42)], n), fill=175); q.polygon(P([(.30, .40), (.30, .55), (.36, .70), (.44, .80), (.40, .60), (.36, .42)], n), fill=175); sh, q = soft(sh, 2.2)
for e in (-1, 1):
    q.polygon(P([(.5 + e * .035, .475), (.5 + e * .10, .415), (.5 + e * .185, .405), (.5 + e * .165, .475), (.5 + e * .10, .51)], n), fill=35); q.polygon(P([(.5 + e * .055, .472), (.5 + e * .10, .435), (.5 + e * .165, .425), (.5 + e * .150, .468), (.5 + e * .10, .492)], n), fill=255)
    q.line(P([(.5 + e * .095, .43), (.5 + e * .10, .495)], n), fill=5, width=3 * S); q.line(P([(.5 + e * .03, .435), (.5 + e * .10, .378), (.5 + e * .19, .372)], n), fill=70, width=4 * S)
    q.line(P([(.5 + e * .022, .58), (.5 + e * .034, .61), (.5 + e * .010, .618)], n), fill=110, width=2 * S)
q.polygon(P(sm([(.41, .685), (.5, .670), (.59, .685), (.5, .755)]), n), fill=30)
for e in (-1, 1): q.polygon(P([(.5 + e * .035, .677), (.5 + e * .062, .680), (.5 + e * .048, .728)], n), fill=255)
put(6, 9, finish(im, n, glow=4, power=.5, shade=sh))

arc = lambda r, r2, k=24: [(.5 + math.cos(math.pi * i / k) * r, .47 - math.sin(math.pi * i / k) * r2) for i in range(k + 1)]   # Höllentor
im, d = canvas(n); d.polygon(P([(.97, 1), (.97, .47)] + arc(.45, .37)[1:-1] + [(.03, .47), (.03, 1)], n), fill=255)
for i in range(7): a = math.pi * (i + 1) / 8; cx, cy = .5 + math.cos(a) * .43, .47 - math.sin(a) * .35; d.polygon(P([(cx + math.sin(a) * .035, cy + math.cos(a) * .035), (cx + math.cos(a) * .10, cy - math.sin(a) * .10), (cx - math.sin(a) * .035, cy - math.cos(a) * .035)], n), fill=255)
d.rectangle(box(n, .01, .93, .27, 1), fill=255); d.rectangle(box(n, .73, .93, .99, 1), fill=255); sh, q = shade(im, 120); q0 = random.Random(2)
for i in range(12):
    a, b = math.pi * i / 12, math.pi * (i + 1) / 12; q.polygon(P([(.5 + math.cos(w) * r, .47 - math.sin(w) * r * .84) for w, r in ((a, .26), (a, .47), (b, .47), (b, .26))], n), fill=int(90 + q0.random() * 75), outline=35)
for x0 in (.03, .76):
    for k in range(7): q.rectangle(box(n, x0, .47 + k * .076, x0 + .21, .47 + k * .076 + .072), fill=int(90 + q0.random() * 75), outline=35, width=2 * S)
opn = [(.76, 1.01), (.76, .47)] + arc(.26, .25)[1:-1] + [(.24, .47), (.24, 1.01)]; d.polygon(P(opn, n), fill=0); q.line(P(opn, n), fill=215, width=3 * S)
put(0, 11, finish(im, n, glow=2, power=.3, shade=sh))
lf = [(1, 1), (0, 1), (0, .32)] + [(1 - math.cos(a / 14 * math.pi / 2), .32 - .31 * math.sin(a / 14 * math.pi / 2)) for a in range(15)]; im, d = canvas(128); d.polygon(P(lf, 128), fill=255); sh, q = shade(im, 120)   # Torflügel
for k in range(5): q.rectangle(box(128, k * .2, 0, k * .2 + .185, 1), fill=(130, 105, 145, 115, 135)[k])
for yy_ in (.40, .66, .90):
    q.rectangle(box(128, 0, yy_ - .035, 1, yy_ + .035), fill=60)
    for k in range(5): q.ellipse(ell(128, .1 + k * .2, yy_, .022, .022), fill=210)
q.ellipse(ell(128, .84, .56, .07, .07), outline=230, width=3 * S); a_ = np.asarray(im.resize((128, 128), Image.LANCZOS), float) / 255; put(5, 12, arr(a_, np.asarray(sh.resize((128, 128), Image.LANCZOS), float) / 255))

im, d = canvas(n); bar = [(.10, .355), (.78, .385), (.78, .355), (.955, .345), (.955, .655), (.78, .645), (.78, .615), (.10, .645)]   # Kanone (Rohr zeigt nach rechts)
d.polygon(P(bar, n), fill=255); d.ellipse(ell(n, .135, .5, .115, .146), fill=255); d.ellipse(ell(n, .025, .5, .022, .035), fill=255); sh, q = shade(im, 90)
for i in range(60): v_ = i / 60; q.rectangle(box(n, 0, .34 + v_ * .32, 1, .34 + v_ * .32 + .008), fill=int(70 + 185 * math.exp(-((v_ - .27) / .16) ** 2) + 40 * math.exp(-((v_ - .85) / .10) ** 2)))
for x0, w in ((.23, .03), (.52, .025), (.775, .03)): q.rectangle(box(n, x0, .3, x0 + w, .7), fill=50); q.rectangle(box(n, x0, .41, x0 + w, .45), fill=230)
q.ellipse(ell(n, .945, .5, .022, .14), fill=12); put(2, 11, finish(im, n, glow=3, power=.4, shade=sh).crop((0, 64, 256, 192)))
im, d = canvas(128); c = 64 * S; d.ellipse(ell(128, .5, .5, .46, .46), fill=255); d.ellipse(ell(128, .5, .5, .35, .35), fill=0); sh, q = shade(im, 190); q.ellipse(ell(128, .5, .5, .46, .46), fill=110); q.ellipse(ell(128, .5, .5, .425, .425), fill=200)   # Rad
for i in range(8): a = i * math.pi / 4; [e_.line(P([(.5, .5), (.5 + math.cos(a) * .37, .5 + math.sin(a) * .37)], 128), fill=v, width=8 * S) for e_, v in ((d, 255), (q, 170))]
d.ellipse(ell(128, .5, .5, .12, .12), fill=255); q.ellipse(ell(128, .5, .5, .12, .12), fill=100); q.ellipse(ell(128, .5, .5, .06, .06), fill=230); put(2, 12, finish(im, 128, glow=2, power=.4, shade=sh))
x, y = field(128); r = np.hypot(x, y); put(3, 12, arr(np.clip((.97 - r) * 22, 0, 1), .40 + .60 * np.clip(1 - np.hypot(x + .32, y + .38) / 1.35, 0, 1) ** 1.1 + .25 * np.exp(-(np.hypot(x + .36, y + .42) / .20) ** 2)))   # Kugel (Tentakel, Schlangen)
im, d = canvas(128); hd = sm([(.02, .36), (.24, .30), (.46, .18), (.70, .26), (.90, .44), (.93, .54), (.80, .60), (.62, .62), (.82, .70), (.74, .78), (.46, .80), (.24, .70), (.02, .64)]); d.polygon(P(hd, 128), fill=255)   # Schlangenkopf (nach rechts)
d.line(P([(.72, .66), (.90, .66), (.985, .60)], 128), fill=255, width=2 * S); d.line(P([(.90, .66), (.985, .72)], 128), fill=255, width=2 * S); sh, q = shade(im, 200); q.polygon(P([(0, .56), (.62, .62), (.82, .70), (.74, .80), (0, .82)], 128), fill=145); q.polygon(P([(.60, .60), (.86, .60), (.80, .68), (.58, .64)], 128), fill=25)
for xx in (.70, .80): q.polygon(P([(xx, .59), (xx + .045, .59), (xx + .02, .685)], 128), fill=255); d.polygon(P([(xx, .59), (xx + .045, .59), (xx + .02, .685)], 128), fill=255)
q.ellipse(ell(128, .60, .37, .065, .055), fill=255); q.ellipse(ell(128, .615, .37, .016, .05), fill=0); put(4, 12, finish(im, 128, glow=3, power=.4, shade=sh))
im, d = canvas(128); fn = sm([(.10, 1.0), (.22, .62), (.42, .28), (.72, .05), (.80, .07), (.72, .34), (.76, .66), (.90, 1.0)]); d.polygon(P(fn + [(.9, 1), (.1, 1)], 128), fill=255); sh, q = shade(im, 200); q.polygon(P([(.45, 1), (.5, .5), (.78, .05), (.95, 1)], 128), fill=140); put(6, 11, finish(im, 128, glow=2, power=.3, shade=soft(sh, 3)[0]))   # Flosse
im, d = canvas(128); d.polygon(P([(.06, .10), (.94, .10), (.94, .62), (.06, .93)], 128), fill=255); sh, q = shade(im, 190); q.polygon(P([(.3, .1), (.55, .1), (.30, .9), (.06, .9)], 128), fill=230); q.rectangle(box(128, 0, 0, 1, .27), fill=85)   # Fallbeil
q.polygon(P([(.94, .52), (.94, .64), (.06, .95), (.06, .81)], 128), fill=255)
for k in range(4): q.ellipse(ell(128, .17 + k * .22, .185, .028, .028), fill=210)
put(7, 11, finish(im, 128, glow=3, power=.5, shade=sh))

W, H = 256, 128; im = Image.new("L", (W * S, H * S), 0); d = ImageDraw.Draw(im)   # FAIL (Stempel)
f = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 74 * S); d.text((W * S // 2, H * S // 2), "FAIL", 255, font=f, anchor="mm", stroke_width=2 * S); d.rounded_rectangle([12 * S, 14 * S, 244 * S, 114 * S], radius=12 * S, outline=255, width=6 * S)
m = np.asarray(im.resize((W, H), Image.LANCZOS), float) / 255; g = np.asarray(im.filter(ImageFilter.GaussianBlur(4 * S)).resize((W, H), Image.LANCZOS), float) / 255
A.paste(Image.fromarray((np.dstack([np.ones((H, W))] * 3 + [np.clip(np.maximum(m, g * .8 * (1 - m)), 0, 1)]) * 255).round().astype("uint8"), "RGBA"), (4 * 128, 11 * 128))

n = 128; im, d = canvas(n); rgb = Image.new("RGB", im.size, (232, 176, 48)); q = ImageDraw.Draw(rgb)   # Totem (eigene Zeichnung, farbig)
body = mir([(.60, .97), (.66, .80), (.68, .60), (.84, .62), (.97, .50), (.95, .38), (.80, .42), (.70, .40), (.76, .30), (.74, .12), (.62, .04)]); d.polygon(P(body, n), fill=255)
q.polygon(P([(.5, 0), (1, 0), (1, 1), (.5, 1)], n), fill=(205, 143, 34)); q.polygon(P([(.27, .10), (.40, .05), (.60, .05), (.73, .10), (.73, .16), (.27, .16)], n), fill=(255, 224, 120))
q.polygon(P(mir([(.62, .97), (.66, .80), (.68, .60), (.60, .55)]), n), fill=(196, 128, 28)); q.polygon(P(mir([(.60, .60), (.57, .80), (.53, .93)]), n), fill=(72, 200, 104)); q.polygon(P(mir([(.55, .63), (.53, .78), (.51, .86)]), n), fill=(168, 255, 180))
for e in (-1, 1):
    q.rectangle(ell(n, .5 + e * .115, .245, .068, .050), fill=(94, 56, 14)); q.rectangle(ell(n, .5 + e * .115, .245, .050, .034), fill=(64, 224, 112)); q.rectangle(ell(n, .5 + e * .125, .235, .018, .014), fill=(235, 255, 235))
    for k in range(3): q.line(P([(.5 + e * (.74 + k * .07), .41 - k * .005), (.5 + e * (.72 + k * .07), .61 - k * .03)] if False else [(.5 + e * (.24 + k * .07), .41), (.5 + e * (.22 + k * .07), .61)], n), fill=(150, 96, 20), width=2 * S)
q.polygon(P([(.47, .27), (.53, .27), (.55, .345), (.45, .345)], n), fill=(255, 224, 120)); q.rectangle(box(n, .40, .365, .60, .385), fill=(94, 56, 14)); q.line(P(body + body[:1], n), fill=(120, 74, 14), width=3 * S)
zig = [(.5 + (.06 if i % 2 else -.05), i / 8) for i in range(9)]
for col, side in ((6, 0), (7, 1)):
    mk = Image.new("L", im.size, 0); ImageDraw.Draw(mk).polygon(P(zig + ([(-.1, 1), (-.1, 0)] if side == 0 else [(1.1, 1), (1.1, 0)]), n), fill=255)
    a_ = np.asarray(Image.fromarray(np.minimum(np.asarray(im), np.asarray(mk))).resize((n, n), Image.LANCZOS)); put(col, 12, Image.fromarray(np.dstack([np.asarray(rgb.resize((n, n), Image.LANCZOS)), a_]).astype("uint8"), "RGBA"))

# ---- Zug, Treibsand, Schach
def wide(cw, ch): im = Image.new("L", (cw * 128 * S, ch * 128 * S), 0); return im, ImageDraw.Draw(im)
def px(*v): return [k * S for k in v]
def pp(pts): return [(x * S, y * S) for x, y in pts]
def fin2(im, sh, glow=3, power=.4):
    """Wie finish, aber für beliebig breite Bilder."""
    w, h = im.size[0] // S, im.size[1] // S
    m = np.asarray(im.resize((w, h), Image.LANCZOS), float) / 255; g = np.asarray(im.filter(ImageFilter.GaussianBlur(glow * S)).resize((w, h), Image.LANCZOS), float) / 255
    a = np.maximum(m, np.clip(g * 1.6, 0, 1) * power * (1 - m)); l = np.where(m > .02, np.asarray(sh.resize((w, h), Image.LANCZOS), float), 255)
    return Image.fromarray(np.dstack([l, l, l, a * 255]).round().astype("uint8"), "RGBA")
def tubeh(q, x0, y0, x1, y1, lo=60, hi=255):
    """Liegendes Rohr mit Glanz."""
    for i in range(int(y0), int(y1)): v = (i - y0) / (y1 - y0); q.rectangle(px(x0, i, x1, i + 1), fill=int(lo + (hi - lo) * math.exp(-((v - .28) / .20) ** 2) + 30 * math.exp(-((v - .9) / .10) ** 2)))
def tubev(q, x0, y0, x1, y1, lo=70, hi=250):
    for i in range(int(x0), int(x1)): v = (i - x0) / (x1 - x0); q.rectangle(px(i, y0, i + 1, y1), fill=int(lo + (hi - lo) * math.exp(-((v - .32) / .22) ** 2)))

im, d = wide(3, 2)   # Lok (fährt nach rechts), 384 x 256, Räder kommen einzeln dazu
cab = [(14, 56), (112, 56), (112, 178), (14, 178)]; roof = [(4, 44), (122, 44), (126, 58), (0, 58)]; frame = (10, 176, 340, 200); catcher = [(330, 176), (352, 176), (380, 246), (322, 246)]
chim = [(272, 84), (276, 40), (264, 14), (318, 14), (306, 40), (310, 84)]
for q_ in (cab, roof, catcher, chim): d.polygon(pp(q_), fill=255)
d.rectangle(px(*frame), fill=255); d.rectangle(px(100, 82, 334, 176), fill=255); d.ellipse(px(318, 82, 352, 176), fill=255); d.ellipse(px(186, 56, 228, 104), fill=255); d.ellipse(px(140, 62, 170, 100), fill=255); d.rectangle(px(148, 48, 162, 80), fill=255); d.rounded_rectangle(px(326, 92, 366, 128), 5 * S, fill=255)
sh = Image.new("L", im.size, 120); q = ImageDraw.Draw(sh)
q.ellipse(px(140, 62, 170, 100), fill=200); q.rectangle(px(148, 48, 162, 80), fill=235); q.ellipse(px(186, 56, 228, 104), fill=190); q.ellipse(px(194, 60, 210, 80), fill=250)
tubev(q, 264, 10, 318, 86); q.rectangle(px(262, 12, 320, 22), fill=70); tubeh(q, 98, 82, 336, 176); q.ellipse(px(316, 82, 352, 176), fill=70); q.ellipse(px(322, 92, 346, 166), fill=120); q.ellipse(px(329, 118, 339, 140), fill=225)
for x0 in (128, 178, 236, 316): q.rectangle(px(x0, 82, x0 + 5, 176), fill=235); q.rectangle(px(x0 + 5, 82, x0 + 7, 176), fill=45)
q.polygon(pp(cab), fill=165); q.polygon(pp(roof), fill=80); q.rectangle(px(0, 54, 126, 58), fill=215); q.rounded_rectangle(px(28, 72, 60, 118), 5 * S, fill=255, outline=50, width=3 * S); q.rounded_rectangle(px(68, 72, 100, 118), 5 * S, fill=255, outline=50, width=3 * S)
for x0, y0 in ((28, 128), (68, 128)): q.rectangle(px(x0, y0, x0 + 32, y0 + 38), outline=95, width=2 * S)
q.rectangle(px(*frame), fill=70); q.rectangle(px(10, 178, 340, 183), fill=225); q.polygon(pp(catcher), fill=110)
for k in range(5): q.line(pp([(334 + k * 4.4, 178), (326 + k * 12.5, 246)]), fill=235, width=3 * S)
q.line(pp([(322, 244), (380, 244)]), fill=235, width=4 * S); q.rounded_rectangle(px(326, 92, 366, 128), 5 * S, fill=80); q.ellipse(px(344, 95, 364, 125), fill=255)
A.paste(fin2(im, sh), (0, 13 * 128))

im, d = wide(2, 2)   # Waggon, 256 x 256
d.rounded_rectangle(px(8, 52, 248, 188), 8 * S, fill=255); d.rounded_rectangle(px(2, 40, 254, 62), 10 * S, fill=255); d.rectangle(px(8, 184, 248, 202), fill=255); d.rectangle(px(0, 186, 256, 194), fill=255)
sh = Image.new("L", im.size, 160); q = ImageDraw.Draw(sh); q.rectangle(px(0, 52, 256, 130), fill=175); q.rectangle(px(0, 134, 256, 188), fill=125); q.rectangle(px(0, 130, 256, 135), fill=245); q.rounded_rectangle(px(2, 40, 254, 62), 10 * S, fill=75); q.rectangle(px(6, 57, 250, 61), fill=215); q.rectangle(px(0, 184, 256, 204), fill=65)
for k in range(5): q.rounded_rectangle(px(20 + k * 45, 74, 54 + k * 45, 120), 5 * S, fill=255, outline=50, width=3 * S)
for k in range(12): q.line(pp([(18 + k * 20, 138), (18 + k * 20, 182)]), fill=95, width=S)
A.paste(fin2(im, sh), (3 * 128, 13 * 128))

x, y = field(256); r = np.hypot(x, y); w = np.arctan2(y, x); nz = np.random.default_rng(5).random((256, 256)); nz2 = np.asarray(Image.fromarray((nz * 255).astype("uint8")).filter(ImageFilter.GaussianBlur(1.2)), float) / 255   # Treibsand
A.paste(arr(np.clip((.95 + .025 * np.sin(w * 7) + .02 * np.sin(w * 11 + 1) - r) * 12, 0, 1), (.72 + .20 * np.sin(r * 34 - w * 2) * np.clip(r * 2.5, 0, 1)) * (.55 + .45 * np.clip(r / .45, 0, 1)) + (nz2 - .5) * .75), (5 * 128, 13 * 128))

def turned(prof, top, extra=None, eyes=None):
    """Gedrechselte Schachfigur 128 x 256 aus halbem Profil (Halbbreite, y)."""
    im, d = wide(1, 2); pr = prof; pts = [(64 + a, b) for a, b in pr] + [(64 - a, b) for a, b in pr[::-1]]; d.polygon(pp(pts), fill=255); top(d, 255)
    sh = Image.new("L", im.size, 150); q = ImageDraw.Draw(sh); ys = [b for _, b in pr]
    for i in range(int(min(ys)), int(max(ys))):
        hw = np.interp(i, ys, [a for a, _ in pr])
        for k in range(32): v = k / 32; q.rectangle(px(64 - hw + v * 2 * hw, i, 64 - hw + (v + .04) * 2 * hw, i + 1), fill=int(95 + 160 * math.exp(-((v - .3) / .2) ** 2) + 35 * math.exp(-((v - .95) / .08) ** 2)))
    for a, b in pr:
        if (a, b) in RINGS: q.rectangle(px(64 - a, b - 1, 64 + a, b + 1), fill=70)
    if extra: extra(q)
    return fin2(im, sh)
foot = [(20, 176), (26, 190), (34, 202), (44, 208), (46, 216), (40, 220), (52, 226), (56, 236), (56, 250)]; RINGS = {(44, 208), (40, 220), (56, 236)}
def qtop(d, v):
    d.polygon(pp([(28, 34), (40, 60), (46, 34), (56, 58), (64, 26), (72, 58), (82, 34), (88, 60), (100, 34), (90, 84), (38, 84)]), fill=v)
    for cx_, cy_ in ((28, 32), (46, 32), (82, 32), (100, 32)): d.ellipse(px(cx_ - 5, cy_ - 5, cx_ + 5, cy_ + 5), fill=v)
    d.ellipse(px(55, 10, 73, 28), fill=v)
def qx(q): qtop(q, 190); q.polygon(pp([(64, 26), (72, 58), (82, 34), (88, 60), (100, 34), (90, 84), (64, 84)]), fill=130); q.rectangle(px(38, 78, 90, 84), fill=240); q.ellipse(px(57, 12, 66, 21), fill=255)
RINGS |= {(34, 92), (28, 104)}
A.paste(turned([(26, 84), (34, 92), (24, 98), (28, 104), (17, 112), (14, 135)] + foot, qtop, qx), (7 * 128, 13 * 128))   # Dame
hrs = sm([(42, 178), (46, 150), (60, 126), (56, 118), (36, 128), (24, 122), (18, 108), (30, 90), (42, 66), (50, 44), (54, 26), (64, 40), (84, 52), (100, 84), (102, 120), (92, 152), (86, 178)])
def ktop(d, v): d.polygon(pp(hrs), fill=v)
def kx(q):
    ktop(q, 165); q.polygon(pp(sm([(70, 48), (92, 74), (96, 116), (88, 150), (84, 178), (70, 178), (80, 140), (84, 106), (78, 74)])), fill=110)
    for k in range(6): q.line(pp([(74 + k * 4, 56 + k * 17), (92 + k * 1.5, 62 + k * 18)]), fill=225, width=2 * S)
    q.ellipse(px(47, 66, 58, 77), fill=20); q.ellipse(px(49, 67, 53, 71), fill=255); q.ellipse(px(23, 106, 28, 111), fill=30); q.line(pp([(20, 114), (34, 116)]), fill=40, width=2 * S); q.line(pp([(46, 56), (32, 90), (24, 104)]), fill=240, width=3 * S)
A.paste(turned([(22, 176)] + foot[1:], ktop, kx), (0, 15 * 128))   # Springer

n = 256; im, d = canvas(n); d.rounded_rectangle([3 * S, 3 * S, 253 * S, 253 * S], 6 * S, fill=255); sh, q = shade(im, 70); q.rectangle(px(9, 9, 247, 247), outline=200, width=2 * S)   # Schachbrett
for i in range(64): x0, y0 = 16 + i % 8 * 28, 16 + i // 8 * 28; q.rectangle(px(x0, y0, x0 + 28, y0 + 28), fill=245 if (i + i // 8) % 2 else 95)
A.paste(fin2(im, sh, 1, .1), (128, 15 * 128))
im, d = wide(4, 1); f = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 61 * S); d.text((256 * S, 64 * S), "SCHACHMATT", 255, font=f, anchor="mm", stroke_width=2 * S); A.paste(fin2(im, Image.new("L", im.size, 255), 4, .8), (3 * 128, 15 * 128))   # Schrift
im, d = canvas(128); bs = [(.30, .02), (.36, .14), (.38, .30), (.34, .40), (.42, .52), (.46, .66), (.49, .72), (.49, .97)]; d.polygon(P(mir([(.5 + a, b) for a, b in bs]), 128), fill=255); sh, q = shade(im, 150)   # Sockel für den König
for i in range(32): v = i / 32; q.rectangle(box(128, v, 0, v + .04, 1), fill=int(95 + 160 * math.exp(-((v - .3) / .2) ** 2)))
for yy_ in (.10, .33, .48, .70): q.rectangle(box(128, 0, yy_, 1, yy_ + .025), fill=70); q.rectangle(box(128, 0, yy_ + .025, 1, yy_ + .05), fill=250)
put(7, 15, finish(im, 128, glow=2, power=.3, shade=sh))
im, d = canvas(128); kc = mir([(.5, .40), (.60, .42), (.78, .40), (.88, .50), (.82, .74), (.72, .97)]); d.polygon(P(kc, 128), fill=255); d.rectangle(box(128, .45, .02, .55, .45), fill=255); d.rectangle(box(128, .35, .12, .65, .22), fill=255); sh, q = shade(im, 170)   # Königskrone
for i in range(32): v = i / 32; q.rectangle(box(128, v, .38, v + .04, 1), fill=int(95 + 160 * math.exp(-((v - .3) / .2) ** 2)))
q.rectangle(box(128, .45, .02, .49, .45), fill=250); q.rectangle(box(128, .35, .12, .65, .15), fill=250); q.rectangle(box(128, 0, .82, 1, .86), fill=70); q.rectangle(box(128, 0, .86, 1, .90), fill=250); put(3, 16, finish(im, 128, glow=2, power=.3, shade=sh))
im, d = canvas(128); sh, q = shade(im, 225)   # Bahnübergang
for e_, v in ((d, 255), (q, 120)): e_.rectangle(box(128, .47, .05, .53, 1), fill=v)
for a, b in (((.14, .06), (.86, .42)), ((.14, .42), (.86, .06))):
    d.line(P([a, b], 128), fill=255, width=13 * S); q.line(P([a, b], 128), fill=60, width=13 * S); q.line(P([a, b], 128), fill=255, width=9 * S)
d.rectangle(box(128, .20, .53, .80, .72), fill=255); q.rectangle(box(128, .20, .53, .80, .72), fill=55)
for e in (-1, 1): q.ellipse(ell(128, .5 + e * .17, .625, .075, .075), fill=120)
put(4, 16, finish(im, 128, glow=2, power=.3, shade=sh))

out = __file__.rsplit("/", 2)[0] + "/src/main/resources/assets/pvputils/textures/fx/atlas.png"
A.save(out, optimize=True); open(out + ".mcmeta", "w").write('{"texture":{"blur":true}}')
if __name__ == "__main__":
    import sys
    if len(sys.argv) > 1: b = Image.new("RGBA", A.size, (52, 46, 74, 255)); b.alpha_composite(A); b.save(sys.argv[1])
