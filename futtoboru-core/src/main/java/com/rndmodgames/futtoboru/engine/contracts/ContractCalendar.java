package com.rndmodgames.futtoboru.engine.contracts;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.MonthDay;

/**
 * G-04: the dates of a one-season engagement (docs/data/history/RECRUITMENT_1888-1900.md 4.1-4.2, decision D28 Q8).
 * An engagement for season {@code S} (1888 = 1888-89) ends on 30 April of {@code S + 1}; the next one starts on
 * 1 May. The weeks from May to August are the close season, paid only to men with summer pay; September to April is
 * the playing season, paid at the weekly wage. The retained list opens two weeks before the season end.
 *
 * Retain and transfer (a club keeps a man's registration after his engagement ends) starts in 1893-94: before it a
 * man not re-engaged is free to join anyone ({@link #RETAIN_AND_TRANSFER_FROM}, sourced in the same note, section 3).
 *
 * <p>ARG-PLAY-1 (D43, docs/design/ARGENTINA_PLAYABLE.md): a career whose start season is a calendar-year season
 * (Argentina 1893) runs its engagements on the calendar year: season {@code S} (1893) ends on 31 December {@code S},
 * the next starts on 1 January, the retained list opens on 17 December, and the close season is the months outside
 * the country's league (September to March for Argentina 1893). {@code DatabaseLoader} picks the year for every
 * database it builds ({@link #useCalendarYear}, else {@link #useEngland}); without one it is England's, so an
 * England career is unchanged.
 */
public final class ContractCalendar {

    /** D28 Q8: the season's engagements end on 30 April */
    public static final MonthDay SEASON_END = MonthDay.of(Month.APRIL, 30);
    /** The close season: May to August (summer pay) */
    public static final Month CLOSE_SEASON_FROM = Month.MAY;
    public static final Month CLOSE_SEASON_TO = Month.AUGUST;
    /** Days before the season end the retained list opens (16 April) */
    public static final int RETAINED_LIST_DAYS = 14;
    /** Playing-season and close-season weeks of an engagement (35 + 17 = 52) */
    public static final int SEASON_WEEKS = 35;
    public static final int SUMMER_WEEKS = 17;
    /** The first season of retain and transfer; not modelled yet (no season after 1888-89 has data) */
    public static final int RETAIN_AND_TRANSFER_FROM = 1893;

    /** ARG-PLAY-1: a calendar-year engagement ends on 31 December */
    public static final MonthDay CALENDAR_YEAR_END = MonthDay.of(Month.DECEMBER, 31);

    /**
     * ARG-PLAY-1: the calendar year in use, or null for England's (May to April). The months of a calendar-year
     * league: the close season is every month outside {@code leagueFrom}..{@code leagueTo}.
     */
    private record CalendarYear(String country, Month leagueFrom, Month leagueTo) {
    }

    private static volatile CalendarYear calendarYear;

    private ContractCalendar() {
    }

    /** ARG-PLAY-1: engagements on England's year (1 May to 30 April); the default */
    public static void useEngland() {
        calendarYear = null;
    }

    /**
     * ARG-PLAY-1: engagements on the calendar year (1 January to 31 December), the league played from
     * {@code leagueFrom} to {@code leagueTo} (the close season is every other month).
     */
    public static void useCalendarYear(Month leagueFrom, Month leagueTo) {
        useCalendarYear(null, leagueFrom, leagueTo);
    }

    /**
     * ARG-PLAY-2b: the same for the start season's country (data id): the season calendar a question without a
     * country follows ({@code SeasonCalendar.startYearOf}, {@code Climate}).
     */
    public static void useCalendarYear(String country, Month leagueFrom, Month leagueTo) {
        calendarYear = new CalendarYear(country, leagueFrom, leagueTo);
    }

    /**
     * ARG-PLAY-2b: the country (data id) whose season calendar the career runs on, null on England's year (and on a
     * calendar year set without one)
     */
    public static String country() {
        CalendarYear y = calendarYear;
        return y != null ? y.country() : null;
    }

    /** ARG-PLAY-2: the first month of the league (September on England's year; the league's first month) */
    static Month leagueFrom() {
        CalendarYear y = calendarYear;
        return y != null ? y.leagueFrom() : CLOSE_SEASON_TO.plus(1);
    }

    /** ARG-PLAY-2: the last month of the league (April on England's year; the league's last month) */
    static Month leagueTo() {
        CalendarYear y = calendarYear;
        return y != null ? y.leagueTo() : CLOSE_SEASON_FROM.minus(1);
    }

    /** ARG-PLAY-1: true when engagements run on the calendar year */
    public static boolean isCalendarYear() {
        return calendarYear != null;
    }

    /** @return the last day of the engagements of season {@code season} (30 April of the next year; 31 December) */
    private static LocalDate lastDay(int season) {
        return calendarYear != null ? CALENDAR_YEAR_END.atYear(season) : SEASON_END.atYear(season + 1);
    }

    /** @return the last moment of the engagements of season {@code season} (30 April of the next year, 23:59:59) */
    public static LocalDateTime seasonEnd(int season) {
        return lastDay(season).atTime(23, 59, 59);
    }

    /** @return the first day of the next season's engagements (1 May of the next year, 00:00) */
    public static LocalDateTime nextSeasonStart(int season) {
        return lastDay(season).plusDays(1).atStartOfDay();
    }

    /** @return the day the retained list of season {@code season} opens (16 April of the next year) */
    public static LocalDate retainedListOpens(int season) {
        return lastDay(season).minusDays(RETAINED_LIST_DAYS);
    }

    /** @return the season whose engagements are running on {@code day}: 1 May 1888 - 30 April 1889 = 1888 */
    public static int seasonOf(LocalDate day) {
        if (calendarYear != null) {
            return day.getYear();
        }
        return day.isAfter(SEASON_END.atYear(day.getYear())) ? day.getYear() : day.getYear() - 1;
    }

    /** @return true from May to August, when only men with summer pay are paid (calendar year: outside the league) */
    public static boolean isCloseSeason(LocalDate day) {
        int m = day.getMonthValue();
        CalendarYear y = calendarYear;
        if (y != null) {
            int from = y.leagueFrom().getValue();
            int to = y.leagueTo().getValue();
            boolean league = from <= to ? m >= from && m <= to : m >= from || m <= to;
            return !league;
        }
        return m >= CLOSE_SEASON_FROM.getValue() && m <= CLOSE_SEASON_TO.getValue();
    }

    /** "1889-90" for 1889; "1893" on the calendar year */
    public static String seasonName(int season) {
        if (calendarYear != null) {
            return String.valueOf(season);
        }
        return season + "-" + String.format(java.util.Locale.ROOT, "%02d", (season + 1) % 100);
    }
}
