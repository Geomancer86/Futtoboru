#!/usr/bin/env python3
"""FIX-BUILD-CHURN: the full old -> new list behind one rename-log batch row (docs/DATA_MODEL.md "Rename log").

Reads the `person` entries of the named packs' aliases.json whose old id is a staging `-1865` placeholder
(promote_season.PLACEHOLDER_ID) and writes docs/data/renames/<name>.tsv (pack, old id, new id), sorted, byte-identical
on a rerun. Usage: python tools/data/export_renames.py season-1965-66 season-1965 --name 2026-12-07-staging-1865-placeholder
"""
import argparse
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import promote_season  # noqa: E402
import validate  # noqa: E402

OUT = HERE.parents[1] / "docs" / "data" / "renames"


def rows(root: Path, packs: list) -> list:
    out = []
    for pack in packs:
        f = root / pack / "aliases.json"
        doc = json.loads(f.read_text(encoding="utf-8")) if f.is_file() else {}
        for old, new in (doc.get("person") or {}).items():
            if promote_season.PLACEHOLDER_ID.match(old):
                out.append((pack, old, new))
    return sorted(out)


def write(root: Path, packs: list, name: str, out_dir: Path = OUT) -> Path:
    out_dir.mkdir(parents=True, exist_ok=True)
    path = out_dir / f"{name}.tsv"
    lines = ["pack\told id\tnew id"] + ["\t".join(r) for r in rows(root, packs)]
    path.write_text("\n".join(lines) + "\n", encoding="utf-8", newline="\n")
    return path


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("packs", nargs="+")
    ap.add_argument("--name", required=True)
    ap.add_argument("--root", type=Path, default=validate.DEFAULT_ROOT)
    a = ap.parse_args(argv)
    path = write(a.root, a.packs, a.name)
    counts = {p: sum(1 for r in rows(a.root, [p])) for p in a.packs}
    print(f"{path}: {sum(counts.values())} renames {counts}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
