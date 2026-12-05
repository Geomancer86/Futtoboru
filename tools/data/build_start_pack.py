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
    generated = []
    for sq in squads:
        for f in STRIP:
            sq.pop(f, None)
        short = XI - len(on_start[sq["club"]])
        if short <= 0:
            continue
        # fill_squad counts the squad row it reads from staging; give it the men registered on the start day
        batch = _fill(sq, season, len(sq.get("players") or []) - len(on_start[sq["club"]]) + XI, staging, taken)
        for person in batch["people"]:
            taken.add(person["id"])
            person["notes"] = (f"Generated man for {sq['club']} {season} (START-89, D65: a start-season squad of at "
                               f"least eleven): not a real man; name from the game's pool, birth year estimated. "
                               f"Replace when research finds the real one.")
        generated += batch["people"]
        sq["players"] = list(sq.get("players") or []) + batch["squad"]["players"]
        sq.setdefault("positions", {}).update(batch["squad"]["positions"])
        sq.setdefault("ratings", {}).update(batch["squad"]["ratings"])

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
    league = set()
    for ed in season_rec.get("editions", []):
        if str(ed.get("competition", "")).startswith("football-league"):
            league |= set(ed.get("participants") or [])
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
