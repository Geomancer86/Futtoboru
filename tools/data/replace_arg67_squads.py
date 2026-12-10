"""ARG67-08c (D85): the sourced 1967 Primera line-ups replace the carried-forward squads of the 1967 start pack.

    python tools/data/replace_arg67_squads.py [--hold RB3-ARG67SQR-HOLD] [--dry-run]

Staging only. `incoming/<hold>/` holds, per club, every man printed in the club's 1967 AFA line-ups (RB3-ARG67SQR, identity rule:
every printed man is a NEW record named `<name>-<club>-1967`, born on the 1865 placeholder, no link to any other record). The club
already had a staged 1967 squad (ARG67-08's carried men), so a plain fold would union two squads and seat one man twice. Here the
held men are added to `people.json` (never an existing id) and each held club's row of `seasons/1967/squads.json` gets
exactly them: the carried men leave the row, their `positions` and `ratings` with them (their records stay in `people.json`; a
filler no squad names is simply not built). Each new man carries a placeholder rating banded by the club's strength percentile
(like the generated men, D30); a man the line-ups print as a bench goalkeeper (A.S.) gets the goalkeeper slot, sourced by the PDF.
No name matching: nothing is joined to any man of staging, core or another pack. Idempotent: a second run changes nothing.
A club the hold does not name keeps its carried squad (its row says so).
"""
from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import fill_arg65  # noqa: E402
import fill_squad  # noqa: E402
import gen_fill  # noqa: E402
import staging as st  # noqa: E402

SEASON = "1967"
TAG = "ARG67-08c"
HOLD = "RB3-ARG67SQR-HOLD"
MARK = "RB3-ARG67SQR:"  # the note every held man starts with (also what fill_arg65 keeps: a printed man, not a name-match leftover)
CARRIED = "no sourced 1967 line-up squad: the carried-forward men of ARG67-08 stay (placeholder, D30)"


def replace(staging: Path = fill_squad.STAGING, hold: str = HOLD, write: bool = True) -> dict:
    """Returns {club: (men added, carried men removed)} for the held clubs."""
    base = staging / "incoming" / hold
    held_people = json.loads((base / "people.json").read_text(encoding="utf-8"))
    held_rows = json.loads((base / "seasons" / SEASON / "squads.json").read_text(encoding="utf-8"))
    people = json.loads((staging / "people.json").read_text(encoding="utf-8"))
    by_id = {p["id"]: p for p in people}
    taken = set(by_id) | {p["id"] for p in json.loads((fill_squad.CORE / "people.json").read_text(encoding="utf-8"))}
    taken |= fill_arg65.pack_people_ids()
    used = {m for h in held_rows for m in h["players"]}
    held_people = [p for p in held_people if p["id"] in used]  # a man of the held 1968 row is not a 1967 man
    for p in held_people:
        old = by_id.get(p["id"])
        if old is None:
            if p["id"] in taken:
                raise SystemExit(f"{p['id']}: the id is already a different man's (staging, core or a pack): the identity rule forbids a join")
            people.append(p)
            by_id[p["id"]] = p
        elif old != p:
            raise SystemExit(f"{p['id']}: staging holds a different record under this id")
    held_by = {p["id"]: p for p in held_people}
    sq_path = staging / "seasons" / SEASON / "squads.json"
    squads = json.loads(sq_path.read_text(encoding="utf-8"))
    rows = {r["club"]: r for r in squads}
    pct = gen_fill.load_strength(fill_arg65.STRENGTH)
    low = min(pct.values())
    out = {}
    for h in held_rows:
        club = h["club"]
        row = rows.get(club)
        if row is None:
            row = {"club": club, "players": [], "notes": ""}
            squads.append(row)
            rows[club] = row
        keep = [m for m in row["players"] if m in held_by]
        gone = [m for m in row["players"] if m not in held_by]
        p = pct.get(club, low)
        row["players"] = list(h["players"])
        positions = {m: v for m, v in (row.get("positions") or {}).items() if m in held_by}
        ratings = {m: v for m, v in (row.get("ratings") or {}).items() if m in held_by}
        for m in h["players"]:
            rec = held_by[m]
            if m not in ratings:
                ratings[m] = gen_fill.rating_for(m, SEASON, p)
            if m not in positions and "bench GK" in str(rec.get("notes") or ""):
                positions[m] = {"position": "goalkeeper", "source": rec["sources"][0]}
        row["positions"], row["ratings"] = positions, ratings
        row["notes"] = (f"{h['notes']} {TAG}: these printed men replace the {len(gone)} carried-forward ones (RB3-ARG67SQR-HOLD, identity rule: "
                        f"every man a new record, no join to any other); ratings are placeholders banded by the club's strength (D30).")
        out[club] = (len(h["players"]) - len(keep), len(gone))
    for r in squads:  # the clubs the hold does not name say so
        printed = any(str((by_id.get(m) or {}).get("notes") or "").startswith(MARK) for m in r["players"])
        if r["club"] not in out and not printed and CARRIED not in str(r.get("notes") or ""):
            r["notes"] = (str(r.get("notes") or "") + f" {TAG}: {CARRIED}.").strip()
    if write:
        st.write(staging / "people.json", people)  # appended in the file's own order (the sorted writer would rewrite the whole file)
        st.write(sq_path, squads)
    return out


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--hold", default=HOLD)
    ap.add_argument("--dry-run", action="store_true")
    a = ap.parse_args(argv)
    out = replace(hold=a.hold, write=not a.dry_run)
    print(f"{TAG}: {len(out)} club-seasons replaced, {sum(v[0] for v in out.values())} men added, {sum(v[1] for v in out.values())} carried men removed")
    return 0


if __name__ == "__main__":
    sys.exit(main())
