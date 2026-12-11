"""VAL-03 (docs/design/SEASON_PACKS.md §7): the season-pack rules `validate.py` runs once every pack is read.

Pure functions over parsed JSON; `check_season_packs` reports through a `validate.Report` (error/warn). Used by
`validate.scan` and, for the day-rule maths and the era size, by `staging.py validate --pack-ready`.
"""
from __future__ import annotations

import datetime
import re
from collections import Counter, defaultdict

SEASON_ID = re.compile(r"^(\d{4})-(\d{2}|\d{4})$")
CALENDAR_YEAR_ID = re.compile(r"^(\d{4})$")  # a calendar-year season (Argentina...): only for inverted-calendar countries


def calendar_year_start(sid, season) -> int | None:
    """The year of a `YYYY` season id when every country of the season (`countries`) has an inverted `countryCalendars`
    entry (DATA_MODEL MC-03); None otherwise (2026-12-04, D61 PM: Argentina 1893)."""
    m = CALENDAR_YEAR_ID.match(sid) if isinstance(sid, str) else None
    if not m or not isinstance(season, dict):
        return None
    countries = [c for c in season.get("countries") or [] if isinstance(c, str)]
    inverted = {c.get("country") for c in season.get("countryCalendars") or []
                if isinstance(c, dict) and c.get("inverted") is True}
    return int(m.group(1)) if countries and all(c in inverted for c in countries) else None
LEAGUE_COMPETITION = "football-league"
SECOND_COMPETITION = "football-league-second"  # SJ-91: the Second Division from 1892-93
LEAGUE_COMPETITIONS = (LEAGUE_COMPETITION, SECOND_COMPETITION)
ONE_POINT_ZERO = range(1888, 1893)       # start years of the 1.0 seasons (1888-89 .. 1892-93)
WEEKDAY = {"monday": 0, "tuesday": 1, "wednesday": 2, "thursday": 3, "friday": 4, "saturday": 5, "sunday": 6}
# SEASON_PACKS §7 rule 9: a man in two squads of one season is an error once the 1889-92 packs are in core
# (PACK-89, 16 Dec). PREP-DRY2: flipped on once every scoped double was resolved (0 in 1889-93); a man in two squads needs a sourced `moves` entry.
STRICT_SQUAD_DUPLICATES = True


def start_year(sid) -> int | None:
    m = SEASON_ID.match(sid) if isinstance(sid, str) else None
    return int(m.group(1)) if m else None


def monthday_date(md: str, year: int) -> datetime.date | None:
    """`MM-DD` of the season starting in `year`: July to December fall in `year`, January to June in the next."""
    try:
        m, d = int(md[:2]), int(md[3:])
        return datetime.date(year if m >= 7 else year + 1, m, d)
    except (ValueError, TypeError):
        return None


def resolve_day_rule(rule, year: int) -> datetime.date | None:
    """A day rule (`onOrAfter`/`onOrBefore` month-day + weekday) of the season starting in `year`."""
    if not isinstance(rule, dict) or rule.get("weekday") not in WEEKDAY:
        return None
    wd = WEEKDAY[rule["weekday"]]
    if isinstance(rule.get("onOrAfter"), str):
        d = monthday_date(rule["onOrAfter"], year)
        return d + datetime.timedelta(days=(wd - d.weekday()) % 7) if d else None
    if isinstance(rule.get("onOrBefore"), str):
        d = monthday_date(rule["onOrBefore"], year)
        return d - datetime.timedelta(days=(d.weekday() - wd) % 7) if d else None
    return None


def parse_day(v) -> datetime.date | None:
    try:
        return datetime.date.fromisoformat(v)
    except (TypeError, ValueError):
        return None


def calendar_for(sid: str, seasons: dict) -> tuple[dict | None, str | None]:
    """(calendar, season id it comes from): the season's own, else the latest earlier one (it inherits)."""
    y = start_year(sid)
    for s in sorted((x for x in seasons if start_year(x) is not None and start_year(x) <= (y or 0)),
                    key=start_year, reverse=True):
        cal = (seasons[s] or {}).get("calendar")
        if isinstance(cal, dict):
            return cal, s
    return None, None


def first_league_day(sid: str, seasons: dict) -> datetime.date | None:
    y = start_year(sid)
    if y is None:
        return None
    cal, _ = calendar_for(sid, seasons)
    d = resolve_day_rule(((cal or {}).get("league") or {}).get("opens"), y)
    return d or datetime.date(y, 9, 1)


_EVENTS_CACHE: dict = {}  # id(events) -> (events, sorted (day, event) list): era_param runs once per edition


def _sorted_events(events: list) -> list:
    hit = _EVENTS_CACHE.get(id(events))
    if hit is not None and hit[0] is events and hit[2] == [id(d) for d, _w in events]:
        return hit[1]
    evs = []
    for data, _w in events:
        for ev in data if isinstance(data, list) else []:
            if isinstance(ev, dict) and parse_day(ev.get("effective")):
                evs.append((parse_day(ev["effective"]), ev))
    evs.sort(key=lambda e: e[0])
    _EVENTS_CACHE[id(events)] = (events, evs, [id(d) for d, _w in events])
    return evs


def era_param(param: str, day: datetime.date, baselines: list, events: list):
    """The value of an era parameter ("league.topDivisionClubs") on `day`: baseline, then the events in effective
    order (`set`/`add`/`scale`; an `adoption` ramp is not applied: it has no bearing on a count of chairs)."""
    group, _, name = param.partition(".")
    val = None
    for data, _w in baselines:
        if isinstance(data, dict):
            val = ((data.get("parameters") or {}).get(group) or {}).get(name)
    for eff, ev in _sorted_events(events):
        if eff > day:
            break
        for ef in ev.get("effects") or []:
            if not isinstance(ef, dict) or ef.get("param") != param or not isinstance(ef.get("value"), (int, float)):
                continue
            if ef.get("op") == "set":
                val = ef["value"]
            elif isinstance(val, (int, float)) and ef.get("op") == "add":
                val += ef["value"]
            elif isinstance(val, (int, float)) and ef.get("op") == "scale":
                val *= ef["value"]
    return val


def covered_moves(squads: list) -> set:
    """Men with a sourced `moves` entry in some squad of the season."""
    out = set()
    for sq in squads:
        for mv in (sq.get("moves") or []) if isinstance(sq, dict) else []:
            if isinstance(mv, dict) and mv.get("source") and isinstance(mv.get("person"), str):
                out.add(mv["person"].lower())
    return out


def promoted_clubs(season) -> set:
    """Clubs the pack plays: members of every edition of the season (League, Alliance, Second Division, FA Cup entrants)."""
    out = set()
    if isinstance(season, dict):
        for ed in season.get("editions") or []:
            if isinstance(ed, dict):
                out.update(c for c in ed.get("participants") or [] if isinstance(c, str))
    return out


def double_squad_men(squads: list, dual_clubs=frozenset(), promoted=None) -> dict[str, list[str]]:
    """Men in 2+ squads of the season. A club marked `amateurDual` (an amateur touring/old-boys/university side such
    as Corinthians: men hold a League or Alliance place AND play for it, era-true) never makes a double on its own:
    a man is listed only if two or more of his clubs are NOT marked. The mark is on the club record or the squad.
    `promoted` (PREP-DEDUPE3): when given, only clubs in that set count (cap-source clubs outside the pack's editions
    are a note, not a conflict)."""
    dual_clubs = set(dual_clubs) | {sq.get("club") for sq in squads if isinstance(sq, dict) and sq.get("amateurDual")}
    seen: dict[str, list[str]] = defaultdict(list)
    for sq in squads:
        if isinstance(sq, dict):
            for pid in sq.get("players") or []:
                seen[pid].append(sq.get("club"))
    return {p: c for p, c in seen.items() if len(c) > 1
            and sum(1 for x in c if x not in dual_clubs and (promoted is None or x in promoted)) > 1}


def check_calendar(sid: str, cal: dict, rep, where: str):
    y = start_year(sid)
    if y is None:
        return
    lg = cal.get("league") or {}
    opens, closes = resolve_day_rule(lg.get("opens"), y), resolve_day_rule(lg.get("closes"), y)
    if opens and closes and not opens < closes:
        rep.error(f"{where}.league", f"opens {opens} is not before closes {closes}")
    for cup in cal.get("cups") or []:
        if not isinstance(cup, dict):
            continue
        cw = f"{where}.cups[{cup.get('competition')}]"
        o, fd, fin = (resolve_day_rule(cup.get(k), y) for k in ("opens", "firstDraw", "final"))
        pf = monthday_date(cup["properFrom"], y) if isinstance(cup.get("properFrom"), str) else None
        steps = [("opens", o), ("firstDraw", fd), ("properFrom", pf), ("final", fin)]
        known = [(n, d) for n, d in steps if d]
        for (n1, d1), (n2, d2) in zip(known, known[1:]):
            if d1 > d2:
                rep.error(cw, f"{n1} {d1} is after {n2} {d2} (order: opens, firstDraw, properFrom, final)")
        for n, d in known:
            if d.year not in (y, y + 1):
                rep.error(cw, f"{n} {d} is outside the season {y}-{y + 1}")


def check_season_packs(rep, seasons: dict, manifests: list, squads_by_season: dict, results: list,
                       baselines: list, events: list, strict_dupes: bool | None = None, dual_clubs=frozenset()):
    """`seasons`: id -> season.json; `manifests`: (pack id, pack.json); `results`: (records, where, season);
    `baselines`/`events`: (data, where) as read by `check_era`."""
    strict = STRICT_SQUAD_DUPLICATES if strict_dupes is None else strict_dupes
    for sid, season in seasons.items():
        w = f"season {sid}"
        y = start_year(sid)
        if y is None:
            y = calendar_year_start(sid, season)
        if y is None:
            if CALENDAR_YEAR_ID.match(str(sid)):
                rep.error(w, f"`{sid}` is a calendar-year id: allowed only when every country of the season (`countries`) "
                             "has an inverted `countryCalendars` entry; other seasons use YYYY-YY")
            else:
                rep.error(w, f"`{sid}` is not a season id (YYYY-YY)")
            continue
        if not isinstance(season, dict):
            continue
        # 1: start falls in the season; a 1.0 season without a calendar
        st = season.get("start")
        if isinstance(st, str) and st[:4].isdigit() and int(st[:4]) != y:
            rep.error(w, f"`start` {st} is not in the season {sid} names (year {y})")
        if y in ONE_POINT_ZERO and not isinstance(season.get("calendar"), dict):
            rep.warn(w, "no `calendar` (a 1.0 season inherits the latest earlier one)")
        if isinstance(season.get("calendar"), dict):
            check_calendar(sid, season["calendar"], rep, f"{w}.calendar")
        # 2: edition ids and one edition per competition
        comps = Counter()
        for ed in season.get("editions") or []:
            if not isinstance(ed, dict):
                continue
            comp = ed.get("competition")
            comps[comp] += 1
            if isinstance(comp, str) and ed.get("id") != f"{comp}-{sid}":
                rep.error(f"{w} edition `{ed.get('id')}`", f"id must be `{comp}-{sid}`")
        for comp, n in comps.items():
            if n > 1:
                rep.error(w, f"{n} editions of `{comp}` (one per competition per season)")
        # 3: League size vs the era on the first League day
        for ed in season.get("editions") or []:
            if not isinstance(ed, dict) or ed.get("competition") != LEAGUE_COMPETITION:
                continue
            parts = ed.get("participants")
            day = first_league_day(sid, seasons)
            want = era_param("league.topDivisionClubs", day, baselines, events) if day else None
            if isinstance(parts, list) and isinstance(want, (int, float)) and len(parts) != want:
                rep.error(f"{w} edition `{ed.get('id')}`",
                          f"{len(parts)} participants, but era `league.topDivisionClubs` is {want:g} on {day}")
        # 3b (SJ-91): a Second Division edition needs the era to run two divisions that day, and its size follows
        # `league.secondDivisionClubs` where the era defines it (LG-1892a); the era does not know it yet, so no size check then
        for ed in season.get("editions") or []:
            if not isinstance(ed, dict) or ed.get("competition") != SECOND_COMPETITION:
                continue
            parts = ed.get("participants")
            day = first_league_day(sid, seasons)
            want = era_param("league.secondDivisionClubs", day, baselines, events) if day else None
            if isinstance(parts, list) and isinstance(want, (int, float)) and want > 0 and len(parts) != want:
                rep.error(f"{w} edition `{ed.get('id')}`",
                          f"{len(parts)} participants, but era `league.secondDivisionClubs` is {want:g} on {day}")
            first = [e for e in season.get("editions") or [] if isinstance(e, dict) and e.get("competition") == LEAGUE_COMPETITION]
            if isinstance(parts, list) and first and set(parts) & set(first[0].get("participants") or []):
                rep.error(f"{w} edition `{ed.get('id')}`", "a club sits in both divisions")
    # 1: `pack.json` `seasons` contiguous (each one starts the year after the one before)
    for pack, man in manifests:
        if not isinstance(man, dict):
            continue
        years = [start_year(s) for s in man.get("seasons") or []]
        if None not in years and any(b != a + 1 for a, b in zip(years, years[1:])):
            rep.error(f"{pack}/pack.json", f"`seasons` {man.get('seasons')} are not contiguous, in order")
    # 6: a pack's start seasons: every League member has an XI
    for pack, man in manifests:
        if not isinstance(man, dict):
            continue
        for sid in man.get("startSeasons") or []:
            squads = {sq.get("club"): sq for sq in squads_by_season.get(sid, []) if isinstance(sq, dict)}
            for ed in (seasons.get(sid) or {}).get("editions") or []:
                if isinstance(ed, dict) and ed.get("competition") == LEAGUE_COMPETITION:
                    for club in ed.get("participants") or []:
                        n = len((squads.get(club) or {}).get("players") or [])
                        if n < 11:
                            rep.error(f"season {sid} edition `{ed.get('id')}`",
                                      f"start season: `{club}` has {n} players in its squad (needs 11)")
    # 7: results belong to their edition's members; a League edition has n(n-1)
    for data, where, sid in results:
        editions = {e.get("id"): e for e in (seasons.get(sid) or {}).get("editions") or [] if isinstance(e, dict)}
        per_edition = Counter()
        for i, r in enumerate(data):
            if not isinstance(r, dict) or r.get("edition") not in editions:
                continue
            per_edition[r["edition"]] += 1
            members = set(editions[r["edition"]].get("participants") or [])
            for side in ("home", "away"):
                if r.get(side) not in members:
                    rep.error(f"{where}[{i}]", f"{side} `{r.get(side)}` is not a participant of `{r['edition']}`")
        for eid, n in per_edition.items():
            ed = editions[eid]
            if ed.get("competition") in LEAGUE_COMPETITIONS and isinstance(ed.get("participants"), list):
                k = len(ed["participants"])
                if n != k * (k - 1):
                    rep.error(where, f"League edition `{eid}` has {n} results, {k} clubs play {k * (k - 1)}")
    # 9: a man in two squads of one season
    for sid, squads in squads_by_season.items():
        if start_year(sid) is None or not isinstance(squads, list):
            continue
        ok = covered_moves(squads)
        # moves: both clubs must hold the man
        by_club = {sq.get("club"): set(sq.get("players") or []) for sq in squads if isinstance(sq, dict)}
        for sq in squads:
            for mv in (sq.get("moves") or []) if isinstance(sq, dict) else []:
                if isinstance(mv, dict) and mv.get("person") not in by_club.get(mv.get("from"), set()) | \
                        by_club.get(mv.get("to"), set()):
                    rep.error(f"season {sid} `{sq.get('club')}`.moves", f"`{mv.get('person')}` is in neither squad of the move")
        if strict and y_in_range(sid):
            promoted = promoted_clubs(seasons.get(sid)) or None
            scoped = double_squad_men(squads, dual_clubs, promoted)
            for pid, clubs in sorted(double_squad_men(squads, dual_clubs).items()):
                if pid.lower() in ok:
                    continue
                msg = f"in {len(clubs)} squads ({', '.join(map(str, clubs))}) with no sourced `moves` entry"
                if pid in scoped:
                    rep.error(f"season {sid} `{pid}`", msg)
                else:
                    rep.warn(f"season {sid} `{pid}`", msg + " (a club outside the pack's editions: a note)")


def y_in_range(sid: str) -> bool:
    y = start_year(sid)
    return y is not None and 1889 <= y <= 1892
