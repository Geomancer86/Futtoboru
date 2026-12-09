package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.internationals.CallUps;
import com.rndmodgames.futtoboru.engine.internationals.NationalJob;
import com.rndmodgames.futtoboru.engine.internationals.NationalRecord;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.national.NationalDeskScreenTable;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * NAT-14a, headless at 1280x720 and 2560x1440 on the 1888-89 save: the national desk of a Scotland manager with no
 * club (the club menus gone, the desk in their place) and with his club kept (both menus), its post, standing,
 * fixtures, the squad called up for the next match and a result, fitting the window.
 */
@Tag("slow")
class NationalDeskLayoutTest extends SaveScreenHarness {

    private static final int[][] SIZES_NAT = { { 1280, 720 }, { 2560, 1440 } };
    private static final LocalDate DAY = LocalDate.of(1889, 3, 4);

    private void ready(boolean leaveClub) {
        game.setGameDate(DAY.atTime(9, 0));
        NationalJob.appoint(game, "scotland", DAY.minusDays(30), leaveClub, null);
        game.getNationalRecord().add(new NationalRecord.Entry("test-past", DAY.minusDays(10).toString(), "", "",
                "scotland", "wales", 3, 1, List.of("Smith"), List.of("Jones"), List.of(20), List.of(70), "instant"));
        CallUps.daily(game, DAY.atStartOfDay(), null); // the selectors name the squad for 9 March
    }

    @Test
    void theDeskWithNoClubFitsAndReplacesTheClubMenus() {
        ready(true);
        for (int[] size : SIZES_NAT) {
            String at = " at " + size[0] + "x" + size[1];
            openScreen(size[0], size[1]);
            open(GameScreenId.NATIONAL_DESK);
            for (String piece : new String[] { NationalDeskScreenTable.POST_NAME, NationalDeskScreenTable.STANDING_NAME,
                    NationalDeskScreenTable.FIXTURES_NAME, NationalDeskScreenTable.ARRANGE_NAME, NationalDeskScreenTable.SQUAD_NAME,
                    NationalDeskScreenTable.RESULTS_NAME }) {
                assertNotNull(find(piece), piece + at);
            }
            String text = text(stage().getRoot());
            assertTrue(text.contains(LanguageModLoader.getValue("nat_desk_no_club")), "no club line" + at);
            assertFalse(text.contains(LanguageModLoader.getValue("nat_desk_squad_none")),
                    "the squad is named for the next match" + at);
            assertNotNull(button("national_desk"), "the desk's menu entry" + at);
            assertTrue(buttons(LanguageModLoader.getValue("squad")).isEmpty(), "no club menus" + at);
            assertSound("national desk, no club" + at);
            open(GameScreenId.HOME);
            assertTrue(text(stage().getRoot()).contains(
                    LanguageModLoader.format("dashboard_national", CallUps.countryName("scotland"))), "home title" + at);
            assertSound("home, no club" + at);
        }
    }

    @Test
    void theDeskShowsTheAssociationsAimInWordsAndStars() {
        ready(true);
        com.rndmodgames.futtoboru.engine.internationals.NationalManagers.post(game, "scotland").aim("some-cup",
                com.rndmodgames.futtoboru.engine.internationals.NationalAims.ROUND);
        openScreen(1280, 720);
        open(GameScreenId.NATIONAL_DESK);
        assertTrue(text(stage().getRoot()).contains(LanguageModLoader.getValue("nat_aim_level_2")), "the aim shows");
        assertSound("national desk with an aim");
    }

    @Test
    void withHisClubBothMenusShow() {
        ready(false);
        openScreen(1280, 720);
        open(GameScreenId.NATIONAL_DESK);
        assertNotNull(find(NationalDeskScreenTable.POST_NAME));
        assertNotNull(button("national_desk"), "the desk's menu entry");
        assertFalse(buttons(LanguageModLoader.getValue("squad")).isEmpty(), "the club menus stay");
        assertSound("national desk with a club");
    }

    @Test
    void withoutAPostTheDeskSaysSo() {
        game.setGameDate(LocalDateTime.of(1889, 3, 4, 9, 0));
        openScreen(1280, 720);
        open(GameScreenId.NATIONAL_DESK);
        assertNotNull(find(NationalDeskScreenTable.NONE_NAME));
        assertTrue(button("national_desk") == null, "no menu entry without a post");
        assertSound("national desk, no post");
    }
}
