"""W65-04: national associations, FIFA and the confederations as era bodies. Run: python -m pytest tools/data"""
import json
import sys
from pathlib import Path

import pytest

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
from test_data import _body, _body_errors  # noqa: E402
import validate  # noqa: E402

WORLD = {"fifa", "conmebol", "uefa", "concacaf", "afc", "caf", "ofc"}


def shipped(name):
    return json.loads((validate.DEFAULT_ROOT / "core" / name).read_text(encoding="utf-8"))


BODIES = {b["id"]: b for b in shipped("era/bodies.json")["bodies"]}
COUNTRIES = {c["id"]: c for c in shipped("countries.json")}


def test_associations_and_world_bodies_exist():
    for bid in ("fa", "sfa", "faw", "ifa", "fai", "aafl", "figc", "rfef", "fff", "dfb", "dfb-1950", "knvb", "fpf",
                "fifa", "conmebol", "uefa", "concacaf"):
        assert bid in BODIES, bid
    assert BODIES["fifa"]["kind"] == "world" and BODIES["uefa"]["kind"] == "confederation"
    assert BODIES["dfb"]["dissolved"] == "1940-01-01" and BODIES["dfb-1950"]["from"] == "1950-01-21"
    assert BODIES["dfb-1950"]["country"] == "west-germany"
    for bid in WORLD & set(BODIES):  # no new body meets or holds a power yet (WORLD_1965 4.2)
        assert "meets" not in BODIES[bid] and not BODIES[bid].get("powers"), bid


def test_powers_only_on_t1_t2():
    for bid in ("figc", "rfef", "fff", "dfb-1950", "knvb", "fpf"):
        assert {p["power"] for p in BODIES[bid]["powers"]} == {"competition", "eligibility", "wages-transfers"}
    for bid in ("fai", "cbd", "auf", "fmf"):
        assert "powers" not in BODIES[bid], bid


def test_parent_edges_follow_country_memberships_and_mirror_members():
    """Every FIFA/confederation edge of an association starts on a day its country was in that body, and the
    world body lists the association as a member over the same span."""
    for b in BODIES.values():
        for p in b.get("parents", []):
            if p["id"] not in WORLD or b["id"] in WORLD:
                continue
            c = COUNTRIES[b["country"]]
            assert validate.membership_on(c, p["id"], p["from"]), (b["id"], p)
            seat = {"id": b["id"], "weight": 1, "from": p["from"]}
            if "until" in p:
                seat["until"] = p["until"]
            assert seat in BODIES[p["id"]]["members"], (b["id"], p)
    for w in WORLD & set(BODIES):
        for m in BODIES[w]["members"]:
            assert any(p["id"] == w and p["from"] == m["from"] for p in BODIES[m["id"]]["parents"]), (w, m)


def test_afa_names_by_date():
    afa = BODIES["aafl"]
    assert validate.body_name_on(afa, "1893-02-21") == "Argentine Association Football League"
    assert validate.body_name_on(afa, "1905-06-01") == "Argentine Football Association"
    assert validate.body_name_on(afa, "1934-11-02") == "Asociacion de Football Amateur y Profesionales"
    assert validate.body_name_on(afa, "1965-04-01") == "Asociacion del Futbol Argentino"


@pytest.mark.parametrize("names, text", [
    ([], "non-empty"),
    ([{"from": "1870", "name": "Early"}], "before the body's `from`"),
    ([{"from": "1890", "name": "B"}, {"from": "1885", "name": "A"}], "oldest first"),
    ([{"from": "1890", "name": " "}], "expected {from"),
    ([{"from": "1890", "name": "A", "until": "1889"}], "not before `from`"),
    ([{"from": "1890", "name": "A", "colour": "red"}], "unknown field"),
])
def test_bad_name_history(names, text):
    assert text in _body_errors(_body(nameHistory=names))


def test_good_name_history_and_kinds():
    assert _body_errors(_body(kind="world", nameHistory=[{"from": "1880-01-01", "name": "A"},
                                                         {"from": "1903", "name": "B"}])) == ""
    assert _body_errors(_body(kind="confederation")) == ""
