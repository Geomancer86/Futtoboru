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


def _lineup(pid, first, last):
    return {"id": pid, "firstName": first, "lastName": last, "born": "1865", "country": "england", "confidence": "unverified",
            "sources": ["https://example.org/season"], "notes": "R-809: line-up"}


def _eng(players):
    return {"batch": "RP-ENG65D1", "clubs": [{"club": "club-x", "players": players}]}


def _eman(printed, born, pos):
    return {"printed": printed, "id": "x", "club": "club-x", "evidence": "listed in the 1965-66 squad table", "born": born,
            "bornSource": "https://en.wikipedia.org/wiki/" + printed.replace(" ", "_") + " (infobox and lead agree)", "position": pos,
            "positionSource": "https://en.wikipedia.org/wiki/1965–66_X_season (squad table)"}


def test_eng65d1_upgrades_the_lineup_record_instead_of_adding(tmp_path):
    """ENG65D1 rule A: a line-up record of the club names the man: his record gets his birth, article and position, the id takes the
    year, an applied dedupe row records the old id; no filler is retired; a second run changes nothing."""
    st = _mini(tmp_path, [])
    people = json.loads((st / "people.json").read_text(encoding="utf-8")) + [_lineup("lou-line-1865", "Lou", "Line")]
    _w(st / "people.json", people)
    sq = json.loads((st / "seasons" / "1965-66" / "squads.json").read_text(encoding="utf-8"))
    sq[0]["players"].append("lou-line-1865")
    _w(st / "seasons" / "1965-66" / "squads.json", sq)
    _w(st / "proposed" / fs.FILES[5], _eng([_eman("Lou Line", "1944-02-02", "LB"), _eman("Ghost Man", "1940-01-01", "DF")]))
    rep = fs.apply(st)
    assert rep["upgraded"] == [("club-x", "Lou Line", "lou-line-1865", "lou-line-1944")]
    assert [a[1] for a in rep["added"]] == ["Ghost Man"] and len(rep["retired"]) == 1  # no line-up record: new man, one filler retired
    people = {p["id"]: p for p in json.loads((st / "people.json").read_text(encoding="utf-8"))}
    assert "lou-line-1865" not in people and people["lou-line-1944"]["born"] == "1944-02-02"
    assert people["lou-line-1944"]["sources"][0] == "https://en.wikipedia.org/wiki/Lou_Line"
    row = json.loads((st / "seasons" / "1965-66" / "squads.json").read_text(encoding="utf-8"))[0]
    assert "lou-line-1944" in row["players"] and "lou-line-1865" not in row["players"]
    assert row["positions"]["lou-line-1944"]["position"] == "full-back"
    d = json.loads((st / "proposed" / "dedupe.json").read_text(encoding="utf-8"))
    assert {"keep": "lou-line-1944", "drop": "lou-line-1865"}.items() <= {k: d[0][k] for k in ("keep", "drop")}.items() and d[0]["applied"]
    assert fs.apply(st)["upgraded"] == []


def test_eng65d1_two_same_name_lineups_are_a_near_miss(tmp_path):
    st = _mini(tmp_path, [])
    people = json.loads((st / "people.json").read_text(encoding="utf-8")) + [_lineup("lou-line-1865", "Lou", "Line"), _lineup("lou-line-1865-2", "Lou", "Line")]
    _w(st / "people.json", people)
    sq = json.loads((st / "seasons" / "1965-66" / "squads.json").read_text(encoding="utf-8"))
    sq[0]["players"] += ["lou-line-1865", "lou-line-1865-2"]
    _w(st / "seasons" / "1965-66" / "squads.json", sq)
    _w(st / "proposed" / fs.FILES[5], _eng([_eman("Lou Line", "1944-02-02", "LB")]))
    rep = fs.apply(st)
    assert rep["upgraded"] == [] and [n[1] for n in rep["near"]] == ["Lou Line"]


def test_eng65d1_mover_starts_at_the_selling_club_and_x(tmp_path, monkeypatch):
    """Rule B: a man who joined his club during the season changes places with a generated filler of the club he came from."""
    st = _mini(tmp_path, [])
    people = json.loads((st / "people.json").read_text(encoding="utf-8")) + [_person("sell-fill-1940", "Sell", "Fill", "1940-01-01", True)]
    _w(st / "people.json", people)
    sq = json.loads((st / "seasons" / "1965-66" / "squads.json").read_text(encoding="utf-8"))
    sq.append({"club": "club-y", "players": ["sell-fill-1940"], "positions": {}})
    _w(st / "seasons" / "1965-66" / "squads.json", sq)
    monkeypatch.setattr(fs, "MOVERS", ({"man": "bob-bell-1946", "swap": True, "start": "club-y", "dest": "club-x",
                                        "article": "https://en.wikipedia.org/wiki/Bob_Bell", "note": "joined club-x in 1966."},))
    rep = fs.apply(st)
    rows = {r["club"]: r for r in json.loads((st / "seasons" / "1965-66" / "squads.json").read_text(encoding="utf-8"))}
    assert rep["movers"] == [("bob-bell-1946", "club-y", "club-x")]
    assert rows["club-y"]["players"] == ["bob-bell-1946"] and "sell-fill-1940" in rows["club-x"]["players"] and len(rows["club-x"]["players"]) == 5
    assert fs.apply(st)["movers"] == []


def test_swapped_filler_gets_the_new_clubs_band(tmp_path, monkeypatch):
    """FIX-SWAP-BAND: a filler swapped into a club is re-banded by that club's strength, not his old club's."""
    import gen_fill
    st = _mini(tmp_path, [])
    people = json.loads((st / "people.json").read_text(encoding="utf-8")) + [_person("sell-fill-1940", "Sell", "Fill", "1940-01-01", True)]
    _w(st / "people.json", people)
    sqp = st / "seasons" / "1965-66" / "squads.json"
    sq = json.loads(sqp.read_text(encoding="utf-8"))
    sq.append({"club": "club-y", "players": ["sell-fill-1940"], "positions": {},
               "ratings": {"sell-fill-1940": gen_fill.rating_for("sell-fill-1940", "1965-66", 0.95)}})
    _w(sqp, sq)
    _w(st / "proposed" / "club_strength_1965-66.json", {"clubs": [{"club": "club-x", "percentile_world": 3.0},
                                                                  {"club": "club-y", "percentile_world": 95.0}]})
    low, high = gen_fill.rating_for("sell-fill-1940", "1965-66", 0.03), gen_fill.rating_for("sell-fill-1940", "1965-66", 0.95)
    assert low["R"] < high["R"]  # FILL-R
    monkeypatch.setattr(fs, "MOVERS", ({"man": "bob-bell-1946", "swap": True, "start": "club-y", "dest": "club-x",
                                        "article": "https://en.wikipedia.org/wiki/Bob_Bell", "note": "joined club-x in 1966."},))
    fs.apply(st)
    rows = {r["club"]: r for r in json.loads(sqp.read_text(encoding="utf-8"))}
    assert rows["club-x"]["ratings"]["sell-fill-1940"] == low


def test_eng65d2_nickname_pair_is_a_near_miss_and_two_birth_dates_enrich_only(tmp_path):
    """ENG65D2: Jim and Jimmy with the same surname and date are two candidates (none upgraded); a man whose article gives two
    birth dates keeps his line-up record and its placeholder birth, gaining the source and the position; a second run changes nothing."""
    st = _mini(tmp_path, [])
    jim = _lineup("jim-gab-1865", "Jim", "Gab")
    jim["born"] = "1940-10-10"
    people = json.loads((st / "people.json").read_text(encoding="utf-8")) + [jim, _lineup("jimmy-gab-1865", "Jimmy", "Gab"), _lineup("joe-gil-1865", "Joe", "Gil")]
    _w(st / "people.json", people)
    sq = json.loads((st / "seasons" / "1965-66" / "squads.json").read_text(encoding="utf-8"))
    sq[0]["players"] += ["jim-gab-1865", "jimmy-gab-1865", "joe-gil-1865"]
    _w(st / "seasons" / "1965-66" / "squads.json", sq)
    gil = _eman("Joe Gil", None, "CF")
    gil["birth_dates_seen"] = ["1940-10-19", "1941-10-19"]
    _w(st / "proposed" / fs.FILES[6], {"batch": "RP-ENG65D2", "clubs": [{"club": "club-x", "players": [_eman("Jimmy Gab", "1940-10-10", "DM"), gil]}]})
    rep = fs.apply(st)
    assert [n[1] for n in rep["near"]] == ["Jimmy Gab"] and len(rep["upgraded"]) == 1
    people = {p["id"]: p for p in json.loads((st / "people.json").read_text(encoding="utf-8"))}
    assert "jim-gab-1865" in people and "jimmy-gab-1865" in people  # neither upgraded
    g = people["joe-gil-1865"]
    assert g["born"] == "1865" and g["sources"][0] == "https://en.wikipedia.org/wiki/Joe_Gil" and "1941-10-19" in g["notes"]
    row = json.loads((st / "seasons" / "1965-66" / "squads.json").read_text(encoding="utf-8"))[0]
    assert row["positions"]["joe-gil-1865"]["position"] == "centre-forward"
    assert fs.apply(st)["upgraded"] == []


def test_h09_hull_input_upgrades_lineup_adds_new_and_fb_hb_words_band(tmp_path):
    """RP-H09 (Hull City squad table): a same-club line-up record is upgraded to the dated id (rule A), a new man replaces one filler,
    FB/HB printed positions map to full-back/half-back; a second run changes nothing."""
    st = _mini(tmp_path, [])
    people = json.loads((st / "people.json").read_text(encoding="utf-8")) + [_lineup("lou-line-1865", "Lou", "Line")]
    _w(st / "people.json", people)
    sq = json.loads((st / "seasons" / "1965-66" / "squads.json").read_text(encoding="utf-8"))
    sq[0]["players"].append("lou-line-1865")
    _w(st / "seasons" / "1965-66" / "squads.json", sq)
    h09 = [_man("Lou Line", "1944-02-02", "FB"), _man("Neu Man", "1940-03-03", "HB")]
    _w(st / "proposed" / "squads_1965-66_RP-H09.json", {"batch": "RP-H09", "clubs": [{"club": "club-x", "players": h09}]})
    rep = fs.apply(st)
    assert rep["upgraded"] == [("club-x", "Lou Line", "lou-line-1865", "lou-line-1944")]
    assert [a[1] for a in rep["added"]] == ["Neu Man"] and len(rep["retired"]) == 1
    row = json.loads((st / "seasons" / "1965-66" / "squads.json").read_text(encoding="utf-8"))[0]
    assert row["positions"]["lou-line-1944"]["position"] == "full-back"
    assert row["positions"]["neu-man-1940"]["position"] == "half-back"
    assert fs.apply(st)["upgraded"] == [] and fs.apply(st)["added"] == []


def test_brit16_nickname_pair_folds_into_the_lineup_record_and_an_added_twin_merges(tmp_path):
    """FIX-DATA-REDS (D31): a BRIT-16 man whose namesake (the squad-namesake rule: Willie / William) stands in the club's squad as a
    line-up record is that man: (a) a new row folds into the record (birth, source; no second record, no filler retired); (b) a BRIT-16
    record already added beside his line-up record merges into it (applied dedupe row, one generated filler refills the slot).
    A second run changes nothing and the squad-namesake guard finds no pair."""
    import test_squad_namesakes as guard
    st = _mini(tmp_path, [])
    added = {"id": "jim-row-1935", "firstName": "Jim", "lastName": "Row", "born": "1935-07-27", "country": "england",
             "confidence": "unverified", "sources": ["https://en.wikipedia.org/wiki/Jim_Row"],
             "notes": "SQ6566-DATA (BRIT-16): 'Jim Row' named for club-x in 1965-66. {SQ6566 club-x Jim Row}"}
    people = json.loads((st / "people.json").read_text(encoding="utf-8")) + [
        _lineup("william-whig-1865", "William", "Whig"), _lineup("james-row-1865", "James", "Row"), added]
    _w(st / "people.json", people)
    sqp = st / "seasons" / "1965-66" / "squads.json"
    sq = json.loads(sqp.read_text(encoding="utf-8"))
    sq[0]["players"] += ["william-whig-1865", "james-row-1865", "jim-row-1935"]
    _w(sqp, sq)
    _w(st / "proposed" / "club_strength_1965-66.json", {"clubs": [{"club": "club-x", "percentile_world": 50.0}]})
    _w(st / "proposed" / fs.FILES[-1], {"batch": "BRIT-16", "clubs": [{"club": "club-x", "players": [
        _man("Willie Whig", "1939-10-09", "GK"), _man("Jim Row", "1935-07-27", None)]}]})
    rep = fs.apply(st)
    assert [(t[1], t[2]) for t in rep["twins"]] == [("james-row-1865", "jim-row-1935")]
    assert rep["added"] == [] and rep["retired"] == {} and [x[2] for x in rep["linked"]] == ["william-whig-1865"]
    people = {p["id"]: p for p in json.loads((st / "people.json").read_text(encoding="utf-8"))}
    assert "jim-row-1935" not in people and people["james-row-1865"]["born"] == "1935-07-27"
    assert people["william-whig-1865"]["born"] == "1939-10-09" and "https://en.wikipedia.org/wiki/Whig" in people["william-whig-1865"]["sources"]
    row = json.loads(sqp.read_text(encoding="utf-8"))[0]
    assert len(row["players"]) == 8 and row["positions"]["william-whig-1865"]["position"] == "goalkeeper"
    dd = json.loads((st / "proposed" / "dedupe.json").read_text(encoding="utf-8"))
    assert any(d["keep"] == "james-row-1865" and d["drop"] == "jim-row-1935" and d["applied"] for d in dd)
    assert guard.flagged(people, [row], []) == []
    again = fs.apply(st)
    assert again["linked"] == [] and again["added"] == [] and not again.get("twins")
