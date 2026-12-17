"""The staging pack tool (D42, D44): every PM step of docs/data/staging/PLAN.md "The loop" in one command.

Subcommands (each takes --staging DIR; validate also --root DIR, the gamedata folder holding core):
  fold <id> [--dry-run]            fold staging/incoming/<id> into the top-level files, then delete the folder
  corrections [--dry-run]          apply proposed/staging_corrections.json (once; entries get "applied": true)
  dedupe [--probable] [--dry-run]  apply proposed/dedupe.json (certain pairs; --probable adds probable ones)
  es-fixes [--lang es] [--dry-run] apply proposed/<lang>_history_fixes.json to text/<lang>/history.json
  split-club <old> --season-map S=NEW[,S=NEW...] [--retire-note TEXT] [--dry-run]
                                   move <old>'s squads (per season) and official rows (by their `from` year) to the
                                   clubs that really played then; the old club record stays (retire it by a note)
  promote --season S --dry-run --out DIR [--strict]
                                   PREP-DRY: one staged season + the records it needs into a temp copy of gamedata at
                                   DIR (ids assigned on the copy, full validate; --strict = STRICT_SQUAD_DUPLICATES)
  status                           print the README status table
  validate --pack-ready <season|all>
                                   VAL-03: what each 1889-90..1892-93 pack still lacks (no full validation; exit 0)
  validate [--incoming ID] [--by-batch] [--all-warnings] [--promote-dry-run]
                                   merge staging into a temp copy of core and run validate.py: errors and a summary
                                   by default; --by-batch groups the warnings per file/season and kind with counts
                                   (with --incoming, the warnings that batch adds are listed apart)
Exit 1 when validate finds an error or a step cannot run. The old scripts (fold_incoming.py, apply_corrections.py,
apply_dedupe.py, staging_status.py, validate_staging.py) are thin wrappers around this file.
"""
from __future__ import annotations

import argparse
import collections
import contextlib
import copy
import datetime
import json
import re
import shutil
import sys
import tempfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import assign_ids  # noqa: E402
import evidence_rules  # noqa: E402
import packcopy  # noqa: E402
import validate  # noqa: E402

DEFAULT_STAGING = HERE.parents[1] / "docs" / "data" / "staging"
LIST_FILES = ["clubs.json", "grounds.json", "people.json", "era/events.json", "competitions.json"]
LINK_FILES = ["institutions.json", "club_links.json"]  # DATA-INST: new kinds; core has none yet, so only additions
TEXT_FILE = "text/en/history.json"
PROVENANCE_FILE = "economy_provenance.json"  # ECON-01 sidecar: per-field status/sources of the season economy and contracts
PLACE_KINDS = {"city", "town", "village", "district"}
PLACE_FIELDS = {"id", "name", "kind", "area", "country", "population", "lat", "lon", "confidence", "sources", "notes",
                "replaces"}
PLACE_CONFIDENCE = {"verified", "unverified", "placeholder"}
SLUG = re.compile(r"^[a-z0-9]+(-[a-z0-9]+)*$")
CORRECTION_FILES = {"person": "people.json", "place": "places.json", "club": "clubs.json", "ground": "grounds.json",
                    "event": "era/events.json"}


# ---------------------------------------------------------------------------------------------------------- io
def read(path: Path):
    return json.loads(path.read_text(encoding="utf-8"))


def dump(data) -> str:
    return json.dumps(data, indent=2, ensure_ascii=False) + "\n"


def write(path: Path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(dump(data), encoding="utf-8", newline="\n")


def write_people(path: Path, people: list):
    """The one canonical staging people.json writer (START65 fill tools, gen_war): sorted by id (stable), indent 2, LF,
    trailing newline. A fill tool's output then never depends on append order, so any tool order converges."""
    write(path, sorted(people, key=lambda p: p["id"]))


REPOINT_DIRS = ("seasons", "world", "era")


def merged_ids(staging: Path) -> dict:
    """{dropped id: surviving id} from the applied merges of proposed/dedupe.json whose drop is no longer a staged person,
    chains (a -> b -> c) followed to the end."""
    dpath = staging / "proposed" / "dedupe.json"
    if not dpath.exists():
        return {}
    entries = read(dpath)
    if isinstance(entries, dict):
        entries = list(entries.get("pairs") or entries.get("dedupe") or entries.get("corrections") or [])
    staged = {p["id"] for p in read(staging / "people.json")}
    redirect = {e["drop"]: e["keep"] for e in entries
                if e.get("applied") and e.get("mode") != "remove-squad-entries-only" and e.get("drop")
                and e.get("keep") and e["drop"] not in staged and e["drop"] != e["keep"]}
    out = {}
    for drop in redirect:
        pid, seen = drop, set()
        while pid in redirect and pid not in seen:
            seen.add(pid)
            pid = redirect[pid]
        out[drop] = pid
    return out


def _repoint(node, mapping: dict):
    """Exact string values and dict keys found in `mapping` are replaced (a list of ids keeps the first of any duplicate it
    gets; a dict key already holding the kept id keeps its own value). Returns (new node, changed)."""
    if isinstance(node, str):
        return (mapping[node], True) if node in mapping else (node, False)
    if isinstance(node, list):
        out, changed = [], False
        for x in node:
            y, c = _repoint(x, mapping)
            changed |= c
            out.append(y)
        if changed and all(isinstance(x, str) for x in out):
            out = list(dict.fromkeys(out))
        return out, changed
    if isinstance(node, dict):
        vals, changed = {}, False
        for k, v in node.items():
            vals[k], c = _repoint(v, mapping)
            changed |= c or k in mapping
        if not changed:
            return node, False
        kept = {k for k in node if k not in mapping}  # a key already holding the kept id keeps its own value
        out = {}
        for k in node:
            if k in mapping:
                if mapping[k] not in kept:
                    out.setdefault(mapping[k], vals[k])
            else:
                out[k] = vals[k]
        return out, True
    return node, False


def repoint_merged(staging: Path, mapping: dict | None = None, write_files: bool = True) -> list:
    """Re-point EVERY staging reference (seasons, world, era, the top-level data files and proposed/officials.json; never
    people.json or the other proposals) of a merged/renamed person id to the id that survives. `mapping` defaults to
    `merged_ids` (every applied dedupe row). The rename tools (BIRTH65-ID, ARG65-SQ-LINK, DEDUPE65) call it after writing
    their dedupe rows, so a man renamed for one season is never left dangling in another. Returns the changed files."""
    mapping = merged_ids(staging) if mapping is None else mapping
    if not mapping:
        return []
    files = [f for d in REPOINT_DIRS for f in sorted((staging / d).rglob("*.json"))]
    files += [f for f in sorted(staging.glob("*.json")) if f.name != "people.json"]
    off = staging / "proposed" / "officials.json"
    if off.exists():
        files.append(off)
    changed = []
    for f in files:
        data, c = _repoint(read(f), mapping)
        if c:
            changed.append(f)
            if write_files:
                write(f, data)
    return changed


def union(a: list, b: list) -> list:
    out = list(a)
    out.extend(x for x in b if x not in out)
    return out


def season_start(season: str) -> int | None:
    """1893 -> 1893, 1892-93 -> 1892; None for anything else."""
    m = re.match(r"^(\d{4})(?:-\d{2,4})?$", season)
    return int(m.group(1)) if m else None


# ---------------------------------------------------------------------------------------------------------- fold
def key_of(rec):
    # A correction row is one field of one record: (kind, id, field, new) is its identity, so two fixes of the same
    # man (born + country) both survive the fold, and two different values for one field apply in order.
    if "field" in rec and "new" in rec:
        return (rec.get("kind", "person"), rec.get("id"), rec.get("field"),
                json.dumps(rec.get("new"), sort_keys=True, ensure_ascii=False))
    # A dedupe row is one (keep, drop, mode) decision.
    if "drop" in rec or "keep" in rec:
        return ("dedupe", rec.get("keep"), rec.get("drop"), rec.get("mode"))
    # An official row is one role of one person at one body/club.
    if "person" in rec and "role" in rec:
        return (rec.get("person"), rec.get("club") or rec.get("body"), rec.get("role"), rec.get("from"))
    # A per-man-per-season sidecar row (D61 evidence, positions) is one man at one club in one season; without this the
    # fallback below keyed it by club and the fold collapsed a whole squad into one row (R-702, 2026-12-04).
    if "person" in rec and "season" in rec and "standing" not in rec:
        return ("person-season", rec.get("person"), rec.get("club"), rec.get("season"),
                rec.get("nameAsPrinted") or rec.get("name") or rec.get("printedName"))
    # An economy evidence row (economy_R-*.json) is one item of one club in one season; keyed by club alone the fold kept
    # one row per club (R-732 lost an Everton row; R-704 had to be placed by hand, 2026-12-04).
    if "item" in rec and "season" in rec:
        return ("economy-item", rec.get("season"), rec.get("club"), rec.get("item"),
                json.dumps(rec.get("printed"), ensure_ascii=False))
    # A field-value row of a record (bodies_R-*.json: {id, field, value, printed}) is one fact; keyed by id alone the fold
    # kept one row per body (R-734: 21 rows became 3, 2026-12-04).
    if "id" in rec and "field" in rec:
        return ("field-value", rec.get("id"), rec.get("field"),
                json.dumps(rec.get("value"), sort_keys=True, ensure_ascii=False),
                json.dumps(rec.get("printed"), ensure_ascii=False))
    if rec.get("standing") and rec.get("country") and not rec.get("id") and not rec.get("club"):
        return ("band", rec.get("standing"), rec.get("country"))  # WAGE-NOCAP-SCO: a country-scoped band
    return rec.get("id") or rec.get("club") or rec.get("standing")  # season economy/contracts bands: one per standing


def merge_record(top: dict, inc: dict, squad: bool = False) -> tuple[dict, bool]:
    """(merged record, differs). The top-level record wins; sources (and squad players and moves) are unioned."""
    out = copy.deepcopy(top)
    differs = False
    for k, v in inc.items():
        if k == "sources":
            out["sources"] = union(out.get("sources", []), v)
        elif k in ("players", "moves") and squad:
            out[k] = union(out.get(k, []), v)
        elif k == "notes":
            old = out.get("notes")
            if not old:
                out["notes"] = v
            elif v and v not in old:
                out["notes"] = old + " " + v
                differs = True
        elif k not in out:
            out[k] = copy.deepcopy(v)
        elif out[k] != v:
            differs = True
    return out, differs


def fold_list(top: list, inc: list, where: str, conflicts: list, stats: dict, squad: bool = False) -> list:
    out = list(top)
    index = {key_of(r): i for i, r in enumerate(out) if isinstance(r, dict)}
    for rec in inc:
        if not isinstance(rec, dict) or key_of(rec) is None:
            conflicts.append(f"{where}: an incoming record has no id (appended unchanged)")
            out.append(rec)
            continue
        k = key_of(rec)
        if k not in index:
            index[k] = len(out)
            out.append(rec)
            stats["new"] += 1
        elif out[index[k]] == rec:
            stats["identical"] += 1
        else:
            old = out[index[k]]
            merged, differs = merge_record(old, rec, squad)
            # A later lane may prove a probable dedupe pair: take the upgrade (and let `dedupe` run it again).
            if k[0] == "dedupe" and rec.get("confidence") == "certain" and old.get("confidence") != "certain":
                merged["confidence"] = "certain"
                merged.pop("applied", None)
            if squad and len(merged.get("players", [])) > len(old.get("players", [])):
                stats["merged"] += 1
            if differs or (not squad and merged != old):
                stats["differing"] += 1
                conflicts.append(f"{where}: `{k}` differs from the top-level record (top-level kept, sources/notes merged)")
            elif merged == old:
                stats["identical"] += 1
            out[index[k]] = merged
    return out


def body_len(body) -> int:
    return len(json.dumps(body, ensure_ascii=False))


def fold_text(top: dict, inc: dict, where: str, conflicts: list, stats: dict) -> dict:
    out = copy.deepcopy(top)
    for kind, table in inc.items():
        if not isinstance(table, dict):
            conflicts.append(f"{where}: `{kind}` is not an object of ids (skipped)")
            continue
        dest = out.setdefault(kind, {})
        for rid, body in table.items():
            if rid not in dest:
                dest[rid] = body
                stats["new"] += 1
            elif dest[rid] == body:
                stats["identical"] += 1
            else:
                old = dest[rid]
                keep = copy.deepcopy(body if body_len(body) > body_len(old) else old)
                if isinstance(old, dict) and isinstance(body, dict) and (old.get("sources") or body.get("sources")):
                    keep["sources"] = union(old.get("sources", []), body.get("sources", []))
                dest[rid] = keep
                stats["differing"] += 1
                conflicts.append(f"{where}: {kind} `{rid}` differs (the longer text kept, sources unioned)")
    return out


def research_name(fid: str) -> str:
    name = fid.upper()
    return "RESEARCH_" + (name.replace("-", "_") if any(c.isalpha() for c in name) else name) + ".md"


class Result:
    def __init__(self):
        self.outputs: dict[str, object] = {}  # relative path -> JSON data to write (changed files only)
        self.texts: dict[str, str] = {}  # file name -> markdown to write
        self.conflicts: list[str] = []
        self.stats: dict[str, dict] = {}
        self.errors: list[str] = []


def dropped_ids(staging: Path) -> dict:
    """{drop: keep} for every applied merge in proposed/dedupe.json (not `remove-squad-entries-only`)."""
    dpath = staging / "proposed" / "dedupe.json"
    if not dpath.exists():
        return {}
    entries = read(dpath)
    if isinstance(entries, dict):
        entries = list(entries.get("pairs") or entries.get("dedupe") or entries.get("corrections") or entries.get("rows") or [])
    return {e["drop"]: e.get("keep") for e in entries if isinstance(e, dict) and e.get("applied")
            and e.get("mode") != "remove-squad-entries-only" and e.get("drop")}


def fold(staging: Path, fid: str) -> Result:
    """Compute the fold of staging/incoming/<fid>; writes nothing."""
    res = Result()
    inc = staging / "incoming" / fid
    if not inc.is_dir():
        res.errors.append(f"no incoming folder: {inc}")
        return res
    dropped = dropped_ids(staging)
    for f in sorted(inc.rglob("*.json")):
        rel = f.relative_to(inc).as_posix()
        stats = res.stats[rel] = {"new": 0, "identical": 0, "differing": 0, "merged": 0}
        try:
            data = read(f)
        except ValueError as e:
            res.errors.append(f"{rel}: not valid JSON ({e})")
            continue
        top_path = staging / rel
        top = read(top_path) if top_path.exists() else None
        # A proposal file with no top-level copy yet is copied verbatim: keyed by `key_of` its per-row lists (coach spells,
        # president terms: one club, many rows) collapsed into one row per club (RB3-ARG-COACH 461 -> 50, 2026-12-10).
        if rel.startswith("proposed/") and top is None:
            rows = data.get("corrections") if isinstance(data, dict) else data
            if isinstance(rows, list):  # an incoming correction is never applied yet (see below)
                rows[:] = [{k: v for k, v in r.items() if k != "applied"} if isinstance(r, dict) and "field" in r
                           and "new" in r else r for r in rows]
            res.outputs[rel] = data
            stats["new"] += len(data) if isinstance(data, list) else 1
            continue
        # Lanes sometimes wrap a proposed list as {note, corrections: [...]}: fold the list inside.
        if rel.startswith("proposed/"):
            if isinstance(data, dict) and isinstance(data.get("corrections"), list):
                data = data["corrections"]
            if isinstance(top, dict) and isinstance(top.get("corrections"), list):
                top = top["corrections"]
            # ... or a club list as {batch, clubs: [...]} (RB3-ARG-REG73/REG81 new_clubs.json): kept whole, the fold
            # dropped every club in it as "differs from the top-level file" (RB3-FOLD-1210, 2026-12-10).
            if isinstance(top, list) and isinstance(data, dict) and isinstance(data.get("clubs"), list):
                data = data["clubs"]
            # An incoming correction is never applied yet: a lane copying "applied": true from its scratch run made
            # `corrections` skip it (R-508, R-744; R-747 drift review, 2026-12-04).
            if isinstance(data, list):
                data = [{k: v for k, v in r.items() if k != "applied"} if isinstance(r, dict) and "field" in r and "new" in r
                        else r for r in data]
        # A person whose id an applied dedupe merge dropped must not come back: the fold used to append it as new,
        # orphaning the merged man's corrections (105 of the 107 drifted rows, R-747). The lane must use the keep id.
        if rel == "people.json" and isinstance(data, list):
            for r in data:
                if isinstance(r, dict) and r.get("id") in dropped:
                    res.errors.append(f"people.json: `{r['id']}` was dropped by an applied dedupe merge; "
                                      f"use the kept id `{dropped[r['id']]}`")
        if rel.startswith("text/") and isinstance(data, dict):
            new = fold_text(top if isinstance(top, dict) else {}, data, rel, res.conflicts, stats)
        elif isinstance(data, list):
            if top is not None and not isinstance(top, list):
                res.errors.append(f"{rel}: the top-level file is not a list")
                continue
            squad = rel.startswith("seasons/") and f.name == "squads.json"
            new = fold_list(top or [], data, rel, res.conflicts, stats, squad)
        else:  # a whole-object file (season.json ...): copied when absent
            if top is None:
                new = data
                stats["new"] += 1
            else:
                new = top
                stats["identical" if top == data else "differing"] += 1
                if top != data:
                    res.conflicts.append(f"{rel}: differs from the top-level file (top-level kept)")
        if top is None or new != top:
            res.outputs[rel] = new
    # Any other non-JSON file (notes, proposals) is kept: copied to the same path with the batch id
    # in its name, so nothing a lane wrote is lost when the folder is deleted.
    for f in sorted(p for p in inc.rglob("*") if p.is_file() and p.suffix != ".json"):
        rel = f.relative_to(inc)
        if rel.as_posix() == "RESEARCH.md":
            continue
        res.texts[(rel.parent / f"{rel.stem}_{fid}{rel.suffix}").as_posix()] = f.read_text(encoding="utf-8")
    rm = inc / "RESEARCH.md"
    if rm.exists():
        target = staging / research_name(fid)
        old = target.read_text(encoding="utf-8") if target.exists() else ""
        text = rm.read_text(encoding="utf-8").rstrip("\n")
        if old:
            text = old.rstrip("\n") + "\n\n" + text
        res.texts[target.name] = text + "\n" + fold_section(fid, res)
    return res


def fold_section(fid: str, res: Result) -> str:
    lines = ["", f"## Fold ({fid}, {datetime.date.today().isoformat()})",
             f"- `incoming/{fid}/` folded into the top-level staging files by `tools/data/staging.py fold`; "
             "the folder is gone."]
    for rel, s in sorted(res.stats.items()):
        lines.append(f"- `{rel}`: {s['new']} new, {s['identical']} identical, {s['differing']} differing, "
                     f"{s['merged']} squads unioned")
    if res.conflicts:
        lines.append("- Conflicts (top-level record kept, sources unioned, notes appended):")
        lines += [f"  - {c}" for c in res.conflicts]
    else:
        lines.append("- No conflicts.")
    return "\n".join(lines) + "\n"


def apply_fold(staging: Path, res: Result) -> None:
    for rel, data in res.outputs.items():
        write(staging / rel, data)
    for name, text in res.texts.items():
        (staging / name).parent.mkdir(parents=True, exist_ok=True)
        (staging / name).write_text(text, encoding="utf-8", newline="\n")


def cmd_fold(args) -> int:
    res = fold(args.staging, args.id)
    for e in res.errors:
        print(f"ERROR   {e}")
    if res.errors:
        return 1
    for rel, s in sorted(res.stats.items()):
        print(f"  {rel}: {s['new']} new, {s['identical']} identical, {s['differing']} differing, "
              f"{s['merged']} squads unioned")
    for c in res.conflicts:
        print(f"  conflict: {c}")
    if args.dry_run:
        print("dry run: nothing written")
        return 0
    apply_fold(args.staging, res)
    shutil.rmtree(args.staging / "incoming" / args.id)
    inc_root = args.staging / "incoming"
    if inc_root.is_dir() and not any(inc_root.iterdir()):
        inc_root.rmdir()
    print(f"folded {args.id}: {len(res.outputs)} files written, {len(res.conflicts)} conflicts")
    return 0


# ---------------------------------------------------------------------------------------------------------- corrections
def apply_corrections(staging: Path, dry_run: bool = False) -> tuple[int, list[str]]:
    """proposed/staging_corrections.json: {kind?, id, field, old?, new, sources?} per entry. The field is set to `new`,
    `sources` are unioned into the record, the entry gets "applied": true. Returns (applied, not-applied lines)."""
    cpath = staging / "proposed" / "staging_corrections.json"
    if not cpath.exists():
        return 0, []
    corrections = read(cpath)
    if isinstance(corrections, dict):  # {note, corrections: [...]} from a lane: normalise to a plain list
        corrections = list(corrections.get("corrections", []))
        if not dry_run:
            write(cpath, corrections)
    cache: dict[str, list] = {}
    applied, missing = 0, []
    for c in corrections:
        if c.get("applied"):
            continue
        rel = CORRECTION_FILES.get(c.get("kind", "person"))
        if rel is None:
            missing.append(f"{c.get('id')}: unknown kind {c.get('kind')!r}")
            continue
        if rel not in cache:
            cache[rel] = read(staging / rel) if (staging / rel).exists() else []
        rec = next((r for r in cache[rel] if r.get("id") == c.get("id")), None)
        if rec is None:
            missing.append(f"{c.get('kind', 'person')} {c.get('id')}: not in {rel}")
            continue
        rec[c["field"]] = c["new"]
        for s in c.get("sources", []):
            if s not in rec.setdefault("sources", []):
                rec["sources"].append(s)
        c["applied"] = True
        applied += 1
    if not dry_run and applied:
        for rel, data in cache.items():
            write(staging / rel, data)
        write(cpath, corrections)
    return applied, missing


def cmd_corrections(args) -> int:
    n, missing = apply_corrections(args.staging, args.dry_run)
    for m in missing:
        print(f"  not applied: {m}")
    print(f"{'would apply' if args.dry_run else 'applied'} {n} corrections, {len(missing)} not applied")
    return 0


# ---------------------------------------------------------------------------------------------------------- dedupe
def apply_dedupe(staging: Path, probable: bool = False, dry_run: bool = False) -> tuple[int, list[str]]:
    """proposed/dedupe.json: {keep, drop, confidence: certain|probable, mode?, squads?, core?} per entry.

    A merge rewrites `drop` to `keep` in staging squads and proposed/officials.json, folds drop's sources/notes into a
    staged `keep` and removes the staged `drop` record; a core `drop` stays a proposal. `remove-squad-entries-only`
    takes one man out of the listed squads. Already applied merges re-point references of later batches."""
    dpath = staging / "proposed" / "dedupe.json"
    if not dpath.exists():
        return 0, []
    entries = read(dpath)
    if isinstance(entries, dict):
        entries = list(entries.get("pairs") or entries.get("dedupe") or entries.get("corrections") or [])
    people_path = staging / "people.json"
    people = read(people_path)
    by_id = {p["id"]: p for p in people}
    squads = {f: read(f) for f in sorted(staging.glob("seasons/*/squads.json"))}
    off_path = staging / "proposed" / "officials.json"
    officials = read(off_path) if off_path.exists() else None
    applied, notes = 0, []
    ok = {"certain", "probable"} if probable else {"certain"}
    redirect = {e["drop"]: e["keep"] for e in entries
                if e.get("applied") and e.get("mode") != "remove-squad-entries-only" and e.get("drop")
                and e.get("keep") and e["drop"] not in by_id}

    def resolve(pid: str) -> str:
        """Follow merge chains (a -> b -> c) to the surviving id; stops on a cycle."""
        seen = set()
        while pid in redirect and pid not in seen:
            seen.add(pid)
            pid = redirect[pid]
        return pid

    repointed = 0
    for data in squads.values():
        for sq in data:
            pl = sq.get("players", [])
            if any(x in redirect for x in pl):
                sq["players"] = list(dict.fromkeys(resolve(x) for x in pl))
                repointed += 1
            for mv in sq.get("moves", []):
                if mv.get("person") in redirect:
                    mv["person"] = resolve(mv["person"])
                    repointed += 1
    if isinstance(officials, list):
        for row in officials:
            if row.get("person") in redirect:
                row["person"] = resolve(row["person"])
                repointed += 1
    if repointed:
        notes.append(f"re-pointed {repointed} squad/official references to merged ids")
    for e in entries:
        if e.get("applied"):
            continue
        keep, drop = e.get("keep"), e.get("drop")
        if e.get("mode") == "remove-squad-entries-only":
            man = drop or e.get("id") or e.get("person") or keep
            if e.get("confidence") not in ok:
                notes.append(f"skipped ({e.get('confidence')}): remove {man} from squads")
                continue
            removed = 0
            for target in e.get("squads", []):
                f = staging / "seasons" / str(target.get("season")) / "squads.json"
                for sq in squads.get(f, []):
                    if sq.get("club") == target.get("club") and man in sq.get("players", []):
                        sq["players"] = [x for x in sq["players"] if x != man]
                        removed += 1
            notes.append(f"removed {man} from {removed} squad(s)")
            e["applied"] = True
            applied += 1
            continue
        if e.get("confidence") not in ok:
            notes.append(f"skipped ({e.get('confidence')}): {drop} -> {keep}")
            continue
        if drop not in by_id:
            notes.append(f"proposal only (drop is not staged): {drop} -> {keep}")
            continue
        keep = resolve(keep)  # the keep id may itself have been merged earlier (chain)
        if keep == drop:
            notes.append(f"skipped (cycle): {drop}")
            continue
        for data in squads.values():
            for sq in data:
                pl = sq.get("players", [])
                if drop in pl:
                    sq["players"] = list(dict.fromkeys(keep if x == drop else x for x in pl))
                for mv in sq.get("moves", []):
                    if mv.get("person") == drop:
                        mv["person"] = keep
        if isinstance(officials, list):
            for row in officials:
                if row.get("person") == drop:
                    row["person"] = keep
        d = by_id.pop(drop)
        if keep in by_id:
            k = by_id[keep]
            for s in d.get("sources", []):
                if s not in k.setdefault("sources", []):
                    k["sources"].append(s)
            extra = f"Merged duplicate {drop}." + (f" {d['notes']}" if d.get("notes") else "")
            k["notes"] = (k.get("notes", "") + " " + extra).strip()
        redirect[drop] = keep
        e["applied"] = True
        applied += 1
    if not dry_run and (applied or repointed):
        people[:] = [p for p in people if p["id"] in by_id]
        write(people_path, people)
        for f, data in squads.items():
            write(f, data)
        if isinstance(officials, list):
            write(off_path, officials)
        write(dpath, entries)
    return applied, notes


def cmd_dedupe(args) -> int:
    n, notes = apply_dedupe(args.staging, args.probable, args.dry_run)
    for m in notes:
        print(f"  {m}")
    print(f"{'would merge' if args.dry_run else 'merged'} {n} duplicate people")
    return 0


# ---------------------------------------------------------------------------------------------------------- es-fixes
def apply_text_fixes(staging: Path, lang: str = "es", dry_run: bool = False) -> tuple[int, int, list[str]]:
    """proposed/<lang>_history_fixes.json: [{kind, id, text}] replaces text/<lang>/history.json[kind][id] (the whole
    entry, as a lane rewrote it). Returns (changed, already equal, problems). Run twice = no change."""
    fpath = staging / "proposed" / f"{lang}_history_fixes.json"
    if not fpath.exists():
        return 0, 0, [f"no {fpath.relative_to(staging).as_posix()}"]
    fixes = read(fpath)
    tpath = staging / "text" / lang / "history.json"
    text = read(tpath) if tpath.exists() else {}
    changed, same, problems = 0, 0, []
    for fx in fixes:
        kind, rid, body = fx.get("kind"), fx.get("id"), fx.get("text")
        if not kind or not rid or not isinstance(body, dict):
            problems.append(f"bad entry {fx.get('kind')}/{fx.get('id')}: needs kind, id and a text object")
            continue
        if not isinstance(body.get("sources"), list) or not body["sources"]:
            problems.append(f"{kind}/{rid}: the text has no sources (not applied)")
            continue
        table = text.setdefault(kind, {})
        if table.get(rid) == body:
            same += 1
            continue
        table[rid] = body
        changed += 1
    if changed and not dry_run:
        write(tpath, text)
    return changed, same, problems


def cmd_es_fixes(args) -> int:
    n, same, problems = apply_text_fixes(args.staging, args.lang, args.dry_run)
    for p in problems:
        print(f"  {p}")
    print(f"{'would replace' if args.dry_run else 'replaced'} {n} {args.lang} history entries, {same} already applied")
    return 0


# ---------------------------------------------------------------------------------------------------------- split-club
def parse_season_map(values: list[str]) -> dict[str, str]:
    out: dict[str, str] = {}
    for v in values:
        for part in filter(None, (p.strip() for p in v.split(","))):
            season, sep, club = part.partition("=")
            if not sep or season_start(season.strip()) is None or not SLUG.match(club.strip()):
                raise ValueError(f"bad season map entry `{part}` (want SEASON=club-id, e.g. 1900=quilmes-cricket-club)")
            out[season.strip()] = club.strip()
    if not out:
        raise ValueError("the season map is empty")
    return out


def club_for_year(year: int, season_map: dict[str, str]) -> str:
    """The club of the latest mapped season starting on or before `year` (the first one when earlier than all)."""
    ranked = sorted((season_start(s), c) for s, c in season_map.items())
    pick = ranked[0][1]
    for start, club in ranked:
        if start <= year:
            pick = club
    return pick


def split_club(staging: Path, old: str, season_map: dict[str, str], core_root: Path = validate.DEFAULT_ROOT,
               retire_note: str | None = None, dry_run: bool = False) -> tuple[list[str], list[str]]:
    """Move squads and official rows of club `old` (a conflation of several clubs) to the right clubs.

    Squads: seasons/<s>/squads.json entries of `old` for every mapped season go to the mapped club (merged into that
    club's entry when it already has one). Officials: proposed/officials.json rows of `old` go to the club of their
    `from` year (club_for_year); row ids that contain the old id are renamed. The old club record stays; a retire
    note is appended to its notes when given. Returns (moves, notes); raises ValueError on an unknown club."""
    clubs_path = staging / "clubs.json"
    staged_clubs = read(clubs_path) if clubs_path.exists() else []
    core_clubs_path = core_root / "core" / "clubs.json"
    known = {c.get("id") for c in staged_clubs} | (
        {c.get("id") for c in read(core_clubs_path)} if core_clubs_path.exists() else set())
    for club in {old, *season_map.values()}:
        if club not in known:
            raise ValueError(f"unknown club `{club}` (stage it first)")
    if old in season_map.values():
        raise ValueError(f"`{old}` cannot be a target of its own split")
    moves, notes, changed = [], [], {}
    for f in sorted(staging.glob("seasons/*/squads.json")):
        season = f.parent.name
        data = read(f)
        olds = [sq for sq in data if sq.get("club") == old]
        if not olds:
            continue
        if season not in season_map:
            notes.append(f"seasons/{season}: {len(olds)} squad(s) of `{old}` left (season not in the map)")
            continue
        new = season_map[season]
        for sq in olds:
            target = next((x for x in data if x.get("club") == new), None)
            if target is None:
                sq["club"] = new
                moves.append(f"seasons/{season}/squads.json: `{old}` -> `{new}` ({len(sq.get('players', []))} men)")
            else:
                target["players"] = union(target.get("players", []), sq.get("players", []))
                if sq.get("sources") or target.get("sources"):
                    target["sources"] = union(target.get("sources", []), sq.get("sources", []))
                for k, v in sq.items():
                    if k not in target:
                        target[k] = v
                data.remove(sq)
                moves.append(f"seasons/{season}/squads.json: `{old}` merged into `{new}`'s entry")
        changed[f] = data
    off_path = staging / "proposed" / "officials.json"
    officials = read(off_path) if off_path.exists() else None
    if isinstance(officials, list):
        for row in officials:
            if row.get("club") != old:
                continue
            m = re.search(r"\d{4}", str(row.get("from") or ""))
            if not m:
                notes.append(f"officials `{row.get('id')}`: no `from` year, left on `{old}`")
                continue
            new = club_for_year(int(m.group()), season_map)
            row["club"] = new
            if isinstance(row.get("id"), str) and old in row["id"]:
                row["id"] = row["id"].replace(old, new)
            moves.append(f"proposed/officials.json: `{row.get('id')}` -> `{new}`")
        changed[off_path] = officials
    rec = next((c for c in staged_clubs if c.get("id") == old), None)
    if retire_note:
        if rec is None:
            notes.append(f"`{old}` is a core club: retire note not written (core is read-only)")
        elif retire_note not in (rec.get("notes") or ""):
            rec["notes"] = ((rec.get("notes") or "") + " " + retire_note).strip()
            changed[clubs_path] = staged_clubs
            moves.append(f"clubs.json: retire note added to `{old}`")
    for lang_file in sorted(staging.glob("text/*/history.json")):
        if old in read(lang_file).get("club", {}):
            notes.append(f"{lang_file.relative_to(staging).as_posix()}: club `{old}` has a text (rewrite or retire it)")
    if not dry_run:
        for f, data in changed.items():
            write(f, data)
    return moves, notes


def cmd_split_club(args) -> int:
    try:
        moves, notes = split_club(args.staging, args.old, parse_season_map(args.season_map), args.root,
                                  args.retire_note, args.dry_run)
    except ValueError as e:
        print(f"ERROR   {e}")
        return 1
    for m in moves:
        print(f"  {m}")
    for n in notes:
        print(f"  note: {n}")
    print(f"{'would move' if args.dry_run else 'moved'} {len(moves)} records off `{args.old}`")
    return 0


# ---------------------------------------------------------------------------------------------------------- status
SI_GROUNDS = {"bank-park", "barrowfield-park", "boghead-park", "celtic-park-1888", "gourlay-park", "grosvenor-park",
              "ibrox-park-1887", "millburn-park", "milltown-ground", "solitude", "strandmillis-park", "tontine-park",
              "tynecastle-park", "ulster-cricket-ground", "underwood-park", "west-march", "whitefield-park"}
SI = {"scotland", "ireland"}
STATUS_SEASONS = ("1889-90", "1890-91", "1891-92")


def status_table(staging: Path = DEFAULT_STAGING) -> str:
    """The README status table (markdown). Season rows count what that season's squads reference."""
    def rd(rel, empty):
        p = staging / rel
        return read(p) if p.exists() else empty

    people = {p["id"]: p for p in rd("people.json", [])}

    def conf(ids):
        ps = [people[i] for i in ids if i in people]
        return sum(p["confidence"] == "unverified" for p in ps), sum(p["confidence"] == "placeholder" for p in ps)

    rows = []
    for s in STATUS_SEASONS:
        sq = rd(f"seasons/{s}/squads.json", [])
        men = {m for x in sq for m in x["players"]}
        u, ph = conf(men)
        rows.append((s, len(sq), len({x.get("ground") for x in sq}), f"{len(men)} ({u}/{ph})",
                     sum(len(x["players"]) >= 11 for x in sq), "-"))
    si_people = [p["id"] for p in people.values() if p.get("country") in SI]
    u, ph = conf(si_people)
    si_clubs = {c["id"] for c in rd("clubs.json", []) if c.get("country") in SI}
    si_places = [p for p in rd("places.json", [])
                 if p.get("country") in SI or p.get("area") in ("scotland-lowlands", "ulster")]
    si_full = sum(len(x["players"]) >= 11 for t in ("1890-91", "1891-92")
                  for x in rd(f"seasons/{t}/squads.json", []) if x["club"] in si_clubs)
    rows.append(("Scotland/Ireland", len(si_clubs), len(SI_GROUNDS), f"{len(si_people)} ({u}/{ph})", si_full,
                 len(si_places)))
    lines = ["| Scope | Clubs | Grounds | People: all (staged unverified/placeholder) | Squads >= 11 men | Places |",
             "|---|---|---|---|---|---|"]
    lines += ["| " + " | ".join(str(c) for c in r) + " |" for r in rows]
    return "\n".join(lines)


def cmd_status(args) -> int:
    print(status_table(args.staging))
    return 0


# ---------------------------------------------------------------------------------------------------------- validate
def rec_key(rec):
    # season economy/contracts bands: one per standing and country (WAGE-NOCAP-SCO: a country-scoped band sits beside
    # the unscoped one of the same standing)
    if not rec.get("id") and not rec.get("club") and rec.get("standing") and rec.get("country"):
        return rec.get("standing") + "@" + rec.get("country")
    return rec.get("id") or rec.get("club") or rec.get("standing")


def founding_clubs(core: Path, season: str) -> set:
    """SCO-1890: the clubs whose core squad in this season's squads.json is their founding squad: founders of a
    competition `founded` after the season's start and in none of its editions (they enter the world later)."""
    sj = core / "seasons" / season / "season.json"
    cj = core / "competitions.json"
    if not sj.exists() or not cj.exists():
        return set()
    s = read(sj)
    start = s.get("start", "") if isinstance(s, dict) else ""
    inside = {c for e in (s.get("editions", []) if isinstance(s, dict) else []) for c in e.get("participants", [])}
    out = set()
    comps = [c for c in read(cj) if isinstance(c, dict)]
    country = {c.get("id"): c.get("country") for c in comps}
    # FOUND-DIV3: a league of a country the season already plays keeps its founders in the start world
    played = {country.get(e.get("competition")) for e in (s.get("editions", []) if isinstance(s, dict) else [])}
    for comp in comps:
        if comp.get("founded", "") > start and comp.get("country") not in played:
            entering = list(comp.get("founders", [])) + list(comp.get("leaguelessClubs", []))  # PACK-89
            out.update(c for c in entering if c not in inside)
    return out


def merge_list(core: list, staged: list, where: str, errors: list, plan: dict, founding: set = frozenset()):
    """Staged records into core's list by id (squads: by club); returns the merged list. A staged squad of a club in
    `founding` (its core squad is the one it enters with, SCO-1890) is reference only: kept out, listed as `reference`."""
    out = list(core)
    index = {rec_key(r): i for i, r in enumerate(out) if isinstance(r, dict)}
    entry = plan.setdefault(where, {"add": [], "replace": []})
    for rec in staged:
        if not isinstance(rec, dict):
            errors.append(f"{where}: a record is not an object")
            continue
        key = rec_key(rec)
        replaces = rec.get("replaces") is True
        # `possibleSameAs` (ARG67-COACH): a staging hint on a person, never a core field; build_start_pack turns it into
        # words in the notes. Checked here (an id or a list of ids), then kept out of the merged core (FIX-DATA-1210).
        hint = rec.get("possibleSameAs")
        if hint is not None and not (isinstance(hint, str) or isinstance(hint, list) and all(isinstance(x, str) for x in hint)):
            errors.append(f"{where}: `{key}`.possibleSameAs: expected an id or a list of ids")
        rec = {k: v for k, v in rec.items() if k not in ("replaces", "possibleSameAs")}
        if key in index and key in founding and not replaces:
            entry.setdefault("reference", []).append(key)
            continue
        if key in index:
            if not replaces:
                errors.append(f"{where}: `{key}` already exists in core (mark it \"replaces\": true to replace it)")
                continue
            out[index[key]] = rec
            entry["replace"].append(key)
        else:
            if replaces:
                errors.append(f"{where}: `{key}` is marked replaces but core has no such record")
            index[key] = len(out)
            out.append(rec)
            entry["add"].append(key)
    if not entry["add"] and not entry["replace"] and not entry.get("reference"):
        del plan[where]
    return out


def merge_text(core: dict, staged: dict, errors: list, plan: dict):
    out = {k: dict(v) for k, v in core.items() if isinstance(v, dict)}
    entry = plan.setdefault(TEXT_FILE, {"add": [], "replace": []})
    for kind, table in staged.items():
        if not isinstance(table, dict):
            errors.append(f"{TEXT_FILE}: `{kind}` is not an object of ids")
            continue
        for rid, body in table.items():
            replaces = isinstance(body, dict) and body.get("replaces") is True
            if isinstance(body, dict):
                body = {k: v for k, v in body.items() if k != "replaces"}
            exists = rid in out.get(kind, {})
            if exists and not replaces:
                errors.append(f"{TEXT_FILE}: {kind} `{rid}` already exists in core (mark it \"replaces\": true)")
                continue
            out.setdefault(kind, {})[rid] = body
            entry["replace" if exists else "add"].append(f"{kind}/{rid}")
    if not entry["add"] and not entry["replace"]:
        del plan[TEXT_FILE]
    return out


def check_places(places, core_areas: set, core_countries: set, errors: list):
    where = "places.json"
    if not isinstance(places, list):
        errors.append(f"{where}: expected a list of records")
        return
    seen = set()
    for i, p in enumerate(places):
        w = f"{where}[{i}]" + (f" `{p.get('id')}`" if isinstance(p, dict) and p.get("id") else "")
        if not isinstance(p, dict):
            errors.append(f"{w}: not an object")
            continue
        for f in sorted(set(p) - PLACE_FIELDS):
            errors.append(f"{w}: unknown field `{f}`")
        pid = p.get("id")
        if not isinstance(pid, str) or not SLUG.match(pid):
            errors.append(f"{w}: id must be a lower-case slug")
        elif pid in seen:
            errors.append(f"{w}: duplicate place id `{pid}`")
        else:
            seen.add(pid)
        if not isinstance(p.get("name"), str) or not p.get("name").strip():
            errors.append(f"{w}: name is required")
        if p.get("kind") not in PLACE_KINDS:
            errors.append(f"{w}: kind must be one of {sorted(PLACE_KINDS)}")
        area, country = p.get("area"), p.get("country")
        if area is None and country is None:
            errors.append(f"{w}: needs an `area` (core areas.json id) or a `country`")
        if area is not None and area not in core_areas:
            errors.append(f"{w}: unknown area `{area}`")
        if country is not None and country not in core_countries:
            errors.append(f"{w}: unknown country `{country}`")
        pop = p.get("population")
        if pop is not None:
            ok = (isinstance(pop, dict) and set(pop) == {"count", "year"} and validate.is_int(pop["count"])
                  and pop["count"] >= 0 and validate.is_int(pop["year"]) and 1000 <= pop["year"] <= 2100)
            if not ok:
                errors.append(f"{w}: population must be {{\"count\": n >= 0, \"year\": yyyy}}")
        for f, lim in (("lat", 90), ("lon", 180)):
            v = p.get(f)
            if v is not None and not (isinstance(v, (int, float)) and not isinstance(v, bool) and -lim <= v <= lim):
                errors.append(f"{w}: {f} must be a number within +-{lim}")
        if p.get("confidence") not in PLACE_CONFIDENCE:
            errors.append(f"{w}: confidence must be one of {sorted(PLACE_CONFIDENCE)}")
        src = p.get("sources")
        if not isinstance(src, list) or not src or not all(isinstance(x, str) and x.strip() for x in src):
            errors.append(f"{w}: sources must be a non-empty list of strings")


def build(staging: Path, core_root: Path, tmp: Path):
    """Merged temp tree under tmp; returns (errors, plan, root). Writes only under tmp."""
    errors: list[str] = []
    plan: dict = {}
    root = tmp / "gamedata"
    packcopy.copy_core(core_root, root)  # START-89: core only (staging merges into core; start packs hold copies)
    core = root / "core"
    manifest = read(core / "pack.json")
    files = manifest["files"]

    for f in LIST_FILES:
        sp = staging / f
        if not sp.exists():
            continue
        staged = read(sp)
        if not isinstance(staged, list):
            errors.append(f"{f}: expected a list of records")
            continue
        write(core / f, merge_list(read(core / f) if (core / f).exists() else [], staged, f, errors, plan))
        if f not in files:
            files.append(f)
    sp = staging / TEXT_FILE
    if sp.exists():
        staged = read(sp)
        if isinstance(staged, dict):
            write(core / TEXT_FILE, merge_text(read(core / TEXT_FILE), staged, errors, plan))
        else:
            errors.append(f"{TEXT_FILE}: expected an object")

    sdir = staging / "seasons"
    for season in sorted(p for p in sdir.iterdir() if p.is_dir()) if sdir.exists() else []:
        for sf in sorted(p for p in season.glob("*.json") if p.name != PROVENANCE_FILE):  # the ECON-01 sidecar is not core data
            rel = f"seasons/{season.name}/{sf.name}"
            staged = read(sf)
            target = core / rel
            if sf.name == "season.json" or not isinstance(staged, list):
                if target.exists():
                    errors.append(f"{rel}: already exists in core")
                    continue
                write(target, staged)
                plan[rel] = {"add": [season.name], "replace": []}
            else:
                if not staged and not target.exists():
                    continue  # an empty staging file adds nothing
                write(target, merge_list(read(target) if target.exists() else [], staged, rel, errors, plan,
                                         founding_clubs(core, season.name) if sf.name == "squads.json" else set()))
            if rel not in files:
                files.append(rel)
        if (core / "seasons" / season.name / "season.json").exists() and season.name not in manifest["seasons"]:
            manifest["seasons"].append(season.name)
    # DATA-INST: institutions and club links (staging root, or the WORKSTATION `proposed/` folder) go into the temp copy
    # as the core files `institutions.json` / `club_links.json`, so the full validator checks them and their refs.
    for f in LINK_FILES:
        sp = next((c for c in (staging / f, staging / "proposed" / f) if c.exists()), None)
        if sp is None:
            continue
        staged = read(sp)
        if not isinstance(staged, list):
            errors.append(f"{f}: expected a list of records")
            continue
        if staged:
            write(core / f, merge_list(read(core / f) if (core / f).exists() else [], staged, f, errors, plan))
            if f not in files:
                files.append(f)
    write(core / "pack.json", manifest)

    pf = staging / "places.json"
    if pf.exists():
        places = read(pf)
        areas = {a["id"] for a in read(core / "areas.json")}
        countries = {c["id"] for c in read(core / "countries.json")}
        check_places(places, areas, countries, errors)
        if isinstance(places, list) and places:
            plan["places.json"] = {"add": [p.get("id") for p in places if isinstance(p, dict)], "replace": []}
    return errors, plan, root


STAGING_BAND = (1, validate.MOD_BAND[1])  # the temp copy holds core alone, so it may use the country and mod bands too


@contextlib.contextmanager
def staging_numbers(root: Path):
    """The whole staging pack is numbered as if it were core, and it outgrew the core band (89 999) on 2026-12-17. Gives
    the temp copy's core the wider STAGING_BAND, for the block only; shipped packs keep validate.CORE_BAND."""
    path = root / "core" / "ids.json"
    reg = read(path)
    reg["range"] = list(STAGING_BAND)
    write(path, reg)
    old = validate.BANDS["core"]
    validate.BANDS["core"] = STAGING_BAND
    try:
        yield
    finally:
        validate.BANDS["core"] = old


def run(staging: Path = DEFAULT_STAGING, core_root: Path = validate.DEFAULT_ROOT):
    """(errors, warnings, plan) for the staging pack."""
    with tempfile.TemporaryDirectory(prefix="futtoboru-staging-") as t:
        errors, plan, root = build(staging, core_root, Path(t))
        with staging_numbers(root):
            assign_ids.assign(root, write=True, strict=False)  # numbers for the new records, temp copy only
            rep = validate.validate(root)
        ev_errors, ev_warnings = evidence_rules.check(staging)  # RAT-E2b: rating evidence files
        return errors + rep.errors + ev_errors, rep.warnings + ev_warnings, plan


def run_incoming(fid: str, staging: Path = DEFAULT_STAGING, core_root: Path = validate.DEFAULT_ROOT):
    """Like run(), with staging/incoming/<fid> folded into a temp copy of staging (nothing is written to staging)."""
    res = fold(staging, fid)
    if res.errors:
        return res.errors, [], {}
    with tempfile.TemporaryDirectory(prefix="futtoboru-fold-") as t:
        copy_dir = Path(t) / "staging"
        shutil.copytree(staging, copy_dir, ignore=shutil.ignore_patterns("incoming"))
        apply_fold(copy_dir, res)
        return run(copy_dir, core_root)


def warning_group(w: str) -> tuple[str, str]:
    """(scope, kind) of a validator warning: the file or season it is about, and the message with ids and numbers
    blanked, so the 7,000 lines of a big pack fold into a few dozen counted groups."""
    head, sep, msg = w.partition(": ")
    if not sep:
        head, msg = "", w
    scope = re.sub(r"`[^`]*`|\[\d+\]", "", head).strip()
    scope = re.sub(r"^core/", "", scope)
    scope = re.sub(r"^(seasons/[^/]+)/[^/]+\.json$", r"\1", scope)
    m = re.match(r"^season (\S+)$", scope)
    if m:
        scope = f"seasons/{m.group(1)}"
    elif scope == "person":
        scope = "people.json"
    kind = re.sub(r"`[^`]*`", "X", msg)
    kind = re.sub(r"(in \d+ squads):.*", r"\1", kind)
    kind = re.sub(r"\d+", "N", kind)
    return scope or "(pack)", kind


def summarise(warnings: list[str], by_scope: bool) -> list[str]:
    groups = collections.Counter(warning_group(w) for w in warnings)
    if not by_scope:
        kinds = collections.Counter()
        for (_scope, kind), n in groups.items():
            kinds[kind] += n
        return [f"  {n:6d}  {kind}" for kind, n in kinds.most_common()]
    lines = []
    scopes = collections.defaultdict(list)
    for (scope, kind), n in groups.items():
        scopes[scope].append((n, kind))
    for scope in sorted(scopes):
        total = sum(n for n, _k in scopes[scope])
        lines.append(f"  {scope}: {total}")
        lines += [f"    {n:6d}  {kind}" for n, kind in sorted(scopes[scope], key=lambda e: (-e[0], e[1]))]
    return lines


def cmd_validate(args) -> int:
    if args.pack_ready:  # VAL-03: a per-season promotion report; reads files only, exit 0 always
        import pack_ready
        return pack_ready.run(args.pack_ready, args.staging, args.root)
    if args.incoming:
        errors, warnings, plan = run_incoming(args.incoming, args.staging, args.root)
    else:
        errors, warnings, plan = run(args.staging, args.root)
    for e in errors:
        print(f"ERROR   {e}")
    if args.all_warnings:
        for w in warnings:
            print(f"warning {w}")
    elif warnings:
        print("warnings by file/season and kind:" if args.by_batch else "warnings by kind (--by-batch for files):")
        for line in summarise(warnings, args.by_batch):
            print(line)
    if args.incoming and not errors:
        base = collections.Counter(run(args.staging, args.root)[1])
        added = list((collections.Counter(warnings) - base).elements())
        print(f"warnings batch {args.incoming} adds: {len(added)}")
        if args.by_batch or args.all_warnings:
            for line in summarise(added, True):
                print(line)
    if args.promote_dry_run:
        print("promote dry run (nothing is written):")
        for f, d in sorted(plan.items()):
            print(f"  {f}: add {len(d['add'])}, replace {len(d['replace'])}")
            for k in d["add"]:
                print(f"    + {k}")
            for k in d["replace"]:
                print(f"    ~ {k}")
        if not plan:
            print("  nothing staged")
    print(f"{len(errors)} errors, {len(warnings)} warnings")
    return 1 if errors else 0


# ---------------------------------------------------------------------------------------------------------- main
def cmd_promote(args) -> int:
    import promote_season
    return promote_season.run(args.season, args.staging, args.root, args.out, args.strict)


def parser() -> argparse.ArgumentParser:
    common = argparse.ArgumentParser(add_help=False)
    common.add_argument("--staging", type=Path, default=DEFAULT_STAGING)
    common.add_argument("--root", type=Path, default=validate.DEFAULT_ROOT, help="the gamedata folder holding core")
    ap = argparse.ArgumentParser(prog="staging.py", description=__doc__.splitlines()[0],
                                 formatter_class=argparse.RawDescriptionHelpFormatter, epilog=__doc__)
    sub = ap.add_subparsers(dest="cmd", required=True)
    p = sub.add_parser("fold", parents=[common], help="fold staging/incoming/<id>")
    p.add_argument("id")
    p.add_argument("--dry-run", action="store_true")
    p.set_defaults(func=cmd_fold)
    p = sub.add_parser("corrections", parents=[common], help="apply proposed/staging_corrections.json")
    p.add_argument("--dry-run", action="store_true")
    p.set_defaults(func=cmd_corrections)
    p = sub.add_parser("dedupe", parents=[common], help="apply proposed/dedupe.json")
    p.add_argument("--probable", action="store_true", help="also apply 'probable' pairs")
    p.add_argument("--dry-run", action="store_true")
    p.set_defaults(func=cmd_dedupe)
    p = sub.add_parser("es-fixes", parents=[common], help="apply proposed/<lang>_history_fixes.json")
    p.add_argument("--lang", default="es")
    p.add_argument("--dry-run", action="store_true")
    p.set_defaults(func=cmd_es_fixes)
    p = sub.add_parser("split-club", parents=[common], help="move a conflated club's squads/officials")
    p.add_argument("old")
    p.add_argument("--season-map", action="append", required=True, metavar="S=CLUB[,S=CLUB]")
    p.add_argument("--retire-note", help="text appended to the old club's notes")
    p.add_argument("--dry-run", action="store_true")
    p.set_defaults(func=cmd_split_club)
    p = sub.add_parser("promote", parents=[common], help="dry-run promote one staged season into a temp gamedata copy")
    p.add_argument("--season", required=True, help="one season or a comma list, chained on one copy")
    p.add_argument("--dry-run", action="store_true", required=True)
    p.add_argument("--out", type=Path, required=True)
    p.add_argument("--strict", action="store_true")
    p.set_defaults(func=cmd_promote)
    p = sub.add_parser("status", parents=[common], help="print the README status table")
    p.set_defaults(func=cmd_status)
    p = sub.add_parser("validate", parents=[common], help="validate staging against a temp copy of core")
    p.add_argument("--incoming", metavar="ID", help="validate with staging/incoming/ID virtually folded in")
    p.add_argument("--by-batch", action="store_true", help="warnings grouped per file/season and kind")
    p.add_argument("--all-warnings", action="store_true", help="print every warning line")
    p.add_argument("--pack-ready", metavar="SEASON", help="per-season promotion report for 1889-90..1892-93 or `all` "
                   "(blockers, thin squads, missing clubs, reference CSVs); exit 0")
    p.add_argument("--promote-dry-run", action="store_true", help="print what promotion would add to core")
    p.set_defaults(func=cmd_validate)
    return ap


def main(argv: list[str] | None = None) -> int:
    args = parser().parse_args(argv)
    return args.func(args)


if __name__ == "__main__":
    sys.exit(main())
