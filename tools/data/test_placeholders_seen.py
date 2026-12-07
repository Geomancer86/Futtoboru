"""PH65-LIST: placeholders_seen.py builds a short, ranked list and the committed page is current."""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import placeholders_seen as ps  # noqa: E402


def test_in_force_window():
    assert ps.in_force({"from": "1888"})
    assert not ps.in_force({"from": "1966-08-20"})
    assert not ps.in_force({"from": 1888, "to": 1919})
    assert ps.in_force({"from": 1960, "to": 1991})


def test_rows_ranked_and_short():
    rows = ps.build()
    assert 40 < len(rows) < 150
    assert {r["tier"] for r in rows} == {"A", "B", "C"}
    fields = {(r["file"], r["field"]) for r in rows}
    # ECO65-ANCHOR: the 4s League price (Everton, Manchester United) is sourced now; the wage floor stays a placeholder
    # (the Chester minimums are printed for 1967, not 1965-66)
    assert not any("economy.json" in f and "leagueAdmissionPence" in n for f, n in fields)
    assert any("contracts.json" in f and "seasonWageMin" in n for f, n in fields)
    assert any("contracts.json" in f and "summerWageMin" in n for f, n in fields)
    assert any("economy.json" in f and "subscriptions" in n for f, n in fields)
    assert any("contracts.json" in f and "seasonWageMax" in n for f, n in fields)
    assert any(r["field"] == "secretary-wage" for r in rows)

