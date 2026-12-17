#!/usr/bin/env python3
"""
GATE-NAMES (D111 rule 5): the failing tests of a Jenkins build, by name, where both machines can read them.

    python tools/ci_results.py publish --tier daily --build 12 --sha abc123 --result FAILURE [--root .] [--remote origin]
    python tools/ci_results.py show [--tier daily]          the last published results (needs only git)

A test's output lines that start with "PROBE " (measurements only Jenkins can run) are published with them.

`publish` reads the surefire/failsafe XML reports under --root and commits `<tier>.md` to the branch `ci-results` (made on
first use, one commit per build, never forced). Jenkinsfile calls it at the end of every develop build; GH_USER/GH_PASS in
the environment are the push rights. This repo is public: only test names and a short message without paths, addresses
or host names are written.
"""
import argparse
import os
import re
import subprocess
import sys
import tempfile
import xml.etree.ElementTree as ET
from pathlib import Path

BRANCH = "ci-results"
MAX_LISTED = 200
HELPER = "!f() { echo username=$GH_USER; echo password=$GH_PASS; }; f"


def clean(message):
    """One short line without machine paths, addresses or hosts."""
    line = next((x.strip() for x in (message or "").splitlines() if x.strip()), "")
    line = re.sub(r"\b[a-z][a-z0-9+.-]*://\S+", "<url>", line, flags=re.I)
    line = re.sub(r"\b[A-Za-z]:[\\/]\S*", "<path>", line)
    line = re.sub(r"(?<![\w.])/(?:[\w.@~+-]+/)+[\w.@~+-]*", "<path>", line)
    line = re.sub(r"\b\d{1,3}(?:\.\d{1,3}){3}(?::\d+)?\b", "<address>", line)
    line = re.sub(r"\S+@\S+\.\S+", "<mail>", line)
    return line.replace("`", "'")[:240]


def collect(root):
    """(tests run, [(class.method, message)], reports, PROBE lines) under root; a broken report is itself a failure."""
    run, bad, probes = 0, [], []
    files = sorted(p for d in ("surefire-reports", "failsafe-reports") for p in Path(root).glob(f"*/target/{d}/TEST-*.xml"))
    for path in files:
        try:
            suite = ET.parse(path).getroot()
        except ET.ParseError:
            bad.append((path.stem.replace("TEST-", ""), "report cut short: the test process died or was stopped in this class"))
            continue
        for out in suite.iter("system-out"):
            probes += [clean(x) for x in (out.text or "").splitlines() if x.startswith("PROBE ")]
        for case in suite.iter("testcase"):
            run += 1
            problem = case.find("failure")
            if problem is None:
                problem = case.find("error")
            if problem is not None:
                name = case.get("classname", "?").rsplit(".", 1)[-1]
                if case.get("name"):
                    name += "." + case.get("name")
                bad.append((clean(name), clean(problem.get("message") or problem.text)))
    return run, bad, len(files), list(dict.fromkeys(probes))


def text(tier, build, sha, result, run, bad, files, probes=()):
    out = [f"# {tier} #{build}: {result}", "", f"develop @ {sha}: {run} tests in {files} classes, {len(bad)} failed", ""]
    out += [f"- `{name}`: {message}" for name, message in bad[:MAX_LISTED]]
    if len(bad) > MAX_LISTED:
        out.append(f"- and {len(bad) - MAX_LISTED} more")
    if not bad and result != "SUCCESS":
        out.append("- no failing test: the build stopped for another reason (time limit, compile error, a later stage)")
    if probes:
        out += ["", "## Measurements", "", *(f"    {x}" for x in probes[:MAX_LISTED])]
    return "\n".join(out).rstrip() + "\n"


def git(root, *args, data=None, env=None, check=True):
    cmd = ["git", "-C", str(root)]
    if os.environ.get("GH_PASS"):
        cmd += ["-c", "credential.helper=", "-c", f"credential.helper={HELPER}"]
    r = subprocess.run(cmd + list(args), input=data, capture_output=True, text=True, encoding="utf-8",
                       env={**os.environ, **(env or {})})
    if check and r.returncode:
        raise RuntimeError(f"git {args[0]} failed: {clean(r.stderr)}")
    return r.stdout.strip() if r.returncode == 0 else ""


def publish(root, remote, tier, body, subject):
    """Commits <tier>.md on top of the branch as it is now; the work tree and the index are not touched."""
    if not re.fullmatch(r"[a-z0-9-]+", tier):
        raise ValueError(f"tier {tier!r}")
    who = {f"GIT_{w}_{k}": v for w in ("AUTHOR", "COMMITTER") for k, v in (("NAME", "Jenkins"), ("EMAIL", "ci@localhost"))}
    for attempt in range(3):
        parent = git(root, "ls-remote", remote, f"refs/heads/{BRANCH}").split("\t")[0]
        if parent:
            git(root, "fetch", "-q", "--no-tags", remote, f"refs/heads/{BRANCH}")
        with tempfile.TemporaryDirectory() as tmp:
            env = {**who, "GIT_INDEX_FILE": str(Path(tmp) / "index")}
            if parent:
                git(root, "read-tree", parent, env=env)
            blob = git(root, "hash-object", "-w", "--stdin", data=body)
            git(root, "update-index", "--add", "--cacheinfo", f"100644,{blob},{tier}.md", env=env)
            tree = git(root, "write-tree", env=env)
            commit = git(root, "commit-tree", tree, *(["-p", parent] if parent else []), "-m", subject, env=env)
        try:
            git(root, "push", "-q", remote, f"{commit}:refs/heads/{BRANCH}")
            return commit
        except RuntimeError:
            if attempt == 2:
                raise  # another build pushed in between, three times over


def show(root, remote, tier):
    git(root, "fetch", "-q", "--no-tags", remote, f"refs/heads/{BRANCH}")
    for name in git(root, "ls-tree", "--name-only", "FETCH_HEAD").split():
        if tier is None or name == f"{tier}.md":
            print(git(root, "show", f"FETCH_HEAD:{name}") + "\n")


def main(argv=None):
    ap = argparse.ArgumentParser(description="Failing tests of a Jenkins build by name (GATE-NAMES)")
    ap.add_argument("--root", default=".")
    ap.add_argument("--remote", default="origin")
    sub = ap.add_subparsers(dest="action", required=True)
    p = sub.add_parser("publish")
    for a in ("tier", "build", "sha", "result"):
        p.add_argument(f"--{a}", required=True)
    s = sub.add_parser("show")
    s.add_argument("--tier")
    a = ap.parse_args(argv)
    if a.action == "show":
        show(a.root, a.remote, a.tier)
        return 0
    run, bad, files, probes = collect(a.root)
    body = text(a.tier, a.build, a.sha, a.result, run, bad, files, probes)
    print(body)
    publish(a.root, a.remote, a.tier, body, f"{a.tier} #{a.build}: {a.result}, {len(bad)} failed ({a.sha})")
    return 0


if __name__ == "__main__":
    sys.exit(main())
