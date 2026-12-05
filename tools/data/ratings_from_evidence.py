"""RAT-E1 (ROADMAP D62): `python tools/data/ratings_from_evidence.py <season|--all> [--dry-run]`.

Turns proposed/evidence_R-702.json (+ positions, births) into proposed attribute ratings per
docs/design/RATINGS_FROM_EVIDENCE.md section 3. Writes proposed/ratings_RAT-E1.json and staging/RAT-E1_REPORT.md,
never gamedata/core. Men with no evidence row get no proposal. Output is deterministic (sorted, no randomness):
the seeded +-2 draw per attribute stays in the game (`draw`), only the centres are proposed.
Missing fields are never read as 0: a sub-score with no data drops out and the other weights are renormalised.
"""
from __future__ import annotations

import argparse
import json
import math
from pathlib import Path

HERE = Path(__file__).resolve().parent
REPO = HERE.parent.parent
STAGING = REPO / "docs" / "data" / "staging"
CORE_ROOT = REPO / "futtoboru-core" / "src" / "main" / "resources" / "gamedata"
OUT_NAME = "ratings_RAT-E1.json"

POOL_OF = {"goalkeeper": "keeper", "full-back": "back", "defender": "back", "half-back": "half", "midfielder": "half",
           "forward": "forward", "right-wing": "forward", "left-wing": "forward", "inside-right": "forward",
           "inside-left": "forward", "centre-forward": "forward", "wing": "forward", "centre": "forward"}
# weights (A availability, O output, C caps, H honours) per pool: section 3.1
WEIGHTS = {"forward": (.20, .35, .30, .15), "half": (.25, .15, .35, .25),
           "back": (.30, 0.0, .45, .25), "keeper": (.35, 0.0, .45, .20)}
UNPLACED = "half"  # a man with no position is ranked in his own pool "unplaced" with the half weights
PHYSICAL = ("speed", "acceleration", "stamina", "endurance", "jumping")
MENTAL = ("positioning", "perception", "teamwork", "concentration", "leadership")
KEYS = {"keeper": ("shotStopping", "areaControl", "handToHand", "areaPositioning", "concentration"),
        "back": ("tackling", "marking", "positioning", "strength", "heading"),
        "half": ("passing", "stamina", "tackling", "teamwork", "endurance"),
        "forward": ("speed", "longShots", "heading", "acceleration", "positioning")}
AGE_STEPS = ((19, -1.5, -1.5), (22, -0.5, -1.0), (29, 0.0, 0.0), (32, -1.0, 0.5), (35, -2.0, 1.0), (999, -3.0, 1.0))
ROLE_KEYWORDS = {"hard-tackling": "tough-tackler", "hard tackling": "tough-tackler", "dribbl": "skilful-dribbler",
                 "long kick": "long-kicker"}
EVIDENCE_FIELDS = ("leagueApps", "leagueGoals", "cupApps", "caps", "honours")
DRAW = 2  # seeded +-2 around each centre, drawn in the game from the man's own fork
RESERVE_STEP, PRIOR_FLOOR, PRIOR_FLAT, FULL_CONF_APPS = 0.15, 0.15, 0.35, 10
HONOUR_VALUE = {"cup-winner": .5, "cup-finalist": .3, "champion": .2, "trial": .2}


def _load(path: Path, default):
    try:
        return json.loads(Path(path).read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return default


def _rows(x) -> list:
    if isinstance(x, dict):
        x = x.get("rows") or []
    return [r for r in x if isinstance(r, dict)] if isinstance(x, list) else []


def pool_of(position) -> str | None:
    return POOL_OF.get(position or "")


def percentile(value: float, pool: list[float]) -> float:
    """Mid-rank percentile of value inside pool (which contains it), 0-1; a pool of one is 0.5."""
    if len(pool) < 2:
        return 0.5
    below = sum(1 for v in pool if v < value)
    equal = sum(1 for v in pool if v == value)
    return (below + 0.5 * (equal - 1)) / (len(pool) - 1)


def age_on(born, season: str):
    """Age on 1 Sep of the season's first year, or None when the birth is not a full date."""
    if not isinstance(born, str) or len(born) < 10:
        return None
    try:
        y, m = int(born[:4]), int(born[5:7])
        return int(season[:4]) - y - (1 if m > 9 else 0)
    except ValueError:
        return None


def age_step(age):
    """(physical, mental) shift of the key centre; none when age is unknown."""
    if age is None:
        return 0.0, 0.0
    for limit, ph, me in AGE_STEPS:
        if age < limit:
            return ph, me
    return AGE_STEPS[-1][1:]


def tier_of(r: float) -> int:
    return 1 + int(math.floor(4.999 * r))


def confidence(row: dict) -> float:
    apps = (row.get("leagueApps") or 0) + (row.get("cupApps") or 0)
    share = sum(1 for f in EVIDENCE_FIELDS if row.get(f) is not None) / len(EVIDENCE_FIELDS)
    return round(min(1.0, apps / FULL_CONF_APPS) * (0.5 + 0.5 * share), 4)


def _club_games(rows: list[dict]) -> dict:
    """Matches of each club: the most League apps of any of its men (results.json is reference only, D17)."""
    g: dict = {}
    for r in rows:
        if isinstance(r.get("leagueApps"), (int, float)):
            g[r["club"]] = max(g.get(r["club"], 0), r["leagueApps"])
    return g


def _subscores(row: dict, games: dict) -> dict:
    """Raw values (None when the data is missing) of A, O, C, H."""
    la, cup, goals, caps = row.get("leagueApps"), row.get("cupApps"), row.get("leagueGoals"), row.get("caps")
    g = games.get(row["club"])
    a = (la + 0.5 * (cup or 0)) / g if isinstance(la, (int, float)) and g else None
    o = goals / la if isinstance(goals, (int, float)) and isinstance(la, (int, float)) and la > 0 else None
    c = float(caps) if isinstance(caps, (int, float)) else None
    h = None
    if isinstance(row.get("honours"), list):
        h = min(1.0, sum(HONOUR_VALUE.get(x.get("kind") if isinstance(x, dict) else x, 0) for x in row["honours"]))
    return {"A": a, "O": o, "C": c, "H": h}


def build_season(season: str, evidence: list[dict], positions: dict, people: dict) -> list[dict]:
    """Proposed rating rows for one season; `evidence` holds only that season's rows."""
    rows = sorted(evidence, key=lambda r: (r["club"], r["person"]))
    games = _club_games(rows)
    items = []
    for r in rows:
        pos = positions.get(r["person"])
        pool = pool_of(pos)
        sub = _subscores(r, games)
        if all(v is None for v in sub.values()):
            continue  # nothing usable: no proposal, the man stays as he is
        items.append({"row": r, "pos": pos, "pool": pool or "unplaced", "w": pool or UNPLACED, "sub": sub})
    for it in items:
        it["pct"] = {}
        for k in "AOCH":
            if it["sub"][k] is not None:
                vals = [i["sub"][k] for i in items if i["pool"] == it["pool"] and i["sub"][k] is not None]
                it["pct"][k] = percentile(it["sub"][k], vals)
        wts = dict(zip("AOCH", WEIGHTS[it["w"]]))
        used = {k: wts[k] for k in it["pct"] if wts[k] > 0}
        tot = sum(used.values())
        it["S"] = sum(it["pct"][k] * w for k, w in used.items()) / tot if tot else None
        if it["S"] is not None and it["row"].get("captain"):
            it["S"] += 0.05
    items = [i for i in items if i["S"] is not None]
    for it in items:
        it["P"] = percentile(it["S"], [i["S"] for i in items if i["pool"] == it["pool"]])
        it["c"] = confidence(it["row"])
    prior = {}
    for it in items:
        same = [i["P"] for i in items if i["row"]["club"] == it["row"]["club"] and i["pool"] == it["pool"] and i["c"] >= 0.5]
        prior[(it["row"]["club"], it["pool"])] = (max(PRIOR_FLOOR, sum(same) / len(same) - RESERVE_STEP)
                                                  if len(same) >= 3 else PRIOR_FLAT)
    rates = {k: sorted((i["sub"]["O"] for i in items if i["pool"] == k and i["sub"]["O"] is not None), reverse=True)
             for k in {i["pool"] for i in items}}
    out = []
    for it in items:
        r = it["row"]
        rr = it["c"] * it["P"] + (1 - it["c"]) * prior[(r["club"], it["pool"])]
        age = age_on((people.get(r["person"]) or {}).get("born"), season)
        ph, me = age_step(age)
        key_c = 9 + 10 * rr
        centres = {}
        for k in KEYS[it["w"]]:
            shift = ph if k in PHYSICAL else me if k in MENTAL else 0.0
            centres[k] = round(min(23.0, max(3.0, key_c + shift)), 2)
        roles = []
        if r.get("captain"):
            roles.append("captain-leader")
        rate, pg = it["sub"]["O"], rates.get(it["pool"]) or []
        if (rate is not None and (r.get("leagueGoals") or 0) >= 8 and it["pool"] in ("forward", "half", "unplaced")
                and rate >= pg[max(0, math.ceil(len(pg) * 0.10) - 1)]):
            roles.append("prolific-scorer")
        if it["pool"] in ("half", "forward") and (it["sub"]["A"] or 0) > 0.95:
            roles.append("tireless-runner")
        note = (r.get("notes") or "").lower()
        for kw, role in ROLE_KEYWORDS.items():
            if kw in note and role not in roles:
                roles.append(role)
        out.append({
            "person": r["person"], "season": season, "club": r["club"], "position": it["pos"], "pool": it["pool"],
            "P": round(it["P"], 4), "confidence": it["c"], "R": round(rr, 4), "tier": tier_of(rr),
            "keyCentres": centres, "otherCentre": round(min(23.0, max(3.0, key_c - 3.5)), 2), "draw": DRAW,
            "roles": roles, "age": age if age is not None else "unknown",
            "starsSpread": round(0.5 + 1.5 * (1 - it["c"]), 2),
            "subscores": {k: round(v, 4) for k, v in it["pct"].items()},
            "evidence": [f"R-702:{r['person']}:{season}"] + list(r.get("source") or []),
            "method": "RATINGS_FROM_EVIDENCE 3.1-3.5",
        })
    return out


def merged_evidence(prop: Path) -> list[dict]:
    """evidence_R-702.json plus every later evidence_R-*.json (R-715 caps/honours ...), one row per (person, club, season):
    a later file fills fields that are null or missing in the earlier row; lists (honours, source) are unioned."""
    files = [prop / "evidence_R-702.json"] + sorted(p for p in prop.glob("evidence_R-*.json") if p.name != "evidence_R-702.json")
    out: dict = {}
    for f in files:
        for r in _rows(_load(f, [])):
            k = (r.get("person"), r.get("club"), r.get("season"))
            if k not in out:
                out[k] = dict(r)
                continue
            cur = out[k]
            for field, v in r.items():
                if isinstance(v, list):
                    cur[field] = list(cur.get(field) or []) + [x for x in v if x not in (cur.get(field) or [])]
                elif cur.get(field) is None and v is not None:
                    cur[field] = v
    return list(out.values())


def run(seasons: list[str] | None, staging: Path = STAGING, core_root: Path = CORE_ROOT) -> dict:
    prop = staging / "proposed"
    evidence = merged_evidence(prop)
    # every positions_*.json sidecar (R-701 1892-94, R-790 1898-99, ...); the first file in name order wins per man and season
    pos_rows = [r for f in sorted(prop.glob("positions_*.json")) for r in _rows(_load(f, []))]
    people = {p.get("id"): p for p in _rows(_load(core_root / "core" / "people.json", [])) + _rows(_load(staging / "people.json", []))}
    by_season: dict = {}
    for r in evidence:
        by_season.setdefault(r.get("season"), []).append(r)
    result = {}
    for s in sorted(k for k in by_season if seasons is None or k in seasons):
        positions: dict = {}
        for p in pos_rows:
            pos = p.get("position") or p.get("positionClass")
            if p.get("season") == s and p.get("person") and pool_of(pos):
                positions.setdefault(p["person"], pos)
        result[s] = build_season(s, by_season[s], positions, people)
    return result


def gaps(season: str, rated: list[dict], staging: Path = STAGING) -> dict:
    """Squad men of the season (staging squads.json) with no rating row, per club: (missing, squad size)."""
    have = {r["person"] for r in rated}
    per_club = {}
    for s in _rows(_load(staging / "seasons" / season / "squads.json", [])):
        miss = [m for m in s.get("players") or [] if m not in have]
        if miss:
            per_club[s.get("club")] = (len(miss), len(s.get("players") or []))
    return per_club


def write_all(result: dict, staging: Path = STAGING) -> None:
    path = staging / "proposed" / OUT_NAME
    keep = [r for r in _rows(_load(path, [])) if r.get("season") not in result]
    rows = sorted(keep + [r for rs in result.values() for r in rs], key=lambda r: (r["season"], r["club"], r["person"]))
    doc = {"_comment": "RAT-E1: proposed ratings from evidence_R-702 (tools/data/ratings_from_evidence.py). Proposal only: never in "
                       "gamedata/core. keyCentres/otherCentre are centres of the seeded +-draw; starsSpread is the observer spread "
                       "(stars) for PerceptionStars (D46).",
           "rows": rows}
    path.write_text(json.dumps(doc, indent=1, ensure_ascii=False) + "\n", encoding="utf-8")
    lines = ["# RAT-E1 report: ratings from evidence", "",
             "Generated by `tools/data/ratings_from_evidence.py`; proposals only (`proposed/ratings_RAT-E1.json`). "
             "R-702 has no caps or honours yet, so P rests on availability and output; confidence tops out at 0.8. "
             "Club games are the club's most League apps (no results.json read). Men without a position are ranked "
             "in their own pool with the half weights.", "",
             "| Season | Squad men | Rated | Coverage | Mean c | c >= 0.5 |", "|---|---|---|---|---|---|"]
    detail = []
    for s in sorted({r["season"] for r in rows}):
        rated = [r for r in rows if r["season"] == s]
        squads = _rows(_load(staging / "seasons" / s / "squads.json", []))
        squad_n = sum(len(x.get("players") or []) for x in squads) or len(rated)
        lines.append(f"| {s} | {squad_n} | {len(rated)} | {100 * len(rated) / squad_n:.0f}% | "
                     f"{sum(r['confidence'] for r in rated) / len(rated):.2f} | {sum(1 for r in rated if r['confidence'] >= 0.5)} |")
        top = sorted(gaps(s, rated, staging).items(), key=lambda kv: (-kv[1][0], kv[0]))[:8]
        detail += ["", f"## {s}: top unrated gaps (clubs by men without evidence)", ""] + [
            f"- {c}: {m} of {n} men unrated" for c, (m, n) in top]
    (staging / "RAT-E1_REPORT.md").write_text("\n".join(lines + detail) + "\n", encoding="utf-8")


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("season", nargs="?", help="e.g. 1892-93")
    ap.add_argument("--all", action="store_true")
    ap.add_argument("--dry-run", action="store_true", help="print counts, write nothing")
    ap.add_argument("--staging", type=Path, default=STAGING)
    ap.add_argument("--core-root", type=Path, default=CORE_ROOT)
    a = ap.parse_args(argv)
    if not a.all and not a.season:
        ap.error("give a season or --all")
    result = run(None if a.all else [a.season], a.staging, a.core_root)
    for s, rs in result.items():
        print(f"{s}: {len(rs)} men rated, {sum(1 for r in rs if r['confidence'] >= 0.5)} with c >= 0.5")
    if not a.dry_run:
        write_all(result, a.staging)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
