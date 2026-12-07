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
    FALL("fall", Thin.AT_4X);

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

    SoundCue(String id, Thin thin) {
        this.id = id;
        this.thin = thin;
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
