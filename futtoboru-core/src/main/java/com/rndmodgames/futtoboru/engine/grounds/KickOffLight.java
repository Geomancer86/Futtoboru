package com.rndmodgames.futtoboru.engine.grounds;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.simulation.DarkStops;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.match.ecs.view.AtmosphereEra;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * POL-KICKOFF-LIGHT: the secretary's kick-off and the light. From the 1889 law the referee may stop a match for
 * darkness ({@link DarkStops}); a late kick-off in midwinter is the risk. This reads that risk before the match, from
 * DarkStops' own maths and gates (never a second model): the ground's sunset and the chance the referee stops a match
 * kicked off at a time ({@link DarkStops#stopChance}), as five words with 1-5 stars (D46, cut by {@link #CUTS}).
 *
 * <p>An afternoon friendly's kick-off is the host's to set among {@link #CHOICES}: earlier beats the dusk but the
 * works are not out, so fewer pay at the gate; later brings more of them in (the gate factor {@link #crowdFactor},
 * placeholder D30). AI hosts choose by the same rule (D31, {@link #aiKickOff}): the time with the best gate whose light
 * should hold. A side that comes in late (TRAVEL-01) is not foreseen: it can still run the match into the dark.
 */
public final class KickOffLight {

    /** The afternoon kick-offs a host may pick; the usual one is {@link FriendlyArranger#KICK_OFF_HOUR}. placeholder */
    public static final List<LocalTime> CHOICES = List.of(LocalTime.of(14, 0), LocalTime.of(14, 30),
            LocalTime.of(FriendlyArranger.KICK_OFF_HOUR, 0), LocalTime.of(15, 30));
    /** The usual afternoon kick-off. */
    public static final LocalTime USUAL = LocalTime.of(FriendlyArranger.KICK_OFF_HOUR, 0);
    /** The gate lost per half hour earlier than the usual: the works are not out. placeholder (D30) */
    static final double EARLY_GATE_PER_HALF_HOUR = 0.10;
    /** The gate won per half hour later than the usual: more of the works are in. placeholder (D30) */
    static final double LATE_GATE_PER_HALF_HOUR = 0.05;
    /** The four cuts of the stop chance between the five words (holds / should hold / doubtful / may fail / fails). */
    public static final double[] CUTS = { 0.01, 0.10, 0.25, 0.60 };
    /** The worst word an AI host accepts: the light should hold. placeholder (D30) */
    static final int AI_MAX_BAND = 2;
    /** The words of the five bands (1..5). */
    static final String[] WORD_KEYS = { "kickoff_light_word_1", "kickoff_light_word_2", "kickoff_light_word_3",
            "kickoff_light_word_4", "kickoff_light_word_5" };

    /**
     * The light of a kick-off at a ground.
     *
     * @param sunset the ground's sunset that day (null: the sun does not set)
     * @param law    true when the referee may stop for the light there that day (the law in force, no lights)
     * @param chance the chance the referee stops it (0 without the law)
     * @param band   1 (the light will hold) .. 5 (the light will fail)
     */
    public record Reading(LocalTime sunset, boolean law, double chance, int band) {
        /** @return the bundle key of the band's words */
        public String wordKey() {
            return WORD_KEYS[Math.max(1, Math.min(5, band)) - 1];
        }
    }

    private KickOffLight() {
    }

    /** @return the band (1..5) of a stop chance */
    public static int band(double chance) {
        int band = 1;
        for (double c : CUTS) {
            if (chance >= c) {
                band++;
            }
        }
        return band;
    }

    /**
     * The light of a kick-off at {@code ground} for a match hosted by {@code home}; null when there is nothing to say: no
     * kick-off or club, an evening match (kicked off in the dark, under lamps or lights), or a southern ground of no
     * known latitude.
     */
    public static Reading read(AtmosphereEra era, Club home, boolean neutral, Stadium ground, LocalDateTime kickOff) {
        if (home == null || kickOff == null) {
            return null;
        }
        double[] place = DarkStops.place(home, ground);
        if (place == null) {
            return null;
        }
        LocalDate day = kickOff.toLocalDate();
        LocalTime sunset = DarkStops.sunset(day, place[0], place[1]);
        LocalTime start = kickOff.getHour() == 0 && kickOff.getMinute() == 0 ? USUAL : kickOff.toLocalTime();
        if (sunset != null && !start.isBefore(sunset.plusHours(1))) {
            return null; // an evening match: kicked off after dark
        }
        boolean law = DarkStops.mayStop(era, day, home, neutral);
        double chance = law ? DarkStops.stopChance(kickOff, 0, place[0], place[1]) : 0;
        return new Reading(sunset, law, chance, band(chance));
    }

    /** The light of a kick-off at {@code home}'s own ground. */
    public static Reading read(AtmosphereEra era, Club home, LocalDateTime kickOff) {
        return read(era, home, false, home != null ? home.getStadium() : null, kickOff);
    }

    /** The light of an unplayed fixture at its ground; null for a played one or an exhibition night. */
    public static Reading of(AtmosphereEra era, SaveGame game, Match match) {
        if (game == null || match == null || Boolean.TRUE.equals(match.getIsPlayed()) || match.getExhibition() != null
                || match.getHomeClubId() == null) {
            return null;
        }
        Club home = game.getClubById(match.getHomeClubId());
        boolean neutral = com.rndmodgames.futtoboru.engine.cup.NeutralVenues.isNeutral(match);
        Stadium ground = neutral ? com.rndmodgames.futtoboru.engine.cup.NeutralVenues.stadiumOf(match, game)
                : home != null ? home.getStadium() : null;
        return read(era, home, neutral, ground, match.getMatchDateTime());
    }

    /**
     * The month view's "late light" mark: a fixture whose kick-off runs past sunset into a light the referee may
     * stop for (a stop chance of the second word or worse).
     */
    public static boolean lateLight(Reading r) {
        return r != null && r.law() && r.band() >= 2;
    }

    /** The wall minutes a full match lasts with its interval: when the light must still hold. */
    static final int MATCH_WALL_MINUTES = 100;

    /** True when a match kicked off at {@code kickOff} is still on when the sun sets. */
    public static boolean runsPastSunset(Reading r, LocalDateTime kickOff) {
        return r != null && r.sunset() != null && kickOff != null
                && kickOff.toLocalTime().plusMinutes(MATCH_WALL_MINUTES).isAfter(r.sunset());
    }

    /** "Sunset 15:52; the light may fail" (the words; the stars beside it are the screen's), empty for none. */
    public static String line(Reading r) {
        if (r == null || r.sunset() == null) {
            return "";
        }
        String sunset = com.rndmodgames.localization.GameFormat.time(r.sunset());
        return r.law()
                ? com.rndmodgames.localization.LanguageModLoader.format("kickoff_light_line", sunset,
                        com.rndmodgames.localization.LanguageModLoader.getValue(r.wordKey()))
                : com.rndmodgames.localization.LanguageModLoader.format("kickoff_light_no_law", sunset);
    }

    /** @return the stars of a reading's band (D46): everyone reads the same sun, so whole stars; none without the law */
    public static com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.Rating stars(Reading r) {
        return r == null || !r.law() ? com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.NONE
                : com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.whole(r.band());
    }

    /**
     * The sentence an offer letter adds (a space first): "Kick-off 15:30, sunset 15:52: the light may fail (4 stars)."
     * Only for a match the referee may stop that is still on at sunset; else empty.
     */
    public static String letterLine(Reading r, LocalDateTime kickOff) {
        if (r == null || !r.law() || !runsPastSunset(r, kickOff)) {
            return "";
        }
        String words = com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.withText(
                com.rndmodgames.localization.LanguageModLoader.getValue(r.wordKey()), stars(r));
        return " " + com.rndmodgames.localization.LanguageModLoader.format("kickoff_light_letter",
                com.rndmodgames.localization.GameFormat.time(kickOff), com.rndmodgames.localization.GameFormat.time(
                        r.sunset()), words);
    }

    /** True when {@code day} at {@code home} is an afternoon kick-off the host may set (not a lit evening). */
    public static boolean settable(Club home, LocalDate day) {
        return day != null && !Floodlights.midweekEvening(home, day);
    }

    /** @return half hours from the usual kick-off: negative earlier, positive later */
    static int halfHoursFromUsual(LocalTime time) {
        return Math.round((time.toSecondOfDay() - USUAL.toSecondOfDay()) / 1800f);
    }

    /** The gate factor of an afternoon kick-off at {@code time}: below 1 earlier than the usual, above it later. */
    public static double gateFactor(LocalTime time) {
        if (time == null) {
            return 1.0;
        }
        int half = halfHoursFromUsual(time);
        return half < 0 ? Math.max(0.1, 1 + half * EARLY_GATE_PER_HALF_HOUR) : 1 + half * LATE_GATE_PER_HALF_HOUR;
    }

    /**
     * The crowd factor of a match's kick-off: a friendly kicked off in the afternoon away from the usual hour
     * ({@link #gateFactor}); 1 for any other match (a date-only fixture, an evening, an exhibition).
     */
    public static double crowdFactor(Match match) {
        if (match == null || match.getMatchDateTime() == null || match.getExhibition() != null
                || !FriendlyArranger.isFriendly(match)) {
            return 1.0;
        }
        LocalTime t = match.getMatchDateTime().toLocalTime();
        if (!CHOICES.contains(t)) {
            return 1.0;
        }
        return gateFactor(t);
    }

    /**
     * The AI host's kick-off for a friendly at {@code home} on {@code day} (D31): a lit weekday evening stays at its
     * lights; else of {@link #CHOICES} the one with the best gate whose light should hold (no worse than
     * {@link #AI_MAX_BAND}), and when none holds the earliest.
     */
    public static LocalDateTime aiKickOff(AtmosphereEra era, Club home, LocalDate day) {
        if (!settable(home, day)) {
            return Floodlights.kickOff(home, day);
        }
        LocalTime best = null;
        for (LocalTime t : CHOICES) {
            Reading r = read(era, home, day.atTime(t));
            int band = r != null ? r.band() : 1;
            if (band <= AI_MAX_BAND && (best == null || gateFactor(t) > gateFactor(best))) {
                best = t;
            }
        }
        return day.atTime(best != null ? best : CHOICES.get(0));
    }
}
