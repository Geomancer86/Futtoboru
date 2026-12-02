"""Apply docs/data/staging/proposed/dedupe.json: merge duplicate staged people into one id (D42).

Each entry: {keep, drop, confidence: certain|probable, sources?, core?: bool}. Only entries with
confidence "certain" (or "probable" with --probable) whose `drop` is a STAGED person are applied:
every reference to `drop` in staging squads (seasons/*/squads.json) and proposed/officials.json is
rewritten to `keep` (no duplicates in a squad), `drop`'s sources and notes are folded into `keep` when
`keep` is staged, and the `drop` record is removed from staging people.json. Core records are never
touched: an entry whose `drop` is a core id is reported as a proposal. Applied entries get "applied": true.
Run: python tools/data/apply_dedupe.py [--probable] [--dry-run] [--staging DIR]
"""
import argparse
import json
from pathlib import Path

DEFAULT_STAGING = Path(__file__).resolve().parents[2] / "docs" / "data" / "staging"


def read(p: Path):
    return json.loads(p.read_text(encoding="utf-8"))


def dump(data) -> str:
    return json.dumps(data, indent=2, ensure_ascii=False) + "\n"


def apply(staging: Path, probable: bool = False, dry_run: bool = False) -> tuple[int, list[str]]:
    dpath = staging / "proposed" / "dedupe.json"
    if not dpath.exists():
        return 0, []
    entries = read(dpath)
    if isinstance(entries, dict):
        entries = list(entries.get("pairs") or entries.get("dedupe") or entries.get("corrections") or [])
    people_path = staging / "people.json"
    people = read(people_path)
    by_id = {p["id"]: p for p in people}
    squad_files = sorted(staging.glob("seasons/*/squads.json"))
    squads = {f: read(f) for f in squad_files}
    off_path = staging / "proposed" / "officials.json"
    officials = read(off_path) if off_path.exists() else None
    applied, notes = 0, []
    ok = {"certain", "probable"} if probable else {"certain"}
    # Re-point squads/officials of batches folded after a merge at the kept id (the drop record is gone).
    redirect = {e["drop"]: e["keep"] for e in entries
                if e.get("applied") and e.get("mode") != "remove-squad-entries-only" and e.get("drop")
                and e.get("keep") and e["drop"] not in by_id}
    repointed = 0
    for f, data in squads.items():
        for sq in data:
            pl = sq.get("players", [])
            if any(x in redirect for x in pl):
                sq["players"] = list(dict.fromkeys(redirect.get(x, x) for x in pl))
                repointed += 1
    if isinstance(officials, list):
        for row in officials:
            if row.get("person") in redirect:
                row["person"] = redirect[row["person"]]
                repointed += 1
    if repointed:
        notes.append(f"re-pointed {repointed} squad/official references to merged ids")
    for e in entries:
        if e.get("applied"):
            continue
        keep, drop = e.get("keep"), e.get("drop")
        if e.get("mode") == "remove-squad-entries-only":
            # Not a merge: take one man out of the listed squads (he was placed at the wrong club/season).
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
        for f, data in squads.items():
            for sq in data:
                pl = sq.get("players", [])
                if drop in pl:
                    sq["players"] = list(dict.fromkeys(keep if x == drop else x for x in pl))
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
        e["applied"] = True
        applied += 1
    if not dry_run and (applied or repointed):
        people[:] = [p for p in people if p["id"] in by_id]
        people_path.write_text(dump(people), encoding="utf-8", newline="\n")
        for f, data in squads.items():
            f.write_text(dump(data), encoding="utf-8", newline="\n")
        if isinstance(officials, list):
            off_path.write_text(dump(officials), encoding="utf-8", newline="\n")
        dpath.write_text(dump(entries), encoding="utf-8", newline="\n")
    return applied, notes


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--probable", action="store_true", help="also apply 'probable' pairs")
    ap.add_argument("--dry-run", action="store_true")
    ap.add_argument("--staging", type=Path, default=DEFAULT_STAGING)
    args = ap.parse_args()
    n, notes = apply(args.staging, args.probable, args.dry_run)
    for m in notes:
        print(f"  {m}")
    print(f"{'would merge' if args.dry_run else 'merged'} {n} duplicate people")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
