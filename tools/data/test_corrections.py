"""Tests for apply_corrections.py (D42). Run: python -m pytest tools/data"""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import apply_corrections as ac  # noqa: E402


def put(root, rel, data):
    p = root / rel
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def get(root, rel):
    return json.loads((root / rel).read_text(encoding="utf-8"))


def test_applies_once_and_reports_missing(tmp_path):
    put(tmp_path, "people.json", [{"id": "a-1865", "born": "1865", "sources": ["s1"]}])
    put(tmp_path, "places.json", [{"id": "bolton", "sources": []}])
    put(tmp_path, "proposed/staging_corrections.json", [
        {"id": "a-1865", "field": "born", "old": "1865", "new": "1866-03-01", "sources": ["s2"]},
        {"kind": "place", "id": "bolton", "field": "lat", "new": 53.58},
        {"id": "nobody-1865", "field": "born", "new": "1870"}])
    n, missing = ac.apply(tmp_path)
    assert n == 2 and len(missing) == 1
    assert get(tmp_path, "people.json")[0] == {"id": "a-1865", "born": "1866-03-01", "sources": ["s1", "s2"]}
    assert get(tmp_path, "places.json")[0]["lat"] == 53.58
    assert ac.apply(tmp_path)[0] == 0


def test_accepts_note_and_corrections_object(tmp_path):
    put(tmp_path, "places.json", [{"id": "bolton"}])
    put(tmp_path, "proposed/staging_corrections.json",
        {"note": "x", "corrections": [{"kind": "place", "id": "bolton", "field": "lon", "new": -2.43}]})
    assert ac.apply(tmp_path)[0] == 1
    assert isinstance(get(tmp_path, "proposed/staging_corrections.json"), list)


def test_dry_run_writes_nothing(tmp_path):
    put(tmp_path, "people.json", [{"id": "a-1865", "born": "1865"}])
    put(tmp_path, "proposed/staging_corrections.json", [{"id": "a-1865", "field": "born", "new": "1866"}])
    before = (tmp_path / "people.json").read_bytes()
    assert ac.apply(tmp_path, dry_run=True)[0] == 1
    assert (tmp_path / "people.json").read_bytes() == before


def test_staging_corrections_subcommand(tmp_path):
    import staging as st
    put(tmp_path, "clubs.json", [{"id": "x-club", "sources": []}])
    put(tmp_path, "proposed/staging_corrections.json", [{"kind": "club", "id": "x-club", "field": "founded",
                                                         "new": 1880, "sources": ["s"]}])
    assert st.main(["corrections", "--dry-run", "--staging", str(tmp_path)]) == 0
    assert "founded" not in get(tmp_path, "clubs.json")[0]
    assert st.main(["corrections", "--staging", str(tmp_path)]) == 0
    assert get(tmp_path, "clubs.json")[0] == {"id": "x-club", "sources": ["s"], "founded": 1880}
    assert get(tmp_path, "proposed/staging_corrections.json")[0]["applied"] is True
