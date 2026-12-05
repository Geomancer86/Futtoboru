"""GEN-GROUNDS (ROADMAP D65/D67): `python tools/data/fill_grounds.py <season> [<season>...] [--write]`.

For every club of the season's league(s) whose staged squad row names no ground, carry the club's last printed ground
forward (rule in gen_fill.carried_ground) and label the row's `notes`. Prints each fill; writes only with --write.
Idempotent; never replaces a ground."""
from __future__ import annotations

import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import gen_fill  # noqa: E402
import pack_gate  # noqa: E402
import pack_ready  # noqa: E402


def fill(season: str, staging: Path = pack_gate.STAGING, core_root: Path = pack_gate.CORE_ROOT, write: bool = False) -> list:
    """The (club, ground, from_season) rows filled for `season`."""
    members = pack_ready.season_report(season, staging, core_root).get("members") or []
    path = staging / "seasons" / season / "squads.json"
    raw = json.loads(path.read_text(encoding="utf-8"))
    rows = raw["rows"] if isinstance(raw, dict) else raw
    by_season = {p.name: pack_gate._rows(p / "squads.json") for p in (staging / "seasons").iterdir() if p.is_dir()}
    sidecar = [r for f in sorted((staging / "proposed").glob("regional_pool_*.json")) for r in pack_gate._rows(f)]
    for f in sorted((staging / "proposed").glob("squad_grounds_*.json")):  # sourced club-season grounds (R-777)
        for g in pack_gate._rows(f):
            if isinstance(g, dict) and g.get("season") in by_season and g.get("club") and g.get("ground"):
                by_season[g["season"]] = by_season[g["season"]] + [{"club": g["club"], "ground": g["ground"]}]
    done = []
    for r in rows:
        if r.get("club") in members and not r.get("ground"):
            hit = gen_fill.carried_ground(r["club"], season, by_season, sidecar)
            if hit:
                r["ground"] = hit[0]
                r["notes"] = (str(r.get("notes") or "") + " " + gen_fill.ground_note(hit[1], season)).strip()
                done.append((r["club"], hit[0], hit[1]))
    if write and done:
        path.write_text(json.dumps(raw, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    return done


if __name__ == "__main__":
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    for s in args:
        for c, g, f in fill(s, write="--write" in sys.argv):
            print(f"{s}  {c}: {g} (carried from {f})")
