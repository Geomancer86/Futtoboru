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
import com.rndmodgames.futtoboru.engine.cup.CupOptIn;
import com.rndmodgames.futtoboru.engine.era.SeasonLaws;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * START65-14 (= RP-36, START_1965): the dry run of the 1965-66 start. A career started by id from the hidden pack (New
 * Game does not list it, Q4 A) as Liverpool's manager advances day by day, every match day played, to the club's first
 * League match on or after Saturday 21 August 1965, and plays it: once on the instant result, once (same seed) on the
 * ECS engine, the default since D53. Each gives a valid score and a League table that counts it; the world has its 129
 * League clubs and fixtures in all six divisions, and the laws letter (START65-13) and the League Cup opt-in letter
 * (START65-12) reached the desk.
 */
@Tag("slow")
class NewGame1965HeadlessTest extends BaseTest {

    private static final long SEED = 1965L;
    private static final String SEASON = "1965-66";
    private static final LocalDate OPENING = LocalDate.of(1965, 8, 21);
    private static final List<String> DIVISIONS = List.of("football-league-1965-66", "football-league-second-1965-66",
            "football-league-third-1965-66", "football-league-fourth-1965-66", "scottish-league-1965-66",
            "scottish-league-second-1965-66");

    /** what one career saw on its way to, and in, its first League match */
    record Run(String engine, boolean hidden, int leagueClubs, Map<String, Integer> fixturesByDivision, boolean laws,
            boolean optIn, List<String> problems, LocalDate matchDay, String score, Integer homeGoals,
            Integer awayGoals, int tablePlayed, int tablePoints, int expectedPoints, int matchDays) {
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
        boolean hidden = !db.getGameData().startableSeasons().contains(SEASON);
        Season season = db.getSeasonByDataId(SEASON);
        assertNotNull(season, SEASON + " is built");
        Country england = db.getCountryByDataId("england");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Manager");
        owner.setBirthDate(LocalDateTime.of(1925, 7, 14, 0, 0));
        owner.setCountry(england);
        List<Country> selected = new ArrayList<>(List.of(england, db.getCountryByDataId("scotland")));
        SaveGame game = new NewCareerBuilder(app).start(new NewCareerChoices().season(season).manager(owner)
                .countries(selected).startingCountry(england)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId("liverpool"))
                .ecsEngine(onEcs).seed(SEED));
        String engine = MatchEngines.idFor(game);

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
        Club mine = game.getCurrentClub();
        List<String> problems = new ArrayList<>();
        Match played = null;
        int matchDays = 0;
        LocalDate stop = OPENING.plusDays(21);
        try {
            for (int step = 0; step < 200 && played == null && game.getGameDate().toLocalDate().isBefore(stop); step++) {
                for (Message m : game.getAllMessages()) {
                    if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && !Boolean.TRUE.equals(m.getIsRead())) {
                        m.setIsRead(true);
                        m.setIsMandatory(false);
                    }
                }
                LocalDateTime before = game.getGameDate();
                if (gameEngine.getNextGameAction() == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                    matchDays++;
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

        // the League fixtures of every division, played or to come (by edition, else by competition)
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

        boolean laws = false;
        boolean optIn = false;
        for (Message m : game.getAllMessages()) {
            if (m != null && SeasonLaws.MESSAGE_TYPE.equals(m.getMessageType())) {
                laws = true;
            }
            if (m != null && CupOptIn.MSG_LETTER.equals(m.getMessageType())) {
                optIn = true;
            }
        }
        if (played == null) {
            problems.add("no League match played by " + game.getGameDate());
            return new Run(engine, hidden, leagueClubs.size(), fixtures, laws, optIn, problems, null, null, null, null,
                    0, 0, 0, matchDays);
        }
        boolean home = mine.getId().equals(played.getHomeClubId());
        int ours = home ? played.getHomeGoals() : played.getAwayGoals();
        int theirs = home ? played.getAwayGoals() : played.getHomeGoals();
        int expected = ours > theirs ? 2 : ours == theirs ? 1 : 0; // two points a win in 1965-66
        String score = game.getClubById(played.getHomeClubId()).getName() + " " + played.getHomeGoals() + "-"
                + played.getAwayGoals() + " " + game.getClubById(played.getAwayClubId()).getName();
        System.out.println("START65-14 [" + engine + "] first League match " + played.getMatchDateTime().toLocalDate()
                + ": " + score);
        return new Run(engine, hidden, leagueClubs.size(), fixtures, laws, optIn, problems,
                played.getMatchDateTime().toLocalDate(), score, played.getHomeGoals(), played.getAwayGoals(),
                mine.getMatchesPlayed() == null ? 0 : mine.getMatchesPlayed(),
                mine.getPoints() == null ? 0 : mine.getPoints(), expected, matchDays);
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
        assertTrue(r.hidden(), "New Game does not list 1965-66 yet (Q4 A)");
        assertEquals(129, r.leagueClubs(), "129 League clubs");
        for (String d : DIVISIONS) {
            assertTrue(r.fixturesByDivision().getOrDefault(d, 0) > 0, d + " has fixtures: " + r.fixturesByDivision());
        }
        assertTrue(r.laws(), "the Laws of 1965-66 letter arrived (START65-13)");
        assertTrue(r.optIn(), "the League Cup opt-in letter arrived (START65-12)");
    }

    private static void assertFirstMatch(Run r) {
        assertTrue(r.problems().isEmpty(), r.engine() + ": " + r.problems());
        assertNotNull(r.matchDay(), r.engine() + ": a League match was played");
        assertFalse(r.matchDay().isBefore(OPENING), "on or after 21 August 1965: " + r.matchDay());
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
    void theFirstLeagueMatchPlaysOnTheInstantResult() {
        assertEquals("instant", instant.engine());
        assertFirstMatch(instant);
    }

    @Test
    void theFirstLeagueMatchPlaysOnEcs() {
        assertEquals("ecs", ecs.engine());
        assertFirstMatch(ecs);
    }
}
