#!/usr/bin/env python3
"""ARG-AI-2, W65-07: regenerate every CSV of futtoboru-core/src/main/resources/foreign/leagues.json from the researched seasons.

For each manifest entry, reads docs/data/results_<YEAR>_<data>.csv (league), results_<YEAR>_<data>_playoff.csv
(play-offs) and league_table_<YEAR>_<data>.csv (printed final tables), where <data> is each name of the entry's builder
field `data` (default: its country) in order and <YEAR> is 1902 or 1902-03 (an AM season is keyed by its start year).
For one year the first <data> with anything usable wins (Rio's and Sao Paulo's rival bodies: one league a year).
Club names come from the core and staging clubs.json (clubs of the entry's country).
Rows without goals or without a single date are not in the in-season table and are left out; a printed table is kept only
when every positioned row has all its numbers (a positions-only table is not a table the game can show), and a row
printed without a position is left out. Every researched season replaces a simulated one; ForeignLeagues derives its
last real year from the file. Argentina's CSV is byte-identical to the ARG-AI-2 builder's.
Usage: python tools/data/build_foreign.py [--check]
"""
import csv
import glob
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
DATA = ROOT / "docs" / "data"
RESOURCES = ROOT / "futtoboru-core" / "src" / "main" / "resources"
MANIFEST = RESOURCES / "foreign" / "leagues.json"
OUT = RESOURCES / "foreign" / "argentina.csv"
GAMEDATA = RESOURCES / "gamedata"
ARGENTINA = "argentine-primera-division"
NUMBERS = ("played", "won", "drawn", "lost", "gf", "ga", "points")
# ER66-06b (Q-ER66-7): from 1967 Argentina's year is two tournaments, researched as <kind>_<YEAR>_argentina-metropolitano
# and <kind>_<YEAR>_argentina-nacional; the Metropolitano is the year's season (m/p/t lines), the Nacional its second
# (nm/np/nt lines, the same fields; ForeignLeagues skips a prefix it does not read). A plain _argentina file of a split
# year is not read.
SPLIT_FROM = 1967
SPLIT_PARTS = (("metropolitano", ""), ("nacional", "n"))


def read_csv(path):
    with open(path, encoding="utf-8", newline="") as f:
        return list(csv.DictReader(f))


def manifest(path=MANIFEST):
    return json.loads(Path(path).read_text(encoding="utf-8"))


def club_names(country="argentina"):
    """-> (id -> name, id -> [(from, to or None, name)] from nameHistory) of one country's clubs."""
    names, history = {}, {}
    files = sorted(GAMEDATA.glob("**/clubs.json")) + [DATA / "staging" / "clubs.json"]
    for p in files:
        if not p.exists():
            continue
        for c in json.loads(p.read_text(encoding="utf-8")):
            if c.get("country") == country:
                if c["id"] not in names:
                    names[c["id"]] = c["name"]
                    history[c["id"]] = [(h["from"], h.get("to"), h["name"]) for h in c.get("nameHistory", [])
                                        if "from" in h]
    return names, history


def played(r):
    return all(r[k].strip() != "" for k in ("date", "home_goals", "away_goals"))


def dated(r):
    return re.fullmatch(r"\d{4}-\d\d-\d\d", r["date"].strip()) is not None


def season_files(data, key):
    """-> {start year: year label} of the result and table files of one <data> name."""
    out = {}
    for kind in ("results", "league_table"):
        for p in glob.glob(str(data / f"{kind}_*_{key}.csv")):
            m = re.search(rf"{kind}_((\d{{4}})(-\d{{2}})?)_{re.escape(key)}\.csv$", p)
            if m:
                out.setdefault(int(m.group(2)), m.group(1))
    return out


def table_rows(path):
    """The printed table's rows, or [] when a positioned row lacks a number."""
    rows = [r for r in read_csv(path) if r["pos"].strip().isdigit()]
    if any(r[k].strip() == "" for r in rows for k in NUMBERS):
        return []
    return rows


def season_lines(data, key, label, y, legacy):
    """-> (body lines, club ids used) of one season of one <data> name."""
    body, used = [], set()
    res = data / f"results_{label}_{key}.csv"
    if res.exists():
        for r in read_csv(res):
            if played(r) and (legacy or dated(r)):
                body.append(f"m,{y},{r['date']},{r['home_id']},{r['away_id']},{r['home_goals']},{r['away_goals']}")
                used.update((r["home_id"], r["away_id"]))
    po = data / f"results_{label}_{key}_playoff.csv"
    if po.exists():
        for r in read_csv(po):
            if played(r) and (legacy or dated(r)):
                body.append(f"p,{y},{r['date']},{r['home_id']},{r['away_id']},{r['home_goals']},{r['away_goals']}")
                used.update((r["home_id"], r["away_id"]))
    lt = data / f"league_table_{label}_{key}.csv"
    if lt.exists():
        for r in (read_csv(lt) if legacy else table_rows(lt)):
            body.append(",".join(["t", str(y), r["pos"], r["club_id"], r["played"], r["won"], r["drawn"],
                                  r["lost"], r["gf"], r["ga"], r["points"]]))
            used.add(r["club_id"])
    return body, used


def split_years(data, key):
    """ER66-06b: -> the split years (1967 on) with a results file of either tournament."""
    years = set()
    for part, _ in SPLIT_PARTS:
        years |= {y for y, lab in season_files(data, f"{key}-{part}").items()
                  if y >= SPLIT_FROM and (data / f"results_{lab}_{key}-{part}.csv").exists()}
    return years


def split_lines(data, key, y, legacy):
    """ER66-06b: -> (body lines, club ids used) of one split year: the Metropolitano, then the Nacional (prefix n)."""
    body, used = [], set()
    for part, prefix in SPLIT_PARTS:
        k = f"{key}-{part}"
        label = season_files(data, k).get(y)
        if label is None:
            continue
        lines, u = season_lines(data, k, label, y, legacy)
        body += [prefix + line for line in lines]
        used |= u
    return body, used


def build_league(entry, data=DATA, names=None, history=None):
    """-> the CSV text of one manifest entry."""
    keys = entry.get("data") or [entry["country"]]
    legacy = entry["id"] == ARGENTINA  # ARG-AI-2: years of the result files only, tables as printed
    if names is None:
        names, history = club_names(entry["country"])
    history = history or {}
    files = {k: season_files(data, k) for k in keys}
    if legacy:
        files = {k: {y: lab for y, lab in v.items() if (data / f"results_{lab}_{k}.csv").exists()}
                 for k, v in files.items()}
    split = {y for k in keys for y in split_years(data, k)} if legacy else set()
    years = sorted({y for v in files.values() for y in v} | split)
    body, used, ys, from_keys = [], set(), [], []
    for y in years:
        if legacy and y >= SPLIT_FROM:  # ER66-06b: the two tournaments' files, never the plain year's
            for k in keys:
                lines, u = split_lines(data, k, y, legacy)
                if lines:
                    body += lines
                    used |= u
                    ys.append(y)
                    break
            continue
        for k in keys:
            if y in files[k]:
                lines, u = season_lines(data, k, files[k][y], y, legacy)
                if lines:
                    body += lines
                    used |= u
                    ys.append(y)
                    if k not in from_keys:
                        from_keys.append(k)
                    break
    if not ys:
        raise SystemExit(f"{entry['id']}: no usable season in docs/data for {keys}")
    missing = sorted(i for i in used if i not in names)
    if missing:
        raise SystemExit(f"{entry['id']}: no club name in clubs.json for: {missing}")
    if legacy:
        first = (f"# ARG-AI: the real Argentine Primera Division {ys[0]}-{ys[-1]} (RSSSF, es/en Wikipedia; sources in "
                 "docs/data/*_argentina.csv). GENERATED by tools/data/build_foreign.py: do not edit.")
    else:
        first = (f"# W65-07: the real seasons of {entry['id']} {ys[0]}-{ys[-1]} (sources in "
                 + ", ".join(f"docs/data/*_{k}.csv" for k in from_keys)
                 + "). GENERATED by tools/data/build_foreign.py: do not edit.")
    head = [
        first,
        "# m,season,date,home,away,hg,ag = league match | p = play-off match | t,season,pos,club,P,W,D,L,GF,GA,Pts = printed final table | n,club,name | y,club,from,to,name = the name in force from..to (inclusive, to blank = on)",
    ]
    names_in_force = []  # y,club,from,to,name: the name in force from..to (inclusive) when it differs from n
    for i in sorted(used):
        for frm, to, name in sorted(history.get(i, [])):
            if frm <= ys[-1] and (to is None or to >= ys[0]):
                names_in_force.append(f"y,{i},{frm},{'' if to is None else to},{name}")
    lines = head + [f"n,{i},{names[i]}" for i in sorted(used)] + names_in_force + body
    return "\n".join(lines) + "\n"


def first_year(text):
    """-> the first season of a built CSV."""
    return min(int(l.split(",")[1]) for l in text.splitlines() if l[:2] in ("m,", "p,", "t,"))


def build(data=DATA, names=None, history=None):
    """ARG-AI-2: Argentina's CSV (kept for its tests)."""
    return build_league({"id": ARGENTINA, "country": "argentina"}, data, names, history)


def main():
    stale = 0
    for e in manifest():
        out = RESOURCES / e["resource"]
        text = build_league(e)
        if "--check" in sys.argv:
            if not out.exists() or out.read_text(encoding="utf-8") != text:
                print(f"{e['resource']} is out of date: run python tools/data/build_foreign.py")
                stale = 1
            continue
        out.write_text(text, encoding="utf-8", newline="\n")
        print(f"wrote {out} ({len(text.splitlines())} lines, from {first_year(text)})")
    return stale


if __name__ == "__main__":
    sys.exit(main())
