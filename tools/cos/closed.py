"""Merkt sich in cos_models.json, welche Kästen rundum undurchsichtig sind ("z"): deren Rückseiten muss das Spiel nie zeichnen."""
import json, sys
from PIL import Image
R = sys.argv[1] if len(sys.argv) > 1 else 'src/main/resources/assets/pvputils'
d = json.load(open(R + '/cos_models.json')); a = Image.open(R + '/textures/cos/atlas.png').convert('RGBA').getchannel('A'); n = z = 0
def full(x):
    # Randpixel genau mitnehmen, auch wenn der Platz krumm ist
    import math
    return a.crop((math.floor(x[0]), math.floor(x[1]), max(math.floor(x[0]) + 1, math.ceil(x[0] + x[2])), max(math.floor(x[1]) + 1, math.ceil(x[1] + x[3])))).getextrema()[0] == 255
for bones in d['models'].values():
    for b in bones:
        for c in b['c']:
            c.pop('z', None); n += 1
            if min(c['s']) > 0 and all(f is not None and full(f) for f in c['f']): c['z'] = 1; z += 1
json.dump(d, open(R + '/cos_models.json', 'w'), separators=(',', ':')); print(z, 'von', n, 'Kästen geschlossen')
