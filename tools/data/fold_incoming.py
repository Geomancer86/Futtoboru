"""Fold docs/data/staging/incoming/<id>/ into the top-level staging files (D42, PLAN.md "The loop" step 3).

Per record (by id; squads by club): new -> appended; identical -> dropped; differing -> the top-level record is kept,
`sources` are unioned, the incoming `notes` are appended when different, and the conflict is recorded. Squads of the
same club union their players (order kept, no duplicates). Text history merges per kind/id (the longer text wins,
sources unioned). `proposed/*.json` is list-merged into staging/proposed/. RESEARCH.md becomes RESEARCH_<ID>.md with a
"Fold" section listing the conflicts. The incoming folder is then deleted.

Usage:  python tools/data/fold_incoming.py <id> [--dry-run] [--staging DIR]
"""
from __future__ import annotations

import argparse
import copy
import datetime
import json
import shutil
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
DEFAULT_STAGING = HERE.parents[1] / "docs" / "data" / "staging"


def read(path: Path):
    return json.loads(path.read_text(encoding="utf-8"))


def dump(data) -> str:
    return json.dumps(data, indent=2, ensure_ascii=False) + "\n"


def key_of(rec):
    # A correction row is one field of one record: (kind, id, field) is its identity, so two fixes of the same
    # man (born + country) both survive the fold.
    if "field" in rec and "new" in rec:
        # (kind, id, field, new): two different values for one field both survive and apply in order.
        return (rec.get("kind", "person"), rec.get("id"), rec.get("field"),
                json.dumps(rec.get("new"), sort_keys=True, ensure_ascii=False))
    # A dedupe row is one (keep, drop, mode) decision.
    if "drop" in rec or "keep" in rec:
        return ("dedupe", rec.get("keep"), rec.get("drop"), rec.get("mode"))
    # An official row is one role of one person at one body/club.
    if "person" in rec and "role" in rec:
        return (rec.get("person"), rec.get("club") or rec.get("body"), rec.get("role"), rec.get("from"))
    return rec.get("id") or rec.get("club")


def union(a: list, b: list) -> list:
    out = list(a)
    out.extend(x for x in b if x not in out)
    return out


def merge_record(top: dict, inc: dict, squad: bool = False) -> tuple[dict, bool]:
    """(merged record, differs). The top-level record wins; sources (and squad players) are unioned."""
    out = copy.deepcopy(top)
    differs = False
    for k, v in inc.items():
        if k == "sources":
            out["sources"] = union(out.get("sources", []), v)
        elif k == "players" and squad:
            out["players"] = union(out.get("players", []), v)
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


def fold(staging: Path, fid: str) -> Result:
    """Compute the fold of staging/incoming/<fid>; writes nothing."""
    res = Result()
    inc = staging / "incoming" / fid
    if not inc.is_dir():
        res.errors.append(f"no incoming folder: {inc}")
        return res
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
        # Lanes sometimes wrap a proposed list as {note, corrections: [...]}: fold the list inside.
        if rel.startswith("proposed/"):
            if isinstance(data, dict) and isinstance(data.get("corrections"), list):
                data = data["corrections"]
            if isinstance(top, dict) and isinstance(top.get("corrections"), list):
                top = top["corrections"]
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
             f"- `incoming/{fid}/` folded into the top-level staging files by `tools/data/fold_incoming.py`; "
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


def apply(staging: Path, res: Result) -> None:
    for rel, data in res.outputs.items():
        p = staging / rel
        p.parent.mkdir(parents=True, exist_ok=True)
        p.write_text(dump(data), encoding="utf-8", newline="\n")
    for name, text in res.texts.items():
        (staging / name).parent.mkdir(parents=True, exist_ok=True)
        (staging / name).write_text(text, encoding="utf-8", newline="\n")


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("id", help="the folder name under staging/incoming/")
    ap.add_argument("--dry-run", action="store_true", help="print what would happen, write nothing")
    ap.add_argument("--staging", type=Path, default=DEFAULT_STAGING)
    args = ap.parse_args()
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
    apply(args.staging, res)
    shutil.rmtree(args.staging / "incoming" / args.id)
    inc_root = args.staging / "incoming"
    if inc_root.is_dir() and not any(inc_root.iterdir()):
        inc_root.rmdir()
    print(f"folded {args.id}: {len(res.outputs)} files written, {len(res.conflicts)} conflicts")
    return 0


if __name__ == "__main__":
    sys.exit(main())
