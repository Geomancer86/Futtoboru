"""Contact sheets and GIFs of the new match poses and per-man looks (VIEW-TOUR; output is private, not committed).

    python tools/art/match/tour_sheets.py <outDir>

Needs Pillow. Reads futtoboru-core/src/main/resources/art/match (index.json + sheets). Writes looks.png and, per
feature, pose_<name>.png (frames x directions S, E) and pose_<name>.gif (S and E side by side, looping).
"""
import json
import random
import sys
from pathlib import Path

from PIL import Image

ART = Path(__file__).resolve().parents[3] / "futtoboru-core/src/main/resources/art/match"
Z = 4
KIT = "preston-north-end"
GRASS = (92, 120, 66, 255)
# feature key -> [(sheet kind, "<who>/<anim>")]
POSES = {
    "walk-dribble": [("kit", "player/walk"), ("kit", "player/dribble")],
    "tackle-trap": [("kit", "player/tackle"), ("kit", "player/trap")],
    "appeal-dejected": [("kit", "player/appeal"), ("kit", "player/dejected")],
    "keeper-bounce-appeal-trap": [("kit", "keeper/bounce"), ("kit", "keeper/appeal"), ("kit", "keeper/trap")],
    "trainer-attend": [("people", "trainer/attend"), ("kit", "player/injured"), ("people", "trainer/walk")],
    "umpire-referee": [("officials", "umpire-a/flag"), ("officials", "umpire-b/flag"), ("officials", "referee/signal")],
    "fulltime-handshake": [("kit", "player/arms"), ("kit", "player/handshake"), ("kit", "player/celebrate")],
    "keeper-punt-dropkick": [("kit", "keeper/punt"), ("kit", "keeper/dropkick"), ("kit", "keeper/kick")],
    "throwin-goalkick": [("kit", "player/throwin"), ("kit", "player/kick"), ("kit", "player/pass")],
    "shoulder-charge": [("kit", "player/brace"), ("kit", "player/stagger"), ("kit", "keeper/stagger")],
    # ANIM-09 (round 2): the tired idle next to the plain idle and the dejected pose; the keeper's dive landing and get-up
    "tired-idle": [("kit", "player/idle"), ("kit", "player/tired"), ("kit", "player/dejected")],
    "heading-dive-land": [("kit", "player/jump"), ("kit", "player/land"), ("kit", "keeper/dive_land")],
}
HAIR = [(40, 30, 22), (90, 60, 30), (150, 110, 60), (200, 170, 100), (30, 30, 30), (170, 80, 40), (190, 190, 190)]


class Art:
    def __init__(self):
        self.idx = json.loads((ART / "index.json").read_text(encoding="utf-8"))
        self.sheets = {s["id"]: s for s in self.idx["sheets"]}
        self.imgs = {}

    def img(self, sid):
        if sid not in self.imgs:
            self.imgs[sid] = Image.open(ART / self.sheets[sid]["file"]).convert("RGBA")
        return self.imgs[sid]

    def sheet(self, kind, scale=2):
        if kind == "kit":
            return self.sheets["kits/1888-89/%s_%dx" % (KIT, scale)]
        return self.sheets["%s_%dx" % (kind, scale)]

    def region(self, sheet, name):
        return self.idx["layouts"][sheet["layout"]]["regions"].get(name)

    def paste(self, canvas, sheet, name, px, py, tint=None):
        """Pastes region `name` with its pivot at (px, py); False when the sheet has no such region."""
        r = self.region(sheet, name)
        if r is None:
            return False
        tile = self.img(sheet["id"]).crop((r[0], r[1], r[0] + r[2], r[1] + r[3]))
        if tint:
            pix = tile.load()
            for y in range(tile.height):
                for x in range(tile.width):
                    c = pix[x, y]
                    if c[3]:
                        g = c[0] / 255.0
                        pix[x, y] = (int(tint[0] * g), int(tint[1] * g), int(tint[2] * g), c[3])
        canvas.alpha_composite(tile, (px - r[4], py - r[5]))
        return True

    def frames(self, sheet, anim):
        return self.idx["layouts"][sheet["layout"]]["animations"][anim]["frames"]


def man(art, canvas, anim, d, f, px, py, look, scale=2):
    """One man: kit sheet plus the SPR-01 head layers (hair colour index, 0/1/2 clean/moustache/beard, cap colour)."""
    name = "%s/%s/%d" % (anim, d, f)
    art.paste(canvas, art.sheet("kit", scale), name, px, py)
    hair, face, cap = look
    art.paste(canvas, art.sheet("look_hair", scale), name, px, py, HAIR[hair])
    if face == 1:
        art.paste(canvas, art.sheet("look_tache", scale), name, px, py, HAIR[hair])
    elif face == 2:
        art.paste(canvas, art.sheet("look_beard", scale), name, px, py, HAIR[hair])
    if cap:
        art.paste(canvas, art.sheet("look_cap", scale), name, px, py, cap)


def looks_sheet(art, out):
    rnd = random.Random(1888)
    caps = [None, None, (168, 44, 40), (40, 60, 120)]
    w, h = 12 * 44, 3 * 70
    img = Image.new("RGBA", (w, h), GRASS)
    for row, d in enumerate(["S", "E", "SE"]):
        for k in range(12):
            look = (rnd.randrange(7), rnd.choice([0, 0, 1, 1, 2]), rnd.choice(caps))
            man(art, img, "player/idle", d, 0, 22 + k * 44, 54 + row * 70, look)
    p = out / "looks.png"
    img.resize((w * 4, h * 4), Image.NEAREST).save(p)
    return [p]


def draw(art, canvas, kind, anim, d, f, x, y):
    if kind == "kit":
        man(art, canvas, anim, d, f, x, y, (1, 1, None))
    else:
        art.paste(canvas, art.sheet(kind), "%s/%s/%d" % (anim, d, f), x, y)


def pose_sheet(art, out, key, rows):
    shown = ["S", "E"]
    cw, ch = 40, 56
    maxf = max(art.frames(art.sheet(k), a) for k, a in rows)
    img = Image.new("RGBA", (len(shown) * maxf * cw, len(rows) * ch), GRASS)
    for j, (kind, a) in enumerate(rows):
        for i, d in enumerate(shown):
            for f in range(art.frames(art.sheet(kind), a)):
                draw(art, img, kind, a, d, f, (i * maxf + f) * cw + cw // 2, j * ch + ch - 8)
    p = out / ("pose_%s.png" % key)
    img.resize((img.width * 4, img.height * 4), Image.NEAREST).save(p)
    frames = []
    for t in range(maxf * 2):
        g = Image.new("RGBA", (len(rows) * 2 * cw, ch), GRASS)
        for j, (kind, a) in enumerate(rows):
            n = art.frames(art.sheet(kind), a)
            for i, d in enumerate(["S", "E"]):
                draw(art, g, kind, a, d, t % n, (j * 2 + i) * cw + cw // 2, ch - 8)
        frames.append(g.resize((g.width * Z, g.height * Z), Image.NEAREST).convert("P"))
    gp = out / ("pose_%s.gif" % key)
    frames[0].save(gp, save_all=True, append_images=frames[1:], duration=160, loop=0, disposal=2)
    return [p, gp]


def run(out):
    out = Path(out)
    out.mkdir(parents=True, exist_ok=True)
    art = Art()
    files = looks_sheet(art, out)
    for key, rows in POSES.items():
        files += pose_sheet(art, out, key, rows)
    return files


if __name__ == "__main__":
    for f in run(sys.argv[1]):
        print(f)
