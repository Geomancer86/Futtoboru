"""Shared pytest setup for tools/data (SPD-02).

`validate.validate(ROOT)` on the shipped gamedata takes ~17 s and about a dozen tests only read its report. The shipped
tree is not edited during a run (mutation tests work on copies in tmp_path), so one report per process is shared.
Calls with another root or with mods are never cached."""
import sys
from pathlib import Path

import pytest

sys.path.insert(0, str(Path(__file__).resolve().parent))
import validate  # noqa: E402

_real_validate = validate.validate
_shipped_report = {}


def _cached_validate(root=validate.DEFAULT_ROOT, mods=()):
    if mods or Path(root).resolve() != validate.DEFAULT_ROOT.resolve():
        return _real_validate(root, mods)
    if "r" not in _shipped_report:
        _shipped_report["r"] = _real_validate(root, mods)
    return _shipped_report["r"]


@pytest.fixture(scope="session", autouse=True)
def _share_shipped_validation():
    validate.validate = _cached_validate
    yield
    validate.validate = _real_validate


# ---- the language folder copy (SPD-02) ----------------------------------------------------------------------------
# ~two dozen test files `shutil.copytree(<shipped>/mods/language, tmp/mods/language)` so validate() finds bundles next to
# a gamedata copy: ~1900 files, 5+ s a test (a fresh file costs ~10 ms to open on Windows). Tests only ever edit the
# top-level BaseBundle_*.properties files; the `fragments` folder is shared through one session copy and linked in.
import os  # noqa: E402
import shutil  # noqa: E402
import subprocess  # noqa: E402
import tempfile  # noqa: E402

_SHIPPED_LANG = (validate.DEFAULT_ROOT.parent / "mods" / "language").resolve()
_real_copytree = shutil.copytree
_shared = {}


def _link_dir(link: Path, target: Path) -> bool:
    try:
        os.symlink(target, link, target_is_directory=True)
        return True
    except (OSError, NotImplementedError):
        pass
    if os.name == "nt":  # a junction needs no privilege
        r = subprocess.run(["cmd", "/c", "mklink", "/J", str(link), str(target)], capture_output=True)
        return r.returncode == 0
    return False


def _copytree(src, dst, *args, **kwargs):
    if args or kwargs or Path(src).resolve() != _SHIPPED_LANG or "frag" not in _shared:
        return _real_copytree(src, dst, *args, **kwargs)
    dst = Path(dst)
    _real_copytree(src, dst, ignore=shutil.ignore_patterns("fragments"))
    if not _link_dir(dst / "fragments", _shared["frag"]):
        _real_copytree(Path(src) / "fragments", dst / "fragments")
    return dst


@pytest.fixture(scope="session", autouse=True)
def _share_language_fragments():
    tmp = Path(tempfile.mkdtemp(prefix="spd02-frag-"))
    try:
        _real_copytree(_SHIPPED_LANG / "fragments", tmp / "fragments")
        _shared["frag"] = tmp / "fragments"
        shutil.copytree = _copytree
        yield
    finally:
        shutil.copytree = _real_copytree
        _shared.clear()
        shutil.rmtree(tmp, ignore_errors=True)
