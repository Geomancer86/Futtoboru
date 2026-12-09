"""ARG-PLAY-6 (D65, D71): top up every squad of one season pack to N men with generated fillers, in place.

    python tools/data/fill_pack_squads.py <pack-dir> <season> [--to N] [--seed S] [--dry-run]
    then: python tools/data/assign_ids.py

Reuses gen_fill (birth, rating, `generated: true`) and fill_squad (name pool, 2-3-5 slot rule). Deterministic: the same
pack, season and seed give the same men; existing men (sourced or generated) are never touched and count toward N.
Rule (the `source` of each new man): "Generated filler ... (D65, ARG-PLAY-6)". Staging keeps the real men only; the pack
carries the fillers (promote_season tops up to the same pack.json `squadTarget`, gen_fill.squad_target).
"""
from __future__ import annotations

import argparse
import json
import random
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import fill_squad  # noqa: E402
import gen_fill  # noqa: E402

DEFAULT_SEED = 1893


def _read(p: Path):
    return json.loads(p.read_text(encoding="utf-8"))


def _write(p: Path, data):
    p.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


def fill_pack(pack: Path, season: str, to: int, seed: int = DEFAULT_SEED, write: bool = True) -> dict:
    """Top up; returns {club: (real_or_existing, added)}."""
    people = _read(pack / "people.json")
    clubs = {c["id"]: c for c in _read(pack / "clubs.json")}
    sq_path = pack / "seasons" / season / "squads.json"
    squads = _read(sq_path)
    by_id = {p["id"]: p for p in people}
    taken = set(by_id)
    year = int(season[:4])
    out = {}
    for sq in squads:
        have = list(sq.get("players") or [])
        need = max(0, to - len(have))
        crec = clubs.get(sq["club"]) or {}
        country = crec.get("country", "england")
        rng = random.Random(f"fill_pack|{sq['club']}|{season}|{seed}")
        firsts, lasts = fill_squad.name_pool(country, year) if need else ([], [])
        positions = sq.setdefault("positions", {})
        count = {s: 0 for s in fill_squad.ORDER}
        for spec in positions.values():
            if spec.get("position") in count:
                count[spec["position"]] += 1
        ratings = sq.setdefault("ratings", {})
        src = next((u for u in crec.get("sources", []) if str(u).startswith("http")), None)
        for _ in range(need):
            while True:
                first, last = rng.choice(firsts), rng.choice(lasts)
                age = rng.randint(gen_fill.MIN_AGE, gen_fill.MAX_AGE)
                pid = f"{fill_squad.slug(first)}-{fill_squad.slug(last)}-{year - age}"
                if pid not in taken:
                    break
            taken.add(pid)
            rec = {"id": pid, "firstName": first, "lastName": last, "born": str(year - age), "country": country,
                   "confidence": "placeholder", "generated": True,
                   "sources": [src or "https://en.wikipedia.org/wiki/Argentine_Association_Football_League"],
                   "notes": f"Generated filler for {sq['club']} {season} (D65, ARG-PLAY-6, tools/data/fill_pack_squads.py): "
                            f"not a real man; name from the game's {country} pool, birth year estimated."}
            rec["born"] = gen_fill.birth_for(rec, season) or rec["born"]
            people.append(rec)
            by_id[pid] = rec
            sq["players"].append(pid)
            slot = fill_squad.shortest_slot(count)
            count[slot] += 1
            positions[pid] = {"position": slot, "source": gen_fill.POSITION_SOURCE}
            ratings[pid] = gen_fill.rating_for(pid, season)
        out[sq["club"]] = (len(have), need)
    if write:
        _write(pack / "people.json", people)
        _write(sq_path, squads)
    return out


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("pack", type=Path)
    ap.add_argument("season")
    ap.add_argument("--to", type=int, default=None, help="men per squad (default: the pack.json squadTarget)")
    ap.add_argument("--seed", type=int, default=DEFAULT_SEED)
    ap.add_argument("--dry-run", action="store_true")
    a = ap.parse_args(argv)
    to = a.to if a.to is not None else gen_fill.squad_target(_read(a.pack / "pack.json"))
    for club, (had, added) in fill_pack(a.pack, a.season, to, a.seed, write=not a.dry_run).items():
        print(f"{club:40} {had:3} + {added} generated = {had + added}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
