"""START-89: the start-season pack builder (tools/data/build_start_pack.py) and the shipped season-1889-90 pack."""
import datetime
import json

import pytest
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import build_start_pack as bsp  # noqa: E402
import validate  # noqa: E402

PACK = validate.DEFAULT_ROOT / "season-1889-90"


def test_a_sourced_move_counts_the_man_where_he_is_on_the_start_day():
    squads = [{"club": "a", "players": ["x", "y"], "moves": [{"person": "x", "from": "b", "to": "a", "date": "1889-05"}]},
              {"club": "b", "players": ["z"]}]
    on = bsp.registered(squads, datetime.date(1889, 4, 1))
    assert on == {"a": ["y"], "b": ["z"]}
    on = bsp.registered(squads, datetime.date(1889, 6, 1))
    assert on["a"] == ["x", "y"]


def test_the_shipped_pack_is_a_start_season_with_elevens_and_grounds():
    manifest = json.loads((PACK / "pack.json").read_text(encoding="utf-8"))
    assert manifest["startSeasons"] == ["1889-90"] and manifest["seasons"] == ["1889-90"]
    assert "season-1889-90" in (validate.DEFAULT_ROOT / "index.txt").read_text(encoding="utf-8").split()
    season = json.loads((PACK / "seasons/1889-90/season.json").read_text(encoding="utf-8"))
    squads = json.loads((PACK / "seasons/1889-90/squads.json").read_text(encoding="utf-8"))
    on = bsp.registered(squads, datetime.date.fromisoformat(season["start"][:10]))
    assert all(len(men) >= 11 for men in on.values()), {c: len(m) for c, m in on.items() if len(m) < 11}
    assert all(sq.get("ground") for sq in squads)
    assert all(set(sq["positions"]) >= set(sq["players"]) for sq in squads)
    league = next(e for e in season["editions"] if e["competition"] == "football-league")
    assert len(league["participants"]) == 12
    people = json.loads((PACK / "people.json").read_text(encoding="utf-8"))
    assert any(p.get("generated") for p in people), "short squads are topped up with generated men (D65)"
    ids = json.loads((PACK / "ids.json").read_text(encoding="utf-8"))
    assert ids["range"] == [800000, 809999], "its pack-band block (ID-SPACE: cut from 800 000-899 999, no number moved)"


def test_a_dedupe_merge_into_a_loaded_man_keeps_the_loaded_id(tmp_path):
    (tmp_path / "proposed").mkdir()
    (tmp_path / "proposed" / "dedupe.json").write_text(json.dumps([
        {"keep": "a-1865", "drop": "a2-1865"}, {"keep": "a2-1865", "drop": "a3-1865"},
        {"keep": "x", "drop": "y", "core": True}, {"keep": "z", "drop": "w"}]), encoding="utf-8")
    keep = bsp.keep_ids(tmp_path, {"a-1865", "x"})
    assert keep == {"a2-1865": "a-1865", "a3-1865": "a-1865"}, "chains followed; core rows and unloaded keeps left"
    sq = bsp._remap_squad({"club": "c", "players": ["a3-1865", "a-1865", "b"], "positions": {"a3-1865": {}}}, keep)
    assert sq["players"] == ["a-1865", "b"] and set(sq["positions"]) == {"a-1865"}


def test_history_seasons_skip_calendar_year_ids(tmp_path):
    for s in ("1889-90", "1890-91", "1891", "1891-92", "1892-93"):
        (tmp_path / "seasons" / s).mkdir(parents=True)
        (tmp_path / "seasons" / s / "season.json").write_text("{}", encoding="utf-8")
    root = tmp_path / "gd"
    (root / "core").mkdir(parents=True)
    (root / "core" / "pack.json").write_text(json.dumps({"seasons": ["1888-89"]}), encoding="utf-8")
    (root / "season-1889-90").mkdir()
    (root / "season-1889-90" / "pack.json").write_text(json.dumps({"seasons": ["1889-90"]}), encoding="utf-8")
    (root / "index.txt").write_text("# packs\ncore\nseason-1889-90\n", encoding="utf-8")
    assert bsp.history_seasons("1892-93", root, "season-1892-93", tmp_path) == ["1890-91", "1891-92"]


def test_the_1892_and_1893_packs_start_with_two_divisions_of_elevens():
    for season, second in (("1892-93", 12), ("1893-94", 15)):
        pack = validate.DEFAULT_ROOT / f"season-{season}"
        manifest = json.loads((pack / "pack.json").read_text(encoding="utf-8"))
        assert manifest["startSeasons"] == [season]
        assert f"season-{season}" in (validate.DEFAULT_ROOT / "index.txt").read_text(encoding="utf-8").split()
        rec = json.loads((pack / f"seasons/{season}/season.json").read_text(encoding="utf-8"))
        sizes = {e["competition"]: len(e["participants"]) for e in rec["editions"]}
        assert sizes["football-league"] == 16 and sizes["football-league-second"] == second
        squads = json.loads((pack / f"seasons/{season}/squads.json").read_text(encoding="utf-8"))
        on = bsp.registered(squads, datetime.date.fromisoformat(rec["start"][:10]))
        assert all(len(men) >= 11 for men in on.values()), {c: len(m) for c, m in on.items() if len(m) < 11}
    m92 = json.loads((validate.DEFAULT_ROOT / "season-1892-93" / "pack.json").read_text(encoding="utf-8"))
    # PACK-90/PACK-91: 1890-91 and 1891-92 are their own follow-on packs now (loaded first), so no season rides along
    assert m92["seasons"] == ["1892-93"], "the seasons before it are follow-on packs"
    assert "seasons/1892-93/results.json" in m92["files"], "a 1893-94 start shows 1892-93 as history"


def test_the_1898_pack_starts_with_two_divisions_of_eighteen_and_1894_98_as_history():
    """PACK-98: season-1898-99 holds 18 + 18 League clubs that each field eleven (1894-95..1897-98 are follow-on packs since PACK-94/95/96/97)
    (season, history, real results with every played match dated)."""
    pack = validate.DEFAULT_ROOT / "season-1898-99"
    manifest = json.loads((pack / "pack.json").read_text(encoding="utf-8"))
    assert manifest["startSeasons"] == ["1898-99"]
    assert manifest["seasons"] == ["1898-99"]
    rec = json.loads((pack / "seasons/1898-99/season.json").read_text(encoding="utf-8"))
    sizes = {e["competition"]: len(e["participants"]) for e in rec["editions"]}
    assert sizes["football-league"] == 18 and sizes["football-league-second"] == 18
    squads = json.loads((pack / "seasons/1898-99/squads.json").read_text(encoding="utf-8"))
    on = bsp.registered(squads, datetime.date.fromisoformat(rec["start"][:10]))
    assert all(len(men) >= 11 for men in on.values()), {c: len(m) for c, m in on.items() if len(m) < 11}
    for s in manifest["seasons"][:-1]:
        results = json.loads((pack / f"seasons/{s}/results.json").read_text(encoding="utf-8"))
        assert {r["edition"] for r in results} >= {f"football-league-{s}", f"football-league-second-{s}"}, s
        assert all(r.get("date") for r in results), s


def test_the_1905_pack_starts_with_two_divisions_of_twenty_and_1899_1905_as_history():
    """PACK-05: season-1905-06 holds 20 + 20 League clubs that each field eleven, and 1902-03..1904-05 as history
    (season, history, real results with every played match dated)."""
    pack = validate.DEFAULT_ROOT / "season-1905-06"
    manifest = json.loads((pack / "pack.json").read_text(encoding="utf-8"))
    assert manifest["startSeasons"] == ["1905-06"]
    assert manifest["seasons"] == ["1902-03", "1903-04", "1904-05", "1905-06"]
    rec = json.loads((pack / "seasons/1905-06/season.json").read_text(encoding="utf-8"))
    sizes = {e["competition"]: len(e["participants"]) for e in rec["editions"]}
    assert sizes["football-league"] == 20 and sizes["football-league-second"] == 20
    squads = json.loads((pack / "seasons/1905-06/squads.json").read_text(encoding="utf-8"))
    on = bsp.registered(squads, datetime.date.fromisoformat(rec["start"][:10]))
    assert all(len(men) >= 11 for men in on.values()), {c: len(m) for c, m in on.items() if len(m) < 11}
    for s in manifest["seasons"]:
        results = json.loads((pack / f"seasons/{s}/results.json").read_text(encoding="utf-8"))
        assert {r["edition"] for r in results} >= {f"football-league-{s}", f"football-league-second-{s}"}, s
        assert all(r.get("date") for r in results), s


def test_the_1919_pack_starts_with_two_divisions_of_twentytwo_and_1906_19_as_history():
    """PACK-19: season-1919-20 holds 22 + 22 League clubs that each field eleven; 1906-07..1914-15 ride along with
    their real results, the wartime 1915-19 seasons as history records only (no League results, never startable)."""
    pack = validate.DEFAULT_ROOT / "season-1919-20"
    manifest = json.loads((pack / "pack.json").read_text(encoding="utf-8"))
    assert manifest["startSeasons"] == ["1919-20"]
    assert manifest["seasons"] == [f"{y}-{(y + 1) % 100:02d}" for y in range(1906, 1920)]
    rec = json.loads((pack / "seasons/1919-20/season.json").read_text(encoding="utf-8"))
    sizes = {e["competition"]: len(e["participants"]) for e in rec["editions"]}
    assert sizes["football-league"] == 22 and sizes["football-league-second"] == 22
    squads = json.loads((pack / "seasons/1919-20/squads.json").read_text(encoding="utf-8"))
    on = bsp.registered(squads, datetime.date.fromisoformat(rec["start"][:10]))
    assert all(len(men) >= 11 for men in on.values()), {c: len(m) for c, m in on.items() if len(m) < 11}
    for s in manifest["seasons"]:
        path = pack / f"seasons/{s}/results.json"
        if "1915" <= s < "1919":
            assert not path.exists(), s
            continue
        results = json.loads(path.read_text(encoding="utf-8"))
        assert {r["edition"] for r in results} >= {f"football-league-{s}", f"football-league-second-{s}"}, s
        assert all(r.get("date") for r in results), s
    # Port Vale took over Leeds City's fixtures and record in October 1919 (TAKEOVER)
    second = [r for r in json.loads((pack / "seasons/1919-20/results.json").read_text(encoding="utf-8"))
              if r["edition"] == "football-league-second-1919-20"]
    assert len(second) == 462 and not any("leeds-city" in (r["home"], r["away"]) for r in second)
    assert sum("burslem-port-vale" in (r["home"], r["away"]) for r in second) == 42


def test_the_1925_pack_starts_with_four_divisions_of_twentytwo_and_1920_25_as_history():
    """PACK-25: season-1925-26 holds First, Second, Third North and Third South of 22 clubs each, every one fielding
    eleven; 1920-21..1924-25 ride along with every League division's real results (dated), and the cup's results
    start at round 3 proper, the round its 64 participants enter (modern numbering from 1925-26)."""
    pack = validate.DEFAULT_ROOT / "season-1925-26"
    manifest = json.loads((pack / "pack.json").read_text(encoding="utf-8"))
    assert manifest["startSeasons"] == ["1925-26"]
    assert manifest["seasons"] == [f"{y}-{(y + 1) % 100:02d}" for y in range(1920, 1926)]
    rec = json.loads((pack / "seasons/1925-26/season.json").read_text(encoding="utf-8"))
    sizes = {e["competition"]: len(e["participants"]) for e in rec["editions"] if e["competition"] != "fa-cup"}
    assert sizes == {"football-league": 22, "football-league-second": 22, "football-league-third-north": 22,
                     "football-league-third-south": 22}
    squads = json.loads((pack / "seasons/1925-26/squads.json").read_text(encoding="utf-8"))
    on = bsp.registered(squads, datetime.date.fromisoformat(rec["start"][:10]))
    assert all(len(men) >= 11 for men in on.values()), {c: len(m) for c, m in on.items() if len(m) < 11}
    for s in manifest["seasons"]:
        results = json.loads((pack / f"seasons/{s}/results.json").read_text(encoding="utf-8"))
        third = {f"football-league-third-{s}"} if s == "1920-21" else {
            f"football-league-third-north-{s}", f"football-league-third-south-{s}"}
        assert {r["edition"] for r in results} >= {f"football-league-{s}", f"football-league-second-{s}"} | third, s
        assert all(r.get("date") for r in results), s
    cup = [r for r in json.loads((pack / "seasons/1925-26/results.json").read_text(encoding="utf-8"))
           if r["edition"] == "fa-cup-1925-26"]
    entrants = set(next(e for e in rec["editions"] if e["competition"] == "fa-cup")["participants"])
    assert cup and all(r["home"] in entrants and r["away"] in entrants for r in cup)


def test_date_placeholders_take_the_earliest_saturday_neither_club_plays():
    """PACK-05: PACK-92b's rule, in file order; a match dated here counts for the next one."""
    import date_placeholders as dp
    rows = [{"date": "1900-09-01", "home_id": "a", "away_id": "b", "home_goals": "1", "away_goals": "0", "source": "S"},
            {"date": "", "home_id": "a", "away_id": "c", "home_goals": "2", "away_goals": "2", "source": "S"},
            {"date": "", "home_id": "c", "away_id": "d", "home_goals": "0", "away_goals": "1", "source": "S"},
            {"date": "", "home_id": "e", "away_id": "f", "home_goals": "", "away_goals": "", "source": "S"}]
    assert dp.place(rows, "1900-01") == 2
    assert rows[1]["date"] == "1900-09-08"  # a plays on the 1st
    assert rows[2]["date"] == "1900-09-01"  # c is free on the 1st
    assert rows[3]["date"] == ""  # not played: no day
    assert "date:PLACEHOLDER" in rows[1]["source"]


def test_start_squads_meet_the_band_minimum_and_balances_cover_the_close_season():
    """START-89b: League clubs at the band's minimumSquad (16), the others at theirs, a balance that keeps a club out
    of the red to September, and a seeded free-agent list of generated men."""
    season = json.loads((PACK / "seasons/1889-90/season.json").read_text(encoding="utf-8"))
    squads = json.loads((PACK / "seasons/1889-90/squads.json").read_text(encoding="utf-8"))
    contracts = json.loads((PACK / "seasons/1889-90/contracts.json").read_text(encoding="utf-8"))
    start = datetime.date.fromisoformat(season["start"][:10])
    low = bsp.thinnest(squads, start, bsp.opening_day(season, start))
    league = set(next(e for e in season["editions"] if e["competition"] == "football-league")["participants"])
    assert len(league) == 12
    for sq in squads:
        club = sq["club"]
        assert low[club] >= bsp.minimum_squad(contracts, club, club in league), (club, low[club])
        assert sq["balance"] >= 26 * 16 if club in league else sq["balance"] > 0, club
    people = {p["id"]: p for p in json.loads((PACK / "people.json").read_text(encoding="utf-8"))}
    free = season["freeAgents"]
    assert len(free) >= 12 and len(set(free)) == len(free)
    in_squads = {pid for sq in squads for pid in sq["players"]}
    assert not set(free) & in_squads
    assert all(people[pid]["generated"] and people[pid]["confidence"] == "placeholder" for pid in free)
    assert all(people[pid].get("birthArea") for pid in free), "regional: each man has the area of his pool region"


def test_the_minimum_squad_comes_from_the_contract_bands():
    bands = [{"standing": "league", "minimumSquad": 16}, {"standing": "other", "minimumSquad": 12},
             {"standing": "amateur", "clubs": ["x"], "minimumSquad": 13}]
    assert bsp.minimum_squad(bands, "a", True) == 16
    assert bsp.minimum_squad(bands, "a", False) == 12
    assert bsp.minimum_squad(bands, "x", False) == 13


def test_the_argentina_1893_pack_is_a_calendar_year_start_with_five_elevens():
    """PACK-AR93: season-1893 is a calendar-year start season (Argentina): its five league clubs field eleven (Railway's
    whole squad and ground generated, D65/D67), the league opens on the country calendar (on or after Sunday 23 April,
    rollover 1 January), the 1893 real results ride along without the two annulled fixtures, and no free agents."""
    pack = validate.DEFAULT_ROOT / "season-1893"
    manifest = json.loads((pack / "pack.json").read_text(encoding="utf-8"))
    assert manifest["startSeasons"] == ["1893"] and manifest["seasons"] == ["1893"]
    rec = json.loads((pack / "seasons/1893/season.json").read_text(encoding="utf-8"))
    assert rec["name"] == "Argentina 1893" and "freeAgents" not in rec
    cal = rec["countryCalendars"][0]
    assert cal["inverted"] and cal["rollover"] == "01-01" and cal["league"]["founding"] == "02-21"
    assert bsp.opening_day(rec, datetime.date(1893, 1, 1)) == datetime.date(1893, 4, 23)
    league = bsp.league_clubs(rec, {"argentine-primera-division": {"type": "LEAGUE"}})
    assert league == {"lomas-athletic", "flores-athletic", "quilmes-club", "buenos-aires-english-high-school",
                      "buenos-aires-and-rosario-railway"}
    squads = json.loads((pack / "seasons/1893/squads.json").read_text(encoding="utf-8"))
    on = bsp.registered(squads, datetime.date(1893, 1, 1))
    assert set(on) == league and all(len(men) >= 11 for men in on.values()), {c: len(m) for c, m in on.items()}
    grounds = {g["id"]: g for g in json.loads((pack / "grounds.json").read_text(encoding="utf-8"))}
    railway = next(sq for sq in squads if sq["club"] == "buenos-aires-and-rosario-railway")
    assert railway["ground"] == "buenos-aires-and-rosario-railway-ground"
    assert all(isinstance(grounds[sq["ground"]]["capacity"], int) for sq in squads)
    results = json.loads((pack / "seasons/1893/results.json").read_text(encoding="utf-8"))
    assert len(results) == 20 and {r["edition"] for r in results} == {"argentine-primera-division-1893"}
    assert sum(1 for r in results if r.get("walkover")) == 1  # Quilmes v English High School, 25 Aug


def test_calendar_year_helpers():
    """PACK-AR93: a calendar-year season ends on 31 December; an English one on 30 June of its second year."""
    assert bsp.is_calendar("1893") and not bsp.is_calendar("1893-94")
    assert bsp.season_end("1893") == "1893-12-31" and bsp.season_end("1893-94") == "1894-06-30"
    eng = {"id": "1893-94", "editions": [{"competition": "football-league", "participants": ["a"]},
                                         {"competition": "other-league", "participants": ["b"]}]}
    assert bsp.league_clubs(eng, {"other-league": {"type": "LEAGUE"}}) == {"a"}  # English packs keep their rule


def test_a_generated_ground_is_labelled_and_counted_as_generated():
    """PACK-AR93: a club no source places anywhere gets a generated ground; its squad row's note marks it generated."""
    import gen_fill
    g = gen_fill.generated_ground("x-club", "X Club", ["https://example.org/x"])
    assert g["id"] == "x-club-ground" and gen_fill.GROUND_GEN_NOTE in g["notes"] and "capacity" not in g
    assert gen_fill.ground_generated({"notes": "a " + gen_fill.GROUND_GEN_NOTE})
    assert not gen_fill.ground_generated({"notes": "printed ground"})


def test_a_start_pack_takes_a_free_block_never_the_mods_one():
    """ID-SPACE: blocks of 10 000 in the pack band, the 800 000 slab first and its lowest block first; a reserved block
    (season-1890-91 = PACK-90) only for its pack; never the mod band 100 000-199 999."""
    core = (1, 89_999)
    english = [(k * 100_000, k * 100_000 + 9_999) for k in range(2, 9)]
    shipped = [core, (90_000, 99_999)] + english
    assert bsp.number_block([core]) == (800_000, 10_000)
    assert bsp.number_block(shipped, "season-1890-91") == (810_000, 10_000), "PACK-90's reserved block"
    assert bsp.number_block(shipped) == (820_000, 10_000), "another pack skips the reserved block"
    full_top = shipped + [(k, k + 9_999) for k in range(810_000, 900_000, 10_000)]
    assert bsp.number_block(full_top) == (710_000, 10_000), "then the 700 000 slab"
    taken = {}
    for p in validate.DEFAULT_ROOT.iterdir():
        reg = json.loads((p / "ids.json").read_text(encoding="utf-8")) if (p / "ids.json").exists() else None
        if reg:
            taken[p.name] = validate.ranges_of(reg)[0]
    assert taken["season-1893"] == (90_000, 99_999) and taken["core"] == core
    shipped = taken
    assert not any(a <= 199_999 and 100_000 <= b for a, b in shipped.values()), "the mods' block stays free"


FOLLOW = validate.DEFAULT_ROOT / "season-1890-91"


def test_the_1890_pack_is_a_follow_on_season_with_its_rules_and_the_irish_league():
    manifest = json.loads((FOLLOW / "pack.json").read_text(encoding="utf-8"))
    # SCOT-PLAY-1: also the Scottish start season (season.json startCountries: only Scotland starts there)
    assert manifest["startSeasons"] == ["1890-91"] and manifest["seasons"] == ["1890-91"], "PACK-90 follow-on, SCOT-PLAY-1 start"
    order = (validate.DEFAULT_ROOT / "index.txt").read_text(encoding="utf-8").split()
    assert order.index("season-1889-90") < order.index("season-1890-91") < order.index("season-1892-93")
    rec = json.loads((FOLLOW / "seasons/1890-91/season.json").read_text(encoding="utf-8"))
    assert rec.get("calendar") and rec["countryCalendars"][0]["country"] == "ireland"
    sizes = {e["competition"]: len(e["participants"]) for e in rec["editions"]}
    # SCO-CUP: the 1890-91 Scottish Cup's reference edition (29 of the game's 30 Scottish clubs; Hibernian off the list)
    assert sizes == {"football-league": 12, "fa-cup": 32, "irish-league": 8, "scottish-cup": 29}
    irish = json.loads((FOLLOW / "competitions.json").read_text(encoding="utf-8"))[0]
    assert irish["id"] == "irish-league" and irish["founded"].startswith("1890-03-14") and len(irish["founders"]) == 8
    people = json.loads((FOLLOW / "people.json").read_text(encoding="utf-8"))
    assert not any(p.get("generated") for p in people), "a follow-on season adds no generated men"
    squads = json.loads((FOLLOW / "seasons/1890-91/squads.json").read_text(encoding="utf-8"))
    assert not any("balance" in sq for sq in squads), "no start balances: a later season's start state is never read"
    ids = json.loads((FOLLOW / "ids.json").read_text(encoding="utf-8"))
    assert ids["range"] == [810000, 819999], "its reserved block (ID-SPACE)"
    hist = json.loads((FOLLOW / "seasons/1890-91/history.json").read_text(encoding="utf-8"))
    assert any(h["id"] == "history-irish-league-table-1890-91" for h in hist)


def test_follow_squads_keep_loaded_edition_and_later_non_scottish_clubs():
    squads = [{"club": c} for c in ("loaded", "cup", "later-eng", "later-sco", "nowhere")]
    later = {"later-eng": {"country": "england"}, "later-sco": {"country": "scotland"}}
    kept = bsp.follow_squads(squads, [{"participants": ["cup"]}], {"loaded"}, later, {})
    assert [sq["club"] for sq in kept] == ["loaded", "cup", "later-eng"]


def test_yield_to_drops_moved_records_and_text_from_later_packs(tmp_path):
    (tmp_path / "index.txt").write_text("core\nfollow\nlater\n", encoding="utf-8")
    for p in ("core", "follow", "later"):
        (tmp_path / p).mkdir()
    bsp._write(tmp_path / "later" / "clubs.json", [{"id": "a"}, {"id": "b"}])
    bsp._write(tmp_path / "later" / "text" / "en" / "history.json", {"club": {"a": {"text": "x"}, "b": {"text": "y"}}})
    assert bsp.yield_to(tmp_path, "follow", {"club": {"a"}}) == {"later": 1}
    assert bsp._read(tmp_path / "later" / "clubs.json") == [{"id": "b"}]
    assert bsp._read(tmp_path / "later" / "text" / "en" / "history.json") == {"club": {"b": {"text": "y"}}}


FOLLOW_91 = validate.DEFAULT_ROOT / "season-1891-92"


def test_the_1891_pack_is_a_follow_on_season_of_fourteen_clubs_with_scotlands_calendar():
    manifest = json.loads((FOLLOW_91 / "pack.json").read_text(encoding="utf-8"))
    assert manifest["startSeasons"] == [] and manifest["seasons"] == ["1891-92"], "PACK-91: L1 follow-on, no start"
    order = (validate.DEFAULT_ROOT / "index.txt").read_text(encoding="utf-8").split()
    assert order.index("season-1890-91") < order.index("season-1891-92") < order.index("season-1892-93")
    rec = json.loads((FOLLOW_91 / "seasons/1891-92/season.json").read_text(encoding="utf-8"))
    assert rec["calendar"]["league"]["opens"]["onOrAfter"] == "09-05", "the real first League Saturday, 5 Sep 1891"
    assert rec["countryCalendars"][0]["country"] == "scotland"
    assert rec["countryCalendars"][0]["league"]["opens"]["onOrAfter"] == "08-15"
    sizes = {e["competition"]: len(e["participants"]) for e in rec["editions"]}
    assert sizes == {"football-league": 14, "fa-cup": 32, "irish-league": 10, "scottish-league": 12,
                     "scottish-cup": 37}, "PROMO-91 (SCO-CUP: the 1891-92 Scottish Cup reference edition)"
    ireland = next(c for c in rec["countryCalendars"] if c["country"] == "ireland")
    assert ireland["league"]["opens"]["onOrAfter"] == "09-05", "PROMO-91: R-859's sourced Irish opening"
    assert [c["competition"] for c in ireland["cups"]] == ["fa-cup"], "Irish clubs keep the FA Cup days free"
    assert rec["calendar"]["cups"][0]["opens"]["confidence"] == "unverified", "PROMO-91: 3 Oct 1891 is sourced"
    hist = json.loads((FOLLOW_91 / "seasons/1891-92/history.json").read_text(encoding="utf-8"))
    assert "history-irish-league-table-1891-92" in {h["id"] for h in hist}, "PROMO-91: the printed Irish table"
    own = {c["id"] for c in json.loads((FOLLOW_91 / "clubs.json").read_text(encoding="utf-8"))}
    assert {"burton-swifts", "bury", "clyde"} <= own, "PROMO-91: a rebuild keeps what the pack held, adds Clyde"
    people = json.loads((FOLLOW_91 / "people.json").read_text(encoding="utf-8"))
    assert not any(p.get("generated") for p in people), "a follow-on season adds no generated men"
    squads = json.loads((FOLLOW_91 / "seasons/1891-92/squads.json").read_text(encoding="utf-8"))
    assert not any("balance" in sq for sq in squads), "no start balances"
    ids = json.loads((FOLLOW_91 / "ids.json").read_text(encoding="utf-8"))
    assert ids["range"] == [820000, 829999], "the next pack-band block after PACK-90's reserved one (ID-SPACE)"
    for later in ("season-1892-93", "season-1893-94"):
        held = {c["id"] for c in json.loads((validate.DEFAULT_ROOT / later / "clubs.json").read_text(encoding="utf-8"))}
        assert "burton-swifts" not in held, f"{later} handed the club over to the 1891-92 pack"
    assert not (validate.DEFAULT_ROOT / "season-1892-93" / "seasons" / "1891-92").exists()


def test_a_squad_position_may_be_the_forward_line_with_a_link_source():
    """POS-91: `forward` (line only) and an http(s) link are accepted; an unknown slot or a bare text is not."""
    rep = validate.Report()
    validate.check_record({"position": "forward", "source": "https://en.wikipedia.org/wiki/X"}, "squad_position",
                          "ok", rep, [])
    assert rep.errors == []
    validate.check_record({"position": "wizard", "source": "en.wikipedia.org/wiki/X"}, "squad_position",
                          "bad", rep, [])
    assert len(rep.errors) == 2, rep.errors


def test_apply_evidence_fills_placeholders_at_the_named_club_only(tmp_path):
    prop = tmp_path / "proposed"
    prop.mkdir()
    url = "https://en.wikipedia.org/wiki/A"
    (prop / "positions_R-1.json").write_text(json.dumps({"rows": [
        {"person": "a", "club": "c1", "season": "1891-92", "position": "forward", "source": url},
        {"person": "b", "club": "c2", "season": "1891-92", "position": "goalkeeper", "source": url},  # other club
        {"person": "s", "club": "c1", "season": "1891-92", "position": "goalkeeper", "source": url},  # sourced kept
        {"person": "joe-lofthouse-1864", "club": "c1", "season": "1891-92", "position": "forward", "source": url}]}),
        encoding="utf-8")
    (prop / "ratings_RAT-E1.json").write_text(json.dumps({"rows": [
        {"person": "a", "club": "c1", "season": "1891-92", "R": 0.6, "confidence": 0.8, "roles": [],
         "evidence": ["R-9:a", url], "method": "M"}]}), encoding="utf-8")
    (prop / "evidence_R-702.json").write_text(json.dumps([
        {"person": "a", "club": "c1", "season": "1891-92", "leagueApps": 20, "leagueGoals": 5, "caps": None,
         "captain": False}]), encoding="utf-8")
    squads = [{"club": "c1", "players": ["a", "b", "s", "joe-lofthouse-1864"], "positions": {
        "a": {"position": "centre-forward", "source": "placeholder"},
        "b": {"position": "half-back", "source": "placeholder"},
        "s": {"position": "full-back", "source": "wp-player"}}}]
    n = bsp.apply_evidence(squads, "1891-92", tmp_path)
    assert n == {"positions": 1, "ratings": 1, "held": 1}
    pos = squads[0]["positions"]
    assert pos["a"] == {"position": "forward", "source": url}
    assert pos["b"]["source"] == "placeholder" and pos["s"]["source"] == "wp-player"
    assert "joe-lofthouse-1864" not in pos, "a flagged birth-year tie stays staged"
    r = squads[0]["ratings"]["a"]
    assert r["R"] == 0.6 and r["confidence"] == 0.8 and r["evidence"] == {"leagueApps": 20, "leagueGoals": 5}
    assert url in r["source"]
    assert bsp.carries_evidence(squads) and not bsp.carries_evidence([{"positions": {"x": {"source": "placeholder"}}}])


def test_the_pos65_sidecar_goes_last_by_its_own_rule_under_the_pack_id(tmp_path):
    """FIX-ARGBUILD (D31): a rebuild gives what apply_pos65 wrote: the sidecar beats an earlier file on a placeholder,
    replaces a line-only link `forward`, keeps another sourced slot, and finds a renamed (-1865 -> -u) man."""
    prop = tmp_path / "proposed"
    prop.mkdir()
    wp, lfc, sc = "https://en.wikipedia.org/wiki/A", "https://lfchistory.net/x", "https://www.statscrew.com/y"
    (prop / "positions_RP-1.json").write_text(json.dumps({"rows": [
        {"person": "g", "club": "c", "season": "1965-66", "position": "goalkeeper", "source": sc}]}), encoding="utf-8")
    (prop / bsp.LATE_POSITIONS).write_text(json.dumps({"rows": [
        {"person": p, "club": "c", "season": "1965-66", "position": pos, "source": lfc, "confidence": "sourced"}
        for p, pos in (("g", "goalkeeper"), ("f", "centre-forward"), ("h", "half-back"), ("m-u", "right-wing"),
                       ("v", "half-back"))]}), encoding="utf-8")
    squads = [{"club": "c", "players": ["g", "f", "h", "m-1865", "v"], "positions": {
        "g": {"position": "goalkeeper", "source": "placeholder"},
        "f": {"position": "forward", "source": wp},
        "v": {"position": "forward", "source": wp}}}]
    bsp.apply_evidence(squads, "1965-66", tmp_path, {"m-1865": "m-u"})
    pos = squads[0]["positions"]
    assert pos["g"] == {"position": "goalkeeper", "source": sc}, "an already-sourced slot stays"
    assert pos["f"] == {"position": "centre-forward", "source": lfc}, "a line-only forward takes the printed slot"
    assert pos["v"] == {"position": "forward", "source": wp}, "a line word is never turned into another line"
    assert pos["h"] == {"position": "half-back", "source": lfc} and pos["m-1865"] == {"position": "right-wing", "source": lfc}


def test_the_1891_pack_carries_sourced_positions_and_evidence_ratings():
    squads = json.loads((FOLLOW_91 / "seasons/1891-92/squads.json").read_text(encoding="utf-8"))
    linked = [v for sq in squads for v in sq["positions"].values() if v["source"].startswith("https://")]
    rated = [v for sq in squads for v in (sq.get("ratings") or {}).values() if "R" in v]
    assert len(linked) >= 180 and len(rated) >= 100, (len(linked), len(rated))
    held = set(bsp.HELD["1891-92"])
    assert not any(pid in held for sq in squads for pid in (sq.get("ratings") or {})), "POS-91: ties stay staged"


def test_a_follow_on_rebuild_keeps_the_scottish_cup_edition_and_calendar(tmp_path):
    """SCO-CUP2: the Scottish Cup editions (and Scotland's cup calendar) come from staging, so a rebuild keeps them."""
    import shutil
    root = tmp_path / "gamedata"
    shutil.copytree(validate.DEFAULT_ROOT, root)
    for season in ("1890-91", "1891-92"):
        shipped = json.loads((validate.DEFAULT_ROOT / f"season-{season}/seasons/{season}/season.json").read_text(encoding="utf-8"))
        bsp.build(season, f"season-{season}", root, bsp.DEFAULT_STAGING, follow_on=True)
        rebuilt = json.loads((root / f"season-{season}/seasons/{season}/season.json").read_text(encoding="utf-8"))
        ids = [e["id"] for e in rebuilt["editions"]]
        assert f"scottish-cup-{season}" in ids, f"{season}: the Scottish Cup edition survives a --follow-on rebuild"
        assert rebuilt["editions"] == shipped["editions"], f"{season}: editions equal the shipped pack"
        assert rebuilt["countryCalendars"] == shipped["countryCalendars"], f"{season}: calendars equal the shipped pack"


def test_a_country_narrowing_keeps_one_countrys_editions_calendar_tier_and_squads():
    """ARG65-04: the staged 1965 shell lists the continent; the Argentina pack keeps Argentina."""
    rec = {"editions": [{"competition": "ar", "participants": ["a", "b"]}, {"competition": "uy", "participants": ["c"]}],
           "countries": ["argentina", "uruguay"], "countryTiers": {"argentina": "T1", "uruguay": "T3"},
           "countryCalendars": [{"country": "argentina"}, {"country": "uruguay"}]}
    comps = {"ar": {"country": "argentina"}, "uy": {"country": "uruguay"}}
    kept = bsp.narrow_to_country(rec, "argentina", [{"club": "a"}, {"club": "b"}, {"club": "c"}], comps)
    assert [s["club"] for s in kept] == ["a", "b"]
    assert [e["competition"] for e in rec["editions"]] == ["ar"] and rec["countries"] == ["argentina"]
    assert rec["countryTiers"] == {"argentina": "T1"} and rec["countryCalendars"] == [{"country": "argentina"}]


def test_the_shipped_1965_pack_carries_the_setup_in_pesos():
    pack = validate.DEFAULT_ROOT / "season-1965"
    manifest = json.loads((pack / "pack.json").read_text(encoding="utf-8"))
    assert manifest["startSeasons"] == ["1965"] and manifest["squadTarget"] == 20 and manifest["level"] == "L1"
    squads = json.loads((pack / "seasons/1965/squads.json").read_text(encoding="utf-8"))
    # ARG65-07b: 80 + the 2 Primera D 1966 entrants; ER66-06c / ARG67-NAC-DATA: + the 20 interior clubs of the 1967-72
    # Nacional; ARG67-19: + the 21 invited clubs of the 1969-70 Copa Argentina that no league names; ARG67-17: + the 43 Regional entrants; ARG67-21/27: + 7 more interior clubs
    # ARG67-28 added Sol de Mayo (Viedma): squads 173 -> 174, interior clubs 91 -> 92
    assert len(squads) == 174 and all(len(s["players"]) >= 20 for s in squads)
    staged = validate.DEFAULT_ROOT.parents[4] / "docs/data/staging/proposed"
    interior = {r["club"] for f in ("club_setup_ER66-06c.json", "club_setup_ARG67-19.json", "club_setup_ARG67-17.json")
                for r in json.loads((staged / f).read_text(encoding="utf-8"))}
    assert len(interior) == 92 and interior <= {s["club"] for s in squads}
    assert "1966" in manifest["seasons"] and (pack / "seasons/1966/season.json").exists()
    assert all(s["currency"] == "ars-mn" and s["balance"] > 0 and s["manager"] and s["president"] for s in squads)


# ---- FIX-BUILD-ATOMIC: a failed build leaves the data root as it was ----

def _snapshot(root):
    return {p.relative_to(root).as_posix(): p.read_bytes() for p in sorted(root.rglob("*")) if p.is_file()}


def _tiny_root(tmp_path):
    root = tmp_path / "gd"
    (root / "season-x").mkdir(parents=True)
    (root / "season-x" / "pack.json").write_text("{}", encoding="utf-8")
    (root / "season-x" / "ids.json").write_text(json.dumps(
        {"range": [1, 9], "next": 3, "ids": {"person": {"a": 1, "b": 2}}, "retired": {}}), encoding="utf-8")
    (root / "index.txt").write_text("season-x\n", encoding="utf-8")
    return root


def _ok_validate(_root):
    return type("R", (), {"errors": [], "warnings": []})()


def test_a_build_naming_a_missing_person_fails_and_leaves_the_root_byte_identical(tmp_path, monkeypatch):
    import shutil
    root = _tiny_root(tmp_path)
    before = _snapshot(root)

    def fake_build(season, pack, work, staging, **kw):  # wipes like the real one, then hits the missing-person check
        shutil.rmtree(work / pack)
        raise SystemExit("1 records needed by the season but in neither a pack nor staging: person `ghost`")
    monkeypatch.setattr(bsp, "build", fake_build)
    try:
        bsp.build_atomic("1889-90", "season-x", root, tmp_path / "staging")
        assert False, "must fail"
    except SystemExit as e:
        assert "ghost" in str(e)
    assert _snapshot(root) == before
    assert not (tmp_path / ".gd.building").exists()


def test_an_ids_json_that_drops_a_number_fails_and_leaves_the_root_untouched(tmp_path, monkeypatch):
    root = _tiny_root(tmp_path)
    before = _snapshot(root)

    def fake_build(season, pack, work, staging, **kw):
        (work / pack / "ids.json").write_text(json.dumps(
            {"range": [1, 9], "next": 3, "ids": {"person": {"a": 1}}, "retired": {}}), encoding="utf-8")
        return {}
    monkeypatch.setattr(bsp, "build", fake_build)
    monkeypatch.setattr(bsp.validate, "validate", _ok_validate)
    try:
        bsp.build_atomic("1889-90", "season-x", root, tmp_path / "staging")
        assert False, "must fail"
    except SystemExit as e:
        assert "append-only" in str(e) and "`b`" in str(e)
    assert _snapshot(root) == before
    assert not (tmp_path / ".gd.building").exists() and not (tmp_path / ".gd.old").exists()


def test_a_normal_atomic_build_swaps_the_changed_pack_in(tmp_path, monkeypatch):
    root = _tiny_root(tmp_path)

    def fake_build(season, pack, work, staging, **kw):
        (work / pack / "new.json").write_text("[]", encoding="utf-8")
        (work / pack / "ids.json").write_text(json.dumps(
            {"range": [1, 9], "next": 4, "ids": {"person": {"a": 1, "b": 2, "c": 3}}, "retired": {}}), encoding="utf-8")
        return {"clubs": 0}
    monkeypatch.setattr(bsp, "build", fake_build)
    monkeypatch.setattr(bsp.validate, "validate", _ok_validate)
    assert bsp.build_atomic("1889-90", "season-x", root, tmp_path / "staging") == {"clubs": 0}
    assert (root / "season-x" / "new.json").exists()
    assert json.loads((root / "season-x" / "ids.json").read_text(encoding="utf-8"))["ids"]["person"]["c"] == 3
    assert (root / "index.txt").read_text(encoding="utf-8") == "season-x\n"
    assert not (tmp_path / ".gd.building").exists() and not (tmp_path / ".gd.old").exists()


def test_a_split_season_has_no_next_calendar_year(tmp_path):
    """REBUILD65: the England + Scotland rebuild (`--country england,scotland` on 1965-66) no longer parses '1965-66'."""
    assert bsp.next_calendar_season("1965-66", tmp_path, ["england", "scotland"], {}) is None


def _retire_setup(tmp_path, monkeypatch, staged_people):
    import types
    root, staging = tmp_path / "gd", tmp_path / "staging"
    (root / "season-x").mkdir(parents=True)
    staging.mkdir()
    reg = {"range": [1, 9], "next": 5, "ids": {"person": {"kept": 1, "filler": 2, "old-gen": 3, "real": 4}},
           "retired": {"person": ["gone"]}}
    (root / "season-x" / "ids.json").write_text(json.dumps(reg), encoding="utf-8")
    (staging / "people.json").write_text(json.dumps(staged_people), encoding="utf-8")
    ids = {k: set() for k in bsp.validate.KINDS}
    ids["person"] = {"kept"}
    scan = types.SimpleNamespace(ids=ids, aliases={k: {} for k in bsp.validate.KINDS},
                                 registries={"season-x": (reg, "season-x/ids.json")})
    monkeypatch.setattr(bsp.validate, "scan", lambda r, *a: scan)
    return root, staging


def test_fillers_that_left_the_squads_are_retired_with_their_numbers(tmp_path, monkeypatch):
    """REBUILD65: staged fillers and the pack's own last-build fillers keep their numbers and go to `retired`."""
    root, staging = _retire_setup(tmp_path, monkeypatch, [{"id": "filler", "generated": True},
                                                          {"id": "real", "generated": True}])
    out = bsp.retire_left_fillers(root, "season-x", staging, {"old-gen"})
    assert sorted(r for _k, r in out) == ["filler", "old-gen", "real"]
    reg = json.loads((root / "season-x" / "ids.json").read_text(encoding="utf-8"))
    assert reg["ids"]["person"] == {"kept": 1, "filler": 2, "old-gen": 3, "real": 4}  # numbers never move
    assert reg["retired"]["person"] == ["filler", "gone", "old-gen", "real"]


def test_a_sourced_man_who_left_the_pack_fails_the_build(tmp_path, monkeypatch):
    root, staging = _retire_setup(tmp_path, monkeypatch, [{"id": "filler", "generated": True}, {"id": "real"}])
    try:
        bsp.retire_left_fillers(root, "season-x", staging, {"old-gen"})
        assert False, "must fail"
    except SystemExit as e:
        assert "`real`" in str(e) and "filler" not in str(e)


def test_a_rebuild_carries_over_hand_added_pack_files(tmp_path):
    """FOLD65: a file the pack.json lists but the builder does not make (CONT-16a qualification.json) survives a rebuild."""
    out = tmp_path / "season-x"
    bsp._write(out / "pack.json", {"files": ["clubs.json", "qualification.json", "seasons/1965/squads.json",
                                             "seasons/1965/extra/notes.json", "missing.json", "ids.json"]})
    bsp._write(out / "qualification.json", {"slots": 2})
    bsp._write(out / "seasons" / "1965" / "extra" / "notes.json", {"a": 1})
    bsp._write(out / "clubs.json", [])
    bsp._write(out / "seasons" / "1965" / "squads.json", [])
    got = bsp.carried_files(out)
    assert sorted(got) == ["qualification.json", "seasons/1965/extra/notes.json"]
    assert json.loads(got["qualification.json"]) == {"slots": 2}
    for rel in ("clubs.json", "people.json", "ids.json", "text/en/history.json", "seasons/1966/season.json",
                "seasons/1965/economy.json", "era/events.json"):
        assert bsp.BUILT_FILE.match(rel)
    assert not bsp.BUILT_FILE.match("qualification.json")


def _gen(pid):
    return {"id": pid, "firstName": pid.split("-")[0], "lastName": "x", "generated": True}


@pytest.fixture
def open_pool(monkeypatch):
    """The synthetic men of the tests below are not in any real pool: every name counts as pooled."""
    monkeypatch.setattr(bsp, "in_pool", lambda person, pool_of=None: True)


def test_reuse_generated_redraws_a_man_the_pool_no_longer_holds():
    """FIX-REUSE-POOL: a reused man whose first or last name the current pool lacks is not reused (his slot is
    redrawn, he is retired); the others keep their slots."""
    pool = {"decades": [{"decade": 1930, "people": 99, "firstNames": {"Ann": 1, "Bob": 1}, "lastNames": {"Roe": 1, "Poe": 1}}]}
    men = {"ann-roe-1940": ("Ann", "Roe"), "bob-art-1941": ("Bob", "Artime"), "zed-poe-1942": ("Zed", "Poe"),
           "bob-poe-1943": ("Bob", "Poe")}
    prev_people = {i: {"id": i, "firstName": f, "lastName": l, "generated": True, "country": "england"} for i, (f, l) in men.items()}
    prev_squads = [{"club": "c", "players": list(men)}]
    got = bsp.reuse_generated("c", 4, {"club": "c", "players": []}, prev_squads, prev_people, set(men), set(), set(),
                              pool_of=lambda _c: pool)
    assert got["players"] == ["ann-roe-1940", "bob-poe-1943"], "off-pool last name (Artime) and first name (Zed) are dropped"
    assert bsp.in_pool(prev_people["ann-roe-1940"], lambda _c: pool)
    assert not bsp.in_pool(prev_people["bob-art-1941"], lambda _c: pool)


def test_reuse_generated_keeps_last_builds_men_in_order_and_only_new_slots_are_drawn(open_pool):
    """FIX-BUILD-CHURN: a rebuild after a name-pool change keeps the club's generated men (no retire, no new number)."""
    prev_people = {i: _gen(i) for i in ("ann-1940", "bob-1941", "cy-1942")}
    prev_people["real-1930"] = {"id": "real-1930", "firstName": "real"}  # sourced
    prev_squads = [{"club": "c", "players": ["real-1930", "ann-1940", "bob-1941", "cy-1942"],
                    "positions": {"ann-1940": {"position": "GK"}, "bob-1941": {"position": "DF"}},
                    "ratings": {"cy-1942": {"tier": 2}}}, {"club": "d", "players": ["zed-1900"]}]
    gen = {"ann-1940", "bob-1941", "cy-1942"}
    sq = {"club": "c", "players": ["real-1930"]}
    same = bsp.reuse_generated("c", 3, sq, prev_squads, prev_people, gen, {"real-1930"}, set())
    assert same["players"] == ["ann-1940", "bob-1941", "cy-1942"], "same staged squad: the same men, in order"
    assert same["positions"] == {"ann-1940": {"position": "GK"}, "bob-1941": {"position": "DF"}}
    assert same["ratings"] == {"cy-1942": {"tier": 2}}
    smaller = bsp.reuse_generated("c", 2, sq, prev_squads, prev_people, gen, {"real-1930"}, set())
    assert smaller["players"] == ["ann-1940", "bob-1941"], "a slot that is gone drops the last man (he is retired)"
    bigger = bsp.reuse_generated("c", 5, sq, prev_squads, prev_people, gen, {"real-1930"}, set())
    assert len(bigger["players"]) == 3, "the caller draws only the 2 new slots"
    # research put the man into the staged squad or people: he is sourced now, not reused
    changed = {"club": "c", "players": ["real-1930", "bob-1941"]}
    got = bsp.reuse_generated("c", 3, changed, prev_squads, prev_people, gen, {"real-1930", "bob-1941"}, set())
    assert got["players"] == ["ann-1940", "cy-1942"]
    staged = bsp.reuse_generated("c", 3, sq, prev_squads, prev_people, gen, {"real-1930"}, {"cy-1942"})
    assert staged["players"] == ["ann-1940", "bob-1941"]
    new = bsp.reuse_generated("new", 3, {"club": "new", "players": []}, prev_squads, prev_people, gen, set(), set())
    assert new["people"] == []


def test_free_agents_keep_last_builds_men_whatever_the_name_pools_say(tmp_path, open_pool):
    root, staging = tmp_path / "gd", tmp_path / "st"
    (root / "core" / "recruitment").mkdir(parents=True)
    (root / "core" / "recruitment" / "pools.json").write_text("[]", encoding="utf-8")
    staging.mkdir()
    n = bsp.FREE_PER_REGION + min(1, bsp.FREE_EXTRA)  # one League club
    prev = [{"id": f"m{i}-1940", "firstName": f"m{i}", "lastName": "y", "generated": True} for i in range(n)]
    got = bsp.free_agents("1965-66", {"a"}, set(), root, staging, prev)
    assert [r["id"] for r in got] == [r["id"] for r in prev]


def test_a_name_pool_change_between_builds_keeps_generated_men_and_new_slots_draw_new(tmp_path, monkeypatch, open_pool):
    """FIX-BUILD-CHURN: the builder's own fill step (reuse_generated + _fill, as build() runs it) on a tiny staging:
    build 1 draws 6 men; the name pool then changes; build 2 keeps all 6 (same ids and names, so nothing is retired);
    a club needing 9 keeps the 6 and draws only 3; a shorter squad keeps the first men and the last slots are gone."""
    import copy
    staging = tmp_path / "staging"
    (staging / "seasons" / "1965-66").mkdir(parents=True)
    (staging / "clubs.json").write_text(json.dumps([{"id": "tiny-fc", "country": "england"}]), encoding="utf-8")
    (staging / "people.json").write_text("[]", encoding="utf-8")
    (staging / "seasons" / "1965-66" / "squads.json").write_text("[]", encoding="utf-8")
    real = bsp.fill_squad.names.load("england")

    def pool_a(_country, *a, **k):
        return real

    def pool_b(_country, *a, **k):  # the rebuilt pool: 20 surnames gone from every decade, 20 new ones
        p = copy.deepcopy(real)
        for dec in p["decades"] if isinstance(p, dict) else p[0]["decades"]:
            ln = dec["lastNames"]
            for k_ in list(ln)[:20]:
                del ln[k_]
            for i in range(20):
                ln[f"Scratchname{i}"] = 5
        return p

    def build(pool, need, prev_squads, prev_people):
        monkeypatch.setattr(bsp.fill_squad.names, "load", pool)
        sq = {"club": "tiny-fc", "players": []}
        kept = bsp.reuse_generated("tiny-fc", need, sq, prev_squads, prev_people, set(prev_people), set(), set())
        men, squad = list(kept["people"]), {"club": "tiny-fc", "players": list(kept["players"]),
                                           "positions": dict(kept["positions"]), "ratings": dict(kept["ratings"])}
        if need > len(men):
            row = {"club": "tiny-fc", "players": list(kept["players"]), "positions": dict(kept["positions"])}
            batch = bsp._fill(row, "1965-66", len(row["players"]) + need - len(men), staging, {r["id"] for r in men})
            men += batch["people"]
            squad["players"] += batch["squad"]["players"]
            squad["positions"].update(batch["squad"]["positions"])
            squad["ratings"].update(batch["squad"]["ratings"])
        return men, squad

    men1, squad1 = build(pool_a, 6, [], {})
    assert len(men1) == 6
    prev_people = {r["id"].lower(): r for r in men1}
    men2, squad2 = build(pool_b, 6, [squad1], prev_people)
    assert [(r["id"], r["firstName"], r["lastName"]) for r in men2] == [(r["id"], r["firstName"], r["lastName"]) for r in men1]
    assert squad2 == squad1, "same men, positions and ratings: nothing retired, nothing to number"
    men3, squad3 = build(pool_b, 9, [squad1], prev_people)
    assert squad3["players"][:6] == squad1["players"] and len(squad3["players"]) == 9
    assert len({r["id"] for r in men3}) == 9, "only the 3 new slots are drawn"
    men4, squad4 = build(pool_b, 4, [squad1], prev_people)
    assert squad4["players"] == squad1["players"][:4], "the slots that are gone drop the last men (retired by the build)"
    # without the reuse (the old behaviour) the new pool gives other men
    redrawn, _ = build(pool_b, 6, [], {})
    assert {r["id"] for r in redrawn} != {r["id"] for r in men1}


def test_a_british_founded_club_keeps_only_men_of_its_name_pool_and_other_clubs_do_not_churn(open_pool):
    """ARG-PLAY-8b: a staged `namePool` (St. Andrew's, Old Caledonians: Scots in Argentina) redraws men of another pool
    (they retire); a club without one keeps its men exactly as FIX-BUILD-CHURN says."""
    prev_people = {i: {**_gen(i), "country": "argentina"} for i in ("ann-1940", "bob-1941")}
    prev_squads = [{"club": "c", "players": ["ann-1940", "bob-1941"]}]
    gen = set(prev_people)
    sq = {"club": "c", "players": []}
    assert bsp.reuse_generated("c", 2, sq, prev_squads, prev_people, gen, set(), set())["players"] == ["ann-1940", "bob-1941"]
    assert bsp.reuse_generated("c", 2, sq, prev_squads, prev_people, gen, set(), set(), name_pool="argentina")["players"] == ["ann-1940", "bob-1941"]
    assert bsp.reuse_generated("c", 2, sq, prev_squads, prev_people, gen, set(), set(), name_pool="scotland")["players"] == []


def test_fillers_of_a_club_with_a_name_pool_draw_that_countrys_names(tmp_path):
    staging = tmp_path / "staging"
    (staging / "seasons" / "1890").mkdir(parents=True)
    (staging / "clubs.json").write_text(json.dumps([{"id": "kirk-fc", "country": "argentina", "namePool": "scotland"},
                                                    {"id": "plain-fc", "country": "argentina"}]), encoding="utf-8")
    (staging / "people.json").write_text("[]", encoding="utf-8")
    (staging / "seasons" / "1890" / "squads.json").write_text("[]", encoding="utf-8")
    kirk = bsp._fill({"club": "kirk-fc", "players": []}, "1890", 6, staging, set())["people"]
    plain = bsp._fill({"club": "plain-fc", "players": []}, "1890", 6, staging, set())["people"]
    assert {p["country"] for p in kirk} == {"scotland"} and {p["country"] for p in plain} == {"argentina"}


def test_a_rebuild_honours_the_pack_squad_target_and_never_shrinks_a_squad():
    """FIX-SQUADTARGET: pack.json `squadTarget` is a floor of the build; a pack that sets none adds none."""
    assert bsp.pack_squad_floor({"squadTarget": 16}) == 16
    assert bsp.pack_squad_floor({}) == 0 and bsp.pack_squad_floor(None) == 0
    assert bsp.pack_squad_floor({"squadTarget": 0}) == 0
    root = Path(__file__).resolve().parents[2] / "futtoboru-core/src/main/resources/gamedata"
    m = json.loads((root / "season-1893/pack.json").read_text(encoding="utf-8"))
    assert bsp.pack_squad_floor(m) == 16


def test_a_rebuild_keeps_hand_added_fields_of_grounds_and_the_season_record(tmp_path):
    """FIX-BUILD-HANDFIELDS (D31): keys the builder does not produce survive; the builder's values win on overlap."""
    pack = tmp_path / "season-x"
    (pack / "seasons" / "x").mkdir(parents=True)
    (pack / "grounds.json").write_text(json.dumps([{"id": "g1", "name": "Old", "handFlag": 7},
                                                   {"id": "g2", "name": "Gone", "hand": 1}]), encoding="utf-8")
    (pack / "seasons" / "x" / "season.json").write_text(json.dumps(
        {"id": "x", "name": "Old", "companions": ["y"], "rollover": "06-01",
         "calendar": {"league": {"founding": "04-17", "opens": "08-21"}, "cups": [{"id": "c", "note": "kept"}]}}), encoding="utf-8")
    (pack / "people.json").write_text("[]", encoding="utf-8")
    hand = bsp.hand_fields(pack)
    assert set(hand) == {"grounds.json", "seasons/x/season.json"}, "only the files people edit by hand"
    grounds = bsp.keep_hand_fields([{"id": "g1", "name": "New"}, {"id": "g3", "name": "Fresh"}], hand["grounds.json"])
    assert grounds == [{"id": "g1", "name": "New", "handFlag": 7}, {"id": "g3", "name": "Fresh"}]
    season = bsp.keep_hand_fields({"id": "x", "name": "New", "calendar": {"league": {"opens": "08-28"}, "cups": [{"id": "c"}]}},
                                  hand["seasons/x/season.json"])
    assert season["companions"] == ["y"] and season["rollover"] == "06-01"
    assert season["name"] == "New" and season["calendar"]["league"] == {"founding": "04-17", "opens": "08-28"}
    assert season["calendar"]["cups"] == [{"id": "c", "note": "kept"}]


def test_a_squad_top_up_never_draws_a_last_build_free_man_or_filler(tmp_path):
    """FIX-BUILD-STABLE (bug 1, 1898-99 churned 37 men a rebuild): the ids of the last build's free men and generated men
    are reserved, so the second build's draws (same seeds) cannot take one and the second build is a no-op."""
    prev_people = {"ann-roe-1870": {"id": "Ann-Roe-1870", "generated": True}, "real-1860": {"id": "real-1860"}}
    got = bsp.reserved_ids(["Free-Man-1871"], prev_people, {"ann-roe-1870"})
    assert {"Free-Man-1871", "free-man-1871", "Ann-Roe-1870", "ann-roe-1870"} <= got and "real-1860" not in got
    staging = tmp_path / "staging"
    (staging / "seasons" / "1898-99").mkdir(parents=True)
    (staging / "clubs.json").write_text(json.dumps([{"id": "tiny-fc", "country": "england"}]), encoding="utf-8")
    (staging / "people.json").write_text("[]", encoding="utf-8")
    first = bsp._fill({"club": "tiny-fc", "players": []}, "1898-99", 5, staging, set())["people"]
    again = bsp._fill({"club": "tiny-fc", "players": []}, "1898-99", 5, staging, set())["people"]
    assert [p["id"] for p in again] == [p["id"] for p in first], "same seed, same draw: why the ids must be reserved"
    prev = {p["id"].lower(): p for p in first}
    later = bsp._fill({"club": "tiny-fc", "players": []}, "1898-99", 5, staging,
                      bsp.reserved_ids([], prev, set(prev)))["people"]
    assert not {p["id"] for p in later} & {p["id"] for p in first}


def test_a_start_pack_keeps_its_numbered_records_its_season_does_not_name():
    """FIX-BUILD-STABLE (bug 2): season-1893 holds the 1965 Argentine B/C/D, Metropolitano and Nacional competitions
    (C2-18c, numbered there); its rebuild keeps them (the guard refused it: '5 numbered sourced records left the pack').
    A record another pack holds, an unnumbered one and a person are not kept by this rule."""
    held = {"competition": {"argentine-primera-b": {}, "argentine-nacional": {}, "loose": {}, "elsewhere-cup": {}},
            "club": {"st-andrews": {}}, "person": {"gen-1870": {}}}
    ids = {"ids": {"competition": {"argentine-primera-b": 1, "argentine-nacional": 2, "elsewhere-cup": 3},
                   "club": {"st-andrews": 4}, "person": {"gen-1870": 5}}}
    got = bsp.held_to_keep(held, ids, {"competition": {"elsewhere-cup"}, "club": set()})
    assert sorted(got) == [("club", "st-andrews"), ("competition", "argentine-nacional"),
                           ("competition", "argentine-primera-b")]
    shipped = validate.DEFAULT_ROOT / "season-1893"
    comps = {c["id"] for c in json.loads((shipped / "competitions.json").read_text(encoding="utf-8"))}
    assert {"argentine-primera-b", "argentine-primera-c", "argentine-primera-d", "argentine-metropolitano",
            "argentine-nacional"} <= comps


def test_a_staged_next_year_calendar_note_and_rollover_reach_the_pack(tmp_path):
    """FIX-BUILD-STABLE (bug 3): ER66-06b's note (and the 1 January rollover) live in staging seasons/1966, so the
    season-1965 rebuild writes them instead of overwriting the hand edit."""
    (tmp_path / "seasons" / "1966").mkdir(parents=True)
    (tmp_path / "seasons" / "1966" / "season.json").write_text(json.dumps(
        {"id": "1966", "countryCalendars": [{"country": "argentina", "notes": "ER66-06b: 1 January", "rollover": "01-01"},
                                            {"country": "chile", "notes": "other"}], "editions": []}), encoding="utf-8")
    rec = bsp.next_calendar_season("1965", tmp_path, ["argentina"], {})
    assert rec["countryCalendars"] == [{"country": "argentina", "notes": "ER66-06b: 1 January", "rollover": "01-01"}]
    staged = json.loads((bsp.DEFAULT_STAGING / "seasons" / "1966" / "season.json").read_text(encoding="utf-8"))
    arg = next(c for c in staged["countryCalendars"] if c["country"] == "argentina")
    assert "ER66-06b" in arg["notes"] and arg["rollover"] == "01-01"
    shipped = json.loads((validate.DEFAULT_ROOT / "season-1965" / "seasons" / "1966" / "season.json").read_text(encoding="utf-8"))
    assert shipped["countryCalendars"][0]["notes"] == arg["notes"]


def test_in_pool_accepts_a_man_drawn_from_englands_fallback_pool():
    """FIX-BUILD-STABLE: the 1893 Argentine fillers were drawn from England's pool before Argentina had one; they stay."""
    pools = {"argentina": {"decades": [{"firstNames": {"Juan": 1}, "lastNames": {"Perez": 1}}]},
             "england": {"decades": [{"firstNames": {"William": 1}, "lastNames": {"Thompson": 1}}]}}
    assert bsp.in_pool({"firstName": "William", "lastName": "Thompson", "country": "argentina"}, pools.get)
    assert bsp.in_pool({"firstName": "Juan", "lastName": "Perez", "country": "argentina"}, pools.get)
    assert not bsp.in_pool({"firstName": "Zed", "lastName": "Thompson", "country": "argentina"}, pools.get)
    assert bsp.fill_squad.slug("Felipe García") == "felipe-garcia"


def test_a_numbered_man_staging_merged_into_another_id_becomes_an_alias(tmp_path):
    """FIX-OLDPACKS root 1 (1889-90, 1892-93, 1905-06 refused: arthur-worrall-1865-2, tom-waddell-1865,
    alex-robertson-1865-4 'left the pack'): dedupe.json merged the numbered id into a kept id (chains followed); the old id
    becomes an alias of the loaded kept man (it keeps its number), not a refusal. A merge whose kept man is loaded
    nowhere, a remove-squad-entries-only row and a still-live id give no alias; the pack's earlier aliases stay."""
    (tmp_path / "proposed").mkdir()
    (tmp_path / "proposed" / "dedupe.json").write_text(json.dumps([
        {"keep": "arthur-worrall-1865-2", "drop": "arthur-worrall-1865"},
        {"keep": "arthur-worrall-1869", "drop": "arthur-worrall-1865-2"},
        {"keep": "tom-waddell-1870", "drop": "tom-waddell-1865"},
        {"keep": "nobody-1870", "drop": "ghost-1865"},
        {"keep": "x-1870", "drop": "only-entries-1865", "mode": "remove-squad-entries-only"},
        {"keep": "live-1870", "drop": "live-1865"}]), encoding="utf-8")
    ids = {"ids": {"person": {"arthur-worrall-1865-2": 1, "tom-waddell-1865": 2, "ghost-1865": 3,
                              "only-entries-1865": 4, "live-1865": 5, "old-1865": 6}}}
    loaded = {"arthur-worrall-1869", "tom-waddell-1870", "x-1870", "live-1870", "live-1865"}
    got = bsp.dedupe_aliases(tmp_path, ids, loaded, {"old-1865": "old-1866"})
    assert got == {"arthur-worrall-1865-2": "arthur-worrall-1869", "tom-waddell-1865": "tom-waddell-1870",
                   "old-1865": "old-1866"}
    shipped = json.loads((validate.DEFAULT_ROOT / "season-1889-90" / "aliases.json").read_text(encoding="utf-8"))
    assert shipped["person"]["arthur-worrall-1865-2"] == "arthur-worrall-1869"


def test_a_follow_on_pack_rebuilds_as_one_and_a_carried_edition_brings_no_new_squads(tmp_path):
    """FIX-OLDPACKS root 2 (1890-91 refused: scottish-cup-1890-91 'left the pack'): season-1890-91 was built --follow-on
    (PACK-90) and later made a Scottish start by hand; a plain rebuild ran it as a start pack (no carried Scottish Cup).
    A pack whose manifest says follow-on rebuilds as one; the hand-carried edition is reported, and it pulls in no
    staged squad the pack did not hold (R-38's Moffat row names a Hearts man: two squads, no moves)."""
    (tmp_path / "pack.json").write_text(json.dumps({"name": "Season 1890-91 (follow-on season; a Scottish start season)",
                                                    "startSeasons": ["1890-91"]}), encoding="utf-8")
    assert bsp.was_follow_on(tmp_path)
    (tmp_path / "pack.json").write_text(json.dumps({"name": "Season 1892-93 (start season)"}), encoding="utf-8")
    assert not bsp.was_follow_on(tmp_path) and not bsp.was_follow_on(tmp_path / "missing")
    rec = {"editions": [{"id": "fl-1890-91", "competition": "fl", "participants": ["a"]}]}
    prev = {"editions": [{"id": "fl-1890-91", "competition": "fl", "participants": ["a"]},
                         {"id": "scottish-cup-1890-91", "competition": "scottish-cup", "participants": ["hearts", "moffat"]}]}
    assert bsp.carry_unowned(rec, prev) == {"scottish-cup-1890-91"}
    assert [e["id"] for e in rec["editions"]] == ["fl-1890-91", "scottish-cup-1890-91"]
    assert bsp.carry_unowned({"editions": []}, None) == set()
    shipped = json.loads((validate.DEFAULT_ROOT / "season-1890-91" / "pack.json").read_text(encoding="utf-8"))
    assert shipped["startSeasons"] == ["1890-91"] and "follow-on" in shipped["name"]
    season = json.loads((validate.DEFAULT_ROOT / "season-1890-91" / "seasons" / "1890-91" / "season.json")
                        .read_text(encoding="utf-8"))
    assert "scottish-cup-1890-91" in {e["id"] for e in season["editions"]}


def test_a_default_rebuild_keeps_the_packs_countries(tmp_path):
    """FIX-OLDPACKS root 3 (1905-06, 1919-20, 1925-26 pulled in thousands of lines): R-834's folded Mexico league joined the
    staged England seasons; a default rebuild keeps the pack's countries (Mexico only by --country): its editions,
    calendars, edition-only sources and clubs stay out. The competition names no country: its clubs' country counts."""
    comps = {"fl": {"country": "england"}, "liga-mx": {}}
    clubs = {"a": {"country": "england"}, "mx-1": {"country": "mexico"}, "mx-2": {"country": "mexico"}}
    rec = {"countries": ["england", "mexico"], "sources": ["fl-src", "mx-src"],
           "editions": [{"id": "fl-1905-06", "competition": "fl", "participants": ["a"], "sources": ["fl-src"]},
                        {"id": "liga-mx-1905-06", "competition": "liga-mx", "participants": ["mx-1", "mx-2"],
                         "sources": ["mx-src"]}],
           "countryCalendars": [{"country": "mexico"}]}
    left = bsp.keep_held_countries(rec, ["england"], comps, clubs)
    assert left == {"mx-1", "mx-2"}
    assert rec == {"countries": ["england"], "sources": ["fl-src"],
                   "editions": [{"id": "fl-1905-06", "competition": "fl", "participants": ["a"], "sources": ["fl-src"]}]}
    same = {"countries": ["england", "scotland"], "editions": [{"competition": "sl"}]}
    assert bsp.keep_held_countries(same, ["england", "scotland"], {}, {}) == set() and len(same["editions"]) == 1
    assert bsp.keep_held_countries(dict(same), None, {}, {}) == set()
    for pack, season in (("season-1905-06", "1905-06"), ("season-1919-20", "1919-20"), ("season-1925-26", "1925-26")):
        shipped = json.loads((validate.DEFAULT_ROOT / pack / "seasons" / season / "season.json").read_text(encoding="utf-8"))
        assert shipped["countries"] == ["england"]
        assert not any("mexic" in e["competition"] for e in shipped["editions"])


def test_a_rebuild_keeps_the_held_placeholder_ground_capacity():
    """FIX-OLDPACKS root 4 (1890-91: Hyde Road 10,000 -> 3,000): a ground with no sourced capacity keeps the placeholder
    the pack's last build gave it (a moved-in 1892-93 League copy); only a ground new to the pack draws one."""
    assert bsp.placeholder_capacity({"capacity": 10000}, "1890-91", False) == 10000
    assert bsp.placeholder_capacity(None, "1890-91", False) == bsp.OTHER_CAPACITY
    assert bsp.placeholder_capacity({}, "1890-91", True) == bsp.LEAGUE_CAPACITY


def test_a_follow_on_needs_the_clubs_of_its_carried_editions(tmp_path):
    """FIX-FALKIRK (D31): season-1891-92 --follow-on failed (62 validate errors, unknown club `falkirk`): the needs of a
    follow-on rebuild came from the staged season.json, which lacks the hand-carried Scottish Cup, so Falkirk (held by
    the pack, a Scottish Cup club with no squad row) was needed by nothing and left the pack. The needs now come from the
    season as the pack ships it: carried editions in, editions the pack does not ship out."""
    sdir = tmp_path / "staged"
    sdir.mkdir()
    (sdir / "season.json").write_text(json.dumps({"editions": [
        {"id": "fl-1891-92", "competition": "fl", "participants": ["a"]},
        {"id": "mx-1891-92", "competition": "mx", "participants": ["mex"]}]}), encoding="utf-8")
    (sdir / "history.json").write_text(json.dumps([{"clubs": ["h"]}]), encoding="utf-8")
    rec = {"countries": ["england", "scotland"],
           "editions": [{"id": "fl-1891-92", "competition": "fl", "participants": ["a"]}]}
    prev = {"editions": [{"id": "scottish-cup-1891-92", "competition": "scottish-cup", "participants": ["a", "falkirk"]}]}
    assert bsp.carry_unowned(rec, prev) == {"scottish-cup-1891-92"}
    need = bsp.follow_on_needs([{"club": "b", "players": ["p-1870"]}], rec, sdir)
    assert need["club"] == {"a", "b", "falkirk", "h"}, "carried edition clubs are needed; the staged-only `mex` is not"
    assert need["competition"] == {"fl", "scottish-cup"} and need["person"] == {"p-1870"}
    held = json.loads((validate.DEFAULT_ROOT / "season-1891-92" / "clubs.json").read_text(encoding="utf-8"))
    assert "falkirk" in {c["id"] for c in held}, "the shipped 1891-92 pack holds Falkirk (its Scottish Cup names it)"


def test_carry_positions_takes_the_nearest_other_season_row_and_never_invents(tmp_path):
    """POS-99: a man with no row for the season takes the sourced row of the nearest other season; none = no row."""
    import carry_positions as cp
    prop = tmp_path / "proposed"
    prop.mkdir()
    sdir = tmp_path / "seasons" / "1899-1900"
    sdir.mkdir(parents=True)
    u1, u2 = "https://en.wikipedia.org/wiki/A1", "https://en.wikipedia.org/wiki/A2"
    (prop / "positions_X.json").write_text(json.dumps({"rows": [
        {"person": "a", "club": "c1", "season": "1892-93", "position": "forward", "source": u1},
        {"person": "a", "club": "c1", "season": "1898-99", "position": "half-back", "source": u2},
        {"person": "b", "club": "c1", "season": "1899-1900", "position": "goalkeeper", "source": u1},
        {"person": "b", "club": "c1", "season": "1898-99", "position": "forward", "source": u1},
        {"person": "d", "club": "c1", "season": "1898-99", "position": "forward", "source": "placeholder"}]}),
        encoding="utf-8")
    (sdir / "squads.json").write_text(json.dumps([{"club": "c1", "players": ["a", "b", "d", "e"]}]), encoding="utf-8")
    rows = cp.carry_rows("1899-1900", tmp_path)
    assert [(r["person"], r["position"], r["source"]) for r in rows] == [("a", "half-back", u2)]


def test_carry_positions_three_season_limit_and_no_overwrite(tmp_path):
    """POS-CARRY: a row more than 3 seasons away is not carried; a this-season row (any sidecar, any club) or a sourced
    staged-squad position is never overwritten."""
    import carry_positions as cp
    prop = tmp_path / "proposed"
    prop.mkdir()
    sdir = tmp_path / "seasons" / "1899-1900"
    sdir.mkdir(parents=True)
    u = "https://en.wikipedia.org/wiki/X"
    rows = [{"person": "near", "club": "c1", "season": "1896-97", "position": "forward", "source": u},
            {"person": "far", "club": "c1", "season": "1895-96", "position": "forward", "source": u},
            {"person": "after", "club": "c1", "season": "1902-03", "position": "half-back", "source": u},
            {"person": "has", "club": "c2", "season": "1898-99", "position": "forward", "source": u},
            {"person": "has", "club": "c2", "season": "1899-1900", "position": "goalkeeper", "source": u},
            {"person": "sq", "club": "c1", "season": "1898-99", "position": "forward", "source": u},
            {"person": "club", "club": "c1", "season": "1898-99", "position": "forward",
             "source": "https://en.wikipedia.org/wiki/1898–99_Sunderland_A.F.C._season"}]
    (prop / "positions_X.json").write_text(json.dumps({"rows": rows}), encoding="utf-8")
    (sdir / "squads.json").write_text(json.dumps([{"club": "c1", "players": ["near", "far", "after", "sq", "club"],
        "positions": {"sq": {"position": "goalkeeper", "source": u}}}, {"club": "c2", "players": ["has"]}]), encoding="utf-8")
    got = cp.carry_rows("1899-1900", tmp_path)
    assert [(r["person"], r["position"]) for r in got] == [("after", "half-back"), ("near", "forward")]
    assert all(r["confidence"] == "low" and "carried from" in r["note"] for r in got)

def test_a_start_mode_rebuild_of_a_follow_on_pack_is_refused(tmp_path):
    """RAT90-DATA guard: build() without follow_on on a pack whose manifest says follow-on stops, naming the flag."""
    (tmp_path / "season-1894-95").mkdir()
    (tmp_path / "season-1894-95" / "pack.json").write_text(json.dumps({"name": "Season 1894-95 (follow-on season)"}),
                                                           encoding="utf-8")
    with pytest.raises(SystemExit) as e:
        bsp.build("1894-95", "season-1894-95", tmp_path, bsp.DEFAULT_STAGING, follow_on=False)
    assert "--follow-on" in str(e.value) and "season-1894-95" in str(e.value)


def test_rename_log_aliases_read_the_pack_rows_only_and_chains_collapse(tmp_path):
    """FIX-GEN-ALIAS: aliases.json is built from inputs (rename logs, dedupe rows), never from the pack's old file."""
    d = tmp_path / "renames"
    d.mkdir()
    def tsv(*rows):
        return "\n".join(["\t".join(("pack", "old id", "new id"))] + ["\t".join(r) for r in rows]) + "\n"

    (d / "a.tsv").write_text(tsv(("season-x", "a-1865", "a-u"), ("season-y", "b-1865", "b-1940")), encoding="utf-8")
    (d / "b.tsv").write_text(tsv(("season-x", "a-u", "a-1941")), encoding="utf-8")
    log = bsp.rename_log_aliases(d, "season-x")
    assert log == {"a-1865": "a-u", "a-u": "a-1941"}
    assert bsp.collapse_chains(log, {"a-1941"}) == {"a-1865": "a-1941", "a-u": "a-1941"}
    assert bsp.collapse_chains({"gone-1": "gone-2"}, {"a-1941"}) == {}  # target not loaded: stale, dropped
    assert bsp.rename_log_aliases(tmp_path / "none", "season-x") == {}


def test_reuse_generated_drops_the_second_namesake(tmp_path):
    ppl = {"jim-kemp-1944": {"id": "jim-kemp-1944", "firstName": "Jim", "lastName": "Kemp", "country": "england"},
           "jimmy-kemp-1942": {"id": "jimmy-kemp-1942", "firstName": "Jimmy", "lastName": "Kemp", "country": "england"},
           "ron-pye-1943": {"id": "ron-pye-1943", "firstName": "Ron", "lastName": "Pye", "country": "england"}}
    prev = [{"club": "c", "players": list(ppl)}]
    out = bsp.reuse_generated("c", 3, {"players": []}, prev, ppl, set(ppl), set(), set(), pool_of=lambda c: {"decades": [
        {"firstNames": {"Jim": 1, "Jimmy": 1, "Ron": 1}, "lastNames": {"Kemp": 1, "Pye": 1}}]})
    assert out["players"] == ["jim-kemp-1944", "ron-pye-1943"]


def test_a_regional_leagues_clubs_stay_names_only(tmp_path):
    """ARG67-07: a club that sits only in the editions of a `kind: regional` body's competitions gets no generated squad."""
    (tmp_path / "core").mkdir()
    carried = {"authorities.json": json.dumps([{"id": "liga-x", "kind": "regional"}, {"id": "afa"}]).encode("utf-8")}
    comps = {"liga-x-primera": {"authority": "liga-x"}, "afa-primera": {"authority": "afa"}}
    season = {"editions": [{"competition": "liga-x-primera", "participants": ["only-regional", "also-afa"]},
                           {"competition": "afa-primera", "participants": ["also-afa", "afa-only"]}]}
    assert bsp.names_only_clubs(season, comps, tmp_path, carried) == {"only-regional"}
    assert bsp.names_only_clubs(season, comps, tmp_path, {}) == set()  # no regional body known: nothing is names only


def test_country_start_packs_default_their_country():
    """FIX-PACK65-BUILD (D31): `--season 1965` without --country read the whole staged world and refused ('34 numbered
    sourced records left the pack': the setup files' managers and presidents are read only per country). The shipped
    start packs now default to the country their build test uses."""
    import test_built_files_match_builder as t
    assert {season: country for _, season, country in t.PACKS} == bsp.START_COUNTRIES


def test_a_staff_man_without_a_printed_birth_is_drawn_as_a_grown_man():
    """FIX-DATA-1210 (D31): a director tecnico whose birth no source prints (staging's 1865) is drawn from the staff band,
    never the player band (sourced 1967 trainers shipped 18-27 years old); a player keeps the player band."""
    import gen_fill
    people = [{"id": "x-coach", "born": "1865", "notes": ""}, {"id": "y-player", "born": "1865", "notes": ""}]
    bsp.placeholder_people(people, "1967", {}, set(), {"x-coach"})
    lo, hi = gen_fill.STAFF_AGES
    assert 1967 - hi <= int(people[0]["born"][:4]) <= 1967 - lo
    assert 1967 - gen_fill.MAX_AGE <= int(people[1]["born"][:4]) <= 1967 - gen_fill.MIN_AGE
