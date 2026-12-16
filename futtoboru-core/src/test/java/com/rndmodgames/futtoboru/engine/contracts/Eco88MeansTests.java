package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.engine.finances.LeagueGate;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * ECO88-01 (D31): the committee's means count what the books take: the League gate at the crowd the day's sale brings,
 * and beside it the season's expected friendlies and Cup ties, at the 1888-89 League row of economy.json.
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class Eco88MeansTests {

    private static ClubEconomy league;

    @BeforeAll
    static void load() {
        DatabaseLoader.load(GameData.loadDefault(), RandomSource.seeded(1888L));
        league = ClubEconomy.forStanding(DatabaseLoader.getInstance().getEconomies(1888), ContractBand.LEAGUE);
    }

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    /** (c) the means include the friendlies and the Cup: more than the League gates and subscriptions alone */
    @Test
    void meansIncludeFriendlyAndCupIncome() {
        BigDecimal perGame = new BigDecimal("90"); // a League gate of about 5,400 at 4d
        BigDecimal other = StartingTerms.otherGates(perGame, 11, league);
        // 11 free Saturdays (35 - 22 League - 2 Cup) x 0.7 x half a friendly gate (5,400 x 0.3 at 3d = 20.25) = 77.96,
        // plus one home Cup tie at the League gate (4d both) = 90
        assertEquals(167.96, other.doubleValue(), 0.05, "friendlies + Cup: " + other);
        BigDecimal with = StartingTerms.meansOf(perGame, 11, league, BigDecimal.ZERO);
        BigDecimal leagueOnly = perGame.multiply(BigDecimal.valueOf(11)).add(league.getSubscriptions())
                .multiply(BigDecimal.valueOf(StartingTerms.WAGE_SHARE))
                .divide(BigDecimal.valueOf(ContractCalendar.SEASON_WEEKS), 2, java.math.RoundingMode.HALF_UP);
        assertTrue(with.subtract(leagueOnly).doubleValue() > 2.8,
                "the week's means grow by 60% of 167.96 / 35: " + leagueOnly + " -> " + with);
    }

    /** a League of 22 home games a season (1965's 42 matches) leaves no Saturday for friendlies: only the Cup tie */
    @Test
    void aFullLeagueCalendarLeavesNoFriendly() {
        BigDecimal perGame = new BigDecimal("90");
        assertEquals(90.0, StartingTerms.otherGates(perGame, 21, league).doubleValue(), 0.001);
        assertEquals(0, StartingTerms.otherGates(BigDecimal.ZERO, 11, league).signum());
    }

    /** the League crowd reckoned is the sale's average (8 days between 20 and a seventh of the ground), not 75% */
    @Test
    void theLeagueCrowdIsTheSalesAverage() {
        assertEquals(5794.3, LeagueGate.expectedSale(10000), 0.1);
        assertEquals(5794.3, StartingTerms.saleCrowd(10000), 0.1);
        assertTrue(StartingTerms.saleCrowd(10000) < 10000 * StartingTerms.MEAN_FILL);
        assertEquals(100, LeagueGate.expectedSale(100), 0.001, "never above the ground");
    }
}
