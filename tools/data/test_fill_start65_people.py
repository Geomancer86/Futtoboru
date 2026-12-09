"""START65-04: every 1965-66 England + Scotland club has a Manager and a chairman, sourced or labelled generated."""
import json
import sys
from datetime import date
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import fill_start65_people as fp  # noqa: E402

STG = fp.STAGING


def _read(p):
    return json.loads(Path(p).read_text(encoding="utf-8"))


def _state():
    setup = {r["club"]: r for r in _read(STG / "proposed" / fp.SETUP)}
    people = {p["id"]: p for p in _read(STG / "people.json")}
    return setup, people


def test_all_129_clubs_have_manager_and_chairman():
    setup, people = _state()
    clubs = fp.clubs_of(_read(STG / "seasons" / fp.SEASON / "season.json"))
    assert len(clubs) == 129 and set(setup) == set(clubs)
    for c, r in setup.items():
        assert r["manager"] in people and r["chairman"] in people and r["manager"] != r["chairman"]
        for post in ("manager", "chairman"):
            assert r[f"{post}Source"]["kind"] in ("sourced", "generated")
            if r[f"{post}Source"]["kind"] == "generated":
                p = people[r[post]]
                assert p["generated"] is True and p["confidence"] == "placeholder" and "START65-04" in p["notes"]
                assert r[f"{post}Source"]["confidence"] == "placeholder"


def test_sourced_managers_kept_by_name_as_printed():
    setup, people = _state()
    rows = fp._rows(fp.PROPOSED, fp.MANAGER_FILES)
    n = 0
    for c, r in setup.items():
        if r["managerSource"]["kind"] != "sourced":
            continue
        n += 1
        chosen, _ = fp.pick(rows[c])
        m = people[r["manager"]]
        assert f"{m['firstName']} {m['lastName']}" == chosen["nameAsPrinted"]
        assert "generated" not in m and r["managerSource"]["sources"] == chosen["source"]
    assert n == 109 and sum(1 for r in setup.values() if r["managerSource"]["kind"] == "generated") == 20


def test_overlap_rule_decides_only_on_printed_dates():
    row = lambda n, f, t: {"nameAsPrinted": n, "from": f, "to": t}  # noqa: E731
    # a full date or a month fixes the day
    assert fp.pick([row("A", "1 July 1964", "27 December 1965"), row("B", "27 December 1965", "1970")])[0]["nameAsPrinted"] == "A"
    assert fp.pick([row("A", "13 December 1961", "11 August 1965"), row("B", "16 August 1965", "10 April 1966")])[0]["nameAsPrinted"] == "B"
    assert fp.pick([row("A", "November 1964", "September 1965"), row("B", "September 1965", "November 1968")]) == (
        row("A", "November 1964", "September 1965"), None)
    # bare years overlap the start: first row kept, ambiguity noted
    pick, note = fp.pick([row("A", "1963", "1965"), row("B", "1965", "1970")])
    assert pick["nameAsPrinted"] == "A" and "do not decide" in note and "B (1965 to 1970)" in note
    assert fp.status(row("X", "1 January 1966", None), date(1965, 8, 21)) == "no"
    setup, _ = _state()
    for c in ("afc-bournemouth", "southend-united", "wrexham"):
        assert "ambiguity" in setup[c]["managerSource"]
    for c in ("wolverhampton-wanderers", "bury", "small-heath"):
        assert "ambiguity" not in setup[c]["managerSource"]


def test_east_stirlingshire_is_a_secretary_not_a_manager():
    setup, people = _state()
    r = setup["east-stirlingshire"]
    assert r["managerSource"]["kind"] == "generated" and r["managerPost"] == "secretary"
    assert "secretary" in people[r["manager"]]["notes"]
    assert sum(1 for x in setup.values() if x["managerPost"] == "secretary") == 2


def test_scot65_no_manager_and_part_year_rows_stay_unset():
    """SCOT65-DATA: Queen's Park (no head coach until 1975-76) is a secretary post like East Stirlingshire; a part-year
    row sets nobody (Albion Rovers: Telfer / Flavell, MGR-DECIDED), Hiddleston is a chairman NOTE only; full-cover rows set the man."""
    setup, people = _state()
    qp = setup["queens-park"]
    assert qp["managerPost"] == "secretary" and qp["managerSource"]["kind"] == "generated" and "noManager" in qp["managerSource"]
    ar = setup["albion-rovers"]
    assert ar["managerSource"]["kind"] == "generated" and "unset" in ar["managerSource"]
    assert {r["name"] for r in ar["managerSource"]["heldBackRows"]} == {"Bobby Flavell", "Willie Telfer"}
    tl = setup["third-lanark"]
    # Evans "1964-65" does not cover 1965-66 and Hiddleston has no printed start day: unset, both rows recorded
    assert tl["managerSource"]["kind"] == "generated" and "does not cover 1965-66" in tl["managerSource"]["unset"]
    assert {r["name"] for r in tl["managerSource"]["heldBackRows"]} == {"Bobby Evans", "Bill Hiddleston"}
    # Shearer 1965-66 is a part-year row with no start month: unset like Albion Rovers
    qs = setup["queen-of-the-south"]
    assert qs["managerSource"]["kind"] == "generated" and "part-year" in qs["managerSource"]["unset"]
    assert {r["name"] for r in qs["managerSource"]["heldBackRows"]} == {"Bobby Shearer", "Bobby Shearer (P/C)"}
    assert "willie-telfer-1927" not in people and "bobby-evans-1913" not in people and "bobby-shearer-1909" not in people
    assert tl["chairmanSource"]["kind"] == "generated" and "Hiddleston" in tl["chairmanSource"]["note"]
    for club, last in (("ayr-united", "McCreath"), ("east-fife", "Bonthrone"), ("raith-rovers", "Farm"), ("arbroath", "Henderson"),
                       ("alloa-athletic", "McPherson"), ("cowdenbeath", "Robertson"), ("berwick-rangers", "Spence"),
                       ("dumbarton", "Toner")):
        assert setup[club]["managerSource"]["kind"] == "sourced" and people[setup[club]["manager"]]["lastName"] == last


def test_existing_person_only_on_exact_name_and_full_birth_date():
    ex = [{"id": "bill-shankly-1913-09-02", "firstName": "Bill", "lastName": "Shankly", "born": "1913-09-02"}]
    assert fp.reusable("Bill", "Shankly", "1913-09-02", ex) == "bill-shankly-1913-09-02"
    assert fp.reusable("Bill", "Shankly", "1913", ex) is None
    assert fp.reusable("Bill", "Shankly", None, ex) is None
    assert fp.reusable("Bill", "Shankly", "1913-09-03", ex) is None


def test_idempotent_and_deterministic(tmp_path):
    before = (STG / "proposed" / fp.SETUP).read_text(encoding="utf-8")
    res = fp.build(write=False)
    assert json.dumps(list(res.values()), ensure_ascii=False, sort_keys=True) == json.dumps(
        _read(STG / "proposed" / fp.SETUP), ensure_ascii=False, sort_keys=True)
    assert before == (STG / "proposed" / fp.SETUP).read_text(encoding="utf-8")


def test_h06_everton_hughes_derby_placeholder_with_longson_anchor():
    """H06-DATA: Everton's chairman on 21 Aug 1965 is Hughes (later start beats Moores' 1961-73 row); Derby has no man
    for Aug-Dec 1965, so a labelled placeholder, and Longson (3 Dec 1965) comes in by a staff anchor."""
    setup, people = _state()
    ev = setup["everton"]
    assert ev["chairmanSource"]["kind"] == "sourced" and people[ev["chairman"]]["lastName"] == "Hughes"
    assert "Moores" in ev["chairmanSource"]["caveat"]
    dc = setup["derby-county"]
    assert dc["chairmanSource"]["kind"] == "generated" and people[dc["chairman"]]["generated"] is True
    assert dc["chairmanSource"]["laterChairman"]["name"] == "Sam Longson"
    anchors = _read(fp.fill_squad.CORE.parent / "season-1965-66" / "staff" / "anchors.json")
    a = [x for x in anchors if x["club"] == "derby-county"][0]
    assert a["date"] == "1965-12-03" and a["outgoing"] == dc["chairman"] and a["incoming"] in people
    assert people[a["incoming"]]["lastName"] == "Longson" and "generated" not in people[a["incoming"]]
    # a row naming no term is tied to the season by its article; a surname suffix stays in the surname
    assert "season article" in setup["stoke"]["chairmanSource"]["termNote"]
    assert fp.split_name("Albert Alexander jnr") == ("Albert", "Alexander jnr") and fp.split_name("Mr G. Taylor") == ("G.", "Taylor")
    assert "DECIDED_CHAIRMEN" in ev["chairmanSource"]["caveat"] and ev["chairmanSource"]["decided"]
    assert set(fp.DECIDED_CHAIRMEN) == {"everton"}
    rows = [{"name": "Moores", "from": "1961", "to": "1973"}, {"name": "E. Holland Hughes", "from": "1965-07", "to": ""}]
    assert fp.pick(rows, "everton", True)[0]["name"] == "E. Holland Hughes"
    # no general "later start wins": a two-row conflict at a club not on the list stays unset (placeholder)
    assert fp.pick(rows, "some-other-club", True) == (None, None)
    assert fp.pick(rows) == (None, None)  # MGR-DECIDED: managers follow the same rule


def test_sourced_chairmen_rp17d_e_replace_generated():
    """FOLD65: the chairmen_*.json rows (RP-17d/e) name staged men by id; they are the clubs' chairmen, not generated."""
    setup, people = _state()
    want = {"chelsea": "joe-mears-1905", "royal-arsenal": "denis-hill-wood-1906", "newton-heath": "louis-edwards-1914",
            "celtic": "robert-kelly-1902", "burnley": "robert-lord-1908", "west-ham-united": "reg-pratt-1905",
            "sheffield-wednesday": "andrew-stephen-1906", "fulham": "tommy-trinder-1909"}
    for club, pid in want.items():
        assert setup[club]["chairman"] == pid and setup[club]["chairmanSource"]["kind"] == "sourced"
        assert "generated" not in people[pid]
    # RP-17c's presidente and missed-manager rows are not chairmen
    assert setup["grimsby-town"]["chairmanSource"]["kind"] == "generated"
    assert fp.parse_range("1965-06") == (date(1965, 6, 1), date(1965, 6, 30))


def test_mgr_decided_two_different_men_in_post_stay_unset():
    """MGR-DECIDED: two different managers both proven in post on 21 Aug 1965 set NEITHER; the same man printed
    twice is no conflict; DECIDED_MANAGERS starts empty."""
    row = lambda n, f, t: {"nameAsPrinted": n, "from": f, "to": t}  # noqa: E731
    two = [row("A", "1 July 1964", "1 June 1966"), row("B", "1 January 1965", "1 June 1967")]
    assert fp.pick(two, "nowhere") == (None, None) and len(fp.conflicting(two)) == 2
    same = [row("A", "1 July 1964", "1 June 1966"), row("A", "1 January 1965", "1 June 1967")]
    assert fp.pick(same, "nowhere")[0]["nameAsPrinted"] == "A"
    assert fp.DECIDED_MANAGERS == {}
