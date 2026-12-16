package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.ExpectedGate;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** GATE-01: the price at the gate: the data price moves nothing, a dearer gate brings fewer at more a head, the book follows. */
@Tag("slow") // D111: 13 s, over the 2 s of a per-merge test
class GatePriceTests extends BaseTest {

    private static ClubEconomy leagueEconomy() {
        ClubEconomy e = ClubEconomy.defaults("league");
        e.setLeagueAdmissionPence(4);
        return e;
    }

    @Test
    void theDataPriceGivesTheSameCrowdAndADearerOneFewer() {
        ClubEconomy e = leagueEconomy();
        for (double pull : new double[] { 0, 1, 2 }) {
            assertEquals(1.0, GatePrice.crowd(e, Match.LEAGUE_MATCH, pull, 4), "the data price changes nothing");
            assertTrue(GatePrice.crowd(e, Match.LEAGUE_MATCH, pull, 6) < 1.0, "dearer: fewer come");
            assertTrue(GatePrice.crowd(e, Match.LEAGUE_MATCH, pull, 2) > 1.0, "cheaper: more come");
        }
    }

    @Test
    void noStepIsBestForEveryFixture() {
        ClubEconomy e = leagueEconomy();
        double[] steps = e.getAdmissionSteps();
        double[] best = new double[3];
        for (int pull = 0; pull <= 2; pull++) {
            double top = -1;
            for (double p : steps) {
                double takings = p * GatePrice.crowd(e, Match.LEAGUE_MATCH, pull, p);
                if (takings > top) {
                    top = takings;
                    best[pull] = p;
                }
            }
        }
        assertEquals(2, best[0], "a dull fixture: the cheap gate");
        assertEquals(4, best[1], "an average one: the usual price");
        assertEquals(6, best[2], "a great one: the dear gate");
    }

    @Test
    void stepMovesToTheNearestStepAndStopsAtTheEnds() {
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        LocalDate day = game.getGameDate().toLocalDate();
        assertNull(club.getAdmissionChoice(), "nothing chosen at the start");
        double data = ClubEconomies.of(game, club, day).admissionPence(Match.LEAGUE_MATCH);
        assertEquals(4, data);
        assertEquals(6, GatePrice.step(game, club, Match.LEAGUE_MATCH, 1, day));
        assertEquals(6, GatePrice.step(game, club, Match.LEAGUE_MATCH, 1, day), "the top step holds");
        assertEquals(4, GatePrice.step(game, club, Match.LEAGUE_MATCH, -1, day));
        assertEquals(3, GatePrice.step(game, club, Match.LEAGUE_MATCH, -1, day));
        assertEquals(Integer.valueOf(3), club.getAdmissionChoice().get(Match.LEAGUE_MATCH));
        assertNull(club.getAdmissionChoice().get(Match.CUP_MATCH), "other kinds are untouched");
    }

    @Test
    void theGateBookForecastFollowsThePriceAndTheDataPriceIsUnchanged() {
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        LocalDate day = game.getGameDate().toLocalDate();
        double data = ClubEconomies.of(game, club, day).admissionPence(Match.LEAGUE_MATCH);
        ExpectedGate before = GateBook.forecastKind(game, club, Match.LEAGUE_MATCH);
        assertNotNull(before);

        GatePrice.step(game, club, Match.LEAGUE_MATCH, 1, day); // the step above the data price
        ExpectedGate dearer = GateBook.forecastKind(game, club, Match.LEAGUE_MATCH);
        assertNotEquals(before.getHigh(), dearer.getHigh(), "the forecast uses the chosen price");

        club.getAdmissionChoice().set(Match.LEAGUE_MATCH, (int) data); // chosen, but the data price
        ExpectedGate same = GateBook.forecastKind(game, club, Match.LEAGUE_MATCH);
        assertEquals(0, before.getLow().compareTo(same.getLow()));
        assertEquals(0, before.getHigh().compareTo(same.getHigh()));
    }

    @Test
    void theChoiceSurvivesASave() {
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        GatePrice.step(game, club, Match.CUP_MATCH, 1, game.getGameDate().toLocalDate());
        Integer chosen = club.getAdmissionChoice().get(Match.CUP_MATCH);
        com.rndmodgames.futtoboru.system.generators.LanguageGenerator.fillMissing(game.getAllPersons(),
                DatabaseLoader.getInstance().getLanguageData(), DatabaseLoader.getInstance().getGameData(),
                DatabaseLoader.getRandom());
        String text = SaveCodec.encode(game, "GATE-01", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        assertEquals(new ArrayList<String>(), loaded.getProblems());
        assertEquals(chosen, loaded.getGame().getCurrentClub().getAdmissionChoice().get(Match.CUP_MATCH));
        NewGameFixture.bind(application, game);
    }
}
