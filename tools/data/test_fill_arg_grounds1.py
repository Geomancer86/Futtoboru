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


def test_floor_is_the_staged_match_attendance_only():
    g = _grounds()
    assert g["racing-club-avellaneda-ground"]["capacity"] >= 99148
    assert "D67 floor" not in g["estudiantes-la-plata-ground"]["notes"]
    assert "D67 floor" not in g["club-atletico-huracan-ground"]["notes"]


def test_unsourced_stays_generated_and_second_run_changes_nothing(tmp_path):
    g = _grounds()
    assert g["newells-old-boys-ground"]["floodlights"]["confidence"] == "placeholder"  # no lights date printed
    assert g["juventud-antoniana-salta-ground"]["name"] == "Juventud Antoniana ground"  # Basílica Mayor undated for 1965-72
    before = (fap.STAGING / "grounds.json").read_bytes()
    r = fg.apply(write=False)
    assert r["done"] == [] and r["floors"] == []
    assert (fap.STAGING / "grounds.json").read_bytes() == before
