"""Tests for promote_season.py (PREP-DRY): the dry-run promotion of one staged season into a temp gamedata copy."""
import hashlib
import json
import sys

import pytest
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import promote_season as pseason  # noqa: E402
import staging as st  # noqa: E402
import validate  # noqa: E402

PERSON = {"id": "tiny-man-1865", "firstName": "Tiny", "lastName": "Man", "born": "1865", "country": "england",
          "confidence": "placeholder", "sources": ["https://example.org/p"]}
CLUB = {"id": "tiny-town", "name": "Tiny Town", "country": "england", "sources": ["https://example.org/c"]}


def put(root, rel, data):
    p = root / rel
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(data, indent=2), encoding="utf-8")


def core_digest():
    h = hashlib.sha256()
    for p in sorted(validate.DEFAULT_ROOT.rglob("*")):
        if p.is_file():
            h.update(p.as_posix().encode() + p.read_bytes())
    return h.hexdigest()


def season_staging(tmp_path, with_club=True, dupes=False):
    d = tmp_path / "stg"
    put(d, "clubs.json", [CLUB] if with_club else [])
    put(d, "grounds.json", [])
    put(d, "competitions.json", [])
    put(d, "people.json", [PERSON])
    put(d, "text/en/history.json", {"person": {"tiny-man-1865": {"bio": "A tiny man.", "sources": ["https://example.org/p"]}}})
    put(d, "seasons/1889-90/season.json",
        {"id": "1889-90", "name": "1889-90 Season", "description": "t", "start": "1889-04-01T04:00:00",
         "sources": ["https://example.org/s"], "countries": ["england"], "editions": []})
    squads = [{"club": "tiny-town", "players": ["tiny-man-1865"]}]
    if dupes:
        squads.append({"club": "everton", "players": ["tiny-man-1865"]})
    put(d, "seasons/1889-90/squads.json", squads)
    return d


def test_copies_the_season_and_its_records_and_never_touches_core(tmp_path):
    before = core_digest()
    out = tmp_path / "out"
    res = pseason.promote_season("1889-90", season_staging(tmp_path), validate.DEFAULT_ROOT, out, generate=False)
    assert res.blockers == []
    assert res.added["club"] == ["tiny-town"] and res.added["person"] == ["tiny-man-1865"]
    assert res.numbered == 3  # club, person, season
    assert (out / "core" / "seasons" / "1889-90" / "squads.json").exists()
    manifest = json.loads((out / "core" / "pack.json").read_text(encoding="utf-8"))
    assert "1889-90" in manifest["seasons"] and "seasons/1889-90/squads.json" in manifest["files"]
    ids = json.loads((out / "core" / "ids.json").read_text(encoding="utf-8"))["ids"]
    assert "tiny-man-u" in ids["person"] and "tiny-town" in ids["club"]
    assert core_digest() == before


def test_a_retired_alias_id_resolves_to_the_kept_core_record(tmp_path):
    """PROMO-PEOPLE dedupes: a staged squad still naming a retired id (core aliases.json) is no blocker, and the
    copied season points at the kept core id."""
    stg = season_staging(tmp_path)
    put(stg, "seasons/1889-90/squads.json",
        [{"club": "tiny-town", "players": ["tiny-man-1865", "bob-kelso-1863", "bob-kelso-1865"]}])
    out = tmp_path / "out"
    res = pseason.promote_season("1889-90", stg, validate.DEFAULT_ROOT, out, generate=False)
    assert not any("bob-kelso-1863" in b for b in res.blockers)
    copied = json.loads((out / "core" / "seasons" / "1889-90" / "squads.json").read_text(encoding="utf-8"))
    assert copied[0]["players"].count("bob-kelso-1865") == 1 and "bob-kelso-1863" not in copied[0]["players"]


def test_a_club_in_neither_core_nor_staging_is_a_blocker(tmp_path):
    res = pseason.promote_season("1889-90", season_staging(tmp_path, with_club=False), validate.DEFAULT_ROOT,
                                 tmp_path / "out")
    assert any("club `tiny-town`" in b for b in res.blockers)


def test_unknown_season_is_a_blocker(tmp_path):
    res = pseason.promote_season("1899-00", season_staging(tmp_path), validate.DEFAULT_ROOT, tmp_path / "out")
    assert res.blockers and not res.files


def test_strict_flags_a_double_squad_man_and_restores_the_flag(tmp_path, monkeypatch):
    stg = season_staging(tmp_path, dupes=True)
    monkeypatch.setattr(pseason.season_rules, "STRICT_SQUAD_DUPLICATES", False)  # the repo flag is on since PREP-DRY2
    flag = pseason.season_rules.STRICT_SQUAD_DUPLICATES
    lax = pseason.promote_season("1889-90", stg, validate.DEFAULT_ROOT, tmp_path / "a")
    strict = pseason.promote_season("1889-90", stg, validate.DEFAULT_ROOT, tmp_path / "b", strict=True)
    assert not any("no sourced `moves`" in e for e in lax.errors)
    assert any("no sourced `moves`" in e for e in strict.errors)
    assert pseason.season_rules.STRICT_SQUAD_DUPLICATES == flag


def test_staging_promote_command_runs_and_reports(tmp_path, capsys):
    stg = season_staging(tmp_path)
    code = st.main(["promote", "--season", "1889-90", "--dry-run", "--out", str(tmp_path / "o"),
                    "--staging", str(stg)])
    assert code == 0
    assert "0 blockers, 0 validator errors" in capsys.readouterr().out


def test_chained_seasons_build_on_one_copy_in_order(tmp_path, capsys):
    stg = season_staging(tmp_path)
    nxt = stg / "seasons" / "1890-91"
    nxt.mkdir(parents=True)
    for f in ("season.json", "squads.json"):
        text = (stg / "seasons" / "1889-90" / f).read_text(encoding="utf-8").replace("1889-90", "1890-91").replace("1889-04", "1890-04")
        (nxt / f).write_text(text, encoding="utf-8")
    out = tmp_path / "chain"
    code = st.main(["promote", "--season", "1889-90,1890-91", "--dry-run", "--out", str(out), "--staging", str(stg)])
    text = capsys.readouterr().out
    assert code == 0 and text.count("PACK dry run") == 2, text
    manifest = json.loads((out / "core" / "pack.json").read_text(encoding="utf-8"))
    assert manifest["seasons"][-2:] == ["1889-90", "1890-91"]
    # the second season finds tiny-town already in the copy: nothing is added twice
    assert text.split("PACK dry run")[2].count("0 club") == 1


def test_placeholder_person_ids_get_non_dated_ids_and_a_mapping_file(tmp_path):
    stg = season_staging(tmp_path)
    twin = dict(PERSON, id="tiny-man-1865-2")
    born = dict(PERSON, id="big-lad-1865", firstName="Big", lastName="Lad", born="1866-11-26")
    put(stg, "people.json", [PERSON, twin, born])
    put(stg, "seasons/1889-90/squads.json",
        [{"club": "tiny-town", "players": ["tiny-man-1865", "tiny-man-1865-2", "big-lad-1865"]}])
    out = tmp_path / "out"
    res = pseason.promote_season("1889-90", stg, validate.DEFAULT_ROOT, out, generate=False)
    assert res.renamed == {"tiny-man-1865": "tiny-man-u", "tiny-man-1865-2": "tiny-man-u2",
                           "big-lad-1865": "big-lad-1866"}
    assert json.loads((out / "person_id_map.json").read_text(encoding="utf-8")) == dict(sorted(res.renamed.items()))
    squads = json.loads((out / "core" / "seasons" / "1889-90" / "squads.json").read_text(encoding="utf-8"))
    assert squads[0]["players"] == ["tiny-man-u", "tiny-man-u2", "big-lad-1866"]
    ids = {p["id"] for p in json.loads((out / "core" / "people.json").read_text(encoding="utf-8"))}
    assert {"tiny-man-u", "tiny-man-u2", "big-lad-1866"} <= ids and "tiny-man-1865" not in ids
    text = json.loads((out / "core" / "text" / "en" / "history.json").read_text(encoding="utf-8"))
    assert "tiny-man-u" in text["person"]
    # staging itself is untouched
    assert "tiny-man-1865" in {p["id"] for p in json.loads((stg / "people.json").read_text(encoding="utf-8"))}


def test_mapping_survives_a_chained_season(tmp_path):
    stg = season_staging(tmp_path)
    nxt = stg / "seasons" / "1890-91"
    nxt.mkdir(parents=True)
    for f in ("season.json", "squads.json"):
        text = (stg / "seasons" / "1889-90" / f).read_text(encoding="utf-8").replace("1889-90", "1890-91").replace("1889-04", "1890-04")
        (nxt / f).write_text(text, encoding="utf-8")
    out = tmp_path / "chain"
    pseason.run("1889-90,1890-91", stg, validate.DEFAULT_ROOT, out, generate=False)
    squads = json.loads((out / "core" / "seasons" / "1890-91" / "squads.json").read_text(encoding="utf-8"))
    assert squads[0]["players"] == ["tiny-man-u"]


def test_staged_era_event_and_start_season_apply_to_the_copy_only(tmp_path):
    stg = season_staging(tmp_path)
    put(stg, "era/promotion_events.json", [{
        "id": "league-1889-test-second", "kind": "authority", "authority": "football-league", "announced": "1889-05-01",
        "effective": "1889-09-01", "dateCertainty": "month",
        "effects": [{"param": "league.secondDivisionClubs", "op": "set", "value": 12}],
        "message": {"key": "era.league-1889-test-second"}, "confidence": "unverified", "sources": ["https://example.org/e"]}])
    out = tmp_path / "out"
    res = pseason.promote_season("1889-90", stg, validate.DEFAULT_ROOT, out, generate=False)
    assert res.era_events == ["league-1889-test-second"]
    events = json.loads((out / "core" / "era" / "events.json").read_text(encoding="utf-8"))
    assert any(e["id"] == "league-1889-test-second" for e in events)
    base = json.loads((out / "core" / "era" / "baseline.json").read_text(encoding="utf-8"))
    assert base["parameters"]["league"]["secondDivisionClubs"] == 12
    assert "1893-94" in pseason.START_SEASONS
    real = json.loads((validate.DEFAULT_ROOT / "core" / "era" / "events.json").read_text(encoding="utf-8"))
    assert not any(e["id"] == "league-1889-test-second" for e in real)


def test_generated_fill_labels_births_ratings_and_tops_up_to_11_never_overwriting_sourced(tmp_path):
    stg = season_staging(tmp_path)
    exact = dict(PERSON, id="exact-lad-1865", firstName="Exact", lastName="Lad", born="1866-11-26", confidence="unverified")
    put(stg, "people.json", [PERSON, exact])
    put(stg, "seasons/1889-90/squads.json",
        [{"club": "tiny-town", "players": ["tiny-man-1865", "exact-lad-1865"], "ratings": {
            "exact-lad-1865": {"tier": 4, "roles": [], "source": "https://example.org/r"}}}])
    out = tmp_path / "out"
    res = pseason.promote_season("1889-90", stg, validate.DEFAULT_ROOT, out)
    assert res.blockers == [] and res.errors == []
    people = {p["id"]: p for p in json.loads((out / "core" / "people.json").read_text(encoding="utf-8"))}
    sq = json.loads((out / "core" / "seasons" / "1889-90" / "squads.json").read_text(encoding="utf-8"))[0]
    assert people["exact-lad-1866"]["born"] == "1866-11-26" and not people["exact-lad-1866"].get("generated")
    assert sq["ratings"]["exact-lad-1866"]["tier"] == 4  # the sourced rating stays
    tiny = people["tiny-man-u"]
    assert tiny["generated"] is True and len(tiny["born"]) == 10
    assert len(sq["players"]) == 11 and res.generated["men"] == 9
    assert all(pid in sq["ratings"] for pid in sq["players"])
    # deterministic
    again = pseason.promote_season("1889-90", stg, validate.DEFAULT_ROOT, tmp_path / "out2")
    assert json.loads((tmp_path / "out2" / "core" / "seasons" / "1889-90" / "squads.json").read_text(encoding="utf-8")) == [sq]
    assert again.generated == res.generated


def test_generated_positions_fill_the_2_3_5_and_keep_sourced_ones(tmp_path):
    stg = season_staging(tmp_path)
    put(stg, "seasons/1889-90/squads.json", [{"club": "tiny-town", "players": ["tiny-man-1865"], "positions": {
        "tiny-man-1865": {"position": "half-back", "source": "wp-player"}}}])
    out = tmp_path / "out"
    res = pseason.promote_season("1889-90", stg, validate.DEFAULT_ROOT, out)
    assert res.errors == [] and res.generated["positions"] == 10
    sq = json.loads((out / "core" / "seasons" / "1889-90" / "squads.json").read_text(encoding="utf-8"))[0]
    pos = sq["positions"]
    assert pos["tiny-man-u"] == {"position": "half-back", "source": "wp-player"}  # sourced kept
    kinds = [v["position"] for v in pos.values()]
    assert len(pos) == 11 and kinds.count("goalkeeper") == 1 and kinds.count("full-back") == 2
    assert all(v["source"] == "placeholder" for k, v in pos.items() if k != "tiny-man-u")


def test_generated_ground_capacity_from_record_never_overwrites_sourced(tmp_path):
    stg = season_staging(tmp_path)
    grounds = [{"id": "tiny-park", "name": "Tiny Park", "sources": ["https://example.org/g"]},
               {"id": "sure-park", "name": "Sure Park", "capacity": 7000, "sources": ["https://example.org/g"]}]
    put(stg, "grounds.json", grounds)
    put(stg, "clubs.json", [CLUB, dict(CLUB, id="sure-town", name="Sure Town")])
    put(stg, "seasons/1889-90/squads.json", [{"club": "tiny-town", "ground": "tiny-park", "players": ["tiny-man-1865"]},
                                              {"club": "sure-town", "ground": "sure-park", "players": []}])
    put(stg, "proposed/ground_history_R-1.json", [{"ground": "tiny-park", "season": "1889-90", "capacity": None,
                                                    "recordGate": [{"crowd": 9000, "date": "1888"}]}])
    out = tmp_path / "out"
    res = pseason.promote_season("1889-90", stg, validate.DEFAULT_ROOT, out)
    assert res.errors == [] and res.generated["capacities"] == 1
    gs = {g["id"]: g for g in json.loads((out / "core" / "grounds.json").read_text(encoding="utf-8"))}
    step = gs["tiny-park"]["capacityHistory"][0]
    assert step["from"] == 1889 and 9000 <= step["capacity"] <= 11500 and step["confidence"] == "placeholder"
    assert step["notes"].startswith("generated") and "record" in step["notes"]
    assert gs["sure-park"]["capacity"] == 7000 and "capacityHistory" not in gs["sure-park"]  # sourced kept
    pseason.promote_season("1889-90", stg, validate.DEFAULT_ROOT, tmp_path / "out2")  # deterministic
    assert (tmp_path / "out2" / "core" / "grounds.json").read_bytes() == (out / "core" / "grounds.json").read_bytes()


def _promoted_squad_size(tmp_path, people, name):
    stg = season_staging(tmp_path)
    put(stg, "people.json", people)
    put(stg, "seasons/1889-90/squads.json", [{"club": "tiny-town", "players": [p["id"] for p in people]}])
    out = tmp_path / name
    res = pseason.promote_season("1889-90", stg, validate.DEFAULT_ROOT, out)
    sq = json.loads((out / "core" / "seasons" / "1889-90" / "squads.json").read_text(encoding="utf-8"))[0]
    return res, sq


def test_staged_generated_men_count_toward_the_11_no_double_fill(tmp_path):
    men = [dict(PERSON, id=f"gen-man-{i}-1865", firstName="Gen", lastName=f"Man{i}", generated=True, confidence="placeholder")
           for i in range(11)]
    res, sq = _promoted_squad_size(tmp_path, men, "o1")
    assert len(sq["players"]) == 11 and res.generated["men"] == 0


def test_six_real_men_get_five_generated(tmp_path):
    men = [dict(PERSON, id=f"real-man-{i}-1865", firstName="Real", lastName=f"Man{i}") for i in range(6)]
    res, sq = _promoted_squad_size(tmp_path, men, "o2")
    assert len(sq["players"]) == 11 and res.generated["men"] == 5



def _promote_n(tmp_path, n, name, **kw):
    men = [dict(PERSON, id=f"real-man-{i}-1865", firstName="Real", lastName=f"Man{i}") for i in range(n)]
    stg = season_staging(tmp_path)
    put(stg, "people.json", men)
    put(stg, "seasons/1889-90/squads.json", [{"club": "tiny-town", "players": [p["id"] for p in men]}])
    out = tmp_path / name
    res = pseason.promote_season("1889-90", stg, validate.DEFAULT_ROOT, out, **kw)
    return res, out, json.loads((out / "core" / "seasons" / "1889-90" / "squads.json").read_text(encoding="utf-8"))[0]


def test_squad_target_16_tops_up_to_16_and_regenerating_is_idempotent(tmp_path):
    res, out, sq = _promote_n(tmp_path, 6, "t16", squad_target=16)
    assert len(sq["players"]) == 16 and res.generated["men"] == 10
    core = out / "core"
    before = (core / "seasons" / "1889-90" / "squads.json").read_bytes(), (core / "people.json").read_bytes()
    again = pseason.Result()
    pseason._generate(core, "1889-90", set(), again, 16)
    after = (core / "seasons" / "1889-90" / "squads.json").read_bytes(), (core / "people.json").read_bytes()
    assert again.generated["men"] == 0 and after == before, "no man added, removed or duplicated"


def test_default_squad_target_is_11_and_the_pack_manifest_is_the_source(tmp_path):
    import gen_fill
    res, _, sq = _promote_n(tmp_path, 6, "t11")
    assert len(sq["players"]) == 11 and res.generated["men"] == 5
    assert gen_fill.squad_target({}) == 11 and gen_fill.squad_target({"squadTarget": 16}) == 16
    assert gen_fill.squad_target({"squadTarget": 0}) == 11 and gen_fill.squad_target({"squadTarget": True}) == 11
    root = tmp_path / "gd"
    put(root, "season-x/pack.json", {"seasons": ["1893"], "squadTarget": 16})
    put(root, "core/pack.json", {"seasons": ["1888-89"]})
    assert pseason._pack_squad_target(root, "1893") == 16 and pseason._pack_squad_target(root, "1888-89") == 11
    shipped = json.loads((validate.DEFAULT_ROOT / "season-1893" / "pack.json").read_text(encoding="utf-8"))
    assert gen_fill.squad_target(shipped) == 16


def _fillers(people: dict, ids) -> list:
    return [pid for pid in ids if people.get(pid, {}).get("generated")
            and str(people[pid].get("notes", "")).startswith(("Generated filler for ", "Generated man for "))]


@pytest.mark.parametrize("season", ["1893", "1889-90"])
def test_re_promoting_a_shipped_season_keeps_its_filler_ids(tmp_path, season):
    """FIX-FILLER-IDS: staging holds only the season's real men; a fresh promotion reuses the shipped pack's fillers
    (same ids, same records) instead of minting new -g<n> men, so ids.json does not churn and saves still find them."""
    shipped_dir = validate.DEFAULT_ROOT / f"season-{season}"
    shipped_people = {p["id"]: p for p in json.loads((shipped_dir / "people.json").read_text(encoding="utf-8"))}
    shipped_sq = json.loads((shipped_dir / "seasons" / season / "squads.json").read_text(encoding="utf-8"))
    shipped = {sq["club"]: _fillers(shipped_people, sq["players"]) for sq in shipped_sq}
    assert sum(map(len, shipped.values())) > 0
    out = tmp_path / "out"
    res = pseason.promote_season(season, pseason.DEFAULT_STAGING, validate.DEFAULT_ROOT, out)
    assert res.blockers == []
    people = {p["id"]: p for p in json.loads((out / "core" / "people.json").read_text(encoding="utf-8"))}
    promoted = {sq["club"]: sq["players"] for sq in
                json.loads((out / "core" / "seasons" / season / "squads.json").read_text(encoding="utf-8"))}
    for club, ids in shipped.items():
        got = _fillers(people, promoted.get(club, []))  # the shipped fillers, slot by slot; no new id while one is left
        assert got == ids[:len(got)], f"{club}: filler ids changed"
        if season == "1893":  # pack squadTarget 16 = what promote tops up to: every shipped filler comes back
            assert got == ids, f"{club}: filler ids changed"
        assert all(people[pid] == shipped_people[pid] for pid in got)
