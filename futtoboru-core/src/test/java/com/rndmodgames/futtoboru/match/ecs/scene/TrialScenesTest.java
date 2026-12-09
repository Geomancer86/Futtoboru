package com.rndmodgames.futtoboru.match.ecs.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;
import com.rndmodgames.futtoboru.match.ecs.scene.SceneParticipant.Role;
import com.rndmodgames.futtoboru.match.ecs.scene.SceneParticipant.Side;

/**
 * R-06a: every drill sets up deterministically and runs to its end on the same seed (headless and tick by tick give
 * the same final hash, as watched and skipped must); each measures what it stages. The trial match runs here on
 * one-minute halves.
 */
class TrialScenesTest {

    static final UniformPitch DRY = new UniformPitch(Surface.DRY, PitchConditions.DRY);
    static final int HZ = 30;

    static SceneParticipant man(long id, Position pos, Side side, Role role, double rating) {
        AthleteInputs a = AthleteInputs.stub(pos).withSkills(rating, rating, rating, rating, rating).withSpeed(rating);
        return new SceneParticipant(id, "Man" + id, a, side, role);
    }

    static SceneInput drill(SceneType type, List<SceneParticipant> men) {
        return new SceneInput(type, "scene:test:" + type, DRY, men, SceneParams.defaults(type, HZ), 0);
    }

    static SceneInput sprint() {
        return drill(SceneType.SPRINT, List.of(man(1, Position.CENTRE_FORWARD, Side.B, Role.TRIALIST, 18),
                man(2, Position.CENTRE_FORWARD, Side.A, Role.MATE, 13), man(3, Position.HALF_BACK, Side.A, Role.MATE, 8)));
    }

    static SceneInput shooting() {
        return drill(SceneType.SHOOTING, List.of(man(1, Position.CENTRE_FORWARD, Side.B, Role.TRIALIST, 16),
                man(9, Position.GOALKEEPER, Side.A, Role.KEEPER, 13)));
    }

    static SceneInput duel() {
        return drill(SceneType.DRIBBLE_DUEL, List.of(man(1, Position.CENTRE_FORWARD, Side.B, Role.TRIALIST, 16),
                man(5, Position.FULL_BACK, Side.A, Role.DEFENDER, 13), man(9, Position.GOALKEEPER, Side.A, Role.KEEPER, 13)));
    }

    static SceneInput heading() {
        return drill(SceneType.HEADING, List.of(man(1, Position.CENTRE_FORWARD, Side.B, Role.TRIALIST, 16),
                man(7, Position.CENTRE_FORWARD, Side.A, Role.SERVER, 14), man(9, Position.GOALKEEPER, Side.A, Role.KEEPER, 13)));
    }

    static SceneInput keeperTrial() {
        return drill(SceneType.KEEPER_TRIAL, List.of(man(1, Position.GOALKEEPER, Side.B, Role.KEEPER, 16),
                man(7, Position.CENTRE_FORWARD, Side.A, Role.SERVER, 14), man(8, Position.CENTRE_FORWARD, Side.A, Role.MATE, 13)));
    }

    static List<SceneInput> drills() {
        return List.of(sprint(), shooting(), duel(), heading(), keeperTrial());
    }

    @Test
    void everyDrillEndsAndIsTheSameHeadlessAndTickByTick() {
        for (SceneInput in : drills()) {
            SceneResult a = TrialScenes.play(in, RandomSource.seeded(1888L));
            TrialScenes.Live live = TrialScenes.start(in, RandomSource.seeded(1888L));
            List<Double> focus = new ArrayList<>();
            while (!live.finished()) {
                live.tick();
                focus.add(live.focusX());
            }
            SceneResult b = live.result();
            assertEquals(a.finalStateHash(), b.finalStateHash(), in.type() + ": watched = headless");
            assertEquals(a.measures(), b.measures(), in.type().name());
            assertEquals(a.marks(), b.marks(), in.type().name());
            assertTrue(a.ticks() > 0 && a.ticks() <= in.params().maxTicks(), in.type() + " " + a.ticks());
            assertEquals(SceneMark.Kind.DRILL_START, a.marks().get(0).kind(), in.type().name());
            assertEquals(SceneMark.Kind.DRILL_END, a.marks().get(a.marks().size() - 1).kind(), in.type().name());
            assertTrue(focus.stream().allMatch(x -> Double.isFinite(x)), in.type() + ": the camera has a target");
            System.out.println("R-06a " + in.type() + ": " + a.ticks() + " ticks, " + a.measures());
        }
    }

    @Test
    void theSprintTimesEveryManAndTheFasterManWins() {
        SceneResult r = TrialScenes.play(sprint(), RandomSource.seeded(7L));
        List<Double> fast = r.measures(1, DrillMeasure.SPRINT_SECONDS);
        List<Double> slow = r.measures(3, DrillMeasure.SPRINT_SECONDS);
        assertEquals(1, fast.size());
        assertEquals(1, slow.size());
        assertTrue(fast.get(0) > 9 && fast.get(0) < 20, "a hundred yards in " + fast.get(0));
        assertTrue(fast.get(0) < slow.get(0), fast + " v " + slow);
    }

    @Test
    void theShotDrillsCountEveryRep() {
        SceneResult s = TrialScenes.play(shooting(), RandomSource.seeded(3L));
        assertEquals(SceneParams.DEFAULT_REPS, s.measures(1, DrillMeasure.SHOT_ON_TARGET).size(), s.measures().toString());
        SceneResult d = TrialScenes.play(duel(), RandomSource.seeded(3L));
        assertEquals(SceneParams.DEFAULT_REPS, d.measures(1, DrillMeasure.DUEL_WON).size(), d.measures().toString());
        SceneResult h = TrialScenes.play(heading(), RandomSource.seeded(3L));
        assertEquals(SceneParams.DEFAULT_REPS, h.measures(1, DrillMeasure.HEADER_WON).size(), h.measures().toString());
        SceneResult k = TrialScenes.play(keeperTrial(), RandomSource.seeded(3L));
        assertFalse(k.measures(7, DrillMeasure.SHOT_ON_TARGET).isEmpty(), k.measures().toString());
    }

    @Test
    void theSceneStreamIsItsForkName() {
        SceneInput a = shooting();
        SceneInput b = new SceneInput(a.type(), "scene:other", a.pitch(), a.participants(), a.params(), 0);
        long ha = TrialScenes.play(a, RandomSource.seeded(1L)).finalStateHash();
        assertEquals(ha, TrialScenes.play(a, RandomSource.seeded(1L)).finalStateHash());
        assertNotNull(TrialScenes.play(b, RandomSource.seeded(1L)));
    }

    @Test
    void theTrialMatchIsTheEcsMatchWithTheTrialistOnSideB() {
        List<SceneParticipant> men = new ArrayList<>();
        men.add(man(9, Position.GOALKEEPER, Side.A, Role.MATE, 13));
        men.add(man(21, Position.GOALKEEPER, Side.B, Role.MATE, 11));
        men.add(man(22, Position.FULL_BACK, Side.B, Role.MATE, 11));
        men.add(man(1, Position.CENTRE_FORWARD, Side.B, Role.TRIALIST, 16));
        SceneInput in = new SceneInput(SceneType.TRIAL_MATCH, "scene:test:match", DRY, men,
                new SceneParams(2 * 60 * HZ, 0, 0, 1), 300);
        SceneResult a = TrialScenes.play(in, RandomSource.seeded(1889L));
        TrialScenes.Live live = TrialScenes.start(in, RandomSource.seeded(1889L));
        assertEquals(1, live.participant(1, 2).participantId(), "side B's third man stands in slot 2");
        while (!live.finished()) {
            live.tick();
        }
        SceneResult b = live.result();
        assertEquals(a.finalStateHash(), b.finalStateHash(), "watched = headless");
        assertEquals(2 * 60 * HZ, a.ticks());
        assertFalse(a.events().isEmpty());
        assertEquals(1, a.measures(1, DrillMeasure.TOUCHES).size(), "the trialist's touches are counted");
    }

    @Test
    void thePracticeGameIsSmallSidedAndTheSameWatchedAndHeadless() {
        List<SceneParticipant> men = new ArrayList<>();
        men.add(man(9, Position.GOALKEEPER, Side.A, Role.KEEPER, 13));
        men.add(man(2, Position.HALF_BACK, Side.A, Role.MATE, 12));
        men.add(man(3, Position.CENTRE_FORWARD, Side.A, Role.MATE, 12));
        men.add(man(4, Position.INSIDE_LEFT, Side.A, Role.MATE, 12));
        men.add(man(1, Position.CENTRE_FORWARD, Side.B, Role.TRIALIST, 16));
        men.add(man(5, Position.FULL_BACK, Side.B, Role.MATE, 11));
        men.add(man(6, Position.HALF_BACK, Side.B, Role.MATE, 11));
        SceneInput in = new SceneInput(SceneType.PRACTICE_GAME, "scene:test:practice", DRY, men,
                new SceneParams(2 * 60 * HZ, 0, 0, 1), 0);
        SceneResult a = TrialScenes.play(in, RandomSource.seeded(1890L));
        TrialScenes.Live live = TrialScenes.start(in, RandomSource.seeded(1890L));
        assertEquals(9, live.participant(0, 0).participantId(), "side A's keeper keeps goal in slot 0");
        assertEquals(1, live.participant(1, 0).participantId(), "side B has no keeper: its men in their order");
        assertEquals(null, live.participant(1, 3), "4 v 3");
        while (!live.finished()) {
            live.tick();
        }
        SceneResult b = live.result();
        assertEquals(a.finalStateHash(), b.finalStateHash(), "watched = headless");
        assertEquals(2 * 60 * HZ, a.ticks());
        assertFalse(a.events().isEmpty());
        assertEquals(1, a.measures(1, DrillMeasure.TOUCHES).size(), "the trialist's touches are counted");
    }

    @Test
    void aPracticeSideNeedsAtLeastOneMan() {
        SceneInput in = new SceneInput(SceneType.PRACTICE_GAME, "scene:p", DRY, List.of(),
                SceneParams.defaults(SceneType.PRACTICE_GAME, HZ), 0);
        assertThrows(IllegalArgumentException.class, () -> TrialScenes.start(in, RandomSource.seeded(1L)));
    }
}
