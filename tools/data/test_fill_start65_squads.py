"""START65-03: every English and Scottish 1965-66 club has >= 20 men; sourced kept, generated marked, banded, v2 positions."""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import fill_squad  # noqa: E402
import fill_start65_squads as f  # noqa: E402
import gen_fill  # noqa: E402
import validate  # noqa: E402

STG = fill_squad.STAGING


def _read(p):
    return json.loads(Path(p).read_text(encoding="utf-8"))


def _state():
    clubs = f.clubs_of(_read(STG / "seasons" / f.SEASON / "season.json"))
    squads = {r["club"]: r for r in _read(STG / "seasons" / f.SEASON / "squads.json")}
    people = {p["id"]: p for p in _read(STG / "people.json")}
    pct = gen_fill.load_strength(f.STRENGTH)
    return clubs, squads, people, pct


def test_129_clubs_have_20_men():
    clubs, squads, _p, _s = _state()
    assert len(clubs) == 129
    assert not {c: len(squads[c]["players"]) for c in clubs if len(squads[c]["players"]) < 20}


def test_sourced_kept_and_generated_marked_with_v2_positions():
    clubs, squads, people, pct = _state()
    sourced = generated = 0
    for c in clubs:
        row = squads[c]
        assert len(set(row["players"])) == len(row["players"])
        for m in row["players"]:
            rec = people[m]
            if not gen_fill.is_generated(rec):
                sourced += 1
                continue
            generated += 1
            assert rec["generated"] is True and rec["confidence"] == "placeholder"
            assert gen_fill.exact_birth(rec)
            assert row["positions"][m]["position"] in f.V2_SLOTS
            assert row["positions"][m]["position"] in validate.POSITIONS
            assert row["ratings"][m]["R"] == gen_fill.rating_for(m, f.SEASON, pct[c])["R"]  # FILL-R
    # batch 13 re-pin: the RP-05/05b/05c fold put real Division 3-4 men where fillers stood (was generated >= 1800)
    # FIX-32B re-pin: SQ6566-DATA put 139 real men (RP-H07/H07b/H08) where 140 fillers stood (1098+1537 -> 1237+1397,
    # 2635 -> 2634 men); DEDUPE65's 6 merges are sourced into sourced (no count change). Was sourced >= 1000, generated >= 1500.
    # ENG65D1-DATA: Baker (Arsenal) and Britt (West Ham) start at their selling clubs, so Forest and Blackburn are each one
    # man short (listed gaps, no filler added): 2634 -> 2632.
    # FIX-ENG65SQ re-pin (RAT-TOP50 found it red on develop): David Roberts (RB3-ENG65-SQGAP, a sourced man) joined Aston Villa's
    # 21 men and no filler left, so Villa has 22: 2632 -> 2633 (cbe4e75c9, the only commit that changed the man count).
    # BRIT-16-APPLY re-pin (9b213287a): 196 real men of BRIT-16 replaced generated fillers (148 new persons, 32 linked), 1450 sourced +
    # 1183 generated now (was generated >= 1350).
    # SQGAP-APPLY (dca61f88b, 268 fillers) + SQGAP-APPLY-B (dcc0a6889, 282 fillers) re-pin: real men of RB3-SQGAP2..6 replaced
    # fillers: 1994 sourced + 639 generated now (was sourced >= 1400, generated >= 1150); the man count stays 2633.
    assert sourced >= 1950 and generated >= 600 and sourced + generated == 2633


def test_no_other_season_men_added():
    """The generator only adds men it made: every generated man belongs to exactly the one club row."""
    clubs, squads, people, _s = _state()
    seen = {}
    for c in clubs:
        for m in squads[c]["players"]:
            if gen_fill.is_generated(people[m]) and "START65-03" in people[m].get("notes", ""):
                assert m not in seen, (m, seen.get(m), c)
                seen[m] = c


def test_banding_monotone_div1_over_div4():
    clubs, squads, _p, _s = _state()
    sdoc = _read(STG / "seasons" / f.SEASON / "season.json")
    div = {e["id"]: e["participants"] for e in sdoc["editions"]}

    def mean_tier(ids):
        t = [squads[c]["ratings"][m]["R"] for c in ids for m in squads[c]["players"]
             if m in squads[c].get("ratings", {}) and squads[c]["ratings"][m]["source"] == gen_fill.BAND_SOURCE]
        return sum(t) / len(t)

    d1, d2, d3, d4 = (mean_tier(div[f"football-league{s}-1965-66"]) for s in ("", "-second", "-third", "-fourth"))
    assert d1 > d2 > d4 and d1 > d3 > d4


def test_idempotent_and_position_spread(tmp_path):
    before = f.fill(write=False)
    assert sum(n for _k, n in before.values()) == 0
    # on a fresh fixture the spread of a full generated squad is a sensible 20: 2 keepers, 4 full-backs, ...
    given = {s: 0.0 for s in f.TEMPLATE}
    for _ in range(20):
        given[f.next_slot(given)] += 1
    assert given == {s: float(w) for s, w in f.TEMPLATE.items()}


def test_every_1965_squad_row_has_the_ground_of_the_setup_file():
    """fill_grounds.py --season 1965-66 --write owns this: row ground = club_setup_START65-05.json."""
    clubs, squads, _p, _s = _state()
    setup = {r["club"]: r for r in _read(STG / "proposed" / "club_setup_START65-05.json")}
    grounds = {g["id"] for g in _read(STG / "grounds.json")} | {g["id"] for g in _read(fill_squad.CORE / "grounds.json")}
    for c in clubs:
        g = squads[c].get("ground")
        assert g and g == setup[c]["ground"] and g in grounds, c


def test_fix_sco65a_band_unrated_rates_sourced_men_by_club_strength_and_keeps_sourced_ratings():
    """FIX-SCO65-A: a sourced man with no rating takes his club's band; a sourced rating is untouched; idempotent."""
    row = {"club": "x", "players": ["a-1940", "b-1941"], "ratings": {"a-1940": {"R": 0.5, "source": "RAT-E1"}}}
    assert f.band_unrated(row, 0.9) == 1
    assert row["ratings"]["a-1940"] == {"R": 0.5, "source": "RAT-E1"}
    b = row["ratings"]["b-1941"]
    assert b["source"] == f.UNRATED_SOURCE and gen_fill.rating_is_generated(b)
    assert b == {**gen_fill.rating_for("b-1941", f.SEASON, 0.9), "source": f.UNRATED_SOURCE}
    weak = {"club": "y", "players": ["b-1941"]}
    f.band_unrated(weak, 0.05)
    assert weak["ratings"]["b-1941"]["R"] <= b["R"]
    assert f.band_unrated({"club": "z", "players": ["c"]}, None) == 0


def test_fix_sco65a_game_pack_has_no_unrated_man_at_a_banded_club():
    pct = gen_fill.load_strength(f.STRENGTH)
    for row in _read(f.GAME_SQUADS):
        if pct.get(row["club"]) is not None:
            missing = [m for m in row["players"] if m not in (row.get("ratings") or {})]
            assert not missing, (row["club"], missing)
