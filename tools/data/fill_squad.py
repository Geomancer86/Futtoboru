"""PREP-FILL (Q-1 A, D30): era-true filler men for a club that enters the 1888 start world with a thin squad.

    python tools/data/fill_squad.py <club> <season> --to N --seed S [--known person=slot[:source] ...] [--exclude person ...] [--dry-run]

Writes a staged incoming batch `docs/data/staging/incoming/FILL-<club>-<season>/` (people.json + the club's
seasons/<season>/squads.json with `players`, `positions`, `ratings`), folded afterwards with
`python tools/data/staging.py fold FILL-<club>-<season>` (docs/data/staging/README.md). Deterministic: the same
club, season, seed and staging give the same men.

The men are `confidence: placeholder` with `generated: true` and a note, so PH-01 lists them and research can
replace them one by one. Season packs promote sourced men only (Q-6 A): use this for a club entering the 1888 world.
Names come from the game's own pool (RG-1b: `gamedata/core/names/<country>.json` for the man's birth decade, England's
when the country has none, sourced men's full names re-drawn, tools/data/name_pool.py); birth years give ages 18-32 on
1 September of the season's first year; positions complete a 2-3-5 with cover by the rule the game uses for a squad
position it lacks (`PositionAssigner.fillMissing`: the line, then the slot, the squad is shortest of); ability is a
`ratings` tier 2 or 3, the band the game gives an unrated man of a League squad (`RatingProfile.applyPlaceholder`).
Ids never collide with a person of staging, core or the batch itself.
"""
import argparse
import json
import random
import sys
import unicodedata
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import name_pool as names  # noqa: E402
REPO = HERE.parents[1]
STAGING = REPO / "docs" / "data" / "staging"
CORE = REPO / "futtoboru-core" / "src" / "main" / "resources" / "gamedata" / "core"

# the 2-3-5 (PositionAssigner): line -> (target, slots in Position order), slot targets inside the line
LINES = [("GOAL", 1, [("goalkeeper", 1)]),
         ("BACK", 2, [("full-back", 2)]),
         ("HALF", 3, [("half-back", 3)]),
         ("FORWARD", 5, [("right-wing", 1), ("inside-right", 1), ("centre-forward", 1), ("inside-left", 1),
                         ("left-wing", 1)])]
SLOT_LINE = {slot: ln for ln, _, slots in LINES for slot, _ in slots}
SLOT_TARGET = {slot: t for _, _, slots in LINES for slot, t in slots}
LINE_TARGET = {ln: t for ln, t, _ in LINES}
ORDER = [slot for _, _, slots in LINES for slot, _ in slots]
SOURCE_PLACEHOLDER = "placeholder"
MIN_AGE, MAX_AGE = 18, 32
TIERS = (2, 3)


def load(path: Path):
    return json.loads(path.read_text(encoding="utf-8")) if path.exists() else None


def slug(s: str) -> str:
    """Lower-case ascii id part; accents fold (FIX-BUILD-STABLE: `García` -> `garcia`; the Argentine pool's accented
    names gave ids validate refuses)."""
    s = unicodedata.normalize("NFKD", s).encode("ascii", "ignore").decode("ascii")
    return "".join(c for c in s.lower().replace(" ", "-") if c.isalnum() or c == "-")


def shortest_slot(count: dict) -> str:
    """PositionAssigner.fillMissing: the line fewest of what the 2-3-5 asks (count/target), then its shortest slot;
    ties to the earlier line / slot."""
    line = None
    for ln, _, _ in LINES:
        n = sum(count[s] for s in ORDER if SLOT_LINE[s] == ln)
        if line is None or n * LINE_TARGET[line] < line_n(count, line) * LINE_TARGET[ln]:
            line = ln
    best = None
    for s in ORDER:
        if SLOT_LINE[s] == line and (best is None or count[s] * SLOT_TARGET[best] < count[best] * SLOT_TARGET[s]):
            best = s
    return best


def line_n(count: dict, ln: str) -> int:
    return sum(count[s] for s in ORDER if SLOT_LINE[s] == ln)


def name_pool(country: str, season_year: int = 1888):
    """RG-1b: (firsts, lasts) of the country's core/names pool (England's when it has none) for a man of a typical
    age in `season_year`, each name repeated by its weight (rng.choice = the weighted draw), for the older fillers.
    The 1891-93 Argentine pool is itself mostly British names (its packs' men), so no alias is needed (ARG-PLAY-6)."""
    return names.flat_lists(country, season_year - names.TYPICAL_AGE)


def person_ids(staging: Path, core: Path) -> set:
    ids = set()
    for root in (staging, core):
        for r in load(root / "people.json") or []:
            ids.add(r["id"])
    return ids


def fill(club: str, season: str, to: int, seed: int, staging: Path = STAGING, core: Path = CORE, known=None,
         exclude=(), held_names=()) -> dict:
    """The batch as {'people': [...], 'squad': {...}, 'id': ...}; writes nothing. `held_names`: [(first, last)] of the squad's
    men this call cannot see in staging (the builder's kept and added men); a filler never takes a name the squad holds
    (FIX-GEN-ALIAS: staging's squad row, `held_names` and the batch so far)."""
    known = known or {}
    squads = load(staging / "seasons" / season / "squads.json") or []
    row = next((r for r in squads if r.get("club") == club), None) or {"club": club, "players": []}
    have = list(row.get("players", []))
    counted = [p for p in have if p not in exclude]   # an `exclude`d man stays in the squad but does not count to N
    if len(counted) >= to:
        raise SystemExit(f"{club} {season} already has {len(counted)} men (>= {to}); nothing to fill")
    clubs = (load(staging / "clubs.json") or []) + (load(core / "clubs.json") or [])
    crec = next((c for c in clubs if c["id"] == club), None)
    if crec is None:
        raise SystemExit(f"unknown club `{club}`")
    country = crec.get("namePool") or crec.get("country", "england")   # ARG-PLAY-8b: a British club abroad draws its founders' pool
    pool = names.load(country)
    year = int(season[:4])
    rng = random.Random(f"fill_squad|{club}|{season}|{seed}")

    # positions: known entries (row + --known), the rest of the squad by the game's rule in squad order
    positions = dict(row.get("positions", {}))
    for pid, spec in known.items():
        positions[pid] = {"position": spec[0], "source": spec[1]}
    count = {s: 0 for s in ORDER}
    for pid in have:
        if pid in positions:
            count[positions[pid]["position"]] += 1
    for pid in have:
        if pid not in positions:
            count[shortest_slot(count)] += 1   # the game gives him this slot at load; counted, not written

    taken = person_ids(staging, core)
    new_positions, new_ratings, people, ids = {}, {}, [], []
    src = next((u for u in crec.get("sources", []) if u.startswith("http")), None)
    in_squad = set(have)
    squad_held = list(held_names) + [(r["firstName"], r["lastName"]) for r in (load(staging / "people.json") or [])
                                     if r.get("id") in in_squad and r.get("firstName") and r.get("lastName")]
    for _ in range(to - len(counted)):
        while True:
            age = rng.choice(range(MIN_AGE, MAX_AGE + 1)) if rng.random() < 0.3 else rng.choice(range(20, 29))
            held = squad_held + [(p["firstName"], p["lastName"]) for p in people]
            first, last = names.draw_clear(pool, year - age, rng, held, f"{club}|{season}|{seed}")  # RG-1b: his birth decade's names; FIX-GEN-ALIAS: clear of the squad
            pid = f"{slug(first)}-{slug(last)}-{year - age}"
            if pid not in taken and (first, last) not in {(p["firstName"], p["lastName"]) for p in people}:
                break
        taken.add(pid)
        slot = shortest_slot(count)
        count[slot] += 1
        tier = rng.choice(TIERS)
        people.append({
            "id": pid, "firstName": first, "lastName": last, "born": str(year - age), "country": country,
            "confidence": "placeholder", "generated": True,
            "sources": [src or "https://en.wikipedia.org/wiki/Football_League_(1888-89)"],
            "notes": f"Generated filler for {club} {season} (tools/data/fill_squad.py, D30 / Q-1 A): not a real man; "
                     f"name from the game's {country} pool, birth year estimated. Replace when research finds the real one."})
        new_positions[pid] = {"position": slot, "source": SOURCE_PLACEHOLDER}
        new_ratings[pid] = {"tier": tier, "roles": [], "source": "generated D30/Q-1 A: placeholder band (RAT-02)"}
        ids.append(pid)
    squad = {"club": club, "players": ids, "positions": {**{k: {"position": v[0], "source": v[1]}
                                                          for k, v in known.items() if k in have}, **new_positions},
             "ratings": new_ratings}
    return {"id": f"FILL-{club}-{season}", "people": people, "squad": squad, "season": season,
            "slots": dict(count)}


def write_batch(batch: dict, staging: Path = STAGING) -> Path:
    d = staging / "incoming" / batch["id"]
    for rel, data in [("people.json", batch["people"]), (f"seasons/{batch['season']}/squads.json", [batch["squad"]])]:
        p = d / rel
        p.parent.mkdir(parents=True, exist_ok=True)
        p.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")
    return d


def parse_known(items):
    out = {}
    for it in items or []:
        pid, _, rest = it.partition("=")
        slot, _, src = rest.partition(":")
        if slot not in SLOT_LINE:
            raise SystemExit(f"--known {it}: slot must be one of {ORDER}")
        out[pid] = (slot, src or "wp-player")
    return out


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("club")
    ap.add_argument("season", help="e.g. 1888-89")
    ap.add_argument("--to", type=int, required=True, help="squad size to reach")
    ap.add_argument("--seed", type=int, default=1888)
    ap.add_argument("--known", action="append", metavar="PERSON=SLOT[:SOURCE]",
                    help="a sourced man's position (written into the batch)")
    ap.add_argument("--exclude", action="append", metavar="PERSON",
                    help="a man of the squad who does not count towards N (a doubtful source); he stays in it")
    ap.add_argument("--staging", type=Path, default=STAGING)
    ap.add_argument("--dry-run", action="store_true")
    a = ap.parse_args(argv)
    batch = fill(a.club, a.season, a.to, a.seed, a.staging, CORE, parse_known(a.known), a.exclude or ())
    for p in batch["people"]:
        print(f"{p['id']:34} {batch['squad']['positions'][p['id']]['position']:15} tier {batch['squad']['ratings'][p['id']]['tier']}")
    print("slots after fill:", batch["slots"])
    if a.dry_run:
        return 0
    d = write_batch(batch, a.staging)
    print(f"wrote {d}; next: python tools/data/staging.py fold {batch['id']}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
