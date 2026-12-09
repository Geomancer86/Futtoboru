"""RAT-E1: ratings_from_evidence on small fixtures, never the real staging."""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import pack_gate  # noqa: E402
import ratings_from_evidence as rfe  # noqa: E402

S = "1892-93"


def ev(person, apps=20, goals=0, cup=2, caps=None, captain=False, club="a", notes=""):
    return {"person": person, "season": S, "club": club, "leagueApps": apps, "leagueGoals": goals, "cupApps": cup,
            "caps": caps, "honours": None, "captain": captain, "notes": notes, "source": ["http://x"]}


def build(rows, positions=None, people=None):
    return {r["person"]: r for r in rfe.build_season(S, rows, positions or {}, people or {})}


def test_percentile_and_tier_mapping():
    assert rfe.percentile(5, [5]) == 0.5
    assert rfe.percentile(1, [1, 2, 3]) == 0.0 and rfe.percentile(3, [1, 2, 3]) == 1.0
    assert rfe.tier_of(0.0) == 1 and rfe.tier_of(0.5) == 3 and rfe.tier_of(1.0) == 5


def test_key_centre_is_nine_plus_ten_r_and_best_man_ranks_top():
    rows = [ev(f"m{i}", apps=10 + 2 * i, goals=i) for i in range(5)]
    out = build(rows, {r["person"]: "forward" for r in rows})
    best, worst = out["m4"], out["m0"]
    assert best["R"] > worst["R"] and best["tier"] >= worst["tier"]
    assert max(best["keyCentres"].values()) == round(9 + 10 * best["R"], 2)
    assert best["otherCentre"] == round(9 + 10 * best["R"] - 3.5, 2)
    assert best["evidence"][0] == "R-702:m4:" + S and best["draw"] == 2 and 0.5 <= best["starsSpread"] <= 2.0


def test_captain_boolean_gives_role_and_lift():
    out = build([ev("cap", captain=True), ev("other")], {"cap": "half-back", "other": "half-back"})
    assert "captain-leader" in out["cap"]["roles"] and "captain-leader" not in out["other"]["roles"]
    assert out["cap"]["P"] > out["other"]["P"]


def test_no_evidence_men_get_no_proposal():
    empty = ev("empty", apps=None, goals=None, cup=None)
    out = build([empty, ev("ok")], {"ok": "goalkeeper"})
    assert "empty" not in out and out["ok"]["pool"] == "keeper"


def test_thin_man_is_pulled_toward_club_level_not_pool_floor():
    reg = [ev(f"r{i}", apps=20 + i) for i in range(4)]
    thin = ev("thin", apps=1, cup=0)
    out = build(reg + [thin], {r["person"]: "half-back" for r in reg + [thin]})
    assert out["thin"]["confidence"] < 0.2
    assert abs(out["thin"]["R"] - 0.35) < 0.35 and out["thin"]["R"] != out["thin"]["P"]


def test_age_step_only_with_a_full_birth_date():
    pos = {"old": "forward", "unk": "forward"}
    out = build([ev("old"), ev("unk")], pos, {"old": {"born": "1856-01-01"}, "unk": {"born": "1856"}})
    assert out["old"]["age"] == 36 and out["unk"]["age"] == "unknown"
    assert out["old"]["keyCentres"]["speed"] < out["unk"]["keyCentres"]["speed"] - 2.5
    assert out["old"]["keyCentres"]["positioning"] > out["unk"]["keyCentres"]["positioning"]


def test_deterministic_and_written_file(tmp_path):
    staging = tmp_path / "staging"
    (staging / "proposed").mkdir(parents=True)
    (staging / "proposed" / "evidence_R-702.json").write_text(json.dumps([ev("b"), ev("a", goals=3)]), encoding="utf-8")
    (staging / "seasons" / S).mkdir(parents=True)
    (staging / "seasons" / S / "squads.json").write_text(
        json.dumps([{"club": "a", "players": ["a", "b", "z"]}]), encoding="utf-8")
    core = tmp_path / "core"
    assert rfe.run(None, staging, core) == rfe.run(None, staging, core)
    assert rfe.main(["--all", "--staging", str(staging), "--core-root", str(core), "--dry-run"]) == 0
    assert not (staging / "proposed" / rfe.OUT_NAME).exists()
    assert rfe.main([S, "--staging", str(staging), "--core-root", str(core)]) == 0
    doc = json.loads((staging / "proposed" / rfe.OUT_NAME).read_text(encoding="utf-8"))
    assert [r["person"] for r in doc["rows"]] == ["a", "b"]  # "z" has no evidence: not proposed
    assert "a: 1 of 3 men unrated" in (staging / "RAT-E1_REPORT.md").read_text(encoding="utf-8")


def test_pack_gate_ratings_metric(tmp_path):
    staging = tmp_path / "staging"
    (staging / "proposed").mkdir(parents=True)
    (staging / "proposed" / rfe.OUT_NAME).write_text(json.dumps({"rows": [{"person": "m0", "season": S}]}), encoding="utf-8")
    assert pack_gate.THRESHOLDS["G2.ratings"]["L2"] == 80
    assert pack_gate.measure(S, staging, tmp_path / "core")["G2.ratings"] == 0.0


def test_later_evidence_files_fill_nulls_and_union_lists(tmp_path):
    """R-715 (2026-12-04): caps/honours in evidence_R-715.json join the R-702 row of the same (person, club, season)."""
    (tmp_path / "evidence_R-702.json").write_text(json.dumps([
        {"person": "a", "club": "everton", "season": "1892-93", "leagueApps": 20, "caps": None, "source": ["s1"]}]), encoding="utf-8")
    (tmp_path / "evidence_R-715.json").write_text(json.dumps([
        {"person": "a", "club": "everton", "season": "1892-93", "caps": 4, "honours": [{"kind": "cup-finalist", "year": 1893}],
         "source": ["s2"]},
        {"person": "b", "club": "stoke", "season": "1892-93", "caps": 2, "source": ["s3"]}]), encoding="utf-8")
    rows = {r["person"]: r for r in rfe.merged_evidence(tmp_path)}
    assert rows["a"]["leagueApps"] == 20 and rows["a"]["caps"] == 4 and rows["a"]["source"] == ["s1", "s2"]
    assert rows["a"]["honours"] == [{"kind": "cup-finalist", "year": 1893}] and rows["b"]["caps"] == 2


# ---- RAT-E9: division mode (off / input / pool) ----------------------------------------------------------------------
DIV = {"f1": 1, "f2": 1, "s1": 2, "s2": 2}


def div_rows(second_goals=None):
    """Two clubs per division, three forwards each; `second_goals` (default: same as the first) sets the goals of the
    second-division men, so a weaker second division can be built."""
    rows = []
    for club in ("f1", "f2", "s1", "s2"):
        for i, apps in enumerate((22, 16, 10)):
            rows.append(ev(f"{club}-m{i}", apps=apps, goals=(apps // 2) if club[0] == "f" or second_goals is None else second_goals[i], club=club))
    return rows


def div_build(mode, divisions=DIV, second=None):
    rows = div_rows(second)
    pos = {r["person"]: "forward" for r in rows}
    return {r["person"]: r for r in rfe.build_season(S, rows, pos, {}, divisions, mode)}


def test_division_off_is_byte_identical_and_adds_no_fields():
    rows = div_rows()
    pos = {r["person"]: "forward" for r in rows}
    base = rfe.build_season(S, rows, pos, {})
    assert json.dumps(rfe.build_season(S, rows, pos, {}, DIV, "off")) == json.dumps(base)
    assert json.dumps(rfe.build_season(S, rows, pos, {}, None, "off")) == json.dumps(base)
    assert all("division" not in r for r in base)


def test_division_input_lowers_a_second_division_man_against_an_equal_first_division_man():
    off, inp = div_build("off"), div_build("input")
    assert off["f1-m0"]["R"] == off["s1-m0"]["R"]
    assert inp["s1-m0"]["R"] < inp["f1-m0"]["R"]
    assert inp["f1-m0"]["division"] == 1 and inp["s1-m0"]["division"] == 2 and inp["s1-m0"]["divisionMode"] == "input"
    assert inp["f1-m0"]["R"] == off["f1-m0"]["R"] or inp["f1-m0"]["R"] > off["f1-m0"]["R"]


def test_division_pool_gives_each_division_its_own_top_tier():
    weak = (3, 1, 0)  # the second division scores less than the first
    off, pool = div_build("off", second=weak), div_build("pool", second=weak)
    top = lambda d, div: max((r for r in d.values() if r["club"][0] == div), key=lambda r: r["R"])
    assert top(off, "s")["tier"] < top(off, "f")["tier"]  # one mixed pool: the second division's best is below the first's
    # H-02a: P is the absolute form score now; each division's best man is a full regular, scored on his own division's output
    assert top(pool, "s")["tier"] == top(pool, "f")["tier"] and min(top(pool, "s")["P"], top(pool, "f")["P"]) >= 0.75
    assert all("division" not in r for r in off.values())


def test_division_unknown_club_counts_as_top_and_no_tables_means_no_change():
    inp = div_build("input", {"s1": 2})
    assert inp["f1-m0"]["division"] == 1
    none = div_build("input", {})
    assert none["f1-m0"]["division"] is None
    assert {k: v["R"] for k, v in none.items()} == {k: v["R"] for k, v in div_build("off").items()}


def test_division_mode_rejects_unknown_value():
    import pytest
    with pytest.raises(ValueError):
        rfe.build_season(S, div_rows(), {}, {}, DIV, "bogus")


def test_division_map_reads_league_tables_level_only(tmp_path):
    (tmp_path / f"league_table_{S}_first.csv").write_text("season,pos,club_id\n1892-93,1,sunderland\n", encoding="utf-8")
    (tmp_path / f"league_table_{S}_second.csv").write_text("season,pos,club_id\n1892-93,1,small-heath\n", encoding="utf-8")
    assert rfe.division_map(S, tmp_path) == {"sunderland": 1, "small-heath": 2}
    assert rfe.division_map("1888-89", tmp_path) == {}
