"""Print the staging status table (markdown) for docs/data/staging/README.md.

Per season: clubs/grounds/people counted from that season's squads file (distinct), squads with >= 11 men.
Scotland/Ireland row: staged clubs/people/places by country; grounds by the fixed id list below (grounds carry no country).
Usage: python tools/data/staging_status.py
"""
import json
from pathlib import Path

S = Path(__file__).resolve().parents[2] / "docs" / "data" / "staging"
SI_GROUNDS = {"bank-park", "barrowfield-park", "boghead-park", "celtic-park-1888", "gourlay-park", "grosvenor-park",
              "ibrox-park-1887", "millburn-park", "milltown-ground", "solitude", "strandmillis-park", "tontine-park",
              "tynecastle-park", "ulster-cricket-ground", "underwood-park", "west-march", "whitefield-park"}
SI = {"scotland", "ireland"}


def read(p):
    return json.loads((S / p).read_text(encoding="utf-8"))


people = {p["id"]: p for p in read("people.json")}


def conf(ids):
    ps = [people[i] for i in ids if i in people]
    return sum(p["confidence"] == "unverified" for p in ps), sum(p["confidence"] == "placeholder" for p in ps)


rows = []
for s in ("1889-90", "1890-91", "1891-92"):
    sq = read(f"seasons/{s}/squads.json")
    men = {m for x in sq for m in x["players"]}
    u, ph = conf(men)
    rows.append((s, len(sq), len({x["ground"] for x in sq}), f"{len(men)} ({u}/{ph})", sum(len(x["players"]) >= 11 for x in sq), "-"))
si_people = [p["id"] for p in people.values() if p.get("country") in SI]
u, ph = conf(si_people)
si_clubs = [c for c in read("clubs.json") if c.get("country") in SI]
si_places = [p for p in read("places.json") if p.get("country") in SI or p.get("area") in ("scotland-lowlands", "ulster")]
rows.append(("Scotland/Ireland", len(si_clubs), len(SI_GROUNDS), f"{len(si_people)} ({u}/{ph})", sum(len(x["players"]) >= 11 for t in ("1890-91", "1891-92") for x in read(f"seasons/{t}/squads.json") if x["club"] in {c["id"] for c in si_clubs}), len(si_places)))
print("| Scope | Clubs | Grounds | People: all (staged unverified/placeholder) | Squads >= 11 men | Places |")
print("|---|---|---|---|---|---|")
for r in rows:
    print("| " + " | ".join(str(c) for c in r) + " |")
