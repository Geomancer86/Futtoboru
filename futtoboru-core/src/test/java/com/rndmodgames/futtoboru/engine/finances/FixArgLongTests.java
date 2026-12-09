package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * FIX-ARG-LONG (D31): a 1965 Argentine pack club's engagements after the first rollover cost what the pack's wage bill
 * says, not m$n 1 a week (the start squad's terms came in about 480 times too high, so the old scale cancelled the
 * exchange rate and every later band was the pound band read as pesos; the books ran past m$n 100 million by 1967).
 * An Argentine club of the professional era takes the League band (sixteen men at the least), every club alike.
 */
class FixArgLongTests extends BaseTest {

    private static final LocalDate JAN_1965 = LocalDate.of(1965, 1, 15);

    @AfterEach
    void reset() {
        BookMoney.useDay(null);
        ContractCalendar.useEngland();
    }

    private static Club argentine(Club club) {
        club.setCountry(DatabaseLoader.getInstance().getCountryByDataId("argentina"));
        club.setBookCurrency("ars-mn");
        return club;
    }

    private static PlayerContract contract(String weekly) {
        PlayerContract c = new PlayerContract();
        c.setIsActive(true);
        c.setWeeklyWage(new BigDecimal(weekly));
        c.setStartDate(LocalDateTime.of(1965, 1, 1, 0, 0));
        c.setEndDate(LocalDateTime.of(1965, 12, 31, 0, 0));
        return c;
    }

    @Test
    void aPackClubsLaterEngagementsCostThePacksLevelNotOnePeso() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        world.game.setGameDate(LocalDateTime.of(1965, 1, 15, 12, 0));
        BookMoney.useDay(JAN_1965);
        Club club = argentine(world.club(1));
        club.setDataId("fix-arg-long-pack");
        world.club(0).setDataId("fix-arg-long-other");
        // the start squad's terms as they came in: the m$n bill fitted as pounds, then turned into m$n again
        club.getPlayerContracts().add(contract("16000000"));
        club.getPlayerContracts().add(contract("24000000"));
        PackBooks.apply(world.game, Map.of(club.getDataId(),
                new PackBooks.Row("ars-mn", new BigDecimal("1000000"), new BigDecimal("2600000"), 0, null)), null);
        assertEquals(0, new BigDecimal("50000").compareTo(ContractTerms.wageBill(club, false).setScale(0,
                java.math.RoundingMode.HALF_UP)), "the opening bill is the pack's: m$n 2,600,000 / 52");

        ContractBand band = ContractManager.bandOf(world.game, club, 1966);
        BigDecimal ask = ContractTerms.askingWage(new Player(), band, JAN_1965);
        assertTrue(ask.compareTo(new BigDecimal("5000")) > 0,
                "a renewal or signing asks a 1965 Primera wage in m$n, not the pound band: " + ask + " in "
                        + band.getSeasonWageMin() + ".." + band.getSeasonWageMax());
        BigDecimal mid = band.getSeasonWageMin().add(band.getSeasonWageMax()).divide(BigDecimal.valueOf(2));
        assertEquals(25000, mid.doubleValue(), 1.0, "the band's middle is the pack's week per man (50,000 / 2)");
    }

    @Test
    void anArgentineClubOfTheProfessionalEraTakesTheLeagueBand() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        world.game.setGameDate(LocalDateTime.of(1965, 6, 1, 12, 0));
        Club arg = argentine(world.club(1));
        ContractBand band1965 = ContractManager.bandOf(world.game, arg, 1965);
        assertEquals(ContractBand.LEAGUE, band1965.getStanding(), "a Primera club's band");
        assertTrue(band1965.getMinimumSquad() >= 16, "sixteen men at the least: " + band1965.getMinimumSquad());

        world.game.setGameDate(LocalDateTime.of(1893, 6, 1, 12, 0));
        Club plain = world.club(0);
        plain.setCountry(null);
        assertEquals(ContractManager.bandOf(world.game, plain, 1893).getMinimumSquad(),
                ContractManager.bandOf(world.game, arg, 1893).getMinimumSquad(), "1893 (amateur, before 1931) as before");
    }

    @Test
    void anEnglishClubOutsideTheLeagueKeepsItsBand() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        world.game.setGameDate(LocalDateTime.of(1965, 9, 1, 12, 0));
        Club eng = world.club(0);
        eng.setCountry(DatabaseLoader.getInstance().getCountryByDataId("england"));
        Club arg = argentine(world.club(1));
        String before = ContractManager.bandOf(world.game, eng, 1965).getStanding();
        assertEquals(ContractBand.LEAGUE, ContractManager.bandOf(world.game, arg, 1965).getStanding());
        assertEquals(before, ContractManager.bandOf(world.game, eng, 1965).getStanding(),
                "the English club's standing is read as before");
    }
}
