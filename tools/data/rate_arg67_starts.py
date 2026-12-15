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


TOP50_FILE = "evidence_honours_RAT-TOP50.json"


def carry_evidence(squads: list, season: str = SEASON, staging: Path = None) -> int:
    """RAT-TOP50 (FUT-06): a man named in `proposed/evidence_honours_RAT-TOP50.json` takes his RAT-E1 evidence rating
    (`proposed/ratings_RAT-E1.json`, built from those caps and honours rows) instead of the club band (placed by starts) or the
    earlier evidence rating he had: the famous are the best on the pitch. Same entry shape as build_start_pack.apply_evidence.
    Only men of that file, only a band, generated or RAT-E1 entry (never a hand rating). Any start season. Returns the count."""
    staging = staging or fill_squad.STAGING
    prop = staging / "proposed"
    named = {r.get("person") for r in rfe._rows(rfe._load(prop / TOP50_FILE, [])) if r.get("season") == season}
    rated = {(r["person"], r.get("club")): r for r in rfe._rows(rfe._load(prop / rfe.OUT_NAME, []))
             if r.get("season") == season and r.get("R") is not None and r.get("person") in named}
    facts = {(r["person"], r.get("club")): r for r in rfe.with_fame(season, [], rfe.fame_rows(prop), staging)}
    n = 0
    for sq in squads:
        ratings = sq.get("ratings") or {}
        for m in sq.get("players") or []:
            rr = rated.get((m, sq.get("club")))
            old = str((ratings.get(m) or {}).get("source") or "")
            if not rr or not (old in GENERATED or old.startswith(("generated", "RAT-E1", "ARG67-RATE"))):
                continue
            links = [e for e in rr.get("evidence") or [] if isinstance(e, str) and e.startswith("http")]
            entry = {"R": rr["R"], "confidence": rr["confidence"], "roles": list(rr.get("roles") or []),
                     "source": f"RAT-E1 ratings from evidence ({rr.get('method', 'RATINGS_FROM_EVIDENCE')}): " + ", ".join(links or rr.get("evidence") or [])}
            ev = facts.get((m, sq.get("club"))) or {}
            counted = {}
            if isinstance(ev.get("caps"), int) and not isinstance(ev.get("caps"), bool):
                counted["caps"] = ev["caps"]
            kinds = [h["kind"] for h in ev.get("honours") or [] if isinstance(h, dict) and h.get("kind")]
            if kinds:
                counted["honours"] = kinds
            if counted:
                entry["evidence"] = counted
            ratings[m] = entry
            n += 1
        if ratings:
            sq["ratings"] = ratings
    return n


def fss_strength():
    import fill_start65_squads as fss
    return fss.STRENGTH


def reband_all(squads: list, people: list, season: str, pct: dict, low: float | None) -> int:
    """RAT-TOP50: a rule change reaches the men already made: every banded filler (`reband`), every sourced man banded for want of a
    rating (FIX-SCO65-A) and, for 1967, every printed-starts man is recomputed with the current gen_fill rule from his club's
    percentile (`low` = the weakest club for one with no strength row). Evidence and hand ratings are never touched. Returns the count."""
    import fill_start65_squads as fss
    n = 0
    for sq in squads:
        p = pct.get(sq.get("club"), low)
        if p is None:
            continue
        n += gen_fill.reband(sq, season, p)
        ratings = sq.get("ratings") or {}
        for m, r in list(ratings.items()):
            if isinstance(r, dict) and r.get("source") == fss.UNRATED_SOURCE:
                ratings[m] = dict(gen_fill.rating_for(m, season, p), source=fss.UNRATED_SOURCE)
                n += 1
    if season == SEASON:
        n += len(rate(squads, people, pct))
    return n


BUILD_STRENGTH = {"1965": "club_strength_1965.json", "1967": "club_strength_1965.json", "1965-66": "club_strength_1965-66.json"}


def build_steps(squads: list, people: list, season: str, staging: Path) -> dict:
    """RAT-TOP50: the rating steps `build_start_pack.build` runs for the three 1965-era starts, in this order, so a rebuild keeps
    them: (1) `band_unrated` for Argentina (a sourced man with no rating takes his club's band; England and Scotland have their own
    FIX-SCO65-A step), (2) `reband_all` (every band rating under the current gen_fill rule, GEN_MAX_R cap), (3) `carry_evidence`
    (the men of evidence_honours_RAT-TOP50.json take their RAT-E1 rating). Needs the season's club strength file in staging."""
    name = BUILD_STRENGTH.get(season)
    if not name or not (staging / "proposed" / name).exists():
        return {}
    import fill_start65_squads as fss
    pct = gen_fill.load_strength(staging / "proposed" / name)
    low = None if season == "1965-66" else min(pct.values())
    out = {"banded": 0}
    if season != "1965-66":
        out["banded"] = sum(fss.band_unrated(sq, pct.get(sq.get("club"), low), season) for sq in squads)
    out["rebanded"] = reband_all(squads, people, season, pct, low)
    out["evidence"] = carry_evidence(squads, season, staging)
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
    ap.add_argument("--carry-evidence", action="store_true",
                    help="RAT-TOP50: only the men of proposed/evidence_honours_RAT-TOP50.json take their RAT-E1 rating (no starts re-rating)")
    ap.add_argument("--band-unrated", action="store_true",
                    help="RAT-TOP50: a sourced man with no rating entry takes his club's band (FIX-SCO65-A, for Argentina 1965 and 1967)")
    ap.add_argument("--recap", action="store_true", help="RAT-TOP50: recompute the band ratings of --season with the current gen_fill rule (staging, or --pack)")
    ap.add_argument("--season", default=SEASON, help="with --carry-evidence: the start season (1967, 1965-66)")
    ap.add_argument("--pack", default=None, help="with --carry-evidence: a built pack folder (season-1967): its squads instead of staging's")
    a = ap.parse_args(argv)
    if a.carry_evidence or a.recap or a.band_unrated:
        import staging as stg
        path = (fill_squad.REPO / "futtoboru-core" / "src" / "main" / "resources" / "gamedata" / a.pack if a.pack else fill_squad.STAGING) \
            / "seasons" / a.season / "squads.json"
        squads = json.loads(path.read_text(encoding="utf-8"))
        if a.band_unrated:
            import fill_start65_squads as fss
            pct = gen_fill.load_strength(fill_arg65.STRENGTH)
            low = min(pct.values())  # a club new since 1965 (no strength row) is banded as the weakest, like fill_arg65
            n = sum(fss.band_unrated(sq, pct.get(sq.get("club"), low), a.season) for sq in squads)
        else:
            if a.recap:
                pc = gen_fill.load_strength(fill_arg65.STRENGTH if a.season != "1965-66" else fss_strength())
                ppl = json.loads((path.parent.parent.parent / "people.json").read_text(encoding="utf-8")) if a.pack else \
                    json.loads((fill_squad.STAGING / "people.json").read_text(encoding="utf-8"))
                n = reband_all(squads, ppl, a.season, pc, None if a.season == "1965-66" else min(pc.values()))
            else:
                n = carry_evidence(squads, a.season)
        if not a.dry_run:
            stg.write(path, squads)
        print(f"RAT-TOP50: {n} men {'rebanded' if a.recap else 'banded' if a.band_unrated else 'take their evidence rating'} in {path.parent.parent.parent.name}")
        return 0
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
