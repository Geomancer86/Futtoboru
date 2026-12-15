"""GEN-GROUNDS (ROADMAP D65/D67): `python tools/data/fill_grounds.py <season> [<season>...] [--write]`.

For every club of the season's league(s) whose staged squad row names no ground, carry the club's last printed ground
forward (rule in gen_fill.carried_ground) and label the row's `notes`. Prints each fill; writes only with --write.
Idempotent; never replaces a ground."""
from __future__ import annotations

import json
import random
import re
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


# ---------------------------------------------------------------------------------------------------------------------
# START65-05 (START_1965): `python tools/data/fill_grounds.py --season 1965-66 [--write]`
# The 1965 home ground, capacity and floodlight flag of the 129 English + Scottish clubs of `proposed/club_strength_1965-66.json`.
# Output: `proposed/club_setup_START65-05.json` (one row per club: ground, capacity, floodlights, with a source object each).
# START65-07's builder reads THAT file for a club's 1965 ground (the shape ARG65-03 used in club_setup_ARG65-03.json); existing
# ground records (shared with the 1888-1939 packs) keep their fields; FIX-CAP65 only adds a `capacityHistory` step from 1965
# with the club's capacity (`--season 1965-66 --capacities [--write]` does just that step). A club that no squad row of any season places gets a NEW
# generated ground record in staging `grounds.json`. Capacity by strength band is `placeholder` (D30); a sourced row of
# `proposed/grounds_1965_RP-30.json` (club, optional ground, capacity, floodlights bool or floodlightsFrom year, sources)
# overrides the generated value and keeps its sources. Deterministic: seeded per club; a second run changes nothing.
SEASON65 = "1965-66"
SEED65 = 1965
SETUP65 = "club_setup_START65-05.json"
RP30 = "grounds_1965_RP-30.json"
# H03-DATA (RP-H03/RP-H03B): later sourced rows in the same shape; a non-null field overrides the RP-30 row's (Clyde at
# Shawfield, St Mirren at Love Street, the dated Portman Road / Gigg Lane capacities)
RP30_EXTRA = ("grounds_1965_H03-DATA.json",
              "grounds_1965_SCOT65-DATA.json",
              "grounds_1965_CAP65.json")  # ECON-ANCHOR65: Anfield 54,082 (the 4 May 1965 gate), low  # SCOT65-DATA: the 19 Scottish Division Two clubs' `<club>-ground-1965` records
ROW_MARK = "(START65-05 ground)"
SRC65 = "tools/data/fill_grounds.py START65-05 (generated placeholder, D30)"
# band, min percentile_world, capacity centre, floodlight chance (bands 1-2 always on)
BANDS65 = ((1, 75.0, 40_000, 1.0), (2, 50.0, 28_000, 1.0), (3, 25.0, 17_000, 0.5), (4, 0.0, 8_000, 0.25))


def band65(pct: float) -> tuple:
    return next((b for b in BANDS65 if pct >= b[1]), BANDS65[-1])


def _read(p: Path, default=None):
    return json.loads(p.read_text(encoding="utf-8")) if p.exists() else default


def _lights_from(row: dict):
    if isinstance(row.get("floodlights"), bool):
        return row["floodlights"]
    m = re.search(r"\d{4}", str(row.get("floodlightsFrom") or ""))
    return int(m.group()) <= 1965 if m else None


def _write_rows(staging: Path, out: list):
    """Set `ground` on each 1965-66 squad row that has none (a row's own ground is never replaced), noted so the gate
    reads a carried or generated ground as such (gen_fill.ground_generated). The capacity the gate reads is the ground's
    own record in grounds.json (written above for new grounds); the capacity of an old shared record is never edited."""
    path = staging / "seasons" / SEASON65 / "squads.json"
    if not path.exists():
        return
    rows = _read(path, [])
    by = {r["club"]: r for r in rows}
    for o in out:
        r = by.get(o["club"])
        if r is None:
            r = by[o["club"]] = {"club": o["club"], "players": []}
            rows.append(r)
        marked = ROW_MARK in str(r.get("notes") or "")
        if r.get("ground") and not marked:
            continue
        r["ground"] = o["ground"]
        if marked:
            continue
        src = o["groundSource"]
        if src["kind"] == "sourced" or src.get("fromSeason") == "RP-30":
            note = f"Ground {ROW_MARK}: RP-30."
        elif src["kind"] == "reused":
            note = f"{gen_fill.ground_note(src['fromSeason'], SEASON65)} {ROW_MARK}"
        else:
            note = f"{gen_fill.GROUND_GEN_NOTE} {ROW_MARK}"
        r["notes"] = (str(r.get("notes") or "") + " " + note).strip()
    path.write_text(json.dumps(rows, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


CAP_FROM65 = 1965


def capacity_step65(row: dict) -> dict:
    """FIX-CAP65: the 1965 `capacityHistory` step of a club_setup row: generated -> `placeholder` (D30), sourced -> its sources."""
    src = row.get("capacitySource") or {}
    if src.get("kind") == "sourced" and src.get("sources"):
        step = {"from": CAP_FROM65, "capacity": row["capacity"], "confidence": src.get("confidence", "estimate"),
                "sources": list(src["sources"])}
        if src.get("notes"):
            step["notes"] = src["notes"]
        return step
    return {"from": CAP_FROM65, "capacity": row["capacity"], "confidence": "placeholder", "sources": [SRC65],
            "notes": f"FIX-CAP65: START65-05 strength-band estimate (band {row.get('band')}) for the 1965-66 start."}


def apply_capacities_1965(rows: list, staging: Path = pack_gate.STAGING, core_root: Path = pack_gate.CORE_ROOT,
                          write: bool = False) -> list:
    """FIX-CAP65 (D31): a 1965-66 career read the 1888-1939 capacity of a reused ground (or the builder's flat 10,000 /
    3,000), never the START65-05 estimate. Each club's 1965 capacity becomes a `capacityHistory` step from 1965 on its
    ground record, in every grounds.json that holds the record (season pack and staging), so a rebuild keeps it; seasons
    before 1965 read the record as before (GroundHistory.capacityFor). A non-placeholder 1965 step is never replaced.
    Returns (file, ground id, capacity) for each step written or changed."""
    steps = {r["ground"]: capacity_step65(r) for r in rows if isinstance(r.get("capacity"), int) and r["capacity"] > 0}
    done = []
    files = [core_root / "core" / "grounds.json", *sorted(core_root.glob("season-*/grounds.json")), staging / "grounds.json"]
    for path in files:
        recs = _read(path, None)
        if not recs:
            continue
        changed = False
        for g in recs:
            step = steps.get(g.get("id"))
            if step is None:
                continue
            hist = [h for h in (g.get("capacityHistory") or []) if isinstance(h, dict)]
            old = next((h for h in hist if h.get("from") == CAP_FROM65), None)
            if old is not None and old.get("confidence") != "placeholder":
                continue
            rest = [h for h in hist if h.get("from") != CAP_FROM65]
            if not rest and g.get("capacity") == step["capacity"]:
                new = rest  # the record's own capacity already is the 1965 figure (a ground START65-05 generated)
            else:
                new = sorted(rest + [step], key=lambda h: h.get("from", 0))
            if new == hist:
                continue
            if new:
                g["capacityHistory"] = new
            else:
                g.pop("capacityHistory", None)
            changed = True
            done.append((str(path), g["id"], step["capacity"]))
        if write and changed:
            path.write_text(json.dumps(recs, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")
    return done


def fill_1965(staging: Path = pack_gate.STAGING, core_root: Path = pack_gate.CORE_ROOT, write: bool = False) -> list:
    proposed = staging / "proposed"
    strength = _read(proposed / "club_strength_1965-66.json")["clubs"]
    by_season = {p.name: pack_gate._rows(p / "squads.json") for p in (staging / "seasons").iterdir()
                 if p.is_dir() and (p / "squads.json").exists()}
    if SEASON65 in by_season:  # rows this tool wrote itself (marker) are its output, not a source: keeps reruns identical
        by_season[SEASON65] = [r for r in by_season[SEASON65] if ROW_MARK not in str(r.get("notes") or "")]
    for f in sorted(proposed.glob("squad_grounds_*.json")):
        for g in pack_gate._rows(f):
            if isinstance(g, dict) and g.get("season") in by_season and g.get("club") and g.get("ground"):
                by_season[g["season"]] = by_season[g["season"]] + [{"club": g["club"], "ground": g["ground"]}]
    sidecar = [r for f in sorted(proposed.glob("regional_pool_*.json")) for r in pack_gate._rows(f)]
    grounds_path = staging / "grounds.json"
    grounds = _read(grounds_path, [])
    known = {g["id"] for g in grounds}
    for gp in [core_root / "core" / "grounds.json", *sorted(core_root.glob("season-*/grounds.json"))]:
        known |= {g["id"] for g in _read(gp, [])}
    names = {}
    for cp in [staging / "clubs.json", core_root / "core" / "clubs.json", *sorted(core_root.glob("season-*/clubs.json"))]:
        for c in _read(cp, []):
            names.setdefault(c["id"], c.get("name") or c["id"])
    rp = {r["club"]: r for r in pack_gate._rows(proposed / RP30) if isinstance(r, dict) and r.get("club")}
    for extra in RP30_EXTRA:
        for r in pack_gate._rows(proposed / extra) if (proposed / extra).exists() else []:
            if isinstance(r, dict) and r.get("club"):
                rp[r["club"]] = {**rp.get(r["club"], {}), **{k: v for k, v in r.items() if v is not None}}
    out, changed = [], False
    for s in strength:
        club, pct = s["club"], s["percentile_world"]
        band, _lo, centre, chance = band65(pct)
        rng = random.Random(f"fill_grounds|{club}|{SEED65}")
        cap_gen = int(round(centre * rng.uniform(0.85, 1.15) / 500.0)) * 500
        lights_gen = True if chance >= 1.0 else rng.random() < chance
        r = rp.get(club, {})
        hit = gen_fill.carried_ground(club, SEASON65, by_season, sidecar)
        gid = r.get("ground") or (hit[0] if hit else None)
        if gid and gid in known:
            gsrc = {"kind": "reused", "fromSeason": "RP-30" if r.get("ground") else hit[1],
                    "confidence": "sourced" if r.get("ground") else "unverified"}
        else:
            gid = f"{club}-ground-1965"
            if gid not in known:
                grounds.append({"id": gid, "name": f"{names.get(club, club)} ground", "capacity": cap_gen, "sources": [SRC65],
                                "notes": f"Generated ground for {club} {SEASON65} (START65-05, D30): no squad row or source names "
                                         f"where the club played; capacity by strength band {band}. Replace when RP-30 finds it."})
                known.add(gid)
                changed = True
            gsrc = {"kind": "generated", "confidence": "placeholder", "sources": [SRC65]}
        if isinstance(r.get("capacity"), int) and r["capacity"] > 0:
            cap, csrc = r["capacity"], {"kind": "sourced", "sources": list(r.get("sources") or [])}
            if r.get("confidence"):  # ECON-ANCHOR65: a capacity read once is `low`, not the default `estimate`
                csrc.update(confidence=r["confidence"], notes=r.get("note", ""))
        else:
            cap, csrc = cap_gen, {"kind": "generated", "confidence": "placeholder", "band": band, "sources": [SRC65]}
        fl = _lights_from(r)
        if fl is None:
            fl, fsrc = lights_gen, {"kind": "generated", "confidence": "placeholder", "band": band, "sources": [SRC65]}
        else:
            fsrc = {"kind": "sourced", "sources": list(r.get("sources") or [])}
        out.append({"club": club, "band": band, "percentileWorld": pct, "ground": gid, "groundSource": gsrc,
                    "capacity": cap, "capacitySource": csrc, "floodlights": fl, "floodlightsSource": fsrc})
    if write:
        if changed:
            grounds_path.write_text(json.dumps(grounds, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")
        _write_rows(staging, out)
        (proposed / SETUP65).write_text(json.dumps(out, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")
        apply_capacities_1965(out, staging, core_root, write=True)
    return out


if __name__ == "__main__":
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    if "--season" in sys.argv:
        season = sys.argv[sys.argv.index("--season") + 1]
        if season == SEASON65 and "--capacities" in sys.argv:  # FIX-CAP65: only the 1965 capacity steps, from the setup file
            done = apply_capacities_1965(_read(pack_gate.STAGING / "proposed" / SETUP65, []), write="--write" in sys.argv)
            print(f"{season}: {len(done)} capacity steps written or changed")
            sys.exit(0)
        if season == SEASON65:
            rows = fill_1965(write="--write" in sys.argv)
            kinds = [r["capacitySource"]["kind"] for r in rows]
            reused = sum(1 for r in rows if r["groundSource"]["kind"] == "reused")
            print(f"{season}: {len(rows)} clubs; capacities sourced {kinds.count('sourced')}, generated {kinds.count('generated')}; "
                  f"grounds reused {reused}, new {len(rows) - reused}")
            sys.exit(0)
        args = [season]
    for s in args:
        for c, g, f in fill(s, write="--write" in sys.argv):
            print(f"{s}  {c}: {g} (carried from {f})")
