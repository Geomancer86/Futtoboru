package com.rndmodgames.futtoboru.tables.club;

import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.grounds.GroundPitches;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * PITCH-01a: a ground's pitch size and slope as a line for the ground card and the Match Preview: "110×70 yds,
 * slopes to the town end" (or "level"). The data is the viewer's ({@link GroundPitches}); a ground with no entry has no
 * line (null).
 */
public final class PitchText {

    private PitchText() {
    }

    /** the line for {@code ground}, or null when the ground has no pitch entry */
    public static String line(Stadium ground) {
        return line(GroundPitches.shared().forGround(ground));
    }

    /** the line for {@code pitch}, or null for none */
    public static String line(GroundPitches.Pitch pitch) {
        if (pitch == null) {
            return null;
        }
        String size = LanguageModLoader.format("ground_pitch_dims", String.valueOf(Math.round(pitch.lengthYd())),
                String.valueOf(Math.round(pitch.widthYd())));
        String fall;
        if (pitch.sloped()) {
            String end = LanguageModLoader.getValue(
                    pitch.toward() == GroundPitches.Toward.TOWN ? "ground_pitch_end_town" : "ground_pitch_end_country");
            fall = LanguageModLoader.format("ground_pitch_slope", end);
        } else {
            fall = LanguageModLoader.getValue("ground_pitch_flat");
        }
        return size + ", " + fall;
    }
}
