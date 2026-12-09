"""ARG67-13: the split block's dated `stages` (foreign/leagues.json). Run: python -m pytest tools/data/test_split_stages.py"""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import validate  # noqa: E402

LEAGUES = HERE.parent.parent / "futtoboru-core" / "src" / "main" / "resources" / "foreign" / "leagues.json"


def errors(split):
    rep = validate.Report()
    validate.check_split_stages(split, "w", rep)
    return rep.errors


def block(frm, until, stages):
    return {"from": frm, "until": until, "stages": stages}


def test_the_shipped_argentine_split_passes_and_has_1968_and_1969_blocks():
    arg = [e for e in json.loads(LEAGUES.read_text(encoding="utf-8")) if e["id"] == "argentine-primera-division"][0]
    assert errors(arg["split"]) == []
    second = {b["from"]: b for b in arg["split"]["second"]["stages"]}
    assert [s["kind"] for s in second["1968"]["stages"]] == ["round-robin", "playoff"]
    assert second["1969"]["stages"][0]["clubs"] == 18


def test_a_bad_kind_overlap_and_missing_numbers_are_errors():
    split = {"first": {"stages": [block("1967", "1969", [{"kind": "zones", "zones": 2}]),
                                  block("1969", "1970", [{"kind": "league"}])]},
             "second": {"stages": [block("1968", "1968", [{"kind": "playoff"}, {"kind": "round-robin"}])]}}
    text = "\n".join(errors(split))
    assert "overlaps" in text and "`kind` one of" in text
    assert "`position`" in text and "`clubs`" in text


def test_no_stages_is_fine():
    assert errors({"first": {"id": "a"}, "second": {"id": "b"}}) == []
