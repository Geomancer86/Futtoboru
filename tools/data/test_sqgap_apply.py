"""SQGAP-APPLY: the RB3-SQGAP2/3/4 research men in the built 1965-66 pack (fill_sq6566_squads via brit16_to_proposed --sqgap)."""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import brit16_to_proposed as b2p  # noqa: E402

PACK = HERE.parents[1] / "futtoboru-core" / "src" / "main" / "resources" / "gamedata" / "season-1965-66"
SQGAP_CLUBS = ("ipswich-town", "chester", "southport-central", "barrow", "bradford-park-avenue", "stockport-county", "aldershot",
               "hartlepools-united", "barnsley", "rochdale", "wrexham", "burslem-port-vale", "chesterfield-fc", "halifax-town",
               "newport-county", "notts-county", "doncaster-rovers", "bradford-city", "crewe-alexandra", "darlington",
               "lincoln-city", "luton-town", "torquay-united", "colchester-united", "tranmere-rovers")


def _pack():
    sq = {r["club"]: r for r in json.loads((PACK / "seasons" / "1965-66" / "squads.json").read_text(encoding="utf-8"))}
    pp = {p["id"]: p for p in json.loads((PACK / "people.json").read_text(encoding="utf-8"))}
    return sq, pp


def _clubs_of(sq, pid):
    return [c for c, r in sq.items() if pid in r["players"]]


def test_george_kerr_is_at_barnsley_not_bury():
    sq, pp = _pack()
    assert _clubs_of(sq, "george-kerr-1943") == ["barnsley"]
    assert "Barnsley" in pp["george-kerr-1943"]["notes"]


def test_ipswich_holds_its_new_men():
    sq, pp = _pack()
    for pid in ("joe-davin-1942", "trevor-smith-1946", "ron-bolton-1938", "colin-harper-1946", "frank-treacy-1939", "mick-mills-1949"):
        assert pid in sq["ipswich-town"]["players"], pid
    assert sum(1 for m in sq["ipswich-town"]["players"] if not pp[m].get("generated")) == 20
    assert "Dave Bevis" in sq["ipswich-town"]["notes"]  # overflow: the squad is full of real men


def test_a_namesake_folds_into_the_staged_record():
    """Peter Hauser (SQGAP3 namesake_of the staged manager placeholder; the SQGAP4 row that supersedes it leaves it blank)."""
    sq, pp = _pack()
    assert _clubs_of(sq, "peter-hauser-1913") == ["chester"]
    assert pp["peter-hauser-1913"]["born"] == "1934-04-20"
    assert not any(i.startswith("peter-hauser-") and i != "peter-hauser-1913" for i in pp)
    row = next(p for c in b2p.build_sqgap()["clubs"] if c["club"] == "chester" for p in c["players"] if p["printed"] == "Peter Hauser")
    assert row["namesake_of"] == ["peter-hauser-1913"] and row["person_id"] == "peter-hauser-1913"


def test_a_man_at_two_clubs_is_one_person_at_his_start_club():
    sq, _ = _pack()
    assert _clubs_of(sq, "alan-fox-1936") == ["hartlepools-united"]
    assert _clubs_of(sq, "graham-beighton-1939") == ["wrexham"]
    assert _clubs_of(sq, "albert-broadbent-1934") == ["doncaster-rovers"]

def test_john_nicholson_is_at_doncaster_with_his_move_noted():
    """SQGAP-APPLY-B (PM): Port Vale -> Doncaster in Sept 1965; Port Vale is full of more-used men, so Doncaster from the start."""
    sq, pp = _pack()
    assert _clubs_of(sq, "john-nicholson-1936") == ["doncaster-rovers"]
    assert "Port Vale" in pp["john-nicholson-1936"]["notes"] and "Sept 1965" in pp["john-nicholson-1936"]["notes"]
    assert "John Nicholson" not in sq["burslem-port-vale"].get("notes", "")
    assert not [i for i in pp if i.startswith("john-nicholson-1936-")]


def test_bobby_ross_is_one_man_at_brentford():
    sq, pp = _pack()
    assert _clubs_of(sq, "bobby-ross-1942") == ["brentford"]
    assert "shrewsbury-town" in pp["bobby-ross-1942"]["notes"]
    assert not [i for i in pp if i.startswith("bobby-ross-1942-")]


def test_dumbarton_gains_its_real_men():
    """SQGAP5: the 1965-66 Dumbarton season table (3 real men before; 20 after, Joe Bryers overflow)."""
    sq, pp = _pack()
    real = [m for m in sq["dumbarton"]["players"] if not pp[m].get("generated")]
    assert len(real) == 20
    for pid in ("maurice-dunne-1947", "andy-mcbeth-1943", "jim-lynas-1942", "billy-muir-1934"):
        assert pid in real, pid
    johnstone = next(pp[m] for m in real if pp[m]["lastName"] == "Johnstone")
    assert johnstone["confidence"] == "placeholder"  # the Wikidata 1953 birth is not used
    assert "Joe Bryers" in sq["dumbarton"]["notes"]


def test_no_man_stands_in_two_squads():
    """By id, and by name plus full birth date (Kerrigan, Cousin, Ron Barnes, Mark Lazarus: one record, one squad)."""
    sq, pp = _pack()
    seen, by_man = {}, {}
    for c, r in sq.items():
        for m in r["players"]:
            assert m not in seen, (m, seen.get(m), c)
            seen[m] = c
            p = pp.get(m)  # a core-pack man (Celtic) is not in the season pack's people
            if p is None or p.get("generated") or p.get("confidence") == "placeholder":
                continue
            key = (p["firstName"], p["lastName"], p["born"])
            assert key not in by_man, (key, by_man.get(key), (c, m))
            by_man[key] = (c, m)
    assert _clubs_of(sq, "don-kerrigan-1941") == ["heart-of-midlothian"]
    assert _clubs_of(sq, "alan-cousin-1938") == ["hibernian"]
    assert _clubs_of(sq, "mark-lazarus-1938") == ["brentford"]
    assert _clubs_of(sq, "ron-barnes-1936-2") == ["torquay-united"]  # Peterborough in his note, no second record


def test_squads_stay_within_the_cap():
    sq, _ = _pack()
    cap = json.loads((PACK / "pack.json").read_text(encoding="utf-8"))["squadTarget"]
    for c in SQGAP_CLUBS:
        assert len(sq[c]["players"]) == cap, c


def test_supersede_keeps_one_row_per_club_and_name():
    rows = b2p._sqgap_rows()
    keys = [(r["club"], r["name"]) for r in rows]
    assert len(keys) == len(set(keys))
    assert sum(1 for r in rows if r["lane"] == "RB3-SQGAP4" and r.get("supersedes_lane")) == 56
