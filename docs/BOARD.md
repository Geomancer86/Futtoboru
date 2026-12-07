# Board (WORKSTATION ⇄ BOOK3PRO)

Claims, file locks and what is ready to take. **Only the PM of each machine edits this file** (R-FUT-5, D33); lanes report to their PM and never edit it. Events go to the machine logs, appended **at the bottom**: [`log/WORKSTATION.md`](log/WORKSTATION.md), [`log/BOOK3PRO.md`](log/BOOK3PRO.md) (`merge=union`, so they never conflict). Format: `YYYY-MM-DD HH:MM · CLAIM|DONE|HANDOVER|BLOCKED|NOTE · item · note`. Claim before you start; never claim an item with an open claim.

**D70 (producer, 5 Dec): scale lanes down when the Jenkins queue fills; no standalone test/soak/calibration cards; visible QoL, features, UI/UX, seasons, countries, clubs, rules first. Windows Soak is manual only.**

**Notice to both PMs (2026-12-05 evening, WS PM): D69 — there is no feature freeze** (producer: "We do not have a feature freeze, we need to keep pushing new features, QoL and content"). The D57 freezes (12/20 Dec) and the 9 Dec lever wait are void, so keep pulling feature, QoL and content cards every day. Tags ship whatever develop holds (D68). Season 3 (1890-91) and Season 2.5 are merged; Season 4 (1891-92) is half done. New Game has eight start seasons at L2 (1888-89, 1889-90, 1892-93, 1893-94, 1898-99, 1905-06, 1919-20, 1925-26). A lane that adds a menu entry or screen updates `MenuEntriesTests`; a lane that adds a start season re-pins the start-season lists and `NewCareerScreenLayoutTest`.

## Open claims
| Item | Machine | Branch | Since |
|---|---|---|---|
| PACK-96 / PACK-97 / C2-18c / C2-18d / W65-13 (research PM lanes) | WORKSTATION | `ws/PACK-96`, `ws/PACK-97`, `ws/C2-18c`, `ws/C2-18d`, `ws/W65-13` | 2026-12-06 |
| ARG-PLAY-5: Argentina New Game card line, Buenos Aires press + officials, sourced 1885-1900 gold premium (R-ARG-GOLD) replaces the placeholder | WORKSTATION | `ws/ARG-PLAY-5` | 2026-12-06 |
| PACK-94: season-1894-95 pack at L1 from staged RES-PACK-A (referee era event, Southern League AI-run, Test matches); lane from the research PM's freed slot | WORKSTATION | `ws/PACK-94` | 2026-12-06 |
| SEASON-2.5 plan (WS PM, 5 Dec): fixes-only patch `v0.6.2` on 15 Dec, then Season 3 pack 1890-91; proposal in futtoboru-private `season-2-5/ROADMAP_PROPOSAL.md` (recommended options taken) | WORKSTATION | (PM, docs) | 2026-12-05 |
| Research track (D42/D61): research PM folds R-lanes into `research` | WORKSTATION | `research` | 2026-12-01 |
| FIX-SCOTREG (D31): ScottishSeasonBotTest red on develop: 1 Sep 1890 Alloa Athletic 9 / Montrose 10 registered men (likely SCOT-PLAY-2's amateur approach rate stripping small Scots). **WS note 6 Dec (research PM, from PACK-91b):** the same test also fails on clean develop with a double registration: player 1003383 registered with club 29 and club 800014 in 1889 (theScottishLeaguePlaysItsFirstSeasonAndEnglandIsUnchanged) | BOOK3PRO | `b3/FIX-SCOTREG` | 2026-12-06 |
| NAT-01 (B3 next 1; NATIONAL_SIDES §6-7): internationals/*.json (four files) + loader + schema test; home_championship.json still read | BOOK3PRO | `b3/NAT-01` | 2026-12-06 |
| ECO-16 (B3 next 2; ECONOMY_1965): Bank Rate continued 1892-1971 (placeholder) + per-country overdraft rates (Argentina its own series) | BOOK3PRO | `b3/ECO-16` | 2026-12-06 |

## B3 next (BOOK3PRO's own queue; producer: B3 pulls without waiting; claim in the table above first)
| # | Card | Goal | Model | Needs / source |
|---|---|---|---|---|
| 3 | CONT-01+03 | continental schema + loader (european-cup history only); confederations as bodies (organiser resolves) | Sonnet | GBH-02, W65-03; CONTINENTAL_CUPS (then CONT-07 fixture tag) |
| 4 | TRF-18 | market words + stars: eligibility, willingness, converted fee (original on hover); layout test 960x540 | Sonnet | TRF-11; TRANSFERS_ABROAD |
| 5 | TRF-15 | STATE/STRICT countries: no exits, defector bar, amateur loss to the national side | Sonnet | TRF-03, TRF-10; TRANSFERS_ABROAD |
| 6 | TRF-17 | 1961 wage rush: after the max wage ends men ask for new terms; seeded, AI alike | Sonnet | TRF-01, TRF-04; TRANSFERS_ABROAD |
| 7 | TRF-14a/b | a: 1948 Argentine strike + Colombia outside FIFA 1949-54 (outlaw bars); b: Pact of Lima amnesty + AI | Sonnet | TRF-03/10/13; TRANSFERS_ABROAD |
| 8 | W65-14 | Competitions screen grouped by confederation with a tier badge; layout test 960x540 | Sonnet | W65-06; WORLD_1965 |
| 9 | MGR-12 | Argentine comision directiva elections can dismiss the coach (risk from socios); seeded or confidence-only as a setting (D73 Q7) | Opus | MGR-04/07, ECO-15; MANAGER_CAREER |
| 10 | C2-15a/b | a: no competition code reads ContractCalendar.country(); b: England + Argentina both live in one 1893 career (test). Run alone; check WS C2-09/13/17 call sites first | Opus | C2-04, C2-07; COMPETITIONS_V2 |
| 11 | TS-01 | trial day offers drills or a practice game (our men + trialist, small sides); AI picks by position | Sonnet | R-06b, ENG-NVN; RECRUITMENT_AND_TRIALS §5.4b |
| 12 | TS-02a/b | a: August First XI v Reserves trial match, up to 4 trialists, AI too (Opus); b: 1889+ gate (~£19, placeholder) + paper line per trialist (Sonnet) | Opus/Sonnet | TS-01; §5.4b, R§2.1/2.3 |
| 13 | TS-03 | trial scenes on the ground's own pitch, weather and turf; hired field plain | Sonnet | PITCH-01b; §5.4b |

## Ready to take (2026-12-05 evening, WS PM; either machine, claim above first; D69: no freeze)
**1965 era (D72/D73), in dependency order; WS pulls 4 at a time, B3 may claim any card whose deps are merged:**
| Card | What | Model | Needs / source |
|---|---|---|---|
| RP queue (research PM) | RESEARCH_PLAN_1965 RP cards on 2 of the 5 research lanes (D73 Q4), strength inputs first: 1965-66 England/Scotland/Argentina clubs, squads, results; gameplay > research, generated fill allowed | research | RESEARCH_PLAN_1965 |

**Regens with the 1965 start (D75 amended, REGENS.md §11): RG-1b lands before RP-15 banded fill; RG-3b before the 1965 dry run:**
| Card | What | Model | Needs / source |
|---|---|---|---|
| RG-1a | name pools per country + decade from all packs' people.json (`tools/data/build_name_pools.py` → `gamedata/core/names/<country>.json`), real full names barred | Sonnet | REGENS §6, §11 |
| RG-1b | NameGenerator + CandidatePools/ContractManager/AiSquads/gen_fill/fill_squad use country + decade pools; drop argentina→england alias | Sonnet | RG-1a |
| RG-3a | hidden `ceiling` on Player (optional in save, derived for old saves), assigned by every generator | Opus | REGENS §4 |
| RG-3b | Ageing grows toward the ceiling; re-pin Ageing tests | Opus | RG-3a |
| RG-2 | player fame from apps/goals/caps/honours/evidence → Person.reputation | Sonnet | REGENS §8 |
| Regen lane (standing) | after A: one lane slot works RG-4 → RG-13 → P5 in order, one card at a time | Sonnet (Opus where engine/save) | REGENS §8, §11 |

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
| Trial scenes (R-09+) | trial scenes on ECS (blocker gone: ECS is the default, D53) | Opus | design first |

**QoL (QOL2 after-report open items, futtoboru-private ui-ux-inventory-2026-12-04/after.html):**
| Card | What | Model | Needs / source |
|---|---|---|---|

**Season 4 1891-92 G1/G2 gaps (from PACK-91, research PM: take as R-cards):** (1) 1891-92 wage bands + economy (copied from 1890-91); (2) FA Cup qualifying rounds Q1-Q4, opening day, first draw date; (3) Irish League 1891-92: 25 missing games, dates, final table; (4) Scottish League 1891-92 has 12 clubs, game AI league 11 (add clyde, leith-athletic); (5) Football Alliance squads (Newton Heath, Small Heath, Wednesday, Bootle, Walsall, Lincoln, Ardwick, Burton Swifts, Darwen, Birmingham St George's), ~39 placeholder birth years, positions + ratings; (6) staged squads with no loaded club (broxburn-shamrock, clyde, falkirk, kilmarnock, llanberis, montrose, mossend-swifts, old-etonians); (7) 1891-92 midweek day, Scotland/Ireland rollover date.

**Research card R-ARG-GOLD (research PM):** annual paper-peso/gold premium 1884-1940 (della Paolera & Ortiz dataset, Williams 1920 tables) + 1890s 'amateurismo marron' evidence (under-the-counter pay, jobs) for ARG-PLAY-4.

**Producer 5 Dec: performance is not a goal** (slow New Game/Continue is fine): no speed or memory-trim lanes; fix only real freezes.

## Files in use (lock: don't edit these while the claim is open; ask in the log)
| Machine | Item | Paths |
|---|---|---|
| WORKSTATION | Engine (ECS) | `match/ecs/**` (WS owns the engine since FUT-03 closed, D57; BOOK3PRO: ask before editing `match/ecs`) |

## Blocked
| Item | Blocker |
|---|---|
| (none) | E-06 done (ECS default, D53); season 2 ships as the 1889-90 start pack |
