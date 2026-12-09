"""Tests for the match sprite baker. Run: python -m pytest tools/art"""
import json
import math
import sys
from pathlib import Path

import pytest

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import match_art as m  # noqa: E402
import match_doll as doll  # noqa: E402
import match_grids as grids  # noqa: E402

SEASON_JSON = m.REPO / "futtoboru-core" / "src" / "main" / "resources" / "gamedata" / "core" / "seasons" / "1888-89" / "season.json"
CLUBS_JSON = m.REPO / "futtoboru-core" / "src" / "main" / "resources" / "gamedata" / "core" / "clubs.json"


@pytest.fixture(scope="module")
def baked():
    return m.outputs()


@pytest.fixture(scope="module")
def index(baked):
    return json.loads(baked["index.json"])


def test_own_sine_matches_libm_closely():
    for i in range(-400, 400):
        x = i * 0.0371
        assert abs(doll.sin(x) - math.sin(x)) < 1e-10
        assert abs(doll.cos(x) - math.cos(x)) < 1e-10


def test_same_input_gives_identical_pixels():
    look = {"role": "player"}
    for st, f, d in (("run", 3, 1), ("kick", 2, 6), ("catch", 0, 2)):
        a, b = doll.render(st, f, d, 10, look), doll.render(st, f, d, 10, dict(look))
        assert a.px == b.px
    lay = m.doll_layout(1)
    raw = m.load_kits()["1888-89"]["derby-county"]
    one = m.png_bytes(lay.w, lay.h, m.kit_sheet(lay, m.kit_look("derby-county", raw), 1))
    two = m.png_bytes(lay.w, lay.h, m.kit_sheet(lay, m.kit_look("derby-county", json.loads(json.dumps(raw))), 1))
    assert one == two
    assert grids.official_frame("umpire-a", "flag", 1, "E", 2).px == grids.official_frame("umpire-a", "flag", 1, "E", 2).px


def test_committed_files_match_a_fresh_bake(baked):
    for rel, data in baked.items():
        target = m.OUT_DIR / rel
        assert target.exists(), f"run: python tools/art/match/match_art.py ({rel} missing)"
        assert m.same(target, data), f"re-bake: python tools/art/match/match_art.py ({rel} differs)"
    produced = {(m.OUT_DIR / r).resolve() for r in baked}
    stale = [p for p in m.OUT_DIR.rglob("*") if p.is_file() and p.resolve() not in produced]
    assert not stale, f"files not produced by the baker: {stale}"


def test_index_regions_fit_their_sheets(index, baked):
    layouts = index["layouts"]
    for sh in index["sheets"]:
        w, h, px = m.png_pixels(baked[sh["file"]])
        lay = layouts[sh["layout"]]
        assert [w, h] == lay["size"], sh["file"]
        for name, (x, y, rw, rh, pvx, pvy) in lay["regions"].items():
            assert 0 <= x and 0 <= y and x + rw <= w and y + rh <= h, (sh["file"], name)
            if sh["kind"] != "look":  # look overlays are trimmed to the head: the feet pivot lies below the region
                assert 0 <= pvx <= rw and 0 <= pvy <= rh, (sh["file"], name)


def test_animations_have_all_frames_and_directions(index):
    for lname, lay in index["layouts"].items():
        regs = lay["regions"]
        for anim, a in lay["animations"].items():
            for f in range(a["frames"]):
                if "dirs" in a:
                    for d in index["directions"]:
                        assert f"{anim}/{d}/{f}" in regs, (lname, anim, d, f)
                else:
                    assert f"{anim}/{f}" in regs, (lname, anim, f)


def test_kit_frames_are_not_empty_and_share_one_layout(index, baked):
    kits = [s for s in index["sheets"] if s["kind"] == "kit"]
    for sh in kits:
        w, h, px = m.png_pixels(baked[sh["file"]])
        x, y, rw, rh, *_ = index["layouts"][sh["layout"]]["regions"]["player/run/E/0"]
        alpha = [px[((y + j) * w + x + i) * 4 + 3] for j in range(rh) for i in range(rw)]
        assert sum(1 for a in alpha if a) > 20, sh["file"]
    assert {s["layout"] for s in kits} == {"doll_1x", "doll_2x"}


def test_every_league_club_has_a_kit_sheet_at_both_scales(index):
    season = json.loads(SEASON_JSON.read_text(encoding="utf-8"))
    league = next(e for e in season["editions"] if e["competition"] == "football-league")["participants"]
    have = {(s["club"], s["scale"]) for s in index["sheets"] if s["kind"] == "kit" and s["season"] == "1888-89"}
    for club in league:
        for scale in m.SCALES:
            assert (club, scale) in have, club


def test_kit_descriptors_are_valid():
    clubs = {c["id"] for f in CLUBS_JSON.parent.parent.glob("*/clubs.json")
             for c in json.loads(f.read_text(encoding="utf-8"))}
    for season, kits in m.load_kits().items():
        for club, k in kits.items():
            assert club in clubs, club
            assert k["pattern"] in ("plain", "halves", "quarters", "hoops", "stripes", "sash", "spots", "band"), club
            assert k["colours"] and all(len(c) == 7 and c[0] == "#" for c in k["colours"]), club
            assert isinstance(k["uncertain"], bool) and isinstance(k["guessed"], list) and k["notes"], club
            if k["pattern"] in ("halves", "quarters", "stripes", "sash", "spots", "band"):
                assert len(k["colours"]) >= 2, club


def test_sizes_follow_s1_scale():
    """A standing player is ~9-10 px tall at 5 px/m (plus a 1-px outline), twice that at 2x."""
    for scale, lo, hi in ((1, 9, 13), (2, 18, 23)):
        g = doll.render("idle", 0, 0, m.PPM * scale, {"role": "player"})
        x0, y0, x1, y1 = g.bbox()
        assert lo <= y1 - y0 + 1 <= hi, (scale, y1 - y0 + 1)


def test_keeper_dive_is_baked_in_every_direction(index):
    names = [n for lay in index["layouts"].values() for n in lay["animations"]]
    assert "keeper/dive" in names and "player/dive" not in names
    for lay in index["layouts"].values():
        a = lay["animations"].get("keeper/dive")
        if a:
            assert a["frames"] == 3 and a["dirs"] == 8 and not a["loop"]


def test_dive_flies_low_and_wide():
    look = {"role": "player"}
    x0, y0, x1, y1 = doll.render("dive", 1, 2, 10, look).bbox()
    s = doll.render("idle", 0, 2, 10, look).bbox()
    assert (x1 - x0) > (s[2] - s[0])  # stretched along the heading
    assert (y1 - y0) < (s[3] - s[1])  # lower than standing


# ---------------------------------------------------------------- SPR-01: per-man look overlays
def test_look_sheets_exist_and_share_the_dolls_animations(index):
    for scale in m.SCALES:
        doll_anims = index["layouts"][f"doll_{scale}x"]["animations"]
        for part in m.LOOK_PARTS:
            sheet = next(s for s in index["sheets"] if s["id"] == f"look_{part}_{scale}x")
            assert sheet["kind"] == "look" and sheet["part"] == part and sheet["scale"] == scale
            assert index["layouts"][sheet["layout"]]["animations"] == doll_anims


def test_look_overlays_line_up_with_the_body_in_every_anim_and_direction():
    """A head-part pixel sits at the same offset from the feet pivot in the overlay as in the doll."""
    for scale in m.SCALES:
        geo = m.geos(scale)
        for part in m.LOOK_PARTS:
            lay = m.look_layout(part, scale)
            checked = 0
            for actor, states in (("player", m.PLAYER_STATES), ("keeper", m.KEEPER_STATES)):
                for st in states:
                    for f in range(doll.FRAMES[st]):
                        for d in range(8):
                            name = f"{actor}/{st}/{doll.DIRS[d]}/{f}"
                            g = geo[(st, f, d)]
                            fr, dx, dy = lay.place[name]
                            rx, ry, rw, rh, pvx, pvy = lay.regions[name]
                            want = {(i % g.w - g.ox, i // g.w - g.oy) for i, p in enumerate(g.px)
                                    if p is not None and m.look_part(p[0], part) is not None}
                            got = {(i % fr.w + dx - rx - pvx, i // fr.w + dy - ry - pvy)
                                   for i, p in enumerate(fr.px) if p is not None}
                            assert got == want, (scale, part, name)
                            assert all(0 <= x + pvx < rw and 0 <= y + pvy < rh for x, y in got), name
                            checked += 1
            assert checked > 500


def test_every_part_has_pixels_for_a_standing_man_and_the_kit_head_is_bare():
    for scale in m.SCALES:
        g = doll.render("idle", 0, 0, m.PPM * scale, {"role": "player"})
        for part in m.LOOK_PARTS:
            if scale == 1 and part in ("tache", "beard"):
                continue  # the 1x head is two pixels wide: facial hair shows at 2x (the default view) only
            assert any(p is not None and m.look_part(p[0], part) is not None for p in g.px), (scale, part)
    kit = m.kit_look("derby-county", m.load_kits()["1888-89"]["derby-county"])
    skin = m.player_colour(("head", "", "skin"), 1, kit, False, 10)
    for base in ("tache", "beard"):
        assert m.player_colour(("head", "", base), 1, kit, False, 10) == skin
    assert m.player_colour(("head", "cap", "hair"), 1, kit, True, 10) == m.player_colour(
        ("head", "", "hair"), 1, kit, False, 10)  # no cap in the kit sheet, not even the keeper's


def test_clubs_with_caps_say_so_in_the_index(index):
    kits = m.load_kits()
    for s in index["sheets"]:
        if s["kind"] == "kit":
            raw = kits[s["season"]][s["club"]]
            assert s.get("caps", False) == bool(raw.get("caps")), s["id"]
            if raw.get("caps"):
                assert len(s["cap"]) == 7 and s["cap"][0] == "#"
