"""RAT-E2b: validator rules for the rating evidence files (evidence_rules.py)."""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import evidence_rules as er  # noqa: E402

GAMES = {("1892-93", "everton"): 30}


def row(**kw):
    base = {"person": "a-man-1865", "season": "1892-93", "club": "everton", "leagueApps": 20, "leagueGoals": 3,
            "cupApps": 1, "caps": None, "honours": None, "captain": False, "notes": "", "source": ["x"]}
    base.update(kw)
    return ("evidence_R-702.json", base)


def run(*rows):
    return er.check_rows(list(rows), GAMES)


def test_clean_rows_are_quiet():
    assert run(row(), row(season="1893-94", club="liverpool", caps=1), row(person="b-1860", caps=2)) == ([], [])


def test_league_apps_over_club_games_warns():
    errors, warnings = run(row(leagueApps=31))
    assert errors == [] and len(warnings) == 1 and "31" in warnings[0] and "30" in warnings[0]


def test_league_apps_equal_to_games_and_unknown_club_are_quiet():
    assert run(row(leagueApps=30), row(club="liverpool", leagueApps=99)) == ([], [])


def test_caps_falling_between_seasons_is_an_error():
    errors, _w = run(row(caps=5), row(season="1893-94", caps=3))
    assert len(errors) == 1 and "caps fall" in errors[0]


def test_caps_flat_or_rising_or_with_a_null_gap_is_quiet():
    assert run(row(caps=3), row(season="1893-94", caps=None), row(season="1894-95", caps=3)) == ([], [])


def test_bad_count_type_is_an_error():
    errors, _w = run(row(leagueApps="12"), row(person="c-1860", caps=-1))
    assert len(errors) == 2


def test_zero_beside_unknown_note_warns():
    _e, warnings = run(row(leagueApps=None, cupApps=0, notes="Page prints 25 appearances, competition not split (not entered)."))
    assert any("`cupApps` is 0" in w for w in warnings)


def test_goals_zero_with_apps_null_warns_and_apps_present_is_quiet():
    assert run(row(leagueApps=None, leagueGoals=0))[1]
    assert run(row(leagueApps=5, leagueGoals=0)) == ([], [])


def test_null_in_one_file_and_zero_in_another_warns():
    _e, warnings = run(row(leagueGoals=None), ("evidence_R-726.json", row(leagueGoals=0)[1]))
    assert any("null in one evidence row and 0 in another" in w for w in warnings)


def test_row_without_the_key_is_not_a_null():
    caps_only = ("evidence_R-715.json", {"person": "a-man-1865", "season": "1892-93", "club": "everton", "caps": 2})
    assert run(row(leagueGoals=0, cupApps=0), caps_only) == ([], [])


def test_files_are_read_and_honours_only_file_skipped(tmp_path):
    staging = tmp_path / "staging"
    (staging / "proposed").mkdir(parents=True)
    (staging / "proposed" / "evidence_R-702.json").write_text(json.dumps([row()[1]]), encoding="utf-8")
    (staging / "proposed" / "evidence_R-715.json").write_text(
        json.dumps([{"person": "z", "season": "1892-93", "club": "everton", "honours": []}]), encoding="utf-8")
    (tmp_path / "league_table_1892-93_first.csv").write_text(
        "season,pos,club_id,played\n1892-93,1,everton,10\n", encoding="utf-8")
    errors, warnings = er.check(staging)
    assert errors == [] and len(warnings) == 1 and "10" in warnings[0]


def test_the_shipped_evidence_has_no_errors():
    assert er.check(HERE.parents[1] / "docs" / "data" / "staging")[0] == []
