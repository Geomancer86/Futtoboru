package com.rndmodgames.futtoboru.tables;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Family;
import com.rndmodgames.futtoboru.data.Kin;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.generators.NameSex;
import com.rndmodgames.futtoboru.tables.person.FamilyPage;
import com.rndmodgames.futtoboru.tables.person.PersonDetailsScreenTable;
import com.rndmodgames.localization.LanguageModLoader;

/** SUCC-13, headless (D46): the family screen of a bachelor and of a married man with four children, at 960x540 and 1280x720. */
@Tag("slow")
class FamilyPageLayoutTest extends ScreenHarness {

    private static final float[][] FAMILY_SIZES = { { 960, 540, 1 }, { 1280, 720, 1 } };

    private SaveGame save;
    private Person man;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        assertNotNull(save.getCurrentClub());
        man = save.getOwner();
        man.setBirthDate(save.getGameDate().minusYears(24));
        man.setFamily(new Family());
    }

    private void shows(String expectedText, boolean married) {
        for (float[] size : FAMILY_SIZES) {
            Stage stage = stage();
            try {
                PersonDetailsScreenTable screen = new PersonDetailsScreenTable(application);
                screen.updateDynamicPersonComponents(man);
                place(stage, size, screen);
                String where = where("family " + (married ? "married" : "bachelor"), size);
                com.badlogic.gdx.scenes.scene2d.Actor open = screen.findActor(FamilyPage.OPEN_NAME);
                assertNotNull(open, where + ": the way in");
                open.fire(new ChangeListener.ChangeEvent());
                settle(stage);
                assertNotNull(screen.findActor(FamilyPage.PAGE_NAME), where + ": the page");
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
                assertTrue(text(screen).contains(expectedText), where + ": " + expectedText);
                if (married) {
                    assertTrue(text(screen).contains("Anne Test"), where + ": the wife");
                    assertTrue(text(screen).contains("Child4 Test"), where + ": the fourth child");
                } else {
                    assertNotNull(screen.findActor(FamilyPage.EMPTY_NAME), where + ": the empty state");
                    assertTrue(text(screen).contains("when you are "), where + ": the next letter in words");
                }
                screen.findActor(FamilyPage.BACK_NAME).fire(new ChangeListener.ChangeEvent());
                settle(stage);
                assertNotNull(screen.findActor(FamilyPage.OPEN_NAME), where + ": back on the page");
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void aBachelorSeesWhenTheNextLetterComesInWords() {
        shows(LanguageModLoader.getValue("family_bachelor"), false);
    }

    @Test
    void aMarriedManShowsHisWifeAndFourChildren() {
        LocalDate today = save.getGameDate().toLocalDate();
        Family f = new Family();
        f.setSpouse(new Kin(Kin.SPOUSE, "Anne", "Test", today.minusYears(22), NameSex.FEMALE));
        f.setMarriedOn(today.minusYears(8));
        for (int i = 1; i <= 4; i++) {
            f.getChildren().add(new Kin(Kin.CHILD, "Child" + i, "Test", today.minusYears(8 - i),
                    i % 2 == 0 ? NameSex.FEMALE : NameSex.MALE));
        }
        f.getSiblings().add(new Kin(Kin.SIBLING, "Brother", "Test", today.minusYears(20), NameSex.MALE));
        man.setFamily(f);
        shows(LanguageModLoader.getValue("family_wedding"), true);
    }
}
