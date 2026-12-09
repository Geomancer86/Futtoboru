package com.rndmodgames.futtoboru.match.watch;

import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.grounds.GroundPitches;
import com.rndmodgames.futtoboru.engine.grounds.Turf;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.MatchWeather;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.match.ecs.view.EraLook;
import com.rndmodgames.futtoboru.match.ecs.view.GroundLocations;
import com.rndmodgames.futtoboru.match.ecs.view.GroundPlaces;
import com.rndmodgames.futtoboru.match.ecs.view.GroundSeed;
import com.rndmodgames.futtoboru.match.ecs.view.GroundStands;
import com.rndmodgames.futtoboru.match.ecs.view.NightLight;
import com.rndmodgames.futtoboru.match.ecs.view.PitchArt;
import com.rndmodgames.futtoboru.match.ecs.view.PitchStyles;
import com.rndmodgames.futtoboru.match.ecs.view.ViewFrame;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * TS-03 (RECRUITMENT_AND_TRIALS.md section 5.4b): where a trial day is held and what the viewer draws there, VIEW ONLY
 * (the scenes' simulated pitch and so every result are unchanged). On the club's own ground the scene takes what a
 * match at that ground on that date takes: the ground's pitch (size, slope, turf tint: {@link GroundPitches}), its
 * stands, its worn turf ({@link Turf}), its place's sun and floodlights ({@link NightLight}), the day's weather
 * ({@link MatchWeather}, the same draw a match at that ground that day has) and the era look ({@link EraLook}, the
 * friendly's rules: a trial is a practice match). On a hired field, or for a club with no ground, it is a plain field:
 * the default pitch, no stands, flat unworn turf, no lights; the day's weather and sun still fall on it.
 *
 * @param where   the own ground or a hired field
 * @param ground  the club's ground (own ground only, else null)
 * @param pitch   the drawn pitch ({@link GroundPitches.Pitch#DEFAULT} on a plain field)
 * @param stands  the ground's stands, null on a plain field
 * @param weather the day's weather at the club's town
 * @param look    the era look of the day
 * @param turf    the ground's worn cells, null when fresh or plain
 */
public record TrialGround(Where where, Stadium ground, GroundPitches.Pitch pitch, GroundStands.Layout stands,
        MatchWeather weather, LocalDateTime when, double latitude, double longitude, boolean floodlit, float[] turf,
        EraLook look, String place) {

    /** Where the day is held. */
    public enum Where {
        OWN_GROUND, HIRED_FIELD;

        /** A club with no ground of its own can only hire a field. */
        public static Where of(Club club) {
            return club == null || club.getStadium() == null ? HIRED_FIELD : OWN_GROUND;
        }
    }

    /** The setting of a trial day of {@code club} on {@code when}, held where {@link Where#of} says. */
    public static TrialGround of(Club club, LocalDateTime when, RandomSource root, EraProfile era) {
        return of(club, when, Where.of(club), root, era);
    }

    /**
     * @param where HIRED_FIELD gives the plain field even for a club with a ground; OWN_GROUND for a club with no
     *              ground falls back to the plain field
     * @param root  the game's root stream (only forked, never drawn from), null: a dry still day
     * @param era   the era rules (null: the Victorian look)
     */
    public static TrialGround of(Club club, LocalDateTime when, Where where, RandomSource root, EraProfile era) {
        Stadium stadium = club == null ? null : club.getStadium();
        boolean own = where == Where.OWN_GROUND && stadium != null;
        MatchWeather weather = root == null || club == null || when == null ? MatchWeather.DRY
                : MatchWeather.of(root, when.toLocalDate(), MatchWeather.groundOf(club));
        EraLook look = when == null ? EraLook.VICTORIAN : EraLook.of(when.toLocalDate(), era, true);
        String town = club == null ? null : club.getDataId();
        GroundLocations.Place at = own ? GroundLocations.shared().forMatch(false, null, id -> null, stadium) : null;
        double lat = at != null ? at.lat() : GroundPlaces.latitude(town);
        double lon = at != null ? at.lon() : GroundPlaces.longitude(town);
        if (!own) {
            return new TrialGround(Where.HIRED_FIELD, null, GroundPitches.Pitch.DEFAULT, null, weather, when, lat, lon,
                    false, null, look, town);
        }
        GroundPitches.Pitch p = GroundPitches.shared().forGround(stadium);
        return new TrialGround(Where.OWN_GROUND, stadium, p == null ? GroundPitches.Pitch.DEFAULT : p,
                GroundStands.forGround(stadium), weather, when, lat, lon, NightLight.groundLit(club, when),
                stadium.getTurf() != null ? Turf.cells(stadium) : null, look, town);
    }

    public boolean own() {
        return where == Where.OWN_GROUND;
    }

    /** The drawn pitch: the ground's own under the Laws, or the 1888 default of a plain field. */
    public PitchGeometry geometry() {
        return own() ? pitch.geometry() : new PitchGeometry(PitchParams.defaults1888());
    }

    /** The pitch's look: the ground's turf tint and slope, or the plain 1888 field. */
    public PitchArt.Style style() {
        return own() ? PitchStyles.of(pitch) : PitchArt.Style.of1888();
    }

    /**
     * Sets everything view-side on the frame (not the weather: {@code MatchViewer} copies the pitch's own each frame,
     * so {@link com.rndmodgames.futtoboru.match.ecs.view.MatchViewer#setWeather} carries it). The scenes are
     * simulated on the default pitch, so that is the frame's sim pitch and the men are mapped onto the drawn one.
     */
    public void apply(ViewFrame frame, long fallbackSeed) {
        frame.setSimPitch(new PitchGeometry(PitchParams.defaults1888()));
        long seed = own() ? GroundSeed.of(false, null, id -> null, ground, fallbackSeed) : fallbackSeed;
        frame.setPitch(geometry(), style(), seed);
        frame.setStands(stands); // null on a plain field: no stands drawn
        frame.setEraLook(look);
        GroundSetting.daylight(frame, place, when, latitude, longitude, floodlit);
        frame.setTurf(turf);
        frame.setSurface(weather.surface());
        frame.setWetness(weather.wetness());
    }
}
