package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;

/**
 * FIX-NAC67-I (NAC67-25): a small interior club of the 1967 start opens on a wage bill its gates and dues carry, not on
 * the m$n 9.52M a year band median of a Primera B side (San Martin de Mendoza ended 1967 at m$n -8.2M). Books level:
 * the opening bill is a fraction of the median, and below what its own receipts allow; a sourced bill is untouched.
 */
@Tag("slow")
class FixNac67IMoneyTests {

    /** the band median every unsourced interior club of the pack shared before the fit (m$n a year) */
    private static final BigDecimal MEDIAN_YEARLY = new BigDecimal("9521000");

    @Test
    void aSmallInteriorClubOpensOnABillItsReceiptsCarry() {
        Career1965 run = Career1965.start("1967", "argentina", "racing-club-avellaneda", List.of("argentina"), false);
        try {
            Club mendoza = null;
            Club racing = null;
            for (Club c : run.game.getAllClubs()) {
                if ("San Martin (Mendoza)".equals(c.getName())) {
                    mendoza = c;
                }
                if ("Racing Club".equals(c.getName())) {
                    racing = c;
                }
            }
            assertNotNull(mendoza);
            BigDecimal yearly = ContractTerms.wageBill(mendoza, false).multiply(BigDecimal.valueOf(52));
            assertTrue(yearly.compareTo(MEDIAN_YEARLY.multiply(new BigDecimal("0.25"))) < 0,
                    "no longer the band median: m$n " + yearly);
            assertTrue(yearly.signum() > 0, "still a paid squad");
            // a start balance of the club's own stands (placeholder 2.645M), and Racing's sourced bill is untouched
            assertEquals(0, new BigDecimal("2645000").compareTo(mendoza.getClubBalance()));
            assertNotNull(racing);
            assertTrue(ContractTerms.wageBill(racing, false).multiply(BigDecimal.valueOf(52))
                    .compareTo(new BigDecimal("30000000")) > 0, "Racing keeps its bill");
        } finally {
            Career1965.finish();
        }
    }
}
