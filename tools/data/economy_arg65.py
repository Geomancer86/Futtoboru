"""ECON-ANCHOR65 (D31, D85): the Argentine 1965 economy rows scaled to the one sourced gate, on the venue's own capacity.

`python tools/data/economy_arg65.py [--write]`. The anchor is the gate receipts of Estudiantes 2-2 Boca, 2 May 1965 (fecha 4),
$ 2,779,660 (Perfil), played at Estudiantes' own 1 y 57 ground (El Grafico: "no cabia ni un alfiler"), NOT at Boca's Bombonera.
The head price is the gate over THAT ground's capacity, read from the ground record staging holds (never a constant here):
28,000 (low, RB3-CAP65) gives about 99 m$n. The gate also holds the socios' and visitors' shares, so the figure is an upper bound
on a mean admission, not a printed price: it stays `placeholder` (D30). The League admission becomes that figure in the engine's
pence (m$n per pence = fx-ars-mn-1965-01-01 x the 2.8 US$ sterling par / 240) and every other money field of the three rows
(startingBalance, the three admissions, admissionSteps, subscriptions, friendlyGuarantee) keeps its ratio to it. Idempotent: the
scale is the target over the row's current League admission, so a second run changes nothing.
"""
from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
REPO = HERE.parent.parent
STAGING = REPO / "docs" / "data" / "staging"
FX = REPO / "futtoboru-core" / "src" / "main" / "resources" / "gamedata" / "core" / "exchange_rates.json"
GATE = 2_779_660  # Perfil, 2 May 1965: Estudiantes de La Plata 2-2 Boca Juniors, played at 1 y 57
ANCHOR_GROUND = "estudiantes-la-plata-ground"
ANCHOR_YEAR = 1965
FX_1965 = "fx-ars-mn-1965-01-01"
POUND_US_DOLLARS, PENCE_A_POUND = 2.8, 240
MONEY = ("startingBalance", "leagueAdmissionPence", "cupAdmissionPence", "friendlyAdmissionPence", "subscriptions", "friendlyGuarantee")
SCALE_SENTENCE = re.compile(r"Scale: League admission .*?(?:the price if the ground were full|an UPPER BOUND, never a printed price)\.")
RATIO_SENTENCE = re.compile(r"is the 1888-89 record x [\d.]+ \(= [\d.]+ / 4, the League admission's ratio\)")


def ground_capacity(staging: Path = STAGING, ground: str = ANCHOR_GROUND, year: int = ANCHOR_YEAR) -> int:
    """The venue's capacity in force at `year`: its last capacityHistory step up to then, else its plain capacity."""
    g = next(r for r in json.loads((staging / "grounds.json").read_text(encoding="utf-8")) if r["id"] == ground)
    steps = [s for s in g.get("capacityHistory") or [] if s["from"] <= year]
    return int((steps[-1] if steps else g)["capacity"])


def mn_per_pence() -> float:
    rows = {r["id"]: r for r in json.loads(FX.read_text(encoding="utf-8"))}
    return rows[FX_1965]["perPivot"] * POUND_US_DOLLARS / PENCE_A_POUND


def anchor(staging: Path = STAGING) -> dict:
    cap = ground_capacity(staging)
    mn = GATE / cap
    return {"capacity": cap, "mn_a_head": mn, "pence": round(mn / mn_per_pence(), 3)}


def _r(x):
    return round(x, 4) if isinstance(x, (int, float)) else x


def build(staging: Path = STAGING) -> list:
    a = anchor(staging)
    rows = json.loads((staging / "seasons" / "1965" / "economy.json").read_text(encoding="utf-8"))
    league = next(r for r in rows if r["standing"] == "league")
    k = a["pence"] / league["leagueAdmissionPence"]
    scale = (f"Scale: League admission {a['pence']:g} pence = about {a['mn_a_head']:,.0f} m$n a head = 2,779,660 / {a['capacity']:,} "
             f"(the capacity of Estudiantes' 1 y 57, where the match was played, not Boca's Bombonera; {a['capacity']:,} is low, RB3-CAP65: "
             f"two undated reads): a PLACEHOLDER and an UPPER BOUND, never a printed price, because the gate also holds the socios' and "
             f"visitors' shares and attendance is not printed.")
    for r in rows:
        for f in MONEY:
            r[f] = _r(r[f] * k)
        r["admissionSteps"] = [_r(x * k) for x in r["admissionSteps"]]
        n = SCALE_SENTENCE.sub(lambda _m: scale, r["notes"])
        r["notes"] = RATIO_SENTENCE.sub(f"is the 1888-89 record x {a['pence'] / 4:g} (= {a['pence']:g} / 4, the League admission's ratio)", n)
    return rows


def main(argv=None) -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--write", action="store_true")
    a = ap.parse_args(argv)
    p = STAGING / "seasons" / "1965" / "economy.json"
    text = json.dumps(build(), indent=2, ensure_ascii=True) + "\n"
    if a.write:
        p.write_text(text, encoding="utf-8", newline="\n")
    elif p.read_text(encoding="utf-8") != text:
        print(f"differs: {p}")
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
