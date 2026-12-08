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
CORE_CLUBS = HERE.parent.parent / "futtoboru-core" / "src" / "main" / "resources" / "gamedata" / "core" / "clubs.json"
SEASONS = ("1965-66", "1965")
TAG = "DEDUPE65"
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


def apply(staging: Path = STAGING, write: bool = True) -> dict:
    people_list = _read(staging / "people.json")
    people = {p["id"]: p for p in people_list}
    paths = {s: staging / "seasons" / s / "squads.json" for s in SEASONS if (staging / "seasons" / s / "squads.json").exists()}
    squads = {s: _read(p) for s, p in paths.items()}
    squadmen = {m: (s, r["club"]) for s, rows in squads.items() for r in rows for m in r["players"]}
    links, near = evaluate(people, squadmen, membership(staging), _clubs(staging), lambda p: article_url(staging, p))
    dpath = staging / "proposed" / "dedupe.json"
    entries = _read(dpath)
    done = []
    for keep, drop, nm in links:
        if drop not in people or keep not in people:
            continue
        k, d = people[keep], people.pop(drop)
        art = article_url(staging, d)
        legacy = [u for u in k["sources"] if u != art]
        k["sources"] = [art] + legacy + [u for u in d.get("sources", []) if u != art and u not in legacy]
        club = squadmen[drop][1]
        form = f" (names differ in print: '{d['firstName']}' / '{k['firstName']}', same surname)" if nm == "variant" else ""
        k["notes"] = (k.get("notes", "") + f" {TAG}: merged the same man {drop} (placed at {club} in {squadmen[drop][0]}): same name{form}, "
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
        entries.append({"keep": keep, "drop": drop, "confidence": "certain", "sources": [art],
                        "notes": f"{TAG}: same man ({nm} name, same full birth date {k['born']}); the link rests on the squad man's own sourced birth, {art}, "
                                 f"agreeing with the old record's date (its Wikidata birth is legacy provenance only); the kept record has no club or only "
                                 f"{club}, in no squad/staff/officials file; the squad man's record merged into the older one.", "applied": True})
        done.append((keep, drop))
    if write and done:
        st.write_people(staging / "people.json", [people[p["id"]] for p in people_list if p["id"] in people])
        for s, p in paths.items():
            st.write(p, squads[s])
        st.write(dpath, entries)
        st.repoint_merged(staging)  # the dropped id in every other staged season and file too
    return {"linked": done, "near": near}


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--dry-run", action="store_true")
    a = ap.parse_args(argv)
    rep = apply(write=not a.dry_run)
    print(f"{TAG}: {len(rep['linked'])} linked, {len(rep['near'])} near-misses")
    for keep, drop in rep["linked"]:
        print(f"  linked {drop} -> {keep}")
    for m, o, why, nm in rep["near"]:
        print(f"  near-miss {m} / {o} ({nm}): {why}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
