package com.rndmodgames.futtoboru.match.ecs.ai;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.ActionRecord;
import com.rndmodgames.futtoboru.match.ecs.action.ActionSystem;
import com.rndmodgames.futtoboru.match.ecs.laws.LawRecord;
import com.rndmodgames.futtoboru.match.ecs.laws.LawsSystem;
import com.rndmodgames.futtoboru.match.ecs.pitch.Restart;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.match.ecs.pitch.Vec3;

/**
 * FIX-DEADBALL: (1) a throw-in by his own corner flag goes into the field, never back over his own goal line; (2) a
 * clearance is aimed to land in play: before, a man under pressure in the other half "cleared" 40 m on, the aim was
 * clamped onto the goal line and the ball rolled dead (~57 goal kicks a match).
 */
class DeadBallAimTest {

    private static final double HL = AiSystemsTest.PITCH.halfLength();
    private static final double HW = AiSystemsTest.PITCH.halfWidth();

    @Test
    void aThrowInByHisOwnCornerFlagGoesIntoTheField() {
        AiParams ai = new AiParams();
        for (long seed : new long[] { 3, 5, 11 }) {
            for (int flank : new int[] { -1, 1 }) {
                AiSystemsTest.Match m = new AiSystemsTest.Match(seed, TeamStyle.COMBINATION, TeamStyle.DRIBBLING, 45);
                m.w.runTicks(60);
                // home defends west: a throw-in to home 3 m from the west goal line
                m.w.engine().getSystem(LawsSystem.class).award(new Restart(RestartType.THROW_IN, Team.HOME,
                        new Vec3(-HL + 3, flank * HW, 0), true, false, true));
                ActionSystem actions = m.w.engine().getSystem(ActionSystem.class);
                LawsSystem laws = m.w.engine().getSystem(LawsSystem.class);
                ActionRecord thrown = null;
                boolean cornerGiven = false;
                for (int t = 0; t < 30 * 12 && !cornerGiven; t++) {
                    m.w.tick();
                    for (int k = 0; k < actions.recordCount() && thrown == null; k++) {
                        ActionRecord r = actions.record(k);
                        if (r.outcome == ActionRecord.THROWN && r.team == Team.HOME.ordinal()) {
                            thrown = r;
                            double tx = r.targetX;
                            assertTrue(tx >= -HL + ai.throwOwnLineMarginM - 1e-9,
                                    "seed " + seed + ": never to a man by his own goal line: " + tx);
                            assertTrue(r.afterVx > -1, "seed " + seed + ": not back toward his own goal: " + r.afterVx);
                        }
                    }
                    for (int k = 0; k < laws.recordCount(); k++) {
                        LawRecord r = laws.record(k);
                        cornerGiven |= thrown != null && r.restartType == RestartType.CORNER_KICK.ordinal()
                                && r.restartTeam == Team.AWAY.ordinal() && r.type != LawRecord.RESTART_TAKEN
                                && m.w.tickCount() - thrown.tick < 30 * 4;
                    }
                }
                assertTrue(thrown != null, "seed " + seed + ": the throw was taken");
                assertTrue(!cornerGiven, "seed " + seed + ": the throw did not run over his own goal line");
            }
        }
    }

    @Test
    void clearancesAreAimedToLandInPlay() {
        AiParams ai = new AiParams();
        AiSystemsTest.Match m = new AiSystemsTest.Match(7, TeamStyle.DRIBBLING, TeamStyle.COMBINATION, 6);
        ActionSystem actions = m.w.engine().getSystem(ActionSystem.class);
        int clears = 0;
        while (!m.play.fullTime()) {
            m.w.tick();
            for (int k = 0; k < actions.recordCount(); k++) {
                ActionRecord r = actions.record(k);
                if (r.intent != ActionIntent.CLEAR || r.outcome != ActionRecord.KICKED || r.team < 0) {
                    continue;
                }
                clears++;
                int s = m.play.attackSign(Team.values()[r.team]);
                assertTrue(s * r.targetX <= HL - ai.clearLandMarginM + 1e-9,
                        "a clearance aimed " + (HL - s * r.targetX) + " m short of the goal line");
            }
        }
        assertTrue(clears > 0, "the sides cleared the ball");
    }
}
