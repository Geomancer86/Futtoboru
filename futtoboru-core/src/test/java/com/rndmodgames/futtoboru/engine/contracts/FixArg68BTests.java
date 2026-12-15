package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.finances.ClubBooksTests;
import com.rndmodgames.futtoboru.game.Futtoboru;

/**
 * FIX-ARG68-B: ARG68-03 a placeholder continental entrant is no employer or source in any market; ARG68-09 a man's
 * ask at a small club stops at what the club's means carry, so the committee's cut offers are no longer refusals.
 */
class FixArg68BTests extends BaseTest {

    private static final LocalDate MAY_DAY = ClubBooksTests.MAY_DAY;

    private EngineTestWorld world;
    private Club small;

    @BeforeEach
    void setUp() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 4);
        small = world.club(1);
        FollowAdviceTests.squad(world, small, 16);
    }

    @Test
    void aPlaceholderEntrantIsInNoMarket() {
        Club fake = world.club(2);
        assertTrue(ContractManager.uniqueClubs(world.game).contains(fake));
        fake.setPlaceholderEntrant(true);
        assertFalse(ContractManager.uniqueClubs(world.game).contains(fake), "no trainer, staff or player market");
    }

    @Test
    void aSmallClubsMenAskNoMoreThanItsMeansCarry() {
        ClubBooksTests.booked(small, 50, 0, 8, 1); // a bill of 8 a playing week, a healthy year
        small.setClubBalance(BigDecimal.valueOf(50));
        ContractBand wide = ContractBand.defaults().get(0);
        ContractBand mine = StartingTerms.meansBand(world.game, small, wide, 1889, MAY_DAY);
        BigDecimal means = StartingTerms.engagingMeans(world.game, small, 1889, MAY_DAY);
        double cap = means.doubleValue() / wide.getSquadSize() * StartingTerms.MEANS_ASK_MULTIPLE;
        assertTrue(ContractBand.shillings(mine.getSeasonWageMax()) <= Math.max(
                StartingTerms.minWageShillings(small), Math.floor(cap * 20)), "ask band cut to the means");
        assertTrue(mine.getSeasonWageMax().compareTo(wide.getSeasonWageMax()) <= 0);
        CommitteeView view = CommitteeView.of(world.game, Futtoboru.randomOf(application), small,
                ContractManager.endingOf(small, 1888), 1888, MAY_DAY);
        for (CommitteeView.Choice c : view.choices()) {
            if (c.keep() && !c.contract().isAmateur()) {
                assertTrue(c.asking().compareTo(mine.getSeasonWageMax()) <= 0, "his ask is inside the means band");
            }
        }
        assertTrue(StartingTerms.meansBand(world.game, small, wide, 1889, null) == wide, "no day, same band");
    }

    /** FIX-JUJ-B (JUJ-01): a squad whose every man asks the cap costs no more than the means (it was 2x: 1.2 times the receipts) */
    @Test
    void aSquadAllAskingTheCapCostsNoMoreThanTheMeans() {
        ClubBooksTests.booked(small, 50, 0, 8, 1);
        small.setClubBalance(BigDecimal.valueOf(50));
        ContractBand wide = ContractBand.defaults().get(0);
        BigDecimal means = StartingTerms.engagingMeans(world.game, small, 1889, MAY_DAY);
        ContractBand mine = StartingTerms.meansBand(world.game, small, wide, 1889, MAY_DAY);
        double squadAtCap = mine.getSeasonWageMax().doubleValue() * wide.getSquadSize();
        double least = StartingTerms.minWageShillings(small) / 20.0 * wide.getSquadSize();
        assertTrue(squadAtCap <= Math.max(means.doubleValue(), least) + 0.05 * wide.getSquadSize(),
                "squad at cap " + squadAtCap + " against means " + means);
    }
}
