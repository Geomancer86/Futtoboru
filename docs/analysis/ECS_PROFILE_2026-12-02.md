# ECS per-tick profile (ENG-PROF, 2 Dec 2026)

Facts for E-19b and E-06; nothing was optimised. Proposals at the end are for WORKSTATION to assign.

## Method
- Harness: `EcsSeasonProfileTest` (new, `@Tag("slow")`, `-Dgroups=slow -DexcludedGroups=`; `-Dprof.matches`, `-Dprof.seed`),
  next to the older `EcsPerfBenchTest` (E-19b/c/d, same method, also has a 6-game day on 4 threads).
  Run: `./mvnw -B -q -pl futtoboru-core -Dtest=EcsSeasonProfileTest -Dgroups=slow -DexcludedGroups= test`, read
  `target/surefire-reports/*EcsSeasonProfileTest-output.txt`.
- 4 seeded stub matches per profile (1 warm-up dropped), seeds 1888, 7, 42; dry pitch, two average 2-3-5 dribbling sides.
  Pass 1 drives each `SimSystem` by hand in priority order with `System.nanoTime()` (timers add ~1 us/tick of overhead);
  pass 2 plays the same matches with the engine's own loop (ms per match, `ThreadMXBean` allocated bytes).
- Both clocks of `gamedata/core/engine/ticks.json`: watched (30 Hz bodies, 60 Hz ball, AI 10 Hz) and the default
  unwatched (15 Hz, ball 60 Hz, AI 7.5 Hz, `aiBands` 15 m/30 m/rest = every 1/3/6 thinks).
- Season = 12 clubs x 22 = 132 league games (cup and friendlies not counted: they add to it). 4 threads = ceil(132/4) waves.
- Hardware: Intel Core i5-1340P (laptop, 4P+8E cores), 16 GB, Windows 11, JDK 17. Numbers vary a few percent run to run.

## Results (seed 7; seeds 1888 and 42 within 3 %)
| System | unwatched us/tick | share | ms/match | watched us/tick | share |
|---|---:|---:|---:|---:|---:|
| DecisionSystem | 9.07 | 33.4 % | 734 | 9.06 | 35.8 % |
| PerceptionSystem | 5.63 | 20.8 % | 456 | 6.13 | 24.2 % |
| LocomotionSystem | 6.07 | 22.4 % | 492 | 5.46 | 21.6 % |
| ContactSystem | 3.17 | 11.7 % | 257 | 2.57 | 10.1 % |
| ActionSystem | 1.46 | 5.4 % | 118 | 0.79 | 3.1 % |
| Ball, Laws, Official, Crowd, after-tick events | 1.7 | 6.3 % | 138 | 1.3 | 5.1 % |

AI (decision + perception) is **54 %** unwatched, **60 %** watched. Locomotion + contact (bodies) another 34 %. The ball, laws,
officials, events and stats are together about 6 %: not worth touching.

| | watched | unwatched (default) |
|---|---:|---:|
| ticks per match | 162,000 | 81,000 |
| timed total us/tick | 25.3 | 27.1 (rate halves, work per tick does not) |
| ms per match (engine loop, 1 core) | 4,650 (4.8 s in the older bench) | 2,150 (2.2 s) |
| allocated per match | 0.7 MB | 0.4 MB (about 5 bytes/tick: allocation is a non-issue) |
| season, 132 games, 1 core | 615 s | 284 s (2.4x the target) |
| season, 4 threads | 154 s | 71 s (inside 120 s) |

Existing bench cross-check: a 6-game match day on 4 threads takes 4.4 s unwatched, 9.5 s watched (budget 2 s).

Reading: the 2-minute season target is already met on 4 threads **unwatched** (71 s, only if the day loop really runs 4 matches
at once and nothing else; the 4 P+E mix scales a little worse than 4x, so expect ~80 s), but not on one core (284 s), and the
cup, friendlies and replays of the player's own match (watched clock) add on top. The old budget of 1 s per match is missed by
2.2x on this laptop (E-19e measured it on a faster box). To get 132 games under 120 s on ONE core a match must cost under 0.9 s:
a 2.4x cut. On 4 threads, 1.0 s a match would give a season in about 35 s.

## Hotspots (read from the code; the shares above are measured)
1. `DecisionSystem.think` -> `ranking` (`ai/DecisionSystem.java:473-515`): for every thinking man, `quickTime` (a quadratic with
   a `sqrt`, `:1294`, `:1323`) for each of the other 21 men plus `intercept` (3 refinements, `:1300`), recomputed from his own
   noisy belief although the inputs (believed ball) are nearly the same for 22 men. About 22 x 22 solves per think round.
2. `DecisionSystem.withBall` (`:624-777`): for the one man on the ball, a loop over mates, each calling `nearestOpponent` (`:1348`,
   a scan of 22) and `laneClearance` (`:1363`, another scan with a `sqrt`) twice-thrice (ground, lofted, through): about
   10 mates x (3 x 11 opponents) distance tests per think of the carrier; a carrier thinks at the full rate (inside the 15 m band).
3. `PerceptionSystem.refresh` (`ai/PerceptionSystem.java:133-171`): per refresh, 22 other men x (a `sqrt`, a cone test, 4 RNG
   draws) = 88+ `RandomSource.nextDouble()` calls through an interface per man per think; every man refreshes at the think rate
   (bands skip far men by 1/3-1/6 but not the 15 m group), and the 22 x 22 belief matrix is rebuilt although most pairs are far
   from the man's attention. Also the per-tick snapshot copy (`:100-117`) runs every tick, not only on thinks.
4. `LocomotionSystem.update` (`body/LocomotionSystem.java:74-145`, `StrictMath.atan2` at `:145`): 22 bodies every tick at 30/15 Hz;
   `StrictMath` is slower than `Math` intrinsics (used on purpose: JDK 17 `StrictMath.sin/cos` allocate, and determinism).
   It is 22 % and its cost per tick does NOT fall with the 15 Hz profile (6.1 us vs 5.5 us), so it halves in time only through tick count.
5. `ContactSystem.update` (`body/ContactSystem.java:98-118`): all pairs i<j (231) every tick with no spatial cull before the
   narrow test, 10-12 %. A cheap x-sorted or grid broad phase prunes most pairs (men are 5-40 m apart).

## Proposed E-19b cards (proposals, expected gains on the unwatched season; WORKSTATION decides)
| Card | What | Expected gain |
|---|---|---|
| E-19b-1 | Share the per-think ranking: compute `quickTime` for the 22 men once per think round from the TRUE (or one shared lagged) ball, not per observer; keep per-man noise only for his own time. Cache `intercept` per round. | -10 to -15 % of total (a third of Decision) |
| E-19b-2 | `withBall` scans: precompute nearest-opponent distance per mate once per carrier think and reuse it for ground/loft/through; skip lane tests for mates with `dp > shortM` early; limit candidates to the 5-6 nearest/most advanced. | -5 to -8 % |
| E-19b-3 | Perception: refresh only the men within the attention radius per refresh (beliefs of far men decay or are copied from the last refresh), and draw noise from one batch (a plain `long` xorshift per man instead of the interface call). | -8 to -12 % (changes seeds: re-pin goldens, re-run CAL-01) |
| E-19b-4 | `ContactSystem` broad phase (x-sort sweep or 20 m grid) before pair tests. | -6 to -9 % |
| E-19b-5 | Run `LocomotionSystem` for far, steady bodies (no command change, no contact) at half rate or replace `StrictMath.atan2` by a table/`Math.atan2` under a determinism proof. | -5 to -10 % |

All five together plausibly bring the unwatched match from 2.15 s to about 1.2-1.4 s (season 1 core ~170 s, 4 threads ~45 s).
The 0.9 s one-core goal needs also lower AI bands (e.g. `every` 1/4/8) and a cheaper locomotion; each goes through CAL-01 (goals per
game within the E-20 bands). Because the AI is 54 % and the bodies 34 %, only the AI and body cards are worth carding; ball,
laws, officials, events, crowd and stats (6 %) are not.

## Caveats
Stub sides and uniform dry pitch: real squads (E-17) change possession and carrier-think counts a little. The profile ignores
the day loop, the result recorder and the viewer; a real season on ECS (`EcsSeasonSoakTests`, `-Dfuttoboru.soak=true`) adds those.
