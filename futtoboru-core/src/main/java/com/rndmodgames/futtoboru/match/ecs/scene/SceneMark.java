package com.rndmodgames.futtoboru.match.ecs.scene;

/**
 * R-06a: a drill event (the match events need the Laws, which drills do not run): the start and end of the drill and
 * of each rep, and what happened in it, with the man it concerns (his participant id, 0 for none).
 */
public record SceneMark(long tick, Kind kind, long participantId) {

    /** What happened. */
    public enum Kind {
        DRILL_START, DRILL_END, REP_START, SHOT, GOAL, SAVE, MISS, HEADER, TACKLE, FINISH
    }
}
