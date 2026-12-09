"""TAC66-09: tests for tactics/roles.json (the dated roles per place kind). Run: python -m pytest tools/data"""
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
FILE = Path("core") / "tactics" / "roles.json"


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
    return [e for e in validate.validate(pack).errors if "roles.json" in str(e)]


def test_shipped_roles_are_valid():
    data = json.loads((ROOT / FILE).read_text(encoding="utf-8"))
    assert [e for e in validate.validate(ROOT).errors if "roles.json" in str(e)] == []
    assert {"stopper", "sweeper", "playmaker", "target-man"} <= {r["id"] for r in data["roles"]}


def test_bad_row_is_rejected(pack):
    def change(d):
        d["roles"][0]["places"] = ["nowhere"]
        d["roles"][1]["id"] = d["roles"][2]["id"]
        d["roles"][3]["duty"] = "FLY"
        d["roles"][4]["whyKey"] = "tac_role_why_missing"
        d["roles"][5]["fromSeason"] = 1700
        d["roles"][6]["eraFrom"] = "no-such-event"
        d["roles"][7]["instant"] = {"attack": 2.0}
    errors = " ".join(str(e) for e in edit(pack, change))
    for needle in ("not a place", "duplicate role", "`duty`", "not in the language bundles", "`fromSeason`",
                   "not an era event", "`instant`"):
        assert needle in errors, (needle, errors)


def test_disc_offset_bounds_are_checked(pack):
    """REV65-11: the tactics board's disc offset bounds are numbers in (0, 0.5]."""
    def change(d):
        d["discOffset"] = {"depth": 0, "lateral": "wide", "speed": 1}
    errors = " ".join(str(e) for e in edit(pack, change))
    for needle in ("`discOffset.depth`", "`discOffset.lateral`", "unknown field `speed`"):
        assert needle in errors, (needle, errors)
