"""Give new game data records their runtime number in the pack's append-only ids.json registry.

Every record with a data id (club, person, ground...) has a number in `<pack>/ids.json`; the game uses it as the
record's runtime id, so saved games keep pointing at the same records when the data is corrected. This tool only
adds: a new record gets the next free number of its pack, an existing entry is never changed, removed or reused.
A renamed record (old id kept in aliases.json) needs nothing: it inherits the old id's number.
A record removed for good: leave its entry and add its id to `retired` (by hand, in the same commit).
A record moved from a season pack into core (PACK-89) keeps the pack's number: the pack's entry stays, and core's
`moved` lists it as kind -> id -> {number, from}; core never numbers it again.

Usage:  python tools/data/assign_ids.py [--root DIR] [--check] [--mod FOLDER ...]
  --check  change nothing; exit 1 when some record has no number yet (for CI and the pre-push routine)
  --mod    MOD-01b: number a mod data pack folder (or a folder of them) read after the root's packs; a mod without
           ids.json gets the lowest free block of 10 000 numbers in the mod band (100 000-199 999). Only the mod
           folders are written. A shipped pack without ids.json gets a pack-band block (ID-SPACE, DATA_MODEL.md).
"""
from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import validate  # noqa: E402


def new_registry(taken_ranges: list[tuple[int, int]], pack: str | None = None, mod: bool = True) -> dict:
    """A registry for a pack that has none (ID-SPACE): a block of 10 000, the lowest free one of the mod band
    (100 000-199 999) for a mod, else the pack's reserved block or the next pack-band block (validate.free_block)."""
    first, last = validate.free_block(taken_ranges, pack, mod)
    return {"range": [first, last], "next": first, "ids": {kind: {} for kind in validate.KINDS}, "retired": {}}


def next_number(ranges: list, n: int) -> int | None:
    """IDS-BLOCK2: n when it lies in a range of the pack; the first number of the next range when n is one past the
    end of a full range (it rolls over); None when there is no range left."""
    for i, (a, b) in enumerate(ranges):
        if a <= n <= b:
            return n
        if n == b + 1 and i + 1 < len(ranges):
            return ranges[i + 1][0]
    return None


def add_block(reg: dict, taken: list) -> tuple[int, int]:
    """IDS-BLOCK2: gives a registry one more block of 10 000 (the next free one, validate.free_block) and returns it.
    `range` becomes a list of pairs; the old single pair stays first, no number moves."""
    first, last = validate.free_block(taken)
    reg["range"] = [list(r) for r in validate.ranges_of(reg)] + [[first, last]]
    return first, last


def assign(root: Path, write: bool = True, strict: bool = True, mods=()) -> list[str]:
    """Numbers every record that has none; returns `pack kind id -> number` lines. Writes only when `write`.
    `mods` (MOD-01b): mod pack folders read after the root's packs; then only their records are numbered."""
    s = validate.scan(root, mods)
    if s.rep.errors and strict:
        raise SystemExit("fix these data errors first:\n  " + "\n  ".join(s.rep.errors))
    numbers = validate.record_numbers(s)
    taken = [r for reg, _w in s.registries.values() for r in (validate.ranges_of(reg) or [])]
    # PACK-89: a number core keeps for a record moved in from a season pack holds that pack's block taken, also when
    # the pack itself is not loaded (a new pack never gets the block of a pack whose records core carries)
    for _pack, _kind, _low, n, _from, _where in validate.moved_entries(s):
        first = n // validate.BLOCK * validate.BLOCK
        if (first, first + validate.BLOCK - 1) not in taken:
            taken.append((first, first + validate.BLOCK - 1))
    changed: dict[str, dict] = {}
    added: list[str] = []
    last_max: dict[str, int] = {}  # per pack: the highest number in its last range (kept up to date, not rescanned)
    for pack, kind, low, _where in s.records:
        if (kind, low) in numbers or (s.mod_packs and pack not in s.mod_packs):
            continue
        if pack not in s.registries:
            reg = new_registry(taken, pack, mod=pack in s.mod_packs)
            taken.extend(validate.ranges_of(reg))
            s.registries[pack] = (reg, f"{pack}/ids.json")
        reg = s.registries[pack][0]
        rngs = validate.ranges_of(reg)
        if pack not in last_max:
            lo, hi = rngs[-1]
            last_max[pack] = max([-1] + [u for t in reg["ids"].values() for u in t.values() if lo <= u <= hi])
        n = next_number(rngs, max(reg["next"], last_max[pack] + 1))
        if n is None:
            raise SystemExit(f"pack `{pack}` has no free number left in its range {reg['range']} "
                             f"(add a block: add_block in assign_ids.py)")
        reg["ids"].setdefault(kind, {})[low] = n
        reg["next"] = n + 1
        if rngs[-1][0] <= n <= rngs[-1][1]:
            last_max[pack] = max(last_max[pack], n)
        numbers[(kind, low)] = n
        changed[pack] = reg
        added.append(f"{pack} {kind} `{low}` -> {n}")
    if write:
        for pack, reg in changed.items():
            write_registry(s.pack_dirs.get(pack, root / pack), reg)
    return added


def write_registry(pdir: Path, reg: dict):
    ids = {k: dict(sorted(reg["ids"].get(k, {}).items(), key=lambda e: e[1])) for k in validate.KINDS}
    for k, t in reg["ids"].items():  # keep any other kind as it was (the validator reports it)
        ids.setdefault(k, t)
    out = {"range": reg["range"], "next": reg["next"], "ids": ids,
           "retired": {k: v for k, v in reg.get("retired", {}).items()}}
    if reg.get("moved"):  # PACK-89: records moved in from a season pack keep that pack's number
        out["moved"] = reg["moved"]
    write_json(pdir / "ids.json", out)
    manifest_path = pdir / "pack.json"
    manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
    files = manifest.get("files", [])
    if "ids.json" not in files:
        # the file order is the load order of the records: insert, don't sort
        at = next((i for i, f in enumerate(files) if f > "ids.json"), len(files))
        manifest["files"] = files[:at] + ["ids.json"] + files[at:]
        write_json(manifest_path, manifest)


def write_json(path: Path, data):
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--root", type=Path, default=validate.DEFAULT_ROOT)
    ap.add_argument("--check", action="store_true", help="change nothing, exit 1 if a record has no number")
    ap.add_argument("--mod", type=Path, action="append", default=[], help="MOD-01b: a mod data pack folder to number")
    args = ap.parse_args()
    added = assign(args.root, write=not args.check, mods=args.mod)
    for line in added:
        print(("missing " if args.check else "added   ") + line)
    if args.check:
        print(f"{len(added)} records without a number" if added else "every record has a number")
        return 1 if added else 0
    print(f"{len(added)} numbers added")
    return 0


if __name__ == "__main__":
    sys.exit(main())
