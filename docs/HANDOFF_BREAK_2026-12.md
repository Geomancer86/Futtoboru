# Handoff for the break (15 Dec 2026 → restart)

Written 2026-12-01 by WORKSTATION for whoever restarts the project, on either machine. Read this first, then
[STATUS.md](STATUS.md) and [CODE_GUIDE.md](CODE_GUIDE.md). Rules for every session are in `CLAUDE.md` (D40: UI and
game-breaking bugs first, small tests only). Live claims: [BOARD.md](BOARD.md). Event history: `docs/log/*.md`.

## Where the game stands
- **Plays:** New Game → club → pre-season from 1 Apr 1888 → League + FA Cup 1888-89 → rollover into 1889-90, on the
  instant result (default engine). The new UI (U-20, four themes) covers the front end and every in-game screen.
- **Hand-played:** producer playtests on 28-29 Nov (`docs/playtest/PLAYTEST_2026-11-28.md`, PT-A..PT-E). The fixes
  are on develop. No complete hand-played season yet.
- **ECS physics engine:** built, opt-in (Settings → Match engine → New (beta)), frozen by D40. It is not the default.
- **Last release:** `v0.6.1-alpha` (tag on develop a97ac923, 2026-12-01; main to be fast-forwarded by the producer). Previous: `v0.6.0-alpha`.

## Release (REL-0.6)
Pre-release long pass run on the EXECUTOR_BACKUP VM directly over SSH (the Jenkins controller was down), from fresh
clones, JDK 17, xvfb, each run with its own HOME:

| Run | Commit | Profile | Result |
|---|---|---|---|
| dev-smoke | e4c131dd | `clean verify -Pfull,smoke` | 956 unit tests, 6 red (below); ITs skipped by the red units |
| dev-soak | e4c131dd | `-Psoak` 16 seeds × 3 seasons + GameplayLongTests 3 × 5 + EcsSeasonSoakTests | green |
| e21n / u21 smoke | f42daefd / 49766589 | `-Pfull,smoke` | the same 6 red as develop: the branches add none |
| e21n / u21 ITs | f42daefd / 49766589 | DesktopSmokeIT + PlaythroughIT | green (176 s playthrough each) |
| final (gate) | 400adb80 (develop + E-21n + U-21) | smoke (ITs run) + soak | green: 964 units (ECS band advisory), DesktopSmokeIT + PlaythroughIT, soak 16×3, long bot 3×5, ECS season soak |

The 6 reds on develop, all handled: BudgetTests, ContractSeasonTests and RecruitmentGameTests (save → load → save
differed by `currentCountry`, FIX-06); MatchEventsPlayTest (stale since the E-23 toss, FIX-06b); GameplayMidTests
"the bot signed nobody" (**game-breaking**: a small League club's committee band was 25s against 35s offers, every
signing voted down, FIX-07); MatchEngineCalibrationContractTest for ECS (advisory, see Known issues).

Re-run by hand: `tools/dev/rel_pass_vm.sh <name> <sha> smoke|it|soak` copied to the VM home (`executor2@<vm ip>`, key
`id_ed25519_darkblade`); status in `~/rel06/<name>.status`, log in `~/rel06/<name>.log`. Never overwrite the script
while a run is using it (bash reads it lazily), and copy it with LF line endings.

**Tag:** the producer chose **`v0.6.1-alpha`** (2026-12-01): a plain 0.x.0 needs the four hand-played PLAYTEST
sittings (D36-1), and ROADMAP D22-4 makes v0.6.0 the release where the physics engine is the default.

## Known issues
- ECS engine (opt-in "New (beta)", frozen by D40): 7.41 goals a game over 132 calibration matches (band 4.45), biggest
  win 14-3. It was 4.21 on 28 Nov, so the cause is likely the hand re-rated squads (RAT-01/02). The default instant
  engine is inside its band. Tune only when playtesters complain about it (no early calibration).
- An existing save keeps the old committee wage band until its next season starts (FIX-07).

## Machines and CI
- **WORKSTATION:** main dev box. Maven needs JDK 17 (`JAVA_HOME` set by hand; the default JDK 25
  changes GameFormat output).
- **EXECUTOR_BACKUP:** Ubuntu VM on WORKSTATION (xvfb). It is the Jenkins build agent
  and SonarQube host. After a power cut its state is "aborted": run
  `VBoxManage startvm EXECUTOR_BACKUP --type headless`. Disk nearly full: clean `/home/jenkins/workspace`
  and `~/rel06` before big runs.
- **Jenkins controller:** the old controller laptop has a **failing disk**. It is being migrated to another Windows
  laptop from a verified config backup (where it is: private notes, not this repo). Don't put load on the old one. Jobs: "Futtoboru DEV" (fast tier per develop commit), "Futtoboru Soak" (manual).
  After the migration, check the agent link to EXECUTOR_BACKUP and the `GITHUB_GEOMANCER86` credential.
- **BOOK3PRO:** the producer's laptop, gameplay lanes. Its last items: PT fixes, CON-01, RAT-01/02, CAL-01 on real
  squads.
- **Git:** GitHub (public) = develop/main; private material lives in Bitbucket `futtoboru-private` (see PRIVACY.md).
  Never put LAN addresses, tokens or private art in the public repo.

## Open work, in order (pick up here)
1. Anything from the release pass above that is red (D31: fix first).
2. Producer plays 1888-89 in four sittings with [PLAYTEST.md](PLAYTEST.md); fix what blocks play the same day.
3. BOOK3PRO proposals (2026-12-01): PT-C02 visible training/XI feedback, PT-C04 candidate picks with committee and
   trainer opinions, PT-D01 Authorities screen, PT-D02 Personal details content.
4. Still-empty screens from the last audit: Transfers, Scouting, Staff, Board (check before building).
5. Parked by decision (don't start without a new decision): ECS default (E-06, E-19), calibration (CAL-*), season 2
   as a release (Phase 5), sound (SND-00), trial scenes (R-09).

## Branches left unmerged on purpose
| Branch | Why kept |
|---|---|
| `ws/Q-03-season-playthrough` | PlaythroughIT over a whole season; long test, merge when the release pass wants it |
| `ws/CAL-01-ecs-goals` | ECS calibration, stopped by the producer (no calibration until playtesters complain) |
| `b3/G-13-ai-friendlies` | WIP; G-13 itself landed through another branch, check before deleting |
| `b3/SND-00-sound-design` | parked by the producer |
| `feature/competition-completion-v1` | old (2026-06) pre-consolidation work, never merged |
| `worktree-fix-menu-goal-perspective` | ground art goal posts in perspective (45 PNGs + `ground_art.py`); small, cosmetic |

## Cleanup
- **Done 2026-12-01:** 168 GitHub branches already merged into develop deleted (producer approved); 13 remain (develop,
  main, the kept ones above, and today's merged E-21n, U-21, FIX-07, rel-0.6.1, rel06-handoff, safe to delete).
- **To do on WORKSTATION (local):** about 85 old sub-agent worktrees and ~300 merged local branches. From the main
  checkout: `bash tools/dev/cleanup_worktrees.sh --dry-run`, then without `--dry-run`. It removes only clean, merged
  `agent-*` worktrees and merged branches; dirty or unmerged ones are listed and kept (4 dirty: H-01b, P2-4s4, U-07,
  H-02; check them by hand).
