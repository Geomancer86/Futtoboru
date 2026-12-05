# Season plan, December 2026: "The secretary's desk" (SEASON-DEC)

The lane cards and the dated schedule for the gameplay and QoL season of review FUT-02 (results R-FUT-11 to R-FUT-18).
**Status (2026-12-05): answered (D41 = all A); every lane card below has a MERGE/DONE line in the machine logs. By §36's rule a card is "done" only once a sitting has played it: sitting 4 (season end + rollover) is still to play. Follow-up: the Season 2.5 patch and Season 3 pack on the BOARD.**
Rules: [../../CLAUDE.md](../../CLAUDE.md), [../VISION.md](../VISION.md), [../CODE_GUIDE.md](../CODE_GUIDE.md),
[INTERFACE_GUIDE.md](INTERFACE_GUIDE.md). Script of the sittings: [../PLAYTEST.md](../PLAYTEST.md).
Checked against the code on develop `f5a7c394` (after `v0.6.1-alpha`; U-21 and E-21n are in). Nothing was run or played.

**Reconciled with BOOK3PRO, 2026-12-01 evening (develop `a348a4bf`):** BOOK3PRO works at up to 2 lanes (producer, same day),
not one agent. **PT-D01 and PT-D02 are merged** (`3c8c76e0`, `b01d3268`): chunk 10 is done, and WORKSTATION lane B gets
11-12 Dec back for sitting fixes. **PT-C04 (all of PT-C04a/s/b) and PT-C02 are claimed by BOOK3PRO.** Its PT-C02 claim
("visible training/XI feedback") overlaps PT-C02a/b/c/d: WORKSTATION does not start PT-C02b/c/d until BOOK3PRO's log
says which parts it covers; the rest of each chunk goes ahead as planned.
**Parity cards, 2026-12-01 (PARITY-01):** the short horizon of [PARITY_GAPS_PLAN.md](PARITY_GAPS_PLAN.md) adds eight
cards in two chunks (14 and 15), placed in section 5.1. They wait for the producer's answers to **R-FUT-D25** (two
items leave the OUT list of Motion 5: SCT-01 and GATE-01) and **R-FUT-D26** (MOR-01a, MOR-01b, DIS-01 and SQD-01 join
the ranked set); QOL-11 and QOL-12 need no decision. With answer B the cards are dropped and nothing else moves.
The 56 cards planned before are unchanged.
Paths are under `futtoboru-core/src/main/java/com/rndmodgames/futtoboru/` unless written in full.

## 1. Theme and target

**Theme: the secretary's desk. Every decision shows its why.** The game has many systems and few levers. The simulation
computes strength, condition, asking wages, the committee's reasons and the vote, and shows none of them. This season
shows them, makes Continue stop where an answer is wanted, and adds three decisions the era really had: the fixture
card, committee night and the annual meeting. The match engine stays frozen (D40-2).

| Measure | Today | Target | How it is checked |
|---|---|---|---|
| Real decisions in an ordinary League week | 1-3 (estimate) | **3 or more** | Six timed weeks in sittings 2 and 3; the loop probe before and after on the same seeds (LP-01b) |
| A "why" line | none | on every result, refusal and committee mood | "Did you know why?" in each sitting report |
| First kick-off | never timed | inside 15 minutes | The clock of sitting 1; LP-01b |
| A quiet week | not measured | one press of Continue | The "longest run of Continue" note, every sitting |

A decision counts only if it could go two ways, the player has the facts, and the result is shown afterwards.
A card is **done** only when its lane is merged **and** a sitting played a build that contains it.

## 2. How to read a card, and the rules every lane keeps

Every card has: the goal as the player sees it, the files in scope, data, the AI side, save fields, language keys, the
tests by name, "done when", size, machine, day, branch and what it needs first. 64 cards: 13 bug cards and 51 feature
lanes; about 37 hours of lane time on WORKSTATION and 35 on BOOK3PRO. No lane is over 90 minutes.

1. **Tests (D40-3):** the lane's own tests by name plus the four guards, once, then push. Nothing else.
2. **No UI code changes the game.** A screen reads a pure data class; an action is one engine call.
3. **"Needs a reply" is its own mark** on a letter, with a reply-by date. Priorities are not changed.
4. **A new daily system forks its own random stream**, named with the club and the day. A lane that moves seeded
   numbers says so and re-pins only what it moved (D31).
5. **Save:** `saveVersion` stays 3. New fields are optional. `GameScreenId` numbers never change.
6. **AI clubs (D31):** every new player action has its AI counterpart in the same lane, or the card says why not.
7. **Numbers (D30):** a new gameplay number is `placeholder` with a note. No tuning this season.
8. **Words by default**, figures when the "Show figures" setting is on (R-FUT-D19).
9. **Every feature must survive the rollover** into 1889-90.
10. **Four bundles per label**; dates and numbers through `GameFormat`; colours and sizes from the theme.
11. **A file of the other machine:** ask in its log first (section 5.3).

## 3. The bugs (R-FUT-12)

Class A: the screen lies or a decision is lost silently; fixed on 2-3 Dec, before any feature merges. Class B: in the first week. Class C: with the chunk that owns the area. Every cause below was re-read in the code.

| Id | Class | Bug | Machine | Day |
|---|---|---|---|---|
| BUG-01 | A | Continue to event runs past letters that need an answer | WS | Wed 2 Dec |
| BUG-02 | A | An injured man in the eleven is replaced without a word | WS | Wed 2 Dec |
| BUG-03 | A | A calendar click on a future match opens "no upcoming match" | WS | Wed 2 Dec |
| BUG-04 | A | Watch plays the frozen engine whatever Settings says | WS | Thu 3 Dec |
| BUG-05 | B | The counter-offer button ignores its result | WS | Thu 3 Dec |
| BUG-06 | B | Adverts, agents and releases act with no confirmation and no balance check | WS | Thu 3 Dec |
| BUG-07a | B | Candidates and Club info change the game when opened | B3 | Thu 3 Dec |
| BUG-07b | B | Club detail, an AI team sheet and the Cup draw screen change the game when opened | WS | Fri 4 Dec |
| BUG-08 | B | Debt never reaches the committee's confidence | WS | Mon 7 Dec |
| BUG-09 | B | Prize money is not income, and no finance snapshot is written | WS | Tue 8 Dec |
| BUG-10 | C | Every job application succeeds; the secretary is never paid | B3 | Sat 12 Dec |
| BUG-11 | C | The committee judges only the holder of the MANAGER post | B3 | Sun 13 Dec |
| BUG-12 | C | On 1 May the game signs men for the player without asking | B3 | Thu 17 Dec |

### BUG-01 (class A) · Continue to event runs past letters that need an answer
- **Cause:** `attentionSnapshot` counts only mandatory, URGENT and JOB_OFFER letters (`engine/FuttoboruGameEngine.java:179-205`). Invitations, the retained list, approaches and pre-season items are NORMAL (`engine/temporal/FriendlyArranger.java:253, 602`). The stop reason goes to the log only (`menu/topmenu/MainGameMenuTable.java:775`).
- **Fix:** A separate mark on `Message`: `needsReply` and `replyBy`. Priority is not touched (it also colours the inbox). The run stops on a new marked letter, shows the reason in a toast and opens the letter. `autoAdvanceStopReason` returns a typed reason.
- **Scope:** `data/Message`, `engine/FuttoboruGameEngine`, `engine/messages/MessageManager`, the senders of the six letter kinds, `menu/topmenu/MainGameMenuTable`
- **AI side (D31):** None: letters go to the player only. `PlayerBot` answers marked letters so the probe does not stall. **Save:** `Message.needsReply`, `Message.replyBy` (optional). **Keys (4 bundles):** `continue_stop_*`, about 7.
- **Regression test:** `AutoAdvanceStopTests` (an invitation stops the run; the reason names the letter; a lapsed letter does not stop it)
- **Done when:** A run stops on a friendly invitation, says "Stopped: a letter needs your answer by 14 May" and shows that letter.
- **Size:** 90 min · **Machine:** WORKSTATION, lane A · **Day:** Wed 2 Dec · **Branch:** `ws/BUG-01` · **Needs:** LP-01b, SAVE-01

### BUG-02 (class A) · An injured man in the eleven is replaced without a word
- **Cause:** `TeamSheets.kickOff` drops unavailable men and fills the places (`engine/team/TeamSheets.java:136-147`). `TeamSheets.check` never looks at availability (`:196-210`), so the editor shows no warning (`tables/squad/TeamSheetEditor.java:135-148`).
- **Fix:** `Check` lists the unavailable places with the reason (hurt, not registered). The editor and the preview mark the man and warn. A swap at kick-off sends a letter naming both men.
- **Scope:** `engine/team/TeamSheets`, `tables/squad/TeamSheetEditor`, `tables/match/preview/MatchPreviewData`
- **AI side (D31):** AI sheets are picked from fit men already; no change. **Save:** none. **Keys (4 bundles):** `team_sheet_unavailable*`, 4.
- **Regression test:** `TeamSheetUnavailableTests` (check flags a hurt man; the swap letter names both)
- **Done when:** A hurt man in the eleven shows a red mark and a warning line; if you leave him in, a letter says who took his place.
- **Size:** 60 min · **Machine:** WORKSTATION, lane B · **Day:** Wed 2 Dec · **Branch:** `ws/BUG-02` · **Needs:** nothing

### BUG-03 (class A) · A calendar click on a future match opens "no upcoming match"
- **Cause:** `CalendarScreenTable.open(match)` opens `MATCH_PREVIEW` without the match (`tables/schedule/CalendarScreenTable.java:76-86`, re-read on the U-21 calendar: still so). The preview looks for a match dated today or earlier (`tables/match/preview/MatchPreviewScreenTable.java:113-145`).
- **Fix:** `MainMenuManager.showMatchPreview(Match)`. The preview of a future match is read-only: no Play, no Watch.
- **Scope:** `tables/schedule/CalendarScreenTable`, `tables/match/preview/*`, `menu/MainMenuManager`
- **AI side (D31):** None. **Save:** none. **Keys (4 bundles):** `match_preview_future`, 1.
- **Regression test:** `MatchPreviewDataTest.previewOfChosenFutureMatch`
- **Done when:** Click any future fixture in Calendar or Schedule: its preview opens with both clubs and the date.
- **Size:** 30 min · **Machine:** WORKSTATION, lane B · **Day:** Wed 2 Dec · **Branch:** `ws/BUG-03` · **Needs:** nothing

### BUG-04 (class A) · Watch plays the frozen engine whatever Settings says
- **Cause:** `canWatchMatch` only checks that a match exists (`engine/FuttoboruGameEngine.java:385-388`). `MatchEngines.watchEngine()` always builds the ECS engine (`engine/simulation/MatchEngines.java:58-60`).
- **Fix:** Watch is offered only when Settings selects "New (beta)", with the line "beta, not the calibrated engine". With the instant engine the button is absent (CMP-01 adds the minute ticker). No change in `match/ecs`.
- **Scope:** `engine/FuttoboruGameEngine`, `engine/simulation/MatchEngines`, `tables/match/preview/MatchPreviewScreenTable`
- **AI side (D31):** None. **Save:** none. **Keys (4 bundles):** `watch_match_beta_note`, 1.
- **Regression test:** `WatchAvailabilityTest` (instant selected: no watch; ECS selected: watch)
- **Done when:** With the default engine there is no Watch button. PLAYTEST 3.5 still works after choosing "New (beta)".
- **Size:** 45 min · **Machine:** WORKSTATION, lane B · **Day:** Thu 3 Dec · **Branch:** `ws/BUG-04` · **Needs:** nothing

### BUG-05 (class B) · The counter-offer button ignores its result
- **Cause:** The button calls `Poaching.counter(...)` and drops the returned text (`tables/recruitment/SigningForm.java:184-186`; `engine/recruitment/Poaching.java:169`).
- **Fix:** Show the answer on the row (accepted, refused and why) and as a toast.
- **Scope:** `tables/recruitment/SigningForm` (BOOK3PRO's area: ask in the log)
- **AI side (D31):** None. **Save:** none. **Keys (4 bundles):** `poach_counter_result_*`, 3.
- **Regression test:** `PoachingCounterResultTest`
- **Done when:** Press Counter-offer: the row says at once what happened.
- **Size:** 30 min · **Machine:** WORKSTATION, lane B · **Day:** Thu 3 Dec · **Branch:** `ws/BUG-05` · **Needs:** nothing

### BUG-06 (class B) · Adverts, agents and releases act with no confirmation and no balance check
- **Cause:** `placeAdvert` and `payAgent` are called straight from the click (`tables/recruitment/ShortlistScreenTable.java:311`, `RecruitmentLetterActions.java:60`). `UiDialogs.confirm` has no caller in any gameplay table.
- **Fix:** One engine check `CandidateSources.canAfford` used by the player and the AI. `UiDialogs.confirm` with the price and the balance after; also on Release in the retained list.
- **Scope:** `engine/recruitment/CandidateSources`, `tables/recruitment/*`, `tables/contracts/RetainedListScreenTable`
- **AI side (D31):** AI already checks; it now calls the same function. **Save:** none. **Keys (4 bundles):** `confirm_spend_*`, `confirm_release_*`, 6.
- **Regression test:** `SpendChecksTests` (refused over the facility; same answer for an AI club)
- **Done when:** Placing an advert asks "Pay 12s? Balance after: ...". With no money the button says why it is off.
- **Size:** 45 min · **Machine:** WORKSTATION, lane B · **Day:** Thu 3 Dec · **Branch:** `ws/BUG-06` · **Needs:** nothing

### BUG-07a (class B) · Candidates and Club info change the game when opened
- **Cause:** `CandidatesScreenTable` runs `Recruitment.afterDay` (`tables/recruitment/CandidatesScreenTable.java:74-76`). Club info runs `StaffRoles.ensure` (`tables/club/ClubInfoScreenTable.java:74`).
- **Fix:** Both run once when the career is built (first-day set-up in the engine). The screens only read.
- **Scope:** `engine/recruitment/Recruitment`, `StaffRoles`, the new-career build, the two tables
- **AI side (D31):** Same set-up for every club. **Save:** none. **Keys (4 bundles):** none.
- **Regression test:** `ScreensReadOnlyTests.candidatesAndClubInfo` (the save fingerprint is the same before and after building the screen data)
- **Done when:** Nothing to see. Two careers with one seed stay equal whichever screens are opened.
- **Size:** 60 min · **Machine:** BOOK3PRO · **Day:** Thu 3 Dec · **Branch:** `b3/BUG-07a` · **Needs:** nothing

### BUG-07b (class B) · Club detail, an AI team sheet and the Cup draw screen change the game when opened
- **Cause:** Club detail creates job openings (`tables/club/ClubDetailScreenTable.java:256`). `TeamSheets.standing` makes and stores a sheet on first read (`engine/team/TeamSheets.java:80-85`). The Cup draw screen draws when it opens (`tables/draw/CupDrawScreenTable.java:183`).
- **Fix:** Openings come only from `JobManager.updateJobOpenings`. Screens use a read-only `TeamSheets.peek`. The draw is made by the button only.
- **Scope:** `tables/club/ClubDetailScreenTable`, `engine/team/TeamSheets`, `tables/draw/CupDrawScreenTable` (jobs is BOOK3PRO's area: ask in the log)
- **AI side (D31):** None. **Save:** none. **Keys (4 bundles):** none.
- **Regression test:** `ScreensReadOnlyTests.clubDetailSheetAndDraw`
- **Done when:** Nothing to see; the draw still happens on "Make the Draw".
- **Size:** 75 min · **Machine:** WORKSTATION, lane B · **Day:** Fri 4 Dec · **Branch:** `ws/BUG-07b` · **Needs:** nothing

### BUG-08 (class B) · Debt never reaches the committee's confidence
- **Cause:** `BudgetManager.DebtListener` is defined and called (`engine/finances/BudgetManager.java:75-89, 145`) but `addListener` has no caller.
- **Fix:** The committee's weekly judgement reads the club's debt level directly (no listener needed), for every club. Re-pin the seeded committee numbers on purpose (D31).
- **Scope:** `engine/committee/CommitteeManager` (lock held with WHY-01a), `engine/finances/BudgetManager`
- **AI side (D31):** Same rule for every club. **Save:** none. **Keys (4 bundles):** `committee_mover_debt`, 1.
- **Regression test:** `CommitteeDebtTests` (debt level 3 lowers confidence that week)
- **Done when:** A club deep in debt sees "the debt" among the committee's movers.
- **Size:** 45 min · **Machine:** WORKSTATION, lane A · **Day:** Mon 7 Dec · **Branch:** `ws/BUG-08` · **Needs:** WHY-01a

### BUG-09 (class B) · Prize money is not income, and no finance snapshot is written
- **Cause:** The prize is added to the balance only (`engine/AuthorityManager.java:326-332`). `Club.addFinancialSnapshot` (`data/Club.java:506`) has no caller.
- **Fix:** Book the prize as a season income row. Members' subscriptions get a row only if `economy.json` already has the figure (no new number). Write one snapshot a week with the weekly expenses.
- **Scope:** `engine/AuthorityManager`, `engine/finances/*`, `tables/finances/FinancesScreenTable`
- **AI side (D31):** Every club. **Save:** `Club.financialHistory` already exists; it starts to fill. **Keys (4 bundles):** `finances_income_prize`, `finances_income_subscriptions`.
- **Regression test:** `PrizeIncomeTests`, `FinancialSnapshotTests`
- **Done when:** Finances shows the prize under income; season profit equals the balance change.
- **Size:** 60 min · **Machine:** WORKSTATION, lane A · **Day:** Tue 8 Dec · **Branch:** `ws/BUG-09` · **Needs:** nothing

### BUG-10 (class C) · Every job application succeeds; the secretary is never paid
- **Cause:** `calculateMinReputation` returns null (`engine/jobs/JobManager.java:236-240`). No weekly expense books the secretary's salary.
- **Fix:** A minimum standing from the club's reputation (placeholder). The salary is a weekly expense row for every club's secretary.
- **Scope:** `engine/jobs/JobManager`, `engine/finances/ExpenseCalculator`
- **AI side (D31):** AI secretaries are paid and refused by the same rule. **Save:** none. **Keys (4 bundles):** `job_refused_standing`, `finances_expense_secretary`.
- **Regression test:** `JobApplicationStandingTests`, `SecretarySalaryTests`
- **Done when:** A small-club secretary is refused by a top club with a reason; Finances shows "Secretary" under expenses.
- **Size:** 60 min · **Machine:** BOOK3PRO · **Day:** Sat 12 Dec · **Branch:** `b3/BUG-10` · **Needs:** D36-9a

### BUG-11 (class C) · The committee judges only the holder of the MANAGER post
- **Cause:** `CommitteeManager.daily` looks up `Profession.MANAGER` as the judged post (`engine/committee/CommitteeManager.java:104, 120`).
- **Fix:** The judged post is the secretary's. In an old save the player's own post is judged, whatever it is called.
- **Scope:** `engine/committee/CommitteeManager`
- **AI side (D31):** Every club's secretary. **Save:** none (old saves: read rule only). **Keys (4 bundles):** none.
- **Regression test:** `CommitteeJudgesSecretaryTests` (new career; old save with a director)
- **Done when:** An old save that started as a director gets confidence, warnings and a review like anyone else.
- **Size:** 45 min · **Machine:** BOOK3PRO · **Day:** Sun 13 Dec · **Branch:** `b3/BUG-11` · **Needs:** D36-9a

### BUG-12 (class C) · On 1 May the game signs men for the player without asking
- **Cause:** `ContractManager.fillSquads` signs for every club, the player's included, and only lists them in the summary (`engine/contracts/ContractManager.java:489-511`).
- **Fix:** For the player's club the men are proposed in a letter (needs a reply, three days): accept, or strike names. No answer: the committee signs them and says so.
- **Scope:** `engine/contracts/ContractManager`, a letter action class in `tables/contracts/`
- **AI side (D31):** AI clubs keep the automatic fill (the committee decides). **Save:** `SaveGame.proposedSignings` (optional). **Keys (4 bundles):** `contracts_proposal_*`, 6.
- **Regression test:** `MaySigningProposalTests` (strike one, accept two; no answer)
- **Done when:** On 1 May a letter lists the men the committee would sign; you strike one and the squad shows the rest.
- **Size:** 75 min · **Machine:** BOOK3PRO · **Day:** Thu 17 Dec · **Branch:** `b3/BUG-12` · **Needs:** BUG-01

## 4. The lanes, chunk by chunk (R-FUT-13, R-FUT-14)

### Chunk 1: Letter tray and Continue (WORKSTATION; answers A1 Q1-Q5, Q7; pace targets)

Lanes: DESK-01b, DESK-01c, DESK-01d. Bug cards of this chunk (section 3): BUG-01.

*Parity (PARITY-01):* DIS-01 (chunk 15) uses BUG-01's "needs a reply" mark for its letter; nothing changes here.

#### DESK-01b · "To answer" tray and the inbox badge
- **Goal for the player:** See at once which letters wait for an answer, and by when.
- **Scope:** `tables/inbox/InboxData`, `InboxScreenTable`, `menu/MainMenuManager` (badge on the Inbox entry)
- **Data (D30):** none. **AI side (D31):** none.
- **Save (additive, saveVersion 3):** none. **Keys (4 bundles):** `inbox_tab_to_answer`, `inbox_reply_by`, `inbox_badge_*`, 5.
- **Tests:** `InboxDataToAnswerTest` (order by reply-by date; answered letters leave the tab)
- **Done when:** Inbox has a "To answer" tab sorted by date due; the left menu shows the count from any screen.
- **Size:** 75 min · **Machine:** WORKSTATION, lane A · **Day:** Thu 3 Dec · **Branch:** `ws/DESK-01b` · **Needs:** BUG-01

#### DESK-01c · "While you were away" summary
- **Goal for the player:** After a run, one note says what happened: results, letters, money.
- **Scope:** new `engine/messages/AwaySummary` (pure), `menu/topmenu/MainGameMenuTable`
- **Data (D30):** none. **AI side (D31):** none.
- **Save (additive, saveVersion 3):** none. **Keys (4 bundles):** `away_summary_*`, 8.
- **Tests:** `AwaySummaryTests` (three results, two letters, a balance change)
- **Done when:** A run of 12 days ends with a short panel: days passed, results, new letters, balance change, why it stopped.
- **Size:** 60 min · **Machine:** WORKSTATION, lane A · **Day:** Thu 3 Dec · **Branch:** `ws/DESK-01c` · **Needs:** BUG-01

#### DESK-01d · Keys, "Play match and continue", stop rules and "show figures"
- **Goal for the player:** A quiet week is one press; match day is one press; the player chooses what stops a run.
- **Scope:** `screens/MainGameScreen` (Space), `menu/topmenu/MainGameMenuTable`, `screens/SettingsScreen`, new `system/GameOptions`
- **Data (D30):** none. **AI side (D31):** none.
- **Save (additive, saveVersion 3):** none (options live with the other settings). **Keys (4 bundles):** `settings_stop_*`, `settings_show_figures`, `play_match_and_continue`, 9.
- **Tests:** `StopRulesTests` (a rule switched off does not stop the run)
- **Done when:** Space is Continue. Settings has "Stop the run for" (fixtures, players, contracts, candidates, injuries) and "Show figures" (off: words). Match day offers "Play match and continue".
- **Size:** 90 min · **Machine:** WORKSTATION, lane A · **Day:** Fri 4 Dec · **Branch:** `ws/DESK-01d` · **Needs:** BUG-01

### Chunk 2: Truth pack (WORKSTATION; answers playable 2 and 4)

Lanes: LP-01b, SAVE-01, INV-01. Bug cards of this chunk (section 3): BUG-02, BUG-03, BUG-04, BUG-05, BUG-06, BUG-07a, BUG-07b.

#### LP-01b · Loop probe: first kick-off and decisions per week
- **Goal for the player:** Not for the player: the season's target becomes a printed number.
- **Scope:** `autotest/LoopProbe`, `autotest/GameplayRun` (test code only)
- **Data (D30):** none. **AI side (D31):** none.
- **Save (additive, saveVersion 3):** none. **Keys (4 bundles):** none.
- **Tests:** `LoopProbeTest.firstKickOffLine`, `LoopProbeTest.decisionsPerWeekLine`
- **Done when:** The report prints days and Continue presses to the first kick-off, and decisions per League week. The PM has it run once, unattended, on this commit: that is the "before".
- **Size:** 45 min · **Machine:** WORKSTATION, lane A · **Day:** Wed 2 Dec · **Branch:** `ws/LP-01b` · **Needs:** nothing

#### SAVE-01 · Save fixture for v0.6.1-alpha
- **Goal for the player:** A career saved on the last release still loads.
- **Scope:** `src/test/resources/saves/v0.6.1_1888-89_autumn.json` (written by a throw-away test on the tag), `system/save` tests
- **Data (D30):** none. **AI side (D31):** none.
- **Save (additive, saveVersion 3):** none (it guards the fields the others add). **Keys (4 bundles):** none.
- **Tests:** `SaveFixtureTests.v061Loads` (date, club, balance, inbox count, team sheet)
- **Done when:** Load a v0.6.1 save in any later build: same date, table and balance.
- **Size:** 45 min · **Machine:** WORKSTATION, lane B · **Day:** Wed 2 Dec · **Branch:** `ws/SAVE-01` · **Needs:** nothing

#### INV-01 · "No dead end" invariant
- **Goal for the player:** No stuck screen: at every stop there is something the player can press.
- **Scope:** `autotest/GameInvariants` (test code only)
- **Data (D30):** none. **AI side (D31):** Runs for AI offer and letter queues too.
- **Save (additive, saveVersion 3):** none. **Keys (4 bundles):** none.
- **Tests:** `GameInvariantsNoDeadEndTest`
- **Done when:** The bot season fails with a named reason when a mandatory letter has no screen, a marked letter has no action, or the next action cannot be done.
- **Size:** 60 min · **Machine:** WORKSTATION, lane B · **Day:** Fri 4 Dec · **Branch:** `ws/INV-01` · **Needs:** BUG-01

### Chunk 3: Why I: match day (WORKSTATION; answers PT-C01, PT-C02, PT-C03; playable 3)

Lanes: PT-C01-3, PT-C02b, CMP-01.

*Parity (PARITY-01):* parity gap 1 (nothing to decide during a match). CMP-01 is its short step; the interval and orders to the captain (MATCH-01 to 03) are mid-horizon and need R-FUT-D24. No new card here.

#### PT-C01-3 · Preview: who is the stronger side
- **Goal for the player:** Before the match, know what to expect and why.
- **Scope:** `tables/match/preview/MatchPreviewData`, `MatchPreviewScreenTable`; reads `TeamStrength.of`
- **Data (D30):** none. **AI side (D31):** The same lines for any match opened.
- **Save (additive, saveVersion 3):** none. **Keys (4 bundles):** `preview_strength_*`, `preview_committee_thinks_*`, 8.
- **Tests:** `MatchPreviewDataTest.strengthLine`
- **Done when:** The preview says "The committee thinks them the stronger side", with both sides' strength in words, their place and last five.
- **Size:** 60 min · **Machine:** WORKSTATION, lane A · **Day:** Fri 4 Dec · **Branch:** `ws/PT-C01-3` · **Needs:** BUG-03

#### PT-C02b · Result: the why line and the injuries
- **Goal for the player:** After the match, read the two or three things that decided it.
- **Scope:** new `engine/report/MatchWhy` (pure), `engine/simulation/MatchResultRecorder` (store the causes), `tables/match/result/MatchResultScreenTable`
- **Data (D30):** Text only. **AI side (D31):** Stored for both clubs of every match.
- **Save (additive, saveVersion 3):** `Match.homeWhy`, `Match.awayWhy` (cause codes, optional). **Keys (4 bundles):** `match_why_*`, about 12.
- **Tests:** `MatchWhyTests` (three men out of position; a jaded eleven; shape against shape; a regular missing)
- **Done when:** Match Result shows "Why: three men out of their places; a tired eleven; they were the stronger side" and the men hurt.
- **Size:** 90 min · **Machine:** WORKSTATION, lane A · **Day:** Sat 5 Dec · **Branch:** `ws/PT-C02b` · **Needs:** PT-C01-3

#### CMP-01 · The minute ticker
- **Goal for the player:** The instant result is told minute by minute instead of dropped on the table.
- **Scope:** `tables/match/result/MatchResultScreenTable`, new `tables/match/result/MinuteTicker` (pure model)
- **Data (D30):** none (stored goal minutes). **AI side (D31):** Any played match can be opened this way.
- **Save (additive, saveVersion 3):** none. **Keys (4 bundles):** `ticker_*`, 4.
- **Tests:** `MinuteTickerTest` (score at a minute; skip gives the final score)
- **Done when:** After Play match the score builds over about 20 seconds with the scorers; one press skips to the report.
- **Size:** 60 min · **Machine:** WORKSTATION, lane A · **Day:** Sun 6 Dec · **Branch:** `ws/CMP-01` · **Needs:** BUG-04

### Chunk 4: Team sheet and squad (WORKSTATION; answers PT-C02, PT-D05)

Lanes: PT-C02c, SHEET-01, QOL-04, PT-C02d.

*Parity (PARITY-01):* MOR-01b (chunk 15, 9 Dec) adds a spirits word beside the condition word of PT-C02c and a column to QOL-04's list; QOL-12 (chunk 14, 11 Dec) adds a note mark to the same list. Both come after this chunk's cards and ask in the log.

#### PT-C02c · Condition beside each man
- **Goal for the player:** See who is fresh and who is jaded when picking the eleven.
- **Scope:** new `engine/team/ConditionWords`, `tables/squad/TeamSheetEditor`
- **Data (D30):** Word bands: placeholder. **AI side (D31):** none (AI reads condition already).
- **Save (additive, saveVersion 3):** none. **Keys (4 bundles):** `condition_fresh`, `condition_fit`, `condition_tired`, `condition_jaded`.
- **Tests:** `ConditionWordsTest`
- **Done when:** Each man on the Team Sheet shows a word (and the figure when "Show figures" is on).
- **Size:** 60 min · **Machine:** WORKSTATION, lane B · **Day:** Fri 4 Dec · **Branch:** `ws/PT-C02c` · **Needs:** nothing

#### SHEET-01 · "Best shape and style" and "Same eleven as last match"
- **Goal for the player:** The player gets the search the AI clubs already use, and a one-press repeat.
- **Scope:** `engine/team/TeamSheets` (suggest, no change until accepted), `tables/squad/TeamSheetEditor`
- **Data (D30):** none. **AI side (D31):** This is the AI's own `TeamSelector.bestSheet`: parity closed.
- **Save (additive, saveVersion 3):** none. **Keys (4 bundles):** `team_sheet_best*`, `team_sheet_same_eleven`, 5.
- **Tests:** `TeamSheetHelperTests` (the suggestion equals the AI pick for the same men; "same eleven" skips a hurt man and says so)
- **Done when:** Two buttons on the Team Sheet. "Best shape" shows what it would change before you accept.
- **Size:** 75 min · **Machine:** WORKSTATION, lane B · **Day:** Sat 5 Dec · **Branch:** `ws/SHEET-01` · **Needs:** BUG-02

#### QOL-04 · Squad list: position, wage, contract, condition; sort and filter
- **Goal for the player:** Find a man without opening eleven pages.
- **Scope:** `tables/squad/PlayersListTable`, new `PlayersListData` (pure)
- **Data (D30):** none. **AI side (D31):** none.
- **Save (additive, saveVersion 3):** none. **Keys (4 bundles):** `squad_col_*`, `squad_filter_*`, 9.
- **Tests:** `PlayersListDataTest` (sort by wage; filter by line)
- **Done when:** Four new columns, every column sorts, a filter by line (goal, backs, half-backs, forwards).
- **Size:** 75 min · **Machine:** WORKSTATION, lane B · **Day:** Sat 5 Dec · **Branch:** `ws/QOL-04` · **Needs:** PT-C02c

#### PT-C02d · Player page: last five marks in words
- **Goal for the player:** Know whether a man is improving or going back before the retained list.
- **Scope:** `tables/player/PlayerDetailData`, `PlayerDetailScreenTable`; reads `MatchRatings`, `TrainingDrift`
- **Data (D30):** Word bands: placeholder. **AI side (D31):** none.
- **Save (additive, saveVersion 3):** none. **Keys (4 bundles):** `player_form_*`, 7.
- **Tests:** `PlayerDetailDataFormTest`
- **Done when:** The player page shows his last five matches ("good, fair, poor...") and "improving" or "going back".
- **Size:** 60 min · **Machine:** WORKSTATION, lane B · **Day:** Sun 6 Dec · **Branch:** `ws/PT-C02d` · **Needs:** nothing

### Chunk 5: Why II: committee and money (WORKSTATION; answers playable 3; PT-C04)

Lanes: WHY-01a, WHY-01b, R-07f, RET-01, FIN-02. Bug cards of this chunk (section 3): BUG-08, BUG-09.

*Parity (PARITY-01):* parity gap 3 (the committee cannot be asked). These cards are its short step; motions (COM-01) and the supporters' mood (FAN-01) are mid-horizon. No new card here.

#### WHY-01a · The committee remembers what moved it
- **Goal for the player:** The game keeps the reasons behind the committee's mood, for every club.
- **Scope:** `engine/committee/CommitteeManager` weekly judgement (`:322-376`), `data/ClubCommittee` (BOOK3PRO's package: a one-day lock, asked in the log)
- **Data (D30):** none. **AI side (D31):** Stored for every club.
- **Save (additive, saveVersion 3):** `ClubCommittee.movers` (week, cause code, up or down; last 6; optional). **Keys (4 bundles):** `committee_mover_*`, about 8.
- **Tests:** `CommitteeMoversTests` (a heavy defeat and a big gate both appear, in order of weight)
- **Done when:** Nothing on screen yet (WHY-01b). The numbers of a seeded season do not move.
- **Size:** 90 min · **Machine:** WORKSTATION, lane A · **Day:** Mon 7 Dec · **Branch:** `ws/WHY-01a` · **Needs:** nothing

#### WHY-01b · Committee screen: why they feel as they do
- **Goal for the player:** Read the committee's mood, its last three causes, and how far a warning is.
- **Scope:** `tables/club/CommitteeScreenTable`, new `CommitteeReadout` (pure)
- **Data (D30):** none. **AI side (D31):** none.
- **Save (additive, saveVersion 3):** none. **Keys (4 bundles):** `committee_why_*`, 7.
- **Tests:** `CommitteeReadoutTest` (place against target; weeks to a warning)
- **Done when:** Committee shows "Uneasy. Lately: the 0-4 at Bolton, the small gate, the debt. Place 9th, they asked for 6th. A warning may come in about three weeks."
- **Size:** 60 min · **Machine:** WORKSTATION, lane A · **Day:** Tue 8 Dec · **Branch:** `ws/WHY-01b` · **Needs:** WHY-01a

#### R-07f · Signing form: the band, the vote risk and his likely answer
- **Goal for the player:** Know before the offer goes whether the committee and the man will say yes.
- **Scope:** `tables/recruitment/SigningForm` (ask in the log); reads `Signings`, `ContractTerms.askingWage`
- **Data (D30):** Word bands: placeholder. **AI side (D31):** AI wage votes are R-07w.
- **Save (additive, saveVersion 3):** none. **Keys (4 bundles):** `signing_band_*`, `signing_likely_*`, 8.
- **Tests:** `SigningForecastTests` (inside the band: no vote; above: "the committee must vote")
- **Done when:** The form says "Committee's band: up to 30s. He asks about 35s. Above the band: a vote, likely refused."
- **Size:** 75 min · **Machine:** WORKSTATION, lane A · **Day:** Wed 9 Dec · **Branch:** `ws/R-07f` · **Needs:** BUG-05

#### RET-01 · Retained list: what he asks and why he said no
- **Goal for the player:** April's list becomes an informed choice.
- **Scope:** `tables/contracts/RetainedListScreenTable`, `engine/contracts/ContractManager` (keep the reason of a refusal)
- **Data (D30):** none. **AI side (D31):** AI retentions use the same terms already.
- **Save (additive, saveVersion 3):** the refusal reason code on the retained-list reply (optional). **Keys (4 bundles):** `retained_asks`, `retained_refused_*`, 5.
- **Tests:** `RetainedReplyReasonTests`
- **Done when:** Each row shows his asking wage; a refusal says "wants 5s more" or "has terms elsewhere".
- **Size:** 60 min · **Machine:** WORKSTATION, lane A · **Day:** Wed 9 Dec · **Branch:** `ws/RET-01` · **Needs:** nothing

#### FIN-02 · Finance forecast
- **Goal for the player:** See how long the money lasts.
- **Scope:** new `engine/finances/FinanceForecast` (pure), `tables/finances/FinancesScreenTable`
- **Data (D30):** none. **AI side (D31):** none (a read-out).
- **Save (additive, saveVersion 3):** none. **Keys (4 bundles):** `finances_forecast_*`, 4.
- **Tests:** `FinanceForecastTests`
- **Done when:** Finances says "At this rate the bank facility is used up in about 7 weeks" and lists the last weeks' balances.
- **Size:** 60 min · **Machine:** WORKSTATION, lane A · **Day:** Thu 10 Dec · **Branch:** `ws/FIN-02` · **Needs:** BUG-09

### Chunk 6: Trainer's Monday note (BOOK3PRO; answers PT-C02)

Lanes: PT-C02a, TR-2t.

*Parity (PARITY-01):* MOR-01b adds one line to the trainer's note (the man lowest in spirits). Engaging and dismissing the trainer (TRN-01) is mid-horizon.

#### PT-C02a · The trainer's Monday note
- **Goal for the player:** Each Monday the trainer says who is sharp, who is jaded and what the week's work did.
- **Scope:** `engine/training/Training` (build the note from `TrainingWeekReport`), `MessageManager`, the Training screen shows the last note
- **Data (D30):** Text in the bundles; word bands placeholder. **AI side (D31):** The report exists for every club; only the player gets the letter.
- **Save (additive, saveVersion 3):** none. **Keys (4 bundles):** `trainer_note_*`, about 14.
- **Tests:** `TrainerNoteTests` (names the two most jaded men; a hard week says condition fell)
- **Done when:** Monday's inbox has a short note in period words; the Training screen keeps the latest one.
- **Size:** 90 min · **Machine:** BOOK3PRO · **Day:** Wed 2 Dec · **Branch:** `b3/PT-C02a` · **Needs:** nothing

#### TR-2t · Training plan templates
- **Goal for the player:** Choose a week in one press: era week, cup week, recovery, pre-season.
- **Scope:** `gamedata/core/training/` (templates), `engine/training/TrainingRules`, `tables/club/TrainingScreenTable`
- **Data (D30):** Four templates: placeholder (D30). **AI side (D31):** AI clubs pick a template by date (cup week, pre-season).
- **Save (additive, saveVersion 3):** none. **Keys (4 bundles):** `training_template_*`, 6.
- **Tests:** `TrainingTemplateTests`; data: `validate.py`, `pytest tools/data`
- **Done when:** Training has four template buttons; the week changes and the next note reflects it.
- **Size:** 60 min · **Machine:** BOOK3PRO · **Day:** Wed 2 Dec · **Branch:** `b3/TR-2t` · **Needs:** PT-C02a

### Chunk 7: Candidates with opinions (BOOK3PRO; answers PT-C04)

Lanes: PT-C04a, PT-C04s, PT-C04b, R-07w.

*Parity (PARITY-01):* SCT-01 (chunk 15, 7 Dec) adds "Send a man to watch him" to the shortlist and the opinion card of PT-C04a; it starts only when PT-C04a is merged.

#### PT-C04a · Candidates: each judge's opinion and the club's view
- **Goal for the player:** Choose between men with other people's opinions on the table.
- **Scope:** `engine/recruitment/Perception`, `Observers`; `tables/recruitment/PerceptionCard`, `CandidatesScreenTable`
- **Data (D30):** Phrases in the bundles; consensus rule placeholder. **AI side (D31):** AI clubs already choose through the same perception.
- **Save (additive, saveVersion 3):** none. **Keys (4 bundles):** `opinion_*`, about 16.
- **Tests:** `CandidateOpinionTests` (two judges disagree; the consensus names the doubt; "the committee favours" is the top man)
- **Done when:** A candidate shows "Trainer: fast, good wind. Captain: shirks a charge." and a line "The committee favours him".
- **Size:** 90 min · **Machine:** BOOK3PRO · **Day:** Fri 4 Dec · **Branch:** `b3/PT-C04a` · **Needs:** BUG-07a

#### PT-C04s · Candidates and Shortlist: sort and filter
- **Goal for the player:** Find the half-back you need in a list of forty.
- **Scope:** `tables/recruitment/CandidatesScreenTable`, `ShortlistScreenTable`, new `CandidateListData` (pure)
- **Data (D30):** none. **AI side (D31):** none.
- **Save (additive, saveVersion 3):** none. **Keys (4 bundles):** `candidates_sort_*`, `candidates_filter_*`, 7.
- **Tests:** `CandidateListDataTest`
- **Done when:** Sort by any column; filter by line and by "the committee favours".
- **Size:** 60 min · **Machine:** BOOK3PRO · **Day:** Fri 4 Dec · **Branch:** `b3/PT-C04s` · **Needs:** PT-C04a

#### PT-C04b · Compare with the man he would replace
- **Goal for the player:** Sign or not: two men side by side, in words.
- **Scope:** new `tables/recruitment/CompareCard`; reads `Perception` and the squad
- **Data (D30):** none. **AI side (D31):** none.
- **Save (additive, saveVersion 3):** none. **Keys (4 bundles):** `compare_*`, 6.
- **Tests:** `CompareDataTest` (picks the first-eleven man of the same place)
- **Done when:** "Compare" on a candidate opens him beside your man of that position.
- **Size:** 60 min · **Machine:** BOOK3PRO · **Day:** Sat 5 Dec · **Branch:** `b3/PT-C04b` · **Needs:** PT-C04a

#### R-07w · Withdraw an offer; AI secretaries ask their committee too
- **Goal for the player:** Take back an open offer; the other clubs live by the same wage rule.
- **Scope:** `engine/recruitment/Signings`, `tables/recruitment/ShortlistScreenTable`
- **Data (D30):** none. **AI side (D31):** AI clubs withdraw a stale offer and face the wage vote above the band (closes the FIX-07 gap).
- **Save (additive, saveVersion 3):** none (offer state gains `WITHDRAWN`). **Keys (4 bundles):** `offer_withdraw*`, 4.
- **Tests:** `OfferWithdrawTests`, `AiWageVoteTests`; re-pin on purpose
- **Done when:** An open offer has "Withdraw" (with a confirmation); the man is free to hear others.
- **Size:** 90 min · **Machine:** BOOK3PRO · **Day:** Sun 6 Dec · **Branch:** `b3/R-07w` · **Needs:** BUG-06

### Chunk 8: Home desk and deadlines (WORKSTATION; answers A1 Q6, Q9, Q16)

Lanes: QOL-01, DESK-02, QOL-06, QOL-05.

*Parity (PARITY-01):* QOL-11 (chunk 14, 11 Dec) puts the Find box in DESK-02's top bar.

#### QOL-01 · Home: "Today's business"
- **Goal for the player:** Home lists what awaits a decision and by when, one click each.
- **Scope:** new `tables/main/DeskData` (pure), `tables/main/HomeScreenTable`, `HomeDashboard`
- **Data (D30):** none. **AI side (D31):** none.
- **Save (additive, saveVersion 3):** none. **Keys (4 bundles):** `desk_*`, about 12.
- **Tests:** `DeskDataTest` (a letter due, a hurt man in the eleven, the retained list open, an offer awaiting)
- **Done when:** Home's first card lists, by date due: letters to answer, the sheet's problems, an unset plan, the retained list. Empty: "Nothing awaits you".
- **Size:** 90 min · **Machine:** WORKSTATION, lane B · **Day:** Mon 7 Dec · **Branch:** `ws/QOL-01` · **Needs:** BUG-01, BUG-02

#### DESK-02 · Top bar: money and next fixture; number keys
- **Goal for the player:** The two facts looked up most often are always on screen.
- **Scope:** `menu/topmenu/MainGameMenuTable`, `screens/MainGameScreen` (keys 1-9 for the left menu)
- **Data (D30):** none. **AI side (D31):** none.
- **Save (additive, saveVersion 3):** none. **Keys (4 bundles):** `topbar_balance`, `topbar_next_fixture`, 3.
- **Tests:** none (layout); check at 1280x720 with the longest club name
- **Done when:** The top bar shows the balance and "Sat 15 Sep v Accrington (H)"; 1-9 open the menu entries.
- **Size:** 60 min · **Machine:** WORKSTATION, lane B · **Day:** Tue 8 Dec · **Branch:** `ws/DESK-02` · **Needs:** DESK-01d

#### QOL-06 · Period terms explained on hover
- **Goal for the player:** Nobody has to know what a retained list or a guarantee is.
- **Scope:** `ui/UiTooltips`, a glossary of about 12 terms used by the headings that show them
- **Data (D30):** Text. **AI side (D31):** none.
- **Save (additive, saveVersion 3):** none. **Keys (4 bundles):** `term_*`, 12.
- **Tests:** none beyond the bundle guard
- **Done when:** Hover on "Retained list", "Guarantee", "Umpire", "Re-election": one plain sentence.
- **Size:** 45 min · **Machine:** WORKSTATION, lane B · **Day:** Tue 8 Dec · **Branch:** `ws/QOL-06` · **Needs:** nothing

#### QOL-05 · Calendar: deadlines, and a click on a free day
- **Goal for the player:** Every obligation has a date on the calendar; a free Saturday is one click from a fixture.
- **Scope:** `tables/schedule/CalendarData`, `MonthView`, `CalendarScreenTable`; a date passed to the Schedule's arrange panel (navigation only)
- **Data (D30):** Dates from `season.json` (sourced). **AI side (D31):** none.
- **Save (additive, saveVersion 3):** none. **Keys (4 bundles):** `calendar_deadline_*`, 6.
- **Tests:** `CalendarDataTest.deadlines` (retained list, draws, reply-by dates)
- **Done when:** The month shows "Retained list closes", draw days and letters due. A click on a free day opens Arrange a friendly on that date.
- **Size:** 75 min · **Machine:** WORKSTATION, lane B · **Day:** Wed 9 Dec · **Branch:** `ws/QOL-05` · **Needs:** BUG-01

### Chunk 9: Secretary-only start (BOOK3PRO; answers never-list; pillar 1)

Lanes: D36-9a, D36-9b, NP-04m. Bug cards of this chunk (section 3): BUG-10, BUG-11.

#### D36-9a · New Game offers the secretary only
- **Goal for the player:** You are the club secretary; no modern professions on the first screen.
- **Scope:** `gamedata/core/professions.json` (flags), the new-career wizard, `Profession`
- **Data (D30):** Flags only. **AI side (D31):** none.
- **Save (additive, saveVersion 3):** none; old saves keep their role. **Keys (4 bundles):** `new_game_role_secretary*`, 3.
- **Tests:** `SecretaryOnlyStartTests`; data: `validate.py`, `pytest tools/data`
- **Done when:** New Game has no profession choice; the career starts as "Secretary".
- **Size:** 60 min · **Machine:** BOOK3PRO · **Day:** Fri 11 Dec · **Branch:** `b3/D36-9a` · **Needs:** nothing

#### D36-9b · Job Board lists secretary posts only; old saves read "Secretary"
- **Goal for the player:** The world has secretaries, not directors and scouts.
- **Scope:** `engine/jobs/JobManager`, `tables/jobs/*`, `tables/person/PersonDisplay`
- **Data (D30):** none. **AI side (D31):** AI clubs stop opening and filling other posts.
- **Save (additive, saveVersion 3):** none (display rule for old roles). **Keys (4 bundles):** `role_secretary_display`, 2.
- **Tests:** `JobBoardSecretaryOnlyTests`, `SaveFixtureTests.v061RoleShownAsSecretary`
- **Done when:** The Job Board shows secretary posts only. A v0.6.1 save that began as a manager reads "Secretary".
- **Size:** 60 min · **Machine:** BOOK3PRO · **Day:** Sat 12 Dec · **Branch:** `b3/D36-9b` · **Needs:** D36-9a, SAVE-01

#### NP-04m · One fictional masthead
- **Goal for the player:** The Monday paper stops carrying a real paper's name.
- **Scope:** `engine/messages/WeeklyPaper`, `tables/inbox/NewspaperView` (ask in the log)
- **Data (D30):** One invented name: placeholder until NP-04. **AI side (D31):** none.
- **Save (additive, saveVersion 3):** none. **Keys (4 bundles):** `paper_masthead`, 1.
- **Tests:** none beyond the bundle guard
- **Done when:** The paper's head shows the game's own title.
- **Size:** 30 min · **Machine:** BOOK3PRO · **Day:** Sun 13 Dec · **Branch:** `b3/NP-04m` · **Needs:** nothing

### Chunk 10: Rules and records (WORKSTATION; answers PT-D01, PT-D02)

Lanes: PT-D01, PT-D02.

#### PT-D01 · Authorities becomes "The rules this season"
- **Goal for the player:** Read the laws and rules in force, the key dates and what changes next.
- **Scope:** `tables/authority/AuthorityScreenTable`, new `RulesData` (pure) over `EraRules.at(date)` and the era events
- **Data (D30):** `era/` data (sourced). **AI side (D31):** none.
- **Save (additive, saveVersion 3):** none. **Keys (4 bundles):** `rules_*`, about 14.
- **Tests:** `RulesDataTest` (1888: no penalty kick; the 1891 change is listed as coming)
- **Done when:** The page lists laws in force, registration and residence rules, this season's dates, coming changes, and past circulars.
- **Size:** 90 min · **Machine:** WORKSTATION, lane B · **Day:** Fri 11 Dec · **Branch:** `ws/PT-D01` · **Needs:** nothing

#### PT-D02 · Personal details becomes "The secretary's book"
- **Goal for the player:** Your own page: engagement, wage, standing with the committee, career so far.
- **Scope:** `tables/person/PersonDetailsScreenTable`, new `SecretaryBookData` (pure)
- **Data (D30):** none. **AI side (D31):** none.
- **Save (additive, saveVersion 3):** none. **Keys (4 bundles):** `book_*`, about 10.
- **Tests:** `SecretaryBookDataTest` (old save without a wage shows "not recorded")
- **Done when:** The page reads like a book entry: club, since when, agreed wage, the committee's word, seasons and places so far.
- **Size:** 75 min · **Machine:** WORKSTATION, lane B · **Day:** Sat 12 Dec · **Branch:** `ws/PT-D02` · **Needs:** WHY-01b

### Chunk 11: Fixture card (BOOK3PRO; answers the era's weekly decision)

Lanes: FS-01c, FC-01a, FC-01b, FC-01c, FC-01d.

*Parity (PARITY-01):* GATE-01 (chunk 15, 11 Dec) adds the admission price to FC-01c's gate book; it starts only when FC-01c is merged.

#### FS-01c · Dated practice matches before the first League Saturday
- **Goal for the player:** A first kick-off inside the first sitting, without having to arrange one.
- **Scope:** `engine/preseason/Preseason`, `engine/temporal/FriendlyArranger`
- **Data (D30):** Count and spacing: placeholder. **AI side (D31):** Every club gets two to four through the same arranger.
- **Save (additive, saveVersion 3):** none. **Keys (4 bundles):** `preseason_practice_*`, 3.
- **Tests:** `PreseasonPracticeTests` (two or more dated before the first League match; none clashes); re-pin on purpose
- **Done when:** The welcome letter names the practice matches and their dates; Continue to event stops on the first.
- **Size:** 60 min · **Machine:** BOOK3PRO · **Day:** Thu 3 Dec · **Branch:** `b3/FS-01c` · **Needs:** nothing

#### FC-01a · Fixture offers by letter: accept or decline, with terms
- **Goal for the player:** Clubs write to offer a match: date, ground, a guarantee or a share of the gate.
- **Scope:** new `engine/temporal/FixtureOffers` and `data/FriendlyTerms`; `FriendlyArranger`; `FriendlyGuarantee`; own random stream `fixture-offer:<club>:<day>`
- **Data (D30):** Guarantee and share rates: placeholder (the era figure is not confirmed). **AI side (D31):** AI clubs offer to and answer each other, and answer the player, through the same function.
- **Save (additive, saveVersion 3):** `Match.friendlyTerms`, `SaveGame.fixtureOffers` (optional). **Keys (4 bundles):** `fixture_offer_*`, about 12.
- **Tests:** `FixtureOfferTests` (terms booked at the match; an offer lapses after its date; AI to AI by the same path); `PlayerBot` answers offers
- **Done when:** A letter: "Bootle offer Sat 13 Oct at their ground, 5 pounds guarantee. Answer by Thursday." Accept puts it in the fixtures.
- **Size:** 90 min · **Machine:** BOOK3PRO · **Day:** Mon 7 Dec · **Branch:** `b3/FC-01a` · **Needs:** BUG-01, sitting 1 report

#### FC-01b · Counter the terms
- **Goal for the player:** Ask for more, or for the home ground, once; they answer next day.
- **Scope:** `engine/temporal/FixtureOffers`, new `tables/schedule/FixtureLetterActions` (one hook line in the Inbox: ask in the log), `ArrangeFriendlyTable` (the player's own offers carry terms)
- **Data (D30):** Acceptance rule: placeholder. **AI side (D31):** AI clubs counter each other by the same rule.
- **Save (additive, saveVersion 3):** within `fixtureOffers`. **Keys (4 bundles):** `fixture_counter_*`, 6.
- **Tests:** `FixtureCounterTests` (a fair counter is accepted; a greedy one refused with the reason)
- **Done when:** The letter has Accept, Counter, Decline. A refusal says why ("they will not travel for less").
- **Size:** 75 min · **Machine:** BOOK3PRO · **Day:** Tue 8 Dec · **Branch:** `b3/FC-01b` · **Needs:** FC-01a

#### FC-01c · The gate book: expected and actual takings
- **Goal for the player:** See what a fixture should bring before agreeing, and what it brought after.
- **Scope:** new `engine/finances/GateBook` (reads the existing gate model), the offer letter, the arrange panel, a "Gate book" list on Schedule
- **Data (D30):** none new (the existing gate model). **AI side (D31):** none (a read-out).
- **Save (additive, saveVersion 3):** `Match.expectedGate` (optional). **Keys (4 bundles):** `gate_book_*`, 7.
- **Tests:** `GateBookTests` (the forecast is stored at agreement and not changed after)
- **Done when:** The offer says "Expected gate 30-45 pounds". After the match the gate book shows expected, taken, paid to visitors, net.
- **Size:** 75 min · **Machine:** BOOK3PRO · **Day:** Wed 9 Dec · **Branch:** `b3/FC-01c` · **Needs:** FC-01a

#### FC-01d · Open Saturdays and likely opponents
- **Goal for the player:** Arrange a friendly without reading an alphabetical list of every club.
- **Scope:** `tables/schedule/ArrangeFriendlyTable`, new `FriendlyChoices` (pure)
- **Data (D30):** none. **AI side (D31):** none.
- **Save (additive, saveVersion 3):** none. **Keys (4 bundles):** `friendly_open_*`, `friendly_filter_*`, 6.
- **Tests:** `FriendlyChoicesTest` (open Saturdays skip League and cup dates; nearest clubs first)
- **Done when:** The arrange panel lists your open Saturdays and opponents by league, region and distance, with the expected gate.
- **Size:** 60 min · **Machine:** BOOK3PRO · **Day:** Thu 10 Dec · **Branch:** `b3/FC-01d` · **Needs:** FC-01c

### Chunk 12: Committee night (BOOK3PRO; answers D36-8)

Lanes: D36-8a, D36-8b. Bug cards of this chunk (section 3): BUG-12.

*Parity (PARITY-01):* DIS-01 (chunk 15) runs on the same day as D36-8a/b in BOOK3PRO's second lane; it does not touch `engine/committee`.

#### D36-8a · Committee night: the rule
- **Goal for the player:** The committee ratifies the eleven; when uneasy it may change one place.
- **Scope:** new `engine/committee/CommitteeNight` (pure rule), called from `TeamSheets.kickOff` for every club; own stream `committee-night:<club>:<match>`; `gamedata/core/committee/rules.json`
- **Data (D30):** Rate and threshold: placeholder; never in the first month of a post. **AI side (D31):** The same function on every AI sheet.
- **Save (additive, saveVersion 3):** `Match.homeCommitteeChange`, `awayCommitteeChange` (optional). **Keys (4 bundles):** none (D36-8b).
- **Tests:** `CommitteeNightTests` (never in the first month; never when confident; one place at most; same seed, same change); re-pin on purpose
- **Done when:** Nothing on screen yet (D36-8b).
- **Size:** 90 min · **Machine:** BOOK3PRO · **Day:** Wed 16 Dec · **Branch:** `b3/D36-8a` · **Needs:** WHY-01a, BUG-11, sitting 1 report

#### D36-8b · Committee night: the letter and the sheet
- **Goal for the player:** When the committee changes a place you are told which, and why.
- **Scope:** `MessageManager`, `tables/match/preview/*`, `tables/squad/TeamSheetEditor` (a marked place)
- **Data (D30):** Text. **AI side (D31):** none.
- **Save (additive, saveVersion 3):** none. **Keys (4 bundles):** `committee_night_*`, 8.
- **Tests:** `CommitteeNightLetterTests`
- **Done when:** A letter before the match: "The committee prefer Ross at right back: Holmes was poor at Bolton." The preview marks the place. PLAYTEST 3.4 passes.
- **Size:** 60 min · **Machine:** BOOK3PRO · **Day:** Wed 16 Dec · **Branch:** `b3/D36-8b` · **Needs:** D36-8a

### Chunk 13: AGM scene and season page (BOOK3PRO; answers season-end payoff)

Lanes: AGM-01a, AGM-01b, AN-01.

*Parity (PARITY-01):* SQD-01 (chunk 15, 18 Dec) follows BUG-12 in `engine/contracts/ContractManager`; prices at the meeting (GATE-02) and ground works (GRD-01) are mid-horizon and hang on AGM-01b.

#### AGM-01a · The annual meeting: the facts
- **Goal for the player:** The season ends on a meeting built from the year's real accounts.
- **Scope:** new `engine/season/AnnualMeeting` (pure build from the accounts, the review and the vote), hooked at the rollover
- **Data (D30):** Question templates: text. Effects on confidence: placeholder. **AI side (D31):** AI secretaries are re-engaged or dismissed by the same rule.
- **Save (additive, saveVersion 3):** `SaveGame.annualMeetings` (one record a season, optional). **Keys (4 bundles):** `agm_question_*`, `agm_*`, about 18.
- **Tests:** `AnnualMeetingTests` (the three questions point at the three largest account lines; a dismissed secretary gets no re-engagement)
- **Done when:** Nothing on screen yet (AGM-01b).
- **Size:** 90 min · **Machine:** BOOK3PRO · **Day:** Thu 17 Dec · **Branch:** `b3/AGM-01a` · **Needs:** BUG-09, BUG-11

#### AGM-01b · The annual meeting: the scene
- **Goal for the player:** One page: accounts, three members' questions, the re-election result, next season's expectations, your re-engagement.
- **Scope:** new `tables/season/AnnualMeetingScreenTable`; a new `GameScreenId` (a new number; none renumbered); a letter that opens it
- **Data (D30):** Text. **AI side (D31):** none.
- **Save (additive, saveVersion 3):** the answers, within `annualMeetings`. **Keys (4 bundles):** `agm_screen_*`, about 10.
- **Tests:** `AnnualMeetingAnswersTests`; `SaveFixtureTests` still green
- **Done when:** After the last match a letter calls you to the meeting. You answer three questions and accept the terms or look elsewhere.
- **Size:** 90 min · **Machine:** BOOK3PRO · **Day:** Fri 18 Dec · **Branch:** `b3/AGM-01b` · **Needs:** AGM-01a

#### AN-01 · The season page
- **Goal for the player:** A page to keep: what this season was.
- **Scope:** new `engine/season/SeasonPage` (pure), shown from History and at the end of the meeting
- **Data (D30):** none. **AI side (D31):** Facts of every club are kept, so any club's page can be shown.
- **Save (additive, saveVersion 3):** within `annualMeetings` (facts stored, never recomputed). **Keys (4 bundles):** `season_page_*`, about 10.
- **Tests:** `SeasonPageTests` (table, best gate, top scorer, the eleven most picked)
- **Done when:** History has "1888-89: the season page" with the table, your place, best gate, top scorer and most-picked eleven.
- **Size:** 75 min · **Machine:** BOOK3PRO · **Day:** Fri 18 Dec · **Branch:** `b3/AN-01` · **Needs:** AGM-01a

### Chunk 14: Parity I: find and note (WORKSTATION; answers parity gap 10)

Lanes: QOL-12, QOL-11.

#### QOL-12 · A pencil note on a man
- **Goal for the player:** Write a line about a man and find it again: the secretary's own book.
- **Scope:** `system/SaveGame` (a map of notes by player id), `tables/player/PlayerDetailData`, `PlayerDetailScreenTable` (the page's first input), `tables/squad/PlayersListData` (a mark)
- **Data (D30):** none. **AI side (D31):** none (the secretary's own book).
- **Save (additive, saveVersion 3):** `SaveGame.playerNotes` (optional). **Keys (4 bundles):** `player_note_*`, 4.
- **Tests:** `PlayerNotesTests` (a note survives save and load; an empty note is removed; the v0.6.1 fixture still loads)
- **Done when:** The player page has a "Note" line of up to 140 characters; the squad list shows a pencil mark on a man who has one.
- **Size:** 45 min · **Machine:** WORKSTATION, lane B · **Day:** Fri 11 Dec · **Branch:** `ws/QOL-12` · **Needs:** QOL-04, SAVE-01

#### QOL-11 · Find: one box for men, clubs, letters and notes
- **Goal for the player:** Type a name and go to the man, the club or the letter.
- **Scope:** new `tables/main/FindData` (pure), a field in `menu/topmenu/MainGameMenuTable`, `screens/MainGameScreen` (the key `/`)
- **Data (D30):** none. **AI side (D31):** none.
- **Save (additive, saveVersion 3):** none. **Keys (4 bundles):** `find_*`, 6.
- **Tests:** `FindDataTest` (start and middle of a word; accents folded; a man the club has not heard of is not found; a note's words are found)
- **Done when:** Typing "Ross" in the top bar lists the men, clubs and letters with that word; Enter opens the first. Only men the club knows of are listed.
- **Size:** 75 min · **Machine:** WORKSTATION, lane B · **Day:** Fri 11 Dec · **Branch:** `ws/QOL-11` · **Needs:** DESK-02, QOL-12

### Chunk 15: Parity II: the men, the watch and the gate (BOOK3PRO; answers parity gaps 2, 4, 7, 8 and 9; R-FUT-D25, R-FUT-D26)

Lanes: SCT-01, MOR-01a, MOR-01b, GATE-01, DIS-01, SQD-01.

#### SCT-01 · Send a man to watch him
- **Goal for the player:** When the judges disagree about a candidate, send the trainer or a committee man to see him play.
- **Scope:** new `engine/recruitment/WatchTrips` (pure: who can go, the fare, the day; own stream `watch-trip:<club>:<day>`), the existing `Perception.watch` (`engine/recruitment/Perception.java:503`), `tables/recruitment/ShortlistScreenTable`, `PerceptionCard`, a Monday report letter
- **Data (D30):** Fare by distance band: placeholder (fares are not sourced). Ninety minutes seen per trip: rule. **AI side (D31):** AI clubs send their trainer to watch their first choice before an offer, by the same function and fare.
- **Save (additive, saveVersion 3):** `SaveGame.watchTrips` (optional). **Keys (4 bundles):** `watch_trip_*`, 8.
- **Tests:** `WatchTripTests` (the range narrows after the trip; the fare is booked; no trip without the money; an AI club's trip takes the same path); re-pin on purpose
- **Done when:** A shortlisted man has "Send a man to watch him": you choose who goes and see the fare. On Monday a letter gives that judge's opinion and the range is narrower.
- **Size:** 90 min · **Machine:** BOOK3PRO, lane 2 · **Day:** Mon 7 Dec · **Branch:** `b3/SCT-01` · **Needs:** PT-C04a, BUG-06, R-FUT-D25

#### MOR-01a · A man's spirits: the value and what moves it
- **Goal for the player:** Every man has a mood that follows how he is treated.
- **Scope:** new `engine/morale/Spirits` (pure weekly rule), `data/Player` (one optional field), the weekly hook in `engine/FuttoboruGameEngine` beside the training week, `gamedata/core/morale/rules.json`
- **Data (D30):** Movers and weights (picked or left out, results, his wage against what he asked, a fine, a long injury): placeholder. **AI side (D31):** Every man of every club, by the same rule.
- **Save (additive, saveVersion 3):** `Player.spirits` (optional; absent reads as level). **Keys (4 bundles):** none (MOR-01b).
- **Tests:** `SpiritsTests` (left out four weeks: it falls; a win lifts the eleven; same seed, same values; a save without the field reads level); data: `validate.py`, `pytest tools/data`
- **Done when:** Nothing on screen yet (MOR-01b). Spirits do not enter the instant result (R-FUT-D24), so the results of a seeded season do not move.
- **Size:** 90 min · **Machine:** BOOK3PRO, lane 2 · **Day:** Tue 8 Dec · **Branch:** `b3/MOR-01a` · **Needs:** PT-C02a, sitting 1 report, R-FUT-D26

#### MOR-01b · Spirits in words: sheet, squad list, player page and the trainer's note
- **Goal for the player:** See who is in good heart and who is sullen, and why.
- **Scope:** new `engine/morale/SpiritsWords` (pure), `tables/squad/TeamSheetEditor`, `PlayersListData`, `tables/player/PlayerDetailData` (WORKSTATION's tables: ask in the log), `engine/training/Training` (one line in the Monday note)
- **Data (D30):** Word bands: placeholder. **AI side (D31):** none (a read-out).
- **Save (additive, saveVersion 3):** none. **Keys (4 bundles):** `spirits_*`, 8.
- **Tests:** `SpiritsWordsTest`, `TrainerNoteTests.namesTheLowestMan`
- **Done when:** Each man shows one word ("in good heart", "content", "unsettled", "sullen") with its cause on hover ("left out four weeks"); Monday's note names the lowest man.
- **Size:** 60 min · **Machine:** BOOK3PRO, lane 2 · **Day:** Wed 9 Dec · **Branch:** `b3/MOR-01b` · **Needs:** MOR-01a, PT-C02c, QOL-04

#### GATE-01 · The price at the gate
- **Goal for the player:** Choose the admission for League, cup and friendly matches, and see what it did to the crowd and the takings.
- **Scope:** `data/ClubEconomy` (`admission` reads the club's own choice first), `engine/temporal/MatchScheduler` (`ticketPrice`, `:42`), `engine/finances/GateBook` (the forecast uses the chosen price), the Schedule's gate book panel, `gamedata/core/seasons/1888-89/economy.json` (the price steps)
- **Data (D30):** Steps of 2d, 3d, 4d and 6d: sourced (the admissions already cited in `economy.json`). How the crowd answers a price: placeholder. The League's minimum admission is not confirmed and stays empty. **AI side (D31):** AI clubs price through the same function and keep their data price this season (an unchanged price moves no seeded number); their own changes are GATE-02.
- **Save (additive, saveVersion 3):** `Club.admissionChoice` (per kind of match, optional). **Keys (4 bundles):** `gate_price_*`, 7.
- **Tests:** `GatePriceTests` (the data price gives the same gate as before; a dearer gate brings fewer people at more a head; the gate book's forecast follows the price); data: `validate.py`, `pytest tools/data`
- **Done when:** The gate book shows "Admission: League 4d, Cup 6d, friendlies 3d" with a step up and down and the expected gate beside each; after a match it shows the price charged.
- **Size:** 90 min · **Machine:** BOOK3PRO, lane 2 · **Day:** Fri 11 Dec · **Branch:** `b3/GATE-01` · **Needs:** FC-01c, R-FUT-D25

#### DIS-01 · A discipline case by letter
- **Goal for the player:** A man misses training or the train, or is seen the worse for drink: accept his apology, fine him, or leave him out on Saturday.
- **Scope:** new `engine/discipline/DisciplineCases` (pure; own stream `discipline:<club>:<week>`), `engine/injuries/Availability` (a new reason, suspended by the club), `engine/morale/Spirits`, new `tables/discipline/DisciplineLetterActions` (one hook line in the Inbox), `gamedata/core/discipline/rules.json`
- **Data (D30):** Offence kinds: text (an absence with a written apology is sourced; fines for drink are attested, medium confidence). Rate and fine bands: placeholder; never in the first month of a post. **AI side (D31):** AI secretaries answer their own cases by the same function; a man left out is missing from the AI sheet.
- **Save (additive, saveVersion 3):** `SaveGame.disciplineCases`, `Player.suspendedUntil` (optional). **Keys (4 bundles):** `discipline_*`, about 14.
- **Tests:** `DisciplineCaseTests` (a fine is booked as income and lowers his spirits; left out: unavailable for one match, then free; a second offence is named as one; an AI club takes the same path); `PlayerBot` answers cases; re-pin on purpose
- **Done when:** A letter that needs a reply: "Holmes was absent from Tuesday's training and sends his apology." Three answers. The next letter says what he and the others made of it; a man left out shows "suspended by the club" on the sheet.
- **Size:** 90 min · **Machine:** BOOK3PRO, lane 2 · **Day:** Wed 16 Dec · **Branch:** `b3/DIS-01` · **Needs:** BUG-01, MOR-01a, sitting 2 report, R-FUT-D26

#### SQD-01 · Release a man in mid-season
- **Goal for the player:** Let a man go outside April, knowing what it costs.
- **Scope:** `engine/contracts/ContractManager` (a release outside the 16-30 April window), `tables/player/PlayerDetailScreenTable` ("Release him", with `UiDialogs.confirm`), `engine/recruitment/CandidatePools` (he joins the men any club may approach)
- **Data (D30):** What a released man is paid (to the end of the month): placeholder. **AI side (D31):** AI clubs at debt level 2 or 3 release their least-picked man by the same function; any club may then approach him under the existing registration rules.
- **Save (additive, saveVersion 3):** none (the engagement's end date; a reason code, optional). **Keys (4 bundles):** `release_*`, 6.
- **Tests:** `MidSeasonReleaseTests` (wages stop and the pay-up is booked; he appears among the candidates; an AI club deep in debt releases one man; no club goes under eleven men); re-pin on purpose
- **Done when:** The player page has "Release him" in any month: it shows the cost and the balance after; once confirmed he leaves the squad and can be approached by any club.
- **Size:** 75 min · **Machine:** BOOK3PRO, lane 2 · **Day:** Fri 18 Dec · **Branch:** `b3/SQD-01` · **Needs:** BUG-06, BUG-12, R-FUT-D26

## 5. The dated schedule

### 5.1 Day by day

WORKSTATION runs two code lanes at a time (A and B) from 2 to 15 Dec. BOOK3PRO runs one agent from 2 to 23 Dec. A day
holds one to three cards per lane; each card is its own branch and merges when green. *Italics* are reserved time.
Since 1 Dec BOOK3PRO may run a second lane (the note at the top); the parity cards of chunk 15 are placed in it.

| Day | WORKSTATION lane A | WORKSTATION lane B | BOOK3PRO | BOOK3PRO lane 2 (parity) | Producer and PM |
|---|---|---|---|---|---|
| Wed 2 Dec | LP-01b, BUG-01 | SAVE-01, BUG-02, BUG-03 | PT-C02a, TR-2t |  | Decision sheet |
| Thu 3 Dec | DESK-01b, DESK-01c | BUG-04, BUG-05, BUG-06 | FS-01c, BUG-07a |  |  |
| Fri 4 Dec | DESK-01d, PT-C01-3 | BUG-07b, INV-01, PT-C02c | PT-C04a, PT-C04s |  | Build S1 |
| Sat 5 Dec | PT-C02b | SHEET-01, QOL-04 | PT-C04b |  | **Sitting 1** |
| Sun 6 Dec | CMP-01, *Fixes from sitting 1* | PT-C02d, *Fixes from sitting 1* | R-07w, *Fixes from sitting 1* | *Fixes from sitting 1* |  |
| Mon 7 Dec | WHY-01a, BUG-08 | QOL-01 | FC-01a | SCT-01 |  |
| Tue 8 Dec | BUG-09, WHY-01b | DESK-02, QOL-06 | FC-01b | MOR-01a | Build S2 |
| Wed 9 Dec | R-07f, RET-01 | QOL-05 | FC-01c | MOR-01b | **Sitting 2** |
| Thu 10 Dec | FIN-02, *Fixes from sitting 2* | *Fixes from sitting 2* | FC-01d, *Fixes from sitting 2* | *Fixes from sitting 2* |  |
| Fri 11 Dec | *Reserved: fixes* | PT-D01, QOL-12, QOL-11 | D36-9a | GATE-01 |  |
| Sat 12 Dec | *Reserved: fixes* | PT-D02 | BUG-10, D36-9b | *Reserved: fixes* | Build S3 |
| Sun 13 Dec | *Fixes from sitting 3* | *Fixes from sitting 3* | BUG-11, NP-04m | *Fixes from sitting 3* | **Sitting 3** |
| Mon 14 Dec | *Release pass, notes* | — | *Fixes from sitting 3* | *Fixes from sitting 3* | Long pass |
| Tue 15 Dec | *Tag, handoff* | — | *Takes over all packages* |  | **v0.6.2-alpha** |
| Wed 16 Dec |  |  | D36-8a, D36-8b | DIS-01 |  |
| Thu 17 Dec |  |  | BUG-12, AGM-01a | *Reserved: fixes* |  |
| Fri 18 Dec |  |  | AGM-01b, AN-01 | SQD-01 | Build S4 |
| Sat 19 Dec |  |  | *Fixes, same day* | *Fixes, same day* | **Sitting 4** |
| Sun 20 Dec |  |  | *Fixes from sitting 4* | *Fixes from sitting 4* |  |
| Mon 21 Dec |  |  | *Fixes from sitting 4* | *Fixes from sitting 4* |  |
| Tue 22 Dec |  |  | *Release pass* |  | Long pass |
| Wed 23 Dec |  |  | *Tag, break handoff* |  | **v0.7.0-alpha or v0.6.3-alpha** |

**Parity cards and capacity (PARITY-01).** WORKSTATION has 28 lane-days. PT-D01 and PT-D02 merged early, which gave lane B
back 11 and 12 Dec: QOL-12 and QOL-11 take **11 Dec** (120 minutes) and 12 Dec stays reserved, so about 9.5 of the 28
lane-days (34%) remain for sitting fixes. BOOK3PRO's second lane (open since 1 Dec) carries the six cards of chunk 15 on
six days, all after sitting 1's report (Motion 4): 7, 8, 9 and 11 Dec for the build of sitting 3, 16 and 18 Dec for the
build of sitting 4. Its other days are reserved, so more than a third of BOOK3PRO's lane-days stay free for fixes.
**Nothing planned before is displaced.** If a sitting's fix list is longer than a day, the PM drops parity cards in this
order: MOR-01b with MOR-01a, GATE-01, SQD-01, DIS-01, QOL-11, SCT-01, QOL-12. A dropped card moves to January.

**Merge points.** Each machine merges its own green branches to develop at once (CLAUDE.md). Four merges are fixed:
the build for a sitting is develop at the end of the day before it (4, 8, 12 and 18 Dec). A card not merged by then waits
for the next sitting; the sitting does not move. LP-01b merges first and the loop probe is run once on that commit,
unattended: it is the "before" figure. SAVE-01 merges before the first card that adds a save field (BUG-01).

**Critical path.** LP-01b → BUG-01 → DESK-01b/c/d and QOL-01 → sitting 1 → FC-01a → FC-01b/c/d → sitting 3 →
`v0.6.2-alpha`; then D36-9a → BUG-11 → D36-8a (which also needs WHY-01a) → AGM-01a → AGM-01b → sitting 4 → the last
tag. Eight cards need BUG-01 directly. The four sittings are the scarce resource, not machine time.

### 5.2 The four sittings (R-FUT-17)

Each is 30-60 minutes on seed 1888, with a clock. The report is saved the same day in `docs/playtest/` from the
template in PLAYTEST, plus two lines: "did you know why?" per result, refusal and committee mood, and "the anecdote you
would tell". What blocks play is fixed the same day. The next days are re-ranked from the report.

**Sitting 1, about Sat 5 Dec.** Build: develop at the end of 4 Dec. Contains: Chunks 1 and 2 (all class A bugs), the trainer's note, practice matches; from chunks 3 and 4 what is merged (preview strength, condition per man).
- Script: PLAYTEST sitting 1, steps 1.1-1.13 (1 Apr to mid Sep 1888). Clock: first kick-off.
- Checks: 1.10 Continue to event stops on a letter and says why (BUG-01). 1.6 the sheet warns about a hurt man (BUG-02). 1.9 a calendar click opens that match (BUG-03). 1.11 no Watch button on the default engine (BUG-04). First kick-off inside 15 minutes with a practice match (FS-01c).
- Decides: Whether tier 3 (fixture card, committee night, the meeting) starts as ranked.

**Sitting 2, about Wed 9 Dec.** Build: develop at the end of 8 Dec. Contains: + chunks 3, 4, 6, 7; from chunk 5 the committee read-out; from chunk 8 Today's business and the top bar.
- Script: PLAYTEST sitting 2, steps 2.1-2.10 (Sep to Dec 1888). Three timed weeks with a decision count.
- Checks: 2.1 each result has a why line. 2.2 the hurt man is flagged. 2.3-2.5 candidates carry opinions; an offer can be withdrawn. 2.9 the committee's word comes with its causes. "Did you know why?" for result, refusal and committee mood.
- Decides: Whether the week reaches 3 real decisions; whether a stretch item is taken.

**Sitting 3, about Sun 13 Dec.** Build: develop at the end of 12 Dec. Contains: + the rest of chunks 5 and 8, chunk 10, chunk 11 (fixture card); the parity cards merged by 12 Dec (chunk 14 and, from chunk 15, SCT-01, MOR-01a/b and GATE-01).
- Script: PLAYTEST sitting 3, steps 3.1-3.10 (Jan to Apr 1889): cup, a week away, the retained list. Three more timed weeks.
- Checks: A fixture offer answered each week, with the gate book after. 3.3 the rules page agrees with the era letters. 3.5 Watch only after choosing "New (beta)". 3.8 the retained list shows asking wages and refusal reasons. Finances: forecast and prize row. Parity: Find opens a man by name and by a word of his note (QOL-11, QOL-12); a watch trip narrows a range on Monday (SCT-01); each man shows his spirits in a word with a cause (MOR-01b); a changed admission shows in the gate book (GATE-01).
- Decides: What goes into `v0.6.2-alpha`.

**Sitting 4, about Sat 19 Dec.** Build: develop at the end of 18 Dec. Contains: + chunks 9, 12, 13; DIS-01 and SQD-01 from chunk 15.
- Script: PLAYTEST sitting 4, steps 4.1-4.8 (late Apr to Sep 1889): the season's end and the rollover.
- Checks: 4.2-4.3 the annual meeting replaces the bare letters. 3.4 a committee change comes with a letter. 4.4 the 1 May proposal letter (BUG-12). 4.6 the season page. 4.7-4.8 every new feature survives into 1889-90. New Game shows the secretary only. Committee night may not fire this late: also replay two autumn weeks from the `sitting1` save to meet it. Parity: a discipline case answered, and a man released outside April (DIS-01, SQD-01); if no case comes this late, meet one in the two autumn weeks replayed from the `sitting1` save.
- Decides: `v0.7.0-alpha` or `v0.6.3-alpha`. The closing question: would you start season two?

Between sittings the unattended nets run each night on the build agent: the UI playthrough, the soak (16 seeds, 3
seasons) and the loop probe. The PM looks once in the morning; nobody waits (D40-3). Nobody launches the game on the
WORKSTATION desktop.

### 5.3 Ownership until 15 Dec (then BOOK3PRO owns everything)

| Machine | Packages |
|---|---|
| WORKSTATION | the top bar and Continue, `data/Message` and `engine/messages` (the reply mark), `tables/inbox`, `tables/main`, `tables/schedule/Calendar*` and `MonthView`, `tables/match`, `engine/report`, `engine/team` and `tables/squad`, `tables/player`, `tables/club/CommitteeScreenTable`, `tables/finances` and `engine/finances` read-outs, `tables/contracts`, `tables/authority`, `tables/person`, `screens/SettingsScreen`, `autotest/` |
| BOOK3PRO | `engine/training` and the Training screen, `engine/recruitment` and `tables/recruitment`, `engine/temporal` and the Schedule's arrange panel, `engine/preseason`, `engine/committee`, `engine/season`, `engine/jobs` and `tables/jobs`, `engine/contracts` from 16 Dec, professions data, the paper |

Planned crossings, each asked in the other log and dated so the owner is elsewhere: BUG-05, BUG-06 and R-07f
(`tables/recruitment`; 3 and 9 Dec), WHY-01a and BUG-08 (`engine/committee`; 7 Dec only), BUG-07b
(`tables/club/ClubDetailScreenTable`, jobs; 4 Dec), FC-01b and NP-04m (one hook line each in `tables/inbox`). Parity cards: MOR-01b (`tables/squad`, `tables/player`; 9 Dec) and GATE-01 (`data/ClubEconomy`; 11 Dec) ask in WORKSTATION's log; DIS-01 and SQD-01 run after 15 Dec, when BOOK3PRO owns everything.

### 5.4 Releases (R-FUT-18)

| Tag | Date | Cut by | Must contain | Release pass |
|---|---|---|---|---|
| `v0.6.2-alpha` | 14-15 Dec | WORKSTATION | BUG-01 to BUG-09; chunks 1, 2, 3, 4, 5 and 8; chunks 6, 7 and 10 and the fixture card if a sitting played them; the `v0.6.1` fixture loads; the parity cards of chunks 14 and 15 that sitting 3 played (R-FUT-D25, D26) | 14 Dec: the long pass once on the build agent (full, smoke, playthrough, soak). 15 Dec: no class A bug open; sittings 1-3 reported; save a `v0.6.2` fixture; STATUS and the placeholder total updated; tag, fast-forward `main`, handoff line. |
| `v0.7.0-alpha` "The secretary's desk" | 22-23 Dec | BOOK3PRO | all of v0.6.2; the fixture card; the secretary-only start; committee night; the annual meeting and the season page; BUG-10 to BUG-12; a save fixture per tag; `v0.6.1` and `v0.6.2` saves load; DIS-01 and SQD-01 if sitting 4 played them | 22 Dec: the long pass once (R-FUT-D20). 23 Dec: the four sittings reported and the producer says yes to "would you start season two?"; otherwise the same content ships as `v0.6.3-alpha` and v0.7.0 waits. Then the break handoff. |

The version names are proposals; the producer names the tags.

## 6. Out this season (R-FUT-15)

- **Match engine, viewer and calibration work.** The engine is frozen (D40-2).
- **In-match orders.** The engine is frozen (D40-2).
- **The 1891 laws in the instant result.** The engine is frozen (D40-2).
- **The 1889-90 pack and Phase 5.** Parked by decision; needs a clean played season first.
- **Trial scenes and the practice-match trial.** D28 Q4 stands: trials wait for the watched engine.
- **The travel plan.** The numbers are not sourced.
- **Gate prices and season tickets.** The numbers are not sourced. The minimum admission is not confirmed.
- **Turnstiles.** A new system; no play report asks for it.
- **Placards.** A new system; no play report asks for it.
- **Ground works.** The numbers are not sourced.
- **Landlord and patron choices.** A new system; no play report asks for it.
- **Company conversion.** A new system; no play report asks for it.
- **Protests.** The numbers are not sourced. League fines and fees are not confirmed.
- **Weather calls.** A new system; no play report asks for it.
- **Charity cups.** A new system; no play report asks for it.
- **Press relations.** A new system; no play report asks for it.
- **Monthly committee motions.** A new system; no play report asks for it. Committee night comes first.
- **Delegation to an assistant.** A new system; no play report asks for it.
- **The full mastheads (NP-04) and the back numbers.** One fictional masthead ships now; the rest waits for the paper's own lane.
- **The record book (AN-02).** The season page ships now; records need two played seasons.
- **Vices, health and the influenza.** Research (VH-1) is not done; it is a season-two event.
- **Individual training.** A new system; no play report asks for it.
- **A "go and watch him" action.** Fares are not sourced; not verified what exists.
- **Crowd-idol effects on gates.** It would tune the gate model: no calibration this season.
- **Scouting or staff screens.** A named scout is an anachronism before 1900 (never-list).
- **Sound.** Not gameplay.
- **The refactor of the global accessors.** Too wide for a feature season; see the risk table.
- **Any tuning of placeholder numbers.** No early calibration (D36-5).

**Stretch**, only when a sitting report says the week is still thin: An absence or discipline case by letter, with three answers (F9); Derby days: a marked fixture, a bigger gate, a paper line (RIV-01); The paper prints gates, the committee's mood and one line about another club (NP-01s); The re-election canvass as a choice (RE-01).

**Amendments waiting for the producer (PARITY-01).** R-FUT-D25: "A 'go and watch him' action" becomes SCT-01 (the hook
`Perception.watch` is verified in the code; the fare is a placeholder) and the gate price becomes GATE-01 (the price steps
are sourced; season tickets and the League minimum stay out). R-FUT-D26: the stretch item F9 becomes DIS-01, with MOR-01a,
MOR-01b and SQD-01 beside it. Every other line of this list stands, ground works and monthly motions included. Until the
answers come the list above is the rule and the cards of chunk 15 do not start.

## 7. Risks

| Risk | What it is | How the plan holds it |
|---|---|---|
| **Globals** | 101 `DatabaseLoader.getInstance()` and 101 `getCurrentGame()` call sites; static rule caches (`EraRules`, `TrainingRules`, `InjuryRules`, `FanRules`); `MatchEngines.selected` is a static. | New logic is a pure class that takes the save, the club and the date as arguments (`MatchWhy`, `DeskData`, `CommitteeNight`...). No new static state. BUG-04 reads the selected engine at the click, not at class load. The refactor itself is out. |
| **UI code that changes the game** | Five screens did (BUG-07a, BUG-07b). A copied pattern breaks "same seed, same game". | Every card names a pure data class for its screen. `ScreensReadOnlyTests` compares the save's fingerprint before and after building each screen's data; a new screen adds its line there. Player actions go through one engine call. |
| **File ownership between machines** | Both machines work until 15 Dec. Five WORKSTATION lanes touch BOOK3PRO's packages: BUG-05, BUG-06, R-07f (recruitment tables), WHY-01a and BUG-08 (`engine/committee`), BUG-07b (jobs). Two BOOK3PRO lanes touch the Inbox (FC-01b, NP-04m). | The board lists the packages before the first claim. A crossing lane asks in the other machine's log and is dated so the owner is elsewhere that day (recruitment tables on 2-3 Dec before chunk 7 starts; the committee on 7 Dec before chunks 9 and 12). Letter buttons live in their own action class with one hook line in the Inbox. From 15 Dec BOOK3PRO owns everything. |
| **Save compatibility** | `saveVersion` stays 3. Eleven new optional fields. `GameScreenId` numbers are stored in letters. One new screen id (the meeting). | SAVE-01 lands first. Every field is optional with a null-safe getter; no migration step. A new screen id takes a new number; none is renumbered. A second fixture is saved at `v0.6.2-alpha`. Both fixtures must load before each tag. |
| **Seeded numbers move** | BUG-08, FS-01c, R-07w, FC-01a and D36-8a change what happens in a season. | Each new daily system forks its own named stream. Each of those lanes says "re-pin on purpose" and re-pins only the tests it moved (D31). No tuning afterwards. |
| **Priority is overloaded** | URGENT means both a red mark and "stops the run". | BUG-01 adds a separate mark and leaves priorities alone, so the inbox colours and the probe's old numbers stay comparable. |
| **The probe does not see new decisions** | `LoopProbe` counts what `PlayerBot` does. A new action the bot never takes is invisible to the measure. | LP-01b lands first and is run once on its own commit (the "before"). FC-01a, BUG-12 and BUG-01 add a bot step. The human count of sittings 2 and 3 is the verdict; the probe is the cross-check. |
| **Two engines** | Condition, the why line and committee night exist only on the instant path. | BUG-04 hides Watch unless the beta engine is chosen. A watched match shows "beta: this view does not use condition or the committee's change". |
| **Rollover** | Features built in 1888-89 may break on 1 May or in 1889-90 (two season clocks). | Sitting 4 plays into September 1889. The soak (16 seeds, 3 seasons) runs nightly on the build agent. Each engine lane's test includes one case dated after the rollover where it stores per-season state. |
| **The build agent after 15 Dec** | The long pass and the nightly nets need it; its disk is nearly full and the controller is being moved. | R-FUT-D20 A. If it is down on 22 Dec, BOOK3PRO runs the release pass locally once (option B) and the tag notes it. |
| **A sitting slips** | The schedule hangs on four reports. | A chunk that is not in a sitting's build moves down; the sitting does not move. With fewer than four reports the last tag is `v0.6.3-alpha`. |
| **Parity cards crowd the sittings** | Eight more cards: six more checks in sitting 3 and two in sitting 4. Four of them are new systems (spirits, discipline, watch trips, the gate price) with placeholder numbers; SCT-01, DIS-01 and SQD-01 move seeded numbers. | They sit on days that were free and keep the reserved third. None starts before sitting 1's report or before its decision (R-FUT-D25, D26). Spirits stay off the match result. A fixed drop order (section 5.1) protects the fix days; a dropped card moves to January. |

## 8. What this plan changes in the review's calendar, and why

1. **LP-01b is the first lane.** The target is "before and after on the same seeds"; the "before" must be printed
   before BUG-01 changes the loop.
2. **FS-01c (dated practice matches) moves from the fixture card to 3 Dec.** Sitting 1 times the first kick-off, and
   the review expects that with a practice match. It is the open part of the merged FS-01, not a new system.
3. **The annual meeting moves to 17-18 Dec and the secretary-only start to 11-13 Dec.** The review dated the meeting
   19-21 Dec, after the sitting (19 Dec) that has to play it.
4. **BUG-07 is two cards**, split by owner: the recruitment screens on BOOK3PRO (before its Candidates chunk), the rest
   on WORKSTATION.
5. **WHY-01 needs an engine lane first (WHY-01a).** The committee's weekly movers are computed and thrown away, so the
   screen has nothing to read. WORKSTATION holds `engine/committee` for one day (7 Dec).
6. **BUG-08 reads the debt level directly** in the weekly judgement instead of subscribing the unused listener: fewer
   moving parts, same effect.
7. **BUG-12, no answer:** the committee signs the proposed men after three days. Squads stay legal and no letter can
   block the rollover.
8. **One lane the review did not list: DESK-01d** carries the stop rules and the "Show figures" setting (R-FUT-D19),
   which every later card relies on.
9. **Members' subscriptions (BUG-09)** get a row only if the figure already exists in the data; no number is invented.
10. **Play reports go to `docs/playtest/`** (the folder that exists); VISION and PLAYTEST name `docs/playtests/` and
    are corrected by the PM in the STATUS truth pass.
11. Work starts on **2 Dec**, not 1 Dec; develop already holds the `v0.6.1-alpha` release, so no landing step is left.
12. **Eight parity cards are added (chunks 14 and 15)** from [PARITY_GAPS_PLAN.md](PARITY_GAPS_PLAN.md), on days that were
    free: one of lane B's two returned days and BOOK3PRO's second lane. Two of them amend Motion 5's OUT list and four
    are outside the ranked set, so they wait for R-FUT-D25 and R-FUT-D26.
