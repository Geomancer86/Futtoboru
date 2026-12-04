# Board (WORKSTATION ⇄ BOOK3PRO)

Claims, file locks and what is ready to take. **Only the PM of each machine edits this file** (R-FUT-5, D33); lanes report to their PM and never edit it. Events go to the machine logs, appended **at the bottom**: [`log/WORKSTATION.md`](log/WORKSTATION.md), [`log/BOOK3PRO.md`](log/BOOK3PRO.md) (`merge=union`, so they never conflict). Format: `YYYY-MM-DD HH:MM · CLAIM|DONE|HANDOVER|BLOCKED|NOTE · item · note`. Claim before you start; never claim an item with an open claim.


**Notice to both PMs (D45 + D46, 2026-12-02):** engine freeze lifted (full engine push). Words + 1-5 stars are the rating form for everything judged. No human testing until the playtest Fri 4 Dec: each lane adds unit + headless screen tests. Develop was red on Jenkins #199/#200 (`MenuEntriesTests.managerMenu` not updated for UI-REG's REGISTRATIONS entry): re-pinned by WORKSTATION. A lane that adds a menu entry or screen updates `MenuEntriesTests`.

## Open claims
| Item | Machine | Branch | Since |
|---|---|---|---|
| SEASON-DEC gameplay + QoL season (Fable): analysis, Council FUT-02, design, plan to 15 Dec (WS) / 23 Dec (B3) — PM, docs only | WORKSTATION | `ws/SEASON-DEC-plan` | 2026-12-01 |
| WS research track (D42): three Sonnet lanes from `docs/data/staging/PLAN.md`, retargeted by D56 to pack A gaps (1893-98: R-405..R-407) | WORKSTATION | `ws/R-*` | 2026-12-01 |
| FIX-CUPSHARE (D31, found at the FIX-CUPBOT re-pin): a game's cup editions share objects with the loaded game data (DatabaseLoader), so a game's changes (start dates, FIX-CUPBOT entrants/exempt list, draws) leak into the data, into a second new game in the same session and into later tests (CompetitionsLoaderTests 32 → 35 after the cup tests); give each game its own copy | BOOK3PRO | `b3/FIX-CUPSHARE` | 2026-12-03 |
| PERF-2: Match day wall time: player's unwatched match joins the pool instead of running serially first (MatchSimulator dispatch, bit-identical) | WORKSTATION | `ws/PERF-2` | 2026-12-03 |
| ENG-NVN: n v n spawning for R-06 practice games (TeamSheet/BodySpawner/AiSetup, bit-identical at 11) | WORKSTATION | `ws/ENG-NVN` | 2026-12-03 |
| ENG-LINESMEN: 1891+ linesmen partisanship: bias only via flags the referee accepts, small weight (LawsSystem/OfficialComponent) | WORKSTATION | `ws/ENG-LINESMEN` | 2026-12-03 |
| PITCH-01b feed per-ground pitch (gfx/ground_pitches.json: length/width/slope/surface) + Turf.cells into EcsMatchEngineAdapter (E-12, result-changing; WS OK) — CAL check vs CAL-E per-season bands; ENGINE_VERSION bump; goldens re-pinned on purpose | BOOK3PRO | `b3/PITCH-01b` | 2026-12-03 |
| SCHED-TAGS (playtest QoL): tag schedule entries + the home next-match widget as DERBY (same town/area, clubs.json) or CUP (non-league competition) where relevant; words + small badge, themed | WORKSTATION | `ws/SCHED-TAGS` | 2026-12-03 |
| PRICE-AI (playtest QoL lever, pulled forward past D57): a committee delegation to manage admission prices per match on a chosen GOAL — "fill the ground" (max attendance) or "best gate" (max money) — building on engine/finances/GatePrice + DELEG-EXT; AI clubs keep GATE-02 | WORKSTATION | `ws/PRICE-AI` | 2026-12-03 |
| FRIENDLY-MOTIVE (playtest QoL lever, pulled forward; QUEUED after PRICE-AI — shares delegation path): give the friendly arranger (DELEG-EXT FriendlyArranger) a MOTIVE — earn money/gate (big-draw opponents) vs match-fitness (sensible strength) — player-set; coordinate with b3/G-13 (WIP AI friendlies) to avoid overlap | WORKSTATION | `ws/FRIENDLY-MOTIVE` | 2026-12-03 |

## Files in use (lock: don't edit these while the claim is open; ask in the log)
| Machine | Item | Paths |
|---|---|---|
| WORKSTATION | Engine (E-10..E-22) | `match/ecs/**` (new ECS engine; BOOK3PRO: E-01 `Position`/`dribbling` data is yours, ask before editing `match/ecs`) |
| WORKSTATION | SCHED-TAGS | `tables/schedule/**` (MonthView) + `tables/main/HomeDashboard` next-match widget + a derby/cup classifier — until SCHED-TAGS merges |
| WORKSTATION | PRICE-AI | `engine/finances/GatePrice` + gate/delegation path (GateBookCard, DelegationCatalog) — until PRICE-AI merges |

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
