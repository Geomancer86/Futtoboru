"""TAC-WHY: tests for tactics/measured_why.json (measured lines per tactic step). Run: python -m pytest tools/data"""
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
FILE = Path("core") / "tactics" / "measured_why.json"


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
    return [e for e in validate.validate(pack).errors if "measured_why.json" in str(e)]


def test_shipped_file_is_valid():
    assert [e for e in validate.validate(ROOT).errors if "measured_why.json" in str(e)] == []


def test_unknown_step_is_an_error(pack):
    assert edit(pack, lambda d: d["rows"][0].update(step="nope"))


def test_stars_must_follow_the_net(pack):
    assert edit(pack, lambda d: d["rows"][0].update(stars=5))


def test_a_second_row_for_a_step_is_an_error(pack):
    assert edit(pack, lambda d: d["rows"].append(dict(d["rows"][0], id="again")))


def test_placeholder_confidence_is_refused(pack):
    assert edit(pack, lambda d: d["rows"][0].update(confidence="placeholder"))
