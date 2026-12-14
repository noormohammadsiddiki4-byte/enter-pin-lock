import os
from PIL import Image

base = '/home/linuxuser/agents/client/workspace/projects/app-lock/SAVED/ENTER-PIN-v1'
src = '/home/linuxuser/agents/client/workspace/projects/app-lock/hush_gold.png'

im = Image.open(src).convert('RGBA')
bbox = im.getbbox()
im2 = im.crop(bbox)
w, h = im2.size
side = max(w, h)

# in-app logo: transparent, trimmed square
lsq = Image.new('RGBA', (side, side), (0, 0, 0, 0))
lsq.paste(im2, ((side - w) // 2, (side - h) // 2), im2)
lsq.save(base + '/app/src/main/res/drawable-nodpi/hush_logo.png')
print('hush_logo.png', lsq.size)

# launcher icons on a dark background so the gold pops
dark = Image.new('RGBA', (side, side), (11, 16, 32, 255))
inner = int(side * 0.72)
lg = im2.resize((inner, int(inner * h / w)))
dark.paste(lg, ((side - lg.size[0]) // 2, (side - lg.size[1]) // 2), lg)

sizes = {'mdpi': 48, 'hdpi': 72, 'xhdpi': 96, 'xxhdpi': 144, 'xxxhdpi': 192}
for d, px in sizes.items():
    p = base + '/app/src/main/res/mipmap-' + d
    os.makedirs(p, exist_ok=True)
    dark.resize((px, px)).save(p + '/ic_launcher.png')
    print('wrote', p + '/ic_launcher.png', px)

# adaptive foreground (transparent, safe zone)
fg = Image.new('RGBA', (432, 432), (0, 0, 0, 0))
lw = int(432 * 0.62)
l2 = im2.resize((lw, int(lw * h / w)))
fg.paste(l2, ((432 - l2.size[0]) // 2, (432 - l2.size[1]) // 2), l2)
fg.save(base + '/app/src/main/res/drawable-nodpi/ic_foreground.png')
print('wrote ic_foreground.png')
