"""RAT67-EVID (FUT-07 card 23): evidence ratings for the printed 1967 Argentine men.

    python tools/data/rate_arg67_starts.py [--dry-run] [--top30 PATH]

Staging only (then rebuild the pack: `build_start_pack` for season 1967). Every man of the AFA 1967 line-ups (note `RB3-ARG67SQR:`)
carries his printed start count in his note ("; 18 start"; a bench keeper's "; 9 bench GK" is 0 starts). Until now his R was his
club's strength band plus a seeded jitter of +-gen_fill.BAND_JITTER. Here the jitter is replaced by his evidence: the mid-rank
percentile of his starts among the printed men of HIS OWN club (ratings_from_evidence.percentile, the RAT-E1 rank rule) places
him inside the same +-BAND_JITTER window, so a man with more starts rates higher than a clubmate with fewer and never leaves
the club's band; the same squeeze (gen_fill.GEN_SOFT_FROM/GEN_MAX_R) keeps a printed man below the star tiers.
The formula is ours: PLACEHOLDER (D30). No name matching: the counts are the ones printed under each man's own record.
Idempotent: a rating is recomputed from the club percentile and the note every run.
"""
from __future__ import annotations

import argparse
import html
import json
import re
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import fill_arg65  # noqa: E402
import fill_squad  # noqa: E402
import gen_fill  # noqa: E402
import ratings_from_evidence as rfe  # noqa: E402

SEASON = "1967"
MARK = "RB3-ARG67SQR:"
SOURCE = ("ARG67-RATE (RAT67-EVID, placeholder D30): club strength band, placed inside it by the man's printed 1967 starts "
          "against his clubmates' (AFA Cronicas y Estadisticas 1a Division 1967 line-ups)")
GENERATED = (gen_fill.BAND_SOURCE, SOURCE)
STARTS = re.compile(r"; (\d+) start")


def starts_of(note: str) -> int:
    m = STARTS.search(note or "")
    return int(m.group(1)) if m else 0


def evidence_r(q: float, percentile: float) -> float:
    """R of a man at rank q (0-1) of his club's starts: the band window percentile +- BAND_JITTER, clamped, squeezed like banded_r."""
    r = max(0.0, min(1.0, percentile + gen_fill.BAND_JITTER * (2 * q - 1)))
    if r > gen_fill.GEN_SOFT_FROM:
        r = gen_fill.GEN_SOFT_FROM + (r - gen_fill.GEN_SOFT_FROM) * (gen_fill.GEN_MAX_R - gen_fill.GEN_SOFT_FROM) / (1.0 - gen_fill.GEN_SOFT_FROM)
    return round(r, 3)


def rate(squads: list, people: list, strength: dict) -> list:
    """Rewrites the band ratings of the printed men in place; returns [(name, club, starts, before, after)]."""
    by_id = {p["id"]: p for p in people}
    low = min(strength.values())
    out = []
    for sq in squads:
        ratings = sq.get("ratings") or {}
        men = [m for m in sq.get("players") or [] if str((by_id.get(m) or {}).get("notes") or "").startswith(MARK)
               and isinstance(ratings.get(m), dict) and ratings[m].get("source") in GENERATED]
        if not men:
            continue
        starts = {m: starts_of(by_id[m]["notes"]) for m in men}
        pool = list(starts.values())
        p = strength.get(sq["club"], low)
        for m in men:
            before = ratings[m].get("R")
            after = evidence_r(rfe.percentile(starts[m], pool), p)
            ratings[m] = {"R": after, "roles": ratings[m].get("roles") or [], "source": SOURCE}
            out.append((f"{by_id[m]['firstName']} {by_id[m]['lastName']}", sq["club"], starts[m], before, after))
    return out


def page(rows: list, path: Path) -> None:
    top = sorted(rows, key=lambda r: (-r[2], -r[4], r[0]))[:30]
    body = "".join(f"<tr><td>{i}</td><td>{html.escape(n)}</td><td>{html.escape(c)}</td><td>{s}</td><td>{b}</td><td>{a}</td></tr>"
                   for i, (n, c, s, b, a) in enumerate(top, 1))
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text("<!DOCTYPE html><meta charset='utf-8'><title>RAT67-EVID top 30</title>"
                    "<body style='font-family:sans-serif'><h1>RAT67-EVID: the 30 most-used 1967 men</h1>"
                    "<p>Printed starts (AFA 1967 line-ups); R before = club band + seeded jitter, after = placed by starts inside the same band. "
                    "Placeholder formula (D30).</p><table border=1 cellpadding=4><tr><th>#</th><th>Name</th><th>Club</th><th>Starts</th>"
                    f"<th>R before</th><th>R after</th></tr>{body}</table></body>", encoding="utf-8")


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--dry-run", action="store_true")
    ap.add_argument("--top30", default=None)
    a = ap.parse_args(argv)
    st = fill_squad.STAGING
    sq_path = st / "seasons" / SEASON / "squads.json"
    squads = json.loads(sq_path.read_text(encoding="utf-8"))
    people = json.loads((st / "people.json").read_text(encoding="utf-8"))
    rows = rate(squads, people, gen_fill.load_strength(fill_arg65.STRENGTH))
    changed = sum(1 for r in rows if r[3] != r[4])
    if not a.dry_run:
        import staging as stg
        stg.write(sq_path, squads)
    if a.top30:
        page(rows, Path(a.top30))
    print(f"RAT67-EVID: {len(rows)} printed men rated by starts, {changed} R values changed")
    return 0


if __name__ == "__main__":
    sys.exit(main())
