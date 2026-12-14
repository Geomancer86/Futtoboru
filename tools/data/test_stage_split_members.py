"""PACK-ARG68: the split block's printed zone lists are the staged tables. Run: python -m pytest tools/data/test_stage_split_members.py"""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import stage_split_members as ssm  # noqa: E402


def test_the_shipped_members_are_the_staged_zone_tables_and_a_rerun_writes_the_same_bytes():
    text = ssm.MANIFEST.read_text(encoding="utf-8")
    assert ssm.build(text) == text, "run python tools/data/stage_split_members.py"
    assert ssm.main(["--check"]) == 0


def test_1967_1968_and_1969_have_two_printed_zones_of_eleven():
    arg = [e for e in json.loads(ssm.MANIFEST.read_text(encoding="utf-8")) if e["id"] == "argentine-primera-division"][0]
    first = {b["from"]: b for b in arg["split"]["first"]["stages"]}
    zones = first["1968"]["stages"][0]
    assert zones["kind"] == "zones" and [len(z) for z in zones["members"]] == [11, 11]
    assert zones["members"][0][0] == "san-lorenzo-de-almagro" and zones["members"][1][0] == "velez-sarsfield"
    assert len({c for z in zones["members"] for c in z}) == 22
    for year, head0, head1 in (("1967", "racing-club-avellaneda", "platense"), ("1969", "boca-juniors", "racing-club-avellaneda")):
        z = first[year]["stages"][0]
        assert [len(m) for m in z["members"]] == [11, 11] and len({c for m in z["members"] for c in m}) == 22
        assert z["members"][0][0] == head0 and z["members"][1][0] == head1
