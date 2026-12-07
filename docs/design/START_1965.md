# A 1965-66 New Game: England, Scotland, Argentina and 1960s tactics (DSN-START65, D75)

Status: **design only, nothing built.** Written 2026-12-06 against `origin/develop` after the 1965 review (PM, 6 Dec:
"Can a 1965-66 career start today? No"). The producer picked **A + B + Argentina** (D75). Read with
[WORLD_1965](WORLD_1965.md), [COMPETITIONS_V2](COMPETITIONS_V2.md), [LEAGUE_DETAIL](LEAGUE_DETAIL.md),
[MANAGER_CAREER](MANAGER_CAREER.md), [ECONOMY_1965](ECONOMY_1965.md), [TACTICS](TACTICS.md),
[RESEARCH_PLAN_1965](RESEARCH_PLAN_1965.md), [ARGENTINA_PLAYABLE](ARGENTINA_PLAYABLE.md). This page doesn't repeat them.
It turns about 180 merged 1965 cards into a career a player can start.

Facts marked *(verify)* come from general reference and go to a research card before any core edit.

## 1. Goal
- **Track A (START65):** New Game, then pick any English (Div 1-4) or Scottish (Div One/Two) club in 1965-66, then
  reach the first kick-off and play the season to the rollover. Level L1 (D61): sourced where research has landed,
  generated fill banded by club strength (D65, D73 Q1) for the rest.
- **Track B (TAC65):** a 1965 side is picked and plays like one: 4-2-4, 4-4-2, 4-3-3 and catenaccio with a libero,
  centre-halves, full-backs and midfield. The player can substitute at any stoppage the laws allow.
- **Track Argentina (ARG65):** New Game "Argentina 1965" (calendar year, T1) with Primera A playable and B/C/D live.
  It uses A's world build, books in m$n and has a *comisión directiva* above the director técnico.
- **1888 to 1925 careers stay unchanged.** Every card keeps the C2-02 parity harness and the 1888 goldens identical, or
  re-pins them with a written reason (D31). No new rule reads a date before 1946 unless its data says so.

## 2. What the player sees
1. New Game, season step: new cards **"1965-66 (England and Scotland)"** and **"1965 (Argentina)"**. Each has a line
   in the words of the day: "Substitutes for the injured, no maximum wage, the manager picks the side".
2. World step: the LEAGUE_DETAIL presets with W65-11 tiers. England 4 divisions and Scotland 2 are Full. Argentina is
   Full in its own start (Q1 decides the cross-starts). Club step: 92 + 37 (or 18 + B/C/D) clubs. Each has strength
   stars, ground and capacity, balance in its own money and a "why" line ("generated squad, research pending").
3. Day 1: the post is **Manager** (Argentina: **Director técnico**, under the comisión). The first letters are the
   board's budget, the **League Cup entry letter** (accept or decline, with the clubs that declined in history named in
   the why line) and a **"Laws of 1965-66"** summary (substitutes, deadline, points, goal average).
4. Team sheet: the shapes of the day with era labels ("4-2-4, the Brazilian way, 1958 *(verify)*"), positions in
   1960s words (centre-half, left-back, wing-half / midfield, striker), a bench of one.
5. Watch screen (ECS): a **Substitute** button that is active at a dead ball when the laws allow it. In 1965-66 England
   that means an injured man only, so the button is greyed out with a why line otherwise.
6. Fixtures: a full season calendar (Saturdays, Boxing Day and Easter, League Cup midweek). It is generated, never
   copied from real results (D17).

## 3. Starting point (from the review, 6 Dec)
| Piece | State | Gap |
|---|---|---|
| `gamedata/season-1965-66/pack.json` | follow-on pack, `startSeasons: []`, 61 clubs, no men | becomes a start pack |
| Staged squads `staging/seasons/1965-66/squads.json` | 55 clubs: Div 1 22, Div 2 17, Scotland 7, a few cup XIs | Div 3-4 (48) and 30 Scottish clubs empty |
| Strength, banded fill | RP-14, RP-15 not run | needed for every generated man |
| Results 1965-66 | England 4 divisions (undated), Scotland dated, Argentina A dated, B partly | reference only (D17) |
| People, grounds, money | RP-17a running; RP-30, RP-31 not run | placeholder until they land |
| Competitions data | C2-18a-d merged: 4+2 divisions, FA Cup, League Cup, Charity Shield, SC, SLC, ARG B/C/D | calendars and opt-in not built |
| `NewCareerBuilder` (`system/newgame`) | MGR-10 rungs at a later start | has never built a 4+2-division, 2-country start |
| `Position`, `TeamShape` (`data/`) | 2-3-5 era, ends at W-M | no 1960s positions or shapes |
| `SubstitutionSystem` (`match/ecs/body`) | bench + injury/keeper subs | no player command at a stoppage |

## 4. Track A rules
- **Strength:** `tools/data/club_strength.py` (RESEARCH_PLAN_1965 §4 steps 1-2). Elo in round order over England's
  results with home/away symmetry for undated rows, and Scotland in date order. Divisions are joined by the mover gap.
  Output `staging/proposed/club_strength_1965-66.json`. It sets the band of generated men and the AI team level only,
  and never moves a man with confidence ≥ 0.5 (D73 Q1).
- **Fill:** `gen_fill.py --strength` gives a generated squad of 16 at L1, key centre `9 + 10 * percentile`, with
  positions in the v2 vocabulary (TAC65-01) and labelled `generated`. Sourced men always come first.
- **People:** the top post from RP-17a, otherwise generated with the club's rung (MGR-10). Chairmen and directors are
  generated (`placeholder`) until a research card lands.
- **Grounds and money:** capacity, floodlights and opening balance by division and strength band (`placeholder`),
  replaced row by row by RP-30/31. Wage bills come from `wages.json` 1961-66 bands (ECO-11) and are in £.
- **Calendar (D17):** every live league's dates are generated from `season.json` `countryCalendars` anchors (opening
  day, closing day, holiday dates, cup round weeks), never read from results files. That includes Scotland and
  Argentina, whose results are dated. The League uses `LeagueFixtureGenerator` with no club playing twice a day and
  FA Cup Saturdays kept free. The League Cup and SLC sections get midweek dates (all League grounds lit by 1965
  *(verify)*, else the tie moves to a Saturday free date).
- **Opt-in (C2-11 `optIn`):** the League Cup is optional for the player. AI decliners come from the C2-18 data
  (`declined` list); AI clubs that are not on that list accept.

## 5. Track B rules
- **Positions v2** (`data/Position`): add `CENTRE_HALF` (data id `centre-half`, line BACK), `SWEEPER` (`libero`,
  BACK), `WING_HALF` (`wing-half`, HALF, worded "midfield" from 1965 *(placeholder)*) and `STRIKER` (`striker`,
  FORWARD). `FULL_BACK` and the 1888 values keep their ids and names. Staged position words (`defender`, `midfielder`,
  `forward`, `inside-forward`) map in `fromDataId` aliases. Saves store enum names, so old saves load as they are.
- **Shapes v2** (`data/TeamShape`): `FOUR_TWO_FOUR` (GK, FB, CH, CH, FB, WH, WH, RW, ST, ST, LW), `FOUR_THREE_THREE`,
  `FOUR_FOUR_TWO`, `CATENACCIO` (label `1-4-3-2`, a SWEEPER behind four). Each has a matching ECS `Shape` with the same
  label and slots (`TeamShapeTests`). The era gates (`from`, country scope) and labels go in `tactics/options.json`
  through `TacticEra.shapesOffered`. Dates are `placeholder` until RP-40.
- **The sheet across eras:** a man's season position fits the new slot (a 1925 half-back is a wing-half; a full-back as
  centre-half gets the TAC-07 position penalty). AI committees pick only shapes the era offers, so no 2-3-5 appears in
  a 1965 AI sheet. Careers before 1958 see no new shape.
- **Substitutes at a stoppage:** a player order is a **logged command** (replay-safe, `EcsDeterminismGuardTest`). It
  is applied at the next dead ball by `SubstitutionSystem` under `EraRules.at(date, country, competition)` (injury only
  in 1965-66 England, tactical from 1967-68, Scotland from 13 Aug 1966). A refused order gets a report line (FIX-UI65
  pattern). The instant path keeps the interval row.
- **CAL-65 (advisory, D17):** test code reads `results_1965-66_*.csv` for goals per game and home share. It runs
  seeded 1965 sides on ECS and instant and **reports only**. It never fails a build and never tunes (no early
  calibration).

## 6. Track Argentina rules
- Pack `gamedata/season-1965` (calendar year, `start` 1 Jan 1965), `startSeasons ["1965"]`. Primera A has 18 clubs
  *(verify)*, sourced squads where RP-09 landed and banded fill otherwise. B, C and D are club records at L1 with
  generated squads (D73 Q6).
- World: built on START65's builder with the W65-13 tier switch (Argentina T1, digest retired in this pack). Rollover
  1 Jan 1966 runs the dated rules: no relegation 1963-66 and promotion from B into a 20-club 1966 Primera *(verify)*,
  through a PyramidSeason `expand` link. The 1966 club list is a test reference only.
- Money: the clubs keep their books in m$n at the 1965 rate (FIX-ECORATE, ~481 per £), with m$n wage bands (ECO-11)
  and monthly socio dues indexed to prices (ECO-15). The Argentine price curve stays `placeholder`.
- Club government: the comisión directiva (MGR-04) with MGR-12 elections on their dates, under the director técnico
  rung (1950). English text by default (D71 Q7).

## 7. Placeholders (D30, listed in PLACEHOLDERS by the PM)
Club strength for any club with fewer than 20 results; every generated man; chairmen and directors; capacities,
floodlights, opening balances and wage bills without RP-30/31; calendar anchors without RP-37/38; shape dates and
era labels without RP-40; position words "midfield"/"striker" by date; instant multipliers for the new shapes; ECS
anchors and duties for the new shapes; Argentine socio counts and dues; Primera 1965/66 sizes until verified.

## 8. Cards
Each card is ≤45 minutes of lane work, on Sonnet unless marked **Opus**. Every card adds its unit tests and a headless
layout or flow test for any screen it touches (D46). New text goes in `mods/language/fragments/en_uk/<CARD>.properties`.

### Track A: START65
| Id | Title (scope) | Size | Depends | Done check |
|---|---|---|---|---|
| START65-01 | Club strength England + Scotland (= RP-14): `tools/data/club_strength.py`, `test_club_strength.py`, output in `staging/proposed/` | M | RP-01, RP-06 (merged) | 92 + 37 clubs rated; Spearman flag against evidence XIs printed |
| START65-02 | Banded fill + tier profiles (= RP-15): `gen_fill.py --strength`, `pack_gate.py` T1 L1/L2 and `AI` profiles | M | 01 | a Div 4 club's generated XI averages below a Div 1 club's; `pack_gate 1965-66 --level L1` reports |
| START65-03 | Fill run: generated squads to 16 for the clubs without (Eng Div 2 gaps, Div 3-4, Scotland), staging only | S | 02, TAC65-01 | every T1 club ≥ 16 men with v2 positions; G1 at L1 passes |
| START65-04 | People: managers from RP-17a, generated top posts and chairmen elsewhere; `staging/people.json` | S | RP-17a or placeholder | every club has a top post and a chairman, each sourced or labelled |
| START65-05 | Grounds 1965: capacity and floodlights by band, `fill_grounds.py --season 1965-66` | S | 01 | 129 grounds with capacity and floodlight flag; RP-30 rows override |
| START65-06 | Opening money: `economy_build.py` 1965-66 balances, wage bills, `contracts.json` bands (ECO-11) | S | 01 | every club has a positive £ balance and a wage bill in band; validate 0 errors |
| START65-07 | Start pack: `build_start_pack.py --season 1965-66` into `gamedata/season-1965-66`, `startSeasons ["1965-66"]`, `assign_ids.py` | M | 03-06 | validate + touched pytest green; New Game lists the card (`NewCareerScreenLayoutTest` count +1) |
| START65-08 | World build, leagues: `NewCareerBuilder` + `AuthorityManager` build 4 + 2 divisions, FL/SFL/FA/SFA bodies, both Full | M | 07 | headless builder test: 129 clubs, each in its division, both pyramids roll over |
| START65-09 | World build, clubs: rungs (MGR-10), balances, staff posts, contracts and the AI side the same (D31) | S | 08 | every top post is titled Manager; no club without contracts; 1888 goldens identical |
| START65-10 | League calendar: generated 1965-66 dates for 4 divisions from `season.json` anchors (`LeagueFixtureGenerator`, `SeasonCalendar`) | M | 08 | 46/42 games per club, no double days, FA Cup Saturdays free; no results file read (guard test) |
| START65-11 | Cup calendars: League Cup midweek rounds, SLC section dates, clash check across the 3 cups (`CompetitionScheduler`) | S | 10 | every tie dated; none clashes with a League date of either club |
| START65-12 | League Cup opt-in letter (C2-11 `optIn`): `engine/cup/CupEntry`, letter + why line, AI from `declined` | S | 08 | decline removes the club from the draw; headless letter test |
| START65-13 | Laws of the season: New Game card line + day-1 "Laws of 1965-66" letter from `EraRules` | S | 07 | headless layout test of card and letter; nothing new in 1888 |
| START65-14 | Dry run + first kick-off (= RP-36): `pack_gate` report; `NewGame1965HeadlessTest` builds, advances to the first match, plays it on instant and on ECS | S | 09-12 | test green; slow season bot added for Jenkins only (`@Tag("slow")`) |

### Track B: TAC65
| Id | Title (scope) | Size | Depends | Done check |
|---|---|---|---|---|
| TAC65-01 | Position v2: `data/Position` new values, data ids, `fromDataId` aliases, era labels, `validate.py` vocabulary | S | - | old saves load; 1888 squads parse the same; alias table tested |
| TAC65-02 | TeamShape v2: four shapes in `data/TeamShape` and ECS `match/ecs/body/Shape` (labels and slots only) | S | 01 | `TeamShapeTests` slot parity; `fromLabel` round trip; SAVE_VERSION unchanged (names stored) |
| TAC65-03 | Era gates + instant: `tactics/options.json` shape steps with `from`/country, `TacticEra.shapesOffered`, instant multipliers (`placeholder`) | M | 02 | 1888-1957 offers unchanged (test); 1965 England offers the four; one effect test per shape |
| TAC65-04 | Sheet fit: auto-pick and AI committee map men to v2 slots, TAC-07 position penalty, `usualPick` by era | M | 03 | a 1925 squad fills a 4-2-4 sensibly; no 2-3-5 in a 1965 AI sheet; tactic sheet headless test |
| TAC65-05 | **Opus** ECS anchors for 4-2-4, 4-3-3, 4-4-2: spots per phase, duties, `brains.json` marking; engine version bump | M | 02 | `EcsDeterminismGuardTest`; contract test; a 4-4-2 shows more midfield touches than 4-2-4 |
| TAC65-06 | **Opus** ECS catenaccio: libero behind the line, man-marking stoppers, `markingSweeper` knob | M | 05 | effect test: fewer through balls conceded, fewer goals scored; determinism guard |
| TAC65-07 | AI identities 1965: dated `from` in `tactics/identities.json`, `ClubIdentities` reads by date, unknown clubs pick among era shapes | S | 03, RP-40 or placeholder | every 1965 T1 AI club has an era shape; 1888 identities identical |
| TAC65-08 | **Opus** Sub command, engine: logged order, applied at the next dead ball by `SubstitutionSystem`, `EraRules` check | M | - | replay of a seeded match with an order is bit-identical; illegal order refused with a line |
| TAC65-09 | Sub command, UI: Substitute button in `MatchWatchView`/`WatchMenTable`, greyed out with a why line when the laws forbid | S | 08 | headless watch layout test; the order reaches the engine |
| TAC65-10 | AI booked-man trigger (§6.4 deferred): from 1967-68, the AI takes off a man whose name was taken (instant + ECS) | S | 08 | AI test per engine; 1965-66 unchanged (injury only) |
| TAC65-11 | 1965 tactics book words: era wording for every setting + "Full-backs: Stay / Overlap" step (`placeholder`), `PeriodWordsGuard` | S | 03 | guard green; 1888 words unchanged |
| TAC65-12 | CAL-65 advisory (test code, D17): goals/game and home share vs `results_1965-66_*.csv`, ECS + instant, report only | S | 05 | report printed, test never fails, `@Tag("slow")` |
| TAC65-13 | Preview + hub: `MatchPreviewScreenTable`/`MatchHub` show the new shapes and positions; headless layout at 1965 | S | 04 | layout test fits 730 px; no clipped labels (WrapLabel) |

### Track Argentina: ARG65
| Id | Title (scope) | Size | Depends | Done check |
|---|---|---|---|---|
| ARG65-01 | Strength Argentina 1965: `club_strength.py` on Primera (dated), B (results), C/D (tables) | S | START65-01 | A + B + C + D clubs rated, method per row |
| ARG65-02 | Fill run Argentina: banded squads to 16 for A gaps and B/C/D (D73 Q6), Spanish name pool | S | 01, START65-02 | every club ≥ 16 men; G1 L2 for A, L1 for B/C/D reported |
| ARG65-03 | People, grounds, money: RP-17a ARG managers, generated comisión presidents, m$n balances, socio counts (`placeholder`) | M | 02 | every club has a DT and a president, balance in m$n; validate 0 errors |
| ARG65-04 | Start pack `gamedata/season-1965`, `startSeasons ["1965"]`, calendar-year `countryCalendars`, `assign_ids.py` | M | 03 | New Game lists "1965 (Argentina)"; layout test count +1 |
| ARG65-05 | World build: START65-08 path with the W65-13 tier switch, Primera A playable, B/C/D Full, AFA body | M | 04, START65-08 | headless builder: AFA divisions live; digest off for Argentina in this pack |
| ARG65-06 | Calendar 1965: generated dates for A-D from anchors (calendar year, winter break), no results read | S | 05, START65-10 | every club's games dated Jan-Dec 1965; guard test |
| ARG65-07 | Rollover 1965 → 1966: no relegation, promotion from B, Primera 18 → 20 by `expand` link | S | 06 | 1966 Primera has 20 clubs, matching the reference list in test code |
| ARG65-08 | Books + comisión: m$n ledgers, monthly dues, MGR-12 election dates; New Game card line | S | 05 | first-month books balance in m$n; election letter on its date |
| ARG65-09 | First kick-off: `NewGame1965ArgentinaHeadlessTest` to the first Primera match, instant + ECS | S | 06-08 | test green; slow bot season for Jenkins only |

**Totals:** Track A 14 cards, Track B 13, Argentina 9 (36). Order: TAC65-01/02 and START65-01 first (no
dependencies between them). A and B run in parallel; ARG65 starts once START65-08 is merged.

## 9. Research needs (start now; ids from RESEARCH_PLAN_1965 §8, new ones proposed for PLAN.md)
| Need | RP card | State | Feeds |
|---|---|---|---|
| England Div 3-4 results | RP-01 | merged | START65-01 |
| Scotland results, cups | RP-06, RP-16a | merged | START65-01, -11 |
| England Div 3-4 squads (48 clubs) | RP-05 | not run | START65-03 (raises the sourced share; L1 doesn't need it) |
| Scotland: the 30 clubs without squads | RP-07c *(new)* | not run (RP-07b rejected: name matching) | START65-03 |
| Births/positions sweep for T1 men | RP-35 | not run | START65-03, ARG65-02, TAC65-01 aliases |
| Managers at the 1965-66 start (ENG, SCO, ARG) | RP-17a | running | START65-04, ARG65-03 |
| Chairmen, comisión presidents, secretaries | RP-17c | folded 6 Dec (7 ARG presidents; no ENG/SCO chairmen found, generated stand) | START65-04, ARG65-03 |
| T1 grounds: 1965 capacities, floodlights | RP-30 | not run | START65-05, ARG65-03 |
| T1 money anchors: wages, prices, pools, balances | RP-31 | not run | START65-06, ARG65-03 |
| 1965-66 calendar anchors England: opening day, Boxing Day, Easter, League Cup round weeks | RP-37 *(new)* | not run | START65-10, -11 |
| Argentina 1965 calendar anchors + Primera sizes 1965/66, promotion from B | RP-38 *(new)* | not run | ARG65-06, -07 |
| Argentina Primera 1965 squads (17 clubs beyond Boca) | RP-09b *(new)* | RP-09 part | ARG65-02 |
| Argentina Primera B squads | RP-13 | not run | ARG65-02 |
| Argentina C/D clubs | RP-11 | pushed, fold held | ARG65-01, -04 |
| Argentine socio counts and dues 1965 | RP-39 *(new)* | not run | ARG65-03, -08 |
| 1960s shapes: dates in England/Scotland/Argentina, which clubs played what in 1965-66 | RP-40 *(new)* | not run | TAC65-03, -07, -11 |
| Start-pack dry run | RP-36 | = START65-14 | - |

## 10. Open questions for the producer (recommended first)
| # | Question | A (recommended) | Others |
|---|---|---|---|
| Q1 | Which pyramids run Full in each start? | **A** the start's own country pyramids Full; the other T1 pyramids Quick (LD-04), with the World step able to raise them | B: all three T1 pyramids Full in every 1965 career (WORLD_1965 S4, slower New Game); C: the others digest only |
| Q2 | Squad size of generated fill at L1 | **A** 16 men (as the 1893 pack) | B: 20 (closer to a 1965 squad, more generated men); C: 11 |
| Q3 | Shapes the AI may pick in 1965 England | **A** 4-2-4, 4-3-3 and W-M holdovers by identity; 4-4-2 only from 1966-67 *(verify)* | B: all four from day 1; C: 4-2-4 only |
| Q4 | When does the 1965-66 card appear in New Game? | **A** once START65-14 and TAC65-04 are both merged (the review: a 1965 start in 2-3-5 breaks era truth on the first sheet); A's data work lands meanwhile | B: as soon as START65-14 is green, offering W-M until B lands |
| Q5 | Europe for the 1965 champion | **A** none yet: the qualification letter says "entry not yet in this game" until Path C | B: start CONT-01 now in parallel; C: hide the champion's qualification line |
