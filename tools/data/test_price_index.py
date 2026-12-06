"""ECO-07 (D73, ECONOMY_1965 §4.3): price_index.json, each country's price level in the money of the day.
Run: python -m pytest tools/data/test_price_index.py"""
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


def test_shipped_file_is_listed_and_covers_uk_and_argentina():
    assert "price_index.json" in load(ROOT, "pack.json")["files"]
    rows = load(ROOT, "price_index.json")
    uk = {r["date"][:4]: r["index"] for r in rows if r["country"] == "england"}
    assert uk["1888"] == 100 and uk["1970"] == 740 and uk["2025"] == 15000  # the old TodayValue anchors
    arg = sorted(int(r["date"][:4]) for r in rows if r["country"] == "argentina")
    assert arg == list(range(1888, 1971)), "Argentina is yearly 1888-1970"


def test_each_record_is_in_its_countrys_money_of_that_day():
    countries = {c["id"]: c for c in load(ROOT, "countries.json")}
    for r in load(ROOT, "price_index.json"):
        periods = countries[r["country"]].get("currencies") or []
        day = r["date"]
        held = [p["currency"] for p in periods
                if (p.get("from") is None or p["from"] <= day) and (p.get("until") is None or day <= p["until"])]
        assert held == [r["currency"]], f"{r['id']}: {r['currency']} is not the money of {r['country']} on {day}"


def test_the_copy_validates(pack):
    assert errors(pack) == ""


def test_malformed_records_are_rejected(pack):
    rows = load(pack, "price_index.json")
    r = by_id(rows)
    r["pi-argentina-1950"]["index"] = -1
    r["pi-england-1970"]["date"] = "1890-01-01"              # out of order
    r["pi-france-1914"]["currency"] = "belga"                # no such money
    r["pi-france-1920"]["country"] = "gondwana"              # no such country
    r["pi-england-1888"]["confidence"] = "high"
    r["pi-england-1888"]["sources"] = []                     # high with no source
    rows.append(dict(r["pi-argentina-1900"]))                # listed twice
    save(pack, "price_index.json", rows)
    out = errors(pack)
    assert "must be above 0" in out
    assert "is not after the day before it" in out
    assert "belga" in out
    assert "gondwana" in out
    assert "no source" in out
    assert "listed twice" in out
