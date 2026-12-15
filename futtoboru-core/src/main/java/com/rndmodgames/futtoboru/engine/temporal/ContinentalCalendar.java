package com.rndmodgames.futtoboru.engine.temporal;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.MonthDay;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.ContinentalCompetitions;
import com.rndmodgames.futtoboru.system.data.ContinentalSeasonKeys;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * CONT-08 (CONTINENTAL_CUPS 4): the continental cups' reserved weeks against the domestic calendar.
 *
 * <ul>
 * <li>Each continental competition file carries round windows ({@code calendar.rounds}, placeholder dates, D30): one
 * month-day per leg, read as the week holding the first tie weekday (Wednesday) on or after it in the edition's season
 * (a split edition 1965-66 has July to December in 1965 and January to June in 1966; a calendar edition 1966 has every
 * month in 1966).</li>
 * <li>For an entrant club only, a reserved week is midweek-busy (Monday to Friday): the domestic fixture generator
 * moves an entrant's midweek league game out of it ({@link #avoid}); weekend games are never moved.</li>
 * <li>A clash (a domestic game dated on a continental tie's day, a replay or a postponed match) is re-fixed: the
 * continental tie keeps its date and the domestic game moves ({@link #refixClashes}), stamped as postponed.</li>
 * </ul>
 *
 * A save without a continental competition with entrants (every 1888 career) has no reservations: nothing changes.
 */
public final class ContinentalCalendar {

    /** Why a domestic game was moved for a continental tie ({@link Match#getPostponedWhy()}). */
    public static final String WHY = "continental";

    /** How many weeks either side of its date a moved game may go before it falls after the season. */
    static final int SEARCH_WEEKS = 26;

    private ContinentalCalendar() {
    }

    /** The tie day of each leg of each round of an edition starting in {@code startYear}, round order kept. */
    public static Map<String, List<LocalDate>> roundDays(ContinentalCompetitions.Competition c, int startYear) {
        Map<String, List<LocalDate>> out = new LinkedHashMap<>();
        if (c == null || c.calendar() == null) {
            return out;
        }
        DayOfWeek weekday = c.calendar().weekday();
        for (ContinentalCompetitions.RoundWeeks r : c.calendar().rounds()) {
            List<LocalDate> days = new ArrayList<>();
            for (MonthDay md : r.weeks()) {
                days.add(tieDay(md, startYear, c.seasonKey(), weekday));
            }
            out.put(r.round(), Collections.unmodifiableList(days));
        }
        return out;
    }

    /** Every tie day of an edition starting in {@code startYear}, in date order. */
    public static List<LocalDate> tieDays(ContinentalCompetitions.Competition c, int startYear) {
        Set<LocalDate> all = new TreeSet<>();
        for (List<LocalDate> days : roundDays(c, startYear).values()) {
            all.addAll(days);
        }
        return new ArrayList<>(all);
    }

    /** The tie day of one leg: the first {@code weekday} on or after the month-day in the edition's season. */
    static LocalDate tieDay(MonthDay md, int startYear, ContinentalSeasonKeys.Kind kind, DayOfWeek weekday) {
        int year = kind == ContinentalSeasonKeys.Kind.CALENDAR || md.getMonth().compareTo(Month.JULY) >= 0 ? startYear
                : startYear + 1;
        return md.atYear(year).with(TemporalAdjusters.nextOrSame(weekday));
    }

    /** The start year of an edition that starts on {@code start} (a split edition starts in its first year's autumn). */
    static int startYearOf(LocalDate start, ContinentalSeasonKeys.Kind kind) {
        if (kind == ContinentalSeasonKeys.Kind.CALENDAR) {
            return start.getYear();
        }
        return start.getMonth().compareTo(Month.JULY) >= 0 ? start.getYear() : start.getYear() - 1;
    }

    /** The Monday of the week holding {@code day}. */
    static LocalDate weekOf(LocalDate day) {
        return day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    /** Monday to Friday: the days a reserved week keeps clear (a weekend league game is never moved). */
    static boolean midweek(LocalDate day) {
        DayOfWeek w = day.getDayOfWeek();
        return w != DayOfWeek.SATURDAY && w != DayOfWeek.SUNDAY;
    }

    /** Which clubs have which weeks reserved for a continental tie. */
    public static final class Reservations {

        public static final Reservations NONE = new Reservations(Map.of());

        private final Map<Long, Set<LocalDate>> weeksByClub;

        private Reservations(Map<Long, Set<LocalDate>> weeksByClub) {
            this.weeksByClub = weeksByClub;
        }

        /** Reservations from scratch: add entrants with {@link #reserve}. */
        public static Reservations create() {
            return new Reservations(new HashMap<>());
        }

        /** Reserves the weeks of {@code tieDays} for {@code club} (an entrant); returns this. */
        public Reservations reserve(Long club, Collection<LocalDate> tieDays) {
            if (club != null && tieDays != null) {
                Set<LocalDate> weeks = weeksByClub.computeIfAbsent(club, k -> new TreeSet<>());
                for (LocalDate d : tieDays) {
                    weeks.add(weekOf(d));
                }
            }
            return this;
        }

        public boolean isEmpty() {
            return weeksByClub.isEmpty();
        }

        /** True when the club is an entrant with a reserved week holding {@code day}, whatever the weekday. */
        public boolean reservedWeek(Long club, LocalDate day) {
            Set<LocalDate> weeks = club == null || day == null ? null : weeksByClub.get(club);
            return weeks != null && weeks.contains(weekOf(day));
        }

        /** True when {@code day} is a midweek day of one of the club's reserved weeks. */
        public boolean midweekBusy(Long club, LocalDate day) {
            return day != null && midweek(day) && reservedWeek(club, day);
        }

        /** True when a dated domestic game puts either club on a midweek day of its reserved week. */
        public boolean clashes(Match m) {
            if (m == null || m.getMatchDateTime() == null || m.isContinental()) {
                return false;
            }
            LocalDate d = m.getMatchDateTime().toLocalDate();
            return midweekBusy(m.getHomeClubId(), d) || midweekBusy(m.getAwayClubId(), d);
        }
    }

    /** The reservations of a save: the entrants of its continental competitions' editions, data from the database. */
    public static Reservations reservations(SaveGame game) {
        if (!hasEntrants(game)) {
            return Reservations.NONE; // no continental edition with entrants (1888): never touch the database
        }
        DatabaseLoader db = DatabaseLoader.getInstance();
        GameData data = db != null ? db.getGameData() : null;
        return reservations(game, data != null ? data.continental() : null);
    }

    /** The reservations of a save's continental editions with entrants, round windows from {@code data}. */
    public static Reservations reservations(SaveGame game, ContinentalCompetitions data) {
        if (data == null || !hasEntrants(game)) {
            return Reservations.NONE;
        }
        Reservations r = Reservations.create();
        for (Competition comp : continentalCompetitions(game)) {
            ContinentalCompetitions.Competition c = data.get(comp.getDataId());
            if (c == null || c.calendar() == null) {
                continue;
            }
            for (CompetitionEdition e : comp.getEditions()) {
                if (e == null || e.getStartDate() == null || e.getParticipantClubsIds() == null) {
                    continue;
                }
                List<LocalDate> days = tieDays(c, startYearOf(e.getStartDate().toLocalDate(), c.seasonKey()));
                for (Long club : e.getParticipantClubsIds()) {
                    r.reserve(club, days);
                }
            }
        }
        return r;
    }

    private static boolean hasEntrants(SaveGame game) {
        for (Competition comp : continentalCompetitions(game)) {
            for (CompetitionEdition e : comp.getEditions()) {
                if (e != null && e.getParticipantClubsIds() != null && !e.getParticipantClubsIds().isEmpty()) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The save's continental competitions (cups and leagues lists), with a data id and editions. */
    static List<Competition> continentalCompetitions(SaveGame game) {
        List<Competition> out = new ArrayList<>();
        if (game == null) {
            return out;
        }
        for (List<Competition> list : java.util.Arrays.asList(game.getAllCups(), game.getAllLeagues())) {
            for (Competition c : list != null ? list : List.<Competition>of()) {
                if (c != null && c.isContinental() && c.getDataId() != null && c.getEditions() != null) {
                    out.add(c);
                }
            }
        }
        return out;
    }

    /** The continental competition of the save with id {@code competitionId}, or null. */
    public static Competition competitionOf(SaveGame game, Long competitionId) {
        if (competitionId == null || game == null) {
            return null;
        }
        for (List<Competition> list : java.util.Arrays.asList(game.getAllCups(), game.getAllLeagues())) {
            for (Competition c : list != null ? list : List.<Competition>of()) {
                if (c != null && competitionId.equals(c.getId())) {
                    return c.isContinental() ? c : null;
                }
            }
        }
        return null;
    }

    /**
     * The domestic generator's pass: every fixture that puts an entrant on a midweek day of a reserved week moves to
     * the nearest same-weekday date (forward first) inside the league's season where neither club is reserved or
     * already playing; the fixtures must already sit in the clubs' match lists. Returns how many moved.
     */
    public static int avoid(SaveGame game, List<Match> fixtures, Reservations r, String country) {
        if (r == null || r.isEmpty() || fixtures == null) {
            return 0;
        }
        int moved = 0;
        for (Match m : fixtures) {
            if (r.clashes(m)) {
                LocalDateTime from = m.getMatchDateTime();
                LocalDate day = freeDay(game, m, r, country);
                m.setMatchDateTime(day.atTime(from.toLocalTime()));
                m.setProposeDateTime(m.getMatchDateTime());
                moved++;
                Log.info(Log.ENGINE_SCHEDULING, "ContinentalCalendar", "Match " + m.getId() + " moved from "
                        + from.toLocalDate() + " to " + day + " (a continental week)");
            }
        }
        return moved;
    }

    /**
     * The clash re-fix path (CONTINENTAL_CUPS 4): the continental tie keeps its date; each unplayed domestic game of
     * either club on the same day (a replay or a postponed match) is re-fixed on a free day outside the clubs' reserved
     * midweeks, stamped as postponed for {@link #WHY}. The tie must already sit in the clubs' match lists. Returns the
     * moved games.
     */
    public static List<Match> refixClashes(SaveGame game, Match tie, Reservations r) {
        List<Match> moved = new ArrayList<>();
        if (game == null || tie == null || tie.getMatchDateTime() == null) {
            return moved;
        }
        LocalDate day = tie.getMatchDateTime().toLocalDate();
        Reservations res = r != null ? r : Reservations.NONE;
        for (Long clubId : new Long[] { tie.getHomeClubId(), tie.getAwayClubId() }) {
            com.rndmodgames.futtoboru.data.Club club = game.getClubById(clubId);
            if (club == null || club.getScheduledMatches() == null) {
                continue;
            }
            for (Match m : new ArrayList<>(club.getScheduledMatches())) {
                if (m == null || m == tie || moved.contains(m) || m.isContinental()
                        || Boolean.TRUE.equals(m.getIsPlayed()) || m.getMatchDateTime() == null
                        || !m.getMatchDateTime().toLocalDate().equals(day)) {
                    continue;
                }
                if (sourcedCupDay(game, m)) {
                    // CUP65-07: a sourced cup date wins; the continental tie (placeholder day, D30) moves instead
                    LocalDate step = day.plusWeeks(1);
                    while (!SeasonCalendar.isFree(game, tie.getHomeClubId(), step)
                            || !SeasonCalendar.isFree(game, tie.getAwayClubId(), step)) {
                        step = step.plusWeeks(1);
                    }
                    tie.setMatchDateTime(step.atTime(tie.getMatchDateTime().toLocalTime()));
                    Log.info(Log.ENGINE_SCHEDULING, "ContinentalCalendar", "Continental tie " + tie.getId()
                            + " moved from " + day + " to " + step + ": a sourced cup date (match " + m.getId() + ")");
                    return moved;
                }
                LocalDateTime from = m.getMatchDateTime();
                LocalDate to = freeDay(game, m, res, null);
                if (m.getPostponedFrom() == null) {
                    m.setPostponedFrom(from);
                }
                m.setPostponements((m.getPostponements() != null ? m.getPostponements() : 0) + 1);
                m.setPostponedWhy(WHY);
                m.setMatchDateTime(to.atTime(from.toLocalTime()));
                if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH) {
                    Postponements.stretchSeason(game, m, from, m.getMatchDateTime());
                }
                moved.add(m);
                Log.info(Log.ENGINE_SCHEDULING, "ContinentalCalendar", "Match " + m.getId() + " re-fixed from "
                        + from.toLocalDate() + " to " + to + ": a continental tie that day (match " + tie.getId() + ")");
            }
        }
        return moved;
    }

    /** CUP65-07: a domestic cup match on a day its cup's calendar data names (a sourced date) */
    static boolean sourcedCupDay(SaveGame game, Match m) {
        if (m == null || m.getMatchType() == null || m.getMatchType() != Match.CUP_MATCH || m.isContinental()
                || m.getMatchDateTime() == null) {
            return false;
        }
        LocalDate d = m.getMatchDateTime().toLocalDate();
        return com.rndmodgames.futtoboru.engine.cup.NationalCups.calendarOfMatch(game, m, d).cupDays().contains(d);
    }

    /**
     * The nearest day of the match's weekday, a week at a time (forward before backward at each distance), inside
     * the season's league window and never on a blocked league date, on which neither club has a reserved midweek
     * or another match; else the first such day after the window. FIX-ROLL-TABLE (D31): the window is the season the
     * match is played in (an April game belongs to the season it closes, not the one prepared from 1 April), and a
     * re-fix never goes back to a day already past.
     */
    static LocalDate freeDay(SaveGame game, Match m, Reservations r, String country) {
        LocalDate day = m.getMatchDateTime().toLocalDate();
        String calendarCountry = country != null ? country : SeasonCalendar.activeCountry();
        int season = country != null ? SeasonCalendar.playedSeasonOf(day, country) : SeasonCalendar.playedSeasonOf(day);
        SeasonCalendar cal = SeasonCalendar.forSeason(season, calendarCountry);
        LocalDate today = game != null && game.getGameDate() != null ? game.getGameDate().toLocalDate() : null;
        LocalDate opening = cal.leagueOpening();
        if (today != null && !today.isBefore(opening)) {
            opening = today.plusDays(1);
        }
        LocalDate closing = cal.leagueClosing();
        Set<LocalDate> blocked = cal.leagueBlockedDates();
        for (int w = 1; w <= SEARCH_WEEKS; w++) {
            for (int sign : new int[] { 1, -1 }) {
                LocalDate d = day.plusWeeks((long) sign * w);
                if (!d.isBefore(opening) && !d.isAfter(closing) && !blocked.contains(d) && open(game, m, r, d)) {
                    return d;
                }
            }
        }
        LocalDate d = closing.isBefore(day) ? day.plusWeeks(1) : closing.plusDays(1);
        if (today != null && !d.isAfter(today)) {
            d = today.plusDays(1);
        }
        while (!open(game, m, r, d)) {
            d = d.plusDays(1);
        }
        return d;
    }

    private static boolean open(SaveGame game, Match m, Reservations r, LocalDate d) {
        return !r.midweekBusy(m.getHomeClubId(), d) && !r.midweekBusy(m.getAwayClubId(), d)
                && SeasonCalendar.isFree(game, m.getHomeClubId(), d) && SeasonCalendar.isFree(game, m.getAwayClubId(), d);
    }
}
