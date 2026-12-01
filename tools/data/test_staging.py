"""Tests for the staging pack tool (D42). Run: python -m pytest tools/data"""
import json
import sys
from pathlib import Path

import pytest

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import validate  # noqa: E402
import validate_staging as vs  # noqa: E402

PERSON = {"id": "test-man-1860", "firstName": "Test", "lastName": "Man", "born": "1860-01-01", "country": "england",
          "confidence": "unverified", "sources": ["https://example.org/test"]}
PLACE = {"id": "test-town", "name": "Test Town", "kind": "town", "country": "england",
         "population": {"count": 1000, "year": 1881}, "confidence": "unverified", "sources": ["https://example.org"]}


@pytest.fixture
def staging(tmp_path):
    d = tmp_path / "staging"
    for f, empty in [("clubs.json", []), ("grounds.json", []), ("people.json", []), ("places.json", []),
                     ("era/events.json", []), ("text/en/history.json", {})]:
        (d / f).parent.mkdir(parents=True, exist_ok=True)
        (d / f).write_text(json.dumps(empty), encoding="utf-8")
    return d


def put(staging, name, data):
    (staging / name).write_text(json.dumps(data), encoding="utf-8")


def errs(staging):
    return "\n".join(vs.run(staging)[0])


def test_the_shipped_staging_pack_passes():
    assert vs.run()[0] == []


def test_empty_staging_passes_and_clean_records_pass(staging):
    assert vs.run(staging)[0] == []
    put(staging, "people.json", [PERSON])
    put(staging, "places.json", [PLACE])
    errors, _w, plan = vs.run(staging)
    assert errors == []
    assert plan["people.json"]["add"] == ["test-man-1860"]


def test_id_clash_with_core_fails_unless_replaces(staging):
    core_person = json.loads((validate.DEFAULT_ROOT / "core" / "people.json").read_text(encoding="utf-8"))[0]
    clash = dict(PERSON, id=core_person["id"])
    put(staging, "people.json", [clash])
    assert "already exists in core" in errs(staging)
    put(staging, "people.json", [dict(clash, replaces=True)])
    errors, _w, plan = vs.run(staging)
    assert errors == []
    assert plan["people.json"]["replace"] == [core_person["id"]]


def test_unknown_field_fails(staging):
    put(staging, "people.json", [dict(PERSON, shoeSize=9)])
    assert "shoeSize" in errs(staging)


@pytest.mark.parametrize("change", [
    {"kind": "metropolis"}, {"id": "Bad Slug"}, {"area": "nowhere-land", "country": None},
    {"country": None}, {"sources": []}, {"confidence": "sure"}, {"population": {"count": -1, "year": 1881}},
    {"lat": 120}, {"extra": 1}])
def test_bad_place_fails(staging, change):
    place = {k: v for k, v in dict(PLACE, **change).items() if v is not None}
    put(staging, "places.json", [place])
    assert errs(staging) != ""


def test_duplicate_place_id_fails(staging):
    put(staging, "places.json", [PLACE, PLACE])
    assert "duplicate place id" in errs(staging)
