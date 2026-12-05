package com.rndmodgames.futtoboru.match.ecs.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.action.ActionParams;
import com.rndmodgames.futtoboru.match.ecs.action.ActionRecord;
import com.rndmodgames.futtoboru.match.ecs.action.ActionSystem;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * CAL-25: a side three or more goals behind loses heart: its men play with more input noise, a step per goal of
 * deficit (capped), so a beaten side is beaten by more (wins by five or more about one match in nine, as 1888-93);
 * a side two behind, level or ahead plays as before. Checked on the first actions of a seeded match played twice, once
 * from 0-0 and once with the score set: same state up to them, so only the score moves their noise.
 */
class LostHeartTest {

    /** The noise factor of the first action by {@code team} in a seeded match starting at {@code home}-{@code away}. */
    private static double firstNoise(Team team, int home, int away) {
        AiSystemsTest.Match m = new AiSystemsTest.Match(7, TeamStyle.COMBINATION, TeamStyle.DRIBBLING, 45,
                new PhysicsParams());
        m.play.homeGoals = home;
        m.play.awayGoals = away;
        ActionSystem actions = m.w.engine().getSystem(ActionSystem.class);
        for (int t = 0; t < 30 * 60; t++) {
            m.w.tick();
            for (int k = 0; k < actions.recordCount(); k++) {
                ActionRecord r = actions.record(k);
                if (r.team == team.ordinal() && r.outcome == ActionRecord.KICKED) {
                    return r.noiseFactor;
                }
            }
        }
        throw new AssertionError("no kick by " + team);
    }

    @Test
    void aSideFourDownPlaysNoisierAndOneTwoDownOrAheadDoesNot() {
        ActionParams a = new ActionParams();
        assertTrue(a.heartGain > 0, "on by default");
        double level = firstNoise(Team.HOME, 0, 0);
        double steps = Math.min(4 - a.heartFromGoals + 1, a.heartMaxSteps);
        assertEquals(level * (1 + a.heartGain * steps), firstNoise(Team.HOME, 0, 4), 1e-9, "four down");
        assertEquals(level, firstNoise(Team.HOME, 0, 2), 1e-12, "two down: no change");
        assertEquals(level, firstNoise(Team.HOME, 4, 0), 1e-12, "ahead: no change");
        double cap = Math.min(20 - a.heartFromGoals + 1, a.heartMaxSteps);
        assertEquals(level * (1 + a.heartGain * cap), firstNoise(Team.HOME, 0, 20), 1e-9, "capped");
    }
}
