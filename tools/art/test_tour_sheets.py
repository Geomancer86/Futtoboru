"""VIEW-TOUR: the contact-sheet tool writes one PNG and one GIF per pose group plus the looks sheet."""
import sys
from pathlib import Path

import pytest

pytest.importorskip("PIL")
sys.path.insert(0, str(Path(__file__).resolve().parent / "match"))
import tour_sheets  # noqa: E402


def test_every_pose_group_renders(tmp_path):
    files = tour_sheets.run(tmp_path)
    names = {Path(f).name for f in files}
    assert "looks.png" in names
    for key in tour_sheets.POSES:
        assert "pose_%s.png" % key in names
        assert "pose_%s.gif" % key in names
