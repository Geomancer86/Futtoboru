"""SAME-MAN-B (D108): the shipped same-man links file and validate.py's checks of it."""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import promote_same_man  # noqa: E402
import validate  # noqa: E402


class Rep:
    def __init__(self):
        self.errors = []

    def error(self, where, msg):
        self.errors.append(f"{where}: {msg}")


def _ids(*people):
    ids = {k: {} for k in validate.KINDS}
    ids["person"] = {p: "x" for p in people}
    return ids


def _link(people, basis="two-reads", sources=("a", "b"), tie=False):
    return {"id": "same-man-" + people[0], "people": list(people), "basis": basis, "confidence": "medium",
            "note": "n", "evidence": [{"source": s, "prints": "p", "printsTie": tie} for s in sources]}


def _check(links, ids, squads):
    rep = Rep()
    aliases = {k: {} for k in validate.KINDS}
    validate.check_same_man([({"links": links}, "core/people/same_man_links.json")], ids, aliases, squads, rep)
    return rep.errors


def test_shipped_file_is_the_promoted_staging_file():
    assert promote_same_man.main(["--check"]) == 0
    doc, errs = promote_same_man.build()
    assert errs == []
    assert len(doc["links"]) == 59
    irusta = next(l for l in doc["links"] if l["id"] == "same-man-agustin-enrique-irusta-1942")
    assert irusta["people"][0] == "agustin-enrique-irusta-1942"
    assert "agustin-enrique-irusta-san-lorenzo-de-almagro-1967" in irusta["people"]


def test_a_good_link_passes_and_ids_outside_the_packs_are_ignored():
    squads = {"1965": [{"club": "c", "players": ["a-1942"]}], "1967": [{"club": "c", "players": ["a-c-1967"]}]}
    assert _check([_link(["a-1942", "a-c-1967", "a-c-1968"])], _ids("a-1942", "a-c-1967"), squads) == []
    assert _check([_link(["z-1942", "z-c-1967"])], _ids("a-1942"), squads) == []  # no id loaded


def test_two_ids_in_one_squad_are_two_men():
    squads = {"1967": [{"club": "c", "players": ["a-1942", "a-c-1967"]}]}
    errs = _check([_link(["a-1942", "a-c-1967"])], _ids("a-1942", "a-c-1967"), squads)
    assert any("stand in one squad" in e for e in errs)


def test_kept_id_missing_is_an_error():
    errs = _check([_link(["a-1942", "a-c-1967"])], _ids("a-c-1967"), {})
    assert any("kept person `a-1942` is in no loaded pack" in e for e in errs)


def test_a_link_is_never_inferred():
    ids = _ids("a-1942", "a-c-1967")
    assert any("never inferred" in e for e in _check([_link(["a-1942", "a-c-1967"], sources=("a", "a"))], ids, {}))
    assert any("never inferred" in e for e in _check([_link(["a-1942", "a-c-1967"], basis="printed-tie")], ids, {}))
    assert _check([_link(["a-1942", "a-c-1967"], basis="printed-tie", sources=("a",), tie=True)], ids, {}) == []
    assert any("never inferred" in e for e in _check([_link(["a-1942", "a-c-1967"], basis="name")], ids, {}))
