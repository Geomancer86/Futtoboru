"""PACK-05: give every undated played League match of a season a placeholder day by PACK-92b's rule.

    python tools/data/date_placeholders.py 1899-1900 [1900-01 ...]

The rule (PACK-92b, applied by hand in PACK-98): the earliest Saturday from 1 September to 30 April on which neither
club has another dated League match, in file order (a match dated here counts for the next). A club with no free
Saturday left takes the earliest free weekday (Monday-Friday) after the first Saturday instead. The row's source gains `date:PLACEHOLDER (...)` so the data says
so (D30); rows are then sorted by day (stable). Reads and rewrites `docs/data/results_<season>[_first|_second|_third|_third_north|_third_south].csv`; results are reference only (D17).
"""
from __future__ import annotations

import csv
import datetime
import io
import sys
from pathlib import Path

DOCS = Path(__file__).resolve().parents[2] / "docs" / "data"
NOTE = ("date:PLACEHOLDER (no source found; earliest Saturday on which neither club has another dated League "
        "match, PACK-92b rule, {lane})")


def season_days(season: str, saturdays: bool):
    y = int(season[:4])
    d, end = datetime.date(y, 9, 1), datetime.date(y + 1, 4, 30)
    d += datetime.timedelta(days=(5 - d.weekday()) % 7)  # from the first Saturday: no weekday before the opening
    while d <= end:
        if (d.weekday() == 5) == saturdays and d.weekday() != 6:
            yield d
        d += datetime.timedelta(days=1)


def place(rows: list, season: str, lane: str = "PACK-05") -> int:
    busy: dict[str, set] = {}
    for r in rows:
        if r["date"]:
            for c in (r["home_id"], r["away_id"]):
                busy.setdefault(c, set()).add(r["date"])
    n = 0
    for r in rows:
        if r["date"] or r["home_goals"] == "":
            continue
        h, a = busy.setdefault(r["home_id"], set()), busy.setdefault(r["away_id"], set())
        day = next((d for sat in (True, False) for d in season_days(season, sat)
                    if d.isoformat() not in h and d.isoformat() not in a), None)
        if day is None:
            raise SystemExit(f"{season}: no free day for {r['home_id']} v {r['away_id']}")
        r["date"] = day.isoformat()
        h.add(r["date"])
        a.add(r["date"])
        r["source"] = (r.get("source") or "").strip() + " " + NOTE.format(lane=lane)
        n += 1
    return n


def run(season: str, lane: str = "PACK-05") -> int:
    total = 0
    for suffix in ("", "_first", "_second", "_third", "_third_north", "_third_south"):  # PACK-25: Third Division
        path = DOCS / f"results_{season}{suffix}.csv"
        if not path.exists():
            continue
        text = path.read_text(encoding="utf-8")
        reader = csv.DictReader(io.StringIO(text))
        rows = list(reader)
        n = place(rows, season, lane)
        if n:
            rows.sort(key=lambda r: r["date"] or "9999")  # stable: a day's sourced rows keep their order
            out = io.StringIO()
            w = csv.DictWriter(out, fieldnames=reader.fieldnames, lineterminator="\n")
            w.writeheader()
            w.writerows(rows)
            path.write_text(out.getvalue(), encoding="utf-8", newline="")
        print(f"{path.name}: {n} placeholder dates")
        total += n
    return total


if __name__ == "__main__":
    args = sys.argv[1:]
    lane = "PACK-05"
    if "--lane" in args:  # PACK-19: the lane named in the row's note
        i = args.index("--lane")
        lane = args[i + 1]
        del args[i:i + 2]
    for s in args:
        run(s, lane)
