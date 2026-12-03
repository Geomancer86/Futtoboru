"""Tests for tools/i18n/fold_fragments.py (BUNDLE-FRAG). Run: python -m pytest tools/i18n"""
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import fold_fragments as ff  # noqa: E402


def make_root(tmp_path: Path) -> Path:
    root = tmp_path / "language"
    root.mkdir()
    for lang in ff.LANGS:
        (root / f"BaseBundle_{lang}.properties").write_bytes(f"# base\r\nhello=Hello {lang}\r\n".encode("utf-8"))
    return root


def fragment(root: Path, lang: str, name: str, text: str) -> Path:
    d = root / "fragments" / lang
    d.mkdir(parents=True, exist_ok=True)
    p = d / name
    p.write_text(text, encoding="utf-8", newline="\n")
    return p


def test_round_trip_folds_appends_keeps_crlf_and_deletes(tmp_path):
    root = make_root(tmp_path)
    for lang in ff.LANGS:
        fragment(root, lang, "B-LANE.properties", f"b.key=B {lang}\n")
        fragment(root, lang, "A-LANE.properties", f"# lane A\na.key=A {lang} \\\n  more\n")
    assert ff.main(["--root", str(root)]) == 0
    data = (root / "BaseBundle_sp_la.properties").read_bytes()
    assert data.startswith(b"# base\r\nhello=Hello sp_la\r\n")  # base untouched
    assert data.endswith(b"# A-LANE.properties\r\n# lane A\r\na.key=A sp_la \\\r\n  more\r\n"
                         b"# B-LANE.properties\r\nb.key=B sp_la\r\n")  # sorted, CRLF
    assert b"\n" not in data.replace(b"\r\n", b"")
    assert not list((root / "fragments").rglob("*.properties"))
    keys = ff.keys_of(data.decode("utf-8"))
    assert keys == ["hello", "a.key", "b.key"]


def test_untranslated_fragment_stays(tmp_path):
    root = make_root(tmp_path)
    p = fragment(root, "en_uk", "NEW.properties", "new.key=New\n")
    ok, skipped = ff.plan(root)
    assert ok == [] and "missing in en_us, sp_sp, sp_la" in skipped["NEW.properties"]
    assert ff.main(["--root", str(root), "--check"]) == 1
    ff.main(["--root", str(root)])
    assert p.exists()
    assert b"new.key" not in (root / "BaseBundle_en_uk.properties").read_bytes()


def test_key_in_base_or_two_fragments_or_different_keys_blocks(tmp_path):
    root = make_root(tmp_path)
    for lang in ff.LANGS:
        fragment(root, lang, "X.properties", "hello=again\n")
        fragment(root, lang, "Y.properties", "y=1\n")
        fragment(root, lang, "Z.properties", "y=2\n")
        fragment(root, lang, "W.properties", "w=1\n" + ("w2=2\n" if lang == "sp_sp" else ""))
    ok, skipped = ff.plan(root)
    assert ok == ["Y.properties"]
    assert "already in the base bundle" in skipped["X.properties"]
    assert "also in Y.properties" in skipped["Z.properties"]
    assert "differ from en_uk" in skipped["W.properties"]


def test_keys_of_handles_separators_and_escapes():
    assert ff.keys_of("a = 1\nb:2\nc 3\n! c\n# d\nkey\\ with\\=eq=4\nlong=x\\\n  y\n") == \
        ["a", "b", "c", "key with=eq", "long"]
