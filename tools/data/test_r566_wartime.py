"""R-566: the wartime reference files of 1916-17, 1917-18 and 1918-19 (method of R-563)."""
import csv
from pathlib import Path

import pytest

import pack_ready

DATA = Path(__file__).resolve().parents[2] / "docs" / "data"
SEASONS = ["1916-17", "1917-18", "1918-19"]


def _rows(name):
    with open(DATA / name, encoding="utf8", newline="") as f:
        return list(csv.DictReader(f))


def _tournaments(season):
    out = {}
    for r in _rows(f"wartime_tables_{season}.csv"):
        out.setdefault(r["tournament"], []).append(r)
    return out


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


EXPECTED = {"1916-17": 11 + 2 + 0 + 0, "1917-18": 11 + 2, "1918-19": 11 + 2 + 2}


@pytest.mark.parametrize("season", SEASONS)
def test_r566_tables_add_up(season):
    t = _tournaments(season)
    assert len(t) == EXPECTED[season]
    for k, rows in t.items():
        assert pack_ready.table_problems(rows) == [], k  # P = W+D+L, Pts = 2W+D, goals for = against
    assert t["lancashire-principal"][0]["club_id"] == {"1916-17": "liverpool", "1917-18": "stoke", "1918-19": "everton"}[season]
    assert len(t["lancashire-principal"]) == 16


def test_r566_london_1917_18_printed_goals_do_not_balance_and_say_so():
    rows = _tournaments("1917-18")["london-principal"]
    assert sum(int(r["gf"]) for r in rows) == 663 and sum(int(r["ga"]) for r in rows) == 666
    assert any("goals do not balance" in r["note"] for r in rows)


@pytest.mark.parametrize("season,n", [("1916-17", 380), ("1917-18", 306), ("1918-19", 306)])
def test_r566_scottish_grid_reproduces_the_printed_table(season, n):
    rows = _rows(f"scottish_results_{season}.csv")
    assert len(rows) == n
    st = _grid(rows)
    table = _tournaments(season)["scottish-league"]
    assert len(table) == (20 if season == "1916-17" else 18)
    for r in table:
        assert st[r["club_id"]] == [int(r[k]) for k in ("won", "drawn", "lost", "gf", "ga")], r["club_id"]


@pytest.mark.parametrize("season", SEASONS)
def test_r566_belfast_grid_matches_the_table_except_noted_rows(season):
    rows = _rows(f"irish_results_{season}.csv")
    assert len(rows) == 30
    st = _grid(rows)
    off = []
    for r in _tournaments(season)["belfast-district"]:
        if st[r["club_id"]] != [int(r[k]) for k in ("won", "drawn", "lost", "gf", "ga")]:
            off.append(r["club_id"])
            assert "page grid gives" in r["note"]
    assert sorted(off) == (["glenavon", "linfield"] if season == "1917-18" else [])
