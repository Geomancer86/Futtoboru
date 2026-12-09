"""Tests of compare_shots.py with synthetic images (stdlib only)."""
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
import compare_shots as cs  # noqa: E402


def img(w, h, fn):
    return b"".join(bytes(fn(x, y)) + b"\xff" for y in range(h) for x in range(w))


def save(tmp_path, name, w, h, fn):
    p = str(tmp_path / name)
    cs.write_png(p, w, h, img(w, h, fn))
    return p


def test_roundtrip_and_identical(tmp_path):
    a = save(tmp_path, "a.png", 8, 6, lambda x, y: (x * 30, y * 40, 7))
    b = save(tmp_path, "b.png", 8, 6, lambda x, y: (x * 30, y * 40, 7))
    assert cs.read_png(a) == (8, 6, img(8, 6, lambda x, y: (x * 30, y * 40, 7)))
    ok, share, worst = cs.compare_files(a, b, 0, 0)
    assert ok and share == 0 and worst == 0


def test_tolerances(tmp_path):
    a = save(tmp_path, "a.png", 10, 10, lambda x, y: (100, 100, 100))
    b = save(tmp_path, "b.png", 10, 10, lambda x, y: (104, 100, 100) if x == 0 else (100, 100, 100))
    assert cs.compare_files(a, b, 8, 0)[0]          # within channel tolerance
    ok, share, worst = cs.compare_files(a, b, 3, 0.05)
    assert not ok and abs(share - 0.1) < 1e-9 and worst == 4
    assert cs.compare_files(a, b, 3, 0.1)[0]         # within pixel share


def test_size_mismatch_fails(tmp_path):
    a = save(tmp_path, "a.png", 4, 4, lambda x, y: (0, 0, 0))
    b = save(tmp_path, "b.png", 5, 4, lambda x, y: (0, 0, 0))
    assert not cs.compare_files(a, b, 255, 0.5)[0]


def test_main_directory_mode_and_missing(tmp_path):
    (tmp_path / "x").mkdir()
    (tmp_path / "y").mkdir()
    cs.write_png(str(tmp_path / "x" / "s.png"), 2, 2, img(2, 2, lambda x, y: (1, 2, 3)))
    assert cs.main([str(tmp_path / "x"), str(tmp_path / "y")]) == 1  # missing
    cs.write_png(str(tmp_path / "y" / "s.png"), 2, 2, img(2, 2, lambda x, y: (1, 2, 3)))
    assert cs.main([str(tmp_path / "x"), str(tmp_path / "y")]) == 0
