"""RAT-E2b (RATINGS_FROM_EVIDENCE.md section 7, ROADMAP D62): validator rules for the rating evidence files
`proposed/evidence_R-*.json` (rows with leagueApps / leagueGoals / cupApps / caps; the honours-only file R-715 is skipped).

1. `leagueApps` is at most the club's League games that season (the `played` column of docs/data/league_table_*.csv,
   reference data, D17). A club with no League table that season (a Lancashire League side) is not checked.
2. `caps` are cumulative to the end of the season (section 2): a man's count never falls from one season to the next.
3. Null is never replaced by 0 (rule "never estimate a count"): a count of 0 beside a note that says the figure is
   unknown or not entered, a goals 0 on a row whose apps are null, and two rows for one man-season (two evidence files)
   where one says null and the other 0 are all flagged.
Rule 1 and 3 are warnings (fixing them is research work); a bad type or a falling caps count is an error.
"""
from __future__ import annotations

import csv
import json
import re
from pathlib import Path

COUNTS = ("leagueApps", "leagueGoals", "cupApps", "caps")
UNKNOWN_NOTE = re.compile(r"not entered|not split|unknown|no goal figure|no league figure|not given|not printed", re.I)


def club_games(data_dir: Path) -> dict:
    """{(season, club): League games played}, from the league_table_*.csv files."""
    games: dict = {}
    for p in sorted(Path(data_dir).glob("league_table_*.csv")):
        with open(p, encoding="utf-8", newline="") as f:
            for r in csv.DictReader(f):
                try:
                    games[(r["season"], r["club_id"])] = int(r["played"])
                except (KeyError, ValueError):
                    pass
    return games


def load_rows(staging: Path) -> list:
    """[(file name, row)] of every evidence row that has count fields."""
    out = []
    for p in sorted((Path(staging) / "proposed").glob("evidence_R-*.json")):
        try:
            data = json.loads(p.read_text(encoding="utf-8"))
        except (OSError, ValueError):
            continue
        for r in data.get("rows", []) if isinstance(data, dict) else data:
            if isinstance(r, dict) and any(k in r for k in COUNTS):
                out.append((p.name, r))
    return out


def check_rows(rows: list, games: dict) -> tuple[list, list]:
    """(errors, warnings) for [(file, row)]."""
    errors, warnings = [], []
    seen: dict = {}
    caps: dict = {}
    for fn, r in rows:
        who = f"{fn}: {r.get('person')} {r.get('season')}"
        for k in COUNTS:
            v = r.get(k)
            if v is not None and (isinstance(v, bool) or not isinstance(v, int) or v < 0):
                errors.append(f"{who}: `{k}` must be a whole number or null, not {v!r}")
        apps, g = r.get("leagueApps"), games.get((r.get("season"), r.get("club")))
        if isinstance(apps, int) and not isinstance(apps, bool) and g is not None and apps > g:
            warnings.append(f"{who}: leagueApps {apps} is more than the {r.get('club')} League games ({g})")
        note = r.get("notes") or ""
        if UNKNOWN_NOTE.search(note):
            for k in COUNTS:
                if r.get(k) == 0:
                    warnings.append(f"{who}: `{k}` is 0 but the notes say a figure is unknown (null expected)")
        if r.get("leagueGoals") == 0 and r.get("leagueApps") is None:
            warnings.append(f"{who}: leagueGoals 0 with leagueApps null (null replaced by 0?)")
        seen.setdefault((r.get("person"), r.get("season")), []).append((fn, r))
        if isinstance(r.get("caps"), int) and not isinstance(r.get("caps"), bool):
            caps.setdefault(r.get("person"), {}).setdefault(r.get("season"), []).append(r["caps"])
    for (person, season), rs in sorted(seen.items(), key=lambda e: tuple(map(str, e[0]))):
        for k in COUNTS:
            vals = {r.get(k) for _fn, r in rs if k in r}  # a file that does not carry the field (R-715 caps rows) says nothing
            if None in vals and 0 in vals:
                warnings.append(f"{person} {season}: `{k}` is null in one evidence row and 0 in another")
    for person, by_season in sorted(caps.items(), key=lambda e: str(e[0])):
        prev_s, prev_v = None, None
        for season in sorted(by_season):
            lo, hi = min(by_season[season]), max(by_season[season])
            if prev_v is not None and lo < prev_v:
                errors.append(f"{person}: caps fall from {prev_v} ({prev_s}) to {lo} ({season}); counts are cumulative")
            prev_s, prev_v = season, hi
    return errors, warnings


def check(staging: Path, data_dir: Path | None = None) -> tuple[list, list]:
    staging = Path(staging)
    data_dir = Path(data_dir) if data_dir else staging.parent
    return check_rows(load_rows(staging), club_games(data_dir))
