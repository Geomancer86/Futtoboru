"""ENGREV-13/21: add a dated `tenureHistory` step to the grounds a 1965 career starts on.

An 1888 ground record says "rented, 100 a year, worth 6,000". From the 1965 start season the club owns it (placeholder,
D30: Football League clubs owned their grounds by then; the owner and the date are not researched per club), and the
value and land value are carried to 1965 money by the price index (`core/price_index.json`). Run once; it is idempotent.

    python tools/data/add_ground_tenure.py
"""
import json
import pathlib

ROOT = pathlib.Path(__file__).resolve().parents[2] / "futtoboru-core/src/main/resources/gamedata"
FROM = 1965
PACKS = ["core/grounds.json", "season-1965-66/grounds.json"]


def level(points, year):
    """price level on 1 January of `year`, straight lines between the records (England, pounds)."""
    pts = sorted((int(p["date"][:4]), p["index"]) for p in points)
    for (ya, ia), (yb, ib) in zip(pts, pts[1:]):
        if ya <= year <= yb:
            return ia + (year - ya) / (yb - ya) * (ib - ia)
    return pts[-1][1]


def main():
    index = json.loads((ROOT / "core/price_index.json").read_text(encoding="utf-8"))
    pts = [p for p in index if p["country"] == "england"]
    scale = level(pts, FROM) / level(pts, 1888)
    for rel in PACKS:
        path = ROOT / rel
        grounds = json.loads(path.read_text(encoding="utf-8"))
        changed = 0
        for g in grounds:
            if g.get("tenureHistory") or (rel != "core/grounds.json" and g.get("ownedByClub") is False):
                continue
            step = {"from": FROM, "owned": True, "annualRent": 0}
            if rel == "core/grounds.json":
                if g.get("value") is not None:
                    step["value"] = int(round(g["value"] * scale, -2))
                if g.get("landValue") is not None:
                    step["landValue"] = int(round(g["landValue"] * scale, -2))
            step["confidence"] = "placeholder"
            step["notes"] = ("ENGREV-13/21 (D30): the club owns its ground in the 1965 start season (clubs of that day "
                             "mostly did; the owner is not researched per club); value and land at 1965 money "
                             "(price index x%.2f of 1888)." % scale)
            g["tenureHistory"] = [step]
            changed += 1
        path.write_text(json.dumps(grounds, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")
        print(rel, changed)


if __name__ == "__main__":
    main()
