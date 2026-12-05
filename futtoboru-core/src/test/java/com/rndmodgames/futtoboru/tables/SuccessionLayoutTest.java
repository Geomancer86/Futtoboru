package com.rndmodgames.futtoboru.tables;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.jobs.SuccessionOffer;
import com.rndmodgames.futtoboru.engine.jobs.Succession;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.person.PersonDetailsScreenTable;
import com.rndmodgames.futtoboru.tables.person.SuccessionCard;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CAREER-12, headless (D46): the succession card on Personal details offers the committee's three men with a button for
 * each, fits at 1280x720 and 2560x1440, and choosing one makes him the player.
 */
@Tag("slow")
class SuccessionLayoutTest extends ScreenHarness {

    private SaveGame save;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        assertNotNull(save.getCurrentClub());
        save.getOwner().setBirthDate(save.getGameDate().minusYears(66));
        Succession.offer(save, SuccessionOffer.RETIRED, false);
    }

    @Test
    void thePageOffersTheCommitteesMenAndFitsEverySize() {
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                PersonDetailsScreenTable screen = new PersonDetailsScreenTable(application);
                screen.updateDynamicPersonComponents(save.getOwner());
                place(stage, size, screen);
                String where = where("succession", size);
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
                String shown = text(screen);
                assertTrue(shown.contains(LanguageModLoader.getValue("succession_card_title")), where + ": the card");
                assertTrue(shown.contains(LanguageModLoader.getValue("succession_card_choose")), where);
                assertTrue(shown.contains(LanguageModLoader.getValue("succession_stay_button")), where + ": may stay on");
                assertTrue(screen.findActor(SuccessionCard.CHOOSE_NAME + 0) != null, where + ": first man");
                assertTrue(screen.findActor(SuccessionCard.CHOOSE_NAME + (Succession.CANDIDATES - 1)) != null,
                        where + ": last man");
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void aSecretaryOfSixtyHasAButtonToRetire() {
        save.setSuccession(null);
        Stage stage = stage();
        try {
            PersonDetailsScreenTable screen = new PersonDetailsScreenTable(application);
            screen.updateDynamicPersonComponents(save.getOwner());
            place(stage, SIZES[0], screen);
            assertFits(stage, screen, "retire");
            assertTrue(screen.findActor(SuccessionCard.RETIRE_NAME) != null);
        } finally {
            stage.dispose();
        }
    }

    @Test
    void takingAManMakesHimThePlayer() {
        Person old = save.getOwner();
        Stage stage = stage();
        try {
            PersonDetailsScreenTable screen = new PersonDetailsScreenTable(application);
            screen.updateDynamicPersonComponents(old);
            place(stage, SIZES[0], screen);
            com.badlogic.gdx.scenes.scene2d.Actor take = screen.findActor(SuccessionCard.CHOOSE_NAME + 0);
            assertNotNull(take);
            com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent event =
                    new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent();
            take.fire(event);
            assertTrue(save.getOwner() != old, "the click made the new man the owner");
            assertTrue(old.isRetired());
        } finally {
            stage.dispose();
        }
    }
}
