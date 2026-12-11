package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.club.StartClubWords;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.newgame.StartDate;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-25, headless: Settings grouped in cards (Display and scale, Language, Game options, Saves) with a one-line why
 * each, and the Sandbox world setting's pitch on New career, at 1920x1080, 2560x1440, 3840x2160 and 1280x720.
 */
@Tag("slow")
class Uxp25SettingsSandboxLayoutTest extends BaseTest {

    private static final float EPS = 0.5f;
    private static final int[][] SIZES = { { 1920, 1080 }, { 2560, 1440 }, { 3840, 2160 }, { 1280, 720 } };
    private static final String[] STARTS = { "1888-89", "1965-66", "1965", "1967" };

    private static boolean loadedVisUi;
    private static com.badlogic.gdx.Graphics previousGraphics;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();

    @BeforeAll
    static void noOpGl() {
        GL20 gl = HeadlessGl.fineGl(); Object unused = Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[] { GL20.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        Gdx.gl = gl;
        Gdx.gl20 = gl;
        previousGraphics = Gdx.graphics;
        Gdx.graphics = graphics;
        graphics.set(1920, 1080);
        if (!VisUI.isLoaded()) {
            VisUI.load(Gdx.files.internal("skin/tixel.json"));
            loadedVisUi = true;
        }
    }

    @AfterAll
    static void dropGl() {
        if (loadedVisUi) {
            VisUI.dispose(false);
        }
        UiScale.setSetting(UiScale.AUTO);
        UiScale.setSystemScale(1f);
        Gdx.gl = null;
        Gdx.gl20 = null;
        Gdx.graphics = previousGraphics;
    }

    private static Object defaultOf(Class<?> type) {
        if (type == boolean.class) {
            return false;
        }
        if (type == int.class) {
            return 0;
        }
        if (type == float.class) {
            return 0f;
        }
        if (type == long.class) {
            return 0L;
        }
        if (type == double.class) {
            return 0d;
        }
        if (type == String.class) {
            return "";
        }
        return null;
    }

    private static Stage stage() {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        return new Stage(new ScreenViewport(), batch);
    }

    private static final String[] TABS = { SettingsScreen.TAB_DISPLAY, SettingsScreen.TAB_LOOK,
            SettingsScreen.TAB_GAMEPLAY, SettingsScreen.TAB_MATCH, SettingsScreen.TAB_ACCESS,
            SettingsScreen.TAB_LANGUAGE, SettingsScreen.TAB_WORLD };

    @Test
    void everyTabOpensWithItsGroupCardAndSavesHasItsOwn() {
        for (int[] size : SIZES) {
            UiScale.setSetting(UiScale.AUTO);
            UiScale.setSystemScale(size[0] >= 3840 ? 2f : 1f);
            graphics.set(size[0], size[1]);
            SettingsScreen settings = new SettingsScreen(application, Futtoboru.GAME_SCREEN);
            try {
                for (String tab : TABS) {
                    String where = "settings " + tab + " " + size[0] + "x" + size[1];
                    settings.resize(size[0], size[1]);
                    settings.showTabNow(settings.tabIndex(tab));
                    settings.resize(size[0], size[1]);
                    settings.render(1 / 60f);
                    String group = SettingsScreen.groupKey(tab);
                    String page = text(settings.stage().getRoot());
                    assertNotNull(settings.stage().getRoot().findActor(group), where + ": the group card");
                    assertTrue(page.contains(LanguageModLoader.getValue(group)), where + ": " + page);
                    assertTrue(page.contains(LanguageModLoader.getValue(group + "_why")), where);
                    assertFalse(page.contains("uxp25_") || page.contains("settings_group_"), where + ": a raw key");
                    if (SettingsScreen.TAB_GAMEPLAY.equals(tab)) {
                        assertNotNull(settings.stage().getRoot().findActor("settings_group_saves"), where + ": Saves card");
                        assertTrue(page.contains(LanguageModLoader.getValue("settings_autosave")), where);
                    }
                }
            } finally {
                settings.dispose();
                UiScale.setSystemScale(1f);
            }
        }
    }

    @Test
    void theSandboxHasAPitchLikeTheStarts() {
        application.prepareNewGame();
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            for (int[] size : SIZES) {
                String where = "sandbox " + size[0] + "x" + size[1];
                screen.stage().getViewport().update(size[0], size[1], true);
                screen.pickWorldMode(com.rndmodgames.futtoboru.system.newgame.WorldMode.SANDBOX.ordinal());
                screen.buildStepNow(NewCareerScreen.WORLD, false);
                fits(screen.stage(), where);
                Label why = screen.stage().getRoot().findActor("world-mode-why");
                assertNotNull(why, where);
                String pitch = why.getText().toString();
                assertTrue(pitch.contains(LanguageModLoader.getValue("world_mode_sandbox_sub")), pitch);
                assertTrue(pitch.contains("\n"), where + ": two lines, what it is and what you set: " + pitch);
                assertTrue(pitch.contains(LanguageModLoader.getValue("uxp25_pitch_sandbox")), pitch);
                assertFalse(pitch.contains("uxp25_"), where + ": a raw key");
                screen.pickWorldMode(com.rndmodgames.futtoboru.system.newgame.WorldMode.HISTORICAL.ordinal());
            }
        } finally {
            screen.dispose();
        }
    }

    // ------------------------------------------------------------------ helpers

    private static void assertUse(Stage stage, int minPercent, String where) {
        Actor scroll = stage.getRoot().findActor("step-scroll");
        float top = stage.getHeight();
        int use = ScreenUsageTest.usePercent(stage.getRoot(), stage.getWidth(), top, null);
        assertTrue(use >= minPercent, where + ": uses " + use + "% of the width, want " + minPercent + " (" + scroll + ")");
    }

    private static void fits(Stage stage, String where) {
        for (int i = 0; i < 6; i++) {
            validate(stage.getRoot());
        }
        ScrollPane overflow = null;
        for (Actor child : stage.getRoot().getChildren()) {
            if (child instanceof ScrollPane) {
                overflow = (ScrollPane) child;
            }
        }
        assertNotNull(overflow, where);
        assertEquals(0f, overflow.getMaxX(), EPS, where + ": the screen scrolls sideways");
        Group root = (Group) overflow.getActor();
        assertTrue(root.getWidth() <= stage.getWidth() + EPS, where + ": root " + root.getWidth());
        Actor summary = root.findActor("summary");
        assertNotNull(summary, where);
        assertTrue(summary.localToStageCoordinates(new com.badlogic.gdx.math.Vector2(0, 0)).x + summary.getWidth()
                <= stage.getWidth() + EPS, where + ": Your career is cut off");
    }

    private static void validate(Actor actor) {
        if (actor instanceof Layout) {
            ((Layout) actor).validate();
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                validate(child);
            }
        }
    }

    private static Actor firstClub(Actor actor) {
        if (actor.getName() != null && actor.getName().startsWith("club:")) {
            return actor;
        }
        if (actor instanceof Group group) {
            for (Actor child : group.getChildren()) {
                Actor found = firstClub(child);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static TextButton button(Actor actor, String label) {
        if (actor instanceof TextButton b && b.getText().toString().equals(label)) {
            return b;
        }
        if (actor instanceof Group group) {
            for (Actor child : group.getChildren()) {
                TextButton found = button(child, label);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    static String text(Actor actor) {
        StringBuilder out = new StringBuilder();
        text(actor, out);
        return out.toString();
    }

    private static void text(Actor actor, StringBuilder out) {
        if (actor instanceof Label label) {
            out.append(label.getText()).append('\n');
        } else if (actor instanceof TextButton button) {
            out.append(button.getText()).append('\n');
        }
        if (actor instanceof Group group) {
            for (Actor child : group.getChildren()) {
                text(child, out);
            }
        }
    }
}
