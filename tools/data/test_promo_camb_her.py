"""PROMO-CAMB-HER: Cambridge United and Hereford United exist in the 1965-66 pack so the ER66-07 re-election vote can
pin them by id (1970 and 1972): a club, a ground, and a squad of at least an eleven (the outsider rule)."""
import json
from pathlib import Path

PACK = Path(__file__).resolve().parents[2] / "futtoboru-core/src/main/resources/gamedata/season-1965-66"


def _read(rel):
    return json.loads((PACK / rel).read_text(encoding="utf-8"))


def test_pinned_clubs_are_outsiders_that_can_apply():
    clubs = {c["id"]: c for c in _read("clubs.json")}
    grounds = {g["id"]: g for g in _read("grounds.json")}
    squads = {s["club"]: s for s in _read("seasons/1965-66/squads.json")}
    ids = _read("ids.json")["ids"]
    for club, ground in (("cambridge-united", "abbey-stadium-cambridge"), ("hereford-united", "hereford-united-ground")):
        assert clubs[club]["sources"] and clubs[club]["country"] == "england"
        assert squads[club]["ground"] == ground and ground in grounds
        assert len(squads[club]["players"]) >= 11
        assert club in ids["club"] and ground in ids["ground"]
    assert grounds["abbey-stadium-cambridge"]["name"] == "Abbey Stadium"
    assert grounds["hereford-united-ground"]["name"] == "Edgar Street"
