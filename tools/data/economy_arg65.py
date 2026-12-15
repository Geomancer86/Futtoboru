"""ECON-ANCHOR65 (D31, D85): the Argentine 1965 economy rows scaled to the one sourced gate, on the venue's own capacity.

`python tools/data/economy_arg65.py [--write]`. The anchor is the gate receipts of Estudiantes 2-2 Boca, 2 May 1965 (fecha 4),
$ 2,779,660 (Perfil), played at Estudiantes' own 1 y 57 ground (El Grafico: "no cabia ni un alfiler"), NOT at Boca's Bombonera.
The head price is the gate over THAT ground's capacity, read from the ground record staging holds (never a constant here):
28,000 (low, RB3-CAP65) gives about 99 m$n. The gate also holds the socios' and visitors' shares, so the figure is an upper bound
on a mean admission, not a printed price: it stays `placeholder` (D30). The League admission the game charges is PAYING_SHARE of
that upper bound, in the engine's pence (m$n per pence = fx-ars-mn-1965-01-01 x the 2.8 US$ sterling par / 240), calibrated so
the engine's own attendance gives the sourced mean gate; the cup and friendly admissions and admissionSteps keep their ratio to
it. startingBalance, subscriptions and friendlyGuarantee are not ticket prices and are not touched. Idempotent: the scale is
the target over the row's current League admission, so a second run changes nothing.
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
# only ticket prices follow the anchor: startingBalance, subscriptions and friendlyGuarantee are not ticket prices and keep their values
MONEY = ("leagueAdmissionPence", "cupAdmissionPence", "friendlyAdmissionPence")
# The share of the upper bound the game charges. 0.59 makes the engine's own attendance (ARGD-08, Argentina1965GateScaleTest) give
# the sourced mean gate per Primera A match (394,784,822 m$n / 306 = 1,290,146, RES-ARG-GATE65). Calibrated, placeholder (D30);
# a printed price list or crowd replaces it.
PAYING_SHARE = 0.59
SCALE_SENTENCE = re.compile(r"Scale: (?:League admission|UPPER BOUND).*?(?:the price if the ground were full\.|attendance is not printed\.|a PLACEHOLDER\.)")
RATIO_SENTENCE = re.compile(r"(?:Every money field \(.*?\) is|The three admissions and admissionSteps are) the 1888-89 record x [\d.]+ "
                            r"\(= [\d.]+ / 4, the League admission's ratio\)(?:; startingBalance, .*?record scale)?")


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
    upper = round(mn / mn_per_pence(), 3)
    return {"capacity": cap, "mn_a_head": mn, "upper_pence": upper, "pence": round(upper * PAYING_SHARE, 3)}


def _r(x):
    return round(x, 4) if isinstance(x, (int, float)) else x


def build(staging: Path = STAGING) -> list:
    a = anchor(staging)
    rows = json.loads((staging / "seasons" / "1965" / "economy.json").read_text(encoding="utf-8"))
    league = next(r for r in rows if r["standing"] == "league")
    k = a["pence"] / league["leagueAdmissionPence"]
    scale = (f"Scale: UPPER BOUND of a head = about {a['mn_a_head']:,.1f} m$n ({a['upper_pence']:g} pence) = 2,779,660 / {a['capacity']:,} "
             f"(the capacity of Estudiantes' 1 y 57, where the match was played, not Boca's Bombonera; {a['capacity']:,} is low, RB3-CAP65: "
             f"two undated reads); never a printed price, because the gate also holds the socios' and visitors' shares and no crowd is "
             f"printed. League admission {a['pence']:g} pence = {PAYING_SHARE:g} of it, the paying share, calibrated so the engine's own "
             f"attendance gives the sourced mean gate of 1,290,146 m$n a Primera A match (RES-ARG-GATE65): a PLACEHOLDER.")
    for r in rows:
        for f in MONEY:
            r[f] = _r(r[f] * k)
        r["admissionSteps"] = [_r(x * k) for x in r["admissionSteps"]]
        n = SCALE_SENTENCE.sub(lambda _m: scale, r["notes"])
        r["notes"] = RATIO_SENTENCE.sub(
            f"The three admissions and admissionSteps are the 1888-89 record x {a['pence'] / 4:g} (= {a['pence']:g} / 4, the League "
            f"admission's ratio); startingBalance, subscriptions and friendlyGuarantee are not ticket prices and keep the earlier "
            f"x 5.625 record scale", n)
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
