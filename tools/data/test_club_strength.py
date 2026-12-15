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


# ---- ARG65-01: Argentina 1965 ----

def _write(tmp, stem, header, rows):
    (tmp / f"{stem}.csv").write_text("\n".join([header] + rows) + "\n", encoding="utf-8")


def _arg_fixture(tmp_path, monkeypatch):
    monkeypatch.setattr(cs, "DATA", tmp_path)
    monkeypatch.setattr(cs, "tune", lambda rows: (20, 50, 0.2))  # no English data in the fixture
    rh = "date,home_id,away_id,home_goals,away_goals"
    th = "season,pos,club_id,played,won,drawn,lost,gf,ga,points,note,source"
    _write(tmp_path, "results_1965_argentina", rh,
           ["1965-04-01,a1,a2,3,0", "1965-04-08,a2,a1,0,1", "1965-04-15,a1,a2,,",  # third: suspended, no score
            "1965-04-22,a2,a1,1,1"])
    _write(tmp_path, "results_1965_argentina-b", rh, ["1965-04-01,b1,b2,1,0", ",b2,b1,0,0"])
    for stem, rows in {
        "league_table_1965_argentina": [("a1", 9, 1), ("a2", 1, 9)],
        "league_table_1965_argentina-b": [("b1", 4, 1), ("b2", 1, 4)],
        "league_table_1965_argentina-c": [("c1", 6, 2), ("c2", 2, 6), ("c3", 4, 4)],
        "league_table_1965_argentina-d": [("d1", 5, 1), ("d2", 1, 5)]}.items():
        _write(tmp_path, stem, th, [f"1965,{i + 1},{c},10,0,0,0,{gf},{ga},0,," for i, (c, gf, ga) in enumerate(rows)])
    _write(tmp_path, "copalibertadores_1965", "round,home_id,away_id,home_goals,away_goals",
           ["G1,a1,x,2,0", "G1,x,a1,0,1"])


def test_argentina_levels_methods_and_table_only_path(tmp_path, monkeypatch):
    _arg_fixture(tmp_path, monkeypatch)
    d = cs.build_argentina("1965")
    by = {c["club"]: c for c in d["clubs"]}
    assert {c: by[c]["method"] for c in by} == {"a1": "results", "a2": "results", "b1": "results", "b2": "results",
                                                "c1": "table", "c2": "table", "c3": "table",
                                                "d1": "table", "d2": "table"}
    assert by["a1"]["games"] == 3 and by["a1"]["rating"] > by["a2"]["rating"]  # the unscored match is skipped
    assert by["c1"]["rating"] > by["c3"]["rating"] > by["c2"]["rating"]
    assert by["c1"]["sources"] == ["docs/data/league_table_1965_argentina-c.csv"]
    assert [g["kind"] for g in d["params"]["division_gaps"]] == ["placeholder"] * 3  # too few movers
    levels = [by[k]["rating"] for k in ("a1", "b1", "c1", "d1")]
    assert levels == sorted(levels, reverse=True)
    assert d["params"]["country_offset"]["kind"] == "placeholder"  # 2 ties < MIN_ANCHOR_TIES


def test_argentina_placeholder_rows_for_unlisted_d_clubs(tmp_path, monkeypatch):
    _arg_fixture(tmp_path, monkeypatch)
    d = cs.build_argentina("1965", ["d9", "d1"])  # d1 already has a table row
    by = {c["club"]: c for c in d["clubs"]}
    assert by["d9"]["method"] == "placeholder" and by["d1"]["method"] == "table"
    assert by["d9"]["rating"] == d["params"]["d_placeholder_rating"] < min(
        c["rating"] for c in d["clubs"] if c["league"] == "argentine-primera-d" and c["method"] == "table")
    assert by["d9"]["league"] == "argentine-primera-d" and by["d9"]["games"] == 0
    assert d == cs.build_argentina("1965", ["d9", "d1"])


def test_argentina_real_1965_shape_and_england_unchanged():
    d = cs.build_argentina("1965")
    n = {}
    for c in d["clubs"]:
        n[(c["league"], c["method"])] = n.get((c["league"], c["method"]), 0) + 1
    assert n == {("argentine-primera-division", "results"): 18, ("argentine-primera-b", "results"): 23,
                 ("argentine-primera-c", "table"): 18, ("argentine-primera-d", "table"): 8,
                 ("argentine-primera-d", "placeholder"): 13}
    assert d == cs.build_argentina("1965")
    # START65-01 output pinned: the Argentina mode must not move it. Re-pinned batch 13: the RP-14in fold staged the
    # ENG/SCO tables 1962-65, so the division gaps went from placeholder to sourced (last was lincoln-city 1273.2)
    eng = cs.build("1965-66")
    assert (len(eng["clubs"]), eng["clubs"][0]["club"], eng["clubs"][0]["rating"],
            eng["clubs"][-1]["club"], eng["clubs"][-1]["rating"]) == (129, "liverpool", 1705.8, "forfar-athletic", 1120.3)
    assert eng["params"]["country_offset"]["england"]["offset"] == 90.0
    assert eng["params"]["country_offset"]["scotland"]["offset"] == -10.0


def test_every_1965_edition_participant_has_a_row():
    parts = cs.edition_participants("1965")
    assert {k: len(v) for k, v in parts.items()} == {"argentine-primera-division": 18, "argentine-primera-b": 23,
                                                     "argentine-primera-c": 18, "argentine-primera-d": 21}
    d = cs.build_argentina("1965")
    by = {(c["league"], c["club"]): c for c in d["clubs"]}
    for league, plist in parts.items():
        for club in plist:
            assert (league, club) in by, (league, club)
    assert len(d["clubs"]) == 80 == len(by)
    floor = d["params"]["d_placeholder_rating"]
    ph = [c for c in d["clubs"] if c["method"] == "placeholder"]
    assert len(ph) == 13 and all(c["rating"] == floor and c["games"] == 0 for c in ph)
    assert floor < min(c["rating"] for c in d["clubs"] if c["league"] == "argentine-primera-d" and c["method"] == "table")


def test_spread_scales_cap_lower_divisions_to_the_top_sd():
    within = {"top": {"a": -50.0, "b": 50.0}, "low": {"c": -100.0, "d": 100.0}, "calm": {"e": -10.0, "f": 10.0}}
    s = cs.spread_scales(within, "top")
    assert s["top"] == 1.0 and abs(s["low"] - 0.5) < 1e-9 and s["calm"] == 1.0  # never scaled up


def test_argentina_1965_strength_gap_and_cap_rule():
    """CLUB-STR65-APPLY: A unchanged, no B/C/D club beats the A median, Colon and Quilmes sit about 17th-18th (1966 history)."""
    d = cs.build_argentina("1965")
    assert d["params"]["division_gaps"][0] == {"gap": 130.0, "kind": "placeholder", "moved_clubs": 2}
    rows = sorted(d["clubs"], key=lambda r: -r["rating"])
    a = sorted(r["rating"] for r in rows if r["league"] == "argentine-primera-division")
    median = (a[8] + a[9]) / 2
    assert all(r["rating"] < median for r in rows if r["league"] != "argentine-primera-division")
    rank = {r["club"]: i for i, r in enumerate(rows, 1)}
    assert rank["colon-santa-fe"] in (17, 18) and rank["quilmes-cricket-club"] in (17, 18)
    by = {r["club"]: r["rating"] for r in rows}
    assert by["boca-juniors"] == 1805.5 and by["club-atletico-lanus"] == 1657.2 and by["platense"] == 1707.9
