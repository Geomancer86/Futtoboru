"""TAC66-20: tests for tactics/eras.json (the shape-and-role timeline by country). Run: python -m pytest tools/data"""
import json
import shutil
import sys
from pathlib import Path

import pytest

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import packcopy  # noqa: E402
import validate  # noqa: E402

ROOT = validate.DEFAULT_ROOT
FILE = Path("core") / "tactics" / "eras.json"


@pytest.fixture
def pack(tmp_path):
    dst = tmp_path / "gamedata"
    packcopy.copy_core(ROOT, dst)
    shutil.copytree(ROOT.parent / "mods" / "language", tmp_path / "mods" / "language")
    return dst


def edit(pack, change):
    f = pack / FILE
    data = json.loads(f.read_text(encoding="utf-8"))
    change(data)
    f.write_text(json.dumps(data, indent=2), encoding="utf-8")
    return [e for e in validate.validate(pack).errors if "eras.json" in str(e)]


def test_shipped_timeline_is_valid():
    data = json.loads((ROOT / FILE).read_text(encoding="utf-8"))
    assert [e for e in validate.validate(ROOT).errors if "eras.json" in str(e)] == []
    assert {r["kind"] for r in data["rows"]} == {"shape", "role"}
    assert any(r["confidence"] == "placeholder" for r in data["rows"])


def test_bad_rows_are_rejected(pack):
    def change(d):
        d["rows"][0]["ref"] = "nowhere"
        d["rows"][1]["country"] = "atlantis"
        d["rows"][2]["fromSeason"] = 1500
        d["rows"][3]["kind"] = "tie"
        d["rows"][4]["id"] = d["rows"][5]["id"]
        d["rows"][6]["source"] = {"tag": "X", "ref": ""}
    errors = edit(pack, change)
    for needle in ("nowhere", "atlantis", "fromSeason", "`kind`", "duplicate row", "`source`"):
        assert any(needle in str(e) for e in errors), needle


def test_one_row_per_kind_ref_and_country(pack):
    def change(d):
        twin = dict(d["rows"][0])
        twin["id"] = "twin-row"
        d["rows"].append(twin)
    assert any("second row" in str(e) for e in edit(pack, change))


def test_a_sourced_row_cannot_cite_a_placeholder(pack):
    def change(d):
        row = next(r for r in d["rows"] if r["confidence"] == "placeholder")
        row["confidence"] = "medium"
    assert any("placeholder" in str(e) for e in edit(pack, change))
