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
- **Last release:** `v0.6.0-alpha` (main, 2026-11-28). Release pass for the next tag: see "Release" below.

## Release (REL-0.6)
Pre-release long pass run on the EXECUTOR_BACKUP VM directly over SSH (the Jenkins controller was down), from fresh
clones, JDK 17, xvfb, each run with its own HOME:

| Run | Commit | Profile | Result |
|---|---|---|---|
| dev-smoke | e4c131dd | `clean verify -Pfull,smoke` (incl. DesktopSmokeIT, PlaythroughIT) | _pending_ |
| dev-soak | e4c131dd | `-Psoak` 16 seeds × 3 seasons + GameplayLongTests 3 × 5 + EcsSeasonSoakTests | _pending_ |
| e21n-smoke | f42daefd | `-Pfull,smoke` | _pending_ |
| u21-smoke | 49766589 | `-Pfull,smoke` | _pending_ |
| final | _develop after E-21n + U-21_ | smoke + soak | _pending_ |

Re-run by hand: `~/rel06.sh <name> <sha> smoke|soak` on the VM (`executor2@<vm ip>`, key `id_ed25519_darkblade`); status
in `~/rel06/<name>.status`, log in `~/rel06/<name>.log`. Script copy: `tools/dev/rel_pass_vm.sh`.

**Tag name, decide before tagging:** BUILD.md says a 0.x.0 tag needs the four hand-played PLAYTEST sittings (D36-1)
and ROADMAP D22-4 defines v0.6.0 as "the physics engine is the default". Neither is true yet. Recommended:
**`v0.6.1-alpha`** (or `v0.6.0-beta` once the producer has played four sittings). Tagging plain `v0.6.0` needs a
ROADMAP decision row that amends D22-4/D36-1.

## Machines and CI
- **WORKSTATION:** main dev box (Threadripper). Maven needs JDK 17 (`JAVA_HOME` set by hand; the default JDK 25
  changes GameFormat output).
- **EXECUTOR_BACKUP:** Ubuntu VirtualBox VM on WORKSTATION (24 vCPU / 32 GB, xvfb). It is the Jenkins build agent
  and SonarQube host. After a power cut its state is "aborted": run
  `VBoxManage startvm EXECUTOR_BACKUP --type headless`. Disk 87 % full (13 GB free): clean `/home/jenkins/workspace`
  and `~/rel06` before big runs.
- **Jenkins controller:** the old Dell Inspiron (LAN .102) has a **failing disk** (SMART failed, reallocated sectors).
  Being migrated to the TOSHIBA laptop (.220) from the verified backup `F:\backups\inspiron-2026-12-01\` (624 MB).
  Don't put load on the Inspiron. Jobs: "Futtoboru DEV" (fast tier per develop commit), "Futtoboru Soak" (manual).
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
| `feature/ui-auto-scale` | old auto-scale experiment, 400k lines of assets; superseded by U-20 scale settings |
| `worktree-fix-menu-goal-perspective` | ground art goal posts in perspective (45 PNGs + `ground_art.py`); small, cosmetic |

## Cleanup done / to do
See "Cleanup" in `docs/log/WORKSTATION.md` (2026-12-01) for what was removed. Rule: delete only branches already
merged into `origin/develop`, and only worktrees that are clean and have no live session.
