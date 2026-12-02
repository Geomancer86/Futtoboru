# Play first: slice designs (D36)

One doc, one short section per D36 slice. Pillars and pace targets: [../VISION.md](../VISION.md). Hand-played script:
[../PLAYTEST.md](../PLAYTEST.md). Order of work on BOOK3PRO (D36-2): PT-01, LP-01, FS-01, CAL-00 (all merged, see
`docs/log/BOOK3PRO.md`), then the producer plays 1888-89 in four sittings and fixes the same day; the slices below
that are still open wait for the play reports (designs are free, D36-6; code lanes are capped, D34). Sizes: S = under
an hour of agent work, M = a lane, L = several lanes. Placeholder rule: new numbers are `placeholder` or `estimate`
with a note (D30 A3) and land in the PH-01 register. AI clubs follow D31 in every slice.

Checked against the code on `b3/DOC-03-council-docs` (cut from develop 33db717f).

## LP-01 Loop probe (status: merged)
- **Goal:** measure the loop from the bot's log, not set it by hand: decisions per game week, dead days, longest dead run.
- **Exists:** `autotest/LoopProbe` (pure over `PlayerBot` events), lines `AUTOTEST <scenario> - loop ...` in the
  `GameplayRun` report; flags: dead run over 14 days, a month with under 2 decisions, a week over 25; `LoopProbeTest`.
- **Gap:** it does not report days (or presses of Continue) from game start to the first kick-off, which is VISION's
  first target. Add that line (S). The bot's numbers describe the bot; the human's come from PLAYTEST.
- **Data:** none. **AI side:** none (it reads the player's club only). **Check:** the report prints the first-kick-off
  line on the short scenario. **Size:** S.

## FS-01 First-day letter and a presented August (D36-10; status: merged, one part open)
- **Goal:** a first sitting that reaches a kick-off. The game starts on **1 April 1888** (`seasons/1888-89/season.json`
  `start`); the first League Saturday is 8 Sep. So the "August" is really April to early September (open question 1).
- **Exists:** `engine/preseason/Preseason`: committee welcome on day one (members, ground, money, wage band), then dated
  items with a button each: retained list (day 1), training (3), friendlies (5), candidates (8), team sheet (10 days
  before), reminder (3 days before). Items clear when done, are never repeated, only the player's club is guided.
  "Continue to event" (Q-02) skips quiet days. Committee expectations follow at the committee's first meeting.
- **Open part:** practice matches. The pre-season only asks the secretary to arrange 2 friendlies; nothing is
  *presented* as dated practice matches. Rule: from the game start to the first League match every club (AI included)
  gets 2-4 practice friendlies on Saturdays or weekdays, arranged by the existing `FriendlyArranger`, with the letter
  naming the dates. Dated, not scripted: the opponents come from the friendly rules, not from real fixtures (D17).
- **Data:** `seasons/1888-89/friendlies.json` or `economy.json` (friendly chances, estimate); the letter text is in the
  language bundles. A sourced practice-match custom is a research item; until then `placeholder`.
- **AI side:** every club's pre-season uses the same friendly path (D31); nothing extra to build.
- **Check:** PLAYTEST sitting 1: first kick-off inside 15 minutes; `PreseasonTests` still green; a seeded bot run has
  at least 2 played friendlies before the first League Saturday. **Size:** S for the practice matches.

## CAL-00 Instant result to the E-20 bands (D36-3; status: merged)
- **Goal:** the shipped match path plays like 1888: 4.45 goals a game; 59/17/24 home/draw/away; one contract for both engines.
- **Exists:** `InstantMatchEngine` (Poisson goals; 4.40 goals, 58.4/17.4/24.2 over 1,584 matches per the log),
  `MatchEngineCalibration` harness and `MatchEngineCalibrationContractTest` (instant in the fast tier, ECS `@slow`).
  Note: `ClubStrength` (D19-1) was removed by CAL-01b: the RAT-01 per-man ratings replace it (D39).
- **Open:** (a) injuries per match is not in the contract yet (the bot season had 436 injuries in 578 matches before
  CAL-00; the physics engine has about one a match): add a band (S); (b) the seeded expectations pinned by the old
  scoreline distribution (gates, committee, economy) need one re-pin pass on purpose (D31); (c) at E-06 decide whether
  the instant result stays as the off-screen path (that would amend D22-3).
- **Data:** the bands live in test code (reference results, D17). **AI side:** same engine for every match, so AI
  results get the same bands. **Check:** contract test green for both engines; mid bot run's goals/game within the band.
  **Size:** S.

## PH-01 Placeholder register (D36-5)
- **Goal:** the number of unsourced numbers is printed per release and falls; numbers change only for bugs until the
  one calibration pass (CAL-01, after E-06).
- **Rules:** `tools/data/validate.py` writes `docs/data/PLACEHOLDERS.md` (count per file and per kind, split into
  `placeholder`, `estimate`, `low`; the file is generated, never hand-edited) and prints the total; STATUS.md shows the
  total. The release checklist copies the total into the tag message.
- **Data:** every `confidence` / `source` field already in gamedata (`validate.py` has `CONFIDENCE` and `DATA_CONFIDENCE`).
  Gap: constants that live in Java (committee weights, perception sigma, signing wants, training effects, fan rules
  partly in `fans.json`). Rule: a tuning constant that matters moves to `gamedata/core/<area>/` with a confidence, one
  area per lane, so the register sees it. Those moves are not part of PH-01 itself (M, later).
- **AI side:** none; the register counts what AI and player clubs share. **Check:** `python tools/data/validate.py`
  prints the total; `python -m pytest tools/data` has a test that the register file is current. **Size:** S.

## D36-8 Committee ratifies the eleven (amends G-01)
- **Goal:** the player proposes the team sheet; the committee ratifies it and may overrule **one place** when its
  confidence in the secretary is low, with a letter that says why. The vote was 12-9-2; it must be gentle.
- **Rules:** at kick-off freeze (`TeamSheets.kickOff`, which already freezes both sheets): if confidence is below
  `overruleBelow` (placeholder 35, "Uneasy" or worse) and a seeded draw `fork("overrule:<match>:<club>")` under
  `overruleChance` (placeholder 0.3) succeeds, the committee swaps one place: a committee man's favourite (a local man, an
  amateur, or the captain's choice) for the lowest-rated man on the sheet who is not the captain. Never the keeper unless
  he is out of position. Never in friendlies of the first month, never when confidence is at or above the threshold,
  at most one overrule a month. The letter (category JOB) names the man in, the man out and the reason in period words.
  The Team Sheet screen shows the committee's mood next to the sheet so it is no surprise ("Uneasy: the committee may
  change a place").
- **Data:** new `gamedata/core/committee/rules.json` (`overruleBelow`, `overruleChance`, `perMonth`, all `placeholder`);
  today the committee's weights are in `engine/committee/Committee.java` (not in data), so this file starts that move.
- **AI side:** the same function runs for every club's `TeamSelector` sheet, so AI sheets are ratified too (D31).
  Where an AI sheet is the secretary's own pick the rule is symmetric; no special case.
- **Checks:** unit test: confidence 80 never overrules; confidence 20 with the draw succeeding changes exactly one
  place and writes one letter; same seed same result; a sheet that is short of fit men is not made worse; bot season
  logs overrules per club. PLAYTEST 3.4 already checks "a team sheet the committee overrules comes with a letter".
  **Size:** M (rules + letter + screen hint + tests). Open question 5.

## D36-9 Secretary-only roles at New Game
- **Goal:** one clear role. The player is the club secretary (secretary-manager once a club appoints one). Manager,
  Director, Scout and Owner, and the director and scout adverts, are hidden until era data sources those posts.
- **Exists:** `professions.json` has `playerSelectable` per profession (manager, director, scout, agent, investor,
  club-owner, retired-player are `true`; `DatabaseLoader.getSelectableProfessions` reads it); `J-01` Job Board advertises
  manager, director and scout posts; R-09 gives every club a `secretary` already.
- **Rules:** set `playerSelectable` true for `secretary` only (it exists since R-09 with `playerSelectable: false`) and false for the rest;
  New Game takes the secretary and the club list. Job Board and J-01 adverts: vacant **secretary / secretary-manager**
  posts only (the J-01 director/scout adverts and AI appointments of those posts stop). A dismissed secretary
  (G-05) applies for secretary posts. Settings gets an "anachronisms" switch, off by default, that restores the old
  roles, labelled as such (VISION "never" list); not part of this slice (S, later).
- **Data:** `professions.json` (flip the flags only; ids stay stable, D11; the validator spec is `bool!`), a later
  `anachronism` flag for the Settings option. Check that the New Game screen copes with one selectable profession.
- **AI side:** AI clubs already appoint a secretary-manager at the J-01 deadline; remove director/scout appointments
  at the same time so AI and player rules match (D31, and D28 Q3: no scout role until sourced).
- **Checks:** New Game offers one role; Job Board lists no director/scout; `autotest` job-seeker step still passes;
  PlaythroughIT's new game path unchanged. **Size:** M. Open question 6.

## D19-1 Strength-factor fade (D36-11)
- **Status (CAL-01b):** closed by removal. RAT-01/02 gave the League men sourced ratings (the exit item), and the
  shift on top of them doubled club strength in the ECS engine; `ClubStrength` is deleted.
- **Goal:** the real 1888-89 table seeds each club's strength for 1888-89 only, as a **named crutch with an exit**:
  it fades to zero at the first rollover and sourced attributes replace it.
- **Exists:** `history/ClubStrength` (`2*(ppg-0.5)`, `STRENGTH`=3, `-Dfuttoboru.strength`), used only by
  `EcsMatchEngineAdapter` (the ECS engine); the instant result does not use it. `ReferenceDataGuardTest` allows it because
  it lives in `history/`.
- **Rules:** `ratingShift(club, date)` = `STRENGTH * strength * fade(date)`, `fade` = 1 from the game start to the 1 May 1889
  rollover, 0 from then on (D36 wording: zero at the first rollover; a daily linear fade is the alternative, open
  question 4). Put the exit in `ReferenceDataGuardTest` itself: a comment and an assertion that `ClubStrength` is the one
  named reader and that `fade` is 0 from the 1889-90 season. Exit item: sourced attributes for the clubs' players
  (the 204 placeholder squad places, `docs/data/REVIEW_1888-89.md`) so that season 2 stands without the shift.
- **Data:** the table is derived from `seasons/1888-89/results.json` (sourced, reference data, D17); `STRENGTH` and the
  fade date are `estimate` (move to `gamedata/core/rules/`, counted by PH-01).
- **AI side:** the factor is per club, every club the same formula (D31).
- **Checks:** test: shift is 0 on 2 May 1889 and equals today's value on 30 Apr 1889; E-20b bands for 1888-89 unchanged;
  with the factor at 0 the ECS contract (53/22/25 measured in E-20b) shows how far the attribute spread alone carries
  season 2: record it, do not hide it. **Size:** S (+ the data exit which is research, L).

## RF-02 and ORD-01 (D36-12)
- **RF-02:** pass the `GameSession` into engine code, one system first. Proof on `engine/training/Training.daily`
  (`game, today, root, messages`): the proof removes `Futtoboru.getCurrentGame()` and `DatabaseLoader.getInstance()`
  calls from training, takes a `TrainingContext(game, database, random, messages)`, and `continueGame()` passes
  `session`. No behaviour change; the mid bot summary (seed 1888) stays identical. Then one area per lane. Counts to
  cut (D36 review, 28 Nov): about 190 static lookups in engine code. **Size:** M (the proof), then M each.
- **ORD-01:** pin the day order. Rules: `futtoboru-core/src/test/resources/day_order.txt` lists the ordered calls of
  `FuttoboruGameEngine.continueGame()` as in `docs/CODE_GUIDE.md` "The day loop" (messages, matches, date + 1, era
  announce, injuries, scripts, authorities, committee, jobs, month reset, contracts, recruitment, candidate sources,
  signings, training, deliver, attributes, friendlies, schedules, autosave). `DayOrderTest` records the calls
  (a recording `MessageManager` and probes, or a source scan of `continueGame()`; the scan is cheaper and enough) and
  fails when the order differs; the file is the contract and CODE_GUIDE links to it. AI clubs: the loop runs every
  club through the same calls, nothing to add. **Size:** S. Both slices: Opus lane for RF-02, Sonnet for ORD-01.

## NP-01..03 The paper
- **Exists (F-09, WORKSTATION, merged):** `engine/messages/WeeklyPaper`: every Monday of the season (not May to
  August) a NEWSPAPER message "The Athletic News, Monday ..." in the inbox: the week's results with scorers in the
  player's competitions, the table top four and the player's club, top three scorers, up to four talking points
  from stored match events and ratings, and the titles of the week's authority news; text from `paper_*` bundle keys
  (es translated); set as a paper by `tables/inbox/NewspaperView`; the inbox has a Newspaper tab (F-19). F-14 is the
  League table screen (movement, form chips), not a paper. R-04 perception and R-05 letters are separate.
- **NP-01 (the digest, extends F-09, no new screen):** add what the paper lacks and the D36 review asked for: the
  other clubs' results (League clubs' friendlies and cup ties the player's club did not play: the "unseen" calendar,
  from stored matches), one rumour line (a man another club wants, a dispute, an approach, read through R-04 perception
  so its truth is hidden: true or not, seeded `fork("rumour:<week>")`), and one "why" line on the player's last result
  (who was out, ground, form). Day: the existing Monday (open question 3). **Size:** M.
- **NP-02 (a paper page):** an inbox view that lists back numbers and opens one, under the game's own masthead
  (open question 2). Reuses `NewspaperView`. **Size:** S.
- **NP-03 (press director):** a weekly budget and quiet weeks so the inbox does not flood: a cap on informational
  letters per week and a "quiet week" line when nothing happened. Rule: more systems, same cap. **Size:** S, after
  the play reports show whether the inbox is too full (PLAYTEST: decisions per week).
- **NP-04 (regional papers, D37-2):** every country, region, state or city can have its own fictional paper with its
  own regional personality and design: masthead name, typeface and rule style, column layout, tone (sober, partisan,
  sensational), house phrases and dialect words, which clubs it favours and which rivals it needles, and how much
  rumour it prints. A paper is data (`gamedata/<pack>/press/papers.json`: id, place id, founded/closed seasons,
  personality, design tokens, phrase sets; `placeholder` until researched); `NewspaperView` draws a paper from its
  design tokens instead of one fixed look. The player reads the paper of the club's place (and can open others'
  back numbers); AI clubs' press coverage comes from the same papers (D31). New regions or countries add a paper by
  data only (packs, mods). **Checks:** two papers covering the same match tell the same facts in different words;
  no paper prints a fact that is not stored. **Size:** M (data + view), after NP-01.
- **Data:** `gamedata/core/text/en/paper.json` (headline and rumour templates, `placeholder`; sourced period phrasing
  later); the existing newspapers in `recruitment/newspapers.json` are 14 real mastheads at `estimate` confidence,
  valid as advertising places, not as bylines. **AI side:** the paper is built from stored facts about every club, so
  AI clubs generate its content (D31); no AI path of its own.
- **Checks:** a seeded week yields the same paper; a paper never prints a fact that is not in the stored matches or
  messages; a rumour's truth value is stored and a test reads it back (no scripted history, D17); PLAYTEST sitting 2
  asks "did the paper make you want to open the game on Monday".

## AN-01..02 Season annual and record book
- **Goal:** the end is told; five seasons become a history. Generated history from stored facts, no script (D17).
- **Exists:** season review letter (position, top scorer, gates, balance) from G-05; `history/HistoryProvider` and
  `HistoryEntry` (final tables kept on `CompetitionEdition.finalStandings`, U-07 History screens, source marked Real or Played).
- **AN-01 (annual):** at the rollover (1 May) one inbox item "The Annual": champions, cup winner, final table, the
  re-election vote and its result, top scorers, the player's club's season (record, gates, balance, men found and left,
  injuries), three notable matches (biggest win, best attendance, a dispute), all from stored facts. Text templates
  with a confidence; the History screen links the annual of each past season.
- **AN-02 (record book and career):** per club, club records (biggest win, record gate, most goals in a season, longest
  unbeaten run), kept in the save and shown on Club Info > History; per secretary, a career record (seasons, cups,
  men signed, clubs that dismissed him) on the Committee or Club Info screen. Records only count **played** seasons,
  never the reference history of earlier years unless marked as such.
- **Data:** `text/en/annual.json` (templates, `placeholder`); records are generated state in the save (optional
  fields, no version bump, CODE_GUIDE "Saves"). **AI side:** records are kept for every club from the stored matches
  (D31); the career record is the player's only (an AI secretary has none to show).
- **Checks:** a bot season (mid) yields one annual and the same figures as the final table and Finances (the
  PLAYTEST 4.2 check); records survive a save round trip. **Size:** AN-01 M, AN-02 M.

## INV-01 "No dead end"
- **Goal:** at every stop of the game there is at least one legal action that moves the day forward (a draw
  button without a listener once froze a real game, Q-01).
- **Rules:** a new invariant in `autotest/GameInvariants`, checked at every stop of `PlayerBot` / `GameplayRun` (each
  time Continue returns without advancing): the player has Continue enabled, or a mandatory letter whose action
  button resolves to an existing `GameScreenId` and whose screen accepts the answer; an unavailable League/cup fixture
  with fewer than eleven registered men and no free agent offers "play short" (the sheet allows it); a dismissed
  secretary has an open job advert or a New Club path; a pending draw can be made. A stop with none of these is a failure with the
  date, the club and the unread letters printed. The real-UI half is `PlaythroughIT` (it clicks the buttons), kept in
  the daily verdict.
- **Data:** none. **AI side:** the same check runs for every AI club's own queue where one exists (an AI club never
  waits for the player). **Checks:** a test with a planted dead end (a mandatory letter with no action) fails the
  invariant; mid and soak runs stay green. **Size:** S.

## GATE-01 / INF-03 Daily verdict
- **Goal:** three nets (D36-1): a merge needs the fast tier; Jenkins runs one unattended daily verdict
  (full + smoke + playthrough + soak, xvfb on EXECUTOR_BACKUP) that moves `green/develop` and archives
  `playable-latest`; a 0.x.0 release also needs the hand-played script (PLAYTEST). E-06 needs seven consecutive
  green daily verdicts.
- **State (INF-03, 2026-12-02): built.** The `Jenkinsfile` keeps the fast tier per develop commit (moves nothing)
  and runs the daily verdict from `cron('H 3 * * *')` (tier `daily`, also by hand): `-Pfull,smoke,coverage` under
  xvfb (with `PlaythroughIT`), game data, the instant soak (`SoakTests` 8x3 + `GameplayLongTests`) and the ECS soak
  (`SoakTests -Dsoak.engine=ecs`, 2x2). Only a green daily run on develop moves `green/develop` and archives
  `playable-latest`; red bisects from the last green daily run. `python tools/dev/verdict.py` prints the one line
  (date, SHA, GREEN/RED, failing tests, streak toward E-06's 7). "Futtoboru Branches" no longer builds lane branches
  on push (manual builds only). BUILD.md "The gate" item 5 is the rule. Off-network rule (D36 review): when Jenkins
  cannot be reached, the laptop runs the slow tier once per merge train and releases come only from `green/develop`.
- **Data:** none. **AI side:** the soak plays AI clubs (5 seasons x 3 seeds); add bounds on solvency and the
  champion's share of points (D36 review) as invariants in the same slice (done, placeholder bounds in `SoakTests`:
  at most half the clubs in debt at a rollover; champion 0.50-0.97 of the possible points). First finding: the
  share of clubs in debt grows every season on every seed (about 13/35 after 1888-89, 19-20/35 after 1889-90,
  24-27/35 after 1892-93), so the bound failed from season 2 until the club economy was fixed (D31). FIX-DEBT (2026-12-02): the cause was that no
  club ever matched its wage bill to its books (non-League clubs had no means at all, an AI club following its trainer
  offered asking wages); now the retained list and the May signings fit the last year's books and the guarantors pay
  in at the season's end: 4-14/35 in debt at every rollover of 8 seeds x 3 seasons, falling after season 1. **Checks:** one daily run on the
  current SHA is green; `green/develop` moves; the rule text is the same in CLAUDE.md, BUILD.md, CODE_GUIDE.md.
  **Size:** M (Jenkinsfile; not a code lane).

## Answered (D37, producer 2026-11-28)
1. Start date: keep 1 Apr 1888 and present the pre-season (FS-01 + dated practice matches).
2. Masthead: the game's own fictional mastheads, one per place (see NP-04); real paper names only as advert places.
3. Paper day: keep Monday and extend it (NP-01).
4. D19-1 fade: full strength until the 1 May 1889 rollover, then 0.
5. Overrule: every club's sheet is ratified the same way (D31), with no overrule in the first month of the season.
6. Job Board: secretary and secretary-manager posts only; `professions.json` makes `secretary` selectable.
7. Sitting length: PLAYTEST allows 30-60 min until two clean sittings, then 30 (VISION target).
