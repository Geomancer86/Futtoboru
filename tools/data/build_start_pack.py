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
"""
from __future__ import annotations

import argparse
import datetime
import json
import shutil
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import assign_ids  # noqa: E402
import fill_squad  # noqa: E402
import promote_season  # noqa: E402
import validate  # noqa: E402

DEFAULT_STAGING = HERE.parents[1] / "docs" / "data" / "staging"
XI = 11
LEAGUE_CAPACITY, OTHER_CAPACITY = 10000, 3000  # generated placeholders (finances/rules.json default-ground-capacity)
FILL_SEED = 1889
STRIP = ("amateurDual",)  # validate.py knows it, the Java loader's schema does not (promote_season.JAVA_UNKNOWN)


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


def free_agents(season: str, league: set, taken: set, root: Path, staging: Path) -> list:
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
        region = next((r for r in pools if r["id"] == REGION_OF.get(club)), None) or next(
            (r for r in pools if any(x.lower().replace(" ", "-") in club for x in r.get("places", []))), None)
        area = region.get("area") if region else None
        country = (region or {}).get("country") or crec.get("country", "england")
        firsts, lasts = _name_pool(country)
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
                        f"a 1889 retained list, from the {(region or {}).get('id', 'england')} pool region; not a "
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
    top = next((b.get("seasonWageMax", 0) for b in contracts if b.get("standing") == "league"), 0) or 1
    floor = next((e.get("startingBalance", 0) for e in economies if e.get("standing") == band.get("standing")), 0)
    need = men * LEAGUE_COST_PER_MAN * band.get("seasonWageMax", 0) / top
    return int(max(floor, -(-need // 10) * 10))


def opening_day(season_rec: dict, start: datetime.date) -> datetime.date:
    """The first League Saturday's earliest day: the calendar's `league.opens.onOrAfter` (MM-DD) in the start year."""
    opens = ((season_rec.get("calendar") or {}).get("league") or {}).get("opens") or {}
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
    for p in root.iterdir():
        if p.is_dir() and p.name != pack:
            for r in _read(p / "people.json") or []:
                ids.add(r.get("id"))
    return ids


def build(season: str, pack: str, root: Path, staging: Path) -> dict:
    sdir = staging / "seasons" / season
    if not (sdir / "season.json").exists():
        raise SystemExit(f"no staged season `{season}`")
    out = root / pack
    kept_ids = _read(out / "ids.json")
    if out.exists():
        shutil.rmtree(out)
    core = root / "core"
    season_rec = _read(sdir / "season.json")
    season_rec["description"] = (f"The {season} season: a career may start here (START-89). Its League members, "
                                 f"squads and money are the start state; the seasons before it are history.")
    start = datetime.date.fromisoformat(season_rec["start"][:10])
    squads = _read(sdir / "squads.json") or []
    history = _read(sdir / "history.json")

    # records the season needs that no other loaded pack has, from staging (promote_season's rule)
    have = {k: set() for k in promote_season.KIND_FILE}
    for p in root.iterdir():
        if p.is_dir() and p.name != pack:
            for kind, fname in promote_season.KIND_FILE.items():
                have[kind] |= {r.get("id") for r in _read(p / fname) or [] if isinstance(r, dict)}
    need = promote_season._needs(sdir)
    added = {k: [] for k in promote_season.KIND_FILE}
    missing = []
    for kind, fname in promote_season.KIND_FILE.items():
        staged = {r["id"]: r for r in _read(staging / fname) or [] if isinstance(r, dict) and r.get("id")}
        for rid in sorted(need[kind] - have[kind]):
            if rid in staged:
                rec = dict(staged[rid])
                for f in STRIP:
                    rec.pop(f, None)
                added[kind].append(rec)
            else:
                missing.append(f"{kind} `{rid}`")
    if missing:
        raise SystemExit("needed by the season but in neither a pack nor staging: " + ", ".join(missing))

    # top up every squad (and every participant without one) to an eleven on the start day
    participants = []
    for ed in season_rec.get("editions", []):
        participants += [c for c in ed.get("participants") or [] if c not in participants]
    for club in participants:
        if not any(sq["club"] == club for sq in squads):
            squads.append({"club": club, "players": [], "notes": "START-89: no sourced squad; generated men (D65)."})
    on_start = registered(squads, start)
    taken = other_packs_people(root, pack) | {r["id"] for r in added["person"]}
    taken |= {r.get("id") for r in _read(staging / "people.json") or [] if isinstance(r, dict)}
    # START-89b: a club's squad minimum is its contract band's `minimumSquad` (never below an eleven)
    contracts = _read(sdir / "contracts.json")
    if contracts is None:
        contracts = _inherit(core, season, "contracts.json")
    league = set()
    for ed in season_rec.get("editions", []):
        if str(ed.get("competition", "")).startswith("football-league"):
            league |= set(ed.get("participants") or [])
    low = thinnest(squads, start, opening_day(season_rec, start))
    generated = []
    for sq in squads:
        for f in STRIP:
            sq.pop(f, None)
        club = sq["club"]
        target = max(XI, minimum_squad(contracts, club, club in league))
        # sourced moves out in the close season (and the men a club signs back) are history: top up so the squad
        # holds `target` at its thinnest day between the start and the first League Saturday
        need = target - low[club]
        if need <= 0:
            continue
        # fill_squad counts the squad row it reads from staging: give it only the men registered on the start day
        here = set(on_start[club])
        row = {"club": club, "players": [p for p in sq.get("players") or [] if p in here],
               "positions": {k: v for k, v in (sq.get("positions") or {}).items() if k in here}}
        batch = _fill(row, season, len(row["players"]) + need, staging, taken)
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
    for sq in squads:
        club = sq["club"]
        sq["balance"] = start_balance(contracts, economies, club, club in league, len(on_after[club]))
        sq["notes"] = (str(sq.get("notes", "")) + f" START-89b: balance {sq['balance']} is a placeholder (D30): the "
                       f"club's {len(on_after[club])} men at about {LEAGUE_COST_PER_MAN} pounds a League man keep it "
                       f"at or above nought on 1 September with no player action.").strip()
    free = free_agents(season, league, taken, root, staging)
    generated += free
    season_rec["freeAgents"] = [p["id"] for p in free]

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
            g["capacity"] = LEAGUE_CAPACITY if ground_of.get(g["id"]) in league else OTHER_CAPACITY
            g["notes"] = (str(g.get("notes", "")) + " START-89: capacity generated (placeholder, D67); no source "
                          "gave one.").strip()
    ground_ids = {g.get("id") for g in added["ground"]} | {
        r.get("id") for p in root.iterdir() if p.is_dir() and p.name != pack for r in _read(p / "grounds.json") or []}
    club_recs = {r["id"]: r for r in added["club"]}
    for p in root.iterdir():
        if p.is_dir() and p.name != pack:
            club_recs.update({r["id"]: r for r in _read(p / "clubs.json") or [] if isinstance(r, dict)})
    for sq in squads:
        if sq.get("ground"):
            continue
        crec = club_recs.get(sq["club"], {})
        gid = f"{sq['club']}-ground"
        if gid in ground_ids:
            sq["ground"] = gid  # the data already has the club's ground under that id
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
        _write(out / rel, data)
        files.append(rel)

    clubs = sorted(added["club"], key=lambda r: r["id"])
    if clubs:
        put("clubs.json", clubs)
    if added["ground"]:
        put("grounds.json", sorted(added["ground"], key=lambda r: r["id"]))
    people = sorted(added["person"], key=lambda r: r["id"]) + generated
    if people:
        put("people.json", people)
    if added["competition"]:
        put("competitions.json", added["competition"])
    # history text in the languages core ships (en, es); a record only one of them covers stays without (the game's
    # translation rule wants every en entry translated)
    langs = sorted(p.name for p in (core / "text").iterdir() if p.is_dir())
    texts = {lang: _read(staging / "text" / lang / "history.json") or {} for lang in langs}
    for lang in langs:
        own = {}
        for kind in ("club", "person"):
            entries = {r["id"]: texts[lang][kind][r["id"]] for r in added[kind]
                       if all(r["id"] in texts[x].get(kind, {}) for x in langs)}
            if entries:
                own[kind] = entries
        if own:
            put(f"text/{lang}/history.json", own)
    put(f"seasons/{season}/season.json", season_rec)
    if history is not None:
        put(f"seasons/{season}/history.json", history)
    put(f"seasons/{season}/squads.json", squads)
    for name in ("contracts.json", "economy.json"):
        staged = _read(sdir / name)
        put(f"seasons/{season}/{name}", staged if staged is not None else _inherit(core, season, name))
    if (sdir / "results.json").exists():
        put(f"seasons/{season}/results.json", _read(sdir / "results.json"))
    manifest = {"id": pack, "name": f"Season {season} (start season)", "version": 1, "dataVersion": 1,
                "seasons": [season], "startSeasons": [season], "files": sorted(files) + ["ids.json"]}
    _write(out / "pack.json", manifest)
    if kept_ids is None:
        # a shipped start pack numbers from the top block down (800 000 for the first), so the blocks from 100 000 up
        # stay free for the mods a player made against core (assign_ids --mod gives those the first free block)
        taken = []
        for p in root.iterdir():
            reg = _read(p / "ids.json") if p.is_dir() and p.name != pack else None
            if isinstance(reg, dict) and isinstance(reg.get("range"), list):
                taken.append(tuple(reg["range"]))
        first = validate.REGISTRY_MAX + 1 - validate.BLOCK
        while any(a <= first + validate.BLOCK - 1 and first <= b for a, b in taken):
            first -= validate.BLOCK
        kept_ids = {"range": [first, first + validate.BLOCK - 1], "next": first,
                    "ids": {kind: {} for kind in validate.KINDS}, "retired": {}}
    _write(out / "ids.json", kept_ids)
    index = root / "index.txt"
    lines = index.read_text(encoding="utf-8").splitlines()
    if pack not in [l.strip() for l in lines]:
        index.write_text("\n".join(lines + [pack]) + "\n", encoding="utf-8", newline="\n")
    numbered = assign_ids.assign(root, write=True, strict=False)
    return {"clubs": len(clubs), "grounds": len(added["ground"]), "people": len(added["person"]),
            "generated": len(generated), "numbered": len(numbered)}


def _name_pool(country: str):
    """fill_squad's pool for the country; the England pool when the game has none for it (names.json: England only)."""
    try:
        return _POOL(country)
    except SystemExit:
        return _POOL("england")


_POOL = fill_squad.name_pool
fill_squad.name_pool = _name_pool


def _fill(sq: dict, season: str, to: int, staging: Path, taken: set) -> dict:
    """fill_squad.fill on this squad row (a temp staging view holding only it), ids clear of every pack's people."""
    import tempfile
    with tempfile.TemporaryDirectory() as tmp:
        t = Path(tmp)
        _write(t / "seasons" / season / "squads.json", [sq])
        _write(t / "clubs.json", _read(staging / "clubs.json") or [])
        _write(t / "people.json", [{"id": i} for i in sorted(taken)])
        return fill_squad.fill(sq["club"], season, to, FILL_SEED, staging=t)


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


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--season", required=True)
    ap.add_argument("--pack", help="pack folder/id (default season-<season>)")
    ap.add_argument("--root", type=Path, default=validate.DEFAULT_ROOT)
    ap.add_argument("--staging", type=Path, default=DEFAULT_STAGING)
    a = ap.parse_args(argv)
    res = build(a.season, a.pack or f"season-{a.season}", a.root, a.staging)
    print(f"pack season-{a.season}: " + ", ".join(f"{v} {k}" for k, v in res.items()))
    rep = validate.validate(a.root)
    print(f"validate: {len(rep.errors)} errors, {len(rep.warnings)} warnings")
    for e in rep.errors[:40]:
        print("ERROR", e)
    return 1 if rep.errors else 0


if __name__ == "__main__":
    sys.exit(main())
