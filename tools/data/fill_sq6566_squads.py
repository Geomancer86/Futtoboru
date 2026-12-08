"""SQ6566-DATA (FUT-05 H-07/H-08, G4 "fewer strangers"): the men found by RP-H07, RP-H07b, RP-H08, RP-H08b and RP-CEL65 join their 1965-66 club squads.

    python tools/data/fill_sq6566_squads.py [--dry-run]

Staging only; reads `proposed/squads_1965-66_RP-H07.json`, `_H07b.json`, `_H08.json` and `_H08b.json`. Each man replaces ONE generated filler of
his club in `seasons/1965-66/squads.json` (one of his position band when he has a position and the club has such a filler left;
else the band with most fillers left; else the first), so every squad stays the size it was (the pack's squadTarget 20). The
filler leaves staging people and the squad and is listed in `proposed/withdrawn.json` (the pack build retires his number,
append-only). Men with a birth date from their own article come first, line-up-only men (no birth) last, so a club that
cannot take them all keeps the better-sourced ones.

Linking (never by name alone): a man joins an EXISTING record only when (a) it already stands in his club's squad with the SAME
full birth date and a sourced birth (Colin Bell at Bury: his article joins the record's sources), or (b) the file's `person_id`
names a record whose full birth date is equal, whose notes name his club, and which stands in no squad of the season. Every
other same-name record stays an overlap (listed, not linked). A man is HELD (listed, not added) when a same-named non-filler man
is already in the club's squad with no source tying the two, when the linked record stands in another club's squad, when the
same man is proposed for two clubs (the club of his earlier line-up keeps him), or when the club has no filler left.
A man without a birth date gets the staging placeholder (`-1865` id, born 1865, renamed and dated by the pack build, FOLD65);
a man whose own article gives two dates gets a placeholder birth year (`born` the bare year, confidence placeholder).
Deterministic; a second run changes nothing (each new man's note carries the tag `{SQ6566 <club> <printed>}`).
"""
from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import fill_arg65  # noqa: E402
import fill_arg65_people as fa  # noqa: E402
import fill_squad  # noqa: E402
import staging as st  # noqa: E402

SEASON = "1965-66"
TAG = "SQ6566-DATA"
STAGING = fill_squad.STAGING
FILES = ("squads_1965-66_RP-H07.json", "squads_1965-66_RP-H07b.json", "squads_1965-66_RP-H08.json",
         "squads_1965-66_RP-H08b.json", "squads_1965-66_RP-CEL65.json")
_FULL = re.compile(r"^\d{4}-\d{2}-\d{2}$")
# the game's position slot for the position words the three files print (an unmarked DF/MF/FW only fixes a band)
_SLOT = {"gk": "goalkeeper", "lh": "half-back", "cf": "centre-forward", "forward": "forward", "goalkeeper": "goalkeeper"}
_BAND_WORD = {"GK": "GOAL", "DF": "BACK", "MF": "HALF", "LH": "HALF", "RH": "HALF", "FW": "FORWARD", "CF": "FORWARD",
              "FORWARD": "FORWARD", "GOALKEEPER": "GOAL", "DEFENDER": "BACK", "STRIKER": "FORWARD", "WINGER": "FORWARD"}


def _read(p: Path):
    return json.loads(p.read_text(encoding="utf-8"))


def slot_band(word) -> tuple:
    """(slot, band) of a printed position: the slot only where the words fix one, the band for any line word."""
    t = str(word or "").strip().lower()
    if not t:
        return None, None
    if t in _SLOT:
        slot = _SLOT[t]
    elif "left back" in t or "full back" in t or "full-back" in t or "right back" in t:
        slot = "full-back"
    elif "inside left" in t:
        slot = "inside-left"
    elif "left wing" in t and "winger" not in t:
        slot = "left-wing"
    elif "half" in t:
        slot = "half-back"
    elif "winger" in t or "inside forward" in t:
        slot = "forward"
    else:
        slot = None
    head = re.split(r"[ /(]", t.upper())[0]
    band = fa._BAND.get(slot or "") or _BAND_WORD.get(head)
    return slot, band


skipped: list = []  # (club, printed, reason) of men a file marks "skip"


def proposals(proposed: Path) -> list:
    """Every proposed man as one dict (club, printed, first, last, born, seen, position, sources, person_id, evidence, notes),
    men with an own-article birth first, then the rest, in file order (H07, H07b, H08, H08b)."""
    out = []
    skipped.clear()
    for fi, f in enumerate(FILES):
        path = proposed / f
        if not path.exists():
            continue
        doc = _read(path)
        for ci, c in enumerate(doc["clubs"]):
            for pi, p in enumerate(c["players"]):
                if "first" in p:
                    first, last = p["first"], p["last"]
                else:
                    first, last = fa.split_name(re.sub(r"\s*\[[^\]]*\]\s*", " ", p["printed"]).strip())
                srcs = p.get("sources") or re.findall(r"https?://\S+?\)?(?=\s|$|;)", p.get("bornSource") or "")[:1]  # H08b: bornSource prints the URL
                if p.get("skip"):  # CEL65: a man the file lists but the PM rules out (reason printed)
                    skipped.append((c["club"], p["printed"], p["skip"]))
                    continue
                out.append({"club": c["club"], "printed": p["printed"], "first": first, "last": last, "born": p.get("born"),
                            "seen": p.get("birth_dates_seen") or [], "position": p.get("position"),
                            "sources": srcs, "person_id": p.get("person_id"), "evidence": p.get("evidence", ""),
                            "note": p.get("note", ""), "batch": doc.get("batch", f), "_order": (fi, ci, pi)})
    out.sort(key=lambda r: (0 if _FULL.match(str(r["born"] or "")) else 1, r["_order"]))
    return out


def _tag(club: str, printed: str) -> str:
    return "{SQ6566 " + f"{club} {printed}" + "}"


def apply(staging: Path = STAGING, write: bool = True) -> dict:
    proposed = staging / "proposed"
    people, other_ids, retired = fa._known_people(staging)
    sq_path = staging / "seasons" / SEASON / "squads.json"
    squads = st_read(sq_path)
    rows = {r["club"]: r for r in squads}
    clubs = {c["id"]: c for c in st_read(staging / "clubs.json")}
    core = staging.parents[2] / "futtoboru-core" / "src" / "main" / "resources" / "gamedata" / "core" / "clubs.json"
    if core.exists():  # CEL65: a club only in the core pack (Celtic) still gives its country and name
        for c in st_read(core):
            clubs.setdefault(c["id"], c)
    wpath = proposed / "withdrawn.json"
    wd = st_read(wpath) if wpath.exists() else {}
    taken = set(people) | other_ids | retired | set(wd.get("person") or {})
    in_squads = {pid: r["club"] for r in squads for pid in r["players"]}
    by_tag = {}
    for p in people.values():
        for m in re.findall(r"\{SQ6566 [^}]+\}", p.get("notes") or ""):
            by_tag[m] = p["id"]
    rep = {"clubs": {}, "held": [], "linked": [], "added": [], "retired": {}, "overlaps": []}
    placed = {}  # (first word, surname) of a man added or linked -> club (the same man never joins two clubs)
    for tg, pid in by_tag.items():
        c, _, printed = tg[len("{SQ6566 "):-1].partition(" ")
        if in_squads.get(pid) == c:
            placed[(fa._plain(printed.split()[0]), fa._plain(printed.split()[-1]))] = c

    def sourced(row):
        return sum(1 for m in row["players"] if m in people and people[m].get("generated") is not True)

    plist = proposals(proposed)
    rep["held"].extend(skipped)
    for r in plist:
        club = r["club"]
        row = rows.get(club)
        if row is None:
            rep["held"].append((club, r["printed"], "club has no 1965-66 squad"))
            continue
        cs = rep["clubs"].setdefault(club, {"added": 0, "linked": 0, "retired": 0, "held": 0, "before": sourced(row), "after": None})

        def hold(why):
            cs["held"] += 1
            rep["held"].append((club, r["printed"], why))

        tag = _tag(club, r["printed"])
        if tag in by_tag and by_tag[tag] in row["players"]:
            continue  # applied by an earlier run
        key = (fa._plain(r["printed"].split()[0]), fa._plain(r["printed"].split()[-1]))
        if key in placed and placed[key] != club:
            hold(f"the same name is already placed at {placed[key]} (his earlier line-up): not kept at two clubs")
            continue
        slot, band = slot_band(r["position"])
        link, why_link = None, None
        arow = {"printed": r["printed"], "birth_date": r["born"], "birth_dates_seen": r["seen"]}
        twin = fa._same_man_in_squad(arow, row["players"], people)
        if twin:
            bad = fa.link_conflict(arow, people[twin])
            if bad:
                hold(f"same-named man {twin} already in the squad, no shared source ({bad})")
                rep["overlaps"].append((club, r["printed"], twin, "held"))
                continue
            ex = people[twin]
            if all(u in ex["sources"] for u in r["sources"]):
                continue  # linked by an earlier run
            ex["sources"] = list(ex["sources"]) + [u for u in r["sources"] if u not in ex["sources"]]
            ex["notes"] = (ex.get("notes", "") + f" {TAG}: his own article added ({r['batch']}): same name, same full birth date "
                           f"{r['born']}, same 1965-66 club; position from the article.").strip()
            if slot:
                row.setdefault("positions", {})[twin] = {"position": slot, "source": r["sources"][-1] if r["sources"] else "placeholder"}
            placed[key] = club
            cs["linked"] += 1
            rep["linked"].append((club, r["printed"], twin))
            continue
        pid_ex = r["person_id"]
        if pid_ex:
            ex = people.get(pid_ex)
            cname = (clubs.get(club) or {}).get("name", club)
            if ex is None:
                hold(f"person_id {pid_ex} is not a staging person")
                continue
            if pid_ex in in_squads and in_squads[pid_ex] != club:
                hold(f"linked record {pid_ex} stands in the squad of {in_squads[pid_ex]}")
                rep["overlaps"].append((club, r["printed"], pid_ex, "in another squad"))
                continue
            if not (_FULL.match(str(ex.get("born"))) and ex["born"] == r["born"]) or cname.lower() not in str(ex.get("notes", "")).lower() \
                    or ex.get("confidence") in ("placeholder", "generated"):
                hold(f"{pid_ex}: no same full sourced birth date with his club named in the record: not linked, not added")
                rep["overlaps"].append((club, r["printed"], pid_ex, "no club in record"))
                continue
            link = pid_ex
        fillers = [m for m in row["players"] if people.get(m, {}).get("generated") is True]
        if not fillers:
            hold("no generated filler left to replace")
            continue
        pos = row.setdefault("positions", {})

        def line(m):
            return fa._BAND.get(pos.get(m, {}).get("position", ""), "FORWARD")

        same = [m for m in fillers if band and line(m) == band]
        if same:
            gone = same[0]
        elif band:
            most = max(fa.BANDS_ORDER, key=lambda b: (sum(1 for m in fillers if line(m) == b), -fa.BANDS_ORDER.index(b)))
            gone = next(m for m in fillers if line(m) == most)
        else:
            gone = fillers[0]
        full = _FULL.match(str(r["born"] or ""))
        year = None
        if link is not None:
            pid = link
            ex = people[pid]
            ex["sources"] = list(ex["sources"]) + [u for u in r["sources"] if u not in ex["sources"]]
            ex["notes"] = (ex.get("notes", "") + f" {TAG}: his own article added ({r['batch']}): same name, same full birth date "
                           f"{r['born']}, article club {(clubs.get(club) or {}).get('name', club)} named in the record; joins the 1965-66 squad. {tag}").strip()
            cs["linked"] += 1
            rep["linked"].append((club, r["printed"], pid))
        else:
            if full:
                born, conf, stem_year = r["born"], "unverified", r["born"][:4]
                bnote = f"born {born} on his own article ({'; '.join(r['sources'][-1:])})."
            elif r["seen"]:
                years = fa._years(" ".join(map(str, r["seen"])))
                stem_year = str(years[0]) if years else "1865"
                born, conf = (stem_year if years else "1865"), "placeholder"
                bnote = (f"his article gives no single birth date (seen: {'; '.join(map(str, r['seen']))}); "
                         f"{'year ' + stem_year if years else 'year 1865'} is a placeholder (D30).")
            else:
                born, conf, stem_year = "1865", "unverified", "1865"
                bnote = ("no birth printed on the line-up pages: year 1865 is the staging placeholder (the pack build renames the "
                         "id and generates a placeholder date, FOLD65, D30).")
            base = f"{fill_arg65.slug(r['first'])}-{fill_arg65.slug(r['last'])}-{stem_year}"
            pid, n = base, 2
            while pid in taken:
                pid, n = f"{base}-{n}", n + 1
            taken.add(pid)
            seen_note = f" Overlap, NOT linked: {r['note']}" if r["note"] else ""
            note = (f"{TAG} ({r['batch']}): '{r['printed']}' named for {club} in 1965-66. Evidence: {r['evidence']}. {bnote}"
                    f"{seen_note} {tag}").strip()
            country = (clubs.get(club) or {}).get("country", "england")
            people[pid] = {"id": pid, "firstName": r["first"], "lastName": r["last"], "born": born, "country": country,
                           "confidence": conf, "sources": list(r["sources"]) or ["docs/data/staging/proposed/" + FILES[min(r["_order"][0], len(FILES) - 1)]], "notes": note}
            by_tag[tag] = pid
            cs["added"] += 1
            rep["added"].append((club, r["printed"], pid))
        row["players"][row["players"].index(gone)] = pid
        pos.pop(gone, None)
        (row.get("ratings") or {}).pop(gone, None)
        if slot:
            pos[pid] = {"position": slot, "source": r["sources"][-1] if r["sources"] else "placeholder"}
        in_squads[pid] = club
        in_squads.pop(gone, None)
        people.pop(gone, None)
        placed[key] = club
        wd.setdefault("person", {})[gone] = f"{club} generated filler replaced by {pid}, a man found for 1965-66 ({TAG})"
        cs["retired"] += 1
        rep["retired"][gone] = pid
    for c, cs in rep["clubs"].items():
        cs["after"] = sourced(rows[c])
        if cs["added"] + cs["linked"] and TAG not in rows[c].get("notes", ""):
            rows[c]["notes"] = (rows[c].get("notes", "") + f" {TAG}: men found by RP-H07/H07b/H08/H08b replace generated fillers.").strip()
    if write and (rep["retired"] or rep["linked"]):
        st.write_people(staging / "people.json", list(people.values()))
        st.write(sq_path, squads)
        st.write(wpath, wd)
    return rep


def st_read(p: Path):
    return json.loads(p.read_text(encoding="utf-8"))


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--dry-run", action="store_true")
    a = ap.parse_args(argv)
    rep = apply(write=not a.dry_run)
    import dedupe_same_man  # noqa: E402  DEDUPE65: the same-man rule runs after every fill, so a re-fill keeps the links
    dd = dedupe_same_man.apply(STAGING, write=not a.dry_run)
    print(f"{TAG}: {len(rep['added'])} new men, {len(rep['linked'])} linked, {len(rep['retired'])} fillers retired, {len(rep['held'])} held")
    print(f"DEDUPE65: {len(dd['linked'])} same-man links, {len(dd['near'])} near-misses (python tools/data/dedupe_same_man.py lists them)")
    for c, p, w in rep["held"]:
        print(f"  held {c}: {p}: {w}")
    for c, cs in sorted(rep["clubs"].items()):
        print(f"  {c}: +{cs['added']} new, {cs['linked']} linked, -{cs['retired']} fillers, held {cs['held']}, real {cs['before']} -> {cs['after']} of 20")
    return 0


if __name__ == "__main__":
    sys.exit(main())
