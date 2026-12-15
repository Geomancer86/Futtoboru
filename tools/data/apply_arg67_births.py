"""ARG67-BIRTHS-APPLY (D85): the researched births of the 1967 Argentina men go into staging people.

    python tools/data/apply_arg67_births.py [--dry-run]

Reads `arg67_births_RB3-ARG67-BIRTHS.csv` (RB3-ARG67-BIRTHS, two passes merged) and, for every `sourced` or `low` row, sets
the man's `born` in staging people.json (the 1967 record, or the coach record the row names), adds the row's source URLs and a
note that carries the research word. A `none` row is left alone (his generated placeholder birth stays, D30).
The person `confidence` field has three values (validate.py CONFIDENCE), so the research word maps: `sourced` (two different
reads agree) -> `verified`; `low` (one read) -> `unverified` (never verified on one read). The word itself is in the note
("birth sourced" / "birth low"). The next pack build keeps a non-placeholder birth and confidence as they stand.
A man a D108 link (core/people/same_man_links.json) joins to a 1965 record is read from the 1965 record by the game; the
check prints each one whose 1965 birth differs from the CSV. Deterministic; a second run changes nothing.
"""
from __future__ import annotations

import argparse
import csv
import json
import re
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import staging as st  # noqa: E402

STAGING = st.DEFAULT_STAGING
CSV = "arg67_births_RB3-ARG67-BIRTHS.csv"
MARK = "RB3-ARG67-BIRTHS:"
CONFIDENCE = {"sourced": "verified", "low": "unverified"}
ROOT = HERE.parents[1] / "futtoboru-core" / "src" / "main" / "resources" / "gamedata"
DATE = re.compile(r"\d{4}-\d{2}-\d{2}$")


def rows(staging: Path = STAGING) -> list:
    with (staging / CSV).open(encoding="utf-8", newline="") as f:
        return [r for r in csv.DictReader(f) if r["confidence"] in CONFIDENCE]


def apply(people: list, rs: list) -> int:
    """Set the births in `people` (in place); the number of records changed."""
    by = {p["id"]: p for p in people}
    changed = 0
    for r in rs:
        p = by[r["person_id"]]
        assert DATE.match(r["birth"]), r
        before = json.dumps(p, sort_keys=True)
        urls = [u.strip() for u in r["sources"].split("|") if u.strip()]
        p["born"] = r["birth"]
        p["confidence"] = CONFIDENCE[r["confidence"]]
        p["sources"] = list(p.get("sources") or []) + [u for u in urls if u not in (p.get("sources") or [])]
        note = str(p.get("notes") or "")
        if MARK not in note:
            reads = "two different sources agree" if r["confidence"] == "sourced" else "one read"
            note = (note + f" {MARK} birth {r['birth']}, {r['confidence']} ({reads}); replaces the generated placeholder birth.").strip()
        p["notes"] = note
        changed += json.dumps(p, sort_keys=True) != before
    return changed


def linked_disagreements(rs: list, root: Path = ROOT) -> list:
    """(1967 id, 1965 id, CSV birth, 1965 birth) for a row whose D108 link names a 1965 record of another birth."""
    links = json.loads((root / "core" / "people" / "same_man_links.json").read_text(encoding="utf-8"))["links"]
    kept = {}
    for lk in links:
        for pid in lk["people"][1:]:
            kept[pid] = lk["people"][0]
    born = {}
    for f in (root / "season-1965" / "people.json", root / "core" / "people.json"):
        if f.is_file():
            for p in json.loads(f.read_text(encoding="utf-8")):
                born.setdefault(p["id"], p.get("born"))
    return [(r["person_id"], kept[r["person_id"]], r["birth"], born.get(kept[r["person_id"]]))
            for r in rs if r["person_id"] in kept and born.get(kept[r["person_id"]]) not in (None, r["birth"])]


def main(argv=None) -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--dry-run", action="store_true")
    ap.add_argument("--staging", type=Path, default=STAGING)
    a = ap.parse_args(argv)
    path = a.staging / "people.json"
    people = st.read(path)
    rs = rows(a.staging)
    n = apply(people, rs)
    per = {k: sum(r["confidence"] == k for r in rs) for k in CONFIDENCE}
    print(f"{len(rs)} rows {per}; {n} people changed" + (" (dry run)" if a.dry_run else ""))
    for d in linked_disagreements(rs):
        print("D108 link, 1965 birth differs:", *d)
    if n and not a.dry_run:
        st.write(path, people)  # keep the file order: a sorted rewrite would churn every record
    return 0


if __name__ == "__main__":
    sys.exit(main())
