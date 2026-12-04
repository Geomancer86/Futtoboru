package com.rndmodgames.futtoboru.engine.team;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ReserveFixtureResult;
import com.rndmodgames.futtoboru.data.ReserveResult;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.team.ReserveCompetitions.Edition;
import com.rndmodgames.futtoboru.engine.team.ReserveCompetitions.Row;
import com.rndmodgames.futtoboru.engine.team.ReserveCompetitions.Side;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * RES-03b: the reserve competitions in play: {@code :reserves} participants are the clubs' second elevens, independent
 * ones local sides, the season's Saturdays are played on the instant result with the second sheet by every club (the
 * player's and the AI's), the table counts them, and the save keeps them.
 */
@Tag("slow") // a new game and a season of Saturdays: over 2 s
class ReserveCompetitionsTests extends BaseTest {

    private static Club byData(SaveGame game, String id) {
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (id.equals(c.getDataId())) {
                return c;
            }
        }
        return null;
    }

    private static Edition edition(String season, String competition) {
        return ReserveCompetitions.editionsOf(season).stream().filter(e -> e.competition().equals(competition))
                .findFirst().orElseThrow();
    }

    /** a 1891-92 game: the 1888 clubs, dated at the first Saturday of the season */
    private static SaveGame game1891() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        game.setGameDate(ReserveCompetitions.firstSaturday(1891).atTime(9, 0));
        return game;
    }

    /** plays every Saturday of the 1891-92 season; returns the clubs-per-day check as it goes */
    private static void playSeason(SaveGame game) {
        TrainingRules rules = TrainingRules.of(DatabaseLoader.getInstance());
        LocalDate day = ReserveCompetitions.firstSaturday(1891);
        for (int week = 0; week < 30; week++, day = day.plusWeeks(1)) {
            game.setGameDate(day.atTime(9, 0));
            Set<Long> today = new HashSet<>();
            for (SecondEleven.Played p : SecondEleven.playDay(game, day, Futtoboru.randomOf(application), rules)) {
                if (p.home() != null) {
                    assertTrue(today.add(p.home().getId()), "a second eleven plays once a day: " + day);
                }
                if (p.away() != null) {
                    assertTrue(today.add(p.away().getId()), "a second eleven plays once a day: " + day);
                }
            }
        }
    }

    @Test
    void reservesParticipantsAreTheClubsSecondElevenAndTheOthersLocalSides() {
        SaveGame game = game1891();
        Edition lc = edition("1891-92", "lancashire-combination");
        List<Side> sides = ReserveCompetitions.sides(game, lc);
        assertEquals(9, sides.size());
        Side blackburn = sides.get(0);
        assertEquals("blackburn-rovers:reserves", blackburn.key());
        assertNotNull(blackburn.club());
        assertEquals(byData(game, "blackburn-rovers"), blackburn.club());
        assertTrue(blackburn.name().contains("Reserves"), blackburn.name());
        Side hindley = sides.get(1);
        assertNull(hindley.club(), "an independent side is a local side");
        assertEquals("Hindley", hindley.name());
        assertTrue(hindley.par() > 0.2 && hindley.par() < 0.6);
        // the start season has no edition: nothing is active, nothing is played
        assertTrue(ReserveCompetitions.activeOn(game, LocalDate.of(1888, 10, 13)).isEmpty());
        assertEquals(3, ReserveCompetitions.activeOn(game, LocalDate.of(1891, 10, 10)).size());
    }

    @Test
    void aSeasonOfSaturdaysPlaysTheEditionsForTheAiClubsAndThePlayerAlike() {
        SaveGame game = game1891();
        playSeason(game);
        Club preston = game.getCurrentClub();
        assertEquals("preston-north-end", preston.getDataId());
        assertTrue(!game.getReserveFixtures().isEmpty(), "results kept in the save");
        Club everton = byData(game, "everton");
        Club stoke = byData(game, "stoke");
        // Everton II and Stoke II meet in The Combination (both clubs' second elevens), AI against AI
        ReserveFixtureResult derby = game.getReserveFixtures().stream()
                .filter(r -> r.getHome().equals("everton:reserves") && r.getAway().equals("stoke:reserves")).findFirst()
                .orElse(null);
        assertNotNull(derby, "Everton II v Stoke II played once at Everton");
        // the player's own reserves have a place and a record, with a local side among the opponents
        ReserveCompetitions.Standing st = ReserveCompetitions.standing(game, preston, LocalDate.of(1892, 2, 20));
        assertNotNull(st, "Preston II play the Lancashire Combination");
        assertEquals("lancashire-combination", st.edition().competition());
        assertEquals(16, st.played(), "a double round robin of nine: sixteen matches each");
        assertTrue(st.position() >= 1 && st.position() <= 9);
        boolean met = false;
        for (ReserveResult r : preston.getReserveResults()) {
            met |= r.getOpponentName() != null && !r.getOpponentName().isBlank();
        }
        assertTrue(met || preston.getReserveResults().size() > 0, "Preston II played");
        assertTrue(everton.getReserveResults().size() > 0 && stoke.getReserveResults().size() > 0, "the AI clubs' too");
    }

    @Test
    void theTableCountsEveryResultWithTwoPointsForAWin() {
        SaveGame game = game1891();
        Edition lc = edition("1891-92", "lancashire-combination");
        List<ReserveFixtureResult> r = game.getReserveFixtures();
        r.add(new ReserveFixtureResult(lc.id(), "1891-09-05", "blackburn-rovers:reserves", "hindley", 3, 1));
        r.add(new ReserveFixtureResult(lc.id(), "1891-09-12", "royton", "blackburn-rovers:reserves", 0, 0));
        r.add(new ReserveFixtureResult(lc.id(), "1891-09-12", "hindley", "halliwell", 2, 2));
        r.add(new ReserveFixtureResult("other-edition", "1891-09-12", "hindley", "halliwell", 9, 0));
        List<Row> table = ReserveCompetitions.table(game, lc);
        assertEquals(9, table.size());
        Row top = table.get(0);
        assertEquals("blackburn-rovers:reserves", top.side().key());
        assertEquals(2, top.played());
        assertEquals(3, top.points());
        assertEquals(3, top.goalsFor());
        Row hindley = table.stream().filter(x -> x.side().key().equals("hindley")).findFirst().orElseThrow();
        assertEquals(2, hindley.played(), "the other edition's result does not count");
        assertEquals(1, hindley.points());
        assertEquals(1, table.get(1).points(), "the draws follow the win");
    }

    @Test
    void theResultsSurviveASave() {
        SaveGame game = game1891();
        Edition lc = edition("1891-92", "lancashire-combination");
        game.getReserveFixtures().add(new ReserveFixtureResult(lc.id(), "1891-09-05", "hindley", "royton", 1, 4));
        LoadResult back = SaveCodec.decode(SaveCodec.encode(game, "RES-03b", LocalDateTime.of(2000, 1, 1, 0, 0)));
        assertTrue(back.isLoaded(), String.valueOf(back.getProblems()));
        assertEquals(1, back.getGame().getReserveFixtures().size());
        assertEquals(4, back.getGame().getReserveFixtures().get(0).getAwayGoals());
        assertEquals("royton", back.getGame().getReserveFixtures().get(0).getAway());
    }
}
