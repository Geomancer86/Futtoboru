"""POS-65-APPLY (D107): apply the "sourced" rows of POS-65 (Argentina 1967) and POS-65B (England 1965-66) to the packs.

`python tools/data/apply_pos65.py` writes `docs/data/staging/proposed/positions_POS-65.json` (the sidecar a
`build_start_pack.py --evidence` rebuild reads) and patches the two squads.json files, position fields only (no squad
membership, no ratings). Idempotent. FIX-ARGBUILD (D31): the builder reads the sidecar last by `replaceable` below, and a
man it moves off a placeholder shifts the other men's placeholder slots (shortest slot first), so after this script
rebuild the packs (`build_start_pack.py --evidence`) or test_built_files_match_builder goes red.

Rule: a "sourced" row replaces a `placeholder` position, or a line-only link-sourced one (a bare `forward`, or a
Wikipedia line word `half-back` where the slot read is `centre-half`); any other already-sourced position stays. "low" rows
are never applied. Source = the research page (the AFA PDF; the lfchistory season archive).
Argentina 4-3-3 caveat (POS-65 md): a left forward reads left-wing even for an inside-left; the mapping is kept.
"""
from __future__ import annotations

import csv
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
STAGING = ROOT / "docs" / "data" / "staging"
GAMEDATA = ROOT / "futtoboru-core" / "src" / "main" / "resources" / "gamedata"
FORWARDS = {"right-wing", "inside-right", "centre-forward", "inside-left", "left-wing", "striker"}
JOBS = [
    ("season-1967", "1967", "positions_1965-67_POS-65.csv", "season-1967"),
    ("season-1965-66", "1965-66", "positions_eng1965_POS-65B.csv", "season-1965-66"),
]
ENG_SOURCE = "https://lfchistory.net/season-archive/games/7"


def replaceable(cur: dict, new: str) -> bool:
    src = cur.get("source", "placeholder")
    if src == "placeholder":
        return True
    pos = cur.get("position")
    if src.startswith("http") and pos == "forward" and new in FORWARDS:
        return True
    return src.startswith("https://en.wikipedia.org/") and pos == "half-back" and new == "centre-half"


def main() -> dict:
    sidecar = []
    report = {}
    for pack, season, name, packname in JOBS:
        path = GAMEDATA / pack / "seasons" / season / "squads.json"
        squads = json.loads(path.read_text(encoding="utf8"))
        index = {(s["club"], p): s for s in squads for p in s["players"]}
        changed = skipped_low = skipped_better = same = unmatched = 0
        with open(STAGING / name, encoding="utf8", newline="") as f:
            for r in csv.DictReader(f):
                if r["pack"] != packname:
                    continue
                if r["confidence"] != "sourced":
                    skipped_low += 1
                    continue
                sq = index.get((r["club"], r["person_id"]))
                if sq is None:
                    unmatched += 1
                    continue
                src = r["source"] if r["source"].startswith("https://www.") else ENG_SOURCE
                positions = sq.setdefault("positions", {})
                cur = positions.get(r["person_id"]) or {"source": "placeholder"}
                sidecar.append({"person": r["person_id"], "nameAsPrinted": r["name"], "club": r["club"], "season": season,
                                "position": r["position"], "source": src, "confidence": "sourced",
                                "note": "POS-65-APPLY: " + r["reading_rule"][:160]})
                if cur.get("position") == r["position"] and cur.get("source") != "placeholder":
                    same += 1
                elif replaceable(cur, r["position"]):
                    positions[r["person_id"]] = {"position": r["position"], "source": src}
                    changed += 1
                else:
                    skipped_better += 1
        path.write_text(json.dumps(squads, ensure_ascii=False, indent=2) + "\n", encoding="utf8")
        report[pack] = dict(changed=changed, low=skipped_low, better_source=skipped_better, already_equal=same,
                            unmatched=unmatched)
    out = STAGING / "proposed" / "positions_POS-65.json"
    comment = ("POS-65-APPLY: sourced rows of POS-65 (Argentina 1967, AFA printed line-ups) and POS-65B (England 1965-66, "
               "LFChistory XIs). Slot words as the game's Position ids; Argentina 4-3-3 left forward = left-wing even for an "
               "inside-left (mapping, not the article position).")
    out.write_text(json.dumps({"_comment": comment, "rows": sidecar}, ensure_ascii=False, indent=2) + "\n", encoding="utf8")
    return report


if __name__ == "__main__":
    print(main())
