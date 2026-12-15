"""Tests for tools/i18n/es_count.py (ES-COUNT). Run: python -m pytest tools/i18n/test_es_count.py"""
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import es_count  # noqa: E402


def make_root(tmp_path: Path) -> Path:
    root = tmp_path / "language"
    (root / "fragments" / "en_uk").mkdir(parents=True)
    (root / "fragments" / "sp_la").mkdir(parents=True)
    (root / "fragments" / "sp_sp").mkdir(parents=True)
    # en_uk: 3 base keys, one variant key, one fragment with 2 keys
    (root / "BaseBundle_en_uk.properties").write_text(
        "# base\nhello=Hello\nbye : Bye\nlong=first \\\n  second\nmenu@rung=Rung menu\n", encoding="utf-8")
    (root / "fragments" / "en_uk" / "LANE-A.properties").write_text(
        "new.one=One\nnew.two = Two\n", encoding="utf-8")
    # sp_la: the base key and one fragment key; no variant, no new.two
    (root / "BaseBundle_sp_la.properties").write_text("hello=Hola\n", encoding="utf-8")
    (root / "fragments" / "sp_la" / "LANE-A.properties").write_text("new.one=Uno\n", encoding="utf-8")
    # sp_sp: everything except the variant key and new.two
    (root / "BaseBundle_sp_sp.properties").write_text("hello=Hola\nbye=Adios\nlong=primero\n", encoding="utf-8")
    (root / "fragments" / "sp_sp" / "LANE-A.properties").write_text("new.one=Uno\n", encoding="utf-8")
    return root


def test_parse_handles_comments_separators_and_continuations():
    keys = es_count.parse_properties("# c\n! c\na=1\nb : 2\nc 3\nd=x\\\n  y\n")
    assert keys == {"a": "1", "b": "2", "c": "3", "d": "xy"}


def test_counts_en_uk_keys_and_missing_twins_per_language(tmp_path):
    result = es_count.count(make_root(tmp_path))
    # en_uk: hello, bye, long, menu@rung (base) + new.one, new.two (fragment) = 6
    assert result["en_uk"] == 6
    # sp_la lacks bye, long, menu@rung, new.two = 4
    assert result["sp_la"] == 4
    # sp_sp lacks menu@rung and new.two = 2
    assert result["sp_sp"] == 2
    # missing in at least one: bye, long, menu@rung, new.two = 4
    assert result["either"] == 4


def test_top_fragments_ranked_by_missing_sp_la(tmp_path):
    root = make_root(tmp_path)
    (root / "fragments" / "en_uk" / "LANE-B.properties").write_text(
        "b.one=1\nb.two=2\nb.three=3\n", encoding="utf-8")
    result = es_count.count(root, top=10)
    names = [row[0] for row in result["top"]]
    assert names == ["LANE-B.properties", "LANE-A.properties"]
    assert result["top"][0][1] == 3  # LANE-B: all 3 keys missing in sp_la
