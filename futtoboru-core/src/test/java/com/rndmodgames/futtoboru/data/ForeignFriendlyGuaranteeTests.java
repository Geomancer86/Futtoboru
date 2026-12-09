package com.rndmodgames.futtoboru.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.temporal.FriendlyReach;

/**
 * ECO65-PH3 (RP-31e): a foreign side's guarantee at a Division 3 home club is Exeter City's printed 650 pounds, a Division 1
 * club's is larger, a home-nations visitor takes a share of it, and a club without its own figure keeps the standing's row.
 */
class ForeignFriendlyGuaranteeTests {

    /** the data's friendlyReach groups (countries.json), as DatabaseLoader installs them */
    @BeforeAll
    static void groups() {
        FriendlyReach.install(Map.of("england", "british-isles", "scotland", "british-isles", "wales", "british-isles",
                "ireland", "british-isles", "republic-of-ireland", "british-isles"));
    }

    private static ClubEconomy row() {
        ClubEconomy e = new ClubEconomy();
        e.setStanding("league");
        e.setFriendlyGuarantee(500);
        e.setDomesticGuaranteeShare(0.1);
        return e;
    }

    private static Club club(String country, Integer shillings) {
        Club c = new Club();
        Country k = new Country();
        k.setDataId(country);
        c.setCountry(k);
        if (shillings != null) {
            c.setForeignGuarantee(BigDecimal.valueOf(shillings));
        }
        return c;
    }

    @Test
    void aForeignSideAtADivisionThreeClubTakesSixHundredAndFifty() {
        Club exeter = club("england", 13_000);
        Club slovan = club("czechoslovakia", null);
        assertEquals(13_000, row().guaranteeAt(exeter, slovan));
        assertEquals(0, new BigDecimal("650.00").compareTo(row().visitorsTake(BigDecimal.valueOf(300), exeter, slovan)));
    }

    @Test
    void aDivisionOneClubPaysMoreAndAHomeNationsSideLess() {
        Club exeter = club("england", 13_000);
        Club everton = club("england", 21_520);
        Club slovan = club("czechoslovakia", null);
        Club celtic = club("scotland", null);
        assertTrue(row().guaranteeAt(everton, slovan) > row().guaranteeAt(exeter, slovan));
        assertEquals(1_300, row().guaranteeAt(exeter, celtic), 0.001);
        assertTrue(row().guaranteeAt(exeter, club("england", null)) < row().guaranteeAt(exeter, slovan));
    }

    @Test
    void aClubWithoutItsOwnFigureKeepsTheVisitorsRow() {
        Club nonLeague = club("england", null);
        assertEquals(500, row().guaranteeAt(nonLeague, club("czechoslovakia", null)));
        assertEquals(500, row().guaranteeAt(null, club("czechoslovakia", null)));
    }
}
