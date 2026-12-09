package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.internationals.AwayWindows;
import com.rndmodgames.futtoboru.engine.internationals.NationalBudget;
import com.rndmodgames.futtoboru.engine.internationals.NationalJob;
import com.rndmodgames.futtoboru.engine.internationals.NationalStaffTests;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.national.NationalDeskScreenTable;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * NAT-17, headless at 1280x720 and 2560x1440 on the 1888-89 save: the national desk of a Scotland manager shows the
 * Association's money left this year (words, stars, numbers), hiring a physio moves it and adds a ledger row, and when
 * the year's money is gone the next hire is refused with a why line.
 */
@Tag("slow")
class NationalBudgetLayoutTest extends SaveScreenHarness {

    private static final LocalDate DAY = LocalDate.of(1889, 3, 4);
    private static final int[][] SIZES = { { 1280, 720 }, { 2560, 1440 } };

    @AfterEach
    void restoreData() {
        AwayWindows.override(null);
    }

    private void ready(int perYear) {
        String posts = NationalStaffTests.POSTS.replace("\"dualRole\"", "\"budget\": {\"currency\": \"gbp\","
                + " \"perYear\": " + perYear + "}, \"dualRole\"");
        AwayWindows.override(AwayWindows.of(NationalStaffTests.sample(posts)));
        game.setGameDate(DAY.atTime(9, 0));
        NationalJob.appoint(game, "scotland", DAY.minusDays(30), true, null);
    }

    @Test
    void hiringMovesTheMoneyLeftOnTheDesk() {
        ready(100000);
        for (int[] size : SIZES) {
            game.getNationalStaff().clear();
            game.getNationalSides().clear();
            String at = " at " + size[0] + "x" + size[1];
            openScreen(size[0], size[1]);
            open(GameScreenId.NATIONAL_DESK);
            assertNotNull(find(NationalDeskScreenTable.BUDGET_NAME), "the money card" + at);
            String before = text(find(NationalDeskScreenTable.BUDGET_LEFT_NAME));
            assertTrue(before.contains("100,000"), "money left in numbers" + at + ": " + before);
            assertTrue(before.contains(LanguageModLoader.getValue("nat17_word_5")), "in words" + at + ": " + before);
            assertNull(find(NationalDeskScreenTable.BUDGET_ROW_PREFIX + "0"), "no ledger row yet" + at);
            assertSound("budget before" + at);

            pressAndFrame(find(NationalDeskScreenTable.STAFF_SHOW_NAME + "physio-0"));
            pressAndFrame(find(NationalDeskScreenTable.STAFF_HIRE_NAME + "physio-0-0"));
            String after = text(find(NationalDeskScreenTable.BUDGET_LEFT_NAME));
            assertFalse(after.equals(before), "hiring moved the money left" + at + ": " + after);
            assertNotNull(find(NationalDeskScreenTable.BUDGET_ROW_PREFIX + "0"), "a ledger row" + at);
            assertFalse(text(stage().getRoot()).contains("nat17_"), "no raw key" + at);
            assertNotNull(find("nat-budget-ask-1"), "the ask buttons" + at);
            pressAndFrame(find("nat-budget-ask-1"));
            assertNull(find("nat-budget-ask-1"), "one ask at a time" + at);
            assertTrue(text(find("nat-budget-ask-why")).contains(LanguageModLoader.getValue("nat17_ask_pending")),
                    "a why line" + at);
            assertSound("budget after" + at);
        }
    }

    @Test
    void whenTheYearsMoneyIsGoneTheNextHireIsRefusedWithAWhy() {
        ready(1);
        openScreen(1280, 720);
        open(GameScreenId.NATIONAL_DESK);
        String left = text(find(NationalDeskScreenTable.BUDGET_LEFT_NAME));
        assertTrue(left.contains(LanguageModLoader.getValue("nat17_word_5")), left);
        pressAndFrame(find(NationalDeskScreenTable.STAFF_SHOW_NAME + "physio-0"));
        assertTrue(text(stage().getRoot()).contains(LanguageModLoader.getValue("nat_staff_assoc_over")),
                "the short list says the budget does not stretch");
        pressAndFrame(find(NationalDeskScreenTable.STAFF_HIRE_NAME + "physio-0-0"));
        assertTrue(text(stage().getRoot()).contains(LanguageModLoader.getValue("nat_staff_hire_over")), "refused, why line");
        assertEquals(0, game.getNationalStaff().stream().filter(s -> !s.vacant()).count());
        assertEquals(0, NationalBudget.ledger(game, "scotland", 1889).size());
        assertSound("budget refused");
    }
}
