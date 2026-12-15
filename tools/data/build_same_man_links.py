"""SAME-MAN-R (D108): build docs/data/staging/same_man_links.json and same_man_candidates_SAME-MAN-R.csv.

    python tools/data/build_same_man_links.py [--dry-run]

A link is written only when two or more person ids are the same man on a printed tie or on two independent reads (D108); a
same name with an adjacent year is never enough. Rules (all must hold, else the pair goes to the candidates CSV with what is missing):

  ARG-SPAN   a real record A (not placeholder, not generated) holds a full birth date and a quoted club span from the man's OWN
             article ("club span quoted '...'" in its notes, the article URL named there); the other record B stands at the SAME
             club in a season Y inside that span (every quoted range contains Y) and is a per-club-season record printed with the
             same full name in the AFA Cronicas y Estadisticas line-ups of year Y (RB3-ARG67SQR family); A is not in that club's
             squad of Y, and no other record of that name stands at the club in Y. Reads: (1) the article (name, birth, span),
             (2) the AFA print of the full name at the club in Y.  basis: two-reads.
  BIRTH-EQ   both records carry a full birth date, not placeholder/generated, EQUAL, each from a different document that
             prints it (an article, a squad page; Wikidata never counts as a read, DEDUPE-XSEASON), same folded name, same club or
             a career the second document prints.  basis: two-reads.
"""
from __future__ import annotations

import argparse
import collections
import csv
import json
import re
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import same_man_scan as sc  # noqa: E402

OUT = sc.STG / "same_man_links.json"
CAND = sc.STG / "same_man_candidates_SAME-MAN-R.csv"
MANUAL = HERE / "same_man_manual_reads.json"
FULL = re.compile(r"^\d{4}-\d{2}-\d{2}$")
AFA = re.compile(r"historical-lineups\.com")


def real(p):
    return p.get("confidence") != "placeholder" and not p.get("generated")


def span_years(note):
    m = re.search(r"club span quoted '", note or "")
    if not m:
        return None, ""
    tail = note[m.end():m.end() + 600]
    cut = re.search(r"'(?=[),.; ]|$)", tail)
    txt = tail[:cut.start()] if cut else tail[:300]
    rngs = [(int(a), int(b)) for a, b in re.findall(r"(\d{4})\s*[-–]\s*(\d{4})", txt)]
    rngs += [(int(a), int(a[:2] + b)) for a, b in re.findall(r"(\d{4})\s*[-–]\s*(\d{2})\b(?!\d)", txt)]
    return rngs, txt


def article_of(note):
    m = re.search(r"own article (https?://\S+?)(?::\s|,\s|;\s|\s|$)", note or "")
    return m.group(1).rstrip(":") if m else None


def printed_of(note):
    m = re.search(r'printed "([^"]+)"', note or "")
    return m.group(1) if m else None


def club_tokens(club):
    names = {club.get("name"), club.get("fullName"), *(club.get("aliases") or [])}
    toks = set()
    for n in names:
        f = sc.fold(n)
        if f:
            toks.add(f)
            toks |= {w for w in f.split() if len(w) >= 6}
    return toks


def run(dry=False):
    people, squads = sc.load()
    clubs = {c["id"]: c for c in json.load(open(sc.STG / "clubs.json", encoding="utf8"))}
    manual = json.load(open(MANUAL, encoding="utf8")) if MANUAL.exists() else {}
    by = collections.defaultdict(list)
    for pid in squads:
        p = people.get(pid)
        if p:
            by[sc.fold(p["firstName"] + " " + p["lastName"])].append(pid)
    standing = collections.defaultdict(list)  # (club, season, name) -> ids
    for pid, rows in squads.items():
        p = people.get(pid)
        if not p:
            continue
        k = sc.fold(p["firstName"] + " " + p["lastName"])
        for s, c in rows:
            standing[(c, s, k)].append(pid)
    links = {}
    cands = []

    def cand(a, b, why, missing):
        cands.append([a, b, why, missing])

    for k, ids in sorted(by.items()):
        reals = [i for i in ids if real(people[i])]
        for b in ids:
            pb = people[b]
            if real(pb):
                continue
            for a in reals:
                pa = people[a]
                clubs_a = {c for _, c in squads[a]}
                clubs_b = {c for _, c in squads[b]}
                if not clubs_a & clubs_b:
                    cand(a, b, "A real, B a per-season print at another club", "no document ties the two clubs for this man; nothing printed in staging")
                    continue
                if not FULL.match(str(pa.get("born"))):
                    cand(a, b, "A has no full birth date", "a full birth date read from A's article")
                    continue
                rngs, txt = span_years(pa.get("notes"))
                art = article_of(pa.get("notes"))
                if not rngs or not art:
                    cand(a, b, "A has no quoted club span or article URL", "A's own article read with his club span for the year of B")
                    continue
                club = next(iter(clubs_a & clubs_b))
                if not any(t in sc.fold(txt) for t in club_tokens(clubs.get(club, {}))):
                    cand(a, b, "quoted span does not name the club", "span for the club of B")
                    continue
                ys = [int(s) for s, c in squads[b] if c == club]
                y = ys[0] if ys else None
                bnote = pb.get("notes") or ""
                if y is None or not all(lo <= y <= hi for lo, hi in rngs):
                    cand(a, b, "season %s outside the quoted span %s" % (y, txt[:80]), "an article span that covers %s" % y)
                    continue
                if not any(AFA.search(u) for u in pb.get("sources") or []) or not printed_of(bnote):
                    cand(a, b, "B has no AFA line-up print of the full name", "the AFA line-up print for B's season")
                    continue
                if sc.fold(printed_of(bnote)) != k:
                    cand(a, b, "printed form %r differs from the name" % printed_of(bnote), "the printed full name equal to the article's")
                    continue
                if any(c == club and s == str(y) for s, c in squads[a]):
                    cand(a, b, "A also stands in the squad of the same club and season", "why two records of one man stand in one squad")
                    continue
                if len(standing[(club, str(y), k)]) != 1 or len([x for x in reals if club in {c for _, c in squads[x]}]) != 1:
                    cand(a, b, "another record of this name at the club (namesake risk)", "a tie that tells the namesakes apart")
                    continue
                aprint = next((u for u in pa.get("sources") or [] if AFA.search(u)), None)
                L = links.setdefault(a, {
                    "id": "same-man-" + a, "people": [a], "basis": "two-reads", "confidence": "medium",
                    "evidence": [{"source": art, "cite": "own article: full name, birth %s, club span '%s' (quoted in %s)" % (pa["born"], txt[:120], a),
                                  "prints": "name + full birth date + club span; not the tie to the other ids", "printsTie": False}],
                    "note": "ARG-SPAN: the article's span covers each season of the AFA print below; one man at the club by that name",
                })
                L["people"].append(b)
                L["evidence"].append({"source": pb["sources"][0], "cite": "AFA Cronicas y Estadisticas 1a Division %s line-ups, club %s: printed '%s' (%s)" % (y, club, printed_of(bnote), b),
                                      "prints": "the full name at the club in %s; not the tie to %s" % (y, a), "printsTie": False})
    # BIRTH-EQ among real records
    for k, ids in sorted(by.items()):
        reals = [i for i in ids if real(people[i])]
        for i in range(len(reals)):
            for j in range(i + 1, len(reals)):
                a, b = reals[i], reals[j]
                pa, pb = people[a], people[b]
                if not (FULL.match(str(pa.get("born"))) and FULL.match(str(pb.get("born")))):
                    cand(a, b, "a birth is not a full date", "both full births")
                    continue
                if pa["born"] != pb["born"]:
                    cand(a, b, "births differ (%s v %s)" % (pa["born"], pb["born"]), "a printed tie, or the day read again (BRIT-16 day drift)")
                    continue
                m = manual.get("%s|%s" % (a, b))
                if not m:
                    cand(a, b, "equal full birth %s, but the staged read of at least one is Wikidata" % pa["born"],
                         "a second document printing the birth and the club (fetched read not yet entered)")
                    continue
                links["pair:%s|%s" % (a, b)] = {
                    "id": "same-man-" + a, "people": [a, b], "basis": "two-reads", "confidence": m.get("confidence", "medium"),
                    "evidence": m["evidence"], "note": m.get("note", "BIRTH-EQ")}
    for k, ids in sorted(by.items()):  # same name, no sourced birth on any id: name + adjacent year only (D108 forbids)
        ph = [i for i in ids if not real(people[i])]
        if len(ph) > 1 and not any(real(people[i]) for i in ids):
            cand(ph[0], " ".join(ph[1:]), "same name, no sourced birth on any id (name and adjacent year only)",
                 "a printed tie or a second read that gives his birth or career")
    cand("a-molina-san-martin-mendoza-1967 (ARG67-INT row)", "americo-molina",
         "A.Molina printed with an initial only (RSSSF arg-mendoza67, Torneo Amistad)",
         "a document printing the first name Americo at San Martin (Mendoza); none in staging or on the RSSSF page")
    cand("peter-mccloy-1946", "(later Motherwell/Scotland record)", "BRIT-16c: births 1946-11-16 (Wikidata) v 1946-11-26 (article); no later pack holds a second id",
         "a second id first; then a printed tie, the day conflict read again")
    cand("john-lambie-1941", "(later Falkirk record)", "BRIT-16c: births 1941-03-19 v 1941-03-02 (article 1940 in RP-07B); no later pack holds a second id",
         "a second id first; then a printed tie, the year/day conflict settled")
    out = []
    for key in sorted(links):
        L = links[key]
        L["people"] = sorted(set(L["people"]), key=lambda x: (x != L["people"][0], x))
        out.append(L)
    if not dry:
        OUT.write_text(json.dumps({"version": 1, "rule": "D108", "links": out}, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
        with CAND.open("w", encoding="utf-8", newline="") as f:
            w = csv.writer(f)
            w.writerow(["idA", "idB", "why_held", "missing"])
            w.writerows(sorted(cands))
    print(len(out), "links;", sum(len(l["people"]) for l in out), "ids;", len(cands), "candidates held")
    return out, cands


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("--dry-run", action="store_true")
    run(ap.parse_args().dry_run)
