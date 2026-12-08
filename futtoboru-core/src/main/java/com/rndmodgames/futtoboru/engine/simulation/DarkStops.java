package com.rndmodgames.futtoboru.engine.simulation;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.function.Consumer;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.temporal.Postponements;
import com.rndmodgames.futtoboru.match.ecs.view.AtmosphereEra;
import com.rndmodgames.futtoboru.match.ecs.view.GroundLocations;
import com.rndmodgames.futtoboru.match.ecs.view.LightGrade;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ENG-DARKSTOP: the referee may stop a match when the light fails. From the IFAB law of 1889 (the {@code darkness-cue}
 * row of {@code era/atmosphere.json}, read for the home club's country; default deny), a match that runs past sunset
 * by more than the civil dusk ({@link DarkParams#startElevation}) may be called off: each minute in the gloom the referee stops
 * it with a chance rising with the darkness ({@link #hazard}). Before the law play just goes on in the gloom. The sun is
 * the viewer's ({@link LightGrade}: date, clock and the ground's latitude from {@link GroundLocations}); a side that came
 * in late (TRAVEL-01, {@link Match#getAwayLateMinutes()}) kicked off late by that much. A match kicked off in the dark
 * (an evening under lamps), an exhibition, a floodlit ground with its lights allowed, or a fixture already voided
 * {@link DarkParams#maxVoids} times is never stopped.
 *
 * <p>The stop minute is decided before the match on its own stream ({@code darkstop:<match key>}), so the instant
 * result and the ECS engine stop at the same minute for the same seed (the ECS engine plays to it, the instant result
 * strikes the goals after it, both as for a lamp failure, E-05) and no other draw moves. What follows reads the
 * competition's rule from the era data, {@code rules.abandonedStandsFromMinute} (placeholder, D30; per country and
 * competition): 0 = the match is replayed (the usual rule; every cup tie); N = a match stopped at minute N or later
 * keeps its score. A friendly has nothing to replay: its score stands. A replayed match does not count: the fixture is
 * cleared and rearranged by {@link Postponements#postponeFor} (the frost rule, why {@link #WHY}), so the table counts
 * only the replay. The AI clubs' matches and the player's alike (D31); the player reads why in a letter.
 */
public final class DarkStops {

    /** Why the match was stopped ({@link Match#getAbandonedWhy()}, {@link Match#getPostponedWhy()}). */
    public static final String WHY = "darkness";
    /** The atmosphere row of the law (IFAB 1889: the referee may stop for darkness). */
    public static final String EFFECT = "darkness-cue";
    /** The competition's rule: a match stopped at this minute or later keeps its score; 0 = always replayed. */
    public static final String STANDS_PARAM = "rules.abandonedStandsFromMinute";
    // DATA-DARKPARAMS: the elevations, the hazard, the voids and the default kick-off hour are era data (DarkParams).
    /** The minutes the referee may stop at (a full match). */
    static final int LAST_MINUTE = 90;

    private DarkStops() {
    }

    /** The gloom 0 (light enough) .. 1 (full) at a sun elevation, linear between the two limits. */
    public static double gloom(double elevation, DarkParams p) {
        double t = (p.startElevation() - elevation) / (p.startElevation() - p.fullElevation());
        return t <= 0 ? 0 : (t >= 1 ? 1 : t);
    }

    /** The chance the referee stops the match in a minute played at this sun elevation: rises as the gloom squared. */
    public static double hazard(double elevation, DarkParams p) {
        double g = gloom(elevation, p);
        return p.maxHazard() * g * g;
    }

    /**
     * The minute the referee stops the match for the light, 0 when it is played out. Pure: reads only its arguments and
     * draws from {@code rng} once per minute played in the gloom (no draw at all on a match that ends in the light).
     *
     * @param kickOff     the fixture's kick-off (a date-only fixture kicks off at {@link DarkParams#kickOffHour})
     * @param p           the era's numbers of the light
     * @param lateMinutes how late the play began (a side came in late), 0 on time
     * @param latitude    degrees north of the ground; NaN for {@link LightGrade#DEFAULT_LATITUDE}
     * @param longitude   degrees east of the ground; NaN for {@link LightGrade#DEFAULT_LONGITUDE}
     */
    public static int stopMinute(LocalDateTime kickOff, int lateMinutes, double latitude, double longitude,
            RandomSource rng, DarkParams p) {
        if (kickOff == null || rng == null) {
            return 0;
        }
        LocalDateTime start = startOf(kickOff, lateMinutes, p);
        if (LightGrade.elevationAt(start, 0, latitude, longitude) <= p.startElevation()) {
            return 0; // kicked off in the dark: an evening under lamps, not this law
        }
        if (LightGrade.elevationAt(start, LAST_MINUTE * 60.0, latitude, longitude) > p.startElevation()) {
            return 0; // over before the light goes
        }
        for (int minute = 1; minute <= LAST_MINUTE; minute++) {
            double h = hazard(LightGrade.elevationAt(start, minute * 60.0, latitude, longitude), p);
            if (h > 0 && rng.nextDouble() < h) {
                return minute;
            }
        }
        return 0;
    }

    /** The moment play began: the fixture's kick-off (15:00 for a date-only one) plus the minutes it began late. */
    static LocalDateTime startOf(LocalDateTime kickOff, int lateMinutes, DarkParams p) {
        LocalDateTime start = kickOff.getHour() == 0 && kickOff.getMinute() == 0
                ? kickOff.toLocalDate().atTime(p.kickOffHour(), 0) : kickOff;
        return start.plusMinutes(Math.max(0, lateMinutes));
    }

    /** True when the law lets the referee stop for darkness on {@code day} in {@code country} (a data id; null: none). */
    public static boolean lawInForce(AtmosphereEra era, LocalDate day, String country) {
        return era != null && day != null && era.allow(EFFECT, day, era.region(country), Set.of()).allowed();
    }

    /**
     * The stop minute of {@code match} about to be played, 0 when it is played out (see the class comment).
     *
     * @param era     the atmosphere table of the game's data (null: no law known, never stopped)
     * @param ground  the ground it is played on (the neutral venue or the home club's), null when unknown
     * @param rng     the match's darkness stream ({@code root.fork("darkstop:" + key)})
     */
    public static int decide(AtmosphereEra era, Match match, Club home, boolean neutral, Stadium ground,
            RandomSource rng) {
        if (match == null || home == null || match.getMatchDateTime() == null || match.getExhibition() != null
                || match.isContinental()) { // FIX-CONTSLICE: a European tie is a floodlit night (19:30), never stopped for dusk
            return 0;
        }
        LocalDate day = match.getMatchDateTime().toLocalDate();
        DarkParams p = DarkParams.at(home, day);
        if (voids(match) >= p.maxVoids()) {
            return 0;
        }
        if (!mayStop(era, day, home, neutral)) {
            return 0;
        }
        double[] place = place(home, ground);
        if (place == null) {
            return 0;
        }
        int late = match.getAwayLateMinutes() != null ? match.getAwayLateMinutes() : 0;
        return stopMinute(match.getMatchDateTime(), late, place[0], place[1], rng, p);
    }

    /**
     * POL-KICKOFF-LIGHT: true when the referee may stop a match at {@code home}'s ground on {@code day} for the light:
     * the law in force for the home club's country, and no lit ground with its lights allowed (a neutral venue's
     * lights are not counted). The same gates {@link #decide} reads.
     */
    public static boolean mayStop(AtmosphereEra era, LocalDate day, Club home, boolean neutral) {
        if (home == null || !lawInForce(era, day, EraRules.countryOf(home))) {
            return false;
        }
        return neutral || !(com.rndmodgames.futtoboru.engine.grounds.Floodlights.lit(home)
                && com.rndmodgames.futtoboru.engine.grounds.Floodlights.allowed(home, day)); // the lights go on
    }

    /**
     * POL-KICKOFF-LIGHT: the latitude and longitude {@link #decide} reads for a ground ({@code [lat, lon]}, NaN for
     * the default ground of {@link LightGrade}); null when no latitude is known and the default one (a northern
     * ground) would be wrong for the home club's southern country.
     */
    public static double[] place(Club home, Stadium ground) {
        GroundLocations.Place place = ground != null ? GroundLocations.shared().place(ground.getDataId()) : null;
        if (place == null && com.rndmodgames.futtoboru.engine.temporal.Climate.isSouthern(EraRules.countryOf(home))) {
            return null; // no latitude known, and the default one is a northern ground
        }
        return new double[] { place != null ? place.lat() : Double.NaN, place != null ? place.lon() : Double.NaN };
    }

    /**
     * POL-KICKOFF-LIGHT: the chance the referee stops a match kicked off at {@code kickOff} for the light, from the
     * very minutes and hazards {@link #stopMinute} draws on (one minus the chance every minute in the gloom passes):
     * 0 for a match kicked off in the dark or over before the light goes. No draw.
     */
    public static double stopChance(LocalDateTime kickOff, int lateMinutes, double latitude, double longitude,
            DarkParams p) {
        if (kickOff == null) {
            return 0;
        }
        LocalDateTime start = startOf(kickOff, lateMinutes, p);
        if (LightGrade.elevationAt(start, 0, latitude, longitude) <= p.startElevation()
                || LightGrade.elevationAt(start, LAST_MINUTE * 60.0, latitude, longitude) > p.startElevation()) {
            return 0;
        }
        double through = 1;
        for (int minute = 1; minute <= LAST_MINUTE; minute++) {
            through *= 1 - hazard(LightGrade.elevationAt(start, minute * 60.0, latitude, longitude), p);
        }
        return 1 - through;
    }

    /** Sun elevation (degrees) of sunset: the upper limb on the horizon, with the air's bending. */
    static final double SUNSET_ELEVATION = -0.833;

    /**
     * POL-KICKOFF-LIGHT: sunset on {@code day} at a ground (NaN coordinates: the default ground), to the minute, from
     * the sun of {@link LightGrade}; null when the sun does not set after noon (a polar day).
     */
    public static java.time.LocalTime sunset(LocalDate day, double latitude, double longitude) {
        if (day == null) {
            return null;
        }
        LocalDateTime noon = day.atTime(12, 0);
        for (int minute = 0; minute < 12 * 60; minute++) {
            if (LightGrade.sunElevation(day.getDayOfYear(), 12 + minute / 60.0,
                    Double.isNaN(latitude) ? LightGrade.DEFAULT_LATITUDE : latitude,
                    Double.isNaN(longitude) ? LightGrade.DEFAULT_LONGITUDE : longitude) <= SUNSET_ELEVATION) {
                return noon.plusMinutes(minute).toLocalTime();
            }
        }
        return null;
    }

    /** How many meetings of this fixture were stopped for bad light and voided. */
    public static int voids(Match match) {
        return match.getDarkVoids() != null ? match.getDarkVoids() : 0;
    }

    /**
     * True when the referee stopped this played match for bad light, or (ENG-FOGSTOP) for fog: the two stops share
     * every rule that follows.
     */
    public static boolean stopped(Match match) {
        return match != null && isStopWhy(match.getAbandonedWhy()) && match.getAbandonedAtMinute() != null;
    }

    /** ENG-FOGSTOP: true for the why of a referee's stop ({@link #WHY} darkness, {@link FogStops#WHY} fog). */
    public static boolean isStopWhy(String why) {
        return WHY.equals(why) || FogStops.WHY.equals(why);
    }

    /** ENG-FOGSTOP: true when the why is fog (any other stop reads as darkness, as every stop before fog did). */
    static boolean fog(String why) {
        return FogStops.WHY.equals(why);
    }

    /** The competition's rule: the minute from which a stopped match keeps its score, 0 = always replayed. */
    public static int standsFrom(SaveGame game, Match match) {
        LocalDate day = match.getMatchDateTime() != null ? match.getMatchDateTime().toLocalDate() : null;
        return EraRules.at(day, EraRules.competitionOf(game, match)).getInt(STANDS_PARAM);
    }

    /**
     * True when {@code match} was stopped for bad light and must be replayed: a League or cup match stopped before the
     * minute its competition's rule lets the score stand (every cup tie: the rule is 0). A friendly's score stands.
     */
    public static boolean replayDue(SaveGame game, Match match) {
        if (!stopped(match) || match.getMatchType() == null || match.getMatchType() == Match.FRIENDLY_MATCH) {
            return false;
        }
        int from = standsFrom(game, match);
        return from <= 0 || match.getAbandonedAtMinute() < from;
    }

    /**
     * The stopped match does not count: its play is cleared, the minute and score kept for the why line, and the
     * fixture is rearranged by the League's (or the cup's) rule. The player's club gets a letter when it played.
     *
     * @param letters where the player's letter goes (null: none)
     * @return the replay's day, null when it could not be rearranged
     */
    public static LocalDate voidAndReplay(SaveGame game, Match match, Club home, Club away, Consumer<Message> letters) {
        int minute = match.getAbandonedAtMinute();
        String why = fog(match.getAbandonedWhy()) ? FogStops.WHY : WHY; // ENG-FOGSTOP: read before the play is cleared
        String score = (match.getHomeGoals() != null ? match.getHomeGoals() : 0) + "-"
                + (match.getAwayGoals() != null ? match.getAwayGoals() : 0);
        LocalDate today = match.getMatchDateTime().toLocalDate();
        clearPlay(match);
        match.setDarkVoids(voids(match) + 1);
        match.setDarkVoidMinute(minute);
        match.setDarkVoidScore(score);
        match.setDarkVoidWhy(why);
        LocalDate replay = Postponements.postponeFor(game, match, today, why);
        Log.info(Log.ENGINE_MATCH, "DarkStops", name(home) + " v " + name(away) + " on " + today
                + " stopped for " + why + " at " + minute + "' (" + score + "), replay " + replay);
        Club mine = game.getCurrentClub();
        if (letters != null && mine != null && mine.getId() != null
                && (mine.getId().equals(home.getId()) || mine.getId().equals(away.getId()))) {
            letters.accept(voidLetter(match, home, away, today, minute, score, replay, why));
        }
        return replay;
    }

    /** The match as before kick-off: no result, sheets, journey, events or ratings (its fixture and history kept). */
    static void clearPlay(Match match) {
        match.setIsPlayed(false);
        match.setHomeGoals(0);
        match.setAwayGoals(0);
        match.getHomeScorerIds().clear();
        match.getAwayScorerIds().clear();
        match.setHomeGoalMinutes(new java.util.ArrayList<>());
        match.setAwayGoalMinutes(new java.util.ArrayList<>());
        match.setHomeInjuries(new java.util.ArrayList<>());
        match.setAwayInjuries(new java.util.ArrayList<>());
        match.setHomeSheet(null);
        match.setAwaySheet(null);
        match.setHomeOutIds(null);
        match.setAwayOutIds(null);
        match.setHomeCommitteeChange(null);
        match.setAwayCommitteeChange(null);
        match.setHomeCommitteeFavour(null);
        match.setAwayCommitteeFavour(null);
        match.setHomeStoodFirmId(null);
        match.setAwayStoodFirmId(null);
        match.setHomeWord(null);
        match.setAwayWord(null);
        match.setAwayTravel(null);
        match.setAwayTravelPence(null);
        match.setAwayLateMinutes(null);
        match.clearSubstitutions();
        match.setSubsRefused(null);
        match.setSubOrdersDropped(null);
        match.setHomeIntervalWord(null);
        match.setAwayIntervalWord(null);
        match.setToss(null);
        match.setPenalties(null);
        match.setOfficials(null);
        match.setHomeWhy(null);
        match.setAwayWhy(null);
        match.setAttendance(0);
        match.setEventLog(null);
        match.setRatings(null);
        match.setStats(null);
        match.setManCounts(null);
        match.setEngineVersion(null);
        match.setTickProfile(null);
        match.setOrders(null);
        match.setEngineSnapshot(null);
        match.setUnderstanding(null);
        match.setSeed(null);
        match.setAbandonedAtMinute(null);
        match.setAbandonedWhy(null);
    }

    /**
     * The player's letter: the referee stopped it for bad light (ENG-FOGSTOP: or fog, {@code why}) at minute N, it does
     * not count, the replay's day.
     */
    static Message voidLetter(Match match, Club home, Club away, LocalDate day, int minute, String score,
            LocalDate replay, String why) {
        boolean fog = fog(why);
        String what = replay == null ? ""
                : "\n\n" + LanguageModLoader.format(match.getMatchType() != null
                        && match.getMatchType() == Match.LEAGUE_MATCH ? "msg_postponed_league" : "msg_postponed_cup",
                        GameFormat.weekdayDate(replay));
        Message m = new Message();
        m.setCategory(MessageCategory.MATCH);
        m.setMessageType(Postponements.MSG_POSTPONED);
        m.setPriority(MessagePriority.NORMAL);
        String titleKey = fog ? "fogstop_void_title" : "darkstop_void_title";
        String bodyKey = fog ? "fogstop_void_body" : "darkstop_void_body";
        String title = LanguageModLoader.format(titleKey, name(home), name(away), GameFormat.mediumDate(day));
        String body = LanguageModLoader.format(bodyKey, GameFormat.integer(minute), score, name(home), name(away));
        m.setTitle(title);
        m.setPlainTextMessage(body + what);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }

    /**
     * The why line of a result letter: a match stopped for bad light whose score stands, or the replay of one that was
     * voided; null for any other match.
     */
    public static String resultLine(Match match) {
        if (stopped(match)) {
            return LanguageModLoader.format(fog(match.getAbandonedWhy()) ? "fogstop_score_stands"
                    : "darkstop_score_stands", GameFormat.integer(match.getAbandonedAtMinute()));
        }
        if (match != null && match.getDarkVoidMinute() != null) {
            return LanguageModLoader.format(fog(match.getDarkVoidWhy()) ? "fogstop_replay_line"
                    : "darkstop_replay_line", GameFormat.integer(match.getDarkVoidMinute()),
                    match.getDarkVoidScore() != null ? match.getDarkVoidScore() : "");
        }
        return null;
    }

    private static String name(Club c) {
        return c == null ? "?" : c.getName() != null ? c.getName() : String.valueOf(c.getId());
    }
}
