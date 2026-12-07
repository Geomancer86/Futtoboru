package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisRadioButton;
import com.rndmodgames.components.DayPicker;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.holiday.CommitteeHoliday;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.topmenu.CommitteeHolidayDialog;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * S2-HOLIDAY (D46 headless): the "Let the committee run the club until..." dialog builds and fits at 1280x720 and
 * 2560x1440, offers the three choices with their days, and Hand over gives the choice (a bad written day is refused
 * with a line instead).
 */
@Tag("slow") // a headless application
class CommitteeHolidayDialogLayoutTest {

    private static final int[][] SIZES = { { 1280, 720 }, { 2560, 1440 } };
    private static final LocalDate TODAY = LocalDate.of(1888, 10, 20);

    private static GL20 previousGl;
    private static Graphics previousGraphics;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static boolean loadedVisUi;

    @BeforeAll
    static void setUp() {
        Futtoboru application = new Futtoboru();
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(application, config);
        BaseTest.awaitHeadlessCreate();
        GdxNativesLoader.load();
        previousGl = Gdx.gl;
        previousGraphics = Gdx.graphics;
        GL20 gl = HeadlessGl.fineGl();
        Gdx.gl = gl;
        Gdx.gl20 = gl;
        Gdx.graphics = graphics;
        if (!VisUI.isLoaded()) {
            VisUI.load(Gdx.files.internal("skin/tixel.json"));
            loadedVisUi = true;
        }
    }

    @AfterAll
    static void tearDown() {
        if (loadedVisUi) {
            VisUI.dispose();
        }
        UiScale.setSetting(UiScale.AUTO);
        UiScale.setSystemScale(1f);
        Gdx.gl = previousGl;
        Gdx.gl20 = previousGl;
        Gdx.graphics = previousGraphics;
    }

    @Test
    void theDialogFitsAndOffersTheThreeChoices() {
        for (int[] size : SIZES) {
            Stage stage = stageOf(size);
            try {
                AtomicReference<CommitteeHoliday.Until> got = new AtomicReference<>();
                CommitteeHolidayDialog dialog = new CommitteeHolidayDialog(TODAY, (u, d) -> got.set(u));
                dialog.show(stage);
                stage.act(0f);
                assertTrue(dialog.getWidth() <= stage.getWidth() + 1, "fits the width at " + size[0]);
                assertTrue(dialog.getHeight() <= stage.getHeight() + 1, "fits the height at " + size[1]);
                for (CommitteeHoliday.Until u : CommitteeHoliday.Until.values()) {
                    if (u == CommitteeHoliday.Until.MILESTONE) {
                        assertNull(dialog.findActor(CommitteeHolidayDialog.CHOICE + u.name()), "no milestone, no jump");
                        continue;
                    }
                    VisRadioButton b = dialog.findActor(CommitteeHolidayDialog.CHOICE + u.name());
                    assertNotNull(b, u.name());
                    assertFalse(b.getText().toString().contains("holiday_"), "a text, not a key: " + b.getText());
                }
                VisRadioButton opening = dialog.findActor(CommitteeHolidayDialog.CHOICE + "LEAGUE_OPENING");
                assertTrue(opening.isChecked(), "the next League season is offered first");
                assertTrue(opening.getText().toString().contains("1889"), opening.getText().toString());
                DayPicker field = dialog.findActor(CommitteeHolidayDialog.DATE_FIELD);
                assertTrue(field.isDisabled(), "the day is written only for that choice");

                dialog.findActor(CommitteeHolidayDialog.START).fire(new ChangeListener.ChangeEvent());
                assertEquals(CommitteeHoliday.Until.LEAGUE_OPENING, got.get());
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void aBadDayIsRefusedWithALine() {
        Stage stage = stageOf(SIZES[0]);
        try {
            AtomicReference<LocalDate> got = new AtomicReference<>();
            CommitteeHolidayDialog dialog = new CommitteeHolidayDialog(TODAY, (u, d) -> got.set(d));
            dialog.show(stage);
            VisRadioButton date = dialog.findActor(CommitteeHolidayDialog.CHOICE + "DATE");
            date.setChecked(true);
            DayPicker field = dialog.findActor(CommitteeHolidayDialog.DATE_FIELD);
            assertFalse(field.isDisabled());
            field.setDate(TODAY.minusDays(3)); // a day gone by
            Actor start = dialog.findActor(CommitteeHolidayDialog.START);
            start.fire(new ChangeListener.ChangeEvent());
            assertNull(got.get(), "refused");
            VisLabel error = dialog.findActor(CommitteeHolidayDialog.ERROR);
            assertTrue(error.getText().length() > 0, "the line says why");

            field.setDate(LocalDate.of(1889, 1, 5));
            start.fire(new ChangeListener.ChangeEvent());
            assertEquals(LocalDate.of(1889, 1, 5), got.get());
        } finally {
            stage.dispose();
        }
    }

    /**
     * ARG-PLAY-8 (D71 Q5): with a milestone (the founding of the 1891 league in an Argentina 1890 start) the jump ahead
     * is a fourth choice, ticked first, its line naming the league and the day; it fits at 1280x720 and 960x540 and
     * Hand over gives the milestone's day.
     */
    @Test
    void theJumpAheadToTheNextMilestoneIsOfferedFirstAndFits() {
        LocalDate today = LocalDate.of(1890, 1, 1);
        com.rndmodgames.futtoboru.engine.holiday.Milestones.Milestone m =
                new com.rndmodgames.futtoboru.engine.holiday.Milestones.Milestone(LocalDate.of(1891, 3, 7),
                        com.rndmodgames.futtoboru.engine.holiday.Milestones.Kind.LEAGUE_FOUNDED,
                        "Argentine Association Football League");
        for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
            Stage stage = stageOf(size);
            try {
                AtomicReference<CommitteeHoliday.Until> kind = new AtomicReference<>();
                AtomicReference<LocalDate> day = new AtomicReference<>();
                CommitteeHolidayDialog dialog = new CommitteeHolidayDialog(today, m, (u, d) -> {
                    kind.set(u);
                    day.set(d);
                });
                dialog.show(stage);
                stage.act(0f);
                assertTrue(dialog.getWidth() <= stage.getWidth() + 1, "fits the width at " + size[0]);
                assertTrue(dialog.getHeight() <= stage.getHeight() + 1, "fits the height at " + size[1]);
                VisRadioButton jump = dialog.findActor(CommitteeHolidayDialog.CHOICE + "MILESTONE");
                assertNotNull(jump, "the jump ahead is offered");
                assertTrue(jump.isChecked(), "and ticked first");
                String text = jump.getText().toString();
                assertFalse(text.contains("holiday_"), "a text, not a key: " + text);
                assertTrue(text.contains("Argentine Association Football League") && text.contains("1891"), text);
                dialog.findActor(CommitteeHolidayDialog.START).fire(new ChangeListener.ChangeEvent());
                assertEquals(CommitteeHoliday.Until.MILESTONE, kind.get());
                assertEquals(LocalDate.of(1891, 3, 7), day.get());
            } finally {
                stage.dispose();
            }
        }
    }

    private static Stage stageOf(int[] size) {
        UiScale.setSetting(size[0] <= 1280 ? UiScale.AUTO : 1f);
        UiScale.setSystemScale(1f);
        graphics.set(size[0], size[1]);
        Stage stage = new Stage(UiScale.newViewport());
        stage.getViewport().update(size[0], size[1], true);
        return stage;
    }
}
