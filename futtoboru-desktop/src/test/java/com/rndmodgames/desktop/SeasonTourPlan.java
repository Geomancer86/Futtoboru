package com.rndmodgames.desktop;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;

/**
 * ARG-PLAYTOUR: what the season tour of {@link PlaythroughTour} is asked to do, read from the
 * {@code futtoboru.playthrough.*} properties, and its pure rules (the until date, the month-start shots, the letter
 * counts). No property set: no season tour, the default 1888 playthrough runs as before.
 */
final class SeasonTourPlan {

    static final String PREFIX = "futtoboru.playthrough.";
    static final String START_SEASON = PREFIX + "startSeason";
    static final String CLUB = PREFIX + "club";
    static final String UNTIL = PREFIX + "until";
    static final String REPORT_DIR = PREFIX + "reportDir";
    static final String DEFAULT_REPORT_DIR = "futtoboru-desktop/target/playthrough";

    /** the season card's data id ("1893"), null: the first card (the default season) */
    final String startSeason;
    /** the club's data id ("lomas-athletic"), null: no club picked */
    final String club;
    /** the day the tour stops on (inclusive), null: it stops after the start shots */
    final LocalDate until;
    final String reportDir;

    SeasonTourPlan(String startSeason, String club, LocalDate until, String reportDir) {
        this.startSeason = startSeason;
        this.club = club;
        this.until = until;
        this.reportDir = reportDir;
    }

    /** the plan of {@code props}; null when none of the season tour's properties is set */
    static SeasonTourPlan from(Properties props) {
        String season = blankToNull(props.getProperty(START_SEASON));
        String club = blankToNull(props.getProperty(CLUB));
        String until = blankToNull(props.getProperty(UNTIL));
        if (season == null && club == null && until == null) {
            return null;
        }
        String dir = blankToNull(props.getProperty(REPORT_DIR));
        return new SeasonTourPlan(season, club, parseUntil(until), dir != null ? dir : DEFAULT_REPORT_DIR);
    }

    /** an ISO day (1894-01-05); null for null or blank; a bad value fails at once with the property's name */
    static LocalDate parseUntil(String value) {
        String v = blankToNull(value);
        if (v == null) {
            return null;
        }
        try {
            return LocalDate.parse(v);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(UNTIL + "=" + value + " is not a day like 1894-01-05", e);
        }
    }

    /** true once {@code today} is the until day or later (no until: reached at once) */
    static boolean reached(LocalDate today, LocalDate until) {
        return until == null || !today.isBefore(until);
    }

    /** true when {@code today} is in another month than the last shots ({@code lastShots} null: never shot) */
    static boolean newMonth(LocalDate lastShots, LocalDate today) {
        return lastShots == null || !YearMonth.from(lastShots).equals(YearMonth.from(today));
    }

    /** a shot's file name: {@code 003-1893-05-home.png} */
    static String shotFile(int number, String label, String screen) {
        return String.format("%03d-%s-%s.png", number, label, screen.toLowerCase(java.util.Locale.ROOT).replace('_', '-'));
    }

    /** adds one letter of {@code type} (null: "untyped") to the sorted counts */
    static void count(Map<String, Integer> counts, String type) {
        counts.merge(type == null || type.isBlank() ? "untyped" : type, 1, Integer::sum);
    }

    /** "A=2, B=1" in name order, "none" when empty */
    static String counts(Map<String, Integer> counts) {
        if (counts.isEmpty()) {
            return "none";
        }
        StringBuilder out = new StringBuilder();
        for (Map.Entry<String, Integer> e : new TreeMap<>(counts).entrySet()) {
            if (out.length() > 0) {
                out.append(", ");
            }
            out.append(e.getKey()).append('=').append(e.getValue());
        }
        return out.toString();
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
