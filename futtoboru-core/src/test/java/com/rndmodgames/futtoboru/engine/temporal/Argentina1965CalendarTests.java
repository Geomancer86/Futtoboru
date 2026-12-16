package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

/**
 * ARG65-06 (START_1965): the generated calendar of a 1965 Argentine career. The anchors are the pack's own rules
 * (RP-37: opening 18 April, closing 19 December, the observed winter gap 19 July to 4 September); the staged results
 * are never read (D17). Also guards that the 1893 Argentine calendar did not move.
 */
@Tag("slow") // D111: 2.7 s, over the 2 s of a per-merge test
class Argentina1965CalendarTests extends BaseTest {

    private static final long SEED = 1965L;
    private static final Map<String, Integer> GAMES = new LinkedHashMap<>();
    static {
        GAMES.put("argentine-primera-division-1965", 34);
        GAMES.put("argentine-primera-b-1965", 44);
        GAMES.put("argentine-primera-c-1965", 34);
        GAMES.put("argentine-primera-d-1965", 40);
    }
    static final Map<String, List<Match>> fixtures = new LinkedHashMap<>();

    @BeforeAll
    static void start() {
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame(SEED, "1965");
        DatabaseLoader db = DatabaseLoader.getInstance();
        Season season = db.getSeasonByDataId("1965");
        assertNotNull(season);
        Country argentina = db.getCountryByDataId("argentina");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1930, 7, 14, 0, 0));
        owner.setCountry(argentina);
        List<Country> selected = new ArrayList<>();
        selected.add(argentina);
        SaveGame game = new NewCareerBuilder(app).start(new NewCareerChoices().season(season).manager(owner)
                .countries(selected).startingCountry(argentina)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId("boca-juniors"))
                .seed(SEED));
        LeagueFixtureGenerator generator = new LeagueFixtureGenerator(game);
        for (Competition c : game.getAllLeagues()) {
            for (CompetitionEdition e : c.getEditions()) {
                if (e.getDataId() == null || !GAMES.containsKey(e.getDataId())) {
                    continue;
                }
                League league = new League();
                league.setName(e.getDataId());
                league.setDataId(c.getDataId());
                league.setCountryDataId("argentina");
                List<Club> clubs = new ArrayList<>();
                for (Long id : e.getParticipantClubsIds()) {
                    clubs.add(game.getClubById(id));
                }
                league.setLeagueClubs(clubs);
                LocalDateTime from = e.getStartDate() != null && e.getStartDate().isAfter(game.getGameStartDate())
                        ? e.getStartDate() : game.getGameStartDate();
                fixtures.put(e.getDataId(), generator.generateLeagueFixtures(league, from, from.plusYears(1)));
            }
        }
    }

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static TreeSet<LocalDate> days(List<Match> matches) {
        TreeSet<LocalDate> d = new TreeSet<>();
        for (Match m : matches) {
            d.add(m.getMatchDateTime().toLocalDate());
        }
        return d;
    }

    @Test
    void gamesPerClubAreRightAndNoClubPlaysTwiceOnADay() {
        assertEquals(GAMES.keySet(), fixtures.keySet());
        for (Map.Entry<String, List<Match>> e : fixtures.entrySet()) {
            Map<Long, List<Match>> clubs = new LinkedHashMap<>();
            for (Match x : e.getValue()) {
                clubs.computeIfAbsent(x.getHomeClubId(), k -> new ArrayList<>()).add(x);
                clubs.computeIfAbsent(x.getAwayClubId(), k -> new ArrayList<>()).add(x);
            }
            assertFalse(clubs.isEmpty(), e.getKey());
            for (List<Match> ms : clubs.values()) {
                assertEquals(GAMES.get(e.getKey()), ms.size(), e.getKey() + " games per club");
                Set<LocalDate> seen = new HashSet<>();
                for (Match m : ms) {
                    assertTrue(seen.add(m.getMatchDateTime().toLocalDate()),
                            e.getKey() + " double day " + m.getMatchDateTime());
                }
            }
        }
    }

    @Test
    void everyGameIsInCalendarYear1965() {
        for (Map.Entry<String, List<Match>> e : fixtures.entrySet()) {
            for (LocalDate d : days(e.getValue())) {
                assertEquals(1965, d.getYear(), e.getKey() + " " + d);
            }
        }
    }

    @Test
    void primeraOpensOnTheAnchorEndsByTheClosingSundayAndKeepsTheWinterGap() {
        TreeSet<LocalDate> days = days(fixtures.get("argentine-primera-division-1965"));
        assertEquals(LocalDate.of(1965, 4, 18), days.first());
        assertEquals(DayOfWeek.SUNDAY, days.first().getDayOfWeek());
        assertTrue(!days.last().isAfter(LocalDate.of(1965, 12, 19)), "last " + days.last());
        for (String id : GAMES.keySet()) {
            for (LocalDate d : days(fixtures.get(id))) {
                assertFalse(!d.isBefore(LocalDate.of(1965, 7, 19)) && !d.isAfter(LocalDate.of(1965, 9, 4)),
                        id + " plays in the winter gap: " + d);
                assertFalse(d.isBefore(LocalDate.of(1965, 4, 18)), id + " " + d);
            }
        }
        long sundays = days.stream().filter(d -> d.getDayOfWeek() == DayOfWeek.SUNDAY).count();
        assertTrue(sundays * 2 > days.size(), "Sundays are the main match day: " + sundays + " of " + days.size());
    }

    /** the 1893 Argentine season has no winter break and keeps its own opening and closing */
    @Test
    void the1893ArgentineCalendarIsUnchanged() {
        new Futtoboru(SEED).prepareNewGame(SEED, "1893");
        SeasonCalendar cal = SeasonCalendar.forSeason(1893, "argentina");
        assertFalse(cal.leagueBlockedDates().contains(LocalDate.of(1893, 7, 25)));
        assertEquals(LocalDate.of(1893, 4, 23), cal.leagueOpening());
        assertEquals(LocalDate.of(1893, 8, 20), cal.leagueClosing());
        List<LocalDateTime> md = cal.leagueMatchDays(20, LocalDate.of(1893, 1, 1));
        assertEquals(20, md.size());
        assertEquals(LocalDate.of(1893, 4, 23), md.get(0).toLocalDate());
    }

    /** the 1891 Argentine season has no winter break and keeps its own opening and closing */
    @Test
    void the1891ArgentineCalendarIsUnchanged() {
        new Futtoboru(SEED).prepareNewGame(SEED, "1891");
        SeasonCalendar cal = SeasonCalendar.forSeason(1891, "argentina");
        assertFalse(cal.leagueBlockedDates().contains(LocalDate.of(1891, 7, 26)));
        assertEquals(LocalDate.of(1891, 4, 12), cal.leagueOpening());
        assertEquals(LocalDate.of(1891, 9, 13), cal.leagueClosing());
        List<LocalDateTime> md = cal.leagueMatchDays(8, LocalDate.of(1891, 1, 1));
        assertEquals(8, md.size());
        assertEquals(LocalDate.of(1891, 4, 12), md.get(0).toLocalDate());
    }
}
