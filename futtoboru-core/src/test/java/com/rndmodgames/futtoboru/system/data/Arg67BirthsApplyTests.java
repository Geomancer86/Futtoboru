package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * ARG67-BIRTHS-APPLY (D85): the researched births of RB3-ARG67-BIRTHS reach the 1967 start. Antonio Roma (two reads) is
 * born 1932-07-13 and is 34 on the Metropolitano's opening day, 3 March 1967; a one-read row stays unverified and says "low".
 */
@Tag("slow") // D111: 6 s, over the 2 s of a per-merge test
class Arg67BirthsApplyTests {

    @Test
    void romaIsBornIn1932AndIs34OnTheOpeningDay() {
        GameData data = GameData.loadDefault();
        assertFalse(data.getReport().hasErrors(), data.getReport().errorsText());
        DataRecord roma = data.get("person", "antonio-roma-boca-juniors-1967");
        assertNotNull(roma);
        assertEquals("1932-07-13", roma.str("born"));
        assertEquals("verified", roma.str("confidence"));
        assertEquals(34, ChronoUnit.YEARS.between(LocalDate.parse(roma.str("born")), LocalDate.of(1967, 3, 3)));
    }

    @Test
    void aOneReadRowKeepsItsLowConfidence() {
        GameData data = GameData.loadDefault();
        DataRecord man = data.get("person", "raul-decaria-argentinos-juniors-1967");
        assertNotNull(man);
        assertEquals("1939-05-22", man.str("born"));
        assertEquals("unverified", man.str("confidence"), "one read is never verified");
        assertTrue(man.str("notes").contains("1939-05-22, low (one read)"), man.str("notes"));
    }
}
