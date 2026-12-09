"""ARG67-03 (ARGENTINA_1967 2.1): regional bodies (kind + nameHistory), one pyramid per body, the qualification
edge's `season`. SAMPLE DATA ONLY (an invented body, not a real league). Run: python -m pytest tools/data/test_regional_schema.py"""
import copy
import json
import shutil
import sys
from pathlib import Path

import pytest

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import assign_ids  # noqa: E402
import packcopy  # noqa: E402
import validate  # noqa: E402

ROOT = validate.DEFAULT_ROOT

BODY = {"id": "sample-regional-body", "name": "Sample Regional League", "country": "england", "kind": "regional",
        "founded": "1920-01-01T00:00:00", "sources": ["sample (test fixture)"],
        "nameHistory": [{"from": "1920", "until": "1976-12-31", "name": "Sample Federation"},
                        {"from": "1977", "name": "Sample League"}]}
PYRAMID = {"id": "sample-regional-pyramid", "name": "Sample regional pyramid", "body": "sample-regional-body",
           "country": "england",
           "levels": [{"from": "1960", "until": "1969", "level": 1, "divisions": ["football-league"]}],
           "sources": [], "confidence": "placeholder"}
EDGE = {"source": "LEAGUE_PLACE", "pyramid": "sample-regional-pyramid", "level": 1, "places": [1],
        "season": "previous"}


@pytest.fixture
def pack(tmp_path):
    dst = tmp_path / "gamedata"
    packcopy.copy_core(ROOT, dst)
    shutil.copytree(ROOT.parent / "mods" / "language", tmp_path / "mods" / "language")
    return dst


def write(root, body=BODY, pyramids=(PYRAMID,), edge=EDGE):
    core = root / "core"

    def add(name, rows):
        rec = json.loads((core / name).read_text(encoding="utf-8"))
        (core / name).write_text(json.dumps(rec + [copy.deepcopy(r) for r in rows], ensure_ascii=False),
                                 encoding="utf-8")

    add("authorities.json", [body])
    add("pyramids.json", list(pyramids))
    add("qualification.json", [{"to": "fa-cup", "from": "1960", "until": "1960", "edges": [edge], "sources": [],
                                "confidence": "placeholder"}])
    assign_ids.assign(root, strict=False)


def errors(root):
    return "\n".join(validate.validate(root).errors)


def test_sample_regional_pyramid_validates(pack):
    write(pack)
    assert errors(pack) == ""


def test_bad_name_history_and_kind_are_refused(pack):
    body = copy.deepcopy(BODY)
    body["nameHistory"][1]["from"] = "1910"
    body["kind"] = "province"
    write(pack, body=body)
    out = errors(pack)
    assert "names run oldest first" in out
    assert "before the body was founded" in out
    assert "kind" in out


def test_one_pyramid_per_body_and_its_country(pack):
    second = copy.deepcopy(PYRAMID)
    second.update({"id": "sample-regional-pyramid-2", "country": "scotland"})
    write(pack, pyramids=(PYRAMID, second))
    out = errors(pack)
    assert "one pyramid per body" in out
    assert "is not the country of `sample-regional-body`" in out


def test_regional_levels_stay_inside_the_body_life(pack):
    body = copy.deepcopy(BODY)
    body["dissolved"] = "1965-01-01T00:00:00"
    p = copy.deepcopy(PYRAMID)
    p["levels"][0].update({"from": "1910", "until": "1969"})
    write(pack, body=body, pyramids=(p,))
    out = errors(pack)
    assert "was founded" in out
    assert "was dissolved" in out


def test_season_is_current_or_previous_on_a_league_place_edge(pack):
    write(pack, edge={**EDGE, "season": "next"})
    assert "season" in errors(pack)
    write_pack = pack.parent / "second"
    packcopy.copy_core(ROOT, write_pack / "gamedata")
    shutil.copytree(ROOT.parent / "mods" / "language", write_pack / "mods" / "language")
    write(write_pack / "gamedata", edge={"source": "HOLDER", "season": "previous"})
    assert "`season` is a `LEAGUE_PLACE` edge's" in errors(write_pack / "gamedata")


def add_body_calendar(root, body):
    """ARG67-04: a regional body's own calendar, as a `countryCalendars` entry of the 1888-89 season"""
    path = root / "core" / "seasons" / "1888-89" / "season.json"
    season = json.loads(path.read_text(encoding="utf-8"))
    rule = {"weekday": "saturday", "confidence": "placeholder"}
    season.setdefault("countryCalendars", []).append(
        {"body": body, "country": "england", "inverted": False,
         "league": {"opens": {**rule, "onOrAfter": "09-01"}, "closes": {**rule, "onOrBefore": "04-30"},
                    "sources": ["sample (test fixture)"]}})
    path.write_text(json.dumps(season, ensure_ascii=False), encoding="utf-8")


def test_a_regional_body_may_have_its_own_calendar(pack):
    write(pack)
    add_body_calendar(pack, "sample-regional-body")
    assert errors(pack) == ""


def test_a_calendar_body_must_be_a_regional_body(pack):
    write(pack)
    add_body_calendar(pack, "football-league")
    assert "is not a regional body" in errors(pack)
