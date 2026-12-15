"""START65-03 (START_1965, D73 Q2 B): top up every English and Scottish 1965-66 club to 20 men with banded generated men.

    python tools/data/fill_start65_squads.py [--to 20] [--dry-run]

Same pattern as fill_arg65.py (ARG65-02), for the 129 clubs of the six 1965-66 divisions (England 1-4, Scotland 1-2).
A club's sourced men come first: its 1965-66 row of `seasons/1965-66/squads.json` only (a man sourced for another season
is never added). Generated men are `generated: true`, `confidence: placeholder`, with a v2 position (TAC65-01: 4-2-4 / 4-3-3
era spread, `placeholder` source) and a rating banded by the club's strength percentile (`proposed/club_strength_1965-66.json`,
gen_fill.rating_for). Names: the game's pool of the club's country (core/names, RG-1b) by birth decade. Deterministic;
existing men are never renamed, renumbered or moved; a second run adds nothing. A generated man's rating is re-banded on
every run (rating only), so a regenerated strength file (new sourced tables) reaches the men already made; sourced men
are never touched. Writes staging seasons/1965-66/squads.json and people.json.
"""
from __future__ import annotations

import argparse
import json
import random
import re
import sys
import unicodedata
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import fill_squad  # noqa: E402
import gen_fill  # noqa: E402
import name_pool as names  # noqa: E402
import staging as st  # noqa: E402

SEASON = "1965-66"
YEAR = 1965
TO = 20
SEED = 196566
DIVISIONS = ("football-league-1965-66", "football-league-second-1965-66", "football-league-third-1965-66",
             "football-league-fourth-1965-66", "scottish-league-1965-66", "scottish-league-second-1965-66")
STRENGTH = fill_squad.STAGING / "proposed" / "club_strength_1965-66.json"
SOURCE = "tools/data/fill_start65_squads.py (generated placeholder, D30)"
# the shape of a 20-man 1965 squad (weights per slot, TAC65-01 v2 vocabulary)
TEMPLATE = {"goalkeeper": 2, "full-back": 4, "centre-half": 2, "wing-half": 4, "right-wing": 1, "inside-right": 1,
            "centre-forward": 2, "striker": 2, "inside-left": 1, "left-wing": 1}
V2_SLOTS = tuple(TEMPLATE)
PCT_NOTE = re.compile(r"strength percentile \d+(?:\.\d+)?")


def _read(p: Path):
    return json.loads(p.read_text(encoding="utf-8"))


def slug(s: str) -> str:
    s = unicodedata.normalize("NFKD", s).encode("ascii", "ignore").decode()
    return "".join(c for c in s.lower().replace(" ", "-") if c.isalnum() or c == "-")


def clubs_of(season_doc: dict) -> list:
    out = []
    for e in season_doc.get("editions") or []:
        if e.get("id") in DIVISIONS:
            out += [c for c in e.get("participants") or [] if c not in out]
    return out


def next_slot(given: dict) -> str:
    """Sainte-Lague apportionment of the template: the slot with the biggest weight / (2 given + 1); ties to template order."""
    order = list(TEMPLATE)
    return max(order, key=lambda s: (TEMPLATE[s] / (2 * given[s] + 1), -order.index(s)))


def fill(staging: Path = fill_squad.STAGING, strength: Path = STRENGTH, to: int = TO, seed: int = SEED, write: bool = True) -> dict:
    """Returns {club: (men kept, generated added)}."""
    clubs = clubs_of(_read(staging / "seasons" / SEASON / "season.json"))
    pct = gen_fill.load_strength(strength)
    cinfo = {c["id"]: c for f in (fill_squad.CORE / "clubs.json", staging / "clubs.json") if f.exists() for c in _read(f)}
    people = _read(staging / "people.json")
    taken = {p["id"] for p in people}
    people_by = {p["id"]: p for p in people}
    core_people = fill_squad.CORE / "people.json"
    if core_people.exists():
        taken |= {p["id"] for p in _read(core_people)}
    sq_path = staging / "seasons" / SEASON / "squads.json"
    squads = _read(sq_path)
    rows = {r["club"]: r for r in squads}
    pools = {}
    total_w = sum(TEMPLATE.values())
    out = {}
    for club in clubs:
        row = rows.get(club)
        if row is None:
            row = {"club": club, "players": [], "notes": f"START65-03: season {SEASON}; no sourced 1965-66 squad staged."}
            squads.append(row)
            rows[club] = row
        kept = len(row["players"])
        need = max(0, to - kept)
        if pct.get(club) is not None:
            for m in row["players"]:  # re-band generated men to the current strength (sourced men untouched)
                rec = people_by.get(m)
                if rec is not None and gen_fill.is_generated(rec):
                    row.setdefault("ratings", {})[m] = gen_fill.rating_for(m, SEASON, pct[club])
                    rec["notes"] = PCT_NOTE.sub(f"strength percentile {pct[club] * 100:.1f}", rec.get("notes", ""))
        band_unrated(row, pct.get(club))
        if not need:
            out[club] = (kept, 0)
            continue
        p = pct.get(club)
        if p is None:
            raise SystemExit(f"{club} has no percentile in {strength.name}")
        country = (cinfo.get(club) or {}).get("country", "england")
        if country not in pools:
            pools[country] = names.load(country)
        pool = pools[country]
        positions = row.setdefault("positions", {})
        ratings = row.setdefault("ratings", {})
        given = {s: 0.0 for s in TEMPLATE}
        unpositioned = 0
        for m in row["players"]:
            slot = (positions.get(m) or {}).get("position")
            if slot in given:
                given[slot] += 1
            else:
                unpositioned += 1  # the game gives him a slot at load; counted as an even spread of the template
        for s in given:
            given[s] += unpositioned * TEMPLATE[s] / total_w
        rng = random.Random(f"fill_start65_squads|{club}|{seed}")
        for _ in range(need):
            while True:
                age = rng.randint(gen_fill.MIN_AGE - 2, 33)
                held = [(people_by[m]["firstName"], people_by[m]["lastName"]) for m in row["players"] if m in people_by]
                first, last = names.draw_clear(pool, YEAR - age, rng, held, f"{club}|{SEASON}|{seed}")  # FIX-GEN-ALIAS
                pid = f"{slug(first)}-{slug(last)}-{YEAR - age}"
                if pid not in taken:
                    break
            taken.add(pid)
            rec = {"id": pid, "firstName": first, "lastName": last, "born": str(YEAR - age), "country": country,
                   "confidence": "placeholder", "generated": True, "sources": [SOURCE],
                   "notes": f"Generated filler for {club} {SEASON} (START65-03, tools/data/fill_start65_squads.py, D73 Q2 B): "
                            f"not a real man; name from the game's {country} pool (core/names, RG-1b), birth date estimated, "
                            f"rating banded by the club's strength percentile {p * 100:.1f} (START65-02)."}
            rec["born"] = gen_fill.birth_for(rec, SEASON) or rec["born"]
            people.append(rec)
            people_by[pid] = rec
            row["players"].append(pid)
            slot = next_slot(given)
            given[slot] += 1
            positions[pid] = {"position": slot, "source": gen_fill.POSITION_SOURCE}
            ratings[pid] = gen_fill.rating_for(pid, SEASON, p)
        out[club] = (kept, need)
    if write:
        st.write_people(staging / "people.json", people)
        st.write(sq_path, squads)
    return out


UNRATED_SOURCE = gen_fill.BAND_SOURCE + "; a sourced man with no rating of his own (FIX-SCO65-A)"
GAME_SQUADS = HERE.parents[1] / "futtoboru-core" / "src" / "main" / "resources" / "gamedata" / "season-1965-66" / \
    "seasons" / SEASON / "squads.json"


def band_unrated(row: dict, percentile, season: str = SEASON) -> int:
    """FIX-SCO65-A (SCO65-05): a sourced man with no rating entry (membership only, RP-07/SQ6566) took the game's
    generic band (tier 2-3) whatever his club, so a club of mostly sourced men (Hearts, Hibernian) played weaker than its
    own fillers. He gets the club's banded rating like a filler (placeholder, D30; re-banded every run, labelled
    generated); a sourced rating is never touched. Returns the men rated. RAT-TOP50: `season` also 1965 and 1967 (Argentina,
    the same bug: 337 and 91 sourced men, Perfumo among them, had no rating at all)."""
    if percentile is None:
        return 0
    ratings = row.setdefault("ratings", {})
    n = 0
    for m in row.get("players") or []:
        r = ratings.get(m)
        if r is None or r.get("source") == UNRATED_SOURCE:
            rated = gen_fill.rating_for(m, season, percentile)
            rated["source"] = UNRATED_SOURCE
            ratings[m] = rated
            n += 1
    return n


def band_game(path: Path = GAME_SQUADS, strength: Path = STRENGTH, write: bool = True) -> int:
    """FIX-SCO65-A: {@link band_unrated} over the game pack's 1965-66 squads (every club with a strength percentile)."""
    pct = gen_fill.load_strength(strength)
    squads = _read(path)
    n = sum(band_unrated(row, pct.get(row.get("club"))) for row in squads)
    if write:
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            f.write(json.dumps(squads, ensure_ascii=False, indent=2) + "\n")
    return n


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--to", type=int, default=TO)
    ap.add_argument("--dry-run", action="store_true")
    ap.add_argument("--game", action="store_true", help="FIX-SCO65-A: band the game pack's unrated sourced men only")
    a = ap.parse_args(argv)
    if a.game:
        print(f"{band_game(write=not a.dry_run)} sourced men banded")
        return 0
    res = fill(to=a.to, write=not a.dry_run)
    print(f"{len(res)} clubs, {sum(n for _k, n in res.values())} men generated, "
          f"{sum(k for k, _n in res.values())} sourced kept, {sum(1 for _k, n in res.values() if n)} clubs topped up")
    return 0


if __name__ == "__main__":
    sys.exit(main())
