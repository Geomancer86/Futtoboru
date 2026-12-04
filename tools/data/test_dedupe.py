"""Tests for apply_dedupe.py (D42). Run: python -m pytest tools/data"""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import apply_dedupe as ad  # noqa: E402


def put(root, rel, data):
    p = root / rel
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def get(root, rel):
    return json.loads((root / rel).read_text(encoding="utf-8"))


def test_merges_staged_duplicate_and_rewrites_references(tmp_path):
    put(tmp_path, "people.json", [{"id": "a-1870", "sources": ["s1"]}, {"id": "a-1865", "sources": ["s2"]}])
    put(tmp_path, "seasons/1890-91/squads.json", [{"club": "x", "players": ["a-1865", "a-1870", "b"]}])
    put(tmp_path, "proposed/officials.json", [{"person": "a-1865", "club": "x", "role": "secretary"}])
    put(tmp_path, "proposed/dedupe.json", [
        {"keep": "a-1870", "drop": "a-1865", "confidence": "certain"},
        {"keep": "core-man", "drop": "core-dupe", "confidence": "certain", "core": True},
        {"keep": "c", "drop": "d", "confidence": "probable"}])
    n, notes = ad.apply(tmp_path)
    assert n == 1
    assert [p["id"] for p in get(tmp_path, "people.json")] == ["a-1870"]
    assert get(tmp_path, "people.json")[0]["sources"] == ["s1", "s2"]
    assert get(tmp_path, "seasons/1890-91/squads.json")[0]["players"] == ["a-1870", "b"]
    assert get(tmp_path, "proposed/officials.json")[0]["person"] == "a-1870"
    assert any("proposal only" in m for m in notes) and any("skipped" in m for m in notes)
    assert ad.apply(tmp_path)[0] == 0


def test_later_batch_references_to_a_merged_id_are_repointed(tmp_path):
    put(tmp_path, "people.json", [{"id": "a-1870"}])
    put(tmp_path, "seasons/1895-96/squads.json", [{"club": "x", "players": ["a-1865", "b"]}])
    put(tmp_path, "proposed/dedupe.json", [{"keep": "a-1870", "drop": "a-1865", "confidence": "certain",
                                           "applied": True}])
    ad.apply(tmp_path)
    assert get(tmp_path, "seasons/1895-96/squads.json")[0]["players"] == ["a-1870", "b"]


def test_squad_moves_are_repointed_on_merge_and_later(tmp_path):
    """R-465: a merge must rewrite `moves[].person`, not only `players` (else the validator sees an unknown person)."""
    put(tmp_path, "people.json", [{"id": "a-1870"}, {"id": "a-1865"}])
    put(tmp_path, "seasons/1895-96/squads.json",
        [{"club": "x", "players": ["a-1865"], "moves": [{"person": "a-1865", "from": "y", "to": "x"}]}])
    put(tmp_path, "seasons/1896-97/squads.json",
        [{"club": "z", "players": ["b"], "moves": [{"person": "a-1865", "from": "x", "to": "z"}]}])
    put(tmp_path, "proposed/dedupe.json", [{"keep": "a-1870", "drop": "a-1865", "confidence": "certain"}])
    ad.apply(tmp_path)
    assert get(tmp_path, "seasons/1895-96/squads.json")[0]["moves"][0]["person"] == "a-1870"
    assert get(tmp_path, "seasons/1896-97/squads.json")[0]["moves"][0]["person"] == "a-1870"
    put(tmp_path, "seasons/1897-98/squads.json",
        [{"club": "z", "players": [], "moves": [{"person": "a-1865", "from": "z", "to": "w"}]}])
    ad.apply(tmp_path)  # an already-applied merge repoints later batches' moves too
    assert get(tmp_path, "seasons/1897-98/squads.json")[0]["moves"][0]["person"] == "a-1870"


def test_merge_chains_resolve_to_the_surviving_id(tmp_path):
    put(tmp_path, "people.json", [{"id": "c"}, {"id": "b"}, {"id": "a"}])
    put(tmp_path, "seasons/1895-96/squads.json", [{"club": "x", "players": ["a", "z"]}])
    put(tmp_path, "proposed/dedupe.json", [{"keep": "c", "drop": "b", "confidence": "certain"},
                                           {"keep": "b", "drop": "a", "confidence": "certain"}])
    assert ad.apply(tmp_path)[0] == 2
    assert [p["id"] for p in get(tmp_path, "people.json")] == ["c"]
    assert get(tmp_path, "seasons/1895-96/squads.json")[0]["players"] == ["c", "z"]


def test_remove_squad_entries_only_mode(tmp_path):
    put(tmp_path, "people.json", [{"id": "j-1870"}])
    put(tmp_path, "seasons/1891-92/squads.json", [{"club": "wolves", "players": ["j-1870", "k"]},
                                                  {"club": "ardwick", "players": ["j-1870"]}])
    put(tmp_path, "proposed/dedupe.json", [{"mode": "remove-squad-entries-only", "drop": "j-1870",
                                           "confidence": "certain",
                                           "squads": [{"season": "1891-92", "club": "wolves"}]}])
    assert ad.apply(tmp_path)[0] == 1
    sq = get(tmp_path, "seasons/1891-92/squads.json")
    assert sq[0]["players"] == ["k"] and sq[1]["players"] == ["j-1870"]
    assert [p["id"] for p in get(tmp_path, "people.json")] == ["j-1870"]


def test_staging_dedupe_subcommand_probable_flag(tmp_path):
    import staging as st
    put(tmp_path, "people.json", [{"id": "a-1870"}, {"id": "a-1865"}])
    put(tmp_path, "seasons/1890-91/squads.json", [{"club": "x", "players": ["a-1865"]}])
    put(tmp_path, "proposed/dedupe.json", [{"keep": "a-1870", "drop": "a-1865", "confidence": "probable"}])
    assert st.main(["dedupe", "--staging", str(tmp_path)]) == 0
    assert len(get(tmp_path, "people.json")) == 2  # probable pairs wait without --probable
    assert st.main(["dedupe", "--probable", "--staging", str(tmp_path)]) == 0
    assert [p["id"] for p in get(tmp_path, "people.json")] == ["a-1870"]
    assert get(tmp_path, "seasons/1890-91/squads.json")[0]["players"] == ["a-1870"]
