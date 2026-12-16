package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.autotest.PlayerBot;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.CupFormat;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * PACK-91 (D61 L1): the 1891-92 follow-on pack {@code season-1891-92}. A career that reaches 1 May 1891 reads the
 * pack: the real 1891-92 calendar (League from 5 September 1891, the FA Cup final by 19 March 1892), Scotland's own
 * 1891-92 dates (15 August 1891 to 21 May 1892; the 1890-91 rules would open it on the 22nd), the season's wage bands,
 * economy and FA Cup format; the season is not a New Game start. PROMO-91: Ireland's own 1891-92 dates (R-859: 5
 * September 1891 to 4 May 1892), the Irish League of 10 and the Scottish League of 12 (R-860).
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class Pack91FollowOnTests extends BaseTest {

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static DatabaseLoader world() {
        PlayerBot.Strategy s = new PlayerBot.Strategy();
        s.clubDataId = "stoke";
        PlayerBot.newGame(1888L, s);
        return DatabaseLoader.getInstance();
    }

    @Test
    void theFollowOnPackGivesEighteenNinetyOneItsRulesButNoStart() {
        DatabaseLoader db = world();
        GameData data = db.getGameData();
        assertNotNull(data.get(GameData.SEASON, "1891-92"), "1891-92 is loaded");
        assertFalse(data.isStartSeason("1891-92"), "a follow-on season is not offered at New Game");
        assertEquals(1891, ContractCalendar.seasonOf(LocalDate.of(1891, 5, 1)), "1 May 1891 is 1891-92");

        SeasonCalendar england = SeasonCalendar.forSeason(1891, "england");
        assertEquals(LocalDate.of(1891, 9, 5), england.leagueOpening(), "the real first League Saturday of 1891-92");
        assertEquals(LocalDate.of(1892, 4, 30), england.leagueClosing(), "the real last League Saturday");
        assertEquals(LocalDate.of(1890, 9, 6), SeasonCalendar.forSeason(1890, "england").leagueOpening(),
                "1890-91 keeps its own pack's opening");

        SeasonCalendar scotland = SeasonCalendar.forSeason(1891, "scotland");
        assertEquals(LocalDate.of(1891, 8, 15), scotland.leagueOpening(), "Scotland's 1891-92 opening");
        assertEquals(LocalDate.of(1892, 5, 21), scotland.leagueClosing(), "Scotland's last 1891-92 Saturday");
        assertEquals(LocalDate.of(1890, 8, 16), SeasonCalendar.forSeason(1890, "scotland").leagueOpening(),
                "Scotland's 1890-91 is unchanged");
        assertEquals(LocalDate.of(1891, 5, 9), SeasonCalendar.forSeason(1890, "scotland").leagueClosing(),
                "the 1891-92 record's Scottish calendar is 1891-92's, not 1890-91's (its 1 April start is Scottish 1890)");
        assertEquals(LocalDate.of(1888, 6, 1), SeasonCalendar.forSeason(1887, "scotland").rolloverDay(),
                "the first Scottish calendar still covers the season its record's start day falls in");
        assertEquals(LocalDate.of(1891, 9, 5), SeasonCalendar.forSeason(1891, "ireland").leagueOpening(),
                "PROMO-91: Ireland's sourced 1891-92 opening");
        assertEquals(LocalDate.of(1892, 4, 30), SeasonCalendar.forSeason(1891, "ireland").leagueClosing(),
                "PROMO-91: the last Saturday on or before 4 May 1892");
        assertEquals(10, data.get(GameData.EDITION, "irish-league-1891-92").refs("participants").size(),
                "PROMO-91: the Irish League of 10");
        assertEquals(12, data.get(GameData.EDITION, "scottish-league-1891-92").refs("participants").size(),
                "PROMO-91: the Scottish League of 12");

        ContractBand league = db.getContractBands(1891).stream()
                .filter(b -> ContractBand.LEAGUE.equals(b.getStanding())).findFirst().orElseThrow();
        assertEquals(100, ContractBand.shillings(league.getSeasonWageMax()), "the pack's 1891-92 League top wage");
        assertEquals(6, ClubEconomy.forStanding(db.getEconomies(1891), "league").getLeagueAdmissionPence(),
                "the pack's 1891-92 League admission");

        CupFormat cup = data.cupFormat("fa-cup", "1891-92");
        assertNotNull(cup, "the 1891-92 FA Cup format");
        assertEquals(32, cup.properClubs(), "32 clubs in the first round proper");
        assertEquals(22, cup.exemptCount(), "22 exempt (14 League + 8 bye clubs)");
        assertTrue(cup.qualifyingRounds() <= 4, "at most four qualifying rounds");
    }
}
