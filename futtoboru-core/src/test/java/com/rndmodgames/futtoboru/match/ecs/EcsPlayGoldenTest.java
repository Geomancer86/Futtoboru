package com.rndmodgames.futtoboru.match.ecs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.TickProfiles;

/**
 * Golden hashes of {@code EcsMatchEngine.play} over full matches (162,000 ticks); see BallPhysicsTest for the rule.
 * Moved out of MatchWorldTest by E-15 when the match became a real one (about 2 s each).
 *
 * <p>History: E-13 (ecs-0.2) 22 standing bodies; E-14 (ecs-0.3) skills, action command, possession; E-16 (ecs-0.4)
 * officials and the laws' play state, nobody kicks off. Re-pinned by E-15 (ecs-0.5): the player AI plays the match
 * (TeamTacticsComponent on two TEAM entities and a PerceptionComponent per player appended to the hashed components),
 * so the hash now pins a full match with goals. Re-pinned by E-16b (ecs-0.6): AthleteComponent keeper flag hashed,
 * the ball bounces off posts and bars, forwards play up and run in behind, offsides are given. Re-pinned by E-DET
 * (ecs-0.7): RandomSource has its own Gaussian, so these hashes are the same on every JDK (17.0.2, 25, ...).
 * Re-pinned by E-20 (ecs-0.8) calibration: home advantage (the away side's noise x 1.3 on the home ground) and the
 * contact injury rate cut to a fifth (E-20c, ecs-0.9: shot range 28 to 27 m, re-pinned); the dry match went from 7-6 to 4-2, the wet one is 6-2.
 * Re-pinned by FIX-DEADBALL (ecs-0.14): clearances aim to land 25 m short of the goal line, throw-ins never go back
 * toward the thrower's own goal line (dry m1 now 3-0, 28 goal kicks instead of ~60).
 * Re-pinned by E-19d (ecs-0.15): shot weight 1.4 to 1.45 puts the 30 Hz clock back in the draw band (the tick
 * profile itself moves no bit at 30 Hz); dry m1 now 3-4, wet m2 3-1.
 * Re-pinned by E-21-PUSH (ecs-0.17): a man on the ground (knocked down, or injured off until helped off beyond the
 * touchline after 20 s) is not shoved, runners are stopped by him or steer round him; dry m1 now 2-3, wet m2 4-3.
 * Re-pinned by FIX-CAL-DRAWS (ecs-0.18): shot weight 1.45 to 1.5 puts the 30 Hz clock back in the draw band after
 * E-21-PUSH (21.2 % to 18.9 % draws); dry m1 now 3-4, wet m2 4-0.
 * ECS-WIND (ecs-0.19): the game's toss and the wind; m1 and m2 are still days with the engine's own coin, so their
 * hashes stay; a gale case m3 is pinned (4-1 to the side with the gale at its back first).
 * Re-pinned by AI-S1 (B-06H stage 1, ecs-0.20): BrainComponent and TeamPhaseComponent hashed, role holds and exit
 * hysteresis, marker keeps his man, no overlap left on a man lying down; dry m1 now 1-3, wet m2 3-2.
 * Re-pinned by AI-S1B (B-06H stage 1 end, ecs-0.22): phase parameter sets and brain profiles from brains.json (today's
 * values), sticky utility and the dribble hold, profile and choice hashed; dry m1 now 3-1, wet m2 4-5, gale 6-4.
 * Re-pinned by ENG-PERF3 (FUT-03 A-06, ecs-0.23): counter-based perception noise, beliefs computed when read (the
 * PerceptionComponent hashes the refresh inputs); dry m1 now 4-1, gale 4-5, unwatched dry 1-0.
 * Re-pinned by ENG-30HZ (FUT-03 A-12 C, ecs-0.24): the unwatched clock is the watched one (30 Hz, AI 7.5 Hz, wShot
 * 1.34, the AI bands); play-dry/rain/gale run the engine's own clock and do not move; unwatched dry and rain
 * re-pinned (their trails equal the watched clock's).
 * Re-pinned by ENG-SHOT (FUT-03 "shot and save", ecs-0.25): B-01 keeper dive (body dive state and the move's dive flag
 * hashed), B-02 shot aims, A-11 two contact relaxation passes; all five matches move (dry m1 now 0-0, gale 1-1,
 * unwatched dry 1-0). No tuning: goals fall until the CAL pass of this wave.
 * Re-pinned by CAL-SHOT (FUT-03 CAL pass, ecs-0.26): keeper dive tuning in engine/ticks.json (dive reach 0.10-0.45 m,
 * catch x0.6, dive speed 2.5-5.0 m/s); only the two unwatched matches move (unwatched dry now 1-2), play-dry/rain/gale
 * run the engine's own defaults and keep their hashes.
 * Re-pinned by ENG-MEN1 (FUT-03 "between men" part 1, ecs-0.27): B-03 pass safety as a race and pass weight, B-05
 * close control (touch size, direction, shield), B-04 the lunging tackle (tackling and concentration now engine
 * inputs), B-16 trips, pushes and outfield handball as fouls on appeal; all five matches move. No tuning.
 * Re-pinned by ENG-MEN2 (FUT-03 "between men" part 2, ecs-0.29): B-14 all 21 ratings + real condition (hashed skill
 * shares, set-piece tag, previous touch), A-07 one shared ball ranking per side (hashed on the brain), B-07 steering;
 * all five matches move. No tuning.
 * Re-pinned by AI-S2 (FUT-03 B-06H stage 2, ecs-0.31): behaviour trees for the restarts and the 1888 keeper (B-12,
 * B-13; the tree cursor hashed on the brain); all five matches move. No tuning.
 * Re-pinned by AI-S3 (FUT-03 B-06H stage 3, ecs-0.32): GOAP short plans (plan on the brain, plan board on the team
 * phase), Football sense in the engine (skill sense and condition hashed; noise, late reactions, options seen, duty,
 * reviews); all five matches move (dry m1 now 2-0, gale 2-0, unwatched dry 4-3). No tuning.
 * Re-pinned by ENG-TEAM1 (FUT-03 "team and era" part 1, ecs-0.33): B-08 unit defending (jockey, cover, marking
 * duties; brain jockey hashed), B-09 support spots and runs (+ S3-07; spots on the team phase hashed), B-10 goalmouth
 * and keeper rush, B-11 aerial play, FIX-BYLINE (dribblers slow near a line); all five matches move. No tuning.
 * Re-pinned by ENG-TEAM2 (FUT-03 "team and era" part 2, ecs-0.34): A-10 wind gusts and kicks aimed through the
 * wind, B-17 the captain's stance at dead balls (line height), B-15 perception behind a man's back; all five
 * matches move (the stub men are average, so the captain moves the still days only from minute 46 on; the engine's
 * own inputs are uniform, so no patches). No tuning.
 * Re-pinned by ENG-VOICES (FUT-03 B-19 "voices on the pitch", ecs-0.35): shouts heard in range (VoiceComponent
 * hashed on the ball), the captain's relay of phases, appeals heard by the officials, the crowd's noise field
 * (hashed on the crowd), home-umpire lean under pressure, the 1888 bench; all five matches move (dry m1 now 3-2,
 * gale 2-1, unwatched dry 2-2). No tuning.
 * Re-pinned by FATIGUE-BITE (ecs-0.81): tiredness bites late (engine/ticks.json body.bite*, action.bite*); the two
 * unwatched matches move, play-dry/rain/gale run the engine defaults (no bite) and keep theirs.
 * Re-pinned by CAL-25 (ecs-0.50): a side three or more down loses heart (input noise up); the gale (now 3-4) and the
 * unwatched rain match move, play-dry/rain and unwatched dry never see a three-goal deficit and keep theirs.
 * Re-pinned by TAC-CAL (CAL pass after Tactics Core TAC-08/TAC-11, ecs-0.43): dry roll drag 1.475 to 2.1 and dribble
 * space 4.7 to 4.5 m in engine/ticks.json; the two unwatched matches move, play-dry/rain/gale run the engine defaults
 * and keep theirs.
 * Re-pinned by CAL-C (FUT-03 CAL pass "team and era", ecs-0.36): voices (emit 0.02, cooldown 2700, hold 240, order
 * gap 3600), era simplicity 0.13, heading readiness x1.3, away noise 0.45 and wet ball noise 0.3 in engine/ticks.json;
 * the two unwatched matches move, play-dry/rain/gale run the engine defaults and keep theirs.
 * Re-pinned by ENG-FIX1 (FUT-03 carry-overs, ecs-0.37): GOAP one-twos and cut-backs that come off (plan timing, board
 * expiry per step, the return into the giver's run, the channel where the cross is on), the aerial duel (new
 * {@code action:duel} fork) and the cover man and marker jumping for a high ball; all five matches move
 * (dry m1 now 2-3, gale 5-2, unwatched dry 7-1). No tuning.
 * Re-pinned by CAL-D (FUT-03 CAL pass, ecs-0.38): roll drag dry/wet/muddy/frozen 1.475/1.1/1.475/0.7375, injury
 * risk 0.002 and plan bonus 0.8 in engine/ticks.json; the two unwatched matches move,
 * play-dry/rain/gale run the engine defaults and keep theirs.
 * Re-pinned by CAL-MEN2 (FUT-03 CAL pass, ecs-0.30): worst keeper dive reach 0.10 to 0.22 m and trip appeal 0.2 to
 * 0.17 in engine/ticks.json; the two unwatched matches move, play-dry/rain/gale run the engine defaults and keep theirs.
 * Re-pinned by CAL-MEN1 (FUT-03 CAL pass, ecs-0.28): trip/push appeals 0.2/0.1, dribbleSpaceM 4.7 and awayNoiseGain
 * 0.55 in engine/ticks.json; the two unwatched matches move (dry now 7-0, rain 5-1);
 * play-dry/rain/gale run the engine defaults and keep their hashes.
 * Before: FIX-CORNERS (ecs-0.13): a ball nobody plays turns off an opponent's body in its path, parries leave
 * the hands where they met the ball, shot range 26 to 26.5 m; the dry match went from 5-2 with no corner to 4-2 with 5-2 corners.
 * Before: CAL-01b (ecs-0.12): shot range 27 to 26 m, CALM talk keeps its range, away noise gain 0.3 to 0.45.
 * Before: E-23 (ecs-0.11): seeded toss. Before: E-18 (ecs-0.10): the crowd sections (CrowdComponent hashed) and their small confidence effect on noise.
 */
@Tag("slow")
class EcsPlayGoldenTest {

    static final long GOLDEN_PLAY_DRY = 0xafdc0155895a6ad3L;
    static final long GOLDEN_PLAY_RAIN = 0x0c4fe801bf2196daL;
    /** A-02: the same two matches on the unwatched clock (ENG-30HZ: the data's one 30 Hz clock), pinned at last. */
    static final long GOLDEN_UNWATCHED_DRY = 0x0402bd160b8e7904L; // FATIGUE-BITE (ecs-0.81)
    static final long GOLDEN_UNWATCHED_RAIN = 0x750f1ec6e8028c37L; // FATIGUE-BITE (ecs-0.81)

    /**
     * A-02: each golden match also has a per-minute hash trail (src/test/resources/ecs-golden), so a failure names the
     * first bad minute; see {@link StateTrails} for re-pinning.
     */
    @Test
    void playIsDeterministicAndPinnedByAGoldenHash() {
        EcsMatchEngine engine = new EcsMatchEngine();
        RandomSource game = RandomSource.seeded(1888L);
        EcsMatchInput dry = new EcsMatchInput("m1", new UniformPitch(Surface.DRY, PitchConditions.DRY));
        EcsMatchInput rain = new EcsMatchInput("m2", new UniformPitch(Surface.WET, PitchConditions.RAIN));
        StateTrails.Run runA = StateTrails.play(engine, dry, game.fork("match:m1"));
        StateTrails.Run runB = StateTrails.play(engine, rain, game.fork("match:m2"));
        EcsMatchResult a = runA.result();
        EcsMatchResult b = runB.result();
        StateTrails.assertGolden("play-dry", GOLDEN_PLAY_DRY, runA);
        StateTrails.assertGolden("play-rain", GOLDEN_PLAY_RAIN, runB);
        assertEquals(a, engine.play(dry, game.fork("match:m1")));
        assertEquals(162_000, a.ticks());
        assertEquals(EcsMatchEngine.ENGINE_VERSION, a.engineVersion());
        assertTrue(a.ballActions() > 1000, "a real match: " + a);
        // BKP §1.3 table, 400 g ball in rain: 476 g at half-time, 526 g at full time (dry ball stays 400 g).
        assertEquals(0.400, a.fullTimeBallMassKg(), 0);
        assertEquals(0.476, b.halfTimeBallMassKg(), 0.001);
        assertEquals(0.526, b.fullTimeBallMassKg(), 0.001);
        assertEquals(GOLDEN_PLAY_DRY, a.finalStateHash(), () -> "dry " + Long.toHexString(a.finalStateHash()) + " " + a);
        assertEquals(GOLDEN_PLAY_RAIN, b.finalStateHash(),
                () -> "rain " + Long.toHexString(b.finalStateHash()) + " " + b);
    }

    /**
     * ECS-WIND (ecs-0.19): a gale down the ground, the home captain winning the toss and taking it at his back first.
     * DRY and RAIN above are still days with the engine's own coin, so ECS-WIND left them as they were.
     */
    static final long GOLDEN_PLAY_GALE = 0xce64bc2cd9701321L; // CAL-25 (ecs-0.50)

    @Test
    void aGaleIsDeterministicAndPinnedByAGoldenHash() {
        EcsMatchEngine engine = new EcsMatchEngine();
        RandomSource game = RandomSource.seeded(1888L);
        EcsMatchInput gale = new EcsMatchInput("m3", new UniformPitch(Surface.DRY, PitchConditions.DRY)).withWind(
                new EcsMatchInput.Wind(18.9, false),
                new EcsMatchInput.Toss(com.rndmodgames.futtoboru.match.ecs.pitch.Team.HOME,
                        EcsMatchInput.Toss.Choice.WIND_FIRST));
        EcsMatchResult a = engine.play(gale, game.fork("match:m3"));
        assertEquals(a, engine.play(gale, game.fork("match:m3")));
        assertEquals(GOLDEN_PLAY_GALE, a.finalStateHash(),
                () -> "gale " + Long.toHexString(a.finalStateHash()) + " " + a);
    }

    /** A-02: the unwatched clock had no golden; these pin the two matches above at it, with their trails. */
    @Test
    void unwatchedClockIsPinnedByAGoldenHashAndTrail() {
        TickProfiles data = TickProfiles.loadDefault();
        TickProfile unwatched = data.unwatched(null);
        EcsMatchEngine engine = new EcsMatchEngine(data.apply(new PhysicsParams(), unwatched));
        assertEquals(unwatched, engine.tickProfile());
        RandomSource game = RandomSource.seeded(1888L);
        EcsMatchInput dry = new EcsMatchInput("m1", new UniformPitch(Surface.DRY, PitchConditions.DRY));
        EcsMatchInput rain = new EcsMatchInput("m2", new UniformPitch(Surface.WET, PitchConditions.RAIN));
        StateTrails.Run a = StateTrails.play(engine, dry, game.fork("match:m1"));
        StateTrails.Run b = StateTrails.play(engine, rain, game.fork("match:m2"));
        assertEquals(90L * 60 * unwatched.tickHz(), a.result().ticks());
        assertEquals(91, a.trail().size(), "kick-off + 90 minutes");
        StateTrails.assertGolden("unwatched-dry", GOLDEN_UNWATCHED_DRY, a);
        StateTrails.assertGolden("unwatched-rain", GOLDEN_UNWATCHED_RAIN, b);
        assertEquals(a.result(), engine.play(dry, game.fork("match:m1")), "play() is the same match");
        // ENG-30HZ (A-12 C): the same seed on the watched clock is the same match, minute by minute
        EcsMatchEngine watchedEngine = new EcsMatchEngine(data.apply(new PhysicsParams(), data.watched()));
        StateTrails.Run w = StateTrails.play(watchedEngine, dry, game.fork("match:m1"));
        assertEquals(-1, StateTrails.firstBadMinute(a, w), "watched and unwatched part at a minute");
        assertEquals(a.result(), w.result(), "watched or not, the same result");
    }
}
