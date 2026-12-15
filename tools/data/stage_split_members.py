"""PACK-ARG68 (D85, D68): promote the printed zone lists of a split year's first tournament from staging into the split
block of `foreign/leagues.json` (the zones stage's `members`, one list per zone, in the printed final order).

    python tools/data/stage_split_members.py            # every (league, year) of PROMOTE
    python tools/data/stage_split_members.py --check    # exit 1 when the shipped members differ from staging

Membership only (D17): the game plays its own matches; a club the career's own moves put in or out of the division is
placed by SplitYear (an unlisted club to the smaller zone, a listed club not in the division skipped). The manifest is
hand-formatted, so only the zones stage of the year's block is rewritten, in place; a second run writes the same bytes.
"""
from __future__ import annotations

import argparse
import csv
import json
import re
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
STAGING = ROOT / "docs" / "data" / "staging"
MANIFEST = ROOT / "futtoboru-core" / "src" / "main" / "resources" / "foreign" / "leagues.json"
# (manifest league id, year, staged zone tables, one glob per zone in zone order): the years whose zones are promoted.
# 1967 (RB3-ARG67R) and 1969 (RB3-ARG69R) join 1968: the sourced zones replace the snake (PACK-ARG67Z).
PROMOTE = [
    ("argentine-primera-division", 1967, ["league_table_1967_argentina-metropolitano-a_*.csv",
                                          "league_table_1967_argentina-metropolitano-b_*.csv"]),
    ("argentine-primera-division", 1968, ["league_table_1968_argentina-metropolitano-a_*.csv",
                                          "league_table_1968_argentina-metropolitano-b_*.csv"]),
    ("argentine-primera-division", 1969, ["league_table_1969_argentina-metropolitano-a_*.csv",
                                          "league_table_1969_argentina-metropolitano-b_*.csv"]),
]


def zone_members(staging: Path, globs: list) -> list:
    """One list of club ids per zone, in the printed final order (`pos`); a zone with no staged table is an error."""
    out = []
    for g in globs:
        rows = []
        for f in sorted(staging.glob(g)):
            rows += list(csv.DictReader(f.open(encoding="utf-8")))
        if not rows:
            raise SystemExit(f"no staged table for {g}")
        rows.sort(key=lambda r: int(r.get("pos") or r.get("position") or 0))
        ids = [r["club_id"] for r in rows]
        if any(not i or i.endswith("-unresolved") for i in ids):
            raise SystemExit(f"{g}: a club without an id ({ids})")
        out.append(ids)
    return out


def _zones_span(text: str, league: str, year: int):
    """The (start, end) of the zones stage object of the league's first-tournament block of `year`."""
    at = text.index(f'"id": "{league}"')
    first = text.index('"first": {', at)
    block = text.index(f'"from": "{year}"', text.index('"stages": [', first))  # the dated stage blocks, not openings
    stages = text.index('"stages": [', block)
    kind = text.index('"kind": "zones"', stages)
    start = text.rindex("{", stages, kind)
    end = text.index("}", kind) + 1
    if text.find("[", kind, end) >= 0:  # members already there: the object ends after its nested lists
        end = text.index("]\n", text.index('"members": [', kind)) + 1
        end = text.index("}", end) + 1
    return start, end


def render(stage: dict, indent: str) -> str:
    """A zones stage as the manifest writes it (one key a line, each zone's ids on one line)."""
    lines = []
    for k, v in stage.items():
        if k == "members":
            zs = [f"{indent}    {json.dumps(z, ensure_ascii=False)}" for z in v]
            lines.append(f'{indent}  "members": [\n' + ",\n".join(zs) + f"\n{indent}  ]")
        else:
            lines.append(f'{indent}  {json.dumps(k)}: {json.dumps(v, ensure_ascii=False)}')
    return "{\n" + ",\n".join(lines) + f"\n{indent}}}"


def apply(text: str, league: str, year: int, members: list) -> str:
    start, end = _zones_span(text, league, year)
    stage = json.loads(text[start:end])
    if stage.get("zones") != len(members):
        raise SystemExit(f"{league} {year}: {stage.get('zones')} zones in the manifest, {len(members)} staged")
    stage["members"] = members
    indent = re.search(r"([ ]*)$", text[:start]).group(1)
    return text[:start] + render(stage, indent) + text[end:]


def build(text: str, staging: Path = STAGING) -> str:
    for league, year, globs in PROMOTE:
        text = apply(text, league, year, zone_members(staging, globs))
    return text


def main(argv=None) -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--check", action="store_true")
    a = ap.parse_args(argv)
    text = MANIFEST.read_text(encoding="utf-8")
    made = build(text)
    if a.check:
        return 0 if made == text else 1
    if made != text:
        MANIFEST.write_text(made, encoding="utf-8", newline="\n")
    print(", ".join(f"{lg} {y}" for lg, y, _ in PROMOTE))
    return 0


if __name__ == "__main__":
    sys.exit(main())
