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

import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.rndmodgames.futtoboru.engine.internationals.AwayWindows;
import com.rndmodgames.futtoboru.engine.internationals.NationalJob;
import com.rndmodgames.futtoboru.engine.internationals.NationalStaff;
import com.rndmodgames.futtoboru.engine.internationals.NationalStaffTests;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.national.NationalDeskScreenTable;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * NAT-16, headless at 1280x720 and 2560x1440 on the 1888-89 save: the national desk of a Scotland manager shows the
 * staff posts his body's {@code posts.json} row names for the day, a vacant physio opens a short list with a why line
 * and stars, one click on Hire fills the post at the Association's cost and the page shows him; with no row the card
 * says the Association keeps no staff.
 */
@Tag("slow")
class NationalStaffLayoutTest extends SaveScreenHarness {

    private static final LocalDate DAY = LocalDate.of(1889, 3, 4);
    private static final int[][] SIZES = { { 1280, 720 }, { 2560, 1440 } };

    @AfterEach
    void restoreData() {
        AwayWindows.override(null);
    }

    private void ready(boolean withRow) {
        if (withRow) {
            AwayWindows.override(AwayWindows.of(NationalStaffTests.sample(NationalStaffTests.POSTS)));
        }
        game.setGameDate(DAY.atTime(9, 0));
        NationalJob.appoint(game, "scotland", DAY.minusDays(30), true, null);
    }

    @Test
    void thePlayerHiresAPhysioPaidByTheAssociationAndSeesHim() {
        ready(true);
        for (int[] size : SIZES) {
            game.getNationalStaff().clear();
            String at = " at " + size[0] + "x" + size[1];
            openScreen(size[0], size[1]);
            open(GameScreenId.NATIONAL_DESK);
            assertNotNull(find(NationalDeskScreenTable.STAFF_NAME), "the staff card" + at);
            assertNotNull(find(NationalDeskScreenTable.STAFF_SLOT_NAME + "physio-0"), "a physio post" + at);
            assertNotNull(find(NationalDeskScreenTable.STAFF_SLOT_NAME + "doctor-0"), "a doctor post" + at);
            assertNotNull(find(NationalDeskScreenTable.STAFF_SLOT_NAME + "scout-1"), "two scouts" + at);
            assertNull(find(NationalDeskScreenTable.STAFF_SLOT_NAME + "assistant-0"), "no assistant row" + at);
            assertSound("staff closed" + at);

            pressAndFrame(find(NationalDeskScreenTable.STAFF_SHOW_NAME + "physio-0"));
            assertNotNull(find(NationalDeskScreenTable.STAFF_MAN_NAME + "physio-0-0"), "a man on the list" + at);
            String page = text(stage().getRoot());
            assertTrue(page.contains(LanguageModLoader.getValue("nat_staff_assoc_pays")), "a why line" + at);
            assertFalse(page.contains("nat_staff_"), "no raw key" + at + "\n" + page);
            assertSound("staff list" + at);

            TextButton hire = find(NationalDeskScreenTable.STAFF_HIRE_NAME + "physio-0-0");
            assertNotNull(hire, "his Hire button" + at);
            pressAndFrame(hire);
            NationalStaff.Slot slot = game.getNationalStaff().stream()
                    .filter(s -> "physio".equals(s.role())).findFirst().orElseThrow();
            assertFalse(slot.vacant(), "one click hired the physio" + at);
            assertTrue(slot.weekPence() > 0, "the Association's wage is on the side's state" + at);
            assertNull(find(NationalDeskScreenTable.STAFF_SHOW_NAME + "physio-0"), "no longer vacant" + at);
            String hired = text(stage().getRoot());
            assertTrue(hired.contains(NationalStaff.holder(game, slot).getLastname()), "he is on the screen" + at);
            assertEquals(1, game.getNationalStaff().stream().filter(s -> !s.vacant()).count());
            assertSound("staff hired" + at);
        }
    }

    @Test
    void withNoRowTheAssociationKeepsNoStaff() {
        ready(false);
        openScreen(1280, 720);
        open(GameScreenId.NATIONAL_DESK);
        assertNotNull(find(NationalDeskScreenTable.STAFF_NONE_NAME));
        assertTrue(game.getNationalStaff().isEmpty());
        assertSound("staff none");
    }
}
