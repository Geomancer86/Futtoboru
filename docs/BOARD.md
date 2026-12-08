# Board (WORKSTATION ⇄ BOOK3PRO)

Claims, file locks and what is ready to take. **Only the PM of each machine edits this file** (R-FUT-5, D33); lanes report to their PM and never edit it. Events go to the machine logs, appended **at the bottom**: [`log/WORKSTATION.md`](log/WORKSTATION.md), [`log/BOOK3PRO.md`](log/BOOK3PRO.md) (`merge=union`, so they never conflict). Format: `YYYY-MM-DD HH:MM · CLAIM|DONE|HANDOVER|BLOCKED|NOTE · item · note`. Claim before you start; never claim an item with an open claim.

**D70 (producer, 5 Dec): scale lanes down when the Jenkins queue fills; no standalone test/soak/calibration cards; visible QoL, features, UI/UX, seasons, countries, clubs, rules first. Windows Soak is manual only.**

**Notice to both PMs (2026-12-05 evening, WS PM): D69 — there is no feature freeze** (producer: "We do not have a feature freeze, we need to keep pushing new features, QoL and content"). The D57 freezes (12/20 Dec) and the 9 Dec lever wait are void, so keep pulling feature, QoL and content cards every day. Tags ship whatever develop holds (D68). Season 3 (1890-91) and Season 2.5 are merged; Season 4 (1891-92) is half done. New Game has eight start seasons at L2 (1888-89, 1889-90, 1892-93, 1893-94, 1898-99, 1905-06, 1919-20, 1925-26). A lane that adds a menu entry or screen updates `MenuEntriesTests`; a lane that adds a start season re-pins the start-season lists and `NewCareerScreenLayoutTest`.

## Open claims
| Item | Machine | Branch | Since |
|---|---|---|---|
| GP-15b (after GP-15): Argentine @argentina overrides for the remaining chairman asks, board_ask bodies, Committee + Transfers screen words, months 2-6 letters of a Boca 1965 career (WS lane) | WORKSTATION | `ws/GP-15b` | 2026-12-08 |
| RUL-02 (FUT-05): England goal difference from 1976-77 as a sourced dated era row (goal average before); Scotland's switch date/id checked against a source (WS lane) | WORKSTATION | `ws/RUL-02` | 2026-12-08 |
| LAWS-65 (FUT-05 PR-12 + GP-13, taken from B3 by WS: B3 next was empty): laws page "New this season" block + League Cup first-round week with source; tactics hint on a law-change day; AI adapts with a paper line (WS lane) | WORKSTATION | `ws/LAWS-65` | 2026-12-08 |
| GP-15 (FUT-05): Argentine wording pass on the wave cards (pase, socios, comisión asks), English text; language choice on first launch waits for Spanish (D82) (WS lane) | WORKSTATION | `ws/GP-15` | 2026-12-08 |
| Research track (D42/D61): research PM folds R-lanes into `research` | WORKSTATION | `research` | 2026-12-01 |
| TS-02a/b (B3 next v2; 5.4b): a - August First XI v Reserves trial match, up to 4 trialists, AI too (Opus); b - 1889+ gate (~£19, placeholder) + paper line per trialist | BOOK3PRO | `b3/TS-02a` | 2026-12-07 |
| ENG-SIGHT-b: turn fog and exhibition dark zones on in ECS perception (weights, lamp reach), ENGINE_VERSION bump, goldens re-pinned, E-20/CAL-E bands hold | BOOK3PRO | `b3/ENG-SIGHT-b` | 2026-12-07 |
| ENG-SIGHT-b: fog and dark zones on in ECS perception (ecs-0.53) - green, waits | BOOK3PRO | `b3/ENG-SIGHT-b` | 2026-12-07 |
| ENG-SPIRITS: spirits in ECS via dayFactor (needs ecs-0.54 at merge) - green, waits | BOOK3PRO | `b3/ENG-SPIRITS` | 2026-12-07 |
| FIX-SCRATCHPRO-M (producer 8 Dec): only amateur or non-League clubs scratch an away cup tie for the fare, pro League clubs travel on credit; FIX-SCRATCHPRO (on FIX-SCOTFINAL) re-pinned on develop (ScottishSeasonBotTest, parity) | BOOK3PRO | `b3/FIX-SCRATCHPRO-M` | 2026-12-08 |
| ENG-DARKSTOP: IFAB 1889 - the referee may stop a match for darkness; replay or score stands by competition data; ECS + Classic, AI too; ecs-0.55 | BOOK3PRO | `b3/ENG-DARKSTOP` | 2026-12-08 |

## B3 next (BOOK3PRO's own queue; producer: B3 pulls without waiting; claim in the table above first)
**Producer 6 Dec: B3 runs a polish round like the Season 2.5 patch (fixes, QoL, features, UI/UX) and fleshes out the ECS
engine and the match graphics; WS runs the 1965 start (START_1965.md).** WS never takes a card from this list; whoever
merges a card deletes its row (CLAUDE.md "Before you start"). Old rows ECO-16, CONT-01+03, TRF-14/15/17/18, W65-14,
MGR-12, C2-15 were already merged by WS (`b3/ECO-16` duplicates `ws/ECO-16`: drop it). Sources: the 1965 review gaps
(open bugs, QoL, UI/UX per area) and MATCH_VIEWER_PLAN / MATCH_ERA_ATMOSPHERE. Numbers are `placeholder` (D30); every
screen card adds a headless layout test (D46). B3 cuts more POL/VIEW/ENG cards from what it finds and adds them here.
| # | Card | Goal | Model | Needs / source |
|---|---|---|---|---|
| HON-a + POL-24 | "estimated" mark from the data label on the ground card, Finances and contract band; a Settings switch to hide marks (quiet marks, D82) | Sonnet | FUT-05 Q-7 |
| HON-b | "15 of 20 men from the record" on the club page; a mark on a generated man's own page (H-15) | Sonnet | FUT-05 Q-7 |
| HON-c | New Career card: sourced / generated / placeholder share per country from the gate report (V-15) | Sonnet | DOC-01 merged |
| POL-23 | slow sweep on a 1965 world (long names, 24-club tables) at three sizes; findings fixed at the widget | Sonnet | FUT-05 |
| POL-25 | finish entity links: opposition XI, officials, watch-screen men, names in letters | Sonnet | FUT-05 |
| POL-26 | Continue names what stopped it; reply buttons show "answered" in place | Sonnet | FUT-05 |
| POL-27/28 | full-time panel: one primary next click, a.e.t./aggregate wording; Fixtures spacing, home/away mark, today line | Sonnet | FUT-05 |
| GP-16 | first-time help line per letter kind ("what this is / if you do nothing") from one data file; no tutorial mode | Sonnet | FUT-05 |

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
