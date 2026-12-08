"""FIX-GABRIEL (D31): one man must not stand twice in a 1965 / 1965-66 squad under a nickname pair (Jim/Jimmy Gabriel).

A squad that holds two records with the same surname and first names that are the same name or a nickname pair
(NICKNAME_GROUPS below) is flagged, UNLESS both records carry SOURCED birth dates that differ (different men: a full
YYYY-MM-DD birth on a record that is neither `generated` nor `placeholder`), or the pair is listed in
`squad_namesakes_allow.json` with its sources (real namesakes: brothers, father and son; or a `pending` row for a pair no source ties or separates). A true duplicate is fixed like
Gabriel: merge into one record (dedupe row + alias, number kept), refill the freed slot with a generated filler of the
club's band (fill_sq6566_squads.TWINS), never silenced here.

Two GENERATED fillers with one name also fail (FIX-GEN-ALIAS): the generators draw clear of their squad (name_pool.draw_clear),
there is no allowlist for generated men. Redraw the second man (fill_arg65 / a pack rebuild), never allowlist him.

    python tools/data/test_squad_namesakes.py     # lists every flagged pair per pack
"""
import json
import re
import sys
import unicodedata
from pathlib import Path

HERE = Path(__file__).resolve().parent
GAMEDATA = HERE.parents[1] / "futtoboru-core" / "src" / "main" / "resources" / "gamedata"
PACKS = {"season-1965": "1965", "season-1965-66": "1965-66"}
ALLOW = HERE / "squad_namesakes_allow.json"

# Each row is ONE name: any two first names inside a row are "the same name" for this guard. Spanish forms in the
# last rows (Argentina 1965). Extend a row, never split one.
NICKNAME_GROUPS = [
    ("jim", "jimmy", "jimmie", "james", "jamie"), ("bill", "billy", "willie", "willy", "william", "will"),
    ("bob", "bobby", "robert", "rob", "robbie"), ("tom", "tommy", "thomas"), ("jack", "john", "johnny", "johnnie", "jock"),
    ("alex", "alec", "alexander", "sandy"), ("dave", "davie", "david", "davy"), ("sam", "sammy", "samuel"),
    ("pat", "paddy", "patrick"), ("joe", "joey", "joseph"), ("charlie", "charles", "charley", "chas"),
    ("archie", "archibald"), ("andy", "andrew", "drew"), ("ian", "iain"), ("hugh", "hughie", "hughy"),
    ("eddie", "eddy", "edward", "ted", "teddy", "ed"), ("harry", "henry", "hal"), ("alf", "alfie", "alfred"),
    ("fred", "freddie", "freddy", "frederick"), ("mick", "mickey", "mike", "michael", "micky"),
    ("ron", "ronnie", "ronald"), ("don", "donnie", "donald"), ("dick", "richard", "rick", "ricky", "dickie"),
    ("steve", "stevie", "stephen", "steven"), ("tony", "anthony"), ("ken", "kenny", "kenneth"),
    ("len", "lenny", "leonard", "leo"), ("les", "leslie", "lesley"), ("peter", "pete"), ("phil", "philip", "phillip"),
    ("ray", "raymond"), ("reg", "reggie", "reginald"), ("stan", "stanley"), ("terry", "terence"), ("wally", "walter", "walt"),
    ("danny", "daniel", "dan"), ("gerry", "gerard", "gerald", "jerry"), ("jimmy", "jim"), ("matt", "matthew"),
    ("nick", "nicholas", "nicky"), ("ben", "benny", "benjamin"), ("chris", "christopher"), ("george", "geordie"),
    ("jose", "pepe", "jose"), ("pancho", "francisco", "paco", "frank", "francis"), ("tito", "alberto"), ("beto", "alberto", "roberto"),
    ("juan", "juancho", "jhon"), ("luis", "lucho"), ("carlos", "carlitos", "charly"), ("miguel", "michel"), ("pedro", "pablo"),
    ("manuel", "manolo"), ("antonio", "toni", "toto"), ("alfredo", "fredy"), ("ricardo", "richard"), ("eduardo", "lalo"),
    ("hector", "hect"), ("oscar", "oskar"), ("jorge", "george"),
]
# jose/pedro/pablo style pairs above that are different men by name (pedro != pablo) are NOT a group: dropped below.
NICKNAME_GROUPS = [g for g in NICKNAME_GROUPS if g[:2] not in (("pedro", "pablo"), ("jorge", "george"), ("ricardo", "richard"),
                                                               ("tito", "alberto"), ("beto", "alberto"), ("jimmy", "jim"))]
_FULL = re.compile(r"^\d{4}-\d{2}-\d{2}$")


def _plain(s: str) -> str:
    s = unicodedata.normalize("NFKD", s or "").encode("ascii", "ignore").decode().lower()
    return re.sub(r"[^a-z ]", "", s).strip()


def _group_of():
    parent = {}

    def find(x):
        parent.setdefault(x, x)
        while parent[x] != x:
            parent[x] = parent[parent[x]]
            x = parent[x]
        return x
    for g in NICKNAME_GROUPS:
        for n in g[1:]:
            parent[find(n)] = find(g[0])
    return find


_find = _group_of()


def same_first(a: str, b: str) -> bool:
    a, b = _plain(a).split(" ")[0] if _plain(a) else "", _plain(b).split(" ")[0] if _plain(b) else ""
    return bool(a) and (a == b or _find(a) == _find(b))


def sourced_birth(p: dict):
    """The full birth date of a record that is a real, sourced date (not a generated or placeholder one), else None."""
    if p.get("generated") is True or p.get("confidence") in ("placeholder", "generated"):
        return None
    return p["born"] if _FULL.match(str(p.get("born"))) else None


def allowed(allow: list, a: str, b: str) -> bool:
    return any({a, b} == set(x["ids"]) for x in allow)


def flagged(people: dict, squads: list, allow: list, generated_pairs: bool = False) -> list:
    """[(club, id_a, id_b)] of every namesake pair of every squad, minus the sourced-different-births and the allowlist."""
    out = []
    for row in squads:
        by_last = {}
        for m in row["players"]:
            p = people.get(m)
            if p:
                by_last.setdefault(_plain(p["lastName"]), []).append(m)
        for ms in by_last.values():
            for i, a in enumerate(ms):
                for b in ms[i + 1:]:
                    pa, pb = people[a], people[b]
                    if not same_first(pa["firstName"], pb["firstName"]):
                        continue
                    ba, bb = sourced_birth(pa), sourced_birth(pb)
                    if ba and bb and ba != bb:
                        continue
                    if allowed(allow, a, b):
                        continue
                    if (pa.get("generated") is True and pb.get("generated") is True) != generated_pairs:
                        continue  # two invented fillers with one drawn name: different men, listed apart
                    out.append((row["club"], a, b))
    return out


def load_pack(pack: str):
    d = GAMEDATA / pack
    people = {p["id"]: p for p in json.loads((d / "people.json").read_text(encoding="utf-8"))}
    core = GAMEDATA / "core" / "people.json"
    if core.exists():
        for p in json.loads(core.read_text(encoding="utf-8")):
            people.setdefault(p["id"], p)
    squads = []
    for sd in sorted((d / "seasons").glob("*/squads.json")):
        squads += json.loads(sd.read_text(encoding="utf-8"))
    return people, squads


def _allow() -> list:
    """Allowlisted pairs: `pairs` (real namesakes) and `pending` (unresolved: no source ties or separates them; visible, not merged)."""
    if not ALLOW.exists():
        return []
    d = json.loads(ALLOW.read_text(encoding="utf-8"))
    return list(d.get("pairs", [])) + list(d.get("pending", []))


def test_no_generated_namesakes_in_a_squad():
    """FIX-GEN-ALIAS: no allowlist applies to two generated men."""
    bad = {}
    for pack in PACKS:
        people, squads = load_pack(pack)
        bad[pack] = flagged(people, squads, [], True)
    assert not any(bad.values()), "two generated fillers with one name (redraw the second): " + json.dumps(bad)


def test_allowlist_pairs_carry_sources():
    for x in _allow():
        assert len(x["ids"]) == 2 and x["sources"] and x["why"], x


def test_no_namesake_twice_in_a_squad():
    allow = _allow()
    bad = {}
    for pack in PACKS:
        people, squads = load_pack(pack)
        bad[pack] = flagged(people, squads, allow)
    assert not any(bad.values()), "one man twice (nickname pair, no differing sourced births, not allowlisted): " + json.dumps(bad)


def test_same_first_covers_the_nickname_pairs():
    assert same_first("Jim", "Jimmy") and same_first("Bill", "Willie") and same_first("Pepe", "José") and same_first("Pancho", "Francisco")
    assert same_first("Alec", "Alexander") and same_first("Mick", "Michael") and same_first("Ian", "Iain")
    assert not same_first("Jim", "John") and not same_first("Pedro", "Pablo")


def test_draw_clear_never_returns_a_held_name():
    import random
    sys.path.insert(0, str(HERE))
    import name_pool
    pool = name_pool.load("england")
    for seed in range(40):
        rng = random.Random(seed)
        first, last = name_pool.draw(pool, 1942, random.Random(seed))
        held = [(first, last)]
        got = name_pool.draw_clear(pool, 1942, rng, held, "t")
        assert not name_pool.same_name(got, held[0])
        again = name_pool.draw_clear(pool, 1942, random.Random(seed), held, "t")
        assert got == again  # deterministic


def test_flagged_rules():
    def p(i, f, born, conf="unverified", **kw):
        return {"id": i, "firstName": f, "lastName": "Gabriel", "born": born, "confidence": conf, **kw}
    ppl = {x["id"]: x for x in (p("a", "Jim", "1940-10-10"), p("b", "Jimmy", "1865", "unverified"), p("c", "Jimmy", "1942-01-01"),
                                p("d", "Jim", "1940-10-10", "placeholder"), p("e", "Tom", "1940-10-10"))}
    sq = lambda *ids: [{"club": "x", "players": list(ids)}]  # noqa: E731
    assert flagged(ppl, sq("a", "b"), []) == [("x", "a", "b")]        # one birth is a line-up year only
    assert flagged(ppl, sq("a", "c"), []) == []                        # two sourced births that differ: two men
    assert flagged(ppl, sq("a", "d"), []) == [("x", "a", "d")]         # a placeholder birth proves nothing
    assert flagged(ppl, sq("a", "e"), []) == []                        # different names
    assert flagged(ppl, sq("a", "b"), [{"ids": ["b", "a"]}]) == []    # allowlisted real namesakes
    ppl["g"], ppl["h"] = p("g", "Jim", "1940", "placeholder", generated=True), p("h", "Jimmy", "1942", "placeholder", generated=True)
    assert flagged(ppl, sq("g", "h"), []) == [] and flagged(ppl, sq("g", "h"), [], True) == [("x", "g", "h")]  # two fillers: listed apart


if __name__ == "__main__":
    for pack in PACKS:
        pe, sq = load_pack(pack)
        for club, a, b in flagged(pe, sq, _allow()) + [("[generated pair]",) + t[1:] for t in flagged(pe, sq, _allow(), True)]:
            print(pack, club, a, pe[a]["born"], pe[a]["confidence"], "|", b, pe[b]["born"], pe[b]["confidence"])
    sys.exit(0)
