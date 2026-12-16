package com.rndmodgames.futtoboru.match.ecs.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.StateHash;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhaseComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * FUT-03 "team and era" part 2 (lane ENG-TEAM2): B-17 the period orders and the captain who uses them, B-15 the
 * perception noise behind a man's back and the belief-update hook B-19's voices will call.
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class CaptainAndKnowledgeTest {

    // ---- B-17 the captain ----------------------------------------------------------------------------------------

    @Test
    void anAverageCaptainActsLateOnByTheScore() {
        assertEquals(TeamPhaseComponent.STANCE_BALANCED, Captain.stance(-1, 50, 0.5), "a goal down, not late yet");
        assertEquals(TeamPhaseComponent.STANCE_ATTACK, Captain.stance(-1, 60, 0.5));
        assertEquals(TeamPhaseComponent.STANCE_ATTACK, Captain.stance(-2, 46, 0.5), "two down after the interval");
        assertEquals(TeamPhaseComponent.STANCE_HOLD, Captain.stance(1, 61, 0.5));
        assertEquals(TeamPhaseComponent.STANCE_BALANCED, Captain.stance(0, 89, 0.5), "level: nothing to change");
        assertSame(TeamInstruction.BACKS_UP, Captain.order(-1, 70, 0.5));
        assertSame(TeamInstruction.LONG_KICKS, Captain.order(-3, 70, 0.5));
        assertSame(TeamInstruction.STAY_HOME, Captain.order(1, 70, 0.5));
        assertSame(TeamInstruction.MAN_FOR_MAN, Captain.order(2, 70, 0.5));
        assertSame(TeamInstruction.NONE, Captain.order(1, 30, 0.5));
    }

    @Test
    void aLevelSideGoesAtThemOnlyWhenTheEraRowSaysSo() {
        double never = new AiParams().levelAttackMinute;
        assertEquals(TeamPhaseComponent.STANCE_BALANCED, Captain.stance(0, 120, 1.0, never), "default: never (1888)");
        assertEquals(TeamPhaseComponent.STANCE_BALANCED, Captain.stance(0, 50, 0.5, 55), "level, not late yet");
        assertEquals(TeamPhaseComponent.STANCE_ATTACK, Captain.stance(0, 55, 0.5, 55), "level from the row's minute");
        assertEquals(TeamPhaseComponent.STANCE_HOLD, Captain.stance(1, 70, 0.5, 55), "ahead: as before");
        assertEquals(TeamPhaseComponent.STANCE_ATTACK, Captain.stance(-1, 60, 0.5, 55), "behind: as before");
        double row = com.rndmodgames.futtoboru.engine.simulation.EraScoring.ecsTuning(
                java.time.LocalDate.of(1965, 10, 2), "england", "football-league").get("ai.levelAttackMinute");
        assertTrue(row < 90, "CAL-65f: the 1965 First Division row sets it");
        assertTrue(com.rndmodgames.futtoboru.engine.simulation.EraScoring.ecsTuning(java.time.LocalDate.of(1965, 10, 2),
                "england", "football-league-second").get("ai.levelAttackMinute") == null, "other leagues unchanged");
    }

    @Test
    void aBetterLeaderReadsTheGameSooner() {
        assertEquals(45, Captain.actsFrom(Captain.LATE_MINUTE, 1.0), 1e-12);
        assertEquals(75, Captain.actsFrom(Captain.LATE_MINUTE, 0.0), 1e-12);
        assertEquals(TeamPhaseComponent.STANCE_ATTACK, Captain.stance(-1, 50, 1.0));
        assertEquals(TeamPhaseComponent.STANCE_BALANCED, Captain.stance(-1, 70, 0.0));
        assertEquals(67.5, Captain.minute(6, 4), 1e-12, "half a half past the interval");
        assertEquals(0, Captain.minute(5, 0));
    }

    @Test
    void thePeriodOrdersMoveTheExistingKnobs() {
        assertEquals(TeamInstruction.BACKS_UP_M, TeamInstruction.BACKS_UP.lineBiasM());
        assertEquals(-TeamInstruction.STAY_HOME_M, TeamInstruction.STAY_HOME.lineBiasM());
        assertEquals(TeamInstruction.LONG_KICK_GAIN, TeamInstruction.LONG_KICKS.loftGain());
        assertEquals(TeamInstruction.MAN_MARK_BIAS, TeamInstruction.MAN_FOR_MAN.markWeightBias());
        for (TeamInstruction i : List.of(TeamInstruction.NONE, TeamInstruction.PRESS, TeamInstruction.KEEP_TIGHT,
                TeamInstruction.WINGS)) {
            assertEquals(0, i.lineBiasM(), i.name());
            assertEquals(1, i.loftGain(), i.name());
            assertEquals(0, i.markWeightBias(), i.name());
        }
        assertEquals(3, TeamInstruction.WINGS.ordinal(), "saved orders keep their ordinals");
        List<MatchCommand> log = List.of(MatchCommand.instruction(9, Team.AWAY, TeamInstruction.MAN_FOR_MAN));
        assertEquals(log, MatchCommand.decode(MatchCommand.encode(log)));
    }

    // ---- B-15 knowledge --------------------------------------------------------------------------------------------

    @Test
    void aPerceptiveManSeesBetterBehindHisBack() {
        AiParams p = new AiParams();
        assertEquals(p.behindFactor, p.behindScale(0.5), 1e-12, "an average man as before");
        assertTrue(p.behindScale(1.0) < p.behindScale(0.5));
        assertTrue(p.behindScale(0.0) > p.behindScale(0.5));
        p.behindPerceptionGain = 10;
        assertEquals(1, p.behindScale(1.0), "never better behind than in front");
    }

    /** Observer 0 at the centre facing +x; player 1 ten metres behind him (at -10, 0). */
    private static PerceptionComponent seen(double behind) {
        PerceptionComponent pc = new PerceptionComponent(2);
        double[] snap = {0, 0, 0, 0, -10, 0, 0, 0};
        double[] ball = {5, 0, 0, 0, 0, 0};
        pc.refresh(new AiParams(), 0, snap, 0, 0, 0, 0, 1, 0, 77L, 10, ball, 1, behind);
        return pc;
    }

    @Test
    void aVoiceFillsABlindSpot() {
        PerceptionComponent pc = seen(2.5);
        double err = Math.abs(pc.x(1) + 10) + Math.abs(pc.y(1));
        assertTrue(err > 0, "behind him he is unsure");
        StateHash before = new StateHash();
        before.begin(null);
        pc.hashInto(before);
        pc.heard(1, 10, 0); // told exactly where he is, valid for this snapshot
        assertEquals(-10, pc.x(1), 0);
        assertEquals(0, pc.y(1), 0);
        StateHash after = new StateHash();
        after.begin(null);
        pc.hashInto(after);
        assertNotEquals(before.value(), after.value(), "the told belief is state");
        pc.refresh(new AiParams(), 0, new double[] {0, 0, 0, 0, -10, 0, 0, 0}, 0, 0, 0, 0, 1, 0, 77L, 11,
                new double[] {5, 0, 0, 0, 0, 0}, 1, 2.5);
        assertTrue(Math.abs(pc.x(1) + 10) + Math.abs(pc.y(1)) > 0, "the word goes stale after its tick");
        assertThrows(IllegalArgumentException.class, () -> pc.heard(2, 1, 1));
    }

    @Test
    void theBehindFactorScalesOnlyWhatIsBehind() {
        PerceptionComponent sharp = seen(1.0);
        PerceptionComponent dull = seen(5.0);
        double eSharp = Math.abs(sharp.x(1) + 10);
        double eDull = Math.abs(dull.x(1) + 10);
        assertEquals(eSharp * 5, eDull, 1e-9, "same noise draw, five times the factor");
        assertEquals(sharp.ballX, dull.ballX, 0, "the ball in front of him is seen alike");
    }

    // ---- B-17 the captain in a match -------------------------------------------------------------------------------

    private static final EcsMatchInput SHORT = new EcsMatchInput("cap", new UniformPitch(Surface.DRY,
            PitchConditions.DRY), 0.0, 12, EcsMatchInput.Side.stub(), EcsMatchInput.Side.stub(), false, 0);

    private static RandomSource rng() {
        return RandomSource.seeded(1889L).fork("match:cap");
    }

    @Test
    void captainsOrdersAreLoggedAndReplay() {
        EcsMatchEngine engine = new EcsMatchEngine();
        EcsMatchEngine.Live live = engine.start(SHORT, rng());
        live.autoCaptains(Team.HOME, Team.AWAY);
        live.command(MatchCommand.instruction(0, Team.HOME, TeamInstruction.PRESS)); // the home manager orders
        while (!live.finished()) {
            live.tick();
        }
        for (MatchCommand c : live.commands()) {
            if (c.side() == Team.HOME) {
                assertEquals(0, c.tick(), "the home captain leaves the orders to his manager: " + c);
            }
        }
        assertEquals(live.result(), engine.replay(SHORT, rng(), live.commands()));
    }
}
