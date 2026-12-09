package com.rndmodgames.futtoboru.engine.era;

import java.time.MonthDay;
import java.time.format.DateTimeParseException;
import java.util.Locale;

import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * ER65-02 (D73, docs/design/ERA_RULES_1946_1966.md 2.1): typed reads of the 1946-66 era parameters (substitutes,
 * floodlit play, the transfer deadline, loans, title ties, relegation by places or averages, the foreign men on a team
 * sheet). Each read takes a resolved profile, which match and competition code gets from the scoped read
 * {@link EraRules#at(java.time.LocalDate, String, String)} (ER65-01: a country's rule never reaches another
 * country's match). Every parameter is optional: a profile without it (an older pack) reads the 1888 value, so
 * nothing changes before its event. Nothing in the game reads these yet; ER65-03..05 add the events, SUB-01.. the
 * readers.
 */
public final class PostwarRules {

    public static final String MAX_SUBSTITUTES = "rules.maxSubstitutes";
    public static final String SUBSTITUTES_NAMED = "rules.substitutesNamed";
    public static final String SUBSTITUTE_REASON = "rules.substituteReason";
    public static final String SUBSTITUTE_BEFORE = "rules.substituteBefore";
    public static final String WHITE_BALL = "ball.white";
    public static final String SUBSTITUTE_NUMBER = "kit.substituteNumber";
    public static final String FLOODLIT_MATCHES = "league.floodlitMatches";
    public static final String TRANSFER_DEADLINE = "league.transferDeadline";
    public static final String LOANS_PER_SEASON = "league.loansPerSeason";
    public static final String TITLE_TIE = "league.titleTie";
    public static final String RELEGATION = "league.relegation";
    public static final String AVERAGE_SEASONS = "league.averageSeasons";
    public static final String FOREIGN_ON_FIELD = "league.foreignOnField";
    public static final String REELECTION = "league.reelection";
    public static final String POINTS_WIN = "league.pointsWin";
    public static final String TIE_BREAK = "league.tieBreak";

    /** Who may be replaced ({@code rules.substituteReason}). */
    public enum SubstituteReason {
        /** Never (everything before 1965 in England). */
        NONE,
        /** Only the injured keeper (Italy 1965, Argentina 1959). */
        GOALKEEPER_INJURY,
        /** Any man off or a passenger (England 1965-66). */
        INJURY,
        /** Any man, any minute (England from 1966-67). */
        ANY
    }

    /** ERA-SUBWIN: when a substitute may come on ({@code rules.substituteBefore}). */
    public enum SubstituteWindow {
        /** Any minute of the match (today's behaviour). */
        ANY,
        /** Up to and including half-time: no change in the second half (Argentina, from 6 September 1968). */
        INTERVAL
    }

    /** ER66-02: how the lowest division's bottom places keep their seats ({@code league.reelection}). */
    public enum Reelection {
        /** The members vote on the applicants (the League, 1890-91 to 1986-87). */
        VOTE,
        /** No vote: the places are settled on the table alone. */
        NONE
    }

    /** How a tie on points for the title or a relegation place is settled ({@code league.titleTie}). */
    public enum TitleTie {
        /** The {@code league.tieBreak} words decide. */
        TIEBREAK,
        /** A deciding match (the Italian spareggio, the Argentine desempate). */
        PLAYOFF
    }

    /** How clubs go down ({@code league.relegation}). */
    public enum Relegation {
        /** The places, re-election and promotion parameters decide (today's rule). */
        PLACES,
        /** Points averaged over {@code league.averageSeasons} seasons (the Argentine promedios). */
        AVERAGES,
        /** Nobody goes down (Argentina 1965-66). */
        NONE
    }

    /** The table's tie-break below points ({@code league.tieBreak}). */
    public enum TieBreak {
        GOAL_AVERAGE, GOAL_DIFFERENCE
    }

    private PostwarRules() {
    }

    /** Men who may come on in one match; 0 when the era says nothing. */
    public static int maxSubstitutes(EraProfile.Resolved r) {
        return count(r, MAX_SUBSTITUTES);
    }

    /** Men named on the bench before kick-off; 0 when the era says nothing. */
    public static int substitutesNamed(EraProfile.Resolved r) {
        return count(r, SUBSTITUTES_NAMED);
    }

    /** Who may be replaced; NONE when the era says nothing, no man may come on or the word is unknown. */
    public static SubstituteReason substituteReason(EraProfile.Resolved r) {
        if (maxSubstitutes(r) == 0) {
            return SubstituteReason.NONE;
        }
        return word(r, SUBSTITUTE_REASON, SubstituteReason.class, SubstituteReason.NONE);
    }

    /** ERA-SUBWIN: the window a substitute may come on in; ANY when the era says nothing. */
    public static SubstituteWindow substituteWindow(EraProfile.Resolved r) {
        return word(r, SUBSTITUTE_BEFORE, SubstituteWindow.class, SubstituteWindow.ANY);
    }

    /** True when a substitute may come on at all in the read's competition. */
    public static boolean substitutesAllowed(EraProfile.Resolved r) {
        return substituteReason(r) != SubstituteReason.NONE;
    }

    /** The number the substitute wears; 0 (none) when the era says nothing. */
    public static int substituteNumber(EraProfile.Resolved r) {
        return count(r, SUBSTITUTE_NUMBER);
    }

    /** True when a white ball is allowed (words only). */
    public static boolean whiteBall(EraProfile.Resolved r) {
        return flag(r, WHITE_BALL);
    }

    /** True when competitive matches may be played under lights. */
    public static boolean floodlitMatches(EraProfile.Resolved r) {
        return flag(r, FLOODLIT_MATCHES);
    }

    /** The day after which a man signed may not play in the competition this season, or null when there is none. */
    public static MonthDay transferDeadline(EraProfile.Resolved r) {
        if (r == null || !r.has(TRANSFER_DEADLINE)) {
            return null;
        }
        String text = r.getString(TRANSFER_DEADLINE).trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return MonthDay.parse("--" + text);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** Temporary transfers a club may take in per season; 0 when the era says nothing. */
    public static int loansPerSeason(EraProfile.Resolved r) {
        return count(r, LOANS_PER_SEASON);
    }

    /** How a tie on points for a deciding place is settled; TIEBREAK when the era says nothing. */
    public static TitleTie titleTie(EraProfile.Resolved r) {
        return word(r, TITLE_TIE, TitleTie.class, TitleTie.TIEBREAK);
    }

    /** How clubs go down; PLACES when the era says nothing, and PLACES for AVERAGES without seasons to average. */
    public static Relegation relegation(EraProfile.Resolved r) {
        Relegation rel = word(r, RELEGATION, Relegation.class, Relegation.PLACES);
        return rel == Relegation.AVERAGES && averageSeasons(r) == 0 ? Relegation.PLACES : rel;
    }

    /** ER66-02: how bottom places keep their seats; VOTE when the era says nothing. */
    public static Reelection reelection(EraProfile.Resolved r) {
        return word(r, REELECTION, Reelection.class, Reelection.VOTE);
    }

    /** Seasons in a relegation average; 0 when the era says nothing. */
    public static int averageSeasons(EraProfile.Resolved r) {
        return count(r, AVERAGE_SEASONS);
    }

    /** Most foreign men in one team sheet, or 0 for no limit. */
    public static int foreignOnField(EraProfile.Resolved r) {
        return count(r, FOREIGN_ON_FIELD);
    }

    /** Points for a win; 2 (the 1888 rule) when the era says nothing. */
    public static int pointsWin(EraProfile.Resolved r) {
        return r != null && r.has(POINTS_WIN) ? r.getInt(POINTS_WIN) : 2;
    }

    /** The tie-break below points; GOAL_AVERAGE (1888) when the era says nothing or the word is unknown. */
    public static TieBreak tieBreak(EraProfile.Resolved r) {
        return word(r, TIE_BREAK, TieBreak.class, TieBreak.GOAL_AVERAGE);
    }

    private static int count(EraProfile.Resolved r, String param) {
        return r != null && r.has(param) ? Math.max(0, r.getInt(param)) : 0;
    }

    private static boolean flag(EraProfile.Resolved r, String param) {
        return r != null && r.has(param) && r.getBoolean(param);
    }

    private static <E extends Enum<E>> E word(EraProfile.Resolved r, String param, Class<E> type, E fallback) {
        if (r == null || !r.has(param)) {
            return fallback;
        }
        try {
            return Enum.valueOf(type, r.getString(param).trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
