#!/usr/bin/env python3
"""Combines a few v2.0.3 previews side by side -> preview-2.0.3-sheet.png (max 1800 px wide)."""
import os, sys
from PIL import Image, ImageDraw, ImageFont
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
P = os.path.join(ROOT, 'previews-v2.0.3')
shots = [
    ('02_incall_classic_glass_panel.png', 'Classic glass panel'),
    ('01_incall_ios26_default.png', 'In-call iOS 26'),
    ('05_keypad_ios26_liquid_glass.png', 'iOS 26 glass keypad'),
    ('06_recents_bg_mint.png', 'Recents · mint'),
    ('06e_recents_bg_liquid_glass.png', 'Recents · liquid glass'),
]
W = 340; GAP = 16; TOP = 44
imgs = []
for f, label in shots:
    im = Image.open(os.path.join(P, f)).convert('RGB')
    h = round(im.height * W / im.width)
    imgs.append((im.resize((W, h), Image.LANCZOS), label))
H = max(i.height for i, _ in imgs)
sheet = Image.new('RGB', (GAP + len(imgs) * (W + GAP), TOP + H + GAP), (236, 239, 245))
d = ImageDraw.Draw(sheet)
try:
    font = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 20)
except OSError:
    font = ImageFont.load_default()
x = GAP
for im, label in imgs:
    sheet.paste(im, (x, TOP))
    tw = d.textlength(label, font=font)
    d.text((x + (W - tw) / 2, 12), label, fill=(30, 34, 48), font=font)
    x += W + GAP
out = os.path.join(ROOT, 'preview-2.0.3-sheet.png')
sheet.save(out, optimize=True)
print(out, sheet.size)
