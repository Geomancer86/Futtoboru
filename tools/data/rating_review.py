"""RAT-E6 (ROADMAP D62, RATINGS_FROM_EVIDENCE section 5): `python tools/data/rating_review.py --season 1892-93 [--out DIR]`.

Reads the proposed ratings (proposed/ratings_RAT-E1.json) and the evidence of one season and writes
`<out>/rating_review_<season>.md`: the top men by R (30 for a start season, 15 for a follow-on season, D62 Q6) and five
flags for a human reviewer. Club finish is shown in flag 3 and never changes R, the order or the list (D17, D62 Q7).
Reads staging and docs/data only, writes only the md; deterministic (sorted, fixed rounding). Never touches gamedata.
"""
from __future__ import annotations

import argparse
import csv
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import ratings_from_evidence as rfe  # noqa: E402

REPO = rfe.REPO
STAGING = rfe.STAGING
DATA = REPO / "docs" / "data"
START_SEASONS = ("1888-89", "1892-93", "1893-94", "1898-99", "1905-06", "1919-20", "1925-26")
TOP_START, TOP_FOLLOW = 30, 15
LOW_CONF, CAPS_MIN, CAPS_R_MAX, CLUB_MANY = 0.8, 3, 0.6, 3
TIER_WORDS = {1: "poor", 2: "middling", 3: "useful", 4: "good", 5: "rare"}  # perceive_band_1..5
F1 = "1 thin evidence: in the top list with c < 0.8"
F2 = "2 caps >= 3 but R < 0.6 (the formula may be wrong)"
F3 = "3 club with none or three or more in the top list (finish shown, not used)"
F4 = "4 keepers (small pool, coarse percentile)"
F5 = "5 caps do not match the international line-ups"


def top_size(season: str) -> int:
    return TOP_START if season in START_SEASONS else TOP_FOLLOW


def stars(tier: int) -> str:
    return "*" * tier + "-" * (5 - tier)


def season_end(season: str) -> str:
    return f"{int(season[:4]) + 1}-07-31"


def load_ratings(season: str, proposed: Path) -> list[dict]:
    return [r for r in rfe._rows(rfe._load(proposed / rfe.OUT_NAME, [])) if r.get("season") == season]


def mode_ratings(season: str, mode: str, staging: Path, data: Path) -> list[dict]:
    """Ratings of one season computed in memory in a RAT-E9 division mode (nothing written)."""
    rows = rfe.run([season], staging, rfe.CORE_ROOT, mode, data).get(season, [])
    if mode == "off":  # the off rows carry no division (byte-identical); look it up so the modes can be compared
        div = rfe.division_map(season, data)
        rows = [dict(r, division=div.get(r["club"], 1) if div else None) for r in rows]
    return rows


def top_per_division(ratings: list[dict], n: int = 5) -> dict:
    out: dict = {}
    for r in sorted(ratings, key=lambda r: (-r["R"], -r["confidence"], r["club"], r["person"])):
        out.setdefault(r.get("division"), [])
        if len(out[r.get("division")]) < n:
            out[r.get("division")].append(r)
    return out


def render_compare(season: str, by_mode: dict, n: int = 5) -> str:
    """Top n per division in each mode (RAT-E9); level is shown, finish never used."""
    lines = ["", f"## Division modes compared ({season})", "",
             "Same evidence, three ways (RAT-E9, placeholder weights D30): off = today; input = a division term; "
             "pool = percentiles inside each division. The pilot review picks one."]
    for mode, ratings in by_mode.items():
        lines += ["", f"### Mode {mode}: top {n} per division", ""]
        for div, rs in sorted(top_per_division(ratings, n).items(), key=lambda kv: (kv[0] is None, kv[0] or 0)):
            lines.append(f"- Division {div if div is not None else '?'}: " + "; ".join(
                f"{r['person']} ({r['club']}) R {r['R']:.3f}" for r in rs))
    return "\n".join(lines) + "\n"


def club_finish(season: str, data: Path) -> dict:
    """club -> (position, 'first 3') from docs/data/league_table_<season>_*.csv (reference only, never an input)."""
    out = {}
    for f in sorted(data.glob(f"league_table_{season}*.csv")):
        div = f.stem.rsplit("_", 1)[-1] if f.stem != f"league_table_{season}" else "league"
        with f.open(encoding="utf-8", newline="") as fh:
            for row in csv.DictReader(fh):
                out[row["club_id"]] = (int(row["pos"]), f"{div} {row['pos']}")
    return out


def counted_caps(season: str, proposed: Path) -> dict | None:
    """person -> caps in the international line-ups up to the end of the season; None when the file does not cover it."""
    doc = rfe._load(proposed / "international_caps_1888-93.json", None)
    if not isinstance(doc, dict) or season > "1892-93":
        return None
    end = season_end(season)
    n: dict = {}
    for r in rfe._rows(doc.get("rows")):
        if r.get("role") in ("player", "substitute") and r.get("personId") and (r.get("date") or "") <= end:
            n[r["personId"]] = n.get(r["personId"], 0) + 1
    return n


def build(season: str, ratings: list[dict], evidence: list[dict], finish: dict, line_ups: dict | None,
          top_n: int | None = None) -> dict:
    top_n = top_n or top_size(season)
    ev = {(e.get("person"), e.get("club")): e for e in evidence if e.get("season") == season}
    order = sorted(ratings, key=lambda r: (-r["R"], -r["confidence"], r["club"], r["person"]))
    top = order[:top_n]
    in_top = {(r["person"], r["club"]) for r in top}

    def caps_of(r):
        return (ev.get((r["person"], r["club"])) or {}).get("caps")

    clubs = sorted({r["club"] for r in ratings})
    per_club = {c: [r for r in top if r["club"] == c] for c in clubs}
    keepers = sum(1 for x in ratings if x["pool"] == "keeper")
    flags = {
        F1: [(r, f"c {r['confidence']:.2f}") for r in top if r["confidence"] < LOW_CONF],
        F2: [(r, f"{caps_of(r)} caps, R {r['R']:.2f}") for r in order
             if isinstance(caps_of(r), (int, float)) and caps_of(r) >= CAPS_MIN and r["R"] < CAPS_R_MAX],
        F3: [(None, f"{c}: {len(per_club[c])} in the list, finish {finish.get(c, (0, 'unknown'))[1]}") for c in clubs
             if len(per_club[c]) == 0 or len(per_club[c]) >= CLUB_MANY],
        F4: [(r, f"{'in the list' if (r['person'], r['club']) in in_top else 'below the list'}, keeper pool of {keepers}")
             for r in order if r["pool"] == "keeper"],
        F5: [],
    }
    if line_ups is not None:
        for r in order:
            c, n = caps_of(r), line_ups.get(r["person"], 0)
            if (c is not None and c != n) or (c is None and n > 0):
                flags[F5].append((r, f"evidence {'none' if c is None else c}, line-ups {n}"))
    return {"top": top, "flags": flags, "ev": ev, "top_n": top_n, "line_ups": line_ups is not None}


def facts(e: dict | None) -> str:
    e = e or {}
    bits = []
    for key, label in (("leagueApps", "League apps"), ("leagueGoals", "goals"), ("cupApps", "cup apps"), ("caps", "caps")):
        if e.get(key) is not None:
            bits.append(f"{e[key]} {label}")
    hon = sorted(h.get("kind", "?") if isinstance(h, dict) else str(h) for h in e.get("honours") or [])
    if hon:
        bits.append("honours " + ", ".join(hon))
    if e.get("captain"):
        bits.append("captain")
    return "; ".join(bits) or "no counted facts"


def render(season: str, res: dict, divisions: bool = False) -> str:
    kind = "start season" if season in START_SEASONS else "follow-on season"
    lines = [f"# Rating review {season}", "",
             f"Generated by `tools/data/rating_review.py` from the proposed ratings (RAT-E1). {kind}: top {res['top_n']} by R "
             "(D62 Q6). Club finish appears in flag 3 only and never changes R or the order (D62 Q7). A reviewer sets or "
             "confirms the tier and roles by hand with a source.", "",
             "| # | Man | Club | Position | R | Tier | Stars | c | Evidence |", "|---|---|---|---|---|---|---|---|---|"]
    if divisions:
        lines[-2:] = ["| # | Man | Club | Div | Position | R | Tier | Stars | c | Evidence |", "|---|---|---|---|---|---|---|---|---|---|"]
    for i, r in enumerate(res["top"], 1):
        div = f"{r.get('division') or '?'} | " if divisions else ""
        lines.append(f"| {i} | {r['person']} | {r['club']} | {div}{r.get('position') or 'unplaced'} | {r['R']:.3f} | "
                     f"{TIER_WORDS[r['tier']]} | {stars(r['tier'])} | {r['confidence']:.2f} | "
                     f"{facts(res['ev'].get((r['person'], r['club'])))} |")
    if not res["top"]:
        lines.append("| | no rated men for this season | | | | | | | |")
    for title, items in res["flags"].items():
        lines += ["", f"## Flag {title}", ""]
        if title == F5 and not res["line_ups"]:
            lines.append("Not checked: the international line-ups file does not cover this season.")
        elif not items:
            lines.append("None.")
        for r, note in items:
            lines.append(f"- {r['person']} ({r['club']}, {r.get('position') or 'unplaced'}, R {r['R']:.3f}): {note}"
                         if r else f"- {note}")
    return "\n".join(lines) + "\n"


def run(season: str, out: Path, staging: Path = STAGING, data: Path = DATA, top_n: int | None = None,
        division_mode: str = "off", compare: bool = False) -> Path:
    """division_mode off reads the RAT-E1 proposal as before; input/pool compute that mode in memory and show the division.
    compare appends the top 5 per division in all three modes."""
    prop = staging / "proposed"
    ratings = load_ratings(season, prop) if division_mode == "off" else mode_ratings(season, division_mode, staging, data)
    res = build(season, ratings, [e for e in rfe.merged_evidence(prop) if e.get("season") == season],
                club_finish(season, data), counted_caps(season, prop), top_n)
    out.mkdir(parents=True, exist_ok=True)
    path = out / f"rating_review_{season}.md"
    text = render(season, res, division_mode != "off")
    if compare:
        text += render_compare(season, {m: mode_ratings(season, m, staging, data) for m in rfe.DIVISION_MODES})
    path.write_text(text, encoding="utf-8", newline="\n")
    return path


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--season", required=True, help="e.g. 1892-93")
    ap.add_argument("--out", type=Path, default=REPO / "docs" / "data" / "history")
    ap.add_argument("--top", type=int, help="override the list size (default 30 start season, 15 follow-on)")
    ap.add_argument("--division-mode", choices=rfe.DIVISION_MODES, default="off",
                    help="RAT-E9: rate with this division mode (off reads the proposal) and show the division column")
    ap.add_argument("--compare", action="store_true", help="append the top 5 per division in each division mode")
    ap.add_argument("--staging", type=Path, default=STAGING)
    ap.add_argument("--data", type=Path, default=DATA)
    a = ap.parse_args(argv)
    print(run(a.season, a.out, a.staging, a.data, a.top, a.division_mode, a.compare))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
