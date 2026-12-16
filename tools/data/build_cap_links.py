"""NATARG-10 (D108): same-man links between the men of the sourced Argentina line-ups and the men of the squads.

    python tools/data/build_cap_links.py [--check]

Every printed international (`internationals/capped.json`) has history records of his own (`nat-...`, one per research
batch), so the selectors never knew the club man was him. A link is two reads of different sources (D108): the national
line-ups print his name with his club, and the club man's own sources print that name at that club in the season. Rules:
- the cap row's span (from/until) reaches the pack's season, with a year's slack for a man capped the year after;
- same surname and one full name inside the other ("Antonio Rattín", "Antonio Ubaldo Rattín"), at the printed club;
- exactly one man of that squad fits; anything else is left out and listed;
- a man who changed club in between counts only when he is the one man of that full name in the world and his own
  record names the printed club.
The 1965 and the 1967 record of one man meet in the same link, unless both carry a sourced birth of another year
(sources differ on the day: Bernao, Ermindo Onega).
Writes docs/data/staging/same_man_links_NATARG10.json; promote_same_man.py ships it.
"""
from __future__ import annotations

import collections
import json
import re
import sys
import unicodedata
from pathlib import Path

HERE = Path(__file__).resolve().parent
REPO = HERE.parent.parent
ROOT = REPO / "futtoboru-core" / "src" / "main" / "resources" / "gamedata"
STAGING = REPO / "docs" / "data" / "staging"
OUT = STAGING / "same_man_links_NATARG10.json"
COUNTRY = "argentina"
SEASONS = ("1965", "1967")
# clubs as the national line-ups print them, where the club's own names do not say it
PRINTED = {"river plate": "river-plate-buenos-aires", "racing club": "racing-club-avellaneda",
           "estudiantes lp": "estudiantes-la-plata", "gimnasia y esgrima lp": "gimnasia-y-esgrima-la-plata",
           "san lorenzo": "san-lorenzo-de-almagro"}


def load(path: Path):
    return json.loads(path.read_text(encoding="utf-8"))


def words(s: str | None) -> list[str]:
    s = unicodedata.normalize("NFD", (s or "").lower()).encode("ascii", "ignore").decode().replace("-", " ")
    return re.sub(r"[^a-z ]", "", s).split()


def same_name(a: dict, b: dict) -> bool:
    """One surname shared, one first name shared, and one full name inside the other."""
    fa, la, fb, lb = (set(words(x)) for x in (a.get("firstName"), a.get("lastName"), b.get("firstName"), b.get("lastName")))
    return bool(fa & fb and la & lb) and ((fa | la) <= (fb | lb) or (fb | lb) <= (fa | la))


def club_ids(printed: str, squads: dict, clubs: dict) -> list[str]:
    key = " ".join(words(printed))
    if key in PRINTED:
        return [PRINTED[key]]
    named = [c for c in squads if c in clubs and key in {" ".join(words(clubs[c].get(k))) for k in ("name", "shortName")}]
    return named or [c for c in squads if key.replace(" ", "-") in c]


def cap_source(rec: dict) -> str:
    return next((s for s in rec.get("sources") or [] if "albicelestes" in s), (rec.get("sources") or [""])[0])


def build() -> tuple[dict, list[str]]:
    core = {p["id"]: p for p in load(ROOT / "core/people.json")}
    clubs = {}
    for p in sorted(ROOT.glob("*/clubs.json")):
        for c in load(p):
            clubs.setdefault(c["id"], c)
    people, alias, squads = dict(core), {}, {}
    for n in SEASONS:
        people.update({p["id"]: p for p in load(ROOT / f"season-{n}/people.json")})
        alias.update(load(ROOT / f"season-{n}/aliases.json")["person"])
        squads[n] = {s["club"]: s["players"] for s in load(ROOT / f"season-{n}/seasons/{n}/squads.json")}
    earlier = {}
    for f in [STAGING / "same_man_links.json", *sorted(STAGING.glob("same_man_links_*.json"))]:
        if f != OUT:
            for l in load(f)["links"]:
                earlier.update({p: l["people"][0] for p in l["people"]})

    def man(pid: str) -> str:
        pid = alias.get(pid, pid)
        return earlier.get(pid, pid)

    found = collections.defaultdict(dict)  # cap record -> club man -> (season, club, the id the squad lists)
    left = []
    for row in load(ROOT / "core/internationals/capped.json"):
        if row["country"] != COUNTRY:
            continue
        cap = core[row["person"]]
        for n in SEASONS:
            if not (int(row["from"][:4]) <= int(n) + 1 and int(row["until"][:4]) >= int(n)):
                continue
            hits = {(man(p), c, p) for c in club_ids(row["club"], squads[n], clubs)
                    for p in squads[n].get(c, []) if p in people and same_name(cap, people[p])}
            if not hits:
                world = {(man(p), c, p) for c, ps in squads[n].items() for p in ps
                         if p in people and people[p].get("country") == COUNTRY and same_name(cap, people[p])}
                want = " ".join(words(row["club"]))
                hits = {h for h in world if want in " ".join(words(people[h[2]].get("notes")))} if len(world) == 1 else set()
            if len({h[0] for h in hits}) != 1:
                left.append(f"{row['person']} ({row['club']}) {n}: {len(hits)} men fit")
                continue
            m, c, p = sorted(hits)[0]
            found[row["person"]][m] = (n, c, p)

    # groups: cap records and club men tied together
    group = {}
    for cap_id, men in found.items():
        ids = {cap_id, *men}
        for i in list(ids):
            ids |= group.get(i, set())
        for i in ids:
            group[i] = ids
    links = []
    for ids in {frozenset(g) for g in group.values()}:
        men = {}
        for cap_id in sorted(i for i in ids if i in found):
            for m, at in found[cap_id].items():
                men.setdefault(m, at)
        order = sorted(men, key=lambda m: (people[m].get("confidence") == "placeholder", men[m][0], m))
        sourced = {str(people[m].get("born"))[:4] for m in order if people[m].get("confidence") != "placeholder"}
        if len(order) > 2 or len(sourced) > 1:
            left.append(f"{order}: birth years differ, left as they are")
            continue
        caps = sorted(i for i in ids if i in found)
        kept = order[0]
        evidence = []
        for cap_id in caps:
            evidence.append({"source": cap_source(core[cap_id]),
                             "cite": f"Argentina line-ups: {core[cap_id]['firstName']} {core[cap_id]['lastName']} ({cap_id})",
                             "prints": "his name and his club beside the cap; not the tie to the squad record",
                             "printsTie": False})
        for m in order:
            n, c, p = men[m]
            src = [s for s in people[p].get("sources") or [] if "albicelestes" not in s]
            if not src:
                continue
            src = next((s for s in src if "historical-lineups" in s), src[0])
            evidence.append({"source": src,
                             "cite": f"{people[p]['firstName']} {people[p]['lastName']}, squad of {c} {n} ({p})",
                             "prints": "the same name at the club that season; not the tie to the cap record",
                             "printsTie": False})
        if len({e["source"] for e in evidence}) < 2:
            left.append(f"{kept}: one source only")
            continue
        links.append({"id": "same-man-cap-" + kept, "people": order + caps, "basis": "two-reads", "confidence": "medium",
                      "evidence": evidence,
                      "note": "NATARG-10: the one man of that name at the club the national line-ups print beside his cap"})
    links.sort(key=lambda l: l["id"])
    return {"version": 1, "rule": "D108", "links": links}, left


def main(argv=None) -> int:
    doc, left = build()
    out = json.dumps(doc, ensure_ascii=False, indent=2) + "\n"
    if "--check" in (argv if argv is not None else sys.argv[1:]):
        same = OUT.is_file() and OUT.read_text(encoding="utf-8") == out
        print("cap links up to date" if same else "run build_cap_links.py")
        return 0 if same else 1
    OUT.write_text(out, encoding="utf-8", newline="\n")
    print(f"{len(doc['links'])} men, {sum(sum(p.startswith('nat-') for p in l['people']) for l in doc['links'])} cap records linked")
    for l in left:
        print("left out:", l)
    return 0


if __name__ == "__main__":
    sys.exit(main())
