#!/usr/bin/env python3
"""RG-1a (D75, docs/design/REGENS.md §6.1 and §11): name pools per country and birth decade, built from the record.

Reads every shipped pack's people.json (gamedata/index.txt order) and the staging pack (docs/data/staging/people.json),
skips generated fillers (D65 label) and counts first and last names per country and birth decade. A (country, decade)
bucket comes from the packs when any pack holds a man for it, else from staging (`origin: "staging"`); a pack bucket of
fewer than MIN_BUCKET men takes the staging men of that bucket too (`origin: "packs+staging"`). A first name is
its first given name ("William Edward" -> "William"); initials ("J.", "J. H.") are never a name. A country gets a file
when it has at least MIN_PEOPLE usable men in all.

`barred` lists every full name ("First Last", first given name) of a sourced man in any country that the file's own
pools could draw (first name in some decade's firstNames, last name in some decade's lastNames): a generator must
re-draw a name equal to one of them, compared case-insensitively (D72 Q3, REGENS §5.5).

RG-1b: hand-made era pools in tools/data/name_pools/*.json (`country`, `birthDecades`, `firstNames`, `lastNames`; invented
combinations, no real men) are folded in as staging sources: each name adds weight 1 to its country's listed decades
(`origin` becomes packs+staging over a packs bucket; a decade they open alone has `people` 0). They never enter `barred`.

Writes gamedata/core/names/<country>.json (one record) and lists the files in core/pack.json. Output is deterministic:
the same inputs give byte-identical files. NameGenerator (game) and tools/data/name_pool.py (fillers) read them.
Usage: python tools/data/build_name_pools.py [--check]
"""
import json
import re
import sys
from collections import Counter, defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
GAMEDATA = ROOT / "futtoboru-core" / "src" / "main" / "resources" / "gamedata"
STAGING = ROOT / "docs" / "data" / "staging" / "people.json"
FEMALE = Path(__file__).resolve().parent / "name_pools_female"  # SUCC-12: female first names, sourced per country
FEMALE_SOURCE = "compiled from general knowledge, not read from a list; verify (SUCC-12 research)"
FEMALE_DECADES =range(1850, 1970, 10)  # birth decades a woman's name is drawn for (1850s-1960s)
EXTRA = Path(__file__).resolve().parent / "name_pools"  # RG-1b: hand-made era pools folded in (staging sources)
MIN_PEOPLE = 25
MIN_BUCKET = 30
TOOL = "tools/data/build_name_pools.py"
BAR_RULE = ("a drawn full name (first name + ' ' + last name) equal to an entry of `barred`, ignoring case, is "
            "re-drawn: it is a sourced man's name")
FAMOUS_COACHES = Path(__file__).resolve().parent / "famous_coach_surnames.json"  # JUJ-07: hand list per country
OFFICIAL_FILES = ("presidents_*.json", "chairmen_*.json", "afa_officeholders_*.json")  # POL-BAR, in staging/proposed
OFFICIAL_ID = re.compile(r"(president|chairman|secretary|treasurer|afa)")
INITIAL = re.compile(r"^\w\.?$")
NAME = re.compile(r"^[^\W\d_]+(?:['’\- ][^\W\d_]+)*$")
YEAR = re.compile(r"^(\d{4})")


def is_generated(p: dict) -> bool:
    """D65 label (same as validate.is_labelled_generated)."""
    return (p.get("generated") is True or str(p.get("notes", "")).lower().startswith("generated")
            or str(p.get("source", "")).lower().startswith("generated"))


def first_name(raw) -> str | None:
    """The first given name, or None for an initial / empty."""
    if not isinstance(raw, str):
        return None
    tokens = raw.split()
    if not tokens or INITIAL.match(tokens[0]) or not NAME.match(tokens[0]):
        return None
    return tokens[0]


def last_name(raw) -> str | None:
    if not isinstance(raw, str):
        return None
    name = " ".join(raw.split())
    if not name or INITIAL.match(name) or not NAME.match(name):
        return None
    return name


def decade(born) -> int | None:
    m = YEAR.match(born) if isinstance(born, str) else None
    return int(m.group(1)) // 10 * 10 if m else None


def is_placeholder_birth(p: dict) -> bool:
    """Staging's "no birth printed" year: confidence `placeholder` and a born of 1865 (bare year or 1865-01-01).
    The year says nothing about the man, so he never enters a decade."""
    born = p.get("born")
    return (p.get("confidence") == "placeholder" and isinstance(born, str)
            and born in ("1865", "1865-01-01"))


def usable(p: dict):
    """(country, decade, first, last) of a sourced man, or None."""
    if not isinstance(p, dict) or is_generated(p) or is_placeholder_birth(p):
        return None
    c, d = p.get("country"), decade(p.get("born"))
    f, l = first_name(p.get("firstName")), last_name(p.get("lastName"))
    if not isinstance(c, str) or d is None or f is None or l is None:
        return None
    return c, d, f, l


def name_splits(full) -> list:
    """(first, last) candidates of a printed full name: its first given name with every tail of the other
    non-initial words ("Santiago Saccol" -> [(Santiago, Saccol)]; "Raul H. Colombo" -> [(Raul, Colombo)])."""
    if not isinstance(full, str):
        return []
    toks = [t for t in full.split() if not INITIAL.match(t) and NAME.match(t)]
    if len(toks) < 2:
        return []
    return [(toks[0], " ".join(toks[i:])) for i in range(1, len(toks))]


def official_names(gamedata: Path = GAMEDATA, staging: Path = STAGING) -> list:
    """POL-BAR (D89): (first, last) of every real president, chairman, secretary and association office-holder in the
    record, with or without a birth date: people of the packs and staging that hold an office or whose id says so,
    the name rows of the staged president/chairman files (`proposed/` beside the staging people) and the AFA
    office-holder people. A generated official never carries one of these full names (`barred`)."""
    out = []
    people = pack_people(gamedata) + (read_people(staging) if staging.exists() else [])
    for p in people:
        if isinstance(p, dict) and not is_generated(p) and (p.get("office") or OFFICIAL_ID.search(str(p.get("id", "")))):
            f, l = first_name(p.get("firstName")), last_name(p.get("lastName"))
            if f and l:
                out.append((f, l))
    proposed = staging.parent / "proposed"
    for pattern in OFFICIAL_FILES:
        for f in sorted(proposed.glob(pattern)) if proposed.exists() else []:
            doc = json.loads(f.read_text(encoding="utf-8"))
            if not isinstance(doc, dict):
                continue
            for r in doc.get("rows", []):
                out.extend(name_splits(r.get("name")))
            for r in doc.get("people", []):
                if isinstance(r, dict) and r.get("firstName") and r.get("lastName"):
                    out.extend(name_splits(f"{r['firstName']} {r['lastName']}"))
    return out


def read_people(path: Path) -> list:
    data = json.loads(path.read_text(encoding="utf-8"))
    return data if isinstance(data, list) else []


def pack_people(gamedata: Path = GAMEDATA) -> list:
    """Every pack's people in index.txt order, first record per id."""
    packs = [l.strip() for l in (gamedata / "index.txt").read_text(encoding="utf-8").splitlines()
             if l.strip() and not l.startswith("#")]
    seen, out = set(), []
    for pack in packs:
        f = gamedata / pack / "people.json"
        if not f.exists():
            continue
        for p in read_people(f):
            pid = p.get("id") if isinstance(p, dict) else None
            if pid in seen:
                continue
            seen.add(pid)
            out.append(p)
    return out


def read_extras(folder: Path = EXTRA) -> list:
    """The hand-made era pools, file-name order."""
    return [json.loads(f.read_text(encoding="utf-8")) for f in sorted(folder.glob("*.json"))] if folder.exists() else []


def read_famous(path: Path = FAMOUS_COACHES) -> dict:
    """JUJ-07: country -> surnames of famous real coaches (keys starting with _ are comments)."""
    if not path.exists():
        return {}
    return {k: v for k, v in json.loads(path.read_text(encoding="utf-8")).items() if not k.startswith("_")}


def read_female(folder: Path = FEMALE) -> list:
    """SUCC-12: the female first-name tables, file-name order."""
    return [json.loads(f.read_text(encoding="utf-8")) for f in sorted(folder.glob("*.json"))] if folder.exists() else []


def female_rows(table: dict) -> list:
    """SUCC-12 (D83 Q-1, D30): one row per birth decade 1850s-1960s. A decade the table lists keeps its source; any
    other takes the nearest listed decade (the earlier on a tie) and is `placeholder`. A table whose source starts
    with `placeholder` is placeholder throughout. Weight = rank (best first gets the most)."""
    listed = {int(k): v for k, v in table["decades"].items()}
    rows = []
    for d in FEMALE_DECADES:
        a = min(listed, key=lambda k: (abs(k - d), k))
        names = listed[a]
        # nobody read a published list: the table's `source` is only the list to verify against (SUCC-12 research)
        weights_ = {n: len(names) - i for i, n in enumerate(names)}
        got = table.get("sourced", {}).get(str(d))
        if got and a == d:  # NAMESF-DATA: checked against a published list; the row's note says which sample
            rows.append({"decade": d, "source": got["source"], "confidence": "verified", "notes": got["note"],
                         "firstNames": weights_})
            continue
        rows.append({"decade": d, "source": FEMALE_SOURCE if a == d else f"{FEMALE_SOURCE}; the {a}s list stands in",
                     "confidence": "placeholder", "firstNames": weights_})
    return rows


def build(packs: list, staging: list, countries: set, min_people: int = MIN_PEOPLE, min_bucket: int = MIN_BUCKET,
          extras: list = (), female: list = (), officials: list = ()) -> dict:
    """country -> name_pool record."""
    buckets = {"packs": defaultdict(list), "staging": defaultdict(list)}
    everyone = list(officials)  # (first, last) of every sourced man (and real office-holder), for the bar
    seen = set()
    for origin, people in (("packs", packs), ("staging", staging)):
        for p in people:
            u = usable(p)
            if u is None:
                continue
            c, d, f, l = u
            everyone.append((f, l))
            if origin == "staging" and p.get("id") in seen:
                continue  # a staging copy of a pack man
            seen.add(p.get("id"))
            buckets[origin][(c, d)].append((f, l))
    chosen = defaultdict(dict)  # country -> decade -> (origin, men)
    for (c, d), men in buckets["packs"].items():
        if c in countries:
            chosen[c][d] = ("packs", men)
    for (c, d), men in buckets["staging"].items():
        if c not in countries:
            continue
        if d not in chosen[c]:
            chosen[c][d] = ("staging", men)
        elif len(chosen[c][d][1]) < min_bucket:
            chosen[c][d] = ("packs+staging", chosen[c][d][1] + men)
    out = {}
    for c in sorted(chosen):
        decs = chosen[c]
        if sum(len(m) for _o, m in decs.values()) < min_people:
            continue
        added = defaultdict(lambda: (Counter(), Counter()))  # decade -> extra (firsts, lasts)
        for x in extras:
            if x.get("country") != c:
                continue
            for d in x.get("birthDecades", []):
                added[d][0].update(n for n in x.get("firstNames", []) if NAME.match(n))
                added[d][1].update(n for n in x.get("lastNames", []) if NAME.match(n))
        firsts, lasts, rows = set(), set(), []
        for d in sorted(set(decs) | set(added)):
            origin, men = decs.get(d, ("staging", []))
            fc, lc = Counter(f for f, _l in men), Counter(l for _f, l in men)
            if d in added:
                fc.update(added[d][0])
                lc.update(added[d][1])
                origin = "packs+staging" if origin == "packs" else origin
            firsts.update(fc)
            lasts.update(lc)
            rows.append({"decade": d, "origin": origin, "people": len(men),
                         "firstNames": weights(fc), "lastNames": weights(lc)})
        fl, ll = {x.casefold() for x in firsts}, {x.casefold() for x in lasts}
        barred = {}
        for f, l in everyone:
            if f.casefold() in fl and l.casefold() in ll:
                full = f"{f} {l}"
                barred.setdefault(full.casefold(), full)
        out[c] = {"country": c, "generatedBy": TOOL, "barRule": BAR_RULE, "decades": rows,
                  "barred": sorted(barred.values(), key=lambda s: (s.casefold(), s))}
        famous = read_famous().get(c)
        if famous:  # JUJ-07: surnames a generated trainer never carries
            out[c]["barredSurnames"] = sorted(set(famous), key=lambda x: (x.casefold(), x))
        for t in female:  # SUCC-12
            if c in t.get("countries", []):
                out[c]["female"] = female_rows(t)
    return out


def weights(counter: Counter) -> dict:
    """name -> count, most common first, then by name."""
    return {n: k for n, k in sorted(counter.items(), key=lambda x: (-x[1], x[0]))}


def dump(record: dict) -> str:
    return json.dumps([record], ensure_ascii=False, indent=2) + "\n"


def update_manifest(manifest: dict, names: list) -> dict:
    files = [f for f in manifest["files"] if not f.startswith("names/")]
    at = files.index("names.json") + 1 if "names.json" in files else len(files)
    manifest["files"] = files[:at] + [f"names/{c}.json" for c in names] + files[at:]
    return manifest


def run(gamedata: Path = GAMEDATA, staging: Path = STAGING, check: bool = False, extra: Path = EXTRA) -> list:
    """Writes (or with check compares) the pools; returns the stale/written paths."""
    countries = {c["id"] for c in read_people(gamedata / "core" / "countries.json")}
    pools = build(pack_people(gamedata), read_people(staging) if staging.exists() else [], countries,
                  min_people=MIN_PEOPLE, min_bucket=MIN_BUCKET, extras=read_extras(extra),
                  female=read_female(), officials=official_names(gamedata, staging))
    outdir = gamedata / "core" / "names"
    changed = []
    wanted = {outdir / f"{c}.json": dump(r) for c, r in pools.items()}
    for path in sorted(outdir.glob("*.json")) if outdir.exists() else []:
        if path not in wanted:
            changed.append(path)
            if not check:
                path.unlink()
    for path, text in wanted.items():
        if not path.exists() or path.read_text(encoding="utf-8") != text:
            changed.append(path)
            if not check:
                outdir.mkdir(parents=True, exist_ok=True)
                path.write_text(text, encoding="utf-8", newline="\n")
    mpath = gamedata / "core" / "pack.json"
    old = mpath.read_text(encoding="utf-8")
    new = json.dumps(update_manifest(json.loads(old), sorted(pools)), ensure_ascii=False, indent=2) + "\n"
    if new != old:
        changed.append(mpath)
        if not check:
            mpath.write_text(new, encoding="utf-8", newline="\n")
    return changed


def main(argv) -> int:
    check = "--check" in argv
    changed = run(check=check)
    for p in changed:
        print(("stale: " if check else "wrote: ") + p.relative_to(ROOT).as_posix())
    return 1 if check and changed else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
