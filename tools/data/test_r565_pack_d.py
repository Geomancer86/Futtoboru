"""R-565: results, tables and FA Cup of 1921-22 and 1922-23 (four divisions each)."""
import csv
from pathlib import Path

import pytest

DATA = Path(__file__).resolve().parents[2] / "docs" / "data"
SEASONS = ("1921-22", "1922-23")
DIVS = {"first": 22, "second": 22, "third_north": 20, "third_south": 22}
# (season, division): clubs whose printed table row differs from the printed grid cells (page-internal conflict,
# every cell re-read raw and kept as printed; see RESEARCH_R_565.md).
CONFLICTS = {
    ("1921-22", "third_north"): {"crewe-alexandra", "chesterfield-fc"},
    ("1922-23", "third_south"): {"millwall-athletic", "queens-park-rangers"},
}


def _rows(p):
    with open(p, encoding="utf8", newline="") as f:
        return list(csv.DictReader(f))


@pytest.mark.parametrize("season", SEASONS)
@pytest.mark.parametrize("div,n", DIVS.items())
def test_results_reproduce_table(season, div, n):
    res = _rows(DATA / f"results_{season}_{div}.csv")
    tab = _rows(DATA / f"league_table_{season}_{div}.csv")
    assert len(tab) == n and len(res) == n * (n - 1)
    assert len({(r["home_id"], r["away_id"]) for r in res}) == len(res)
    bad = set()
    for t in tab:
        w = d = l = gf = ga = 0
        for r in res:
            hg, ag = int(r["home_goals"]), int(r["away_goals"])
            if r["home_id"] == t["club_id"]:
                f, a = hg, ag
            elif r["away_id"] == t["club_id"]:
                f, a = ag, hg
            else:
                continue
            gf += f
            ga += a
            w += f > a
            d += f == a
            l += f < a
        row = (int(t["won"]), int(t["drawn"]), int(t["lost"]), int(t["gf"]), int(t["ga"]))
        assert int(t["played"]) == 2 * (n - 1) and int(t["points"]) == 2 * row[0] + row[1]
        if (w, d, l, gf, ga) != row:
            bad.add(t["club_id"])
    assert bad == CONFLICTS.get((season, div), set())
    assert sum(int(t["gf"]) for t in tab) == sum(int(t["ga"]) for t in tab)


@pytest.mark.parametrize("season,champion", [("1921-22", "huddersfield-town"), ("1922-23", "bolton-wanderers")])
def test_facup_progression_exact(season, champion):
    rows = _rows(DATA / f"facup_{season}.csv")
    prev = None
    for rd, n in [("R1", 32), ("R2", 16), ("R3", 8), ("R4", 4), ("SF", 2), ("F", 1)]:
        ties = {}
        for r in rows:
            if r["round"] in (rd, rd + "R"):
                ties.setdefault(frozenset((r["home_id"], r["away_id"])), []).append(r)
        assert len(ties) == n
        clubs = set().union(*ties)
        assert prev is None or clubs == prev
        prev = set()
        for ms in ties.values():
            last = ms[-1]
            hg, ag = int(last["home_goals"]), int(last["away_goals"])
            assert hg != ag
            prev.add(last["home_id"] if hg > ag else last["away_id"])
    assert prev == {champion}

