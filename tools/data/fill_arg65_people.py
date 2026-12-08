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
SETUP = "club_setup_ARG65-03.json"
CURRENCY = "ars-mn"
SOURCE = fill_arg65.SOURCE
TAG_SETUP = "ARG65-03 generated placeholder (D30): m$n band values, tools/data/fill_arg65_people.py"

# band 1 = strongest quarter of the Argentine clubs by `percentile_world`. Values are placeholders (D30): 1965 m$n, an
# opening balance, an annual wage bill and a socio count; capacity and floodlights by band.
BANDS = (
    # band, min percentile, balance, wageBill (a year), socios, capacity centre, floodlight chance
    (1, 75.0, 12_000_000, 45_000_000, 60_000, 55_000, 1.0),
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


def sourced_presidents(proposed: Path = PROPOSED, clubs=None) -> tuple:
    """PR-01a: (club -> the staged `presidente` row whose printed years cover 1965, conflicts: club -> its rows).
    A row covers 1965 only when its printed `from` is <= 1965 AND its printed `to` is >= 1965: a start year with no end
    year does not cover. Two covering rows naming different men disagree, and so does a row whose note names a second man for an overlapping
    term: none is taken, the club is listed."""
    found = {}
    for path in sorted(proposed.glob("chairmen_*.json")):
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
        if len({r["name"].strip().lower() for r in rows}) > 1 or any(names_second_man(r) for r in rows):
            conflicts[c] = rows
        else:
            out[c] = rows[0]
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
    parts = printed.split()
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
    sourced = sourced_managers(staging / "proposed", set(clubs))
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


def _gen_man(rng, taken: set, pool: dict, notes: str, age: int) -> dict:
    while True:
        first, last = names.draw(pool, YEAR - age, rng)
        pid = f"{fill_arg65.slug(first)}-{fill_arg65.slug(last)}-{YEAR - age}"
        if pid not in taken:
            break
    return _new_person(taken, first, last, YEAR - age, notes + " Name from the game's Argentine pool (core/names, RG-1b); birth year estimated.", [SOURCE], True)


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--dry-run", action="store_true")
    a = ap.parse_args(argv)
    res = build(write=not a.dry_run)
    pres = apply_presidents(write=not a.dry_run)
    print(f"PR-01a: {len(pres['changed'])} presidents changed ({', '.join(pres['changed'])}); conflicts: {sorted(pres['conflicts'])}")
    srcd = sum(1 for r in res.values() if r["managerSource"]["kind"] == "sourced")
    print(f"{len(res)} clubs: {srcd} sourced DTs, {len(res) - srcd} generated; bands "
          + ", ".join(f"{b[0]}={sum(1 for r in res.values() if r['band'] == b[0])}" for b in BANDS))
    return 0


if __name__ == "__main__":
    sys.exit(main())
