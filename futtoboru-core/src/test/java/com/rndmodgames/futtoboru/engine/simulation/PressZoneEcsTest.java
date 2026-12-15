package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCompiler;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.engine.tactics.TacticEffect;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.Families;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.StateHash;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.action.PossessionComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamTacticsComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * TAC66-06: the ECS plays the press zone ({@code pressFromM}, the step {@code closing:pressHigh}). Without a zone
 * nothing changes; with one the chasers close down from the zone line, so a 1965 side pressing high wins the ball in
 * the other side's half more often than one that waits. Paired seeded matches, the home 4-2-4 playing the step, the
 * away 4-2-4 the default.
 */
@Tag("slow")
class PressZoneEcsTest {

    private static final int SEEDS = 3;
    private static final int HALF = 20;
    private static final int SEASON = 1965;
    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();

    private static List<TacticKnobs> knobs(String closing) {
        Tactic home = new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null);
        home.setStep("closing", closing);
        TacticEffect effect = TacticCompiler.compile(home, TacticContext.neutral(SEASON), CAT);
        return EcsMatchEngineAdapter.tacticsOf(home, effect, CAT);
    }

    @Test
    void theZoneIsTheStepsAndNoOtherTacticHasOne() {
        assertFalse(CAT.step("closing:pressHigh").needsEngine());
        assertEquals(0, TacticKnobs.NEUTRAL.pressFromM());
        assertFalse(TacticKnobs.NEUTRAL.inPressZone(50, 50), "no zone: closing down anywhere, as before");
        for (TacticKnobs k : knobs("goToMan")) {
            assertEquals(0, k.pressFromM(), "go to the man has no zone");
        }
        TacticKnobs high = knobs("pressHigh").get(0);
        assertEquals(35, high.pressFromM(), 1e-9);
        assertTrue(high.inPressZone(20, 52.5), "35 m out from their goal on a 105 m pitch");
        assertFalse(high.inPressZone(10, 52.5));
        assertFalse(high.inPressZone(-20, 52.5), "never in our own half");
        // the zone's depth is in the state hash
        TacticKnobs other = TacticKnobs.of(Map.of("extraChasers", 1.0, "pressFromM", 30.0, "fatigueRate", 0.08), null,
                null, null);
        StateHash a = new StateHash();
        high.hashInto(a);
        StateHash b = new StateHash();
        other.hashInto(b);
        assertNotEquals(a.value(), b.value());
    }

    @Test
    void pressingHighWinsTheBallInTheirHalfMoreOften() {
        double wait = wonInTheirHalf(knobs("wait"));
        double high = wonInTheirHalf(knobs("pressHigh"));
        double man = wonInTheirHalf(knobs("goToMan"));
        System.out.println(String.format(Locale.ROOT,
                "TAC66-06 balls won in their half: pressHigh %.0f, goToMan %.0f, wait %.0f", high, man, wait));
        assertTrue(high > wait, "pressHigh " + high + " vs wait " + wait);
        // CAL-TAC66: goToMan now pushes its line up 5 m and holds back only in its own third, so it wins about as many
        // balls in their half as the zone (368 v 373 on these seeds). CAL-TAC66-B re-pin: the zone presses only with
        // the legs for it (0.45 of the reserve) and its pressers are out of the play after a press played through, so
        // it wins a little fewer there than going to the man everywhere (340 v 373); not fewer beyond 15 %. CAL-PRESS-B
        // re-pin: one extra man in the zone (was two) and the reserve gate at 0.55: 325 v 373 (wait 299)
        assertTrue(high >= 0.85 * man, "the zone wins about as many there as go to the man: " + high + " vs " + man);
    }

    /**
     * CAL-TAC66-B: a press played through opens the beaten window on the pressing side's phase component; a side
     * without a zone never sets it. CAL-PRESS-B: only a real break opens it: far fewer windows than balls the other side
     * takes out of the zone (CAL-TAC66-B's rule, replayed here), and each opens with the other side owning the ball and
     * a man of the side from behind its forward line upfield of it.
     */
    @Test
    void onlyARealBreakOpensTheBeatenWindowAndOnlyForAZone() {
        int[] high = beaten(knobs("pressHigh"));
        System.out.println(String.format(Locale.ROOT,
                "CAL-PRESS-B beaten windows %d (balls out of the zone %d), open ticks %d", high[1], high[2], high[0]));
        assertTrue(high[0] > 0, "pressHigh: the window opens");
        assertTrue(high[1] * 3 < high[2], "a real break, not every ball out of the zone: " + high[1] + " v " + high[2]);
        assertEquals(0, high[3], "every window opens with the ball the other side's");
        assertEquals(0, beaten(knobs("goToMan"))[0], "no zone: never");
    }

    /**
     * The home side's beaten-press window in one seeded match: {ticks open, windows opened, balls the away side took
     * out of the zone (the old rule), windows opened without the away side owning the ball}.
     */
    private static int[] beaten(List<TacticKnobs> knobs) {
        String key = "cal-tac66-b";
        EcsMatchInput.Side h = new EcsMatchInput.Side(TeamSheet.stub(Shape.FOUR_TWO_FOUR),
                EcsMatchEngineAdapter.styleOf(ClubStyle.COMBINATION), List.of(), knobs);
        EcsMatchInput.Side a = new EcsMatchInput.Side(TeamSheet.stub(Shape.FOUR_TWO_FOUR),
                EcsMatchEngineAdapter.styleOf(ClubStyle.COMBINATION));
        EcsMatchInput in = new EcsMatchInput(key, new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, HALF, h, a);
        EcsMatchEngine.Live live = engine().start(in, RandomSource.seeded(1965L).fork("match:" + key));
        var engine = live.world().engine();
        com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhaseComponent home = null;
        for (Entity e : engine.getEntitiesFor(
                Families.all(com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhaseComponent.class))) {
            var ph = e.getComponent(com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhaseComponent.class);
            if (ph.team == Team.HOME.ordinal()) {
                home = ph;
            }
        }
        TeamTacticsComponent tc = null;
        for (Entity e : engine.getEntitiesFor(Families.all(TeamTacticsComponent.class))) {
            if (e.getComponent(TeamTacticsComponent.class).team == Team.HOME) {
                tc = e.getComponent(TeamTacticsComponent.class);
            }
        }
        Entity ballE = engine.getEntitiesFor(Families.all(BallComponent.class)).get(0);
        BallComponent ball = ballE.getComponent(BallComponent.class);
        PlayStateComponent play = ballE.getComponent(PlayStateComponent.class);
        double hl = 52.5;
        int open = 0, windows = 0, exits = 0, notTheirs = 0;
        long last = -1;
        boolean pressing = false;
        while (!live.finished()) {
            live.tick();
            long t = live.world().tickCount();
            if (home.pressBeatenUntil > t) {
                open++;
                if (home.pressBeatenUntil != last) {
                    windows++;
                    notTheirs += home.ownerTeam == Team.AWAY.ordinal() ? 0 : 1;
                    last = home.pressBeatenUntil;
                }
            }
            PossessionComponent poss = ballE.getComponent(PossessionComponent.class);
            int touch = poss == null ? -1 : poss.lastTouchTeam;
            if (!play.inPlay() || touch != Team.AWAY.ordinal()) {
                pressing = false;
            } else if (tc.knobs().inPressZone(tc.attackSign * ball.x, hl)) {
                pressing = true;
            } else if (pressing) {
                pressing = false;
                exits++;
            }
        }
        return new int[] { open, windows, exits, notTheirs };
    }

    private static EcsMatchEngine engine() {
        TickProfiles data = TickProfiles.loadDefault();
        PhysicsParams era = new PhysicsParams().withEra(EraProfile.loadDefault().at(LocalDate.of(1965, 10, 2)), SEASON);
        // FIX-CAL88: the post-war row's closing-down hold-back (era/scoring.json ai.closingHoldsBack), as CAL-TAC66 measured
        return new EcsMatchEngine(data.apply(era, data.unwatched(null)).withTuning(java.util.Map.of("ai.closingHoldsBack", 1.0)));
    }

    /** Times the home side took the ball from the away side's touch with the ball in the away half. */
    private static double wonInTheirHalf(List<TacticKnobs> knobs) {
        double won = 0;
        for (int s = 0; s < SEEDS; s++) {
            String key = "tac66-06-" + s;
            EcsMatchInput.Side h = new EcsMatchInput.Side(TeamSheet.stub(Shape.FOUR_TWO_FOUR),
                    EcsMatchEngineAdapter.styleOf(ClubStyle.COMBINATION), List.of(), knobs);
            EcsMatchInput.Side a = new EcsMatchInput.Side(TeamSheet.stub(Shape.FOUR_TWO_FOUR),
                    EcsMatchEngineAdapter.styleOf(ClubStyle.COMBINATION));
            EcsMatchInput in = new EcsMatchInput(key, new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, HALF, h,
                    a);
            won += observe(engine().start(in, RandomSource.seeded(1965L + s).fork("match:" + key)));
        }
        return won;
    }

    private static int observe(EcsMatchEngine.Live live) {
        var world = live.world();
        Entity ballE = world.engine().getEntitiesFor(Families.all(BallComponent.class)).get(0);
        PlayStateComponent play = ballE.getComponent(PlayStateComponent.class);
        BallComponent ball = ballE.getComponent(BallComponent.class);
        TeamTacticsComponent home = null;
        for (Entity e : world.engine().getEntitiesFor(Families.all(TeamTacticsComponent.class))) {
            TeamTacticsComponent tc = e.getComponent(TeamTacticsComponent.class);
            if (tc.team == Team.HOME) {
                home = tc;
            }
        }
        int won = 0;
        int lastTeam = -1;
        while (!live.finished()) {
            live.tick();
            PossessionComponent poss = ballE.getComponent(PossessionComponent.class);
            if (poss == null) {
                continue;
            }
            int team = poss.lastTouchTeam;
            if (team != lastTeam) {
                if (play.inPlay() && lastTeam == Team.AWAY.ordinal() && team == Team.HOME.ordinal()
                        && home.attackSign * ball.x > 0) {
                    won++;
                }
                lastTeam = team;
            }
        }
        return won;
    }
}
