package com.rndmodgames.futtoboru.match.ecs.scene;

/**
 * R-06a (docs/design/RECRUITMENT_AND_TRIALS.md §5.1): what a trial scene stages. The drills are the match world driven
 * by scripted intents instead of the match AI; the trial match is the match world with the 1888 Laws and short halves.
 */
public enum SceneType {
    /** First XI v Reserves, 11 v 11, the season's Laws, two short halves; no table, no cup. */
    TRIAL_MATCH,
    /** Small sides on an evening (ENG-NVN): n v m of the scene's men, keepers or not, the season's Laws, short halves. */
    PRACTICE_GAME,
    /** Two to six men race 100 yards. */
    SPRINT,
    /** Each man shoots from set spots against our keeper. */
    SHOOTING,
    /** One man with the ball against a defender toward goal, our keeper in it. */
    DRIBBLE_DUEL,
    /** Balls lofted in from the wing for the man to head at goal. */
    HEADING,
    /** Shots on the trialist keeper, and a forward who charges him (legal in 1888). */
    KEEPER_TRIAL;

    /** True for the scripted drills (no match AI, no Laws). */
    public boolean drill() {
        return this != TRIAL_MATCH && this != PRACTICE_GAME;
    }

    /** Bundle key of the scene's name ("The hundred yards"). */
    public String labelKey() {
        return "scene_" + name().toLowerCase(java.util.Locale.ROOT);
    }
}
