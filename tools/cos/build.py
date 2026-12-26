"""Baut alle Bilder und Modelle für die Cosmetics: python3 tools/cos/build.py"""
import os, sys, json, glob
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from lib import *
import wings, hats, gear, pets, more, pets2, pro, kit, neon, capes, capes_live
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../src/main/resources/assets/pvputils'); T = R + '/textures/cos'
for f in glob.glob(T + '/cape/*'): os.remove(f)
os.makedirs(T + '/cape', exist_ok=True)
at = Atlas(1024); d = bake(at); h = 256
while h < at.y + at.row: h *= 2
Image.fromarray(at.img[:h]).save(T + '/atlas.png', optimize=True); Image.fromarray(at.glow[:h]).save(T + '/glow.png', optimize=True)
json.dump(dict(w=1024, h=h, models=d), open(R + '/cos_models.json', 'w'), separators=(',', ':'))
capes_live.make(T + '/cape'); ims = capes.make(T + '/cape'); print('Atlas', h, 'Zeilen', at.y + at.row, 'Quader', sum(len(b['c']) for m in d.values() for b in m), {k: sum(len(b['c']) for b in m) for k, m in d.items()})
if len(sys.argv) > 1:
    o = Image.new('RGB', (6 * 210, 2 * 330)); [o.paste(a.resize((200, 320)), (i % 6 * 210, i // 6 * 330)) for i, a in enumerate(ims)]; o.save(sys.argv[1] + '/capes.png')
import subprocess, sys, os; subprocess.run([sys.executable, os.path.join(os.path.dirname(os.path.abspath(__file__)), 'closed.py'), R], check=True)
