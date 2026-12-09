"""PACK-GATE (ROADMAP D61, foundation track F10): `python tools/data/pack_gate.py <season> [--level L1|L2|L3]`.

A Sonar-style quality gate for one season pack: gates G1 (completeness), G2 (accuracy and sources), G3 (rules).
Each condition prints its measured value, the thresholds of L1/L2/L3, PASS/FAIL and the highest level reached.
Reuses pack_ready.season_report for what it already measures; adds positions, exact births, placeholders, grounds
and capacity, club towns, season economy and coded era rule events. Optional proposed files (R-701..R-704) are read
when present; absence counts as 0%. Writes nothing.
"""
from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import gen_fill  # noqa: E402
import pack_ready  # noqa: E402

REPO = HERE.parent.parent
STAGING = REPO / "docs" / "data" / "staging"
CORE_ROOT = REPO / "futtoboru-core" / "src" / "main" / "resources" / "gamedata"
LEVELS = ["L1", "L2", "L3"]

# Thresholds (ROADMAP D61 gate table). "min": measured >= value; "max": measured <= value. None = not required at that level.
# Economy is a level, not a percent: 0 = inherit (the era baseline), 1 = sourced for the season.
THRESHOLDS = {
    "G1.core":        {"op": "min", "unit": "%", "L1": 100, "L2": 100, "L3": 100},    # participants in core
    "G1.blockers":    {"op": "max", "unit": "n", "L1": 0, "L2": 0, "L3": 0},          # pack-ready blockers
    "G1.men11":       {"op": "min", "unit": "%", "L1": None, "L2": 100, "L3": 100},   # clubs with >=11 sourced men (L1: generator fills)
    "G1.men14":       {"op": "min", "unit": "%", "L1": None, "L2": None, "L3": 100},  # clubs with >=14 sourced men
    "G1.grounds":     {"op": "min", "unit": "%", "L1": 90, "L2": 100, "L3": 100},     # clubs with a ground
    "G1.capacity":    {"op": "min", "unit": "%", "L1": 80, "L2": 100, "L3": 100},     # clubs with a ground capacity
    "G1.towns":       {"op": "min", "unit": "%", "L1": 90, "L2": 100, "L3": 100},     # club towns present in places
    "G2.sourced":     {"op": "min", "unit": "%", "L1": 99, "L2": 99, "L3": 99},       # squad men sourced
    "G2.placeholder": {"op": "max", "unit": "%", "L1": 10, "L2": 3, "L3": 0},         # placeholder men
    "G2.births":      {"op": "min", "unit": "%", "L1": 50, "L2": 70, "L3": 85},       # exact birth dates
    "G2.positions":   {"op": "min", "unit": "%", "L1": 60, "L2": 90, "L3": 100},      # men with a position
    "G2.ratings":     {"op": "min", "unit": "%", "L1": None, "L2": 80, "L3": 80},      # squad men with evidence-based ratings (RAT-E1, to review)
    "G2.economy":     {"op": "min", "unit": "lvl", "L1": 0, "L2": 1, "L3": 1},        # 0 inherit, 1 sourced
    "G3.rules":       {"op": "min", "unit": "%", "L1": 100, "L2": 100, "L3": 100},    # rule events coded (effects non-empty)
}
# START65-02: tier profiles (START_1965 section 4). `T1` = the table above, unchanged: a club the player can manage or
# play against in a Full league (G1 L1/L2 with the generated fill, as before). `AI` = a club the career only simulates
# (a Quick or digest league, W65-13): it needs a place in core, no blockers, a full squad (generated men count at L1/L2),
# a generated rating per man and the era rules; grounds, capacity, towns, births, positions and the economy are not asked.
PROFILES = ("T1", "AI")
AI_OFF = ("G1.grounds", "G1.capacity", "G1.towns", "G2.births", "G2.positions", "G2.economy", "G2.placeholder")
AI_RATINGS = {"L1": 80}  # AI clubs play on ratings: every squad man needs one (generated counts) from L1


def thresholds_for(profile: str = "T1") -> dict:
    """The threshold table of a profile (a fresh copy; T1 is THRESHOLDS itself, values unchanged)."""
    if profile not in PROFILES:
        raise ValueError(f"profile must be one of {PROFILES}")
    if profile == "T1":
        return THRESHOLDS
    t = {k: dict(v) for k, v in THRESHOLDS.items()}
    for k in AI_OFF:
        for lv in LEVELS:
            t[k][lv] = None
    t["G2.ratings"].update(AI_RATINGS)
    return t


LABELS = {
    "G1.core": "participants in core", "G1.blockers": "pack-ready blockers",
    "G1.men11": "clubs with >=11 sourced men", "G1.men14": "clubs with >=14 sourced men",
    "G1.grounds": "clubs with a ground", "G1.capacity": "clubs with ground capacity",
    "G1.towns": "club towns present in places", "G2.sourced": "squad men sourced",
    "G2.placeholder": "placeholder men", "G2.births": "exact birth dates",
    "G2.positions": "men with a position", "G2.ratings": "men with evidence ratings", "G2.economy": "season economy", "G3.rules": "era rule events coded",
}
# D65: at L1/L2 these conditions count a value as met when it is sourced OR generated (labelled `generated`, see gen_fill.py:
# `generated: true` on the person, a rating source starting `generated`); at L3 only sourced values count.
GEN_KEYS = ("G1.men11", "G1.grounds", "G1.capacity", "G2.sourced", "G2.placeholder", "G2.births", "G2.ratings", "G2.positions", "G2.economy")
GEN_LEVELS = ("L1", "L2")
ECONOMY_NAMES = {0: "inherit", 1: "sourced"}
ECONOMY_GEN_NAMES = {0: "inherit", 1: "filled"}  # D67: sourced, rule-in-force, inherit-sourced or generated


def _json(path: Path, default):
    return pack_ready._json(path, default)


def _pct(n: int, d: int) -> float:
    return round(100.0 * n / d, 1) if d else 0.0


def _norm(d) -> str:
    """A date `YYYY[-MM[-DD]]` as a sortable `YYYY-MM-DD` (missing parts are 01)."""
    parts = str(d or "").split("-")
    parts += ["01"] * (3 - len(parts))
    return "-".join(parts[:3])


def window(season: str) -> tuple[str, str]:
    y = int(season[:4])
    if len(season) == 4:  # calendar-year season (Argentina, D43): every month in the year
        return f"{y}-01-01", f"{y}-12-31"
    return f"{y}-07-01", f"{y + 1}-06-30"


def calendar_seasons(staging: Path = STAGING) -> list[str]:
    """Staged calendar-year seasons (YYYY folders whose season.json has an inverted countryCalendars entry)."""
    out = []
    for d in sorted((staging / "seasons").glob("[12][0-9][0-9][0-9]")):
        sj = _json(d / "season.json", {})
        if isinstance(sj, dict) and any(isinstance(c, dict) and c.get("inverted") for c in sj.get("countryCalendars") or []):
            out.append(d.name)
    return out


def staged_seasons(staging: Path = STAGING) -> list[str]:
    """Every season folder of staging with a season.json (START65-03: a start season such as 1965-66 is outside
    pack_ready.SEASONS but is measured the same way)."""
    return sorted(d.name for d in (staging / "seasons").glob("*") if (d / "season.json").exists())


def _rows(path: Path) -> list:
    d = _json(path, [])
    if isinstance(d, dict) and isinstance(d.get("rows"), list):  # sidecars written as {"_comment": ..., "rows": [...]}
        return d["rows"]
    return d if isinstance(d, list) else []


ECON_CORE_ITEMS = (("contracts", "seasonWageMin"), ("contracts", "seasonWageMax"),
                   ("economy", "leagueAdmissionPence"), ("economy", "prizeMoneyPence"))


ECON_SOURCED = ("sourced", "rule-in-force")  # L3
ECON_FILLED = ECON_SOURCED + ("inherit-sourced", "generated")  # D67: L1/L2 also take these (economy_build.fill_league_items)


def _economy_sourced(season_dir: Path, statuses=ECON_SOURCED) -> bool:
    side = _json(season_dir / "economy_provenance.json", {})
    for f, field in ECON_CORE_ITEMS:
        prov = ((side.get(f) or {}).get("league") or {}).get(field) if isinstance(side, dict) else None
        if not isinstance(prov, dict) or prov.get("status") not in statuses:
            return False
    return True


def exact_birth(p: dict) -> bool:
    """A full date that is not the `-01-01` year-only fill."""
    b = p.get("born")
    return isinstance(b, str) and len(b) == 10 and not b.endswith("-01-01")


def is_placeholder(p: dict) -> bool:
    # The birth decides, not the id: many "-1865" ids already carry a corrected real birth (e.g. 1873) and keep the
    # old suffix; a man is a placeholder only if marked so or his birth is still the bare 1865 placeholder year.
    b = str(p.get("born") or "")
    return p.get("confidence") == "placeholder" or b == "1865"


def town_present(club: str, name: str, places: list[dict], club_towns: dict | None = None) -> bool:
    """A sourced club→place row in proposed/club_towns.json whose place exists, or else a place whose id equals the club
    id, or whose id or name opens the club id or name (`blackburn`). Clubs carry no town field, so `notts-county` →
    `nottingham` or `royal-arsenal` → `plumstead` can only come from the sidecar (R-718, 2026-12-04)."""
    if club_towns and club in club_towns:
        ids = {str(pl.get("id", "")) for pl in places}
        if club_towns[club] in ids:
            return True
    nm = (name or "").lower()
    for pl in places:
        pid = str(pl.get("id", ""))
        if not pid:
            continue
        if pid == club or club.startswith(pid + "-") or nm.startswith(str(pl.get("name", "")).lower() + " "):
            return True
    return False


HISTORY_SKIP = ("G1.men11", "G1.men14", "G1.grounds", "G1.capacity", "G1.towns")


def is_history_only(season: str, sj: dict | None = None) -> bool:
    """Wartime seasons ship as history only (no start, no play). From data: season.json `historyOnly: true/false`;
    without the flag the pack_ready.WARTIME seasons (regional wartime competitions, no Football League edition) count."""
    if isinstance(sj, dict) and "historyOnly" in sj:
        return bool(sj["historyOnly"])
    return season in pack_ready.WARTIME


EUROPEAN_KEYS = ("european", "europe", "mitropa", "champions", "uefa", "cup-winners", "fairs", "latin-cup")


def is_european(edition: dict) -> bool:
    """A continental cup edition (its clubs are opponents, not members of the pack's countries)."""
    comp = str(edition.get("competition") or edition.get("id") or "").lower()
    return any(k in comp for k in EUROPEAN_KEYS)


def measure(season: str, staging: Path = STAGING, core_root: Path = CORE_ROOT) -> dict:
    """The measured values of every condition for one season, plus a few detail counts."""
    core = core_root / "core"
    rep = pack_ready.season_report(season, staging, core_root)
    members = rep.get("members") or []
    squads = _rows(staging / "seasons" / season / "squads.json") or _rows(core / "seasons" / season / "squads.json")
    by_club = {s.get("club"): s for s in squads if isinstance(s, dict)}
    people = {p.get("id"): p for p in pack_ready.loaded(core_root, "people.json") + _rows(staging / "people.json") if isinstance(p, dict)}
    proposed = staging / "proposed"

    # GATE-SCOPE: G1 rows count only clubs of the season's `countries`; the rest (continental cup opponents) are listed
    sj = _json(next((p for p in (staging / "seasons" / season / "season.json", core / "seasons" / season / "season.json")
                     if p.exists()), staging / "none.json"), {})
    sj = sj if isinstance(sj, dict) else {}
    history_only = is_history_only(season, sj)
    countries = set(sj.get("countries") or [])
    club_country = {c.get("id"): c.get("country") for c in pack_ready.loaded(core_root, "clubs.json") + _rows(staging / "clubs.json")
                    if isinstance(c, dict)}
    all_members = members
    eds = [e for e in sj.get("editions") or [] if isinstance(e, dict)]
    domestic = {c for e in eds if not is_european(e) for c in e.get("participants") or []}  # a Welsh club in the League stays in
    euro_only = {c for e in eds if is_european(e) for c in e.get("participants") or []}
    # GATE-SCOPE2: staged squads of foreign clubs count as out of scope even when no edition names them
    squad_clubs = {t[0] for t in rep["squads"]} | set(by_club)
    out_of_scope = sorted(c for c in set(all_members) | euro_only | squad_clubs
                          if countries and club_country.get(c) and club_country[c] not in countries and c not in domestic)
    members = [c for c in all_members if c not in out_of_scope]  # unknown country stays in scope: nothing hides silently
    sq_in = [t for t in rep["squads"] if t[0] not in out_of_scope]

    men: list[str] = []
    for c in members:
        men += list((by_club.get(c) or {}).get("players") or [])
    uniq = list(dict.fromkeys(men))
    known = [people[m] for m in uniq if m in people]
    # every positions sidecar: R-701 wrote positions_1892-94.json, R-710 positions_1892-94_scot.json (the old name stays read)
    pos_rows = {r.get("person") for f in sorted(proposed.glob("positions_*.json")) for r in _rows(f)
                if isinstance(r, dict) and r.get("season") in (season, None) and r.get("position")}
    with_pos = sum(1 for m in uniq if m in pos_rows or (people.get(m) or {}).get("position"))
    rd = _json(proposed / "ratings_RAT-E1.json", {})
    rated = {r.get("person") for r in (rd.get("rows") if isinstance(rd, dict) else rd) or []
             if isinstance(r, dict) and r.get("season") == season}
    n = len(uniq)
    clubs_n = len(members)
    c11 = sum(1 for _c, _n, s in sq_in if s >= 11)
    c14 = sum(1 for _c, _n, s in sq_in if s >= 14)

    grounds = {g.get("id"): g for g in pack_ready.loaded(core_root, "grounds.json") + _rows(staging / "grounds.json") if isinstance(g, dict)}
    # every ground-history sidecar (R-703, R-742, ...), not only R-703's file (2026-12-04)
    gh_rows = [r for f in sorted(proposed.glob("ground_history_*.json")) for r in _rows(f) if isinstance(r, dict)]
    gh = {r.get("ground") for r in gh_rows if r.get("season") == season and isinstance(r.get("capacity"), (int, float))}
    gids = {c: (by_club.get(c) or {}).get("ground") for c in members}
    gen_ground = {c for c in members if gen_fill.ground_generated(by_club.get(c) or {})}  # GEN-GROUNDS: carried forward
    has_ground_gen = sum(1 for g in gids.values() if g and g in grounds)
    has_ground = sum(1 for c, g in gids.items() if g and g in grounds and c not in gen_ground)
    has_cap = sum(1 for g in gids.values()
                  if g and (isinstance((grounds.get(g) or {}).get("capacity"), (int, float)) or g in gh))

    # D67: a club whose ground has no sourced capacity gets a generated one (record, stands or era baseline)
    cap_basis = {"record": 0, "stands": 0, "baseline": 0}
    for g in sorted({g for g in gids.values() if g and g in grounds}):
        if not (isinstance((grounds.get(g) or {}).get("capacity"), (int, float)) or g in gh):
            _cap, basis = gen_fill.capacity_for(g, season, gen_fill.record_attendance(gh_rows, g, season, grounds.get(g)),
                                                gen_fill.stand_total(gh_rows, g, season))
            cap_basis[basis] += sum(1 for x in gids.values() if x == g)
    has_cap_gen = has_cap + sum(cap_basis.values())

    places = _rows(staging / "places.json") + _rows(core / "places.json")
    clubs = {c.get("id"): c for c in pack_ready.loaded(core_root, "clubs.json") + _rows(staging / "clubs.json") if isinstance(c, dict)}
    club_towns = {r.get("club"): r.get("place") for r in _rows(proposed / "club_towns.json")
                  if isinstance(r, dict) and r.get("club") and r.get("place") and r.get("sources")}
    towns = sum(1 for c in members if town_present(c, (clubs.get(c) or {}).get("name", ""), places, club_towns))

    # economy (ECON-01): sourced when the staged economy_provenance.json sidecar of the season have no inherited or missing
    # core item (wage min/max, league admission, prize money) on the league standing, else inherit
    lo, hi = window(season)
    econ = _economy_sourced(staging / "seasons" / season)
    econ_gen = _economy_sourced(staging / "seasons" / season, ECON_FILLED)

    events = _rows(staging / "era" / "events.json") + pack_ready.loaded(core_root, "era/events.json")
    rules = [e for e in events if isinstance(e, dict) and e.get("kind") == "rule"
             and lo <= _norm(e.get("effective") or e.get("announced")) <= hi]
    # ARG-PLAY-8b: a news-only press note (no effect by design) is not a rule the season must code; every pack since
    # DC-04a (the 1891 IFAB penalty-vote letters are news-only rule rows)
    rules = [e for e in rules if not (e.get("message") or {}).get("newsOnly")]
    coded = sum(1 for e in rules if e.get("effects"))

    # D65: what the generator's fill (gen_fill, run by promote_season) adds on top of the sourced values
    sizes = [s for _c, _n, s in sq_in]
    gen = {
        "G1.men11": _pct(sum(1 for sz in sizes if sz + gen_fill.topup_count(sz) >= gen_fill.MEN_TARGET), len(sizes)),
        "G1.grounds": _pct(has_ground_gen, clubs_n), "G1.capacity": _pct(has_cap_gen, clubs_n),
        "G2.economy": 1 if econ_gen else 0,
        "G2.sourced": _pct(len(known), n),
        "G2.placeholder": _pct(sum(1 for p in known if is_placeholder(p) and not gen_fill.is_generated(p)
                                   and gen_fill.birth_for(p, season) is None) + (n - len(known)), n),
        "G2.births": _pct(sum(1 for p in known if exact_birth(p) or gen_fill.birth_for(p, season)), n),
        "G2.ratings": _pct(sum(1 for m in uniq if m in rated or m in people), n),
        "G2.positions": _pct(sum(1 for m in uniq if m in pos_rows or m in people), n),
    }
    if history_only:  # wartime: shipped as history only, no start or play: these rows are skipped (value None)
        for k in HISTORY_SKIP:
            gen.pop(k, None)
    placeholders = sum(1 for p in known if is_placeholder(p)) + (n - len(known))
    res = {
        "G1.core": _pct(len(all_members) - len(rep["missing_in_core"]), len(all_members)),
        "G1.blockers": len(rep["blockers"]),
        "G1.men11": _pct(c11, len(sq_in)), "G1.men14": _pct(c14, len(sq_in)),
        "G1.grounds": _pct(has_ground, clubs_n), "G1.capacity": _pct(has_cap, clubs_n),
        "G1.towns": _pct(towns, clubs_n),
        "G2.sourced": _pct(sum(s for _c, _n, s in rep["squads"]), sum(nn for _c, nn, _s in rep["squads"])),
        "G2.placeholder": _pct(placeholders, n),
        "G2.births": _pct(sum(1 for p in known if exact_birth(p)), n),
        "G2.positions": _pct(with_pos, n),
        "G2.ratings": _pct(sum(1 for m in uniq if m in rated), n),
        "G2.economy": 1 if econ else 0,
        "G3.rules": _pct(coded, len(rules)) if rules else 100.0,
        "_gen": gen,
        "_detail": {"men": n, "clubs": clubs_n, "rule_events": len(rules), "economy_sourced": econ, "economy_filled": econ_gen,
                    "capacity_generated_by": cap_basis, "grounds_generated": sorted(gen_ground),
                    "out_of_scope": out_of_scope, "history_only": history_only},
    }
    if history_only:
        for k in HISTORY_SKIP:
            res[k] = None
    return res


def passes(key: str, value, level: str, table: dict | None = None):
    table = table or THRESHOLDS
    t = table[key].get(level)
    if t is None or value is None:
        return None
    return value >= t if table[key]["op"] == "min" else value <= t


def evaluate(season: str, staging: Path = STAGING, core_root: Path = CORE_ROOT, profile: str = "T1") -> dict:
    table = thresholds_for(profile)
    m = measure(season, staging, core_root)
    conds = [{"key": key, "gate": key.split(".")[0], "label": LABELS[key], "measured": m[key],
              "generated": m["_gen"].get(key),
              "thresholds": {lv: table[key][lv] for lv in LEVELS},
              "pass": {lv: passes(key, m["_gen"].get(key) if key in GEN_KEYS and lv in GEN_LEVELS else m[key], lv, table)
                       for lv in LEVELS}} for key in table]

    def reached(cs) -> int:
        n = 0
        for lv in LEVELS:
            if all(c["pass"][lv] is not False for c in cs):
                n += 1
            else:
                break
        return n

    gates = {g: reached([c for c in conds if c["gate"] == g]) for g in ("G1", "G2", "G3")}
    low = min(gates.values())
    return {"season": season, "profile": profile, "conditions": conds, "gates": {g: f"L{v}" if v else "none" for g, v in gates.items()},
            "level": f"L{low}" if low else "none", "detail": m["_detail"]}


def _fmt(key: str, v) -> str:
    if v is None:
        return "-"
    sym = ">=" if THRESHOLDS[key]["op"] == "min" else "<="
    u = THRESHOLDS[key]["unit"]
    if u == "lvl":
        return f"{sym}{ECONOMY_NAMES.get(v, v)}"
    return f"{sym}{v:g}{'%' if u == '%' else ''}"


def render(res: dict, level: str = "L3") -> list[str]:
    g = res["gates"]
    out = [f"== {res['season']} [{res.get('profile', 'T1')}]: level {res['level']} (G1 {g['G1']}, G2 {g['G2']}, G3 {g['G3']}); status checks {level} ==",
           f"{'gate':<4} {'condition':<30} {'sourced / +generated':>20} {'L1':>11} {'L2':>11} {'L3':>11}  status"]
    for c in res["conditions"]:
        k, mv = c["key"], c["measured"]
        u = THRESHOLDS[k]["unit"]
        if mv is None:
            out.append(f"{c['gate']:<4} {c['label']:<30} {'history-only':>20} "
                       + " ".join(f"{_fmt(k, c['thresholds'][lv]):>11}" for lv in LEVELS) + "  -")
            continue
        shown = ECONOMY_NAMES[mv] if u == "lvl" else f"{mv:g}{'%' if u == '%' else ''}"
        if c.get("generated") is not None and u == "lvl":  # D67: sourced level (L3) / with the filled items (L1, L2)
            shown = f"{ECONOMY_NAMES[mv]} / {ECONOMY_GEN_NAMES[c['generated']]}"
        elif c.get("generated") is not None:  # D65: sourced share (L3) / with the generated fill (L1, L2)
            shown = f"{mv:g}% / {c['generated']:g}%"
        ok = c["pass"][level]
        status = "-" if ok is None else ("PASS" if ok else "FAIL")
        out.append(f"{c['gate']:<4} {c['label']:<30} {shown:>20} "
                   + " ".join(f"{_fmt(k, c['thresholds'][lv]):>11}" for lv in LEVELS) + f"  {status}")
    oos = res["detail"].get("out_of_scope")
    if oos:
        out.append(f"out_of_scope ({len(oos)} clubs of other countries, not counted in G1): " + ", ".join(oos))
    out.append(f"highest level reached: {res['level']}")
    return out


def summary_line(res: dict) -> str:
    g = res["gates"]
    return f"{res['season']:<10} {res['level']:<5} G1 {g['G1']:<5} G2 {g['G2']:<5} G3 {g['G3']}"


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("season", nargs="?", help="a season of pack_ready.SEASONS, e.g. 1892-93")
    ap.add_argument("--level", choices=LEVELS, default="L3", help="level the status column checks (default L3)")
    ap.add_argument("--profile", choices=PROFILES, default="T1", help="T1 (default, as before) or AI (clubs the career only simulates)")
    ap.add_argument("--all", action="store_true", help="one summary line per season")
    ap.add_argument("--json", action="store_true", help="machine output")
    ap.add_argument("--staging", type=Path, default=STAGING)
    ap.add_argument("--core-root", type=Path, default=CORE_ROOT)
    a = ap.parse_args(argv)
    if a.all:
        seasons = pack_ready.SEASONS
    elif a.season in pack_ready.SEASONS or a.season in calendar_seasons(a.staging) or a.season in staged_seasons(a.staging):
        seasons = [a.season]
    else:
        ap.error(f"give a season of {pack_ready.SEASONS[0]}..{pack_ready.SEASONS[-1]}, a staged season folder, or --all")
    results = [evaluate(s, a.staging, a.core_root, a.profile) for s in seasons]
    if a.json:
        print(json.dumps(results if a.all else results[0], indent=2))
    elif a.all:
        print("\n".join(summary_line(r) for r in results))
    else:
        print("\n".join(render(results[0], a.level)))
    return 0


if __name__ == "__main__":
    sys.exit(main())
