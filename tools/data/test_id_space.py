"""ID-SPACE: the number bands of ids.json and the append-only rule. Run: python -m pytest tools/data"""
import json
import shutil
import subprocess
import sys
from pathlib import Path

import pytest

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import packcopy  # noqa: E402
import validate  # noqa: E402

ROOT = validate.DEFAULT_ROOT
REPO = HERE.parents[1]
# origin/develop before ID-SPACE cut the English packs' ranges: every number of that tree must still be there
ID_SPACE_BASE = "c2fcb14d5"


def git(*args):
    try:
        r = subprocess.run(["git", *args], cwd=REPO, capture_output=True, text=True, encoding="utf-8")
    except OSError:
        return None
    return r.stdout if r.returncode == 0 else None


def entries(reg):
    return {(kind, rid): n for kind, table in reg.get("ids", {}).items() for rid, n in table.items()}


@pytest.mark.parametrize("ref", [ID_SPACE_BASE, "origin/develop", "HEAD"])
def test_no_number_in_ids_json_ever_changes(ref):
    """Every entry of every ids.json at `ref` keeps its number now; retired ids stay retired; `next` never drops."""
    if git("rev-parse", "--verify", "--quiet", ref + "^{commit}") is None:
        pytest.skip(f"{ref} not in this clone")
    rel = ROOT.relative_to(REPO).as_posix()
    listing = git("ls-tree", "-r", "--name-only", ref, rel)
    old_files = [f for f in (listing or "").splitlines() if f.endswith("/ids.json")]
    assert old_files, f"no ids.json at {ref}"
    for f in old_files:
        old = json.loads(git("show", f"{ref}:{f}"))
        path = REPO / f
        assert path.exists(), f"{f} was deleted (a registry is never removed)"
        new = json.loads(path.read_text(encoding="utf-8"))
        now = entries(new)
        moved = {k: (n, now.get(k)) for k, n in entries(old).items() if now.get(k) != n}
        assert not moved, f"{f}: numbers changed or vanished since {ref}: {sorted(moved.items())[:5]}"
        assert new["next"] >= old["next"], f"{f}: `next` lowered"
        for kind, lst in old.get("retired", {}).items():
            assert set(lst) <= set(new.get("retired", {}).get(kind, [])), f"{f}: a retired id came back"
        assert validate.ranges_of(new)[0][0] <= min(entries(old).values(), default=validate.ranges_of(new)[0][0]), f"{f}: range start moved up"


def test_shipped_ranges_follow_the_bands():
    shipped = {p.name: validate.ranges_of(json.loads((p / "ids.json").read_text(encoding="utf-8")))
               for p in ROOT.iterdir() if (p / "ids.json").exists()}
    assert shipped["core"] == [tuple(validate.CORE_BAND)]
    flat = [(pack, a, b) for pack, rs in shipped.items() for a, b in rs]
    for pack, a, b in flat:
        band = validate.band_of(a, b)
        assert (band == "core") == (pack == "core") and band not in (None, "mod"), (pack, a, b)
        if band == "pack":
            assert a % validate.BLOCK == 0 and b - a + 1 == validate.BLOCK, f"{pack}: one block of 10 000"
    assert "season-1890-91" in validate.RESERVED_BLOCKS, "PACK-90's block is named"
    owner = validate.RESERVED_BLOCKS["season-1890-91"]
    assert not any(a <= owner[1] and owner[0] <= b for p, a, b in flat if p != "season-1890-91")


def test_block_order_and_reservation():
    order = list(validate.pack_block_order())
    assert order[:3] == [800_000, 810_000, 820_000] and order[10] == 700_000 and order[-1] == 290_000
    assert len(order) == 70
    taken = [validate.CORE_BAND, (800_000, 809_999)]
    assert validate.free_block(taken) == (820_000, 829_999), "skips the block reserved for season-1890-91"
    assert validate.free_block(taken, "season-1890-91") == (810_000, 819_999)
    assert validate.free_block(taken, mod=True) == (100_000, 109_999)
    assert validate.free_block(taken + [(100_000, 109_999)], mod=True) == (110_000, 119_999)


@pytest.fixture
def pack(tmp_path):
    dst = tmp_path / "gamedata"
    packcopy.copy_core(ROOT, dst)
    shutil.copytree(ROOT.parent / "mods" / "language", tmp_path / "mods" / "language")
    return dst


def set_range(root, rng):
    path = root / "core" / "ids.json"
    reg = json.loads(path.read_text(encoding="utf-8"))
    reg["range"] = rng
    path.write_text(json.dumps(reg), encoding="utf-8")


def errors(root):
    return "\n".join(validate.validate(root).errors)


def test_a_range_crossing_a_band_edge_is_an_error(pack):
    set_range(pack, [1, 95_000])
    assert "crosses a band edge" in errors(pack)


def test_core_outside_its_band_is_an_error(pack):
    set_range(pack, [1, 99_999])  # crosses into the country band
    assert "crosses a band edge" in errors(pack)


def test_a_shipped_pack_in_the_mod_band_or_reserved_block_is_an_error(tmp_path, pack):
    other = pack / "extra"
    other.mkdir()
    (other / "pack.json").write_text(json.dumps({"id": "extra", "name": "X", "version": 1, "dataVersion": 1,
                                                 "seasons": [], "files": ["ids.json"]}), encoding="utf-8")
    reg = {"range": [100_000, 109_999], "next": 100_000, "ids": {}, "retired": {}}
    (other / "ids.json").write_text(json.dumps(reg), encoding="utf-8")
    (pack / "index.txt").write_text("core\nextra\n", encoding="utf-8")
    assert "never takes the mod band" in errors(pack)
    reg["range"], reg["next"] = [810_000, 819_999], 810_000
    (other / "ids.json").write_text(json.dumps(reg), encoding="utf-8")
    assert "reserved for `season-1890-91`" in errors(pack)
    reg["range"], reg["next"] = [820_000, 829_999], 820_000
    (other / "ids.json").write_text(json.dumps(reg), encoding="utf-8")
    assert "`range`" not in errors(pack)
