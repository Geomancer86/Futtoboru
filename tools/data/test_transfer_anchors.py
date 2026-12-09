"""TRF-16 (D73): transfers/anchors.json, dated real moves made by AI buyers in Historical.
Run: python -m pytest tools/data/test_transfer_anchors.py"""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import validate  # noqa: E402

ROOT = validate.DEFAULT_ROOT
WHERE = "core/transfers/anchors.json"


def shipped():
    return json.loads((ROOT / "core" / "transfers" / "anchors.json").read_text(encoding="utf-8"))


def errors(rows):
    rep = validate.Report()
    for i, r in enumerate(rows):
        validate.check_record(r, "transfer_anchor", f"{WHERE}[{i}]", rep, [])
    validate.check_transfer_anchors(rows, WHERE, rep)
    return "\n".join(rep.errors)


def test_shipped_file_is_listed_and_clean():
    pack = json.loads((ROOT / "core" / "pack.json").read_text(encoding="utf-8"))
    assert "transfers/anchors.json" in pack["files"]
    assert shipped()
    assert errors(shipped()) == ""


def test_same_club_twice_and_duplicate_ids_fail():
    r = shipped()[0]
    assert "different clubs" in errors([dict(r, to=r["from"])])
    assert "listed twice" in errors([r, dict(r, person="other-man-1900")])


def test_fee_needs_currency_and_text_and_a_source():
    r = shipped()[0]
    no_cur = {k: v for k, v in r.items() if k != "currency"}
    assert "come together" in errors([no_cur])
    no_text = {k: v for k, v in r.items() if k != "feeText"}
    assert "feeText" in errors([no_text])
    assert "no source" in errors([dict(r, sources=[], confidence="medium")])
