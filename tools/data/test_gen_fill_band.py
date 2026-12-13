"""START65-02: banded generated fill (gen_fill --strength) and the pack_gate T1/AI profiles, on tiny fixtures."""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import gen_fill  # noqa: E402
import pack_gate  # noqa: E402
from test_pack_gate import SEASON, _fixture  # noqa: E402

S = "1965-66"
DOC = {"clubs": [{"club": "div1", "league": "England Division 1", "percentile_world": 90.0},
                 {"club": "div4", "league": "England Division 4", "percentile_world": 8.0},
                 {"club": "mid", "league": "England Division 2", "percentile_world": 50.0}]}


def test_strength_map_scales_percentile_to_unit():
    m = gen_fill.strength_map(DOC)
    assert m == {"div1": 0.9, "div4": 0.08, "mid": 0.5}


def test_div4_xi_below_div1_xi():
    rep = gen_fill.band_report(gen_fill.strength_map(DOC), S)
    assert rep["div4"] < rep["mid"] < rep["div1"]
    assert 9 <= rep["div4"] <= 19 and 9 <= rep["div1"] <= 19


def test_banding_monotone_in_percentile_and_deterministic():
    for pid in ("a-g1", "b-g2", "c-g3"):
        rs = [gen_fill.band_r(pid, S, p / 20) for p in range(21)]
        assert rs == sorted(rs)  # same man, same seed: a stronger club never gives him a lower R
        assert rs == [gen_fill.band_r(pid, S, p / 20) for p in range(21)]
    assert gen_fill.rating_for("x", S, 0.7) == gen_fill.rating_for("x", S, 0.7)
    assert gen_fill.tier_of(0.0) == 1 and gen_fill.tier_of(1.0) == 5


def test_banded_r_follows_the_club():
    hi = [gen_fill.rating_for(f"p{i}", S, 0.95)["R"] for i in range(30)]
    lo = [gen_fill.rating_for(f"p{i}", S, 0.05)["R"] for i in range(30)]
    assert sum(hi) / 30 > sum(lo) / 30 + 0.4
    assert gen_fill.rating_for("p1", S, 0.5)["source"].startswith(gen_fill.GENERATED)


def test_no_strength_path_unchanged():
    r = gen_fill.rating_for("some-man", "1892-93")
    assert r["tier"] in gen_fill.TIERS and r["source"] == gen_fill.RATING_SOURCE and r["roles"] == []
    assert r == gen_fill.rating_for("some-man", "1892-93", None)


def test_cli_prints_division_means(tmp_path, capsys):
    f = tmp_path / "s.json"
    f.write_text(json.dumps(DOC), encoding="utf-8")
    assert gen_fill.main(["--strength", str(f)]) == 0
    lines = capsys.readouterr().out.splitlines()
    assert lines[0].startswith("England Division 1") and lines[-1].startswith("England Division 4")


def test_gate_profiles_t1_unchanged_ai_relaxed():
    assert pack_gate.thresholds_for("T1") is pack_gate.THRESHOLDS
    ai = pack_gate.thresholds_for("AI")
    for k in pack_gate.AI_OFF:
        assert all(ai[k][lv] is None for lv in pack_gate.LEVELS)
    assert ai["G1.core"] == pack_gate.THRESHOLDS["G1.core"] and ai["G1.men11"] == pack_gate.THRESHOLDS["G1.men11"]
    assert ai["G2.ratings"]["L1"] == 80 and pack_gate.THRESHOLDS["G2.ratings"]["L1"] is None  # T1 table not mutated


def test_profiles_on_fixture(tmp_path):
    staging, core_root = _fixture(tmp_path)
    t1 = pack_gate.evaluate(SEASON, staging, core_root)
    ai = pack_gate.evaluate(SEASON, staging, core_root, "AI")
    assert t1["profile"] == "T1" and ai["profile"] == "AI"
    assert t1 == pack_gate.evaluate(SEASON, staging, core_root, "T1")
    by = {c["key"]: c for c in ai["conditions"]}
    assert by["G1.grounds"]["pass"] == {"L1": None, "L2": None, "L3": None}
    order = {"none": 0, "L1": 1, "L2": 2, "L3": 3}
    assert order[ai["level"]] >= order[t1["level"]]
    assert "[AI]" in pack_gate.render(ai, "L1")[0]


def test_fill_r_stores_r_capped_below_08_without_a_flat_top():
    """FILL-R: no tier is stored (a hand tier would win over R); the cap is below 0.8 and the order survives above 0.6."""
    r = gen_fill.rating_for("p1", S, 0.9)
    assert "tier" not in r and 0 <= r["R"] <= gen_fill.GEN_MAX_R < 0.8
    mean = lambda p: sum(gen_fill.rating_for(f"q{i}", S, p)["R"] for i in range(200)) / 200
    assert mean(0.75) < mean(0.85) < mean(0.95)
    assert max(gen_fill.rating_for(f"q{i}", S, 1.0)["R"] for i in range(200)) <= gen_fill.GEN_MAX_R
    row = {"ratings": {"a": {"tier": 4, "source": "sourced"}, "b": gen_fill.rating_for("b", S, 0.2)}}
    assert gen_fill.reband(row, S, 0.9) == 1 and row["ratings"]["a"] == {"tier": 4, "source": "sourced"}
