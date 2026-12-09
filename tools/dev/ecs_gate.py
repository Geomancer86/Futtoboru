#!/usr/bin/env python3
"""
GATE-36 (D36-1, D52 Q-5 B): the ECS side of each daily verdict, and the E-06 gate (seven green ones in a row).

Jenkins (the daily run on develop, Jenkinsfile post/always) records one verdict per run:

    python3 tools/dev/ecs_gate.py collect --reports futtoboru-core/target --history ~/.futtoboru/verdicts/ecs-daily.jsonl \
        --out verdicts/ecs-verdict.json --build 412 --sha abc1234 --branch develop --result SUCCESS --started-ms 1796267820000

It reads the surefire reports of the run and the ECS soak report, and appends one JSON line to the history file, which
lives on the agent outside the workspace (the 2-day workspace prune and the build discarder never touch it); every build
of the job archives a copy (verdicts/ecs-daily.jsonl), so the streak survives build pruning.

People read it with `python tools/dev/verdict.py --gate` (fetches the history from Jenkins), or offline:

    python tools/dev/ecs_gate.py show --file ecs-daily.jsonl [--last 10]

A verdict is green when the build passed and all four ECS parts pass:
  calibration  MatchEngineCalibrationContractTest, its ecs* cases (the E-20 bands)
  soak         target/soak-report-ecs.txt (the daily ECS soak, every match on the ECS engine)
  determinism  EcsDeterminismGuardTest, EcsPlayGoldenTest, JdkRandomnessGuardTest
  perf         EcsPerfBenchTest's "budget ...: inside" lines (CPU per match, match day on 4 threads)
"""
import argparse
import datetime
import glob
import json
import os
import re
import sys
import xml.etree.ElementTree as ET

E06_STREAK = 7
PARTS = ("calibration", "soak", "determinism", "perf")
CALIBRATION_CLASS = "MatchEngineCalibrationContractTest"
DETERMINISM_CLASSES = ("EcsDeterminismGuardTest", "EcsPlayGoldenTest", "JdkRandomnessGuardTest")
PERF_CLASS = "EcsPerfBenchTest"
PASS, FAIL, MISSING = "pass", "fail", "missing"
BUDGET_LINE = re.compile(r"BENCH (CPU per match|match day best).*?([0-9.]+) s\s+\(budget ([0-9.]+) s: ([^)]*)\)")


# ---------------------------------------------------------------- collect (on the Jenkins agent)

def read_cases(reports_dir):
    """{simple class name: [(case name, status)]} from the surefire XML files; status pass, fail or skipped."""
    cases = {}
    for path in sorted(glob.glob(os.path.join(reports_dir, "TEST-*.xml"))):
        try:
            root = ET.parse(path).getroot()
        except (ET.ParseError, OSError):
            continue
        for case in root.iter("testcase"):
            cls = (case.get("classname") or "").rsplit(".", 1)[-1]
            if case.find("failure") is not None or case.find("error") is not None:
                status = FAIL
            elif case.find("skipped") is not None:
                status = "skipped"
            else:
                status = PASS
            cases.setdefault(cls, []).append((case.get("name") or "", status))
    return cases


def part_from_cases(found):
    """A part's status from its test cases: fail if any failed, missing if none ran, else pass."""
    ran = [s for _, s in found if s != "skipped"]
    if any(s == FAIL for s in ran):
        failed = [n for n, s in found if s == FAIL]
        return {"status": FAIL, "detail": "failed: " + ", ".join(failed[:3])}
    if not ran:
        return {"status": MISSING, "detail": "did not run"}
    return {"status": PASS, "detail": "%d/%d" % (len(ran), len(ran))}


def calibration_part(cases):
    return part_from_cases([c for c in cases.get(CALIBRATION_CLASS, []) if c[0].startswith("ecs")])


def determinism_part(cases):
    return part_from_cases([c for cls in DETERMINISM_CLASSES for c in cases.get(cls, [])])


def soak_part(first_line):
    if first_line is None:
        return {"status": MISSING, "detail": "no soak-report-ecs.txt"}
    if "all seeds green" in first_line:
        return {"status": PASS, "detail": first_line}
    return {"status": FAIL, "detail": first_line}


def perf_part(cases, output_text):
    """The bench never fails on a budget (it would flake): its printed 'inside' / 'over by' lines decide."""
    tests = part_from_cases(cases.get(PERF_CLASS, []))
    if tests["status"] == FAIL:
        return tests
    worst = {}
    over = False
    for kind, value, budget, verdict in BUDGET_LINE.findall(output_text or ""):
        key = "match" if kind.startswith("CPU") else "day"
        if key not in worst or float(value) > worst[key][0]:
            worst[key] = (float(value), float(budget))
        over = over or not verdict.strip().startswith("inside")
    if not worst:
        return {"status": MISSING, "detail": "no budget lines"}
    detail = ", ".join("%s %.2f/%.1f s" % (k, worst[k][0], worst[k][1]) for k in ("match", "day") if k in worst)
    return {"status": FAIL if over else PASS, "detail": detail + (" (over budget)" if over else "")}


def collect(target_dir):
    """The four ECS parts of one daily run, from a module's target directory."""
    reports = os.path.join(target_dir, "surefire-reports")
    cases = read_cases(reports)
    soak_file = os.path.join(target_dir, "soak-report-ecs.txt")
    first = None
    if os.path.exists(soak_file):
        with open(soak_file, encoding="utf-8", errors="replace") as handle:
            first = (handle.readline() or "").strip() or None
    output = ""
    for path in glob.glob(os.path.join(reports, "*%s-output.txt" % PERF_CLASS)):
        with open(path, encoding="utf-8", errors="replace") as handle:
            output += handle.read()
    return {
        "calibration": calibration_part(cases),
        "soak": soak_part(first),
        "determinism": determinism_part(cases),
        "perf": perf_part(cases, output),
    }


def record(parts, build, sha, branch, result, started_ms):
    started = datetime.datetime.fromtimestamp(started_ms / 1000, datetime.timezone.utc)
    return {
        "started": started.strftime("%Y-%m-%dT%H:%M:%SZ"),
        "build": build,
        "sha": sha,
        "branch": branch,
        "result": result,
        "parts": parts,
        "green": is_green_parts(result, parts),
    }


def is_green_parts(result, parts):
    return result == "SUCCESS" and all((parts.get(p) or {}).get("status") == PASS for p in PARTS)


# ---------------------------------------------------------------- read and report

def parse_history(text):
    """Records from the JSON-lines history, newest first, one per build (a bad line is skipped)."""
    by_build = {}
    for raw in (text or "").splitlines():
        raw = raw.strip()
        if not raw:
            continue
        try:
            rec = json.loads(raw)
        except ValueError:
            continue
        if isinstance(rec, dict) and isinstance(rec.get("build"), int):
            by_build[rec["build"]] = rec
    return sorted(by_build.values(), key=lambda r: (r.get("started", ""), r["build"]), reverse=True)


def is_green(rec):
    return is_green_parts(rec.get("result"), rec.get("parts") or {})


def streak(records):
    """Consecutive green verdicts, newest first."""
    count = 0
    for rec in records:
        if not is_green(rec):
            break
        count += 1
    return count


def next_daily(records, now):
    """The next daily run's start, guessed from the newest one's time of day (the cron's H is fixed per job)."""
    if not records or now is None:
        return None
    try:
        last = datetime.datetime.strptime(records[0]["started"], "%Y-%m-%dT%H:%M:%SZ").replace(
            tzinfo=datetime.timezone.utc)
    except (KeyError, ValueError):
        return None
    nxt = now.replace(hour=last.hour, minute=last.minute, second=0, microsecond=0)
    if nxt <= now:
        nxt += datetime.timedelta(days=1)
    return nxt


def gate_line(records, now):
    count = streak(records)
    nxt = next_daily(records, now)
    when = ("next daily %s UTC" % nxt.strftime("%H:%M")) if nxt else "next daily 03:xx UTC"
    if count >= E06_STREAK:
        return "E-06 gate: MET, %d/%d green; the producer may flip E-06 (%s)" % (count, E06_STREAK, when)
    return "E-06 gate: %d/%d green; %s" % (count, E06_STREAK, when)


def cell(part):
    status = (part or {}).get("status")
    return {PASS: "ok", FAIL: "FAIL"}.get(status, "--")


def table(records, last):
    rows = ["date        build   sha       calib  soak  determ  perf  verdict"]
    for rec in records[:last]:
        parts = rec.get("parts") or {}
        verdict = "GREEN" if is_green(rec) else "RED"
        notes = ["%s: %s" % (p, (parts.get(p) or {}).get("detail", "")) for p in PARTS
                 if (parts.get(p) or {}).get("status") != PASS]
        if rec.get("result") != "SUCCESS":
            notes.insert(0, "build %s" % rec.get("result"))
        rows.append("%-10s  #%-5s  %-8s  %-5s  %-4s  %-6s  %-4s  %s%s" % (
            rec.get("started", "?")[:10], rec.get("build"), rec.get("sha", "?"), cell(parts.get("calibration")),
            cell(parts.get("soak")), cell(parts.get("determinism")), cell(parts.get("perf")), verdict,
            ("  (" + "; ".join(notes) + ")") if notes else ""))
    return rows


def report(records, last, now):
    if not records:
        return ["E-06 gate: 0/%d green; no ECS daily verdict recorded yet (the cron starts it at 03:xx UTC)"
                % E06_STREAK]
    return table(records, last) + [gate_line(records, now)]


def main(argv=None):
    parser = argparse.ArgumentParser(description="ECS daily verdicts and the E-06 gate (GATE-36)")
    sub = parser.add_subparsers(dest="action", required=True)
    c = sub.add_parser("collect", help="Jenkins: record this daily run's ECS verdict")
    c.add_argument("--reports", default="futtoboru-core/target", help="the module's target directory")
    c.add_argument("--history", required=True, help="JSON-lines file kept outside the workspace")
    c.add_argument("--out", help="also write this run's verdict alone here")
    c.add_argument("--build", type=int, required=True)
    c.add_argument("--sha", required=True)
    c.add_argument("--branch", default="develop")
    c.add_argument("--result", required=True, help="the build's result so far (SUCCESS, FAILURE, ...)")
    c.add_argument("--started-ms", type=int, required=True)
    s = sub.add_parser("show", help="the last verdicts and the gate from a history file")
    s.add_argument("--file", required=True)
    s.add_argument("--last", type=int, default=10)
    args = parser.parse_args(argv)

    if args.action == "collect":
        rec = record(collect(args.reports), args.build, args.sha, args.branch, args.result, args.started_ms)
        line = json.dumps(rec, sort_keys=True)
        os.makedirs(os.path.dirname(os.path.abspath(os.path.expanduser(args.history))), exist_ok=True)
        with open(os.path.expanduser(args.history), "a", encoding="utf-8") as handle:
            handle.write(line + "\n")
        if args.out:
            os.makedirs(os.path.dirname(os.path.abspath(args.out)), exist_ok=True)
            with open(args.out, "w", encoding="utf-8") as handle:
                handle.write(json.dumps(rec, indent=2, sort_keys=True) + "\n")
        print("ECS verdict #%d %s: %s" % (rec["build"], rec["sha"], "GREEN" if rec["green"] else "RED"))
        return 0

    with open(args.file, encoding="utf-8") as handle:
        records = parse_history(handle.read())
    print("\n".join(report(records, args.last, datetime.datetime.now(datetime.timezone.utc))))
    return 0 if streak(records) >= E06_STREAK else 1


if __name__ == "__main__":
    sys.exit(main())
