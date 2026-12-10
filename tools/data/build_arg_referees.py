"""ARG67-REF (D85): the real referees of the Argentine Primera, 1965-1988-89, as the officials pool of Argentina.

Reads the per-match facts of the research fold (docs/data/staging/match_facts_*.csv, column refereeId) and the referee
records of docs/data/staging/people.json (one record per printed name per season: the identity rule, no matching across
seasons or to players), and writes the `referees` of futtoboru-core/src/main/resources/officials/argentina.json: one
entry per record, id = the people record id, the years he stood = the first and last year he is printed in
(`from`/`until`, read by OfficialsPool.onYear). Only WHO stood and WHEN is used; no fixture, result or pairing is read
by the game (D17). strictness/eye are placeholders (D30): a stable 40-60 spread from the id, for review.

Run: python tools/data/build_arg_referees.py   (rewrites the file in place; idempotent)
"""
import csv
import glob
import hashlib
import json
import os
import sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
POOL = os.path.join(ROOT, "futtoboru-core", "src", "main", "resources", "officials", "argentina.json")
PEOPLE = os.path.join(ROOT, "docs", "data", "staging", "people.json")
FACTS = os.path.join(ROOT, "docs", "data", "staging", "match_facts_*.csv")
INVENTED_PREFIX = "ref-ar-1960-"  # the invented 1940s-60s men: kept for the years the facts do not cover
SOURCE = ("docs/data/staging/match_facts_*.csv (refereeId, RB3-ARG-MATCHDAY/2/3) + staging people.json referee records; "
          "ids are those records")


def trait(rid, salt):
    return 40 + int(hashlib.sha1((salt + rid).encode()).hexdigest()[:4], 16) % 21


def build():
    people = json.load(open(PEOPLE, encoding="utf8"))
    people = people if isinstance(people, list) else people["people"]
    byid = {p["id"]: p for p in people}
    years = {}
    for f in sorted(glob.glob(FACTS)):
        with open(f, encoding="utf8", newline="") as fh:
            for r in csv.DictReader(fh):
                rid = r["refereeId"].strip()
                if rid:
                    years.setdefault(rid, set()).add(int((r["date"] or r["season"])[:4]))
    refs = []
    for rid in sorted(years):
        p = byid[rid]  # KeyError = a fold bug: the id must be a people record
        name = (p["firstName"] + " " + p["lastName"]).strip()
        refs.append({"id": rid, "name": name, "from": min(years[rid]), "until": max(years[rid]),
                     "strictness": trait(rid, "s"), "eye": trait(rid, "e")})
    return refs


def main():
    doc = json.load(open(POOL, encoding="utf8"))
    refs = build()
    real_ids = {r["id"] for r in refs}
    kept = []
    for o in doc["referees"]:
        if o["id"] in real_ids:
            continue  # a rerun: the real men are rebuilt below
        if o["id"].startswith(INVENTED_PREFIX):
            o["until"] = 1964  # the real men stand from 1965 (the facts)
        kept.append(o)
    doc["referees"] = kept + refs
    if "ARG67-REF" not in doc["_comment"]:
        doc["_comment"] += (" ARG67-REF (D85): from 1965 the referees are real: one entry per printed name and season"
                        " (tools/data/build_arg_referees.py), from/until = the years he is printed in; strictness and eye"
                            " are placeholders (D30).")
    if "referees 1965" not in doc["source"]:
        doc["source"] += "; referees 1965-1988-89: " + SOURCE
    with open(POOL, "w", encoding="utf8", newline="\n") as fh:
        fh.write(compact(doc))
    print("referees:", len(refs), "invented kept:", len(kept))


def compact(doc):
    head = {k: v for k, v in doc.items() if k not in ("referees", "umpires")}
    lines = ["{"]
    for k, v in head.items():
        lines.append("  %s: %s," % (json.dumps(k), json.dumps(v, ensure_ascii=False)))
    for i, key in enumerate(("referees", "umpires")):
        lines.append('  "%s": [' % key)
        rows = ["    " + json.dumps(o, ensure_ascii=False) for o in doc[key]]
        lines.append(",\n".join(rows))
        lines.append("  ]" + ("," if i == 0 else ""))
    lines.append("}")
    return "\n".join(lines) + "\n"


if __name__ == "__main__":
    sys.exit(main())
