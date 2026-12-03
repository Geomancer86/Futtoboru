# Board (WORKSTATION ⇄ BOOK3PRO)

Claims, file locks and what is ready to take. **Only the PM of each machine edits this file** (R-FUT-5, D33); lanes report to their PM and never edit it. Events go to the machine logs, appended **at the bottom**: [`log/WORKSTATION.md`](log/WORKSTATION.md), [`log/BOOK3PRO.md`](log/BOOK3PRO.md) (`merge=union`, so they never conflict). Format: `YYYY-MM-DD HH:MM · CLAIM|DONE|HANDOVER|BLOCKED|NOTE · item · note`. Claim before you start; never claim an item with an open claim.


**Notice to both PMs (D45 + D46, 2026-12-02):** engine freeze lifted (full engine push). Words + 1-5 stars are the rating form for everything judged. No human testing until the playtest Fri 4 Dec: each lane adds unit + headless screen tests. Develop was red on Jenkins #199/#200 (`MenuEntriesTests.managerMenu` not updated for UI-REG's REGISTRATIONS entry): re-pinned by WORKSTATION. A lane that adds a menu entry or screen updates `MenuEntriesTests`.

## Open claims
| Item | Machine | Branch | Since |
|---|---|---|---|
| SEASON-DEC gameplay + QoL season (Fable): analysis, Council FUT-02, design, plan to 15 Dec (WS) / 23 Dec (B3) — PM, docs only | WORKSTATION | `ws/SEASON-DEC-plan` | 2026-12-01 |
| WS fix: FIX-RED7 develop red since #267/#279/#280: CommitteeFromDayOneTests (voted_down vs sent_band), RuntimeIdsTests (PlayerContract with a data-range id), ReplyLineTests + RetainedListScreenLayoutTest (24 vs 23) | WORKSTATION | `ws/FIX-RED7` | 2026-12-03 |
| WS next (start after FIX-RED7/8 merge): EV-POST woodwork + near misses as events (feed, report, crowd roar); CROWD-MOMENTS goal hats/surge, full-time drift, cup-climax invasion (view-only); LIGHT-01 winter dusk (view-only); OPP-WATCH our watcher's line on the opposition card (new engine/matchday) | WORKSTATION | `ws/EV-POST`, `ws/CROWD-MOMENTS`, `ws/LIGHT-01`, `ws/OPP-WATCH` | 2026-12-03 |
| WS docs: DOC-STALE design docs that still list built work as open (MATCH_DAY, MATCH_CROWD_POLISH, MATCH_VIEWER_PLAN, UI_AUDIT, MATCH_ENGINE_ECS) | WORKSTATION | `ws/DOC-STALE` | 2026-12-03 |
| WS research track (D42): three Sonnet lanes run continuously from `docs/data/staging/PLAN.md` (D43: lane 3 = South America R-16..18) | WORKSTATION | `ws/R-*` | 2026-12-01 |
| DSN-SETTINGS design pack (Fable): settings & world-setup v2 + world divergence, era economy/inflation/commodities, founder-institution clubs, match audio/graphics — PM, docs only | WORKSTATION | `ws/SET-DESIGN` (+ ws/DSN-*) | 2026-12-02 |
| CRAM-CLUBS (design-review, PO favourite): research the 12 League clubs' founding institutions/patrons → docs/data/staging (D42, no core edit), per FOUNDER_INSTITUTION_CLUBS Dec slice | WORKSTATION | `ws/R-CLUBS-founders` | 2026-12-02 |
| CRAM-ACC: Accessibility settings tab (text size, high-contrast, colour-blind-safe star colours) for the Fri 4 Dec playtest, per SETTINGS_V2 §4 | WORKSTATION | `ws/CRAM-ACC` | 2026-12-02 |
| CRAM-MATCH-UI: Match settings tab + expose the ECS graphics-quality switches in-game + fix G-1 (GraphicsQuality.adoptRenderer no caller), per MATCH_AUDIO_GRAPHICS MP-01/02 | WORKSTATION | `ws/CRAM-MATCH-UI` | 2026-12-02 |
| CRAM-WORLD: read-only "World" settings mirror (season, match engine, seed + any world options) + badge non-default/World choices on the New Career summary & save header, serving the "why" lines, per SETTINGS_V2 §3-4 | WORKSTATION | `ws/CRAM-WORLD` | 2026-12-02 |
| CRAM-FIGURES: upgrade Show-figures to the D46 3-way dial (words / words+stars / figures; default words+stars) wired to the rating surfaces (PerceptionStars/StarRating), per SETTINGS_V2 §4-5 | WORKSTATION | `ws/CRAM-FIGURES` | 2026-12-02 |
| CRAM-MONEY (producer: ship now): £sd money display format (Period default £sd; Settings row + GameFormat); internal money value unchanged so EconomySeasonTests stay green, per ERA_ECONOMY_MONEY | WORKSTATION | `ws/CRAM-MONEY` | 2026-12-02 |
| CRAM-INFLATION (producer: ship now, defaults A): inflation World option Off/Reduced/Historical (default Historical, ~1-3%/yr) + small annual finance drift; keep/repin EconomySeasonTests, per ERA_ECONOMY_MONEY | WORKSTATION | `ws/CRAM-INFLATION` | 2026-12-02 |
| CRAM-AUDIO-TEST (producer-designed): in-game Sound test panel in the Match settings tab — a small match-engine-styled window that plays candidate samples + the matching sprite animation, for auditioning; NO match-wide audio until approved, per MATCH_AUDIO_GRAPHICS | WORKSTATION | `ws/CRAM-AUDIO-TEST` | 2026-12-02 |
| CRAM-POLISH: three loose ends — inflation drift on wages/rent/gates (keep EconomySeasonTests green), £sd salary input parsing, FIGURES mode = number not stars | WORKSTATION | `ws/CRAM-POLISH` | 2026-12-02 |
| PT-FIX-SQUASH (playtest, D31): the "content pushed right / screen grows / squished to the right" layout bug on Inbox>Continue (InboxScreenTable) AND the counter-offer/tempted screen (NegotiationScreenTable) — find the common root, fix both | WORKSTATION | `ws/PT-FIX-SQUASH` | 2026-12-02 |
| PT-FIX-RECRUIT (playtest, D31): counter-offer for a tempted player does nothing; "Offer trial" is always greyed — recruitment/negotiation logic+enablement (NegotiationScreenTable, TrialControl, Trials, Signings) | WORKSTATION | `ws/PT-FIX-RECRUIT` | 2026-12-02 |
| PT-FIX-STATS (playtest, D31): legacy post-match Match Statistics — middle labels overrun the away/right column (MatchResultScreenTable / MatchStatsTable) | WORKSTATION | `ws/PT-FIX-STATS` | 2026-12-02 |
| PT-FIX-MENU-GOALS (playtest top-3 #1, D31): main-menu top-bar goal art has skewed perspective — fix (MainMenuManager + menu art) | WORKSTATION | `ws/PT-FIX-MENU-GOALS` | 2026-12-02 |
| DELEG-DESIGN (playtest, producer HIGH): design the staff delegation / inbox auto-reply system (read/reply/delegate to committee-trainer-negotiator; standing policy; delegate picks best option by word+stars; managed on person detail; AI clubs too) — PM, docs only | WORKSTATION | `ws/DELEG-DESIGN` | 2026-12-02 |
| DELEG-01 (producer HIGH): build the INBOX_DELEGATION December slice — Recruitment + Friendly categories, InboxDelegate.choose chooser (word+stars), on-letter "Hand to…" + standing policy, answered-thread stamp, Responsibilities card on person page; additive, no save bump; player path only | WORKSTATION | `ws/DELEG-01` | 2026-12-02 |
| AGE-01 ageing + retirement at the 1 May rollover (WS handover; blocks season 2 / PK-01): yearly age curve on attributes, retirements (player + AI clubs, one path), "Retired" in the close-season letter | BOOK3PRO | `b3/AGE-01` | 2026-12-02 |
| STAT-WIDGETS watch screen: movable, persistent match-stat panels (producer pick; WS named it open) | BOOK3PRO | `b3/STAT-WIDGETS` | 2026-12-02 |
| B3 engine/graphics queue (chained, one lane): E-21j-FIX replay facing → ANIM-01 player animation set from ECS actions → E-21m delete old engine (Box2D, gdx-ai) → E-21h pitch wear | BOOK3PRO | `b3/E-21j-FIX`, `b3/ANIM-01`, `b3/E-21m`, `b3/E-21h` | 2026-12-03 |
| QOL-PLAYERLINK (playtest, producer HIGH): a reusable clickable player-name link that opens the player's detail screen, wired across the high-traffic screens (squad, candidates/shortlist, match lineup/report, inbox mentions) | WORKSTATION | `ws/QOL-PLAYERLINK` | 2026-12-02 |
| QOL-CANDIDATES-HELP (playtest, producer ASAP): candidates screen contextual help + committee/coach suggestions (what to do / who to pick) via the D46 word+stars judgement | WORKSTATION | `ws/QOL-CANDIDATES` | 2026-12-02 |
| E-21m delete MatchEngineScreen, the debug screen, Box2D and gdx-ai dependencies (standalone, WS route offer) | BOOK3PRO | `b3/E-21m` | 2026-12-02 |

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
