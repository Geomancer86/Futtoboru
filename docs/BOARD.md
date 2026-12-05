# Board (WORKSTATION ⇄ BOOK3PRO)

Claims, file locks and what is ready to take. **Only the PM of each machine edits this file** (R-FUT-5, D33); lanes report to their PM and never edit it. Events go to the machine logs, appended **at the bottom**: [`log/WORKSTATION.md`](log/WORKSTATION.md), [`log/BOOK3PRO.md`](log/BOOK3PRO.md) (`merge=union`, so they never conflict). Format: `YYYY-MM-DD HH:MM · CLAIM|DONE|HANDOVER|BLOCKED|NOTE · item · note`. Claim before you start; never claim an item with an open claim.


**Notice to both PMs (D45 + D46, 2026-12-02):** engine freeze lifted (full engine push). Words + 1-5 stars are the rating form for everything judged. No human testing until the playtest Fri 4 Dec: each lane adds unit + headless screen tests. Develop was red on Jenkins #199/#200 (`MenuEntriesTests.managerMenu` not updated for UI-REG's REGISTRATIONS entry): re-pinned by WORKSTATION. A lane that adds a menu entry or screen updates `MenuEntriesTests`.

## Open claims
| Item | Machine | Branch | Since |
|---|---|---|---|
| FIX-CUPDRAW: UI inventory 4 Dec: seeded 1888 game, no FA Cup draw within 120 days (cup "No ties drawn yet" on 18 Oct); Cup draw screen renders a blank panel | WORKSTATION | `ws/FIX-CUPDRAW` | 2026-12-04 |
| QOL2-U1: Season 2 QoL round (producer 4 Dec, scope B): top bar priority layout, balance/date never truncate, secondary actions to overflow | WORKSTATION | `ws/QOL2-U1` | 2026-12-04 |
| QOL2-U2: shared table fit at 1280 (Club browser, Squad, Candidates, Retained list, Team sheet, Match history): no clipped cells, pinned action column, scroll reset | WORKSTATION | `ws/QOL2-U2` | 2026-12-04 |
| QOL2-U3: live numbers from one source (Committee expectations, Finances verdict, Personal details league/place, load dialog position, inbox counts, "season not started") | WORKSTATION | `ws/QOL2-U3` | 2026-12-04 |
| QOL2-U4: one Fixtures screen (merge Schedule + Calendar), compact calendar cells, W/D/L colours, friendly form side panel | WORKSTATION | `ws/QOL2-U4` | 2026-12-04 |
| QOL2-U5: formats: one game date formatter, plurals, GBP-sd without small caps, date picker for hand-over | WORKSTATION | `ws/QOL2-U5` | 2026-12-04 |
| QOL2-U6: EmptyState widget (cup draw, negotiation, job board, registrations, applications) + breadcrumbs without duplicates, title = crumb | WORKSTATION | `ws/QOL2-U6` | 2026-12-04 |
| QOL2-U7: Home: Today's business grouped + urgent first, widgets above the fold (opponent stars, table slice, balance trend, last result) | WORKSTATION | `ws/QOL2-U7` | 2026-12-04 |
| QOL2-U8: Candidates compact rows + detail side panel + one next-step line (after U2) | WORKSTATION | `ws/QOL2-U8` | 2026-12-04 |
| QOL2-U10: V-01 screenshot tour reaches the 10 missing screens + fixes its 4 broken steps | WORKSTATION | `ws/QOL2-U10` | 2026-12-04 |
| SEASON-DEC gameplay + QoL season (Fable): analysis, Council FUT-02, design, plan to 15 Dec (WS) / 23 Dec (B3) — PM, docs only | WORKSTATION | `ws/SEASON-DEC-plan` | 2026-12-01 |
| WS research track (D42): three Sonnet lanes from `docs/data/staging/PLAN.md`, retargeted by D56 to pack A gaps (1893-98: R-405..R-407) | WORKSTATION | `ws/R-*` | 2026-12-01 |
| STATURE: D60 P6: club stature (D50 CG-D3) fully on: Club.stature words+stars, rollover mover, gates on capacity/fanbase/gate, AI same | WORKSTATION | `ws/STATURE` | 2026-12-04 |
| CHARITY-01: D60 P5: local charity cups (data, competition, entry letter, gate to charity) + season-ticket extras | WORKSTATION | `ws/CHARITY-01` | 2026-12-04 |
| ERA-25: D60 P1 part 2: law epochs 1903-1925 (keeper area 1912, offside 1907/1920/1925 two-man) + W-M/thirdBack/freeKickSpecialist tactic options in ECS | WORKSTATION | `ws/ERA-25` | 2026-12-04 |
| DISMISS-CHECK: secretary dismissals 7-12/season on develop (bot seed 1888) vs bound 5: bisect today's merges, fix if a regression | WORKSTATION | `ws/DISMISS-CHECK` | 2026-12-04 |
| FIX-RED2: develop red after 4 Dec merges: ContractsTests weekly wages booked 3x, InjuryGameTests same-seed injuries moved, EcsSideFactorsTest settled golden moved | WORKSTATION | `ws/FIX-RED2` | 2026-12-04 |
| W-01: D63 world mode key + presets (Historical / Living History / Sandbox), badge, RealismPreset LIVING + SANDBOX | WORKSTATION | `ws/W-01` | 2026-12-04 |
| W-02: D63 activation fields on EraProfile.Event at load + Historical bit-identical guard | WORKSTATION | `ws/W-02` | 2026-12-04 |
| RAT-E1: D62 tools/data/ratings_from_evidence.py from evidence_R-702 (RATINGS_FROM_EVIDENCE §7) | WORKSTATION | `ws/RAT-E1` | 2026-12-04 |
| GATE-GEN: D65 pack_gate counts labelled generated men/births/ratings toward L1/L2, sourced share = L3 (research branch) | WORKSTATION | `ws/GATE-GEN` | 2026-12-04 |
| CAREER-02: fame log + why lines, hearsay spread, SAVE 7 backfill | WORKSTATION | `ws/CAREER-02` | 2026-12-04 |
| CAREER-03: approaches + offer letters, AI poaching (D66 Q3, before freeze) | WORKSTATION | `ws/CAREER-03` | 2026-12-04 |
| CAREER-DIFF: design: difficulty levels (Normal = vision), delegated learning, staff-scaled growth, RPG picks (D66 Q6) | WORKSTATION | `ws/CAREER-DIFF` | 2026-12-04 |
| START-89: producer 4 Dec (D-2 B for 1889-90): New Game offers 1889-90 as a start season (own pack folder from staging, thin squads topped up with generated men, 1888-89 as history) | WORKSTATION | `ws/START-89` | 2026-12-04 |
| CARRY-89: producer 4 Dec: New Game > 1889-90 > "Carry on my 1888-89 career": the player's club, men, honours and played 1888-89 from a season-1 save, the rest of the world from the 1889-90 data | WORKSTATION | `ws/CARRY-89` | 2026-12-04 |
| GATE-GEN2: D67 generated capacity + inherited/generated wage-min and prize money count at L1/L2 (research) | WORKSTATION | `ws/GATE-GEN2` | 2026-12-04 |
| START-1892 (D60 P7, D61 Q-7): second New Career start — data-driven start-season list, world builder for a later season, proven on a test pack; 1892-93 appears once the 16 Dec core push adds its pack | BOOK3PRO | `b3/START-1892` | 2026-12-04 |
| RULE-EFF1: D61 F6 era rules with effects, batch 1 (1888-1894 laws: referee free kick without appeal, decision final, linesmen, goal-kick goal, penalty-area markings, dangerous play, pushing, keeper second touch); refresh `coded` flags by real readers | WORKSTATION | `ws/RULE-EFF1` | 2026-12-04 |
| RAT-E4 (D62): RatingProfile takes a continuous R + confidence (tier kept for hand entries), five tiers shown as words + stars from R; validator accepts the fields; shipped ratings unchanged | BOOK3PRO | `b3/RAT-E4` | 2026-12-04 |
| S2-READY: season-2 screens/letters (final table, re-election, retained list, annual meeting, 1889-90 fixtures/Home) headless tests + fixes, for the producer's weekend season-2 playtest | BOOK3PRO | `b3/S2-READY` | 2026-12-04 |
## B3 next (BOOK3PRO's own queue, 2026-12-04, producer: B3 pulls without waiting; claim in the table above first)
| # | Card | Goal | Model | Needs / source |
|---|---|---|---|---|
| 1 | RAT-E5 | men with no evidence row get the c=0 prior (club+position reserve) in the loader, replaces the RAT-02 coin; `-Dfuttoboru.ratings=off` kept | Sonnet | after RAT-E4; RATINGS_FROM_EVIDENCE §7 |
| 2 | RAT-E8 | player page "rated from: 14 League apps, 2 goals, 1 cap" + confidence stars (D46 why line), headless layout test | Sonnet | after RAT-E4; §7, D62 |
| 3 | RAT-E6 | tools/data/rating_review.py: top-30 and the five review flags per season, one md each (club finish a flag only) + pytest | Sonnet | §7, D62 Q6-7 |
| 4 | RAT-E2b | validate_staging.py: leagueApps <= club games, caps monotonic, null never 0 + test | Sonnet | §7 RAT-E2 |
| 5 | GBH-02 | bodies schema v2 at load (kind, country, authority, parents, dated members, powers, offices, dissolved, founding, majority) + validate.py; old bodies.json loads unchanged | Sonnet | GOVERNING_BODIES, D64; no core rows before 15 Dec |
| 6 | GBH-04 | Bodies.owner(power, country, date); events get optional `power`; meetings pick the owner; identity test 1888-1939 | Opus | after GBH-02 |
| 7 | GBH-05 | Authorities page tree (parents, members, powers by date, next meeting) + layout test | Sonnet | after GBH-02 |
| 8 | W-12 | Living History options + "Rules of the game: when and how" list with the vote (WS: free) | Sonnet | WORLD_SETTINGS §10, D63 |
| 9 | W-11a/b | Sandbox rule book panel (picks, dates, "ignore floors"); S-class events + Sandbox records list (WS: free) | Sonnet | WORLD_SETTINGS §10, D63 Q6-7 |
| 10 | CAREER-09 | AI secretaries retire by age; player retirement letter at 65+ | Sonnet | SECRETARY_CAREER |
| 11 | RULE-EFF2 | F6 batch 2: next uncoded real-effect era events with real readers | Opus | after WS RULE-EFF1; ACT-01 |
| CAREER-04a: D66/D67 skills grow by doing on Normal (growth core, delegation split 35/20, anti-exploit, caps) | WORKSTATION | `ws/CAREER-04a` | 2026-12-04 |
| CAREER-07: D66 Q5 background at New Game (5 fixed choices, default clerk) | WORKSTATION | `ws/CAREER-07` | 2026-12-04 |
Not here: PT4-FIX (sitting-3 bugs all fixed by WS), W-09/W-10 (WS: after soak green), CAREER-04a+ (after WS DIFF-01), 16 Dec core push (D42).

## Ready to take: D63 world settings (2026-12-04, WS PM; cards in docs/design/WORLD_SETTINGS.md §10)
| Card | Goal | Model | Needs |
|---|---|---|---|
| W-01 (claimed WS) | World mode key and presets (Historical / Living History / Sandbox), badge, RealismPreset LIVING + SANDBOX | Sonnet | none |
| W-02 (claimed WS) | Activation fields on EraProfile.Event at load + the Historical bit-identical guard | Sonnet | none |
| W-07 (merged) | schedule + ledger, pressure readers, meetings, AI stance | Sonnet/Opus (W-05) | in order |
| W-13 (merged) | GB-1 delegate seat (D63 Q10: now) | Sonnet | W-05, W-07 |

## Ready to take: D61 foundations for BOOK3PRO (2026-12-04, WS PM; producer "go" to rebalance)
BOOK3PRO had one claim while WORKSTATION was full. These D61 cards are free for BOOK3PRO (claim here first; WS takes any still free on 6 Dec). Source: ROADMAP D61/D62, `docs/data/staging/ACT-01_REPORT.md` (on `research`), `docs/design/RATINGS_FROM_EVIDENCE.md`.
| Card | What | Model | Needs |
|---|---|---|---|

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
