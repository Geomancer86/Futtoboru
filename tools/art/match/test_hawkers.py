"""VIEW-HAWKERS-ART: the terrace vendors of the match sprite baker. Run: python -m pytest tools/art/match/test_hawkers.py"""
import json
import sys
from pathlib import Path

import pytest

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import match_art as m  # noqa: E402
import match_doll as doll  # noqa: E402

WARES = ("pies", "drinks", "cards", "programmes")
ERAS = ("", "-short")
# the HawkerLife.Ware tints the Java side shows in its fallback (HawkerArtTest pins the same four numbers)
LOOK = dict(m.HAWKERS["hawker-pies"], skin=(1, 1, 1), hair=(2, 2, 2), tache=False)
TINTS = {"pies": 0x9A6A3A, "drinks": 0x5A6A70, "cards": 0xD8D0B8, "programmes": 0xC8B890}


def rgb(v):
    return (v >> 16 & 255, v >> 8 & 255, v & 255)


@pytest.fixture(scope="module")
def sheets():
    out = {}
    for scale in m.SCALES:
        lay = m.hawkers_layout(scale)
        out[scale] = (lay, m.hawkers_sheet(lay))
    return out


def figure_colours(lay, px, name):
    """The set of colours of every frame of one figure."""
    seen = set()
    for n in lay.place:
        if n.startswith(name + "/"):
            x, y, w, h, _, _ = lay.regions[n]
            for j in range(h):
                for i in range(w):
                    c = px[(y + j) * lay.w + x + i]
                    if c:
                        seen.add(tuple(c[:3]))
    return seen


def test_every_ware_and_era_has_a_walk_cycle_in_every_direction(sheets):
    for scale, (lay, _) in sheets.items():
        for w in WARES:
            for e in ERAS:
                anim = lay.animations[f"hawker-{w}{e}/walk"]
                assert anim["frames"] == doll.FRAMES["walk"] and anim["dirs"] == 8 and anim["loop"]
                assert anim["fps"] == m.ANIM["walk"][0], "the same walk cycle as the other walkers"
                for d in doll.DIRS:
                    for f in range(anim["frames"]):
                        assert f"hawker-{w}{e}/walk/{d}/{f}" in lay.regions


def test_frame_size_is_a_man_with_a_tray(sheets):
    for scale, (lo_h, hi_h, hi_w) in ((1, (10, 14, 12)), (2, (20, 26, 20))):
        lay = sheets[scale][0]
        cell = {tuple(r[2:4]) for r in lay.regions.values()}
        assert len(cell) == 1, "one cell size for the layout"
        w, h = next(iter(cell))
        assert lo_h <= h <= hi_h and 6 <= w <= hi_w, (scale, w, h)


def test_ware_colours_per_kind(sheets):
    for scale, (lay, px) in sheets.items():
        for e in ERAS:
            marks = {}
            for w in WARES:
                look = dict(m.HAWKERS[f"hawker-{w}{e}"], skin=(1, 1, 1), hair=(2, 2, 2), tache=False)
                mat = {"pies": "pie", "drinks": "bottle", "cards": "card", "programmes": "prog"}[w]
                marks[w] = m.people_colour((mat,), 1, look)
                assert marks[w] == rgb(TINTS[w]), w
            for w in WARES:
                seen = figure_colours(lay, px, f"hawker-{w}{e}")
                assert set(m.ramp(marks[w])) & seen, (scale, w, e)  # lit, mid or shaded
                for other in WARES:
                    if other != w:
                        assert marks[other] not in seen, (scale, w, other, e)


def test_eras_differ_the_early_man_wears_an_apron_and_a_strap(sheets):
    lay, px = sheets[2]
    apron = m.people_colour(("apron",), 1, LOOK)
    strap = m.people_colour(("strap",), 1, LOOK)
    for w in WARES:
        old = figure_colours(lay, px, f"hawker-{w}")
        new = figure_colours(lay, px, f"hawker-{w}-short")
        assert apron in old and strap in old
        assert apron not in new and strap not in new
        assert m.HAWKER_ERAS["-short"]["jacket"] != m.HAWKER_ERAS[""]["jacket"]
        assert m.HAWKER_ERAS["-short"]["coat"] == "short" and m.HAWKER_ERAS["-short"]["item"] == "box"


def test_the_short_jacket_has_no_skirt():
    """The long coat hangs below the waist; the short jacket stops at it (fewer jacket pixels in the same pose)."""
    bare = dict(apron=False, item=None)
    old = doll.render("walk", 0, 2, 10, dict(m.HAWKERS["hawker-pies"], **bare))
    new = doll.render("walk", 0, 2, 10, dict(m.HAWKERS["hawker-pies-short"], **bare))
    count = lambda g: sum(1 for p in g.px if p is not None and p[0][0] == "jacket")  # noqa: E731
    assert count(new) < count(old)


def test_the_tray_is_at_waist_height_in_front_of_him():
    g = doll.render("walk", 0, 0, 10, m.HAWKERS["hawker-pies"])
    ys = [i // g.w for i, p in enumerate(g.px) if p is not None and p[0][0] == "pie"]
    head = min(i // g.w for i, p in enumerate(g.px) if p is not None)
    foot = max(i // g.w for i, p in enumerate(g.px) if p is not None)
    assert ys, "pies are drawn"
    mid = (min(ys) + max(ys)) / 2
    assert 0.35 < (mid - head) / (foot - head) < 0.7, "between chest and hip"


def test_hawker_sheets_are_deterministic(sheets):
    a = doll.render("walk", 3, 2, 10, m.HAWKERS["hawker-drinks-short"])
    b = doll.render("walk", 3, 2, 10, dict(m.HAWKERS["hawker-drinks-short"]))
    assert a.px == b.px
    lay, px = sheets[1]
    assert m.hawkers_sheet(lay) == px


def test_committed_index_lists_the_hawkers_sheets():
    index = json.loads((m.OUT_DIR / "index.json").read_text(encoding="utf-8"))
    for scale in m.SCALES:
        s = next(s for s in index["sheets"] if s["id"] == f"hawkers_{scale}x")
        assert s["kind"] == "hawkers" and s["scale"] == scale
        anims = index["layouts"][s["layout"]]["animations"]
        assert {f"hawker-{w}{e}/walk" for w in WARES for e in ERAS} == set(anims)
