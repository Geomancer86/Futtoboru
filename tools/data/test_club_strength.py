"""START65-01: club_strength.py on tiny fixtures (plus shape and determinism on the real 1965-66 inputs)."""
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import club_strength as cs  # noqa: E402


def g(h, a, hg, ag, date=""):
    return {"date": date, "home_id": h, "away_id": a, "home_goals": str(hg), "away_goals": str(ag)}


def test_elo_pass_rewards_winner_and_conserves_points():
    rows = [g("a", "b", 2, 0, "1965-08-01"), g("b", "a", 0, 1, "1965-08-08")]
    r, games, _ = cs.elo_pass(rows, 20, 0)
    assert r["a"] > cs.START > r["b"]
    assert abs(r["a"] + r["b"] - 2 * cs.START) < 1e-9
    assert games == {"a": 2, "b": 2}


def test_elo_pass_dated_rows_run_in_date_order():
    late_first = [g("a", "b", 1, 0, "1965-09-01"), g("b", "a", 3, 0, "1965-08-01")]
    in_order = [g("b", "a", 3, 0, "1965-08-01"), g("a", "b", 1, 0, "1965-09-01")]
    assert cs.elo_pass(late_first, 20, 0)[0] == cs.elo_pass(in_order, 20, 0)[0]


def test_undated_order_is_a_fixed_permutation():
    rows = [g(x, y, 1, 0) for x in "abcd" for y in "abcd" if x != y]
    o1, o2 = cs.order_games(rows), cs.order_games(list(reversed(rows)))
    assert len(o1) == 12 and o1 == o2
    assert len({r["home_id"] for r in o1[:4]}) >= 2  # rounds mix home and away games


def test_table_only_fallback_is_zero_mean_and_ranks_by_goal_difference():
    table = [{"club": "x", "played": 10, "gd": 10}, {"club": "y", "played": 10, "gd": 0},
             {"club": "z", "played": 10, "gd": -10}]
    t = cs.table_rating(table, 50.0)
    assert t["x"] > t["y"] > t["z"] and abs(sum(t.values())) < 1e-9
    assert abs(t["x"] - 50.0) < 1e-9


def test_fit_slope_recovers_linear_relation():
    tab = {"a": 1.0, "b": 0.0, "c": -1.0}
    assert abs(cs.fit_slope({"a": 80.0, "b": 0.0, "c": -80.0}, tab) - 80.0) < 1e-9


def test_division_gap_from_moved_clubs_and_placeholder(tmp_path, monkeypatch):
    monkeypatch.setattr(cs, "DATA", tmp_path)
    divs = [("first", "r", "t1_{s}", "L1"), ("second", "r", "t2_{s}", "L2")]

    def table(stem, rows):
        lines = ["season,pos,club_id,played,won,drawn,lost,gf,ga,points,note,source"]
        for i, (c, gf, ga) in enumerate(rows):
            lines.append(f"x,{i + 1},{c},10,0,0,0,{gf},{ga},0,,")
        (tmp_path / f"{stem}.csv").write_text("\n".join(lines), encoding="utf-8")

    # v is relegated and w promoted between 1964-65 and 1965-66.
    table("t1_1964-65", [("u", 10, 10), ("v", 0, 10), ("p", 10, 0)])
    table("t2_1964-65", [("w", 10, 0), ("q", 0, 10), ("r", 5, 5)])
    table("t1_1965-66", [("u", 10, 10), ("w", 0, 10), ("p", 10, 0)])
    table("t2_1965-66", [("v", 10, 0), ("q", 0, 10), ("r", 5, 5)])
    monkeypatch.setattr(cs, "MIN_GAP_CLUBS", 2)
    gaps, kinds, counts = cs.division_gaps("scotland", divs, "1965-66", 1.0)
    assert kinds == ["sourced"] and counts == [2] and gaps[0] > 0
    monkeypatch.setattr(cs, "DATA", tmp_path / "empty")
    gaps, kinds, _ = cs.division_gaps("scotland", divs, "1965-66", 1.0)
    assert kinds == ["placeholder"] and gaps == cs.PLACEHOLDER_GAPS["scotland"]


def test_spearman_and_percentile():
    assert abs(cs.spearman([1, 2, 3, 4], [10, 20, 30, 40]) - 1.0) < 1e-9
    assert abs(cs.spearman([1, 2, 3, 4], [4, 3, 2, 1]) + 1.0) < 1e-9
    assert cs.spearman([1, 2], [1, 2]) is None
    assert cs.percentile([1, 2, 3], 3) == 100.0 and cs.percentile([1, 2, 3], 1) == 0.0


def test_output_shape_and_determinism():
    a, b = cs.build("1965-66"), cs.build("1965-66")
    assert json.dumps(a, sort_keys=True) == json.dumps(b, sort_keys=True)
    clubs = a["clubs"]
    assert len(clubs) == 129 and len({c["club"] for c in clubs}) == 129
    assert sum(c["league"].startswith("England") for c in clubs) == 92
    assert sum(c["league"].startswith("Scotland") for c in clubs) == 37
    for c in clubs:
        assert set(c) == {"club", "league", "rating", "percentile_world", "percentile_league", "games",
                          "method", "sources"}
        assert c["method"] in {"results", "table", "anchor", "placeholder"} and c["games"] > 0 and c["sources"]
        assert 0.0 <= c["percentile_world"] <= 100.0
    assert a["params"]["K"] in cs.K_GRID
    div1 = max((c for c in clubs if c["league"] == "England Division 1"), key=lambda c: c["rating"])
    assert div1["percentile_league"] == 100.0
