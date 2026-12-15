"""Validate the staging pack docs/data/staging/ (D42) against a temp copy of core. Thin wrapper (D44, T-02): the
logic is `staging.py validate`. Keeps `python tools/data/validate_staging.py [--staging DIR] [--root DIR]
[--incoming ID] [--promote-dry-run] [--quiet]`: without --quiet it still prints every warning line (--quiet = the
grouped summary); --by-batch passes through. Exit 1 when there is any error.
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import staging  # noqa: E402
from staging import (DEFAULT_STAGING, LIST_FILES, PLACE_CONFIDENCE, PLACE_FIELDS, PLACE_KINDS, SLUG,  # noqa: E402,F401
                     TEXT_FILE, build, check_places, merge_list, merge_text, read, rec_key, run, run_incoming, write)


def check_same_man_links(staging: Path = DEFAULT_STAGING) -> list:
    """Schema check of same_man_links.json (D108): returns error strings."""
    import json
    f = Path(staging) / "same_man_links.json"
    if not f.exists():
        return []
    errs, seen = [], set()
    for l in json.loads(f.read_text(encoding="utf-8")).get("links", []):
        i = l.get("id", "?")
        if i in seen:
            errs.append(f"same_man_links: duplicate id {i}")
        seen.add(i)
        if len(l.get("people") or []) < 2 or len(set(l["people"])) != len(l["people"]):
            errs.append(f"same_man_links {i}: needs two or more distinct people")
        if l.get("basis") not in ("printed-tie", "two-reads"):
            errs.append(f"same_man_links {i}: basis must be printed-tie or two-reads")
        if not l.get("confidence") or not l.get("note"):
            errs.append(f"same_man_links {i}: confidence and note required")
        ev = l.get("evidence") or []
        if not ev or any(not e.get("source") or not e.get("prints") or not isinstance(e.get("printsTie"), bool) for e in ev):
            errs.append(f"same_man_links {i}: each evidence read needs source, prints, printsTie")
        elif l.get("basis") == "printed-tie" and not any(e["printsTie"] for e in ev):
            errs.append(f"same_man_links {i}: printed-tie needs a read that prints the tie")
        elif l.get("basis") == "two-reads" and len({e["source"] for e in ev}) < 2:
            errs.append(f"same_man_links {i}: two-reads needs two different sources")
    return errs


def main() -> int:
    argv = sys.argv[1:]
    if "--quiet" in argv:
        argv = [a for a in argv if a != "--quiet"]
    elif "--by-batch" not in argv:
        argv.append("--all-warnings")
    rc = staging.main(["validate"] + argv)
    errs = check_same_man_links()
    for e in errs:
        print("ERROR " + e)
    return 1 if (rc or errs) else 0


if __name__ == "__main__":
    sys.exit(main())
