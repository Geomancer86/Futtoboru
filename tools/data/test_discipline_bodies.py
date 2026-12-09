"""ARGD-11: core/discipline/bodies.json rows follow the discipline_body schema. Run: python -m pytest tools/data/test_discipline_bodies.py"""
import copy
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import validate  # noqa: E402

FILE = validate.DEFAULT_ROOT / "core" / "discipline" / "bodies.json"


def errors(row):
    rep = validate.Report()
    validate.check_record(row, "discipline_body", "bodies[0]", rep, [])
    return rep.errors


def shipped():
    return json.loads(FILE.read_text(encoding="utf-8"))


def test_the_shipped_rows_are_clean():
    rows = shipped()
    assert rows and all(errors(r) == [] for r in rows)


def test_argentina_has_the_tribunal_with_the_suspension_formula():
    row = next(r for r in shipped() if r["country"] == "argentina")
    assert row["name"] == "Tribunal de Penas de la AFA"
    assert any(f["kind"] == "player-suspension" and "{n}" in f["text"] for f in row["formulae"])


def test_a_row_with_no_name_or_a_bad_field_is_an_error():
    bad = copy.deepcopy(shipped()[0])
    del bad["name"]
    bad["fine"] = 5
    out = errors(bad)
    assert any("name" in e for e in out) and any("fine" in e for e in out)
