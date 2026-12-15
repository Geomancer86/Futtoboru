# Futtoboru: rules for every session (WORKSTATION and BOOK3PRO)

Read docs/CODE_GUIDE.md first; ROADMAP only for decisions.

Futtoboru is a football manager that starts with the 1888-89 Football League.
Java 17, Maven (`futtoboru-core`, `futtoboru-desktop`), libGDX 1.12 + VisUI.
Game data lives in `futtoboru-core/src/main/resources/gamedata/` (JSON packs, see `docs/DATA_MODEL.md`).

## Green first (D111, producer 2026-12-15): wins over every older line below
1. **Develop red (`jenkins/fast` or `jenkins/data`) = only fixes for the reds merge.** No feature, data or research merges into
   develop until the latest finished result of both is green. Running lanes finish and push; their branches wait.
2. **Test before merge.** Jenkins runs the branch, up to date with develop; a red branch does not merge. Until Jenkins posts
   branch results where the merging machine can read them: the lane's tests plus the ten guards, green on that same tree.
3. **One code lane per machine** (replaces D57/D94 lane counts and "every slot busy"), one Maven run at a time on BOOK3PRO.
4. **The per-merge run must finish in under 15 minutes.** Small tests run per merge; a test that builds the game world or plays
   weeks is `slow` and runs nightly. A named package run always adds `-Pfast` (BUILD.md "Test tiers").
5. **Jenkins publishes the names of failing tests**, not only the count, so either machine can fix a red.

## Now (D41, producer 2026-12-01): the December season "The secretary's desk"
1. **Game-breaking bugs** first, then the bug cards of `docs/design/SEASON_DEC_2026.md` (BUG-01..12).
2. **Gameplay and QoL lanes** from `docs/design/SEASON_DEC_2026.md` and the short horizon of `docs/design/PARITY_GAPS_PLAN.md`,
   in the planned order: each serves a VISION pillar and gives the secretary a visible choice or a "why" line. New UI on the
   screens those features touch.
3. **Full engine push (D45, producer 2026-12-01):** the freeze of D40-2/D41-3 is lifted. ECS engine (`match/ecs/**`), viewer and
   watch screen, calibration (CAL-01 to the E-20 bands) and instant-result changes are allowed, aiming at E-06 (ECS as default,
   flipped by the producer on 3 Dec, D53: ECS is the default; Classic stays a pickable mode). Sitting bugs still come first (D31); new gameplay
   numbers are `placeholder` (D30).
4. **Historical content (D42, D68):** research lands in the staging pack `docs/data/staging/` (`python tools/data/validate_staging.py`).
   **D68 (producer 2026-12-05): promotion into `gamedata/core` and season pack folders is allowed now**, no date gate: promote
   what passes its gate, run validate.py + its tools/data pytest files (PM: full suite per batch, D74), and re-pin any golden it moves (D31).
5. **D46 (producer 2026-12-02):** words + 1-5 stars (spread follows the observer, `PerceptionStars`) are the rating form for
   everything the game judges. No human testing until the playtest on Fri 4 Dec: every lane adds unit tests plus a headless
   layout/flow test for each screen it touches.
6. **D57 (Council FUT-04, producer 2026-12-03):** no sound until after 15 Dec; lanes WS 4 + 1 fix, B3 2 then 3; one BOARD/log
   commit per merge batch. **D69 (producer 2026-12-05): there is no feature freeze.** The 12/20 Dec freezes and the 9 Dec lever
   wait are void; features, QoL and content keep landing every day, and tags ship whatever develop holds (D68).
7. **D80 (producer 2026-12-07): a new country is data only.** England is a country like any other; no new country/competition
   id literal or era year constant in main Java (guard 10); rules read through `CountryContext` and dated, per-country data.
8. **D82 (Council FUT-05, producer 2026-12-08):** release plan in `futtoboru-private/consejo/FUT-05/index.html`. The scored review
   copy goes out only when every checklist item (G1-G9, L1-L9) is ticked; Spanish comes after the release; 1965 careers start at
   the opening Saturday by default; open transfer market; two research lanes on Argentina beside the 4+1 code lanes; full pace
   until the weekly credit is spent, then stop until the reset.
9. **D85 (producer 2026-12-08): Argentina's regions and the 1967 Nacional come first** after bugs, in research, design and code:
   the 1965-72 regional leagues (Córdoba, Tucumán, Mendoza...) as data, the 1967-72 Metropolitano/Nacional exactly as sourced
   (who qualified and how), and a pickable 1967 Argentina start where interior clubs (Talleres, Belgrano...) play their
   real route, only where history supports it.
10. **D86 (producer 2026-12-08):** a second round on 1965-and-later tactics, shapes, orders and positions rides the current
   lanes below D85. Once it and calibration merge, the **tactics lab** (a seeded headless tactic search) may run long, on
   Jenkins/Toshiba only, never in lanes; its best tactics go to `<game folder>/tactics/` and `futtoboru-private/tactics/`,
   and any unbeatable tactic it finds is a balance bug (D31).
11. **D87 (producer 2026-12-09): the release is delayed, no date.** Keep pushing data, seasons, features, QoL and UI toward
   VISION as planned (pace: D111); Argentina 1965+ must be top notch in gameplay (D85 first after bugs).
   No playtest jars or human sessions until the producer asks. Save size is not a goal (only freezes are bugs).
12. **D88 (producer 2026-12-09): playable national sides now** (D44's 1.x item pulled forward), after the D85 cards: a dated
   international calendar as data for every country (qualifiers, continental championships, cups, friendlies, tours, by their
   period names: the Jules Rimet Cup, the Campeonato Sudamericano), call-ups from all clubs, and a national-team job (squad,
   scouting, staff, the authority's budget, matches on ECS). No tournament or year in Java (D80).
13. **D89 (producer 2026-12-09): authority politics** for every authority from dated data (design in
   `futtoboru-private/argentina/timeline.html` §7, then AUTHORITY_POLITICS.md): elections, blocs and lobbying, a chosen
   vision with measurable aims, advisors with an alignment, corruption as risky fiction with a clean path that also wins.
   Modern office-holders are generated; no living person is named or tied to corruption. Argentine research runs
   chronologically from 1967 (1978 and 1986 starts next).
14. **D91 (producer 2026-12-09, weekly quota): research moves to BOOK3PRO.** WS starts no new research lanes (running
   ones finish; the WS PM still folds B3's research); B3 puts its slots on the research queue. WS continues planned and
   running work with the **tactics board (D90, TB-01..12) first** among new code lanes after bugs; the producer gets a
   playtest jar as soon as the board (TB-01..05) is on develop. This replaces D82's two Argentina research lanes on WS.
15. **D92-D110 (Council FUT-07, producer 2026-12-14):** **1.0 is the 1965 game** (England/Scotland 1965-66, Argentina
   1965/1967 on ECS; 1888-93 a later milestone, D104). **Depth first** (D105): no new system until one 1965 or 1967 season
   is finished by hand; features inside existing systems keep landing. WS lanes **2 by day, 3 at night** (D94); WS takes
   B3's unbuilt code cards, 48-hour owner rule (D96); D91 stands, WS only packs folded research (D97); credit full pace to
   85 %, then reds and merges only (D98). Pictures (local HTML) instead of sittings until the producer asks (D95).
   FIX-FAMOUS-SCO stays uncommitted and `jenkins/data` red until B3 returns (D92). Every ecs-0.x merge logs its 1888-89
   and 1965-66 band line (D101); 1965 money gets one more round, then waits for a source or a played season (D102);
   sound off until a listening sheet (D103). Untouched training: ask once (D93); national post pickable at New Career
   (D100); politics opt-in by rung (D106); three featured starts (D109). **A decision gets its ROADMAP row within the
   hour; a PM builds only from a row (D110).**
If an item is not in the plan, it waits. A lane that finds a bug in its area fixes it in the same branch (D31).

## Tests: the whole rule (D40; one statement, BUILD.md "The gate" says the same)
Never run again what already ran on the same commit. Tests check the code you wrote, not the whole game.
1. **While coding (D81 lean tests):** one focused unit test per fix or feature and run only those by name:
   `./mvnw -B -q -pl futtoboru-core -Dtest='MyNewTests' -Dsurefire.failIfNoSpecifiedTests=false test`
   (or `tools/test-changed.ps1`). A headless screen test only when a screen's layout changes.
2. **Jenkins gate (producer 2026-12-10): the guards and the batch checks run on the WS Jenkins, not on your machine.**
   Within ~5 minutes of every move of `develop` (a merge), its commit gets a fast-tier build (the whole unit suite, ten
   guards included), GitHub status `jenkins/fast`, and the full `tools/data` pytest, status `jenkins/data`. Branches are
   not built (they are deleted at merge). Lanes run only their step-1 tests (plus `validate.py` and the touched
   `tools/data` files for data), push, and start the next card; the merger reads develop's statuses. Read a verdict:
   `gh api repos/Geomancer86/Futtoboru/commits/<sha>/status --jq '.statuses[]|.context+" "+.state+" "+.description'`.
   Red = fix now (D31). No status 90 minutes after a push (Jenkins down): fall back to the local run below.
   **Fallback only:** your tests plus the ten guards in one run (D57; guard 10 is DC-01, D80):
   `-Dtest='MyNewTests,UiThemeTest,LanguageBundleKeysTest,LoggingStyleGuardTest,GameFormatGuardTest,DayOrderTest,MenuEntriesTests,BundleDuplicateKeysTest,EcsDeterminismGuardTest,JdkRandomnessGuardTest,HardcodeRatchetGuardTest'`.
   Guard 10 `HardcodeRatchetGuardTest`: country/competition id literals and era year constants in main Java may only go down (lower `hardcode-baseline.json` with `-Dhardcode.write=true`). `TestlandSeasonTest` (a fictional country, data only, plays a season) runs in the nightly only (D81); `testland-allowlist.txt` (what still needs Java) may only shrink.
   The per-batch fast tier and the full data pytest are the gate's job now (no PM runs them locally). **Red rule (D57):** one owner,
   30 minutes, then `git revert -m 1` the merge (an owner already landing the fix may hold it).
   Data change: also `python tools/data/validate.py` and the `tools/data` pytest files for the data you touched (by name);
   the full `python -m pytest tools/data` per merge batch is the `jenkins/data` status (was the PM's local run, D74). Docs-only: nothing.
3. **Push and stop** (the merge waits for green, D111). No `./mvnw verify` (that is ~600 tests), no `tools/test_level.py --run`, no `-Pslow/-Pfull/smoke`,
   no season/soak/bot runs, no UI playthrough, no launching the game, no re-test after merging develop, no waiting on Jenkins.
   To build a jar: `./mvnw -B -DskipTests package`.
4. **The PM merges only a green branch onto a green develop (D111).** Read both statuses on GitHub first; pending is not green.
   Red → fix now (D31), nothing else merges. Jenkins is on the WS home LAN; its statuses are on GitHub, so BOOK3PRO reads them
   from anywhere. The nightly daily tier still runs as before.
5. **Long tests** (full, smoke, `PlaythroughIT`, soak) run only on Jenkins, unattended, and once before a 0.x.0 release.

## Briefing a lane (PM)
The lane reads this file by itself: never paste rules into a brief. A brief is at most 15 lines: item id and goal, the
screens/files in scope, what "done" looks like for the player, the branch name, "report one line when pushed".
Sub-agents run on Sonnet by default (`.claude/settings.json`); pass `model: "opus"` only for hard bugs, saves or
determinism. One lane per item, one worktree per lane; no lane over ~45 minutes: split the item instead.

## Before you start
1. `git fetch origin` and read `docs/BOARD.md` (claims, locks, ready) and the other machine's log in `docs/log/`: what it claimed, merged or left half-done.
2. Claim your item in `docs/BOARD.md` (the machine's PM does it; commit + push to develop) before writing code. Lanes never edit BOARD or the logs; they report to their PM (D33, R-FUT-5).
   **Queues (2026-12-06):** "B3 next" is BOOK3PRO's alone: WORKSTATION never builds a card from it (hand one over in the log
   first). Every lane is claimed before launch, branch pushed or not. The PM who merges a card deletes its row from every
   BOARD queue and its claim in the same BOARD commit. A PM whose queue holds fewer than 3 takeable cards (deps merged, no
   branch on origin) refills it from "Ready to take" by itself; the other machine's PM keeps "B3 next" at 5+ when it writes cards.
3. Plan and decisions: `docs/ROADMAP.md`. Build and setup: `docs/BUILD.md`.

## Git rules (both machines are equals, decision D8)
- One item = one branch from `origin/develop`: `ws/<item>` on WORKSTATION, `b3/<item>` on BOOK3PRO.
- Tests: the section "Tests: the whole rule" above is all of it. Never your own wait loop on a build.
- **Never run the UI playthrough or launch the game on the WORKSTATION desktop** (it pops a window while the producer works). Show the producer a build only when they ask.
- A new test class over 2 s gets `@Tag("slow")`.
- Each machine merges its own green branches into a green `develop` (D111).
- **Delete the branch at merge (D49, producer 2026-12-02):** whoever merges a branch into `develop` deletes it on origin
  right after (`git push origin --delete ws/<item>`) and drops the local branch and worktree. Parked or unmerged work keeps
  its branch. There are no per-branch Jenkins jobs: Jenkins builds `develop` only; a branch is checked by hand with
  "Futtoboru DEV" → Build with Parameters → `BUILD_BRANCH=<branch>` (BUILD.md "CI").
- Never force-push. Never rewrite `develop` or `main`. `main` only gets tagged releases (fast-forward from a green `develop`); agents may do them (D25).
- Parallel agents on one machine: one `git worktree` per item; never work in another session's worktree.
- Record a handover line at the bottom of your machine's log (`docs/log/<MACHINE>.md`) when you stop mid-item.

## Bugs and AI clubs (D31)
- **No open bugs.** A bug you find is fixed now (this lane, or a fix lane started at once), at most one or two prompt
  rounds later, before more feature work. Never log "open, not fixed" and move on; never ask whether to fix a bug.
  A fix that changes seeded expectations re-pins them. Start every session by fixing any bug BOARD/STATUS still lists.
- **AI clubs get every system the player's club has** (friendlies, team sheet, contracts, recruitment...) unless sourced
  history says clubs of that season didn't. Each gameplay lane builds the AI side too.

## Content rules
- **New language keys go in `mods/language/fragments/en_uk/<LANE-ID>.properties`**, never in the base bundles (BUILD.md).
- This repo is **public**: follow `PRIVACY.md`. Business-private material goes to the private Bitbucket repo
  `Geomancer/futtoboru-private`, cloned outside this clone (`C:\git\futtoboru-private`).
- `docs/archive/` holds unverified AI drafts from 2025. Do not treat them as facts or specs.
  Known errors: offside in 1888 was the **3-player rule (1866-1925)**, not 2; no penalty kicks before 1891;
  no cards; one umpire per side plus a referee off the pitch.
- Game data is JSON in `futtoboru-core/src/main/resources/gamedata/` (`docs/DATA_MODEL.md`): stable string ids that never change (renames via `aliases.json` + rename log), a source per record. Run `python tools/data/validate.py` and the touched `tools/data` pytest files on every data change (full suite: PM per batch, D74).
- A new data record gets its runtime number with `python tools/data/assign_ids.py`; `ids.json` is append-only (never
  edit or delete a number; a removed record goes to `retired`).
- Match results come from the ECS engine (D20), the default since D53; the instant result (`MatchSimulator`, Classic) stays a pickable mode.
  Gameplay lanes never wait for the engine. Unresearched
  gameplay data may be `placeholder` (listed for review) so research never blocks a lane (D30).
- Real historical results/fixtures (`docs/data/results_*.csv`, later `seasons/*/results.json`) are reference data (D17):
  engine calibration in test code, and history for seasons before the start season. Game code must never read them
  to decide or schedule a match the player plays.
- Keep new docs short and few. Update `docs/STATUS.md` instead of writing new summary files.
