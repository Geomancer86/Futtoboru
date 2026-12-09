package com.rndmodgames.futtoboru.engine.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MurkOrder;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.MatchWeather;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ORD-FOG: the murk order in the game. The forecast reads the day's fog as the sides will (none in a thin mist, full
 * in the thickest fog) in a word and unsure stars; each choice has its cost for this side on this day; an AI secretary
 * gives his order by his side's long game and the forecast, at kick-off on the frozen sheet, the same every time; the
 * player's sheet keeps the order he gave.
 */
class MurkOrdersTests extends BaseTest {

    private static final MatchWeather THICK = new MatchWeather(Surface.MUDDY, 1.0);
    private static final MatchWeather MIST = new MatchWeather(Surface.WET, 0.3);

    @Test
    void theForecastReadsTheFogAsTheSidesWill() {
        assertEquals(0, MurkOrders.forecast(MatchWeather.DRY));
        assertEquals(0, MurkOrders.forecast((MatchWeather) null));
        assertEquals(0, MurkOrders.forecast(MIST), "a thin mist: the sides play through it");
        assertEquals(1, MurkOrders.forecast(THICK), 1e-12);
        double frost = MurkOrders.forecast(new MatchWeather(Surface.FROZEN, 0.0));
        assertTrue(frost > 0 && frost < 1, "a frosty haze: " + frost);

        assertEquals("murk_word_clear", MurkOrders.wordKey(0));
        assertEquals("murk_word_pea", MurkOrders.wordKey(1));
        PerceptionStars.Rating clear = MurkOrders.rating(0);
        PerceptionStars.Rating pea = MurkOrders.rating(1);
        assertTrue(clear.seen() && pea.seen());
        assertTrue(pea.hi() > clear.hi(), "murkier, more stars");
        assertTrue(!MurkOrders.rating(0.5).exact(), "a forecast is not sure (D46)");
        for (double m : new double[] { 0, 0.2, 0.4, 0.7, 1 }) {
            String word = LanguageModLoader.getValue(MurkOrders.wordKey(m));
            assertTrue(!word.startsWith("murk_word"), word);
        }
    }

    @Test
    void eachChoiceHasItsCost() {
        // a long-ball side loses its game if it adapts...
        assertEquals("murk_cost_ground_long", MurkOrders.costKey(MurkOrder.GROUND, 1, 1));
        assertEquals("murk_cost_ground_short", MurkOrders.costKey(MurkOrder.GROUND, 0, 1));
        assertEquals("murk_cost_ground_some", MurkOrders.costKey(MurkOrder.GROUND, 0.45, 1));
        // ...or the ball if it does not
        assertEquals("murk_cost_usual_thick", MurkOrders.costKey(MurkOrder.USUAL, 1, 1));
        assertEquals("murk_cost_usual_murky", MurkOrders.costKey(MurkOrder.USUAL, 1, 0.5));
        assertEquals("murk_cost_usual_clear", MurkOrders.costKey(MurkOrder.USUAL, 1, 0));
        assertEquals("murk_cost_captain", MurkOrders.costKey(MurkOrder.CAPTAIN, 1, 1));
        assertEquals("murk_cost_captain", MurkOrders.costKey(null, 0, 0));
        for (String k : new String[] { "murk_cost_ground_long", "murk_cost_usual_thick", "murk_cost_captain" }) {
            assertTrue(!LanguageModLoader.getValue(k).equals(k), k);
        }
    }

    @Test
    void theAiChoosesByItsIdentityAndTheForecast() {
        assertEquals(MurkOrder.CAPTAIN, MurkOrders.aiChoice(1, 0), "a clear day: nothing to say");
        assertEquals(MurkOrder.CAPTAIN, MurkOrders.aiChoice(0, 0.2));
        assertEquals(MurkOrder.USUAL, MurkOrders.aiChoice(1, 0.5), "a long-ball side keeps its game in a murk");
        assertEquals(MurkOrder.GROUND, MurkOrders.aiChoice(1, 1), "but not in a pea-souper");
        assertEquals(MurkOrder.GROUND, MurkOrders.aiChoice(0, 0.5), "a passing side gives up little");
        assertEquals(MurkOrder.CAPTAIN, MurkOrders.aiChoice(0.45, 0.5), "in between: the captain's call");

        LocalDateTime day = LocalDateTime.of(1888, 12, 1, 15, 0);
        TeamSheet dribbling = new TeamSheet(1L, TeamShape.TWO_THREE_FIVE, ClubStyle.DRIBBLING);
        TeamSheet combination = new TeamSheet(2L, TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION);
        double drib = MurkOrders.longGame(dribbling, day);
        double comb = MurkOrders.longGame(combination, day);
        assertTrue(drib > comb, "the dribbling game kicks longer: " + drib + " vs " + comb);
        assertEquals(drib, MurkOrders.longGame(dribbling, day), "no draw: the same every time");
    }

    @Test
    void atKickOffTheAiGivesItsOrderAndThePlayersStands() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = world.club(0);
        Club away = world.club(1);
        Match match = world.leagueMatch(home, away);
        RandomSource root = RandomSource.seeded(1888L);
        // the first foggy December day for this ground (the forecast is the match's own weather draw)
        double murk = 0;
        for (int d = 1; d <= 31 && murk < MurkOrders.rule(MurkOrders.AI_LEAST); d++) {
            match.setMatchDateTime(LocalDateTime.of(1888, 12, d, 15, 0));
            murk = MurkOrders.forecast(root, match, home);
        }
        assertTrue(murk >= MurkOrders.rule(MurkOrders.AI_LEAST), "a murky December day: " + murk);

        TeamSheet ai = new TeamSheet(away.getId(), TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION);
        MurkOrder given = MurkOrders.giveAtKickOff(ai, true, root, match, home);
        assertEquals(MurkOrders.aiChoice(MurkOrders.longGame(ai, match.getMatchDateTime()), murk), given);
        assertEquals(given, ai.getMurkOrder(), "on the frozen sheet the engine reads");
        TeamSheet again = new TeamSheet(away.getId(), TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION);
        assertEquals(given, MurkOrders.giveAtKickOff(again, true, RandomSource.seeded(1888L), match, home),
                "the same day, the same order");

        TeamSheet mine = new TeamSheet(home.getId(), TeamShape.TWO_THREE_FIVE, ClubStyle.DRIBBLING);
        mine.setMurkOrder(MurkOrder.USUAL);
        assertEquals(MurkOrder.USUAL, MurkOrders.giveAtKickOff(mine, false, root, match, home));
        TeamSheet copy = mine.copy();
        assertEquals(MurkOrder.USUAL, copy.getMurkOrder(), "frozen with the sheet");

        // a clear day: the AI says nothing
        match.setMatchDateTime(null);
        TeamSheet clear = new TeamSheet(away.getId(), TeamShape.TWO_THREE_FIVE, ClubStyle.DRIBBLING);
        assertEquals(MurkOrder.CAPTAIN, MurkOrders.giveAtKickOff(clear, true, root, match, home));
        assertNotNull(clear.getMurkOrder());
    }
}
