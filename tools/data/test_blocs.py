"""ASM-03: core/politics/blocs.json rows follow the bloc_rule schema. Run: python -m pytest tools/data/test_blocs.py"""
import copy
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import validate  # noqa: E402

FILE = validate.DEFAULT_ROOT / "core" / "politics" / "blocs.json"


def errors(row):
    rep = validate.Report()
    validate.check_record(row, "bloc_rule", "blocs[0]", rep, [])
    return rep.errors


def shipped():
    return json.loads(FILE.read_text(encoding="utf-8"))


def test_the_shipped_rows_are_clean_and_registered():
    rows = shipped()
    assert rows and all(errors(r) == [] for r in rows)
    pack = json.loads((FILE.parent.parent / "pack.json").read_text(encoding="utf-8"))
    assert "politics/blocs.json" in pack["files"]


def test_the_four_default_blocs_and_the_five_stakeholders_exist_and_name_no_country():
    rows = shipped()
    blocs = {r["bloc"] for r in rows if r["type"] == "bloc"}
    assert {"big", "small-top", "lower", "regions"} <= blocs
    stakeholders = {r["bloc"] for r in rows if r["type"] == "stakeholder"}
    assert {"players-union", "fans", "media", "sponsors", "government"} <= stakeholders
    # D80: the world decides, not a list; only the era-dated "outside" row (POL88-01) names a country
    assert all("country" not in r for r in rows if r["type"] != "outside")
    assert all(r["confidence"] == "placeholder" for r in rows if r["type"] == "stakeholder")


def test_the_dated_rows_of_fix_pol88():
    rows = shipped()
    union = [r for r in rows if r["id"] == "stakeholder-players-union"][0]
    assert union["from"] > 1888  # POL88-04: no union in an 1888 letter
    assert all(r["from"] > 1888 for r in rows if r["bloc"] in ("sponsors", "government") and r["type"] == "stakeholder")
    assert any(r["type"] == "question" and r["bloc"] == "tv" and r["from"] > 1888 for r in rows)  # POL88-03
    assert any(r["type"] == "outside" and r["country"] == "england" for r in rows)  # POL88-01
    assert {r["bloc"] for r in rows if r["type"] == "needword"} == {"wages", "tv"}  # POL88-05


def test_a_bad_row_is_an_error():
    bad = copy.deepcopy(shipped()[0])
    del bad["bloc"]
    bad["club"] = 5
    out = errors(bad)
    assert any("bloc" in e for e in out) and any("club" in e for e in out)
