"""Draws the Futtoboru window/taskbar icon (original art): a laced leather football on a dark green roundel.
Usage: python tools/art/make_icon.py   -> futtoboru-desktop/src/main/resources/icon/icon-<n>.png + icon.ico"""
import math, os
from PIL import Image, ImageDraw
S = 1024
im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
d = ImageDraw.Draw(im)
c = S / 2
d.ellipse([20, 20, S - 20, S - 20], fill=(24, 74, 44))
d.ellipse([20, 20, S - 20, S - 20], outline=(214, 176, 92), width=34)
d.ellipse([84, 84, S - 84, S - 84], outline=(12, 44, 26), width=10)
R = 300
bc = (c, c + 6)
d.ellipse([bc[0] - R, bc[1] - R, bc[0] + R, bc[1] + R], fill=(150, 88, 44))
# panels: curved seams (meridians) like an old 12/18-panel ball
seam = (70, 38, 18)
for k in range(-2, 3):
    w = k * 0.55 * R
    pts = []
    for i in range(41):
        t = -math.pi / 2 + math.pi * i / 40
        y = bc[1] + R * math.sin(t)
        x = bc[0] + w * math.cos(t)
        pts.append((x, y))
    if k != 0:
        d.line(pts, fill=seam, width=14)
# lacing: central seam with cross stitches
d.line([(bc[0], bc[1] - 190), (bc[0], bc[1] + 190)], fill=(235, 224, 196), width=16)
for i in range(7):
    y = bc[1] - 150 + i * 50
    d.line([(bc[0] - 46, y - 14), (bc[0] + 46, y + 14)], fill=(235, 224, 196), width=14)
    d.line([(bc[0] - 46, y + 14), (bc[0] + 46, y - 14)], fill=(235, 224, 196), width=14)
d.ellipse([bc[0] - R, bc[1] - R, bc[0] + R, bc[1] + R], outline=(52, 28, 14), width=22)
# highlight
d.arc([bc[0] - R + 40, bc[1] - R + 40, bc[0] + R - 40, bc[1] + R - 40], 200, 250, fill=(200, 140, 84), width=16)
out = os.path.join("futtoboru-desktop", "src", "main", "resources", "icon")
sizes = [16, 32, 48, 64, 128, 256]
for n in sizes:
    im.resize((n, n), Image.LANCZOS).save(os.path.join(out, "icon-%d.png" % n))
im.resize((256, 256), Image.LANCZOS).save(os.path.join(out, "icon.ico"), sizes=[(n, n) for n in sizes])
