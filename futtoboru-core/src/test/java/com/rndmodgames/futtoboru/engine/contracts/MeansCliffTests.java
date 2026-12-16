package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.finances.ClubBooksTests;

/** FIX-MEANS-CLIFF (D31): a wage bill a little over the club's means shrinks what its men ask a little, not by half. */
class MeansCliffTests extends BaseTest {

    private EngineTestWorld world;
    private Club club;

    @BeforeEach
    void setUp() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 4);
        club = world.club(1);
        FollowAdviceTests.squad(world, club, 16);
        club.setStadium(null); // its means are last year's books
        ClubBooksTests.booked(club, 50000, 0, 3000, 3000);
        club.setClubBalance(BigDecimal.valueOf(50000));
    }

    /** the top of the ask band when the bill is {@code share} of the means, one man in three on double pay */
    private double top(double share) {
        BigDecimal means = StartingTerms.engagingMeans(world.game, club, 1889, ClubBooksTests.MAY_DAY);
        assertTrue(means.doubleValue() > 100, "means large enough that shillings do not round the answer: " + means);
        int men = 0;
        double units = 0;
        for (PlayerContract c : club.getPlayerContracts()) {
            units += men++ % 3 == 0 ? 2 : 1;
        }
        men = 0;
        for (PlayerContract c : club.getPlayerContracts()) {
            c.setContractType(com.rndmodgames.futtoboru.data.ContractType.PROFESSIONAL);
            c.setIsActive(true);
            c.setWeeklyWage(BigDecimal.valueOf(means.doubleValue() * share / units * (men++ % 3 == 0 ? 2 : 1)));
        }
        assertEquals(means.doubleValue(), StartingTerms.engagingMeans(world.game, club, 1889, ClubBooksTests.MAY_DAY)
                .doubleValue(), 0.5, "the means do not follow the wages set here");
        ContractBand wide = ContractBand.defaults().get(0);
        wide.setSeasonWageMax(BigDecimal.valueOf(50000));
        wide.setSeasonWageUncapped(true); // no maximum wage: the club's own best man is the scale
        return StartingTerms.meansBand(world.game, club, wide, 1889, ClubBooksTests.MAY_DAY).getSeasonWageMax().doubleValue();
    }

    @Test
    void aBillJustOverTheMeansShrinksTheTopOfTheBandALittle() {
        double under = top(0.99);
        double over = top(1.01);
        double tenOver = top(1.10);
        double far = top(3.0);
        System.out.println("MEANS-CLIFF " + under + " " + over + " " + tenOver + " " + far);
        assertTrue(under > 100 && under < 50000, "the means, not the band, set the top: " + under);
        assertTrue(over >= under * 0.93 && over <= under * 1.05, "no cliff at the means: " + under + " then " + over);
        assertTrue(tenOver >= under * 0.85, "ten in the hundred over: " + tenOver + " of " + under);
        assertTrue(far <= under * 1.05, "far over, his ask does not grow with the bill: " + far);
    }
}
