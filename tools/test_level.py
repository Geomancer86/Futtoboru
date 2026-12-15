#!/usr/bin/env python3
"""
T-01 (D27): which tests a change needs, from the files it touches (ported from DarkBlade tools/test_level.py).

    python tools/test_level.py                 the level and the commands for what changed since the last green run
    python tools/test_level.py --run           runs them (Maven runs of the whole tier through tools/suite_lock.py)
    python tools/test_level.py --base <rev>    against a revision instead (origin/develop, ORIG_HEAD after a merge)
    python tools/test_level.py --full          the full tier (-Pfull) instead of the fast one at level simulation
    python tools/test_level.py --offline       Maven offline (-o)
    python tools/test_level.py --json          the decision as JSON (CI and agents)
    python tools/test_level.py --affected --explain   ... and why each test was picked
    python tools/test_level.py --affected      while coding (tools/test-changed): only the tests touched by the
                                               uncommitted change (--base develop: by the branch), no lock, no record

What changed: the working tree (committed, staged, unstaged and untracked files) against the tree of the last green
--run of this machine's worktree (target/.last-green-<tier>, never committed), or against the merge base with
origin/develop when there is none. So after `git merge origin/develop` brought only docs or HANDOFF lines, nothing
runs again; when it brought code, only the level that code needs runs.

Levels, lightest to heaviest; a change takes the heaviest level of its files:
  docs          docs/, *.md, .claude/, CI files, tools/ scripts: no Maven (pytest of the changed tool folder only)
  data          gamedata/, tools/data/: validate.py, pytest tools/data, the guard tests and the tests that load data
  presentation  screens, ui, menus, tables, dialogs, the viewer, skins/art/language files, the desktop launcher, test
                sources: the guard tests plus the tests that name a changed class (as tools/test-changed)
  simulation    everything else in core main code (engine, system, data, match, game), POMs, the Maven wrapper: the
                whole fast tier (./mvnw test, untagged tests), once, under the suite lock; -Pfull with --full
After a Maven run, python tools/test_tiers.py fails when an untagged class took more than 5 s.
The guard tests always run at data and presentation (they are fast and catch what a narrow selection misses).
"""
import argparse
import json
import os
import re
import subprocess
import sys
import tempfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
LEVELS = ["docs", "data", "presentation", "simulation"]
CORE_MAIN = "futtoboru-core/src/main/java/com/rndmodgames/"
GAMEDATA = "futtoboru-core/src/main/resources/gamedata/"
TEST_ROOTS = ("futtoboru-core/src/test/", "futtoboru-desktop/src/test/")
PRESENTATION = ("components/", "localization/", "PreferencesManager.java", "futtoboru/screens/", "futtoboru/ui/",
                "futtoboru/menu/", "futtoboru/tables/", "futtoboru/dialogs/", "futtoboru/fields/",
                "futtoboru/match/ecs/view/")
GUARD_TESTS = ["LoggingStyleGuardTest", "ReferenceDataGuardTest", "EcsDeterminismGuardTest", "LanguageBundleKeysTest",
               "UiTooltipsKeysTest"]
DATA_TESTS = ["GameDataTests", "RuntimeIdsTests", "DatabaseLoaderTests", "*LoaderTests", "SeasonLeaguesAndTeamsTests",
              "PositionsAndDribblingTests", "HistoryProviderTests", "ReferenceResultsTests"]
# more selected tests than this and the selection is not worth it: the whole fast tier
MAX_SELECTED = 40
GREEN = os.path.join(ROOT, "target", ".last-green-%s")


def git(*args, env=None):
    out = subprocess.run(["git", *args], cwd=ROOT, capture_output=True, text=True, encoding="utf-8", env=env)
    return out.stdout.strip() if out.returncode == 0 else ""


def working_tree():
    """The working tree (tracked + untracked, .gitignore respected) as a git tree object, the index untouched"""
    fd, index = tempfile.mkstemp(prefix="futtoboru-index-")
    os.close(fd)
    env = dict(os.environ, GIT_INDEX_FILE=index)
    try:
        git("read-tree", "HEAD", env=env)
        git("add", "-A", env=env)
        return git("write-tree", env=env)
    finally:
        os.remove(index)


def last_green(tier):
    """(tree, file) of the last green run of this tier (a full run also counts for fast), or (None, None)"""
    for t in ([tier, "full"] if tier == "fast" else [tier]):
        path = GREEN % t
        try:
            with open(path, encoding="utf-8") as handle:
                tree = handle.read().strip()
        except OSError:
            continue
        if tree and git("cat-file", "-t", tree) == "tree":
            return tree, path
    return None, None


def level_of(path):
    if path.startswith(GAMEDATA) or path.startswith("tools/data/"):
        return "data"
    if path.startswith(("docs/", ".claude/", ".github/", "tools/")) or path.endswith(".md") \
            or path in ("Jenkinsfile", ".gitignore", ".gitattributes", "LICENSE", "THIRD_PARTY_NOTICES.txt"):
        return "docs"
    if path.startswith(TEST_ROOTS) or path.startswith("futtoboru-desktop/src/main/"):
        return "presentation"
    if path.startswith("futtoboru-core/src/main/resources/"):
        return "presentation"  # skins, art, language files, ui theme
    if path.startswith(CORE_MAIN):
        return "presentation" if path[len(CORE_MAIN):].startswith(PRESENTATION) else "simulation"
    return "simulation"  # POMs, mvnw, .mvn, scripts, unknown: be safe


def class_name(path):
    return os.path.splitext(os.path.basename(path))[0]


def is_test_file(name):
    return name.endswith(("Test.java", "Tests.java"))


GOLDEN_NAME = re.compile(r"golden", re.I)
SEED_FILE = re.compile(r"golden|seed|expected", re.I)  # in a quoted resource name only: 'seed' alone is a random seed
MAIN_PKG = "com/rndmodgames/"


def test_sources():
    """(path relative to ROOT, test class, package path under com/rndmodgames, text) of every test class"""
    for test_root in TEST_ROOTS:
        for folder, _, entries in os.walk(os.path.join(ROOT, test_root)):
            for entry in sorted(entries):
                if is_test_file(entry):
                    full = os.path.join(folder, entry)
                    with open(full, encoding="utf-8", errors="ignore") as handle:
                        text = handle.read()
                    rel = os.path.relpath(full, ROOT).replace(os.sep, "/")
                    pkg = os.path.dirname(rel.split(MAIN_PKG, 1)[1]) if MAIN_PKG in rel else ""
                    yield rel, entry[:-5], pkg, text


def test_packages(pkg, text):
    """The main packages a test is about: its own and the com.rndmodgames ones it imports (as folder paths)"""
    out = {pkg} if pkg else set()
    for m in re.finditer(r"^import\s+(?:static\s+)?com\.rndmodgames\.([\w.]+?)\.[A-Z]\w*", text, re.M):
        out.add(m.group(1).replace(".", "/"))
    return out


def resource_mentions(text):
    """Quoted path-like strings in a test source (file names, folders, 'gamedata/...' paths)"""
    return {m.group(1) for m in re.finditer(r'"([\w./-]*[\w-])"', text) if "/" in m.group(1) or "." in m.group(1)}


def basename_counts():
    """How many gamedata files carry each file name (a name carried by many, season.json, says nothing)"""
    counts = {}
    for _, _, entries in os.walk(os.path.join(ROOT, GAMEDATA)):
        for entry in entries:
            counts[entry] = counts.get(entry, 0) + 1
    return counts


def extra_tests(files, explain=None):
    """Tests that read a golden/seed file or a gamedata file the change moves: {test: why}.
    - a changed test resource (src/test/resources/...) picks the tests that name its folder (or file name), directly
      or through a test helper class that does (StateTrails -> the golden tests using it);
    - a changed main file under a package picks the golden tests (Golden in the class name, or a quoted golden/seed/
      expected resource name) of that package or of a deeper-than-top package it imports;
    - a changed gamedata file picks the tests that name its path (a folder prefix counts, >= 2 components) or its
      file name when no other gamedata file has that name."""
    files = [f for f in files if f]
    res_marker = "/src/test/resources/"
    res_files = [f for f in files if res_marker in "/" + f]
    data_files = [f[len(GAMEDATA):] for f in files if f.startswith(GAMEDATA)]
    main_pkgs = {}
    for f in files:
        if f.startswith(CORE_MAIN) and f.endswith(".java"):
            main_pkgs.setdefault(os.path.dirname(f[len(CORE_MAIN):]), f)
    picked = {}
    if not (res_files or data_files or main_pkgs):
        return picked
    counts = basename_counts() if data_files else {}
    sources = list(test_sources())
    helpers = {}  # resource tail -> test helper class names that name the resource (non-test classes)
    if res_files:
        for folder_root in TEST_ROOTS:
            for folder, _, entries in os.walk(os.path.join(ROOT, folder_root, "java")):
                for entry in entries:
                    if entry.endswith(".java") and not is_test_file(entry):
                        with open(os.path.join(folder, entry), encoding="utf-8", errors="ignore") as handle:
                            text = handle.read()
                        for f in res_files:
                            if needle_of(f, res_marker) in text:
                                helpers.setdefault(f, []).append(entry[:-5])
    for rel, name, pkg, text in sources:
        mentions = resource_mentions(text)
        golden = bool(GOLDEN_NAME.search(name)) or any(SEED_FILE.search(m) for m in mentions)
        if golden and main_pkgs:
            for tp in (p for p in test_packages(pkg, text) if p.count("/") >= 2):  # not a bare top package
                hit = next((d for d in main_pkgs if d == tp or d.startswith(tp + "/")), None)
                if hit:
                    picked.setdefault(name, "golden test of package %s (changed %s)" % (tp, main_pkgs[hit]))
                    break
        for f in res_files:
            tail = f.split(res_marker, 1)[1]
            if needle_of(f, res_marker) in text or any(re.search(r"\b%s\b" % h, text) for h in helpers.get(f, [])):
                picked.setdefault(name, "reads the changed test resource %s" % tail)
        for g in data_files:
            comps = g.split("/")
            hit = None
            for i in range(len(comps) - 1):  # path suffixes of >= 2 components, and folder prefixes of them
                suffix = "/".join(comps[i:])
                if len(comps) - i >= 2 and suffix in text:
                    hit = suffix
                    break
            if hit is None:
                if counts.get(comps[-1], 0) == 1 and re.search(r"(?<![\w-])%s(?![\w-])" % re.escape(comps[-1]), text):
                    hit = comps[-1]
            if hit:
                picked.setdefault(name, "names gamedata %s (changed %s)" % (hit, g))
    if explain is not None:
        explain.update(picked)
    return picked


def needle_of(path, marker):
    """What a test says to name a test resource: its top folder when it has one, else the file name"""
    parts = path.split(marker, 1)[1].split("/")
    return parts[0]


def affected_tests(files, explain=None):
    """The changed tests, the tests whose source names a changed main class, and the golden/seed/gamedata
    readers (extra_tests). explain, when given, is filled with {test: why}"""
    names = {class_name(f) for f in files if f.endswith(".java") and not f.startswith(TEST_ROOTS)}
    picked = {class_name(f) for f in files if f.startswith(TEST_ROOTS) and is_test_file(f)}
    why = {t: "changed test" for t in picked}
    if names:
        pattern = re.compile(r"\b(" + "|".join(sorted(map(re.escape, names))) + r")\b")
        for rel, name, _, text in test_sources():
            m = pattern.search(text)
            if m and name not in picked:
                picked.add(name)
                why[name] = "names changed class %s" % m.group(1)
    for name, reason in extra_tests(files).items():
        if name not in picked:
            picked.add(name)
            why[name] = reason
    if explain is not None:
        explain.update(why)
    return sorted(picked)


# D35: tests run while coding and in the data/presentation gate skip the slow tiers (Jenkins runs them)
FAST_ONLY = "-Dtest.excludedGroups=slow,season,smoke,soak,drift,sweep,calibration,long"


def mvnw():
    return "mvnw.cmd" if os.name == "nt" else "./mvnw"


def decide(base=None, tier="fast", offline=False, use_green=True):
    tree = working_tree()
    if not tree:
        sys.exit("test_level: git failed here (is git on PATH? a WSL bash on Windows runs another git: use Git Bash)")
    source = None
    if base is None and use_green:
        green, path = last_green(tier)
        if green:
            base, source = green, "the last green %s run (%s)" % (tier, os.path.relpath(path, ROOT))
    if base is None:
        base = git("merge-base", "origin/develop", "HEAD") or "origin/develop"
        source = "the merge base with origin/develop (%s)" % base[:9]
    elif source is None:
        merge_base = git("merge-base", base, "HEAD")
        source = base
        base = merge_base if merge_base and git("cat-file", "-t", base) == "commit" else base
    files = sorted(f for f in git("diff", "--name-only", base, tree).splitlines() if f)
    level = "docs"
    why = {}
    for f in files:
        lv = level_of(f)
        why.setdefault(lv, []).append(f)
        if LEVELS.index(lv) > LEVELS.index(level):
            level = lv
    tests = []
    if level == "data":
        tests = GUARD_TESTS + DATA_TESTS + [t for t in affected_tests(files) if t not in GUARD_TESTS + DATA_TESTS]
    elif level == "presentation":
        selected = affected_tests(files)
        if len(selected) > MAX_SELECTED:
            level = "simulation"
            why.setdefault("simulation", []).append("(%d tests selected: more than %d)" % (len(selected), MAX_SELECTED))
        else:
            tests = GUARD_TESTS + (DATA_TESTS if "data" in why else []) + [t for t in selected if t not in GUARD_TESTS]
    if tier == "full" and level != "docs":
        level = "simulation"  # --full: the whole full tier for any code or data change
    desktop = any(f.startswith("futtoboru-desktop/") for f in files)
    core_only = all(f.startswith("futtoboru-core/") or level_of(f) in ("docs", "data") for f in files)

    maven = []
    base_args = ["-B", "-ntp"] + (["-o"] if offline else [])
    if level == "simulation":
        maven = base_args + ["test"] + (["-Pfull"] if tier == "full" else [])
        if core_only:
            maven += ["-pl", "futtoboru-core"]
    elif level in ("data", "presentation"):
        maven = base_args + ["test", "-Dtest=" + ",".join(tests), "-Dsurefire.failIfNoSpecifiedTests=false"]
        if tier != "full":
            maven += [FAST_ONLY]  # D35: a named slow class stays out of the fast gate
        maven += ["-pl", "futtoboru-desktop", "-am"] if desktop else ["-pl", "futtoboru-core"]
    pytest = []
    if any(f.startswith("tools/data/") or f.startswith(GAMEDATA) for f in files):
        pytest.append("tools/data")
    if any(f.startswith("tools/art/") for f in files):
        pytest.append("tools/art")
    if any(re.match(r"tools/[^/]+\.py$", f) for f in files):
        pytest.append("tools/test_dev_tools.py")
    validate = any(f.startswith(GAMEDATA) or f.startswith("tools/data/") for f in files)
    return {"base": source, "tree": tree, "tier": tier, "level": level, "files": len(files),
            "why": {k: v[:8] for k, v in why.items()}, "tests": tests, "maven": maven,
            "locked": level == "simulation", "pytest": pytest, "validate": validate}


def commands(decision):
    out = []
    if decision["validate"]:
        out.append(([sys.executable, "tools/data/validate.py"], False))
    if decision["pytest"]:
        out.append(([sys.executable, "-m", "pytest", "-q"] + decision["pytest"], False))
    if decision["maven"]:
        out.append(([mvnw()] + decision["maven"], decision["locked"]))
        out.append(([sys.executable, "tools/test_tiers.py"], False))
    return out


def show(command, locked):
    return ("python tools/suite_lock.py run -- " if locked else "") + " ".join(command).replace(sys.executable, "python")


def affected(base, offline, explain=False):
    """tools/test-changed: the changed tests and the tests naming a changed class, against base (HEAD: uncommitted)"""
    files = set(git("diff", "--name-only", base).splitlines())
    files |= set(git("ls-files", "--others", "--exclude-standard", "--", "futtoboru-core", "futtoboru-desktop").splitlines())
    why = {}
    tests = affected_tests(sorted(f for f in files if f), why)
    print("changed: %d files; tests: %d" % (len(files), len(tests)))
    if not tests:
        return 0
    for t in tests:
        print("  " + t + ("  <- " + why[t] if explain else ""))
    desktop = any(f.startswith("futtoboru-desktop/") for f in files)
    command = [mvnw(), "-B", "-ntp", "-q"] + (["-o"] if offline else []) + [
        "test", "-Dtest=" + ",".join(tests), "-Dsurefire.failIfNoSpecifiedTests=false", FAST_ONLY]
    command += ["-pl", "futtoboru-desktop", "-am"] if desktop else ["-pl", "futtoboru-core"]
    print("run: " + " ".join(command))
    if explain:
        return 0  # --explain only lists: nothing runs
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import suite_lock
    code = suite_lock.run_locked(command, cwd=ROOT)  # every Maven run takes turns, small ones too (T-03)
    print("tests " + ("OK" if code == 0 else "FAILED"))
    return code


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--base")
    parser.add_argument("--run", action="store_true")
    parser.add_argument("--full", action="store_true")
    parser.add_argument("--offline", action="store_true")
    parser.add_argument("--no-green", action="store_true", help="ignore target/.last-green-* (CI)")
    parser.add_argument("--json", action="store_true")
    parser.add_argument("--affected", action="store_true")
    parser.add_argument("--explain", action="store_true", help="with --affected: say why each test was picked, run nothing")
    args = parser.parse_args(argv)
    if args.affected:
        return affected(args.base or "HEAD", args.offline, args.explain)
    decision = decide(args.base, "full" if args.full else "fast", args.offline, not args.no_green)
    todo = commands(decision)
    if args.json:
        print(json.dumps(decision, indent=2))
    else:
        print("level: %s (%d files changed against %s)" % (decision["level"], decision["files"], decision["base"]))
        for lv in reversed(LEVELS):
            if lv in decision["why"]:
                print("  %s: %s" % (lv, ", ".join(decision["why"][lv])))
        if not todo:
            print("run: nothing (%s)" % ("nothing changed" if not decision["files"] else "docs/tools only"))
        for command, locked in todo:
            print("run: " + show(command, locked))
    if not args.run:
        return 0
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import suite_lock
    for command, locked in todo:
        print("test_level: " + show(command, locked), flush=True)
        if locked:
            code = suite_lock.run_locked(command)
        else:
            code = subprocess.call(suite_lock.runnable(command), cwd=ROOT,
                                   shell=os.name == "nt" and command[0].endswith(".cmd"))
        if code != 0:
            print("test_level: FAILED (exit %d): %s" % (code, show(command, locked)))
            return code
    os.makedirs(os.path.dirname(GREEN), exist_ok=True)
    with open(GREEN % decision["tier"], "w", encoding="utf-8") as handle:
        handle.write(decision["tree"] + "\n")
    print("test_level: green (%s, level %s): tree %s recorded in target/.last-green-%s"
          % (decision["tier"], decision["level"], decision["tree"][:9], decision["tier"]))
    return 0


if __name__ == "__main__":
    sys.exit(main())
