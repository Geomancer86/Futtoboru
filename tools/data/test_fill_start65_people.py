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
    assert n == 112 and sum(1 for r in setup.values() if r["managerSource"]["kind"] == "generated") == 17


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
    for c in ("afc-bournemouth", "southend-united", "wrexham", "third-lanark"):
        assert "ambiguity" in setup[c]["managerSource"]
    for c in ("wolverhampton-wanderers", "bury", "small-heath"):
        assert "ambiguity" not in setup[c]["managerSource"]


def test_east_stirlingshire_is_a_secretary_not_a_manager():
    setup, people = _state()
    r = setup["east-stirlingshire"]
    assert r["managerSource"]["kind"] == "generated" and r["managerPost"] == "secretary"
    assert "secretary" in people[r["manager"]]["notes"]
    assert sum(1 for x in setup.values() if x["managerPost"] == "secretary") == 1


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
