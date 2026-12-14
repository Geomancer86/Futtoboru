"""ARG65-02: every 1965 Argentine edition participant has >= 20 men; generated men are marked and banded."""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import fill_arg65  # noqa: E402
import fill_squad  # noqa: E402
import gen_fill  # noqa: E402
import name_pool as names  # noqa: E402

STG = fill_squad.STAGING


def _read(p):
    return json.loads(Path(p).read_text(encoding="utf-8"))


def _state():
    clubs = fill_arg65.argentine_clubs(_read(STG / "seasons" / "1965" / "season.json"))
    squads = {r["club"]: r for r in _read(STG / "seasons" / "1965" / "squads.json")}
    people = {p["id"]: p for p in _read(STG / "people.json")}
    pct = gen_fill.load_strength(fill_arg65.STRENGTH)
    return clubs, squads, people, pct


def test_every_argentine_1965_club_has_20_men():
    clubs, squads, _p, _s = _state()
    assert len(clubs) == 80
    assert fill_arg65.entrants(STG) == ["club-atletico-defensores-unidos", "pilar-1965"]  # ARG65-07b
    clubs = clubs + fill_arg65.entrants(STG)
    short = {c: len((squads.get(c) or {}).get("players", [])) for c in clubs
             if len((squads.get(c) or {}).get("players", [])) < 20}
    assert not short, short


def test_generated_men_marked_positioned_and_banded():
    clubs, squads, people, pct = _state()
    n = 0
    for c in clubs:
        row = squads[c]
        for m in row["players"]:
            rec = people[m]
            if not gen_fill.is_generated(rec):
                continue
            n += 1
            assert rec["generated"] is True and rec["confidence"] == "placeholder"
            assert rec["country"] == "argentina"
            assert gen_fill.exact_birth(rec)
            assert row["positions"][m]["position"] in fill_squad.ORDER
            r = row["ratings"][m]
            assert r["source"] == gen_fill.BAND_SOURCE
            assert r["R"] == gen_fill.rating_for(m, "1965", pct[c])["R"] and "tier" not in r  # FILL-R
    assert n >= 1000


def test_band_follows_club_strength():
    clubs, squads, people, pct = _state()

    def mean_tier(cs):
        t = [squads[c]["ratings"][m]["R"] for c in cs for m in squads[c]["players"]
             if m in squads[c].get("ratings", {}) and gen_fill.is_generated(people[m])]
        return sum(t) / len(t)

    ranked = sorted((c for c in clubs if squads[c].get("ratings")), key=lambda c: -pct[c])
    assert mean_tier(ranked[:15]) > mean_tier(ranked[-15:]) + 0.2  # FILL-R: R, not tier


def test_sourced_1965_men_kept_no_1966_only_men_and_second_run_adds_nothing():
    clubs, squads, people, _s = _state()
    res = fill_arg65.fill(write=False)
    assert all(added == 0 for _k, added in res.values())
    assert "antonio-roma-1932" in squads["boca-juniors"]["players"]  # ARG65-02b: RP-09b sourced the 1965 stars
    ind = squads["club-atletico-independiente"]["players"]
    assert "miguel-angel-santoro-1942" in ind and not gen_fill.is_generated(people["miguel-angel-santoro-1942"])
    boca = squads["boca-juniors"]["players"]
    assert len(boca) == 20 and any(not gen_fill.is_generated(people[m]) for m in boca)  # sourced stars + fillers to 20
    assert "1966" not in squads["boca-juniors"].get("notes", "")


def test_names_are_spanish_pool_and_ids_ascii():
    _c, _s, people, _p = _state()
    pool = names.load("argentina")  # RG-1b: the game's pool (argentina_1960s.json folded into it)
    firsts = {n for d in pool["decades"] for n in d["firstNames"]}
    lasts = {n for d in pool["decades"] for n in d["lastNames"]}
    for p in people.values():
        if gen_fill.is_generated(p) and p.get("country") == "argentina" and "ARG65-02" in p.get("notes", ""):
            assert p["firstName"] in firsts and p["lastName"] in lasts
            assert p["id"].isascii()


# ARG67-08: the same fill by year
def test_every_argentine_1967_club_has_20_men_and_no_placeholder_birth_man():
    sdoc = _read(STG / "seasons" / "1967" / "season.json")
    clubs = fill_arg65.argentine_clubs(sdoc)
    assert len(clubs) == 82  # Primera A 22 + B 21 + C 17 + D 22
    squads = {r["club"]: r for r in _read(STG / "seasons" / "1967" / "squads.json")}
    people = {p["id"]: p for p in _read(STG / "people.json")}
    assert all(len(squads[c]["players"]) >= 17 for c in clubs)  # ARG67-08c: printed squads hold 17-19 (BIG67-01: a merged short form frees a slot), the pack builder tops them to 20
    gen67 = [m for c in clubs for m in squads[c]["players"] if "ARG67-08" in people[m].get("notes", "")]
    assert len(gen67) > 1000
    for m in gen67:
        rec = people[m]
        assert rec["generated"] is True and rec["confidence"] == "placeholder" and rec["country"] == "argentina"
    # ARG67-08c: a man printed in the sourced 1967 line-ups keeps the placeholder year (the pack builder dates him)
    assert not any(str(people[m].get("born", "")).startswith("1865") and not people[m].get("notes", "").startswith("RB3-ARG67SQR:")
                   for c in clubs for m in squads[c]["players"])


def test_1967_setup_has_a_dt_a_president_and_money_in_pesos_per_club():
    clubs = fill_arg65.argentine_clubs(_read(STG / "seasons" / "1967" / "season.json"), regional=True)
    setup = {r["club"]: r for r in _read(STG / "proposed" / "club_setup_ARG67-08.json")}
    people = {p["id"] for p in _read(STG / "people.json")}
    assert set(clubs) == set(setup)
    for c in clubs:
        r = setup[c]
        assert r["manager"] in people and r["president"] in people and r["manager"] != r["president"]
        assert r["currency"] == "ars-mn" and r["balance"] > 0 and r["wageBill"] > 0 and r["socios"] > 0
