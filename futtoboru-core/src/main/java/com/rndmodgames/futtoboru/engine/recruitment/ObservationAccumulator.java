package com.rndmodgames.futtoboru.engine.recruitment;

import com.rndmodgames.futtoboru.match.ecs.scene.DrillMeasure;
import com.rndmodgames.futtoboru.match.ecs.scene.SceneResult;
import com.rndmodgames.futtoboru.match.ecs.scene.SceneType;

/**
 * R-06b (RECRUITMENT_AND_TRIALS.md §5.3): how much of a man an observer present at a scene saw, in match-minute
 * equivalents for {@link Perception#watch}: a base for being there, and more for each thing the scene measured of him
 * (a sprint, a shot, a duel, a cross met). Deterministic from the result alone, so skipping a scene gives exactly the
 * knowledge watching it does (D20-4). All numbers are placeholders (D30).
 */
public final class ObservationAccumulator {

    /** minutes for being at a drill at all */
    static final float BASE_MINUTES = 3f;
    /** minutes per thing the drill measured of him */
    static final float PER_MEASURE_MINUTES = 1.5f;
    /** the most one drill can show */
    static final float DRILL_CAP_MINUTES = 12f;

    /** the engine's clock (PhysicsParams.tickHz, D-FUT-03: 30 Hz everywhere) */
    static final int MATCH_TICK_HZ = 30;

    private ObservationAccumulator() {
    }

    /** @return the minutes an observer present saw of man {@code participantId} in this scene */
    public static float minutes(SceneResult r, long participantId) {
        if (r == null) {
            return 0;
        }
        if (r.type() == SceneType.TRIAL_MATCH || r.type() == SceneType.PRACTICE_GAME) {
            // the match: the minutes played, as a friendly counts them
            return (float) (r.ticks() / (60.0 * MATCH_TICK_HZ));
        }
        float m = BASE_MINUTES;
        for (DrillMeasure d : r.measures()) {
            if (d.participantId() == participantId && !DrillMeasure.SHOT_SPEED.equals(d.kind())) {
                m += PER_MEASURE_MINUTES;
            }
        }
        return Math.min(DRILL_CAP_MINUTES, m);
    }
}
