package com.rndmodgames.futtoboru.match.ecs.view;

/**
 * SND-04a (D77, docs/design/MATCH_SOUND.md §1): the kinds of ball and body sound the match's view hears, as pure data.
 * {@link SoundCuePass} pushes them into {@link SoundCues}; the match screen's player (SND-05) turns each into a sound.
 * Nothing here plays anything and nothing here is read by the simulation.
 */
public enum SoundCue {

    /** A kick that is not a pass, cross or shot (a clearance, a dribble push, a punt upfield). */
    KICK("kick", Thin.AT_4X),
    /** A pass or cross: the lighter kick. */
    PASS("pass", Thin.AT_4X),
    /** The hard kick at goal. */
    SHOT("shot", Thin.NEVER),
    HEADER("header", Thin.AT_4X),
    /** A touch or deflection off a man. */
    TOUCH("touch", Thin.AT_2X),
    /** A block or a tackle that wins the ball. */
    BLOCK("block", Thin.AT_2X),
    KEEPER_CATCH("keeper_catch", Thin.AT_4X),
    KEEPER_PARRY("keeper_parry", Thin.AT_4X),
    KEEPER_PUNCH("keeper_punch", Thin.AT_4X),
    /** The ball landing from the air. */
    BOUNCE("bounce", Thin.AT_2X),
    /** The ball striking a post or the bar, on the tick of the strike. */
    WOODWORK("woodwork", Thin.NEVER),
    /** A shoulder charge between two men. */
    CHARGE("charge", Thin.AT_4X),
    /** A man going down from a contact. */
    FALL("fall", Thin.AT_4X),
    // ---- SND-04b: the referee's whistle, read from the event log (appended: the ordinals above seed variants) ----
    /** Kick-off, free kick, corner, a foul or offside given, a substitute on (from 1891; before, given appeals only). */
    WHISTLE_SHORT("whistle_short", Thin.NEVER, Bus.WHISTLE),
    /** One firm blast {@link SoundCuePass#GOAL_WHISTLE_DELAY_S} after a goal (from 1891). */
    WHISTLE_GOAL("whistle_goal", Thin.NEVER, Bus.WHISTLE),
    /** Half-time: one long blast. */
    WHISTLE_HALF("whistle_half", Thin.NEVER, Bus.WHISTLE),
    /** Full time: three blasts from 1891 (three cues, staggered by their delay); one from the touchline before. */
    WHISTLE_FULL("whistle_full", Thin.NEVER, Bus.WHISTLE),
    // ---- SND-04b: crowd triggers for the crowd model (SND-06): what happened, not what it sounds like ----
    /** A goal for the home side (roar). */
    CROWD_GOAL_HOME("crowd_goal_home", Thin.NEVER, Bus.CROWD),
    /** A goal for the away side (groan, and the away end's cheer). */
    CROWD_GOAL_AWAY("crowd_goal_away", Thin.NEVER, Bus.CROWD),
    /** A near miss or the woodwork ({@link SoundCues#HOME}: the attacking side is home). */
    CROWD_NEAR_MISS("crowd_near_miss", Thin.NEVER, Bus.CROWD),
    /** A foul, or a forbidden charge, against a home man (boo). */
    CROWD_FOUL_HOME("crowd_foul_home", Thin.NEVER, Bus.CROWD),
    /** A keeper's save ({@link SoundCues#HOME}: the home keeper; strength 1 for a big save). */
    CROWD_SAVE("crowd_save", Thin.NEVER, Bus.CROWD),
    /** SND-07: a man hurt ({@link SoundCues#HOME}: a home man; strength 1 when he is carried off): the crowd hushes. */
    CROWD_INJURY("crowd_injury", Thin.NEVER, Bus.CROWD);

    /** Which mixer bus a cue belongs to (MATCH_SOUND §3). */
    public enum Bus {
        EFFECTS, WHISTLE, CROWD
    }

    /** At which match speed a cue kind is dropped (MATCH_AUDIO_GRAPHICS §2.5: no pitch change, only fewer sounds). */
    enum Thin {
        /** Kept at any speed. */
        NEVER,
        /** Dropped from 4x on. */
        AT_4X,
        /** Dropped from 2x on. */
        AT_2X
    }

    /** Match speed from which {@link Thin#AT_2X} cues are dropped. */
    public static final double THIN_2X = 2.0;
    /** Match speed from which {@link Thin#AT_4X} cues are dropped. */
    public static final double THIN_4X = 4.0;

    private final String id;
    private final Thin thin;
    private final Bus bus;

    SoundCue(String id, Thin thin) {
        this(id, thin, Bus.EFFECTS);
    }

    SoundCue(String id, Thin thin, Bus bus) {
        this.id = id;
        this.thin = thin;
        this.bus = bus;
    }

    /** The mixer bus this cue plays on. */
    public Bus bus() {
        return bus;
    }

    /** The cue id as the sound manifest names it ({@code audio/sounds.json}, SND-03). */
    public String id() {
        return id;
    }

    /** True if this cue is heard at the given match speed. */
    public boolean heardAt(double matchSpeed) {
        switch (thin) {
            case AT_2X:
                return matchSpeed < THIN_2X;
            case AT_4X:
                return matchSpeed < THIN_4X;
            default:
                return true;
        }
    }
}
