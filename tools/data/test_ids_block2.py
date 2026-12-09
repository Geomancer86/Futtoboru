"""IDS-BLOCK2: a pack's ids.json `range` may be a list of blocks; assign_ids rolls over, validate accepts and warns."""
import json
import shutil
import sys
from pathlib import Path

import pytest

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import assign_ids  # noqa: E402
import packcopy  # noqa: E402
import validate  # noqa: E402

ROOT = validate.DEFAULT_ROOT


def test_the_old_single_range_is_a_one_item_list():
    assert validate.ranges_of({"range": [1, 9]}) == [(1, 9)]
    assert validate.ranges_of({"range": [[1, 9], [20, 29]]}) == [(1, 9), (20, 29)]
    assert validate.ranges_of({"range": [[1, 9], [3]]}) is None
    assert validate.ranges_of({"range": []}) is None


def test_a_full_first_range_rolls_over_to_the_second():
    rngs = [(860_000, 869_999), (730_000, 739_999)]
    assert assign_ids.next_number(rngs, 868_967) == 868_967
    assert assign_ids.next_number(rngs, 870_000) == 730_000, "one past the full first range"
    assert assign_ids.next_number(rngs, 730_001) == 730_001
    assert assign_ids.next_number([(1, 9)], 10) is None, "a single full range has nothing left"


def test_add_block_keeps_the_old_range_first():
    reg = {"range": [860_000, 869_999]}
    first, last = assign_ids.add_block(reg, [(800_000, 809_999)])
    assert reg["range"][0] == [860_000, 869_999] and reg["range"][1] == [first, last]
    assert validate.ranges_of(reg)[1] == (first, last)


@pytest.fixture
def pack(tmp_path):
    dst = tmp_path / "gamedata"
    packcopy.copy_core(ROOT, dst)
    shutil.copytree(ROOT.parent / "mods" / "language", tmp_path / "mods" / "language")
    return dst


def with_core_ids(root, edit):
    path = root / "core" / "ids.json"
    reg = json.loads(path.read_text(encoding="utf-8"))
    edit(reg)
    path.write_text(json.dumps(reg), encoding="utf-8")


def report(root):
    r = validate.validate(root)
    return "\n".join(r.errors), "\n".join(r.warnings)


def numbers(reg):
    return sorted(n for t in reg["ids"].values() for n in t.values())


def test_validate_accepts_numbers_in_either_range(pack):
    def one_item_list(reg):
        reg["range"] = [reg["range"]]
    with_core_ids(pack, one_item_list)
    errors, _ = report(pack)
    assert "`range`" not in errors and "outside the pack's range" not in errors, errors

    def split(reg):  # numbers sit in both blocks of the core band
        nums = numbers(reg)
        mid = nums[len(nums) // 2]
        reg["range"] = [[1, mid], [mid + 1, 89_999]]
    with_core_ids(pack, split)
    errors, _ = report(pack)
    assert "`range`" not in errors and "outside the pack's range" not in errors, errors

    def narrow(reg):  # a number in neither block is still an error
        reg["range"] = [[1, 10], [20, 30]]
    with_core_ids(pack, narrow)
    errors, _ = report(pack)
    assert "outside the pack's range" in errors


def test_validate_warns_when_the_last_range_is_90_percent_full(pack):
    def full(reg):
        last = numbers(reg)[-1]
        reg["range"] = [[1, last + 100]]
        reg["next"] = last + 1
    with_core_ids(pack, full)
    _, warnings = report(pack)
    assert "used: add a block" in warnings, warnings

    def roomy(reg):
        reg["range"] = [[1, 89_999]]
    with_core_ids(pack, roomy)
    _, warnings = report(pack)
    assert "used: add a block" not in warnings


def test_shipped_1965_66_has_two_blocks_and_validates():
    reg = json.loads((ROOT / "season-1965-66" / "ids.json").read_text(encoding="utf-8"))
    assert validate.ranges_of(reg) == [(860_000, 869_999), (730_000, 739_999)]
    assert validate.validate(ROOT).errors == []
