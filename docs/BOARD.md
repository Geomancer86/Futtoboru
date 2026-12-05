# Board (WORKSTATION ⇄ BOOK3PRO)

Claims, file locks and what is ready to take. **Only the PM of each machine edits this file** (R-FUT-5, D33); lanes report to their PM and never edit it. Events go to the machine logs, appended **at the bottom**: [`log/WORKSTATION.md`](log/WORKSTATION.md), [`log/BOOK3PRO.md`](log/BOOK3PRO.md) (`merge=union`, so they never conflict). Format: `YYYY-MM-DD HH:MM · CLAIM|DONE|HANDOVER|BLOCKED|NOTE · item · note`. Claim before you start; never claim an item with an open claim.

**Notice to both PMs (2026-12-05, WS PM tidy):** develop green after FIX-RED460. New Game offers eight start seasons at L2 (1888-89, 1889-90, 1892-93, 1893-94, 1898-99, 1905-06, 1919-20, 1925-26); the Third Division is founded in careers (1920, North/South 1921) with promotion/relegation. D68: core data has no date gate. D57 still stands: no new player lever until sitting 2 (9 Dec), WS feature freeze Sat 12 Dec 20:00, B3 Sun 20 Dec, no sound until after 15 Dec. A lane that adds a menu entry or screen updates `MenuEntriesTests`; a lane that adds a start season re-pins the start-season lists and `NewCareerScreenLayoutTest`.

## Open claims
| Item | Machine | Branch | Since |
|---|---|---|---|
| SEASON-2.5 plan (WS PM, 5 Dec): fixes-only patch `v0.6.2` on 15 Dec, then Season 3 pack 1890-91; proposal in futtoboru-private `season-2-5/ROADMAP_PROPOSAL.md` (recommended options taken) | WORKSTATION | (PM, docs) | 2026-12-05 |
| Research track (D42/D61): research PM folds R-lanes into `research` | WORKSTATION | `research` | 2026-12-01 |
| CAL-25 (2.5 R1+R2): ECS big wins 6-10% -> 10-12% (real 11.5%), penalty conversion ~35% -> ~70% | WORKSTATION | `ws/CAL-25` | 2026-12-05 |
| SAVE-DIET (2.5 S3): 1892 save ~29 MB vs 30 MB ceiling -> <=20 MB before Season 3 adds two leagues | WORKSTATION | `ws/SAVE-DIET` | 2026-12-05 |
| CAL-CAREER2 (2.5 R4, option a): AI secretaries learn at the rate of their staff and preset, not a fixed 30 practice | WORKSTATION | `ws/CAL-CAREER2` | 2026-12-05 |
| SOAK-GUARDS (2.5 S2): soak failures as invariant checks (debt, dismissals <=5, cup winner, start within means) | WORKSTATION | `ws/SOAK-GUARDS` | 2026-12-05 |
| W-10b (WS ready 5 Dec): hazards — fraud reader (auditor/treasurer quality), accident postponement, riot abandonment, banned official, league-size pressure reader | BOOK3PRO | `b3/W-10b` | 2026-12-05 |
| GEN-WAR (WS ready 5 Dec, D65): generated squads for wartime 1915-19 history and 1938-39 | BOOK3PRO | `b3/GEN-WAR` | 2026-12-05 |

## B3 next (BOOK3PRO's own queue; producer: B3 pulls without waiting; claim in the table above first)
| # | Card | Goal | Model | Needs / source |
|---|---|---|---|---|
| 1 | PT4-FIX (2.5 R7) | leftovers of the 4 Dec playtest triage + re-verify the recruit/counter-offer fix | Sonnet | BOOK3PRO.md:522 |

## Ready to take (2026-12-05, WS PM; either machine, claim above first)
**Season 2.5 (fixes only, tag `v0.6.2` on 15 Dec):** green streak before the tag = 5 green DEV builds in a row + 3 green Windows soaks (S1, PMs watch).
| Card | What | Model | Needs / source |
|---|---|---|---|
| PASS-WHY (R3) | ECS pass completion ~28%: check against the 1888 dribbling game; tune or explain it with a why line in the stats panel | Sonnet | WS engine lock: WS takes it |
| VIEW-SCALE (R5) | watched match: players at the same depth drawn at different sizes (E-21n part 2, no fix logged): re-check, fix | Sonnet | WS engine lock: WS takes it |
| PACE-2 (R6) | ~3.8 s per match day -> <=2 s (profile first); loading sign on every Continue | Sonnet | `ECS_PROFILE_2026-12-02.md` |
| GOLD-DATA (R8) | 1888-89 + 1889-90 records: zero `placeholder` (sourced or labelled generated, D65) | Sonnet | research PM |

**Season 3 pack "Over the Border" 1890-91 (after 9 Dec, levers allowed):** PACK-90 promote staging to `season-1890-91` + FA Cup qualifying research; SCOT-PRO "Scotch professors" lever (AI too); VOTE-91 June 1891 penalty vote scene; CARRY-90 carry-on career; RULE-90 G3 readers to 100%. Scotland and Ireland AI-run (D58 rails), follow-on only on 23 Dec.

Older leftovers:
| Card | What | Model | Needs / source |
|---|---|---|---|
| RAT-E9 | Division level in ratings from evidence: input or pool split (1898-99 hand review, finding B) | Sonnet | after the 1892-93 pilot review (D62 Q3); `design/RATINGS_FROM_EVIDENCE.md` §9 |
| PACK-89 | Scotland 1890-91 non-founder clubs (~19, Queen's Park, Hibernian...) without a league: fold into PACK-90 | Opus | design choice (shifts goldens) |
| Trial scenes (R-09+) | trial scenes on ECS (blocker gone: ECS is the default, D53) | Opus | design first |

## Files in use (lock: don't edit these while the claim is open; ask in the log)
| Machine | Item | Paths |
|---|---|---|
| WORKSTATION | Engine (ECS) | `match/ecs/**` (WS owns the engine since FUT-03 closed, D57; BOOK3PRO: ask before editing `match/ecs`) |

## Blocked
| Item | Blocker |
|---|---|
| (none) | E-06 done (ECS default, D53); season 2 ships as the 1889-90 start pack |
