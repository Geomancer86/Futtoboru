"""CONT-01/03: continental/<id>.json schema and organiser resolution. Run: python -m pytest tools/data/test_continental.py"""
import copy
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import validate  # noqa: E402

CORE = validate.DEFAULT_ROOT / "core"


def shipped(name):
    return json.loads((CORE / name).read_text(encoding="utf-8"))


EC = shipped("continental/european-cup.json")
BODIES = shipped("era/bodies.json")


def errors(rec, name="european-cup"):
    rep = validate.Report()
    refs = []
    validate.check_continental(rec, "core/continental/x.json", name, rep, refs)
    return rep.errors, refs


def organiser_errors(rec):
    rep = validate.Report()
    validate.check_continental_organisers([(rec, "core/continental/x.json")], [(BODIES, "core/era/bodies.json")], rep)
    return rep.errors


def test_shipped_files_are_clean_and_listed():
    assert [f for f in shipped("pack.json")["files"] if f.startswith("continental/")] == [
        "continental/copa-libertadores.json", "continental/cup-winners-cup.json", "continental/european-cup.json",
        "continental/fairs-cup.json", "continental/mitropa-cup.json"]
    for name in ("european-cup", "copa-libertadores", "cup-winners-cup", "fairs-cup", "mitropa-cup"):
        rec = shipped(f"continental/{name}.json")
        errs, refs = errors(rec, name)
        assert errs == [] and organiser_errors(rec) == [], (name, errs)
        assert refs and all(k in ("continent", "country") for k, _, _ in refs)


def test_fairs_and_mitropa_history():
    """CONT-06: the Fairs Cup finals staged before 1965 (keyed by the season of the final) and the Mitropa Cup's
    pre-war finals, calendar keyed, members by country (no British country)."""
    fairs = shipped("continental/fairs-cup.json")
    assert fairs["seasonKey"] == "split" and fairs["kind"] == "playable"
    assert [e["season"] for e in fairs["editions"]] == ["1957-58", "1959-60", "1960-61", "1962-63", "1963-64",
                                                        "1964-65"]
    assert fairs["editions"][-1]["final"]["winner"] == "Ferencvaros"
    mitropa = shipped("continental/mitropa-cup.json")
    assert mitropa["seasonKey"] == "calendar" and mitropa["kind"] == "ai"
    assert mitropa["editions"][0]["season"] == "1927" and mitropa["editions"][-1]["season"] == "1939"
    assert not set(mitropa["scope"]["countries"]) & {"england", "scotland", "wales", "ireland"}
    assert "final" not in next(e for e in mitropa["editions"] if e["season"] == "1932")  # awarded, no final


def test_european_cup_history_is_the_finals_before_1965():
    seasons = [e["season"] for e in EC["editions"]]
    assert seasons[0] == "1955-56" and seasons[-1] == "1964-65" and len(seasons) == 10
    assert EC["editions"][0]["final"]["winner"] == "Real Madrid"
    assert all("entries" not in e for e in EC["editions"])  # history only: no entry lists yet


def test_id_must_match_file_and_fields_are_closed():
    rec = copy.deepcopy(EC)
    rec["fixtures"] = []
    errs, _ = errors(rec, "other-cup")
    assert any("differs from its file name" in e for e in errs)
    assert any(".fixtures" in e and "unknown field" in e for e in errs)


def test_scope_kind_and_calendar():
    rec = copy.deepcopy(EC)
    rec["scope"] = {"continents": ["europe"], "countries": ["england"]}
    rec["kind"] = "league"
    rec["editions"][1]["season"] = "1957"
    errs, _ = errors(rec)
    assert any(".scope" in e for e in errs)
    assert any(".kind" in e for e in errs)
    assert any("not in the competition's calendar" in e for e in errs)


def test_editions_ascending_and_not_before_first():
    rec = copy.deepcopy(EC)
    rec["editions"][0]["season"] = "1954-55"
    rec["editions"][2]["season"] = "1956-57"
    errs, _ = errors(rec)
    assert any("before the first edition" in e for e in errs)
    assert any("ascending" in e for e in errs)


def test_final_shape():
    rec = copy.deepcopy(EC)
    rec["editions"][0]["final"].update(score="3-4", date="1958-06-13")
    rec["editions"][1]["final"]["runnerUp"] = "Real Madrid"
    errs, _ = errors(rec)
    assert any("winner's goals come first" in e for e in errs)
    assert any("outside the season" in e for e in errs)
    assert any("winner and runner-up are the same" in e for e in errs)


def test_sources_needed_unless_placeholder():
    rec = copy.deepcopy(EC)
    rec["editions"][0]["sources"] = []
    errs, _ = errors(rec)
    assert any("editions[0].sources" in e for e in errs)
    rec["editions"][0]["confidence"] = "placeholder"
    errs, _ = errors(rec)
    assert errs == []


def test_organiser_resolves_through_era_bodies():
    rec = copy.deepcopy(EC)
    assert organiser_errors(rec) == []
    rec["organiser"] = "caf"
    assert any("not a body" in e for e in organiser_errors(rec))
    rec["organiser"] = "football-league"
    assert any("`league` body" in e for e in organiser_errors(rec))
    rec["organiser"] = "concacaf"  # founded 1961: after a 1955-56 first edition
    assert any("founded" in e for e in organiser_errors(rec))


def test_season_key_kind_is_required_and_matches_from():
    """CONT-04 (CONTINENTAL_CUPS 3.2): `seasonKey` says how editions are keyed; it must agree with `from`."""
    assert EC["seasonKey"] == "split" and shipped("continental/copa-libertadores.json")["seasonKey"] == "calendar"
    rec = copy.deepcopy(EC)
    del rec["seasonKey"]
    assert any(".seasonKey" in e for e in errors(rec)[0])
    rec["seasonKey"] = "calendar"
    assert any("does not match `from`" in e for e in errors(rec)[0])
    rec["seasonKey"] = "academic"
    assert any(".seasonKey" in e and "expected one of" in e for e in errors(rec)[0])


def test_round_windows_calendar():
    """CONT-08 (CONTINENTAL_CUPS 4): each shipped cup carries placeholder round windows; the block is checked."""
    for name in ("european-cup", "cup-winners-cup", "copa-libertadores"):
        cal = shipped(f"continental/{name}.json")["calendar"]
        assert cal["confidence"] == "placeholder" and cal["weekday"] == "wednesday"
        assert cal["rounds"] and all(r["weeks"] for r in cal["rounds"])
    rec = copy.deepcopy(EC)
    rec["calendar"].update(weekday="midweek", extra=1)
    rec["calendar"]["rounds"][1]["round"] = "preliminary"
    rec["calendar"]["rounds"][2]["weeks"] = ["13-01"]
    rec["calendar"]["rounds"][3]["weeks"] = []
    errs, _ = errors(rec)
    assert any(".calendar.weekday" in e for e in errs)
    assert any(".calendar.extra" in e and "unknown field" in e for e in errs)
    assert any("listed twice" in e for e in errs)
    assert any("rounds[2].weeks[0]" in e for e in errs)
    assert any("rounds[3].weeks" in e and "non-empty" in e for e in errs)
    rec["calendar"] = {"weekday": "wednesday", "confidence": "placeholder", "rounds": []}
    assert any(".calendar.rounds" in e for e in errors(rec)[0])


def test_tie_blocks_cont09():
    """CONT-09: a playable cup's dated `ties` blocks (the competitions.json shape) are checked like a cup's."""
    cwc = shipped("continental/cup-winners-cup.json")
    by_from = {(b["from"], b.get("rounds")): b for b in cwc["ties"]}
    assert by_from[("1965-66", None)]["awayGoalsFrom"] == "1965-66"
    assert "AWAY_GOALS" not in next(b for b in EC["ties"] if "rounds" not in b)["tie"]
    rec = copy.deepcopy(EC)
    rec["ties"] = [{"from": "1965-66", "legs": 3, "tie": ["BOGUS"]},
                   {"from": "1965-66", "legs": 1, "tie": ["AGGREGATE"]},
                   {"from": "1965-66", "rounds": "X", "tie": ["COIN_TOSS"]}]
    errs, _ = errors(rec)
    assert any("ties[0].legs" in e for e in errs)
    assert any("ties[0].tie" in e and "BOGUS" in e for e in errs)
    assert any("ties[1].tie" in e and "AGGREGATE" in e for e in errs)
    assert any("ties[2].rounds" in e for e in errs)


def test_field_and_entries_cont11():
    """CONT-11: the placeholder field (one entrant per country slot) and an edition's staged entries."""
    field = EC["field"][0]
    countries = [s["country"] for s in field["slots"]]
    assert field["from"] == "1965-66" and field["confidence"] == "placeholder" and "{0}" in field["placeholderName"]
    assert len(countries) == len(set(countries)) and "england" not in countries and "scotland" not in countries
    assert len(countries) + 3 <= 32  # the graph's three (holders, England, Scotland) and the slots fit five rounds
    rec = copy.deepcopy(EC)
    rec["field"] = [{"from": "x", "confidence": "bogus", "placeholderName": "no country", "rating": "high",
                     "slots": [{"country": "spain"}, {"country": "spain", "seed": 1}], "extra": 1}]
    rec["editions"][0]["entries"] = ["Real Madrid", {"club": "Reims", "country": "france", "rating": 1600},
                                     {"country": "italy"}, {"club": "Milan", "pot": 1}]
    errs, refs = errors(rec)
    for part in (".field[0].from", ".field[0].confidence", ".field[0].placeholderName", ".field[0].rating",
                 ".field[0].extra", "slots[1].country", "slots[1].seed", "entries[2]", "entries[3].pot"):
        assert any(part in e for e in errs), part
    assert ("country", "france", "core/continental/x.json.editions[0].entries[1].country") in refs


def test_rule_blocks_cont12():
    """CONT-12: a UEFA cup's own dated match rules: no substitutes through 1965-66; blocks checked by validate.py."""
    for name in ("european-cup", "cup-winners-cup"):
        rec = shipped(f"continental/{name}.json")
        first = rec["rules"][0]
        assert first["set"]["rules.maxSubstitutes"] == 0 and first["set"]["rules.substituteReason"] == "NONE"
        assert errors(rec, name)[0] == []
    rec = copy.deepcopy(EC)
    rec["rules"] = [{"from": "1950-51", "set": {"rules.maxSubstitutes": -1}, "confidence": "placeholder", "sources": []},
                    {"from": "1960-61", "set": {"rules.substituteReason": "SOMETIMES", "kit.colour": 1},
                     "confidence": "high", "sources": []},
                    {"from": "1958-59", "set": {}, "confidence": "placeholder", "sources": [], "bogus": 1}]
    errs, _ = errors(rec)
    assert any("rules[0].from" in e and "first season" in e for e in errs)
    assert any("rules[0].set.rules.maxSubstitutes" in e for e in errs)
    assert any("rules[1].set.rules.substituteReason" in e for e in errs)
    assert any("rules[1].set.kit.colour" in e for e in errs)
    assert any("rules[1].sources" in e for e in errs)
    assert any("rules[2].from" in e and "ascending" in e for e in errs)
    assert any("rules[2].set" in e for e in errs)
    assert any("rules[2].bogus" in e for e in errs)


def test_gate_rule_cont14():
    """CONT-14: the gate block: a levy fraction, a neutral split, a confidence; closed fields."""
    for name in ("european-cup", "cup-winners-cup", "copa-libertadores"):
        gate = shipped(f"continental/{name}.json")["gate"]
        assert 0 <= gate["levy"] < 1 and gate["neutral"] == "shared" and gate["confidence"] == "placeholder"
    rec = copy.deepcopy(EC)
    rec["gate"] = {"levy": 1.5, "neutral": "everyone", "extra": 1}
    errs = errors(rec)[0]
    assert any(".gate.levy" in e for e in errs)
    assert any(".gate.neutral" in e for e in errs)
    assert any(".gate.extra" in e and "unknown field" in e for e in errs)
    assert any(".gate.confidence" in e for e in errs)
    rec["gate"] = {"levy": 0, "neutral": "organiser", "confidence": "placeholder"}
    assert not [e for e in errors(rec)[0] if ".gate" in e]


def test_fairs_and_mitropa_are_organised_by_their_own_committees():
    """CONT-SRC: the Fairs and Mitropa cups point at committee bodies, not UEFA/FIFA stand-ins."""
    by_id = {b["id"]: b for b in BODIES["bodies"]}
    for cid, body in (("fairs-cup", "fairs-cup-committee"), ("mitropa-cup", "mitropa-cup-committee")):
        assert shipped(f"continental/{cid}.json")["organiser"] == body
        assert by_id[body]["kind"] == "committee"
