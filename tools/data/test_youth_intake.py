"""RG-15: tests for the youth intake dates (youth/intake.json). Run: python -m pytest tools/data"""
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
FILE = Path("core") / "youth" / "intake.json"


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
    return [e for e in validate.validate(pack).errors if "intake.json" in str(e)]


def test_shipped_file_is_valid_and_has_the_producer_dates():
    data = json.loads((ROOT / FILE).read_text(encoding="utf-8"))
    assert [e for e in validate.validate(ROOT).errors if "intake.json" in str(e)] == []
    by = {e["region"]: e for e in data["entries"]}
    assert (by["sheffield"]["from"], by["sheffield"]["status"]) == (1889, "sourced")
    assert (by["london"]["from"], by["london"]["status"]) == (1892, "sourced")
    assert (by["*"]["from"], by["*"]["status"]) == (1904, "placeholder")


def test_a_bad_status_is_an_error(pack):
    assert edit(pack, lambda d: d["entries"][0].__setitem__("status", "guess"))


def test_a_missing_default_region_is_an_error(pack):
    assert edit(pack, lambda d: d.__setitem__("entries", d["entries"][:2]))


def test_a_region_twice_is_an_error(pack):
    assert edit(pack, lambda d: d["entries"].append(dict(d["entries"][0], id="again")))


def test_a_missing_source_is_an_error(pack):
    assert edit(pack, lambda d: d["entries"][0].pop("source"))
