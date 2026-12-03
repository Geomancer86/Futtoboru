#!/usr/bin/env python3
"""Remaining-clubs list: club strings of the R-338 "Remaining" block that match no staged or core club.

Usage: python tools/data/remaining_clubs.py [--list FILE] [--check NAME ...]
Matching is accent-insensitive (ASCII folding) on id, name, fullName and nameHistory of staging + core
clubs.json. Exact = same folded string; [~ids] = one folded string contains the other as whole words
(a hint to check by eye, never an automatic match). --check NAME prints the existing ids a name could be.
"""
import argparse, json, re, sys, unicodedata
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
CLUBS = [ROOT / "docs/data/staging/clubs.json", ROOT / "futtoboru-core/src/main/resources/gamedata/core/clubs.json"]
LIST = ROOT / "docs/data/staging/RESEARCH_R_338.md"
SPECIAL = str.maketrans({"ø": "o", "Ø": "O", "ł": "l", "Ł": "L", "đ": "d", "Đ": "D", "ß": "ss", "æ": "ae", "ð": "d", "þ": "th", "ı": "i"})


def fold(s):
    s = s.translate(SPECIAL)
    s = unicodedata.normalize("NFKD", s)
    s = "".join(c for c in s if not unicodedata.combining(c)).lower()
    return re.sub(r"[^a-z0-9]+", " ", s).strip()


def names_of(c):
    out = [c["id"].replace("-", " "), c.get("name", ""), c.get("fullName", "")]
    out += [h.get("name", "") for h in c.get("nameHistory", [])]
    return {fold(n) for n in out if n}


def load():
    idx = {}
    for p in CLUBS + sorted((ROOT / "docs/data/staging/incoming").glob("*/clubs.json")):
        for c in json.loads(p.read_text(encoding="utf8")):
            for n in names_of(c):
                idx.setdefault(n, set()).add(c["id"])
    return idx


def hits(name, idx):
    f = fold(name)
    exact = sorted(idx.get(f, ()))
    pad = " " + f + " "
    cont = sorted({i for n, ids in idx.items() if n != f and len(n) > 3 and (" " + n + " " in pad or pad in " " + n + " ") for i in ids})
    return exact, cont


def remaining(list_file):
    txt = Path(list_file).read_text(encoding="utf8")
    blk = txt.split("## Remaining", 1)[1].split("\n## ", 1)[0]
    for line in blk.splitlines():
        m = re.match(r"^([a-z?,\-]+) (\d+): (.*)$", line.strip())
        if m:
            for part in m.group(3).split(";"):
                s = re.sub(r"\(\d+\)\s*$", "", part.strip()).strip()
                if s:
                    yield m.group(1), s


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    ap = argparse.ArgumentParser()
    ap.add_argument("--list", default=str(LIST))
    ap.add_argument("--check", nargs="*")
    a = ap.parse_args()
    idx = load()
    if a.check:
        for n in a.check:
            print(n, "->", hits(n, idx))
        return
    rows = {}
    for ctry, s in remaining(a.list):
        ex, co = hits(s, idx)
        if not ex:
            rows.setdefault(ctry, []).append(s + (" [~%s]" % ",".join(co) if co else ""))
    n = 0
    for ctry, ss in rows.items():
        n += len(ss)
        print("%s %d: %s" % (ctry, len(ss), "; ".join(ss)))
    print("TOTAL", n)


if __name__ == "__main__":
    sys.exit(main())
