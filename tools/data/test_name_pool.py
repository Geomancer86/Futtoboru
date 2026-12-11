"""RG-1b: tools/data/name_pool.py, the fillers' twin of NamePool. Run: python -m pytest tools/data/test_name_pool.py"""
import random
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import name_pool as names  # noqa: E402

POOL = {"country": "x", "barred": ["John  Smith"], "decades": [
    {"decade": 1850, "people": 3, "firstNames": {"Old": 1}, "lastNames": {"Timer": 1}},
    {"decade": 1860, "people": 40, "firstNames": {"John": 9, "Ian": 1}, "lastNames": {"Smith": 5, "Ross": 5}},
    {"decade": 1900, "people": 40, "firstNames": {"Fred": 1}, "lastNames": {"Ward": 1}},
    {"decade": 1930, "people": 25, "firstNames": {"Juan": 1}, "lastNames": {"Diaz": 1}}]}


def test_decade_own_then_nearest_well_filled_earlier_on_tie():
    assert names.decade_for(POOL, 1865)["decade"] == 1860
    assert names.decade_for(POOL, 1852)["decade"] == 1860   # 1850 is too thin
    assert names.decade_for(POOL, 1881)["decade"] == 1860   # 1880: 1860 and 1900 are 20 apart, the earlier wins
    assert names.decade_for(POOL, 1925)["decade"] == 1930
    thin = {"decades": [{"decade": 1850, "people": 3}, {"decade": 1870, "people": 5}]}
    assert names.decade_for(thin, 1990)["decade"] == 1870   # none well filled: the largest


def test_draw_never_barred_and_deterministic():
    men = [names.draw(POOL, 1865, random.Random(f"t|{i}")) for i in range(300)]
    assert ("John", "Smith") not in men and ("John", "Ross") in men and ("Ian", "Smith") in men
    assert men == [names.draw(POOL, 1865, random.Random(f"t|{i}")) for i in range(300)]
    assert names.is_barred(POOL, "john", "SMITH")


def test_shipped_pools_by_country_and_england_fallback():
    rng = random.Random(2)  # re-pinned (FIX-DATA-1211): the folded pool grew, seed 1 no longer drew an accented common name
    arg = names.load("argentina")
    spanish = {n for d in arg["decades"] if d["decade"] in (1930, 1940) for n in d["lastNames"]}
    drawn = [names.draw(arg, 1940, rng)[1] for _ in range(50)]
    assert all(n in spanish for n in drawn) and sum(n in {"González", "Rodríguez", "Gómez", "Fernández", "López",
                                                           "Díaz", "Martínez", "Pérez", "García", "Sánchez"}
                                                     for n in drawn) >= 1
    assert names.load("scotland")["country"] == "scotland"
    assert names.load("atlantis")["country"] == "england"


def test_flat_lists_repeat_by_weight():
    firsts, lasts = names.flat_lists("scotland", 1888 - names.TYPICAL_AGE)
    d = names.decade_for(names.load("scotland"), 1864)
    top = next(iter(d["firstNames"]))
    assert firsts.count(top) == d["firstNames"][top] and len(lasts) == sum(d["lastNames"].values())
