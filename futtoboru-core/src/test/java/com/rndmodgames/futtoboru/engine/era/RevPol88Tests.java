package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Office;

/** REV-POL88 (D89, D31): the election notice of a one-year term says "a year", never "1 years". */
class RevPol88Tests extends BaseTest {

    @Test
    void aOneYearTermIsNotOneYears() {
        Body fa = Meetings.data().body("fa");
        Office pres = Presidency.officeOf(fa);
        LocalDate day = LocalDate.of(1889, 1, 1);
        String one = OfficeHolders.newsLine(fa, pres, day, "A B", "C D", true, 1).getPlainTextMessage();
        assertFalse(one.contains("1 years"), one);
        assertTrue(one.contains("for a year"), one);
        String three = OfficeHolders.newsLine(fa, pres, day, "A B", "C D", false, 3).getPlainTextMessage();
        assertTrue(three.contains("for 3 years"), three);
    }
}
