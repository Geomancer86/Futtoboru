package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.engine.grounds.GroundWorks;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ECO-14 (D46): the committee screen's floodlights proposal, headless at 1280x720 and 960x540: before the floodlit era
 * it is off and says why; in a 1957 close season it is offered with its worth in words and stars. Fits, no error.
 */
@Tag("slow")
class FloodlightsLayoutTest extends SaveScreenHarness {

    private static final int[][] LIGHT_SIZES = { { 1280, 720 }, { 960, 540 } };

    private static String t(String key) {
        return LanguageModLoader.getValue(key);
    }

    private static String prefix(String key) {
        String v = t(key);
        int brace = v.indexOf('{');
        return brace > 0 ? v.substring(0, brace) : v;
    }

    @Test
    void beforeTheEraTheLightsAreOffAndSayWhy() {
        for (int[] size : LIGHT_SIZES) {
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            open(GameScreenId.COMMITTEE);
            String shown = text(stage().getRoot());
            String where = size[0] + "x" + size[1];
            assertTrue(shown.contains(t("motion_kind_ground_floodlights")), "the lights by name at " + where);
            assertTrue(shown.contains(t("motion_ground_dark")), "and why not yet at " + where);
            assertTrue(shown.contains(prefix("floodlit_value_line")), "their worth at " + where);
            assertSound("committee, 1888, at " + where);
        }
    }

    @Test
    void inA1957CloseSeasonTheLightsAreOffered() {
        Club mine = game.getCurrentClub();
        ClubCommittee c = mine.getCommittee();
        c.getMotions().clear();
        c.getGroundWorks().clear();
        c.getGroundBuilt().clear();
        c.setGroundLoan(null);
        c.setConfidence(90);
        for (CommitteeMember m : c.getMembers()) {
            m.setGenerosity(1.0);
        }
        mine.setClubBalance(new BigDecimal("50000"));
        LocalDateTime before = game.getGameDate();
        game.setGameDate(LocalDateTime.of(1957, 5, 20, 4, 0));
        try {
            for (int[] size : LIGHT_SIZES) {
                application.getSession().navigation().reset();
                openScreen(size[0], size[1]);
                open(GameScreenId.COMMITTEE);
                String where = size[0] + "x" + size[1];
                String shown = text(stage().getRoot());
                assertFalse(shown.contains(t("motion_ground_dark")), "no why line once allowed at " + where);
                assertTrue(shown.contains(t(GroundWorks.effectKey(GroundWorks.FLOODLIGHTS))), "what they do at " + where);
                var puts = buttons(t("ground_work_put"));
                assertFalse(puts.get(GroundWorks.KINDS.indexOf(GroundWorks.FLOODLIGHTS)).isDisabled(),
                        "the lights may be proposed at " + where);
                assertSound("committee, 1957, at " + where);
            }
        } finally {
            game.setGameDate(before);
        }
    }
}
