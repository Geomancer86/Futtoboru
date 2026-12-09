"""ARG-PLAY-6 (D71): the Argentine start packs (1891, 1893) carry a manifest, pass the D61 gates to L2, and every club has 16+ men."""
import json
from pathlib import Path

import pytest

import pack_gate

ROOT = pack_gate.CORE_ROOT
LEVELS = {"none": 0, "L1": 1, "L2": 2, "L3": 3}


@pytest.mark.parametrize("season", ["1891", "1893"])
def test_pack_reaches_l2(season):
    res = pack_gate.evaluate(season)
    assert LEVELS[res["level"]] >= 2, [c["key"] for c in res["conditions"] if c["pass"]["L2"] is False]


@pytest.mark.parametrize("season", ["1891", "1893"])
def test_manifest_and_squads(season):
    pack = ROOT / f"season-{season}"
    m = json.loads((pack / "pack.json").read_text(encoding="utf-8"))
    assert m["level"] == "L2" and m["squadTarget"] == 16 and m["sources"] and m["notes"]
    for f in m["files"]:
        assert (pack / f).exists(), f
    squads = json.loads((pack / "seasons" / season / "squads.json").read_text(encoding="utf-8"))
    assert squads and all(len(s["players"]) >= 16 for s in squads)
    people = {p["id"]: p for p in json.loads((pack / "people.json").read_text(encoding="utf-8"))}
    men = [people[x] for s in squads for x in s["players"] if x in people]
    assert any(p.get("generated") for p in men)  # fillers are labelled, never passed off as sourced


def test_the_pre_league_1890_pack_reaches_l2_as_a_leagueless_season():
    """ARG-PLAY-8b: no league edition, so the gate judges its clubs, grounds, squads, economy and era rules."""
    sj = json.loads((pack_gate.STAGING / "seasons" / "1890" / "season.json").read_text(encoding="utf-8"))
    assert pack_gate.pack_ready.is_leagueless(sj)
    res = pack_gate.evaluate("1890")
    assert LEVELS[res["level"]] >= 2, [c["key"] for c in res["conditions"] if c["pass"]["L2"] is False]
    m = json.loads((ROOT / "season-1890" / "pack.json").read_text(encoding="utf-8"))
    assert m["level"] == "L2" and m["squadTarget"] == 16
