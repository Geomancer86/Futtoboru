package com.rndmodgames.futtoboru.tables;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.career.CraftLearning;
import com.rndmodgames.futtoboru.engine.inbox.WhyLine;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.person.PersonDetailsScreenTable;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CAREER-04a, headless (D46): Personal details shows the secretary's skills as words and stars with the last why lines,
 * and fits at 1280x720 and 2560x1440.
 */
@Tag("slow")
class PersonalDetailsCraftLayoutTest extends ScreenHarness {

    private SaveGame save;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        assertNotNull(save.getCurrentClub());
    }

    @Test
    void personalDetailsShowTheSkillsInWordsAndTheirWhyLines() {
        Person me = save.getOwner();
        me.craft().getWhy().add(WhyLine.of("craft_why_hand", "Mr Hall", "Trial request",
                WhyLine.word("craft_share_third")));
        me.craft().getWhy().add(WhyLine.of("craft_why_grew", WhyLine.word("craft_skill_administration"),
                WhyLine.word("craft_word_2"), WhyLine.word("craft_kind_letter_council")));
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                PersonDetailsScreenTable screen = new PersonDetailsScreenTable(application);
                screen.updateDynamicPersonComponents(me);
                place(stage, size, screen);
                String where = where("personal details craft", size);
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
                String shown = text(screen);
                assertTrue(shown.contains(LanguageModLoader.getValue("craft_title")), where + ": the card");
                for (String skill : new String[] { CraftLearning.NEGOTIATING, CraftLearning.ADMINISTRATION,
                        CraftLearning.PRESS, CraftLearning.TACTICS }) {
                    assertTrue(shown.contains(LanguageModLoader.getValue(CraftLearning.skillKey(skill))),
                            where + ": " + skill);
                }
                if (me.getJudgement() != null) {
                    assertTrue(shown.contains(LanguageModLoader.getValue("craft_skill_mental")), where + ": judging");
                }
                assertTrue(shown.contains(LanguageModLoader.getValue("craft_word_2")), where + ": a word (admin 8)");
                assertTrue(shown.contains("Mr Hall answered"), where + ": the delegation why line");
                assertTrue(shown.contains("about a third"), where + ": his share in words");
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void aSecretaryWhoHasLearnedNothingYetIsToldHow() {
        Stage stage = stage();
        try {
            PersonDetailsScreenTable screen = new PersonDetailsScreenTable(application);
            screen.updateDynamicPersonComponents(save.getOwner());
            place(stage, SIZES[0], screen);
            assertFits(stage, screen, "no craft yet");
            assertTrue(text(screen).contains(LanguageModLoader.getValue("craft_why_none")));
        } finally {
            stage.dispose();
        }
    }
}
