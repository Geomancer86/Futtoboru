"""PREP-DRY: dry-run PACK-89..92. Promotes ONE staged season into a temp copy of gamedata (never the real core).

Copies `gamedata/` to <out>, adds the season's `season.json`, `history.json`, `squads.json` (and `results.json` if
staged) under `core/seasons/<season>/`, plus every record they need that core lacks, taken from the staging pack: clubs,
grounds, people (and their `text/en/history.json` entries), competitions named by an edition. Then numbers the new
records with assign_ids on the COPY (the real ids.json is never touched) and runs the full validator on the copy.
The copy is a complete gamedata tree: a Java test can load it with `GameData` (see StagedPackDryRunTests).

Usage:  python tools/data/staging.py promote --season 1889-90 --dry-run --out DIR   (same as this module's main)
Exit code 1 when the copy has validator errors or a needed record is missing from staging too (a blocker).
"""
from __future__ import annotations

import argparse
import datetime
import json
import random
import re
import shutil
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import assign_ids  # noqa: E402
import fill_grounds  # noqa: E402
import fill_squad  # noqa: E402
import gen_fill  # noqa: E402
import season_rules  # noqa: E402
import validate  # noqa: E402

DEFAULT_STAGING = HERE.parents[1] / "docs" / "data" / "staging"
SEASON_FILES = ["season.json", "history.json", "squads.json", "results.json"]
KIND_FILE = {"club": "clubs.json", "ground": "grounds.json", "person": "people.json",
             "competition": "competitions.json"}


# PROMO-01: seasons that are also start seasons (D61 Q-6 B): the copy's pack.json lists them in `startSeasons`, so the
# start-season rule (every League member has an XI) is checked on them too.
START_SEASONS = ("1893-94",)
# Era parameters the copy needs that core lacks (proposed/league_1892_reference.json); baseline values are the 1888 ones.
DRYRUN_BASELINE = {"league": {"secondDivisionClubs": 0}}
# Staged era events applied to the copy: those with effects, not in core, effective by the end of the promoted season.
DRYRUN_ERA_FILES = ("era/events.json", "era/promotion_events.json")
PLACEHOLDER_ID = re.compile(r"^(?P<stem>.+?)-1865(?:-\d+)?$")
MAP_FILE = "person_id_map.json"


class Result:
    def __init__(self):
        self.renamed: dict[str, str] = {}
        self.era_events: list[str] = []
        self.added: dict[str, list[str]] = {k: [] for k in KIND_FILE}
        self.files: list[str] = []
        self.blockers: list[str] = []
        self.numbered = 0
        self.generated = {"births": 0, "men": 0, "ratings": 0, "positions": 0, "capacities": 0}
        self.errors: list[str] = []
        self.warnings: list[str] = []


def _read(path: Path):
    return json.loads(path.read_text(encoding="utf-8"))


def _write(path: Path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


def _ids(records) -> set:
    return {r.get("id") for r in records if isinstance(r, dict)}


def _needs(season_dir: Path) -> dict[str, set]:
    """Ids of clubs, grounds, people and competitions the staged season files point at."""
    need = {k: set() for k in KIND_FILE}
    for sf in sorted(season_dir.glob("*.json")):
        data = _read(sf)
        if sf.name == "squads.json":
            for sq in data:
                need["club"].add(sq.get("club"))
                if sq.get("ground"):
                    need["ground"].add(sq["ground"])
                need["person"].update(sq.get("players") or [])
                for m in sq.get("moves") or []:
                    need["person"].add(m.get("person"))
                    need["club"].update(c for c in (m.get("from"), m.get("to")) if c)
        elif sf.name == "season.json":
            for ed in data.get("editions", []):
                need["competition"].add(ed.get("competition"))
                need["club"].update(ed.get("participants") or [])
        elif sf.name == "history.json":
            for h in data:
                need["club"].update(h.get("clubs") or [])
    for k in need:
        need[k].discard(None)
    return need


# Fields validate.py allows but the Java loader's schema (GameData.spec) rejects today: left in the copy, GameData
# reports an error. PACK-89 must add them to the Java spec or drop them; the dry run drops them AFTER validating
# (the validator needs them for squad rule 9) so a Java test can still load the copy. Re-applied each chained season.
JAVA_UNKNOWN = {"clubs.json": ("amateurDual", "namePool")}


def _strip_unknown_to_java(core: Path) -> None:
    files = [(core / "clubs.json", JAVA_UNKNOWN["clubs.json"])]
    files += [(p, JAVA_UNKNOWN["clubs.json"]) for p in sorted(core.glob("seasons/*/squads.json"))]
    for path, fields in files:
        recs = _read(path)
        if not any(isinstance(r, dict) and f in r for r in recs for f in fields):
            continue
        for r in recs:
            for f in fields:
                if isinstance(r, dict):
                    r.pop(f, None)
        _write(path, recs)


def _drop_packs_with(gamedata: Path, season: str) -> None:
    """START-89: the copy is core only. The shipped start-season packs (season-1889-90) hold records and seasons the
    promotion moves into core, so they are left out (folder and index line), as PACK-89 retires them."""
    index = gamedata / "index.txt"
    lines = index.read_text(encoding="utf-8").splitlines()
    for p in sorted(x for x in gamedata.iterdir() if x.is_dir() and x.name != "core"):
        shutil.rmtree(p)
        lines = [l for l in lines if l.strip() != p.name]
    index.write_text("\n".join(lines) + "\n", encoding="utf-8", newline="\n")


def _season_end(season: str) -> datetime.date:
    return datetime.date(int(season[:4]) + 1, 6, 30)


def _apply_era(core: Path, staging: Path, season: str, res: Result) -> None:
    """Add the staged era events (with effects) the season needs to the copy's era/events.json, and the baseline
    parameters core lacks. The real core is not touched."""
    base_path = core / "era" / "baseline.json"
    base = _read(base_path)
    changed = False
    for group, table in DRYRUN_BASELINE.items():
        for k, v in table.items():
            if k not in base["parameters"].setdefault(group, {}):
                base["parameters"][group][k] = v
                changed = True
    if changed:
        _write(base_path, base)
    ev_path = core / "era" / "events.json"
    events = _read(ev_path)
    have = _ids(events)
    params = {f"{g}.{k}" for g, t in base["parameters"].items() for k in t}
    end = _season_end(season)
    added = []
    for rel in DRYRUN_ERA_FILES:
        sp = staging / rel
        for ev in (_read(sp) if sp.exists() else []):
            try:
                eff = datetime.date.fromisoformat(ev.get("effective", ""))
            except ValueError:
                continue
            effects = ev.get("effects") or []
            if (ev.get("id") in have or eff > end or not effects
                    or any(e.get("param") not in params for e in effects)):
                continue
            events.append(ev)
            have.add(ev["id"])
            added.append(ev["id"])
    if added:
        _write(ev_path, sorted(events, key=lambda e: e.get("effective", "")))
        res.era_events += added


def _rewrite_ids(node, mapping: dict):
    if isinstance(node, str):
        return mapping.get(node, node)
    if isinstance(node, list):
        return [_rewrite_ids(x, mapping) for x in node]
    if isinstance(node, dict):
        return {mapping.get(k, k): _rewrite_ids(v, mapping) for k, v in node.items()}
    return node


def _plan_renames(staged: dict, ids: list, taken: set) -> dict:
    """Non-dated ids for staged men with a `-1865` placeholder id: `stem-u`, `stem-u2`...; a man with a sourced birth
    year other than 1865 gets that year (`stem-1866`, then `-2`). Unique against `taken` (core + staging + new)."""
    out = {}
    for old in sorted(ids):
        m = PLACEHOLDER_ID.match(old)
        if not m:
            continue
        stem = m.group("stem")
        born = str(staged.get(old, {}).get("born") or "")
        yr = born[:4] if re.match(r"\d{4}", born) and born[:4] != "1865" else None
        base = f"{stem}-{yr}" if yr else f"{stem}-u"
        cand, n = base, 1
        while cand in taken:
            n += 1
            cand = f"{base}{n}" if not yr else f"{base}-{n}"
        taken.add(cand)
        out[old] = cand
    return out


def promote_season(season: str, staging: Path, root: Path, out: Path, strict: bool = False,
                   fresh: bool = True, generate: bool = True,
                   squad_target: int | None = None, strength: dict | None = None) -> Result:
    """Build the copy at `out` (a gamedata folder holding core/), assign ids on it, validate it.
    `fresh=False` (chained runs) promotes into the copy a previous season already built, copying nothing from `root`."""
    res = Result()
    season_dir = staging / "seasons" / season
    if not (season_dir / "season.json").exists():
        res.blockers.append(f"no staged season `{season}` ({season_dir / 'season.json'} missing)")
        return res
    if squad_target is None:  # the season's shipped pack says how many men a squad holds (pack.json `squadTarget`, default 11)
        squad_target = _pack_squad_target(root, season)
    if fresh:
        if out.exists():
            shutil.rmtree(out)
        shutil.copytree(root, out)
        _drop_packs_with(out, season)
    core = out / "core"
    if (core / "seasons" / season).exists():
        res.blockers.append(f"core already has seasons/{season}")
        return res

    manifest = _read(core / "pack.json")
    for name in SEASON_FILES:
        src = season_dir / name
        if src.exists():
            (core / "seasons" / season).mkdir(parents=True, exist_ok=True)
            shutil.copyfile(src, core / "seasons" / season / name)
            manifest["files"].append(f"seasons/{season}/{name}")
            res.files.append(name)
    manifest["seasons"].append(season)
    _write(core / "pack.json", manifest)

    need = _needs(season_dir)
    map_path = out / MAP_FILE
    mapping: dict[str, str] = _read(map_path) if (not fresh and map_path.exists()) else {}
    aliases_all = _read(core / "aliases.json") if (core / "aliases.json").exists() else {}
    alias_map: dict[str, str] = {}  # a retired id (aliases.json) used by a staged season points at the kept core record
    for kind, fname in KIND_FILE.items():
        core_recs = _read(core / fname)
        have = _ids(core_recs)
        for old_id, kept in (aliases_all.get(kind) or {}).items():
            if old_id in need[kind] and kept in have and old_id not in have:
                alias_map[old_id] = kept
                need[kind].discard(old_id)
        sp = staging / fname
        staged = {r["id"]: r for r in (_read(sp) if sp.exists() else []) if isinstance(r, dict) and r.get("id")}
        todo = sorted(r for r in need[kind] if mapping.get(r, r) not in have)
        if kind == "person":
            taken = have | set(staged) | set(mapping.values())
            fresh_map = _plan_renames(staged, [r for r in todo if r in staged and r not in mapping], taken)
            mapping.update(fresh_map)
            res.renamed.update(fresh_map)
        for rid in todo:
            if rid in staged:
                rec = dict(staged[rid])
                if kind == "person" and rid in mapping:
                    rec["id"] = mapping[rid]
                core_recs.append(rec)
                res.added[kind].append(rid)
            else:
                res.blockers.append(f"{kind} `{rid}` is used by seasons/{season} but is in neither core nor staging")
        if res.added[kind]:
            _write(core / fname, core_recs)
    if alias_map:
        for name in SEASON_FILES:  # retired ids in the copied season files become the kept ids; staged files untouched
            f = core / "seasons" / season / name
            if f.exists():
                data = _rewrite_ids(_read(f), alias_map)
                if name == "squads.json":  # a squad that named both the retired and the kept id keeps the man once
                    for sq in data:
                        if isinstance(sq, dict) and isinstance(sq.get("players"), list):
                            sq["players"] = list(dict.fromkeys(sq["players"]))
                _write(f, data)
    if mapping:
        _write(map_path, dict(sorted(mapping.items())))
        for name in SEASON_FILES:  # the copied season files point at the new ids; the staged ones are untouched
            f = core / "seasons" / season / name
            if f.exists():
                _write(f, _rewrite_ids(_read(f), mapping))
    _apply_era(core, staging, season, res)
    if season in START_SEASONS:
        manifest = _read(core / "pack.json")
        if season not in manifest.setdefault("startSeasons", []):
            manifest["startSeasons"].append(season)
            _write(core / "pack.json", manifest)
    # staged English history text for the records just added
    tp = staging / "text" / "en" / "history.json"
    if tp.exists():
        staged_text, core_text = _read(tp), _read(core / "text" / "en" / "history.json")
        for kind in ("club", "person"):
            for rid in res.added[kind]:
                body = staged_text.get(kind, {}).get(rid)
                if body is not None:
                    core_text.setdefault(kind, {})[mapping.get(rid, rid) if kind == "person" else rid] = body
        _write(core / "text" / "en" / "history.json", core_text)

    if generate:
        _generate(core, season, {mapping.get(r, r) for r in res.added["person"]}, res, squad_target,
                  shipped=shipped_fillers(root, season), strength=strength)
        _generate_capacity(core, staging, season, res)
    keep_capacity_steps65(out, staging)
    res.numbered = len(assign_ids.assign(out, write=True, strict=False))
    before = season_rules.STRICT_SQUAD_DUPLICATES
    season_rules.STRICT_SQUAD_DUPLICATES = before or strict  # --strict: the PACK-89 flip, tried on the copy only
    try:
        rep = validate.validate(out)
    finally:
        season_rules.STRICT_SQUAD_DUPLICATES = before
    res.errors, res.warnings = list(rep.errors), list(rep.warnings)
    return res


def _pack_squad_target(root: Path, season: str) -> int:
    """`squadTarget` of the shipped pack under `root` that lists `season` (gen_fill.squad_target: default 11)."""
    for pj in sorted(root.glob("*/pack.json")):
        try:
            man = _read(pj)
        except ValueError:
            continue
        if season in (man.get("seasons") or []):
            return gen_fill.squad_target(man)
    return gen_fill.MEN_TARGET


# the note every squad generator writes: "Generated filler for <club> <season> (" (here, fill_pack_squads) and
# "Generated man for <club> <season> (" (build_start_pack)
_FILLER_NOTE = re.compile(r"^Generated (?:filler|man) for (\S+) (\S+) \(")
_GEN_NUM = re.compile(r"-g(\d+)$")


def shipped_fillers(root: Path, season: str) -> dict[str, list[dict]]:
    """FIX-FILLER-IDS: the generated fillers the shipped packs under `root` (core and season-*) already hold for `season`,
    by club, in slot order (their order in the shipped squads.json, then people.json order). A re-promotion reuses them,
    so a filler keeps his id (ids.json stays append-only without churn; a save naming him still finds him)."""
    recs: dict[str, tuple] = {}  # id -> (record, club)
    for pp in sorted(root.glob("*/people.json")):
        for p in _read(pp):
            m = _FILLER_NOTE.match(str(p.get("notes", ""))) if isinstance(p, dict) and p.get("generated") else None
            if m and m.group(2) == season:
                recs.setdefault(p["id"], (p, m.group(1)))
    out: dict[str, list[dict]] = {}
    seen: set = set()

    def add(club, pid):
        if pid in recs and pid not in seen and recs[pid][1] == club:
            seen.add(pid)
            out.setdefault(club, []).append(recs[pid][0])

    for sp in sorted(root.glob(f"*/seasons/{season}/squads.json")):
        for sq in _read(sp):
            for pid in (sq.get("players") or []) if isinstance(sq, dict) else []:
                add(sq.get("club"), pid)
    for pid, (_, club) in recs.items():  # a shipped filler no shipped squad lists keeps his slot, after the listed ones
        add(club, pid)
    return out


def _generate(core: Path, season: str, added: set, res: Result, squad_target: int = gen_fill.MEN_TARGET,
              shipped: dict | None = None, strength: dict | None = None) -> None:
    """GATE-GEN (D65): label-and-fill the promoted season. A man added by this promotion without an exact birth gets a
    generated one (`generated: true`), a squad man without a rating gets a generated rating, and a squad with fewer than
    `squad_target` men (pack.json `squadTarget`, default 11) is topped up with generated men (fill_squad's name pool). Sourced values are never overwritten.
    FIX-FILLER-IDS: the top-up first reuses the club's shipped fillers for the season (`shipped`, from shipped_fillers)
    slot by slot, so their ids never change; only slots beyond them get new ids (`-g<n>`, n above every -g number taken)."""
    people = _read(core / "people.json")
    by_id = {p["id"]: p for p in people}
    sq_path = core / "seasons" / season / "squads.json"
    if not sq_path.exists():
        return
    squads = _read(sq_path)
    clubs = {c["id"]: c for c in _read(core / "clubs.json")}
    taken = set(by_id)
    ids_path = core / "ids.json"
    if ids_path.exists():  # a numbered or retired id is never minted again
        reg = _read(ids_path)
        taken |= set((reg.get("ids") or {}).get("person") or {}) | set((reg.get("retired") or {}).get("person") or [])
    shipped = shipped or {}
    taken |= {p["id"] for men in shipped.values() for p in men}
    next_g = 1 + max((int(m.group(1)) for m in map(_GEN_NUM.search, taken) if m), default=0)
    for sq in squads:
        # men counted toward the 11: those not already generated, taken BEFORE a generated birth marks a real man
        sourced = [pid for pid in sq.get("players") or [] if not (by_id.get(pid) or {}).get("generated")]
        for pid in sq.get("players") or []:
            p = by_id.get(pid)
            b = gen_fill.birth_for(p, season) if p and pid in added else None
            if b:
                p["born"] = b
                p["generated"] = True
                p["notes"] = (p.get("notes", "") + " " + gen_fill.BIRTH_NOTE).strip()
                res.generated["births"] += 1
        need = gen_fill.topup_count(len(sq.get("players") or []), squad_target)  # GEN-WAR2: staged generated men count too
        crec = clubs.get(sq.get("club")) or {}
        country = crec.get("country", "england")
        try:
            firsts, lasts = fill_squad.name_pool(country, int(season[:4])) if need else ([], [])
        except SystemExit:
            need = 0
        reuse = [p for p in shipped.get(sq.get("club"), []) if p["id"] not in (sq.get("players") or [])][:need]
        for p in reuse:  # FIX-FILLER-IDS: the shipped filler of this slot keeps his id and record
            if p["id"] not in by_id:
                rec = json.loads(json.dumps(p))
                people.append(rec)
                by_id[rec["id"]] = rec
            sq.setdefault("players", []).append(p["id"])
            res.generated["men"] += 1
        need -= len(reuse)
        rng = random.Random(f"gen_topup|{sq.get('club')}|{season}")
        for _ in range(need):
            while True:
                first, last = rng.choice(firsts), rng.choice(lasts)
                pid = f"{fill_squad.slug(first)}-{fill_squad.slug(last)}-g{next_g}"
                next_g += 1
                if pid not in taken:
                    break
            taken.add(pid)
            rec = {"id": pid, "firstName": first, "lastName": last, "born": "1865", "country": country,
                   "confidence": "placeholder", "generated": True,
                   "sources": [u for u in crec.get("sources", []) if u][:1]
                              or ["https://en.wikipedia.org/wiki/Football_League_(1888-89)"],
                   "notes": f"Generated filler for {sq.get('club')} {season} (D65, tools/data/gen_fill.py): not a real man."}
            rec["born"] = gen_fill.birth_for(rec, season)
            people.append(rec)
            by_id[pid] = rec
            sq.setdefault("players", []).append(pid)
            res.generated["men"] += 1
        # positions: the squad's needs first (2-3-5 via fill_squad.shortest_slot); a sourced position is never overwritten
        positions = sq.setdefault("positions", {})
        count = {slot: 0 for slot in fill_squad.ORDER}
        for pid, spec in positions.items():
            if spec.get("position") in count:
                count[spec["position"]] += 1
        for pid in sq.get("players") or []:
            if pid not in positions:
                slot = fill_squad.shortest_slot(count)
                count[slot] += 1
                positions[pid] = {"position": slot, "source": gen_fill.POSITION_SOURCE}
                res.generated["positions"] += 1
        ratings = sq.setdefault("ratings", {})
        for pid in sq.get("players") or []:
            if pid not in ratings:
                ratings[pid] = gen_fill.rating_for(pid, season, (strength or {}).get(sq.get('club')))
                res.generated["ratings"] += 1
    _write(core / "people.json", people)
    _write(sq_path, squads)


def _generate_capacity(core: Path, staging: Path, season: str, res: Result) -> None:
    """D67: a ground the season's squads use that has no sourced capacity (no core `capacity`, no ground-history capacity
    for the season, no earlier capacityHistory step) gets a generated `capacityHistory` step (confidence `placeholder`,
    notes starting `generated`): from the dated record attendance, else stand figures, else the era baseline."""
    sq_path = core / "seasons" / season / "squads.json"
    if not sq_path.exists():
        return
    used = {sq.get("ground") for sq in _read(sq_path) if sq.get("ground")}
    grounds = _read(core / "grounds.json")
    proposed = staging / "proposed"
    rows = []
    for f in sorted(proposed.glob("ground_history_*.json")) if proposed.exists() else []:
        d = _read(f)
        rows += [r for r in (d.get("rows", []) if isinstance(d, dict) else d) if isinstance(r, dict)]
    sourced_gh = {r.get("ground") for r in rows if r.get("season") == season and isinstance(r.get("capacity"), (int, float))}
    year, changed = int(season[:4]), False
    for g in grounds:
        if g.get("id") not in used or g["id"] in sourced_gh or isinstance(g.get("capacity"), (int, float)):
            continue
        hist = g.get("capacityHistory") or []
        if hist:  # a step (sourced, or generated by an earlier chained season) already applies
            continue
        g["capacityHistory"] = hist
        cap, basis = gen_fill.capacity_for(g["id"], season, gen_fill.record_attendance(rows, g["id"], season, g),
                                           gen_fill.stand_total(rows, g["id"], season))
        hist.append({"from": year, "capacity": cap, "confidence": "placeholder",
                     "notes": f"{gen_fill.CAP_NOTE} Basis: {basis}."})
        res.generated["capacities"] += 1
        changed = True
    if changed:
        _write(core / "grounds.json", grounds)


def keep_capacity_steps65(out: Path, staging: Path) -> int:
    """FIX-CAP65b (D31): the copy rewrites shared ground records from a gamedata root that may predate the START65-05 /
    RP-30 1965 `capacityHistory` steps (PACK-97 merged an old copy over them). Re-apply the steps on the copy, never on
    staging (a non-placeholder step stays; a placeholder one is refreshed). Returns the steps written."""
    rows = _read(staging / "proposed" / fill_grounds.SETUP65) if (staging / "proposed" / fill_grounds.SETUP65).exists() else []
    if not rows:
        return 0
    return len(fill_grounds.apply_capacities_1965(rows, out / "_no_staging", out, write=True))


def render(season: str, res: Result, out: Path) -> list[str]:
    lines = [f"PACK dry run {season} -> {out}",
             f"  season files copied: {', '.join(res.files) or 'none'}",
             "  records added from staging: " + ", ".join(f"{len(v)} {k}" for k, v in res.added.items()),
             f"  placeholder person ids renamed: {len(res.renamed)}; era events applied: {', '.join(res.era_events) or 'none'}",
             f"  generated (D65): {res.generated['births']} births, {res.generated['men']} men, {res.generated['ratings']} ratings, {res.generated['positions']} positions, {res.generated['capacities']} ground capacities",
             f"  runtime numbers assigned on the copy: {res.numbered}"]
    lines += [f"BLOCKER {b}" for b in res.blockers]
    lines += [f"ERROR   {e}" for e in res.errors]
    if res.warnings:
        import staging
        lines.append("warnings by kind:")
        lines += staging.summarise(res.warnings, False)[:12]
    lines.append(f"{len(res.blockers)} blockers, {len(res.errors)} validator errors, {len(res.warnings)} warnings")
    return lines


def run(season: str, staging: Path, root: Path, out: Path, strict: bool = False, generate: bool = True,
        squad_target: int | None = None, strength: dict | None = None) -> int:
    """`season` may be one season or a comma list (`1889-90,1890-91,1892-93`): chained in order on ONE copy."""
    seasons = [x.strip() for x in season.split(",") if x.strip()]
    bad = 0
    for i, s in enumerate(seasons):
        res = promote_season(s, staging, root, out, strict, fresh=(i == 0), generate=generate, squad_target=squad_target, strength=strength)
        print("\n".join(render(s, res, out)))
        bad |= 1 if res.blockers or res.errors else 0
    if (out / "core" / "clubs.json").exists():
        _strip_unknown_to_java(out / "core")  # only at the end: later seasons still validate with the field
    return bad


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--season", required=True, help="one season, or a comma list chained in order on one copy")
    ap.add_argument("--dry-run", action="store_true", required=True, help="always: the real core is never written")
    ap.add_argument("--out", type=Path, required=True, help="folder for the temp gamedata copy (replaced)")
    ap.add_argument("--staging", type=Path, default=DEFAULT_STAGING)
    ap.add_argument("--root", type=Path, default=validate.DEFAULT_ROOT, help="the gamedata folder holding core")
    ap.add_argument("--strict", action="store_true", help="STRICT_SQUAD_DUPLICATES on for the validation")
    ap.add_argument("--squad-target", type=int, default=None, help="men per squad (default: pack.json squadTarget of the shipped pack, else 11)")
    ap.add_argument("--no-generate", action="store_true", help="skip the D65 generated fill (births, ratings, 11 men)")
    ap.add_argument("--strength", type=Path, default=None, help="club_strength json: generated men are banded by club percentile (START65-02)")
    a = ap.parse_args(argv)
    return run(a.season, a.staging, a.root, a.out, a.strict, not a.no_generate, a.squad_target,
               gen_fill.load_strength(a.strength) if a.strength else None)


if __name__ == "__main__":
    sys.exit(main())
