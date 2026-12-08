package com.rndmodgames.futtoboru.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.function.Predicate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Person;

/** QM-01 (D82 Q-7): which quiet record marks show; plain decisions, no screen. */
class RecordMarksTest {

    private static Person man(String dataId) {
        Person p = new Person();
        p.setDataId(dataId);
        return p;
    }

    @Test
    void aGeneratedManGetsTheMarkARecordedManDoesNot() {
        Predicate<Person> madeUp = p -> "b-2".equals(p.getDataId());
        assertFalse(RecordMarks.generatedMan(man("a-1"), madeUp, true));
        assertTrue(RecordMarks.generatedMan(man("b-2"), madeUp, true));
        assertTrue(RecordMarks.generatedMan(man(null), madeUp, true));
    }

    @Test
    void theSwitchOffHidesEveryMark() {
        Predicate<Person> madeUp = p -> true;
        assertFalse(RecordMarks.generatedMan(man(null), madeUp, false));
        assertFalse(RecordMarks.notConfirmed("placeholder", false));
        assertFalse(RecordMarks.capacityEstimated(null, null, false));
        assertNull(RecordMarks.menLine(new RecordMarks.Men(15, 20), false));
    }

    @Test
    void aClubCountsItsMenFromTheRecord() {
        Predicate<Person> madeUp = p -> "b-2".equals(p.getDataId());
        RecordMarks.Men men = RecordMarks.men(List.of(man("a-1"), man("a-2"), man("b-2"), man(null)), madeUp);
        assertEquals(new RecordMarks.Men(2, 4), men);
        assertNull(RecordMarks.menLine(new RecordMarks.Men(0, 0), true), "no men, no line");
    }

    @Test
    void onlyPlaceholderOrUnverifiedRulesAreNotConfirmed() {
        assertTrue(RecordMarks.notConfirmed("placeholder", true));
        assertTrue(RecordMarks.notConfirmed("unverified", true));
        assertFalse(RecordMarks.notConfirmed("verified", true));
        assertFalse(RecordMarks.notConfirmed(null, true));
    }
}
