# Board (WORKSTATION ⇄ BOOK3PRO)

Claims, file locks and what is ready to take. **Only the PM of each machine edits this file** (R-FUT-5, D33); lanes report to their PM and never edit it. Events go to the machine logs, appended **at the bottom**: [`log/WORKSTATION.md`](log/WORKSTATION.md), [`log/BOOK3PRO.md`](log/BOOK3PRO.md) (`merge=union`, so they never conflict). Format: `YYYY-MM-DD HH:MM · CLAIM|DONE|HANDOVER|BLOCKED|NOTE · item · note`. Claim before you start; never claim an item with an open claim.


**Notice to both PMs (D45 + D46, 2026-12-02):** engine freeze lifted (full engine push). Words + 1-5 stars are the rating form for everything judged. No human testing until the playtest Fri 4 Dec: each lane adds unit + headless screen tests. Develop was red on Jenkins #199/#200 (`MenuEntriesTests.managerMenu` not updated for UI-REG's REGISTRATIONS entry): re-pinned by WORKSTATION. A lane that adds a menu entry or screen updates `MenuEntriesTests`.

## Open claims
| Item | Machine | Branch | Since |
|---|---|---|---|
| SEASON-DEC gameplay + QoL season (Fable): analysis, Council FUT-02, design, plan to 15 Dec (WS) / 23 Dec (B3) — PM, docs only | WORKSTATION | `ws/SEASON-DEC-plan` | 2026-12-01 |
| WS research track (D42): three Sonnet lanes from `docs/data/staging/PLAN.md`, retargeted by D56 to pack A gaps (1893-98: R-405..R-407) | WORKSTATION | `ws/R-*` | 2026-12-01 |
| PERF-2: Match day wall time: player's unwatched match joins the pool instead of running serially first (MatchSimulator dispatch, bit-identical) | WORKSTATION | `ws/PERF-2` | 2026-12-03 |
| ENG-NVN: n v n spawning for R-06 practice games (TeamSheet/BodySpawner/AiSetup, bit-identical at 11) | WORKSTATION | `ws/ENG-NVN` | 2026-12-03 |
| ENG-LINESMEN: 1891+ linesmen partisanship: bias only via flags the referee accepts, small weight (LawsSystem/OfficialComponent) | WORKSTATION | `ws/ENG-LINESMEN` | 2026-12-03 |
| TAC-00: Tactics Core (producer 3 Dec, pulled forward past D57): design doc docs/design/TACTICS.md + VISION pillar 4 + ROADMAP decision | WORKSTATION | `ws/TAC-00` | 2026-12-03 |
| TAC-CORE: Tactics Core TAC-01+02 (pulled forward past D57): Tactic model, option catalogue data, compiler to TacticEffect, instant-engine mapping, save | WORKSTATION | `ws/TAC-CORE` | 2026-12-03 |
| TAC-07: Tactics Core TAC-07 (pulled forward past D57): cohesion - shared-minutes pair matrix, line cohesion, out-of-position penalty | WORKSTATION | `ws/TAC-07` | 2026-12-03 || TAC-03: Tactics Core TAC-03 (pulled forward past D57): ECS mapping: consume TacticEffect knobs/plans/place notes, one-back shape, toss | WORKSTATION | `ws/TAC-03` | 2026-12-03 |
| TAC-04: Tactics Core TAC-04 (pulled forward past D57): Tactic sheet UI + TAC-09 library/save-load/.tactic.json/presets | WORKSTATION | `ws/TAC-04` | 2026-12-03 |
| TAC-06: Tactics Core TAC-06 (pulled forward past D57): Familiarity per club (shape/passing/defence/detail), growth/decay, practice session | WORKSTATION | `ws/TAC-06` | 2026-12-03 |
| TAC-10: Tactics Core TAC-10 (pulled forward past D57): Tactics ledger: per-club per-tactic aggregates + screen + papers column | WORKSTATION | `ws/TAC-10` | 2026-12-03 |
| TAC-11: Tactics Core TAC-11 (pulled forward past D57): AI club tactical identity (sourced), slow adaptation, counters | WORKSTATION | `ws/TAC-11` | 2026-12-04 |
| TAC-13: Tactics Core TAC-13 (pulled forward past D57): era gates for tactic options + anachronism setting for modern roles | WORKSTATION | `ws/TAC-13` | 2026-12-04 |
| FIX-SWEEP: ScreenSweepTest red: team sheet tactics column overflow (Understanding/Familiarity/Tactic cards) + COUNTRY screen shows PERSON_DETAILS | WORKSTATION | `ws/FIX-SWEEP` | 2026-12-04 |
| TAC-05: Tactics Core TAC-05 (pulled forward past D57): captain's book - 3 tactics + triggers, armband captain adherence, replaces StandingOrder, both engines | WORKSTATION | `ws/TAC-05` | 2026-12-04 |
| TAC-08: Tactics Core TAC-08 (pulled forward past D57): familiarity + cohesion effects on both engines (execution + variance, cap 6%%) + CAL pass | WORKSTATION | `ws/TAC-08` | 2026-12-04 |
| TAC-12: Tactics Core TAC-12 (pulled forward past D57): nightly tactic-matrix sweep + dominant-strategy alarm | WORKSTATION | `ws/TAC-12` | 2026-12-04 |
| TAC-CAL: Tactics Core calibration pass after TAC-08/11 (ECS grown readings 4.06 g/g, H/D/A 56.3/17.2/26.5) | WORKSTATION | `ws/TAC-CAL` | 2026-12-04 |
| ENG-SIDE: ECS side factors: fatigue/rust (TR-3a) and drink/illness form dips (VH-4b) reach the ECS engine, not only instant; CAL check | WORKSTATION | `ws/ENG-SIDE` | 2026-12-04 |
| TAC-14: Tactics leftovers: danger-man-unmarked book trigger; captain's-book switches counted in ledger + familiarity | WORKSTATION | `ws/TAC-14` | 2026-12-04 |
| FIX-RED: develop red on Jenkins: 4 fast-tier fails (EngineContextGuard TrainingTuning, WeeklyPaper tactic key, PenaltyKicks seed 3, HalfTimeOrdersLayout) + soak (reload != game, 131/132 league matches) | WORKSTATION | `ws/FIX-RED` | 2026-12-04 |
| ERA-94: D60 P1: Pack A laws epoch 1891-1902 (referee control 1894, nets, 1902 area, keeper handling) in both engines + CAL | WORKSTATION | `ws/ERA-94` | 2026-12-04 |
| MC-01: D60 P2 / D58 rails 1+2: competition country+authority fields; authorities.json replaces hard-coded IFAB | WORKSTATION | `ws/MC-01` | 2026-12-04 |
| UX-02: D60 P4: sortable/filterable table helper, wired to the main list screens | WORKSTATION | `ws/UX-02` | 2026-12-04 |
| RIV-01: D60 P5: derby days - sourced rivalries, crowd/takings/spirits, paper build-up, AI same | WORKSTATION | `ws/RIV-01` | 2026-12-04 |
| STATURE: D60 P6: club stature (D50 CG-D3) fully on: Club.stature words+stars, rollover mover, gates on capacity/fanbase/gate, AI same | WORKSTATION | `ws/STATURE` | 2026-12-04 |
| UX-D9a: D54 UX-D9 (D60): match-UI polish on the ECS watch screen | WORKSTATION | `ws/UX-D9a` | 2026-12-04 |
| MC-03: D58 rails 3+4 (D60): per-country/league SeasonCalendar incl. southern-hemisphere seasons; ScriptsLoader uses each edition's country + data founding date | WORKSTATION | `ws/MC-03` | 2026-12-04 |
| TRAVEL-01: D60 P5: travel plans for away matches (train/brake, same day/overnight; cost vs freshness; AI policy) | WORKSTATION | `ws/TRAVEL-01` | 2026-12-04 |
| UX-01: D60 P4: forward navigation + breadcrumb over NavigationHistory | WORKSTATION | `ws/UX-01` | 2026-12-04 |
| SCO-1890: D60 P2: Scotland 1890 - second league live: per-country rollover, callers wired by competition country, Scottish League 1890-91 + SFA, Scottish clubs | WORKSTATION | `ws/SCO-1890` | 2026-12-04 |
| MC-05: D58 rail 5 (D60): Authority/Competitions screens over several authorities; season letters per league | WORKSTATION | `ws/MC-05` | 2026-12-04 |
| UX-03: D60 P4: tooltip pass over screens lacking tips | WORKSTATION | `ws/UX-03` | 2026-12-04 |
| PRESS-01: D60 P5: press relations (talk to the papers, per-paper relation) + new monthly committee motion kinds | WORKSTATION | `ws/PRESS-01` | 2026-12-04 |
| WEATHER-01: D60 P5: weather calls - home club's play-or-postpone decision, referee inspection, consequences of playing on an unfit ground, drainage ground work | WORKSTATION | `ws/WEATHER-01` | 2026-12-04 |
| CHARITY-01: D60 P5: local charity cups (data, competition, entry letter, gate to charity) + season-ticket extras | WORKSTATION | `ws/CHARITY-01` | 2026-12-04 |
| ERA-25: D60 P1 part 2: law epochs 1903-1925 (keeper area 1912, offside 1907/1920/1925 two-man) + W-M/thirdBack/freeKickSpecialist tactic options in ECS | WORKSTATION | `ws/ERA-25` | 2026-12-04 |
| DISMISS-CHECK: secretary dismissals 7-12/season on develop (bot seed 1888) vs bound 5: bisect today's merges, fix if a regression | WORKSTATION | `ws/DISMISS-CHECK` | 2026-12-04 |
| RULE-WAGE (D61): the dated league maximum wage read by every wage setter (offers, renewals, negotiations, AI, retained terms); refusal letter + why line; nothing changes before 1901 | BOOK3PRO | `b3/RULE-WAGE` | 2026-12-04 |
| GRD-01 (D61 F4): grounds through time — schema, loader, validator; capacity for the save's season (pushed, merging next batch) | BOOK3PRO | `b3/GRD-01` | 2026-12-04 |
| RULE-FEE (D61): retain-and-transfer (1893) and the 1908 fee cap read by recruitment/transfers (queued, next free lane) | BOOK3PRO | `b3/RULE-FEE` | 2026-12-04 |
| PLACE-01 (D61 F7): places (town, area, population by year) as a core kind; club -> town link (queued) | BOOK3PRO | `b3/PLACE-01` | 2026-12-04 |
| FIX-SCO (D31): develop red since SCO-1890 — GameDataTests (46 v 35 clubs, no positions) + 5 pytest tools/data reds (positions, Spanish history, staging duplicates, tactic identities) | BOOK3PRO | `b3/FIX-SCO` | 2026-12-04 |

## Files in use (lock: don't edit these while the claim is open; ask in the log)
| Machine | Item | Paths |
|---|---|---|
| WORKSTATION | Engine (E-10..E-22) | `match/ecs/**` (new ECS engine; BOOK3PRO: E-01 `Position`/`dribbling` data is yours, ask before editing `match/ecs`) |
## Ready to take: December season (2026-12-01, SEASON-DEC)
**Plan of record:** [`design/SEASON_DEC_2026.md`](design/SEASON_DEC_2026.md) (56 lane cards, dated schedule, sittings, tags), from review FUT-02 ([`analysis/COUNCIL_FUT-02_2026-12-01.md`](analysis/COUNCIL_FUT-02_2026-12-01.md)). **Producer answered 2026-12-01: D41 = R-FUT-D10..D31 all A.** Lanes running. First lanes: WORKSTATION A LP-01b → BUG-01 → DESK-01b/c; WORKSTATION B SAVE-01 → BUG-02 → BUG-03 → BUG-04; BOOK3PRO PT-C02a → TR-2t → FS-01c → BUG-07a. Package ownership until 15 Dec: plan §5.3.

## Ready to take (2026-11-28, PM refresh after D33 lanes)
Done since DOC-01 (do not take): E-15, E-16b, E-17a, E-17, E-18, E-19a, E-20, E-20b, E-20c, E-DET, E-21f, E-21g, G-10, G-11, G-12, H-05, H-06, INF-01, INF-02, U-13, Q-01 (WORKSTATION). U-20 UI rework, front end + every in-game screen (WORKSTATION, merged fc4e31fa; UI lock released).

**Short term (WORKSTATION, claimed below):** Q-02 "Continue to next match/event" (no 140 clicks before the first match) · D-02 data leftovers (4 placeholder League positions, copied cup rosters review) · E-21j instant goal replay in the watch screen (D24 view buffer).
**Mid term (v0.6.0):** E-21n viewer bugs, deferred by the producer behind core gameplay (not a D31 exception for anything else): (1) "Skip to result" leaves a black screen while the rest of the match is played (`MatchWatchView.render` skips `drawViewer` when skipping; keep drawing the last frame or a pitch with "Playing the rest of the match..."), (2) player scale wrong in perspective: tiny and huge players at the same depth (check sprite scale vs `ViewTransform` depth in `match/ecs/view`, WORKSTATION lock) · E-19b ECS per-tick cost (AI share) so a season on ECS < 2 min · E-21h pitch wear/marks · E-21e camera director + goal moment · E-06 ECS as default after 7 green nightly soaks (~5 Dec), flipped by the producer (D33-8) · Spanish history texts (`text/es/history.json`).
**Long term (v0.7+):** Phase 5 season 2 (1889-90) as a release, era rules applied in both engines (1891 penalties/nets/referee), trial scenes on ECS (R-09), in-match commands (shape/style changes), more competitions; marketing only after a full season plays end to end on the shipped build.
**D36 (play first, 2026-11-28):** BOOK3PRO next, one at a time: PT-01 → LP-01 → FS-01 → CAL-00 → producer plays 1888-89 (four sittings) → G-11 follow-up → G-13 → G-10. Also: GATE-01 (Jenkinsfile + BUILD.md to D36-1), INF-03 daily verdict, PH-01, VISION (producer's ten lines), RF-02 + ORD-01, committee overrule (D36-8), secretary-only roles (D36-9), D19-1 fade (D36-11). WORKSTATION: no new match-view features until E-06 (finish open F-claims; then E-22, E-19, verdict triage, paper/annual pages).
**BOOK3PRO (their claims/plan D34, after D36):** G-09 training (claimed), G-05, R-03..R-08, G-11 follow-up, G-13, R-02 + R-11a (parked), G1 path-aware gate.

## Blocked
| Item | Blocker |
|---|---|
| E-06 switch the game to ECS | E-22 + E-19, 7 consecutive green daily verdicts (D36-1), producer flips (D33-8) |
| Trial scenes (R-09+) | ECS default in the game |
| Phase 5 (season 2) | G-05 + a clean season-1 playthrough on the shipped build |
