package com.rndmodgames.futtoboru.match.ecs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.ai.SightAdaptation;
import com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;

/**
 * ENG-SIGHT-c: in a foggy match both sides adapt (a shorter game, a lower ball), the same seed plays the same match,
 * and a clear day plays bit for bit as with no adaptation at all. The pooled "shorter and lower" check plays whole
 * matches ({@link #inTheFogTheSidesPlayShorterAndLower}, slow tier).
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class SightAdaptationMatchTest {

    private static final Sight THICK_FOG = new Sight(80, List.of());
    private static final TacticKnobs LONG_BALL = TacticKnobs.of(Map.of("loftUtility", 0.5), null, null, null);

    /** The engine's numbers with the adaptation switched off (every shift 0: the tactic itself). */
    private static PhysicsParams noAdaptation() {
        PhysicsParams p = new PhysicsParams();
        p.ai.sightLoftShift = 0;
        p.ai.sightPassShift = 0;
        p.ai.sightShortPassShiftM = 0;
        p.ai.sightBackLineShiftM = 0;
        p.ai.sightKeeperHomeShift = 0;
        p.ai.sightWingerWidthShift = 0;
        return p;
    }

    private static EcsMatchInput input(String key, int halfMinutes, Sight sight) {
        EcsMatchInput.Side home = EcsMatchInput.Side.stub().withTactics(List.of(LONG_BALL)); // a long-ball side
        return new EcsMatchInput(key, new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, halfMinutes, home,
                EcsMatchInput.Side.stub(), false).withSight(sight);
    }

    private static EcsMatchResult play(PhysicsParams p, EcsMatchInput in, long seed) {
        return new EcsMatchEngine(p).play(in, RandomSource.seeded(seed).fork("match:" + in.matchKey()));
    }

    @Test
    void theSameFoggyMatchPlaysTheSameAndTheAdaptationBites() {
        EcsMatchInput in = input("sightc", 3, THICK_FOG);
        EcsMatchResult a = play(new PhysicsParams(), in, 1890L);
        EcsMatchResult b = play(new PhysicsParams(), in, 1890L);
        assertEquals(a.finalStateHash(), b.finalStateHash(), "deterministic");
        assertEquals(a.sight(), b.sight());
        assertNotNull(a.sight(), "both sides adapted to the fog");
        SightAdaptation.Shift home = SightAdaptation.decode(a.sight(), true);
        SightAdaptation.Shift away = SightAdaptation.decode(a.sight(), false);
        assertEquals(SightAdaptation.Cause.FOG, home.cause());
        assertTrue(home.permille() > away.permille(), "the long-ball side shifted more: " + a.sight());
        EcsMatchResult off = play(noAdaptation(), in, 1890L);
        assertNotEquals(a.finalStateHash(), off.finalStateHash(), "the adaptation changes the play");
    }

    @Test
    void aClearDayPlaysAsWithoutTheAdaptation() {
        EcsMatchInput in = input("sightc-clear", 3, Sight.CLEAR);
        EcsMatchResult on = play(new PhysicsParams(), in, 1889L);
        EcsMatchResult off = play(noAdaptation(), in, 1889L);
        assertEquals(off.finalStateHash(), on.finalStateHash());
        assertNull(on.sight());
        // a thin mist (a dry-ish day's 200 m) neither
        EcsMatchInput mist = input("sightc-mist", 3, new Sight(200, List.of()));
        assertEquals(play(noAdaptation(), mist, 1889L).finalStateHash(),
                play(new PhysicsParams(), mist, 1889L).finalStateHash());
    }

    private static final int MATCHES = 4;

    /** Pooled over the matches: long balls, passes along the ground. */
    private static long[] passes(PhysicsParams p) {
        return IntStream.range(0, MATCHES).parallel().mapToObj(s -> {
            EcsMatchResult r = play(p, input("fogc" + s, 45, THICK_FOG), 1890L + s);
            long[] t = { 0, 0 };
            for (MatchEvent e : r.events().of(MatchEventType.PASS)) {
                t[e.passLong() ? 0 : 1]++;
            }
            return t;
        }).reduce(new long[2], (a, b) -> new long[] { a[0] + b[0], a[1] + b[1] });
    }

    /** The producer's "done": in a foggy 1890 match ECS sides visibly play shorter and lower. */
    @Test
    @Tag("slow")
    void inTheFogTheSidesPlayShorterAndLower() {
        long[] adapted = passes(new PhysicsParams());
        long[] blind = passes(noAdaptation());
        double adaptedShare = adapted[0] / (double) (adapted[0] + adapted[1]);
        double blindShare = blind[0] / (double) (blind[0] + blind[1]);
        String why = "adapted " + java.util.Arrays.toString(adapted) + " without " + java.util.Arrays.toString(blind);
        assertTrue(adapted[0] < blind[0], "fewer long balls: " + why);
        assertTrue(adaptedShare < blindShare, "a smaller share of the passes in the air: " + why);
    }
}
