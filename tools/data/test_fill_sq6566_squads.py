"""SQ6566-DATA: the men of RP-H07/H07b/H08 replace generated fillers of their 1965-66 club (tools/data/fill_sq6566_squads.py)."""
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import fill_sq6566_squads as fs  # noqa: E402


def _w(p, d):
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(d), encoding="utf-8")


def _person(pid, first, last, born, gen=False, notes=""):
    r = {"id": pid, "firstName": first, "lastName": last, "born": born, "country": "england",
         "confidence": "placeholder" if gen else "unverified", "sources": ["https://example.org/" + pid], "notes": notes}
    if gen:
        r["generated"] = True
    return r


def _mini(tmp_path, h07, h08=None):
    st = tmp_path / "staging"
    people = [_person("old-man-1950", "Old", "Man", "1950-01-01"), _person("bob-bell-1946", "Bob", "Bell", "1946-02-26"),
              _person("gk-fill-1940", "Gk", "Fill", "1940-01-01", True), _person("fw-fill-1941", "Fw", "Fill", "1941-01-01", True),
              _person("hb-fill-1942", "Hb", "Fill", "1942-01-01", True)]
    row = {"club": "club-x", "players": ["old-man-1950", "bob-bell-1946", "gk-fill-1940", "fw-fill-1941", "hb-fill-1942"],
           "positions": {"gk-fill-1940": {"position": "goalkeeper", "source": "placeholder"},
                         "fw-fill-1941": {"position": "centre-forward", "source": "placeholder"},
                         "hb-fill-1942": {"position": "half-back", "source": "placeholder"}},
           "ratings": {f: {"tier": 5} for f in ("gk-fill-1940", "fw-fill-1941", "hb-fill-1942")}}
    _w(st / "people.json", people)
    _w(st / "clubs.json", [{"id": "club-x", "name": "Club X", "country": "england"}])
    _w(st / "seasons" / "1965-66" / "squads.json", [row])
    _w(st / "proposed" / fs.FILES[0], {"batch": "RP-H07", "clubs": [{"club": "club-x", "players": h07}]})
    if h08:
        _w(st / "proposed" / fs.FILES[2], {"batch": "RP-H08", "clubs": [{"club": "club-x", "players": h08}]})
    return st


def _man(printed, born, pos, **kw):
    first, last = printed.split(" ", 1)
    return {"printed": printed, "first": first, "last": last, "born": born, "position": pos,
            "evidence": "test", "sources": ["https://en.wikipedia.org/wiki/" + last], "person_id": None, **kw}


def test_man_replaces_a_filler_of_his_band_and_a_second_run_changes_nothing(tmp_path):
    st = _mini(tmp_path, [_man("Gus Keeper", "1944-01-10", "GK")], [{"printed": "Lou Lineup", "id": "lou-lineup-u", "club": "club-x",
                                                                    "evidence": "line-up", "born": None, "position": None}])
    rep = fs.apply(st)
    sq = json.loads((st / "seasons" / "1965-66" / "squads.json").read_text(encoding="utf-8"))[0]
    assert len(sq["players"]) == 5 and rep["retired"]["gk-fill-1940"] == "gus-keeper-1944"
    assert "gk-fill-1940" not in sq["positions"] and sq["positions"]["gus-keeper-1944"]["position"] == "goalkeeper"
    assert "lou-lineup-1865" in sq["players"]  # the staging placeholder id and year (the pack build renames it)
    people = {p["id"]: p for p in json.loads((st / "people.json").read_text(encoding="utf-8"))}
    assert people["lou-lineup-1865"]["born"] == "1865" and people["gus-keeper-1944"]["born"] == "1944-01-10"
    assert "gk-fill-1940" in json.loads((st / "proposed" / "withdrawn.json").read_text(encoding="utf-8"))["person"]
    assert fs.apply(st)["retired"] == {}


def test_same_full_date_and_club_links_in_squad_and_a_name_without_a_source_is_held(tmp_path):
    st = _mini(tmp_path, [_man("Bob Bell", "1946-02-26", "MF"), _man("Old Man", "1951-05-05", "DF")])
    rep = fs.apply(st)
    assert [x[2] for x in rep["linked"]] == ["bob-bell-1946"] and rep["added"] == []  # no second record of the man
    assert [h[1] for h in rep["held"]] == ["Old Man"] and rep["retired"] == {}  # birth differs: held, not added
    sq = json.loads((st / "seasons" / "1965-66" / "squads.json").read_text(encoding="utf-8"))[0]
    assert len(sq["players"]) == 5


def test_h08b_shape_bornsource_url_and_position_words(tmp_path):
    """RP-H08b prints `bornSource` (URL + words) instead of `sources`, and words like 'right back' / 'inside left' / 'defender'."""
    st = _mini(tmp_path, [])
    _w(st / "proposed" / fs.FILES[3], {"batch": "RP-H08b", "clubs": [{"club": "club-x", "players": [
        {"printed": "Jim Back", "id": "jim-back-club-x-u", "club": "club-x", "evidence": "line-up", "born": "1943-04-30",
         "bornSource": "https://en.wikipedia.org/wiki/Jim_Back (infobox and lead agree)", "position": "right back"},
        {"printed": "Ian Nobirth", "id": "ian-nobirth-club-x-u", "club": "club-x", "evidence": "line-up", "born": None, "position": None}]}]})
    rep = fs.apply(st)
    assert len(rep["added"]) == 2
    people = {p["id"]: p for p in json.loads((st / "people.json").read_text(encoding="utf-8"))}
    new = people["jim-back-1943"]
    assert new["sources"] == ["https://en.wikipedia.org/wiki/Jim_Back"] and new["born"] == "1943-04-30"
    assert fs.slot_band("right back") == ("full-back", "BACK") and fs.slot_band("inside left")[1] == "FORWARD"
    assert fs.slot_band("defender") == (None, "BACK")
    assert people["ian-nobirth-1865"]["sources"] == ["docs/data/staging/proposed/" + fs.FILES[3]]
    assert fs.apply(st)["retired"] == {}


def test_cel65_skip_hold_parenthesis_url_and_hyphen_full_back(tmp_path):
    """CEL65: a man marked `skip` is held with the reason and not added; a URL ending in ')' stays whole; 'full-back' is a slot."""
    st = _mini(tmp_path, [])
    _w(st / "proposed" / fs.FILES[4], {"batch": "RP-CEL65", "clubs": [{"club": "club-x", "players": [
        {"printed": "Wee Back", "id": "wee-back-club-x-u", "club": "club-x", "evidence": "era only", "born": "1940-12-30",
         "bornSource": "https://en.wikipedia.org/wiki/Wee_Back_(footballer) (infobox)", "position": "full-back"},
        {"printed": "Gone Away", "id": "gone-away-club-x-u", "club": "club-x", "evidence": "era only", "born": "1940-03-08",
         "bornSource": "https://en.wikipedia.org/wiki/Gone_Away", "position": "inside left", "skip": "no destination printed"}]}]})
    rep = fs.apply(st)
    assert [a[1] for a in rep["added"]] == ["Wee Back"]
    assert ("club-x", "Gone Away", "no destination printed") in rep["held"]
    people = {p["id"]: p for p in json.loads((st / "people.json").read_text(encoding="utf-8"))}
    assert people["wee-back-1940"]["sources"] == ["https://en.wikipedia.org/wiki/Wee_Back_(footballer)"]
    assert fs.slot_band("full-back") == ("full-back", "BACK")
