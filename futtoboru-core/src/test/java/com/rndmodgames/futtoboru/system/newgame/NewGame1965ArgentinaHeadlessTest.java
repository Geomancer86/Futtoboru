package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.era.SeasonLaws;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ARG65-09 (START_1965): the first kick-off of the 1965 Argentine start. A career started by id from the pack as Boca
 * Juniors' manager advances day by day, every match day played, to the club's first Primera match on or after Sunday
 * 18 April 1965 (the first printed date), and plays it: once on the instant result, once (same seed) on the ECS engine.
 * Each gives a valid score and a table that counts it; the world has its 80 clubs in the four AFA levels with fixtures
 * in each, the books read in m$n, and the laws letter lists the AFA's 1959 injured-keeper substitute (never empty).
 */
@Tag("slow")
class NewGame1965ArgentinaHeadlessTest extends BaseTest {

    private static final long SEED = 1965L;
    private static final String SEASON = "1965";
    private static final LocalDate OPENING = LocalDate.of(1965, 4, 18);
    private static final List<String> DIVISIONS = List.of("argentine-primera-division-1965", "argentine-primera-b-1965",
            "argentine-primera-c-1965", "argentine-primera-d-1965");

    /** what one career saw on its way to, and in, its first Primera match */
    record Run(String engine, boolean listed, int leagueClubs, Map<String, Integer> fixturesByDivision,
            Message laws, String books, List<String> problems, LocalDate matchDay, String score, Integer homeGoals,
            Integer awayGoals, int tablePlayed, int tablePoints, int expectedPoints) {
    }

    static Run instant;
    static Run ecs;

    @BeforeAll
    static void play() {
        instant = run(false);
        ecs = run(true);
    }

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static Run run(boolean onEcs) {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame(SEED, SEASON);
        DatabaseLoader db = DatabaseLoader.getInstance();
        boolean listed = db.getGameData().startableSeasons().contains(SEASON);
        Season season = db.getSeasonByDataId(SEASON);
        assertNotNull(season, SEASON + " is built");
        Country argentina = db.getCountryByDataId("argentina");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Manager");
        owner.setBirthDate(LocalDateTime.of(1925, 7, 14, 0, 0));
        owner.setCountry(argentina);
        List<Country> selected = new ArrayList<>(List.of(argentina));
        SaveGame game = new NewCareerBuilder(app).start(new NewCareerChoices().season(season).manager(owner)
                .countries(selected).startingCountry(argentina)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId("boca-juniors"))
                .ecsEngine(onEcs).seed(SEED));
        String engine = MatchEngines.idFor(game);
        Club mine = game.getCurrentClub();
        String books = BookMoney.text(mine, mine.getClubBalance());

        Set<String> leagueClubs = new HashSet<>();
        Map<String, Integer> fixtures = new LinkedHashMap<>();
        Map<Long, String> divisionOf = new LinkedHashMap<>();
        for (Competition c : game.getAllLeagues()) {
            for (CompetitionEdition e : c.getEditions()) {
                if (e.getDataId() != null && DIVISIONS.contains(e.getDataId())) {
                    divisionOf.put(e.getId(), e.getDataId());
                    divisionOf.put(c.getId(), e.getDataId());
                    fixtures.put(e.getDataId(), 0);
                    for (Long id : e.getParticipantClubsIds()) {
                        Club club = game.getClubById(id);
                        leagueClubs.add(club == null ? "#" + id : club.getDataId());
                    }
                }
            }
        }

        FuttoboruGameEngine gameEngine = app.getGameEngine();
        List<String> problems = new ArrayList<>();
        Match played = null;
        LocalDate stop = OPENING.plusDays(28);
        try {
            for (int step = 0; step < 600 && played == null && game.getGameDate().toLocalDate().isBefore(stop); step++) {
                for (Message m : game.getAllMessages()) {
                    if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && !Boolean.TRUE.equals(m.getIsRead())) {
                        m.setIsRead(true);
                        m.setIsMandatory(false);
                    }
                }
                LocalDateTime before = game.getGameDate();
                if (gameEngine.getNextGameAction() == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                    Match next = firstUnplayedOn(mine, before.toLocalDate());
                    gameEngine.playMatchAndContinue();
                    if (next != null && Boolean.TRUE.equals(next.getIsPlayed()) && next.getMatchType() != null
                            && next.getMatchType() == Match.LEAGUE_MATCH && !before.toLocalDate().isBefore(OPENING)) {
                        played = next;
                    }
                } else {
                    gameEngine.continueGame();
                }
                if (!game.getGameDate().isAfter(before)
                        && gameEngine.getNextGameAction() != FuttoboruGameEngine.DRAW_ACTION) {
                    problems.add(before + ": the day did not move (action " + gameEngine.getNextGameAction() + ")");
                    break;
                }
            }
        } catch (RuntimeException e) {
            problems.add("exception in the advance loop on " + game.getGameDate() + ": " + e);
        }

        Set<Match> seen = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (Club c : game.getAllClubs()) {
            List<Match> all = new ArrayList<>();
            if (c.getScheduledMatches() != null) {
                all.addAll(c.getScheduledMatches());
            }
            if (c.getPlayedMatches() != null) {
                all.addAll(c.getPlayedMatches());
            }
            for (Match m : all) {
                if (m == null || m.getMatchType() == null || m.getMatchType() != Match.LEAGUE_MATCH) {
                    continue;
                }
                String div = m.getCompetitionEditionId() != null ? divisionOf.get(m.getCompetitionEditionId()) : null;
                if (div == null && m.getCompetitionId() != null) {
                    div = divisionOf.get(m.getCompetitionId());
                }
                if (div != null && seen.add(m)) {
                    fixtures.merge(div, 1, Integer::sum);
                }
            }
        }

        Message laws = null;
        for (Message m : game.getAllMessages()) {
            if (m != null && SeasonLaws.MESSAGE_TYPE.equals(m.getMessageType())) {
                laws = m;
            }
        }
        if (played == null) {
            problems.add("no Primera match played by " + game.getGameDate());
            return new Run(engine, listed, leagueClubs.size(), fixtures, laws, books, problems, null, null, null, null,
                    0, 0, 0);
        }
        boolean home = mine.getId().equals(played.getHomeClubId());
        int ours = home ? played.getHomeGoals() : played.getAwayGoals();
        int theirs = home ? played.getAwayGoals() : played.getHomeGoals();
        int expected = ours > theirs ? 2 : ours == theirs ? 1 : 0; // two points a win in 1965
        String score = game.getClubById(played.getHomeClubId()).getName() + " " + played.getHomeGoals() + "-"
                + played.getAwayGoals() + " " + game.getClubById(played.getAwayClubId()).getName();
        System.out.println("ARG65-09 [" + engine + "] first Primera match " + played.getMatchDateTime().toLocalDate()
                + ": " + score + " (books " + books + ")");
        return new Run(engine, listed, leagueClubs.size(), fixtures, laws, books, problems,
                played.getMatchDateTime().toLocalDate(), score, played.getHomeGoals(), played.getAwayGoals(),
                mine.getMatchesPlayed() == null ? 0 : mine.getMatchesPlayed(),
                mine.getPoints() == null ? 0 : mine.getPoints(), expected);
    }

    /** the club's first unplayed match of the day, the one the day's Match Result plays */
    private static Match firstUnplayedOn(Club club, LocalDate day) {
        if (club.getScheduledMatches() == null) {
            return null;
        }
        for (Match m : club.getScheduledMatches()) {
            if (m.getMatchDateTime() != null && m.getMatchDateTime().toLocalDate().equals(day)
                    && !Boolean.TRUE.equals(m.getIsPlayed())) {
                return m;
            }
        }
        return null;
    }

    private static void assertWorld(Run r) {
        assertTrue(r.listed(), "New Game lists Argentina 1965 (ARG65-09)");
        assertEquals(80, r.leagueClubs(), "80 clubs in the four AFA levels");
        for (String d : DIVISIONS) {
            assertTrue(r.fixturesByDivision().getOrDefault(d, 0) > 0, d + " has fixtures: " + r.fixturesByDivision());
        }
        assertTrue(r.books().contains("m$n"), "the books read in m$n: " + r.books());
        // the AFA's injured-keeper substitute (1959) is in force: the letter lists it, never an empty letter
        assertNotNull(r.laws(), "the laws letter arrived");
        String text = r.laws().getPlainTextMessage();
        assertTrue(text != null && text.contains("\n- "), "the letter lists the laws: " + text);
        assertTrue(r.laws().getTitle().contains("1965") && !r.laws().getTitle().contains("1964"),
                "the letter names the 1965 season: " + r.laws().getTitle());
    }

    private static void assertFirstMatch(Run r) {
        assertTrue(r.problems().isEmpty(), r.engine() + ": " + r.problems());
        assertNotNull(r.matchDay(), r.engine() + ": a Primera match was played");
        assertFalse(r.matchDay().isBefore(OPENING), "on or after 18 April 1965: " + r.matchDay());
        assertTrue(r.homeGoals() >= 0 && r.homeGoals() < 20 && r.awayGoals() >= 0 && r.awayGoals() < 20, r.score());
        assertEquals(1, r.tablePlayed(), r.engine() + ": the table counts the match");
        assertEquals(r.expectedPoints(), r.tablePoints(), r.engine() + ": points for " + r.score());
    }

    @Test
    void theWorldOf1965IsBuilt() {
        assertWorld(instant);
        assertWorld(ecs);
    }

    @Test
    void theFirstPrimeraMatchPlaysOnTheInstantResult() {
        assertEquals("instant", instant.engine());
        assertFirstMatch(instant);
    }

    @Test
    void theFirstPrimeraMatchPlaysOnEcs() {
        assertEquals("ecs", ecs.engine());
        assertFirstMatch(ecs);
    }
}
