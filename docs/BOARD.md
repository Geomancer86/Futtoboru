# Board (WORKSTATION ⇄ BOOK3PRO)

Claims, file locks and what is ready to take. **Only the PM of each machine edits this file** (R-FUT-5, D33); lanes report to their PM and never edit it. Events go to the machine logs, appended **at the bottom**: [`log/WORKSTATION.md`](log/WORKSTATION.md), [`log/BOOK3PRO.md`](log/BOOK3PRO.md) (`merge=union`, so they never conflict). Format: `YYYY-MM-DD HH:MM · CLAIM|DONE|HANDOVER|BLOCKED|NOTE · item · note`. Claim before you start; never claim an item with an open claim.


**Notice to both PMs (D45 + D46, 2026-12-02):** engine freeze lifted (full engine push). Words + 1-5 stars are the rating form for everything judged. No human testing until the playtest Fri 4 Dec: each lane adds unit + headless screen tests. Develop was red on Jenkins #199/#200 (`MenuEntriesTests.managerMenu` not updated for UI-REG's REGISTRATIONS entry): re-pinned by WORKSTATION. A lane that adds a menu entry or screen updates `MenuEntriesTests`.

## Open claims
| Item | Machine | Branch | Since |
|---|---|---|---|
| SEASON-DEC gameplay + QoL season (Fable): analysis, Council FUT-02, design, plan to 15 Dec (WS) / 23 Dec (B3) — PM, docs only | WORKSTATION | `ws/SEASON-DEC-plan` | 2026-12-01 |
| VIEW-PERF (FUT-03 handed): headless viewer perf budget test (frame build cost per tick for the watch screen + scene view at each GfxBudget tier), advisory budget, fix hot spots in viewer code | WORKSTATION | `ws/VIEW-PERF` | 2026-12-03 |
| CMP-02 (PARITY mid, WS): reporter's period lines in the instant-result ticker from stored goals, injuries and why codes | WORKSTATION | `ws/CMP-02` | 2026-12-03 |
| ECS-CMD (FUT-03 handed): interval + dead-ball orders on ECS via Live.orderState / logged order commands (UI + adapter, replays identical) | WORKSTATION | `ws/ECS-CMD` | 2026-12-03 |
| ERA-1891-VIEW (FUT-03 handed): referee on the pitch, linesmen, nets from 1891-92 in viewer + report (RulesProfile era gate) | WORKSTATION | `ws/ERA-1891-VIEW` | 2026-12-03 |
| ECS-SOAK2 (FUT-03 handed): second E19 seed set + 4-season ECS soak 1888-92 with save size and outcome drift per season (nightly only) | WORKSTATION | `ws/ECS-SOAK2` | 2026-12-03 |
| VOICE-ERA (FUT-03 handed): E-02 era-table rows unlocking touchline instructions in later seasons (data + validate; no voice/** code) | WORKSTATION | `ws/VOICE-ERA` | 2026-12-03 |
| WS research track (D42): three Sonnet lanes run continuously from `docs/data/staging/PLAN.md` (D43: lane 3 = South America R-16..18) | WORKSTATION | `ws/R-*` | 2026-12-01 |
| GRD-01a close-season ground works, part 1: a work (stand, banking, fencing, press seats) proposed as a motion through Motions, paid from money in hand, ready by a date, raising capacity/gate; AI clubs by balance; why line; placeholder price list (GAP-1.0b card 15) | BOOK3PRO | `b3/GRD-01a` | 2026-12-03 |
| RS-SQ93b research: sourced men for 1892-93 clubs still under 11 (Walsall 2, Bootle 3, Northwich 3, Burton Swifts 3, Grimsby 5, Crewe 5, Accrington 8, Lincoln 8, Darwen 8, Bolton 8) via 11v11 line-ups, Wayback club histories, newspapers; staging only | BOOK3PRO | `b3/RS-SQ93b` | 2026-12-03 |
| B3 viewer life (producer pick, tour approved): ANIM-08 heading duels (both men jump) + keeper dive landing/get-up → ANIM-09 tired men late on + wind on hair/caps + live tour shots of run-ups/flags — view-only | BOOK3PRO | `b3/ANIM-08`, `b3/ANIM-09` | 2026-12-03 |
| ENG-FIX1: FUT-03 carry-overs (result-changing): GOAP one-twos complete + cut-backs planned, aerial duels real | WORKSTATION | `ws/ENG-FIX1` | 2026-12-03 |
| PERF-1: FUT-03 engine perf toward 1.0 s CPU/match (bit-identical, no result change) | WORKSTATION | `ws/PERF-1` | 2026-12-03 |
| PERF-2: Match day wall time: player's unwatched match joins the pool instead of running serially first (MatchSimulator dispatch, bit-identical) | WORKSTATION | `ws/PERF-2` | 2026-12-03 |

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
