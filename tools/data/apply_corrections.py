"""Apply docs/data/staging/proposed/staging_corrections.json to the top-level staging files (D42).

Each entry: {kind?, id, field, old?, new, sources?}. kind is person (default), place, club, ground or event.
The field is set to `new`, `sources` are unioned into the record, and the entry is marked "applied": true so a
second run changes nothing. An entry whose id is not found stays unapplied and is reported.
Run: python tools/data/apply_corrections.py [--dry-run] [--staging DIR]
"""
import argparse
import json
from pathlib import Path

DEFAULT_STAGING = Path(__file__).resolve().parents[2] / "docs" / "data" / "staging"
FILES = {"person": "people.json", "place": "places.json", "club": "clubs.json", "ground": "grounds.json",
         "event": "era/events.json"}


def read(p: Path):
    return json.loads(p.read_text(encoding="utf-8"))


def dump(data) -> str:
    return json.dumps(data, indent=2, ensure_ascii=False) + "\n"


def apply(staging: Path, dry_run: bool = False) -> tuple[int, list[str]]:
    cpath = staging / "proposed" / "staging_corrections.json"
    if not cpath.exists():
        return 0, []
    corrections = read(cpath)
    if isinstance(corrections, dict):  # {note, corrections: [...]} from a lane: normalise to a plain list
        corrections = list(corrections.get("corrections", []))
        if not dry_run:
            cpath.write_text(dump(corrections), encoding="utf-8", newline="\n")
    cache: dict[str, list] = {}
    applied, missing = 0, []
    for c in corrections:
        if c.get("applied"):
            continue
        rel = FILES.get(c.get("kind", "person"))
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
            (staging / rel).write_text(dump(data), encoding="utf-8", newline="\n")
        cpath.write_text(dump(corrections), encoding="utf-8", newline="\n")
    return applied, missing


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--dry-run", action="store_true")
    ap.add_argument("--staging", type=Path, default=DEFAULT_STAGING)
    args = ap.parse_args()
    n, missing = apply(args.staging, args.dry_run)
    for m in missing:
        print(f"  not applied: {m}")
    print(f"{'would apply' if args.dry_run else 'applied'} {n} corrections, {len(missing)} not applied")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
