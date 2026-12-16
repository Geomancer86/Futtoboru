package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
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
import com.rndmodgames.futtoboru.system.newgame.DetailPresets;
import com.rndmodgames.futtoboru.system.newgame.LeagueDetailPlan;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * LD-02, LD-06 (D73), headless: the World step of New Career shows the league-detail dial and one row per loaded
 * level (detail picker, playable toggle), World size and checks inside the stage at 1280x720 and 960x540; a hand
 * change turns the dial to Custom, writes the overrides and says the start club's level must be playable;
 * a hand change is badged in the summary.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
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
    void theWorldStepShowsLevelRowsFlipsToCustomAndSaysWhatIsWrong() {
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
                screen.buildStepNow(NewCareerScreen.WORLD, false);
                layout(screen.stage(), size[0], size[1]);
                assertNotNull(screen.stage().getRoot().findActor("league-detail-row"), "the league detail rows");
                for (String name : new String[] { "league-detail-dial", "league-detail-why", "detail-row-england-1",
                        "detail-england-1", "playable-england-1", "detail-why-england-1", "league-detail-size",
                        "league-detail-clubs", "league-detail-hint" }) {
                    inside(screen, name, size[0]);
                }
            }
            assertEquals(LanguageModLoader.getValue("league_detail_preset_tiers_why"), text(screen, "league-detail-why"));
            assertNull(screen.stage().getRoot().findActor("league-detail-check"), "the default world can start");
            assertNull(screen.stage().getRoot().findActor("league-detail-badge"), "the default is not badged");
            assertTrue(text(screen, "league-detail-size").startsWith("World size: "), text(screen, "league-detail-size"));
            com.kotcrab.vis.ui.widget.VisCheckBox playable = screen.stage().getRoot().findActor("playable-england-1");
            assertTrue(playable.isChecked(), "the start country plays");

            // a hand change: the dial turns to Custom, the overrides are written and the start club's level is not playable
            screen.pickLevelDetail("england:1", Detail.SQUADS);
            for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
                layout(screen.stage(), size[0], size[1]);
                inside(screen, "league-detail-check", size[0]);
                inside(screen, "detail-england-1", size[0]);
            }
            assertEquals(LeagueDetailPlan.CUSTOM, screen.choices().leagueDetail());
            assertEquals(Detail.SQUADS, screen.choices().leagueDetailOverrides().get("england:1"));
            assertEquals(LanguageModLoader.getValue("league_detail_preset_custom_why"), text(screen, "league-detail-why"));
            com.rndmodgames.futtoboru.ui.shell.ShellChoice dial = screen.stage().getRoot().findActor("league-detail-dial");
            assertEquals(dial.size() - 1, dial.selected(), "the dial stands on Custom");
            assertTrue(text(screen, "league-detail-check").startsWith("Your club's league must be playable"),
                    text(screen, "league-detail-check"));
            playable = screen.stage().getRoot().findActor("playable-england-1");
            assertTrue(playable.isDisabled(), "no playable toggle below Quick");
            assertNotNull(screen.stage().getRoot().findActor("league-detail-badge"), "a change is badged");

            // back to Full and playable: the check goes; a preset clears the hand changes
            screen.pickLevelDetail("england:1", Detail.FULL);
            screen.pickLevelPlayable("england:1", true);
            assertNull(screen.stage().getRoot().findActor("league-detail-check"));
            screen.pickLeagueDetailPreset(0);
            assertEquals(DetailPresets.TIERS, screen.choices().leagueDetail());
            assertTrue(screen.choices().leagueDetailOverrides().isEmpty());
            assertEquals(0, dial.selected());
        } finally {
            screen.dispose();
        }
    }

    private static void inside(NewCareerScreen screen, String name, int width) {
        Actor actor = screen.stage().getRoot().findActor(name);
        assertNotNull(actor, name);
        float right = actor.localToStageCoordinates(new Vector2(actor.getWidth(), 0)).x;
        assertTrue(right <= width + EPS, width + ": " + name + " ends at " + right);
        float left = actor.localToStageCoordinates(new Vector2(0, 0)).x;
        assertTrue(left >= -EPS, width + ": " + name + " starts at " + left);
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
