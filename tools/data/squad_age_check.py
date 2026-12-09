"""List squad entries where the man's age in that season is implausible (< 14 or > 45): likely a wrong same-name reuse.

Usage: python tools/data/squad_age_check.py [--min 14] [--max 45]
Placeholders (born 1865) are skipped.
"""
import argparse
import json
import re
from pathlib import Path

ST = Path(__file__).resolve().parents[2] / "docs" / "data" / "staging"


def season_year(name):
    m = re.match(r"(\d{4})", name)
    return int(m.group(1)) if m else None


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--min", type=int, default=14)
    ap.add_argument("--max", type=int, default=45)
    a = ap.parse_args()
    born = {}
    for p in json.load(open(ST / "people.json", encoding="utf-8")):
        b = str(p.get("born") or "")
        if b[:4].isdigit() and not b.startswith("1865"):
            born[p["id"]] = int(b[:4])
    n = 0
    for f in sorted((ST / "seasons").glob("*/squads.json")):
        y = season_year(f.parent.name)
        if y is None:
            continue
        for row in json.load(open(f, encoding="utf-8")):
            for pid in row.get("players", []):
                if pid in born:
                    age = y - born[pid]
                    if age < a.min or age > a.max:
                        n += 1
                        print(f"{f.parent.name}\t{row.get('club')}\t{pid}\tage {age}")
    print("implausible:", n)


if __name__ == "__main__":
    main()
