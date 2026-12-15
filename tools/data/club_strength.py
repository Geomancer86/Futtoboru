"""START65-01 (RP-14): club strength 1965-66 for England (92 clubs) and Scotland (37).

    python tools/data/club_strength.py [--season 1965-66] [--out PATH]

Method (docs/design/RESEARCH_PLAN_1965.md section 4), all deterministic, no randomness:
 1. Elo pass per division over the season's results (start 1500). Dated rows run in date order; undated rows
    (the English grids) run in a fixed circle-method round order that mixes home and away games. K and the home
    advantage H are tuned once on the English divisions (grid search, Brier score) and reused for Scotland.
    Leagues with only a table get a table rating (goal difference per game x the slope fitted on England).
 2. The gap between adjacent divisions = mean rating change of clubs promoted/relegated between them in their
    first season, from league_table_<season>_<div>.csv of 1962-63..1964-65 (+ 1965-66). Pairs of seasons that are
    not staged yet leave the gap `placeholder` (clearly marked); the script picks the tables up when they appear.
 3. Cross-country anchor: the offset of each country's top division against the rest of Europe (foreign clubs at
    1500), fitted on the continental ties of 1964-65 and 1965-66 (England v foreign, Scotland v foreign, and
    England v Scotland ties). Too few ties -> `placeholder` offset 0.
 4. Output docs/data/staging/proposed/club_strength_<season>.json.
 5. Review flag (never a gate): Spearman between England's strength and the mean R of each club's evidence-rated
    XI (ratings_RAT-E1.json) where at least MIN_XI men are rated.
"""
from __future__ import annotations

import argparse
import csv
import json
import math
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
DATA = ROOT / "docs" / "data"
PROPOSED = DATA / "staging" / "proposed"

START = 1500.0
MIN_XI = 7
MIN_ANCHOR_TIES = 8
MIN_GAP_CLUBS = 4

# country -> ordered divisions (top first): (division key, results file stem, table file stem, league label)
COUNTRIES = {
    "england": [
        ("first", "results_{s}_first", "league_table_{s}_first", "England Division 1"),
        ("second", "results_{s}_second", "league_table_{s}_second", "England Division 2"),
        ("third", "results_{s}_third", "league_table_{s}_third", "England Division 3"),
        ("fourth", "results_{s}_fourth", "league_table_{s}_fourth", "England Division 4"),
    ],
    "scotland": [
        ("scottish-first", "scottish_results_{s}", "league_table_{s}_scottish-first", "Scotland Division 1"),
        ("scottish-second", "scottish_results_{s}_second", "league_table_{s}_scottish-second", "Scotland Division 2"),
    ],
}
# placeholder gap between division k and k+1 of a country, rating points (D30: flagged, not researched)
PLACEHOLDER_GAPS = {"england": [90.0, 80.0, 70.0], "scotland": [100.0]}
EURO_FILES = ["europeancup_1964-65", "europeancup_1965-66", "fairscup_1964-65", "fairscup_1965-66",
              "cupwinnerscup_1964-65", "cupwinnerscup_1965-66"]
K_GRID = [8, 10, 12, 16, 20, 24, 28, 32, 40]
H_GRID = list(range(0, 161, 10))


def read_csv(path: Path) -> list[dict]:
    if not path.exists():
        return []
    with path.open(encoding="utf-8", newline="") as f:
        return list(csv.DictReader(f))


def prev_season(season: str, back: int) -> str:
    y = int(season[:4]) - back
    return f"{y}-{str(y + 1)[2:]}"


def expected(dr: float) -> float:
    return 1.0 / (1.0 + 10.0 ** (-dr / 400.0))


def score(row: dict) -> float:
    h, a = int(row["home_goals"]), int(row["away_goals"])
    return 1.0 if h > a else 0.5 if h == a else 0.0


def order_games(rows: list[dict]) -> list[dict]:
    """Date order when every row is dated; else the circle-method round order (documented in the module docstring)."""
    if rows and all(r["date"] for r in rows):
        return sorted(rows, key=lambda r: (r["date"], r["home_id"], r["away_id"]))
    clubs = sorted({c for r in rows for c in (r["home_id"], r["away_id"])})
    idx = {c: i for i, c in enumerate(clubs)}
    n = max(len(clubs), 1)

    def key(r: dict):
        i, j = idx[r["home_id"]], idx[r["away_id"]]
        lo, hi = min(i, j), max(i, j)
        # round = (i + j) mod n spreads the pairs into rounds; the return leg (higher index at home) runs later
        return ((lo + hi) % n, 0 if i < j else 1, lo, hi)
    return sorted(rows, key=key)


def elo_pass(rows: list[dict], k: float, h: float) -> tuple[dict[str, float], dict[str, int], float]:
    """Return ratings, games per club and the summed squared error of the expected scores."""
    ratings: dict[str, float] = {}
    games: dict[str, int] = {}
    sq = 0.0
    for r in order_games(rows):
        hi, ai = r["home_id"], r["away_id"]
        rh, ra = ratings.get(hi, START), ratings.get(ai, START)
        e = expected(rh - ra + h)
        s = score(r)
        sq += (s - e) ** 2
        ratings[hi] = rh + k * (s - e)
        ratings[ai] = ra - k * (s - e)
        games[hi] = games.get(hi, 0) + 1
        games[ai] = games.get(ai, 0) + 1
    return ratings, games, sq


def tune(div_rows: list[list[dict]]) -> tuple[int, int, float]:
    """Grid search K and H on the English divisions (smallest total squared error, ties go to smaller K, H)."""
    best = None
    total_games = sum(len(rows) for rows in div_rows)
    for k in K_GRID:
        for h in H_GRID:
            sq = sum(elo_pass(rows, k, h)[2] for rows in div_rows)
            if best is None or sq < best[0] - 1e-12:
                best = (sq, k, h)
    return best[1], best[2], best[0] / max(total_games, 1)


def read_table(season: str, stem: str) -> list[dict]:
    rows = read_csv(DATA / (stem.format(s=season) + ".csv"))
    out = []
    for r in rows:
        try:
            out.append({"club": r["club_id"], "played": int(r["played"]), "gd": int(r["gf"]) - int(r["ga"])})
        except (KeyError, ValueError):
            continue
    return out


def table_rating(rows: list[dict], slope: float) -> dict[str, float]:
    """Goal difference per game, centred on the division, times the Elo slope: the table-only rating (zero mean)."""
    per = {r["club"]: r["gd"] / r["played"] for r in rows if r["played"] > 0}
    if not per:
        return {}
    mean = sum(per.values()) / len(per)
    return {c: slope * (g - mean) for c, g in per.items()}


def fit_slope(elo: dict[str, float], table: dict[str, float]) -> float:
    """Least squares through the origin: Elo deviation = slope x (gd per game deviation); table values here are gd/game."""
    xs, ys = [], []
    for c, g in table.items():
        if c in elo:
            xs.append(g)
            ys.append(elo[c])
    mx, my = sum(xs) / len(xs), sum(ys) / len(ys)
    sxx = sum((x - mx) ** 2 for x in xs)
    return sum((x - mx) * (y - my) for x, y in zip(xs, ys)) / sxx if sxx else 0.0


def spread_scales(within: dict[str, dict[str, float]], top: str) -> dict[str, float]:
    """Per division: min(1, sd of the top division / sd of this one). A lower division's within-division spread
    is wider than the top's (few games, no cross-links), so its deviations are scaled down to the top's spread."""
    def sd(vals: list[float]) -> float:
        m = sum(vals) / len(vals)
        return math.sqrt(sum((v - m) ** 2 for v in vals) / len(vals))
    if top not in within or len(within[top]) < 2:
        return {k: 1.0 for k in within}
    sd_top = sd(list(within[top].values()))
    return {k: (min(1.0, sd_top / sd(list(v.values()))) if len(v) >= 2 and sd(list(v.values())) > 0 else 1.0)
            for k, v in within.items()}


def division_gaps(country: str, divs: list, season: str, slope: float, seasons: list[str] | None = None,
                  placeholders: dict | None = None) -> tuple[list[float], list[str], list[int]]:
    """Per adjacent pair: the mean first-season rating change of moved clubs, or the placeholder.

    `seasons` (oldest first) and `placeholders` default to England/Scotland's (four seasons ending in `season`)."""
    gaps, kinds, counts = [], [], []
    seasons = seasons or [prev_season(season, b) for b in (3, 2, 1)] + [season]
    placeholders = placeholders or PLACEHOLDER_GAPS
    for d in range(len(divs) - 1):
        samples: list[float] = []
        for s0, s1 in zip(seasons, seasons[1:]):
            up0 = table_rating(read_table(s0, divs[d][2]), slope)
            lo0 = table_rating(read_table(s0, divs[d + 1][2]), slope)
            up1 = table_rating(read_table(s1, divs[d][2]), slope)
            lo1 = table_rating(read_table(s1, divs[d + 1][2]), slope)
            for c, r in sorted(up0.items()):  # relegated: new rating in the lower division minus old in the upper
                if c in lo1:
                    samples.append(lo1[c] - r)
            for c, r in sorted(lo0.items()):  # promoted: old rating in the lower division minus new in the upper
                if c in up1:
                    samples.append(r - up1[c])
        if len(samples) >= MIN_GAP_CLUBS:
            gaps.append(round(sum(samples) / len(samples), 1))
            kinds.append("sourced")
        else:
            gaps.append(placeholders[country][d])
            kinds.append("placeholder")
        counts.append(len(samples))
    return gaps, kinds, counts


def fit_anchor(clubs_abs: dict[str, tuple[str, float]], h: float, files: list[str] | None = None,
               countries: list[str] | None = None) -> dict[str, tuple[float, int]]:
    """Fit each country's top-division offset on the continental ties; foreign clubs sit at START."""
    files = files or EURO_FILES
    COUNTRIES = {c: None for c in countries} if countries else globals()["COUNTRIES"]
    ties = []
    for stem in files:
        for r in read_csv(DATA / (stem + ".csv")):
            hi, ai = r["home_id"], r["away_id"]
            if hi not in clubs_abs and ai not in clubs_abs:
                continue
            try:
                score(r)
            except (KeyError, ValueError):
                continue
            ties.append(r)
    nties = {c: sum(1 for r in ties if clubs_abs.get(r["home_id"], ("",))[0] == c
                    or clubs_abs.get(r["away_id"], ("",))[0] == c) for c in COUNTRIES}
    fit = {c: 0.0 for c in COUNTRIES}
    active = [c for c in COUNTRIES if nties[c] >= MIN_ANCHOR_TIES]
    if not active:
        return {c: (0.0, nties[c]) for c in COUNTRIES}

    prepared = []  # (home country or None, home base, away country or None, away base, score)
    for r in ties:
        hc, hv = clubs_abs.get(r["home_id"], (None, START))
        ac, av = clubs_abs.get(r["away_id"], (None, START))
        prepared.append((hc, hv, ac, av, score(r)))

    def loss(off: dict[str, float]) -> float:
        total = 0.0
        for hc, hv, ac, av, s in prepared:
            e = expected(hv + (off[hc] if hc else 0.0) - av - (off[ac] if ac else 0.0) + h)
            total += (s - e) ** 2
        return total

    grid = [x * 5.0 for x in range(-60, 61)]
    for _ in range(3):  # coordinate descent, deterministic
        for c in active:
            best = min(grid, key=lambda g: (loss({**fit, c: g}), abs(g)))
            fit[c] = best
    return {c: (fit[c], nties[c]) for c in COUNTRIES}


def rank(values: list[float]) -> list[float]:
    order = sorted(range(len(values)), key=lambda i: values[i])
    ranks = [0.0] * len(values)
    i = 0
    while i < len(order):
        j = i
        while j + 1 < len(order) and values[order[j + 1]] == values[order[i]]:
            j += 1
        for t in range(i, j + 1):
            ranks[order[t]] = (i + j) / 2.0 + 1.0
        i = j + 1
    return ranks


def spearman(a: list[float], b: list[float]) -> float | None:
    if len(a) < 3:
        return None
    ra, rb = rank(a), rank(b)
    ma, mb = sum(ra) / len(ra), sum(rb) / len(rb)
    num = sum((x - ma) * (y - mb) for x, y in zip(ra, rb))
    den = math.sqrt(sum((x - ma) ** 2 for x in ra) * sum((y - mb) ** 2 for y in rb))
    return num / den if den else None


def evidence_xi_means(season: str, clubs: set[str]) -> dict[str, float]:
    path = PROPOSED / "ratings_RAT-E1.json"
    if not path.exists():
        return {}
    by_club: dict[str, list[float]] = {}
    for r in json.loads(path.read_text(encoding="utf-8")).get("rows", []):
        if r.get("season") == season and r.get("club") in clubs and r.get("R") is not None:
            by_club.setdefault(r["club"], []).append(float(r["R"]))
    out = {}
    for c, rs in by_club.items():
        if len(rs) >= MIN_XI:
            top = sorted(rs, reverse=True)[:11]
            out[c] = sum(top) / len(top)
    return out


def percentile(values: list[float], v: float) -> float:
    """Share of the set strictly below v, plus half the ties, in percent (one decimal)."""
    below = sum(1 for x in values if x < v)
    equal = sum(1 for x in values if x == v)
    return round(100.0 * (below + 0.5 * (equal - 1)) / max(len(values) - 1, 1), 1)


def build(season: str) -> dict:
    eng = COUNTRIES["england"]
    div_rows = {}
    for country, divs in COUNTRIES.items():
        for key, res, tab, label in divs:
            div_rows[key] = read_csv(DATA / (res.format(s=season) + ".csv"))
    k, h, mse = tune([div_rows[d[0]] for d in eng if div_rows[d[0]]])

    # step 1: within-division ratings (deviation from the division mean) and the table slope
    within: dict[str, dict[str, float]] = {}
    games: dict[str, dict[str, int]] = {}
    method: dict[str, dict[str, str]] = {}
    tables: dict[str, list[dict]] = {}
    for country, divs in COUNTRIES.items():
        for key, res, tab, label in divs:
            tables[key] = read_table(season, tab)
    eng_elo, eng_tab = {}, {}
    for country, divs in COUNTRIES.items():
        for key, *_r in divs:
            rows = div_rows[key]
            if not rows:
                continue
            ratings, g, _ = elo_pass(rows, k, h)
            within[key], games[key] = {c: v - START for c, v in ratings.items()}, g
            method[key] = {c: "results" for c in ratings}
            if country == "england":
                eng_elo.update(within[key])
                gdg = {r["club"]: r["gd"] / r["played"] for r in tables[key] if r["played"]}
                m = sum(gdg.values()) / len(gdg) if gdg else 0.0
                eng_tab.update({c: v - m for c, v in gdg.items()})
    slope = fit_slope(eng_elo, eng_tab) if eng_tab else 0.0
    for country, divs in COUNTRIES.items():
        for key, *_ in divs:
            if key in within:
                continue
            tr = table_rating(tables[key], slope)  # results missing: table-only fallback
            within[key], games[key] = tr, {r["club"]: r["played"] for r in tables[key]}
            method[key] = {c: "table" for c in tr}

    # step 2: division gaps
    gaps: dict[str, list[float]] = {}
    gap_kinds: dict[str, list[str]] = {}
    gap_n: dict[str, list[int]] = {}
    for country, divs in COUNTRIES.items():
        gaps[country], gap_kinds[country], gap_n[country] = division_gaps(country, divs, season, slope)

    # absolute rating before the country offset: top division mean START, lower ones lower by the gaps
    rel: dict[str, tuple[str, float, str]] = {}  # club -> (country, rating, division key)
    for country, divs in COUNTRIES.items():
        level = 0.0
        for i, (key, *_r) in enumerate(divs):
            if i > 0:
                level -= gaps[country][i - 1]
            for c, v in within[key].items():
                rel[c] = (country, START + level + v, key)

    # step 3: anchor
    anchor = fit_anchor({c: (v[0], v[1]) for c, v in rel.items()}, h)

    rows = []
    for c, (country, r, key) in sorted(rel.items()):
        off, _n = anchor[country]
        label = next(d[3] for d in COUNTRIES[country] if d[0] == key)
        res_stem = next(d[1] for d in COUNTRIES[country] if d[0] == key).format(s=season)
        tab_stem = next(d[2] for d in COUNTRIES[country] if d[0] == key).format(s=season)
        m = method[key][c]
        src = [f"docs/data/{res_stem if m == 'results' else tab_stem}.csv"]
        rows.append({"club": c, "league": label, "rating": round(r + off, 1), "games": games[key].get(c, 0),
                     "method": m, "sources": src, "_country": country})

    allr = [x["rating"] for x in rows]
    for x in rows:
        same = [y["rating"] for y in rows if y["league"] == x["league"]]
        x["percentile_world"] = percentile(allr, x["rating"])
        x["percentile_league"] = percentile(same, x["rating"])
    rows.sort(key=lambda x: (-x["rating"], x["club"]))

    # step 5: review flag
    xi = evidence_xi_means(season, {x["club"] for x in rows if x["_country"] == "england"})
    pairs = [(x["rating"], xi[x["club"]]) for x in rows if x["club"] in xi and x["_country"] == "england"]
    rho = spearman([p[0] for p in pairs], [p[1] for p in pairs]) if pairs else None
    for x in rows:
        del x["_country"]
    params = {
        "K": k, "home_advantage": h, "tuning_mse": round(mse, 5), "table_slope_per_gd_game": round(slope, 2),
        "division_gaps": {c: [{"gap": g, "kind": kd, "moved_clubs": n}
                              for g, kd, n in zip(gaps[c], gap_kinds[c], gap_n[c])] for c in COUNTRIES},
        "country_offset": {c: {"offset": anchor[c][0], "ties": anchor[c][1],
                               "kind": "anchor" if anchor[c][1] >= MIN_ANCHOR_TIES else "placeholder"}
                           for c in COUNTRIES},
        "review_spearman_england_vs_evidence_xi": {
            "rho": None if rho is None else round(rho, 3), "clubs": len(pairs), "flag_threshold": 0.7,
            "flag": "n/a" if rho is None else ("ok" if rho >= 0.7 else "REVIEW")},
    }
    return {
        "_comment": ("START65-01 (RP-14): proposed club strength, Elo-style rating points (mean of the top English "
                     "division about 1500 + offset). percentile_world is over the clubs rated in this file (England + "
                     "Scotland) until other countries are added. Division gaps / offsets marked placeholder are not "
                     "researched (D30). Proposal only, never gamedata. Regenerate: python tools/data/club_strength.py"),
        "season": season, "params": params, "clubs": rows,
    }


# ---- ARG65-01: Argentina 1965 (calendar-year seasons) ----------------------------------------------------------
ARG_DIVS = [
    ("argentine-primera-division", "results_{s}_argentina", "league_table_{s}_argentina", "Argentina Primera A"),
    ("argentine-primera-b", "results_{s}_argentina-b", "league_table_{s}_argentina-b", "Argentina Primera B"),
    ("argentine-primera-c", "results_{s}_argentina-c", "league_table_{s}_argentina-c", "Argentina Primera C"),
    ("argentine-primera-d", "results_{s}_argentina-d", "league_table_{s}_argentina-d", "Argentina Primera D"),
]
# A-B gap 130: the two 1965->1966 movers (Colon, Quilmes) dropped 131.5 on average (RB3-CLUBSTR65); n=2, so placeholder (D30)
ARG_PLACEHOLDER_GAPS = {"argentina": [130.0, 80.0, 70.0]}
ARG_ANCHOR_FILES = ["copalibertadores_1965"]
ARG_SEASON_FILE = "staging/seasons/{s}/season.json"  # staged edition lists (RP-11), under docs/data
ARG_EDITION_IDS = {"argentine-primera-division": "argentine-primera-division-{s}", "argentine-primera-b": "argentine-primera-b-{s}",
                   "argentine-primera-c": "argentine-primera-c-{s}", "argentine-primera-d": "argentine-primera-d-{s}"}
ARG_D_PLACEHOLDER_BELOW = 30.0  # placeholder band: this far under the weakest rated D club (D30, not researched)


def edition_participants(season: str) -> dict[str, list[str]]:
    """league key -> participants of the staged 1965 edition (empty when the season file is not staged)."""
    path = DATA / ARG_SEASON_FILE.format(s=season)
    if not path.exists():
        return {}
    editions = {e["id"]: e.get("participants", []) for e in json.loads(path.read_text(encoding="utf-8")).get("editions", [])}
    return {k: editions[v.format(s=season)] for k, v in ARG_EDITION_IDS.items() if v.format(s=season) in editions}


def build_argentina(season: str = "1965", extra_d: list[str] | None = None) -> dict:
    """Rate Argentina's four levels. A and B by Elo over results, C and D by table (least squares slope fitted on
    A and B, which have both), gaps from movers (tables 1962..1966), anchor from the Copa Libertadores ties.
    K and H come from tune() on the English divisions of 1965-66, as for England and Scotland."""
    eng = COUNTRIES["england"]
    k, h, _mse = tune([rows for rows in (read_csv(DATA / (d[1].format(s="1965-66") + ".csv")) for d in eng) if rows])
    within, games, method, tables = {}, {}, {}, {}
    arg_elo, arg_tab = {}, {}
    for key, res, tab, _label in ARG_DIVS:
        tables[key] = read_table(season, tab)
        rows = [r for r in read_csv(DATA / (res.format(s=season) + ".csv"))
                if r["home_goals"].strip() != "" and r["away_goals"].strip() != ""]  # a suspended match has no score
        if not rows:
            continue
        ratings, g, _ = elo_pass(rows, k, h)
        within[key], games[key] = {c: v - START for c, v in ratings.items()}, g
        method[key] = {c: "results" for c in ratings}
        gdg = {r["club"]: r["gd"] / r["played"] for r in tables[key] if r["played"]}
        m = sum(gdg.values()) / len(gdg) if gdg else 0.0
        arg_elo.update({c: v for c, v in within[key].items()})
        arg_tab.update({c: v - m for c, v in gdg.items()})
    slope = fit_slope(arg_elo, arg_tab) if len(arg_tab) >= 3 else 0.0
    for key, *_ in ARG_DIVS:
        if key in within:
            continue
        tr = table_rating(tables[key], slope)
        within[key], games[key] = tr, {r["club"]: r["played"] for r in tables[key]}
        method[key] = {c: "table" for c in tr}
    y = int(season)
    gaps, kinds, counts = division_gaps("argentina", ARG_DIVS, season, slope,
                                        seasons=[str(y - b) for b in (3, 2, 1)] + [season, str(y + 1)],
                                        placeholders=ARG_PLACEHOLDER_GAPS)
    scales = spread_scales(within, ARG_DIVS[0][0])
    rel, level = {}, 0.0
    for i, (key, *_r) in enumerate(ARG_DIVS):
        if i > 0:
            level -= gaps[i - 1]
        for c, v in within[key].items():
            rel[c] = ("argentina", START + level + v * scales.get(key, 1.0), key)
    anchor = fit_anchor({c: (v[0], v[1]) for c, v in rel.items()}, h, files=ARG_ANCHOR_FILES, countries=["argentina"])
    off, nties = anchor["argentina"]
    rows = []
    for c, (_country, r, key) in sorted(rel.items()):
        label, res, tab = next((d[3], d[1], d[2]) for d in ARG_DIVS if d[0] == key)
        m = method[key][c]
        stem = (res if m == "results" else tab).format(s=season)
        rows.append({"club": c, "league": key, "league_label": label, "rating": round(r + off, 1),
                     "games": games[key].get(c, 0), "method": m, "sources": [f"docs/data/{stem}.csv"]})
    d_rated = [x["rating"] for x in rows if x["league"] == ARG_DIVS[3][0]]
    d_floor = round((min(d_rated) if d_rated else START + level + off) - ARG_D_PLACEHOLDER_BELOW, 1)
    # edition participants without a rated row (the 13 Primera D clubs outside the Octogonal) -> placeholder at the
    # floor of their league: D floor as above, B/C floor 30 under the weakest rated club of that league
    missing: dict[str, list[str]] = {k: [] for k, *_ in ARG_DIVS}
    for key, plist in edition_participants(season).items():
        missing[key] += [c for c in plist if c not in rel]
    missing[ARG_DIVS[3][0]] += list(extra_d or [])  # --extra-d override / addition
    for key, label in ((d[0], d[3]) for d in ARG_DIVS):
        have = {x["club"] for x in rows}
        fl = d_floor if key == ARG_DIVS[3][0] else round(
            min([x["rating"] for x in rows if x["league"] == key] or [START]) - ARG_D_PLACEHOLDER_BELOW, 1)
        for c in sorted(set(missing[key]) - have):
            rows.append({"club": c, "league": key, "league_label": label, "rating": fl, "games": 0,
                         "method": "placeholder",
                         "sources": [f"placeholder: edition participant without a {season} table row, "
                                     "bottom band of its league (D30)"]})
    allr = [x["rating"] for x in rows]
    for x in rows:
        same = [y2["rating"] for y2 in rows if y2["league"] == x["league"]]
        x["percentile_world"] = percentile(allr, x["rating"])
        x["percentile_league"] = percentile(same, x["rating"])
    rows.sort(key=lambda x: (-x["rating"], x["club"]))
    params = {
        "K": k, "home_advantage": h, "table_slope_per_gd_game": round(slope, 2),
        "division_gaps": [{"gap": g, "kind": kd, "moved_clubs": n} for g, kd, n in zip(gaps, kinds, counts)],
        "country_offset": {"offset": off, "ties": nties,
                           "kind": "anchor" if nties >= MIN_ANCHOR_TIES else "placeholder",
                           "scale": "against the other Copa Libertadores 1965 clubs at 1500; not comparable with the "
                                    "England/Scotland offsets (no cross-continent link, placeholder 0)"},
        "d_placeholder_rating": d_floor,
        "spread_scale": {k: round(v, 3) for k, v in scales.items()},
    }
    return {
        "_comment": ("ARG65-01: proposed club strength Argentina 1965 (A, B, C, D), Elo-style points, Primera A mean "
                     "1500 + offset. percentile_world is over the Argentine clubs rated here. Primera D rated only for "
                     "the 8 Octogonal clubs (method table); every other participant of the staged edition gets method "
                     "placeholder at its league floor (--extra-d adds more). Gaps/offsets marked placeholder are not researched (D30). Proposal only, never "
                     "gamedata. Regenerate: python tools/data/club_strength.py --country argentina"),
        "season": season, "params": params, "clubs": rows,
    }


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--season", default=None)
    ap.add_argument("--country", default="england-scotland", choices=["england-scotland", "argentina"])
    ap.add_argument("--extra-d", default="", help="argentina: extra Primera D club ids (placeholder), on top of the staged edition list")
    ap.add_argument("--out", default=None)
    a = ap.parse_args()
    if a.country == "argentina":
        season = a.season or "1965"
        doc = build_argentina(season, [c for c in a.extra_d.split(",") if c])
        out = Path(a.out) if a.out else PROPOSED / f"club_strength_{season}.json"
        out.parent.mkdir(parents=True, exist_ok=True)
        out.write_text(json.dumps(doc, indent=1, ensure_ascii=False) + "\n", encoding="utf-8")
        p, meth = doc["params"], {}
        for c in doc["clubs"]:
            key = (c["league"], c["method"])
            meth[key] = meth.get(key, 0) + 1
        print(f"club_strength argentina {season}: {len(doc['clubs'])} clubs, K={p['K']}, H={p['home_advantage']}")
        for key, n in sorted(meth.items()):
            print(f"  {key[0]} {key[1]}: {n}")
        print("  gaps: " + ", ".join(f"{g['gap']} ({g['kind']}, n={g['moved_clubs']})" for g in p["division_gaps"]))
        o = p["country_offset"]
        print(f"  offset argentina: {o['offset']} ({o['kind']}, {o['ties']} ties); wrote {out}")
        return
    a.season = a.season or "1965-66"
    doc = build(a.season)
    out = Path(a.out) if a.out else PROPOSED / f"club_strength_{a.season}.json"
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps(doc, indent=1, ensure_ascii=False, sort_keys=False) + "\n", encoding="utf-8")
    p = doc["params"]
    meth: dict[str, int] = {}
    for c in doc["clubs"]:
        meth[c["method"]] = meth.get(c["method"], 0) + 1
    print(f"club_strength {a.season}: {len(doc['clubs'])} clubs, methods {meth}, K={p['K']}, H={p['home_advantage']}")
    for c, gs in p["division_gaps"].items():
        print(f"  gaps {c}: " + ", ".join(f"{g['gap']} ({g['kind']}, n={g['moved_clubs']})" for g in gs))
    for c, o in p["country_offset"].items():
        print(f"  offset {c}: {o['offset']} ({o['kind']}, {o['ties']} ties)")
    s = p["review_spearman_england_vs_evidence_xi"]
    print(f"  REVIEW FLAG Spearman England vs evidence XI: rho={s['rho']} over {s['clubs']} clubs -> {s['flag']}")
    print(f"  wrote {out}")


if __name__ == "__main__":
    main()
