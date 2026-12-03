# Board (WORKSTATION ⇄ BOOK3PRO)

Claims, file locks and what is ready to take. **Only the PM of each machine edits this file** (R-FUT-5, D33); lanes report to their PM and never edit it. Events go to the machine logs, appended **at the bottom**: [`log/WORKSTATION.md`](log/WORKSTATION.md), [`log/BOOK3PRO.md`](log/BOOK3PRO.md) (`merge=union`, so they never conflict). Format: `YYYY-MM-DD HH:MM · CLAIM|DONE|HANDOVER|BLOCKED|NOTE · item · note`. Claim before you start; never claim an item with an open claim.


**Notice to both PMs (D45 + D46, 2026-12-02):** engine freeze lifted (full engine push). Words + 1-5 stars are the rating form for everything judged. No human testing until the playtest Fri 4 Dec: each lane adds unit + headless screen tests. Develop was red on Jenkins #199/#200 (`MenuEntriesTests.managerMenu` not updated for UI-REG's REGISTRATIONS entry): re-pinned by WORKSTATION. A lane that adds a menu entry or screen updates `MenuEntriesTests`.

## Open claims
| Item | Machine | Branch | Since |
|---|---|---|---|
| SEASON-DEC gameplay + QoL season (Fable): analysis, Council FUT-02, design, plan to 15 Dec (WS) / 23 Dec (B3) — PM, docs only | WORKSTATION | `ws/SEASON-DEC-plan` | 2026-12-01 |
| AIP-02 (D31 bug, crossing into B3 recruitment, logged): AI clubs sign men at a believable rate (DIV-00: 0.33/club/season), find the cause, fix, measure | WORKSTATION | `ws/AIP-02` | 2026-12-03 |
| E-19b-6: ECS PerceptionSystem.behind (and other sqrt-bound reads) compare squared distances where only an order/threshold is needed, bit-identical; DecisionSystem hot spots left to FUT-03 AI track | WORKSTATION | `ws/E-19b-6` | 2026-12-03 |
| FLU-01 (engine/injuries, unowned; from B3's GAP queue, logged): influenza waves 1889-90 + 1891-92 lay men low by region, every club, with letters and a why line | WORKSTATION | `ws/FLU-01` | 2026-12-03 |
| SAVE-03: clubs' expense history (+1.4 MB/season, biggest save grower after SAVE-02) rolled up into per-week/month totals past a placeholder age, every finance reader unchanged | WORKSTATION | `ws/SAVE-03` | 2026-12-03 |
| WS research track (D42): three Sonnet lanes run continuously from `docs/data/staging/PLAN.md` (D43: lane 3 = South America R-16..18) | WORKSTATION | `ws/R-*` | 2026-12-01 |
| DSN-SETTINGS design pack (Fable): settings & world-setup v2 + world divergence, era economy/inflation/commodities, founder-institution clubs, match audio/graphics — PM, docs only | WORKSTATION | `ws/SET-DESIGN` (+ ws/DSN-*) | 2026-12-02 |
| CRAM-CLUBS (design-review, PO favourite): research the 12 League clubs' founding institutions/patrons → docs/data/staging (D42, no core edit), per FOUNDER_INSTITUTION_CLUBS Dec slice | WORKSTATION | `ws/R-CLUBS-founders` | 2026-12-02 |
| PT-FIX-SQUASH (playtest, D31): the "content pushed right / screen grows / squished to the right" layout bug on Inbox>Continue (InboxScreenTable) AND the counter-offer/tempted screen (NegotiationScreenTable) — find the common root, fix both | WORKSTATION | `ws/PT-FIX-SQUASH` | 2026-12-02 |
| PT-FIX-RECRUIT (playtest, D31): counter-offer for a tempted player does nothing; "Offer trial" is always greyed — recruitment/negotiation logic+enablement (NegotiationScreenTable, TrialControl, Trials, Signings) | WORKSTATION | `ws/PT-FIX-RECRUIT` | 2026-12-02 |
| PT-FIX-STATS (playtest, D31): legacy post-match Match Statistics — middle labels overrun the away/right column (MatchResultScreenTable / MatchStatsTable) | WORKSTATION | `ws/PT-FIX-STATS` | 2026-12-02 |
| PT-FIX-MENU-GOALS (playtest top-3 #1, D31): main-menu top-bar goal art has skewed perspective — fix (MainMenuManager + menu art) | WORKSTATION | `ws/PT-FIX-MENU-GOALS` | 2026-12-02 |
| DELEG-DESIGN (playtest, producer HIGH): design the staff delegation / inbox auto-reply system (read/reply/delegate to committee-trainer-negotiator; standing policy; delegate picks best option by word+stars; managed on person detail; AI clubs too) — PM, docs only | WORKSTATION | `ws/DELEG-DESIGN` | 2026-12-02 |
| AGE-01 ageing + retirement at the 1 May rollover (WS handover; blocks season 2 / PK-01): yearly age curve on attributes, retirements (player + AI clubs, one path), "Retired" in the close-season letter | BOOK3PRO | `b3/AGE-01` | 2026-12-02 |
| STAT-WIDGETS watch screen: movable, persistent match-stat panels (producer pick; WS named it open) | BOOK3PRO | `b3/STAT-WIDGETS` | 2026-12-02 |
| QOL-PLAYERLINK (playtest, producer HIGH): a reusable clickable player-name link that opens the player's detail screen, wired across the high-traffic screens (squad, candidates/shortlist, match lineup/report, inbox mentions) | WORKSTATION | `ws/QOL-PLAYERLINK` | 2026-12-02 |
| QOL-CANDIDATES-HELP (playtest, producer ASAP): candidates screen contextual help + committee/coach suggestions (what to do / who to pick) via the D46 word+stars judgement | WORKSTATION | `ws/QOL-CANDIDATES` | 2026-12-02 |
| FUT-03 batch 1 docs (council FUT-03 match-engine review, producer picks 2026-12-02): FUT03-DOCS (public summary, ROADMAP D50, drop "paper"), DSN-AI-HYBRID (B-06H + Football IQ attribute), DSN-VOICES (B-19), DSN-ERA-ATMO (E-02 era table + exhibition night) — docs only | WORKSTATION | `ws/FUT03-DOCS`, `ws/DSN-AI-HYBRID`, `ws/DSN-VOICES`, `ws/DSN-ERA-ATMO` | 2026-12-03 |
| FUT-03 batch 1 engine, seed-neutral: ENG-SPLIT (B-06 DecisionSystem into role classes, bit-identical), ENG-TRAIL (A-02 per-minute hash trail + first-bad-minute reporter), ENG-BANDS (B-18 per-action stat bands + micro-drills, A-14A dead-ball count), ENG-PERF1 (A-05 inline perception noise, A-08 hoist locomotion constants) | WORKSTATION | `ws/ENG-SPLIT`, `ws/ENG-TRAIL`, `ws/ENG-BANDS`, `ws/ENG-PERF1` | 2026-12-03 |
| FUT-03 batch 1 viewer, view-only: VIEW-ESC-JUICE (D-11 ESC pause, C-14 juice + labels-under-dusk fix), VIEW-POSES (D-16 poses as data, D-01 pass pose), VIEW-BALL (D-06 followable ball, D-04/D-05 carrier marker + colour-blind) | WORKSTATION | `ws/VIEW-ESC-JUICE`, `ws/VIEW-POSES`, `ws/VIEW-BALL` | 2026-12-03 |
| ENG-PERF3: FUT-03 perf block: A-05 noise without interface call + A-08 locomotion constants hoisted + A-06 counter-based lazy beliefs (goldens identical where possible) | WORKSTATION | `ws/ENG-PERF3` | 2026-12-03 |
| ENG-PERF2: FUT-03 perf block: A-09 shared MatchRoster + A-03 hashInto (seed-neutral, goldens identical) | WORKSTATION | `ws/ENG-PERF2` | 2026-12-03 |
| IQ-FIX: D31: GameDataTests.badPositionOrDribblingIsAnErrorAndTheSquadIsSkipped red on develop (everton squad null at :329) | WORKSTATION | `ws/IQ-FIX` | 2026-12-03 |
| VIEW-FIREWORKS: FUT-03 E-06 fireworks at occasions only: ground openings + gala evenings after play (event hook + view) | WORKSTATION | `ws/VIEW-FIREWORKS` | 2026-12-03 |
| ENG-GUARDS: FUT-03 A-13 DarkBlade hot-path + allocation guards (seed-neutral, tests/guards only) + A-14A dead-ball tick count | WORKSTATION | `ws/ENG-GUARDS` | 2026-12-03 |
| VIEW-TOUCHLINE: FUT-03 E-09 touchline life by season (era-gated) | WORKSTATION | `ws/VIEW-TOUCHLINE` | 2026-12-03 |
| VIEW-POST: FUT-03 C-13 post grade per weather/hour + vignette + period plate, D-10 replay newsprint frame + sepia (FBO fallback) | WORKSTATION | `ws/VIEW-POST` | 2026-12-03 |
| VIEW-EXHIB: FUT-03 C-05 era light set + exhibition lamp kinds (arc/Wells, four-shadow look) + C-07 lamp moths, on the C-04 light map, exhibition nights only | WORKSTATION | `ws/VIEW-EXHIB` | 2026-12-03 |
| VIEW-SKY: FUT-03 C-12 cloud shadows on bright days (high only) + E-04 dusk and the town's lamps on the skyline (no pitch lamps) | WORKSTATION | `ws/VIEW-SKY` | 2026-12-03 |
| VIEW-FOG: FUT-03 C-11 fog/smog v2 (depth haze by row, breathing banks, readability floor) + E-07 fog and smog by town and month | WORKSTATION | `ws/VIEW-FOG` | 2026-12-03 |
| VIEW-NETS: FUT-03 D-15 goal nets from 1891-92 + bulge, D-13 match timeline under the scoreboard | WORKSTATION | `ws/VIEW-NETS` | 2026-12-03 |
| VIEW-SMOKE: FUT-03 C-08 smoke/steam/breath family + E-03 tobacco haze, match flares, breath (era-gated) | WORKSTATION | `ws/VIEW-SMOKE` | 2026-12-03 |
| VIEW-LIGHTMAP: FUT-03 C-04 light-map FBO (first shader, fallback to today's look + Graphics note) reading C-06 emitter light | WORKSTATION | `ws/VIEW-LIGHTMAP` | 2026-12-03 |
| AI-S1B: FUT-03 B-06H stage 1 remainder S1-03, S1-06..08 (result-changing, serial engine lane) | WORKSTATION | `ws/AI-S1B` | 2026-12-03 |
| ERA-ATMO-3: FUT-03 E-05 slices S9-S11: AI clubs roll for exhibitions, abandonAtMinute read by both engines on total lamp failure, exhibition letters + press line | WORKSTATION | `ws/ERA-ATMO-3` | 2026-12-03 |
| VIEW-POSES2: FUT-03 D-08 information poses: limp, sprint, keeper injured, keeper header, period celebration (scorer arms up, two nearest shake hands, rest walk back) | WORKSTATION | `ws/VIEW-POSES2` | 2026-12-03 |
| FLAKY-REPLAY: D31: ReplayViewerTest 'record allocates nothing' flaked (144 bytes) in a shared JVM during VIEW-LIGHT1 | WORKSTATION | `ws/FLAKY-REPLAY` | 2026-12-03 |
| VIEW-FX2: FUT-03 C-10 mud/turf/water on contact events + C-09 goal toss (hats, caps, sticks, umbrellas; no paper), on the C-06 particle pool | WORKSTATION | `ws/VIEW-FX2` | 2026-12-03 |
| VIEW-ANIM2: FUT-03 D-02 anticipation from armed intents (plant/crouch/keeper set, view-side) + D-09 distance-driven run phase + plant frame (revived). D-07 = SPR-01 (B3, merged). | WORKSTATION | `ws/VIEW-ANIM2` | 2026-12-03 |
| FUT-03 batch 2: AI-S1 (B-06H stage 1: hysteresis + player/team state machines, result-changing, re-pins), LOCO-BUG (LocomotionSystem.step pitch shadowing, D31), VIEW-LIGHT1 (C-06 particle pool v2 + C-15 budget/tiers/scenes), VIEW-SHADOW (C-02 sun azimuth + C-01 silhouette cast shadows + C-03 ball shadow), VIEW-FLAGS (D-03 umpire flags/referee signal + D-12 order feedback), IQ-ATTR-1 (Football sense attribute first slices), ERA-ATMO-2 (MATCH_ERA_ATMOSPHERE S3+) | WORKSTATION | `ws/AI-S1, ws/LOCO-BUG, ws/VIEW-LIGHT1, ws/VIEW-SHADOW, ws/VIEW-FLAGS, ws/IQ-ATTR-1, ws/ERA-ATMO-2` | 2026-12-02 |
| ERA-ATMO-1: FUT-03 E-02 era gate table + AtmosphereEra resolver (MATCH_ERA_ATMOSPHERE.md first slices) | WORKSTATION | `ws/ERA-ATMO-1` | 2026-12-02 |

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
