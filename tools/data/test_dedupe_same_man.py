"""DEDUPE65: the same-man rule (tools/data/dedupe_same_man.py): all five conditions, a differing-club and a two-candidate negative."""
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import dedupe_same_man as dm  # noqa: E402


def _w(p, d):
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(d), encoding="utf-8")


def _p(pid, first, last, born, notes="", conf="unverified", sources=("https://example.org/x",), **kw):
    r = {"id": pid, "firstName": first, "lastName": last, "born": born, "country": "scotland", "confidence": conf,
         "sources": list(sources), "notes": notes}
    r.update(kw)
    return r


def _staging(tmp_path, people, extra_squads=None):
    st = tmp_path / "staging"
    _w(st / "people.json", people)
    _w(st / "clubs.json", [{"id": "dundee", "name": "Dundee"}, {"id": "rangers", "name": "Rangers"}])
    rows = [{"club": "dundee", "players": ["bob-cox-1934-2", "filler-1940"], "positions": {"bob-cox-1934-2": {"position": "full-back"}},
             "ratings": {"bob-cox-1934-2": {"tier": 4}}}]
    _w(st / "seasons" / "1965-66" / "squads.json", rows)
    for season, r in (extra_squads or {}).items():
        _w(st / "seasons" / season / "squads.json", r)
    _w(st / "proposed" / "dedupe.json", [])
    return st


WIKIDATA = "R-178: birth 1934-01-24 from Wikidata (footballer, club in his Wikidata club list matching: Dundee)."


def _base(other_notes=WIKIDATA, **other_kw):
    return [_p("bob-cox-1934-2", "Bob", "Cox", "1934-01-24", "SQ6566 {SQ6566 dundee Bob Cox}", sources=("https://en.wikipedia.org/wiki/Bob_Cox",)),
            _p("bob-cox-1934", "Bob", "Cox", "1934-01-24", other_notes, **other_kw),
            _p("filler-1940", "Fi", "Ller", "1940-01-01", "", "placeholder", generated=True)]


def test_all_five_conditions_link_and_rekey_everything(tmp_path):
    st = _staging(tmp_path, _base())
    rep = dm.apply(st)
    assert rep["linked"] == [("bob-cox-1934", "bob-cox-1934-2")]
    sq = json.loads((st / "seasons" / "1965-66" / "squads.json").read_text(encoding="utf-8"))[0]
    assert sq["players"] == ["bob-cox-1934", "filler-1940"] and "bob-cox-1934" in sq["positions"] and "bob-cox-1934" in sq["ratings"]
    people = {p["id"]: p for p in json.loads((st / "people.json").read_text(encoding="utf-8"))}
    assert "bob-cox-1934-2" not in people and "{SQ6566 dundee Bob Cox}" in people["bob-cox-1934"]["notes"]
    row = json.loads((st / "proposed" / "dedupe.json").read_text(encoding="utf-8"))[-1]
    assert (row["keep"], row["drop"], row["applied"]) == ("bob-cox-1934", "bob-cox-1934-2", True)
    assert dm.apply(st)["linked"] == []  # a second run changes nothing


def test_other_record_with_a_different_club_is_not_linked(tmp_path):
    st = _staging(tmp_path, _base(other_notes="club in his Wikidata club list matching: Rangers."))
    rep = dm.apply(st)
    assert rep["linked"] == [] and "(a)" in rep["near"][0][2] and "rangers" in rep["near"][0][2]


def test_other_record_standing_in_any_squad_is_not_linked_even_at_the_same_club(tmp_path):
    st = _staging(tmp_path, _base(), {"1960-61": [{"club": "dundee", "players": ["bob-cox-1934"]}]})
    assert dm.apply(st)["linked"] == []


def test_other_record_in_a_staff_file_is_not_linked(tmp_path):
    st = _staging(tmp_path, _base())
    _w(st / "proposed" / "managers_x.json", [{"person": "bob-cox-1934", "club": "rangers"}])
    assert dm.apply(st)["linked"] == []


def test_different_birth_date_or_year_only_birth_is_not_linked(tmp_path):
    people = _base()
    people[1]["born"] = "1934-01-25"
    assert dm.apply(_staging(tmp_path / "a", people))["linked"] == []
    people = _base()
    people[1]["born"] = "1934"
    assert dm.apply(_staging(tmp_path / "b", people))["linked"] == []


def test_unsourced_birth_is_not_linked(tmp_path):
    st = _staging(tmp_path / "a", _base(conf="placeholder"))
    rep = dm.apply(st)
    assert rep["linked"] == [] and "(d)" in rep["near"][0][2]
    st = _staging(tmp_path / "b", _base(sources=()))
    assert dm.apply(st)["linked"] == []


def test_two_candidate_records_are_not_linked(tmp_path):
    people = _base() + [_p("bob-cox-1934-3", "Bob", "Cox", "1934-01-24", WIKIDATA)]
    rep = dm.apply(_staging(tmp_path, people))
    assert rep["linked"] == [] and any("(e)" in n[2] for n in rep["near"])


def test_two_squad_men_for_one_record_are_not_linked(tmp_path):
    people = _base() + [_p("bob-cox-1934-9", "Bob", "Cox", "1934-01-24", "", sources=("https://en.wikipedia.org/wiki/Bob_Cox",))]
    st = _staging(tmp_path, people)
    sq_path = st / "seasons" / "1965-66" / "squads.json"
    rows = json.loads(sq_path.read_text(encoding="utf-8"))
    rows[0]["players"].append("bob-cox-1934-9")
    _w(sq_path, rows)
    assert dm.apply(st)["linked"] == []


def test_different_name_is_not_linked_and_printed_forms_are_noted(tmp_path):
    people = _base()
    people[1]["firstName"] = "Alan"
    assert dm.apply(_staging(tmp_path / "a", people))["linked"] == []
    assert dm.name_match({"firstName": "Dave", "lastName": "Clements"}, {"firstName": "David", "lastName": "Clements"}) == "variant"
    assert dm.name_match({"firstName": "Hugh", "lastName": "McIlmoyle"}, {"firstName": "Hughie", "lastName": "McIlmoyle"}) == "variant"
    assert dm.name_match({"firstName": "Raúl", "lastName": "Savoy"}, {"firstName": "Raul", "lastName": "Savoy"}) == "same"


def test_link_needs_the_squad_mans_own_article_and_cites_it_first(tmp_path):
    people = _base()
    people[0]["sources"] = ["docs/data/staging/proposed/squads_x.json"]
    rep = dm.apply(_staging(tmp_path / "a", people))
    assert rep["linked"] == [] and "(d)" in rep["near"][0][2]
    st = _staging(tmp_path / "b", _base(sources=("https://www.wikidata.org/wiki/Q1",)))
    dm.apply(st)
    k = {p["id"]: p for p in json.loads((st / "people.json").read_text(encoding="utf-8"))}["bob-cox-1934"]
    assert k["sources"][0] == "https://en.wikipedia.org/wiki/Bob_Cox" and "legacy provenance" in k["notes"]


def test_named_clubs_of_the_wikidata_remark():
    assert dm.named_clubs("club in his Wikidata club list matching: Manchester City, Sunderland).") == ["manchester city", "sunderland"]
    assert dm.named_clubs("club list includes Birmingham City, a club a page places him at") == ["birmingham city"]
    assert dm.named_clubs("birth 1940-01-29 from Wikidata (footballer, club in his Wikidata club list).") == []


def test_a_link_repoints_the_dropped_id_in_every_other_staged_file(tmp_path):
    """FIX-32B: BIRTH65-ID renamed luis-suarez-1865 for 1965 only and left him dangling in the 1964 Libertadores XI; a
    rename tool now re-points every staged season, world/era file and officials row, and a second sweep changes nothing."""
    st_dir = _staging(tmp_path, _base(), {"1966-67": [{"club": "dundee", "players": ["bob-cox-1934-2"],
                                                       "positions": {"bob-cox-1934-2": {"position": "full-back"}}}]})
    _w(st_dir / "seasons" / "1966-67" / "contracts.json", [{"person": "bob-cox-1934-2", "club": "dundee"}])
    _w(st_dir / "proposed" / "officials.json", [{"person": "bob-cox-1934-2"}])
    assert dm.apply(st_dir)["linked"] == [("bob-cox-1934", "bob-cox-1934-2")]
    later = json.loads((st_dir / "seasons" / "1966-67" / "squads.json").read_text(encoding="utf-8"))[0]
    assert later["players"] == ["bob-cox-1934"] and list(later["positions"]) == ["bob-cox-1934"]
    con = json.loads((st_dir / "seasons" / "1966-67" / "contracts.json").read_text(encoding="utf-8"))
    off = json.loads((st_dir / "proposed" / "officials.json").read_text(encoding="utf-8"))
    assert con[0]["person"] == "bob-cox-1934" and off[0]["person"] == "bob-cox-1934"
    assert dm.st.repoint_merged(st_dir) == []


def test_repoint_follows_chains_dedupes_lists_and_keeps_the_kept_keys_value(tmp_path):
    st_dir = tmp_path / "staging"
    _w(st_dir / "people.json", [_p("c", "C", "C", "1900-01-01")])
    _w(st_dir / "proposed" / "dedupe.json", [{"keep": "b", "drop": "a", "applied": True}, {"keep": "c", "drop": "b", "applied": True},
                                             {"keep": "c", "drop": "x", "applied": False}])
    _w(st_dir / "seasons" / "1964" / "squads.json", [{"players": ["a", "c", "x"], "ratings": {"a": 1, "c": 2}}])
    assert dm.st.merged_ids(st_dir) == {"a": "c", "b": "c"}
    assert len(dm.st.repoint_merged(st_dir)) == 1
    row = json.loads((st_dir / "seasons" / "1964" / "squads.json").read_text(encoding="utf-8"))[0]
    assert row == {"players": ["c", "x"], "ratings": {"c": 2}}


def test_shipped_dedupe_rows_have_no_duplicate_keys():
    """FIX-32B: a textual merge of two lanes appending to proposed/dedupe.json fused two rows into one object (json keeps the
    last key), silently losing the BIRTH65-ID Suarez row."""
    def hook(pairs):
        keys = [k for k, _ in pairs]
        assert len(keys) == len(set(keys)), f"duplicate keys in one dedupe row: {keys}"
        return dict(pairs)
    json.loads((dm.STAGING / "proposed" / "dedupe.json").read_text(encoding="utf-8"), object_pairs_hook=hook)
