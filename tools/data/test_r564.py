"""R-564: 1919-20 and 1920-21 (22-club divisions, Third Division 1920-21): tables rebuilt from results, FA Cup progression."""
import csv
from pathlib import Path

import pytest

HERE = Path(__file__).resolve().parent

DATA = HERE.parent.parent / "docs" / "data"
DIVS = [("1919-20", "first"), ("1919-20", "second"), ("1920-21", "first"), ("1920-21", "second"), ("1920-21", "third")]


def _rows(p):
    with open(p, encoding="utf-8", newline="") as f:
        return list(csv.DictReader(f))


@pytest.mark.parametrize("season,div", DIVS)
def test_r564_twenty_two_clubs_reproduce_the_reference_table(season, div):
    table = _rows(DATA / f"league_table_{season}_{div}.csv")
    results = _rows(DATA / f"results_{season}_{div}.csv")
    assert len(table) == 22 and len(results) == 22 * 21
    assert all(int(r["played"]) == 42 for r in table)
    assert len({(r["home_id"], r["away_id"]) for r in results}) == len(results)
    calc = {}
    for r in results:
        hg, ag = int(r["home_goals"]), int(r["away_goals"])
        for c, f, a in ((r["home_id"], hg, ag), (r["away_id"], ag, hg)):
            s = calc.setdefault(c, [0, 0, 0, 0, 0, 0, 0])
            s[0] += 1
            s[4] += f
            s[5] += a
            if f > a:
                s[1] += 1
                s[6] += 2
            elif f == a:
                s[2] += 1
                s[6] += 1
            else:
                s[3] += 1
    if (season, div) == ("1919-20", "second"):
        lc = calc.pop("leeds-city")  # Leeds City's 8 games count in the Port Vale (Leeds City) row
        pv = calc["burslem-port-vale"]
        calc["burslem-port-vale"] = [x + y for x, y in zip(pv, lc)]
    for r in table:
        want = [int(r[k]) for k in ("played", "won", "drawn", "lost", "gf", "ga", "points")]
        assert calc[r["club_id"]] == want, r["club_id"]


@pytest.mark.parametrize("season", ["1919-20", "1920-21"])
def test_r564_facup_progression_is_exact(season):
    rows = _rows(DATA / f"facup_{season}.csv")
    base = ["R1", "R2", "R3", "R4", "SF", "F"]
    sizes = dict(zip(base, (32, 16, 8, 4, 2, 1)))
    prev = None
    for rnd in base:
        ties = {}
        for r in rows:
            if r["round"] in (rnd, rnd + "R"):
                ties.setdefault(frozenset((r["home_id"], r["away_id"])), []).append(r)
        assert len(ties) == sizes[rnd], rnd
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
    assert prev == ({"aston-villa"} if season == "1919-20" else {"tottenham-hotspur"})


def test_r564_dated_rows_are_real_dates_in_the_season():
    for season in ("1919-20", "1920-21"):
        y = int(season[:4])
        for div in ("first", "second", "third"):
            p = DATA / f"results_{season}_{div}.csv"
            if not p.exists():
                continue
            for r in _rows(p):
                if r["date"]:
                    assert f"{y}-08-25" <= r["date"] <= f"{y + 1}-05-10", r
