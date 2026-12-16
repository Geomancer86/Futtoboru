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


def _pairs():
    held = json.loads((HOLD / "seasons" / "1967" / "squads.json").read_text(encoding="utf-8"))
    people = json.loads((HOLD / "people.json").read_text(encoding="utf-8"))
    return rep.printed_pairs(held, people)


PAIRS = _pairs()


def _squads():
    return {r["club"]: r for r in json.loads((PACK / "seasons" / "1967" / "squads.json").read_text(encoding="utf-8"))}


def test_every_held_club_season_carries_exactly_its_printed_men():
    held = json.loads((HOLD / "seasons" / "1967" / "squads.json").read_text(encoding="utf-8"))
    squads = _squads()
    assert len(held) == 29
    for h in held:
        mine = set(squads[h["club"]]["players"])
        assert {PAIRS.get(m, m) for m in h["players"]} <= mine, h["club"]  # a merged short form stands as its long form (BIG67-01)
        extra = mine - {PAIRS.get(m, m) for m in h["players"]}  # only builder top-ups (generated) to the pack's squad target of 20
        people = {p["id"]: p for p in json.loads((PACK / "people.json").read_text(encoding="utf-8"))}
        # only generated top-ups (the squad target of 20: each merged pair frees a slot)
        assert len(mine) >= 20 and all(people[m].get("generated") for m in extra) and len(extra) <= max(0, 20 - len(set(h["players"]) - set(PAIRS))), h["club"]


def test_printed_men_are_new_records_with_no_join():
    people = {p["id"]: p for p in json.loads((PACK / "people.json").read_text(encoding="utf-8"))}
    held = json.loads((HOLD / "seasons" / "1967" / "squads.json").read_text(encoding="utf-8"))
    for h in held:
        for m in h["players"]:
            if m in PAIRS:
                continue  # the short printed form, merged into its long form (BIG67-01)
            rec = people[m]
            assert rec["notes"].startswith(rep.MARK) and not rec.get("generated"), m
            # ARG67-BIRTHS-APPLY (a63bd1ffc): a researched birth lifts him to unverified (one read) or verified (two)
            want = "placeholder" if "RB3-ARG67-BIRTHS:" not in rec["notes"] else ("verified", "unverified")
            assert rec["id"].endswith("-1967") and rec["confidence"] in (want if isinstance(want, tuple) else (want,)), m


def test_a_second_run_changes_nothing():
    assert all(a == 0 and b == 0 for a, b in rep.replace(write=False).values())


def test_clubs_without_a_line_up_say_their_squad_is_carried():
    held = {h["club"] for h in json.loads((HOLD / "seasons" / "1967" / "squads.json").read_text(encoding="utf-8"))}
    staged = {r["club"]: r for r in json.loads((rep.fill_squad.STAGING / "seasons" / "1967" / "squads.json").read_text(encoding="utf-8"))}
    assert staged["boca-juniors"]["notes"].startswith("RB3-ARG67SQR")
    carried = [c for c in staged if c not in held and rep.CARRIED in staged[c]["notes"]]
    assert len(carried) > 50


def _same_man_twice(pack, season):
    people = {p["id"]: p for p in json.loads((validate.DEFAULT_ROOT / pack / "people.json").read_text(encoding="utf-8"))}
    rows = json.loads((validate.DEFAULT_ROOT / pack / "seasons" / season / "squads.json").read_text(encoding="utf-8"))
    return {r["club"]: rep.printed_pairs([r], [people[m] for m in r["players"] if m in people]) for r in rows}


def test_no_1967_argentine_club_lists_one_man_twice_under_a_short_and_a_long_name():
    for club, pairs in _same_man_twice("season-1967", "1967").items():
        assert not pairs, (club, pairs)


def test_no_1965_argentine_club_lists_one_man_twice_under_a_short_and_a_long_name():
    assert not any(_same_man_twice("season-1965", "1965").values())


def test_river_plates_carrizo_is_one_man_and_the_short_id_is_an_alias():
    aliases = json.loads((PACK / "aliases.json").read_text(encoding="utf-8"))["person"]
    long_id = "amadeo-raul-carrizo-river-plate-buenos-aires-1967"
    assert aliases["amadeo-carrizo-river-plate-buenos-aires-1967"] == long_id
    assert long_id in _squads()["river-plate-buenos-aires"]["players"]
    assert "amadeo-carrizo-river-plate-buenos-aires-1967" not in _squads()["river-plate-buenos-aires"]["players"]
    assert PAIRS["amadeo-carrizo-river-plate-buenos-aires-1967"] == long_id


def test_staged_seasons_after_1967_list_no_man_twice_but_two_men_stay_two():
    """ARG-PAIRS-68"""
    staging = rep.fill_squad.STAGING
    for season in ("1968", "1969", "1970", "1971"):
        assert not rep.merge_staged_forms(staging, write=False, season=season), season
    people = {p["id"] for p in json.loads((staging / "people.json").read_text(encoding="utf-8"))}
    tucuman = {r["club"]: r for r in json.loads((staging / "seasons" / "1970" / "squads.json").read_text(encoding="utf-8"))}[
        "club-atletico-san-martin-tucuman"]["players"]
    for a, b in rep.TWO_MEN.items():  # one line-up prints both: he keeps goal, the other comes on
        assert {a, b} <= set(tucuman) and {a, b} <= people
    yazalde = {r["club"]: r for r in json.loads((staging / "seasons" / "1968" / "squads.json").read_text(encoding="utf-8"))}[
        "club-atletico-independiente"]["players"]
    assert "hector-casimiro-yazalde-club-atletico-independiente-1968" in yazalde
    assert "hector-yazalde-club-atletico-independiente-1968" not in yazalde
