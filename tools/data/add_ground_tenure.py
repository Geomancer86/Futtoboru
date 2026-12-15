"""ENGREV-13/21: add a dated `tenureHistory` step to the grounds a 1965 career starts on.

An 1888 ground record says "rented, 100 a year, worth 6,000". From the 1965 start season the club owns it (placeholder,
D30: Football League clubs owned their grounds by then; the owner and the date are not researched per club), and the
value and land value are carried to 1965 money by the price index (`core/price_index.json`). Run once; it is idempotent.

    python tools/data/add_ground_tenure.py
"""
import glob
import json
import pathlib
import statistics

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


def capacity_in(g, year):
    """the ground's capacity for the season starting in `year` (latest capacityHistory step on or before, else `capacity`)"""
    steps = [h for h in g.get("capacityHistory") or [] if h["from"] <= year]
    return max(steps, key=lambda h: h["from"])["capacity"] if steps else g.get("capacity")


def fill_values():
    """ENG65C-01b-B (D30, D31): a 1965-66 club's ground with no 1965 value paid upkeep on the 5000 default (1888 pounds)
    while Liverpool's (1888 value x the price index, above) paid ~3x that. Every ground a 1965-66 squad plays on that has
    no value yet gets one from its 1965 capacity: the median pounds per seat of the grounds whose value is the 1888
    figure carried to 1965 (Anfield, Turf Moor, Ewood Park, Deepdale, the Victoria Ground, Wrexham's Racecourse), and the
    median land share of those. Placeholder; a sourced value later replaces the step's figure (`sources` then lists it).
    Idempotent. Argentina (pesos) is not touched: its upkeep was calibrated in its own money (ARG-MONEY)."""
    core = {g["id"]: g for g in json.loads((ROOT / "core/grounds.json").read_text(encoding="utf-8"))}
    anchors = [g for g in core.values() if g.get("value") and g.get("tenureHistory")
               and g["tenureHistory"][0].get("value") and capacity_in(g, FROM) not in (None, g.get("capacity"))]
    per_seat = statistics.median(g["tenureHistory"][0]["value"] / capacity_in(g, FROM) for g in anchors)
    land_share = statistics.median(g["tenureHistory"][0]["landValue"] / g["tenureHistory"][0]["value"] for g in anchors)
    squads = json.loads((ROOT / "season-1965-66/seasons/1965-66/squads.json").read_text(encoding="utf-8"))
    used = {r["ground"] for r in (squads["rows"] if isinstance(squads, dict) else squads) if r.get("ground")}
    note = ("ENG65C-01b-B (D30): value placeholder, %.2f pounds a seat of the 1965 capacity (median of the %d grounds whose "
            "1888 value is carried to 1965 money: %s), land %.0f%% of it; no sourced figure for this ground." %
            (per_seat, len(anchors), ", ".join(sorted(g["id"] for g in anchors)), land_share * 100))
    total = 0
    for rel in sorted(glob.glob("*/grounds.json", root_dir=ROOT)):
        path = ROOT / rel
        grounds = json.loads(path.read_text(encoding="utf-8"))
        changed = 0
        for g in grounds:
            cap = capacity_in(g, FROM)
            if g["id"] not in used or not cap:
                continue
            step = next((h for h in g.get("tenureHistory") or [] if h["from"] == FROM), None)
            if (step or {}).get("value") is not None or (step is None and g.get("value")):
                continue
            if step is None:
                step = {"from": FROM, "confidence": "placeholder"}
                g.setdefault("tenureHistory", []).append(step)
                g["tenureHistory"].sort(key=lambda h: h["from"])
            step["value"] = int(round(cap * per_seat, -2))
            step["landValue"] = int(round(step["value"] * land_share, -2))
            step["notes"] = (step.get("notes", "") + " " + note).strip()
            changed += 1
        if changed:
            path.write_text(json.dumps(grounds, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")
            print(rel, "values", changed)
        total += changed
    print("ground values filled:", total, "per seat %.3f land %.3f" % (per_seat, land_share))


if __name__ == "__main__":
    main()
    fill_values()
