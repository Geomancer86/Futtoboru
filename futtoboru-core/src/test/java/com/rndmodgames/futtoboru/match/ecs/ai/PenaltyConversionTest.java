package com.rndmodgames.futtoboru.match.ecs.ai;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.action.ActionRecord;
import com.rndmodgames.futtoboru.match.ecs.action.ActionSystem;
import com.rndmodgames.futtoboru.match.ecs.ai.bt.BtLibrary;
import com.rndmodgames.futtoboru.match.ecs.laws.LawsSystem;
import com.rndmodgames.futtoboru.match.ecs.laws.RulesProfile;
import com.rndmodgames.futtoboru.match.ecs.pitch.Restart;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.match.ecs.pitch.Vec3;

/**
 * CAL-25: a penalty kick (1891 laws, the default trees, average stub men, fresh, dry, nobody tired) usually goes in:
 * 87 of 100 seeded kicks, held to 70-95 here; in league matches (real takers and keepers, tired legs, wet balls) it
 * comes to about 70-75 %, the era's rate. Before CAL-25 the keeper read the dead ball like any shot, ran across with
 * it and dived early: about one kick in five went in on these men, 40 % in matches.
 */
class PenaltyConversionTest {

    private static final double YARD = 0.9144;
    private static final int KICKS = 100;

    /** Goals from {@code KICKS} seeded penalty kicks with the keeper's penalty dive lead {@code leadS}. */
    private static int goals(double leadS) {
        double hl = AiSystemsTest.PITCH.halfLength();
        BtLibrary trees = BtLibrary.loadDefault();
        int goals = 0;
        for (int seed = 1; seed <= KICKS; seed++) {
            PhysicsParams p = new PhysicsParams();
            p.ai.trees = trees;
            p.ai.penaltyKeeperDiveLeadS = leadS;
            p.rules = RulesProfile.forSeason(1891);
            AiSystemsTest.Match m = new AiSystemsTest.Match(seed, TeamStyle.COMBINATION, TeamStyle.DRIBBLING, 45, p);
            m.w.runTicks(60);
            int s = m.play.attackSign(Team.HOME);
            m.w.engine().getSystem(LawsSystem.class).award(new Restart(RestartType.PENALTY_KICK, Team.HOME,
                    new Vec3(s * (hl - 12 * YARD), 0, 0), false, true, true));
            ActionSystem actions = m.w.engine().getSystem(ActionSystem.class);
            int before = m.play.homeGoals;
            boolean kicked = false;
            boolean settled = false;
            // settled as the match log settles it: a goal, the ball out, or anybody's next touch
            for (int t = 0; t < 30 * 20 && !settled; t++) {
                m.w.tick();
                for (int k = 0; k < actions.recordCount(); k++) {
                    ActionRecord r = actions.record(k);
                    if (!kicked) {
                        kicked = r.team == Team.HOME.ordinal() && r.outcome == ActionRecord.KICKED;
                    } else {
                        settled = true;
                    }
                }
                if (m.play.homeGoals > before) {
                    goals++;
                    settled = true;
                } else if (kicked && !m.play.inPlay()) {
                    settled = true;
                }
            }
        }
        return goals;
    }

    @Test
    void aPenaltyKickUsuallyGoesIn() {
        int scored = goals(new AiParams().penaltyKeeperDiveLeadS);
        assertTrue(scored >= 70 && scored <= 95, scored + " of " + KICKS + " penalty kicks scored");
    }
}
