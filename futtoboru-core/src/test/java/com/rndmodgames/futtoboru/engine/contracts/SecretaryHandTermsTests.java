package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.PlayerContract;

/** CAREER-04b: the club secretary's negotiating moves a man's odds, the same for any secretary, never a cause. */
class SecretaryHandTermsTests {

    private static Person man(int negotiating) {
        Person p = new Person();
        p.craft().setNegotiating(negotiating);
        return p;
    }

    private static ContractTerms.Odds base() {
        PlayerContract c = new PlayerContract(1L, 2L, ContractType.PROFESSIONAL);
        c.setWeeklyWage(ContractBand.ofShillings(35));
        c.setSummerWage(ContractBand.ofShillings(12));
        BigDecimal ask = ContractBand.ofShillings(35);
        return ContractTerms.odds(c, ContractBand.ofShillings(30), ContractBand.ofShillings(12), ask, 25,
                ContractTerms.Standing.NEUTRAL);
    }

    @Test
    void betterNegotiatingGivesBetterOddsAndTheStartLevelChangesNothing() {
        ContractTerms.Odds b = base();
        assertSame(b, ContractTerms.withHand(b, man(6)));
        assertSame(b, ContractTerms.withHand(b, null));
        double good = ContractTerms.withHand(b, man(18)).chance();
        double mid = ContractTerms.withHand(b, man(10)).chance();
        double green = ContractTerms.withHand(b, man(3)).chance();
        assertTrue(good > mid && mid > b.chance() && b.chance() > green);
    }

    @Test
    void anAiSecretaryGetsTheSameTermAndTheTermIsNoCause() {
        ContractTerms.Odds b = base();
        ContractTerms.Odds a = ContractTerms.withHand(b, man(3));
        ContractTerms.Odds c = ContractTerms.withHand(b, man(3));
        assertEquals(a.chance(), c.chance(), 0.0);
        assertTrue(a.terms().get(ContractTerms.TERM_HAND) < 0);
        assertEquals(b.cause(), a.cause(), "a green hand is never the reason named");
        assertNotEquals(b.chance(), a.chance());
    }
}
