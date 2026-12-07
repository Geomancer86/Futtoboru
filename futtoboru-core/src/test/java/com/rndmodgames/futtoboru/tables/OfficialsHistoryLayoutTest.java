package com.rndmodgames.futtoboru.tables;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.history.HistoryEntry;
import com.rndmodgames.futtoboru.history.HistoryProvider;
import com.rndmodgames.futtoboru.history.OfficialsHistory;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.history.HistoryScreenTable;
import com.rndmodgames.futtoboru.tables.person.PersonDetailsScreenTable;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * REF-02 (D68), headless (D46): "Officials of the season" under the selected season of the History screen and the
 * "As a match official" card on the page of a man who is also a person (Marindin), at 1280x720 and 2560x1440; words,
 * wrapped, nothing clipped.
 */
@Tag("slow")
class OfficialsHistoryLayoutTest extends ScreenHarness {

    private SaveGame save;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        // a career begun in 1893: the seasons before it are history, with the real officials of each
        save.setGameStartDate(LocalDateTime.of(1893, 1, 1, 9, 0));
        // FIX-UXWALK: and today is in 1893 too (since PACK-AR93 a reference season is history only once it has ended
        // on the career's current date; the new game's date is still 1888, so no season had ended)
        save.setGameDate(save.getGameStartDate());
    }

    @Test
    void theHistoryScreenListsTheOfficialsOfTheSelectedSeason() {
        var data = application.getSession().database().getGameData();
        List<HistoryEntry> entries = HistoryProvider.forGame(save, data);
        assertFalse(entries.isEmpty(), "reference seasons before 1893");
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                HistoryScreenTable screen = new HistoryScreenTable(application);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                String where = where("history officials", size);
                // FIX-HISTORY: the first season with a detail may be a calendar-year one (Argentina 1891) with no
                // officials on the record: View a season that has them
                HistoryEntry withOfficials = screen.entries().stream().filter(e -> !e.table.isEmpty() || !e.ties.isEmpty())
                        .filter(e -> !OfficialsHistory.of(data, e.season).isEmpty()).findFirst().get();
                screen.select(withOfficials);
                settle(stage);
                assertFits(stage, screen, where);
                String shown = text(screen);
                String season = withOfficials.season;
                assertFalse(OfficialsHistory.of(data, season).isEmpty(), where + ": officials of the selected season " + season);
                assertTrue(shown.contains(LanguageModLoader.format("off_title", season)), where + ": the heading");
                assertTrue(shown.contains(LanguageModLoader.getValue("off_note")), where + ": the floor note");
                OfficialsHistory first = OfficialsHistory.of(data, season).get(0);
                assertTrue(shown.contains(first.name()), where + ": " + first.name());
                assertTrue(shown.contains(LanguageModLoader.getValue("off_role_" + first.role())), where + ": the role in words");
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void marindinsPageShowsHisSeasonsAsAnOfficial() {
        Person marindin = DatabaseLoader.getInstance().getPersonByDataId("francis-marindin-1838");
        assertNotNull(marindin);
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                PersonDetailsScreenTable screen = new PersonDetailsScreenTable(application);
                screen.updateDynamicPersonComponents(marindin);
                place(stage, size, screen);
                String where = where("person officials", size);
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
                String shown = text(screen);
                assertTrue(shown.contains(LanguageModLoader.getValue("off_person_title")), where + ": the card");
                assertTrue(shown.contains(LanguageModLoader.getValue("off_role_referee")), where + ": referee in words");
                assertTrue(shown.contains(LanguageModLoader.getValue("off_note")), where + ": the note");
            } finally {
                stage.dispose();
            }
        }
    }
}
