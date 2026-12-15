"""RAT-TOP50 (FUT-06): the per-start top-50 lists of top_rated.py and the evidence carry of rate_arg67_starts.py."""
import json
import sys
from pathlib import Path

import pytest

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import rate_arg67_starts as r67  # noqa: E402
import top_rated as t  # noqa: E402


def _w(p: Path, d) -> None:
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(d), encoding="utf-8")


def _fake_pack(root: Path) -> None:
    pack = root / "season-x"
    _w(pack / "clubs.json", [{"id": "c1", "name": "Club One", "country": "england",
                              "nameHistory": [{"name": "Old One", "from": 1880, "to": 1900}, {"name": "New One", "from": 1901}]}])
    _w(pack / "people.json", [
        {"id": "a", "firstName": "Ann", "lastName": "Star", "born": "1940-01-01", "country": "england"},
        {"id": "b", "firstName": "Bob", "lastName": "Band", "born": "1945-06-01", "country": "england"},
        {"id": "g", "firstName": "Gen", "lastName": "Filler", "born": "1950", "country": "england", "generated": True},
        {"id": "z", "firstName": "Zed", "lastName": "Other", "born": "1940-01-01", "country": "scotland"}])
    _w(pack / "seasons" / "s" / "squads.json", [{
        "club": "c1", "players": ["a", "b", "g", "z"],
        "positions": {"a": {"position": "forward"}},
        "ratings": {"a": {"R": 0.9, "source": "RAT-E1 ratings from evidence"}, "b": {"R": 0.7, "source": "generated START65-02"},
                    "g": {"tier": 4, "source": "generated"}, "z": {"R": 0.99, "source": "x"}}}])


def test_collect_start_ranks_names_clubs_ages_and_basis(tmp_path):
    _fake_pack(tmp_path)
    rows = t.collect_start("season-x", "s", "england", "1965-08-01", tmp_path)
    assert [x["id"] for x in rows] == ["a", "b", "g"]  # a tier counts as the middle of its band (0.7), ties: sourced before generated
    assert [x["rank"] for x in rows] == [1, 2, 3]
    a = rows[0]
    assert (a["club"], a["age"], a["position"], a["basis"]) == ("New One", 25, "forward", "evidence")
    assert rows[1]["basis"] == "sourced" and rows[2]["basis"] == "filler"
    assert all(x["id"] != "z" for x in rows)  # another country's man is not on the list


def test_carry_evidence_replaces_a_band_only_for_the_named_men(tmp_path):
    prop = tmp_path / "proposed"
    _w(prop / r67.TOP50_FILE, {"rows": [{"person": "m1", "season": "1967", "capsTo": 10, "honours": [{"kind": "champion"}],
                                          "source": ["https://example.org/m1"]}]})
    _w(prop / "ratings_RAT-E1.json", {"rows": [
        {"person": "m1", "season": "1967", "club": "c", "R": 0.9, "confidence": 0.5, "roles": [], "evidence": ["https://example.org/m1"]},
        {"person": "m2", "season": "1967", "club": "c", "R": 0.95, "confidence": 0.5, "roles": [], "evidence": []}]})
    _w(tmp_path / "seasons" / "1967" / "squads.json", [{"club": "c", "players": ["m1", "m2"]}])
    squads = [{"club": "c", "players": ["m1", "m2"],
               "ratings": {"m1": {"R": 0.79, "roles": [], "source": r67.SOURCE}, "m2": {"R": 0.79, "roles": [], "source": r67.SOURCE}}}]
    assert r67.carry_evidence(squads, "1967", tmp_path) == 1
    m1, m2 = squads[0]["ratings"]["m1"], squads[0]["ratings"]["m2"]
    assert m1["R"] == 0.9 and m1["source"].startswith("RAT-E1") and m1["evidence"] == {"caps": 10, "honours": ["champion"]}
    assert m2["R"] == 0.79  # no row of his own in the file
    assert r67.carry_evidence(squads, "1967", tmp_path) == 1  # idempotent: the same entry again


# the famous are in their country's top 50 (the built packs; sources in docs/data/staging/top50_review_RAT-TOP50.csv)
FAMOUS = {
    "eng65": ["Bobby Charlton", "Bobby Moore", "Jimmy Greaves", "Gordon Banks", "Geoff Hurst", "Roger Hunt", "Ray Wilson"],
    "sco65": ["Denis Law", "Jim Baxter", "Dave Mackay", "Ian St John", "Ron Yeats", "Billy McNeill", "John Greig"],
    "arg65": ["Antonio Rattín", "Silvio Marzolini", "Luis Artime", "Ermindo Onega", "Antonio Roma", "Amadeo Carrizo"],
    "arg67": ["Antonio Ubaldo Rattin", "Silvio Marzolini", "Ermindo Ángel Onega", "Antonio Roma"],
}


@pytest.mark.parametrize("lid,title,pack,season,country,ref", t.LISTS)
def test_the_famous_are_in_the_top_50(lid, title, pack, season, country, ref):
    top = {x["name"] for x in t.collect_start(pack, season, country, ref)[:50]}
    assert not [n for n in FAMOUS[lid] if n not in top], f"{title}: famous men outside the top 50"


@pytest.mark.parametrize("lid,title,pack,season,country,ref", t.LISTS)
def test_a_man_without_evidence_never_outranks_an_evidence_man_above_the_cap(lid, title, pack, season, country, ref):
    """The band (a filler, a sourced man with no rating of his own, a printed-starts man) stops at gen_fill.GEN_MAX_R, so an
    evidence man above it is always ahead; the top ten holds no filler and no unrated sourced man."""
    import gen_fill
    rows = t.collect_start(pack, season, country, ref)
    assert max(x["R"] for x in rows if x["basis"] != "evidence") <= gen_fill.GEN_MAX_R + 1e-9
    assert [x["name"] for x in rows[:10] if x["basis"] in ("filler", "sourced")] == []
