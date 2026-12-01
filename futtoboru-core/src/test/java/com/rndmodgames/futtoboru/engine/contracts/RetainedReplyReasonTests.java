package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.PlayerContract;

/** RET-01: why a man refused the retained list's terms: he wants so much more, or he has terms elsewhere. */
class RetainedReplyReasonTests {

    private static PlayerContract pro() {
        PlayerContract c = new PlayerContract(1L, 2L, ContractType.PROFESSIONAL);
        c.setWeeklyWage(ContractBand.ofShillings(30));
        return c;
    }

    private static BigDecimal s(int shillings) {
        return ContractBand.ofShillings(shillings);
    }

    @Test
    void belowHisAskHeWantsTheDifference() {
        PlayerContract c = pro();
        assertEquals(5, ContractTerms.wantsMore(c, s(30), null, s(35)));
        assertEquals(ContractTerms.REFUSED_WAGE, ContractTerms.refusalReason(c, s(30), null, s(35)));
        assertEquals(1, ContractTerms.wantsMore(c, s(34), null, s(35)));
    }

    @Test
    void fairTermsRefusedMeanTermsElsewhere() {
        PlayerContract c = pro();
        assertEquals(0, ContractTerms.wantsMore(c, s(35), null, s(35)));
        assertEquals(ContractTerms.REFUSED_ELSEWHERE, ContractTerms.refusalReason(c, s(40), null, s(35)));
    }

    @Test
    void theReasonIsClearedWithTheList() {
        PlayerContract c = pro();
        c.setRefusalReason(ContractTerms.REFUSED_WAGE);
        c.clearRetainedList();
        assertNull(c.getRefusalReason());
    }
}
