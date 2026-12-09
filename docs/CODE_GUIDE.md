# Code guide (read this before coding)

One page on how the code works today. Decisions: [ROADMAP.md](ROADMAP.md). Build and tiers: [BUILD.md](BUILD.md).
Data: [DATA_MODEL.md](DATA_MODEL.md). Claims: [BOARD.md](BOARD.md). State: [STATUS.md](STATUS.md).
Package paths below are under `futtoboru-core/src/main/java/com/rndmodgames/futtoboru/` unless written in full.

## Modules and packages
- `futtoboru-desktop`: `DesktopLauncher` (the game), `MatchViewerLauncher` (2D viewer), `SmokeRun`. No game logic.
- `futtoboru-core`, package `com.rndmodgames.futtoboru`:
  - `game/` the libGDX `Futtoboru` application and `GameSession`; `screens/` top-level screens (menu, new game, `MainGameScreen`).
  - `engine/` the day loop and its managers (`season`, `temporal`, `cup`, `contracts`, `finances`, `injuries`,
    `committee`, `jobs`, `recruitment`, `era`, `messages`, `report`, `team`, `simulation`, `random`).
  - `data/` the model (Club, Player, Person, Match, Competition, Message...), saved in the game.
  - `system/` `DatabaseLoader`, `SaveGame`, `system/data` (`GameData`, `IdAllocator`), `system/save`, `system/generators`.
  - `menu/` in-game navigation; `tables/` one VisUI table per in-game screen; `dialogs/`, `ui/` (theme, scale, dialogs, gfx).
  - `match/ecs/` the event/possession ECS engine (D5; WORKSTATION's lane); `match/engine/` the old 2D prototype (viewer only).
  - `history/` history screens' data (the only main code allowed to read real results, D17).
  - `com.rndmodgames.localization` (`LanguageModLoader`, `GameFormat`); `com.rndmodgames.components`, `darkblade` (shared UI bits).

## Application, session, data (RF-01)
`Futtoboru` owns one root `RandomSource`, one `GameSession` (`getSession()`) and the database. `GameSession` gives the
screens the current `SaveGame` (`getGame()`), `database()` (`DatabaseLoader`), `navigation()` (`ScreenNavigation`) and
`progress()` (`UnsavedProgress`). Screens never reach static state; most engine code still calls `DatabaseLoader.getInstance()`
(see "Engine context" below for the way out, one area per lane).
`DatabaseLoader` builds the world (clubs, people, competitions) from `GameData`, seeded by `random().fork("database")`.
`SaveGame` is the whole game state (date, clubs, messages, seed, ids allocator).

## Engine context (RF-02): one area per lane
An engine area takes what it needs in a context record instead of looking it up. Proof: `engine/training` takes
`TrainingContext(game, database, random, messages)`; the day loop builds it from the session
(`FuttoboruGameEngine.trainingContext()` = `TrainingContext.of(gameInstance.getSession(), gameInstance.random(), messageManager)`)
and calls `Training.daily(ctx, date)`. Helpers that only need data take the derived value (`TrainingRules rules`,
`TrainingRules.of(database)`); screens pass `TrainingRules.of(game.getSession().database())`. To move the next area:
1. Add `<Area>Context` (record) with `of(GameSession, RandomSource, ...)`; the day loop passes it.
2. Replace every `getCurrentGame()` / `DatabaseLoader.getInstance()` in the package by the context or a parameter;
   callers outside the area that have no session yet may call `DatabaseLoader.getInstance()` themselves (their area is
   counted below and gets its own lane).
3. Prove no behaviour change: a seeded 60-day `PlayerBot` run's `SaveCodec.encode` text is byte-identical before and
   after; the area's tests unchanged in what they assert.
4. Add the package to `EngineContextGuardTest.CLEAN`.

Lookups left in `engine/` (`getCurrentGame(` + `DatabaseLoader.getInstance(`, 2 Dec 2026, 197 in all): engine root
(`FuttoboruGameEngine` and siblings) 76, `recruitment` 28, `jobs` 14, `temporal` 13, `messages` 12, `contracts` 11,
`season` 8, `committee` 8, `simulation` 6, `finances` 5, `fans` 5, `cup` 4, `injuries` 2, `team`, `report`, `morale`,
`era`, `discipline` 1 each; `training` 0 (guarded).

## Game data
`GameData` loads the packs listed in `gamedata/index.txt` (today `core/`: clubs, people, competitions, `seasons/<id>/`,
`era/`, `recruitment/`, `text/`...), then the optional packs in `<game folder>/mods/data/<pack>/` (MOD-01b). Ids: stable string ids, renames via `aliases.json`, runtime numbers from
`tools/data/assign_ids.py` into append-only `ids.json`, a source per record (see [DATA_MODEL.md](DATA_MODEL.md)).

## The day loop: `engine/FuttoboruGameEngine.continueGame()`
`nextAction()` decides the Continue button (draw message, match preview, continue). One `continueGame()` is one day:
`startDay()`, `matches.compute` (ECS only, may run on a worker), `finishDay()`. Each part is a named `step("...")`;
the order is pinned in [day_order.txt](../futtoboru-core/src/test/resources/day_order.txt) (`DayOrderTest`, ORD-01).
1. `startDay` (today): `settleInterval` (a match left at the half), `deliverScheduledMessages(today)`; stop if a
   mandatory draw letter is unread; `matches.simulate` collects the day's matches (the instant engine plays them here).
2. inishDay: matches.apply (MatchResultRecorder), then date + 1 and, on the new date: era meetings (W-05, Living History only), era delegate (W-13: the club delegate's letter before a meeting), era penalty vote (VOTE-91: the spring 1891 penalty-kick letter and its April/June result), era expansion (ELECT-92: the 1892 expansion campaign letters and AI canvass), era announce, era levy (RULE-91: a League levy on its day), era offices (ASM-02: a body office whose term ends is voted, news + new holder), era presidency (ASM-10: the invitation to stand for an authority's chair, the president's agenda letter, the executive's questions settled with the casting vote), injuries, influenza (FLU-01), call-ups (internationals.callups, CALL-UP),
   scripts, authority schedule, continental cups (CONT-09: a UEFA cup edition at its season start), postponements (POST-01: frost/flood), cup scratches (FIX-LINDEBT3: an AI club on bare books gives up an away cup tie whose fare it cannot meet), Alliance founding (ALL-01b), league founding (SCO-1890), club arrivals (CLUB-ARRIVALS: a later pack's club on its founding day), detail pending (LD-11: a background league's detail change on its opening day), committee, preseason, redenominations (ECO-09: new franc, cruzeiro novo, peso ley), job openings, month reset (1st), member dues and board loans (1st, ECO-15), loans (TRF-07: returns at the season's end, AI loans on Mondays), contracts, recruitment,
   candidate sources, signings, opponent watches (`matchday.watch`, OPP-WATCH), chief scout orders (`matchday.scout`, GP-03a), training, trainer hiring, spirits, words (+ `words.ai`), `motions.ai`, `motions.tabled` (DEPTH-PRESS), `press.ai`, `press.letters` (DEPTH-PRESS), `board.asks`, `family` (SUCC-05: the marriage letter, a child born), discipline,
   unrest, supporters' petitions (DEL-01a), `deliverScheduledMessages(newDate)`, weekly paper, reply marks, inbox delegation (DELEG-01/DEL-01a), inbox trust (DEL-01d: delegated answers judged by their outcome), inbox budget (NP-03: weekly cap + digest, quiet week).
3. Daily attributes, weekly snapshots, weekly expenses; `friendlies.ai`, `reserves.friendlies.ai` (XI2-FR), `gate.ai`; per club `CompetitionScheduler`
   proposed/scheduled matches; `Autosave.afterDay`; `MainMenuManager.updateDynamicComponents()` (null in tests).
Every step runs every club, the AI clubs and the player's alike; weekly/monthly systems run daily and check the date.
Add a daily system as a static `X.daily/afterDay(game, date, random)` call wrapped in `step("name", ...)` at the right
place here (and its line in `day_order.txt`), not inside a screen.

## Match path today
`MatchSimulator` (`engine/simulation`): `TeamSheets.kickOff` freezes both sheets (G-01), the `MatchEngine` from
`MatchEngines` gives score and scorers (`InstantMatchEngine` default; `-Dfuttoboru.match.engine=ecs` uses
`EcsMatchEngineAdapter` over `match/ecs/EcsMatchEngine`), then goal minutes and gate. `MatchResultRecorder.play/record`
does everything that follows (tables, money, injuries, letters). The ECS internals and viewer (`match/ecs/view`) are
WORKSTATION's lane: design in [design/MATCH_ENGINE_ECS.md](design/MATCH_ENGINE_ECS.md); stay out of `match/ecs/**` unless claimed.

## Screens and UI
- `menu/MainMenuManager` shows in-game screens (`openMenuEntry(GameScreenId)`); `GameScreenId` numbers never change
  (saved in `Message.actionScreen`). A new menu button = one entry in `MenuEntries` (+ `DRILL_DOWNS` for sub-pages).
- `ui/UiTheme` tokens from `ui/theme.json` (no colour/size literals); `ui/UiScale` (`new Stage(UiScale.newViewport())`,
  `updateStageViewport` in `resize`); `ui/UiDialogs` (`confirm`/`info`/`show`, Esc = cancel). UI rules: [design/INTERFACE_GUIDE.md](design/INTERFACE_GUIDE.md).
- Text: `LanguageModLoader.getValue("key")`, key in all four `resources/mods/language/BaseBundle_{en_us,en_uk,sp_sp,sp_la}.properties`.
  Dates and numbers through `GameFormat`.

## Saves
`system/save/SaveCodec.encode/decode` (JSON, `SAVE_VERSION = 16`, each version listed on the constant; v16 = NAT-14a the player's national post). Format change: raise `SAVE_VERSION`, add the step in
`SaveMigrations.migrate`, keep old saves in `src/test/resources/saves/` loading. A new optional field needs no bump.
`Autosave` (1st of the month, season rollover), `SaveSlots`. v0.4 saves (no version) are not loaded (D15).

## Randomness
Never `new Random()`/`Math.random()`. Fork the root: `game.random().fork("match:" + id)`, or `Futtoboru.randomOf(game)`.
Stream names contain what makes the draw unique (club, day). Same seed = same game; saves store the seed.

## Tests and tiers (details in [BUILD.md](BUILD.md))
- Before a push (D40) a lane runs only its own new tests plus the four guard tests, once; no fast-tier gate, no
  slow/soak/bot seasons, no playthrough. The rule is CLAUDE.md "Tests: the whole rule".
- Tags: untagged = fast tier (`./mvnw test`); `@Tag("slow")` (`-Pslow`/`-Pfull`) and `@Tag("soak")` (`-Psoak`) run in
  Jenkins' one unattended daily verdict (D36-1); a 0.x.0 release also needs the hand-played script. A test over ~2 s is slow.
- Autotests (`src/test/.../autotest`): `PlayerBot` plays as the human through the screens' calls, `GameInvariants`
  checked daily; `GameplayShortTests`/`GameplayMidTests` (slow), `GameplayLongTests` (soak).
- Seeded tests pin numbers: a change in draw order can move them; re-pin only on purpose and say so.

## Guard tests that fail the build
| Guard | Fails on |
|---|---|
| `ui/UiThemeTest` | colour/size literals in UI code; unknown theme tokens |
| `ui/LanguageBundleKeysTest` | a missing bundle key; hard-coded label/button/message text |
| `ui/GameFormatGuardTest` | locale formatting (`String.format`, `DateTimeFormatter.ofPattern`...) outside `GameFormat` |
| `system/LoggingStyleGuardTest` | `System.out/err`, `printStackTrace`, `Gdx.app.log` (use `Log`) |
| `match/ecs/JdkRandomnessGuardTest` | JDK RNGs (`SplittableRandom`, `ThreadLocalRandom`), `nextGaussian` |
| `match/ecs/EcsDeterminismGuardTest` | Gdx, clocks, hash order, `Math` transcendentals, statics in `match/ecs` |
| `history/ReferenceDataGuardTest` | main code outside `history/` reading real results (D17) |
| `engine/EngineContextGuardTest` | `getCurrentGame()` / `DatabaseLoader.getInstance()` in an engine package moved to a context (RF-02) |

## How to add a feature
1. Claim it in [BOARD.md](BOARD.md); branch `b3/<item>` or `ws/<item>` from `origin/develop` (own worktree).
2. Data first: JSON in `gamedata/core/` with sources, `assign_ids.py`, `validate.py`, `pytest tools/data`.
3. Model: fields in `data/` (optional, so old saves load) or a migration step if not.
4. Logic: a class in the right `engine/<area>/`, hooked into `continueGame()` or `MatchResultRecorder`; randomness by `fork`.
5. Letters: `MessageManager`, texts as bundle keys in all four bundles.
6. Screen: a table in `tables/<area>/`, a `GameScreenId` + `MenuEntries` entry, `UiTheme` tokens, `UiScale`.
7. Tests: unit tests in the same package (fast), a seeded season test if it runs daily (`@Tag("slow")`); `PlayerBot` step if the human uses it.
8. Merge `origin/develop`, affected tests + `test_level.py --run` green, merge to develop, DONE line in `docs/log/<MACHINE>.md`, `STATUS.md`.

## Where things live
| Concern | Class / file |
|---|---|
| Day advance | `engine/FuttoboruGameEngine` (`continueGame`, `nextAction`) |
| Fixtures, competitions | `engine/AuthorityManager`, `engine/ScriptsManager`, `engine/temporal/CompetitionScheduler`, `engine/cup/` |
| League tables | `engine/simulation/LeagueStandingsManager` |
| Friendlies | `engine/temporal/FriendlyArranger` |
| Team selection | `engine/team/TeamSheets`, `TeamSelector`, `SecondEleven` (RES-01 reserves); UI `tables/squad/TeamSheetEditor`, `SecondElevenCard` |
| Match result | `engine/simulation/MatchSimulator`, `MatchResultRecorder`, `InstantMatchEngine` |
| Match report | `engine/report/MatchReport` |
| Era rules and events | `engine/era/`, `gamedata/core/era/` |
| Contracts, wages | `engine/contracts/ContractManager`, `seasons/<id>/contracts.json` |
| Money | `engine/finances/`, `seasons/<id>/economy.json` |
| Committee, jobs, staff | `engine/committee/CommitteeManager`, `engine/jobs/JobManager`, `ClubStaffManager` |
| Recruitment | `engine/recruitment/Recruitment`, `CandidatePools`, `CandidateSources`, `Shortlists`, `Signings` (offers), `Registrations` (rules.json), `Poaching`; UI `tables/recruitment/ShortlistScreenTable`, `SigningForm`; `gamedata/core/recruitment/` |
| Injuries, treatment | `engine/injuries/InjuryManager`, `Treatments` (MED-01: sponge and rest / bone-setter / play on, committee default, AI rule); UI `tables/injuries/TreatmentLetterActions` |
| Hidden ratings, perception | `engine/recruitment/Perception`, `Observers`, `ClubJudges` (any club's estimates for AI decisions, SCT-03); UI `tables/recruitment/PerceptionCard` |
| Inbox letters | `engine/messages/MessageManager`, `data/Message` |
| World build | `system/DatabaseLoader`, `system/data/GameData`, `system/generators/` |
| Save / load | `system/save/SaveCodec`, `SaveMigrations`, `Autosave`, `SaveSlots` |
| Random | `engine/random/RandomSource`, `SplittableRandomSource` |
| Navigation | `menu/MainMenuManager`, `GameScreenId`, `MenuEntries`, `ScreenNavigation` |
| Theme, layout | `ui/UiTheme` + `resources/ui/theme.json`, `ui/UiScale`, `ui/UiDialogs` |
| Language | `localization/LanguageModLoader`, `GameFormat`, `resources/mods/language/` |
| Logging | `system/Log` (categories like `Log.ENGINE_GAME`) |
