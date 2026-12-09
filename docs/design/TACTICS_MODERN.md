# Tactics for the modern game (TAC66-DSN)

Design only, 8 Dec 2026, producer's go ("is the modern-game tactical engine working? what is still missing?").
Base: `ws/pm-1965b` (POS-a/b/c places). Builds on [TACTICS.md](TACTICS.md) (Tactics Core, D59) and
[START_1965.md](START_1965.md) track B (TAC65). Every number here is a **placeholder** (D30). A new country or era is
data only (D80): every gate below is a dated row with an optional country, read through `CountryContext`.

## 0. The answer in short
**Working (read from code):**
- The 1958-70 shapes 4-2-4, 4-3-3, 4-4-2 and catenaccio (`match/ecs/body/Shape`) carry ECS anchors: each slot has a
  `Shape.Duty` (HOLD, STAY, PUSH, OVERLAP, LINK, WIDE, LEAD, SWEEP, MARK, SCREEN) that moves its spot per phase.
  `UnitDefence` picks the marking table: `markingModern`, or `markingSweeper` for the libero (`SweeperKnobs`).
- Gates by season and country (`fromSeason`, `countryFrom` in `tactics/options.json`; `TacticEra.committeeShapes`),
  modern words (`TacticWords`, `_modern` keys), places (`Places`, `PlaceWords`, `ClubShape`), substitutes (TAC65-08/10),
  dated AI identities (TAC65-07), the captain's book, the ledger, GP-05a results per shape, the CAL-65 advisory.

**Missing (each one checked in code):**
1. **The team settings are the 1888 sixteen with new words.** Only `fullBacks` (Stay/Overlap) was added, and on ECS
   it does nothing: its steps have no knob, and the full backs' duty is fixed by the shape (`Anchors.of(...)` in
   `Shape.java`). So "Overlap" in a 4-2-4 and "Stay" in a 4-4-2 change only the instant multipliers. **This is a bug
   (D31): card TAC66-01 fixes it first.**
2. **No orders per man.** `Tactic.notes` maps a `Position` to one of 7 place notes, and all of them are for 1888
   positions. None fits CENTRE_HALF, WING_HALF, STRIKER or SWEEPER, so a 1965 sheet has no notes it can use. Duties
   are a Java enum per shape and cannot be changed per man. `TacticKnobs.byPosition` is keyed by position, so the two
   full backs or the two strikers cannot get different orders.
3. **No tempo, no counter-attack against build-up, no time-wasting.** Pressing is a count of extra chasers
   (`extraChasers`), with no zone. The offside trap (`backs:offsideTrap`, from 1907) is a static high line plus a fixed
   jitter (`OffBallRole`, `LINE_NOISE_M`, `LINE_BEAT_TICKS`). There is no step-up together on a trigger.
4. **Set pieces:** only the penalty taker is named (`TeamSheet.penaltyTakerId`). Corner and free-kick takers are a
   class of men (`setPieces`: half-backs, best kicker, specialist). Throw-ins go to the nearest outfielder. There are
   no routines.
5. **AI:** an unknown club's shape is a seeded draw (`AiTactics.eraShape`). The manager traits of GP-09a
   (`BoardTraits.MANAGER`: youth-minded, cautious, attacking, wheeler-dealer) are not read by `AiTactics`. No AI club
   writes a captain's book. In-match, the AI reacts through `Captain.stance` (hold or attack, by score and minute), one
   of the 7 1888 `TeamInstruction`s, and `InstantSubstitutes.tactical`.
6. **Gates ignore Living History.** At run time `TacticEra` reads `fromSeason` integers. `eraFrom` (the event id) is
   only checked by `validate.py`, so a schedule that moves the 1907 offside law does not move the trap's gate. The laws
   already take one rules read for both engines (`EraRules.matchAt`, INST-PAR); the tactic gates do not use it.
7. **Watched against unwatched: the number is missing, not a measured gap (FUT-05 RULES F11).** Since ENG-30HZ,
   `ticks.json` has a single `watched` clock, and `MatchSimulator.watch` uses the same stream as `compute` (E-21f).
   `Cal65AdvisoryTest` drains `EcsMatchEngineAdapter.watch` headless. Nothing tests the path the screen takes:
   `FuttoboruGameEngine.startWatch`, then `WatchSession`, then `apply`.

## 1. Team instructions, dated as data
**Rule:** extend the one catalogue (`tactics/options.json`). Do not start a second book. Each new setting or step
carries `fromSeason` and `countryFrom`, plus `eraFrom` where a law is the gate. The **first step of every setting is
neutral** (knob 0, multipliers 1), so a sheet that never touches it plays bit for bit. A setting with `fromSeason` is
hidden before that season (the existing `TacticWords` rule), so 1888 sheets never see it. Where a setting already
exists, it keeps its id (the save stores ids) and gains steps and `_modern` words.

| Setting (id) | Steps, neutral first | ECS (section 3) | Instant | Counter or cost | Gate (placeholder) |
|---|---|---|---|---|---|
| Pressing (`closing`, existing) | Wait; Go to the man; **Press in their half** (new) | `extraChasers` + new `pressFromM` (closing down starts only past this depth) | defence +, second half - | fatigue; a ball over the press | new step 1958, `countryFrom` per RP-40 |
| Line height (`backs`, existing) | Usual; Deep; High; Offside trap | `lineBiasM` (exists) | as today | pace over the top | as today; modern words |
| **Offside trap, back four** (`backs:offsideTrap`) | the existing step gets a second meaning for a back four | new `trapStep`: the four step up together on a trigger (their back pass, our clearance), called by the line's leader; misstep by cohesion (TAC-08) | variance + | a late man plays them on; a runner from deep | back four (an anchored shape with 2 centre halves) and 1925+ offside; static 1907 form kept for the old shapes |
| **Marking** (`defence`, existing) | Independent / Zonal (modern word); Combined / Man for man; **Mixed** (new) | `markWeight` (exists; zonal is negative) and duty radius | defence and variance | man for man pulled out of place; zonal beaten between men | new step 1958 |
| **Tempo** (`tempo`, new) | Usual; Patient; Quick | new `tempo`: time on the ball before the pass, short-pass bias, through-ball risk | variance + for quick, - for patient | quick gives the ball away; patient lets them set | 1958 |
| Width (`wings`, existing) | As it comes; Wide; Narrow; Switch | `spreadAttack`, `lateralPull`, `wingerWidth` (exists, used for fog) | as today | as today | modern words |
| **Transition** (`transition`, new) | As it comes; Build it up; Counter | new `counterS`: after winning the ball, a window where long and through balls weigh more and forwards start runs sooner; build-up raises `shortPassBiasM` | counter: attack + against a high line (counter table) | counter loses the ball more; build-up is slow against a deep side | 1958 |
| **When ahead** (`leadPlay`, new) | Play on; Keep the ball; Waste time | the captain's HOLD stance (exists) plus new `keepBall` (short and safe passes, fewer shots) and `restartDelayS` (slower dead balls) | condition `ahead` (new): second-half variance down, attack down | referee adds time (added time from 1898, RULE-EFF2); caution where the era takes names | keep: always; waste: 1958 placeholder |
| **Set pieces** (`setPieces`, existing, plus `corners`, `freeKicks`, `throwIns`, new) | taker class as today; corners: Near post / Far post / Short; free kicks: Shoot / Cross / Work it; throw-ins: Short / Long throw | `SetPieceRole` behaviour-tree pick (`engine/trees/*.json`): the routine picks the tree; named takers (section 2) | small attack + by the taker's rating | short corner gives a counter; long throw needs a thrower | penalties from 1891 (era event); direct free kick from 1903; long throw 1958 placeholder |

Out of the modern sheet: `toss`, `rushKeeper`, `keeperBall` and `forwards` keep their 1888 steps. They are hidden
on the modern sheet by the existing hide-other-book rule, unless the tactic holds one.

## 2. Roles and orders per place
**Model:** a role is set on a **slot of the tactic's shape**, not on a man, so a tactic stays reusable. Orders about a
named man, which depend on the opponent, sit on the match's team sheet.
- `tactics/roles.json` (new data): `id`, `places` (the place ids of `era/positions.json`: rb, cb, dm, cm, am, wingers,
  cf...; classic ids allowed), `fromSeason`/`countryFrom`, `ecs` {`duty` (a `Shape.Duty`), `knobs` (per-man deltas),
  `profile` (a `brains.json` profile key), `plans`}, `instant` {attack, defence}, `skills` (fit, as in
  `positions.json`), word keys, `source`.
- `Tactic.roles`: slot index -> role id (optional, sparse). `TeamSheet.manOrders`: {slot, order, targetPersonId}
  (optional). Both are frozen with the sheet at kick-off.

| Role (places) | ECS mapping | Cost |
|---|---|---|
| Stay back / Push on / Overlap (rb, lb) | duty STAY / PUSH / OVERLAP (exist) | space behind him |
| Stopper / Cover (cb) | MARK (tight, `SweeperKnobs` stopper values) / HOLD | stopper pulled out of the line |
| Sweeper, libero (cb) | SWEEP: no man to mark, sweeps behind the line (exists, `sweep()`); allowed in any back line, not only catenaccio | one marker fewer |
| Ball-winner (dm) | SCREEN plus a per-man chaser flag (new knob `chaser`: he is the first to close down in his zone) | fouls, fatigue |
| Holding / Link (dm, cm) | HOLD / LINK (exist) | none |
| Playmaker (cm, am) | new knob `outletWeight`: team-mates' passes prefer him; he takes no marking duty in `UnitDefence` | his man is free going the other way |
| Free role (am, cf) | new duty FREE: lower anchor weight, drifts to the ball side, no duty | shape holes |
| Target man (cf) | LEAD plus new knob `targetWeight` on long balls and crosses aimed at him; a heading profile | the ball sticks only if he wins it |
| Winger: hug the line / cut inside (rw, lw) | WIDE with width 1.2 and `crossEarly` - / width 0.7, dribble toward goal, `wShot` + | crosses or shots, not both |
| Mark a named man (any outfielder; sheet order) | `UnitDefence` gives him that man before the table (as `stopperDuty` does for the third back), with the stopper radius and weight | his own place is left open |

The 1888 place notes stay for the classic places. On a modern set the panel shows roles instead (the
`positions.json` set decides which).

## 3. How each order maps
**3a. ECS.** New `TacticKnobs.Knob` values are appended after the current ones, so the old ordinals and hashes hold:
`pressFromM`, `trapStep`, `tempo`, `counterS`, `keepBall`, `restartDelayS`, `chaser`, `outletWeight`,
`targetWeight`. Each is neutral at 0. Per-man values move from `byPosition` to **by slot** (11 entries, filled from
the position notes, so old tactics give the same arrays); they are mixed into the hash under a new key only when a
role is set. `TeamTacticsComponent` gets `Anchors.with(slot, duty)` overrides. A role may name its own `brains.json`
profile (lookup by role before line and style). Every ECS card bumps `ENGINE_VERSION`, and older matches stop
offering watch-again (`matchesRecord`), as today.

**3b. Instant (one rules read, INST-PAR).** The `TacticCompiler` effect is unchanged in form. New steps add
multipliers within `instantCap` (0.08), condition factors (new `ahead`, read at the interval as
`CaptainsBooks.atInterval` does) and counter-table rows (counter against a high line, overlap against no wingers).
Roles add small multipliers scaled by the man's fit. The gates (both engines) go through the same scoped era read as
the laws: `TacticContext` takes `EraRules.matchAt(date, competition, country)`. A step with `eraFrom` opens on that
event's day in the career's schedule; `fromSeason` stays the fallback for steps without an event.

**3c. AI (D31).** Before the match:
- The identity's steps are fixed. The **manager trait** fills only the settings the identity leaves at the default
  (data: `tactics/leanings.json`, trait -> step weights). Cautious: deep line, keep the ball, counter. Attacking: press
  in their half, quick, overlap. Youth-minded: quick tempo. Wheeler-dealer: none.
- The counters work as today.
- Roles come from the men's skills against the role `skills`.
- A named marker goes on their danger man (perceived through `ClubJudges`) when he rates clearly above the rest.

In the match: the AI writes a **captain's book** from its trait. Chasing: press, quick, build-up, from 60' when
behind. Holding: keep the ball, deep line, from 70' when ahead. It plays through the existing `CaptainBook` and, from
1934, the touchline voice. Substitutes follow `InstantSubstitutes.tactical`. This retires the hard-wired 1888 order
pick for modern sides.

## 4. Words, stars, why lines, results
- The sheet shows the words of the era for each setting and role. Stars (D46) come from `PerceptionStars`, spread by
  the observer (coach or manager):
  - **Fit**: the men suit it. A high press needs forwards' endurance; a trap needs the centre backs' pace and
    cohesion; a quick tempo needs passing; a role needs its `skills`.
  - **Risk.**
  - **Complexity**: each non-default step and each role.
  - **Familiarity** (TAC-06).
- **Why lines** from plain rules in `TacticSheetView`: "A high line with slow centre backs: a ball over the top will
  find them." "Wasting time with a referee who adds it on gains little." The report adds `MatchWhy` lines per
  instruction: "their press won the ball 11 times in our half", "caught offside 7 times by the trap".
- **Results per instruction** (extends GP-05a `ShapeRecords`): P W D L, goals, and "since you changed" for each
  setting:step in force. ECS counts, recorded only while the step is in force:
  - press: ball won in their half;
  - trap: offsides won and trap beaten;
  - counter: shots within 10 s of winning the ball;
  - when ahead: dead-ball minutes.

  These are new optional `MatchStats` counts. Data only: nothing feeds back into a match.

## 5. CAL-WATCH: the watched match scores as the unwatched one
1. **Parity (TAC66-02, Opus):** about 6 seeded fixtures: 1888 League, 1965 Div 1, 1965 with fog, a cup tie with a
   substitute, Argentina 1965, and a sheet using a new step. Play each twice:
   - through the day loop (`matches.simulate` / `compute`, then `apply`);
   - through `startWatch`, ticking the `WatchSession` as the screen does (frame-paced steps, the interval stop, the
     human side's talk left to the AI), then `finishWatch`.

   Assert the same `Match` record: score, scorers, event log, orders, tick profile, stats and injuries. Any difference
   is a bug fixed in that lane (D31). Likely suspects:
   - state read at `prepare` time before the day's step (AI counter pick, understanding readings);
   - `MatchEngines.watchEngine()` built apart from the compute engine;
   - a view or sound pass writing to the world.
2. **Advisory (TAC66-15):** `Cal65AdvisoryTest -Dcal65.ecsPath=screen` drives that same session for 120 fixtures per
   league. It reports the matches whose record differs from the unwatched path (should be 0). It also reports goals per
   game, H/D/A and the histogram with a scripted manager giving common orders (chase from 60' when behind, keep the
   ball from 75' when ahead), against the AI captain. Report only, nightly (D81).

## 6. Era gating: 1888 keeps its book
- Every new setting, step and role is a data row with `fromSeason`/`countryFrom` (and `eraFrom`), hidden before its
  day. No era year or country literal goes into Java (guard 10).
- Neutral defaults and appended knobs mean a classic tactic compiles to the same `TacticEffect` and hashes the same.
  Each card adds one test: the 1888 presets compile identically, and a seeded 1888 match's event log is unchanged.
- Roles exist only on a modern place set (`positions.json`). In-match orders: the classic book keeps the 7
  `TeamInstruction` ordinals. The modern book orders any step through a new appended `MatchCommand.Kind.STEP` (arg =
  a stable step index from the catalogue), so old order logs replay.
- The anachronism world option lifts the gates as it does today, and nothing else.

## 7. Save fields and migration
- **New optional fields:** `Tactic.roles`, `TeamSheet.manOrders`, `TeamSheet.setPieceTakers` (corner left and right,
  free kick, long throw; the penalty taker exists), and `SaveGame` per-step records (packed, beside `ShapeRecords`).
  New settings ride in the existing sparse `Tactic.settings`. Optional fields need **no `SAVE_VERSION` bump** (stays
  14).
- **`MatchCommand.Kind.STEP`** is appended to the enum; old logs decode as before.
- **`fullBacks` fix:** a new neutral default `asShape` (the shape's own duty). `stay`, `push` and `overlap` override the
  full backs' duty. A save holding `overlap` now really overlaps, so 1965 seeded goldens that use it move: re-pin them
  in that card (D31).
- **Shape change:** when a tactic's shape changes, the roles of slots whose line changed are dropped (at edit time, no
  load step).
- **Test:** a v14 save from `src/test/resources/saves` loads and plays its pinned digest.

## 8. Cards (build order, each under 45 min)
| Card | What | Model | Depends |
|---|---|---|---|
| TAC66-01 | **Bug:** `fullBacks` does nothing on ECS. Add the `asShape` default; stay/push/overlap set the full backs' duty through an anchors override; effect test; re-pin | Opus | - |
| TAC66-02 | CAL-WATCH parity test, screen path against compute (section 5.1); fix what it finds | Opus | - |
| TAC66-03 | Gates through `EraRules.matchAt` (`eraFrom` read at run time, `fromSeason` fallback); 1888 identical test | Sonnet | - |
| TAC66-04 | Catalogue rows: tempo, transition, leadPlay, the press step, marking Mixed, routines; `needsEngine` until each ECS card; words in a fragment; instant multipliers, `ahead` condition; validate + `test_tactics.py` | Sonnet | 03 |
| TAC66-05 | ECS tempo + transition (`tempo`, `counterS`); effect test (passes per possession, shots after a win) | Opus | 04 |
| TAC66-06 | ECS press zone (`pressFromM`); effect test (ball won in their half) | Opus | 04 |
| TAC66-07 | ECS back-four trap step-up (`trapStep`, trigger, leader, cohesion misstep); effect test (offsides won, trap beaten) | Opus | 04 |
| TAC66-08 | ECS when ahead (`keepBall`, `restartDelayS`, added time takes part back); effect test (dead-ball minutes) | Opus | 04 |
| TAC66-09 | Roles data and model: `roles.json`, `Tactic.roles`, validate, compiled per slot (no engine yet) | Sonnet | - |
| TAC66-10 | ECS roles from existing duties (stay/push/overlap/stopper/cover/libero/holding/link/winger width), per-slot knobs | Opus | 01, 09 |
| TAC66-11 | ECS new roles: playmaker, free role, target man, ball-winner, cut inside (`outletWeight`, `targetWeight`, `chaser`, FREE) | Opus | 10 |
| TAC66-12 | Named man-marker and set-piece takers on the sheet; `UnitDefence` and `SetPieceRole` read them; routines pick the tree | Opus | 04 |
| TAC66-13 | Modern tactics sheet: instruction groups, a role per slot on the pitch diagram, takers, words and stars, why lines; headless layout test | Sonnet | 09, 12 |
| TAC66-14 | In-match modern orders: `MatchCommand.Kind.STEP`, watch dock lists the book's steps; instant reads them at the interval | Opus | 04 |
| TAC66-15 | CAL-WATCH advisory on the screen path (section 5.2), nightly report | Sonnet | 02 |
| TAC66-16 | AI: `leanings.json` by manager trait, roles from skills, named marker on their danger man | Sonnet | 09, 12 |
| TAC66-17 | AI captain's books from the trait (chasing/holding), both engines | Sonnet | 14, 16 |
| TAC66-18 | Results per instruction: per-step `ShapeRecords`, ECS counts, `MatchWhy` lines | Sonnet | 05-08 |
| TAC66-19 | CAL-66 advisory for the new steps in the 1965 bands, plus the dominant-strategy sweep (TAC-12) over them; report only | Sonnet | 05-11 |

## 9. Producer questions (recommended option first)

**Decided (D84, producer 2026-12-08 late night): all ten = A.** Build TAC66-02..19 in the order of section 8.
1. **Where the modern instructions live.** A: the one catalogue, new settings dated (above). B: a second
   `options_modern.json` swapped in by book. C: both, with the modern file overriding.
2. **Roles on what.** A: on the tactic's slots; named-man orders on the match sheet. B: on the man, following him
   between tactics. C: per place kind, as the 1888 notes are.
3. **The `fullBacks` fix.** A: new `asShape` default, explicit steps override (old matches bit for bit). B: the setting
   always drives the duty, re-pin 1965 goldens. C: drop the setting, roles only.
4. **The offside trap.** A: a coordinated step-up only for a back four; the 1907-style static line for the old shapes.
   B: step-up for every shape from 1907. C: keep today's static line and jitter, new words only.
5. **Time-wasting.** A: keep the ball plus slower dead balls; the referee adds part back (from 1898) and cautions where
   the era takes names. B: keep the ball only, no clock play. C: leave it out.
6. **How AI clubs pick.** A: identity first, the manager trait fills the defaults, counters as today. B: the trait
   decides everything for clubs without a sourced identity. C: today's seeded draw, extended to the new settings.
7. **In-match orders on the modern sheet.** A: any book step as an order (`Kind.STEP`); the 7 old orders stay for 1888.
   B: a short fixed list of about 8 modern orders. C: only through the captain's book plans.
8. **Set pieces.** A: named takers (corners, free kicks, penalties, long throws) and routines as settings. B: taker
   class as today, plus routines. C: named takers, no routines.
9. **The CAL-WATCH bar.** A: the same fixture gives a byte-identical record watched or not (any difference is a bug),
   plus the nightly advisory. B: distributions within ±0.1 goals a game. C: advisory only.
10. **Results per instruction.** A: per-step records beside GP-05a plus ECS counts. B: only the existing ledger rows
    (per tactic). C: words only, no numbers.
