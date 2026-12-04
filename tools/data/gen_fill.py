"""GATE-GEN (ROADMAP D65): the generator's fill for unsourced values, shared by promote_season.py and pack_gate.py.

Label (existing, no new schema): a man the generator made or completed carries `generated: true` on his person record
(UI: `Provenance.madeUp`); a generated rating carries a `source` starting `generated` in the squad's `ratings`.
Seeded and deterministic (same season and man give the same value); a sourced value is NEVER overwritten.
"""
from __future__ import annotations

import random
import re

GENERATED = "generated"
RATING_SOURCE = "generated D65: placeholder band (RAT-02)"
BIRTH_NOTE = "Birth date generated (D65, tools/data/gen_fill.py); replace when research finds the real one."
MEN_TARGET = 11  # the L1/L2 gate: a squad is topped up to 11 men
MIN_AGE, MAX_AGE = 20, 28
TIERS = (2, 3)
POSITION_SOURCE = "placeholder"  # the squad_position source the validator already knows for a generated slot


def exact_birth(p: dict) -> bool:
    b = p.get("born")
    return isinstance(b, str) and len(b) == 10 and not b.endswith("-01-01")


def is_generated(p: dict) -> bool:
    return p.get("generated") is True or p.get("confidence") == GENERATED


def birth_for(p: dict, season: str):
    """A generated exact birth date for a man without one, else None (a sourced exact date is never replaced).
    A real birth year (not the bare 1865 placeholder) is kept; only month and day are drawn."""
    if exact_birth(p):
        return None
    rng = random.Random(f"gen_birth|{p.get('id')}|{season}")
    b = str(p.get("born") or "")
    m = re.match(r"^(\d{4})", b)
    year = int(m.group(1)) if m and b[:4] != "1865" else int(season[:4]) - rng.randint(MIN_AGE, MAX_AGE)
    month, day = rng.randint(1, 12), rng.randint(1, 28)
    if (month, day) == (1, 1):
        day = 2
    return f"{year:04d}-{month:02d}-{day:02d}"


def rating_for(pid: str, season: str) -> dict:
    """A generated rating (band 2-3, the tier the game gives an unrated League man)."""
    rng = random.Random(f"gen_rating|{pid}|{season}")
    return {"tier": rng.choice(TIERS), "roles": [], "source": RATING_SOURCE}


def topup_count(sourced: int, target: int = MEN_TARGET) -> int:
    return max(0, target - sourced)


def rating_is_generated(r: dict) -> bool:
    return str((r or {}).get("source", "")).startswith(GENERATED)
