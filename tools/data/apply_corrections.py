"""Apply docs/data/staging/proposed/staging_corrections.json to the top-level staging files (D42). Thin wrapper
(D44, T-02): the logic is `staging.py corrections`; keeps `python tools/data/apply_corrections.py [--dry-run]`.
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import staging  # noqa: E402
from staging import DEFAULT_STAGING, dump, read  # noqa: E402,F401

FILES = staging.CORRECTION_FILES
apply = staging.apply_corrections


def main() -> int:
    return staging.main(["corrections"] + sys.argv[1:])


if __name__ == "__main__":
    raise SystemExit(main())
