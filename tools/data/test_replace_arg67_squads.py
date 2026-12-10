"""ARG67-08c: the sourced 1967 Primera line-ups replace the carried-forward squads of the season-1967 pack."""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import replace_arg67_squads as rep  # noqa: E402
import validate  # noqa: E402

PACK = validate.DEFAULT_ROOT / "season-1967"
HOLD = rep.fill_squad.STAGING / "incoming" / rep.HOLD


def _squads():
    return {r["club"]: r for r in json.loads((PACK / "seasons" / "1967" / "squads.json").read_text(encoding="utf-8"))}


def test_every_held_club_season_carries_exactly_its_printed_men():
    held = json.loads((HOLD / "seasons" / "1967" / "squads.json").read_text(encoding="utf-8"))
    squads = _squads()
    assert len(held) == 29
    for h in held:
        mine = set(squads[h["club"]]["players"])
        assert set(h["players"]) <= mine, h["club"]
        extra = mine - set(h["players"])  # only builder top-ups (generated) to the pack's squad target of 20
        assert len(mine) >= 20 and len(extra) <= max(0, 20 - len(h["players"])), h["club"]


def test_printed_men_are_new_records_with_no_join():
    people = {p["id"]: p for p in json.loads((PACK / "people.json").read_text(encoding="utf-8"))}
    held = json.loads((HOLD / "seasons" / "1967" / "squads.json").read_text(encoding="utf-8"))
    for h in held:
        for m in h["players"]:
            rec = people[m]
            assert rec["notes"].startswith(rep.MARK) and not rec.get("generated"), m
            assert rec["id"].endswith("-1967") and rec["confidence"] == "placeholder", m


def test_a_second_run_changes_nothing():
    assert all(a == 0 and b == 0 for a, b in rep.replace(write=False).values())


def test_clubs_without_a_line_up_say_their_squad_is_carried():
    held = {h["club"] for h in json.loads((HOLD / "seasons" / "1967" / "squads.json").read_text(encoding="utf-8"))}
    staged = {r["club"]: r for r in json.loads((rep.fill_squad.STAGING / "seasons" / "1967" / "squads.json").read_text(encoding="utf-8"))}
    assert staged["boca-juniors"]["notes"].startswith("RB3-ARG67SQR")
    carried = [c for c in staged if c not in held and rep.CARRIED in staged[c]["notes"]]
    assert len(carried) > 50
