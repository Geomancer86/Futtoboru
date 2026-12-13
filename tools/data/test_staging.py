"""Tests for the staging pack tool (D42). Run: python -m pytest tools/data"""
import json
import sys
from pathlib import Path

import pytest

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import validate  # noqa: E402
import validate_staging as vs  # noqa: E402

PERSON = {"id": "test-man-1860", "firstName": "Test", "lastName": "Man", "born": "1860-01-01", "country": "england",
          "confidence": "unverified", "sources": ["https://example.org/test"]}
PLACE = {"id": "test-town", "name": "Test Town", "kind": "town", "country": "england",
         "population": {"count": 1000, "year": 1881}, "confidence": "unverified", "sources": ["https://example.org"]}


@pytest.fixture
def staging(tmp_path):
    d = tmp_path / "staging"
    for f, empty in [("clubs.json", []), ("grounds.json", []), ("people.json", []), ("places.json", []),
                     ("era/events.json", []), ("text/en/history.json", {})]:
        (d / f).parent.mkdir(parents=True, exist_ok=True)
        (d / f).write_text(json.dumps(empty), encoding="utf-8")
    return d


def put(staging, name, data):
    (staging / name).write_text(json.dumps(data), encoding="utf-8")


def errs(staging):
    return "\n".join(vs.run(staging)[0])


def test_the_shipped_staging_pack_passes():
    assert vs.run()[0] == []


def test_empty_staging_passes_and_clean_records_pass(staging):
    assert vs.run(staging)[0] == []
    put(staging, "people.json", [PERSON])
    put(staging, "places.json", [PLACE])
    errors, _w, plan = vs.run(staging)
    assert errors == []
    assert plan["people.json"]["add"] == ["test-man-1860"]


def test_id_clash_with_core_fails_unless_replaces(staging):
    core_person = json.loads((validate.DEFAULT_ROOT / "core" / "people.json").read_text(encoding="utf-8"))[0]
    clash = dict(PERSON, id=core_person["id"])
    put(staging, "people.json", [clash])
    assert "already exists in core" in errs(staging)
    put(staging, "people.json", [dict(clash, replaces=True)])
    errors, _w, plan = vs.run(staging)
    assert errors == []
    assert plan["people.json"]["replace"] == [core_person["id"]]


def test_unknown_field_fails(staging):
    put(staging, "people.json", [dict(PERSON, shoeSize=9)])
    assert "shoeSize" in errs(staging)


@pytest.mark.parametrize("change", [
    {"kind": "metropolis"}, {"id": "Bad Slug"}, {"area": "nowhere-land", "country": None},
    {"country": None}, {"sources": []}, {"confidence": "sure"}, {"population": {"count": -1, "year": 1881}},
    {"lat": 120}, {"extra": 1}])
def test_bad_place_fails(staging, change):
    place = {k: v for k, v in dict(PLACE, **change).items() if v is not None}
    put(staging, "places.json", [place])
    assert errs(staging) != ""


def test_duplicate_place_id_fails(staging):
    put(staging, "places.json", [PLACE, PLACE])
    assert "duplicate place id" in errs(staging)


# ---- staging.py subcommands (T-02) ----
import staging as st  # noqa: E402


def write_json(root, rel, data):
    p = root / rel
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def get(root, rel):
    return json.loads((root / rel).read_text(encoding="utf-8"))


ES_TEXT = {"hook": "Los darseneros.", "history": ["Fundado en 1898."], "sources": ["https://es.wikipedia.org/x"]}


def test_es_fixes_replace_once_and_skip_unsourced(staging):
    write_json(staging, "text/es/history.json", {"club": {"river": {"hook": "Los darseneros sin acentos"}}})
    write_json(staging, "proposed/es_history_fixes.json", [
        {"kind": "club", "id": "river", "text": ES_TEXT},
        {"kind": "club", "id": "new-club", "text": ES_TEXT},
        {"kind": "club", "id": "nosrc", "text": {"hook": "x"}}])
    before = (staging / "text/es/history.json").read_bytes()
    assert st.apply_text_fixes(staging, dry_run=True)[0] == 2
    assert (staging / "text/es/history.json").read_bytes() == before
    assert st.main(["es-fixes", "--staging", str(staging)]) == 0
    club = get(staging, "text/es/history.json")["club"]
    assert club["river"] == ES_TEXT and club["new-club"] == ES_TEXT and "nosrc" not in club
    changed, same, problems = st.apply_text_fixes(staging)
    assert (changed, same) == (0, 2) and len(problems) == 1


def test_es_fixes_without_a_file_reports_it(staging):
    assert st.apply_text_fixes(staging, lang="pt")[2] == ["no proposed/pt_history_fixes.json"]


def club(cid, **kw):
    return dict({"id": cid, "name": cid, "country": "argentina", "sources": ["https://example.org"], "notes": "n"}, **kw)


@pytest.fixture
def quilmes(staging):
    put(staging, "clubs.json", [club("q-rovers"), club("q-club"), club("q-rovers-ac"), club("q-cricket")])
    write_json(staging, "seasons/1893/squads.json", [{"club": "q-rovers", "players": ["a", "b"]},
                                                     {"club": "q-club", "players": ["b", "c"], "sources": ["s1"]}])
    write_json(staging, "seasons/1900/squads.json", [{"club": "q-rovers", "players": ["d"], "notes": "XI"}])
    write_json(staging, "seasons/1896/squads.json", [{"club": "q-rovers", "players": ["e"]}])
    write_json(staging, "proposed/officials.json", [
        {"id": "w-1865-q-rovers-president-1897-11-05", "person": "w-1865", "club": "q-rovers", "role": "president",
         "from": "1897-11-05"},
        {"id": "h-1865-q-rovers-secretary", "person": "h-1865", "club": "q-rovers", "role": "secretary",
         "from": "1893"},
        {"id": "x-1865-q-rovers", "person": "x-1865", "club": "q-rovers", "role": "committee", "from": ""},
        {"id": "y-other", "person": "y", "club": "q-club", "role": "committee", "from": "1893"}])
    write_json(staging, "text/en/history.json", {"club": {"q-rovers": {"hook": "h", "sources": ["s"]}}})
    return staging


def test_split_club_moves_squads_and_officials(quilmes):
    args = ["split-club", "q-rovers", "--season-map", "1893=q-club,1895=q-rovers-ac", "--season-map",
            "1897=q-cricket", "--retire-note", "RETIRED (T-02).", "--staging", str(quilmes)]
    assert st.main(args) == 0
    s93 = get(quilmes, "seasons/1893/squads.json")
    assert s93 == [{"club": "q-club", "players": ["b", "c", "a"], "sources": ["s1"]}]  # merged into the entry
    assert get(quilmes, "seasons/1900/squads.json") == [{"club": "q-rovers", "players": ["d"], "notes": "XI"}]
    assert get(quilmes, "seasons/1896/squads.json")[0]["club"] == "q-rovers"  # seasons outside the map stay
    off = {r["person"]: r for r in get(quilmes, "proposed/officials.json")}
    assert off["w-1865"]["club"] == "q-cricket" and off["w-1865"]["id"] == "w-1865-q-cricket-president-1897-11-05"
    assert off["h-1865"]["club"] == "q-club"
    assert off["x-1865"]["club"] == "q-rovers"  # no year: left and reported
    assert off["y"]["id"] == "y-other"
    assert get(quilmes, "clubs.json")[0]["notes"] == "n RETIRED (T-02)."
    assert st.main(args) == 0  # a second run moves nothing more and adds the note once
    assert get(quilmes, "clubs.json")[0]["notes"] == "n RETIRED (T-02)."


def test_split_club_season_map_target_for_a_season(quilmes):
    moves, notes = st.split_club(quilmes, "q-rovers", {"1900": "q-cricket"}, dry_run=True)
    assert "seasons/1900/squads.json: `q-rovers` -> `q-cricket` (1 men)" in moves
    assert any("1893" in n for n in notes) and any("text" in n for n in notes)
    assert get(quilmes, "seasons/1900/squads.json")[0]["club"] == "q-rovers"  # dry run


def test_split_club_rejects_unknown_clubs_and_bad_maps(quilmes):
    assert st.main(["split-club", "q-rovers", "--season-map", "1900=nobody", "--staging", str(quilmes)]) == 1
    with pytest.raises(ValueError):
        st.parse_season_map(["1900:q-club"])
    with pytest.raises(ValueError):
        st.split_club(quilmes, "q-rovers", {"1900": "q-rovers"})


def test_club_for_year_picks_the_latest_season_started():
    m = {"1893": "a", "1895": "b", "1897-98": "c"}
    assert [st.club_for_year(y, m) for y in (1890, 1893, 1896, 1897, 1910)] == ["a", "a", "b", "c", "c"]


def test_status_table_counts_seasons_and_scotland(staging):
    put(staging, "people.json", [dict(PERSON, id="p1", confidence="placeholder"),
                                 dict(PERSON, id="p2", country="scotland")])
    put(staging, "clubs.json", [club("hearts", country="scotland")])
    write_json(staging, "seasons/1889-90/squads.json", [{"club": "a", "ground": "g", "players": ["p1", "p2"]}])
    write_json(staging, "seasons/1890-91/squads.json", [{"club": "hearts", "ground": "t",
                                                         "players": [f"m{i}" for i in range(11)]}])
    table = st.status_table(staging).splitlines()
    assert table[2] == "| 1889-90 | 1 | 1 | 2 (1/1) | 0 | - |"
    assert table[3] == "| 1890-91 | 1 | 1 | 11 (0/0) | 1 | - |"
    assert table[5] == "| Scotland/Ireland | 1 | 17 | 1 (1/0) | 1 | 0 |"
    assert st.main(["status", "--staging", str(staging)]) == 0


@pytest.mark.parametrize("warning, group", [
    ("core/seasons/1890-91/squads.json[3] `a-1865`: no position", ("seasons/1890-91", "no position")),
    ("season 1893 `quilmes-club`: only 3 players (an XI needs 11)",
     ("seasons/1893", "only N players (an XI needs N)")),
    ("person `j-smith-1865`: no first name", ("people.json", "no first name")),
    ("season 1888-89 `x`: in 2 squads: a, b", ("seasons/1888-89", "in N squads")),
    ("something odd", ("(pack)", "something odd"))])
def test_warning_group(warning, group):
    assert st.warning_group(warning) == group


def test_summarise_counts_per_kind_and_per_scope():
    ws = ["person `a`: no first name", "person `b`: no first name", "season 1893 `x`: only 3 players (an XI needs 11)"]
    assert st.summarise(ws, False)[0].split() == ["2", "no", "first", "name"]
    by = st.summarise(ws, True)
    assert by[0] == "  people.json: 2" and by[2] == "  seasons/1893: 1"


def test_validate_subcommand_summary_by_batch_and_incoming(staging, capsys):
    put(staging, "people.json", [PERSON])
    assert st.main(["validate", "--staging", str(staging)]) == 0
    out = capsys.readouterr().out
    assert "0 errors" in out and "warning " not in out  # a summary, not every line
    write_json(staging, "incoming/R-9/people.json", [dict(PERSON, id="nofirst-man-1860", firstName="")])
    assert st.main(["validate", "--incoming", "R-9", "--by-batch", "--staging", str(staging)]) == 0
    out = capsys.readouterr().out
    assert "warnings batch R-9 adds: 1" in out and "no first name" in out
    put(staging, "people.json", [dict(PERSON, shoeSize=9)])
    assert st.main(["validate", "--staging", str(staging)]) == 1


def test_validate_staging_wrapper_keeps_the_old_flags(staging, capsys, monkeypatch):
    monkeypatch.setattr(sys, "argv", ["validate_staging.py", "--staging", str(staging), "--quiet",
                                      "--promote-dry-run"])
    assert vs.main() == 0
    assert "nothing staged" in capsys.readouterr().out


def test_possible_same_as_is_a_staging_hint_kept_out_of_core():
    """FIX-DATA-1210: a staged person's `possibleSameAs` (an id or a list of ids, ARG67-COACH) never reaches the merged
    core record; any other shape is an error."""
    errors, plan = [], {}
    out = vs.merge_list([], [{"id": "a", "possibleSameAs": "b"}, {"id": "c", "possibleSameAs": ["d", "e"]}],
                        "people.json", errors, plan)
    assert errors == [] and all("possibleSameAs" not in r for r in out)
    vs.merge_list([], [{"id": "f", "possibleSameAs": 3}], "people.json", errors, plan)
    assert errors and "possibleSameAs" in errors[0]
