"""VAL-03: `validate_staging.py --pack-ready <season|all>`: a short report of what a season pack still lacks before
PACK-89..92 can promote it (SEASON_PACKS §7). Reads staging, core and the reference CSVs of `docs/data/`; writes nothing.
The report always exits 0; the BLOCKERS lines are what stops promotion, the NOTES lines are thin data the game's
generator fills (Q-6 A: a pack promotes sourced men only).
"""
from __future__ import annotations

import csv
import json
from pathlib import Path

import season_rules

SEASONS = ["1889-90", "1890-91", "1891-92", "1892-93", "1893-94", "1894-95", "1895-96", "1896-97", "1897-98",
           "1898-99", "1899-1900", "1900-01", "1901-02", "1902-03", "1903-04", "1904-05",
           "1905-06", "1906-07", "1907-08", "1908-09", "1909-10", "1910-11", "1911-12", "1912-13", "1913-14",
           "1914-15", "1915-16", "1916-17", "1917-18", "1918-19", "1919-20", "1920-21", "1921-22", "1922-23", "1923-24",
           "1924-25", "1925-26", "1926-27", "1927-28", "1928-29", "1929-30", "1930-31", "1931-32", "1932-33",
           "1933-34", "1934-35", "1935-36", "1936-37", "1937-38",
           "1938-39"]  # R-501: Pack B; R-533: Pack C to 1914-15; R-563: Pack D 1915-16 to 1924-25; R-574: Pack E to 1938-39
# R-563: the war seasons have no Football League and no FA Cup: the pack is the regional wartime editions of season.json
WARTIME = ["1915-16", "1916-17", "1917-18", "1918-19"]
# From 1892-93 there are two Leagues (the Second Division is a competition of its own); before, one. The seasons come
# from each staged season.json (R-410): a `football-league-second` edition means two divisions; this dict is the fallback.
DIVISIONS = {"1892-93": [("football-league", "_first"), ("football-league-second", "_second")]}
FA_CUP = "fa-cup"
THIRDS = [("football-league-third", "_third"), ("football-league-third-north", "_third_north"),
          ("football-league-third-south", "_third_south")]


def _json(path: Path, default):
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return default


def loaded(core_root: Path, fname: str) -> list:
    """PACK-92 (D68): the rows of `fname` in every pack the game loads (gamedata/index.txt, core first): a season pack's
    clubs, grounds and men are in the game as much as core's. Without an index, core only."""
    index = core_root / "index.txt"
    names = ["core"]
    if index.exists():
        names = [l.strip() for l in index.read_text(encoding="utf-8").splitlines()
                 if l.strip() and not l.lstrip().startswith("#")] or names
    out = []
    for n in names:
        rows = _json(core_root / n / fname, [])
        out += rows if isinstance(rows, list) else []
    return out


def _csv(path: Path) -> list[dict]:
    try:
        with path.open(encoding="utf-8", newline="") as f:
            return list(csv.DictReader(f))
    except OSError:
        return []


def _int(v):
    try:
        return int(v)
    except (TypeError, ValueError):
        return None


def table_from_results(rows: list[dict]) -> dict[str, list[int]]:
    """club -> [played, won, drawn, lost, gf, ga, points] from result rows (2 points a win, 1 a draw)."""
    t: dict[str, list[int]] = {}
    for r in rows:
        hg, ag = _int(r.get("home_goals")), _int(r.get("away_goals"))
        if hg is None or ag is None:
            continue
        for club, f, a in ((r["home_id"], hg, ag), (r["away_id"], ag, hg)):
            x = t.setdefault(club, [0] * 7)
            x[0] += 1
            x[4] += f
            x[5] += a
            if f > a:
                x[1] += 1
                x[6] += 2
            elif f == a:
                x[2] += 1
                x[6] += 1
            else:
                x[3] += 1
    return t


def adjustments(history: list, season: str, comp: str) -> dict[str, int]:
    """club -> signed points of the `adjustment` records of a season's history.json for one League edition."""
    out: dict[str, int] = {}
    for h in history if isinstance(history, list) else []:
        if isinstance(h, dict) and h.get("kind") == "adjustment" and h.get("edition") == f"{comp}-{season}"                 and len(h.get("clubs") or []) == 1 and isinstance(h.get("points"), int):
            out[h["clubs"][0]] = out.get(h["clubs"][0], 0) + h["points"]
    return out


LATAM_LEAGUES = {"argentine-primera-division": "_argentina", "argentine-primera-b": "_argentina-b", "argentine-primera-c": "_argentina-c", "argentine-primera-d": "_argentina-d", "argentine-first-league": "_argentina-first", "uruguayan-segunda-division": "_uruguay-b", "chilean-segunda-division": "_chile-b", "peruvian-segunda-division": "_peru-b", "argentine-faf-primera-division": "_argentina-faf",
                 "argentine-aam-primera-division": "_argentina-aam",
                 "argentine-aaaf-primera-division-amateur": "_argentina-aaaf", "uruguayan-fuf-primera-division": "_uruguay-fuf",
"uruguayan-primera-division": "_uruguay",
                 "campeonato-paulista": "_sao-paulo", "campeonato-carioca": "_rio",
                 "campeonato-paulista-apea": "_sao-paulo-apea", "campeonato-paulista-laf": "_sao-paulo-laf", "campeonato-carioca-afrj": "_rio-afrj",
                 "campeonato-carioca-amea": "_rio-amea", "campeonato-carioca-lcf": "_rio-lcf",
                 "argentine-copa-de-honor": "_argentina-honor",
                 "campeonato-carioca-fmd": "_rio-fmd", "campeonato-carioca-lfrj": "_rio-lfrj", "campeonato-paulista-lpf-pro": "_sao-paulo-lpf", "paraguayan-primera-division": "_paraguay", "peruvian-primera-division": "_peru",
                 "la-paz-football-association-championship": "_bolivia",
                 "football-association-of-chile-championship": "_chile",
                 "santiago-football-association-league": "_chile-santiago",
                 "liga-central-de-football-de-santiago": "_chile-santiago",
                 "chilean-primera-division": "_chile-pro", "venezuelan-primera-division": "_venezuela",
                 "colombian-primera-division": "_colombia", "guayaquil-amateur-championship": "_ecuador",
                 "guayaquil-professional-championship": "_ecuador",  # R-881: the professional Guayaquil league from 1951
                 "ecuadorian-national-championship": "_ecuador-national"}  # R-891: the national championship from 1957


def is_leagueless(sj) -> bool:
    """ARG-PLAY-8b (D61 gate rule): a season.json with an `editions` list holding no league (nothing but cups, or
    nothing at all), as Argentina 1890 before its first league. Its pack is judged on the clubs, grounds, squads,
    economy and era rules it can have, not on league members, tables or results. A season.json without `editions`
    (not yet staged that far) is not leagueless."""
    if not isinstance(sj, dict) or not isinstance(sj.get("editions"), list):
        return False
    return not any(isinstance(e, dict) and "cup" not in str(e.get("competition", "")).lower() for e in sj["editions"])


def divisions_of(season: str, sj) -> list[tuple[str, str]]:
    """(competition, file suffix) per League of a season: from the season.json editions, else the fallback dict."""
    comps = {e.get("competition") for e in (sj or {}).get("editions") or [] if isinstance(e, dict)}
    latam = [(c, x) for c, x in LATAM_LEAGUES.items() if c in comps]
    if latam and len(season) == 4:  # calendar-year seasons only: a split season (England, Mexico 1902-03) gates England
        # PACKS_ROADMAP item 3 (Argentina 1893, D43) and the LATAM first seasons (producer 5 Dec): calendar-year
        # seasons, one League per country, files results_<YYYY>_<country>.csv
        return latam
    if "football-league-second" in comps:
        # R-571: the Third Division(s) of 1920-21 and later are Leagues of their own, each with its reference files
        thirds = [(c, x) for c, x in THIRDS if c in comps]
        return [("football-league", "_first"), ("football-league-second", "_second")] + thirds
    if sj is not None and "football-league" in comps:
        return [("football-league", "")]
    if season in DIVISIONS:
        return DIVISIONS[season]
    # R-501: every season from 1892-93 has two Leagues, even before its season.json is staged (the 1898-1905 pack)
    if season in SEASONS and SEASONS.index(season) >= SEASONS.index("1892-93"):
        return [("football-league", "_first"), ("football-league-second", "_second")]
    return [("football-league", "")]


# points per win / draw / loss where a league printed another system than 2-1-0 (both are accepted for it):
# Peru scored 3 a win, 2 a draw, 1 a loss (RSSSF peruhist; 1931-42 tables reproduce it); its 1944 table fits 3-1-0
POINTS = {"peruvian-primera-division": ((3, 2, 1), (3, 1, 0))}


def _alt_points(comp: str, w: int, d: int, l: int) -> set[int]:
    """The points a W-D-L record gives under each printed system of the league (POINTS)."""
    return {a * w + b * d + c * l for a, b, c in POINTS.get(comp, ())}


def _deducted(note: str) -> bool:
    """A sourced deduction is noted: "2 points deducted", "lost 1 point for a walkover"."""
    n = note.lower()
    return "deduct" in n or ("lost" in n and "point" in n and "lost the points" not in n)


def table_problems(rows: list[dict], comp: str = "") -> list[str]:
    """Internal checks of a reference table: P = W+D+L, points = 2W+D (or the league's POINTS system),
    goals for = goals against in total."""
    out = []
    for r in rows:
        v = [_int(r.get(k)) for k in ("played", "won", "drawn", "lost", "gf", "ga", "points")]
        if None in v:
            out.append(f"{r.get('club_id')} has a missing figure")
        elif v[0] != v[1] + v[2] + v[3]:
            out.append(f"{r.get('club_id')} played {v[0]} != W+D+L {v[1] + v[2] + v[3]}")
        elif v[6] != 2 * v[1] + v[2] and v[6] not in _alt_points(comp, v[1], v[2], v[3]) \
                and not _deducted(r.get("note") or ""):
            out.append(f"{r.get('club_id')} points {v[6]} != 2W+D {2 * v[1] + v[2]}")
    if rows and all(_int(r.get(k)) is not None for r in rows for k in ("gf", "ga"))             and not any("goals do not balance" in (r.get("note") or "") for r in rows)             and sum(_int(r["gf"]) for r in rows) != sum(_int(r["ga"]) for r in rows):
        out.append("goals for and against do not total the same")
    return out


def table_exceptions(data: Path, season: str, comp: str) -> list[dict]:
    """R-571: the printed exceptions of one League edition from `docs/data/table_exceptions.json`: `takeover` (the
    `from` club's matches count for the `into` club's printed row) and `conflict` (the printed table and the printed
    grid disagree for `clubs`: a note, not a blocker). Each entry has season, competition, clubs, reason, sources."""
    raw = _json(data / "table_exceptions.json", [])
    if not isinstance(raw, list):
        return []
    return [e for e in raw if isinstance(e, dict) and e.get("season") == season and e.get("competition") == comp
            and e.get("kind") in ("takeover", "conflict")]


def apply_exceptions(calc: dict[str, list[int]], exceptions: list[dict]) -> None:
    """Fold each takeover's `from` club into its `into` club in the computed table (in place)."""
    for e in exceptions:
        if e.get("kind") == "takeover" and e.get("from") in calc:
            src = calc.pop(e["from"])
            dst = calc.setdefault(e["into"], [0] * 7)
            for i in range(7):
                dst[i] += src[i]


def _void_row(r: dict) -> bool:
    """A results row that is not a match of the printed table: no goals, and the source marks it annulled / void /
    abandoned / suspended / cancelled / not played -- unless it also names an award or walkover (those count)."""
    if (r.get("home_goals") or "").strip():
        return False
    s = (r.get("source") or "").lower()
    lead = s.split(";", 2)[1].strip() if s.count(";") >= 1 else ""
    if lead.startswith(("replay", "continuation")):
        return False  # a replay / continuation is a match even when its score is not printed (its note cites the original)
    if "annulled" in s or "void" in s:  # an annulment (even of an award) removes the match from the table
        return True
    if any(w in s for w in ("award", "walkover", "w.o.", "wp/lp", "wp-lp", "wp:lp", "lp:wp", "lp/wp", "lp-wp",
                            "decided on points", "lost points",
                            "won the points", "lost the points")):
        return False  # abandoned / not played but awarded: counts
    return any(w in s for w in ("abandoned", "suspended", "cancel", "not played", "not realized", "not counted"))


def division_report(data: Path, season: str, suffix: str, label: str, adj: dict[str, int] | None = None) -> dict:
    """Reference CSVs of one division: results present, count, table present, table reproduced."""
    res_name = f"results_{season}{suffix}.csv"
    results = _csv(data / res_name)
    table_rows = []
    for f in sorted(data.glob("league_table_*.csv")):
        if suffix and not f.stem.endswith(suffix):
            continue
        if not suffix and any(f.stem.endswith(s) for s in ("_first", "_second")):
            continue
        table_rows += [r for r in _csv(f) if r.get("season") == season]
    members = [r["club_id"] for r in sorted(table_rows, key=lambda r: _int(r.get("pos")) or 0)]
    out = {"label": label, "results_file": res_name, "results": len(results), "members": members,
           "table_rows": len(table_rows), "mismatches": [], "exception_notes": [],
           "table_rows_data": table_rows,
           # a row without goals that the source marks annulled / void / abandoned / suspended is not a match;
           # a row with a printed score always counts (an abandoned match whose score stood)
           "void_rows": sum(1 for r in results if _void_row(r))}
    out["table_problems"] = table_problems(table_rows, label)
    if results and table_rows:
        calc = table_from_results(results)
        exc = table_exceptions(data, season, label)
        apply_exceptions(calc, exc)
        pinned = {c for e in exc if e.get("kind") == "conflict" for c in e.get("clubs") or []}
        for e in exc:
            out["exception_notes"].append(f"{label} {season}: printed {e['kind']} "
                                          f"({', '.join(e.get('clubs') or [])}): {e.get('reason', '')}")
        for r in table_rows:
            want = [_int(r.get(k)) for k in ("played", "won", "drawn", "lost", "gf", "ga", "points")]
            got = list(calc.get(r["club_id"], [0] * 7))
            got[6] += (adj or {}).get(r["club_id"], 0)  # sourced points deduction (history.json `adjustment`)
            if want[6] is not None and want[6] != got[6] and want[:6] == got[:6] \
                    and want[6] in _alt_points(label, got[1], got[2], got[3]):
                got[6] = want[6]  # the league's printed points system (POINTS)
            if want[6] is not None and want[:6] == got[:6] and want[6] < got[6] and _deducted(r.get("note") or ""):
                got[6] = want[6]  # a printed deduction noted on the table row (Banfield 1941: 2 points a match)
            if want != got and r["club_id"] in pinned:
                out["exception_notes"].append(f"{label} {season}: printed conflict kept, {r['club_id']} table {want} "
                                              f"vs results {got}")
            elif want != got:
                out["mismatches"].append(f"{r['club_id']} table {want} vs results {got}")
    return out


def wartime_report(season: str, staging: Path, core_root: Path) -> dict:
    """R-563: 1915-19 report the wartime editions of season.json (every competition that ran), not a `football-league`."""
    data = staging.parent
    core = core_root / "core"
    rep: dict = {"season": season, "blockers": [], "notes": [], "wartime": True, "divisions": []}
    blockers, notes = rep["blockers"], rep["notes"]
    sj_path = next((p for p in (staging / "seasons" / season / "season.json", core / "seasons" / season / "season.json")
                    if p.exists()), None)
    sj = _json(sj_path, None) if sj_path else None
    rep["season_json"] = sj_path is not None
    editions = [e for e in (sj or {}).get("editions") or [] if isinstance(e, dict)]
    if sj is None:
        blockers.append("no season.json (staging or core)")
    elif not editions:
        blockers.append("season.json has no wartime editions")
    tables: dict[str, list[dict]] = {}
    for f in sorted(data.glob(f"wartime_tables_{season}.csv")):
        for r in _csv(f):
            tables.setdefault(r.get("tournament", ""), []).append(r)
    core_clubs = {c.get("id") for c in loaded(core_root, "clubs.json") if isinstance(c, dict)}
    stg_clubs = {c.get("id") for c in _json(staging / "clubs.json", []) if isinstance(c, dict)}
    members: list[str] = []
    for e in editions:
        parts = list(e.get("participants") or [])
        members += [c for c in parts if c not in members]
        rep["divisions"].append({"label": e.get("competition"), "members": parts, "results": 0, "results_file": "", "table_rows": 0,
                                 "table_problems": [], "mismatches": [], "edition": e.get("id")})
        if not parts:
            blockers.append(f"edition `{e.get('id')}` has no participants")
    for k, rows in tables.items():
        problems = table_problems(rows)
        if problems:
            blockers.append(f"wartime table `{k}` does not add up ({len(problems)}, e.g. {problems[0]})")
        have = sorted(r["club_id"] for r in rows)
        if not any(sorted(d["members"]) == have for d in rep["divisions"]):
            blockers.append(f"wartime table `{k}` clubs match no edition's participants")
    rep["members"] = members
    rep["missing_in_core"] = sorted(c for c in members if c not in core_clubs)
    unknown = [c for c in rep["missing_in_core"] if c not in stg_clubs]
    if rep["missing_in_core"]:
        blockers.append("clubs not in core: " + ", ".join(
            c + (" (staged)" if c in stg_clubs else " (NOT EVEN STAGED)") for c in rep["missing_in_core"]))
    if unknown:
        blockers.append("clubs unknown to staging too: " + ", ".join(unknown))
    rep["history_json"] = any((b / "seasons" / season / "history.json").exists() for b in (staging, core))
    if not rep["history_json"]:
        notes.append("no history.json (decisions of the year: reference only)")
    if not tables:
        notes.append(f"docs/data/wartime_tables_{season}.csv missing (final tables of the wartime competitions)")
    rep["facup_csv"] = False
    rep.update({"squads": [], "sourced_pct": 0, "placeholders": 0, "below11": [], "below14": [], "double_squad": 0,
                "double_squad_all": 0, "open_dedupe": 0, "held": 0})
    notes.append("wartime season: no Football League or FA Cup edition expected; squads are not required (guest players)")
    return rep


def season_report(season: str, staging: Path, core_root: Path) -> dict:
    if season in WARTIME:
        return wartime_report(season, staging, core_root)
    data = staging.parent
    core = core_root / "core"
    rep: dict = {"season": season, "blockers": [], "notes": []}
    blockers, notes = rep["blockers"], rep["notes"]

    # the League(s): members from the reference tables
    sj_path0 = next((p for p in (staging / "seasons" / season / "season.json", core / "seasons" / season / "season.json")
                     if p.exists()), None)
    sj0 = _json(sj_path0, None) if sj_path0 else None
    leagueless = is_leagueless(sj0)
    rep["leagueless"] = leagueless
    divs = [] if leagueless else divisions_of(season, sj0)
    hist_path = next((p for p in (staging / "seasons" / season / "history.json",
                                  core_root / "core" / "seasons" / season / "history.json") if p.exists()), None)
    history = _json(hist_path, []) if hist_path else []
    rep["divisions"] = [division_report(data, season, suf, comp, adjustments(history, season, comp))
                        for comp, suf in divs]
    members: list[str] = []
    editions0 = {e.get("competition"): e for e in (sj0 or {}).get("editions") or [] if isinstance(e, dict)}
    for d in rep["divisions"]:
        if not d["members"]:  # no table yet: the clubs of the staged edition, so squads and clubs are still checked
            d["members"] = list((editions0.get(d["label"]) or {}).get("participants") or [])
            d["from_season_json"] = True
        members += d["members"]
        if d["table_problems"]:
            blockers.append(f"{d['label']}: reference table does not add up ({len(d['table_problems'])}, "
                            f"e.g. {d['table_problems'][0]})")
        if not d["table_rows"]:
            blockers.append(f"{d['label']}: no league_table row for {season} in docs/data/league_table_*.csv")
        if not d["results"]:
            blockers.append(f"{d['label']}: {d['results_file']} missing or empty")
        else:
            n = len(d["members"])
            if d["label"] in LATAM_LEAGUES:
                # Argentina 1893 (roadmap item 3): no fixed round robin (triple rounds, withdrawals, a scratched round);
                # the printed table's games played set the count; annulled/void rows are not matches
                played = sum(_int(r.get("played")) or 0 for r in d.get("table_rows_data") or [])
                counted = d["results"] - d.get("void_rows", 0)
                if played and counted != played // 2:
                    blockers.append(f"{d['label']}: {counted} counted results, the printed table has {played // 2}")
            elif n and d["results"] != n * (n - 1):
                blockers.append(f"{d['label']}: {d['results']} results, {n} clubs play {n * (n - 1)}")
        if d["mismatches"]:
            blockers.append(f"{d['label']}: results do not reproduce the table ({len(d['mismatches'])} clubs, "
                            f"e.g. {d['mismatches'][0]})")
        notes += d["exception_notes"]
    if leagueless:  # the clubs the season fields: those with a squad in it (no league, so no members list)
        squads0 = _json(staging / "seasons" / season / "squads.json", None)
        if squads0 is None:
            squads0 = _json(core_root / "core" / "seasons" / season / "squads.json", [])
        members = list(dict.fromkeys(s.get("club") for s in squads0 if isinstance(s, dict) and s.get("club")))
    rep["members"] = members

    # clubs: core, staging
    core_clubs = {c.get("id") for c in loaded(core_root, "clubs.json") if isinstance(c, dict)}
    stg_clubs = {c.get("id") for c in _json(staging / "clubs.json", []) if isinstance(c, dict)}
    rep["missing_in_core"] = sorted(c for c in members if c not in core_clubs)
    unknown = [c for c in rep["missing_in_core"] if c not in stg_clubs]
    if rep["missing_in_core"]:
        blockers.append("clubs not in core: " + ", ".join(
            c + (" (staged)" if c in stg_clubs else " (NOT EVEN STAGED)") for c in rep["missing_in_core"]))
    if unknown:
        blockers.append("clubs unknown to staging too: " + ", ".join(unknown))

    # season.json: calendar, cup format, history
    sj_path = next((p for p in (staging / "seasons" / season / "season.json", core / "seasons" / season / "season.json")
                    if p.exists()), None)
    sj = _json(sj_path, None) if sj_path else None
    rep["season_json"] = sj_path is not None
    if sj is None:
        blockers.append("no season.json (staging or core)")
    else:
        cal_year = any(isinstance(c, dict) and c.get("inverted") for c in sj.get("countryCalendars") or [])
        if cal_year:  # Argentina (D43): calendar from countryCalendars; no FA Cup in that country
            if not any(isinstance(c, dict) and (c.get("league") or {}).get("opens") for c in sj.get("countryCalendars") or []):
                blockers.append("countryCalendars has no `league` opens/closes")
        elif leagueless:
            pass  # no league: no league opens/closes to ask for
        elif not isinstance(sj.get("calendar"), dict):
            blockers.append("season.json has no `calendar`")
        else:
            lg = sj["calendar"].get("league") or {}
            if not lg:
                blockers.append("calendar has no `league` opens/closes")
        cup = next((e for e in sj.get("editions") or [] if e.get("competition") == FA_CUP), None)
        if cup is None and not cal_year and not leagueless:
            blockers.append("no fa-cup edition")
        elif cup is not None and not isinstance(cup.get("format"), dict):
            blockers.append("fa-cup edition has no `format` (qualifying rounds, proper clubs, exemption)")
        eds = {e.get("competition"): e for e in sj.get("editions") or [] if isinstance(e, dict)}
        for comp, _s in divs:
            e = eds.get(comp)
            if e is None:
                blockers.append(f"season.json has no `{comp}` edition")
            elif sorted(e.get("participants") or []) != sorted(next((d["members"] for d in rep["divisions"]
                                                                      if d["label"] == comp), [])):
                blockers.append(f"`{comp}` edition participants differ from the reference table's clubs")
    hist = any((b / "seasons" / season / "history.json").exists() for b in (staging, core))
    rep["history_json"] = hist
    if not hist:
        notes.append("no history.json (AGM outcomes: reference only)")
    cup_csv = (data / f"facup_{season}.csv").exists()
    rep["facup_csv"] = cup_csv
    if not cup_csv:
        notes.append(f"docs/data/facup_{season}.csv missing (cup entry reference)")

    # squads and men
    squads = _json(staging / "seasons" / season / "squads.json", None)
    if squads is None:
        squads = _json(core / "seasons" / season / "squads.json", [])
    by_club = {s.get("club"): s for s in squads if isinstance(s, dict)}
    people = {p.get("id"): p for p in loaded(core_root, "people.json") + _json(staging / "people.json", [])
              if isinstance(p, dict)}

    def sourced(pid) -> bool:
        p = people.get(pid)
        return bool(p) and p.get("confidence") != "placeholder" and bool(p.get("sources"))

    rows, total, good, none_at_all = [], 0, 0, []
    for club in members:
        sq = by_club.get(club)
        men = list((sq or {}).get("players") or [])
        s = sum(1 for m in men if sourced(m))
        total += len(men)
        good += s
        rows.append((club, len(men), s))
        if sq is None:
            none_at_all.append(club)
    rep["squads"] = rows
    rep["sourced_pct"] = round(100 * good / total) if total else 0
    rep["placeholders"] = total - good
    rep["below11"] = [c for c, n, s in rows if s < 11]
    rep["below14"] = [c for c, n, s in rows if s < 14]
    if none_at_all:
        blockers.append("no squad record for: " + ", ".join(none_at_all))
    if rep["below11"]:
        notes.append(f"{len(rep['below11'])}/{len(members)} clubs under 11 sourced men (generator fills, Q-6 A): "
                     + ", ".join(f"{c} {s}" for c, n, s in rows if s < 11))
    if rep["placeholders"]:
        notes.append(f"{rep['placeholders']} squad men are placeholders or unsourced (promotion takes sourced men only)")

    # open conflicts: a man in two squads without a sourced move; pending dedupe pairs on this season's men
    sqs = [s for s in squads if isinstance(s, dict)]
    dual = {c.get("id") for c in _json(staging / "clubs.json", []) + _json(core / "clubs.json", []) if isinstance(c, dict) and c.get("amateurDual")}
    cov = season_rules.covered_moves(sqs)
    dup_all = {p: c for p, c in season_rules.double_squad_men(sqs, dual).items() if p.lower() not in cov}
    promoted = season_rules.promoted_clubs(sj) or None  # PREP-DEDUPE3: the squads the pack plays
    dup = {p: c for p, c in season_rules.double_squad_men(sqs, dual, promoted).items() if p.lower() not in cov}
    rep["double_squad"] = len(dup)
    rep["double_squad_all"] = len(dup_all)
    men_all = {m for s in sqs for m in s.get("players") or []}
    pend = [d for d in _json(staging / "proposed" / "dedupe.json", [])
            if isinstance(d, dict) and not d.get("applied") and d.get("confidence") != "rejected"
            and (d.get("keep") in men_all or d.get("drop") in men_all)]
    held = [h for h in _json(staging / "proposed" / "held_corrections.json", [])
            if isinstance(h, dict) and h.get("id") in men_all]
    rep["open_dedupe"], rep["held"] = len(pend), len(held)
    if dup:
        notes.append(f"{len(dup)} men in 2+ squads of the pack's clubs with no sourced `moves` entry "
                     "(a warning today, an error from PACK-89)")
    if len(dup_all) > len(dup):
        notes.append(f"{len(dup_all) - len(dup)} more in a cap-source club outside the pack's editions (listed, not blocking): "
                     + ", ".join(sorted(set(dup_all) - set(dup))))
    if pend:
        notes.append(f"{len(pend)} unapplied dedupe pairs touch this season's men")
    if held:
        notes.append(f"{len(held)} held corrections touch this season's men")
    return rep


def _table_state(d: dict) -> str:
    if not d["table_rows"]:
        return "not staged yet"
    if d["table_rows"] and not d["results"] and not d["table_problems"]:
        return "present and adds up (no results to reproduce it from)"
    return "reproduced" if d["table_rows"] and not d["mismatches"] else "NOT reproduced"


def render(rep: dict) -> list[str]:
    s = rep["season"]
    out = [f"== {s}: {'READY' if not rep['blockers'] else str(len(rep['blockers'])) + ' blocker(s)'} =="]
    if rep.get("wartime"):  # R-563: the wartime editions, no League/FA Cup lines
        out.append(f"  wartime season: {len(rep['divisions'])} edition(s): " + ", ".join(
            f"{d['edition']} ({len(d['members'])} clubs)" for d in rep["divisions"]))
        out.append(f"  season.json {'yes' if rep['season_json'] else 'NO'}, history.json {'yes' if rep['history_json'] else 'no'}")
        out.append(f"  clubs missing in core: {', '.join(rep['missing_in_core']) or 'none'}")
        for b in rep["blockers"]:
            out.append(f"  BLOCKER {b}")
        for n in rep["notes"]:
            out.append(f"  note    {n}")
        return out
    for d in rep["divisions"]:
        out.append(f"  {d['label']}: {len(d['members'])} members known, {d['results']} results "
                   f"({d['results_file']}), table {_table_state(d)}")
    out.append(f"  season.json {'yes' if rep['season_json'] else 'NO'}, history.json {'yes' if rep['history_json'] else 'no'}, "
               f"facup csv {'yes' if rep['facup_csv'] else 'no'}")
    if rep["squads"]:
        sizes = ", ".join(f"{c} {s}/{n}" for c, n, s in rep["squads"])
        out.append(f"  squads (sourced/listed): {len(rep['squads']) - len(rep['below11'])} of {len(rep['squads'])} clubs "
                   f"have 11+ sourced, {len(rep['squads']) - len(rep['below14'])} have 14+; {rep['sourced_pct']}% of "
                   f"listed men sourced, {rep['placeholders']} placeholder/unsourced")
        out.append(f"    {sizes}")
    out.append(f"  clubs missing in core: {', '.join(rep['missing_in_core']) or 'none'}")
    out.append(f"  open conflicts: {rep['double_squad']} double-squad men, {rep['open_dedupe']} dedupe pairs, "
               f"{rep['held']} held corrections")
    for b in rep["blockers"]:
        out.append(f"  BLOCKER {b}")
    for n in rep["notes"]:
        out.append(f"  note    {n}")
    return out


def run(arg: str, staging: Path, core_root: Path) -> int:
    seasons = SEASONS if arg == "all" else [arg]
    unknown = [s for s in seasons if s not in SEASONS]
    if unknown:
        print(f"--pack-ready: `{unknown[0]}` is not one of {', '.join(SEASONS)} or `all`")
        return 0
    reports = [season_report(s, staging, core_root) for s in seasons]
    for r in reports:
        print("\n".join(render(r)))
    print("pack-ready summary: " + "; ".join(
        f"{r['season']} {len(r['blockers'])} blockers" for r in reports))
    return 0
