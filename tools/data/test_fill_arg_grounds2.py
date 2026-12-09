"""GROUNDS-ARG-DATA2: the RES-ARG-GROUNDS-A2 facts on the staged and built 1965 Argentine grounds."""
import json

import fill_arg65_people as fap
import fill_arg_grounds2 as fg2

PACK = fap.GAME_DATA / "season-1965" / "grounds.json"


def _grounds():
    return {g["id"]: g for g in json.loads(PACK.read_text(encoding="utf-8"))}


def _hist():
    return {r["ground"]: r for r in fap._read(fap.PROPOSED / fg2.HISTORY)["rows"]}


def test_boca_floored_at_the_dated_crowd_not_the_undated_record():
    g = _grounds()["boca-juniors-ground"]
    assert g["capacity"] >= 65134 and "D67 floor" in g["notes"] and "57,395" in g["notes"]


def test_river_floored_and_racing_estimate_is_not_a_floor():
    g = _grounds()
    assert g["river-plate-buenos-aires-ground"]["capacity"] >= 99739
    rows = _hist()
    racing = rows["racing-club-avellaneda-ground"]["recordGate"]
    est = [e for e in racing if e["crowd"] == 120000][0]
    assert est["estimate"] and fg2.floor_candidate(racing) != (120000, "1967-11-01")
    assert g["racing-club-avellaneda-ground"]["capacity"] < 120000


def test_estudiantes_conflict_floors_nothing():
    rows = _hist()
    assert rows["estudiantes-la-plata-ground"]["conflict"]
    assert fg2.floor_candidate(rows["estudiantes-la-plata-ground"]["recordGate"]) is None
    assert "D67 floor" not in _grounds()["estudiantes-la-plata-ground"]["notes"].split("GROUNDS-ARG-DATA2:")[-1]


def test_moron_capacity_is_the_1961_anchor_and_history_is_dated():
    m = _grounds()["club-deportivo-moron-ground"]
    assert m["capacity"] == 10000
    assert [(h["from"], h["capacity"]) for h in m["capacityHistory"]] == [(1956, 1500), (1958, 5000), (1961, 10000)]
    assert m["floodlights"]["date"] == "1968-12-30" and m["opened"] == 1956


def test_every_spec_names_a_pack_ground_and_a_research_row():
    rows = {r["ground"] for r in fap._read(fap.PROPOSED / fg2.RESEARCH)["rows"]}
    pack = _grounds()
    for gid, spec in fg2.SPECS.items():
        assert spec["key"] in rows and gid in pack, gid
