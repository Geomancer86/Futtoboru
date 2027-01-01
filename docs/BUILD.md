# Build, run and set up a machine

## Requirements
- JDK 17 or newer (Temurin 17 recommended; 21 also works).
- Maven: nothing to install. The Maven wrapper (`mvnw` / `mvnw.cmd`) downloads the pinned Maven 3.9.12
  into `~/.m2/wrapper/` on first use (`.mvn/wrapper/maven-wrapper.properties`). A local `mvn` 3.6+ also works.
- Git with Git Credential Manager (needed to push; cloning the public repo needs no login).

## Build and run
```
./mvnw -B -DskipTests package       # fast build (PowerShell/cmd: .\mvnw.cmd ...)
./mvnw -B verify                    # ~600 tests: Jenkins and releases only, never per change (see "The gate")
java -jar futtoboru-desktop/target/futtoboru-desktop-0.6.2-SNAPSHOT-jar-with-dependencies.jar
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

## Viewer screenshot regression (E-21l)
`ViewerShotRegressionTest` (`@Tag("slow")`, core, `match/ecs/view`) renders four fixed seeded scenes (dry noon, rain, fog,
snow; weather comes from surface + wetness, there is no time-of-day yet) at 960x540 into an offscreen FrameBuffer in a
hidden window, twice. A/A: both renders must be identical (determinism). Baseline: if one exists for this GL renderer, the
render must match it (default tolerance 8 per channel on at most 0.5% of pixels; `-Dfuttoboru.shots.channelTol` /
`.pixelTol`). No GL (no display/xvfb): skipped with a message. No baseline: A/A runs, the baseline part is skipped.
Run: `./mvnw -B -q -pl futtoboru-core -Dtest=ViewerShotRegressionTest test` (xvfb-run on Linux). PNGs: `futtoboru-core/target/viewer-shots/run1|run2`.
Baselines are game art, so they are never committed: they live in the gitignored `viewer-shots/baseline/<gl-renderer>/`
at the repo root (or `-Dfuttoboru.shots.baseline=<dir>`, e.g. in `C:\gituttoboru-private`); one folder per GL renderer
because pixels differ between drivers. Refresh after an intended look change:
`./mvnw -B -q -pl futtoboru-core -Dtest=ViewerShotRegressionTest -DargLine="-Dfuttoboru.shots.update=true" test`.
**Jenkins/xvfb baselines (runbook).** The agent (EXECUTOR_BACKUP, llvmpipe under xvfb) keeps its own baselines in
`~/.futtoboru/viewer-shots/<renderer>/`, outside the workspace (so the 2-day workspace prune never touches them) and
never in git. "Futtoboru DEV" -> Build with Parameters, `BUILD_BRANCH=<branch>`: tick `VIEWER_SHOTS` + `VIEWER_SHOTS_UPDATE`
once to create them (stage "Viewer shots"), then `VIEWER_SHOTS` alone compares (both default off). By hand on the agent:
`xvfb-run -a -s "-screen 0 1920x1080x24" ./mvnw -B -pl futtoboru-core -Dtest=ViewerShotRegressionTest -Dtest.excludedGroups=smoke,soak -DargLine="-Dfuttoboru.shots.baseline=$HOME/.futtoboru/viewer-shots -Dfuttoboru.shots.update=true" test`
(drop `update=true` to compare). Refresh the same way after an intended look change.

## Drift probe (DIV-00, Jenkins only, advisory)
`DriftProbe` (tag `drift`, out of every tier) plays seeded AI-only careers from 1888-89 and compares each season with
the real history (`docs/data/results_*.csv`, `facup_*.csv`; D17, test code only): table order, goals per game, champion's
share, cup winners, money spread, squad sizes, new players. Bands are placeholder (D30); it never fails, rows go AMBER/RED.
"Futtoboru DEV" -> Build with Parameters: tick `RUN_DRIFT` (`DRIFT_SEEDS`, `DRIFT_SEASONS`); stage "Drift" (UNSTABLE at
worst) archives `futtoboru-core/target/drift/drift-report.md` + `.json`. By hand: `./mvnw -B -q -pl futtoboru-core
-Dtest=DriftProbe -Ddrift.seeds=1 -Ddrift.seasons=1 test`.

## Viewer benchmark on a real GL (E-21k, dev only)
`java -cp futtoboru-desktop/target/futtoboru-desktop-*-jar-with-dependencies.jar com.rndmodgames.desktop.ViewerBenchmarkLauncher`
(after `./mvnw -B -DskipTests package`; `-Dfuttoboru.bench.warmup=120 -Dfuttoboru.bench.frames=1200`, `-Dfuttoboru.bench.show=true`
to show the window). Hidden window, vsync off, prints the per-pass report (ms, draw calls, binds, vertices) and exits in
seconds. Never on the WORKSTATION desktop. BOOK3PRO run 2026-12-02: 41.6 calls/frame (headless estimate 42), groups
5 / 2 / 33.6 / 1 (estimate 5 / 2 / 34 / 1), ActorPass 27.6 (28), TouchlinePass 6, binds equal calls, 0.34 ms/frame in all.

Compare any two folders or files by hand: `python tools/compare_shots.py <dirA> <dirB> [--diff <outDir>]` (stdlib only;
`python -m pytest tools/test_compare_shots.py`).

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

## The gate (D40, replaces D35 and D36-1 net 1)
**D111 (2026-12-15) comes first: green branches only, onto a green develop; CLAUDE.md "Green first".** Where a line below says otherwise, D111 wins.
This is the one statement of the gate rule; CLAUDE.md "Tests: the whole rule" says the same.
0. **D81 lean tests (2026-12-08):** one focused unit test per fix or feature, by name; a headless screen/layout test only when a screen's layout changes; `TestlandSeasonTest` runs in the nightly (DEV daily), not per push; `HardcodeRatchetGuardTest` stays per push.
1. **While coding:** only the tests for the code you wrote, by name (`-Dtest=...` on `futtoboru-core`, or `tools/test-changed`).
2. **Once before push:** your tests + the ten guards in one `-Dtest` run (list in CLAUDE.md step 2; `UiThemeTest,LanguageBundleKeysTest,LoggingStyleGuardTest,GameFormatGuardTest,DayOrderTest,MenuEntriesTests,BundleDuplicateKeysTest,EcsDeterminismGuardTest,JdkRandomnessGuardTest` plus guard 10 `HardcodeRatchetGuardTest` (D80: country/competition id literals and era year constants in main Java only go down, baseline `hardcode-baseline.json`) and guard 11 `TestlandSeasonTest` (D80: a fictional country pack plays a season from data only, `testland-allowlist.txt` only shrinks, ~25 s)); data changes also `tools/data/validate.py` + the `tools/data` pytest files they touch (the PM runs the full `pytest tools/data` once per merge batch, D74); docs nothing.
3a. **Review dumps (V-DUMP):** every test class named `*ReviewTest` / `*DumpTest` carries `@ReviewDump` (= `@Tag("long")` + a run limit, `minutes` default 60, `-Dfuttoboru.dump.minutes=N`), writes under `target/` only, runs by name (`-Dtest=Name`) or in `-Plong`, never in fast/slow/soak; `ReviewDumpGuardTest` fails a class without it.
3. **No local fast tier** (`./mvnw verify`, `tools/test_level.py --run`), no slow/full/smoke/soak, no playthrough on the desktop, no re-test after merging develop. The PM merges a green branch onto a green develop only (D111); a red is fixed before anything else merges (D31).
4. **Jenkins** (home LAN only) builds develop **nightly** (producer 2026-12-06; poll off), unattended; nobody waits for it, and BOOK3PRO never needs to reach it. Full + smoke + `PlaythroughIT` + soak run unattended in the **daily verdict** (GATE-01, below) and once before a 0.x.0 release, plus the hand-played script [PLAYTEST.md](PLAYTEST.md) for a 0.x.0 tag.
   **Same code, no second run (INF-ONCE, producer 1 Jan 2027):** a timer build whose code was already tried at that tier (green, red or timed out) stops after checkout as NOT_BUILT, "skipped". Only Jenkinsfiles, root and `docs/*.md` notes and `docs/log/` do not count as code. To run it again anyway, start it by hand.
5. **Daily verdict (GATE-01 / INF-03):** "Futtoboru DEV" runs on develop every morning (cron `H 3 * * *`, tier `daily`):
   `-Pfull,smoke,coverage` under xvfb (fast + slow, `DesktopSmokeIT`, `PlaythroughIT`), the game-data checks, the soak
   (`-Psoak`: `SoakTests` 8 seeds x 3 seasons on the instant engine + `GameplayLongTests`) and the ECS soak (`SoakTests
   -Dsoak.engine=ecs`, 2 seeds x 2 seasons, every match on the ECS engine, AI clubs included). Soak invariants: every
   fixture once, the table adds up, cup winners, finite money, save round trip, plus the GATE-01 bounds (placeholder,
   D30): at most half the clubs in debt at a rollover (`-Dsoak.maxInsolventShare`) and the champion's points between
   0.50 and 0.97 of the most it could win. Green: `green/develop` moves to the SHA and the jar is archived as
   `playable-latest`; red moves nothing and bisects (first parent) from the last green daily run. Per-commit builds
   never move them. **Reading it:** `python tools/dev/verdict.py` prints one line (date, SHA, GREEN/RED, failing tests,
   green runs in a row toward E-06's 7); the PM reads it once each morning and a red verdict gets a fix lane first (D31).
   A daily run by hand: `python tools/ci_jenkins.py run --tier daily` (it publishes only for develop).
6. **E-06 gate (GATE-36, D36-1):** `python tools/dev/verdict.py --gate [--last 10]` lists the last daily ECS verdicts
   (date, build, SHA, calibration = the `ecs*` cases of `MatchEngineCalibrationContractTest` in the E-20 bands, the ECS
   soak, determinism = `EcsDeterminismGuardTest` + `EcsPlayGoldenTest` + `JdkRandomnessGuardTest`, perf = the
   `EcsPerfBenchTest` budget lines), each ok/FAIL with the reason, and ends with `E-06 gate: 4/7 green; next daily 03:17 UTC`
   (exit 0 once met: the producer may flip E-06). A verdict is green only when the build passed and all four parts pass;
   the streak counts green runs back from the newest. Storage: each daily run on develop appends one JSON line
   (`tools/dev/ecs_gate.py collect`) to `~/.futtoboru/verdicts/ecs-daily.jsonl` on the agent, outside the workspace, so
   neither the 2-day workspace prune nor the build discarder (40 builds, artifacts on the last 10) can lose it; every
   Linux build of the job archives a copy as `verdicts/ecs-daily.jsonl`, which the command reads from the newest build.
   Offline: `python tools/dev/ecs_gate.py show --file ecs-daily.jsonl`.

Screen sweep (TEST-01, slow tier): `ScreenSweepTest` opens every in-game screen from `MenuEntries`/`GameScreenId` (plus settings tabs and letters) on the v0.6.1 save at 1280x720 and 2560x1440, and fails on an exception or `Log.error`, sideways overflow, a button with no listener, or a raw key/"null" label; a lane touching screens runs it by name.

## Test tiers (T-01, D27: DarkBlade's cycle, from Gradle to Maven)
| Tier | Command | What |
|---|---|---|
| fast | `./mvnw -B verify` (default) | every test without a tag (4,287 tests, 6.5 min on BOOK3PRO, 2026-12-16; the per-merge gate, D111: a class over 2 s is `slow` and runs nightly) |
| slow | `-Pslow` | `@Tag("slow")` (and the old `season`): full seasons, save round trips, seeded databases |
| full | `-Pfull` | fast + slow |
| smoke | `-Pfull,smoke` | + `DesktopSmokeIT`: the real desktop jar opens, loads the data, shows the main menu, exits 0; and `PlaythroughIT` (Q-01): `PlaythroughTour` plays the jar by clicking (new game both ways, every menu entry, job applied/accepted, draws, first match watched on the new engine), fails on an exception, a `Log.error` or a stuck screen; log `futtoboru-desktop/target/playthrough.log`; locally `tools/ui/playthrough.sh` (failsafe, after `package`; skipped without a display) |

- **Tag `calibration` (CAL-DAILY, 2026-12-11):** the four CAL-E season-band tests of `MatchEngineSeasonCalibrationContractTest` (~2,000 ECS matches, 3 h 16 min) are out of every tier, daily included. By hand: `./mvnw -B -pl futtoboru-core -Dtest=MatchEngineSeasonCalibrationContractTest test` (or one season by method name). The daily keeps `ecsQuickSeasonContractStaysSane` (slow, 40 matches).
- **Tag `long` (SPD-01, 2026-12-13):** out of fast, slow, full, smoke, daily and soak, so the VM nightly stays under ~3 h: the four CAL-E season-band tests (replacing tag `calibration`, ~150 min), `CompetitionParityTests` (~91 min), `NewGame1967ArgentinaHeadlessTest`, `ViewerTourTest`. Run them with `-Plong` (Jenkins `TEST_TIER=long`, node TOSHIBA, `-Xmx3g`, 20 h limit, own cron, not the VM daily). Calibration reads `-Dfuttoboru.cal.matches=N` (ECS matches per season): default 500 Mon-Fri, 2,000 on Saturday.
- `-Dtest=SomeTests` runs that class whatever its tier. **A whole package (`-Dtest='com.rndmodgames.futtoboru.<pkg>.**'`) always adds `-Pfast`**: without it the slow and long tests of the package run too (engine.season alone: about 10 hours). `-Pcoverage` adds JaCoCo (T-02; Jenkins only).
- **Rule:** a test class over 2 s gets `@Tag("slow")` (on the class, or on its slow methods); `python tools/test_tiers.py`
  (after any Maven run, from the surefire reports) fails when an untagged class took more than 5 s.
- **`tools/test-changed.ps1` / `.sh`** (while coding, through the suite lock: no two Maven runs ever overlap): the changed tests and the tests that name a changed class, `-Dtest`.
  SPD-03: it also picks the tests that read a golden or seed file or a gamedata file the change moves: a changed main
  package picks its golden tests (`*Golden*`, or a test naming a golden/seed/expected resource) of that package or one
  it imports (`match/ecs/**` picks `EcsStepGoldenTest`); a changed `gamedata/` file picks the tests that name its path
  or its (unique) file name (`gamedata/core/tactics/eras.json` picks `TacticTimelineTest`); a changed
  `src/test/resources/` file picks the tests that name its folder, also through a helper such as `StateTrails`.
  `python tools/test_level.py --affected --base <rev> --explain` lists the tests and why each was picked, runs nothing.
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
  long `-Psoak` or `-Dtest=GameplayLongTests` (5 seasons x 3 seeds, tag `soak`, in the daily verdict and "Futtoboru Soak" by hand; `-Dautotest.long.seeds=`, `-Dautotest.long.seasons=`).
- `SeasonMemo` (test code) plays the seeded season once per test JVM and hands copies (save codec) to AutosaveTests
  and SaveGameTests.
- No `clean` locally (a deleted test resource can survive in `target/` until you clean). One surefire fork: measured
  4 forks slower than 1 (each JVM starts libGDX and loads the game data again: 49 s vs 37 s).
- Differences from DarkBlade, and why: Maven profiles instead of Gradle `fastTest`/`slowTest` tasks; tag `slow`, not
  `lento` (the repo is in English); smoke is a failsafe IT against the jar, not an autotest script (we have none yet).

## Tactic sweep (TAC-12, nightly, advisory)

Fans will mass-test the tactics within days, so the developers do it first. `TacticSweepTests` (tag `sweep`, left out of
every tier above, including `-Psoak`) plays, for every catalogue step of `gamedata/core/tactics/options.json` (the
shapes too) and on both engines, paired seeded matches **step vs default** between two equal generated squads, each
pairing in both home/away orders; then a round-robin of the sourced presets (`presets.json`). Steps that need an
engine that does not exist yet, or that the 1888 laws forbid, are listed as not swept. It reads whatever develop plays
and changes nothing.

```
./mvnw -B test -pl futtoboru-core -Dtest=TacticSweepTests -Dsurefire.failIfNoSpecifiedTests=false
# cut-down: ... -Dsweep.engines=instant -Dsweep.settings=backs,height -Dsweep.instantPairs=60 -Dsweep.presetPairs=20
```

Jenkins runs it in the nightly (cron) daily verdict only (stage "Tactic sweep", parameter `TACTIC_SWEEP`, 60-minute
timeout, UNSTABLE on an exception, never red) and archives `target/tactic-sweep.txt` and `target/tactic-sweep.html`.

| Property | Default | Meaning |
|---|---|---|
| `sweep.instantPairs` / `sweep.ecsPairs` | 1000 / 16 | pairings per step (each is 2 matches) on the instant / ECS engine |
| `sweep.presetPairs` / `sweep.ecsPresetPairs` | 200 / 6 | pairings per preset pair |
| `sweep.luckBand` | 0.25 | points per match (3-1-0) that luck alone can give over a season (0.25 is about 9 points in 38 matches) |
| `sweep.goalPower` | 0.12 | goals per match the sweep must be able to see before it calls an unmoved step USELESS (else UNDERPOWERED) |
| `sweep.engines` | `instant,ecs` | which engines |
| `sweep.settings` | all | comma list of setting ids to limit the run |
| `sweep.seed`, `sweep.threads`, `sweep.out` | 1888, all cores, `target` | seed base, parallel matches, report folder |

Reading the report: per step, `ppm diff` is the points per match of the step side minus the default side, with a 95%
interval; `win%` the step's win share; `dGF`, `dGA`, `dGD2` the shift in goals for, goals against and squared goal
difference against a default-vs-default control (the control's points difference must be about 0). Flags:

- **DOMINANT**: beats the default by more than the luck band, the interval is above 0, and no counter of the catalogue
  (`counters` in `options.json`) beats it when played against it. **DOMINANT_COUNTERED**: the same, but a counter beats it
  (that is what a counter is for; no action).
- **TRAP**: loses to the default by more than the band with the interval below 0.
- **USELESS**: the catalogue states an effect (instant multipliers or variance, ECS knobs or plans, a shape) and nothing
  moved (no interval of points, goals for, goals against or goal-difference spread excludes 0) with enough matches that
  the points interval is narrower than the band. **UNDERPOWERED**: nothing seen, but too few matches to say (raise the pairs).

A DOMINANT step is a design bug (balance it in options.json after the engine lanes land); the ECS runs are small, so
read an ECS flag as a pointer and confirm it with more pairs. The statistics are unit tested in `TacticSweepStatsTest`.

## Release checklist (tags)
1. Run `python tools/data/validate.py`; it rewrites `docs/data/PLACEHOLDERS.md` and prints the unsourced total. Commit the file.
2. Copy that total into the tag message (e.g. `v0.7.0-alpha: 317 unsourced data numbers`) and into the `Placeholders` line of `docs/STATUS.md`.
3. Add a save fixture made by the tagged build to `futtoboru-core/src/test/resources/saves/` (`v<tag>_<season>_<when>.json`,
   gzipped when large; never rewritten later). `SaveFixturesLoadAllTests` (slow) loads every file there (SAVE-02).
   E06-PLUMB: add a second one from a career made with the match engine "New (beta)" at New Career
   (`v<tag>_<season>_<when>_ecs.json`), played a few match days so it holds ECS-played matches; `EcsPlumbingTests`
   checks that such a save loads and plays on on the ECS engine.
   SAVE-FIX-ECS: `saves/v0.6.2_1888-89_spring_ecs-world.json.gz` (an ECS-from-day-one world, bot at Preston to 8 Apr 1889) is
   remade with `./mvnw -B -q -pl futtoboru-core -Dtest=EcsWorldFixtureWriter -Dfixture.write=ecs-world -DexcludedGroups=none test`.

## Parallel agents on one machine
```
git worktree add .worktrees/<item> -b b3/<item> origin/develop
```

**Language keys (BUNDLE-FRAG, D57):** new keys go in `futtoboru-core/src/main/resources/mods/language/fragments/en_uk/<LANE-ID>.properties`
(UTF-8, `key=value`), never in the four `BaseBundle_*.properties`; other languages fall back to en_uk until translated
(a lane may add `fragments/<lang>/<LANE-ID>.properties` with the same keys). A key in a fragment and its base, or in two
fragments, fails `BundleDuplicateKeysTest`; a test that reads a bundle uses `BundleFragments.builtIn("<lang>")`. The
nightly translates en_uk fragments and runs `python tools/i18n/fold_fragments.py` (folds fragments present in all four
languages into the base bundles and deletes them; `--check` reports only).

## CI

**Which tests failed (GATE-NAMES, D111):** `python tools/ci_results.py show [--tier fast|daily|long]` prints the names and first
message lines of the last develop build of each tier. Jenkinsfile writes them to the branch `ci-results` (never merge it). A test's
output lines that start with `PROBE ` are published too: a measurement only Jenkins may run reaches both machines.
**One data run per merge (GATE-ONCE, D111):** on develop the fast tier runs `tools/art`, `validate.py` and the results check;
the `tools/data` suite is the `jenkins/data` job's alone. Other branches and tiers still run both.
- **GitHub is git storage only (D32):** no GitHub Actions (the workflow was removed), no PRs, Releases or API use.
- **Local Jenkins**, job "Futtoboru DEV" (`Jenkinsfile`, agent `EXECUTOR_BACKUP` on WORKSTATION). `TEST_TIER=auto`
  runs the fast tier per develop commit (polls every 15 min; moves nothing), the daily verdict from the cron (above:
  the only run that moves `green/develop` and archives `playable-latest`), full + smoke for main, the fast tier for
  other branches. The Futtoboru jobs live in the Jenkins list view "Futtoboru"; a job joins it by its name (it must
  start with "Futtoboru"). "Futtoboru Soak" (`Jenkinsfile.soak`) stays a by-hand soak with its own knobs.
- **No per-branch jobs (INF-04 / D49, 2026-12-02).** The multibranch job "Futtoboru Branches" was deleted: it held one
  job per lane branch (426, since branches were never deleted), built every new branch once on discovery although it
  was meant to be manual, and its workspaces filled ~120 GB of the build VM. Branches are deleted at merge (CLAUDE.md
  "Git rules"). **To verify a branch by hand:** "Futtoboru DEV" → "Build with Parameters",
  `BUILD_BRANCH=b3/<item>`, `TEST_TIER=full`, or on the home LAN `python tools/ci_jenkins.py run --branch b3/<item>
  [--tier full] [--node TOSHIBA]` (`status`: the last builds), which reads `~/.futtoboru/jenkins.properties` (`url=`,
  and `user=` + `token=` or `credentials=<file with them>`; never in the repo). Publishes JUnit results and archives the
  desktop jar. `BUILD_NODE` (2026-12-02) picks the agent: `auto` (TOSHIBA for the job "Futtoboru Windows",
  EXECUTOR_BACKUP otherwise), `EXECUTOR_BACKUP` (Linux + xvfb, every tier) or `TOSHIBA` (a Windows laptop agent,
  1 executor, exclusive: it only takes builds that ask for it; smoke/daily run as full there, no viewer shots). Use it to
  offload branch checks and to catch Windows-only failures. **"Futtoboru Windows"** is the same Jenkinsfile on TOSHIBA:
  it polls develop (fast tier per change) and runs the nightly as full. **Sonar (2026-12-02):** the nightly daily run
  of develop on EXECUTOR_BACKUP sends the analysis + JaCoCo coverage to the build VM's SonarQube (project `futtoboru`);
  `RUN_SONAR` does it by hand after a slow/full tier on develop. Advisory: the Sonar stage can only go UNSTABLE. Job setup
  (once): Pipeline job, "Pipeline script from SCM", this repo, script path `Jenkinsfile`, credentials
  `GITHUB_GEOMANCER86`. The job loads the Jenkinsfile from develop on every build, so a Jenkinsfile change (T-01's
  parameters and the nightly cron, whose `BUILD_BRANCH` default is `develop`) applies itself on the next develop build.
- **Build VM housekeeping (2026-12-02):** the Jenkins controller runs on the EXECUTOR_BACKUP VM as the systemd service
  `jenkins-ctrl` (starts at boot, restarts on failure); builds run on its built-in node (label `EXECUTOR_BACKUP`).
  "Futtoboru Executors" sets 6 executors by day and 8 from 22:00 to 08:00 (server time, UTC); its script needs a
  one-time approval in Manage Jenkins → In-process Script Approval after every edit. A cron on the VM
  (`~/bin/jenkins-ws-prune.sh`, 03:30) deletes workspaces untouched for more than 2 days. Build records: DEV keeps 40,
  Soak 30 (10 with artifacts).
