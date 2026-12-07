package com.rndmodgames.futtoboru.audio;

import java.util.List;
import java.util.Set;

/**
 * SND-03 (MATCH_SOUND §1-§2): every cue id the match sound emits: the ball and whistle cues of the cue tap
 * ({@code SoundCuePass}, SND-04) and the crowd layers and one-shots of {@code CrowdSoundModel} (SND-06). Code uses
 * these constants, never a string literal; {@code audio/sounds.json} must hold exactly this set
 * ({@link AudioManifest#problems}).
 */
public final class AudioCues {

    public static final String KICK = "kick";
    public static final String PASS = "pass";
    public static final String SHOT = "shot";
    public static final String HEADER = "header";
    public static final String TOUCH = "touch";
    public static final String BLOCK = "block";
    public static final String KEEPER_CATCH = "keeper_catch";
    public static final String KEEPER_PARRY = "keeper_parry";
    public static final String KEEPER_PUNCH = "keeper_punch";
    public static final String BOUNCE = "bounce";
    public static final String WOODWORK = "woodwork";
    public static final String NET = "net";
    public static final String CHARGE = "charge";
    public static final String FALL = "fall";

    public static final String WHISTLE_SHORT = "whistle_short";
    public static final String WHISTLE_GOAL = "whistle_goal";
    public static final String WHISTLE_HALF = "whistle_half";
    public static final String WHISTLE_FULL = "whistle_full";

    public static final String BED_MURMUR = "bed_murmur";
    public static final String BED_EXCITE = "bed_excite";
    public static final String BED_JEER = "bed_jeer";
    public static final String CHANT = "chant";

    public static final String ROAR = "roar";
    public static final String GROAN = "groan";
    public static final String AWAY_CHEER = "away_cheer";
    public static final String OOH = "ooh";
    public static final String BOO = "boo";
    public static final String APPLAUSE = "applause";

    /** The ids in manifest order. */
    public static final List<String> ALL = List.of(KICK, PASS, SHOT, HEADER, TOUCH, BLOCK, KEEPER_CATCH, KEEPER_PARRY,
            KEEPER_PUNCH, BOUNCE, WOODWORK, NET, CHARGE, FALL, WHISTLE_SHORT, WHISTLE_GOAL, WHISTLE_HALF, WHISTLE_FULL,
            BED_MURMUR, BED_EXCITE, BED_JEER, CHANT, ROAR, GROAN, AWAY_CHEER, OOH, BOO, APPLAUSE);

    public static final Set<String> IDS = Set.copyOf(ALL);

    private AudioCues() {
    }
}
