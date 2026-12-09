"""R-410: `--pack-ready` for 1893-94..1897-98 (members from season.json, reference tables checked in code)."""
import csv
import json
import re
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
    assert pack_ready.SEASONS[0] == "1889-90" and pack_ready.SEASONS[-1] == "1938-39" and len(pack_ready.SEASONS) == 50  # R-563: Pack D, R-574: Pack E
    assert pack_ready.SEASONS[15:17] == ["1904-05", "1905-06"] and pack_ready.SEASONS[25] == "1914-15"
    assert len(set(pack_ready.SEASONS)) == 50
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


SCOT_TABLES = {
    "1905-06": """celtic 24 1 5 76 19
heart-of-midlothian 18 7 5 64 27
airdrieonians 15 8 7 53 31
rangers 15 7 8 58 48
partick-thistle 15 6 9 44 40
third-lanark 16 2 12 62 38
dundee 11 12 7 40 33
st-mirren 13 5 12 41 37
greenock-morton 10 6 14 35 54
motherwell 9 8 13 50 64
hibernian 10 5 15 35 40
aberdeen 8 8 14 37 49
falkirk 9 5 16 53 69
port-glasgow-athletic 6 8 16 38 68
kilmarnock 8 4 18 46 68
queens-park 5 4 21 41 88""",
    "1906-07": """celtic 23 9 2 80 30
dundee 18 12 4 53 26
rangers 19 7 8 69 33
airdrieonians 18 6 10 59 44
falkirk 17 7 10 73 58
third-lanark 15 9 10 57 48
st-mirren 12 13 9 50 44
clyde 15 6 13 47 52
heart-of-midlothian 11 13 10 46 43
motherwell 12 9 13 45 48
hibernian 10 10 14 40 49
aberdeen 10 10 14 48 55
greenock-morton 11 6 17 41 50
partick-thistle 9 8 17 40 60
queens-park 9 6 19 51 66
port-glasgow-athletic 7 7 20 30 67
kilmarnock 8 5 21 40 72
hamilton-academical 8 5 21 40 64""",
}


@pytest.mark.parametrize("season", ["1905-06", "1906-07"])
def test_r541_scottish_division_one_grid_reproduces_the_printed_table(season):
    """R-541: every club's W D L GF GA from the grid equals the printed row; the one known gap is 1905-06 Aberdeen/Falkirk."""
    results = _rows(DATA / f"scottish_results_{season}.csv")
    table = SCOT_TABLES[season]
    n = len(table.splitlines())
    assert len(results) == n * (n - 1)
    assert len({(r["home_id"], r["away_id"]) for r in results}) == len(results)
    calc = pack_ready.table_from_results(results)
    gap = []
    for line in table.splitlines():
        club, w, d, lo, gf, ga = line.split()
        want = [2 * (n - 1), int(w), int(d), int(lo), int(gf), int(ga), 2 * int(w) + int(d)]
        if calc[club] != want:
            gap.append(club)
            assert calc[club][:4] == want[:4] and calc[club][4] == want[4] - 1 and calc[club][5] == want[5] - 1, club
    assert gap == (["aberdeen", "falkirk"] if season == "1905-06" else [])
    dated = [r["date"] for r in results if r["date"]]
    y1 = int(season[:4])
    assert dated and all(f"{y1}-08-01" <= d <= f"{y1 + 1}-05-31" for d in dated)


@pytest.mark.parametrize("season,winner", [("1905-06", "heart-of-midlothian"), ("1906-07", "celtic")])
def test_r541_scottish_cup_progression_is_exact(season, winner):
    rows = _rows(DATA / f"scottishcup_{season}.csv")
    prev = None
    for rnd, size in (("R1", 16), ("R2", 8), ("QF", 4), ("SF", 2), ("F", 1)):
        ties = {}
        for r in rows:
            code = r["round"]
            base = "F" if code == "F" else code.split("r")[0]
            if base == rnd:
                ties.setdefault(frozenset((r["home_id"], r["away_id"])), []).append(r)
        assert len(ties) == size, rnd
        clubs = set().union(*ties)
        if prev is not None:
            assert clubs == prev, rnd
        winners = set()
        for t in ties.values():
            last = t[-1]
            hg, ag = int(last["home_goals"]), int(last["away_goals"])
            assert hg != ag, (rnd, last["home_id"])
            winners.add(last["home_id"] if hg > ag else last["away_id"])
        prev = winners
    assert prev == {winner}


# ---- R-544: Scottish League Division One and Scottish Cup 1910-11 to 1912-13 ----
SCOT_TABLES_544 = {
    "1910-11": """rangers 23 6 5 90 34
aberdeen 19 10 5 53 28
falkirk 17 10 7 65 42
partick-thistle 17 8 9 50 41
celtic 15 11 8 48 18
dundee 18 5 11 54 42
third-lanark 16 7 11 59 53
clyde 14 11 9 45 36
hibernian 15 6 13 44 48
kilmarnock 12 10 12 42 45
airdrieonians 12 9 13 49 53
st-mirren 12 7 15 46 57
greenock-morton 9 11 14 49 51
heart-of-midlothian 8 8 18 42 59
raith-rovers 7 10 17 36 55
hamilton-academical 8 5 21 31 60
motherwell 8 4 22 37 66
queens-park 5 4 25 28 80""",
    "1911-12": """rangers 24 3 7 86 34
celtic 17 11 6 58 33
clyde 19 4 11 56 32
heart-of-midlothian 16 8 10 54 40
partick-thistle 16 8 10 47 40
greenock-morton 14 9 11 44 44
falkirk 15 6 13 46 43
dundee 13 9 12 52 41
aberdeen 14 7 13 44 44
airdrieonians 12 8 14 40 41
third-lanark 12 7 15 40 57
hamilton-academical 11 8 15 32 44
hibernian 12 5 17 44 47
motherwell 11 5 18 34 44
raith-rovers 9 9 16 39 59
kilmarnock 11 4 19 38 60
queens-park 8 9 17 29 53
st-mirren 7 10 17 32 59""",
    "1912-13": """rangers 24 5 5 76 41
celtic 22 5 7 53 28
heart-of-midlothian 17 7 10 71 43
airdrieonians 15 11 8 64 46
falkirk 14 12 8 56 38
hibernian 16 5 13 63 54
motherwell 12 13 9 47 39
aberdeen 14 9 11 47 40
clyde 13 9 12 41 44
hamilton-academical 12 8 14 44 47
kilmarnock 10 11 13 37 54
st-mirren 10 10 14 50 60
dundee 8 13 13 33 46
greenock-morton 11 7 16 50 59
third-lanark 8 12 14 31 41
raith-rovers 8 10 16 46 60
partick-thistle 10 4 20 40 55
queens-park 5 3 26 34 88""",
}


@pytest.mark.parametrize("season", ["1910-11", "1911-12", "1912-13"])
def test_r544_scottish_division_one_grid_reproduces_the_printed_table(season):
    """R-544: every club's W D L GF GA from the grid equals the printed row. R-551: Falkirk GA 43 decided (RSSSF
    prints 17 + 26 and the grid gives 43), so the table has no gap."""
    results = _rows(DATA / f"scottish_results_{season}.csv")
    table = SCOT_TABLES_544[season]
    n = len(table.splitlines())
    assert n == 18 and len(results) == n * (n - 1)
    assert len({(r["home_id"], r["away_id"]) for r in results}) == len(results)
    calc = pack_ready.table_from_results(results)
    gaps = {}
    for line in table.splitlines():
        club, w, d, lo, gf, ga = line.split()
        want = [2 * (n - 1), int(w), int(d), int(lo), int(gf), int(ga), 2 * int(w) + int(d)]
        if calc[club] != want:
            gaps[club] = [c - x for c, x in zip(calc[club], want)]
    assert gaps == {}
    assert sum(int(r["home_goals"]) + int(r["away_goals"]) for r in results) == sum(
        int(line.split()[4]) for line in table.splitlines())
    dated = [r["date"] for r in results if r["date"]]
    y1 = int(season[:4])
    assert len(dated) > 80 and all(f"{y1}-08-01" <= d <= f"{y1 + 1}-05-31" for d in dated)


def _cup_ties_544(season):
    ties = {}
    for r in _rows(DATA / f"scottishcup_{season}.csv"):
        code = r["round"]
        base = "F" if code in ("F", "Fr") else code.split("r")[0]
        ties.setdefault(base, {}).setdefault(frozenset((r["home_id"], r["away_id"])), []).append(r)
    return ties


def _winner_544(tie):
    last = tie[-1]
    hg, ag = int(last["home_goals"]), int(last["away_goals"])
    assert hg != ag, last
    return last["home_id"] if hg > ag else last["away_id"]


@pytest.mark.parametrize("season,sizes,winner", [
    ("1910-11", {"R1": 16, "R2": 8, "QF": 4, "SF": 2, "F": 1}, "celtic"),
    ("1911-12", {"R1": 16, "R2": 8, "QF": 4, "SF": 2, "F": 1}, "celtic"),
    ("1912-13", {"R1": 2, "R2": 16, "R3": 8, "QF": 4, "SF": 2, "F": 1}, "falkirk"),
])
def test_r544_scottish_cup_progression_is_exact(season, sizes, winner):
    ties = _cup_ties_544(season)
    assert {k: len(v) for k, v in ties.items()} == sizes
    prev = None
    for rnd, size in sizes.items():
        clubs = set().union(*ties[rnd])
        assert len(clubs) == 2 * size, rnd
        if prev is not None:
            # every earlier winner plays here; in 1912-13 round 2 the 14 other clubs join (byes)
            assert prev <= clubs, rnd
            if not (season == "1912-13" and rnd == "R2"):
                assert prev == clubs, rnd
        prev = {_winner_544(t) for t in ties[rnd].values()}
    assert prev == {winner}


DIV2_544 = {  # printed Division Two tables: club W D L GF GA Pts; games per club
    "1910-11": ("dumbarton 15 1 6 52 30 31|ayr-united 12 3 7 54 36 27|albion-rovers 10 5 7 26 21 25|leith-athletic 9 6 7 42 43 24|"
                "cowdenbeath 9 5 8 31 27 23|st-bernards 10 2 10 36 41 22|east-stirlingshire 7 6 9 28 34 20|abercorn 9 1 12 39 50 19|"
                "arthurlie 7 5 10 26 33 19|dundee-hibernian 7 5 10 29 36 19|port-glasgow-athletic 8 3 11 27 32 19|vale-of-leven 4 8 10 21 28 16", 22),
    "1911-12": ("ayr-united 16 3 3 54 24 35|abercorn 13 4 5 43 22 30|dumbarton 13 1 8 47 31 27|cowdenbeath 12 2 8 39 31 26|"
                "st-johnstone 10 4 8 29 27 24|st-bernards 9 5 8 38 36 23|leith-athletic 9 4 9 31 34 22|arthurlie 7 5 10 30 30 19|"
                "east-stirlingshire 7 3 12 21 31 17|dundee-hibernian 5 5 12 21 41 15|vale-of-leven 6 1 15 26 50 13|albion-rovers 6 1 15 19 41 13", 22),
    "1912-13": ("ayr-united 13 8 5 45 19 34|dunfermline-athletic 13 7 6 45 27 33|east-stirlingshire 12 8 6 43 27 32|abercorn 12 7 7 33 31 31|"
                "cowdenbeath 12 6 8 36 27 30|dumbarton 12 5 9 38 30 29|st-bernards 12 3 11 36 34 27|johnstone 9 6 11 31 43 24|"
                "albion-rovers 10 3 13 38 40 23|dundee-hibernian 6 10 10 34 43 22|st-johnstone 7 7 12 29 38 21|vale-of-leven 8 5 13 28 44 21|"
                "arthurlie 7 5 14 37 49 19|leith-athletic 5 8 13 26 47 18", 26),
}


@pytest.mark.parametrize("season", list(DIV2_544))
def test_r544_scottish_division_two_tables_as_printed_are_consistent(season):
    text, games = DIV2_544[season]
    rows = [line.split() for line in text.split("|")]
    for club, w, d, lo, gf, ga, pts in rows:
        assert int(w) + int(d) + int(lo) == games, club
        assert 2 * int(w) + int(d) == int(pts), club
    assert sum(int(r[4]) for r in rows) == sum(int(r[5]) for r in rows)
    assert sum(int(r[1]) for r in rows) == sum(int(r[3]) for r in rows)


SCOT_TABLES_R546 = {
    "1913-14": """celtic 30 5 3 81 14
rangers 27 5 6 79 31
heart-of-midlothian 23 8 7 70 29
greenock-morton 26 2 10 76 51
falkirk 20 9 9 69 51
airdrieonians 18 12 8 72 43
dundee 19 5 14 64 53
third-lanark 13 10 15 42 51
clyde 11 11 16 44 44
ayr-united 13 7 18 56 72
raith-rovers 13 6 19 56 57
kilmarnock 11 9 18 48 68
hibernian 12 6 20 58 75
aberdeen 10 10 18 38 55
partick-thistle 10 9 19 37 51
queens-park 10 9 19 52 84
motherwell 11 6 21 46 65
hamilton-academical 11 6 21 49 66
dumbarton 10 7 21 45 87
st-mirren 8 6 24 38 73""",
    "1914-15": """celtic 30 5 3 91 25
heart-of-midlothian 27 7 4 83 32
rangers 23 4 11 74 47
greenock-morton 18 12 8 74 48
ayr-united 20 8 10 55 40
falkirk 16 7 15 48 48
hamilton-academical 16 6 16 60 55
partick-thistle 15 8 15 56 58
st-mirren 14 8 16 56 65
airdrieonians 14 7 17 54 60
hibernian 12 11 15 59 66
kilmarnock 15 4 19 55 59
dumbarton 13 8 17 51 66
aberdeen 11 11 16 39 52
dundee 12 9 17 43 61
third-lanark 10 12 16 51 57
clyde 12 6 20 44 59
motherwell 10 10 18 49 66
raith-rovers 9 10 19 53 68
queens-park 4 5 29 27 90""",
}


@pytest.mark.parametrize("season", ["1913-14", "1914-15"])
def test_r546_scottish_division_one_grid_reproduces_the_printed_table(season):
    """R-546: 20 clubs, 380 matches; every club's W D L GF GA from the grid equals the printed row (no known gap)."""
    results = _rows(DATA / f"scottish_results_{season}.csv")
    table = SCOT_TABLES_R546[season]
    assert len(results) == 380 and len({(r["home_id"], r["away_id"]) for r in results}) == 380
    calc = pack_ready.table_from_results(results)
    assert len(table.splitlines()) == 20
    for line in table.splitlines():
        club, w, d, lo, gf, ga = line.split()
        assert calc[club] == [38, int(w), int(d), int(lo), int(gf), int(ga), 2 * int(w) + int(d)], club
    dated = [r["date"] for r in results if r["date"]]
    y1 = int(season[:4])
    if season == "1914-15":  # RSSSF dated list
        assert len(dated) == 380 and all(f"{y1}-08-01" <= d <= f"{y1 + 1}-05-31" for d in dated)
    else:  # Wikipedia grid prints no dates
        assert dated == []


def test_r546_scottish_cup_1913_14_last_rounds_and_no_1914_15_cup():
    rows = _rows(DATA / "scottishcup_1913-14.csv")
    qf = [r for r in rows if r["round"].startswith("QF")]
    assert [r["round"] for r in qf] == ["QF", "QF", "QF", "QF", "QFr", "QFr2"]
    sf_clubs = set().union(*[{r["home_id"], r["away_id"]} for r in rows if r["round"] == "SF"])
    assert {r["home_id"] for r in rows if r["round"] == "SF"} == {"celtic", "hibernian"}
    winners = set()
    for a, b in (("motherwell", "celtic"), ("st-mirren", "partick-thistle"), ("queens-park", "hibernian"), ("third-lanark", "stevenston-united")):
        t = [r for r in qf if {r["home_id"], r["away_id"]} == {a, b}]
        last = t[-1]
        hg, ag = int(last["home_goals"]), int(last["away_goals"])
        assert hg != ag
        winners.add(last["home_id"] if hg > ag else last["away_id"])
    assert winners == sf_clubs
    final = [r for r in rows if r["round"] in ("F", "Fr")]
    assert [(r["date"], r["home_goals"], r["away_goals"]) for r in final] == [("1914-04-11", "0", "0"), ("1914-04-16", "4", "1")]
    assert not (DATA / "scottishcup_1914-15.csv").exists()  # RSSSF: no Scottish Cup 1915-19


IRISH_TABLES_R546 = {
    "1905-06": "cliftonville 7 5 2 19 8;distillery 8 3 3 20 13;linfield 7 3 4 21 14;belfast-celtic 6 3 5 20 18;bohemians 5 2 7 17 20;"
               "shelbourne 5 2 7 16 18;st-columbs-hall-celtic 4 3 7 13 22;glentoran 2 3 9 13 26",
    "1906-07": "linfield 10 3 1 30 9;shelbourne 8 3 3 27 21;distillery 6 4 4 27 22;cliftonville 4 6 4 18 16;bohemians 4 5 5 19 22;"
               "belfast-celtic 4 3 7 18 25;glentoran 2 5 7 18 25;st-columbs-hall-celtic 2 3 9 11 28",
    "1907-08": "linfield 10 2 2 31 15;cliftonville 6 5 3 22 16;glentoran 7 3 4 27 23;shelbourne 6 2 6 22 17;distillery 6 2 6 21 21;"
               "belfast-celtic 6 1 7 21 20;st-columbs-hall-celtic 4 1 9 16 30;bohemians 2 2 10 13 31",
    "1908-09": "linfield 10 1 3 27 13;glentoran 8 3 3 29 22;shelbourne 7 0 7 20 20;distillery 6 1 7 22 19;bohemians 6 1 5 27 24;"
               "cliftonville 4 2 7 17 19;belfast-celtic 4 2 7 21 32;st-columbs-hall-celtic 4 0 10 12 26",
    "1909-10": "cliftonville 8 4 2 25 15;belfast-celtic 9 0 5 25 13;linfield 5 5 4 19 20;distillery 5 3 6 14 13;st-columbs-hall-celtic 4 5 5 19 21;"
               "glentoran 5 1 8 23 23;bohemians 4 3 7 20 31;shelbourne 2 7 5 15 24",
}


@pytest.mark.parametrize("season", list(IRISH_TABLES_R546))
def test_r546_irish_league_grid_reproduces_the_printed_table(season):
    """R-546: 8 clubs; every club's W D L GF GA from the grid equals the Wikipedia table (1908-09: Bohemians v Belfast Celtic and v Cliftonville not played)."""
    results = _rows(DATA / f"irish_results_{season}.csv")
    assert len(results) == (54 if season == "1908-09" else 56)
    assert len({(r["home_id"], r["away_id"]) for r in results}) == len(results)
    calc = pack_ready.table_from_results(results)
    for item in IRISH_TABLES_R546[season].split(";"):
        club, w, d, lo, gf, ga = item.split()
        played = {"1908-09": {"bohemians": 12, "cliftonville": 13, "belfast-celtic": 13}}.get(season, {}).get(club, 14)
        assert calc[club] == [played, int(w), int(d), int(lo), int(gf), int(ga), 2 * int(w) + int(d)], club
    if season == "1908-09":
        pairs = {(r["home_id"], r["away_id"]) for r in results}
        assert ("belfast-celtic", "bohemians") not in pairs and ("cliftonville", "bohemians") not in pairs


IRISH_CUP_R546 = {  # season: (winner, semi-finalists, rows)
    "1905-06": ("shelbourne", {"belfast-celtic", "bohemians", "shelbourne", "st-columbs-hall-celtic"}, 12),
    "1906-07": ("cliftonville", {"cliftonville", "linfield", "shelbourne", "belfast-celtic"}, 11),
    "1907-08": ("bohemians", {"bohemians", "belfast-celtic", "shelbourne", "distillery"}, 14),
    "1908-09": ("cliftonville", {"bohemians", "glentoran", "cliftonville", "distillery"}, 15),
    "1909-10": ("distillery", {"cliftonville", "bohemians", "distillery", "glentoran"}, 10),
}


@pytest.mark.parametrize("season", list(IRISH_CUP_R546))
def test_r546_irish_cup_progression(season):
    """R-546: the winner of each tie plays the next round (byes and walkovers aside); finals as staged."""
    winner, sf_clubs, n = IRISH_CUP_R546[season]
    rows = _rows(DATA / f"irishcup_{season}.csv")
    assert len(rows) == n
    order = ["R1", "R2", "QF", "SF", "F"]
    by = {}
    for r in rows:
        base = "F" if r["round"] in ("F", "Fr") else r["round"].split("r")[0]
        by.setdefault(base, {}).setdefault(frozenset((r["home_id"], r["away_id"])), []).append(r)
    won = {}
    for base, ties in by.items():
        w = set()
        for t in ties.values():
            last = t[-1]
            if last["home_goals"] == "":  # walkover: the winner is named in the source cell
                continue
            hg, ag = int(last["home_goals"]), int(last["away_goals"])
            assert hg != ag, (base, last["home_id"], last["away_id"])
            w.add(last["home_id"] if hg > ag else last["away_id"])
        won[base] = w
    present = [b for b in order if b in by]
    for i, a in enumerate(present[:-1]):
        nxt = set().union(*[c for b in present[i + 1:] for c in by[b]])  # a bye in a round puts a winner into a later one
        known_break = {"royal-irish-regiment"} if season == "1905-06" else set()  # the page lists Bohemians in the QF after their replay defeat
        assert won[a] - known_break <= nxt, (season, a, won[a] - nxt)
    assert set().union(*by["SF"]) == sf_clubs
    assert won["F"] == {winner}
    assert all(r["date"] for r in rows if r["round"] in ("F", "Fr"))


# ---- R-548 ----
# Irish League 1910-11 to 1914-15 (Wikipedia grids). Printed tables; two known breaks between the page's grid and its own table.
IRISH_TABLES_R548 = {
    "1910-11": "linfield 9 4 1 29 11;glentoran 10 2 2 39 12;belfast-celtic 5 5 4 21 19;cliftonville 5 4 5 16 22;st-columbs-hall-celtic 5 4 5 21 29;"
               "shelbourne 3 4 7 15 31;distillery 2 5 7 13 19;bohemians 1 4 9 14 25",
    "1911-12": "glentoran 11 2 1 45 13;distillery 9 3 2 32 14;belfast-celtic 7 6 1 21 11;linfield 6 4 4 25 16;st-columbs-hall-celtic 5 1 8 16 29;"
               "shelbourne 2 3 9 12 33;cliftonville 3 1 10 14 36;glenavon 2 2 10 17 30",
    "1912-13": "glentoran 12 2 4 37 16;distillery 11 2 5 34 17;linfield 9 5 4 29 23;glenavon 9 2 7 25 17;cliftonville 8 3 7 23 23;"
               "bohemians 8 2 8 31 28;belfast-celtic 7 4 7 24 26;shelbourne 7 4 7 20 23;st-columbs-hall-celtic 3 3 12 17 39;tritonville 2 1 15 27 55",
    "1913-14": "linfield 11 2 1 32 13;glentoran 8 3 3 32 18;belfast-celtic 8 1 5 19 18;distillery 6 4 4 14 12;shelbourne 6 2 6 16 10;"
               "glenavon 4 2 8 12 23;bohemians 2 2 10 19 36;cliftonville 3 0 11 15 29",
    "1914-15": "belfast-celtic 10 3 1 24 7;glentoran 9 3 2 27 10;linfield 6 5 3 27 18;distillery 7 1 6 23 16;shelbourne 6 3 5 17 12;"
               "glenavon 3 5 6 24 28;cliftonville 4 1 9 13 29;bohemians 0 1 13 10 45",
}
# grid-derived W D L GF GA where the page's grid and its own table disagree (the printed table is kept in the staged event)
IRISH_GRID_BREAKS_R548 = {
    "1911-12": {"shelbourne": [3, 3, 8, 12, 30], "cliftonville": [2, 1, 11, 14, 39]},
    "1914-15": {"glentoran": [6, 5, 3, 27, 18], "linfield": [9, 3, 2, 27, 10]},
}


@pytest.mark.parametrize("season", list(IRISH_TABLES_R548))
def test_r548_irish_league_grid_reproduces_the_printed_table(season):
    """R-548: every club's W D L GF GA from the grid equals the Wikipedia table, bar the two pinned breaks (1911-12 Shelbourne/Cliftonville, 1914-15 Glentoran/Linfield)."""
    results = _rows(DATA / f"irish_results_{season}.csv")
    n = len(IRISH_TABLES_R548[season].split(";"))
    assert len(results) == n * (n - 1)
    assert len({(r["home_id"], r["away_id"]) for r in results}) == len(results)
    calc = pack_ready.table_from_results(results)
    breaks = IRISH_GRID_BREAKS_R548.get(season, {})
    for item in IRISH_TABLES_R548[season].split(";"):
        club, w, d, lo, gf, ga = item.split()
        printed = [int(w), int(d), int(lo), int(gf), int(ga)]
        got = calc[club]
        assert got[0] == 2 * (n - 1), club
        if club in breaks:
            assert got[1:6] == breaks[club], club
            assert got[1:6] != printed
        else:
            assert got[1:6] == printed, club
            assert got[6] == 2 * int(w) + int(d)


IRISH_CUP_R548 = {  # season: (winner, semi-finalists, rows)
    "1910-11": ("shelbourne", {"bohemians", "cliftonville", "shelbourne", "st-columbs-hall-celtic"}, 15),
    "1912-13": ("linfield", {"glentoran", "belfast-celtic", "linfield", "tritonville"}, 15),
    "1913-14": ("glentoran", {"glentoran", "shelbourne", "linfield", "glenavon"}, 16),
    "1914-15": ("linfield", {"belfast-celtic", "shelbourne", "linfield", "distillery"}, 8),
}


@pytest.mark.parametrize("season", list(IRISH_CUP_R548))
def test_r548_irish_cup_progression(season):
    """R-548: the winner of each tie plays the next round (byes and walkovers aside); finals dated, crowds from the staged final events."""
    winner, sf_clubs, n = IRISH_CUP_R548[season]
    rows = _rows(DATA / f"irishcup_{season}.csv")
    assert len(rows) == n
    order = ["R1", "R2", "R3", "QF", "SF", "F"]
    by = {}
    for r in rows:
        base = "F" if r["round"] in ("F", "Fr") else r["round"].split("r")[0]
        by.setdefault(base, {}).setdefault(frozenset((r["home_id"], r["away_id"])), []).append(r)
    won = {}
    for base, ties in by.items():
        w = set()
        for t in ties.values():
            last = t[-1]
            if last["home_goals"] == "":  # walkover: the winner is named in the source cell
                assert "walkover advanced" in last["source"]
                name = last["source"].split("advanced: ")[1].split(";")[0]
                w.add({"Bohemians": "bohemians", "Derry Celtic": "st-columbs-hall-celtic"}[name])
                continue
            hg, ag = int(last["home_goals"]), int(last["away_goals"])
            assert hg != ag, (base, last["home_id"], last["away_id"])
            w.add(last["home_id"] if hg > ag else last["away_id"])
        won[base] = w
    present = [b for b in order if b in by]
    for i, a in enumerate(present[:-1]):
        nxt = set().union(*[c for b in present[i + 1:] for c in by[b]])  # a bye puts a winner into a later round
        assert won[a] <= nxt, (season, a, won[a] - nxt)
    assert set().union(*by["SF"]) == sf_clubs
    assert won["F"] == {winner}
    assert all(r["date"] for r in rows if r["round"] in ("F", "Fr"))


def test_r548_irish_cup_1910_11_final_and_1911_12_split():
    """R-548: 1910-11 final 0-0 then 2-1 replay; 1911-12 original cup unfinished (no final row), New Irish Cup final 20 Apr 1912."""
    rows = _rows(DATA / "irishcup_1910-11.csv")
    fin = [(r["round"], r["date"], r["home_goals"], r["away_goals"], r["attendance"]) for r in rows if r["round"] in ("F", "Fr")]
    assert fin == [("F", "1911-03-25", "0", "0", "16000"), ("Fr", "1911-04-15", "2", "1", "")]
    rows = _rows(DATA / "irishcup_1911-12.csv")
    assert not [r for r in rows if r["round"] == "F"]
    sf = [r for r in rows if r["round"] == "SF"]
    assert len(sf) == 2 and all(r["home_goals"] == "" and "not played" in r["source"] for r in sf)
    new = [r for r in rows if r["round"].startswith("N-")]
    assert len(new) == 7
    final = [r for r in new if r["round"] == "N-F"]
    assert [(r["date"], r["home_id"], r["away_id"], r["home_goals"], r["away_goals"]) for r in final] == [("1912-04-20", "belfast-celtic", "glentoran", "2", "0")]
    n_sf = {frozenset((r["home_id"], r["away_id"])) for r in new if r["round"] == "N-SF"}
    assert set().union(*n_sf) == {"belfast-celtic", "distillery", "glentoran", "cliftonville"}
    assert len([r for r in rows if r["round"] == "R2"]) == 5


def test_r551_decided_conflicts_are_in_the_files():
    """R-551: 1908-09 Partick 0-2 Motherwell (Statto), 1912-13 Second Hull GA 56 / Leicester GF 50 (RSSSF), Derby 1-1 Grimsby."""
    rows = _rows(DATA / "scottish_results_1908-09.csv")
    r = next(x for x in rows if x["home_id"] == "partick-thistle" and x["away_id"] == "motherwell")
    assert (r["home_goals"], r["away_goals"]) == ("0", "2")
    table = {x["club_id"]: x for x in _rows(DATA / "league_table_1912-13_second.csv")}
    assert table["hull-city"]["ga"] == "56" and table["leicester-fosse"]["gf"] == "50"
    assert sum(int(x["gf"]) for x in table.values()) == sum(int(x["ga"]) for x in table.values())
    d = next(x for x in _rows(DATA / "results_1914-15_second.csv") if x["home_id"] == "derby-county" and x["away_id"] == "grimsby-town")
    assert (d["home_goals"], d["away_goals"]) == ("1", "1") and "derived" not in d["source"]


# ---- R-563 ----
def test_r563_seasons_run_to_1924_25_and_the_war_seasons_are_marked():
    assert "1924-25" in pack_ready.SEASONS and pack_ready.SEASONS[25:30] == ["1914-15", "1915-16", "1916-17", "1917-18", "1918-19"]  # R-574: Pack E extends the list
    assert pack_ready.WARTIME == ["1915-16", "1916-17", "1917-18", "1918-19"]


def _wt():
    return _rows(DATA / "wartime_tables_1915-16.csv")


def _tournaments():
    out = {}
    for r in _wt():
        out.setdefault(r["tournament"], []).append(r)
    return out


def test_r563_wartime_tables_add_up():
    t = _tournaments()
    assert len(t) == 12 and {len(v) for v in t.values()} == {6, 7, 12, 14, 20}
    for k, rows in t.items():
        assert pack_ready.table_problems(rows) == [], k  # P = W+D+L, Pts = 2W+D, goals for = against
    assert t["lancashire-principal"][0]["club_id"] == "ardwick" and t["midland-principal"][0]["club_id"] == "nottingham-forest"
    assert t["london-principal"][0]["club_id"] == "chelsea" and t["south-western"][0]["club_id"] == "portsmouth"


def _grid(rows):
    st = {}
    for r in rows:
        h, a, x, y = r["home_id"], r["away_id"], int(r["home_goals"]), int(r["away_goals"])
        for c, f, g in ((h, x, y), (a, y, x)):
            s = st.setdefault(c, [0, 0, 0, 0, 0])
            s[3] += f
            s[4] += g
            s[0 if f > g else 1 if f == g else 2] += 1
    return st


def test_r563_scottish_grid_reproduces_the_printed_table():
    rows = _rows(DATA / "scottish_results_1915-16.csv")
    assert len(rows) == 379  # Morton v Hearts is blank on the page; both clubs have 37 games
    st = _grid(rows)
    for r in _tournaments()["scottish-league"]:
        assert st[r["club_id"]] == [int(r[k]) for k in ("won", "drawn", "lost", "gf", "ga")], r["club_id"]
    assert not [r for r in rows if r["home_id"] == "greenock-morton" and r["away_id"] == "heart-of-midlothian"]


def test_r563_belfast_district_grid_matches_except_two_noted_rows():
    rows = _rows(DATA / "irish_results_1915-16.csv")
    assert len(rows) == 30
    st = _grid(rows)
    off = []
    for r in _tournaments()["belfast-district"]:
        if st[r["club_id"]] != [int(r[k]) for k in ("won", "drawn", "lost", "gf", "ga")]:
            off.append(r["club_id"])
            assert "grid gives" in r["note"]
    assert sorted(off) == ["cliftonville", "glentoran"]


def _mini(tmp_path, season, editions, table=None, clubs=("a", "b")):
    """A throwaway staging + core layout for a wartime season."""
    st = tmp_path / "docs" / "data" / "staging"
    (st / "seasons" / season).mkdir(parents=True, exist_ok=True)
    core = tmp_path / "core" / "core"
    core.mkdir(parents=True, exist_ok=True)
    (core / "clubs.json").write_text(json.dumps([{"id": c} for c in clubs]), encoding="utf8")
    (st / "clubs.json").write_text("[]", encoding="utf8")
    (st / "seasons" / season / "season.json").write_text(json.dumps({"id": season, "editions": editions}), encoding="utf8")
    if table:
        (tmp_path / "docs" / "data" / f"wartime_tables_{season}.csv").write_text(table, encoding="utf8")
    return st, tmp_path / "core"


def test_r563_wartime_season_reports_its_editions_not_a_football_league_blocker(tmp_path):
    ed = [{"id": "x-1915-16", "competition": "x", "name": "X", "participants": ["a", "b"], "sources": []}]
    st, core_root = _mini(tmp_path, "1915-16", ed)
    rep = pack_ready.season_report("1915-16", st, core_root)
    assert rep["wartime"] and rep["blockers"] == []
    text = "\n".join(pack_ready.render(rep))
    assert "wartime season: 1 edition(s)" in text and "READY" in text


def test_r563_wartime_blockers_missing_editions_unknown_club_and_bad_table(tmp_path):
    st, core_root = _mini(tmp_path, "1916-17", [], clubs=("a",))
    rep = pack_ready.season_report("1916-17", st, core_root)
    assert "season.json has no wartime editions" in rep["blockers"]
    ed = [{"id": "x-1916-17", "competition": "x", "name": "X", "participants": ["a", "zzz"], "sources": []}]
    head = "season,tournament,pos,club_id,played,won,drawn,lost,gf,ga,points,note,source\n"
    st, core_root = _mini(tmp_path, "1916-17", ed, table=head + "1916-17,t,1,a,2,1,0,0,3,0,2,,\n1916-17,t,2,zzz,2,0,0,1,0,3,0,,\n",
                          clubs=("a",))
    rep = pack_ready.season_report("1916-17", st, core_root)
    assert any(b.startswith("clubs unknown to staging too: zzz") for b in rep["blockers"])
    assert any("does not add up" in b for b in rep["blockers"])  # played 2 != W+D+L 1


def test_r563_run_prints_the_wartime_report(tmp_path, capsys):
    ed = [{"id": "x-1915-16", "competition": "x", "name": "X", "participants": ["a", "b"], "sources": []}]
    st, core_root = _mini(tmp_path, "1915-16", ed)
    assert pack_ready.run("1915-16", st, core_root) == 0
    out = capsys.readouterr().out
    assert "== 1915-16: READY ==" in out and "1915-16 0 blockers" in out


# ---- R-568 ----
SCOT_TABLES_R568 = {  # printed Wikipedia Division One tables: club W D L GF GA (42 games)
    "1919-20": """rangers 31 9 2 106 25
celtic 29 10 3 89 31
motherwell 23 11 8 74 53
dundee 22 6 14 79 65
clydebank 20 8 14 79 65
greenock-morton 16 13 13 71 48
airdrieonians 17 10 15 57 43
third-lanark 16 11 15 56 62
kilmarnock 20 3 19 59 73
ayr-united 15 10 17 72 69
dumbarton 13 13 16 57 65
st-mirren 15 8 19 63 81
partick-thistle 13 12 17 51 62
queens-park 14 10 18 67 73
heart-of-midlothian 14 9 19 57 72
clyde 14 9 19 64 71
aberdeen 11 13 18 46 64
hibernian 13 7 22 60 79
raith-rovers 11 10 21 61 83
falkirk 10 11 21 45 74
hamilton-academical 11 7 24 56 86
albion-rovers 10 8 24 43 77""",
    "1920-21": """rangers 35 6 1 91 24
celtic 30 6 6 89 31
heart-of-midlothian 20 10 12 74 49
dundee 19 11 12 54 48
motherwell 19 10 13 75 51
partick-thistle 17 12 13 53 39
clyde 21 3 18 63 62
third-lanark 19 6 17 74 61
greenock-morton 15 14 13 66 58
airdrieonians 17 9 16 71 64
kilmarnock 17 8 17 62 68
aberdeen 14 14 14 53 54
hibernian 16 9 17 58 57
hamilton-academical 14 12 16 44 57
ayr-united 14 12 16 62 69
raith-rovers 16 5 21 54 58
falkirk 11 12 19 54 72
albion-rovers 11 12 19 57 68
queens-park 11 11 20 45 80
clydebank 7 14 21 47 72
dumbarton 10 4 28 41 89
st-mirren 7 4 31 43 92""",
    "1921-22": """celtic 27 13 2 83 20
rangers 28 10 4 83 26
raith-rovers 19 13 10 66 43
dundee 19 11 12 57 40
falkirk 16 17 9 48 38
partick-thistle 20 8 14 57 53
hibernian 16 14 12 55 44
st-mirren 17 12 13 71 61
third-lanark 17 12 13 58 52
clyde 16 12 14 60 51
albion-rovers 17 10 15 55 51
greenock-morton 16 10 16 58 57
motherwell 16 7 19 63 58
ayr-united 13 12 17 55 63
aberdeen 13 9 20 48 54
airdrieonians 12 11 19 46 56
kilmarnock 13 9 20 56 83
hamilton-academical 9 16 17 51 62
heart-of-midlothian 11 10 21 50 60
dumbarton 10 10 22 46 81
queens-park 9 10 23 38 82
clydebank 6 8 28 34 103""",
}
# Printed rows the grid does not reproduce: club -> (W, D, L, GF, GA) from the grid. The printed 1919-20 goals do not
# balance (GF 1412, GA 1421: Clydebank 79-65 against 78-54 in the grid, Kilmarnock GA 73 against 74); the printed 1920-21
# Celtic row (GF 89, GA 31) against 86-35 in the grid (printed GF 1330, GA 1323); in 1921-22 one cell (St Mirren 1-2 Raith
# Rovers, re-read in the raw wikitext) differs from the printed Raith (19 W 13 D, GF 66) and St Mirren (12 D 13 L, GA 61) rows.
SCOT_GRID_GAPS_R568 = {
    "1919-20": {"clydebank": (20, 8, 14, 78, 54), "kilmarnock": (20, 3, 19, 59, 74)},
    "1920-21": {"celtic": (30, 6, 6, 86, 35)},
    "1921-22": {"raith-rovers": (20, 12, 10, 67, 43), "st-mirren": (17, 11, 14, 71, 62)},
}


@pytest.mark.parametrize("season", list(SCOT_TABLES_R568))
def test_r568_scottish_division_one_grid_reproduces_the_printed_table(season):
    """R-568: 22 clubs, 462 matches; every printed row is rebuilt from the grid except the listed known gaps."""
    results = _rows(DATA / f"scottish_results_{season}.csv")
    assert len(results) == 462 and len({(r["home_id"], r["away_id"]) for r in results}) == 462
    calc = pack_ready.table_from_results(results)
    table = SCOT_TABLES_R568[season].splitlines()
    assert len(table) == 22 and set(calc) == {line.split()[0] for line in table}
    gaps = SCOT_GRID_GAPS_R568.get(season, {})
    for line in table:
        club, w, d, lo, gf, ga = line.split()
        assert int(w) + int(d) + int(lo) == 42
        if club in gaps:
            assert calc[club][1:6] == list(gaps[club]), club
        else:
            assert calc[club] == [42, int(w), int(d), int(lo), int(gf), int(ga), 2 * int(w) + int(d)], club
    y1 = int(season[:4])
    dated = [r["date"] for r in results if r["date"]]
    assert 80 <= len(dated) <= 84 and all(f"{y1}-08-01" <= d <= f"{y1 + 1}-05-31" for d in dated)


@pytest.mark.parametrize("season,champion,points", [("1919-20", "rangers", 71), ("1920-21", "rangers", 76), ("1921-22", "celtic", 67)])
def test_r568_scottish_division_one_champions_match_the_staged_events(season, champion, points):
    calc = pack_ready.table_from_results(_rows(DATA / f"scottish_results_{season}.csv"))
    best = max(calc, key=lambda c: calc[c][6])
    assert best == champion and calc[champion][6] == points


DIV2_R568 = ("alloa-athletic 26 8 4 81 32|cowdenbeath 19 9 10 57 30|armadale 20 5 13 64 48|vale-of-leven 17 10 11 54 43|"
             "bathgate 16 11 11 56 41|boness 16 7 15 56 49|broxburn-united 14 11 13 43 43|dunfermline-athletic 14 10 14 56 42|"
             "st-bernards 15 8 15 50 49|east-fife 15 8 15 54 54|stenhousemuir 14 10 14 50 51|johnstone 14 10 14 46 59|"
             "st-johnstone 12 11 15 41 52|forfar-athletic 11 12 15 43 51|east-stirlingshire 12 10 16 43 60|arbroath 11 11 16 45 56|"
             "kings-park 10 12 16 47 65|lochgelly-united 11 9 18 46 54|dundee-hibernian 10 8 20 47 65|clackmannan 9 8 21 40 75")


def test_r568_scottish_division_two_1921_22_printed_table_is_consistent():
    """R-568: the Wikipedia page prints no grid for Division Two 1921-22 (no free source); the printed table must balance."""
    rows = [x.split() for x in DIV2_R568.split("|")]
    assert len(rows) == 20
    for club, w, d, lo, gf, ga in rows:
        assert int(w) + int(d) + int(lo) == 38, club
    assert sum(int(r[4]) for r in rows) == sum(int(r[5]) for r in rows) == 1019
    assert sum(int(r[1]) for r in rows) == sum(int(r[3]) for r in rows) == 286
    assert not (DATA / "scottish_results_1921-22_second.csv").exists()


CUP_R568 = {  # season: (ties per base round, winner, final date, final crowd, rows)
    "1919-20": ({"R1": 17, "R2": 16, "R3": 8, "QF": 4, "SF": 2, "F": 1}, "kilmarnock", "1920-04-17", "95000", 61),
    "1920-21": ({"R1": 12, "R2": 16, "R3": 8, "QF": 4, "SF": 2, "F": 1}, "partick-thistle", "1921-04-16", "28294", 69),
    "1921-22": ({"R1": 32, "R2": 16, "R3": 8, "QF": 4, "SF": 2, "F": 1}, "greenock-morton", "1922-04-15", "", 77),
}


@pytest.mark.parametrize("season", list(CUP_R568))
def test_r568_scottish_cup_progression_and_final(season):
    """R-568: RSSSF dated list; each tie's winner is in the next round (one known break: the 1919-20 Dundee v Airdrieonians replay is missing)."""
    import re
    sizes, winner, fdate, crowd, nrows = CUP_R568[season]
    rows = _rows(DATA / f"scottishcup_{season}.csv")
    assert len(rows) == nrows
    ties = {}
    for r in rows:
        base = re.sub(r"r\d?$", "", r["round"])
        ties.setdefault(base, {}).setdefault(frozenset((r["home_id"], r["away_id"])), []).append(r)
    assert {k: len(v) for k, v in ties.items()} == sizes
    won = {}
    for base, d in ties.items():
        w = set()
        for t in d.values():
            last = t[-1]
            if last["home_goals"] == "":  # walkover (1919-20 Albion Rovers v Huntingtower)
                continue
            hg, ag = int(last["home_goals"]), int(last["away_goals"])
            if hg == ag:
                assert (season, last["home_id"], last["away_id"]) == ("1919-20", "dundee", "airdrieonians")
                w.add("dundee")
            else:
                w.add(last["home_id"] if hg > ag else last["away_id"])
        won[base] = w
    order = ["R1", "R2", "R3", "QF", "SF", "F"]
    for a, b in zip(order, order[1:]):
        nxt = set().union(*ties[b])
        assert won[a] <= nxt, (a, won[a] - nxt)
    assert won["F"] == {winner}
    final = ties["F"][next(iter(ties["F"]))][0]
    assert final["date"] == fdate and final["attendance"] == crowd


def test_r568_scottish_cup_rows_are_sane():
    for season in CUP_R568:
        y2 = int(season[:4]) + 1
        for r in _rows(DATA / f"scottishcup_{season}.csv"):
            assert r["home_id"] != r["away_id"]
            if r["date"]:
                assert f"{y2}-01-01" <= r["date"] <= f"{y2}-04-30", r


# ---- R-569 ----
# Irish League 1919-20 to 1924-25 and the Free State League of Ireland 1921-22 to 1924-25 (Wikipedia grids, undated).
# Printed table: "club W D L GF GA", in table order.
IRISH_TABLES_R569 = {
    "1919-20": "belfast-celtic 10 3 1 27 6;distillery 7 6 1 26 9;glentoran 8 3 3 29 10;shelbourne 3 7 4 16 21;linfield 4 4 6 8 11;"
               "glenavon 3 4 7 21 28;cliftonville 2 5 7 11 22;bohemians 2 2 10 7 38",
    "1920-21": "glentoran 7 0 1 20 6;glenavon 5 2 1 14 8;linfield 3 3 2 8 6;cliftonville 1 1 6 5 15;distillery 1 0 7 7 19",
    "1921-22": "linfield 7 3 0 18 6;glentoran 5 3 2 14 7;distillery 5 1 4 18 17;glenavon 3 2 5 11 14;queens-island 3 2 5 9 16;cliftonville 1 1 8 3 13",
    "1922-23": "linfield 7 2 1 20 5;queens-island 5 2 3 17 21;glentoran 4 3 3 14 9;distillery 4 2 4 12 13;cliftonville 2 2 6 11 19;glenavon 2 1 7 12 19",
    "1923-24": "queens-island 12 4 2 48 18;distillery 7 6 5 32 30;linfield 8 4 6 31 27;glenavon 5 10 3 27 30;glentoran 9 1 8 32 23;"
               "cliftonville 6 6 6 24 24;barn 6 4 8 23 29;larne 6 4 8 33 44;ards 5 4 9 19 30;newry-town 2 5 11 25 39",
    "1924-25": "glentoran 17 3 2 53 18;queens-island 13 6 3 48 23;belfast-celtic 11 5 6 36 31;portadown 10 5 7 42 35;glenavon 11 2 9 45 36;"
               "linfield 10 2 10 34 31;ards 8 2 12 39 41;larne 7 4 11 30 47;barn 6 4 12 29 40;cliftonville 6 4 12 21 32;"
               "distillery 6 4 12 31 40;newry-town 5 3 14 33 67",
}
# grid-derived W D L GF GA where the page's grid and its own table disagree (the table is kept in the staged event)
IRISH_GRID_BREAKS_R569 = {"1920-21": {"linfield": [2, 4, 2, 8, 7], "distillery": [1, 1, 6, 8, 19]}}

FAI_TABLES_R569 = {
    "1921-22": "st-jamess-gate 11 1 2 31 8;bohemians 10 1 3 35 13;shelbourne 8 2 4 31 21;olympia 5 4 5 20 21;jacobs 4 4 6 23 27;"
               "frankfort 3 5 6 22 32;dublin-united 5 0 9 25 39;ymca-dublin 0 3 11 17 43",
    "1922-23": "shamrock-rovers 18 3 1 77 19;shelbourne 15 4 3 72 14;bohemians 14 4 4 72 23;shelbourne-united 12 3 7 43 37;"
               "st-jamess-gate 11 3 8 49 35;athlone-town 11 3 8 46 33;jacobs 6 8 8 38 34;pioneers 8 3 11 38 65;"
               "midland-athletic 7 2 13 30 68;dublin-united 4 3 15 30 70;olympia 2 7 13 13 57;rathmines-athletic 2 1 19 21 74",
    "1923-24": "bohemians 16 0 2 56 20;shelbourne 13 2 3 55 21;jacobs 11 2 5 36 21;athlone-town 8 5 5 34 24;st-jamess-gate 9 2 7 38 27;"
               "shelbourne-united 8 3 7 30 31;shamrock-rovers 7 3 8 35 32;brooklyn 4 2 12 23 37;pioneers 2 1 15 15 60;midland-athletic 2 0 16 13 62",
    "1924-25": "shamrock-rovers 13 5 0 67 12;bohemians 11 6 1 40 11;shelbourne 12 3 3 55 20;fordsons 10 1 7 35 32;jacobs 8 1 9 36 35;"
               "st-jamess-gate 5 7 6 30 36;athlone-town 5 4 9 15 32;brooklyn 4 3 11 24 57;bray-unknowns 3 3 12 21 44;pioneers 2 1 15 21 65",
}
FAI_GRID_BREAKS_R569 = {"1921-22": {"st-jamess-gate": [10, 1, 3, 29, 10], "dublin-united": [6, 0, 8, 27, 37]}}
# awarded scoreless results (goals empty in the CSV): (season, home, away) -> "D" draw, "H"/"A" win to that side
FAI_AWARDS_R569 = {
    ("1922-23", "olympia", "athlone-town"): "D",
    ("1922-23", "rathmines-athletic", "dublin-united"): "A",
    ("1924-25", "athlone-town", "bohemians"): "A",
    ("1924-25", "bohemians", "athlone-town"): "H",
}


def _grid_table_r569(season, rows, awards):
    calc = {k: v[:] for k, v in pack_ready.table_from_results(rows).items()}
    for r in rows:
        if r["home_goals"] == "":
            res = awards[(season, r["home_id"], r["away_id"])]
            for club, outcome in ((r["home_id"], res), (r["away_id"], {"D": "D", "H": "A", "A": "H"}[res])):
                x = calc.setdefault(club, [0] * 7)
                x[0] += 1
                if outcome == "D":
                    x[2] += 1
                    x[6] += 1
                elif outcome == "H":
                    x[1] += 1
                    x[6] += 2
                else:
                    x[3] += 1
    return calc


def _check_league_r569(prefix, season, tables, breaks, awards):
    results = _rows(DATA / f"{prefix}_{season}.csv")
    n = len(tables[season].split(";"))
    assert len(results) == n * (n - 1)
    assert len({(r["home_id"], r["away_id"]) for r in results}) == len(results)
    assert all(r["home_id"] != r["away_id"] for r in results)
    calc = _grid_table_r569(season, results, awards)
    assert set(calc) == {item.split()[0] for item in tables[season].split(";")}
    for item in tables[season].split(";"):
        club, w, d, lo, gf, ga = item.split()
        printed = [int(w), int(d), int(lo), int(gf), int(ga)]
        assert calc[club][0] == 2 * (n - 1), club
        if club in breaks.get(season, {}):
            assert calc[club][1:6] == breaks[season][club], club
            assert calc[club][1:6] != printed
        else:
            assert calc[club][1:6] == printed, club
    assert sum(x[4] for x in calc.values()) == sum(x[5] for x in calc.values())


@pytest.mark.parametrize("season", list(IRISH_TABLES_R569))
def test_r569_irish_league_grid_reproduces_the_printed_table(season):
    """R-569: Irish League 1919-20..1924-25: every club's W D L GF GA from the grid equals the Wikipedia table, bar the pinned 1920-21 break."""
    _check_league_r569("irish_results", season, IRISH_TABLES_R569, IRISH_GRID_BREAKS_R569, {})


def test_r569_irish_league_points():
    """R-569: 1919-20 Belfast Celtic 23, 1923-24 Queen's Island 28 on the grid (26 printed: 2 deducted, reason not given), 1924-25 Glentoran 37, 1920-21 Linfield 8 on the grid (9 printed)."""
    pts = {}
    for season in ("1919-20", "1920-21", "1923-24", "1924-25"):
        t = pack_ready.table_from_results(_rows(DATA / f"irish_results_{season}.csv"))
        pts[season] = {c: v[6] for c, v in t.items()}
    assert pts["1919-20"]["belfast-celtic"] == 23 and pts["1924-25"]["glentoran"] == 37
    assert pts["1923-24"]["queens-island"] == 28
    assert pts["1923-24"]["distillery"] == pts["1923-24"]["linfield"] == pts["1923-24"]["glenavon"] == 20
    assert pts["1920-21"]["linfield"] == 8 and pts["1920-21"]["distillery"] == 3
    r = next(x for x in _rows(DATA / "irish_results_1920-21.csv") if x["home_id"] == "linfield" and x["away_id"] == "distillery")
    assert (r["home_goals"], r["away_goals"]) == ("1", "1") and "kept as printed" in r["source"]


@pytest.mark.parametrize("season", list(FAI_TABLES_R569))
def test_r569_league_of_ireland_grid_reproduces_the_printed_table(season):
    """R-569: League of Ireland 1921-22..1924-25: grid = printed table, bar the pinned 1921-22 Dublin United v St James's Gate cell; awarded results applied."""
    _check_league_r569("fai_results", season, FAI_TABLES_R569, FAI_GRID_BREAKS_R569, FAI_AWARDS_R569)


def test_r569_league_of_ireland_awarded_rows_have_no_goals_and_a_note():
    for season, home, away in FAI_AWARDS_R569:
        r = next(x for x in _rows(DATA / f"fai_results_{season}.csv") if x["home_id"] == home and x["away_id"] == away)
        assert r["home_goals"] == "" and r["away_goals"] == "" and "awarded" in r["source"]
    rows = _rows(DATA / "fai_results_1921-22.csv")
    r = next(x for x in rows if x["home_id"] == "dublin-united" and x["away_id"] == "st-jamess-gate")
    assert (r["home_goals"], r["away_goals"]) == ("2", "0") and "kept as printed" in r["source"]
    assert all(x["home_goals"] != "" for x in rows)


def _fk(a, b):
    return frozenset((a, b))


def _check_cup_r569(prefix, season, winner, sf_clubs, n, advanced, breaks=()):
    """Group rows by round and tie; the last row of a tie decides it (abandoned rows ending in 'a' are skipped); `advanced` names
    the club that went through when the row has no goals or the goals do not decide it."""
    rows = _rows(DATA / f"{prefix}_{season}.csv")
    assert len(rows) == n
    by = {}
    for r in rows:
        base = re.sub(r"(r\d*|a)$", "", r["round"])
        by.setdefault(base, {}).setdefault(frozenset((r["home_id"], r["away_id"])), []).append(r)
    won = {}
    for base, ties in by.items():
        w = set()
        for key, t in ties.items():
            last = [x for x in t if not x["round"].endswith("a")][-1]
            if (base, key) in advanced:
                w.add(advanced[(base, key)])
                continue
            assert last["home_goals"] != "", (season, base, sorted(key))
            hg, ag = int(last["home_goals"]), int(last["away_goals"])
            assert hg != ag, (season, base, sorted(key))
            w.add(last["home_id"] if hg > ag else last["away_id"])
        won[base] = w
    present = [b for b in ["R1", "R2", "R3", "QF", "SF", "F"] if b in by]
    for i, a in enumerate(present[:-1]):
        nxt = set().union(*[c for b in present[i + 1:] for c in by[b]])  # a bye puts a winner into a later round
        assert won[a] - set(breaks) <= nxt, (season, a, won[a] - nxt)
    if sf_clubs:
        assert set().union(*by["SF"]) == sf_clubs
    if winner:
        assert won["F"] == {winner}
    assert all(r["date"] for r in rows if r["round"] in ("F", "Fr"))
    return rows, by


def test_r569_irish_cup_1919_20_ends_with_the_expulsion_and_has_no_final():
    rows = _rows(DATA / "irishcup_1919-20.csv")
    assert len(rows) == 11 and not [r for r in rows if r["round"] in ("F", "Fr")]
    r = rows[-1]
    assert (r["round"], r["home_id"], r["away_id"], r["home_goals"], r["away_goals"]) == ("SFr", "belfast-celtic", "glentoran", "0", "0")
    assert "expelled" in r["source"] and "Shelbourne declared winners" in r["source"]
    sf = {frozenset((x["home_id"], x["away_id"])): x for x in rows if x["round"] == "SF"}
    assert set().union(*sf) == {"belfast-celtic", "glentoran", "shelbourne", "glenavon"}
    x = sf[_fk("shelbourne", "glenavon")]
    assert (x["home_goals"], x["away_goals"]) == ("3", "0")
    qf = [x for x in rows if x["round"].startswith("QF")]
    assert {x["home_id"] for x in qf} | {x["away_id"] for x in qf} == {"bohemians", "belfast-celtic", "glentoran", "cliftonville"}


def test_r569_irish_cup_1920_21_final_and_the_refused_replay():
    rows, by = _check_cup_r569("irishcup", "1920-21", "glentoran", {"glentoran", "brantwood", "glenavon", "shelbourne"}, 14,
                               {("SF", _fk("glenavon", "shelbourne")): "glenavon"}, breaks=("bohemians",))
    fin = [r for r in rows if r["round"] == "F"][0]
    assert (fin["date"], fin["home_id"], fin["away_id"], fin["home_goals"], fin["away_goals"], fin["attendance"]) == \
        ("1921-03-26", "glentoran", "glenavon", "2", "0", "")
    sfr = [r for r in rows if r["round"] == "SFr"][0]
    assert sfr["date"] == "1921-03-17" and sfr["home_goals"] == "" and "refused" in sfr["source"]
    # the page's replay row names Bohemians the winner, but its quarter-finals list Shelbourne (raw wikitext re-read, kept as printed)
    r1r = [r for r in rows if r["round"] == "R1r"][0]
    assert (r1r["home_id"], r1r["away_id"], r1r["home_goals"], r1r["away_goals"]) == ("shelbourne", "bohemians", "0", "1")
    assert "shelbourne" in {c for k in by["QF"] for c in k} and "bohemians" not in {c for k in by["QF"] for c in k}


IRISH_CUP_R569 = {  # season: (winner, semi-finalists, rows, advancing club where the goals do not decide the tie)
    "1921-22": ("linfield", {"glenavon", "linfield-rangers", "linfield", "queens-island"}, 9, {}),
    "1922-23": ("linfield", {"glentoran", "glenavon", "linfield", "distillery"}, 11, {("QF", _fk("dunmurry", "distillery")): "distillery"}),
    "1923-24": ("queens-island", {"crusaders-fc", "queens-island", "willowfield", "larne"}, 16, {}),
    "1924-25": ("distillery", {"distillery", "glenavon", "glentoran", "crusaders-fc"}, 19, {}),
}


@pytest.mark.parametrize("season", list(IRISH_CUP_R569))
def test_r569_irish_cup_progression(season):
    """R-569: the winner of each tie plays the next round (byes aside); finals dated, crowds as in the staged final events."""
    winner, sf, n, adv = IRISH_CUP_R569[season]
    rows, _ = _check_cup_r569("irishcup", season, winner, sf, n, adv)
    fin = [r for r in rows if r["round"] == "F"]
    assert len(fin) == 1
    assert (fin[0]["date"], fin[0]["attendance"]) == {
        "1921-22": ("1922-03-25", "5000"), "1922-23": ("1923-03-31", ""),
        "1923-24": ("1924-03-29", "10000"), "1924-25": ("1925-03-21", "20000")}[season]


FAI_CUP_R569 = {
    "1921-22": ("st-jamess-gate", {"st-jamess-gate", "shelbourne", "shamrock-rovers", "bohemians"}, 13, {}),
    "1922-23": ("alton-united", {"alton-united", "fordsons", "shelbourne", "jacobs"}, 19, {("R1", _fk("fordsons", "rathmines-athletic")): "fordsons"}),
    "1923-24": ("athlone-town", {"bohemians", "athlone-town", "fordsons", "st-jamess-gate"}, 13, {}),
    "1924-25": ("shamrock-rovers", {"shelbourne", "athlone-town", "shamrock-rovers", "bray-unknowns"}, 12, {}),
}


@pytest.mark.parametrize("season", list(FAI_CUP_R569))
def test_r569_fai_cup_progression_dates_and_crowds(season):
    """R-569: FAI Cup 1921-22..1924-25: each tie winner plays the next round (byes aside), every row dated, final crowds as in the staged events."""
    winner, sf, n, adv = FAI_CUP_R569[season]
    rows, _ = _check_cup_r569("faicup", season, winner, sf, n, adv)
    assert all(r["date"] for r in rows)
    crowds = {r["round"]: r["attendance"] for r in rows if r["round"] in ("F", "Fr")}
    assert crowds == {"1921-22": {"F": "", "Fr": "10000"}, "1922-23": {"F": "14000"}, "1923-24": {"F": "18000"}, "1924-25": {"F": "23000"}}[season]
    assert {r["date"] for r in rows if r["round"] in ("F", "Fr")} <= {"1922-03-17", "1922-04-08", "1923-03-17", "1924-03-17", "1925-03-17"}


def test_r569_fai_cup_first_cup_facts():
    """R-569: first FAI Cup: 14 Jan 1922 first ties, eleven entrants; the abandoned Alton tie of 1923 refixed; one W.O. row in 1922-23."""
    rows = _rows(DATA / "faicup_1921-22.csv")
    assert min(r["date"] for r in rows) == "1922-01-14"
    assert len({r["home_id"] for r in rows} | {r["away_id"] for r in rows}) == 11
    rows = _rows(DATA / "faicup_1922-23.csv")
    ab = [r for r in rows if r["round"] == "R1a"]
    assert len(ab) == 1 and "abandoned" in ab[0]["source"] and (ab[0]["home_goals"], ab[0]["away_goals"]) == ("4", "0")
    wo = [r for r in rows if r["home_goals"] == ""]
    assert len(wo) == 1 and wo[0]["home_id"] == "fordsons" and wo[0]["away_id"] == "rathmines-athletic"
    assert len({r["home_id"] for r in rows} | {r["away_id"] for r in rows}) == 16


def test_r569_irish_free_state_competitions_are_staged():
    root = Path(__file__).resolve().parents[2] / "docs" / "data" / "staging"
    found = set()
    for p in (root / "competitions.json", root / "incoming" / "R-569" / "competitions.json"):
        if p.exists():
            found |= {c["id"] for c in json.loads(p.read_text(encoding="utf-8"))}
    assert {"league-of-ireland", "fai-cup"} <= found

# ---- R-570 ----
# Scottish League 1922-23 to 1924-25 (Wikipedia season pages), Scottish Cup 1922-23 to 1924-25 (RSSSF), Welsh Cup 1919-20 to 1924-25 (RSSSF).
SCOT_DIV1_R570 = {
    "1922-23": """rangers 23 9 6 67 29
airdrieonians 20 10 8 58 38
celtic 19 8 11 52 39
falkirk 14 17 7 44 32
aberdeen 15 12 11 46 34
st-mirren 15 12 11 54 44
dundee 17 7 14 51 45
hibernian 17 7 14 45 40
raith-rovers 13 13 12 31 43
ayr-united 13 12 13 43 44
partick-thistle 14 9 15 51 48
heart-of-midlothian 11 15 12 51 50
motherwell 13 10 15 59 60
greenock-morton 12 11 15 44 47
kilmarnock 14 7 17 57 66
clyde 12 9 17 36 44
third-lanark 11 8 19 40 59
hamilton-academical 11 7 20 43 59
albion-rovers 8 10 20 38 64
alloa-athletic 6 11 21 27 52""",
    "1923-24": """rangers 25 9 4 72 22
airdrieonians 20 10 8 72 46
celtic 17 12 9 56 33
raith-rovers 18 7 13 56 38
dundee 15 13 10 70 57
st-mirren 15 12 11 53 45
hibernian 15 11 12 66 52
partick-thistle 15 9 14 58 55
heart-of-midlothian 14 10 14 61 50
motherwell 15 7 16 58 63
greenock-morton 16 5 17 48 54
hamilton-academical 15 6 17 52 57
aberdeen 13 10 15 37 41
ayr-united 12 10 16 38 60
falkirk 13 6 19 46 53
kilmarnock 12 8 18 48 65
queens-park 11 9 18 43 60
third-lanark 11 8 19 54 78
clyde 10 9 19 40 70
clydebank 10 5 23 42 71""",
    "1924-25": """rangers 25 10 3 76 26
airdrieonians 25 7 6 85 31
hibernian 22 8 8 78 43
celtic 18 8 12 77 44
cowdenbeath 16 10 12 76 65
st-mirren 18 5 15 66 63
partick-thistle 14 10 14 60 61
dundee 14 8 16 47 54
raith-rovers 14 8 16 53 61
heart-of-midlothian 12 11 15 64 68
st-johnstone 12 11 15 57 72
kilmarnock 12 9 17 53 64
hamilton-academical 15 3 20 50 63
greenock-morton 12 9 17 46 69
aberdeen 11 10 17 46 56
falkirk 12 8 18 44 54
queens-park 11 9 18 50 72
motherwell 10 10 18 54 63
ayr-united 11 8 19 43 65
third-lanark 11 8 19 53 84""",
}
# Printed rows the grid does not reproduce (club -> W D L GF GA from the grid). 1924-25: the printed rows of five clubs differ by one
# result each from the page's own results grid (cells re-read in the raw wikitext, kept as printed); the printed totals balance.
SCOT_DIV1_GAPS_R570 = {
    "1924-25": {"st-mirren": (19, 4, 15, 66, 62), "dundee": (14, 9, 15, 48, 54), "heart-of-midlothian": (11, 12, 15, 64, 69),
                "st-johnstone": (11, 11, 16, 56, 73), "queens-park": (12, 8, 18, 50, 71)},
}


@pytest.mark.parametrize("season", list(SCOT_DIV1_R570))
def test_r570_scottish_division_one_grid_reproduces_the_printed_table(season):
    """R-570: 20 clubs, 380 matches; every printed row is rebuilt from the grid except the listed known gaps."""
    results = _rows(DATA / f"scottish_results_{season}.csv")
    assert len(results) == 380 and len({(r["home_id"], r["away_id"]) for r in results}) == 380
    calc = pack_ready.table_from_results(results)
    table = SCOT_DIV1_R570[season].splitlines()
    assert len(table) == 20 and set(calc) == {line.split()[0] for line in table}
    gaps = SCOT_DIV1_GAPS_R570.get(season, {})
    for line in table:
        club, w, d, lo, gf, ga = line.split()
        assert int(w) + int(d) + int(lo) == 38
        if club in gaps:
            assert calc[club][1:6] == list(gaps[club]), club
        else:
            assert calc[club] == [38, int(w), int(d), int(lo), int(gf), int(ga), 2 * int(w) + int(d)], club
    assert sum(int(x.split()[4]) for x in table) == sum(int(x.split()[5]) for x in table)


@pytest.mark.parametrize("season,champion,points", [("1922-23", "rangers", 55), ("1923-24", "rangers", 59), ("1924-25", "rangers", 60)])
def test_r570_scottish_division_one_champions_match_the_staged_events(season, champion, points):
    calc = pack_ready.table_from_results(_rows(DATA / f"scottish_results_{season}.csv"))
    best = max(calc, key=lambda c: calc[c][6])
    assert best == champion and calc[champion][6] == points


# Division Two (no grid printed) and Division Three 1924-25 (no grid): printed tables, checked for balance; Division Three 1923-24 has a grid.
SCOT_TABLES_R570 = {
    "d2_1922-23": """queens-park 24 9 5 73 31
clydebank 21 10 7 69 29
st-johnstone 19 12 7 60 39
dumbarton 17 8 13 61 40
bathgate 16 9 13 67 55
armadale 15 11 12 63 52
boness 12 17 9 48 46
broxburn-united 14 12 12 42 45
east-fife 16 7 15 48 42
lochgelly-united 16 5 17 41 64
cowdenbeath 16 6 16 56 52
kings-park 14 6 18 46 59
dunfermline-athletic 11 11 16 46 44
stenhousemuir 13 7 18 53 67
forfar-athletic 13 7 18 53 73
johnstone 13 6 19 41 62
vale-of-leven 11 8 19 50 59
st-bernards 8 15 15 39 50
east-stirlingshire 10 8 20 48 69
arbroath 8 12 18 45 71""",
    "d2_1923-24": """st-johnstone 22 12 4 79 31
cowdenbeath 23 9 6 78 33
bathgate 16 12 10 58 49
stenhousemuir 16 11 11 58 45
albion-rovers 15 12 11 67 53
kings-park 16 10 12 67 57
dunfermline-athletic 14 11 13 52 46
johnstone 16 7 15 60 56
dundee-united 12 15 11 41 41
dumbarton 17 5 16 55 56
armadale 16 6 16 56 63
east-fife 14 9 15 54 47
boness 13 11 14 45 53
forfar-athletic 14 7 17 42 67
broxburn-united 13 8 17 50 56
alloa-athletic 14 6 18 44 53
arbroath 12 8 18 49 51
st-bernards 11 10 17 49 54
vale-of-leven 11 9 18 41 67
lochgelly-united 4 4 30 21 86""",
    "d2_1924-25": """dundee-united 20 10 8 58 44
clydebank 20 8 10 65 42
clyde 20 7 11 72 39
alloa-athletic 17 11 10 57 41
arbroath 16 10 12 47 46
boness 16 9 13 71 48
broxburn-united 16 9 13 48 54
dumbarton 15 10 13 45 44
east-fife 17 5 16 66 58
kings-park 15 8 15 54 46
stenhousemuir 15 7 16 51 58
arthurlie 14 8 16 56 60
dunfermline-athletic 14 7 17 62 57
albion-rovers 15 5 18 58 64
armadale 15 5 18 55 62
bathgate 12 10 16 58 74
st-bernards 14 4 20 52 71
east-stirlingshire 11 8 19 58 72
johnstone 12 4 22 53 85
forfar-athletic 10 7 21 46 67""",
    "d3_1924-25": """nithsdale-wanderers 18 7 5 81 40
queen-of-the-south 17 6 7 67 32
solway-star 15 10 5 41 28
vale-of-leven 17 4 9 61 43
lochgelly-united 15 4 11 59 41
leith-athletic 13 5 12 48 42
helensburgh 12 7 11 68 60
peebles-rovers 12 7 11 64 57
royal-albert 9 8 13 48 61
clackmannan 10 6 14 35 48
galston 10 6 14 39 70
dykehead 7 11 11 30 47
beith 9 6 15 62 74
brechin-city 9 4 16 51 61
mid-annandale 7 7 16 47 70
montrose 8 4 18 39 66""",
    "d3_1923-24": """arthurlie 21 5 4 59 24
east-stirlingshire 17 8 5 63 36
queen-of-the-south 14 10 6 64 31
montrose 15 6 9 60 48
dykehead 16 1 13 55 41
nithsdale-wanderers 13 7 10 42 35
beith 14 4 12 49 41
mid-annandale 13 5 12 59 48
royal-albert 12 4 14 44 53
dumbarton-harp 10 8 12 40 51
solway-star 9 9 12 42 48
clackmannan 10 7 13 37 54
galston 11 3 16 53 70
peebles-rovers 7 8 15 43 56
helensburgh 5 7 18 46 72
brechin-city 4 6 20 28 76""",
}
# (clubs, games each, GF, GA): the 1923-24 Division Two page prints GF 1066 and GA 1064 (re-read in the raw wikitext, kept as printed);
# Division Three 1924-25: Dykehead v Brechin City was not played (29 games each for the two), Dumbarton Harp's expunged record has no row.
SCOT_TABLE_SHAPE_R570 = {"d2_1922-23": (20, 38, 1049, 1049), "d2_1923-24": (20, 38, 1066, 1064), "d2_1924-25": (20, 38, 1132, 1132),
                         "d3_1923-24": (16, 30, 784, 784), "d3_1924-25": (16, 30, 840, 840)}


@pytest.mark.parametrize("key", list(SCOT_TABLES_R570))
def test_r570_scottish_lower_division_printed_tables_are_consistent(key):
    rows = [x.split() for x in SCOT_TABLES_R570[key].splitlines()]
    n, games, gf, ga = SCOT_TABLE_SHAPE_R570[key]
    assert len(rows) == n
    for club, w, d, lo, f, a in rows:
        want = 29 if key == "d3_1924-25" and club in ("dykehead", "brechin-city") else games
        assert int(w) + int(d) + int(lo) == want, club
    assert sum(int(r[1]) for r in rows) == sum(int(r[3]) for r in rows)
    assert (sum(int(r[4]) for r in rows), sum(int(r[5]) for r in rows)) == (gf, ga)
    if key.startswith("d2"):  # no grid printed for Division Two in these seasons: no results CSV
        assert not (DATA / f"scottish_results_{key[3:]}_second.csv").exists()


def test_r570_scottish_division_three_1923_24_grid_reproduces_the_printed_table():
    results = _rows(DATA / "scottish_results_1923-24_third.csv")
    assert len(results) == 240 and len({(r["home_id"], r["away_id"]) for r in results}) == 240
    calc = pack_ready.table_from_results(results)
    table = SCOT_TABLES_R570["d3_1923-24"].splitlines()
    assert set(calc) == {line.split()[0] for line in table}
    for line in table:
        club, w, d, lo, gf, ga = line.split()
        assert calc[club] == [30, int(w), int(d), int(lo), int(gf), int(ga), 2 * int(w) + int(d)], club


CUP_R570 = {  # season: winner, final date, final crowd, rows
    "1922-23": ("celtic", "1923-03-31", "82000", 76),
    "1923-24": ("airdrieonians", "1924-04-19", "59218", 83),
    "1924-25": ("celtic", "1925-04-11", "75317", 78),
}


@pytest.mark.parametrize("season", list(CUP_R570))
def test_r570_scottish_cup_progression_and_final(season):
    """R-570: RSSSF dated list; 32+16+8+4+2+1 ties, every tie is decided and each winner is in the next round."""
    import re
    winner, fdate, crowd, nrows = CUP_R570[season]
    rows = _rows(DATA / f"scottishcup_{season}.csv")
    assert len(rows) == nrows
    ties = {}
    for r in rows:
        base = re.sub(r"r\d?$", "", r["round"])
        ties.setdefault(base, {}).setdefault(frozenset((r["home_id"], r["away_id"])), []).append(r)
    assert {k: len(v) for k, v in ties.items()} == {"R1": 32, "R2": 16, "R3": 8, "QF": 4, "SF": 2, "F": 1}
    won = {}
    for base, d in ties.items():
        w = set()
        for t in d.values():
            hg, ag = int(t[-1]["home_goals"]), int(t[-1]["away_goals"])
            assert hg != ag, t[-1]
            w.add(t[-1]["home_id"] if hg > ag else t[-1]["away_id"])
        won[base] = w
    order = ["R1", "R2", "R3", "QF", "SF", "F"]
    for a, b in zip(order, order[1:]):
        assert won[a] <= set().union(*ties[b]), (a, won[a] - set().union(*ties[b]))
        assert len(won[a]) == len(ties[b]) * 2
    assert won["F"] == {winner}
    final = ties["F"][next(iter(ties["F"]))][0]
    assert final["date"] == fdate and final["attendance"] == crowd


def test_r570_scottish_cup_rows_are_sane():
    for season in CUP_R570:
        y2 = int(season[:4]) + 1
        for r in _rows(DATA / f"scottishcup_{season}.csv"):
            assert r["home_id"] != r["away_id"]
            if r["date"]:
                assert f"{y2}-01-01" <= r["date"] <= f"{y2}-04-30", r


# ---- Welsh Cup 1919-20 to 1924-25 ----
WELSH_R570 = {  # season: rows, final(s) (round, date, venue, crowd, winner)
    "1919-20": (72, [("F", "1920-04-21", "Racecourse Ground, Wrexham", "6618")], "cardiff-city"),
    "1920-21": (118, [("F", "1921-04-16", "Ninian Park, Cardiff", "7000"), ("Fr", "1921-04-28", "Gay Meadow, Shrewsbury", "8000")], "wrexham"),
    "1921-22": (123, [("F", "1922-05-04", "Taff Vale Park, Pontypridd", "8000")], "cardiff-city"),
    "1922-23": (101, [("F", "1923-05-03", "Vetch Field, Swansea", "8000")], "cardiff-city"),
    "1923-24": (115, [("F", "1924-04-30", "Taff Vale Park, Pontypridd", "4000"), ("Fr", "1924-05-01", "Racecourse Ground, Wrexham", "8000")], "wrexham"),
    "1924-25": (77, [("F", "1925-04-29", "Racecourse Ground, Wrexham", "6565")], "wrexham"),
}
WELSH_ORDER_R570 = {
    "1919-20": ["RP1", "R1", "R2", "R3", "QF", "SF", "F"],
    "1920-21": ["RP1", "RP2", "R1", "R2", "R3", "QF", "SF", "F"],
    "1921-22": ["RP0", "RP2", "RP3", "R1", "R2", "R3", "QF", "SF", "F"],
    "1922-23": ["R2", "R3", "R4", "RX", "R5", "R6", "QF", "SF", "F"],
    "1923-24": ["RP0", "RP1", "RQ1", "RQ2", "R1", "RX", "R2", "R3", "R4", "QF", "SF", "F"],
    "1924-25": ["RQ3", "RQ5", "RQ6", "R2", "R3", "R4", "R5", "QF", "SF", "F"],
}
# Rounds the page prints with "all other clubs byes" (a winner may skip the next printed round).
WELSH_BYES_R570 = {"1921-22": {"RP0"}, "1922-23": {"R3", "R4"}, "1923-24": {"RP0", "RP1", "RQ1", "RQ2", "R1"}, "1924-25": {"RQ3", "RQ5", "RQ6"}}
# Printed inconsistencies kept (noted on the rows): (kind, club, round).
WELSH_BREAKS_R570 = {
    "1919-20": [("winner-absent-from-next", "builth-wells", "R1"), ("loser-plays-later", "llandrindod-wells-fc", "R1")],
    "1920-21": [],
    "1921-22": [("winner-absent-from-next", "montgomery", "RP0"), ("loser-plays-later", "buckley-united", "RP0")],
    "1922-23": [("winner-absent-from-next", "holyhead", "R3"), ("loser-plays-later", "rhyl-1900", "R3"), ("unresolved-draw", "R3", ("bangor", "denbigh"))],
    "1923-24": [("winner-absent-from-next", "oakdale", "RP1"), ("loser-plays-later", "colwyn-bay-swifts", "RP1"), ("loser-plays-later", "rhymney", "RP1"),
                ("winner-absent-from-next", "swansea-amateurs", "RQ2"), ("loser-plays-later", "llanbradach", "RQ2")],
    "1924-25": [],
}


def _welsh_breaks_r570(season, rows):
    import re
    ties = {}
    for r in rows:
        base = re.sub(r"r\d?$", "", r["round"])
        ties.setdefault((base, frozenset((r["home_id"], r["away_id"]))), []).append(r)
    win, lose, draws = {}, {}, []
    for (base, pair), ms in ties.items():
        last = ms[-1]
        adv = re.search(r"advance=([a-z0-9-]+)", last["source"])
        wo = re.search(r"printed (w/o|o/w) \(walkover\)", last["source"])
        if adv:
            w = adv.group(1)
        elif last["home_goals"] == "":
            if not wo:
                continue  # abandoned, no result
            w = last["home_id"] if wo.group(1) == "w/o" else last["away_id"]
        else:
            hg, ag = int(last["home_goals"]), int(last["away_goals"])
            if hg == ag:
                draws.append((base, tuple(sorted(pair))))
                continue
            w = last["home_id"] if hg > ag else last["away_id"]
        win.setdefault(base, set()).add(w)
        lose.setdefault(base, set()).add([c for c in pair if c != w][0])
    present = {}
    for (base, pair) in ties:
        present.setdefault(base, set()).update(pair)
    rounds = [b for b in WELSH_ORDER_R570[season] if b in present]
    out = []
    for i, b in enumerate(rounds[:-1]):
        later = set().union(*[present[x] for x in rounds[i + 1:]])
        nxt = present[rounds[i + 1]]
        if rounds[i + 1] == "RX" and i + 2 < len(rounds):
            nxt = nxt | present[rounds[i + 2]]
        if b in WELSH_BYES_R570.get(season, set()):
            nxt = later
        out += [("winner-absent-from-next", c, b) for c in sorted(win.get(b, ())) if c not in nxt]
        out += [("loser-plays-later", c, b) for c in sorted(lose.get(b, ())) if c in later]
    out += [("unresolved-draw",) + d for d in sorted(draws)]
    return out


@pytest.mark.parametrize("season", list(WELSH_R570))
def test_r570_welsh_cup_progression_and_final(season):
    """R-570: the winner of every tie appears in the next printed round and the loser does not, except the printed inconsistencies
    listed (each is noted on its rows)."""
    nrows, finals, champion = WELSH_R570[season]
    rows = _rows(DATA / f"welshcup_{season}.csv")
    assert len(rows) == nrows
    assert sorted(_welsh_breaks_r570(season, rows)) == sorted(WELSH_BREAKS_R570[season])
    kept = [r for r in rows if "inconsistency kept" in r["source"]]
    assert len(kept) >= len(WELSH_BREAKS_R570[season])
    for rnd, date, venue, crowd in finals:
        row = next(r for r in rows if r["round"] == rnd)
        assert (row["date"], row["venue"], row["attendance"]) == (date, venue, crowd)
    last = next(r for r in rows if r["round"] == finals[-1][0])
    hg, ag = int(last["home_goals"]), int(last["away_goals"])
    assert (last["home_id"] if hg > ag else last["away_id"]) == champion


def test_r570_welsh_cup_walkovers_abandoned_and_dates():
    import re
    for season in WELSH_R570:
        y1 = int(season[:4])
        for r in _rows(DATA / f"welshcup_{season}.csv"):
            assert r["home_id"] != r["away_id"]
            if r["home_goals"] == "":
                assert re.search(r"printed (w/o|o/w) \(walkover\)|printed abd|advance=", r["source"]), r
            if r["date"]:
                assert f"{y1 + 1}-03-01" <= r["date"] <= f"{y1 + 1}-05-31", r


def test_r570_welsh_cup_final_events_are_dated_by_the_corrections():
    """The six staged final events carry the printed day: as correction rows (until applied) or in the staged event itself."""
    import json
    stg = DATA / "staging"
    corr = []
    for p in (stg / "proposed" / "staging_corrections.json", stg / "incoming" / "R-570" / "proposed" / "staging_corrections.json"):
        if p.exists():
            corr += json.loads(p.read_text(encoding="utf-8"))
    events = {e["id"]: e for e in json.loads((stg / "era" / "events.json").read_text(encoding="utf-8"))}
    want = {"press-1920-welsh-cup-final-cardiff-city": "1920-04-21", "press-1921-welsh-cup-final-wrexham": "1921-04-28",
            "press-1922-welsh-cup-final-cardiff-city": "1922-05-04", "press-1923-welsh-cup-final-cardiff-city": "1923-05-03",
            "press-1924-welsh-cup-final-wrexham": "1924-05-01", "press-1925-welsh-cup-final-wrexham": "1925-04-29"}
    for eid, day in want.items():
        ev = events[eid]
        news = {c["field"]: c["new"] for c in corr if c.get("id") == eid and "R-570" in json.dumps(c.get("new", "")) or
                (c.get("id") == eid and c.get("field") in ("announced", "effective", "dateCertainty") and c.get("new") in (day, "day"))}
        assert (ev["announced"], ev["effective"], ev["dateCertainty"]) == (day, day, "day") or (
            news.get("announced") == day and news.get("effective") == day and news.get("dateCertainty") == "day"), eid


def test_r570_every_csv_id_has_a_club_record():
    """Each club id in the new CSVs has a record in staging, the R-570 incoming folder (until folded) or core."""
    import json
    ids = set()
    for pat in ("scottishcup_192[234]-*.csv", "welshcup_19[12][0-9]-*.csv"):
        for p in DATA.glob(pat):
            if p.stem.split("_")[1] in WELSH_R570 or p.stem.split("_")[1] in CUP_R570:
                for r in _rows(p):
                    ids |= {r["home_id"], r["away_id"]}
    for p in DATA.glob("scottish_results_192[234]-*.csv"):
        for r in _rows(p):
            ids |= {r["home_id"], r["away_id"]}
    have = set()
    for p in (DATA / "staging" / "clubs.json", DATA / "staging" / "incoming" / "R-570" / "clubs.json", CORE_ROOT / "core" / "clubs.json"):
        if p.exists():
            d = json.loads(p.read_text(encoding="utf-8"))
            have |= {c["id"] for c in (d if isinstance(d, list) else d.get("clubs", []))}
    assert not (ids - have), sorted(ids - have)


# ---- R-589 ----
# Scottish League 1925-26 to 1931-32 (Wikipedia season pages: Division One grids, tables of both divisions), Scottish Cup 1925-26 to 1931-32 (RSSSF).
SCOT_DIV1_R589 = {
    "1925-26": """celtic 25 8 5 97 40
airdrieonians 23 4 11 95 54
heart-of-midlothian 21 8 9 87 56
st-mirren 20 7 11 63 52
motherwell 19 8 11 67 46
rangers 19 6 13 79 55
cowdenbeath 18 6 14 87 68
falkirk 14 14 10 61 57
kilmarnock 17 7 14 79 77
dundee 14 9 15 47 59
aberdeen 13 10 15 49 54
hamilton-academical 13 9 16 68 79
queens-park 15 4 19 70 81
partick-thistle 10 13 15 64 73
greenock-morton 12 7 19 57 84
hibernian 12 6 20 72 77
dundee-united 11 6 21 52 74
st-johnstone 9 10 19 43 78
raith-rovers 11 4 23 46 81
clydebank 7 8 23 55 92""",
    "1926-27": """rangers 23 10 5 85 41
motherwell 23 5 10 81 52
celtic 21 7 10 101 55
airdrieonians 18 9 11 97 64
dundee 17 9 12 77 51
falkirk 15 12 11 77 60
cowdenbeath 18 6 14 74 60
aberdeen 13 14 11 73 72
hibernian 16 7 15 62 71
st-mirren 16 5 17 78 76
partick-thistle 15 6 17 89 74
queens-park 15 6 17 74 84
heart-of-midlothian 12 11 15 65 64
st-johnstone 13 9 16 55 69
hamilton-academical 13 9 16 60 85
kilmarnock 12 8 18 54 71
clyde 10 9 19 54 85
dunfermline-athletic 10 8 20 53 85
greenock-morton 12 4 22 56 101
dundee-united 7 8 23 56 101""",
    "1927-28": """rangers 26 8 4 109 36
celtic 23 9 6 93 39
motherwell 23 9 6 92 46
heart-of-midlothian 20 7 11 89 50
st-mirren 18 8 12 77 76
partick-thistle 18 7 13 85 67
aberdeen 19 5 14 71 61
kilmarnock 15 10 13 68 78
cowdenbeath 16 7 15 66 68
falkirk 16 5 17 76 69
st-johnstone 14 8 16 66 67
hibernian 13 9 16 73 75
airdrieonians 12 11 15 59 69
dundee 14 7 17 65 80
clyde 10 11 17 46 72
queens-park 12 6 20 69 80
raith-rovers 11 7 20 60 89
hamilton-academical 11 6 21 67 86
boness 9 8 21 48 86
dunfermline-athletic 4 4 30 41 126""",
    "1928-29": """rangers 30 7 1 107 32
celtic 22 7 9 67 44
motherwell 20 10 8 85 66
heart-of-midlothian 19 9 10 91 57
queens-park 18 7 13 100 69
partick-thistle 17 7 14 91 70
aberdeen 16 8 14 81 68
st-mirren 16 8 14 78 75
st-johnstone 14 10 14 57 70
kilmarnock 14 8 16 79 74
falkirk 14 8 16 68 86
hamilton-academical 13 9 16 58 83
cowdenbeath 14 5 19 55 69
hibernian 13 6 19 54 62
airdrieonians 12 7 19 56 65
ayr-united 12 7 19 65 84
clyde 12 6 20 47 71
dundee 9 11 18 59 59
third-lanark 10 6 22 71 102
raith-rovers 9 6 23 52 105""",
    "1929-30": """rangers 28 4 6 94 32
motherwell 25 5 8 104 48
aberdeen 23 7 8 85 61
celtic 22 5 11 88 46
st-mirren 18 5 15 73 56
partick-thistle 16 9 13 72 61
falkirk 16 9 13 62 64
kilmarnock 15 9 14 77 73
ayr-united 16 6 16 70 92
heart-of-midlothian 14 9 15 69 69
clyde 13 11 14 64 69
airdrieonians 16 4 18 60 66
hamilton-academical 14 7 17 76 81
dundee 14 6 18 51 58
queens-park 15 4 19 67 80
cowdenbeath 13 7 18 64 74
hibernian 9 11 18 45 62
greenock-morton 10 7 21 67 95
dundee-united 7 8 23 56 109
st-johnstone 6 7 25 48 96""",
    "1930-31": """rangers 27 6 5 96 29
celtic 24 10 4 101 34
motherwell 24 8 6 102 42
partick-thistle 24 5 9 76 43
heart-of-midlothian 19 6 13 90 63
aberdeen 17 7 14 79 63
cowdenbeath 17 7 14 58 65
dundee 17 5 16 65 63
airdrieonians 17 5 16 59 66
hamilton-academical 16 5 17 59 57
kilmarnock 15 5 18 59 60
clyde 15 4 19 60 87
queens-park 13 7 18 71 72
falkirk 14 4 20 77 87
st-mirren 11 8 19 49 72
greenock-morton 11 7 20 58 83
leith-athletic 8 11 19 51 85
ayr-united 8 11 19 53 92
hibernian 9 7 22 49 81
east-fife 8 4 26 45 113""",
    "1931-32": """motherwell 30 6 2 119 31
rangers 28 5 5 118 42
celtic 20 8 10 94 50
third-lanark 21 4 13 92 81
st-mirren 20 4 14 77 56
partick-thistle 19 4 15 58 59
aberdeen 16 9 13 57 49
heart-of-midlothian 17 5 16 63 61
kilmarnock 16 7 15 68 70
hamilton-academical 16 6 16 84 65
dundee 14 10 14 61 72
cowdenbeath 15 8 15 66 78
clyde 13 9 16 58 70
airdrieonians 13 6 19 74 81
greenock-morton 12 7 19 78 87
queens-park 13 5 20 59 79
ayr-united 11 7 20 70 90
falkirk 11 5 22 70 76
dundee-united 6 7 25 40 118
leith-athletic 6 4 28 46 137""",
}
# Printed rows the grid does not reproduce (club -> W D L GF GA from the grid): page inconsistencies, grid kept as read, table kept as printed.
SCOT_DIV1_GAPS_R589 = {
    "1925-26": {'st-mirren': (20, 8, 10, 62, 51), 'motherwell': (19, 9, 10, 67, 45), 'rangers': (19, 5, 14, 79, 56), 'cowdenbeath': (18, 7, 13, 87, 67), 'hamilton-academical': (13, 9, 16, 69, 79), 'hibernian': (12, 7, 19, 72, 76), 'st-johnstone': (8, 10, 20, 42, 79), 'clydebank': (7, 7, 24, 55, 94)},
    "1926-27": {'falkirk': (16, 10, 12, 77, 60)},
    "1928-29": {'dundee': (9, 11, 18, 59, 69)},
    "1929-30": {'st-mirren': (18, 5, 15, 68, 55), 'ayr-united': (15, 6, 17, 69, 93), 'queens-park': (16, 4, 18, 67, 74)},
}
SCOT_DIV2_R589 = {  # Division Two: printed tables only (no grid on any page); the last field is the printed status marker
    "1925-26": """dunfermline-athletic 26 7 5 109 43 promoted
clyde 24 5 9 87 50 promoted
ayr-united 20 12 6 77 39
east-fife 20 9 9 98 73
stenhousemuir 19 10 9 74 52
third-lanark 19 8 11 72 47
arthurlie 17 5 16 81 75
boness 17 5 16 66 70
albion-rovers 16 6 16 78 71
arbroath 17 4 17 80 73
dumbarton 14 10 14 54 78
nithsdale-wanderers 15 7 16 78 82
kings-park 14 9 15 67 73
st-bernards 15 5 18 86 82
armadale 14 5 19 82 101
alloa-athletic 11 8 19 54 63
queen-of-the-south 10 8 20 64 88
east-stirlingshire 10 7 21 59 89
bathgate 7 6 25 60 105
broxburn-united 4 6 28 55 127 left-league""",
    "1926-27": """boness 23 10 5 86 41 promoted
raith-rovers 21 7 10 92 52 promoted
clydebank 18 9 11 94 75
third-lanark 17 10 11 67 48
east-stirlingshire 18 8 12 93 75
east-fife 19 3 16 103 91
arthurlie 18 5 15 90 83
ayr-united 13 15 10 67 68
forfar-athletic 15 7 16 66 79
stenhousemuir 12 12 14 69 76
queen-of-the-south 16 4 18 72 80
kings-park 13 9 16 76 75
st-bernards 14 6 18 70 77
alloa-athletic 12 10 16 70 77
armadale 12 10 16 70 78
albion-rovers 11 11 16 74 87
bathgate 13 7 18 76 98
dumbarton 13 6 19 69 84
arbroath 13 6 19 64 83
nithsdale-wanderers 7 9 22 59 100 left-league""",
    "1927-28": """ayr-united 24 6 8 117 60 promoted
third-lanark 18 9 11 101 66 promoted
kings-park 16 12 10 84 68
east-fife 18 7 13 87 73
forfar-athletic 18 7 13 83 73
dundee-united 17 9 12 81 73
arthurlie 18 4 16 85 90
albion-rovers 17 4 17 79 69
east-stirlingshire 14 10 14 84 76
arbroath 16 4 18 84 86
dumbarton 16 4 18 66 72
queen-of-the-south 15 6 17 92 106
leith-athletic 13 9 16 76 71
clydebank 16 3 19 78 80
alloa-athletic 12 11 15 72 76
stenhousemuir 15 5 18 75 82
st-bernards 15 5 18 75 103
greenock-morton 13 8 17 65 82
bathgate 10 11 17 62 81
armadale 8 8 22 53 112""",
    "1928-29": """dundee-united 24 3 9 99 55 promoted
greenock-morton 21 8 7 85 49 promoted
arbroath 19 9 8 90 60
albion-rovers 18 8 10 95 67
leith-athletic 18 7 11 78 56
st-bernards 16 9 11 77 55
forfar-athletic 14 10 11 69 75
east-fife 15 6 14 88 77
queen-of-the-south 16 4 16 86 79
boness 15 5 15 62 62
dunfermline-athletic 13 7 16 66 72
east-stirlingshire 14 4 18 71 75
alloa-athletic 12 7 17 64 77
dumbarton 11 9 16 59 78
kings-park 8 13 15 60 84
clydebank 11 5 20 70 85
arthurlie 9 7 16 51 73 resigned-fixtures-stand
stenhousemuir 9 6 20 51 90
armadale 8 7 21 47 99
bathgate 0 0 0 0 0 resigned-expunged""",
    "1929-30": """leith-athletic 23 11 4 92 42 promoted
east-fife 26 5 7 114 58 promoted
albion-rovers 24 6 8 101 60
third-lanark 23 6 9 92 53
raith-rovers 18 8 12 94 67
kings-park 17 8 13 109 80
queen-of-the-south 18 6 14 65 63
forfar-athletic 18 5 15 98 95
arbroath 16 7 15 83 87
dunfermline-athletic 16 6 16 99 85
montrose 14 10 14 79 87
east-stirlingshire 16 4 18 83 75
boness 15 4 19 67 95
st-bernards 13 6 19 65 65
armadale 13 5 20 56 91
dumbarton 14 2 22 77 95
stenhousemuir 11 5 22 75 108
clydebank 7 10 21 66 92
alloa-athletic 9 6 23 55 104
brechin-city 7 4 27 57 125 bottom""",
    "1930-31": """third-lanark 27 7 4 107 42 promoted
dundee-united 21 8 9 93 54 promoted
dunfermline-athletic 20 7 11 83 50
raith-rovers 20 6 12 93 72
st-johnstone 19 6 13 76 61
queen-of-the-south 18 6 14 83 66
east-stirlingshire 17 7 14 85 74
montrose 19 3 16 75 90
albion-rovers 14 11 13 83 84
dumbarton 15 8 15 73 72
st-bernards 14 9 15 85 66
forfar-athletic 15 6 17 80 84
alloa-athletic 15 5 18 65 87
kings-park 14 6 18 78 70
arbroath 15 4 19 83 94
brechin-city 13 7 18 52 84
stenhousemuir 12 6 20 75 101
armadale 13 2 23 74 99
clydebank 10 2 26 61 108 left-league
boness 9 4 25 54 100""",
    "1931-32": """east-stirlingshire 26 3 9 111 55 promoted
st-johnstone 24 7 7 102 52 promoted
raith-rovers 20 6 12 83 65
stenhousemuir 19 8 11 88 76
st-bernards 19 7 12 81 62
forfar-athletic 19 7 12 90 79
hibernian 18 8 12 73 52
east-fife 18 5 15 107 77
queen-of-the-south 18 5 15 99 91
dunfermline-athletic 17 6 15 78 73
arbroath 17 5 16 82 78
dumbarton 14 10 14 70 60
alloa-athletic 14 7 17 73 74
boness 15 4 19 70 103
kings-park 14 5 19 97 93
albion-rovers 13 2 23 81 104
montrose 11 6 21 60 96
armadale 10 5 23 68 102
brechin-city 9 7 22 52 97
edinburgh-city-1928 5 7 26 78 146 bottom""",
}


@pytest.mark.parametrize("season", list(SCOT_DIV1_R589))
def test_r589_scottish_division_one_grid_reproduces_the_printed_table(season):
    """R-589: 20 clubs, 380 matches; every printed row is rebuilt from the grid except the listed page inconsistencies."""
    results = _rows(DATA / f"scottish_results_{season}.csv")
    assert len(results) == 380 and len({(r["home_id"], r["away_id"]) for r in results}) == 380
    calc = pack_ready.table_from_results(results)
    table = SCOT_DIV1_R589[season].splitlines()
    assert len(table) == 20 and set(calc) == {line.split()[0] for line in table}
    gaps = SCOT_DIV1_GAPS_R589.get(season, {})
    for line in table:
        club, w, d, lo, gf, ga = line.split()
        assert int(w) + int(d) + int(lo) == 38
        if club in gaps:
            assert calc[club][1:6] == list(gaps[club]), club
        else:
            assert calc[club] == [38, int(w), int(d), int(lo), int(gf), int(ga), 2 * int(w) + int(d)], club
    assert sum(int(x.split()[1]) for x in table) == sum(int(x.split()[3]) for x in table)
    assert sum(c[4] for c in calc.values()) == sum(int(r["home_goals"]) + int(r["away_goals"]) for r in results)


def test_r589_scottish_division_one_printed_goal_totals():
    """Printed goals for and against per season: equal except 1925-26 (1,338 v 1,337) and 1928-29 (1,421 v 1,411), kept as printed."""
    want = {"1925-26": (1338, 1337), "1926-27": (1421, 1421), "1927-28": (1420, 1420), "1928-29": (1421, 1411),
            "1929-30": (1392, 1392), "1930-31": (1357, 1357), "1931-32": (1452, 1452)}
    for season, text in SCOT_DIV1_R589.items():
        rows = [x.split() for x in text.splitlines()]
        assert (sum(int(x[4]) for x in rows), sum(int(x[5]) for x in rows)) == want[season], season


@pytest.mark.parametrize("season,champion,points", [("1925-26", "celtic", 58), ("1926-27", "rangers", 56), ("1927-28", "rangers", 60),
                                                    ("1928-29", "rangers", 67), ("1929-30", "rangers", 60), ("1930-31", "rangers", 60),
                                                    ("1931-32", "motherwell", 66)])
def test_r589_scottish_division_one_champions_match_the_staged_events(season, champion, points):
    calc = pack_ready.table_from_results(_rows(DATA / f"scottish_results_{season}.csv"))
    best = max(calc, key=lambda c: calc[c][6])
    assert best == champion and calc[champion][6] == points


# Division Two 1925-26 to 1931-32: no results grid on any page; the printed tables are checked for balance.
SCOT_DIV2_PLAYED_R589 = {"1928-29": {0, 32, 35, 36}}  # Bathgate expunged (0), Arthurlie resigned (32), Bo'ness 35, the rest 36
SCOT_DIV2_GOALS_R589 = {"1931-32": (1643, 1635)}  # printed totals that do not balance (kept as printed)


@pytest.mark.parametrize("season", list(SCOT_DIV2_R589))
def test_r589_scottish_division_two_tables_balance(season):
    rows = [x.split() for x in SCOT_DIV2_R589[season].splitlines()]
    assert len(rows) == 20 and len({x[0] for x in rows}) == 20
    assert {int(x[1]) + int(x[2]) + int(x[3]) for x in rows} == SCOT_DIV2_PLAYED_R589.get(season, {38})
    assert sum(int(x[1]) for x in rows) == sum(int(x[3]) for x in rows)
    gf, ga = sum(int(x[4]) for x in rows), sum(int(x[5]) for x in rows)
    assert (gf, ga) == SCOT_DIV2_GOALS_R589.get(season, (gf, gf))
    assert sum(1 for x in rows if len(x) > 6 and x[6] == "promoted") == 2


def test_r589_scottish_division_two_champions_match_the_staged_events():
    """Champions (first row) = the staged press-<year>-scottish-division-two-<club>-champions events of 1926-32."""
    want = {"1925-26": "dunfermline-athletic", "1926-27": "boness", "1927-28": "ayr-united", "1928-29": "dundee-united",
            "1929-30": "leith-athletic", "1930-31": "third-lanark", "1931-32": "east-stirlingshire"}
    for season, club in want.items():
        assert SCOT_DIV2_R589[season].splitlines()[0].split()[0] == club


# Scottish Cup: (rows, champion, [(round, date)] of the final and its replay)
CUP_R589 = {
    "1925-26": (80, "st-mirren", [("F", "1926-04-10")]),
    "1926-27": (74, "celtic", [("F", "1927-04-16")]),
    "1927-28": (69, "rangers", [("F", "1928-04-14")]),
    "1928-29": (76, "kilmarnock", [("F", "1929-04-06")]),
    "1929-30": (79, "rangers", [("F", "1930-04-12"), ("Fr", "1930-04-16")]),
    "1930-31": (77, "celtic", [("F", "1931-04-11"), ("Fr", "1931-04-15")]),
    "1931-32": (55, "rangers", [("F", "1932-04-16"), ("Fr", "1932-04-20")]),
}
CUP_ORDER_R589 = ["R1", "R2", "R3", "QF", "SF", "F"]
# 1931-32 third round: four clubs had byes (printed), so second-round winners may appear in the quarter-finals.
CUP_BYE_NEXT_R589 = {"1931-32": {"R2"}}
# Printed inconsistencies kept (kind, club or pair, round); every other winner is in the next round and every loser is out.
CUP_BREAKS_R589: dict = {}


def _cup_base_r589(rnd):
    import re
    return re.sub(r"(r\d?|rep)$", "", rnd)


def _cup_breaks_r589(season, rows):
    import re
    ties = {}
    for r in rows:
        ties.setdefault((_cup_base_r589(r["round"]), frozenset((r["home_id"], r["away_id"]))), []).append(r)
    win, lose, open_ties = {}, {}, []
    for (base, pair), ms in ties.items():
        last = ms[-1]
        adv = re.search(r"; (\S+) advanced", last["source"])
        if adv:
            w = adv.group(1)
        else:
            if last["home_goals"] == "" or int(last["home_goals"]) == int(last["away_goals"]):
                open_ties.append((base, tuple(sorted(pair))))
                continue
            w = last["home_id"] if int(last["home_goals"]) > int(last["away_goals"]) else last["away_id"]
        win.setdefault(base, set()).add(w)
        lose.setdefault(base, set()).add([c for c in pair if c != w][0])
    present = {}
    for (base, pair) in ties:
        present.setdefault(base, set()).update(pair)
    rounds = [b for b in CUP_ORDER_R589 if b in present]
    out = [("undecided", p, b) for b, p in sorted(open_ties)]
    for i, b in enumerate(rounds[:-1]):
        later = set().union(*[present[x] for x in rounds[i + 1:]])
        nxt = present[rounds[i + 1]]
        if b in CUP_BYE_NEXT_R589.get(season, set()):
            nxt = later
        out += [("winner-absent-from-next", c, b) for c in sorted(win.get(b, ())) if c not in nxt]
        out += [("loser-plays-later", c, b) for c in sorted(lose.get(b, ())) if c in later]
    return out


@pytest.mark.parametrize("season", list(CUP_R589))
def test_r589_scottish_cup_progression_and_final(season):
    """R-589: RSSSF list; every tie is decided, each winner is in the next printed round, no loser plays later (printed breaks listed)."""
    nrows, champion, finals = CUP_R589[season]
    rows = _rows(DATA / f"scottishcup_{season}.csv")
    assert len(rows) == nrows
    assert sorted(_cup_breaks_r589(season, rows), key=str) == sorted(CUP_BREAKS_R589.get(season, []), key=str)
    bases = {}
    for r in rows:
        bases.setdefault(_cup_base_r589(r["round"]), set()).add(frozenset((r["home_id"], r["away_id"])))
    assert len(bases["SF"]) == 2 and len(bases["F"]) == 1 and len(bases["QF"]) == 4 and len(bases["R3"]) <= 8
    for rnd, date in finals:
        row = next(r for r in rows if r["round"] == rnd)
        assert row["date"] == date and row["venue"] == "Hampden Park"
    last = next(r for r in rows if r["round"] == finals[-1][0])
    hg, ag = int(last["home_goals"]), int(last["away_goals"])
    assert (last["home_id"] if hg > ag else last["away_id"]) == champion


def test_r589_scottish_cup_rows_are_sane():
    import re
    for season in CUP_R589:
        y2 = int(season[:4]) + 1
        for r in _rows(DATA / f"scottishcup_{season}.csv"):
            assert r["home_id"] != r["away_id"]
            if r["date"]:
                assert f"{y2}-01-01" <= r["date"] <= f"{y2}-04-30", r
            if r["home_goals"] == "":
                assert re.search(r"printed 'wo' \(walkover\), no score; \S+ advanced", r["source"]), r
            if "aband" in r["source"]:
                assert "printed 'aband'" in r["source"]
    # the tie-count shape of the first round: 32 ties (or 31 plus a bye in 1926-27 and 1928-29... as printed)
    firsts = {s: len({frozenset((r["home_id"], r["away_id"])) for r in _rows(DATA / f"scottishcup_{s}.csv") if r["round"] == "R1"}) for s in CUP_R589}
    assert firsts == {"1925-26": 32, "1926-27": 31, "1927-28": 32, "1928-29": 32, "1929-30": 32, "1930-31": 32, "1931-32": 24}


def test_r589_scottish_cup_round_header_dates_are_not_used():
    """Only a tie's own printed date (or a final's header date) is written; semi-finals carry no date."""
    for season in CUP_R589:
        for r in _rows(DATA / f"scottishcup_{season}.csv"):
            if r["round"] in ("SF", "SFr", "QF", "R1", "R2", "R3") and "own date printed" not in r["source"]:
                assert r["date"] == "", r


def test_r589_pinned_printed_values():
    """Values kept as printed on the pages (never picked to fit a table)."""
    rows = {s: pack_ready.table_from_results(_rows(DATA / f"scottish_results_{s}.csv")) for s in ("1928-29", "1929-30")}
    # 1928-29: the page prints Dundee GA 59 (grid 69; the printed Division One GA total is 1,411 against GF 1,421).
    assert rows["1928-29"]["dundee"][1:6] == [9, 11, 18, 59, 69]
    assert [x for x in SCOT_DIV1_R589["1928-29"].splitlines() if x.startswith("dundee ")] == ["dundee 9 11 18 59 59"]
    # 1929-30: the grid's cell QPA v PAR read 4-1 in the full grid read and 1-0 in a second read of the row; the first read is kept.
    qpa_par = next(r for r in _rows(DATA / "scottish_results_1929-30.csv") if r["home_id"] == "queens-park" and r["away_id"] == "partick-thistle")
    assert (qpa_par["home_goals"], qpa_par["away_goals"]) == ("4", "1")


def test_r589_scottish_table_events_are_staged():
    """One table event per season, in the incoming folder until folded, then in the staged events."""
    import json
    ids = {f"press-{int(s[:4]) + 1}-scottish-tables-{s}" for s in CUP_R589}
    have = set()
    for p in (DATA / "staging" / "era" / "events.json", DATA / "staging" / "incoming" / "R-589" / "era" / "events.json"):
        if p.exists():
            have |= {e["id"] for e in json.loads(p.read_text(encoding="utf-8"))}
    assert ids <= have, sorted(ids - have)


def test_r589_every_csv_id_has_a_club_record():
    """Each club id in the new CSVs has a record in staging, the R-589 incoming folder (until folded) or core."""
    import json
    ids = set()
    for s in CUP_R589:
        for name in (f"scottishcup_{s}.csv", f"scottish_results_{s}.csv"):
            for r in _rows(DATA / name):
                ids |= {r["home_id"], r["away_id"]}
    for text in list(SCOT_DIV2_R589.values()):
        ids |= {x.split()[0] for x in text.splitlines()}
    have = set()
    for p in (DATA / "staging" / "clubs.json", DATA / "staging" / "incoming" / "R-589" / "clubs.json", CORE_ROOT / "core" / "clubs.json"):
        if p.exists():
            d = json.loads(p.read_text(encoding="utf-8"))
            have |= {c["id"] for c in (d if isinstance(d, list) else d.get("clubs", []))}
    assert not (ids - have), sorted(ids - have)


# ---- R-593 ----
# Scottish League 1932-33 to 1938-39 (Wikipedia season pages: Division One grids, tables of both divisions), Scottish Cup 1932-33 to 1938-39 (RSSSF).
SCOT_DIV1_R593 = {
    "1932-33": """rangers 26 10 2 113 43
motherwell 27 5 6 114 53
heart-of-midlothian 21 8 9 84 51
celtic 20 8 10 75 44
st-johnstone 17 10 11 70 55
aberdeen 18 6 14 85 58
st-mirren 18 6 14 73 60
hamilton-academical 18 6 14 90 78
queens-park 17 7 14 78 79
partick-thistle 17 6 15 75 55
falkirk 15 6 17 70 70
clyde 15 5 18 69 75
third-lanark 14 7 17 70 80
kilmarnock 13 9 16 72 86
dundee 12 9 17 60 77
ayr-united 13 4 21 62 95
cowdenbeath 10 5 23 65 111
airdrieonians 10 3 25 55 102
greenock-morton 6 9 23 49 97
east-stirlingshire 7 3 28 55 115""",
    "1933-34": """rangers 30 6 2 118 41
motherwell 29 4 5 97 45
celtic 18 11 9 78 53
queen-of-the-south 21 3 14 75 48
aberdeen 18 8 12 90 57
heart-of-midlothian 17 10 11 86 59
kilmarnock 17 9 12 73 64
ayr-united 16 10 12 87 92
st-johnstone 17 6 15 74 53
falkirk 16 6 16 73 68
hamilton-academical 15 8 15 65 79
dundee 15 6 17 68 64
partick-thistle 14 5 19 73 78
clyde 10 11 17 56 70
queens-park 13 5 20 65 85
hibernian 12 3 23 51 69
st-mirren 9 9 20 46 75
airdrieonians 10 6 22 59 103
third-lanark 8 9 21 62 103
cowdenbeath 5 5 28 58 118""",
    "1934-35": """rangers 25 5 8 96 46
celtic 24 4 10 92 45
heart-of-midlothian 20 10 8 87 51
hamilton-academical 19 10 9 87 67
st-johnstone 18 10 10 66 46
aberdeen 17 10 11 68 54
motherwell 15 10 13 83 64
dundee 16 8 14 63 63
kilmarnock 16 6 16 76 68
clyde 14 10 14 71 69
hibernian 14 8 16 59 70
queens-park 13 10 15 61 80
partick-thistle 15 5 18 61 68
airdrieonians 13 7 18 64 72
dunfermline-athletic 13 5 20 56 96
albion-rovers 10 9 19 62 77
queen-of-the-south 11 7 20 52 72
ayr-united 12 5 21 61 112
st-mirren 11 5 22 49 70
falkirk 9 6 23 58 82""",
    "1935-36": """celtic 32 2 4 115 33
rangers 27 7 4 110 43
aberdeen 26 9 3 96 50
motherwell 18 12 8 77 58
heart-of-midlothian 20 7 11 88 55
hamilton-academical 15 7 16 77 74
st-johnstone 15 7 16 70 81
kilmarnock 14 7 17 69 64
third-lanark 15 5 18 63 65
partick-thistle 12 10 16 64 72
arbroath 11 11 16 46 69
dundee 11 10 17 67 80
queens-park 11 10 17 58 75
dunfermline-athletic 12 8 18 67 92
queen-of-the-south 11 9 18 54 72
albion-rovers 13 4 21 69 92
hibernian 11 7 20 56 82
clyde 10 8 20 63 84
airdrieonians 9 9 20 68 91
ayr-united 11 3 24 53 98""",
    "1936-37": """rangers 26 9 3 88 32
aberdeen 23 8 7 89 44
celtic 22 8 8 89 58
motherwell 22 7 9 96 54
heart-of-midlothian 24 3 11 99 60
third-lanark 20 6 12 79 61
falkirk 19 6 13 98 66
hamilton-academical 18 5 15 91 96
dundee 12 15 11 58 69
clyde 16 6 16 59 70
kilmarnock 14 9 15 60 70
st-johnstone 14 8 16 74 68
partick-thistle 11 12 15 73 68
arbroath 13 5 20 57 84
queens-park 9 12 17 51 77
st-mirren 11 7 20 68 81
hibernian 6 13 19 54 83
queen-of-the-south 8 8 22 49 95
dunfermline-athletic 5 11 22 65 98
albion-rovers 5 6 27 53 116""",
    "1937-38": """celtic 27 7 4 114 42
heart-of-midlothian 26 6 6 90 50
rangers 18 13 7 75 49
falkirk 19 9 10 82 52
motherwell 17 10 11 78 69
aberdeen 15 9 14 74 59
partick-thistle 15 9 14 68 70
st-johnstone 16 7 15 78 81
third-lanark 11 13 14 68 73
hibernian 11 13 14 57 65
arbroath 11 13 14 58 79
queens-park 11 12 15 59 74
hamilton-academical 13 7 18 81 76
st-mirren 14 5 19 58 66
clyde 10 13 15 68 78
queen-of-the-south 11 11 16 58 71
ayr-united 9 15 14 66 85
kilmarnock 12 9 17 65 91
dundee 13 6 19 70 74
greenock-morton 6 3 29 64 127""",
    "1938-39": """rangers 25 9 4 112 55
celtic 20 8 10 99 53
aberdeen 20 6 12 91 61
heart-of-midlothian 20 5 13 98 70
falkirk 19 7 12 73 63
queen-of-the-south 17 9 12 70 64
hamilton-academical 18 5 15 67 71
st-johnstone 17 6 15 85 83
clyde 17 5 16 78 70
kilmarnock 15 9 14 73 86
partick-thistle 17 4 17 74 87
motherwell 16 5 17 82 86
hibernian 14 7 17 68 69
ayr-united 13 9 16 76 83
third-lanark 12 8 18 80 96
albion-rovers 12 6 20 65 90
arbroath 11 8 19 54 75
st-mirren 11 7 20 57 80
queens-park 11 5 22 57 83
raith-rovers 10 2 26 65 99""",
}

SCOT_DIV2_R593 = {
    "1932-33": """hibernian 28 4 5 99 33 promoted
queen-of-the-south 21 9 5 103 59 promoted
dunfermline-athletic 21 7 7 98 45
stenhousemuir 20 6 10 74 62
albion-rovers 20 2 13 85 59
raith-rovers 18 4 14 90 69
alloa-athletic 16 6 15 70 60
dumbarton 16 6 14 77 69
east-fife 16 4 15 93 72
st-bernards 14 6 15 73 67
kings-park 13 8 13 85 80
arbroath 14 5 15 65 62
dundee-united 14 4 17 68 72
forfar-athletic 13 4 18 71 89
brechin-city 12 4 20 71 101
leith-athletic 10 6 20 46 85
montrose 9 5 21 66 90
edinburgh-city-1928 5 4 27 44 138""",
    "1933-34": """albion-rovers 20 5 9 74 47 promoted
dunfermline-athletic 20 4 10 90 52 promoted
arbroath 20 4 10 83 53
stenhousemuir 18 4 12 70 73
greenock-morton 17 5 12 67 64
dumbarton 17 3 14 67 68
kings-park 14 8 12 78 70
raith-rovers 15 5 14 71 55
east-stirlingshire 14 7 13 65 74
st-bernards 15 4 15 75 56
forfar-athletic 13 7 14 77 71
leith-athletic 12 8 14 63 60
east-fife 12 8 14 71 76
brechin-city 13 5 16 60 70
alloa-athletic 11 9 14 55 68
montrose 11 4 19 53 81
dundee-united 10 4 20 81 88
edinburgh-city-1928 4 6 24 37 111""",
    "1934-35": """third-lanark 23 6 5 94 43 promoted
arbroath 23 4 7 78 42 promoted
st-bernards 20 7 7 103 47
dundee-united 18 6 10 105 65
stenhousemuir 17 5 12 86 80
greenock-morton 17 4 13 88 64
kings-park 18 2 14 86 71
leith-athletic 16 5 13 69 71
east-fife 16 3 15 79 73
alloa-athletic 12 10 12 67 60
forfar-athletic 13 8 13 77 73
cowdenbeath 13 6 15 84 75
raith-rovers 13 3 18 68 73
east-stirlingshire 11 7 16 57 76
brechin-city 10 6 18 51 98
dumbarton 9 4 21 60 105
montrose 7 6 21 58 105
edinburgh-city-1928 3 2 29 44 133""",
    "1935-36": """falkirk 28 3 3 132 34 promoted
st-mirren 25 2 7 114 41 promoted
greenock-morton 21 6 7 117 60
alloa-athletic 19 6 9 65 51
st-bernards 18 4 12 106 78
east-fife 16 6 12 86 79
dundee-united 16 5 13 108 81
east-stirlingshire 13 8 13 70 75
leith-athletic 15 3 16 67 77
cowdenbeath 13 5 16 76 77
stenhousemuir 13 3 18 59 78
montrose 13 3 18 58 82
forfar-athletic 10 7 17 60 81
kings-park 11 5 18 55 109
edinburgh-city-1928 8 9 17 57 83
brechin-city 8 6 20 57 96
raith-rovers 9 3 22 60 96
dumbarton 5 6 23 52 121""",
    "1936-37": """ayr-united 25 4 5 122 49 promoted
greenock-morton 23 5 6 110 42 promoted
st-bernards 22 4 8 100 51
airdrieonians 18 8 8 85 60
east-fife 15 8 11 76 51
cowdenbeath 14 10 10 75 59
east-stirlingshire 18 2 14 81 78
raith-rovers 16 4 14 72 66
alloa-athletic 13 7 14 64 65
stenhousemuir 14 4 16 82 86
leith-athletic 13 5 16 62 65
forfar-athletic 11 8 15 73 89
montrose 11 6 17 65 98
dundee-united 9 9 16 72 97
dumbarton 11 5 18 57 83
brechin-city 8 9 17 64 98
kings-park 11 3 20 61 106
edinburgh-city-1928 2 3 29 42 120""",
    "1937-38": """raith-rovers 27 5 2 142 54 promoted
albion-rovers 20 8 6 97 50 promoted
airdrieonians 21 5 8 100 53
st-bernards 20 5 9 75 49
cowdenbeath 17 9 8 115 71
east-fife 19 5 10 94 61
dumbarton 17 5 12 85 66
stenhousemuir 17 5 12 87 78
dunfermline-athletic 17 5 12 82 76
leith-athletic 16 5 13 71 56
alloa-athletic 11 4 19 78 106
kings-park 11 4 19 64 96
east-stirlingshire 9 7 18 55 95
dundee-united 9 5 20 69 104
forfar-athletic 8 6 20 67 100
montrose 7 8 19 56 88
edinburgh-city-1928 7 3 24 77 125
brechin-city 5 2 27 53 139""",
    "1938-39": """cowdenbeath 28 4 2 120 45 promoted
alloa-athletic 22 4 8 91 46 promoted
east-fife 21 6 7 99 61
airdrieonians 21 5 8 85 57
dunfermline-athletic 18 5 11 99 78
dundee 15 7 12 99 63
st-bernards 15 6 13 39 39
stenhousemuir 15 5 14 74 69
dundee-united 15 3 16 78 69
brechin-city 11 9 14 82 106
dumbarton 9 12 13 68 76
greenock-morton 11 6 17 74 88
kings-park 12 2 20 87 92
montrose 10 5 19 82 96
forfar-athletic 11 3 20 74 138
leith-athletic 10 4 20 57 83
east-stirlingshire 9 4 21 89 130
edinburgh-city-1928 6 4 24 58 119""",
}


# Printed rows the page's own grid does not reproduce: club -> (W, D, L, GF, GA) computed from the grid (the printed row is in the table above).
SCOT_DIV1_GAPS_R593 = {
    "1933-34": {"queen-of-the-south": (21, 3, 14, 75, 78)},  # printed GA 48 (the printed GA column sums to 1,424 v GF 1,454)
    "1936-37": {"aberdeen": (23, 8, 7, 89, 43),  # Hearts v Rangers decided 5-2 (PM, R-593 fold)
                "falkirk": (19, 6, 13, 97, 66), "partick-thistle": (11, 12, 15, 72, 68), "queen-of-the-south": (8, 8, 22, 49, 94)},
    "1937-38": {"aberdeen": (15, 9, 14, 72, 59), "clyde": (10, 13, 15, 68, 76)},
    "1938-39": {"queen-of-the-south": (17, 9, 12, 69, 64), "st-johnstone": (17, 6, 15, 85, 82)},
}


@pytest.mark.parametrize("season", list(SCOT_DIV1_R593))
def test_r593_scottish_division_one_grid_reproduces_the_printed_table(season):
    """R-593: 20 clubs, 380 matches; every printed row is rebuilt from the grid except the listed page inconsistencies."""
    results = _rows(DATA / f"scottish_results_{season}.csv")
    assert len(results) == 380 and len({(r["home_id"], r["away_id"]) for r in results}) == 380
    calc = pack_ready.table_from_results(results)
    table = SCOT_DIV1_R593[season].splitlines()
    assert len(table) == 20 and set(calc) == {line.split()[0] for line in table}
    gaps = SCOT_DIV1_GAPS_R593.get(season, {})
    for line in table:
        club, w, d, lo, gf, ga = line.split()
        assert int(w) + int(d) + int(lo) == 38
        if club in gaps:
            assert calc[club][1:6] == list(gaps[club]), club
            assert calc[club][1:4] == [int(w), int(d), int(lo)], club
        else:
            assert calc[club] == [38, int(w), int(d), int(lo), int(gf), int(ga), 2 * int(w) + int(d)], club
    assert sum(int(x.split()[1]) for x in table) == sum(int(x.split()[3]) for x in table)
    assert sum(c[4] for c in calc.values()) == sum(int(r["home_goals"]) + int(r["away_goals"]) for r in results)


def test_r593_scottish_division_one_printed_goal_totals():
    """Printed goals for and against per season: equal except 1933-34 (1,454 v 1,424), kept as printed; the grids total 2, 2 and 1 goals less in 1936-37, 1937-38 and 1938-39."""
    want = {"1932-33": (1484, 1484), "1933-34": (1454, 1424), "1934-35": (1372, 1372), "1935-36": (1430, 1430),
            "1936-37": (1450, 1450), "1937-38": (1431, 1431), "1938-39": (1524, 1524)}
    grid = {"1932-33": 1484, "1933-34": 1454, "1934-35": 1372, "1935-36": 1430, "1936-37": 1448, "1937-38": 1429, "1938-39": 1523}
    for season, text in SCOT_DIV1_R593.items():
        rows = [x.split() for x in text.splitlines()]
        assert (sum(int(x[4]) for x in rows), sum(int(x[5]) for x in rows)) == want[season], season
        results = _rows(DATA / f"scottish_results_{season}.csv")
        assert sum(int(r["home_goals"]) + int(r["away_goals"]) for r in results) == grid[season]


@pytest.mark.parametrize("season,champion,points", [("1932-33", "rangers", 62), ("1933-34", "rangers", 66), ("1934-35", "rangers", 55),
                                                    ("1935-36", "celtic", 66), ("1936-37", "rangers", 61), ("1937-38", "celtic", 61),
                                                    ("1938-39", "rangers", 59)])
def test_r593_scottish_division_one_champions_match_the_staged_events(season, champion, points):
    calc = pack_ready.table_from_results(_rows(DATA / f"scottish_results_{season}.csv"))
    best = max(calc, key=lambda c: calc[c][6])
    assert best == champion and calc[champion][6] == points


# Division Two 1932-33 to 1938-39: no results grid on any page; the printed tables are checked for balance.
SCOT_DIV2_PLAYED_R593 = {"1932-33": {34, 35, 36, 37}}  # Armadale and Bo'ness expelled and expunged (not listed); unequal games as printed


@pytest.mark.parametrize("season", list(SCOT_DIV2_R593))
def test_r593_scottish_division_two_tables_balance(season):
    rows = [x.split() for x in SCOT_DIV2_R593[season].splitlines()]
    assert len(rows) == 18 and len({x[0] for x in rows}) == 18
    assert {int(x[1]) + int(x[2]) + int(x[3]) for x in rows} <= SCOT_DIV2_PLAYED_R593.get(season, {34})
    if season == "1932-33":
        # printed unbalanced (two reads agree): W 280 v L 264, GF 1,378 v GA 1,312
        assert (sum(int(x[1]) for x in rows), sum(int(x[3]) for x in rows)) == (280, 264)
        assert (sum(int(x[4]) for x in rows), sum(int(x[5]) for x in rows)) == (1378, 1312)
    else:
        assert sum(int(x[1]) for x in rows) == sum(int(x[3]) for x in rows)
        assert sum(int(x[4]) for x in rows) == sum(int(x[5]) for x in rows)
    assert sum(1 for x in rows if len(x) > 6 and x[6] == "promoted") == 2


def test_r593_scottish_division_two_champions_match_the_staged_events():
    """Champions (first row) = the staged press-<year>-scottish-division-two-<club>-champions events of 1933-39."""
    want = {"1932-33": "hibernian", "1933-34": "albion-rovers", "1934-35": "third-lanark", "1935-36": "falkirk",
            "1936-37": "ayr-united", "1937-38": "raith-rovers", "1938-39": "cowdenbeath"}
    for season, club in want.items():
        assert SCOT_DIV2_R593[season].splitlines()[0].split()[0] == club


def test_r593_pinned_printed_values():
    """Values kept as printed on the pages (never picked to fit a table)."""
    # 1933-34 Queen of the South: printed GA 48, grid 78 (both row and column read twice); printed column sums 1,454 v 1,424.
    assert [x for x in SCOT_DIV1_R593["1933-34"].splitlines() if x.startswith("queen-of-the-south ")] == ["queen-of-the-south 21 3 14 75 48"]
    # 1938-39 Division Two: St Bernard's printed 39-39 for a balanced division.
    assert [x for x in SCOT_DIV2_R593["1938-39"].splitlines() if x.startswith("st-bernards ")] == ["st-bernards 15 6 13 39 39"]
    # 1936-37 grid cells read twice on the 18 pair cells that carry the 3-goal gap
    r = {(x["home_id"], x["away_id"]): (x["home_goals"], x["away_goals"]) for x in _rows(DATA / "scottish_results_1936-37.csv")}
    assert r[("heart-of-midlothian", "rangers")] == ("5", "2") and r[("rangers", "heart-of-midlothian")] == ("0", "1")
    assert r[("partick-thistle", "aberdeen")] == ("0", "2") and r[("queen-of-the-south", "partick-thistle")] == ("3", "3")


# Scottish Cup: (rows, champion, [(round, date)] of the final and its replay)
CUP_R593 = {
    "1932-33": (62, "celtic", [("F", "1933-04-15")]),
    "1933-34": (60, "rangers", [("F", "1934-04-21")]),
    "1934-35": (63, "rangers", [("F", "1935-04-20")]),
    "1935-36": (62, "rangers", [("F", "1936-04-18")]),
    "1936-37": (62, "celtic", [("F", "1937-04-24")]),
    "1937-38": (65, "east-fife", [("F", "1938-04-23"), ("Fr", "1938-04-27")]),
    "1938-39": (62, "clyde", [("F", "1939-04-22")]),
}
CUP_ORDER_R593 = ["R1", "R2", "R3", "QF", "SF", "F"]
# Printed byes: winners that skip the next printed round (they enter the round after). Listed so a missing winner is never silent.
CUP_BYES_R593 = {
    "1932-33": {"R2": ["albion-rovers", "clyde", "hibernian", "stenhousemuir"]},
    "1933-34": {"R1": ["queen-of-the-south"], "R2": ["st-johnstone", "st-mirren"]},
    "1934-35": {"R1": ["buckie-thistle"], "R2": ["celtic", "motherwell"]},
    "1935-36": {"R1": ["dumbarton"], "R2": ["dunfermline-athletic", "falkirk"]},
    "1936-37": {"R1": ["greenock-morton"], "R2": ["aberdeen", "queen-of-the-south"]},
    "1937-38": {"R1": ["kilmarnock"], "R2": ["rangers", "st-bernards"]},
    "1938-39": {"R1": ["alloa-athletic"], "R2": ["hibernian", "queen-of-the-south"]},
}


def _cup_base_r593(rnd):
    import re
    return re.sub(r"(r\d?|rep)$", "", rnd)


def _cup_breaks_r593(rows):
    import re
    ties = {}
    for r in rows:
        ties.setdefault((_cup_base_r593(r["round"]), frozenset((r["home_id"], r["away_id"]))), []).append(r)
    win, lose, open_ties, present = {}, {}, [], {}
    for (base, pair), ms in ties.items():
        last = ms[-1]
        adv = re.search(r"; (\S+) advanced", last["source"])
        if adv:
            w = adv.group(1)
        else:
            if int(last["home_goals"]) == int(last["away_goals"]):
                open_ties.append((base, tuple(sorted(pair))))
                continue
            w = last["home_id"] if int(last["home_goals"]) > int(last["away_goals"]) else last["away_id"]
        win.setdefault(base, set()).add(w)
        lose.setdefault(base, set()).add([c for c in pair if c != w][0])
        present.setdefault(base, set()).update(pair)
    rounds = [b for b in CUP_ORDER_R593 if b in present]
    byes, later_losers = {}, []
    for i, b in enumerate(rounds[:-1]):
        later = set().union(*[present[x] for x in rounds[i + 1:]])
        byes[b] = sorted(c for c in win[b] if c not in present[rounds[i + 1]])
        later_losers += [(c, b) for c in sorted(lose[b]) if c in later]
    return open_ties, byes, later_losers, present


@pytest.mark.parametrize("season", list(CUP_R593))
def test_r593_scottish_cup_progression_and_final(season):
    """R-593: RSSSF list; every tie is decided, each winner is in the next printed round or a printed bye, no loser plays later."""
    nrows, champion, finals = CUP_R593[season]
    rows = _rows(DATA / f"scottishcup_{season}.csv")
    assert len(rows) == nrows
    open_ties, byes, later_losers, present = _cup_breaks_r593(rows)
    assert open_ties == [] and later_losers == []
    assert {b: v for b, v in byes.items() if v} == CUP_BYES_R593[season]
    ties = {b: len({frozenset((r["home_id"], r["away_id"])) for r in rows if _cup_base_r593(r["round"]) == b}) for b in CUP_ORDER_R593}
    assert ties["SF"] == 2 and ties["F"] == 1 and ties["QF"] == 4 and ties["R3"] <= 8
    for rnd, date in finals:
        row = next(r for r in rows if r["round"] == rnd)
        assert row["date"] == date and row["venue"] == "Hampden Park"
    last = next(r for r in rows if r["round"] == finals[-1][0])
    hg, ag = int(last["home_goals"]), int(last["away_goals"])
    assert (last["home_id"] if hg > ag else last["away_id"]) == champion


def test_r593_scottish_cup_rows_are_sane():
    import re
    for season in CUP_R593:
        y2 = int(season[:4]) + 1
        for r in _rows(DATA / f"scottishcup_{season}.csv"):
            assert r["home_id"] != r["away_id"]
            if r["date"]:
                assert f"{y2}-01-01" <= r["date"] <= f"{y2}-04-30", r
            if r["home_goals"] == "":
                assert re.search(r"printed 'wo' \(walkover\), no score; \S+ advanced", r["source"]), r
    # first-round tie counts as printed
    firsts = {s: len({frozenset((r["home_id"], r["away_id"])) for r in _rows(DATA / f"scottishcup_{s}.csv") if r["round"] == "R1"}) for s in CUP_R593}
    assert firsts == {"1932-33": 24, "1933-34": 27, "1934-35": 27, "1935-36": 27, "1936-37": 27, "1937-38": 27, "1938-39": 27}


def test_r593_scottish_cup_round_header_dates_are_not_used():
    """Only a tie's own printed date (or a final's header date) is written; semi-finals and quarter-finals carry none."""
    for season in CUP_R593:
        for r in _rows(DATA / f"scottishcup_{season}.csv"):
            if r["round"] in ("SF", "SFr", "SFr2", "QF"):
                assert r["date"] == "" or "own date printed" in r["source"], r
            if "own date" not in r["source"] and "(a final)" not in r["source"]:
                assert r["date"] == "", r


def test_r593_scottish_cup_pinned_printed_values():
    rows = {s: _rows(DATA / f"scottishcup_{s}.csv") for s in CUP_R593}
    # 1935-36 first round: Berwick Rangers v Celtic printed 'wo' (walkover): Celtic play the second round
    wo = [r for r in rows["1935-36"] if r["home_goals"] == ""]
    assert [(r["home_id"], r["away_id"]) for r in wo] == [("berwick-rangers", "celtic")]
    # 1934-35 second round: King's Park v Ayr United needed a replay, a second replay and a third replay
    kp = [r for r in rows["1934-35"] if {r["home_id"], r["away_id"]} == {"kings-park", "ayr-united"}]
    assert [(r["round"], r["home_goals"], r["away_goals"]) for r in kp] == [("R2", "1", "1"), ("R2r", "2", "2"), ("R2r2", "4", "4"), ("R2r3", "2", "1")]
    # 1937-38 semi-final: East Fife v St Bernard's took a replay and a second replay (all at Tynecastle)
    sf = [r for r in rows["1937-38"] if r["round"].startswith("SF") and "east-fife" in (r["home_id"], r["away_id"])]
    assert [(r["round"], r["home_goals"], r["away_goals"]) for r in sf] == [("SF", "1", "1"), ("SFr", "1", "1"), ("SFr2", "2", "1")]
    # 1936-37 second round: Heart of Midlothian 15-0 King's Park (printed '!')
    assert any(r["home_id"] == "heart-of-midlothian" and (r["home_goals"], r["away_goals"]) == ("15", "0") and "'!'" in r["source"] for r in rows["1936-37"])


def test_r593_scottish_table_events_are_staged():
    """One table event per season, in the incoming folder until folded, then in the staged events."""
    import json
    ids = {f"press-{int(s[:4]) + 1}-scottish-tables-{s}" for s in CUP_R593}
    have = set()
    for p in (DATA / "staging" / "era" / "events.json", DATA / "staging" / "incoming" / "R-593" / "era" / "events.json"):
        if p.exists():
            have |= {e["id"] for e in json.loads(p.read_text(encoding="utf-8"))}
    assert ids <= have, sorted(ids - have)


def test_r593_every_csv_id_has_a_club_record():
    """Each club id in the new CSVs has a record in staging, the R-593 incoming folder (until folded) or core."""
    import json
    ids = set()
    for s in CUP_R593:
        for name in (f"scottishcup_{s}.csv", f"scottish_results_{s}.csv"):
            for r in _rows(DATA / name):
                ids |= {r["home_id"], r["away_id"]}
    for text in list(SCOT_DIV2_R593.values()):
        ids |= {x.split()[0] for x in text.splitlines()}
    have = set()
    for p in (DATA / "staging" / "clubs.json", DATA / "staging" / "incoming" / "R-593" / "clubs.json", CORE_ROOT / "core" / "clubs.json"):
        if p.exists():
            d = json.loads(p.read_text(encoding="utf-8"))
            have |= {c["id"] for c in (d if isinstance(d, list) else d.get("clubs", []))}
    assert not (ids - have), sorted(ids - have)


# Dated rows: only rows whose home, away and score all match a Celtic or Rangers season-page list carry a date.
DATED_R593 = {"1932-33": 73, "1933-34": 72, "1934-35": 70, "1935-36": 73, "1936-37": 73, "1937-38": 71, "1938-39": 72}


@pytest.mark.parametrize("season", list(DATED_R593))
def test_r593_scottish_division_one_dates_come_from_celtic_and_rangers_pages(season):
    y1 = int(season[:4])
    rows = _rows(DATA / f"scottish_results_{season}.csv")
    dated = [r for r in rows if r["date"]]
    assert len(dated) == DATED_R593[season]
    for r in dated:
        assert f"{y1}-08-01" <= r["date"] <= f"{y1 + 1}-05-15", r
        who = "Rangers" if "rangers" in (r["home_id"], r["away_id"]) else "Celtic"
        assert f";date:https://en.wikipedia.org/wiki/{y1}%E2%80%93{season[5:]}_{who}_F.C._season" in r["source"], r
        assert "celtic" in (r["home_id"], r["away_id"]) or "rangers" in (r["home_id"], r["away_id"])
    # every Celtic v Rangers fixture is dated (both clubs' pages list it)
    old_firm = [r for r in rows if {r["home_id"], r["away_id"]} == {"celtic", "rangers"}]
    assert len(old_firm) == 2 and all(r["date"] for r in old_firm)
    # no club plays twice on one date
    seen = set()
    for r in dated:
        for c in (r["home_id"], r["away_id"]):
            assert (c, r["date"]) not in seen, (c, r["date"])
            seen.add((c, r["date"]))


def test_r593_pinned_cross_source_differences():
    """Where a club-page list and the grid differ, the grid cell stays as read and the row stays undated."""
    r = {(x["home_id"], x["away_id"]): x for x in _rows(DATA / "scottish_results_1936-37.csv")}
    # the Rangers page lists Heart of Midlothian 5-2 Rangers on 1936-12-05; the grid prints 4-2 (read twice); 5-2 reproduces both
    # printed rows (Hearts GF 99, Rangers GA 32), so the PM set 5-2 at the R-593 fold (R-471/R-493 rule)
    cell = r[("heart-of-midlothian", "rangers")]
    assert (cell["home_goals"], cell["away_goals"], cell["date"]) == ("5", "2", "1936-12-05")
    # 1938-39: the Rangers page lists Motherwell 1-5 Rangers (grid 0-5) and Aberdeen 2-5 Rangers (grid: Rangers 5-2 Aberdeen at home): undated
    r = {(x["home_id"], x["away_id"]): x for x in _rows(DATA / "scottish_results_1938-39.csv")}
    cell = r[("motherwell", "rangers")]
    assert (cell["home_goals"], cell["away_goals"], cell["date"]) == ("0", "5", "")
    assert r[("rangers", "aberdeen")]["date"] == "" and (r[("rangers", "aberdeen")]["home_goals"], r[("rangers", "aberdeen")]["away_goals"]) == ("5", "2")


# ---- R-592 ----
# Irish League, Irish Cup, League of Ireland, FAI Cup and Welsh Cup 1925-26 to 1938-39 (Wikipedia grids and cup pages, RSSSF wal1926 to wal1939).
# Printed tables: "club W D L GF GA", in table order.
IRISH_TABLES_R592 = {
    "1925-26": ("belfast-celtic 16 1 5 52 38;glentoran 13 4 5 53 31;larne 11 5 6 45 33;ards 11 4 7 56 42;distillery 10 5 7 37 35;"
        "queens-island 9 5 8 42 37;glenavon 10 3 9 36 37;linfield 8 5 9 47 46;portadown 7 7 8 43 41;newry-town 5 5 12 33 53;"
        "cliftonville 4 6 12 29 39;barn 2 2 18 25 66"),
    "1926-27": ("belfast-celtic 15 7 0 66 26;queens-island 12 6 4 46 34;distillery 12 5 5 56 36;glentoran 11 5 6 56 48;"
        "ards 9 7 6 42 42;larne 10 4 8 55 50;linfield 8 6 8 41 35;portadown 7 4 11 50 48;newry-town 6 5 11 39 48;"
        "cliftonville 7 3 12 32 40;glenavon 4 3 15 33 57;barn 2 3 17 35 87"),
    "1927-28": ("belfast-celtic 20 5 1 101 35;linfield 18 5 3 88 34;newry-town 13 7 6 55 30;larne 13 4 9 63 55;glentoran 12 5 9 63 65;"
        "coleraine 12 3 11 57 60;distillery 9 7 10 45 44;portadown 10 3 13 61 58;glenavon 9 5 12 63 68;bangor-ni 9 5 12 57 69;"
        "ards 8 5 13 54 69;queens-island 5 7 14 46 70;barn 5 4 17 38 91;cliftonville 5 3 18 29 72"),
    "1928-29": ("belfast-celtic 22 4 0 116 23;linfield 19 1 6 88 44;glentoran 15 3 8 82 62;distillery 15 2 9 71 58;"
        "coleraine 13 4 9 63 53;ballymena 10 8 8 64 54;bangor-ni 10 6 10 49 54;glenavon 8 8 10 61 63;ards 9 5 12 55 64;"
        "newry-town 9 4 13 47 58;portadown 10 2 14 52 76;larne 8 4 14 51 72;cliftonville 3 4 19 32 73;"
        "queens-island 2 3 21 53 130"),
    "1929-30": ("linfield 19 4 3 94 46;glentoran 16 4 6 79 53;coleraine 14 4 8 66 47;belfast-celtic 13 4 9 68 57;"
        "ballymena 13 3 10 65 46;bangor-ni 12 5 9 61 58;derry-city 12 5 9 52 55;glenavon 12 3 11 70 63;"
        "distillery 12 3 11 65 61;portadown 7 7 12 68 90;newry-town 9 1 16 51 66;ards 6 6 14 47 77;larne 5 3 18 47 77;"
        "cliftonville 5 2 19 40 77"),
    "1930-31": ("glentoran 22 3 1 96 39;linfield 16 6 4 73 42;belfast-celtic 16 4 6 75 52;distillery 15 4 7 82 46;"
        "ballymena 13 5 8 75 50;ards 11 5 10 68 69;derry-city 10 4 12 50 61;cliftonville 11 2 13 54 70;portadown 7 5 14 63 73;"
        "bangor-ni 7 5 14 62 75;glenavon 8 3 15 47 75;coleraine 6 6 14 48 56;larne 6 6 14 44 74;newry-town 4 2 20 45 100"),
    "1931-32": ("linfield 19 3 4 77 34;derry-city 16 6 4 61 30;belfast-celtic 14 5 7 56 35;coleraine 13 6 7 67 54;"
        "glentoran 12 7 7 73 54;ballymena 12 5 9 67 41;cliftonville 11 5 10 59 55;distillery 8 7 11 57 68;"
        "portadown 8 6 12 54 63;newry-town 9 4 13 43 53;larne 6 7 13 47 85;ards 7 4 15 52 82;glenavon 6 5 15 42 74;"
        "bangor-ni 3 6 17 41 68"),
    "1932-33": ("belfast-celtic 19 3 4 81 34;distillery 18 3 5 75 47;linfield 17 4 5 83 34;derry-city 16 1 9 59 39;"
        "glentoran 14 4 8 74 61;bangor-ni 13 2 11 60 56;coleraine 11 5 10 69 50;ballymena 11 4 11 56 58;glenavon 7 4 15 56 59;"
        "portadown 8 2 16 37 72;larne 8 1 17 55 88;ards 6 5 15 51 83;cliftonville 5 6 15 54 74;newry-town 5 4 17 47 102"),
    "1933-34": ("linfield 22 2 2 88 21;belfast-celtic 17 3 6 74 42;glentoran 16 3 7 59 36;distillery 14 3 9 61 41;"
        "ballymena 12 6 8 59 46;ards 11 5 10 47 46;portadown 10 5 11 41 52;glenavon 10 4 12 45 54;derry-city 8 7 11 37 38;"
        "cliftonville 11 0 15 50 78;bangor-ni 7 4 15 43 58;coleraine 7 3 16 40 61;newry-town 5 6 15 37 71;larne 4 5 17 37 74"),
    "1934-35": ("linfield 21 4 1 76 19;derry-city 18 4 4 64 32;belfast-celtic 17 3 6 96 36;glentoran 16 4 6 70 42;"
        "portadown 14 5 7 56 38;distillery 11 5 10 47 44;larne 11 5 10 48 52;glenavon 7 7 12 43 55;newry-town 9 1 16 63 73;"
        "ballymena-united-fc 7 5 14 48 65;cliftonville 8 3 15 45 69;coleraine 7 2 17 43 66;ards 5 3 18 45 91;"
        "bangor-ni 2 7 17 36 98"),
    "1935-36": ("belfast-celtic 20 3 3 66 23;derry-city 18 5 3 71 36;linfield 17 4 5 72 28;newry-town 14 5 7 80 50;"
        "glentoran 12 3 11 57 50;distillery 11 5 10 51 52;larne 11 4 11 49 65;portadown 9 5 12 53 58;cliftonville 9 5 12 49 61;"
        "ballymena-united-fc 7 5 14 41 59;bangor-ni 8 3 15 47 72;glenavon 6 5 15 40 56;coleraine 5 5 16 28 44;"
        "ards 5 3 18 44 94"),
    "1936-37": ("belfast-celtic 20 4 2 86 21;derry-city 20 3 3 85 37;linfield 20 2 4 85 25;portadown 14 4 8 49 38;larne 13 2 11 63 57;"
        "newry-town 12 3 11 59 48;glentoran 11 3 12 65 65;cliftonville 9 6 11 56 64;glenavon 10 1 15 56 59;"
        "bangor-ni 8 3 15 40 80;ards 8 2 16 42 73;coleraine 6 5 15 24 61;distillery 6 2 18 36 65;"
        "ballymena-united-fc 4 2 20 34 87"),
    "1937-38": ("belfast-celtic 18 5 3 88 24;derry-city 20 1 5 81 40;portadown 16 5 5 67 32;linfield 16 5 5 78 38;"
        "ballymena-united-fc 14 5 7 72 55;glentoran 15 2 9 64 57;newry-town 10 6 10 63 49;distillery 10 6 10 51 61;"
        "ards 7 4 15 43 66;glenavon 6 5 15 36 65;bangor-ni 7 2 17 39 62;larne 6 3 17 48 87;coleraine 5 5 16 40 75;"
        "cliftonville 2 6 18 27 86"),
    "1938-39": ("belfast-celtic 19 2 5 97 32;ballymena-united-fc 15 5 6 63 54;derry-city 15 3 8 84 47;portadown 15 3 8 84 56;"
        "linfield 14 2 10 58 40;glentoran 14 1 11 65 69;glenavon 12 4 10 67 57;ards 11 6 9 63 66;newry-town 9 8 9 43 48;"
        "distillery 9 4 13 53 56;larne 8 4 14 45 73;bangor-ni 6 7 13 37 71;cliftonville 5 2 19 38 81;coleraine 3 3 20 40 87"),
}

FAI_TABLES_R592 = {
    "1925-26": ("shelbourne 14 3 1 65 23;shamrock-rovers 13 3 2 62 21;fordsons 12 1 5 58 31;bohemians 10 2 6 50 28;jacobs 7 4 7 40 48;"
        "brideville 6 4 8 36 53;athlone-town 7 1 10 46 56;st-jamess-gate 4 3 11 33 48;bray-unknowns 4 3 11 34 55;"
        "pioneers 1 0 17 21 82"),
    "1926-27": ("shamrock-rovers 14 4 0 60 20;shelbourne 13 3 2 63 24;bohemians 10 5 3 36 24;fordsons 7 3 8 34 32;"
        "athlone-town 6 5 7 41 43;bray-unknowns 6 1 11 37 58;jacobs 5 3 10 23 47;dundalk-gnr 3 6 9 30 40;"
        "st-jamess-gate 5 2 11 30 49;brideville 2 6 10 22 39"),
    "1927-28": ("bohemians 15 1 2 53 20;shelbourne 13 2 3 67 24;shamrock-rovers 9 7 2 41 18;fordsons 9 4 5 46 34;"
        "dundalk-gnr 9 3 6 44 36;brideville 7 5 6 37 33;st-jamess-gate 5 4 9 28 42;jacobs 2 5 11 20 46;"
        "bray-unknowns 1 4 13 29 70;athlone-town 2 1 15 19 61"),
    "1928-29": ("shelbourne 16 1 1 49 12;bohemians 15 2 1 61 23;shamrock-rovers 10 4 4 58 28;drumcondra 7 4 7 28 31;"
        "dundalk-gnr 7 3 8 43 44;st-jamess-gate 5 4 9 37 44;fordsons 5 3 10 27 36;brideville 4 3 11 28 57;jacobs 2 6 10 26 48;"
        "bray-unknowns 2 4 12 24 58"),
    "1929-30": ("bohemians 14 2 2 51 18;shelbourne 14 1 3 59 25;shamrock-rovers 12 2 4 44 22;fordsons 8 3 7 33 33;"
        "brideville 8 3 7 34 39;dundalk-gnr 6 3 9 38 36;drumcondra 5 5 8 26 37;bray-unknowns 4 5 9 34 48;"
        "st-jamess-gate 4 3 11 30 38;jacobs 0 3 15 23 76"),
    "1930-31": ("shelbourne 13 5 4 52 22;dundalk-gnr 11 6 5 64 43;bohemians 10 7 5 45 32;fordsons 12 3 7 55 45;"
        "dolphin-fc-dublin 11 4 7 51 43;brideville 10 6 6 49 44;shamrock-rovers 9 5 8 54 49;bray-unknowns 8 4 10 41 45;"
        "waterford-fc 8 3 11 43 52;st-jamess-gate 7 4 11 36 48;drumcondra 5 5 12 33 49;jacobs 1 2 19 21 72"),
    "1931-32": ("shamrock-rovers 13 6 3 70 34;fordsons 10 9 3 57 27;waterford-fc 12 4 6 64 42;dundalk-gnr 11 5 6 56 31;"
        "bohemians 12 3 7 43 35;shelbourne 10 6 6 43 34;dolphin-fc-dublin 11 3 8 65 44;bray-unknowns 9 5 8 45 51;"
        "drumcondra 6 5 11 33 48;brideville 6 3 13 27 47;st-jamess-gate 4 2 16 27 62;jacobs 1 3 18 15 90"),
    "1932-33": ("dundalk-gnr 13 3 2 44 21;shamrock-rovers 11 2 5 48 32;shelbourne 10 3 5 45 26;fordsons 10 1 7 35 35;"
        "bray-unknowns 6 7 5 29 29;st-jamess-gate 8 1 9 39 41;cork-bohemians 4 6 8 30 38;dolphin-fc-dublin 5 4 9 28 39;"
        "bohemians 4 5 9 24 40;drumcondra 1 4 13 22 43"),
    "1933-34": ("bohemians 11 5 2 38 23;fordsons 11 4 3 47 26;shamrock-rovers 9 4 5 28 23;dundalk-gnr 9 3 6 33 25;"
        "dolphin-fc-dublin 7 3 8 23 21;shelbourne 6 5 7 22 25;drumcondra 6 4 8 27 28;st-jamess-gate 5 3 10 26 32;"
        "bray-unknowns 6 1 11 26 44;cork-bohemians 2 4 12 18 41"),
    "1934-35": ("dolphin-fc-dublin 12 4 2 48 21;st-jamess-gate 12 3 3 46 33;sligo-rovers-fc 8 4 6 44 30;bohemians 9 2 7 44 36;"
        "dundalk-gnr 8 4 6 37 32;shamrock-rovers 5 6 7 27 33;bray-unknowns 6 3 9 39 56;waterford-fc 4 4 10 43 54;"
        "drumcondra 4 4 10 22 39;fordsons 3 4 11 30 46"),
    "1935-36": ("bohemians 17 2 3 73 27;dolphin-fc-dublin 15 3 4 66 38;fordsons 14 3 5 61 38;reds-united 12 1 9 45 47;"
        "waterford-fc 9 5 8 58 53;shamrock-rovers 10 2 10 61 58;dundalk-gnr 9 3 10 43 39;sligo-rovers-fc 9 3 10 48 47;"
        "drumcondra 9 2 11 45 53;st-jamess-gate 8 3 11 47 42;brideville 4 3 15 35 64;bray-unknowns 1 0 21 23 99"),
    "1936-37": ("sligo-rovers-fc 16 2 4 68 30;dundalk-gnr 10 4 8 41 34;waterford-fc 12 0 10 59 49;bray-unknowns 10 4 8 30 39;"
        "st-jamess-gate 9 5 8 63 43;drumcondra 10 3 9 41 47;bohemians 10 2 10 54 56;shelbourne 9 3 10 53 48;"
        "shamrock-rovers 8 3 11 46 55;dolphin-fc-dublin 7 4 11 33 59;fordsons 7 3 12 51 60;brideville 6 3 13 32 51"),
    "1937-38": ("shamrock-rovers 14 4 4 71 47;waterford-fc 13 5 4 76 40;dundalk-gnr 13 4 5 53 29;brideville 12 5 5 51 35;"
        "st-jamess-gate 13 1 8 65 40;sligo-rovers-fc 7 5 10 55 61;shelbourne 6 6 10 36 47;bray-unknowns 8 2 12 37 56;"
        "bohemians 7 3 12 55 60;limerick-fc 6 5 11 34 43;fordsons 6 1 15 38 78;drumcondra 5 3 14 32 67"),
    "1938-39": ("shamrock-rovers 16 4 2 60 32;sligo-rovers-fc 10 7 5 50 31;dundalk-gnr 10 7 5 48 31;st-jamess-gate 10 3 9 59 48;"
        "limerick-fc 9 4 9 36 38;shelbourne 9 4 9 40 48;bohemians 8 4 10 41 46;drumcondra 6 6 10 38 45;"
        "bray-unknowns 7 4 11 41 49;brideville 6 6 10 37 49;cork-city-1938 7 3 12 39 49;waterford-fc 4 8 10 36 59"),
}

# grid-derived W D L GF GA where the page's grid and its own table disagree (the grid and the table are both kept: the cell is noted in the CSV)
IRISH_BREAKS_R592 = {"1932-33": {"glenavon": [7, 4, 15, 56, 58], "larne": [8, 1, 17, 54, 88]}}
FAI_BREAKS_R592 = {"1935-36": {"sligo-rovers-fc": [9, 3, 10, 48, 45], "bray-unknowns": [1, 0, 21, 21, 99]}}
# awarded scoreless result, goals empty in the CSV: 1933-34 Bray Unknowns v Cork Bohemians "+:-", footnote "rated as a goalless win for Bray"
FAI_AWARDS_R592 = {("1933-34", "bray-unknowns", "cork-bohemians"): "H"}
IRISH_CHAMPIONS_R592 = {
    "1925-26": "belfast-celtic", "1926-27": "belfast-celtic", "1927-28": "belfast-celtic", "1928-29": "belfast-celtic", "1929-30": "linfield",
    "1930-31": "glentoran", "1931-32": "linfield", "1932-33": "belfast-celtic", "1933-34": "linfield", "1934-35": "linfield",
    "1935-36": "belfast-celtic", "1936-37": "belfast-celtic", "1937-38": "belfast-celtic", "1938-39": "belfast-celtic"}
FAI_CHAMPIONS_R592 = {
    "1925-26": "shelbourne", "1926-27": "shamrock-rovers", "1927-28": "bohemians", "1928-29": "shelbourne", "1929-30": "bohemians",
    "1930-31": "shelbourne", "1931-32": "shamrock-rovers", "1932-33": "dundalk-gnr", "1933-34": "bohemians", "1934-35": "dolphin-fc-dublin",
    "1935-36": "bohemians", "1936-37": "sligo-rovers-fc", "1937-38": "shamrock-rovers", "1938-39": "shamrock-rovers"}


@pytest.mark.parametrize("season", list(IRISH_TABLES_R592))
def test_r592_irish_league_grid_reproduces_the_printed_table(season):
    """R-592: Irish League 1925-26..1938-39: every club's W D L GF GA from the grid equals the Wikipedia table (one pinned 1932-33 break)."""
    _check_league_r569("irish_results", season, IRISH_TABLES_R592, IRISH_BREAKS_R592, {})


@pytest.mark.parametrize("season", list(FAI_TABLES_R592))
def test_r592_league_of_ireland_grid_reproduces_the_printed_table(season):
    """R-592: League of Ireland 1925-26..1938-39: grid = printed table (pinned 1935-36 break, 1933-34 awarded result applied)."""
    _check_league_r569("fai_results", season, FAI_TABLES_R592, FAI_BREAKS_R592, FAI_AWARDS_R592)


@pytest.mark.parametrize("prefix,tables,champions", [("irish_results", IRISH_TABLES_R592, IRISH_CHAMPIONS_R592),
                                                     ("fai_results", FAI_TABLES_R592, FAI_CHAMPIONS_R592)])
def test_r592_league_champions_lead_the_grid(prefix, tables, champions):
    """The first club of each printed table is the champion and has the most points on the grid (1937-38 Irish League: Belfast Celtic
    and Derry City both 41, the table lists Belfast Celtic first)."""
    assert set(tables) == set(champions)
    for season, champion in champions.items():
        assert tables[season].split(";")[0].split()[0] == champion
        calc = _grid_table_r569(season, _rows(DATA / f"{prefix}_{season}.csv"), FAI_AWARDS_R592)
        best = max(v[6] for v in calc.values())
        assert calc[champion][6] == best, (season, champion)
    irish = {c: v[6] for c, v in pack_ready.table_from_results(_rows(DATA / "irish_results_1937-38.csv")).items()}
    assert irish["belfast-celtic"] == irish["derry-city"] == 41


def test_r592_league_of_ireland_awarded_row_and_cork_is_the_old_fordsons():
    r = next(x for x in _rows(DATA / "fai_results_1933-34.csv") if x["home_id"] == "bray-unknowns" and x["away_id"] == "cork-bohemians")
    assert r["home_goals"] == "" and r["away_goals"] == "" and "rated as a goalless win for Bray" in r["source"]
    # Cork F.C. (1930-38) is the former Fordsons F.C. (Cork F.C. page): one id, `fordsons`, in the League and the Cups
    for season in ("1929-30", "1930-31", "1931-32", "1932-33", "1933-34", "1934-35", "1935-36", "1936-37", "1937-38"):
        ids = {x["home_id"] for x in _rows(DATA / f"fai_results_{season}.csv")}
        assert "fordsons" in ids and "cork-fc" not in ids
    rows = _rows(DATA / "faicup_1933-34.csv")
    assert [r["source"].count("printed 'Cork'") for r in rows if r["round"] == "F"] == [1]
    # the 1938-39 side is Cork City (1938-40), a separate record from Cork United and from the 1984 club
    assert "cork-city-1938" in {x["home_id"] for x in _rows(DATA / "fai_results_1938-39.csv")}
    assert not ({"cork-city-fc", "cork-united"} & {x["home_id"] for x in _rows(DATA / "fai_results_1938-39.csv")})


def test_r592_irish_league_ballymena_names_and_newry_and_bangor_ids():
    """Ballymena F.C. (1928-34) is `ballymena`, Ballymena United (1934-) is `ballymena-united-fc`; Bangor (County Down) is `bangor-ni`."""
    for season in ("1928-29", "1932-33", "1933-34"):
        ids = {x["home_id"] for x in _rows(DATA / f"irish_results_{season}.csv")}
        assert "ballymena" in ids and "ballymena-united-fc" not in ids
    for season in ("1934-35", "1938-39"):
        ids = {x["home_id"] for x in _rows(DATA / f"irish_results_{season}.csv")}
        assert "ballymena-united-fc" in ids and "ballymena" not in ids
    assert "bangor-ni" in {x["home_id"] for x in _rows(DATA / "irish_results_1927-28.csv")}
    for season in IRISH_TABLES_R592:
        assert "bangor" not in {x["home_id"] for x in _rows(DATA / f"irish_results_{season}.csv")}


def test_r592_irish_league_1932_33_break_is_noted_on_the_cell():
    r = next(x for x in _rows(DATA / "irish_results_1932-33.csv") if x["home_id"] == "glenavon" and x["away_id"] == "larne")
    assert (r["home_goals"], r["away_goals"]) == ("4", "0") and "kept as printed" in r["source"]
    r = next(x for x in _rows(DATA / "fai_results_1935-36.csv") if x["home_id"] == "bray-unknowns" and x["away_id"] == "sligo-rovers-fc")
    assert (r["home_goals"], r["away_goals"]) == ("0", "5") and "kept as printed" in r["source"]
    r = next(x for x in _rows(DATA / "fai_results_1935-36.csv") if x["home_id"] == "sligo-rovers-fc" and x["away_id"] == "st-jamess-gate")
    assert (r["home_goals"], r["away_goals"]) == ("5", "0")  # a first read said 5-3; two further reads of the raw line say 5-0
    r = next(x for x in _rows(DATA / "irish_results_1938-39.csv") if x["home_id"] == "newry-town" and x["away_id"] == "bangor-ni")
    assert (r["home_goals"], r["away_goals"]) == ("1", "2")  # a first read said 2-3; two further reads of the raw line say 1-2
    r = next(x for x in _rows(DATA / "irish_results_1934-35.csv") if x["home_id"] == "cliftonville" and x["away_id"] == "coleraine")
    assert (r["home_goals"], r["away_goals"]) == ("1", "3")  # a first read said 3-1; two further reads say 1-3


def _cup_progress_r592(path):
    """Group rows by round base and tie; an abandoned row (round ending in 'a') is skipped; return (rows, issues) where issues lists
    blank/drawn ties, a winner who appears in no later round and a loser who plays a later round."""
    rows = _rows(path)
    ties, order, present = {}, [], {}
    for r in rows:
        base = re.match(r"(R\d|QF|SF|F)", r["round"]).group(1)
        if base not in order:
            order.append(base)
        ties.setdefault((base, frozenset((r["home_id"], r["away_id"]))), []).append(r)
        present.setdefault(base, set()).update((r["home_id"], r["away_id"]))
    win, lose, issues = {}, {}, []
    for (base, pair), ms in ties.items():
        last = [x for x in ms if not x["round"].endswith("a")][-1]
        if last["home_goals"] == "" or last["home_goals"] == last["away_goals"]:
            issues.append(("undecided", base, tuple(sorted(pair))))
            continue
        w = last["home_id"] if int(last["home_goals"]) > int(last["away_goals"]) else last["away_id"]
        win.setdefault(base, set()).add(w)
        lose.setdefault(base, set()).add([c for c in pair if c != w][0])
    for i, base in enumerate(order[:-1]):
        later = set().union(*[present[x] for x in order[i + 1:]])
        issues += [("winner-absent", base, c) for c in sorted(win.get(base, ())) if c not in later]
        issues += [("loser-plays-later", base, c) for c in sorted(lose.get(base, ())) if c in later]
    return rows, issues, win


# season: (rows, winner, [(round, date, home, home goals, away goals, away, crowd)], printed breaks kept)
IRISH_CUP_R592 = {
    "1925-26": (19, "belfast-celtic", [("F", "1926-03-27", "belfast-celtic", "3", "2", "linfield", "15000")], []),
    "1926-27": (13, "ards", [("F", "1927-03-26", "ards", "3", "2", "cliftonville", "")], []),
    "1927-28": (19, "willowfield", [("F", "1928-03-31", "willowfield", "1", "1", "larne", ""), ("Fr", "1928-04-25", "willowfield", "1", "0", "larne", "12000")], []),
    "1928-29": (18, "ballymena", [("F", "1929-03-30", "ballymena", "2", "1", "belfast-celtic", "")], []),
    "1929-30": (22, "linfield", [("F", "1930-03-29", "linfield", "4", "3", "ballymena", "")], []),
    "1930-31": (16, "linfield", [("F", "1931-03-28", "linfield", "3", "0", "ballymena", "20000")], []),
    "1931-32": (22, "glentoran", [("F", "1932-03-26", "glentoran", "2", "1", "linfield", "")], []),
    "1932-33": (21, "glentoran", [("F", "1933-04-08", "glentoran", "1", "1", "distillery", "33000"), ("Fr", "1933-04-12", "glentoran", "1", "1", "distillery", "25000"),
                                  ("Fr2", "1933-04-28", "glentoran", "3", "1", "distillery", "21000")], []),
    "1933-34": (16, "linfield", [("F", "1934-04-14", "linfield", "5", "0", "cliftonville", "18500")], []),
    "1934-35": (19, "glentoran", [("F", "1935-04-06", "glentoran", "0", "0", "larne", "15000"), ("Fr", "1935-04-10", "glentoran", "0", "0", "larne", "8000"),
                                  ("Fr2", "1935-04-30", "glentoran", "1", "0", "larne", "10545")],
                [("winner-absent", "R1", "glenavon"), ("loser-plays-later", "R1", "newry-town")]),
    "1935-36": (23, "linfield", [("F", "1936-04-04", "linfield", "0", "0", "derry-city", "22000"), ("Fr", "1936-04-08", "linfield", "2", "1", "derry-city", "14000")],
                [("winner-absent", "R1", "glenavon"), ("loser-plays-later", "R1", "linfield")]),
    "1936-37": (20, "belfast-celtic", [("F", "1937-04-10", "belfast-celtic", "3", "0", "linfield", "15540")], []),
    "1937-38": (23, "belfast-celtic", [("F", "1938-04-09", "belfast-celtic", "0", "0", "bangor-ni", "12000"), ("Fr", "1938-05-07", "belfast-celtic", "2", "0", "bangor-ni", "10000")], []),
    "1938-39": (17, "linfield", [("F", "1939-04-29", "linfield", "2", "0", "ballymena-united-fc", "17500")], []),
}
FAI_CUP_R592 = {
    "1925-26": (16, "fordsons", [("F", "1926-03-17", "fordsons", "3", "2", "shamrock-rovers", "25000")], []),
    "1926-27": (12, "drumcondra", [("F", "1927-03-17", "drumcondra", "1", "1", "brideville", "25000"), ("Fr", "1927-04-09", "drumcondra", "1", "0", "brideville", "10000")], []),
    "1927-28": (19, "bohemians", [("F", "1928-03-17", "bohemians", "2", "1", "drumcondra", "25000")], []),
    "1928-29": (19, "shamrock-rovers", [("F", "1929-03-18", "shamrock-rovers", "0", "0", "bohemians", "22000"), ("Fr", "1929-04-06", "shamrock-rovers", "3", "0", "bohemians", "15000")], []),
    "1929-30": (22, "shamrock-rovers", [("F", "1930-03-17", "shamrock-rovers", "1", "0", "brideville", "17000")], []),
    "1930-31": (19, "shamrock-rovers", [("F", "1931-04-18", "shamrock-rovers", "1", "1", "dundalk-gnr", "20000"), ("Fr", "1931-05-09", "shamrock-rovers", "1", "0", "dundalk-gnr", "10000")], []),
    "1931-32": (15, "shamrock-rovers", [("F", "1932-04-17", "shamrock-rovers", "1", "0", "dolphin-fc-dublin", "32000")], []),
    "1932-33": (21, "shamrock-rovers", [("F", "1933-03-17", "shamrock-rovers", "3", "3", "dolphin-fc-dublin", "22000"), ("Fr", "1933-03-26", "shamrock-rovers", "3", "0", "dolphin-fc-dublin", "18000")], []),
    "1933-34": (23, "fordsons", [("F", "1934-03-17", "fordsons", "2", "1", "st-jamess-gate", "21000")], []),
    "1934-35": (21, "bohemians", [("F", "1935-04-14", "bohemians", "4", "3", "dundalk-gnr", "22000")], []),
    "1935-36": (22, "shamrock-rovers", [("F", "1936-04-19", "shamrock-rovers", "2", "1", "fordsons", "30946")], []),
    "1936-37": (20, "waterford-fc", [("F", "1937-04-18", "waterford-fc", "2", "1", "st-jamess-gate", "24000")], []),
}


def _check_cup_r592(prefix, season, spec):
    nrows, winner, finals, kept = spec
    rows, issues, win = _cup_progress_r592(DATA / f"{prefix}_{season}.csv")
    assert len(rows) == nrows
    assert sorted(issues) == sorted(kept)
    assert len([r for r in rows if "inconsistency kept" in r["source"]]) == (1 if kept else 0)
    got =[(r["round"], r["date"], r["home_id"], r["home_goals"], r["away_goals"], r["away_id"], r["attendance"]) for r in rows if r["round"].startswith("F")]
    assert got == finals
    assert win["F"] == {winner}
    last = finals[-1]
    assert (last[2] if int(last[3]) > int(last[4]) else last[5]) == winner
    return rows


@pytest.mark.parametrize("season", list(IRISH_CUP_R592))
def test_r592_irish_cup_progression_and_final(season):
    """R-592: Irish Cup 1925-26..1938-39: each tie winner plays a later round and each loser does not (the two printed 1934-35 / 1935-36
    Glenavon breaks are noted on their rows); finals, replays, crowds and the champion as printed; finals match the staged final events."""
    rows = _check_cup_r592("irishcup", season, IRISH_CUP_R592[season])
    year = int(season[:4]) + 1
    events = {e["id"]: e for e in json.loads((DATA / "staging" / "era" / "events.json").read_text(encoding="utf-8"))}
    ev = [e for k, e in events.items() if k.startswith(f"press-{year}-irish-cup-final-")]
    assert len(ev) == 1 and ev[0]["effective"] == next(r["date"] for r in rows if r["round"] == "F")


@pytest.mark.parametrize("season", list(FAI_CUP_R592))
def test_r592_fai_cup_progression_dates_and_final(season):
    """R-592: FAI Cup 1925-26..1936-37 (the 1937-38 and 1938-39 season pages do not exist: HTTP 404): every row dated, ties resolved,
    finals and replays as printed and equal to the staged final events."""
    rows = _check_cup_r592("faicup", season, FAI_CUP_R592[season])
    assert all(r["date"] for r in rows)
    events = {e["id"]: e for e in json.loads((DATA / "staging" / "era" / "events.json").read_text(encoding="utf-8"))}
    year = int(season[:4]) + 1
    first = [e["effective"] for k, e in events.items() if k.startswith(f"press-{year}-fai-cup-final-") and "replay" not in k]
    assert first == [next(r["date"] for r in rows if r["round"] == "F")]


def test_r592_cup_abandoned_refixed_and_misprinted_rows():
    """Abandoned ties keep their own row (round code ends in 'a') and the refixture follows; 1933-34 Irish Cup 'Cliftonville' with a link to
    Portadown is read as Portadown (Cliftonville has another first-round tie, Portadown plays the quarter-finals)."""
    rows = _rows(DATA / "faicup_1929-30.csv")
    assert [(r["round"], r["date"]) for r in rows if r["home_id"] == "bray-unknowns"][:2] == [("R1a", "1930-01-04"), ("R1", "1930-01-08")]
    rows = _rows(DATA / "faicup_1932-33.csv")
    assert [r["round"] for r in rows if {r["home_id"], r["away_id"]} == {"bray-unknowns", "cork-bohemians"}] == ["R1", "R1ra", "R1r", "R1r2"]
    assert [r["round"] for r in _rows(DATA / "faicup_1935-36.csv") if r["round"] == "R1a"] == ["R1a"]
    assert [r["round"] for r in _rows(DATA / "faicup_1936-37.csv") if r["round"] == "R2a"] == ["R2a"]
    r = next(x for x in _rows(DATA / "irishcup_1933-34.csv") if x["home_id"] == "ards")
    assert r["away_id"] == "portadown" and "linked to Portadown" in r["source"]
    r = next(x for x in _rows(DATA / "irishcup_1929-30.csv") if x["round"] == "R1r" and x["home_id"] == "cliftonville")
    assert "Ciftonville" in r["source"]


# ---- Welsh Cup 1925-26 to 1938-39 (RSSSF wal1926 to wal1939) ----
WELSH_R592 = {  # season: (rows, finals (round, date, venue, crowd, home, hg, ag, away))
    "1925-26": (73, [("F", "1926-04-29", "Ebbw Vale", "2500", "ebbw-vale", "3", "2", "swansea-town")]),
    "1926-27": (67, [("F", "1927-05-05", "Racecourse Ground, Wrexham", "9690", "cardiff-city", "2", "0", "rhyl-1900")]),
    "1927-28": (54, [("F", "1928-05-02", "Farrar Road, Bangor", "12000", "bangor", "0", "2", "cardiff-city")]),
    "1928-29": (49, [("F", "1929-05-01", "Racecourse Ground, Wrexham", "9623", "connahs-quay-shotton", "3", "0", "cardiff-city")]),
    "1929-30": (56, [("F", "1930-05-03", "Gay Meadow, Shrewsbury", "5892", "rhyl-1900", "0", "0", "cardiff-city"),
                     ("Fr", "", "Racecourse Ground, Wrexham", "7000", "rhyl-1900", "2", "4", "cardiff-city")]),
    "1930-31": (59, [("F", "1931-04-27", "Racecourse Ground, Wrexham", "8868", "wrexham", "7", "0", "shrewsbury-town")]),
    "1931-32": (66, [("F", "1932-05-05", "Racecourse Ground, Wrexham", "8300", "wrexham", "1", "1", "swansea-town"),
                     ("Fr", "1932-05-06", "Vetch Field, Swansea", "5000", "wrexham", "0", "2", "swansea-town")]),
    "1932-33": (78, [("F", "1933-05-03", "Sealand Road, Chester", "15000", "chester", "2", "0", "wrexham")]),
    "1933-34": (72, [("F", "1934-04-24", "Racecourse Ground, Wrexham", "4922", "tranmere-rovers", "1", "1", "bristol-city"),
                     ("Fr", "1934-05-03", "Sealand Road, Chester", "4000", "tranmere-rovers", "0", "3", "bristol-city")]),
    "1934-35": (78, [("F", "1935-05-04", "Sealand Road, Chester", "10000", "chester", "0", "1", "tranmere-rovers")]),
    "1935-36": (75, [("F", "1936-04-30", "Racecourse Ground, Wrexham", "6807", "crewe-alexandra", "2", "0", "chester")]),
    "1936-37": (86, [("F", "1937-04-29", "Sealand Road, Chester", "", "crewe-alexandra", "1", "1", "rhyl-1900"),
                     ("Fr", "1937-05-05", "Sealand Road, Chester", "", "crewe-alexandra", "3", "1", "rhyl-1900")]),
    "1937-38": (84, [("F", "1938-05-04", "Gay Meadow, Shrewsbury", "14500", "shrewsbury-town", "2", "2", "swansea-town"),
                     ("Fr", "", "Gay Meadow, Shrewsbury", "8000", "shrewsbury-town", "3", "2", "swansea-town")]),
    "1938-39": (68, [("F", "1939-05-04", "Racecourse Ground, Wrexham", "5000", "south-liverpool", "2", "1", "cardiff-city")]),
}
WELSH_CHAMPIONS_R592 = {"1925-26": "ebbw-vale", "1926-27": "cardiff-city", "1927-28": "cardiff-city", "1928-29": "connahs-quay-shotton", "1929-30": "cardiff-city",
                        "1930-31": "wrexham", "1931-32": "swansea-town", "1932-33": "chester", "1933-34": "bristol-city", "1934-35": "tranmere-rovers",
                        "1935-36": "crewe-alexandra", "1936-37": "crewe-alexandra", "1937-38": "shrewsbury-town", "1938-39": "south-liverpool"}
WELSH_ORDER_R592 = {
    "1925-26": ["RQ3", "RQ5", "R1", "R3", "R4", "R5", "QF", "SF", "F"], "1926-27": ["RP6", "R1", "R3", "R4", "R5", "QF", "SF", "F"],
    "1927-28": ["RP3", "R3", "R4", "R5", "QF", "SF", "F"], "1928-29": ["RQ3", "RX", "R3", "R4", "R5", "QF", "SF", "F"],
    "1929-30": ["RQ", "R1", "R3", "R4", "R5", "QF", "SF", "F"], "1930-31": ["R1", "R2", "R3", "R4", "R5", "QF", "SF", "F"],
    "1931-32": ["R1", "R2", "R3", "R4", "R5", "QF", "SF", "F"], "1932-33": ["R2", "R3", "R4", "R5", "R6", "R7", "QF", "SF", "F"],
    "1933-34": ["R1", "R2", "R3", "R4", "R5", "R6", "QF", "SF", "F"], "1934-35": ["R1", "R2", "R3", "R4", "R5", "R6", "QF", "SF", "F"],
    "1935-36": ["R1", "R2", "R3", "R4", "R5", "R6", "QF", "SF", "F"], "1936-37": ["R1", "R2", "R3", "R4", "R5", "R6", "QF", "SF", "F"],
    "1937-38": ["R1", "R2", "R3", "R4", "R5", "R6", "QF", "SF", "F"], "1938-39": ["R1", "R2", "R3", "R4", "R5", "R6", "R7", "SF", "F"]}
# Printed inconsistencies kept (each noted on its row): (kind, club, round). A winner who appears in no later printed round, or a loser who plays one.
WELSH_BREAKS_R592 = {
    "1925-26": [("winner-absent-from-next", "llanfairfechan", "R1"), ("loser-plays-later", "llandudno-junction", "R1"),
                ("winner-absent-from-next", "oswestry-town", "R3"), ("loser-plays-later", "rhyl-1900", "R3")],
    "1926-27": [("winner-absent-from-next", "llandudno-junction", "R1"), ("winner-absent-from-next", "new-tredegar", "R1"),
                ("loser-plays-later", "cardiff-corinthians", "R1"), ("loser-plays-later", "pontlottyn", "R1"),
                ("loser-plays-later", "buckley-united", "R3"), ("winner-absent-from-next", "llandudno-fc", "R4")],
    "1927-28": [],
    "1928-29": [("winner-absent-from-next", "bangor", "QF"), ("loser-plays-later", "rhyl-1900", "QF")],
    "1929-30": [("winner-absent-from-next", "barmouth", "RQ"), ("loser-plays-later", "aberystwyth-town", "RQ")],
    "1930-31": [("winner-absent-from-next", "flint-town", "R1"), ("loser-plays-later", "bethesda-victoria", "R2")],
    "1931-32": [],
    "1932-33": [("winner-absent-from-next", "colwyn-bay-fc", "R6"), ("loser-plays-later", "oswestry-town", "R6"),
                ("winner-absent-from-next", "llanelli", "QF"), ("loser-plays-later", "chester", "QF")],
    "1933-34": [], "1934-35": [],
    "1935-36": [("winner-absent-from-next", "llandudno-fc", "R2"), ("winner-absent-from-next", "aberystwyth-town", "R3"),
                ("loser-plays-later", "newport-county", "R4")],
    "1936-37": [("winner-absent-from-next", "penrhiwceiber", "R1"), ("loser-plays-later", "caerphilly-united", "R1"),
                ("loser-plays-later", "llanelli", "R4"), ("winner-absent-from-next", "llanelli", "R5")],
    "1937-38": [], "1938-39": [],
}


def _welsh_breaks_r592(season, rows):
    ties = {}
    for r in rows:
        base = re.sub(r"r\d?$", "", r["round"])
        ties.setdefault((base, frozenset((r["home_id"], r["away_id"]))), []).append(r)
    win, lose, present, out = {}, {}, {}, []
    for (base, pair), ms in ties.items():
        present.setdefault(base, set()).update(pair)
        last = ms[-1]
        adv = re.search(r"advance=([a-z0-9-]+)", last["source"])
        wo = re.search(r"printed (w/o|o/w) \(walkover\)", last["source"])
        if adv:
            w = adv.group(1)
        elif last["home_goals"] == "":
            if not wo:
                continue
            w = last["home_id"] if wo.group(1) == "w/o" else last["away_id"]
        else:
            hg, ag = int(last["home_goals"]), int(last["away_goals"])
            if hg == ag:
                out.append(("unresolved-draw", base, tuple(sorted(pair))))
                continue
            w = last["home_id"] if hg > ag else last["away_id"]
        win.setdefault(base, set()).add(w)
        lose.setdefault(base, set()).add([c for c in pair if c != w][0])
    rounds = [b for b in WELSH_ORDER_R592[season] if b in present]
    assert set(present) == set(rounds), (season, set(present) - set(rounds))
    for i, b in enumerate(rounds[:-1]):
        later = set().union(*[present[x] for x in rounds[i + 1:]])
        out += [("winner-absent-from-next", c, b) for c in sorted(win.get(b, ())) if c not in later]
        out += [("loser-plays-later", c, b) for c in sorted(lose.get(b, ())) if c in later]
    return out


@pytest.mark.parametrize("season", list(WELSH_R592))
def test_r592_welsh_cup_progression_and_final(season):
    """R-592: the winner of every tie appears in a later printed round and the loser does not, except the printed inconsistencies listed
    (each is noted on its row); finals, replays, venues, crowds and the champion as printed (two replay dates have no year and stay blank)."""
    nrows, finals = WELSH_R592[season]
    rows = _rows(DATA / f"welshcup_{season}.csv")
    assert len(rows) == nrows
    assert sorted(_welsh_breaks_r592(season, rows)) == sorted(WELSH_BREAKS_R592[season])
    assert sum(r["source"].count("inconsistency kept") for r in rows) == len(WELSH_BREAKS_R592[season])
    got = [(r["round"], r["date"], r["venue"], r["attendance"], r["home_id"], r["home_goals"], r["away_goals"], r["away_id"]) for r in rows if r["round"] in ("F", "Fr")]
    assert got == finals
    last = finals[-1]
    assert (last[4] if int(last[5]) > int(last[6]) else last[7]) == WELSH_CHAMPIONS_R592[season]


def test_r592_welsh_cup_walkovers_abandoned_awards_and_dates():
    for season in WELSH_R592:
        y1 = int(season[:4])
        for r in _rows(DATA / f"welshcup_{season}.csv"):
            assert r["home_id"] != r["away_id"]
            if r["home_goals"] == "":
                assert re.search(r"printed (w/o|o/w|awd) \(walkover\)|printed abd|printed bt|advance=", r["source"]), r
            if r["date"]:
                assert f"{y1 + 1}-04-01" <= r["date"] <= f"{y1 + 1}-05-31", r
    r = next(x for x in _rows(DATA / "welshcup_1929-30.csv") if x["round"] == "R4" and x["home_id"] == "shrewsbury-town")
    assert "advance=oswestry-town" in r["source"] and "expelled" in r["source"]
    r = next(x for x in _rows(DATA / "welshcup_1933-34.csv") if x["round"] == "R1" and x["home_id"] == "mold-alexandra")
    assert (r["home_goals"], r["away_goals"]) == ("3", "2") and "advance=gwersyllt" in r["source"]
    r = next(x for x in _rows(DATA / "welshcup_1934-35.csv") if x["round"] == "R1" and x["home_id"] == "brymbo-green")
    assert "advance=mold-alexandra" in r["source"]
    r = next(x for x in _rows(DATA / "welshcup_1937-38.csv") if x["round"] == "R4" and x["home_id"] == "penrhyn-quarry")
    assert "disqualified" in r["source"] and "advance=caergwrle-united" in r["source"]
    r = next(x for x in _rows(DATA / "welshcup_1938-39.csv") if x["round"] == "R3" and x["home_id"] == "hereford-united")
    assert r["home_goals"] == "" and "printed bt" in r["source"] and "advance=hereford-united" in r["source"]
    r = next(x for x in _rows(DATA / "welshcup_1930-31.csv") if x["round"] == "R3" and x["home_id"] == "new-tredegar")
    assert "advance=barry" in r["source"]  # printed w/o with New Tredegar first, kept as printed; Barry play round 4
    # the 1929-30 and 1937-38 final replays print only "Oct 8" / "Sep 19": no year, so no date and no correction row
    assert next(x for x in _rows(DATA / "welshcup_1929-30.csv") if x["round"] == "Fr")["date"] == ""
    assert next(x for x in _rows(DATA / "welshcup_1937-38.csv") if x["round"] == "Fr")["date"] == ""


def test_r592_welsh_cup_final_events_are_dated_by_the_corrections():
    """The staged final events 1926-39 (bar 1930 and 1938, whose replay days have no printed year) get the printed day of the deciding match:
    correction rows in incoming/R-592 (until folded) or the staged event itself; `old` is the staged value."""
    stg = DATA / "staging"
    inc = stg / "incoming" / "R-592" / "proposed" / "staging_corrections.json"
    corr = json.loads(inc.read_text(encoding="utf-8")) if inc.exists() else []
    events = {e["id"]: e for e in json.loads((stg / "era" / "events.json").read_text(encoding="utf-8"))}
    want = {1926: "1926-04-29", 1927: "1927-05-05", 1928: "1928-05-02", 1929: "1929-05-01", 1931: "1931-04-27", 1932: "1932-05-06",
            1933: "1933-05-03", 1934: "1934-05-03", 1935: "1935-05-04", 1936: "1936-04-30", 1937: "1937-05-05", 1939: "1939-05-04"}
    for year, day in want.items():
        eid = next(k for k in events if k.startswith(f"press-{year}-welsh-cup-final-"))
        ev = events[eid]
        news = {c["field"]: c for c in corr if c.get("id") == eid}
        done = (ev["announced"], ev["effective"], ev["dateCertainty"]) == (day, day, "day")
        if not done:
            assert news["dateCertainty"]["new"] == "day" and news["dateCertainty"]["old"] == "season", eid
            for f in ("announced", "effective"):
                if ev[f] != day:
                    assert news[f]["new"] == day and news[f]["old"] == ev[f], (eid, f)
            assert "R-592" in news["notes"]["new"] and news["notes"]["old"] == ev["notes"], eid
        else:
            assert "R-592" in ev["notes"] or not corr, eid
    assert not [c for c in corr if c.get("id") in ("press-1930-welsh-cup-final-cardiff-city", "press-1938-welsh-cup-final-shrewsbury-town")]


def test_r592_welsh_cup_read_by_progression_and_ids():
    rows = _rows(DATA / "welshcup_1934-35.csv")
    r = next(x for x in rows if x["round"] == "R4" and x["home_id"] == "aberdare-town" and x["away_id"] == "aberaman-athletic")
    assert "printed 'Aberdare', read as aberdare-town" in r["source"]
    r = next(x for x in rows if x["round"] == "R4" and x["home_id"] == "rhyl-1900" and x["away_id"] == "mold-alexandra")
    assert "printed 'Rhyl Athletic', read as rhyl-1900" in r["source"]
    r = next(x for x in _rows(DATA / "welshcup_1936-37.csv") if x["round"] == "R1" and x["away_id"] == "milford-united")
    assert "printed 'Milford Haven', read as milford-united" in r["source"]
    ids = set()
    for s in WELSH_R592:
        for x in _rows(DATA / f"welshcup_{s}.csv"):
            ids |= {x["home_id"], x["away_id"]}
    assert {"bangor", "llanelli", "llanidloes", "rhyl-1900", "dolgellau", "carnarvon-athletic", "lovells-athletic", "burslem-port-vale"} <= ids
    assert not {"bangor-ni", "cork-fc", "port-vale", "wrexham-fc"} & ids


def test_r592_every_csv_id_has_a_club_record():
    """Each club id in the R-592 CSVs has a record in staging, the R-592 incoming folder (until folded) or core."""
    ids = set()
    for pre in ("irish_results", "irishcup", "fai_results", "faicup", "welshcup"):
        for p in DATA.glob(f"{pre}_19*.csv"):
            season = p.stem.split("_")[-1]
            if "1925-26" <= season <= "1938-39":
                for r in _rows(p):
                    ids |= {r["home_id"], r["away_id"]}
    have = set()
    for p in (DATA / "staging" / "clubs.json", DATA / "staging" / "incoming" / "R-592" / "clubs.json", CORE_ROOT / "core" / "clubs.json"):
        if p.exists():
            d = json.loads(p.read_text(encoding="utf-8"))
            have |= {c["id"] for c in (d if isinstance(d, list) else d.get("clubs", []))}
    assert not (ids - have), sorted(ids - have)
    assert len(ids) > 250


def test_r592_staged_final_and_champion_events_already_exist():
    """Table and final events 1926-39 were staged by R-117/R-125/R-273/R-131: no new events here, so nothing is duplicated."""
    events = {e["id"] for e in json.loads((DATA / "staging" / "era" / "events.json").read_text(encoding="utf-8"))}
    for year in range(1926, 1940):
        season = f"{year - 1}-{str(year)[2:]}"
        assert f"press-{year}-irish-league-champions-{season}" in events
        assert f"press-{year}-league-of-ireland-champions-{season}" in events
        assert any(e.startswith(f"press-{year}-irish-cup-final-") for e in events)
        assert any(e.startswith(f"press-{year}-welsh-cup-final-") for e in events)
        assert any(e.startswith(f"press-{year}-fai-cup-final-") for e in events)


def test_r813_irish_league_1890_91_grid_with_awards_reproduces_the_printed_table():
    """R-813: 49 played rows + 7 printed goalless awards; the printed table matches the grid bar Ulster GA, Distillery GF, Glentoran GF."""
    results = _rows(DATA / "irish_results_1890-91.csv")
    assert len(results) == 49
    awards = [("clarence", "milford", 1, 0), ("distillery", "milford", 1, 0), ("oldpark", "clarence", 1, 0),
              ("glentoran", "ulster", 0, 1), ("milford", "clarence", 0, 1), ("milford", "cliftonville", 0, 1), ("milford", "oldpark", 0, 1)]
    calc = pack_ready.table_from_results(results)
    for h, a, hw, aw in awards:
        for club, win in ((h, hw), (a, aw)):
            x = calc.setdefault(club, [0] * 7)
            x[0] += 1
            x[1 if win else 3] += 1
            x[6] += 2 if win else 0
    table = _rows(DATA / "irish_table_1890-91.csv")
    breaks = {"ulster": ("ga", 37), "distillery": ("gf", 45), "glentoran": ("gf", 38)}
    assert len(table) == 8
    for r in table:
        got = calc[r["club_id"]]
        assert got[:4] == [int(r["played"]), int(r["won"]), int(r["drawn"]), int(r["lost"])], r["club_id"]
        assert got[6] == int(r["points"]) == 2 * int(r["won"]) + int(r["drawn"])
        gf, ga = int(r["gf"]), int(r["ga"])
        if r["club_id"] in breaks:
            kind, val = breaks[r["club_id"]]
            assert (got[4], got[5]) == ((gf, val) if kind == "ga" else (val, ga))
        else:
            assert (got[4], got[5]) == (gf, ga), r["club_id"]
