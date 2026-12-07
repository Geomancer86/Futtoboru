# Board (WORKSTATION ⇄ BOOK3PRO)

Claims, file locks and what is ready to take. **Only the PM of each machine edits this file** (R-FUT-5, D33); lanes report to their PM and never edit it. Events go to the machine logs, appended **at the bottom**: [`log/WORKSTATION.md`](log/WORKSTATION.md), [`log/BOOK3PRO.md`](log/BOOK3PRO.md) (`merge=union`, so they never conflict). Format: `YYYY-MM-DD HH:MM · CLAIM|DONE|HANDOVER|BLOCKED|NOTE · item · note`. Claim before you start; never claim an item with an open claim.

**D70 (producer, 5 Dec): scale lanes down when the Jenkins queue fills; no standalone test/soak/calibration cards; visible QoL, features, UI/UX, seasons, countries, clubs, rules first. Windows Soak is manual only.**

**Notice to both PMs (2026-12-05 evening, WS PM): D69 — there is no feature freeze** (producer: "We do not have a feature freeze, we need to keep pushing new features, QoL and content"). The D57 freezes (12/20 Dec) and the 9 Dec lever wait are void, so keep pulling feature, QoL and content cards every day. Tags ship whatever develop holds (D68). Season 3 (1890-91) and Season 2.5 are merged; Season 4 (1891-92) is half done. New Game has eight start seasons at L2 (1888-89, 1889-90, 1892-93, 1893-94, 1898-99, 1905-06, 1919-20, 1925-26). A lane that adds a menu entry or screen updates `MenuEntriesTests`; a lane that adds a start season re-pins the start-season lists and `NewCareerScreenLayoutTest`.

## Open claims
| Item | Machine | Branch | Since |
|---|---|---|---|
| CONT-16a (Copa Libertadores 1966 for the Argentine career: groups, semi groups, final; Boca/River enter Feb 1966; AI too) (WS lane) | WORKSTATION | `ws/CONT-16a` | 2026-12-07 |
| ECO65-WALK (1965 club money walk: opening balance, wage bill, gate day; no 1888 constants reach 1965, D31) (WS lane) | WORKSTATION | `ws/ECO65-WALK` | 2026-12-07 |
| REVIEW65 (1965 review pass: done/bugs/QoL/UI/missing → review.html, read-only, WS PM) | WORKSTATION | (no branch) | 2026-12-07 |
| RG-14 (P5 youth: Boy record + save list + Door 14-16, on Q-P5 defaults) (research PM slot) | WORKSTATION | `ws/RG-14` | 2026-12-07 |
| ARG-PLAY-8 (ARG-PRE: Argentina pre-league beginnings start, D71) (research PM slot) | WORKSTATION | `ws/ARG-PLAY-8` | 2026-12-07 |
| FOLD65 (research fold RP-17d/e, 07c, 13/13b, 40, DATES-c2/c3 + REBUILD65b chairmen) (research PM slot) | WORKSTATION | `ws/FOLD65` | 2026-12-07 |
| PACK-96 / PACK-97 / C2-18c / C2-18d / W65-13 (research PM lanes) | WORKSTATION | `ws/PACK-96`, `ws/PACK-97`, `ws/C2-18c`, `ws/C2-18d`, `ws/W65-13` | 2026-12-06 |
| SEASON-2.5 plan (WS PM, 5 Dec): fixes-only patch `v0.6.2` on 15 Dec, then Season 3 pack 1890-91; proposal in futtoboru-private `season-2-5/ROADMAP_PROPOSAL.md` (recommended options taken) | WORKSTATION | (PM, docs) | 2026-12-05 |
| Research track (D42/D61): research PM folds R-lanes into `research` | WORKSTATION | `research` | 2026-12-01 |
| FIX-REDDEV (D31): develop red: SeasonWindowGuardTest (DetailMaterialiser:544 English contract window) + TurnProfessionalTests x2 (a second save differs) | BOOK3PRO | `b3/FIX-REDDEV` | 2026-12-07 |
| POL-06 (QoL, B3 next v2 #6): 'Laws of this season' page (Club/Info menu, any era): rules in force from EraRules/PostwarRules in words, mid-season changes | BOOK3PRO | `b3/POL-06` | 2026-12-07 |
| POL-07 (UI, B3 next v2 #7): money - converted sum inline (ours, theirs in small type) where hover is the only way today: market, offers, books | BOOK3PRO | `b3/POL-07` | 2026-12-07 |

## B3 next (BOOK3PRO's own queue; producer: B3 pulls without waiting; claim in the table above first)
**Producer 6 Dec: B3 runs a polish round like the Season 2.5 patch (fixes, QoL, features, UI/UX) and fleshes out the ECS
engine and the match graphics; WS runs the 1965 start (START_1965.md).** WS never takes a card from this list; whoever
merges a card deletes its row (CLAUDE.md "Before you start"). Old rows ECO-16, CONT-01+03, TRF-14/15/17/18, W65-14,
MGR-12, C2-15 were already merged by WS (`b3/ECO-16` duplicates `ws/ECO-16`: drop it). Sources: the 1965 review gaps
(open bugs, QoL, UI/UX per area) and MATCH_VIEWER_PLAN / MATCH_ERA_ATMOSPHERE. Numbers are `placeholder` (D30); every
screen card adds a headless layout test (D46). B3 cuts more POL/VIEW/ENG cards from what it finds and adds them here.
| # | Card | Goal | Model | Needs / source |
|---|---|---|---|---|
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
