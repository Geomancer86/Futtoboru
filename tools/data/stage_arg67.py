"""ARG67-08 (D85): stage the Argentine part of the 1967 season for the season-1967 start pack.

    python tools/data/stage_arg67.py

Adds to the staged `seasons/1967/season.json` (the continent's shell, one file per year) Argentina's four AFA editions of
1967, built from the staged research CSVs, its calendar and its tier, and the names-only regional editions of 1967:
  * Primera A 1967 = the 22 clubs of the two Metropolitano zones (`league_table_1967_argentina-metropolitano-a/b`);
  * Primera B = zones A + B (`league_table_1967_argentina-b-group-a/b`); Primera C and D = the `participants_1967_*` lists
    (a club the research could not resolve to an id, `*-unresolved`, is left out: no identity, no record);
  * the calendar copies 1966's (the Copa Argentina block rides along) with the Metropolitano's printed opening, 3 March
    1967 (RSSSF arg67), and the Nacional's last day, 17 December 1967;
  * the regional leagues keep their 1966 clubs (names only, ARG67-07) with 1967's champion where the research reads it;
  * ARG67-21: a regional league whose 1967 first division is printed in full (`regional_members_*.csv`, a final table)
    gets that list as its edition, every club in the world (Liga Mendocina, RSSSF arg-mendoza1967). A printed club with
    only an `-ar-unresolved` research id gets the club record of `RESOLVED` (from `proposed/new_clubs.json`, printed
    name and source); a list with a club left unresolved is not used (a partial list would play as a full league).
Idempotent: a second run rewrites the same bytes.
"""
from __future__ import annotations

import copy
import csv
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import staging as st  # noqa: E402

STAGING = HERE.parents[1] / "docs" / "data" / "staging"
RSSSF = "https://www.rsssf.org/tablesa/arg67.html"
CLUBS = {  # ARG68-04s: a league whose source prints the clubs of 1967 (the other leagues keep the 1966 clubs)
    "liga-catamarquena-primera": [
        "sarmiento-catamarca", "atletico-policial-catamarca", "velez-sarsfield-catamarca", "americo-tesorieri-catamarca",
        "defensores-del-norte-catamarca", "juventud-unida-de-santa-rosa-catamarca", "deportivo-sumalao-catamarca"],
}
CHAMPIONS = {  # the 1967 champions of RP-ARG65REG2 (reads in `leagues_1965_72_RP-ARG65REG2.json`), by regional competition
    "liga-cordobesa-primera": "Racing (3 reads)",
    "liga-del-sur-primera": "Huracan of Ingeniero White (the club notes of the 1966 edition)",
    "liga-saltena-primera": "Juventud Antoniana (the club notes of the 1966 edition)",
    "liga-catamarquena-primera": "Sarmiento",
    "liga-sanluisena-primera": "Sportivo Estudiantes (es Wikipedia league page, 1 read; ARG68-04t)",
    "liga-riojana-primera": "Américo Tesorieri (es Wikipedia league page, 1 read; ARG68-04t)",
    "liga-chaquena-primera": "Sarmiento (es Wikipedia league page, 1 read; ARG68-04u)",
    "liga-paranaense-primera": "Peñarol (es Wikipedia league page, 1 read; ARG68-04u)",
    "liga-santiaguena-primera": "Central Córdoba (es Wikipedia league page, 1 read; ARG68-04u)",
    "liga-jujena-primera": "Gimnasia y Esgrima (es Wikipedia league page, 1 read; ARG68-04r)",
}
# FIX-NAC67-E (ARG67-25, RB3-ARG-TUC): a regional league whose 1967 note carries its sourced route (kept on a rebuild)
NOTES = {
    "liga-catamarquena-primera": "ARG68-04s (D85): the seven clubs whose printed list of first-division seasons holds 1967 (es "
                                 "Wikipedia league page, one read: unverified); champion 1967 (Torneo Anual): Sarmiento.",
    "federacion-tucumana-primera": "ARG67-08 (D85): names only, the clubs of the 1966 edition (no source prints a "
    "first-division list of 1967); ARG67-25 (D85, RB3-ARG-TUC, es + en Wikipedia agree): champion 1967 San Martín de "
    "Tucumán; history after this pack (D17, no table printed): 1968 Sportivo Guzmán, 1969 San Martín, 1970 San Martín, "
    "1971 San Martín, 1972 Atlético Tucumán; 1966 had none.",
}
YEAR = "1967"
MEMBERS = "regional_members_*.csv"  # ARG67-21: printed first-division tables of the regional leagues (RB3-ARG-REG67B ...)
# ARG67-21: research ids left `-ar-unresolved` that name one printed club of a member list -> the club record's id
RESOLVED = {"boca-juniors-mendoza-ar-unresolved": "boca-juniors-mendoza"}
GAMEDATA = HERE.parents[1] / "futtoboru-core" / "src" / "main" / "resources" / "gamedata"


def _first_divisions(staging: Path) -> dict:
    """A regional body's id (and a competition's own id) -> its level-1 LEAGUE competition record."""
    rows = []
    for f in [staging / "competitions.json", *sorted(GAMEDATA.glob("*/competitions.json"))]:
        rows += [r for r in (json.loads(f.read_text(encoding="utf-8")) if f.exists() else []) if isinstance(r, dict)]
    out = {}
    for r in rows:
        if r.get("type") == "LEAGUE" and r.get("level") == 1 and r.get("authority"):
            out.setdefault(r["authority"], r)
            out.setdefault(r["id"], r)
    return out


def member_editions(staging: Path = STAGING, year: str = YEAR, write_clubs: bool = True) -> list:
    """ARG67-21: one full edition per regional league whose `year` first division a staged member CSV prints, the clubs
    in table order. Adds the record of a `RESOLVED` club to staging's clubs.json when it is missing."""
    comps = _first_divisions(staging)
    by_league = {}
    for f in sorted(staging.glob(MEMBERS)):
        for r in csv.DictReader(f.open(encoding="utf-8")):
            if r.get("season") == year and r.get("confidence") != "differs":
                by_league.setdefault(r["league_id"], []).append(r)
    clubs = json.loads((staging / "clubs.json").read_text(encoding="utf-8"))
    have = {c["id"] for c in clubs}
    for f in GAMEDATA.glob("*/clubs.json"):
        have |= {c["id"] for c in json.loads(f.read_text(encoding="utf-8"))}
    new_clubs = {r["id"]: r for r in json.loads((staging / "proposed" / "new_clubs.json").read_text(encoding="utf-8"))}
    out, added = [], []
    for league, rows in sorted(by_league.items()):
        comp = comps.get(league)
        if comp is None:
            continue
        rows.sort(key=lambda r: int(r.get("position") or 0))
        if not _full_table(rows):
            continue  # ARG67-23 (D31): champion/runner-up facts (no played or points), not a club list: names only stays
        ids = [RESOLVED.get(r["club_id"], r["club_id"]) for r in rows]
        if any(i.endswith("-unresolved") for i in ids):
            continue
        for raw, cid in zip((r["club_id"] for r in rows), ids):
            if cid in have:
                continue
            src = new_clubs.get(raw)
            if src is None:
                raise SystemExit(f"no club record for {cid} ({raw})")
            rec = {"id": cid, "name": src["name"], "country": "argentina", "origin": "other", "sources": src["sources"],
                   "notes": (f"ARG67-21 (D85): printed '{rows[ids.index(cid)]['club']}' in the {comp['name']} {year} final table "
                             f"({src['sources'][0]}; research id {raw}, RB3-ARG-REG67B, one read: unverified). Province "
                             f"{src.get('province') or 'not printed'}; town, founding, colours and ground not printed. "
                             f"Research note: {src.get('notes', '')}")}
            clubs.append(rec)
            have.add(cid)
            added.append(cid)
        srcs = list(dict.fromkeys(r["source"] for r in rows))
        champ = rows[0]
        out.append(edition(f"{comp['id']}-{year}", comp["id"], f"{year} {comp['name']}", ids, srcs,
                           f"ARG67-21 (D85): the {len(ids)} clubs of the printed {year} first-division final table, in table "
                           f"order ({', '.join(srcs)}; RB3-ARG-REG67B, one read: unverified); champion {champ['club']} "
                           f"({champ['points']} points from {champ['played']}). Every club is in the world, so the league "
                           "is played in full."))
    if added and write_clubs:
        st.write(staging / "clubs.json", clubs)
    return out


def _full_table(rows: list) -> bool:
    """ARG67-23: rows print a whole final table (every club with its matches and points, positions 1..n), not only the
    champion and runner-up of a champions list."""
    return (len(rows) > 2 and all((r.get("played") or "").strip() and (r.get("points") or "").strip() for r in rows)
            and [int(r.get("position") or 0) for r in rows] == list(range(1, len(rows) + 1)))


def _csv_ids(staging: Path, pattern: str) -> list:
    out = []
    for f in sorted(staging.glob(pattern)):
        for r in csv.DictReader(f.open(encoding="utf-8")):
            if r["club_id"] and not r["club_id"].endswith("-unresolved") and r["club_id"] not in out:
                out.append(r["club_id"])
    return out


def edition(eid: str, comp: str, name: str, ids: list, sources: list, notes: str, extra: dict = None) -> dict:
    out = {"id": eid, "competition": comp, "name": name, "participants": ids, "sources": sources, "notes": notes}
    out.update(extra or {})
    return out


def b_zones(staging: Path) -> dict:
    """FIX-NAC67-H: Primera B 1967's two sourced zones (RSSSF arg2-67 via RB3-ARG66B) as the edition's `sections`, and the
    title play-off between the zone winners (Defensores de Belgrano 2-0 Tigre, 29 July): LeagueSections plays them."""
    a = _csv_ids(staging, "league_table_1967_argentina-b-group-a_*.csv")
    z = _csv_ids(staging, "league_table_1967_argentina-b-group-b_*.csv")
    return {"sections": [
        {"id": "group-a", "name": "Group A", "clubs": a,
         "notes": f"FIX-NAC67-H (RB3-ARG66B): the {len(a)} clubs of zone A, in the printed final order (RSSSF arg2-67)."},
        {"id": "group-b", "name": "Group B", "clubs": z,
         "notes": f"FIX-NAC67-H: the {len(z)} clubs of zone B, in the printed final order."}],
        "sectionOutcome": {"champion": "play-off", "confidence": "medium",
                           "sources": ["https://www.rsssf.org/tablesa/arg2-67.html"],
                           "notes": "FIX-NAC67-H: the zone winners met in one play-off for the title (Defensores de Belgrano 2-0 Tigre, "
                                    "29 July 1967, at Platense, RSSSF arg2-67). The game's play-off is at the first zone winner's ground "
                                    "on its own days (placeholder, D30)."}}


def build(staging: Path = STAGING, write: bool = True) -> dict:
    path = staging / "seasons" / "1967" / "season.json"
    doc = json.loads(path.read_text(encoding="utf-8"))
    doc["editions"] = [e for e in doc["editions"] if not _is_arg(e)]
    doc["countryCalendars"] = [c for c in doc["countryCalendars"] if c.get("country") != "argentina"]
    s66 = json.loads((staging / "seasons" / "1966" / "season.json").read_text(encoding="utf-8"))
    metro = _csv_ids(staging, "league_table_1967_argentina-metropolitano-[ab]_*.csv")
    b = _csv_ids(staging, "league_table_1967_argentina-b-group-[ab]_*.csv")
    c = _csv_ids(staging, "participants_1967_argentina-c_*.csv")
    d = _csv_ids(staging, "participants_1967_argentina-d_*.csv")
    zones = b_zones(staging)
    doc["editions"] += [
        edition("argentine-primera-division-1967", "argentine-primera-division", "1967 Argentine Primera Division (Asociación del Fútbol Argentino)",
                metro, [RSSSF, "https://es.wikipedia.org/wiki/Campeonato_Metropolitano_1967_(Argentina)"],
                "ARG67-08 (RB3-ARG67R): the 22 clubs of the 1967 Metropolitano, two zones of 11; the Primera's year is the Metropolitano "
                "(3 Mar to 6 Aug, Estudiantes 3-0 Racing) and the Nacional (8 Sep to 17 Dec, Independiente)."),
        edition("argentine-primera-b-1967", "argentine-primera-b", "1967 Argentine Primera B (Asociación del Fútbol Argentino)",
                b, ["https://es.wikipedia.org/wiki/Campeonato_de_Primera_Divisi%C3%B3n_B_1967_(Argentina)"],
                "ARG67-08 (RB3-ARG66B): two zones, A 10 clubs and B 11; Defensores de Belgrano champions over Tigre.", zones),
        edition("argentine-primera-c-1967", "argentine-primera-c", "1967 Argentine Primera C (Asociación del Fútbol Argentino)",
                c, ["https://es.wikipedia.org/wiki/Campeonato_de_Primera_Divisi%C3%B3n_C_1967_(Argentina)"],
                "ARG67-08 (RB3-ARG67CD): the 17 clubs of the participants list; Liniers promoted."),
        edition("argentine-primera-d-1967", "argentine-primera-d", "1967 Argentine Primera D / Primera Aficionados (Asociación del Fútbol Argentino)",
                d, ["https://es.wikipedia.org/wiki/Campeonato_de_Divisi%C3%B3n_Superior_de_F%C3%BAtbol_Aficionado_1967"],
                "ARG67-08 (RB3-ARG67CD): the clubs of the participants list; Villa San Carlos is left out (no identity yet: "
                "`villa-san-carlos-ar-unresolved`)."),
    ]
    for e in s66["editions"]:  # the regional leagues: names only, the 1966 clubs, 1967's champion where read
        comp = e["competition"]
        if not e["id"].endswith("-1966") or comp not in {x["competition"] for x in s66["editions"] if x["id"].endswith("-1966")} \
                or not e.get("notes", "").startswith("ARG67-07"):
            continue
        r = copy.deepcopy(e)
        r["id"] = e["id"][:-4] + "1967"
        r["name"] = e["name"].replace("1966", "1967")
        r["participants"] = CLUBS.get(comp, r["participants"])
        champ = CHAMPIONS.get(comp)
        r["notes"] = NOTES.get(comp) or (
            "ARG67-08 (D85): names only, the clubs of the 1966 edition (no source prints a first-division list of 1967)"
            + (f"; champion 1967: {champ}." if champ else "; the 1967 champion is not read for this league."))
        doc["editions"].append(r)
    for r in member_editions(staging, write_clubs=write):  # ARG67-21: a printed full list replaces a names-only edition
        doc["editions"] = [e for e in doc["editions"] if e.get("competition") != r["competition"]] + [r]
    cal =next(copy.deepcopy(x) for x in s66["countryCalendars"] if x["country"] == "argentina")
    cal["league"]["opens"] = {"onOrAfter": "03-03", "weekday": "sunday", "confidence": "unverified", "source": RSSSF,
                              "notes": "First Metropolitano match printed 1967-03-03 (RSSSF arg67; RP-ARG67). NAC67-08: the game's first League day is the Metropolitano's first round, the first Sunday on or after the printed day (SplitYear: 5 March 1967), so the New Game card, the welcome letter and the fixtures name one day."}
    cal["league"]["closes"] = {"onOrBefore": "12-17", "weekday": "sunday", "confidence": "unverified", "source": RSSSF,
                               "notes": "The Nacional's last day, 17 December 1967 (RSSSF arg67). Weekday is the calendar day of that date, not a printed rule."}
    cal["league"]["matchDay"] = "sunday"  # ARG67R-03: the rounds after the sourced Friday opening (placeholder, D30)
    cal["league"]["sources"] = [RSSSF]
    cal["league"]["notes"] = ("Metropolitano 3 Mar to 6 Aug 1967, Nacional 8 Sep to 17 Dec 1967 (RP-ARG67); matches mostly on Sundays. "
                              "The split year's own days are in the competitions' format blocks.")
    cal["notes"] = "Calendar-year season: label 1967, every month in the start year (inverted). ARG67-08: the 1967 start pack's calendar; the cups block rides along from 1966."
    doc["countryCalendars"].append(cal)
    if "argentina" not in doc["countries"]:
        doc["countries"].append("argentina")
    doc["countryTiers"] = {**(doc.get("countryTiers") or {}), "argentina": "T1"}
    if write:
        st.write(path, doc)
    return doc


def _is_arg(e: dict) -> bool:
    return str(e.get("id", "")).startswith(("argentine-", "liga-cordobesa", "federacion-tucumana", "liga-del-sur", "liga-saltena",
                                            "liga-sanjuanina", "liga-mendocina", "liga-santiagueña", "liga-"))


def main() -> int:
    doc = build()
    print(", ".join(f"{e['id']} {len(e['participants'])}" for e in doc["editions"] if _is_arg(e)))
    return 0


if __name__ == "__main__":
    sys.exit(main())
