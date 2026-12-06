package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.system.newgame.Detail;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * LD-02 (D73), headless: the World step of New Career shows the league detail read-only (Historical world, its why
 * line, "No changes by hand"), inside the stage at 1280x720 and 960x540; another preset or a hand change shows its
 * word and stars and is badged in the summary.
 */
class NewCareerLeagueDetailRowTest extends BaseTest {

    private static final float EPS = 0.5f;
    private static boolean loadedVisUi;

    @BeforeAll
    static void noOpGl() {
        GL20 gl = (GL20) Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[] { GL20.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        Gdx.gl = gl;
        Gdx.gl20 = gl;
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
        Gdx.gl = null;
        Gdx.gl20 = null;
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

    @Test
    void theWorldStepShowsTheLeagueDetailReadOnlyAndBadgesAChange() {
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
                screen.buildStepNow(NewCareerScreen.WORLD, false);
                layout(screen.stage(), size[0], size[1]);
                assertNotNull(screen.stage().getRoot().findActor("league-detail-row"), "the league detail row");
                for (String name : new String[] { "league-detail-preset", "league-detail-why", "league-detail-overrides",
                        "league-detail-hint" }) {
                    Label line = screen.stage().getRoot().findActor(name);
                    assertNotNull(line, name);
                    float right = line.localToStageCoordinates(new Vector2(line.getWidth(), 0)).x;
                    assertTrue(right <= size[0] + EPS, size[0] + ": " + name + " ends at " + right);
                    float left = line.localToStageCoordinates(new Vector2(0, 0)).x;
                    assertTrue(left >= -EPS, size[0] + ": " + name + " starts at " + left);
                }
            }
            assertEquals(LanguageModLoader.getValue("league_detail_preset_tiers"), text(screen, "league-detail-preset"));
            assertEquals(LanguageModLoader.getValue("league_detail_preset_tiers_why"), text(screen, "league-detail-why"));
            assertEquals(LanguageModLoader.getValue("league_detail_no_overrides"), text(screen, "league-detail-overrides"));
            assertNull(screen.stage().getRoot().findActor("league-detail-badge"), "the default is not badged");

            screen.choices().leagueDetail("deep");
            screen.choices().leagueDetailOverrides().put("scotland:1", Detail.SQUADS);
            screen.buildStepNow(NewCareerScreen.WORLD, false);
            layout(screen.stage(), 1280, 720);
            assertEquals(LanguageModLoader.getValue("league_detail_preset_deep"), text(screen, "league-detail-preset"));
            String overrides = text(screen, "league-detail-overrides");
            assertTrue(overrides.startsWith("Scotland, level 1: Squads"), overrides);
            assertNotNull(screen.stage().getRoot().findActor("league-detail-badge"), "a change is badged");
        } finally {
            screen.dispose();
        }
    }

    private static String text(NewCareerScreen screen, String name) {
        Label label = screen.stage().getRoot().findActor(name);
        return label.getText().toString();
    }

    private static void layout(Stage stage, int w, int h) {
        stage.getViewport().update(w, h, true);
        for (int i = 0; i < 6; i++) {
            validate(stage.getRoot());
        }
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
}
