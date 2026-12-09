"""Fold docs/data/staging/incoming/<id>/ into the top-level staging files (D42). Thin wrapper (D44, T-02):
the logic is `staging.py fold`; this keeps `python tools/data/fold_incoming.py <id> [--dry-run] [--staging DIR]`.
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import staging  # noqa: E402
from staging import (DEFAULT_STAGING, Result, body_len, dump, fold, fold_list, fold_section, fold_text,  # noqa: E402,F401
                     key_of, merge_record, read, research_name, union)

apply = staging.apply_fold


def main() -> int:
    return staging.main(["fold"] + sys.argv[1:])


if __name__ == "__main__":
    sys.exit(main())
