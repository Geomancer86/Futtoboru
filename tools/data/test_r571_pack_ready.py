"""R-571: pack_ready printed exceptions (fixture takeover, pinned printed conflicts), Third Divisions as Leagues."""
import json
import sys
from pathlib import Path

import pytest

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import pack_ready  # noqa: E402

DATA = HERE.parent.parent / "docs" / "data"
STAGING = DATA / "staging"
CORE_ROOT = HERE.parent.parent / "futtoboru-core" / "src" / "main" / "resources" / "gamedata"
HEAD = "date,home_id,away_id,home_goals,away_goals,attendance,source\n"
TABLE = "season,pos,club_id,played,won,drawn,lost,gf,ga,points,note,source\n"


def _write(tmp, results, table, exceptions=None, suffix="_second"):
    (tmp / f"results_1919-20{suffix}.csv").write_text(HEAD + results, encoding="utf-8")
    (tmp / f"league_table_1919-20{suffix}.csv").write_text(TABLE + table, encoding="utf-8")
    if exceptions is not None:
        (tmp / "table_exceptions.json").write_text(json.dumps(exceptions), encoding="utf-8")


TAKE = {"kind": "takeover", "season": "1919-20", "competition": "c", "from": "a", "into": "b",
        "clubs": ["a", "b"], "reason": "r", "sources": ["s"]}
RES = ",a,c,1,0,,\n,b,c,2,2,,\n,c,b,0,1,,\n"  # a (taken over) 1-0 win; b 1 draw 1 win; c 0-1, 2-2, 0-1


def test_takeover_combines_two_ids_for_the_printed_row(tmp_path):
    # b (with a): P3 W2 D1 L0 GF 4 GA 2 -> but a plays only home here: a 1-0 c, b 2-2 c, c 0-1 b
    _write(tmp_path, RES, "1919-20,1,b,3,2,1,0,4,2,5,,\n1919-20,2,c,3,0,1,2,2,4,1,,\n", [TAKE])
    d = pack_ready.division_report(tmp_path, "1919-20", "_second", "c")
    assert d["mismatches"] == [] and len(d["exception_notes"]) == 1


def test_without_the_takeover_the_row_is_a_mismatch(tmp_path):
    _write(tmp_path, RES, "1919-20,1,b,3,2,1,0,4,2,5,,\n1919-20,2,c,3,0,1,2,2,4,1,,\n", [])
    d = pack_ready.division_report(tmp_path, "1919-20", "_second", "c")
    assert d["mismatches"] and d["exception_notes"] == []


def test_takeover_of_another_season_or_competition_does_nothing(tmp_path):
    _write(tmp_path, RES, "1919-20,1,b,3,2,1,0,4,2,5,,\n1919-20,2,c,3,0,1,2,2,4,1,,\n",
           [dict(TAKE, season="1920-21"), dict(TAKE, competition="other")])
    assert pack_ready.division_report(tmp_path, "1919-20", "_second", "c")["mismatches"]


def test_pinned_conflict_is_a_note_not_a_mismatch(tmp_path):
    table = "1919-20,1,b,3,2,1,0,4,2,5,,\n1919-20,2,c,3,0,1,2,2,4,1,,\n"  # printed table off by one goal for b and c
    _write(tmp_path, ",b,c,2,2,,\n,c,b,0,1,,\n,b,c,2,0,,\n", table, [])
    assert pack_ready.division_report(tmp_path, "1919-20", "_second", "c")["mismatches"]
    conflict = {"kind": "conflict", "season": "1919-20", "competition": "c", "clubs": ["b", "c"], "reason": "r",
                "sources": ["s"]}
    _write(tmp_path, ",b,c,2,2,,\n,c,b,0,1,,\n,b,c,2,0,,\n", table, [conflict])
    d = pack_ready.division_report(tmp_path, "1919-20", "_second", "c")
    assert d["mismatches"] == [] and any("conflict kept" in n for n in d["exception_notes"])


def test_unpinned_club_still_a_mismatch(tmp_path):
    table = "1919-20,1,b,3,2,1,0,4,2,5,,\n1919-20,2,c,3,0,1,2,2,4,1,,\n"
    conflict = {"kind": "conflict", "season": "1919-20", "competition": "c", "clubs": ["b"], "reason": "r", "sources": ["s"]}
    _write(tmp_path, ",b,c,2,2,,\n,c,b,0,1,,\n,b,c,2,0,,\n", table, [conflict])
    d = pack_ready.division_report(tmp_path, "1919-20", "_second", "c")
    assert len(d["mismatches"]) == 1 and d["mismatches"][0].startswith("c ")


def test_thirds_are_leagues_from_the_season_json():
    sj = {"editions": [{"competition": "football-league"}, {"competition": "football-league-second"},
                       {"competition": "football-league-third-north"}, {"competition": "football-league-third-south"}]}
    assert pack_ready.divisions_of("1921-22", sj)[2:] == [("football-league-third-north", "_third_north"),
                                                         ("football-league-third-south", "_third_south")]
    sj1 = {"editions": [{"competition": "football-league"}, {"competition": "football-league-second"},
                        {"competition": "football-league-third"}]}
    assert pack_ready.divisions_of("1920-21", sj1)[2] == ("football-league-third", "_third")


def test_exceptions_file_entries_are_complete():
    data = json.loads((DATA / "table_exceptions.json").read_text(encoding="utf-8"))
    # R-579: later packs append their own printed conflicts, so the R-571 four are a lower bound
    assert {(e["season"], e["competition"]) for e in data} >= {
        ("1919-20", "football-league-second"), ("1921-22", "football-league-third-north"),
        ("1922-23", "football-league-third-south"), ("1924-25", "football-league-second"),
        ("1926-27", "football-league-second"), ("1926-27", "football-league-third-north"),
        ("1930-31", "football-league-third-north")}
    for e in data:
        assert e["kind"] in ("takeover", "conflict") and e["clubs"] and e["reason"] and e["sources"]
        if e["kind"] == "takeover":
            assert e["from"] in e["clubs"] and e["into"] in e["clubs"]


@pytest.mark.parametrize("season", ["1919-20", "1920-21", "1921-22", "1922-23", "1923-24", "1924-25"])
def test_pack_d_seasons_have_no_table_blocker(season):
    rep = pack_ready.season_report(season, STAGING, CORE_ROOT)
    bad = [b for b in rep["blockers"] if "table" in b or "results" in b]
    assert bad == []


def test_pinned_conflicts_show_up_as_notes():
    notes = pack_ready.season_report("1924-25", STAGING, CORE_ROOT)["notes"]
    assert any("fulham" in n and "conflict" in n for n in notes)
    notes = pack_ready.season_report("1919-20", STAGING, CORE_ROOT)["notes"]
    assert any("takeover" in n for n in notes)
