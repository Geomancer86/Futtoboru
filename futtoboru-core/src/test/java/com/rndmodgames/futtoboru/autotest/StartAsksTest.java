package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ECO88-01 (FIX-RED-1213, D31): on day one no professional of the player's club or an AI club is short of the wage he
 * asked: he signed the terms he starts on (after the start's cut to the means, or a pack's wage bill), so his ask for
 * that engagement is that wage. Before it 1888 men read 0.36 of an ask the band set afresh and lost spirits weekly.
 */
@Tag("slow")
class StartAsksTest extends BaseTest {

    @AfterAll
    static void finish() {
        Career1965.finish();
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void preston1888StartsWithNoManWageShort() {
        SaveGame g = PlayerBot.newGame(1888L, new PlayerBot.Strategy()).game();
        assertNoneShort(g, "preston-north-end");
    }

    @Test
    void liverpool1965StartsWithNoManWageShort() {
        SaveGame g = Career1965.start().game;
        assertNoneShort(g, "liverpool");
    }

    /**
     * ECO88-01 (L4-01): a 1965 start opens on 1 April and plays the close season (the committee in charge, D82's
     * opening-day start) to the 21 August opening: the Fourth Division's Lincoln, and every English club with it, reach
     * the opening day solvent. Before it Lincoln's generated GBP 5,000 was gone by August.
     */
    @Test
    void lincoln1965ReachesTheOpeningDaySolvent() {
        SaveGame g = Career1965.start(Career1965.SEASON, "england", "lincoln-city", java.util.List.of("england"), false)
                .game;
        Club lincoln = g.getCurrentClub();
        System.out.println("ECO88 Lincoln on " + g.getGameDate() + " balance " + lincoln.getClubBalance()
                + " summer bill " + com.rndmodgames.futtoboru.engine.contracts.ContractTerms.wageBill(lincoln, true));
        List<String> broke = new ArrayList<>();
        for (Club c : g.getAllClubs()) {
            if (c != null && c.getClubBalance() != null && c.getCountry() != null
                    && "england".equals(c.getCountry().getDataId()) && c.getClubBalance().signum() < 0) {
                broke.add(c.getDataId() + " " + c.getClubBalance());
            }
        }
        assertTrue(lincoln.getClubBalance().signum() >= 0, "Lincoln on " + g.getGameDate() + ": " + lincoln.getClubBalance());
        LocalDate day = g.getGameDate().toLocalDate();
        LocalDate opening = com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar.forDate(day, "england").leagueOpening();
        if (opening.isAfter(day)) { // an April start: the summer still to cross, its pay week by week in hand
            java.math.BigDecimal balance = lincoln.getClubBalance();
            int weeks = 0;
            for (LocalDate week = day; week.isBefore(opening); week = week.plusWeeks(1)) {
                weeks++;
                for (PlayerContract k : lincoln.getPlayerContracts()) {
                    balance = balance.subtract(com.rndmodgames.futtoboru.engine.contracts.ContractTerms
                            .weeklyPay(lincoln, k, week));
                }
                assertTrue(balance.signum() >= 0, "Lincoln's pay to " + week + " leaves " + balance);
            }
            assertTrue(weeks >= 18, "1 April to the August opening: " + weeks + " weeks");
            assertTrue(lincoln.getClubBalance().compareTo(com.rndmodgames.futtoboru.engine.contracts.ContractTerms
                    .wageBill(lincoln, true).multiply(java.math.BigDecimal.valueOf(weeks))) >= 0,
                    "the summer's pay in hand: " + lincoln.getClubBalance());
        }
        assertTrue(broke.isEmpty(), "in debt on " + g.getGameDate() + ": " + broke);
    }

    private static void assertNoneShort(SaveGame g, String playerClub) {
        LocalDate day = g.getGameDate().toLocalDate();
        List<String> shortMen = new ArrayList<>();
        int pros = 0;
        boolean sawPlayer = false;
        for (Club c : g.getAllClubs()) {
            if (c == null || c.getPlayers() == null) {
                continue;
            }
            sawPlayer |= playerClub.equals(c.getDataId());
            for (Player p : c.getPlayers()) {
                PlayerContract k = c.getContractForPlayer(p.getId());
                if (k == null || k.isAmateur()) {
                    continue;
                }
                double ratio = Spirits.wageRatio(g, c, p, day);
                if (Double.isNaN(ratio)) {
                    continue;
                }
                pros++;
                if (ratio < 1.0) {
                    shortMen.add(c.getDataId() + "/" + p.getId() + " " + String.format("%.2f", ratio));
                }
            }
        }
        assertTrue(sawPlayer, playerClub);
        assertTrue(pros > 50, "professionals read: " + pros);
        assertTrue(shortMen.isEmpty(), shortMen.size() + " of " + pros + " short on day one: "
                + shortMen.subList(0, Math.min(10, shortMen.size())));
    }
}
