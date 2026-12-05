"""VAL-03: season-pack validator rules (SEASON_PACKS §7) and `--pack-ready`. Run: python -m pytest tools/data"""
import datetime
import json
import shutil
import sys
from pathlib import Path

import pytest

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import assign_ids  # noqa: E402
import pack_ready  # noqa: E402
import season_rules as sr  # noqa: E402
import packcopy  # noqa: E402
import validate  # noqa: E402
import validate_staging as vs  # noqa: E402

ROOT = validate.DEFAULT_ROOT
D = datetime.date


class Rep:
    def __init__(self):
        self.errors, self.warnings = [], []

    def error(self, where, msg):
        self.errors.append(f"{where}: {msg}")

    def warn(self, where, msg):
        self.warnings.append(f"{where}: {msg}")


# ------------------------------------------------------------------------------------------------ pure rules
def test_day_rule_matches_the_1888_calendar():
    opens = {"onOrAfter": "09-08", "weekday": "saturday"}
    closes = {"onOrBefore": "04-20", "weekday": "saturday"}
    assert sr.resolve_day_rule(opens, 1888) == D(1888, 9, 8)
    assert sr.resolve_day_rule(closes, 1888) == D(1889, 4, 20)
    assert sr.resolve_day_rule({"onOrAfter": "09-01", "weekday": "monday"}, 1891) == D(1891, 9, 7)
    assert sr.resolve_day_rule({"weekday": "monday"}, 1891) is None


def test_era_param_follows_the_events():
    base = [({"parameters": {"league": {"topDivisionClubs": 12}}}, "b")]
    ev = [([{"effective": "1891-09-01", "effects": [{"param": "league.topDivisionClubs", "op": "set", "value": 14}]},
            {"effective": "1892-09-01", "effects": [{"param": "league.topDivisionClubs", "op": "add", "value": 2}]}], "e")]
    assert sr.era_param("league.topDivisionClubs", D(1890, 9, 6), base, ev) == 12
    assert sr.era_param("league.topDivisionClubs", D(1891, 9, 5), base, ev) == 14
    assert sr.era_param("league.topDivisionClubs", D(1892, 9, 3), base, ev) == 16


def test_calendar_order_is_checked():
    rep = Rep()
    cal = {"league": {"opens": {"onOrAfter": "09-08", "weekday": "saturday"},
                      "closes": {"onOrBefore": "09-01", "weekday": "saturday"}}}
    sr.check_calendar("1889-90", cal, rep, "c")
    assert any("not before closes" in e for e in rep.errors)
    rep = Rep()
    cal = {"cups": [{"competition": "fa-cup", "opens": {"onOrAfter": "10-01", "weekday": "saturday"},
                     "firstDraw": {"onOrAfter": "01-01", "weekday": "monday"},
                     "final": {"onOrBefore": "12-31", "weekday": "saturday"}, "properFrom": "02-01"}]}
    sr.check_calendar("1889-90", cal, rep, "c")
    assert any("final" in e and "properFrom" in e for e in rep.errors)


def test_double_squad_men_and_sourced_moves():
    squads = [{"club": "a", "players": ["x", "y"], "moves": [{"person": "x", "from": "a", "to": "b", "source": "s"}]},
              {"club": "b", "players": ["x", "z", "y"]}]
    assert set(sr.double_squad_men(squads)) == {"x", "y"}
    assert sr.covered_moves(squads) == {"x"}
    rep = Rep()
    sr.check_season_packs(rep, {}, [], {"1889-90": squads}, [], [], [], strict_dupes=True)
    assert len(rep.errors) == 1 and "`y`" in rep.errors[0]
    rep = Rep()
    sr.check_season_packs(rep, {}, [], {"1888-89": squads}, [], [], [], strict_dupes=True)   # out of the 1889-92 range
    assert rep.errors == []
    rep = Rep()
    sr.check_season_packs(rep, {}, [], {"1889-90": squads}, [], [], [], strict_dupes=False)       # explicit lax
    assert rep.errors == []


def test_amateur_dual_club_is_not_a_double_squad():
    squads = [{"club": "league-fc", "players": ["x", "y", "w"]}, {"club": "corinthians", "players": ["x", "z"]},
              {"club": "old-boys", "amateurDual": True, "players": ["x", "z"]},
              {"club": "other-fc", "players": ["y"]}]
    # only old-boys is marked (on its squad): z (corinthians + old-boys) is fine, x (league + corinthians) is not
    assert set(sr.double_squad_men(squads)) == {"x", "y"}
    # club-level mark (from clubs.json) too: x = league + two amateur clubs is era-true; y has two unmarked clubs
    assert set(sr.double_squad_men(squads, {"corinthians"})) == {"y"}
    rep = Rep()
    sr.check_season_packs(rep, {}, [], {"1889-90": squads}, [], [], [], strict_dupes=True, dual_clubs={"corinthians"})
    assert [e for e in rep.errors if "`x`" in e or "`z`" in e] == []
    assert any("`y`" in e for e in rep.errors)


# ------------------------------------------------------------------------------------------------ on a pack copy
@pytest.fixture
def pack(tmp_path):
    dst = tmp_path / "gamedata"
    packcopy.copy_core(ROOT, dst)  # START-89: core only (shipped start-season packs point at core)
    shutil.copytree(ROOT.parent / "mods" / "language", tmp_path / "mods" / "language")
    return dst


def edit(path, fn):
    data = json.loads(path.read_text(encoding="utf-8"))
    fn(data)
    path.write_text(json.dumps(data, ensure_ascii=False), encoding="utf-8")


def add_season(pack, sid, fn=None, cup=False):
    """A 1889-90 style season in the copy: a League edition of 12 (the 1888-89 members) and an optional cup edition."""
    core = pack / "core"
    src = json.loads((core / "seasons" / "1888-89" / "season.json").read_text(encoding="utf-8"))
    league = next(e for e in src["editions"] if e["competition"] == "football-league")
    season = {"id": sid, "name": sid, "start": f"{sid[:4]}-04-01T04:00:00", "sources": src["sources"],
              "countries": ["england"], "editions": [dict(league, id=f"football-league-{sid}")]}
    if fn:
        fn(season)
    d = core / "seasons" / sid
    d.mkdir()
    (d / "season.json").write_text(json.dumps(season), encoding="utf-8")
    edit(core / "pack.json", lambda m: (m["seasons"].append(sid), m["files"].append(f"seasons/{sid}/season.json")))
    return d


def run(root):
    assign_ids.assign(root, write=True, strict=False)   # numbers for the new records, the temp copy only
    return validate.validate(root)


def errors(root):
    return "\n".join(run(root).errors)


def warnings(root):
    return "\n".join(run(root).warnings)


def test_shipped_core_still_passes_and_a_clean_second_season_too(pack):
    add_season(pack, "1889-90")
    assert errors(pack) == ""


def test_start_outside_the_season_and_missing_calendar(pack):
    add_season(pack, "1889-90", lambda s: s.update(start="1890-04-01T04:00:00"))
    out = errors(pack)
    assert "is not in the season 1889-90 names (year 1889)" in out
    assert "season 1889-90: no `calendar`" in warnings(pack)


def test_pack_seasons_must_be_contiguous(pack):
    add_season(pack, "1890-91")
    assert "are not contiguous" in errors(pack)


def test_edition_id_and_one_edition_per_competition(pack):
    def dup(s):
        s["editions"].append(dict(s["editions"][0], id="football-league-1889-90-b"))
    add_season(pack, "1889-90", dup)
    out = errors(pack)
    assert "2 editions of `football-league`" in out
    assert "id must be `football-league-1889-90`" in out


def test_league_size_must_follow_the_era(pack):
    # 1891-92 has 14 chairs (league-1891-fourteen-clubs); a 12-club edition is the error the card names
    add_season(pack, "1891-92")
    edit(pack / "core" / "pack.json", lambda m: m.update(seasons=["1888-89", "1891-92"]))
    out = errors(pack)
    assert "12 participants, but era `league.topDivisionClubs` is 14" in out


def test_cup_format_rules(pack):
    def cup(s):
        e = dict(s["editions"][0], id="fa-cup-1889-90", competition="fa-cup", participants=["burnley"],
                 format={"qualifyingRounds": 4, "properClubs": 24, "exempt": {"rule": "previous-run", "round": "R9x",
                                                                              "count": -1, "confidence": "placeholder"}})
        s["editions"].append(e)
    add_season(pack, "1889-90", cup)
    out = errors(pack)
    assert "properClubs" in out and "not a power of two" in out
    assert "`R9x` is not a round" in out
    assert "exempt.count" in out and "must be 0 or more" in out


def test_cup_exempt_needs_confidence(pack):
    def cup(s):
        s["editions"].append(dict(s["editions"][0], id="fa-cup-1889-90", competition="fa-cup", participants=["burnley"],
                                  format={"qualifyingRounds": 4, "properClubs": 32,
                                          "exempt": {"rule": "previous-run", "round": "R3", "count": 8}}))
    add_season(pack, "1889-90", cup)
    assert "confidence" in errors(pack)


def test_members_must_be_clubs_and_squad_men_people(pack):
    add_season(pack, "1889-90", lambda s: s["editions"][0]["participants"].append("no-such-club"))
    assert "unknown club `no-such-club`" in errors(pack)
    d = pack / "core" / "seasons" / "1889-90"
    (d / "squads.json").write_text(json.dumps([{"club": "burnley", "players": ["nobody-1900"]}]), encoding="utf-8")
    edit(pack / "core" / "pack.json", lambda m: m["files"].append("seasons/1889-90/squads.json"))
    assert "unknown person `nobody-1900`" in errors(pack)


def test_results_must_belong_to_the_edition_and_be_complete(pack):
    d = add_season(pack, "1889-90")
    res = [{"edition": "football-league-1889-90", "date": "1889-09-07", "home": "burnley", "away": "everton",
            "homeGoals": 1, "awayGoals": 0}]
    (d / "results.json").write_text(json.dumps(res), encoding="utf-8")
    edit(pack / "core" / "pack.json", lambda m: m["files"].append("seasons/1889-90/results.json"))
    out = errors(pack)
    assert "has 1 results, 12 clubs play 132" in out
    res[0]["away"] = "sunderland"
    (d / "results.json").write_text(json.dumps(res), encoding="utf-8")
    assert "`sunderland` is not a participant of `football-league-1889-90`" in errors(pack)


def test_start_season_member_needs_an_xi(pack):
    edit(pack / "core" / "seasons" / "1888-89" / "squads.json",
         lambda d: next(s for s in d if s["club"] == "burnley").update(players=["x"][:0]))
    assert "`burnley` has 0 players in its squad (needs 11)" in errors(pack)


def test_season_history_is_a_known_reference_file(pack):
    d = add_season(pack, "1889-90")
    hist = [{"id": "agm-1889", "kind": "agm", "summary": "All four re-elected.", "clubs": ["burnley", "nowhere-fc"],
             "confidence": "unverified", "sources": ["https://example.org"], "date": "1889-05-30"}]
    (d / "history.json").write_text(json.dumps(hist), encoding="utf-8")
    edit(pack / "core" / "pack.json", lambda m: m["files"].append("seasons/1889-90/history.json"))
    out = errors(pack)
    assert "unknown club `nowhere-fc`" in out
    assert "unknown season file" not in out


def test_history_adjustment_rules(pack):
    d = add_season(pack, "1889-90")
    base = {"id": "adj-1", "kind": "adjustment", "summary": "Two points off.", "clubs": ["burnley"],
            "confidence": "medium", "sources": ["https://example.org"], "edition": "football-league-1889-90", "points": -2}
    bad = [dict(base, points=0, clubs=["burnley", "stoke"]), {k: v for k, v in base.items() if k != "edition"},
           dict(base, kind="other")]
    (d / "history.json").write_text(json.dumps(bad), encoding="utf-8")
    edit(pack / "core" / "pack.json", lambda m: m["files"].append("seasons/1889-90/history.json"))
    out = errors(pack)
    assert "an `adjustment` names exactly one club" in out and "non-zero whole `points`" in out
    assert "an `adjustment` names its edition" in out and "belong to kind `adjustment` only" in out
    (d / "history.json").write_text(json.dumps([base]), encoding="utf-8")
    assert "adjustment" not in errors(pack)


def test_pack_ready_applies_a_sourced_points_adjustment():
    hist = [{"kind": "adjustment", "edition": "football-league-1890-91", "clubs": ["sunderland"], "points": -2}]
    assert pack_ready.adjustments(hist, "1890-91", "football-league") == {"sunderland": -2}
    assert pack_ready.adjustments(hist, "1889-90", "football-league") == {}


def test_shipped_data_unchanged_for_the_old_squad_warning(pack):
    assert "in 2 squads: accrington, burnley" in warnings(pack)   # the 1888-89 copied-roster debt stays a warning


def test_reference_guard_names_the_new_kinds():
    guard = (HERE.parents[1] / "futtoboru-core" / "src" / "test" / "java" / "com" / "rndmodgames" / "futtoboru"
             / "history" / "ReferenceDataGuardTest.java").read_text(encoding="utf-8")
    assert "season_history" in guard and "participants" in guard and "results" in guard


# ------------------------------------------------------------------------------------------------ --pack-ready
def put(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data), encoding="utf-8")


def make_world(tmp_path, with_season=False):
    """docs/data (csv), docs/data/staging, gamedata/core: two clubs a, b play 1889-90 (n(n-1) = 2 results)."""
    data = tmp_path / "docs" / "data"
    st = data / "staging"
    root = tmp_path / "gamedata"
    (data).mkdir(parents=True)
    (data / "results_1889-90.csv").write_text(
        "date,home_id,away_id,home_goals,away_goals,attendance,source\n"
        "1889-09-07,a,b,2,0,,S\n1889-09-14,b,a,1,1,,S\n", encoding="utf-8")
    (data / "league_table_1889-91.csv").write_text(
        "season,pos,club_id,played,won,drawn,lost,gf,ga,points,note,source\n"
        "1889-90,1,a,2,1,1,0,3,1,3,,S\n1889-90,2,b,2,0,1,1,1,3,1,,S\n", encoding="utf-8")
    put(root / "core" / "clubs.json", [{"id": "a"}])
    put(root / "core" / "people.json", [{"id": "m1", "confidence": "unverified", "sources": ["u"]}])
    put(st / "clubs.json", [{"id": "b"}])
    put(st / "people.json", [{"id": "m2", "confidence": "placeholder", "sources": ["u"]}])
    put(st / "seasons" / "1889-90" / "squads.json", [{"club": "a", "players": ["m1", "m2"]}])
    if with_season:
        put(st / "seasons" / "1889-90" / "season.json", {
            "calendar": {"league": {"opens": {}}},
            "editions": [{"competition": "football-league", "participants": ["b", "a"]},
                         {"competition": "fa-cup", "participants": [], "format": {}}]})
    return st, root


def test_pack_ready_reports_blockers(tmp_path):
    st, root = make_world(tmp_path)
    rep = pack_ready.season_report("1889-90", st, root)
    assert rep["members"] == ["a", "b"]
    assert rep["missing_in_core"] == ["b"]
    assert rep["divisions"][0]["results"] == 2 and rep["divisions"][0]["mismatches"] == []
    text = "\n".join(rep["blockers"])
    assert "clubs not in core: b (staged)" in text
    assert "no season.json" in text
    assert "no squad record for: b" in text
    assert rep["below11"] == ["a", "b"] and rep["sourced_pct"] == 50
    assert rep["placeholders"] == 1


def test_pack_ready_with_a_season_json_and_a_table_mismatch(tmp_path):
    st, root = make_world(tmp_path, with_season=True)
    rep = pack_ready.season_report("1889-90", st, root)
    text = "\n".join(rep["blockers"])
    assert "no season.json" not in text and "`calendar`" not in text
    assert "fa-cup edition has no `format`" not in text   # a format object is there (its content is validate's job)
    (tmp_path / "docs" / "data" / "league_table_1889-91.csv").write_text(
        "season,pos,club_id,played,won,drawn,lost,gf,ga,points,note,source\n"
        "1889-90,1,a,2,2,0,0,3,1,4,,S\n1889-90,2,b,2,0,1,1,1,3,1,,S\n", encoding="utf-8")
    rep = pack_ready.season_report("1889-90", st, root)
    assert any("do not reproduce the table" in b for b in rep["blockers"])


def test_pack_ready_cli_exits_zero_and_prints(tmp_path, capsys):
    st, root = make_world(tmp_path)
    assert vs.staging.main(["validate", "--staging", str(st), "--root", str(root), "--pack-ready", "1889-90"]) == 0
    out = capsys.readouterr().out
    assert "== 1889-90: " in out and "BLOCKER" in out and "pack-ready summary" in out
    assert pack_ready.run("1850-51", st, root) == 0
    assert vs.staging.main(["validate", "--staging", str(st), "--root", str(root), "--pack-ready", "all"]) == 0


def test_table_from_results():
    t = pack_ready.table_from_results([{"home_id": "a", "away_id": "b", "home_goals": "3", "away_goals": "1"},
                                       {"home_id": "b", "away_id": "a", "home_goals": "", "away_goals": ""}])
    assert t["a"] == [1, 1, 0, 0, 3, 1, 2] and t["b"] == [1, 0, 0, 1, 1, 3, 0]


# SJ-91: the Second Division (football-league-second) is a League edition too
def _two_divisions(first, second, results=None):
    ed1 = {"id": "football-league-1892-93", "competition": "football-league", "participants": first}
    ed2 = {"id": "football-league-second-1892-93", "competition": "football-league-second", "participants": second}
    seasons = {"1892-93": {"id": "1892-93", "start": "1892-04-01T04:00:00", "editions": [ed1, ed2]}}
    base = [({"parameters": {"league": {"topDivisionClubs": len(first)}}}, "baseline")]
    rep = Rep()
    sr.check_season_packs(rep, seasons, [], {}, results or [], base, [])
    return "\n".join(rep.errors)


def test_second_division_edition_is_complete_and_disjoint():
    a, b = ["a1", "a2", "a3"], ["b1", "b2", "b3"]
    assert _two_divisions(a, b) == ""
    assert "a club sits in both divisions" in _two_divisions(a, ["a1", "b1"])
    res = [{"edition": "football-league-second-1892-93", "home": "b1", "away": "b2"}]
    out = _two_divisions(a, b, [(res, "results.json", "1892-93")])
    assert "League edition `football-league-second-1892-93` has 1 results, 3 clubs play 6" in out


def test_calendar_year_season_id_only_for_inverted_countries():
    """2026-12-04 (D61 PM, Argentina 1893): a `YYYY` season id is valid when every country of the season has an inverted
    countryCalendars entry; YYYY-YY stays required elsewhere, and a YYYY id for a non-inverted country names the rule."""
    def run(season_id, countries, inverted):
        season = {"id": season_id, "start": f"{season_id[:4]}-01-01T04:00:00", "countries": countries,
                  "countryCalendars": [{"country": "argentina", "inverted": inverted}],
                  "editions": [{"id": f"argentine-primera-division-{season_id}", "competition": "argentine-primera-division",
                                "participants": ["a", "b"]}]}
        rep = Rep()
        sr.check_season_packs(rep, {season_id: season}, [], {}, [], [], [])
        return "\n".join(rep.errors)
    assert "season id" not in run("1893", ["argentina"], True)
    assert "calendar-year id" in run("1893", ["argentina"], False)
    assert "calendar-year id" in run("1893", ["argentina", "england"], True)  # england has no inverted calendar
    assert "calendar-year id" in run("1893", [], True)                          # no countries listed
    assert "is not a season id (YYYY-YY)" in run("93", ["argentina"], True)
    assert sr.calendar_year_start("1893-94", {}) is None and sr.start_year("1893-94") == 1893


def test_second_division_size_follows_the_era_when_it_defines_it():
    seasons = {"1892-93": {"id": "1892-93", "start": "1892-04-01T04:00:00", "editions": [
        {"id": "football-league-second-1892-93", "competition": "football-league-second", "participants": ["b1", "b2"]}]}}
    base = [({"parameters": {"league": {"topDivisionClubs": 16, "secondDivisionClubs": 12}}}, "baseline")]
    rep = Rep()
    sr.check_season_packs(rep, seasons, [], {}, [], base, [])
    assert "2 participants, but era `league.secondDivisionClubs` is 12" in "\n".join(rep.errors)


def test_strict_double_squads_scoped_to_the_packs_clubs():
    """PREP-DEDUPE3: a man in two squads is an error only when both clubs play in the season's editions."""
    squads = [{"club": "league-fc", "players": ["x", "y"]}, {"club": "cup-fc", "players": ["x"]},
              {"club": "scottish-fc", "players": ["y"]}]
    season = {"editions": [{"competition": "football-league", "participants": ["league-fc"]},
                           {"competition": "fa-cup", "participants": ["league-fc", "cup-fc"]}]}
    assert sr.promoted_clubs(season) == {"league-fc", "cup-fc"} and sr.promoted_clubs(None) == set()
    assert set(sr.double_squad_men(squads, promoted=sr.promoted_clubs(season))) == {"x"}
    rep = Rep()
    sr.check_season_packs(rep, {"1889-90": season}, [], {"1889-90": squads}, [], [], [], strict_dupes=True)
    dupes = [e for e in rep.errors if "squads" in e]
    assert len(dupes) == 1 and "`x`" in dupes[0]
    assert any("`y`" in w for w in rep.warnings)
