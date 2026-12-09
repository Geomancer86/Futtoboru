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
    assert g["capacity"] == 61500 and "D67 floor" not in g["notes"] and "conflict" in g["notes"]
    entries = _hist()["boca-juniors-ground"]["recordGate"]
    assert {e["date"] for e in entries if e.get("conflict")} == {"1968-09-25", "1970-08-25"}
    assert fg2.floor_candidate(entries) == (45000, "1969-10-22")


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


def _stage(tmp_path):
    import shutil
    shutil.copytree(fap.STAGING / "proposed", tmp_path / "proposed")
    shutil.copy(fap.STAGING / "grounds.json", tmp_path / "grounds.json")
    return tmp_path


def _bytes(tmp):
    return [(tmp / n).read_bytes() for n in ("grounds.json", "proposed/" + fap.SETUP, "proposed/" + fg2.ORIGINALS)]


def _ground(tmp, gid):
    return {g["id"]: g for g in json.loads((tmp / "grounds.json").read_text(encoding="utf-8"))}[gid]


def test_real_staging_is_a_fixed_point(tmp_path):
    tmp = _stage(tmp_path)
    before = _bytes(tmp)
    fg2.apply(tmp)
    assert _bytes(tmp) == before


def test_spec_change_propagates_revert_restores_second_run_is_a_noop(tmp_path, monkeypatch):
    import copy
    tmp = _stage(tmp_path)
    gid = "club-deportivo-moron-ground"
    fixed = _bytes(tmp)
    specs = copy.deepcopy(fg2.SPECS)
    specs[gid]["name"] = "Estadio Test Name"
    specs[gid]["lights"] = ("1971-05-05", "medium", "test")
    specs[gid]["caps"] = [(1961, 12345, "medium", "test anchor")]
    monkeypatch.setattr(fg2, "SPECS", specs)
    fg2.apply(tmp)
    g = _ground(tmp, gid)
    assert g["name"] == "Estadio Test Name" and g["floodlights"]["date"] == "1971-05-05" and g["capacity"] == 12345
    assert g["notes"].count(fg2.TAG) == 1
    once = _bytes(tmp)
    fg2.apply(tmp)
    assert _bytes(tmp) == once
    monkeypatch.undo()
    fg2.apply(tmp)
    assert _bytes(tmp) == fixed  # back to the generated values, then the real spec

    # a name the spec no longer sets returns to the generated one
    specs = copy.deepcopy(fg2.SPECS)
    del specs[gid]["name"]
    monkeypatch.setattr(fg2, "SPECS", specs)
    fg2.apply(tmp)
    assert _ground(tmp, gid)["name"] == "Moron ground" or "ground" in _ground(tmp, gid)["name"]
    assert _ground(tmp, gid)["name"] != "Estadio Francisco Urbano"
