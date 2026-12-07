"""START65-06: economy_build.py 1965-66 opening money. Run: python -m pytest tools/data/test_economy_1965.py"""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import economy_build as eb  # noqa: E402


def _live():
    return eb.build_1965()


def test_129_clubs_positive_balance_and_wage_in_band():
    rows = _live()
    strength = json.loads((eb.STAGING / "proposed" / "club_strength_1965-66.json").read_text(encoding="utf-8"))["clubs"]
    assert [r["club"] for r in rows] == [c["club"] for c in strength] and len(rows) == 129
    for r in rows:
        assert r["balance"] > 0 and r["wageBill"] > 0
        b = r["contractBand"]
        weekly = r["wageBill"] / eb.PAID_SQUAD / 52 * 240
        assert b["minWeeklyPence"] * 0.9 <= weekly <= b["maxWeeklyPence"] * 1.1


def test_band_monotone():
    rows = _live()
    for f in ("wageBill", "balance"):
        mean = {b: sum(r[f] for r in rows if r["band"] == b) / sum(1 for r in rows if r["band"] == b) for b in (1, 2, 3, 4)}
        assert mean[1] > mean[2] > mean[3] > mean[4], f
    assert min(r["wageBill"] for r in rows if r["band"] == 1) > max(r["wageBill"] for r in rows if r["band"] == 4)


def _fake(tmp_path, rp31=None):
    st, core = tmp_path / "staging", tmp_path / "gamedata"
    (st / "proposed").mkdir(parents=True)
    (core / "core" / "recruitment").mkdir(parents=True)
    (st / "proposed" / "club_strength_1965-66.json").write_text(json.dumps({"clubs": [
        {"club": "aaa", "percentile_world": 90.0}, {"club": "bbb", "percentile_world": 10.0}]}), encoding="utf-8")
    bands = [{"id": f"band-{s}-1961", "type": "band", "from": "1961-01-18", "standing": s, "minWeeklyPence": lo, "maxWeeklyPence": hi}
             for s, lo, hi in (("leading", 6000, 24000), ("middling", 4320, 10800), ("small", 2880, 6000))]
    (core / "core" / "recruitment" / "wages.json").write_text(json.dumps(bands), encoding="utf-8")
    if rp31 is not None:
        (st / "proposed" / eb.RP31).write_text(json.dumps(rp31), encoding="utf-8")
    return st, core


def test_sourced_override_wins_and_idempotent(tmp_path):
    st, core = _fake(tmp_path, [{"club": "aaa", "balance": 12345, "sources": ["RP-31 x"]}])
    rows = eb.build_1965(st, core, write=True)
    a = next(r for r in rows if r["club"] == "aaa")
    assert a["balance"] == 12345 and a["balanceSource"]["kind"] == "sourced" and a["wageBillSource"]["kind"] == "generated"
    first = (st / "proposed" / eb.SETUP65_06).read_text(encoding="utf-8")
    eb.build_1965(st, core, write=True)
    assert (st / "proposed" / eb.SETUP65_06).read_text(encoding="utf-8") == first
    assert rows[0]["wageBill"] > rows[1]["wageBill"]


def test_earlier_season_output_unchanged(tmp_path):
    built = eb.build_all()
    before = json.dumps(built["1893-94"], sort_keys=True)
    eb.build_1965()
    assert json.dumps(eb.build_all()["1893-94"], sort_keys=True) == before
