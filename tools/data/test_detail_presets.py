"""LD-01 (D73, docs/design/LEAGUE_DETAIL.md): the league-detail words, their old-name aliases and detail/presets.json."""
import copy
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import validate  # noqa: E402

PRESETS = validate.DEFAULT_ROOT / "core" / "detail" / "presets.json"


def _shipped():
    return json.loads(PRESETS.read_text(encoding="utf-8"))


def _errors(data):
    rep = validate.Report()
    validate.check_detail_presets(data, "detail/presets.json", rep)
    return rep.errors


def test_words_and_aliases():
    assert validate.DETAIL_WORDS == ("full", "quick", "squads", "scores", "names", "off")
    for w in validate.DETAIL_WORDS:
        assert validate.detail_word(w) == w
        assert validate.detail_word(w.upper()) == w
    assert validate.detail_word("L0") == "scores"
    assert validate.detail_word("L1") == "squads"
    assert validate.detail_word("l2") == "full"
    assert validate.detail_word("digest") == "scores"
    assert validate.detail_word("L3") is None
    assert validate.detail_word(None) is None


def test_shipped_presets_validate():
    data = _shipped()
    assert _errors(data) == []
    assert [p["id"] for p in data] == ["tiers", "home", "deep"]
    assert [p["id"] for p in data if p.get("default")] == ["tiers"]


def test_historical_world_is_todays_world():
    tiers = {p["id"]: p for p in _shipped()}["tiers"]
    rows = {c["country"]: (c["detail"], c["playable"]) for c in tiers["countries"]}
    assert rows == {"england": ("full", True), "scotland": ("full", False), "argentina": ("scores", False),
                    "ireland": ("full", True), "wales": ("full", True)}


def test_playable_needs_quick_or_full():
    data = _shipped()
    bad = copy.deepcopy(data)
    bad[0]["rules"][1]["playable"] = True  # T1 feeders: names
    assert any("playable needs" in e for e in _errors(bad))
    bad = copy.deepcopy(data)
    bad[0]["countries"][2]["playable"] = True  # Argentina: scores
    assert any("playable needs" in e for e in _errors(bad))


def test_one_default_unique_ids_every_tier_once():
    data = _shipped()
    bad = copy.deepcopy(data)
    bad[1]["default"] = True
    assert any("exactly one preset" in e for e in _errors(bad))
    bad = copy.deepcopy(data)
    bad[2]["id"] = "home"
    assert any("listed 2 times" in e for e in _errors(bad))
    bad = copy.deepcopy(data)
    bad[1]["rules"] = [r for r in bad[1]["rules"] if r["scope"] != "T4"]
    assert any("no rule for T4" in e for e in _errors(bad))
    bad = copy.deepcopy(data)
    bad[0]["rules"].append(dict(bad[0]["rules"][0]))
    assert any("set twice" in e for e in _errors(bad))
    bad = copy.deepcopy(data)
    bad[0]["countries"].append(dict(bad[0]["countries"][0]))
    assert any("set twice" in e for e in _errors(bad))


def test_field_spec_takes_only_the_words():
    """Presets use the six words; the old names are read only from the foreign manifest (detail_word)."""
    good = _shipped()[0]
    rep = validate.Report()
    validate.check_record(good, "detail_preset", "p", rep, [])
    assert rep.errors == []
    bad = copy.deepcopy(good)
    bad["rules"][0]["detail"] = "L1"
    rep = validate.Report()
    validate.check_record(bad, "detail_preset", "p", rep, [])
    assert any("rules[0].detail" in e for e in rep.errors)
