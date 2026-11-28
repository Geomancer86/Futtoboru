# Build, run and set up a machine

## Requirements
- JDK 17 or newer (Temurin 17 recommended; 21 also works).
- Maven: nothing to install. The Maven wrapper (`mvnw` / `mvnw.cmd`) downloads the pinned Maven 3.9.12
  into `~/.m2/wrapper/` on first use (`.mvn/wrapper/maven-wrapper.properties`). A local `mvn` 3.6+ also works.
- Git with Git Credential Manager (needed to push; cloning the public repo needs no login).

## Build and run
```
./mvnw -B -DskipTests package       # fast build (PowerShell/cmd: .\mvnw.cmd ...)
./mvnw -B verify                    # build + fast tier tests (see "Test tiers"; the gate is tools/test_level.py)
java -jar futtoboru-desktop/target/futtoboru-desktop-0.6.0-SNAPSHOT-jar-with-dependencies.jar
```
Scripts at the repo root, each in a Windows `.bat` and a POSIX `.sh` version (Linux, Git Bash, WSL):

| Script | What it does |
|---|---|
| `build` | `generate-build-info`, then `clean install -DskipTests` (`.sh` uses `./mvnw`, passes extra args to Maven) |
| `build-and-run` | `build`, checks the jar exists, then `run-game-debug` |
| `run-game` | runs the desktop jar |
| `run-game-debug` | runs the jar, output on screen and in `game-debug.log` |
| `run-game-debug-simple` | runs the jar, output only in `game-debug.log`, printed after exit |
| `generate-build-info` | writes `futtoboru-core/src/main/resources/build.properties` (git-ignored), build number +1 |

**Dev flag (D30 A8):** "Match Engine Debug" on the main menu (and other dev-only output) shows only with
`-Dfuttoboru.dev=true` (`Futtoboru.isDevMode()`). The debug scripts pass it only on request:
`FUTTOBORU_DEV=true ./run-game-debug.sh` (cmd: `set FUTTOBORU_DEV=true` then `run-game-debug.bat`), or
`java -Dfuttoboru.dev=true -jar <jar>`. Without it the menu is the player's (New Game, Load Game, Settings, Quit).

The `.sh` scripts take `JAR=<path>` to run another jar. Line endings are fixed by `.gitattributes`
(`*.sh`, `mvnw`: LF; `*.bat`, `*.cmd`: CRLF), and `mvnw`/`*.sh` are executable in git.
`build.bat` still calls a hard-coded `C:\apache-maven-3.6.3`; without it use `.\mvnw.cmd -B clean install -DskipTests`.
Save games go to `~/Documents/RndModGames/Futtuboru/savegames/`.
macOS is not supported yet (LWJGL3 needs `-XstartOnFirstThread`).

## Screenshot tour (V-01, dev only)
```
tools/ui/screenshots.sh [outDir=target/screenshots] [passes=1x,2x] [locale=en_US]   # cmd: tools\ui\screenshots.bat
```
Compiles core test sources and runs `ScreenshotTour` (`futtoboru-core/src/test/.../tools/`, not a JUnit test, never
run by `verify`) in a real window: seed 1888, a `NewGameFixture` game, every screen, drill-down and dialog, one PNG
each in `<outDir>/1x` (1280x720, UI scale 1x) and `<outDir>/2x` (2560x1440, 2x; needs a monitor that can hold that
window). About 2 minutes. Saves go to a temp folder; preferences and Documents are not touched. Exit code 1 and
`[tour] PROBLEM` lines when a stop failed. How to use the images: `docs/design/INTERFACE_GUIDE.md` section 8.

## New machine (BOOK3PRO or any Windows PC), PowerShell
```
java -version ; git --version
git clone https://github.com/Geomancer86/Futtoboru.git C:\git\futtoboru
cd C:\git\futtoboru
git switch develop
git config user.name "Nicolas Alvargonzalez"
git config user.email "<your email>"
git config core.autocrlf true
.\mvnw.cmd -B verify

# private companion repo (business drafts, full history of the old local repos), OUTSIDE the clone
git clone https://bitbucket.org/Geomancer/futtoboru-private.git C:\git\futtoboru-private
```
Then read `CLAUDE.md`, `PRIVACY.md` and `docs/BOARD.md`, claim an item, and branch: `git switch -c b3/<item> origin/develop`.

## Daily routine (both machines)
```
git fetch origin ; git switch develop ; git pull --ff-only
git switch -c b3/<item>                     # ws/<item> on WORKSTATION
# ... small commits ...
.\tools\test-changed.ps1                     # while coding: only the affected tests
git fetch origin ; git merge origin/develop ; python tools/test_level.py --run   # the level gate, once
git push -u origin HEAD
# green? merge your own branch (develop did not move since the gate: nothing to run again):
git switch develop ; git pull --ff-only ; git merge --no-ff b3/<item> ; python tools/test_level.py --run ; git push origin develop
```
Never force-push. If `git push origin develop` is rejected, merge origin/develop and run the gate again (it only
runs what the merge brought).

## The gate: three nets (D36-1)
This is the one statement of the gate rule; other docs link here.
1. **A merge needs the fast tier** (D35): while coding `tools/test-changed`, once before the merge `python tools/test_level.py --run`. No slow classes, bot seasons or `-Pfull` on the laptop before a merge.
2. **One unattended verdict a day on Jenkins** (xvfb on `EXECUTOR_BACKUP`): full + smoke + playthrough + soak. A green verdict moves `green/develop` and archives `playable-latest`. A red verdict is fixed first (D31). E-06 (the physics engine as default) needs **seven consecutive green daily verdicts**.
3. **A 0.x.0 release also needs the hand-played script** [PLAYTEST.md](PLAYTEST.md) (four sittings, reports in `docs/playtests/`). Alphas are free; a 0.x.0 tag means played.

**State today:** nets 1 and 3 work. Net 2 is **not yet** what the `Jenkinsfile` does: it runs the fast tier per develop commit and has no nightly (the nightly was removed on 2026-11-28; slow tests ran only before a release). Changing the `Jenkinsfile` to the daily verdict is **GATE-01** (INF-03 is the verdict itself), still to do. Until then a release runs `-Pfull,smoke` once (D35). Off the home network, when Jenkins is out of reach, the laptop runs the slow tier once per merge train and releases come only from `green/develop`.

## Test tiers (T-01, D27: DarkBlade's cycle, from Gradle to Maven)
| Tier | Command | What |
|---|---|---|
| fast | `./mvnw -B verify` (default) | every test without a tag (~600 tests; the net-1 gate) |
| slow | `-Pslow` | `@Tag("slow")` (and the old `season`): full seasons, save round trips, seeded databases |
| full | `-Pfull` | fast + slow |
| smoke | `-Pfull,smoke` | + `DesktopSmokeIT`: the real desktop jar opens, loads the data, shows the main menu, exits 0; and `PlaythroughIT` (Q-01): `PlaythroughTour` plays the jar by clicking (new game both ways, every menu entry, job applied/accepted, draws, first match watched on the new engine), fails on an exception, a `Log.error` or a stuck screen; log `futtoboru-desktop/target/playthrough.log`; locally `tools/ui/playthrough.sh` (failsafe, after `package`; skipped without a display) |

- `-Dtest=SomeTests` runs that class whatever its tier. `-Pcoverage` adds JaCoCo (T-02; Jenkins only).
- **Rule:** a test class over 2 s gets `@Tag("slow")` (on the class, or on its slow methods); `python tools/test_tiers.py`
  (after any Maven run, from the surefire reports) fails when an untagged class took more than 5 s.
- **`tools/test-changed.ps1` / `.sh`** (while coding, through the suite lock: no two Maven runs ever overlap): the changed tests and the tests that name a changed class, `-Dtest`.
- **`python tools/test_level.py [--run] [--full] [--offline] [--base <rev>]`** (= `tools/dev/check.ps1` / `.sh`), the gate:
  levels from the files changed since the last green `--run` (`target/.last-green-<tier>`, the working tree as a git
  tree) or since the merge base with origin/develop: **docs** (docs, `*.md`, CI files, tools) nothing;
  **data** (`gamedata/`, `tools/data/`) `validate.py` + pytest + the guard and data-loading tests; **presentation**
  (screens, ui, tables, menus, dialogs, skins and language files, desktop launcher, test sources) the guard tests +
  the affected tests; **simulation** (engine, system, data model, match, POMs) the whole fast tier under the lock,
  one module when only core changed. Prints the decision; `--run` runs it and records the green tree.
- **`python tools/suite_lock.py run -- <command>`**: one heavy run per machine (lock folder `%TEMP%/futtoboru-locks`,
  `FUTTOBORU_LOCK_DIR`); waits inside, a dead or 20-minute-silent holder loses it; `status`, `release`. Re-entrant: a
  run inside a locked command (`suite_lock.py run -- python tools/test_level.py --run`) does not wait for its parent.
- **Gameplay autotests (A-01, `autotest/`: `PlayerBot` plays as the human, invariants every day/week, report in `target/autotest/<scenario>.md`):**
  short `-Dtest=GameplayShortTests` (6 weeks, 3 seeds; two seeds fast tier, determinism/reload run slow);
  mid `python tools/suite_lock.py run -- ./mvnw -B test -pl futtoboru-core -Dtest=GameplayMidTests` (one season to the 1889-90 rollover, slow; `-Dautotest.seed=`, `-Dautotest.club=`);
  long `-Psoak` or `-Dtest=GameplayLongTests` (5 seasons x 3 seeds, tag `soak`, Jenkins "Futtoboru Soak" nightly; `-Dautotest.long.seeds=`, `-Dautotest.long.seasons=`).
- `SeasonMemo` (test code) plays the seeded season once per test JVM and hands copies (save codec) to AutosaveTests
  and SaveGameTests.
- No `clean` locally (a deleted test resource can survive in `target/` until you clean). One surefire fork: measured
  4 forks slower than 1 (each JVM starts libGDX and loads the game data again: 49 s vs 37 s).
- Differences from DarkBlade, and why: Maven profiles instead of Gradle `fastTest`/`slowTest` tasks; tag `slow`, not
  `lento` (the repo is in English); smoke is a failsafe IT against the jar, not an autotest script (we have none yet).

## Parallel agents on one machine
```
git worktree add .worktrees/<item> -b b3/<item> origin/develop
```

## CI
- **GitHub is git storage only (D32):** no GitHub Actions (the workflow was removed), no PRs, Releases or API use.
- **Local Jenkins**, job "Futtoboru DEV" (`Jenkinsfile`, agent `EXECUTOR_BACKUP` on WORKSTATION). **Today** (before
  GATE-01): `TEST_TIER=auto` runs the fast tier per develop commit (polls every 15 min; green moves `green/develop` and
  archives `playable-latest`), full + smoke for main, the fast tier for other branches; the nightly was removed. **Target
  (D36-1, GATE-01):** the daily verdict above, with a first-parent `git bisect` between the last green verdict and HEAD
  when red. **To verify a lane's branch without a local full run:** "Build with Parameters",
  `BUILD_BRANCH=b3/<item>`, `TEST_TIER=full`, or on the home LAN `python tools/ci_jenkins.py run --branch b3/<item>
  [--tier full]` (`status`: the last builds), which reads `~/.futtoboru/jenkins.properties` (`url=`, and `user=` + `token=` or
  `credentials=<file with them>`; never in the repo). Publishes JUnit results and archives the desktop jar. Job setup
  (once): Pipeline job, "Pipeline script from SCM", this repo, script path `Jenkinsfile`, credentials
  `GITHUB_GEOMANCER86`. The job loads the Jenkinsfile from develop on every build, so a Jenkinsfile change (T-01's
  parameters and the nightly cron, whose `BUILD_BRANCH` default is `develop`) applies itself on the next develop build.
