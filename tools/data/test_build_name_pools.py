"""RG-1a (D75, REGENS.md §6.1): tools/data/build_name_pools.py, name pools per country and birth decade.
Run: python -m pytest tools/data/test_build_name_pools.py"""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import build_name_pools as bnp  # noqa: E402
import validate  # noqa: E402

COUNTRIES = {"england", "scotland", "argentina"}


def man(pid, first, last, born, country, **extra):
    return {"id": pid, "firstName": first, "lastName": last, "born": born, "country": country, **extra}


def test_frequencies_and_decade_bucketing():
    packs = [man("a", "John", "Smith", "1863-01-02", "scotland"), man("b", "John", "Brown", "1869", "scotland"),
             man("c", "James", "Smith", "1871", "scotland")]
    pool = bnp.build(packs, [], COUNTRIES, min_people=1, min_bucket=0)["scotland"]
    d = {r["decade"]: r for r in pool["decades"]}
    assert sorted(d) == [1860, 1870]
    assert d[1860]["firstNames"] == {"John": 2}
    assert d[1860]["lastNames"] == {"Brown": 1, "Smith": 1}
    assert d[1860]["people"] == 2 and d[1860]["origin"] == "packs"
    assert d[1870]["firstNames"] == {"James": 1}
    # most common first
    assert list(bnp.build(packs + [man("d", "Ann", "Smith", "1860", "scotland")], [], COUNTRIES, 1, 0)
                ["scotland"]["decades"][0]["lastNames"]) == ["Smith", "Brown"]


def test_placeholder_birth_never_enters_a_decade():
    """FIX-POOL-1865: staging's 1865 "no birth printed" year says nothing about the man."""
    people = [man("a", "Ronald", "Rios", "1865", "argentina", confidence="placeholder"),
              man("b", "Pedro", "Diaz", "1865-01-01", "argentina", confidence="placeholder"),
              man("c", "Tom", "Hogg", "1865", "argentina"),  # a sourced 1865 birth still counts
              man("e", "Will", "Hogg", "1866", "argentina", confidence="placeholder")]  # a real year, stale flag
    pool = bnp.build([], people, COUNTRIES, min_people=1, min_bucket=0)["argentina"]
    assert pool["decades"][0]["firstNames"] == {"Tom": 1, "Will": 1}


def test_generated_initials_and_unknown_skipped():
    packs = [man("a", "Evan", "Smith", "1861", "england", generated=True),
             man("b", "J.", "Jones", "1861", "england"), man("c", "(unknown)", "Hall", "1861", "england"),
             man("d", "William Edward", "Hall", "1861", "england"), man("e", "Tom", "Ward", "", "england"),
             man("f", "Fred", "Lee", "1862", "england", notes="Generated filler")]
    pool = bnp.build(packs, [], COUNTRIES, min_people=1, min_bucket=0)["england"]
    assert pool["decades"] == [{"decade": 1860, "origin": "packs", "people": 1,
                                "firstNames": {"William": 1}, "lastNames": {"Hall": 1}}]


def test_staging_fills_missing_and_thin_decades_marked():
    packs = [man("a", "Thomas", "Hogg", "1865", "argentina")]
    staging = [man("a", "Thomas", "Hogg", "1865", "argentina"),  # staging copy of a pack man: not counted twice
               man("s1", "Juan", "Diaz", "1868", "argentina"), man("s2", "Jose", "Perez", "1931", "argentina")]
    pool = bnp.build(packs, staging, COUNTRIES, min_people=1, min_bucket=1)["argentina"]
    d = {r["decade"]: r for r in pool["decades"]}
    assert d[1860]["origin"] == "packs" and d[1860]["firstNames"] == {"Thomas": 1}
    assert d[1930]["origin"] == "staging" and d[1930]["firstNames"] == {"Jose": 1}
    thin = bnp.build(packs, staging, COUNTRIES, min_people=1, min_bucket=5)["argentina"]
    t = {r["decade"]: r for r in thin["decades"]}
    assert t[1860]["origin"] == "packs+staging" and t[1860]["firstNames"] == {"Juan": 1, "Thomas": 1}


def test_min_people_and_unknown_country_dropped():
    packs = [man("a", "John", "Smith", "1860", "scotland"), man("b", "Hans", "Muller", "1860", "germany")]
    pools = bnp.build(packs, [], COUNTRIES, min_people=2, min_bucket=0)
    assert pools == {}
    assert set(bnp.build(packs, [], COUNTRIES, min_people=1, min_bucket=0)) == {"scotland"}


def test_barred_names_any_country_case_insensitive():
    packs = [man("a", "John", "Smith", "1860", "scotland"), man("b", "James", "Brown", "1861", "scotland"),
             man("c", "james", "smith", "1990", "england"),  # reachable in Scotland's pools: barred there
             man("d", "Pedro", "Smith", "1990", "argentina"),  # Pedro is not in Scotland's first names
             man("e", "John", "Smith", "1870", "england", generated=True)]  # a filler is not a sourced man
    pool = bnp.build(packs, [], COUNTRIES, min_people=1, min_bucket=0)["scotland"]
    assert [b.casefold() for b in pool["barred"]] == ["james brown", "james smith", "john smith"]
    assert pool["barRule"] == bnp.BAR_RULE


def test_extras_fold_into_listed_decades_weight_one_never_barred():
    """RG-1b: a hand-made era pool (tools/data/name_pools) adds weight 1 per name to its country's listed decades."""
    packs = [man("a", "Juan", "Diaz", "1935", "argentina"), man("b", "Thomas", "Hogg", "1865", "argentina")]
    extra = {"country": "argentina", "birthDecades": [1930, 1950], "firstNames": ["Juan Carlos", "Juan", "J."],
             "lastNames": ["Diaz", "Bianchi"]}
    other = {"country": "scotland", "birthDecades": [1930], "firstNames": ["Ian"], "lastNames": ["Ross"]}
    pool = bnp.build(packs, [], COUNTRIES, min_people=1, min_bucket=0, extras=[extra, other])["argentina"]
    d = {r["decade"]: r for r in pool["decades"]}
    assert d[1930]["origin"] == "packs+staging" and d[1930]["people"] == 1
    assert d[1930]["firstNames"] == {"Juan": 2, "Juan Carlos": 1}  # an initial is never a name
    assert d[1930]["lastNames"] == {"Diaz": 2, "Bianchi": 1}
    assert d[1950] == {"decade": 1950, "origin": "staging", "people": 0, "firstNames": {"Juan": 1, "Juan Carlos": 1},
                       "lastNames": {"Bianchi": 1, "Diaz": 1}}
    assert d[1860]["origin"] == "packs" and "Juan Carlos" not in d[1860]["firstNames"]
    assert [b.casefold() for b in pool["barred"]] == ["juan diaz", "thomas hogg"]


def test_shipped_argentine_extra_is_folded():
    """argentina_1960s.json reaches the shipped pool: one source of names for the game and the fillers."""
    extra = json.loads((bnp.EXTRA / "argentina_1960s.json").read_text(encoding="utf-8"))
    arg = json.loads((bnp.GAMEDATA / "core" / "names" / "argentina.json").read_text(encoding="utf-8"))[0]
    d = {r["decade"]: r for r in arg["decades"]}
    for dec in extra["birthDecades"]:
        assert set(extra["firstNames"]) <= set(d[dec]["firstNames"])
        assert set(extra["lastNames"]) <= set(d[dec]["lastNames"])


def write_tree(root: Path, people: dict, staging: list):
    gd = root / "gamedata"
    (gd / "core").mkdir(parents=True)
    (gd / "index.txt").write_text("# packs\n" + "\n".join(people) + "\n", encoding="utf-8")
    (gd / "core" / "countries.json").write_text(json.dumps([{"id": c} for c in sorted(COUNTRIES)]), encoding="utf-8")
    (gd / "core" / "pack.json").write_text(json.dumps({"id": "core", "files": ["countries.json", "names.json",
                                                                              "people.json"]}), encoding="utf-8")
    for pack, men in people.items():
        (gd / pack).mkdir(exist_ok=True)
        (gd / pack / "people.json").write_text(json.dumps(men), encoding="utf-8")
    st = root / "staging.json"
    st.write_text(json.dumps(staging), encoding="utf-8")
    return gd, st


def test_run_is_deterministic_and_lists_files(tmp_path):
    people = {"core": [man(f"s{i}", n, "Smith", "1860", "scotland") for i, n in enumerate(["John", "Ian", "Bob"])],
              "season-1891": [man("ar", "Thomas", "Hogg", "1865", "argentina")]}
    staging = [man(f"g{i}", "Juan", f"Diaz{chr(97 + i)}", "1950", "argentina") for i in range(3)]
    gd, st = write_tree(tmp_path, people, staging)
    bnp.MIN_PEOPLE, keep = 1, bnp.MIN_PEOPLE
    try:
        first = bnp.run(gd, st, extra=tmp_path / "no-extras")
        names = gd / "core" / "names"
        snapshot = {p.name: p.read_bytes() for p in names.iterdir()}
        assert sorted(snapshot) == ["argentina.json", "scotland.json"]
        assert bnp.run(gd, st, check=True, extra=tmp_path / "no-extras") == []
        assert bnp.run(gd, st, extra=tmp_path / "no-extras") == []
        assert {p.name: p.read_bytes() for p in names.iterdir()} == snapshot
        manifest = json.loads((gd / "core" / "pack.json").read_text(encoding="utf-8"))
        assert manifest["files"] == ["countries.json", "names.json", "names/argentina.json", "names/scotland.json",
                                     "people.json"]
        assert len(first) == 3
        rec = json.loads(snapshot["scotland.json"])
        assert len(rec) == 1 and rec[0]["country"] == "scotland"
        # a stale country file goes, and --check reports it
        (names / "wales.json").write_text("[]", encoding="utf-8")
        assert bnp.run(gd, st, check=True, extra=tmp_path / "no-extras") == [names / "wales.json"]
        bnp.run(gd, st, extra=tmp_path / "no-extras")
        assert not (names / "wales.json").exists()
    finally:
        bnp.MIN_PEOPLE = keep


def test_shipped_pools_are_current_and_valid():
    """The committed files equal a fresh build, and each passes the name_pool spec."""
    assert bnp.run(check=True) == []
    names = bnp.GAMEDATA / "core" / "names"
    for c in ("argentina", "scotland", "england"):
        data = json.loads((names / f"{c}.json").read_text(encoding="utf-8"))
        rep = validate.Report()
        validate.check_record(data[0], "name_pool", c, rep, [])
        assert not rep.errors, rep.errors
        assert data[0]["decades"] and data[0]["barred"]
    arg = json.loads((names / "argentina.json").read_text(encoding="utf-8"))[0]
    assert any(d["origin"].startswith("packs") for d in arg["decades"])  # the 1891/1893 packs


def test_female_rows_source_each_decade_and_fill_from_the_nearest_as_placeholder():
    """SUCC-12 (D83 Q-1, D30): 1850s-1960s rows, a source on each, an unlisted decade borrows the nearest."""
    table = {"countries": ["x"], "source": "ONS", "decades": {"1900": ["Mary", "Alice"], "1930": ["Joan", "Jean"]}}
    rows = bnp.female_rows(table)
    assert [r["decade"] for r in rows] == list(range(1850, 1970, 10))
    by = {r["decade"]: r for r in rows}
    assert by[1900]["confidence"] == "placeholder" and by[1900]["source"] == bnp.FEMALE_SOURCE
    assert "ONS" not in by[1900]["source"] and by[1900]["firstNames"] == {"Mary": 2, "Alice": 1}
    assert by[1850]["confidence"] == "placeholder" and "1900s list stands in" in by[1850]["source"]
    assert by[1910]["firstNames"] == {"Mary": 2, "Alice": 1}  # nearer 1900 than 1930
    assert by[1920]["firstNames"] == {"Joan": 2, "Jean": 1}
    stand_in = bnp.female_rows({"source": "placeholder: x", "decades": {"1900": ["Ana"]}})
    assert all(r["confidence"] == "placeholder" for r in stand_in)
    shipped = json.loads((bnp.GAMEDATA / "core" / "names" / "england.json").read_text(encoding="utf-8"))[0]
    assert len(shipped["female"]) == 12 and all(r["source"] for r in shipped["female"])
    rep = validate.Report()
    validate.check_record(shipped, "name_pool", "england", rep, [])
    assert not rep.errors, rep.errors
