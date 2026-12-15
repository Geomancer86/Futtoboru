"""FIX-CALGATE-BUILD (D31): a built 1965 pack file must be what build_start_pack.py makes of its inputs, so a hand edit to a
built file (CAL-GATE's crowd fields were once typed into the pack's economy.json and a rebuild wiped them) shows up red.

Fast: the pack's economy.json and contracts.json are the staged ones byte for byte, and pack.json lists its files in the
builder's order. Slow (about a minute; FUTTOBORU_SKIP_REBUILD=1 skips it): the two 1965 packs rebuilt in a temp copy of
gamedata come out identical to the shipped ones. Fix a red test by editing the INPUT (docs/data/staging/seasons/...), never
the built file.
"""
import json
import os
import shutil
import sys
from pathlib import Path

import pytest

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import build_start_pack as bsp  # noqa: E402
import validate  # noqa: E402

ROOT = validate.DEFAULT_ROOT
STAGING = bsp.DEFAULT_STAGING
# (pack folder, season, builder --country)
PACKS = [("season-1965-66", "1965-66", "england,scotland"), ("season-1965", "1965", "argentina"),
         ("season-1967", "1967", "argentina")]  # ARG67-08


@pytest.mark.parametrize("pack,season,country", PACKS)  # 1967: economy_arg67.py builds the staged files (ARG67-MONEY-A)
def test_built_economy_and_contracts_are_the_staged_inputs(pack, season, country):
    for name in ("economy.json", "contracts.json"):
        built = (ROOT / pack / "seasons" / season / name).read_bytes()
        staged = (STAGING / "seasons" / season / name).read_bytes()
        assert built == staged, f"{pack}/{name} differs from docs/data/staging/seasons/{season}/{name}: edit the staged input"


@pytest.mark.parametrize("pack,season,country", PACKS)
def test_pack_json_lists_files_in_the_builders_order(pack, season, country):
    files = json.loads((ROOT / pack / "pack.json").read_text(encoding="utf-8"))["files"]
    assert files[-1] == "ids.json" and files[:-1] == sorted(files[:-1])


@pytest.mark.skipif(os.environ.get("FUTTOBORU_SKIP_REBUILD") == "1", reason="FUTTOBORU_SKIP_REBUILD=1")
def test_a_rebuild_of_the_1965_packs_changes_no_shipped_file(tmp_path):
    root = tmp_path / "gamedata"
    shutil.copytree(ROOT, root)
    for pack, season, country in PACKS:
        bsp.build_atomic(season, pack, root, STAGING, follow_on=bsp.was_follow_on(root / pack), evidence=True,
                         only_country=country, history=True)
    changed = []
    for p in sorted(ROOT.rglob("*")):
        if p.is_file():
            q = root / p.relative_to(ROOT)
            if not q.is_file() or q.read_bytes() != p.read_bytes():
                changed.append(p.relative_to(ROOT).as_posix())
    assert not changed, "a rebuild would change built files (edit the staged input, then rebuild): " + ", ".join(changed[:20])


def test_generated_balance_covers_the_close_season_and_a_sourced_one_is_not_here():
    """ECO-COVER (L4-01): the generated balance opens with weeks x the weekly pay x 1.5 in hand; one above it stands."""
    import datetime
    start, opening = datetime.date(1965, 4, 1), datetime.date(1965, 8, 21)
    covered = bsp.cover_balance(5000, 26000, start, opening)
    assert covered == 15800  # 21 weeks of 500 pounds, +50% running = 15,750, up to the hundred
    assert bsp.cover_balance(40000, 26000, start, opening) == 40000
    assert bsp.cover_balance(5000, None, start, opening) == 5000
    row = next(r for r in json.loads((ROOT / "season-1965-66" / "seasons" / "1965-66" / "squads.json").read_text(encoding="utf-8"))
               if r["club"] == "lincoln-city")
    assert row["balance"] == 15800
