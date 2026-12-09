package com.rndmodgames.futtoboru.match.ecs.voice;

/**
 * The catalogue of things said on the pitch (B-19, MATCH_VOICES section 1), as int codes: a shout is a small record
 * (kind, speaker, place, tick, target, payload) held in preallocated arrays ({@link VoiceComponent},
 * {@link MatchVoiceLog}), never an object per shout. Period wording lives in the bundles as {@code voice_<key>_<n>}.
 */
public final class Shout {

    /** A team-mate sees an opponent closing on a carrier who cannot see him; payload: the opponent. */
    public static final int MAN_ON = 0;
    /** The carrier is unpressed. */
    public static final int TIME = 1;
    /** A man calls for a loose ball (team-mates leave it to him). */
    public static final int MINE = 2;
    /** The keeper claims the ball. */
    public static final int KEEPERS_BALL = 3;
    /** A back tells the carrier to clear it. */
    public static final int AWAY = 4;
    /** A man in space asks for the ball; payload: himself. */
    public static final int HERE = 5;
    /** A half-back calls the forwards back. */
    public static final int BACK = 6;
    /** A forward urges a shot. */
    public static final int SHOOT = 7;
    /** "How's that?": an appeal to the officials. */
    public static final int HOWS_THAT = 8;
    /** The captain relays the side's phase; payload: the TeamPhase ordinal. */
    public static final int CAPTAIN_ORDER = 9;

    public static final int KINDS = 10;

    private static final String[] KEYS = {"man_on", "time", "mine", "keepers", "away", "here", "back", "shoot",
            "hows_that", "order"};

    private Shout() {
    }

    /** The bundle key stem of a kind: {@code voice_<key>_<n>}. */
    public static String key(int kind) {
        return KEYS[kind];
    }
}
