"""SAME-MAN-B (D108): promote the staged same-man links into the shipped core file.

    python tools/data/promote_same_man.py [--staging DIR] [--root DIR] [--check]

Reads docs/data/staging/same_man_links.json (built by build_same_man_links.py, SAME-MAN-R) plus every lane file
same_man_links_<LANE>.json beside it (same format; a row with an id already there replaces it, keeping the row id), keeps only the links that
pass the staging schema check (a printed tie, or two reads of different sources; never an inferred link) and writes
them, unchanged and sorted by id, to gamedata/core/people/same_man_links.json; the core pack.json lists the file.
GameData and validate.py read it: people[1:] alias onto people[0] when their packs are loaded. --check exits 1 when
the shipped file differs from what the staging file would write.
"""
from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
REPO = HERE.parent.parent
STAGING = REPO / "docs" / "data" / "staging"
ROOT = REPO / "futtoboru-core" / "src" / "main" / "resources" / "gamedata"
FILE = "people/same_man_links.json"
# NATARG-10: a lane whose kept men stand in a season pack ships in that pack: core alone would not hold them
PACK_OF_LANE = {"NATARG10": "season-1967"}

sys.path.insert(0, str(HERE))
from validate_staging import check_same_man_links  # noqa: E402


def link_errors(link: dict) -> list[str]:
    """The staging rules for one link (an empty list: it may ship)."""
    i = link.get("id", "?")
    people = link.get("people") or []
    errs = []
    if len(people) < 2 or len(set(people)) != len(people):
        errs.append(f"{i}: needs two or more distinct people")
    ev = link.get("evidence") or []
    if not ev or any(not e.get("source") or not e.get("prints") or not isinstance(e.get("printsTie"), bool) for e in ev):
        errs.append(f"{i}: each evidence read needs source, prints, printsTie")
    elif link.get("basis") == "printed-tie":
        if not any(e["printsTie"] for e in ev):
            errs.append(f"{i}: printed-tie needs a read that prints the tie")
    elif link.get("basis") == "two-reads":
        if len({e["source"] for e in ev}) < 2:
            errs.append(f"{i}: two-reads needs two different sources")
    else:
        errs.append(f"{i}: basis must be printed-tie or two-reads")
    if not link.get("confidence") or not link.get("note"):
        errs.append(f"{i}: confidence and note required")
    return errs


def build(staging: Path = STAGING, pack: str = "core") -> tuple[dict, list[str]]:
    """The shipped document and the errors of the links left out."""
    data = json.loads((Path(staging) / "same_man_links.json").read_text(encoding="utf-8"))
    errs = list(check_same_man_links(Path(staging)))
    links = {l.get("id"): l for l in data.get("links", [])} if pack == "core" else {}
    # lane files same_man_links_<LANE>.json (same format): a row replaces the base row of its id (extends it), else adds one
    for extra in sorted(Path(staging).glob("same_man_links_*.json")):
        if PACK_OF_LANE.get(extra.stem[len("same_man_links_"):], "core") != pack:
            continue
        for link in json.loads(extra.read_text(encoding="utf-8")).get("links", []):
            links[link.get("id")] = link
    seen, keep = set(), []
    for link in links.values():
        bad = link_errors(link)
        if bad or link.get("id") in seen:
            errs.extend(bad)
            continue
        seen.add(link["id"])
        keep.append(link)
    keep.sort(key=lambda l: l["id"])
    return {"version": data.get("version", 1), "rule": "D108", "links": keep}, errs


def text(doc: dict) -> str:
    return json.dumps(doc, ensure_ascii=False, indent=2) + "\n"


def list_in_manifest(root: Path, pack: str = "core") -> bool:
    """Adds the file to the pack's pack.json `files` (core: after aliases.json); True when it changed."""
    p = Path(root) / pack / "pack.json"
    raw = p.read_text(encoding="utf-8")
    m = json.loads(raw)
    if FILE in m["files"]:
        return False
    files = m["files"]
    if pack == "core":
        files.insert(files.index("aliases.json") + 1 if "aliases.json" in files else 0, FILE)
    else:  # a built pack: the builder's order (test_built_files_match_builder): sorted, ids.json last
        files[:] = sorted([x for x in files if x != "ids.json"] + [FILE]) + (["ids.json"] if "ids.json" in files else [])
    p.write_text(json.dumps(m, ensure_ascii=False, indent=2) + "\n", encoding="utf-8", newline="\n")
    return True


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--staging", type=Path, default=STAGING)
    ap.add_argument("--root", type=Path, default=ROOT)
    ap.add_argument("--check", action="store_true")
    a = ap.parse_args(argv)
    code = 0
    for pack in ["core", *sorted(set(PACK_OF_LANE.values()))]:
        doc, errs = build(a.staging, pack)
        for e in errs:
            print("left out:", e)
        if pack != "core" and not doc["links"]:
            continue
        out = Path(a.root) / pack / FILE
        if a.check:
            same = out.is_file() and out.read_text(encoding="utf-8") == text(doc)
            print(f"{pack} same-man links up to date" if same
                  else f"{out} differs from staging: run promote_same_man.py")
            code = code if same else 1
            continue
        out.parent.mkdir(parents=True, exist_ok=True)
        out.write_text(text(doc), encoding="utf-8", newline="\n")
        listed = list_in_manifest(a.root, pack)
        print(f"wrote {len(doc['links'])} links to {out}" + (f" (listed in {pack}/pack.json)" if listed else ""))
    return code


if __name__ == "__main__":
    sys.exit(main())
