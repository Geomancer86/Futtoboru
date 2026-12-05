# Board (WORKSTATION ⇄ BOOK3PRO)

Claims, file locks and what is ready to take. **Only the PM of each machine edits this file** (R-FUT-5, D33); lanes report to their PM and never edit it. Events go to the machine logs, appended **at the bottom**: [`log/WORKSTATION.md`](log/WORKSTATION.md), [`log/BOOK3PRO.md`](log/BOOK3PRO.md) (`merge=union`, so they never conflict). Format: `YYYY-MM-DD HH:MM · CLAIM|DONE|HANDOVER|BLOCKED|NOTE · item · note`. Claim before you start; never claim an item with an open claim.

**Notice to both PMs (2026-12-05, WS PM tidy):** develop green after FIX-RED460. New Game offers eight start seasons at L2 (1888-89, 1889-90, 1892-93, 1893-94, 1898-99, 1905-06, 1919-20, 1925-26); the Third Division is founded in careers (1920, North/South 1921) with promotion/relegation. D68: core data has no date gate. D57 still stands: no new player lever until sitting 2 (9 Dec), WS feature freeze Sat 12 Dec 20:00, B3 Sun 20 Dec, no sound until after 15 Dec. A lane that adds a menu entry or screen updates `MenuEntriesTests`; a lane that adds a start season re-pins the start-season lists and `NewCareerScreenLayoutTest`.

## Open claims
| Item | Machine | Branch | Since |
|---|---|---|---|
| SEASON-2.5 plan (WS PM, 5 Dec): fixes-only patch `v0.6.2` on 15 Dec, then Season 3 pack 1890-91; proposal in futtoboru-private `season-2-5/ROADMAP_PROPOSAL.md` (recommended options taken) | WORKSTATION | (PM, docs) | 2026-12-05 |
| Research track (D42/D61): research PM folds R-lanes into `research` | WORKSTATION | `research` | 2026-12-01 |
| CARRY-91 Season 4: a 1890-91 career carries on into 1891-92 | WORKSTATION | `ws/CARRY-91` | 2026-12-05 |
| PACK-89 (WS ready 5 Dec, producer pick): Scotland 1890-91 — the ~19 staged non-founder Scottish clubs as league-less clubs in the start world; goldens re-pinned on purpose | BOOK3PRO | `b3/PACK-89` | 2026-12-05 |

## B3 next (BOOK3PRO's own queue; producer: B3 pulls without waiting; claim in the table above first)
| # | Card | Goal | Model | Needs / source |
|---|---|---|---|---|
| 1 | PT4-FIX (2.5 R7) | leftovers of the 4 Dec playtest triage + re-verify the recruit/counter-offer fix | Sonnet | BOOK3PRO.md:522 |

## Ready to take (2026-12-05, WS PM; either machine, claim above first)
**Season 2.5 (fixes only, tag `v0.6.2` on 15 Dec):** green streak before the tag = 5 green DEV builds in a row + 3 green Windows soaks (S1, PMs watch).
| Card | What | Model | Needs / source |
|---|---|---|---|

**Producer 5 Dec: performance is not a goal** (slow New Game/Continue is fine): no speed or memory-trim lanes; fix only real freezes.

**Season 3 pack "Over the Border" 1890-91 (after 9 Dec, levers allowed):** PACK-90 (id block 810,000-819,999 reserved by ID-SPACE; `tools/data/validate.free_block()` hands out pack blocks) promote staging to `season-1890-91` + FA Cup qualifying research; SCOT-PRO "Scotch professors" lever (AI too); VOTE-91 June 1891 penalty vote scene; CARRY-90 carry-on career; RULE-90 G3 readers to 100%. Scotland and Ireland AI-run (D58 rails), follow-on only on 23 Dec.

**Season 4 1891-92 G1/G2 gaps (from PACK-91, research PM: take as R-cards):** (1) 1891-92 wage bands + economy (copied from 1890-91); (2) FA Cup qualifying rounds Q1-Q4, opening day, first draw date; (3) Irish League 1891-92: 25 missing games, dates, final table; (4) Scottish League 1891-92 has 12 clubs, game AI league 11 (add clyde, leith-athletic); (5) Football Alliance squads (Newton Heath, Small Heath, Wednesday, Bootle, Walsall, Lincoln, Ardwick, Burton Swifts, Darwen, Birmingham St George's), ~39 placeholder birth years, positions + ratings; (6) staged squads with no loaded club (broxburn-shamrock, clyde, falkirk, kilmarnock, llanberis, montrose, mossend-swifts, old-etonians); (7) 1891-92 midweek day, Scotland/Ireland rollover date.

Older leftovers:
| Card | What | Model | Needs / source |
|---|---|---|---|
| Trial scenes (R-09+) | trial scenes on ECS (blocker gone: ECS is the default, D53) | Opus | design first |

## Files in use (lock: don't edit these while the claim is open; ask in the log)
| Machine | Item | Paths |
|---|---|---|
| WORKSTATION | Engine (ECS) | `match/ecs/**` (WS owns the engine since FUT-03 closed, D57; BOOK3PRO: ask before editing `match/ecs`) |

## Blocked
| Item | Blocker |
|---|---|
| (none) | E-06 done (ECS default, D53); season 2 ships as the 1889-90 start pack |
