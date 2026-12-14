"""ARG67-PRES-A (D85, D97): the sourced comision presidents of the 1967 start, promoted from the folded research.

    python tools/data/apply_presidents_67.py [--dry-run]

Reads `proposed/presidents_1967_72_RP-PR67.json` (RP-PR67) and `proposed/club_presidents_1965_72_RB3-ARG-CLUBGOV.json`
(RB3-ARG-CLUBGOV, for the clubs RP-PR67 lacks) and writes `proposed/club_setup_ARG67-PRES.json`: one `{club, president,
presidentSource}` row per club with a printed president for the 1967 season. `build_start_pack.SETUP_FILES["1967"]` merges
it last, so it wins over the generated president of club_setup_ARG67-08 / ER66-06c / ARG67-19 without touching the 1965
pack's rows. A club with no such row keeps its generated president (placeholder, D30).
A row covers 1967 when its printed `from` year <= 1967 <= its printed `to` year. Several men: the one whose printed
term began earliest was in post when the season opened on 3 March 1967 (year-level pages); equal starts or a row the research
marks `conflict` decide nothing (the generated man stays), except the PM decisions of PR-01b (Boca: Armando).
A man the 1965 setup already names as sourced president of the same club (same printed name) keeps his 1965 person; any other
is a NEW person by name as printed, never matched to an existing man on name + year, birth year estimated (placeholder, D30).
He is a real historical man: `generated` is absent, so no corruption path ever reaches him (D89, D110: Exposure/office holders
tempt only `generated` men). Deterministic; a second run changes nothing.
"""
from __future__ import annotations

import argparse
import json
import random
import re
import sys
import unicodedata
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import fill_arg65_people as p65  # noqa: E402
import staging as st  # noqa: E402

YEAR = 1967
SEED = 1967
STAGING = st.DEFAULT_STAGING
PROPOSED = STAGING / "proposed"
OUT = "club_setup_ARG67-PRES.json"
RP = "presidents_1967_72_RP-PR67.json"
RB3 = "club_presidents_1965_72_RB3-ARG-CLUBGOV.json"
# RP-PR67's short club ids -> the setup's club ids
CLUB_ID = {"racing-club": "racing-club-avellaneda", "independiente": "club-atletico-independiente",
           "river-plate": "river-plate-buenos-aires", "san-lorenzo": "san-lorenzo-de-almagro",
           "lanus": "club-atletico-lanus", "huracan": "club-atletico-huracan", "atlanta": "club-atletico-atlanta",
           "club-atletico-banfield": "banfield-athletic-club", "deportivo-espanol": "deportivo-espanol-buenos-aires",
           "union-santa-fe": "club-atletico-union-santa-fe", "quilmes": "quilmes-cricket-club",
           "belgrano-cordoba": "club-atletico-belgrano",
           "central-cordoba-santiago-del-estero": "club-atletico-central-cordoba-santiago-del-estero"}
RB3_ONLY = ("talleres-cordoba", "instituto-atletico-central-cordoba")  # clubs RP-PR67 does not cover
SURNAME = {"jose rodriguez vazquez": ("José", "Rodríguez Vázquez")}  # a two-word surname (the splitter takes the last word)
DECIDED = {"boca-juniors": "alberto j. armando"}  # PR-01b (PM decision): three sources agree, the unlabelled Zappino line is no row


def _read(p: Path):
    return json.loads(p.read_text(encoding="utf-8"))


def fold(text: str) -> str:
    return "".join(c for c in unicodedata.normalize("NFD", str(text).lower()) if unicodedata.category(c) != "Mn").strip()


def rows(proposed: Path = PROPOSED, people: dict = None) -> dict:
    """club (setup id) -> the printed rows with a name, as {name, from, to, source, confidence, note, conflict}"""
    out = {}
    for r in _read(proposed / RP)["rows"]:
        if r.get("name") and r.get("role") == "presidente":
            out.setdefault(CLUB_ID.get(r["club"], r["club"]), []).append(r)
    for r in _read(proposed / RB3):
        if r["club"] in RB3_ONLY and r.get("person") in people:
            p = people[r["person"]]
            out.setdefault(r["club"], []).append({**r, "name": f"{p['firstName']} {p['lastName']}"})
    return out


def pick(club: str, rs: list):
    """The row of the man in post at the 1967 opening, or None (no row covers, or the research is in conflict)"""
    cov = []
    for r in rs:
        f, t = p65._years(r.get("from")), p65._years(r.get("to"))
        if f and t and f[0] <= YEAR <= t[-1] and r.get("confidence") not in ("conflict", "gap"):
            cov.append(r)
    names = {fold(r["name"]) for r in cov}
    if DECIDED.get(club) in names and len(names) >= 1:
        return next(r for r in cov if fold(r["name"]) == DECIDED[club])
    if len(names) == 1:
        return cov[0]
    starts = sorted(cov, key=lambda r: p65._years(r["from"])[0])
    if len(starts) > 1 and p65._years(starts[0]["from"])[0] < p65._years(starts[1]["from"])[0]:
        return starts[0]
    return None


def build(staging: Path = STAGING, write: bool = True) -> dict:
    proposed = staging / "proposed"
    people = _read(staging / "people.json")
    by_id = {p["id"]: p for p in people}
    taken = set(by_id)
    core = p65.fill_squad.CORE / "people.json"
    if core.exists():
        taken |= {p["id"] for p in _read(core)}
    old65 = {r["club"]: r for r in _read(proposed / "club_setup_ARG65-03.json")}
    setups = {}
    for f in ("club_setup_ARG67-08.json", "club_setup_ER66-06c.json", "club_setup_ARG67-19.json", "club_setup_ARG67-17.json"):
        for r in _read(proposed / f):
            setups.setdefault(r["club"], r)
    out_path = proposed / OUT
    out = []
    added = []
    for club, rs in sorted(rows(proposed, by_id).items()):
        r = pick(club, rs)
        if r is None or club not in setups:
            continue
        pid = None
        o65 = old65.get(club)
        if o65 and o65["presidentSource"].get("kind") == "sourced":
            q = by_id[o65["president"]]
            a_, b_ = fold(f"{q['firstName']} {q['lastName']}").split(), fold(r["name"]).split()
            if a_ == b_ or (a_[0], a_[-1]) == (b_[0], b_[-1]):  # "Italo Pedro Gimenez" is "Italo Gimenez" of the same office
                pid = q["id"]
        if pid is None:
            first, last = SURNAME.get(fold(r["name"])) or p65.split_name(r["name"].strip())
            rng = random.Random(f"apply_presidents_67|{club}|{SEED}")
            born = YEAR - rng.randint(42, 66)
            note = (f"President of the comision directiva of {club} in {YEAR} as printed by {r['source'][0]} "
                    f"('{r['name']}', {r.get('from')} to {r.get('to')}); new person by name as printed, never matched to an "
                    f"existing man on name + year (ARG67-PRES-A). Birth year estimated {born}: placeholder (D30).")
            if r.get("note"):
                note += f" Source note: {r['note']}"
            known = next((x for x in people if x["id"].startswith(f"{p65.fill_arg65.slug(first)}-{p65.fill_arg65.slug(last)}-")
                          and club in " ".join(x.get("notes", "")) and "ARG67-PRES-A" in x.get("notes", "")), None)
            if known:
                pid = known["id"]
            else:
                p = p65._new_person(taken, first, last, born, note, list(r["source"]), False)
                people.append(p)
                by_id[p["id"]] = p
                pid = p["id"]
                added.append(pid)
        out.append({"club": club, "president": pid,
                    "presidentSource": {"kind": "sourced", "from": r.get("from"), "to": r.get("to"),
                                        "sources": list(r["source"]), "confidence": r.get("confidence", "single-source")}})
    if write:
        st.write(staging / "people.json", people)  # append order: the file is not id-sorted (a sort would rewrite it all)
        st.write(out_path, out)
    return {"sourced": len(out), "added": added, "rows": out}


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("--dry-run", action="store_true")
    res = build(write=not ap.parse_args().dry_run)
    print(f"{res['sourced']} sourced presidents, {len(res['added'])} new people")
