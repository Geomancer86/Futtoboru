"""RG-13 (D75, REGENS.md §8 P4): tools/data/export_archive.py, regen archives from packs and from old databases.
Run: python -m pytest tools/data/test_export_archive.py"""
import json
import sys
import zipfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import export_archive as ea  # noqa: E402

SAMPLE = HERE / "testdata" / "export_archive_sample.json"
SAMPLE_CSV = HERE / "testdata" / "export_archive_sample.csv"


def write(path: Path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj), encoding="utf-8")


def tiny_tree(root: Path) -> Path:
    """core (1888-89, a tier rating) + a later pack (1891-92, an R rating of the same man, plus a generated man)."""
    write(root / "core" / "pack.json", {"id": "core", "seasons": ["1888-89"]})
    write(root / "core" / "aliases.json", {"person": {"old-smith-1865": "john-smith-1865"}})
    write(root / "core" / "people.json", [
        {"id": "john-smith-1865", "firstName": "John", "lastName": "Smith", "born": "1865-10-02", "country": "scotland"},
        {"id": "bill-keeper-1860", "firstName": "Bill", "lastName": "Keeper", "born": "1860", "country": "england",
         "birthArea": "lancashire"},
        {"id": "gen-man-1870", "firstName": "Gen", "lastName": "Man", "born": "1870", "country": "england",
         "generated": True},
    ])
    write(root / "core" / "seasons" / "1888-89" / "squads.json", [{
        "club": "a", "players": ["old-smith-1865", "bill-keeper-1860"],
        "positions": {"old-smith-1865": {"position": "centre-forward"}, "bill-keeper-1860": {"position": "goalkeeper"}},
        "ratings": {"old-smith-1865": {"tier": 3, "roles": ["fast-winger"]},
                    "bill-keeper-1860": {"tier": 4, "roles": ["safe-goalkeeper", "captain-leader"]}},
    }])
    write(root / "season-1891-92" / "pack.json", {"id": "season-1891-92", "seasons": ["1891-92"]})
    write(root / "season-1891-92" / "seasons" / "1891-92" / "squads.json", [{
        "club": "b", "players": ["john-smith-1865", "gen-man-1870"],
        "positions": {"john-smith-1865": {"position": "inside-left"}},
        "ratings": {"john-smith-1865": {"R": 0.8, "confidence": 0.7, "roles": [],
                                        "evidence": {"leagueApps": 20, "leagueGoals": 10, "cupApps": 2}},
                    "gen-man-1870": {"tier": 5}},
    }])
    (root / "index.txt").write_text("# order\ncore\nseason-1891-92\n", encoding="utf-8")
    return root


def test_packs_one_profile_per_man_at_his_best_season(tmp_path):
    profiles = ea.from_packs(ea.Tree(tiny_tree(tmp_path)))
    by = {p["id"]: p for p in profiles}
    assert sorted(by) == ["bill-keeper-1860", "john-smith-1865"]  # generated man never a profile; alias followed
    js = by["john-smith-1865"]
    assert js["era"] == 1891 and js["peakR"] == 0.8 and js["position"] == "inside-left"  # R 0.8 beats tier 3 (0.5)
    assert js["dataId"] == "john-smith-1865" and js["country"] == "scotland" and js["label"] == "John Smith"
    assert js["peakAge"] == 25 and js["arc"] == "prime"  # born 2 Oct 1865: 25 on 1 Sep 1891
    # PlayerFame: 40 + min(10, 0.3*20 + 0.3*2) + min(8, 0.5*10) + 26*0.8 = 40 + 6.6 + 5 + 20.8 = 72.4
    assert js["fame"] == 72
    bk = by["bill-keeper-1860"]
    assert bk["era"] == 1888 and bk["peakR"] == 0.7 and bk["birthArea"] == "lancashire"
    assert bk["roles"] == ["safe-goalkeeper", "captain-leader"]
    # keeper's key attributes and role lifts stand out; shape is relative to his mean
    assert bk["shape"]["shotStopping"] > 0 > bk["shape"]["speed"]
    assert bk["shape"]["leadership"] > bk["shape"]["speed"]
    for p in profiles:
        assert ea.check(p) is None
        assert abs(sum(v for k, v in p["shape"].items()) / len(p["shape"])) < 0.2


def test_tier_tie_keeps_the_earliest_season_and_filters(tmp_path):
    root = tiny_tree(tmp_path)
    only_core = ea.from_packs(ea.Tree(root), only={"core"})
    assert {p["id"]: p["era"] for p in only_core} == {"bill-keeper-1860": 1888, "john-smith-1865": 1888}
    later = ea.from_packs(ea.Tree(root), year_from=1890)
    assert [p["id"] for p in later] == ["john-smith-1865"]


def test_expected_attributes_mirror_rating_profile():
    a = ea.expected_attributes("full-back", tier=5, roles=["tough-tackler"])
    assert a["marking"] == 18 + 3 and a["speed"] == 14  # key 16-20 middle + role middle; other 12-16 middle
    r = ea.expected_attributes("centre-forward", r=1.0, age=18)
    assert r["kicking"] == 19 and r["speed"] == 17.5 and r["passing"] == 15.5  # key 9+10R, age step -1.5 physical
    assert ea.expected_attributes("goalkeeper", tier=3, dribbling=18)["dribbling"] == 18  # sourced value wins


def test_csv_from_another_database():
    text = ("Name,Season,Country,Position,Ability,Born,Roles,Fame,Speed,Passing,Tackling,Heading\n"
            "Tom Fast,1965-66,england,RIGHT_WING,150,1944-03-01,fast-winger,77,18,12,5,9\n"
            "Tom Fast,1966-67,england,winger?,100,,,,,,,\n"
            "No Era,,england,,100,,,,,,,\n")
    warnings = []
    profiles = ea.from_csv(text, attr_range=(1, 20), ability_range=(0, 200), warn=warnings.append)
    assert len(profiles) == 2 and len(warnings) == 2  # unknown position noted; a row with no era skipped
    a, b = profiles
    assert a["id"] == "tom-fast-1965" and a["era"] == 1965 and a["position"] == "right-wing"
    assert a["peakR"] == 0.75 and a["peakAge"] == 21 and a["fame"] == 77 and a["roles"] == ["fast-winger"]
    # attribute columns read on 1-20 and scaled to the game's 3-23 span (20/19)
    assert sorted(a["shape"]) == ["heading", "passing", "speed", "tackling"]
    assert a["shape"]["speed"] == ea.round1((18 - 11) * 20 / 19)
    assert b["id"] == "tom-fast-1966" and "position" not in b and len(b["shape"]) == len(ea.SHAPE_ATTRIBUTES)
    for p in profiles:
        assert ea.check(p) is None


def test_build_leaves_out_what_the_game_refuses():
    good = {"id": "a", "label": "A", "era": 1900, "country": "england", "peakR": 0.5,
            "shape": {"speed": 1, "passing": -1, "heading": 0}}
    bad_shape = dict(good, id="b", shape={"speed": 25, "passing": 0, "heading": 0})
    bad_era = dict(good, id="c", era=1700)
    bad_age = dict(good, id="d", peakAge=50)
    dup = dict(good)
    warnings = []
    doc = ea.build([good, bad_shape, bad_era, bad_age, dup], "T", "S", warnings.append)
    assert [p["id"] for p in doc["profiles"]] == ["a"] and len(warnings) == 4
    assert doc["format"] == 1 and doc["title"] == "T"


def test_jar_reads_like_the_folder_and_output_is_deterministic(tmp_path):
    root = tiny_tree(tmp_path / "tree")
    jar = tmp_path / "old-release.jar"
    with zipfile.ZipFile(jar, "w") as z:
        for f in sorted(root.rglob("*")):
            if f.is_file():
                z.write(f, "gamedata/" + f.relative_to(root).as_posix())
    from_dir = ea.dump(ea.build(ea.from_packs(ea.Tree(root)), "t", "s"))
    from_jar = ea.dump(ea.build(ea.from_packs(ea.Tree(jar)), "t", "s"))
    assert from_dir == from_jar
    assert from_dir == ea.dump(ea.build(ea.from_packs(ea.Tree(root)), "t", "s"))


def test_cli_writes_into_the_mod_folder(tmp_path):
    root = tiny_tree(tmp_path / "tree")
    mods = tmp_path / "mods" / "data"
    assert ea.main(["packs", str(root), "--id", "me.tiny", "--mods", str(mods), "--title", "Tiny"]) == 0
    doc = json.loads((mods / "me.tiny" / "archive.json").read_text(encoding="utf-8"))
    assert doc["title"] == "Tiny" and len(doc["profiles"]) == 2


def test_shipped_record_exports_cleanly():
    profiles = ea.from_packs(ea.Tree(ea.GAMEDATA))
    assert len(profiles) > 300
    assert all(ea.check(p) is None for p in profiles)
    assert len({p["id"] for p in profiles}) == len(profiles)
    assert {1888, 1965} <= {p["era"] for p in profiles}


def test_sample_matches_the_tool():
    """The committed sample (read by the Java RegenArchives test) is what the tool writes from the sample table."""
    doc = ea.build(ea.from_csv(SAMPLE_CSV.read_text(encoding="utf-8"), attr_range=(1, 20)),
                   "RG-13 sample", "tools/data/testdata/export_archive_sample.csv")
    assert SAMPLE.read_text(encoding="utf-8") == ea.dump(doc), \
        "regenerate: python tools/data/test_export_archive.py --write-sample"


if __name__ == "__main__" and "--write-sample" in sys.argv:
    doc = ea.build(ea.from_csv(SAMPLE_CSV.read_text(encoding="utf-8"), attr_range=(1, 20)),
                   "RG-13 sample", "tools/data/testdata/export_archive_sample.csv")
    SAMPLE.write_text(ea.dump(doc), encoding="utf-8", newline="\n")
