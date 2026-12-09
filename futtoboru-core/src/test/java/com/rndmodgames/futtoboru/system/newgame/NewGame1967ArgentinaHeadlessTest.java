package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ARG67-11 (KICKOFF-67, D85): the first kick-off of the 1967 Argentine start. A Primera club (Boca Juniors) and an
 * interior club of a regional league (Talleres de Cordoba) each start a career from the pack by id and advance day by
 * day, every match day played, to the club's first competitive match (no bot season), once on the instant result and
 * once (same seed) on the ECS engine. Each plays a match with a valid score and the table counts it.
 */
@Tag("slow")
class NewGame1967ArgentinaHeadlessTest extends BaseTest {

    private static final long SEED = 1967L;
    private static final String SEASON = "1967";

    record Run(String club, String engine, List<String> problems, LocalDate matchDay, String score, int homeGoals,
            int awayGoals, int tablePlayed, int fixtures) {
    }

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static Run run(String clubId, boolean onEcs) {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame(SEED, SEASON);
        DatabaseLoader db = DatabaseLoader.getInstance();
        assertTrue(db.getGameData().startableSeasons().contains(SEASON), "New Game lists 1967 (Argentina)");
        Season season = db.getSeasonByDataId(SEASON);
        assertNotNull(season, SEASON + " is built");
        Country argentina = db.getCountryByDataId("argentina");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Manager");
        owner.setBirthDate(LocalDateTime.of(1925, 7, 14, 0, 0));
        owner.setCountry(argentina);
        List<Country> selected = new ArrayList<>(List.of(argentina));
        Club pick = db.getClubByDataId(clubId);
        assertNotNull(pick, clubId + " is in the 1967 world");
        SaveGame game = new NewCareerBuilder(app).start(new NewCareerChoices().season(season).manager(owner)
                .countries(selected).startingCountry(argentina)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(pick).ecsEngine(onEcs).seed(SEED));
        String engine = MatchEngines.idFor(game);
        Club mine = game.getCurrentClub();

        int fixtures = (mine.getScheduledMatches() == null ? 0 : mine.getScheduledMatches().size())
                + (mine.getPlayedMatches() == null ? 0 : mine.getPlayedMatches().size());
        FuttoboruGameEngine gameEngine = app.getGameEngine();
        List<String> problems = new ArrayList<>();
        Match played = null;
        LocalDate stop = LocalDate.of(1967, 9, 1);
        try {
            for (int step = 0; step < 900 && played == null && game.getGameDate().toLocalDate().isBefore(stop); step++) {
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
                            && next.getMatchType() != Match.FRIENDLY_MATCH) {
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
        if (played == null) {
            problems.add("no match played by " + game.getGameDate() + " (fixtures " + fixtures + ")");
            return new Run(clubId, engine, problems, null, null, 0, 0, 0, fixtures);
        }
        String score = game.getClubById(played.getHomeClubId()).getName() + " " + played.getHomeGoals() + "-"
                + played.getAwayGoals() + " " + game.getClubById(played.getAwayClubId()).getName();
        System.out.println("ARG67-11 type " + played.getMatchType() + " [" + clubId + "/" + engine + "] first match "
                + played.getMatchDateTime().toLocalDate() + ": " + score);
        return new Run(clubId, engine, problems, played.getMatchDateTime().toLocalDate(), score,
                played.getHomeGoals(), played.getAwayGoals(), mine.getMatchesPlayed() == null ? 0 : mine.getMatchesPlayed(),
                fixtures);
    }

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

    private static void assertKickoff(Run r, String engine) {
        assertEquals(engine, r.engine());
        assertTrue(r.problems().isEmpty(), r.club() + "/" + r.engine() + ": " + r.problems());
        assertNotNull(r.matchDay(), r.club() + ": a match was played");
        assertTrue(r.homeGoals() >= 0 && r.homeGoals() < 20 && r.awayGoals() >= 0 && r.awayGoals() < 20, r.score());
        assertEquals(1, r.tablePlayed(), r.club() + "/" + r.engine() + ": the table counts the match");
    }

    @Test
    void aPrimeraClubReachesItsFirstMetropolitanoMatchOnTheInstantResult() {
        Run r = run("boca-juniors", false);
        assertKickoff(r, "instant");
        assertTrue(!r.matchDay().isBefore(LocalDate.of(1967, 3, 3)), "on or after the opening 3 March 1967: " + r.matchDay());
    }

    @Test
    void aPrimeraClubReachesItsFirstMetropolitanoMatchOnEcs() {
        Run r = run("boca-juniors", true);
        assertKickoff(r, "ecs");
        assertTrue(!r.matchDay().isBefore(LocalDate.of(1967, 3, 3)), "on or after the opening 3 March 1967: " + r.matchDay());
    }

    @Test
    void anInteriorClubReachesItsFirstRegionalMatchOnTheInstantResult() {
        assertKickoff(run("talleres-cordoba", false), "instant");
    }

    @Test
    void anInteriorClubReachesItsFirstRegionalMatchOnEcs() {
        assertKickoff(run("talleres-cordoba", true), "ecs");
    }
}
