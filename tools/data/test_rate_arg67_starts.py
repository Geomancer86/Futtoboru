import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import gen_fill  # noqa: E402
import rate_arg67_starts as r  # noqa: E402


def _club(starts):
    people = [{"id": f"m{i}", "firstName": "M", "lastName": str(i), "notes": f"{r.MARK} x; {s} start. y"} for i, s in enumerate(starts)]
    sq = [{"club": "c", "players": [p["id"] for p in people],
           "ratings": {p["id"]: {"R": 0.5, "roles": [], "source": gen_fill.BAND_SOURCE} for p in people}}]
    return sq, people


def test_more_starts_rate_higher_inside_the_band_and_a_rerun_changes_nothing():
    sq, people = _club([30, 12, 1, 0])
    r.rate(sq, people, {"c": 0.4})
    rs = [sq[0]["ratings"][p["id"]]["R"] for p in people]
    assert rs == sorted(rs, reverse=True) and rs[0] > rs[-1]
    assert all(0.3 <= x <= 0.5 for x in rs)
    again = [dict(v) for v in sq[0]["ratings"].values()]
    r.rate(sq, people, {"c": 0.4})
    assert again == list(sq[0]["ratings"].values())


def test_starts_parse_and_bench_keeper_is_zero():
    assert r.starts_of("RB3-ARG67SQR: pages 1; 18 start. NEW") == 18
    assert r.starts_of("RB3-ARG67SQR: pages 1; 9 bench GK (A.S.). NEW") == 0
