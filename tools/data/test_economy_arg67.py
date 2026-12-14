"""ARG67-MONEY-A: the 1967 Argentine economy/contracts are the builder's output (staged and pack), not the 1888 English rows."""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import economy_arg67 as ea  # noqa: E402

PACK = ea.REPO / "futtoboru-core/src/main/resources/gamedata/season-1967/seasons/1967"


def test_rebuild_is_byte_identical():
    assert ea.main([]) == 0


def test_ratio_is_the_dated_rate_ratio():
    assert abs(ea.ratio() - 172 / 350) < 1e-12


def test_no_1888_row_leaks():
    eco = json.loads((PACK / "economy.json").read_text(encoding="utf-8"))
    assert eco[0]["leagueAdmissionPence"] > 5 and "START-89" not in eco[0]["notes"]
    con = json.loads((PACK / "contracts.json").read_text(encoding="utf-8"))
    assert con[0]["seasonWageMax"] > 1000 and all(r.get("country") != "scotland" for r in con)
