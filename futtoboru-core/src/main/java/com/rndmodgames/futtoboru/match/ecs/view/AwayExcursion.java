package com.rndmodgames.futtoboru.match.ecs.view;

import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.fans.Derbies;
import com.rndmodgames.futtoboru.engine.season.GroundPlaces;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * VIEW-SQUIBS (MATCH_ERA_ATMOSPHERE 4.6): is this match an away excursion, a big away trip with a large travelling
 * support (excursion trains, a cup tie or a derby)? A pure, unseeded rule over facts the match already has: its type,
 * the distance between the two grounds ({@link GroundPlaces#km}), the derby flag and the day. It draws from no random
 * stream and never touches a result; the era table ({@code fireworks-squibs}, from 1893) is the second gate. The
 * thresholds are placeholder (D30).
 */
public final class AwayExcursion {

    /** The event kind stamped on the match. */
    public static final String KIND = "away-excursion";
    /** First day of the rule: the excursion trains of the 1893 season. placeholder (D30) */
    public static final LocalDate FROM = LocalDate.of(1893, 1, 1);
    /** A cup tie this far away (km, grounds apart) brings a travelling crowd. placeholder (D30) */
    public static final double CUP_KM = 40;
    /** A league match this far away (km) is an excursion trip. placeholder (D30) */
    public static final double LEAGUE_KM = 120;

    private AwayExcursion() {
    }

    /**
     * The rule. {@code km} is the distance between the grounds, NaN or negative when unknown; {@code neutral} a neutral
     * venue (no away end); {@code derby} the rivals flag.
     */
    public static boolean is(LocalDate day, Integer matchType, boolean neutral, double km, boolean derby) {
        if (day == null || day.isBefore(FROM) || neutral || matchType == null) {
            return false;
        }
        boolean cup = matchType == Match.CUP_MATCH;
        if (!cup && matchType != Match.LEAGUE_MATCH) {
            return false;
        }
        if (derby) {
            return true;
        }
        boolean known = !Double.isNaN(km) && km >= 0 && km < GroundPlaces.UNKNOWN_KM;
        return known && km >= (cup ? CUP_KM : LEAGUE_KM);
    }

    /** The rule for a fixture, looking its clubs up in the database; false when the clubs or grounds are unknown. */
    public static boolean of(Match m) {
        if (m == null || m.getMatchDateTime() == null || m.getHomeClubId() == null || m.getAwayClubId() == null) {
            return false;
        }
        boolean neutral = m.getVenue() != null && !m.getVenue().isEmpty();
        if (neutral || m.getMatchDateTime().toLocalDate().isBefore(FROM)) {
            return false;
        }
        DatabaseLoader db = DatabaseLoader.getInstance();
        Club home = db == null ? null : db.getClubById(m.getHomeClubId());
        Club away = db == null ? null : db.getClubById(m.getAwayClubId());
        if (home == null || away == null) {
            return false;
        }
        double km = home.getStadium() != null && away.getStadium() != null
                ? GroundPlaces.km(home.getStadium().getDataId(), away.getStadium().getDataId()) : Double.NaN;
        return is(m.getMatchDateTime().toLocalDate(), m.getMatchType(), neutral, km, Derbies.isDerby(home, away));
    }
}
