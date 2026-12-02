package com.rndmodgames.futtoboru.match.ecs;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.report.MatchStats;
import com.rndmodgames.futtoboru.engine.report.MatchStats.Row;

/**
 * FIX-CORNERS: seeded ECS matches give corners. Before the fix (balls went through bodies, parries came straight back)
 * six seeded matches had 3 corners against ~60 goal kicks a match. Placeholder band (D30): a few a match per side.
 */
@Tag("slow")
class EcsCornersPlayTest {

    private static final int MATCHES = 6;

    @Test
    void seededMatchesGiveCornersAtAPlausibleRate() {
        int corners = 0;
        int withCorners = 0;
        StringBuilder line = new StringBuilder();
        for (int k = 1; k <= MATCHES; k++) {
            String key = "m" + k;
            EcsMatchResult r = new EcsMatchEngine().play(new EcsMatchInput(key, new UniformPitch(Surface.DRY,
                    PitchConditions.DRY)), RandomSource.seeded(1888L).fork("match:" + key));
            MatchStats s = MatchStats.decode(r.stats());
            int c = s.value(Row.CORNERS, true) + s.value(Row.CORNERS, false);
            corners += c;
            withCorners += c > 0 ? 1 : 0;
            line.append(String.format(" %s %d-%d (goals %d-%d)", key, s.value(Row.CORNERS, true),
                    s.value(Row.CORNERS, false), s.value(Row.GOALS, true), s.value(Row.GOALS, false)));
        }
        System.out.println("FIX-CORNERS corners" + line + " total " + corners);
        assertTrue(withCorners >= MATCHES - 1, "corners in nearly every match:" + line);
        double perMatch = corners / (double) MATCHES;
        assertTrue(perMatch >= 2 && perMatch <= 16, "a few a match per side: " + perMatch + line);
    }
}
