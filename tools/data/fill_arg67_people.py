"""ARG67-08 (D85): the director tecnico, the comision president, the ground and the money of every club of the 1967 start pack.

    python tools/data/fill_arg67_people.py [--dry-run]

Staging only; reads the 1967 editions of `seasons/1967/season.json` and writes `proposed/club_setup_ARG67-08.json`, the
squad rows' `ground` in `seasons/1967/squads.json`, and the new men (people.json) and grounds (grounds.json):
  * ground and money: the club's row in the season-1965 pack (its ground, balance, wage bill, socios and members' money,
    m$n placeholders carried over, D30); a club that pack lacks (new since 1965) is banded like the 1965 fill
    (`fill_arg65_people.BANDS`) with a generated ground;
  * a generated director tecnico and a generated president, born for 1967 (no source names either for 1967: placeholder,
    D30), drawn from the game's Argentine pool by birth decade (RG-1b).
Deterministic; a second run changes nothing (a club whose setup row still names people of the data is kept).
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
import gen_fill  # noqa: E402
import name_pool as names  # noqa: E402
import staging as st  # noqa: E402

SEASON = "1967"
YEAR = 1967
SETUP = "club_setup_ARG67-08.json"
SOURCE = "https://www.rsssf.org/tablesa/arg67.html"
TAG = "ARG67-08 generated placeholder (D30): money and ground carried from the season-1965 pack, tools/data/fill_arg67_people.py"
PACK65 = fill_squad.CORE.parent / "season-1965" / "seasons" / "1965" / "squads.json"
MONEY = ("currency", "balance", "wageBill", "subscriptions", "foreignGuarantee", "socios")


def build(staging: Path = fill_squad.STAGING, write: bool = True, pack65: Path = PACK65) -> dict:
    sdoc = json.loads((staging / "seasons" / SEASON / "season.json").read_text(encoding="utf-8"))
    clubs = fill_arg65.argentine_clubs(sdoc, regional=True)  # ARG67-11: + the regional leagues' clubs
    strength = {r["club"]: r for r in json.loads((staging / "proposed" / "club_strength_1965.json").read_text(encoding="utf-8"))["clubs"]}
    pool = names.load("argentina")
    people = json.loads((staging / "people.json").read_text(encoding="utf-8"))
    taken = {p["id"] for p in people}
    core_people = fill_squad.CORE / "people.json"
    if core_people.exists():
        taken |= {p["id"] for p in json.loads(core_people.read_text(encoding="utf-8"))}
    taken |= fill_arg65.pack_people_ids()
    by_id = {p["id"]: p for p in people}
    grounds = json.loads((staging / "grounds.json").read_text(encoding="utf-8"))
    ground_ids = {g["id"] for g in grounds}
    cnames = {c["id"]: c.get("name", c["id"]) for c in json.loads((staging / "clubs.json").read_text(encoding="utf-8"))}
    sq_path = staging / "seasons" / SEASON / "squads.json"
    squads = json.loads(sq_path.read_text(encoding="utf-8"))
    rows = {r["club"]: r for r in squads}
    held = {r["club"]: r for r in json.loads(pack65.read_text(encoding="utf-8"))} if pack65.exists() else {}
    setup_path = staging / "proposed" / SETUP
    old = {r["club"]: r for r in json.loads(setup_path.read_text(encoding="utf-8"))} if setup_path.exists() else {}
    out = []
    for club in clubs:
        if club in old and old[club].get("manager") in by_id and old[club].get("president") in by_id:
            out.append(old[club])
            continue
        pct = (strength.get(club) or {}).get("percentile_world")
        if pct is None:
            pct = min(r["percentile_world"] for r in strength.values())
        band, _lo, balance, wages, socios, cap, lights = p65.band_of(pct)
        rng = random.Random(f"fill_arg67_people|{club}|{YEAR}")
        dt = p65._gen_man(rng, taken, pool, f"Generated director tecnico of {club} {SEASON} (ARG67-08, D30): not a real man; no source "
                          f"names the 1967 coach.", rng.randint(38, 58), YEAR, SOURCE)
        pr = p65._gen_man(rng, taken, pool, f"Generated president of the comision directiva of {club} {SEASON} (ARG67-08, D30): not a "
                          f"real man; no source names the 1967 president.", rng.randint(42, 66), YEAR, SOURCE)
        people += [dt, pr]
        by_id[dt["id"]], by_id[pr["id"]] = dt, pr
        row65 = held.get(club) or {}
        gid = row65.get("ground") or (rows[club].get("ground") if club in rows else None)
        if not gid:
            gid = f"{club}-ground"
            if gid in ground_ids:
                gid = f"{club}-ground-{YEAR}"
            c_ = int(round(cap * rng.uniform(0.85, 1.15) / 500.0)) * 500
            lit = ({"floodlights": {"date": "1960-01-01", "confidence": "placeholder"}} if rng.random() < lights else {})
            grounds.append({"id": gid, "name": f"{cnames[club]} ground", "capacity": c_, "sources": [SOURCE], **lit,
                            "notes": f"Generated ground for {club} {SEASON} (ARG67-08, D30): capacity {c_} by strength band {band}; "
                                     f"no source names the 1967 ground. Replace when research finds it."})
            ground_ids.add(gid)
        if club in rows:
            rows[club]["ground"] = gid
        j = rng.uniform(0.9, 1.1)
        rec = {"club": club, "band": band, "percentileWorld": pct, "currency": p65.CURRENCY,
               "manager": dt["id"], "managerSource": {"kind": "generated", "confidence": "placeholder", "sources": [SOURCE]},
               "president": pr["id"], "presidentSource": {"kind": "generated", "confidence": "placeholder", "sources": [SOURCE]},
               "ground": gid, "confidence": "placeholder", "generated": True, "sources": [SOURCE], "notes": TAG}
        money = {k: row65[k] for k in MONEY if row65.get(k) is not None}
        if not money.get("balance"):
            money.update({"balance": int(round(balance * j, -3)), "wageBill": int(round(wages * j, -3)),
                          "socios": int(round(socios * j, -2))})
        money["currency"] = p65.CURRENCY
        rec.update(money)
        out.append(rec)
    if write:
        st.write_people(staging / "people.json", people)
        st.write(staging / "grounds.json", grounds)
        st.write(sq_path, squads)
        st.write(setup_path, out)
    return {r["club"]: r for r in out}


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--dry-run", action="store_true")
    a = ap.parse_args(argv)
    res = build(write=not a.dry_run)
    print(f"{len(res)} clubs set up")
    return 0


if __name__ == "__main__":
    sys.exit(main())
