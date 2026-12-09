"""FIX-ARG65-POOLS: the 1965 Argentine pool regions and representantes. Run: python -m pytest tools/data/test_arg65_pools.py"""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import validate  # noqa: E402

PACK = validate.DEFAULT_ROOT / "season-1965"


def load(*parts):
    return json.loads(PACK.joinpath(*parts).read_text(encoding="utf-8"))


def test_every_1965_argentine_club_is_in_one_pool_region():
    clubs = [c["id"] for c in load("clubs.json") if c.get("country") == "argentina"]
    pools = load("recruitment", "pools.json")
    listed = [c for r in pools for c in r["clubs"]]
    assert sorted(listed) == sorted(set(listed)), "a club in two regions"
    assert sorted(set(clubs) - set(listed)) == []


def test_the_1965_regions_are_argentine_of_the_professional_era():
    for r in load("recruitment", "pools.json"):
        assert r["country"] == "argentina"
        assert r.get("community") is None, r["id"]
        assert r["careerCountries"] == ["argentina"]
        assert r["from"] <= 1965 and r.get("until") is None
        assert set(r["foreignBorn"]) == {"italy", "spain", "uruguay", "paraguay"}


def test_the_representantes_write_only_to_argentine_clubs_from_1965_regions():
    regions = {r["id"] for r in load("recruitment", "pools.json")}
    agents = load("recruitment", "agents.json")
    assert agents
    for a in agents:
        assert a["region"] in regions
        assert a["clubCountries"] == ["argentina"]


def test_the_pack_lists_its_recruitment_files():
    files = load("pack.json")["files"]
    assert "recruitment/pools.json" in files and "recruitment/agents.json" in files


def test_the_scotch_agents_and_the_1893_regions_end_before_1965():
    core = validate.DEFAULT_ROOT / "core" / "recruitment" / "agents.json"
    for a in json.loads(core.read_text(encoding="utf-8")):
        assert a["until"] < 1965 and "argentina" not in a["clubCountries"]
    old = validate.DEFAULT_ROOT / "season-1893" / "recruitment" / "pools.json"
    for r in json.loads(old.read_text(encoding="utf-8")):
        assert r["until"] < 1965
