"""Validate the staging pack docs/data/staging/ (D42) against a temp copy of core.

Copies the core pack to a temp dir, merges the staged records by id (an id that core already has is an error unless
the staged record says `"replaces": true`), adds staged season files, numbers the new records in the temp registry,
and runs validate.py on the result. `places.json` is not a core kind yet: it has its own checks (PLACES_DATA_PROPOSAL).

Usage:  python tools/data/validate_staging.py [--staging DIR] [--root DIR] [--incoming ID] [--promote-dry-run] [--quiet]
Exit 1 when there is any error. --incoming ID validates with incoming/ID virtually folded in (no writes). --promote-dry-run prints what promotion would add to core (writes nothing).
"""
from __future__ import annotations

import argparse
import json
import re
import shutil
import sys
import tempfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import assign_ids  # noqa: E402
import fold_incoming  # noqa: E402
import validate  # noqa: E402

DEFAULT_STAGING = HERE.parents[1] / "docs" / "data" / "staging"
LIST_FILES = ["clubs.json", "grounds.json", "people.json", "era/events.json"]
TEXT_FILE = "text/en/history.json"
PLACE_KINDS = {"city", "town", "village", "district"}
PLACE_FIELDS = {"id", "name", "kind", "area", "country", "population", "lat", "lon", "confidence", "sources", "notes",
                "replaces"}
PLACE_CONFIDENCE = {"verified", "unverified", "placeholder"}
SLUG = re.compile(r"^[a-z0-9]+(-[a-z0-9]+)*$")


def read(path: Path):
    return json.loads(path.read_text(encoding="utf-8"))


def write(path: Path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


def rec_key(rec):
    return rec.get("id") or rec.get("club")


def merge_list(core: list, staged: list, where: str, errors: list, plan: dict):
    """Staged records into core's list by id (squads: by club); returns the merged list."""
    out = list(core)
    index = {rec_key(r): i for i, r in enumerate(out) if isinstance(r, dict)}
    entry = plan.setdefault(where, {"add": [], "replace": []})
    for rec in staged:
        if not isinstance(rec, dict):
            errors.append(f"{where}: a record is not an object")
            continue
        key = rec_key(rec)
        replaces = rec.get("replaces") is True
        rec = {k: v for k, v in rec.items() if k != "replaces"}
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
    if not entry["add"] and not entry["replace"]:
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
    """Merged temp tree under tmp; returns (errors, plan, root)."""
    errors: list[str] = []
    plan: dict = {}
    root = tmp / "gamedata"
    shutil.copytree(core_root, root)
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
        for sf in sorted(season.glob("*.json")):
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
                write(target, merge_list(read(target) if target.exists() else [], staged, rel, errors, plan))
            if rel not in files:
                files.append(rel)
        if (core / "seasons" / season.name / "season.json").exists() and season.name not in manifest["seasons"]:
            manifest["seasons"].append(season.name)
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


def run(staging: Path = DEFAULT_STAGING, core_root: Path = validate.DEFAULT_ROOT):
    """(errors, warnings, plan) for the staging pack."""
    with tempfile.TemporaryDirectory(prefix="futtoboru-staging-") as t:
        errors, plan, root = build(staging, core_root, Path(t))
        assign_ids.assign(root, write=True, strict=False)  # numbers for the new records, temp copy only
        rep = validate.validate(root)
        return errors + rep.errors, rep.warnings, plan


def run_incoming(fid: str, staging: Path = DEFAULT_STAGING, core_root: Path = validate.DEFAULT_ROOT):
    """Like run(), with staging/incoming/<fid> folded into a temp copy of staging (nothing is written to staging)."""
    res = fold_incoming.fold(staging, fid)
    if res.errors:
        return res.errors, [], {}
    with tempfile.TemporaryDirectory(prefix="futtoboru-fold-") as t:
        copy = Path(t) / "staging"
        shutil.copytree(staging, copy, ignore=shutil.ignore_patterns("incoming"))
        fold_incoming.apply(copy, res)
        return run(copy, core_root)


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--staging", type=Path, default=DEFAULT_STAGING)
    ap.add_argument("--root", type=Path, default=validate.DEFAULT_ROOT, help="the gamedata folder holding core")
    ap.add_argument("--incoming", metavar="ID", help="validate with staging/incoming/ID virtually folded in")
    ap.add_argument("--promote-dry-run", action="store_true", help="print what promotion would add to core")
    ap.add_argument("--quiet", action="store_true")
    args = ap.parse_args()
    if args.incoming:
        errors, warnings, plan = run_incoming(args.incoming, args.staging, args.root)
    else:
        errors, warnings, plan = run(args.staging, args.root)
    for e in errors:
        print(f"ERROR   {e}")
    if not args.quiet:
        for w in warnings:
            print(f"warning {w}")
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


if __name__ == "__main__":
    sys.exit(main())
