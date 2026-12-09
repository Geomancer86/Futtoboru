package com.rndmodgames.futtoboru.tables;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.career.Honours;
import com.rndmodgames.futtoboru.engine.career.Spells;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.club.CommitteeScreenTable;
import com.rndmodgames.futtoboru.tables.person.PersonDetailsScreenTable;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CAREER-10, headless (D46): the honours and the longest-serving lists on a secretary's page and on the player's career
 * card of the Committee screen, at 1280x720 and 2560x1440; the pages fit and every button listens.
 */
@Tag("slow")
class LegacyLayoutTest extends ScreenHarness {

    private SaveGame save;
    private Club mine;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        save.setGameDate(LocalDateTime.of(1892, 12, 1, 12, 0));
        mine = save.getCurrentClub();
        assertNotNull(mine);
        assertNotNull(mine.getCommittee());
        mine.getCommittee().setSeasonYear(1892);
        mine.getCommittee().setTargetPosition(6);
    }

    private void legacy(Person me) {
        Spells.observe(mine, me, LocalDate.of(1888, 9, 1));
        Honours.add(me, 1889, Honours.TITLE, mine.getId(), mine.getName());
        Honours.add(me, 1890, Honours.CUP, mine.getId(), mine.getName());
        Honours.add(me, 1891, Honours.PROMOTION, mine.getId(), mine.getName());
        Honours.add(me, 1892, Honours.TESTIMONIAL, mine.getId(), mine.getName());
    }

    @Test
    void thePersonsPageShowsHonoursAndTheLongestServing() {
        Person me = save.getOwner();
        legacy(me);
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                PersonDetailsScreenTable screen = new PersonDetailsScreenTable(application);
                screen.updateDynamicPersonComponents(me);
                place(stage, size, screen);
                String where = where("person legacy", size);
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
                String shown = text(screen);
                for (String key : new String[] { "legacy_honours", "legacy_longest", "legacy_longest_world" }) {
                    assertTrue(shown.contains(LanguageModLoader.getValue(key)), where + ": " + key);
                }
                assertTrue(shown.contains(LanguageModLoader.format("legacy_honour_testimonial", "1892-93",
                        mine.getName())), where + ": the testimonial line");
                assertFalse(shown.contains("legacy_") || shown.contains("{0}"), where + ": no raw key");
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void theCareerCardOfTheCommitteeScreenShowsThem() {
        legacy(save.getOwner());
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                CommitteeScreenTable screen = new CommitteeScreenTable(application);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                String where = where("committee career legacy", size);
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
                String shown = text(screen);
                assertTrue(shown.contains(LanguageModLoader.getValue("legacy_honours")), where + shown);
                assertTrue(shown.contains(LanguageModLoader.format("legacy_honours_total", "1", "1", "1")), where);
                assertTrue(shown.contains(LanguageModLoader.format("legacy_longest_at", mine.getName())), where);
                assertFalse(shown.contains("legacy_"), where + ": no raw key");
            } finally {
                stage.dispose();
            }
        }
    }
}
