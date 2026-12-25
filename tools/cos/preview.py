import sys, importlib
from lib import *
S = '/tmp/claude-0/s/994619279625/scratchpad'; skin = S + '/skin.png'
def sheet(names, out, views, size=(420, 420), cols=None, body=range(6), center=(0, 18, 0), scale=9, mirror=(), pose=None):
    at = Atlas(); bake(at); W, H = size; ims = []
    for n in names:
        m = Model.ALL[n]
        for yaw, pitch in views: q = quads(m, at, (pose or {}).get(n), n in mirror) + (person(skin, body) if body is not None else []); ims.append(render(q, yaw, pitch, center, scale, W, H))
    cols = cols or len(views); o = Image.new('RGB', (cols * W, -(-len(ims) // cols) * H))
    for i, a in enumerate(ims): o.paste(a, (i % cols * W, i // cols * H))
    o.save(f'{S}/{out}.png'); return at
