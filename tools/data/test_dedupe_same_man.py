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
    # rule 1 only: the squad is 30 years away, so rule 2 (within 10 years) does not link either
    st = _staging(tmp_path, _base(), {"1930-31": [{"club": "dundee", "players": ["bob-cox-1934"]}]})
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


# ---- DEDUPE-XSEASON: rule 2 (the other record HAS a club) ----
ART = "https://en.wikipedia.org/wiki/Bob_Cox"
OLD = "club in his Wikidata club list matching: Dundee."


def _x(tmp_path, old_kw=None, old_squads=None, extra=None):
    """Squad man bob-cox-1934-2 at dundee 1965-66 (own article); old record bob-cox-1934 stands at dundee in 1960-61."""
    people = [_p("bob-cox-1934-2", "Bob", "Cox", "1934-01-24", "", sources=(ART,)),
              _p("bob-cox-1934", "Bob", "Cox", "1934-01-24", OLD, sources=("https://www.wikidata.org/wiki/Q1",), **(old_kw or {}))] + (extra or [])
    return _staging(tmp_path, people, old_squads if old_squads is not None else {"1960-61": [{"club": "dundee", "players": ["bob-cox-1934"]}]})


def test_rule2_links_a_man_whose_old_record_stands_at_the_same_club(tmp_path):
    st = _x(tmp_path)
    rep = dm.apply(st)
    assert rep["linked"] == [("bob-cox-1934", "bob-cox-1934-2")]
    sq = json.loads((st / "seasons" / "1965-66" / "squads.json").read_text(encoding="utf-8"))[0]
    assert sq["players"] == ["bob-cox-1934", "filler-1940"] and "bob-cox-1934" in sq["ratings"]
    row = json.loads((st / "proposed" / "dedupe.json").read_text(encoding="utf-8"))[-1]
    assert row["applied"] and "DEDUPE-XSEASON rule 2" in row["notes"] and row["sources"] == [ART, "https://www.wikidata.org/wiki/Q1"]
    k = {p["id"]: p for p in json.loads((st / "people.json").read_text(encoding="utf-8"))}["bob-cox-1934"]
    assert k["sources"][0] == ART and "legacy provenance" in k["notes"]
    assert dm.apply(st)["linked"] == []


def test_rule2_more_than_ten_years_away_is_a_near_miss(tmp_path):
    rep = dm.apply(_x(tmp_path, old_squads={"1954-55": [{"club": "dundee", "players": ["bob-cox-1934"]}]}))
    assert rep["linked"] == [] and any("(1)" in n[2] and "10 years" in n[2] for n in rep["near"])


def test_rule2_a_different_club_in_an_overlapping_season_is_a_near_miss(tmp_path):
    rep = dm.apply(_x(tmp_path, old_squads={"1960-61": [{"club": "dundee", "players": ["bob-cox-1934"]}],
                                            "1965": [{"club": "rangers", "players": ["bob-cox-1934"]}]}))
    assert rep["linked"] == [] and any("(4)" in n[2] and "rangers 1965" in n[2] for n in rep["near"])
    # a different club in a NON-overlapping season is fine
    ok = dm.apply(_x(tmp_path / "b", old_squads={"1960-61": [{"club": "dundee", "players": ["bob-cox-1934"]}],
                                                 "1962-63": [{"club": "rangers", "players": ["bob-cox-1934"]}]}))
    assert ok["linked"] == [("bob-cox-1934", "bob-cox-1934-2")]


def test_rule2_two_candidates_are_not_linked(tmp_path):
    other = _p("bob-cox-1934-3", "Bob", "Cox", "1934-01-24", OLD)
    rep = dm.apply(_x(tmp_path, extra=[other], old_squads={"1960-61": [{"club": "dundee", "players": ["bob-cox-1934", "bob-cox-1934-3"]}]}))
    assert rep["linked"] == [] and any("(3)" in n[2] for n in rep["near"])


def test_rule2_a_wikidata_only_birth_of_the_squad_man_is_not_linked(tmp_path):
    st = _x(tmp_path)
    people = json.loads((st / "people.json").read_text(encoding="utf-8"))
    people[0]["sources"] = ["https://www.wikidata.org/wiki/Q9"]
    _w(st / "people.json", people)
    rep = dm.apply(st)
    assert rep["linked"] == [] and any("(2)" in n[2] and "article" in n[2] for n in rep["near"])


def test_rule2_season_1965_pairs_are_applied(tmp_path):
    st = _x(tmp_path)
    _w(st / "seasons" / "1965" / "squads.json", [{"club": "dundee", "players": ["bob-cox-1934-2"]}])
    _w(st / "seasons" / "1965-66" / "squads.json", [{"club": "dundee", "players": ["filler-1940"]}])
    rep = dm.apply(st)  # ARG-DEDUPE65: season 1965 (Argentina) pairs are applied like 1965-66
    assert rep["linked"] == [("bob-cox-1934", "bob-cox-1934-2")] and rep["listed"] == []
    assert "bob-cox-1934-2" not in {x["id"] for x in json.loads((st / "people.json").read_text(encoding="utf-8"))}


# ---- D108: a pack with a same_man_links.json (FIX-DEDUPE-XSEASON) ----
def _links(tmp_path, people):
    f = tmp_path / "same_man_links.json"
    f.write_text(json.dumps({"version": 1, "rule": "D108", "links": [{"id": "same-man-x", "people": people}]}), encoding="utf-8")
    return f


def test_rule2_skips_a_pair_the_links_file_joins_in_either_direction(tmp_path):
    for i, order in enumerate((["bob-cox-1934", "bob-cox-1934-2"], ["bob-cox-1934-2", "bob-cox-1934"])):
        st = _x(tmp_path / str(i))
        rep = dm.apply(st, write=False, links_file=_links(tmp_path, order))
        assert rep["linked"] == [] and rep["listed"] == []


def test_rule2_with_a_links_file_lists_an_unlinked_pair_and_never_drops(tmp_path):
    st = _x(tmp_path)
    rep = dm.apply(st, links_file=_links(tmp_path, ["someone-1900", "someone-else-1900"]))
    assert rep["linked"] == [] and [(k, d) for k, d, _n in rep["listed"]] == [("bob-cox-1934", "bob-cox-1934-2")]
    sq = json.loads((st / "seasons" / "1965-66" / "squads.json").read_text(encoding="utf-8"))[0]
    assert "bob-cox-1934-2" in sq["players"]  # nothing rewritten


def test_rule2_without_a_links_file_still_drops(tmp_path):
    st = _x(tmp_path)
    assert dm.apply(st, links_file=tmp_path / "missing.json")["linked"] == [("bob-cox-1934", "bob-cox-1934-2")]
