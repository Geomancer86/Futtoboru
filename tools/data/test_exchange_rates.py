"""ECO-02 (D73, ECONOMY_1965 §2.3): exchange_rates.json, dated rates against a pivot.
Run: python -m pytest tools/data/test_exchange_rates.py"""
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


def test_shipped_file_is_listed_and_covers_the_bretton_woods_moneys():
    assert "exchange_rates.json" in load(ROOT, "pack.json")["files"]
    rows = load(ROOT, "exchange_rates.json")
    moneys = {r["currency"] for r in rows}
    assert {"gbp", "frf-old", "frf", "itl", "esp", "dem", "nlg", "pte", "bef", "brl-cruzeiro", "ars-mn"} <= moneys
    gbp = {r["date"]: r for r in rows if r["currency"] == "gbp"}
    assert gbp["1949-09-18"]["inPivot"] == 2.80 and gbp["1967-11-18"]["inPivot"] == 2.40
    known = {r["id"] for r in load(ROOT, "currencies.json")}
    assert moneys <= known


def test_the_copy_validates(pack):
    assert errors(pack) == ""


def test_malformed_rates_are_rejected(pack):
    rows = load(pack, "exchange_rates.json")
    r = by_id(rows)
    r["fx-gbp-1949-09-18"]["perPivot"] = 0.357               # both perPivot and inPivot
    r["fx-itl-1949-09-21"]["perPivot"] = -625
    r["fx-dem-1961-03-06"]["date"] = "1949-01-01"            # out of order
    r["fx-esp-1959-07-17"]["pivot"] = "esp"                  # not a pivot
    r["fx-nlg-1961-03-07"]["regime"] = "barter"
    r["fx-bef-1949-09-21"]["currency"] = "belga"             # no such money
    r["fx-pte-1949-09-21"]["confidence"] = "high"            # high with no source
    rows.append(dict(r["fx-itl-1946-01-01"]))                # listed twice
    save(pack, "exchange_rates.json", rows)
    out = errors(pack)
    assert "exactly one of `perPivot` / `inPivot`" in out
    assert "must be above 0" in out
    assert "is not after the day before it" in out
    assert "esp" in out
    assert "barter" in out
    assert "belga" in out
    assert "no source" in out
    assert "listed twice" in out


def test_gold_premium_moved_in_from_the_retired_file():
    """ECO-03: the D71 gold premium lives here (market gold-premium, pivot gold-coin); its old file is gone."""
    rows = [r for r in load(ROOT, "exchange_rates.json") if r.get("market") == "gold-premium"]
    assert [(r["date"], r["perPivot"]) for r in rows][:3] == [("1885-01-01", 1.37), ("1886-01-01", 1.39), ("1887-01-01", 1.35)]
    assert len(rows) == 18 and all(r["pivot"] == "gold-coin" and r["currency"] == "ars-mn" for r in rows)
    assert "finances/gold_premium.json" not in load(ROOT, "pack.json")["files"]
    assert not (ROOT / "core" / "finances" / "gold_premium.json").exists()


def test_malformed_gold_premiums_and_the_retired_file_are_rejected(pack):
    rows = load(pack, "exchange_rates.json")
    r = by_id(rows)
    r["gold-premium-argentina-1891-01-01"]["perPivot"] = 12        # out of 1..10
    r["gold-premium-argentina-1892-01-01"]["pivot"] = "usd"        # a premium against the dollar
    r["fx-gbp-1949-09-18"]["pivot"] = "gold-coin"                  # an official rate against a gold coin
    save(pack, "exchange_rates.json", rows)
    p = load(pack, "pack.json")
    p["files"].append("finances/gold_premium.json")
    save(pack, "pack.json", p)
    (pack / "core" / "finances" / "gold_premium.json").write_text("[]", encoding="utf-8")
    out = errors(pack)
    assert "from 1 to 10 paper units" in out
    assert out.count("quoted against `gold-coin`, and only it") == 2
    assert "retired data file" in out
