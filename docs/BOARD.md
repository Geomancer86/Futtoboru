# Board (WORKSTATION ⇄ BOOK3PRO)

Claims, file locks and what is ready to take. **Only the PM of each machine edits this file** (R-FUT-5, D33); lanes report to their PM and never edit it. Events go to the machine logs, appended **at the bottom**: [`log/WORKSTATION.md`](log/WORKSTATION.md), [`log/BOOK3PRO.md`](log/BOOK3PRO.md) (`merge=union`, so they never conflict). Format: `YYYY-MM-DD HH:MM · CLAIM|DONE|HANDOVER|BLOCKED|NOTE · item · note`. Claim before you start; never claim an item with an open claim.

**Notice to both PMs (2026-12-05, WS PM tidy):** develop green after FIX-RED460. New Game offers eight start seasons at L2 (1888-89, 1889-90, 1892-93, 1893-94, 1898-99, 1905-06, 1919-20, 1925-26); the Third Division is founded in careers (1920, North/South 1921) with promotion/relegation. D68: core data has no date gate. D57 still stands: no new player lever until sitting 2 (9 Dec), WS feature freeze Sat 12 Dec 20:00, B3 Sun 20 Dec, no sound until after 15 Dec. A lane that adds a menu entry or screen updates `MenuEntriesTests`; a lane that adds a start season re-pins the start-season lists and `NewCareerScreenLayoutTest`.

## Open claims
| Item | Machine | Branch | Since |
|---|---|---|---|
| SEASON-DEC gameplay + QoL season: plan to 15 Dec (WS) / 23 Dec (B3), PM, docs only | WORKSTATION | `ws/SEASON-DEC-plan` | 2026-12-01 |
| Research track (D42/D61): research PM folds R-lanes into `research`; holding (free sources exhausted for the shipped packs) | WORKSTATION | `research` | 2026-12-01 |
| CAREER-10 (SECRETARY_CAREER, WS offered B3): legacy: honours list, longest-serving, testimonial letter | BOOK3PRO | `b3/CAREER-10` | 2026-12-05 |

## B3 next (BOOK3PRO's own queue; producer: B3 pulls without waiting; claim in the table above first)
| # | Card | Goal | Model | Needs / source |
|---|---|---|---|---|

## Ready to take (2026-12-05, WS PM; either machine, claim above first)
Plan of record stays [`design/SEASON_DEC_2026.md`](design/SEASON_DEC_2026.md) (open cards there come first). Leftovers from 5 Dec:
| Card | What | Model | Needs / source |
|---|---|---|---|
| RAT-E9 | Division level in ratings from evidence: input or pool split (1898-99 hand review, finding B) | Sonnet | after the 1892-93 pilot review (D62 Q3); `design/RATINGS_FROM_EVIDENCE.md` §9 |
| W-10b | Hazards: fraud reader (needs an auditor/treasurer quality), accident postponement, riot abandonment, banned official, league-size pressure reader | Sonnet | `design/WORLD_SETTINGS.md` §5; W-10 merge notes |
| PACK-89 | Scotland 1890-91 pack: the ~19 staged non-founder Scottish clubs (Queen's Park, Hibernian...) without a league | Opus | design choice: league-less clubs in the start world (shifts goldens) |
| GEN-WAR | Generated squads for wartime 1915-19 history and 1938-39 (squad entries missing) | Sonnet | D65 rule; research list in its R-786 report |
| Trial scenes (R-09+) | trial scenes on ECS (blocker gone: ECS is the default, D53) | Opus | design first |

## Files in use (lock: don't edit these while the claim is open; ask in the log)
| Machine | Item | Paths |
|---|---|---|
| WORKSTATION | Engine (ECS) | `match/ecs/**` (WS owns the engine since FUT-03 closed, D57; BOOK3PRO: ask before editing `match/ecs`) |

## Blocked
| Item | Blocker |
|---|---|
| (none) | E-06 done (ECS default, D53); season 2 ships as the 1889-90 start pack |
