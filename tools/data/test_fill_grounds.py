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


def _cap_for(rec: dict, year: int):
    """GroundHistory.capacityFor in Python: the latest step on or before the year, else the record's capacity."""
    cap = rec.get("capacity")
    for h in sorted(rec.get("capacityHistory") or [], key=lambda h: h["from"]):
        if h["from"] <= year:
            cap = h["capacity"]
    return cap


def test_capacity_steps_reach_old_and_new_records(tmp_path):
    """FIX-CAP65: a reused ground gets a 1965 step (earlier seasons unchanged); a ground already holding the figure gets
    none; a sourced 1965 step is kept; a second run changes nothing."""
    st, core = tmp_path / "staging", tmp_path / "gd"
    st.mkdir()
    (core / "core").mkdir(parents=True)
    (core / "season-1905-06").mkdir()
    (core / "core" / "grounds.json").write_text(json.dumps([{"id": "old-park", "name": "Old", "capacity": 10000}]), encoding="utf-8")
    (core / "season-1905-06" / "grounds.json").write_text(json.dumps([
        {"id": "kept", "name": "Kept", "capacityHistory": [{"from": 1965, "capacity": 55555, "confidence": "high", "sources": ["https://x"]}]},
        {"id": "new-1965", "name": "New", "capacity": 8000}]), encoding="utf-8")
    (st / "grounds.json").write_text(json.dumps([{"id": "old-park", "name": "Old", "capacity": 10000}]), encoding="utf-8")
    rows = [{"club": "a", "ground": "old-park", "band": 1, "capacity": 39000, "capacitySource": {"kind": "generated"}},
            {"club": "b", "ground": "kept", "band": 1, "capacity": 40000, "capacitySource": {"kind": "generated"}},
            {"club": "c", "ground": "new-1965", "band": 4, "capacity": 8000, "capacitySource": {"kind": "generated"}}]
    done = fg.apply_capacities_1965(rows, st, core, write=True)
    assert sorted(g for _f, g, _c in done) == ["old-park", "old-park"]
    for p in (core / "core" / "grounds.json", st / "grounds.json"):
        old = json.loads(p.read_text(encoding="utf-8"))[0]
        assert _cap_for(old, 1888) == 10000 and _cap_for(old, 1965) == 39000
        assert old["capacityHistory"][0]["confidence"] == "placeholder"
    kept, new = json.loads((core / "season-1905-06" / "grounds.json").read_text(encoding="utf-8"))
    assert _cap_for(kept, 1965) == 55555 and "capacityHistory" not in new
    assert fg.apply_capacities_1965(rows, st, core, write=True) == []


def test_live_1965_capacities_match_setup():
    """FIX-CAP65: every 1965-66 club's ground reads its START65-05 capacity in 1965, never the flat builder default."""
    recs = {}
    for p in [pack_gate.CORE_ROOT / "core" / "grounds.json", *sorted(pack_gate.CORE_ROOT.glob("season-*/grounds.json"))]:
        for g in json.loads(p.read_text(encoding="utf-8")):
            recs[g["id"]] = g
    rows = json.loads((pack_gate.STAGING / "proposed" / fg.SETUP65).read_text(encoding="utf-8"))
    bad = [(r["club"], r["ground"], _cap_for(recs[r["ground"]], 1965), r["capacity"]) for r in rows
           if _cap_for(recs[r["ground"]], 1965) != r["capacity"]]
    assert not bad, bad


def test_merge_capacity_history_keeps_every_copys_steps():
    """FIX-POOLS65: a ground record a pack writes keeps the dated capacity steps of its staging twin and last build;
    on the same year its own step wins unless it is a placeholder and the other copy's is not."""
    import build_start_pack as bsp

    def step(y, c, conf="placeholder"):
        return {"from": y, "capacity": c, "confidence": conf}

    stale = {"id": "roker-park", "capacity": 50000}
    staged = {"id": "roker-park", "capacityHistory": [step(1965, 40310, "estimate")]}
    last = {"id": "roker-park", "capacityHistory": [step(1913, 50000), step(1965, 34000)]}
    out = bsp.merge_capacity_history(stale, staged, last)
    assert [(h["from"], h["capacity"]) for h in out["capacityHistory"]] == [(1913, 50000), (1965, 40310)]
    own = {"id": "g", "capacityHistory": [step(1965, 1000, "high")]}
    assert bsp.merge_capacity_history(own, {"capacityHistory": [step(1965, 2000, "estimate")]})["capacityHistory"] \
        == [step(1965, 1000, "high")]
    assert "capacityHistory" not in bsp.merge_capacity_history({"id": "g", "capacity": 10}, None, {"id": "g"})


def test_pack_grounds_hold_every_staged_capacity_step():
    """FIX-POOLS65 guard: a pack's ground record holds every capacityHistory year its staging twin holds (a merge that
    keeps a stale side of a pack's grounds.json drops them; repair: fill_grounds.py --season 1965-66 --capacities
    --write, or rebuild the pack: build_start_pack merges the steps back)."""
    staged = {g["id"]: g for g in json.loads((pack_gate.STAGING / "grounds.json").read_text(encoding="utf-8"))}
    lost = []
    for p in [pack_gate.CORE_ROOT / "core" / "grounds.json", *sorted(pack_gate.CORE_ROOT.glob("season-*/grounds.json"))]:
        for g in json.loads(p.read_text(encoding="utf-8")):
            want = {h["from"] for h in (staged.get(g["id"]) or {}).get("capacityHistory") or []}
            have = {h["from"] for h in g.get("capacityHistory") or []}
            if want - have:
                lost.append((p.parent.name, g["id"], sorted(want - have)))
    assert not lost, lost


def test_promote_season_copy_keeps_1965_capacity_steps(tmp_path):
    """FIX-CAP65b: a promote copy built from a stale root (no 1965 step) gets the setup's step back; staging stays untouched."""
    import promote_season
    st, out = tmp_path / "staging", tmp_path / "out"
    (st / "proposed").mkdir(parents=True)
    (out / "core").mkdir(parents=True)
    (out / "season-1898-99").mkdir()
    (out / "season-1898-99" / "grounds.json").write_text(json.dumps([{"id": "roker-park", "name": "R", "capacity": 50000}]), encoding="utf-8")
    (out / "core" / "grounds.json").write_text("[]", encoding="utf-8")
    (st / "proposed" / fg.SETUP65).write_text(json.dumps([
        {"club": "sunderland", "ground": "roker-park", "band": 1, "capacity": 40310, "capacitySource": {"kind": "generated"}}]), encoding="utf-8")
    assert promote_season.keep_capacity_steps65(out, st) == 1
    g = json.loads((out / "season-1898-99" / "grounds.json").read_text(encoding="utf-8"))[0]
    assert _cap_for(g, 1965) == 40310 and _cap_for(g, 1900) == 50000
    assert promote_season.keep_capacity_steps65(out, st) == 0  # idempotent
    assert not (st / "grounds.json").exists()
