"""Print the staging status table (markdown) for docs/data/staging/README.md. Thin wrapper (D44, T-02): the logic
is `staging.py status`; keeps `python tools/data/staging_status.py`.
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import staging  # noqa: E402

if __name__ == "__main__":
    sys.exit(staging.main(["status"] + sys.argv[1:]))
