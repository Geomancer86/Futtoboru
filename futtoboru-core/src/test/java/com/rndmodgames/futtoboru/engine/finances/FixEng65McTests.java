package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.CompetitionKind;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.contracts.StartingTerms;

/** FIX-ENG65MC: a continental tie never sells under the club's League price; a club with no pack bill keeps the band's ask */
class FixEng65McTests extends BaseTest {

    /** ENG65MC-03 */
    @Test
    void aContinentalTieSellsAtLeastAtTheLeaguePrice() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = world.club(0);
        LocalDate day = LocalDate.of(1965, 10, 2);
        Match tie = world.leagueMatch(home, world.club(1));
        tie.setMatchType(Match.CUP_MATCH);
        tie.setMatchDateTime(day.atTime(19, 0));
        tie.setCompetitionKind(CompetitionKind.CONTINENTAL);
        ClubEconomy economy = ClubEconomies.of(world.game, home, day);
        BigDecimal league = GatePrice.kindTablePounds(home, economy, Match.LEAGUE_MATCH, false, day);
        if (league == null) {
            league = ClubEconomy.pounds(GatePrice.pence(home, economy, Match.LEAGUE_MATCH));
        }
        BigDecimal price = GatePrice.salePounds(world.game, home, economy, tie, day);
        assertTrue(price.compareTo(league) >= 0, "continental " + price + " v league " + league);
    }

    /** ENG65MC-01: a club without a pack bill gets the band's own ask */
    @Test
    void aClubWithoutAPackBillKeepsTheBandsAsk() {
        Club club = new Club();
        Player p = new Player();
        ContractBand band = ContractBand.defaults().get(0);
        LocalDate day = LocalDate.of(1965, 10, 2);
        assertEquals(0, com.rndmodgames.futtoboru.engine.contracts.ContractTerms.askingWage(p, band, day)
                .compareTo(StartingTerms.askNear(club, p, band, day)));
        assertTrue(StartingTerms.MIN_OWN_ASK >= 0.85 && StartingTerms.MIN_OWN_ASK < 1.0);
    }

    /** ENG65MC-04: a club holding many weeks of its bill bids more often, to a cap; a poor club keeps the flat chance */
    @Test
    void aRichClubBidsMoreOftenUpToACap() {
        Club club = new Club();
        for (long i = 0; i < 4; i++) {
            com.rndmodgames.futtoboru.data.PlayerContract pc = new com.rndmodgames.futtoboru.data.PlayerContract(i, 1L, 2);
            pc.setWeeklyWage(BigDecimal.TEN);
            pc.setWeeklyExpenses(BigDecimal.ZERO);
            pc.setIsActive(true);
            club.addPlayerContract(pc);
        }
        club.setClubBalance(new BigDecimal("400")); // 10 weeks
        assertEquals(1.0, com.rndmodgames.futtoboru.engine.recruitment.AiOffers.richFactor(club));
        club.setClubBalance(new BigDecimal("2400")); // 60 weeks
        double mid = com.rndmodgames.futtoboru.engine.recruitment.AiOffers.richFactor(club);
        assertTrue(mid > 1.0 && mid < 4.0, "60 weeks " + mid);
        club.setClubBalance(new BigDecimal("400000"));
        assertEquals(4.0, com.rndmodgames.futtoboru.engine.recruitment.AiOffers.richFactor(club));
    }
}
