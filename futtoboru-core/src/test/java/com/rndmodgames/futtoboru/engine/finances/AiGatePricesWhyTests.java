package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.finances.Budget;

/**
 * GATE-02: an AI club's price follows its last gate and its debt as well as its form, and keeps why; the holiday and
 * Cup step is on by default (every AI club) and the player's to turn off.
 */
class AiGatePricesWhyTests extends BaseTest {

    private static final LocalDate DAY = LocalDate.of(1888, 11, 5);

    private EngineTestWorld world() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        world.game.setGameDate(DAY.atTime(8, 0));
        return world;
    }

    private static ClubEconomy economy() {
        ClubEconomy e = ClubEconomy.defaults("league");
        e.setLeagueAdmissionPence(4);
        return e;
    }

    private static void lastHomeGate(EngineTestWorld world, Club home, int attendance) {
        Match m = world.leagueMatch(home, world.club(1));
        m.setMatchDateTime(LocalDateTime.of(1888, 11, 3, 15, 0));
        m.setIsPlayed(true);
        m.setAttendance(attendance);
        home.getScheduledMatches().remove(m);
        home.getPlayedMatches().add(m);
    }

    @Test
    void anAverageSideWithoutGatesOrDebtAimsAtItsDataPrice() {
        EngineTestWorld world = world();
        AiGatePrices.Aim aim = AiGatePrices.aim(world.game, world.club(0), economy(), Match.LEAGUE_MATCH, DAY);
        assertEquals(4, aim.pence());
        assertNull(aim.why());
    }

    @Test
    void aThinGateLowersTheAimAndAFullHouseRaisesIt() {
        EngineTestWorld world = world();
        Club club = world.club(0);
        lastHomeGate(world, club, 500); // 10% of a 5,000 ground
        AiGatePrices.Aim thin = AiGatePrices.aim(world.game, club, economy(), Match.LEAGUE_MATCH, DAY);
        assertEquals(3, thin.pence());
        assertEquals(AiGatePrices.WHY_THIN, thin.why());

        EngineTestWorld other = world();
        Club full = other.club(0);
        lastHomeGate(other, full, 4800);
        AiGatePrices.Aim house = AiGatePrices.aim(other.game, full, economy(), Match.LEAGUE_MATCH, DAY);
        assertEquals(6, house.pence());
        assertEquals(AiGatePrices.WHY_FULL, house.why());
        assertEquals(house, AiGatePrices.aim(other.game, full, economy(), Match.LEAGUE_MATCH, DAY), "deterministic");
    }

    @Test
    void aClubDeepInDebtAsksAStepMore() {
        EngineTestWorld world = world();
        Club club = world.club(0);
        Budget b = new Budget();
        b.setFacilityLimit(new BigDecimal("100"));
        club.setBudget(b);
        club.setClubBalance(new BigDecimal("-60"));
        AiGatePrices.Aim aim = AiGatePrices.aim(world.game, club, economy(), Match.LEAGUE_MATCH, DAY);
        assertEquals(6, aim.pence());
        assertEquals(AiGatePrices.WHY_DEBT, aim.why());
    }

    @Test
    void theReviewMovesOneStepAndKeepsWhyForTheClubPage() {
        EngineTestWorld world = world();
        Club club = world.club(0);
        Budget b = new Budget();
        b.setFacilityLimit(new BigDecimal("100"));
        club.setBudget(b);
        club.setClubBalance(new BigDecimal("-60"));
        ClubEconomy e = ClubEconomies.of(world.game, club, DAY);
        double before = GatePrice.pence(club, e, Match.LEAGUE_MATCH);
        AiGatePrices.review(world.game, club, DAY);
        double after = GatePrice.pence(club, e, Match.LEAGUE_MATCH);
        assertTrue(after > before, before + " -> " + after);
        assertEquals(AiGatePrices.WHY_DEBT, club.getAdmissionChoice().getWhy(Match.LEAGUE_MATCH));
        String line = AiGatePrices.whyLine(club);
        assertTrue(line.contains(Money.format(ClubEconomy.pounds(after))) && !line.contains("{"), line);
        assertNull(AiGatePrices.whyLine(world.club(1)), "a club that never moved has no why");
    }

    @Test
    void theHolidayAndCupStepIsOnByDefaultAndThePlayerMayTurnItOff() {
        ClubEconomy e = economy();
        Club club = new Club();
        Match boxingDay = new Match();
        boxingDay.setMatchType(Match.LEAGUE_MATCH);
        boxingDay.setMatchDateTime(LocalDateTime.of(1888, 12, 26, 15, 0));
        assertTrue(GatePrice.occasionStep(club));
        assertEquals(6, GatePrice.matchPence(club, e, boxingDay));
        GatePrice.setOccasionStep(club, false);
        assertFalse(GatePrice.occasionStep(club));
        assertEquals(4, GatePrice.matchPence(club, e, boxingDay), "the same price as any day");
        assertNull(club.getAdmissionChoice().get(Match.LEAGUE_MATCH), "the price itself is untouched");
        GatePrice.setOccasionStep(club, true);
        assertEquals(6, GatePrice.matchPence(club, e, boxingDay));
    }
}
