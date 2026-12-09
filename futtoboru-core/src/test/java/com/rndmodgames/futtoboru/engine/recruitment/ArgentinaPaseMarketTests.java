package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.Libre;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ARGD-07 (D87, RES-ARG-PASE): Argentina's 1965-72 pase and the 1973 statute as market rows, honoured for the player's
 * club and the AI's alike: a contract end under the pase frees no one, no signing during the Nacional, an engagement
 * not registered by 1 February 1974+ leaves the man libre, 10% of a fee to the man (paid by the seller), loans at most
 * a year; England's markets unchanged.
 */
@org.junit.jupiter.api.Tag("slow") // a new game per test, ~12 s
class ArgentinaPaseMarketTests extends BaseTest {

    private static final LocalDate NACIONAL_1968 = LocalDate.of(1968, 10, 1);

    private SaveGame game;
    private Club mine;
    private Club seller;
    private Club otherAi;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        mine = game.getCurrentClub();
        List<Club> ai = ContractManager.uniqueClubs(game).stream()
                .filter(c -> c != mine && c.getPlayers().size() > 12).toList();
        seller = ai.get(0);
        otherAi = ai.get(1);
        Country arg = new Country();
        arg.setDataId("argentina");
        seller.setCountry(arg);
        otherAi.setCountry(arg);
        mine.setCountry(arg);
    }

    /** the 1968 Nacional's edition as SplitYear makes it: its own first and last day */
    private void nacional1968() {
        Competition nacional = new Competition();
        nacional.setDataId("argentine-nacional");
        CompetitionEdition e = new CompetitionEdition();
        e.setStartDate(LocalDate.of(1968, 9, 6).atStartOfDay());
        e.setEndDate(LocalDate.of(1968, 12, 22).atTime(23, 0));
        nacional.setEditions(new ArrayList<>(List.of(e)));
        game.getAllLeagues().add(nacional);
    }

    private PlayerContract declined(Club club) {
        Player man = club.getPlayers().get(0);
        PlayerContract c = club.getContractForPlayer(man.getId());
        c.setRetain(PlayerContract.Retain.RETAINED);
        c.setAnswer(PlayerContract.Answer.DECLINED);
        return c;
    }

    @Test
    void a1966ContractEndInArgentinaDoesNotFreeHim() {
        PlayerContract c = declined(seller);
        if (c.isAmateur()) {
            c.setContractType(com.rndmodgames.futtoboru.data.ContractType.PROFESSIONAL);
        }
        assertEquals("market-argentina-1965", TransferMarkets.at("argentina", LocalDate.of(1966, 1, 1)).id());
        assertTrue(ContractManager.heldByRetain(game, seller, c, 1965), "held by the pase, not a free agent (AI club)");
        assertFalse(Libre.libre(seller, c, 1965, LocalDate.of(1966, 1, 1)), "no libre rule before 1973");
        PlayerContract mineC = declined(mine);
        if (mineC.isAmateur()) {
            mineC.setContractType(com.rndmodgames.futtoboru.data.ContractType.PROFESSIONAL);
        }
        assertTrue(ContractManager.heldByRetain(game, mine, mineC, 1965), "the player's club alike (D31)");
    }

    @Test
    void noSigningIsAcceptedDuringThe1968Nacional() {
        nacional1968();
        Player free = otherAi.getPlayers().get(otherAi.getPlayers().size() - 1);
        ContractManager.leave(game, otherAi, free, otherAi.getContractForPlayer(free.getId())); // a free man
        Player man = seller.getPlayers().get(0);
        assertTrue(TransferWindow.closed(game, mine, NACIONAL_1968));
        assertEquals(Signings.WHY_WINDOW, Signings.whyNot(game, mine, free, NACIONAL_1968), "the player's club");
        assertTrue(Signings.windowClosed(game, otherAi, free, NACIONAL_1968), "an AI club, the same call");
        com.rndmodgames.futtoboru.data.recruitment.Offer offer = Signings.draft(game, mine, free, NACIONAL_1968.atTime(10, 0));
        assertEquals(Signings.WINDOW_CLOSED, Signings.send(game, mine, offer, NACIONAL_1968.atTime(10, 0),
                RandomSource.seeded(1L)));
        assertNull(AiOffers.bid(game, otherAi, NACIONAL_1968.atTime(10, 0), RandomSource.seeded(2L), RandomSource.seeded(3L)),
                "no AI bid while the window is closed");
        assertNotNull(Loans.whyNot(game, seller, otherAi, man, NACIONAL_1968), "no loan either (none before 1973)");
        assertFalse(TransferWindow.closed(game, mine, LocalDate.of(1968, 12, 23)), "open again after its last day");
        assertFalse(TransferWindow.closed(game, mine, LocalDate.of(1968, 9, 5)), "open before its first day");
    }

    @Test
    void an1974ContractNotRegisteredByTheFirstOfFebruaryLeavesHimLibre() {
        PlayerContract c = declined(seller);
        LocalDate day = Libre.day(seller, 1974);
        assertNotNull(day);
        assertEquals(2, day.getMonthValue());
        assertEquals(1, day.getDayOfMonth());
        c.setOfferSentDate(day.plusDays(5).atStartOfDay());
        assertTrue(Libre.libre(seller, c, 1974, day.plusDays(5)), "registered after the day: libre");
        c.setOfferSentDate(day.minusDays(20).atStartOfDay());
        assertFalse(Libre.libre(seller, c, 1974, day.minusDays(20)), "registered in time: held by the offer");
        c.setRetain(null);
        assertTrue(Libre.libre(seller, c, 1974, day.minusDays(20)), "never registered: libre");
        PlayerContract renewed = new PlayerContract();
        renewed.setWeeklyWage(new BigDecimal("10"));
        assertTrue(Libre.afterHeldRenewal(seller, renewed, day));
        int weekly = BookMoney.enginePence(seller, 10 * 240);
        assertEquals((int) Math.round(weekly * 52.0 * 3 / 240) * 240, renewed.getTribunalFeePence(),
                "a rival pays three times the offered annual pay");
        assertTrue(renewed.isOpenToOffers());
    }

    @Test
    void theManGetsTenPercentOfAFeePaidByTheSeller() {
        LocalDate y1974 = LocalDate.of(1974, 6, 1);
        TransferTerms.Share s = TransferTerms.share(otherAi, seller, y1974, 100_000);
        assertSame(seller, s.payer());
        assertEquals(10_000, s.pence());
        assertEquals(0, TransferTerms.share(otherAi, seller, LocalDate.of(1968, 6, 1), 100_000).pence(),
                "no share under the pase rows");
    }

    @Test
    void aLoanRunsAtMostAYearFrom1973() {
        LocalDate y1974 = LocalDate.of(1974, 4, 1);
        assertEquals(12, TransferMarkets.at("argentina", y1974).loanMaxMonths());
        LocalDate back = Loans.returnDay(seller, y1974);
        assertFalse(back.isAfter(y1974.plusYears(1)), "cesion temporaria: at most one year");
        assertNull(TransferMarkets.at("argentina", LocalDate.of(1968, 4, 1)).loanMaxMonths());
    }

    @Test
    void englandIsUnchanged() {
        nacional1968();
        Country england = new Country();
        england.setDataId("england");
        otherAi.setCountry(england);
        seller.setCountry(england);
        for (LocalDate d : List.of(LocalDate.of(1966, 1, 1), NACIONAL_1968, LocalDate.of(1974, 6, 1))) {
            TransferMarkets.Market m = TransferMarkets.at("england", d);
            assertTrue(m.closedDuring().isEmpty());
            assertNull(m.libreBy());
            assertNull(m.loanMaxMonths());
            assertFalse(m.sellerPaysShare());
        }
        assertFalse(TransferWindow.closed(game, otherAi, NACIONAL_1968), "an English club ignores the Nacional");
        assertNull(Libre.day(otherAi, 1974));
        TransferTerms.Share s = TransferTerms.share(otherAi, seller, LocalDate.of(1974, 6, 1), 100_000);
        assertSame(otherAi, s.payer(), "England: the buyer pays the 5% (TRF-08)");
        assertEquals(TransferTerms.sharePence(otherAi, LocalDate.of(1974, 6, 1), 100_000), s.pence());
    }
}
