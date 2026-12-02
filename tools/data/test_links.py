"""DATA-INST: the `institution` and `club_link` kinds in the validators. Run: python -m pytest tools/data"""
import json
import sys
from pathlib import Path

import pytest

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import validate  # noqa: E402
import validate_staging as vs  # noqa: E402

SRC = ["docs/data/history/clubs/x.md"]
INST = {"id": "test-chapel", "name": "Test Chapel", "type": "church", "confidence": "unverified", "sources": SRC}
PERSON = {"id": "test-patron-1850", "firstName": "Test", "lastName": "Patron", "born": "1850-01-01",
          "country": "england", "confidence": "unverified", "sources": ["https://example.org/p"]}


def link(club, **kw):
    rec = {"id": f"{club}--test-chapel--founded-by", "club": club, "institution": "test-chapel",
           "relation": "founded-by", "from": "1874", "channels": ["members"], "strength": 1,
           "confidence": "unverified", "sources": SRC}
    rec.update(kw)
    return {k: v for k, v in rec.items() if v is not None}


@pytest.fixture
def club():
    return json.loads((validate.DEFAULT_ROOT / "core" / "clubs.json").read_text(encoding="utf-8"))[0]["id"]


@pytest.fixture
def staging(tmp_path):
    d = tmp_path / "staging"
    for f, empty in [("clubs.json", []), ("grounds.json", []), ("people.json", [PERSON]), ("places.json", []),
                     ("era/events.json", []), ("text/en/history.json", {}), ("institutions.json", [INST]),
                     ("club_links.json", [])]:
        (d / f).parent.mkdir(parents=True, exist_ok=True)
        (d / f).write_text(json.dumps(empty), encoding="utf-8")
    return d


def errs(staging, links):
    (staging / "club_links.json").write_text(json.dumps(links), encoding="utf-8")
    return "\n".join(vs.run(staging)[0])


def test_good_files_pass_and_are_planned(staging, club):
    person_link = link(club, id=f"{club}--test-patron-1850--patron", institution=None, person="test-patron-1850",
                       relation="patron", channels=["money"], until="1890", endReason="quarrel")
    (staging / "club_links.json").write_text(json.dumps([link(club), person_link]), encoding="utf-8")
    errors, _w, plan = vs.run(staging)
    assert errors == []
    assert plan["institutions.json"]["add"] == ["test-chapel"]
    assert len(plan["club_links.json"]["add"]) == 2


def test_the_proposed_folder_is_read_too(staging, club):
    (staging / "institutions.json").unlink()
    (staging / "club_links.json").unlink()
    (staging / "proposed").mkdir()
    (staging / "proposed" / "institutions.json").write_text(json.dumps([INST]), encoding="utf-8")
    (staging / "proposed" / "club_links.json").write_text(json.dumps([link(club)]), encoding="utf-8")
    assert vs.run(staging)[0] == []


def test_a_link_with_both_institution_and_person_fails(staging, club):
    assert "exactly one of `institution` / `person`" in errs(staging, [link(club, person="test-patron-1850")])


def test_a_link_with_neither_institution_nor_person_fails(staging, club):
    assert "exactly one of `institution` / `person`" in errs(staging, [link(club, institution=None)])


def test_unknown_references_fail(staging, club):
    assert "unknown institution `nowhere-hall`" in errs(staging, [link(club, institution="nowhere-hall")])
    assert "unknown person `charles-nobody`" in errs(
        staging, [link(club, institution=None, person="charles-nobody")])
    assert "unknown club `no-such-fc`" in errs(staging, [link("no-such-fc")])


def test_enums_dates_strength_and_sources_are_checked(staging, club):
    assert "relation" in errs(staging, [link(club, relation="owner")])
    assert "channels" in errs(staging, [link(club, channels=["cash"])])
    assert "endReason" in errs(staging, [link(club, until="1880", endReason="boredom")])
    assert "is not a year" in errs(staging, [link(club, **{"from": "autumn 1874"})])
    assert "before `from`" in errs(staging, [link(club, **{"from": "1880", "until": "1875"})])
    assert "outside 0-3" in errs(staging, [link(club, strength=4)])
    assert "sources" in errs(staging, [link(club, sources=[])])


def test_an_institution_needs_a_known_type_and_a_source(staging, club):
    (staging / "institutions.json").write_text(json.dumps([dict(INST, type="gym")]), encoding="utf-8")
    assert "type" in errs(staging, [])
    (staging / "institutions.json").write_text(json.dumps([dict(INST, sources=[])]), encoding="utf-8")
    assert "sources" in errs(staging, [])
    (staging / "institutions.json").write_text(json.dumps([dict(INST, color="red")]), encoding="utf-8")
    assert "unknown field `color`" in errs(staging, [])


def test_the_shipped_proposals_pass_and_charles_massey_is_staged():
    assert vs.run()[0] == []
    staged = json.loads((vs.DEFAULT_STAGING / "people.json").read_text(encoding="utf-8"))
    massey = next(p for p in staged if p["id"] == "charles-massey")
    assert massey["sources"]
