# Board (WORKSTATION ⇄ BOOK3PRO)

Claims, file locks and what is ready to take. **Only the PM of each machine edits this file** (R-FUT-5, D33); lanes report to their PM and never edit it. Events go to the machine logs, appended **at the bottom**: [`log/WORKSTATION.md`](log/WORKSTATION.md), [`log/BOOK3PRO.md`](log/BOOK3PRO.md) (`merge=union`, so they never conflict). Format: `YYYY-MM-DD HH:MM · CLAIM|DONE|HANDOVER|BLOCKED|NOTE · item · note`. Claim before you start; never claim an item with an open claim.

**D70 (producer, 5 Dec): scale lanes down when the Jenkins queue fills; no standalone test/soak/calibration cards; visible QoL, features, UI/UX, seasons, countries, clubs, rules first. Windows Soak is manual only.**

**Notice to both PMs (2026-12-05 evening, WS PM): D69 — there is no feature freeze** (producer: "We do not have a feature freeze, we need to keep pushing new features, QoL and content"). The D57 freezes (12/20 Dec) and the 9 Dec lever wait are void, so keep pulling feature, QoL and content cards every day. Tags ship whatever develop holds (D68). Season 3 (1890-91) and Season 2.5 are merged; Season 4 (1891-92) is half done. New Game has eight start seasons at L2 (1888-89, 1889-90, 1892-93, 1893-94, 1898-99, 1905-06, 1919-20, 1925-26). A lane that adds a menu entry or screen updates `MenuEntriesTests`; a lane that adds a start season re-pins the start-season lists and `NewCareerScreenLayoutTest`.

## Open claims
| Item | Machine | Branch | Since |
|---|---|---|---|
| CAL-65c / H-14a (widen the Cal65 advisory report: Argentina 1965, draws, home share, score histogram on both engines; 1966 World Cup as data: 16 sides, groups, venues, dates, background simulation + round news) (WS lanes) | WORKSTATION | `ws/CAL-65c`, `ws/H-14a` | 2026-12-08 |
| MATCH-UX-3 (watch screen transport bar: pause, 1x/2x/4x, highlights/full, next incident, skip) (WS lane, B3 had not claimed) | WORKSTATION | `ws/MATCH-UX-3` | 2026-12-08 |
| GP-06 / GP-12 (1965 manager home card, new bids/reports/asks do not stop Continue unless they expire that day; Europe: entrant squads around sourced stars, history tab and honours, away-leg travel choice) (WS lanes) | WORKSTATION | `ws/GP-06`, `ws/GP-12` | 2026-12-08 |
| DOC-01 (one STATUS.md truth pass: 1965 rows, sound off by default, ECS default, year cards, guards 10 + nightly Testland, placeholders, D80 data-only countries) (WS lane, docs) | WORKSTATION | `ws/DOC-01` | 2026-12-08 |
| GP-02 / QM-01 (transfer request: list or refuse with spirits + crowd cost, AI too; D82 Q-7 quiet marks: estimated / N of 20 from the record / generated man / not confirmed law, default on, one Settings switch) (WS lanes) | WORKSTATION | `ws/GP-02`, `ws/QM-01` | 2026-12-08 |
| GP-01c (AI clubs bid for the player's men: dated offers with a why, accept/counter/refuse, will-not-sell) (WS lane) | WORKSTATION | `ws/GP-01c` | 2026-12-08 |
| MATCH-UX-1 / MATCH-UX-9 (D31 watch-screen bugs from the MATCH-UX-0 capture: right column 727 px in a 320 px column, commentary 0 px at 960x540, half/full-time panels off-screen; replay hides the clock, pre-match gate read too early) (WS lanes) | WORKSTATION | `ws/MATCH-UX-1`, `ws/MATCH-UX-9` | 2026-12-08 |
| GP-01b (bid form: meet the asking price, haggle, walk away; AI offers read the asking price) (WS lane) | WORKSTATION | `ws/GP-01b` | 2026-12-08 |
| INST-PAR (instant vs ECS parity on substitutes, extra time, deciders, tie rules per 1965 competition; one shared stats line) (WS lane) | WORKSTATION | `ws/INST-PAR` | 2026-12-08 |
| GP-10 (reserve side as a weekly digest naming men pushing for a place; apprentices feed it; AI same) (WS lane) | WORKSTATION | `ws/GP-10` | 2026-12-08 |
| MATCH-UX-0 / GP-01a / PR-13 / ARG-RULES (watch-screen audit with headless captures, ranked fix list for MATCH-UX-1..n; open market asking price with a why for any registered man, will-not-sell kept; Argentina day-one facts re-read after DC-04; PASE read by contracts + Argentine relegation word at rollover) (WS lanes) | WORKSTATION | `ws/MATCH-UX-0`, `ws/GP-01a`, `ws/PR-13`, `ws/ARG-RULES` | 2026-12-08 |
| POL-18 (desk preset named by the club's rung, Manager's desk in 1965; minor letters to the right post; LOOP-65's 95-letter week-5 spike folded) (WS lane) | WORKSTATION | `ws/POL-18` | 2026-12-08 |
| FIX-ERA-FLOODLIT / GP-05a / LOOP-65 (EraGameDataTests: fa-1955-floodlit-cup-ties changes nothing; record per shape and book + since-you-changed W-D-L on the tactics sheet; 1965 loop-probe line: decisions/replies/read-only letters per League week, England Div 1 + Boca) (WS lanes) | WORKSTATION | `ws/FIX-ERA-FLOODLIT`, `ws/GP-05a`, `ws/LOOP-65` | 2026-12-08 |
| DC-06w2 / CAL-DATA / GP-09a (D80 sweep rest: Leagues FL ids, ReElection fa-cup, CalendarRules defaults, MatchStats dribbling era, CommitteeSelection, AuthorityOverview, Second/ThirdDivision; EraScoring constants to dated per-country rows bit-for-bit; chairman + AI-manager traits as data with 1965 asks + transfer budget line) (WS lanes) | WORKSTATION | `ws/DC-06w2`, `ws/CAL-DATA`, `ws/GP-09a` | 2026-12-08 |
| SND-OFF / FIX-SUBFEE-MN / FIX-KIT65 (playtest 8 Dec, D31: sound off by default + saved prefs migrated; 1965 Argentine sub fees double-indexed to m$n; 1965 kits sheet + Argentine club colours) (WS lanes) | WORKSTATION | `ws/SND-OFF`, `ws/FIX-SUBFEE-MN`, `ws/FIX-KIT65` | 2026-12-08 |
| DC-06w / POL-29 / H-04 (D80 literal sweep: season, cup, temporal, match, tables, screens, club, committee; clean stderr on a healthy start; 1965 club display names = printed 1965-66 tables) (WS lanes) | WORKSTATION | `ws/DC-06w`, `ws/POL-29`, `ws/H-04` | 2026-12-08 |
| RUL-01 / GP-03a / POL-14 (D82 Council FUT-05: substitute scope for League Cup + Scottish Div Two/League Cup; chief scout orders + opponent report; 1965 opening-Saturday start default) (WS lanes) | WORKSTATION | `ws/RUL-01`, `ws/GP-03a`, `ws/POL-14` | 2026-12-08 |
| DC-03a2 (D80: England explicit calendar, per-season founding day, cup calendars as data, ScriptsManager/ExhibitionArranger/Climate) (WS lane) | WORKSTATION | `ws/DC-03a2` | 2026-12-08 |
| DC-04a / DC-04b (D80: era constants -> dated per-country rows via EraRules.on(date, country): laws/tables/money/contracts; recruitment/grounds/training/tactics/scoring) (WS lanes) | WORKSTATION | `ws/DC-04a`, `ws/DC-04b` | 2026-12-07 |
| ER66-06c / ECO65-PH2 / FIX-POOL-1865 + ARG-NAMEPOOL-91 / FIX-ARG65-POOLS / WAGE-NOCAP (research PM slots) | WORKSTATION | `ws/ER66-06c`, `ws/ECO65-PH2`, `ws/FIX-POOL-1865`, `ws/FIX-ARG65-POOLS` | 2026-12-07 |
| ER66-07 (re-election vote, shown) / ER66-08 (Third Lanark folds 1967; AI folds, player rescues) / ER66-09 (penalty shoot-out 1970-71, instant + ECS) (WS lanes) | WORKSTATION | `ws/ER66-07`, `ws/ER66-08`, `ws/ER66-09` | 2026-12-07 |
| CAL65-FIX (D78: tune 1965 instant + ECS scoring to the real band, Opus) (WS lane) | WORKSTATION | `ws/CAL65-FIX` | 2026-12-07 |
| REVIEW65 (1965 review pass: done/bugs/QoL/UI/missing → review.html, read-only, WS PM) | WORKSTATION | (no branch) | 2026-12-07 |
| PACK-96 / PACK-97 / C2-18c / C2-18d / W65-13 (research PM lanes) | WORKSTATION | `ws/PACK-96`, `ws/PACK-97`, `ws/C2-18c`, `ws/C2-18d`, `ws/W65-13` | 2026-12-06 |
| SEASON-2.5 plan (WS PM, 5 Dec): fixes-only patch `v0.6.2` on 15 Dec, then Season 3 pack 1890-91; proposal in futtoboru-private `season-2-5/ROADMAP_PROPOSAL.md` (recommended options taken) | WORKSTATION | (PM, docs) | 2026-12-05 |
| Research track (D42/D61): research PM folds R-lanes into `research` | WORKSTATION | `research` | 2026-12-01 |
| TS-02a/b (B3 next v2; 5.4b): a - August First XI v Reserves trial match, up to 4 trialists, AI too (Opus); b - 1889+ gate (~£19, placeholder) + paper line per trialist | BOOK3PRO | `b3/TS-02a` | 2026-12-07 |
| ENG-SIGHT-b: turn fog and exhibition dark zones on in ECS perception (weights, lamp reach), ENGINE_VERSION bump, goldens re-pinned, E-20/CAL-E bands hold | BOOK3PRO | `b3/ENG-SIGHT-b` | 2026-12-07 |
| VIEW-SUBS (B3 next #3): substitutes in the viewer (1965+) - bench per side, sub on / man off at a dead ball, caption; inside match/ecs/view only (no MatchWatchView edit while the TAC65 lock holds) | BOOK3PRO | `b3/VIEW-SUBS` | 2026-12-07 |
| FIX-SCOTFINAL (D31): ScottishSeasonBotTest - 1891 Scottish Cup final played 1891-02-09 not its calendar day 1891-02-07 on develop after FIX-LINDEBT3 (scratch/walkover scheduling?); also develop's England digests/fixture count drift | BOOK3PRO | `b3/FIX-SCOTFINAL` | 2026-12-07 |
| VIEW-SUBS: substitutes' bench and walk-on/off with caption (1965+) - green, waits | BOOK3PRO | `b3/VIEW-SUBS` | 2026-12-07 |
| VIEW-PRESSMEN: goal-line press photographers, magnesium/bulb flash (1900+), built on VIEW-SUBS - green, waits | BOOK3PRO | `b3/VIEW-PRESSMEN` | 2026-12-07 |
| VIEW-SQUIBS: away-excursion squibs (1893+) - green, waits | BOOK3PRO | `b3/VIEW-SQUIBS` | 2026-12-07 |
| VIEW-GANTRY: TV camera gantry on the main stand (from 22 Aug 1964) - green, waits | BOOK3PRO | `b3/VIEW-GANTRY` | 2026-12-07 |
| VIEW-PAPELITOS: Argentine home-goal paper shower (1950+) - green, waits | BOOK3PRO | `b3/VIEW-PAPELITOS` | 2026-12-07 |
| VIEW-ADVERTS: made-up era adverts on stands (1900+) - green, waits | BOOK3PRO | `b3/VIEW-ADVERTS` | 2026-12-07 |
| ENG-SIGHT-b: fog and dark zones on in ECS perception (ecs-0.53) - green, waits | BOOK3PRO | `b3/ENG-SIGHT-b` | 2026-12-07 |
| ENG-SPIRITS: spirits in ECS via dayFactor (needs ecs-0.54 at merge) - green, waits | BOOK3PRO | `b3/ENG-SPIRITS` | 2026-12-07 |

## B3 next (BOOK3PRO's own queue; producer: B3 pulls without waiting; claim in the table above first)
**Producer 6 Dec: B3 runs a polish round like the Season 2.5 patch (fixes, QoL, features, UI/UX) and fleshes out the ECS
engine and the match graphics; WS runs the 1965 start (START_1965.md).** WS never takes a card from this list; whoever
merges a card deletes its row (CLAUDE.md "Before you start"). Old rows ECO-16, CONT-01+03, TRF-14/15/17/18, W65-14,
MGR-12, C2-15 were already merged by WS (`b3/ECO-16` duplicates `ws/ECO-16`: drop it). Sources: the 1965 review gaps
(open bugs, QoL, UI/UX per area) and MATCH_VIEWER_PLAN / MATCH_ERA_ATMOSPHERE. Numbers are `placeholder` (D30); every
screen card adds a headless layout test (D46). B3 cuts more POL/VIEW/ENG cards from what it finds and adds them here.
| # | Card | Goal | Model | Needs / source |
|---|---|---|---|---|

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
