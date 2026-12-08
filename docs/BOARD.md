# Board (WORKSTATION ⇄ BOOK3PRO)

Claims, file locks and what is ready to take. **Only the PM of each machine edits this file** (R-FUT-5, D33); lanes report to their PM and never edit it. Events go to the machine logs, appended **at the bottom**: [`log/WORKSTATION.md`](log/WORKSTATION.md), [`log/BOOK3PRO.md`](log/BOOK3PRO.md) (`merge=union`, so they never conflict). Format: `YYYY-MM-DD HH:MM · CLAIM|DONE|HANDOVER|BLOCKED|NOTE · item · note`. Claim before you start; never claim an item with an open claim.

**D70 (producer, 5 Dec): scale lanes down when the Jenkins queue fills; no standalone test/soak/calibration cards; visible QoL, features, UI/UX, seasons, countries, clubs, rules first. Windows Soak is manual only.**

**Notice to both PMs (2026-12-05 evening, WS PM): D69 — there is no feature freeze** (producer: "We do not have a feature freeze, we need to keep pushing new features, QoL and content"). The D57 freezes (12/20 Dec) and the 9 Dec lever wait are void, so keep pulling feature, QoL and content cards every day. Tags ship whatever develop holds (D68). Season 3 (1890-91) and Season 2.5 are merged; Season 4 (1891-92) is half done. New Game has eight start seasons at L2 (1888-89, 1889-90, 1892-93, 1893-94, 1898-99, 1905-06, 1919-20, 1925-26). A lane that adds a menu entry or screen updates `MenuEntriesTests`; a lane that adds a start season re-pins the start-season lists and `NewCareerScreenLayoutTest`.

## Open claims
| Item | Machine | Branch | Since |
|---|---|---|---|
| CAL-GATE65c / CAL-65f / MATCH-UX-R (Scottish clubs on the 1965 crowd curve; ECS draw tendency for England 1st (+4.4 at 300 games); watch-screen after-report: headless captures at 3 sizes before/after the MATCH-UX round, private HTML for the producer) (WS lanes) | WORKSTATION | `ws/CAL-GATE65c`, `ws/CAL-65f`, `ws/MATCH-UX-R` | 2026-12-08 |
| H-16b (golden facts 31-60: Scotland, Argentina 1965, more England; same file + gaps ratchet) (WS lane) | WORKSTATION | `ws/H-16b` | 2026-12-08 |
| FIX-SEED29 (D31: SeededGameTests.sameSeedPlaysTheSameMatchesInAnyOrder red on the batch 29 tree; bisect batch 29 merges, fix the order-dependent draw) (WS lane, Opus) | WORKSTATION | `ws/FIX-SEED29` | 2026-12-08 |
| H-16a (golden facts, first 30: fan-known 1965-66 checks as JSON + one pytest; failing facts are a ratchet of known gaps that may only shrink) (WS lane) | WORKSTATION | `ws/H-16a` | 2026-12-08 |
| FIX-J519 (D31 Jenkins #519 reds: SeasonWindowGuardTest English month windows, TurnProfessionalTests gentleman mark + semi-pro offer save round-trip) (WS lane, Opus) | WORKSTATION | `ws/FIX-J519` | 2026-12-08 |
| MATCH-UX-12 / CAL-GATE65b (capture test as a guard: every shown watch-screen widget inside the window and column at 3 sizes, + MATCH-UX-7 rest: routine free kicks off the Key ticker, goal-row click replays; 1965 expected gate model vs ATT65-REF averages, Div 1 no longer always a sell-out, placeholder) (WS lanes) | WORKSTATION | `ws/MATCH-UX-12`, `ws/CAL-GATE65b` | 2026-12-08 |
| CAL-GATE65 (H-17 WS half: advisory read of the crowd model vs 1965-66 average gates per club, England + Scotland, test code only D17) (WS lane) | WORKSTATION | `ws/CAL-GATE65` | 2026-12-08 |
| CAL-65e (ECS 1965 calibration: home edge Scotland/Argentina, England 1st goals, at ecsCap 300; ecsTuning Scotland literal into scoring data, D80) (WS lane, Opus) | WORKSTATION | `ws/CAL-65e` | 2026-12-08 |
| GAPS-1 (lane gaps: paper line for AI-AI moves, anchored and open market; youth-minded manager trait shapes AI bids (younger targets) and listing (keeps under-21s)) (WS lane) | WORKSTATION | `ws/GAPS-1` | 2026-12-08 |
| GP-09c (ground works: the chairman's yes to "extend the ground" starts dated works with a cost and weeks; capacity rises on completion, gates follow; AI boards extend by money and crowds) (WS lane) | WORKSTATION | `ws/GP-09c` | 2026-12-08 |
| H-14c / MATCH-UX-4b (1966 World Cup screen: groups, tables, bracket, called-up men, from the Competitions list; D46 fix: team-sheet stars widen by the manager's own judgement via PerceptionStars) (WS lanes) | WORKSTATION | `ws/H-14c`, `ws/MATCH-UX-4b` | 2026-12-08 |
| H-10a (D82 Q-9 start-day squads, WS half: dated moves as a season-pack record type; Historical mode applies each real 1965-66 move on its date between AI clubs, the player's club gets an offer letter instead; Living/Sandbox ignore) (WS lane) | WORKSTATION | `ws/H-10a` | 2026-12-08 |
| GP-09b (chairman card rest: transfer budget line beside the wage budget, bids check it, asks both ways in 1965 words, AI managers' traits as data; AI same) (WS lane) | WORKSTATION | `ws/GP-09b` | 2026-12-08 |
| MATCH-UX-7 / MATCH-UX-10 (watch screen headline line over the pitch for the last key event; click a timeline mark or goal row to replay that incident) (WS lane) | WORKSTATION | `ws/MATCH-UX-7` | 2026-12-08 |
| GP-11 (WS half: season money forecast on the Finances screen: expected gates, wages, transfer balance, cup income to season end, with a why per line) (WS lane) | WORKSTATION | `ws/GP-11` | 2026-12-08 |
| MATCH-UX-2 / MATCH-UX-5 (watch dock: orders collapse to one Orders button with a pop-out; Subs n/m from the era's laws with the competition why on the Substitute button) (WS lane) | WORKSTATION | `ws/MATCH-UX-2` | 2026-12-08 |
| MATCH-UX-8 (watch screen compact half-time/full-time cards: score, scorers + minutes, 6 key stats; plus D31 the scoreboard 26 px over the ticker column at 960x540) (WS lane) | WORKSTATION | `ws/MATCH-UX-8` | 2026-12-08 |
| GP-08a (statistics pages for every division: scorers, form over six, crowds, discipline; England 4, Scotland 2, Argentina; from stored match logs) (WS lane) | WORKSTATION | `ws/GP-08a` | 2026-12-08 |
| MATCH-UX-4 / MATCH-UX-11 (watch screen live team sheets toggle T: both XIs, position, condition bar, match words + stars D46; keys overlay ? / F1, keys line goes) (WS lanes, B3 had not claimed) | WORKSTATION | `ws/MATCH-UX-4`, `ws/MATCH-UX-11` | 2026-12-08 |
| H-14b / CAL-65d (1966 World Cup call-ups from the player's squad, absence, fame on return, AI clubs too; instant-result 1965 calibration: Argentina scoring factor as data, draw share England 1-2/Scotland 2 toward the bands, placeholder) (WS lanes) | WORKSTATION | `ws/H-14b`, `ws/CAL-65d` | 2026-12-08 |
| MATCH-UX-6 (watch screen thin stats strip under the scoreboard, movable panels start hidden, live possession/percent values) (WS lane) | WORKSTATION | `ws/MATCH-UX-6` | 2026-12-08 |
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
