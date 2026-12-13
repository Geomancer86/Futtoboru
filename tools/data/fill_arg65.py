"""ARG65-02 (START_1965, D73 Q6): top up every Argentine 1965 club (Primera A, B, C, D) to 20 men with banded generated men.

    python tools/data/fill_arg65.py [--to 20] [--dry-run]

Reads `proposed/club_strength_1965.json` (the club's world percentile bands each generated man, gen_fill.rating_for) and the
1965 editions of `seasons/1965/season.json`. A club's sourced men come first: its row of `seasons/1965/squads.json` only
(a man sourced for 1966 is no evidence for 1965, so 1966 rows are never read). Generated men are
`generated: true`, `confidence: placeholder`, with a position (`placeholder` source, the 2-3-5 rule of fill_squad) and a
banded rating (`generated START65-02 ...`). Names come from the game's pool, `gamedata/core/names/argentina.json`, by
birth decade, sourced men's full names re-drawn (RG-1b, tools/data/name_pool.py; name_pools/argentina_1960s.json is folded into it). Deterministic; existing
men are never touched or replaced; a second run adds nothing. Writes seasons/1965/squads.json and people.json (staging).

ARG67-08: `fill(season="1967")` tops up the 1967 start pack's clubs the same way (`python tools/data/fill_arg65.py --season 1967`):
the seed, the note tag (ARG67-08), the RSSSF source and the birth years follow the year, and a sourced man whose person
record has only a placeholder birth year (no identity, the `-1865` men) is not kept. The 1965 run is unchanged byte for byte.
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
import name_pool as names  # noqa: E402
import staging as st  # noqa: E402

SEASON = "1965"
TO = 20
SEED = 1965
COUNTRY = "argentina"  # RG-1b: names from the game's pool, gamedata/core/names/argentina.json (by birth decade)
STRENGTH = fill_squad.STAGING / "proposed" / "club_strength_1965.json"
SOURCE = "https://www.rsssf.org/tablesa/arg65.html"


def _read(p: Path):
    return json.loads(p.read_text(encoding="utf-8"))


def slug(s: str) -> str:
    s = unicodedata.normalize("NFKD", s).encode("ascii", "ignore").decode()
    return "".join(c for c in s.lower().replace(" ", "-") if c.isalnum() or c == "-")


def argentine_clubs(season_doc: dict, regional: bool = False) -> list:
    """The clubs of the AFA editions; `regional` (ARG67-11) adds the regional leagues' clubs of the same year, so that
    a league the world holds in full is not names-only (RegionalLeagues.namesOnly needs every member in the world)."""
    out = []
    for e in season_doc.get("editions") or []:
        eid = str(e.get("id", ""))
        if eid.startswith("argentine-") or (regional and e.get("competition") and not eid.startswith("argentine-")
                                            and eid.startswith(("liga-", "federacion-"))):
            out += [c for c in e.get("participants") or [] if c not in out]
    return out


def entrants(staging: Path, season_doc: dict | None = None, season: str = SEASON) -> list:
    """ARG65-07b: the clubs the next calendar year's Argentine editions (staged `seasons/<year+1>`) list that no edition of
    the start season does (Primera D 1966: club-atletico-defensores-unidos, pilar-1965, two new affiliates). They are in the
    pack's world from the start, in no league, and the 1966 rollover (PyramidRollCall) takes them into their level."""
    sdoc = season_doc or _read(staging / "seasons" / season / "season.json")
    path = staging / "seasons" / str(int(season) + 1) / "season.json"
    if not path.exists():
        return []
    have = set(argentine_clubs(sdoc))
    out = []
    for c in argentine_clubs(_read(path)):
        if c not in have and c not in out:
            out.append(c)
    return out


def pack_people_ids() -> set:
    """ARG67-08: every person id the shipped packs hold (gamedata/season-*/people.json)."""
    out = set()
    for f in fill_squad.CORE.parent.glob("season-*/people.json"):
        out |= {p["id"] for p in _read(f)}
    return out


def fill(staging: Path = fill_squad.STAGING, strength: Path = STRENGTH, to: int = TO, seed: int | None = None, write: bool = True,
         season: str = SEASON) -> dict:
    """Returns {club: (sourced men kept, generated added)}."""
    seed = int(season) if seed is None else seed  # 1965 keeps SEED
    tag = "ARG65-02" if season == SEASON else "ARG67-08"
    source = SOURCE if season == SEASON else f"https://www.rsssf.org/tablesa/arg{season[2:]}.html"
    sdoc = _read(staging / "seasons" / season / "season.json")
    clubs = argentine_clubs(sdoc, regional=season != SEASON)  # ARG67-11: 1967's regional leagues are in the world in full
    new = entrants(staging, sdoc, season) if season == SEASON else []
    clubs = clubs + new
    pct = gen_fill.load_strength(strength)
    pool = names.load(COUNTRY)
    firsts = {n for d in pool["decades"] for n in d["firstNames"]}
    lasts = {n for d in pool["decades"] for n in d["lastNames"]}
    people = _read(staging / "people.json")
    taken = {p["id"] for p in people}
    people_by = {p["id"]: p for p in people}
    core_people = fill_squad.CORE / "people.json"
    if core_people.exists():
        taken |= {p["id"] for p in _read(core_people)}
    if season != SEASON:  # ARG67-08: a man an earlier pack holds (the builder's own fillers of the 1965 world clubs) keeps his id
        taken |= pack_people_ids()
    sq_path = staging / "seasons" / season / "squads.json"
    squads = _read(sq_path)
    rows = {r["club"]: r for r in squads}
    # FIX-REUSE-POOL: an earlier run's filler whose first or last name the game's pool no longer holds (a rebuilt pool bars a
    # sourced man's names) is dropped, so his slot is redrawn below from the current pool; everyone else stays untouched
    off = {p["id"] for p in people if gen_fill.is_generated(p) and p.get("country") == COUNTRY and tag in p.get("notes", "")
           and not (p.get("firstName") in firsts and p.get("lastName") in lasts)}
    for r in squads:  # FIX-GEN-ALIAS: a filler who shares a name with an earlier man of his squad is dropped (the second man), redrawn below
        seen = []
        for m in r["players"]:
            rec = people_by.get(m)
            if rec is None or m in off:
                continue
            nm = (rec["firstName"], rec["lastName"])
            if gen_fill.is_generated(rec) and tag in rec.get("notes", "") and any(names.same_name(nm, h) for h in seen):
                off.add(m)
            else:
                seen.append(nm)
    if season != SEASON:  # ARG67-08: a sourced man with no birth identity (placeholder year only) is not a squad man
        for r in squads:
            for m in r["players"]:
                rec = people_by.get(m)
                if rec is not None and not gen_fill.is_generated(rec) and rec.get("confidence") == "placeholder" and str(rec.get("born", "")).startswith("1865") \
                        and not str(rec.get("notes") or "").startswith("RB3-ARG67SQR:"):  # ARG67-08c: a printed line-up man keeps his place
                    off.add(m)
    if off:
        people[:] = [p for p in people if p["id"] not in off]
        for r in squads:
            r["players"] = [m for m in r["players"] if m not in off]
            for k in ("positions", "ratings"):
                for m in off & set(r.get(k) or {}):
                    del r[k][m]
        taken -= off
    out = {}
    for club in clubs:
        row = rows.get(club)
        if row is None:
            row = {"club": club, "players": [], "notes": (f"ARG65-07b: a 1966 Primera D entrant (new affiliate), in the world from the {SEASON} start in no "
                                                  f"league; generated squad (placeholder)." if club in new else
                                                  f"{tag}: Calendar-year season {season}; no sourced {season} squad staged.")}
            squads.append(row)
            rows[club] = row
        kept = len(row["players"])
        need = max(0, to - kept)
        p = pct.get(club)
        if p is None and season != SEASON:  # ARG67-08: a club new since 1965 (no 1965 strength row) is banded as the weakest
            p = min(pct.values())
        gen_fill.reband(row, season, p)  # FILL-R: the men already made take the current band rule
        if not need:
            out[club] = (kept, 0)
            continue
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
        year = int(season)
        for _ in range(need):
            while True:
                age = rng.randint(gen_fill.MIN_AGE, gen_fill.MAX_AGE)
                held = [(people_by[m]["firstName"], people_by[m]["lastName"]) for m in row["players"] if m in people_by]
                first, last = names.draw_clear(pool, year - age, rng, held, f"{club}|{season}|{seed}")  # FIX-GEN-ALIAS
                pid = f"{slug(first)}-{slug(last)}-{year - age}"
                if pid not in taken:
                    break
            taken.add(pid)
            rec = {"id": pid, "firstName": first, "lastName": last, "born": str(year - age), "country": "argentina",
                   "confidence": "placeholder", "generated": True, "sources": [source],
                   "notes": f"Generated filler for {club} {season} ({tag}, tools/data/fill_arg65.py, D73 Q6): not a real man; "
                            f"name from the game's Argentine pool (core/names, RG-1b), birth date estimated, rating banded by the club's "
                            f"strength percentile {p * 100:.1f} (START65-02)."}
            rec["born"] = gen_fill.birth_for(rec, season) or rec["born"]
            people.append(rec)
            people_by[pid] = rec
            row["players"].append(pid)
            slot = fill_squad.shortest_slot(count)
            count[slot] += 1
            positions[pid] = {"position": slot, "source": gen_fill.POSITION_SOURCE}
            ratings[pid] = gen_fill.rating_for(pid, season, p)
        out[club] = (kept, need)
    if write:
        st.write_people(staging / "people.json", people)
        st.write(sq_path, squads)
    return out


def reband_only(staging: Path = fill_squad.STAGING, strength: Path = STRENGTH, season: str = SEASON, write: bool = True) -> int:
    """FILL-R: only re-band the banded fillers of a season's squads (no man added, dropped or renamed). Returns the count."""
    pct = gen_fill.load_strength(strength)
    low = min(pct.values())
    sq_path = staging / "seasons" / season / "squads.json"
    squads = _read(sq_path)
    n = sum(gen_fill.reband(r, season, pct.get(r["club"], low if season != SEASON else None)) for r in squads)
    if write:
        st.write(sq_path, squads)
    return n


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--to", type=int, default=TO)
    ap.add_argument("--dry-run", action="store_true")
    ap.add_argument("--season", default=SEASON, help="ARG67-08: the start year (1965 or 1967)")
    ap.add_argument("--reband", action="store_true", help="FILL-R: re-band the existing fillers only, add nothing")
    a = ap.parse_args(argv)
    if a.reband:
        print(f"{reband_only(season=a.season, write=not a.dry_run)} fillers re-banded")
        return 0
    res = fill(to=a.to, write=not a.dry_run, season=a.season)
    import dedupe_same_man  # noqa: E402  ARG-DEDUPE65: a re-fill keeps the same-man links
    dd = dedupe_same_man.apply(dedupe_same_man.STAGING, write=not a.dry_run)
    print(f"ARG-DEDUPE65: {len(dd['linked'])} same-man links")
    print(f"{len(res)} clubs, {sum(n for _k, n in res.values())} men generated, "
          f"{sum(1 for _k, n in res.values() if n)} clubs topped up")
    return 0


if __name__ == "__main__":
    sys.exit(main())
