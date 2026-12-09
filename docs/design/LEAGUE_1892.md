# 1892: the League in two divisions, decided by the game's own votes (ALL-1892)

Status: **design only, nothing built.** Answers the producer's Q2 on [ALLIANCE.md](ALLIANCE.md) ("keep true history,
model it by votes") and proposes an amended **D-1** (§6). Facts and sources: [../data/history/LEAGUE_1892.md](../data/history/LEAGUE_1892.md);
staged: `docs/data/staging/incoming/ALL-1892/`. Read with [SEASON_PACKS.md](SEASON_PACKS.md) (choices 2-3: the pack gives
the chairs, the game's vote decides who sits), [WORLD_DIVERGENCE.md](WORLD_DIVERGENCE.md) §2 (class S: shape from the
pack, membership is an outcome), D17, D30, D42. Code checked on develop `116bf8ae`.

## 1. What history gives (short)
- **No merger vote between two leagues.** A League meeting (Birmingham, 23 Mar 1892) resolved that the Alliance would
  form a Second Division; the annual meeting (about 13 May 1892) set **First Division 16, Second Division 12** and
  **elected every club by ballot** of the members. The Alliance did not dissolve itself; its clubs applied and left.
- **First Division ballot:** 3 retiring (WBA excused as Cup holders) + 2 new = 5 places. Wednesday 10, Forest 9,
  Accrington 7, Stoke 6, Newton Heath 6 in; Sheffield United 5, Darwen 4, four others out.
- **One form, two ballots:** an applicant stayed a candidate for the Second if it failed for the First, unless it struck
  the clause out (Liverpool did, and got nothing). Second Division: Darwen + 8 Alliance clubs + Sheffield United,
  Burslem Port Vale, Northwich Victoria; St George's (insolvent) did not apply. No Second Division vote figures survive.
- **Test matches** (first 22 Apr 1893): bottom three of the First v top three of the Second, one-off, neutral ground,
  replay if drawn; winners go up (formally "considered for election"), losers go to the Second.

## 2. The model in one rule
The **shape** is class S (era events, on their real dates, in every world); the **membership** is class O (the save's
own votes and tables). Nothing reads the real 1892 lists (D17; `ReferenceDataGuardTest` extended to the new reference file).
| Era parameter (`era/baseline.json` 1888 value → 1892 event) | Source event |
|---|---|
| `league.divisions` 1 → 2, `league.promotion` NONE → TEST_MATCHES | core `league-1892-second-division` (exists, verified, unread by code) |
| `league.topDivisionClubs` 14 → **16** | staged `league-1892-first-division-sixteen` (unverified, May 1892) |
| **new** `league.secondDivisionClubs` 0 → 12, `league.testMatchPairs` 0 → 3 | added to the same event when core opens (LG-1892a) |
| **new** `league.cupHolderExempt` false → true (placeholder scope: 1892 only sourced) | LG-1892a; D30 placeholder |
| **new** `league.secondDivisionReElection` 0 → 4 (placeholder, D30) | LG-1892a |
The rule is read at the League's annual meeting as `EraRules.at(nextSeasonStart, "football-league")`, so a mod changes
1892 with one event, and a world without the event keeps one division (today's behaviour).

## 3. How the 1892 annual meeting runs in the game
Trigger: the meeting after a season whose next season resolves `divisions` 2 while the save has one League division.
1. **Applications (April, after both tables end).** Every non-League club with ≥ 11 men and a ground may apply (today's
   AI dice in `ReElectionManager.open`; Alliance clubs weighted by their Alliance table, ALL-01d). Each application
   carries `alsoSecond` (default true). The player's club gets a letter "Apply to the League?" with three answers:
   First Division, else Second (rec.) · First only (the Liverpool gamble: a "why" line says what it risks) · do not apply.
2. **Ballot one, First Division.** `places = topDivisionClubs − (members − retiring)`; retiring = bottom
   `reElectionPlaces`, minus the Cup holder when `cupHolderExempt` (the next club up does *not* replace it, as in 1892).
   Voters = members not retiring (as today). Same `tally` and `standing`; the paper prints the vote like 1892's.
3. **Ballot two, Second Division.** Chairs = `secondDivisionClubs`. Candidates = ballot-one losers (failed members such
   as 1892's Darwen first; they keep their member standing) + applicants with `alsoSecond`. Voters = the new First
   Division (placeholder: who voted is not sourced). Fewer candidates than chairs: the Second plays with fewer clubs
   (byes), never below `minClubs` 8 (placeholder), else the Second waits a year with a letter (INV-01: no dead end).
4. **Moves.** An elected club leaves its old league at once (ALL-01c rule: one league per club).
5. **The Alliance after the meeting.** If ≥ 6 Alliance clubs remain, the Alliance holds its own meeting as every year
   (ALL-01c) and goes on as a third level; if fewer, it **lapses with a letter** ("absorbed by the League's Second
   Division"), its leftovers return to friendlies and the cup and may apply next spring. History: in most saves the
   Alliance's clubs are the strongest applicants, so it lapses as it did; when the save's vote differs, it does not.
6. Then both 1892-93 editions are generated (`generateNextSeason` per division, `LeagueFixtureGenerator` as today).

## 4. Two divisions from 1892-93
- **Data shape.** The Second Division is a second `League` in the main authority with `dataId`
  `football-league-second` and `level` 2 (ALL-01a's `dataId` + `Leagues` helper; `League.level` exists, `parent`
  is transient so not used). Its rules come from the same competition record family (`competitions.json` gains the
  record in LG-1892a, staging first). Contracts: Second Division clubs are League clubs (`ContractManager.isLeagueClub`
  stays "any authority league"; a `league2` band is a later RS item, placeholder same as `league`).
- **Season end, in order:** (a) both tables final; (b) **test matches**: pair First n−k+1..n with Second k..1
  (`testMatchPairs` k = 3: 16th v 1st, 15th v 2nd, 14th v 3rd, as 1893), one-off on a neutral ground (nearest League
  ground to both, as the cup's neutral rounds), replay on a draw (`checkCupReplays` path, neutral ground kept);
  ties dated from `SeasonCalendar` (Saturday after the League's last day, replay the Thursday); (c) a winner from the
  Second takes the First Division place, the loser goes down (1893-95: every winner went up; "considered for
  election" stays a news word); a club that refuses to drop (Accrington 1893) is out of scope for 1.x; (d) each
  division's annual meeting: First Division no re-election (the tests replace it), Second Division bottom
  `secondDivisionReElection` seek re-election against applicants as today.
- **AI side (D31):** every club plays the tests, applies, votes and canvasses by the same weights as the player;
  committees target "stay up" (First) or "top three" (Second), placeholder.
- **Screens.** Competitions: two divisions; League table detail with test-match zone marks; a test-match card in
  fixtures and the paper; History: both divisions and the 1892 ballot; the AGM page shows two ballots. D46 words +
  stars on the canvass; headless layout test per screen at 1280x720.

## 5. Divergence cases (WORLD_DIVERGENCE §6)
| Case | Game |
|---|---|
| Forest, Wednesday or Newton Heath lose ballot one | they drop to ballot two (form default) and may sit in the Second |
| An Alliance club is not a candidate (fewer than 11 men, no ground) | its chair goes to another applicant |
| The player's club is a League member in the bottom three of 1891-92 | it is in ballot one; if it fails, ballot two; never out without a vote |
| The player's club is Cup holder in the bottom four | excused (rule), with a "why" line |
| The Alliance was never founded in this save (ALL-01b lapsed) | the meeting runs the same; applicants are whoever exists |
| A save from before LG-1892 loaded after May 1892 | stays one division with a letter ("beyond the packs", D-1 A as today); no migration |

## 6. D-1, amended (question for the producer, pick one)
Today **D-1 = A**: after 1 May 1892 one 14-club division, the 1892 change read and ignored. Options:
- **A' (rec): "1892 by the game's vote".** The 1892 meeting runs with the sourced rule (16 + 12, two ballots, the form's
  Second Division clause); 1892-93 is played with two divisions and the April 1893 test matches; the Alliance lapses or
  goes on by its own count. Seasons after 1892-93 continue "beyond the packs" (no 1892-93 squads; era events apply).
  Cost ≈ 8 cards, ≈ 10 h; needs ALL-01a..c first. Goes past VISION's "ending at the 1891 laws" by one season (VISION
  line to amend: "1.0 ends with the 1892 meeting and its first two-division season").
- **B: the 1892 meeting only.** Ballots and the Second Division's membership as in A', then the career pauses after the
  meeting with a page "1892-93 comes with the next pack" (save loadable, Continue off with a "why" line). ≈ 4 cards.
- **C: keep D-1 A.** One division of 14 beyond 1892, the Alliance goes on; 1892 is a news letter. ≈ 1 card (END-92).

## 7. Build cards (replace END-92; B build, R research; ≤ 90 min each)
**LG-1892a (B, data)** · Era rule params · `baseline.json` gains `league.secondDivisionClubs`, `testMatchPairs`,
`cupHolderExempt`, `secondDivisionReElection` (1888 values 0/0/false/0); core `league-1892-second-division` gets the
1892 values; the staged `league-1892-first-division-sixteen` is promoted; `competitions.json` record
`football-league-second`. Staging now, core from 16 Dec (D42). Tests: `validate.py`, `pytest tools/data`, an
`EraProfileTests` case (1892-09-01 resolves 2/16/12/3). 45 min. Needs: ≥ 16 Dec for core.
**LG-14 (exists)** · reads `topDivisionClubs` for the 1891 vote; LG-1892b reuses its "places from size" code. Needs: none.
**LG-1892b (B)** · Two ballots at one meeting · `ReElectionManager` (ballot one places from size and exemption, ballot
two for the Second with losers first), `ReElection` (additive `stage`/`division` fields), `AnnualMeetingPage` two
ballots. AI: every applicant `alsoSecond` = true, voters by the same `tally`. Save: additive. Tests: seeded 1892 meeting
gives 16 + ≤ 12; Cup holder excused; a failed member lands in ballot two; first-only applicant who fails is out. 90 min.
Needs: LG-14, ALL-01a.
**LG-1892c (B)** · The application letter · three answers (§3.1), committee default when unanswered, "why" lines; AI
dice unchanged. Tests: choice respected; no reply = default. 45 min. Needs: LG-1892b.
**LG-1892d (B)** · The Second Division as a league · create `League` level 2 at the meeting, editions and fixtures for
both, one-league-per-club invariant, completion letters gated to members, prizes per record. Tests: 12-club fixtures
(22 rounds); club in one league; old save stays one division. 90 min. Needs: LG-1892b, ALL-01c.
**LG-1892e (B)** · Alliance after 1892 · lapse below 6 with a letter, else its meeting as usual; leftovers to friendlies.
Tests: absorbed case; surviving case. 45 min. Needs: LG-1892b, ALL-01c.
**LG-1892f (B)** · Test matches · pairs from the two tables, neutral ground, replay, outcome moves clubs before the
meetings; `day_order.txt` place; AI and player same path. Tests: 3 ties built from seeded tables; draw → replay;
winner swaps divisions; meeting date after the last tie. 90 min. Needs: LG-1892d.
**LG-1892g (B)** · Screens and paper · Competitions, table zone marks, test-match card, History (two divisions, 1892
ballot), paper meeting report with both ballots, bundle keys ×4. Tests: headless layout per screen; `LanguageBundleKeysTest`.
90 min. Needs: LG-1892d, LG-1892f.
**LG-1892h (T)** · Seeded `PlayerBot` career 1888 → May 1893 (Jenkins slow tier, `@Tag("slow")`): two ballots, two
divisions, test matches; invariants (one league per club, sizes ≤ rule, INV-01), determinism. 60 min. Needs: all above.
**RS-92 (R)** · Gaps: proposer and day/place of the May meeting, Second Division vote, who voted on it, 1893
re-election places, Cup-holder rule (Athletic News, Sheffield Independent via transcriptions). 90 min. Needs: none.
Order: RS-92 any time · LG-14 → ALL-01a..c → LG-1892b → c/d/e → f → g → (16 Dec) a → h. Total ≈ 10 h (option A').
