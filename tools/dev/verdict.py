#!/usr/bin/env python3
"""
INF-03 / GATE-01: one status line for the latest daily verdict of the Jenkins job "Futtoboru DEV".

    python tools/dev/verdict.py [--job "Futtoboru DEV"] [--branch develop]

    python tools/dev/verdict.py --gate [--last 10]   (GATE-36: the E-06 gate, see tools/dev/ecs_gate.py)

Prints e.g.
    verdict 2026-12-03 abc1234 GREEN (#412), 3 green in a row (E-06 needs 7)
    verdict 2026-12-03 abc1234 RED (#412): SoakTests.seed 2 (instant), PlaythroughIT.tour; 0 green in a row (E-06 needs 7)

A daily run is a build whose display name ends with the word "daily" (the Jenkinsfile names builds
"#N <branch> @ <sha> <tier>"). Reads ~/.futtoboru/jenkins.properties like tools/ci_jenkins.py (url=, user= + token=
or credentials=); prints nothing about the server. Exit code: 0 green, 1 red, 2 running/none yet, 3 no Jenkins.
With --gate: the last daily ECS verdicts (calibration, soak, determinism, perf), the green streak and
"E-06 gate: 4/7 green; next daily 03:17 UTC". Exit code: 0 gate met, 1 not met, 2 no history yet, 3 no Jenkins.
"""
import argparse
import base64
import datetime
import json
import os
import sys
import urllib.parse
import urllib.request

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), ".."))
from ci_jenkins import properties  # noqa: E402

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import ecs_gate  # noqa: E402

HISTORY_ARTIFACT = "verdicts/ecs-daily.jsonl"

E06_STREAK = 7
MAX_FAILURES_SHOWN = 5


def is_daily(build, branch):
    words = (build.get("displayName") or "").split()
    return len(words) >= 2 and words[-1] == "daily" and (branch is None or branch in words)


def parse_name(build):
    """(branch, sha) from '#N <branch> @ <sha> <tier>'."""
    words = (build.get("displayName") or "").split()
    if "@" in words:
        i = words.index("@")
        return " ".join(words[1:i]), words[i + 1] if i + 1 < len(words) else "?"
    return "?", "?"


def streak(dailies):
    """Consecutive green finished daily runs, newest first (a running build is skipped)."""
    count = 0
    for build in dailies:
        if build.get("building"):
            continue
        if build.get("result") != "SUCCESS":
            break
        count += 1
    return count


def failing_names(report):
    names = []
    for suite in (report or {}).get("suites", []):
        for case in suite.get("cases", []):
            if case.get("status") in ("FAILED", "REGRESSION"):
                cls = (case.get("className") or "").rsplit(".", 1)[-1]
                names.append("%s.%s" % (cls, case.get("name")))
    return names


def line(build, dailies, failures):
    _, sha = parse_name(build)
    day = datetime.datetime.fromtimestamp(build.get("timestamp", 0) / 1000).strftime("%Y-%m-%d")
    tail = "%d green in a row (E-06 needs %d)" % (streak(dailies), E06_STREAK)
    if build.get("building"):
        return "verdict %s %s RUNNING (#%s); last finished: %s" % (day, sha, build["number"], tail)
    result = build.get("result")
    if result == "SUCCESS":
        return "verdict %s %s GREEN (#%s), %s" % (day, sha, build["number"], tail)
    shown = ", ".join(failures[:MAX_FAILURES_SHOWN]) or (build.get("description") or "no test failed: see the log")
    if len(failures) > MAX_FAILURES_SHOWN:
        shown += " (+%d more)" % (len(failures) - MAX_FAILURES_SHOWN)
    return "verdict %s %s RED %s (#%s): %s; %s" % (day, sha, result, build["number"], shown, tail)


def history_build(builds):
    """The newest build that archived the ECS verdict history (every build of the job on the Linux agent does)."""
    for build in builds:
        if any(a.get("relativePath") == HISTORY_ARTIFACT for a in build.get("artifacts") or []):
            return build["number"]
    return None


def gate(args, job, get, fetch):
    builds = get(job + "/api/json?tree=builds[number,artifacts[relativePath]]{0,60}").get("builds", [])
    number = history_build(builds)
    if number is None:
        print("\n".join(ecs_gate.report([], args.last, None)))
        return 2
    records = ecs_gate.parse_history(fetch(job + "/%s/artifact/%s" % (number, HISTORY_ARTIFACT)))
    print("\n".join(ecs_gate.report(records, args.last, datetime.datetime.now(datetime.timezone.utc))))
    return 0 if ecs_gate.streak(records) >= ecs_gate.E06_STREAK else 1


def main(argv=None):
    parser = argparse.ArgumentParser(description="The latest daily verdict in one line (INF-03)")
    parser.add_argument("--job", default="Futtoboru DEV")
    parser.add_argument("--branch", default="develop", help="branch of the daily runs ('' for any)")
    parser.add_argument("--gate", action="store_true", help="GATE-36: the last ECS daily verdicts and the E-06 gate")
    parser.add_argument("--last", type=int, default=10, help="with --gate: verdicts shown")
    args = parser.parse_args(argv)

    path = os.environ.get("FUTTOBORU_JENKINS_PROPERTIES", "~/.futtoboru/jenkins.properties")
    try:
        conf = properties(path)
        root = conf["url"].rstrip("/")
        auth = "Basic " + base64.b64encode(("%s:%s" % (conf["user"], conf["token"])).encode()).decode()
    except (OSError, KeyError):
        print("verdict: no usable %s (url=, user= + token= or credentials=)" % path)
        return 3
    job = root + "/job/" + "/job/".join(urllib.parse.quote(p) for p in args.job.split("/"))

    def fetch(url):
        req = urllib.request.Request(url, headers={"Authorization": auth})
        with urllib.request.urlopen(req, timeout=20) as response:
            return response.read().decode("utf-8", "replace")

    def get(url):
        return json.loads(fetch(url))

    if args.gate:
        try:
            return gate(args, job, get, fetch)
        except OSError as e:
            print("verdict: Jenkins not reachable (%s)" % type(e).__name__)
            return 3

    try:
        builds = get(job + "/api/json?tree=builds[number,result,building,displayName,timestamp,description]{0,60}")
        dailies = [b for b in builds.get("builds", []) if is_daily(b, args.branch or None)]
        if not dailies:
            print("verdict: no daily run yet in %s (the cron starts it at 03:xx)" % args.job)
            return 2
        latest = dailies[0]
        failures = []
        if not latest.get("building") and latest.get("result") != "SUCCESS":
            try:
                failures = failing_names(get(job + "/%s/testReport/api/json?tree=suites[cases[className,name,status]]"
                                             % latest["number"]))
            except OSError:
                failures = []
        print(line(latest, dailies, failures))
        if latest.get("building"):
            return 2
        return 0 if latest.get("result") == "SUCCESS" else 1
    except OSError as e:
        print("verdict: Jenkins not reachable (%s)" % type(e).__name__)
        return 3


if __name__ == "__main__":
    sys.exit(main())
