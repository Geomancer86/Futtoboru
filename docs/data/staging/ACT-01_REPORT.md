# ACT-01 activation triage (D61 Q-2)

Input for F6 build lanes. Data: `proposed/activation_ACT-01.json` (78 rows: 50 core events + 28 staged non-press `rule`/`equipment` events; the 289 staged `press-*` news items are skipped).

## Counts

| class | events |
|---|---|
| Q | 11 |
| V | 37 |
| T | 14 |
| E | 16 |
| S | 0 |

coded true: 14. coded false: 64. Real game effect and not coded: 40 (list below).

Method: `coded` = every effect param has a reader in `futtoboru-core/src/main/java` (literal grep: EraRules, RulesProfile.fromEra, PenaltyKicks, PhysicsParams, KitParams, ReElectionManager). Staged events without a param get a proposed param name and are never coded. `gameEffect` marks events that would change play, money or fixtures (cosmetic, news-only and recodification rows are false).

## Events with real game effect, not coded, by date

| date | id | class | pressure | param | note |
|---|---|---|---|---|---|
| 1889-09-01 | ifab-1889-ball-weight | T |  | ball.massMinG, ball.massMaxG | ball.* not mapped to PhysicsParams (grams vs kg), see RulesProfile TODO |
| 1889-09-01 | ifab-1889-referee-free-kick | V | officiating-disputes | rules.refereeFreeKickWithoutAppeal | RulesProfile TODO: refereeFreeKickWithoutAppeal not mapped |
| 1890-09-01 | ifab-1890-no-goal-from-goal-kick | V | scoring | rules.goalFromGoalKick | RestartLaws comes from season, era param unmapped |
| 1891-09-01 | ifab-1891-referee-linesmen | V | officiating-disputes | rules.officials, rules.refereeActsWithoutAppeal | no reader |
| 1891-09-01 | ifab-1891-penalty-area-markings | T |  | pitch.penaltyArea | pitch markings; the law needs them painted |
| 1892-09-01 | league-1892-second-division | V | league-size | league.divisions, league.promotion | SecondDivision/TestMatches code exists via league.secondDivision*/testMatchPairs; league.divisions and league.promotion flags themselves are unread |
| 1892-09-01 | ifab-1892-penalty-kicker-no-second-touch | V | scoring | rules.penaltyKickerSecondTouch | news only, no param |
| 1892-09-01 | ifab-1892-dangerous-play-defined | V | injuries | rules.dangerousPlay | news only, no param |
| 1893-09-01 | ifab-1893-referee-decision-final | V | officiating-disputes | rules.refereeDecisionFinal | RulesProfile TODO: refereeDecisionFinal unmapped |
| 1893-09-01 | league-1893-retain-and-transfer | V | wages | league.retainAndTransfer | retain-and-transfer system not coded |
| 1893-09-01 | ifab-1893-penalty-for-pushing | V | discipline | rules.penaltyForPushing | news only, no param |
| 1895-09-01 | ifab-1895-referee-full-power | V | officiating-disputes | rules.refereeFullPower | news only, no param |
| 1896-09-01 | ifab-1896-penalty-forward-and-charging-from-behind | V | injuries | rules.chargeFromBehind | news only, no param |
| 1896-09-01 | ifab-1896-no-goal-direct-from-free-kick | V | scoring | rules.goalDirectFromFreeKick | RestartLaws exists, era param unmapped |
| 1897-09-01 | ifab-1897-ninety-minutes-half-time | Q |  | rules.minutes | baseline already 90; minutes unmapped |
| 1897-09-01 | ifab-1897-wilful-handling-impeding-defined | V | discipline | rules.handlingWilful | news only, no param |
| 1898-09-01 | league-1898-automatic-promotion | V | league-size | league.promotion, league.topDivisionClubs | promotion/relegation with test-matches already in code; league.promotion flag unread |
| 1898-09-01 | ifab-1898-added-time | Q |  | rules.addedTime | RulesProfile TODO: addedTime unmapped |
| 1898-09-01 | ifab-1898-intentional-handling-pushing | V | discipline | rules.handlingIntentional | news only, no param |
| 1901-01-05 | fa-1901-cup-intermediate-round | V | fixture-congestion | cup.intermediateRound | news only, no param |
| 1901-09-01 | league-1901-maximum-wage | V | solvency | league.maxWagePerWeek | league.maxWagePerWeek not read by any contract code |
| 1901-09-01 | ifab-1901-keeper-handling-any | V | scoring | rules.keeperHandlingPurpose | RulesProfile TODO: keeperHandlingPurpose unmapped |
| 1902-09-01 | ifab-1902-penalty-area-modern | T |  | pitch.penaltyArea | pitch markings |
| 1903-09-01 | ifab-1903-direct-free-kicks | V | scoring | rules.directFreeKicks, rules.advantage | RestartLaws season-based; era param unmapped |
| 1904-09-01 | fa-1904-knees-uncovered | T |  | kit.kneesCovered | kit.kneesCovered unread (kit sprite only) |
| 1905-09-23 | fa-1905-cup-qualifying-cut | V | fixture-congestion | cup.qualifyingRounds | news only, no param |
| 1905-11-18 | fa-1905-cup-strongest-side | V | competitiveness | cup.strongestSideRequired | news only, no param |
| 1908-01-01 | league-1908-transfer-fee-cap | V | solvency | league.transferFeeCap | league.transferFeeCap not read by transfer code |
| 1909-01-01 | league-1909-transfer-fee-cap-withdrawn | V | solvency | league.transferFeeCap | pairs with 1908 cap; unread |
| 1910-09-01 | league-1910-maximum-wage-five | V | solvency | league.maxWagePerWeek | unread, see 1901 |
| 1915-06-01 | league-1915-war-suspension | E |  | league.suspended | league.suspended unread; seasons 1915-19 suspended by hand elsewhere |
| 1919-08-30 | league-1919-resumption | E |  | league.suspended, league.topDivisionClubs | pairs with 1915 suspension |
| 1920-09-01 | ifab-1920-no-offside-throw-in | V | scoring | rules.offsideFromThrowIn | RulesProfile TODO: offsideFromThrowIn unmapped |
| 1920-09-01 | league-1920-third-division | V | league-size | league.divisions | league.divisions=3 unread |
| 1920-09-01 | league-1920-maximum-wage-nine | V | solvency | league.maxWagePerWeek | no reader |
| 1922-09-01 | league-1922-maximum-wage-eight | V | solvency | league.maxWagePerWeek | no reader |
| 1924-09-01 | ifab-1924-goal-from-corner | V | scoring | rules.goalFromCorner | no reader |
| 1931-09-01 | ifab-1931-keeper-four-steps | V | time-wasting | rules.keeperSteps | keeperSteps unmapped |
| 1937-09-01 | ifab-1937-ball-weight | T |  | ball.massMinG, ball.massMaxG | ball.* unmapped |
| 1939-09-01 | league-1939-numbered-shirts | T |  | kit.numbers | kit.numbers unread; shirt-number screens use own data |
