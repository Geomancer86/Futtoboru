"""R-410: `--pack-ready` for 1893-94..1897-98 (members from season.json, reference tables checked in code)."""
import csv
import json
import sys
from pathlib import Path

import pytest

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import pack_ready  # noqa: E402

DATA = HERE.parent.parent / "docs" / "data"
CORE_ROOT = HERE.parent.parent / "futtoboru-core" / "src" / "main" / "resources" / "gamedata"
NEW = ["1893-94", "1894-95", "1895-96", "1896-97", "1897-98"]


def test_seasons_cover_1889_to_1915():
    assert pack_ready.SEASONS[0] == "1889-90" and pack_ready.SEASONS[-1] == "1914-15" and len(pack_ready.SEASONS) == 26
    assert pack_ready.SEASONS[15:17] == ["1904-05", "1905-06"] and pack_ready.SEASONS[-2] == "1913-14"
    assert len(set(pack_ready.SEASONS)) == 26
    for a, b in zip(pack_ready.SEASONS, pack_ready.SEASONS[1:]):  # consecutive seasons, e.g. 1899-1900 then 1900-01
        assert int(b[:4]) == int(a[:4]) + 1
    assert pack_ready.SEASONS[8] == "1897-98" and pack_ready.SEASONS[9:11] == ["1898-99", "1899-1900"]


@pytest.mark.parametrize("season", pack_ready.SEASONS[4:])
def test_two_leagues_by_default_from_1892_without_a_season_json(season):
    assert pack_ready.divisions_of(season, None) == [("football-league", "_first"), ("football-league-second", "_second")]
    assert pack_ready.divisions_of("1891-92", None) == [("football-league", "")]


def test_divisions_come_from_the_season_json_editions():
    two = {"editions": [{"competition": "football-league"}, {"competition": "football-league-second"}]}
    assert pack_ready.divisions_of("1895-96", two) == [("football-league", "_first"), ("football-league-second", "_second")]
    assert pack_ready.divisions_of("1889-90", {"editions": [{"competition": "football-league"}]}) == [("football-league", "")]
    assert pack_ready.divisions_of("1892-93", None)[1] == ("football-league-second", "_second")  # fallback dict
    assert pack_ready.divisions_of("1889-90", None) == [("football-league", "")]


def test_table_problems_catch_bad_sums():
    a = dict(club_id="a", played="2", won="1", drawn="0", lost="1", gf="3", ga="2", points="2", note="")
    b = dict(club_id="b", played="2", won="1", drawn="0", lost="1", gf="2", ga="3", points="2", note="")
    assert pack_ready.table_problems([a, b]) == []
    assert pack_ready.table_problems([a, dict(b, lost="0")]) == ["b played 2 != W+D+L 1"]
    assert pack_ready.table_problems([a, dict(b, points="1")]) == ["b points 1 != 2W+D 2"]
    assert pack_ready.table_problems([a, dict(b, points="1", note="2 points deducted")]) == []
    assert pack_ready.table_problems([a, dict(b, ga="4")]) == ["goals for and against do not total the same"]


def _rows(path):
    with path.open(encoding="utf-8", newline="") as f:
        return list(csv.DictReader(f))


@pytest.mark.parametrize("season", NEW)
def test_reference_tables_add_up_and_match_the_staged_editions(season):
    sj = json.loads((DATA / "staging" / "seasons" / season / "season.json").read_text(encoding="utf-8"))
    eds = {e["competition"]: e for e in sj["editions"]}
    for comp, suffix in pack_ready.divisions_of(season, sj):
        rows = _rows(DATA / f"league_table_{season}{suffix}.csv")
        assert pack_ready.table_problems(rows) == []
        assert sorted(r["club_id"] for r in rows) == sorted(eds[comp]["participants"])
        n = len(rows)
        assert {int(r["played"]) for r in rows} == {2 * (n - 1)}
        assert all(r["source"].startswith("SRC:https://") for r in rows)


@pytest.mark.parametrize("season", NEW)
def test_pack_ready_reads_members_and_flags_missing_results(season):
    rep = pack_ready.season_report(season, DATA / "staging", CORE_ROOT)
    assert len(rep["divisions"]) == 2 and all(len(d["members"]) >= 15 for d in rep["divisions"])
    assert all(d["table_rows"] and not d["table_problems"] for d in rep["divisions"])
    assert rep["facup_csv"] and rep["season_json"] and rep["history_json"]
    if not all(d["results"] for d in rep["divisions"]):  # R-409 writes the results; until then they are the blocker
        assert any("missing or empty" in b for b in rep["blockers"])
    assert not any("no league_table row" in b for b in rep["blockers"])


def test_members_fall_back_to_the_season_json_when_there_is_no_table(tmp_path):
    st = tmp_path / "data" / "staging"
    (st / "seasons" / "1893-94").mkdir(parents=True)
    sj = {"editions": [{"competition": "football-league", "participants": ["a", "b"]},
                       {"competition": "football-league-second", "participants": ["c", "d"]}]}
    (st / "seasons" / "1893-94" / "season.json").write_text(json.dumps(sj), encoding="utf-8")
    rep = pack_ready.season_report("1893-94", st, tmp_path / "core_root")
    assert rep["members"] == ["a", "b", "c", "d"]
    assert any("no league_table row" in b for b in rep["blockers"])


@pytest.mark.parametrize("season", NEW)
def test_facup_csv_shape(season):
    rows = _rows(DATA / f"facup_{season}.csv")
    # 1894-95: Barnsley St Peter's v Liverpool (2-1) was declared void and replayed; only the replay (R1R) is listed
    assert sum(r["round"] in ("R1", "R1R") for r in rows if r["round"] == "R1" or r["home_id"] == "liverpool") >= 16
    assert sum(r["round"] == "F" for r in rows) == 1 and sum(r["round"] == "SF" for r in rows) == 2
    # qualifying rows (R-435) may be walkovers with blank goals (as in the 1888-93 files)
    assert all(
        (r["home_goals"].isdigit() and r["away_goals"].isdigit())
        or (r["round"].startswith("Q") and r["home_goals"] == "" and r["away_goals"] == "")
        for r in rows
    )


PACK_B = ["1898-99", "1899-1900"]


@pytest.mark.parametrize("season", PACK_B)
@pytest.mark.parametrize("suffix", ["_first", "_second"])
def test_pack_b_results_reproduce_the_reference_table(season, suffix):
    """R-501: 1898-1900 results CSVs (Wikipedia grids) rebuild every printed table row exactly."""
    table = _rows(DATA / f"league_table_{season}{suffix}.csv")
    results = _rows(DATA / f"results_{season}{suffix}.csv")
    assert pack_ready.table_problems(table) == []
    assert len(table) == 18 and len(results) == 18 * 17
    assert len({(r["home_id"], r["away_id"]) for r in results}) == len(results)  # each fixture once
    calc = pack_ready.table_from_results(results)
    for r in table:
        want = [int(r[k]) for k in ("played", "won", "drawn", "lost", "gf", "ga", "points")]
        assert calc[r["club_id"]] == want, r["club_id"]
    assert [int(r["pos"]) for r in table] == list(range(1, 19))
    assert all(r["source"].startswith("SRC:https://") for r in results + table)


@pytest.mark.parametrize("season", PACK_B)
def test_pack_b_report_has_no_results_or_table_blocker(season):
    rep = pack_ready.season_report(season, DATA / "staging", CORE_ROOT)
    assert len(rep["divisions"]) == 2
    assert all(d["table_rows"] and d["results"] == 306 and not d["mismatches"] and not d["table_problems"]
               for d in rep["divisions"])
    assert not any("missing or empty" in b or "reproduce" in b or "add up" in b for b in rep["blockers"])
    assert rep["facup_csv"]


@pytest.mark.parametrize("season", PACK_B)
def test_pack_b_facup_csv_shape(season):
    rows = _rows(DATA / f"facup_{season}.csv")
    rounds = [r["round"] for r in rows]
    assert rounds.count("F") == 1 and rounds.count("SF") == 2 and rounds.count("R3") == 4
    assert sum(r == "R1" for r in rounds) == 16 and sum(r == "R2" for r in rounds) == 8
    assert all(r["home_goals"].isdigit() and r["away_goals"].isdigit() for r in rows)
    final = next(r for r in rows if r["round"] == "F")
    assert final["attendance"].isdigit() and final["venue"] == "Crystal Palace"


@pytest.mark.parametrize("suffix", ["_first", "_second"])
def test_1905_06_twenty_clubs_reproduce_the_reference_table(suffix):
    """R-533: both divisions grew to 20 clubs (38 matches each, 380 fixtures); the results rebuild the printed table."""
    table = _rows(DATA / f"league_table_1905-06{suffix}.csv")
    results = _rows(DATA / f"results_1905-06{suffix}.csv")
    assert pack_ready.table_problems(table) == []
    assert len(table) == 20 and len(results) == 20 * 19
    assert len({(r["home_id"], r["away_id"]) for r in results}) == len(results)
    calc = pack_ready.table_from_results(results)
    for r in table:
        want = [int(r[k]) for k in ("played", "won", "drawn", "lost", "gf", "ga", "points")]
        assert calc[r["club_id"]] == want, r["club_id"]
        assert want[0] == 38
    assert [int(r["pos"]) for r in table] == list(range(1, 21))
    dated = [r["date"] for r in results if r["date"]]
    assert dated and all("1905-09-02" <= d <= "1906-04-30" for d in dated)


def test_1905_06_facup_has_thirty_two_first_round_ties():
    rows = _rows(DATA / "facup_1905-06.csv")
    rounds = [r["round"] for r in rows]
    for rnd, n in (("R1", 32), ("R2", 16), ("R3", 8), ("R4", 4), ("SF", 2), ("F", 1)):
        assert rounds.count(rnd) == n, rnd
    assert all(r["home_goals"].isdigit() and r["away_goals"].isdigit() for r in rows)
    final = next(r for r in rows if r["round"] == "F")
    assert final["attendance"] == "75609" and final["date"] == "1906-04-21"


def test_a_season_with_no_table_says_so(tmp_path):
    rep = pack_ready.season_report("1914-15", tmp_path / "data" / "staging", tmp_path / "core_root")
    assert all(pack_ready._table_state(d) == "not staged yet" for d in rep["divisions"])
    assert any("no league_table row" in b for b in rep["blockers"])


@pytest.mark.parametrize("season", ["1910-11", "1911-12"])
@pytest.mark.parametrize("suffix", ["_first", "_second"])
def test_r538_twenty_clubs_reproduce_the_reference_table(season, suffix):
    """R-538: 1910-11 and 1911-12, 20 clubs per division; the 380 results rebuild every printed table row."""
    table = _rows(DATA / f"league_table_{season}{suffix}.csv")
    results = _rows(DATA / f"results_{season}{suffix}.csv")
    assert pack_ready.table_problems(table) == []
    assert len(table) == 20 and len(results) == 20 * 19
    assert len({(r["home_id"], r["away_id"]) for r in results}) == len(results)
    calc = pack_ready.table_from_results(results)
    for r in table:
        want = [int(r[k]) for k in ("played", "won", "drawn", "lost", "gf", "ga", "points")]
        assert calc[r["club_id"]] == want, r["club_id"]
    y1 = int(season[:4])
    dated = [r["date"] for r in results if r["date"]]
    assert dated and all(f"{y1}-09-01" <= d <= f"{y1 + 1}-04-30" for d in dated)


@pytest.mark.parametrize("season", ["1910-11", "1911-12"])
def test_r538_facup_progression_is_exact(season):
    rows = _rows(DATA / f"facup_{season}.csv")
    base = ["R1", "R2", "R3", "R4", "SF", "F"]
    sizes = dict(zip(base, (32, 16, 8, 4, 2, 1)))
    prev_winners = None
    for rnd in base:
        ties = {}
        for r in rows:
            if r["round"] in (rnd, rnd + "R"):
                ties.setdefault(frozenset((r["home_id"], r["away_id"])), []).append(r)
        assert len(ties) == sizes[rnd], rnd
        clubs = set().union(*ties)
        if prev_winners is not None:
            assert clubs == prev_winners, rnd
        winners = set()
        for t in ties.values():
            last = t[-1]
            hg, ag = int(last["home_goals"]), int(last["away_goals"])
            assert hg != ag, (rnd, last["home_id"])
            winners.add(last["home_id"] if hg > ag else last["away_id"])
        prev_winners = winners
    assert all(r["home_goals"].isdigit() and r["away_goals"].isdigit() for r in rows)


@pytest.mark.parametrize("suffix", ["_first", "_second"])
def test_r541_1914_15_twenty_clubs_reproduce_the_reference_table(suffix):
    """R-541: 1914-15, 20 clubs per division; the 380 results rebuild every printed table row."""
    table = _rows(DATA / f"league_table_1914-15{suffix}.csv")
    results = _rows(DATA / f"results_1914-15{suffix}.csv")
    assert pack_ready.table_problems(table) == []
    assert len(table) == 20 and len(results) == 20 * 19
    assert len({(r["home_id"], r["away_id"]) for r in results}) == len(results)
    calc = pack_ready.table_from_results(results)
    for r in table:
        want = [int(r[k]) for k in ("played", "won", "drawn", "lost", "gf", "ga", "points")]
        assert calc[r["club_id"]] == want, r["club_id"]
    dated = [r["date"] for r in results if r["date"]]
    assert dated and all("1914-09-01" <= d <= "1915-04-30" for d in dated)


def test_r541_1914_15_facup_progression_is_exact():
    rows = _rows(DATA / "facup_1914-15.csv")
    base = ["R1", "R2", "R3", "R4", "SF", "F"]
    sizes = dict(zip(base, (32, 16, 8, 4, 2, 1)))
    prev_winners = None
    for rnd in base:
        ties = {}
        for r in rows:
            if r["round"] in (rnd, rnd + "R"):
                ties.setdefault(frozenset((r["home_id"], r["away_id"])), []).append(r)
        assert len(ties) == sizes[rnd], rnd
        clubs = set().union(*ties)
        if prev_winners is not None:
            assert clubs == prev_winners, rnd
        winners = set()
        for t in ties.values():
            last = t[-1]
            hg, ag = int(last["home_goals"]), int(last["away_goals"])
            assert hg != ag, (rnd, last["home_id"])
            winners.add(last["home_id"] if hg > ag else last["away_id"])
        prev_winners = winners
    assert prev_winners == {"sheffield-united"}
