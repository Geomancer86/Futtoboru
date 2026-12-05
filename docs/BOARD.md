# Board (WORKSTATION ⇄ BOOK3PRO)

Claims, file locks and what is ready to take. **Only the PM of each machine edits this file** (R-FUT-5, D33); lanes report to their PM and never edit it. Events go to the machine logs, appended **at the bottom**: [`log/WORKSTATION.md`](log/WORKSTATION.md), [`log/BOOK3PRO.md`](log/BOOK3PRO.md) (`merge=union`, so they never conflict). Format: `YYYY-MM-DD HH:MM · CLAIM|DONE|HANDOVER|BLOCKED|NOTE · item · note`. Claim before you start; never claim an item with an open claim.

**Notice to both PMs (2026-12-05, WS PM tidy):** develop green after FIX-RED460. New Game offers eight start seasons at L2 (1888-89, 1889-90, 1892-93, 1893-94, 1898-99, 1905-06, 1919-20, 1925-26); the Third Division is founded in careers (1920, North/South 1921) with promotion/relegation. D68: core data has no date gate. D57 still stands: no new player lever until sitting 2 (9 Dec), WS feature freeze Sat 12 Dec 20:00, B3 Sun 20 Dec, no sound until after 15 Dec. A lane that adds a menu entry or screen updates `MenuEntriesTests`; a lane that adds a start season re-pins the start-season lists and `NewCareerScreenLayoutTest`.

## Open claims
| Item | Machine | Branch | Since |
|---|---|---|---|
| SEASON-DEC gameplay + QoL season (Fable): analysis, Council FUT-02, design, plan to 15 Dec (WS) / 23 Dec (B3) — PM, docs only | WORKSTATION | `ws/SEASON-DEC-plan` | 2026-12-01 |
| WS research track (D42): three Sonnet lanes from `docs/data/staging/PLAN.md`, retargeted by D56 to pack A gaps (1893-98: R-405..R-407) | WORKSTATION | `ws/R-*` | 2026-12-01 |
| STATURE: D60 P6: club stature (D50 CG-D3) fully on: Club.stature words+stars, rollover mover, gates on capacity/fanbase/gate, AI same | WORKSTATION | `ws/STATURE` | 2026-12-04 |
| CHARITY-01: D60 P5: local charity cups (data, competition, entry letter, gate to charity) + season-ticket extras | WORKSTATION | `ws/CHARITY-01` | 2026-12-04 |
| ERA-25: D60 P1 part 2: law epochs 1903-1925 (keeper area 1912, offside 1907/1920/1925 two-man) + W-M/thirdBack/freeKickSpecialist tactic options in ECS | WORKSTATION | `ws/ERA-25` | 2026-12-04 |
| DISMISS-CHECK: secretary dismissals 7-12/season on develop (bot seed 1888) vs bound 5: bisect today's merges, fix if a regression | WORKSTATION | `ws/DISMISS-CHECK` | 2026-12-04 |
| FIX-RED2: develop red after 4 Dec merges: ContractsTests weekly wages booked 3x, InjuryGameTests same-seed injuries moved, EcsSideFactorsTest settled golden moved | WORKSTATION | `ws/FIX-RED2` | 2026-12-04 |
| W-01: D63 world mode key + presets (Historical / Living History / Sandbox), badge, RealismPreset LIVING + SANDBOX | WORKSTATION | `ws/W-01` | 2026-12-04 |
| W-02: D63 activation fields on EraProfile.Event at load + Historical bit-identical guard | WORKSTATION | `ws/W-02` | 2026-12-04 |
| RAT-E1: D62 tools/data/ratings_from_evidence.py from evidence_R-702 (RATINGS_FROM_EVIDENCE §7) | WORKSTATION | `ws/RAT-E1` | 2026-12-04 |
| GATE-GEN: D65 pack_gate counts labelled generated men/births/ratings toward L1/L2, sourced share = L3 (research branch) | WORKSTATION | `ws/GATE-GEN` | 2026-12-04 |
| CAREER-02: fame log + why lines, hearsay spread, SAVE 7 backfill | WORKSTATION | `ws/CAREER-02` | 2026-12-04 |
| CAREER-03: approaches + offer letters, AI poaching (D66 Q3, before freeze) | WORKSTATION | `ws/CAREER-03` | 2026-12-04 |
| CAREER-DIFF: design: difficulty levels (Normal = vision), delegated learning, staff-scaled growth, RPG picks (D66 Q6) | WORKSTATION | `ws/CAREER-DIFF` | 2026-12-04 |
| GATE-GEN2: D67 generated capacity + inherited/generated wage-min and prize money count at L1/L2 (research) | WORKSTATION | `ws/GATE-GEN2` | 2026-12-04 |
| RAT-EVFIX (D62, producer pick 5 Dec): evidence data fixes on research — 5 unmatched caps ids, Everton's thin evidence (4 capped men at R 0.35), confirm RAT-E2b's 11 warnings | BOOK3PRO | `b3/RAT-EVFIX` | 2026-12-05 |
## B3 next (BOOK3PRO's own queue, 2026-12-04, producer: B3 pulls without waiting; claim in the table above first)
| SEASON-DEC gameplay + QoL season: plan to 15 Dec (WS) / 23 Dec (B3), PM, docs only | WORKSTATION | `ws/SEASON-DEC-plan` | 2026-12-01 |
| Research track (D42/D61): research PM folds R-lanes into `research`; holding (free sources exhausted for the shipped packs) | WORKSTATION | `research` | 2026-12-01 |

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
