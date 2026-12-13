package com.rndmodgames.futtoboru.system.newgame;

import java.time.LocalDateTime;
import java.time.Month;

import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;

/**
 * START-AUG (D57 Q-G6): when a new career begins, chosen at New Career. Not a lever: a start choice.
 * <ul>
 * <li>{@link #APRIL} (default): the season's own start date (1 April 1888), the whole close season at the desk;</li>
 * <li>{@link #AUGUST}: 1 August of the season's year; the committee runs the club until then as it runs every AI club
 * ({@link AugustStart}) and one letter says what it did and why.</li>
 * </ul>
 */
public enum StartDate {

    /** POL-14: the first League day of the season (a season whose season.json says startAt "opening") */
    OPENING("opening"),
    APRIL("april"),
    AUGUST("august");

    /** the start of a new career (D57 Q-G6) */
    public static final StartDate DEFAULT = APRIL;

    /** the key of the choice in {@code SaveGame#getWorld()} */
    public static final String WORLD_KEY = "startDate";

    private final String id;

    StartDate(String id) {
        this.id = id;
    }

    /** the stable id kept in the save */
    public String id() {
        return id;
    }

    /** the language key naming the choice */
    public String labelKey() {
        return "newcareer_start_" + id;
    }

    /** the language key of its one-line "why" */
    public String whyKey() {
        return "newcareer_start_" + id + "_why";
    }

    /**
     * The day the player takes the desk for a season starting on {@code seasonStart}: the season's start itself for
     * April; for August the 1st of August of the season's year at the same hour (never before the season's start).
     */
    public LocalDateTime deskDay(LocalDateTime seasonStart) {
        if (this == APRIL || this == OPENING || seasonStart == null) {
            return seasonStart;
        }
        // ARG-PLAY-2: the pre-season month (August; the month before the league on the calendar year, March 1893)
        LocalDateTime august = SeasonWindow.preseasonStart(SeasonWindow.yearOf(seasonStart, Month.APRIL))
                .atTime(seasonStart.getHour(), seasonStart.getMinute());
        return august.isAfter(seasonStart) ? august : seasonStart;
    }

    /**
     * POL-14: the opening day of the season for a career in {@code country} (the first League Saturday: 21 Aug 1965),
     * at the season start's hour; never before the season's start.
     */
    public static LocalDateTime openingDay(LocalDateTime seasonStart, String country) {
        if (seasonStart == null) {
            return null;
        }
        LocalDateTime day = com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar
                .forDate(seasonStart.toLocalDate(), country).leagueOpening()
                .atTime(seasonStart.getHour(), seasonStart.getMinute());
        return day.isAfter(seasonStart) ? day : seasonStart;
    }

    /** ARG67R-09: the choice's one-line "why" with the day it runs to, from the season's start data ("From 3 Mar 1967: ...") */
    public String why(LocalDateTime seasonStart, String country) {
        LocalDateTime day = seasonStart == null ? null : target(seasonStart, country);
        return com.rndmodgames.localization.LanguageModLoader.format(whyKey(),
                day == null ? "" : com.rndmodgames.localization.GameFormat.mediumDate(day.toLocalDate()));
    }

    /** FIX-START-REENTRY: the day the start runs the club up to (opening day or the pre-season month), from the calendar data */
    public LocalDateTime target(LocalDateTime seasonStart, String country) {
        return this == OPENING ? openingDay(seasonStart, country) : deskDay(seasonStart);
    }

    /** POL-14: true when the season's data makes the opening day the default start (startAt "opening") */
    public static boolean opensAtOpening(com.rndmodgames.futtoboru.system.data.DataRecord season) {
        return season != null && season.has("startAt") && "opening".equals(season.str("startAt"));
    }
}
