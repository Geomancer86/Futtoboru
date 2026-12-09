"""START65-04 (START_1965, D30): a Manager and a chairman for every England + Scotland 1965-66 club.

    python tools/data/fill_start65_people.py [--dry-run]

Staging only. For each of the 129 clubs of the six 1965-66 English/Scottish divisions it writes, into
`proposed/club_setup_START65-04.json` and staging `people.json`:
  * the top post (titled Manager, MGR-10): the sourced man of `managers_RP-17a/b.json` in post on the opening day
    (21 Aug 1965), as a NEW person by name as printed with an estimated birth year. An existing person is reused ONLY on
    exact name + the same full birth date, never on name + year. Where two rows overlap the start, the printed dates decide
    only when they do (a full date or a month fixes the day); else the first row is kept and the ambiguity noted.
    A club with no covering row (East Stirlingshire had no manager until 1966) gets a generated man; East Stirlingshire's
    is labelled the secretary/committee post, not a manager.
  * a chairman: the sourced man of the `chairmen_*.json` files (RP-17c/d/e...) in post on the opening day, else
    generated. A row whose `person` id is already staged (or in core) is that man; otherwise a new person by name as printed.
Names: `name_pool.draw` on the country pool by birth decade, seeded by (club, post, season, seed) only. Generated values are
`placeholder` (D30). Deterministic; people made by an earlier run are dropped and rebuilt, so a second run changes nothing.
"""
from __future__ import annotations

import argparse
import calendar
import json
import random
import re
import sys
from datetime import date
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import fill_squad  # noqa: E402
import name_pool as names  # noqa: E402
import staging as st  # noqa: E402

SEASON = "1965-66"
YEAR = 1965
OPENING = date(1965, 8, 21)
SEED = 1965
STAGING = fill_squad.STAGING
PROPOSED = STAGING / "proposed"
DIVISIONS = ("football-league-1965-66", "football-league-second-1965-66", "football-league-third-1965-66",
             "football-league-fourth-1965-66", "scottish-league-1965-66", "scottish-league-second-1965-66")
MANAGER_FILES = ("managers_RP-17a.json", "managers_RP-17b.json", "managers_1965_66_RP-SCOT65.json")
# SCOT65-DATA: a row of these files sets a manager ONLY where its printed years cover the whole 1965-66 season (status
# "yes" on the opening day); a part-year row (1965-66 only, a year that ends or starts in 1965) and its rival stay
# unset and are recorded on the generated placeholder (`heldBackRows`)
FULL_COVER_FILES = ("managers_1965_66_RP-SCOT65.json",)
CHAIRMEN_GLOB = "chairmen_*.json"
SETUP = "club_setup_START65-04.json"
TAG = "START65-04"
SOURCE = "tools/data/fill_start65_people.py START65-04 (generated placeholder, D30)"
# clubs whose sources say no manager was appointed: the top post is the secretary (staging `managerPost`: "secretary");
# the pack still holds a generated placeholder man in the post (the model has no manager-less club field)
# CLUB-NOMGR-b: the day a club's board appoints a manager, where the sources give one (placeholder, D30: only the year is printed)
NO_MANAGER_UNTIL = {"east-stirlingshire": "1966-01-01"}
NO_MANAGER = {"east-stirlingshire": "the club had no manager until 1966",
              "queens-park": "the club appointed no head coach until 1975-76"}
# SCOT65-DATA: two different men printed in post around the start, none decided (MGR-DECIDED): the post stays a generated
# placeholder and every row is recorded on it (`heldBackRows`)
UNSET_MANAGERS = {"albion-rovers": "Willie Telfer 1962-65 and Bobby Flavell 1965-66 are both printed at 1965",
                  "third-lanark": "Bobby Evans 1964-65 does not cover 1965-66 and Bill Hiddleston 1965-66 has no printed start day",
                  "queen-of-the-south": "Bobby Shearer 1965-66 (part-year): no start month printed, so not shown in post on 21 Aug 1965"}
# SCOT65-DATA: a chairman row kept as a NOTE only (no term printed, he is also the manager): club -> why
NOTE_ONLY_CHAIRMEN = {"third-lanark": "Bill Hiddleston is called club chairman in the 1960s but no term is printed (RP-SCOT65)"}
MONTHS = {m.lower(): i for i, m in enumerate(calendar.month_name) if m}


def _read(p: Path):
    return json.loads(p.read_text(encoding="utf-8"))


def parse_range(text):
    """A printed date as the (earliest, latest) day it can mean: a full date is one day, a month and year the month,
    a bare year the year; None when nothing parses."""
    t = str(text or "").strip().lower()
    m = re.fullmatch(r"(\d{1,2}) ([a-z]+) (\d{4})", t)
    if m and m.group(2) in MONTHS:
        d = date(int(m.group(3)), MONTHS[m.group(2)], int(m.group(1)))
        return d, d
    m = re.fullmatch(r"([a-z]+) (\d{4})", t)
    if m and m.group(1) in MONTHS:
        y, mo = int(m.group(2)), MONTHS[m.group(1)]
        return date(y, mo, 1), date(y, mo, calendar.monthrange(y, mo)[1])
    m = re.fullmatch(r"(\d{4})-(\d\d)-(\d\d)", t)
    if m:
        d = date(int(m.group(1)), int(m.group(2)), int(m.group(3)))
        return d, d
    m = re.fullmatch(r"(\d{4})-(\d\d)", t)
    if m:
        y, mo = int(m.group(1)), int(m.group(2))
        return date(y, mo, 1), date(y, mo, calendar.monthrange(y, mo)[1])
    m = re.fullmatch(r"(\d{4})", t)
    if m:
        y = int(m.group(1))
        return date(y, 1, 1), date(y, 12, 31)
    return None


def status(row: dict, day: date = OPENING) -> str:
    """'yes' (the printed dates prove he is in post on `day`), 'no' (they prove he is not) or 'maybe'."""
    f, t = parse_range(row.get("from")), parse_range(row.get("to"))
    if f is None:
        return "maybe"
    if f[0] > day or (t is not None and t[1] < day):
        return "no"
    if f[1] <= day and (t is None or t[0] >= day):
        return "yes"
    return "maybe"


# H06-DATA: the PM's explicit decisions between two chairman rows that both prove a man in post (no general rule):
# club id -> the chosen man as printed in his row (`name`) and why. Any other two-row conflict sets NEITHER man.
DECIDED_CHAIRMEN = {
    "everton": {"name": "E. Holland Hughes",
                "reason": "dated contemporary Liverpool Echo report (July 1965) + toffeeweb's chairmen list agree; "
                          "the 1961-73 span is coarse"},
}

# MGR-DECIDED: the same for managers (club id -> {"name": as printed, "reason"}). EMPTY: any club with two different men
# proven in post on the opening day and no entry here keeps its generated placeholder and records both rows.
DECIDED_MANAGERS = {}


def conflicting(rows: list) -> list:
    """The rows that each prove a man in post on the opening day: two or more DIFFERENT men are a conflict (two
    sources printing the same man, Fulham's Trinder, are not)."""
    yes = [r for r in rows if status(r) == "yes"]
    return yes if len({printed(r) for r in yes}) > 1 else yes[:1]


def pick(rows: list, club: str = None, chairman: bool = False):
    """(row or None, note or None) for one club's rows: the man in post on the opening day. Two rows
    that both prove it are a conflict: only DECIDED_CHAIRMEN / DECIDED_MANAGERS pick one, else None (the generated placeholder stays)."""
    st_ = [(r, status(r)) for r in rows]
    yes = [r for r, s in st_ if s == "yes"]
    if len(conflicting(rows)) > 1:
        d = (DECIDED_CHAIRMEN if chairman else DECIDED_MANAGERS).get(club)
        chosen = [r for r in yes if d and printed(r) == d["name"]]
        return (chosen[0], None) if chosen else (None, None)
    if yes:
        return yes[-1], None
    maybe = [r for r, s in st_ if s == "maybe"]
    if not maybe:
        return None, None
    if len(maybe) == 1:
        return maybe[0], None
    names = ", ".join(f"{printed(r)} ({r.get('from')} to {r.get('to')})" for r in maybe)
    return maybe[0], f"printed dates do not decide who was in post on 21 Aug 1965 ({names}); first row kept"


def printed(row: dict) -> str:
    """The name as printed: managers files say `nameAsPrinted`, chairmen files (RP-17c/d/e) say `name`."""
    return row.get("nameAsPrinted") or row.get("name") or ""


def chairmen_files(proposed: Path) -> tuple:
    return tuple(sorted(p.name for p in proposed.glob(CHAIRMEN_GLOB)))


def _rows(proposed: Path, files, role=None) -> dict:
    """Rows by club; with `role`, a row printing another role (RP-17c's presidente/missed-manager rows) is skipped."""
    out = {}
    for f in files:
        p = proposed / f
        if p.exists():
            for r in _read(p)["rows"]:
                if role and r.get("role", role) != role:
                    continue
                if printed(r) and r.get("club"):
                    out.setdefault(r["club"], []).append(r)
                    if f in FULL_COVER_FILES:
                        r["_fullCoverOnly"] = True
    return out


def clubs_of(season_doc: dict) -> list:
    out = []
    for e in season_doc["editions"]:
        if e["id"] in DIVISIONS:
            out += e["participants"]
    return out


def split_name(printed: str) -> tuple:
    parts = printed.split()
    if len(parts) > 2 and parts[0] in ("Mr", "Mr."):  # H06-DATA: "Mr G. Taylor" is G. Taylor
        parts = parts[1:]
    if len(parts) > 2 and parts[-1].lower() in ("jnr", "jnr.", "jr", "jr.", "snr", "snr."):  # "Albert Alexander jnr": the surname keeps it
        return " ".join(parts[:-2]), " ".join(parts[-2:])
    return " ".join(parts[:-1]), parts[-1]


def _full_date(s):
    return bool(re.fullmatch(r"\d{4}-\d\d-\d\d", str(s or "")))


def reusable(first: str, last: str, birth, existing: list):
    """An existing person id only on exact name + the same full birth date (never name + year)."""
    if not _full_date(birth):
        return None
    for p in existing:
        if p.get("firstName") == first and p.get("lastName") == last and p.get("born") == birth:
            return p["id"]
    return None


def _person(taken: set, first: str, last: str, born: int, country: str, notes: str, sources: list, generated: bool) -> dict:
    base = f"{fill_squad.slug(first)}-{fill_squad.slug(last)}-{born}"
    pid, n = base, 1
    while pid in taken:
        n += 1
        pid = f"{base}-{n}"
    taken.add(pid)
    rec = {"id": pid, "firstName": first, "lastName": last, "born": str(born), "country": country,
           "confidence": "placeholder", "sources": sources, "notes": notes}
    if generated:
        rec["generated"] = True
    return rec


def _gen(rng, taken, pool, country, notes, age):
    """A generated man: name and age depend only on `rng` (seeded by club, post, season, seed) and the pool for the
    birth decade, never on who else is in people.json. Only an id clash with another person appends `-<n>` to the id."""
    born = YEAR - age
    first, last = names.draw(pool, born, rng)
    return _person(taken, first, last, born, country, notes, [SOURCE], True)


def build(staging: Path = STAGING, write: bool = True) -> dict:
    proposed = staging / "proposed"
    clubs = clubs_of(_read(staging / "seasons" / SEASON / "season.json"))
    cinfo = {c["id"]: c for f in (fill_squad.CORE / "clubs.json", staging / "clubs.json") if f.exists() for c in _read(f)}
    staged = _read(staging / "people.json")
    people = [p for p in staged if TAG not in str(p.get("notes", ""))]
    # stable ids: a generated man already standing in a post keeps it on a rerun, even when the name pools have moved
    # since (new sourced names re-weight the draw); only a post with no earlier generated man draws a new one
    prev_people = {p["id"]: p for p in staged if TAG in str(p.get("notes", "")) and p.get("generated") is True}
    prev_setup = {r["club"]: r for r in _read(proposed / SETUP)} if (proposed / SETUP).exists() else {}
    taken = {p["id"] for p in people}
    core_people = fill_squad.CORE / "people.json"
    existing = list(people)
    if core_people.exists():
        core = _read(core_people)
        taken |= {p["id"] for p in core}
        existing += core
    mgr_rows, chair_rows = _rows(proposed, MANAGER_FILES), _rows(proposed, chairmen_files(proposed), "chairman")
    held = {}  # SCOT65-DATA: part-year rows of a full-cover file, kept out of the pick and recorded on the placeholder
    for club, rs in mgr_rows.items():
        held[club] = [r for r in rs if r.pop("_fullCoverOnly", False) and status(r) != "yes"]
        mgr_rows[club] = [r for r in rs if r not in held[club]]
    for club in UNSET_MANAGERS:
        held[club] = held.get(club, []) + mgr_rows.pop(club, [])
    for club in NOTE_ONLY_CHAIRMEN:
        chair_rows.pop(club, None)
    pools = {}
    out = []
    for club in clubs:
        country = cinfo[club].get("country", "england")
        if country not in pools:
            pools[country] = names.load(country)
        pool = pools[country]
        entry = {"club": club, "country": country}
        for post, rows, ages in (("manager", mgr_rows.get(club, []), (36, 56)), ("chairman", chair_rows.get(club, []), (46, 70))):
            rng = random.Random(f"fill_start65_people|{club}|{post}|{SEASON}|{SEED}")
            row, note = pick(rows, club, post == "chairman") if rows else (None, None)
            title = "Manager" if post == "manager" else "Chairman"
            if row:
                first, last = split_name(printed(row))
                # a row naming a staged person id (RP-17d/e chairmen) is that man; else exact name + full birth date only
                rid = row.get("person") if row.get("person") in {e["id"] for e in existing} else None
                rid = rid or reusable(first, last, row.get("birthDate"), existing)
                src = {"kind": "sourced", "from": row.get("from"), "to": row.get("to"), "sources": list(row["source"]),
                       "confidence": row.get("confidence", "single-source")}
                if note:
                    src["ambiguity"] = note
                decided = DECIDED_CHAIRMEN if post == "chairman" else DECIDED_MANAGERS
                if club in decided and len(conflicting(rows)) > 1:
                    src["decided"] = decided[club]["reason"]
                    src["conflictRows"] = [{"name": printed(r), "from": r.get("from"), "to": r.get("to"), "sources": list(r["source"])}
                                           for r in conflicting(rows) if printed(r) != printed(row)]
                if row.get("caveat"):  # H06-DATA: the researcher's or PM's caveat on the row (unverified, a conflict, ...)
                    src["caveat"] = row["caveat"]
                if not row.get("from") and not row.get("to"):  # H06-DATA: tied to the season by the club's own article
                    src["termNote"] = "term not printed; named in the 1965-66 season article"
                if rid:
                    pid = rid
                else:
                    born = YEAR - rng.randint(*ages)
                    p = _person(taken, first, last, born, country,
                                f"{title} of {club} at the 1965-66 start as printed by {row['source'][0]} ('{printed(row)}', "
                                f"{(row.get('from') or '') + ' to ' + (row.get('to') or '') if (row.get('from') or row.get('to')) else 'term not printed'}); new person by name as printed, never matched to an existing "
                                f"man on name + year ({TAG}). Birth year estimated {born}: placeholder (D30).", list(row["source"]), False)
                    people.append(p)
                    pid = p["id"]
            else:
                secretary = post == "manager" and club in NO_MANAGER
                what = f"secretary ({NO_MANAGER[club]}; run by secretary and committee)" if secretary else title.lower()
                prev = prev_setup.get(club, {})
                kept = prev_people.get(prev.get(post)) if prev.get(f"{post}Source", {}).get("kind") == "generated" else None
                if kept is not None and kept["id"] not in taken:
                    taken.add(kept["id"])
                    p = kept
                else:
                    p = _gen(rng, taken, pool, country, f"Generated {what} of {club} {SEASON} ({TAG}, D30): not a real man; "
                             f"no sourced row covers the 1965 start. Name from the {country} pool; birth year estimated.", rng.randint(*ages))
                people.append(p)
                pid = p["id"]
                src = {"kind": "generated", "confidence": "placeholder", "sources": [SOURCE]}
                # H06-DATA: a sourced chairman who took over AFTER the start (Derby: Longson, 3 Dec 1965) is a person of the
                # pack for the club's staff anchor (staff/anchors.json); he is nobody's chairman at the start
                later = sorted((r for r in rows if status(r) == "no" and (parse_range(r.get("from")) or (date.min,))[0] > OPENING),
                               key=lambda r: parse_range(r["from"])[0])
                if post == "chairman" and later:
                    r2 = later[0]
                    f2, l2 = split_name(printed(r2))
                    rid2 = r2.get("person") if r2.get("person") in {e["id"] for e in existing} else reusable(f2, l2, r2.get("birthDate"), existing)
                    if not rid2:
                        born2 = YEAR - random.Random(f"fill_start65_people|{club}|later|{SEASON}|{SEED}").randint(*ages)
                        people.append(_person(taken, f2, l2, born2, country,
                                              f"Chairman of {club} from {r2.get('from')} as printed by {r2['source'][0]} ('{printed(r2)}'); "
                                              f"a new person by name as printed, never matched on name + year; not the chairman at the 1965-66 "
                                              f"start (the club's staff anchor puts him in on that day). Birth year estimated {born2}: "
                                              f"placeholder (D30) ({TAG}).", list(r2["source"]), False))
                    src["laterChairman"] = {"from": r2.get("from"), "name": printed(r2), "sources": list(r2["source"])}
                if len(conflicting(rows)) > 1:  # both rows recorded, neither man set
                    src["conflict"] = [{"name": printed(r), "from": r.get("from"), "to": r.get("to"), "sources": list(r["source"])}
                                       for r in conflicting(rows)]
                if secretary:
                    entry["managerPost"] = "secretary"
                    src["noManager"] = NO_MANAGER[club]
                    if club in NO_MANAGER_UNTIL:
                        entry["managerPostUntil"] = NO_MANAGER_UNTIL[club]
                        src["noManagerUntil"] = (f"placeholder date (D30): the source says only the year ({NO_MANAGER[club]}); "
                                                 "the board appoints a manager on this day")
                if post == "manager" and held.get(club):  # SCOT65-DATA: printed, but not covering the whole season
                    rows_held = {(printed(r), r.get("from"), r.get("to")): r for r in held[club]}.values()
                    src["heldBackRows"] = [{"name": printed(r), "from": r.get("from"), "to": r.get("to"), "sources": list(r["source"])}
                                           for r in rows_held]
                    if club in UNSET_MANAGERS:
                        src["unset"] = UNSET_MANAGERS[club]
                if post == "chairman" and club in NOTE_ONLY_CHAIRMEN:
                    src["note"] = NOTE_ONLY_CHAIRMEN[club]
            entry[post] = pid
            entry[f"{post}Source"] = src
        entry.setdefault("managerPost", "manager")
        entry.update({"confidence": "placeholder", "generated": True, "sources": [SOURCE],
                      "notes": f"{TAG}: top post and chairman; generated ones are placeholders (D30)."})
        out.append(entry)
    if write:
        st.write_people(staging / "people.json", people)
        st.write(proposed / SETUP, out)
    return {r["club"]: r for r in out}


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--dry-run", action="store_true")
    res = build(write=not ap.parse_args(argv).dry_run)
    sm = sum(1 for r in res.values() if r["managerSource"]["kind"] == "sourced")
    sc = sum(1 for r in res.values() if r["chairmanSource"]["kind"] == "sourced")
    print(f"{len(res)} clubs: managers {sm} sourced, {len(res) - sm} generated; chairmen {sc} sourced, {len(res) - sc} generated")
    for club, r in res.items():
        for post in ("manager", "chairman"):
            c = r[f"{post}Source"].get("conflict")
            if c:
                print(f"CONFLICT ({post} left unset, placeholder stays): {club}: " + " | ".join(f"{x['name']} {x['from']}-{x['to']}" for x in c))
    return 0


if __name__ == "__main__":
    sys.exit(main())
