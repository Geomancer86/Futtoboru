"""SPD-03: the golden/seed/gamedata mapping of tools/test_level.py on a tiny fixture tree (python -m pytest tools/test_level_mapping.py)."""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import test_level as tl  # noqa: E402

CORE = "futtoboru-core/src/"
PKG = "com/rndmodgames/futtoboru/"


def put(root, rel, text=""):
    path = os.path.join(root, *rel.split("/"))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as handle:
        handle.write(text)


def fixture(tmp_path, monkeypatch):
    r = str(tmp_path)
    t = CORE + "test/java/" + PKG
    put(r, t + "match/ecs/StepGoldenTest.java", "package x;\nclass StepGoldenTest {}")
    put(r, t + "match/ecs/StateTrails.java", 'class StateTrails { String d = "/ecs-golden/"; }')
    put(r, t + "match/ecs/TrailTest.java", "class TrailTest { StateTrails s; }")
    put(r, t + "engine/tactics/ErasTest.java", 'class ErasTest { String f = "tactics/eras.json"; }')
    put(r, t + "engine/tactics/SeasonTest.java", 'class SeasonTest { String f = "season.json"; }')
    put(r, t + "ui/UnrelatedTest.java", "class UnrelatedTest {}")
    put(r, CORE + "main/resources/gamedata/core/tactics/eras.json", "{}")
    put(r, CORE + "main/resources/gamedata/a/season.json", "{}")
    put(r, CORE + "main/resources/gamedata/b/season.json", "{}")
    monkeypatch.setattr(tl, "ROOT", r)


def pick(files):
    why = {}
    return tl.affected_tests(files, why), why


def test_main_package_picks_its_golden_test(tmp_path, monkeypatch):
    fixture(tmp_path, monkeypatch)
    tests, why = pick([CORE + "main/java/" + PKG + "match/ecs/EcsEngine.java"])
    assert tests == ["StepGoldenTest"]
    assert "golden test of package futtoboru/match/ecs" in why["StepGoldenTest"]


def test_other_package_picks_nothing(tmp_path, monkeypatch):
    fixture(tmp_path, monkeypatch)
    assert pick([CORE + "main/java/" + PKG + "engine/finances/Money.java"])[0] == []


def test_gamedata_picks_tests_naming_the_file(tmp_path, monkeypatch):
    fixture(tmp_path, monkeypatch)
    tests, why = pick([tl.GAMEDATA + "core/tactics/eras.json"])
    assert tests == ["ErasTest"]
    assert "names gamedata tactics/eras.json" in why["ErasTest"]


def test_common_file_name_alone_says_nothing(tmp_path, monkeypatch):
    fixture(tmp_path, monkeypatch)
    assert pick([tl.GAMEDATA + "a/season.json"])[0] == []


def test_changed_golden_resource_picks_readers_and_helper_users(tmp_path, monkeypatch):
    fixture(tmp_path, monkeypatch)
    tests, why = pick([CORE + "test/resources/ecs-golden/step-1.trail"])
    assert tests == ["TrailTest"]  # through the StateTrails helper
    assert "ecs-golden/step-1.trail" in why["TrailTest"]
