"""NATARG-10: the links between the printed Argentina internationals and the squads' men."""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import build_cap_links as b  # noqa: E402


def test_the_staged_file_is_what_the_builder_writes():
    assert b.main(["--check"]) == 0


def test_the_stars_of_1965_and_1967_are_one_man_with_their_caps():
    links = {l["id"]: l for l in b.build()[0]["links"]}
    for kept, other in (("antonio-rattin-1937", "antonio-ubaldo-rattin-boca-juniors-1967"),
                        ("luis-artime-1938", "luis-artime-club-atletico-independiente-1967"),
                        ("ermindo-onega-1940", "ermindo-angel-onega-river-plate-buenos-aires-1967")):
        people = links["same-man-cap-" + kept]["people"]
        assert people[0] == kept and other in people and any(p.startswith("nat-") for p in people)


def test_no_cap_record_is_two_men_and_every_link_has_two_sources():
    seen = set()
    for l in b.build()[0]["links"]:
        assert len({e["source"] for e in l["evidence"]}) >= 2, l["id"]
        for p in l["people"]:
            assert p not in seen, p
            seen.add(p)


def test_names_match_whole_or_not_at_all():
    n = lambda f, l: {"firstName": f, "lastName": l}
    assert b.same_name(n("Antonio", "Rattín"), n("Antonio Ubaldo", "Rattin"))
    assert not b.same_name(n("Daniel", "Onega"), n("Ermindo", "Onega"))
    assert not b.same_name(n("Oscar Alberto", "Más"), n("Oscar Pablo", "Más"))
