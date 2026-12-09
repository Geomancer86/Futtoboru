package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CompetitionKind;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.schedule.FixtureTags;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.ContinentalCompetitions;

/**
 * CONT-08 (CONTINENTAL_CUPS 4): continental round windows reserve midweeks for entrants; the domestic generator avoids
 * them; a domestic game dated on a tie's day is re-fixed; the scheduler stamps continental ties; the tag falls back to
 * the competition's kind; a calendar-year Argentine league keeps Boca's and River's Libertadores weeks clear.
 */
class ContinentalCalendarTests {

    private static final Long BOCA = 1L;
    private static final Long RIVER = 2L;

    private Map<Integer, CalendarRules> before;
    private Map<String, Map<Integer, CalendarRules>> beforeCountries;
    private ContinentalCompetitions data;

    @BeforeEach
    void setUp() throws Exception {
        before = CalendarRules.installed();
        beforeCountries = CalendarRules.installedCountries();
        data = ContinentalCompetitions.parse(List.of(resource("/gamedata/core/continental/european-cup.json"),
                resource("/gamedata/core/continental/cup-winners-cup.json"),
                resource("/gamedata/core/continental/copa-libertadores.json")));
    }

    @AfterEach
    void restore() {
        CalendarRules.install(before, beforeCountries);
    }

    private String resource(String path) throws Exception {
        try (InputStream in = getClass().getResourceAsStream(path)) {
            assertNotNull(in, path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void roundWindowsComeFromTheCompetitionFileInTheEditionsSeason() {
        ContinentalCompetitions.Competition ec = data.get("european-cup");
        assertNotNull(ec.calendar(), "european-cup.json carries round windows");
        assertEquals("placeholder", ec.calendar().confidence(), "D30: placeholder dates");
        Map<String, List<LocalDate>> rounds = ContinentalCalendar.roundDays(ec, 1965);
        assertEquals(List.of("preliminary", "first", "quarter-final", "semi-final", "final"), List.copyOf(rounds.keySet()));
        assertEquals(LocalDate.of(1965, 9, 8), rounds.get("preliminary").get(0), "autumn legs in the first year");
        assertEquals(LocalDate.of(1966, 5, 11), rounds.get("final").get(0), "spring legs in the second year");
        for (LocalDate d : ContinentalCalendar.tieDays(ec, 1965)) {
            assertEquals(DayOfWeek.WEDNESDAY, d.getDayOfWeek(), d.toString());
        }
        ContinentalCompetitions.Competition lib = data.get("copa-libertadores");
        for (LocalDate d : ContinentalCalendar.tieDays(lib, 1966)) {
            assertEquals(1966, d.getYear(), "a calendar-year edition has every leg in its year: " + d);
            assertEquals(DayOfWeek.WEDNESDAY, d.getDayOfWeek());
        }
        assertEquals(10, ContinentalCalendar.roundDays(lib, 1966).get("group").size()); // CONT-16a: a group of six
    }

    @Test
    void aReservedWeekIsMidweekBusyForEntrantsOnly() {
        ContinentalCalendar.Reservations r = ContinentalCalendar.Reservations.create()
                .reserve(BOCA, List.of(LocalDate.of(1966, 2, 9)));
        assertTrue(r.midweekBusy(BOCA, LocalDate.of(1966, 2, 7)), "Monday of the tie's week");
        assertTrue(r.midweekBusy(BOCA, LocalDate.of(1966, 2, 11)), "Friday of the tie's week");
        assertFalse(r.midweekBusy(BOCA, LocalDate.of(1966, 2, 12)), "Saturday is never reserved");
        assertFalse(r.midweekBusy(BOCA, LocalDate.of(1966, 2, 13)), "Sunday is never reserved");
        assertFalse(r.midweekBusy(BOCA, LocalDate.of(1966, 2, 16)), "the week after is free");
        assertFalse(r.midweekBusy(RIVER, LocalDate.of(1966, 2, 9)), "a club not entered is never reserved");
    }

    @Test
    void aSaveWithoutContinentalEntrantsHasNoReservations() {
        SaveGame game = new SaveGame();
        game.setAllClubs(new ArrayList<>());
        assertTrue(ContinentalCalendar.reservations(game).isEmpty(), "an 1888 save: nothing reserved, no data read");
        Competition faCup = new Competition();
        faCup.setId(10L);
        faCup.setDataId("fa-cup");
        game.setAllCups(new ArrayList<>(List.of(faCup)));
        assertTrue(ContinentalCalendar.reservations(game, data).isEmpty(), "a domestic cup reserves nothing");
    }

    @Test
    void theDomesticGeneratorMovesAnEntrantsMidweekGamesOutOfReservedWeeks() {
        SaveGame game = game(24);
        enter(game, "european-cup", LocalDate.of(1965, 9, 1), List.of(BOCA));
        League league = league(game, null);
        List<Match> fixtures = new LeagueFixtureGenerator(game).withContinental(data).generateLeagueFixtures(league,
                LocalDateTime.of(1965, 8, 1, 0, 0), LocalDateTime.of(1966, 5, 1, 0, 0));
        assertEquals(24 * 23, fixtures.size(), "every fixture kept");
        ContinentalCalendar.Reservations r = ContinentalCalendar.reservations(game, data);
        int othersInReservedMidweeks = 0;
        for (Match m : fixtures) {
            LocalDate d = m.getMatchDateTime().toLocalDate();
            assertFalse(r.clashes(m), "the entrant has no midweek game in a reserved week: " + d);
            if (ContinentalCalendar.midweek(d) && r.reservedWeek(BOCA, d) && !involves(m, BOCA)) {
                othersInReservedMidweeks++;
            }
        }
        assertTrue(othersInReservedMidweeks > 0, "clubs not entered keep those midweeks (the league is big enough)");
        assertOneGamePerDay(fixtures);
    }

    /**
     * Calendar-year Argentina (CONTINENTAL_CUPS 4): Boca and River, entered in the Libertadores 1966, never play an
     * Argentine league game midweek in a Libertadores week; Sunday rounds stay where they are.
     */
    @Test
    void theArgentineLeagueKeepsLibertadoresWeeksClearForItsEntrants() {
        String json = "{\"country\":\"argentina\",\"inverted\":true,\"rollover\":\"01-01\",\"league\":{"
                + "\"opens\":{\"onOrAfter\":\"03-06\",\"weekday\":\"sunday\",\"confidence\":\"placeholder\"},"
                + "\"closes\":{\"onOrBefore\":\"12-18\",\"weekday\":\"sunday\",\"confidence\":\"placeholder\"},"
                + "\"midweek\":\"wednesday\",\"founding\":\"02-01\",\"sources\":[]}}";
        CalendarRules argentina = CalendarRules.read(new JsonReader().parse(json), i -> null);
        CalendarRules.install(before, Map.of("argentina", Map.of(1966, argentina)));

        SaveGame game = game(26);
        enter(game, "copa-libertadores", LocalDate.of(1966, 2, 1), List.of(BOCA, RIVER));
        League league = league(game, "argentina");
        List<Match> fixtures = new LeagueFixtureGenerator(game).withContinental(data).generateLeagueFixtures(league,
                LocalDateTime.of(1966, 1, 1, 0, 0), LocalDateTime.of(1966, 12, 31, 0, 0));
        assertEquals(26 * 25, fixtures.size());

        ContinentalCalendar.Reservations r = ContinentalCalendar.reservations(game, data);
        List<LocalDate> libertadores = ContinentalCalendar.tieDays(data.get("copa-libertadores"), 1966);
        LocalDate opening = SeasonCalendar.forSeason(1966, "argentina").leagueOpening();
        assertTrue(libertadores.stream().anyMatch(d -> d.isAfter(opening)),
                "the Libertadores weeks overlap the Argentine league's March start");
        SaveGame plain = game(26);
        List<Match> unreserved = new LeagueFixtureGenerator(plain).withContinental(ContinentalCompetitions.EMPTY)
                .generateLeagueFixtures(league(plain, "argentina"), LocalDateTime.of(1966, 1, 1, 0, 0),
                        LocalDateTime.of(1966, 12, 31, 0, 0));
        assertTrue(unreserved.stream().anyMatch(r::clashes),
                "without the pass Boca or River would play a league game in a Libertadores week");
        int sundays = 0;
        int midweekOthers = 0;
        for (Match m : fixtures) {
            LocalDate d = m.getMatchDateTime().toLocalDate();
            assertEquals(1966, d.getYear(), "a calendar-year season");
            for (Long club : List.of(BOCA, RIVER)) {
                if (involves(m, club)) {
                    assertFalse(r.midweekBusy(club, d), club + " plays a league game in a Libertadores week: " + d);
                }
            }
            if (d.getDayOfWeek() == DayOfWeek.SUNDAY) {
                sundays++;
            } else if (r.reservedWeek(BOCA, d) && !involves(m, BOCA) && !involves(m, RIVER)) {
                midweekOthers++;
            }
        }
        assertTrue(sundays > fixtures.size() / 2, "the league still plays on Sundays");
        assertTrue(midweekOthers > 0, "the other clubs keep their Libertadores-week midweeks");
        assertOneGamePerDay(fixtures);
    }

    @Test
    void aDomesticGameOnATiesDayIsReFixedAndTheTieKeepsItsDate() {
        SaveGame game = game(4);
        enter(game, "european-cup", LocalDate.of(1965, 9, 1), List.of(BOCA, RIVER));
        ContinentalCalendar.Reservations r = ContinentalCalendar.reservations(game, data);
        LocalDateTime tieDay = LocalDate.of(1965, 9, 8).atTime(19, 30);
        Match tie = match(100L, BOCA, RIVER, tieDay, Match.CUP_MATCH);
        tie.setCompetitionKind(CompetitionKind.CONTINENTAL);
        Match replay = match(101L, BOCA, 3L, tieDay.withHour(15), Match.CUP_MATCH); // a domestic replay that day
        Match other = match(102L, 3L, 4L, tieDay.withHour(15), Match.LEAGUE_MATCH); // not an entrant's
        for (Match m : List.of(tie, replay, other)) {
            schedule(game, m);
        }
        List<Match> moved = ContinentalCalendar.refixClashes(game, tie, r);
        assertEquals(List.of(replay), moved);
        assertEquals(tieDay, tie.getMatchDateTime(), "the continental tie wins the date");
        LocalDate to = replay.getMatchDateTime().toLocalDate();
        assertNotEquals(tieDay.toLocalDate(), to);
        assertFalse(r.midweekBusy(BOCA, to), "never into another reserved midweek");
        assertEquals(ContinentalCalendar.WHY, replay.getPostponedWhy());
        assertEquals(tieDay.withHour(15), replay.getPostponedFrom());
        assertEquals(1, replay.getPostponements());
        assertEquals(tieDay.withHour(15), other.getMatchDateTime(), "a game of clubs not in the tie stays");
    }

    /**
     * FIX-ROLL-TABLE (D31): an April league game re-fixed for a continental tie stays in the season it closes (it
     * went to September 1967, the season prepared from 1 April, so the 1966-67 First Division never finished) and
     * never goes back to a day already past.
     */
    @Test
    void anAprilLeagueGameReFixedForATieStaysInTheSeasonItClosesAndInTheFuture() {
        SaveGame game = game(4);
        enter(game, "european-cup", LocalDate.of(1966, 9, 1), List.of(BOCA, RIVER));
        ContinentalCalendar.Reservations r = ContinentalCalendar.reservations(game, data);
        LocalDateTime tieDay = LocalDate.of(1967, 4, 12).atTime(19, 30);
        game.setGameDate(LocalDateTime.of(1967, 4, 8, 0, 0));
        Match tie = match(100L, BOCA, RIVER, tieDay, Match.CUP_MATCH);
        tie.setCompetitionKind(CompetitionKind.CONTINENTAL);
        Match league = match(101L, BOCA, 3L, tieDay.withHour(15), Match.LEAGUE_MATCH);
        schedule(game, tie);
        schedule(game, league);
        assertEquals(List.of(league), ContinentalCalendar.refixClashes(game, tie, r));
        LocalDate to = league.getMatchDateTime().toLocalDate();
        LocalDate rollover = SeasonCalendar.forSeason(1966).rolloverDay();
        assertTrue(to.isAfter(LocalDate.of(1967, 4, 8)), "never on a day already past: " + to);
        assertTrue(to.isBefore(rollover), "inside the 1966-67 season (rollover " + rollover + "): " + to);
        assertFalse(r.midweekBusy(BOCA, to), "never into another reserved midweek");
    }

    @Test
    void theSchedulerStampsContinentalTiesAndTheTagFallsBackToTheCompetition() {
        Competition ec = new Competition();
        ec.setId(50L);
        ec.setName("European Cup");
        ec.setKind(CompetitionKind.CONTINENTAL);
        CompetitionScheduler scheduler = new CompetitionScheduler(new Futtoboru(3L));
        for (Match m : scheduler.competitionDraw(ec, List.of(1L, 2L, 3L, 4L))) {
            assertTrue(m.isContinental(), "a continental draw's tie carries the kind");
        }
        Competition fa = new Competition();
        fa.setId(51L);
        fa.setName("FA Cup");
        for (Match m : scheduler.competitionDraw(fa, List.of(1L, 2L, 3L, 4L))) {
            assertFalse(m.isContinental(), "a domestic draw stays domestic");
        }

        SaveGame game = game(2);
        game.setAllCups(new ArrayList<>(List.of(ec, fa)));
        Match unstamped = match(200L, BOCA, RIVER, LocalDateTime.of(1965, 9, 8, 19, 30), Match.CUP_MATCH);
        unstamped.setCompetitionId(50L);
        assertEquals(List.of(FixtureTags.Tag.CONTINENTAL), FixtureTags.of(game, unstamped),
                "the tag falls back to the competition's kind, never CUP");
        Match cupTie = match(201L, BOCA, RIVER, LocalDateTime.of(1965, 9, 8, 15, 0), Match.CUP_MATCH);
        cupTie.setCompetitionId(51L);
        assertEquals(List.of(FixtureTags.Tag.CUP), FixtureTags.of(game, cupTie));
    }

    // --- fixtures ---------------------------------------------------------------------------------------------

    private static SaveGame game(int clubs) {
        SaveGame game = new SaveGame();
        game.setAllClubs(new ArrayList<>());
        for (long id = 1; id <= clubs; id++) {
            Club c = new Club();
            c.setId(id);
            c.setName("Club " + id);
            c.setPlayers(new ArrayList<>());
            for (int i = 0; i < 11; i++) {
                Player p = new Player();
                p.setId(id * 100 + i);
                c.getPlayers().add(p);
            }
            Stadium s = new Stadium();
            s.setCapacity(10000);
            c.setStadium(s);
            c.setScheduledMatches(new ArrayList<>());
            game.getAllClubs().add(c);
        }
        return game;
    }

    private static League league(SaveGame game, String country) {
        League league = new League();
        league.setName("Test League");
        league.setLeagueClubs(new ArrayList<>(game.getAllClubs()));
        league.setCountryDataId(country);
        return league;
    }

    private static void enter(SaveGame game, String dataId, LocalDate start, List<Long> entrants) {
        Competition c = new Competition();
        c.setId(900L + game.getAllClubs().size());
        c.setDataId(dataId);
        c.setKind(CompetitionKind.CONTINENTAL);
        CompetitionEdition e = new CompetitionEdition();
        e.setStartDate(start.atStartOfDay());
        e.setParticipantClubsIds(new ArrayList<>(entrants));
        c.getEditions().add(e);
        List<Competition> cups = game.getAllCups() != null ? new ArrayList<>(game.getAllCups()) : new ArrayList<>();
        cups.add(c);
        game.setAllCups(cups);
    }

    private static Match match(Long id, Long home, Long away, LocalDateTime when, int type) {
        Match m = new Match();
        m.setId(id);
        m.setHomeClubId(home);
        m.setAwayClubId(away);
        m.setMatchDateTime(when);
        m.setMatchType(type);
        m.setIsPlayed(false);
        return m;
    }

    private static void schedule(SaveGame game, Match m) {
        game.getClubById(m.getHomeClubId()).getScheduledMatches().add(m);
        game.getClubById(m.getAwayClubId()).getScheduledMatches().add(m);
    }

    private static boolean involves(Match m, Long club) {
        return club.equals(m.getHomeClubId()) || club.equals(m.getAwayClubId());
    }

    private static void assertOneGamePerDay(List<Match> fixtures) {
        Set<String> seen = new HashSet<>();
        for (Match m : fixtures) {
            LocalDate d = m.getMatchDateTime().toLocalDate();
            assertTrue(seen.add(m.getHomeClubId() + "@" + d), "two games on " + d + " for " + m.getHomeClubId());
            assertTrue(seen.add(m.getAwayClubId() + "@" + d), "two games on " + d + " for " + m.getAwayClubId());
        }
    }
}
