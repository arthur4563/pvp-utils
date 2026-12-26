"""Schrift fürs Menü: kleinere TTF (nur lateinische Zeichen) und je Schriftgröße in Bildschirm-Pixeln eine Datei. python3 tools/font/make.py <Inter-Medium.ttf>"""
import json, os, sys, glob
from fontTools import subset
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../src/main/resources/assets/pvputils/font')
data = open(sys.argv[1], 'rb').read(); tmp = R + '/_in.ttf'; open(tmp, 'wb').write(data)
subset.main([tmp, '--output-file=' + R + '/inter.ttf', '--unicodes=U+0020-024F,U+0300-036F,U+1E00-1EFF,U+2000-206F,U+20A0-20BF,U+2100-214F,U+2190-21FF,U+2200-22FF,U+25A0-25FF', '--layout-features=', '--notdef-outline', '--name-IDs=*']); os.remove(tmp)
for f in glob.glob(R + '/smooth*.json'): os.remove(f)
SIZES = list(range(8, 33)) + [36, 40, 44, 48]
for p in SIZES:
    for big, size in (('', 8.0), ('big', 12.0)):
        o = p / 8; shift = int(.5 * o + .49) / o # ganze Pixel nach unten, sonst wird die Schrift matschig
        json.dump(dict(providers=[dict(type='ttf', file='pvputils:inter.ttf', size=size, oversample=o, shift=[0.0, shift], skip='\ue9f1'), dict(type='reference', id='minecraft:default')]), open(f'{R}/smooth{big}{p}.json', 'w'), indent=1)
print(os.path.getsize(R + '/inter.ttf') // 1024, 'KB', len(SIZES) * 2, 'Größen')
