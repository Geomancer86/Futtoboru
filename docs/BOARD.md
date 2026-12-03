# Board (WORKSTATION ⇄ BOOK3PRO)

Claims, file locks and what is ready to take. **Only the PM of each machine edits this file** (R-FUT-5, D33); lanes report to their PM and never edit it. Events go to the machine logs, appended **at the bottom**: [`log/WORKSTATION.md`](log/WORKSTATION.md), [`log/BOOK3PRO.md`](log/BOOK3PRO.md) (`merge=union`, so they never conflict). Format: `YYYY-MM-DD HH:MM · CLAIM|DONE|HANDOVER|BLOCKED|NOTE · item · note`. Claim before you start; never claim an item with an open claim.


**Notice to both PMs (D45 + D46, 2026-12-02):** engine freeze lifted (full engine push). Words + 1-5 stars are the rating form for everything judged. No human testing until the playtest Fri 4 Dec: each lane adds unit + headless screen tests. Develop was red on Jenkins #199/#200 (`MenuEntriesTests.managerMenu` not updated for UI-REG's REGISTRATIONS entry): re-pinned by WORKSTATION. A lane that adds a menu entry or screen updates `MenuEntriesTests`.

## Open claims
| Item | Machine | Branch | Since |
|---|---|---|---|
| SEASON-DEC gameplay + QoL season (Fable): analysis, Council FUT-02, design, plan to 15 Dec (WS) / 23 Dec (B3) — PM, docs only | WORKSTATION | `ws/SEASON-DEC-plan` | 2026-12-01 |
| MED-01: treatment choices for a hurt man (trainer's sponge / bone-setter / rest: cost, weeks, risk in words + stars), AI clubs same; no committee vote (B3 committee) | WORKSTATION | `ws/MED-01` | 2026-12-03 |
| FIN-OD: overdraft with Bank Rate (club in debt pays interest following Bank Rate, Baring crisis 1890; letters + why line; AI clubs same), ERA_ECONOMY_MONEY §7 (a) | WORKSTATION | `ws/FIN-OD` | 2026-12-03 |
| JOB-02 (crossing in engine/jobs, logged): AI secretaries apply for and move to better posts, leaving vacancies clubs fill | WORKSTATION | `ws/JOB-02` | 2026-12-03 |
| WS research track (D42): three Sonnet lanes run continuously from `docs/data/staging/PLAN.md` (D43: lane 3 = South America R-16..18) | WORKSTATION | `ws/R-*` | 2026-12-01 |
| DSN-SETTINGS design pack (Fable): settings & world-setup v2 + world divergence, era economy/inflation/commodities, founder-institution clubs, match audio/graphics — PM, docs only | WORKSTATION | `ws/SET-DESIGN` (+ ws/DSN-*) | 2026-12-02 |
| CRAM-CLUBS (design-review, PO favourite): research the 12 League clubs' founding institutions/patrons → docs/data/staging (D42, no core edit), per FOUNDER_INSTITUTION_CLUBS Dec slice | WORKSTATION | `ws/R-CLUBS-founders` | 2026-12-02 |
| PT-FIX-SQUASH (playtest, D31): the "content pushed right / screen grows / squished to the right" layout bug on Inbox>Continue (InboxScreenTable) AND the counter-offer/tempted screen (NegotiationScreenTable) — find the common root, fix both | WORKSTATION | `ws/PT-FIX-SQUASH` | 2026-12-02 |
| PT-FIX-RECRUIT (playtest, D31): counter-offer for a tempted player does nothing; "Offer trial" is always greyed — recruitment/negotiation logic+enablement (NegotiationScreenTable, TrialControl, Trials, Signings) | WORKSTATION | `ws/PT-FIX-RECRUIT` | 2026-12-02 |
| PT-FIX-STATS (playtest, D31): legacy post-match Match Statistics — middle labels overrun the away/right column (MatchResultScreenTable / MatchStatsTable) | WORKSTATION | `ws/PT-FIX-STATS` | 2026-12-02 |
| PT-FIX-MENU-GOALS (playtest top-3 #1, D31): main-menu top-bar goal art has skewed perspective — fix (MainMenuManager + menu art) | WORKSTATION | `ws/PT-FIX-MENU-GOALS` | 2026-12-02 |
| DELEG-DESIGN (playtest, producer HIGH): design the staff delegation / inbox auto-reply system (read/reply/delegate to committee-trainer-negotiator; standing policy; delegate picks best option by word+stars; managed on person detail; AI clubs too) — PM, docs only | WORKSTATION | `ws/DELEG-DESIGN` | 2026-12-02 |
| VAL-03 validator rules + a --pack-ready report per season (squad sizes, sources, calendar, members, reference vs play) for PACK-89..92 (GAP-1.0b card 2) | BOOK3PRO | 3/VAL-03 | 2026-12-03 |
| FIX-APPLICANTS plausible League applicants and winners: amateur old-boys/southern clubs dont apply, standing weighs gates/ground; folds in LG-1892h (career bot 1888-1893) and keeps the Alliance able to carry on (D31) | BOOK3PRO | 3/FIX-APPLICANTS | 2026-12-03 |
| LG-1892h seeded PlayerBot career 1888 → May 1893 with the 1892 era stubbed (two ballots, two divisions, test matches, the Alliance): invariants (one league per club, sizes ≤ rule, INV-01), determinism; @Tag slow (LEAGUE_1892.md) | BOOK3PRO | `b3/LG-1892h` | 2026-12-03 |
| FOLD-92 fold the incoming research folders (ALL-00, ALL-1892, RS-90, RS-90b, RS-91, RS-92) into the staging pack proper, resolving conflicts, so PACK-89..92 start from one place (GAP-1.0b card 1); staging only | BOOK3PRO | 3/FOLD-92 | 2026-12-03 |
| B3 engine/graphics (producer: more viewer life): ANIM-06 keeper punt/drop-kick + goal kick + throw-in run-up → ANIM-07 shoulder-charge impact (both men stagger/brace; limp, sprint, ball bounce squash already done by WS VIEW-POSES2/VIEW-BALL) — view-only | BOOK3PRO | `b3/ANIM-06`, `b3/ANIM-07` | 2026-12-03 |
| QOL-PLAYERLINK (playtest, producer HIGH): a reusable clickable player-name link that opens the player's detail screen, wired across the high-traffic screens (squad, candidates/shortlist, match lineup/report, inbox mentions) | WORKSTATION | `ws/QOL-PLAYERLINK` | 2026-12-02 |
| QOL-CANDIDATES-HELP (playtest, producer ASAP): candidates screen contextual help + committee/coach suggestions (what to do / who to pick) via the D46 word+stars judgement | WORKSTATION | `ws/QOL-CANDIDATES` | 2026-12-02 |
| ENG-SHOT: FUT-03 wave 'Shot and save' (result-changing, serial): B-01 keeper dives, B-02 shot placement/power/lane, A-11 contact solver iterations (producer: add now) | WORKSTATION | `ws/ENG-SHOT` | 2026-12-03 |
| CAL-SHOT: FUT-03 CAL pass for waves AI stage 1 + Shot and save (ecs-0.25): bring goals/game, H/D/A, stronger-side, 0-0s back into bands via data knobs | WORKSTATION | `ws/CAL-SHOT` | 2026-12-03 |
| VIEW-DIVE: FUT-03 view: keeper dive + parry poses for B-01 (view-only, placeholders) | WORKSTATION | `ws/VIEW-DIVE` | 2026-12-03 |
| IQ-ATTR-2: FUT-03 Football IQ slices IQ-04..06 (recruitment perception, player screen, growth/drift/judges) - no match/ecs | WORKSTATION | `ws/IQ-ATTR-2` | 2026-12-03 |
| STARS-FIX: D31: D46RecruitmentStarsTest.theCommitteeScreenShowsTheSupportersStarsAndFitsInEveryMode red on develop | WORKSTATION | `ws/STARS-FIX` | 2026-12-03 |
| ENG-MEN1: FUT-03 wave 'Between men' part 1 (result-changing, serial): B-03 pass safety race + weight, B-05 close control, B-04 tackle + B-16 trips/pushes/handball | WORKSTATION | `ws/ENG-MEN1` | 2026-12-03 |
| CAL-MEN1: FUT-03 CAL pass for Between men part 1 (ecs-0.27): fouls 82->band, passes, H/D/A back in band via data knobs | WORKSTATION | `ws/CAL-MEN1` | 2026-12-03 |
| ENG-MEN2: FUT-03 wave 'Between men' part 2 (result-changing, serial): B-07 steering layer, B-14 wire the 21 unread ratings + real condition (D-T3), A-07 one shared ball ranking per side | WORKSTATION | `ws/ENG-MEN2` | 2026-12-03 |
| CAL-MEN2: FUT-03 CAL pass for Between men part 2 (ecs-0.29): goals histogram/blowouts, H/D/A, passes back in band; contract green | WORKSTATION | `ws/CAL-MEN2` | 2026-12-03 |
| VIEW-DRAWCALLS: D31: ViewerBenchmarkTest.drawCallsStayUnderTheCeiling red on develop (ActorPass 52 vs ceiling 43) | WORKSTATION | `ws/VIEW-DRAWCALLS` | 2026-12-03 |
| AI-S2: FUT-03 B-06H stage 2 (wave 'Team and era', serial): behaviour trees from JSON for set pieces (B-13), 1888 keeper (B-12), throw-ins, kick-off | WORKSTATION | `ws/AI-S2` | 2026-12-03 |
| AI-S3: FUT-03 B-06H stage 3 (wave 'Team and era', serial): GOAP short plans for the 3-4 men near the ball + B-09, scaled by Football IQ (depth 0/2/3, options seen 2/4/all) | WORKSTATION | `ws/AI-S3` | 2026-12-03 |
| ENG-TEAM1: FUT-03 wave 'Team and era' part 1 (result-changing, serial): B-08 unit defending (full), B-09 support spots + S3-07, B-10 crosses/goalmouth, B-11 heading era-weighted | WORKSTATION | `ws/ENG-TEAM1` | 2026-12-03 |
| ENG-TEAM2: FUT-03 wave 'Team and era' part 2 (result-changing, serial): B-15 knowledge model (noise now), B-17 tactics vocabulary + AI captain, A-10 wind then pitch patches | WORKSTATION | `ws/ENG-TEAM2` | 2026-12-03 |
| ENG-VOICES: FUT-03 B-19 Voices on the pitch (result-changing, serial): shouts, captain relay, appeals, crowd-noise field, home-umpire bias to 1891-92, bench orders era-gated | WORKSTATION | `ws/ENG-VOICES` | 2026-12-03 |
| VIEW-PATCHES: FUT-03 A-10 view: draw PatchPitch mud/firm cells, viewer mud seeded from the ground (view-only) | WORKSTATION | `ws/VIEW-PATCHES` | 2026-12-03 |
| CAL-C: FUT-03 CAL pass for wave 'Team and era' (ecs-0.35): AI-S2 BTs, AI-S3 GOAP+IQ, ENG-TEAM1/2, VOICES - contract green, shout volume to design | WORKSTATION | `ws/CAL-C` | 2026-12-03 |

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
