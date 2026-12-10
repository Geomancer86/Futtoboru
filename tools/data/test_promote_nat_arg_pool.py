"""NAT-ARG67 (D88): the sourced Argentina line-ups as the national side's pool and history (promote_nat_arg_pool.py)."""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import promote_nat_arg_pool as pool  # noqa: E402

CORE = pool.CORE


def load(name):
    return json.loads((CORE / name).read_text(encoding="utf-8"))


def test_shipped_files_are_what_the_tool_makes():
    capped, people, lineups = pool.build()
    assert load("internationals/capped.json") == capped
    assert load("internationals/lineups.json") == lineups
    have = {p["id"]: p for p in load("people.json")}
    for p in people:
        assert have[p["id"]] == p


def test_every_man_is_his_own_record_and_a_link_is_only_a_printed_one():
    capped = load("internationals/capped.json")
    persons = {p["id"] for p in load("people.json")}
    assert len({c["id"] for c in capped}) == len(capped)
    for c in capped:
        assert c["person"] in persons and c["person"] == "nat-" + c["id"][len("cap-"):]
        assert c["from"] <= c["firstCap"] <= c["lastCap"] <= c["until"]
        if "link" in c:
            assert c["link"] == c["id"][len("cap-"):], "the link is the staged id the research linked, never a name match"


def test_lineups_name_known_men_and_keep_no_score():
    capped = {c["id"] for c in load("internationals/capped.json")}
    lineups = load("internationals/lineups.json")
    assert lineups
    for m in lineups:
        assert len(m["xi"]) == 11
        assert set(m["xi"]) | set(m.get("subs", [])) <= capped
        assert not {"score", "result", "score_arg_first"} & set(m), "history only: no result is kept (D17)"


def test_men_born_unprinted_get_placeholder_births_marked_placeholder():
    own = {c["person"] for c in load("internationals/capped.json")}
    for p in load("people.json"):
        if p["id"] in own:
            assert p["confidence"] == "placeholder" and p["born"] != "1865-01-01"
