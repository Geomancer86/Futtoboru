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
    # ECO65-PH2: members' money is the club's own now (squads.json, Everton sourced, 21 estimates), not the one league row;
    # the wage ceiling is the sourced 'no maximum wage after 1961' rule (Chester Report 1968), so no contracts max row
    assert not any("economy.json" in f and "subscriptions" in n for f, n in fields)
    assert any("squads.json" in f and n == "subscriptions (per club)" for f, n in fields)
    assert not any("contracts.json" in f and "WageMax" in n for f, n in fields)
    # ECO65-PH3: the friendly guarantee is the home club's own now (squads.json foreignGuarantee), not the one league row
    assert not any("economy.json" in f and "friendlyGuarantee" in n for f, n in fields)
    assert any("squads.json" in f and n == "foreignGuarantee (per club)" for f, n in fields)
    assert any(r["field"] == "secretary-wage" for r in rows)



def test_club_report_boca_1967_and_liverpool_1965():
    """SEEN-67: the per-club report reads any pack and club; money and rating placeholders are in both careers."""
    boca = ps.club_report("season-1967", "1967", "boca-juniors")
    live = ps.club_report("season-1965-66", "1965-66", "liverpool")
    for rows in (boca, live):
        fields = {r[1] for r in rows}
        assert {"balance", "ratings", "capacity"} <= fields
        assert [r[2] for r in rows] == sorted((r[2] for r in rows), reverse=True)
    assert any(r[1] == "wageBill" for r in live)
