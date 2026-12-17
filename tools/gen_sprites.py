#!/usr/bin/env python3
"""Generates every Arcane Auras particle / GUI texture procedurally (own art, no external assets).
Sprites are white/grey so the game can tint them per enchantment. Run: python3 tools/gen_sprites.py"""
import math, os, random
from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/arcaneauras/textures')
P = os.path.join(ROOT, 'particle'); G = os.path.join(ROOT, 'gui')
os.makedirs(P, exist_ok=True); os.makedirs(G, exist_ok=True)
N = 16; SS = 8  # draw at 128px then downsample -> soft but crisp 16px sprites

def canvas(): return Image.new('RGBA', (N * SS, N * SS), (0, 0, 0, 0))
def save(img, name, blur=0):
    if blur: img = img.filter(ImageFilter.GaussianBlur(blur))
    img.resize((N, N), Image.LANCZOS).save(os.path.join(P, name + '.png'))
def S(v): return v * SS
W = (255, 255, 255, 255)

def star(points, r_out, r_in, rot=0, fill=W, cx=8, cy=8):
    pts = []
    for i in range(points * 2):
        r = r_out if i % 2 == 0 else r_in
        a = rot + math.pi * i / points
        pts.append((S(cx) + S(r) * math.cos(a), S(cy) + S(r) * math.sin(a)))
    return pts

# sparkle: 4-point star with a soft core
im = canvas(); d = ImageDraw.Draw(im)
d.polygon(star(4, 7.5, 1.4, -math.pi / 2), fill=W)
d.ellipse([S(6), S(6), S(10), S(10)], fill=W); save(im, 'sparkle')
# twinkle: small plus
im = canvas(); d = ImageDraw.Draw(im)
d.polygon(star(4, 4.5, 0.9, -math.pi / 2), fill=W); save(im, 'twinkle')
# glow: radial soft dot
im = Image.new('RGBA', (N, N))
for y in range(N):
    for x in range(N):
        r = math.hypot(x - 7.5, y - 7.5) / 7.5
        a = max(0.0, 1 - r) ** 1.8
        im.putpixel((x, y), (255, 255, 255, int(255 * a)))
im.save(os.path.join(P, 'glow.png'))
# flames: three frames, white core fading to grey edges
for f in range(3):
    im = canvas(); d = ImageDraw.Draw(im)
    sway = [0, 1.2, -1.0][f]
    outer = [(S(8 + sway), S(0.5 + f * 0.6)), (S(12.5), S(8)), (S(12), S(13)), (S(8), S(15.5)), (S(4), S(13)), (S(3.5), S(8.5)), (S(6), S(5))]
    d.polygon(outer, fill=(200, 200, 200, 230))
    inner = [(S(8 + sway * 0.6), S(5 + f * 0.4)), (S(10.5), S(10)), (S(8), S(14.5)), (S(5.5), S(11)), (S(6.8), S(8))]
    d.polygon(inner, fill=W)
    save(im, 'flame_%d' % f, blur=SS * 0.35)
# snowflake: 6 arms with ticks
im = canvas(); d = ImageDraw.Draw(im)
for k in range(6):
    a = k * math.pi / 3
    x2, y2 = 8 + 7 * math.cos(a), 8 + 7 * math.sin(a)
    d.line([S(8), S(8), S(x2), S(y2)], fill=W, width=int(S(1.2)))
    for t in (0.55,):
        bx, by = 8 + 7 * t * math.cos(a), 8 + 7 * t * math.sin(a)
        for s in (-1, 1):
            b = a + s * math.pi / 4
            d.line([S(bx), S(by), S(bx + 2.2 * math.cos(b)), S(by + 2.2 * math.sin(b))], fill=W, width=int(S(1)))
save(im, 'snow')
# ray: tall holy beam cross
im = canvas(); d = ImageDraw.Draw(im)
d.polygon([(S(8), S(0)), (S(9.2), S(8)), (S(8), S(16)), (S(6.8), S(8))], fill=W)
d.polygon([(S(3), S(8)), (S(8), S(7.2)), (S(13), S(8)), (S(8), S(8.8))], fill=(255, 255, 255, 200))
save(im, 'ray', blur=SS * 0.25)
# web: small cobweb
im = canvas(); d = ImageDraw.Draw(im)
for k in range(8):
    a = k * math.pi / 4
    d.line([S(8), S(8), S(8 + 7.5 * math.cos(a)), S(8 + 7.5 * math.sin(a))], fill=(255, 255, 255, 220), width=int(S(0.8)))
for r in (2.6, 5.2):
    pts = [(S(8 + r * math.cos(k * math.pi / 4)), S(8 + r * math.sin(k * math.pi / 4))) for k in range(9)]
    d.line(pts, fill=(255, 255, 255, 220), width=int(S(0.8)))
save(im, 'web')
# coin: diamond gem with highlight
im = canvas(); d = ImageDraw.Draw(im)
d.polygon([(S(8), S(1)), (S(14), S(8)), (S(8), S(15)), (S(2), S(8))], fill=(215, 215, 215, 255))
d.polygon([(S(8), S(1)), (S(14), S(8)), (S(8), S(8))], fill=W)
d.polygon([(S(8), S(3.5)), (S(5), S(8)), (S(8), S(8))], fill=(255, 255, 255, 255))
save(im, 'coin')
# plus: healing cross with soft border
im = canvas(); d = ImageDraw.Draw(im)
d.rectangle([S(6), S(2), S(10), S(14)], fill=W); d.rectangle([S(2), S(6), S(14), S(10)], fill=W)
save(im, 'plus', blur=SS * 0.2)
# hex: shield hexagon outline
im = canvas(); d = ImageDraw.Draw(im)
hexp = [(S(8 + 7 * math.cos(math.pi / 6 + k * math.pi / 3)), S(8 + 7 * math.sin(math.pi / 6 + k * math.pi / 3))) for k in range(7)]
d.polygon(hexp[:6], fill=(255, 255, 255, 60)); d.line(hexp, fill=W, width=int(S(1.4)))
save(im, 'hex')
# spike: thorn triangle
im = canvas(); d = ImageDraw.Draw(im)
d.polygon([(S(8), S(0.5)), (S(11), S(15)), (S(5), S(15))], fill=W)
d.polygon([(S(8), S(0.5)), (S(8), S(15)), (S(5), S(15))], fill=(200, 200, 200, 255))
save(im, 'spike')
# bubble: ring + highlight
im = canvas(); d = ImageDraw.Draw(im)
d.ellipse([S(1.5), S(1.5), S(14.5), S(14.5)], outline=W, width=int(S(1.3)), fill=(255, 255, 255, 40))
d.ellipse([S(4), S(4), S(7), S(7)], fill=W); save(im, 'bubble')
# swirl: spiral
im = canvas(); d = ImageDraw.Draw(im)
pts = []
for i in range(120):
    t = i / 119 * 3.2 * math.pi; r = 0.6 + 6.6 * i / 119
    pts.append((S(8 + r * math.cos(t)), S(8 + r * math.sin(t))))
d.line(pts, fill=W, width=int(S(1.4))); save(im, 'swirl', blur=SS * 0.2)
# feather
im = canvas(); d = ImageDraw.Draw(im)
d.line([S(3), S(14), S(13), S(2)], fill=W, width=int(S(0.9)))
for i in range(9):
    t = 0.2 + i * 0.075; cx, cy = 3 + 10 * t, 14 - 12 * t; L = 3.5 * math.sin(math.pi * (t - 0.1) / 0.8)
    d.line([S(cx), S(cy), S(cx - L * 0.75), S(cy - L * 0.2)], fill=(240, 240, 240, 230), width=int(S(0.9)))
    d.line([S(cx), S(cy), S(cx + L * 0.2), S(cy + L * 0.75)], fill=(240, 240, 240, 230), width=int(S(0.9)))
save(im, 'feather')
# streak: horizontal speed line, bright head
im = canvas(); d = ImageDraw.Draw(im)
for x in range(N * SS):
    a = int(255 * (x / (N * SS)) ** 1.5)
    d.line([x, S(7.2), x, S(8.8)], fill=(255, 255, 255, a))
save(im, 'streak')
# bolt: lightning zigzag
im = canvas(); d = ImageDraw.Draw(im)
d.line([(S(10), S(0.5)), (S(5.5), S(7.5)), (S(10), S(8.5)), (S(6), S(15.5))], fill=W, width=int(S(1.6)), joint='curve')
save(im, 'bolt', blur=SS * 0.15)
# smoke: lumpy soft puff (void/curse)
im = canvas(); d = ImageDraw.Draw(im); rnd = random.Random(7)
for _ in range(7):
    cx, cy, r = rnd.uniform(5, 11), rnd.uniform(5, 11), rnd.uniform(2.5, 4.5)
    d.ellipse([S(cx - r), S(cy - r), S(cx + r), S(cy + r)], fill=(235, 235, 235, 150))
save(im, 'smoke', blur=SS * 0.9)
# runes: four angular glyphs
glyphs = [
    [((4, 2), (4, 14)), ((4, 5), (12, 2)), ((4, 9), (12, 6))],
    [((8, 2), (8, 14)), ((3, 6), (8, 2)), ((13, 6), (8, 2)), ((4, 12), (12, 12))],
    [((4, 2), (12, 14)), ((12, 2), (4, 14)), ((4, 8), (12, 8))],
    [((5, 2), (5, 14)), ((11, 2), (11, 14)), ((5, 8), (11, 4)), ((5, 12), (11, 8))],
]
for i, g in enumerate(glyphs):
    im = canvas(); d = ImageDraw.Draw(im)
    for (a, b) in g: d.line([S(a[0]), S(a[1]), S(b[0]), S(b[1])], fill=W, width=int(S(1.5)))
    save(im, 'rune_%d' % i, blur=SS * 0.12)
# ring: impact shock ring
im = canvas(); d = ImageDraw.Draw(im)
d.ellipse([S(1), S(1), S(15), S(15)], outline=W, width=int(S(1.6))); save(im, 'ring', blur=SS * 0.2)
# drop: droplet
im = canvas(); d = ImageDraw.Draw(im)
d.polygon([(S(8), S(1)), (S(11.5), S(9)), (S(4.5), S(9))], fill=W); d.ellipse([S(4.5), S(6), S(11.5), S(14)], fill=W)
d.ellipse([S(6), S(9), S(7.6), S(10.6)], fill=(200, 200, 200, 255)); save(im, 'drop')

# GUI halo: 32x32 soft radial glow with a faint ring
Nh = 32; im = Image.new('RGBA', (Nh, Nh))
for y in range(Nh):
    for x in range(Nh):
        r = math.hypot(x - 15.5, y - 15.5) / 15.5
        a = max(0.0, 1 - r) ** 1.6 * 0.85 + max(0.0, 1 - abs(r - 0.78) / 0.08) * 0.25
        im.putpixel((x, y), (255, 255, 255, int(255 * min(1, a))))
im.save(os.path.join(G, 'halo.png'))
print('sprites written')
