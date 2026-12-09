package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCompiler;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.engine.tactics.TacticEffect;
import com.rndmodgames.futtoboru.engine.tactics.TacticEra;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.StateHash;
import com.rndmodgames.futtoboru.match.ecs.ai.LeadPlay;
import com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * TAC66-08 (D84 Q-5): "when ahead" on ECS. The condition (only a side that leads), the neutral default (no knob, the
 * same hash), the one compiled step both engines read (INST-PAR), needsEngine cleared, and the era's caution read from
 * dated data. The play effect is {@link LeadPlayEcsEffectTest}.
 */
class LeadPlayTest {

    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();

    private static PlayStateComponent score(int home, int away) {
        PlayStateComponent p = new PlayStateComponent();
        p.homeGoals = home;
        p.awayGoals = away;
        return p;
    }

    private static TacticEffect compile(String step) {
        Tactic t = new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null);
        if (step != null) {
            t.setStep("leadPlay", step);
        }
        return TacticCompiler.compile(t, TacticContext.neutral(1965), CAT);
    }

    private static long hash(PlayStateComponent p) {
        StateHash h = new StateHash();
        h.begin(null);
        p.hashInto(h);
        return h.value();
    }

    @Test
    void onlyTheSideAheadPlaysIt() {
        TacticKnobs waste = TacticKnobs.of(Map.of("keepBall", 1.0, "restartDelayS", 8.0), null, null, null);
        assertEquals(1.0, LeadPlay.keepBall(waste, score(1, 0), Team.HOME));
        assertEquals(8.0, LeadPlay.restartDelayS(waste, score(1, 0), Team.HOME));
        assertEquals(0.0, LeadPlay.keepBall(waste, score(1, 1), Team.HOME), "level: plays normally");
        assertEquals(0.0, LeadPlay.restartDelayS(waste, score(0, 2), Team.HOME), "behind: plays normally");
        assertEquals(8.0, LeadPlay.restartDelayS(waste, score(0, 2), Team.AWAY));
        assertEquals(0.0, LeadPlay.keepBall(TacticKnobs.NEUTRAL, score(3, 0), Team.HOME), "the default: nothing");
    }

    @Test
    void bothEnginesReadTheOneCompiledStepAndPlayOnIsNeutral() {
        for (String step : new String[] {null, "playOn"}) {
            for (TacticKnobs k : EcsMatchEngineAdapter.tacticsOf(new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null),
                    compile(step), CAT)) {
                assertSame(TacticKnobs.NEUTRAL, k, "play on is the default tactic, bit for bit");
            }
        }
        for (String step : new String[] {"keepBall", "wasteTime"}) {
            TacticCatalogue.Step s = CAT.step("leadPlay:" + step);
            assertFalse(s.needsEngine(), step + ": its ECS card has landed");
            assertEquals(TacticEra.Verdict.ALLOWED,
                    TacticEra.checkStep(CAT.setting("leadPlay"), step, s, 1965, null, false).verdict());
            Tactic t = new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null);
            t.setStep("leadPlay", step);
            TacticEffect e = TacticCompiler.compile(t, TacticContext.neutral(1965), CAT);
            assertEquals(step, e.step("leadPlay"));
            // instant: the step's ahead factors; ECS: the step's knobs, from the same compiled effect
            assertEquals(s.instant().conditions().get(TacticCatalogue.AHEAD).attack(), e.ahead().attack(), 1e-12);
            TacticKnobs k = EcsMatchEngineAdapter.tacticsOf(t, e, CAT).get(0);
            assertEquals(s.ecs().knobs().getOrDefault("keepBall", 0.0), k.value(TacticKnobs.Knob.KEEP_BALL), 1e-12);
            assertEquals(s.ecs().knobs().getOrDefault("restartDelayS", 0.0),
                    k.value(TacticKnobs.Knob.RESTART_DELAY_S), 1e-12);
        }
    }

    @Test
    void theWastedTimeIsHashedOnlyWhenThere() {
        PlayStateComponent a = score(1, 0);
        PlayStateComponent b = score(1, 0);
        assertEquals(hash(a), hash(b));
        b.wastedTicks[0] = 240;
        assertNotEquals(hash(a), hash(b));
        PlayStateComponent c = score(1, 0);
        c.wasteCautions[0] = 1;
        assertNotEquals(hash(a), hash(c));
    }

    @Test
    void theRefereeTakesNamesFromDatedData() {
        EraProfile era = EraProfile.loadDefault();
        assertFalse(new PhysicsParams().withEra(era.at(LocalDate.of(1898, 10, 1)), 1898).laws.timeWastingCaution);
        assertFalse(new PhysicsParams().withEra(era.at(LocalDate.of(1938, 8, 31)), 1937).laws.timeWastingCaution);
        assertTrue(new PhysicsParams().withEra(era.at(LocalDate.of(1938, 9, 1)), 1938).laws.timeWastingCaution);
        assertTrue(new PhysicsParams().withEra(era.at(LocalDate.of(1965, 10, 2)), 1965).laws.timeWastingCaution);
        assertTrue(List.of(TacticKnobs.Knob.values()).contains(TacticKnobs.Knob.RESTART_DELAY_S));
    }
}
