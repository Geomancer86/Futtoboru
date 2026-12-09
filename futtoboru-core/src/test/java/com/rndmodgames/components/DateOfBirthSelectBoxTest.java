package com.rndmodgames.components;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import com.rndmodgames.localization.GameFormat;

/** PT1-01: the date-of-birth boxes' rules (locale order, real days, plausible years); no widgets. */
class DateOfBirthSelectBoxTest {

    @Test
    void americanEnglishPutsTheMonthFirstTheOthersTheDay() {
        assertEquals(Arrays.asList("month", "day", "year"), DateOfBirthSelectBox.order(GameFormat.localeOf("en_US")));
        for (String language : new String[] { "en_UK", "sp_SP", "sp_LA" }) {
            assertEquals(Arrays.asList("day", "month", "year"),
                    DateOfBirthSelectBox.order(GameFormat.localeOf(language)), language);
        }
    }

    @Test
    void daysFollowTheMonthAndLeapYears() {
        assertEquals(31, DateOfBirthSelectBox.daysIn(1860, 1));
        assertEquals(30, DateOfBirthSelectBox.daysIn(1860, 4));
        assertEquals(29, DateOfBirthSelectBox.daysIn(1860, 2)); // leap
        assertEquals(28, DateOfBirthSelectBox.daysIn(1861, 2));
        assertEquals(28, DateOfBirthSelectBox.daysIn(1900, 2)); // not leap: a century
        assertEquals(29, DateOfBirthSelectBox.daysIn(2000, 2)); // leap: every 400 years
        assertEquals(31, DateOfBirthSelectBox.daysIn(1860, 12));
    }

    @Test
    void yearsKeepTheSecretaryTwentyToSixty() {
        assertArrayEquals(new int[] { 1828, 1867 }, DateOfBirthSelectBox.yearRange(1888));
        assertArrayEquals(new int[] { 1831, 1870 }, DateOfBirthSelectBox.yearRange(1891));
    }

    @Test
    void monthNamesInTheGameLanguage() {
        assertEquals("January", DateOfBirthSelectBox.monthNames(GameFormat.localeOf("en_UK"))[0]);
        assertEquals("Enero", DateOfBirthSelectBox.monthNames(GameFormat.localeOf("sp_LA"))[0]);
        assertEquals("Septiembre", DateOfBirthSelectBox.monthNames(GameFormat.localeOf("sp_SP"))[8]);
        assertEquals(12, DateOfBirthSelectBox.monthNames(GameFormat.localeOf("en_US")).length);
    }
}
