"""ARG65-03: every 1965 Argentine club has a DT, a president, a ground with capacity and m$n money; sourced DTs kept."""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import fill_arg65  # noqa: E402
import fill_arg65_people as fp  # noqa: E402
import fill_squad  # noqa: E402

STG = fill_squad.STAGING


def _read(p):
    return json.loads(Path(p).read_text(encoding="utf-8"))


def _state():
    sdoc = _read(STG / "seasons" / "1965" / "season.json")
    clubs = fill_arg65.argentine_clubs(sdoc) + fill_arg65.entrants(STG, sdoc)  # ARG65-07b: + the 2 Primera D 1966 entrants
    setup = {r["club"]: r for r in _read(STG / "proposed" / fp.SETUP)}
    people = {p["id"]: p for p in _read(STG / "people.json")}
    grounds = {g["id"]: g for g in _read(STG / "grounds.json")}
    return clubs, setup, people, grounds


def test_all_82_clubs_covered():
    clubs, setup, people, grounds = _state()
    assert len(clubs) == 82 and set(setup) == set(clubs)
    for c in clubs:
        r = setup[c]
        assert r["manager"] in people and r["president"] in people
        assert r["ground"] in grounds and grounds[r["ground"]]["capacity"] > 0
        assert isinstance(r["floodlights"], bool)
        assert r["currency"] == "ars-mn" and r["balance"] > 0 and r["wageBill"] > 0 and r["socios"] > 0


def test_placeholder_markers():
    clubs, setup, people, grounds = _state()
    for c in clubs:
        r = setup[c]
        assert r["confidence"] == "placeholder" and r["generated"] is True and r["sources"] and "ARG65-03" in r["notes"]
        assert people[r["president"]].get("generated", False) is (r["presidentSource"]["kind"] != "sourced")  # PR-01a
        assert people[r["president"]]["confidence"] == "placeholder"
        assert "ARG65-03" in grounds[r["ground"]]["notes"]
        m = people[r["manager"]]  # VERIFY-STAFF65: a man checked on his own article has a full birth date and `unverified`
        assert m["confidence"] == ("unverified" if len(m["born"]) == 10 else "placeholder")


def test_sourced_dts_kept_and_1966_only_men_not_used():
    clubs, setup, people, _g = _state()
    src = fp.manager_choice(fp.PROPOSED, set(clubs))
    assert len(src) == 8  # MGR65-DATA: Boca (Deambrossi), Rosario Central (D'Amico), Ferro (Dellacha) + 5 single-name clubs
    for c, row in src.items():
        m = people[setup[c]["manager"]]
        assert setup[c]["managerSource"]["kind"] == "sourced"
        assert f"{m['firstName']} {m['lastName']}" == row["nameAsPrinted"]
        assert "generated" not in m
    for c in ("san-lorenzo-de-almagro", "racing-club-avellaneda", "newells-old-boys"):  # several undated 1965 men: conflict
        assert setup[c]["managerSource"]["kind"] == "generated"
    assert sum(1 for r in setup.values() if r["managerSource"]["kind"] == "generated") == 74


def test_in_post_at_start_dated_and_year_rows():
    assert fp.in_post_at_start({"from": "31 de julio de 1963", "to": "5 de abril de 1965"})
    assert not fp.in_post_at_start({"from": "18 de abril de 1965", "to": "2 de octubre de 1966"})  # after 1 Jan 1965
    assert fp.in_post_at_start({"from": "26/04/1964", "to": "20/06/1965"})
    assert not fp.in_post_at_start({"from": "27/06/1965", "to": "27/06/1965"})
    assert fp.in_post_at_start({"from": "1965", "to": "1966"}) and fp.in_post_at_start({"from": "1964", "to": "1965"})
    assert not fp.in_post_at_start({"from": "1963", "to": "1964"}) and not fp.in_post_at_start({"from": "1966", "to": None})


def test_65m_real_conflict_and_ids():
    clubs, setup, people, _g = _state()
    real, conflicts, spoken = fp.sourced_managers_65m(fp.PROPOSED, set(clubs))
    assert {c: r["nameAsPrinted"] for c, r in real.items()} == {
        "boca-juniors": "Aristóbulo Deambrossi", "rosario-central": "José D'Amico", "river-plate-buenos-aires": "Renato Cesarini",
        "club-atletico-independiente": "Manuel Giudice", "velez-sarsfield": "Jorge Ismael Ruiz", "estudiantes-la-plata": "Osvaldo Zubeldía",
        "club-atletico-lanus": "Julio Areso", "ferro-carril-oeste": "Pedro Dellacha"}
    assert set(conflicts) == {"racing-club-avellaneda", "san-lorenzo-de-almagro", "newells-old-boys"}
    assert not set(real) & set(conflicts) and (set(real) | set(conflicts)) <= spoken
    for c, r in real.items():  # every real man carries his own printed source and a placeholder birth year (D30)
        m = people[setup[c]["manager"]]
        assert m["sources"][:len(r["source"])] == r["source"] and setup[c]["managerSource"]["sources"] == r["source"]
        assert m["confidence"] == ("unverified" if len(m["born"]) == 10 else "placeholder")  # VERIFY-STAFF65
    pack_ids = {p["id"] for p in _read(PACK / "people.json")}
    ids = _read(PACK / "ids.json")
    retired = set(ids["retired"]["person"])
    numbers = list(ids["ids"]["person"].values())
    assert len(numbers) == len(set(numbers))
    for old in ("nestor-rossi-1911", "nestor-rossi-1916", "aristobulo-deambrossi-1911", "jose-damico-1911", "victor-hugo-bagnulo-1919"):
        assert old in retired and old in ids["ids"]["person"] and old not in pack_ids  # VERIFY-STAFF65: aliased to the corrected id
    for gone in ("nestor-rossi-1911", "juan-jose-pizzuti-1911", "enrique-daniel-vera-1916", "roberto-garcia-1907"):
        assert gone in retired and gone in ids["ids"]["person"] and gone not in pack_ids  # retired append-only, never reused
    assert not retired & pack_ids


def test_covers_1965():
    assert fp.covers_1965({"from": "1965", "to": "1966"}) and fp.covers_1965({"from": "18 de abril de 1965", "to": None})
    assert fp.covers_1965({"from": "1963", "to": "1966"})
    assert not fp.covers_1965({"from": "1966", "to": "1967"}) and not fp.covers_1965({"from": "1960", "to": "1964"})


def test_bands_order_money_and_idempotent():
    _c, setup, _p, _g = _state()
    mean = {b: [r["balance"] for r in setup.values() if r["band"] == b] for b in (1, 2, 3, 4)}
    avg = {b: sum(v) / len(v) for b, v in mean.items()}
    assert avg[1] > avg[2] > avg[3] > avg[4]
    before = _read(STG / "proposed" / fp.SETUP)
    fp.build(write=False)
    assert _read(STG / "proposed" / fp.SETUP) == before


PACK = HERE.parent.parent / "futtoboru-core" / "src" / "main" / "resources" / "gamedata" / "season-1965"
REAL = {  # PR-01a: club -> the president of the staged RP-17c row whose printed years cover 1965
    "club-atletico-independiente": "Sande", "racing-club-avellaneda": "Saccol",
    "san-lorenzo-de-almagro": "Soriva", "velez-sarsfield": "Amalfitani", "colon-santa-fe": "Giménez"}


def test_sourced_presidents_cover_1965_only():
    rows, conflicts = fp.sourced_presidents()
    assert {c: r["name"].split()[-1] for c, r in rows.items()} == REAL and set(conflicts) == {"boca-juniors"}  # one man printed, a second named for the same term
    # a start year with no end year does not cover; a 1966-only row is no evidence for 1965
    assert "river-plate-buenos-aires" not in rows


def test_pack_primera_a_presidents_real_or_generated():
    sdoc = _read(STG / "seasons" / "1965" / "season.json")
    primera = next(e for e in sdoc["editions"] if e["id"] == "argentine-primera-division-1965")["participants"]
    assert len(primera) == 18
    people = {p["id"]: p for p in _read(PACK / "people.json")}
    squads = {s["club"]: s for s in _read(PACK / "seasons" / "1965" / "squads.json")}
    ids = _read(PACK / "ids.json")
    retired = set(ids["retired"]["person"])
    real = 0
    for c in primera:
        p = people[squads[c]["president"]]
        assert p["id"] not in retired
        if c in REAL:
            real += 1
            assert not p.get("generated") and p["lastName"] == REAL[c] and "es.wikipedia.org/wiki/Anexo:Presidentes" in p["sources"][0]
        else:
            assert p["generated"] is True
    assert real == 4  # Colon is outside Primera A
    assert "alberto-j-armando-1900" in retired and "alberto-j-armando-1900" not in people
    numbers = list(ids["ids"]["person"].values())
    assert len(numbers) == len(set(numbers))
    assert not retired & {r for r in ids["ids"]["person"] if r in {squads[c]["president"] for c in squads}}
    for old in ("teodoro-martinez-1920", "jose-luis-palacios-1902", "jorge-contreras-1921", "gerardo-marino-1914",
                "hector-hugo-duarte-1919", "pedro-pablo-gimenez-1916"):
        assert old in retired and old in ids["ids"]["person"] and old not in people


def test_a_note_naming_a_second_man_for_an_overlapping_term_is_a_conflict():
    row = {"name": "Alberto J. Armando", "from": "1960", "to": "1980",
           "note": "Single list. The page also notes Miguel Zappino (1960-1973) beside the entry."}
    assert fp.names_second_man(row)
    assert not fp.names_second_man({**row, "note": "Miguel Zappino (1930-1940) was before him."})
    assert not fp.names_second_man({**row, "note": "Alberto J. Armando (1960-1980) as printed."})
    assert not fp.names_second_man({**row, "note": "Single es Wikipedia list; years only."})
