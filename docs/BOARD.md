# Board (WORKSTATION ⇄ BOOK3PRO)

Claims, file locks and what is ready to take. **Only the PM of each machine edits this file** (R-FUT-5, D33); lanes report to their PM and never edit it. Events go to the machine logs, appended **at the bottom**: [`log/WORKSTATION.md`](log/WORKSTATION.md), [`log/BOOK3PRO.md`](log/BOOK3PRO.md) (`merge=union`, so they never conflict). Format: `YYYY-MM-DD HH:MM · CLAIM|DONE|HANDOVER|BLOCKED|NOTE · item · note`. Claim before you start; never claim an item with an open claim.


**Notice to both PMs (D45 + D46, 2026-12-02):** engine freeze lifted (full engine push). Words + 1-5 stars are the rating form for everything judged. No human testing until the playtest Fri 4 Dec: each lane adds unit + headless screen tests. Develop was red on Jenkins #199/#200 (`MenuEntriesTests.managerMenu` not updated for UI-REG's REGISTRATIONS entry): re-pinned by WORKSTATION. A lane that adds a menu entry or screen updates `MenuEntriesTests`.

## Open claims
| Item | Machine | Branch | Since |
|---|---|---|---|
| SEASON-DEC gameplay + QoL season (Fable): analysis, Council FUT-02, design, plan to 15 Dec (WS) / 23 Dec (B3) — PM, docs only | WORKSTATION | `ws/SEASON-DEC-plan` | 2026-12-01 |
| WHY-ECS (FUT-04 bug, D31): on ECS worlds the result why reads the played match; pre-match causes second, 'on paper' | WORKSTATION | `ws/WHY-ECS` | 2026-12-03 |
| ERA-KIT (FUT-04 bug, D31): viewer uses the real season's kits, neutral kit for unknown clubs | WORKSTATION | `ws/ERA-KIT` | 2026-12-03 |
| STAR-PIXEL (FUT-04 bug, D31): pixel-shape stars drawn at size, no linear squeeze | WORKSTATION | `ws/STAR-PIXEL` | 2026-12-03 |
| WS research track (D42): three Sonnet lanes from `docs/data/staging/PLAN.md`, retargeted by D56 to pack A gaps (1893-98: R-405..R-407) | WORKSTATION | `ws/R-*` | 2026-12-01 |
| MOD-01b pack-folder loader (D56): packs in `<game>/mods/data/<pack>/` load after core, validated like core, save header lists packs; first step to pack A (1893-98) | WORKSTATION | `ws/MOD-01b` | 2026-12-03 |
| SAVE-93 (GAP-1.0d card 6): save size and load time of the seed 1888 career on 1 May 1893 (ECS and instant worlds) against the 1.0 rule <= 30 MB; what grows per season; trim only if over | BOOK3PRO | `b3/SAVE-93` | 2026-12-03 |
| CAL-PROBE (GAP-1.0d card 4, input for WS CAL-E per D55 Q-9 A): ECS career harness prints per-season goals (open play / penalties / set pieces), H/D/A, mean XI ratings, sendings-off, injuries next to the real per-season bands; harness only | BOOK3PRO | `b3/CAL-PROBE` | 2026-12-03 |
| ENG-FIX1: FUT-03 carry-overs (result-changing): GOAP one-twos complete + cut-backs planned, aerial duels real | WORKSTATION | `ws/ENG-FIX1` | 2026-12-03 |
| PERF-1: FUT-03 engine perf toward 1.0 s CPU/match (bit-identical, no result change) | WORKSTATION | `ws/PERF-1` | 2026-12-03 |
| PERF-2: Match day wall time: player's unwatched match joins the pool instead of running serially first (MatchSimulator dispatch, bit-identical) | WORKSTATION | `ws/PERF-2` | 2026-12-03 |
| CAL-D: FUT-03 CAL pass after ENG-FIX1 + ECS-INJ2 (ecs-0.37): contract green, goals spread (0-0s, blowouts), wet days, injuries, plan bonus | WORKSTATION | `ws/CAL-D` | 2026-12-03 |
| ENG-NVN: n v n spawning for R-06 practice games (TeamSheet/BodySpawner/AiSetup, bit-identical at 11) | WORKSTATION | `ws/ENG-NVN` | 2026-12-03 |
| ENG-LINESMEN: 1891+ linesmen partisanship: bias only via flags the referee accepts, small weight (LawsSystem/OfficialComponent) | WORKSTATION | `ws/ENG-LINESMEN` | 2026-12-03 |
| B3 grounds (producer pick, chained one lane): GRD-VIS ground works drawn (stands/banking/fence in viewer + ground art, saved per ground) → STANDS-ALL stands + locations for the ~28 generic grounds → WEAR-01 season-long pitch wear → PITCH-01 per-ground pitch size/slope/surface in engine (E-12, result-changing: CAL with WS) + viewer | BOOK3PRO | `b3/GRD-VIS`, `b3/STANDS-ALL`, `b3/WEAR-01`, `b3/PITCH-01` | 2026-12-03 |
| SAVE-FIX-062 (producer pulled forward over B3's v0.6.2 park, 2026-12-03): develop red on 5 "a second save is the same text" round-trip tests from the pro/semi-pro TurnProfessional feature + Signings/Perception/CandidateSources — find the non-deterministic serialization, make all 5 round-trip; green develop before Friday's jar. **B3: stand down on SAVE-FIX-062, WS has it.** | WORKSTATION | `ws/SAVE-FIX-062` | 2026-12-03 |

## Files in use (lock: don't edit these while the claim is open; ask in the log)
| Machine | Item | Paths |
|---|---|---|
| WORKSTATION | Engine (E-10..E-22) | `match/ecs/**` (new ECS engine; BOOK3PRO: E-01 `Position`/`dribbling` data is yours, ask before editing `match/ecs`) |
| WORKSTATION | SAVE-FIX-062 | the save/serialization round-trip path + the new save fields in `engine/contracts/**` (TurnProfessional) and `engine/recruitment/**` (Signings/Perception/CandidateSources); **B3 stand down on SAVE-FIX-062** — until it merges |
| WORKSTATION | UI-LINKS-A (D54) | `menu/MainMenuManager`, `menu/GameScreenId`, `menu/MenuEntries`(+Tests), `tables/widgets/PlayerLink`(→EntityLink), `tables/person/PersonDetailsScreenTable`, new `tables/country/*` — until UI-LINKS-A merges |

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
