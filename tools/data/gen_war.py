"""GEN-WAR (ROADMAP D65): generated squads for the member clubs of the wartime regional seasons 1915-19 and 1938-39
whose squad entry is missing (or has fewer than 11 men) in the staged `seasons/<season>/squads.json`.

    python tools/data/gen_war.py [--season 1915-16 ...] [--dry-run]

Rule (the one promote_season/_generate uses, tools/data/gen_fill.py): topped up to MEN_TARGET (11) men; each man
`confidence: placeholder`, `generated: true`, exact birth drawn by gen_fill.birth_for, position by the game's 2-3-5 rule
(fill_squad.shortest_slot, source `placeholder`), rating tier 2-3 with source `generated D65 ...`. Deterministic: the seed is
`gen_war|<club>|<season>`; the same staging gives the same men. A real man (or a real squad entry) is never touched or
replaced; a squad that already has 11 men is skipped, so re-running adds nothing. Clubs of a country with no name pool
(Scotland, Ireland, Wales) use the England pool, labelled in the man's notes.
"""
from __future__ import annotations

import argparse
import random
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import fill_squad  # noqa: E402
import gen_fill  # noqa: E402
import pack_gate  # noqa: E402
import pack_ready  # noqa: E402
import staging as stg  # noqa: E402

SEASONS = ["1915-16", "1916-17", "1917-18", "1918-19", "1938-39"]
SOURCE = "https://en.wikipedia.org/wiki/Football_League_(1888-89)"


def fill_season(season: str, staging: Path, core_root: Path, taken: set, people: list, clubs: dict) -> dict:
    """Adds the missing squad entries/men for one season to `people` (in place); returns the squads list and counts."""
    sq_path = staging / "seasons" / season / "squads.json"
    squads = stg.read(sq_path) if sq_path.exists() else []
    by_club = {s["club"]: s for s in squads}
    members = pack_ready.season_report(season, staging, core_root)["members"]
    stats = {"clubs_new": 0, "clubs_topped": 0, "men": 0}
    for club in members:
        sq = by_club.get(club)
        have = list(sq.get("players", [])) if sq else []
        n = gen_fill.topup_count(len(have))
        if n == 0:
            continue
        crec = clubs.get(club) or {}
        country = crec.get("country", "england")
        try:
            firsts, lasts = fill_squad.name_pool(country, int(season[:4]))
            pool_note = ""
        except SystemExit:
            firsts, lasts = fill_squad.name_pool("england", int(season[:4]))
            pool_note = f" Name drawn from the England pool (no {country} pool)."
        rng = random.Random(f"gen_war|{club}|{season}")
        if sq is None:
            sq = {"club": club, "players": []}
            squads.append(sq)
            stats["clubs_new"] += 1
        else:
            stats["clubs_topped"] += 1
        positions = sq.setdefault("positions", {})
        ratings = sq.setdefault("ratings", {})
        count = {s: 0 for s in fill_squad.ORDER}
        for spec in positions.values():
            if spec.get("position") in count:
                count[spec["position"]] += 1
        src = next((u for u in crec.get("sources", []) if str(u).startswith("http")), SOURCE)
        for _ in range(n):
            while True:
                first, last = rng.choice(firsts), rng.choice(lasts)
                rec = {"firstName": first, "lastName": last, "born": "1865"}
                born = gen_fill.birth_for({**rec, "id": f"{first}-{last}"}, season)
                pid = f"{fill_squad.slug(first)}-{fill_squad.slug(last)}-{born[:4]}"
                if pid not in taken:
                    break
            taken.add(pid)
            rec.update({"id": pid, "born": born, "country": country, "confidence": "placeholder", "generated": True,
                        "sources": [src],
                        "notes": f"Generated filler for {club} {season} (D65, tools/data/gen_war.py): not a real man; "
                                 f"{gen_fill.BIRTH_NOTE}{pool_note}"})
            people.append({"id": pid, **{k: v for k, v in rec.items() if k != "id"}})
            slot = fill_squad.shortest_slot(count)
            count[slot] += 1
            sq["players"].append(pid)
            positions[pid] = {"position": slot, "source": gen_fill.POSITION_SOURCE}
            ratings[pid] = gen_fill.rating_for(pid, season)
            stats["men"] += 1
        sq["notes"] = ((sq.get("notes", "") + " ") if sq.get("notes") else "") + \
            f"GEN-WAR: topped up to {gen_fill.MEN_TARGET} with generated men (D65, tools/data/gen_war.py)."
    return {"squads": squads, "stats": stats, "path": sq_path}


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--season", action="append", help="default: 1915-16..1918-19 and 1938-39")
    ap.add_argument("--dry-run", action="store_true")
    ap.add_argument("--staging", type=Path, default=pack_gate.STAGING)
    ap.add_argument("--root", type=Path, default=pack_gate.CORE_ROOT)
    a = ap.parse_args(argv)
    staging = a.staging
    people = stg.read(staging / "people.json")
    taken = {p["id"] for p in people} | {p["id"] for p in pack_ready.loaded(a.root, "people.json") if isinstance(p, dict)}
    clubs = {c["id"]: c for c in pack_ready.loaded(a.root, "clubs.json") + stg.read(staging / "clubs.json") if isinstance(c, dict)}
    total = 0
    for season in a.season or SEASONS:
        r = fill_season(season, staging, a.root, taken, people, clubs)
        print(season, r["stats"])
        total += r["stats"]["men"]
        if not a.dry_run and r["stats"]["men"]:
            stg.write(r["path"], r["squads"])
    if not a.dry_run and total:
        stg.write_people(staging / "people.json", people)
    print("generated men:", total, "(dry run)" if a.dry_run else "")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
