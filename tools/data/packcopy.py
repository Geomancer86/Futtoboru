"""START-89: copy a gamedata folder with `core` as its only pack (tests that edit core records, and dry runs that put a
season into core, leave the shipped start-season packs such as `season-1889-90` out: those packs point at core records
and declare seasons core may later hold)."""
from __future__ import annotations

import shutil
from pathlib import Path


def copy_core(root: Path, dst: Path) -> Path:
    """`root`/index.txt and `root`/core into `dst` (index lists core only); returns dst."""
    dst.mkdir(parents=True, exist_ok=True)
    shutil.copytree(root / "core", dst / "core")
    (dst / "index.txt").write_text("# Data packs, loaded in this order (a jar folder cannot be listed)\ncore\n",
                                   encoding="utf-8", newline="\n")
    return dst
