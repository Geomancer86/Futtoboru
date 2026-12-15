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
import fill_start65_squads as f65  # noqa: E402
import name_pool as names  # noqa: E402
import gen_fill  # noqa: E402
import promote_season  # noqa: E402
import staging as st  # noqa: E402

SEASON = "1965-66"
TAG = "SQ6566-DATA"
STAGING = fill_squad.STAGING
FILES = ("squads_1965-66_RP-H07.json", "squads_1965-66_RP-H07b.json", "squads_1965-66_RP-H08.json",
         "squads_1965-66_RP-H08b.json", "squads_1965-66_RP-CEL65.json", "squads_1965-66_RP-ENG65D1.json",
         "squads_1965-66_RP-ENG65D2.json", "squads_1965-66_RP-H09.json", "squads_1965-66_BRIT-16.json",
         "squads_1965-66_RB3-SQGAP.json")
BRIT_BATCHES = ("BRIT-16", "RB3-SQGAP")  # research CSVs with full births: the BRIT-16 same-man rules (FIX-DATA-REDS namesakes)
ENG_BATCHES = ("RP-ENG65D1", "RP-ENG65D2", "RP-H09")  # the files whose men UPGRADE a same-club line-up record (rule A)
# PM rulings that keep a file's man out (the research files stay as fetched): (club, printed) -> reason
SKIP_MEN = {("everton", "Mike Trebilcock"): "ENG65D1: not added to Everton, he arrives there by his dated anchor "
                                           "(anchor-1965-12-trebilcock-plymouth-everton) from Plymouth Argyle",
            ("bury", "George Kerr"): "SQGAP-APPLY: the BRIT-16 Bury row read the Wikipedia infobox's season label; the Wrexham AFC "
                                     "Archive has him at Barnsley on 8 Jan and 10 May 1966: at Barnsley all season (RESEATS)"}
_FULL = re.compile(r"^\d{4}-\d{2}-\d{2}$")
# the game's position slot for the position words the three files print (an unmarked DF/MF/FW only fixes a band)
_SLOT = {"gk": "goalkeeper", "lh": "half-back", "cf": "centre-forward", "forward": "forward", "goalkeeper": "goalkeeper",
         # ENG65D1: the squad-table words of the 1965-66 season pages
         "fb": "full-back", "lb": "full-back", "rb": "full-back", "wh": "half-back", "hb": "half-back", "ch": "centre-half", "centre-back": "centre-half",
         "of": "forward", "if": "forward", "centre-forward": "centre-forward"}
_BAND_WORD = {"GK": "GOAL", "DF": "BACK", "MF": "HALF", "LH": "HALF", "RH": "HALF", "FW": "FORWARD", "CF": "FORWARD",
              "FORWARD": "FORWARD", "GOALKEEPER": "GOAL", "DEFENDER": "BACK", "STRIKER": "FORWARD", "WINGER": "FORWARD",
              "MIDFIELDER": "HALF", "FB": "BACK", "LB": "BACK", "RB": "BACK", "WH": "HALF", "HB": "HALF", "CH": "BACK", "OF": "FORWARD", "IF": "FORWARD"}


def _read(p: Path):
    return json.loads(p.read_text(encoding="utf-8"))


def slot_band(word) -> tuple:
    """(slot, band) of a printed position: the slot only where the words fix one, the band for any line word."""
    t = str(word or "").strip().lower()
    if not t:
        return None, None
    if t in _SLOT:
        slot = _SLOT[t]
    elif "left back" in t or "full back" in t or "full-back" in t or "right back" in t or "right-back" in t or "left-back" in t:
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
    if band is None and "midfield" in t:
        band = "HALF"
    if band is None and ("striker" in t or "forward" in t):
        band = "FORWARD"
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
                    first, last = fa.split_name(re.sub(r"\s*\[[^\]]*\]\s*", " ", p["printed"]).replace(", Jr", " Jr").strip())
                    if last.rstrip(".").lower() in ("jr", "sr") and " " in first:  # John Aston, Jr.: the suffix stays with the surname
                        first, _, pre = first.rpartition(" ")
                        last = f"{pre} {last}"
                srcs = p.get("sources") or re.findall(r"https?://\S+?\)?(?=\s|$|;)", p.get("bornSource") or "")[:1]  # H08b: bornSource prints the URL
                if (c["club"], p["printed"]) in SKIP_MEN:
                    skipped.append((c["club"], p["printed"], SKIP_MEN[(c["club"], p["printed"])]))
                    continue
                if p.get("skip"):  # CEL65: a man the file lists but the PM rules out (reason printed)
                    skipped.append((c["club"], p["printed"], p["skip"]))
                    continue
                out.append({"club": c["club"], "printed": p["printed"], "first": first, "last": last, "born": p.get("born"),
                            "seen": p.get("birth_dates_seen") or [], "position": p.get("position"),
                            "pos_src": _url((re.findall(r"https?://\S+", p.get("positionSource") or "") or [None])[0]),
                            "sources": srcs, "person_id": p.get("person_id"), "evidence": p.get("evidence", ""),
                            "note": p.get("note", ""), "batch": doc.get("batch", f), "_order": (fi, ci, pi),
                            "confidence": p.get("confidence"), "namesake_of": p.get("namesake_of") or [],
                            "by_apps": doc.get("ordered") == "apps"})
    # SQGAP-APPLY: a file ordered by league apps keeps its order (a born-blank regular before a dated one-game man)
    out.sort(key=lambda r: (0 if r["by_apps"] or _FULL.match(str(r["born"] or "")) else 1, r["_order"]))
    return out


def _url(u):
    """The squad-table link with its dash percent-encoded, as every other source link of the pack."""
    return u.replace("–", "%E2%80%93") if u else u


def _name_hit(printed: str, p: dict) -> bool:
    """The same first word and surname word (accents folded), as `fill_arg65_people._same_man_in_squad` reads a name."""
    toks = [fa._plain(t) for t in fa._tokens(printed)]
    if len(toks) < 2:
        return False
    first, last = [fa._plain(t) for t in p.get("firstName", "").split()], [fa._plain(t) for t in p.get("lastName", "").split()]
    return bool(first) and first[0] == toks[0] and toks[-1] in last + first


def _is_lineup(p: dict) -> bool:
    """A staged line-up record: the `-1865` placeholder id and the bare placeholder year as birth (R-809), not a generated filler."""
    return p.get("generated") is not True and bool(promote_season.PLACEHOLDER_ID.match(p["id"])) and str(p.get("born")) == "1865"


def _rekey(rows: dict, old: str, new: str) -> None:
    for sq in rows.values():
        sq["players"] = list(dict.fromkeys(new if m == old else m for m in sq["players"]))
        for key in ("positions", "ratings"):
            if old in (sq.get(key) or {}):
                sq[key] = {(new if k == old else k): v for k, v in sq[key].items()}


def _upgrade(r: dict, old: str, people: dict, rows: dict, taken: set, rep: dict, drows: list, key) -> str:
    """ENG65D1 rule A: the line-up record `old` becomes the man of his own article: birth, sources, position; the id takes the
    birth year (`-2` where another man holds it; the same-man rules may then fold it into an older record). The old id is an applied
    dedupe row, so the pack build aliases it (number kept) and the rename log names it."""
    ex = people.pop(old)
    tag = r["batch"].removeprefix("RP-")
    extra = f" Evidence: {r['evidence']}." if tag != "ENG65D1" else ""
    stem = promote_season.PLACEHOLDER_ID.match(old).group("stem")
    base = f"{stem}-{r['born'][:4]}"
    new, n = base, 2
    while new in taken:
        new, n = f"{base}-{n}", n + 1
    taken.add(new)
    art = r["sources"][-1] if r["sources"] else None
    rec = dict(ex)
    rec.update(id=new, born=r["born"], confidence="unverified")
    rec["sources"] = ([art] if art else []) + [u for u in ex["sources"] if u != art]
    rec["notes"] = (ex.get("notes", "") + f" {tag}: upgraded from the line-up record {old}: his own article {art} prints born {r['born']} "
                    f"(infobox and lead agree) and he is in the {r['club']} squad table of 1965-66; replaces the placeholder birth.{extra}").strip()
    people[new] = rec
    _rekey(rows, old, new)
    slot, _band = slot_band(r["position"])
    if slot:
        rows[r["club"]].setdefault("positions", {})[new] = {"position": slot, "source": r.get("pos_src") or art or "placeholder"}
    drows.append({"keep": new, "drop": old, "confidence": "certain", "sources": [art] if art else [], "applied": True,
                  "notes": f"{tag}: same man; the line-up record's placeholder birth is replaced by {r['born']} from his own article, the id takes the year."})
    rep["upgraded"].append((r["club"], r["printed"], old, new))
    return new


def _enrich(r: dict, pid: str, people: dict, rows: dict) -> None:
    """ENG65D2: a man whose own article gives two birth dates (Gilroy): the line-up record keeps its id and its placeholder birth;
    it gains the article as a source, the position and the dates seen. No second record."""
    ex = people[pid]
    art = r["sources"][-1] if r["sources"] else None
    if art and art in ex["sources"]:
        return False  # applied by an earlier run
    if art:
        ex["sources"] = [art] + list(ex["sources"])
    tag = r["batch"].removeprefix("RP-")
    ex["notes"] = (ex.get("notes", "") + f" {tag}: own article {art} places him in the {r['club']} squad of 1965-66 but prints two birth "
                   f"dates ({'; '.join(map(str, r['seen']))}): the birth stays the placeholder (D30); source and position added. "
                   f"Evidence: {r['evidence']}.").strip()
    slot, _band = slot_band(r["position"])
    if slot:
        rows[r["club"]].setdefault("positions", {})[pid] = {"position": slot, "source": r.get("pos_src") or art or "placeholder"}
    return True


# ENG65D1 rule B: men who start 1965-66 at the club they LEFT. Each row: the kept record, the club he starts at, the club he joined
# in the season; `lineup` = the line-up record at the starting club that is the same man (merged into the kept record), `swap` =
# he stands in the destination squad and a generated filler of the starting club changes places with him.
MOVERS = (
    {"man": "joe-baker-1940", "lineup": "joe-baker-royal-arsenal-1865", "start": "royal-arsenal", "dest": "nottingham-forest",
     "born": "1940-08-17", "slot": "forward", "article": "https://en.wikipedia.org/wiki/Joe_Baker",
     "pos_src": "https://en.wikipedia.org/wiki/1965%E2%80%9366_Arsenal_F.C._season",
     "note": "his own article prints born 17 August 1940; the Wikidata date 1940-07-17 of this record conflicts and loses. He moved to "
             "Nottingham Forest 'midway through the 1965-66 season' (no month printed), so no anchor: he stays at Arsenal all season (gap)."},
    {"man": "martin-britt-1946", "lineup": "martin-britt-1865", "start": "west-ham-united", "dest": "blackburn-rovers",
     "born": "1946-01-17", "slot": "centre-forward", "article": "https://en.wikipedia.org/wiki/Martin_Britt",
     "pos_src": "https://en.wikipedia.org/wiki/1965%E2%80%9366_West_Ham_United_F.C._season",
     "note": "his own article prints born 17 January 1946 (as this record); West Ham United 1961-1966 and Blackburn Rovers 1966-1969 in the "
             "table, 'in 1967' in the text, no month: no anchor, he stays at West Ham all season (gap)."},
    {"man": "bobby-ferguson-1938", "swap": True, "start": "derby-county", "dest": "cardiff-city",
     "article": "https://en.wikipedia.org/wiki/Bobby_Ferguson_(footballer_born_1938)",
     "note": "his own article prints 'joined Cardiff City from Derby County on 31 December 1965' (anchor-1965-12-ferguson-derby-cardiff); "
             "he starts the season at Derby County."},
    {"man": "david-carver-1944", "swap": True, "start": "rotherham-united", "dest": "cardiff-city",
     "article": "https://en.wikipedia.org/wiki/David_Carver_(footballer)",
     "note": "his own article prints 'joined Cardiff City from Rotherham United in January 1966' (anchor-1966-01-carver-rotherham-cardiff); "
             "he starts the season at Rotherham United."},
)


def _reband_filler(staging: Path, people: dict, row: dict, pid: str) -> None:
    """A generated filler that changes club is re-banded with the generator's rule for his NEW club (gen_fill.rating_for on
    that club's strength percentile, as fill_start65_squads does), so a re-fill needs no hand edit. Call after the swap moved
    his rating onto `row`."""
    sp = staging / "proposed" / "club_strength_1965-66.json"
    pct = gen_fill.load_strength(sp).get(row["club"]) if sp.exists() else None
    if pct is None or pid not in (row.get("ratings") or {}):
        return
    row["ratings"][pid] = gen_fill.rating_for(pid, SEASON, pct)
    rec = people.get(pid)
    if rec is not None:
        rec["notes"] = re.sub(r"strength percentile \d+(?:\.\d+)?", f"strength percentile {pct * 100:.1f}", rec.get("notes", ""))


def apply_movers(staging: Path, people: dict, rows: dict, in_squads: dict, wd: dict, drows: list, rep: dict, taken: set) -> None:
    for m in MOVERS:
        man, start, dest = m["man"], rows.get(m["start"]), rows.get(m["dest"])
        if man not in people or start is None or dest is None or man not in dest["players"]:
            continue  # absent, or already moved by an earlier run
        ex = people[man]
        if m.get("swap"):
            fillers = [x for x in start["players"] if people.get(x, {}).get("generated") is True]
            if not fillers:
                rep["held"].append((m["start"], man, "mover: no generated filler at the starting club to swap"))
                continue
            band = fa._BAND.get((dest.get("positions", {}).get(man) or {}).get("position", ""))
            fl = next((x for x in fillers if band and fa._BAND.get((start.get("positions", {}).get(x) or {}).get("position", "")) == band), fillers[0])
            i, j = dest["players"].index(man), start["players"].index(fl)
            dest["players"][i], start["players"][j] = fl, man
            for key in ("positions", "ratings"):
                a, b = (dest.get(key) or {}), (start.get(key) or {})
                va, vb = a.pop(man, None), b.pop(fl, None)
                if va is not None:
                    b[man] = va
                if vb is not None:
                    a[fl] = vb
                if a:
                    dest[key] = a
                if b:
                    start[key] = b
            _reband_filler(staging, people, dest, fl)  # the filler now plays for the destination club: that club's band
        else:
            old = m["lineup"]
            if old not in people:
                continue
            ex["born"], ex["confidence"] = m["born"], "unverified"
            ex["sources"] = [m["article"]] + [u for u in ex["sources"] if u != m["article"]]
            _rekey({"x": start}, old, man)
            people.pop(old)
            dest["players"] = [x for x in dest["players"] if x != man]
            for key in ("positions", "ratings"):
                (dest.get(key) or {}).pop(man, None)
            start.setdefault("positions", {})[man] = {"position": m["slot"], "source": m["pos_src"]}
            drows.append({"keep": man, "drop": old, "confidence": "certain", "sources": [m["article"]], "applied": True,
                          "notes": f"ENG65D1 mover: same man; he starts 1965-66 at {m['start']}, not at {m['dest']}, where the older record stood."})
        ex["notes"] = (ex.get("notes", "") + f" ENG65D1 mover: {m['note']}").strip()
        if m["article"] not in ex["sources"]:
            ex["sources"] = list(ex["sources"]) + [m["article"]]
        in_squads[man] = m["start"]
        rep["movers"].append((m["man"], m["start"], m["dest"]))


# FIX-GABRIEL (D31): one man standing twice in a squad under a nickname pair (guard: test_squad_namesakes.py). The `drop`
# record merges into `keep` (applied dedupe row: the pack build aliases the id, number kept; the rename log names it) and the
# freed squad slot is refilled with ONE generated filler banded by the club's strength percentile (gen_fill.rating_for), so
# the squad keeps its size. `country` (when given) replaces the kept record's country. A re-fill finds `drop` gone and skips.
TWINS = (
    {"club": "everton", "keep": "jimmy-gabriel-1865", "drop": "jim-gabriel-1865", "country": "scotland",
     "sources": ["https://en.wikipedia.org/wiki/Jimmy_Gabriel"],
     "note": "Jim Gabriel (Wikidata Q676161, born 1940-10-10, Dundee; Everton, Southampton, Scotland) and the squad-table Jimmy Gabriel "
             "are one man: the Everton wing-half of the 1966 FA Cup final; his own article prints born 1940-10-10 (ENG65D2)."},
)


def _refill_one(staging: Path, people: dict, row: dict, club: str, taken: set, clubs: dict) -> str:
    """One generated filler for `club` in the way fill_start65_squads makes it (names pool of the club's country, birth decade,
    banded by the club's strength percentile), deterministic per club and squad; never a name the squad already holds."""
    import random
    sp = staging / "proposed" / "club_strength_1965-66.json"
    pct = gen_fill.load_strength(sp).get(club)
    if pct is None:
        raise SystemExit(f"{club} has no percentile in {sp.name}")
    country = (clubs.get(club) or {}).get("country", "england")
    pool = names.load(country)
    positions = row.setdefault("positions", {})
    ratings = row.setdefault("ratings", {})
    total_w = sum(f65.TEMPLATE.values())
    given = {s: 0.0 for s in f65.TEMPLATE}
    unpositioned = 0
    for m in row["players"]:
        slot = (positions.get(m) or {}).get("position")
        if slot in given:
            given[slot] += 1
        else:
            unpositioned += 1
    for s in given:
        given[s] += unpositioned * f65.TEMPLATE[s] / total_w
    rng = random.Random(f"fill_sq6566_twins|{club}|{len(row['players'])}")
    lasts = {fa._plain((people.get(m) or {}).get("lastName", "")) for m in row["players"]}
    while True:
        age = rng.randint(gen_fill.MIN_AGE - 2, 33)
        held = [(people[m]["firstName"], people[m]["lastName"]) for m in row["players"] if m in people]
        first, last = names.draw_clear(pool, f65.YEAR - age, rng, held, f"{club}|{SEASON}|twins")  # FIX-GEN-ALIAS
        pid = f"{f65.slug(first)}-{f65.slug(last)}-{f65.YEAR - age}"
        if pid not in taken and fa._plain(last) not in lasts:
            break
    taken.add(pid)
    rec = {"id": pid, "firstName": first, "lastName": last, "born": str(f65.YEAR - age), "country": country,
           "confidence": "placeholder", "generated": True, "sources": [f65.SOURCE],
           "notes": f"Generated filler for {club} {SEASON} (FIX-GABRIEL, tools/data/fill_sq6566_squads.py: refills the slot of a merged twin): "
                    f"not a real man; name from the game's {country} pool (core/names, RG-1b), birth date estimated, "
                    f"rating banded by the club's strength percentile {pct * 100:.1f} (START65-02)."}
    rec["born"] = gen_fill.birth_for(rec, SEASON) or rec["born"]
    people[pid] = rec
    row["players"].append(pid)
    slot = f65.next_slot(given)
    positions[pid] = {"position": slot, "source": gen_fill.POSITION_SOURCE}
    ratings[pid] = gen_fill.rating_for(pid, SEASON, pct)
    return pid


def apply_twins(staging: Path, people: dict, rows: dict, in_squads: dict, by_tag: dict, drows: list, rep: dict, taken: set, clubs: dict) -> None:
    for t in TWINS:
        keep, drop, row = t["keep"], t["drop"], rows.get(t["club"])
        if row is None or keep not in people or drop not in people or keep not in row["players"] or drop not in row["players"]:
            continue  # absent, or merged by an earlier run
        k, d = people[keep], people[drop]
        k["sources"] = list(k["sources"]) + [u for u in list(t["sources"]) + list(d["sources"]) if u not in k["sources"]]
        if t.get("country"):
            k["country"] = t["country"]
        k["notes"] = (k.get("notes", "") + f" FIX-GABRIEL: same man as {drop} ({t['note']}) The record {drop} is merged into this one.").strip()
        row["players"] = [m for m in row["players"] if m != drop]
        for key in ("positions", "ratings"):
            (row.get(key) or {}).pop(drop, None)
        people.pop(drop)
        in_squads.pop(drop, None)
        for tg, pid in list(by_tag.items()):
            if pid == drop:
                by_tag[tg] = keep
        drows.append({"keep": keep, "drop": drop, "confidence": "certain", "sources": list(t["sources"]) + list(d["sources"])[:2], "applied": True,
                      "notes": f"FIX-GABRIEL: same man standing twice in the {t['club']} squad of {SEASON} under a nickname pair; {t['note']}"})
        filler = _refill_one(staging, people, row, t["club"], taken, clubs)
        in_squads[filler] = t["club"]
        rep.setdefault("twins", []).append((t["club"], keep, drop, filler))


# SQGAP-APPLY-B (D31): one man under two records in two clubs' 1965-66 squads (same name, same full birth date). The older
# record `keep` (its id is in the staged matches) takes the seat of `drop` at `club`, the club with 1965-66 line-ups; `drop`
# merges into it (applied dedupe row, the pack aliases the id) and the seat `keep` leaves at `other` is refilled by one
# generated filler. Neither article dates the move, so no anchor; the other club goes in the note.
CROSS_TWINS = (
    {"club": "heart-of-midlothian", "other": "dunfermline-athletic", "keep": "don-kerrigan-1941", "drop": "don-kerrigan-1941-2",
     "sources": ["https://en.wikipedia.org/wiki/Don_Kerrigan"],
     "note": "Hearts line-ups on londonhearts.com 13 Nov 1965 to 12 Mar 1966 (six games); his article's infobox lists Hearts and "
             "Dunfermline Athletic both 1965-1967 with no month, so he stands at Hearts all of 1965-66 (Dunfermline in this note, no anchor)."},
    {"club": "hibernian", "other": "dundee", "keep": "alan-cousin-1938", "drop": "alan-cousin-1938-2",
     "sources": ["https://en.wikipedia.org/wiki/Alan_Cousin"],
     "note": "Hibernian line-ups on londonhearts.com 1 Jan and 21 Feb 1966 and a scorer on the 1965-66 Hibernian season page; his "
             "article's infobox ends Dundee in 1965 and starts Hibernian in 1965 with no month, so he stands at Hibernian all of 1965-66 (no anchor)."},
)


def apply_cross_twins(staging: Path, people: dict, rows: dict, in_squads: dict, by_tag: dict, drows: list, rep: dict, taken: set, clubs: dict) -> None:
    for t in CROSS_TWINS:
        keep, drop, row, other = t["keep"], t["drop"], rows.get(t["club"]), rows.get(t["other"])
        if row is None or other is None or keep not in people or drop not in people or drop not in row["players"] \
                or keep not in other["players"]:
            continue  # absent, or merged by an earlier run
        k, d = people[keep], people[drop]
        k["sources"] = list(k["sources"]) + [u for u in list(t["sources"]) + list(d["sources"]) if u not in k["sources"]]
        k["notes"] = (k.get("notes", "") + f" SQGAP-APPLY-B: same man as {drop} (same name, same birth {k['born']}), who stood in the "
                      f"{t['club']} squad while this record stood in the {t['other']} squad: {t['note']} The record {drop} is merged "
                      f"into this one. {d.get('notes', '')}").strip()
        other["players"] = [m for m in other["players"] if m != keep]
        for key in ("positions", "ratings"):
            (other.get(key) or {}).pop(keep, None)
            v = (row.get(key) or {}).pop(drop, None)
            if v is not None:
                row[key][keep] = v
        row["players"][row["players"].index(drop)] = keep
        people.pop(drop)
        in_squads.pop(drop, None)
        in_squads[keep] = t["club"]
        for tg, pid in list(by_tag.items()):
            if pid == drop:
                by_tag[tg] = keep
        drows.append({"keep": keep, "drop": drop, "confidence": "certain", "sources": list(t["sources"]), "applied": True,
                      "notes": f"SQGAP-APPLY-B: same man in two {SEASON} squads ({t['other']}, {t['club']}); {t['note']}"})
        filler = _refill_one(staging, people, other, t["other"], taken, clubs)
        in_squads[filler] = t["other"]
        rep.setdefault("twins", []).append((t["other"], keep, drop, filler))


# FIX-DATA-REDS (D31): a BRIT-16 man whose namesake (test_squad_namesakes' rule: one surname, one name or a nickname pair,
# Jim/James, Willie/William) already stands in his club's squad as a line-up record (no sourced birth) is that man: the
# research row folds into the line-up record (his id kept: the pack's `-u`, by the rename log), never a second record.
def _sourced_birth(p: dict):
    if p.get("generated") is True or p.get("confidence") in ("placeholder", "generated"):
        return None
    return p["born"] if _FULL.match(str(p.get("born"))) else None


def brit_namesakes(first: str, last: str, born, row: dict, people: dict, skip: str = None) -> list:
    """The non-generated men of the squad `row` the BRIT-16 man (first, last, born) is a namesake of and whose sourced birth
    does not differ from his (two differing sourced births are two men, as the squad-namesake guard reads them)."""
    out = []
    for m in row["players"]:
        p = people.get(m)
        if m == skip or not p or p.get("generated") is True or not names.same_name((first, last), (p["firstName"], p["lastName"])):
            continue
        b = _sourced_birth(p)
        if b and _FULL.match(str(born or "")) and b != born:
            continue
        out.append(m)
    return out


def _fold_brit(keep: dict, born, conf: str, sources: list, note: str, tags: list) -> None:
    """The research man's birth, confidence and sources go to the kept line-up record; his tag too (a re-run finds it applied)."""
    if not _sourced_birth(keep) and _FULL.match(str(born or "")):
        keep["born"], keep["confidence"] = born, conf
    keep["sources"] = [u for u in sources if u not in keep["sources"]] + list(keep["sources"])
    keep["notes"] = (keep.get("notes", "") + " " + note + "".join(" " + t for t in tags if t not in keep.get("notes", ""))).strip()


def apply_brit_namesakes(staging: Path, people: dict, rows: dict, in_squads: dict, by_tag: dict, drows: list, rep: dict,
                         taken: set, clubs: dict, allow: list) -> None:
    """A BRIT-16 man added beside his own line-up record (one man twice, the guard's nickname pair) merges into that record:
    applied dedupe row (the pack aliases the BRIT id, number kept), the freed slot refilled by one generated filler."""
    for club, row in rows.items():
        for drop in list(row["players"]):
            d = people.get(drop)
            if not d or "(BRIT-16)" not in (d.get("notes") or "") or d.get("generated") is True:
                continue
            cands = [m for m in brit_namesakes(d["firstName"], d["lastName"], d.get("born"), row, people, skip=drop)
                     if not _sourced_birth(people[m]) and not any({m, drop} == set(x["ids"]) for x in allow)]
            if len(cands) != 1:
                continue
            keep = cands[0]
            k = people[keep]
            pos = row.setdefault("positions", {})
            if drop in pos and keep not in pos:
                pos[keep] = pos[drop]
            note = (f"FIX-DATA-REDS: same man as the BRIT-16 record {drop} ({d['firstName']} {d['lastName']}, born {d.get('born')}, "
                    f"{club} in 1965-66 on his own article), merged into this line-up record; birth, confidence and source from it.")
            _fold_brit(k, d.get("born"), d.get("confidence", "unverified"), d["sources"], note, re.findall(r"\{SQ6566 [^}]+\}", d.get("notes") or ""))
            row["players"] = [m for m in row["players"] if m != drop]
            for key in ("positions", "ratings"):
                (row.get(key) or {}).pop(drop, None)
            people.pop(drop)
            in_squads.pop(drop, None)
            for tg, pid in list(by_tag.items()):
                if pid == drop:
                    by_tag[tg] = keep
            drows.append({"keep": keep, "drop": drop, "confidence": "certain", "sources": list(d["sources"])[:2], "applied": True,
                          "notes": f"FIX-DATA-REDS: one man twice in the {club} squad of {SEASON} under a nickname pair "
                                   f"({k['firstName']} / {d['firstName']} {d['lastName']}): the BRIT-16 record folds into the line-up record."})
            filler = _refill_one(staging, people, row, club, taken, clubs)
            in_squads[filler] = club
            rep.setdefault("twins", []).append((club, keep, drop, filler))


def _note_second_club(ex: dict, club: str, start: str, r: dict, tag: str) -> None:
    """SQGAP-APPLY: a staged man the research also finds at a second club in 1965-66 stays at the club whose squad he stands in
    (the start-date club; no dated move printed, so no anchor); the second club and the source join his note once."""
    if tag in (ex.get("notes") or ""):
        return
    extra = f" ({r['note']})" if r["note"] else ""
    ex["notes"] = (ex.get("notes", "") + f" SQGAP-APPLY: {r['batch']} also finds him in the {club} line-ups of 1965-66{extra}; "
                   f"he starts the season at {start} (the staged squad), no dated move is printed, so no anchor. {tag}").strip()


# SQGAP-APPLY: a staged man the research puts at another club for the whole season. He leaves `from` (its freed slot refilled
# by one generated filler banded by the club's strength percentile, as the twins) and the research row then links him at `to`.
RESEATS = (
    {"man": "george-kerr-1943", "from": "bury", "to": "barnsley",
     "note": "RB3-SQGAP3/4: he plays for Barnsley on 8 Jan and 10 May 1966 (Wrexham AFC Archive match ids 3166, 1442; the last "
             "league week); Neil Brown lists Barnsley 1961-66; the move to Bury was in summer 1966 (date not found). The BRIT-16 "
             "row put him at Bury from the Wikipedia infobox's season label: at Barnsley all of 1965-66."},
)


def apply_reseats(staging: Path, people: dict, rows: dict, in_squads: dict, rep: dict, taken: set, clubs: dict) -> None:
    for m in RESEATS:
        man, row = m["man"], rows.get(m["from"])
        if man not in people or row is None or man not in row["players"]:
            continue  # absent, or reseated by an earlier run
        row["players"] = [x for x in row["players"] if x != man]
        for key in ("positions", "ratings"):
            (row.get(key) or {}).pop(man, None)
        in_squads.pop(man, None)
        ex = people[man]
        ex["notes"] = (ex.get("notes", "") + f" SQGAP-APPLY: {m['note']}").strip()
        filler = _refill_one(staging, people, row, m["from"], taken, clubs)
        in_squads[filler] = m["from"]
        rep.setdefault("reseats", []).append((man, m["from"], m["to"], filler))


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
    wd_rows = st_read(proposed / "dedupe.json") if (proposed / "dedupe.json").exists() else []
    apply_twins(staging, people, rows, in_squads, by_tag, wd_rows, rep, taken, clubs)
    apply_cross_twins(staging, people, rows, in_squads, by_tag, wd_rows, rep, taken, clubs)
    allow_path = HERE / "squad_namesakes_allow.json"
    allow_doc = st_read(allow_path) if allow_path.exists() else {}
    allow = list(allow_doc.get("pairs", [])) + list(allow_doc.get("pending", []))
    apply_brit_namesakes(staging, people, rows, in_squads, by_tag, wd_rows, rep, taken, clubs, allow)
    placed = {}  # (first word, surname) of a man added or linked -> club (the same man never joins two clubs)
    for tg, pid in by_tag.items():
        c, _, printed = tg[len("{SQ6566 "):-1].partition(" ")
        if in_squads.get(pid) == c:
            placed[(fa._plain(printed.split()[0]), fa._plain(printed.split()[-1]))] = c

    def sourced(row):
        return sum(1 for m in row["players"] if m in people and people[m].get("generated") is not True)

    def real(row):  # a man with a sourced full birth date (a line-up record, born 1865, is not one)
        return sum(1 for m in row["players"] if m in people and people[m].get("generated") is not True
                   and _FULL.match(str(people[m].get("born"))) and people[m].get("confidence") not in ("placeholder", "generated"))

    dpath = proposed / "dedupe.json"  # wd_rows: the applied merge rows the twins, upgrades and movers add (the pack build writes the aliases)
    rep["near"], rep["upgraded"], rep["movers"] = [], [], []
    real0 = {c: real(rw) for c, rw in rows.items()}
    apply_movers(staging, people, rows, in_squads, wd, wd_rows, rep, taken)
    apply_reseats(staging, people, rows, in_squads, rep, taken, clubs)
    plist = proposals(proposed)
    rep["held"].extend(skipped)
    for r in plist:
        club = r["club"]
        row = rows.get(club)
        if row is None:
            rep["held"].append((club, r["printed"], "club has no 1965-66 squad"))
            continue
        cs = rep["clubs"].setdefault(club, {"added": 0, "linked": 0, "retired": 0, "held": 0, "upgraded": 0, "before": sourced(row),
                                            "after": None, "real_before": real0[club], "real_after": None})

        def hold(why):
            cs["held"] += 1
            rep["held"].append((club, r["printed"], why))

        tag = _tag(club, r["printed"])
        if tag in by_tag and (by_tag[tag] in row["players"] or by_tag[tag] in in_squads):  # a mover stands at his selling club now
            # applied by an earlier run, unless the tagged record is still a line-up record an ENG65D file now upgrades
            if not (r["batch"] in ENG_BATCHES and by_tag[tag] in people and _is_lineup(people[by_tag[tag]])):
                continue
        key = (fa._plain(r["printed"].split()[0]), fa._plain(r["printed"].split()[-1]))
        brit = r["batch"] in BRIT_BATCHES
        if brit:  # BRIT-16 rows carry a full birth date: only a same-surname man with the SAME date at another club blocks (not the bare name)
            last_ = fa._plain(r["printed"].split()[-1])
            other = [m for m, c_ in in_squads.items() if c_ != club and m in people and people[m].get("born") == r["born"]
                     and last_ in [fa._plain(t) for t in people[m].get("lastName", "").split()]]
            if other and not r["person_id"]:
                if r["batch"] == "RB3-SQGAP":  # SQGAP-APPLY-B: Ron Barnes (Torquay, Peterborough): one man, the second club noted
                    _note_second_club(people[other[0]], club, in_squads[other[0]], r, tag)
                hold(f"the same man ({other[0]}, same birth date) already stands in the squad of {in_squads[other[0]]}")
                continue
            # FIX-DATA-REDS: a namesake already in the club's squad (Willie / William Whigham) is this man, never a second record
            nk = brit_namesakes(r["first"], r["last"], r["born"], row, people)
            if len(nk) > 1:
                hold(f"near-miss: {len(nk)} namesakes in the club's squad ({', '.join(nk)}), not added")
                rep["near"].append((club, r["printed"], nk))
                continue
            if nk:
                k = people[nk[0]]
                if all(u in k["sources"] for u in r["sources"]):
                    continue  # folded by an earlier run
                _fold_brit(k, r["born"], "unverified", list(r["sources"]),
                           f"FIX-DATA-REDS: the BRIT-16 row '{r['printed']}' (born {r['born']}, {club} in 1965-66) is this man "
                           f"(a namesake of the squad, the squad-namesake rule): folded in, no second record.", [tag])
                by_tag[tag] = nk[0]
                slot, _band = slot_band(r["position"])
                if slot and nk[0] not in row.setdefault("positions", {}):
                    row["positions"][nk[0]] = {"position": slot, "source": r["sources"][-1] if r["sources"] else "placeholder"}
                placed[key] = club
                cs["linked"] += 1
                rep["linked"].append((club, r["printed"], nk[0]))
                continue
        elif key in placed and placed[key] != club:
            hold(f"the same name is already placed at {placed[key]} (his earlier line-up): not kept at two clubs")
            continue
        slot, band = slot_band(r["position"])
        link, why_link = None, None
        arow = {"printed": r["printed"], "birth_date": r["born"], "birth_dates_seen": r["seen"]}
        if r["batch"] in ENG_BATCHES and (_FULL.match(str(r["born"] or "")) or (r["batch"] != "RP-ENG65D1" and r["seen"])):
            # ENG65D1 rule A: a line-up record of the club's squad names the same man: UPGRADE it, never add a second record
            same = [m for m in row["players"] if people.get(m) and people[m].get("generated") is not True and _name_hit(r["printed"], people[m])]
            if r["batch"] != "RP-ENG65D1" and _FULL.match(str(r["born"] or "")):  # ENG65D2: a nickname form (Jim/Jimmy) with the same surname and the same full date is a second candidate
                last = fa._plain(r["printed"].split()[-1])
                same += [m for m in row["players"] if m not in same and people.get(m) and people[m].get("generated") is not True
                         and last in [fa._plain(t) for t in people[m].get("lastName", "").split()] and people[m].get("born") == r["born"]]
            lineups = [m for m in same if _is_lineup(people[m])]
            if r["batch"] != "RP-ENG65D1" and len(same) > 1:
                hold(f"near-miss: {len(same)} same-man candidates at the club ({', '.join(same)}), none upgraded")
                rep["near"].append((club, r["printed"], same))
                continue
            if len(lineups) > 1:
                hold(f"near-miss: {len(lineups)} same-name line-up records at the club ({', '.join(lineups)}), not upgraded")
                rep["near"].append((club, r["printed"], lineups))
                continue
            if lineups and len(same) > 1:
                hold(f"near-miss: a line-up record ({lineups[0]}) and another same-name man at the club ({', '.join(m for m in same if m != lineups[0])}), not upgraded")
                rep["near"].append((club, r["printed"], same))
                continue
            if lineups and not _FULL.match(str(r["born"] or "")):  # two birth dates seen: enrich, keep the placeholder birth
                if _enrich(r, lineups[0], people, rows):
                    rep["upgraded"].append((club, r["printed"], lineups[0], lineups[0]))
                    cs["upgraded"] += 1
                    rep["enriched"] = rep.get("enriched", 0) + 1
                placed[key] = club
                continue
            if lineups:
                new = _upgrade(r, lineups[0], people, rows, taken, rep, wd_rows, key)
                for t_, p_ in list(by_tag.items()):  # a later file's same-man entry finds the renamed record by its tag
                    if p_ == lineups[0]:
                        by_tag[t_] = new
                in_squads.pop(lineups[0], None)
                in_squads[new] = club
                placed[key] = club
                cs["upgraded"] += 1
                continue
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
                if r["batch"] == "RB3-SQGAP":
                    _note_second_club(ex, club, in_squads[pid_ex], r, tag)
                hold(f"linked record {pid_ex} stands in the squad of {in_squads[pid_ex]}")
                rep["overlaps"].append((club, r["printed"], pid_ex, "in another squad"))
                continue
            if r["namesake_of"] and pid_ex in r["namesake_of"]:
                # SQGAP-APPLY: the research names him the same man under a variant name (Peter Hauser, the staged manager
                # placeholder): the record keeps its id and takes the research birth, confidence and source
                _fold_brit(ex, r["born"], r["confidence"] or "unverified", list(r["sources"]),
                           f"SQGAP-APPLY: the {r['batch']} row '{r['printed']}' (born {r['born'] or 'not printed'}, {club} in 1965-66) "
                           f"is this man (namesake_of in the research): folded in, no second record.", [])
                link = pid_ex
            # BRIT-16: the research row names the staged man and the same full birth date is the same-man check (his notes need not name the club)
            elif not (_FULL.match(str(ex.get("born"))) and ex["born"] == r["born"]) \
                    or (cname.lower() not in str(ex.get("notes", "")).lower() and not brit) \
                    or ex.get("confidence") in ("placeholder", "generated"):
                hold(f"{pid_ex}: no same full sourced birth date with his club named in the record: not linked, not added")
                rep["overlaps"].append((club, r["printed"], pid_ex, "no club in record"))
                continue
            else:
                link = pid_ex
        fillers = [m for m in row["players"] if people.get(m, {}).get("generated") is True]
        if not fillers:
            if r["batch"] == "RB3-SQGAP":
                rep.setdefault("overflow", {}).setdefault(club, []).append(f"{r['printed']} ({r['born'] or 'birth not printed'})")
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
            if r["confidence"] == "verified" and ex.get("confidence") == "unverified" and ex.get("born") == r["born"]:
                ex["confidence"] = "verified"  # SQGAP-APPLY: a second read agrees on club and birth
            if r["note"] and r["batch"] == "RB3-SQGAP":
                ex["notes"] = (ex.get("notes", "") + f" SQGAP-APPLY move note: {r['note']}.").strip()
            ex["notes"] = (ex.get("notes", "") + f" {TAG}: his own article added ({r['batch']}): same name, same full birth date "
                           f"{r['born']}, article club {(clubs.get(club) or {}).get('name', club)} named in the record; joins the 1965-66 squad. {tag}").strip()
            cs["linked"] += 1
            rep["linked"].append((club, r["printed"], pid))
        else:
            if full:
                born, conf, stem_year = r["born"], r["confidence"] or "unverified", r["born"][:4]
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
            # SQGAP-APPLY-B: a research row's note is his 1965-66 move (Nicholson, Ross), not an unlinked overlap
            seen_note = (f" Move: {r['note']}." if r["batch"] == "RB3-SQGAP" else
                         f" Overlap, NOT linked: {r['note']}") if r["note"] else ""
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
    for c, men in sorted(rep.get("overflow", {}).items()):  # SQGAP-APPLY: real men past the squad cap, named on the squad row
        head = "SQGAP-APPLY overflow (squad cap reached, most-used men kept):"
        old = rows[c].get("notes", "")
        old = old[:old.index(head)].rstrip() if head in old else old
        rows[c]["notes"] = (old + f" {head} {'; '.join(men)}.").strip()
    for c, cs in rep["clubs"].items():
        cs["after"] = sourced(rows[c])
        cs["real_after"] = real(rows[c])
        if cs["added"] + cs["linked"] and TAG not in rows[c].get("notes", ""):
            rows[c]["notes"] = (rows[c].get("notes", "") + f" {TAG}: men found by RP-H07/H07b/H08/H08b replace generated fillers.").strip()
    if write and (rep["retired"] or rep["linked"] or rep["upgraded"] or rep["movers"] or rep.get("twins") or rep.get("reseats")):
        st.write(staging / "people.json", list(people.values()))  # SQGAP-APPLY: the file order kept (new men at the end), no re-sort
        st.write(sq_path, squads)
        st.write(wpath, wd)
        if rep["upgraded"] or rep["movers"] or rep.get("twins"):
            st.write(dpath, wd_rows)
            st.repoint_merged(staging)  # the replaced line-up ids in every other staged file too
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
    print(f"ENG65D1: {len(rep['upgraded'])} line-up records upgraded, {len(rep['movers'])} movers placed at their selling club, "
          f"{len(rep['near'])} near-misses")
    for c, p, o, n in rep["upgraded"]:
        print(f"  upgraded {c}: {p}: {o} -> {n}")
    for c, k, d, f in rep.get("twins", []):
        print(f"  twin {c}: {d} merged into {k}; slot refilled by the generated {f}")
    for man, a, b in rep["movers"]:
        print(f"  mover {man}: starts at {a}, joins {b}")
    for c, p, ids in rep["near"]:
        print(f"  near-miss {c}: {p}: {', '.join(ids)}")
    print(f"DEDUPE65: {len(dd['linked'])} same-man links, {len(dd['near'])} near-misses (python tools/data/dedupe_same_man.py lists them)")
    for c, p, w in rep["held"]:
        print(f"  held {c}: {p}: {w}")
    for c, cs in sorted(rep["clubs"].items()):
        print(f"  {c}: +{cs['added']} new, {cs['linked']} linked, -{cs['retired']} fillers, held {cs['held']}, real {cs['before']} -> {cs['after']} of 20, "
              f"upgraded {cs['upgraded']}, real-dated {cs['real_before']} -> {cs['real_after']}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
