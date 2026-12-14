import os
from PIL import Image

im = Image.open('/home/linuxuser/agents/client/workspace/projects/app-lock/hush_real.png').convert('RGBA')
bbox = im.getbbox()
im2 = im.crop(bbox)
w, h = im2.size
side = max(w, h)
sq = Image.new('RGBA', (side, side), (11, 16, 32, 255))
inner = int(side * 0.72)
logo = im2.resize((inner, int(inner * h / w)))
sq.paste(logo, ((side - logo.size[0]) // 2, (side - logo.size[1]) // 2), logo)

sizes = {'mdpi': 48, 'hdpi': 72, 'xhdpi': 96, 'xxhdpi': 144, 'xxxhdpi': 192}
for d, px in sizes.items():
    p = 'app/src/main/res/mipmap-' + d
    os.makedirs(p, exist_ok=True)
    sq.resize((px, px)).save(p + '/ic_launcher.png')
    print('wrote', p + '/ic_launcher.png', px)
