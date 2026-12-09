package com.rndmodgames.futtoboru.match.ecs.view;

import com.rndmodgames.futtoboru.engine.grounds.GroundPitches;

/**
 * PITCH-01b: the look of a ground's pitch ({@link GroundPitches}, engine-side data since PITCH-01b): the view's half of
 * what {@code GroundPitches.Pitch.style()} was in PITCH-01a, so the engine never depends on the viewer.
 */
public final class PitchStyles {

    private PitchStyles() {
    }

    /** The art's turf tint for a kind of turf. */
    public static PitchArt.Turf turf(GroundPitches.Surface surface) {
        return switch (surface) {
        case LAWN, CRICKET -> PitchArt.Turf.NORMAL;
        case GRASS, ROUGH -> PitchArt.Turf.WORN;
        case SANDY -> PitchArt.Turf.DRY;
        };
    }

    /** The look of this pitch: {@link PitchArt.Style#of1888()} with this ground's turf tint and slope. */
    public static PitchArt.Style of(GroundPitches.Pitch pitch) {
        return PitchArt.Style.of1888().withTurf(turf(pitch.surface()), pitch.surface().wear())
                .withSlope(pitch.signedFallM());
    }
}
