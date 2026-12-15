"""BRIT-16-APPLY (FUT-06, D107): the BRIT-16 research CSV as a proposed squads file for fill_sq6566_squads.py.

    python tools/data/brit16_to_proposed.py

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


def main() -> None:
    doc = build()
    OUT.write_text(json.dumps(doc, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")
    print(sum(c["count"] for c in doc["clubs"]), "men in", len(doc["clubs"]), "clubs ->", OUT.name)


if __name__ == "__main__":
    main()
