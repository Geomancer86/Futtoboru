"""ECO-01 (D73, ECONOMY_1965 §2.2): currencies.json and a country's dated `currencies`.
Run: python -m pytest tools/data/test_currencies.py"""
import copy
import json
import shutil
import sys
from pathlib import Path

import pytest

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import packcopy  # noqa: E402
import validate  # noqa: E402

ROOT = validate.DEFAULT_ROOT


@pytest.fixture
def pack(tmp_path):
    dst = tmp_path / "gamedata"
    packcopy.copy_core(ROOT, dst)
    shutil.copytree(ROOT.parent / "mods" / "language", tmp_path / "mods" / "language")
    return dst


def load(root: Path, name: str):
    return json.loads((root / "core" / name).read_text(encoding="utf-8"))


def save(root: Path, name: str, data):
    (root / "core" / name).write_text(json.dumps(data, ensure_ascii=False), encoding="utf-8")


def errors(root):
    return "\n".join(validate.validate(root).errors)


def by_id(rows):
    return {r["id"]: r for r in rows}


def test_shipped_file_is_listed_and_every_country_money_exists():
    files = load(ROOT, "pack.json")["files"]
    assert "currencies.json" in files
    ids = set(by_id(load(ROOT, "currencies.json")))
    assert {"gbp", "usd", "ars-mn", "ars-ley", "frf", "itl", "esp", "dem", "nlg", "pte", "bef"} <= ids
    for c in load(ROOT, "countries.json"):
        for p in c.get("currencies") or []:
            assert p["currency"] in ids, c["id"]
    argentina = by_id(load(ROOT, "countries.json"))["argentina"]
    assert argentina["currencyPerPound"] == 11.45  # the old read stays for old data


def test_the_copy_validates(pack):
    assert errors(pack) == ""


def test_malformed_currencies_are_rejected(pack):
    cur = load(pack, "currencies.json")
    m = by_id(cur)
    m["gbp"]["redenominations"][0]["ratio"] = 2                 # a display switch converts nothing
    m["frf-old"]["redenominations"][0]["ratio"] = 0
    m["frf-old"]["redenominations"][0]["date"] = "1960-02-01"  # not the day the new franc starts
    m["itl"]["minorUnits"] = 0
    m["esp"]["display"] = "roman"
    m["dem"]["sources"] = []                                   # high with no source
    m["nlg"]["shortName"] = "fl"
    save(pack, "currencies.json", cur)
    out = errors(pack)
    assert "a display switch: ratio 1" in out
    assert "must be above 0" in out
    assert "is not the day `frf` starts" in out
    assert "must be at least 1" in out
    assert "roman" in out
    assert "no source" in out
    assert "unknown field `shortName`" in out


def test_country_periods_must_be_in_order_and_known(pack):
    rows = load(pack, "countries.json")
    c = by_id(rows)
    c["argentina"]["currencies"][1]["from"] = "1969-06-01"      # overlaps the m$n
    c["france"]["currencies"][0].pop("until")                  # an open period before another
    c["italy"]["currencies"] = [{"currency": "lira"}]          # no such money
    save(pack, "countries.json", rows)
    out = errors(pack)
    assert "overlaps the currency before it" in out
    assert "only the last currency of a country may have no `until`" in out
    assert "lira" in out


def test_a_redenomination_loop_is_rejected(pack):
    cur = load(pack, "currencies.json")
    m = by_id(cur)
    m["frf"]["redenominations"] = [{"date": "1970-01-01", "to": "frf-old", "ratio": 0.01}]
    m["frf-old"].pop("until")
    save(pack, "currencies.json", cur)
    assert "redenominations come back to" in errors(pack)
