"""TAC-01: tests for the tactics catalogue spec (tactics/options.json). Run: python -m pytest tools/data"""
import json
import shutil
import sys
from pathlib import Path

import pytest

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import packcopy  # noqa: E402
import validate  # noqa: E402

ROOT = validate.DEFAULT_ROOT
FILE = Path("core") / "tactics" / "options.json"


@pytest.fixture
def pack(tmp_path):
    dst = tmp_path / "gamedata"
    packcopy.copy_core(ROOT, dst)  # START-89: core only (shipped start-season packs point at core)
    shutil.copytree(ROOT.parent / "mods" / "language", tmp_path / "mods" / "language")
    return dst


def edit(pack, change):
    f = pack / FILE
    data = json.loads(f.read_text(encoding="utf-8"))
    change(data)
    f.write_text(json.dumps(data, indent=2), encoding="utf-8")
    return validate.validate(pack).errors


def step(data, setting, step_id):
    s = next(s for s in data["settings"] if s["id"] == setting)
    return next(p for p in s["steps"] if p["id"] == step_id)


def test_shipped_catalogue_is_valid_and_complete():
    data = json.loads((ROOT / FILE).read_text(encoding="utf-8"))
    assert validate.validate(ROOT).errors == []
    assert len(data["settings"]) >= 12
    for s in data["settings"]:
        for p in s["steps"]:
            assert p["source"]["tag"] in ("H", "M", "L") and p["source"]["ref"]
            assert "instant" in p and "ecs" in p and p["counterKey"].startswith("tac_counter_")


def test_a_default_step_must_be_neutral(pack):
    errors = edit(pack, lambda d: step(d, "backs", "usual")["instant"].update(defence=1.02))
    assert any("default step must be neutral" in e for e in errors)


def test_a_multiplier_beyond_the_cap_is_an_error(pack):
    errors = edit(pack, lambda d: step(d, "backs", "stayHome")["instant"].update(defence=1.5))
    assert any("multiplier within" in e for e in errors)


def test_an_unknown_knob_is_an_error(pack):
    errors = edit(pack, lambda d: step(d, "backs", "playUp")["ecs"]["knobs"].update(warpDrive=1))
    assert any("unknown knob `warpDrive`" in e for e in errors)


def test_a_missing_text_key_is_an_error(pack):
    errors = edit(pack, lambda d: step(d, "backs", "playUp").update(counterKey="tac_no_such_key"))
    assert any("tac_no_such_key" in e and "not in the language bundles" in e for e in errors)


def test_a_missing_source_is_an_error(pack):
    errors = edit(pack, lambda d: step(d, "backs", "playUp").pop("source"))
    assert any("`source` must be" in e for e in errors)


def test_an_instruction_must_map_once(pack):
    errors = edit(pack, lambda d: step(d, "backs", "stayHome").update(instruction="BACKS_UP"))
    assert any("instruction `BACKS_UP` already maps" in e for e in errors)
    errors = edit(pack, lambda d: step(d, "closing", "goToMan").pop("instruction"))
    assert any("instruction `PRESS` maps to no step" in e for e in errors)


def test_a_counter_between_defaults_is_an_error(pack):
    def change(d):
        d["counters"].append({"id": "bad", "side": "passing:combination", "opponent": "backs:usual",
                              "attack": 1.02, "defence": 1.0, "source": {"tag": "L", "ref": "test"}})
    errors = edit(pack, change)
    assert any("two default steps" in e for e in errors)


def test_a_gated_default_is_an_error(pack):
    errors = edit(pack, lambda d: step(d, "rushKeeper", "atCorners").update(untilSeason=1892))
    assert any("default step cannot be era-gated" in e for e in errors)


# ---------------------------------------------------------------------------------------------- TAC-11 identities

IDS = Path("core") / "tactics" / "identities.json"


def edit_ids(pack, change):
    f = pack / IDS
    data = json.loads(f.read_text(encoding="utf-8"))
    change(data)
    f.write_text(json.dumps(data, indent=2), encoding="utf-8")
    return validate.validate(pack).errors


def entry(data, club):
    return next(c for c in data["clubs"] if c["club"] == club and "from" not in c)


def test_shipped_identities_cover_every_core_club_and_preston_is_sourced():
    data = json.loads((ROOT / IDS).read_text(encoding="utf-8"))
    clubs = json.loads((ROOT / "core" / "clubs.json").read_text(encoding="utf-8"))
    assert {c["club"] for c in data["clubs"] if "from" not in c} == {c["id"] for c in clubs}
    preston = entry(data, "preston-north-end")
    assert preston["basis"] == "sourced" and preston["settings"]["passing"] == "combination"
    assert entry(data, "everton")["settings"]["passing"] == "longShort"


def test_an_identity_step_must_exist_in_the_catalogue(pack):
    errors = edit_ids(pack, lambda d: entry(d, "bootle")["settings"].update(passing="tikiTaka"))
    assert any("unknown step `tikiTaka`" in e for e in errors)


def test_a_sourced_identity_needs_a_source(pack):
    errors = edit_ids(pack, lambda d: entry(d, "bootle").pop("source"))
    assert any("`source` must be" in e for e in errors)


def test_a_derived_identity_has_no_steps(pack):
    errors = edit_ids(pack, lambda d: entry(d, "stoke").update(settings={"passing": "dribbling"}))
    assert any("derived identity has no `settings`" in e for e in errors)


def test_an_identity_names_a_real_club(pack):
    errors = edit_ids(pack, lambda d: d["clubs"].append({"club": "real-madrid", "basis": "derived"}))
    assert any("real-madrid" in e for e in errors)


def test_a_club_may_have_one_entry_per_dated_from(pack):
    dated = {"club": "bootle", "from": "1965-07-01", "basis": "derived"}
    assert not [e for e in edit_ids(pack, lambda d: d["clubs"].append(dict(dated))) if "bootle" in e]
    errors = edit_ids(pack, lambda d: d["clubs"].append(dict(dated)))  # the same day twice
    assert any("listed twice from 1965-07-01" in e for e in errors)


def test_an_identity_from_must_be_a_day(pack):
    errors = edit_ids(pack, lambda d: entry(d, "bootle").update({"from": "1965"}))
    assert any("`from` must be a day" in e for e in errors)


def test_shipped_1965_identities_are_era_shapes():
    data = json.loads((ROOT / IDS).read_text(encoding="utf-8"))
    dated = [c for c in data["clubs"] if c.get("from") == "1965-07-01"]
    assert len(dated) >= 15
    assert {c["shape"] for c in dated} <= {"FOUR_TWO_FOUR", "FOUR_THREE_THREE", "W_M"}


# ---- TAC-13: era gates follow the era timeline


def test_a_gate_must_match_its_era_event(pack):
    errors = edit(pack, lambda d: step(d, "rushKeeper", "always").update(untilSeason=1892))
    assert any("differs from era event `ifab-1892-keeper-charge`" in e for e in errors)
    errors = edit(pack, lambda d: step(d, "backs", "offsideTrap").update(eraFrom="no-such-event"))
    assert any("is not an era event" in e for e in errors)


def test_a_gated_step_needs_a_reason_key(pack):
    errors = edit(pack, lambda d: step(d, "backs", "offsideTrap").pop("gateKey"))
    assert any("`gateKey`" in e for e in errors)
    errors = edit(pack, lambda d: step(d, "backs", "stayHome").update(gateKey="tac_why_wm"))
    assert any("`gateKey` on a step with no gate" in e for e in errors)


def test_gate_seasons_must_be_ordered_and_in_range(pack):
    errors = edit(pack, lambda d: step(d, "rushKeeper", "always").update(fromSeason=1900))
    assert any("`fromSeason` is after `untilSeason`" in e for e in errors)
    errors = edit(pack, lambda d: step(d, "backs", "offsideTrap").update(fromSeason=1700, eraFrom=None))
    assert any("data range" in e for e in errors)


def test_a_default_step_cannot_need_the_engine(pack):
    errors = edit(pack, lambda d: step(d, "backs", "usual").update(needsEngine=True))
    assert any("cannot be era-gated" in e for e in errors)


def test_the_later_era_steps_are_gated():
    data = json.loads((ROOT / FILE).read_text(encoding="utf-8"))
    later = {("centreHalf", "thirdBack"): 1925, ("backs", "offsideTrap"): 1907,
             ("setPieces", "freeKickSpecialist"): 1903, ("shape", "wm"): 1926}
    for (setting, sid), season in later.items():
        p = step(data, setting, sid)
        assert p["fromSeason"] == season and p["gateKey"].startswith("tac_why_"), sid
    # ERA-25: the engine plays the third back, the W-M and the free-kick specialist now
    for setting, sid in (("centreHalf", "thirdBack"), ("shape", "wm"), ("setPieces", "freeKickSpecialist")):
        assert not step(data, setting, sid).get("needsEngine", False), sid
    assert step(data, "shape", "wm")["shape"] == "W_M"
    assert step(data, "rushKeeper", "always")["untilSeason"] == 1891


def test_the_1958_70_shapes_are_gated_by_season_and_country():
    """TAC65-03: Shapes v2 steps with placeholder dates; catenaccio comes to Italy first (countryFrom)."""
    data = json.loads((ROOT / FILE).read_text(encoding="utf-8"))
    gates = {"fourTwoFour": ("FOUR_TWO_FOUR", 1958), "fourThreeThree": ("FOUR_THREE_THREE", 1958),
             "fourFourTwo": ("FOUR_FOUR_TWO", 1966), "catenaccio": ("CATENACCIO", 1967), "liberoLine": ("ONE_THREE_THREE_THREE", 1967)}
    for sid, (shape, season) in gates.items():
        p = step(data, "shape", sid)
        assert p["shape"] == shape and p["fromSeason"] == season and p["gateKey"].startswith("tac_why_"), sid
    assert step(data, "shape", "catenaccio")["countryFrom"] == {"italy": 1960}


def test_a_bad_country_from_is_an_error(pack):
    errors = edit(pack, lambda d: step(d, "shape", "catenaccio").update(countryFrom={"atlantis": 1960}))
    assert any("`countryFrom` `atlantis` is not a country id" in e for e in errors)
    errors = edit(pack, lambda d: step(d, "shape", "catenaccio").update(countryFrom={"italy": 1700}))
    assert any("`countryFrom.italy` must be a season start year" in e for e in errors)
    errors = edit(pack, lambda d: step(d, "shape", "twoThreeFive").update(countryFrom={"italy": 1960}))
    assert any("cannot be era-gated" in e for e in errors)
