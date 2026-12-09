"""PACK-GATE: gate conditions measured on a tiny fixture staging/core, never the real data."""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import pack_gate  # noqa: E402

SEASON = "1892-93"


def _w(path: Path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data), encoding="utf-8")


def _fixture(tmp_path: Path, positions=False, economy=False):
    staging = tmp_path / "docs" / "data" / "staging"
    core_root = tmp_path / "gamedata"
    men = [f"man{i}-1865" for i in range(12)]
    people = [{"id": m, "firstName": "A", "lastName": str(i), "born": "1865-05-%02d" % (i + 1) if i < 8 else "1865",
               "country": "england", "confidence": "unverified" if i < 11 else "placeholder",
               "sources": ["http://x"]} for i, m in enumerate(men)]
    _w(staging / "people.json", people)
    _w(staging / "clubs.json", [{"id": "blackburn-rovers", "name": "Blackburn Rovers"}])
    _w(staging / "grounds.json", [{"id": "ewood", "name": "Ewood", "capacity": 20000}])
    _w(staging / "places.json", [{"id": "blackburn", "name": "Blackburn"}])
    _w(staging / "seasons" / SEASON / "squads.json", [{"club": "blackburn-rovers", "ground": "ewood", "players": men}])
    _w(staging / "seasons" / SEASON / "season.json", {"editions": [
        {"id": "football-league-1892-93", "competition": "football-league", "participants": ["blackburn-rovers"]}]})
    _w(staging / "era" / "events.json", [
        {"id": "r1", "kind": "rule", "effective": "1892-09-01", "effects": [{"param": "p"}]},
        {"id": "r2", "kind": "rule", "effective": "1892-10-01", "effects": []},
        {"id": "r3", "kind": "rule", "effective": "1895-01-01", "effects": []},
        {"id": "a1", "kind": "authority", "effective": "1892-10-01", "effects": []}])
    if positions:
        _w(staging / "proposed" / "positions_R-701.json",
           [{"person": m, "season": SEASON, "club": "blackburn-rovers", "position": "forward"} for m in men])
    if economy:
        _w(staging / "seasons" / SEASON / "economy_provenance.json", {
            f: {"league": {k: {"status": "sourced"} for k in fields}}
            for f, fields in (("economy", ["leagueAdmissionPence", "prizeMoneyPence"]), ("contracts", ["seasonWageMin", "seasonWageMax"]))})
    return staging, core_root


def test_thresholds_cover_the_d61_table():
    t = pack_gate.THRESHOLDS
    assert (t["G2.births"]["L1"], t["G2.births"]["L2"], t["G2.births"]["L3"]) == (50, 70, 85)
    assert (t["G2.positions"]["L1"], t["G2.positions"]["L2"], t["G2.positions"]["L3"]) == (60, 90, 100)
    assert (t["G2.placeholder"]["L1"], t["G2.placeholder"]["L2"], t["G2.placeholder"]["L3"]) == (10, 3, 0)
    assert (t["G1.capacity"]["L1"], t["G1.capacity"]["L2"]) == (80, 100)
    assert t["G2.sourced"]["L1"] == 99 and t["G3.rules"]["L3"] == 100


def test_exact_birth_and_placeholder_rules():
    assert pack_gate.exact_birth({"born": "1865-05-02"})
    assert not pack_gate.exact_birth({"born": "1865"})
    assert not pack_gate.exact_birth({"born": "1865-01-01"})
    assert pack_gate.is_placeholder({"id": "x-1865", "born": "1865", "confidence": "unverified"})
    assert pack_gate.is_placeholder({"id": "y-1870", "born": "1870-02-02", "confidence": "placeholder"})
    # a legacy -1865 id whose birth was corrected is not a placeholder
    assert not pack_gate.is_placeholder({"id": "john-gillespie-1865", "born": "1873", "confidence": "unverified"})
    assert not pack_gate.is_placeholder({"id": "y-1870", "born": "1870-02-02", "confidence": "unverified"})


def test_town_present_matches_prefix():
    places = [{"id": "blackburn", "name": "Blackburn"}]
    assert pack_gate.town_present("blackburn-rovers", "Blackburn Rovers", places)
    assert not pack_gate.town_present("bolton-wanderers", "Bolton Wanderers", places)


def test_calendar_year_season_window_and_listing(tmp_path):
    """PACKS_ROADMAP item 3: an Argentine calendar-year season is gated Jan-Dec and listed when its season.json is inverted."""
    assert pack_gate.window("1893") == ("1893-01-01", "1893-12-31")
    assert pack_gate.window("1892-93") == ("1892-07-01", "1893-06-30")
    staging = tmp_path / "staging"
    _w(staging / "seasons" / "1893" / "season.json", {"id": "1893", "countryCalendars": [{"country": "argentina", "inverted": True}]})
    _w(staging / "seasons" / "1894" / "season.json", {"id": "1894"})
    assert pack_gate.calendar_seasons(staging) == ["1893"]


def test_void_row_rule():
    """Results rows that are not matches of the printed table (LATAM leagues, 5 Dec)."""
    import pack_ready
    v = pack_ready._void_row
    assert v({"home_goals": "", "source": "SRC:x;printed 1:1; annulled on 17 July"})
    assert v({"home_goals": "", "source": "SRC:x;awarded to a (wp-lp); Alumni withdrew; annulled on 28 April"})
    assert not v({"home_goals": "", "source": "SRC:x;awarded to a (wp-lp as printed), no score"})
    assert not v({"home_goals": "", "source": "SRC:x;abandoned at 85', awarded to b"})
    assert v({"home_goals": "", "source": "SRC:x;not played (nao realizado)"})
    assert not v({"home_goals": "4", "source": "SRC:x;asked for the result to be annulled; the league upheld it"})
    assert not v({"home_goals": "", "source": "SRC:x;replay at River Plate of the annulled 26 Oct match; score not printed"})
    assert not v({"home_goals": "", "source": "SRC:x;continuation of the match suspended at 42 on 1922-12-24"})
    assert v({"home_goals": "", "source": "SRC:x;suspended, then continued or played again: printed 0:1 at suspension"})
    assert not v({"home_goals": "", "source": "SRC:x;decided on points for a (printed 1-1 when suspended at 44)"})
    assert v({"home_goals": "", "source": "SRC:x;first part of a suspended match (printed 0-1); the continuation row follows"})


def test_argentine_division_files():
    import pack_ready
    sj = {"editions": [{"competition": "argentine-primera-division"}]}
    assert pack_ready.divisions_of("1893", sj) == [("argentine-primera-division", "_argentina")]
    both = {"editions": [{"competition": "argentine-primera-division"}, {"competition": "uruguayan-primera-division"}]}
    assert pack_ready.divisions_of("1900", both) == [("argentine-primera-division", "_argentina"),
                                                     ("uruguayan-primera-division", "_uruguay")]


def test_measure_on_fixture(tmp_path):
    staging, core_root = _fixture(tmp_path)
    m = pack_gate.measure(SEASON, staging, core_root)
    assert m["G1.grounds"] == 100.0 and m["G1.capacity"] == 100.0 and m["G1.towns"] == 100.0
    assert m["G2.births"] == round(100 * 8 / 12, 1)
    assert m["G2.placeholder"] == round(100 * 4 / 12, 1)  # the 4 year-only -1865 men, one of them also marked placeholder
    assert m["G2.positions"] == 0.0 and m["G2.economy"] == 0
    assert m["G3.rules"] == 50.0 and m["_detail"]["rule_events"] == 2  # 1895 rule and the authority event are outside


def test_optional_files_raise_positions_and_economy(tmp_path):
    staging, core_root = _fixture(tmp_path, positions=True, economy=True)
    m = pack_gate.measure(SEASON, staging, core_root)
    assert m["G2.positions"] == 100.0 and m["G2.economy"] == 1


def test_economy_inherited_item_keeps_the_gate_at_inherit(tmp_path):
    staging, core_root = _fixture(tmp_path, economy=True)
    p = staging / "seasons" / SEASON / "economy_provenance.json"
    rows = json.loads(p.read_text(encoding="utf-8"))
    rows["economy"]["league"]["prizeMoneyPence"]["status"] = "inherited"
    _w(p, rows)
    assert pack_gate.measure(SEASON, staging, core_root)["G2.economy"] == 0


def test_levels_and_fail_without_data(tmp_path):
    staging, core_root = _fixture(tmp_path, positions=True, economy=True)
    res = pack_gate.evaluate(SEASON, staging, core_root)
    by = {c["key"]: c for c in res["conditions"]}
    assert by["G2.positions"]["pass"] == {"L1": True, "L2": True, "L3": True}
    assert by["G3.rules"]["pass"]["L1"] is False  # one of two rule events has no effects
    assert res["gates"]["G3"] == "none" and res["level"] == "none"
    assert by["G1.men14"]["pass"]["L1"] is None  # not required at L1


def test_empty_staging_reaches_nothing_and_renders(tmp_path):
    res = pack_gate.evaluate(SEASON, tmp_path / "s", tmp_path / "c")
    assert res["level"] == "none"
    text = "\n".join(pack_gate.render(res, "L1"))
    assert "highest level reached: none" in text and "FAIL" in text
    assert pack_gate.summary_line(res).startswith(SEASON)


def test_main_json_and_all(tmp_path, capsys):
    staging, core_root = _fixture(tmp_path)
    assert pack_gate.main([SEASON, "--json", "--staging", str(staging), "--core-root", str(core_root)]) == 0
    assert json.loads(capsys.readouterr().out)["season"] == SEASON
    assert pack_gate.main(["--all", "--staging", str(staging), "--core-root", str(core_root)]) == 0
    assert len(capsys.readouterr().out.strip().splitlines()) == len(pack_gate.pack_ready.SEASONS)


def test_rows_reads_wrapped_sidecars(tmp_path):
    """R-701/R-710 positions are {"_comment", "rows"}; the gate read them as empty (0% positions) before 2026-12-04."""
    f = tmp_path / "positions_1892-94.json"
    f.write_text(json.dumps({"_comment": "x", "rows": [{"person": "a", "season": "1892-93", "position": "goalkeeper"}]}),
                 encoding="utf-8")
    assert pack_gate._rows(f) == [{"person": "a", "season": "1892-93", "position": "goalkeeper"}]
    g = tmp_path / "plain.json"
    g.write_text(json.dumps([{"person": "b"}]), encoding="utf-8")
    assert pack_gate._rows(g) == [{"person": "b"}]


def test_capacity_reads_every_ground_history_file(tmp_path):
    """A capacity row in a later sidecar (ground_history_R-742.json) counts like one in R-703's file."""
    staging, core_root = _fixture(tmp_path)
    _w(staging / "grounds.json", [{"id": "ewood", "name": "Ewood"}])  # no capacity on the ground itself
    assert pack_gate.measure(SEASON, staging, core_root)["G1.capacity"] == 0.0
    _w(staging / "proposed" / "ground_history_R-742.json", [{"ground": "ewood", "season": SEASON, "capacity": 8000}])
    assert pack_gate.measure(SEASON, staging, core_root)["G1.capacity"] == 100.0


def test_club_town_sidecar_links_a_club_to_its_place():
    """R-718: notts-county's town is `nottingham`; the name-prefix match cannot see it, the sourced sidecar can."""
    places = [{"id": "nottingham", "name": "Nottingham"}, {"id": "blackburn", "name": "Blackburn"}]
    assert not pack_gate.town_present("notts-county", "Notts County", places)
    assert pack_gate.town_present("notts-county", "Notts County", places, {"notts-county": "nottingham"})
    assert not pack_gate.town_present("notts-county", "Notts County", places, {"notts-county": "lenton"})  # place must exist
    assert pack_gate.town_present("blackburn-rovers", "Blackburn Rovers", places, {})


def test_generated_counts_at_l1_l2_but_not_at_l3(tmp_path):
    staging, core_root = _fixture(tmp_path)  # 12 men, 8 exact births, no ratings
    res = pack_gate.evaluate(SEASON, staging, core_root)
    by = {c["key"]: c for c in res["conditions"]}
    assert by["G2.births"]["measured"] < 70 and by["G2.births"]["generated"] == 100.0
    assert by["G2.births"]["pass"] == {"L1": True, "L2": True, "L3": False}  # L3 counts sourced only
    assert by["G2.ratings"]["measured"] == 0.0 and by["G2.ratings"]["pass"] == {"L1": None, "L2": True, "L3": False}
    assert by["G2.placeholder"]["pass"]["L2"] is True and by["G2.placeholder"]["pass"]["L3"] is False
    text = "\n".join(pack_gate.render(res, "L2"))
    assert "66.7% / 100%" in text  # both shares in the table


def test_generated_never_replaces_a_sourced_value():
    import gen_fill
    assert gen_fill.birth_for({"id": "a", "born": "1866-11-26"}, SEASON) is None  # sourced exact date kept
    b = gen_fill.birth_for({"id": "a", "born": "1866"}, SEASON)
    assert b.startswith("1866-") and len(b) == 10 and not b.endswith("-01-01")  # the sourced year is kept
    assert gen_fill.birth_for({"id": "a", "born": "1865"}, SEASON) == gen_fill.birth_for({"id": "a", "born": "1865"}, SEASON)


def test_squad_under_11_is_topped_up_at_l2_not_l3(tmp_path):
    staging, core_root = _fixture(tmp_path)
    sq = staging / "seasons" / SEASON / "squads.json"
    rows = json.loads(sq.read_text(encoding="utf-8"))
    rows[0]["players"] = rows[0]["players"][:6]
    _w(sq, rows)
    by = {c["key"]: c for c in pack_gate.evaluate(SEASON, staging, core_root)["conditions"]}
    assert by["G1.men11"]["generated"] == 100.0
    assert by["G1.men11"]["pass"]["L2"] is True and by["G1.men11"]["pass"]["L3"] is False


def test_rule_in_force_admission_counts_as_sourced_economy(tmp_path):
    staging, core_root = _fixture(tmp_path, economy=True)
    p = staging / "seasons" / SEASON / "economy_provenance.json"
    rows = json.loads(p.read_text(encoding="utf-8"))
    rows["economy"]["league"]["leagueAdmissionPence"] = {"status": "rule-in-force", "source": "1890 annual meeting"}
    _w(p, rows)
    assert pack_gate.measure(SEASON, staging, core_root)["G2.economy"] == 1


def test_generated_positions_count_at_l2_not_l3(tmp_path):
    staging, core_root = _fixture(tmp_path)  # no positions sidecar
    by = {c["key"]: c for c in pack_gate.evaluate(SEASON, staging, core_root)["conditions"]}
    assert by["G2.positions"]["measured"] == 0.0 and by["G2.positions"]["generated"] == 100.0
    assert by["G2.positions"]["pass"] == {"L1": True, "L2": True, "L3": False}


def _no_capacity(staging):
    _w(staging / "grounds.json", [{"id": "ewood", "name": "Ewood"}])


def test_generated_capacity_counts_at_l2_not_l3_and_sourced_is_kept(tmp_path):
    staging, core_root = _fixture(tmp_path)
    by = {c["key"]: c for c in pack_gate.evaluate(SEASON, staging, core_root)["conditions"]}
    assert by["G1.capacity"]["measured"] == 100.0 and by["G1.capacity"]["generated"] == 100.0  # sourced 20000 kept
    assert pack_gate.measure(SEASON, staging, core_root)["_detail"]["capacity_generated_by"] == {"record": 0, "stands": 0, "baseline": 0}
    _no_capacity(staging)
    res = pack_gate.evaluate(SEASON, staging, core_root)
    by = {c["key"]: c for c in res["conditions"]}
    assert by["G1.capacity"]["measured"] == 0.0 and by["G1.capacity"]["generated"] == 100.0
    assert by["G1.capacity"]["pass"] == {"L1": True, "L2": True, "L3": False}
    assert res["detail"]["capacity_generated_by"]["baseline"] == 1
    assert "0% / 100%" in "\n".join(pack_gate.render(res, "L2"))


def test_generated_capacity_basis_record_then_stands_then_baseline():
    import gen_fill
    rows = [{"ground": "g", "season": SEASON, "capacity": None, "recordGate": [{"crowd": 12000, "date": "1891"},
                                                                              {"crowd": 99999, "date": "1950"}]}]
    rec = gen_fill.record_attendance(rows, "g", SEASON)
    assert rec == 12000  # the 1950 crowd is after the season
    cap, basis = gen_fill.capacity_for("g", SEASON, record=rec)
    assert basis == "record" and 12000 <= cap <= 15500 and cap % 500 == 0
    assert gen_fill.stand_total([{"ground": "g", "season": SEASON, "stands": {"a": 3000, "b": 2200}}], "g", SEASON) == 5200
    cap, basis = gen_fill.capacity_for("g", SEASON, stands=5200)
    assert basis == "stands" and cap == 5500
    cap, basis = gen_fill.capacity_for("g", SEASON, size="small")
    assert basis == "baseline" and 3000 <= cap <= 5000
    assert gen_fill.capacity_for("g", SEASON, record=rec) == gen_fill.capacity_for("g", SEASON, record=rec)  # deterministic


def test_conflict_flagged_record_rows_are_ignored():
    """H03-DATA: two printed figures for one record (a staged conflict) decide nothing: neither the larger nor the smaller
    one floors the capacity; an unflagged row and the core record still count."""
    import gen_fill
    rows = [{"ground": "g", "conflict": True, "recordGate": [{"crowd": 62522, "date": "1929-03-02"}]},
            {"ground": "g", "recordGate": [{"crowd": 61783, "date": "1929-03-02", "conflict": True}]}]
    assert gen_fill.record_attendance(rows, "g", "1965-66") is None
    rows.append({"ground": "g", "recordGate": [{"crowd": 30000, "date": "1950"}]})
    assert gen_fill.record_attendance(rows, "g", "1965-66") == 30000
    core = {"recordGate": {"attendance": 40000, "date": "1960-01-09"}}
    assert gen_fill.record_attendance(rows, "g", "1965-66", core) == 40000


def test_ground_history_record_drives_the_pack_gate_basis(tmp_path):
    staging, core_root = _fixture(tmp_path)
    _no_capacity(staging)
    _w(staging / "proposed" / "ground_history_R-1.json", [{"ground": "ewood", "season": SEASON, "capacity": None,
                                                           "recordGate": [{"crowd": 18000, "date": "1892-03-01"}]}])
    assert pack_gate.measure(SEASON, staging, core_root)["_detail"]["capacity_generated_by"]["record"] == 1
    _w(staging / "proposed" / "ground_history_R-1.json", [{"ground": "ewood", "season": SEASON, "capacity": 16000}])
    m = pack_gate.measure(SEASON, staging, core_root)  # a sourced row wins: nothing generated
    assert m["G1.capacity"] == 100.0 and m["_detail"]["capacity_generated_by"]["record"] == 0


def _econ_status(staging, **over):
    p = staging / "seasons" / SEASON / "economy_provenance.json"
    rows = json.loads(p.read_text(encoding="utf-8"))
    for field, status in over.items():
        f = "economy" if field in ("leagueAdmissionPence", "prizeMoneyPence") else "contracts"
        rows[f]["league"][field]["status"] = status
    _w(p, rows)


def test_economy_filled_counts_at_l2_not_l3(tmp_path):
    staging, core_root = _fixture(tmp_path, economy=True)
    _econ_status(staging, prizeMoneyPence="inherit-sourced", seasonWageMin="generated")
    by = {c["key"]: c for c in pack_gate.evaluate(SEASON, staging, core_root)["conditions"]}
    assert by["G2.economy"]["measured"] == 0 and by["G2.economy"]["generated"] == 1
    assert by["G2.economy"]["pass"] == {"L1": True, "L2": True, "L3": False}
    _econ_status(staging, prizeMoneyPence="inherited")  # plain inherited is not enough at L2
    by = {c["key"]: c for c in pack_gate.evaluate(SEASON, staging, core_root)["conditions"]}
    assert by["G2.economy"]["generated"] == 0 and by["G2.economy"]["pass"]["L2"] is False


def test_generated_ground_carried_forward_and_counted_as_generated(tmp_path):
    """GEN-GROUNDS: a member club with no ground takes its last printed ground, labelled; the sourced share stays low."""
    import fill_grounds
    staging, core_root = _fixture(tmp_path)
    prior = {"1891-92": [{"club": "blackburn-rovers", "ground": "ewood", "players": []}],
             "1892-93": [{"club": "blackburn-rovers", "players": []}]}
    assert pack_gate.gen_fill.carried_ground("blackburn-rovers", "1892-93", prior) == ("ewood", "1891-92")
    assert pack_gate.gen_fill.carried_ground("nobody", "1892-93", prior) is None
    side = [{"club": "x", "ground": "g", "seasons": ["1893-94"]}]
    assert pack_gate.gen_fill.carried_ground("x", "1894-95", {}, side) == ("g", "1893-94")
    assert pack_gate.gen_fill.carried_ground("x", "1892-93", {}, side) is None
    sq = staging / "seasons" / SEASON / "squads.json"
    rows = json.loads(sq.read_text(encoding="utf-8"))
    rows[0].pop("ground")
    sq.write_text(json.dumps(rows), encoding="utf-8")
    _w(staging / "seasons" / "1891-92" / "squads.json", [{"club": "blackburn-rovers", "ground": "ewood", "players": []}])
    m = pack_gate.measure(SEASON, staging, core_root)
    assert m["G1.grounds"] == 0.0 and m["_gen"]["G1.grounds"] == 0.0
    assert fill_grounds.fill(SEASON, staging, core_root, write=True) == [("blackburn-rovers", "ewood", "1891-92")]
    m = pack_gate.measure(SEASON, staging, core_root)
    assert m["G1.grounds"] == 0.0 and m["_gen"]["G1.grounds"] == 100.0
    assert m["_detail"]["grounds_generated"] == ["blackburn-rovers"]
    assert fill_grounds.fill(SEASON, staging, core_root, write=True) == []  # idempotent
    later = {"1902-03": [{"club": "y", "ground": "stj"}]}  # no earlier ground: the nearest later one is carried back
    assert pack_gate.gen_fill.carried_ground("y", "1901-02", later) == ("stj", "1902-03")
    assert "carried back" in pack_gate.gen_fill.ground_note("1902-03", "1901-02")


def test_continental_opponents_are_out_of_scope_and_listed(tmp_path):
    staging, core_root = _fixture(tmp_path)
    sdir = staging / "seasons" / SEASON
    _w(staging / "clubs.json", [{"id": "blackburn-rovers", "name": "Blackburn Rovers", "country": "england"},
                                {"id": "cardiff-city", "name": "Cardiff City", "country": "wales"},
                                {"id": "hamburg", "name": "Hamburg", "country": "germany"}])
    _w(sdir / "season.json", {"countries": ["england"], "editions": [
        {"id": "football-league-1892-93", "competition": "football-league", "participants": ["blackburn-rovers", "cardiff-city"]},
        {"id": "european-cup-1892-93", "competition": "european-cup", "participants": ["hamburg"]}]})
    d = pack_gate.measure(SEASON, staging, core_root)["_detail"]
    # Hamburg only through the European edition: out; Cardiff plays in the League: stays in scope
    assert d["out_of_scope"] == ["hamburg"]
    assert d["clubs"] == 2
    res = pack_gate.evaluate(SEASON, staging, core_root)
    assert any("out_of_scope" in line and "hamburg" in line for line in pack_gate.render(res))


def test_wartime_seasons_are_history_only(tmp_path):
    staging, core_root = _fixture(tmp_path)
    assert pack_gate.is_history_only("1916-17", {})  # wartime, by the pack_ready list
    assert not pack_gate.is_history_only(SEASON, {})
    assert pack_gate.is_history_only(SEASON, {"historyOnly": True})  # from data
    assert not pack_gate.is_history_only("1916-17", {"historyOnly": False})
    _w(staging / "seasons" / SEASON / "season.json", {"historyOnly": True, "editions": [
        {"id": "e", "competition": "football-league", "participants": ["blackburn-rovers"]}]})
    m = pack_gate.measure(SEASON, staging, core_root)
    for k in pack_gate.HISTORY_SKIP:
        assert m[k] is None
    res = pack_gate.evaluate(SEASON, staging, core_root)
    for c in res["conditions"]:
        if c["key"] in pack_gate.HISTORY_SKIP:
            assert all(v is None for v in c["pass"].values())
    assert sum("history-only" in line for line in pack_gate.render(res)) == len(pack_gate.HISTORY_SKIP)


def test_foreign_squad_clubs_without_a_competition_are_out_of_scope(tmp_path):
    """GATE-SCOPE2: a staged foreign champion (squad only, in no edition) is out of scope; Welsh league clubs, unknown countries stay."""
    staging, core_root = _fixture(tmp_path)
    sdir = staging / "seasons" / SEASON
    _w(staging / "clubs.json", [{"id": "blackburn-rovers", "name": "Blackburn Rovers", "country": "england"},
                                {"id": "cardiff-city", "name": "Cardiff City", "country": "wales"},
                                {"id": "hamburg", "name": "Hamburg", "country": "germany"},
                                {"id": "nowhere-fc", "name": "Nowhere", "country": ""}])
    _w(sdir / "season.json", {"countries": ["england"], "editions": [
        {"id": "football-league-1892-93", "competition": "football-league", "participants": ["blackburn-rovers", "cardiff-city"]}]})
    _w(sdir / "squads.json", [{"club": "blackburn-rovers", "players": []}, {"club": "cardiff-city", "players": []},
                              {"club": "hamburg", "players": []}, {"club": "nowhere-fc", "players": []}])
    m = pack_gate.measure(SEASON, staging, core_root)
    assert m["_detail"]["out_of_scope"] == ["hamburg"]
    assert m["_detail"]["clubs"] == 2  # G1.core still counts every league participant, Cardiff included


def test_history_only_is_an_allowed_season_field():
    import validate
    assert validate.SPECS["season"]["historyOnly"] == ("bool", False)


def test_points_systems():
    """Peru printed 3-2-1 (and 3-1-0 in 1944) points; a "lost N point" note is a sourced deduction (R-852 editions)."""
    import pack_ready
    a = dict(club_id="a", played="2", won="1", drawn="1", lost="0", gf="3", ga="1", points="5", note="")
    b = dict(club_id="b", played="2", won="0", drawn="1", lost="1", gf="1", ga="3", points="3", note="")
    assert pack_ready.table_problems([a, b], "peruvian-primera-division") == []
    assert pack_ready.table_problems([a, b]) != []
    c = dict(b, points="0", note="printed: lost 1 point for a walkover")
    assert pack_ready.table_problems([dict(a, points="3"), c]) == []


def test_noted_deduction_in_results_comparison():
    """A table row whose note prints a deduction may show fewer points than its results give (Argentina 1941)."""
    import pack_ready
    from pathlib import Path
    import tempfile, csv
    with tempfile.TemporaryDirectory() as d:
        root = Path(d)
        (root / "staging").mkdir()
        with open(root / "results_1941_argentina.csv", "w", newline="", encoding="utf-8") as f:
            w = csv.writer(f); w.writerow(["season", "date", "home_id", "home_goals", "away_goals", "away_id", "note"])
            w.writerow(["1941", "", "a", "2", "0", "b", ""]); w.writerow(["1941", "", "b", "1", "0", "a", ""])
        with open(root / "league_table_1941_argentina.csv", "w", newline="", encoding="utf-8") as f:
            w = csv.writer(f)
            w.writerow(["season", "pos", "club_id", "played", "won", "drawn", "lost", "gf", "ga", "points", "note", "source"])
            w.writerow(["1941", "1", "a", "2", "1", "0", "1", "2", "1", "2", "", ""])
            w.writerow(["1941", "2", "b", "2", "1", "0", "1", "1", "2", "0", "2 points deducted for bribery", ""])
        out = pack_ready.division_report(root, "1941", "_argentina", "argentine-primera-division", {})
        assert out["mismatches"] == []


def test_peru_three_one_zero():
    import pack_ready
    a = dict(club_id="a", played="2", won="1", drawn="1", lost="0", gf="3", ga="1", points="4", note="")
    b = dict(club_id="b", played="2", won="0", drawn="1", lost="1", gf="1", ga="3", points="1", note="")
    assert pack_ready.table_problems([a, b], "peruvian-primera-division") == []


def test_lp_wp_award_counts():
    """RSSSF prints an unplayed match credited on points as "lp:wp" (Argentina 1958): an award, it counts."""
    import pack_ready
    r = {"home_goals": "", "away_goals": "", "source": "SRC:x;not played (printed lp:wp); River Plate 2 points deducted"}
    assert pack_ready._void_row(r) is False


def test_not_counted_row_is_void():
    """A scoreless row the note says the printed table does not count is not a match (Rio 1971 double forfeit)."""
    import pack_ready
    r = {"home_goals": "", "away_goals": "", "source": "SRC:x; final phase; both teams forfeited; not counted in the printed table"}
    assert pack_ready._void_row(r) is True


def test_main_takes_a_staged_start_season_outside_the_pack_list(tmp_path, capsys):
    """START65-03: `pack_gate.py 1965-66 --profile T1` is accepted when staging holds that season folder."""
    staging, core_root = _fixture(tmp_path)
    _w(staging / "seasons" / "1965-66" / "season.json", {"season": "1965-66", "editions": []})
    assert "1965-66" in pack_gate.staged_seasons(staging)
    assert pack_gate.main(["1965-66", "--profile", "T1", "--json", "--staging", str(staging), "--core-root", str(core_root)]) == 0
    assert json.loads(capsys.readouterr().out)["season"] == "1965-66"


def test_a_leagueless_season_is_judged_on_its_clubs_not_league_members_tables_or_results(tmp_path):
    """ARG-PLAY-8b: a season whose editions hold no league (Argentina 1890) fields the clubs with a squad; no league
    table, results or edition is asked for, news-only press notes are not rules to code; a league season is unchanged."""
    staging, core_root = _fixture(tmp_path, positions=True, economy=True)
    _w(core_root / "core" / "clubs.json", [{"id": "blackburn-rovers", "name": "Blackburn Rovers"}])
    sj = staging / "seasons" / SEASON / "season.json"
    league = pack_gate.pack_ready.season_report(SEASON, staging, core_root)
    assert not league["leagueless"] and any("league_table" in b or "reference table" in b for b in league["blockers"])
    _w(sj, {"editions": [], "countryCalendars": [{"country": "england", "inverted": True, "league": {"opens": {"onOrAfter": "04-12"}}}]})
    _w(staging / "era" / "events.json", [
        {"id": "r1", "kind": "rule", "effective": "1892-09-01", "effects": [{"param": "p"}]},
        {"id": "press", "kind": "rule", "effective": "1892-10-01", "effects": [], "message": {"newsOnly": True}}])
    rep = pack_gate.pack_ready.season_report(SEASON, staging, core_root)
    assert rep["leagueless"] and rep["divisions"] == [] and rep["members"] == ["blackburn-rovers"]
    assert rep["blockers"] == [] and rep["missing_in_core"] == []
    m = pack_gate.measure(SEASON, staging, core_root)
    assert m["G1.core"] == 100.0 and m["G1.grounds"] == 100.0 and m["G3.rules"] == 100.0 and m["_detail"]["rule_events"] == 1
    # cups only is leagueless too; a season.json without `editions`, or with a league edition, is not
    assert pack_gate.pack_ready.is_leagueless({"editions": [{"competition": "fa-cup"}]})
    assert not pack_gate.pack_ready.is_leagueless({}) and not pack_gate.pack_ready.is_leagueless(None)
    assert not pack_gate.pack_ready.is_leagueless({"editions": [{"competition": "football-league"}]})
