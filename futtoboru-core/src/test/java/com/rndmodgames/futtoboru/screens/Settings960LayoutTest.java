package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * FIX-SETTINGS-960 (D31): at 960x540 (1920x1080 at 200%) every Settings tab and the shared overflow pane scroll only
 * down: the vertical bar no longer makes the content 8 px wider than the viewport, and nothing is clipped sideways.
 */
@Tag("slow")
class Settings960LayoutTest extends BaseTest {

    private static final float[][] SIZES = { { 1f, 1f, 960, 540 } };

    private static GL20 previousGl;
    private static Graphics previousGraphics;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static boolean loadedVisUi;

    @BeforeAll
    static void headless() {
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
    static void restore() {
        if (loadedVisUi) {
            VisUI.dispose();
        }
        UiScale.setSetting(UiScale.AUTO);
        UiScale.setSystemScale(1f);
        Gdx.gl = previousGl;
        Gdx.gl20 = previousGl;
        Gdx.graphics = previousGraphics;
    }

    private static final String[] TABS = { SettingsScreen.TAB_DISPLAY, SettingsScreen.TAB_LOOK,
            SettingsScreen.TAB_GAMEPLAY, SettingsScreen.TAB_MATCH, SettingsScreen.TAB_ACCESS,
            SettingsScreen.TAB_LANGUAGE, SettingsScreen.TAB_WORLD, SettingsScreen.TAB_DEVELOPER };

    @Test
    void everySettingsTabScrollsOnlyDownAt960() {
        int checked = 0;
        for (float[] size : SIZES) {
            UiScale.setSetting(size[0]);
            UiScale.setSystemScale(size[1]);
            int w = (int) size[2];
            int h = (int) size[3];
            graphics.set(w, h);
            for (String name : TABS) {
                SettingsScreen settings = new SettingsScreen(application, Futtoboru.GAME_SCREEN);
                try {
                    settings.resize(w, h);
                    int tab = settings.tabIndex(name);
                    if (tab < 0) {
                        continue;
                    }
                    settings.showTabNow(tab);
                    settings.resize(w, h);
                    settings.render(1 / 60f);
                    checked++;
                    String where = name + " " + w + "x" + h;
                    assertEquals(960f, settings.stage().getViewport().getWorldWidth(), 0.5f, where);
                    check(settings.stage().getRoot(), where, null);
                } finally {
                    settings.dispose();
                }
            }
        }
        assertTrue(checked >= 5, "the tabs were opened: " + checked);
    }

    /** the root fix is in the shared overflow pane: a bare fixed-width screen shows the same behaviour */
    @Test
    void aFixedWidthScreenInTheOverflowPaneDoesNotScrollSideways() {
        UiScale.setSetting(1f);
        UiScale.setSystemScale(1f);
        graphics.set(960, 540);
        Stage stage = new Stage(UiScale.newViewport());
        try {
            stage.getViewport().update(960, 540, true);
            Table root = new Table();
            Table tall = new Table();
            tall.add(new Actor() { }).size(100, 2000);
            root.add(tall).width(960).height(2000);
            ScrollPane pane = UiScale.addOverflowScroll(stage, root);
            stage.act(0f);
            pane.validate();
            assertEquals(0f, pane.getMaxX(), 1f, "no sideways scroll");
            assertTrue(pane.getMaxY() > 100f, "still scrolls down");
            assertTrue(pane.getActor().getWidth() <= pane.getWidth() - pane.getScrollBarWidth() + 0.5f);

            // content that really is wider than the viewport still scrolls sideways
            Table wide = new Table();
            wide.add(new Actor() { }).size(1500, 100);
            pane.setActor(wide);
            pane.invalidate();
            pane.validate();
            assertTrue(pane.getMaxX() > 100f, "wide content scrolls");
        } finally {
            stage.dispose();
        }
    }

    private static void check(Actor actor, String where, ScrollPane inside) {
        if (!actor.isVisible()) {
            return;
        }
        if (actor instanceof ScrollPane pane && pane.getActor() != null) {
            assertEquals(0f, pane.getMaxX(), 0.5f, where + ": scrolls sideways");
            inside = pane;
        }
        if (actor instanceof Label || actor instanceof com.badlogic.gdx.scenes.scene2d.ui.Button) {
            Vector2 low = actor.localToStageCoordinates(new Vector2(0, 0));
            Vector2 high = actor.localToStageCoordinates(new Vector2(actor.getWidth(), actor.getHeight()));
            float left = 0f;
            float right = actor.getStage().getWidth();
            if (inside != null) {
                Vector2 a = inside.localToStageCoordinates(new Vector2(0, 0));
                left = a.x;
                right = a.x + inside.getWidth();
            }
            assertTrue(low.x >= left - 1f && high.x <= right + 1f, where + ": clipped sideways " + actor.getClass().getSimpleName()
                    + " " + low.x + ".." + high.x + " in " + left + ".." + right);
        }
        if (actor instanceof Group group) {
            for (Actor child : group.getChildren()) {
                check(child, where, inside);
            }
        }
    }
}
