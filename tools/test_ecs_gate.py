"""GATE-36: tests of tools/dev/ecs_gate.py and verdict.py --gate on fixture verdicts (python -m pytest tools/test_ecs_gate.py)."""
import datetime
import json
import os
import sys

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "dev"))

import ecs_gate  # noqa: E402
import verdict  # noqa: E402

UTC = datetime.timezone.utc
ALL_PASS = {p: {"status": "pass", "detail": ""} for p in ecs_gate.PARTS}


def rec(build, day, result="SUCCESS", **parts):
    p = dict(ALL_PASS)
    for name, status in parts.items():
        p[name] = {"status": status, "detail": "why %s" % name}
    return {"build": build, "started": "2026-12-%02dT03:17:00Z" % day, "sha": "s%d" % build, "branch": "develop",
            "result": result, "parts": p}


def history(*records):
    return "\n".join(json.dumps(r) for r in records) + "\n"


def write_case_xml(folder, cls, cases):
    body = []
    for name, status in cases:
        inner = {"fail": "<failure message='x'/>", "error": "<error/>", "skipped": "<skipped/>"}.get(status, "")
        body.append("<testcase name='%s' classname='a.b.%s'>%s</testcase>" % (name, cls, inner))
    with open(os.path.join(folder, "TEST-a.b.%s.xml" % cls), "w", encoding="utf-8") as handle:
        handle.write("<testsuite name='a.b.%s'>%s</testsuite>" % (cls, "".join(body)))


def make_target(tmp_path, calib="pass", soak="soak (ecs): all seeds green", perf_over=False, golden="pass"):
    reports = tmp_path / "surefire-reports"
    reports.mkdir()
    write_case_xml(str(reports), "MatchEngineCalibrationContractTest", [
        ("instantResultLandsInsideTheBands", "fail"),  # the instant engine's case is not part of the ECS verdict
        ("ecsAdapterLandsInsideTheBands", calib), ("ecsWatchedClockLandsInsideTheBands", "pass")])
    write_case_xml(str(reports), "EcsDeterminismGuardTest", [("theSameMatchAtTheSameProfileIsTheSameMatch", "pass")])
    write_case_xml(str(reports), "EcsPlayGoldenTest", [("playIsDeterministicAndPinnedByAGoldenHash", golden)])
    write_case_xml(str(reports), "EcsPerfBenchTest", [("printsMatchDayWallTimeOnFourThreads", "pass")])
    over = "over by 12 %" if perf_over else "inside"
    (reports / "a.b.EcsPerfBenchTest-output.txt").write_text(
        "BENCH CPU per match (1 core)  0.903 s  (budget 1.0 s: inside)\n"
        "BENCH CPU per match (1 core)  0.512 s  (budget 1.0 s: inside)\n"
        "BENCH match day best 1.83 s  (budget 2.0 s: %s)\n" % over, encoding="utf-8")
    if soak is not None:
        (tmp_path / "soak-report-ecs.txt").write_text(soak + "\nseed 101 ok\n", encoding="utf-8")
    return str(tmp_path)


def test_collect_all_green(tmp_path):
    parts = ecs_gate.collect(make_target(tmp_path))
    assert {p: parts[p]["status"] for p in ecs_gate.PARTS} == {p: "pass" for p in ecs_gate.PARTS}
    assert parts["calibration"]["detail"] == "2/2"
    assert parts["perf"]["detail"] == "match 0.90/1.0 s, day 1.83/2.0 s"
    r = ecs_gate.record(parts, 412, "abc1234", "develop", "SUCCESS", 1796267820000)
    assert r["green"] and r["started"] == "2026-12-03T03:17:00Z"


def test_collect_each_part_can_fail(tmp_path):
    parts = ecs_gate.collect(make_target(tmp_path, calib="fail", soak="soak (ecs): FIRST FAILING seed 102 (ecs)",
                                         perf_over=True, golden="error"))
    assert parts["calibration"]["status"] == "fail" and "ecsAdapterLandsInsideTheBands" in parts["calibration"]["detail"]
    assert parts["soak"]["status"] == "fail" and "102" in parts["soak"]["detail"]
    assert parts["determinism"]["status"] == "fail"
    assert parts["perf"]["status"] == "fail" and "over budget" in parts["perf"]["detail"]
    assert not ecs_gate.is_green_parts("SUCCESS", parts)


def test_missing_parts_are_not_green(tmp_path):
    parts = ecs_gate.collect(make_target(tmp_path, calib="skipped", soak=None))
    assert parts["soak"]["status"] == "missing"
    assert parts["calibration"]["status"] == "pass"  # one ecs case ran and passed; the skipped one does not count
    empty = tmp_path / "empty"
    empty.mkdir()
    nothing = ecs_gate.collect(str(empty))
    assert {nothing[p]["status"] for p in ecs_gate.PARTS} == {"missing"}


def test_collect_cli_appends_to_the_history(tmp_path):
    target = make_target(tmp_path)
    hist = tmp_path / "home" / "ecs-daily.jsonl"
    for build in (7, 8):
        assert ecs_gate.main(["collect", "--reports", target, "--history", str(hist), "--out",
                              str(tmp_path / "v" / "ecs-verdict.json"), "--build", str(build), "--sha", "abc",
                              "--result", "SUCCESS", "--started-ms", "1796267820000"]) == 0
    records = ecs_gate.parse_history(hist.read_text(encoding="utf-8"))
    assert [r["build"] for r in records] == [8, 7] and all(r["green"] for r in records)
    assert json.loads((tmp_path / "v" / "ecs-verdict.json").read_text(encoding="utf-8"))["build"] == 8


def test_parse_history_newest_first_dedupes_and_skips_bad_lines():
    text = history(rec(5, 1), rec(6, 2)) + "not json\n\n" + history(rec(6, 2, result="FAILURE"), rec(7, 3))
    records = ecs_gate.parse_history(text)
    assert [r["build"] for r in records] == [7, 6, 5]
    assert records[1]["result"] == "FAILURE"  # the later line for a build wins


def test_streak_counts_green_until_the_first_red():
    records = ecs_gate.parse_history(history(
        rec(1, 1), rec(2, 2, soak="fail"), rec(3, 3), rec(4, 4), rec(5, 5, result="FAILURE"), rec(6, 6), rec(7, 7)))
    assert ecs_gate.streak(records) == 2
    assert ecs_gate.streak(records[2:]) == 0  # a build that failed is red even with every part passing
    assert ecs_gate.streak(records[3:]) == 2
    assert ecs_gate.streak([]) == 0
    assert ecs_gate.streak(ecs_gate.parse_history(history(rec(9, 9, perf="missing")))) == 0


def test_gate_line_and_next_daily():
    records = ecs_gate.parse_history(history(rec(1, 1, calibration="fail"), *[rec(b, b) for b in range(2, 6)]))
    now = datetime.datetime(2026, 12, 5, 10, 0, tzinfo=UTC)
    assert ecs_gate.gate_line(records, now) == "E-06 gate: 4/7 green; next daily 03:17 UTC"
    assert ecs_gate.next_daily(records, now) == datetime.datetime(2026, 12, 6, 3, 17, tzinfo=UTC)
    early = datetime.datetime(2026, 12, 6, 1, 0, tzinfo=UTC)
    assert ecs_gate.next_daily(records, early) == datetime.datetime(2026, 12, 6, 3, 17, tzinfo=UTC)
    met = ecs_gate.parse_history(history(*[rec(b, b) for b in range(1, 9)]))
    assert ecs_gate.gate_line(met, now).startswith("E-06 gate: MET, 8/7 green")


def test_report_table_shows_each_part_and_why():
    records = ecs_gate.parse_history(history(rec(1, 1), rec(2, 2, calibration="fail", perf="missing")))
    rows = ecs_gate.report(records, 10, datetime.datetime(2026, 12, 2, 12, 0, tzinfo=UTC))
    assert rows[0].split() == ["date", "build", "sha", "calib", "soak", "determ", "perf", "verdict"]
    assert rows[1].split()[:8] == ["2026-12-02", "#2", "s2", "FAIL", "ok", "ok", "--", "RED"]
    assert "calibration: why calibration" in rows[1] and "perf: why perf" in rows[1]
    assert rows[2].split() == ["2026-12-01", "#1", "s1", "ok", "ok", "ok", "ok", "GREEN"]
    assert rows[-1] == "E-06 gate: 0/7 green; next daily 03:17 UTC"
    assert len(ecs_gate.report(records, 1, None)) == 3
    assert ecs_gate.report([], 10, None)[0].startswith("E-06 gate: 0/7 green; no ECS daily verdict")


def test_show_cli_exit_code(tmp_path, capsys):
    f = tmp_path / "h.jsonl"
    f.write_text(history(*[rec(b, b) for b in range(1, 8)]), encoding="utf-8")
    assert ecs_gate.main(["show", "--file", str(f), "--last", "3"]) == 0
    assert "E-06 gate: MET, 7/7 green" in capsys.readouterr().out
    f.write_text(history(rec(1, 1)), encoding="utf-8")
    assert ecs_gate.main(["show", "--file", str(f)]) == 1


def test_verdict_gate_reads_the_newest_archived_history():
    builds = [{"number": 30, "artifacts": []},
              {"number": 29, "artifacts": [{"relativePath": "playable-latest/BUILD.txt"},
                                           {"relativePath": "verdicts/ecs-daily.jsonl"}]},
              {"number": 28, "artifacts": [{"relativePath": "verdicts/ecs-daily.jsonl"}]}]
    assert verdict.history_build(builds) == 29
    assert verdict.history_build([{"number": 1}]) is None
    urls = []

    def get(url):
        urls.append(url)
        return {"builds": builds}

    def fetch(url):
        urls.append(url)
        return history(rec(1, 1), rec(2, 2))

    class Args:
        last = 10

    assert verdict.gate(Args(), "JOB", get, fetch) == 1
    assert urls[1] == "JOB/29/artifact/verdicts/ecs-daily.jsonl"
