"""Zeichnet alle Grafiken für die Pop-/Kill-Effekte (komplett selbst erzeugt) in einen Atlas.
Aufruf: python3 tools/fx_atlas.py   ->  assets/pvputils/textures/fx/atlas.png"""
import math, random
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

S = 4                       # vierfach groß zeichnen, dann verkleinern (weiche Kanten)
A = Image.new("RGBA", (1024, 1152), (255, 255, 255, 0))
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

out = __file__.rsplit("/", 2)[0] + "/src/main/resources/assets/pvputils/textures/fx/atlas.png"
A.save(out, optimize=True); open(out + ".mcmeta", "w").write('{"texture":{"blur":true}}')
if __name__ == "__main__":
    import sys
    if len(sys.argv) > 1: b = Image.new("RGBA", A.size, (52, 46, 74, 255)); b.alpha_composite(A); b.save(sys.argv[1])
