"""ECO-12 (D73, ECONOMY_1965): finances/admission.json and finances/gate_shares.json, the post-war gate rules.
Run: python -m pytest tools/data/test_admission.py"""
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


def test_shipped_files_are_listed_and_start_in_1946():
    files = load(ROOT, "pack.json")["files"]
    assert "finances/admission.json" in files and "finances/gate_shares.json" in files
    rows = load(ROOT, "finances/admission.json")
    assert {r["country"] for r in rows} == {"england", "scotland", "argentina"}
    assert min(r["date"] for r in rows) >= "1946-01-01", "pre-1946 gates stay as they were"
    assert all(r["monthly"] for r in rows if r["country"] == "argentina" and r["date"] < "1966-01-01")
    shares = load(ROOT, "finances/gate_shares.json")
    assert {r["country"] for r in shares} == {"england", "scotland", "argentina"}


def test_the_copy_validates(pack):
    assert errors(pack) == ""


def test_malformed_records_are_rejected(pack):
    rows = load(pack, "finances/admission.json")
    rows[0]["price"] = 0
    rows[2]["date"] = "1940-01-01"                     # out of order
    rows[3]["country"] = "gondwana"
    rows.append(dict(rows[1]))                         # listed twice
    save(pack, "finances/admission.json", rows)
    shares = load(pack, "finances/gate_shares.json")
    shares[0]["levy"] = 0.9
    save(pack, "finances/gate_shares.json", shares)
    out = errors(pack)
    assert "must be above 0" in out
    assert "is not after the day before it" in out
    assert "gondwana" in out
    assert "listed twice" in out
    assert "share from 0 to 0.5" in out
