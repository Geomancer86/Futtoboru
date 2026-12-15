"""ARG65-03 (START_1965, D30/D73): people, grounds and money for every Argentine 1965 club (Primera A, B, C, D).

    python tools/data/fill_arg65_people.py [--dry-run]

Staging only; reads `proposed/club_strength_1965.json` (strength band), `proposed/managers_RP-17a.json` and `_17b.json`
(Argentine director tecnico rows) and the 1965 editions of `seasons/1965/season.json`. For each of the 80 clubs it writes:
  * a director tecnico: the sourced man of RP-17a/b whose printed years cover 1965 (person by name as printed, a NEW
    person record with an estimated birth year, never matched to an existing person on name + year); else a generated man;
  * a comision directiva president: generated from the game's Argentine pool (core/names, RG-1b), then swapped by
    `apply_presidents` (PR-01a) for the real man of a staged `chairmen_*.json` `presidente` row whose printed years cover 1965;
  * a ground (generated, capacity + floodlight flag by band; `grounds.json` and the squad row's `ground`);
  * money in m$n (`ars-mn`): opening balance, annual wage bill and socio count by band, in `proposed/club_setup_ARG65-03.json`.
Every generated value is `placeholder` (D30) with a source tag. A man sourced for 1966 only is no evidence for 1965 (as in
ARG65-02). The 1920s pay anchor of economy_R-ARG-GOLD is not extrapolated to 1965. Deterministic; a second run changes
nothing (existing records are kept). The squad row's `balance` is left alone: the game reads it as pounds until ARG-PLAY-4's
m$n wiring (ARG65-04/-08 reads `club_setup_ARG65-03.json`).
"""
from __future__ import annotations

import argparse
import json
import random
import re
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import fill_arg65  # noqa: E402
import fill_squad  # noqa: E402
import name_pool as names  # noqa: E402
import staging as st  # noqa: E402

SEASON = "1965"
YEAR = 1965
SEED = 1965
STAGING = fill_squad.STAGING
PROPOSED = STAGING / "proposed"
MANAGER_FILES = ("managers_RP-17a.json", "managers_RP-17b.json")
MANAGER_FILE_65M = "managers_1965_RP-ARG65M.json"  # MGR65-DATA: the per-club picture of the 1965 Primera A (it overrides 17a/b)
MANAGER_FILE_65M2 = "managers_1965_RP-ARG65M2.json"  # MGR65-DATA2: the AFA chronicle's DT per round (round 1 = 18 Apr 1965)
ROUND1 = "18 de abril de 1965"
START = (1965, 1, 1)  # the pack's start day (season.json `start`)
_MONTHS = {m: i + 1 for i, m in enumerate("enero febrero marzo abril mayo junio julio agosto septiembre octubre noviembre diciembre".split())}
SETUP = "club_setup_ARG65-03.json"
CURRENCY = "ars-mn"
SOURCE = fill_arg65.SOURCE
TAG_SETUP = "ARG65-03 generated placeholder (D30): m$n band values, tools/data/fill_arg65_people.py"

# band 1 = strongest quarter of the Argentine clubs by `percentile_world`. Values are placeholders (D30): 1965 m$n, an
# opening balance, an annual wage bill and a socio count; capacity and floodlights by band.
BANDS = (
    # band, min percentile, balance, wageBill (a year), socios, capacity centre, floodlight chance
    (1, 75.0, 12_000_000, 35_000_000, 60_000, 55_000, 1.0),
    (2, 50.0, 6_000_000, 24_000_000, 25_000, 32_000, 1.0),
    (3, 25.0, 2_500_000, 9_000_000, 8_000, 15_000, 0.5),
    (4, 0.0, 800_000, 3_000_000, 2_000, 6_000, 0.0),
)


def _read(p: Path):
    return json.loads(p.read_text(encoding="utf-8"))


def band_of(percentile: float) -> tuple:
    for b in BANDS:
        if percentile >= b[1]:
            return b
    return BANDS[-1]


def _years(text) -> list:
    return [int(y) for y in re.findall(r"(?<!\d)(1[89]\d\d|20\d\d)(?!\d)", str(text or ""))]


def covers_1965(row: dict) -> bool:
    """The printed years of a row reach the 1965 start: from <= 1965 and (open end or to >= 1965)."""
    f = _years(row.get("from"))
    if not f or f[-1] > YEAR:
        return False
    t = _years(row.get("to"))
    return not t or t[-1] >= YEAR


def sourced_managers(proposed: Path = PROPOSED, clubs=None) -> dict:
    """club -> the RP-17a/b row of the man in post at 1965 (the latest `from` that covers it)."""
    out = {}
    for f in MANAGER_FILES:
        path = proposed / f
        if not path.exists():
            continue
        for r in _read(path)["rows"]:
            c = r.get("club")
            if (clubs is not None and c not in clubs) or not r.get("nameAsPrinted") or not covers_1965(r):
                continue
            if c not in out or _years(r["from"])[-1] >= _years(out[c]["from"])[-1]:
                out[c] = r
    return out


def _date(text):
    """(y, m, d) of a printed full date ('5 de abril de 1965', '26/04/1964'), or None for a year-only or missing value."""
    t = str(text or "").strip().lower()
    m = re.fullmatch(r"(\d{1,2})/(\d{1,2})/(\d{4})", t)
    if m:
        return int(m[3]), int(m[2]), int(m[1])
    m = re.fullmatch(r"(\d{1,2}) de (\w+) de (\d{4})", t)
    if m and m[2] in _MONTHS:
        return int(m[3]), _MONTHS[m[2]], int(m[1])
    return None


def in_post_at_start(row: dict) -> bool:
    """MGR65-DATA: a printed tenure counts only if from <= the start day <= to. Full dates compare to 1 Jan 1965; a
    year-only bound is read by year (a year-only from 1965 stays possible: no day is printed; a `to` of 1965 holds)."""
    f, t = _date(row.get("from")), _date(row.get("to"))
    fy, ty = _years(row.get("from")), _years(row.get("to"))
    if not fy:
        return False
    if f is not None:
        if f > START:
            return False
    elif fy[-1] > YEAR:
        return False
    if t is not None:
        return t >= START
    return not ty or ty[-1] >= YEAR


def sourced_managers_65m(proposed: Path = PROPOSED, clubs=None) -> tuple:
    """MGR65-DATA: (club -> the single RP-ARG65M row whose tenure covers the start day, conflicts: club -> its rows,
    the clubs the file speaks for). Several covering men (undated rows of one club) are a conflict: none is taken, the
    club stays generated. A club whose rows none covers is generated too."""
    path = proposed / MANAGER_FILE_65M
    found, spoken = {}, set()
    if path.exists():
        for r in _read(path)["rows"]:
            c = r.get("club")
            if (clubs is not None and c not in clubs) or not r.get("nameAsPrinted"):
                continue
            spoken.add(c)
            if in_post_at_start(r):
                found.setdefault(c, []).append(r)
    out = {c: rows[0] for c, rows in found.items() if len(rows) == 1}
    conflicts = {c: rows for c, rows in found.items() if len(rows) > 1}
    return out, conflicts, spoken


def manager_choice(proposed: Path = PROPOSED, clubs=None) -> dict:
    """club -> the row naming the real director tecnico (RP-ARG65M where it speaks, else RP-17a/b); conflict clubs absent."""
    out = sourced_managers(proposed, clubs)
    real, _conflicts, spoken = sourced_managers_65m(proposed, clubs)
    for c in spoken:
        out.pop(c, None)
    out.update(real)
    out.update(start_men_65m2(proposed, clubs))  # MGR65-DATA2: the AFA chronicle's round-1 man is the man at the start
    return out


def _stint_rows_65m2(proposed: Path = PROPOSED, clubs=None) -> list:
    path = proposed / MANAGER_FILE_65M2
    if not path.exists():
        return []
    return [r for r in _read(path)["rows"] if r.get("nameAsPrinted") and (clubs is None or r.get("club") in clubs)]


def names_two_men(r: dict) -> bool:
    """MGR65-DATA2: a printed name that spells two men ('Doval (Francisco Doval, Florencio Doval)') decides nothing: skipped."""
    return "(" in str(r.get("nameAsPrinted"))


def is_caretaker(r: dict) -> bool:
    """MGR65-DATA2: one printed round (from == to) or a broken spell ('not a continuous spell') is no stint of 2+
    consecutive rounds: it goes in the notes of the surrounding anchor, never an anchor or a person of its own."""
    return r.get("from") == r.get("to") or "not a continuous spell" in str(r.get("note") or "")


def start_men_65m2(proposed: Path = PROPOSED, clubs=None) -> dict:
    """MGR65-DATA2: club -> the row of the man printed in round 1 (18 Apr 1965), who replaces the generated or conflict-kept
    manager. A club whose round-1 name spells two men (Argentinos' Doval) keeps its manager."""
    out = {}
    for r in _stint_rows_65m2(proposed, clubs):
        if r.get("from") == ROUND1 and not names_two_men(r):
            out[r["club"]] = {**r, "_m2": True}
    return out


_SECOND_MAN = re.compile(r"((?:[A-ZÁÉÍÓÚÑ][\w.'-]*\s+)+[A-ZÁÉÍÓÚÑ][\w.'-]*)\s*\((\d{4})\s*[-–]\s*(\d{4})\)")


def names_second_man(r: dict) -> bool:
    """A row whose note names another man for a term overlapping its own printed years: one source printing two names
    for one office is a conflict (decide nothing)."""
    f, t = _years(r.get("from")), _years(r.get("to"))
    if not f or not t:
        return False
    own = r["name"].strip().lower()
    for who, a, b in _SECOND_MAN.findall(r.get("note") or ""):
        if who.strip().lower() != own and int(a) <= t[-1] and int(b) >= f[0]:
            return True
    return False


# PR-01b: a club whose printed rows name ONE man but a note names a second man with no role printed is decided by the PM:
# Boca's Alberto J. Armando 1960-80 (three sources agree; the unlabelled "Zappino (1960-1973)" line prints no role).
# PR-01c: Huracan's note names Luis Seijo 1961-1964 next to Marotta 1964-1967: a term ending in 1964 does not cover 1965 (PM decision).
DECIDED_PRESIDENTS = {"boca-juniors": "alberto j. armando", "club-atletico-huracan": "carmelo josé marotta"}


def sourced_presidents(proposed: Path = PROPOSED, clubs=None) -> tuple:
    """PR-01a: (club -> the staged `presidente` row whose printed years cover 1965, conflicts: club -> its rows).
    A row covers 1965 only when its printed `from` is <= 1965 AND its printed `to` is >= 1965: a start year with no end
    year does not cover. Two covering rows naming different men disagree, and so does a row whose note names a second man for an overlapping
    term: none is taken, the club is listed."""
    found = {}
    for path in sorted([*proposed.glob("chairmen_*.json"), *proposed.glob("presidents_1965_*.json")]):
        for r in _read(path)["rows"]:
            c = r.get("club")
            if (clubs is not None and c not in clubs) or r.get("role") != "presidente" or not r.get("name"):
                continue
            f, t = _years(r.get("from")), _years(r.get("to"))
            if not f or not t or f[-1] > YEAR or t[-1] < YEAR:
                continue
            found.setdefault(c, []).append(r)
    out, conflicts = {}, {}
    for c, rows in found.items():
        names = {r["name"].strip().lower() for r in rows}
        decided = len(names) == 1 and DECIDED_PRESIDENTS.get(c) in names
        if len(names) > 1 or any(r.get("confidence") == "conflict" for r in rows) or (
                not decided and any(names_second_man(r) for r in rows)):
            conflicts[c] = rows  # a row the research itself marks "conflict" (River: Liberti) is never taken
        else:
            out[c] = max(rows, key=lambda r: len(r.get("source") or []))
    return out, conflicts


def apply_presidents(staging: Path = STAGING, write: bool = True) -> dict:
    """PR-01a: swap a club's generated comision president for the real man of a staged `presidente` row covering 1965
    (a NEW person by name as printed, estimated birth year, never matched to an existing man on name + year). The
    generated president leaves staging people (the pack build then retires his number). A second run changes nothing."""
    people = _read(staging / "people.json")
    by_id = {p["id"]: p for p in people}
    taken = set(by_id)
    core_people = fill_squad.CORE / "people.json"
    if core_people.exists():
        taken |= {p["id"] for p in _read(core_people)}
    reg = fill_squad.CORE.parent / "season-1965" / "ids.json"  # a retired number's id is never reused (append-only)
    if reg.exists():
        taken |= set((_read(reg).get("retired") or {}).get("person") or [])
    setup_path = staging / "proposed" / SETUP
    setup = _read(setup_path)
    sourced, conflicts = sourced_presidents(staging / "proposed", {r["club"] for r in setup})
    changed = {}
    restored = _restore_conflicted(staging, setup, people, taken, conflicts)
    if restored:
        people = restored[0]
        changed.update(restored[1])
    for row in setup:
        r = sourced.get(row["club"])
        if not r or row["presidentSource"].get("kind") == "sourced":
            continue
        first, last = split_name(r["name"].strip())
        rng = random.Random(f"fill_arg65_presidents|{row['club']}|{SEED}")
        born = YEAR - rng.randint(42, 66)
        note = (f"President of the comision directiva of {row['club']} at the 1965 start as printed by {r['source'][0]} "
                f"('{r['name']}', {r.get('from')} to {r.get('to')}); new person by name as printed, never matched to an "
                f"existing man on name + year (PR-01a). Birth year estimated {born}: placeholder (D30).")
        if r.get("note"):
            note += f" Source note: {r['note']}"
        p = _new_person(taken, first, last, born, note, list(r["source"]), False)
        people = [x for x in people if x["id"] != row["president"]] + [p]
        row["president"] = p["id"]
        row["presidentSource"] = {"kind": "sourced", "from": r.get("from"), "to": r.get("to"), "sources": list(r["source"]),
                                  "confidence": r.get("confidence", "single-source")}
        changed[row["club"]] = p["id"]
    if write and changed:
        st.write_people(staging / "people.json", people)
        st.write(setup_path, setup)
    return {"changed": changed, "conflicts": conflicts}


def apply_managers(staging: Path = STAGING, write: bool = True) -> dict:
    """MGR65-DATA: bring each club's director tecnico in line with `manager_choice`: a real man replaces a generated one
    (or another real man whose printed tenure differs), a conflict club goes back to a generated man. The replaced man
    leaves staging people and is listed in withdrawn.json (the pack build retires his number, append-only). A NEW person
    by name as printed, never matched to an existing man on name + year. A second run changes nothing."""
    people = _read(staging / "people.json")
    taken = {p["id"] for p in people}
    core_people = fill_squad.CORE / "people.json"
    if core_people.exists():
        taken |= {p["id"] for p in _read(core_people)}
    retired = set()
    reg = fill_squad.CORE.parent / "season-1965" / "ids.json"
    if reg.exists():
        retired = set((_read(reg).get("retired") or {}).get("person") or [])
    setup_path = staging / "proposed" / SETUP
    setup = _read(setup_path)
    cl = {r["club"] for r in setup}
    choice = manager_choice(staging / "proposed", cl)
    _real, conflicts, _sp = sourced_managers_65m(staging / "proposed", cl)
    pool = names.load("argentina")
    wpath = staging / "proposed" / "withdrawn.json"
    wd = _read(wpath) if wpath.exists() else {}
    changed = {}
    for row in setup:
        club, src, r = row["club"], row["managerSource"], choice.get(row["club"])
        if r:
            if src.get("kind") == "sourced" and src.get("from") == r.get("from") and src.get("to") == r.get("to") \
                    and list(src.get("sources") or []) == list(r["source"]):
                continue
            first, last = split_name(r["nameAsPrinted"])
            rng = random.Random(f"fill_arg65_managers|{club}|{SEED}")
            born = YEAR - rng.randint(38, 58)
            at = (" Printed in round 1, 18 Apr 1965 (Jan-Apr unprinted): the man in post at the first league round "
                  "(RP-ARG65M2).") if r.get("_m2") else ""
            p = _new_person(taken | retired, first, last, born,
                            f"Director tecnico of {club} in post at the 1965 start as printed by {r['source'][0]}{at} "
                            f"('{r['nameAsPrinted']}', {r.get('from')} to {r.get('to')}); new person by name as printed, never "
                            f"matched to an existing man on name + year (MGR65-DATA, RP-ARG65M). Birth year estimated {born}: "
                            f"placeholder (D30).", list(r["source"]), False)
            new_src = {"kind": "sourced", "from": r.get("from"), "to": r.get("to"), "sources": list(r["source"]),
                       "confidence": r.get("confidence", "single-source")}
            why = f"{club} director tecnico replaced by the RP-ARG65M man in post at the 1965 start (MGR65-DATA)"
        elif club in conflicts and src.get("kind") == "sourced":
            rng = random.Random(f"fill_arg65_managers|{club}|{SEED}|restored")
            p = _gen_man(rng, taken | retired, pool, f"Generated director tecnico of {club} {SEASON} (MGR65-DATA, D30): not a "
                         f"real man; RP-ARG65M prints several undated 1965 men for the club (conflict).", rng.randint(38, 58))
            new_src = {"kind": "generated", "confidence": "placeholder", "sources": [SOURCE]}
            why = f"{club} RP-ARG65M prints several undated 1965 men: conflict, generated man restored (MGR65-DATA)"
        else:
            continue
        taken.add(p["id"])
        wd.setdefault("person", {})[row["manager"]] = why
        people = [x for x in people if x["id"] != row["manager"]] + [p]
        row["manager"], row["managerSource"] = p["id"], new_src
        changed[club] = p["id"]
    if write and changed:
        st.write_people(staging / "people.json", people)
        st.write(setup_path, setup)
        st.write(wpath, wd)
    return {"changed": changed, "conflicts": conflicts}


def _restore_conflicted(staging: Path, setup: list, people: list, taken: set, conflicts: dict):
    """A club whose sourced president became a conflict (one source naming two men for the term) goes back to a
    generated president: a NEW man (never a retired number's name), the sourced man leaves staging people.
    Returns (people, {club: new id}) or None when nothing changes."""
    retired = set()
    reg = fill_squad.CORE.parent / "season-1965" / "ids.json"
    if reg.exists():
        retired = set((_read(reg).get("retired") or {}).get("person") or [])
    pool = names.load("argentina")
    changed = {}
    for row in setup:
        if row["club"] not in conflicts or row["presidentSource"].get("kind") != "sourced":
            continue
        rng = random.Random(f"fill_arg65_presidents|{row['club']}|{SEED}|restored")
        pr = _gen_man(rng, taken | retired, pool, f"Generated president of the comision directiva of {row['club']} {SEASON} "
                      f"(ARG65-03, D30): not a real man; the one printed president row names a second man for the same "
                      f"term (PR-01a conflict).", rng.randint(42, 66))
        taken.add(pr["id"])
        wpath = staging / "proposed" / "withdrawn.json"  # the pack build retires his number (append-only)
        wd = _read(wpath) if wpath.exists() else {}
        wd.setdefault("person", {})[row["president"]] = (f"{row['club']} president row names a second man for the same "
                                                         f"term (one source, two names): conflict, PR-01a")
        st.write(wpath, wd)
        people = [x for x in people if x["id"] != row["president"]] + [pr]
        row["president"] = pr["id"]
        row["presidentSource"] = {"kind": "generated", "confidence": "placeholder", "sources": [SOURCE]}
        changed[row["club"]] = pr["id"]
    return (people, changed) if changed else None


def split_name(printed: str) -> tuple:
    parts = re.sub(r'"[^"]*"', " ", printed).split()  # a printed nickname (Alejandro "Jim López" Galán) is no part of the name
    return " ".join(parts[:-1]), parts[-1]


def _new_person(taken: set, first: str, last: str, born: int, notes: str, sources: list, generated: bool) -> dict:
    while True:
        pid = f"{fill_arg65.slug(first)}-{fill_arg65.slug(last)}-{born}"
        if pid not in taken:
            break
        born -= 1
    taken.add(pid)
    rec = {"id": pid, "firstName": first, "lastName": last, "born": str(born), "country": "argentina",
           "confidence": "placeholder", "sources": sources, "notes": notes}
    if generated:
        rec["generated"] = True
    return rec


def build(staging: Path = STAGING, write: bool = True) -> dict:
    sdoc = _read(staging / "seasons" / SEASON / "season.json")
    clubs = fill_arg65.argentine_clubs(sdoc) + fill_arg65.entrants(staging, sdoc)  # ARG65-07b: the 1966 Primera D entrants
    strength = {r["club"]: r for r in _read(staging / "proposed" / "club_strength_1965.json")["clubs"]}
    pool = names.load("argentina")  # RG-1b: the game's Argentine pool by birth decade
    people = _read(staging / "people.json")
    taken = {p["id"] for p in people}
    core_people = fill_squad.CORE / "people.json"
    if core_people.exists():
        taken |= {p["id"] for p in _read(core_people)}
    by_id = {p["id"]: p for p in people}
    grounds = _read(staging / "grounds.json")
    ground_ids = {g["id"] for g in grounds}
    cnames = {c["id"]: c.get("name", c["id"]) for c in _read(staging / "clubs.json")}
    sq_path = staging / "seasons" / SEASON / "squads.json"
    squads = _read(sq_path)
    rows = {r["club"]: r for r in squads}
    setup_path = staging / "proposed" / SETUP
    old = {r["club"]: r for r in _read(setup_path)} if setup_path.exists() else {}
    sourced = manager_choice(staging / "proposed", set(clubs))
    out = []
    for club in clubs:
        if club in old and old[club].get("manager") in by_id and old[club].get("president") in by_id:
            out.append(old[club])
            continue
        pct = strength[club]["percentile_world"]
        band, _lo, balance, wages, socios, cap, lights = band_of(pct)
        rng = random.Random(f"fill_arg65_people|{club}|{SEED}")
        # --- the director tecnico
        row = sourced.get(club)
        if row:
            first, last = split_name(row["nameAsPrinted"])
            born = YEAR - rng.randint(38, 58)
            dt = _new_person(taken, first, last, born,
                             f"Director tecnico of {club} at the 1965 start as printed by {row['source'][0]} ('{row['nameAsPrinted']}', "
                             f"{row.get('from')} to {row.get('to')}); new person by name as printed, never matched to an existing "
                             f"man on name + year (ARG65-03). Birth year estimated {born}: placeholder (D30).", list(row["source"]), False)
            dt_src = {"kind": "sourced", "from": row.get("from"), "to": row.get("to"), "sources": list(row["source"]),
                      "confidence": row.get("confidence", "single-source")}
        else:
            dt = _gen_man(rng, taken, pool, f"Generated director tecnico of {club} {SEASON} (ARG65-03, D30): not a real man; "
                          f"no RP-17a/b row covers the 1965 start.", rng.randint(38, 58))
            dt_src = {"kind": "generated", "confidence": "placeholder", "sources": [SOURCE]}
        # --- the comision directiva president (always generated)
        pr = _gen_man(rng, taken, pool, f"Generated president of the comision directiva of {club} {SEASON} (ARG65-03, D30): "
                      f"not a real man; RP-17b prints no Argentine presidents.", rng.randint(42, 66))
        people += [dt, pr]
        by_id[dt["id"]], by_id[pr["id"]] = dt, pr
        # --- the ground
        gid = f"{club}-ground"
        if gid in ground_ids:
            gid = f"{club}-ground-1965"
        c_ = int(round(cap * rng.uniform(0.85, 1.15) / 500.0)) * 500
        gname = f"{cnames[club]} ground"
        floodlights = rng.random() < lights
        lit = ({"floodlights": {"date": "1960-01-01", "confidence": "placeholder"}} if floodlights else {})  # FU-FLOODLIT
        grounds.append({"id": gid, "name": gname, "capacity": c_, "sources": [SOURCE], **lit,
                        "notes": f"Generated ground for {club} {SEASON} (ARG65-03, D30): capacity {c_} by strength band {band}, "
                                 f"floodlights {'yes' if floodlights else 'no'}; no source names the 1965 ground. Replace "
                                 f"when RP-30 research finds it."})
        ground_ids.add(gid)
        rows[club]["ground"] = gid
        rows[club]["notes"] = (rows[club].get("notes", "") + " ARG65-03: ground generated (placeholder).").strip() \
            if "ARG65-03" not in rows[club].get("notes", "") else rows[club]["notes"]
        j = rng.uniform(0.9, 1.1)
        out.append({"club": club, "band": band, "percentileWorld": pct, "currency": CURRENCY,
                    "manager": dt["id"], "managerSource": dt_src, "president": pr["id"],
                    "presidentSource": {"kind": "generated", "confidence": "placeholder", "sources": [SOURCE]},
                    "ground": gid, "capacity": c_, "floodlights": floodlights,
                    "balance": int(round(balance * j, -3)), "wageBill": int(round(wages * j, -3)), "socios": int(round(socios * j, -2)),
                    "confidence": "placeholder", "generated": True, "sources": [SOURCE], "notes": TAG_SETUP})
    if write:
        st.write_people(staging / "people.json", people)
        st.write(staging / "grounds.json", grounds)
        st.write(sq_path, squads)
        st.write(setup_path, out)
    return {r["club"]: r for r in out}


def _gen_man(rng, taken: set, pool: dict, notes: str, age: int, year: int = YEAR, source: str = SOURCE) -> dict:
    while True:
        first, last = names.draw(pool, year - age, rng)
        pid = f"{fill_arg65.slug(first)}-{fill_arg65.slug(last)}-{year - age}"
        if pid not in taken:
            break
    return _new_person(taken, first, last, year - age, notes + " Name from the game's Argentine pool (core/names, RG-1b); birth year estimated.", [source], True)


# ---------------------------------------------------------------------------------------------------------------------
# ARG65-SQ-DATA: the men of the RP-ARG65S line-ups confirmed on their own es.wikipedia article join the 1965 squads.
AFA_PDF = "https://www.historical-lineups.com/wp-content/uploads/2019/11/1965.pdf"
SQUADS_65S = "squads_1965_RP-ARG65S.json"
IDENTITY_FILES = tuple(f"identities_1965_RP-ARG65S{n}.json" for n in (2, 3, 4, 5, 6))
SQ_TAG = "ARG65-SQ-DATA"
GAME_DATA = fill_squad.CORE.parent
BANDS_ORDER = ("GOAL", "BACK", "HALF", "FORWARD")
_LINE_OF_WORD = (("goal", ("arquero", "guardameta", "portero", "golero")),
                 ("back", ("defens", "lateral", "marcador", "zaguero")),
                 ("half", ("mediocampista", "centrocampista", "volante", "medio")),
                 ("forward", ("delantero", "extremo", "wing", "puntero", "atacante", "entreala")))
_BAND = {"goalkeeper": "GOAL", "full-back": "BACK", "centre-half": "BACK", "half-back": "HALF", "forward": "FORWARD",
         "right-wing": "FORWARD", "left-wing": "FORWARD", "centre-forward": "FORWARD", "inside-right": "FORWARD",
         "inside-left": "FORWARD"}


def _plain(s: str) -> str:
    """Lower-case ascii letters and digits (accents folded)."""
    import unicodedata
    return "".join(c for c in unicodedata.normalize("NFKD", str(s or "").lower()) if c.isalnum() and ord(c) < 128)


def _url_key(u: str) -> str:
    import urllib.parse
    return urllib.parse.unquote(str(u or "")).strip().lower().replace("http://", "https://").rstrip("/")


def map_position(text) -> str | None:
    """The game's position slot for an article's position words, or None when the article prints none. The head word
    (earliest of the line words; a `lead`/`text`/`infobox` remark and anything after `;` dropped) fixes the line; a
    specific word of the same text then fixes the slot (lateral = full-back, central = centre-half, wing / inside /
    centre-forward words for a forward; a forward with none stays `forward`, the game gives him a free forward slot, POS-91)."""
    t = str(text or "").lower().split(";")[0]
    t = re.sub(r"\((?:infobox|lead|text)[^)]*\)", " ", t)
    best = None
    for line, words in _LINE_OF_WORD:
        for w in words:
            i = t.find(w)
            if i >= 0 and (best is None or i < best[0]):
                best = (i, line)
    if best is None:
        return None
    line = best[1]
    if line == "goal":
        return "goalkeeper"
    if line == "back":
        return "centre-half" if "central" in t and "lateral" not in t else "full-back"
    if line == "half":
        return "half-back"
    right, left = "derech" in t, "izquierd" in t
    if "entreala" in t or "interior" in t:
        return "inside-left" if left else "inside-right" if right else "forward"
    if any(w in t for w in ("extremo", "wing", "puntero", "por la derecha", "por la izquierda")):
        return "left-wing" if left else "right-wing" if right else "forward"
    if ("centro" in t and "delantero" in t) or "centrodelantero" in t:
        return "centre-forward"
    return "forward"


def _tokens(s: str) -> list:
    return re.sub(r"\([^)]*\)", " ", str(s or "")).split()


def name_parts(printed: str, full_name: str) -> tuple:
    """(firstName, lastName) of the article's full name, the surname beginning where the printed surname begins
    ('Rodolfo Fischer' + 'Rodolfo José Fischer Eichler' = 'Rodolfo José' + 'Fischer Eichler'); else the last word is the surname."""
    full, pr = full_name.split(), [_plain(t) for t in _tokens(printed)]
    plain = [_plain(t) for t in full]
    if len(pr) >= 3 and plain == pr:  # the printed form is the whole name ('Agustín Mario Cejas'): the last word is the surname
        return " ".join(full[:-1]), full[-1]
    for k in (3, 2, 1):
        tail = pr[-k:] if len(pr) > k else []
        if not tail:
            continue
        for i in range(1, len(full) - k + 1):
            if plain[i:i + k] == tail:
                return " ".join(full[:i]), " ".join(full[i:])
    for i in range(1, len(full)):
        if pr and plain[i] == pr[-1]:
            return " ".join(full[:i]), " ".join(full[i:])
    return split_name(full_name)


def birth_of(row: dict, club: str) -> tuple:
    """(born, exact, why): the article's exact date; else a placeholder year (the year the dates seen on the page share, else
    the first year seen or named in the research note, else an estimate 20-32 years before 1965): never an exact date."""
    if row.get("birth_date"):
        return row["birth_date"], True, ""
    seen = [str(x) for x in row.get("birth_dates_seen") or []]
    years = [y for s in seen for y in _years(s)] or _years(row.get("note"))
    if years:
        year = years[0]
        why = (f" The page gives no one birth date (seen: {'; '.join(seen) or row.get('note')}); birth year {year} is a placeholder (D30).")
    else:
        year = YEAR - random.Random(f"fill_arg65_squadmen|{club}|{row['printed']}|{SEED}").randint(20, 32)
        why = f" The page prints no birth date; birth year {year} estimated: placeholder (D30)."
    return str(year), False, why


def sourced_squad_men(proposed: Path = PROPOSED, clubs=None) -> list:
    """The RP-ARG65S2..S5 identity rows (one confirmed man each: article, full name, birth, position), weaker-evidence rows
    flagged `weaker` and last. Held-out men and the line-up names without a row are not here: they never join a squad."""
    out = []
    for fi, f in enumerate(IDENTITY_FILES):
        path = proposed / f
        if not path.exists():
            continue
        for i, r in enumerate(_read(path)["identities"]):
            if (clubs is not None and r.get("club") not in clubs) or not r.get("article_url") or not r.get("full_name"):
                continue
            out.append({**r, "weaker": str(r.get("evidence") or "").startswith("weaker"), "_order": (fi, i), "_file": f})
    out.sort(key=lambda r: (r["weaker"], r["_order"]))  # a squad that cannot take them all keeps the stronger rows first
    return out


def _overlaps(proposed: Path) -> dict:
    path = proposed / SQUADS_65S
    return {(o["printed"], o["club"]): o["existing_id"] for o in (_read(path).get("overlaps") or [])} if path.exists() else {}


def _known_people(staging: Path) -> tuple:
    """(staging people by id, every pack's and core's people ids, every pack's retired person ids)."""
    people = {p["id"]: p for p in _read(staging / "people.json")}
    other, retired = set(), set()
    for d in GAME_DATA.iterdir():
        if (d / "people.json").exists():
            other |= {p["id"] for p in _read(d / "people.json")}
        if (d / "ids.json").exists():
            retired |= set((_read(d / "ids.json").get("retired") or {}).get("person") or [])
    return people, other, retired


def _same_man_in_squad(row: dict, squad: list, people: dict):
    """A non-filler man of the club's squad with the printed man's first word and surname word (accents folded): no source
    ties the two records, so they are never merged (no name + year matching) and never both kept: the row is held."""
    toks = [_plain(t) for t in _tokens(row["printed"])]
    if len(toks) < 2:
        return None
    for pid in squad:
        p = people.get(pid)
        if not p or p.get("generated") is True:
            continue
        first, last = [_plain(t) for t in p.get("firstName", "").split()], [_plain(t) for t in p.get("lastName", "").split()]
        if first and first[0] == toks[0] and toks[-1] in last + first:
            return pid
    return None


_FULL_DATE = re.compile(r"^\d{4}-\d{2}-\d{2}$")


def link_conflict(row: dict, existing: dict):
    """ARG65-SQ-LINK: why an identity row may NOT be linked to the same-named man already in the club's 1965 squad (None = link).
    (a) the names match (the caller found him by first + surname word); (b) the existing birth is a FULL date equal to the
    article's full date (a row with conflicting `birth_dates_seen` has none); (c) the existing birth is itself sourced: confidence
    not placeholder/generated, with a source; (d) same 1965 club (the man is in this club's squad)."""
    if row.get("birth_dates_seen") or not _FULL_DATE.match(str(row.get("birth_date") or "")):
        seen = f" (seen: {'; '.join(map(str, row['birth_dates_seen']))})" if row.get("birth_dates_seen") else ""
        return "the article gives no single full birth date" + seen
    if not _FULL_DATE.match(str(existing.get("born") or "")):
        return f"existing record's birth '{existing.get('born')}' is not a full date"
    if existing["born"] != row["birth_date"]:
        return f"existing birth {existing['born']} differs from the article's {row['birth_date']}"
    if existing.get("confidence") in ("placeholder", "generated") or existing.get("generated") is True or not existing.get("sources"):
        return "existing record's birth is not sourced"
    return None


def _span_covers_1965(text) -> bool:
    """The article's quoted club span reaches 1965: first year <= 1965 and (last year >= 1965, or an open end)."""
    ys = _years(text)
    if not ys or ys[0] > YEAR:
        return False
    return ys[-1] >= YEAR or str(text or "").lstrip().lower().startswith(("campañas table: 1965", "campanas table: 1965")) or bool(re.search(r"(?:[-–]\s*[\"”')]*\s*$|actualidad|presente|present)", str(text or ""), re.I))


def _same_printed_name(row: dict, p: dict) -> bool:
    """The record's whole name (accents folded) is the identity row's printed name or its article full name: never a looser match."""
    mine = _plain(f"{p.get('firstName', '')} {p.get('lastName', '')}")
    return bool(mine) and mine in {_plain(row.get("printed")), _plain(row.get("full_name"))}


def birth_upgrade(row: dict, existing: dict):
    """BIRTH65-ID: (True, '') when the identity row upgrades the placeholder birth of `existing`, the sourced man of the SAME
    club's 1965 squad (the caller found him there): the identity is established (his record is sourced, not a generated
    filler; the row is his printed name at this club, article span covering 1965) and the row has ONE full date.
    Else (False, why): a near-miss, the record is left. A sourced birth that differs is a conflict, never overwritten."""
    if existing.get("generated") is True or not existing.get("sources"):
        return False, "the record is a generated filler, no sourced identity"
    if row.get("birth_dates_seen") or not _FULL_DATE.match(str(row.get("birth_date") or "")):
        seen = f" (seen: {'; '.join(map(str, row['birth_dates_seen']))})" if row.get("birth_dates_seen") else ""
        return False, "the article gives no single full birth date" + seen
    if not _same_printed_name(row, existing):
        return False, "the record's name is not the printed name"
    if not _span_covers_1965(row.get("club_span_quoted")):
        return False, f"the article's club span '{row.get('club_span_quoted')}' does not cover 1965"
    if existing.get("confidence") != "placeholder":
        return False, f"existing birth {existing.get('born')} is sourced ({existing.get('confidence')}): conflict, kept"
    return True, ""


def _upgrade_birth(r: dict, ex: dict, row: dict, squads: list, rep: dict, taken: set, tie: str = "name") -> None:
    """Apply `birth_upgrade`: the article's date, confidence `unverified`, the article + AFA PDF in his sources, a note, his
    position from the article. An id embedding a wrong year (a staging `-1865`, or a year other than the article's) becomes
    `first-last-<article year>` in staging people and squads, recorded as an applied dedupe row (the pack build aliases the old
    id, keeping its number); a year-free id stays."""
    old, born, was = ex["id"], r["birth_date"], ex.get("born")
    span = f"club span quoted '{r.get('club_span_quoted')}'"
    if tie == "name":
        how = (f"tied by two independent sourced records at the same club in 1965 (his record's own sources: {', '.join(map(str, ex['sources']))}; "
               f"the AFA 1965 line-ups + his article, {span}), the same printed name in that squad")
    else:
        how = f"tied by the RP-ARG65S overlap list (his exact id) and his article ({span})"
    ex["born"], ex["confidence"] = born, "unverified"
    if tie == "page":  # ARG65S7-DATA: an aggregator club-season page row; the page is the only source added
        ex["sources"] = list(ex["sources"]) + [u for u in (r["article_url"],) if u not in ex["sources"]]
        ex["notes"] = (ex.get("notes", "") + f" {S7_TAG}: {S7_NOTE}; birth {born} (full date as printed on the page, "
                       f"{r['article_url']}) replaces the placeholder '{was}'.").strip()
    else:
        ex["sources"] = list(ex["sources"]) + [u for u in (r["article_url"], AFA_PDF) if u not in ex["sources"]]
        ex["notes"] = (ex.get("notes", "") + f" BIRTH65-ID: identity {how}, not by a sourced birth on the old record; birth {born} "
                       f"(one full date) from his own article {r['article_url']}, unverified; replaces the placeholder '{was}'.").strip()
    new = old
    m = re.search(r"-(\d{4})(-\d+)?$", old)
    if m and m.group(1) != born[:4]:
        base = f"{old[:m.start()]}-{born[:4]}"
        new, n = base, 2
        while new in taken:  # another man already holds that id (a different man of the same name and year)
            new, n = f"{base}-{n}", n + 1
        taken.add(new)
        ex["id"] = new
        rep.setdefault("renames", []).append((old, new))
        rep.setdefault("_dedupe_rows", []).append({
            "keep": new, "drop": old, "confidence": "certain", "sources": [r["article_url"]], "applied": True,
            "notes": f"BIRTH65-ID: same man; the id carried a wrong year, born {born} per "
                     + ("the club-season page." if tie == "page" else "his own article.")})
        for sq in squads:
            sq["players"] = [new if x == old else x for x in sq["players"]]
            for key in ("positions", "ratings"):
                if old in (sq.get(key) or {}):
                    sq[key] = {(new if k == old else k): v for k, v in sq[key].items()}
    slot = map_position(r["position"])
    if slot:
        row.setdefault("positions", {})[new] = {"position": slot, "source": r["article_url"]}
    rep["linked"].append((r["club"], r["printed"], new))
    rep.setdefault("upgraded", []).append((r["club"], r["printed"], new, was, born, [r["article_url"], AFA_PDF]))


def apply_squad_men(staging: Path = STAGING, write: bool = True) -> dict:
    """ARG65-SQ-DATA: each man of `sourced_squad_men` joins the staged 1965 squad of his club, replacing ONE generated
    filler of that club (one in his position band when the club has one; else the band with most fillers left; the first
    in squad order), so every squad stays at 20. The replaced filler leaves staging people and the squad, and is listed
    in withdrawn.json (the pack build retires his number, append-only). A man is LINKED (his existing id is used, nothing
    new written) only when an existing record's own `sources` include the same article, or the RP-ARG65S overlap list
    names his exact id for that club (never name + year); otherwise he is a NEW person (full name as on the article, exact
    birth date or a placeholder year, sources = the article + the AFA 1965 line-up PDF). A row whose club squad already
    holds a same-named man no source ties to him is held (listed), as is one the club has no filler left for.
    Deterministic; a second run changes nothing (his article is then in a record's sources: linked, in the squad)."""
    proposed = staging / "proposed"
    people, other_ids, retired = _known_people(staging)
    sq_path = staging / "seasons" / SEASON / "squads.json"
    squads = _read(sq_path)
    rows = {r["club"]: r for r in squads}
    wpath = proposed / "withdrawn.json"
    wd = _read(wpath) if wpath.exists() else {}
    taken = set(people) | other_ids | retired | set(wd.get("person") or {})
    in_squads = {pid: r["club"] for r in squads for pid in r["players"]}
    # FIX-ARG-REDS: a man of another season's staged squads only (a 1967 record whose births research cites the same
    # article, ARG67-BIRTHS-APPLY) is never the 1965 man's link: the 1965 squad keeps its own record (D108 joins the two).
    later = set()
    for f in (staging / "seasons").glob("*/squads.json"):
        if f.parent.name != SEASON:
            later |= {pid for r in _read(f) for pid in r.get("players") or []}
    by_url = {}
    for p in people.values():
        if p["id"] in later and p["id"] not in in_squads:
            continue
        for s in p.get("sources") or []:
            by_url.setdefault(_url_key(s), p["id"])
    overlaps = _overlaps(proposed)
    rep = {"clubs": {}, "held": [], "linked": [], "added": [], "retired": {}}

    def sourced(row):
        return sum(1 for m in row["players"] if m in people and people[m].get("generated") is not True)

    def upgrade(r, pid, row, tie="name"):
        """BIRTH65-ID on staging person `pid`; re-keys people, the squad index and the url map when his id changes."""
        _upgrade_birth(r, people[pid], row, squads, rep, taken, tie)
        nid = people[pid]["id"]
        if nid != pid:
            items = [(nid if k == pid else k, v) for k, v in people.items()]
            people.clear()
            people.update(items)
            in_squads[nid] = in_squads.pop(pid)
            for u, v in by_url.items():
                if v == pid:
                    by_url[u] = nid
        by_url[_url_key(r["article_url"])] = nid
        return nid

    for r in sourced_squad_men(proposed, set(rows)):
        club, row = r["club"], rows[r["club"]]
        cs = rep["clubs"].setdefault(club, {"added": 0, "linked_in_squad": 0, "linked_added": 0, "retired": 0, "held": 0,
                                            "before": sourced(row), "after": None})

        def hold(why):
            cs["held"] += 1
            rep["held"].append((club, r["printed"], why))

        link = by_url.get(_url_key(r["article_url"]))
        if link is None:
            ex = overlaps.get((r["printed"], club))
            if ex and ex not in people:
                hold(f"overlap id {ex} is not a staging person")
                continue
            if ex and people[ex].get("generated") is not True:
                link = ex
        if link is not None and in_squads.get(link) == club:
            cs["linked_in_squad"] += 1
            if people[link].get("confidence") == "placeholder" and birth_upgrade(r, people[link])[0]:
                link = upgrade(r, link, row, "overlap")  # BIRTH65-ID: tied to the article by a shared source or an overlap id
                continue
            rep["linked"].append((club, r["printed"], link))
            slot = map_position(r["position"])
            if slot and link not in row.setdefault("positions", {}):  # his article's position, not a drawn placeholder
                row["positions"][link] = {"position": slot, "source": r["article_url"]}
                rep["positioned"] = rep.get("positioned", 0) + 1
            continue
        if link is not None and link in in_squads:
            hold(f"linked record {link} is in the squad of {in_squads[link]}")
            continue
        if link is None:
            twin = _same_man_in_squad(r, row["players"], people)
            if twin:
                bad = link_conflict(r, people[twin])
                up = birth_upgrade(r, people[twin]) if bad else (False, "")
                if up[0]:
                    upgrade(r, twin, row)
                    cs["linked_in_squad"] += 1
                    continue
                if bad and LU_TAG in people[twin].get("notes", "") and _same_printed_name(r, people[twin]) \
                        and _span_covers_1965(r.get("club_span_quoted")) and not r.get("birth_dates_seen") \
                        and not _FULL_DATE.match(str(r.get("birth_date") or "")):
                    # PR01C-S6-DATA: a line-up man whose own page ties him to the club in 1965 but prints no full birth keeps
                    # his placeholder birth and id; the page joins his sources (never a name + year link: same printed name, same squad).
                    ex = people[twin]
                    ex["sources"] = list(ex["sources"]) + [u for u in (r["article_url"],) if u not in ex["sources"]]
                    ex["notes"] = (ex.get("notes", "") + f" PR01C-S6-DATA: identity confirmed on his own page {r['article_url']} "
                                   f"(full name '{r['full_name']}', club span quoted '{r.get('club_span_quoted')}'); the page prints no full birth date: "
                                   f"birth stays the placeholder.").strip()
                    by_url[_url_key(r["article_url"])] = twin
                    slot = map_position(r["position"])
                    if slot and twin not in row.setdefault("positions", {}):
                        row["positions"][twin] = {"position": slot, "source": r["article_url"]}
                    cs["linked_in_squad"] += 1
                    rep["linked"].append((club, r["printed"], twin))
                    rep.setdefault("relinked", []).append((club, r["printed"], twin, [r["article_url"]]))
                    continue
                if bad:
                    if people[twin].get("confidence") == "placeholder" or not _FULL_DATE.match(str(people[twin].get("born"))):
                        rep.setdefault("near_miss", []).append((club, r["printed"], twin, up[1] or bad))
                    hold(f"same-named man {twin} already in the squad, no shared source ({bad})")
                    continue
                ex = people[twin]
                ex["sources"] = list(ex["sources"]) + [u for u in (r["article_url"], AFA_PDF) if u not in ex["sources"]]
                ex["notes"] = (ex.get("notes", "") + f" ARG65-SQ-LINK: linked to his own article {r['article_url']} (same name, same full "
                               f"birth date {r['birth_date']} on both, same 1965 club); AFA 1965 line-up PDF added; position from the article.").strip()
                by_url[_url_key(r["article_url"])] = twin
                slot = map_position(r["position"])
                if slot:
                    row.setdefault("positions", {})[twin] = {"position": slot, "source": r["article_url"]}
                cs["linked_in_squad"] += 1
                rep["linked"].append((club, r["printed"], twin))
                rep.setdefault("relinked", []).append((club, r["printed"], twin, [r["article_url"], AFA_PDF]))
                continue
        pos = row.setdefault("positions", {})
        fillers = [m for m in row["players"] if people.get(m, {}).get("generated") is True]
        if not fillers:
            hold("no generated filler left to replace")
            continue
        slot = map_position(r["position"])
        band = _BAND.get(slot or "")

        def line(m):
            return _BAND.get(pos.get(m, {}).get("position", ""), "FORWARD")

        same = [m for m in fillers if band and line(m) == band]
        if same:
            gone = same[0]
        elif band:
            most = max(BANDS_ORDER, key=lambda b: (sum(1 for m in fillers if line(m) == b), -BANDS_ORDER.index(b)))
            gone = next(m for m in fillers if line(m) == most)
        else:
            gone = fillers[0]
        if link is None:
            first, last = name_parts(r["printed"], r["full_name"])
            born, exact, why = birth_of(r, club)
            base = f"{fill_arg65.slug(first)}-{fill_arg65.slug(last)}-{born[:4]}"
            pid, n = base, 2
            while pid in taken:
                pid, n = f"{base}-{n}", n + 1
            taken.add(pid)
            note = (f"Printed '{r['printed']}' in the AFA 1965 first-division line-ups of {club} (RP-ARG65S, {SQ_TAG}); "
                    f"identified on his own article {r['article_url']}: full name as on the article '{r['full_name']}', "
                    f"born {born if exact else 'unset'} at {r.get('birthplace') or 'an unprinted place'}, position as printed "
                    f"'{r.get('position')}', club span quoted '{r.get('club_span_quoted')}'.{why}")
            if r["weaker"]:
                note += f" Weaker evidence: {r.get('evidence')}."
            if r.get("name_from_article"):
                note += f" Article spelling: {r['name_from_article']}."
            if r.get("note"):
                note += f" Research note: {r['note']}"
            people[pid] = {"id": pid, "firstName": first, "lastName": last, "born": born, "country": "argentina",
                           "confidence": "unverified" if exact else "placeholder",
                           "sources": [r["article_url"], AFA_PDF], "notes": note}
            by_url[_url_key(r["article_url"])] = pid
            cs["added"] += 1
            rep["added"].append((club, r["printed"], pid))
        else:
            pid = link
            cs["linked_added"] += 1
            rep["linked"].append((club, r["printed"], pid))
        row["players"][row["players"].index(gone)] = pid
        pos.pop(gone, None)
        (row.get("ratings") or {}).pop(gone, None)
        if slot:
            pos[pid] = {"position": slot, "source": r["article_url"]}
        in_squads[pid] = club
        in_squads.pop(gone, None)
        people.pop(gone, None)
        wd.setdefault("person", {})[gone] = (f"{club} generated filler replaced by {pid}, a man of the AFA 1965 line-ups "
                                             f"confirmed on his own article ({SQ_TAG})")
        cs["retired"] += 1
        rep["retired"][gone] = pid
    for c, cs in rep["clubs"].items():
        cs["after"] = sourced(rows[c])
        if cs["added"] + cs["linked_added"] and SQ_TAG not in rows[c].get("notes", ""):
            rows[c]["notes"] = (rows[c].get("notes", "") + f" {SQ_TAG}: men of the AFA 1965 line-ups confirmed on their own "
                                f"article replace generated fillers (RP-ARG65S2-S5).").strip()
    if write and (rep["retired"] or rep.get("positioned") or rep.get("relinked") or rep.get("upgraded")):
        st.write_people(staging / "people.json", list(people.values()))
        st.write(sq_path, squads)
        st.write(wpath, wd)
        if rep.get("_dedupe_rows"):
            dpath = proposed / "dedupe.json"
            st.write(dpath, _read(dpath) + rep["_dedupe_rows"])
            st.repoint_merged(staging)  # the renamed man in every other staged season too (1963/1964 Libertadores XIs)
    return rep


S7_FILE = "identities_1965_RP-ARG65S7.json"
S7_TAG = "ARG65S7-DATA"
S7_NOTE = ("aggregator club-season page (national-football-teams.com); also in the AFA 1965 line-ups at the club")


def apply_s7_upgrades(staging: Path = STAGING, write: bool = True) -> dict:
    """ARG65S7-DATA: each RP-ARG65S7 row (a national-football-teams.com club-season page) upgrades the SAME club's 1965 line-up
    man with the same printed name (exact first name + surname, accents folded) to a dated identity: the full birth from the
    page, the page joins his sources, the id year follows (the pack build aliases the `-u` id to it, number kept). A row with a
    birth year only adds the page as a source, birth unchanged. Never a name + year link: one record per man, found in that
    club's squad only. A record with a sourced birth, no such record, or two are held and listed. A second run changes nothing."""
    path = staging / "proposed" / S7_FILE
    rep = {"upgraded": [], "sourced": [], "held": [], "linked": []}
    if not path.exists():
        return rep
    people, other_ids, retired = _known_people(staging)
    sq_path = staging / "seasons" / SEASON / "squads.json"
    squads = _read(sq_path)
    rows = {r["club"]: r for r in squads}
    taken = set(people) | other_ids | retired
    for r in _read(path)["identities"]:
        club, row = r["club"], rows.get(r["club"])
        cands = [m for m in (row or {}).get("players", []) if m in people and people[m].get("generated") is not True
                 and _same_printed_name(r, people[m])]
        if len(cands) != 1:
            rep["held"].append((club, r["printed"], f"{len(cands)} same-named records in the club's 1965 squad"))
            continue
        pid = cands[0]
        ex = people[pid]
        if r["article_url"] in ex.get("sources", []):
            continue  # done on an earlier run
        if not _FULL_DATE.match(str(r.get("birth_date") or "")) or (ex.get("confidence") != "placeholder" and ex.get("born") == r["birth_date"]):
            why = "the page prints only the birth year" if not r.get("birth_date") else "the record already holds the page's sourced birth date"
            ex["sources"] = list(ex["sources"]) + [r["article_url"]]
            ex["notes"] = (ex.get("notes", "") + f" {S7_TAG}: {S7_NOTE}; {why}, so the birth "
                           f"{ex['born']} is unchanged ({r['article_url']}).").strip()
            rep["sourced"].append((club, r["printed"], pid))
            continue
        if ex.get("confidence") != "placeholder":
            rep["held"].append((club, r["printed"], f"{pid} has a sourced birth {ex.get('born')} ({ex.get('confidence')}): kept"))
            continue
        _upgrade_birth({**r, "position": None}, ex, row, squads, rep, taken, "page")
        nid = ex["id"]
        if nid != pid:
            items = [(nid if k == pid else k, v) for k, v in people.items()]
            people.clear()
            people.update(items)
    if write and (rep["upgraded"] or rep["sourced"]):
        st.write_people(staging / "people.json", list(people.values()))
        st.write(sq_path, squads)
        if rep.get("_dedupe_rows"):
            dpath = staging / "proposed" / "dedupe.json"
            st.write(dpath, _read(dpath) + rep["_dedupe_rows"])
            st.repoint_merged(staging)
    return rep


# ARG65-SQ-LINK: (kept id, dropped id): the dropped record (made by ARG65-SQ-DATA from the man's own article) is the same man as a
# staged record of another pack's start (same name, the SAME FULL birth date, both sourced): merged, the drop aliased by the build.
DUPE_LINKS = [("luis-artime-1938", "luis-artime-1938-2")]


def apply_dupe_links(staging: Path = STAGING, write: bool = True) -> list:
    """Merge each DUPE_LINKS drop into its keep (kept id in the squad, positions and ratings re-keyed, drop's sources and note
    folded in, drop removed from staging people) and record the merge as an applied row of proposed/dedupe.json (the pack
    build turns it into an alias that keeps the drop's number). Needs the full birth dates to be equal. A second run changes nothing."""
    people = _read(staging / "people.json")
    by_id = {p["id"]: p for p in people}
    sq_path = staging / "seasons" / SEASON / "squads.json"
    squads = _read(sq_path)
    dpath = staging / "proposed" / "dedupe.json"
    entries = _read(dpath)
    done = []
    for keep, drop in DUPE_LINKS:
        if drop not in by_id or keep not in by_id:
            continue
        k, d = by_id[keep], by_id.pop(drop)
        if not (_FULL_DATE.match(str(k.get("born"))) and k["born"] == d.get("born")) or "placeholder" in (k.get("confidence"), d.get("confidence")):
            raise SystemExit(f"{keep} / {drop}: not the same full birth date, both sourced: no merge")
        for s in d.get("sources", []):
            if s not in k["sources"]:
                k["sources"].append(s)
        k["notes"] = (k.get("notes", "") + f" ARG65-SQ-LINK: merged duplicate {drop} (his own article, the AFA 1965 River Plate line-up; "
                      f"same name and same full birth date {k['born']}). {d.get('notes', '')}").strip()
        for sq in squads:
            sq["players"] = list(dict.fromkeys(keep if m == drop else m for m in sq["players"]))
            for key in ("positions", "ratings"):
                if drop in (sq.get(key) or {}):
                    sq[key][keep] = sq[key].pop(drop)
        entries.append({"keep": keep, "drop": drop, "confidence": "certain", "sources": d.get("sources", []),
                        "notes": f"ARG65-SQ-LINK: same man, same full birth date {k['born']}; the article record merged into the older one.",
                        "applied": True})
        done.append((keep, drop))
    if write and done:
        st.write_people(staging / "people.json", [by_id[p["id"]] for p in people if p["id"] in by_id])
        st.write(sq_path, squads)
        st.write(dpath, entries)
        st.repoint_merged(staging)
    return done


GROUNDS_65G ="grounds_1965_RP-ARG65G.json"
# RP-ARG65G: a club's ground named as the source prints it for 1965 (not a later name): River's "Monumental" (1938), Independiente's
# "La Doble Visera" (the 1928 ground). PR-01b: Boca's 1965 name "Estadio de Boca Juniors" (en infobox 1940-86; Camilo Cichero from
# 1986, Alberto J. Armando from 2000), "La Bombonera" a note; its row is RP-PR01B's. Racing's no 1965 name (El Cilindro is not
# printed): stays the generated "<club> ground" until a source names it.
GROUND_NAMES_65 = {"river-plate-buenos-aires": "Monumental", "club-atletico-independiente": "La Doble Visera",
                   "boca-juniors": "Estadio de Boca Juniors"}
GROUNDS_PR01B = "grounds_1965_RP-PR01B.json"
GROUND_ROW_PR01B = {"boca-juniors"}  # clubs whose ground row is RP-PR01B's, not RP-ARG65G's


def apply_ground_names(staging: Path = STAGING, write: bool = True) -> dict:
    """Rename the generated ground of each club in GROUND_NAMES_65 (needs its RP-ARG65G row; the row's page joins the ground's
    sources). Capacity stays the band placeholder (no 1965 figure printed). A second run changes nothing."""
    path = staging / "proposed" / GROUNDS_65G
    rows = {r["club"]: r for r in _read(path)["rows"]} if path.exists() else {}
    p2 = staging / "proposed" / GROUNDS_PR01B
    if p2.exists():
        rows.update({r["club"]: r for r in _read(p2)["rows"] if r["club"] in GROUND_ROW_PR01B})
    setup = {r["club"]: r for r in _read(staging / "proposed" / SETUP)}
    grounds = _read(staging / "grounds.json")
    by_id = {g["id"]: g for g in grounds}
    changed = {}
    for club, name in GROUND_NAMES_65.items():
        row, g = rows.get(club), by_id.get((setup.get(club) or {}).get("ground"))
        if not row or not g or g["name"] == name:
            continue
        g["name"] = name
        g["sources"] = list(g.get("sources") or []) + [s for s in row["sources"] if s not in (g.get("sources") or [])]
        g["notes"] = (g.get("notes", "") + f" ARG65-SQ-DATA: named '{name}' as the RP-ARG65G source prints the ground for 1965; "
                      f"capacity stays the band placeholder (no 1965 figure printed).").strip()
        if club == "boca-juniors":
            g["notes"] += (" PR-01b: official name in 1965 was 'Estadio de Boca Juniors' (en infobox 1940-86; 'Camilo Cichero' from 1986, "
                           "'Alberto J. Armando' from 27 Dec 2000); known as 'La Bombonera'. No capacity printed for 1960-70; placeholder.")
        changed[club] = name
    if write and changed:
        st.write(staging / "grounds.json", grounds)
    return changed


GROUNDS_H03ARG = "grounds_1965_RP-H03ARG.json"
GROUND_HISTORY_H03ARG = "ground_history_RP-H03ARG.json"
H03ARG_TAG = "H03ARG-DATA:"
# H03ARG-DATA (RP-H03ARG, verified rows only): the 1965 name where the pack's name is generated (a name printed with both
# reads; Boca, River and Independiente keep theirs, Racing/Vélez/Platense/San Lorenzo/Chacarita/Rosario Central print none).
H03ARG_NAMES = {
    "club-atletico-huracan-ground": "Estadio Jorge Newbery",
    "estudiantes-la-plata-ground": "Estadio del Club Estudiantes de La Plata",
    "gimnasia-y-esgrima-la-plata-ground": "Estadio del Club de Gimnasia y Esgrima La Plata",
    "newells-old-boys-ground": "Estadio Newell's Old Boys",
    "argentinos-juniors-ground": "Estadio Argentinos Juniors",
    "club-atletico-atlanta-ground": "Estadio del Club Atlético Atlanta",
    "banfield-athletic-club-ground": "Estadio del Club Atlético Banfield",
    "ferro-carril-oeste-ground": "Estadio del Club Ferro Carril Oeste",
    "club-atletico-lanus-ground": "Estadio Ciudad de Lanús",
}
# the opening year of every ground whose opening the page prints (Platense: 1917 is a rental start: none)
H03ARG_OPENED = {
    "boca-juniors-ground": 1940, "river-plate-buenos-aires-ground": 1938, "racing-club-avellaneda-ground": 1950,
    "club-atletico-independiente-ground": 1928, "san-lorenzo-de-almagro-ground": 1916, "velez-sarsfield-ground": 1943,
    "club-atletico-huracan-ground": 1947, "estudiantes-la-plata-ground": 1907, "gimnasia-y-esgrima-la-plata-ground": 1924,
    "newells-old-boys-ground": 1911, "rosario-central-ground": 1926, "argentinos-juniors-ground": 1940,
    "club-atletico-atlanta-ground": 1960, "banfield-athletic-club-ground": 1940, "chacarita-juniors-ground": 1945,
    "ferro-carril-oeste-ground": 1904, "club-atletico-lanus-ground": 1929,
}
# works before 1966 the pages print: (date, kind, name, places or None)
H03ARG_WORKS = {
    "boca-juniors-ground": [("1941-11-16", "stand", "second tier, north side (first modification)", None),
                            ("1953", "stand", "third tier (tercera bandeja), begun 1951, artificial lighting installed in the same works", None)],
    "river-plate-buenos-aires-ground": [("1958", "stand", "horseshoe closed in part (Sívori stand)", None)],
    "velez-sarsfield-ground": [("1944", "stand", "60 m stand", 10000),
                               ("1951-04-22", "stadium", "new, almost entirely concrete stadium", None)],
    "estudiantes-la-plata-ground": [("1962", "stand", "concrete covered platea (the wooden official stand burnt in 1960)", None)],
    "gimnasia-y-esgrima-la-plata-ground": [("1931", "stand", "covered official stand", None)],
    "newells-old-boys-ground": [("1918-07-09", "enlargement", "first enlargement", 10000), ("1919", "stand", "popular stand", None),
                                ("1925", "stand", "north end", None), ("1929", "stand", "visera stand", None),
                                ("1929-05-26", "stand", "west stand", None), ("1930", "stand", "north end in concrete", 30000)],
    "rosario-central-ground": [("1957", "stand", "first codo (north)", None), ("1963", "stand", "second codo", None)],
    "ferro-carril-oeste-ground": [("1931", "stand", "stand rebuilt after the fire", None)],
}
H03ARG_LIGHTS = {"club-atletico-atlanta-ground": ("1963-01", "floodlights inaugurated January 1963 (night pentagonal tournament); the board decided them in 1962")}
H03ARG_NOTES = {
    "boca-juniors-ground": "es long form of the name: 'Estadio del Club Atlético Boca Juniors' (es infobox 1940-1986, one read); the pack keeps 'Estadio de Boca Juniors' (en infobox). Opened 25 May 1940. Artificial lighting went in with the 1951-53 third tier (no switch-on date printed: the floodlight date stays the placeholder).",
    "river-plate-buenos-aires-ground": "Name 'Estadio Monumental' (es infobox 1938-1986, both reads); opened 25 May 1938 (the infobox also prints 26 May), built as a horseshoe, closed in part 1958. No 1965 record or capacity printed; the 99,739 of 18 May 1966 (Libertadores final) is a match attendance, note only.",
    "racing-club-avellaneda-ground": "Presidente Perón (from 1950); no 1965 name found, the pack name stays. Opened 3 Sep 1950. New light towers inaugurated 19 Dec 1966 (after the start: the floodlight date stays the placeholder).",
    "velez-sarsfield-ground": "No formal name printed before José Amalfitani (imposed 7 Dec 1968); 'Estadio de Liniers' is a 1943 caption only (one read). Opened 22 Apr 1943 (the page also prints 11 Apr).",
    "platense-ground": "The ground is the street ground of Manuela Pedraza y Crámer (tenure 1917-71, both reads); the page prints no formal name or opening date (1917 is the rental start), so the generated name and no opened year stay.",
    "san-lorenzo-de-almagro-ground": "Estadio del Club Atlético San Lorenzo de Almagro (el Gasómetro) as the es page prints it, no dated name: the pack name stays. Opened 7 May 1916.",
    "chacarita-juniors-ground": "Estadio del Club Atlético Chacarita Juniors is the only name printed, no dated name: the pack name stays. Opened 8 Jul 1945.",
    "rosario-central-ground": "'Originalmente, el estadio nunca tuvo nombre oficial' (es page): the pack name stays. Opened 14 Nov 1926.",
    "club-atletico-huracan-ground": "Opened by its first match 7 Sep 1947 (officially inaugurated 11 Nov 1949); renamed in 1967.",
    "club-atletico-independiente-ground": "Doble Visera opened 1928 (year only, inferred by the page). Match crowds 80,000 (12 Aug 1964), 65,000 (9 Sep 1964) and 45,000 (9 Apr 1965) are staged as match attendance, not a stated record.",
}


def apply_ground_data_h03arg(staging: Path = STAGING, write: bool = True) -> dict:
    """H03ARG-DATA: the verified RP-H03ARG facts on the staged Argentine grounds (1965 name where generated, opened year,
    works, a sourced floodlight date, notes) and the D67 floor: a ground whose generated capacity is below a staged
    match-attendance recordGate row (ground_history_RP-H03ARG.json, dated up to the pack's end year) takes
    gen_fill.capacity_for(record). Idempotent; a second run changes nothing. Returns {names, opened, works, lights, floors}."""
    import gen_fill  # noqa: E402
    rows = {r["ground"]: r for r in _read(staging / "proposed" / GROUNDS_H03ARG)["rows"]}
    hist = [r for r in _read(staging / "proposed" / GROUND_HISTORY_H03ARG)["rows"]]
    grounds = _read(staging / "grounds.json")
    setup_path = staging / "proposed" / SETUP
    setup = _read(setup_path)
    res = {"names": [], "opened": [], "works": [], "lights": [], "floors": []}

    def srcs(gid):
        return list(rows[gid]["sources"]) if gid in rows else []

    for g in grounds:
        gid = g["id"]
        if gid not in rows:
            continue
        if gid in H03ARG_NAMES and g["name"] != H03ARG_NAMES[gid]:
            g["name"] = H03ARG_NAMES[gid]
            res["names"].append(gid)
        if gid in H03ARG_OPENED and g.get("opened") != H03ARG_OPENED[gid]:
            g["opened"] = H03ARG_OPENED[gid]
            res["opened"].append(gid)
        if gid in H03ARG_WORKS and not g.get("works"):
            g["works"] = [{"date": d, "kind": k, "name": n, **({"places": p} if p else {}), "confidence": "medium", "sources": srcs(gid)}
                          for d, k, n, p in H03ARG_WORKS[gid]]
            res["works"].append(gid)
        if gid in H03ARG_LIGHTS and (g.get("floodlights") or {}).get("confidence") == "placeholder":
            d, why = H03ARG_LIGHTS[gid]
            g["floodlights"] = {"date": d, "confidence": "medium", "sources": srcs(gid), "notes": why}
            res["lights"].append(gid)
        rec = gen_fill.record_attendance(hist, gid, SEASON)
        if rec and isinstance(g.get("capacity"), int) and g["capacity"] < rec:
            cap, _basis = gen_fill.capacity_for(gid, SEASON, rec)
            old = g["capacity"]
            g["capacity"] = cap
            for s in setup:
                if s.get("ground") == gid:
                    s["capacity"] = cap
            g["notes"] = (g.get("notes", "") + f" H03ARG-DATA floor: capacity floored from {old} to {cap} (D67: staged match attendance {rec}, "
                          f"not a stated record; the capacity is otherwise still the band placeholder).").strip()
            res["floors"].append((gid, old, cap))
        if gid in H03ARG_NOTES and H03ARG_TAG not in g.get("notes", ""):
            g["notes"] = (g.get("notes", "") + f" {H03ARG_TAG} {H03ARG_NOTES[gid]} Source: {GROUNDS_H03ARG} (RP-H03ARG).").strip()
        elif H03ARG_TAG not in g.get("notes", "") and (gid in H03ARG_OPENED or gid in H03ARG_NAMES):
            g["notes"] = (g.get("notes", "") + f" {H03ARG_TAG} 1965 name and opening year as RP-H03ARG prints them (es/en Wikipedia ground "
                          f"article); no 1960-70 capacity printed, so the capacity stays the band placeholder.").strip()
    if write and any(res.values()):
        st.write(staging / "grounds.json", grounds)
        st.write(setup_path, setup)
    return res


ANCHORS_65 = GAME_DATA / "season-1965" / "staff" / "anchors.json"
ANX = "https://es.wikipedia.org/wiki/Anexo:Entrenadores_del_Club_Atl%C3%A9tico_"
# MGR65-DATA2: the AFA chronicle is PRIMARY over the es Anexo for Rosario Central and Independiente (RESEARCH_RP_ARG65M2.md,
# "Disagreements kept"). Rows as the file's, `person` = a man the pack already holds (verified or sourced on its own record),
# `start` = the man in post at the first round (no anchor). The AFA prints the dates of rounds 9 (25 May), 10 (29 May),
# 11 (13 Jun), 14 (27 Jun), 17 (18 Jul), 19 (19 Sep), 20 (26 Sep), 23 (17 Oct).
AFA_EXTRA = [
    {"club": "rosario-central", "nameAsPrinted": "José D'Amico", "person": "jose-damico-1914", "start": True,
     "from": "26 de abril de 1964", "to": "20 de junio de 1965", "source": [ANX + "Rosario_Central"],
     "note": "es Anexo (his cycle ends 20/06/1965); the AFA prints Bagnulo from round 14 (27 Jun)."},
    {"club": "rosario-central", "nameAsPrinted": "Víctor Hugo Bagnulo", "person": "victor-hugo-bagnulo-u",
     "from": "27 de junio de 1965", "to": "19 de septiembre de 1965", "source": [AFA_PDF, ANX + "Rosario_Central"],
     "note": "AFA chronicle prints Bagnulo in rounds 14-19 (27 Jun - 19 Sep), PRIMARY; the es Anexo prints him for one match (27 Jun, debut v Atlanta, lost 1-2)."},
    {"club": "rosario-central", "nameAsPrinted": "José María Casullo", "person": "jose-maria-casullo-u",
     "from": "26 de septiembre de 1965", "to": "19 de diciembre de 1965", "source": [AFA_PDF, ANX + "Rosario_Central"],
     "note": "AFA chronicle prints Casullo from round 20 (26 Sep) to the end (19 Dec); the es Anexo prints the same cycle."},
    {"club": "club-atletico-independiente", "nameAsPrinted": "Manuel Giudice", "person": "manuel-giudice-1917", "start": True,
     "from": "18 de abril de 1965", "to": "round 8 (before 25 May)", "source": [AFA_PDF, ANX + "Independiente"],
     "note": "AFA prints Giúdice in all the other rounds; the es Anexo prints him 1963-1966 only, without the breaks."},
    {"club": "club-atletico-independiente", "nameAsPrinted": "Antonio Mario Imbelloni",
     "from": "25 de mayo de 1965", "to": "29 de mayo de 1965", "source": [AFA_PDF],
     "note": "AFA chronicle prints Imbelloni in rounds 9-10 (25 - 29 May), PRIMARY; the es Anexo does not list him."},
    {"club": "club-atletico-independiente", "nameAsPrinted": "Manuel Giudice", "person": "manuel-giudice-1917",
     "from": "13 de junio de 1965", "to": "11 de julio de 1965", "source": [AFA_PDF],
     "note": "Giúdice again in rounds 11-16 (13 Jun - 11 Jul)."},
    {"club": "club-atletico-independiente", "nameAsPrinted": "Vicente De la Mata",
     "from": "18 de julio de 1965", "to": "12 de septiembre de 1965", "source": [AFA_PDF],
     "note": "AFA chronicle prints De la Mata in rounds 17-18 (18 Jul, 12 Sep), PRIMARY over the es Anexo; Giúdice is printed in rounds 11-16 before and again from round 19."},
    {"club": "club-atletico-independiente", "nameAsPrinted": "Manuel Giudice", "person": "manuel-giudice-1917",
     "from": "19 de septiembre de 1965", "to": "10 de octubre de 1965", "source": [AFA_PDF],
     "note": "Giúdice again in rounds 19-22 (19 Sep - 10 Oct)."},
    {"club": "club-atletico-independiente", "nameAsPrinted": "Vicente De la Mata",
     "from": "17 de octubre de 1965", "to": "19 de diciembre de 1965", "source": [AFA_PDF],
     "note": "AFA chronicle prints De la Mata in rounds 23-34 (17 Oct - 19 Dec), PRIMARY over the es Anexo."},
]


def _trim(note) -> str:
    """A row's note without the file's boilerplate sentence (source, 'NOT appointment/departure dates', no birth)."""
    t = str(note or "")
    return t.split("no person id matched.", 1)[-1].strip()


def _iso(text) -> str:
    y, m, d = _date(text)
    return f"{y:04d}-{m:02d}-{d:02d}"


def _stints(proposed: Path):
    """club -> (stints in date order, caretakers in date order, skipped rows): the M2 rows plus AFA_EXTRA. A stint is 2+
    consecutive printed rounds; a caretaker is one round or a broken spell; a two-man name is skipped."""
    out = {}
    rows = _stint_rows_65m2(proposed) + AFA_EXTRA
    for r in rows:
        stints, cares, skipped = out.setdefault(r["club"], ([], [], []))
        if names_two_men(r):
            skipped.append(r)
        elif is_caretaker(r):
            cares.append(r)
        else:
            stints.append(r)
    for stints, cares, _sk in out.values():
        stints.sort(key=lambda r: _date(r["from"]))
        cares.sort(key=lambda r: _date(r["from"]))
    return out


def apply_staff_anchors(staging: Path = STAGING, write: bool = True, anchors_path: Path = ANCHORS_65) -> dict:
    """MGR65-DATA2: the dated manager changes of the RP-ARG65M2 clubs (and Rosario Central, Independiente by the AFA chronicle)
    as STAFF-ANCHOR rows in the pack's staff/anchors.json (the build carries the file over). The man of round 1 is the club's
    manager in setup (apply_managers); every later stint of 2+ consecutive rounds is an anchor dated its first printed round;
    one-round or broken stints are only in the notes of the surrounding anchor. A man printed twice in the file under one
    name (Pizzuti, Acosta) is one person; every other new man is a NEW person by name as printed, never matched to an
    existing man on name + year. Rows of other clubs (Boca) stay as they are; a second run changes nothing."""
    proposed = staging / "proposed"
    setup = {r["club"]: r for r in _read(proposed / SETUP)}
    people = _read(staging / "people.json")
    by_id = {p["id"]: p for p in people}
    taken = set(by_id)
    core_people = fill_squad.CORE / "people.json"
    if core_people.exists():
        taken |= {p["id"] for p in _read(core_people)}
    retired = set()
    reg = fill_squad.CORE.parent / "season-1965" / "ids.json"
    if reg.exists():
        retired = set((_read(reg).get("retired") or {}).get("person") or [])
    stints_by_club = _stints(proposed)
    by_name = {}  # the printed name -> the man, for the men of round 1 (their person is the club's manager)
    for r in start_men_65m2(proposed).values():  # only the M2 file's men are one person by their printed name
        if r["club"] in setup:
            by_name.setdefault(_plain(r["nameAsPrinted"]), setup[r["club"]]["manager"])
    for p in people:
        tag = re.search(r"\[RP-ARG65M2 ([^\]]+)\]", p.get("notes") or "")
        if tag:
            by_name.setdefault(_plain(tag.group(1)), p["id"])
    old = _read(anchors_path) if anchors_path.exists() else []
    owned = set(stints_by_club) & set(setup)
    kept = [a for a in old if a.get("club") not in owned]
    made, new_people = [], []
    for club in sorted(owned):
        stints, cares, skipped = stints_by_club[club]
        prev = setup[club]["manager"]
        first_start = bool(stints) and bool(stints[0].get("start") or stints[0].get("from") == ROUND1)
        anchors = []
        for i, r in enumerate(stints):
            if i == 0 and first_start:
                continue
            key = _plain(r["nameAsPrinted"])
            pid = r.get("person") or by_name.get(key)
            if pid is None:
                first, last = split_name(r["nameAsPrinted"])
                rng = random.Random(f"fill_arg65_staff|{r['nameAsPrinted']}|{SEED}")
                born = YEAR - rng.randint(38, 58)
                p = _new_person(taken | retired, first, last, born,
                                f"Director tecnico of {club} from {r['from']} as printed by the AFA 1965 chronicle ({AFA_PDF}, "
                                f"'DT:' per match; {r['from']} to {r['to']}); new person by name as printed, never matched to an "
                                f"existing man on name + year (MGR65-DATA2, RP-ARG65M2). Birth year estimated {born}: placeholder "
                                f"(D30). [RP-ARG65M2 {r['nameAsPrinted']}]", list(r["source"]), False)
                taken.add(p["id"])
                people.append(p)
                by_id[p["id"]] = p
                new_people.append(p["id"])
                pid = p["id"]
                by_name[key] = pid
            if pid == prev:
                continue  # the same man again (a caretaker between): no change of man
            day = _iso(r["from"])
            slug = fill_arg65.slug(r["nameAsPrinted"])
            aid = f"staff-1965-{club}-secretary-{slug}"
            if any(a["id"] == aid for a in anchors) or any(a["id"] == aid for a in kept):
                aid += "-" + day[5:].replace("-", "")
            anchors.append({"id": aid, "date": day, "dateCertainty": "day", "club": club, "role": "secretary",
                            "outgoing": prev, "incoming": pid, "incomingName": r["nameAsPrinted"],
                            "confidence": "low", "sources": list(r["source"]),
                            "notes": f"STAFF-ANCHOR (RP-ARG65M2): {r['nameAsPrinted']} is printed as director tecnico from {r['from']} "
                                     f"(date of the first round printed, not an appointment day) to {r['to']}. {_trim(r.get('note'))}".strip()})
            prev = pid
        for c in cares + skipped:  # one-round, broken or two-man rows: notes of the surrounding anchor only
            day = _iso(c["from"])
            text = (f" Also printed (notes only, no anchor): {c['nameAsPrinted']}, {c['from']}"
                    + (f" to {c['to']}" if c["to"] != c["from"] else "") + f". {_trim(c.get('note'))}").rstrip()
            if names_two_men(c):
                text = (f" Skipped: {c['nameAsPrinted']} printed {c['from']} to {c['to']} (Francisco in round 1, Florencio after; "
                        f"the same man or not is undecided), so the club keeps its manager at the start.")
            if not anchors:
                continue
            host = [a for a in anchors if a["date"] <= day]
            tgt = host[-1] if host else anchors[0]
            tgt["notes"] += text
        made += anchors
    out = sorted(kept + made, key=lambda a: (a["club"], a["date"]))
    if write:
        if new_people:
            st.write_people(staging / "people.json", people)
        st.write(anchors_path, out)
    return {"anchors": made, "new_people": new_people}


# VERIFY-STAFF65b: the AFA-printed men MGR65-DATA2 / ARG65-03 created with a SEEDED placeholder birth, checked one by one on his own
# es.wikipedia article reached by a link (the club's "Anexo:Entrenadores" page). `confirm`: the article lists him as the club's coach
# in 1965 and prints one full birth date (the id year = that year); `link`: the same man as a staged record (the shared article, or the
# same name + his sourced full date + the same club, one candidate), merged into it; `unconfirmed`: no linked article lists him as
# that club's coach in 1965 (a red link, another man, or no 1965 spell): the seeded year stays a PLACEHOLDER (D30) and the id drops
# it (`-u`, the project's unknown-birth convention). Never matched on name + year; a re-run changes nothing.
ES = "https://es.wikipedia.org/wiki/"
MANAGER_IDENTITIES = [
    {"old": "manuel-giudice-1919", "do": "confirm", "born": "1917-12-10", "article": ES + "Manuel_G%C3%BAdice",
     "why": "Manuel Giúdice, b. 1917-12-10 Córdoba; the es article lists him as Independiente's coach 1963-1966 (photo 'entrenador de Independiente en 1965')"},
    {"old": "angel-tulio-zof-1923", "do": "confirm", "born": "1928-07-08", "article": ES + "%C3%81ngel_Tulio_Zof",
     "why": "Ángel Tulio Zof, b. 1928-07-08 Rosario; the es article lists Newell's Old Boys (1965-67), debut 13 June 1965 (reached from the Newell's Anexo)"},
    {"old": "juan-jose-pizzuti-1918", "do": "link", "keep": "juan-jose-pizzuti-1927", "printed": "Juan José Pizzuti",
     "article": ES + "Juan_Jos%C3%A9_Pizzuti",
     "why": "the SAME es article as the staged record (b. 1927-05-09): Chacarita 1964-65 ('a mediados de 1965 renunció'), Racing from September 1965"},
    {"old": "juan-carlos-lorenzo-1916", "do": "link", "keep": "juan-carlos-lorenzo-1922", "printed": "Juan Carlos Lorenzo",
     "born": "1922-10-27", "article": ES + "Juan_Carlos_Lorenzo",
     "why": "his es article (b. 1922-10-27) has the 1965 San Lorenzo row (20 matches) and FC Nancy 1952-54 as player; the staged record is the Nancy Coupe de France 1953 man, birth year 1922"},
    {"old": "jose-manuel-garcia-perez-1909", "do": "link", "keep": "jose-garcia-perez-1921", "printed": "José Manuel García Pérez",
     "article": ES + "Jos%C3%A9_Garc%C3%ADa_P%C3%A9rez_(futbolista)",
     "why": "es 'José García Pérez (futbolista)' (linked from the Racing Anexo for 1965; Racing player 1938-58, b. 1921-12-03) is the staged Racing man of the 1956 squad, same full date"},
    {"old": "victor-hugo-bagnulo-1915", "do": "rename_u",
     "why": "his own es article (Hugo Bagnulo) lists Rosario Central in 1965, but prints 23 July 1915 in the text and category 1916: no date is set, 1915 was one placeholder reading"},
    {"old": "jose-maria-casullo-1911", "do": "rename_u",
     "why": "his own es article lists Rosario Central again in 1965 but prints no birth date (infobox 'siglo XX'): 1911 was an estimate"},
    {"old": "alejandro-galan-u", "do": "confirm", "born": "1912-07-06", "article": ES + "Jim_Lopes",
     "why": "Alejandro Galán 'Jim Lopes/López' (the AFA prints the nickname), b. 1912-07-06 Buenos Aires; the es article, reached from the es category of Gimnasia y Esgrima La Plata coaches, lists Gimnasia y Esgrima La Plata 1964-1965 (the AFA prints him rounds 1-9, to 25 May)"},
    {"old": "antonio-faldutti-1926", "do": "unconfirmed", "why": "the es Independiente Anexo prints a Faldutti for 1966-67 as a red link: no article"},
    {"old": "antonio-mario-imbelloni-1908", "do": "unconfirmed", "why": "not on the es Independiente Anexo, no article reached"},
    {"old": "benicio-jose-acosta-1914", "do": "unconfirmed",
     "why": "the es 'Benicio Acosta' article lists Banfield 1960-62 and 1964, Chacarita 1963, Tigre in 1965: not Banfield or Chacarita in 1965, so not tied"},
    {"old": "emilio-baldonedo-1908", "do": "unconfirmed",
     "why": "es 'Emilio Baldonedo' (b. 1916-06-23) names Huracán only for youth divisions, no 1965 spell: not tied"},
    {"old": "ernesto-bernardo-cucchiaroni-1915", "do": "unconfirmed",
     "why": "es 'Ernesto Cucchiaroni' (b. 1927-11-16) lists no coaching spell or year: not tied (the staged footballer ernesto-cucchiaroni-1927 stays apart)"},
    {"old": "geronimo-diaz-1924", "do": "unconfirmed", "why": "red link on the es Newell's Anexo: no article"},
    {"old": "horacio-amable-torres-1917", "do": "unconfirmed", "why": "his es article (Anexo and category link) gives no year for Gimnasia and no full birth date (c. 1927): not tied"},
    {"old": "jose-antonio-morales-1927", "do": "unconfirmed", "why": "no linked article reached for Argentinos Juniors' 1965 coach"},
    {"old": "jose-damico-1919", "do": "unconfirmed",
     "why": "es 'José D'Amico' (b. 1914-03-11) lists Rosario Central 1964 (to mid-1965) and Banfield in 1966, not Banfield in 1965: not tied to jose-damico-1914"},
    {"old": "juan-carlos-gimenez-1912", "do": "unconfirmed", "why": "red link on the es Racing Anexo: no article"},
    {"old": "luis-raul-cardoso-1919", "do": "unconfirmed", "why": "no linked article reached for Atlanta's 1965 coach"},
    {"old": "nicolas-palma-1912", "do": "unconfirmed", "why": "the es Anexo link 'Nicolás Palma' is another (Chilean) man, per RESEARCH_RP_ARG65M2"},
    {"old": "roberto-resquin-u", "do": "confirm", "born": "1929-01-01", "article": ES + "Roberto_Resqu%C3%ADn",
     "why": "Roberto Resquín, b. 1 January 1929 Caballito; the es article, reached from the es category of San Lorenzo coaches, lists San Lorenzo '(65, 77 y 78)' (the AFA prints him rounds 5-14, 9 May - 27 Jun)"},
    {"old": "vicente-de-la-mata-1914", "do": "unconfirmed",
     "why": "es 'Vicente de la Mata' (b. 1918-01-15, staged as vicente-de-la-mata-1918) lists Independiente staff roles without years and no 1965 coaching: not tied"},
    # ARG-DEDUPE65 (WS PM): two -u men settled on a club-history page that itself names the club in 1965; `first`: the page leads the sources
    {"old": "antonio-mario-imbelloni-u", "do": "confirm", "born": "1924-08-25", "first": True,
     "article": "https://laferropedia.com/persona/antonio-mario-imbelloni-di-leo/", "site": "laferropedia.com profile",
     "why": "Antonio Mario Imbelloni Di Leo, b. 25 August 1924 Gerli; the profile states 'en 1965, a Independiente' and its full name is the AFA print; "
            "the date is the one his en.wikipedia article also gives; note: the en article omits Independiente; confidence unverified"},
    {"old": "geronimo-diaz-u", "do": "confirm", "born": "1905-10-13", "article": "https://cunadeases.com/2021/10/13/geronimo-diaz-el-oso/",
     "site": "cunadeases.com (Newell's history) profile",
     "why": "Gerónimo Díaz 'el Oso', b. 13 October 1905 Barrancas as printed; the page names Newell's in 1965 ('En 1965 regresa al Club la Bruja Raúl Belén, "
            "y el Oso Díaz comienza a mermar su participación', replaced by Celli) after his return for the 1964 tournament"},
    {"old": "antonio-faldutti-u", "do": "note",
     "why": "club-page evidence (cap.org.ar / El Gráfico 1965): at Platense from 22 Aug 1964, aged 36 in 1965; the birth year is NOT computed from that, "
            "the placeholder birth stays and the id stays -u"},
]


def apply_manager_identities(staging: Path = STAGING, write: bool = True, anchors_path: Path = ANCHORS_65) -> dict:
    """VERIFY-STAFF65b: apply MANAGER_IDENTITIES: rename / link / mark each seeded manager, record each id change as an applied
    row of proposed/dedupe.json (the pack build aliases the old id, keeping its number) and re-point the club setup, the staff
    anchors and every staged file. A man whose old id is gone is skipped, so a second run changes nothing."""
    people = _read(staging / "people.json")
    by_id = {p["id"]: p for p in people}
    taken = set(by_id)
    core_people = fill_squad.CORE / "people.json"
    if core_people.exists():
        taken |= {p["id"] for p in _read(core_people)}
    reg = fill_squad.CORE.parent / "season-1965" / "ids.json"
    if reg.exists():
        taken |= set((_read(reg).get("retired") or {}).get("person") or [])
    mapping, rows, gone = {}, [], set()
    for s in MANAGER_IDENTITIES:
        old = s["old"]
        if old not in by_id:
            continue
        p = by_id[old]
        stem = re.sub(r"-(\d{4}|u)$", "", old)
        if s["do"] == "note":
            tag = f" ARG-DEDUPE65 note: {s['why']}."
            if tag not in p.get("notes", ""):
                p["notes"] = (p.get("notes", "") + tag).strip()
                if write:
                    st.write_people(staging / "people.json", people)
            continue
        if s["do"] == "link":
            k = by_id[s["keep"]]
            for u in (s["article"], AFA_PDF):
                if u not in k["sources"]:
                    k["sources"].append(u)
            if s.get("born") and k.get("born") != s["born"]:
                k["born"], k["confidence"] = s["born"], "unverified"
            k["notes"] = (k.get("notes", "") + f" VERIFY-STAFF65b: also the director tecnico printed by the AFA 1965 chronicle as "
                          f"'{s['printed']}' (RP-ARG65M2; {s['why']}). [RP-ARG65M2 {s['printed']}]").strip()
            gone.add(old)
            mapping[old] = s["keep"]
            rows.append({"keep": s["keep"], "drop": old, "confidence": "certain", "sources": [s["article"]], "applied": True,
                         "notes": f"VERIFY-STAFF65b: same man ({s['why']})."})
            continue
        if s["do"] == "confirm":
            base = f"{stem}-{s['born'][:4]}"
            p["born"], p["confidence"] = s["born"], "unverified"
            p["sources"] = ([s["article"]] + list(p["sources"])) if s.get("first") else list(p["sources"]) + [s["article"]]
            p["notes"] = (p.get("notes", "") + f" VERIFY-STAFF65b: identity checked on his own {s.get('site', 'es.wikipedia article')} {s['article']} "
                          f"reached by a link; {s['why']}. Birth {s['born']} replaces the seeded placeholder; id year corrected from {old}.").strip()
        elif s["do"] == "rename_u":
            base = f"{stem}-u"
            p["notes"] = (p.get("notes", "") + f" ARG-IDS65: identity stays as checked, but the birth year {p['born']} in the id is a "
                          f"PLACEHOLDER, not a source ({s['why']}): the id drops the year ({old} -> -u).").strip()
        else:
            base = f"{stem}-u"
            p["notes"] = (p.get("notes", "") + f" VERIFY-STAFF65b: identity NOT confirmed ({s['why']}); the birth year {p['born']} is "
                          f"a seeded PLACEHOLDER (D30), not a source: the id drops the year ({old} -> -u).").strip()
        new, n = base, 1
        while new in taken:
            n += 1
            new = f"{base}{n}" if s["do"] in ("unconfirmed", "rename_u") else f"{base}-{n}"
        taken.add(new)
        p["id"] = new
        mapping[old] = new
        rows.append({"keep": new, "drop": old, "confidence": "certain", "sources": [s["article"]] if s.get("article") else list(p["sources"][-1:]), "applied": True,
                     "notes": f"VERIFY-STAFF65b: same man; the seeded birth year in the id was no source ({s['do']})."})
    if write and mapping:
        st.write_people(staging / "people.json", [p for p in people if p["id"] not in gone])
        dpath = staging / "proposed" / "dedupe.json"
        st.write(dpath, _read(dpath) + rows)
        for path in (staging / "proposed" / SETUP, anchors_path):
            data, _c = st._repoint(_read(path), mapping)
            st.write(path, data)
        st.repoint_merged(staging, mapping)
    return {"done": [(o, n) for o, n in mapping.items()]}


# ---------------------------------------------------------------------------------------------------------------------
# ARG65-LINEUP-DATA (producer, playtest 8 Dec): every man printed in the AFA 1965 1a Division line-ups (RP-ARG65S `players`)
# is a sourced man of his club's 1965 squad. A man already there (an overlap id, his identity row's article in a squad record's
# sources, or a squad record whose whole name is his printed name) gets the chronicle in his sources; any other man is a NEW
# line-up record (the staging `-1865` placeholder id and birth, FOLD65 renames and dates it in the pack) replacing ONE generated
# filler of his club, most starts first. Never a second record of a squad man, never a man in two squads, never a name link.
LU_TAG = "ARG65-LINEUP-DATA"
_PARTICLES = {"de", "da", "di", "del", "la", "las", "los", "san", "van", "von"}
# The page text: "Expulsado Piazza, arquero suplente de Ferro" and Ferro's line-up prints "A.S. Piazza"; Ferro's one Piazza of the
# line-ups is Rodolfo Piazza. Every other A.S. name stays undecided (WS PM rule: never infer a position).
AS_GOALKEEPERS = {("ferro-carril-oeste", "Rodolfo Piazza"): "page text: 'Expulsado Piazza, arquero suplente de Ferro'; Ferro's line-up prints 'A.S. Piazza'"}


def lineup_name(p: dict) -> tuple:
    """(firstName, lastName) of a line-up row: its own `first`/`last`; else the printed form, the surname from the first
    particle (De Gioia, De la Mata, San Lorenzo) or the last word; a printed '(h)' (hijo) is no part of the name."""
    if p.get("first") and p.get("last"):
        return p["first"], p["last"]
    toks = _tokens(p["printed"])
    for i in range(1, len(toks) - 1):
        if toks[i].lower() in _PARTICLES:
            return " ".join(toks[:i]), " ".join(toks[i:])
    return " ".join(toks[:-1]), toks[-1]


def lineup_men(proposed: Path = PROPOSED) -> list:
    """(club, row) of every RP-ARG65S line-up man, most starts first (then sub apps, then club and printed name)."""
    path = proposed / SQUADS_65S
    if not path.exists():
        return []
    out = [(c["club"], p) for c in _read(path).get("clubs") or [] for p in c.get("players") or []]
    out.sort(key=lambda x: (-int(x[1].get("starting_xi") or 0), -int(x[1].get("marked_substitute") or 0), x[0], x[1]["printed"]))
    return out


def _full(p: dict) -> str:
    return _plain(f"{p.get('firstName', '')} {p.get('lastName', '')}")


def _printed_forms(p: dict) -> set:
    return {_plain(" ".join(_tokens(x))) for x in [p["printed"], *(p.get("other_printed_forms") or [])]}


def _lu_note(club: str, p: dict) -> str:
    pages = ", ".join(map(str, p.get("source_pages_pdf") or []))
    return (f"{LU_TAG}: named in the AFA 1965 1a División line-ups ({club}, printed '{p['printed']}', {p.get('starting_xi', 0)} starts "
            f"and {p.get('marked_substitute', 0)} substitute appearances as printed; PDF pages {pages}; RP-ARG65S).")


def apply_lineup_men(staging: Path = STAGING, write: bool = True) -> dict:
    proposed = staging / "proposed"
    people, other_ids, retired = _known_people(staging)
    sq_path = staging / "seasons" / SEASON / "squads.json"
    squads = _read(sq_path)
    rows = {r["club"]: r for r in squads}
    wpath = proposed / "withdrawn.json"
    wd = _read(wpath) if wpath.exists() else {}
    taken = set(people) | other_ids | retired | set(wd.get("person") or {})
    overlaps = _overlaps(proposed)
    ident = {}
    for f in IDENTITY_FILES:
        if (proposed / f).exists():
            for r in _read(proposed / f)["identities"]:
                if r.get("article_url"):
                    ident[(r["club"], r["printed"])] = _url_key(r["article_url"])
    men = [(c, p) for c, p in lineup_men(proposed) if c in rows]
    by_form = {}  # printed form -> the clubs whose line-ups print it (one man is never in two squads)
    for c, p in men:
        for f in _printed_forms(p):
            by_form.setdefault(f, []).append((c, p))
    rep = {"clubs": {}, "added": [], "upgraded": [], "held": [], "retired": {}, "goalkeepers": []}

    def real(row):
        return sum(1 for m in row["players"] if m in people and people[m].get("generated") is not True and people[m].get("sources"))

    def births(row):
        return sum(1 for m in row["players"] if m in people and people[m].get("generated") is not True
                   and _FULL_DATE.match(str(people[m].get("born"))) and people[m].get("confidence") != "placeholder")

    for c in {c for c, _p in men}:
        rep["clubs"][c] = {"before": real(rows[c]), "births_before": births(rows[c]), "added": 0, "upgraded": 0, "held": 0}
    changed = False
    for club, p in men:
        row, cs = rows[club], rep["clubs"][club]
        squad = [m for m in row["players"] if m in people and people[m].get("generated") is not True]
        forms = _printed_forms(p)
        gk = AS_GOALKEEPERS.get((club, p["printed"]))

        def hold(why):
            cs["held"] += 1
            rep["held"].append((club, p["printed"], why))

        me = None
        ov = overlaps.get((p["printed"], club))
        if ov in squad:
            me = ov
        if me is None and (club, p["printed"]) in ident:
            me = next((m for m in squad if ident[(club, p["printed"])] in {_url_key(s) for s in people[m].get("sources") or []}), None)
        if me is None:
            me = next((m for m in squad if _full(people[m]) in forms), None)
        if me is not None:
            ex = people[me]
            if AFA_PDF not in ex.get("sources", []) or LU_TAG not in ex.get("notes", ""):
                ex["sources"] = list(ex.get("sources") or []) + ([AFA_PDF] if AFA_PDF not in (ex.get("sources") or []) else [])
                if LU_TAG not in ex.get("notes", ""):
                    ex["notes"] = (ex.get("notes", "") + " " + _lu_note(club, p)).strip()
                cs["upgraded"] += 1
                rep["upgraded"].append((club, p["printed"], me))
                changed = True
            if gk and row.get("positions", {}).get(me, {}).get("position") != "goalkeeper":
                row.setdefault("positions", {})[me] = {"position": "goalkeeper", "source": AFA_PDF}
                rep["goalkeepers"].append((club, p["printed"], me))
                changed = True
            continue
        twin = _same_man_in_squad(p, squad, people) or next(
            (_same_man_in_squad({"printed": f}, squad, people) for f in p.get("other_printed_forms") or []
             if _same_man_in_squad({"printed": f}, squad, people)), None)
        if twin:
            hold(f"a man of the squad, {twin}, has his first name and surname but not his whole printed name: no source ties "
                 f"them, never a second record")
            continue
        elsewhere = sorted({c for f in forms for c, _q in by_form.get(f, []) if c != club})
        if elsewhere:
            best = max(((c, q) for f in forms for c, q in by_form.get(f, [])),
                       key=lambda x: (int(x[1].get("starting_xi") or 0), int(x[1].get("marked_substitute") or 0), x[0] == club))
            if best[0] != club:
                hold(f"the same printed name is in the line-ups of {', '.join(elsewhere)} (more starts there): one man is never in "
                     f"two squads and no source ties the two (or tells them apart); undecided")
                continue
        other = sorted({r["club"] for r in squads if r["club"] != club for m in r["players"]
                        if m in people and people[m].get("generated") is not True and _full(people[m]) in forms})
        if other:
            hold(f"a man of the same whole name is in the 1965 squad of {', '.join(other)}: a different record (never linked by "
                 f"name), but one man is never in two squads; undecided")
            continue
        fillers = [m for m in row["players"] if people.get(m, {}).get("generated") is True]
        if not fillers:
            hold("no generated filler left to replace")
            continue
        pos = row.setdefault("positions", {})
        gone = next((m for m in fillers if pos.get(m, {}).get("position") == "goalkeeper"), fillers[0]) if gk else fillers[0]
        first, last = lineup_name(p)
        base = f"{fill_arg65.slug(first)}-{fill_arg65.slug(last)}-1865"
        pid, n = base, 2
        while pid in taken:
            pid, n = f"{base}-{n}", n + 1
        taken.add(pid)
        note = (_lu_note(club, p) + " Birth unprinted: year 1865 is the staging placeholder (the pack build renames the id and "
                "generates a placeholder date, FOLD65, D30). Position as the replaced generated slot unless printed.")
        if gk:
            note += f" Goalkeeper: {gk}."
        people[pid] = {"id": pid, "firstName": first, "lastName": last, "born": "1865", "country": "argentina",
                       "confidence": "placeholder", "sources": [AFA_PDF], "notes": note}
        row["players"][row["players"].index(gone)] = pid
        slot = pos.pop(gone, None)
        (row.get("ratings") or {}).pop(gone, None)
        if gk:
            pos[pid] = {"position": "goalkeeper", "source": AFA_PDF}
            rep["goalkeepers"].append((club, p["printed"], pid))
        elif slot:
            pos[pid] = slot
        people.pop(gone, None)
        wd.setdefault("person", {})[gone] = f"{club} generated filler replaced by {pid}, a man of the AFA 1965 line-ups ({LU_TAG})"
        rep["retired"][gone] = pid
        rep["added"].append((club, p["printed"], pid))
        cs["added"] += 1
        changed = True
    for c, cs in rep["clubs"].items():
        cs["after"], cs["births_after"] = real(rows[c]), births(rows[c])
        if cs["added"] and LU_TAG not in rows[c].get("notes", ""):
            rows[c]["notes"] = (rows[c].get("notes", "") + f" {LU_TAG}: the men of the AFA 1965 1a División line-ups replace "
                                f"generated fillers, most starts first (RP-ARG65S).").strip()
    as_men = []
    path = proposed / SQUADS_65S
    if path.exists():
        for c in _read(path).get("clubs") or []:
            for a in c.get("as_field_only") or []:
                as_men.append((c["club"], a["printed"], a.get("as_field_count")))
    rep["as_undecided"] = as_men
    if write and changed:
        st.write_people(staging / "people.json", list(people.values()))
        st.write(sq_path, squads)
        st.write(wpath, wd)
    return rep


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--dry-run", action="store_true")
    a = ap.parse_args(argv)
    res = build(write=not a.dry_run)
    pres = apply_presidents(write=not a.dry_run)
    print(f"PR-01a: {len(pres['changed'])} presidents changed ({', '.join(pres['changed'])}); conflicts: {sorted(pres['conflicts'])}")
    mg = apply_managers(write=not a.dry_run)
    print(f"MGR65-DATA: {len(mg['changed'])} managers changed ({', '.join(mg['changed'])}); conflicts: {sorted(mg['conflicts'])}")
    sa = apply_staff_anchors(write=not a.dry_run)
    print(f"MGR65-DATA2: {len(sa['anchors'])} staff anchors, {len(sa['new_people'])} new men")
    mi = apply_manager_identities(write=not a.dry_run)
    print(f"VERIFY-STAFF65b: {len(mi['done'])} manager ids settled ({', '.join(f'{o}->{n}' for o, n in mi['done'])})")
    sm = apply_squad_men(write=not a.dry_run)
    print(f"ARG65-SQ-LINK dupes merged: {apply_dupe_links(write=not a.dry_run)}")
    print(f"ground names (RP-ARG65G): {apply_ground_names(write=not a.dry_run)}")
    print(f"H03ARG-DATA: {apply_ground_data_h03arg(write=not a.dry_run)}")
    import fill_arg_grounds1  # noqa: E402  GROUNDS-ARG-DATA1: RES-ARG-GROUNDS-A/B facts on the pack grounds
    print(f"GROUNDS-ARG-DATA1: {fill_arg_grounds1.apply(write=not a.dry_run)}")
    import fill_arg_grounds2  # noqa: E402  GROUNDS-ARG-DATA2: RES-ARG-GROUNDS-A2 (Primera B grounds, dated crowds)
    print(f"GROUNDS-ARG-DATA2: {fill_arg_grounds2.apply(write=not a.dry_run)}")
    lu = apply_lineup_men(write=not a.dry_run)
    print(f"{LU_TAG}: {len(lu['added'])} new line-up men, {len(lu['upgraded'])} squad men given the chronicle, "
          f"{len(lu['held'])} held; goalkeepers (A.S.): {lu['goalkeepers']}")
    for c, pr, why in lu["held"]:
        print(f"  held {c}: {pr}: {why}")
    for c, cs in sorted(lu["clubs"].items()):
        print(f"  {c}: real {cs['before']} -> {cs['after']}, full births {cs['births_before']} -> {cs['births_after']} "
              f"(+{cs['added']} new, {cs['upgraded']} upgraded, held {cs['held']})")
    print(f"  A.S. undecided ({len(lu['as_undecided'])}): " + "; ".join(f"{c}: {pr} ({n})" for c, pr, n in lu["as_undecided"]))
    s7 = apply_s7_upgrades(write=not a.dry_run)
    print(f"{S7_TAG}: {len(s7['upgraded'])} line-up men upgraded, {len(s7['sourced'])} sourced only, {len(s7['held'])} held")
    for c, p, why in s7["held"]:
        print(f"  held {c}: {p}: {why}")
    import dedupe_same_man  # noqa: E402  ARG-DEDUPE65: the same-man rules run after every fill, so a re-fill keeps the links
    dd = dedupe_same_man.apply(STAGING, write=not a.dry_run)
    print(f"ARG-DEDUPE65: {len(dd['linked'])} same-man links, {len(dd['near'])} near-misses")
    print(f"{SQ_TAG}: {len(sm['added'])} new men, {len(sm['linked'])} linked, {len(sm['retired'])} fillers retired, {len(sm['held'])} held")
    for c, p, tw, srcs in sm.get("relinked", []):
        print(f"  linked {c}: {p} -> {tw} (+ {' + '.join(srcs)})")
    for c, p, who, was, born, srcs in sm.get("upgraded", []):
        print(f"  BIRTH65-ID {c}: {p} -> {who}: {was} -> {born} (+ {' + '.join(srcs)})")
    for c, p, who, why in sm.get("near_miss", []):
        print(f"  near-miss {c}: {p} ({who}): {why}")
    for c, why in ((c, f"{p}: {w}") for c, p, w in sm["held"]):
        print(f"  held {c}: {why}")
    for c, cs in sorted(sm["clubs"].items()):
        print(f"  {c}: +{cs['added']} new, {cs['linked_in_squad']} linked in squad, {cs['linked_added']} linked added, "
              f"-{cs['retired']} fillers, held {cs['held']}, sourced {cs['before']} -> {cs['after']} of 20")
    srcd = sum(1 for r in res.values() if r["managerSource"]["kind"] == "sourced")
    print(f"{len(res)} clubs: {srcd} sourced DTs, {len(res) - srcd} generated; bands "
          + ", ".join(f"{b[0]}={sum(1 for r in res.values() if r['band'] == b[0])}" for b in BANDS))
    return 0


if __name__ == "__main__":
    sys.exit(main())
