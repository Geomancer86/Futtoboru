"""POS-99: `python tools/data/carry_positions.py <season>` writes proposed/positions_POS-99_<season>.json.

A man's place on the field comes from his own article, not from the season: a staged squad man with no sourced position
row for this season takes the row (same link as its source) the nearest other season's sidecar holds for him. The rows
are written as ordinary season rows, so every `build_start_pack.py --evidence` rebuild carries them (apply_evidence
reads `proposed/positions_*.json` per season and club). Men with no sourced row anywhere stay as generated (placeholder).
Limits (WS PM): only a man's own-article (link-sourced) row; only from a season at most MAX_SEASONS seasons from the
target (positions drift); confidence low, note "carried from <season>"; never overwrites or duplicates a position the
pack already sources for the season (a this-season row in any sidecar, or a sourced position in the staged squad);
held men excluded. Deterministic; running it twice gives the same file. Never invents a position.
"""
from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import build_start_pack as bsp  # noqa: E402
import ratings_from_evidence as rfe  # noqa: E402
import validate  # noqa: E402

STAGING = HERE.parent.parent / "docs" / "data" / "staging"
MAX_SEASONS = 3


def _year(s) -> int:
    m = re.match(r"\d{4}", str(s or ""))
    return int(m.group()) if m else 0


def own_article(src) -> bool:
    """A link to the man's own article, not a club-season or club page (`1892–93_Sunderland_A.F.C._season`): only an own
    article gives a position that holds in other seasons."""
    if not bsp._is_url(src):
        return False
    tail = str(src).rstrip("/").rsplit("/", 1)[-1]
    return not (re.search(r"\d{4}[–-]\d{2,4}", tail) or re.search(r"season|F\.?C\.?(?:_|$)|A\.F\.C|_United|_City", tail, re.I))


def carry_rows(season: str, staging: Path = STAGING) -> list[dict]:
    prop = staging / "proposed"
    mine: set = set()
    other: dict = {}
    ok = validate.POSITIONS - validate.POSITION_ALIASES
    for f in sorted(prop.glob("positions_*.json")):
        if f.name.startswith("positions_POS-99_"):
            continue  # a carried row is never carried again: no chains, our own output is never an input
        for r in rfe._rows(rfe._load(f, [])):
            if not (isinstance(r, dict) and r.get("person") and r.get("position") in ok and bsp._is_url(r.get("source"))):
                continue
            if r.get("season") == season:
                mine.add(r["person"])
            elif own_article(r.get("source")) and r.get("season") not in (None, season) and 0 < abs(_year(r["season"]) - _year(season)) <= MAX_SEASONS:
                old = other.get(r["person"])
                if old is None or abs(_year(r["season"]) - _year(season)) < abs(_year(old["season"]) - _year(season)):
                    other[r["person"]] = r
    squads = json.loads((staging / "seasons" / season / "squads.json").read_text(encoding="utf-8"))
    for sq in squads:  # a position the staged squad already sources stays
        for pid, pos in (sq.get("positions") or {}).items():
            if isinstance(pos, dict) and pos.get("position") and bsp._is_url(pos.get("source")):
                mine.add(pid)
    held = set(bsp.HELD.get(season, ()))
    rows = []
    for sq in squads:
        for pid in sq.get("players") or []:
            row = other.get(pid)
            if row and pid not in held and pid not in mine:
                rows.append({"person": pid, "club": sq["club"], "season": season, "position": row["position"],
                             "source": row["source"], "confidence": "low",
                             "note": f"POS-99: carried from {row['season']}: position from his own article as printed for that season"})
    return sorted(rows, key=lambda r: (r["club"], r["person"]))


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument("season")
    ap.add_argument("--staging", type=Path, default=STAGING)
    a = ap.parse_args(argv)
    rows = carry_rows(a.season, a.staging)
    out = a.staging / "proposed" / f"positions_POS-99_{a.season}.json"
    out.write_text(json.dumps({"_comment": f"POS-99: positions carried to {a.season} from the same man's own-article row "
                               "in the nearest other season (tools/data/carry_positions.py).", "rows": rows},
                              indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print(f"{out.name}: {len(rows)} rows")
    return 0


if __name__ == "__main__":
    sys.exit(main())
