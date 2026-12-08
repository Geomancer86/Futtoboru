package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.report.SubstituteWordsTests;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/** FIX-SUBFEE-MN (D31): rule money reaches an Argentine ledger once (hundreds of m$n), an English one stays pounds. */
class FixSubFeeMnTests extends BaseTest {

    @AfterEach
    void reset() {
        BookMoney.useDay(null);
    }

    @Test
    void anArgentineFeeIsInThousandsOfPesosAtMostAndAFriendlyPaysNone() {
        BookMoney.useDay(LocalDate.of(1965, 1, 15));
        Club bolton = SubstituteWordsTests.bolton();
        bolton.setCountry(DatabaseLoader.getInstance().getCountryByDataId("argentina"));
        bolton.setBookCurrency("ars-mn");
        BigDecimal fee = SubstituteFees.feeOf(bolton, null);
        assertTrue(fee.compareTo(new BigDecimal("500")) > 0 && fee.compareTo(new BigDecimal("5000")) < 0,
                "3 pounds is ~1,445 m$n, not " + fee);

        Club charlton = SubstituteWordsTests.charlton();
        Match m = SubstituteWordsTests.peacockMatch(bolton, charlton);
        m.setMatchType(Match.FRIENDLY_MATCH);
        assertEquals(0, SubstituteFees.book(m, bolton, charlton).signum(), "no sourced bench rule in a friendly");
        m.setMatchType(Match.LEAGUE_MATCH);
        assertEquals(0, SubstituteFees.book(m, bolton, charlton).compareTo(fee), "a league match pays the rule fee once");
    }

    @Test
    void anEnglishFeeIsPoundsUnchanged() {
        Club bolton = SubstituteWordsTests.bolton();
        assertEquals(0, SubstituteFees.feeOf(bolton, null).compareTo(SubstituteFees.RULE_FEE_POUNDS));
    }
}
