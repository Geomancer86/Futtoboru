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
import csv
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import evidence_rules as er  # noqa: E402

HERE = Path(__file__).resolve().parent
REPO = HERE.parent.parent
STAGING = REPO / "docs" / "data" / "staging"
DATA = REPO / "docs" / "data"
CORE_ROOT = REPO / "futtoboru-core" / "src" / "main" / "resources" / "gamedata"
OUT_NAME = "ratings_RAT-E1.json"

POOL_OF = {"goalkeeper": "keeper", "full-back": "back", "defender": "back", "half-back": "half", "midfielder": "half",
           "forward": "forward", "right-wing": "forward", "left-wing": "forward", "inside-right": "forward",
           "inside-left": "forward", "centre-forward": "forward", "wing": "forward", "centre": "forward"}
# H-02a: the scoring weights live once in evidence_rules.py (one comment block explains them, placeholders D30)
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
# RAT-E9 (D62 section 9 finding B): division level. PLACEHOLDER weights (D30), unresearched; the pilot review picks the mode.
DIVISION_MODES = ("off", "input", "pool")
DIV_NAMES = {"first": 1, "second": 2, "third": 3}
DIV_S_STEP = 0.10  # input mode: S loses this per division below the top one
DIV_PRIOR_STEP = 0.10  # input mode: the thin-man prior loses this per division below the top one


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


def _honour_kind(h) -> str | None:
    return h.get("kind") if isinstance(h, dict) else h if isinstance(h, str) else None


def fame_of(row: dict) -> float | None:
    """H-02a: absolute fame 0-1 from sourced caps and honours (evidence_rules), None when neither is known."""
    caps, hon = row.get("caps"), row.get("honours")
    known = False
    fc = fh = 0.0
    if isinstance(caps, (int, float)) and not isinstance(caps, bool):
        known = True
        fc = min(1.0, math.log1p(max(0, caps)) / math.log1p(er.CAPS_FULL))
    if isinstance(hon, list):
        known = True
        fh = min(1.0, sum(er.HONOUR_WEIGHT.get(_honour_kind(x) or "", 0.0) for x in hon))
    return 1 - (1 - fc) * (1 - fh) if known else None


def _subscores(row: dict, games: dict) -> dict:
    """Raw values (None when the data is missing): A availability share, O goals per League game, C caps, H honours sum."""
    la, cup, goals, caps = row.get("leagueApps"), row.get("cupApps"), row.get("leagueGoals"), row.get("caps")
    g = games.get(row["club"])
    a = (la + er.CUP_APP_WEIGHT * (cup or 0)) / g if isinstance(la, (int, float)) and g else None
    o = goals / la if isinstance(goals, (int, float)) and isinstance(la, (int, float)) and la > 0 else None
    c = float(caps) if isinstance(caps, (int, float)) else None
    h = None
    if isinstance(row.get("honours"), list):
        h = min(1.0, sum(er.HONOUR_WEIGHT.get(_honour_kind(x) or "", 0.0) for x in row["honours"]))
    return {"A": a, "O": o, "C": c, "H": h}


def club_strength(season: str, staging: Path) -> dict:
    """H-02a: {club: strength 0-1} from proposed/club_strength_<season>.json (`percentile_world`); empty when none."""
    doc = _load(Path(staging) / "proposed" / f"club_strength_{season}.json", {})
    return {c["club"]: max(0.0, min(1.0, float(c["percentile_world"]) / 100.0)) for c in (doc.get("clubs") or [])
            if isinstance(doc, dict) and isinstance(c, dict) and c.get("club")
            and isinstance(c.get("percentile_world"), (int, float))} if isinstance(doc, dict) else {}


def division_map(season: str, data: Path = DATA) -> dict:
    """club -> division rank (1 = First Division ...) from docs/data/league_table_<season>_<first|second|third>.csv.
    Empty when the season has no per-division tables. Level only: finish is never read (D17, D62 Q7)."""
    out: dict = {}
    for name, rank in DIV_NAMES.items():
        f = Path(data) / f"league_table_{season}_{name}.csv"
        if f.exists():
            with f.open(encoding="utf-8", newline="") as fh:
                for row in csv.DictReader(fh):
                    out[row["club_id"]] = rank
    return out


def build_season(season: str, evidence: list[dict], positions: dict, people: dict,
                 divisions: dict | None = None, division_mode: str = "off", strength: dict | None = None) -> list[dict]:
    """Proposed rating rows for one season; `evidence` holds only that season's rows (a row with caps/honours and no apps is
    a fame-only man, H-02a). `strength` {club: 0-1} is the club factor of the form score (evidence_rules), none = 1.
    division_mode (RAT-E9): off = today's output byte for byte; input = S and the prior lose a placeholder step per division
    below the top (a club with no known division counts as top); pool = every percentile is taken inside (pool, division)."""
    if division_mode not in DIVISION_MODES:
        raise ValueError(f"division_mode must be one of {DIVISION_MODES}")
    divisions = divisions or {}
    use_div = division_mode != "off" and bool(divisions)
    div_of = (lambda club: divisions.get(club, 1)) if use_div else (lambda club: 1)
    rows = sorted(evidence, key=lambda r: (r["club"], r["person"]))
    games = _club_games(rows)
    items = []
    for r in rows:
        pos = positions.get(r["person"])
        pool = pool_of(pos)
        sub = _subscores(r, games)
        if all(v is None for v in sub.values()):
            continue  # nothing usable: no proposal, the man stays as he is
        pn = pool or "unplaced"
        d = div_of(r["club"])
        items.append({"row": r, "pos": pos, "pool": pn, "w": pool or UNPLACED, "sub": sub, "div": d,
                      "grp": (pn, d) if division_mode == "pool" and use_div else pn})
    for it in items:
        it["pct"] = {}
        for k in "AO":
            if it["sub"][k] is not None:
                vals = [i["sub"][k] for i in items if i["grp"] == it["grp"] and i["sub"][k] is not None]
                it["pct"][k] = percentile(it["sub"][k], vals)
        it["F"] = fame_of(it["row"])
        a = it["sub"]["A"]
        if a is None:
            it["S"] = None  # no counted apps: a man known only by his caps and honours (fame-only), scored on the prior
        else:
            out_pct = it["pct"].get("O", 0.5) if it["w"] == "forward" else 0.5
            k = strength.get(it["row"]["club"]) if strength else None
            club_f = er.CLUB_FLOOR + (1 - er.CLUB_FLOOR) * k if k is not None else 1.0
            it["S"] = min(1.0, a / er.REGULAR_SHARE) * (1 - er.FORWARD_OUTPUT * (1 - out_pct)) * club_f
            if it["row"].get("captain"):
                it["S"] = min(1.0, it["S"] + 0.05)
            if division_mode == "input" and use_div:
                it["S"] -= DIV_S_STEP * (it["div"] - 1)
    # a fame-only man with no caps and no honours (sourced 0 caps, no medal) has no evidence of quality: no proposal
    items = [i for i in items if i["S"] is not None or (i["F"] or 0) > 0]
    for it in items:
        it["P"] = it["S"]
        it["c"] = confidence(it["row"]) if it["S"] is not None else er.FAME_ONLY_CONFIDENCE
    prior = {}
    for it in items:
        same = [i["P"] for i in items if i["row"]["club"] == it["row"]["club"] and i["pool"] == it["pool"]
                and i["P"] is not None and i["c"] >= 0.5]
        p0 = max(PRIOR_FLOOR, sum(same) / len(same) - RESERVE_STEP) if len(same) >= 3 else PRIOR_FLAT
        if division_mode == "input" and use_div:
            p0 = max(PRIOR_FLOOR, p0 - DIV_PRIOR_STEP * (it["div"] - 1))
        prior[(it["row"]["club"], it["pool"])] = p0
    rates = {k: sorted((i["sub"]["O"] for i in items if i["pool"] == k and i["sub"]["O"] is not None), reverse=True)
             for k in {i["pool"] for i in items}}
    out = []
    for it in items:
        r = it["row"]
        p0 = prior[(r["club"], it["pool"])]
        if it["P"] is not None:
            base = it["c"] * it["P"] + (1 - it["c"]) * p0
        else:  # fame-only: a median regular of his club where the club's strength is known, else the club prior
            k = strength.get(r["club"]) if strength else None
            base = (er.CLUB_FLOOR + (1 - er.CLUB_FLOOR) * k) * (1 - er.FORWARD_OUTPUT * 0.5) if k is not None else p0
        form = er.FORM_CEILING * base
        rr = form + (1 - form) * er.FAME_LIFT * (it["F"] or 0.0)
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
        row_out = {
            "person": r["person"], "season": season, "club": r["club"], "position": it["pos"], "pool": it["pool"],
            "P": round(it["P"], 4) if it["P"] is not None else None,
            "F": round(it["F"], 4) if it["F"] is not None else None, "confidence": it["c"], "R": round(rr, 4), "tier": tier_of(rr),
            "keyCentres": centres, "otherCentre": round(min(23.0, max(3.0, key_c - 3.5)), 2), "draw": DRAW,
            "roles": roles, "age": age if age is not None else "unknown",
            "starsSpread": round(0.5 + 1.5 * (1 - it["c"]), 2),
            "subscores": {k: round(v, 4) for k, v in it["pct"].items()},
            "evidence": [f"R-702:{r['person']}:{season}"] + list(r.get("source") or []),
            "method": "RATINGS_FROM_EVIDENCE 3.1-3.5, H-02a weights",
        }
        if division_mode != "off":
            row_out["division"] = it["div"] if use_div else None
            row_out["divisionMode"] = division_mode
        out.append(row_out)
    return out


def merged_evidence(prop: Path) -> list[dict]:
    """evidence_R-702.json plus every later evidence_R-*.json / evidence_RP-*.json (R-715 caps/honours, RP-02 the 1965-66
    StatsCrew rows, which the old `evidence_R-*` glob missed until H-02a), one row per (person, club, season):
    a later file fills fields that are null or missing in the earlier row; lists (honours, source) are unioned."""
    files = [prop / "evidence_R-702.json"] + sorted(p for p in prop.glob("evidence_R*.json") if p.name != "evidence_R-702.json")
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


def _honour_key(h):
    """One honour once: (kind, competition, season) of a dict, the string itself otherwise (two files may print one medal)."""
    return (h.get("kind"), h.get("competition"), h.get("season") or h.get("year")) if isinstance(h, dict) else h


def fame_rows(prop: Path) -> dict:
    """H-02a: {(person, season): {caps, honours}} from proposed/evidence_honours_*.json (`capsTo`, honours [{kind, ...}]);
    caps null stays absent (never 0 by default). The first file in name order wins a man's caps; honours are unioned."""
    out: dict = {}
    for f in sorted(prop.glob("evidence_honours_*.json")):
        for r in _rows(_load(f, [])):
            if not r.get("person") or not r.get("season"):
                continue
            cur = out.setdefault((r["person"], r["season"]), {"source": []})
            caps = r.get("capsTo")
            if isinstance(caps, int) and not isinstance(caps, bool) and "caps" not in cur:
                cur["caps"] = caps
            if isinstance(r.get("honours"), list):
                cur.setdefault("honours", [])
                seen = {_honour_key(h) for h in cur["honours"]}
                cur["honours"] += [h for h in r["honours"] if _honour_key(h) not in seen]
            cur["source"] += [x for x in r.get("source") or [] if x not in cur["source"]]
    return out


def with_fame(season: str, rows: list[dict], fame: dict, staging: Path) -> list[dict]:
    """H-02a: the season's evidence rows with sourced caps/honours joined in (a null caps is filled, honours unioned), plus
    one fame-only row for a man who has caps/honours but no counted row, at his club in the staged squads of the season."""
    rows = [dict(r) for r in rows]
    have = {r.get("person") for r in rows}
    for r in rows:
        f = fame.get((r.get("person"), season))
        if not f:
            continue
        if r.get("caps") is None and "caps" in f:
            r["caps"] = f["caps"]
        if "honours" in f:
            cur = list(r.get("honours") or [])
            seen = {_honour_key(h) for h in cur}
            r["honours"] = cur + [h for h in f["honours"] if _honour_key(h) not in seen]
        r["source"] = list(r.get("source") or []) + [x for x in f["source"] if x not in (r.get("source") or [])]
    club_of: dict = {}
    for sq in _rows(_load(Path(staging) / "seasons" / season / "squads.json", [])):
        for pid in sq.get("players") or []:
            club_of.setdefault(pid, sq.get("club"))
    for (pid, s), f in sorted(fame.items()):
        if s != season or pid in have or pid not in club_of or ("caps" not in f and "honours" not in f):
            continue
        rows.append({"person": pid, "season": season, "club": club_of[pid], "leagueApps": None, "leagueGoals": None,
                     "cupApps": None, "caps": f.get("caps"), "honours": f.get("honours"), "captain": False,
                     "notes": "H-02a: fame-only (sourced caps/honours, no counted club row)", "source": list(f["source"])})
    return rows


def run(seasons: list[str] | None, staging: Path = STAGING, core_root: Path = CORE_ROOT,
        division_mode: str = "off", data: Path = DATA) -> dict:
    prop = staging / "proposed"
    evidence = merged_evidence(prop)
    fame = fame_rows(prop)
    # every positions_*.json sidecar (R-701 1892-94, R-790 1898-99, ...); the first file in name order wins per man and season
    pos_rows = [r for f in sorted(prop.glob("positions_*.json")) for r in _rows(_load(f, []))]
    people = {p.get("id"): p for p in _rows(_load(core_root / "core" / "people.json", [])) + _rows(_load(staging / "people.json", []))}
    by_season: dict = {}
    for r in evidence:
        by_season.setdefault(r.get("season"), []).append(r)
    for (_pid, s) in fame:
        by_season.setdefault(s, [])
    result = {}
    for s in sorted(k for k in by_season if k and (seasons is None or k in seasons)):
        positions: dict = {}
        for p in pos_rows:
            pos = p.get("position") or p.get("positionClass")
            if p.get("season") == s and p.get("person") and pool_of(pos):
                positions.setdefault(p["person"], pos)
        rows = with_fame(s, by_season[s], fame, staging)
        if not rows:
            continue
        result[s] = build_season(s, rows, positions, people,
                                 division_map(s, data) if division_mode != "off" else None, division_mode,
                                 club_strength(s, staging))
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


def write_all(result: dict, staging: Path = STAGING, division_mode: str = "off") -> None:
    if division_mode != "off":  # RAT-E9 trial output: a side file, the RAT-E1 proposal and report stay as they are
        path = staging / "proposed" / f"ratings_RAT-E9_{division_mode}.json"
        rows = sorted((r for rs in result.values() for r in rs), key=lambda r: (r["season"], r["club"], r["person"]))
        doc = {"_comment": f"RAT-E9 trial: ratings_from_evidence --division-mode {division_mode}. Not the proposal "
                           "(ratings_RAT-E1.json); weights are placeholders (D30).", "rows": rows}
        path.write_text(json.dumps(doc, indent=1, ensure_ascii=False) + "\n", encoding="utf-8")
        return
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
    ap.add_argument("--data", type=Path, default=DATA, help="docs/data (league tables, for the division level)")
    ap.add_argument("--division-mode", choices=DIVISION_MODES, default="off",
                    help="RAT-E9: off (default, today's output), input (division term), pool (percentiles per division)")
    a = ap.parse_args(argv)
    if not a.all and not a.season:
        ap.error("give a season or --all")
    result = run(None if a.all else [a.season], a.staging, a.core_root, a.division_mode, a.data)
    for s, rs in result.items():
        print(f"{s}: {len(rs)} men rated, {sum(1 for r in rs if r['confidence'] >= 0.5)} with c >= 0.5")
    if not a.dry_run:
        write_all(result, a.staging, a.division_mode)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
