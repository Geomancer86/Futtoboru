"""Apply docs/data/staging/proposed/dedupe.json: merge duplicate staged people into one id (D42). Thin wrapper
(D44, T-02): the logic is `staging.py dedupe`; keeps `python tools/data/apply_dedupe.py [--probable] [--dry-run]`.
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import staging  # noqa: E402
from staging import DEFAULT_STAGING, dump, read  # noqa: E402,F401

apply = staging.apply_dedupe


def main() -> int:
    return staging.main(["dedupe"] + sys.argv[1:])


if __name__ == "__main__":
    raise SystemExit(main())
