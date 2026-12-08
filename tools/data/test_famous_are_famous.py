"""H-02a (FUT-05 G3 "the famous are famous"): the shipped 1965 start packs rate their famous men as famous.

Reads the built packs (top_rated.py): Charlton's and Best's 1965-66 R is at or above Stiles', and the ten best men of each
country (England, Scotland, Argentina) are all capped or honoured men (sourced caps > 0 or an honour on their entry).
"""
import sys
from pathlib import Path

import pytest

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import evidence_rules as er  # noqa: E402
import ratings_from_evidence as rfe  # noqa: E402
import top_rated  # noqa: E402

MEN = top_rated.rated_men()


def r_of(pid):
    return next(r for r, p, *_ in MEN["england"] if p == pid)


def test_charlton_and_best_at_or_above_stiles():
    stiles = r_of("nobby-stiles-1942")
    assert r_of("bobby-charlton-1937") >= stiles
    assert r_of("george-best-1946") >= stiles


@pytest.mark.parametrize("country", top_rated.COUNTRIES)
def test_top_ten_are_capped_or_honoured(country):
    top = MEN[country][:10]
    assert len(top) == 10
    bare = [p for _r, p, _c, _k, caps, hon, _pos in top if not ((caps or 0) > 0 or hon)]
    assert not bare, f"{country}: top-10 men with no caps and no honours: {bare}"


def test_fame_term_is_absolute_and_position_free():
    """Caps count the same on any line, on a log scale; unknown caps and honours give no fame (never a null read as 0)."""
    assert rfe.fame_of({"caps": None, "honours": None}) is None
    assert rfe.fame_of({"caps": 0, "honours": []}) == 0
    assert rfe.fame_of({"caps": er.CAPS_FULL}) == pytest.approx(1.0)
    assert rfe.fame_of({"caps": 6}) < rfe.fame_of({"caps": 26}) < rfe.fame_of({"caps": 56}) == 1.0
    assert rfe.fame_of({"honours": [{"kind": "champion"}]}) == pytest.approx(er.HONOUR_WEIGHT["champion"])


def test_a_regular_half_does_not_outrank_a_capped_forward_on_counts():
    """The Stiles case on a fixture: a half with more apps but no caps ends below a capped, scoring forward."""
    rows = [{"person": "half", "season": "1965-66", "club": "c", "leagueApps": 39, "leagueGoals": 2, "cupApps": 7,
             "caps": 0, "honours": [{"kind": "champion"}]},
            {"person": "fwd", "season": "1965-66", "club": "c", "leagueApps": 31, "leagueGoals": 9, "cupApps": 5,
             "caps": 6, "honours": [{"kind": "champion"}]},
            {"person": "other", "season": "1965-66", "club": "c", "leagueApps": 42, "leagueGoals": 3, "cupApps": 0}]
    out = {r["person"]: r for r in rfe.build_season("1965-66", rows, {"half": "half-back", "fwd": "forward",
                                                                       "other": "forward"}, {})}
    assert out["fwd"]["R"] > out["half"]["R"]
    assert out["other"]["R"] <= er.FORM_CEILING  # counts alone stop at the form ceiling


def test_no_shipped_squad_holds_dict_text_honours():
    """H-02b: apply_evidence once wrote honours as Python dict reprs; every shipped pack holds kinds only."""
    import validate
    bad = [f.parent.name for f in sorted(validate.DEFAULT_ROOT.glob("season-*/seasons/*/squads.json"))
           if "\"{'" in f.read_text(encoding="utf-8")]
    assert not bad, f"dict-text honours in: {bad}"
