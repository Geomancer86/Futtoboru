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
falkirk 15 6 13 46 33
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
    """R-544: every club's W D L GF GA from the grid equals the printed row; the one gap is the printed 1911-12
    Falkirk GA 33 (the printed table's GF 815 and GA 805 do not balance; the grid gives 43 and balances)."""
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
    assert gaps == ({"falkirk": [0, 0, 0, 0, 0, 10, 0]} if season == "1911-12" else {})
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
