package com.rndmodgames.futtoboru.tables.schedule;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.era.EraTestOverride;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/**
 * POL-05, headless at 1280x720 and 2560x1440 (D46): the Fixtures screen marks the deadline day on the month grid and
 * names it with its why line over the upcoming card; the screen fits the panel (no overlap, no clipping). Before the
 * rule there is neither the line nor the chip.
 */
@Tag("slow")
class TransferDeadlineFixturesLayoutTest extends ScreenHarness {

    private static final float[][] WINDOWS = { { 1280, 720, 1 }, { 2560, 1440, 1 } };

    private SaveGame save;
    private Club mine;

    @BeforeEach
    void world() {
        save = TransferDeadlineCalendarTest.leagueWorld(application);
        mine = save.getCurrentClub();
        save.setGameDate(LocalDateTime.of(1907, 3, 10, 9, 0));
    }

    @AfterEach
    void shippedEra() {
        EraTestOverride.clear();
    }

    private static boolean hasText(Stage stage, String text) {
        for (Label l : collect(stage.getRoot(), Label.class)) {
            if (text.contentEquals(l.getText())) {
                return true;
            }
        }
        return false;
    }

    @Test
    void theFixturesScreenMarksTheDeadlineAndSaysWhy() {
        EraTestOverride.transferDeadline("03-17", "1906-05-01");
        for (float[] size : WINDOWS) {
            Stage stage = stage();
            try {
                ScheduleScreenTable screen = new ScheduleScreenTable(application);
                screen.setCurrentClub(mine);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                String where = where("fixtures deadline", size);
                Label strip = screen.findActor(ScheduleScreenTable.DEADLINE_STRIP);
                assertNotNull(strip, where + ": the why line");
                assertTrue(strip.getText().toString().startsWith("Registrations close"), where + ": " + strip.getText());
                assertTrue(strip.getText().toString().contains("1906"), where + ": the source year");
                assertTrue(hasText(stage, "Registrations close"), where + ": the day's chip on the month grid");
                assertFits(stage, screen, where);
                float[] b = bounds(strip);
                assertTrue(b[0] >= -EPS && b[2] <= stage.getWidth() + EPS, where + ": the line inside the window");
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void noLineBeforeTheRule() {
        save.setGameDate(LocalDateTime.of(1889, 3, 10, 9, 0));
        Stage stage = stage();
        try {
            ScheduleScreenTable screen = new ScheduleScreenTable(application);
            screen.setCurrentClub(mine);
            screen.updateDynamicComponents();
            place(stage, WINDOWS[0], screen);
            Actor strip = screen.findActor(ScheduleScreenTable.DEADLINE_STRIP);
            assertNull(strip, "no deadline in 1889 as shipped");
            assertFalse(hasText(stage, "Registrations close"), "no chip either");
        } finally {
            stage.dispose();
        }
    }
}
