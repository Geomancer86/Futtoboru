package com.rndmodgames.futtoboru.match.ecs;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;

/**
 * ENG-SIGHT-b: thick fog against a clear day, the same seeds and the same dry ground (only sight differs): the men
 * read far mates worse and trust long balls into the fog less, so fewer long balls are played and fewer of them find a
 * man, while the match is still football (goals are scored). ENG-SIGHT-c: the sides' adaptation (a shorter game, only
 * the safer long balls) is switched off here, so the test reads perception alone (with it on, the fewer long balls
 * played find a man about as often as on a clear day: 22.1 % against 21.4 %; {@code SightAdaptationMatchTest}).
 */
@Tag("slow")
class SightEffectTest {

    private static final int MATCHES = 4;

    /** Pooled over the matches: goals, long balls, long balls found, passes along the ground. */
    private static long[] play(Sight sight) {
        PhysicsParams p = new PhysicsParams();
        p.ai.sightLoftShift = 0;
        p.ai.sightPassShift = 0;
        p.ai.sightShortPassShiftM = 0;
        p.ai.sightBackLineShiftM = 0;
        p.ai.sightKeeperHomeShift = 0;
        p.ai.sightWingerWidthShift = 0;
        return IntStream.range(0, MATCHES).parallel().mapToObj(s -> {
            EcsMatchInput in = new EcsMatchInput("fog" + s, new UniformPitch(Surface.DRY, PitchConditions.DRY))
                    .withSight(sight);
            EcsMatchResult r = new EcsMatchEngine(p).play(in, RandomSource.seeded(1888L + s).fork("match:fog" + s));
            long[] t = { r.homeGoals() + r.awayGoals(), 0, 0, 0 };
            for (MatchEvent e : r.events().of(MatchEventType.PASS)) {
                if (e.passLong()) {
                    t[1]++;
                    t[2] += e.passFound() ? 1 : 0;
                } else {
                    t[3]++;
                }
            }
            return t;
        }).reduce(new long[4], (a, b) -> new long[] { a[0] + b[0], a[1] + b[1], a[2] + b[2], a[3] + b[3] });
    }

    @Test
    void fogLowersTheLongBallCompletionShare() {
        long[] clear = play(Sight.CLEAR);
        long[] fog = play(new Sight(80, List.of())); // the thickest fog the weather makes (MatchSight)
        double clearShare = clear[2] / (double) clear[1];
        double fogShare = fog[2] / (double) fog[1];
        String why = "clear " + java.util.Arrays.toString(clear) + " fog " + java.util.Arrays.toString(fog);
        assertTrue(fogShare < clearShare, "a long ball into fog finds a man less often: " + why);
        assertTrue(fog[1] < clear[1], "fewer long balls in fog: " + why);
        assertTrue(fog[0] >= MATCHES, "still football: goals are scored in fog: " + why);
    }
}
