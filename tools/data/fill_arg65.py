"""ARG65-02 (START_1965, D73 Q6): top up every Argentine 1965 club (Primera A, B, C, D) to 16 men with banded generated men.

    python tools/data/fill_arg65.py [--to 16] [--dry-run]

Reads `proposed/club_strength_1965.json` (the club's world percentile bands each generated man, gen_fill.rating_for) and the
1965 editions of `seasons/1965/season.json`. A club's sourced men come first: its row of `seasons/1965/squads.json` plus its
sourced men of `seasons/1966/squads.json` (Boca 1966 etc.; the calendar-year seasons are consecutive). Generated men are
`generated: true`, `confidence: placeholder`, with a position (`placeholder` source, the 2-3-5 rule of fill_squad) and a
banded rating (`generated START65-02 ...`). Names come from `name_pools/argentina_1960s.json`. Deterministic; existing
men are never touched or replaced; a second run adds nothing. Writes seasons/1965/squads.json and people.json (staging).
"""
from __future__ import annotations

import argparse
import json
import random
import sys
import unicodedata
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import fill_squad  # noqa: E402
import gen_fill  # noqa: E402
import staging as st  # noqa: E402

SEASON = "1965"
TO = 16
SEED = 1965
POOL = HERE / "name_pools" / "argentina_1960s.json"
STRENGTH = fill_squad.STAGING / "proposed" / "club_strength_1965.json"
SOURCE = "https://www.rsssf.org/tablesa/arg65.html"
NOTE_1966 = "Sourced men of the club's 1966 squad row kept in the 1965 squad (ARG65-02; calendar-year seasons are consecutive)."


def _read(p: Path):
    return json.loads(p.read_text(encoding="utf-8"))


def slug(s: str) -> str:
    s = unicodedata.normalize("NFKD", s).encode("ascii", "ignore").decode()
    return "".join(c for c in s.lower().replace(" ", "-") if c.isalnum() or c == "-")


def argentine_clubs(season_doc: dict) -> list:
    out = []
    for e in season_doc.get("editions") or []:
        if str(e.get("id", "")).startswith("argentine-"):
            out += [c for c in e.get("participants") or [] if c not in out]
    return out


def fill(staging: Path = fill_squad.STAGING, strength: Path = STRENGTH, to: int = TO, seed: int = SEED, write: bool = True) -> dict:
    """Returns {club: (sourced men kept, generated added)}."""
    sdoc = _read(staging / "seasons" / SEASON / "season.json")
    clubs = argentine_clubs(sdoc)
    pct = gen_fill.load_strength(strength)
    pool = _read(POOL)
    firsts, lasts = pool["firstNames"], pool["lastNames"]
    people = _read(staging / "people.json")
    taken = {p["id"] for p in people}
    core_people = fill_squad.CORE / "people.json"
    if core_people.exists():
        taken |= {p["id"] for p in _read(core_people)}
    sq_path = staging / "seasons" / SEASON / "squads.json"
    squads = _read(sq_path)
    rows = {r["club"]: r for r in squads}
    p66 = staging / "seasons" / "1966" / "squads.json"
    rows66 = {r["club"]: r for r in _read(p66)} if p66.exists() else {}
    out = {}
    for club in clubs:
        row = rows.get(club)
        if row is None:
            row = {"club": club, "players": [], "notes": f"ARG65-02: Calendar-year season {SEASON}; no sourced 1965 squad staged."}
            squads.append(row)
            rows[club] = row
        r66 = rows66.get(club)
        if r66:
            added66 = [m for m in r66.get("players", []) if m not in row["players"]]
            if added66:
                row["players"] += added66
                row["notes"] = (row.get("notes", "") + " " + NOTE_1966).strip()
        kept = len(row["players"])
        need = max(0, to - kept)
        if not need:
            out[club] = (kept, 0)
            continue
        p = pct.get(club)
        if p is None:
            raise SystemExit(f"{club} has no percentile in {strength.name}")
        positions = row.setdefault("positions", {})
        ratings = row.setdefault("ratings", {})
        count = {s: 0 for s in fill_squad.ORDER}
        for m in row["players"]:
            if m in positions:
                count[positions[m]["position"]] += 1
        for m in row["players"]:
            if m not in positions:
                count[fill_squad.shortest_slot(count)] += 1  # the game gives him this slot at load; counted, not written
        rng = random.Random(f"fill_arg65|{club}|{seed}")
        year = int(SEASON)
        for _ in range(need):
            while True:
                first, last = rng.choice(firsts), rng.choice(lasts)
                age = rng.randint(gen_fill.MIN_AGE, gen_fill.MAX_AGE)
                pid = f"{slug(first)}-{slug(last)}-{year - age}"
                if pid not in taken:
                    break
            taken.add(pid)
            rec = {"id": pid, "firstName": first, "lastName": last, "born": str(year - age), "country": "argentina",
                   "confidence": "placeholder", "generated": True, "sources": [SOURCE],
                   "notes": f"Generated filler for {club} {SEASON} (ARG65-02, tools/data/fill_arg65.py, D73 Q6): not a real man; "
                            f"name from the Rioplatense 1960s pool, birth date estimated, rating banded by the club's "
                            f"strength percentile {p * 100:.1f} (START65-02)."}
            rec["born"] = gen_fill.birth_for(rec, SEASON) or rec["born"]
            people.append(rec)
            row["players"].append(pid)
            slot = fill_squad.shortest_slot(count)
            count[slot] += 1
            positions[pid] = {"position": slot, "source": gen_fill.POSITION_SOURCE}
            ratings[pid] = gen_fill.rating_for(pid, SEASON, p)
        out[club] = (kept, need)
    if write:
        st.write(staging / "people.json", people)
        st.write(sq_path, squads)
    return out


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--to", type=int, default=TO)
    ap.add_argument("--dry-run", action="store_true")
    a = ap.parse_args(argv)
    res = fill(to=a.to, write=not a.dry_run)
    print(f"{len(res)} clubs, {sum(n for _k, n in res.values())} men generated, "
          f"{sum(1 for _k, n in res.values() if n)} clubs topped up")
    return 0


if __name__ == "__main__":
    sys.exit(main())
