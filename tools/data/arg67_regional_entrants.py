"""ARG67-17 (D85): the Torneo Regional's printed entrants 1967-72 join the world, and the groups name them.

    python tools/data/arg67_regional_entrants.py [--dry-run]

Reads `proposed/arg_regional_entrants_1967_72_ARG67-17.json` (per year and printed group, the club record each printed
entrant resolves to; `held` lists the entrants left out and why). Then:
  * a club record that no pack and not staging's `clubs.json` has comes into staging from the folded-in research
    (`incoming/*/clubs.json`, RB3-ARG67F), unchanged;
  * every entrant not yet in a start pack's world gets a row in `proposed/club_setup_ARG67-17.json` (band 4 money in m$n,
    a generated director tecnico and president: placeholder, D30; `build_start_pack.WORLD_FILES` then gives the club a
    generated squad and ground in the 1965 and 1967 packs, in no league);
  * the `INVITATION` edge of each year's `argentine-torneo-regional` row in the season-1965 pack's `qualification.json`
    gains the entrants of its group, so the group is played by every printed club the world holds, not only the few
    that were in it.
Idempotent: a second run changes nothing.
"""
from __future__ import annotations

import argparse
import json
import random
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import fill_arg65  # noqa: E402
import fill_arg65_people as p65  # noqa: E402
import fill_squad  # noqa: E402
import name_pool as names  # noqa: E402
import staging as st  # noqa: E402

STAGING = fill_squad.STAGING
PROPOSED = STAGING / "proposed"
ENTRANTS = "arg_regional_entrants_1967_72_ARG67-17.json"
SETUP = "club_setup_ARG67-17.json"
QUAL = fill_squad.CORE.parent / "season-1965" / "qualification.json"
REGIONAL = "argentine-torneo-regional"
EXISTING_WORLD = ("club_setup_ER66-06c.json", "club_setup_ARG67-19.json")
TAG = ("ARG67-17: a printed entrant of the Torneo Regional 1967-72 (years and groups in "
       f"`{ENTRANTS}`, sourced); in the 1965 and 1967 worlds in no league so the Regional can take it. Money: band-4 "
       "values of fill_arg65_people (m$n, placeholder D30); squad and ground generated.")


def _read(p: Path, default=None):
    return json.loads(p.read_text(encoding="utf-8")) if p.exists() else default


def pack_club_ids() -> set:
    out = set()
    for f in fill_squad.CORE.parent.glob("season-*/clubs.json"):
        out |= {c["id"] for c in _read(f)}
    return out


def league_world_ids() -> set:
    """ARG67-27: clubs in an edition of the 1965 pack. One this tool did not set up (the AFA's Union) already has its squad."""
    out = set()
    for f in (fill_squad.CORE.parent / "season-1965" / "seasons" / "1965").glob("season.json"):
        for ed in _read(f).get("editions", []):
            out |= set(ed.get("participants", []))
    return out


def build(write: bool = True) -> dict:
    doc = _read(PROPOSED / ENTRANTS)
    entrants = doc["entrants"]
    wanted = list(dict.fromkeys(e["club"] for e in entrants))
    # 1. club records
    clubs = _read(STAGING / "clubs.json")
    have = {c["id"] for c in clubs}
    in_pack = pack_club_ids()
    incoming = {}
    for f in sorted(STAGING.glob("incoming/*/clubs.json")):
        for c in _read(f):
            incoming.setdefault(c["id"], c)
    added = []
    for cid in wanted:
        if cid in have or cid in in_pack:
            continue
        if cid not in incoming:
            raise SystemExit(f"no club record for {cid}: not in staging, a pack or incoming/")
        clubs.append(incoming[cid])
        added.append(cid)
    # 2. world rows
    in_world = set()
    for fname in EXISTING_WORLD:
        in_world |= {r["club"] for r in _read(PROPOSED / fname, [])}
    old = {r["club"]: r for r in _read(PROPOSED / SETUP, [])}
    people = _read(STAGING / "people.json")
    taken = {p["id"] for p in people} | fill_arg65.pack_people_ids()
    core_people = fill_squad.CORE / "people.json"
    if core_people.exists():
        taken |= {p["id"] for p in _read(core_people)}
    in_world |= league_world_ids() - set(old)  # a club this tool already set up keeps its row
    by_id = {p["id"] for p in people}
    pool = names.load("argentina")
    band, _lo, balance, wages, socios, _cap, _lights = p65.BANDS[3]
    years = {}
    for e in entrants:
        years.setdefault(e["club"], []).append(e["year"])
    src = {}
    for e in entrants:
        src.setdefault(e["club"], [])
        src[e["club"]] += [s for s in e["sources"] if s not in src[e["club"]]]
    rows = []
    for cid in wanted:
        if cid in in_world:
            continue
        if cid in old and old[cid].get("manager") in by_id and old[cid].get("president") in by_id:
            rows.append(old[cid])
            continue
        rng = random.Random(f"arg67_regional_entrants|{cid}")
        s = src[cid][:2]
        dt = p65._gen_man(rng, taken, pool, f"Generated director tecnico of {cid} (ARG67-17, D30): not a real man; no source names the "
                          "coach.", rng.randint(38, 58), 1967, s[0])
        pr = p65._gen_man(rng, taken, pool, f"Generated president of {cid} (ARG67-17, D30): not a real man; no source names the "
                          "president.", rng.randint(42, 66), 1967, s[0])
        people += [dt, pr]
        by_id |= {dt["id"], pr["id"]}
        j = rng.uniform(0.9, 1.1)
        rows.append({"club": cid, "band": band, "currency": p65.CURRENCY, "balance": int(round(balance * j, -3)),
                     "wageBill": int(round(wages * j, -3)), "socios": int(round(socios * j, -2)),
                     "regional": sorted(set(years[cid])), "confidence": "placeholder", "generated": True, "sources": src[cid],
                     "notes": TAG,
                     "manager": dt["id"], "managerSource": {"kind": "generated", "confidence": "placeholder", "sources": s},
                     "president": pr["id"], "presidentSource": {"kind": "generated", "confidence": "placeholder", "sources": s}})
    # 3. qualification rows
    qual = _read(QUAL)
    changed = 0
    for q in qual:
        if q.get("to") != REGIONAL:
            continue
        year = int(q["from"])
        for edge in q["edges"]:
            if edge.get("source") != "INVITATION":
                continue
            add = [e["club"] for e in entrants if e["year"] == year and e["group"] == edge.get("stage")]
            new = [c for c in add if c not in edge["clubs"]]
            if not new:
                continue
            edge["clubs"] = edge["clubs"] + new
            tag = (f" ARG67-17: {len(new)} of the printed entrants named above as outside the world are now in it and join the "
                   "group (the row note lists any still held out).")
            if tag not in edge["notes"]:
                edge["notes"] += tag
            changed += 1
        if not any(e["year"] == year for e in entrants):
            continue
        held = [h for h in doc["held"] if h["year"] == year]
        line = ("ARG67-17: each group edge now names every printed entrant that has a sourced club record, so a group is played "
                "by all of them and history's winner is not forced (the earlier lines saying a group has one club in the world "
                "are history of the card)")
        line += ("; held out: " + "; ".join(f"{h['name']} (group {h['group']}): {h['why']}" for h in held)) if held else ""
        line += "."
        if "ARG67-17: each group edge" not in q.get("notes", ""):
            q["notes"] = (q.get("notes", "") + " " + line).strip()
    if write:
        st.write(STAGING / "clubs.json", clubs)
        st.write_people(STAGING / "people.json", people)
        st.write(PROPOSED / SETUP, rows)
        st.write(QUAL, qual)
    return {"clubs_added": added, "world_rows": len(rows), "edges_changed": changed}


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--dry-run", action="store_true")
    a = ap.parse_args(argv)
    res = build(write=not a.dry_run)
    print(res)
    return 0


if __name__ == "__main__":
    sys.exit(main())
