# Board (WORKSTATION ⇄ BOOK3PRO)

Claims, file locks and what is ready to take. **Only the PM of each machine edits this file** (R-FUT-5, D33); lanes report to their PM and never edit it. Events go to the machine logs, appended **at the bottom**: [`log/WORKSTATION.md`](log/WORKSTATION.md), [`log/BOOK3PRO.md`](log/BOOK3PRO.md) (`merge=union`, so they never conflict). Format: `YYYY-MM-DD HH:MM · CLAIM|DONE|HANDOVER|BLOCKED|NOTE · item · note`. Claim before you start; never claim an item with an open claim.

**Notice to both PMs (2026-12-05 evening, WS PM): D69 — there is no feature freeze** (producer: "We do not have a feature freeze, we need to keep pushing new features, QoL and content"). The D57 freezes (12/20 Dec) and the 9 Dec lever wait are void, so keep pulling feature, QoL and content cards every day. Tags ship whatever develop holds (D68). Season 3 (1890-91) and Season 2.5 are merged; Season 4 (1891-92) is half done. New Game has eight start seasons at L2 (1888-89, 1889-90, 1892-93, 1893-94, 1898-99, 1905-06, 1919-20, 1925-26). A lane that adds a menu entry or screen updates `MenuEntriesTests`; a lane that adds a start season re-pins the start-season lists and `NewCareerScreenLayoutTest`.

## Open claims
| Item | Machine | Branch | Since |
|---|---|---|---|
| SEASON-2.5 plan (WS PM, 5 Dec): fixes-only patch `v0.6.2` on 15 Dec, then Season 3 pack 1890-91; proposal in futtoboru-private `season-2-5/ROADMAP_PROPOSAL.md` (recommended options taken) | WORKSTATION | (PM, docs) | 2026-12-05 |
| Research track (D42/D61): research PM folds R-lanes into `research` | WORKSTATION | `research` | 2026-12-01 |
| CARRY-92 + CARRY-93 (1891-92 -> 1892-93 -> 1893-94 career chain) | WORKSTATION | `ws/CARRY-92` | 2026-12-05 |
| DEPTH-INDIV (individual training on TR-2) | WORKSTATION | `ws/DEPTH-INDIV` | 2026-12-05 |
| DEPTH-PRESS (press relations + committee motions) | WORKSTATION | `ws/DEPTH-PRESS` | 2026-12-05 |
| ARG-PLAY-2 (Argentina: engine season windows on the calendar year) | WORKSTATION | `ws/ARG-PLAY-2` | 2026-12-05 |
| ES-OLD Spanish for the ~30 older en_uk fragments still English-only | WORKSTATION | `ws/ES-OLD` | 2026-12-05 |
| ELECT-92 Season 4 lever: 1892 League expansion / Second Division election campaign (canvass, AI clubs too) | WORKSTATION | `ws/ELECT-92` | 2026-12-05 |
| PACK-89 (WS ready 5 Dec, producer pick): Scotland 1890-91 — the ~19 staged non-founder Scottish clubs as league-less clubs in the start world; goldens re-pinned on purpose | BOOK3PRO | `b3/PACK-89` | 2026-12-05 |

## B3 next (BOOK3PRO's own queue; producer: B3 pulls without waiting; claim in the table above first)
| # | Card | Goal | Model | Needs / source |
|---|---|---|---|---|
| 1 | PT4-FIX (2.5 R7) | leftovers of the 4 Dec playtest triage + re-verify the recruit/counter-offer fix | Sonnet | BOOK3PRO.md:522 |

## Ready to take (2026-12-05 evening, WS PM; either machine, claim above first; D69: no freeze)
**Fix first (red):**
| Card | What | Model | Needs / source |
|---|---|---|---|

**Content: the career chain, in order (D56):**
| Card | What | Model | Needs / source |
|---|---|---|---|
| CARRY-92 | a 1891-92 career walks into the season-1892-93 pack (CARRY-90/91 pattern), so 1888-89 to 1893-94 is one unbroken career | Sonnet | after CARRY-91 |
| R-1891-GAPS (research PM) | the 7 Season 4 G1/G2 gaps from PACK-91 below, as R-cards | research | BOARD Season 4 list |
| RES-PACK-A (research PM) | research lanes move from LATAM 1931-35 to **England 1894-95 to 1897-98** (D67: the next pack's season): season.json inputs (editions, calendar, cup format), history (AGMs, votes, elections), squads, newcomer `from`. Southern League 1894 founding and Test matches 1893-98 | research | PACKS_ROADMAP §4 |
| PACK-94 | season-1894-95 follow-on pack (L1) when RES-PACK-A lands. Rule epoch: the referee takes full control 1894 (D60 P1, era event + reader); the Southern League AI-run. Then PACK-95, PACK-96, PACK-97 in order (automatic promotion replaces Test matches 1898) | Sonnet (+Opus if the law moves results) | D61 manifest |
| CARRY-93 | a 1892-93 career walks on into 1893-94, then into each PACK-9x as it lands | Sonnet | after CARRY-92 |

**Countries:**
| Card | What | Model | Needs / source |
|---|---|---|---|
| ARG-PLAY-3..6 | Argentina playable, after ARG-PLAY-1 (merged; plan docs/design/ARGENTINA_PLAYABLE.md): **3** AAFL governing body in authorities.json + amateur-league rules (no retain-and-transfer, no fees); **4** money in **pesos moneda nacional (m$n)** (WS PM research 5 Dec, producer to confirm: amateur 1893-1930 = no player contracts, club money in paper pesos; 1931 professional contracts + fees in pesos, e.g. Ferreyra 1932 35,000 pesos; dollar-denominated contracts only in the modern high-inflation era; model the paper/gold premium as an era fact: volatile 1890-99, fixed 2.27 paper per gold 1899-1914 and 1927-29; £ only as an optional comparison line); **5** New Game card line + es_la default text; **6** pack manifest + gates to L2 (squads of 16+) | Sonnet | ARGENTINA_PLAYABLE.md gap list |
| SCOT-PLAY-1 | playable Scottish career 1890-91 on the D58 rails (manage a Scottish League club; the professors lever from the other side) | Sonnet | after PACK-89 |

**Gameplay:**
| Card | What | Model | Needs / source |
|---|---|---|---|
| DEPTH-PRESS | press relations + monthly committee motions: deepen into real choices with consequences (only 2 merges so far) | Sonnet | D60 P5 |
| DEPTH-INDIV | individual training on TR-2: per-man focus, visible progress in stars | Sonnet | D60 P5, TR-2 |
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
