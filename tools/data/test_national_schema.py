"""NAT-02 (NATIONAL_SIDES 2): dated tournament blocks, editions, windows, national posts and the selection rule
fields in validate.py. A sample only (no real data). Run: python -m pytest tools/data/test_national_schema.py"""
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
SRC = {"confidence": "placeholder", "sources": []}
BODY = "football-association"

COMPETITION = {
    "id": "sample-cup", "name": "Sample Cup", "kind": "tournament", "from": 1950, "sides": 16, "groups": 4,
    "body": "ifab", "nameHistory": [{"from": "1950", "until": "1970", "name": "Old Sample Cup", "sources": []}],
    "format": [{"from": "1950", "until": "1970", "sides": 16, "groups": 4, "sources": []},
               {"from": "1970", "sides": 24, "groups": 6, "sources": []}],
    "entry": [{"from": "1950", "slots": [{"body": BODY, "count": 8}], "hostQualifies": True, "seeded": True,
               "sources": []}], **SRC}
EDITIONS = [
    {"id": "sample-cup-1954", "tournament": "sample-cup", "hosts": ["england"], "opens": "1954-06-01",
     "closes": "1954-07-01", "finals": [{"group": "A", "teams": ["england", "scotland"]}], **SRC},
    {"id": "sample-cup-1958", "tournament": "sample-cup", "hosts": ["scotland"], "opens": "1958-06-01",
     "closes": "1958-07-01", "seeded": True, "seed": 7, "qualifying": [{"body": BODY, "count": 8}], **SRC}]
WINDOWS = [{"id": "win-fa-friendly", "body": BODY, "from": "1950-01-01", "kind": "friendly", "months": [5, 11],
            "assembleDays": 3, "releaseDays": 1, "maxMatches": 2, **SRC}]
POSTS = [{"id": "posts-fa-1960", "body": BODY, "from": "1960-01-01",
          "posts": [{"id": "manager", "count": 1, "appointedBy": "council", "contractMonths": 24},
                    {"id": "physio", "count": 1, "appointedBy": "committee"}],
          "budget": {"currency": "gbp", "perYear": 5000, "covers": ["physio"]}, "dualRole": "part-time",
          "friendlyRule": "manager-proposes", **SRC}]
SELECTION = {"id": "sel-sample", "country": "el-salvador", "from": "1990-01-01", "mode": "manager",
             "clubMustRelease": True, "leagueStops": False, "picksAbroad": True, "leagueStopKinds": ["finals"],
             "perClub": 3, "squads": [{"kind": "finals", "size": 22}], "quota": [3, 7, 6, 6],
             "eligibility": ["birth", "parentage"], "playerMayRefuse": True, "matchFee": 50,
             "matchFeeCurrency": "gbp", "amateurOnly": False, **SRC}


def write(root, name, data):
    (root / "core" / "internationals" / f"{name}.json").write_text(json.dumps(data, ensure_ascii=False),
                                                                    encoding="utf-8")


@pytest.fixture
def pack(tmp_path):
    dst = tmp_path / "gamedata"
    packcopy.copy_core(ROOT, dst)
    shutil.copytree(ROOT.parent / "mods" / "language", tmp_path / "mods" / "language")
    manifest = dst / "core" / "pack.json"
    m = json.loads(manifest.read_text(encoding="utf-8"))
    m["files"] += [f for f in ["internationals/editions.json", "internationals/posts.json"] if f not in m["files"]]
    manifest.write_text(json.dumps(m), encoding="utf-8")
    write(dst, "editions", EDITIONS)
    write(dst, "windows", WINDOWS)
    write(dst, "posts", POSTS)
    comps = json.loads((dst / "core" / "internationals" / "competitions.json").read_text(encoding="utf-8"))
    write(dst, "competitions", comps + [COMPETITION])
    return dst


def errors(root):
    return "\n".join(validate.validate(root).errors)


def batch(root, name, base, cases):
    """one validate for every bad case: each case is a changed copy of `base` (its own id) appended to the file"""
    path = root / "core" / "internationals" / f"{name}.json"
    rows = json.loads(path.read_text(encoding="utf-8"))
    for i, (change, _) in enumerate(cases):
        row = copy.deepcopy(base)
        row["id"] = f"{base['id']}-bad{i}"
        change(row)
        rows.append(row)
    path.write_text(json.dumps(rows, ensure_ascii=False), encoding="utf-8")
    found = errors(root)
    for _, expect in cases:
        assert expect in found, expect


def mutate(root, name, fn, base=None):
    path = root / "core" / "internationals" / f"{name}.json"
    rows = json.loads(path.read_text(encoding="utf-8"))
    fn(rows)
    path.write_text(json.dumps(rows, ensure_ascii=False), encoding="utf-8")
    return errors(root)


def test_shipped_core_validates_unchanged():
    assert validate.validate(ROOT).errors == []


def test_sample_validates(pack):
    assert errors(pack) == ""


def test_selection_fields_validate(pack):
    assert mutate(pack, "selection", lambda rows: rows.append(copy.deepcopy(SELECTION))) == ""


def test_tournament_blocks_rejected(pack):
    batch(pack, "competitions", COMPETITION, [
        (lambda c: c["format"][1].update({"from": "1960"}), "overlaps the block before"),
        (lambda c: c["format"][1].update({"from": "1940"}), "oldest first"),
        (lambda c: c["format"][0].update({"until": "1950"}), "is not after `from`"),
        (lambda c: c["format"][0].update({"groups": 0}), "format[0].groups"),
        (lambda c: c["entry"][0]["slots"].append({"body": BODY, "count": 2}), "two slot rows"),
        (lambda c: c["entry"][0]["slots"][0].update({"body": "no-such-body"}), "slot body `no-such-body`"),
        (lambda c: c.update({"body": "no-such-body"}), "`no-such-body` is not in authorities.json"),
        (lambda c: c["nameHistory"].append({"from": "1940", "name": "x", "sources": []}), "nameHistory[1].from"),
    ])


def test_editions_rejected(pack):
    batch(pack, "editions", EDITIONS[0], [
        (lambda e: e.update({"closes": "1954-05-01"}), "`closes` 1954-05-01 is before `opens`"),
        (lambda e: e.update({"tournament": "no-such-cup"}), "`no-such-cup` is not in competitions.json"),
        (lambda e: e.pop("finals"), "give the draw"),
        (lambda e: e.update({"seed": 1}), "a seed needs `seeded`"),
        (lambda e: e["finals"][0]["teams"].append("england"), "`england` is drawn 2 times"),
        (lambda e: e["finals"][0]["teams"].append("no-such-country"), "no-such-country"),
        (lambda e: e.update({"opens": "soon"}), "a date"),
        (lambda e: e.update({"id": "sample-cup-1954"}), "listed twice"),
    ])
    batch(pack, "editions", EDITIONS[1], [
        (lambda e: e.pop("seeded"), "give the draw"),
        (lambda e: e["qualifying"][0].update({"count": 0}), "qualifying[0].count"),
    ])


def test_windows_rejected(pack):
    batch(pack, "windows", WINDOWS[0], [
        (lambda w: w.update({"kind": "picnic"}), "picnic"),
        (lambda w: w.update({"months": [13]}), "month 13 is not 1 to 12"),
        (lambda w: w.update({"dates": ["1950-05-01"]}), "give `months` or `dates`"),
        (lambda w: w.update({"months": [], "dates": ["1950-13-45"]}), "a date"),
        (lambda w: w.update({"assembleDays": -1}), "assembleDays: not negative"),
        (lambda w: w.update({"maxMatches": 0}), "maxMatches: one or more"),
        (lambda w: w.update({"body": "no-such-body"}), "`no-such-body` is not in authorities.json"),
        (lambda w: w.update({"until": "1950-01-01"}), "is not after `from`"),
        (lambda w: w.pop("releaseDays"), "releaseDays"),
        (lambda w: w.update({"from": "1960-01-01"}), "overlaps"),
    ])


def test_posts_rejected(pack):
    batch(pack, "posts", POSTS[0], [
        (lambda p: p["budget"].update({"covers": ["scout"]}), "`scout` is not a post of this row"),
        (lambda p: p.update({"dualRole": "sometimes"}), "sometimes"),
        (lambda p: p.update({"friendlyRule": "anyone"}), "anyone"),
        (lambda p: p["posts"].append({"id": "manager", "count": 1, "appointedBy": "council"}), "listed 2 times"),
        (lambda p: p["posts"][0].update({"appointedBy": "mob"}), "mob"),
        (lambda p: p["posts"][0].update({"id": "janitor"}), "janitor"),
        (lambda p: p["posts"][0].update({"count": 0}), "posts[0].count"),
        (lambda p: p["budget"].update({"perYear": -1}), "perYear: not negative"),
        (lambda p: p["budget"].update({"currency": "no-such-currency"}), "no-such-currency"),
        (lambda p: p.update({"body": "no-such-body"}), "`no-such-body` is not in authorities.json"),
        (lambda p: p.update({"from": "1965-01-01"}), "overlaps"),
    ])


def test_selection_fields_rejected(pack):
    batch(pack, "selection", SELECTION, [
        (lambda s: s.update({"perClub": 0}), "perClub: one or more"),
        (lambda s: s.update({"quota": [3, 7]}), "four numbers"),
        (lambda s: s.update({"leagueStopKinds": ["picnic"]}), "picnic"),
        (lambda s: s["squads"].append({"kind": "finals", "size": 20}), "listed 2 times"),
        (lambda s: s["squads"][0].update({"size": 5}), "eleven men or more"),
        (lambda s: s.update({"eligibility": ["height"]}), "height"),
        (lambda s: s.update({"matchFee": -1}), "matchFee: not negative"),
        (lambda s: s.pop("matchFeeCurrency"), "`matchFee` needs `matchFeeCurrency`"),
        (lambda s: s.update({"playerMayRefuse": "yes"}), "true/false"),
    ])


def test_shipped_posts_rows_cover_1965_and_do_not_overlap():
    """NAT-16: the shipped placeholder posts rows: every body has a trainer, physio and doctor in 1965, none twice."""
    rows = json.loads((ROOT / "core" / "internationals" / "posts.json").read_text(encoding="utf-8"))
    assert rows and all(r["confidence"] == "placeholder" and r["notes"] for r in rows)
    by_body = {}
    for r in rows:
        by_body.setdefault(r["body"], []).append(r)
    for body, rs in by_body.items():
        now = [r for r in rs if r["from"] <= "1965-01-01" and ("until" not in r or r["until"] > "1965-01-01")]
        assert len(now) == 1, body
        roles = {p["id"] for p in now[0]["posts"]}
        assert {"trainer", "physio", "doctor"} <= roles, body
