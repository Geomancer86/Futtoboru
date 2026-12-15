"""ECON-01 (D61 F5): build staged money by season. `python tools/data/economy_build.py <season|--all>` writes
docs/data/staging/seasons/<season>/economy.json and contracts.json in the shape of core 1888-89, from the sourced
proposals (proposed/era_money_R-*.json, gates_R-418.json, economy_R-704.json). Every value carries provenance
(`provenance[field]`: status sourced | inherited | missing, printed amount, pence, confidence, sources); a value with
no source for the season is inherited from the latest earlier season (D61 G2: L1 inherit allowed, L2 needs sourced).
`--all` also writes docs/data/staging/ECON-01_REPORT.md (coverage 1888-89..1899-1900). Read-only on gamedata/core.
"""
from __future__ import annotations

import argparse
import copy
import json
import math
import re
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
REPO = HERE.parent.parent
STAGING = REPO / "docs" / "data" / "staging"
CORE_ROOT = REPO / "futtoboru-core" / "src" / "main" / "resources" / "gamedata"
BASE_SEASON = "1888-89"
FIRST, LAST = 1888, 1899
STANDINGS = ("league", "other", "amateur")

# gate items: (file, field). Wages live in contracts.json, admission and prize money in economy.json.
CORE_ITEMS = (("contracts", "seasonWageMin"), ("contracts", "seasonWageMax"),
              ("economy", "leagueAdmissionPence"), ("economy", "prizeMoneyPence"))
# core 1888-89 league values that the core notes/DATA_MODEL call sourced (the rest is placeholder, D30)
BASE_SOURCED = {"seasonWageMin", "seasonWageMax", "leagueAdmissionPence", "cupAdmissionPence"}
WAGE_FIELDS = ("seasonWage", "summerWage")

# R-704 item name -> (file, field, reducer, unit)
ITEM_MAP = {
    "wage-min": ("contracts", "seasonWageMin", min, "shillings"),
    "wage-max": ("contracts", "seasonWageMax", max, "shillings"),
    "wage-top": ("contracts", "seasonWageMax", max, "shillings"),
    "summer-wage-min": ("contracts", "summerWageMin", min, "shillings"),
    "summer-wage-max": ("contracts", "summerWageMax", max, "shillings"),
    "admission": ("economy", "leagueAdmissionPence", max, "pence"),
    "cup-admission": ("economy", "cupAdmissionPence", max, "pence"),
    "friendly-admission": ("economy", "friendlyAdmissionPence", max, "pence"),
    "prize-money": ("economy", "prizeMoneyPence", max, "pence"),
}
PER_WEEK = {"week": 1.0, "weekly": 1.0, "year": 1 / 52, "annum": 1 / 52, "month": 12 / 52, "season": 1 / 35}
_LSD = re.compile(r"(\d+(?:\.\d+)?)\s*(guineas?|gns?|£|l|s|d)(?![a-z])")


LAST_PACK = 1938  # last season start year of the pack range (1938-39)
START_SEASONS = ("1888-89", "1892-93", "1893-94", "1898-99", "1905-06", "1919-20", "1925-26")  # D61 Q-6 start seasons
_SEASON_DIR = re.compile(r"^(\d{4})-(\d{2}|\d{4})$")


def seasons(staging: Path = STAGING) -> list:
    """The chain built, in start-year order: 1888-89..1899-1900, every start season, and every season with a staged
    folder (2026-12-04, D61 PM: later start seasons had no build). Each season inherits from the one before it."""
    names = {f"{y}-{(y + 1) % 100:02d}" if y != 1899 else "1899-1900" for y in range(FIRST, LAST + 1)}
    names |= set(START_SEASONS)
    sdir = staging / "seasons"
    if sdir.is_dir():
        # capped at the pack range (pack_ready.SEASONS ends 1938-39): inheriting 1888 wages / the 1890 6d rule into modern
        # staged seasons would be misleading, not a build
        names |= {p.name for p in sdir.iterdir() if p.is_dir() and _SEASON_DIR.match(p.name) and FIRST <= int(p.name[:4]) <= LAST_PACK}
    return sorted(names, key=lambda s: int(s[:4]))


def window(season: str):
    y = int(season[:4])
    return f"{y}-07-01", f"{y + 1}-06-30"


def _norm(d) -> str:
    parts = str(d or "").split("-")
    parts += ["01"] * (3 - len(parts))
    return "-".join(parts[:3])


def _json(path: Path, default):
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return default


def parse_lsd(text):
    """Pence from a printed sum: '£4 5s 3d', '2s 6d', '10s.', '6d', '£12', '2 guineas', '1/6'. None when unreadable."""
    if isinstance(text, (int, float)):
        return float(text)
    s = str(text or "").strip().lower().replace(",", "").replace("pounds", "£")
    m = re.fullmatch(r"(\d+)/(\d+|-)", s)
    if m:
        return float(int(m.group(1)) * 12 + (0 if m.group(2) == "-" else int(m.group(2))))
    s = re.sub(r"£\s*(\d+(?:\.\d+)?)", r"\1£", s)  # '£4' -> '4£'
    total, hit = 0.0, False
    for num, unit in _LSD.findall(s):
        n = float(num)
        hit = True
        if unit.startswith("g"):
            total += n * 252
        elif unit in ("£", "l"):
            total += n * 240
        elif unit == "s":
            total += n * 12
        else:
            total += n
    return total if hit else None


def _num(x):
    return int(x) if float(x).is_integer() else round(float(x), 2)


def _prov(status, value, **kw):
    d = {"status": status, "value": value}
    d.update({k: v for k, v in kw.items() if v is not None})
    return d


def _is_wage(field: str) -> bool:
    return field.startswith(WAGE_FIELDS)


def _base(core_root: Path):
    out = {}
    for f in ("economy", "contracts"):
        recs = _json(core_root / "core" / "seasons" / BASE_SEASON / f"{f}.json", [])
        out[f] = {r["standing"]: r for r in recs if isinstance(r, dict) and r.get("standing")}
    return out


def _candidates(season: str, proposed: Path):
    """Candidates for the season: {(standing, file, field): [(value, printed, conf, sources, note)]} plus evidence rows."""
    lo, hi = window(season)
    cand: dict = {}
    ev: list = []

    def add(key, val, printed, conf, sources, note, standing="league"):
        cand.setdefault((standing,) + key, []).append((val, printed, conf, sources, note))

    for f in sorted(proposed.glob("era_money_R-*.json")) if proposed.exists() else []:
        d = _json(f, {})
        if not isinstance(d, dict):
            continue
        for e in d.get("proposedEvents") or []:
            if not isinstance(e, dict) or not (lo <= _norm(e.get("effective") or e.get("announced")) <= hi):
                continue
            ev.append({"id": e.get("id"), "param": e.get("param"), "value": e.get("value"), "confidence": e.get("confidence")})
            if e.get("param") == "economy.minAdmissionPence" and isinstance(e.get("value"), (int, float)):
                add(("economy", "leagueAdmissionPence"), e["value"], f"{e['value']}d (League minimum admission rule)",
                    e.get("confidence", "unverified"), e.get("sources") or [], e.get("id"))
        for e in d.get("proposedFacts") or []:
            if not isinstance(e, dict) or e.get("season") != season:
                continue
            if (e.get("kind") == "wage" and e.get("club") is None and e.get("per") in PER_WEEK
                    and isinstance(e.get("amountPence"), (int, float))
                    and re.search(r"best|top", str(e.get("subject", "")), re.I)):
                sh = e["amountPence"] * PER_WEEK[e["per"]] / 12
                add(("contracts", "seasonWageMax"), sh, f"{_num(sh)}s a week ({e.get('subject')})",
                    e.get("confidence", "unverified"), e.get("sources") or [], e.get("id"))
            elif e.get("kind") in ("club-accounts", "match-gate-receipts"):
                ev.append({"id": e.get("id"), "club": e.get("club"), "kind": e.get("kind"), "items": e.get("items")})
    g = _json(proposed / "gates_R-418.json", {})
    for r in (g.get("seasonAverages") or []) if isinstance(g, dict) else []:
        if isinstance(r, dict) and r.get("season") == season:
            ev.append({"kind": "season-average-crowd", **{k: v for k, v in r.items() if k != "sources"}})

    rows = []  # every economy_R-*.json (R-704, R-732, R-758...), not only R-704's file (2026-12-04)
    for f in sorted(proposed.glob("economy_R-*.json")) if proposed.exists() else []:
        d = _json(f, [])
        d = d.get("rows", []) if isinstance(d, dict) else d
        rows += d if isinstance(d, list) else []
    for r in rows:
        if not isinstance(r, dict) or r.get("season") != season:
            continue
        item = re.sub(r"[_\s]+", "-", str(r.get("item", "")).lower())
        club = str(r.get("club") or "league")
        pence = r.get("amountPence") if isinstance(r.get("amountPence"), (int, float)) else parse_lsd(r.get("amount"))
        src = r.get("source") or r.get("sources") or []
        src = [src] if isinstance(src, str) else list(src)
        if item in ITEM_MAP and club in STANDINGS and pence is not None and src:
            file, field, _red, unit = ITEM_MAP[item]
            val = pence
            if unit == "shillings":
                val = pence * PER_WEEK.get(str(r.get("per", "week")), 1.0) / 12
            add((file, field), val, str(r.get("amount", pence)), r.get("confidence", "unverified"), src, r.get("notes"), standing=club)
        else:
            ev.append({"item": item, "club": club, "amount": r.get("amount"), "source": src, "sourced": bool(src)})
    return cand, ev


def _reducer(field: str):
    return next((x[2] for x in ITEM_MAP.values() if x[1] == field), max)


# D65: sourced rules that stay in force in later seasons (the 6d League minimum set at the 1890 annual meeting)
RULE_ITEMS = {"leagueAdmissionPence": "1890 annual meeting"}


def _record(f, st, prev, prev_season, base):
    """The standing's record before this season's sourced rows: core base (first season) or the previous season, inherited."""
    if prev is None:
        rec = copy.deepcopy(base[f].get(st) or {"standing": st})
        prov = {}
        for k, v in rec.items():
            if k in ("standing", "clubs", "confidence", "sources", "notes"):
                continue
            sourced = st == "league" and k in BASE_SOURCED
            prov[k] = _prov("sourced" if sourced else "inherited", v, confidence="unverified" if sourced else "placeholder",
                            sources=rec.get("sources") if sourced else None, inheritedFrom=None if sourced else "core placeholder")
        return rec, prov
    rec = copy.deepcopy(next(r for r in prev[f] if r["standing"] == st))
    prov = {}
    for k, p in rec.pop("provenance", {}).items():
        p = dict(p)
        if p["status"] == "rule-in-force":
            pass  # D65: a sourced rule stays in force until a later rule changes it
        elif p["status"] == "sourced" and st == "league" and k in RULE_ITEMS and prev_season >= "1890-91":
            p.update(status="rule-in-force", source=RULE_ITEMS[k])
            p.pop("sources", None)
            p.pop("note", None)
        elif p["status"] == "sourced":
            p.update(status="inherited", inheritedFrom=prev_season)
            p.pop("sources", None)
            p.pop("note", None)
        prov[k] = p
    return rec, prov


def build_all(staging: Path = STAGING, core_root: Path = CORE_ROOT) -> dict:
    """Chain every season of seasons(staging) (1888-89 onward); returns {season: {'economy': [..], 'contracts': [..], 'evidence': [..]}}."""
    proposed = staging / "proposed"
    base = _base(core_root)
    prev, prev_season, out = None, None, {}
    for season in seasons(staging):
        cand, ev = _candidates(season, proposed)
        res = {}
        for f in ("economy", "contracts"):
            recs = []
            for st in STANDINGS:
                rec, prov = _record(f, st, prev, prev_season, base)
                new_src, new_fields = [], []
                for (cst, cf, field), rows in cand.items():
                    if cst != st or cf != f:
                        continue
                    val = _reducer(field)(r[0] for r in rows)
                    pick = next(r for r in rows if r[0] == val)
                    srcs = sorted({s for r in rows for s in r[3]})
                    rec[field] = _num(val)
                    prov[field] = _prov("sourced", _num(val), printed=pick[1], pence=_num(val * 12 if _is_wage(field) else val),
                                        confidence=pick[2], sources=srcs, note=pick[4])
                    new_src += srcs
                    new_fields.append(field)
                if f == "economy" and "prizeMoneyPence" not in prov:
                    prov["prizeMoneyPence"] = _prov("missing", None)
                for k, p in prov.items():
                    if "pence" not in p and isinstance(p.get("value"), (int, float)):
                        p["pence"] = _num(p["value"] * 12) if _is_wage(k) else p["value"]
                if new_src:
                    rec["confidence"] = "unverified"
                    rec["sources"] = sorted(set(new_src))
                    got = new_fields
                    rec["notes"] = f"{season}: sourced fields {', '.join(sorted(set(got)))}; the rest inherited (see provenance)."
                else:
                    rec["confidence"] = "placeholder"
                    rec["sources"] = rec.get("sources") or []
                    rec["notes"] = f"{season}: no staged money row; every field inherited (see provenance)." if season != BASE_SEASON else rec.get("notes", "")
                rec["provenance"] = prov
                recs.append(rec)
            res[f] = recs
        res["evidence"] = ev
        out[season] = res
        prev, prev_season = res, season
    fill_league_items(out)
    return out


# D67: at L1/L2 an item the season lacks counts when inherited from the nearest sourced season (`inherit-sourced`, naming it)
# or, with no sourced season at all, generated from an era baseline (`generated`). Placeholder constants (D30).
GENERATED_BASELINE = {"seasonWageMin": 20, "seasonWageMax": 50, "leagueAdmissionPence": 6, "prizeMoneyPence": 2400}
GEN_NOTE = "generated D67: era baseline (placeholder, tools/data/economy_build.py); replace when research finds the figure."


def _nearest_sourced(built: dict, order: list, i: int, f: str, field: str):
    """The closest season (an earlier one wins a tie) whose league `field` is `sourced`, as (season, record), else None."""
    best = None
    for j, s in enumerate(order):
        rec = next((r for r in built[s][f] if r["standing"] == "league"), {})
        if (rec.get("provenance") or {}).get(field, {}).get("status") != "sourced":
            continue
        key = (abs(int(s[:4]) - int(order[i][:4])), j > i)
        if best is None or key < best[0]:
            best = (key, s, rec)
    return best and (best[1], best[2])


def fill_league_items(built: dict) -> None:
    """D67 post-pass on the league standing's four gate items still `inherited` or `missing` (a sourced or rule-in-force
    item is never touched): `inherit-sourced` with `inheritedFrom` = the nearest sourced season, else `generated`."""
    order = list(built)
    for i, season in enumerate(order):
        for f, field in CORE_ITEMS:
            rec = next(r for r in built[season][f] if r["standing"] == "league")
            prov = rec["provenance"]
            if prov.get(field, {}).get("status", "missing") not in ("inherited", "missing"):
                continue
            near = _nearest_sourced(built, order, i, f, field)
            if near:
                src_season, src = near
                val = src[field] if field in src else src["provenance"][field]["value"]
                prov[field] = _prov("inherit-sourced", val, pence=_num(val * 12 if _is_wage(field) else val),
                                    inheritedFrom=src_season, confidence="placeholder")
            else:
                val = GENERATED_BASELINE[field]
                prov[field] = _prov("generated", val, pence=_num(val * 12 if _is_wage(field) else val),
                                    confidence="placeholder", note=GEN_NOTE)
            if field != "prizeMoneyPence":
                rec[field] = val


def league_status(files: dict) -> dict:
    """{field: status} of the four core items on the league standing."""
    out = {}
    for f, field in CORE_ITEMS:
        rec = next((r for r in files.get(f) or [] if r.get("standing") == "league"), {})
        out[field] = (rec.get("provenance") or {}).get(field, {}).get("status", "missing")
    return out


PROVENANCE_FILE = "economy_provenance.json"
NOT_CORE = ("provenance", "prizeMoneyPence")  # kept out of the core-shaped files, written to the sidecar


def write(built: dict, staging: Path = STAGING, which=None) -> None:
    """Core-shaped economy.json/contracts.json (not for 1888-89, which core already holds) plus the sidecar
    `economy_provenance.json` {economy|contracts: {standing: {field: provenance}}} for every season."""
    for season in which or built:
        d = staging / "seasons" / season
        d.mkdir(parents=True, exist_ok=True)
        side = {}
        for f in ("economy", "contracts"):
            side[f] = {r["standing"]: r["provenance"] for r in built[season][f]}
            if season == BASE_SEASON:
                continue
            recs = [{k: v for k, v in r.items() if k not in NOT_CORE} for r in built[season][f]]
            (d / f"{f}.json").write_text(json.dumps(recs, indent=2, ensure_ascii=False) + chr(10), encoding="utf-8")
        (d / PROVENANCE_FILE).write_text(json.dumps(side, indent=2, ensure_ascii=False) + chr(10), encoding="utf-8")


def report(built: dict) -> str:
    out = ["# ECON-01 report: money by season (1888-89 onward: start seasons and staged seasons)", "",
           "Built by `python tools/data/economy_build.py --all`. S = sourced for the season, I = inherited from the latest earlier season, "
           "M = missing, R = rule-in-force, and (D67, L1/L2 only) the 3 levels `inherit-sourced` = taken from the nearest sourced season, "
           "`generated` = an era baseline (placeholder). Gate items (league standing): wage min/max (contracts.json), admission and prize money "
           "(economy.json). G2 season economy is `sourced` (L3) when all four are S or R; `L1/L2 fill` also counts inherit-sourced and generated. `evidence` = rows kept in the build only "
           "(club accounts, gate receipts, season crowd averages, rules, R-704 club rows).", "",
           "| Season | wage min | wage max | admission | prize money | G2 | evidence |", "|---|---|---|---|---|---|---|"]
    tot = {}
    for s, files in built.items():
        st = league_status(files)
        sym = {k: v[0].upper() for k, v in st.items()}
        for k, v in st.items():
            t = tot.setdefault(k, {})
            t[v] = t.get(v, 0) + 1
        ok = all(v in ("sourced", "rule-in-force") for v in st.values())
        out.append(f"| {s} | {sym['seasonWageMin']} | {sym['seasonWageMax']} | {sym['leagueAdmissionPence']} | "
                   f"{sym['prizeMoneyPence']} | {'sourced' if ok else 'L1/L2 fill'} | {len(files['evidence'])} |")
    out += ["", "## Top missing / inherited items", "", "| Item | sourced | rule-in-force | inherit-sourced | generated | other |", "|---|---|---|---|---|---|"]
    for k, c in sorted(tot.items(), key=lambda kv: kv[1].get("sourced", 0)):
        other = sum(n for st_, n in c.items() if st_ not in ("sourced", "rule-in-force", "inherit-sourced", "generated"))
        out.append(f"| {k} | {c.get('sourced', 0)} | {c.get('rule-in-force', 0)} | {c.get('inherit-sourced', 0)} | "
                   f"{c.get('generated', 0)} | {other} |")
    out += ["", "Notes: 1888-89 wage and admission are the core's sourced values (RECRUITMENT_1888-1900.md 4.2, GROUNDS_1888-89.md). "
            "Admission 6d from 1890-91 is the League minimum-admission rule (R-411, unverified, a floor, not a price). Wage max 1890-91 "
            "is the 'best players 5 pounds a week' fact (R-418, unverified). Prize money is in no proposal yet: it needs R-704 rows "
            "(item `prize-money`, club `league`). The `other` and `amateur` standings stay inherited from the core placeholders.", ""]
    return "\n".join(out)


# ---------------------------------------------------------------------------------------------------------------------
# START65-06 (START_1965): `python tools/data/economy_build.py 1965-66 [--write]`
# Opening money of the 129 English + Scottish clubs of `proposed/club_strength_1965-66.json`. Output: `proposed/club_setup_START65-06.json`
# (one row per club: balance in pounds, wageBill in pounds a year, contractBand, each with a source object); START65-07 reads it
# next to club_setup_START65-05.json (ground/capacity). Earlier seasons' economy.json/contracts.json are not touched.
# Strength bands (percentile_world, same cuts as fill_grounds): 1 top quarter -> wage standing `leading`, 2 and 3 -> `middling`,
# 4 -> `small`; the weekly band is the ECO-11 1961 band of that standing in core recruitment/wages.json (no cap after 18 Jan 1961).
# Average weekly wage = min + (max - min) * (0.15 + 0.35 * t), t the club's place inside its standing's percentile range, +-5%
# jitter; wage bill = 22 paid players * average * 52 weeks (pence -> pounds). Balance = 0.25 * wage bill + 2 pounds a seat of
# the ground (club_setup_START65-05 capacity, the gate reserve) with 0.8-1.2 jitter, rounded to 100. All `placeholder` (D30); a row of
# `proposed/economy_1965_RP-31.json` (club, optional balance (pounds), wageBill (pounds a year), sources) wins and keeps its sources.
# Deterministic (seeded per club); a second run changes nothing.
SEASON65 = "1965-66"
SETUP65_06 = "club_setup_START65-06.json"
RP31 = "economy_1965_RP-31.json"
SRC65 = "tools/data/economy_build.py START65-06 (generated placeholder, D30)"
PAID_SQUAD = 22
STAND65 = ((75.0, "leading", 75.0, 100.0), (25.0, "middling", 25.0, 75.0), (0.0, "small", 0.0, 25.0))
SEAT_POUNDS = 2
# START65-16 (GAFFER-26 item 5): re-banding against `proposed/economy_1965_RP-31.json` (Chester Report 1968 anchors, all unverified).
# Per league (name as in club_strength_1965-66.json): "wage" scales the ECO-11 weekly band of the club's standing (and the band
# written to the row), "balance" scales the opening balance formula. Absent league = 1.0. Still `placeholder` (D30), now checked:
# tools/data/test_economy_1965.py compares the result with the anchors and states the tolerance and the gaps.
LEAGUE_FIT = {
    "England Division 1": {"wage": 0.84, "balance": 1.0},
    "England Division 2": {"wage": 1.0, "balance": 0.25},  # ECO65-ANCHOR: 0.26 -> 0.25, mean back under a quarter of income after the per-squad bills
    "England Division 3": {"wage": 1.0, "balance": 0.20},
    "England Division 4": {"wage": 1.0, "balance": 0.22},  # REBUILD65: RP-30 capacities, Div 4 mean back under 25% of income
    "Scotland Division 1": {"wage": 1.0, "balance": 0.42},
    "Scotland Division 2": {"wage": 0.5, "balance": 0.08},
}


# ECO65-ANCHOR (producer D79): a league whose anchor club printed its accounts for 1964-65 (`proposed/economy_1965_RP-31c.json`)
# is centred on them. The anchor club's wage bill is its printed players' wages line (sourced); every other generated bill of the
# league is the formula's figure times the one share that brings the anchor club's formula figure to that line (club band and
# jitter keep their ratios). The opening balance has no printed cash figure, so the anchor club's balance is an estimate:
# ANCHOR_BALANCE_SHARE of its printed year's income (gates + cup/other + season tickets), and the league's other balances take
# the share that brings the anchor club's formula balance to it. Everything derived stays `placeholder` with a note naming the
# anchor (D30).
RP31C = "economy_1965_RP-31c.json"
ACCOUNTS_ANCHOR = {"England Division 1": "everton"}
ANCHOR_WAGES = "club annual accounts 1964-65: players' wages"
ANCHOR_INCOME = ("club annual accounts 1964-65: League gate receipts", "club annual accounts 1964-65: cup-tie and other match receipts",
                 "club annual accounts 1964-65: season ticket sales")
# the lower divisions priced per squad from an anchored top division: Div 1 : Div 2 mean bill = Chester's ratio (RP-31 anchors)
PER_SQUAD65 = {"England Division 1": ("England Division 2", "England Division 3", "England Division 4")}
CHESTER_D1_D2 = round(2000 / 1560, 2)  # 1.28: Chester Report 1968 Table 4, average annual earnings 1964, Div 1 / Div 2
CHESTER_SRC = "https://archive.org/stream/op1269254-1001/op1269254-1001_djvu.txt"
ANCHOR_BALANCE_SHARE = 0.25  # placeholder (D30): a quarter of a year's income in hand at the start, as the D2-D4 test cap reads it
# ECO65-ANCHOR2 (WS PM): the bottom anchor. Chester Report 1968 para 164: the Fourth Division's wage bill 1963-66 was 2.4 million
# pounds, so 2,400,000 / 3 seasons / 24 clubs = 33,333 a club-year is the Div 4 mean bill. Div 1 stays on Everton; Divs 2-3 sit
# between the two anchors where the per-squad fit put them (their share of the log distance Div 1 -> Div 4 is kept).
CHESTER_D4_TOTAL, CHESTER_D4_SEASONS, CHESTER_D4_CLUBS = 2_400_000, 3, 24
CHESTER_D4_MEAN = CHESTER_D4_TOTAL / CHESTER_D4_SEASONS / CHESTER_D4_CLUBS
BOTTOM_ANCHOR65 = {"England Division 1": "England Division 4"}


# ECO65-PH2 (producer D79): members' money (season tickets and members' subscriptions, the ledger's `subscriptions`) per
# club, a squad field (pounds a year). Two anchors, like the wage bill: Division 1 on Everton's printed season-ticket sales
# 1964-65 (RP-31c, 78,572 against players' wages 76,687: members' money = 1.02 x the wage bill), Division 4 on Port Vale's
# printed 1964-65 accounts (RP-31d: gate receipts 24,117, players' wages 41,092; no season-ticket line, so its members'
# money is Everton's season tickets : League gates share, 0.585, of its gates, an estimate). Port Vale's own bill is its
# printed 1964-65 players' wages (the accounts year before the start, as Everton's); its 1965-66 line (54,552, the year's
# outcome, a 29,696 loss) is noted, not used: it sits above every band-1 club's generated bill. The other Division 4 bills
# take the one share that keeps the division's mean on Chester's bill (ANCHOR2). A club's members' money is
# its wage bill times its league's ratio; Divisions 2-3 (and Scotland, an English anchor borrowed) sit between the two
# ratios at their league's log position between the Div 1 and Div 4 mean bills (as ANCHOR2), clamped to the two.
# Everton's own figure is the printed one; every other figure `placeholder` with the anchor named (D30).
RP31D = "economy_1965_RP-31d.json"
SUBS_ANCHOR_TOP = ("England Division 1", "everton", "club annual accounts 1964-65: season ticket sales",
                   "club annual accounts 1964-65: League gate receipts")
SUBS_ANCHOR_BOTTOM = ("England Division 4", "burslem-port-vale", "1964-65")
# Exeter City (Div 3): its printed 1964-65 Red and White Club (gaming-act lottery) revenue and Supporters Club profit,
# both money members and supporters put in, are added to its generated members' money (RP-31d)
SUBS_ADDS = {"exeter-city": ("Red and White Club (gaming-act lottery) revenue", "Supporters Club annual profit (year to 30 June 1965)")}
# prices printed for a club, no holders' count, so no money: named in the note only (RP-31c, RP-31d)
SUBS_PRICES = {"leicester-fosse": "season tickets 7 to 10 guineas, terrace 4s, centre seat 11s, 1964-65 (club handbook, RP-31d)",
               "newton-heath": "season tickets 8.50 / 12.50 pounds, 1965-66 (RP-31c)"}


# ECO65-PH3 (RP-31e, all unverified): what a club pays a FOREIGN visiting side for a friendly. Printed once: Exeter City (Division 3)
# v Slovan Bratislava, a floodlit friendly (Grecian Archive report of 6 Dec 1965; one search snippet showed 1964): "Exeter City
# had to guarantee the Czech side 650" pounds, attendance 5,000 "disappointing". The anchor is Exeter's, so a Division 3 home
# club pays 650 pounds (13,000 shillings, the unit of `friendlyGuarantee`); every other division's home clubs scale it by the
# division's mean wage bill over Division 3's (the model has no gate figure per division). A home-nations visitor takes a share
# of it: ClubEconomy.domesticGuaranteeShare (economy.json, placeholder: nothing printed). Searched, nothing found for a domestic
# friendly's guarantee or price (RP-31, RP-31c, RP-31d, RP-31e).
FOREIGN_GUARANTEE_ANCHOR = ("England Division 3", "exeter-city", 650)
FOREIGN_GUARANTEE_SOURCE = ("Grecian Archive: Exeter City v Slovan Bratislava floodlit friendly, report of 6 Dec 1965 "
                            "(RP-31e, unverified; date flagged: one search snippet showed 1964)")


def _friendly65(out: list, strength: list) -> None:
    """ECO65-PH3: write `foreignGuarantee` (shillings) + `foreignGuaranteeSource` on every row, scaled by the division's mean bill."""
    anchor_lg, anchor_club, pounds = FOREIGN_GUARANTEE_ANCHOR
    lg_of = {s["club"]: s.get("league") for s in strength}
    m = {}
    for r in out:
        m.setdefault(lg_of.get(r["club"]), []).append(r["wageBill"])
    mean = {k: sum(v) / len(v) for k, v in m.items()}
    if anchor_lg not in mean:
        return
    for r in out:
        lg = lg_of.get(r["club"])
        k = mean[lg] / mean[anchor_lg]
        shillings = int(round(pounds * 20 * k / 20.0)) * 20  # whole pounds
        base = {"kind": "estimate", "confidence": "placeholder", "sources": [FOREIGN_GUARANTEE_SOURCE]}
        if r["club"] == anchor_club:
            r["foreignGuarantee"] = pounds * 20
            r["foreignGuaranteeSource"] = {**base, "kind": "sourced", "confidence": "unverified",
                                           "note": f"Exeter City had to guarantee the Czech side (Slovan Bratislava) {pounds} pounds, "
                                                   f"floodlit friendly, 6 Dec 1965 report; attendance 5,000 'disappointing'"}
        else:
            r["foreignGuarantee"] = shillings
            r["foreignGuaranteeSource"] = {**base, "note": (
                f"estimate: a foreign visitor's guarantee, Exeter City's printed {pounds} pounds (Division 3) x {k:.3f}, "
                f"{lg}'s mean wage bill over {anchor_lg}'s (placeholder, D30)")}


def _anchors(prop: Path, name: str) -> list:
    raw = _json(prop / name, {})
    return [a for a in (raw.get("anchors", []) if isinstance(raw, dict) else []) if isinstance(a, dict)]


def _members65(out: list, strength: list, prop: Path) -> None:
    """ECO65-PH2: write `subscriptions` + `subscriptionsSource` on every row; Port Vale's printed 1965-66 wage bill."""
    c_anchors, d_anchors = _anchors(prop, RP31C), _anchors(prop, RP31D)
    lg_of = {s["club"]: s.get("league") for s in strength}
    top_lg, top_club, st_fact, gate_fact = SUBS_ANCHOR_TOP
    bot_lg, bot_club, bot_season = SUBS_ANCHOR_BOTTOM

    def one(anchors, club, fact, season=None):
        return next((a for a in anchors if a.get("club") == club and str(a.get("fact", "")).startswith(fact)
                     and (season is None or a.get("season") == season)), None)
    st, gate = one(c_anchors, top_club, st_fact), one(c_anchors, top_club, gate_fact)
    wages = one(c_anchors, top_club, ANCHOR_WAGES)
    pv_w, pv_g = one(d_anchors, bot_club, "players' wages", bot_season), one(d_anchors, bot_club, "gate receipts", bot_season)
    if not (st and gate and wages and pv_w and pv_g):
        return
    rows = {r["club"]: r for r in out}
    # Port Vale's printed players' wages 1964-65 (sourced) replaces its generated bill; the rest of its division takes the
    # one share that keeps the Division 4 mean on Chester's bill (ANCHOR2)
    if bot_club in rows:
        r = rows[bot_club]
        r["wageBill"] = int(round(float(pv_w["decimalPounds"])))
        pv_next = one(d_anchors, bot_club, "players' wages", "1965-66")
        r["wageBillSource"] = {"kind": "sourced", "confidence": "unverified",
                               "sources": sorted({pv_w["source"]} | ({pv_next["source"]} if pv_next else set())),
                               "note": (f"Port Vale accounts 1964-65 (Division 3): players' wages {r['wageBill']:,} pounds, "
                                        f"gate receipts {int(pv_g['decimalPounds']):,}; 1965-66 (Division 4): players' wages "
                                        f"54,552, gates 30,994, loss 29,696")}
        rest = [x for x in out if lg_of.get(x["club"]) == bot_lg and x["club"] != bot_club]
        if rest:
            k = (CHESTER_D4_MEAN * (len(rest) + 1) - r["wageBill"]) / sum(x["wageBill"] for x in rest)
            for x in rest:
                x["wageBill"] = int(round(x["wageBill"] * k / 100.0)) * 100
                if x.get("wageBillSource", {}).get("note"):
                    x["wageBillSource"] = {**x["wageBillSource"], "note": x["wageBillSource"]["note"] + (
                        f"; x{k:.3f} so the division's mean stays on Chester's bill with Port Vale's printed 1964-65 "
                        f"wages ({r['wageBill']:,}) in it (ECO65-PH2)")}
    m = {}
    for r in out:
        m.setdefault(lg_of.get(r["club"]), []).append(r["wageBill"])
    mean = {k: sum(v) / len(v) for k, v in m.items()}
    st_gate = float(st["decimalPounds"]) / float(gate["decimalPounds"])
    rho1 = float(st["decimalPounds"]) / float(wages["decimalPounds"])
    pv_members = st_gate * float(pv_g["decimalPounds"])
    rho4 = pv_members / float(pv_w["decimalPounds"])
    m1, m4 = mean[top_lg], mean[bot_lg]
    srcs = sorted({st["source"], gate["source"], wages["source"], pv_w["source"]})
    for r in out:
        lg = lg_of.get(r["club"])
        f = min(1.0, max(0.0, math.log(m1 / mean[lg]) / math.log(m1 / m4)))
        rho = rho1 * (rho4 / rho1) ** f
        subs = int(round(rho * r["wageBill"] / 100.0)) * 100
        note = (f"estimate: wage bill x {rho:.3f}, the {lg} ratio between the two anchors (Everton 1964-65 season "
                f"tickets {int(st['decimalPounds']):,} / players' wages {int(wages['decimalPounds']):,} = {rho1:.3f} for "
                f"Division 1; Port Vale 1964-65 gates {int(pv_g['decimalPounds']):,} x Everton's season tickets : League "
                f"gates {st_gate:.3f} / its wages {int(pv_w['decimalPounds']):,} = {rho4:.3f} for Division 4)")
        src = {"kind": "estimate", "confidence": "placeholder", "sources": [SRC65] + srcs, "note": note + " (placeholder, D30)"}
        if r["club"] == top_club:
            subs = int(round(float(st["decimalPounds"])))
            src = {"kind": "sourced", "confidence": "unverified", "sources": [st["source"]],
                   "note": f"Everton accounts 1964-65 (Liverpool Echo 6 Jul 1965): season ticket sales {subs:,} pounds"}
        elif r["club"] == bot_club:
            subs = int(round(pv_members / 100.0)) * 100
            src = {**src, "note": (f"estimate: Port Vale 1964-65 gate receipts {int(pv_g['decimalPounds']):,} x Everton's "
                                   f"season tickets : League gates {st_gate:.3f}; its accounts print no season-ticket line "
                                   f"(placeholder, D30)")}
        if r["club"] in SUBS_ADDS:
            adds = [one(d_anchors, r["club"], fact) for fact in SUBS_ADDS[r["club"]]]
            adds = [a for a in adds if a and a.get("decimalPounds") is not None]
            extra = int(round(sum(float(a["decimalPounds"]) for a in adds)))
            subs += extra
            src = {**src, "sources": src["sources"] + sorted({a["source"] for a in adds}),
                   "note": src["note"] + "; plus " + " and ".join(f"{a['fact']} {float(a['decimalPounds']):,.0f}" for a in adds)
                   + f" (printed 1964-65, unverified) = {extra:,} pounds"}
        if r["club"] in SUBS_PRICES:
            src = {**src, "note": src["note"] + "; prices printed: " + SUBS_PRICES[r["club"]] + ", no holders' count"}
        r["subscriptions"], r["subscriptionsSource"] = subs, src


ATTENDANCE65 = REPO / "docs" / "data" / "attendance_1965-66.csv"


def _crowd65(out: list, csv_path: Path = ATTENDANCE65) -> None:
    """ENG65C-04: `leagueCrowdAverage` (+ source) on every row whose club has a sourced 1965-66 League home average in
    docs/data/attendance_1965-66.csv: the game's League crowd curve centres on it (ClubEconomy.leagueCrowd). Every other
    club keeps the curve on its members' money estimate."""
    import csv
    if not csv_path.exists():
        return
    with csv_path.open(encoding="utf-8", newline="") as f:
        avg = {r["club"]: r for r in csv.DictReader(f) if (r.get("average") or "").strip().isdigit()}
    for r in out:
        a = avg.get(r["club"])
        if a:
            r["leagueCrowdAverage"] = int(a["average"])
            r["leagueCrowdAverageSource"] = {"kind": "sourced", "confidence": "unverified", "sources": [a["source"]],
                                             "note": f"{a['notes']} (docs/data/attendance_1965-66.csv)"}


def _accounts65(prop: Path) -> dict:
    """{club: {"wages": pounds, "income": pounds, "sources": [...], "note": str}} of the clubs with a 1964-65 accounts anchor."""
    raw = _json(prop / RP31C, {})
    anchors = raw.get("anchors", []) if isinstance(raw, dict) else []
    out = {}
    for club in sorted(set(ACCOUNTS_ANCHOR.values())):
        mine = [a for a in anchors if isinstance(a, dict) and a.get("club") == club]
        wages = next((a for a in mine if str(a.get("fact", "")).startswith(ANCHOR_WAGES)), None)
        income = [a for a in mine if a.get("fact") in ANCHOR_INCOME]
        if wages is None or len(income) != len(ANCHOR_INCOME):
            continue
        srcs = sorted({a["source"] for a in [wages] + income if a.get("source")})
        total = sum(float(a["decimalPounds"]) for a in income)
        out[club] = {"wages": float(wages["decimalPounds"]), "income": total, "sources": srcs,
                     "note": (f"{club} accounts 1964-65 (Liverpool Echo 6 Jul 1965): players' wages {int(wages['decimalPounds']):,} pounds, "
                              f"income {int(total):,} pounds (League gates, cup/other, season tickets)")}
    return out


def _band65(pct: float) -> int:
    return 1 if pct >= 75.0 else 2 if pct >= 50.0 else 3 if pct >= 25.0 else 4


def default_country(core_root: Path = CORE_ROOT):
    """D80/DC-03b: the data's default market country (the `default` row of core/transfers/markets.json), None when no row says."""
    rows = _json(core_root / "core" / "transfers" / "markets.json", [])
    return next((r.get("country") for r in rows if isinstance(r, dict) and r.get("default")), None)


def _wage_band65(standing: str, core_root: Path, country=None) -> dict:
    """The wage band of `country` (the build's country, else the default market country); rows with no country match any."""
    country = country or default_country(core_root)
    rows = _json(core_root / "core" / "recruitment" / "wages.json", [])
    hit = [r for r in rows if r.get("type") == "band" and r.get("standing") == standing and r.get("country") in (None, "", country)
           and r.get("from") == "1961-01-18"]
    if not hit:
        raise SystemExit(f"no ECO-11 1961 wage band for {standing} in core recruitment/wages.json")
    return hit[0]


def build_1965(staging: Path = STAGING, core_root: Path = CORE_ROOT, write: bool = False, country=None) -> list:
    import random
    prop = staging / "proposed"
    strength = _json(prop / "club_strength_1965-66.json", {})["clubs"]
    caps = {r["club"]: r["capacity"] for r in _json(prop / "club_setup_START65-05.json", [])}
    raw = _json(prop / RP31, [])
    raw = raw.get("rows", []) if isinstance(raw, dict) else raw
    rp = {r["club"]: r for r in raw if isinstance(r, dict) and r.get("club")}
    acc = _accounts65(prop)
    out, raw_rows = [], []
    for s in strength:
        club, pct = s["club"], s["percentile_world"]
        _lo, standing, plo, phi = next(x for x in STAND65 if pct >= x[0])
        fit = LEAGUE_FIT.get(s.get("league"), {})
        wb = dict(_wage_band65(standing, core_root, country))
        for k in ("minWeeklyPence", "maxWeeklyPence"):
            wb[k] = int(round(wb[k] * fit.get("wage", 1.0)))
        t =(pct - plo) / (phi - plo)
        rng = random.Random(f"economy_build|{club}|1965")
        avg = (wb["minWeeklyPence"] + (wb["maxWeeklyPence"] - wb["minWeeklyPence"]) * (0.15 + 0.35 * t)) * rng.uniform(0.95, 1.05)
        raw_rows.append((s, club, pct, standing, wb, fit, PAID_SQUAD * avg * 52 / 240.0, rng.uniform(0.8, 1.2)))
    # ECO65-ANCHOR: the shares that bring each anchored league's anchor club to its printed accounts
    wage_k, bal_k = {}, {}
    for s, club, _pct, _st, _wb, fit, bill_raw, jitter in raw_rows:
        lg = s.get("league")
        if ACCOUNTS_ANCHOR.get(lg) == club and club in acc:
            wage_k[lg] = acc[club]["wages"] / bill_raw
            bal_raw = (0.25 * acc[club]["wages"] + SEAT_POUNDS * caps.get(club, 0)) * jitter * fit.get("balance", 1.0)
            bal_k[lg] = ANCHOR_BALANCE_SHARE * acc[club]["income"] / bal_raw
    # ECO65-ANCHOR (WS PM): Divisions 2-4 priced per squad like the anchored Division 1: one share for the three, so the Div 1 :
    # Div 2 mean bill is Chester's 1.28 (all-players earnings 2,000 / 1,560, 1964) and Div 2:3:4 keep the current fit's steps
    def _mean(lg_name, k):
        bills = [acc[c]["wages"] if ACCOUNTS_ANCHOR.get(lg_name) == c and c in acc else int(round(b * k / 100.0)) * 100
                 for s, c, _p, _st, _wb, _f, b, _j in raw_rows if s.get("league") == lg_name]
        return sum(bills) / len(bills) if bills else 0.0
    per_squad = {}
    for top, lower in PER_SQUAD65.items():
        if top in wage_k and _mean(lower[0], 1.0) > 0:
            share = _mean(top, wage_k[top]) / CHESTER_D1_D2 / _mean(lower[0], 1.0)
            for lg_name in lower:
                wage_k[lg_name] = per_squad[lg_name] = share
            bottom = BOTTOM_ANCHOR65.get(top)
            if bottom in lower and _mean(bottom, share) > 0:
                # ECO65-ANCHOR2: pin the bottom on Chester's Div 4 bill, the divisions between keep their log position
                m1, m4 = _mean(top, wage_k[top]), _mean(bottom, share)
                now = {lg_name: _mean(lg_name, share) for lg_name in lower}
                for lg_name in lower:
                    f = math.log(m1 / now[lg_name]) / math.log(m1 / m4)
                    target = m1 * (CHESTER_D4_MEAN / m1) ** f
                    wage_k[lg_name] = per_squad[lg_name] = share * target / now[lg_name]
    for s, club, pct, standing, wb, fit, bill_raw, jitter in raw_rows:
        lg = s.get("league")
        if lg in per_squad:
            wb = {**wb, "minWeeklyPence": int(round(wb["minWeeklyPence"] * per_squad[lg])),
                  "maxWeeklyPence": int(round(wb["maxWeeklyPence"] * per_squad[lg]))}
        bill = int(round(bill_raw * wage_k.get(lg, 1.0) / 100.0)) * 100
        bal = int(round((0.25 * bill + SEAT_POUNDS * caps.get(club, 0)) * jitter * fit.get("balance", 1.0)
                        * bal_k.get(lg, 1.0) / 100.0)) * 100
        gen = {"kind": "generated", "confidence": "placeholder", "sources": [SRC65]}
        bill_src, bal_src = gen, gen
        anchor = ACCOUNTS_ANCHOR.get(lg) if lg in wage_k and lg not in per_squad else None
        if lg in per_squad:
            top = next(t for t, low in PER_SQUAD65.items() if lg in low)
            a = acc[ACCOUNTS_ANCHOR[top]]
            bill_src = {**gen, "sources": [SRC65] + a["sources"] + [CHESTER_SRC],
                        "note": (f"generated between two anchors: the {top} anchor ({a['note']}) and the Chester Report's "
                                 f"{BOTTOM_ANCHOR65[top]} wage bill 1963-66 (para 164: {CHESTER_D4_TOTAL:,} / {CHESTER_D4_SEASONS} "
                                 f"seasons / {CHESTER_D4_CLUBS} clubs = {CHESTER_D4_MEAN:,.0f} a club-year, its mean); "
                                 f"Divisions 2-3 keep their log position between them from the per-squad fit (Chester "
                                 f"{CHESTER_D1_D2:g} Div 1 : Div 2 is a check, not a target); share x{per_squad[lg]:.3f} "
                                 f"(placeholder estimate, D30)")}
        if anchor:
            a = acc[anchor]
            bill_src = {**gen, "sources": [SRC65] + a["sources"],
                        "note": f"generated, scaled to the {lg} anchor: {a['note']} (placeholder estimate, D30)"}
            bal_src = bill_src
            if club == anchor:
                bill = int(round(a["wages"]))
                bill_src = {"kind": "sourced", "confidence": "unverified", "sources": list(a["sources"]),
                            "note": f"the printed players' wages line: {a['note']}"}
                bal = int(round(ANCHOR_BALANCE_SHARE * a["income"] / 100.0)) * 100
                bal_src = {"kind": "estimate", "confidence": "placeholder", "sources": [SRC65] + a["sources"],
                           "note": (f"estimate: {ANCHOR_BALANCE_SHARE:g} of the year's income, {a['note']}; the accounts "
                                    f"print no cash balance (placeholder, D30)")}
        r = rp.get(club, {})
        sourced = {"kind": "sourced", "sources": list(r.get("sources") or [])}
        out.append({"club": club, "band": _band65(pct), "percentileWorld": pct,
                    "balance": int(r["balance"]) if r.get("balance") else bal, "balanceSource": sourced if r.get("balance") else bal_src,
                    "wageBill": int(r["wageBill"]) if r.get("wageBill") else bill, "wageBillSource": sourced if r.get("wageBill") else bill_src,
                    "contractBand": {"standing": standing, "currency": "gbp", "minWeeklyPence": wb["minWeeklyPence"],
                                     "maxWeeklyPence": wb["maxWeeklyPence"], "bandId": wb["id"],
                                     "confidence": wb.get("confidence", "placeholder")}})
    _members65(out, strength, prop)  # ECO65-PH2
    _crowd65(out)  # ENG65C-04
    _friendly65(out, strength)  # ECO65-PH3
    if write:
        (prop / SETUP65_06).write_text(json.dumps(out, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")
    return out


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument("season", nargs="?")
    ap.add_argument("--all", action="store_true")
    ap.add_argument("--staging", type=Path, default=STAGING)
    ap.add_argument("--core-root", type=Path, default=CORE_ROOT)
    ap.add_argument("--write", action="store_true")
    ap.add_argument("--country", help="the country the build is for (wage bands); default: the default market country in core data")
    a = ap.parse_args(argv)
    if a.season == SEASON65:
        rows = build_1965(a.staging, a.core_root, a.write, a.country)
        kinds = {}
        for r in rows:
            for f in ("balance", "wageBill"):
                k = (f, r[f + "Source"]["kind"])
                kinds[k] = kinds.get(k, 0) + 1
        print(f"{a.season}: {len(rows)} clubs; " + ", ".join(f"{f} {k} {n}" for (f, k), n in sorted(kinds.items())))
        return 0
    if not a.all and a.season not in seasons(a.staging):
        print("give a built season (see seasons()) or --all", file=sys.stderr)
        return 2
    built = build_all(a.staging, a.core_root)
    if a.all:
        write(built, a.staging)
        (a.staging / "ECON-01_REPORT.md").write_text(report(built), encoding="utf-8")
    else:
        write(built, a.staging, [a.season])
    print(f"wrote {'all seasons' if a.all else a.season}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
