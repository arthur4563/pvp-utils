"""Flaggen-Atlas fürs Spiel: python3 tools/cos/flags.py <Ordner png250px aus npm svg-country-flags (gemeinfrei)> <names.txt>
flags.png: 96x64 pro Land, flags_cape.png: 80x128 hochkant für Umhang und Banner, flags.json: Namen in dieser Reihenfolge."""
import sys, os, json, math
import numpy as np
from PIL import Image, ImageDraw
SRC, NAMES = sys.argv[1], sys.argv[2]; T = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../src/main/resources/assets/pvputils')
names = dict(l.rstrip('\n').split('\t') for l in open(NAMES))
# Gebiete ohne eigene Flagge und aufgelöste Länder
for c in 'sh aq an bl bq bv gf gp hm io mf mq pm re sj um yt nc cp wf tf cc cx nf gs'.split(): names.pop(c, None)
names.update({'xk': 'Kosovo', 'gb-eng': 'England', 'gb-sct': 'Schottland', 'gb-wls': 'Wales', 'eu': 'Europa', 'us': 'USA', 'ps': 'Palästina', 'mk': 'Nordmazedonien', 'gb': 'Großbritannien', 'cd': 'Kongo (DR)', 'cg': 'Kongo (Rep.)', 'ae': 'V. A. Emirate', 'hk': 'Hongkong', 'mo': 'Macau', 'ba': 'Bosnien-Herzeg.', 'va': 'Vatikan', 'ru': 'Russland'})
def star(d, cx, cy, r, c, rot=-90): d.polygon([(cx + math.cos(math.radians(rot + i * 36)) * (r if i % 2 == 0 else r * .382), cy + math.sin(math.radians(rot + i * 36)) * (r if i % 2 == 0 else r * .382)) for i in range(10)], fill=c)
def syria():
    im = Image.new('RGB', (1200, 800), (255, 255, 255)); d = ImageDraw.Draw(im); d.rectangle((0, 0, 1200, 266), fill=(0, 122, 61)); d.rectangle((0, 534, 1200, 800), fill=(0, 0, 0)); [star(d, x, 408, 105, (206, 17, 38)) for x in (300, 600, 900)]; return im
def load(c):
    if c == 'sy': return syria()
    im = Image.open(f'{SRC}/{c}.png').convert('RGBA'); a = np.asarray(im).astype(float); al = a[..., 3:] / 255; return Image.fromarray((a[..., :3] * al + (1 - al) * a[..., :3][al[..., 0] > .9].mean(0) if al.min() < .5 else a[..., :3]).astype('uint8'))
def cape(im):
    """Flagge auf 10x16: gleichmäßige Streifen strecken, Zeichen in der Mitte in ihrer Form lassen."""
    W, H = 160, 256; w, h = im.size; a = np.asarray(im).astype(float); st = im.resize((W, H), Image.LANCZOS); best = None
    # Grund aus den Rändern lesen: links und rechts gleich = Querstreifen, oben und unten gleich = Längsstreifen
    L, R, O, U = np.median(a[:, 2:w // 14], 1), np.median(a[:, -(w // 14):-2], 1), np.median(a[2:h // 12], 0), np.median(a[-(h // 12):-2], 0)
    for ok, bg in (((np.abs(L - R).max(-1) < 30).mean() > .97, np.repeat(((L + R) / 2)[:, None], w, 1)), ((np.abs(O - U).max(-1) < 30).mean() > .97, np.repeat(((O + U) / 2)[None], h, 0))):
        if ok: e = np.abs(a - bg).max(-1); best = min(best or (9, 0, 0), ((e > 40).mean(), bg, e), key=lambda t: t[0])
    if best is None: return st, 'gestreckt'
    f, bg, e = best; m = e > 40; ys, xs = np.where(m)
    if f < .004: return st, 'Streifen'
    x0, x1, y0, y1 = np.percentile(xs, .2), np.percentile(xs, 99.8), np.percentile(ys, .2), np.percentile(ys, 99.8); bw, bh = x1 - x0, y1 - y0
    if max(m[:, :3].mean(), m[:, -3:].mean(), m[:3].mean(), m[-3:].mean()) > .03 or bw > w * .86: return st, 'gestreckt'
    B = Image.fromarray(bg.astype('uint8')).resize((W, H), Image.LANCZOS); k = min(W * .74 / bw, H * .62 / bh, W / w * 1.75); p = 3; box = (max(0, int(x0) - p), max(0, int(y0) - p), min(w, int(x1) + p), min(h, int(y1) + p)); cr = im.crop(box); sz = (max(1, round(cr.width * k)), max(1, round(cr.height * k)))
    al = Image.fromarray((np.clip((e[box[1]:box[3], box[0]:box[2]] - 14) / 26, 0, 1) * 255).astype('uint8')).resize(sz, Image.LANCZOS)
    cx, cy = (x0 + x1) / 2 / w, (y0 + y1) / 2 / h; cx = .5 if bw > w * .3 or abs(cx - .5) < .12 else cx * .6 + .2; X = min(max(0, round(cx * W - sz[0] / 2)), W - sz[0]); Y = min(max(0, round(cy * H - sz[1] / 2)), H - sz[1]); B.paste(cr.resize(sz, Image.LANCZOS), (X, Y), al); return B, 'Zeichen'
def fabric(a, k=.05):
    H, W = a.shape[:2]; x = np.linspace(0, 1, W)[None]; y = np.linspace(0, 1, H)[:, None]; return a * (1 + k * np.sin(x * 17 + np.sin(y * 3) * 1.4) * (.3 + y) - .12 * (np.abs(x - .5) * 2) ** 8)[..., None]
codes = sorted([c for c in names if c == 'sy' or os.path.exists(f'{SRC}/{c}.png')], key=lambda c: names[c].lower().translate(str.maketrans('äöüåé', 'aouae'))); n = len(codes); how = {}
A, C = Image.new('RGB', (16 * 96, -(-n // 16) * 64)), Image.new('RGB', (16 * 80, -(-n // 16) * 128))
for i, c in enumerate(codes):
    im = load(c); A.paste(im.resize((96, 64), Image.LANCZOS), (i % 16 * 96, i // 16 * 64)); k, how[c] = cape(im); C.paste(Image.fromarray(fabric(np.asarray(k.resize((80, 128), Image.LANCZOS)).astype(float)).clip(0, 255).astype('uint8')), (i % 16 * 80, i // 16 * 128))
A.quantize(256, dither=Image.Dither.NONE).save(T + '/textures/cos/flags.png', optimize=True); C.quantize(256, dither=Image.Dither.NONE).save(T + '/textures/cos/flags_cape.png', optimize=True)
json.dump([[c.replace('-', '_'), names[c]] for c in codes], open(T + '/cos_flags.json', 'w'), ensure_ascii=False, separators=(',', ':'))
print(n, 'Länder', A.size, C.size, {k: list(how.values()).count(k) for k in set(how.values())}); print('gestreckt:', ' '.join(c for c in codes if how[c] == 'gestreckt'))
