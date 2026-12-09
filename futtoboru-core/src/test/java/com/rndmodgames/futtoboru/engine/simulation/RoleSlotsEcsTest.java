package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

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
 * TAC66-10 (D84): on ECS two full backs of one side given different roles take different mean positions: the home
 * 4-2-4's right back told to overlap, its left back to stay back, plays further up than the left back, by more than the
 * same two men without roles. Paired seeded 1966 matches against a 4-2-4 without roles; headless.
 */
@Tag("slow")
class RoleSlotsEcsTest {

    private static final int SEEDS = 2;
    private static final int HALF = 20;
    private static final int SEASON = 1966;
    private static final int RIGHT_BACK = 1;
    private static final int LEFT_BACK = 4;
    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();

    private static EcsMatchEngine engine() {
        TickProfiles data = TickProfiles.loadDefault();
        PhysicsParams era = new PhysicsParams().withEra(EraProfile.loadDefault().at(LocalDate.of(1966, 10, 1)), SEASON);
        return new EcsMatchEngine(data.apply(era, data.unwatched(null)));
    }

    /** Mean (right back's depth - left back's depth) toward the goal attacked, metres, over in-play samples. */
    private static double rightMinusLeft(boolean roles) {
        Tactic home = new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null);
        if (roles) {
            home.setRole(RIGHT_BACK, "overlap");
            home.setRole(LEFT_BACK, "stay-back");
        }
        List<TacticKnobs> knobs = EcsMatchEngineAdapter.tacticsOf(home,
                TacticCompiler.compile(home, TacticContext.neutral(SEASON), CAT), CAT);
        double sum = 0;
        double n = 0;
        for (int s = 0; s < SEEDS; s++) {
            String key = "tac66-10-" + s;
            EcsMatchInput.Side h = new EcsMatchInput.Side(TeamSheet.stub(Shape.FOUR_TWO_FOUR),
                    EcsMatchEngineAdapter.styleOf(ClubStyle.COMBINATION), List.of(), knobs);
            EcsMatchInput.Side a = new EcsMatchInput.Side(TeamSheet.stub(Shape.FOUR_TWO_FOUR),
                    EcsMatchEngineAdapter.styleOf(ClubStyle.COMBINATION));
            EcsMatchInput in = new EcsMatchInput(key, new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, HALF, h,
                    a);
            double[] r = observe(engine().start(in, RandomSource.seeded(1966L + s).fork("match:" + key)));
            sum += r[0];
            n += r[1];
        }
        return sum / n;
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
        BodyComponent right = null;
        BodyComponent left = null;
        for (Entity e : world.engine().getEntitiesFor(Families.all(BodyComponent.class, AthleteComponent.class))) {
            BodyComponent b = e.getComponent(BodyComponent.class);
            if (b.team == Team.HOME && b.slot == RIGHT_BACK) {
                right = b;
            } else if (b.team == Team.HOME && b.slot == LEFT_BACK) {
                left = b;
            }
        }
        double sum = 0;
        double n = 0;
        while (!live.finished()) {
            live.tick();
            if (live.ticksDone() % 15 != 0 || !play.inPlay() || home.slotOf[RIGHT_BACK] != RIGHT_BACK
                    || home.slotOf[LEFT_BACK] != LEFT_BACK) {
                continue;
            }
            sum += home.attackSign * (right.x - left.x);
            n++;
        }
        return new double[] {sum, n};
    }

    @Test
    void anOverlappingRightBackPlaysFurtherUpThanAStayingLeftBack() {
        double without = rightMinusLeft(false);
        double with = rightMinusLeft(true);
        System.out.println(String.format(Locale.ROOT,
                "TAC66-10 right back minus left back, m toward goal: roles %.2f, no roles %.2f", with, without));
        assertTrue(with > without + 2, "roles " + with + " vs none " + without);
    }
}
