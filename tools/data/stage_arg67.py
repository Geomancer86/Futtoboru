"""ARG67-08 (D85): stage the Argentine part of the 1967 season for the season-1967 start pack.

    python tools/data/stage_arg67.py

Adds to the staged `seasons/1967/season.json` (the continent's shell, one file per year) Argentina's four AFA editions of
1967, built from the staged research CSVs, its calendar and its tier, and the names-only regional editions of 1967:
  * Primera A 1967 = the 22 clubs of the two Metropolitano zones (`league_table_1967_argentina-metropolitano-a/b`);
  * Primera B = zones A + B (`league_table_1967_argentina-b-group-a/b`); Primera C and D = the `participants_1967_*` lists
    (a club the research could not resolve to an id, `*-unresolved`, is left out: no identity, no record);
  * the calendar copies 1966's (the Copa Argentina block rides along) with the Metropolitano's printed opening, 3 March
    1967 (RSSSF arg67), and the Nacional's last day, 17 December 1967;
  * the regional leagues keep their 1966 clubs (names only, ARG67-07) with 1967's champion where the research reads it.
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
CHAMPIONS = {  # the 1967 champions of RP-ARG65REG2 (reads in `leagues_1965_72_RP-ARG65REG2.json`), by regional competition
    "liga-cordobesa-primera": "Racing (3 reads)",
    "liga-del-sur-primera": "Huracan of Ingeniero White (the club notes of the 1966 edition)",
    "liga-saltena-primera": "Juventud Antoniana (the club notes of the 1966 edition)",
}


def _csv_ids(staging: Path, pattern: str) -> list:
    out = []
    for f in sorted(staging.glob(pattern)):
        for r in csv.DictReader(f.open(encoding="utf-8")):
            if r["club_id"] and not r["club_id"].endswith("-unresolved") and r["club_id"] not in out:
                out.append(r["club_id"])
    return out


def edition(eid: str, comp: str, name: str, ids: list, sources: list, notes: str) -> dict:
    return {"id": eid, "competition": comp, "name": name, "participants": ids, "sources": sources, "notes": notes}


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
    doc["editions"] += [
        edition("argentine-primera-division-1967", "argentine-primera-division", "1967 Argentine Primera Division (Asociacion del Futbol Argentino)",
                metro, [RSSSF, "https://es.wikipedia.org/wiki/Campeonato_Metropolitano_1967_(Argentina)"],
                "ARG67-08 (RB3-ARG67R): the 22 clubs of the 1967 Metropolitano, two zones of 11; the Primera's year is the Metropolitano "
                "(3 Mar to 6 Aug, Estudiantes 3-0 Racing) and the Nacional (8 Sep to 17 Dec, Independiente)."),
        edition("argentine-primera-b-1967", "argentine-primera-b", "1967 Argentine Primera B (Asociacion del Futbol Argentino)",
                b, ["https://es.wikipedia.org/wiki/Campeonato_de_Primera_Divisi%C3%B3n_B_1967_(Argentina)"],
                "ARG67-08 (RB3-ARG66B): two zones, A 10 clubs and B 11; Defensores de Belgrano champions over Tigre."),
        edition("argentine-primera-c-1967", "argentine-primera-c", "1967 Argentine Primera C (Asociacion del Futbol Argentino)",
                c, ["https://es.wikipedia.org/wiki/Campeonato_de_Primera_Divisi%C3%B3n_C_1967_(Argentina)"],
                "ARG67-08 (RB3-ARG67CD): the 17 clubs of the participants list; Liniers promoted."),
        edition("argentine-primera-d-1967", "argentine-primera-d", "1967 Argentine Primera D / Primera Aficionados (Asociacion del Futbol Argentino)",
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
        champ = CHAMPIONS.get(comp)
        r["notes"] = ("ARG67-08 (D85): names only, the clubs of the 1966 edition (no source prints a first-division list of 1967)"
                      + (f"; champion 1967: {champ}." if champ else "; the 1967 champion is not read for this league."))
        doc["editions"].append(r)
    cal = next(copy.deepcopy(x) for x in s66["countryCalendars"] if x["country"] == "argentina")
    cal["league"]["opens"] = {"onOrAfter": "03-03", "weekday": "friday", "confidence": "unverified", "source": RSSSF,
                              "notes": "First Metropolitano match printed 1967-03-03 (RSSSF arg67; RP-ARG67). Weekday is the calendar day of that date, not a printed rule."}
    cal["league"]["closes"] = {"onOrBefore": "12-17", "weekday": "sunday", "confidence": "unverified", "source": RSSSF,
                               "notes": "The Nacional's last day, 17 December 1967 (RSSSF arg67). Weekday is the calendar day of that date, not a printed rule."}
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
