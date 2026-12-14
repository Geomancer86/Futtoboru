"""Tests for the game data (P2-4). Run: python -m pytest tools/data"""
import json
import shutil
import sys
from pathlib import Path

import pytest

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import packcopy  # noqa: E402
import validate  # noqa: E402

ROOT = validate.DEFAULT_ROOT


def test_shipped_data_has_no_errors():
    rep = validate.validate(ROOT)
    assert rep.errors == []


def test_every_person_is_in_a_squad_and_ids_are_unique():
    people = json.loads((ROOT / "core" / "people.json").read_text(encoding="utf-8"))
    squads = json.loads((ROOT / "core" / "seasons" / "1888-89" / "squads.json").read_text(encoding="utf-8"))
    ids = [p["id"] for p in people]
    assert len(ids) == len(set(ids))
    # PACK-89: a league-less Scottish squad may name a man whose record a season pack holds (Hibernian's men of the
    # 1889-90 pack); he is that pack's record, not core's
    in_packs = {p["id"] for f in ROOT.glob("*/people.json") if f.parent.name != "core"
                for p in json.loads(f.read_text(encoding="utf-8"))}
    in_squads = {pid for s in squads for pid in s["players"]} - (in_packs - set(ids))
    # R-03: a real man outside every squad is in a candidate pool (pools.json `people`), and only then
    pools = json.loads((ROOT / "core" / "recruitment" / "pools.json").read_text(encoding="utf-8"))
    in_pools = {p["person"] for r in pools for p in r.get("people", [])}
    assert not in_squads & in_pools
    # REF-02: a real man who only officiated (Marindin, Clegg, C. J. Hughes) is a match official, not a player
    officials = {o["person"] for o in json.loads((ROOT / "core" / "officials.json").read_text(encoding="utf-8"))
                 if o.get("person")}
    # NAT-ARG67 (D88): a man capped for a national side with no club squad in a modelled season is his own record in
    # that side's call-up pool (internationals/capped.json `person`), a pool like pools.json, not a club-squad man
    capped = {c["person"] for c in json.loads((ROOT / "core" / "internationals" / "capped.json").read_text(encoding="utf-8"))
              if c.get("person")}
    assert not in_squads & capped
    assert set(ids) == in_squads | in_pools | officials | capped


@pytest.fixture
def pack(tmp_path):
    dst = tmp_path / "gamedata"
    packcopy.copy_core(ROOT, dst)  # START-89: core only (shipped start-season packs point at core)
    shutil.copytree(ROOT.parent / "mods" / "language", tmp_path / "mods" / "language")
    return dst


def edit(path: Path, fn):
    data = json.loads(path.read_text(encoding="utf-8"))
    fn(data)
    path.write_text(json.dumps(data, ensure_ascii=False), encoding="utf-8")


def errors(root):
    return "\n".join(validate.validate(root).errors)


def test_unknown_field_is_an_error(pack):
    edit(pack / "core" / "clubs.json", lambda d: d[0].update({"fundation": 1880}))
    assert "unknown field `fundation`" in errors(pack)


def test_dangling_reference_is_an_error(pack):
    edit(pack / "core" / "clubs.json", lambda d: d[0].update({"country": "atlantis"}))
    assert "unknown country `atlantis`" in errors(pack)


def test_duplicate_id_is_an_error_ignoring_case(pack):
    def dup(d):
        d.append(dict(d[0], id=d[0]["id"].upper()))
    edit(pack / "core" / "clubs.json", dup)
    assert "duplicate club id" in errors(pack)


def test_bad_id_and_date_are_errors(pack):
    def bad(d):
        d[0]["id"] = "Fred Dewhurst"
        d[1]["born"] = "16-12-1863"
    edit(pack / "core" / "people.json", bad)
    out = errors(pack)
    assert "bad id `Fred Dewhurst`" in out
    assert "expected a date" in out


def test_unlisted_file_is_an_error(pack):
    (pack / "core" / "extra.json").write_text("[]", encoding="utf-8")
    assert "`extra.json` exists but is not listed" in errors(pack)


def test_start_season_must_be_a_pack_season(pack):
    # LOAD-02: the shipped core offers 1888-89 only (D-2 A); a start season outside `seasons` is an error
    manifest = json.loads((ROOT / "core" / "pack.json").read_text(encoding="utf-8"))
    assert manifest["startSeasons"] == ["1888-89"]
    edit(pack / "core" / "pack.json", lambda d: d.update({"startSeasons": ["1888-89", "1889-90"]}))
    assert "start season `1889-90` is not in `seasons`" in errors(pack)


def test_alias_resolves_renamed_id(pack):
    edit(pack / "core" / "clubs.json", lambda d: d[0].update({"id": "preston-north-end-fc"}))
    assert "unknown club `preston-north-end`" in errors(pack)
    edit(pack / "core" / "aliases.json", lambda d: d["club"].update({"preston-north-end": "preston-north-end-fc"}))
    assert errors(pack) == ""


def test_alias_to_live_id_is_an_error(pack):
    edit(pack / "core" / "aliases.json", lambda d: d["club"].update({"stoke": "everton"}))
    assert "alias `stoke` is still a live id" in errors(pack)


# ---------------------------------------------------------------------------------------------- ids.json registry
import assign_ids  # noqa: E402


def registry(root):
    return json.loads((root / "core" / "ids.json").read_text(encoding="utf-8"))


def numbers(root):
    return validate.record_numbers(validate.scan(root))


def test_every_shipped_record_has_a_number():
    assert assign_ids.assign(ROOT, write=False) == []


def test_new_record_gets_the_next_number_and_nothing_else_changes(pack):
    before = registry(pack)
    edit(pack / "core" / "clubs.json", lambda d: d.append(dict(d[0], id="new-club")))
    assert "club `new-club` has no number" in errors(pack)
    added = assign_ids.assign(pack)
    after = registry(pack)
    assert added == [f"core club `new-club` -> {before['next']}"]
    assert after["ids"]["club"]["new-club"] == before["next"]
    assert after["next"] == before["next"] + 1
    for kind, table in before["ids"].items():
        for rid, n in table.items():
            assert after["ids"][kind][rid] == n
    assert errors(pack) == ""


def test_removed_record_keeps_its_number_reserved(pack):
    before = numbers(pack)
    def drop(d):
        d[:] = [p for p in d if p["id"] != "fred-dewhurst-1863"]
    edit(pack / "core" / "people.json", drop)
    edit(pack / "core" / "seasons" / "1888-89" / "squads.json",
         lambda d: [sq.update(players=[p for p in sq["players"] if p != "fred-dewhurst-1863"],
                              positions={k: v for k, v in sq.get("positions", {}).items() if k != "fred-dewhurst-1863"},
                              fanTiers={k: v for k, v in sq.get("fanTiers", {}).items() if k != "fred-dewhurst-1863"},
                              ratings={k: v for k, v in sq.get("ratings", {}).items() if k != "fred-dewhurst-1863"},
                              footballIq={k: v for k, v in sq.get("footballIq", {}).items()
                                          if k != "fred-dewhurst-1863"})
                    for sq in d])
    for lang in ("en", "es"):
        edit(pack / "core" / "text" / lang / "history.json", lambda d: d["person"].pop("fred-dewhurst-1863", None))
    assert "person `fred-dewhurst-1863` (" in errors(pack) and "has no record" in errors(pack)
    edit(pack / "core" / "ids.json", lambda d: d["retired"].setdefault("person", []).append("fred-dewhurst-1863"))
    assert errors(pack) == ""
    after = numbers(pack)
    del before[("person", "fred-dewhurst-1863")]
    assert after == before
    # the number is not handed out again
    edit(pack / "core" / "clubs.json", lambda d: d.append(dict(d[0], id="new-club")))
    assign_ids.assign(pack)
    assert registry(pack)["ids"]["club"]["new-club"] == registry(pack)["next"] - 1
    assert registry(pack)["ids"]["club"]["new-club"] not in before.values()


def test_renamed_record_inherits_the_old_number(pack):
    old = numbers(pack)[("club", "preston-north-end")]
    edit(pack / "core" / "clubs.json", lambda d: d[0].update({"id": "preston-north-end-fc"}))
    edit(pack / "core" / "aliases.json", lambda d: d["club"].update({"preston-north-end": "preston-north-end-fc"}))
    assert errors(pack) == ""
    assert numbers(pack)[("club", "preston-north-end-fc")] == old
    assert assign_ids.assign(pack) == []


def test_duplicate_number_is_an_error(pack):
    def dup(d):
        d["ids"]["club"]["stoke"] = d["ids"]["club"]["preston-north-end"]
    edit(pack / "core" / "ids.json", dup)
    assert "is used twice" in errors(pack)


def test_retired_live_record_and_number_above_next_are_errors(pack):
    def bad(d):
        d["retired"]["club"] = ["stoke"]
        d["ids"]["club"]["everton"] = d["next"] + 5
    edit(pack / "core" / "ids.json", bad)
    out = errors(pack)
    assert "`stoke` is retired but still a live record" in out
    assert "is not below `next`" in out


def test_new_pack_gets_its_own_block_of_numbers(pack):
    (pack / "index.txt").write_text("core\nmod\n", encoding="utf-8")
    (pack / "mod").mkdir()
    (pack / "mod" / "pack.json").write_text(json.dumps({"id": "mod", "name": "A mod", "version": 1, "dataVersion": 1,
                                                        "seasons": [], "files": ["clubs.json"]}), encoding="utf-8")
    (pack / "mod" / "clubs.json").write_text(json.dumps([{"id": "someone.new-club", "name": "New", "country": "england",
                                                         "sources": []}]), encoding="utf-8")
    assert "has no number in mod/ids.json" in errors(pack)
    # ID-SPACE: a shipped pack gets a pack-band block (core alone loaded here: the first free one; PACK-89: not a
    # block whose numbers core keeps for records moved in from a season pack, 800 000 is season-1889-90's)
    (line,) = assign_ids.assign(pack)
    assert line.startswith("mod club `someone.new-club` -> ")
    number = int(line.rsplit(" ", 1)[1])
    assert number % 10_000 == 0 and 200_000 <= number < 900_000, line
    moved = json.loads((pack / "core" / "ids.json").read_text(encoding="utf-8")).get("moved", {})
    assert all(e["number"] // 10_000 != number // 10_000 for t in moved.values() for e in t.values()), line
    assert errors(pack) == ""
    assert "ids.json" in json.loads((pack / "mod" / "pack.json").read_text(encoding="utf-8"))["files"]


# ---------------------------------------------------------------------------------------------- results.json (E-00b)
import importlib.util  # noqa: E402
import results_csv_to_json  # noqa: E402

RESULTS = ("core", "seasons", "1888-89", "results.json")


def test_results_json_matches_the_research_csvs():
    assert (ROOT.joinpath(*RESULTS)).read_text(encoding="utf-8") == results_csv_to_json.dump(
        results_csv_to_json.build("1888-89"))


def test_results_json_gives_the_published_1888_89_table(monkeypatch):
    path = validate.DEFAULT_ROOT.parents[4] / "docs" / "data" / "check_results_1888-89.py"
    spec = importlib.util.spec_from_file_location("check_results", path)
    check = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(check)
    rows = check.read_rows(str(ROOT.joinpath(*RESULTS)))
    assert len(rows) == 132
    monkeypatch.setattr(sys, "argv", ["check_results_1888-89.py"])
    assert check.main() == 0  # default path = the JSON


def test_results_unknown_field_and_bad_club_are_errors(pack):
    def bad(d):
        d[0]["homeGaols"] = 1
        d[1]["away"] = "atlantis-fc"
    edit(pack.joinpath(*RESULTS), bad)
    out = errors(pack)
    assert "unknown field `homeGaols`" in out
    assert "unknown club `atlantis-fc`" in out


def test_result_is_played_or_walkover_and_in_its_own_season(pack):
    def bad(d):
        del d[0]["awayGoals"]                                      # played without a score
        d[1]["walkover"] = "notts-county"                          # walkover by a third club, with goals
        d[2]["edition"] = "fa-cup-1888-89"                         # fine: an edition of this season
        d[3]["edition"] = "football-league-1889-90"                # not an edition at all
    edit(pack.joinpath(*RESULTS), bad)
    out = errors(pack)
    assert "results.json[0]: a played match needs" in out
    assert "results.json[1]: a walkover has no goals" in out
    assert "is neither the home nor the away club" in out
    assert "results.json[2]" not in out
    assert "unknown edition `football-league-1889-90`" in out


# ---------------------------------------------------------------------------------------------- E-01 positions, dribbling
SQUADS = ("core", "seasons", "1888-89", "squads.json")


def test_every_shipped_squad_player_has_a_position_of_the_2_3_5():
    squads = json.loads(ROOT.joinpath(*SQUADS).read_text(encoding="utf-8"))
    for sq in squads:
        assert set(sq["positions"]) == set(sq["players"]), sq["club"]
        lines = [e["position"] for e in sq["positions"].values()]
        # every squad can field a 2-3-5: a keeper, two backs, three halves, each forward slot
        for slot, need in {"goalkeeper": 1, "full-back": 2, "half-back": 3, "right-wing": 1, "inside-right": 1,
                           "centre-forward": 1, "inside-left": 1, "left-wing": 1}.items():
            assert lines.count(slot) >= need, (sq["club"], slot)
    assert "no position" not in "\n".join(validate.validate(ROOT).warnings)


def test_position_and_dribbling_typos_are_errors(pack):
    def bad(d):
        first = d[0]["players"][0]
        d[0]["positions"][first] = {"position": "wizard", "source": "players-1888-89", "foot": "left"}
        d[0]["positions"]["someone-else-1860"] = {"position": "goalkeeper", "source": "guess"}
        d[0]["dribbling"] = {first: {"value": 30, "source": ""}}
    edit(pack.joinpath(*SQUADS), bad)
    out = errors(pack)
    assert "expected one of" in out and "wizard" in out
    assert "unknown field `foot`" in out
    assert "guess" in out
    assert "`someone-else-1860` is not a player of this squad" in out
    assert "value 30 is outside 3-23" in out
    assert "empty source" in out


def test_football_iq_rows_are_checked(pack):
    """FUT-03 IQ-03: a squad's footballIq row is on the attribute scale, sourced, with a confidence."""
    shipped = json.loads(ROOT.joinpath(*SQUADS).read_text(encoding="utf-8"))
    rows = [(sq["club"], pid, x) for sq in shipped for pid, x in sq.get("footballIq", {}).items()]
    assert rows and all(x["confidence"] == "placeholder" and x["source"].strip() for _, _, x in rows)

    def bad(d):
        first = d[0]["players"][0]
        d[0]["footballIq"] = {first: {"value": 24, "source": "", "confidence": "guess"},
                              "someone-else-1860": {"value": 12, "source": "x", "confidence": "placeholder"}}
    edit(pack.joinpath(*SQUADS), bad)
    out = errors(pack)
    assert "footballIq" in out and "value 24 is outside 3-23" in out
    assert "empty source" in out
    assert "guess" in out
    assert "`someone-else-1860` is not a player of this squad" in out


def test_player_without_position_is_a_warning(pack):
    def drop(d):
        d[0]["positions"].pop(d[0]["players"][0])
    edit(pack.joinpath(*SQUADS), drop)
    rep = validate.validate(pack)
    assert rep.errors == []
    assert any("no position" in w for w in rep.warnings)


# ---------------------------------------------------------------------------------------------- RAT-01 ratings
def test_shipped_ratings_are_sourced_and_cover_the_league_clubs():
    squads = {s["club"]: s for s in json.loads(ROOT.joinpath(*SQUADS).read_text(encoding="utf-8"))}
    league = ["preston-north-end", "aston-villa", "wolverhampton-wanderers", "blackburn-rovers", "bolton-wanderers",
              "west-bromwich-albion", "accrington", "everton", "burnley", "derby-county", "notts-county", "stoke"]
    for club in league:
        r = squads[club]["ratings"]
        assert set(r) <= set(squads[club]["players"]), club
        assert len(r) >= 0.65 * len(squads[club]["players"]), club
        for pid, x in r.items():
            assert 1 <= x["tier"] <= 5 and x["source"].strip(), (club, pid)
            assert set(x["roles"]) <= validate.RATING_ROLES, (club, pid)
    # Preston, the first club: every man has a sourced rating
    assert set(squads["preston-north-end"]["ratings"]) == set(squads["preston-north-end"]["players"])


def test_rating_roles_match_the_java_table():
    java = (ROOT.parents[1] / "java" / "com" / "rndmodgames" / "futtoboru" / "system" / "generators"
            / "RatingProfile.java").read_text(encoding="utf-8")
    import re
    assert set(re.findall(r'ROLES\.put\("([a-z-]+)"', java)) == validate.RATING_ROLES


def test_rating_typos_are_errors(pack):
    def bad(d):
        first, second = d[0]["players"][0], d[0]["players"][1]
        d[0]["ratings"] = {first: {"tier": 7, "roles": ["striker"], "source": " "},
                           second: {"tier": 3, "roles": [], "source": "x", "foot": "left"},
                           "someone-else-1860": {"tier": 2, "roles": [], "source": "x"}}
    edit(pack.joinpath(*SQUADS), bad)
    out = errors(pack)
    assert "tier 7 is outside 1-5" in out
    assert "empty source" in out
    assert "striker" in out
    assert "unknown field `foot`" in out
    assert "`someone-else-1860` is not a player of this squad" in out


def test_rating_from_evidence_r_and_confidence(pack):
    """RAT-E4 (D62): an entry may carry a continuous R (0-1) and confidence (0-1) instead of, or beside, a tier."""
    def mixed(d):
        p = d[0]["players"]
        d[0]["ratings"] = {p[0]: {"R": 0.62, "confidence": 0.8, "roles": [], "source": "R-702"},
                           p[1]: {"tier": 4, "R": 0.3, "confidence": 1, "roles": [], "source": "hand"},
                           p[2]: {"tier": 2, "roles": [], "source": "hand"}}
    edit(pack.joinpath(*SQUADS), mixed)
    assert "ratings" not in errors(pack)

    def bad(d):
        p = d[0]["players"]
        d[0]["ratings"] = {p[0]: {"R": 1.2, "confidence": -0.1, "roles": [], "source": "R-702"},
                           p[1]: {"roles": [], "source": "x"},
                           p[2]: {"R": "high", "roles": [], "source": "x"}}
    edit(pack.joinpath(*SQUADS), bad)
    out = errors(pack)
    assert "R 1.2 is outside 0-1" in out
    assert "confidence -0.1 is outside 0-1" in out
    assert "a rating needs a tier or an R" in out
    assert ".R: expected a number" in out


# ---------------------------------------------------------------------------------------------- G-04 contract bands
CONTRACTS = ("core", "seasons", "1888-89", "contracts.json")


def test_shipped_contract_bands_cover_every_standing_and_keep_the_sourced_1888_wages():
    bands = {b["standing"]: b for b in json.loads(ROOT.joinpath(*CONTRACTS).read_text(encoding="utf-8"))}
    assert set(bands) == {"league", "other", "amateur"}
    league = bands["league"]
    # Holt's 1888 terms (45s a week in the season, 20s in the summer) sit inside the League band
    assert league["seasonWageMin"] <= 45 <= league["seasonWageMax"]
    assert league["summerWageMin"] <= 20 <= league["summerWageMax"]
    assert bands["amateur"]["professionalShare"] == 0 and bands["amateur"]["clubs"]


def test_contract_band_typos_and_bad_ranges_are_errors(pack):
    def bad(d):
        d[0]["weeklyWage"] = 45
        d[0]["professionalShare"] = 1.5
        d[0]["seasonWageMin"] = 60
        d[1]["minimumSquad"] = 9
        d[1]["clubs"] = ["preston-north-end"]
        d[2]["clubs"].append("atlantis-fc")
        d.append(dict(d[0]))
    edit(pack.joinpath(*CONTRACTS), bad)
    out = errors(pack)
    assert "unknown field `weeklyWage`" in out
    assert "`professionalShare` 1.5 is outside 0-1" in out
    assert "`seasonWageMin` 60 is above `seasonWageMax` 50" in out
    assert "`minimumSquad` 9 cannot field eleven" in out
    assert "only the `amateur` band lists clubs" in out
    assert "unknown club `atlantis-fc`" in out
    assert "standing `league` has 2 bands" in out


def test_a_wage_maximum_may_be_none_but_not_any_other_word(pack):
    """WAGE-NOCAP: "none" (no maximum at all) is a value of its own; the order check skips it"""
    edit(pack.joinpath(*CONTRACTS), lambda d: d[0].update(seasonWageMax="none", summerWageMax="none"))
    assert "seasonWageMax" not in errors(pack)
    edit(pack.joinpath(*CONTRACTS), lambda d: d[0].update(seasonWageMax="unlimited"))
    assert "`seasonWageMax`: expected a number or \"none\"" in errors(pack) or "expected a number or" in errors(pack)


# ---------------------------------------------------------------------------------------------- G-12a club economy
ECONOMY = ("core", "seasons", "1888-89", "economy.json")


def test_shipped_economy_covers_every_standing_with_the_sourced_league_admission():
    rows = {e["standing"]: e for e in json.loads(ROOT.joinpath(*ECONOMY).read_text(encoding="utf-8"))}
    assert set(rows) == {"league", "other", "amateur"}
    # Burnley charged 4d in 1888-89, Bolton 3d and 6d (docs/data/history/GROUNDS_1888-89.md)
    assert 3 <= rows["league"]["leagueAdmissionPence"] <= 6
    assert rows["amateur"]["overheads"] < rows["other"]["overheads"] < rows["league"]["overheads"]


def test_economy_typos_and_bad_values_are_errors(pack):
    def bad(d):
        d[0]["gatePence"] = 4
        d[0]["friendlyCrowd"] = 1.5
        d[1]["subscriptions"] = -5
        d.append(dict(d[0]))
    edit(pack.joinpath(*ECONOMY), bad)
    out = errors(pack)
    assert "unknown field `gatePence`" in out
    assert "`friendlyCrowd` 1.5 is outside 0-1" in out
    assert "`subscriptions` -5 is negative" in out
    assert "standing `league` has 2 economies" in out
# ---- H-06: era events -------------------------------------------------------------------------------------------

def era(pack_root, name):
    return pack_root / "core" / "era" / name


def first_event(d, **fields):
    d[0].update(fields)


def test_era_files_are_shipped_and_counted():
    events = json.loads((ROOT / "core" / "era" / "events.json").read_text(encoding="utf-8"))
    base = json.loads((ROOT / "core" / "era" / "baseline.json").read_text(encoding="utf-8"))
    assert len(events) >= 30
    assert sum(len(g) for g in base["parameters"].values()) >= 40
    assert [e["effective"] for e in events] == sorted(e["effective"] for e in events)


def test_era_event_unknown_field_and_bad_enum(pack):
    edit(era(pack, "events.json"), lambda d: first_event(d, colour="red", kind="law"))
    e = errors(pack)
    assert "unknown field `colour`" in e
    assert "kind" in e and "one of" in e


def test_era_effect_param_must_exist_in_baseline(pack):
    edit(era(pack, "events.json"),
         lambda d: d[1]["effects"].append({"param": "rules.penaltyKik", "op": "set", "value": True}))
    assert "unknown parameter `rules.penaltyKik`" in errors(pack)


def event(d, eid):
    return next(e for e in d if e["id"] == eid)


def test_era_effect_value_type_and_op(pack):
    edit(era(pack, "events.json"),
         lambda d: event(d, "ifab-1889-ball-weight")["effects"].extend([{"param": "rules.penaltyKick", "op": "set", "value": 3},
                                           {"param": "rules.officials", "op": "scale", "value": 2},
                                           {"param": "ball.massMinG", "op": "mul", "value": 2}]))
    e = errors(pack)
    assert "does not match the type of `rules.penaltyKick`" in e
    assert "`scale` needs a numeric parameter" in e
    assert "effects[4].op: expected one of" in e


def test_era_adoption_needs_number_and_seasons(pack):
    edit(era(pack, "events.json"),
         lambda d: d[1]["effects"].extend([{"param": "rules.goalNets", "op": "set", "value": True, "adoption": {"seasons": 3}},
                                           {"param": "kit.shinPadShare", "op": "set", "value": 1, "adoption": {"seasons": 0}},
                                           {"param": "kit.shinPadShare", "op": "set", "value": 1, "adoption": {}}]))
    e = errors(pack)
    assert "`adoption` needs a numeric parameter" in e
    assert "`seasons` must be at least 1" in e
    assert "missing field `seasons`" in e


def test_era_dates_are_checked(pack):
    edit(era(pack, "events.json"), lambda d: first_event(d, announced="1889-02-30", effective="1888-01-01"))
    assert "must be a calendar date" in errors(pack)
    edit(era(pack, "events.json"), lambda d: first_event(d, announced="1889-06-03", effective="1889-01-01"))
    assert "is before announced" in errors(pack)


def test_era_duplicate_id_and_unknown_requires(pack):
    edit(era(pack, "events.json"), lambda d: (d[1].update({"id": d[0]["id"]}), d[0].update({"requires": ["nope"]})))
    e = errors(pack)
    assert "duplicate event id" in e
    assert "requires unknown event `nope`" in e


def test_era_requires_must_not_take_effect_later(pack):
    def f(d):
        d[0]["requires"] = [d[-1]["id"]]
    edit(era(pack, "events.json"), f)
    assert "which takes effect later" in errors(pack)


def test_era_message_key_must_match_id_and_exist_in_every_bundle(pack):
    edit(era(pack, "events.json"), lambda d: d[1]["message"].update({"key": "era.other"}))
    assert "must be `era." in errors(pack)
    lang = pack.parent / "mods" / "language" / "BaseBundle_sp_la.properties"
    text = lang.read_text(encoding="utf-8")
    lang.write_text("".join(l for l in text.splitlines(True) if not l.startswith("era.ifab-1925-offside-two.body=")),
                    encoding="utf-8")
    e = errors(pack)
    assert "`era.ifab-1925-offside-two.body` missing or empty in BaseBundle_sp_la.properties" in e


def test_era_message_placeholders_need_args(pack):
    lang = pack.parent / "mods" / "language" / "BaseBundle_en_us.properties"
    text = lang.read_text(encoding="utf-8")
    lang.write_text(text.replace("era.ifab-1925-offside-two.body=", "era.ifab-1925-offside-two.body=From {0}, ", 1),
                    encoding="utf-8")
    assert "`era.ifab-1925-offside-two.body` in BaseBundle_en_us.properties uses {0} but the event gives 0 args"         in errors(pack)
    edit(era(pack, "events.json"), lambda d: event(d, "ifab-1925-offside-two")["message"].update({"args": ["1925"]}))
    assert "uses {0}" not in errors(pack)


def test_era_scope_refs_and_sources(pack):
    edit(era(pack, "events.json"), lambda d: first_event(d, scope={"competitions": ["no-such-cup"]}, sources=["not a link"]))
    e = errors(pack)
    assert "unknown competition `no-such-cup`" in e
    assert "expected an http(s) link" in e


def test_era_baseline_is_strict(pack):
    edit(era(pack, "baseline.json"), lambda d: (d["parameters"]["rules"].update({"bad": [1]}), d.update({"x": 1}),
                                               d["parameters"].update({"pitch": {"a": 1}})))
    e = errors(pack)
    assert "unknown field `x`" in e
    assert "unknown parameter group `pitch`" in e
    assert "value must be a number, true/false or text" in e


ER65_02_BASELINE = {"rules.substitutesNamed": 0, "rules.substituteReason": "NONE", "ball.white": False,
                    "kit.substituteNumber": 0, "league.floodlitMatches": False, "league.transferDeadline": "",
                    "league.loansPerSeason": 0, "league.titleTie": "TIEBREAK", "league.relegation": "PLACES",
                    "league.averageSeasons": 0, "league.foreignOnField": 0}


def test_er65_02_parameters_hold_their_1888_values():
    base = json.loads((ROOT / "core" / "era" / "baseline.json").read_text(encoding="utf-8"))
    for name, value in ER65_02_BASELINE.items():
        group, key = name.split(".")
        assert base["parameters"][group][key] == value, name
        assert key in base["description"], f"{name} is described"
    assert base["parameters"]["rules"]["maxSubstitutes"] == 0
    assert base["parameters"]["league"]["pointsWin"] == 2
    assert base["parameters"]["league"]["tieBreak"] == "GOAL_AVERAGE"


def test_er65_02_value_problem_words_counts_and_deadline():
    vp = validate.era_value_problem
    assert vp("rules.substituteReason", "GOALKEEPER_INJURY") is None
    assert "is not one of" in vp("rules.substituteReason", "TACTICAL")
    assert vp("league.relegation", "AVERAGES") is None and vp("league.relegation", "NONE") is None
    assert "is not one of" in vp("league.relegation", "PROMEDIOS")
    assert "is not one of" in vp("league.titleTie", "COIN")
    assert vp("league.tieBreak", "GOAL_DIFFERENCE") is None
    assert "is not one of" in vp("league.tieBreak", "GOAL_QUOTIENT")
    assert "whole number from 0 to 11" in vp("rules.maxSubstitutes", 1.5)
    assert "whole number from 0 to 11" in vp("league.foreignOnField", -1)
    assert "whole number from 1 to 5" in vp("league.pointsWin", 0)
    assert vp("league.pointsWin", 3) is None
    assert vp("league.transferDeadline", "") is None and vp("league.transferDeadline", "03-17") is None
    assert "MM-DD" in vp("league.transferDeadline", "17 March")
    assert "MM-DD" in vp("league.transferDeadline", "13-01")
    assert vp("rules.minutes", 90) is None  # unlisted: type only


def test_er65_02_baseline_problems_taken_together():
    bp = validate.era_baseline_problems
    ok = {"rules.maxSubstitutes": 1, "rules.substitutesNamed": 1, "league.relegation": "AVERAGES",
          "league.averageSeasons": 3, "league.pointsWin": 2, "league.pointsDraw": 1}
    assert bp(ok) == []
    assert any("more than `rules.substitutesNamed`" in p for p in bp({**ok, "rules.substitutesNamed": 0}))
    assert any("averageSeasons" in p for p in bp({**ok, "league.averageSeasons": 0}))
    assert any("averageSeasons" in p for p in bp({**ok, "league.relegation": "PLACES"}))
    assert any("pointsDraw" in p for p in bp({**ok, "league.pointsDraw": 2}))


def test_data_darkparams_baseline_checks():
    bp = validate.era_baseline_problems
    ok = {"rules.darkStartElevation": -6, "rules.darkFullElevation": -11, "rules.darkMaxHazard": 0.05,
          "rules.darkKickOffHour": 15, "rules.kickOffCut1": 0.01, "rules.kickOffCut2": 0.1, "rules.kickOffCut3": 0.25,
          "rules.kickOffCut4": 0.6, "rules.kickOffEarliest": 840, "rules.kickOffLatest": 930}
    assert bp(ok) == []
    assert any("darkFullElevation" in p for p in bp({**ok, "rules.darkFullElevation": -5}))
    assert any("darkMaxHazard" in p for p in bp({**ok, "rules.darkMaxHazard": 2}))
    assert any("kickOffCut" in p for p in bp({**ok, "rules.kickOffCut2": 0.5}))
    assert any("kickOffLatest" in p for p in bp({**ok, "rules.kickOffEarliest": 960}))
    assert any("darkKickOffHour" in p for p in bp({**ok, "rules.darkKickOffHour": 18}))
    assert validate.era_value_problem("rules.kickOffAiMaxBand", 6)
    assert validate.era_value_problem("rules.darkMaxVoids", 1.5)


def test_eng_fogstop_baseline_checks():
    bp = validate.era_baseline_problems
    ok = {"rules.fogThickenChance": 0.15, "rules.fogThickenMax": 0.8, "rules.fogGoalDistanceM": 55,
          "rules.fogFullVisibilityM": 25, "rules.fogMaxHazard": 0.1}
    assert bp(ok) == []
    assert any("fogThickenChance" in p for p in bp({**ok, "rules.fogThickenChance": 1.5}))
    assert any("fogMaxHazard" in p for p in bp({**ok, "rules.fogMaxHazard": -0.1}))
    assert any("fogThickenMax" in p for p in bp({**ok, "rules.fogThickenMax": -1}))
    assert any("fogFullVisibilityM" in p for p in bp({**ok, "rules.fogFullVisibilityM": 60}))
    assert validate.era_value_problem("rules.fogMonthFirst", 13)
    assert validate.era_value_problem("rules.fogMonthLast", 0.5)
    assert validate.era_value_problem("rules.fogThickenMinutes", 0)


def test_er65_02_bad_baseline_value_and_bad_set_effect_are_errors(pack):
    edit(era(pack, "baseline.json"), lambda d: (d["parameters"]["rules"].update({"substituteReason": "TACTICAL",
                                                                                 "maxSubstitutes": 2}),
                                               d["parameters"]["league"].update({"transferDeadline": "March"})))
    edit(era(pack, "events.json"),
         lambda d: event(d, "ifab-1889-ball-weight")["effects"].extend([
             {"param": "league.relegation", "op": "set", "value": "PROMEDIOS"},
             {"param": "league.loansPerSeason", "op": "set", "value": 2.5}]))
    e = errors(pack)
    assert "`rules.substituteReason` `TACTICAL` is not one of" in e
    assert "`league.transferDeadline` `March` must be empty" in e
    assert "`rules.maxSubstitutes` 2 is more than `rules.substitutesNamed` 0" in e
    assert "`league.relegation` `PROMEDIOS` is not one of" in e
    assert "`league.loansPerSeason` 2.5 must be a whole number" in e


def test_every_baseline_parameter_is_used_or_documented_in_a_group():
    base = json.loads((ROOT / "core" / "era" / "baseline.json").read_text(encoding="utf-8"))
    assert set(base["parameters"]) == {"rules", "ball", "kit", "league", "tie"}  # ER66-09: tie.decider
# ---------------------------------------------------------------------------------------------- history data (H-05)
TEXT_EN = ("core", "text", "en", "history.json")
SQUADS = ("core", "seasons", "1888-89", "squads.json")


def add_lang(pack, lang="es", club_keys=("stoke",)):
    src = json.loads((pack / "core" / "text" / "en" / "history.json").read_text(encoding="utf-8"))
    out = {"club": {k: src["club"][k] for k in club_keys if k in src["club"]}, "person": {}}
    # the shipped pack may already hold this language: start from a clean slate
    shutil.rmtree(pack / "core" / "text" / lang, ignore_errors=True)
    (pack / "core" / "text" / lang).mkdir(parents=True)
    (pack / "core" / "text" / lang / "history.json").write_text(json.dumps(out), encoding="utf-8")
    edit(pack / "core" / "pack.json", lambda d: d["files"].remove(f"text/{lang}/history.json")
         if f"text/{lang}/history.json" in d["files"] else None)
    edit(pack / "core" / "pack.json", lambda d: d["files"].append(f"text/{lang}/history.json"))
    return out


def test_shipped_history_covers_the_league_clubs_and_tiers():
    text = json.loads(ROOT.joinpath(*TEXT_EN).read_text(encoding="utf-8"))
    league = ["preston-north-end", "aston-villa", "wolverhampton-wanderers", "blackburn-rovers", "bolton-wanderers",
              "west-bromwich-albion", "accrington", "everton", "burnley", "derby-county", "notts-county", "stoke"]
    clubs = {c["id"]: c for c in json.loads((ROOT / "core" / "clubs.json").read_text(encoding="utf-8"))}
    squads = {s["club"]: s for s in json.loads(ROOT.joinpath(*SQUADS).read_text(encoding="utf-8"))}
    for cid in league:
        assert text["club"][cid]["hook"] and text["club"][cid]["history"] and "1888-89" in text["club"][cid]["seasons"]
        assert "origin" in clubs[cid]
        assert squads[cid]["fanTiers"], cid
    assert squads["aston-villa"]["fanTiers"]["archie-hunter-1859"] == 5


def test_history_text_key_must_resolve(pack):
    edit(pack / "core" / "text" / "en" / "history.json", lambda d: d["club"].update({"atlantis-fc": d["club"]["stoke"]}))
    assert "unknown club `atlantis-fc`" in errors(pack)


def test_history_text_follows_aliases(pack):
    edit(pack / "core" / "clubs.json", lambda d: [c.update({"id": "stoke-fc"}) for c in d if c["id"] == "stoke"])
    edit(pack / "core" / "aliases.json", lambda d: d["club"].update({"stoke": "stoke-fc"}))
    out = errors(pack)
    assert "unknown club" not in out and "history.json" not in out


def test_history_entry_needs_sources_and_has_no_unknown_fields(pack):
    def bad(d):
        d["club"]["stoke"]["sources"] = []
        d["club"]["everton"]["motto"] = "x"
        d["person"]["john-goodall-1863"]["sources"] = ["not a link"]
        del d["club"]["burnley"]["hook"]
    edit(pack / "core" / "text" / "en" / "history.json", bad)
    out = errors(pack)
    assert "club.stoke.sources: empty" in out
    assert "unknown field `motto`" in out
    assert "is not a link" in out
    assert "missing field `hook`" in out


def test_history_season_key_must_be_a_season(pack):
    edit(pack / "core" / "text" / "en" / "history.json", lambda d: d["club"]["stoke"]["seasons"].update({"1066-67": "x"}))
    assert "unknown season `1066-67`" in errors(pack)


def test_translation_may_only_hold_keys_of_en(pack):
    add_lang(pack, "fr", ("stoke",))  # Spanish ships complete (G-10), so a partial French file
    rep = validate.validate(pack)
    assert rep.errors == [] and any("not translated" in w for w in rep.warnings)
    edit(pack / "core" / "text" / "fr" / "history.json", lambda d: d["club"].update({"everton-9": d["club"]["stoke"]}))
    assert "unknown club `everton-9`" in errors(pack)
    # a key that resolves but has no English entry is an orphan
    edit(pack / "core" / "text" / "fr" / "history.json",
         lambda d: (d["club"].pop("everton-9"), d["club"].update({"swifts": d["club"]["stoke"]})))
    edit(pack / "core" / "text" / "en" / "history.json", lambda d: d["club"].pop("swifts", None))
    assert "`swifts` has no entry in text/en (orphan translation)" in errors(pack)


def test_language_code(pack):
    add_lang(pack, "english", ())
    assert "is not a language code" in errors(pack)


def test_fan_tier_rules(pack):
    def bad(d):
        sq = d[0]
        sq["fanTiers"]["john-goodall-1863"] = 6
        sq["fanTiers"]["archie-hunter-1859"] = 3      # a Villa player, not in Preston's squad
    edit(pack / "core" / "seasons" / "1888-89" / "squads.json", bad)
    out = errors(pack)
    assert "tier must be a whole number 0-5" in out
    assert "`archie-hunter-1859` is not a player of this squad" in out


def test_fan_tier_must_be_a_known_person(pack):
    edit(pack / "core" / "seasons" / "1888-89" / "squads.json",
         lambda d: d[0]["fanTiers"].update({"nobody-1900": 1}))
    assert "unknown person `nobody-1900`" in errors(pack)


def test_nickname_needs_sources_and_a_forward_period(pack):
    def bad(d):
        d[0]["nicknames"] = [{"name": "The Invincibles", "from": 1890, "to": 1883, "sources": []},
                             {"name": "", "sources": ["https://example.org"], "colour": 1}]
        d[0]["origin"] = "pub"
    edit(pack / "core" / "clubs.json", bad)
    out = errors(pack)
    assert "nicknames[0].sources: empty" in out
    assert "`from` 1890 is after `to` 1883" in out
    assert "unknown field `colour`" in out
    assert ".name: empty" in out
    assert "origin" in out and "one of" in out


def test_person_nicknames_and_known_as(pack):
    def add(d):
        d[0]["nicknames"] = [{"name": "Dewy", "period": True, "sources": ["https://example.org/x"]}]
        d[0]["knownAs"] = "Freddie Dewhurst"
    edit(pack / "core" / "people.json", add)
    assert errors(pack) == ""


def test_rivals_resolve_and_one_sided_rivalry_is_a_warning(pack):
    edit(pack / "core" / "clubs.json", lambda d: [c.update({"rivals": []}) for c in d if c["id"] == "blackburn-rovers"])
    edit(pack / "core" / "clubs.json", lambda d: d[0].update({"rivals": ["stoke"]}))
    rep = validate.validate(pack)
    assert rep.errors == [] and any("does not list `preston-north-end` back" in w for w in rep.warnings)
    edit(pack / "core" / "clubs.json", lambda d: d[0].update({"rivals": ["preston-north-end", "atlantis"]}))
    out = errors(pack)
    assert "unknown club `atlantis`" in out and "not its own rival" in out


def test_name_history_needs_from_and_sources(pack):
    edit(pack / "core" / "clubs.json", lambda d: d[0].update({"nameHistory": [{"name": "North End"}]}))
    out = errors(pack)
    assert "missing field `from`" in out and "missing field `sources`" in out
# ---------------------------------------------------------------------------------------------- R-02, R-11a
REC = ("core", "recruitment")


def test_shipped_recruitment_and_language_data_is_sourced():
    for f, field in (("rules.json", "rule"), ("wages.json", "type"), ("origins.json", "nudges")):
        rows = json.loads(ROOT.joinpath(*REC, f).read_text(encoding="utf-8"))
        assert rows and all(field in r for r in rows), f
    rules = {r["rule"] for r in json.loads(ROOT.joinpath(*REC, "rules.json").read_text(encoding="utf-8"))}
    # the dated rules of the brief: 1885 registration + residence, 1888 consent, 1890 wait, 1893 retain, 1901 cap
    assert {"registration", "residence", "second-registration-consent", "registration-wait", "retain-and-transfer",
            "max-wage"} <= rules
    rates = json.loads((ROOT / "core" / "language_rates.json").read_text(encoding="utf-8"))
    assert all(r["sources"] or r["confidence"] in validate.UNSOURCED_OK for r in rates)


def test_rule_needs_its_value_and_a_source(pack):
    def bad(d):
        d[0]["sources"] = []
        d[0]["rule"] = "registration-wait"
        d[1]["until"] = "1880"
        d.append({"id": "made-up", "rule": "bribery", "from": "1888", "body": "fa", "appliesTo": "all",
                  "confidence": "high", "sources": ["x"]})
    edit(pack.joinpath(*REC, "rules.json"), bad)
    out = errors(pack)
    assert "no source" in out
    assert "a `registration-wait` rule needs `days`" in out
    assert "`until` 1880 is before `from`" in out
    assert "bribery" in out


def test_wage_band_and_example_checks(pack):
    def bad(d):
        d[0].pop("weeklyPence")
        band = next(r for r in d if r["type"] == "band")
        band["minWeeklyPence"], band["maxWeeklyPence"] = 600, 300
        d[1]["club"] = "real-madrid"
    edit(pack.joinpath(*REC, "wages.json"), bad)
    out = errors(pack)
    assert "an `example` needs `weeklyPence`" in out
    assert "minWeeklyPence 600 is above maxWeeklyPence 300" in out
    assert "unknown club `real-madrid`" in out


def test_origin_nudges_are_small_and_refs_resolve(pack):
    def bad(d):
        d[0]["nudges"]["strength"] = 5
        d[0]["literacyShift"] = 2
        d[0]["sourceKinds"].append("academy")
        d[0]["occupations"].append("astronaut")
    edit(pack.joinpath(*REC, "origins.json"), bad)
    out = errors(pack)
    assert "a nudge is a whole number from -2 to 2" in out
    assert "literacyShift" in out
    assert "`academy` is not one of" in out
    assert "unknown occupation `astronaut`" in out


def test_new_records_need_numbers(pack):
    edit(pack.joinpath(*REC, "origin_clubs.json"),
         lambda d: d.append(dict(d[0], id="st-marys-junior", name="St Mary's")))
    assert "origin-club `st-marys-junior` has no number" in errors(pack)


def test_area_weights_add_up_per_country(pack):
    edit(pack / "core" / "areas.json", lambda d: d[0].update({"weight": 0.5}))
    assert "the area weights of `england` add up to" in errors(pack)


def test_rate_rows_are_consistent_and_never_overlap(pack):
    def bad(d):
        glam = next(r for r in d if r.get("area") == "glamorgan")
        glam["only"] = {"welsh": 0.9, "irish": 0.1}
        glam["speaks"]["english"] = 1.0
        d.append({"countries": ["england"], "bornFrom": 1860, "bornUntil": 1862, "signsMen": 0.9,
                  "readWriteIfSigns": [0.5, 0.5], "parentsBorn": {"atlantis": 0.1},
                  "confidence": "high", "sources": ["x"]})
        d.append({"area": "glamorgan", "countries": ["wales"], "bornFrom": 1900, "bornUntil": 1890,
                  "confidence": "estimate", "sources": []})
    edit(pack / "core" / "language_rates.json", bad)
    out = errors(pack)
    assert "0.9 speak only it but 0.495 speak it" in out
    assert "a language in `only` must be in `speaks`" in out
    assert "English is the default language" in out
    assert "`signsMen` for country england overlaps" in out
    assert "readWriteIfSigns" in out
    assert "unknown country `atlantis`" in out
    assert "an `area` or `countries`, not both" in out
    assert "bornFrom 1900 is after bornUntil 1890" in out
    assert "no rate" in out


def test_rates_need_a_default_row(pack):
    edit(pack / "core" / "language_rates.json",
         lambda d: d.remove(next(r for r in d if "area" not in r and "countries" not in r)))
    assert "no default row" in errors(pack)


# ---- P2-14: the season calendar and the cup's neutral grounds (season.json) -------------------------------------
SEASON = ("core", "seasons", "1888-89", "season.json")


def fa_cup(d):
    return next(e for e in d["editions"] if e["competition"] == "fa-cup")


def test_shipped_calendar_and_neutral_grounds():
    season = json.loads(ROOT.joinpath(*SEASON).read_text(encoding="utf-8"))
    cal = season["calendar"]
    assert cal["league"]["opens"]["onOrAfter"] == "09-08" and cal["league"]["opens"]["weekday"] == "saturday"
    cup = cal["cups"][0]
    assert cup["competition"] == "fa-cup" and cup["laterDraws"] == "open-draw"
    assert cup["opens"]["onOrAfter"][:2] == "10", "the cup opens with the autumn qualifying rounds, not in May"
    assert cup["firstDraw"]["onOrAfter"][:2] == "01" and cup["firstDraw"]["confidence"] == "placeholder"
    neutral = fa_cup(season)["neutralVenues"]
    assert {r["round"]: r["grounds"] for r in neutral["rounds"]}["final"] == ["kennington-oval"]
    assert neutral["gate"] == "association"


def test_calendar_typos_are_errors(pack):
    def bad(d):
        cal = d["calendar"]
        cal["league"]["opens"]["weekday"] = "caturday"
        cal["league"]["closes"]["onOrAfter"] = "04-01"  # both anchors
        cal["league"]["noMatchOn"] = ["12-32"]
        cup = cal["cups"][0]
        cup["firstDraw"].pop("onOrAfter")  # no anchor
        cup["laterDraws"] = "lottery"
        cup["daysBetweenRounds"] = 0
        cup["kickOff"] = "15:00"
        cal["cups"].append(dict(cup))  # a second fa-cup calendar
    edit(pack.joinpath(*SEASON), bad)
    out = errors(pack)
    assert "caturday" in out
    assert out.count("exactly one of `onOrAfter` / `onOrBefore`") >= 2
    assert "12-32" in out
    assert "lottery" in out
    assert "daysBetweenRounds: 0 is outside 1-60" in out
    assert "unknown field `kickOff`" in out
    assert "`fa-cup` has 2 calendars" in out


def test_neutral_grounds_typos_are_errors(pack):
    def bad(d):
        neutral = fa_cup(d)["neutralVenues"]
        neutral["rounds"][0]["grounds"] = ["no-such-ground"]
        neutral["rounds"][1]["round"] = "semi-final"  # listed twice
        neutral["gate"] = "visitors"
        neutral["rounds"].append({"round": "final", "grounds": [], "confidence": "unverified"})
    edit(pack.joinpath(*SEASON), bad)
    out = errors(pack)
    assert "unknown ground `no-such-ground`" in out
    assert "`semi-final` listed 2 times" in out
    assert "visitors" in out
    assert "needs at least one ground" in out


def test_a_season_without_calendar_is_valid(pack):
    def drop(d):
        d.pop("calendar")
        fa_cup(d).pop("neutralVenues")
    edit(pack.joinpath(*SEASON), drop)
    assert errors(pack) == ""


# G-02 injuries (DATA_MODEL.md "Injuries")
def test_shipped_injuries_have_the_three_kinds():
    rep = validate.validate(ROOT)
    assert rep.errors == []
    data = json.loads((ROOT / "core" / "injuries.json").read_text(encoding="utf-8"))
    assert sorted(r["kind"] for r in data) == ["carried-off", "knock", "passenger"]


def test_injury_typos_are_errors(pack):
    def bad(d):
        d[0]["minDays"], d[0]["maxDays"] = 9, 3
        d[1]["chancePerMatch"] = 1.5
        d[2]["kind"] = "knock"
        d[2]["sources"] = []
        d[2]["confidence"] = "high"
    edit(pack.joinpath("core", "injuries.json"), bad)
    out = errors(pack)
    assert "minDays 9 is above maxDays 3" in out
    assert "must be from 0 to 1" in out
    assert "injury kind `knock` is listed twice" in out
    assert "no source" in out


# G-10 fan-love meter rules and the Spanish history text
def test_shipped_fan_rules_and_spanish_text():
    rep = validate.validate(ROOT)
    assert rep.errors == []
    assert not any("not translated" in w for w in rep.warnings), "Spanish history is complete"
    data = json.loads((ROOT / "core" / "fans.json").read_text(encoding="utf-8"))
    assert sorted(r["rule"] for r in data) == sorted(validate.FAN_RULES)
    en = json.loads((ROOT / "core" / "text" / "en" / "history.json").read_text(encoding="utf-8"))
    es = json.loads((ROOT / "core" / "text" / "es" / "history.json").read_text(encoding="utf-8"))
    for kind in ("club", "person"):
        assert set(es[kind]) == set(en[kind])


def test_fan_rule_typos_are_errors(pack):
    def bad(d):
        d[1]["rule"] = "appearance"
        d[2]["rule"] = "cheering"
        for r in d:
            if r["rule"] == "jitter":
                r["value"] = 1.5
            if r["rule"] == "hysteresis":
                r["value"] = 60
        d[0]["confidence"] = "high"
    edit(pack.joinpath("core", "fans.json"), bad)
    out = errors(pack)
    assert "fan rule `appearance` is listed twice" in out
    assert "cheering" in out
    assert "must be from 0 to 1" in out
    assert "`hysteresis` must be from 0 to below band / 2" in out
    assert "no source" in out
# ---------------------------------------------------------------------------------------------- R-03 pools
def test_shipped_pools_cover_the_league_clubs_and_name_real_men_once():
    pools = json.loads(ROOT.joinpath(*REC, "pools.json").read_text(encoding="utf-8"))
    clubs = [c for r in pools for c in r["clubs"]]
    assert len(clubs) == len(set(clubs))
    assert {"preston-north-end", "everton", "aston-villa", "stoke", "derby-county", "notts-county"} <= set(clubs)
    assert any(r["country"] == "scotland" and r["sourceKinds"] == ["scottish-import"] for r in pools)
    assert all(r["size"] > 0 and "upbringing" in r for r in pools)
    people = [p["person"] for r in pools for p in r.get("people", [])]
    assert people and len(people) == len(set(people))


def test_pool_checks(pack):
    def bad(d):
        with_people = [r for r in d if r.get("people")]
        d[0]["size"] = 0
        d[0]["foreignBorn"] = {"ireland": 0.7, "germany": 0.4}
        d[0]["upbringing"]["chance"] = 1.5
        d[0]["upbringing"]["tendencies"]["teamwork"] = 3
        d[1]["clubs"].append(d[0]["clubs"][0])
        with_people[0]["people"][0]["until"] = 1880
        with_people[1]["people"].append(dict(with_people[0]["people"][0], person="atlantis-1866"))
        d[4]["sourceKinds"].append("academy")
    edit(pack.joinpath(*REC, "pools.json"), bad)
    out = errors(pack)
    assert "size: must be at least 1" in out
    assert "the shares must add up to less than 1" in out
    assert "upbringing.chance: must be from 0 to 1" in out
    assert "a tendency is a whole number from -2 to 2" in out
    assert "is already in pool region `lancashire`" in out
    assert "`until` 1880 is before `from` 1888" in out
    assert "unknown person `atlantis-1866`" in out
    assert "`academy` is not one of" in out


# ---------------------------------------------------------------------------------------------- R-05 sources
def test_shipped_newspapers_and_agents_point_at_pools():
    pools = {r["id"] for r in json.loads(ROOT.joinpath(*REC, "pools.json").read_text(encoding="utf-8"))}
    papers = json.loads(ROOT.joinpath(*REC, "newspapers.json").read_text(encoding="utf-8"))
    agents = json.loads(ROOT.joinpath(*REC, "agents.json").read_text(encoding="utf-8"))
    assert papers and agents
    assert all(p["region"] in pools and p["founded"] <= 1888 for p in papers)
    assert any(p["region"].startswith("scotland") for p in papers), "adverts in Scottish papers (design 3.3)"
    assert all(a["region"].startswith("scotland") for a in agents), "the agents of D28 Q3 are Scottish"


def test_newspaper_and_agent_checks(pack):
    def bad_papers(d):
        d[0]["costPence"] = 0
        d[1]["replyMinDays"] = 6
        d[1]["replyMaxDays"] = 2
        d[2]["region"] = "atlantis"

    def bad_agents(d):
        d[0]["inflate"] = 5
        d[1]["names"] = 0
    edit(pack.joinpath(*REC, "newspapers.json"), bad_papers)
    edit(pack.joinpath(*REC, "agents.json"), bad_agents)
    out = errors(pack)
    assert "costPence: must be at least 1" in out
    assert "`replyMaxDays` 2 is before `replyMinDays` 6" in out
    assert "`atlantis`" in out
    assert "inflate: must be from 0 to 2" in out
    assert "names: must be at least 1" in out


# ---------------------------------------------------------------------------------------------- G-09 training
TRAIN = ("core", "training")


def test_shipped_training_data():
    acts = json.loads(ROOT.joinpath(*TRAIN, "activities.json").read_text(encoding="utf-8"))
    ids = {a["id"] for a in acts}
    assert {"walking", "sprints", "skipping", "ball-practice", "rest"} <= ids, "the 1888 week (6.6)"
    assert all(a["sources"] for a in acts), "every session kind cites the training findings"
    plans = json.loads(ROOT.joinpath(*TRAIN, "plans.json").read_text(encoding="utf-8"))
    assert any(p["from"] <= 1888 <= p.get("until", 9999) for p in plans), "an era plan for 1888"
    weeks = json.loads(ROOT.joinpath(*TRAIN, "weeks.json").read_text(encoding="utf-8"))
    assert weeks and all(w["sources"] and w["example"] for w in weeks), "weeks away have sourced examples"


def test_training_checks(pack):
    def bad_acts(d):
        d[0]["attributes"] = ["passing"]     # walking is physical
        d[4]["attributes"] = ["stamina"]     # rest trains nothing
        d[1]["injury"] = 2

    def bad_intensities(d):
        d[0]["up"] = 0.8
        d[0]["down"] = 0.5

    def bad_plans(d):
        d[0]["tuesday"] = "swimming"

    def bad_weeks(d):
        d[0]["days"] = 9
        d[1]["costPence"] = 0
    edit(pack.joinpath(*TRAIN, "activities.json"), bad_acts)
    edit(pack.joinpath(*TRAIN, "intensities.json"), bad_intensities)
    edit(pack.joinpath(*TRAIN, "plans.json"), bad_plans)
    edit(pack.joinpath(*TRAIN, "weeks.json"), bad_weeks)
    out = errors(pack)
    assert "`passing` is not a physical attribute" in out
    assert "a rest day trains nothing" in out
    assert "injury: must be from 0 to 1" in out
    assert "up + down is above 1" in out
    assert "`swimming`" in out
    assert "days: must be from 1 to 7" in out
    assert "costPence: must be at least 1" in out


def test_economy_admission_steps_are_sourced_prices_and_must_be_positive(pack):
    rows = json.loads(ROOT.joinpath(*ECONOMY).read_text(encoding="utf-8"))
    for e in rows:
        assert e["admissionSteps"] == [2, 3, 4, 6]  # 2d fenced ground, Bolton 3d and 6d, Burnley 4d (GROUNDS_1888-89.md)

    def bad(d):
        d[0]["admissionSteps"] = [2, 0]
    edit(pack.joinpath(*ECONOMY), bad)
    assert "`admissionSteps` has 0, not above 0" in errors(pack)


def test_placeholder_register_is_current():
    """PH-01: docs/data/PLACEHOLDERS.md is generated by validate.py; run it and commit the file."""
    # Only the data section is pinned: the Java scan lists line numbers, which move with any code edit,
    # so it is informational and refreshed whenever validate.py runs (a code lane must not turn this red).
    cut = "## Tuning constants still in Java"
    text = validate.REGISTER_FILE.read_text(encoding="utf-8").split(cut)[0]
    assert text == validate.render_register(ROOT).split(cut)[0], "stale: run python tools/data/validate.py"


# VIEW-LAMPS-ERA street lamps by date (era/street_lamps.json)
def lamp_edit(pack, fn):
    edit(pack / "core" / "era" / "street_lamps.json", lambda d: fn(d["rows"]))


def test_street_lamps_unknown_kind_is_an_error(pack):
    lamp_edit(pack, lambda r: r[0].update({"kind": "candle"}))
    assert "unknown lamp kind `candle`" in errors(pack)


def test_street_lamps_bad_colour_and_brightness_are_errors(pack):
    lamp_edit(pack, lambda r: r[0].update({"rgb": "orange", "brightness": 0}))
    e = errors(pack)
    assert "six hex digits" in e and "above 0 and at most 1" in e


def test_street_lamps_overlap_and_reversed_span_are_errors(pack):
    lamp_edit(pack, lambda r: r[1].update({"from": 1920}))
    assert "overlap in time" in errors(pack)
    lamp_edit(pack, lambda r: r[0].update({"to": 1800}))
    assert "is before `from`" in errors(pack)


def test_street_lamps_unsourced_non_placeholder_is_an_error(pack):
    lamp_edit(pack, lambda r: r[0].update({"confidence": "high"}))
    assert "no source" in errors(pack)


def test_street_lamps_unlisted_file_is_an_error(pack):
    edit(pack / "core" / "pack.json", lambda d: d["files"].remove("era/street_lamps.json"))
    assert errors(pack)


# POS-a places by date and country (era/positions.json)
def test_positions_bad_rows_and_places_are_errors(pack):
    def bad(d):
        d["rows"][0].update({"set": "wm", "country": "atlantis", "from": "1925"})
        d["sets"][0]["places"][0].update({"line": "back", "from": ["forward"], "side": "middle"})
    edit(pack / "core" / "era" / "positions.json", bad)
    e = errors(pack)
    assert "unknown set `wm`" in e and "unknown country `atlantis`" in e and "yyyy-mm-dd" in e
    assert "goal" in e and "stored positions" in e and "right or left" in e


# CAL-DATA engine scoring level by date and country (era/scoring.json)
def scoring_edit(pack, fn):
    edit(pack / "core" / "era" / "scoring.json", lambda d: fn(d["rows"]))


def test_scoring_bad_values_are_errors(pack):
    scoring_edit(pack, lambda r: r[0].update({"from": "1946", "goals": 0, "country": "atlantis",
                                              "ecs": {"cover": "x"}}))
    e = errors(pack)
    assert "yyyy-mm-dd" in e and "must be above 0" in e and "unknown country `atlantis`" in e
    assert "not a tuning path" in e and "must be a number" in e


def test_scoring_two_rows_one_country_one_day_is_an_error(pack):
    scoring_edit(pack, lambda r: r[1].pop("country"))
    assert "two scoring rows start on" in errors(pack)


def test_scoring_competition_rows_draw_pull_range_and_a_knob(pack):
    """CAL-65d/e: a row may scope a known competition, set only some knobs (or only `ecs`), a draw pull in range."""
    scoring_edit(pack, lambda r: r.append({"id": "t-league", "from": "1965-07-01", "competition": "football-league",
                                           "drawPull": 0.2, "ecs": {"ai.coverBehindMinM": 3.0},
                                           "confidence": "placeholder", "sources": []}))
    assert errors(pack) == ""
    scoring_edit(pack, lambda r: r[-1].update({"competition": "atlantis-cup", "drawPull": 0.9}))
    e = errors(pack)
    assert "unknown competition `atlantis-cup`" in e and "must be a number -0.5..0.5" in e
    scoring_edit(pack, lambda r: [r[-1].pop(k) for k in ("drawPull", "ecs")])
    assert "sets no knob" in errors(pack)


def test_scoring_unsourced_non_placeholder_is_an_error(pack):
    scoring_edit(pack, lambda r: r[0].update({"confidence": "high"}))
    assert "no source" in errors(pack)


# E-02 atmosphere era gate table (era/atmosphere.json)
def atmo_edit(pack, fn):
    edit(pack / "core" / "era" / "atmosphere.json", lambda d: fn(d["rows"]))


def test_atmosphere_unknown_effect_is_an_error(pack):
    atmo_edit(pack, lambda r: r[0].update({"effect": "goal-toss-confetti"}))
    assert "unknown effect `goal-toss-confetti`" in errors(pack)


def test_atmosphere_unknown_event_is_an_error(pack):
    atmo_edit(pack, lambda r: r[0].update({"event": "carnival"}))
    assert "unknown event kind `carnival`" in errors(pack)


def test_atmosphere_to_before_from_is_an_error(pack):
    atmo_edit(pack, lambda r: r[0].update({"from": "1890-01-01", "to": "1889-12-31"}))
    assert "is before `from`" in errors(pack)


def test_atmosphere_unknown_region_is_an_error(pack):
    atmo_edit(pack, lambda r: r[0].update({"region": ["atlantis"]}))
    assert "unknown country or area `atlantis`" in errors(pack)


def test_atmosphere_bad_share_curve_is_an_error(pack):
    atmo_edit(pack, lambda r: r[0].update({"share": [[1900, 0.2], [1890, 0.1]]}))
    assert "years must ascend" in errors(pack)
    atmo_edit(pack, lambda r: r[0].update({"share": [[1890, 1.5]]}))
    assert "between 0 and 1" in errors(pack)


def test_atmosphere_overlapping_active_rows_are_an_error(pack):
    atmo_edit(pack, lambda r: r.append(dict(r[0], id="goal-toss-hats-2")))
    assert "overlap in region and event" in errors(pack)


def test_atmosphere_unsourced_high_row_is_an_error(pack):
    atmo_edit(pack, lambda r: r[0].update({"sources": []}))
    assert "no source" in errors(pack)


def test_atmosphere_unknown_field_and_bad_rarity_are_errors(pack):
    atmo_edit(pack, lambda r: r[0].update({"rarity": "plenty", "colour": "red"}))
    out = errors(pack)
    assert "unknown field `colour`" in out and "plenty" in out


def test_atmosphere_papelitos_row_is_argentine_and_a_placeholder(pack):
    """VIEW-PAPELITOS: goal-toss-paper has one active row, Argentina only, and says it is a placeholder (D30)."""
    import json
    rows = json.loads((pack / "core" / "era" / "atmosphere.json").read_text(encoding="utf-8"))["rows"]
    paper = [r for r in rows if r["effect"] == "goal-toss-paper" and r["status"] == "active"]
    assert len(paper) == 1
    assert paper[0]["region"] == ["argentina"]
    assert paper[0]["confidence"] == "placeholder"
    assert not errors(pack)


def test_atmosphere_unlisted_file_is_an_error(pack):
    edit(pack / "core" / "pack.json", lambda d: d["files"].remove("era/atmosphere.json"))
    assert "not listed in `files`" in errors(pack)

# E-05 exhibition kinds and rules (era/exhibitions.json)
def exh_edit(pack, fn):
    edit(pack / "core" / "era" / "exhibitions.json", fn)


def test_exhibition_bad_kind_fields_are_errors(pack):
    def f(d):
        d["kinds"][0].update({"lampCount": 0, "failChance": 1.5, "colourRgb": "red"})
    exh_edit(pack, f)
    out = errors(pack)
    assert "must be at least 1" in out and "must be between 0 and 1" in out and "six hex digits" in out


def test_exhibition_duplicate_kind_and_reversed_years_are_errors(pack):
    def f(d):
        d["kinds"].append(dict(d["kinds"][0]))
        d["kinds"][0].update({"from": 1900, "to": 1888})
    exh_edit(pack, f)
    out = errors(pack)
    assert "duplicate kind id" in out and "`to` is before `from`" in out


def test_exhibition_bad_rules_are_errors(pack):
    def f(d):
        d["rules"].update({"months": [13], "weekdays": [], "failureMix": {"FLICKER": 1, "PARTIAL": 1, "TOTAL": 1},
                           "failureMinuteMin": 90, "failureMinuteMax": 10})
    exh_edit(pack, f)
    out = errors(pack)
    assert "months 1..12" in out and "weekdays" in out and "adding to 1" in out and "failure minutes" in out


# GALA-01 gala kinds and rules (era/occasions.json)
def occ_edit(pack, fn):
    edit(pack / "core" / "era" / "occasions.json", fn)


def test_occasion_bad_kind_fields_are_errors(pack):
    def f(d):
        d["kinds"][0].update({"months": [13], "costShillings": -1, "gateBonus": 3})
    occ_edit(pack, f)
    out = errors(pack)
    assert "months 1..12" in out and "must be 0 or more" in out and "must be between 0 and 2" in out


def test_occasion_duplicate_kind_and_reversed_years_are_errors(pack):
    def f(d):
        d["kinds"].append(dict(d["kinds"][0]))
        d["kinds"][0].update({"from": 1900, "to": 1888})
    occ_edit(pack, f)
    out = errors(pack)
    assert "duplicate kind id" in out and "`to` is before `from`" in out


def test_occasion_bad_rules_are_errors(pack):
    def f(d):
        d["rules"].update({"weekdays": [], "aiChance": 1.5, "noticeDays": -2})
    occ_edit(pack, f)
    out = errors(pack)
    assert "weekdays" in out and "aiChance" in out and "noticeDays" in out


def test_occasion_unsourced_confident_kind_is_an_error(pack):
    occ_edit(pack, lambda d: d["kinds"][0].update({"confidence": "high", "sources": []}))
    assert "no source" in errors(pack)


def test_brains_profile_coverage_and_known_names(pack):
    """B-06H S1-07: engine/brains.json needs a profile per slot line and club style, known plans, roles and knobs."""
    path = pack / "core" / "engine" / "brains.json"

    def bad(d):
        del d["profiles"]["back"]
        d["profiles"]["half-back"]["plans"].append("tiki-taka")
        d["profiles"]["keeper"]["hold"]["SWEEPER"] = 1.0
        d["phases"]["PRESS"]["pressHeight"] = 3
        d["profiles"]["keeper"]["stick"] = 2
    edit(path, bad)
    out = errors(pack)
    assert "no profile for BACK dribbling" in out
    assert "unknown plan `tiki-taka`" in out
    assert "hold: unknown key `SWEEPER`" in out
    assert "unknown knob `pressHeight`" in out
    assert "`stick` must be a number 0..1" in out


def test_brains_two_profiles_for_one_line_is_an_error(pack):
    path = pack / "core" / "engine" / "brains.json"
    edit(path, lambda d: d["profiles"]["back"]["lines"].append("HALF"))
    assert "a second profile for HALF" in errors(pack)


def test_brains_marking_duties_need_known_positions(pack):
    """B-08 (ENG-TEAM1): the marking block of engine/brains.json names known positions and a share in range."""
    path = pack / "core" / "engine" / "brains.json"

    def bad(d):
        d["marking"]["duties"]["HALF_BACK"].append("WINGER")
        d["marking"]["duties"]["LIBERO"] = ["CENTRE_FORWARD"]
        d["marking"]["lateralShare"] = 5
    edit(path, bad)
    out = errors(pack)
    assert "duties.HALF_BACK must be a list of" in out
    assert "unknown position `LIBERO`" in out
    assert "`lateralShare` must be a number" in out


def test_tree_unknown_leaf_position_and_kind_are_errors(pack):
    """B-06H stage 2: engine/trees/*.json: an unknown leaf, position, rating or a condition used as an action fails."""
    path = pack / "core" / "engine" / "trees" / "corner_for.json"

    def bad(d):
        d["taker_tree"]["seq"][0] = {"act": "dance"}
        d["taker_tree"]["seq"][2]["sel"][1] = {"act": "cornerTo:penalty-spot"}
        d["taker"]["rating"] = "charisma"
        d["others_tree"] = {"act": "restartReady"}
        d["positions"]["edge"] = [99, 0]
    edit(path, bad)
    out = errors(pack)
    assert "unknown leaf `dance`" in out
    assert "unknown position `penalty-spot` for `cornerTo`" in out
    assert "taker.rating: unknown rating `charisma`" in out
    assert "`restartReady` is a condition, not an action" in out
    assert "`positions.edge[0]` must be a number 0..60" in out


def test_tree_two_trees_for_one_moment_is_an_error(pack):
    path = pack / "core" / "engine" / "trees" / "corner_against.json"
    edit(path, lambda d: d["when"].update({"side": "for"}))
    assert "runs at the same moment as" in errors(pack)


def test_tree_wait_and_arguments(pack):
    path = pack / "core" / "engine" / "trees" / "keeper_1888.json"

    def bad(d):
        d["taker_tree"]["sel"][1]["seq"][2] = {"cond": "bouncesBelow:9"}
        d["taker_tree"]["sel"][2] = {"wait": {"until": "release", "maxS": 2}}
    edit(path, bad)
    out = errors(pack)
    assert "unknown argument `9` for `bouncesBelow`" in out
    assert "`release` is an action, not a condition" in out


def test_competition_level_is_an_optional_int(pack):
    """GD-PACK2: a competition may declare its pyramid `level`; a non-number is an error."""
    edit(pack / "core" / "competitions.json", lambda d: d[0].update({"level": 2}))
    assert errors(pack) == ""
    edit(pack / "core" / "competitions.json", lambda d: d[0].update({"level": "two"}))
    assert "level" in errors(pack)


# ---- VH-2a: health/tuning.json (vice, illness and treatment numbers by era)

def _tuning(pack):
    return pack / "core" / "health" / "tuning.json"


def test_tuning_ships_clean_and_every_number_is_a_placeholder():
    rows = json.loads((ROOT / "core" / "health" / "tuning.json").read_text(encoding="utf-8"))
    assert {r["group"] for r in rows} == set(validate.TUNING_GROUPS)
    assert all(r["confidence"] == "placeholder" for r in rows)
    assert all(r["id"] == f"{r['group']}-{r['key']}-{r['from']}" for r in rows)  # ids stable


def test_tuning_wrong_group_type_and_confidence_are_errors(pack):
    def bad(d):
        d[0]["group"] = "gambling"
        d[1]["value"] = "high"
        d[2]["confidence"] = "verified"
    edit(_tuning(pack), bad)
    out = errors(pack)
    assert "group" in out and "must be one of" in out
    assert "value" in out
    assert "placeholder" in out


def test_tuning_id_must_follow_group_key_from(pack):
    edit(_tuning(pack), lambda d: d[0].update({"id": "drink-habits-shape"}))
    assert "must be `<group>-<key>-<from>`" in errors(pack)


def test_tuning_eras_must_not_overlap_or_leave_a_gap(pack):
    def two_eras(d):
        first = d[0]
        first["to"] = 1889
        later = dict(first, id=f"{first['group']}-{first['key']}-1891", **{"from": 1891})
        later.pop("to", None)
        d.append(later)
    edit(_tuning(pack), two_eras)
    assert "no value for seasons 1890-1890" in errors(pack)

    def overlap(d):
        d[-1]["from"] = 1889
        d[-1]["id"] = f"{d[-1]['group']}-{d[-1]['key']}-1889"
    edit(_tuning(pack), overlap)
    assert "overlaps the era before" in errors(pack)

    def fixed(d):
        d[-1]["from"] = 1890
        d[-1]["id"] = f"{d[-1]['group']}-{d[-1]['key']}-1890"
    edit(_tuning(pack), fixed)
    assert errors(pack) == ""


def test_tuning_must_cover_the_first_and_last_seasons(pack):
    def late(d):
        d[0]["from"] = 1890
        d[0]["id"] = f"{d[0]['group']}-{d[0]['key']}-1890"
    edit(_tuning(pack), late)
    assert "no value for the 1888 season" in errors(pack)

    def early_end(d):
        d[0]["from"] = 1888
        d[0]["id"] = f"{d[0]['group']}-{d[0]['key']}-1888"
        d[0]["to"] = 1889
    edit(_tuning(pack), early_end)
    assert "no value after season 1889" in errors(pack)


def test_tuning_to_before_from_and_twice_listed(pack):
    def bad(d):
        d[0]["to"] = 1880
        d.append(dict(d[1]))
    edit(_tuning(pack), bad)
    out = errors(pack)
    assert "`to` 1880 is before `from` 1888" in out
    assert "is listed twice" in out


# ---- TR-1: training/tuning.json (training numbers by era)

def _training_tuning(pack):
    return pack / "core" / "training" / "tuning.json"


def test_training_tuning_ships_clean_and_every_number_is_a_placeholder():
    rows = json.loads((ROOT / "core" / "training" / "tuning.json").read_text(encoding="utf-8"))
    assert {r["group"] for r in rows} == set(validate.TRAINING_TUNING_GROUPS)
    assert all(r["confidence"] == "placeholder" for r in rows)
    assert all(r["id"] == f"{r['group']}-{r['key']}-{r['from']}" for r in rows)
    assert len({r["id"] for r in rows}) == len(rows)


def test_training_tuning_group_id_and_confidence_are_checked(pack):
    def bad(d):
        d[0]["group"] = "drink-habits"  # a vice group is not a training group
        d[1]["id"] = "venues-wrong"
        d[2]["confidence"] = "verified"
    edit(_training_tuning(pack), bad)
    out = errors(pack)
    assert "must be one of" in out
    assert "must be `<group>-<key>-<from>`" in out
    assert "placeholder" in out


def test_training_tuning_eras_must_not_overlap_or_leave_a_gap(pack):
    def two_eras(d):
        first = d[0]
        first["to"] = 1889
        later = dict(first, id=f"{first['group']}-{first['key']}-1891", **{"from": 1891})
        later.pop("to", None)
        d.append(later)
    edit(_training_tuning(pack), two_eras)
    assert "no value for seasons 1890-1890" in errors(pack)

    def overlap(d):
        d[-1]["from"] = 1889
        d[-1]["id"] = f"{d[-1]['group']}-{d[-1]['key']}-1889"
    edit(_training_tuning(pack), overlap)
    assert "overlaps the era before" in errors(pack)


def test_training_tuning_must_cover_the_first_and_last_seasons(pack):
    def late(d):
        d[0]["from"] = 1890
        d[0]["id"] = f"{d[0]['group']}-{d[0]['key']}-1890"
    edit(_training_tuning(pack), late)
    assert "no value for the 1888 season" in errors(pack)

    def early_end(d):
        d[0]["to"] = 1889
    edit(_training_tuning(pack), early_end)
    assert "no value after season 1889" in errors(pack)


# GRD-01 (D61 F4): a ground through time
def _ground(pack, fn):
    edit(pack / "core" / "grounds.json", lambda d: fn(d[0]))
    return errors(pack)


def test_ground_history_valid_and_optional(pack):
    assert errors(pack) == ""  # no history anywhere in the shipped grounds loads unchanged
    ok = _ground(pack, lambda g: g.update({
        "capacityHistory": [{"from": 1890, "capacity": 15000, "confidence": "placeholder"},
                            {"from": 1895, "capacity": 20000, "confidence": "high", "sources": ["https://example.org/x"]}],
        "works": [{"date": "1892-05", "kind": "stand", "places": 4000, "confidence": "placeholder"}],
        "recordGate": {"date": "1893-03-04", "attendance": 18000, "confidence": "placeholder"},
        "closed": {"date": "1920", "successor": "kennington-oval", "confidence": "placeholder"}}))
    assert ok == ""


def test_ground_history_capacity_rules(pack):
    out = _ground(pack, lambda g: g.update({"capacityHistory": [
        {"from": 1895, "capacity": 20000, "confidence": "placeholder"},
        {"from": 1890, "capacity": 0, "confidence": "high"}]}))
    assert "is not after the entry before" in out
    assert "must be more than 0" in out
    assert "needs a source, or confidence `placeholder`" in out


def test_ground_history_dates_and_successor(pack):
    out = _ground(pack, lambda g: g.update({
        "works": [{"date": "1899", "confidence": "placeholder"}, {"date": "1892-05", "confidence": "placeholder"},
                  {"date": "1870", "confidence": "placeholder"}],
        "closed": {"date": "1890", "successor": "no-such-ground", "confidence": "placeholder"}}))
    assert "is before the work before it" in out
    assert "is before the ground opened (1875)" in out
    assert "is before the works or record gate" in out
    assert "unknown ground `no-such-ground`" in out
    out = _ground(pack, lambda g: g.update({"closed": {"date": "1920", "successor": g["id"],
                                                        "confidence": "placeholder"}}))
    assert "can't succeed itself" in out


def test_ground_history_unknown_field_and_missing_confidence(pack):
    out = _ground(pack, lambda g: g.update({"recordGate": {"date": "1888", "attendance": 5, "attendence": 5}}))
    assert "unknown field `attendence`" in out
    assert "missing field `confidence`" in out

# PLACE-01 (D61 F7): places (a town with a population by year) and the club -> place link
def _with_places(pack, places):
    """Ship `places.json` in the temp core pack (the shipped pack has none: D42)."""
    core = pack / "core"
    (core / "places.json").write_text(json.dumps(places), encoding="utf-8")
    edit(core / "pack.json", lambda m: m["files"].append("places.json"))
    assign_ids.assign(pack, write=True, strict=False)  # the new records get their runtime numbers
    return errors(pack)


def _place(**kw):
    p = {"id": "preston", "name": "Preston", "kind": "town", "area": "lancashire", "country": "england",
         "aliases": ["Preston, Lancashire"], "confidence": "high", "sources": ["https://example.org/preston"],
         "population": [{"year": 1881, "population": 96500, "confidence": "high", "sources": ["https://example.org/c"]},
                        {"year": 1891, "population": 107000, "confidence": "placeholder"}]}
    p.update(kw)
    return p


def test_places_are_optional_and_valid_ones_load(pack):
    assert not (pack / "core" / "places.json").exists()  # D42: none in core before 16 Dec
    assert _with_places(pack, [_place(), _place(id="bootle", name="Bootle", kind="district", population=[])]) == ""


def test_club_place_link_must_resolve(pack):
    assert _with_places(pack, [_place()]) == ""
    edit(pack / "core" / "clubs.json", lambda d: d[0].update({"place": "preston"}))
    assert errors(pack) == ""
    edit(pack / "core" / "clubs.json", lambda d: d[0].update({"place": "atlantis"}))
    assert "unknown place `atlantis`" in errors(pack)


def test_place_population_rules(pack):
    out = _with_places(pack, [_place(population=[
        {"year": 1891, "population": 107000, "confidence": "placeholder"},
        {"year": 1881, "population": 0, "confidence": "placeholder"},
        {"year": 1901, "population": 5, "confidence": "high"}])])
    assert "is not after the entry before (years must be strictly rising)" in out
    assert "must be more than 0" in out
    assert "needs a source, or confidence `placeholder`" in out


def test_place_needs_source_or_placeholder_and_rejects_unknown_fields(pack):
    out = _with_places(pack, [_place(sources=[], confidence="high", towm="x")])
    assert "needs a source, or confidence `placeholder`" in out
    assert "unknown field `towm`" in out
    assert "unknown field `popluation`" in _with_places(pack, [_place(popluation=[])])


def test_place_kind_country_area_and_coordinates(pack):
    out = _with_places(pack, [_place(kind="metropolis", country="atlantis", area="nowhere", lat=95, lon=-2.7)])
    assert "metropolis" in out
    assert "unknown country `atlantis`" in out
    assert "unknown area `nowhere`" in out
    assert "95 is outside -90..90" in out


def test_era_activation_fields_valid_and_bad(pack):
    edit(era(pack, "events.json"), lambda d: event(d, d[1]["id"]).update(
        activation="V", pressure="scoring", coded=True, earliest="1890-01-01"))
    assert errors(pack) == ""
    edit(era(pack, "events.json"), lambda d: event(d, d[1]["id"]).update(activation="X"))
    assert "activation" in errors(pack)


def test_era_activation_t_needs_earliest_and_v_coded_needs_pressure(pack):
    edit(era(pack, "events.json"), lambda d: event(d, d[1]["id"]).update(activation="T"))
    assert "needs `earliest`" in errors(pack)
    edit(era(pack, "events.json"), lambda d: event(d, d[1]["id"]).update(
        activation="V", coded=True, earliest="not-a-date", pressure="weather"))
    e = errors(pack)
    assert "needs a `pressure`" in e or "unknown pressure word" in e
    assert "earliest" in e


def _body(**kw):
    b = {"id": "t", "name": "T", "from": "1880-01-01", "majority": 0.6, "memberClubs": "*", "confidence": "placeholder",
         "sources": ["x"]}
    b.update(kw)
    return b


def _body_errors(*bodies):
    rep = validate.Report()
    validate.check_bodies({"bodies": list(bodies)}, "bodies.json", rep)
    validate.check_body_links([({"bodies": list(bodies)}, "bodies.json")], {"fa-x"}, rep)
    return "; ".join(str(e) for e in rep.errors)


def test_body_v1_and_v2_shapes_validate():
    assert _body_errors(_body()) == ""
    full = _body(kind="national", country="wales", authority="fa-x", dissolved="1905-01-01",
                 parents=[{"id": "t", "from": "1881-01-01", "until": "1890-01-01"}] and [],
                 powers=[{"power": "laws", "from": "1886-06-02", "until": "1892-01-01"}],
                 offices=[{"id": "president", "seats": 1}], majority={"default": 0.5 + 0.1, "laws": 0.75},
                 members=[{"id": "a", "weight": 1, "from": "1881-01-01", "until": "1890-01-01"}],
                 founding={"anchor": "1880-01-01", "by": "clubs", "pressure": None})
    del full["memberClubs"]
    assert _body_errors(full) == ""


@pytest.mark.parametrize("extra, text", [
    ({"colour": "red"}, "unknown field"),
    ({"kind": "galaxy"}, "kind"),
    ({"dissolved": "1870-01-01"}, "dissolved"),
    ({"authority": "nobody"}, "not in authorities.json"),
    ({"parents": [{"id": "ghost"}]}, "not a body"),
    ({"powers": [{"power": "magic"}]}, "powers[0]"),
    ({"powers": [{"power": "laws", "from": "1890-01-01", "until": "1889-01-01"}]}, "not after `from`"),
    ({"offices": [{"id": "p", "seats": -1}]}, "offices[0]"),
    ({"majority": {"laws": 0.7}}, "needs `default`"),
    ({"founding": {"anchor": "1890-01-01"}}, "founding.anchor"),
])
def test_body_v2_rules_reject(extra, text):
    assert text in _body_errors(_body(**extra))


def _office(**kw):
    o = {"id": "president", "seats": 1,
         "electorate": [{"from": "1967-01-01", "voters": [{"kind": "club", "of": "x", "weight": 1}], "majority": 0.6}],
         "terms": [{"from": "1967-01-01", "years": 2}], "mayHoldWith": ["committee"],
         "generatedHolderFrom": "1990-01-01", "placeholder": True, "notes": "unsourced"}
    o.update(kw)
    return _body(offices=[{"id": "committee", "seats": 0}, o])


def test_office_politics_good_row_validates():  # ASM-01
    assert _body_errors(_office()) == ""


@pytest.mark.parametrize("extra, text", [
    ({"electorate": []}, "non-empty"),
    ({"electorate": [{"from": "1967-01-01", "voters": [{"kind": "alien", "weight": 1}]}]}, "kind"),
    ({"electorate": [{"from": "1967-01-01", "voters": [{"kind": "club", "weight": 0}]}]}, "weight"),
    ({"electorate": [{"from": "1967-01-01", "voters": []}]}, "voters"),
    ({"electorate": [{"from": "1967-01-01", "voters": [{"kind": "club", "weight": 1}], "majority": 0.4}]}, "majority"),
    ({"electorate": [{"from": "1970-01-01", "until": "1975-01-01", "voters": [{"kind": "club", "weight": 1}]},
                     {"from": "1972-01-01", "voters": [{"kind": "club", "weight": 1}]}]}, "overlap"),
    ({"terms": [{"from": "1967-01-01", "years": 0}]}, "terms[0]"),
    ({"mayHoldWith": ["national-manager"]}, "national-manager"),
    ({"mayHoldWith": ["ghost"]}, "not an office of this body"),
    ({"mayHoldWith": ["president"]}, "itself"),
    ({"generatedHolderFrom": "soon"}, "generatedHolderFrom"),
    ({"notes": None}, "placeholder"),
    ({"holder": "someone"}, "unknown field"),
])
def test_office_politics_rules_reject(extra, text):  # ASM-01
    assert text in _body_errors(_office(**extra))


def test_office_holders_good_row_validates():  # ASM-02
    rows = [{"name": "A Sourced", "from": "1960-01-01", "until": "1967-01-01", "person": "a-sourced"},
            {"name": "B Sourced", "from": "1967-01-01", "until": "1990-01-01"}]
    assert _body_errors(_office(holders=rows)) == ""


@pytest.mark.parametrize("extra, text", [
    ({"holders": [{"name": "Late", "from": "1980-01-01", "until": "1995-01-01"}]}, "generatedHolderFrom"),
    ({"holders": [{"name": "Open", "from": "1980-01-01"}]}, "generatedHolderFrom"),
    ({"holders": [{"name": "", "from": "1960-01-01", "until": "1962-01-01"}]}, "name"),
    ({"holders": [{"name": "X", "from": "1960-01-01", "until": "1962-01-01", "age": 5}]}, "unknown field"),
])
def test_office_holders_rules_reject(extra, text):  # ASM-02
    assert text in _body_errors(_office(**extra))


def test_a_moved_record_keeps_its_pack_number_and_a_real_duplicate_is_an_error(pack):
    """PACK-89: a record moved from a season pack into core keeps the pack's number through core's `moved` (core-only
    and with every pack loaded alike); an id registered twice in core, or a moved number another record holds, is an
    error."""
    moved = json.loads((ROOT / "core" / "ids.json").read_text(encoding="utf-8"))["moved"]
    hib = moved["club"]["hibernian"]
    assert hib["from"] == "season-1889-90"
    pack_ids = json.loads((ROOT / hib["from"] / "ids.json").read_text(encoding="utf-8"))
    assert pack_ids["ids"]["club"]["hibernian"] == hib["number"], "the pack's entry stays (append-only)"
    assert numbers(pack)[("club", "hibernian")] == hib["number"], "core-only: the moved entry numbers it"
    assert numbers(ROOT)[("club", "hibernian")] == hib["number"], "with the pack loaded: the same number"
    assert "moved" not in errors(pack)
    edit(pack / "core" / "ids.json", lambda d: d["ids"]["club"].update({"hibernian": d["next"] - 1}))
    assert "is both in `ids` and in `moved`" in errors(pack)

    def clash(d):
        d["ids"]["club"].pop("hibernian")
        d["moved"]["club"]["hibernian"]["number"] = d["ids"]["club"]["preston-north-end"]
    edit(pack / "core" / "ids.json", clash)
    assert "is used twice" in errors(pack)
