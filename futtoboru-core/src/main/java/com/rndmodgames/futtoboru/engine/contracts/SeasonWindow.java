package com.rndmodgames.futtoboru.engine.contracts;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;

/**
 * ARG-PLAY-2 (D43, docs/design/ARGENTINA_PLAYABLE.md): the one source of the engine's season windows. Each system
 * that counts "this season" from a month (the stats since 1 August, the tuning keys from 1 July, the league months
 * from September, the close season from May, the review the day after the season ends) asks here instead of writing
 * the English month itself. On England's year every answer is exactly the old English expression, so an England
 * career is unchanged; on the calendar year ({@link ContractCalendar#isCalendarYear}, an Argentine 1893 start) the
 * season is the year: it starts on 1 January, its league months are the country's league ({@code leagueFrom} to
 * {@code leagueTo}), its close season the other months, and it turns on 1 January.
 *
 * <p>{@code SeasonWindowGuardTest} fails when new code writes an English month window outside this class,
 * {@link ContractCalendar} and the data calendars ({@code engine/temporal}).
 */
public final class SeasonWindow {

    private SeasonWindow() {
    }

    private static boolean calendarYear() {
        return ContractCalendar.isCalendarYear();
    }

    /**
     * @return the season (its first year) {@code day} counts in, England's season turning on the 1st of
     *         {@code englandTurn} (July: the tuning keys; August: the football year); on the calendar year the year
     */
    public static int yearOf(LocalDate day, Month englandTurn) {
        if (calendarYear()) {
            return day.getYear();
        }
        return day.getMonthValue() >= englandTurn.getValue() ? day.getYear() : day.getYear() - 1;
    }

    public static int yearOf(LocalDateTime when, Month englandTurn) {
        return yearOf(when.toLocalDate(), englandTurn);
    }

    /** @return the first day of season {@code season}: 1 {@code englandTurn} of that year; 1 January */
    public static LocalDate startOfSeason(int season, Month englandTurn) {
        return calendarYear() ? LocalDate.of(season, Month.JANUARY, 1) : LocalDate.of(season, englandTurn, 1);
    }

    /** @return the last day of season {@code season} (30 June of the next year from July; 31 December) */
    public static LocalDate endOfSeason(int season, Month englandTurn) {
        return startOfSeason(season + 1, englandTurn).minusDays(1);
    }

    /** @return the first day of the season {@code day} counts in (1 August 1888 for 3 March 1889 from August) */
    public static LocalDate startOf(LocalDate day, Month englandTurn) {
        return startOfSeason(yearOf(day, englandTurn), englandTurn);
    }

    /** @return the season's label of the day ("1888-89"; "1893" on the calendar year) */
    public static String label(LocalDate day, Month englandTurn) {
        int year = yearOf(day, englandTurn);
        return calendarYear() ? String.valueOf(year) : year + "-" + String.format(java.util.Locale.ROOT, "%02d",
                (year + 1) % 100);
    }

    // ------------------------------------------------------------------------------------------- league months

    /** @return the first month of the league (September; the country's league's first month) */
    public static Month leagueFromMonth() {
        return ContractCalendar.leagueFrom();
    }

    /** @return the first day of the league months of season {@code season}: 1 September; 1 April 1893 */
    public static LocalDate leagueMonthsStart(int season) {
        return LocalDate.of(season, leagueFromMonth(), 1);
    }

    /** @return the first day of the league months of the season {@code day} counts in (from September) */
    public static LocalDate leagueMonthsStart(LocalDate day) {
        return leagueMonthsStart(yearOf(day, Month.SEPTEMBER));
    }

    /**
     * @return the last day of the league months of the football year (from August) {@code day} falls in: 30 April
     *         of the next year; the last day of the league's last month on the calendar year
     */
    public static LocalDate leagueMonthsEnd(LocalDate day) {
        if (calendarYear()) {
            return LocalDate.of(day.getYear(), ContractCalendar.leagueTo(), 1).plusMonths(1).minusDays(1);
        }
        return LocalDate.of(yearOf(day, Month.AUGUST) + 1, Month.APRIL, 30);
    }

    /** @return true in the playing season: September to April; the league months (not {@link #isCloseSeason}) */
    public static boolean inPlayingSeason(LocalDate day) {
        return !ContractCalendar.isCloseSeason(day);
    }

    /** @return true in the close season: May to August; the months outside the league */
    public static boolean isCloseSeason(LocalDate day) {
        return ContractCalendar.isCloseSeason(day);
    }

    /** @return true in the first month of the league months (September; April for Argentina 1893) */
    public static boolean isFirstLeagueMonth(LocalDate day) {
        return day.getMonth() == leagueFromMonth();
    }

    // ------------------------------------------------------------------------------------------- close season

    /** @return the first day of the close season in the year {@code year}: 1 May; the month after the league */
    public static LocalDate closeSeasonStart(int year) {
        return LocalDate.of(year, ContractCalendar.leagueTo(), 1).plusMonths(1);
    }

    /** @return the first day of the latest close season on or before {@code day} */
    public static LocalDate lastCloseSeasonStart(LocalDate day) {
        LocalDate start = closeSeasonStart(day.getYear());
        return start.isAfter(day) ? closeSeasonStart(day.getYear() - 1) : start;
    }

    /** @return the first day of the pre-season month of season {@code season}: 1 August; the month before the league */
    public static LocalDate preseasonStart(int season) {
        return leagueMonthsStart(season).minusMonths(1);
    }

    /**
     * @return the first day a League season still running when the season year turns is no longer waited for:
     *         1 July of {@code year}; the month before the pre-season month on the calendar year
     */
    public static LocalDate leagueWaitEnds(int year) {
        return preseasonStart(year).minusMonths(1);
    }

    /** @return true on the day the engagements' season turns (1 May; 1 January): the day after the season ends */
    public static boolean isTurnDay(LocalDate day) {
        return ContractCalendar.nextSeasonStart(ContractCalendar.seasonOf(day) - 1).toLocalDate().equals(day);
    }

    /** @return true in the month the engagements' season turns in (May; January): the not-retained lists */
    public static boolean isTurnMonth(LocalDate day) {
        return ContractCalendar.nextSeasonStart(ContractCalendar.seasonOf(day) - 1).getMonth() == day.getMonth();
    }
}
