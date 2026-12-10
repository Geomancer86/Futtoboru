"""ASM-21: core/politics/temptations.json rows follow the temptation schema and carry no person. Run: python -m pytest tools/data/test_temptations.py"""
import copy
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import validate  # noqa: E402

FILE = validate.DEFAULT_ROOT / "core" / "politics" / "temptations.json"


def errors(row):
    rep = validate.Report()
    validate.check_record(row, "temptation", "temptations[0]", rep, [])
    return rep.errors


def shipped():
    return json.loads(FILE.read_text(encoding="utf-8"))


def test_the_shipped_rows_are_clean_and_registered():
    rows = shipped()
    assert rows and all(errors(r) == [] for r in rows)
    pack = json.loads((FILE.parent.parent / "pack.json").read_text(encoding="utf-8"))
    assert "politics/temptations.json" in pack["files"]


def test_a_row_with_a_person_field_is_rejected():
    for field in ("person", "name", "holder", "personId"):
        bad = copy.deepcopy(shipped()[0])
        bad[field] = "x"
        assert any("names no person" in e for e in errors(bad)), field
