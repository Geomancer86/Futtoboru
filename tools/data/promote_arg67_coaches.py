"""ARG67-COACH (D85): the sourced 1967 trainer of each Argentine club replaces its generated director tecnico.

    python tools/data/promote_arg67_coaches.py [--dry-run]

Staging only (then rebuild the pack with build_start_pack.py --season 1967 --country argentina). Reads
`proposed/club_coaches_1965_72_RB3-ARG-COACH.json` (one row per spell the AFA chronicle prints as DT; `from`/`to` are the
first and last printed round, not appointment dates). Each spell already names its coach record (`person`, a NEW
`<name>-<club>-coach` record in people.json): no name matching, no join to any other person or pack record, no Wikidata.
A spell with no person in people.json, no source, or confidence `placeholder` stays in staging.
Choice per club: the spell printed on the opening day (3 March 1967), else the first one printed later in 1967 (an
interior Nacional club opens in September), else none: the club keeps its generated man, whose `managerSource` says
`generated`. Rows of the 1967 club setup files get `manager` + a `sourced` `managerSource`. Idempotent.
"""
from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import fill_squad  # noqa: E402
import staging as st  # noqa: E402

TAG = "ARG67-COACH"
SPELLS = "club_coaches_1965_72_RB3-ARG-COACH.json"
SETUPS = ["club_setup_ARG67-08.json", "club_setup_ER66-06c.json", "club_setup_ARG67-19.json", "club_setup_ARG67-17.json"]
START, YEAR_END = "1967-03-03", "1967-12-31"  # the Metropolitano's printed opening day (season-1967 pack.json)
GOOD = {"sourced", "differs", "unverified"}  # not `placeholder`: the pack gate's confidence words (validate.CONFIDENCE)


def choose(spells: list[dict], people: set[str]) -> dict | None:
    ok = [s for s in spells if s.get("person") in people and s.get("source") and s.get("confidence") in GOOD]
    cover = [s for s in ok if s["from"] <= START <= s["to"]]
    if cover:
        return min(cover, key=lambda s: (s["from"], -int(s.get("matches") or 0)))
    later = [s for s in ok if START < s["from"] <= YEAR_END]
    return min(later, key=lambda s: (s["from"], -int(s.get("matches") or 0))) if later else None


def promote(staging: Path = fill_squad.STAGING, write: bool = True) -> dict:
    """Returns {club: spell} of the clubs given a sourced trainer."""
    rows = json.loads((staging / "proposed" / SPELLS).read_text(encoding="utf-8"))
    people = {p["id"] for p in json.loads((staging / "people.json").read_text(encoding="utf-8"))}
    by_club: dict[str, list[dict]] = {}
    for r in rows:
        by_club.setdefault(r["club"], []).append(r)
    picked = {c: s for c, ss in by_club.items() if (s := choose(ss, people))}
    for fname in SETUPS:
        path = staging / "proposed" / fname
        if not path.exists():
            continue
        setup = json.loads(path.read_text(encoding="utf-8"))
        changed = False
        for row in setup:
            s = picked.get(row["club"])
            if not s:
                continue
            src = {"kind": "sourced", "from": s["from"], "to": s["to"], "matches": s.get("matches"), "sources": s["source"],
                   "confidence": s["confidence"], "quote": s.get("quote"), "dateBasis": s.get("dateBasis"), "note": TAG}
            if row.get("manager") != s["person"] or row.get("managerSource") != src:
                row["manager"], row["managerSource"] = s["person"], src
                changed = True
        if changed and write:
            st.write(path, setup)
    return picked


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--dry-run", action="store_true")
    a = ap.parse_args(argv)
    picked = promote(write=not a.dry_run)
    print(f"{TAG}: {len(picked)} clubs given a sourced 1967 trainer")
    return 0


if __name__ == "__main__":
    sys.exit(main())
