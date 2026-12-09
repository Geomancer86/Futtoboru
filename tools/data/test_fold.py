"""Tests for fold_incoming.py and validate_staging.py --incoming (D42). Run: python -m pytest tools/data"""
import json
import sys
from pathlib import Path

import pytest

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import fold_incoming as fi  # noqa: E402
import validate_staging as vs  # noqa: E402


def person(pid, **kw):
    rec = {"id": pid, "firstName": "Test", "lastName": "Man", "born": "1860-01-01", "country": "england",
           "confidence": "unverified", "sources": ["https://example.org/a"]}
    rec.update(kw)
    return rec


def put(root, rel, data):
    p = root / rel
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


def get(root, rel):
    return json.loads((root / rel).read_text(encoding="utf-8"))


@pytest.fixture
def staging(tmp_path):
    d = tmp_path / "staging"
    for f, empty in [("clubs.json", []), ("grounds.json", []), ("people.json", []), ("places.json", []),
                     ("era/events.json", []), ("text/en/history.json", {})]:
        put(d, f, empty)
    return d


def snapshot(root):
    return {p.relative_to(root).as_posix(): p.read_bytes() for p in sorted(root.rglob("*")) if p.is_file()}


def test_new_identical_and_differing_records(staging):
    same, diff = person("same-man-1860"), person("diff-man-1860", notes="top note")
    put(staging, "people.json", [same, diff])
    put(staging, "incoming/x/people.json",
        [same, person("new-man-1860"), person("diff-man-1860", sources=["https://example.org/b"], notes="inc note")])
    res = fi.fold(staging, "x")
    people = res.outputs["people.json"]
    assert [p["id"] for p in people] == ["same-man-1860", "diff-man-1860", "new-man-1860"]
    d = people[1]
    assert d["sources"] == ["https://example.org/a", "https://example.org/b"]
    assert d["notes"] == "top note inc note"
    assert res.stats["people.json"] == {"new": 1, "identical": 1, "differing": 1, "merged": 0}
    assert len(res.conflicts) == 1 and "diff-man-1860" in res.conflicts[0]


def test_fold_refuses_a_person_dropped_by_an_applied_merge(staging):
    """R-747 (2026-12-04): a re-minted id of a merged man came back as a new 1865 placeholder and orphaned his corrections."""
    put(staging, "people.json", [person("bob-crompton-1879")])
    put(staging, "proposed/dedupe.json", [{"keep": "bob-crompton-1879", "drop": "bob-crompton-1865",
                                           "confidence": "certain", "applied": True}])
    put(staging, "incoming/x/people.json", [person("bob-crompton-1865", born="1865", confidence="placeholder")])
    res = fi.fold(staging, "x")
    assert res.errors and "bob-crompton-1865" in res.errors[0] and "bob-crompton-1879" in res.errors[0]
    put(staging, "incoming/y/people.json", [person("other-man-1865")])
    assert not fi.fold(staging, "y").errors


def test_fold_strips_applied_from_incoming_corrections(staging):
    """R-508 / R-744 rows arrived with "applied": true and `corrections` skipped them."""
    row = {"kind": "person", "id": "a-1865", "field": "born", "old": "1865", "new": "1870-02-03",
           "sources": ["https://example.org/a"], "applied": True}
    put(staging, "incoming/x/proposed/staging_corrections.json", [row])
    out = fi.fold(staging, "x").outputs["proposed/staging_corrections.json"]
    assert out[0]["new"] == "1870-02-03" and "applied" not in out[0]


def test_squads_union_players_and_append_clubs(staging):
    put(staging, "seasons/1891-92/squads.json", [{"club": "a", "players": ["p1", "p2"]}])
    put(staging, "incoming/x/seasons/1891-92/squads.json",
        [{"club": "a", "players": ["p2", "p3"]}, {"club": "b", "players": ["p9"]}])
    res = fi.fold(staging, "x")
    assert res.outputs["seasons/1891-92/squads.json"] == [
        {"club": "a", "players": ["p1", "p2", "p3"]}, {"club": "b", "players": ["p9"]}]
    assert res.conflicts == []


def test_history_merge_keeps_longer_text_and_unions_sources(staging):
    put(staging, "text/en/history.json", {"club": {
        "a": {"hook": "h", "history": ["short"], "sources": ["s1"]}, "c": {"hook": "same"}}})
    put(staging, "incoming/x/text/en/history.json", {"club": {
        "a": {"hook": "h", "history": ["a much longer paragraph"], "sources": ["s2"]},
        "b": {"hook": "new"}, "c": {"hook": "same"}}})
    res = fi.fold(staging, "x")
    club = res.outputs["text/en/history.json"]["club"]
    assert club["a"]["history"] == ["a much longer paragraph"]
    assert club["a"]["sources"] == ["s1", "s2"]
    assert list(club) == ["a", "c", "b"]
    assert res.stats["text/en/history.json"]["new"] == 1


def test_dedupe_row_upgraded_to_certain_by_a_later_lane(staging):
    put(staging, "proposed/dedupe.json", [
        {"keep": "a-1870", "drop": "a-1865", "confidence": "probable", "applied": True, "sources": ["s1"]},
        {"keep": "b-1870", "drop": "b-1865", "confidence": "certain", "sources": ["s1"]}])
    put(staging, "incoming/x/proposed/dedupe.json", [
        {"keep": "a-1870", "drop": "a-1865", "confidence": "certain", "sources": ["s2"]},
        {"keep": "b-1870", "drop": "b-1865", "confidence": "probable", "sources": ["s1"]}])
    rows = fi.fold(staging, "x").outputs["proposed/dedupe.json"]
    assert rows[0]["confidence"] == "certain" and "applied" not in rows[0]
    assert rows[0]["sources"] == ["s1", "s2"]
    assert rows[1]["confidence"] == "certain"  # a later probable never downgrades a certain row


def test_proposed_files_are_created_and_list_merged(staging):
    put(staging, "proposed/core_corrections.json", [{"id": "a", "v": 1}])
    put(staging, "incoming/x/proposed/core_corrections.json", [{"id": "a", "v": 1}, {"id": "b", "v": 2}])
    put(staging, "incoming/x/proposed/other.json", [{"id": "z"}])
    res = fi.fold(staging, "x")
    assert [r["id"] for r in res.outputs["proposed/core_corrections.json"]] == ["a", "b"]
    assert res.outputs["proposed/other.json"] == [{"id": "z"}]


def test_real_fold_writes_files_research_and_deletes_folder(staging):
    put(staging, "people.json", [person("a-man-1860")])
    put(staging, "incoming/scotland-ireland/people.json", [person("b-man-1860"), person("a-man-1860", notes="n")])
    (staging / "incoming/scotland-ireland/RESEARCH.md").write_text("# Research\n", encoding="utf-8")
    sys.argv = ["fold_incoming.py", "scotland-ireland", "--staging", str(staging)]
    assert fi.main() == 0
    assert [p["id"] for p in get(staging, "people.json")] == ["a-man-1860", "b-man-1860"]
    # the file keeps the exact 2-space format
    assert (staging / "people.json").read_text(encoding="utf-8") == fi.dump(get(staging, "people.json"))
    md = (staging / "RESEARCH_SCOTLAND_IRELAND.md").read_text(encoding="utf-8")
    assert md.startswith("# Research") and "## Fold (scotland-ireland" in md and "a-man-1860" in md
    assert not (staging / "incoming").exists()


def test_numeric_id_research_name():
    assert fi.research_name("1891-92") == "RESEARCH_1891-92.md"
    assert fi.research_name("scotland-ireland") == "RESEARCH_SCOTLAND_IRELAND.md"


def test_dry_run_writes_nothing(staging):
    put(staging, "incoming/x/people.json", [person("new-man-1860")])
    (staging / "incoming/x/RESEARCH.md").write_text("r", encoding="utf-8")
    before = snapshot(staging)
    sys.argv = ["fold_incoming.py", "x", "--dry-run", "--staging", str(staging)]
    assert fi.main() == 0
    assert snapshot(staging) == before


def test_missing_incoming_folder_is_an_error(staging):
    assert fi.fold(staging, "nope").errors


def test_validate_incoming_passes_and_writes_nothing(staging):
    put(staging, "incoming/x/people.json", [person("new-man-1860")])
    before = snapshot(staging)
    errors, _w, plan = vs.run_incoming("x", staging)
    assert errors == []
    assert plan["people.json"]["add"] == ["new-man-1860"]
    assert snapshot(staging) == before


def test_validate_incoming_catches_an_error_in_the_folder(staging):
    bad = person("bad-man-1860", bogusField=1)
    put(staging, "incoming/x/people.json", [bad])
    assert vs.run(staging)[0] == []  # the plain run does not see the folder
    errors, _w, _p = vs.run_incoming("x", staging)
    assert "bogusField" in "\n".join(errors)


def test_non_json_files_are_kept_with_the_batch_id(staging):
    put(staging, "incoming/R-9/people.json", [person("note-man-1860")])
    p = staging / "incoming/R-9/proposed/schema_notes.md"
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text("# notes\n", encoding="utf-8")
    res = fi.fold(staging, "R-9")
    fi.apply(staging, res)
    assert (staging / "proposed/schema_notes_R-9.md").read_text(encoding="utf-8") == "# notes\n"


def test_staging_fold_subcommand_folds_and_deletes(staging):
    import staging as st
    put(staging, "incoming/R-1/people.json", [person("cli-man-1860")])
    assert st.main(["fold", "R-1", "--dry-run", "--staging", str(staging)]) == 0
    assert (staging / "incoming/R-1").exists()
    assert st.main(["fold", "R-1", "--staging", str(staging)]) == 0
    assert [p["id"] for p in get(staging, "people.json")] == ["cli-man-1860"]
    assert not (staging / "incoming").exists()
    assert st.main(["fold", "R-1", "--staging", str(staging)]) == 1  # the folder is gone


def test_squad_moves_are_unioned_on_fold():
    """R-434: a squad row that already has moves gains the incoming ones instead of keeping only the top-level list."""
    old = {"club": "everton", "players": ["a"], "moves": [{"person": "a", "from": "bootle", "to": "everton"}]}
    inc = {"club": "everton", "players": ["a", "b"],
           "moves": [{"person": "a", "from": "bootle", "to": "everton"}, {"person": "b", "from": "derby", "to": "everton"}]}
    merged, differs = fi.staging.merge_record(old, inc, squad=True)
    assert merged["moves"] == inc["moves"]
    assert merged["players"] == ["a", "b"]
    assert not differs


def test_person_season_sidecar_rows_keep_one_row_per_man():
    """R-702 fold (2026-12-04): evidence/position rows (person, club, season) without an id were keyed by club, so the fold
    collapsed a squad into one row. Each man-season is its own record; economy bands (standing) keep their old key."""
    k = fi.staging.key_of
    a = {"person": "jack-a", "club": "stoke", "season": "1892-93", "leagueApps": 20}
    b = {"person": "joe-b", "club": "stoke", "season": "1892-93", "leagueApps": 18}
    c = {"person": "jack-a", "club": "stoke", "season": "1893-94", "leagueApps": 22}
    assert len({k(a), k(b), k(c)}) == 3
    unnamed = [{"person": None, "club": "stoke", "season": "1893-94", "nameAsPrinted": n} for n in ("Alf Underwood", "Jack Proctor")]
    assert k(unnamed[0]) != k(unnamed[1])
    assert k({"standing": "top", "season": "1890-91", "wage": 3}) == "top"


def test_economy_item_rows_keep_one_row_per_item():
    """R-732 fold (2026-12-04): two Everton 1892-93 economy rows (wage offer, bonus limit) were keyed by club alone and
    one was lost. Each (season, club, item, printed) is its own row."""
    k = fi.staging.key_of
    a = {"season": "1892-93", "club": "everton", "item": "wage-offer", "printed": "£2 per week"}
    b = {"season": "1892-93", "club": "everton", "item": "bonus-limit", "printed": "£10"}
    c = {"season": "1893-94", "club": "everton", "item": "wage-offer", "printed": "£2 per week"}
    assert len({k(a), k(b), k(c)}) == 3
    assert k({"standing": "top", "season": "1890-91", "wage": 3}) == "top"


def test_field_value_rows_keep_one_row_per_fact():
    """R-734 fold (2026-12-04): bodies rows {id, field, value, printed} were keyed by id alone, 21 rows became 3."""
    k = fi.staging.key_of
    a = {"id": "ifab", "field": "seats", "value": 2, "printed": "two representatives (1892)"}
    b = {"id": "ifab", "field": "majorityRule", "value": "3/4", "printed": "three-fourths"}
    c = {"id": "ifab", "field": "seats", "value": 2, "printed": "two representatives (1906)"}
    assert len({k(a), k(b), k(c)}) == 3
    assert k({"id": "everton", "name": "Everton"}) == "everton"  # plain records keep their id key
    corr = {"kind": "person", "id": "x", "field": "born", "old": "1865", "new": "1870"}
    assert k(corr)[0] == "person"  # corrections keep their own key


def test_new_proposal_file_is_copied_verbatim(staging):
    """RB3-FOLD-1210 (2026-12-10): a new proposed file of per-row facts (coach spells: one club, many rows) kept one row
    per club, because `key_of` falls back to the club; with no top-level copy yet the file must arrive unchanged."""
    rows = [{"club": "boca-juniors", "person": "a-coach", "from": "1965-04-18"},
            {"club": "boca-juniors", "person": "b-coach", "from": "1965-09-01"},
            {"club": "river-plate", "person": "c-coach", "from": "1965-04-18"}]
    put(staging, "incoming/x/proposed/club_coaches_x.json", rows)
    res = fi.fold(staging, "x")
    assert res.outputs["proposed/club_coaches_x.json"] == rows
    assert res.stats["proposed/club_coaches_x.json"]["new"] == 3 and not res.conflicts


def test_wrapped_club_list_folds_into_a_list_proposal(staging):
    """RB3-FOLD-1210: a {batch, clubs: [...]} new_clubs.json was kept out whole as 'differs from the top-level file'."""
    put(staging, "proposed/new_clubs.json", [{"id": "a-ar-unresolved", "name": "A"}])
    put(staging, "incoming/x/proposed/new_clubs.json",
        {"batch": "x", "clubs": [{"id": "a-ar-unresolved", "name": "A"}, {"id": "b-ar-unresolved", "name": "B"}]})
    res = fi.fold(staging, "x")
    assert [c["id"] for c in res.outputs["proposed/new_clubs.json"]] == ["a-ar-unresolved", "b-ar-unresolved"]
