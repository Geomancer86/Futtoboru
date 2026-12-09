"""TAC-09: tests for the sourced tactic presets spec (tactics/presets.json). Run: python -m pytest tools/data"""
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
FILE = Path("core") / "tactics" / "presets.json"


@pytest.fixture
def pack(tmp_path):
    dst = tmp_path / "gamedata"
    packcopy.copy_core(ROOT, dst)  # START-89: core only (shipped start-season packs point at core)
    shutil.copytree(ROOT.parent / "mods" / "language", tmp_path / "mods" / "language")
    return dst


def edit(pack, change):
    f = pack / FILE
    data = json.loads(f.read_text(encoding="utf-8"))
    change(data)
    f.write_text(json.dumps(data, indent=2), encoding="utf-8")
    return [e for e in validate.validate(pack).errors if "presets.json" in str(e)]


def test_shipped_presets_are_valid_and_sourced():
    data = json.loads((ROOT / FILE).read_text(encoding="utf-8"))
    assert [e for e in validate.validate(ROOT).errors if "presets.json" in str(e)] == []
    ids = {p["id"] for p in data["presets"]}
    assert {"preston-passing", "olympic-long-passing", "old-dribbling", "sheffield-passing-on"} <= ids
    for p in data["presets"]:
        assert p["sources"], p["id"]


def test_unknown_step_is_an_error(pack):
    errors = edit(pack, lambda d: d["presets"][0]["steps"].update({"passing": "tikiTaka"}))
    assert any("unknown step" in str(e) for e in errors), errors


def test_unknown_setting_and_shape_are_errors(pack):
    def change(d):
        d["presets"][0]["steps"]["pressing"] = "high"
        d["presets"][1]["shape"] = "oneBack"
    errors = edit(pack, change)
    assert any("unknown setting" in str(e) for e in errors), errors
    assert any("`shape`" in str(e) for e in errors), errors


def test_note_for_the_wrong_place_is_an_error(pack):
    errors = edit(pack, lambda d: d["presets"][0]["notes"].update({"GOALKEEPER": "middleEarly"}))
    assert any("is not for" in str(e) for e in errors), errors


def test_a_preset_needs_a_source_and_known_text(pack):
    def change(d):
        d["presets"][0]["sources"] = []
        d["presets"][1]["nameKey"] = "tac_preset_missing_key"
    errors = edit(pack, change)
    assert any("sources" in str(e) for e in errors), errors
    assert any("not in the language bundles" in str(e) for e in errors), errors
