package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.rndmodgames.futtoboru.system.newgame.RegenShare;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.ui.shell.ShellChoice;
import com.rndmodgames.localization.LanguageModLoader;

/** RG-7, headless: the World step of New Career has the regen rows, they fit 1280x720 and 960x540 and reach the choices. */
class NewCareerRegenRowsLayoutTest extends ScreenHarness {

    private static void layout(NewCareerScreen screen, int w, int h) {
        screen.stage().getViewport().update(w, h, true);
        screen.stage().getRoot().setSize(w, h);
        for (Actor a : screen.stage().getRoot().getChildren()) {
            if (a instanceof Layout l) {
                l.invalidateHierarchy();
                l.validate();
            }
        }
        screen.stage().act(0);
    }

    private static float right(Actor a) {
        return a.localToStageCoordinates(new Vector2(a.getWidth(), 0)).x;
    }

    @Test
    void theRegenRowsFitAndFeedTheChoices() {
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
                screen.buildStepNow(NewCareerScreen.WORLD, false);
                layout(screen, size[0], size[1]);
                for (String name : new String[] { "regens-choice", "regen-share-dial", "regen-why", "hype-choice",
                        "hype-why", "youth-dates-choice", "youth-dates-why" }) {
                    Actor row = screen.stage().getRoot().findActor(name);
                    assertNotNull(row, size[0] + ": " + name);
                    assertTrue(right(row) <= size[0] + 0.5f, size[0] + ": " + name + " ends at " + right(row));
                }
            }
            for (String key : new String[] { "regen_title", "regen_on", "regen_off", "regen_share", "regen_share_few",
                    "regen_share_some", "regen_share_most", "regen_why", "regen_why_off", "regen_window_historical",
                    "regen_window_living", "regen_window_sandbox", "regen_window_years", "hype_title", "hype_why", "hype_why_off", "rg19_youth_title",
                    "rg19_youth_placeholder", "rg19_youth_sourced", "rg19_youth_why", "rg19_date_not_sourced" }) {
                assertFalse(LanguageModLoader.getValue(key).isBlank(), key);
                assertFalse(LanguageModLoader.getValue(key).equals(key), "key exists: " + key);
            }
            // defaults: on, Some
            assertTrue(screen.choices().regens());
            assertEquals(RegenShare.SOME, screen.choices().regenShare());
            ShellChoice share = screen.stage().getRoot().findActor("regen-share-dial");
            assertEquals(RegenShare.SOME.ordinal(), share.selected());
            Label why = screen.stage().getRoot().findActor("regen-why");
            assertTrue(why.getText().toString().contains("40"), why.getText().toString());

            screen.pickRegenShare(RegenShare.MOST);
            assertEquals(RegenShare.MOST, screen.choices().regenShare());
            screen.pickWorldMode(WorldMode.LIVING_HISTORY.ordinal());
            assertTrue(why.getText().toString().contains("80"), "the window follows the world setting");
            screen.pickWorldMode(WorldMode.SANDBOX.ordinal());
            assertFalse(why.getText().toString().contains("80"), why.getText().toString());
            assertTrue(screen.choices().hype(), "press hype defaults On");
            ShellChoice hype = screen.stage().getRoot().findActor("hype-choice");
            assertEquals(0, hype.selected());
            screen.pickHype(false);
            assertFalse(screen.choices().hype());
            assertEquals(1, hype.selected());
            Label hypeWhy = screen.stage().getRoot().findActor("hype-why");
            assertEquals(LanguageModLoader.getValue("hype_why_off"), hypeWhy.getText().toString());
            // RG-19: placeholder dates by default, sourced only on pick, greyed while regens are off
            ShellChoice youth = screen.stage().getRoot().findActor("youth-dates-choice");
            assertFalse(screen.choices().youthSourcedOnly());
            assertEquals(0, youth.selected());
            assertFalse(youth.button(0).isDisabled());
            screen.pickYouthDates(true);
            assertTrue(screen.choices().youthSourcedOnly());
            assertEquals(1, youth.selected());
            screen.pickRegens(false);
            assertTrue(youth.button(0).isDisabled() && youth.button(1).isDisabled(), "greyed with regens off");
            assertFalse(screen.choices().regens());
            assertEquals(LanguageModLoader.getValue("regen_why_off"), why.getText().toString());
        } finally {
            screen.dispose();
        }
    }
}
