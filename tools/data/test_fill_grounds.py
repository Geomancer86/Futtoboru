"""Tests for fill_grounds.py --season 1965-66 (START65-05). Run: python -m pytest tools/data/test_fill_grounds.py"""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import fill_grounds as fg  # noqa: E402
import pack_gate  # noqa: E402


def _live():
    return fg.fill_1965()


def test_all_129_clubs_have_ground_capacity_lights():
    rows = _live()
    strength = json.loads((pack_gate.STAGING / "proposed" / "club_strength_1965-66.json").read_text(encoding="utf-8"))["clubs"]
    assert len(rows) == 129 and [r["club"] for r in rows] == [c["club"] for c in strength]
    known = {g["id"] for g in json.loads((pack_gate.STAGING / "grounds.json").read_text(encoding="utf-8"))}
    for r in rows:
        assert r["ground"] and r["capacity"] > 0 and isinstance(r["floodlights"], bool)
        assert r["ground"] in known or r["groundSource"]["kind"] == "reused"


def test_band_monotone_and_lights():
    rows = _live()
    mean = {b: sum(r["capacity"] for r in rows if r["band"] == b) / max(1, sum(1 for r in rows if r["band"] == b)) for b in (1, 2, 3, 4)}
    assert mean[1] > mean[2] > mean[3] > mean[4]
    assert all(r["floodlights"] for r in rows if r["band"] <= 2)


def _fake(tmp_path, rp30=None):
    st = tmp_path / "staging"
    (st / "proposed").mkdir(parents=True)
    (st / "seasons" / "1964-65").mkdir(parents=True)
    (st / "proposed" / "club_strength_1965-66.json").write_text(json.dumps({"clubs": [
        {"club": "aaa", "percentile_world": 90.0}, {"club": "bbb", "percentile_world": 10.0}]}), encoding="utf-8")
    (st / "grounds.json").write_text(json.dumps([{"id": "old-park", "name": "Old Park", "capacity": 5000}]), encoding="utf-8")
    (st / "clubs.json").write_text(json.dumps([{"id": "aaa", "name": "Aaa"}, {"id": "bbb", "name": "Bbb"}]), encoding="utf-8")
    (st / "seasons" / "1964-65" / "squads.json").write_text(json.dumps([{"club": "aaa", "ground": "old-park"}]), encoding="utf-8")
    if rp30:
        (st / "proposed" / fg.RP30).write_text(json.dumps(rp30), encoding="utf-8")
    core = tmp_path / "core"
    core.mkdir()
    return st, core


def test_reuse_new_and_rp30_override(tmp_path):
    st, core = _fake(tmp_path, [{"club": "aaa", "capacity": 61000, "floodlightsFrom": "1957", "sources": ["https://example.org/rp30"]},
                                {"club": "bbb", "floodlights": True, "sources": ["https://example.org/rp30"]}])
    a, b = fg.fill_1965(st, core)
    assert a["ground"] == "old-park" and a["groundSource"]["kind"] == "reused"
    assert a["capacity"] == 61000 and a["capacitySource"] == {"kind": "sourced", "sources": ["https://example.org/rp30"]}
    assert a["floodlights"] is True and a["floodlightsSource"]["kind"] == "sourced"
    assert b["ground"] == "bbb-ground-1965" and b["groundSource"]["kind"] == "generated"
    assert b["capacitySource"]["kind"] == "generated" and b["floodlights"] is True and b["floodlightsSource"]["kind"] == "sourced"
    late = _fake(tmp_path / "x", [{"club": "bbb", "floodlightsFrom": 1970}])
    assert fg.fill_1965(*late)[1]["floodlights"] is False


def test_idempotent(tmp_path):
    st, core = _fake(tmp_path)
    first = fg.fill_1965(st, core, write=True)
    snap = {p.name: p.read_text(encoding="utf-8") for p in (st / "grounds.json", st / "proposed" / fg.SETUP65)}
    second = fg.fill_1965(st, core, write=True)
    assert [r["club"] for r in first] == [r["club"] for r in second]
    assert [r["ground"] for r in first] == [r["ground"] for r in second]
    assert [r["capacity"] for r in first] == [r["capacity"] for r in second]
    assert snap == {p.name: p.read_text(encoding="utf-8") for p in (st / "grounds.json", st / "proposed" / fg.SETUP65)}
