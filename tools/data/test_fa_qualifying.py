"""FA-QUAL65: the generated 1965-66 FA Cup qualifying field. Run: python -m pytest tools/data/test_fa_qualifying.py"""
import copy
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import fa_qualifying as fq  # noqa: E402

ROOT = HERE.parent.parent
PACK = ROOT / "futtoboru-core" / "src" / "main" / "resources" / "gamedata" / "season-1965-66"


def _data_names():
    names = {r.get("name") for r in json.loads((ROOT / "docs/data/staging/clubs.json").read_text(encoding="utf-8"))}
    for p in (ROOT / "futtoboru-core/src/main/resources/gamedata").iterdir():
        f = p / "clubs.json"
        if f.exists():
            names |= {r.get("name") for r in json.loads(f.read_text(encoding="utf-8")) if not r["id"].startswith("nl65-")}
    return names


def test_128_clubs_no_real_name_stable_ids():
    clubs = fq.generated_clubs(_data_names())
    assert len(clubs) == 128 and len({c["id"] for c in clubs}) == 128 and len({c["name"] for c in clubs}) == 128
    low = {n.lower() for n in _data_names() if n}
    assert not [c["name"] for c in clubs if c["name"].lower() in low]
    assert clubs == fq.generated_clubs(_data_names()), "the same clubs on every build (FIX-BUILD-CHURN)"
    assert all(c["id"].startswith("nl65-") and "placeholder" in c["notes"] for c in clubs)


def test_a_taken_name_moves_to_the_next_suffix_and_keeps_its_id():
    first = fq.generated_clubs(set())[0]
    again = fq.generated_clubs({first["name"]})[0]
    assert again["id"] == first["id"] and again["name"] != first["name"]


def test_apply_fills_every_round_with_32_ties():
    rec = {"editions": [{"id": fq.EDITION, "participants": ["everton", "chester"] + [f"nl-{i}" for i in range(32)],
                         "format": {"qualifyingRounds": 4, "properClubs": 64, "exempt": {}}}]}
    clubs = fq.apply(rec, {"everton", "chester"}, set())
    fmt = rec["editions"][0]["format"]
    assert len(clubs) == 128 and fmt["qualifyingDays"] == ["1965-09-04", "1965-09-18", "1965-10-02", "1965-10-16"]
    rounds = {e["round"]: e["clubs"] for e in fmt["qualifyingEntry"]}
    assert {k: len(v) for k, v in rounds.items()} == {"Q2": 32, "Q3": 32, "Q4": 32}
    assert rounds["Q4"] == [f"nl-{i}" for i in range(32)], "the staged non-League clubs enter at Q4"
    q1 = len(clubs) - 64
    assert q1 == 64  # 64 in Q1 -> 32, +32 at Q2 -> 32, +32 at Q3 -> 32, +32 at Q4 -> the 32 qualifiers
    again = copy.deepcopy(rec)
    fq.apply(again, {"everton", "chester"}, set())
    assert again == rec, "applying twice changes nothing"


def test_the_pack_holds_the_field():
    season = json.loads((PACK / "seasons/1965-66/season.json").read_text(encoding="utf-8"))
    ed = next(e for e in season["editions"] if e["id"] == fq.EDITION)
    assert len(ed["participants"]) == 252
    assert ed["format"]["qualifyingDays"] == fq.QUALIFYING_DAYS
    squads = {s["club"]: s for s in json.loads((PACK / "seasons/1965-66/squads.json").read_text(encoding="utf-8"))}
    gen = [c for c in ed["participants"] if c.startswith("nl65-")]
    assert len(gen) == 127 and "cambridge-united" in ed["participants"] and all(len(squads[c]["players"]) >= 11 and squads[c].get("ground") for c in gen)
