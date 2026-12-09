package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.recruitment.TrialDays;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.match.watch.ScenePlaylist;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * R-06, headless (D46): the entry to the trial scenes on Candidates at 1280x720 and 2560x1440 (scale 2 and 1): the
 * "Trial day" button fits and listens, asks first, holds the day on yes (the report or the viewer), and the row then
 * offers "Watch the trial day"; the watched day plays its drills in order to the trainer's lines, skippable.
 */
@Tag("slow")
class TrialDayLayoutTest extends ScreenHarness {

    private SaveGame save;
    private Club mine;
    private LocalDateTime today;
    private final List<TrialDays.Session> launched = new ArrayList<>();

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        mine = save.getCurrentClub();
        today = save.getGameDate();
        if (CandidatePools.inRegion(save, CandidatePools.regionOf(mine).dataId()).isEmpty()) {
            CandidatePools.afterDay(save, today, Futtoboru.randomOf(application));
        }
    }

    @AfterEach
    void closeDialogs() {
        UiDialogs.closeOpen();
    }

    private CandidatesScreenTable candidates() {
        CandidatesScreenTable screen = new CandidatesScreenTable(application);
        screen.setCurrentClub(mine);
        screen.updateDynamicComponents();
        return screen;
    }

    @Test
    void theTrialDayButtonFitsAtEverySizeAndListens() {
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                CandidatesScreenTable screen = candidates();
                place(stage, size, screen);
                String where = where("candidates+trialday", size);
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
                TextButton day = buttonLabelled(screen, LanguageModLoader.getValue("trialday_button"));
                assertNotNull(day, where + ": the trial day button");
                assertFalse(day.isDisabled(), where + ": no match today, the button is on");
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void itAsksThenHoldsTheDayAndShowsTheReport() {
        Stage stage = stage();
        try {
            CandidatesScreenTable screen = candidates();
            place(stage, SIZES[0], screen);
            press(buttonLabelled(screen, LanguageModLoader.getValue("trialday_button")));
            assertTrue(save.getTrialDays().isEmpty(), "nothing is held before the answer");
            TextButton read = buttonLabelled(stage.getRoot(), LanguageModLoader.getValue("trialday_read"));
            assertNotNull(read, "the question is asked");
            press(read);
            settle(stage);
            assertEquals(1, save.getTrialDays().size(), "the day is held after the answer");
            String report = text(stage.getRoot());
            assertTrue(report.contains(save.getTrialDays().get(0).getReport().get(0)), "the trainer's report shows");
        } finally {
            stage.dispose();
        }
    }

    @Test
    void withTheViewerTheDayOpensInItAndCanBeWatchedAgain() {
        com.rndmodgames.futtoboru.data.Player man =
                CandidatePools.inRegion(save, CandidatePools.regionOf(mine).dataId()).get(0).getPlayer();
        for (float[] size : new float[][] { SIZES[0], SIZES[1] }) {
            save.getTrialDays().clear();
            launched.clear();
            Stage stage = stage();
            try {
                String where = where("trialday watch", size);
                com.kotcrab.vis.ui.widget.VisTable[] cell = new com.kotcrab.vis.ui.widget.VisTable[1];
                Runnable[] rebuild = new Runnable[1];
                rebuild[0] = () -> {
                    if (cell[0] != null) {
                        cell[0].remove();
                    }
                    cell[0] = TrialDayControl.build(s -> launched.add(s), RandomSource.seeded(9L), save, mine, man,
                            today, () -> rebuild[0].run());
                    place(stage, size, cell[0]);
                };
                rebuild[0].run();
                assertFits(stage, cell[0], where);
                press(buttonLabelled(cell[0], LanguageModLoader.getValue("trialday_button")));
                press(buttonLabelled(stage.getRoot(), LanguageModLoader.getValue("trialday_watch")));
                settle(stage);
                assertEquals(1, launched.size(), where + ": the viewer opens");
                assertFits(stage, cell[0], where);
                TextButton again = buttonLabelled(cell[0], LanguageModLoader.getValue("trialday_watch_again"));
                assertNotNull(again, where + ": watch again the same day");
                press(again);
                assertEquals(2, launched.size(), where);
                assertEquals(launched.get(0).scenes(), launched.get(1).scenes(), where + ": the same drills");
            } finally {
                UiDialogs.closeOpen();
                stage.dispose();
            }
        }
    }

    @Test
    void theWatchedDayPlaysItsDrillsInOrderToTheReport() {
        TrialDays.Session held = TrialDays.hold(save, mine,
                CandidatePools.inRegion(save, CandidatePools.regionOf(mine).dataId()).get(0).getPlayer(), today,
                RandomSource.seeded(5L));
        assertNotNull(held);
        ScenePlaylist list = new ScenePlaylist(TrialDays.replay(save, held.day(), today), RandomSource.seeded(5L));
        assertEquals(1, list.number());
        assertTrue(list.lines().isEmpty());
        list.finishScene();
        assertEquals(1, list.lines().size(), "the first drill's line once it is over");
        assertTrue(list.betweenScenes());
        assertTrue(list.next());
        assertEquals(2, list.number());
        assertNull(list.surname(5, 5), "nobody there");
        list.skipAll();
        assertTrue(list.finished());
        assertEquals(held.day().getReport(), list.lines(), "every line, as the report has them");
        assertEquals(held.results().get(held.results().size() - 1).finalStateHash(),
                list.live().result().finalStateHash(), "the last drill as it was judged");
    }

    @Test
    void thePracticeGameCanBeHeldAndWatchedAtEverySize() {
        com.rndmodgames.futtoboru.data.Player man =
                CandidatePools.inRegion(save, CandidatePools.regionOf(mine).dataId()).get(0).getPlayer();
        for (float[] size : new float[][] { SIZES[0], SIZES[1] }) {
            save.getTrialDays().clear();
            launched.clear();
            Stage stage = stage();
            try {
                String where = where("trialday game watch", size);
                com.kotcrab.vis.ui.widget.VisTable[] cell = new com.kotcrab.vis.ui.widget.VisTable[1];
                Runnable[] rebuild = new Runnable[1];
                rebuild[0] = () -> {
                    if (cell[0] != null) {
                        cell[0].remove();
                    }
                    cell[0] = TrialDayControl.build(s -> launched.add(s), RandomSource.seeded(9L), save, mine, man,
                            today, () -> rebuild[0].run());
                    place(stage, size, cell[0]);
                };
                rebuild[0].run();
                press(buttonLabelled(cell[0], LanguageModLoader.getValue("trialday_button")));
                TextButton watch = buttonLabelled(stage.getRoot(), LanguageModLoader.getValue("trialday_game_watch"));
                assertNotNull(watch, where + ": the game can be held and watched");
                for (String key : new String[] { "trialday_watch", "trialday_read", "trialday_game", "cancel" }) {
                    TextButton other = buttonLabelled(stage.getRoot(), LanguageModLoader.getValue(key));
                    assertNotNull(other, where + ": " + key);
                    assertTrue(other.localToStageCoordinates(new com.badlogic.gdx.math.Vector2()).x >= 0
                            && other.localToStageCoordinates(new com.badlogic.gdx.math.Vector2()).x + other.getWidth()
                                    <= stage.getWidth(), where + ": " + key + " is on screen");
                }
                com.badlogic.gdx.math.Vector2 at = watch.localToStageCoordinates(new com.badlogic.gdx.math.Vector2());
                assertTrue(at.x >= 0 && at.x + watch.getWidth() <= stage.getWidth(), where + ": on screen");
                press(watch);
                settle(stage);
                assertEquals(1, launched.size(), where + ": the viewer opens on the game");
                assertTrue(launched.get(0).day().isGame(), where);
                assertEquals(1, launched.get(0).scenes().size(), where + ": one scene, the practice game");
                assertNotNull(buttonLabelled(cell[0], LanguageModLoader.getValue("trialday_watch_again")),
                        where + ": watch it again the same day");
            } finally {
                UiDialogs.closeOpen();
                stage.dispose();
            }
        }
    }

    @Test
    void thePracticeGameIsOfferedFitsAndHoldsAGameDay() {
        for (float[] size : SIZES) {
            save.getTrialDays().clear();
            Stage stage = stage();
            try {
                CandidatesScreenTable screen = candidates();
                place(stage, size, screen);
                String where = where("trialday game", size);
                press(buttonLabelled(screen, LanguageModLoader.getValue("trialday_button")));
                TextButton game = buttonLabelled(stage.getRoot(), LanguageModLoader.getValue("trialday_game"));
                assertNotNull(game, where + ": the practice game is a choice");
                assertNotNull(buttonLabelled(stage.getRoot(), LanguageModLoader.getValue("trialday_read")), where);
                com.badlogic.gdx.math.Vector2 at = game.localToStageCoordinates(new com.badlogic.gdx.math.Vector2());
                assertTrue(at.x >= 0 && at.x + game.getWidth() <= stage.getWidth(), where + ": the choice is on screen");
                press(game);
                settle(stage);
                assertEquals(1, save.getTrialDays().size(), where);
                assertTrue(save.getTrialDays().get(0).isGame(), where + ": a game day");
                assertTrue(text(stage.getRoot()).contains(save.getTrialDays().get(0).getReport().get(0)), where);
            } finally {
                UiDialogs.closeOpen();
                stage.dispose();
            }
        }
    }
}
