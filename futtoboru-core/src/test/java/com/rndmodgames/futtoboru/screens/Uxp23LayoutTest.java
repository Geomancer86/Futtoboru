package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.autotest.Career1965;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionsScreenTable;
import com.rndmodgames.futtoboru.tables.history.HistoryYours;
import com.rndmodgames.futtoboru.tables.laws.NextRule;

/**
 * UXP-23, headless: the Competitions, History and Laws / Authority screens in the 1888 autumn save, a 1965 English
 * career (Liverpool) and a 1965 Argentine one (Boca Juniors), at 1920x1080, 2560x1440 and 3840x2160 with 1280x720 as
 * the smoke. Each has its primary action with a why line and the click lands where the words say; nothing clips.
 */
@Tag("slow")
class Uxp23LayoutTest extends SaveScreenHarness {

    private static final int[][] WINDOWS = { { 1920, 1080 }, { 2560, 1440 }, { 3840, 2160 }, { 1280, 720 } };

    @AfterEach
    void endCareer() {
        Career1965.finish();
    }

    private void bind(Career1965 run) {
        game = run.game;
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();
    }

    private static void click(Actor actor) {
        assertNotNull(actor, "the button");
        List<com.badlogic.gdx.scenes.scene2d.EventListener> all = new ArrayList<>();
        for (com.badlogic.gdx.scenes.scene2d.EventListener l : actor.getListeners()) {
            all.add(l);
        }
        java.util.Collections.reverse(all);
        for (com.badlogic.gdx.scenes.scene2d.EventListener l : all) {
            if (l.getClass().getName().contains("Tooltip")) {
                continue;
            }
            if (l instanceof com.badlogic.gdx.scenes.scene2d.utils.ClickListener c) {
                c.clicked(null, 0, 0);
                return;
            }
            if (l instanceof com.badlogic.gdx.scenes.scene2d.utils.ChangeListener c) {
                c.changed(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent(), actor);
                return;
            }
            if (l instanceof com.badlogic.gdx.scenes.scene2d.InputListener i) {
                i.touchUp(null, 0, 0, 0, 0);
                return;
            }
        }
        throw new AssertionError("no click listener on " + actor.getName());
    }

    private int use() {
        Actor panel = screen.contentPanel();
        float top = panel.localToStageCoordinates(new Vector2(0, panel.getHeight())).y;
        return ScreenUsageTest.usePercent(stage().getRoot(), stage().getWidth(), top, null);
    }

    private void usage(String where, int[] size) {
        if (size[0] == 1920) {
            assertTrue(use() >= ScreenUsageTest.MIN_USE_PERCENT, where + ": uses " + use() + "%");
        } else if (size[0] == 2560) {
            StringBuilder gaps = new StringBuilder(); Actor panel = screen.contentPanel(); ScreenUsageTest.usePercent(stage().getRoot(), stage().getWidth(), panel.localToStageCoordinates(new Vector2(0, panel.getHeight())).y, gaps); assertTrue(use() >= ScreenUsageTest.MIN_USE_PERCENT_1440, where + ": uses " + use() + "% gaps" + gaps);
        }
    }

    private void fresh(int[] size, GameScreenId id) {
        application.getSession().navigation().reset();
        openScreen(size[0], size[1]);
        open(id);
        frame();
    }

    private void competitions(String who) {
        for (int[] size : WINDOWS) {
            String where = who + " competitions " + size[0] + "x" + size[1];
            fresh(size, GameScreenId.COMPETITIONS);
            Actor primary = find(CompetitionsScreenTable.OPEN_MINE);
            assertNotNull(primary, where + ": the primary action");
            assertNotNull(find(CompetitionsScreenTable.STAKE_NAME), where + ": its stake line");
            String stake = text((Actor) find(CompetitionsScreenTable.STAKE_NAME));
            assertTrue(stake.length() > 10 && !stake.contains("uxp23_") && !stake.contains("{"), where + ": " + stake);
            String page = text(stage().getRoot());
            assertFalse(page.contains("uxp23_"), where + ": a raw key\n" + page);
            assertFits(where);
            noErrors(where);
            usage(where, size);
            click(primary);
            frame();
            assertTrue(current() == GameScreenId.LEAGUE_DETAIL || current() == GameScreenId.CUP_DETAIL,
                    where + ": lands on " + current());
        }
    }

    private void history(String who) {
        for (int[] size : WINDOWS) {
            String where = who + " history " + size[0] + "x" + size[1];
            fresh(size, GameScreenId.HISTORY);
            Actor primary = find(HistoryYours.PRIMARY);
            assertNotNull(primary, where + ": the primary action\n" + text(stage().getRoot()));
            assertNotNull(find(HistoryYours.WHY), where + ": its why line");
            assertNotNull(find(HistoryYours.RECORDS), where + ": the records");
            assertTrue(find(HistoryYours.EMPTY) != null || find(HistoryYours.HONOUR_PREFIX + 0) != null,
                    where + ": honours as cards or the empty state");
            assertFalse(text(stage().getRoot()).contains("uxp23_"), where + ": a raw key");
            assertFits(where);
            noErrors(where);
            usage(where, size);
            click(primary);
            frame();
            assertTrue(current() == GameScreenId.HISTORY || current() == GameScreenId.LEAGUE_DETAIL,
                    where + ": lands on " + current());
            assertFits(where + " after");
        }
    }

    private void rules(String who, GameScreenId id) {
        for (int[] size : WINDOWS) {
            String where = who + " " + id + " " + size[0] + "x" + size[1];
            fresh(size, id);
            Actor primary = find(NextRule.PRIMARY_NAME);
            assertNotNull(primary, where + ": the primary action");
            assertNotNull(find(NextRule.WHY_NAME), where + ": its why line");
            String page = text(stage().getRoot());
            assertFalse(page.contains("uxp23_"), where + ": a raw key\n" + page);
            assertFits(where);
            noErrors(where);
            usage(where, size);
            click(primary);
            frame();
            assertNotEquals(id, current(), where + ": the primary opens another screen");
        }
    }

    private void all(String who) {
        competitions(who);
        history(who);
        rules(who, GameScreenId.LAWS);
        rules(who, GameScreenId.AUTHORITY);
    }

    @Test
    void autumn1888() {
        all("1888");
    }

    @Test
    void liverpool1965() {
        bind(Career1965.start());
        all("1965 England");
    }

    @Test
    void boca1965() {
        bind(Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false));
        all("1965 Argentina");
    }

    @Test
    void lawsPageHasNoRawKeys() {
        fresh(WINDOWS[0], GameScreenId.LAWS);
        assertEquals(GameScreenId.LAWS, current());
        assertFalse(text(stage().getRoot()).contains("uxp23_"));
    }
}
