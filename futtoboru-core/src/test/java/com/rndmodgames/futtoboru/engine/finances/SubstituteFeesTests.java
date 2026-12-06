package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.report.SubstituteWordsTests;

/**
 * SUB-06 (D73, ERA_RULES_1946_1966 6.1): the named man who did not come on is paid the unused substitute's fee, booked
 * in the club's book money (both clubs, D31); the man who came on is not; no bench, no fee.
 */
class SubstituteFeesTests {

    @Test
    void theUnusedSubstituteIsPaidAndBooked() {
        Club bolton = SubstituteWordsTests.bolton();
        Club charlton = SubstituteWordsTests.charlton();
        PlayerContract hill = new PlayerContract(112L, bolton.getId(), ContractType.PROFESSIONAL);
        bolton.addPlayerContract(hill);
        Match m = SubstituteWordsTests.peacockMatch(bolton, charlton);

        BigDecimal paid = SubstituteFees.book(m, bolton, charlton);

        assertEquals(0, paid.compareTo(SubstituteFees.RULE_FEE_POUNDS), "one unused man, the rule fee");
        assertEquals(0, bolton.getClubBalance().compareTo(new BigDecimal("1000.00").subtract(paid)));
        assertEquals(0, bolton.getSeasonExpenditure().compareTo(paid));
        assertEquals(0, bolton.getMonthExpenditure().compareTo(paid));
        assertEquals(0, hill.getTotalBonusesPaid().compareTo(paid), "on his contract's bonuses paid");
        assertEquals(0, charlton.getClubBalance().compareTo(new BigDecimal("1000.00")),
                "Peacock came on: an appearance, no fee");
    }

    @Test
    void hisContractFeeWinsAndAnAmateurTakesNone() {
        Club bolton = SubstituteWordsTests.bolton();
        PlayerContract pro = new PlayerContract(112L, bolton.getId(), ContractType.PROFESSIONAL);
        pro.setUnusedSubstituteFee(new BigDecimal("5.50"));
        assertEquals(0, SubstituteFees.feeOf(bolton, pro).compareTo(new BigDecimal("5.50")));
        PlayerContract amateur = new PlayerContract(112L, bolton.getId(), ContractType.AMATEUR);
        assertEquals(0, SubstituteFees.feeOf(bolton, amateur).signum());
        assertEquals(0, SubstituteFees.feeOf(bolton, null).compareTo(SubstituteFees.RULE_FEE_POUNDS),
                "a pound club books the rule money as it is");
    }

    @Test
    void noBenchNoFee() {
        Club bolton = SubstituteWordsTests.bolton();
        Club charlton = SubstituteWordsTests.charlton();
        Match m = SubstituteWordsTests.peacockMatch(bolton, charlton);
        m.setHomeSheet(SubstituteWordsTests.sheet(bolton, 101));
        m.setAwaySheet(SubstituteWordsTests.sheet(charlton, 1));
        assertEquals(0, SubstituteFees.book(m, bolton, charlton).signum());
        assertEquals(0, bolton.getClubBalance().compareTo(new BigDecimal("1000.00")));
    }
}
