package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.training.MethodArrivals;
import com.rndmodgames.futtoboru.engine.training.TrainingMethods;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TR-7a (D46 headless): the Training page's methods card shows a method of a later year locked, with the year it
 * reaches the club, where it began and a line why, at 1280x720 and 2560x1440; the open methods keep their picks.
 */
@Tag("slow")
class TrainingLockedMethodsLayoutTest extends SaveScreenHarness {

    private static final int[][] BOTH = { { 1280, 720 }, { 2560, 1440 } };

    @Test
    void aLockedMethodShowsItsYearItsDistrictAndItsWhyAtBothSizes() {
        Club mine = game.getCurrentClub();
        int year = game.getGameDate().getYear();
        TrainingMethods.Method drill = TrainingMethods.byId("swedish-drill");
        assertTrue(MethodArrivals.arrivalYear(mine, drill) > year, "the autumn save is before the drill");
        for (int[] size : BOTH) {
            openScreen(size[0], size[1]);
            open(GameScreenId.TRAINING);
            Actor line = stage().getRoot().findActor("locked_swedish-drill");
            assertNotNull(line, "the locked line at " + size[0]);
            String shown = ((Label) line).getText().toString();
            assertTrue(shown.contains(LanguageModLoader.getValue("training_method_swedish_drill")), shown);
            assertTrue(shown.contains(String.valueOf(MethodArrivals.arrivalYear(mine, drill))), shown);
            assertTrue(shown.contains(LanguageModLoader.getValue("training_method_later_swedish_drill")), shown);
            assertTrue(shown.contains(MethodArrivals.districtName(application.getSession().database(), "sheffield")),
                    shown);
            assertNotNull(stage().getRoot().findActor("locked_scientific-diet"));
            assertEquals(null, stage().getRoot().findActor("locked_walks"), "an open method is not locked");
            assertSound("locked methods at " + size[0] + "x" + size[1]);
        }
    }
}
