package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Position;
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
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamTacticsComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * TAC66-01 (D31 bug): on ECS, "overlap" puts the full backs in the other side's half more often than "stay". Paired
 * seeded 1965 matches, the home 4-2-4 playing the step, the away 4-2-4 the default; the share of in-play samples in
 * which the home full backs' mean position is past halfway.
 */
@Tag("slow")
class FullBacksDutyEcsTest {

    private static final int SEEDS = 2;
    private static final int HALF = 20;
    private static final int SEASON = 1965;
    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();

    private static EcsMatchEngine engine() {
        TickProfiles data = TickProfiles.loadDefault();
        PhysicsParams era = new PhysicsParams().withEra(EraProfile.loadDefault().at(LocalDate.of(1965, 10, 2)), SEASON);
        return new EcsMatchEngine(data.apply(era, data.unwatched(null)));
    }

    /** Share of in-play samples with the home full backs' mean position in the other half. */
    private static double upfieldShare(String fullBacks) {
        Tactic home = new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null);
        home.setStep("fullBacks", fullBacks);
        TacticEffect effect = TacticCompiler.compile(home, TacticContext.neutral(SEASON), CAT);
        List<TacticKnobs> knobs = EcsMatchEngineAdapter.tacticsOf(home, effect, CAT);
        double up = 0;
        double n = 0;
        for (int s = 0; s < SEEDS; s++) {
            String key = "tac66-" + s;
            EcsMatchInput.Side h = new EcsMatchInput.Side(TeamSheet.stub(Shape.FOUR_TWO_FOUR),
                    EcsMatchEngineAdapter.styleOf(ClubStyle.COMBINATION), List.of(), knobs);
            EcsMatchInput.Side a = new EcsMatchInput.Side(TeamSheet.stub(Shape.FOUR_TWO_FOUR),
                    EcsMatchEngineAdapter.styleOf(ClubStyle.COMBINATION));
            EcsMatchInput in = new EcsMatchInput(key, new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, HALF, h,
                    a);
            EcsMatchEngine.Live live = engine().start(in, RandomSource.seeded(1965L + s).fork("match:" + key));
            double[] r = observe(live);
            up += r[0];
            n += r[1];
        }
        return up / n;
    }

    private static double[] observe(EcsMatchEngine.Live live) {
        var world = live.world();
        Entity ballE = world.engine().getEntitiesFor(Families.all(BallComponent.class)).get(0);
        PlayStateComponent play = ballE.getComponent(PlayStateComponent.class);
        TeamTacticsComponent home = null;
        for (Entity e : world.engine().getEntitiesFor(Families.all(TeamTacticsComponent.class))) {
            TeamTacticsComponent tc = e.getComponent(TeamTacticsComponent.class);
            if (tc.team == Team.HOME) {
                home = tc;
            }
        }
        List<BodyComponent> bodies = new ArrayList<>();
        for (Entity e : world.engine().getEntitiesFor(Families.all(BodyComponent.class, AthleteComponent.class))) {
            BodyComponent b = e.getComponent(BodyComponent.class);
            if (b.team == Team.HOME) {
                bodies.add(b);
            }
        }
        double up = 0;
        double n = 0;
        while (!live.finished()) {
            live.tick();
            if (live.ticksDone() % 15 != 0 || !play.inPlay()) {
                continue;
            }
            double sum = 0;
            int k = 0;
            for (BodyComponent b : bodies) {
                int slot = home.slotOf[b.slot];
                if (slot >= 0 && home.slot(slot).position() == Position.FULL_BACK) {
                    sum += home.attackSign * b.x;
                    k++;
                }
            }
            if (k > 0) {
                n++;
                if (sum / k > 0) {
                    up++;
                }
            }
        }
        return new double[] {up, n};
    }

    @Test
    void overlapPutsTheFullBacksInTheirHalfMoreOftenThanStay() {
        double stay = upfieldShare("stay");
        double overlap = upfieldShare("overlap");
        System.out.println(String.format(Locale.ROOT, "TAC66-01 full backs past halfway: overlap %.3f, stay %.3f",
                overlap, stay));
        assertTrue(overlap > stay, "overlap " + overlap + " vs stay " + stay);
    }
}
