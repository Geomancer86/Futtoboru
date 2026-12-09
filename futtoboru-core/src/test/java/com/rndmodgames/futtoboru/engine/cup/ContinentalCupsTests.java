package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.temporal.ContinentalCalendar;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.ContinentalCompetitions;

/**
 * CONT-09: the 1965-66 European Cup and Cup Winners' Cup made at season start from the save's 1964-65 tables and
 * finals (the holders from the history rows), drawn on a seeded stream, dated in the reserved weeks with the clash
 * re-fix, and settled over two legs by the competitions' own tie rules (aggregate; away goals in the Cup Winners' Cup;
 * a play-off then the coin in the European Cup). Nothing in 1888.
 */
class ContinentalCupsTests {

    static final LocalDate OPENS = LocalDate.of(1965, 7, 1);

    @Test
    void aForeignEntrantJoinsWithBooksOfNothingNeverNull() {
        // PLAY65-01 (D31): Internazionale joined the 1965 world with a null balance and stopped the season slice
        SaveGame game = world(new SaveGame(), OPENS);
        Club inter = ContinentalCups.foreignClub(game, "internazionale", "Internazionale", OPENS, RandomSource.seeded(1965L));
        assertEquals(java.math.BigDecimal.ZERO, inter.getClubBalance());
        assertTrue(game.getAllClubs().contains(inter));
    }

    private ContinentalCompetitions data;

    @BeforeEach
    void setUp() throws Exception {
        data = data();
        Qualification.testRules(resource("/gamedata/core/qualification.json"));
    }

    @AfterEach
    void clear() {
        Qualification.testRules(null);
    }

    /** The two UEFA cups as CONT-09 plays them: the graph's three entrants only (CONT-11's placeholder field left out). */
    static ContinentalCompetitions data() throws Exception {
        return ContinentalCompetitions.parse(List.of(withoutField(resource("/gamedata/core/continental/european-cup.json")),
                withoutField(resource("/gamedata/core/continental/cup-winners-cup.json"))));
    }

    /** CONT-11: the two UEFA cups as shipped, the placeholder field included. */
    static ContinentalCompetitions fullData() throws Exception {
        return ContinentalCompetitions.parse(List.of(resource("/gamedata/core/continental/european-cup.json"),
                resource("/gamedata/core/continental/cup-winners-cup.json")));
    }

    private static String withoutField(String json) {
        com.badlogic.gdx.utils.JsonValue v = new com.badlogic.gdx.utils.JsonReader().parse(json);
        v.remove("field");
        return v.toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json);
    }

    static String resource(String path) throws Exception {
        try (InputStream in = ContinentalCupsTests.class.getResourceAsStream(path)) {
            assertNotNull(in, path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    // --- the edition ----------------------------------------------------------------------------------------------

    @Test
    void theEditionsAreMadeAtSeasonStartFromTheSavesTablesAndFinals() {
        SaveGame game = world(new SaveGame(), OPENS);
        List<CompetitionEdition> made = ContinentalCups.daily(game, OPENS, RandomSource.seeded(7), data, null);
        assertEquals(2, made.size(), "the European Cup and the Cup Winners' Cup");

        CompetitionEdition ec = ContinentalCups.edition(game, "european-cup", "1965-66");
        assertNotNull(ec);
        Club inter = club(game, "internazionale");
        assertNotNull(inter, "the holders, not in the world, join as a foreign entrant named from the history row");
        assertEquals("Internazionale", inter.getName());
        boolean drawn = ContinentalCups.matches(game, ec).stream()
                .anyMatch(m -> inter.getId().equals(m.getHomeClubId()) || inter.getId().equals(m.getAwayClubId()));
        assertEquals(drawn ? ContinentalCups.SQUAD.length : 0, inter.getPlayers().size(),
                "CONT-11: a squad the instant result can play once drawn against a club of the world, none on a bye");
        assertEquals(List.of(inter.getId(), id(game, "newton-heath"), id(game, "kilmarnock")),
                ec.getParticipantClubsIds(), "holders, then the English and Scottish champions of 1964-65");
        CompetitionEdition cwc = ContinentalCups.edition(game, "cup-winners-cup", "1965-66");
        assertEquals(List.of(id(game, "west-ham-united"), id(game, "liverpool"), id(game, "celtic")),
                cwc.getParticipantClubsIds(), "holders West Ham (by name in the save), then both cup winners");
        Competition comp = ContinentalCups.competition(game, "european-cup");
        assertTrue(comp.isContinental());
        assertEquals(Competition.COMPETITION_CUP, comp.getCompetitionType());

        assertTrue(ContinentalCups.daily(game, OPENS.plusDays(1), RandomSource.seeded(7), data, null).isEmpty(),
                "made once");
        assertEquals(1, comp.getEditions().size());
    }

    @Test
    void an1888GameAndTheDaysOutsideTheWindowMakeNothing() {
        SaveGame game1888 = world(new SaveGame(), LocalDate.of(1888, 9, 1));
        assertTrue(ContinentalCups.daily(game1888, LocalDate.of(1888, 9, 1), RandomSource.seeded(1), data, null)
                .isEmpty());
        assertTrue(ContinentalCups.daily(game1888, LocalDate.of(1888, 9, 1), RandomSource.seeded(1)).isEmpty(),
                "the day loop's step, no database read");
        assertNull(ContinentalCups.competition(game1888, "european-cup"));

        SaveGame game = world(new SaveGame(), OPENS);
        assertTrue(ContinentalCups.daily(game, OPENS.minusDays(1), RandomSource.seeded(1), data, null).isEmpty(),
                "before 1 July the 1964-65 edition's window is over");
        assertTrue(ContinentalCups.daily(game, LocalDate.of(1966, 4, 20), RandomSource.seeded(1), data, null).isEmpty(),
                "after the first tie day it is too late");
        assertNull(ContinentalCups.competition(game, "european-cup"));
    }

    // --- the draw and the dates -----------------------------------------------------------------------------------

    @Test
    void theDrawIsSeededPerRound() {
        assertEquals(pairings(11), pairings(11), "same seed, same draw");
        boolean differs = false;
        for (long seed = 12; seed < 40 && !differs; seed++) {
            differs = !pairings(seed).equals(pairings(11));
        }
        assertTrue(differs, "another seed draws differently");
    }

    private List<String> pairings(long seed) {
        SaveGame game = world(new SaveGame(), OPENS);
        ContinentalCups.daily(game, OPENS, RandomSource.seeded(seed), data, null);
        List<String> out = new ArrayList<>();
        for (String id : ContinentalEntry.UEFA.subList(0, 2)) {
            CompetitionEdition e = ContinentalCups.edition(game, id, "1965-66");
            out.add("bye " + e.getExemptClubsIds());
            for (Match m : ContinentalCups.matches(game, e)) {
                out.add(m.getBracketPath() + " " + m.getHomeClubId() + "-" + m.getAwayClubId());
            }
        }
        return out;
    }

    @Test
    void threeEntrantsStartAtTheSemiFinalsTwoLegsInTheReservedWeeks() {
        SaveGame game = world(new SaveGame(), OPENS);
        ContinentalCups.daily(game, OPENS, RandomSource.seeded(3), data, null);
        ContinentalCalendar.Reservations reserved = ContinentalCalendar.reservations(game, data);
        for (String id : List.of("european-cup", "cup-winners-cup")) {
            ContinentalCompetitions.Competition c = data.get(id);
            CompetitionEdition e = ContinentalCups.edition(game, id, "1965-66");
            assertEquals(4, e.getDrawnRounds(), id + ": 3 entrants, two rounds left: the semi-finals");
            assertEquals(1, e.getExemptClubsIds().size(), "one bye");
            assertEquals(e.getExemptClubsIds(), e.getDrawPool(), "the bye waits in the final's pool");
            List<Match> matches = ContinentalCups.matches(game, e);
            assertEquals(2, matches.size(), "one tie, two legs");
            List<LocalDate> legs = ContinentalCalendar.roundDays(c, 1965).get("semi-final");
            Match first = matches.get(0);
            Match second = matches.get(1);
            assertEquals("C4M1", first.getBracketPath());
            assertEquals("C4M1L2", second.getBracketPath());
            assertEquals(first.getId(), second.getParentMatch1Id());
            assertEquals(first.getHomeClubId(), second.getAwayClubId(), "home and away swapped");
            assertEquals(legs.get(0).atTime(ContinentalCups.KICK_OFF), first.getMatchDateTime());
            assertEquals(legs.get(1).atTime(ContinentalCups.KICK_OFF), second.getMatchDateTime());
            for (Match m : matches) {
                assertTrue(m.isContinental());
                assertEquals(Match.CUP_MATCH, m.getMatchType());
                assertEquals(DayOfWeek.WEDNESDAY, m.getMatchDateTime().getDayOfWeek());
                assertTrue(reserved.reservedWeek(m.getHomeClubId(), m.getMatchDateTime().toLocalDate()));
                assertTrue(game.getClubById(m.getHomeClubId()).getScheduledMatches().contains(m));
                assertTrue(game.getClubById(m.getAwayClubId()).getScheduledMatches().contains(m));
            }
        }
    }

    @Test
    void aDomesticGameOnALegsDayIsReFixed() {
        SaveGame game = world(new SaveGame(), OPENS);
        List<LocalDate> legs = ContinentalCalendar.roundDays(data.get("european-cup"), 1965).get("semi-final");
        List<Match> domestic = new ArrayList<>();
        long next = 90_000;
        for (String club : List.of("newton-heath", "kilmarnock")) {
            for (LocalDate d : legs) {
                Match m = new Match();
                m.setId(next++);
                m.setMatchType(Match.LEAGUE_MATCH);
                m.setHomeClubId(id(game, club));
                m.setAwayClubId(id(game, club.equals("kilmarnock") ? "rangers" : "chelsea"));
                m.setMatchDateTime(d.atTime(19, 0));
                m.setIsPlayed(false);
                game.getClubById(m.getHomeClubId()).getScheduledMatches().add(m);
                game.getClubById(m.getAwayClubId()).getScheduledMatches().add(m);
                domestic.add(m);
            }
        }
        ContinentalCups.daily(game, OPENS, RandomSource.seeded(3), data, null);
        CompetitionEdition ec = ContinentalCups.edition(game, "european-cup", "1965-66");
        Match tie = ContinentalCups.matches(game, ec).get(0);
        int moved = 0;
        for (Match m : domestic) {
            boolean inTie = m.getHomeClubId().equals(tie.getHomeClubId()) || m.getHomeClubId().equals(tie.getAwayClubId());
            if (inTie) {
                assertEquals(ContinentalCalendar.WHY, m.getPostponedWhy(), "the tie keeps its day, the league game moves");
                assertFalse(legs.contains(m.getMatchDateTime().toLocalDate()));
                moved++;
            } else {
                assertNull(m.getPostponedWhy(), "the club with the bye keeps its game");
            }
        }
        assertTrue(moved >= 2, "both legs' clashes re-fixed");
    }

    // --- the ties -------------------------------------------------------------------------------------------------

    @Test
    void theTieRulesComeFromTheCompetitionFiles() {
        TieRules ec = ContinentalCups.tieRules(data.get("european-cup"), 1965, "SF");
        assertEquals(2, ec.legs());
        assertEquals("[PLAYOFF_NEUTRAL, COIN_TOSS]", ec.steps().toString(), "no away goals in the 1965-66 European Cup");
        TieRules cwc = ContinentalCups.tieRules(data.get("cup-winners-cup"), 1965, "SF");
        assertEquals(1965, cwc.awayGoalsFrom(), "the Cup Winners' Cup's first away-goals season");
        assertEquals("[AWAY_GOALS, PLAYOFF_NEUTRAL, COIN_TOSS]", cwc.steps().toString());
        assertEquals(Integer.MAX_VALUE, ContinentalCups.tieRules(data.get("cup-winners-cup"), 1964, "SF").awayGoalsFrom());
        TieRules fin = ContinentalCups.tieRules(data.get("european-cup"), 1965, "F");
        assertEquals(1, fin.legs(), "a one-match final");
    }

    @Test
    void twoLegsGoOnAggregateAndTheFinalIsDrawnInItsWeek() {
        SaveGame game = world(new SaveGame(), OPENS);
        RandomSource random = RandomSource.seeded(5);
        ContinentalCups.daily(game, OPENS, random, data, null);
        CompetitionEdition ec = ContinentalCups.edition(game, "european-cup", "1965-66");
        List<Match> legs = ContinentalCups.matches(game, ec);
        Match first = legs.get(0);
        Match second = legs.get(1);
        Long bye = ec.getExemptClubsIds().get(0);
        assertNull(play(game, first, 2, 1, random), "one leg played: nobody through");
        assertNull(finalOf(game, ec));
        assertEquals(first.getHomeClubId(), play(game, second, 1, 1, random), "3-2 on aggregate");
        assertEquals(5, ec.getDrawnRounds(), "the final drawn");
        Match fin = finalOf(game, ec);
        assertEquals(LocalDate.of(1966, 5, 11), fin.getMatchDateTime().toLocalDate(), "the final's reserved Wednesday");
        assertEquals(java.util.Set.of(first.getHomeClubId(), bye),
                java.util.Set.of(fin.getHomeClubId(), fin.getAwayClubId()), "the tie's winner meets the bye");
        assertEquals(1, ContinentalCups.matches(game, ec).stream().filter(m -> m.getRound() == 5).count(),
                "a one-match final");
        assertEquals(fin.getAwayClubId(), play(game, fin, 0, 1, random));
        assertEquals(fin.getAwayClubId(), ec.getChampionsId());
        assertEquals(fin.getHomeClubId(), ec.getRunnersUpId());
    }

    @Test
    void levelOnAggregateAwayGoalsInTheCupWinnersCupAPlayOffInTheEuropeanCup() {
        SaveGame game = world(new SaveGame(), OPENS);
        RandomSource random = RandomSource.seeded(9);
        ContinentalCups.daily(game, OPENS, random, data, null);

        CompetitionEdition cwc = ContinentalCups.edition(game, "cup-winners-cup", "1965-66");
        List<Match> c = ContinentalCups.matches(game, cwc);
        play(game, c.get(0), 2, 1, random);
        assertEquals(c.get(0).getAwayClubId(), play(game, c.get(1), 1, 0, random),
                "2-2 on aggregate: the first leg's visitors scored once away, their hosts none");

        CompetitionEdition ec = ContinentalCups.edition(game, "european-cup", "1965-66");
        List<Match> e = ContinentalCups.matches(game, ec);
        play(game, e.get(0), 2, 1, random);
        assertNull(play(game, e.get(1), 1, 0, random), "level, no away goals in the European Cup: not decided");
        Match playoff = ContinentalCups.matches(game, ec).stream().filter(m -> "C4M1L2R".equals(m.getBracketPath()))
                .findFirst().orElse(null);
        assertNotNull(playoff, "a play-off");
        assertEquals(e.get(1).getId(), playoff.getParentMatch1Id());
        assertEquals(DayOfWeek.WEDNESDAY, playoff.getMatchDateTime().getDayOfWeek());
        assertTrue(playoff.getMatchDateTime().toLocalDate().isAfter(e.get(1).getMatchDateTime().toLocalDate()));
        Long winner = play(game, playoff, 1, 1, random);
        assertNotNull(winner, "a drawn play-off goes to the coin");
        assertTrue(winner.equals(e.get(0).getHomeClubId()) || winner.equals(e.get(0).getAwayClubId()));
        assertNotEquals(null, finalOf(game, ec), "the final drawn after the coin");
    }

    // --- helpers --------------------------------------------------------------------------------------------------

    private Long play(SaveGame game, Match m, int home, int away, RandomSource random) {
        m.setHomeGoals(home);
        m.setAwayGoals(away);
        m.setIsPlayed(true);
        return ContinentalCups.afterMatch(game, m, random, data);
    }

    private static Match finalOf(SaveGame game, CompetitionEdition e) {
        for (Match m : ContinentalCups.matches(game, e)) {
            if (m.getRound() != null && m.getRound() == 5) {
                return m;
            }
        }
        return null;
    }

    static Club club(SaveGame game, String dataId) {
        for (Club c : game.getAllClubs()) {
            if (dataId.equals(c.getDataId())) {
                return c;
            }
        }
        return null;
    }

    static Long id(SaveGame game, String dataId) {
        Club c = club(game, dataId);
        assertNotNull(c, dataId);
        return c.getId();
    }

    /** England and Scotland after 1964-65: the two Division One tables and both cup finals, dated {@code today}. */
    static SaveGame world(SaveGame game, LocalDate today) {
        game.setGameDate(today.atTime(12, 0));
        if (game.getGameStartDate() == null) {
            game.setGameStartDate(game.getGameDate());
        }
        Map<String, String> english = new java.util.LinkedHashMap<>();
        english.put("newton-heath", "Manchester United");
        english.put("leeds-united", "Leeds United");
        english.put("chelsea", "Chelsea");
        english.put("liverpool", "Liverpool");
        english.put("west-ham-united", "West Ham United");
        Map<String, String> scottish = new java.util.LinkedHashMap<>();
        scottish.put("kilmarnock", "Kilmarnock");
        scottish.put("heart-of-midlothian", "Hearts");
        scottish.put("dunfermline-athletic", "Dunfermline Athletic");
        scottish.put("celtic", "Celtic");
        scottish.put("rangers", "Rangers");
        Authority body = game.getMainAuthority();
        if (body == null) {
            body = new Authority();
            game.setMainAuthority(body);
        }
        body.getLeagues().add(league(game, "football-league", english));
        body.getLeagues().add(league(game, "scottish-league", scottish));
        cup(game, "fa-cup", id(game, "liverpool"), id(game, "leeds-united"));
        cup(game, "scottish-cup", id(game, "celtic"), id(game, "dunfermline-athletic"));
        return game;
    }

    private static League league(SaveGame game, String dataId, Map<String, String> clubs) {
        League league = new League();
        league.setId(game.getIdAllocator().nextId());
        league.setDataId(dataId);
        league.setName(dataId);
        league.setLeagueClubs(new ArrayList<>());
        CompetitionEdition e = new CompetitionEdition();
        e.setId(game.getIdAllocator().nextId());
        e.setStartDate(LocalDateTime.of(1964, 8, 22, 15, 0));
        e.setEndDate(LocalDateTime.of(1965, 4, 30, 15, 0));
        int position = 1;
        for (Map.Entry<String, String> c : clubs.entrySet()) {
            Club club = newClub(game, c.getKey(), c.getValue());
            league.getLeagueClubs().add(club);
            e.getFinalStandings().add(LeagueStandingRow.of(position, club.getId(), 34, 20 - position, 5, 9 + position,
                    60, 40, 45 - position));
            position++;
        }
        league.getEditions().add(e);
        return league;
    }

    private static void cup(SaveGame game, String dataId, Long winner, Long runnerUp) {
        Competition cup = new Competition();
        cup.setId(game.getIdAllocator().nextId());
        cup.setDataId(dataId);
        cup.setName(dataId);
        cup.setCompetitionType(Competition.COMPETITION_CUP);
        CompetitionEdition e = new CompetitionEdition();
        e.setId(game.getIdAllocator().nextId());
        e.setStartDate(LocalDateTime.of(1964, 10, 1, 0, 0));
        e.setEndDate(LocalDateTime.of(1965, 5, 1, 15, 0));
        e.setChampionsId(winner);
        e.setRunnersUpId(runnerUp);
        cup.getEditions().add(e);
        game.getAllCups().add(cup);
    }

    private static final Position[] ELEVEN = { Position.GOALKEEPER, Position.FULL_BACK, Position.FULL_BACK,
            Position.HALF_BACK, Position.HALF_BACK, Position.HALF_BACK, Position.RIGHT_WING, Position.INSIDE_RIGHT,
            Position.CENTRE_FORWARD, Position.INSIDE_LEFT, Position.LEFT_WING };

    private static Club newClub(SaveGame game, String dataId, String name) {
        Club club = new Club(name);
        club.setId(game.getIdAllocator().nextId());
        club.setDataId(dataId);
        Stadium ground = new Stadium();
        ground.setName(name + " ground");
        ground.setCapacity(30000);
        club.setStadium(ground);
        for (int i = 0; i < 14; i++) {
            Person person = new Person();
            person.setId(game.getIdAllocator().nextId());
            person.setName("Man " + i);
            person.setLastname(name);
            person.setBirthDate(LocalDateTime.of(1938 + i % 10, 3, 1, 0, 0));
            Player player = new Player();
            player.setId(game.getIdAllocator().nextId());
            player.setPerson(person);
            player.setPosition(ELEVEN[i % ELEVEN.length]);
            club.getPlayers().add(player);
        }
        game.addClub(club);
        return club;
    }
}
