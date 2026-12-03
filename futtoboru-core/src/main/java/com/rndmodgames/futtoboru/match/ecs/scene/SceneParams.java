package com.rndmodgames.futtoboru.match.ecs.scene;

/**
 * R-06a: the knobs of a scene. All numbers are placeholders (D30) until the trial research gives them.
 *
 * @param maxTicks    the scene stops here at the latest (a drill also stops when its reps are done)
 * @param reps        shots, duels or crosses per trialist (drills); ignored by the sprint and the trial match
 * @param yards       the sprint's distance in yards (100 in the period's trials)
 * @param halfMinutes a trial match's halves, minutes (20 to 45)
 */
public record SceneParams(int maxTicks, int reps, double yards, int halfMinutes) {

    /** Shots, duels or crosses per man by default (placeholder, D30). */
    public static final int DEFAULT_REPS = 4;
    /** The trial match's halves by default, minutes (the short end of R§2.3's 20-45). */
    public static final int DEFAULT_HALF_MINUTES = 20;

    public SceneParams {
        if (maxTicks <= 0 || reps < 0 || !(yards >= 0) || halfMinutes < 0) {
            throw new IllegalArgumentException(maxTicks + " " + reps + " " + yards + " " + halfMinutes);
        }
    }

    /** The default knobs of a scene type at {@code tickHz}. */
    public static SceneParams defaults(SceneType type, int tickHz) {
        return switch (type) {
            case SPRINT -> new SceneParams(40 * tickHz, 1, 100, 0);
            case TRIAL_MATCH, PRACTICE_GAME -> new SceneParams(2 * DEFAULT_HALF_MINUTES * 60 * tickHz, 0, 0,
                    DEFAULT_HALF_MINUTES);
            default -> new SceneParams(150 * tickHz, DEFAULT_REPS, 0, 0);
        };
    }
}
