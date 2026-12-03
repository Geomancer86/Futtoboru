"""MOD-01b: validate.py and assign_ids.py check a mod data pack folder as the game loads it. Run: python -m pytest tools/data"""
import json
import shutil
import sys
from pathlib import Path

import pytest

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import assign_ids  # noqa: E402
import validate  # noqa: E402

ROOT = validate.DEFAULT_ROOT
FIXTURE = HERE.parents[1] / "futtoboru-core" / "src" / "test" / "resources" / "mods-fixtures" / "data"
PACK = "fixture.season-pack"


@pytest.fixture
def mods(tmp_path):
    dst = tmp_path / "mods" / "data"
    shutil.copytree(FIXTURE, dst)
    return dst


def edit(path: Path, fn):
    data = json.loads(path.read_text(encoding="utf-8"))
    fn(data)
    path.write_text(json.dumps(data, ensure_ascii=False), encoding="utf-8")


def errors(mods):
    return "\n".join(validate.validate(ROOT, [mods]).errors)


def test_the_fixture_mod_pack_validates_after_core():
    s = validate.scan(ROOT, [FIXTURE])
    assert s.mod_packs == [PACK]
    assert s.packs[-1] == PACK
    assert validate.validate(ROOT, [FIXTURE]).errors == []
    # a pack folder given directly reads the same
    assert validate.validate(ROOT, [FIXTURE / PACK]).errors == []


def test_a_broken_record_in_a_mod_is_an_error(mods):
    edit(mods / PACK / "clubs.json", lambda d: d[0].update({"colour": "red"}))
    assert "unknown field `colour`" in errors(mods)


def test_a_mod_without_ids_json_is_an_error(mods):
    (mods / PACK / "ids.json").unlink()
    edit(mods / PACK / "pack.json", lambda d: d["files"].remove("ids.json"))
    assert "a mod pack needs its own ids.json" in errors(mods)


def test_a_mod_range_overlapping_core_is_an_error(mods):
    edit(mods / PACK / "ids.json", lambda d: d.update({"range": [50000, 149999]}))
    assert "overlap" in errors(mods)


def test_a_mod_folder_name_must_be_a_pack_id(mods):
    (mods / PACK).rename(mods / "Bad Name")
    assert "is not a pack id" in errors(mods)


def test_a_mod_id_clashing_with_core_is_an_error(mods):
    edit(mods / PACK / "clubs.json", lambda d: d[0].update({"id": "preston-north-end"}))
    assert "duplicate club id `preston-north-end`" in errors(mods)


def test_assign_ids_numbers_only_the_mod_in_its_own_block(mods):
    (mods / PACK / "ids.json").unlink()
    edit(mods / PACK / "pack.json", lambda d: d["files"].remove("ids.json"))
    added = assign_ids.assign(ROOT, mods=[mods])
    assert added[0] == f"{PACK} club `fixture.athletic` -> 100000"
    assert all(line.startswith(PACK) for line in added)
    assert errors(mods) == ""
