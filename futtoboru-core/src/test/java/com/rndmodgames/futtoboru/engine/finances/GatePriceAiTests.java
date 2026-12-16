package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.system.SaveGame;

/** GATE-02: holidays and Cup ties cost a step more for every club; AI clubs choose their admission by their form. */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class GatePriceAiTests extends BaseTest {

    @Test
    void theHolidaysAreChristmasNewYearGoodFridayAndEasterMonday() {
        assertTrue(Holidays.isHoliday(LocalDate.of(1888, 12, 25)));
        assertTrue(Holidays.isHoliday(LocalDate.of(1888, 12, 26)));
        assertTrue(Holidays.isHoliday(LocalDate.of(1889, 1, 1)));
        assertEquals(LocalDate.of(1889, 4, 21), Holidays.easter(1889));
        assertTrue(Holidays.isHoliday(LocalDate.of(1889, 4, 19)), "Good Friday");
        assertTrue(Holidays.isHoliday(LocalDate.of(1889, 4, 22)), "Easter Monday");
        assertFalse(Holidays.isHoliday(LocalDate.of(1889, 4, 20)));
        assertFalse(Holidays.isHoliday(LocalDate.of(1888, 11, 3)));
    }

    @Test
    void aHolidayOrCupTieCostsAStepMoreAndAnOrdinaryDayDoesNot() {
        ClubEconomy e = ClubEconomy.defaults("league");
        e.setLeagueAdmissionPence(4);
        Club club = new Club();
        Match league = new Match();
        league.setMatchType(Match.LEAGUE_MATCH);
        league.setMatchDateTime(LocalDateTime.of(1888, 11, 3, 15, 0));
        assertEquals(4, GatePrice.matchPence(club, e, league));
        league.setMatchDateTime(LocalDateTime.of(1888, 12, 26, 15, 0));
        assertEquals(6, GatePrice.matchPence(club, e, league), "Boxing Day");
        Match cup = new Match();
        cup.setMatchType(Match.CUP_MATCH);
        cup.setMatchDateTime(LocalDateTime.of(1888, 11, 3, 15, 0));
        assertTrue(GatePrice.matchPence(club, e, cup) > GatePrice.pence(club, e, Match.CUP_MATCH));
    }

    @Test
    void anAiClubMovesOneStepAWeekTowardItsFairPriceAndThePlayerIsLeftAlone() {
        SaveGame game = NewGameFixture.newGame(application);
        LocalDate day = game.getGameDate().toLocalDate();
        while (day.getDayOfWeek() != DayOfWeek.MONDAY) {
            day = day.plusDays(1);
        }
        game.setGameDate(day.atTime(8, 0));
        Club mine = game.getCurrentClub();
        Club ai = null;
        for (Club c : game.getAllClubs()) {
            if (c.getStadium() != null && !c.getId().equals(mine.getId())
                    && ClubEconomies.of(game, c, day).admissionPence(Match.LEAGUE_MATCH) == 3) {
                ai = c;
                break;
            }
        }
        assertNotNull(ai);
        ai.setMatchesPlayed(10);
        ai.setPoints(20); // two points a match: a great side draws a dear gate
        ClubEconomy economy = ClubEconomies.of(game, ai, day);
        double data = economy.admissionPence(Match.LEAGUE_MATCH);
        assertTrue(AiGatePrices.target(game, ai, economy, Match.LEAGUE_MATCH, day) > data,
                "a strong side's fair price is above the data price");
        AiGatePrices.weekly(game);
        assertTrue(GatePrice.pence(ai, economy, Match.LEAGUE_MATCH) > data, "one step up");
        assertNull(mine.getAdmissionChoice(), "the player's prices are the player's");
        ai.setPoints(0); // it falls away: the price comes down a step a week
        AiGatePrices.review(game, ai, day);
        double down = GatePrice.pence(ai, economy, Match.LEAGUE_MATCH);
        assertTrue(down <= data);
        AiGatePrices.review(game, ai, day);
        assertTrue(GatePrice.pence(ai, economy, Match.LEAGUE_MATCH) < data, "toward the cheap gate");
    }
}
