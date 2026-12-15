"""ARG67-MONEY-A (D31, D30): build the staged Argentine 1967 economy.json and contracts.json from the staged 1965 ones.

`python tools/data/economy_arg67.py [--write]`. No 1967 Argentine price, wage or dues figure is staged (RES-ARG-MONEY2 found
none), so every money field is the 1965 Argentine row held at the same m$n: engine units are pounds and BookMoney turns them
into m$n at the dated rate, so the 1965 figure is multiplied by rate(1965) / rate(1967) (fx-ars-mn rows of core/exchange_rates.json:
172 m$n per US$ on 1 Jan 1965, 350 from the 13 Mar 1967 devaluation, held; the sterling par 2.8 US$ is the same on both days
and cancels). Without it the 1967 pack inherited the 1888 English rows (4 pence). Placeholder (D30); a printed 1967 figure
replaces a row in the input. Output is deterministic, so a rebuild is byte-identical.
"""
from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
REPO = HERE.parent.parent
STAGING = REPO / "docs" / "data" / "staging" / "seasons"
FX = REPO / "futtoboru-core" / "src" / "main" / "resources" / "gamedata" / "core" / "exchange_rates.json"
FX_1965, FX_1967 = "fx-ars-mn-1965-01-01", "fx-ars-mn-1967-03-13"
ECONOMY_MONEY = ("startingBalance", "leagueAdmissionPence", "cupAdmissionPence", "friendlyAdmissionPence", "subscriptions",
                 "friendlyGuarantee")
CONTRACT_MONEY = ("seasonWageMin", "seasonWageMax", "summerWageMin", "summerWageMax", "amateurExpenses")


def ratio() -> float:
    rows = {r["id"]: r for r in json.loads(FX.read_text(encoding="utf-8"))}
    return rows[FX_1965]["perPivot"] / rows[FX_1967]["perPivot"]


def eco_head(staging: Path) -> float:
    """m$n a head of the 1965 League admission (economy_arg65's anchor, read from the staged row)."""
    import economy_arg65
    eco = json.loads((staging / "1965" / "economy.json").read_text(encoding="utf-8"))
    return next(r for r in eco if r["standing"] == "league")["leagueAdmissionPence"] * economy_arg65.mn_per_pence()


def _r(x):
    return round(x, 4) if isinstance(x, (int, float)) else x


def _note(kind: str, k: float, old: str, head: int) -> str:
    return (f"ARG67-MONEY-A (D31, D30): Argentina 1967; the {kind} of the 1965 Argentine row held at the same m$n (placeholder). Units "
            f"are the engine's pounds (BookMoney turns them into m$n at the dated rate): 1965 values x {k:.5f} = 172 / 350 m$n per "
            f"US$ (fx-ars-mn-1965-01-01, fx-ars-mn-1967-03-13: the 13 Mar 1967 devaluation, held to 1970), the sterling par being 2.8 "
            f"US$ on both days. So a 1967 League ticket reads the same m$n as the 1965 one, about {head} m$n (anchor: Estudiantes 2-2 Boca "
            f"gate, 2 May 1965, over the capacity of its 1 y 57 ground, an upper bound: ECON-ANCHOR65); until the 13 Mar 1967 devaluation the day's rate is lower and the same figure reads fewer m$n. No 1967 "
            f"Argentine price, wage or dues figure is staged (RES-ARG-MONEY2: none found), and the 1888 English rows no longer leak. "
            f"Inherited 1965 note: {old}")


def build(staging: Path = STAGING):
    k = ratio()
    head = round(eco_head(staging))
    out = {}
    eco = json.loads((staging / "1965" / "economy.json").read_text(encoding="utf-8"))
    for r in eco:
        for f in ECONOMY_MONEY:
            r[f] = _r(r[f] * k)
        r["admissionSteps"] = [_r(x * k) for x in r["admissionSteps"]]
        r["sources"] = list(r["sources"]) + ["futtoboru-core/src/main/resources/gamedata/core/exchange_rates.json: fx-ars-mn-1965-01-01, fx-ars-mn-1967-03-13"]
        r["notes"] = _note("money fields", k, r["notes"], head)
    out["economy.json"] = eco
    con = json.loads((staging / "1965" / "contracts.json").read_text(encoding="utf-8"))
    con = [r for r in con if r.get("country") != "scotland"]  # the 1965 file's Scottish band is no Argentine row
    for r in con:
        for f in CONTRACT_MONEY:
            r[f] = _r(r[f] * k)
        r["sources"] = list(r.get("sources", [])) + ["futtoboru-core/src/main/resources/gamedata/core/exchange_rates.json: fx-ars-mn-1965-01-01, fx-ars-mn-1967-03-13"]
        r["notes"] = _note("wage bands (shillings a week) and amateur expenses", k, r.get("notes", ""), head)
    out["contracts.json"] = con
    return out


def main(argv=None) -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--write", action="store_true")
    ap.add_argument("--pack", default=str(REPO / "futtoboru-core" / "src" / "main" / "resources" / "gamedata" / "season-1967" / "seasons" / "1967"))
    a = ap.parse_args(argv)
    for name, rows in build().items():
        text = json.dumps(rows, indent=2, ensure_ascii=True) + "\n"
        for d in (STAGING / "1967", Path(a.pack)):
            p = d / name
            if a.write:
                p.write_text(text, encoding="utf-8", newline="\n")
            elif not p.exists() or p.read_text(encoding="utf-8") != text:
                print(f"differs: {p}")
                return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
