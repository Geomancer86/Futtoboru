package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.contracts.RetainedAdvice.Verdict;
import com.rndmodgames.futtoboru.engine.finances.ClubBooksTests;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FIX-LINDEBT2 (D31): a committee whose last year of books leaves nothing for even the least wage (receipts less rent,
 * ground, staff, admin and fares, less the debt to pay down) pays no professional: it keeps its men and engages new
 * ones on amateur terms (expenses only). Before it such a club (Linfield: rent and running costs against ~£250 of
 * gates) kept men at the least wage on the overdraft and slid deeper every season.
 */
class BooksBareTests extends BaseTest {

    private static final LocalDate MAY_DAY = ClubBooksTests.MAY_DAY;

    private EngineTestWorld world;
    private Club ai;

    @BeforeEach
    void setUp() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 4);
        ai = world.club(1);
        FollowAdviceTests.squad(world, ai, 16);
    }

    private void confidence(Club club, int confidence) {
        ClubCommittee c = new ClubCommittee();
        c.setConfidence(confidence);
        club.setCommittee(c);
    }

    /** a year that lost far more than the men were paid, ending in debt: the books carry no wage */
    private void broke(Club club) {
        ClubBooksTests.booked(club, 0, -400, 5, 0);
        club.setClubBalance(new BigDecimal("-400"));
    }

    @Test
    void booksThatCarryNoWageAreBareOthersAreNot() {
        assertFalse(StartingTerms.booksBare(ai, 1889, MAY_DAY), "no year of books: never bare (a first season)");
        Club paying = world.club(2);
        ClubBooksTests.booked(paying, 50, 0, 4, 1);
        paying.setClubBalance(BigDecimal.valueOf(50));
        assertFalse(StartingTerms.booksBare(paying, 1889, MAY_DAY), "a year that paid its way");
        broke(ai);
        assertTrue(StartingTerms.booksBare(ai, 1889, MAY_DAY), "a year that lost more than it paid the men");
        assertFalse(StartingTerms.booksBare(null, 1889, MAY_DAY));
        assertFalse(StartingTerms.booksBare(ai, 1889, null));
    }

    @Test
    void theCommitteeKeepsItsProfessionalsOnExpensesOnlyAndSaysWhy() {
        broke(ai);
        CommitteeView view = CommitteeView.of(world.game, Futtoboru.randomOf(application), ai,
                ContractManager.endingOf(ai, 1888), 1888, MAY_DAY);
        int onExpenses = 0;
        for (CommitteeView.Choice c : view.choices()) {
            if (!c.keep() || c.contract().isAmateur()) {
                continue;
            }
            assertEquals(0, BigDecimal.ZERO.compareTo(c.wage()), "no wage offered");
            assertEquals(0, BigDecimal.ZERO.compareTo(c.summer()), "no summer pay");
            assertTrue(c.onExpenses());
            onExpenses++;
        }
        assertTrue(onExpenses > 0, "the squad has professionals the committee keeps");
        // the advice reads it in words: keep on expenses only, the books carry no wage
        String line = AdviceWords.verdict(Verdict.KEEP_IF_CHEAP, BigDecimal.ZERO);
        assertEquals(LanguageModLoader.getValue(AdviceWords.ON_EXPENSES), line);
        assertFalse(line.contains("{") || line.contains("retained_"), "in words, no raw key: " + line);
        assertTrue(AdviceWords.allKeys().contains(AdviceWords.ON_EXPENSES));
    }

    @Test
    void aClubWithBooksToSpareStillOffersWages() {
        ClubBooksTests.booked(ai, 50, 0, 4, 1);
        ai.setClubBalance(BigDecimal.valueOf(50));
        CommitteeView view = CommitteeView.of(world.game, Futtoboru.randomOf(application), ai,
                ContractManager.endingOf(ai, 1888), 1888, MAY_DAY);
        for (CommitteeView.Choice c : view.choices()) {
            if (c.keep() && !c.contract().isAmateur()) {
                assertFalse(c.onExpenses());
                assertTrue(ContractBand.shillings(c.wage()) >= StartingTerms.MIN_WAGE_SHILLINGS);
            }
        }
    }

    @Test
    void aTrustedSecretaryFollowingHisTrainerStillOffersNoWage() {
        broke(ai);
        confidence(ai, AiRetainedList.TRUST_FROM + 10);
        AiRetainedList.Decision d = AiRetainedList.decide(world.game, Futtoboru.randomOf(application), ai,
                ContractManager.endingOf(ai, 1888), 1888, MAY_DAY);
        assertEquals(AiRetainedList.Followed.TRAINER, d.followed());
        int kept = 0;
        for (PlayerContract c : ContractManager.endingOf(ai, 1888)) {
            if (c.getRetain() == PlayerContract.Retain.RETAINED && !c.isAmateur()) {
                assertEquals(0, BigDecimal.ZERO.compareTo(c.getOfferedWage()), "kept on expenses only");
                assertTrue(ContractManager.keptOnExpenses(c));
                kept++;
            }
        }
        assertTrue(kept > 0);
    }

    @Test
    void aProfessionalKeptOnExpensesIsRenewedAsAnAmateur() {
        PlayerContract old = new PlayerContract();
        old.setId(1L);
        old.setPlayerId(2L);
        old.setClubId(ai.getId());
        old.setContractType(ContractType.PROFESSIONAL);
        old.setWeeklyWage(ContractBand.ofShillings(5));
        old.setRetain(PlayerContract.Retain.RETAINED);
        old.setOfferedWage(BigDecimal.ZERO);
        old.setOfferedSummerWage(BigDecimal.ZERO);
        ContractBand band = ContractManager.bandOf(world.game, ai, 1889);
        LocalDateTime start = ContractCalendar.nextSeasonStart(ai, 1888);
        PlayerContract renewed = world.engine.getContractManager().renew(old, band, 1889, start);
        assertTrue(renewed.isAmateur());
        assertEquals(0, BigDecimal.ZERO.compareTo(renewed.getWeeklyWage()));
        assertEquals(0, band.getAmateurExpenses().compareTo(renewed.getWeeklyExpenses()));
        // a professional offered a wage stays one
        old.setOfferedWage(ContractBand.ofShillings(5));
        assertFalse(ContractManager.keptOnExpenses(old));
        assertFalse(world.engine.getContractManager().renew(old, band, 1889, start).isAmateur());
    }

    /** the 1 May rollover: a broke AI club ends with no professional it engaged or renewed at a wage */
    @Test
    void atTheRolloverABrokeClubPaysNoNewProfessional() {
        broke(ai);
        confidence(ai, AiRetainedList.TRUST_FROM - 10);
        java.util.Set<Long> before = new java.util.HashSet<>();
        for (PlayerContract c : ai.getPlayerContracts()) {
            before.add(c.getId());
        }
        LocalDateTime may = LocalDateTime.of(1889, 5, 1, 4, 0);
        world.game.setGameDate(may);
        world.engine.getContractManager().afterDay(may);
        int fresh = 0;
        for (PlayerContract c : ai.getPlayerContracts()) {
            if (!before.contains(c.getId())) {
                fresh++;
                assertTrue(c.isAmateur(), "renewed or engaged on expenses only: " + c.getWeeklyWage());
            }
        }
        assertTrue(fresh > 0, "the committee kept or engaged men");
    }
}
