"""ECON-ANCHOR65 (D31): the Argentine 1965 head price is the Estudiantes-Boca gate over the venue's own capacity."""
import json

import economy_arg65 as ea
import validate

GAME = validate.DEFAULT_ROOT


def _grounds(pack):
    return {g["id"]: g for g in json.loads((GAME / pack / "grounds.json").read_text(encoding="utf-8"))}


def _cap65(g):
    steps = [s for s in g.get("capacityHistory") or [] if s["from"] <= 1965]
    return (steps[-1] if steps else g)["capacity"]


def test_anchor_divides_by_the_venues_capacity_not_a_constant(tmp_path):
    (tmp_path / "grounds.json").write_text(json.dumps([{"id": ea.ANCHOR_GROUND, "capacity": 40000}]), encoding="utf-8")
    assert ea.anchor(tmp_path)["capacity"] == 40000
    assert round(ea.anchor(tmp_path)["mn_a_head"], 2) == round(2779660 / 40000, 2)
    (tmp_path / "grounds.json").write_text(json.dumps(
        [{"id": ea.ANCHOR_GROUND, "capacity": 61500, "capacityHistory": [{"from": 1965, "capacity": 28000}]}]), encoding="utf-8")
    assert ea.anchor(tmp_path)["capacity"] == 28000


def test_staged_rows_carry_the_new_anchor_and_stay_placeholder():
    a = ea.anchor()
    assert a["capacity"] == 28000 and 99 <= a["mn_a_head"] <= 99.5
    rows = json.loads((ea.STAGING / "seasons" / "1965" / "economy.json").read_text(encoding="utf-8"))
    league = next(r for r in rows if r["standing"] == "league")
    assert league["leagueAdmissionPence"] == a["pence"]
    assert all(r["confidence"] == "placeholder" and "UPPER BOUND" in r["notes"] and "61,500" not in r["notes"].split("Every money")[0]
               for r in rows)
    assert ea.main([]) == 0  # the staged file is what the script builds (idempotent)


def test_grounds_have_the_sourced_capacities():
    g65 = _grounds("season-1965")
    assert g65["estudiantes-la-plata-ground"]["capacity"] == 28000
    assert g65["boca-juniors-ground"]["capacity"] == 60000
    anfield = [s for s in _grounds("core")["anfield"]["capacityHistory"] if s["from"] == 1965][0]
    assert anfield["capacity"] == 54082 and anfield["confidence"] == "low"
    assert _cap65(_grounds("core")["anfield"]) >= 54082


def test_only_ticket_prices_follow_the_anchor():
    import subprocess
    dev = json.loads(subprocess.check_output(['git', 'show', 'origin/develop:docs/data/staging/seasons/1965/economy.json'], cwd=ea.REPO))
    now = json.loads((ea.STAGING / 'seasons' / '1965' / 'economy.json').read_text(encoding='utf-8'))
    for d, n in zip(dev, now):
        assert all(d[f] == n[f] for f in ('startingBalance', 'subscriptions', 'friendlyGuarantee'))
        assert n['leagueAdmissionPence'] < ea.anchor()['upper_pence']
    assert ea.PAYING_SHARE == 0.59
