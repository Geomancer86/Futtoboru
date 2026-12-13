package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.autotest.Career1965;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-10, headless: the Tactics screen of a 1965 English career (Liverpool), a 1965 Argentine one (Boca Juniors) and the
 * 1888 autumn save, at 1920x1080, 2560x1440 and 3840x2160 with 1280x720 as the smoke. One primary action with its why
 * line (pick the side for the next match, or save a changed board), the squad list with a row per man, no raw key, and
 * nothing clipped.
 */
@Tag("slow")
class TacticsUxpLayoutTest extends SaveScreenHarness {

    private static final int[][] WINDOWS = { { 1920, 1080 }, { 2560, 1440 }, { 3840, 2160 }, { 1280, 720 } };
    private static final String PRIMARY = "uxp10.primary", WHY = "uxp10.why";

    @AfterEach
    void endCareer() {
        Career1965.finish();
    }

    private void bind(Career1965 run) {
        game = run.game;
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();
    }

    private void pass(String who) {
        for (int[] size : WINDOWS) {
            String where = who + " " + size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            open(GameScreenId.TACTICS);
            Button primary = find(PRIMARY);
            assertNotNull(primary, where + ": the primary action");
            assertTrue(primary.isVisible(), where);
            assertNotNull(find(WHY), where + ": and its why line");
            String page = text(stage().getRoot());
            assertFalse(page.contains("uxp10_"), where + ": a raw key\n" + page);
            assertNotNull(find("tactic-squad-list"), where + ": the squad list");
            assertFalse(text(find(PRIMARY)).isBlank(), where);
            assertFits(where);
            noErrors(where);
        }
    }

    @Test
    void liverpool1965() {
        bind(Career1965.start());
        pass("1965 England");
    }

    @Test
    void boca1965() {
        bind(Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false));
        pass("1965 Argentina");
    }

    @Test
    void autumn1888() {
        pass("1888");
    }

    @Test
    void noMatchFixedPointsToTheFixtures() {
        game.getCurrentClub().setScheduledMatches(new java.util.ArrayList<>());
        game.getCurrentClub().setPlayedMatches(new java.util.ArrayList<>());
        game.getCurrentClub().setProposedMatches(new java.util.ArrayList<>());
        for (int[] size : WINDOWS) {
            String where = "no match " + size[0] + "x" + size[1];
            openScreen(size[0], size[1]);
            open(GameScreenId.TACTICS);
            Button primary = find(PRIMARY);
            assertNotNull(primary, where);
            assertTrue(text(primary).contains(LanguageModLoader.getValue("uxp10_fixtures")), where);
            press(primary);
            frame();
            assertEquals(GameScreenId.SCHEDULE, current(), where);
            noErrors(where);
        }
    }

    @Test
    void theKeysExistInEveryTongue() {
        for (String key : List.of("uxp10_save", "uxp10_pick", "uxp10_see", "uxp10_band_1", "uxp10_band_5",
                "uxp10_suit_in", "uxp10_suit_res", "uxp10_order_corner", "uxp10_order_freekick",
                "uxp10_order_longthrow", "uxp10_order_penalty", "uxp10_squad_empty", "uxp10_empty")) {
            assertFalse(LanguageModLoader.getValue(key).isBlank(), key);
            assertFalse(LanguageModLoader.getValue(key).startsWith("uxp10_"), key);
        }
    }
}
