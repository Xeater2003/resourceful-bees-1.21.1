"""Draws the CurseForge logo for the unofficial 1.21.1 port: an original pixel-art bee on honeycomb.
python3 curseforge/make_logo.py  ->  curseforge/logo.png (512x512)"""
import math, os
from PIL import Image, ImageDraw, ImageFont, ImageFilter

S = 512
img = Image.new('RGBA', (S, S))
d = ImageDraw.Draw(img)

# background: warm honey gradient
for y in range(S):
    t = y / S
    c = (int(255 - 40 * t), int(196 - 70 * t), int(60 - 30 * t))
    d.line([(0, y), (S, y)], fill=c)

# honeycomb grid
def hexagon(cx, cy, r):
    return [(cx + r * math.cos(math.radians(60 * k)), cy + r * math.sin(math.radians(60 * k))) for k in range(6)]
r = 46
comb = Image.new('RGBA', (S, S), (0, 0, 0, 0))
cd = ImageDraw.Draw(comb)
for row in range(-1, 9):
    for col in range(-1, 8):
        cx = col * r * 1.5
        cy = row * r * math.sqrt(3) + (r * math.sqrt(3) / 2 if col % 2 else 0)
        cd.polygon(hexagon(cx, cy, r - 3), fill=(255, 225, 120, 60), outline=(150, 80, 10, 110), width=4)
img = Image.alpha_composite(img, comb)

# pixel-art bee (original design), facing left
B = [
    "......WWW..WWW....",
    ".....WwwwWWwwwW...",
    ".....WwwwwWwwwW...",
    "......WWWW.WWW....",
    "...YYYYYKKYYKKYY..",
    "..YYYYYYKKYYKKYYY.",
    ".YYEKYYYKKYYKKYYYS",
    ".YYKKYYYKKYYKKYYYS",
    ".YYYYYYYKKYYKKYYY.",
    "..DDDDDDKKDDKKDD..",
    "...DDDDDKKDDKKD...",
    "....L...L....L....",
]
P = {'Y': (247, 196, 46), 'D': (214, 150, 24), 'K': (43, 31, 22), 'W': (240, 248, 255), 'w': (185, 216, 240),
     'E': (255, 255, 255), 'S': (110, 80, 45), 'L': (43, 31, 22)}
px = 20
bw, bh = len(B[0]) * px, len(B) * px
ox, oy = (S - bw) // 2, 92
# soft shadow
sh = Image.new('RGBA', (S, S), (0, 0, 0, 0))
sd = ImageDraw.Draw(sh)
sd.ellipse([ox + 40, oy + bh + 4, ox + bw - 30, oy + bh + 34], fill=(90, 40, 0, 110))
img = Image.alpha_composite(img, sh.filter(ImageFilter.GaussianBlur(8)))
bee = Image.new('RGBA', (S, S), (0, 0, 0, 0))
bd = ImageDraw.Draw(bee)
for y, row in enumerate(B):
    for x, ch in enumerate(row):
        if ch in P:
            bd.rectangle([ox + x * px, oy + y * px, ox + (x + 1) * px - 1, oy + (y + 1) * px - 1], fill=P[ch])
# dark outline around the bee
mask = bee.split()[3]
outline = Image.new('RGBA', (S, S), (60, 30, 5, 255))
outline.putalpha(mask.filter(ImageFilter.MaxFilter(9)))
img = Image.alpha_composite(img, outline)
img = Image.alpha_composite(img, bee)

# title ribbon
d = ImageDraw.Draw(img)
def font(size, bold=True):
    return ImageFont.truetype('/System/Library/Fonts/Avenir Next.ttc', size, index=(0 if bold else 7))
d.rounded_rectangle([28, 352, S - 28, 440], radius=18, fill=(43, 31, 22), outline=(255, 214, 90), width=5)
title = 'RESOURCEFUL BEES'
f = font(40)
w = d.textlength(title, font=f)
d.text(((S - w) / 2, 366), title, font=f, fill=(255, 214, 90))
sub = 'UNOFFICIAL PORT'
f2 = font(22)
w2 = d.textlength(sub, font=f2)
d.text(((S - w2) / 2, 408), sub, font=f2, fill=(240, 230, 210))
# version badge
d.rounded_rectangle([S - 168, 26, S - 26, 84], radius=29, fill=(45, 150, 90), outline=(255, 255, 255), width=4)
v = '1.21.1'
f3 = font(32)
w3 = d.textlength(v, font=f3)
d.text((S - 97 - w3 / 2, 32), v, font=f3, fill=(255, 255, 255))
nf = 'NeoForge'
f4 = font(24)
w4 = d.textlength(nf, font=f4)
d.rounded_rectangle([26, 26, 26 + w4 + 32, 76], radius=25, fill=(43, 31, 22))
d.text((42, 34), nf, font=f4, fill=(255, 214, 90))

out = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'logo.png')
img.convert('RGB').save(out)
print(out)
