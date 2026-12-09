package com.rndmodgames.futtoboru.tables.authority;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.era.Advisors;
import com.rndmodgames.futtoboru.engine.era.PoliticsState;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.ui.UiScroll;

/** ASM-15 (D46), headless at 1280x720 and 960x540: the hire screen fits, a vacant portfolio opens to three candidates, one is hired. */
class AdvisorsPanelLayoutTest extends ScreenHarness {

    private static final float[][] SCREENS = { { 1280, 720, 1 }, { 960, 540, 1 } };
    private static final LocalDate DAY = LocalDate.of(1969, 2, 1);
    private static final String ELECTORATE = "\"electorate\":[{\"from\":\"1967-01-01\",\"voters\":[{\"kind\":\"bloc\","
            + "\"of\":\"big\",\"weight\":1}],\"majority\":0.5}],\"terms\":[{\"from\":\"1967-01-01\",\"years\":2}]";
    private static final LivingHistoryData DATA = LivingHistoryData.parse(List.of("{\"bodies\":[{\"id\":\"assoc\","
            + "\"name\":\"Test Association\",\"from\":\"1950-01-01\",\"majority\":0.6,\"memberClubs\":\"*\","
            + "\"country\":\"argentina\",\"confidence\":\"placeholder\",\"sources\":[\"x\"],\"offices\":["
            + "{\"id\":\"president\",\"seats\":1," + ELECTORATE + ",\"mayHoldWith\":[],\"generatedHolderFrom\":\"1990-01-01\"}"
            + "]}]}"), null);

    private static SaveGame president() {
        SaveGame g = new SaveGame();
        Person owner = new Person();
        owner.setName("Juan");
        owner.setLastname("Secretario");
        g.setOwner(owner);
        g.assignId(owner);
        PoliticsState.of(g).presidencies().put("assoc/president", "1969-01-01");
        return g;
    }

    private static Button find(Stage stage, String name) {
        return (Button) stage.getRoot().findActor(name);
    }

    @Test
    void theHireScreenFitsAndAVacantPortfolioHiresAMan() {
        for (float[] size : SCREENS) {
            Stage stage = stage();
            try {
                SaveGame g = president();
                VisTable screen = new VisTable();
                screen.top().left();
                AdvisorsPanel[] panel = new AdvisorsPanel[1];
                Runnable[] again = new Runnable[1];
                panel[0] = new AdvisorsPanel(g, DATA, DATA.body("assoc"), DAY, RandomSource.seeded(3), () -> again[0].run());
                screen.add(UiScroll.vertical(panel[0])).grow();
                again[0] = () -> settle(stage);
                place(stage, size, screen);
                String w = where("advisors", size);
                String page = text(stage.getRoot());
                assertTrue(page.contains("Treasurer") && page.contains("Vacant"), w + page);
                assertTrue(page.contains("paid so far"), w);
                assertFits(stage, screen, w);
                assertEveryButtonListens(stage.getRoot(), w);

                press(find(stage, AdvisorsPanel.OPEN_PREFIX + "treasurer"));
                settle(stage);
                assertNotNull(stage.getRoot().findActor(AdvisorsPanel.CELL_PICKER), w);
                for (int i = 0; i < Advisors.OFFERED; i++) {
                    assertNotNull(find(stage, AdvisorsPanel.HIRE_PREFIX + "treasurer-" + i), w + ": candidate " + i);
                }
                assertTrue(text(stage.getRoot()).contains("asks"), w);
                assertFits(stage, screen, w + " open");

                press(find(stage, AdvisorsPanel.HIRE_PREFIX + "treasurer-0"));
                settle(stage);
                assertEquals(1, Advisors.held(g, Advisors.PLAYER, "assoc").size(), w);
                assertNotNull(find(stage, AdvisorsPanel.DISMISS_PREFIX + "treasurer"), w);
                assertNull(stage.getRoot().findActor(AdvisorsPanel.CELL_PICKER), w + ": the picker closed");
                assertFits(stage, screen, w + " hired");
            } finally {
                stage.dispose();
            }
        }
    }
}
