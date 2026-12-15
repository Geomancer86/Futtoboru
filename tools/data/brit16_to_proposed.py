"""BRIT-16-APPLY (FUT-06, D107): the BRIT-16 research CSV as a proposed squads file for fill_sq6566_squads.py.

    python tools/data/brit16_to_proposed.py [--sqgap]   (--sqgap: the RB3-SQGAP2/3/4 files, SQGAP-APPLY)

Reads `docs/data/staging/brit16_squads_BRIT-16.csv`, writes `docs/data/staging/proposed/squads_1965-66_BRIT-16.json` in the
shape the RP-ENG65D files use. Only `missing_start` rows with a full birth date go in (not `reject`, not `in_pack`, no born-blank
man: "not addable"). A row whose person is already staged carries `person_id`; the others are new men (one record each, the
confidence word of the CSV in the note). A spell that ends 1966 stays in, its source text says "may be mid-season". Deterministic.
FIX-DATA-REDS (D31): a new man whose namesake (the squad-namesake rule, Willie / William Whigham) already stands in his club's
staged 1965-66 squad carries `namesake_of` (those ids); fill_sq6566_squads folds him into that record, never a second one.
"""
from __future__ import annotations

import csv
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
STAGING = ROOT / "docs" / "data" / "staging"
CSV_PATH = STAGING / "brit16_squads_BRIT-16.csv"
OUT = STAGING / "proposed" / "squads_1965-66_BRIT-16.json"
_FULL = re.compile(r"^\d{4}-\d{2}-\d{2}$")
# the CSV's position words -> words fill_sq6566_squads.slot_band reads
_POS = {"GK": "GK", "DF": "DF", "MF": "MF", "FW": "FW", "MF/W": "MF", "WG": "winger", "CB": "centre-back", "FW striker": "striker",
        "CF striker": "striker", "DF full back": "full back", "DF (not labelled in table)": "DF"}
_WIKI = re.compile(r"https?://\S+")


def _squads():
    """club -> its staged 1965-66 squad row, and the staged people (the namesake check reads both)."""
    sq = STAGING / "seasons" / "1965-66" / "squads.json"
    pp = STAGING / "people.json"
    if not sq.exists() or not pp.exists():
        return {}, {}
    rows = {r["club"]: r for r in json.loads(sq.read_text(encoding="utf-8"))}
    return rows, {p["id"]: p for p in json.loads(pp.read_text(encoding="utf-8"))}


def build() -> dict:
    sys.path.insert(0, str(Path(__file__).resolve().parent))
    import fill_sq6566_squads as fs  # noqa: E402  the same namesake rule the fill applies
    rows, people = _squads()
    clubs: dict = {}
    with open(CSV_PATH, encoding="utf-8", newline="") as f:
        for r in csv.DictReader(f):
            if r["kind"] != "missing_start" or not _FULL.match(r["born"] or ""):
                continue
            pid = r["person_id_or_new"]
            wiki = re.findall(r"en\.wikipedia\s+(\S+)", r["source"])
            urls = [f"https://en.wikipedia.org/wiki/{w.rstrip(';,')}" for w in wiki if "_season" not in w]
            p = {"printed": r["name"], "born": r["born"], "position": _POS.get(r["position"]) if urls else None,
                 "evidence": f"BRIT-16: {r['source']} (confidence {r['confidence']}; league apps {r['league_apps'] or 'n/a'}"
                             f"/{r['league_goals'] or 'n/a'})",
                 "sources": urls or ["docs/data/staging/RESEARCH_BRIT_16.md"]}
            if not pid.startswith("new"):
                p["person_id"] = pid
            if r["move"]:
                p["note"] = r["move"]
            if pid.startswith("new") and r["club"] in rows:
                first, _, last = r["name"].rpartition(" ")
                nk = [m for m in fs.brit_namesakes(first, last, r["born"], rows[r["club"]], people)
                      if not str(people[m].get("notes") or "").startswith("SQ6566-DATA (BRIT-16)")]  # not the man this row added
                if nk:
                    p["namesake_of"] = nk
            clubs.setdefault(r["club"], []).append(p)
    return {"batch": "BRIT-16", "season": "1965-66",
            "clubs": [{"club": c, "count": len(v), "players": v} for c, v in clubs.items()]}


# SQGAP-APPLY: the RB3-SQGAP2/3/4 research files (BRIT-16 columns + namesake_of, + supersedes_lane in SQGAP4) as one proposed
# file. A SQGAP4 row with supersedes_lane=RB3-SQGAP3 replaces the SQGAP3 row of the same club and name (a namesake_of of the
# older row stays when the newer row leaves it blank: the same-man fact does not lapse). Only `missing_start` rows go in; a row
# with no birth goes in too (the fill gives the staging placeholder birth). Within a club: most league apps first, then a full
# birth, then `sourced`, then file order, so a full squad keeps the most-used men (the fill holds the rest: overflow).
SQGAP_CSVS = ("squads6566_RB3-SQGAP2.csv", "squads6566_RB3-SQGAP3.csv", "squads6566_RB3-SQGAP4.csv",
              "squads6566_RB3-SQGAP5.csv", "squads6566_RB3-SQGAP6.csv")  # SQGAP-APPLY-B: Scotland (5), 25 English clubs (6)
SQGAP_OUT = STAGING / "proposed" / "squads_1965-66_RB3-SQGAP.json"
SQGAP_MD = "docs/data/staging/squads6566_RB3-SQGAP4.md"


def _lane_md(lane: str) -> str:
    """The research note a row without a link cites: SQGAP2-4 rows keep the SQGAP4 note (as applied), SQGAP5/6 their own."""
    return SQGAP_MD if lane in ("RB3-SQGAP2", "RB3-SQGAP3", "RB3-SQGAP4") else f"docs/data/staging/squads6566_{lane}.md"
# the research's position words -> words fill_sq6566_squads.slot_band reads (shirt number 5 = centre-half, a back in 1965)
_SQPOS = {"GK": "GK", "DF centre-half": "ch", "DF full back": "full back", "MF wing-half": "wh", "FW winger": "winger",
          "FW inside forward": "if", "FW centre-forward": "cf", "DF": "DF", "MF": "MF", "FW": "FW"}
# one man at two clubs in 1965-66 under a new id: he starts at the club of his earlier spell (Neil Brown's spans, the Port Vale
# transfer list); the row of the other club leaves the file, its move text joins his note. A dated move is a transfer anchor.
# SQGAP-APPLY-B (PM): John Nicholson left Port Vale for Doncaster in Sept 1965 (5000 pounds). Port Vale's squad is full of
# more-used real men, so a dated anchor from Port Vale has no seat to start from: he stands at Doncaster from the start, the
# move in his note. Bobby Ross (Shrewsbury -> Brentford, no date): Brentford's season page prints his 17 league starts, the
# better source, so Brentford keeps him and Shrewsbury goes in his note.
SQGAP_START = {"Alan Fox": ("hartlepools-united", "bradford-city"), "John Nicholson": ("doncaster-rovers", "burslem-port-vale"),
               "Bobby Ross": ("brentford", "shrewsbury-town"),
               # Wrexham's keeper in 23 league games; the SQGAP3 Stockport row cites match 1433, which is in his Wrexham list too
               "Graham Beighton": ("wrexham", "stockport-county")}
_URL = re.compile(r"https?://[^\s;,)]+")
_SQ_PAGES = {"Wikipedia season page 1965-66 Port Vale": "https://en.wikipedia.org/wiki/1965%E2%80%9366_Port_Vale_F.C._season",
             "Wikipedia season page 1965-66 Rochdale": "https://en.wikipedia.org/wiki/1965%E2%80%9366_Rochdale_A.F.C._season",
             "Wrexham AFC Archive": "https://www.wrexhamafcarchive.co.uk/"}


def _sqgap_rows() -> list:
    rows, index = [], {}
    for fi, name in enumerate(SQGAP_CSVS):
        lane = "RB3-" + name.split("RB3-")[1].removesuffix(".csv")
        with open(STAGING / name, encoding="utf-8", newline="") as f:
            for i, r in enumerate(csv.DictReader(f)):
                r = dict(r, lane=lane, _order=(fi, i))
                key = (r["club"], r["name"])
                if r.get("supersedes_lane") and key in index:
                    old = rows[index[key]]
                    if not r.get("namesake_of") and old.get("namesake_of"):
                        r["namesake_of"] = old["namesake_of"]
                    r["_order"] = old["_order"]
                    rows[index[key]] = r
                    continue
                if key in index:  # SQGAP-APPLY-B: SQGAP6 re-reads 13 Colchester men of SQGAP4: the applied row stays, one per man
                    continue
                index[key] = len(rows)
                rows.append(r)
    return rows


def build_sqgap() -> dict:
    clubs: dict = {}
    rows = _sqgap_rows()
    _, people = _squads()
    moves = {}  # printed name -> the dropped club's move text
    for r in rows:
        st = SQGAP_START.get(r["name"])
        if st and r["club"] == st[1]:
            moves[r["name"]] = f"also at {st[1]} in 1965-66 ({r['move'] or 'second club in the archive line-ups'})"
    for r in rows:
        st = SQGAP_START.get(r["name"])
        if r["kind"] != "missing_start" or (st and r["club"] == st[1]):
            continue
        born = r["born"] if _FULL.match(r["born"] or "") else None
        urls = list(dict.fromkeys(u.rstrip(".") for u in _URL.findall(r["source"])))
        if not urls:  # the source text names the page without its link
            urls = [u for k, u in _SQ_PAGES.items() if k in r["source"]][:1]
        conf = ("verified" if r["confidence"] == "sourced" else "unverified") if born else None
        p = {"printed": r["name"], "born": born, "position": _SQPOS.get(r["position"]) if urls else None,
             "evidence": f"{r['lane']}: {r['source']} (research confidence {r['confidence']}; league apps {r['league_apps'] or 'n/a'}"
                         f"/{r['league_goals'] or 'n/a'}; {r['code_lane_action']})",
             "sources": urls or [_lane_md(r["lane"])], "apps": int(r["league_apps"] or 0)}
        if conf:
            p["confidence"] = conf
        pid = r["person_id_or_new"]
        ns = [x for x in (r.get("namesake_of") or "").split("|") if x.strip()]
        if ns:
            p["person_id"], p["namesake_of"] = ns[0].strip(), [x.strip() for x in ns]
        elif not pid.startswith("new"):
            ex = people.get(pid)
            if ex and ex.get("generated") is not True and (not born or ex.get("born") == born):
                p["person_id"] = pid  # a generated filler or a different birth under that id is another man: a new record
        note = " | ".join(x for x in (r["move"], moves.get(r["name"]) if st else "") if x)
        if note:
            p["note"] = note
        p["_k"] = (-p["apps"], 0 if born else 1, 0 if r["confidence"] == "sourced" else 1, r["_order"])
        clubs.setdefault(r["club"], []).append(p)
    out = []
    for c, v in clubs.items():
        v.sort(key=lambda p: p.pop("_k"))
        out.append({"club": c, "count": len(v), "players": v})
    return {"batch": "RB3-SQGAP", "season": "1965-66", "ordered": "apps", "clubs": out}


def main(argv=None) -> None:
    if "--sqgap" in (argv if argv is not None else sys.argv[1:]):
        doc, out = build_sqgap(), SQGAP_OUT
    else:
        doc, out = build(), OUT
    out.write_text(json.dumps(doc, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")
    print(sum(c["count"] for c in doc["clubs"]), "men in", len(doc["clubs"]), "clubs ->", out.name)


if __name__ == "__main__":
    main()
