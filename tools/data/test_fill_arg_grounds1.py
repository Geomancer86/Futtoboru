"""GROUNDS-ARG-DATA1: the RES-ARG-GROUNDS facts on the staged and built 1965 Argentine grounds."""
import json
from pathlib import Path

import pytest

import fill_arg_grounds1 as fg
import fill_arg65_people as fap

PACK = fap.GAME_DATA / "season-1965" / "grounds.json"


def _grounds():
    return {g["id"]: g for g in json.loads(PACK.read_text(encoding="utf-8"))}


def test_every_spec_has_a_research_row_and_a_pack_club():
    rows_a = {r["ground"]: r for r in fap._read(fap.PROPOSED / fg.GROUNDS_A)["rows"]}
    rows_b = fap._read(fap.PROPOSED / fg.GROUNDS_B)["rows"]
    pack = _grounds()
    for gid, spec in fg.SPECS.items():
        assert fg._row(spec, rows_a, rows_b), gid
        assert gid in pack, f"{gid}: a ground of a club the pack does not hold"


def test_built_pack_carries_the_facts():
    g = _grounds()
    assert g["club-atletico-san-martin-tucuman-ground"]["capacity"] == 12000
    hist = g["club-atletico-san-martin-tucuman-ground"]["capacityHistory"]
    assert [(h["from"], h["capacity"]) for h in hist] == [(1956, 12000), (1969, 20000)]
    assert hist[1]["confidence"] == "low"  # 20,000 against 22,000: the lower figure, conflict kept
    assert g["colon-santa-fe-ground"]["floodlights"]["date"] == "1949-04-02"
    assert g["club-atletico-huracan-ground"]["works"][-1]["date"] == "1967-09-23"
    assert g["velez-sarsfield-ground"]["floodlights"]["date"] == "1969"
    assert g["club-atletico-atlanta-ground"]["floodlights"]["date"] == "1963-01"  # H03ARG's date is kept


def test_interior_grounds_with_a_printed_figure_do_not_play_at_the_generated_3000():
    """NAC67-34: the last printed figure before 1965 (the lower one where two differ) beats the generated placeholder."""
    g = _grounds()
    for gid, cap in (("club-atletico-belgrano-ground", 10000), ("talleres-cordoba-ground", 13000),
                     ("club-atletico-tucuman-ground", 5000), ("gimnasia-y-esgrima-de-mendoza-ground", 11000),
                     ("kimberley-mar-del-plata-ground", 22000), ("san-lorenzo-mar-del-plata-1965-ground", 22000),
                     ("altos-hornos-zapla-ground", 1700)):
        assert g[gid]["capacity"] == cap, gid
        assert g[gid]["capacityHistory"][0]["confidence"] == "low", gid


def test_floor_is_the_staged_match_attendance_only():
    g = _grounds()
    assert g["racing-club-avellaneda-ground"]["capacity"] >= 99148
    assert "D67 floor" not in g["estudiantes-la-plata-ground"]["notes"]
    assert "D67 floor" not in g["club-atletico-huracan-ground"]["notes"]


def test_unsourced_stays_generated_and_second_run_changes_nothing(tmp_path):
    g = _grounds()
    assert g["newells-old-boys-ground"]["floodlights"]["confidence"] == "placeholder"  # no lights date printed
    assert g["juventud-antoniana-salta-ground"]["name"] == "Basílica Mayor"  # 24 May 1931 to Nov 1987 (two reads)
    before = (fap.STAGING / "grounds.json").read_bytes()
    fg.apply(write=False)
    assert (fap.STAGING / "grounds.json").read_bytes() == before


def _stage(tmp_path):
    import shutil
    shutil.copytree(fap.STAGING / "proposed", tmp_path / "proposed")
    shutil.copy(fap.STAGING / "grounds.json", tmp_path / "grounds.json")
    return tmp_path


def _bytes(tmp):
    return [(tmp / n).read_bytes() for n in ("grounds.json", "proposed/" + fap.SETUP, "proposed/" + fg.ORIGINALS)]


def test_spec_change_propagates_revert_restores_second_run_is_a_noop(tmp_path, monkeypatch):
    import copy
    tmp = _stage(tmp_path)
    gid = "boca-juniors-ground"
    base = {g["id"]: g for g in json.loads((tmp / "grounds.json").read_text(encoding="utf-8"))}[gid]
    fg.apply(tmp)
    fixed = _bytes(tmp)
    fg.apply(tmp)
    assert _bytes(tmp) == fixed  # a second run changes nothing

    specs = copy.deepcopy(fg.SPECS)
    specs[gid]["name"] = "Estadio Test Name"
    specs[gid]["lights"] = ("1971-05-05", "medium", "test")
    monkeypatch.setattr(fg, "SPECS", specs)
    fg.apply(tmp)
    g = {g["id"]: g for g in json.loads((tmp / "grounds.json").read_text(encoding="utf-8"))}[gid]
    assert g["name"] == "Estadio Test Name" and g["floodlights"]["date"] == "1971-05-05"
    assert g["notes"].count(fg.TAG) == 1

    monkeypatch.setattr(fg, "SPECS", copy.deepcopy(fg.SPECS) | {gid: copy.deepcopy(fg.SPECS[gid])})
    del fg.SPECS[gid]["name"]
    fg.SPECS[gid]["lights"] = ("1969", "medium", fg.SPECS[gid]["lights"][2])
    fg.apply(tmp)
    g = {g["id"]: g for g in json.loads((tmp / "grounds.json").read_text(encoding="utf-8"))}[gid]
    assert g["name"] == base["name"]  # the dropped name returns to the generated one
    monkeypatch.undo()
    fg.apply(tmp)
    assert _bytes(tmp) == fixed  # the real spec again: exactly the committed result


def test_intgrounds2_names_lights_and_partial_names():
    g = _grounds()
    assert "until the renaming" in g["juventud-antoniana-salta-ground"]["notes"]
    assert "Legrotaglie in 1975" in g["gimnasia-y-esgrima-de-mendoza-ground"]["notes"]
    assert "Legrotaglie" not in g["gimnasia-y-esgrima-de-mendoza-ground"]["name"]
    cc = g["club-atletico-central-cordoba-santiago-del-estero-ground"]
    assert cc["floodlights"]["date"] == "1967-12" and "5 Dec 1967" in cc["floodlights"]["notes"]
    for gid, nm in (("club-atletico-san-martin-san-juan-ground", "Hilario"), ("guarani-antonio-franco-posadas-ground", "Oliveira")):
        assert nm not in g[gid]["name"] and "no dated span printed" in g[gid]["notes"]
