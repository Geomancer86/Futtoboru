"""ASM-15: core/politics/advisors.json rows follow the advisor_rule schema. Run: python -m pytest tools/data/test_advisors.py"""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import validate  # noqa: E402

FILE = validate.DEFAULT_ROOT / "core" / "politics" / "advisors.json"


def errors(row):
    rep = validate.Report()
    validate.check_record(row, "advisor_rule", "advisors[0]", rep, [])
    return rep.errors


def shipped():
    return json.loads(FILE.read_text(encoding="utf-8"))


def test_the_shipped_rows_are_clean_registered_and_placeholder():
    rows = shipped()
    assert rows and all(errors(r) == [] for r in rows)
    assert all(r["confidence"] == "placeholder" for r in rows)
    pack = json.loads((FILE.parent.parent / "pack.json").read_text(encoding="utf-8"))
    assert "politics/advisors.json" in pack["files"]


def test_the_grid_has_nine_cells_and_seven_portfolios_and_names_no_country():
    rows = shipped()
    cells = {(r["law"], r["ethic"]) for r in rows if r["type"] == "alignment"}
    assert len(cells) == 9
    assert len([r for r in rows if r["type"] == "portfolio"]) == 7
    assert all("country" not in r for r in rows)  # D80
