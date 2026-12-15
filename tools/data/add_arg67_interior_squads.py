"""ARG67-INT-B (D85): the real men of the ARG67-INT research join the interior clubs' 1967 squads.

    python tools/data/add_arg67_interior_squads.py [--dry-run]

Staging only (then rebuild the pack: build_start_pack.py --season 1967 --country argentina). Reads
`docs/data/staging/arg67_interior_squads_ARG67-INT.csv`, the year-1967 rows (the 1968 rows are pointers, not 1967 men):
  * a `sourced` row names a man RB3-ARG67SQR already staged (`staged_ref`): no new record, only a note that two reads agree;
  * a `low` row (one RSSSF line-up read) is a NEW record `<initial>-<surname>-<club>-1967`, born on the 1865 placeholder
    (the builder generates a date, D30), no link to any other man (identity rule). Same-man check first: a printed man whose
    surname and first initial already stand in the club's staged 1967 squad is not added twice (counted, listed);
  * `staged_ref` of a low row names the same surname's 1968 record: kept as `possibleSameAs` words only, never a link;
  * a club whose carried squad is all generated filler (Instituto) gets the real men instead of them; a club with an AFA squad
    (San Martin Mendoza) keeps it and gains the others; a club with no staged row (Independiente Rivadavia, Estudiantes
    San Luis) gets one, and the builder tops it up with generated men.
Every man holds the CSV confidence word in his note and his position line (a printed slot's line, source = the RSSSF page).
Idempotent: a second run changes nothing.
"""
from __future__ import annotations

import argparse
import csv
import json
import re
import sys
import unicodedata
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import fill_arg65  # noqa: E402
import fill_squad  # noqa: E402
import gen_fill  # noqa: E402
import staging as st  # noqa: E402

SEASON = "1967"
TAG = "ARG67-INT-B"
CSV = fill_squad.STAGING / "arg67_interior_squads_ARG67-INT.csv"
MARK = "ARG67-INT:"  # the note every man of this lane starts with
LINES = {"goalkeeper": "goalkeeper", "defender": "defender", "midfielder": "midfielder", "forward": "forward"}


def plain(s: str) -> str:
    s = unicodedata.normalize("NFKD", s or "").encode("ascii", "ignore").decode().lower()
    return re.sub(r"[^a-z]", "", s)


def slug(s: str) -> str:
    return re.sub(r"[^a-z0-9]+", "-", unicodedata.normalize("NFKD", s).encode("ascii", "ignore").decode().lower()).strip("-")


def man_id(row: dict) -> str:
    return "-".join(x for x in (slug(row["initials"]), slug(row["surname"]), row["club_id"], SEASON) if x)


def same_man(row: dict, rec: dict) -> bool:
    """Same surname and same first initial (a record with a full first name compares its first letter; a bare surname
    matches only a record that also has no initial printed, never a different man)."""
    if plain(rec["lastName"]) != plain(row["surname"]):
        return False
    a, b = plain(row["initials"])[:1], plain(rec["firstName"])[:1]
    return a == b if a and b else not a and not b


def add(staging: Path = fill_squad.STAGING, csv_path: Path = CSV, write: bool = True) -> dict:
    """Returns {club: {"added": n, "same": [names], "sourced": n, "replaced": n}}."""
    rows = [r for r in csv.DictReader(csv_path.open(encoding="utf-8")) if r["year"] == SEASON]
    people = json.loads((staging / "people.json").read_text(encoding="utf-8"))
    by_id = {p["id"]: p for p in people}
    taken = set(by_id) | {p["id"] for p in json.loads((fill_squad.CORE / "people.json").read_text(encoding="utf-8"))}
    taken |= fill_arg65.pack_people_ids()
    sq_path = staging / "seasons" / SEASON / "squads.json"
    squads = json.loads(sq_path.read_text(encoding="utf-8"))
    by_club = {r["club"]: r for r in squads}
    pct = gen_fill.load_strength(fill_arg65.STRENGTH)
    low = min(pct.values())
    out = {}
    for club in dict.fromkeys(r["club_id"] for r in rows):
        mine = [r for r in rows if r["club_id"] == club]
        res = out.setdefault(club, {"added": 0, "same": [], "sourced": 0, "replaced": 0})
        row = by_club.get(club)
        if row is None:
            row = {"club": club, "players": [], "notes": ""}
            squads.append(row)
            by_club[club] = row
        fillers = [m for m in row["players"] if (by_id.get(m) or {}).get("generated")]
        if fillers and len(fillers) == len(row["players"]):  # all generated: the real men replace them
            res["replaced"] = len(fillers)
            row["players"] = []
            for key in ("positions", "ratings"):
                row[key] = {}
        positions, ratings = row.setdefault("positions", {}), row.setdefault("ratings", {})
        for r in mine:
            if r["confidence"] == "sourced":  # RB3-ARG67SQR already holds this man (two reads agree)
                rec = by_id[r["staged_ref"]]
                if r["staged_ref"] not in row["players"]:
                    raise SystemExit(f"{r['staged_ref']}: a sourced row's man is not in the club's staged squad")
                if MARK not in rec["notes"]:
                    rec["notes"] += (f" {MARK} also printed in the RSSSF 1967 line-ups ({r['source']}), confidence sourced: "
                                     f"two independent reads agree.")
                res["sourced"] += 1
                continue
            have = [by_id[m] for m in row["players"] if m in by_id]
            if not r["initials"]:  # a bare surname is the one initialled man of that surname (BIG67-01's rule), when there is one
                firsts = {plain(h["firstName"])[:1] for h in have if plain(h["lastName"]) == plain(r["surname"]) and h["firstName"]}
                firsts |= {plain(o["initials"])[:1] for o in mine if o["initials"] and plain(o["surname"]) == plain(r["surname"])}
                if len(firsts) == 1:
                    res["same"].append(f"{r['name_as_printed']} = the {sorted(firsts)[0].upper()}. {r['surname']} of the club")
                    continue
            hit = next((h for h in have if same_man(r, h) and h["id"] != man_id(r)), None)
            if hit is not None:  # same-man check: the club's squad already holds him
                res["same"].append(f"{r['name_as_printed']} = {hit['id']}")
                continue
            pid = man_id(r)
            if pid in by_id:
                rec = by_id[pid]  # a second run: keep the record, make sure the squad names him
            else:
                if pid in taken:
                    raise SystemExit(f"{pid}: the id is already a different man's (staging, core or a pack)")
                rec = {"id": pid, "firstName": r["initials"] or "", "lastName": r["surname"], "born": "1865-01-01",
                       "country": "argentina", "confidence": "placeholder",
                       "sources": [s.strip() for s in r["source"].split(";") if s.strip()],
                       "notes": (f"{MARK} printed \"{r['name_as_printed']}\" in a 1967 RSSSF line-up of {club}, confidence {r['confidence']} "
                                 f"(one read; {r['evidence'].split(' | ')[0]}). Initial only, no first name printed; NEW record "
                                 f"(identity rule: no link to any other man). Birth unprinted: 1865 is the staging placeholder.")}
                if r["staged_ref"]:
                    rec["possibleSameAs"] = [r["staged_ref"]]
                people.append(rec)
                by_id[pid] = rec
            if pid not in row["players"]:
                row["players"].append(pid)
                res["added"] += 1
            if r["position"] in LINES and pid not in positions:
                positions[pid] = {"position": LINES[r["position"]], "source": rec["sources"][0]}
            if pid not in ratings:
                ratings[pid] = gen_fill.rating_for(pid, SEASON, pct.get(club, low))
        part = len(row["players"])
        row["notes"] = (str(row.get("notes") or "").split(f" {TAG}:")[0].strip() +
                        f" {TAG}: {part} men printed in the 1967 line-ups (AFA print and/or RSSSF Torneo Amistad and Mendoza "
                        f"playoff line-ups, ARG67-INT); any other slot is a generated man (D65), marked generated in the game.").strip()
    if write:
        st.write(staging / "people.json", people)
        st.write(sq_path, squads)
    return out


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--dry-run", action="store_true")
    a = ap.parse_args(argv)
    out = add(write=not a.dry_run)
    for club, v in out.items():
        print(f"{club}: +{v['added']} men, {v['sourced']} sourced already staged, {v['replaced']} filler replaced, "
              f"{len(v['same'])} same-man skipped {v['same']}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
