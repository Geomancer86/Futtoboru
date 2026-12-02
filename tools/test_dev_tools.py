"""T-01 (D27): tests of tools/test_level.py, tools/test_tiers.py and tools/suite_lock.py (python -m pytest tools)."""
import json
import os
import sys

import pytest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import suite_lock  # noqa: E402
import test_level  # noqa: E402
import test_tiers  # noqa: E402


def test_levels_of_files():
    assert test_level.level_of("docs/HANDOFF.md") == "docs"
    assert test_level.level_of("README.md") == "docs"
    assert test_level.level_of("Jenkinsfile") == "docs"
    assert test_level.level_of("tools/test_level.py") == "docs"
    assert test_level.level_of("tools/data/validate.py") == "data"
    assert test_level.level_of("futtoboru-core/src/main/resources/gamedata/core/pack.json") == "data"
    assert test_level.level_of("futtoboru-core/src/main/java/com/rndmodgames/futtoboru/screens/MenuScreen.java") \
        == "presentation"
    assert test_level.level_of("futtoboru-core/src/main/resources/mods/language/BaseBundle.properties") == "presentation"
    assert test_level.level_of("futtoboru-core/src/test/java/com/rndmodgames/futtoboru/BasicTests.java") == "presentation"
    assert test_level.level_of("futtoboru-desktop/src/main/java/com/rndmodgames/desktop/DesktopLauncher.java") \
        == "presentation"
    assert test_level.level_of("futtoboru-core/src/main/java/com/rndmodgames/futtoboru/engine/X.java") == "simulation"
    assert test_level.level_of("pom.xml") == "simulation"
    assert test_level.level_of("mvnw") == "simulation"


def test_slow_tags_from_the_source():
    source = '\n'.join([
        "@Tag(\"slow\")",
        "class A {",
        "}",
    ])
    assert test_tiers.slow_parts(source) == (True, set())
    source = '\n'.join([
        "/** doc */",
        "class B {",
        "    @Test",
        "    @Tag(\"slow\")",
        "    void heavy() {",
        "    }",
        "    @Test",
        "    void light() {",
        "    }",
        "}",
    ])
    assert test_tiers.slow_parts(source) == (False, {"heavy"})


def test_the_lock_is_exclusive_and_stale_locks_are_taken_over(tmp_path, monkeypatch):
    monkeypatch.setattr(suite_lock, "SLOTS", 1)  # these tests check the exclusive default
    monkeypatch.setattr(suite_lock, "LOCK_DIR", str(tmp_path))
    owner = suite_lock.acquire("suite", "first", wait_min=0, expire_min=20)
    assert owner is not None
    assert suite_lock.acquire("suite", "second", wait_min=0, expire_min=20) is None  # held, no waiting
    # a holder whose process is gone loses the lock
    path = suite_lock.lock_path("suite")
    held = suite_lock.read_owner(path)
    held["pid"] = 999999999
    suite_lock.write_owner(path, held)
    assert suite_lock.acquire("suite", "third", wait_min=0, expire_min=20) is not None


def test_run_locked_returns_the_exit_code_and_logs_history(tmp_path, monkeypatch):
    monkeypatch.setattr(suite_lock, "LOCK_DIR", str(tmp_path))
    code = suite_lock.run_locked([sys.executable, "-c", "import sys; sys.exit(3)"], cwd=str(tmp_path))
    assert code == 3
    assert not os.path.exists(suite_lock.lock_path("suite")), "released"
    with open(os.path.join(str(tmp_path), suite_lock.HISTORY), encoding="utf-8") as handle:
        assert json.loads(handle.readline())["exit"] == 3


def test_the_command_knows_it_holds_the_lock(tmp_path, monkeypatch):
    monkeypatch.setattr(suite_lock, "LOCK_DIR", str(tmp_path))
    monkeypatch.delenv(suite_lock.HELD_ENV, raising=False)
    probe = "import os, sys; sys.exit(0 if 'suite' in os.environ.get('%s', '').split(',') else 4)" % suite_lock.HELD_ENV
    assert suite_lock.run_locked([sys.executable, "-c", probe], cwd=str(tmp_path)) == 0


def test_a_nested_run_of_the_same_lock_runs_directly(tmp_path, monkeypatch):
    monkeypatch.setattr(suite_lock, "SLOTS", 1)  # these tests check the exclusive default
    # `suite_lock.py run -- python tools/test_level.py --run` deadlocked: test_level waited for the lock its parent held
    monkeypatch.setattr(suite_lock, "LOCK_DIR", str(tmp_path))
    assert suite_lock.acquire("suite", "the outer run", wait_min=0, expire_min=20) is not None
    monkeypatch.setenv(suite_lock.HELD_ENV, "suite")
    assert suite_lock.run_locked([sys.executable, "-c", "import sys; sys.exit(5)"], wait_min=0, cwd=str(tmp_path)) == 5
    monkeypatch.delenv(suite_lock.HELD_ENV)
    assert suite_lock.run_locked([sys.executable, "-c", "pass"], wait_min=0, cwd=str(tmp_path)) == suite_lock.NOT_TAKEN


def test_ci_jenkins_reads_the_credentials_from_a_second_file(tmp_path):
    import ci_jenkins
    secret = tmp_path / "shared.properties"
    secret.write_text("user=bot\ntoken=abc\n", encoding="utf-8")
    conf = tmp_path / "jenkins.properties"
    conf.write_text("# comment\nurl=http://jenkins.example:8080/\ncredentials=%s\n" % secret.as_posix(), encoding="utf-8")
    assert ci_jenkins.properties(str(conf)) == {"url": "http://jenkins.example:8080/", "credentials": secret.as_posix(),
                                                "user": "bot", "token": "abc"}


@pytest.mark.skipif(os.name != "nt", reason="the mvnw -> mvnw.cmd mapping is Windows only")
def test_dot_slash_mvnw_runs_the_cmd_wrapper_on_windows(tmp_path):
    for name in ("mvnw", "mvnw.cmd"):
        (tmp_path / name).write_text("")
    argv = suite_lock.runnable(["./mvnw", "-B", "verify"], cwd=str(tmp_path))
    assert argv[0].lower().endswith("mvnw.cmd") and os.path.isabs(argv[0]) and argv[1:] == ["-B", "verify"]


def test_an_extensionless_script_runs_its_windows_twin(tmp_path):
    script = tmp_path / "mvnw"
    script.write_text("#!/bin/sh\n")
    (tmp_path / "mvnw.cmd").write_text("@echo off\n")
    assert suite_lock.windows_twin(str(script), is_windows=True) == str(script) + ".cmd"
    assert suite_lock.windows_twin(str(script), is_windows=False) == str(script)
    assert suite_lock.windows_twin(str(tmp_path / "mvnw.cmd"), is_windows=True) == str(tmp_path / "mvnw.cmd")
    lone = tmp_path / "tool"
    lone.write_text("x")
    assert suite_lock.windows_twin(str(lone), is_windows=True) == str(lone)


def test_slots_allow_that_many_holders(tmp_path, monkeypatch):
    # INF-02: FUTTOBORU_SUITE_SLOTS = 2 lets two runs hold the lock at once, the third waits
    monkeypatch.setattr(suite_lock, "LOCK_DIR", str(tmp_path))
    monkeypatch.setattr(suite_lock, "SLOTS", 2)
    a = suite_lock.acquire("suite", "a", wait_min=0, expire_min=20)
    b = suite_lock.acquire("suite", "b", wait_min=0, expire_min=20)
    assert a is not None and b is not None and a["path"] != b["path"]
    assert suite_lock.acquire("suite", "c", wait_min=0, expire_min=20) is None


def test_verdict_line_streak_and_failures():
    sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "dev"))
    import verdict
    builds = [
        {"number": 9, "displayName": "#9 develop @ aaa1111 fast", "result": "SUCCESS"},
        {"number": 8, "displayName": "#8 develop @ bbb2222 daily", "result": "FAILURE", "timestamp": 0},
        {"number": 7, "displayName": "#7 develop @ ccc3333 daily", "result": "SUCCESS", "timestamp": 0},
        {"number": 6, "displayName": "#6 ws/X @ ddd4444 daily", "result": "SUCCESS"},
    ]
    dailies = [b for b in builds if verdict.is_daily(b, "develop")]
    assert [b["number"] for b in dailies] == [8, 7]
    assert verdict.streak(dailies) == 0 and verdict.streak(dailies[1:]) == 1
    report = {"suites": [{"cases": [
        {"className": "a.b.SoakTests", "name": "seed 2 (instant)", "status": "FAILED"},
        {"className": "a.b.Other", "name": "ok", "status": "PASSED"}]}]}
    out = verdict.line(dailies[0], dailies, verdict.failing_names(report))
    assert " bbb2222 RED " in out and "SoakTests.seed 2 (instant)" in out and "0 green in a row (E-06 needs 7)" in out
    assert " ccc3333 GREEN (#7), 1 green in a row" in verdict.line(dailies[1], dailies[1:], [])
