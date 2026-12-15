package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Locale;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchResult;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * FIX-REV88-D (REV88-08): Preston's 1888 ECS matches gave 27 own goals in 249 (11 %), one keeper two in a match: every
 * shot or header the keeper touched on its way in, or a defender's body deflected in, was credited as an own goal.
 * Seeded matches (stub sides, 1888-89 and 1965-66 English engines) now give an own-goal share inside the band, and the
 * goal list and the event log agree on it. Before the fix, seeds 500-511: 17 of 100 (1888), 7 of 30 (1965).
 * Band placeholder (D30): no sourced own-goal count in docs/data; modern leagues run near 3 %, widened for few goals.
 */
@Tag("slow")
class OwnGoalShareEcsTest {

    private static final double BAND_HI = 0.08;
    private static final int MATCHES = 12;

    private static EcsMatchEngine engine(LocalDate day, int season) {
        TickProfiles ticks = TickProfiles.loadDefault();
        PhysicsParams p = ticks.apply(new PhysicsParams().withEra(EraProfile.loadDefault().at(day), season),
                ticks.unwatched(null)).withTuning(EraScoring.ecsTuning(day, "england"));
        return new EcsMatchEngine(p);
    }

    private static void share(int year) {
        EcsMatchEngine engine = engine(LocalDate.of(year, 10, 1), year);
        int goals = 0, own = 0, ownEvents = 0;
        for (int m = 0; m < MATCHES; m++) {
            EcsMatchResult r = engine.play(new EcsMatchInput("og" + m,
                    new UniformPitch(Surface.DRY, PitchConditions.DRY)), RandomSource.seeded(500 + m).fork("match"));
            for (EcsMatchResult.Goal g : r.goals()) {
                goals++;
                own += g.lastTouch() != null && g.lastTouch() != g.scoringTeam() ? 1 : 0;
            }
            for (MatchEvent e : r.events().of(MatchEventType.GOAL)) {
                ownEvents += e.ownGoal() ? 1 : 0;
            }
        }
        double share = (double) own / Math.max(1, goals);
        System.out.println(String.format(Locale.ROOT, "FIX-REV88-D %d own goals %d of %d (%.1f%%), events %d", year,
                own, goals, 100 * share, ownEvents));
        assertTrue(goals > 0, "no goals in " + year);
        assertTrue(share <= BAND_HI, year + " own-goal share " + share + " over " + BAND_HI);
        assertTrue(own == ownEvents, year + " goal list " + own + " v event log " + ownEvents);
    }

    @Test
    void own1888GoalsStayRare() {
        share(1888);
    }

    @Test
    void own1965GoalsStayRare() {
        share(1965);
    }
}
