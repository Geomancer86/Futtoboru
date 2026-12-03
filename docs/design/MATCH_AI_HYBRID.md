# Match AI hybrid (FUT-03 B-06H) and Football sense

Build-ready design for the hybrid player AI of the ECS match engine (B-06H, which replaces B-06) and the new visible
attribute **Football sense** (code id `footballIq`). Producer decisions of 2026-12-02 (FUT-03 round 2). Slice cards at
the end (section 12), each at most 45 minutes.

Scope: `match/ecs/ai/**` after the ENG-SPLIT lane (B-06 split: `DecisionSystem` into role classes, bit-identical) has
merged. Every number below is a design estimate, `placeholder` under D30 until a CAL pass tunes it.

## 0. Summary

| Layer | Owner | Rate | What it decides | Lands in wave |
|---|---|---|---|---|
| 1. Team phase state machine | one per side | every tick, O(1) | build-up, final third, lost the ball, defend in shape, press, set piece for/against, dead ball | "shot and save" |
| 2. Player role state machine | each player | at his think | on ball, support, receive, first defender, cover, mark, shape, recover, keeper; with minimum hold and hysteresis | "shot and save" |
| 3. On-ball utility, sticky | man on the ball | at his think | today's utility argmax plus a bonus for the current choice | "shot and save" |
| 4. Behaviour trees from JSON | dead-ball takers and positions, the keeper | at think, only when active | kick-off, throw-in, corners, free kicks, goal kick, penalty (1891+), the 1888 keeper | "team and era" with B-12, B-13 |
| 5. GOAP short plans | 3-4 men nearest the ball | at think, staggered, capped | receive-turn-pass, one-two, channel run then cross, carry to the line then cut back | "team and era" with B-09 |
| 6. Brain profiles as data | per slot line and club style | load time | holds, stickiness, utility multipliers, allowed plans, trees | from stage 1 |

Football sense scales layers 2, 3 and 5 and perception: GOAP depth 0 / 2 / 3, pass options seen 2 / 4 / all,
perception noise, re-plan speed and duty adherence. Concentration falls with fatigue (B-14 real `condition` plus the
match reserve). Low sense shows as four traits: ball-watching, fewer options seen, late reactions (worse when tired) and
era-style simplicity (the dribble and the big kick).

Delivery is staged to one end state: stage 1 (state machines plus hysteresis) in wave "shot and save"; stage 2
(behaviour trees with B-12/B-13) and stage 3 (GOAP with B-09) in wave "team and era". Each stage bumps
`ENGINE_VERSION`, re-pins the goldens and ends with its CAL pass. About 7 lane-days for the engine, plus about 2.5 for
the attribute.

## 1. What exists today (code truth at `ecs-0.18`)

- `DecisionSystem` (1650 lines) thinks at 10 Hz per player, staggered by index; far men think less on a banded clock
  (`AiParams.bandThinks`). Per think: holder exists -> anchor; dead ball -> `deadBall`; else a time-to-ball rank among
  team-mates (`ranking`, margin `rankMarginS` 0.05 s) -> rank 0 `onBall`, rank < chasers and their ball -> `press`,
  our ball -> `support`, else `defend`; the keeper has `keeper`.
- `withBall` scores shot, pass (ground, lofted, through) per team-mate, cross, clear and dribble, each with a uniform
  whim 0..0.12 from the fork `ai:decision:<index>`; the highest wins. An armed kick is kept; a dribble is re-decided
  every think. Memory between thinks: `runUntil`, `judgedSnapshot`, `believesOffside` only.
- `PerceptionSystem` keeps a ring of true snapshots `reactionTicks + 1` deep and gives every player a noisy belief of
  all 22 men and the ball; `perception` is unread.
- Determinism rules already in force: doubles, no trig, a fixed number of draws per decision, no allocation per tick,
  entity creation order, `StateHash` over `MatchSystems.HASHED_COMPONENTS`.
- Cost (watched 30 Hz, E-19d bench): Decision 4.1 us/tick, Perception 2.9, total 12.3 us/tick, 2.0 s CPU a match.

The hybrid keeps all of this as the leaves. It adds memory (state machines, plans, tree cursors) above the existing
scoring, never a second way to kick or move: every layer ends in the same `MoveCommand` and `ActionCommand`.

## 2. New components and where code goes

```
match/ecs/ai/
  brain/BrainComponent.java        per player, HashedComponent: role, since, plan, tree cursor, current utility choice
  brain/TeamPhaseComponent.java    per side, HashedComponent: phase, since, stance, possession confirm, plan board
  brain/TeamPhase.java             enum + transition function (pure)
  brain/Role.java                  enum + RoleMachine (pure transitions, hold, hysteresis)
  brain/BrainProfile.java          one profile of brains.json; BrainProfiles (loader, lookup by line + style)
  brain/Sense.java                 Football sense: effective value, the scalings of section 7 (pure functions)
  bt/BtTree.java, BtCompiler.java, BtRunner.java, BtLeaves.java   section 5
  plan/PlanState.java (long bits), PlanAction.java, Planner.java, PlanBoard.java, FootballActions.java   section 6
gamedata/core/engine/brains.json   profiles (section 4)
gamedata/core/engine/trees/*.json  behaviour trees (section 5)
```

Both components are appended to `MatchSystems.HASHED_COMPONENTS` in the slice that adds them (the golden hash moves,
results do not; section 8). `BrainComponent` is created in `AiSetup` for every player, `TeamPhaseComponent` on the team
entity next to `TeamTacticsComponent`.

`BrainComponent` fields (all primitives, fixed size, no collections):

| Field | Type | Meaning |
|---|---|---|
| `role`, `roleSince` | byte, long | current role, tick it began |
| `roleTarget` | int | marked man / covered man / plan partner, -1 none |
| `choiceIntent`, `choiceMate`, `choiceSince` | byte, int, long | current on-ball choice (for stickiness) |
| `planId`, `planStep`, `planPartner`, `planSince`, `planCheckAt` | byte, byte, int, long, long | GOAP plan in hand |
| `planSteps[3]` | byte[3] | the plan's actions |
| `btTree`, `btNode`, `btSince` | short, short, long | behaviour tree cursor, -1 none |
| `nextReview` | long | tick of his next role/plan review (sense, section 7) |

`TeamPhaseComponent` fields: `phase`, `phaseSince`, `stance` (ATTACK / BALANCED / HOLD, set by the captain),
`ownerTeam` and `ownerSince` (confirmed possession), and the plan board (2 slots: owner, partner, planId, step,
expires).

## 3. Layers 1 to 3: state machines and sticky utility (stage 1)

### 3.1 Team phase state machine (one per side)

Phases: `BUILD_UP`, `FINAL_THIRD`, `LOST_BALL`, `DEFEND_SHAPE`, `PRESS`, `SET_PIECE_FOR`, `SET_PIECE_AGAINST`,
`DEAD_BALL`.

**Confirmed possession.** `poss.lastTouchTeam` flickers on deflections. A side owns the ball once it has touched it
twice in a row or held the last touch for `possessionConfirmS` (0.4 s), or the ball is held. Only confirmed
possession moves the phase.

| From | To | Condition (side's own frame, `fwd` = ball x times attack sign) | Hold before leaving |
|---|---|---|---|
| any | `SET_PIECE_FOR` / `_AGAINST` | play stopped, restart is corner, penalty, or free kick within `setPieceRangeM` (35 m) of a goal | until in play |
| any | `DEAD_BALL` | play stopped, any other restart (kick-off, throw-in, goal kick, distant free kick) | until in play |
| `BUILD_UP` | `FINAL_THIRD` | ours, `fwd > finalThirdM + hyst` (hl/3 + 4 m) | 1.0 s |
| `FINAL_THIRD` | `BUILD_UP` | ours, `fwd < finalThirdM - hyst` | 1.0 s |
| `BUILD_UP`, `FINAL_THIRD` | `LOST_BALL` | confirmed theirs | none |
| `LOST_BALL` | `PRESS` / `DEFEND_SHAPE` | after `lostBallS` (2.5 s): `PRESS` if the ball is in their half and (instruction PRESS, a talk, or stance ATTACK); else `DEFEND_SHAPE` | 2.5 s |
| `DEFEND_SHAPE` | `PRESS` | the press condition above holds | 2.0 s |
| `PRESS` | `DEFEND_SHAPE` | ball in our half by more than 5 m, or 8 s without a regain | 2.0 s |
| any defending | `BUILD_UP` / `FINAL_THIRD` | confirmed ours (by `fwd`) | none |
| dead ball phases | the in-play phase | back in play: ours -> `BUILD_UP`/`FINAL_THIRD`, theirs -> `DEFEND_SHAPE` | none |

Transitions are checked in table order, every tick, from the laws' state and the true ball (team-level judgement is a
collective sense, not one man's belief; this is cheap and seed-free).

**Phase parameter sets.** Each phase names a set of the existing shape knobs (`shift*`, `pushAttackM`, `dropDefendM`,
`spread*`, `markWeight`, chasers, `runStartChance`) in `brains.json` (`phases` block). Stage 1 ships every set equal
to today's values, so slice S1-03 is result-identical; CAL and B-08/B-17 then tune them per phase.

**The captain (B-17).** At each dead ball the side's AI captain (the man with the armband; `leadership`) may change
`stance` by score, minute and the opponent's phase history. Stance biases phase thresholds (ATTACK: press condition
also in our half's upper part and +3 m push; HOLD: no `PRESS`, -3 m drop). Until B-17 lands, stance stays BALANCED.
Under B-19 the stance change reaches men through the captain relay; until then it applies at once.

### 3.2 Player role state machine

Roles: `ON_BALL`, `SUPPORT`, `RECEIVE`, `FIRST_DEFENDER`, `COVER`, `MARK`, `SHAPE`, `RECOVER`, `KEEPER`.

Each think the man evaluates a **wanted role** from the same rules as today's cascade, then the machine decides
whether he may switch:

| Role | Entry (wanted when) | Leaves when | Min hold | Exit hysteresis |
|---|---|---|---|---|
| `KEEPER` | slot 0 | never in play (dead balls hand him to a tree) | - | - |
| `ON_BALL` | rank 0 (time-to-ball, today's rule), not a passenger | ball played by him, or another mate quicker by `onBallLeaveS` | none if he kicked; else 0.4 s | 0.25 s (enter margin stays 0.05 s) |
| `RECEIVE` | a pass is aimed at him, or he is a plan partner, or a run in behind (`runUntil`) | ball arrives (-> `ON_BALL`), possession lost, plan invalid, or `receiveMaxS` (2.5 s) | 0.5 s | - |
| `FIRST_DEFENDER` | theirs, rank 0 | another mate quicker by `firstLeaveS` | 0.6 s | 0.30 s |
| `COVER` | theirs, rank 1 (and chasers >= 2) | rank > 2, or promoted to `FIRST_DEFENDER` | 0.8 s | 0.30 s |
| `MARK` | theirs, back or half with an opponent within `markRadiusM` of his anchor | the marked man leaves the radius by 4 m; switch man only if a new one is closer by `markSwitchM` (3 m) | 1.5 s | 4 m / 3 m |
| `SUPPORT` | ours, not on the ball | possession lost | 1.0 s | - |
| `RECOVER` | possession just lost and he is ahead of the ball (`fwd` of him > ball + 5 m) | goal-side of the ball, or 3 s | 1.0 s | - |
| `SHAPE` | default | any other role wanted | 0.5 s | - |

Rules: a transition to `ON_BALL` from a ball arriving at his feet, possession change, dead ball and full time are
**interrupts** and ignore the hold. A man in his hold keeps executing his current role with fresh targets (he follows
the ball, he does not freeze). Ties in rank keep today's creation-order break.

**Mapping to today's code (S1-04, bit-identical):** `ON_BALL` = `onBall`, `FIRST_DEFENDER` + `COVER` = `press`
(ranks 0 and 1), `SUPPORT` = `support`, `MARK` + `SHAPE` = `defend` (blend above or below the radius), `RECEIVE` =
the run in behind, `RECOVER` = `defend` for now, `KEEPER` = `keeper`. With every hold at 0 and every hysteresis at
the enter margin, the machine reproduces today's calls exactly. S1-05 then switches holds on. B-08 later gives
`FIRST_DEFENDER` the jockey/commit choice, `COVER` the ball-goal line and `MARK` the duty table; B-07 steering serves
all of them.

### 3.3 Sticky utility on the ball

`withBall` stays the scorer. Two changes:

1. **Stickiness.** After scoring, the option equal to the current choice (same intent; for a pass, same mate; for a
   dribble, direction within 30 degrees, tested by dot product, no trig) gets `+stick` (profile, default 0.15). The
   whim draws keep their count and order, so the stream is unchanged.
2. **Dribble commitment.** A chosen dribble holds for `dribbleHoldS` (0.4 s) unless pressure rises by more than 0.3,
   a shot scores above `shotBreakU` (0.9), or the ball leaves his control. During the hold he still draws his whims
   (fixed draw count), the result is just not used.

`choiceIntent`, `choiceMate` and `choiceSince` live in `BrainComponent` (hashed).

## 4. Brain profiles as data (`gamedata/core/engine/brains.json`)

Five profiles, picked at kick-off by slot line and club style (and again when a man changes slot):

| Profile | Who | Character |
|---|---|---|
| `dribbling-forward` | forwards of a dribbling side | high dribble weight, backs up the dribbler, plans: channel run then cross, carry to the line then cut back |
| `combination-forward` | forwards of a combination side | high pass weight, offers short, plans: all four |
| `half-back` | halves | balanced, mark and cover duties, plans: receive-turn-pass, one-two |
| `back` | backs | clear weight, mark and cover, rarely `SUPPORT` upfield, no plans |
| `keeper` | slot 0 | role `KEEPER`, trees `keeper_1888` and the dead-ball trees |

```json
{
  "version": 1,
  "phases": { "BUILD_UP": { "shiftAttack": 0.55, "pushAttackM": 8 }, "PRESS": { "extraChasers": 1 } },
  "profiles": {
    "combination-forward": {
      "lines": ["FORWARD"], "style": "combination",
      "hold": { "ON_BALL": 0.4, "SUPPORT": 1.0, "MARK": 1.5 },
      "hysteresis": { "onBallLeaveS": 0.25, "firstLeaveS": 0.30, "markSwitchM": 3.0 },
      "stick": 0.15, "dribbleHoldS": 0.4,
      "utility": { "pass": 1.0, "dribble": 1.0, "shot": 1.0, "cross": 1.0, "clear": 1.0, "loft": 1.0 },
      "plans": ["receive-turn-pass", "one-two", "channel-run-cross", "carry-cutback"],
      "duty": { "trackBack": 0.0 },
      "confidence": "placeholder"
    }
  }
}
```

Utility multipliers multiply today's style factors (stage 1 ships 1.0 everywhere, so nothing moves). The loader
(`BrainProfiles`, D14 data) and `tools/data/validate.py` check: every role named in `hold` exists, plans and trees
exist, numbers are in range, every line has a profile for both styles. `PhysicsParams` carries the loaded profiles so
a test can pass its own.

## 5. Behaviour trees from JSON (stage 2, with B-12 and B-13)

Trees run fixed routines where a sequence matters more than a score: kick-off, throw-in, corner for and against, free
kick for and against (near goal, midfield, own third), goal kick, penalty for and against (1891+, `RulesProfile.penalties`),
and the 1888 keeper (holding and coming for the ball in his half). DarkBlade drives villagers with gdx-ai trees; we do
not add gdx-ai: its trees allocate and use their own text format. Ours is a small in-house runner.

**Format** (`gamedata/core/engine/trees/corner_for.json`):

```json
{
  "id": "corner_for",
  "when": { "restart": "CORNER", "side": "for" },
  "taker": { "rating": "cornerKicks", "pool": ["FORWARD", "HALF"] },
  "positions": { "near-post": [-5.5, -2.0], "far-post": [-6.0, 3.0], "edge": [-16.0, 0.0] },
  "assign": { "near-post": "best:heading", "far-post": "best:jumping", "edge": "best:longShots" },
  "taker_tree": { "seq": [
      { "act": "goToBall" },
      { "wait": { "until": "restartReady", "maxS": 6.0 } },
      { "sel": [
          { "seq": [ { "cond": "mateFree:far-post" }, { "act": "cornerTo:far-post" } ] },
          { "act": "cornerTo:near-post" } ] } ] },
  "others_tree": { "act": "holdPosition" },
  "confidence": "placeholder"
}
```

Node kinds: `seq`, `sel`, `not`, `cond`, `act`, `wait` (`s` or `until` plus `maxS`), `chance` (`p`; one draw from the
fork `ai:bt:<index>`, every time the node is evaluated). Conditions and actions are a fixed registry of Java leaves
(`BtLeaves`), each reading beliefs and the rules profile and writing only `MoveCommand`/`ActionCommand`. An unknown
leaf, position or rating fails the loader and `validate.py`. Era gates are conditions (`rules.penalties`,
`rules.keeperHandsOwnHalf`, `rules.keeperChargeProtected`, `rules.directFreeKick`), so one tree serves every season.
Positions are in the attacking side's frame (metres from the goal line, across) and mirrored by attack sign.

**Runtime.** `BtCompiler` flattens a tree at load into int arrays (kind, child start, child count, leaf id, argument
index); `BtRunner.tick(i)` resumes at `btNode` and returns RUNNING / SUCCESS / FAILURE, no recursion, no allocation.
`btTree`, `btNode` and `btSince` live in `BrainComponent` (hashed). A tree starts when its `when` matches (dead ball:
from the laws' restart; keeper: role `KEEPER` holding or a long ball into his half) and ends on SUCCESS, FAILURE, or the
ball back in play for a dead-ball tree. While a tree runs, the role machine is paused for that man.

**What B-13 and B-12 fill:** takers by rating (`freeKicks`, `cornerKicks`, `penaltyKicks`, `throwIns`) replace
"nearest man" in `pickTaker`; opponents retreat the season's distance (from `RulesProfile`); two corner balls; free kick
positions for the indirect kick into a packed goalmouth; penalty positions and the keeper's permitted advance. The
keeper tree: with space he bounces the ball forward before kicking (the action layer's bounce release); with a forward
closing he fists or releases at once; he comes for long and through balls in his own half and handles them where the
law allows (`rushingOut` sets range, `areaPositioning` depth off his line).

The trees for kick-off and throw-in first reproduce today's logic (S2-03) so the runner is proven before the routines
change anything.

**Shipped (AI-S2, `ecs-0.31`).** `match/ecs/ai/bt/` (`BtLeaves` registry, `BtCompiler`, `BtRunner` with parent links,
`BtLibrary` reading every `engine/trees/*.json` the core `pack.json` lists); `SetPieceRole` is the leaf host. Ten trees:
`kick_off`, `throw_in` (S2-03 plays the pre-tree match bit for bit when the throw-in names no taker rating),
`goal_kick`, `corner_for`/`corner_against`, `free_kick_for`/`free_kick_against`, `penalty_for`/`penalty_against`,
`keeper_1888`. As built: `when.restart` uses the `RestartType` names; positions are `[out, across]` (metres out from
the goal line the side attacks, or defends for an `against` tree; across with + toward the ball's flank); a `wait`
that reaches `maxS` succeeds; a tree that fails (an era gate off) hands the man to the built-in routine for that
think, one that succeeds starts over at his next think while the ball is dead. Extra leaves beyond the sketch:
`take:kickOff|throwIn` (the built-in routine), `kick:<aim>`, `crossTo`, `holdShape`, `zone`, `goalDirect`,
`isKeeper`, keeper `opponentClose`/`spaceAhead`/`bouncesBelow`/`bounce`/`release`/`releaseNow`. S2-08 (the long-ball
rush in his own half) is Java in `KeeperRole`, on while the keeper may handle in his own half and a keeper tree is
loaded. Numbers in `AiParams` (stage 2 block) are placeholders for CAL-C.

## 6. GOAP short plans (stage 3, with B-09)

Port of DarkBlade's `Planner` (forward A*, heuristic = goal symbols still missing, ties by action order then
insertion order), cut down for a per-think budget.

**World state** is a `long` of symbols sensed from the planning man's beliefs:

`HAS_BALL`, `BALL_COMING`, `FACING_UPFIELD`, `UNDER_PRESSURE`, `SPACE_AHEAD`, `MATE_SHORT_OPEN`, `MATE_RETURN_READY`,
`IN_CHANNEL`, `NEAR_BYLINE`, `CROSS_TARGET`, `CUTBACK_MATE`, `PASSED`, `RETURNED`, `CHANCE` (goal: `CHANCE`).

**Actions** (`FootballActions`, fixed order = tie order):

| Action | Pre | Post | Cost from | Executes as |
|---|---|---|---|---|
| `RECEIVE_ON_TURN` | `BALL_COMING`, not `UNDER_PRESSURE` | `HAS_BALL`, `FACING_UPFIELD` | first touch (`dribbling`), pressure | open body shape in `RECEIVE` |
| `RECEIVE_SAFE` | `BALL_COMING` | `HAS_BALL` | pressure | cushion |
| `TURN` | `HAS_BALL`, not `UNDER_PRESSURE` | `FACING_UPFIELD` | time, nearest opponent | short dribble touch across |
| `PASS_TO_FEET` | `HAS_BALL`, `MATE_SHORT_OPEN` | `PASSED` | B-03 pass race | ground pass |
| `GIVE_AND_GO` | `HAS_BALL`, `MATE_RETURN_READY` | `PASSED` | race, partner's `oneTwos` | ground pass + run into space |
| `RETURN_PASS` | `PASSED` (partner's step) | `RETURNED`, `HAS_BALL`, `SPACE_AHEAD` | race | partner's first-time pass |
| `CARRY_CHANNEL` | `HAS_BALL`, `SPACE_AHEAD` | `IN_CHANNEL` | distance, opponents in lane | dribble touches up the channel |
| `CARRY_TO_LINE` | `HAS_BALL`, `IN_CHANNEL` | `NEAR_BYLINE` | distance, covering back | dribble to the byline |
| `CROSS` | `HAS_BALL`, `IN_CHANNEL`, `CROSS_TARGET` | `CHANCE` | B-10 target, technique | cross |
| `CUT_BACK` | `HAS_BALL`, `NEAR_BYLINE`, `CUTBACK_MATE` | `CHANCE` | race to the mate | low pass back |
| `SHOOT` | `HAS_BALL`, shot in range | `CHANCE` | shot utility inverted | shot (always allowed to break a plan) |

The four plans the producer named fall out of this set: receive-turn-pass (`RECEIVE_ON_TURN`/`TURN`, `PASS_TO_FEET`),
one-two (`GIVE_AND_GO`, `RETURN_PASS`, then shot or pass), channel run then cross (`CARRY_CHANNEL`, `CROSS`), carry to
the line then cut back (`CARRY_CHANNEL`/`CARRY_TO_LINE`, `CUT_BACK`). A profile's `plans` list vetoes actions that only
serve plans it does not allow.

**Limits and determinism.** Depth at most 3 (and the man's sense depth, section 7), at most 128 expanded nodes. One
`Planner` instance per `DecisionSystem`, used serially: a node pool of 128 (`long state`, `int parent`, `byte action`,
`double cost`, `byte depth`, `int order`), a binary heap of node indices ordered by (f, g, order), and an
open-addressing closed table of 256 `long` keys. No `HashMap`, no `PriorityQueue`, no boxing, no allocation. Action
costs are computed once per plan (at most 11 actions times the partners in reach) into a scratch array in fixed order.
No random draws in the planner.

**Who plans, and when.** Only the man on the ball and the 2-3 team-mates nearest it (by the rank already computed),
of a profile that allows plans, with sense depth >= 2. A man plans at his think when he has no plan, or his plan was
invalidated, or `nextReview` has passed. At most one plan per side per tick (a round-robin token on the team
component); a man who misses the token keeps the utility pick this think.

**Plan board and partners.** A plan with a partner (one-two, receive-turn-pass to a runner) takes a slot on its side's
plan board (2 slots). The partner's role becomes `RECEIVE` with the plan's target; he accepts only if he is not in a
defending role, is on the field, and his sense is at least `partnerMinSense` (mid). A carrier never builds a plan around a
partner who would not read it.

**Execution and invalidation.** A plan does not command the body. Each think, the current step adds `planBonus`
(0.3) to the matching utility option; utility still decides, so a shot or a sudden danger wins on its own score. The
plan is dropped when: possession is lost, the partner leaves the board or the field, the step overruns `stepMaxS`
(1.5 s), the bonus option scores below `planFloorU` at a review, or the shot option breaks it. The review happens at
`nextReview`, not every think: a low-sense man holds a stale plan longer (trait 1).

**B-09 support spots.** When B-09 lands, `MATE_SHORT_OPEN`, `MATE_RETURN_READY` and `CUTBACK_MATE` read the side's
support-spot grid instead of raw positions, and `RECEIVE` partners run to the chosen spot. Dribbling sides keep their
backers-up and use one spot.

**Shipped (AI-S3, `ecs-0.32`).** `match/ecs/ai/plan/` (`Planner`: node pool 128, heap by (f, g, insertion), closed
table 256 with a generation stamp, depth <= 3; `FootballActions`: symbols, the 11 actions, plan masks from the
profiles' `plans`; `PlanBoard` on `TeamPhaseComponent`: 2 slots, the token, counters) and `ai/PlanRole` (sensing,
scheduler, bonus, invalidation). As built: the goal `CHANCE` is also set by a pass to feet facing upfield and by a
returned one-two; `SHOOT` is never planned (the shot is utility's and breaks a plan); only plans of 2-3 steps are kept
(a one-step plan is utility's own pick); planners are the man on the ball or the ball coming to him, rank <=
`planMaxRank` (2); a man with no plan re-plans at his review period; a partner (`RECEIVE`) runs to his spot
(`planTx/planTy`), the one-two giver to the space 12 m ahead for `planRunS`. Counters `PlanBoard.plans` (planner runs),
`made`, `madeBy[]`, `done[]` (hashed); the bench prints planner runs a match. Numbers in `AiParams` (stage 3 and
sense blocks) are placeholders for CAL-C.

**Shipped (ENG-TEAM1, `ecs-0.33`): S3-07 and B-08 to B-11.** `ai/SupportSpots` (B-09): once a tick each side tracks
its man on the ball and since when; while it has confirmed possession it rebuilds its spots every `spotEveryS` from
the shared lagged snapshot: a 7 x 7 grid ahead of the ball kept onside, scored by pass safety (a race) x a passing
distance, openness, progress, a shot and (combination) the wing triangle; the best three (one for a dribbling side,
whose backers-up stay) go to the nearest forwards, who keep a spot that moves less than `spotKeepM`. Spots, kinds, men,
carrier and rusher live on `TeamPhaseComponent` (hashed). Runs in behind fire on the carrier facing upfield and his
time on the ball (scaled by sense), at most `maxRunners` a side; no coin. S3-07: with live spots `MATE_SHORT_OPEN`,
`MATE_RETURN_READY` and `CUTBACK_MATE` read only the spot men, at their spots, and a plan partner runs to his spot.
B-10: wide in the last third the spots are the near and far post plus one forward sent to rush the keeper (charges him
as he gathers or holds; from 1892 only while he plays it); the crosser scores near post, far post and a low ball across
by who is and will be there, defenders and the keeper. B-11: the man going for an aerial ball walks its arc for the
first point he can reach and play it (head if willing by `RulesProfile.headingReadiness` x heading x courage, less wet;
chest as it drops; feet), arms the header or the chest control there; `ActionSystem` reaches the chest band for a
dropping ball and decides a header contest by jump reach; crosses and set-piece crosses come in lower when nobody near
the target heads. B-08: `ai/UnitDefence` assigns marking duties from the `marking` block of `brains.json` (wing halves
on the wingers, centre half on the centre forward, backs on the inside forwards, placeholder for lane T); the first
defender jockeys goal-side unless his commit score (base, tackling, a covering mate) says go in; the cover man holds
the ball-goal line. All new numbers are `AiParams` / `ActionParams` placeholders for the wave's CAL pass.

**Fixed (ENG-FIX1, `ecs-0.37`): plans that come off, and the aerial duel.** CAL-C found one-twos planned ~7 a match
and never returned, cut-back plans never made, and 0.06 aerial duels against ~9 headers; no data knob reached them.
Causes and fixes (`PlanRole`, `OnBallRole`, `ActionSystem`):
- The giver, still near the ball he had just given, went through his on-ball review with no step of his own to score
  and dropped every one-two before the partner had the ball: an owner waiting on the partner's return is not reviewed.
- The board slot expired `planBoardS` after the plan was made, mid-move: each step that comes off renews it (and the
  partner's run).
- The return was a pass to the giver's feet, but the give is short and the giver was level with or behind the
  partner, so it scored no progress: the giver now runs `planRunPastM` beyond his partner (short of the offside line)
  and the partner's return goes into the space he runs to, scored as a through ball with the plan bonus. The same
  "plan ball" plays the cut-back to the spot the partner runs to.
- The S1-06 dribble hold overrode a plan step's kick; the IQ-09 options cap could hide the man the plan is built
  round: neither happens now.
- Steps timed out at `planStepMaxS` regardless of distance: a receive also gets the ball's travel time (at least
  `planBallMps`), a carry the distance still to go at `planCarryMps`, both measured now (a stalled carry still runs
  out). Steps that came off are advanced before the timer is read.
- `IN_CHANNEL` was "wide anywhere upfield", so the channel run's cross step was planned where the cross option does
  not exist (the last 28 m, wider than 15 m): the channel is now where the cross is on, and the B-10 low ball across
  (a pass with no mate) counts as the cross. A carry step's bonus also counts in the dribble's direction choice
  (inside 30 m the best direction points at goal, so up the wing never got it).
- `CUTBACK_MATE` asked for a mate behind the ball's line while the carrier was still up the channel, and read only
  spot men (wide in the last third the spots are the posts and the rusher): the mate must be behind the point the
  ball is cut back from (the byline zone), read where he is or at his spot. The cut-back cost the same as the cross
  and is one step longer, so it was never chosen: the cross now costs `planCrowdCost` more per opponent in the
  goalmouth beyond our men there, the cut-back `planCutbackCost` plus its technique share.
- A duel counted only when two men were in strict reach on the same tick, and the nearer always won. Now the man of
  the other side armed for a header within his reach plus `duelReachM` contests it: each scores a base, jumping,
  heading x the season's heading readiness (era), strength, courage and jump reach less distance; one draw on the new
  `action:duel` fork. The cover man and a marker whose man goes for the ball (`aerialContestM`) jump for a high ball
  they can head in time. An unwilling header (1888 readiness) still does not contest.

Drills: `GoapPlansTest` (high sense: one-twos returned, cut-backs planned and played), `TeamAndEraTest` (headers
contested, none with the duel off). Numbers are placeholders under D30 for CAL-D; with these fixes `planBonus` now
moves completed one-twos and cut-backs (it did not before).

## 7. Football sense in the engine

`SkillComponent.sense` is the attribute on the unit scale (same `unit` mapping as the other skills, 3..23 -> 0..1).
Every think the man's **effective sense** is:

```
fatigue    = clamp01(1 - athlete.reserve) * 0.6 + (1 - condition) * 0.4      (B-14 real condition)
focus      = 1 - fatigue * (1 - concentration) * concentrationLoss          (concentrationLoss 0.5)
senseEff   = sense * focus
```

| Scaling | Low (`senseEff` < 0.35) | Mid (0.35 to 0.70) | High (>= 0.70) | Form |
|---|---|---|---|---|
| GOAP depth | 0 (no plans) | 2 | 3 | band |
| Pass options seen | 2 | 4 | all | band; candidates ordered by angle off his facing (dot product), then distance, then index |
| Perception noise | x1.5 | x1.0 at 0.5 | x0.75 | `1.5 - 0.75 * senseEff`, multiplies his sigmas; no extra draws |
| Re-plan / review period | 1.0 s | 0.5 s | 0.3 s | `nextReview` |
| Extra reaction ticks (30 Hz) | +3 | +1 | 0 | `round((1 - senseEff) * 3 + fatigue * (1 - concentration) * 2)` |
| Duty adherence | 0.6 | 0.85 | 1.0 | `0.6 + 0.4 * senseEff` |

**The four low-sense traits, and where each comes from:**

1. **Ball-watching.** His role targets (`SHAPE`, `MARK`, `COVER`) are blended toward the ball by
   `(1 - adherence) * ballPull` (0.3), and his plans and role reviews come late (review period), so he holds stale
   plans and drifts from his duty.
2. **Fewer options seen.** `withBall` scores passes only to the first N candidates as above; the others do not exist
   for him. This also makes his think cheaper.
3. **Late reactions, worse when tired.** `PerceptionSystem` reads his snapshot `reaction + extra` ticks back; the ring
   grows to `reaction + maxExtra + 1` (maxExtra 5). Fatigue and low concentration add ticks.
4. **Era-style simplicity.** Utility adds `(1 - senseEff) * simplicity * eraSimplicity` to the dribble and to clear
   and long lofted kicks (simplicity 0.25). `eraSimplicity` comes from the season (1.0 in 1888, the E-02 era table
   lowers it later).

Sense never changes the physics of a kick or a touch: technique still does that. It changes what he sees, when, and
what he chooses.

**Shipped (AI-S3, `ecs-0.32`).** IQ-06: `footballIq` is the twentieth `Traits` rating (`AthleteInputs.footballIq()`,
`SkillComponent.sense`, hashed with the kick-off `condition`); the adapter reads `Player.footballIq` or derives it;
engine snapshot `S4:` (an `S3:` snapshot derives it from its saved perception, positioning, teamwork, concentration).
IQ-07 noise multiplier as built: 1.5 at 0, 1.0 at 0.5 (the average man reads as before), 0.75 at 1, linear each side.
IQ-08 extra ticks round half down (+1 for the fresh average man). IQ-09 options seen in `OnBallRole.markSeen`; era
simplicity on dribble, clear and lofted passes over 30 m (`eraSimplicity` 1.0 until the E-02 era table). IQ-10 ball pull
in `OffBallRole.defend`; reviews gate changes between `MARK`, `SHAPE` and `RECOVER` only. IQ-11 depth 0/2/3 and
`partnerMinSense`. `AiParams.sense` / `AiParams.plans` switch each part off.

## 8. Determinism

- **New state is hashed.** `BrainComponent` and `TeamPhaseComponent` implement `HashedComponent` (describe-mode labels
  `brain.*`, `phase.*`) and are appended to `HASHED_COMPONENTS` in the slice that adds them. `SkillComponent` mixes
  `skill.sense`. Each append re-pins the golden hash in the same PR; the scoreline goldens prove no behaviour moved.
- **Random streams.** Existing forks keep their names and per-think draw counts: stickiness and holds only change which
  scored option is used, never how many whims are drawn. New forks are named, so they do not disturb others:
  `ai:bt:<index>` (tree `chance` nodes only). The phase machine, role machine and planner draw nothing. Sense
  scales noise sigmas, it never adds a draw.
- **Order.** Players in creation order, sides in `Team` order, actions in `FootballActions` order, tree children in
  file order, candidate passes by (angle, distance, index). Doubles only, no trig (direction tests by dot product), no
  `HashMap` iteration, no allocation per tick (checked by the existing allocation counter in `EcsPerfBenchTest`).
- **Seed-neutral first.** Each stage starts with a slice that wires the new structure at zero effect and must keep the
  scoreline goldens (`EcsPlayGoldenTest`) and `EcsDeterminismGuardTest` green; behaviour slices follow and bump
  `ENGINE_VERSION`.
- **Data in the version.** `brains.json` and the trees are engine inputs: a change to them is result-changing and
  bumps `ENGINE_VERSION` like a code change.

## 9. Per-tick budget at 30 Hz, every fixture

D-T4 and A-12C: one 30 Hz clock for every fixture of a real season (league, cup, friendlies). Today's watched clock:
Decision 4.1 us/tick, 12.3 us/tick in all, 2.0 s CPU a match (162 000 ticks). The perf block (A-05, A-06, A-08, A-09,
A-14) aims below that; the hybrid AI must fit inside the following ceiling, measured as the Decision column:

| Part | Work per tick (30 Hz, 22 men thinking at 10 Hz = ~7.3 thinks a tick) | Ceiling us/tick |
|---|---|---|
| Team phase | 2 sides, a few compares | 0.02 |
| Role machine | 7.3 evaluations of one table row | 0.15 |
| Sticky utility, dribble hold | a compare per option | 0.03 |
| Pass options capped by sense | fewer candidates for low and mid sense | -0.2 to -0.4 (saving) |
| Behaviour trees | only at dead balls and for a keeper holding: a few leaves | 0.10 |
| GOAP | at most 1 plan per side per tick; 128 nodes x 11 bit tests + about 30 cost evaluations, about 1.5 us a plan; reviews about 0.1 | 0.80 worst, about 0.3 typical |
| **Total added** | | **<= 1.1 worst, about 0.4 net typical** |

That is at most +0.18 s CPU a match. A season is fixtures x (ticks x us/tick) spread over the machine's cores; the
nightly season bench (A-01) runs only on the Toshiba Jenkins agent (`BUILD_NODE=TOSHIBA`), and only before and after
the GOAP stage. Guards: the planner's node cap and the one-plan-per-side token bound the worst case; a `TickProfile`
counter for plans per match goes in the bench report.

## 10. The Football sense attribute (outside the engine)

Code id `footballIq`, shown as **Football sense** (period wording; Spanish bundles "Sentido futbolístico"). Mental
group, same 3-23 scale.

**Generator (seed-neutral).** Like E-01 dribbling, it is derived with no dice, so the random stream and every other
attribute stay unchanged:

```
deriveFootballIq(perception, positioning, teamwork, concentration)
  = clamp(3, 23, (35 * perception + 25 * positioning + 20 * teamwork + 20 * concentration + 50) / 100)
```

Whole-number arithmetic, a missing attribute counts as 10. `PlayerAttributeGenerator` sets it after the profession
bonuses; `RatingProfile.apply` re-derives it after the roles, so the RAT-01 roles `clever-passer` and `captain-leader`
lift it through perception, teamwork and concentration. A sourced squad value replaces it at load.

**Growth.** Not trainable (not in `TRAINABLE`). It grows with experience: +1 after every 40 first-team appearances,
counted from the match logs, capped at 23, no dice; `Ageing` leaves it alone until 33, then it declines at half the
mental rate. The player screen's change line reads "learning the game" when it rises.

**Save migration.** `SaveCodec.SAVE_VERSION` + 1 (4 at the time of writing; take the next free number at merge) and a
step in `SaveMigrations`: every player without `footballIq` gets the squad's sourced value, else the derivation from
his saved attributes (the `addPositionAndDribbling` pattern). A real old save stays under
`src/test/resources/saves/` and must load.

**PlayerAttributeSnapshot.** New field `footballIq`, copied in `of(player)`; the by-name getter falls back to the
derivation for older snapshots in history (same as dribbling). `AttributeChangeCalculator` and `TrainingDrift` get the
name so change lines work.

**Data rows (placeholder per D30).** Squads gain an optional `footballIq` map, keyed by person id, like `dribbling`:

```json
"footballIq": { "fred-dewhurst-1863": { "value": 17, "source": "...", "confidence": "placeholder" } }
```

`GameData` spec `squad_footballIq`, `DatabaseLoader` applies it, `tools/data/validate.py` and
`validate_staging.py` check range and source. The first rows are a handful of placeholders for 1888-89 captains and
men noted as clever or thoughtful players in `docs/data/history/PLAYERS_1888-89.md`, each marked `placeholder`. The
D42 research plan (`docs/data/staging/PLAN.md`) gets one line: research rows may carry `footballIq` evidence
("a thoughtful player", "the general of the side"), never invented. A man with no row is derived.

**Player screen (D46).** Player detail, mental group: a "Football sense" row as quality word + stars, observed like
every other attribute (`PerceptionStars.exact` for our men, the observer's range otherwise). Recruitment
`Perception.ATTRS` gets the attribute **appended last** (earlier draws unchanged) with perceive lines
`perceive_footballIq_high` = "reads the game", `_low` = "never knows where to be". Keys in all four bundles
(`en_uk`, `en_us`, `sp_la`, `sp_sp`); `LanguageBundleKeysTest` guards them. A headless layout test covers the row.

**AI clubs (D31).** Their men get the attribute from the same generator, migration and data. `ClubJudges` adds
`footballIq` to the attributes judged for halves and forwards; the AI captain (B-17) reads his own sense when choosing
a stance (a low-sense captain changes stance later and less often). The instant result (`TeamStrength`) does not read
it: the ECS engine plays every fixture after E-06 (D-T4), and the instant engine keeps its RAT-01 balance until then.

## 11. Tests

Each slice adds its own unit tests (D40) plus, where it changes behaviour, a B-18 drill in `ActionDrillTest` style:

- Phase machine: scripted ball and possession sequences, flicker does not change phase, holds respected.
- Role machine: two equal chasers do not swap more than once in 2 s; a marker keeps his man through a 2 m wobble.
- Sticky utility: a dribbler with two near-equal options keeps one for the hold.
- Trees: compiler round-trip, runner resumes mid-sequence, unknown leaf fails the loader, era gate off in 1888 for
  penalties.
- Planner: same inputs give the same plan on repeat; ties go to the earlier action; node cap returns no plan; zero
  allocation over 10 000 plans.
- Sense: band edges, noise multiplier, extra reaction ticks with fatigue; generator derivation; migration of a v3 save;
  snapshot fallback.

## 12. Slice cards

Each card: one branch, one lane, at most 45 minutes, own tests only. "Seed-neutral" = scoreline goldens unchanged
(hash goldens may re-pin); "result-changing" = `ENGINE_VERSION` bump batched at the stage's last card. Stage 1 needs
ENG-SPLIT merged.

### Stage 1: hysteresis and state machines (wave "shot and save", CAL-A)

| Card | What | Done when | Seed |
|---|---|---|---|
| S1-01 | `BrainComponent` + `TeamPhaseComponent`, created in `AiSetup`, hashed, appended to `HASHED_COMPONENTS` | goldens: hash re-pinned, scorelines same | neutral |
| S1-02 | `TeamPhase` transition function + confirmed possession, run every tick, read by nobody | table tests of 3.1 pass | neutral |
| S1-03 | Phase parameter sets in `brains.json` (`phases`, today's values), shape knobs read through the phase | scorelines same | neutral |
| S1-04 | `RoleMachine` with today's cascade as wanted roles, holds 0, margins = today | scorelines same | neutral |
| S1-05 | Holds and exit hysteresis on (3.2 table) | chaser-swap drill passes | changing |
| S1-06 | Sticky utility + dribble hold (3.3) | dribbler drill keeps his choice | changing |
| S1-07 | `brains.json` profiles: loader, `validate.py` spec, 5 profiles, holds and stick per profile | loader and validator tests | changing |
| S1-08 | `ENGINE_VERSION` bump, goldens re-pinned, B-18 band report attached for CAL-A | report in the PR | changing |

### Stage 2: behaviour trees with B-12 and B-13 (wave "team and era", CAL-C)

| Card | What | Done when | Seed |
|---|---|---|---|
| S2-01 | `BtCompiler` + `BtRunner` + leaf registry, toy trees only | runner unit tests, zero allocation | neutral |
| S2-02 | Tree loader for `trees/*.json`, `validate.py` spec, era-gate conditions | unknown leaf fails both | neutral |
| S2-03 | `kick_off` and `throw_in` trees reproducing today's routines | scorelines same | neutral |
| S2-04 | B-13: takers by rating; `corner_for` / `corner_against` with two balls | corner drill | changing |
| S2-05 | B-13: free kicks for and against (near goal, midfield, own third), retreat distance, goal kick | free-kick drill | changing |
| S2-06 | B-13: `penalty_for` / `penalty_against` (1891+), keeper's permitted advance | 1888 gate off, 1891 drill | changing |
| S2-07 | B-12: `keeper_1888` holding: bounce release, fist or release when charged | keeper drill | changing |
| S2-08 | B-12: keeper comes for long balls in his half and handles them (`rushingOut`, `areaPositioning`) | through-ball drill | changing |
| S2-09 | `ENGINE_VERSION` bump, goldens, band report for CAL-C | report in the PR | changing |

### Stage 3: GOAP with B-09 (wave "team and era", CAL-C)

| Card | What | Done when | Seed |
|---|---|---|---|
| S3-01 | `Planner`: long state, 128-node pool, heap, closed table, depth <= 3, tie order | determinism + node cap + zero-alloc tests | neutral |
| S3-02 | `FootballActions` + symbol sensing from beliefs; costs (B-03 race where landed) | sensing table tests | neutral |
| S3-03 | `PlanBoard` (2 slots a side), partner `RECEIVE`, invalidation rules | board unit tests | neutral |
| S3-04 | Plan bonus in `withBall`; receive-turn-pass and one-two live | one-two drill | changing |
| S3-05 | Channel run then cross, carry to the line then cut back (B-10 targets where landed) | cut-back drill | changing |
| S3-06 | Scheduler: near-ball men only, one plan per side per tick, sense depth and review period, plan counter in `TickProfile` | counter in bench output | changing |
| S3-07 | B-09 support spots feed the symbols and partner targets; dribbling sides keep backers-up | support drill | changing |
| S3-08 | Toshiba bench before/after (A-01), `ENGINE_VERSION` bump, goldens, report for CAL-C | bench table in the PR | changing |

### Football sense attribute (IQ-01 to IQ-06 can start at once; IQ-07 to IQ-10 land with stage 1, IQ-11 with stage 3)

| Card | What | Done when | Seed |
|---|---|---|---|
| IQ-01 | `Player.footballIq`, `deriveFootballIq`, generator + `RatingProfile` re-derive, `PlayerAttributeSnapshot` field and fallback | derivation and snapshot tests; generator stream unchanged | game seed-neutral |
| IQ-02 | Save migration step (next free version), real old save under `src/test/resources/saves/` | old save loads with values | - |
| IQ-03 | Squads `footballIq` map: `GameData` spec, `DatabaseLoader`, `validate.py`, `validate_staging.py`, placeholder rows for 1888-89, PLAN.md line | validators and pytest green | data |
| IQ-04 | Player detail row (word + stars), 4 bundles, perceive lines, recruitment `Perception` appended last | headless layout test, bundle guard | - |
| IQ-05 | AI clubs: `ClubJudges` reads it; growth by appearances; `Ageing` rule; change line "learning the game" | judge and growth tests | season seeds may move |
| IQ-06 | Engine plumbing: `AthleteInputs.footballIq`, `SkillComponent.sense` (hashed), adapter mapping; nobody reads it | hash re-pinned, scorelines same | neutral |
| IQ-07 | Effective sense with fatigue and concentration (`Sense`), perception noise multiplier | noise tests | changing |
| IQ-08 | Late reactions: per-man extra ticks, ring depth `reaction + maxExtra + 1` | reaction tests | changing |
| IQ-09 | Options seen (2 / 4 / all) + era simplicity bias in `withBall` | option-cap tests | changing |
| IQ-10 | Duty adherence ball pull + review period on the role machine (ball-watching) | marker drill with low sense drifts | changing |
| IQ-11 | GOAP depth 0 / 2 / 3 and partner minimum sense (with S3-06) | low-sense man never plans | changing |
