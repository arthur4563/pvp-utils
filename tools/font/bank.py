"""Bank-Symbol neben den Namen (Noto Color Emoji, SIL Open Font License) in der passenden Größe je GUI-Stufe."""
import json, os
from PIL import Image, ImageDraw, ImageFont, ImageFilter
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../src/main/resources/assets/pvputils')
f = ImageFont.truetype('/usr/share/fonts/truetype/noto/NotoColorEmoji.ttf', 109); im = Image.new('RGBA', (160, 160), (0, 0, 0, 0)); ImageDraw.Draw(im).text((10, 10), '\U0001F3E6', font=f, embedded_color=True)
im = im.crop(im.getbbox()); q = max(im.size); sq = Image.new('RGBA', (q, q), (0, 0, 0, 0)); sq.paste(im, ((q - im.width) // 2, (q - im.height) // 2)); os.makedirs(R + '/textures/font', exist_ok=True)
for n in range(1, 7):
    s = 9 * n; a = sq.resize((s, s), Image.LANCZOS)
    if n > 1: a = a.filter(ImageFilter.UnsharpMask(.6, 60, 0))
    p = a.load() # fast durchsichtige Ränder weg, sonst sieht man einen grauen Saum
    for y in range(s):
        for x in range(s):
            r, g, b, al = p[x, y]; p[x, y] = (r, g, b, 0 if al < 60 else al)
    a.save(f'{R}/textures/font/bank{n}.png', optimize=True)
    json.dump(dict(providers=[dict(type='bitmap', file=f'pvputils:font/bank{n}.png', height=9, ascent=8, chars=['\uE9F2'])]), open(f'{R}/font/bank{n}.json', 'w'), indent=1)
sq.save('/tmp/claude-0/s/994619279625/scratchpad/bank.png') if os.path.isdir('/tmp/claude-0/s/994619279625/scratchpad') else None
