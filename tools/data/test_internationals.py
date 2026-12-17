"""NAT-01 (NATIONAL_SIDES 6-7): internationals/competitions.json, selection.json and sides.json, and the optional
fields of home_championship.json. Run: python -m pytest tools/data/test_internationals.py"""
import copy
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
NAMES = ("competitions", "selection", "sides", "home_championship")


def shipped(name):
    return json.loads((ROOT / "core" / "internationals" / f"{name}.json").read_text(encoding="utf-8"))


@pytest.fixture
def pack(tmp_path):
    dst = tmp_path / "gamedata"
    packcopy.copy_core(ROOT, dst)
    shutil.copytree(ROOT.parent / "mods" / "language", tmp_path / "mods" / "language")
    return dst


def write(root, name, data):
    (root / "core" / "internationals" / f"{name}.json").write_text(json.dumps(data, ensure_ascii=False),
                                                                    encoding="utf-8")


def errors(root):
    return "\n".join(validate.validate(root).errors)


def test_files_are_listed_and_sourced():
    files = json.loads((ROOT / "core" / "pack.json").read_text(encoding="utf-8"))["files"]
    for n in NAMES:
        assert f"internationals/{n}.json" in files
        for r in shipped(n):
            assert r["sources"] or r["confidence"] == "placeholder", (n, r["id"])
    assert len(shipped("home_championship")) == 146  # less the 3 of Ireland v Spain 1965 (Group 9's file); less the 4 of Argentina's 1965 qualifying group (its own file, NAT66C-01b); 18 England and Scotland 1965-66 (NATREV-02; their Group 8 is a tournament file) + 24 Home Championship + 63 Argentina + 38 Republic of Ireland 1965-72 + 10 more Sudamericano 1967 (NAT-D-BR-URU)


def test_shipped_core_validates(pack):
    assert errors(pack) == ""


def test_optional_match_fields(pack):
    hc = copy.deepcopy(shipped("home_championship"))
    hc[0].update({"kickOff": "15:00", "stage": "group", "group": "1", "assemble": 3, "release": 1, "neutral": False,
                  "score": "1-0"})
    write(pack, "home_championship", hc)
    assert errors(pack) == ""
    hc[0]["assemble"] = "three"
    write(pack, "home_championship", hc)
    assert "assemble" in errors(pack)


def test_malformed_competitions(pack):
    c = copy.deepcopy(shipped("competitions"))
    c[0].update({"kind": "league", "sides": 1, "groups": 0, "from": 1966, "until": 1950, "sources": [],
                 "confidence": "high"})
    c.append(copy.deepcopy(c[1]))
    write(pack, "competitions", c)
    out = errors(pack)
    for expected in ("must be one of round-robin", "two sides or more", "one group or more", "`until` is before",
                     "no source", "listed twice"):
        assert expected in out, expected


def test_malformed_selection(pack):
    s = copy.deepcopy(shipped("selection"))
    s[0]["mode"] = "dictator"
    s[1]["until"] = s[1]["from"]
    s[2]["from"] = "1950-01-01"                                  # overlaps the committee-manager row of England
    s.append(copy.deepcopy(s[3]))
    write(pack, "selection", s)
    out = errors(pack)
    for expected in ("must be one of committee", "is not after `from`", "overlaps", "listed twice"):
        assert expected in out, expected


def test_malformed_sides(pack):
    s = copy.deepcopy(shipped("sides"))
    s[0].update({"tier": 5, "strength": 1.5})
    s.append(dict(copy.deepcopy(s[0]), id="side-england-2"))
    write(pack, "sides", s)
    out = errors(pack)
    for expected in ("must be 1 to 4", "must be from 0 to 1", "has two sides"):
        assert expected in out, expected
