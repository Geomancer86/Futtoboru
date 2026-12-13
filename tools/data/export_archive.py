#!/usr/bin/env python3
"""RG-13 (D75, docs/design/REGENS.md §3 source C and §8 P4): write a regen archive (`archive.json`, the RG-11 schema in
docs/DATA_MODEL.md "Regen archives") from data packs or from an old database, for a career to opt in to on New Game.

Two inputs, one output:

* ``packs`` reads a Futtoboru data tree: this repo's gamedata, a gamedata folder or a release jar/zip of an older
  Futtoboru (its ``gamedata/`` entries), a single pack folder (``pack.json``) or a mod folder of packs. Every sourced man
  with a squad rating (``tier`` or ``R``) in some season becomes one profile, read at his best season (highest R; the
  earliest season on a tie): era = that season's first year, position and roles of that squad, peak age = his age on
  1 September of that year, shape = the attributes his rating gives at load **without the dice** (RatingProfile: key
  attributes of his line, the age step for R, role lifts at their middle, a squad's sourced dribbling and football sense),
  fame = PlayerFame over his rating and evidence. Generated men (D65 label) are never profiles. Person renames of the
  tree's own ``core/aliases.json`` are followed, and ``dataId`` is the man's person id (the game draws a sourced man it
  holds through his own record, RG-11).
* ``csv`` reads a table from another database or a modder's set (UTF-8, header row). Columns (case-insensitive):
  ``label`` or ``firstName``+``lastName`` (or ``name``); ``era`` or ``season`` ("1965-66" reads 1965); ``country``;
  one of ``peakR`` (0-1), ``tier`` (1-5) or ``ability`` (with ``--ability-range``); optional ``id``, ``position``,
  ``roles`` (``;``-separated), ``peakAge`` or ``born`` (year or date), ``birthArea``, ``arc``, ``temperament``,
  ``constitution``, ``fame``, ``dataId``, and any attribute of ``SHAPE_ATTRIBUTES`` (read on ``--attr-range``, default
  the game's 3-23). A row with no attribute columns takes the shape of its position, tier and roles as above.

Every profile is checked as the game's loader (``RegenArchives.profile``) checks it; a profile it would refuse is left
out with the reason on stderr, the rest are written. No dice anywhere: the same input gives a byte-identical file.
Every weight copied from the game is a placeholder there (D30) and must follow it.

Usage:
  python tools/data/export_archive.py packs [SOURCE] --id me.record-1888 [--pack core ...] [--from 1888 --to 1900]
  python tools/data/export_archive.py csv FILE.csv --id me.old-db [--attr-range 1 20] [--ability-range 1 200]
Common: --title, --source-line, --mods DIR (default ./mods/data: the archive lands in DIR/<id>/archive.json), --out FILE
(write exactly there), --stdout. SOURCE defaults to this repo's gamedata.
"""
import argparse
import csv
import io
import json
import math
import re
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
GAMEDATA = ROOT / "futtoboru-core" / "src" / "main" / "resources" / "gamedata"
FORMAT = 1
TOOL = "tools/data/export_archive.py"

# ------------------------------------------------------------------ the game's rules, mirrored (keep in step)

# engine/regen/RegenArchives
ID = re.compile(r"^[a-z0-9][a-z0-9_.-]*$")
ERA_MIN, ERA_MAX = 1850, 2100
SHAPE_LIMIT = 20.0
MIN_SHAPE = 3
# engine/regen/RegenProfiles
SHAPE_ATTRIBUTES = ["acceleration", "speed", "stamina", "strength", "endurance", "jumping", "dexterity",
                    "concentration", "courage", "determination", "leadership", "perception", "positioning",
                    "teamwork", "footballIq", "dribbling", "passing", "kicking", "longShots", "trickShots", "heading",
                    "oneTwos", "freeKicks", "cornerKicks", "penaltyKicks", "throwIns", "marking", "tackling",
                    "shotStopping", "areaControl", "punching", "handToHand", "rushingOut", "areaPositioning"]
EARLY_UNTIL, PRIME_UNTIL = 24, 29  # placeholder (D30), as RegenProfiles
# data/Position: data id -> (enum name, line)
POSITIONS = {
    "goalkeeper": ("GOALKEEPER", "GOAL"), "full-back": ("FULL_BACK", "BACK"), "half-back": ("HALF_BACK", "HALF"),
    "right-wing": ("RIGHT_WING", "FORWARD"), "inside-right": ("INSIDE_RIGHT", "FORWARD"),
    "centre-forward": ("CENTRE_FORWARD", "FORWARD"), "inside-left": ("INSIDE_LEFT", "FORWARD"),
    "left-wing": ("LEFT_WING", "FORWARD"), "centre-half": ("CENTRE_HALF", "BACK"), "libero": ("SWEEPER", "BACK"),
    "wing-half": ("WING_HALF", "HALF"), "striker": ("STRIKER", "FORWARD"),
}
# system/generators/RatingProfile
TIERS = [(8, 12, 8, 12), (10, 14, 9, 13), (12, 16, 10, 14), (14, 18, 11, 15), (16, 20, 12, 16)]
ROLE_MIDDLE = 3.0  # ROLE_MIN 2 .. ROLE_MAX 4, the middle of the dice
ROLES = {
    "fast-winger": ["speed", "acceleration", "dexterity"],
    "skilful-dribbler": ["dexterity", "trickShots", "oneTwos", "acceleration"],
    "prolific-scorer": ["kicking", "longShots", "heading", "trickShots", "positioning"],
    "clever-passer": ["passing", "oneTwos", "perception", "teamwork"],
    "tough-tackler": ["tackling", "marking", "strength", "courage"],
    "tireless-runner": ["endurance", "stamina", "determination"],
    "commanding-centre-half": ["heading", "positioning", "leadership", "jumping"],
    "long-kicker": ["kicking", "strength", "jumping"],
    "safe-goalkeeper": ["shotStopping", "handToHand", "areaControl", "areaPositioning"],
    "tall-goalkeeper": ["jumping", "areaControl", "punching", "rushingOut"],
    "captain-leader": ["leadership", "concentration", "determination", "teamwork"],
}
LINE_KEYS = {
    "GOAL": ["shotStopping", "areaControl", "handToHand", "rushingOut", "punching", "areaPositioning"],
    "BACK": ["tackling", "marking", "heading", "strength", "positioning", "kicking"],
    "HALF": ["passing", "tackling", "teamwork", "endurance", "stamina", "positioning"],
    "FORWARD": ["kicking", "speed", "acceleration", "trickShots", "oneTwos", "dexterity"],
}
RATED = ["acceleration", "speed", "stamina", "strength", "endurance", "jumping", "dexterity", "concentration",
         "courage", "determination", "leadership", "perception", "positioning", "teamwork", "passing", "kicking",
         "longShots", "trickShots", "heading", "oneTwos", "freeKicks", "cornerKicks", "penaltyKicks", "throwIns",
         "marking", "tackling", "shotStopping", "areaControl", "punching", "handToHand", "rushingOut",
         "areaPositioning"]
KEY_BASE, KEY_SPAN, OTHER_OFFSET = 9.0, 10.0, 3.5
PHYSICAL = ["speed", "acceleration", "stamina", "endurance", "jumping"]
MENTAL = ["positioning", "perception", "teamwork", "concentration", "leadership"]
AGE_STEPS = [(19, -1.5, -1.5), (22, -0.5, -1.0), (29, 0, 0), (32, -1.0, 0.5), (35, -2.0, 1.0), (10 ** 9, -3.0, 1.0)]
# system/generators/PlayerFame (placeholders there, D30)
FAME_MIN, FAME_MAX = 10, 98
FAME_BASE = 40  # placeholder (D30): the League band base; a pack's club band is not read here
PER_LEAGUE_APP, CAP_APPS, PER_CUP_APP = 0.30, 10, 0.30
PER_GOAL, CAP_GOALS = 0.50, 8
PER_CAP, CAP_CAPS = 3.0, 24
HONOURS_MAX, CAPTAIN, RATING_MAX = 16, 2, 26


def tier_r(tier: int) -> float:
    """Ceiling.tierR: the middle of the tier's fifth of the scale."""
    return (max(1, min(5, int(tier))) - 0.5) / 5.0


def arc_of(peak_age):
    if peak_age is None:
        return None
    return "early" if peak_age <= EARLY_UNTIL else "prime" if peak_age <= PRIME_UNTIL else "late"


def age_step(age):
    if age is None:
        return 0.0, 0.0
    for under, phys, ment in AGE_STEPS:
        if age < under:
            return phys, ment
    return 0.0, 0.0


def honour_value(kind) -> float:
    k = str(kind or "").lower()
    if k in ("champion", "league-title", "league-winner", "title", "cup-winner", "international-trophy", "world-cup"):
        return 0.5
    if k == "cup-finalist":
        return 0.25
    if k in ("trial", "international-trial"):
        return 0.2
    return 0.1 if k else 0.0


def fame_of(strength, evidence=None, roles=()) -> int:
    """PlayerFame.reputation with the League band base (placeholder, D30)."""
    ev = evidence or {}
    n = lambda k: max(0, int(ev.get(k) or 0))  # noqa: E731
    fame = float(FAME_BASE)
    fame += min(CAP_APPS, PER_LEAGUE_APP * n("leagueApps") + PER_CUP_APP * n("cupApps"))
    fame += min(CAP_GOALS, PER_GOAL * n("leagueGoals"))
    fame += min(CAP_CAPS, PER_CAP * n("caps"))
    fame += HONOURS_MAX * min(1.0, sum(honour_value(h) for h in (ev.get("honours") or [])))
    fame += CAPTAIN if (ev.get("captain") is True or "captain-leader" in roles) else 0
    if strength is not None:
        fame += RATING_MAX * max(0.0, min(1.0, strength))
    return int(max(FAME_MIN, min(FAME_MAX, round_half_up(fame))))


def round_half_up(v: float) -> int:
    """Java Math.round (half up), not Python's banker's rounding. A value within float noise of a half (-15.5 summed
    as -15.500000000000002) is snapped to it first, so the result is the same on every Python (3.12 sums floats with
    compensation, 3.10 does not: the sample flipped -1.5/-1.6 on Jenkins)."""
    import math
    return int(math.floor(round(v, 9) + 0.5))


def round1(v: float) -> float:
    return round_half_up(v * 10) / 10.0


def round3(v: float) -> float:
    return round_half_up(v * 1000) / 1000.0


def expected_attributes(position, tier=None, r=None, age=None, roles=(), dribbling=None, football_iq=None):
    """The attributes a rating gives at load, without the dice (RatingProfile.apply / applyContinuous + finish)."""
    line = POSITIONS[position][1] if position in POSITIONS else None
    keys = LINE_KEYS.get(line, [])
    out = {}
    if r is not None:
        key = KEY_BASE + KEY_SPAN * max(0.0, min(1.0, r))
        phys, ment = age_step(age)
        for a in RATED:
            if a in keys:
                out[a] = key + (phys if a in PHYSICAL else ment if a in MENTAL else 0.0)
            else:
                out[a] = key - OTHER_OFFSET
    else:
        t = TIERS[max(1, min(5, int(tier if tier is not None else 3))) - 1]
        for a in RATED:
            lo, hi = (t[0], t[1]) if a in keys else (t[2], t[3])
            out[a] = (lo + hi) / 2.0
    out = {a: min(23.0, max(3.0, v)) for a, v in out.items()}
    for role in roles:
        for a in ROLES.get(role, []):
            out[a] = min(23.0, max(3.0, out[a] + ROLE_MIDDLE))
    out["dribbling"] = (float(dribbling) if dribbling is not None else min(23.0, max(3.0, (
        35 * out["dexterity"] + 25 * out["trickShots"] + 25 * out["acceleration"] + 15 * out["speed"]) / 100)))
    out["footballIq"] = (float(football_iq) if football_iq is not None else min(23.0, max(3.0, (
        35 * out["perception"] + 25 * out["positioning"] + 20 * out["teamwork"] + 20 * out["concentration"]) / 100)))
    return out


def shape_of(attributes: dict, scale: float = 1.0) -> dict:
    """RegenProfiles.shape: each attribute less the mean of his attributes, one decimal (times scale)."""
    vals = {a: float(attributes[a]) for a in SHAPE_ATTRIBUTES if attributes.get(a) is not None}
    if not vals:
        return {}
    mean = math.fsum(vals.values()) / len(vals)  # exact on every Python version
    return {a: round1((v - mean) * scale) for a, v in sorted(vals.items())}


def check(profile: dict):
    """RegenArchives.profile's checks: None when the game loads the profile, else the reason."""
    pid = profile.get("id")
    if not isinstance(pid, str) or not ID.match(pid):
        return "`id` missing or not a lower-case id"
    if not isinstance(profile.get("label"), str) or not profile["label"].strip():
        return "`label` missing"
    era = profile.get("era")
    if not isinstance(era, int) or not ERA_MIN <= era <= ERA_MAX:
        return f"`era` missing or outside {ERA_MIN}-{ERA_MAX}"
    if not isinstance(profile.get("country"), str) or not profile["country"].strip():
        return "`country` missing"
    r = profile.get("peakR")
    if not isinstance(r, (int, float)) or not 0 <= r <= 1:
        return "`peakR` missing or outside 0-1"
    shape = profile.get("shape")
    if not isinstance(shape, dict):
        return "`shape` missing"
    for a, v in shape.items():
        if a not in SHAPE_ATTRIBUTES:
            return f"unknown attribute `{a}` in `shape`"
        if not isinstance(v, (int, float)) or abs(v) > SHAPE_LIMIT:
            return f"`shape.{a}` is not a number within +-{int(SHAPE_LIMIT)}"
    if len(shape) < MIN_SHAPE:
        return f"`shape` needs at least {MIN_SHAPE} attributes"
    pos = profile.get("position")
    if pos is not None and position_name(pos) is None:
        return f"unknown `position` `{pos}`"
    age = profile.get("peakAge")
    if "peakAge" in profile and (not isinstance(age, int) or not 15 <= age <= 45):
        return "`peakAge` outside 15-45"
    if profile.get("arc") not in (None, "early", "prime", "late"):
        return "`arc` must be early, prime or late"
    for k in ("temperament", "constitution", "fame"):
        v = profile.get(k)
        if v is not None and (not isinstance(v, (int, float)) or not 0 <= v <= 100):
            return "`temperament`, `constitution` and `fame` are 0-100"
    return None


def position_name(value):
    """A position's data id from a data id or an enum name ("full-back", "FULL_BACK"), else None."""
    if not isinstance(value, str):
        return None
    v = value.strip()
    for data_id, (enum, _line) in POSITIONS.items():
        if v == data_id or v.upper().replace("-", "_") == enum:
            return data_id
    return None


# ------------------------------------------------------------------ reading a data tree (folder or jar/zip)

class Tree:
    """A gamedata tree in a folder or under ``gamedata/`` of a zip (a release jar)."""

    def __init__(self, source: Path):
        self.zip = None
        self.base = ""
        self.dir = None
        if source.is_file() and zipfile.is_zipfile(source):
            self.zip = zipfile.ZipFile(source)
            names = self.zip.namelist()
            hits = sorted(n[: -len("index.txt")] for n in names if n.endswith("gamedata/index.txt"))
            if not hits:
                hits = sorted({n[: n.index("gamedata/") + len("gamedata/")] for n in names if "gamedata/" in n})
            if not hits:
                raise SystemExit(f"{source}: no gamedata/ in this archive")
            self.base = hits[0]
            self.names = names
        elif source.is_dir():
            self.dir = source
        else:
            raise SystemExit(f"{source}: not a folder or a jar/zip")

    def read(self, rel: str):
        if self.zip is not None:
            try:
                return self.zip.read(self.base + rel).decode("utf-8-sig")
            except KeyError:
                return None
        p = self.dir / rel
        return p.read_text(encoding="utf-8-sig") if p.is_file() else None

    def json(self, rel: str):
        text = self.read(rel)
        return json.loads(text) if text is not None else None

    def dirs(self, rel: str):
        """The sub-folder names of ``rel`` ("" for the root), sorted."""
        if self.zip is not None:
            prefix = self.base + (rel + "/" if rel else "")
            out = set()
            for n in self.names:
                if n.startswith(prefix) and "/" in n[len(prefix):]:
                    out.add(n[len(prefix):].split("/", 1)[0])
            return sorted(out)
        d = self.dir / rel if rel else self.dir
        return sorted(x.name for x in d.iterdir() if x.is_dir()) if d.is_dir() else []

    def packs(self):
        """The pack folders in load order: index.txt when present, else core first then by name; "" for a single pack."""
        if self.read("pack.json") is not None:
            return [""]
        index = self.read("index.txt")
        if index is not None:
            listed = [ln.strip() for ln in index.splitlines() if ln.strip() and not ln.startswith("#")]
            return [p for p in listed if self.read(p + "/pack.json") is not None or self.dirs(p + "/seasons")]
        found = [d for d in self.dirs("") if self.read(d + "/pack.json") is not None or self.dirs(d + "/seasons")]
        return sorted(found, key=lambda d: (d != "core", d))


def season_year(season: str):
    m = re.match(r"^(\d{4})", str(season))
    return int(m.group(1)) if m else None


def is_generated(p: dict) -> bool:
    """D65 label (same as validate.is_labelled_generated)."""
    return (p.get("generated") is True or str(p.get("notes", "")).lower().startswith("generated")
            or str(p.get("source", "")).lower().startswith("generated"))


def age_on(born, year):
    """His age on 1 September of ``year`` (a year-only birth counts from 1 January), or None."""
    m = re.match(r"^(\d{4})(?:-(\d{2})-(\d{2}))?", born) if isinstance(born, str) else None
    if not m or year is None:
        return None
    y = int(m.group(1))
    age = year - y
    if m.group(2) and (int(m.group(2)), int(m.group(3))) > (9, 1):
        age -= 1
    return age


def label_of(person: dict) -> str:
    first = " ".join(str(person.get("firstName") or "").split())
    last = " ".join(str(person.get("lastName") or "").split())
    return (first + " " + last).strip() if first and last else (last or first)


def from_packs(tree: Tree, only=None, year_from=None, year_to=None, warn=None):
    """The profiles of every rated sourced man of the tree (one per person, at his best season)."""
    warn = warn or (lambda msg: None)
    packs = [p for p in tree.packs() if not only or p in only or (p == "" and "" in only)]
    aliases = {}
    for p in packs:
        a = tree.json((p + "/" if p else "") + "aliases.json")
        if isinstance(a, dict) and isinstance(a.get("person"), dict):
            aliases.update(a["person"])
    people, generated = {}, set()
    for p in tree.packs():  # men of any pack of the tree (a later squad names men of core)
        recs = tree.json((p + "/" if p else "") + "people.json")
        for rec in recs if isinstance(recs, list) else []:
            if isinstance(rec, dict) and isinstance(rec.get("id"), str):
                (generated.add(rec["id"]) if is_generated(rec) else people.setdefault(rec["id"], rec))
    best = {}
    for p in packs:
        prefix = (p + "/" if p else "") + "seasons"
        for season in tree.dirs(prefix):
            year = season_year(season)
            if year is None or (year_from and year < year_from) or (year_to and year > year_to):
                continue
            squads = tree.json(f"{prefix}/{season}/squads.json")
            for sq in squads if isinstance(squads, list) else []:
                ratings = sq.get("ratings") or {}
                positions = sq.get("positions") or {}
                drib = sq.get("dribbling") or {}
                fiq = sq.get("footballIq") or {}
                for pid in sorted(ratings):
                    rating = ratings[pid]
                    if not isinstance(rating, dict):
                        continue
                    canon = aliases.get(pid, pid)
                    if canon in generated or pid in generated:
                        continue
                    person = people.get(canon) or people.get(pid)
                    if person is None:
                        warn(f"{season} {sq.get('club')}: {pid} has no person record, skipped")
                        continue
                    tier = rating.get("tier")
                    r = rating.get("R")
                    if isinstance(tier, int):  # a hand tier wins over R (DATA_MODEL "Ratings")
                        peak, r = tier_r(tier), None
                    elif isinstance(r, (int, float)):
                        peak, tier = float(r), None
                    else:
                        continue
                    cand = (peak, -year, season, sq, pid, person, rating, tier, r,
                            (positions.get(pid) or {}).get("position"),
                            (drib.get(pid) or {}).get("value"), (fiq.get(pid) or {}).get("value"))
                    old = best.get(person["id"])
                    if old is None or (cand[0], cand[1]) > (old[0], old[1]):
                        best[person["id"]] = cand
    out = []
    for person_id in sorted(best):
        peak, neg_year, season, sq, pid, person, rating, tier, r, pos, drib, fiq = best[person_id]
        year = -neg_year
        roles = [x for x in (rating.get("roles") or []) if isinstance(x, str) and x.strip()]
        age = age_on(person.get("born"), year)
        position = position_name(pos) if pos else None
        attrs = expected_attributes(position, tier=tier, r=r, age=age, roles=roles,
                                    dribbling=drib if isinstance(drib, (int, float)) else None,
                                    football_iq=fiq if isinstance(fiq, (int, float)) else None)
        profile = {
            "id": person_id.lower(),
            "label": label_of(person),
            "era": year,
            "country": person.get("country"),
            "peakR": round3(peak),
            "shape": shape_of(attrs),
            "dataId": person_id,
        }
        if position:
            profile["position"] = position
        if roles:
            profile["roles"] = roles
        if age is not None and 15 <= age <= 45:
            profile["peakAge"] = age
            profile["arc"] = arc_of(age)
        if isinstance(person.get("birthArea"), str) and person["birthArea"].strip():
            profile["birthArea"] = person["birthArea"].strip()
        profile["fame"] = fame_of(peak if r is not None else (max(1, min(5, tier)) - 1) / 4.0,
                                  rating.get("evidence") if isinstance(rating.get("evidence"), dict) else None, roles)
        out.append(profile)
    return out


# ------------------------------------------------------------------ reading a table (CSV)

def slug(text: str) -> str:
    s = re.sub(r"[^a-z0-9]+", "-", text.lower()).strip("-")
    return s or "man"


def _num(v):
    try:
        return float(str(v).strip())
    except (TypeError, ValueError):
        return None


def from_csv(text: str, attr_range=(3.0, 23.0), ability_range=None, warn=None):
    """The profiles of a table, one per row, in row order (ids made unique with -2, -3 ...)."""
    warn = warn or (lambda msg: None)
    reader = csv.DictReader(io.StringIO(text.lstrip("﻿")))
    canon = {a.lower(): a for a in SHAPE_ATTRIBUTES}
    scale = 20.0 / (attr_range[1] - attr_range[0]) if attr_range[1] > attr_range[0] else 1.0
    out, seen = [], set()
    for n, raw in enumerate(reader, start=2):
        row = {str(k).strip().lower(): (v.strip() if isinstance(v, str) else v) for k, v in raw.items() if k}
        get = lambda k: row.get(k.lower()) or None  # noqa: E731
        label = get("label") or get("name") or " ".join(x for x in (get("firstName"), get("lastName")) if x)
        era = season_year(get("era") or get("season") or "")
        country = get("country")
        if not label or era is None or not country:
            warn(f"row {n}: needs a name, an era/season and a country, skipped")
            continue
        r = _num(get("peakR"))
        tier = _num(get("tier"))
        ability = _num(get("ability"))
        if r is None and tier is not None:
            r_from, tier_i = tier_r(int(tier)), int(tier)
        elif r is None and ability is not None and ability_range and ability_range[1] > ability_range[0]:
            r_from, tier_i = (ability - ability_range[0]) / (ability_range[1] - ability_range[0]), None
        else:
            r_from, tier_i = r, None
        if r_from is None:
            warn(f"row {n} ({label}): needs peakR, tier or ability (with --ability-range), skipped")
            continue
        peak = max(0.0, min(1.0, r_from))
        roles = [x.strip() for x in (get("roles") or "").split(";") if x.strip()]
        pos_raw = get("position")
        position = position_name(pos_raw) if pos_raw else None
        if pos_raw and position is None:
            warn(f"row {n} ({label}): unknown position `{pos_raw}`, left out")
        age = _num(get("peakAge"))
        age = int(age) if age is not None else age_on(get("born"), era)
        attrs = {canon[k]: _num(v) for k, v in row.items() if k in canon and _num(v) is not None}
        if len(attrs) >= MIN_SHAPE:
            shape = shape_of(attrs, scale)
            shape = {a: max(-SHAPE_LIMIT, min(SHAPE_LIMIT, v)) for a, v in shape.items()}
        else:
            shape = shape_of(expected_attributes(position, tier=tier_i,
                                                 r=None if tier_i is not None else peak, age=age, roles=roles))
        given = (get("id") or "").lower()
        pid = given if ID.match(given) else slug(get("id") or f"{label}-{era}")
        base, k = pid, 2
        while pid in seen:
            pid, k = f"{base}-{k}", k + 1
        seen.add(pid)
        profile = {"id": pid, "label": label, "era": era, "country": country, "peakR": round3(peak), "shape": shape}
        if position:
            profile["position"] = position
        if roles:
            profile["roles"] = roles
        if age is not None and 15 <= age <= 45:
            profile["peakAge"] = age
        arc = get("arc")
        if arc in ("early", "prime", "late"):
            profile["arc"] = arc
        elif "peakAge" in profile:
            profile["arc"] = arc_of(age)
        if get("birthArea"):
            profile["birthArea"] = get("birthArea")
        for k2 in ("temperament", "constitution"):
            v = _num(get(k2))
            if v is not None:
                profile[k2] = max(0.0, min(100.0, v))
        fame = _num(get("fame"))
        if fame is not None:
            profile["fame"] = int(max(0, min(100, round_half_up(fame))))
        if get("dataId"):
            profile["dataId"] = get("dataId")
        out.append(profile)
    return out


# ------------------------------------------------------------------ writing

def build(profiles, title, source, warn=None):
    """The archive document: profiles the loader would refuse are left out (reason to ``warn``), ids made unique."""
    warn = warn or (lambda msg: None)
    kept, seen = [], set()
    for p in profiles:
        why = check(p)
        if why is None and p["id"] in seen:
            why = f"id `{p['id']}` repeated"
        if why:
            warn(f"profile {p.get('id')!r} left out: {why}")
            continue
        seen.add(p["id"])
        kept.append(p)
    return {"format": FORMAT, "title": title, "source": source, "profiles": kept}


def dump(doc) -> str:
    return json.dumps(doc, ensure_ascii=False, indent=2) + "\n"


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__.split("\n\n")[0])
    sub = ap.add_subparsers(dest="mode", required=True)
    pk = sub.add_parser("packs", help="from a Futtoboru data tree (folder, pack, or release jar/zip)")
    pk.add_argument("source", nargs="?", default=str(GAMEDATA))
    pk.add_argument("--pack", action="append", help="only these pack folders (repeat)")
    pk.add_argument("--from", dest="year_from", type=int)
    pk.add_argument("--to", dest="year_to", type=int)
    cs = sub.add_parser("csv", help="from a table of another database or a modder's set")
    cs.add_argument("source")
    cs.add_argument("--attr-range", nargs=2, type=float, default=[3.0, 23.0], metavar=("LO", "HI"))
    cs.add_argument("--ability-range", nargs=2, type=float, metavar=("LO", "HI"))
    for p in (pk, cs):
        p.add_argument("--id", required=True, help="archive id = folder name (lower-case, author.slug)")
        p.add_argument("--title")
        p.add_argument("--source-line", dest="source_line")
        p.add_argument("--mods", default="mods/data", help="mod data folder (archive lands in MODS/<id>/archive.json)")
        p.add_argument("--out", help="write exactly this file instead")
        p.add_argument("--stdout", action="store_true")
    a = ap.parse_args(argv)
    if not ID.match(a.id):
        ap.error("--id must be a lower-case id (letters, digits, . _ -)")
    warn = lambda msg: print("warning: " + msg, file=sys.stderr)  # noqa: E731
    src = Path(a.source)
    if a.mode == "packs":
        tree = Tree(src)
        profiles = from_packs(tree, set(a.pack) if a.pack else None, a.year_from, a.year_to, warn)
        what = f"the record of {src.name}"
    else:
        profiles = from_csv(src.read_text(encoding="utf-8-sig"), tuple(a.attr_range),
                            tuple(a.ability_range) if a.ability_range else None, warn)
        what = f"the table {src.name}"
    doc = build(profiles, a.title or a.id, a.source_line or f"{TOOL} from {what}", warn)
    text = dump(doc)
    if a.stdout:
        sys.stdout.write(text)
        return 0
    out = Path(a.out) if a.out else Path(a.mods) / a.id / "archive.json"
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(text, encoding="utf-8", newline="\n")
    print(f"{len(doc['profiles'])} profiles -> {out}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
