"""ARG67-17: the Torneo Regional's printed entrants 1967-72 are in the shipped worlds and in their groups."""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import arg67_regional_entrants as ent  # noqa: E402
import validate  # noqa: E402

ROOT = validate.DEFAULT_ROOT


def _doc():
    return json.loads((ent.PROPOSED / ent.ENTRANTS).read_text(encoding="utf-8"))


def test_every_entrant_is_a_club_with_a_squad_in_both_packs():
    for pack, season in (("season-1965", "1965"), ("season-1967", "1967")):
        squads = {r["club"]: r for r in json.loads((ROOT / pack / "seasons" / season / "squads.json").read_text(encoding="utf-8"))}
        for e in _doc()["entrants"]:
            assert e["club"] in squads and len(squads[e["club"]]["players"]) >= 20, (pack, e["club"])


def test_every_entrant_is_named_by_its_groups_edge_and_has_a_source():
    rows = {int(q["from"]): q for q in json.loads(ent.QUAL.read_text(encoding="utf-8")) if q["to"] == ent.REGIONAL}
    for e in _doc()["entrants"]:
        # ARG67-22: a group may also hold a LEAGUE_PLACE edge (the Liga Mendocina's place): the invitation names them
        edge = next(x for x in rows[e["year"]]["edges"] if x.get("stage") == e["group"] and x["source"] == "INVITATION")
        assert e["club"] in edge["clubs"] and e["sources"]
    for h in _doc()["held"]:
        assert h["why"] and h["name"] in rows[h["year"]]["notes"]


def test_a_second_run_changes_nothing():
    before = ent.QUAL.read_bytes()
    assert ent.build(write=False)["clubs_added"] == [] and ent.QUAL.read_bytes() == before
