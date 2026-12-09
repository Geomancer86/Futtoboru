"""C2-01 (D73, COMPETITIONS_V2 §2): pyramids.json, competition format/table/stages blocks, qualification.json.
Run: python -m pytest tools/data/test_competitions_v2.py"""
import copy
import json
import shutil
import sys
from pathlib import Path

import pytest

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import assign_ids  # noqa: E402
import packcopy  # noqa: E402
import validate  # noqa: E402

ROOT = validate.DEFAULT_ROOT

# a tiny example of each file (the FL of 1888 and its Third Division sections; the numbers are illustrative)
PYRAMID = {
    "id": "england-fl", "name": "Football League", "body": "football-league", "country": "england",
    "levels": [
        {"from": "1888-89", "level": 1, "divisions": ["football-league"]},
        {"from": "1921-22", "until": "1957-58", "level": 3,
         "divisions": ["football-league-third-north", "football-league-third-south"]}],
    "links": [
        {"from": "1898-99", "upper": 1, "lower": 3, "up": [{"kind": "auto", "perGroup": 1}],
         "down": [{"kind": "auto", "count": 2}, {"kind": "assign", "by": "latitude"}],
         "eraKey": "league.automaticPlaces"},
        {"from": "1921-22", "lower": 3, "exit": [{"kind": "reElection", "count": 2, "body": "football-league"}]}],
    "feeders": ["southern-league"], "sources": [], "confidence": "placeholder"}
FA_CUP_BLOCKS = {
    "format": [{"from": "1888-89", "entry": {"qualifyingRounds": 4, "properClubs": 32,
                                             "exempt": [{"who": "previous-run", "round": "1", "count": 16}]},
                "qualificationDay": "08-01", "venue": "home", "confidence": "placeholder"}],
    "stages": [{"from": "1888-89", "kind": "knockout", "rounds": "Q1-SF", "legs": 1, "draw": "open",
                "tie": ["REPLAY:SWAP", "REPLAY:NEUTRAL*"]},
               {"from": "1888-89", "kind": "knockout", "rounds": "F", "venue": "neutral", "tie": ["REPLAY:NEUTRAL"]}]}
FL_TABLE = [{"from": "1888-89", "points": [2, 1, 0], "order": ["POINTS", "GOAL_AVERAGE"],
             "tableTie": {"title": "ORDER"}, "confidence": "placeholder"}]
QUALIFICATION = {"to": "fa-cup", "from": "1888-89", "qualificationDay": "08-01",
                 "edges": [{"source": "LEAGUE_PLACE", "pyramid": "england-fl", "level": 1, "places": [1, 2, 3]},
                           {"source": "HOLDER"}],
                 "constraints": ["notAlreadyIn"], "fallback": "NEXT_PLACE", "sources": [], "confidence": "placeholder"}


@pytest.fixture
def pack(tmp_path):
    dst = tmp_path / "gamedata"
    packcopy.copy_core(ROOT, dst)
    shutil.copytree(ROOT.parent / "mods" / "language", tmp_path / "mods" / "language")
    return dst


def write(root: Path, pyramid=None, cup=None, table=None, qualification=None):
    core = root / "core"
    example = pyramid or PYRAMID  # C2-17: the shipped pyramids of other bodies stay (their ids keep a record)
    shipped = json.loads((core / "pyramids.json").read_text(encoding="utf-8"))
    others = [p for p in shipped if p.get("id") != example.get("id")]
    (core / "pyramids.json").write_text(json.dumps([example] + others), encoding="utf-8")
    (core / "qualification.json").write_text(json.dumps([qualification or QUALIFICATION]), encoding="utf-8")
    comps = json.loads((core / "competitions.json").read_text(encoding="utf-8"))
    for c in comps:
        if c["id"] == "fa-cup":
            c.update(copy.deepcopy(cup or FA_CUP_BLOCKS))
        if c["id"] == "football-league":
            c["table"] = copy.deepcopy(table or FL_TABLE)
    (core / "competitions.json").write_text(json.dumps(comps, ensure_ascii=False), encoding="utf-8")
    assign_ids.assign(root, strict=False)  # the example pyramid gets its number, as a real one would


def errors(root):
    return "\n".join(validate.validate(root).errors)


def test_shipped_files_are_listed_and_load():
    core = ROOT / "core"
    files = json.loads((core / "pack.json").read_text(encoding="utf-8"))["files"]
    for f in ("pyramids.json", "qualification.json"):
        assert f in files
        assert isinstance(json.loads((core / f).read_text(encoding="utf-8")), list)


def test_example_validates(pack):
    write(pack)
    assert errors(pack) == ""


def test_unknown_field_in_a_pyramid_link_is_an_error(pack):
    p = copy.deepcopy(PYRAMID)
    p["links"][0]["promotion"] = 2
    write(pack, pyramid=p)
    assert "unknown field `promotion`" in errors(pack)


def test_malformed_pyramid_is_rejected(pack):
    p = copy.deepcopy(PYRAMID)
    p["body"] = "no-such-body"
    p["levels"][1]["from"] = "1921-23"                     # not a season key
    p["links"][0]["up"] = [{"kind": "auto"}]               # auto without count
    p["links"][0]["upper"] = 5                             # not a level of the pyramid
    p["links"][1]["exit"][0]["kind"] = "relegate"          # unknown move kind
    p["levels"][0]["divisions"] = ["no-such-league"]
    write(pack, pyramid=p)
    out = errors(pack)
    assert "`no-such-body` is not in authorities.json" in out
    assert "a season key" in out
    assert "a `auto` move needs `count` or `perGroup`" in out
    assert "level 5 is not in `levels`" in out
    assert '"relegate"' in out
    assert "unknown competition `no-such-league`" in out


def test_malformed_blocks_are_rejected(pack):
    cup = copy.deepcopy(FA_CUP_BLOCKS)
    cup["stages"][0]["tie"] = ["AGGREGATE"]                # one leg
    cup["stages"][1]["rounds"] = "Final"
    cup["format"][0]["until"] = "1887-88"                  # before from
    table = copy.deepcopy(FL_TABLE)
    table[0]["points"] = [2, 1]
    table[0]["order"] = ["GOAL_AVERAGE", "POINTS"]
    write(pack, cup=cup, table=table)
    out = errors(pack)
    assert "`AGGREGATE` needs `legs: 2`" in out
    assert "`Final` is not a round" in out
    assert "is before `1888-89`" in out
    assert "three whole numbers" in out
    assert "starts with `POINTS`" in out


def test_malformed_qualification_is_rejected(pack):
    q = copy.deepcopy(QUALIFICATION)
    q["edges"][0] = {"source": "LEAGUE_PLACE", "pyramid": "england-fl", "competition": "football-league",
                     "places": [1]}
    q["edges"].append({"source": "CUP_WINNER"})
    q["edges"].append({"source": "LEAGUE_PLACE", "pyramid": "nowhere", "level": 1, "places": [1]})
    q["sources"] = []
    q["confidence"] = "high"
    write(pack, qualification=q)
    out = errors(pack)
    assert "names exactly one of" in out
    assert "a `CUP_WINNER` edge needs `competition`" in out
    assert "unknown pyramid `nowhere`" in out
    assert "only an `estimate` or `placeholder` may have no source" in out


def test_qualification_graph_fields(pack):
    """C2-13: count/closed, an edge's round/fill/fallback/qualificationDay load; bad stage/round/fill refused."""
    q = copy.deepcopy(QUALIFICATION)
    q.update({"count": 16, "closed": False})
    q["edges"] = [{"source": "HOLDER", "round": "3"},
                  {"source": "STAGE", "stage": "L16", "qualificationDay": "05-01"},
                  {"source": "LEAGUE_PLACE", "pyramid": "england-fl", "level": 1, "places": [1], "fill": True,
                   "fallback": "NEXT_PLACE"}]
    write(pack, qualification=q)
    assert errors(pack) == ""
    q["edges"][0] = {"source": "HOLDER", "round": "1-SF", "fill": True}
    q["edges"][1]["stage"] = "2"
    write(pack, qualification=q)
    out = errors(pack)
    assert "`2` is not a stage" in out
    assert "`1-SF` is not a round" in out
    assert "`fill` is a `LEAGUE_PLACE` edge's" in out


def test_per_section_league_place_edge(pack):
    """ARG67-01b: `perSection` (places in each zone) validates on a LEAGUE_PLACE edge; elsewhere, or with `fill`,
    it is refused."""
    q = copy.deepcopy(QUALIFICATION)
    q["edges"] = [{"source": "LEAGUE_PLACE", "pyramid": "england-fl", "level": 1, "places": [1, 2, 3],
                   "perSection": True}]
    write(pack, qualification=q)
    assert errors(pack) == ""
    q["edges"] = [{"source": "HOLDER", "perSection": True},
                  {"source": "LEAGUE_PLACE", "pyramid": "england-fl", "level": 1, "places": [1], "fill": True,
                   "perSection": True}]
    write(pack, qualification=q)
    assert errors(pack).count("`perSection` is a `LEAGUE_PLACE` edge's, without `fill`") == 2


def test_fixed_and_playoff_edges(pack):
    """ARG67-12: FIXED and PLAYOFF edges validate; a malformed one is refused."""
    q = copy.deepcopy(QUALIFICATION)
    q["edges"] = [{"source": "FIXED", "clubs": ["kilmarnock"]},
                  {"source": "FIXED", "pyramid": "england-fl", "level": 1, "places": [1]},
                  {"source": "PLAYOFF", "clubs": ["kilmarnock", "aston-villa"], "tieRule": "EXTRA_TIME",
                   "venue": "neutral"},
                  {"source": "PLAYOFF", "pyramid": "england-fl", "level": 2, "places": [3, 4], "tieRule": "GOALS_FOR"}]
    write(pack, qualification=q)
    assert errors(pack) == ""
    q["edges"] = [{"source": "FIXED"}, {"source": "PLAYOFF", "clubs": ["kilmarnock"]},
                  {"source": "PLAYOFF", "clubs": ["kilmarnock", "aston-villa"], "tieRule": "COIN"},
                  {"source": "HOLDER", "tieRule": "REPLAY"}]
    write(pack, qualification=q)
    out = errors(pack)
    assert "a `FIXED` edge names `clubs` or one table" in out
    assert "a `PLAYOFF` edge needs `tieRule`" in out
    assert "a `PLAYOFF` edge names at least two `clubs`" in out
    assert "COIN" in out
    assert "`tieRule` and `venue` are a `PLAYOFF` edge's" in out

    # ARG67-05b: one named club is enough when `count` says the real match had more entrants (the rest are outside the world)
    q["edges"] = [{"source": "PLAYOFF", "clubs": ["kilmarnock"], "count": 2, "tieRule": "PENALTIES"}]
    write(pack, qualification=q)
    assert errors(pack) == ""

def test_continental_entry_edges(pack):
    """CONT-05: CHAMPION / RUNNER_UP / WINNER_OF / WITHDRAWAL edges validate, a continental id is a valid `to` and
    `excludeIfIn`; each malformed edge is refused."""
    q = copy.deepcopy(QUALIFICATION)
    q.update({"to": "cup-winners-cup", "excludeIfIn": ["european-cup"], "closed": True})
    q["edges"] = [{"source": "CHAMPION", "competition": "football-league"},
                  {"source": "RUNNER_UP", "pyramid": "england-fl", "level": 1, "fallback": "NEXT_PLACE"},
                  {"source": "WINNER_OF", "competition": "european-cup"},
                  {"source": "WITHDRAWAL", "clubs": ["kilmarnock"], "date": "1965-08-01"}]
    write(pack, qualification=q)
    assert errors(pack) == ""
    q["edges"] = [{"source": "CHAMPION"}, {"source": "RUNNER_UP", "pyramid": "england-fl"},
                  {"source": "WINNER_OF"}, {"source": "WITHDRAWAL"}]
    q["to"] = "no-such-cup"
    write(pack, qualification=q)
    out = errors(pack)
    assert "a `CHAMPION` edge names exactly one of `competition` / `pyramid`" in out
    assert "a `RUNNER_UP` edge on a pyramid needs `level`" in out
    assert "a `WINNER_OF` edge needs `competition`" in out
    assert "a `WITHDRAWAL` edge names `clubs` or a `competition`" in out
    assert "unknown competition `no-such-cup`" in out


def test_fairs_invitation_and_mitropa_regional_edges(pack):
    """CONT-06: an INVITATION edge with a city list (one table) and a REGIONAL edge (a country) validate; each
    malformed one is refused."""
    q = copy.deepcopy(QUALIFICATION)
    q.update({"to": "fairs-cup", "excludeIfIn": ["european-cup", "cup-winners-cup"], "closed": True})
    q["edges"] = [{"source": "INVITATION", "competition": "scottish-league", "count": 2,
                   "cities": [{"id": "edinburgh", "clubs": ["heart-of-midlothian", "hibernian"]},
                              {"id": "kilmarnock", "clubs": ["kilmarnock"]}]},
                  {"source": "REGIONAL", "country": "hungary", "count": 2}]
    write(pack, qualification=q)
    assert errors(pack) == ""
    q["edges"] = [{"source": "INVITATION"},
                  {"source": "INVITATION", "cities": [{"id": "edinburgh", "clubs": ["hibernian"]}]},
                  {"source": "INVITATION", "competition": "scottish-league", "cities": [{"id": "x"}]},
                  {"source": "REGIONAL", "count": 2},
                  {"source": "REGIONAL", "country": "no-such-land", "competition": "football-league",
                   "pyramid": "england-fl", "level": 1}]
    write(pack, qualification=q)
    out = errors(pack)
    assert "an `INVITATION` edge names `clubs` or `cities`" in out
    assert "an `INVITATION` edge with `cities` names exactly one of `competition` / `pyramid`" in out
    assert "cities[0]: missing field `clubs`" in out  # a city lists its clubs
    assert "a `REGIONAL` edge needs `country`" in out
    assert "a `REGIONAL` edge names at most one of `competition` / `pyramid`" in out
    assert "unknown country `no-such-land`" in out


def test_shipped_fairs_and_mitropa_entry_rows():
    """CONT-06: the 1965-66 Fairs Cup record is last in the UEFA order (excludes EC and CWC entrants), one city list
    per association; the Mitropa record is regional slots of its members only (no British country)."""
    _, _, quals = _shipped()
    fairs = next(q for q in quals if q["to"] == "fairs-cup")
    assert fairs["from"] == "1965-66" and fairs["closed"]
    assert fairs["excludeIfIn"] == ["european-cup", "cup-winners-cup"]
    assert [(e["source"], e["competition"]) for e in fairs["edges"]] == [
        ("INVITATION", "football-league"), ("INVITATION", "scottish-league")]
    for e in fairs["edges"]:
        cities = [c["id"] for c in e["cities"]]
        assert len(cities) == len(set(cities))
        clubs = [club for c in e["cities"] for club in c["clubs"]]
        assert len(clubs) == len(set(clubs)), "a club belongs to one city"
    mitropa = next(q for q in quals if q["to"] == "mitropa-cup")
    assert {e["source"] for e in mitropa["edges"]} == {"REGIONAL"}
    assert not {e["country"] for e in mitropa["edges"]} & {"england", "scotland", "wales", "ireland"}


def test_shipped_european_cup_1965_entry_rows():
    """CONT-05: the 1965-66 European Cup and Cup Winners' Cup records; the CWC excludes EC entrants (one UEFA cup)."""
    _, _, quals = _shipped()
    ec = next(q for q in quals if q["to"] == "european-cup")
    cwc = next(q for q in quals if q["to"] == "cup-winners-cup")
    assert ec["from"] == cwc["from"] == "1965-66" and ec["closed"] and cwc["closed"]
    assert [e["source"] for e in ec["edges"]] == ["HOLDER", "CHAMPION", "CHAMPION"]
    assert {e.get("competition") for e in ec["edges"]} == {None, "football-league", "scottish-league"}
    assert cwc["excludeIfIn"] == ["european-cup"]
    assert all(e.get("fallback") == "RUNNER_UP" for e in cwc["edges"] if e["source"] == "CUP_WINNER")


def test_shipped_fa_cup_graph_has_the_1927_holder_record():
    _, _, quals = _shipped()
    fa = [q for q in quals if q["to"] == "fa-cup"]
    assert [q["from"] for q in fa] == ["1888-89", "1927-28"] and fa[0]["until"] == "1926-27"
    assert fa[0]["count"] == 16 and [e["source"] for e in fa[1]["edges"]] == ["HOLDER"]


@pytest.mark.parametrize("key,ok", [("1888-89", True), ("1899-1900", True), ("1891", True), ("1888-90", False),
                                    ("88-89", False), ("1899-00", True)])
def test_season_keys(key, ok):
    assert (validate.season_start(key) is not None) == ok


# C2-03 (D73): the England data the code plays today (F6-F8, F11, F13), checked on the shipped core
def _shipped():
    core = ROOT / "core"
    pyr = {p["id"]: p for p in json.loads((core / "pyramids.json").read_text(encoding="utf-8"))}
    comps = {c["id"]: c for c in json.loads((core / "competitions.json").read_text(encoding="utf-8"))}
    quals = json.loads((core / "qualification.json").read_text(encoding="utf-8"))
    return pyr["england-fl"], comps, quals


def _moves(p, kind):
    return [ln for ln in p["links"] for side in ("up", "down", "exit") for m in ln.get(side) or [] if m["kind"] == kind]


def test_england_pyramid_levels_are_dated():
    p, _, _ = _shipped()
    assert p["body"] == "football-league"
    by = {(lv["level"], lv["from"]): lv for lv in p["levels"]}
    assert by[(1, "1888-89")]["divisions"] == ["football-league"]
    assert by[(2, "1892-93")]["divisions"] == ["football-league-second"]
    assert by[(3, "1920-21")]["divisions"] == ["football-league-third"] and by[(3, "1920-21")]["until"] == "1920-21"
    assert by[(3, "1921-22")]["divisions"] == ["football-league-third-north", "football-league-third-south"]
    assert min(validate.season_start(lv["from"]) for lv in p["levels"] if lv["level"] == 2) == 1892


def test_england_test_matches_only_1893_to_1898_then_automatic():
    p, _, _ = _shipped()
    tm = _moves(p, "testMatches")
    assert len(tm) == 1
    ln = tm[0]
    # the seasons 1892-93..1897-98: ties played April 1893 to April 1898
    assert (ln["from"], ln["until"], ln["upper"], ln["lower"]) == ("1892-93", "1897-98", 1, 2)
    m = ln["up"][0]
    assert m["pairs"] == 3 and m["pairing"] == "cross" and m["venue"] == "neutral" and m["tie"][-1] == "UPPER_STAYS"
    auto = [ln for ln in p["links"] if ln.get("upper") == 1 and any(x["kind"] == "auto" for x in ln.get("up") or [])]
    assert len(auto) == 1 and auto[0]["from"] == "1898-99" and auto[0]["up"][0]["count"] == 2
    assert auto[0]["eraKey"] == "league.automaticPlaces"


def test_england_third_division_moves_and_re_election():
    p, comps, _ = _shipped()
    ln = next(ln for ln in p["links"] if ln.get("upper") == 2 and ln["lower"] == 3)
    assert ln["from"] == "1920-21" and ln["up"] == [{"kind": "auto", "perGroup": 1}]
    assert {"kind": "assign", "by": "latitude"} in ln["down"]
    assert comps["football-league-third-north"]["founded"].startswith("1921")
    exits = {(x["from"], x["lower"]): x for x in p["links"] if x.get("exit")}
    first = exits[("1888-89", 1)]
    assert first["until"] == "1891-92" and first["exit"][0] == {**first["exit"][0], "kind": "reElection", "count": 4}
    assert exits[("1892-93", 2)]["exit"][0]["eraKey"] == "league.secondDivisionReElection"
    assert exits[("1892-93", 2)]["until"] == "1919-20"
    assert exits[("1920-21", 3)]["exit"][0]["count"] == 2


def test_fa_cup_1888_format_mirrors_cup_entry_and_bracket():
    _, comps, quals = _shipped()
    cup = comps["fa-cup"]
    f = cup["format"][0]
    assert f["from"] == "1888-89" and f["entry"]["qualifyingRounds"] == 4 and f["entry"]["properClubs"] == 32
    prev = next(e for e in f["entry"]["exempt"] if e["who"] == "previous-run")
    assert prev["count"] == 16 and prev["round"] == "2"
    early, late = cup["stages"]
    assert early["tie"] == ["REPLAY:SWAP", "COIN_TOSS"] and late["tie"] == ["REPLAY:SAME", "COIN_TOSS"]
    assert late["venue"] == "neutral" and late["rounds"] == "SF-F"
    q = next(q for q in quals if q["to"] == "fa-cup")
    assert {e["source"] for e in q["edges"]} == {"HOLDER", "STAGE", "LEAGUE_PLACE"}


def test_england_data_validates_in_a_core_only_tree(pack):
    """the Second Division record moved into core (number kept through `moved`), so core alone resolves the pyramid"""
    assert "football-league-second" in (pack / "core" / "competitions.json").read_text(encoding="utf-8")
    assert errors(pack) == ""


def test_shipped_cup_tie_blocks_keep_1888_1926_on_the_legacy_path():
    """C2-11: the FA Cup and Scottish Cup `ties` blocks start after 1926-27 (seeded old careers stay identical)."""
    comps = {c["id"]: c for c in json.loads((ROOT / "core" / "competitions.json").read_text(encoding="utf-8"))}
    for cid in ("fa-cup", "scottish-cup"):
        ties = comps[cid]["ties"]
        assert ties and min(validate.season_start(t["from"]) for t in ties) > 1926


def test_malformed_tie_blocks_are_rejected(pack):
    cup = copy.deepcopy(FA_CUP_BLOCKS)
    cup["ties"] = [{"from": "1965-66", "tie": ["AGGREGATE"]},                      # one leg
                   {"from": "1965-66", "rounds": "Semi", "legs": 2, "tie": ["EXTRA_TIME"]},
                   {"from": "1965-66", "awayGoalsFrom": "1965-66", "legs": 2, "tie": ["PLAYOFF_NEUTRAL"]},
                   {"from": "1965-66", "tie": ["PENALTY"]},
                   {"from": "1965-66", "legs": 2, "tie": ["AGGREGATE", "AWAY_GOALS"], "awayGoalsFrom": "1965-66",
                    "rounds": "SF", "confidence": "medium", "sources": ["x"]}]
    write(pack, cup=cup)
    out = errors(pack)
    assert "ties[0].tie: `AGGREGATE` needs `legs: 2`" in out
    assert "`Semi` is not a round" in out
    assert "`awayGoalsFrom` without `AWAY_GOALS`" in out
    assert "ties[3].tie" in out and "PENALTY" in out
    assert "ties[4]" not in out


def test_shipped_fa_cup_structure_keeps_1888_1926_on_the_legacy_path():
    """C2-11: the FA Cup `structure` block (League clubs exempt by level) starts after 1926-27."""
    comps = {c["id"]: c for c in json.loads((ROOT / "core" / "competitions.json").read_text(encoding="utf-8"))}
    blocks = comps["fa-cup"]["structure"]
    assert blocks and min(validate.season_start(b["from"]) for b in blocks) > 1926
    rounds = {e.get("level"): e["round"] for e in blocks[0]["exemptRound"] if "level" in e}
    assert rounds[1] == "3" and rounds[2] == "3" and rounds[3] == "1"


def test_malformed_structure_blocks_are_rejected(pack):
    cup = copy.deepcopy(FA_CUP_BLOCKS)
    cup["structure"] = [{"from": "1965-66", "stages": [{"rounds": "Q1-Q4", "draw": "lucky"}]},
                        {"from": "1965-66", "exemptRound": [{"round": "Third", "level": 1}]},
                        {"from": "1965-66", "exemptRound": [{"round": "3", "level": 1, "who": "holder"}]},
                        {"from": "1965-66", "exemptRound": [{"round": "3"}]},
                        {"from": "1965-66", "optIn": {"levels": [1], "decline": 5, "colour": "red"}},
                        {"from": "1965-66", "qualifyingRounds": 4, "stages": [{"rounds": "1-F", "draw": "regional"}],
                         "exemptRound": [{"level": 1, "round": "3"}, {"who": "holder", "round": "3"}],
                         "optIn": {"levels": [1], "decline": 5}, "confidence": "placeholder"}]
    write(pack, cup=cup)
    out = errors(pack)
    assert "structure[0].stages[0].draw" in out and "lucky" in out
    assert "`Third` is not a round" in out
    assert "structure[2].exemptRound[0]: an `exemptRound` rule names exactly one" in out
    assert "structure[3].exemptRound[0]: an `exemptRound` rule names exactly one" in out
    assert "structure[4].optIn" in out and "colour" in out
    assert "structure[5]" not in out


def test_last_link_kinds_validate_and_malformed_ones_are_rejected(pack):
    """C2-14: promocion, round, closed and averages links validate; one missing its fields is caught."""
    p = copy.deepcopy(PYRAMID)
    p["links"] = [
        {"from": "1921-22", "until": "1930-31", "upper": 1, "lower": 3,
         "up": [{"kind": "promocion", "upperPlaces": [13, 14], "lowerPlaces": [2], "legs": 2}],
         "down": [{"kind": "averages", "seasons": 3, "minSeasons": 1, "count": 2}]},
        {"from": "1931-32", "until": "1940-41", "upper": 1, "lower": 3,
         "up": [{"kind": "round", "qualify": 2, "groupSize": 5, "legs": 2, "count": 2}]},
        {"from": "1941-42", "until": "1941-42", "upper": 1, "lower": 3,
         "up": [{"kind": "closed"}], "down": [{"kind": "closed"}]}]
    write(pack, pyramid=p)
    assert errors(pack) == ""
    del p["links"][0]["up"][0]["lowerPlaces"]
    del p["links"][1]["up"][0]["groupSize"]
    del p["links"][0]["down"][0]["seasons"]
    write(pack, pyramid=p)
    out = errors(pack)
    assert "a `promocion` move needs `lowerPlaces`" in out
    assert "a `round` move needs `groupSize`" in out
    assert "a `averages` move needs `seasons`" in out


def test_groups_structure_stage_validates_and_malformed_ones_are_rejected(pack):
    """C2-12: a `groups` stage (the Scottish League Cup sections) with `then`; missing fields and bad rounds caught."""
    cup = copy.deepcopy(FA_CUP_BLOCKS)
    good = {"rounds": "G", "kind": "groups", "draw": "level", "groupSize": 4, "legs": 2, "maxMatches": 6,
            "qualify": 1, "points": [2, 1, 0], "order": ["POINTS", "GOAL_AVERAGE"], "then": "QF"}
    cup["structure"] = [{"from": "1965-66", "stages": [good, {"rounds": "1-F", "draw": "open"}],
                         "confidence": "placeholder"},
                        {"from": "1965-66", "stages": [{"rounds": "G", "kind": "groups", "draw": "open"}]},
                        {"from": "1965-66", "stages": [dict(good, then="G")]},
                        {"from": "1965-66", "stages": [{"rounds": "G", "draw": "open"}]}]
    write(pack, cup=cup)
    out = errors(pack)
    assert "structure[0]" not in out
    assert "structure[1].stages[0]: a `groups` stage needs `groupSize`" in out
    assert "structure[1].stages[0]: a `groups` stage needs `qualify`" in out
    assert "structure[2].stages[0].then" in out
    assert "structure[3].stages[0].rounds" in out


def test_depth_blocks_validate_and_malformed_ones_are_rejected(pack):
    """C2-16 (COMPETITIONS_V2 §3): a league's dated simulation depth (full, quick, digest) on a competition record."""
    cup = copy.deepcopy(FA_CUP_BLOCKS)
    cup["depth"] = [{"from": "1888-89", "depth": "full", "confidence": "placeholder"}]
    write(pack, cup=cup)
    assert errors(pack) == ""
    cup["depth"] = [{"from": "1888-89", "depth": "digest"}, {"from": "1890-91", "until": "1889-90", "depth": "deep"}]
    write(pack, cup=cup)
    out = errors(pack)
    assert "depth[0]" not in out
    assert "depth[1].until" in out and "is before `1890-91`" in out
    assert "depth[1].depth" in out


def test_foreign_manifest_depth_is_checked(tmp_path):
    """C2-16: the same dated depth blocks on a foreign/leagues.json entry."""
    import types
    path = tmp_path / "foreign" / "leagues.json"
    path.parent.mkdir()
    entry = {"id": "x-league", "country": "uruguay", "resource": "foreign/x.csv", "firstYear": 1900,
             "depth": [{"from": "1900", "depth": "digest"}, {"from": "1910", "depth": "sideways"},
                       {"from": "1920", "depth": "quick", "mode": "x"}]}
    path.write_text(json.dumps([entry]), encoding="utf-8")
    rep = validate.Report()
    validate.check_foreign_manifest(path, types.SimpleNamespace(ids={}), rep)
    out = "\n".join(rep.errors)
    assert "depth[0]" not in out
    assert "depth[1]" in out and "needs `from`" in out
    assert "depth[2]" in out and "unknown fields ['mode']" in out
    assert "unknown field `depth`" not in out


def test_shipped_foreign_manifest_keeps_argentina_a_digest():
    """C2-16: Argentina's manifest entry is a digest from 1893 (the ForeignLeaguesTests pins do not move)."""
    entries = json.loads((ROOT.parent / "foreign" / "leagues.json").read_text(encoding="utf-8"))
    arg = next(e for e in entries if e["id"] == "argentine-primera-division")
    assert [b["depth"] for b in arg["depth"]] == ["digest"]


def test_group_winner_and_group_stage_words(pack):
    """ARG67-05a: a STAGE edge reads `GW` (the group winners of a groups stage) and an INVITATION edge names its
    group by `G<letter>`; other stage words stay refused."""
    q = copy.deepcopy(QUALIFICATION)
    q["edges"] = [{"source": "STAGE", "stage": "GW", "competition": "football-league", "count": 4},
                  {"source": "INVITATION", "stage": "GA", "clubs": ["kilmarnock"]}]
    write(pack, qualification=q)
    assert errors(pack) == ""
    q["edges"] = [{"source": "STAGE", "stage": "GWX", "competition": "football-league"},
                  {"source": "INVITATION", "stage": "Ga", "clubs": ["kilmarnock"]}]
    write(pack, qualification=q)
    assert errors(pack).count("is not a stage") == 2
