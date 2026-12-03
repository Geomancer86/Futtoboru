# MATCH_VOICES: voices on the pitch (FUT-03 B-19)

Status: design, build-ready. Slices at the end. Public document: it carries no council voices.

## 0. What exists, what is new

Already in the engine (do not rebuild):
- `PerceptionSystem` (prio 20): per-player noisy, delayed beliefs (`PerceptionComponent`), refreshed at think rate from a ring buffer, noise from `ai:perception:<i>` forks.
- `laws/Adjudicator`: appeals judged by officials with distance noise and `partisanship * lean` toward the umpire's own club; 1888 = two club umpires vote, the referee (off the field) breaks a tie; from 1891 (`RulesProfile.refereeOnField`) the referee decides alone. `LawsSystem` already raises appeals ("How's that?") at the `LawsParams.appeal*` rates.
- `CrowdSystem` (prio 100): 100 sections, mood, encroachment, `support()` confidence.
- `Commentary` (watch): period lines from `watch_cm_<token>_<n>` bundles, chosen by hash, no Random.

New: a voice layer between perception and decision, a crowd-noise field, a captain relay for team-phase orders, crowd pressure on umpires, and the view.

Model: DarkBlade `Shout` (a record of something said: position, range, tick, target), `Order`, `CommsSystem` (hearing = range x wallLoss^walls / (1 + noise x noiseFactor) over distance; understood at >= 1, confused between a floor and 1, lost below; captains repeat once; every hop adds the hearer's reaction time; the enemy overhears) and `fields/SignalField` (coarse grid, deposit, one diffusion + decay step, fixed cell order). We keep the shape and drop walls (a pitch has none; the stand is the crowd field) and the horn.

## 1. Shout catalogue (period wording)

A shout is a small record: `id, kind, team, speaker, x, y, tick, range, target (player, or -1 for all), payload`. Wording lives in the bundle (`voice_<kind>_<n>`, 2-3 variants, chosen by hash like `Commentary`). 1888 wording:

| Kind | Said by | Wording | Hearers use it for |
|---|---|---|---|
| MAN_ON | a team-mate who sees an opponent closing on a carrier who cannot see him | "Man on!" / "Look out, sir!" | carrier: flags the spoken man as a threat even outside his view cone |
| TIME | a player who sees the carrier unpressed | "Time!" / "Plenty of time!" | carrier: pressure belief eased, may take a touch |
| MINE | a player calling for the ball | "Mine!" / "Leave it!" | team-mates: he is the first receiver (stops double go) |
| KEEPERS_BALL | the goalkeeper | "Keeper's!" / "Mine, Jack!" | outfield players in range: do not challenge |
| AWAY | a defender | "Away with it!" / "Clear!" | carrier: prefer the big kick |
| HERE | a receiver in space | "Here! Here!" / "Across!" | carrier: adds him as a pass option beyond his view cone |
| BACK | a half-back | "Back, back!" / "Get back!" | forwards: recover belief |
| SHOOT | a forward in the box | "Shoot!" / "Have a go!" | carrier: shot utility bonus |
| HOWS_THAT | a player appealing | "How's that?" | officials, section 5 |
| CAPTAIN_ORDER | the captain relaying a team-phase order | "Press up!" / "Fall back!" / "Keep your places!" | section 4 |

Rules: a shout is emitted only on the speaker's think tick (the same `(tick + i) % think` stagger) and only if his own beliefs justify it (MAN_ON needs an opponent within `manOnM` of a carrier who is outside that carrier's view cone). Per speaker and kind there is a cooldown `voiceCooldownTicks` (about 2 s), so a match does not become noise. Tuning lives in a new `VoiceParams` (plain public doubles, validated, like `LawsParams`, reached through `PhysicsParams`).

## 2. Hearing range and the crowd-noise signal field

- A `NoiseField` (port of `SignalField`: float grid, cell about 5 m over pitch plus stand margin, `step()` every `noiseStepTicks`) lives on `CrowdComponent`. Fixed cell order, no Random, no allocation after construction.
- `CrowdSystem` deposits each tick: per section, `density x (0.3 + |mood|)` into the cells nearest that section, plus bursts on goals and disputes (reusing the `GOAL` and `DISPUTE` event values). The field peaks at the touchlines of a full, excited ground and is quiet at a bare one.
- Effective range for hearer `h` of shout `s`:
  `range = s.range x callBonus / (1 + noise(h.x, h.y) x noiseFactor)`, `heard = range / distance`.
  `heard >= 1`: understood. `confusedFloor <= heard < 1`: confused (delivered with `confusedDelayTicks` extra delay, and the payload target may be misread: replaced by the nearest team-mate of the true one, one draw from the hearer's `voice:hear:<i>` fork). Below the floor: not heard.
- Home advantage, without a flat bonus: noise hurts both sides alike, but the away side's calls start from the same range in a ground whose noise is the home crowd's, and the away side is the one that is out of practice in it. So `callBonus` is `1 + homeCallGain x familiarity` for the home team (default `homeCallGain` 0.1, familiarity 0..1 from the club's ground history if present, else 0.5), 1.0 for the away team. Small, listed in the debug sheet only.
- Base ranges (metres, CAL-tuned): call 25, keeper's call 40 (trained voice), captain order 35. Wind and rain scaling (a few per cent, from `PitchConditions`) is a later add.
- Opponents overhear understood shouts within range: a belief note used only for AWAY and HERE (the marker learns where the pass goes). Param `overhear`, off in 1888.

## 3. How a heard shout updates beliefs

`PerceptionComponent` gains a `VoiceBelief` block (arrays sized to the player count, included in `hashInto`):
- `threatUntil[j]` (tick): player j is flagged a threat (MAN_ON) though not currently perceived.
- `optionUntil[j]` and `optionX/Y[j]`: j is a pass option (HERE), position taken from the shout.
- `pressureEase`, `shotBonus`, `releaseUntil`: scalars with decay, for TIME, SHOOT, KEEPERS_BALL, MINE.
All effects expire after `voiceHoldTicks` (about 1.5 s) and are cleared at a restart. The decision layer reads them with small weights (a heard "man on" removes the blind-side penalty, a "keeper's" blocks a challenge); none forces an action.

This fills the blind spots of the E-15 model without improving everyone's eyes: a shout is the only way a belief outside the view cone becomes accurate. A shout carries the speaker's belief of the position, not the truth, with a reaction time of drift, so a wrong picture can be passed on and a blind-side pass goes to where the man was.

Football sense (B-06H attribute) scales how often he shouts, how well he reads a confused shout and the weight he gives heard information; 1.0 until the attribute lands.

## 4. Captain relay of team-phase orders

Needs B-06H stage 1 (team phase state machine per side: build-up, final third, lost the ball, defend in shape, press, set piece for/against, dead ball).

- The side's phase change is decided at the captain's think tick (B-17 `leadership` sets how often he re-reads the phase). It is not applied to everyone at once: the captain emits CAPTAIN_ORDER carrying the new phase.
- Each team-mate hears it by section 2 (range 35 m, noise applies). Delay per hearer: `relayBaseTicks + relayPerM x distance` plus his reaction time (a call across the pitch takes about 0.5 s). Understood: he switches at that tick. Confused: late, and with a chance to keep the old phase.
- Loss: not heard, or a player with low teamwork rolling under `missBase x (1 - teamwork)` (one draw per delivery from `voice:relay:<i>`) keeps the old phase until the next change, or until a neighbour who did hear repeats it. A hearer with `leadership` above `relayLeaderMin` repeats it once (as DarkBlade captains do), hop delay added; hard cap 2 hops.
- Dead balls are the safe moment: relay delay and miss chance both take a factor `deadBallRelayFactor` (0.5), so a team recovers its shape at set pieces. In a long loose phase a split team (some pressing, some falling back) is a visible, human failure.
- No captain on the pitch (sent off, injured): vice-captain (next highest `leadership`). With none, B-06H's per-player fallback with higher hysteresis.
- Player-managed team: the pre-match panel sets the initial phase table; in-match changes go through the captain only (section 6).
- Determinism: deliveries are a list sorted by (tick, hearer index), as `CommsSystem.pending` is.

## 5. Appeals to umpires

The appeal itself exists. B-19 adds the voice and the pressure.

- The appealing player shouts HOWS_THAT. An umpire decides as today (`Adjudicator.judge`), but only if he heard it: the hearing rule of section 2 with the umpire as hearer. An appeal not heard (distance plus a loud ground) draws no decision and play goes on; one retry after `appealRepeatTicks`. In a quiet ground nothing changes from today. Heard appeals produce the existing `OFFSIDE_APPEAL` / `DISPUTED_GOAL` events, visible through the D-03 flags. A refused appeal stays a crowd event (`REFUSED_APPEAL`).
- Only the player concerned or the captain appeals; the AI appeals at the existing `appeal*` rates.

### 5.1 Home-umpire partiality

- Base (exists): each club umpire adds `partisanship x lean x (+1 his club appeals, -1 otherwise)` to the evidence-plus-noise vote. It is small and decides only close calls, because it competes with `evidence`.
- Crowd pressure (new): `lean x (1 + crowdPressure x pressureGain)`, `crowdPressure` 0..1 read from `CrowdSystem` at the incident (the home-signed mood of the nearest sections times the attendance share, reusing `support()`). `pressureGain` at most 1.0, so a full hot ground doubles a small lean at most. The total lean is clamped to `maxLean` (about 0.6 evidence units; a clear offside is 1 or more): pressure may tip a coin-flip, never reverse a clear call.
- Era gate: club lean exists while the umpires are club men (`!rules.refereeOnField()`, until 1891-92). From then the referee is neutral (`partisanship` 0), linesmen flag without a vote, and only a reduced pressure term remains (`refereePressureGain`, a quarter of the above): a referee swayed by the noise, not by loyalty. ENG-LINESMEN (ecs-0.39): from 1891-92 the nearer club linesman flags (offside, foul, ball over the line) with his own noise and a tenth of the umpire-era club lean (`LawsParams.linesmanLeanFactor` 0.1); the referee weighs the flag against his own view by relative position (`flagTrust` 1.5 sd) and rules; the report and ticker tell a flag only when its lean decided the call (`MatchEvent.FLAG_LEAN`). Ball out and throw-in direction stay decided by the truth (no noise in the engine).
- Shown: the report gets a line only when the lean changed the outcome, found by re-evaluating the same judgement with lean 0 (one comparison, no extra draw: the three Gaussian draws are fixed already). Wording variants: "The home umpire was thought to favour his club." / "The roar of the crowd was heard in the decision." The preview and report also name the officials (REF-01).

## 6. Bench orders, era-gated

- 1888: only the half-time talk (change one team-phase default and one player's duty for the second half, applied at the restart) and orders handed to the captain before kick-off. No touchline instructions. A manager's in-play wish is queued and handed to the captain at the next dead ball, where it becomes a phase change relayed by section 4 (`benchQueueMax` 1 per dead ball).
- Unlocks through the E-02 era table, one int column `bench_orders`: 0 none in play (1888); 1 via the captain at any dead ball (about 1900); 2 touchline voice, a fixed speaker on the line, range 30 m, near-side players only, subject to the crowd noise field so a loud ground drowns him (about 1920); 3 full instructions and signals (1950s on). Years are placeholders for the era table owner.
- UI shows only what the era allows; locked options show the year they arrive in the tooltip.

## 7. View

- Speech lines in the match viewer: a short quoted word beside the speaker for about 1.2 s ("Man on!"), newsprint type, no bubble. Confused shouts are drawn broken ("Ma... on!"), not-heard ones faint. At most 3 visible at once, nearest the camera first. Reuse an existing `DrawPass` band and the HUD ink style.
- Ticker and commentary: only notable voices, not every call: HOWS_THAT with its outcome ("How's that? The umpires confer; not out!"), a relay failure only when it leads to a chance, and the partiality lines of 5.1. New keys `watch_cm_appeal_*` (extend) and `watch_cm_voice_*`, 3-5 variants each, hash-chosen from (minute, kind, players), never Random.
- Debug sheet (dev): ranges, noise at the hearer, who heard what. Sound for shouts: later, through the existing match sound-test panel; not in these slices.

## 8. Determinism rules

1. One new `VoiceSystem` at priority 25 (between PERCEPTION 20 and DECISION 30): a constant in `SystemPriority` and a line in `MatchSystems`. Emitters in `DecisionSystem` and `LawsSystem` only append to a shout queue (list, insertion order, no hash-map iteration).
2. Random only from forks of `world.random()`: `voice:emit:<i>`, `voice:hear:<i>`, `voice:relay:<i>`; a fixed number of draws per delivery whatever the outcome (as `Adjudicator` does with its three), so a branch never shifts a stream.
3. Per-player stagger at think rate; no per-tick allocation once the player set is fixed (preallocated ring and delivery arrays, `maxLiveShouts` 64; the oldest is dropped when full, counted for a CAL assertion).
4. `NoiseField` in float, fixed cell order, the SignalField contract.
5. Everything that affects play is hashed (`HashedComponent`): `VoiceBelief`, field values, pending deliveries. With `VoiceParams.enabled=false` the world is untouched and bit-identical to today, so saves and CAL baselines hold until the switch is flipped.
6. Headless first: the view reads a `MatchVoiceLog` (ring, like `MatchEventLog`), never the simulation.
7. All period text in the language bundle beside `watch_cm_*`; no raw strings in code.

## 9. Dependencies

- **B-06H stage 1** (team phase state machine): only slice V8 needs it. V1-V7 and V9 do not. Until it lands V8 can be tested on a stub with two fixed phases.
- **B-15 / football sense** (B-06H attribute): the `VoiceBelief` block sits on `PerceptionComponent`; sense scaling is 1.0 until the attribute exists.
- **REF-01** (claimed lane `ws/REF-01`: referee and umpires per fixture, deterministic from the fixture, named on preview, feed and report; ECS Officials use the same men). Section 5.1 needs `Officials.spawn` to take the per-fixture traits (perception, partisanship) instead of the `LawsParams` constants, and the report line needs the names. V7 follows the REF-01 merge for the names only; the logic runs on defaults and the swap is one constructor argument.
- **E-02 era table**: column `bench_orders`; `referee_on_field` already exists in `RulesProfile`.
- Doc fix carried from FUT-03: `match-engine/RESEARCH_HISTORICAL_RULES_1888.md` section 7.1: in 1888 there were two umpires on the pitch and the referee on the touchline (this matches `Officials.spawn`: the referee stands `offFieldOffsetM` off the field before the referee-on-field rule).

## 10. Slice cards (each at most 45 min)

Each slice carries its own unit tests plus the 4 guards (D40). The flag `VoiceParams.enabled` stays false until V10.

- **V1 Params, shout record, ring, priority slot** (30 min). `VoiceParams` (validated), `Shout`, `VoiceSystem` skeleton at prio 25, `MatchVoiceLog`, hashing. Test: disabled gives an identical state hash; the ring wraps without allocation.
- **V2 NoiseField and crowd deposit** (40 min). Port `SignalField` as `NoiseField` on `CrowdComponent`; `CrowdSystem` deposits and steps. Test: same inputs give the same field; full ground louder than empty; decays after a goal.
- **V3 Hearing rule and delivery queue** (40 min). `hearing()` (range, noise, floor, confused), deliveries sorted by (tick, hearer), fork draws with fixed counts. Test: understood, confused and lost bands; more noise shortens range; the stream is unchanged by outcome.
- **V4 Catalogue emitters and beliefs** (45 min). MAN_ON, TIME, MINE, KEEPERS_BALL, AWAY, HERE emitted from `DecisionSystem`; `VoiceBelief` written on delivery and read by decisions. Test: a blind-side "man on" changes the carrier's choice; a keeper's call stops a challenge; effects expire.
- **V5 Bundle wording and viewer speech lines** (45 min). `voice_<kind>_<n>` keys (en_uk first), newsprint lines, max 3 at once, confused and faint variants, `MatchVoiceLog` reader. Headless screen test: lines appear and fade.
- **V6 Appeals through the voice** (35 min). HOWS_THAT emitted on the `LawsSystem` raise path; hearing rule with the umpire as hearer; one retry; not-heard path. Test: crowd noise lowers the heard-appeal rate; a quiet ground gives today's events.
- **V7 Crowd pressure on umpires and report line** (40 min). Pressure term, `maxLean` clamp, referee era gate, counterfactual vote, report and ticker line keys. Test: a clear call is unchanged by pressure; a close call tips more often at a full hot ground; 1891 rules lose the club lean; the line appears only when the outcome changed.
- **V8 Team-phase relay** (45 min, after B-06H stage 1). CAPTAIN_ORDER on phase change, hop delays, teamwork miss chance, one neighbour repeat, vice-captain fallback, dead-ball factor. Test: far players switch later than near; low teamwork misses more; no captain falls back; two runs identical.
- **V9 Bench orders by era** (30 min). Era column, half-time talk hook, queued dead-ball order via the captain, locked-option tooltip. Test: 1888 refuses touchline orders; a queued order acts at the next dead ball through the relay.
- **V10 Commentary tokens and CAL** (45 min). Notable-voice tokens in `Commentary`; CAL pass (advisory, per the no-early-calibration rule): shouts per match (about 60-120), heard rate, relay miss rate, home win-rate shift under noise; flip `enabled` by default after a clean Jenkins soak.
