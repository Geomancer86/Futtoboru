"""Tests for apply_scot65_grounds.py (SCOT65-DATA). Run: python -m pytest tools/data/test_apply_scot65_grounds.py"""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import apply_scot65_grounds as ag  # noqa: E402
import gen_fill  # noqa: E402
import pack_gate  # noqa: E402

STG = pack_gate.STAGING


def _grounds():
    return {g["id"]: g for g in json.loads((STG / "grounds.json").read_text(encoding="utf-8"))}


def test_gate_class():
    base = {"verified": "verified", "conflicts": [], "record_attendance": {"value": 9, "date": "1952-03-08"}}
    assert ag.gate_class(base) == "record"
    assert ag.gate_class({**base, "record_attendance": {"value": 9, "date": "1969-09-13"}}) == "notes"
    assert ag.gate_class({**base, "record_attendance": {"value": 9, "date": None}}) == "notes"
    assert ag.gate_class({**base, "record_attendance": {"value": 9, "date": "1954-55"}}) == "notes"
    assert ag.gate_class({**base, "conflicts": [{"value": 10}]}) == "conflict"
    assert ag.gate_class({**base, "record_attendance": None}) == "none"


def test_staged_records_and_hampden_conflict():
    rows = json.loads((STG / "proposed" / ag.SRC_FILE).read_text(encoding="utf-8"))["rows"]
    g = _grounds()
    assert len(rows) == 19
    for r in rows:
        rec = g[ag.ground_id(r["club"])]
        assert rec["name"] == ag.plain_name(r) and rec["opened"] == int(str(r["opened"])[:4])
        assert ("recordGate" in rec) == (ag.gate_class(r) == "record")
    assert g["queens-park-ground-1965"]["name"] == "Hampden Park" and "recordGate" not in g["queens-park-ground-1965"]
    hist = [h for h in json.loads((STG / "proposed" / ag.OUT_HISTORY).read_text(encoding="utf-8"))["rows"]]
    hampden = next(h for h in hist if h["ground"] == "queens-park-ground-1965")
    assert hampden["conflict"] is True and {x["crowd"] for x in hampden["recordGate"]} == {149415, 149547}
    assert gen_fill.record_attendance(hist, "queens-park-ground-1965", "1965-66") is None
    assert gen_fill.record_attendance(hist, "airdrieonians-ground-1965", "1965-66") == 24000
    assert gen_fill.record_attendance(hist, "ayr-united-ground-1965", "1965-66") is None  # 1969: after the season


def test_all_19_squads_point_at_their_record_and_second_run_is_empty():
    rows = json.loads((STG / "proposed" / ag.SRC_FILE).read_text(encoding="utf-8"))["rows"]
    sq = json.loads((STG / "seasons" / "1965-66" / "squads.json").read_text(encoding="utf-8"))
    sq = sq["rows"] if isinstance(sq, dict) else sq
    by = {r["club"]: r for r in sq}
    g = _grounds()
    for r in rows:
        row = by[r["club"]]
        assert row["ground"] == ag.ground_id(r["club"]) in g
        assert not gen_fill.ground_generated(row)
    assert ag.apply(write=False)["created"] == 0
