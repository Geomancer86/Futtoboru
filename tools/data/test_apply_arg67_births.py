"""ARG67-BIRTHS-APPLY: sourced rows verify, low rows stay unverified, none rows are untouched, a second run changes nothing."""
import copy
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import apply_arg67_births as ab  # noqa: E402
import staging as st  # noqa: E402


def _rows():
    return [{"person_id": "a-1967", "birth": "1932-07-13", "sources": "https://x/1 | https://x/2", "confidence": "sourced"},
            {"person_id": "b-1967", "birth": "1939-05-22", "sources": "https://x/3", "confidence": "low"}]


def _people():
    return [{"id": i, "born": "1865-01-01", "confidence": "placeholder", "sources": ["https://x/0"], "notes": "n."}
            for i in ("a-1967", "b-1967", "c-1967")]


def test_confidence_words_and_a_rerun():
    people = _people()
    assert ab.apply(people, _rows()) == 2
    a, b, c = people
    assert (a["born"], a["confidence"]) == ("1932-07-13", "verified") and "sourced (two different" in a["notes"]
    assert (b["born"], b["confidence"]) == ("1939-05-22", "unverified") and "low (one read)" in b["notes"]
    assert a["sources"] == ["https://x/0", "https://x/1", "https://x/2"]
    assert c["born"] == "1865-01-01" and c["confidence"] == "placeholder"
    again = copy.deepcopy(people)
    assert ab.apply(again, _rows()) == 0 and again == people


def test_the_csv_rows_are_applied_to_staging_and_only_known_words_appear():
    rs = ab.rows()
    assert {r["confidence"] for r in rs} == {"sourced", "low"} and all(r["birth"] for r in rs)
    by = {p["id"]: p for p in st.read(st.DEFAULT_STAGING / "people.json")}
    for r in rs:
        p = by[r["person_id"]]
        assert p["born"] == r["birth"] and p["confidence"] == ab.CONFIDENCE[r["confidence"]]
