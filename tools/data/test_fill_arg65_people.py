"""ARG65-03: every 1965 Argentine club has a DT, a president, a ground with capacity and m$n money; sourced DTs kept."""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import fill_arg65  # noqa: E402
import fill_arg65_people as fp  # noqa: E402
import fill_squad  # noqa: E402

STG = fill_squad.STAGING


def _read(p):
    return json.loads(Path(p).read_text(encoding="utf-8"))


def _state():
    sdoc = _read(STG / "seasons" / "1965" / "season.json")
    clubs = fill_arg65.argentine_clubs(sdoc) + fill_arg65.entrants(STG, sdoc)  # ARG65-07b: + the 2 Primera D 1966 entrants
    setup = {r["club"]: r for r in _read(STG / "proposed" / fp.SETUP)}
    people = {p["id"]: p for p in _read(STG / "people.json")}
    grounds = {g["id"]: g for g in _read(STG / "grounds.json")}
    return clubs, setup, people, grounds


def test_all_82_clubs_covered():
    clubs, setup, people, grounds = _state()
    assert len(clubs) == 82 and set(setup) == set(clubs)
    for c in clubs:
        r = setup[c]
        assert r["manager"] in people and r["president"] in people
        assert r["ground"] in grounds and grounds[r["ground"]]["capacity"] > 0
        assert isinstance(r["floodlights"], bool)
        assert r["currency"] == "ars-mn" and r["balance"] > 0 and r["wageBill"] > 0 and r["socios"] > 0


def test_placeholder_markers():
    clubs, setup, people, grounds = _state()
    for c in clubs:
        r = setup[c]
        assert r["confidence"] == "placeholder" and r["generated"] is True and r["sources"] and "ARG65-03" in r["notes"]
        assert people[r["president"]]["generated"] is True and people[r["president"]]["confidence"] == "placeholder"
        assert "ARG65-03" in grounds[r["ground"]]["notes"]
        assert people[r["manager"]]["confidence"] == "placeholder"


def test_sourced_dts_kept_and_1966_only_men_not_used():
    clubs, setup, people, _g = _state()
    src = fp.sourced_managers(fp.PROPOSED, set(clubs))
    assert len(src) == 7
    for c, row in src.items():
        m = people[setup[c]["manager"]]
        assert setup[c]["managerSource"]["kind"] == "sourced"
        assert f"{m['firstName']} {m['lastName']}" == row["nameAsPrinted"]
        assert "generated" not in m
    for c in ("san-lorenzo-de-almagro", "rosario-central", "newells-old-boys"):  # rows start in 1966
        assert setup[c]["managerSource"]["kind"] == "generated"
    assert sum(1 for r in setup.values() if r["managerSource"]["kind"] == "generated") == 75


def test_covers_1965():
    assert fp.covers_1965({"from": "1965", "to": "1966"}) and fp.covers_1965({"from": "18 de abril de 1965", "to": None})
    assert fp.covers_1965({"from": "1963", "to": "1966"})
    assert not fp.covers_1965({"from": "1966", "to": "1967"}) and not fp.covers_1965({"from": "1960", "to": "1964"})


def test_bands_order_money_and_idempotent():
    _c, setup, _p, _g = _state()
    mean = {b: [r["balance"] for r in setup.values() if r["band"] == b] for b in (1, 2, 3, 4)}
    avg = {b: sum(v) / len(v) for b, v in mean.items()}
    assert avg[1] > avg[2] > avg[3] > avg[4]
    before = _read(STG / "proposed" / fp.SETUP)
    fp.build(write=False)
    assert _read(STG / "proposed" / fp.SETUP) == before
