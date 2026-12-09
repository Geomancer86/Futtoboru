"""RAT-E6: rating_review on small fixtures, never the real staging."""
import json
import sys
from pathlib import Path

import pytest

sys.path.insert(0, str(Path(__file__).resolve().parent))
import rating_review as rr  # noqa: E402

S = "1892-93"


def row(person, club="a", R=0.5, c=1.0, pool="forward", season=S):
    return {"person": person, "season": season, "club": club, "position": pool, "pool": pool, "R": R,
            "confidence": c, "tier": 1 + int(4.999 * R), "P": R}


def build(rows, ev=None, finish=None, line_ups=None, top_n=None, season=S):
    return rr.build(season, rows, ev or [], finish or {}, line_ups, top_n)


def test_top_size_by_season_kind():
    rows = [row(f"m{i:02d}", R=i / 100) for i in range(60)]
    assert len(build(rows)["top"]) == 30
    assert len(build([dict(r, season="1894-95") for r in rows], season="1894-95")["top"]) == 15
    assert build(rows)["top"][0]["person"] == "m59"


def test_flag1_thin_evidence_only_in_top():
    rows = [row("hi", R=0.9, c=0.3), row("ok", R=0.8, c=0.9), row("low", R=0.1, c=0.1)]
    f = build(rows, top_n=2)["flags"][rr.F1]
    assert [r["person"] for r, _ in f] == ["hi"]


def test_flag2_caps_low_r():
    rows = [row("capped", R=0.4), row("strong", R=0.9), row("few", R=0.3)]
    ev = [{"person": "capped", "club": "a", "season": S, "caps": 4}, {"person": "strong", "club": "a", "season": S, "caps": 5},
          {"person": "few", "club": "a", "season": S, "caps": 2}]
    f = build(rows, ev)["flags"][rr.F2]
    assert [r["person"] for r, _ in f] == ["capped"]


def test_flag3_club_counts_and_finish_is_text_only():
    rows = [row(f"a{i}", "a", R=0.9 - i / 100) for i in range(3)] + [row("b1", "b", R=0.1), row("c1", "c", R=0.5),
                                                                       row("c2", "c", R=0.4)]
    text = [n for _, n in build(rows, finish={"a": (1, "first 1")}, top_n=5)["flags"][rr.F3]]
    assert any(t.startswith("a: 3") and "first 1" in t for t in text)
    assert any(t.startswith("b: 0") for t in text) and not any(t.startswith("c:") for t in text)


def test_flag4_keepers_and_flag5_caps_mismatch():
    rows = [row("gk", R=0.7, pool="keeper"), row("fw", R=0.6), row("ok", R=0.5)]
    ev = [{"person": "fw", "club": "a", "season": S, "caps": 2}, {"person": "ok", "club": "a", "season": S, "caps": 1}]
    r = build(rows, ev, line_ups={"fw": 3, "ok": 1})
    assert [x["person"] for x, _ in r["flags"][rr.F4]] == ["gk"]
    assert [x["person"] for x, _ in r["flags"][rr.F5]] == ["fw"]
    assert build(rows, ev, line_ups=None)["flags"][rr.F5] == []
    assert build([row("x")], [], line_ups={})["flags"][rr.F5] == []
    assert [x["person"] for x, _ in build([row("x")], [], line_ups={"x": 1})["flags"][rr.F5]] == ["x"]


def test_no_flags_on_clean_case():
    rows = [row("a1", "a", R=0.9), row("a2", "a", R=0.8), row("b1", "b", R=0.7)]
    fl = build(rows, [{"person": "a1", "club": "a", "season": S, "caps": 5}], line_ups={"a1": 5})["flags"]
    assert all(not v for v in fl.values())


def test_club_finish_never_changes_order_or_values():
    rows = [row("x", "a", R=0.5), row("y", "b", R=0.6)]
    one = build(rows, finish={"a": (1, "first 1"), "b": (16, "first 16")})
    two = build(rows, finish={"a": (16, "first 16"), "b": (1, "first 1")})
    assert [r["person"] for r in one["top"]] == [r["person"] for r in two["top"]] == ["y", "x"]
    assert one["top"] == two["top"]


def test_run_writes_deterministic_md(tmp_path):
    prop = tmp_path / "staging" / "proposed"
    prop.mkdir(parents=True)
    rows = [row(f"m{i}", "a" if i % 2 else "b", R=i / 10) for i in range(6)]
    (prop / "ratings_RAT-E1.json").write_text(json.dumps({"rows": rows}), encoding="utf-8")
    (prop / "evidence_R-702.json").write_text(json.dumps([
        {"person": "m5", "club": "a", "season": S, "leagueApps": 20, "leagueGoals": 3, "captain": True}]), encoding="utf-8")
    data = tmp_path / "data"
    data.mkdir()
    (data / "league_table_1892-93_first.csv").write_text(
        "season,pos,club_id,played\n1892-93,1,a,30\n1892-93,2,b,30\n", encoding="utf-8")
    a = rr.run(S, tmp_path / "o1", tmp_path / "staging", data, 6)
    b = rr.run(S, tmp_path / "o2", tmp_path / "staging", data, 6)
    assert a.name == "rating_review_1892-93.md" and a.read_bytes() == b.read_bytes()
    txt = a.read_text(encoding="utf-8")
    assert "| 1 | m5 | a |" in txt and "20 League apps; 3 goals; captain" in txt and "useful" in txt
    assert "first 1" in txt


def test_cli_help():
    with pytest.raises(SystemExit) as e:
        rr.main(["--help"])
    assert e.value.code == 0


def test_division_column_and_compare_section():
    rows = [dict(row("a1", club="a", R=0.9), division=1), dict(row("b1", club="b", R=0.8), division=2),
            dict(row("b2", club="b", R=0.7), division=2)]
    res = build(rows)
    assert "| Div |" not in rr.render(S, res)
    text = rr.render(S, res, True)
    assert "| Div |" in text and "| 2 | b1 | b | 2 |" in text
    cmp_text = rr.render_compare(S, {"off": rows, "pool": rows}, 1)
    assert "### Mode pool: top 1 per division" in cmp_text and "Division 2: b1 (b)" in cmp_text
