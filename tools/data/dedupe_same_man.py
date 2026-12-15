"""DEDUPE65 (WS PM rule): link a squad man of season-1965-66 / season-1965 to a staged record of the SAME man, never by name alone.

    python tools/data/dedupe_same_man.py [--dry-run]

Rule (all five, else a near-miss that is listed, never linked):
  (a) the kept (older) record has no club, or only the SAME club as the squad man (named in its notes/sources, the Wikidata
      club-list remark, not a placement), and stands in no squad (any staged season) and in no staff or officials file and has
      no `club` field; a record with any other club is never linked;
  (b) the same name, accent-folded (first and last name; a first name that is the start of the other, Dave/David, Hugh/Hughie,
      counts as a printed form and is noted);
  (c) the SAME full birth date (YYYY-MM-DD) on both;
  (d) the link rests on the squad man's OWN sourced birth (his article, or the RP-H07/RP-H08 proposal row's bornSource) agreeing
      with the old record's full date; the old record's Wikidata birth is legacy provenance only, never the evidence. Neither
      record is placeholder/generated;
  (e) exactly ONE candidate: one other record matches the squad man, and no second squad man matches that record.
The OLDER staged record (the other one) is kept; the squad man's id becomes the alias: squads, positions, ratings and moves are
re-keyed, sources and notes merged, the merge recorded as an applied row of proposed/dedupe.json (the pack build writes the alias
and keeps the dropped id's number, DATA_MODEL "Renaming"). Idempotent: a second run changes nothing.

SECOND RULE, DEDUPE-XSEASON (a record that DOES have a club; rule 1 above is kept as is). Link a 1965 squad man to an existing record
when all four hold, else a near-miss that is listed, never linked:
  (1) the existing record stands at the SAME club id in a staged squad of a season no more than 10 years from the squad man's
      season (and has the same name, accent-folded, and the same full birth date);
  (2) both full birth dates are sourced and EQUAL, and the squad man's birth comes from his OWN article/evidence (article_url);
      the old record's Wikidata birth is legacy provenance only, never the evidence;
  (3) exactly ONE candidate record, and no second squad man matches that record;
  (4) a candidate that ALSO stands in a squad of a DIFFERENT club in a season overlapping the squad man's season is a near-miss.
A pair that gamedata/core/people/same_man_links.json already joins (either direction; D108, the kept man stays and
GameData.applySameMan aliases the other) is skipped: no drop is proposed, cross-season identity there is promote_same_man's. With a links file in force (the core pack has one), rule 2 never drops: its other pairs are only
LISTED, as candidates for a links-file row (build_same_man_links.py / promote_same_man.py); packs without a links file keep the drop.
The older record (the candidate) is kept, the squad man's id is aliased (the pack build writes it, the number kept). Rule 2 is APPLIED
for season-1965 (Argentina, ARG-DEDUPE65) and for season-1965-66 (a 1965-66 man at an Argentine club too: ARG-DEDUPE65 rebuilds both packs); other seasons' pairs are only LISTED (`listed` in the report, "would link" on the command line).
"""
from __future__ import annotations

import argparse
import json
import re
import sys
import unicodedata
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import staging as st  # noqa: E402

STAGING = HERE.parent.parent / "docs" / "data" / "staging"
CORE_LINKS = HERE.parent.parent / "futtoboru-core" / "src" / "main" / "resources" / "gamedata" / "core" / "people" / "same_man_links.json"
CORE_CLUBS = HERE.parent.parent / "futtoboru-core" / "src" / "main" / "resources" / "gamedata" / "core" / "clubs.json"
SEASONS = ("1965-66", "1965")
TAG = "DEDUPE65"
TAG2 = "DEDUPE-XSEASON"
RULE2_APPLY = ("1965-66", "1965")  # ARG-DEDUPE65: season-1965 (Argentina) pairs are applied too
MAX_YEARS = 10
_FULL = re.compile(r"^\d{4}-\d{2}-\d{2}$")
_STAFF_FILES = ("officials", "staff", "chairmen", "manager")
_NICK = [{"dave", "david"}, {"jim", "james"}, {"bob", "robert"}, {"mick", "michael"}]
_CLUB_NOTE = [re.compile(p, re.I) for p in (r"club list(?: matching)?:\s*([^.;]+)", r"matching:\s*([^.;]+)",
                                             r"club list includes\s+([^.;]+?)(?:,\s+a club|[.;]|$)")]


def fold(s) -> str:
    t = unicodedata.normalize("NFKD", str(s or "")).encode("ascii", "ignore").decode().lower().replace("-", " ")
    return re.sub(r"\s+", " ", re.sub(r"[^a-z ]", "", t)).strip()


def _read(p: Path):
    return json.loads(p.read_text(encoding="utf-8"))


def club_names(club: dict) -> set:
    names = {club.get("name"), club.get("fullName"), *(club.get("aliases") or [])}
    names |= {h.get("name") for h in club.get("nameHistory") or []}
    return {fold(n) for n in names if n}


def named_clubs(notes: str) -> list:
    """The clubs a record's notes name (the Wikidata club-list remark): folded names, in order."""
    out = []
    for rx in _CLUB_NOTE:
        for m in rx.finditer(notes or ""):
            for part in re.split(r",| and ", m.group(1)):
                f = fold(re.sub(r"\(.*", "", part))
                if f and f not in out:
                    out.append(f)
    return out


def sourced(p: dict) -> bool:
    return bool(p.get("sources")) and p.get("confidence") not in ("placeholder", "generated") and p.get("generated") is not True \
        and bool(_FULL.match(str(p.get("born"))))


def name_match(a: dict, b: dict):
    """'same' (folded first and last name equal), 'variant' (same last name, one first name starts the other), or None."""
    if fold(a["lastName"]) != fold(b["lastName"]):
        return None
    fa, fb = fold(a["firstName"]), fold(b["firstName"])
    if fa == fb:
        return "same"
    if min(len(fa), len(fb)) >= 3 and (fa.startswith(fb) or fb.startswith(fa)) or {fa, fb} in _NICK:
        return "variant"
    return None


def membership(staging: Path) -> dict:
    """person id -> {(season, club)} over every staged squad (moves included) and the staff/officials files (club '(staff)')."""
    mem: dict = {}
    for f in sorted(staging.glob("seasons/*/squads.json")):
        for r in _read(f):
            for m in r.get("players", []):
                mem.setdefault(m, set()).add((f.parent.name, r["club"]))
            for mv in r.get("moves", []):
                mem.setdefault(mv.get("person"), set()).add((f.parent.name, "(move)"))
    for f in sorted((staging / "proposed").glob("*.json")):
        if not any(w in f.name.lower() for w in _STAFF_FILES):
            continue
        for pid in set(re.findall(r'"(?:person|id|manager|chairman)"\s*:\s*"([a-z0-9\-]+)"', f.read_text(encoding="utf-8"))):
            mem.setdefault(pid, set()).add((f.name, "(staff)"))
    return mem


def evaluate(people: dict, squadmen: dict, mem: dict, clubs: dict, article=None) -> tuple:
    """(links, near_misses). `squadmen`: id -> (season, club). links: (keep, drop, why-note); near_misses: (squad man, other, failing, why)."""
    by_key: dict = {}
    for p in people.values():
        if _FULL.match(str(p.get("born"))):
            by_key.setdefault((fold(p["lastName"]), p["born"]), []).append(p)
    cands: dict = {}
    near = []
    for m, (season, club) in sorted(squadmen.items()):
        p = people.get(m)
        if not p or not _FULL.match(str(p.get("born"))):
            continue
        for o in by_key.get((fold(p["lastName"]), p["born"]), []):
            if o["id"] == m:
                continue
            nm = name_match(p, o)
            if nm is None:
                continue
            fails = []
            cl = clubs.get(club, {})
            own = club_names(cl) | {fold(club.replace("-", " "))}
            held = sorted(c for (_s, c) in mem.get(o["id"], ()))
            noted = named_clubs(o.get("notes", ""))
            other = held + [c for c in noted if c not in own]
            if o.get("club"):
                other.append(str(o["club"]))
            if other:
                fails.append("(a) other record has a club: " + ", ".join(dict.fromkeys(other)))
            if not (sourced(p) and sourced(o)):
                fails.append("(d) a birth is not sourced")
            elif article is not None and not article(p):
                fails.append("(d) the squad man's own birth has no article or proposal-row source")
            if fails:
                near.append((m, o["id"], "; ".join(fails), nm))
            else:
                cands.setdefault(m, []).append((o["id"], nm))
    taken_by: dict = {}
    for m, lst in cands.items():
        for oid, _nm in lst:
            taken_by.setdefault(oid, []).append(m)
    links = []
    for m, lst in sorted(cands.items()):
        if len(lst) != 1:
            near.append((m, ", ".join(o for o, _ in lst), "(e) more than one candidate record", "-"))
        elif len(taken_by[lst[0][0]]) != 1:
            near.append((m, lst[0][0], "(e) the record matches more than one squad man: " + ", ".join(taken_by[lst[0][0]]), lst[0][1]))
        else:
            oid, nm = lst[0]
            links.append((oid, m, nm))
    return links, near


def _span(season: str) -> tuple:
    """'1965-66' -> (1965, 1966); '1965' -> (1965, 1965)."""
    m = re.match(r"^(\d{4})(?:-(\d{2}))?$", str(season))
    if not m:
        return (0, 0)
    y = int(m.group(1))
    return (y, y + 1 if m.group(2) else y)


def _overlap(a: str, b: str) -> bool:
    (a0, a1), (b0, b1) = _span(a), _span(b)
    return a0 <= b1 and b0 <= a1


def joined_pairs(path) -> set:
    """Every unordered pair of ids that a same_man_links.json row joins (D108); empty when the file is missing."""
    if not path or not Path(path).exists():
        return set()
    out = set()
    for row in _read(Path(path)).get("links", []):
        ids = row.get("people", [])
        out |= {frozenset((a, b)) for i, a in enumerate(ids) for b in ids[i + 1:]}
    return out


def evaluate_cross(people: dict, squadmen: dict, mem: dict, article, skip=frozenset(), joined=frozenset()) -> tuple:
    """Rule 2 (DEDUPE-XSEASON). (links, near_misses) shaped like `evaluate`; `skip`: squad men rule 1 already linked;
    `joined`: pairs a same_man_links.json row already joins (D108: GameData.applySameMan aliases them, so no drop is proposed)."""
    by_key: dict = {}
    for p in people.values():
        if _FULL.match(str(p.get("born"))):
            by_key.setdefault((fold(p["lastName"]), p["born"]), []).append(p)
    cands: dict = {}
    near = []
    for m, (season, club) in sorted(squadmen.items()):
        p = people.get(m)
        if m in skip or not p or not _FULL.match(str(p.get("born"))):
            continue
        for o in by_key.get((fold(p["lastName"]), p["born"]), []):
            nm = name_match(p, o)
            if o["id"] == m or nm is None or frozenset((m, o["id"])) in joined:
                continue
            stands = [(s, c) for (s, c) in mem.get(o["id"], ()) if not c.startswith("(")]
            if not stands:
                continue  # no squad at all: rule 1's business
            fails = []
            if o["id"] in squadmen:
                fails.append("(3) the other record is itself a squad man of the scanned seasons, not an older record")
            same = [s for (s, c) in stands if c == club]
            if not same:
                fails.append("(1) the other record stands at no squad of this club: " + ", ".join(sorted(f"{c} {s}" for s, c in stands)))
            elif not any(abs(_span(s)[0] - _span(season)[0]) <= MAX_YEARS for s in same):
                fails.append("(1) the other record's seasons at this club are more than 10 years away: " + ", ".join(sorted(same)))
            if not (sourced(p) and sourced(o)):
                fails.append("(2) a birth is not sourced")
            elif not article(p):
                fails.append("(2) the squad man's own birth has no article or proposal-row source")
            diff = sorted(f"{c} {s}" for (s, c) in stands if c != club and _overlap(s, season))
            if diff:
                fails.append("(4) the other record stands at a different club in an overlapping season: " + ", ".join(diff))
            if fails:
                near.append((m, o["id"], "; ".join(fails), nm))
            else:
                cands.setdefault(m, []).append((o["id"], nm))
    taken_by: dict = {}
    for m, lst in cands.items():
        for oid, _nm in lst:
            taken_by.setdefault(oid, []).append(m)
    links = []
    for m, lst in sorted(cands.items()):
        if len(lst) != 1:
            near.append((m, ", ".join(o for o, _ in lst), "(3) more than one candidate record", "-"))
        elif len(taken_by[lst[0][0]]) != 1:
            near.append((m, lst[0][0], "(3) the record matches more than one squad man: " + ", ".join(taken_by[lst[0][0]]), lst[0][1]))
        else:
            links.append((lst[0][0], m, lst[0][1]))
    return links, near


def _clubs(staging: Path) -> dict:
    out = {}
    if CORE_CLUBS.exists() and staging == STAGING:
        out.update({c["id"]: c for c in _read(CORE_CLUBS)})
    if (staging / "clubs.json").exists():
        out.update({c["id"]: c for c in _read(staging / "clubs.json")})
    return out


def article_url(staging: Path, drop: dict):
    """The squad man's OWN birth source: the bornSource URL of his RP-H07/H08 proposal row, else a source of his own record that is an
    article (http, not Wikidata, not a season page or list) naming his surname; None when he has none."""
    for f in sorted((staging / "proposed").glob("squads_1965-66_RP-H0*.json")):
        t = f.read_text(encoding="utf-8")
        for m in re.finditer(r'"printed":\s*"([^"]+)",[^{}]*?"bornSource":\s*"(https?://[^\s"]+)', t):
            if m.group(1) == f"{drop['firstName']} {drop['lastName']}":
                return m.group(2)
    last = re.sub(r"[^a-z]", "", fold(drop["lastName"]))
    for u in drop.get("sources", []):
        low = u.lower()
        if low.startswith("http") and "wikidata" not in low and "season" not in low and "list_of" not in low \
                and last in re.sub(r"[^a-z]", "", unicodedata.normalize("NFKD", u).encode("ascii", "ignore").decode().lower()):
            return u
    return None


def apply(staging: Path = STAGING, write: bool = True, links_file=None) -> dict:
    people_list = _read(staging / "people.json")
    people = {p["id"]: p for p in people_list}
    paths = {s: staging / "seasons" / s / "squads.json" for s in SEASONS if (staging / "seasons" / s / "squads.json").exists()}
    squads = {s: _read(p) for s, p in paths.items()}
    squadmen: dict = {}
    for s, rows in squads.items():  # SEASONS order: a man in both seasons counts for season-1965-66 (applied) first
        for r in rows:
            for m in r["players"]:
                squadmen.setdefault(m, (s, r["club"]))
    mem = membership(staging)
    art_of = lambda p: article_url(staging, p)  # noqa: E731
    links, near = evaluate(people, squadmen, mem, _clubs(staging), art_of)
    links = [(k, d, nm, 1) for k, d, nm in links]
    lf = links_file if links_file is not None else (CORE_LINKS if staging == STAGING else None)
    has_links = bool(lf) and Path(lf).exists()
    links2, near2 = evaluate_cross(people, squadmen, mem, art_of, skip={d for _k, d, _n, _r in links}, joined=joined_pairs(lf))
    pairs2 = {(k, d) for k, d, _n in links2}
    near = [n for n in near if (n[1], n[0]) not in pairs2]
    near += near2

    def apply_rule2(d: str) -> bool:
        return squadmen[d][0] in RULE2_APPLY and not has_links  # D108: with a links file, cross-season identity is a links row, never a drop
    listed = [(k, d, nm) for k, d, nm in links2 if not apply_rule2(d)]
    links += [(k, d, nm, 2) for k, d, nm in links2 if apply_rule2(d)]
    dpath = staging / "proposed" / "dedupe.json"
    entries = _read(dpath)
    done = []
    for keep, drop, nm, rule in links:
        if drop not in people or keep not in people:
            continue
        k, d = people[keep], people.pop(drop)
        art = article_url(staging, d)
        legacy = [u for u in k["sources"] if u != art]
        k["sources"] = [art] + legacy + [u for u in d.get("sources", []) if u != art and u not in legacy]
        club = squadmen[drop][1]
        form = f" (names differ in print: '{d['firstName']}' / '{k['firstName']}', same surname)" if nm == "variant" else ""
        tag = TAG if rule == 1 else TAG2
        k["notes"] = (k.get("notes", "") + f" {tag}: merged the same man {drop} (placed at {club} in {squadmen[drop][0]}): same name{form}, "
                      f"same full birth date {k['born']}. Birth source: {art} (the squad man's own sourced birth); the Wikidata birth and the other sources "
                      f"of this record are legacy provenance only. {d.get('notes', '')}").strip()
        for rows in squads.values():
            for sq in rows:
                if drop in sq["players"]:
                    sq["players"] = list(dict.fromkeys(keep if m == drop else m for m in sq["players"]))
                for key in ("positions", "ratings"):
                    if drop in (sq.get(key) or {}):
                        sq[key].setdefault(keep, sq[key].pop(drop))
                        sq[key].pop(drop, None)
                for mv in sq.get("moves", []):
                    if mv.get("person") == drop:
                        mv["person"] = keep
        why = (f"{TAG}: same man" if rule == 1 else f"{TAG2} rule 2: same man, and the older record stands at the same club ({club}) in a season within "
                                                    f"{MAX_YEARS} years of {squadmen[drop][0]} and at no other club in an overlapping season")
        old = next((e for e in entries if e.get("keep") == keep and e.get("drop") == drop and not e.get("applied")), None)
        if old is not None:  # an earlier PM-scan row for the same pair is switched on, not duplicated
            entries.remove(old)
        entries.append({"keep": keep, "drop": drop, "confidence": "certain", "sources": [art] + [u for u in k["sources"][1:2] if rule == 2],
                        "notes": f"{why} ({nm} name, same full birth date {k['born']}); the link rests on the squad man's own sourced birth, {art}, "
                                 f"agreeing with the old record's date (its Wikidata birth is legacy provenance only); "
                                 + ("the kept record has no club or only " + club + ", in no squad/staff/officials file; " if rule == 1 else "")
                                 + "the squad man's record merged into the older one.", "applied": True})
        done.append((keep, drop))
    if write and done:
        st.write_people(staging / "people.json", [people[p["id"]] for p in people_list if p["id"] in people])
        for s, p in paths.items():
            st.write(p, squads[s])
        st.write(dpath, entries)
        st.repoint_merged(staging)  # the dropped id in every other staged season and file too
    return {"linked": done, "near": near, "listed": listed}


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--dry-run", action="store_true")
    a = ap.parse_args(argv)
    rep = apply(write=not a.dry_run)
    print(f"{TAG}: {len(rep['linked'])} linked, {len(rep['near'])} near-misses")
    for keep, drop in rep["linked"]:
        print(f"  linked {drop} -> {keep}")
    for keep, drop, nm in rep["listed"]:
        print(f"  would link (listed only: a same_man_links row for promote_same_man, or a drop in a pack without links) {drop} -> {keep} ({nm})")
    for m, o, why, nm in rep["near"]:
        print(f"  near-miss {m} / {o} ({nm}): {why}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
