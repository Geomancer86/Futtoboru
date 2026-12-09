"""W65-01: countries v2 (dated states, names by date, successors, calendar). Run: python -m pytest tools/data"""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
from test_data import edit, errors, pack  # noqa: E402,F401  (pack is a fixture)
import validate  # noqa: E402

GERMANY = {"id": "germany", "name": "Germany", "nameHistory": [
    {"from": "1949-05-23", "until": "1990-10-02", "name": "West Germany"},
    {"from": "1990-10-03", "name": "Germany"}]}


def test_name_by_date_picks_the_name_in_force():
    assert validate.country_name_on(GERMANY, "1938-06-04") == "Germany"  # before every entry: the record's name
    assert validate.country_name_on(GERMANY, "1949-05-23") == "West Germany"
    assert validate.country_name_on(GERMANY, "1966-07-30") == "West Germany"
    assert validate.country_name_on(GERMANY, "1990-10-02") == "West Germany"
    assert validate.country_name_on(GERMANY, "1990-10-03") == "Germany"


def test_name_by_date_with_partial_dates_and_gaps():
    rec = {"id": "x", "name": "Modern", "nameHistory": [{"from": "1921", "until": "1930", "name": "Old"}]}
    assert validate.country_name_on(rec, "1920-12-31") == "Modern"
    assert validate.country_name_on(rec, "1921-01-01") == "Old"
    assert validate.country_name_on(rec, "1930-12-31") == "Old"  # a year `until` covers the whole year
    assert validate.country_name_on(rec, "1931") == "Modern"  # after its `until`, the record's name again
    assert validate.country_name_on({"id": "y", "name": "Plain"}, "1965") == "Plain"


def countries(pack):
    return pack / "core" / "countries.json"


def add_state(pack, **fields):
    """Puts the fields on the fixture's `germany` (a new id would need a number in ids.json)."""
    edit(countries(pack), lambda d: next(c for c in d if c["id"] == "germany").update(fields))


def test_shipped_countries_still_parse_and_v2_fields_are_accepted(pack):
    shipped = json.loads((validate.DEFAULT_ROOT / "core" / "countries.json").read_text(encoding="utf-8"))
    assert len(shipped) == 206  # W65-02: six historical states added
    add_state(pack, **{"from": "1922-12-30", "until": "1991-12-26", "successors": ["austria", "poland"],
                       "nameHistory": [{"from": "1922-12-30", "name": "Soviet Union"}], "calendar": "CY",
                       "memberships": []})  # W65-03: Germany's real FIFA spells fall outside these dates
    assert errors(pack) == ""


def test_from_after_until_is_an_error(pack):
    add_state(pack, **{"from": "1991-12-26", "until": "1922-12-30"})
    assert "`from` 1991-12-26 is after `until` 1922-12-30" in errors(pack)


def test_unknown_successor_is_an_error(pack):
    add_state(pack, successors=["russia", "atlantis"])
    assert "unknown country `atlantis`" in errors(pack)


def test_self_successor_is_an_error(pack):
    add_state(pack, successors=["germany"])
    assert "can't succeed itself" in errors(pack)


def test_names_out_of_order_or_outside_the_state_are_errors(pack):
    add_state(pack, **{"from": "1922-12-30", "until": "1991-12-26", "nameHistory": [
        {"from": "1950", "name": "B"}, {"from": "1930", "name": "A"},
        {"from": "1995", "name": "Late"}, {"from": "1960", "until": "1955", "name": "Back"}]})
    out = errors(pack)
    assert "names run oldest first" in out
    assert "is after the country's `until` 1991-12-26" in out
    assert "`from` 1960 is after `until` 1955" in out


def test_bad_calendar_and_name_entry_are_errors(pack):
    add_state(pack, calendar="JJ", nameHistory=[{"name": "No date"}])
    out = errors(pack)
    assert "one of ['AM', 'CY', 'SJ']" in out
    assert "missing field `from`" in out


def set_club_states(pack, spans):
    """W65-15: makes the last club of core/clubs.json German and puts the stateHistory on it."""
    edit(pack / "core" / "clubs.json", lambda d: d[-1].update({"country": "germany", "stateHistory": spans}))


def test_club_state_history_is_accepted(pack):
    set_club_states(pack, [{"from": "1949-10-07", "until": "1990-10-02", "country": "east-germany"},
                           {"from": "1990-10-03", "country": "germany"}])
    assert errors(pack) == ""


def test_club_state_spells_out_of_order_or_backwards_are_errors(pack):
    set_club_states(pack, [{"from": "1960", "country": "east-germany"},
                           {"from": "1955", "until": "1950", "country": "east-germany"}])
    out = errors(pack)
    assert "`from` 1955 is after `until` 1950" in out
    assert "spells run oldest first" in out


def test_club_state_must_stand_for_the_clubs_country(pack):
    set_club_states(pack, [{"from": "1949-10-07", "until": "1990-10-02", "country": "soviet-union"}])
    assert "`soviet-union` does not list `germany` among its successors" in errors(pack)


def test_club_state_needs_a_known_country(pack):
    set_club_states(pack, [{"country": "atlantis"}])
    assert "unknown country `atlantis`" in errors(pack)
