"""ARG67-08c (D85): the sourced 1967 Primera line-ups replace the carried-forward squads of the 1967 start pack.

    python tools/data/replace_arg67_squads.py [--hold RB3-ARG67SQR-HOLD] [--dry-run]
    python tools/data/replace_arg67_squads.py --forms 1968 1969 1970 1971      only merge one man's two printed names

Staging only. `incoming/<hold>/` holds, per club, every man printed in the club's 1967 AFA line-ups (RB3-ARG67SQR, identity rule:
every printed man is a NEW record named `<name>-<club>-1967`, born on the 1865 placeholder, no link to any other record). The club
already had a staged 1967 squad (ARG67-08's carried men), so a plain fold would union two squads and seat one man twice. Here the
held men are added to `people.json` (never an existing id) and each held club's row of `seasons/1967/squads.json` gets
exactly them: the carried men leave the row, their `positions` and `ratings` with them (their records stay in `people.json`; a
filler no squad names is simply not built). Each new man carries a placeholder rating banded by the club's strength percentile
(like the generated men, D30); a man the line-ups print as a bench goalkeeper (A.S.) gets the goalkeeper slot, sourced by the PDF.
No name matching: nothing is joined to any man of staging, core or another pack. Idempotent: a second run changes nothing.
A club the hold does not name keeps its carried squad (its row says so).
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
import fill_arg65  # noqa: E402
import fill_squad  # noqa: E402
import gen_fill  # noqa: E402
import staging as st  # noqa: E402

SEASON = "1967"
TAG = "ARG67-08c"
HOLD = "RB3-ARG67SQR-HOLD"
MARK = "RB3-ARG67SQR:"  # the note every held man starts with (also what fill_arg65 keeps: a printed man, not a name-match leftover)
# ARG-PAIRS-68: {id: id} two forms that are two men: one line-up prints both (a season's page is the evidence), never joined
TWO_MEN = {
    # 1970.pdf p. 83, San Martin (T) 3: "Raúl RODRIGUEZ" keeps goal and "Raúl Roberto RODRIGUEZ" comes on for Ferreyra (72m); also p. 61
    "raul-rodriguez-club-atletico-san-martin-tucuman-1970": "raul-roberto-rodriguez-club-atletico-san-martin-tucuman-1970",
}
CARRIED = "no sourced 1967 line-up squad: the carried-forward men of ARG67-08 stay (placeholder, D30)"


def _plain(s: str) -> str:
    s = unicodedata.normalize("NFKD", s or "").encode("ascii", "ignore").decode().lower()
    return re.sub(r"[^a-z ]", " ", s).split()


def printed_pairs(held_rows: list, held_people: list) -> dict:
    """BIG67-01: {short-name id: long-name id} for one man the line-ups print under two forms (Amadeo Carrizo / Amadeo Raul Carrizo)
    at one club: the same surname and a first name that is the start (whole words) of the other's. The longer form is kept.
    A short form that two different longer ones could claim is left alone (ambiguous)."""
    by_id = {p["id"]: p for p in held_people}
    out = {}
    for h in held_rows:
        men = [by_id[m] for m in h["players"] if m in by_id]
        men.sort(key=lambda p: -len(_plain(p["firstName"])))
        for i, short in enumerate(men):
            fs, ls = _plain(short["firstName"]), _plain(short["lastName"])
            longer = [p for p in men[:i] if _plain(p["lastName"]) == ls and len(_plain(p["firstName"])) > len(fs)
                      and _plain(p["firstName"])[:len(fs)] == fs]
            if longer and all(_plain(longer[0]["firstName"])[:len(_plain(q["firstName"]))] == _plain(q["firstName"]) for q in longer):
                if TWO_MEN.get(short["id"]) not in {p["id"] for p in longer}:
                    out[short["id"]] = longer[0]["id"]  # (one chain of forms; two different longer men = ambiguous, left alone)
    return out


def _merged(keep: dict, drop: dict, tag: str = "BIG67-01") -> dict:
    k = json.loads(json.dumps(keep))
    for src in drop.get("sources", []):
        if src not in k["sources"]:
            k["sources"].append(src)
    if f"{tag}: also printed" not in k["notes"]:
        k["notes"] += (f" {tag}: also printed as \"{drop['firstName']} {drop['lastName']}\" in other line-ups of the club (one man, "
                       f"{drop['id']} is merged into this record).")
        if "bench GK" in drop["notes"] and "bench GK" not in k["notes"]:
            k["notes"] += " Also a bench GK (A.S.)."
    return k


def _dedupe_rows(staging: Path, pairs: dict, by_held: dict, club_of: dict, season: str = SEASON, tag: str = f"BIG67-01 ({TAG})") -> None:
    path = staging / "proposed" / "dedupe.json"
    rows = st.read(path)
    have = {r.get("drop") for r in rows}
    for drop, keep in pairs.items():
        if drop in have:
            continue
        rows.append({"keep": keep, "drop": drop, "confidence": "certain", "sources": list(by_held[drop]["sources"]),
                     "squads": [{"season": season, "club": club_of[drop]}],
                     "notes": f"{tag}: one man printed under a short and a long name in the club's {season} line-ups.",
                     "applied": True})
    st.write(path, rows)


def replace(staging: Path = fill_squad.STAGING, hold: str = HOLD, write: bool = True) -> dict:
    """Returns {club: (men added, carried men removed)} for the held clubs."""
    base = staging / "incoming" / hold
    held_people = json.loads((base / "people.json").read_text(encoding="utf-8"))
    held_rows = json.loads((base / "seasons" / SEASON / "squads.json").read_text(encoding="utf-8"))
    people = json.loads((staging / "people.json").read_text(encoding="utf-8"))
    by_id = {p["id"]: p for p in people}
    taken = set(by_id) | {p["id"] for p in json.loads((fill_squad.CORE / "people.json").read_text(encoding="utf-8"))}
    taken |= fill_arg65.pack_people_ids()
    used = {m for h in held_rows for m in h["players"]}
    held_people = [p for p in held_people if p["id"] in used]  # a man of the held 1968 row is not a 1967 man
    pairs = printed_pairs(held_rows, held_people)  # BIG67-01: one man printed twice at a club is one record
    raw = {p["id"]: p for p in held_people}
    club_of = {m: h["club"] for h in held_rows for m in h["players"]}
    held_people = [_merged(p, next(raw[d] for d, k in pairs.items() if k == p["id"])) if p["id"] in pairs.values() else p
                   for p in held_people if p["id"] not in pairs]
    for h in held_rows:
        h["players"] = list(dict.fromkeys(pairs.get(m, m) for m in h["players"]))
    # FIX-ARG-REDS: the researched births (ARG67-BIRTHS-APPLY) ride on top of the held men, so a second run compares like with like
    import apply_arg67_births as births  # noqa: E402
    if (staging / births.CSV).is_file():
        ids = {p["id"] for p in held_people}
        births.apply(held_people, [r for r in births.rows(staging) if r["person_id"] in ids])
    for p in held_people:
        old = by_id.get(p["id"])
        if old is None:
            if p["id"] in taken:
                raise SystemExit(f"{p['id']}: the id is already a different man's (staging, core or a pack): the identity rule forbids a join")
            people.append(p)
            by_id[p["id"]] = p
        elif p["id"] in pairs.values() and old != p:
            old.clear()
            old.update(p)
        elif old != p:
            raise SystemExit(f"{p['id']}: staging holds a different record under this id")
    held_by = {p["id"]: p for p in held_people}
    sq_path = staging / "seasons" / SEASON / "squads.json"
    squads = json.loads(sq_path.read_text(encoding="utf-8"))
    rows = {r["club"]: r for r in squads}
    pct = gen_fill.load_strength(fill_arg65.STRENGTH)
    low = min(pct.values())
    out = {}
    for h in held_rows:
        club = h["club"]
        row = rows.get(club)
        if row is None:
            row = {"club": club, "players": [], "notes": ""}
            squads.append(row)
            rows[club] = row
        keep = [m for m in row["players"] if m in held_by]
        gone = [m for m in row["players"] if m not in held_by]
        p = pct.get(club, low)
        row["players"] = list(h["players"])
        positions = {m: v for m, v in (row.get("positions") or {}).items() if m in held_by}
        ratings = {m: v for m, v in (row.get("ratings") or {}).items() if m in held_by}
        for m in h["players"]:
            rec = held_by[m]
            if m not in ratings:
                ratings[m] = gen_fill.rating_for(m, SEASON, p)
            if m not in positions and "bench GK" in str(rec.get("notes") or ""):
                positions[m] = {"position": "goalkeeper", "source": rec["sources"][0]}
        row["positions"], row["ratings"] = positions, ratings
        row["notes"] = (f"{h['notes']} {TAG}: these printed men replace the {len(gone)} carried-forward ones (RB3-ARG67SQR-HOLD, identity rule: "
                        f"every man a new record, no join to any other); ratings are placeholders banded by the club's strength (D30).")
        out[club] = (len(h["players"]) - len(keep), len(gone))
    for r in squads:  # the clubs the hold does not name say so
        printed = any(str((by_id.get(m) or {}).get("notes") or "").startswith(MARK) for m in r["players"])
        if r["club"] not in out and not printed and CARRIED not in str(r.get("notes") or ""):
            r["notes"] = (str(r.get("notes") or "") + f" {TAG}: {CARRIED}.").strip()
    if write:
        people = [p for p in people if p["id"] not in pairs]
        _dedupe_rows(staging, pairs, raw, club_of)
        st.write(staging / "people.json", people)  # appended in the file's own order (the sorted writer would rewrite the whole file)
        st.write(sq_path, squads)
    return out


def merge_staged_forms(staging: Path = fill_squad.STAGING, write: bool = True, season: str = SEASON) -> dict:
    """BIG67-01: the same merge for every other staged 1967 club whose printed men (a RB3-ARG67 note) stand twice under a short and a
    long name (the clubs outside the replaced 29: San Lorenzo de Mar del Plata, Chaco For Ever...). ARG-PAIRS-68: the same for another
    season's staged line-ups (a RB3-ARG note). Returns {drop id: keep id}."""
    first = season == SEASON
    mark, tag = ("RB3-ARG67", "BIG67-01") if first else ("RB3-ARG", "ARG-PAIRS-68")
    people = json.loads((staging / "people.json").read_text(encoding="utf-8"))
    by_id = {p["id"]: p for p in people}
    sq_path = staging / "seasons" / season / "squads.json"
    squads = json.loads(sq_path.read_text(encoding="utf-8"))
    printed = [{"club": r["club"], "players": [m for m in r["players"] if str((by_id.get(m) or {}).get("notes") or "").startswith(mark)]}
               for r in squads]
    pairs = printed_pairs(printed, [by_id[m] for r in printed for m in r["players"]])
    if not pairs or not write:
        return pairs
    club_of = {m: r["club"] for r in printed for m in r["players"]}
    for drop, keep in pairs.items():
        by_id[keep].update(_merged(by_id[keep], by_id[drop], tag))
    for r in squads:
        if any(m in pairs for m in r["players"]):
            r["players"] = list(dict.fromkeys(pairs.get(m, m) for m in r["players"]))
            for key in ("positions", "ratings"):
                if isinstance(r.get(key), dict):
                    for m in [m for m in r[key] if m in pairs]:
                        v = r[key].pop(m)
                        if "bench GK" in by_id[m]["notes"] and key == "positions":
                            r[key].setdefault(pairs[m], v)
    _dedupe_rows(staging, pairs, by_id, club_of, season, f"BIG67-01 ({TAG})" if first else tag)
    st.write(staging / "people.json", [p for p in people if p["id"] not in pairs])
    st.write(sq_path, squads)
    return pairs


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--hold", default=HOLD)
    ap.add_argument("--dry-run", action="store_true")
    ap.add_argument("--forms", metavar="SEASON", nargs="+", help="only merge the short and long name forms of these staged seasons (ARG-PAIRS-68)")
    a = ap.parse_args(argv)
    if a.forms:
        for season in a.forms:
            for drop, keep in merge_staged_forms(write=not a.dry_run, season=season).items():
                print(f"{season}: {drop} -> {keep}")
        return 0
    out = replace(hold=a.hold, write=not a.dry_run)
    if not a.dry_run:
        merge_staged_forms()
    print(f"{TAG}: {len(out)} club-seasons replaced, {sum(v[0] for v in out.values())} men added, {sum(v[1] for v in out.values())} carried men removed")
    return 0


if __name__ == "__main__":
    sys.exit(main())
