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
  * a chairman: the sourced man of `chairmen_RP-17c.json` when that file exists, else generated.
Names come from `fill_squad.name_pool(country)` (the shared generator; no pool of its own). Generated values are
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
import staging as st  # noqa: E402

SEASON = "1965-66"
YEAR = 1965
OPENING = date(1965, 8, 21)
SEED = 1965
STAGING = fill_squad.STAGING
PROPOSED = STAGING / "proposed"
DIVISIONS = ("football-league-1965-66", "football-league-second-1965-66", "football-league-third-1965-66",
             "football-league-fourth-1965-66", "scottish-league-1965-66", "scottish-league-second-1965-66")
MANAGER_FILES = ("managers_RP-17a.json", "managers_RP-17b.json")
CHAIRMEN_FILE = "chairmen_RP-17c.json"
SETUP = "club_setup_START65-04.json"
TAG = "START65-04"
SOURCE = "tools/data/fill_start65_people.py START65-04 (generated placeholder, D30)"
NO_MANAGER_UNTIL_1966 = {"east-stirlingshire"}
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


def pick(rows: list):
    """(row or None, note or None) for one club's rows: the man in post on the opening day."""
    st_ = [(r, status(r)) for r in rows]
    yes = [r for r, s in st_ if s == "yes"]
    if yes:
        return yes[-1], None
    maybe = [r for r, s in st_ if s == "maybe"]
    if not maybe:
        return None, None
    if len(maybe) == 1:
        return maybe[0], None
    names = ", ".join(f"{r['nameAsPrinted']} ({r.get('from')} to {r.get('to')})" for r in maybe)
    return maybe[0], f"printed dates do not decide who was in post on 21 Aug 1965 ({names}); first row kept"


def _rows(proposed: Path, files) -> dict:
    out = {}
    for f in files:
        p = proposed / f
        if p.exists():
            for r in _read(p)["rows"]:
                if r.get("nameAsPrinted") and r.get("club"):
                    out.setdefault(r["club"], []).append(r)
    return out


def clubs_of(season_doc: dict) -> list:
    out = []
    for e in season_doc["editions"]:
        if e["id"] in DIVISIONS:
            out += e["participants"]
    return out


def split_name(printed: str) -> tuple:
    parts = printed.split()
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
    while True:
        pid = f"{fill_squad.slug(first)}-{fill_squad.slug(last)}-{born}"
        if pid not in taken:
            break
        born -= 1
    taken.add(pid)
    rec = {"id": pid, "firstName": first, "lastName": last, "born": str(born), "country": country,
           "confidence": "placeholder", "sources": sources, "notes": notes}
    if generated:
        rec["generated"] = True
    return rec


def _pool(country: str):
    """The shared generator's pool for the country; while it has none (names.json holds England only until RG-1b's
    per-country pools land) the England pool stands in. No pool is added here: a new per-country pool is picked up as is."""
    try:
        return fill_squad.name_pool(country)
    except SystemExit:
        return fill_squad.name_pool("england")


def _gen(rng, taken, pool, country, notes, age):
    firsts, lasts = pool
    while True:
        first, last = rng.choice(firsts), rng.choice(lasts)
        pid = f"{fill_squad.slug(first)}-{fill_squad.slug(last)}-{YEAR - age}"
        if pid not in taken:
            break
        age = rng.randint(age - 3, age + 3)
    return _person(taken, first, last, YEAR - age, country, notes, [SOURCE], True)


def build(staging: Path = STAGING, write: bool = True) -> dict:
    proposed = staging / "proposed"
    clubs = clubs_of(_read(staging / "seasons" / SEASON / "season.json"))
    cinfo = {c["id"]: c for f in (fill_squad.CORE / "clubs.json", staging / "clubs.json") if f.exists() for c in _read(f)}
    people = [p for p in _read(staging / "people.json") if TAG not in str(p.get("notes", ""))]
    taken = {p["id"] for p in people}
    core_people = fill_squad.CORE / "people.json"
    existing = list(people)
    if core_people.exists():
        core = _read(core_people)
        taken |= {p["id"] for p in core}
        existing += core
    mgr_rows, chair_rows = _rows(proposed, MANAGER_FILES), _rows(proposed, (CHAIRMEN_FILE,))
    pools = {}
    out = []
    for club in clubs:
        country = cinfo[club].get("country", "england")
        if country not in pools:
            pools[country] = _pool(country)
        pool = pools[country]
        rng = random.Random(f"fill_start65_people|{club}|{SEED}")
        entry = {"club": club, "country": country}
        for post, rows, ages in (("manager", mgr_rows.get(club, []), (36, 56)), ("chairman", chair_rows.get(club, []), (46, 70))):
            row, note = pick(rows) if rows else (None, None)
            title = "Manager" if post == "manager" else "Chairman"
            if row:
                first, last = split_name(row["nameAsPrinted"])
                rid = reusable(first, last, row.get("birthDate"), existing)
                src = {"kind": "sourced", "from": row.get("from"), "to": row.get("to"), "sources": list(row["source"]),
                       "confidence": row.get("confidence", "single-source")}
                if note:
                    src["ambiguity"] = note
                if rid:
                    pid = rid
                else:
                    born = YEAR - rng.randint(*ages)
                    p = _person(taken, first, last, born, country,
                                f"{title} of {club} at the 1965-66 start as printed by {row['source'][0]} ('{row['nameAsPrinted']}', "
                                f"{row.get('from')} to {row.get('to')}); new person by name as printed, never matched to an existing "
                                f"man on name + year ({TAG}). Birth year estimated {born}: placeholder (D30).", list(row["source"]), False)
                    people.append(p)
                    pid = p["id"]
            else:
                secretary = post == "manager" and club in NO_MANAGER_UNTIL_1966
                what = "secretary (the club had no manager until 1966; run by secretary and committee)" if secretary else title.lower()
                p = _gen(rng, taken, pool, country, f"Generated {what} of {club} {SEASON} ({TAG}, D30): not a real man; "
                         f"no sourced row covers the 1965 start. Name from the {country} pool; birth year estimated.", rng.randint(*ages))
                people.append(p)
                pid = p["id"]
                src = {"kind": "generated", "confidence": "placeholder", "sources": [SOURCE]}
                if secretary:
                    entry["managerPost"] = "secretary"
            entry[post] = pid
            entry[f"{post}Source"] = src
        entry.setdefault("managerPost", "manager")
        entry.update({"confidence": "placeholder", "generated": True, "sources": [SOURCE],
                      "notes": f"{TAG}: top post and chairman; generated ones are placeholders (D30)."})
        out.append(entry)
    if write:
        st.write(staging / "people.json", people)
        st.write(proposed / SETUP, out)
    return {r["club"]: r for r in out}


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--dry-run", action="store_true")
    res = build(write=not ap.parse_args(argv).dry_run)
    sm = sum(1 for r in res.values() if r["managerSource"]["kind"] == "sourced")
    sc = sum(1 for r in res.values() if r["chairmanSource"]["kind"] == "sourced")
    print(f"{len(res)} clubs: managers {sm} sourced, {len(res) - sm} generated; chairmen {sc} sourced, {len(res) - sc} generated")
    return 0


if __name__ == "__main__":
    sys.exit(main())
