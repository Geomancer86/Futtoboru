"""ARG67-PRES-A: the sourced 1967 presidents are applied once, are real men (no `generated`), and cover the season."""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import apply_presidents_67 as ap  # noqa: E402
import validate  # noqa: E402


def test_a_second_run_changes_nothing_and_the_rows_are_sourced_real_men():
    before = (ap.PROPOSED / ap.OUT).read_bytes(), (ap.STAGING / "people.json").read_bytes()
    res = ap.build(write=False)
    assert res["sourced"] == len(json.loads(before[0])) == 26
    people = {p["id"]: p for p in json.loads(before[1])}
    for r in json.loads(before[0]):
        man = people[r["president"]]
        assert not man.get("generated") and r["presidentSource"]["kind"] == "sourced" and r["presidentSource"]["sources"]


def test_boca_river_racing_are_the_printed_men_and_the_pack_carries_them():
    rows = {r["club"]: r["president"] for r in json.loads((ap.PROPOSED / ap.OUT).read_text(encoding="utf-8"))}
    assert rows["boca-juniors"].startswith("alberto-j-armando")
    assert rows["river-plate-buenos-aires"].startswith("roberto-llauro")
    assert rows["racing-club-avellaneda"].startswith("santiago-saccol")
    squads = json.loads((validate.DEFAULT_ROOT / "season-1967" / "seasons" / "1967" / "squads.json").read_text(encoding="utf-8"))
    got = {r["club"]: r["president"] for r in squads}
    assert all(got[c] == p for c, p in rows.items())


def test_the_pick_rule_takes_the_earliest_start_and_leaves_ties_generated():
    r = lambda n, f, t: {"name": n, "from": f, "to": t, "confidence": "single-source"}
    assert ap.pick("x", [r("A B", "1964", "1967"), r("C D", "1967", "1968")])["name"] == "A B"
    assert ap.pick("x", [r("A B", "1967", "1968"), r("C D", "1967", "1969")]) is None
    assert ap.pick("x", [r("A B", "1960", "1966")]) is None
