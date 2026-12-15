"""START-89: build a start-season pack folder `gamedata/<pack>/` from one staged season (never gamedata/core, D42).

    python tools/data/build_start_pack.py --season 1889-90 [--pack season-1889-90]

The pack is a classpath pack listed in `gamedata/index.txt` (MOD-01b / D56 layout): `pack.json` with `seasons` and
`startSeasons` [season], the staged `season.json` + `history.json` + `squads.json`, every club, ground and person the
season needs that no loaded pack has (from the staging pack, with their English history text), and the start state a
career needs: `contracts.json` and `economy.json` (the staged ones, else the latest earlier season's, marked
`placeholder`, D30). Every squad with fewer than 11 men registered on the season's start day (sourced moves counted as
the game counts them, `SquadMove.clubOn`) is topped up with generated men (`tools/data/fill_squad.py`, labelled
`generated: true`, D65), and so is an edition participant without a squad. Runtime numbers come from `assign_ids.py`
(the pack gets its own `ids.json` block). Rebuilding keeps the pack's `ids.json`, so numbers never move.
Deterministic: the same staging gives the same pack.

PACK-90 `--follow-on` (D61 L1): a season a running career enters, not a New Game start (`startSeasons` empty, no
generated men, balances or free agents). List the pack in `index.txt` at its place in time first: a record it needs
that a later pack holds moves here as it is (its number stays in that pack's ids.json), and a later start pack that
carried the season as history hands it over. Squads of clubs no pack loads and no edition names stay in staging.
"""
from __future__ import annotations

import argparse
import datetime
import json
import re
import shutil
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import assign_ids  # noqa: E402
import fa_qualifying  # noqa: E402
import fill_squad  # noqa: E402
import fill_start65_squads  # noqa: E402  FIX-SCO65-A
import gen_fill  # noqa: E402
import name_pool  # noqa: E402
name_pool_mod = name_pool  # reuse_generated has a parameter of the same name as the module
import promote_season  # noqa: E402
import staging as staging_mod  # noqa: E402
import validate  # noqa: E402

DEFAULT_STAGING = HERE.parents[1] / "docs" / "data" / "staging"
XI = 11
LEAGUE_CAPACITY, OTHER_CAPACITY = 10000, 3000  # generated placeholders (finances/rules.json default-ground-capacity)
FILL_SEED = 1889
SEASON_ID = re.compile(r"^\d{4}-(\d{2}|\d{4})$")  # an English season; calendar-year ids (1893) are other countries
CALENDAR_ID = re.compile(r"^\d{4}$")  # PACK-AR93: a calendar-year season (Argentina, D43; DATA_MODEL MC-03)


def is_calendar(season: str) -> bool:
    """PACK-AR93: a calendar-year season (`1893`): January to December, its rules in `countryCalendars`."""
    return bool(CALENDAR_ID.match(season))


def season_end(season: str) -> str:
    """The last day of a season: 31 December for a calendar-year season, else 30 June of the next year."""
    return f"{season}-12-31" if is_calendar(season) else f"{int(season[:4]) + 1}-06-30"


def league_clubs(season_rec: dict, competitions: dict) -> set:
    """The clubs of the season's league editions: the Football League's (an English season) or, for a calendar-year
    season, every edition whose competition is a LEAGUE (`competitions` = {id: record}, core and staging)."""
    out = set()
    for ed in season_rec.get("editions", []):
        comp = str(ed.get("competition", ""))
        if comp.startswith("football-league") or (
                is_calendar(str(season_rec.get("id", ""))) and
                str((competitions.get(comp) or {}).get("type", "")).upper() == "LEAGUE"):
            out |= set(ed.get("participants") or [])
    return out
STRIP = ("amateurDual", "namePool")  # validate.py knows it, the Java loader's schema does not (promote_season.JAVA_UNKNOWN)


def names_only_clubs(season_rec: dict, comps: dict, root: Path, carried: dict) -> set:
    """ARG67-07: the clubs that sit only in the editions of regional leagues (a competition whose `authority` is an
    authorities.json body of `kind: regional`, in core, a pack or this pack's own carried file): names only
    (ARG67-04), so the builder gives them no generated squad. A club that is also in any other edition keeps its
    squad."""
    files = [q / "authorities.json" for q in [root / "core", *(d for d in root.iterdir() if d.is_dir())]]
    rows = [a for f in files for a in _read(f) or []]
    if carried.get("authorities.json"):
        rows += json.loads(carried["authorities.json"].decode("utf-8"))
    bodies = {a.get("id") for a in rows if isinstance(a, dict) and a.get("kind") == "regional"}
    regional, other = set(), set()
    for ed in season_rec.get("editions", []):
        target = regional if (comps.get(str(ed.get("competition"))) or {}).get("authority") in bodies else other
        target |= set(ed.get("participants") or [])
    return regional - other


# FIX-ARG67R-C (REV88-02 rule): a club's history paragraph and hook show from the latest year the text mentions, so a
# 1965/1967 career reads no later history. A season ("1989-90", "1923-26") counts from 30 June of its end year, a plain
# year from 31 December; text with no year is always shown (1888-01-01). Hand-dated future text without a year:
HAND_DATES = {"inverness-caledonian": "1994-12-31"}  # the hook's "one half of today's Caledonian Thistle"
_YEAR_RE = re.compile(r"\b(1[89]\d\d|20\d\d)(?:[-/](\d{4}|\d{2}))?\b")


def text_date(text: str) -> str:
    """The date a piece of club history may first be shown: the latest year it mentions (see HAND_DATES above)."""
    best = ""
    for m in _YEAR_RE.finditer(text):
        y, tail = int(m.group(1)), m.group(2)
        d = f"{y:04d}-12-31"
        if tail:
            end = int(tail) if len(tail) == 4 else (y // 100) * 100 + int(tail)
            if end < y:
                end += 100
            if end > y:
                d = f"{end:04d}-06-30"
        best = max(best, d)
    return best or "1888-01-01"


def date_history(rid: str, entry: dict) -> dict:
    """A club entry with historyFrom (per paragraph) and hookFrom filled in where it has none."""
    if not isinstance(entry, dict) or "history" not in entry or entry.get("historyFrom"):
        return entry
    out = dict(entry)
    out["historyFrom"] = [text_date(p) for p in entry["history"]]
    out["hookFrom"] = HAND_DATES.get(rid) or text_date(entry.get("hook", ""))
    return out


def _read(path: Path):
    return json.loads(path.read_text(encoding="utf-8")) if path.exists() else None


def _write(path: Path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


def _day(text):
    """A move date (YYYY[-MM[-DD]]) as its first day, or None (SquadMove.day)."""
    try:
        p = [int(x) for x in str(text).strip().split("-")]
        return datetime.date(p[0], p[1] if len(p) > 1 else 1, p[2] if len(p) > 2 else 1)
    except (ValueError, IndexError, TypeError):
        return None


def registered(squads: list, start: datetime.date) -> dict:
    """club -> men its squad holds on `start` (DatabaseLoader.registeredHere over the season's moves in file order)."""
    moves: dict[str, list] = {}
    for sq in squads:
        for m in sq.get("moves") or []:
            if m.get("person") and m.get("from") and m.get("to"):
                moves.setdefault(m["person"], []).append(m)
    out = {}
    for sq in squads:
        club, men = sq["club"], []
        for pid in sq.get("players") or []:
            ms = moves.get(pid)
            if ms and any(club in (m["from"], m["to"]) for m in ms):
                on = ms[0]["from"]
                for m in ms:
                    d = _day(m.get("date"))
                    if d is None or d <= start:
                        on = m["to"]
                if on != club:
                    continue
            men.append(pid)
        out[club] = men
    return out


def earlier_packs(root: Path, pack: str) -> list:
    """PACK-92: the pack folders loaded before `pack` (gamedata/index.txt order; every listed pack when `pack` is not
    listed yet). A build reads only these, so rebuilding an earlier start pack never depends on a later one."""
    names = [l.strip() for l in (root / "index.txt").read_text(encoding="utf-8").splitlines()
             if l.strip() and not l.lstrip().startswith("#")]
    if pack in names:
        names = names[:names.index(pack)]
    return [root / n for n in names if (root / n).is_dir()]


def later_packs(root: Path, pack: str) -> list:
    """PACK-90: the pack folders loaded after `pack` (gamedata/index.txt order; none when `pack` is not listed)."""
    names = [l.strip() for l in (root / "index.txt").read_text(encoding="utf-8").splitlines()
             if l.strip() and not l.lstrip().startswith("#")]
    return [root / n for n in names[names.index(pack) + 1:] if (root / n).is_dir()] if pack in names else []


def follow_squads(squads: list, editions: list, have_clubs: set, later_clubs: dict, staged_clubs: dict) -> list:
    """PACK-90: the squad rows a follow-on pack keeps: a club an earlier pack has, an edition participant, or a club a
    later pack holds that is not Scottish (it moves into this pack). Scottish clubs outside the Scottish League's
    founders come with their own lane (PACK-89), clubs nowhere loaded and in no edition stay in staging."""
    participants = {c for ed in editions for c in ed.get("participants") or []}
    out = []
    for sq in squads:
        club = sq.get("club")
        rec = later_clubs.get(club) or staged_clubs.get(club) or {}
        if club in have_clubs or club in participants or (club in later_clubs and rec.get("country") != "scotland"):
            out.append(sq)
    return out


def yield_to(root: Path, pack: str, moved: dict) -> dict:
    """PACK-90: drop from every later pack the records `pack` now holds (`moved` = kind -> ids), with their history
    text. Their numbers stay in the later pack's ids.json (append-only; numbers are global, so they never move)."""
    out = {}
    for p in later_packs(root, pack):
        n = 0
        for kind, fname in promote_season.KIND_FILE.items():
            recs = _read(p / fname)
            if not recs or not moved.get(kind):
                continue
            keep = [r for r in recs if r.get("id") not in moved[kind]]
            n += len(recs) - len(keep)
            if len(keep) != len(recs):
                _write(p / fname, keep)
        for tf in sorted((p / "text").glob("*/history.json")) if (p / "text").is_dir() else []:
            text = _read(tf) or {}
            for kind in ("club", "person"):
                for rid in moved.get(kind, ()):
                    (text.get(kind) or {}).pop(rid, None)
            _write(tf, {k: v for k, v in text.items() if v})
        if n:
            out[p.name] = n
    return out


LEAGUE_COST_PER_MAN = 26  # START-89b: pounds a League man costs from 1 Apr to the first League Saturday, all in (placeholder, D30)
FREE_PER_REGION = 1   # START-89b: free men at the start, per League club (placeholder, D30), at its pool region
REGION_OF = {"aston-villa": "birmingham", "small-heath": "birmingham", "notts-county": "derby-nottingham",
             "everton": "liverpool", "newton-heath": "lancashire"}  # clubs whose id names no pool place
FREE_EXTRA = 6        # and this many more, a second man for the first clubs in data order


def minimum_squad(contracts: list, club: str, league: bool) -> int:
    """The `minimumSquad` of the contract band that governs `club` (ContractBand.forClub: the amateur band that lists
    it, else the League or the other band); 0 when the data has none."""
    for b in contracts:
        if b.get("standing") == "amateur" and club in (b.get("clubs") or []):
            return int(b.get("minimumSquad", 0))
    want = "league" if league else "other"
    for b in contracts:
        if b.get("standing") == want:
            return int(b.get("minimumSquad", 0))
    return 0


def merge_capacity_history(rec: dict, *others) -> dict:
    """FIX-POOLS65 (D31): a ground record a pack writes keeps every dated capacity step (`capacityHistory`) any other
    copy of it holds (its staging twin, the pack's last build): steps merge by `from` year, never drop. On the same year
    the record's own step wins, unless it is a placeholder and another copy's is not. A stale copy (a branch built
    before FIX-CAP65, merged with its side kept) lost the 1965 steps of roker-park, oakwell and city-ground-nottingham;
    a rebuild now restores them from staging. Returns `rec` (changed in place)."""
    steps = {}
    for src in (rec, *others):
        for h in (src or {}).get("capacityHistory") or []:
            if not isinstance(h, dict) or not isinstance(h.get("from"), int):
                continue
            have = steps.get(h["from"])
            if have is None or (have.get("confidence") == "placeholder" and h.get("confidence") != "placeholder"):
                steps[h["from"]] = h
    if steps:
        rec["capacityHistory"] = [steps[y] for y in sorted(steps)]
    return rec


def in_pool(person: dict, pool_of=None) -> bool:
    """FIX-REUSE-POOL: both names of a generated man are still names of his country's pool (core/names, England's when
    the country has none; any decade, since the free men draw from a decade cut of the pool, not their birth decade).
    A pool rebuild that bars a name (a sourced man's) makes a man holding it off-pool. FIX-BUILD-STABLE (D31): a man
    drawn before his country had a pool of its own was drawn from England's (name_pool.load's fallback, the 1893
    Argentine clubs' British-named fillers): England's pool counts for him too, so a no-change rebuild keeps him."""
    load = pool_of or name_pool.load
    for c in dict.fromkeys((person.get("country") or name_pool.FALLBACK, name_pool.FALLBACK)):
        pool = load(c)
        firsts = {n for d in pool["decades"] for n in d["firstNames"]}
        lasts = {n for d in pool["decades"] for n in d["lastNames"]}
        if person.get("firstName") in firsts and person.get("lastName") in lasts:
            return True
    return False


def reuse_generated(club: str, need: int, sq: dict, prev_squads: list, prev_people: dict, prev_generated: set,
                    here: set, staged_ids: set, pool_of=None, name_pool: str | None = None, held=()) -> dict:
    """FIX-BUILD-CHURN: up to `need` men the pack's last build generated for `club` (generated, in its squad, in squad
    order, not named by this staging squad or staged people), with their position and rating, to keep instead of a new
    draw. A man whose slot is gone is simply not returned (retire_left_fillers retires him), nor is one whose first or
    last name the current pool no longer holds (FIX-REUSE-POOL: his slot is redrawn, he is retired). ARG-PLAY-8b: a
    club with a staged `namePool` keeps only men of that pool's country (a pool changed by design redraws). FIX-GEN-ALIAS: a man
    whose name clashes with one of `held` ([(first, last)] of the squad's other men) or with a man kept before him is not
    kept: he is the second man of a namesake pair, his slot is redrawn clear of the squad and he is retired."""
    old = next((r for r in prev_squads if r.get("club") == club), None) or {}
    now = {p.lower() for p in sq.get("players") or []}
    out = {"people": [], "players": [], "positions": {}, "ratings": {}}
    held = list(held)
    for pid in old.get("players") or []:
        low = pid.lower()
        if len(out["people"]) >= need:
            break
        if low not in prev_generated or low in now or low in staged_ids or low in here or low not in prev_people:
            continue
        if not in_pool(prev_people[low], pool_of) or (name_pool and prev_people[low].get("country") != name_pool):
            continue
        nm = (prev_people[low].get("firstName", ""), prev_people[low].get("lastName", ""))
        if any(name_pool_mod.same_name(nm, h) for h in held):
            continue
        held.append(nm)
        out["people"].append(prev_people[low])
        out["players"].append(pid)
        for k in ("positions", "ratings"):
            if pid in (old.get(k) or {}):
                out[k][pid] = old[k][pid]
    return out


def reserved_ids(prev_free_ids: list, prev_people: dict, prev_generated: set) -> set:
    """Ids a squad top-up never draws. PACK-98: the free men the last build drew keep their ids (FIX-BUILD-CHURN); the
    1898-99 pack churned 37 men a rebuild while they were not reserved (a top-up drew a free man's id, the free list
    shifted, its men retired and were redrawn). FIX-BUILD-STABLE (D31): nor the id of any man the last build generated
    (a later club reuses him, or he is retired: either way his id is not free; same seeds would draw him twice)."""
    out = {i for i in prev_free_ids if isinstance(i, str)} | {i.lower() for i in prev_free_ids if isinstance(i, str)}
    return out | {r["id"] for low, r in prev_people.items() if low in prev_generated} | set(prev_generated)


def held_to_keep(held: dict, ids_doc, elsewhere: dict) -> list:
    """FIX-BUILD-STABLE (D31): (kind, id) of the clubs, grounds and competitions a start pack held and numbered that no
    other pack holds: they stay on a rebuild although the season does not name them (later packs lean on them), so the
    sourced-records guard never refuses the rebuild. People are not kept here (a man no squad needs is retired)."""
    numbered = ((ids_doc or {}).get("ids") or {}) if isinstance(ids_doc, dict) else {}
    return [(kind, rid) for kind, recs in held.items() if kind != "person" for rid in recs
            if rid in (numbered.get(kind) or {}) and rid not in (elsewhere.get(kind) or set())]


def rename_log_aliases(renames_dir: Path, pack: str) -> dict:
    """FIX-GEN-ALIAS: {old id: new id} of one pack from the rename logs (docs/data/renames/*.tsv: pack, old id, new id), read
    in file-name order (a later file wins). An INPUT of the pack's aliases.json, like staging's dedupe.json: the builder never
    reads the pack's old aliases.json."""
    out = {}
    for f in sorted(renames_dir.glob("*.tsv")) if renames_dir.is_dir() else []:
        for line in f.read_text(encoding="utf-8").splitlines()[1:]:
            cols = line.split("\t")
            if len(cols) >= 3 and cols[0] == pack and cols[1] and cols[2] and cols[1] != cols[2]:
                out[cols[1]] = cols[2]
    return out


def collapse_chains(aliases: dict, loaded: set) -> dict:
    """Each alias points at the end of its chain (a -> b -> c gives a -> c); one whose end is not a loaded id is dropped."""
    out = {}
    for old, t in aliases.items():
        seen = 0
        while t in aliases and t not in loaded and seen < 16:
            t, seen = aliases[t], seen + 1
        if t in loaded and t != old and old not in loaded:
            out[old] = t
    return out


def dedupe_aliases(staging: Path, ids_doc, loaded: set, prev_aliases: dict) -> dict:
    """FIX-OLDPACKS (D31): {old id: kept id} for each man the pack numbered that staging's dedupe.json later merged into
    another id (chains followed) now loaded in some pack: the old id becomes an alias (DATA_MODEL "Renaming": it keeps
    its number), so the rebuild neither refuses him as a sourced man who left nor ships two records of one man
    (1889-90: arthur-worrall-1865-2 -> arthur-worrall-1869, R-726/PM scan dedupes). `prev_aliases` are the rename log's rows (FIX-GEN-ALIAS: never the pack's old aliases.json)."""
    out = dict(prev_aliases or {})
    numbered = (((ids_doc or {}).get("ids") or {}).get("person") or {}) if isinstance(ids_doc, dict) else {}
    pairs = {}
    for d in _read(staging / "proposed" / "dedupe.json") or []:
        if not isinstance(d, dict) or d.get("mode") == "remove-squad-entries-only":
            continue
        if d.get("keep") and d.get("drop") and d["keep"] != d["drop"]:
            pairs[d["drop"]] = d["keep"]
    for a_old, a_new in list((prev_aliases or {}).items()):  # ARG-DEDUPE65: a merge row names the id as staged (-1865); the pack numbered its alias target
        if a_old in pairs and a_new not in pairs and a_new not in loaded:
            pairs[a_new] = pairs[a_old]
    for old in numbered:
        if old in loaded or old in out or old not in pairs:
            continue
        k, seen = pairs[old], 0
        while k not in loaded and k in pairs and seen < 16:
            k, seen = pairs[k], seen + 1
        if k not in loaded and (prev_aliases or {}).get(k) in loaded:  # FIX-DATA-REDS: the kept man as staged (-1865), loaded by his logged id (-u)
            k = prev_aliases[k]
        if k in loaded and k != old:
            out[old] = k
    for old, t in list(out.items()):  # ARG-IDS65: an earlier alias whose target was itself renamed/merged since: follow the chain
        seen = 0
        while t not in loaded and t in pairs and seen < 16:
            t, seen = pairs[t], seen + 1
        if t in loaded and t != old:
            out[old] = t
    return out


def free_agents(season: str, league: set, taken: set, root: Path, staging: Path, prev: list | None = None) -> list:
    """START-89b: the men released at the season's retained lists, free on the start day: generated (D65), from the
    pool region of each League club (core `recruitment/pools.json`: its birth area and the game's name pool), ages
    18-32 like fill_squad's, ability a placeholder tier 2-3 given at load. Deterministic."""
    import random
    core = root / "core"
    pools = _read(core / "recruitment" / "pools.json") or []
    clubs = {r["id"]: r for r in _read(staging / "clubs.json") or [] if isinstance(r, dict)}
    for p in root.iterdir():
        if p.is_dir():
            clubs.update({r["id"]: r for r in _read(p / "clubs.json") or [] if isinstance(r, dict)})
    year = int(season[:4])
    out, names = [], set()
    order = sorted(league)
    wanted = order * FREE_PER_REGION + order[:FREE_EXTRA]
    for i, club in enumerate(wanted):
        crec = clubs.get(club, {})
        if prev and i < len(prev):  # FIX-BUILD-CHURN: the last build's i-th free man stays (same id), pools or not
            taken.add(prev[i]["id"])
            out.append(prev[i])
            names.add((prev[i].get("firstName"), prev[i].get("lastName")))
            continue
        region = next((r for r in pools if r["id"] == REGION_OF.get(club)), None) or next(
            (r for r in pools if any(x.lower().replace(" ", "-") in club for x in r.get("places", []))), None)
        area = region.get("area") if region else None
        country = (region or {}).get("country") or crec.get("country", "england")
        firsts, lasts = _name_pool(country, year)
        rng = random.Random(f"free_agents|{season}|{FILL_SEED}|{club}|{i}")
        while True:
            first, last = rng.choice(firsts), rng.choice(lasts)
            age = rng.choice(range(18, 33)) if rng.random() < 0.3 else rng.choice(range(20, 29))
            pid = f"{fill_squad.slug(first)}-{fill_squad.slug(last)}-{year - age}"
            if pid not in taken and (first, last) not in names:
                break
        taken.add(pid)
        names.add((first, last))
        src = next((u for u in crec.get("sources", []) if str(u).startswith("http")), None)
        rec = {"id": pid, "firstName": first, "lastName": last, "born": str(year - age), "country": country,
               "confidence": "placeholder", "generated": True,
               "sources": [src or "https://en.wikipedia.org/wiki/Football_League_(1888-89)"],
               "notes": f"Generated free man for the {season} start (START-89b, D65, placeholder D30): released at "
                        f"a {year} retained list, from the {(region or {}).get('id', 'england')} pool region; not a "
                        f"real man; name from the game's pool, birth year estimated."}
        if area:
            rec["birthArea"] = area
        out.append(rec)
    return out



def band_of(contracts: list, club: str, league: bool) -> dict:
    """The contract band that governs `club` (the amateur band that lists it, else the League or the other band)."""
    for b in contracts:
        if b.get("standing") == "amateur" and club in (b.get("clubs") or []):
            return b
    return next((b for b in contracts if b.get("standing") == ("league" if league else "other")), {})


def start_balance(contracts: list, economies: list, club: str, league: bool, men: int) -> int:
    """START-89b: what the club needs on 1 April to be at or above nought on 1 September with no player action: its men
    times LEAGUE_COST_PER_MAN, scaled by its band's top season wage against the League band's (an amateur club pays no
    wage, so its own standing's starting balance stands), rounded up to ten pounds. Measured on a Preston start to
    1 Sep 1889: a League man cost 20-22 pounds net (wages in April, retainers and overheads to September, less the
    friendlies' gates), so 26 keeps a fifth over."""
    band = band_of(contracts, club, league)
    top = next((b.get("seasonWageMax", 0) for b in contracts if b.get("standing") == "league"), 0)
    floor = next((e.get("startingBalance", 0) for e in economies if e.get("standing") == band.get("standing") and not e.get("country")), 0)
    mine = band.get("seasonWageMax", 0)
    # WAGE-NOCAP: "none" (no maximum) is not a number: a band without one costs what the League's does
    share = mine / top if isinstance(mine, (int, float)) and isinstance(top, (int, float)) and top else 1
    need = men * LEAGUE_COST_PER_MAN * share
    return int(max(floor, -(-need // 10) * 10))


CLOSE_SEASON_RUNNING = 0.5  # ECO-COVER (placeholder, D30): running costs beside the pay to the opening day, as a share of it


def cover_balance(balance, wage_bill, start: datetime.date, opening: datetime.date, unit: int = 100):
    """ECO-COVER (L4-01): a generated opening balance covers the close season: the club's weekly pay (its yearly wage
    bill / 52, the playing wage all the way: dearer than the summer pay of an English club, so the cover holds) for each
    week from the start to the League's opening day, plus CLOSE_SEASON_RUNNING of it (placeholder, D30; the same
    formula as the Java fallback StartingTerms.closeSeasonNeed). A balance above it stands; a sourced balance never
    comes here. Rounded up to `unit`."""
    if not wage_bill or opening is None or opening <= start:
        return balance
    weeks = -(-(opening - start).days // 7)
    need = wage_bill / 52.0 * weeks * (1.0 + CLOSE_SEASON_RUNNING)
    return max(balance, int(-(-need // unit) * unit))


def opening_day(season_rec: dict, start: datetime.date) -> datetime.date:
    """The first League Saturday's earliest day: the calendar's `league.opens.onOrAfter` (MM-DD) in the start year
    (PACK-AR93: a calendar-year season's first `countryCalendars` entry when it has no `calendar`)."""
    cal = season_rec.get("calendar") or next(iter(season_rec.get("countryCalendars") or []), None) or {}
    opens = (cal.get("league") or {}).get("opens") or {}
    try:
        month, day = (int(x) for x in str(opens.get("onOrAfter", "09-07")).split("-"))
    except ValueError:
        month, day = 9, 7
    return datetime.date(start.year, month, day)


def thinnest(squads: list, start: datetime.date, until: datetime.date) -> dict:
    """club -> the fewest men its squad holds on the start day and on each sourced move day up to `until`."""
    days = {start}
    for sq in squads:
        for m in sq.get("moves") or []:
            d = _day(m.get("date"))
            if d is not None and start < d <= until:
                days.add(d)
    low = {}
    for d in sorted(days):
        for club, men in registered(squads, d).items():
            low[club] = min(low.get(club, len(men)), len(men))
    return low


def other_packs_people(root: Path, pack: str) -> set:
    ids = set()
    # ARG67-17: the later packs' men too (a generated man must not take an id a later pack's squads already hold)
    for p in earlier_packs(root, pack) + later_packs(root, pack):
        for r in _read(p / "people.json") or []:
            ids.add(r.get("id"))
    return ids


def keep_ids(staging: Path, have_people: set) -> dict:
    """{staged id: id a loaded pack has} for every dedupe.json merge whose kept man is already loaded (chains
    followed). R-726's core-id rows (`core: true`, both ids loaded) are left to PROMO-PEOPLE."""
    pairs = {}
    for d in _read(staging / "proposed" / "dedupe.json") or []:
        if not isinstance(d, dict) or d.get("core") or d.get("mode") == "remove-squad-entries-only":
            continue
        if d.get("keep") and d.get("drop") and d["keep"] != d["drop"]:
            pairs[d["drop"]] = d["keep"]
    out = {}
    for drop in pairs:
        k, seen = pairs[drop], 0
        while k in pairs and seen < 16:
            k, seen = pairs[k], seen + 1
        if k in have_people and drop not in have_people:
            out[drop] = k
    return out


def _remap_squad(sq: dict, keep: dict) -> dict:
    if not keep:
        return sq
    sq = dict(sq)
    men = []
    for pid in sq.get("players") or []:
        pid = keep.get(pid, pid)
        if pid not in men:
            men.append(pid)
    sq["players"] = men
    for key in ("positions", "ratings"):
        if isinstance(sq.get(key), dict):
            sq[key] = {keep.get(k, k): v for k, v in sq[key].items()}
    if sq.get("moves"):
        sq["moves"] = [dict(m, person=keep.get(m.get("person"), m.get("person"))) for m in sq["moves"]]
    return sq


def history_seasons(season: str, root: Path, pack: str, staging: Path) -> list:
    """Staged seasons after the latest one a loaded pack declares and before `season` (PACK-92). PACK-AR93: a
    calendar-year season takes the calendar-year seasons of its own countries (Argentina's 1891 before 1893)."""
    shape = CALENDAR_ID if is_calendar(season) else SEASON_ID
    declared = set()
    for p in earlier_packs(root, pack):
        m = _read(p / "pack.json")
        if isinstance(m, dict):
            declared |= {s for s in m.get("seasons") or [] if shape.match(s)}
    last = max((s for s in declared if s < season), default=None)
    # ARG-PLAY-8b: a season another pack (listed after this one: calendar-year start packs are not in time order)
    # already holds is not history to copy again (the 1891 pack would duplicate season-1890's `1890`)
    held = set()
    for p in root.iterdir():
        m = _read(p / "pack.json") if p.is_dir() and p.name != pack else None
        if isinstance(m, dict):
            held |= {s for s in m.get("seasons") or [] if shape.match(s)}
    countries = set((_read(staging / "seasons" / season / "season.json") or {}).get("countries") or [])
    out = []
    for d in sorted((staging / "seasons").iterdir()):
        if not (d.is_dir() and shape.match(d.name) and (last is None or d.name > last) and d.name < season and d.name not in held
                and (d / "season.json").exists()):
            continue
        if is_calendar(season) and not countries & set((_read(d / "season.json") or {}).get("countries") or []):
            continue
        out.append(d.name)
    return out


# PACK-19: Leeds City was expelled after 8 games of 1919-20 and Port Vale took over its fixtures and record (the
# sourced table credits Port Vale with all 42, league_table_1919-20_second.csv); the edition lists Port Vale
TAKEOVER = {"football-league-second-1919-20": {"leeds-city": "burslem-port-vale"}}


def season_results(season: str, root: Path, editions: set, participants: dict | None = None) -> list:
    """The season's real results (reference, D17) from the docs/data CSVs in results_csv_to_json's shape: the League
    (one file, or `_first` + `_second` divisions) and the cup's proper rounds; only editions the season declares.
    A club that took over another's fixtures and record mid-season (TAKEOVER) is credited with its matches, as the
    season's sourced table does."""
    import csv
    import results_csv_to_json as rc
    aliases = (_read(root / "core" / "aliases.json") or {}).get("club", {})
    out = []
    files = [(f"results_{season}.csv", f"football-league-{season}", False),
             (f"results_{season}_first.csv", f"football-league-{season}", False),
             (f"results_{season}_second.csv", f"football-league-second-{season}", False),
             # PACK-25: the Third Division (1920-21) and its North and South sections (from 1921-22)
             (f"results_{season}_third.csv", f"football-league-third-{season}", False),
             (f"results_{season}_third_north.csv", f"football-league-third-north-{season}", False),
             (f"results_{season}_third_south.csv", f"football-league-third-south-{season}", False),
             (f"facup_{season}.csv", f"fa-cup-{season}", True),
             # PACK-AR93: the Argentine league of a calendar-year season
             (f"results_{season}_argentina.csv", f"argentine-primera-division-{season}", False),
             # ARG-PLAY-6: the 1891 Argentine League (competition argentine-first-league)
             (f"results_{season}_argentina-first.csv", f"argentine-first-league-{season}", False),
             # ARG65-04: the AFA's lower divisions of 1965
             (f"results_{season}_argentina-b.csv", f"argentine-primera-b-{season}", False),
             (f"results_{season}_argentina-c.csv", f"argentine-primera-c-{season}", False),
             (f"results_{season}_argentina-d.csv", f"argentine-primera-d-{season}", False)]
    for name, edition, cup in files:
        path = rc.DOCS / name
        if edition not in editions or not path.exists():
            continue
        with open(path, encoding="utf-8") as f:
            rows = [r for r in csv.DictReader(f) if not (cup and r["round"].startswith("Q"))]
        # PACK-AR93: a fixture the source prints as annulled or void (no score, no walkover) was never a result
        rows = [r for r in rows if not (r["home_goals"] == "" and "walkover" not in r["source"].lower()
                                        and any(w in r["source"].lower() for w in ("annulled", "void", "suspended")))]
        # a played match the CSV gives no day for cannot be a result record (validate.check_results), and a League
        # missing one does not add up: the whole edition is left out until research dates it
        if any(not r["date"] and r["home_goals"] != "" for r in rows):
            print(f"note: {name} has played matches without a date; {edition} results left out")
            continue
        recs = [rc.record(r, edition, aliases, cup) for r in rows]
        # PACK-25: from 1925-26 the cup's `participants` are the 64 of round 3 proper (modern numbering): rounds 1
        # and 2 proper are qualifying for the edition, so a round with a club the edition does not list stays out
        clubs = (participants or {}).get(edition)
        if cup and clubs:
            early = {r["round"] for r, rec in zip(rows, recs) if rec["home"] not in clubs or rec["away"] not in clubs}
            recs = [rec for r, rec in zip(rows, recs) if r["round"] not in early]
            if early:
                print(f"note: {name}: rounds {', '.join(sorted(early))} have clubs outside the edition; left out")
        for old, new in TAKEOVER.get(edition, {}).items():
            for r in recs:
                for side in ("home", "away"):
                    if r[side] == old:
                        r[side] = new
        out += recs
    return out


def add_results(root: Path, pack: str) -> int:
    """PACK-92: give an already built pack the real results of its seasons (reference, D17) without rebuilding it,
    so a later start season shows them as history. An edition with a club no loaded pack has is left out whole."""
    out = root / pack
    manifest = _read(out / "pack.json")
    clubs = set()
    for p in root.iterdir():
        if p.is_dir():
            clubs |= {r.get("id") for r in _read(p / "clubs.json") or [] if isinstance(r, dict)}
    n = 0
    for s in manifest.get("seasons") or []:
        rel = f"seasons/{s}/results.json"
        rec = _read(out / "seasons" / s / "season.json") or {}
        recs = season_results(s, root, {e["id"] for e in rec.get("editions", [])})
        bad = {r["edition"] for r in recs if r["home"] not in clubs or r["away"] not in clubs}
        recs = [r for r in recs if r["edition"] not in bad]
        if recs:
            _write(out / rel, recs)
            if rel not in manifest["files"]:
                manifest["files"] = sorted(set(manifest["files"]) - {"ids.json"} | {rel}) + ["ids.json"]
            n += len(recs)
    _write(out / "pack.json", manifest)
    return n


def league_era_events(staging: Path, root: Path, pack: str, season: str) -> list:
    """PACK-92: staged League events with effects (size, divisions) in force by the season's end that no loaded pack
    has and whose parameters the core baseline knows. They ride in the start pack (core era is PROMO-LAWS' lane)."""
    base = _read(root / "core" / "era" / "baseline.json") or {}
    params = {f"{g}.{k}" for g, t in (base.get("parameters") or {}).items() for k in t}
    have = {e.get("id") for e in _read(root / "core" / "era" / "events.json") or [] if isinstance(e, dict)}
    for p in earlier_packs(root, pack):
        have |= {e.get("id") for e in _read(p / "era" / "events.json") or [] if isinstance(e, dict)}
    end = season_end(season)
    out = []
    for rel in promote_season.DRYRUN_ERA_FILES:
        for ev in _read(staging / rel) or []:
            effects = ev.get("effects") or []
            if (str(ev.get("id", "")).startswith("league-") and ev.get("id") not in have and effects
                    and str(ev.get("effective", "9999")) <= end and all(e.get("param") in params for e in effects)):
                out.append(ev)
    return sorted(out, key=lambda e: e.get("effective", ""))


def _is_url(s) -> bool:
    return isinstance(s, str) and re.match(r"https?://\S+$", s) is not None


def carries_evidence(squads: list) -> bool:
    """POS-91: a squad list already carries promoted evidence (a position sourced by a link, or an evidence R)."""
    for sq in squads or []:
        if any(_is_url((v or {}).get("source")) for v in (sq.get("positions") or {}).values()):
            return True
        if any((v or {}).get("R") is not None for v in (sq.get("ratings") or {}).values()):
            return True
    return False


def _follow_merges(d: dict, merged: dict) -> dict:
    """ENG65D1: an evidence row keyed by a person id that staging's applied dedupe rows renamed or merged (a `-1865` line-up record
    upgraded to his own-article birth) stands under the surviving id too, so the man keeps his position and rating."""
    for (pid, club), row in list(d.items()):
        if pid in merged:
            d.setdefault((merged[pid], club), row)
    return d


# FIX-ARGBUILD (D31): the POS-65-APPLY sidecar is read last, by apply_pos65's own rule (a sourced printed slot also
# replaces a line-only link position, never another sourced one), so a rebuild gives what apply_pos65 wrote into the pack
LATE_POSITIONS = "positions_POS-65.json"


def apply_evidence(squads: list, season: str, staging: Path, renames: dict | None = None) -> dict:
    """POS-91: carry the season's proposed evidence into its squads: a position from `proposed/positions_*.json` (the
    first file in name order wins per man, as ratings_from_evidence reads them) whose source is a link replaces a
    `placeholder` position (never a sourced one); an evidence rating from `proposed/ratings_RAT-E1.json` (R, confidence,
    roles and the counted facts of the merged evidence rows, RAT-E8) is added where the squad has no rating. A row
    counts only at the club it names. Men in HELD stay as staged. Men with no row
    keep their generated, labelled values (D65). LATE_POSITIONS goes last, keyed by the pack's id (`renames`: staged id
    -> pack id, the rename logs), by apply_pos65.replaceable."""
    import apply_pos65
    import ratings_from_evidence as rfe
    prop = staging / "proposed"
    pos: dict = {}
    for f in sorted(prop.glob("positions_*.json")):
        if f.name == LATE_POSITIONS:
            continue
        for r in rfe._rows(rfe._load(f, [])):
            if isinstance(r, dict) and r.get("season") == season and r.get("person") and r.get("position") \
                    and _is_url(r.get("source")) \
                    and r["position"] in validate.POSITIONS - validate.POSITION_ALIASES:
                pos.setdefault((r["person"], r.get("club")), r)
    rated = {(r["person"], r.get("club")): r for r in rfe._rows(rfe._load(prop / rfe.OUT_NAME, []))
             if isinstance(r, dict) and r.get("season") == season and r.get("R") is not None}
    facts = {(r.get("person"), r.get("club")): r for r in rfe.merged_evidence(prop) if r.get("season") == season}
    merged = staging_mod.merged_ids(staging)
    _follow_merges(pos, merged)
    _follow_merges(rated, merged)
    _follow_merges(facts, merged)
    n = {"positions": 0, "ratings": 0, "held": 0}
    for sq in squads:
        club = sq.get("club")
        positions = sq.setdefault("positions", {})
        ratings = sq.get("ratings") or {}
        for pid in sq.get("players") or []:
            if pid in HELD.get(season, ()):
                n["held"] += 1
                continue
            row = pos.get((pid, club))
            if row and (positions.get(pid) or {}).get("source", fill_squad.SOURCE_PLACEHOLDER) == fill_squad.SOURCE_PLACEHOLDER:
                positions[pid] = {"position": row["position"], "source": row["source"]}
                n["positions"] += 1
            rr = rated.get((pid, club))
            if rr and pid not in ratings:
                links = [e for e in rr.get("evidence") or [] if _is_url(e)]
                entry = {"R": rr["R"], "confidence": rr["confidence"], "roles": list(rr.get("roles") or []),
                         "source": f"RAT-E1 ratings from evidence ({rr.get('method', 'RATINGS_FROM_EVIDENCE')}): "
                                   + ", ".join(links or rr.get("evidence") or [])}
                ev = facts.get((pid, club)) or {}
                counted = {k: ev[k] for k in ("leagueApps", "leagueGoals", "cupApps", "caps")
                           if isinstance(ev.get(k), int) and not isinstance(ev.get(k), bool)}
                if ev.get("captain") is True:
                    counted["captain"] = True
                if isinstance(ev.get("honours"), list) and ev["honours"]:
                    # H-02a (D31): the honour's kind ("cup-winner"), never the repr of its dict, which PlayerFame cannot read
                    counted["honours"] = [str(h.get("kind")) if isinstance(h, dict) else str(h) for h in ev["honours"]
                                          if not isinstance(h, dict) or h.get("kind")]
                if counted:
                    entry["evidence"] = counted
                ratings[pid] = entry
                n["ratings"] += 1
        if ratings:
            sq["ratings"] = ratings
    late = {(r["person"], r.get("club")): r for r in rfe._rows(rfe._load(prop / LATE_POSITIONS, []))
            if isinstance(r, dict) and r.get("season") == season and r.get("person") and r.get("position")
            and r.get("confidence") == "sourced" and _is_url(r.get("source"))}
    for sq in squads if late else []:
        positions = sq.setdefault("positions", {})
        for pid in sq.get("players") or []:
            row = late.get(((renames or {}).get(pid, pid), sq.get("club")))
            if row is None or pid in HELD.get(season, ()):
                continue
            cur = positions.get(pid) or {"source": fill_squad.SOURCE_PLACEHOLDER}
            if cur.get("position") == row["position"] and cur.get("source") != fill_squad.SOURCE_PLACEHOLDER:
                continue
            if apply_pos65.replaceable(cur, row["position"]):
                positions[pid] = {"position": row["position"], "source": row["source"]}
                n["positions"] += 1
    return n


def apply_honours(squads: list, season: str, staging: Path) -> dict:
    """START65-15 (RG-2 fame): carry the season's sourced caps and honours (`proposed/evidence_honours_*.json`, rows
    {person, season, capsTo, honours[{kind,...}], source}) into the rating entry of each named man as
    `evidence {caps, honours}`, so PlayerFame scores him. `capsTo` null writes no `caps` field (never 0 by default). A
    man with no rating entry, or only a generated one, gets his RAT-E1 evidence rating first (R, never invented); a man
    with neither goes to the squad's `fame` table (caps and honours only) and is listed under `skipped`, a man in no squad of the pack under `absent`. The row's
    source links are appended to the entry's source. Never adds a man to a squad."""
    import ratings_from_evidence as rfe
    prop = staging / "proposed"
    # H-02a: one row per man, the files merged (rfe.fame_rows: first caps in file order, one medal once), so a man in two
    # files (RP-41 and H-02a) keeps every honour instead of the last file's list
    rows = [{"person": pid, "capsTo": f.get("caps"), "honours": f.get("honours") or [], "source": f.get("source") or []}
            for (pid, s), f in sorted(rfe.fame_rows(prop).items()) if s == season]
    rated = {(r["person"], r.get("club")): r for r in rfe._rows(rfe._load(prop / rfe.OUT_NAME, []))
             if isinstance(r, dict) and r.get("season") == season and r.get("R") is not None}
    facts = {(r.get("person"), r.get("club")): r for r in rfe.merged_evidence(prop) if r.get("season") == season}
    merged = staging_mod.merged_ids(staging)
    _follow_merges(rated, merged)
    _follow_merges(facts, merged)
    out = {"wired": 0, "skipped": [], "absent": []}
    for row in rows:
        pid = merged.get(row["person"], row["person"])
        placed = [sq for sq in squads if pid in (sq.get("players") or [])]
        if not placed:
            out["absent"].append(pid)
            continue
        for sq in placed:
            ratings = sq.get("ratings") or {}
            entry = ratings.get(pid)
            rr = rated.get((pid, sq.get("club")))
            if rr and (entry is None or str(entry.get("source", "")).startswith("generated")):
                links = [e for e in rr.get("evidence") or [] if _is_url(e)]
                entry = {"R": rr["R"], "confidence": rr["confidence"], "roles": list(rr.get("roles") or []),
                         "source": f"RAT-E1 ratings from evidence ({rr.get('method', 'RATINGS_FROM_EVIDENCE')}): "
                                   + ", ".join(links or rr.get("evidence") or [])}
                ev = facts.get((pid, sq.get("club"))) or {}
                counted = {k: ev[k] for k in ("leagueApps", "leagueGoals", "cupApps")
                           if isinstance(ev.get(k), int) and not isinstance(ev.get(k), bool)}
                if ev.get("captain") is True:
                    counted["captain"] = True
                entry["evidence"] = counted
                ratings[pid] = entry
                sq["ratings"] = ratings
            if entry is not None:
                target = entry.setdefault("evidence", {})
            else:  # no rating to attach to, none invented: the `fame` table sets reputation only
                out["skipped"].append(pid)
                target = sq.setdefault("fame", {}).setdefault(pid, {})
            caps = row.get("capsTo")
            if isinstance(caps, int) and not isinstance(caps, bool):
                target["caps"] = caps
            kinds = [h["kind"] for h in row.get("honours") or [] if isinstance(h, dict) and h.get("kind")]
            if kinds:
                target["honours"] = kinds
            links = [x for x in row.get("source") or [] if _is_url(x)]
            note = "RG-2 caps/honours: " + ", ".join(links)
            holder = entry if entry is not None else target
            if links and note not in holder.get("source", ""):
                holder["source"] = (holder.get("source", "") + "; " + note).lstrip("; ")
            out["wired"] += 1
    return out


# POS-91: men whose staged id and source disagree on the birth year (R-866 ties on exact name and club only): their
# evidence stays staged until the tie is checked
HELD = {"1891-92": ("joe-lofthouse-1864", "george-haworth-1863", "john-mclellan-1863", "james-tattersall-1864",
                    "john-stevenson-1862")}


def carry_unowned(season_rec: dict, prev: dict | None) -> set:
    """SCO-CUP2: a rebuilt follow-on pack keeps what staging does not own. An edition of a competition that has no
    edition in the staged season (the Scottish Cup, added by hand to the pack), and the cups a country calendar lists
    for a competition the staged calendar does not list, carry over from the pack's previous season.json. Returns the
    ids of the carried editions (FIX-OLDPACKS: they bring in no staged squad the pack did not hold)."""
    if not isinstance(prev, dict):
        return set()
    staged = {e.get("competition") for e in season_rec.get("editions") or []}
    carried = set()
    for e in prev.get("editions") or []:
        if e.get("competition") not in staged:
            season_rec.setdefault("editions", []).append(e)
            carried.add(e.get("id"))
    # START65-07: an edition the pack holds with a wider field than staging (FA Cup 1965-66: round 1 and 2 clubs, C2-18)
    # keeps that field
    held = {e.get("id"): e for e in prev.get("editions") or []}
    for e in season_rec.get("editions") or []:
        old = held.get(e.get("id")) or {}
        new_ = list(e.get("participants") or [])
        if set(new_) < set(old.get("participants") or []):
            e["participants"] = list(old["participants"])
        elif old.get("participants") and set(old["participants"]) - set(new_):
            # PROMO-CAMB-HER: staging gained a club the held field lacks (a non-League club the data needs): keep the held
            # field and add it, instead of dropping the wider field
            e["participants"] = list(old["participants"]) + [c for c in new_ if c not in old["participants"]]
    for pc in prev.get("countryCalendars") or []:
        for sc in season_rec.get("countryCalendars") or []:
            if sc.get("country") != pc.get("country"):
                continue
            have = {c.get("competition") for c in sc.get("cups") or []}
            extra = [c for c in pc.get("cups") or [] if c.get("competition") not in have]
            if extra:
                sc["cups"] = (sc.get("cups") or []) + extra
                if pc.get("notes"):
                    sc["notes"] = pc["notes"]
    return carried


# ARG65-04: a start season's club setup (director tecnico, comision president, balance in the country's money, wage
# bill, socios) by season, from staging/proposed
SETUP_FILES = {"1965": ["club_setup_ARG65-03.json", "club_setup_ER66-06c.json", "club_setup_ARG67-19.json",
                        "club_setup_ARG67-17.json"],
               "1967": ["club_setup_ARG67-08.json", "club_setup_ER66-06c.json", "club_setup_ARG67-19.json",
                        "club_setup_ARG67-17.json", "club_setup_ARG67-PRES.json"],  # ARG67-08, ARG67-17, ARG67-PRES-A (sourced presidents, last)
               # START65-07: managers + chairmen (START65-04) and money in pounds (START65-06), merged by club
               "1965-66": ["club_setup_START65-04.json", "club_setup_START65-06.json"]}
SETUP_FIELDS = ("currency", "balance", "wageBill", "subscriptions", "leagueCrowdAverage", "foreignGuarantee", "socios")  # ECO65-PH2: members' money
# ER66-06c: proposed files whose clubs join a start season's world in no league, with a squad (generated men) and a
# ground: the Argentine Nacional's interior clubs of 1967-72 (ArgentineSplitYear.INTERIOR), money from the same rows
WORLD_FILES = {"1965": ["club_setup_ER66-06c.json", "club_setup_ARG67-19.json", "club_setup_ARG67-17.json"],
               "1967": ["club_setup_ER66-06c.json", "club_setup_ARG67-19.json", "club_setup_ARG67-17.json"]}  # ARG67-08, ARG67-17
# ARG67-19: a competition the pack always carries although no staged edition names it (the Copa Argentina of 1969-70:
# its editions are played in the game, never data editions, D17)
WORLD_COMPETITIONS = {"1965": ["copa-argentina"], "1967": ["copa-argentina"]}
WORLD_SQUAD = 20  # the season-1965 pack's squadTarget (every Argentine squad 20+ men)


def setup_money_note(row: dict) -> str:
    """The squad note of a club setup row's money. ECO65-ANCHOR: a row that names where its balance and wage bill come
    from (START65-06 `balanceSource` / `wageBillSource`) says so per figure: a sourced figure is `sourced`, an anchored
    estimate names its anchor; a row without them keeps the ARG65-04 line (both generated placeholders)."""
    cur = row.get("currency", "gbp")
    bs, ws = row.get("balanceSource"), row.get("wageBillSource")

    def one(label, value, src):
        if src.get("kind") == "sourced":
            return f"{label} {value} {cur} is sourced ({src.get('note') or ', '.join(src.get('sources') or [])})"
        return f"{label} {value} {cur} is a placeholder (D30): {src.get('note') or 'generated'}"
    ss = row.get("subscriptionsSource")
    members = (f"; {one('members money', row['subscriptions'], ss)}"
               if isinstance(ss, dict) and row.get("subscriptions") is not None else "")  # ECO65-PH2
    fs = row.get("foreignGuaranteeSource")  # ECO65-PH3: shillings, one() prints pounds
    if isinstance(fs, dict) and row.get("foreignGuarantee") is not None:
        pounds = row["foreignGuarantee"] / 20
        members += (f"; foreign visitor's friendly guarantee {pounds:g} gbp is "
                    + ("sourced" if fs.get("kind") == "sourced" else "a placeholder (D30)") + f" ({fs.get('note')})")
    if not (isinstance(bs, dict) and isinstance(ws, dict) and (bs.get("note") or ws.get("note") or "sourced" in (bs.get("kind"), ws.get("kind")))):
        if members:
            return (f"ARG65-04: balance {row['balance']} {cur} and the two posts are generated placeholders (D30) unless the "
                    f"post is sourced (RP-17a){members}.")
        return (f"ARG65-04: balance {row['balance']} {cur} and the two posts are generated placeholders (D30) unless the "
                f"post is sourced (RP-17a).")
    return (f"ECO65-ANCHOR: {one('balance', row['balance'], bs)}; {one('wage bill', row['wageBill'], ws)}{members}. The two "
            f"posts are generated placeholders (D30) unless the post is sourced (RP-17a).")
FA_CUP_SOURCE = "docs/data/staging/proposed/formats_C2-18R.json"
# FIX-PACK65-BUILD: the --country each shipped country start pack is built with (test_built_files_match_builder.PACKS)
START_COUNTRIES = {"1965-66": "england,scotland", "1965": "argentina", "1967": "argentina"}
MANIFEST_EXTRA = {"1965-66": {
    "level": "L1", "squadTarget": 20,
    "sources": ["https://en.wikipedia.org/wiki/1965%E2%80%9366_Football_League",
                "https://en.wikipedia.org/wiki/1965%E2%80%9366_Scottish_Football_League"],
    "notes": ("START65-07 (START_1965): England and Scotland 1965-66, 129 clubs in 6 divisions (Football League 22 + 22 + "
              "24 + 24, Scottish League 18 + 19), every squad 20+ men (sourced men first, banded generated fillers D65), "
              "manager and chairman per club (sourced where a source says so, else generated placeholders, D30), balance "
              "and wage bill in pounds (placeholders, D30); FA Cup, League Cup, Charity Shield, Scottish Cup and Scottish "
              "League Cup editions; the real 1965-66 results are reference data only (D17). Listed on New Game since "
              "START65-UNHIDE (the START65-14 + TAC65-04 gate, producer Q4 A)."),
}, "1965": {
    "level": "L1", "squadTarget": 20,
    "sources": ["https://www.rsssf.org/tablesa/arg65.html",
                "https://es.wikipedia.org/wiki/Campeonato_de_Primera_Divisi%C3%B3n_1965_(Argentina)"],
    "notes": ("ARG65-04 (START_1965): 80 clubs of the AFA pyramid, Primera A 18 + B 23 + C 18 + D 21, every squad 20+ "
              "men (sourced men first, banded generated fillers D65, ARG65-02: L2 for the Primera A gaps, L1 for B, C "
              "and D, so the pack is L1); calendar-year season; director tecnico and comision president per club "
              "(7 sourced RP-17a, the rest generated placeholders); balance, wage bill and socios in m$n (ars-mn), "
              "placeholders (D30). Listed on New Game since ARG65-09 (first kick-off, instant + ECS)."),
}, "1967": {
    "level": "L1", "squadTarget": 20,
    "sources": ["https://www.rsssf.org/tablesa/arg67.html",
                "https://es.wikipedia.org/wiki/Campeonato_Metropolitano_1967_(Argentina)"],
    "notes": ("ARG67-08 (D85, ARGENTINA_1967): the 1967 start, Primera A 22 (the Metropolitano's two zones) + B 21 + C 17 + D 22 "
              "of the AFA pyramid, the 1965 pack's clubs and grounds carried (a club new since 1965 comes from staging), the "
              "interior clubs of the Nacional in the world, in no league; the regional leagues of 1967 as names-only editions; "
              "every squad 20+ men (ARG67-08c: 29 Primera and regional clubs carry every man printed in their 1967 AFA line-ups, each a new "
              "sourced record under the identity rule; the other clubs keep carried and generated men, D65), director tecnico and "
              "comision president generated per club, money in m$n carried from the 1965 pack as placeholders (D30). The "
              "calendar opens on the Metropolitano's printed day, 3 March 1967; the Nacional follows on 8 September."),
}}


def narrow_to_country(season_rec: dict, country, squads: list, comps: dict) -> list:
    """ARG65-04: keep one country's editions, calendars and tiers in a staged season that lists several (the 1965
    shell holds the whole continent); returns the squads of the clubs those editions name."""
    countries = [country] if isinstance(country, str) else list(country)  # START65-07: "england,scotland"
    keep = [ed for ed in season_rec.get("editions", [])
            if (comps.get(str(ed.get("competition"))) or {}).get("country") in countries]
    season_rec["editions"] = keep
    season_rec["countries"] = countries
    season_rec["countryCalendars"] = [c for c in season_rec.get("countryCalendars", []) if c.get("country") in countries]
    if isinstance(season_rec.get("countryTiers"), dict):
        season_rec["countryTiers"] = {k: v for k, v in season_rec["countryTiers"].items() if k in countries}
    clubs = {c for ed in keep for c in ed.get("participants") or []}
    return [sq for sq in squads if sq["club"] in clubs]


def placeholder_capacity(held: dict | None, season: str, league_ground: bool, ground_id: str = "") -> int:
    """The generated capacity of a ground no source gives one (D67). FIX-OLDPACKS (D31): the pack's last placeholder
    stays (`held`, the ground as the last build wrote it): a rebuild of 1890-91 redrew the moved-in 1892-93 League copy's
    10,000 at Hyde Road to 3,000. A ground new to the pack: a calendar-year season's small amateur ground (PACK-AR93,
    seeded by ground), else the League or the other placeholder."""
    if (held or {}).get("capacity") is not None:
        return held["capacity"]
    if is_calendar(season):
        return gen_fill.capacity_for(ground_id, season, size="small")[0]
    return LEAGUE_CAPACITY if league_ground else OTHER_CAPACITY


def follow_on_needs(squads: list, season_rec: dict, sdir: Path) -> dict:
    """PACK-90: the needs of a follow-on pack's kept squad rows, its season and the staged history. FIX-FALKIRK (D31):
    the season as the pack ships it (`season_rec`), not the staged file: a carried edition (SCO-CUP2's hand-added
    Scottish Cup in 1891-92) names clubs the pack holds (Falkirk, moved in from season-1905-06). Read from staging they
    were needed by nothing, so the rebuild dropped the record and 62 references in other packs broke."""
    with __import__("tempfile").TemporaryDirectory() as tmp:
        _write(Path(tmp) / "squads.json", squads)
        _write(Path(tmp) / "season.json", season_rec)
        if (sdir / "history.json").exists():
            shutil.copy(sdir / "history.json", Path(tmp) / "history.json")
        return promote_season._needs(Path(tmp))


def keep_held_countries(rec: dict, held, comps: dict, clubs: dict | None = None) -> set:
    """FIX-OLDPACKS (D31): a default rebuild (no --country) keeps the countries the pack's season held; a country staging
    added later (R-834's Mexico league in 1903-04..1919-20) enters only by an explicit --country, never silently. Drops
    that country's editions, calendars and tiers from `rec` (in place); returns the clubs only the dropped editions
    named (their staged squads stay out). An edition's country is its competition's, else its clubs' (the staged Mexican
    league record names no country)."""
    held = [c for c in held or [] if isinstance(c, str)]
    if not held or not set(rec.get("countries") or []) - set(held):
        return set()
    keep, drop = [], []
    for ed in rec.get("editions", []):
        country = (comps.get(str(ed.get("competition"))) or {}).get("country")
        if country is None:
            found = {(clubs or {}).get(c, {}).get("country") for c in ed.get("participants") or []} - {None}
            country = None if not found or found & set(held) else sorted(found)[0]
        (keep if country is None or country in held else drop).append(ed)
    rec["editions"] = keep
    rec["countries"] = [c for c in rec.get("countries") or [] if c in held]
    if "countryCalendars" in rec:
        rec["countryCalendars"] = [c for c in rec["countryCalendars"] if c.get("country") in held]
        if not rec["countryCalendars"]:
            rec.pop("countryCalendars")
    if isinstance(rec.get("countryTiers"), dict):
        rec["countryTiers"] = {k: v for k, v in rec["countryTiers"].items() if k in held}
    gone_src = {s for ed in drop for s in ed.get("sources") or []} - {s for ed in keep for s in ed.get("sources") or []}
    if gone_src and isinstance(rec.get("sources"), list):
        rec["sources"] = [s for s in rec["sources"] if s not in gone_src]
    kept = {c for ed in keep for c in ed.get("participants") or []}
    return {c for ed in drop for c in ed.get("participants") or []} - kept


def next_calendar_season(season: str, staging: Path, countries: list, comps: dict) -> dict | None:
    """ARG65-07b: the next calendar year's staged season (1966 after 1965), narrowed to the pack's country, for a career
    that rolls into it: its `countryCalendars` (the second season's opening day: Argentina 6 March 1966) and its editions
    (the roll call's reference: Primera D 1966 takes two new affiliates). Rules and reference only: no squads, no results
    (a later season's start state and real results are never read, D17). None when the year has no staged season."""
    if not is_calendar(season):  # REBUILD65: a split season (1965-66) has no next calendar year to parse
        return None
    path = staging / "seasons" / str(int(season) + 1) / "season.json"
    if not path.exists():
        return None
    rec = _read(path)
    rec["countries"] = list(countries)
    rec["countryCalendars"] = [c for c in rec.get("countryCalendars", []) if c.get("country") in countries]
    if not rec["countryCalendars"]:  # ARG67-08: a year with no calendar for the pack's country (1968 for Argentina) is not carried
        return None
    rec["editions"] = [ed for ed in rec.get("editions", [])
                       if (comps.get(str(ed.get("competition"))) or {}).get("country") in countries]
    if isinstance(rec.get("countryTiers"), dict):
        rec["countryTiers"] = {k: v for k, v in rec["countryTiers"].items() if k in countries}
    rec["name"] = f"{int(season) + 1} ({', '.join(c.replace('-', ' ').title() for c in countries)})"
    rec["description"] = (f"The {rec['id']} season in {', '.join(countries)}, the year after the {season} start (ARG65-07b): "
                          f"its calendar and editions are the rules and reference a career that rolls into it uses; no "
                          f"squads, and real results are never read (D17).")
    return rec


# FOLD65: the files this builder writes into a pack; any other file the old pack.json lists (a hand-added file such as
# CONT-16a's qualification.json) is carried over byte for byte with its manifest entry, never lost on a rebuild
BUILT_FILE = re.compile(r"^(?:(?:clubs|grounds|people|competitions|ids|pack|aliases)\.json"
                        r"|text/[^/]+/history\.json"
                        r"|seasons/[^/]+/(?:season|history|squads|results|contracts|economy)\.json"
                        r"|era/events\.json|economy/money_events\.json)$")


# FOLD65: staging writes `-1865` into the id (and `1865` into born) of a man whose birth no source printed (the staging
# placeholder year). promote_season renames those at promotion; a start pack of a later era must too, or a 1965 pack ships
# `don-weston-1865` born 1865. From this year on a born-1865 man cannot be in a squad, so the year is always the placeholder.
PLACEHOLDER_ERA = 1925


def placeholder_people(people: list, season: str, prev_aliases: dict, taken: set, staff: set = frozenset()) -> dict:
    """old id -> new id for the pack's `-1865` placeholder ids (FOLD65): the sourced birth year where staging has one
    (`stem-1936`), else `stem-u` (promote_season's rule). An id renamed by an earlier build keeps its new id (the pack's
    aliases.json), so a rebuild never renames twice. A placeholder `born` gets a generated date (gen_fill.birth_for,
    seeded by the old id), confidence `placeholder` and a note; a `staff` man (a club's director tecnico or president)
    is drawn from gen_fill.STAFF_AGES, not the player band (FIX-DATA-1210)."""
    if not re.match(r"\d{4}", season) or int(season[:4]) < PLACEHOLDER_ERA:
        return {}
    olds = [r["id"] for r in people if promote_season.PLACEHOLDER_ID.match(r["id"])]
    out = {o: prev_aliases[o] for o in olds if o in prev_aliases}
    taken = set(taken) | set(out.values())
    out.update(promote_season._plan_renames({r["id"]: r for r in people}, [o for o in olds if o not in out], taken))
    for r in people:
        if r.get("possibleSameAs"):  # ARG67-COACH: a staging hint, not a pack field; kept as words, never as a link
            same = r.pop("possibleSameAs")
            same = " or ".join(same) if isinstance(same, list) else same  # COACH2/3 rows may name several men
            r["notes"] = (str(r.get("notes") or "") + f" Possibly the same man as {same} "
                          f"(not linked: no source prints the link).").strip()
        if str(r.get("born") or "")[:4] == "1865":
            r["born"] = gen_fill.birth_for({**r, "born": "1865"}, season,
                                           gen_fill.STAFF_AGES if r["id"] in staff else (gen_fill.MIN_AGE, gen_fill.MAX_AGE))
            r["confidence"] = "placeholder"
            r["notes"] = (str(r.get("notes") or "") + f" FOLD65: no source prints his birth; date generated for {season} "
                          f"(placeholder, D30), id renamed from the staging placeholder {r['id']}.").strip()
    return out


def rename_in_files(out: Path, files: list, renames: dict) -> None:
    """Replace each old id by its new id as a whole JSON string in the pack's written files."""
    if not renames:
        return
    pat = re.compile('"(' + "|".join(re.escape(o) for o in sorted(renames, key=len, reverse=True)) + ')"')
    for rel in files:
        f = out / rel
        if f.suffix == ".json" and f.is_file():
            t = f.read_text(encoding="utf-8")
            n = pat.sub(lambda m: '"' + renames[m.group(1)] + '"', t)
            if n != t:
                f.write_text(n, encoding="utf-8", newline="\n")


HAND_FIELD_FILES = re.compile(r"^(grounds|clubs|competitions)\.json$|^seasons/[^/]+/season\.json$")


def hand_fields(out: Path) -> dict:
    """FIX-BUILD-HANDFIELDS (D31): rel -> parsed JSON of the pack files the builder writes AND people edit by hand
    (grounds, clubs, competitions, season records), read before the folder is rebuilt."""
    if not out.exists():
        return {}
    return {rel: data for q in out.rglob("*.json")
            if HAND_FIELD_FILES.match(rel := q.relative_to(out).as_posix()) and (data := _read(q)) is not None}


def keep_hand_fields(new, old):
    """The built data with the old file's keys the builder does not produce put back: per record id in a list (by
    position when the records have no id and the list kept its length), per key in an object (nested too), in the old
    file's key order, new keys after. The builder's values win on overlap."""
    if isinstance(new, dict) and isinstance(old, dict):
        merged = {k: keep_hand_fields(new[k], old[k]) if k in new else old[k] for k in old}
        return {**merged, **{k: v for k, v in new.items() if k not in old}}
    if isinstance(new, list) and isinstance(old, list):
        if all(isinstance(r, dict) and r.get("id") for r in new):
            olds = {r["id"]: r for r in old if isinstance(r, dict) and r.get("id")}
            return [keep_hand_fields(r, olds[r["id"]]) if r["id"] in olds else r for r in new]
        if len(new) == len(old):
            return [keep_hand_fields(n, o) for n, o in zip(new, old)]
    return new


def carried_files(out: Path) -> dict:
    """rel -> bytes: the files the pack's current pack.json lists that this builder does not make."""
    manifest = _read(out / "pack.json") or {}
    return {rel: (out / rel).read_bytes() for rel in manifest.get("files") or []
            if not BUILT_FILE.match(rel) and (out / rel).is_file()}


def pack_squad_floor(manifest: dict | None) -> int:
    """FIX-SQUADTARGET: the pack.json `squadTarget` a rebuild keeps every squad at (0 when the pack sets none)."""
    return gen_fill.squad_target(manifest) if (manifest or {}).get("squadTarget") else 0


def build(season: str, pack: str, root: Path, staging: Path, follow_on: bool = False,
          evidence: bool | None = None, only_country: str | None = None, history: bool = True) -> dict:
    """`follow_on` (PACK-90, D61 L1): a season a running career enters, not a New Game start: no `startSeasons`, no
    generated men, balances or free agents (a later season's start state is never read, D17); its rules (calendar,
    bands, money), squads (newcomers), editions and history. A record it needs that a later pack holds moves here."""
    sdir = staging / "seasons" / season
    if not (sdir / "season.json").exists():
        raise SystemExit(f"no staged season `{season}`")
    out = root / pack
    if not follow_on and was_follow_on(out):  # RAT90-DATA guard: a start-mode rebuild would regenerate squads and lose carried records
        raise SystemExit(f"refusing a start-mode rebuild of `{pack}`: its manifest says it is a follow-on season. "
                         f"Rebuild it with `--follow-on` (main() passes it by itself), e.g. "
                         f"`build_start_pack.py --season {season} --pack {pack} --follow-on --evidence`.")
    # PACK-98: a start pack that gains an edition naming a club a later pack holds takes the record over, like a follow-on
    extend_start = not follow_on  # FIX-BUILD-STABLE: a country start pack too (Argentina 1893 takes the 1894 entrant St Andrew's over from season-1891)
    kept_ids = _read(out / "ids.json")
    old_manifest = _read(out / "pack.json") or {}  # ARG-PLAY-8b: its hand-written D61 fields survive the rebuild
    prev_generated = {r["id"].lower() for r in _read(out / "people.json") or []  # REBUILD65: the pack's own fillers
                      if isinstance(r, dict) and r.get("id") and r.get("generated")}
    # PROMO-91 (D31): a rebuilt follow-on pack keeps the records it already held (moved in from a later pack on its first
    # build, PACK-90): they are no longer in the later pack, so without this a rebuild lost them (Burton Swifts, Bury)
    prev, prev_text = {}, {}
    held_own = {kind: {r["id"]: r for r in _read(out / fname) or [] if isinstance(r, dict) and r.get("id")}
                for kind, fname in promote_season.KIND_FILE.items() if kind != "person"}  # FIX-BUILD-STABLE
    keep_prev = follow_on or bool(only_country)  # START65-07: a rebuilt country start pack keeps its held records too
    prev_hist = _read(out / "seasons" / season / "history.json") if keep_prev else None
    # ER66-06c (FIX-POOL-1865): the competitions the pack held last build, whatever the flags
    held_comps = {r.get("id") for r in _read(out / "competitions.json") or [] if isinstance(r, dict)} \
        if out.exists() else set()
    prev_results = _read(out / "seasons" / season / "results.json") if keep_prev else None
    if keep_prev and out.exists():
        for kind, fname in promote_season.KIND_FILE.items():
            for r in _read(out / fname) or []:
                if isinstance(r, dict) and r.get("id"):
                    prev.setdefault(kind, {})[r["id"]] = r
        for tf in sorted((out / "text").glob("*/history.json")) if (out / "text").is_dir() else []:
            prev_text[tf.parent.name] = _read(tf) or {}
    prev_squads = _read(out / "seasons" / season / "squads.json") or []
    # FIX-BUILD-CHURN: the last build's people and free men, read before the pack folder is rebuilt
    prev_people = {r["id"].lower(): r for r in _read(out / "people.json") or [] if isinstance(r, dict) and r.get("id")}
    prev_grounds = {r["id"]: r for r in _read(out / "grounds.json") or [] if isinstance(r, dict) and r.get("id")}
    prev_free_ids = (_read(out / "seasons" / season / "season.json") or {}).get("freeAgents") or []
    prev_season = _read(out / "seasons" / season / "season.json") if keep_prev else None
    held_countries = None if only_country else (_read(out / "seasons" / season / "season.json") or {}).get("countries")
    held_hist_countries = {}  # FIX-OLDPACKS: each held history season keeps its own countries (1915-19 Scotland, Ireland)
    if held_countries and (out / "seasons").is_dir():
        for d_ in (out / "seasons").iterdir():
            held_hist_countries[d_.name] = (_read(d_ / "season.json") or {}).get("countries") or held_countries
    country_comps, country_clubs = {}, {}
    if held_countries:
        for p_ in [staging] + [q for q in root.iterdir() if q.is_dir()]:
            country_comps.update({r["id"]: r for r in _read(p_ / "competitions.json") or []
                                  if isinstance(r, dict) and r.get("id")})
            country_clubs.update({r["id"]: r for r in _read(p_ / "clubs.json") or []
                                  if isinstance(r, dict) and r.get("id")})
    carried = carried_files(out) if out.exists() else {}
    prev_hand = hand_fields(out)
    logged = rename_log_aliases(staging.parent / "renames", pack)  # FIX-GEN-ALIAS: the rename logs, an input; never the old aliases.json
    if out.exists():
        shutil.rmtree(out)
    core = root / "core"
    season_rec = _read(sdir / "season.json")
    season_rec["description"] = (f"The {season} season: a career may start here (START-89). Its League members, "
                                 f"squads and money are the start state; the seasons before it are history.")
    if follow_on:
        season_rec["description"] = (f"The {season} season, a follow-on season (PACK-90, D61 L1): a career that "
                                     f"reaches it plays it by its rules (calendar, wage bands, money, cup format); "
                                     f"its squads bring the men first recorded that season, its editions and real "
                                     f"results are reference (D17).")
    squads = _read(sdir / "squads.json") or []
    history = _read(sdir / "history.json")
    setup = {}
    world_squad = {}  # ER66-06c: club -> the squad a world club is filled to
    next_rec = None
    if only_country:
        ccomps = {r["id"]: r for r in _read(staging / "competitions.json") or [] if isinstance(r, dict) and r.get("id")}
        for p_ in earlier_packs(root, pack) + [core]:
            ccomps.update({r["id"]: r for r in _read(p_ / "competitions.json") or [] if isinstance(r, dict) and r.get("id")})
        all_squads = squads
        squads = narrow_to_country(season_rec, only_country.split(","), squads, ccomps)
        next_rec = next_calendar_season(season, staging, only_country.split(","), ccomps)
        if next_rec is not None:  # ARG65-07b: the next year's entrants (no 1965 edition lists them) are in the world, in no league
            entrants = {c for ed in next_rec["editions"] for c in ed.get("participants") or []}
            have_rows = {sq["club"] for sq in squads}
            squads += [sq for sq in all_squads if sq["club"] in entrants and sq["club"] not in have_rows]
        for fname in WORLD_FILES.get(season, []):  # ER66-06c: clubs in the world, in no league (the Nacional's interior)
            have_rows = {sq["club"] for sq in squads}
            for r in _read(staging / "proposed" / fname) or []:
                world_squad[r["club"]] = WORLD_SQUAD
                if r["club"] not in have_rows:
                    row_ = next((sq for sq in all_squads if sq["club"] == r["club"]), None)
                    squads.append(row_ or {"club": r["club"], "players": [],
                                           "notes": "ER66-06c: no sourced squad; generated men (D65)."})
                    have_rows.add(r["club"])
        for fname in SETUP_FILES.get(season, []):  # one row per club, the files' fields merged
            if (staging / "proposed" / fname).exists():
                for r in _read(staging / "proposed" / fname):
                    row = setup.setdefault(r["club"], {})
                    row.update({k: v for k, v in r.items() if k not in ("notes", "sources", "confidence", "generated")})

    if is_calendar(season):  # PACK-AR93: a calendar-year season, named for its country ("Argentina 1893")
        country = str((season_rec.get("countries") or ["argentina"])[0]).replace("-", " ").title()
        season_rec["name"] = f"{country} {season}"
        season_rec["description"] = (f"The {season} season in {country}, January to December: a career may start "
                                     f"here (PACK-AR93). Its league members, squads and money are the start state.")
    for ed in season_rec.get("editions", []):  # START65-07: the FA Cup qualifying rounds are sourced (C2-18R)
        fmt = ed.get("format")
        if ed.get("id") == "fa-cup-1965-66" and isinstance(fmt, dict):
            fmt["sources"] = list(dict.fromkeys(list(fmt.get("sources") or []) + [FA_CUP_SOURCE]))
            fmt["notes"] = ("Format sourced by C2-18R (" + FA_CUP_SOURCE + "): qualifying rounds Q1-Q4 on 4 Sep, 18 Sep, "
                            "2 Oct and 16 Oct 1965; the 44 Division 1 and 2 clubs enter at round 3, the 48 Division 3 "
                            "and 4 clubs at round 1 (START65-07). FA-QUAL65 (D78): the four qualifying rounds are played in "
                            "the background on those days (`qualifyingDays`), 32 non-League clubs come through into round 1 "
                            "proper (80 clubs); the qualifying field is generated (`qualifyingEntry`, placeholder, D30).")
    if only_country and is_calendar(season):  # ARG65-04: the card reads "1965 (Argentina)" (START_1965 section 2)
        season_rec["name"] = f"{season} ({country})"
    carried_eds = carry_unowned(season_rec, prev_season)
    left_out = keep_held_countries(season_rec, held_countries, country_comps, country_clubs)
    if left_out:
        squads = [sq for sq in squads if sq.get("club") not in left_out]
        print(f"note: staged countries not in the pack left out (--country to add them): {len(left_out)} clubs")
    start = datetime.date.fromisoformat(season_rec["start"][:10])
    # records the season needs that no other loaded pack has, from staging (promote_season's rule)
    have = {k: set() for k in promote_season.KIND_FILE}
    for p in earlier_packs(root, pack):
        for kind, fname in promote_season.KIND_FILE.items():
            have[kind] |= {r.get("id") for r in _read(p / fname) or [] if isinstance(r, dict)}
    # PACK-92: a staged man that dedupe.json merged into a man a loaded pack has takes that pack's id (one man, one id)
    keep = keep_ids(staging, have["person"])
    squads = [_remap_squad(sq, keep) for sq in squads]
    need = promote_season._needs(sdir)
    if only_country:  # ARG65-04: the needs of the narrowed season, not of the whole staged one
        with __import__("tempfile").TemporaryDirectory() as tmp:
            _write(Path(tmp) / "squads.json", squads)
            _write(Path(tmp) / "season.json", season_rec)
            need = promote_season._needs(Path(tmp))
    elif left_out:  # FIX-OLDPACKS: the needs of the season without the left-out countries
        with __import__("tempfile").TemporaryDirectory() as tmp:
            _write(Path(tmp) / "squads.json", squads)
            _write(Path(tmp) / "season.json", season_rec)
            if (sdir / "history.json").exists():
                shutil.copy(sdir / "history.json", Path(tmp) / "history.json")
            need = promote_season._needs(Path(tmp))
    later = {}  # PACK-90: kind -> id -> (pack, record) of the records later packs hold
    if not follow_on:
        for kind, recs in prev.items():  # START65-07: a record the pack held and staging lacks stays
            for rid, r in recs.items():
                later.setdefault(kind, {}).setdefault(rid, (out, r))
    if extend_start:
        for p in later_packs(root, pack):  # PACK-98: what a later pack holds moves here when this start pack's editions name it
            for kind, fname in promote_season.KIND_FILE.items():
                for r in _read(p / fname) or []:
                    if isinstance(r, dict) and r.get("id"):
                        later.setdefault(kind, {}).setdefault(r["id"], (p, r))
    if follow_on:
        for p in later_packs(root, pack):
            for kind, fname in promote_season.KIND_FILE.items():
                for r in _read(p / fname) or []:
                    if isinstance(r, dict) and r.get("id"):
                        later.setdefault(kind, {}).setdefault(r["id"], (p, r))
        staged_clubs = {r["id"]: r for r in _read(staging / "clubs.json") or [] if isinstance(r, dict) and r.get("id")}
        for kind, recs in prev.items():  # PROMO-91: what the pack held counts as held by a later pack (it stays here)
            for rid, r in recs.items():
                later.setdefault(kind, {}).setdefault(rid, (out, r))
        dropped = sorted({sq["club"] for sq in squads})
        # FIX-OLDPACKS (D31): on a rebuild the rows the pack held stay, but neither a hand-carried edition (SCO-CUP2's
        # Scottish Cup in 1890-91) nor a club an earlier pack came to hold later (PACK-89 moved the Scottish clubs into
        # core) pulls in a new staged row: R-29/R-38's cap-list rows for Moffat and Mossend Swifts name Hearts men (two
        # squads, no moves). Staged editions and later-pack clubs still bring theirs.
        held_rows = {sq.get("club") for sq in prev_squads}
        squads = follow_squads(squads, [e for e in season_rec.get("editions", []) if e.get("id") not in carried_eds],
                               held_rows if prev_squads else have["club"],
                               {k: v[1] for k, v in later.get("club", {}).items()}, staged_clubs)
        dropped = sorted(set(dropped) - {sq["club"] for sq in squads})
        if dropped:
            print(f"note: squads left in staging (no loaded club, no edition): {', '.join(dropped)}")
        need = follow_on_needs(squads, season_rec, sdir)
    need["person"] = {keep.get(r, r) for r in need["person"]}
    for row in setup.values():  # ARG65-04: the director tecnico and the comision president are people of the pack
        # CLUB-NOMGR: a secretary-run club (`managerPost` "secretary") has no manager man in the pack
        need["person"].update(row[k] for k in ("manager", "president", "chairman")
                              if row.get(k) and not (k == "manager" and row.get("managerPost") == "secretary"))
    # VERIFY-STAFF65: the men of the pack's hand-added dated staff changes (staff/anchors.json, STAFF-ANCHOR, carried over
    # byte for byte) stay people of the pack
    for a in json.loads(carried.get("staff/anchors.json", b"[]").decode("utf-8")):
        need["person"].update(a[k] for k in ("outgoing", "incoming") if isinstance(a, dict) and a.get(k))
    # ER66-06c (FIX-POOL-1865, D31): a staged competition the pack already held stays in it (season-1893's Argentine
    # levels 2-4 and the 1967 Metropolitano and Nacional are no 1893 edition's competition; a rebuild dropped them)
    staged_comps = {r.get("id") for r in _read(staging / "competitions.json") or [] if isinstance(r, dict)}
    need["competition"] |= {c for c in held_comps if c in staged_comps}
    # ARG67-07: a division the pack's own pyramids.json names (a regional league with no edition yet) is the pack's too
    for pyr in json.loads(carried.get("pyramids.json", b"[]").decode("utf-8")):
        for lv in pyr.get("levels") or []:
            need["competition"] |= {c for c in lv.get("divisions") or [] if c in staged_comps}
    need["competition"] |= {c for c in WORLD_COMPETITIONS.get(season, []) if c in staged_comps}  # ARG67-19
    # PACK-92: the staged seasons between the last season a loaded pack holds and this one come along as history
    # (season.json without rules, history.json, real results: reference only, D17), so the history screens have no gap
    hist_recs = {}
    for hs in history_seasons(season, root, pack, staging) if history else []:
        hdir = staging / "seasons" / hs
        hrec = _read(hdir / "season.json")
        keep_held_countries(hrec, held_hist_countries.get(hs, held_countries), country_comps, country_clubs)  # FIX-OLDPACKS: no silent new country in history
        hrec["description"] = (f"The {hs} season, history for a career that starts in {season} (PACK-92): its "
                               f"editions and real results are reference only (D17).")
        for k in ("calendar", "scripts"):  # history seasons give no rules: careers keep the calendars they had
            hrec.pop(k, None)
        # PACK-19: a history season brings no new competition (the 1915-19 wartime regional leagues): every loaded
        # competition joins each career's lists, so their editions stay out and their tables live in history.json
        own = have["competition"] | need["competition"]
        hrec["editions"] = [ed for ed in hrec.get("editions", []) if ed.get("competition") in own]
        hist_recs[hs] = (hrec, _read(hdir / "history.json"))
        for ed in hrec.get("editions", []):
            need["competition"].add(ed.get("competition"))
            need["club"].update(ed.get("participants") or [])
        for h in hist_recs[hs][1] or []:
            need["club"].update(h.get("clubs") or [])
    if next_rec is not None:  # ARG65-07b: its editions' clubs and competitions are the pack's
        for ed in next_rec["editions"]:
            need["competition"].add(ed.get("competition"))
            need["club"].update(ed.get("participants") or [])
    results = {s: season_results(s, root, {e["id"] for e in rec.get("editions", [])},
                                 {e["id"]: set(e.get("participants") or []) for e in rec.get("editions", [])})
               for s, rec in [*((hs, r[0]) for hs, r in hist_recs.items()), (season, season_rec)]}
    if prev_results and len(prev_results) > len(results.get(season, [])):  # START65-07: the held reference results stay
        results[season] = prev_results
    for recs in results.values():
        for r in recs:
            need["club"].update((r["home"], r["away"]))
    if not follow_on:
        # FIX-BUILD-STABLE (D31): a numbered club, ground or competition a start pack holds stays although its season does
        # not name it: later packs lean on it (C2-18c put the 1965 Argentine B/C/D, Metropolitano and Nacional
        # competitions in season-1893, the first pack with Argentina's league). One another pack holds is that pack's.
        # People are squad men: a man no squad needs is retired (a filler) or refused (a sourced man) below.
        elsewhere = {k: set() for k in promote_season.KIND_FILE}
        for p_ in root.iterdir():
            if p_.is_dir() and p_.name != pack:
                for kind, fname in promote_season.KIND_FILE.items():
                    elsewhere[kind] |= {r.get("id") for r in _read(p_ / fname) or [] if isinstance(r, dict)}
        for kind, rid in held_to_keep(held_own, kept_ids, elsewhere):
            need.setdefault(kind, set()).add(rid)
            later.setdefault(kind, {}).setdefault(rid, (out, held_own[kind][rid]))  # not staged: stays as held
    added = {k: [] for k in promote_season.KIND_FILE}
    moved = {k: set() for k in promote_season.KIND_FILE}
    missing = []
    for kind, fname in promote_season.KIND_FILE.items():
        staged = {r["id"]: r for r in _read(staging / fname) or [] if isinstance(r, dict) and r.get("id")}
        for rid in sorted(need[kind] - have[kind]):
            if rid in prev.get(kind, {}) and rid in staged:
                # PROMO-91: a record the pack held is refreshed from staging (new research: births, positions)
                rec = dict(staged[rid])
                for f in STRIP:
                    rec.pop(f, None)
                added[kind].append(rec)
                moved[kind].add(rid)
            elif rid in later.get(kind, {}):
                # PACK-90: a later pack's copy moves here as it is (a later start keeps the same record and number)
                added[kind].append(dict(later[kind][rid][1]))
                moved[kind].add(rid)
            elif rid in staged:
                rec = dict(staged[rid])
                for f in STRIP:
                    rec.pop(f, None)
                added[kind].append(rec)
            else:
                missing.append(f"{kind} `{rid}`")
    if missing:
        raise SystemExit(f"{len(missing)} records needed by the season but in neither a pack nor staging "
                         f"(first {min(len(missing), MISSING_SHOWN)}): " + ", ".join(missing[:MISSING_SHOWN]))

    # FA-QUAL65 (D78): the FA Cup qualifying rounds' generated non-League entrants (fixed list: same clubs, same ids)
    if not follow_on:
        comps_ = {r["id"]: r for r in _read(staging / "competitions.json") or [] if isinstance(r, dict) and r.get("id")}
        comps_.update({r["id"]: r for r in _read(core / "competitions.json") or [] if isinstance(r, dict) and r.get("id")})
        names_ = {r.get("name") for r in _read(staging / "clubs.json") or [] if isinstance(r, dict)}
        for p_ in root.iterdir():
            if p_.is_dir():
                names_ |= {r.get("name") for r in _read(p_ / "clubs.json") or []
                           if isinstance(r, dict) and not str(r.get("id", "")).startswith("nl65-")}
        _EXTRA_CLUBS[:] = fa_qualifying.apply(season_rec, league_clubs(season_rec, comps_), names_)
        # FILLER-FLAG: the builder's own generated record wins over a held copy (a new field reaches the pack)
        fresh = {c["id"] for c in _EXTRA_CLUBS}
        added["club"] = [r for r in added["club"] if r["id"] not in fresh] + list(_EXTRA_CLUBS)

    # top up every squad (and every participant without one) to an eleven on the start day
    participants = []
    for ed in season_rec.get("editions", []):
        participants += [c for c in ed.get("participants") or [] if c not in participants]
    names_only = names_only_clubs(season_rec, {**{r["id"]: r for r in _read(staging / "competitions.json") or []
                                                   if isinstance(r, dict) and r.get("id")},
                                               **{r["id"]: r for r in _read(core / "competitions.json") or []
                                                  if isinstance(r, dict) and r.get("id")}}, root, carried)
    for club in participants if not follow_on else []:  # PACK-90: a follow-on season adds no generated men
        if club in names_only:
            continue  # ARG67-07: a regional league club with no sourced squad stays names only (ARG67-04)
        if not any(sq["club"] == club for sq in squads):
            squads.append({"club": club, "players": [], "notes": "START-89: no sourced squad; generated men (D65)."})
    on_start = registered(squads, start)
    taken = other_packs_people(root, pack) | {r["id"] for r in added["person"]}
    taken |= {r.get("id") for r in _read(staging / "people.json") or [] if isinstance(r, dict)}
    taken |= reserved_ids(prev_free_ids, prev_people, prev_generated)
    # REBUILD65: a retired id (this pack's kept registry or any other pack's) is never drawn again for a generated man
    for reg_ in [kept_ids] + [_read(p_ / "ids.json") for p_ in root.iterdir() if p_.is_dir() and p_.name != pack]:
        if isinstance(reg_, dict):
            taken |= set(((reg_.get("retired") or {}).get("person")) or [])
    # START-89b: a club's squad minimum is its contract band's `minimumSquad` (never below an eleven)
    contracts = _read(sdir / "contracts.json")
    if contracts is None:
        contracts = _inherit(core, season, "contracts.json")
    comps = {r["id"]: r for r in _read(staging / "competitions.json") or [] if isinstance(r, dict) and r.get("id")}
    comps.update({r["id"]: r for r in _read(core / "competitions.json") or [] if isinstance(r, dict) and r.get("id")})
    league = league_clubs(season_rec, comps)
    low = thinnest(squads, start, opening_day(season_rec, start))
    squad_floor = gen_fill.squad_target(old_manifest) if "squadTarget" in old_manifest else XI
    generated = []
    names_of = {r["id"]: (r.get("firstName", ""), r.get("lastName", ""))  # FIX-GEN-ALIAS: the names a filler must stay clear of
                for r in (_read(staging / "people.json") or []) + added["person"] if isinstance(r, dict) and r.get("id")}
    staged_ids = {r.get("id", "").lower() for r in _read(staging / "people.json") or [] if isinstance(r, dict)}
    for sq in squads:
        for f in STRIP:
            sq.pop(f, None)
        club = sq["club"]
        # FIX-SQUADTARGET (D31): the pack's own pack.json `squadTarget` (what fill_pack_squads/promote_season top up
        # to) is a floor of the build too, so a plain rebuild can never shrink a squad topped up to it
        # FIX-BUILD-STABLE (D31): a squad the last build held at up to that size keeps it, so a rebuild keeps those fillers
        prev_row = next((r for r in prev_squads if r.get("club") == club), None) or {}
        floor = min(squad_floor, len(prev_row.get("players") or []))
        target = max(XI, minimum_squad(contracts, club, club in league), world_squad.get(club, 0),
                     pack_squad_floor(old_manifest), floor)
        # sourced moves out in the close season (and the men a club signs back) are history: top up so the squad
        # holds `target` at its thinnest day between the start and the first League Saturday
        need = target - low[club]
        if need <= 0 or follow_on:
            continue
        # fill_squad counts the squad row it reads from staging: give it only the men registered on the start day
        here = set(on_start[club])
        row = {"club": club, "players": [p for p in sq.get("players") or [] if p in here],
               "positions": {k: v for k, v in (sq.get("positions") or {}).items() if k in here}}
        # FIX-BUILD-CHURN (D31): the men this builder generated for the club last build keep their slot (same ids, so the
        # name pools can be rebuilt without retiring and redrawing them); only slots beyond them are drawn
        kept = reuse_generated(club, need, sq, prev_squads, prev_people, prev_generated, here, staged_ids,
                                held=[names_of[p] for p in row["players"] if p in names_of],
                                name_pool=(_read(staging / "clubs.json") and next((c.get("namePool") for c in _read(staging / "clubs.json") if c.get("id") == club), None)))
        if kept["people"]:
            taken |= {r["id"] for r in kept["people"]}
            generated += kept["people"]
            row["players"] = row["players"] + kept["players"]
            row["positions"].update(kept["positions"])
            sq["players"] = list(sq.get("players") or []) + kept["players"]
            sq.setdefault("positions", {}).update(kept["positions"])
            sq.setdefault("ratings", {}).update(kept["ratings"])
            need -= len(kept["players"])
        if need <= 0:
            continue
        batch = _fill(row, season, len(row["players"]) + need, staging, taken,
                      held_names=[names_of[p] for p in row["players"] if p in names_of] +
                                 [(r["firstName"], r["lastName"]) for r in kept["people"]])
        for person in batch["people"]:
            taken.add(person["id"])
            person["notes"] = (f"Generated man for {club} {season} (START-89, D65: a start-season squad of at "
                               f"least the band's minimum): not a real man; name from the game's pool, birth year "
                               f"estimated. Replace when research finds the real one.")
        generated += batch["people"]
        sq["players"] = list(sq.get("players") or []) + batch["squad"]["players"]
        sq.setdefault("positions", {}).update(batch["squad"]["positions"])
        sq.setdefault("ratings", {}).update(batch["squad"]["ratings"])
    # START-89b (placeholder, D30): each club's start balance covers its April wage bill and the summer to September
    economies = _read(sdir / "economy.json")
    if economies is None:
        economies = _inherit(core, season, "economy.json")
    on_after = registered(squads, start)
    for sq in squads if not follow_on else []:  # PACK-90: start state only
        club = sq["club"]
        if club in setup:  # ARG65-04: the club's own money (m$n, ARG65-03), director tecnico and president
            row = setup[club]
            for f in SETUP_FIELDS + ("manager", "president"):
                if row.get(f) is not None:
                    sq[f] = row[f]
            bsrc = row.get("balanceSource")
            if row.get("balance") is not None and not (isinstance(bsrc, dict) and bsrc.get("kind") == "sourced"):
                # ECO-COVER: a generated balance opens with the close season in hand; the Java no longer raises it
                covered = cover_balance(row["balance"], row.get("wageBill"), start, opening_day(season_rec, start))
                if covered != row["balance"]:
                    sq["balance"] = covered
                    row = {**row, "balance": covered}
            if row.get("wageBill") is not None and not row.get("wageBillSource"):
                # FIX-NAC67-I: a band's median bill is a placeholder: the Java fits it to what the club's gates carry.
                # ECO-ARG-MEANS (D31): every generated bill (no wageBillSource) is one, not only the shared median: a
                # mid club's band bill (Lanus 1965: m$n 21.7M a year on a 29,500 ground) opened over its means and
                # its committee refused every new wage. A sourced or anchored bill (a wageBillSource) is never marked.
                sq["wageBillFit"] = "means"
            if row.get("managerPost") == "secretary":  # CLUB-NOMGR: run by secretary and committee, no manager man
                sq.pop("manager", None)
                sq["managerPost"] = "secretary"
                if row.get("managerPostUntil"):  # CLUB-NOMGR-b: the day the board appoints a manager
                    sq["managerPostUntil"] = row["managerPostUntil"]
            if row.get("chairman"):  # START65-07: an English or Scottish chairman is the squad row's `president`
                sq["president"] = row["chairman"]
            sq["notes"] = (str(sq.get("notes", "")) + " " + setup_money_note(row)).strip()
            ms = row.get("managerSource")
            if isinstance(ms, dict) and ms.get("kind") == "sourced" and ms.get("note") == "ARG67-COACH":
                sq["notes"] += (f" ARG67-COACH: the director tecnico is sourced (printed DT of the AFA chronicle "
                                f"{ms.get('from')} to {ms.get('to')}, {ms.get('confidence')}); the president "
                                f"{'is sourced (ARG67-PRES-A)' if (row.get('presidentSource') or {}).get('kind') == 'sourced' else 'stays generated'}.")
            continue
        sq["balance"] = start_balance(contracts, economies, club, club in league, len(on_after[club]))
        sq["notes"] = (str(sq.get("notes", "")) + f" START-89b: balance {sq['balance']} is a placeholder (D30): the "
                       f"club's {len(on_after[club])} men at about {LEAGUE_COST_PER_MAN} pounds a League man keep it "
                       f"at or above nought on 1 September with no player action.").strip()
    # PACK-AR93: an amateur calendar-year league (Argentina 1893) has no retained lists, so no released free men
    prev_free = [prev_people[i.lower()] for i in prev_free_ids
                 if i.lower() in prev_people and i.lower() in prev_generated]
    prev_free = [r for r in prev_free if in_pool(r)]  # FIX-REUSE-POOL: an off-pool free man is redrawn (his slot index shifts)
    free = [] if is_calendar(season) or follow_on else free_agents(season, league, taken, root, staging, prev_free)
    generated += free
    if free:
        season_rec["freeAgents"] = [p["id"] for p in free]

    if evidence is None:  # POS-91: a rebuild keeps carrying the evidence a pack already carries
        evidence = carries_evidence(prev_squads)
    if evidence:
        print("evidence: " + ", ".join(f"{v} {k}" for k, v in apply_evidence(squads, season, staging, logged).items()))

    h = apply_honours(squads, season, staging)  # START65-15: sourced caps and honours, so the famous start famous
    if h["wired"] or h["skipped"] or h["absent"]:
        print(f"honours: {h['wired']} wired; no rating row: {h['skipped']}; not in a squad: {h['absent']}")

    if season == fill_start65_squads.SEASON:  # FIX-SCO65-A (SCO65-05): a sourced man with no rating takes his club's band
        pct = gen_fill.load_strength(fill_start65_squads.STRENGTH)
        banded = sum(fill_start65_squads.band_unrated(sq, pct.get(sq.get("club"))) for sq in squads)
        print(f"banded: {banded} sourced men without a rating (FIX-SCO65-A)")

    if season in ("1965", "1965-66", "1967"):  # RAT-TOP50: band the unrated Argentine men, apply the GEN_MAX_R cap, carry the famous
        import rate_arg67_starts
        steps = rate_arg67_starts.build_steps(squads, sorted(added["person"], key=lambda r: r["id"]) + generated, season, staging)
        if steps:
            print("RAT-TOP50: " + ", ".join(f"{v} {k}" for k, v in steps.items()))

    # every man has a slot: one no source placed takes the slot his squad is shortest of (the rule the game applies at
    # load, PositionAssigner.fillMissing), written as a placeholder so the data says so
    for sq in squads:
        positions = sq.setdefault("positions", {})
        count = {s: 0 for s in fill_squad.ORDER}
        for pid in sq.get("players") or []:
            if pid in positions and positions[pid].get("position") in count:
                count[positions[pid]["position"]] += 1
        for pid in sq.get("players") or []:
            if pid not in positions:
                slot = fill_squad.shortest_slot(count)
                count[slot] += 1
                positions[pid] = {"position": slot, "source": fill_squad.SOURCE_PLACEHOLDER}

    # every club plays somewhere: a ground without a capacity, or a squad without a ground, gets a generated one
    # (D67: a generated, labelled ground capacity counts at L1/L2); League clubs a larger placeholder
    ground_of = {sq.get("ground"): sq["club"] for sq in squads if sq.get("ground")}
    for g in added["ground"]:
        if g.get("capacity") is None:
            g["capacity"] = placeholder_capacity(prev_grounds.get(g["id"]), season, ground_of.get(g["id"]) in league,
                                                 g["id"])
            g["notes"] = (str(g.get("notes", "")) + " START-89: capacity generated (placeholder, D67); no source "
                          "gave one.").strip()
    ground_ids = {g.get("id") for g in added["ground"]} | {
        r.get("id") for p in earlier_packs(root, pack) for r in _read(p / "grounds.json") or []}
    club_recs = {r["id"]: r for r in added["club"]}
    for p in earlier_packs(root, pack):
        club_recs.update({r["id"]: r for r in _read(p / "clubs.json") or [] if isinstance(r, dict)})
    for sq in squads:
        if sq.get("ground"):
            continue
        crec = club_recs.get(sq["club"], {})
        gid = f"{sq['club']}-ground"
        if gid in ground_ids:
            sq["ground"] = gid  # the data already has the club's ground under that id
            continue
        if gid in later.get("ground", {}):  # PACK-90: a later pack generated it: it moves here with its number
            added["ground"].append(dict(later["ground"][gid][1]))
            moved["ground"].add(gid)
            ground_ids.add(gid)
            sq["ground"] = gid
            continue
        ground_ids.add(gid)
        src = next((u for u in crec.get("sources", []) if str(u).startswith("http")), None)
        added["ground"].append({
            "id": gid, "name": f"{crec.get('name', sq['club'])} ground",
            "capacity": LEAGUE_CAPACITY if sq["club"] in league else OTHER_CAPACITY,
            "sources": [src or "https://en.wikipedia.org/wiki/Football_League_(1888-89)"],
            "notes": f"START-89: generated ground for {sq['club']} {season} (placeholder, D67): no source named "
                     f"where the club played; a start-season club needs a ground to host its matches."})
        sq["ground"] = gid

    files = []

    def put(rel, data):
        if rel in prev_hand:
            data = keep_hand_fields(data, prev_hand[rel])
        _write(out / rel, data)
        files.append(rel)

    clubs = sorted(added["club"], key=lambda r: r["id"])
    if clubs:
        put("clubs.json", clubs)
    if added["ground"]:
        staged_grounds = {r["id"]: r for r in _read(staging / "grounds.json") or [] if isinstance(r, dict) and r.get("id")}
        for g in added["ground"]:  # FIX-POOLS65: no copy's dated capacity step is lost on a rebuild
            merge_capacity_history(g, staged_grounds.get(g["id"]), prev_grounds.get(g["id"]))
        put("grounds.json", sorted(added["ground"], key=lambda r: r["id"]))
    people = sorted(added["person"], key=lambda r: r["id"]) + generated
    renames = placeholder_people(people, season, logged,
                                 {r.get("id") for q in root.iterdir() if q.is_dir() and q.name != pack
                                  for r in _read(q / "people.json") or [] if isinstance(r, dict)} | {r["id"] for r in people},
                                 {row[k] for row in setup.values() for k in ("manager", "president", "chairman") if row.get(k)})
    if people:
        put("people.json", people)
    if added["competition"]:
        put("competitions.json", added["competition"])
    # history text in the languages core ships (en, es); a record only one of them covers stays without (the game's
    # translation rule wants every en entry translated)
    langs = sorted(p.name for p in (core / "text").iterdir() if p.is_dir())
    texts = {lang: _read(staging / "text" / lang / "history.json") or {} for lang in langs}
    for p in reversed(later_packs(root, pack)) if (follow_on or extend_start) else []:  # PACK-90: a moved record keeps its own text
        for lang in langs:
            ptext = _read(p / "text" / lang / "history.json") or {}
            for kind in ("club", "person"):
                for rid in moved[kind]:
                    if rid in (ptext.get(kind) or {}):
                        texts[lang].setdefault(kind, {})[rid] = ptext[kind][rid]
    for lang, ptext in prev_text.items():  # PROMO-91: a held record keeps its text
        for kind in ("club", "person"):
            for rid, entry in (ptext.get(kind) or {}).items():
                if lang in texts:
                    texts[lang].setdefault(kind, {}).setdefault(rid, entry)
    for lang in langs:
        own = {}
        for kind in ("club", "person"):
            entries = {r["id"]: (date_history(r["id"], texts[lang][kind][r["id"]]) if kind == "club"
                                 else texts[lang][kind][r["id"]]) for r in added[kind]
                       if all(r["id"] in texts[x].get(kind, {}) for x in langs)}
            if entries:
                own[kind] = entries
        if own:
            put(f"text/{lang}/history.json", own)
    put(f"seasons/{season}/season.json", season_rec)
    if history is None:
        history = prev_hist  # START65-07: the held history tables stay
    if history is not None:
        put(f"seasons/{season}/history.json", history)
    put(f"seasons/{season}/squads.json", squads)
    for name in ("contracts.json", "economy.json"):
        staged = _read(sdir / name)
        put(f"seasons/{season}/{name}", staged if staged is not None else _inherit(core, season, name))
    for hs, (hrec, hhist) in hist_recs.items():
        put(f"seasons/{hs}/season.json", hrec)
        if hhist is not None:
            put(f"seasons/{hs}/history.json", hhist)
    if next_rec is not None:
        put(f"seasons/{next_rec['id']}/season.json", next_rec)
    for s, recs in results.items():
        if recs:
            put(f"seasons/{s}/results.json", recs)
    if (sdir / "results.json").exists() and not results.get(season):
        put(f"seasons/{season}/results.json", _read(sdir / "results.json"))
    money = _read(sdir / "money_events.json")  # WC66-AID: dated real club money (MONEY-EVENTS), staged per season
    if money:
        put("economy/money_events.json", money)
    era = league_era_events(staging, root, pack, season)
    if era:
        put("era/events.json", era)
    rename_in_files(out, files, renames)
    loaded = {renames.get(r["id"], r["id"]) for r in people}
    other_aliased = set()
    for q in root.iterdir():
        if q.is_dir() and q.name != pack:
            loaded |= {r.get("id") for r in _read(q / "people.json") or [] if isinstance(r, dict)}
            other_aliased |= set(((_read(q / "aliases.json") or {}).get("person") or {}))
    # FIX-GEN-ALIAS: aliases.json comes from INPUTS only: staging's dedupe rows, the rename logs (docs/data/renames/*.tsv) and
    # this build's placeholder renames; an entry of the pack's old aliases.json that no input holds is gone on a rebuild
    merged = {o: n for o, n in dedupe_aliases(staging, kept_ids, loaded, logged).items() if o not in other_aliased}
    person_aliases = dict(merged)
    person_aliases.update(renames)
    person_aliases = collapse_chains(person_aliases, loaded)
    if person_aliases:
        aliases = {k: {} for k in validate.KINDS}
        aliases["person"] = dict(sorted(person_aliases.items()))
        put("aliases.json", aliases)
    for rel, data in sorted(carried.items()):  # FOLD65: hand-added pack files survive the rebuild
        if rel not in files:
            (out / rel).parent.mkdir(parents=True, exist_ok=True)
            (out / rel).write_bytes(data)
            files.append(rel)
    manifest = {"id": pack, "name": f"Season {season} (start season)", "version": 1, "dataVersion": 1,
                "seasons": sorted(hist_recs) + [season] + ([next_rec["id"]] if next_rec else []), "startSeasons": [season], "files": sorted(files) + ["ids.json"]}
    if season in MANIFEST_EXTRA and only_country:  # ARG65-04: the D61 manifest fields of a start pack
        manifest["name"] = ("England and Scotland 1965-66 (start season)" if "," in only_country
                            else f"{only_country.title()} {season} (start season)")
        manifest.update(MANIFEST_EXTRA[season])
        manifest = {k: manifest[k] for k in ("id", "name", "version", "dataVersion", "seasons", "startSeasons", "hiddenStart",
                                             "level", "squadTarget", "sources", "notes", "files") if k in manifest}
    if follow_on:
        manifest["name"] = f"Season {season} (follow-on season)"
        manifest["startSeasons"] = []
        if old_manifest.get("startSeasons"):  # FIX-OLDPACKS: a hand-made start of a follow-on pack (SCOT-PLAY-1) stays
            manifest["name"] = old_manifest.get("name") or manifest["name"]
            manifest["startSeasons"] = list(old_manifest["startSeasons"])
    old = old_manifest
    keep = {k: old[k] for k in ("level", "squadTarget", "sources", "notes") if k in old and k not in manifest}
    if keep:
        merged = {**manifest, **keep}  # the old manifest's key order, new keys after, `files` last
        manifest = {k: merged[k] for k in [*old, *merged] if k in merged and k != "files"} | {"files": manifest["files"]}
    _write(out / "pack.json", manifest)
    yielded = {}
    if follow_on or extend_start:
        yielded = yield_to(root, pack, moved)
    if follow_on:
        for p in later_packs(root, pack):  # PACK-90: a later start pack that carried the season as history drops it
            m = _read(p / "pack.json")
            if season in (m.get("seasons") or []):
                m["seasons"] = [s for s in m["seasons"] if s != season]
                m["files"] = [f for f in m["files"] if not f.startswith(f"seasons/{season}/")]
                _write(p / "pack.json", m)
                shutil.rmtree(p / "seasons" / season, ignore_errors=True)
                print(f"note: {p.name}: season {season} handed over to {pack}")
    for p, n in yielded.items():
        print(f"note: {p}: {n} records moved into {pack}")
    if kept_ids is None:
        # a shipped start pack takes a pack-band block of 10 000 (ID-SPACE); the mod band 100 000-199 999 stays free
        taken = []
        for p in root.iterdir():
            reg = _read(p / "ids.json") if p.is_dir() and p.name != pack else None
            taken.extend(validate.ranges_of(reg) or [])
        first, size = number_block(taken, pack)
        kept_ids = {"range": [first, first + size - 1], "next": first,
                    "ids": {kind: {} for kind in validate.KINDS}, "retired": {}}
    _write(out / "ids.json", kept_ids)
    index = root / "index.txt"
    lines = index.read_text(encoding="utf-8").splitlines()
    if pack not in [l.strip() for l in lines]:
        index.write_text("\n".join(lines + [pack]) + "\n", encoding="utf-8", newline="\n")
    promote_season.keep_capacity_steps65(root, staging)  # FIX-CAP65b: the 1965 capacity steps survive a rebuild
    numbered = assign_ids.assign(root, write=True, strict=False)
    retired = retire_left_fillers(root, pack, staging, prev_generated)
    return {"retired": len(retired), "clubs": len(clubs), "grounds": len(added["ground"]), "people": len(added["person"]),
            "generated": len(generated), "numbered": len(numbered), "history seasons": len(hist_recs),
            "results": sum(len(r) for r in results.values()), "era events": len(era), "dedupe keeps": len(keep)}


def retire_left_fillers(root: Path, pack: str, staging: Path, prev_generated=frozenset()) -> list:
    """REBUILD65 (D31): a generated filler (staged, or one the pack's last build made) the pack numbered that no squad needs any more (research put a real man in
    his place) keeps his number and goes to the pack's `retired` list (ids.json is append-only, never deleted). A
    sourced record that lost its place is not retired: the build fails and names it, unless staging's
    proposed/withdrawn.json lists him ({"person": {id: reason}}, FIX-BUILD-HANDFIELDS: a sourced row turned conflicting)."""
    s = validate.scan(root)
    reg_path = root / pack / "ids.json"
    reg = _read(reg_path)
    if not isinstance(reg, dict):
        return []
    retired = validate.retired_entries(s)
    gen = {r["id"].lower() for r in _read(staging / "people.json") or []
           if isinstance(r, dict) and r.get("id") and r.get("generated")} | set(prev_generated)
    withdrawn = {r.lower() for r in (_read(staging / "proposed" / "withdrawn.json") or {}).get("person") or {}}
    out, sourced = [], []
    for kind, table in (reg.get("ids") or {}).items():
        for rid in table or {}:
            low = rid.lower()
            if kind not in validate.KINDS or low in s.ids[kind] or (kind, low) in retired:
                continue
            if validate.resolve(kind, rid, s.aliases, s.ids) is not None:
                continue
            (out if kind == "person" and (low in gen or low in withdrawn) else sourced).append((kind, rid))
    if sourced:
        raise SystemExit(f"build failed, nothing changed: {len(sourced)} numbered sourced records left the pack, first: "
                         + ", ".join(f"{k} `{r}`" for k, r in sourced[:MISSING_SHOWN]))
    if out:
        for kind, rid in out:
            lst = reg.setdefault("retired", {}).setdefault(kind, [])
            if rid not in lst:
                lst.append(rid)
        for kind in reg["retired"]:
            reg["retired"][kind] = sorted(reg["retired"][kind])
        _write(reg_path, reg)
    return out


MISSING_SHOWN = 20


def _ids_dropped(old_root: Path, new_root: Path) -> list:
    """FIX-BUILD-ATOMIC: ids.json is append-only: every number a pack held (ids and retired) must still be there."""
    lost = []
    for p in sorted(old_root.iterdir()):
        old = _read(p / "ids.json") if p.is_dir() else None
        if not isinstance(old, dict):
            continue
        new = _read(new_root / p.name / "ids.json")
        if not isinstance(new, dict):
            lost.append(f"{p.name}/ids.json is gone")
            continue
        have_ids = new.get("ids") or {}
        for kind, table in (old.get("ids") or {}).items():
            for rid, n in (table or {}).items():
                if (have_ids.get(kind) or {}).get(rid) != n:
                    lost.append(f"{p.name} {kind} `{rid}` {n}")
        for kind, lst in (old.get("retired") or {}).items():
            for rid in (lst or []):
                if rid not in ((new.get("retired") or {}).get(kind) or []):
                    lost.append(f"{p.name} retired {kind} `{rid}`")
    return lost


def _same_tree(a: Path, b: Path) -> bool:
    if a.is_file() or b.is_file():
        return a.is_file() and b.is_file() and a.read_bytes() == b.read_bytes()
    fa = {q.relative_to(a).as_posix() for q in a.rglob("*") if q.is_file()}
    fb = {q.relative_to(b).as_posix() for q in b.rglob("*") if q.is_file()}
    return fa == fb and all((a / f).read_bytes() == (b / f).read_bytes() for f in fa)


def build_atomic(season: str, pack: str, root: Path, staging: Path, **kw) -> dict:
    """FIX-BUILD-ATOMIC (D31): the whole build runs on a copy of the data root next to it (same drive); the real root is
    touched only when the build, validate and the append-only ids check all pass, then each changed pack folder (and
    index.txt) is swapped in by rename, the old one kept until its swap succeeded. Any failure leaves the root as it
    was, removes the copy and raises SystemExit with the reason."""
    work = root.parent / f".{root.name}.building"
    old_dir = root.parent / f".{root.name}.old"
    for d in (work, old_dir):
        shutil.rmtree(d, ignore_errors=True)
    shutil.copytree(root, work)
    try:
        try:
            res = build(season, pack, work, staging, **kw)
        except KeyError as e:
            raise SystemExit(f"build failed, nothing changed: missing key {e}")
        rep = validate.validate(work)
        if rep.errors:
            raise SystemExit(f"build failed, nothing changed: {len(rep.errors)} validate errors, first: "
                             + "; ".join(rep.errors[:5]))
        lost = _ids_dropped(root, work)
        if lost:
            raise SystemExit(f"build failed, nothing changed: ids.json would drop {len(lost)} numbers (append-only), "
                             f"first: " + "; ".join(lost[:10]))
        changed = [n for n in sorted({q.name for q in work.iterdir()} | {q.name for q in root.iterdir()})
                   if not (work / n).exists() or not (root / n).exists()
                   or not _same_tree(work / n, root / n)]
        old_dir.mkdir()
        done = []
        try:
            for name in changed:
                if (root / name).exists():
                    (root / name).rename(old_dir / name)
                done.append(name)
                if (work / name).exists():
                    (work / name).rename(root / name)
        except OSError:
            for name in reversed(done):  # put every swapped entry back as it was
                if (root / name).exists():
                    shutil.rmtree(root / name) if (root / name).is_dir() else (root / name).unlink()
                if (old_dir / name).exists():
                    (old_dir / name).rename(root / name)
            raise
        return res
    finally:
        shutil.rmtree(work, ignore_errors=True)
        shutil.rmtree(old_dir, ignore_errors=True)


def number_block(taken: list, pack: str | None = None) -> tuple:
    """(first number, size) of a new start pack's ids.json range (ID-SPACE, validate.free_block): its reserved block,
    else the next free block of 10 000 of the pack band (800 000 slab first). Never overlaps `taken` ([a, b] pairs)."""
    first, last = validate.free_block(taken, pack)
    return first, last - first + 1


def _name_pool(country: str, season_year: int = 1888):
    """fill_squad's pool for the country (RG-1b: core/names, England's when the country has none)."""
    try:
        return _POOL(country, season_year)
    except SystemExit:
        return _POOL("england", season_year)


_POOL = fill_squad.name_pool
_EXTRA_CLUBS = []  # FA-QUAL65: the generated club records of the build in hand (fill_squad reads a club record)
fill_squad.name_pool = _name_pool


def _fill(sq: dict, season: str, to: int, staging: Path, taken: set, held_names=()) -> dict:
    """fill_squad.fill on this squad row (a temp staging view holding only it), ids clear of every pack's people."""
    import tempfile
    with tempfile.TemporaryDirectory() as tmp:
        t = Path(tmp)
        _write(t / "seasons" / season / "squads.json", [sq])
        _write(t / "clubs.json", (_read(staging / "clubs.json") or []) + list(_EXTRA_CLUBS))  # FA-QUAL65: + generated
        _write(t / "people.json", [{"id": i} for i in sorted(taken)])
        return fill_squad.fill(sq["club"], season, to, FILL_SEED, staging=t, held_names=held_names)


def _inherit(core: Path, season: str, name: str) -> list:
    """The latest earlier core season's file, each record marked placeholder with a note (D30)."""
    earlier = sorted(p.name for p in (core / "seasons").iterdir() if p.is_dir() and p.name < season)
    for s in reversed(earlier):
        recs = _read(core / "seasons" / s / name)
        if recs:
            out = []
            for r in recs:
                r = dict(r)
                r["confidence"] = "placeholder"
                r["notes"] = (f"START-89: no {season} figure staged; {s}'s values carried over (D30). "
                              + str(r.get("notes", "")))
                out.append(r)
            return out
    raise SystemExit(f"no earlier season has {name}")


def was_follow_on(out: Path) -> bool:
    """FIX-OLDPACKS (D31): a pack built `--follow-on` (PACK-90: its manifest name says so) rebuilds as one without the
    flag; built as a start pack, season-1890-91 (follow-on, later a Scottish start by hand) lost its hand-added Scottish
    Cup and pulled in every staged squad."""
    return "follow-on" in str((_read(out / "pack.json") or {}).get("name") or "")


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--season", required=True)
    ap.add_argument("--pack", help="pack folder/id (default season-<season>)")
    ap.add_argument("--root", type=Path, default=validate.DEFAULT_ROOT)
    ap.add_argument("--staging", type=Path, default=DEFAULT_STAGING)
    ap.add_argument("--results-only", action="store_true",
                    help="only add the seasons' real results (docs/data CSVs) to the existing pack")
    ap.add_argument("--follow-on", action="store_true",
                    help="PACK-90: a follow-on season (D61 L1): no startSeasons, no generated start state; list the "
                         "pack in gamedata/index.txt at its place in time first (records later packs hold move here)")
    ap.add_argument("--country", help="ARG65-04: keep one country's editions of a staged season that lists several")
    ap.add_argument("--no-history", action="store_true",
                    help="ARG65-04: no staged earlier seasons as history (a start 70 years after the last pack)")
    ap.add_argument("--evidence", action="store_true",
                    help="POS-91: carry the season's proposed positions (sourced by a link) and RAT-E1 evidence ratings "
                         "into its squads (a rebuild of a pack that already carries them does so by itself)")
    a = ap.parse_args(argv)
    if a.results_only:
        print(f"{a.pack or 'season-' + a.season}: {add_results(a.root, a.pack or f'season-{a.season}')} results")
        rep = validate.validate(a.root)
        print(f"validate: {len(rep.errors)} errors, {len(rep.warnings)} warnings")
        for e in rep.errors[:40]:
            print("ERROR", e)
        return 1 if rep.errors else 0
    pack = a.pack or f"season-{a.season}"
    if not a.country and not a.follow_on and a.season in START_COUNTRIES and not was_follow_on(a.root / pack):
        a.country = START_COUNTRIES[a.season]  # FIX-PACK65-BUILD (D31): no --country read the whole staged world, not the pack's
        print(f"note: no --country given; season {a.season} is a country start pack, building --country {a.country}")
    res = build_atomic(a.season, pack, a.root, a.staging, follow_on=a.follow_on or was_follow_on(a.root / pack),
                evidence=True if a.evidence else None, only_country=a.country, history=not a.no_history)
    print(f"pack season-{a.season}: " + ", ".join(f"{v} {k}" for k, v in res.items()))
    rep = validate.validate(a.root)
    print(f"validate: {len(rep.errors)} errors, {len(rep.warnings)} warnings")
    for e in rep.errors[:40]:
        print("ERROR", e)
    return 1 if rep.errors else 0


if __name__ == "__main__":
    sys.exit(main())
