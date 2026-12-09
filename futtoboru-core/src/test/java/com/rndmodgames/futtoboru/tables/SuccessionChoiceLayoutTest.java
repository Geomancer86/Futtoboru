package com.rndmodgames.futtoboru.tables;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.jobs.SuccessionOffer;
import com.rndmodgames.futtoboru.engine.jobs.Succession;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.person.SuccessionChoiceScreen;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FIX-SUCCESSION-CHOICE, headless (D46): the full-screen succession choice covers the stage at 960x540 (and 1280x720),
 * lists the committee's men with a button each and the button to end the career; taking a man makes him the player and
 * closes it; ending the career turns it to the summary with a Main menu button.
 */
@Tag("slow")
class SuccessionChoiceLayoutTest extends ScreenHarness {

    private static final float[][] WINDOWS = { { 960, 540, 1 }, { 1280, 720, 1 } };

    private SaveGame save;
    private boolean chosen;
    private boolean menu;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        assertNotNull(save.getCurrentClub());
        save.getOwner().setBirthDate(save.getGameDate().minusYears(Succession.FORCED_AT + 1));
        Succession.offer(save, SuccessionOffer.RETIRED, true);
    }

    private SuccessionChoiceScreen open(Stage stage, float[] size) {
        ScreenViewport viewport = (ScreenViewport) stage.getViewport();
        viewport.setUnitsPerPixel(1f / size[2]);
        viewport.update((int) size[0], (int) size[1], true);
        SuccessionChoiceScreen screen = new SuccessionChoiceScreen(save, application.random(), null,
                () -> chosen = true, () -> menu = true);
        stage.addActor(screen);
        settle(stage);
        return screen;
    }

    private static Button named(SuccessionChoiceScreen screen, String name) {
        return screen.findActor(name);
    }

    @Test
    void theChoiceFitsAndOffersEveryManAndTheEnd() {
        for (float[] size : WINDOWS) {
            Stage stage = stage();
            try {
                SuccessionChoiceScreen screen = open(stage, size);
                String where = where("succession choice", size);
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
                assertTrue(screen.getWidth() >= size[0] / size[2] - EPS, where + ": the whole stage");
                assertTrue(text(screen).contains(LanguageModLoader.getValue("succession_choice_prompt")), where);
                for (int i = 0; i < Succession.CANDIDATES; i++) {
                    assertNotNull(named(screen, SuccessionChoiceScreen.CHOOSE_NAME + i), where + ": man " + i);
                }
                assertNotNull(named(screen, SuccessionChoiceScreen.END_NAME), where + ": end the career");
                assertNull(named(screen, SuccessionChoiceScreen.STAY_NAME), where + ": a forced offer has no stay on");
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void takingAManMakesHimThePlayerAndCloses() {
        Person old = save.getOwner();
        Stage stage = stage();
        try {
            SuccessionChoiceScreen screen = open(stage, WINDOWS[0]);
            press(named(screen, SuccessionChoiceScreen.CHOOSE_NAME + 0));
            assertTrue(save.getOwner() != old, "the click made the new man the owner");
            assertTrue(chosen);
            assertNull(screen.getStage(), "the choice closed");
        } finally {
            stage.dispose();
        }
    }

    @Test
    void endingTheCareerShowsTheSummary() {
        Person old = save.getOwner();
        Stage stage = stage();
        try {
            SuccessionChoiceScreen screen = open(stage, WINDOWS[0]);
            screen.endCareer(); // the button asks first (a dialog); the confirmed path
            settle(stage);
            assertTrue(save.getOwner() == old, "no one carries on");
            assertNotNull(screen.findActor(SuccessionChoiceScreen.SUMMARY_NAME));
            assertFits(stage, screen, "summary");
            assertTrue(text(screen).contains(LanguageModLoader.getValue("succession_summary_title")));
            press(named(screen, SuccessionChoiceScreen.MENU_NAME));
            assertTrue(menu);
        } finally {
            stage.dispose();
        }
    }
    /** SUCC-04: the men of the kinds show what passes and what is lost; the whole list fits and scrolls */
    @Test
    void theKindedCardsShowWhatPassesAndFit() {
        for (float[] size : WINDOWS) {
            Stage stage = stage();
            try {
                SuccessionChoiceScreen screen = open(stage, size);
                String where = where("kinded cards", size);
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
                int cards = 0;
                while (named(screen, SuccessionChoiceScreen.CHOOSE_NAME + cards) != null) {
                    cards++;
                }
                assertTrue(cards >= Succession.CANDIDATES + 3, where + ": the committee's men and 3-5 kinds: " + cards);
                for (String skill : com.rndmodgames.futtoboru.engine.career.CraftLearning.SKILLS) {
                    assertNotNull(screen.findActor(
                            com.rndmodgames.futtoboru.tables.person.SuccessionCandidateCard.SKILL_NAME + skill),
                            where + ": " + skill);
                }
                assertNotNull(screen.findActor(
                        com.rndmodgames.futtoboru.tables.person.SuccessionCandidateCard.LEGACY_NAME + "fame"), where);
                assertTrue(text(screen).contains(LanguageModLoader.getValue("succession_card_legacy")), where);
            } finally {
                stage.dispose();
            }
        }
    }

    /** SUCC-07: a hand-over at 55 shows the cost why line and the three fates, fits, and stays on without change */
    @Test
    void aHandoverShowsTheCostLineAndTheFates() {
        save.setSuccession(null);
        save.getOwner().setReputation(90);
        save.getOwner().setBirthDate(save.getGameDate().minusYears(55).minusDays(10));
        Succession.handOver(save);
        for (float[] size : WINDOWS) {
            Stage stage = stage();
            try {
                SuccessionChoiceScreen screen = open(stage, size);
                String where = where("handover choice", size);
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
                assertNotNull(screen.findActor(SuccessionChoiceScreen.COST_NAME), where + ": the why line");
                for (String fate : new String[] { "committee", "elsewhere", "retired" }) {
                    assertNotNull(named(screen, SuccessionChoiceScreen.FATE_NAME + fate), where + ": " + fate);
                }
                assertNotNull(named(screen, SuccessionChoiceScreen.STAY_NAME), where + ": a voluntary offer may be left");
                press(named(screen, SuccessionChoiceScreen.FATE_NAME + "elsewhere"));
                assertTrue(SuccessionOffer.FATE_ELSEWHERE.equals(save.getSuccession().getFate()), where);
            } finally {
                stage.dispose();
            }
        }
    }
}
