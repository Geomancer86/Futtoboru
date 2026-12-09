"""ENG65-POOLS: the 1960s UK pool regions and papers of the 1965-66 pack. Run: python -m pytest tools/data/test_eng65_pools.py"""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import validate  # noqa: E402

PACK = validate.DEFAULT_ROOT / "season-1965-66"
CORE = validate.DEFAULT_ROOT / "core"


def load(root, *parts):
    return json.loads(root.joinpath(*parts).read_text(encoding="utf-8"))


def league_clubs():
    season = load(PACK, "seasons", "1965-66", "season.json")
    out = []
    for e in season["editions"]:
        if e["competition"] in ("football-league", "football-league-second", "football-league-third",
                                "football-league-fourth", "scottish-league", "scottish-league-second"):
            out += e["participants"]
    return out


def test_every_1965_66_league_club_is_in_exactly_one_1965_region():
    clubs = league_clubs()
    assert len(clubs) == 129 == len(set(clubs))
    listed = [c for r in load(PACK, "recruitment", "pools.json") for c in r["clubs"]]
    assert sorted(listed) == sorted(set(listed)), "a club in two 1965 regions"
    assert sorted(set(clubs) - set(listed)) == []
    assert sorted(set(listed) - set(clubs)) == []


def test_the_1965_regions_start_after_the_1888_regions_end():
    new = load(PACK, "recruitment", "pools.json")
    old = load(CORE, "recruitment", "pools.json")
    assert len(old) == 13
    last = {r["until"] for r in old}
    assert last == {1939}
    for r in new:
        assert r["from"] == 1940 and r.get("until") is None, r["id"]
        assert r["careerCountries"] == ["england", "scotland", "wales", "ireland"]
        assert r["country"] in ("england", "scotland", "wales", "ireland")
        assert sum(r.get("foreignBorn", {}).values()) < 1 and sum(r.get("communities", {}).values()) < 1
        assert r.get("community") is None


def test_the_1965_papers_are_of_1965_regions_and_listed_in_the_pack():
    regions = {r["id"] for r in load(PACK, "recruitment", "pools.json")}
    papers = load(PACK, "recruitment", "newspapers.json")
    assert {p["region"] for p in papers} == regions, "one paper per 1965 region"
    files = load(PACK, "pack.json")["files"]
    assert "recruitment/pools.json" in files and "recruitment/newspapers.json" in files
