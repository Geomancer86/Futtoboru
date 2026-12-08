"""Tests for fill_squad.py (PREP-FILL). Run: python -m pytest tools/data/test_fill_squad.py"""
import json
import sys
from pathlib import Path

import pytest

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import fill_squad as fs  # noqa: E402


def put(root, rel, data):
    p = root / rel
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8", newline="\n")


@pytest.fixture
def staging(tmp_path):
    d = tmp_path / "staging"
    put(d, "clubs.json", [{"id": "tclub", "country": "england", "sources": ["https://example.org/c"]}])
    put(d, "people.json", [{"id": "real-man-1860", "firstName": "Real", "lastName": "Man"}])
    put(d, "seasons/1888-89/squads.json",
        [{"club": "tclub", "players": ["real-man-1860", "other-man-1862"]}])
    return d


def run(staging, seed=1, to=14, **kw):
    return fs.fill("tclub", "1888-89", to, seed, staging, fs.CORE, **kw)


def test_slug_folds_accents_to_ascii():
    assert fs.slug("Ríos") == "rios"
    assert fs.slug("José Ángel") == "jose-angel"
    assert fs.slug("O'Neill") == "oneill"


def test_deterministic_and_seed_changes_men(staging):
    assert run(staging) == run(staging)
    assert [p["id"] for p in run(staging, seed=2)["people"]] != [p["id"] for p in run(staging)["people"]]


def test_count_marks_and_ages(staging):
    b = run(staging)
    assert len(b["people"]) == 12
    for p in b["people"]:
        assert p["confidence"] == "placeholder" and p["generated"] is True and p["notes"] and p["sources"]
        assert 18 <= 1888 - int(p["born"]) <= 32
        assert p["id"].endswith(p["born"])
        assert b["squad"]["ratings"][p["id"]]["tier"] in (2, 3)
        assert b["squad"]["positions"][p["id"]]["source"] == "placeholder"


def test_no_id_collisions(staging):
    ids = [p["id"] for p in run(staging)["people"]]
    assert len(ids) == len(set(ids))
    taken = fs.person_ids(staging, fs.CORE)
    assert not taken & set(ids)
    for seed in range(40):   # many seeds: never a collision with staging, core or the batch
        got = [p["id"] for p in run(staging, seed=seed)["people"]]
        assert len(got) == len(set(got)) and not taken & set(got)


def test_positions_complete_a_235_with_cover(staging):
    b = run(staging)
    slots = b["slots"]
    for slot, target in fs.SLOT_TARGET.items():
        assert slots[slot] >= target, slot
    assert sum(slots.values()) == 14
    assert slots["goalkeeper"] >= 2 or sum(slots.values()) < 12


def test_known_positions_and_exclude(staging):
    b = run(staging, known={"real-man-1860": ("goalkeeper", "wp-player")}, exclude=("other-man-1862",))
    assert len(b["people"]) == 13   # only the excluded man does not count
    assert b["squad"]["positions"]["real-man-1860"] == {"position": "goalkeeper", "source": "wp-player"}


def test_full_squad_is_an_error(staging):
    with pytest.raises(SystemExit):
        run(staging, to=2)


def test_write_batch_files(staging):
    d = fs.write_batch(run(staging), staging)
    assert d.name == "FILL-tclub-1888-89"
    assert len(json.loads((d / "people.json").read_text(encoding="utf-8"))) == 12
    sq = json.loads((d / "seasons/1888-89/squads.json").read_text(encoding="utf-8"))
    assert sq[0]["club"] == "tclub" and len(sq[0]["players"]) == 12
    assert set(sq[0]["positions"]) == set(sq[0]["players"]) == set(sq[0]["ratings"])


def test_rg1b_names_from_club_country_pool_by_birth_decade_no_alias(tmp_path):
    """RG-1b: an Argentine club draws the Argentine pool (no argentina->england alias), a Scottish club Scotland's;
    each man's names come from his birth decade, and no barred (sourced) full name is drawn."""
    import name_pool as names
    d = tmp_path / "staging"
    put(d, "clubs.json", [{"id": "aclub", "country": "argentina", "sources": []},
                          {"id": "sclub", "country": "scotland", "sources": []}])
    put(d, "people.json", [])
    put(d, "seasons/1965/squads.json", [])
    assert not hasattr(fs, "POOL_ALIAS")
    for club, country in (("aclub", "argentina"), ("sclub", "scotland")):
        pool = names.load(country)
        men = fs.fill(club, "1965", 20, 1, d, fs.CORE)["people"]
        for p in men:
            dec = names.decade_for(pool, int(p["born"]))
            assert p["country"] == country
            assert p["firstName"] in dec["firstNames"] and p["lastName"] in dec["lastNames"]
            assert not names.is_barred(pool, p["firstName"], p["lastName"])
