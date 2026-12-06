"""MGR-01 (D73, MANAGER_CAREER §2-§5): roles/ladder.json, the role ladder (rungs, powers, posts, labels by country).
Run: python -m pytest tools/data/test_role_ladder.py"""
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
LADDER_FILE = ROOT / "core" / "roles" / "ladder.json"


def shipped():
    return json.loads(LADDER_FILE.read_text(encoding="utf-8"))


@pytest.fixture
def pack(tmp_path):
    dst = tmp_path / "gamedata"
    packcopy.copy_core(ROOT, dst)
    shutil.copytree(ROOT.parent / "mods" / "language", tmp_path / "mods" / "language")
    return dst


def write(root: Path, ladder):
    (root / "core" / "roles" / "ladder.json").write_text(json.dumps(ladder, ensure_ascii=False), encoding="utf-8")


def errors(root):
    return "\n".join(validate.validate(root).errors)


def test_shipped_file_is_listed_and_complete():
    files = json.loads((ROOT / "core" / "pack.json").read_text(encoding="utf-8"))["files"]
    assert "roles/ladder.json" in files
    (ladder,) = shipped()
    assert [r["id"] for r in ladder["rungs"]] == list(validate.LADDER_RUNGS)
    countries = {c["country"]: c for c in ladder["countries"]}
    assert {"england", "scotland", "wales", "ireland", "argentina"} <= set(countries)
    # D30: every date is a placeholder unless it carries a source
    for c in ladder["countries"]:
        for s in c["rungs"] + c.get("posts", []):
            assert s["sources"] or s["confidence"] == "placeholder", (c["country"], s["of"])
    england = {s["of"]: s for s in countries["england"]["rungs"]}
    assert england["secretary-manager"]["sources"], "Lockett at Stoke 1884 is sourced"
    assert "secretary-manager" not in {s["of"] for s in countries["argentina"]["rungs"]}


def test_shipped_core_validates(pack):
    assert errors(pack) == ""


def test_malformed_ladder_is_rejected(pack):
    ladder = copy.deepcopy(shipped())
    lad = ladder[0]
    lad["rungs"][0]["powers"] = [p for p in lad["rungs"][0]["powers"] if p["power"] != "fee"]
    lad["rungs"][1]["powers"].append({"power": "select", "holder": "committee"})
    lad["rungs"][2]["rank"] = 1
    lad["posts"][1]["coveredBy"] = lad["posts"][1]["id"]
    eng = next(c for c in lad["countries"] if c["country"] == "england")
    eng["rungs"][2]["from"] = "1870"                        # manager before secretary-manager
    eng["posts"][0]["of"] = "masseur"
    eng["posts"][1]["confidence"] = "high"                  # no source
    eng["labels"] = [x for x in eng["labels"] if x["of"] != "manager"]
    eng["labels"].append({"of": "kitman", "label": "Kit man"})
    eng["promoted"] = True
    arg = next(c for c in lad["countries"] if c["country"] == "argentina")
    arg["rungs"] = [s for s in arg["rungs"] if s["of"] != "secretary"]
    arg["country"] = "atlantis"
    write(pack, ladder)
    out = errors(pack)
    for expected in ("rung `secretary` has no holder for power `fee`", "power `select` listed 2 times",
                     "rank 1 listed twice", "covers itself", "`manager` (1870) comes before `secretary-manager`",
                     "`masseur` is not one of", "only an `estimate` or `placeholder` may have no source",
                     "rung `manager` has no undated label", "`kitman` is not a rung or a post",
                     "unknown field `promoted`", "needs the `secretary` rung", "atlantis"):
        assert expected in out, expected


def test_club_rungs_are_checked(pack):
    """MGR-02: a club's own rung dates exist in the country, are not before its date, come in order, once per club."""
    ladder = copy.deepcopy(shipped())
    eng = next(c for c in ladder[0]["countries"] if c["country"] == "england")
    assert {c["club"] for c in eng["clubs"]} >= {"stoke", "wolverhampton-wanderers"}
    eng["clubs"].append({"club": "stoke", "select": "captain", "rungs": [
        {"of": "secretary-manager", "from": "1880", "confidence": "placeholder", "sources": []},
        {"of": "manager", "from": "1870", "confidence": "high", "sources": []},
        {"of": "chairman", "from": "1890", "confidence": "placeholder", "sources": []}]})
    eng["clubs"].append({"club": "no-such-club", "rungs": []})
    write(pack, ladder)
    out = errors(pack)
    for expected in ("club `stoke` listed twice", "`captain` is not `committee` or `top-post`",
                     "1880 is before the country's `secretary-manager` (1884)", "`chairman` is not one of",
                     "`manager` (1870) comes before `secretary-manager` (1880)",
                     "only an `estimate` or `placeholder` may have no source", "no-such-club"):
        assert expected in out, expected
