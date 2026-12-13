"""ARG65-03: every 1965 Argentine club has a DT, a president, a ground with capacity and m$n money; sourced DTs kept."""
import json
import re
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
    assert len(src) == 17  # MGR65-DATA: 8 (Boca, Rosario Central, Ferro + 5 single-name clubs) + 9 AFA round-1 men (MGR65-DATA2)
    for c, row in src.items():
        m = people[setup[c]["manager"]]
        assert setup[c]["managerSource"]["kind"] == "sourced"
        if "VERIFY-STAFF65b: also the director tecnico" in m["notes"]:  # linked to his staged record: that record's name
            continue
        assert f"{m['firstName']} {m['lastName']}" == " ".join(fp.split_name(row["nameAsPrinted"])[0].split() + [fp.split_name(row["nameAsPrinted"])[1]])
        assert "generated" not in m
    for c in ("san-lorenzo-de-almagro", "racing-club-avellaneda", "newells-old-boys"):  # RP-65M conflict, now the AFA round-1 man
        assert setup[c]["managerSource"]["kind"] == "sourced"
    assert sum(1 for r in setup.values() if r["managerSource"]["kind"] == "generated") == 65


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
    "san-lorenzo-de-almagro": "Soriva", "velez-sarsfield": "Amalfitani", "colon-santa-fe": "Giménez",
    "boca-juniors": "Armando", "gimnasia-y-esgrima-la-plata": "Durán", "estudiantes-la-plata": "Mangano",
    "rosario-central": "Boerio",  # PR-01b rows (RP-PR01B); Newell's and River stay conflicts
    "argentinos-juniors": "Molinari", "banfield-athletic-club": "Fontela", "chacarita-juniors": "Belloni",
    "ferro-carril-oeste": "Leyden", "platense": "Brennan", "club-atletico-atlanta": "Kolbowski",
    "club-atletico-huracan": "Marotta", "club-atletico-lanus": "Rotili"}  # PR-01c rows (RP-PR01C)


def test_sourced_presidents_cover_1965_only():
    rows, conflicts = fp.sourced_presidents()
    assert {c: r["name"].split()[-1] for c, r in rows.items()} == REAL and set(conflicts) == {"newells-old-boys", "river-plate-buenos-aires"}  # Newell's: two men share 1965; River: a row marked "conflict"
    assert rows["boca-juniors"]["name"] == "Alberto J. Armando" and len(rows["boca-juniors"]["source"]) == 3  # decided, the 3-source row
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
            assert not p.get("generated") and p["lastName"] == REAL[c] and p["sources"][0].startswith("http")
        else:
            assert p["generated"] is True
    assert real == 16  # Colon is outside Primera A
    assert "alberto-j-armando-1900" in retired and "alberto-j-armando-1900" not in people
    numbers = list(ids["ids"]["person"].values())
    assert len(numbers) == len(set(numbers))
    assert not retired & {r for r in ids["ids"]["person"] if r in {squads[c]["president"] for c in squads}}
    for old in ("teodoro-martinez-1920", "jose-luis-palacios-1902", "jorge-contreras-1921", "gerardo-marino-1914",
                "hector-hugo-duarte-1919", "pedro-pablo-gimenez-1916"):
        assert old in retired and old in ids["ids"]["person"] and old not in people


def test_pr01b_boca_ground_name_and_river_not_liberti():
    grounds = {g["id"]: g for g in _read(PACK / "grounds.json")}
    assert grounds["boca-juniors-ground"]["name"] == "Estadio de Boca Juniors"
    assert "La Bombonera" in grounds["boca-juniors-ground"]["notes"] and "placeholder" in grounds["boca-juniors-ground"]["notes"]
    people = {p["id"]: p for p in _read(PACK / "people.json")}
    squads = {s["club"]: s for s in _read(PACK / "seasons" / "1965" / "squads.json")}
    assert people[squads["river-plate-buenos-aires"]["president"]]["generated"] is True
    assert people[squads["newells-old-boys"]["president"]]["generated"] is True


def test_a_note_naming_a_second_man_for_an_overlapping_term_is_a_conflict():
    row = {"name": "Alberto J. Armando", "from": "1960", "to": "1980",
           "note": "Single list. The page also notes Miguel Zappino (1960-1973) beside the entry."}
    assert fp.names_second_man(row)
    assert not fp.names_second_man({**row, "note": "Miguel Zappino (1930-1940) was before him."})
    assert not fp.names_second_man({**row, "note": "Alberto J. Armando (1960-1980) as printed."})
    assert not fp.names_second_man({**row, "note": "Single es Wikipedia list; years only."})


# ---- ARG65-SQ-DATA: the confirmed men of the AFA 1965 line-ups join the squads, one filler each -------------------------
def _mini(tmp_path, players, fillers, rows, overlaps=(), extra_people=()):
    """A tiny staging: one club 'club-x' with `players` (sourced ids) + `fillers` generated ids; identity rows as RP-ARG65S2."""
    st = tmp_path / "staging"
    (st / "seasons" / "1965").mkdir(parents=True)
    (st / "proposed").mkdir()
    people = [{"id": i, "firstName": i.split("-")[0].title(), "lastName": i.split("-")[1].title(), "born": "1940",
               "country": "argentina", "confidence": "unverified", "sources": ["https://example.org/" + i]} for i in players]
    people += [dict(p) for p in extra_people]
    people += [{"id": f, "firstName": "G", "lastName": f, "born": "1945", "country": "argentina", "confidence": "placeholder",
                "generated": True, "sources": ["x"]} for f, _s in fillers]
    (st / "people.json").write_text(json.dumps(people), encoding="utf-8")
    row = {"club": "club-x", "players": list(players) + [f for f, _s in fillers],
           "positions": {f: {"position": s, "source": "placeholder"} for f, s in fillers},
           "ratings": {f: {"tier": 5} for f, _s in fillers}}
    (st / "seasons" / "1965" / "squads.json").write_text(json.dumps([row]), encoding="utf-8")
    (st / "proposed" / "identities_1965_RP-ARG65S2.json").write_text(json.dumps({"identities": rows}), encoding="utf-8")
    (st / "proposed" / "squads_1965_RP-ARG65S.json").write_text(json.dumps({"overlaps": list(overlaps)}), encoding="utf-8")
    return st


def _id(printed, full, pos="delantero", born="1940-05-05", url=None, **kw):
    return {"printed": printed, "club": "club-x", "article_url": url or "https://es.wikipedia.org/wiki/" + full.replace(" ", "_"),
            "full_name": full, "birth_date": born, "birthplace": "Rosario", "position": pos, "club_span_quoted": "Club X 1960-1970", **kw}


def test_squad_man_replaces_one_filler_of_his_band_and_squad_stays_full(tmp_path):
    fillers = [("aa-aa-1", "goalkeeper"), ("bb-bb-2", "half-back"), ("cc-cc-3", "centre-forward")]
    st = _mini(tmp_path, ["old-man-1"], fillers, [_id("Juan Perez", "Juan Carlos Perez", pos="mediocampista")])
    rep = fp.apply_squad_men(st)
    sq = _read(st / "seasons" / "1965" / "squads.json")[0]
    assert len(sq["players"]) == 4 and len(rep["added"]) == 1 and rep["retired"] == {"bb-bb-2": "juan-carlos-perez-1940"}
    assert "bb-bb-2" not in sq["players"] and "bb-bb-2" not in sq["positions"] and "bb-bb-2" not in sq["ratings"]
    assert sq["players"].index("juan-carlos-perez-1940") == 2  # the filler's slot
    assert sq["positions"]["juan-carlos-perez-1940"]["position"] == "half-back"
    assert "bb-bb-2" not in {p["id"] for p in _read(st / "people.json")}
    assert "bb-bb-2" in _read(st / "proposed" / "withdrawn.json")["person"]
    p = next(p for p in _read(st / "people.json") if p["id"] == "juan-carlos-perez-1940")
    assert p["born"] == "1940-05-05" and p["confidence"] == "unverified" and (p["firstName"], p["lastName"]) == ("Juan Carlos", "Perez")
    assert p["sources"] == ["https://es.wikipedia.org/wiki/Juan_Carlos_Perez", fp.AFA_PDF]
    assert fp.apply_squad_men(st)["retired"] == {}  # a second run changes nothing


def test_link_only_through_a_shared_source_or_an_exact_overlap_id(tmp_path):
    url = "https://es.wikipedia.org/wiki/Pepe_Gomez"
    shared = {"id": "pepe-gomez-1938", "firstName": "Pepe", "lastName": "Gomez", "born": "1938-01-02", "country": "argentina",
              "confidence": "unverified", "sources": [url]}
    st = _mini(tmp_path, ["old-man-1"], [("aa-aa-1", "goalkeeper")], [_id("Pepe Gomez", "Jose Gomez", url=url)], extra_people=[shared])
    rep = fp.apply_squad_men(st)
    assert rep["added"] == [] and [x[2] for x in rep["linked"]] == ["pepe-gomez-1938"]  # reuse the id, add the club
    assert _read(st / "seasons" / "1965" / "squads.json")[0]["players"] == ["old-man-1", "pepe-gomez-1938"]
    # the same name + year with no shared source and no overlap id is NOT linked: a new person (a -2 id beside the old one)
    same = {"id": "tito-ruiz-1940", "firstName": "Tito", "lastName": "Ruiz", "born": "1940", "country": "argentina",
            "confidence": "unverified", "sources": ["https://example.org/other"]}
    st2 = _mini(tmp_path / "b", ["old-man-1"], [("aa-aa-1", "goalkeeper")], [_id("Tito Ruiz", "Tito Ruiz")], extra_people=[same])
    rep2 = fp.apply_squad_men(st2)
    assert [x[2] for x in rep2["added"]] == ["tito-ruiz-1940-2"] and rep2["linked"] == []
    # an overlap row with the exact id links
    ov = [{"printed": "Tito Ruiz", "club": "club-x", "existing_id": "tito-ruiz-1940"}]
    st3 = _mini(tmp_path / "c", ["old-man-1", "tito-ruiz-1940"], [("aa-aa-1", "goalkeeper")], [_id("Tito Ruiz", "Tito Ruiz")], ov)
    rep3 = fp.apply_squad_men(st3)
    assert rep3["added"] == [] and rep3["retired"] == {} and len(rep3["linked"]) == 1


def test_same_named_man_in_the_squad_is_held_and_unidentified_names_stay_out(tmp_path):
    st = _mini(tmp_path, ["tito-ruiz-1940"], [("aa-aa-1", "goalkeeper")], [_id("Tito Ruiz", "Tito Ruiz")])
    rep = fp.apply_squad_men(st)  # a duplicate of a man already in the squad is held, not added
    assert rep["added"] == [] and rep["held"][0][1] == "Tito Ruiz"
    assert _read(st / "seasons" / "1965" / "squads.json")[0]["players"] == ["tito-ruiz-1940", "aa-aa-1"]
    # a name only in the line-up file (no identity row: held out or unidentified) never joins
    (st / "proposed" / "squads_1965_RP-ARG65S.json").write_text(json.dumps(
        {"overlaps": [], "clubs": [{"club": "club-x", "players": [{"printed": "Ediberto Righi", "club": "club-x"}]}]}), encoding="utf-8")
    fp.apply_squad_men(st)
    assert "righi" not in json.dumps(_read(st / "people.json")).lower()


def test_no_filler_left_holds_the_man_and_the_squad_never_grows(tmp_path):
    st = _mini(tmp_path, ["old-man-1"], [("aa-aa-1", "goalkeeper")],
               [_id("Ana Uno", "Ana Uno", pos="arquero"), _id("Beto Dos", "Beto Dos", pos="defensor")])
    rep = fp.apply_squad_men(st)
    assert len(_read(st / "seasons" / "1965" / "squads.json")[0]["players"]) == 2
    assert len(rep["added"]) == 1 and rep["held"][0][2] == "no generated filler left to replace"


def test_position_and_name_mapping():
    m = fp.map_position
    assert m("arquero") == m("guardameta") == "goalkeeper" and m("lateral izquierdo") == "full-back"
    assert m("defensor central") == "centre-half" and m("defensor (lateral derecho)") == "full-back"
    assert m("delantero (infobox); lead says mediocampista") == "forward" and m("mediocampista (lead: interior derecho)") == "half-back"
    assert m("extremo izquierdo (lead: delantero)") == "left-wing" and m("delantero (entreala izquierdo)") == "inside-left"
    assert m("delantero centro") == "centre-forward" and m(None) is None
    assert fp.name_parts("Rodolfo Fischer", "Rodolfo José Fischer Eichler") == ("Rodolfo José", "Fischer Eichler")
    assert fp.name_parts("Agustín Mario Cejas", "Agustín Mario Cejas") == ("Agustín Mario", "Cejas")
    assert fp.birth_of({"printed": "A B", "birth_date": None, "birth_dates_seen": ["1945-09-14", "1945-07-28"]}, "c")[:2] == ("1945", False)


def test_real_staging_squads_stay_20_and_hold_the_confirmed_men():
    squads = {r["club"]: r for r in _read(STG / "seasons" / "1965" / "squads.json")}
    people = {p["id"]: p for p in _read(STG / "people.json")}
    clubs = {r["club"] for r in _read(STG / "proposed" / fp.SETUP)}
    assert all(len(squads[c]["players"]) == 20 == len(set(squads[c]["players"])) for c in clubs)
    assert all(m in people for c in clubs for m in squads[c]["players"])
    rows = fp.sourced_squad_men()
    assert len(rows) == 187  # + the 18 RP-ARG65S6 rows (Ferro, Gironacci)
    rep = fp.apply_squad_men(write=False)
    assert rep["retired"] == {} and len(rep["held"]) == 1 and rep.get("upgraded") is None  # a second run changes nothing (Decaria upgraded: BIRTH65-ID)
    held = {(c, p) for c, p, _w in rep["held"]}
    for r in rows:
        if (r["club"], r["printed"]) not in held:
            urls = {fp._url_key(s) for m in squads[r["club"]]["players"] for s in people[m].get("sources", [])}
            ex = fp._overlaps(fp.PROPOSED).get((r["printed"], r["club"]))  # linked by an exact overlap id: in the squad already
            assert fp._url_key(r["article_url"]) in urls or ex in squads[r["club"]]["players"], r["printed"]
    assert "luis-artime-1938" in squads["river-plate-buenos-aires"]["players"]
    # ARG65-LINEUP-DATA: a 1965 line-up man, never an identity-row man (FIX-DATA-1210: only the 1965 squads' Righi; the
    # later seasons' line-up research adds its own per-season Righi records, which are neither)
    in_1965 = {m for sq in squads.values() for m in sq.get("players", [])}
    righi = [p for p in people.values() if "righi" in p["id"] and not p.get("generated") and p["id"] in in_1965]
    assert righi and all(fp.LU_TAG in p["notes"] and fp.SQ_TAG not in p["notes"] for p in righi)
    grounds = {g["id"]: g["name"] for g in _read(STG / "grounds.json")}
    assert grounds["river-plate-buenos-aires-ground"] == "Monumental" and grounds["club-atletico-independiente-ground"] == "La Doble Visera"


def test_link_conflict_conditions():
    """ARG65-SQ-LINK: a held man is linked only on a full date equal on both sides, the existing birth itself sourced."""
    row = {"birth_date": "1946-10-29", "birth_dates_seen": None}
    ex = {"born": "1946-10-29", "confidence": "unverified", "sources": ["https://x"]}
    assert fp.link_conflict(row, ex) is None
    assert "full birth date" in fp.link_conflict({**row, "birth_dates_seen": ["1938-10-22", "1938-11-05"]}, ex)
    assert "full birth date" in fp.link_conflict({"birth_date": None, "birth_dates_seen": None}, ex)
    assert "differs" in fp.link_conflict(row, {**ex, "born": "1946-10-30"})
    assert "not a full date" in fp.link_conflict(row, {**ex, "born": "1946"})
    assert "not sourced" in fp.link_conflict(row, {**ex, "confidence": "placeholder"})
    assert "not sourced" in fp.link_conflict(row, {**ex, "sources": []})


def test_squad_link_results():
    rep = fp.apply_squad_men(write=False)
    assert {p for _c, p, _w in rep["held"]} == {"César Menotti"}  # Decaria: BIRTH65-ID upgrade
    linked = {t for _c, _p, t in rep["linked"]}
    assert {"oscar-mas-1946", "juan-carlos-sarnari-1942", "vicente-de-la-mata-1944"} <= linked
    people = {p["id"]: p for p in _read(STG / "people.json")}
    assert fp.AFA_PDF in people["oscar-mas-1946"]["sources"]
    assert "https://es.wikipedia.org/wiki/Oscar_Mas" in people["oscar-mas-1946"]["sources"]
    assert people["raul-decaria-1939"]["born"] == "1939-05-22" and people["luis-suarez-1938-2"]["born"] == "1938-07-15"
    assert "luis-artime-1938-2" not in people and fp.apply_dupe_links(write=False) == []


# ---- BIRTH65-ID: a placeholder birth of an established man is upgraded from his identity row ------------------------------
def _placeholder_man(pid="pepe-gomez-1865", born="1865-01-01"):
    return {"id": pid, "firstName": "Pepe", "lastName": "Gomez", "born": born, "country": "argentina", "confidence": "placeholder",
            "sources": ["https://en.wikipedia.org/wiki/1965_Copa_Libertadores_Finals"], "notes": "R-177: printed in the XI."}


def _upgrade_staging(tmp_path, row_kw=None, man=None, **kw):
    row = _id("Pepe Gomez", "Pepe Gomez", born="1939-05-22", **(row_kw or {}))
    st = _mini(tmp_path, ["pepe-gomez-1865"], [("aa-aa-1", "goalkeeper")], [row], **kw)
    people = [p for p in _read(st / "people.json") if p["id"] != "pepe-gomez-1865"] + [man or _placeholder_man()]
    (st / "people.json").write_text(json.dumps(people), encoding="utf-8")
    (st / "proposed" / "dedupe.json").write_text("[]", encoding="utf-8")
    return st


def test_birth_upgrade_from_a_sourced_identity_and_one_full_date(tmp_path):
    st = _upgrade_staging(tmp_path)
    rep = fp.apply_squad_men(st)
    assert [(u[2], u[3], u[4]) for u in rep["upgraded"]] == [("pepe-gomez-1939", "1865-01-01", "1939-05-22")] and rep["held"] == []
    p = {p["id"]: p for p in _read(st / "people.json")}
    assert "pepe-gomez-1865" not in p and p["pepe-gomez-1939"]["born"] == "1939-05-22"
    assert p["pepe-gomez-1939"]["confidence"] == "unverified"
    assert "https://es.wikipedia.org/wiki/Pepe_Gomez" in p["pepe-gomez-1939"]["sources"]
    sq = _read(st / "seasons" / "1965" / "squads.json")[0]
    assert sq["players"] == ["pepe-gomez-1939", "aa-aa-1"] and len(sq["players"]) == 2
    assert {"keep": "pepe-gomez-1939", "drop": "pepe-gomez-1865"}.items() <= _read(st / "proposed" / "dedupe.json")[0].items()
    assert fp.apply_squad_men(st).get("upgraded") is None  # a second run changes nothing


def test_birth_upgrade_leaves_conflicts_and_mismatches(tmp_path):
    seen = {"birth_date": None, "birth_dates_seen": ["1939-05-22", "1940-05-22"]}
    cases = [dict(row_kw=seen),  # two dates on the page: no single full date
             dict(row_kw={"club_span_quoted": "Club X 1955-1958"}),  # the span ends before 1965
             dict(man={**_placeholder_man(born="1941-02-02"), "confidence": "unverified"}),  # a sourced birth: conflict
             dict(man={**_placeholder_man(), "generated": True})]  # a generated filler: no identity
    for i, kw in enumerate(cases):
        st = _upgrade_staging(tmp_path / str(i), **kw)
        rep = fp.apply_squad_men(st)
        assert rep.get("upgraded") is None
        if "generated" not in kw.get("man", {}):  # a generated filler is replaced by the new man instead, never upgraded
            assert "pepe-gomez-1865" in {p["id"] for p in _read(st / "people.json")}


def test_birth_upgrade_overlap_linked_man_and_taken_id(tmp_path):
    ov = [{"printed": "Pepe Gomez", "club": "club-x", "existing_id": "pepe-gomez-1865"}]
    st = _upgrade_staging(tmp_path, overlaps=ov)
    other = {"id": "pepe-gomez-1939", "firstName": "Pepe", "lastName": "Gomez", "born": "1939-01-01", "country": "argentina",
             "confidence": "placeholder", "generated": True, "sources": ["x"]}
    (st / "people.json").write_text(json.dumps(_read(st / "people.json") + [other]), encoding="utf-8")
    rep = fp.apply_squad_men(st)  # tied by an exact overlap id, not by the name; the year-id is taken: -2
    assert [u[2] for u in rep["upgraded"]] == ["pepe-gomez-1939-2"]


# ---- MGR65-DATA2: the AFA chronicle's DT per round (RP-ARG65M2) -> start men + dated staff anchors
def _row(club, name, frm, to, note=""):
    return {"club": club, "nameAsPrinted": name, "from": frm, "to": to, "source": ["https://x"], "note": note}


def test_m2_rules_two_rounds_anchored_one_round_in_notes_doval_skipped():
    assert fp.is_caretaker(_row("c", "A", "25 de mayo de 1965", "25 de mayo de 1965"))
    assert fp.is_caretaker(_row("c", "A", "25 de mayo de 1965", "12 de septiembre de 1965", "Two printed matches, not a continuous spell"))
    assert not fp.is_caretaker(_row("c", "A", "17 de junio de 1965", "18 de julio de 1965"))
    assert fp.names_two_men(_row("argentinos-juniors", "Doval (Francisco Doval, Florencio Doval)", fp.ROUND1, "26 de septiembre de 1965"))
    assert fp.split_name('Alejandro "Jim López" Galán') == ("Alejandro", "Galán")


def test_m2_start_men_and_anchors_in_the_real_pack():
    men = fp.start_men_65m2(clubs=None)
    assert men["racing-club-avellaneda"]["nameAsPrinted"] == "José Manuel García Pérez"
    assert "argentinos-juniors" not in men  # Doval skipped: the club keeps its manager
    anchors = _read(fp.ANCHORS_65)
    by_club = {}
    for a in anchors:
        by_club.setdefault(a["club"], []).append(a)
    racing = by_club["racing-club-avellaneda"]
    assert [(a["date"], a["incomingName"]) for a in racing] == [("1965-06-17", "Juan Carlos Giménez"), ("1965-09-19", "Juan José Pizzuti")]
    # one-round or broken stints have no anchor of their own, only a line in the notes
    names = {a["incomingName"] for a in anchors}
    for caretaker in ("Remigio Iriondo", "Raúl Oscar Belén", "Italo Morelli", "Juan Montero", "Ricardo Roberto Infante",
                      "Julio Elías Musimessi", "Jorge Elmer Banki"):
        assert caretaker not in names
    assert "Remigio Iriondo" in racing[0]["notes"]
    assert "Doval" in by_club["argentinos-juniors"][0]["notes"]
    assert [a["date"] for a in by_club["argentinos-juniors"]] == ["1965-10-03"]
    # Rosario Central keeps the AFA dates; Independiente's breaks are anchors
    assert [a["date"] for a in by_club["rosario-central"]] == ["1965-06-27", "1965-09-26"]
    assert [a["date"] for a in by_club["club-atletico-independiente"]] == ["1965-05-25", "1965-06-13", "1965-07-18", "1965-09-19", "1965-10-17"]


def test_m2_anchors_chain_and_same_printed_men_are_one_person():
    anchors = _read(fp.ANCHORS_65)
    people = {p["id"] for p in _read(fp.STAGING / "people.json")}
    setup = {r["club"]: r["manager"] for r in _read(fp.STAGING / "proposed" / fp.SETUP)}
    prev = {}
    for a in sorted(anchors, key=lambda a: (a["club"], a["date"])):
        if a["club"] in prev:
            assert a["outgoing"] == prev[a["club"]], a["id"]
        elif a["club"] in setup:
            assert a["outgoing"] == setup[a["club"]], a["id"]
        assert a["incoming"] in people, a["id"]
        prev[a["club"]] = a["incoming"]
    pizz = {a["incoming"] for a in anchors if a["incomingName"] == "Juan José Pizzuti"}
    assert pizz == {setup["chacarita-juniors"]}  # Racing's incoming man is Chacarita's man of round 1
    acosta = [a["incoming"] for a in anchors if a["incomingName"] == "Benicio José Acosta"]
    assert acosta == [setup["banfield-athletic-club"]]
    damico = [a["incoming"] for a in anchors if a["incomingName"] == "José D'Amico"]
    assert damico and damico[0] != setup["rosario-central"]  # no name + year link to Rosario Central's D'Amico


def test_m2_apply_staff_anchors_is_idempotent(tmp_path):
    out = tmp_path / "anchors.json"
    out.write_text(fp.ANCHORS_65.read_text(encoding="utf-8"), encoding="utf-8")
    again = fp.apply_staff_anchors(write=False, anchors_path=out)
    assert again["new_people"] == []
    assert [a["id"] for a in again["anchors"]] == [a["id"] for a in _read(fp.ANCHORS_65) if a["club"] != "boca-juniors"]


def test_verify_staff65b_manager_identities():
    """Every seeded AFA manager is confirmed on his own article (full birth), linked to his staged record, or kept as an
    unconfirmed placeholder whose id carries no year (`-u`); nothing embeds a seeded year as if sourced."""
    _c, setup, people, _g = _state()
    pack = {p["id"]: p for p in _read(PACK / "people.json")}
    aliases = _read(PACK / "aliases.json")["person"]
    applied = {d["drop"]: d["keep"] for d in _read(fp.STAGING / "proposed" / "dedupe.json") if d.get("applied") and d.get("drop") and d.get("keep")}
    settled = {x["old"] for x in fp.MANAGER_IDENTITIES if x["do"] == "confirm"}
    for s in fp.MANAGER_IDENTITIES:
        if s["do"] == "note":  # ARG-DEDUPE65: the id stays, a note is added
            assert "ARG-DEDUPE65 note" in people[s["old"]]["notes"] and people[s["old"]]["confidence"] == "placeholder"
            continue
        if s["do"] in ("unconfirmed", "rename_u") and re.sub(r"-(\d{4}|u)$", "", s["old"]) + "-u" in settled:
            continue  # a later row confirmed the man on a club-history page: his id moved on
        assert s["old"] not in people and s["old"] not in pack  # renamed or merged away
        new = aliases.get(s["old"]) or applied[s["old"]]  # an id never numbered has no alias: its applied dedupe row names the new id
        assert new in people and new in pack
        p = pack[new]
        if s["do"] == "confirm":
            assert p["born"] == s["born"] and p["confidence"] == "unverified" and new.endswith(s["born"][:4])
        elif s["do"] == "link":
            assert s["article"] in p["sources"] and "[RP-ARG65M2 " in p["notes"]
        elif s["do"] == "rename_u":
            assert new.endswith("-u") and p["confidence"] == "placeholder" and "ARG-IDS65" in p["notes"]
        else:
            assert new.endswith("-u") and p["confidence"] == "placeholder" and "NOT confirmed" in p["notes"]
    anchors = _read(fp.ANCHORS_65)
    used = {a[k] for a in anchors for k in ("outgoing", "incoming")} | {r["manager"] for r in setup.values()}
    assert used <= set(pack) | set(people)
    assert fp.apply_manager_identities(write=False)["done"] == []  # a second run changes nothing


def _lineup(tmp_path, players, fillers, lineup, extra_people=()):
    """`_mini` plus RP-ARG65S line-up rows for club-x."""
    st = _mini(tmp_path, players, fillers, [], (), extra_people)
    (st / "proposed" / "squads_1965_RP-ARG65S.json").write_text(json.dumps(
        {"overlaps": [], "clubs": [{"club": "club-x", "players": lineup, "as_field_only": []}]}), encoding="utf-8")
    return st


def _lu(printed, starts, subs=0):
    first, last = printed.rsplit(" ", 1)
    return {"printed": printed, "club": "club-x", "starting_xi": starts, "marked_substitute": subs, "other_printed_forms": [],
            "source_pages_pdf": [3, 4], "born": None, "first": first, "last": last}


def test_lineup_man_replaces_one_filler_most_starts_first(tmp_path):
    fillers = [("aa-aa-1", "goalkeeper"), ("bb-bb-2", "half-back")]
    st = _lineup(tmp_path, ["old-man-1"], fillers, [_lu("Pepe Few", 2), _lu("Tito Many", 30), _lu("Ana Mid", 10)])
    rep = fp.apply_lineup_men(st)
    sq = _read(st / "seasons" / "1965" / "squads.json")[0]
    assert len(sq["players"]) == 3  # squad size unchanged; one filler per man, the most-used men first
    assert [x[2] for x in rep["added"]] == ["tito-many-1865", "ana-mid-1865"] and rep["held"][0][1] == "Pepe Few"
    assert sq["players"] == ["old-man-1", "tito-many-1865", "ana-mid-1865"]
    assert sq["positions"]["tito-many-1865"]["position"] == "goalkeeper"  # the generated slot stays: never inferred
    assert "aa-aa-1" not in sq["ratings"] and "aa-aa-1" in _read(st / "proposed" / "withdrawn.json")["person"]
    p = next(p for p in _read(st / "people.json") if p["id"] == "tito-many-1865")
    assert p["born"] == "1865" and p["confidence"] == "placeholder" and p["sources"] == [fp.AFA_PDF]
    assert fp.LU_TAG in p["notes"] and "30 starts" in p["notes"] and "pages 3, 4" in p["notes"]
    assert rep["clubs"]["club-x"]["before"] == 1 and rep["clubs"]["club-x"]["after"] == 3
    again = fp.apply_lineup_men(st)  # a second run changes nothing
    assert again["added"] == [] and again["upgraded"] == [] and again["retired"] == {}


def test_lineup_existing_same_club_record_is_upgraded_not_duplicated(tmp_path):
    man = {"id": "tito-ruiz-1940", "firstName": "Tito", "lastName": "Ruiz", "born": "1940-01-01", "country": "argentina",
           "confidence": "unverified", "sources": ["https://example.org/tito"], "notes": "x"}
    twin = {"id": "juan-carlos-guzman-1941", "firstName": "Juan Carlos", "lastName": "Guzman", "born": "1941",
            "country": "argentina", "confidence": "unverified", "sources": ["https://example.org/g"]}
    other = {"id": "beto-lopez-1938", "firstName": "Beto", "lastName": "Lopez", "born": "1938", "country": "argentina",
             "confidence": "unverified", "sources": ["https://example.org/b"]}  # same name, NOT in any 1965 squad
    st = _lineup(tmp_path, [], [("aa-aa-1", "goalkeeper"), ("bb-bb-2", "forward")],
                 [_lu("Tito Ruiz", 20), _lu("Juan Guzman", 15), _lu("Beto Lopez", 5)], extra_people=[man, twin, other])
    sq_path = st / "seasons" / "1965" / "squads.json"
    sq = _read(sq_path)
    sq[0]["players"] = ["tito-ruiz-1940", "juan-carlos-guzman-1941"] + sq[0]["players"]
    sq_path.write_text(json.dumps(sq), encoding="utf-8")
    rep = fp.apply_lineup_men(st)
    people = {p["id"]: p for p in _read(st / "people.json")}
    assert [x[2] for x in rep["upgraded"]] == ["tito-ruiz-1940"]
    assert people["tito-ruiz-1940"]["sources"] == ["https://example.org/tito", fp.AFA_PDF]
    assert fp.LU_TAG in people["tito-ruiz-1940"]["notes"]
    assert not any(i.startswith("tito-ruiz-1865") for i in people)  # never a second record of a squad man
    assert rep["held"][0][1] == "Juan Guzman"  # first name + surname of a squad man, not his whole name: held, not added
    assert [x[2] for x in rep["added"]] == ["beto-lopez-1865"]  # a same-name record outside the squads is a different record
    assert _read(sq_path)[0]["players"].count("tito-ruiz-1940") == 1


def test_lineup_real_staging_squads():
    """The real 1965 Primera A: every squad still 20, no man in two squads, and a second run changes nothing."""
    squads = _read(STG / "seasons" / "1965" / "squads.json")
    seen = [m for r in squads for m in r["players"]]
    assert len(seen) == len(set(seen))
    rep = fp.apply_lineup_men(write=False)
    assert rep["added"] == [] and rep["upgraded"] == [] and len(rep["clubs"]) == 18
    assert all(len({r["club"]: r for r in squads}[c]["players"]) == 20 for c in rep["clubs"])
    assert all(cs["after"] >= 16 for cs in rep["clubs"].values())
    assert rep["goalkeepers"] == [] and len(rep["as_undecided"]) == 32


# ---- ARG65S7-DATA: national-football-teams.com club-season page rows upgrade the same club's line-up man ---------------
def _s7_staging(tmp_path, man=None):
    st = _upgrade_staging(tmp_path, man=man)
    (st / "proposed" / "identities_1965_RP-ARG65S2.json").write_text(json.dumps({"identities": []}), encoding="utf-8")
    url = "https://national-football-teams.com/player/1/Pepe_Gomez.html"
    row = _id("Pepe Gomez", "Pepe Gómez", url=url, born="1939-05-22", club_span_quoted="squad page lists Gómez, Pepe for 1965")
    (st / "proposed" / fp.S7_FILE).write_text(json.dumps({"identities": [row]}), encoding="utf-8")
    return st, url


def test_s7_page_row_upgrades_the_same_club_lineup_man_only(tmp_path):
    st, url = _s7_staging(tmp_path)
    rep = fp.apply_s7_upgrades(st)
    assert [(u[2], u[4]) for u in rep["upgraded"]] == [("pepe-gomez-1939", "1939-05-22")] and rep["held"] == []
    p = {p["id"]: p for p in _read(st / "people.json")}
    assert "pepe-gomez-1865" not in p and p["pepe-gomez-1939"]["sources"][-1] == url
    assert fp.S7_NOTE in p["pepe-gomez-1939"]["notes"] and p["pepe-gomez-1939"]["born"] == "1939-05-22"
    assert _read(st / "seasons" / "1965" / "squads.json")[0]["players"] == ["pepe-gomez-1939", "aa-aa-1"]
    assert fp.apply_s7_upgrades(st)["upgraded"] == []  # a second run changes nothing
    st2, _ = _s7_staging(tmp_path / "b", man={**_placeholder_man(born="1941-02-02"), "confidence": "unverified"})  # a different sourced birth
    rep2 = fp.apply_s7_upgrades(st2)
    assert rep2["upgraded"] == [] and len(rep2["held"]) == 1


def test_s7_real_rows_applied_and_held_listed():
    rows = _read(STG / "proposed" / fp.S7_FILE)["identities"]
    assert len(rows) == 32 and sum(1 for r in rows if r["birth_date"]) == 31
    rep = fp.apply_s7_upgrades(write=False)
    assert rep["upgraded"] == [] and rep["sourced"] == []  # already applied
    assert {p for _c, p, _w in rep["held"]} == {"Ivo Diogo", "Raúl A. Pérez", "José Sasía", "Juan Mesías"}
    people = _read(STG / "people.json")
    assert sum(1 for p in people if fp.S7_TAG in p.get("notes", "")) == 28  # 26 upgraded + Brookes and Irusta given the page
