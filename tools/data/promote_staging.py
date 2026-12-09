"""Prototype (D44, T-02): what promoting the staging pack into gamedata/core would do. Dry run only; never writes core.

Merges staging into a temp copy of core (the `staging.py validate` merge), numbers the new records with the
assign_ids logic in memory (no registry is written), and writes ONE report file (default
docs/data/staging/promotion_report.md): new/replaced records per file, the runtime numbers they would get, records
that need a schema change first (docs/design/STAGING_SCHEMA_PROPOSALS.md), squads under 11, placeholder counts, and
draft competitions entries parsed from the league tables in RESEARCH_*.md (markdown tables with Club + Pts columns,
and prose rows `1 Club [P] W-D-L GF-GA Pts; ...`). Tables in other shapes are skipped and listed as such.

Usage:  python tools/data/promote_staging.py --dry-run [--staging DIR] [--root DIR] [--out FILE]
"""
from __future__ import annotations

import argparse
import collections
import datetime
import json
import re
import sys
import tempfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import assign_ids  # noqa: E402
import staging as st  # noqa: E402
import validate  # noqa: E402

UK = {"england", "scotland", "wales", "ireland"}
SEASON = re.compile(r"\b(1[89]\d\d(?:-(?:\d{4}|\d{2}))?)\b")
ENTRY = re.compile(r"^(?:=?\d{1,2}\s+)?(?P<club>[A-Z0-9][\w.'&()\- ]*?[A-Za-z.')])\s+"
                   r"(?:(?P<p>\d{1,2})(?:\s+games)?,?\s+)?(?P<w>\d{1,2})[- ](?P<d>\d{1,2})[- ](?P<l>\d{1,2})\s+"
                   r"(?P<gf>\d{1,3})[- ](?P<ga>\d{1,3})\s+(?:\d+\.\d+\s+)?(?P<pts>\d{1,3})\b(?!\.\d)")
RANK_LINE = re.compile(r"^=?\d{1,2}\s+[A-Z0-9]")
MIN_ROWS = 3


# ---------------------------------------------------------------------------------------------------------- tables
def norm(name: str) -> str:
    s = name.lower().replace("&", " and ")
    s = re.sub(r"\([^)]*\)", " ", s)
    s = re.sub(r"[^a-z0-9 ]+", " ", s.replace("'", ""))
    s = re.sub(r"\b(f ?c|a ?f ?c|football club)\b", " ", s)
    return " ".join(s.split())


def club_index(clubs: list[dict]) -> dict[str, str]:
    idx: dict[str, str] = {}
    for c in clubs:
        cid = c.get("id")
        for name in (c.get("name"), c.get("fullName"), (cid or "").replace("-", " ")):
            if name and norm(name) not in idx:
                idx[norm(name)] = cid
    return idx


def match_club(name: str, idx: dict[str, str]) -> str | None:
    """Exact normalised name, else the one club whose name starts with it ("Racing" -> Racing Club); else None."""
    n = norm(name)
    if n in idx:
        return idx[n]
    hits = {cid for key, cid in idx.items() if key.startswith(n + " ")}
    return hits.pop() if len(hits) == 1 else None


def clean_name(text: str) -> str:
    text = re.sub(r"\([^)]*\)", " ", text)
    text = SEASON.sub(" ", text)
    text = re.sub(r"\b(final tables?|tables?|first incarnation|research)\b", " ", text, flags=re.I)
    text = re.sub(r"^[#\s\-:]+|[\s\-:,;.]+$", "", " ".join(text.split()))
    return text.strip()


def heading_context(headings: list[tuple[int, str]]) -> tuple[str | None, str]:
    """(season from the nearest heading that names one, competition name from the nearest useful heading)."""
    season, name = None, ""
    for _lvl, text in reversed(headings):
        if season is None:
            m = SEASON.search(re.sub(r"\([^)]*\)", " ", text))  # "(founded 1889; ...)" is not a season
            season = m.group(1) if m else None
        if not name and _lvl >= 2:
            name = clean_name(text)
    return season, name


def continues(line: str) -> bool:
    """A wrapped line of a prose table: indented (a bullet's continuation), or starting with a rank or a `(note)`."""
    s = line.strip()
    if not s or s.startswith(("- ", "#", "|")):
        return False
    return line[:1].isspace() or bool(RANK_LINE.match(s)) or s.startswith("(")


def parse_tables(path: Path) -> tuple[list[dict], list[str]]:
    """League tables of one RESEARCH file: [{name, season, heading, rows: [{club, p, w, d, l, gf, ga, pts}]}]."""
    lines = path.read_text(encoding="utf-8").splitlines()
    tables, skipped, headings = [], [], []
    title = next((ln.lstrip("# ").strip() for ln in lines if ln.startswith("# ")), path.stem)
    i = 0
    while i < len(lines):
        ln = lines[i].rstrip()
        if ln.startswith("#"):
            lvl = len(ln) - len(ln.lstrip("#"))
            headings = [h for h in headings if h[0] < lvl] + [(lvl, ln.lstrip("# ").strip())]
            i += 1
            continue
        # markdown table: header, separator, rows
        if ln.startswith("|") and i + 1 < len(lines) and re.match(r"^\|[\s:|-]+\|\s*$", lines[i + 1]):
            cols = [c.strip().lower() for c in ln.strip("|").split("|")]
            rows_raw, j = [], i + 2
            while j < len(lines) and lines[j].startswith("|"):
                rows_raw.append([c.strip() for c in lines[j].strip().strip("|").split("|")])
                j += 1
            ci = next((cols.index(c) for c in ("club", "team") if c in cols), None)
            pi = next((cols.index(c) for c in ("pts", "points") if c in cols), None)
            season, name = heading_context(headings)
            if ci is None or pi is None:
                skipped.append(f"{path.name}: table under `{name or title}` has no Club/Pts columns")
            else:
                def col(r, key):
                    k = next((cols.index(c) for c in key if c in cols), None)
                    return int(r[k]) if k is not None and k < len(r) and r[k].isdigit() else None
                rows = [{"club": r[ci], "p": col(r, ("p", "pld")), "w": col(r, ("w",)), "d": col(r, ("d",)),
                         "l": col(r, ("l",)), "gf": col(r, ("gf", "f")), "ga": col(r, ("ga", "a")),
                         "pts": col(r, ("pts", "points"))} for r in rows_raw if len(r) > max(ci, pi)]
                if len(rows) >= MIN_ROWS:
                    tables.append({"name": name, "season": season, "heading": name, "title": title, "rows": rows})
            i = j
            continue
        # prose rows: one block = the line plus continuation lines that start with a rank
        block, j = ln.strip(), i + 1
        while j < len(lines) and continues(lines[j]):
            block += " " + lines[j].strip()
            j += 1
        block = re.sub(r"^[-*]\s+", "", block)
        chunks = [c.strip() for c in block.split(";")]
        prefix, rows = "", []
        if chunks and not ENTRY.match(chunks[0]) and ": " in chunks[0]:
            prefix, chunks[0] = chunks[0].split(": ", 1)
        for c in chunks:
            m = ENTRY.match(c)
            if m:
                rows.append({"club": m.group("club").strip(), **{k: int(m.group(k)) if m.group(k) else None
                                                                for k in ("p", "w", "d", "l", "gf", "ga", "pts")}})
        if len(rows) >= MIN_ROWS:
            hs, hn = heading_context(headings)
            m = SEASON.search(prefix)
            label = clean_name(prefix)
            tables.append({"name": label if label and not label[0].isdigit() else hn,
                           "season": m.group(1) if m else hs, "heading": hn, "title": title, "rows": rows})
        elif len(rows) > 0 and len(chunks) >= MIN_ROWS:
            skipped.append(f"{path.name}: partial table under `{heading_context(headings)[1] or title}` "
                           f"({len(rows)} full rows of {len(chunks)})")
        i = j
    return tables, skipped


def draft_competitions(staging: Path, clubs: list[dict]) -> tuple[list[dict], list[str], int, int]:
    """Draft competitions.json entries (one per file + competition name) with seasons, champion and members."""
    idx = club_index(clubs)
    drafts: dict[tuple[str, str], dict] = {}
    skipped: list[str] = []
    matched = total = 0
    for f in sorted(staging.glob("RESEARCH_*.md")):
        tables, sk = parse_tables(f)
        skipped += sk
        for t in tables:
            name = t["name"] or t["heading"] or t["title"]
            key = (f.name, name)
            d = drafts.setdefault(key, {
                "id": re.sub(r"[^a-z0-9]+", "-", name.lower()).strip("-") or "competition",
                "name": name, "type": "LEAGUE", "draft": True, "context": t["title"],
                "sources": [f"docs/data/staging/{f.name}"], "seasons": {}})
            ids, unmatched = [], []
            for r in t["rows"]:
                total += 1
                cid = match_club(r["club"], idx)
                if cid:
                    matched += 1
                    ids.append(cid)
                else:
                    unmatched.append(r["club"])
            top = t["rows"][0]
            d["seasons"][t["season"] or "?"] = {
                "clubs": len(t["rows"]), "champion": match_club(top["club"], idx) or f"? {top['club']}",
                "members": ids, "unmatched": unmatched}
    return list(drafts.values()), skipped, matched, total


# ---------------------------------------------------------------------------------------------------------- report
def load(path: Path, empty):
    return st.read(path) if path.exists() else empty


def numbers_in_memory(root: Path) -> dict[str, list[int]]:
    """kind -> runtime numbers the new records would get (assign_ids logic, nothing written)."""
    out: dict[str, list[int]] = collections.defaultdict(list)
    for line in assign_ids.assign(root, write=False, strict=False):
        m = re.match(r"^\S+ (\S+) `[^`]*` -> (\d+)$", line)
        if m:
            out[m.group(1)].append(int(m.group(2)))
    return out


def analyse(staging: Path, core_root: Path) -> dict:
    with tempfile.TemporaryDirectory(prefix="futtoboru-promote-") as t:
        errors, plan, root = st.build(staging, core_root, Path(t))
        numbers = numbers_in_memory(root)
        reg = st.read(core_root / "core" / "ids.json")
    core = core_root / "core"
    people = load(staging / "people.json", [])
    core_clubs = load(core / "clubs.json", [])
    clubs = load(staging / "clubs.json", [])
    club_ids = {c.get("id") for c in clubs} | {c.get("id") for c in core_clubs}
    officials = load(staging / "proposed" / "officials.json", [])
    events = load(staging / "era" / "events.json", [])
    grounds = load(staging / "grounds.json", [])
    seasons = {}
    for d in sorted(p for p in (staging / "seasons").iterdir() if p.is_dir()) if (staging / "seasons").exists() else []:
        sq = load(d / "squads.json", [])
        has_season = (d / "season.json").exists() or (core / "seasons" / d.name / "season.json").exists()
        seasons[d.name] = {"squads": len(sq), "under11": sum(len(x.get("players", [])) < 11 for x in sq),
                           "noPositions": sum(not x.get("positions") for x in sq),
                           "noGround": sum(not x.get("ground") for x in sq), "seasonJson": has_season,
                           "calendarYear": bool(re.fullmatch(r"\d{4}", d.name))}
    texts = {}
    for f in sorted(staging.glob("text/*/history.json")):
        lang = f.parent.name
        n = sum(len(v) for v in load(f, {}).values() if isinstance(v, dict))
        texts[lang] = {"entries": n, "coreHasLang": (core / "text" / lang).exists(), "merged": lang == "en"}
    proposed = {}
    for f in sorted((staging / "proposed").glob("*.json")) if (staging / "proposed").exists() else []:
        data = load(f, [])
        rows = data if isinstance(data, list) else data.get("corrections", []) if isinstance(data, dict) else []
        proposed[f.name] = {"rows": len(rows), "unapplied": sum(1 for r in rows if isinstance(r, dict)
                                                                and r.get("applied") is not True)}
    drafts, skipped, matched, total = draft_competitions(staging, clubs + core_clubs)
    return {
        "errors": errors, "plan": plan, "numbers": numbers, "registry": {"range": reg["range"], "next": reg["next"]},
        "people": {
            "staged": len(people),
            "placeholder": sum(p.get("confidence") == "placeholder" for p in people),
            "unverified": sum(p.get("confidence") == "unverified" for p in people),
            "id1865": sum(bool(re.search(r"-1865(-\d+)?$", p.get("id", ""))) for p in people),
            "id1865RealBirth": sum(bool(re.search(r"-1865(-\d+)?$", p.get("id", "")))
                                   and not str(p.get("born", "")).startswith("1865") for p in people),
            "yearOnlyBirth": sum(bool(re.fullmatch(r"\d{4}", str(p.get("born", ""))) ) for p in people),
            "noFirstName": sum(not p.get("firstName") for p in people)},
        "schema": {
            "places": len(load(staging / "places.json", [])),
            "officials": len(officials),
            "officialBodies": sum(1 for o in officials if (o.get("club") or o.get("body")) not in club_ids),
            "officialFreeRoles": sum(1 for o in officials if not st.SLUG.match(str(o.get("role", "")))),
            "groundCoordsInNotes": sum(1 for g in grounds if re.search(r"[Cc]oordinates", json.dumps(g))),
            "pressAbroad": sum(1 for e in events if e.get("authority") == "press"
                               and set((e.get("scope") or {}).get("countries", [])) - UK),
            "seasonsWithoutSeasonJson": sorted(s for s, v in seasons.items() if not v["seasonJson"]),
            "calendarYearSeasons": sorted(s for s, v in seasons.items() if v["calendarYear"])},
        "seasons": seasons, "texts": texts, "proposed": proposed,
        "competitions": {"drafts": drafts, "skipped": skipped, "matched": matched, "rows": total},
    }


def span(nums: list[int]) -> str:
    return f"{min(nums)}-{max(nums)}" if nums else "-"


def render(a: dict) -> str:
    today = datetime.date.today().isoformat()
    out = [f"# Promotion report (dry run, {today})", "",
           "Generated by `python tools/data/promote_staging.py --dry-run` (T-02 prototype, D44). Nothing was written to "
           "`gamedata/core`; this file is the only output. Schema items refer to "
           "`docs/design/STAGING_SCHEMA_PROPOSALS.md`.", ""]
    if a["errors"]:
        out += ["## Merge errors (fix before any promotion)"] + [f"- {e}" for e in a["errors"]] + [""]
    out += ["## New records per file", "| File | Add | Replace |", "|---|---|---|"]
    for f, d in sorted(a["plan"].items()):
        out.append(f"| `{f}` | {len(d['add'])} | {len(d['replace'])} |")
    nums = a["numbers"]
    allnums = [n for v in nums.values() for n in v]
    reg = a["registry"]
    out += ["", "## Runtime numbers (`core/ids.json`, assigned in memory)",
            f"Core range {reg['range'][0]}-{reg['range'][1]}, next free {reg['next']}. Promotion would hand out "
            f"{len(allnums)} numbers ({span(allnums)}); left in the range after it: "
            f"{reg['range'][1] - (max(allnums) if allnums else reg['next'] - 1)}.", "",
            "| Kind | New numbers | Span |", "|---|---|---|"]
    for k, v in sorted(nums.items(), key=lambda e: min(e[1])):
        out.append(f"| {k} | {len(v)} | {span(v)} |")
    s = a["schema"]
    out += ["", "## Records that need a schema change first",
            f"- places.json: {s['places']} places (new kind `place`, proposal 2; not numbered above)",
            f"- proposed/officials.json: {s['officials']} rows (new kind `official`, proposal 3); "
            f"{s['officialBodies']} name a body in `club`, {s['officialFreeRoles']} have a free-text role",
            f"- grounds: {s['groundCoordsInNotes']} carry coordinates in `notes` (proposal 4)",
            f"- era events: {s['pressAbroad']} `press` events scoped outside the UK (authorities, proposal 5)",
            f"- seasons without a `season.json` (their squads would not load, proposal 6): "
            f"{len(s['seasonsWithoutSeasonJson'])} of {len(a['seasons'])}",
            f"- calendar-year seasons (proposal 6): {len(s['calendarYearSeasons'])} "
            f"({', '.join(s['calendarYearSeasons'][:3])}{' ...' if len(s['calendarYearSeasons']) > 3 else ''})"]
    for lang, t in sorted(a["texts"].items()):
        if not t["merged"]:
            out.append(f"- text/{lang}/history.json: {t['entries']} entries, not merged by the validator"
                       + ("" if t["coreHasLang"] else f" (core has no `{lang}` texts yet)"))
    out += ["", "## Squads (proposal 7)", "| Season | Squads | Under 11 | No positions | No ground | season.json |",
            "|---|---|---|---|---|---|"]
    tot = collections.Counter()
    for season, v in a["seasons"].items():
        tot.update({k: v[k] for k in ("squads", "under11", "noPositions", "noGround")})
        out.append(f"| {season} | {v['squads']} | {v['under11']} | {v['noPositions']} | {v['noGround']} | "
                   f"{'yes' if v['seasonJson'] else 'no'} |")
    out.append(f"| **all** | {tot['squads']} | {tot['under11']} | {tot['noPositions']} | {tot['noGround']} | |")
    p = a["people"]
    out += ["", "## Placeholders",
            f"- staged people: {p['staged']} ({p['unverified']} unverified, {p['placeholder']} placeholder)",
            f"- ids ending in `-1865`: {p['id1865']} ({p['id1865RealBirth']} of them now have a sourced birth in "
            f"another year; proposal 1)",
            f"- birth given as a year only: {p['yearOnlyBirth']}; no first name: {p['noFirstName']}"]
    out += ["", "## Proposed files (not promoted by themselves)", "| File | Rows | Not applied |", "|---|---|---|"]
    for f, v in a["proposed"].items():
        out.append(f"| `proposed/{f}` | {v['rows']} | {v['unapplied']} |")
    c = a["competitions"]
    out += ["", "## Draft competitions (from RESEARCH_*.md tables)",
            f"{len(c['drafts'])} drafts, {sum(len(d['seasons']) for d in c['drafts'])} season tables, "
            f"{c['matched']} of {c['rows']} table rows matched to a club id. Names and ids are guesses from the "
            "headings: a PM names them before anything enters `competitions.json`. `seasons`, `draft` and `context` "
            "are not core fields.", "",
            "| Draft id | From | Seasons | Champions |", "|---|---|---|---|"]
    for d in c["drafts"]:
        champs = ", ".join(f"{s}: {v['champion']}" for s, v in d["seasons"].items())
        out.append(f"| `{d['id']}` | {d['sources'][0].rsplit('/', 1)[-1]} | {len(d['seasons'])} | {champs} |")
    if c["skipped"]:
        out += ["", "Skipped (format not parsed):"] + [f"- {x}" for x in c["skipped"]]
    out += ["", "```json", json.dumps(c["drafts"], indent=2, ensure_ascii=False), "```", ""]
    return "\n".join(out)


def main(argv: list[str] | None = None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--dry-run", action="store_true", help="required: the only mode of this prototype")
    ap.add_argument("--staging", type=Path, default=st.DEFAULT_STAGING)
    ap.add_argument("--root", type=Path, default=validate.DEFAULT_ROOT, help="the gamedata folder holding core")
    ap.add_argument("--out", type=Path, help="report file (default: <staging>/promotion_report.md)")
    args = ap.parse_args(argv)
    if not args.dry_run:
        print("ERROR   only --dry-run exists: this prototype never writes gamedata/core")
        return 2
    out = (args.out or args.staging / "promotion_report.md").resolve()
    root = args.root.resolve()
    if out == root or root in out.parents:
        print(f"ERROR   the report may not be written under {root}")
        return 2
    a = analyse(args.staging, args.root)
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(render(a), encoding="utf-8", newline="\n")
    print(f"report: {out} ({sum(len(d['add']) for d in a['plan'].values())} new records, "
          f"{len(a['competitions']['drafts'])} draft competitions, {len(a['errors'])} merge errors)")
    return 1 if a["errors"] else 0


if __name__ == "__main__":
    sys.exit(main())
