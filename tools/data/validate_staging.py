"""Validate the staging pack docs/data/staging/ (D42) against a temp copy of core. Thin wrapper (D44, T-02): the
logic is `staging.py validate`. Keeps `python tools/data/validate_staging.py [--staging DIR] [--root DIR]
[--incoming ID] [--promote-dry-run] [--quiet]`: without --quiet it still prints every warning line (--quiet = the
grouped summary); --by-batch passes through. Exit 1 when there is any error.
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import staging  # noqa: E402
from staging import (DEFAULT_STAGING, LIST_FILES, PLACE_CONFIDENCE, PLACE_FIELDS, PLACE_KINDS, SLUG,  # noqa: E402,F401
                     TEXT_FILE, build, check_places, merge_list, merge_text, read, rec_key, run, run_incoming, write)


def main() -> int:
    argv = sys.argv[1:]
    if "--quiet" in argv:
        argv = [a for a in argv if a != "--quiet"]
    elif "--by-batch" not in argv:
        argv.append("--all-warnings")
    return staging.main(["validate"] + argv)


if __name__ == "__main__":
    sys.exit(main())
