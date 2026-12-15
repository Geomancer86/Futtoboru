"""GATE-GEN (ROADMAP D65): the generator's fill for unsourced values, shared by promote_season.py and pack_gate.py.

Label (existing, no new schema): a man the generator made or completed carries `generated: true` on his person record
(UI: `Provenance.madeUp`); a generated rating carries a `source` starting `generated` in the squad's `ratings`.
Seeded and deterministic (same season and man give the same value); a sourced value is NEVER overwritten.
"""
from __future__ import annotations

import argparse
import json
import random
import re
import sys
from pathlib import Path

GENERATED = "generated"
RATING_SOURCE = "generated D65: placeholder band (RAT-02)"
BIRTH_NOTE = "Birth date generated (D65, tools/data/gen_fill.py); replace when research finds the real one."
MEN_TARGET = 11  # the L1/L2 gate: a squad is topped up to 11 men
MIN_AGE, MAX_AGE = 20, 28
# FIX-DATA-1210 (placeholder, D30): a club's director tecnico or president with no printed birth is drawn 38-58, the
# band fill_arg67_people gives a generated trainer; the player band made sourced 1967 trainers 18-27 years old
STAFF_AGES = (38, 58)
TIERS = (2, 3)
POSITION_SOURCE = "placeholder"  # the squad_position source the validator already knows for a generated slot


def exact_birth(p: dict) -> bool:
    b = p.get("born")
    return isinstance(b, str) and len(b) == 10 and not b.endswith("-01-01")


def is_generated(p: dict) -> bool:
    return p.get("generated") is True or p.get("confidence") == GENERATED


def birth_for(p: dict, season: str, ages: tuple = (MIN_AGE, MAX_AGE)):
    """A generated exact birth date for a man without one, else None (a sourced exact date is never replaced).
    A real birth year (not the bare 1865 placeholder) is kept; only month and day are drawn. `ages` is the age band an
    unknown year is drawn from (a player's by default; STAFF_AGES for a director tecnico or president)."""
    if exact_birth(p):
        return None
    rng = random.Random(f"gen_birth|{p.get('id')}|{season}")
    b = str(p.get("born") or "")
    m = re.match(r"^(\d{4})", b)
    year = int(m.group(1)) if m and b[:4] != "1865" else int(season[:4]) - rng.randint(*ages)
    month, day = rng.randint(1, 12), rng.randint(1, 28)
    if (month, day) == (1, 1):
        day = 2
    return f"{year:04d}-{month:02d}-{day:02d}"


# --- START65-02 (RP-15): rating band from the club's strength percentile --------------------------------------------
BAND_JITTER = 0.10  # a man sits within +-0.10 R of his club's band (seeded), so an XI is a spread, not a flat line
BAND_SOURCE = "generated START65-02: banded by club strength percentile (RP-14)"
# H-02a (FUT-05 G3): a generated man is never a star: tier 5 (R 0.9) is left to sourced men, whose caps and honours lift
# them there (evidence_rules). Placeholder (D30); a strong club's fillers stop at tier 4.
GEN_MAX_TIER = 4
# FILL-R (D30 placeholder): the banded R is stored (not just its tier), so the club strength order survives above tier 4:
# R up to GEN_SOFT_FROM is the band itself, above it the band is squeezed so the strongest club's men reach GEN_MAX_R
# (below 0.8, tier 4) without a flat top: Celtic and Rangers fillers sit above a mid club's.
GEN_MAX_R = 0.75  # RAT-TOP50: was 0.79; the weakest evidence men of a top-ten (Celtic 0.775, Artime 1967 0.77) sit above every band man
GEN_SOFT_FROM = 0.6


def load_strength(path) -> dict:
    """{club id: percentile 0..1} from a club_strength json (`percentile_world`, the cross-country scale)."""
    return strength_map(json.loads(Path(path).read_text(encoding="utf-8")))


def strength_map(doc: dict, key: str = "percentile_world") -> dict:
    return {c["club"]: max(0.0, min(1.0, float(c[key]) / 100.0)) for c in doc.get("clubs", [])
            if isinstance(c, dict) and c.get("club") and isinstance(c.get(key), (int, float))}


def band_r(pid: str, season: str, percentile: float) -> float:
    """A generated man's R (0-1): his club's percentile plus a seeded +-BAND_JITTER, clamped. Monotone in percentile
    for one man (same seed), deterministic."""
    rng = random.Random(f"gen_band|{pid}|{season}")
    return max(0.0, min(1.0, percentile + rng.uniform(-BAND_JITTER, BAND_JITTER)))


def key_centre(r: float) -> float:
    """The key-attribute centre of an R (RATINGS_FROM_EVIDENCE 3.3): 9 + 10 R."""
    return 9 + 10 * r


def tier_of(r: float) -> int:
    """RAT-02 tier 1-5 shown for an R: 1 + floor(4.999 R)."""
    return 1 + int(4.999 * r)


def rating_for(pid: str, season: str, percentile: float | None = None) -> dict:
    """A generated rating. Without a percentile: band 2-3, the tier the game gives an unrated League man (unchanged).
    With one (START65-02, FILL-R): the banded R itself (no tier), so a strong club's generated man is better than a weak club's."""
    if percentile is None:
        rng = random.Random(f"gen_rating|{pid}|{season}")
        return {"tier": rng.choice(TIERS), "roles": [], "source": RATING_SOURCE}
    return {"R": banded_r(pid, season, percentile), "roles": [], "source": BAND_SOURCE}


def banded_r(pid: str, season: str, percentile: float) -> float:
    """FILL-R: the R stored for a generated or band-filled man: his band_r, squeezed above GEN_SOFT_FROM into
    [GEN_SOFT_FROM, GEN_MAX_R] (monotone, never a star)."""
    r = band_r(pid, season, percentile)
    if r > GEN_SOFT_FROM:
        r = GEN_SOFT_FROM + (r - GEN_SOFT_FROM) * (GEN_MAX_R - GEN_SOFT_FROM) / (1.0 - GEN_SOFT_FROM)
    return round(r, 3)


def recap(squads: list) -> int:
    """RAT-TOP50: clamp every banded or printed-starts band rating of a squad list to GEN_MAX_R (a rule change reaches the men
    already made, like `reband`; idempotent: only an R above the cap moves). Evidence and hand ratings are never touched."""
    n = 0
    for row in squads:
        for r in (row.get("ratings") or {}).values():
            if isinstance(r, dict) and r.get("R") is not None and r["R"] > GEN_MAX_R \
                    and str(r.get("source") or "").startswith(("generated START65-02", "ARG67-RATE")):
                r["R"] = GEN_MAX_R
                n += 1
    return n


def reband(row: dict, season: str, percentile) -> int:
    """FILL-R: re-band every banded filler of a squad row (a rating whose source is BAND_SOURCE) to the club's current
    strength, so a rebuilt rating rule reaches the men already made. Sourced ratings are never touched. Returns the count."""
    if percentile is None:
        return 0
    n = 0
    for m, r in (row.get("ratings") or {}).items():
        if isinstance(r, dict) and r.get("source") == BAND_SOURCE:
            row["ratings"][m] = rating_for(m, season, percentile)
            n += 1
    return n


def squad_target(manifest: dict | None) -> int:
    """The one source of truth for a pack's squad size: its pack.json `squadTarget` (int >= 1), else MEN_TARGET (11)."""
    v = (manifest or {}).get("squadTarget")
    return v if isinstance(v, int) and not isinstance(v, bool) and v >= 1 else MEN_TARGET


def topup_count(sourced: int, target: int = MEN_TARGET) -> int:
    return max(0, target - sourced)


def rating_is_generated(r: dict) -> bool:
    return str((r or {}).get("source", "")).startswith(GENERATED)


# --- D67: generated ground capacity -------------------------------------------------------------------------------
# Label: a `capacityHistory` step (existing schema) with confidence `placeholder` and notes starting `generated`.
# Order: a dated record attendance (capacity at least the record, rounded up), else stand figures, else an era baseline
# by club size. Baselines are placeholder constants (D30). Seeded by ground and season; a sourced capacity is never replaced.
CAP_NOTE = "generated D67 (tools/data/gen_fill.py): capacity not sourced for this season; replace when research finds it."
CAP_BASELINE = {"small": 4000, "medium": 8000, "large": 15000}  # pre-1900 era baseline by club size (placeholder)
CAP_ROUND = 500
CAP_RECORD_MARGIN = (0.0, 0.25)  # a ground holds its record crowd plus a seeded 0-25 percent


def _year(d):
    m = re.match(r"^(\d{4})", str(d or ""))
    return int(m.group(1)) if m else None


def record_attendance(rows: list, ground: str, season: str, core_ground: dict | None = None):
    """The largest record crowd of `ground` dated no later than the season's end year, from staged ground-history rows
    (`recordGate`: [{crowd, date}]) and the core record (`recordGate: {attendance, date}`); None when none is dated.
    H03-DATA: a staged row or entry flagged `conflict` (two printed figures, none decided) is ignored, else the larger
    one would win and settle the conflict."""
    end = int(season[:4]) + 1
    crowds = []
    for r in rows:
        if isinstance(r, dict) and r.get("ground") == ground and not r.get("conflict"):
            for g in r.get("recordGate") or []:
                if not isinstance(g, dict) or g.get("conflict"):
                    continue
                y = _year(g.get("date"))
                if y and y <= end and isinstance(g.get("crowd"), (int, float)):
                    crowds.append(int(g["crowd"]))
    rg = (core_ground or {}).get("recordGate")
    if isinstance(rg, dict) and isinstance(rg.get("attendance"), (int, float)) and (_year(rg.get("date")) or 9999) <= end:
        crowds.append(int(rg["attendance"]))
    return max(crowds) if crowds else None


def stand_total(rows: list, ground: str, season: str):
    """The sum of a row's `stands` figures (a list of numbers or a {name: number} map) for that ground and season."""
    for r in rows:
        if isinstance(r, dict) and r.get("ground") == ground and r.get("season") == season and r.get("stands"):
            st = r["stands"]
            vals = list(st.values()) if isinstance(st, dict) else list(st)
            nums = [v for v in vals if isinstance(v, (int, float))]
            if nums:
                return int(sum(nums))
    return None


def capacity_for(ground: str, season: str, record=None, stands=None, size: str = "medium"):
    """(capacity, basis) for a ground without a sourced capacity: basis is `record`, `stands` or `baseline`."""
    rng = random.Random(f"gen_capacity|{ground}|{season}")
    if record:
        lo, hi = CAP_RECORD_MARGIN
        raw, basis = record * (1 + rng.uniform(lo, hi)), "record"
    elif stands:
        raw, basis = stands, "stands"
    else:
        raw, basis = CAP_BASELINE.get(size, CAP_BASELINE["medium"]) * rng.uniform(0.8, 1.2), "baseline"
    return -(-int(raw) // CAP_ROUND) * CAP_ROUND, basis  # rounded up: never below the record or the stands


# --- D65/D67: generated ground by carry-forward ---------------------------------------------------------------------
# A club-season whose squad row names no ground takes the club's last printed ground: the latest EARLIER season's squad
# row that names one, else the latest earlier-or-equal season of a staged sidecar row (`club`, `ground`, `seasons`).
# Label (no new schema field): the squad row gets `ground` and its `notes` gain GROUND_NOTE (naming the rule and the source
# season); pack_gate counts only rows without that note as sourced. A sourced ground is never replaced.
GROUND_NOTE = "generated D65/D67 (tools/data/gen_fill.py, fill_grounds.py): last printed ground carried forward"
_SEASON_RE = re.compile(r"^\d{4}-\d{2}$")


def _season_key(s: str):
    return int(s[:4]) if s and _SEASON_RE.match(s) else None


def carried_ground(club: str, season: str, squads_by_season: dict, sidecar_rows=()):
    """(ground, from_season) for a club with no ground in `season`, or None when the club never printed one.
    `squads_by_season` maps season -> list of squad rows; sidecar rows carry `seasons` (a list)."""
    here = _season_key(season)
    best = None  # (year, ground, season)
    for s, rows in squads_by_season.items():
        y = _season_key(s)
        if y is None or here is None or y >= here:
            continue
        for r in rows or []:
            if isinstance(r, dict) and r.get("club") == club and r.get("ground") and not ground_generated(r):
                if best is None or y > best[0]:
                    best = (y, r["ground"], s)
    if best:
        return best[1], best[2]
    later = None  # no earlier printed ground at all: the nearest LATER one is carried back (the club kept one home)
    for s, rows in squads_by_season.items():
        y = _season_key(s)
        if y is None or here is None or y <= here:
            continue
        for r in rows or []:
            if isinstance(r, dict) and r.get("club") == club and r.get("ground") and not ground_generated(r):
                if later is None or y < later[0]:
                    later = (y, r["ground"], s)
    for r in sidecar_rows or []:
        if isinstance(r, dict) and r.get("club") == club and r.get("ground"):
            ys = [_season_key(s) for s in r.get("seasons") or [] if _season_key(s) is not None and _season_key(s) <= (here or 0)]
            if ys and (best is None or max(ys) > best[0]):
                best = (max(ys), r["ground"], f"{max(ys)}-{(max(ys) + 1) % 100:02d}")
    if best:
        return best[1], best[2]
    return (later[1], later[2]) if later else None


# PACK-AR93: a club that never printed a ground anywhere (buenos-aires-and-rosario-railway 1893) gets a generated
# ground record (no capacity: the pack build gives one by capacity_for); the record's and the squad row's notes carry
# this label (the ground schema has no `generated` field)
GROUND_GEN_NOTE = "generated D65/D67 (tools/data/gen_fill.py): no ground printed in any season; generated ground"


def ground_generated(row: dict) -> bool:
    notes = str((row or {}).get("notes") or "")
    return GROUND_NOTE in notes or GROUND_GEN_NOTE in notes


def generated_ground(club: str, name: str, sources: list) -> dict:
    """PACK-AR93: the generated ground record of a club no source places anywhere (D65/D67, labelled `generated`)."""
    return {"id": f"{club}-ground", "name": f"{name} ground", "sources": list(sources)[:1],
            "notes": f"{GROUND_GEN_NOTE} for {club} (placeholder, D30): no source names where the club played; a "
                     f"start-season club needs a ground to host its matches. Replace when research finds it."}


def ground_note(from_season: str, season: str = "") -> str:
    back = " (carried back: no earlier ground printed)" if season and from_season > season else ""
    return f"{GROUND_NOTE} from {from_season}{back}; replace when research finds the ground for this season."


# --- CLI: preview the banded fill of a strength file -------------------------------------------------------------
def band_report(strength: dict, season: str, men: int = MEN_TARGET) -> dict:
    """{club: mean key centre of a generated XI of `men`}, for the preview and the tests."""
    return {c: sum(key_centre(band_r(f"{c}-g{i}", season, p)) for i in range(1, men + 1)) / men
            for c, p in strength.items()}


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description="START65-02: preview the generated XI band of every club in a strength file")
    ap.add_argument("--strength", type=Path, required=True, help="proposed/club_strength_<season>.json (RP-14)")
    ap.add_argument("--season", default="1965-66")
    ap.add_argument("--men", type=int, default=11)
    a = ap.parse_args(argv)
    doc = json.loads(a.strength.read_text(encoding="utf-8"))
    pct = strength_map(doc)
    league = {c["club"]: c.get("league") for c in doc.get("clubs", [])}
    rep = band_report(pct, a.season, a.men)
    by = {}
    for c, m in rep.items():
        by.setdefault(league.get(c), []).append(m)
    for lg, ms in sorted(by.items(), key=lambda kv: -sum(kv[1]) / len(kv[1])):
        print(f"{lg}: {len(ms)} clubs, mean generated XI key {sum(ms) / len(ms):.2f}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
