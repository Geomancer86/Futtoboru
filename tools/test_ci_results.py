"""GATE-NAMES: the failing tests of a build reach the ci-results branch, without machine details."""
import subprocess
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import ci_results as c  # noqa: E402


def _git(d, *a):
    return subprocess.run(["git", "-C", str(d), *a], check=True, capture_output=True, text=True).stdout.strip()


def _report(root, name, body):
    d = root / "core" / "target" / "surefire-reports"
    d.mkdir(parents=True, exist_ok=True)
    (d / f"TEST-a.b.{name}.xml").write_text(body, encoding="utf-8")


def _repo(tmp_path):
    bare, work = tmp_path / "bare.git", tmp_path / "work"
    subprocess.run(["git", "init", "-q", "--bare", str(bare)], check=True)
    subprocess.run(["git", "init", "-q", str(work)], check=True)
    _git(work, "remote", "add", "origin", str(bare))
    return work


def test_names_and_messages_without_machine_details(tmp_path):
    _report(tmp_path, "OneTest", '<testsuite><testcase classname="a.b.OneTest" name="fine"/>'
            '<testcase classname="a.b.OneTest" name="broken"><failure message="expected 1 in /opt/build/x/y.txt or D:\\work\\z '
            'from http://192.0.2.4:8080/job at 192.0.2.4&#10;more">stack</failure></testcase></testsuite>')
    _report(tmp_path, "CutTest", "<testsuite><testcase")
    run, bad, files, probes = c.collect(tmp_path)
    assert (run, files) == (2, 2)
    assert [b[0] for b in bad] == ["a.b.CutTest", "OneTest.broken"]
    message = bad[1][1]
    assert message.startswith("expected 1 in <path>")
    assert not any(x in message for x in ("build", "work", "192.0.2.4", "more"))


def test_each_build_is_one_commit_and_the_work_tree_is_untouched(tmp_path):
    work = _repo(tmp_path)
    _report(work, "OneTest", '<testsuite><testcase classname="a.b.OneTest" name="broken"><error message="no"/></testcase></testsuite>')
    before = _git(work, "status", "--porcelain")
    args = ["--root", str(work), "publish", "--sha", "abc", "--result", "FAILURE"]
    assert c.main(args + ["--tier", "fast", "--build", "1"]) == 0
    assert c.main(args + ["--tier", "daily", "--build", "2"]) == 0
    assert c.main(args + ["--tier", "fast", "--build", "3"]) == 0
    assert _git(work, "status", "--porcelain") == before
    bare = tmp_path / "bare.git"
    assert _git(bare, "rev-list", "--count", c.BRANCH) == "3"
    assert _git(bare, "ls-tree", "--name-only", c.BRANCH).split() == ["daily.md", "fast.md"]
    fast = _git(bare, "show", f"{c.BRANCH}:fast.md")
    assert "fast #3: FAILURE" in fast and "- `OneTest.broken`: no" in fast


def test_measurements_are_published_with_the_names(tmp_path):
    _report(tmp_path, "ProbeTest", '<testsuite><testcase classname="a.b.ProbeTest" name="x"><system-out>noise\nPROBE club place 3 of 18'
            '</system-out></testcase><system-out>PROBE club place 3 of 18\nPROBE club place 4 of 18</system-out></testsuite>')
    run, bad, files, probes = c.collect(tmp_path)
    assert probes == ["PROBE club place 3 of 18", "PROBE club place 4 of 18"] and not bad
    body = c.text("long", 1, "abc", "SUCCESS", run, bad, files, probes)
    assert "    PROBE club place 4 of 18" in body and "noise" not in body


def test_a_stopped_build_says_so():
    assert "stopped for another reason" in c.text("fast", 1, "abc", "ABORTED", 10, [], 2)
    assert "stopped" not in c.text("fast", 1, "abc", "SUCCESS", 10, [], 2)
