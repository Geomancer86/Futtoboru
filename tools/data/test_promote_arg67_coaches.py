"""ARG67-COACH: the sourced 1967 trainer choice and the built pack."""
import json
from pathlib import Path

import promote_arg67_coaches as pc

PACK = Path(__file__).resolve().parents[2] / "futtoboru-core/src/main/resources/gamedata/season-1967"


def spell(person, frm, to, conf="unverified", matches=10, source=("u",)):
    return {"club": "c", "person": person, "from": frm, "to": to, "matches": matches, "confidence": conf, "source": list(source)}


def test_choose_covering_then_next_in_year_else_none():
    people = {"a", "b", "c", "d"}
    assert pc.choose([spell("a", "1966-01-01", "1967-02-01"), spell("b", "1967-03-01", "1967-08-01")], people)["person"] == "b"
    assert pc.choose([spell("a", "1966-01-01", "1967-02-01"), spell("b", "1967-05-01", "1967-08-01")], people)["person"] == "b"
    assert pc.choose([spell("a", "1966-01-01", "1967-02-01"), spell("b", "1968-01-01", "1968-08-01")], people) is None


def test_choose_gate_keeps_unsourced_or_unknown_spells_out():
    people = {"a"}
    assert pc.choose([spell("a", "1967-01-01", "1967-09-01", conf="placeholder")], people) is None
    assert pc.choose([spell("a", "1967-01-01", "1967-09-01", source=())], people) is None
    assert pc.choose([spell("zz", "1967-01-01", "1967-09-01")], people) is None


def test_built_pack_trainers_are_sourced_coach_records_and_the_rest_generated():
    squads = json.loads((PACK / "seasons/1967/squads.json").read_text(encoding="utf-8"))
    # the 1967 pack carries the 1965 pack's clubs, so a carried club's DT lives in the 1965 pack's people.json (a person id
    # is unique across packs: validate.py); FIX-DATA-1211
    people = {p["id"]: p for p in json.loads((PACK.parent / "season-1965/people.json").read_text(encoding="utf-8"))}
    people.update({p["id"]: p for p in json.loads((PACK / "people.json").read_text(encoding="utf-8"))})
    sourced = [s for s in squads if "ARG67-COACH" in s.get("notes", "")]
    assert len(sourced) >= 30
    for s in sourced:
        assert people[s["manager"]]["id"].endswith("-coach") or s["manager"].endswith("-coach")
        assert not people[s["manager"]].get("generated")
    for s in squads:
        if s not in sourced and s.get("manager"):
            assert "generated placeholders" in s["notes"]
