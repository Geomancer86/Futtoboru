"""W65-03: dated memberships of countries in FIFA and the confederations. Run: python -m pytest tools/data"""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
from test_data import edit, errors, pack  # noqa: E402,F401  (pack is a fixture)
import validate  # noqa: E402

SRC = ["https://en.wikipedia.org/wiki/FIFA"]


def shipped(name):
    return json.loads((validate.DEFAULT_ROOT / "core" / name).read_text(encoding="utf-8"))


def country(cid):
    return next(c for c in shipped("countries.json") if c["id"] == cid)


def test_shipped_bodies_and_spells():
    bodies = {a["id"]: a["founded"][:10] for a in shipped("authorities.json")}
    assert bodies["fifa"] == "1904-05-21"
    assert bodies["conmebol"] == "1916-07-09" and bodies["uefa"] == "1954-06-15" and bodies["afc"] == "1954-05-08"
    assert bodies["caf"] == "1957-02-08" and bodies["concacaf"] == "1961-09-18" and bodies["ofc"].startswith("1966")
    eng = country("england")
    assert not validate.membership_on(eng, "fifa", "1904-12-31")
    assert validate.membership_on(eng, "fifa", "1905-04-14")
    assert not validate.membership_on(eng, "fifa", "1922-06-01")  # out over the Central Powers
    assert not validate.membership_on(eng, "fifa", "1935-06-01")  # out over broken time
    assert validate.membership_on(eng, "fifa", "1950-06-25")
    assert validate.membership_on(country("argentina"), "conmebol", "1916-07-09")
    assert not validate.membership_on(country("argentina"), "fifa", "1912-06-30")
    assert validate.membership_on(country("west-germany"), "uefa", "1965-08-21")
    assert not validate.membership_on(country("west-germany"), "fifa", "1950-06-25")


def set_memberships(pack, spells):
    edit(pack / "core" / "countries.json",
         lambda d: next(c for c in d if c["id"] == "england").update({"memberships": spells}))


def test_unknown_body_and_spell_before_founding_are_errors(pack):
    set_memberships(pack, [{"body": "atlantis-fa", "from": "1950", "sources": SRC},
                           {"body": "uefa", "from": "1950-01-01", "sources": SRC}])
    out = errors(pack)
    assert "`atlantis-fa` is not in authorities.json" in out
    assert "1950-01-01 is before `uefa` was founded (1954-06-15)" in out


def test_overlapping_or_backward_spells_are_errors(pack):
    set_memberships(pack, [{"body": "fifa", "from": "1905", "until": "1920", "sources": SRC},
                           {"body": "fifa", "from": "1920-06", "sources": SRC},
                           {"body": "uefa", "from": "1960", "until": "1955", "sources": SRC}])
    out = errors(pack)
    assert "overlaps the spell before in `fifa`" in out
    assert "`from` 1960 is after `until` 1955" in out


def test_spell_outside_the_state_and_missing_source_are_errors(pack):
    edit(pack / "core" / "countries.json", lambda d: next(c for c in d if c["id"] == "germany").update(
        {"from": "1949-05-23", "until": "1990-10-02",
         "memberships": [{"body": "fifa", "from": "1904-05-21", "sources": SRC}, {"body": "uefa", "from": "1954"}]}))
    out = errors(pack)
    assert "is before the country's `from` 1949-05-23" in out
    assert "runs past the country's `until` 1990-10-02" in out
    assert "missing field `sources`" in out
