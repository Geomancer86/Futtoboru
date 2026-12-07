# Board (WORKSTATION ⇄ BOOK3PRO)

Claims, file locks and what is ready to take. **Only the PM of each machine edits this file** (R-FUT-5, D33); lanes report to their PM and never edit it. Events go to the machine logs, appended **at the bottom**: [`log/WORKSTATION.md`](log/WORKSTATION.md), [`log/BOOK3PRO.md`](log/BOOK3PRO.md) (`merge=union`, so they never conflict). Format: `YYYY-MM-DD HH:MM · CLAIM|DONE|HANDOVER|BLOCKED|NOTE · item · note`. Claim before you start; never claim an item with an open claim.

**D70 (producer, 5 Dec): scale lanes down when the Jenkins queue fills; no standalone test/soak/calibration cards; visible QoL, features, UI/UX, seasons, countries, clubs, rules first. Windows Soak is manual only.**

**Notice to both PMs (2026-12-05 evening, WS PM): D69 — there is no feature freeze** (producer: "We do not have a feature freeze, we need to keep pushing new features, QoL and content"). The D57 freezes (12/20 Dec) and the 9 Dec lever wait are void, so keep pulling feature, QoL and content cards every day. Tags ship whatever develop holds (D68). Season 3 (1890-91) and Season 2.5 are merged; Season 4 (1891-92) is half done. New Game has eight start seasons at L2 (1888-89, 1889-90, 1892-93, 1893-94, 1898-99, 1905-06, 1919-20, 1925-26). A lane that adds a menu entry or screen updates `MenuEntriesTests`; a lane that adds a start season re-pins the start-season lists and `NewCareerScreenLayoutTest`.

## Open claims
| Item | Machine | Branch | Since |
|---|---|---|---|
| RG-14 (P5 youth: Boy record + save list + Door 14-16, on Q-P5 defaults) (research PM slot) | WORKSTATION | `ws/RG-14` | 2026-12-07 |
| ARG-PLAY-8 (ARG-PRE: Argentina pre-league beginnings start, D71) (research PM slot) | WORKSTATION | `ws/ARG-PLAY-8` | 2026-12-07 |
| RG-11 / RG-12 / RG-13 (regen lane, D75) (research PM slots) | WORKSTATION | `ws/RG-11`, `ws/RG-12`, `ws/RG-13` | 2026-12-07 |
| FOLD65 (research fold RP-17d/e, 07c, 13/13b, 40, DATES-c2/c3 + REBUILD65b chairmen) (research PM slot) | WORKSTATION | `ws/FOLD65` | 2026-12-07 |
| RG-7b (press hype control + LEAGUE_DETAIL squads rule) / RG-9 / RG-10 (regen lane) (research PM slots) | WORKSTATION | `ws/RG-7b`, `ws/RG-9`, `ws/RG-10` | 2026-12-07 |
| FIX-PLAYERPAGE-960 (player page overflows at 960x540, root fix in shared widgets, D31) (research PM slot) | WORKSTATION | `ws/FIX-PLAYERPAGE-960` | 2026-12-07 |
| RG-5 / RG-6 / RG-7 / RG-8 (regen lane, D75) (research PM slots) | WORKSTATION | `ws/RG-5`, `ws/RG-6`, `ws/RG-7`, `ws/RG-8` | 2026-12-07 |
| RG-4 (regen profile extraction, D75 standing regen lane; research slot reassigned while 1965 research sits at the Wikipedia ceiling) (research PM slot) | WORKSTATION | `ws/RG-4` | 2026-12-07 |
| FIX-CARRYOVER (develop red: CarryOverFlowTest 1889 carry-on 'only the save's men', D31, Opus) (research PM slot) | WORKSTATION | `ws/FIX-CARRYOVER` | 2026-12-07 |
| FIX-SETTINGS-960 (Settings 8 px sideways scroll at 960x540, root fix) (research PM slot) | WORKSTATION | `ws/FIX-SETTINGS-960` | 2026-12-07 |
| TAC65-12 (CAL-65 advisory report) / PEN-WHISTLE (penalty award whistle, ECS) (research PM slots) | WORKSTATION | `ws/TAC65-12`, `ws/PEN-WHISTLE` | 2026-12-07 |
| FIX-BUILD-ATOMIC (build_start_pack builds into temp, swaps on success) / REBUILD65 (season-1965-66 from current staging) (research PM slots); SND-07 (crowd playback, WS) | WORKSTATION | `ws/FIX-BUILD-ATOMIC`, `ws/REBUILD65`, `ws/SND-07` | 2026-12-07 |
| SND-05 (match sound wiring in MatchWatchView, on SND-09/10/06/04b) | WORKSTATION | `ws/SND-05` | 2026-12-07 |
| LC65-SF (League Cup semi-final legs on separate days) / CONT-SRC (UEFA 1965 subs rule + Fairs/Mitropa organisers, sourced) (research PM slots) | WORKSTATION | `ws/LC65-SF`, `ws/CONT-SRC` | 2026-12-07 |
| SND-11 (instant-result ticker sounds, on SND-08/06/10) | WORKSTATION | `ws/SND-11` | 2026-12-07 |
| SND-04b (whistle/event cues + replay ring, Opus, on SND-04a) | WORKSTATION | `ws/SND-04b` | 2026-12-07 |
| SND-09 (crowd SFX, research PM slot, on SND-08) / SND-06 (crowd sound model, WS lane, on SND-03) | WORKSTATION | `ws/SND-09`, `ws/SND-06` | 2026-12-07 |
| GATE65-01 (1965 gate income: receipts, away share, levy, m$n; AI too) (research PM slot) | WORKSTATION | `ws/GATE65-01` | 2026-12-07 |
| SND-03 (audio manifests + checks) / SND-04a (ECS ball cue tap, Opus) / SND-10 (volume settings) (WS lanes); SND-08 (ball + whistle SFX, research PM slot) | WORKSTATION | `ws/SND-03`, `ws/SND-04a`, `ws/SND-10`, `ws/SND-08` | 2026-12-07 |
| ARG65-02b (RP-09b/09c Argentine stars into the 1965 squads) / ARG65-07b (2 new Primera D affiliates + 1966 calendar) (research PM lanes) | WORKSTATION | `ws/ARG65-02b`, `ws/ARG65-07b` | 2026-12-07 |
| PACK-96 / PACK-97 / C2-18c / C2-18d / W65-13 (research PM lanes) | WORKSTATION | `ws/PACK-96`, `ws/PACK-97`, `ws/C2-18c`, `ws/C2-18d`, `ws/W65-13` | 2026-12-06 |
| PACK-94: season-1894-95 pack at L1 from staged RES-PACK-A (referee era event, Southern League AI-run, Test matches); lane from the research PM's freed slot | WORKSTATION | `ws/PACK-94` | 2026-12-06 |
| SEASON-2.5 plan (WS PM, 5 Dec): fixes-only patch `v0.6.2` on 15 Dec, then Season 3 pack 1890-91; proposal in futtoboru-private `season-2-5/ROADMAP_PROPOSAL.md` (recommended options taken) | WORKSTATION | (PM, docs) | 2026-12-05 |
| Research track (D42/D61): research PM folds R-lanes into `research` | WORKSTATION | `research` | 2026-12-01 |
| 1965 start track (D76, plan `docs/design/START_1965.md`; WS 1965 PM session): START65-01..06, TAC65-01..05/08/09, ARG65-01..04, CONT-01/04/05, RG-1a/1b in flight, then the rest of START65/TAC65/ARG65 + RG-2/3a/3b. B3 takes none of these cards (claims recorded late by WS PM, 6 Dec) | WORKSTATION | `ws/START65-*`, `ws/TAC65-*`, `ws/ARG65-*`, `ws/CONT-0*`, `ws/RG-1*` | 2026-12-06 |
| POL-04 (bug, B3 next v2 #4): dfb-1950 body becomes germany after 1990 (dated successor via aliases), no 1965 change | BOOK3PRO | `b3/POL-04` | 2026-12-07 |
| FIX-REDDEV (D31): develop red: SeasonWindowGuardTest (DetailMaterialiser:544 English contract window) + TurnProfessionalTests x2 (a second save differs) | BOOK3PRO | `b3/FIX-REDDEV` | 2026-12-07 |
| POL-05 (QoL, B3 next v2 #5): transfer deadline and windows on the calendar strip and Fixtures, with a why line | BOOK3PRO | `b3/POL-05` | 2026-12-07 |

## B3 next (BOOK3PRO's own queue; producer: B3 pulls without waiting; claim in the table above first)
**Producer 6 Dec: B3 runs a polish round like the Season 2.5 patch (fixes, QoL, features, UI/UX) and fleshes out the ECS
engine and the match graphics; WS runs the 1965 start (START_1965.md).** WS never takes a card from this list; whoever
merges a card deletes its row (CLAUDE.md "Before you start"). Old rows ECO-16, CONT-01+03, TRF-14/15/17/18, W65-14,
MGR-12, C2-15 were already merged by WS (`b3/ECO-16` duplicates `ws/ECO-16`: drop it). Sources: the 1965 review gaps
(open bugs, QoL, UI/UX per area) and MATCH_VIEWER_PLAN / MATCH_ERA_ATMOSPHERE. Numbers are `placeholder` (D30); every
screen card adds a headless layout test (D46). B3 cuts more POL/VIEW/ENG cards from what it finds and adds them here.
| # | Card | Goal | Model | Needs / source |
|---|---|---|---|---|
| 6 | POL-06 (QoL) | "Laws of this season" page (Club/Info menu, any era): rules in force from `EraRules`/`PostwarRules` in words, mid-season changes dated; START65-13's letter links to it later | Sonnet | review §1 |
| 7 | POL-07 (UI) | money: converted sum inline (ours, theirs in small type) where hover is the only way today: market, offers, books | Sonnet | review §3-4 |
| 8 | POL-08 (QoL) | Abroad list: "will not sell" up front (word + why) and a "willing only" filter, so the list stops being refusals | Sonnet | review §3; TRF-11 |
| 9 | POL-09 (QoL) | pools/TV distribution forecast line on Finances before season end (last year's figure, `placeholder`) | Sonnet | review §4; ECO-12/13 |
| 10 | POL-10 (UI) | staff overview screen for a multi-post club: posts, holders, effects in words + stars, vacancies | Sonnet | review §8; MGR posts |
| 11 | POL-11 (UI) | two-leg ties: aggregate in preview, result and cup page; penalties lot / extra time shown as such | Sonnet | review §5; C2 sections |
| 12 | VIEW-NIGHT | floodlit evening matches in the viewer: pylons from the ground's floodlight flag (1956+), light pools, night sky; dusk grade by clock and date (E-21i rest) | Sonnet | MATCH_VIEWER_PLAN E-21i; ECO-14 |
| 13 | VIEW-65 | the 1950s-60s look by date: white ball (era rule), shirt numbers, kits and terraces by era; screenshot scenes re-pinned (E-21l) | Sonnet | MATCH_ERA_ATMOSPHERE; ER65 |
| 14 | ENG-PITCH65 | ECS pitch and nets read the scoped laws for every competition (ER65-01b covered League/FA Cup/Scottish only) | Sonnet | review §1 |
| 15 | TS-01 | trial day offers drills or a practice game (our men + trialist, small sides); AI picks by position | Sonnet | RECRUITMENT_AND_TRIALS §5.4b |
| 16 | TS-02a/b | a: August First XI v Reserves trial match, up to 4 trialists, AI too (Opus); b: 1889+ gate (~£19, placeholder) + paper line per trialist (Sonnet) | Opus/Sonnet | TS-01; §5.4b |
| 17 | TS-03 | trial scenes on the ground's own pitch, weather and turf; hired field plain | Sonnet | PITCH-01b; §5.4b |

## Ready to take (2026-12-05 evening, WS PM; either machine, claim above first; D69: no freeze)
**1965 era (D72/D73), in dependency order; WS pulls 4 at a time, B3 may claim any card whose deps are merged:**
| Card | What | Model | Needs / source |
|---|---|---|---|
| RP queue (research PM) | RESEARCH_PLAN_1965 RP cards on 2 of the 5 research lanes (D73 Q4), strength inputs first: 1965-66 England/Scotland/Argentina clubs, squads, results; gameplay > research, generated fill allowed | research | RESEARCH_PLAN_1965 |

**Regens with the 1965 start (D75 amended, REGENS.md §11):** RG-1a/1b, RG-2, RG-3a/3b ride the WS 1965 track (claim above; RG-1a/1b in flight). After them, one standing regen lane works RG-4 → RG-13 → P5 in order (either machine, claim first).

**Fix first (red):**
| Card | What | Model | Needs / source |
|---|---|---|---|

**Content: the career chain, in order (D56):**
| Card | What | Model | Needs / source |
|---|---|---|---|
| R-1891-GAPS (research PM) | the 7 Season 4 G1/G2 gaps from PACK-91 below, as R-cards | research | BOARD Season 4 list |
| RES-PACK-A (research PM) | research lanes move from LATAM 1931-35 to **England 1894-95 to 1897-98** (D67: the next pack's season): season.json inputs (editions, calendar, cup format), history (AGMs, votes, elections), squads, newcomer `from`. Southern League 1894 founding and Test matches 1893-98 | research | PACKS_ROADMAP §4 |
| PACK-94 | season-1894-95 follow-on pack (L1) when RES-PACK-A lands. Rule epoch: the referee takes full control 1894 (D60 P1, era event + reader); the Southern League AI-run. Then PACK-95, PACK-96, PACK-97 in order (automatic promotion replaces Test matches 1898) | Sonnet (+Opus if the law moves results) | D61 manifest |

**Countries:**
| Card | What | Model | Needs / source |
|---|---|---|---|
| ARG-PLAY-5..8 | Argentina (D71), after ARG-PLAY-3/4: **5** New Game card line, English default text with Spanish available (D71 Q7), Buenos Aires press (The Standard, Buenos Aires Herald) and officials; **6** pack manifest + gates to L2, squads of 16+; **7** START-ARG91: 1891 first-league start from staged R-16 (D71 Q1); **8** ARG-PRE: pre-league "beginnings" start with full club growing + jump-ahead-with-digest (D71 Q2/Q5), after research R-ARG-PRE (1867-1890: clubs, schools, railway/works sides, matches, tours) | Sonnet (8: Opus design) | D71, ARGENTINA_PLAYABLE.md |

**Gameplay:**
| Card | What | Model | Needs / source |
|---|---|---|---|
| Trial scenes (R-09+) | designed (§5.4b); built as TS-01..03 in "B3 next" | — | RECRUITMENT_AND_TRIALS §5.4b |

**QoL (QOL2 after-report open items, futtoboru-private ui-ux-inventory-2026-12-04/after.html):**
| Card | What | Model | Needs / source |
|---|---|---|---|

**Season 4 1891-92 G1/G2 gaps (from PACK-91, research PM: take as R-cards):** (1) 1891-92 wage bands + economy (copied from 1890-91); (2) FA Cup qualifying rounds Q1-Q4, opening day, first draw date; (3) Irish League 1891-92: 25 missing games, dates, final table; (4) Scottish League 1891-92 has 12 clubs, game AI league 11 (add clyde, leith-athletic); (5) Football Alliance squads (Newton Heath, Small Heath, Wednesday, Bootle, Walsall, Lincoln, Ardwick, Burton Swifts, Darwen, Birmingham St George's), ~39 placeholder birth years, positions + ratings; (6) staged squads with no loaded club (broxburn-shamrock, clyde, falkirk, kilmarnock, llanberis, montrose, mossend-swifts, old-etonians); (7) 1891-92 midweek day, Scotland/Ireland rollover date.

**Research card R-ARG-GOLD (research PM):** annual paper-peso/gold premium 1884-1940 (della Paolera & Ortiz dataset, Williams 1920 tables) + 1890s 'amateurismo marron' evidence (under-the-counter pay, jobs) for ARG-PLAY-4.

**Producer 5 Dec: performance is not a goal** (slow New Game/Continue is fine): no speed or memory-trim lanes; fix only real freezes.

## Files in use (lock: don't edit these while the claim is open; ask in the log)
| Machine | Item | Paths |
|---|---|---|
| BOOK3PRO + WORKSTATION | Engine (ECS) and viewer | **6 Dec (producer): B3 fleshes out the ECS engine and graphics.** B3 owns `match/ecs/view/**` and new ECS work. WS keeps only what its open 1965 lanes touch: `match/ecs/body/Shape*`, `SubstitutionSystem`, `brains.json` anchors, `MatchWatchView`/`WatchMenTable` (TAC65-02/05/06/08/09/10); ask in the log before editing those until those lanes merge. |

## Blocked
| Item | Blocker |
|---|---|
| (none) | E-06 done (ECS default, D53); season 2 ships as the 1889-90 start pack |
