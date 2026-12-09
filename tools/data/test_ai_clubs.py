"""W65-10 (D73, WORLD_1965 5.2): an `aiOnly` club record and the sourced `stars` its generated squad is built around.
Run: python -m pytest tools/data/test_ai_clubs.py"""
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import validate  # noqa: E402

WHERE = "core/clubs.json"


def club(**extra):
    rec = {"id": "penarol", "name": "Peñarol", "country": "uruguay", "sources": ["https://www.rsssf.org/"]}
    rec.update(extra)
    return rec


def errors(rec):
    rep = validate.Report()
    validate.check_record(rec, "club", f"{WHERE}[0]", rep, [])
    validate.check_ai_club(rec, f"{WHERE}[0]", rep)
    return "\n".join(rep.errors)


def test_ai_only_club_with_stars_is_clean():
    assert errors(club(aiOnly=True, stars=["alberto-spencer", "pedro-rocha"])) == ""


def test_plain_club_still_clean():
    assert errors(club()) == ""


def test_stars_need_ai_only():
    assert "only an `aiOnly` club" in errors(club(stars=["alberto-spencer"]))


def test_star_listed_twice():
    assert "listed twice" in errors(club(aiOnly=True, stars=["alberto-spencer", "alberto-spencer"]))


def test_ai_only_must_be_bool():
    assert errors(club(aiOnly="yes")) != ""
