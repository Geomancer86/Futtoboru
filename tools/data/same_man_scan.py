"""SAME-MAN-R scan: list same-name person ids in Argentine squads 1965-72 (candidates for the links file)."""
import collections
import glob
import json
import re
import sys
import unicodedata
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent.parent
STG = ROOT / "docs" / "data" / "staging"
GD = ROOT / "futtoboru-core" / "src" / "main" / "resources" / "gamedata"


def fold(s):
    t = unicodedata.normalize("NFKD", str(s or "")).encode("ascii", "ignore").decode().lower().replace("-", " ")
    return re.sub(r"\s+", " ", re.sub(r"[^a-z ]", "", t)).strip()


def load():
    people = {}
    files = [STG / "people.json"] + [Path(f) for f in glob.glob(str(STG / "incoming" / "*" / "people.json"))]
    files += [GD / pk / "people.json" for pk in ("season-1965", "season-1965-66", "season-1967")]
    for f in files:
        for x in json.load(open(f, encoding="utf8")):
            people.setdefault(x["id"], x)
    squads = collections.defaultdict(list)
    for s in range(1965, 1973):
        f = STG / "seasons" / str(s) / "squads.json"
        if not f.exists():
            continue
        for e in json.load(open(f, encoding="utf8")):
            for pid in e["players"]:
                squads[pid].append((str(s), e["club"]))
    return people, squads


def main():
    people, squads = load()
    by = collections.defaultdict(list)
    for pid in squads:
        p = people.get(pid)
        if p:
            by[fold(p["firstName"] + " " + p["lastName"])].append(pid)
    n = 0
    for k, v in sorted(by.items()):
        if len(v) > 1:
            n += 1
            print(k)
            for pid in v:
                p = people[pid]
                print("   ", pid, p.get("born"), p.get("confidence"), "GEN" if p.get("generated") else "", squads[pid])
    print(n, "same-name groups;", len(squads), "ids")


if __name__ == "__main__":
    sys.exit(main())


def pairs():
    people, squads = load()
    by = collections.defaultdict(list)
    for pid in squads:
        p = people.get(pid)
        if p:
            by[fold(p["firstName"] + " " + p["lastName"])].append(pid)
    for k, v in by.items():
        for i in range(len(v)):
            for j in range(i + 1, len(v)):
                yield k, v[i], v[j], people, squads
