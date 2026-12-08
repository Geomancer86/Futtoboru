"""RG-1b (D75, docs/design/REGENS.md §6.1 and §11): draw generated names from gamedata/core/names/<country>.json.

The offline fillers' twin of the game's NamePool (futtoboru-core .../system/generators/NamePool.java): a man born in a
year draws from his birth decade when it holds at least MIN_DECADE_PEOPLE men, else the nearest decade that does (the
earlier on a tie), else the largest; first and last names are weighted by their counts; a full name in `barred` (a
sourced man's, compared ignoring case) is re-drawn. A country without a pool uses England's.
"""
from __future__ import annotations

import json
import random
import sys
from functools import lru_cache
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
NAMES = ROOT / "futtoboru-core" / "src" / "main" / "resources" / "gamedata" / "core" / "names"
FALLBACK = "england"
MIN_DECADE_PEOPLE = 20  # NamePool.MIN_DECADE_PEOPLE
MAX_REDRAWS = 32        # NamePool.MAX_REDRAWS
TYPICAL_AGE = 24        # a filler's season year minus this = the birth year whose decade a flat list is cut from


@lru_cache(maxsize=None)
def _read(path: str) -> dict | None:
    p = Path(path)
    if not p.exists():
        return None
    data = json.loads(p.read_text(encoding="utf-8"))
    return data[0] if isinstance(data, list) and data else None


def load(country: str, names: Path = NAMES) -> dict:
    """The country's name_pool record, England's when it has none."""
    pool = _read(str(names / f"{country}.json")) or _read(str(names / f"{FALLBACK}.json"))
    if pool is None:
        raise SystemExit(f"no name pool for `{country}` nor `{FALLBACK}` in {names}")
    return pool


def decade_for(pool: dict, birth_year: int) -> dict:
    """The decade row a man born in birth_year draws from."""
    rows = sorted(pool["decades"], key=lambda d: d["decade"])
    own = birth_year // 10 * 10
    ok = [d for d in rows if d["people"] >= MIN_DECADE_PEOPLE]
    if ok:
        return min(ok, key=lambda d: (abs(d["decade"] - own), d["decade"]))
    return max(rows, key=lambda d: (d["people"], -d["decade"]))


def barred(pool: dict) -> set:
    return {" ".join(b.split()).casefold() for b in pool.get("barred", [])}


def is_barred(pool: dict, first: str, last: str) -> bool:
    if "_barredSet" not in pool:  # cached on the (read-only) record; never written back
        pool["_barredSet"] = barred(pool)
    return " ".join(f"{first} {last}".split()).casefold() in pool["_barredSet"]


def draw(pool: dict, birth_year: int, rng) -> tuple[str, str]:
    """(first, last) for a man born in birth_year, weighted, never a barred full name."""
    d = decade_for(pool, birth_year)
    fn, fw = list(d["firstNames"]), list(d["firstNames"].values())
    ln, lw = list(d["lastNames"]), list(d["lastNames"].values())
    first, last = rng.choices(fn, fw)[0], rng.choices(ln, lw)[0]
    for _ in range(MAX_REDRAWS):
        if not is_barred(pool, first, last):
            break
        first, last = rng.choices(fn, fw)[0], rng.choices(ln, lw)[0]
    return first, last


def flat_lists(country: str, year: int, names: Path = NAMES) -> tuple[list, list]:
    """(firsts, lasts) of the decade of a man born in `year`, each name repeated by its weight, so `rng.choice` on
    them is the weighted draw (for the older fillers that pick from two lists)."""
    d = decade_for(load(country, names), year)
    firsts = [n for n, w in d["firstNames"].items() for _ in range(w)]
    lasts = [n for n, w in d["lastNames"].items() for _ in range(w)]
    return firsts, lasts


# --- FIX-GEN-ALIAS: a filler never takes a name the club's squad already holds -----------------------------------
def same_name(a: tuple, b: tuple) -> bool:
    """The squad-namesake guard's rule (test_squad_namesakes.same_first): one surname and first names that are one name or a
    nickname pair (Jim/Jimmy, Mick/Mike)."""
    sys.path.insert(0, str(Path(__file__).resolve().parent))
    import test_squad_namesakes as guard
    return guard._plain(a[1]) == guard._plain(b[1]) and guard.same_first(a[0], b[0])


def draw_clear(pool: dict, birth_year: int, rng, held, key: str) -> tuple[str, str]:
    """draw(), then, only when the name clashes with a man in `held` ([(first, last)] of the squad so far), a re-draw by
    this rule: a side generator seeded by (key, the clashing name, birth year) draws until clear. The caller's own `rng` is
    consumed exactly as without the check, so every other man of the club keeps his draw (and his id). Deterministic."""
    first, last = draw(pool, birth_year, rng)
    held = list(held)
    if not any(same_name((first, last), h) for h in held):
        return first, last
    side = random.Random(f"fill_redraw|{key}|{first}|{last}|{birth_year}")
    for _ in range(10000):
        f2, l2 = draw(pool, birth_year, side)
        if not any(same_name((f2, l2), h) for h in held):
            return f2, l2
    raise SystemExit(f"no name clear of the squad for {key}")
