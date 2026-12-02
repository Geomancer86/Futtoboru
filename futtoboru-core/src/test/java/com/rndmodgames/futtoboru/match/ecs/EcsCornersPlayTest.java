package com.rndmodgames.futtoboru.match.ecs;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.report.MatchStats;
import com.rndmodgames.futtoboru.engine.report.MatchStats.Row;
import com.rndmodgames.futtoboru.match.ecs.laws.LawRecord;
import com.rndmodgames.futtoboru.match.ecs.laws.LawsSystem;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;

/**
 * FIX-CORNERS: seeded ECS matches give corners. Before the fix (balls went through bodies, parries came straight back)
 * six seeded matches had 3 corners against ~60 goal kicks a match. FIX-DEADBALL: goal kicks fell from ~57 a match
 * (clearances aimed onto the goal line) to a plausible count. Placeholder bands (D30): a few corners a match per side,
 * goal kicks 10 to 40 a match. E-19d: at both clocks of the data (watched 30 Hz, unwatched low rate with its tuning).
 */
@Tag("slow")
class EcsCornersPlayTest {

    private static final int MATCHES = 6;

    @Test
    void seededMatchesGiveCornersAndGoalKicksAtAPlausibleRate() {
        com.rndmodgames.futtoboru.engine.simulation.TickProfiles data =
                com.rndmodgames.futtoboru.engine.simulation.TickProfiles.loadDefault();
        for (TickProfile p : new TickProfile[] { data.watched(), data.unwatched(null) }) {
            check(new EcsMatchEngine(data.apply(new PhysicsParams(), p)), p.toString());
        }
    }

    private static void check(EcsMatchEngine engine, String clock) {
        int corners = 0;
        int withCorners = 0;
        int goalKicks = 0;
        StringBuilder line = new StringBuilder();
        for (int k = 1; k <= MATCHES; k++) {
            String key = "m" + k;
            EcsMatchEngine.Live live = engine.start(new EcsMatchInput(key, new UniformPitch(Surface.DRY,
                    PitchConditions.DRY)), RandomSource.seeded(1888L).fork("match:" + key));
            LawsSystem laws = live.world().engine().getSystem(LawsSystem.class);
            int gk = 0;
            while (!live.finished()) {
                live.tick();
                for (int j = 0; j < laws.recordCount(); j++) {
                    LawRecord r = laws.record(j);
                    if (r.type == LawRecord.OUT_OF_PLAY && r.restartType == RestartType.GOAL_KICK.ordinal()) {
                        gk++;
                    }
                }
            }
            MatchStats s = MatchStats.decode(live.result().stats());
            int c = s.value(Row.CORNERS, true) + s.value(Row.CORNERS, false);
            corners += c;
            goalKicks += gk;
            withCorners += c > 0 ? 1 : 0;
            line.append(String.format(" %s corners %d-%d goal kicks %d (goals %d-%d)", key, s.value(Row.CORNERS, true),
                    s.value(Row.CORNERS, false), gk, s.value(Row.GOALS, true), s.value(Row.GOALS, false)));
        }
        line.insert(0, " [" + clock + "]");
        System.out.println("FIX-DEADBALL" + line + " total corners " + corners + " goal kicks " + goalKicks);
        // E-19d: at ~2.4 corners a match (the low clock, N=528) a match without one is ~9 %: allow two of six
        assertTrue(withCorners >= MATCHES - 2, "corners in nearly every match:" + line);
        double perMatch = corners / (double) MATCHES;
        assertTrue(perMatch >= 1.5 && perMatch <= 16, "a few corners a match: " + perMatch + line);
        double gkPerMatch = goalKicks / (double) MATCHES;
        assertTrue(gkPerMatch >= 10 && gkPerMatch <= 40, "goal kicks a match: " + gkPerMatch + line);
    }
}
